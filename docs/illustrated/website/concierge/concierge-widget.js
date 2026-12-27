/**
 * MineralAtlas Website AI Concierge — Floating Chat Button & Expandable Panel
 *
 * Exclusively for the public-facing MineralAtlas website (https://roshanravan.omg.lol/MineralAtlas/).
 * - Discreet floating bottom-right button (#ma-concierge-toggle), never auto-opens
 * - Lazy-loads knowledge-index.json only when the visitor opens the panel
 * - Matches website branding, emerald/teal palette, and System / Light / Dark / AMOLED themes
 * - Full keyboard accessibility: Escape dismissal, Tab/Shift+Tab focus management,
 *   return focus to toggle button, aria-live announcements, and prefers-reduced-motion support
 */

import { createConciergeAdapter } from './concierge-adapter.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function detectVisibleSection() {
  const ids = ['home', 'web-app', 'install', 'whats-new', 'features', 'gallery', 'calculators', 'videos', 'docs', 'about'];
  let best = 'home';
  for (const id of ids) {
    const el = document.getElementById(id);
    if (!el) continue;
    const rect = el.getBoundingClientRect();
    if (rect.top <= window.innerHeight * 0.45) best = id;
  }
  return best;
}

function initWebsiteConcierge() {
  if (document.getElementById('ma-concierge-root')) return;

  // Optional future host config hook (window.MINERALATLAS_CONCIERGE_CONFIG; disabled by default)
  const adapter = createConciergeAdapter();

  let isOpen = false;
  let isMinimized = false;
  let isLoading = false;
  let errorMsg = '';
  let greeting = 'Welcome to MineralAtlas. Ask about features, downloads, the Web App, or gemology & mineralogy concepts.';
  let suggestions = [
    'What is MineralAtlas and how do I install it?',
    'What is the difference between the Web App and Android Full Edition?',
    'What is the difference between ruby and red spinel?',
    'Which scientific calculators and laboratories are included?',
  ];
  let turns = [];
  let memory = {};
  let copiedIdx = -1;

  const root = document.createElement('div');
  root.id = 'ma-concierge-root';
  root.className = 'ma-concierge-root';

  const toggleBtn = document.createElement('button');
  toggleBtn.id = 'ma-concierge-toggle';
  toggleBtn.type = 'button';
  toggleBtn.className = 'ma-concierge-fab';
  toggleBtn.setAttribute('aria-haspopup', 'dialog');
  toggleBtn.setAttribute('aria-expanded', 'false');
  toggleBtn.setAttribute('aria-controls', 'ma-concierge-panel');
  toggleBtn.setAttribute('aria-label', 'Open MineralAtlas AI Concierge');
  toggleBtn.innerHTML = `
    <img src="assets/logo.png" width="22" height="22" alt="" aria-hidden="true">
    <span>Ask MineralAtlas AI</span>
  `;

  const panel = document.createElement('section');
  panel.id = 'ma-concierge-panel';
  panel.className = 'ma-concierge-panel';
  panel.setAttribute('role', 'dialog');
  panel.setAttribute('aria-labelledby', 'ma-concierge-title');
  panel.hidden = true;

  root.appendChild(panel);
  root.appendChild(toggleBtn);
  document.body.appendChild(root);

  function formatBody(text) {
    return esc(text).replace(/\n/g, '<br>');
  }

  async function copyAnswer(text, idx) {
    let ok = false;
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(text);
        ok = true;
      }
    } catch {}
    if (!ok) {
      try {
        const ta = document.createElement('textarea');
        ta.value = text;
        ta.setAttribute('readonly', '');
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        ok = document.execCommand('copy');
        ta.remove();
      } catch {}
    }
    if (ok) {
      copiedIdx = idx;
      renderPanel();
      setTimeout(() => { if (copiedIdx === idx) { copiedIdx = -1; if (isOpen) renderPanel(); } }, 1800);
    }
  }

  function getFocusables() {
    return [...panel.querySelectorAll('button:not([disabled]), a[href], input:not([disabled]), summary')]
      .filter(el => el.offsetParent !== null);
  }

  function renderPanel() {
    panel.classList.toggle('is-minimized', isMinimized);
    const section = detectVisibleSection();
    panel.innerHTML = `
      <div class="ma-concierge-head">
        <div class="ma-concierge-brand">
          <img src="assets/logo.png" width="24" height="24" alt="" aria-hidden="true">
          <div>
            <div class="ma-concierge-title-row">
              <h2 id="ma-concierge-title">MineralAtlas AI</h2>
              <span class="ma-concierge-badge">${adapter.enabled ? 'Hybrid AI' : 'Offline Ready'}</span>
            </div>
            <span class="ma-concierge-sub">Mineralogy, Gemology &amp; Product Concierge</span>
          </div>
        </div>
        <div class="ma-concierge-head-actions">
          ${turns.length && !isMinimized ? '<button type="button" class="ma-c-icon-btn" id="ma-c-clear" title="Clear conversation" aria-label="Clear conversation">Clear</button>' : ''}
          <button type="button" class="ma-c-icon-btn" id="ma-c-min" title="${isMinimized ? 'Expand chat' : 'Minimize chat'}" aria-label="${isMinimized ? 'Expand chat' : 'Minimize chat'}">${isMinimized ? '▢' : '—'}</button>
          <button type="button" class="ma-c-icon-btn" id="ma-c-close" title="Close chat" aria-label="Close MineralAtlas AI">✕</button>
        </div>
      </div>

      ${isMinimized ? '' : `
        <div class="ma-concierge-body" id="ma-c-messages" aria-live="polite" aria-relevant="additions">
          ${errorMsg ? `<div class="ma-c-alert" role="alert">${esc(errorMsg)}</div>` : ''}
          ${!turns.length ? `
            <div class="ma-c-welcome">
              <p class="ma-c-welcome-text">${esc(greeting)}</p>
              <p class="ma-c-welcome-note">Runs offline in your browser from verified public MineralAtlas documentation. Current section: <code>#${esc(section)}</code>.</p>
            </div>
            <div class="ma-c-starters">
              <span class="ma-c-starters-label">Suggested questions</span>
              ${suggestions.map(q => `<button type="button" class="ma-c-starter" data-q="${esc(q)}">${esc(q)}</button>`).join('')}
            </div>
          ` : turns.map((t, i) => {
            if (t.isUser) {
              return `<div class="ma-c-row is-user"><div class="ma-c-bubble-user">${esc(t.text)}</div></div>`;
            }
            const r = t.response;
            const modeClass = String(r.mode || 'offline_tool_match').replace(/[^a-z0-9_-]/gi, '');
            const badgeText = r.badge || (r.mode === 'ai_guided' ? 'AI GUIDED' : (r.mode === 'clarify' ? 'CLARIFY' : (r.mode === 'policy_guard' ? 'POLICY GUARD' : 'OFFLINE TOOL MATCH')));
            const recTools = Array.isArray(r.recommendedTools) ? r.recommendedTools : [];
            const followList = Array.isArray(r.followUpQuestions) && r.followUpQuestions.length ? r.followUpQuestions : (r.followUps || []);
            return `
              <article class="ma-c-row is-bot">
                <div class="ma-c-bubble-bot">
                  <div class="ma-c-meta">
                    <span class="ma-c-pill is-${esc(modeClass)}">${esc(badgeText)}</span>
                    <button type="button" class="ma-c-copy" data-copy="${i}">${copiedIdx === i ? 'Copied' : 'Copy'}</button>
                  </div>
                  <div class="ma-c-text">${formatBody(r.reply || r.answer)}</div>
                  ${recTools.length ? `
                    <div class="ma-c-tool-cards" aria-label="Recommended tools">
                      ${recTools.map(tl => `
                        <a class="ma-c-tool-btn" href="${esc(tl.route)}" data-inpage="1">
                          <span class="ma-c-tool-btn-top">Open ${esc(tl.label)} →</span>
                          ${tl.reason ? `<span class="ma-c-tool-btn-reason">${esc(tl.reason)}</span>` : ''}
                        </a>
                      `).join('')}
                    </div>
                  ` : ''}
                  ${r.details ? `
                    <details class="ma-c-details">
                      <summary>More details</summary>
                      <div class="ma-c-details-body">${formatBody(r.details)}</div>
                    </details>
                  ` : ''}
                  ${r.links?.length ? `
                    <div class="ma-c-links">
                      ${r.links.map(l => `<a class="ma-c-link" href="${esc(l.href)}"${l.external ? ' target="_blank" rel="noopener noreferrer"' : ' data-inpage="1"'}>${esc(l.label)}${l.external ? ' ↗' : ' →'}</a>`).join('')}
                    </div>
                  ` : ''}
                  ${r.sourceLabel ? `<div class="ma-c-source">Source: ${esc(r.sourceLabel)}</div>` : ''}
                  ${followList.length ? `
                    <div class="ma-c-followups">
                      ${followList.map(q => `<button type="button" class="ma-c-chip" data-q="${esc(q)}">${esc(q)}</button>`).join('')}
                    </div>
                  ` : ''}
                </div>
              </article>
            `;
          }).join('')}
          ${isLoading ? '<div class="ma-c-loading">Searching verified MineralAtlas knowledge…</div>' : ''}
        </div>

        <form class="ma-concierge-form" id="ma-c-form">
          <label class="skip" for="ma-c-input">Ask MineralAtlas AI</label>
          <input id="ma-c-input" type="text" maxlength="500" autocomplete="off" placeholder="Ask about features, downloads, gems…" ${isLoading ? 'disabled' : ''}>
          <button type="submit" class="ma-c-send" id="ma-c-send" ${isLoading ? 'disabled' : ''}>Send</button>
        </form>
      `}
    `;

    panel.querySelector('#ma-c-close')?.addEventListener('click', close);
    panel.querySelector('#ma-c-min')?.addEventListener('click', () => {
      isMinimized = !isMinimized;
      renderPanel();
      if (!isMinimized) panel.querySelector('#ma-c-input')?.focus();
    });
    panel.querySelector('#ma-c-clear')?.addEventListener('click', () => {
      turns = [];
      memory = {};
      errorMsg = '';
      renderPanel();
      panel.querySelector('#ma-c-input')?.focus();
    });
    panel.querySelectorAll('[data-q]').forEach(btn => {
      btn.addEventListener('click', () => ask(btn.dataset.q));
    });
    panel.querySelectorAll('[data-copy]').forEach(btn => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.dataset.copy);
        const r = turns[idx]?.response;
        if (!r) return;
        copyAnswer(r.details ? `${r.answer}\n\n${r.details}` : r.answer, idx);
      });
    });
    panel.querySelectorAll('a[data-inpage]').forEach(a => {
      a.addEventListener('click', () => {
        if (window.innerWidth <= 640) { isMinimized = true; renderPanel(); }
      });
    });
    panel.querySelector('#ma-c-form')?.addEventListener('submit', e => {
      e.preventDefault();
      const inp = panel.querySelector('#ma-c-input');
      if (inp) ask(inp.value);
    });

    const body = panel.querySelector('#ma-c-messages');
    if (body) body.scrollTop = body.scrollHeight;
  }

  async function ask(rawQ) {
    const q = String(rawQ ?? '').trim();
    if (!q || isLoading) return;
    turns = [...turns, { isUser: true, text: q }].slice(-40);
    isLoading = true;
    errorMsg = '';
    renderPanel();
    try {
      const res = await adapter.ask(q, { sectionId: detectVisibleSection() }, memory);
      memory = res.updatedMemory || memory;
      turns = [...turns, { isUser: false, text: res.answer, response: res }].slice(-40);
    } catch (err) {
      errorMsg = err?.message || 'Unable to answer right now.';
    } finally {
      isLoading = false;
      renderPanel();
      panel.querySelector('#ma-c-input')?.focus();
    }
  }

  async function open() {
    if (isOpen) {
      if (isMinimized) { isMinimized = false; renderPanel(); panel.querySelector('#ma-c-input')?.focus(); }
      return;
    }
    isOpen = true;
    isMinimized = false;
    panel.hidden = false;
    toggleBtn.hidden = true;
    toggleBtn.setAttribute('aria-expanded', 'true');
    renderPanel();
    try {
      const intro = await adapter.intro({ sectionId: detectVisibleSection() });
      greeting = intro.greeting;
      suggestions = intro.suggestions;
      errorMsg = '';
    } catch (err) {
      errorMsg = err?.message || 'Knowledge index failed to load.';
    }
    if (isOpen) {
      renderPanel();
      panel.querySelector('#ma-c-input')?.focus();
    }
  }

  function close() {
    if (!isOpen) return;
    isOpen = false;
    isMinimized = false;
    panel.hidden = true;
    toggleBtn.hidden = false;
    toggleBtn.setAttribute('aria-expanded', 'false');
    toggleBtn.focus();
  }

  toggleBtn.addEventListener('click', open);
  panel.addEventListener('keydown', e => {
    if (e.key === 'Escape') {
      e.preventDefault();
      close();
      return;
    }
    if (e.key === 'Tab' && !isMinimized) {
      const focusables = getFocusables();
      if (!focusables.length) return;
      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
    }
  });
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initWebsiteConcierge);
} else {
  initWebsiteConcierge();
}
