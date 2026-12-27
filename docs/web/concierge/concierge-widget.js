/**
 * MineralAtlas Scientific Assistant — Floating Workstation Chat Widget
 *
 * Exclusively for MineralAtlas Web (https://roshanravan.omg.lol/MineralAtlas/web/).
 * - Discreet floating launcher (#maw-concierge-toggle), never auto-opens
 * - Lazy-loads ./knowledge-index.json only when opened (0 eager fetch on #home load)
 * - Read-only workstation route context via window.location.hash + active tool heading
 * - Never modifies existing workstation tools, engines, calculators, or state
 * - Inherits System / Light / Dark / AMOLED tokens from docs/web/css/app.css
 * - Full keyboard accessibility: Escape dismissal, Tab/Shift+Tab focus trap, aria-live
 */

import { createWebConciergeAdapter } from './concierge-adapter.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function getWorkstationContext() {
  const rawHash = (window.location.hash || '#home').replace(/^#/, '').split('?')[0].trim() || 'home';
  const heading = document.querySelector('#app-view h1, #app-view .tool-title')?.textContent?.trim() || '';
  return {
    route: rawHash,
    toolName: heading || (rawHash === 'home' ? 'Tool Hub' : rawHash),
  };
}

function initScientificAssistant() {
  if (document.getElementById('maw-concierge-root')) return;

  const adapter = createWebConciergeAdapter();

  let isOpen = false;
  let isMinimized = false;
  let isLoading = false;
  let errorMsg = '';
  let greeting = 'Welcome to MineralAtlas Scientific Assistant. Ask about mineralogy, gemological separations, optical and physical properties, formulas, or how to use the open workstation tool.';
  let suggestions = [
    'How do I distinguish ruby from red spinel?',
    'Explain birefringence and optic sign',
    'Compare moissanite and diamond',
    'Which identification tool should I use?',
  ];
  let activeToolInfo = null;
  let turns = [];
  let memory = {};
  let copiedIdx = -1;

  const root = document.createElement('div');
  root.id = 'maw-concierge-root';
  root.className = 'maw-concierge-root';

  const toggleBtn = document.createElement('button');
  toggleBtn.id = 'maw-concierge-toggle';
  toggleBtn.type = 'button';
  toggleBtn.className = 'maw-concierge-fab';
  toggleBtn.setAttribute('aria-haspopup', 'dialog');
  toggleBtn.setAttribute('aria-expanded', 'false');
  toggleBtn.setAttribute('aria-controls', 'maw-concierge-panel');
  toggleBtn.setAttribute('aria-label', 'Open MineralAtlas Scientific Assistant');
  toggleBtn.innerHTML = `
    <img src="./assets/icon.svg" width="20" height="20" alt="" aria-hidden="true">
    <span>Scientific AI</span>
  `;

  const panel = document.createElement('section');
  panel.id = 'maw-concierge-panel';
  panel.className = 'maw-concierge-panel';
  panel.setAttribute('role', 'dialog');
  panel.setAttribute('aria-labelledby', 'maw-concierge-title');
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

  async function syncContextFromRoute() {
    if (!isOpen) return;
    const wasInPanel = panel.contains(document.activeElement);
    const ctx = getWorkstationContext();
    try {
      const intro = await adapter.intro(ctx);
      greeting = intro.greeting;
      suggestions = intro.suggestions;
      activeToolInfo = intro.activeTool;
      renderPanel();
      if (wasInPanel && !isMinimized) panel.querySelector('#maw-c-input')?.focus();
    } catch {}
  }

  function renderPanel() {
    panel.classList.toggle('is-minimized', isMinimized);
    const ctx = getWorkstationContext();
    const ctxLabel = activeToolInfo?.shortName || ctx.toolName || 'Tool Hub';
    panel.innerHTML = `
      <div class="maw-concierge-head">
        <div class="maw-concierge-brand">
          <img src="./assets/icon.svg" width="24" height="24" alt="" aria-hidden="true">
          <div>
            <div class="maw-concierge-title-row">
              <h2 id="maw-concierge-title">Scientific Assistant</h2>
              <span class="maw-concierge-badge">${adapter.enabled ? 'Hybrid AI' : 'Offline RAG'}</span>
            </div>
            <span class="maw-concierge-sub">Mineralogy · Gemology · Workstation Guide</span>
          </div>
        </div>
        <div class="maw-concierge-head-actions">
          ${turns.length && !isMinimized ? '<button type="button" class="maw-c-icon-btn" id="maw-c-clear" title="Clear conversation" aria-label="Clear conversation">Clear</button>' : ''}
          <button type="button" class="maw-c-icon-btn" id="maw-c-min" title="${isMinimized ? 'Expand assistant' : 'Minimize assistant'}" aria-label="${isMinimized ? 'Expand assistant' : 'Minimize assistant'}">${isMinimized ? '▢' : '—'}</button>
          <button type="button" class="maw-c-icon-btn" id="maw-c-close" title="Close assistant" aria-label="Close Scientific Assistant">✕</button>
        </div>
      </div>

      ${isMinimized ? '' : `
        <div class="maw-c-ctx-bar" id="maw-c-ctx-bar">
          <span class="maw-c-ctx-dot" aria-hidden="true"></span>
          <span>Context: <strong>${esc(ctxLabel)}</strong> <code>#${esc(ctx.route)}</code></span>
        </div>
        <div class="maw-concierge-body" id="maw-c-messages" aria-live="polite" aria-relevant="additions">
          ${errorMsg ? `<div class="maw-c-alert" role="alert">${esc(errorMsg)}</div>` : ''}
          ${!turns.length ? `
            <div class="maw-c-welcome">
              <p class="maw-c-welcome-text">${esc(greeting)}</p>
              <p class="maw-c-welcome-note">100% client-side scientific reference across 99 tools, 60 formulas, 91 gemstone profiles &amp; 318 technical terms. Zero tracking.</p>
            </div>
            <div class="maw-c-starters">
              <span class="maw-c-starters-label">Suggested scientific questions</span>
              ${suggestions.map(q => `<button type="button" class="maw-c-starter" data-q="${esc(q)}">${esc(q)}</button>`).join('')}
            </div>
          ` : turns.map((t, i) => {
            if (t.isUser) {
              return `<div class="maw-c-row is-user"><div class="maw-c-bubble-user">${esc(t.text)}</div></div>`;
            }
            const r = t.response;
            const modeClass = String(r.mode || 'offline_tool_match').replace(/[^a-z0-9_-]/gi, '');
            const badgeText = r.badge || (r.mode === 'ai_guided' ? 'AI GUIDED' : (r.mode === 'clarify' ? 'CLARIFY' : (r.mode === 'policy_guard' ? 'POLICY GUARD' : 'OFFLINE TOOL MATCH')));
            const recTools = Array.isArray(r.recommendedTools) ? r.recommendedTools : [];
            const followList = Array.isArray(r.followUpQuestions) && r.followUpQuestions.length ? r.followUpQuestions : (r.followUps || []);
            return `
              <article class="maw-c-row is-bot">
                <div class="maw-c-bubble-bot">
                  <div class="maw-c-meta">
                    <span class="maw-c-pill is-${esc(modeClass)}">${esc(badgeText)}</span>
                    <button type="button" class="maw-c-copy" data-copy="${i}">${copiedIdx === i ? 'Copied' : 'Copy'}</button>
                  </div>
                  <div class="maw-c-text">${formatBody(r.reply || r.answer)}</div>
                  ${recTools.length ? `
                    <div class="maw-c-tool-cards" aria-label="Recommended tools">
                      ${recTools.map(tl => `
                        <a class="maw-c-tool-btn" href="${esc(tl.route)}" data-tool-nav="1">
                          <span class="maw-c-tool-btn-top">Open ${esc(tl.label)} →</span>
                          ${tl.reason ? `<span class="maw-c-tool-btn-reason">${esc(tl.reason)}</span>` : ''}
                        </a>
                      `).join('')}
                    </div>
                  ` : ''}
                  ${r.details ? `
                    <details class="maw-c-details">
                      <summary>Scientific details &amp; formula notes</summary>
                      <div class="maw-c-details-body">${formatBody(r.details)}</div>
                    </details>
                  ` : ''}
                  ${r.links?.length ? `
                    <div class="maw-c-links">
                      ${r.links.map(l => `<a class="maw-c-link" href="${esc(l.href)}"${l.external ? ' target="_blank" rel="noopener noreferrer"' : ' data-tool-nav="1"'}>${esc(l.label)}${l.external ? ' ↗' : ' →'}</a>`).join('')}
                    </div>
                  ` : ''}
                  ${r.sourceLabel ? `<div class="maw-c-source">Source: ${esc(r.sourceLabel)}</div>` : ''}
                  ${followList.length ? `
                    <div class="maw-c-followups">
                      ${followList.map(q => `<button type="button" class="maw-c-chip" data-q="${esc(q)}">${esc(q)}</button>`).join('')}
                    </div>
                  ` : ''}
                </div>
              </article>
            `;
          }).join('')}
          ${isLoading ? '<div class="maw-c-loading">Querying verified scientific index…</div>' : ''}
        </div>

        <form class="maw-concierge-form" id="maw-c-form">
          <label class="skip" for="maw-c-input">Ask MineralAtlas Scientific Assistant</label>
          <input id="maw-c-input" type="text" maxlength="500" autocomplete="off" placeholder="Ask about RI, SG, formulas, separations…" ${isLoading ? 'disabled' : ''}>
          <button type="submit" class="maw-c-send" id="maw-c-send" ${isLoading ? 'disabled' : ''}>Send</button>
        </form>
      `}
    `;

    panel.querySelector('#maw-c-close')?.addEventListener('click', close);
    panel.querySelector('#maw-c-min')?.addEventListener('click', () => {
      isMinimized = !isMinimized;
      renderPanel();
      if (!isMinimized) panel.querySelector('#maw-c-input')?.focus();
    });
    panel.querySelector('#maw-c-clear')?.addEventListener('click', () => {
      turns = [];
      memory = {};
      errorMsg = '';
      renderPanel();
      panel.querySelector('#maw-c-input')?.focus();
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
    panel.querySelectorAll('a[data-tool-nav]').forEach(a => {
      a.addEventListener('click', () => {
        if (window.innerWidth <= 640) { isMinimized = true; renderPanel(); }
      });
    });
    panel.querySelector('#maw-c-form')?.addEventListener('submit', e => {
      e.preventDefault();
      const inp = panel.querySelector('#maw-c-input');
      if (inp) ask(inp.value);
    });

    const body = panel.querySelector('#maw-c-messages');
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
      const res = await adapter.ask(q, getWorkstationContext(), memory);
      memory = res.updatedMemory || memory;
      turns = [...turns, { isUser: false, text: res.answer, response: res }].slice(-40);
    } catch (err) {
      errorMsg = err?.message || 'Unable to answer right now.';
    } finally {
      isLoading = false;
      renderPanel();
      panel.querySelector('#maw-c-input')?.focus();
    }
  }

  async function open() {
    if (isOpen) {
      if (isMinimized) { isMinimized = false; renderPanel(); panel.querySelector('#maw-c-input')?.focus(); }
      return;
    }
    isOpen = true;
    isMinimized = false;
    panel.hidden = false;
    toggleBtn.hidden = true;
    toggleBtn.setAttribute('aria-expanded', 'true');
    renderPanel();
    panel.querySelector('#maw-c-input')?.focus();
    try {
      const intro = await adapter.intro(getWorkstationContext());
      greeting = intro.greeting;
      suggestions = intro.suggestions;
      activeToolInfo = intro.activeTool;
      errorMsg = '';
    } catch (err) {
      errorMsg = err?.message || 'Scientific knowledge index failed to load.';
    }
    if (isOpen) {
      renderPanel();
      requestAnimationFrame(() => panel.querySelector('#maw-c-input')?.focus());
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
  window.addEventListener('hashchange', () => {
    setTimeout(syncContextFromRoute, 40);
  });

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
  document.addEventListener('DOMContentLoaded', initScientificAssistant);
} else {
  initScientificAssistant();
}
