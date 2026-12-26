/**
 * MineralAtlas Web — Gem & Mineral Dictionary & Optical Properties Reference UI
 *
 * Exports:
 * - mountDictionary(container, ctx)         -> ref.dictionary (#gem-dictionary)
 * - mountOpticalProperties(container, ctx)  -> ref.optics     (#optical-properties)
 *
 * Lazy-loads docs/web/data/dictionary_index.json (4,410 entries: 318 curated + 4,092 mineral facts).
 * Persists user dictionary bookmarks in localStorage.
 */

import {
  loadDictionaryData,
  searchDictionary,
  findExactTerm,
  formatEntryCopyText,
} from '../engines/dictionary-engine.js';

const BOOKMARK_KEY = 'mineralatlas-dict-bookmarks';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function loadBookmarks() {
  try {
    const raw = JSON.parse(localStorage.getItem(BOOKMARK_KEY) || '[]');
    return Array.isArray(raw) ? new Set(raw) : new Set();
  } catch {
    return new Set();
  }
}

function saveBookmarks(set) {
  try { localStorage.setItem(BOOKMARK_KEY, JSON.stringify([...set])); } catch {}
}

function mountSharedDictionary(container, ctx, { opticalMode = false } = {}) {
  let alive = true;
  let index = null;
  const bookmarks = loadBookmarks();
  const state = {
    text: '',
    category: opticalMode ? 'Optics' : '',
    status: '',
    letter: '',
    savedOnly: false,
    curatedOnly: opticalMode,
    expandedId: null,
    page: 0,
  };
  const PAGE_SIZE = 60;
  const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Dictionary &amp; Optics &middot; Lazy Dataset</span>
          <h2>${opticalMode ? 'Optical Properties Reference' : 'Gem & Mineral Dictionary'}</h2>
          <p>${opticalMode
            ? 'Focused gemological reference covering refractive index, birefringence, pleochroism, dispersion, optic sign, interference figures, and optical phenomena.'
            : 'Searchable gemological & mineralogical dictionary covering curated definitions, trade misnomers, treatments, 118 elements, and 4,092 mineral species facts.'}</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy dictionary index (<code>dictionary_index.json</code>) on demand\u2026</p></div>
    `;
    loadDictionaryData()
      .then(d => { if (!alive) return; index = d; render(); })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Could not load dictionary index.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="dict-retry">Retry</button></div>
        `;
        container.querySelector('#dict-retry')?.addEventListener('click', load);
      });
  };

  function render() {
    if (!index) return;
    const res = searchDictionary(index, {
      text: state.text,
      category: state.category,
      status: state.status,
      letter: state.letter,
      bookmarks: state.savedOnly ? bookmarks : null,
      curatedOnly: state.curatedOnly,
      offset: state.page * PAGE_SIZE,
      limit: PAGE_SIZE,
    });
    const totalPages = Math.max(1, Math.ceil(res.total / PAGE_SIZE));
    if (state.page >= totalPages && res.total > 0) {
      state.page = 0;
      render();
      return;
    }

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Dictionary &amp; Optics &middot; ${index.counts.total.toLocaleString()} Entries</span>
          <h2>${opticalMode ? 'Optical Properties Reference' : 'Gem & Mineral Dictionary'}</h2>
          <p>${opticalMode
            ? `Pre-filtered to Optical Properties (${index.counts.optics} core optical terms) with instant cross-linking into the full ${index.counts.total.toLocaleString()}-entry gemological &amp; mineralogical glossary.`
            : `${index.counts.curated} curated gemological definitions (with Danai 2009 / GIA / IUPAC citations) plus ${index.counts.mineralFacts.toLocaleString()} historical mineral fact sheets, typo-tolerant search &amp; bookmarks.`}</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div class="grid-3">
          <div class="field">
            <label for="dict-q">Search term, alias, abbreviation, or definition</label>
            <input id="dict-q" type="text" value="${esc(state.text)}" placeholder="${opticalMode ? 'e.g. birefringence, uniaxial, TIR, dispersion\u2026' : 'e.g. corundum, ADR, balas ruby, pleochroism, beryl\u2026'}" />
          </div>
          <div class="field">
            <label for="dict-cat">Category</label>
            <select id="dict-cat">
              <option value=""${state.category === '' ? ' selected' : ''}>All categories</option>
              ${[...index.categories].sort((a, b) => a.label.localeCompare(b.label)).map(c =>
                `<option value="${esc(c.key)}"${state.category === c.key ? ' selected' : ''}>${esc(c.label)}</option>`
              ).join('')}
            </select>
          </div>
          <div class="field">
            <label for="dict-st">Terminology status</label>
            <select id="dict-st">
              <option value=""${state.status === '' ? ' selected' : ''}>All statuses</option>
              ${index.statuses.map(s => `<option value="${esc(s)}"${state.status === s ? ' selected' : ''}>${esc(s)}</option>`).join('')}
            </select>
          </div>
        </div>

        <div class="actions" style="margin-top:10px;">
          <button type="button" class="btn-sm${state.curatedOnly ? ' primary' : ''}" id="dict-curated">Curated definitions only (${index.counts.curated})</button>
          <button type="button" class="btn-sm${state.savedOnly ? ' primary' : ''}" id="dict-bm">Bookmarks (${bookmarks.size})</button>
          <button type="button" class="btn-sm" id="dict-reset">Reset</button>
          ${opticalMode
            ? `<button type="button" class="btn-sm" id="dict-switch">Open Full Dictionary &rarr;</button>`
            : `<button type="button" class="btn-sm" id="dict-switch">Optical Properties Focus &rarr;</button>`}
        </div>

        <div class="actions" style="margin-top:10px;gap:4px;">
          <button type="button" class="btn-sm${state.letter === '' ? ' primary' : ''}" data-letter="">A\u2013Z</button>
          ${LETTERS.map(l => `<button type="button" class="btn-sm${state.letter === l ? ' primary' : ''}" data-letter="${l}" style="min-width:30px;padding:4px 7px;">${l}</button>`).join('')}
        </div>
      </div>

      <div class="actions" style="margin-bottom:10px;justify-content:space-between;">
        <span class="pill">${res.total.toLocaleString()} ${res.total === 1 ? 'entry' : 'entries'}${res.fuzzy ? ' (similar spelling)' : ''}</span>
        ${totalPages > 1 ? `<span class="muted" style="font-size:0.83rem;">Page ${state.page + 1} / ${totalPages}</span>` : ''}
      </div>

      <div class="card" style="padding:0;overflow:hidden;">
        ${res.rows.length === 0 ? `
          <div style="padding:18px;"><p class="muted" style="margin:0;">No matching dictionary entries. Try clearing filters or checking spelling.</p></div>
        ` : res.rows.map(({ entry: e, match }) => {
          const open = state.expandedId === e.id;
          const isSaved = bookmarks.has(e.id);
          const metaParts = [match, e.categoryLabel, e.status !== 'Current' ? e.status : null].filter(Boolean);
          return `
            <div style="border-bottom:1px solid var(--border);">
              <button type="button" data-toggle="${esc(e.id)}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;">
                <div style="min-width:0;">
                  <div style="font-weight:600;font-size:0.96rem;">
                    ${esc(e.title)}
                    ${e.abbreviations.length ? `<span class="pill" style="margin-left:6px;">${esc(e.abbreviations.join(', '))}</span>` : ''}
                    ${e.status === 'Misleading' ? '<span class="badge warn" style="margin-left:6px;">Misleading</span>' : ''}
                    ${isSaved ? '<span class="badge ok" style="margin-left:6px;">Saved</span>' : ''}
                  </div>
                  <div class="muted" style="font-size:0.8rem;margin-top:2px;">${esc(metaParts.join(' \u00b7 '))}</div>
                </div>
                <span style="font-weight:700;color:var(--accent);font-size:1.1rem;flex:0 0 auto;">${open ? '\u2212' : '+'}</span>
              </button>
              ${open ? `
                <div style="padding:4px 16px 16px;background:var(--surface-2);">
                  ${e.pronunciation ? `<p class="muted" style="margin:0 0 6px;font-size:0.84rem;"><em>Pronunciation:</em> ${esc(e.pronunciation)}</p>` : ''}
                  ${e.definition ? `<p style="margin:0 0 8px;font-size:0.93rem;">${esc(e.definition)}</p>` : ''}
                  ${e.facts ? `<p style="margin:0 0 8px;font-size:0.88rem;"><strong>Catalog Properties:</strong> ${esc(e.facts)}</p>` : ''}
                  ${e.senses.length ? e.senses.map(s => `<p style="margin:4px 0;font-size:0.88rem;"><strong>${esc(s.label)}:</strong> ${esc(s.definition)}</p>`).join('') : ''}
                  ${e.aliases.length ? `<p class="muted" style="margin:4px 0;font-size:0.84rem;"><strong>Aliases:</strong> ${esc(e.aliases.join(', '))}</p>` : ''}
                  ${e.historicalNames.length ? `<p class="muted" style="margin:4px 0;font-size:0.84rem;"><strong>Historical names:</strong> ${esc(e.historicalNames.join(', '))}</p>` : ''}
                  ${e.note ? `<div class="notice-banner warn" style="margin:8px 0;font-size:0.83rem;">${esc(e.note)}</div>` : ''}
                  ${e.related.length ? `
                    <div class="actions" style="margin:8px 0;">
                      <span class="muted" style="font-size:0.8rem;">Related:</span>
                      ${e.related.map(r => `<button type="button" class="btn-sm" data-jump="${esc(r)}">${esc(r)}</button>`).join('')}
                    </div>
                  ` : ''}
                  ${e.citations.length ? `
                    <p class="muted" style="margin:6px 0 0;font-size:0.78rem;">
                      <strong>References:</strong> ${e.citations.map(c => esc(`${c.author} \u2014 ${c.edition}${c.pages?.length ? ` (p. ${c.pages.join(', ')})` : ''}`)).join(' ; ')}
                    </p>
                  ` : ''}
                  ${e.source ? `<p class="muted" style="margin:4px 0 0;font-size:0.78rem;">Source: <a href="${esc(e.source)}" target="_blank" rel="noopener noreferrer">${esc(e.source)}</a></p>` : ''}
                  <div class="actions" style="margin-top:10px;">
                    <button type="button" class="btn-sm primary" data-copy-id="${esc(e.id)}">Copy entry</button>
                    <button type="button" class="btn-sm" data-save-id="${esc(e.id)}">${isSaved ? 'Remove bookmark' : 'Bookmark'}</button>
                  </div>
                </div>
              ` : ''}
            </div>
          `;
        }).join('')}
      </div>

      ${totalPages > 1 ? `
        <div class="actions" style="margin-top:12px;justify-content:space-between;">
          <span class="muted" style="font-size:0.84rem;">Showing ${state.page * PAGE_SIZE + 1}\u2013${Math.min((state.page + 1) * PAGE_SIZE, res.total)} of ${res.total.toLocaleString()}</span>
          <div class="actions">
            <button type="button" class="btn-sm" id="dict-prev"${state.page === 0 ? ' disabled' : ''}>Previous page</button>
            <button type="button" class="btn-sm" id="dict-next"${state.page >= totalPages - 1 ? ' disabled' : ''}>Next page</button>
          </div>
        </div>
      ` : ''}
    `;

    container.querySelector('#dict-q')?.addEventListener('input', e => {
      state.text = e.target.value;
      state.letter = '';
      state.page = 0;
      render();
      const inp = container.querySelector('#dict-q');
      if (inp) { inp.focus(); inp.setSelectionRange(state.text.length, state.text.length); }
    });
    container.querySelector('#dict-cat')?.addEventListener('change', e => { state.category = e.target.value; state.page = 0; render(); });
    container.querySelector('#dict-st')?.addEventListener('change', e => { state.status = e.target.value; state.page = 0; render(); });
    container.querySelector('#dict-curated')?.addEventListener('click', () => { state.curatedOnly = !state.curatedOnly; state.page = 0; render(); });
    container.querySelector('#dict-bm')?.addEventListener('click', () => { state.savedOnly = !state.savedOnly; state.page = 0; render(); });
    container.querySelector('#dict-reset')?.addEventListener('click', () => {
      state.text = '';
      state.category = opticalMode ? 'Optics' : '';
      state.status = '';
      state.letter = '';
      state.savedOnly = false;
      state.curatedOnly = opticalMode;
      state.expandedId = null;
      state.page = 0;
      render();
    });
    container.querySelector('#dict-switch')?.addEventListener('click', () => {
      ctx.navigate(opticalMode ? 'gem-dictionary' : 'optical-properties');
    });
    container.querySelectorAll('[data-letter]').forEach(btn => {
      btn.addEventListener('click', () => { state.letter = btn.dataset.letter; state.page = 0; render(); });
    });
    container.querySelectorAll('[data-toggle]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = btn.dataset.toggle;
        state.expandedId = state.expandedId === id ? null : id;
        render();
      });
    });
    container.querySelectorAll('[data-jump]').forEach(btn => {
      btn.addEventListener('click', () => {
        const term = btn.dataset.jump;
        const hit = findExactTerm(index, term);
        state.category = '';
        state.status = '';
        state.letter = '';
        state.savedOnly = false;
        state.curatedOnly = false;
        state.text = term;
        state.expandedId = hit ? hit.id : null;
        state.page = 0;
        render();
      });
    });
    container.querySelectorAll('[data-copy-id]').forEach(btn => {
      btn.addEventListener('click', () => {
        const entry = index.byId.get(btn.dataset.copyId);
        if (entry) ctx.copyText(formatEntryCopyText(entry), `Copied ${entry.title}`);
      });
    });
    container.querySelectorAll('[data-save-id]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = btn.dataset.saveId;
        if (bookmarks.has(id)) bookmarks.delete(id);
        else bookmarks.add(id);
        saveBookmarks(bookmarks);
        render();
      });
    });
    container.querySelector('#dict-prev')?.addEventListener('click', () => { if (state.page > 0) { state.page--; render(); } });
    container.querySelector('#dict-next')?.addEventListener('click', () => { if (state.page < totalPages - 1) { state.page++; render(); } });
  }

  load();
  return () => { alive = false; };
}

export function mountDictionary(container, ctx) {
  return mountSharedDictionary(container, ctx, { opticalMode: false });
}

export function mountOpticalProperties(container, ctx) {
  return mountSharedDictionary(container, ctx, { opticalMode: true });
}
