"""Build the public Pages bundle from the documentation manifests."""
from pathlib import Path
from PIL import Image
import argparse,json,re,shutil,subprocess,sys
p=argparse.ArgumentParser()
p.add_argument('repo',type=Path)
p.add_argument('output',type=Path)
a=p.parse_args()
docs=a.repo/'docs/illustrated'
site=docs/'website'
out=a.output
out.mkdir(parents=True,exist_ok=True)
for gen in (site/'concierge/build_knowledge_index.py', a.repo/'docs/web/concierge/build_knowledge_index.py'):
 if gen.exists():
  subprocess.run([sys.executable,str(gen)],cwd=str(a.repo),check=True,stdout=subprocess.DEVNULL)
for n in ('index.html','privacy.html','site.css','site.js'):
 shutil.copyfile(site/n,out/n)
concierge_dir=site/'concierge'
if concierge_dir.exists():
 (out/'concierge').mkdir(parents=True,exist_ok=True)
 for n in ('assistant-config.json','knowledge-index.json','knowledge-manifest.json','concierge-rag.js','concierge-adapter.js','concierge-widget.js','concierge-widget.css'):
  src_file=concierge_dir/n
  if src_file.exists():
   shutil.copyfile(src_file,out/'concierge'/n)
web_dir=a.repo/'docs/web'
if web_dir.exists():
 def _ignore_web_dev(dirpath,names):
  if Path(dirpath).name=='concierge':
   return [x for x in names if x in ('build_knowledge_index.py','test_concierge.py','curated-faq.json','persona-and-rules.md','README.md','worker','tests','__pycache__')]
  return []
 shutil.copytree(web_dir,out/'web',dirs_exist_ok=True,ignore=_ignore_web_dev)
for sub in ('assets/screens','assets/thumbs','assets/gemcolor','assets/classic_cuts','thumbnails','previews'):
 (out/sub).mkdir(parents=True,exist_ok=True)
shutil.copyfile(docs/'mineralatlas-logo.png',out/'assets/logo.png')
shutil.copyfile(docs/'videos/social-preview.png',out/'assets/social-preview.png')
gemcolor_dir=docs/'gemcolor'
if gemcolor_dir.exists():
 for img in sorted(gemcolor_dir.glob('*.png')):
  shutil.copyfile(img,out/'assets/gemcolor'/img.name)
classic_cuts_dir=docs/'classic_cuts'
if classic_cuts_dir.exists():
 for img in sorted(classic_cuts_dir.glob('*.webp')):
  shutil.copyfile(img,out/'assets/classic_cuts'/img.name)
coverage=json.loads((docs/'feature-coverage.json').read_text(encoding='utf8'))
screens=json.loads((docs/'screenshots/manifest.json').read_text(encoding='utf8'))
videos=json.loads((docs/'videos/VIDEO_MANIFEST.json').read_text(encoding='utf8'))
manual=(docs/'JEWELRY_CALCULATORS.md').read_text(encoding='utf8')
for m in coverage['calculation_modes']:
 anchor=m['id'].replace('_','-')
 detail=manual.split('<a id="'+anchor+'"></a>',1)[1].split('<a id=',1)[0]
 for key,label in [('inputs','Inputs and controls'),('outputs','Outputs')]:
  found=re.search(r'\*\*'+label+r':\*\*\s*(.+)',detail)
  m[key]=found[1] if found else ''
 if m.get('independent_example'):
  m['independent_example'].pop('displayed',None)
for s in screens:
 name=s['image']
 if not ((s['edition']=='Standard' and s['build']==45) or (s['edition']=='Full' and s['build'] in (57,64))) or not re.fullmatch('[a-z0-9-]+[.]webp',name):
  raise RuntimeError('Unapproved gallery record')
 p=docs/'screenshots'/name
 shutil.copyfile(p,out/'assets/screens'/name)
 with Image.open(p) as im:
  im.thumbnail((95,211))
  im.save(out/'assets/thumbs'/name,format='WEBP',quality=76)
