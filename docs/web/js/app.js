import {
  TOOLS_REGISTRY,
  WEB_TOOLS,
  ANDROID_ONLY_TOOLS,
  TOOL_CATEGORIES,
  findTool,
} from './tools-registry.js';

const THEME_KEY = 'mineralatlas-theme';
const ROLE_KEY = 'mineralatlas-role';
const VALID_THEMES = new Set(['light', 'dark', 'amoled']);

export const WORKBENCH_ROLES = [
  {
    id: 'all',
    label: 'All Tools',
    desc: 'Canonical catalog order across all 99 MineralAtlas tools',
    categories: [],
    boostIds: [],
  },
  {
    id: 'dealer',
    label: 'Jewelry Dealer',
    desc: 'Prioritizes precious metals, weight/parcel pricing, jewelry sizing, trade disclosure, treatments & gift finders',
    categories: ['Calculators', 'Laboratories'],
    boostIds: [
      'precious-metals', 'weight-estimator', 'parcel-calculator', 'rings-settings',
      'pearl-weight', 'pearl-strand', 'bracelets-bangles', 'necklaces-chains',
      'earrings', 'trade-disclosure', 'treatments-synthetics', 'trade-color-terms',
      'origins-atlas', 'cabochon-weight', 'reverse-weight', 'precious-metals-ref',
      'ring-size-converter', 'calibrated-size',
      'jewelry-gift-finder', 'anniversary-finder', 'birthstone-finder',
      'lab-dealer-workbench', 'lab-trade-credit', 'lab-brokerage-contract',
      'lab-aml-kyc-companion', 'lab-appraisal-companion', 'diamond-recut-planner',
    ],
  },
  {
    id: 'gemologist',
    label: 'Gemologist',
    desc: 'Prioritizes optics, spectroscopy, refractometry, ColorLab, diamond screening, opal lab & synthetic separation',
    categories: ['Laboratories', 'Identification'],
    boostIds: [
      'colorlab', 'absorption-spectra', 'uv-fluorescence', 'refractometer',
      'advanced-spectroscopy', 'opal-lab', 'separation-assistant', 'treatments-synthetics',
      'diamond-grading', 'diamond-proportions', 'lgd-screening', 'specific-gravity',
      'birefringence', 'critical-angle', 'spectroscopy-units', 'colored-stone-clarity',
      'cutting-quality', 'origins-atlas', 'optical-phenomena', 'trade-color-terms',
      'molar-mass', 'fancy-diamond', 'fancy-diamond-builder', 'fancy-diamond-interpreter',
      'fancy-diamond-compare', 'fancy-diamond-science', 'fancy-diamond-studies',
      'pearl-lab', 'pearl-examine', 'pearl-color-shapes', 'pearl-compare', 'pearl-encyclopedia',
      'ri-lookup', 'optical-properties', 'gem-dictionary',
      'gemstone-encyclopedia', 'gemstone-comparison', 'gem-property-atlas', 'diamond-recut-planner',
      'identify-gemology', 'identify-quick', 'identify-mineralogy', 'ref-mineralogy', 'calc-compare-minerals', 'ref-cut-library',
      'lab-inclusion-plotter', 'lab-examination-workbench', 'lab-multi-lab-comparator',
    ],
  },
  {
    id: 'bench',
    label: 'Bench / Metalsmith',
    desc: 'Prioritizes casting, wire/sheet/tube math, ring/setting fabrication, plating, alloy dilution & sizing',
    categories: ['Calculators'],
    boostIds: [
      'precious-metals', 'manufacturing-bench', 'rings-settings', 'plating-surface',
      'precious-metals-ref', 'bracelets-bangles', 'necklaces-chains', 'earrings',
      'weight-estimator', 'parcel-calculator', 'unit-converter', 'cutting-quality',
      'mohs-scale', 'cabochon-weight', 'reverse-weight', 'gemstone-settings',
      'surface-finishes', 'plating-coatings', 'chain-constructions', 'clasps-findings',
      'decorative-enameling', 'jewelry-anatomy', 'ring-size-converter', 'calibrated-size',
    ],
  },
  {
    id: 'appraiser',
    label: 'Appraiser / Trade',
    desc: 'Prioritizes FTC disclosure, mounted weight estimation, diamond cut/clarity, treatments, origins & provenance',
    categories: ['Laboratories', 'Jewelry History', 'Reference & Atlases'],
    boostIds: [
      'trade-disclosure', 'precious-metals', 'weight-estimator', 'cabochon-weight',
      'reverse-weight', 'parcel-calculator', 'diamond-grading', 'diamond-proportions',
      'lgd-screening', 'treatments-synthetics', 'trade-color-terms', 'origins-atlas',
      'colored-stone-clarity', 'cutting-quality', 'opal-lab', 'pearl-weight',
      'pearl-strand', 'precious-metals-ref', 'jewelry-description-builder',
      'period-assistant', 'jewelry-history', 'cut-evolution', 'jewelry-houses',
      'mourning-jewelry', 'fancy-diamond', 'fancy-diamond-builder', 'fancy-diamond-interpreter',
      'fancy-diamond-compare', 'fancy-diamond-science', 'fancy-diamond-studies',
      'pearl-lab', 'pearl-examine', 'pearl-compare', 'pearl-encyclopedia', 'ri-lookup',
      'identify-gemology', 'identify-quick',
      'gemstone-encyclopedia', 'gemstone-comparison', 'research-publications',
      'lab-appraisal-companion', 'lab-examination-workbench', 'lab-multi-lab-comparator', 'lab-brokerage-contract',
      'lab-trade-credit', 'lab-aml-kyc-companion',
    ],
  },
  {
    id: 'reference',
    label: 'Reference / Student',
    desc: 'Prioritizes atlases, hardness, chemistry, optical phenomena, ColorLab, origins & gemstone traditions',
    categories: ['Reference & Atlases', 'Dictionary & Optics', 'Knowledge Maps'],
    boostIds: [
      'mohs-scale', 'molar-mass', 'unit-converter', 'optical-phenomena',
      'origins-atlas', 'trade-color-terms', 'colored-stone-clarity', 'colorlab',
      'absorption-spectra', 'uv-fluorescence', 'refractometer', 'diamond-grading',
      'precious-metals-ref', 'birthstones-traditions', 'birthstone-finder',
      'anniversary-finder', 'jewelry-gift-finder', 'jewelry-history',
      'cut-evolution', 'jewelry-styles', 'jewelry-anatomy', 'gemstone-encyclopedia', 'gem-property-atlas',
      'gemstone-comparison', 'periodic-table', 'crystal-systems', 'research-publications',
      'fancy-diamond', 'fancy-diamond-science', 'fancy-diamond-studies',
      'pearl-lab', 'pearl-color-shapes', 'pearl-encyclopedia', 'ri-lookup',
      'identify-quick', 'identify-gemology',
      'gem-dictionary', 'optical-properties', 'maps-explorer', 'pub-mind-maps',
      'ref-mineralogy', 'identify-mineralogy', 'calc-compare-minerals', 'ref-cut-library', 'discover-collection',
    ],
  },
];

