import { TOOLS_REGISTRY, findTool } from './tools-registry.js';

const THEME_KEY = 'mineralatlas-theme';
const VALID_THEMES = new Set(['light', 'dark', 'amoled']);

let activeUnmount = null;
let toastTimer = null;
let deferredInstallPrompt = null;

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

  const homeTop = document.createElement('a');
  homeTop.href = '#home';
  homeTop.dataset.route = 'home';
  homeTop.textContent = 'Tool Hub';
  topNav.appendChild(homeTop);

  for (const tool of TOOLS_REGISTRY) {
    const topLink = document.createElement('a');
    topLink.href = `#${tool.id}`;
    topLink.dataset.route = tool.id;
    topLink.textContent = tool.shortName;
    topNav.appendChild(topLink);

    const sideLink = document.createElement('a');
    sideLink.className = 'nav-item';
    sideLink.href = `#${tool.id}`;
    sideLink.dataset.route = tool.id;
    sideLink.innerHTML = `<span class="nav-icon" aria-hidden="true">${tool.icon}</span><span>${tool.shortName}<span class="nav-meta">${tool.category}</span></span>`;
    sideTools.appendChild(sideLink);
  }
}

function updateActiveNav(routeId) {
  document.querySelectorAll('[data-route]').forEach(el => {
    if (el.dataset.route === routeId) el.setAttribute('aria-current', 'page');
    else el.removeAttribute('aria-current');
  });
}

function renderHome(container) {
  const cardsHtml = TOOLS_REGISTRY.map(tool => `
    <a class="tool-card" href="#${tool.id}">
      <div>
        <div class="tool-card-top">
          <span class="tool-card-icon" aria-hidden="true">${tool.icon}</span>
          <span class="tag accent">${tool.badge}</span>
        </div>
        <h2 style="margin-top:.75rem">${tool.name}</h2>
        <p class="muted" style="font-size:.9rem">${tool.summary}</p>
      </div>
      <div class="actions" style="justify-content:space-between">
        <span class="tag">${tool.category}</span>
        <strong style="color:var(--accent);font-size:.88rem">Open tool →</strong>
      </div>
    </a>
  `).join('');

  container.innerHTML = `
    <section>
      <div class="page-head">
        <div>
          <p class="eyebrow">MineralAtlas Web · Phase 1 Standalone PWA</p>
          <h1>Offline Gemology &amp; Jewelry Workstation</h1>
          <p class="muted" style="max-width:68ch">Exact scientific formulas ported directly from MineralAtlas Android <code>v1.8.2 (Build 64)</code>. Runs 100% inside your browser on iPhone, iPad, Android, macOS, and Windows.</p>
        </div>
      </div>

      <div class="notice-banner ok" role="note">
        <strong>100% Client-Side · Ad-Free · Offline-Capable:</strong> All calculations, imported CSV price lists, colorimetry math, and saved history execute locally in your browser. Zero tracking, zero accounts, and <strong>no data ever leaves your device</strong>.
      </div>

      <div class="hub-grid">${cardsHtml}</div>

      <div class="card" style="margin-top:1.35rem">
        <h3>Install as an Offline App (PWA)</h3>
        <p class="muted" style="margin-bottom:.5rem">Add MineralAtlas Web to your Home Screen or Desktop to use every calculator without an internet connection:</p>
        <div class="grid-3" style="margin-top:.65rem">
          <div class="panel"><strong>iPhone / iPad (Safari)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Tap <strong>Share</strong> → <strong>Add to Home Screen</strong>. Installed PWAs preserve local history and imported CSVs reliably.</p></div>
          <div class="panel"><strong>Desktop (Chrome / Edge)</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Click the <strong>Install App</strong> button in the top bar or the address-bar install icon.</p></div>
          <div class="panel"><strong>Full Android Workstation</strong><p class="muted" style="font-size:.86rem;margin-bottom:0">Need all 100 features, 4,144 mineral photos, Inclusion Plotter &amp; Rapaport login? <a href="../#install">Get Android v1.8.2</a>.</p></div>
        </div>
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
  document.title = `${tool.name} · MineralAtlas Web`;
  view.innerHTML = `<div class="card"><p class="muted">Loading ${tool.name}…</p></div>`;

  try {
    const mod = await tool.load();
    view.innerHTML = '';
    const cleanup = mod.mount(view, { showToast, copyText });
    if (typeof cleanup === 'function') activeUnmount = cleanup;
    document.getElementById('app-main')?.focus({ preventScroll: true });
  } catch (err) {
    view.innerHTML = `<div class="notice-banner err"><strong>Failed to load ${tool.name}:</strong> ${String(err?.message || err)}</div>`;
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
