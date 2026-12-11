'use strict';
const get = id => document.getElementById(id);
const repo = 'https://github.com/roshanravan/MineralAtlas/blob/main/';
const reference = path => repo + (path.startsWith('../') ? 'docs/' + path.slice(3) : 'docs/illustrated/' + path);
const node = (tag, text) => Object.assign(document.createElement(tag), text ? {textContent:text} : {});
const link = (name, href) => Object.assign(node('a',name),{href});
const options = (select, values) => {
  select.replaceChildren(new Option('All',''), ...[...new Set(values.filter(Boolean))].sort().map(v=>new Option(v,v)));
};
const query = id => get(id).value.toLowerCase().trim().split(/\s+/).filter(Boolean);
const matches = (words,...fields) => words.every(word=>fields.join(' ').toLowerCase().includes(word));
const card = title => {const el=node('article'); el.className='card'; el.append(node('h3',title));return el;};
const image = (src,alt) => Object.assign(node('img'),{src,alt,loading:'lazy',decoding:'async'});
fetch('catalog.json').then(r=>{if(!r.ok) throw Error(r.status);return r.json();}).then(init).catch(()=>{
 get('error').textContent='The interactive catalog could not load. The GitHub documentation remains available.';
});
function init({features,modes,screens,videos,docs}) {
  const byImage = new Map(screens.map(s=>[s.image,s]));
  const group = f => f.id.split('.')[0];
  const featureLabels = {lab:'Laboratories',calc:'Calculators',identify:'Identification',ref:'Reference',history:'Jewelry history',atlas:'Atlases',tool:'Professional tools',pub:'Educational resources',beta:'Testing and feedback',maps:'Knowledge maps',help:'Help'};
  const featureCategory = f => featureLabels[group(f)] || group(f);
  options(get('feature-filter'),features.map(featureCategory));
  const featureRender = () => {
    const category=get('feature-filter').value;
    const list=features.filter(f=>(!category||featureCategory(f)===category)&&matches(query('feature-query'),f.displayName,f.description,f.id));
    get('feature-count').textContent=list.length+' matching features';
    get('feature-list').replaceChildren(...list.map(f=>{
      const el=card(f.displayName);
      el.append(node('p',f.description),node('p',f.edition.replaceAll('_',' ').toLowerCase()));
      const shot=f.screenshot&&byImage.get(f.screenshot.split('/').at(-1));
      if(shot) {const a=link('','#gallery');a.append(image('assets/screens/'+shot.image,shot.title));a.onclick=()=>openShot(shot.id);el.append(a);}
      el.append(link('Feature documentation',reference(f.documentation)));
      if(f.operating_instructions) el.append(' · ',link('Operating instructions',reference(f.operating_instructions)));
      if(f.example) el.append(' · ',link('Worked example',reference(f.example)));
      return el;
    }));
  };
  get('feature-query').oninput=featureRender;
  get('feature-filter').onchange=featureRender;
  document.querySelectorAll('[data-workspace]').forEach(a=>a.onclick=()=>{get('feature-filter').value=featureLabels[a.dataset.workspace]||'';featureRender();});
  const subject = s => {
    const id=s.feature_id||'';
    if(id.includes('workbench')) return 'Examination Workbench';
    if(id.includes('diamond')||id.includes('cut_library')) return 'Diamond science';
    if(id.includes('pearl')) return 'Pearl science';
    if(id.includes('color')||id.includes('gemstone')||id.includes('treatment')) return 'Colored gemstones';
    if(id.startsWith('identify')||id.includes('gem_atlas')||s.workspace==='Identify') return 'Identification';
    if(s.workspace==='Explore'||id.includes('mineral')||id.includes('mohs')||id.includes('crystals')) return 'Mineralogy';
    if(s.workspace==='Jewelry'||s.calculation_mode_id) return 'Jewelry engineering';
    return s.workspace==='Gemology'?'Gemology':'Application';
  };
  options(get('shot-workspace'),screens.map(s=>s.workspace));
  options(get('shot-subject'),screens.map(subject));
  options(get('shot-theme'),screens.map(s=>s.theme));
  let active=[], current=0, timer=null, touch=null;
  const stop=()=>{clearInterval(timer);timer=null;get('play').textContent='Play slideshow';};
  function show() {
    const s=active[current];
    get('shot-index').textContent=s?(current+1)+' of '+active.length:'No matching screenshots';
    get('shot').hidden=!s;
    get('shot-title').textContent=s?.title||'';
    get('shot-description').textContent=s?[s.workspace,subject(s),s.theme+' theme',s.edition+' Edition',s.version+' · Build '+s.build].join(' · '):'';
    get('shot-detail').textContent=s?.observed_issue||s?.outputs?.join(' · ')||'';
    get('shot-doc').hidden=!s;
    for(const id of ['previous','next','play','zoom']) get(id).disabled=!s||(active.length<2&&id!=='zoom');
    if(!s) return;
    get('shot').src='assets/screens/'+s.image;
    get('shot').alt=s.title;
    get('shot-doc').href=reference(s.documentation==='README.md'?'screenshots/README.md':s.documentation.replace(/^\.\.\//,''));
    [...get('thumbs').children].forEach((b,i)=>b.setAttribute('aria-current',String(i===current)));
  }
  function filter() {
    stop();current=0;
    active=screens.filter(s=>[['shot-workspace',s.workspace],['shot-subject',subject(s)],['shot-theme',s.theme]].every(([id,value])=>!get(id).value||get(id).value===value));
    get('thumbs').replaceChildren(...active.map((s,i)=>{
      const b=node('button');b.setAttribute('aria-label','Open '+s.title);b.append(image('assets/thumbs/'+s.image,''));b.onclick=()=>{current=i;stop();show();};return b;
    }));show();
  }
  function openShot(id) {
    ['shot-workspace','shot-subject','shot-theme'].forEach(k=>get(k).value='');
    filter();current=Math.max(0,active.findIndex(s=>s.id===id));show();
  }
  const move=delta=>{if(!active.length)return;current=(current+delta+active.length)%active.length;show();};
  ['shot-workspace','shot-subject','shot-theme'].forEach(id=>get(id).onchange=filter);
  get('previous').onclick=()=>{stop();move(-1);};
  get('next').onclick=()=>{stop();move(1);};
  get('play').onclick=()=>{if(timer){stop();return;}timer=setInterval(()=>move(1),4500);get('play').textContent='Pause slideshow';};
  get('zoom').onclick=()=>{const s=active[current];stop();get('full-image').src='assets/screens/'+s.image;get('full-image').alt=s.title;get('full').showModal();};
  get('viewer').addEventListener('keydown',e=>{if(!['ArrowLeft','ArrowRight'].includes(e.key))return;e.preventDefault();stop();move(e.key==='ArrowLeft'?-1:1);});
  get('viewer').addEventListener('touchstart',e=>{touch=e.changedTouches[0].clientX;},{passive:true});
  get('viewer').addEventListener('touchend',e=>{if(touch===null)return;const delta=e.changedTouches[0].clientX-touch;touch=null;if(Math.abs(delta)>50){stop();move(delta>0?-1:1);}},{passive:true});
  options(get('calc-filter'),modes.map(m=>m.category));
  function calcRender() {
    const list=modes.filter(m=>(!get('calc-filter').value||m.category===get('calc-filter').value)&&matches(query('calc-query'),m.name,m.category,m.id,m.inputs,m.outputs));
    get('calc-count').textContent=list.length+' matching modes';
    get('calc-list').replaceChildren(...list.map(m=>{
      const d=node('details');d.append(node('summary',m.name),node('p',m.category),node('p',m.inputs),node('p',m.outputs));
      const ex=m.runtime_comparison||m.independent_example;
      if(ex) d.append(node('p','Example: '+ex.inputs+' → '+ex.expected));
      d.append(link('Operating guide',reference(m.documentation)),' · ',link('Formula reference',reference(m.formula)));
      if(m.result_screenshot) d.append(' · ',link('Result screenshot',reference(m.result_screenshot)));
      return d;
    }));
  }
  get('calc-query').oninput=calcRender;get('calc-filter').onchange=calcRender;
  options(get('video-filter'),videos.map(v=>v.category));
  const tutorialWorkspace = category => ({
    'Getting started':'Discover', 'Mineralogy':'Explore', 'Identification':'Identify',
    'Gemological calculators':'Tools', 'Diamond science':'Gemology',
    'Colored gemstones':'Gemology', 'Pearl laboratory':'Gemology',
    'Examination workbench':'Gemology'
  })[category] || 'Jewelry';
  options(get('video-workspace'),videos.map(v=>tutorialWorkspace(v.category)));
  options(get('video-playlist'),videos.filter(v=>v.youtube_playlist).map(v=>v.playlist_title));
  const completedPrimary = videos.filter(v => v.status.startsWith('Completed primary tutorial')).length;
  const completedModes = videos.filter(v => v.status.startsWith('Completed calculator demonstration')).length;
  const publicTutorials = videos.filter(v => v.publication === 'Public' && v.youtube_id).length;
  get('production-status').textContent = `${completedPrimary} of 41 primary tutorials complete in Standard Edition · ${completedModes} of 60 calculator demonstrations complete · ${publicTutorials} public YouTube videos. Full completed files are in the local owner pack.`;
  function videoRender(){
    const list=videos.filter(v=>(!get('video-filter').value||v.category===get('video-filter').value)&&(!get('video-workspace').value||tutorialWorkspace(v.category)===get('video-workspace').value)&&(!get('video-playlist').value||v.playlist_title===get('video-playlist').value)&&matches(query('video-query'),v.title,v.category,v.id,v.scientific_verification||''));
    get('video-count').textContent=list.length+' matching tutorials and demonstrations';
    get('video-list').replaceChildren(...list.map(v=>{
      const el=card(v.id+' · '+v.title);
      const published = v.publication === 'Public' && /^[A-Za-z0-9_-]{11}$/.test(v.youtube_id || '');
      const url = published ? 'https://www.youtube.com/watch?v=' + v.youtube_id : '';
      if (published) {
        const poster = node('button');
        poster.className = 'video-poster';
        poster.setAttribute('aria-label', 'Play ' + v.title);
        poster.append(image(v.thumbnail || 'https://i.ytimg.com/vi/' + v.youtube_id + '/hqdefault.jpg', v.title));
        poster.onclick = () => {
          const player = node('iframe');
          player.className = 'video-player';
          player.title = v.title;
          player.loading = 'lazy';
          player.src = 'https://www.youtube-nocookie.com/embed/' + v.youtube_id;
          player.allowFullscreen = true;
          poster.replaceWith(player);
        };
        el.append(poster);
      } else if (v.thumbnail) el.append(image(v.thumbnail,v.title+' tutorial thumbnail'));
      el.append(node('p',v.category+' · '+(published?'Public on YouTube':v.status)+(v.duration?' · '+v.duration+' s':'')),link('Tutorial and related documentation',reference(v.documentation)));
      if(published && v.scientific_verification)el.append(node('p',v.scientific_verification));
      if(v.preview)el.append(' · ',link('Recorded preview',v.preview));
      if(published)el.append(' · ',link('Watch on YouTube',url));
      if(published && /^[A-Za-z0-9_-]+$/.test(v.youtube_playlist || ''))el.append(' · ',link(v.playlist_title,'https://www.youtube.com/playlist?list='+v.youtube_playlist));
      return el;
    }));
  }
  get('video-workspace').onchange=videoRender;get('video-playlist').onchange=videoRender;
  get('video-query').oninput=videoRender;get('video-filter').onchange=videoRender;
  get('doc-links').replaceChildren(...docs.map(([title,url])=>{const a=link(title,url);a.className='card';return a;}));
  featureRender();filter();calcRender();videoRender();
}