const DEFAULT_ROLE_ID = 'dealer';
const VALID_ROLE_IDS = new Set(WORKBENCH_ROLES.map(r => r.id));

const ANDROID_PREVIEW_MAP = {
  'lab-examination-workbench': {
    src: '../illustrated/screenshots/workbench.webp',
    tier: 'Android Vault',
    caption: 'Unified Examination Workbench · MineralAtlas Android',
  },
  'lab-dealer-workbench': {
    src: '../illustrated/screenshots/v150-06-dealer-workbench.webp',
    tier: 'Android Vault',
    caption: 'Dealer Inventory, Memo & Consignment · MineralAtlas Android',
  },
  'lab-appraisal-companion': {
    src: '../illustrated/screenshots/v150-02-appraisal-companion.webp',
    tier: 'Android Vault',
    caption: 'Professional Appraisal Companion · MineralAtlas Android',
  },
  'lab-inclusion-plotter': {
    src: '../illustrated/screenshots/inclusion-plotter.webp',
    tier: 'Android Native',
    caption: 'Gemstone & Diamond Inclusion Plotter · MineralAtlas Android',
  },
  'help-center': {
    src: '../illustrated/screenshots/help-center.webp',
    tier: 'Android Native',
    caption: 'Offline Help Center & User Guide · MineralAtlas Android',
  },
  'beta-feedback': {
    src: '../illustrated/screenshots/feature-beta-feedback.webp',
    tier: 'Android Native',
    caption: 'Beta Testing & Feedback · MineralAtlas Android',
  },
  'tool-testing-assistant': {
    src: '../illustrated/screenshots/testing-assistant.webp',
    tier: 'Android Native',
    caption: 'In-App Testing Assistant · MineralAtlas Android',
  },
};

function getToolTier(tool) {
  if (tool.androidOnly) {
    const info = ANDROID_PREVIEW_MAP[tool.id];
    return { cls: 'tier-android', label: info?.tier || 'Android Only', short: 'Android' };
  }
  if (/\b(lite|scoped)\b/i.test(tool.badge || '')) {
    return { cls: 'tier-lite', label: 'Scoped Lite', short: 'Lite' };
  }
  return { cls: 'tier-full', label: 'Full Parity', short: 'Full' };
}

let activeUnmount = null;
let currentRouteId = 'home';
let routeSeq = 0;
let toastTimer = null;
let deferredInstallPrompt = null;
let hubFilter = { scope: 'all', category: 'All', query: '' };

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function getRoleId() {
  try {
    const raw = localStorage.getItem(ROLE_KEY);
    if (raw && VALID_ROLE_IDS.has(raw)) return raw;
  } catch {}
  return DEFAULT_ROLE_ID;
}

function getRoleSpec(roleId = getRoleId()) {
  return WORKBENCH_ROLES.find(r => r.id === roleId) || WORKBENCH_ROLES[0];
}

function setRoleId(roleId) {
  const next = VALID_ROLE_IDS.has(roleId) ? roleId : DEFAULT_ROLE_ID;
  try { localStorage.setItem(ROLE_KEY, next); } catch {}
  syncRoleControls(next);
  renderSidebarTools();
  updateActiveNav(currentRouteId);
  if (currentRouteId === 'home') {
    const view = document.getElementById('app-view');
    if (view) renderHome(view);
  }
  return next;
}

function syncRoleControls(roleId = getRoleId()) {
  const sideSel = document.getElementById('sidebar-role');
  if (sideSel && sideSel.value !== roleId) sideSel.value = roleId;
}

