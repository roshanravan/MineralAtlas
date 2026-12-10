import argparse, json, re, subprocess, sys, time, xml.etree.ElementTree as ET
sys.stdout.reconfigure(encoding='utf-8')
from datetime import datetime
from pathlib import Path
from PIL import Image
p=argparse.ArgumentParser()
p.add_argument('adb',type=Path)
p.add_argument('serial')
p.add_argument('folder',type=Path)
p.add_argument('--edition', choices=['Standard','Private Scientific'],default='Standard')
p.add_argument('--phase',choices=['workspaces','targets','light','onboarding','calculation','dictionary-terms','jewelry-modes','jewelry-inventory','finder','workbench-demo','dictionary-consecutive','lab-tabs','remaining-features','specific-views'],default='workspaces')
p.add_argument('--only', default='')
p.add_argument('--calculator-catalog',type=Path)
p.add_argument('--coverage',type=Path)
p.add_argument('--color-scheme',choices=['Dark','Light'],default='Dark')
p.add_argument('--panels',action='store_true')
p.add_argument('--limit',type=int,default=200)
a=p.parse_args()
if not re.fullmatch(r'emulator-\d+',a.serial): p.error('Select a disposable emulator explicitly')
pkg='com.roshanravan.mineralatlas'
a.folder.mkdir(parents=True,exist_ok=True)
meta=a.folder/'capture.json'
shots=json.loads(meta.read_text(encoding='utf8')) if meta.exists() else []
def adb(*args):
    command=[str(a.adb),'-s',a.serial,*args]
    for retry in range(3):
        result=subprocess.run(command,capture_output=True,timeout=24)
        if result.returncode==0:
            return result.stdout
        if retry==2 or not any(t in result.stderr for t in
            (b'cannot connect to daemon',b'device offline',b'device not found',b'no devices/emulators')):
            sys.stderr.write(result.stderr.decode(errors='replace'))
            result.check_returncode()
        time.sleep(1+retry)

def ui():
    for _ in range(3):
        try:
            adb('shell','uiautomator','dump','/sdcard/mineralatlas-docs-ui.xml')
            return list(ET.fromstring(adb('shell','cat','/sdcard/mineralatlas-docs-ui.xml')).iter('node'))
        except (subprocess.SubprocessError,ET.ParseError):
            time.sleep(1)
    return []
def labels(nodes=None):
    return [n.get('text') or n.get('content-desc') for n in (ui() if nodes is None else nodes)
            if n.get('package')==pkg and (n.get('text') or n.get('content-desc'))]