for v in videos:
 if v.get('publication')=='Public':
  if not re.fullmatch(r'[A-Za-z0-9_-]{11}',v.get('youtube_id','')) or not v.get('thumbnail'):
   raise RuntimeError('Public tutorial requires a valid YouTube ID and site-local thumbnail')
 for key in ('thumbnail','preview'):
  if not v.get(key): continue
  directory='thumbnails' if key=='thumbnail' else 'previews'
  allowed_name = directory + '/video-' + re.escape(v['id']) + (r'\.webp' if key=='thumbnail' else r'\.gif')
  if not re.fullmatch(allowed_name,v[key]):
   raise RuntimeError('Unapproved video asset path')
  if key=='thumbnail' and v.get('publication')=='Public':
   with Image.open(docs/'videos'/v[key]) as poster:
    if poster.width * 9 != poster.height * 16 or poster.format != 'WEBP':
     raise RuntimeError('Public tutorial thumbnail must be a 16:9 WebP')
    poster.verify()
  shutil.copyfile(docs/'videos'/v[key],out/v[key])
base='https://github.com/roshanravan/MineralAtlas/blob/main/'
links=[('Getting started','docs/MINERALATLAS_USER_GUIDE.md'),('Illustrated manual','docs/illustrated/README.md'),
 ('Feature catalog','docs/FEATURE_CATALOG.md'),('Operating instructions','docs/illustrated/OPERATING_INSTRUCTIONS.md'),
 ('Scientific formulas','docs/illustrated/SCIENTIFIC_FORMULA_REFERENCE.md'),('Practical examples','docs/PRACTICAL_EXAMPLES.md'),
 ('Workspaces and scientific tools','docs/illustrated/REGISTERED_FEATURE_INDEX.md'),
 ('Examination Workbench','docs/illustrated/REGISTERED_FEATURE_INDEX.md#lab-examination-workbench'),
 ('Roadmap','ROADMAP.md'),('Runtime observations','docs/illustrated/RUNTIME_OBSERVATION_REPORT.md'),('12-Track Professional Tutorials','docs/tutorials/README.md'),('Workspace Role Picker & Copy-to-Clipboard Guide','docs/tutorials/12_workspace_roles_and_clipboard.md'),('AML / KYC Dealer Compliance Workbench v2 Guide','docs/tutorials/10_aml_kyc_companion.md'),('Cross-Tool Workflows','docs/CROSS_TOOL_WORKFLOWS.md'),('Backup, Migration & Security','docs/BACKUP_MIGRATION_PRIVACY_SECURITY.md'),('Jewelry Data Requirements Audit','docs/JEWELRY_DATA_REQUIREMENTS_AUDIT.md'),('v1.8.2 Release Notes (Play Store Readiness, R8 & FileProvider Fix)','docs/RELEASE_1.8.2.md'),('v1.8.1 Release Notes (Role Picker & Search Guardrails)','docs/RELEASE_1.8.1.md'),('v1.8.0 Release Notes (Role Workspaces, Clipboard & AML/KYC v2)','docs/RELEASE_1.8.0.md'),('v1.7.2 Release Notes (Classic Diamond Illustrations)','docs/RELEASE_1.7.2.md'),('v1.7.1 Release Notes (Responsive UI Update)','docs/RELEASE_1.7.1.md'),('v1.7.0 Release Notes (GemColor Science)','docs/RELEASE_1.7.0.md'),('v1.5.0 Release Notes','docs/RELEASE_1.5.0.md'),('License','LICENSE')]
revision='529d6f1c41c4d80a13b1902ae44592e7fb2e7568'
docs_links=[[name,(base if (a.repo/path.split('#')[0]).exists() else base.replace('/main/','/'+revision+'/'))+path] for name,path in links]
payload={'features':coverage['features'],'modes':coverage['calculation_modes'],'screens':screens,'videos':videos,'docs':docs_links}
payload['docs'].append(['Master Tutorial Register',base+'docs/illustrated/MASTER_TUTORIAL_REGISTER.md'])
(out/'catalog.json').write_text(json.dumps(payload,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf8')
(out/'.nojekyll').touch()
print(f"{len(payload['features'])} features, {len(payload['modes'])} calculation modes, {len(screens)} screenshots, {len(videos)} video entries")