function roleBoostRank(tool, roleSpec) {
  if (!roleSpec || roleSpec.id === 'all') return -1;
  const idx = roleSpec.boostIds.indexOf(tool.id);
  return idx >= 0 ? idx : -1;
}

function sortByRole(tools, roleSpec = getRoleSpec()) {
  if (!roleSpec || roleSpec.id === 'all') return [...tools];
  return [...tools].sort((a, b) => {
    const ra = roleBoostRank(a, roleSpec);
    const rb = roleBoostRank(b, roleSpec);
    const aBoost = ra >= 0;
    const bBoost = rb >= 0;
    if (aBoost && bBoost) return ra - rb;
    if (aBoost) return -1;
    if (bBoost) return 1;
    const aCat = roleSpec.categories.includes(a.category) ? 0 : 1;
    const bCat = roleSpec.categories.includes(b.category) ? 0 : 1;
    if (aCat !== bCat) return aCat - bCat;
    return 0;
  });
}

function showToast(message) {
  const el = document.getElementById('toast');
  if (!el) return;
  el.textContent = message;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 2400);
}

async function copyText(text, label = 'Copied to clipboard') {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text);
    } else {
      const ta = document.createElement('textarea');
      ta.value = text;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
    }
    showToast(label);
    return true;
  } catch {
    showToast('Clipboard blocked — copy manually from output');
    return false;
  }
}

function initThemeSwitcher() {
  const select = document.getElementById('theme');
  const apply = value => {
    if (VALID_THEMES.has(value)) document.documentElement.dataset.theme = value;
    else delete document.documentElement.dataset.theme;
  };
  let saved = '';
  try { saved = localStorage.getItem(THEME_KEY) || ''; } catch {}
  if (!VALID_THEMES.has(saved)) saved = '';
  apply(saved);
  if (select) {
    select.value = saved;
    select.addEventListener('change', () => {
      const next = VALID_THEMES.has(select.value) ? select.value : '';
      apply(next);
      try {
        if (next) localStorage.setItem(THEME_KEY, next);
        else localStorage.removeItem(THEME_KEY);
      } catch {}
    });
  }
  window.addEventListener('storage', e => {
    if (e.key !== THEME_KEY) return;
    const next = VALID_THEMES.has(e.newValue || '') ? e.newValue : '';
    apply(next);
    if (select) select.value = next;
  });
}

function initDrawer() {
  const sidebar = document.getElementById('app-sidebar');
  const backdrop = document.getElementById('drawer-backdrop');
  const openBtn = document.getElementById('menu-toggle');
  const closeBtn = document.getElementById('menu-close');

  const setOpen = open => {
    sidebar.classList.toggle('is-open', open);
    backdrop.hidden = !open;
    openBtn.setAttribute('aria-expanded', String(open));
  };

  openBtn?.addEventListener('click', () => setOpen(!sidebar.classList.contains('is-open')));
  closeBtn?.addEventListener('click', () => setOpen(false));
  backdrop?.addEventListener('click', () => setOpen(false));
  window.addEventListener('keydown', e => { if (e.key === 'Escape') setOpen(false); });
  return { closeDrawer: () => setOpen(false) };
}

function scoreToolForSearch(tool, query, roleSpec) {
  const q = query.trim().toLowerCase();
  const tokens = q ? q.split(/\s+/).filter(Boolean) : [];
  const nameL = tool.name.toLowerCase();
  const shortL = tool.shortName.toLowerCase();
  const catL = tool.category.toLowerCase();
  const sumL = tool.summary.toLowerCase();
  const aidL = tool.androidId.toLowerCase();
  const hay = `${nameL} ${shortL} ${catL} ${sumL} ${aidL}`;

  if (!tokens.length) {
    const r = roleBoostRank(tool, roleSpec);
    const webBonus = tool.androidOnly ? 0 : 120;
    const roleBonus = r >= 0 ? (100 - r) : (roleSpec.categories.includes(tool.category) ? 10 : 0);
    return webBonus + roleBonus;
  }

  if (!tokens.every(t => hay.includes(t))) return -1;

  let score = 0;
  if (nameL === q || shortL === q) score += 200;
  else if (nameL.startsWith(q) || shortL.startsWith(q)) score += 140;
  else if (nameL.includes(q) || shortL.includes(q)) score += 100;
  else if (tokens.every(t => nameL.includes(t) || shortL.includes(t))) score += 85;
  else if (catL.includes(q)) score += 60;
  else score += 45;

  if (!tool.androidOnly) score += 24;
  // Soft role boost only above relevance floor (matching Android v1.8.1 guardrails)
  if (score >= 48 && roleBoostRank(tool, roleSpec) >= 0) score += 35;
  return score;
}