def tap(term, exact=True, nodes=None):
    nodes=ui() if nodes is None else nodes
    for n in (reversed(nodes) if term in ('Discover','Explore','Identify','Gemology','Jewelry','Tools') else nodes):
        title=n.get('text') or n.get('content-desc') or ''
        if n.get('package')!=pkg or n.get('class')=='android.widget.EditText' or not (title==term if exact else term.casefold() in title.casefold()): continue
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        adb('shell','input','tap',str((x+X)//2),str((y+Y)//2))
        time.sleep(.55)
        return True
    return False
def reset():
    adb('shell','am','force-stop',pkg)
    adb('shell','am','start','-W','-n',pkg+'/.MainActivity')
    time.sleep(3)
    for _ in range(6):
        state=ui()
        current=labels(state)
        if 'Tools' in current:
            return
        if 'Skip' in current:
            tap('Skip',nodes=state)
        time.sleep(1)
    raise RuntimeError('App root unavailable after launch: '+repr(labels()))
def workspace_tab(name):
    # The six portrait tabs are equal-width and always at the bottom in this profile.
    w,h=map(int,re.search(r'(\d+)x(\d+)',adb('shell','wm','size').decode())[0].split('x'))
    adb('shell','input','tap',str((workspaces.index(name)*2+1)*w//12),str(h-235))
    time.sleep(1)

def camera(key, title, workspace, route, theme='Dark', feature=None, inputs=None, outputs=None, inspected_labels=None):
    lab=labels() if inspected_labels is None else inspected_labels
    if not lab: raise RuntimeError('MineralAtlas accessibility tree is unavailable')
    png=a.folder/(key+'.png')
    png.write_bytes(adb('exec-out','screencap','-p'))
    dst=a.folder/(key+'.webp')
    with Image.open(png) as pic:
        width,height=pic.size
        pic.save(dst,format='WEBP',lossless=True,method=5)
    m=dict(id=key,title=title,version='1.0.0-rc4',build=45,edition=a.edition,
           commit='4abe4202ecca1b9f5004dd5f1002ed7f748fb108',configuration='Pixel 6 profile · Android API 36 x86_64 · 420 dpi',
           resolution=f'{width}×{height}',theme=theme,workspace=workspace,feature_id=feature,
           navigation_path=route,inputs=inputs or [],outputs=outputs or [],captured=datetime.now().astimezone().isoformat(timespec='seconds'),
           documentation='README.md',observed_issue=None,image=dst.name)
    shots[:]=[s for s in shots if s['id']!=key]+[m]
    temp=meta.with_suffix('.tmp')
    temp.write_text(json.dumps(shots,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    temp.replace(meta)
    print(key, lab[:25],flush=True)
def type_field(node, value):
    x,y,X,Y=map(int,re.findall(r'\d+',node.get('bounds')))
    adb('shell','input','tap',str((x+X)//2),str((y+Y)//2))
    adb('shell','input','text',value.replace(' ','%s'))
    time.sleep(.6)
    adb('shell','input','keyevent','4')
def seek(name):
    for _ in range(7):
        if tap(name): return True
        adb('shell','input','swipe','540','1790','540','690','320')
        time.sleep(.3)
    return False
workspaces=['Discover','Explore','Identify','Gemology','Jewelry','Tools']
if a.phase=='onboarding':
    if 'Welcome to MineralAtlas' in labels(): camera('onboarding','Onboarding first step','Discover',['First launch'])
elif a.phase=='workspaces':
    reset()
    for name in workspaces:
        workspace_tab(name)
        if name in labels():
            tap('Got it')
            camera(name.lower(),name+' workspace',name,[name])
elif a.phase=='light':
    adb('shell','cmd','uimode','night','no')
    reset()
    for name in ('Discover','Gemology','Jewelry'):
        workspace_tab(name)
        if name in labels():
            tap('Got it')
            camera(name.lower()+'-light', name+' workspace in light theme',name,[name],theme='Light')
    adb('shell','cmd','uimode','night','yes')
elif a.phase=='calculation':
    reset()
    workspace_tab('Gemology')
    if seek('Specific Gravity Calculator'):
        tap('Got it')
        for index,value in enumerate(('5.00','3.75')):
            fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
            if len(fields)<=index: break
            x,y,X,Y=map(int,re.findall(r'\d+',fields[index].get('bounds')))
            adb('shell','input','tap',str((x+X)//2),str((y+Y)//2))
            adb('shell','input','text',value)
            adb('shell','input','keyevent','4')
        adb('shell','input','swipe','540','1690','540','840','400')
        time.sleep(.6)
        current=labels()
        print('SG UI:',current,flush=True)
        if any(re.fullmatch(r'4(?:[.,]0+)? SG', line) for line in current):
            camera('specific-gravity-example','Hydrostatic specific gravity, fictional specimen','Gemology',['Gemology','Specific Gravity Calculator'],
                   feature='tool.sg',inputs=['5.00 g in air','3.75 g immersed'],outputs=[x for x in current if re.fullmatch(r'4(?:[.,]0+)? SG', x)])
elif a.phase=='dictionary-consecutive':
    reset()
    workspace_tab('Gemology')
    if not seek('Gem & Mineral Dictionary'): raise RuntimeError('Dictionary route unavailable')
    cases=[
        ('Diamond','Diamond','tetrahedral bonding'),('Emerald','Emerald','Green gem beryl'),
        ('Flux growth','Flux growth','molten solvent'),('HPHT','High-pressure high-temperature','pressure and high temperature'),
        ('CVD','Chemical vapor deposition','gaseous reactants'),('Hydrothermal','Hydrothermal','hot aqueous solutions')]
    report=[]
    for term,title,expected in cases:
        tap('Clear')
        fields=[node for node in ui() if node.get('class')=='android.widget.EditText']
        if not fields:
            report.append({'query':term,'pass':False,'detail':'Dictionary field unavailable'})
            break
        type_field(fields[0],term)
        hit=tap(title)
        current=labels()
        match=next((line for line in current if expected.casefold() in line.casefold()),None)
        report.append({'query':term,'expected_entry':title,'pass':bool(hit and match)})
        print(report[-1],flush=True)
        if hit and match:
            camera('dictionary-definition-'+term.lower().replace(' ','-'),title+' expanded definition','Gemology',
                   ['Gemology','Gem & Mineral Dictionary',term,title],feature='ref.dictionary',inputs=[term],
                   inspected_labels=current)
        if not hit or not match: break
    (a.folder/'dictionary-consecutive.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
elif a.phase=='dictionary-terms':
    reset()
    workspace_tab('Gemology')
    for term in ('Diamond','Emerald','Flux growth','HPHT','CVD','Hydrothermal'):
        if not seek('Gem & Mineral Dictionary'): break
        fields=[node for node in ui() if node.get('class')=='android.widget.EditText']
        if not fields: break
        x,y,X,Y=map(int,re.findall(r'\d+',fields[0].get('bounds')))
        adb('shell','input','tap',str((x+X)//2),str((y+Y)//2))
        adb('shell','input','text',term.replace(' ','%s'))
        adb('shell','input','keyevent','4')
        time.sleep(.4)
        before=labels()
        candidates={'HPHT':'High-pressure high-temperature','CVD':'Chemical vapor deposition',
          'Hydrothermal':'Hydrothermal growth'}
        expected=candidates.get(term,term)
        result=tap(expected) or tap(term)
        after=labels() if result else before
        print(term, 'selected' if result else 'unverified',after[:35],flush=True)
        if result:
            camera('dictionary-'+term.lower().replace(' ','-'),term+' dictionary lookup','Gemology',
                   ['Gemology','Gem & Mineral Dictionary',term],feature='ref.dictionary',inputs=[term])
        reset()
        workspace_tab('Gemology')
elif a.phase=='jewelry-modes':
    reset()
    workspace_tab('Jewelry')
    tap('Got it')
    if seek("Precious Metals & Jeweler's Lab"):
        tap('Got it')
        before=labels()
        print('Jewelry laboratory',before,flush=True)
        active=next((x for x in before if 'Precious Metal Value Calculator' in x and x.startswith('#1')),None)
        if active:
            camera('precious-metal-value','Precious metal value calculator','Jewelry',
                   ['Jewelry',"Precious Metals & Jeweler's Lab",'Precious Metal Value Calculator'])
        adb('shell','input','swipe','540','1670','540','770','400')
        after=labels()
        print('Precious metal result',after,flush=True)
        if any('639.00' in line or '639.00' in line.replace(',','') for line in after):
            camera('precious-metal-value-result','Precious metal value result','Jewelry',
                   ['Jewelry',"Precious Metals & Jeweler's Lab",'Precious Metal Value Calculator'],
                   inputs=['10.0 g','750‰','USD 2650 per ozt'],outputs=[line for line in after if '639.00' in line])
elif a.phase=='workbench-demo':
    reset()
    workspace_tab('Gemology')
    if seek('Professional Examination Workbench'):
        tap('Got it')
        fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
        if len(fields)>=3:
            type_field(fields[0],'DEMO-045')
            fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
            type_field(fields[2],'Demo oval sapphire ring')
            if tap('Save Dossier'):
                shown=labels()
                print('Workbench demonstration',shown,flush=True)
                if any('Demo oval sapphire ring' in x for x in shown):
                    camera('workbench-demo','Fictional sapphire ring dossier','Gemology',
                           ['Gemology','Professional Examination Workbench','Save Dossier'],
                           feature='lab.examination_workbench',
                           inputs=['DEMO-045','Demo oval sapphire ring'],inspected_labels=shown)
elif a.phase=='specific-views':
    reset()
    workspace_tab('Gemology')
    if seek('Fancy Color Diamond Laboratory') and seek('Description Interpreter'):
        shown=labels()
        if any('Shorthand Interpreter' in text or 'Nomenclature system' in text for text in shown):
            camera('fancy-interpreter-detail','Description and shorthand interpreter','Gemology',
                ['Gemology','Fancy Color Diamond Laboratory','Description Interpreter'],
                feature='lab.fancy_diamond.interpreter',inspected_labels=shown)
    reset()
    workspace_tab('Gemology')
    if seek('Spectroscopy, UV & Refractometer Lab'):
        for _ in range(3):
            nodes=ui()
            if tap('Units & Raman',nodes=nodes):
                shown=labels()
                if any('Raman Shift' in text or 'Spectroscopy Unit' in text for text in shown):
                    camera('optics-raman-detail','Spectroscopy units and Raman shift','Gemology',
                        ['Gemology','Spectroscopy, UV & Refractometer Lab','Units & Raman'],
                        feature='lab.spectroscopy_units',inspected_labels=shown)
                break
            anchor=next((n for n in nodes if n.get('text') in ('Absorption Spectra','UV Fluorescence','Refractometer')),None)
            if anchor is None: break
            g=list(map(int,re.findall(r'\d+',anchor.get('bounds'))))
            y=(g[1]+g[3])//2
            adb('shell','input','swipe','940',str(y),'175',str(y),'350')
elif a.phase=='remaining-features':
    if not a.coverage: p.error('Supply the published feature coverage manifest')
    if a.edition!='Standard': p.error('This capture phase is for Standard Edition only')
    index=json.loads(a.coverage.read_text(encoding='utf8'))['features']
    attempt=a.folder/'feature-attempts.json'
    history=json.loads(attempt.read_text(encoding='utf8')) if attempt.exists() else []
    confirmed_private={'ref.gem_atlas','identify.gemology','identify.quick','identify.mineralogy'}
    adb('shell','cmd','uimode','night','yes' if a.color_scheme=='Dark' else 'no')
    count=0
    for f in index:
        fid=f['id']
        if a.only and not any(fid.startswith(part) for part in a.only.split(',')): continue
        key='feature-'+fid.replace('.','-').replace('_','-')+('-light' if a.color_scheme=='Light' else '')
        if any(q['id']==key for q in shots): continue
        if a.color_scheme=='Dark' and f['screenshot']: continue
        if any(r['id']==key for r in history): continue
        if count>=a.limit: break
        count+=1
        row={'id':key,'feature_id':fid,'result':'unverified'}
        if fid in confirmed_private:
            row['result']='Private scientific data required in Build 45'
        else:
            reset()
            workspace_tab('Discover')
            if tap('Search tools, gems & atlas'):
                fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
                title=f['displayName']
                words=re.findall(r'[A-Za-z][A-Za-z-]*', title.split('(')[0])
                for query in (' '.join(words[:3]),' '.join(words[:1])):
                    if not fields or not query: break
                    type_field(fields[0],query)
                    before=labels()
                    if tap(title):
                        tap('Got it')
                        after=labels()
                        row['screen']=after[:24]
                        if after!=before and len(after)>3 and any('Back'==x for x in after):
                            camera(key,title,'Discover',['Discover','Universal Tool Finder',query,title],
                                theme=a.color_scheme,feature=fid,inspected_labels=after)
                            row['result']='page captured'
                        break
                    tap('Clear')
                    fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
        history.append(row)
        temp=attempt.with_suffix('.tmp')
        temp.write_text(json.dumps(history,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
        temp.replace(attempt)
        print(fid,row['result'],row.get('screen',[])[:5],flush=True)
elif a.phase=='finder':
    plan=[
        ('Birthstones','Birthstones, Anniversaries & Gemstone Traditions','traditions','ref.birthstones_traditions'),
        ('Professional Examination','Unified Professional Examination Workbench','workbench','lab.examination_workbench'),
        ('Offline Help','Offline Help Center & User Guide','help-center','help.center'),
        ('In-App Testing','In-App Testing Assistant','testing-assistant','tool.testing_assistant'),
    ]
    for query,title,key,feature in plan:
        if a.only and key not in a.only.split(','): continue
        reset()
        workspace_tab('Discover')
        if not tap('Search tools, gems & atlas'): continue
        fields=[n for n in ui() if n.get('class')=='android.widget.EditText']
        if not fields: continue
        type_field(fields[0],query)
        if tap(title):
            tap('Got it')
            camera(key,title,'Discover',['Discover','Universal Tool Finder',query,title],feature=feature)
        else: print('unobserved',key,labels(),flush=True)
elif a.phase=='lab-tabs':
    plan=[
        ('Fancy Color Diamond Laboratory','fancy-diamond',
            [('Compare','compare','lab.fancy_diamond.compare'),('Science & Types','science','lab.fancy_diamond.science')]),
        ('Diamond D–Z, Clarity, Cut & Screening','diamond',
            [('Cut & Proportions','proportions',None),('Types & LGD Screening','screening',None)]),
        ('Pearl Laboratory','pearl',
            [('Color & Shapes','color',None),('Weight & Strand','strand','lab.pearl.strand')]),
        ('Spectroscopy, UV & Refractometer Lab','optics',
            [('UV Fluorescence','uv',None),('Refractometer','refractometer',None)]),
        ('Gemstone Encyclopedia & Comparison','gemstones',
            [('Compare (3)','compare',None),('Care & Durability','care',None)]),
        ('Gemstone & Diamond Inclusion Plotter','plotter',
            [('Colored Gemstone','colored',None),('Custom','custom',None)]),
        ('Professional Examination Workbench','workbench',
            [('Gemstones','gemstones',None),('Metals & Build','metals',None),('Condition','condition',None)]),
    ]
    for parent,base,tabs in plan:
        if a.only and base not in a.only.split(','): continue
        reset()
        workspace_tab('Gemology')
        if not seek(parent):
            print('unobserved',parent,flush=True)
            continue
        tap('Got it')
        for tab,marker,feature in tabs:
            if tap(tab):
                camera(base+'-'+marker,parent+' · '+tab,'Gemology',['Gemology',parent,tab],feature=feature)
elif a.phase=='jewelry-inventory':
    if not a.calculator_catalog: p.error('Supply the checked-out calculator metadata JSON')
    catalog=json.loads(a.calculator_catalog.read_text(encoding='utf8'))['calculators']
    reset()
    workspace_tab('Jewelry')
    tap('Got it')
    if not seek("Precious Metals & Jeweler's Lab"): raise RuntimeError('Jewelry calculator entry unavailable')
    tap('Got it')
    cat_alias={'Plating & Surface Treatments':'Plating & Surface'}
    status=a.folder/'jewelry-modes.json'
    reports=json.loads(status.read_text(encoding='utf8')) if status.is_file() else []
    def slide(y,reverse=False):
        x,X=('175','940') if reverse else ('940','175')
        adb('shell','input','swipe',x,str(y),X,str(y),'350')
        time.sleep(.4)
    def centerline(node):
        g=list(map(int,re.findall(r'\d+',node.get('bounds'))))
        return (g[1]+g[3])//2
    def find_text(nodes, cond):
        return [n for n in nodes if n.get('package')==pkg and cond(n.get('text') or '')]
    remaining=a.limit
    other_ids=set()
    if a.folder.name in ('standard','standard-extras'):
        sibling=a.folder.parent/('standard-extras' if a.folder.name=='standard' else 'standard')/'capture.json'
        if sibling.is_file():
            other_ids={s['id'] for s in json.loads(sibling.read_text(encoding='utf8'))}
    for cat in dict.fromkeys(row['category'] for row in catalog):
        if a.only and cat not in a.only.split(','): continue
        target=cat_alias.get(cat,cat)
        for _ in range(7):
            nodes=ui()
            if tap(target,nodes=nodes): break
            candidates=find_text(nodes,lambda t:t in set(cat_alias.values())|{row['category'] for row in catalog})
            if not candidates: break
            slide(centerline(candidates[0]))
        for row in (r for r in catalog if r['category']==cat):
            key='jewelry-'+row['id'].replace('_','-')
            if key+'-result' in other_ids or any(i['id']==key+'-result' for i in shots): continue
            if row['id']=='pm_value' and ('precious-metal-value-result' in other_ids or any(i['id']=='precious-metal-value-result' for i in shots)): continue
            if not a.panels and any(i['id']==key for i in shots) and any(r['id']==row['id'] and r.get('result_panel') for r in reports): continue
            if remaining<=0: sys.exit(0)
            remaining-=1
            reports[:]=[r for r in reports if r['id']!=row['id']]
            prefix=f"#{row['num']} "
            selected_prefix=f"#{row['num']} ·"
            chosen=False
            for _ in range(9):
                nodes=ui()
                if find_text(nodes,lambda t:t.startswith(selected_prefix)):
                    chosen=True
                    break
                chips=find_text(nodes,lambda t:re.match(r'^#\d+ (?!·)',t))
                matching=next((n for n in chips if n.get('text','').startswith(prefix)),None)
                if matching is not None:
                    chosen=tap(matching.get('text'),nodes=nodes)
                    break
                if not chips: break
                first=int(re.match(r'^#(\d+)',chips[0].get('text'))[1])
                slide(centerline(chips[0]),reverse=row['num']<first)
            visible=labels() if chosen else []
            verified=any(x.startswith(selected_prefix) for x in visible)
            reports.append({'id':row['id'],'mode':row['name'],'opened':verified})
            print(row['id'], 'opened' if verified else 'unverified',flush=True)
            if verified:
                key='jewelry-'+row['id'].replace('_','-')
                path=['Jewelry',"Precious Metals & Jeweler's Lab",cat,row['name']]
                if key not in other_ids and not any(i['id']==key for i in shots):
                    camera(key,row['name'],'Jewelry',path,inspected_labels=visible)
                for _ in range(3):
                    if 'Copy Result' in visible: break
                    if any('valid measurements' in text.lower() for text in visible): break
                    adb('shell','input','swipe','540','1540','540','1040','320')
                    visible=labels()
                if 'Copy Result' in visible:
                    ending=visible.index('Copy Result')
                    formula=next((i for i,text in enumerate(visible[:ending]) if text.startswith('Formula:')),ending)
                    observed=visible[max(0,formula-7):formula]
                    reports[-1]['result_panel']=True
                    reports[-1]['visible_result_text']=observed
                    camera(key+'-result',row['name']+' result','Jewelry',path,outputs=observed,inspected_labels=visible)
                    print(row['id'],'result panel',observed,flush=True)
                    # Restore the calculator chips for the next selection.
                adb('shell','input','swipe','540','650','540','1930','300')
                adb('shell','input','swipe','540','650','540','1930','300')
            pending=status.with_suffix('.tmp')
            pending.write_text(json.dumps(reports,indent=2)+'\n',encoding='utf8')
            pending.replace(status)
else:
    targets=[
        ('Gemology','Gem & Mineral Dictionary','dictionary','ref.dictionary'),
        ('Gemology','Gem Property Atlas','property-atlas',None),
        ('Gemology','Fancy Color Diamond Laboratory','fancy-diamond','lab.fancy_diamond'),
        ('Gemology','Pearl Laboratory','pearls','lab.pearl'),
        ('Gemology','Gemstone Encyclopedia & Comparison','gemstone-encyclopedia','ref.gemstone_encyclopedia'),
        ('Gemology','Diamond D–Z, Clarity, Cut & Screening','diamond-grading','lab.diamond_grading'),
        ('Gemology','Colored Stone Clarity, Cut & Plotter','colored-stone-clarity','lab.colored_stone_clarity'),
        ('Gemology','Spectroscopy, UV & Refractometer Lab','optics-lab','lab.absorption_spectra'),
        ('Gemology','Treatments, Synthetics & Simulants','treatments','lab.treatments_synthetics'),
        ('Gemology','Gemstone Origins & Optical Phenomena','origins','ref.origins_atlas'),
        ('Gemology','Gemstone Trade Color Terminology','trade-color','ref.trade_color_terms'),
        ('Gemology','Jewelry History Atlas','jewelry-history','history.jewelry_atlas'),
        ('Gemology','Birthstones, Anniversaries & Traditions','traditions','ref.birthstones_traditions'),
        ('Gemology','Jewelry Period Identification Assistant','period-assistant','history.period_assistant'),
        ('Gemology','Interactive Knowledge Maps','knowledge-maps','maps.explorer'),
        ('Gemology','Jewelry Design, Settings & Anatomy Atlas','jewelry-design','atlas.jewelry_styles'),
        ('Jewelry',"Precious Metals & Jeweler's Lab",'jewelry-engineering',None),
        ('Gemology','Professional Examination Workbench','workbench','lab.examination_workbench'),
        ('Gemology','Specific Gravity Calculator','specific-gravity',None),
        ('Gemology','Gemstone Weight Estimator','weight-estimator',None),
        ('Tools','Gemstone & Diamond Inclusion Plotter','inclusion-plotter',None),
        ('Tools','Unit Converter','unit-converter',None),
    ]
    if a.edition == 'Private Scientific': targets=targets[:2]
    for workspace,name,key,feature in targets:
        if a.only and key not in a.only.split(','): continue
        reset()
        workspace_tab(workspace)
        if seek(name):
            tap('Got it')
            camera(key,name,workspace,[workspace,name],feature=feature)
        else:
            print('unobserved',key,labels()[:15],flush=True)
