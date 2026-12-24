'use strict';
const get = id => document.getElementById(id);

/* ── WearCast-style 4-Mode Theme Switcher (System / Light / Dark / AMOLED) ── */
(function initThemeSwitcher() {
  const select = get('theme');
  const STORAGE_KEY = 'mineralatlas-theme';
  const VALID = new Set(['light', 'dark', 'amoled']);
  const apply = value => {
    if (VALID.has(value)) document.documentElement.dataset.theme = value;
    else delete document.documentElement.dataset.theme;
  };
  let saved = '';
  try { saved = localStorage.getItem(STORAGE_KEY) || ''; } catch {}
  if (!VALID.has(saved)) saved = '';
  apply(saved);
  if (select) {
    select.value = saved;
    select.addEventListener('change', () => {
      const next = VALID.has(select.value) ? select.value : '';
      apply(next);
      try {
        if (next) localStorage.setItem(STORAGE_KEY, next);
        else localStorage.removeItem(STORAGE_KEY);
      } catch {}
    });
  }
  window.addEventListener('storage', e => {
    if (e.key !== STORAGE_KEY) return;
    const next = VALID.has(e.newValue || '') ? e.newValue : '';
    apply(next);
    if (select) select.value = next;
  });
})();

/* ── Official 48-Second App Preview Video (Privacy-First Click-to-Play) ── */
(function initPreviewVideo() {
  const btn = get('preview-video-btn');
  if (!btn) return;
  btn.addEventListener('click', () => {
    const iframe = document.createElement('iframe');
    iframe.className = 'video-player';
    iframe.title = 'MineralAtlas v1.8.2 Official 48-Second App Preview';
    iframe.src = 'https://www.youtube-nocookie.com/embed/qoy-iZByBxg?autoplay=1&rel=0';
    iframe.allow = 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture';
    iframe.allowFullscreen = true;
    btn.replaceWith(iframe);
  });
})();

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
  const categories = {LABORATORY:'Laboratories',CALCULATOR:'Calculators',IDENTIFICATION:'Identification',REFERENCE_ATLAS:'Reference',JEWELRY_HISTORY:'Jewelry history',KNOWLEDGE_MAPS:'Knowledge maps',DICTIONARY_TERMINOLOGY:'Dictionary & terms',PUBLICATIONS:'Educational resources',BETA_FEEDBACK:'Testing and feedback'};
  const featureCategory = f => categories[f.category] || featureLabels[group(f)] || group(f);
  const featureById = new Map(features.map(f => [f.id, f]));
  options(get('feature-filter'),features.map(featureCategory));
  const featureRender = () => {
    const category=get('feature-filter').value;
    const list=features.filter(f=>(!category||featureCategory(f)===category)&&matches(query('feature-query'),f.displayName,f.description,f.id));
    get('feature-count').textContent=list.length+' matching features';
    get('feature-list').replaceChildren(...list.map(f=>{
      const el=card(f.displayName);
      el.id = 'feature-' + f.id;
      el.append(node('p',f.description));
      const shot=f.screenshot&&byImage.get(f.screenshot.split('/').at(-1));
      if(shot) {const a=link('','#gallery');a.append(image('assets/screens/'+shot.image,shot.title));a.onclick=()=>openShot(shot.id);el.append(a);}
      el.append(link('Feature documentation',reference(f.documentation)));
      if(f.current_documentation) el.append(' · ',link('Current release guide',reference(f.current_documentation)));
      if(f.operating_instructions) el.append(' · ',link('Operating instructions',reference(f.operating_instructions)));
      if(f.example) el.append(' · ',link('Worked example',reference(f.example)));
      const related = (f.relatedFeatureIds || []).map(id => featureById.get(id)).filter(Boolean);
      if (related.length) {
        const group = node('p','Related: ');
        related.forEach((target, i) => {
          const anchor = link(target.displayName, '#feature-' + target.id);
          anchor.onclick = () => {
            get('feature-filter').value = '';
            get('feature-query').value = target.id;
            featureRender();
          };
          if(i) group.append(' · ');
          group.append(anchor);
        });
        el.append(group);
      }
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
  get('zoom').onclick=()=>{const s=active[current];stop();get('full-image').src='assets/screens/'+s.image;get('full-image').alt=s.title;const cap=get('full-caption');if(cap)cap.textContent=s.title;get('full').showModal();};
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
  const playlistLinks = [...get('youtube-playlists').querySelectorAll('a')];
  const playlistRegistry = new Map(playlistLinks.map(a => [a.textContent, a.href]));
  options(get('video-playlist'), [...playlistRegistry.keys()]);
  const isPublished = v => v.publication === 'Public' && /^[A-Za-z0-9_-]{11}$/.test(v.youtube_id || '');
  const isCalculator = v => (v.tutorial_kind || (v.status.startsWith('Completed calculator demonstration') ? 'calculator' : 'comprehensive')) === 'calculator';
  const publicVideos = videos.filter(isPublished);
  const calculatorCount = publicVideos.filter(isCalculator).length;
  get('production-status').textContent = `${publicVideos.length} publicly available videos · ${publicVideos.length-calculatorCount} comprehensive tutorials · ${calculatorCount} calculator demonstrations · ${playlistRegistry.size} playlist categories`;

  function makeVideoPoster(v, eager) {
    const poster = node('button');
    poster.className = 'video-poster';
    poster.type = 'button';
    poster.setAttribute('aria-label', 'Play ' + v.title);
    const frame = node('span');
    frame.className = 'video-poster-frame';
    frame.dataset.state = 'loading';
    const indicator = node('span', 'Loading thumbnail…');
    indicator.className = 'video-poster-placeholder';
    indicator.setAttribute('aria-hidden', 'true');
    const img = Object.assign(node('img'), {
      alt: v.title + ' tutorial thumbnail', width: 640, height: 360,
      loading: eager ? 'eager' : 'lazy', decoding: 'async'
    });
    const remote = 'https://i.ytimg.com/vi/' + v.youtube_id + '/hqdefault.jpg';
    let remoteAttempted = !v.thumbnail;
    img.onload = () => { frame.dataset.state = 'ready'; indicator.hidden = true; };
    img.onerror = () => {
      if (!remoteAttempted) {
        remoteAttempted = true;
        img.src = remote;
        return;
      }
      img.hidden = true;
      frame.dataset.state = 'fallback';
      indicator.hidden = false;
      indicator.replaceChildren(image('assets/logo.png', ''), node('span', 'MineralAtlas · Play tutorial'));
    };
    frame.append(img, indicator);
    poster.append(frame);
    img.src = v.thumbnail || remote;
    poster.onclick = () => {
      const player = node('iframe');
      player.className = 'video-player';
      player.title = v.title;
      player.loading = 'lazy';
      player.src = 'https://www.youtube-nocookie.com/embed/' + v.youtube_id;
      player.allowFullscreen = true;
      poster.replaceWith(player);
    };
    return poster;
  }

  function publicCard(v, eager) {
    const el = card(v.title);
    el.classList.add('tutorial-card');
    el.append(makeVideoPoster(v, eager));
    el.append(node('p', v.category + ' · Public on YouTube' + (v.duration ? ' · ' + v.duration + ' s' : '')));
    const recorded = [v.version, v.build ? 'Build ' + v.build : ''].filter(Boolean).join(' · ');
    if (recorded) {
      const compatibility = v.compatibility_status === 'historical-unverified' ? ' · Current release compatibility unverified' :
        v.compatibility_status === 'verified-current' ? ' · Verified against current release' : '';
      const version = node('p', 'Recorded: ' + recorded + compatibility);
      version.className = 'tutorial-version';
      el.append(version);
    }
    if (v.scientific_verification) el.append(node('p', v.scientific_verification));
    el.append(link('Watch on YouTube', 'https://www.youtube.com/watch?v=' + v.youtube_id),
      ' · ', link('Tutorial and related documentation', reference(v.documentation)));
    if (v.preview) el.append(' · ', link('Recorded preview', v.preview));
    if (playlistRegistry.has(v.playlist_title)) el.append(' · ', link(v.playlist_title, playlistRegistry.get(v.playlist_title)));
    return el;
  }

  function videoRender() {
    const selectedPlaylist = get('video-playlist').value;
    const matchesFilters = v => (!get('video-filter').value || v.category === get('video-filter').value) &&
      (!get('video-workspace').value || tutorialWorkspace(v.category) === get('video-workspace').value) &&
      matches(query('video-query'), v.title, v.category, v.id, v.scientific_verification || '');
    const list = publicVideos.filter(v => matchesFilters(v) && (!selectedPlaylist || v.playlist_title === selectedPlaylist));
    const primary = list.filter(v => !isCalculator(v));
    const calculators = list.filter(isCalculator);
    get('video-count').textContent = list.length + ' matching public videos';
    get('video-comprehensive-group').hidden = !primary.length;
    get('video-calculator-group').hidden = !calculators.length;
    get('video-comprehensive').replaceChildren(...primary.map((v, i) => publicCard(v, i < 6)));
    get('video-calculators').replaceChildren(...calculators.map((v, i) => publicCard(v, i + primary.length < 6)));
    get('video-empty').hidden = !!list.length;
    get('video-empty').textContent = selectedPlaylist && !publicVideos.some(v => v.playlist_title === selectedPlaylist)
      ? 'Public tutorials are not currently available in this playlist.'
      : 'No public tutorials match these filters.';
    const additional = videos.filter(v => !isPublished(v) && matchesFilters(v) &&
      (!selectedPlaylist || v.playlist_title === selectedPlaylist ||
        (v.category === 'Identification' && selectedPlaylist.endsWith('Gemstone Identification'))));
    get('video-additional-count').textContent = '(' + additional.length + ')';
    get('video-additional-empty').hidden = !!additional.length;
    get('video-additional-list').replaceChildren(...additional.map(v => {
      const el = card(v.title);
      el.classList.add('tutorial-additional-card');
      el.append(node('p', v.category + ' · Public tutorial unavailable'),
        link('Related documentation', reference(v.documentation)));
      return el;
    }));
  }
  get('video-workspace').onchange=videoRender;get('video-playlist').onchange=videoRender;
  get('video-query').oninput=videoRender;get('video-filter').onchange=videoRender;
  get('doc-links').replaceChildren(...docs.map(([title,url])=>{const a=link(title,url);a.className='card';return a;}));
  featureRender();filter();calcRender();videoRender();
}

/* ── MineralAtlas v1.8.2 Animated 3-Smartphone Hero Showcase Controller ── */
(function initHeroShowcase() {
  const root = get('hero-showcase');
  if (!root) return;

  const PLAYLISTS = {
    left: {
      domain: 'Discover & Mineralogy',
      intervalMs: 3900,
      initialDelayMs: 1400,
      slides: [
        { img: 'v182-discover-role-picker.webp', ver: 'v1.8.2 Build 64', label: 'Discover Hub & Role Picker (v1.8.2)', alt: 'MineralAtlas v1.8.2 Build 64 Discover Hub with Workspace Role Picker and Universal Search' },
        { img: 'v182-role-picker-menu.webp', ver: 'v1.8.2 Build 64', label: '5 Soft-Prioritized Roles (v1.8.2)', alt: 'MineralAtlas v1.8.2 Build 64 Workspace Role Picker menu showing all 5 roles' },
        { img: 'v150-hero-mineralogy.webp', ver: 'v1.5.0 Build 57', label: 'Mineralogy Database (4,144 Species)', alt: 'MineralAtlas v1.5.0 Build 57 Mineralogy database with 4,144 mineral species and photographs' },
        { img: 'v150-hero-gemstone-encyclopedia.webp', ver: 'v1.5.0 Build 57', label: 'Gemstone Encyclopedia (91 Profiles)', alt: 'MineralAtlas v1.5.0 Build 57 Gemstone Encyclopedia with 91 gemstone profiles and comparison' },
        { img: 'v150-hero-identification.webp', ver: 'v1.5.0 Build 57', label: 'Advanced Gemstone Identification', alt: 'MineralAtlas v1.5.0 Build 57 Advanced Gemstone Identification diagnostic filter' },
      ],
    },
    center: {
      domain: 'Scientific Laboratories',
      intervalMs: 4600,
      initialDelayMs: 2800,
      slides: [
        { img: 'v182-colorlab-telemetry-copy.webp', ver: 'v1.8.2 Build 64', label: 'Perceptual ColorLab & Optics (v1.8.2)', alt: 'MineralAtlas v1.8.2 Build 64 Perceptual ColorLab with procedural emerald cut, Cut Optics and Copy Telemetry' },
        { img: 'v182-fancy-diamond-responsive.webp', ver: 'v1.8.2 Build 64', label: 'Fancy Color Diamond Lab (v1.8.2)', alt: 'MineralAtlas v1.8.2 Build 64 Fancy Color Diamond Laboratory with GIA 27-hue circle' },
        { img: 'v150-03-advanced-spectroscopy.webp', ver: 'v1.5.0 Build 57', label: 'Advanced 7-Modality Spectroscopy', alt: 'MineralAtlas v1.5.0 Build 57 Advanced 7-Modality Spectroscopy Companion' },
        { img: 'v150-04-opal-lab.webp', ver: 'v1.5.0 Build 57', label: 'Opal Laboratory & Hydrophane Safety', alt: 'MineralAtlas v1.5.0 Build 57 Opal Laboratory with N1-N9 tone and hydrophane safety' },
        { img: 'v150-hero-optics-lab.webp', ver: 'v1.5.0 Build 57', label: 'Optical Analysis & Absorption Spectra', alt: 'MineralAtlas v1.5.0 Build 57 Optical Analysis Spectroscopy, UV and Refractometer Lab' },
      ],
    },
    right: {
      domain: 'Professional & Trade Tools',
      intervalMs: 4250,
      initialDelayMs: 3900,
      slides: [
        { img: 'v182-precious-metals-copy.webp', ver: 'v1.8.2 Build 64', label: 'Precious Metals & Copy Result (v1.8.2)', alt: 'MineralAtlas v1.8.2 Build 64 Precious Metals melt valuation with gold purity bar and Copy Result' },
        { img: 'v150-02-appraisal-companion.webp', ver: 'v1.5.0 Build 57', label: 'Professional Appraisal Companion', alt: 'MineralAtlas v1.5.0 Build 57 Professional Appraisal Companion and Reviewed Export' },
        { img: 'v150-06-dealer-workbench.webp', ver: 'v1.5.0 Build 57', label: 'Dealer Inventory & Memo Workbench', alt: 'MineralAtlas v1.5.0 Build 57 Dealer Inventory, Memo and Consignment Workbench' },
        { img: 'v150-hero-diamond-price.webp', ver: 'v1.5.0 Build 57', label: 'Diamond Price Calculator', alt: 'MineralAtlas v1.5.0 Build 57 Diamond Price Calculator with Traditional List 5' },
        { img: 'v150-11-multilab-comparator.webp', ver: 'v1.5.0 Build 57', label: 'Multi-Lab Report Comparator', alt: 'MineralAtlas v1.5.0 Build 57 Multi-Lab Report Comparator with C08 disclosure alert' },
        { img: 'v150-09-brokerage-contract.webp', ver: 'v1.5.0 Build 57', label: 'Brokerage & Trade Contract', alt: 'MineralAtlas v1.5.0 Build 57 Brokerage and Trade Contract largest-remainder split calculator' },
      ],
    },
  };

  const reduceMotionQuery = window.matchMedia ? window.matchMedia('(prefers-reduced-motion: reduce)') : { matches: false };
  let userPaused = reduceMotionQuery.matches;
  let hoverPaused = false;
  let focusPaused = false;
  const timers = new Map();
  const state = {};

  function isEffectivelyPaused() {
    return userPaused || hoverPaused || focusPaused || document.hidden;
  }

  const preloaded = new Set();
  function preload(src) {
    if (preloaded.has(src)) return;
    preloaded.add(src);
    const pre = new Image();
    pre.decoding = 'async';
    pre.src = src;
  }

  function showSlide(key, nextIndex) {
    const cfg = PLAYLISTS[key];
    const st = state[key];
    if (!cfg || !st) return;
    const idx = ((nextIndex % cfg.slides.length) + cfg.slides.length) % cfg.slides.length;
    const slide = cfg.slides[idx];
    const incoming = st.layers[1 - st.activeLayer];
    const outgoing = st.layers[st.activeLayer];
    const src = 'assets/screens/' + slide.img;

    const commit = () => {
      if (incoming.naturalWidth === 0) return;
      incoming.alt = slide.alt;
      incoming.removeAttribute('aria-hidden');
      incoming.classList.add('is-active');
      outgoing.classList.remove('is-active');
      outgoing.setAttribute('aria-hidden', 'true');
      st.activeLayer = 1 - st.activeLayer;
      st.index = idx;
      if (st.moduleEl) st.moduleEl.textContent = slide.label;
      st.btnEl.setAttribute('aria-label', 'Enlarge ' + slide.label + ' (' + cfg.domain + ')');
      const upcoming = cfg.slides[(idx + 1) % cfg.slides.length];
      preload('assets/screens/' + upcoming.img);
    };

    if (incoming.getAttribute('src') === src && incoming.complete && incoming.naturalWidth > 0) {
      commit();
    } else {
      incoming.onload = () => { incoming.onload = null; commit(); };
      incoming.onerror = () => { incoming.onerror = null; };
      incoming.src = src;
    }
  }

  function schedulePhone(key, delayMs) {
    clearTimeout(timers.get(key));
    if (isEffectivelyPaused()) return;
    timers.set(key, setTimeout(() => {
      if (!isEffectivelyPaused()) {
        showSlide(key, state[key].index + 1);
        schedulePhone(key, PLAYLISTS[key].intervalMs);
      }
    }, delayMs));
  }

  function syncPlaybackUI() {
    const toggle = get('hero-toggle');
    const paused = userPaused || hoverPaused || focusPaused;
    root.classList.toggle('is-paused', paused);
    if (toggle) {
      toggle.setAttribute('aria-pressed', String(userPaused));
      toggle.textContent = userPaused ? 'Resume showcase' : 'Pause showcase';
    }
    if (isEffectivelyPaused()) {
      timers.forEach(t => clearTimeout(t));
      timers.clear();
    } else {
      Object.keys(PLAYLISTS).forEach((k, i) => {
        if (!timers.has(k)) schedulePhone(k, PLAYLISTS[k].initialDelayMs + i * 250);
      });
    }
  }

  Object.keys(PLAYLISTS).forEach(key => {
    const cardEl = root.querySelector('[data-phone="' + key + '"]');
    if (!cardEl) return;
    const btnEl = cardEl.querySelector('.phone-frame');
    const layers = [...cardEl.querySelectorAll('.screen-layer')];
    const captionEl = root.querySelector('[data-caption="' + key + '"]');
    const moduleEl = captionEl ? captionEl.querySelector('.phone-module') : null;
    state[key] = { cardEl, captionEl, btnEl, layers, moduleEl, activeLayer: 0, index: 0 };

    btnEl.addEventListener('click', () => {
      const cfg = PLAYLISTS[key];
      const cur = cfg.slides[state[key].index];
      const dialog = get('full');
      const img = get('full-image');
      const cap = get('full-caption');
      if (!dialog || !img) return;
      img.src = 'assets/screens/' + cur.img;
      img.alt = cur.alt;
      if (cap) cap.textContent = cfg.domain + ' · ' + cur.label + (cur.ver ? ' (' + cur.ver + ')' : '');
      dialog.showModal();
    });
  });

  // Mobile category switcher tabs
  const tabs = [...root.querySelectorAll('[data-phone-tab]')];
  tabs.forEach(tab => {
    tab.addEventListener('click', () => {
      const target = tab.dataset.phoneTab;
      tabs.forEach(t => {
        const sel = t.dataset.phoneTab === target;
        t.classList.toggle('is-selected', sel);
        t.setAttribute('aria-selected', String(sel));
      });
      Object.keys(state).forEach(k => {
        state[k].cardEl.classList.toggle('is-mobile-active', k === target);
        if (state[k].captionEl) state[k].captionEl.classList.toggle('is-mobile-active', k === target);
      });
    });
  });

  // Accessible Pause/Resume & Manual Next controls
  const toggleBtn = get('hero-toggle');
  if (toggleBtn) {
    toggleBtn.addEventListener('click', () => {
      userPaused = !userPaused;
      syncPlaybackUI();
    });
  }
  const nextBtn = get('hero-next');
  if (nextBtn) {
    nextBtn.addEventListener('click', () => {
      Object.keys(PLAYLISTS).forEach(k => showSlide(k, state[k].index + 1));
    });
  }

  // Auto-pause on hover, keyboard focus, or hidden tab
  root.addEventListener('mouseenter', () => { hoverPaused = true; syncPlaybackUI(); });
  root.addEventListener('mouseleave', () => { hoverPaused = false; syncPlaybackUI(); });
  root.addEventListener('focusin', () => { focusPaused = true; syncPlaybackUI(); });
  root.addEventListener('focusout', e => {
    if (!root.contains(e.relatedTarget)) { focusPaused = false; syncPlaybackUI(); }
  });
  document.addEventListener('visibilitychange', syncPlaybackUI);
  if (reduceMotionQuery.addEventListener) {
    reduceMotionQuery.addEventListener('change', e => {
      userPaused = e.matches;
      syncPlaybackUI();
    });
  }

  // Start staggered playback cleanly
  syncPlaybackUI();
})();

/* Scientific release illustrations retain their original full-resolution sources. */
(function initScienceLightbox() {
  const dialog = get('science-lightbox');
  if (!dialog) return;
  const img = get('science-lightbox-image');
  const viewport = get('science-lightbox-scroll');
  const status = get('science-zoom-status');
  const zoomIn = get('science-zoom-in');
  const zoomOut = get('science-zoom-out');
  const actual = get('science-zoom-actual');
  let scale = 1;
  const fitScale = () => Math.min(1, viewport.clientWidth / img.naturalWidth, viewport.clientHeight / img.naturalHeight);
  function update(next) {
    if (!img.naturalWidth) return;
    const fit = fitScale();
    scale = Math.max(fit, Math.min(4, next));
    const fitted = Math.abs(scale-fit) < .001;
    img.classList.toggle('is-zoomed', !fitted);
    img.style.width = fitted ? '' : (img.naturalWidth * scale) + 'px';
    status.textContent = Math.round(scale*100) + '% · Original ' + img.naturalWidth + ' × ' + img.naturalHeight + ' px';
    zoomOut.disabled = fitted;
    zoomIn.disabled = scale>=4;
    actual.disabled = Math.abs(scale-1)<.001;
    if (fitted) { viewport.scrollTop = 0; viewport.scrollLeft = 0; }
  }
  img.onload = () => update(fitScale());
  img.onerror = () => { status.textContent = 'The full-resolution illustration could not load.'; };
  document.querySelectorAll('.science-preview').forEach(button => {
    button.onclick = () => {
      const preview = button.querySelector('img');
      get('science-lightbox-title').textContent = button.getAttribute('aria-label').replace(/^Enlarge /,'');
      img.alt = preview.alt;
      img.classList.remove('is-zoomed');
      img.style.width = '';
      zoomIn.disabled = zoomOut.disabled = actual.disabled = true;
      status.textContent = 'Loading original illustration…';
      dialog.showModal();
      img.src = preview.src;
      if (img.complete && img.naturalWidth) update(fitScale());
    };
  });
  zoomIn.onclick = () => update(scale * 1.5);
  zoomOut.onclick = () => update(scale / 1.5);
  get('science-zoom-fit').onclick = () => update(fitScale());
  actual.onclick = () => update(1);
  window.addEventListener('resize', () => { if (dialog.open && img.naturalWidth) update(fitScale()); });
})();