function initUniversalSearch() {
  const wrap = document.getElementById('topbar-search');
  const input = document.getElementById('global-search');
  const dropdown = document.getElementById('global-search-results');
  if (!wrap || !input || !dropdown) return;

  let activeIndex = -1;
  let currentHits = [];

  const close = ({ clear = false } = {}) => {
    dropdown.hidden = true;
    input.setAttribute('aria-expanded', 'false');
    activeIndex = -1;
    if (clear) input.value = '';
  };

  const renderDropdown = () => {
    const q = input.value;
    const roleSpec = getRoleSpec();
    const scored = [];
    for (const tool of TOOLS_REGISTRY) {
      const s = scoreToolForSearch(tool, q, roleSpec);
      if (s >= 0) scored.push({ tool, score: s });
    }
    scored.sort((a, b) => b.score - a.score || (a.tool.androidOnly - b.tool.androidOnly) || a.tool.name.localeCompare(b.tool.name));
    const webAll = scored.filter(x => !x.tool.androidOnly).map(x => x.tool);
    const androidAll = scored.filter(x => x.tool.androidOnly).map(x => x.tool);
    const androidLimit = webAll.length ? Math.min(4, androidAll.length) : Math.min(14, androidAll.length);
    const webLimit = Math.min(14 - androidLimit, webAll.length);
    const webHits = webAll.slice(0, webLimit);
    const androidHits = androidAll.slice(0, androidLimit);
    currentHits = [...webHits, ...androidHits];
    activeIndex = currentHits.length ? 0 : -1;

    const metaText = q.trim()
      ? `${scored.length} match${scored.length === 1 ? '' : 'es'} across ${TOOLS_REGISTRY.length} tools`
      : `Top picks for ${roleSpec.label} · ${TOOLS_REGISTRY.length} total tools`;

    const renderHitRow = (t, idx) => {
      const isRole = roleBoostRank(t, roleSpec) >= 0;
      const tier = getToolTier(t);
      return `
        <a class="search-hit${idx === activeIndex ? ' is-active' : ''}" role="option" aria-selected="${idx === activeIndex}" href="#${t.id}" data-hit-idx="${idx}">
          <span class="search-hit-main">
            <span class="nav-icon" aria-hidden="true">${t.icon}</span>
            <span class="search-hit-text">
              <span class="search-hit-title">${esc(t.name)}</span>
              <span class="search-hit-cat">${esc(t.category)}${isRole ? ` · ${esc(roleSpec.label)}` : ''}</span>
            </span>
          </span>
          <span class="search-hit-badges">
            <span class="tag ${tier.cls}">${esc(tier.short)}</span>
          </span>
        </a>
      `;
    };

    if (!currentHits.length) {
      dropdown.innerHTML = `
        <div class="search-dropdown-meta"><span>${esc(metaText)}</span><span>Esc to close</span></div>
        <div class="search-empty">No tools match "<strong>${esc(q)}</strong>". Try "gold", "weight", "ruby", "opal", or "FTC".</div>
      `;
    } else {
      let html = `<div class="search-dropdown-meta"><span>${esc(metaText)}</span><span>↑↓ · Enter · Esc</span></div>`;
      let idx = 0;
      if (webHits.length) {
        html += `<div class="search-group-head" role="presentation"><span>Web Tools</span><span>${webAll.length}</span></div>`;
        for (const t of webHits) html += renderHitRow(t, idx++);
      }
      if (androidHits.length) {
        html += `<div class="search-group-head" role="presentation"><span>Android Full Edition</span><span>${androidAll.length}</span></div>`;
        for (const t of androidHits) html += renderHitRow(t, idx++);
      }
      dropdown.innerHTML = html;
    }

    dropdown.hidden = false;
    input.setAttribute('aria-expanded', 'true');
  };

  const syncHighlight = () => {
    dropdown.querySelectorAll('.search-hit').forEach((el, i) => {
      const on = i === activeIndex;
      el.classList.toggle('is-active', on);
      el.setAttribute('aria-selected', String(on));
      if (on) el.scrollIntoView({ block: 'nearest' });
    });
  };

  input.addEventListener('focus', renderDropdown);
  input.addEventListener('input', renderDropdown);
  input.addEventListener('keydown', e => {
    if (e.key === 'Escape') {
      e.preventDefault();
      close({ clear: true });
      input.blur();
      return;
    }
    if (dropdown.hidden) return;
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      if (currentHits.length) { activeIndex = (activeIndex + 1) % currentHits.length; syncHighlight(); }
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      if (currentHits.length) { activeIndex = (activeIndex - 1 + currentHits.length) % currentHits.length; syncHighlight(); }
    } else if (e.key === 'Enter') {
      if (currentHits.length) {
        e.preventDefault();
        const chosen = currentHits[Math.max(0, activeIndex)];
        close({ clear: true });
        input.blur();
        location.hash = `#${chosen.id}`;
      }
    }
  });

  dropdown.addEventListener('mousemove', e => {
    const hit = e.target.closest('.search-hit');
    if (!hit) return;
    const idx = Number(hit.dataset.hitIdx);
    if (Number.isInteger(idx) && idx !== activeIndex) {
      activeIndex = idx;
      syncHighlight();
    }
  });

  dropdown.addEventListener('click', e => {
    const hit = e.target.closest('.search-hit');
    if (!hit) return;
    close({ clear: true });
  });

  document.addEventListener('click', e => {
    if (!wrap.contains(e.target)) close();
  });

  window.addEventListener('keydown', e => {
    const tag = (document.activeElement?.tagName || '').toLowerCase();
    const editing = tag === 'input' || tag === 'textarea' || tag === 'select' || document.activeElement?.isContentEditable;
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      input.focus();
      input.select();
      renderDropdown();
    } else if (e.key === '/' && !editing && !e.ctrlKey && !e.metaKey && !e.altKey) {
      e.preventDefault();
      input.focus();
      input.select();
      renderDropdown();
    }
  });
}

