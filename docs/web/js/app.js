import {
  TOOLS_REGISTRY,
  WEB_TOOLS,
  ANDROID_ONLY_TOOLS,
  TOOL_CATEGORIES,
  findTool,
} from './tools-registry.js';

const THEME_KEY = 'mineralatlas-theme';
const VALID_THEMES = new Set(['light', 'dark', 'amoled']);

let activeUnmount = null;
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

function buildNavMenus() {
  const topNav = document.getElementById('topbar-nav');
  const sideTools = document.getElementById('sidebar-tools');
  const sideAndroid = document.getElementById('sidebar-android-tools');
  const webLabel = document.getElementById('sidebar-web-label');
  const androidLabel = document.getElementById('sidebar-android-label');

  if (webLabel) webLabel.textContent = `Available on Web (${WEB_TOOLS.length})`;
  if (androidLabel) androidLabel.textContent = `Android-Only Catalog (${ANDROID_ONLY_TOOLS.length})`;

  const homeTop = document.createElement('a');
  homeTop.href = '#home';
  homeTop.dataset.route = 'home';
  homeTop.textContent = `Tool Hub (${TOOLS_REGISTRY.length})`;
  topNav.appendChild(homeTop);

  // Keep topbar concise with flagship Web tools
  const topQuickIds = ['weight-estimator', 'colorlab', 'specific-gravity', 'unit-converter'];
  for (const id of topQuickIds) {
    const t = findTool(id);
    if (!t) continue;
    const topLink = document.createElement('a');
    topLink.href = `#${t.id}`;
    topLink.dataset.route = t.id;
    topLink.textContent = t.shortName;
    topNav.appendChild(topLink);
  }

  // All complete Web tools directly in sidebar
  for (const tool of WEB_TOOLS) {
    const sideLink = document.createElement('a');
    sideLink.className = 'nav-item';
    sideLink.href = `#${tool.id}`;
    sideLink.dataset.route = tool.id;
    sideLink.innerHTML = `<span class="nav-icon" aria-hidden="true">${tool.icon}</span><span>${esc(tool.shortName)}<span class="nav-meta">${esc(tool.category)}</span></span>`;
    sideTools.appendChild(sideLink);
  }

  // All Android-only tools grouped by category in collapsible sections
  if (sideAndroid) {
    const byCat = new Map();
    for (const tool of ANDROID_ONLY_TOOLS) {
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

function updateActiveNav(routeId) {
  document.querySelectorAll('[data-route]').forEach(el => {
    if (el.dataset.route === routeId) el.setAttribute('aria-current', 'page');
    else el.removeAttribute('aria-current');
  });
}

function renderHome(container) {
  const q = hubFilter.query.trim().toLowerCase();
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

  const cardsHtml = filtered.length
    ? filtered.map(tool => `
        <a class="tool-card ${tool.androidOnly ? 'tool-card-android' : ''}" href="#${tool.id}">
          <div>
            <div class="tool-card-top">
              <span class="tool-card-icon ${tool.androidOnly ? 'is-android' : ''}" aria-hidden="true">${tool.icon}</span>
              <span class="tag ${tool.androidOnly ? 'warn' : 'accent'}">${esc(tool.androidOnly ? 'Android Only' : tool.badge)}</span>
            </div>
            <h2 style="margin-top:.7rem;font-size:1.05rem">${esc(tool.name)}</h2>
            <p class="muted" style="font-size:.86rem;margin-bottom:0">${esc(tool.summary)}</p>
          </div>
          <div class="actions" style="justify-content:space-between;margin-top:.35rem">
            <span class="tag">${esc(tool.category)}</span>
            <strong style="color:${tool.androidOnly ? 'var(--muted)' : 'var(--accent)'};font-size:.84rem">
              ${tool.androidOnly ? 'Android info →' : 'Open tool →'}
            </strong>
          </div>
        </a>
      `).join('')
    : `<div class="card"><p class="muted" style="margin:0">No tools match your current filter. Try clearing the search or selecting <strong>All Tools</strong>.</p></div>`;

  container.innerHTML = `
    <section>
      <div class="page-head">
        <div>
          <p class="eyebrow">MineralAtlas Web · Complete Tool Catalog (${TOOLS_REGISTRY.length} Tools)</p>
          <h1>Offline Gemology &amp; Jewelry Workstation</h1>
          <p class="muted" style="max-width:72ch"><strong>${WEB_TOOLS.length} complete full-parity calculators &amp; laboratories</strong> run natively in your browser with exact formulas from MineralAtlas Android <code>v1.8.2 (Build 64)</code>. The remaining <strong>${ANDROID_ONLY_TOOLS.length} archive/native tools</strong> are transparently cataloged with their Android-only requirements.</p>
        </div>
      </div>

      <div class="notice-banner ok" role="note">
        <strong>100% Client-Side · Ad-Free · Offline-Capable:</strong> Zero partial stubs, zero tracking, zero accounts, and <strong>no data ever leaves your device</strong>.
      </div>

      <div class="card" style="margin-bottom:1rem">
        <div class="hub-controls">
          <div class="chip-row" role="tablist" aria-label="Availability filter">
            <button type="button" class="chip" data-hub-scope="all" aria-pressed="${hubFilter.scope === 'all'}">All Tools (${TOOLS_REGISTRY.length})</button>
            <button type="button" class="chip" data-hub-scope="web" aria-pressed="${hubFilter.scope === 'web'}">Available on Web (${WEB_TOOLS.length})</button>
            <button type="button" class="chip" data-hub-scope="android" aria-pressed="${hubFilter.scope === 'android'}">Android Only (${ANDROID_ONLY_TOOLS.length})</button>
          </div>
          <input type="search" id="hub-search" placeholder="Search all ${TOOLS_REGISTRY.length} tools (e.g. weight, color, SG, optics, pearl, plotter)…" value="${esc(hubFilter.query)}" style="max-width:340px">
        </div>
        <div class="chip-row" style="margin-top:.65rem" aria-label="Category filter">
          ${['All', ...TOOL_CATEGORIES].map(cat =>
            `<button type="button" class="chip" data-hub-cat="${esc(cat)}" aria-pressed="${hubFilter.category === cat}">${esc(cat)}</button>`
          ).join('')}
        </div>
      </div>

      <p class="muted" style="font-size:.84rem;margin:0 0 .5rem">Showing <strong>${filtered.length}</strong> of ${TOOLS_REGISTRY.length} MineralAtlas tools</p>
      <div class="hub-grid">${cardsHtml}</div>

      <div class="card" style="margin-top:1.35rem">
        <h3>Install as an Offline App (PWA)</h3>
        <div class="grid-3" style="margin-top:.65rem">
          <div class="panel"><strong>iPhone / iPad (Safari)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Tap <strong>Share</strong> → <strong>Add to Home Screen</strong> to use all ${WEB_TOOLS.length} Web tools offline with persistent local history.</p></div>
          <div class="panel"><strong>Desktop (Chrome / Edge)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Click <strong>Install App</strong> in the top bar or the address-bar install icon for an instant offline desktop workstation.</p></div>
          <div class="panel"><strong>Full Android Workstation</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Need all ${TOOLS_REGISTRY.length} tools, 4,144 mineral photos, Inclusion Plotter &amp; encrypted SQLite vaults? <a href="../#install">Get Android v1.8.2</a>.</p></div>
        </div>
      </div>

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
            <a class="btn" href="https://roshanravan.omg.lol/jewelry" target="_blank" rel="noopener noreferrer">Open Concierge →</a>
          </div>
        </div>
      </aside>
    </section>
  `;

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
  const quickWeb = WEB_TOOLS.slice(0, 6).map(t =>
    `<a class="chip" style="text-decoration:none" href="#${t.id}">${t.icon} ${esc(t.shortName)}</a>`
  ).join('');

  container.innerHTML = `
    <section>
      <div class="page-head">
        <div>
          <p class="eyebrow">${esc(tool.category)} · Feature ID <code>${esc(tool.androidId)}</code></p>
          <h1>${esc(tool.name)}</h1>
        </div>
        <span class="tag warn" style="font-size:.82rem;padding:.32rem .75rem">Only available in Android version</span>
      </div>

      <div class="card android-only-card">
        <div class="notice-banner warn" role="note" style="margin-bottom:1rem">
          <strong>Only available in Android version:</strong> This tool is intentionally gated on MineralAtlas Web rather than offered as a partial stub.
        </div>

        <h2>What This Tool Does in MineralAtlas Android</h2>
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

      <div class="card">
        <h3>Complete Full-Parity Tools Available Right Now on Web (${WEB_TOOLS.length})</h3>
        <p class="muted" style="font-size:.86rem">Every Web-enabled tool below implements the full Android scientific engine with zero compromises:</p>
        <div class="chip-row">${quickWeb}</div>
      </div>
    </section>
  `;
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
    updateActiveNav('home');
    document.title = 'MineralAtlas Web · Offline Gemology & Jewelry Workstation';
    renderHome(view);
    return;
  }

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
    view.innerHTML = '';
    const cleanup = mod.mount(view, { showToast, copyText });
    if (typeof cleanup === 'function') activeUnmount = cleanup;
    document.getElementById('app-main')?.focus({ preventScroll: true });
  } catch (err) {
    view.innerHTML = `<div class="notice-banner err"><strong>Failed to load ${esc(tool.name)}:</strong> ${esc(err?.message || err)}</div>`;
  }
}

function boot() {
  initThemeSwitcher();
  buildNavMenus();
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