function renderSidebarTools() {
  const sideTools = document.getElementById('sidebar-tools');
  const sideAndroid = document.getElementById('sidebar-android-tools');
  const webLabel = document.getElementById('sidebar-web-label');
  const androidLabel = document.getElementById('sidebar-android-label');
  const roleSpec = getRoleSpec();

  if (webLabel) webLabel.textContent = `Available on Web (${WEB_TOOLS.length})`;
  if (androidLabel) androidLabel.textContent = `Android-Only Catalog (${ANDROID_ONLY_TOOLS.length})`;

  if (sideTools) {
    sideTools.innerHTML = '';
    for (const tool of sortByRole(WEB_TOOLS, roleSpec)) {
      const boosted = roleBoostRank(tool, roleSpec) >= 0;
      const sideLink = document.createElement('a');
      sideLink.className = 'nav-item';
      sideLink.href = `#${tool.id}`;
      sideLink.dataset.route = tool.id;
      sideLink.innerHTML = `<span class="nav-icon" aria-hidden="true">${tool.icon}</span><span>${esc(tool.shortName)}${boosted ? '<span class="nav-role-dot" title="Prioritized for your active role"></span>' : ''}<span class="nav-meta">${esc(tool.category)}</span></span>`;
      sideTools.appendChild(sideLink);
    }
  }

  if (sideAndroid) {
    sideAndroid.innerHTML = '';
    const byCat = new Map();
    for (const tool of sortByRole(ANDROID_ONLY_TOOLS, roleSpec)) {
      if (!byCat.has(tool.category)) byCat.set(tool.category, []);
      byCat.get(tool.category).push(tool);
    }
    for (const [cat, list] of byCat.entries()) {
      const det = document.createElement('details');
      det.className = 'nav-group';
      det.innerHTML = `<summary>${esc(cat)} <span class="muted">(${list.length})</span></summary>`;
      const wrap = document.createElement('div');
      wrap.className = 'nav-group-list';
      for (const tool of list) {
        const a = document.createElement('a');
        a.className = 'nav-item nav-item-compact';
        a.href = `#${tool.id}`;
        a.dataset.route = tool.id;
        a.innerHTML = `<span class="nav-icon" aria-hidden="true">${tool.icon}</span><span>${esc(tool.shortName)}</span>`;
        wrap.appendChild(a);
      }
      det.appendChild(wrap);
      sideAndroid.appendChild(det);
    }
  }
}

function initRoleSelector() {
  const sideSel = document.getElementById('sidebar-role');
  if (sideSel) {
    sideSel.innerHTML = WORKBENCH_ROLES.map(r => `<option value="${r.id}">${esc(r.label)}</option>`).join('');
    sideSel.value = getRoleId();
    sideSel.addEventListener('change', () => {
      const next = setRoleId(sideSel.value);
      showToast(`Workbench role: ${getRoleSpec(next).label}`);
    });
  }
  window.addEventListener('storage', e => {
    if (e.key !== ROLE_KEY) return;
    syncRoleControls(getRoleId());
    renderSidebarTools();
    updateActiveNav(currentRouteId);
    if (currentRouteId === 'home') {
      const view = document.getElementById('app-view');
      if (view) renderHome(view);
    }
  });
}

function updateActiveNav(routeId) {
  document.querySelectorAll('[data-route]').forEach(el => {
    if (el.dataset.route === routeId) el.setAttribute('aria-current', 'page');
    else el.removeAttribute('aria-current');
  });
}

function renderPartnerCardHtml() {
  return `
    <aside class="card partner-card" aria-label="First-party trade concierge partner">
      <div class="partner-card-body">
        <div>
          <span class="partner-kicker">First-Party Trade Partner · New York Diamond District</span>
          <h3 style="margin:.2rem 0 .35rem">Rayan Gems Inc. · Smart Jewelry Concierge Platform</h3>
          <p class="muted" style="font-size:.88rem;margin:0 0 .55rem;max-width:68ch">Direct trade and client routing for bespoke gemstone &amp; diamond sourcing, estates, trade RFQ, memo requests, and independent appraisal routing.</p>
          <div class="chip-row" style="margin-bottom:.5rem">
            <span class="tag">Sourcing</span>
            <span class="tag">Estates</span>
            <span class="tag">Trade RFQ</span>
            <span class="tag">Memo</span>
            <span class="tag">Appraisal Routing</span>
          </div>
          <p class="muted" style="font-size:.8rem;margin:0">50 West 47th Street, #1101, New York, NY 10036</p>
        </div>
        <div class="partner-card-cta">
          <a class="btn" href="https://roshanravan.omg.lol/jewelry" target="_blank" rel="noopener noreferrer">Open Jewelry Concierge ↗</a>
        </div>
      </div>
    </aside>
  `;
}

function renderToolCardHtml(tool, roleSpec) {
  const boosted = roleBoostRank(tool, roleSpec) >= 0;
  const tier = getToolTier(tool);
  return `
    <article class="tool-card ${tool.androidOnly ? 'tool-card-android' : ''} ${boosted && !tool.androidOnly ? 'tool-card-role' : ''}" data-card-href="#${tool.id}">
      <div>
        <div class="tool-card-top">
          <span class="tool-card-icon ${tool.androidOnly ? 'is-android' : ''}" aria-hidden="true">${tool.icon}</span>
          <div class="tool-card-top-right">
            ${boosted ? `<span class="tag">${esc(roleSpec.label)}</span>` : ''}
            <span class="tag ${tier.cls}">${esc(tier.label)}</span>
          </div>
        </div>
        <h2 style="margin-top:.7rem;font-size:1.05rem"><a class="tool-card-link" href="#${tool.id}">${esc(tool.name)}</a></h2>
        <p class="muted" style="font-size:.86rem;margin-bottom:0">${esc(tool.summary)}</p>
      </div>
      <div class="actions" style="justify-content:space-between;margin-top:.35rem">
        <span class="tag">${esc(tool.category)}${!tool.androidOnly && tool.badge && tool.badge !== 'Full Parity' ? ` · ${esc(tool.badge)}` : ''}</span>
        <a style="color:${tool.androidOnly ? 'var(--muted)' : 'var(--accent)'};font-size:.84rem;font-weight:700;text-decoration:none" href="#${tool.id}">
          ${tool.androidOnly ? 'Android info →' : 'Open tool →'}
        </a>
      </div>
    </article>
  `;
}

function renderHome(container) {
  const q = hubFilter.query.trim().toLowerCase();
  const roleSpec = getRoleSpec();
  const filtered = TOOLS_REGISTRY.filter(t => {
    if (hubFilter.scope === 'web' && t.androidOnly) return false;
    if (hubFilter.scope === 'android' && !t.androidOnly) return false;
    if (hubFilter.category !== 'All' && t.category !== hubFilter.category) return false;
    if (q) {
      const hay = `${t.name} ${t.shortName} ${t.category} ${t.summary} ${t.androidId}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const webFiltered = sortByRole(filtered.filter(t => !t.androidOnly), roleSpec);
  const androidFiltered = sortByRole(filtered.filter(t => t.androidOnly), roleSpec);
  const prioritizedCount = roleSpec.id === 'all'
    ? TOOLS_REGISTRY.length
    : TOOLS_REGISTRY.filter(t => roleBoostRank(t, roleSpec) >= 0).length;
  const rolePillText = roleSpec.id === 'all'
    ? `Viewing: All Tools — ${WEB_TOOLS.length} Web · ${ANDROID_ONLY_TOOLS.length} Android`
    : `Viewing: ${roleSpec.label} — ${prioritizedCount} prioritized tools`;

  let catalogHtml = '';
  if (!filtered.length) {
    catalogHtml = `
      <div class="card"><p class="muted" style="margin:0">No tools match your current filter. Try clearing the search or selecting <strong>All Tools</strong>.</p></div>
      ${renderPartnerCardHtml()}
    `;
  } else if (hubFilter.scope === 'all' && webFiltered.length && androidFiltered.length) {
    catalogHtml = `
      <div class="hub-section-head">
        <h2>Available on Web (${webFiltered.length})</h2>
        <span class="muted" style="font-size:.82rem">${roleSpec.id === 'all' ? 'All tools in canonical order' : `Prioritized for ${esc(roleSpec.label)} — all tools remain accessible`}</span>
      </div>
      <div class="hub-grid">${webFiltered.map(t => renderToolCardHtml(t, roleSpec)).join('')}</div>

      ${renderPartnerCardHtml()}

      <div class="hub-section-head">
        <h2>Android-Only Catalog (${androidFiltered.length})</h2>
        <span class="muted" style="font-size:.82rem">Archive, encrypted SQLite vault, and native Android modules</span>
      </div>
      <div class="hub-grid">${androidFiltered.map(t => renderToolCardHtml(t, roleSpec)).join('')}</div>
    `;
  } else {
    const ordered = [...webFiltered, ...androidFiltered];
    catalogHtml = `
      <div class="hub-grid">${ordered.map(t => renderToolCardHtml(t, roleSpec)).join('')}</div>
      ${renderPartnerCardHtml()}
    `;
  }

  container.innerHTML = `
    <section>
      <div class="page-head">
        <div>
          <p class="eyebrow">MineralAtlas Web · Complete Tool Catalog (${TOOLS_REGISTRY.length} Tools)</p>
          <h1>Offline Gemology &amp; Jewelry Workstation</h1>
          <p class="muted" style="max-width:72ch"><strong>${WEB_TOOLS.length} complete full-parity &amp; scoped-lite calculators and laboratories</strong> run natively in your browser with exact formulas from MineralAtlas Android <code>v1.8.2 (Build 64)</code>. The remaining <strong>${ANDROID_ONLY_TOOLS.length} archive/native tools</strong> are transparently cataloged with real Android previews.</p>
        </div>
        <span class="role-active-pill" id="hub-role-pill">${esc(rolePillText)}</span>
      </div>

      <div class="notice-banner ok" role="note">
        <strong>100% Client-Side · Ad-Free · Offline-Capable:</strong> Zero partial stubs, zero tracking, zero accounts, and <strong>no data ever leaves your device</strong>.
      </div>

      <div class="card" style="margin-bottom:1rem">
        <div class="role-bar" role="radiogroup" aria-label="Workbench role selector">
          <span class="role-bar-label">Workbench Role</span>
          ${WORKBENCH_ROLES.map(r =>
            `<button type="button" class="chip" data-hub-role="${r.id}" aria-pressed="${roleSpec.id === r.id}" title="${esc(r.desc)}">${esc(r.label)}</button>`
          ).join('')}
        </div>
        <p class="muted" style="font-size:.82rem;margin:-.25rem 0 .75rem">${esc(roleSpec.desc)}</p>

        <div class="hub-controls">
          <div class="chip-row" role="tablist" aria-label="Availability filter">
            <button type="button" class="chip" data-hub-scope="all" aria-pressed="${hubFilter.scope === 'all'}">All Tools (${TOOLS_REGISTRY.length})</button>
            <button type="button" class="chip" data-hub-scope="web" aria-pressed="${hubFilter.scope === 'web'}">Available on Web (${WEB_TOOLS.length})</button>
            <button type="button" class="chip" data-hub-scope="android" aria-pressed="${hubFilter.scope === 'android'}">Android Only (${ANDROID_ONLY_TOOLS.length})</button>
          </div>
          <input type="search" id="hub-search" placeholder="Filter hub grid (or press / for Universal Search)…" value="${esc(hubFilter.query)}" style="max-width:340px">
        </div>
        <div class="chip-row" style="margin-top:.65rem" aria-label="Category filter">
          ${['All', ...TOOL_CATEGORIES].map(cat => {
            const isRoleCat = roleSpec.id !== 'all' && roleSpec.categories.includes(cat);
            return `<button type="button" class="chip${isRoleCat ? ' is-role-cat' : ''}" data-hub-cat="${esc(cat)}" aria-pressed="${hubFilter.category === cat}">${esc(cat)}</button>`;
          }).join('')}
        </div>
      </div>

      <p class="muted" style="font-size:.84rem;margin:0 0 .5rem">Showing <strong>${filtered.length}</strong> of ${TOOLS_REGISTRY.length} MineralAtlas tools</p>
      ${catalogHtml}

      <div class="card" style="margin-top:1.35rem">
        <h3>Install as an Offline App (PWA)</h3>
        <div class="grid-3" style="margin-top:.65rem">
          <div class="panel"><strong>iPhone / iPad (Safari)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Tap <strong>Share</strong> → <strong>Add to Home Screen</strong> to use all ${WEB_TOOLS.length} Web tools offline with persistent local history.</p></div>
          <div class="panel"><strong>Desktop (Chrome / Edge)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Click <strong>Install App</strong> in the top bar or the address-bar install icon for an instant offline desktop workstation.</p></div>
          <div class="panel"><strong>Full Android Workstation</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Need all ${TOOLS_REGISTRY.length} tools, 4,144 mineral photos, Inclusion Plotter &amp; encrypted SQLite vaults? <a href="../#install">Get Android v1.8.2</a>.</p></div>
        </div>
      </div>
    </section>
  `;

  container.querySelectorAll('[data-hub-role]').forEach(btn => {
    btn.onclick = () => {
      const next = setRoleId(btn.dataset.hubRole);
      showToast(`Workbench role: ${getRoleSpec(next).label}`);
    };
  });
  container.querySelectorAll('.tool-card[data-card-href]').forEach(card => {
    card.style.cursor = 'pointer';
    card.addEventListener('click', e => {
      if (e.target.closest('a, button')) return;
      location.hash = card.dataset.cardHref;
    });
  });
  container.querySelectorAll('[data-hub-scope]').forEach(btn => {
    btn.onclick = () => { hubFilter.scope = btn.dataset.hubScope; renderHome(container); };
  });
  container.querySelectorAll('[data-hub-cat]').forEach(btn => {
    btn.onclick = () => { hubFilter.category = btn.dataset.hubCat; renderHome(container); };
  });
  const searchEl = container.querySelector('#hub-search');
  if (searchEl) {
    searchEl.addEventListener('input', e => {
      hubFilter.query = e.target.value;
      const pos = e.target.selectionStart;
      renderHome(container);
      const nextEl = container.querySelector('#hub-search');
      if (nextEl) { nextEl.focus(); nextEl.setSelectionRange(pos, pos); }
    });
  }
}

function renderAndroidOnly(container, tool) {
  const roleSpec = getRoleSpec();
  const tier = getToolTier(tool);
  const preview = ANDROID_PREVIEW_MAP[tool.id] || null;
  const quickWeb = sortByRole(WEB_TOOLS, roleSpec).slice(0, 6).map(t =>
    `<a class="chip" style="text-decoration:none" href="#${t.id}">${t.icon} ${esc(t.shortName)}</a>`
  ).join('');

  container.innerHTML = `
    <section>
      <div class="page-head">
        <div>
          <p class="eyebrow">${esc(tool.category)} · Feature ID <code>${esc(tool.androidId)}</code></p>
          <h1>${esc(tool.name)}</h1>
        </div>
        <span class="tag ${tier.cls}" style="font-size:.82rem;padding:.32rem .75rem">${esc(tier.label)} · Android Only</span>
      </div>

      <div class="card android-only-card">
        <div class="android-hero-grid">
          <div>
            <div class="notice-banner warn" role="note" style="margin-bottom:1rem">
              <strong>Only available in Android version:</strong> This tool is intentionally gated on MineralAtlas Web rather than offered as a partial stub.
            </div>

            <div class="actions" style="margin-bottom:.65rem">
              <span class="tag ${tier.cls}">${esc(tier.label)}</span>
              <span class="tag">Android Full Edition v1.8.2</span>
              <span class="tag">100% Offline</span>
            </div>

            <h2 style="margin-top:.2rem">What This Tool Does in MineralAtlas Android</h2>
            <p>${esc(tool.summary)}</p>

            <div class="panel" style="margin:1rem 0">
              <strong style="display:block;margin-bottom:.3rem">Why This Tool Requires MineralAtlas Android</strong>
              <p class="muted" style="margin:0">${esc(tool.androidReason)}</p>
            </div>

            <div class="actions" style="margin-top:1rem">
              <a class="btn primary" href="../#install">Get MineralAtlas for Android (v1.8.2)</a>
              <a class="btn" href="../">Explore Main MineralAtlas Site</a>
              <a class="btn" href="#home">← Back to Web Tool Hub</a>
            </div>
          </div>

          <div class="phone-preview-col">
            <div class="phone-bezel">
              <div class="phone-notch" aria-hidden="true"></div>
              <div class="phone-screen" id="android-preview-screen">
                ${preview ? `
                  <img id="android-preview-img" src="${esc(preview.src)}" alt="${esc(preview.caption)}" loading="lazy" decoding="async">
                ` : ''}
                <div class="phone-fallback" id="android-preview-fallback"${preview ? ' hidden' : ''}>
                  <span class="phone-fallback-icon" aria-hidden="true">${tool.icon}</span>
                  <strong>${esc(tool.name)}</strong>
                  <span>Preview image loads on demand when online. Available offline in MineralAtlas Android Full Edition.</span>
                </div>
              </div>
            </div>
            <span class="phone-caption">${esc(preview ? preview.caption : 'MineralAtlas Android Full Edition')}</span>
          </div>
        </div>
      </div>

      <div class="card">
        <h3>Complete Full-Parity &amp; Scoped-Lite Tools Available Right Now on Web (${WEB_TOOLS.length})</h3>
        <p class="muted" style="font-size:.86rem">Top Web tools for your active <strong>${esc(roleSpec.label)}</strong> workbench:</p>
        <div class="chip-row">${quickWeb}</div>
      </div>
    </section>
  `;

  const img = container.querySelector('#android-preview-img');
  const fallback = container.querySelector('#android-preview-fallback');
  if (img && fallback) {
    img.addEventListener('error', () => {
      img.hidden = true;
      fallback.hidden = false;
    });
  }
}

function initPwa() {
  const statusEl = document.getElementById('offline-status');
  const installBtn = document.getElementById('pwa-install-btn');

  const updateOnline = () => {
    if (!statusEl) return;
    statusEl.textContent = navigator.onLine ? 'Offline Ready' : 'Offline Mode';
  };
  window.addEventListener('online', updateOnline);
  window.addEventListener('offline', updateOnline);
  updateOnline();

  window.addEventListener('beforeinstallprompt', e => {
    e.preventDefault();
    deferredInstallPrompt = e;
    if (installBtn) installBtn.hidden = false;
  });
  installBtn?.addEventListener('click', async () => {
    if (!deferredInstallPrompt) return;
    deferredInstallPrompt.prompt();
    await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null;
    installBtn.hidden = true;
  });

  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost' || location.hostname === '127.0.0.1')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}

async function route(drawer) {
  const seq = ++routeSeq;
  const view = document.getElementById('app-view');
  const rawHash = (location.hash || '#home').replace(/^#/, '').trim();
  const routeId = rawHash || 'home';

  if (typeof activeUnmount === 'function') {
    try { activeUnmount(); } catch {}
    activeUnmount = null;
  }

  drawer.closeDrawer();

  const tool = findTool(routeId);
  if (!tool) {
    currentRouteId = 'home';
    updateActiveNav('home');
    document.title = 'MineralAtlas Web · Offline Gemology & Jewelry Workstation';
    renderHome(view);
    return;
  }

  currentRouteId = tool.id;
  updateActiveNav(tool.id);

  if (tool.androidOnly) {
    document.title = `${tool.name} (Android Only) · MineralAtlas Web`;
    renderAndroidOnly(view, tool);
    document.getElementById('app-main')?.focus({ preventScroll: true });
    return;
  }

  document.title = `${tool.name} · MineralAtlas Web`;
  view.innerHTML = `<div class="card"><p class="muted">Loading ${esc(tool.name)}…</p></div>`;

  try {
    const mod = await tool.load();
    if (seq !== routeSeq) return;
    view.innerHTML = '';
    const navigate = id => { location.hash = `#${id}`; };
    const cleanup = mod.mount(view, { showToast, copyText, navigate });
    if (seq !== routeSeq) {
      if (typeof cleanup === 'function') { try { cleanup(); } catch {} }
      return;
    }
    if (typeof cleanup === 'function') activeUnmount = cleanup;
    document.getElementById('app-main')?.focus({ preventScroll: true });
  } catch (err) {
    if (seq !== routeSeq) return;
    view.innerHTML = `<div class="notice-banner err"><strong>Failed to load ${esc(tool.name)}:</strong> ${esc(err?.message || err)}</div>`;
  }
}

function boot() {
  initThemeSwitcher();
  initRoleSelector();
  renderSidebarTools();
  initUniversalSearch();
  const drawer = initDrawer();
  initPwa();
  window.addEventListener('hashchange', () => route(drawer));
  route(drawer);
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', boot);
} else {
  boot();
}
