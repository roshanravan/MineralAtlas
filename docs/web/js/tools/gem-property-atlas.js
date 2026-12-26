/**
 * MineralAtlas Web — Gem Property Atlas UI (Lazy-Loaded 127-Material Chart A & B Atlas)
 * Exact read-only port of `GemPropertyAtlasScreen.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Features:
 * - Lazy-loads `./data/gem_property_atlas.json` strictly on demand (outside `PRECACHE_URLS`).
 * - Cards view & Pinned-Column Table view with customizable numeric & optical term columns.
 * - Both Charts / Chart A / Chart B filters, open/closed numerical range filters (RI, SG,
 *   Birefringence, Mohs), 5 optical/crystal term filters, Asc/Desc sort, Copy & Reset.
 */

import {
  ATLAS_NUMBERS,
  ATLAS_NUMBER_BY_KEY,
  ATLAS_TERMS,
  ATLAS_TERM_BY_KEY,
  atlasRange,
  prepareGemPropertyAtlas,
  applyAtlasFilter,
  formatAtlasInterval,
  formatAtlasMaterialSummary,
} from '../engines/gem-property-atlas-engine.js';

let cachedAtlas = null;
let inflightPromise = null;

async function loadGemPropertyAtlasLazy() {
  if (cachedAtlas) return cachedAtlas;
  if (!inflightPromise) {
    inflightPromise = fetch('./data/gem_property_atlas.json')
      .then(resp => {
        if (!resp.ok) throw new Error(`HTTP ${resp.status} loading Gem Property Atlas`);
        return resp.json();
      })
      .then(raw => {
        cachedAtlas = prepareGemPropertyAtlas(raw);
        return cachedAtlas;
      })
      .catch(err => {
        inflightPromise = null;
        throw err;
      });
  }
  return inflightPromise;
}

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  let alive = true;
  const defaultState = () => ({
    query: '',
    chart: '',
    viewMode: 'table', // 'table' | 'cards'
    showFilters: false,
    showColumns: false,
    sort: '',
    descending: false,
    columns: ['RI', 'SG', 'Birefringence', 'Hardness', 'Character'],
    endpoints: { RI: ['', ''], SG: ['', ''], Birefringence: ['', ''], Hardness: ['', ''] },
    terms: { Color: '', Transparency: '', Character: '', Sign: '', Crystal: '' },
    expandedId: null,
  });
  let state = defaultState();

  function renderLoading() {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Lazy-Loaded Reference · Charts A &amp; B (127 Materials)</p>
          <h1>Gem Property Atlas</h1>
          <p class="muted">Loading Gem Property Atlas on demand…</p>
        </div>
      </div>
      <section class="card"><p class="muted">Fetching <code>./data/gem_property_atlas.json</code> (loaded lazily outside initial PWA precache)…</p></section>
    `;
  }

  function renderError(err) {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Gem Property Atlas</p>
          <h1>Gem Property Atlas Unavailable Offline</h1>
        </div>
      </div>
      <section class="card">
        <div class="notice-banner err">${esc(err?.message || 'Could not load gem_property_atlas.json.')}</div>
        <p class="muted">Visit this tool once while online so your browser can cache the lazy-loaded atlas payload.</p>
        <button type="button" class="btn-sm primary" id="gpa-retry">Retry Load</button>
      </section>
    `;
    container.querySelector('#gpa-retry')?.addEventListener('click', boot);
  }

  function renderDetailCard(m, source) {
    return `
      <div class="source-box" style="margin:.45rem 0 .2rem">
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:.5rem;flex-wrap:wrap;margin-bottom:.45rem">
          <div>
            <strong>${esc(m.name)}</strong> <span class="pill">Chart ${esc(m.chart)} · Row ${m.rowNum}</span>
            ${m.aliases.length ? `<div class="muted" style="font-size:.8rem">Aliases: ${esc(m.aliases.join(', '))}</div>` : ''}
          </div>
          <div class="actions">
            <a class="btn-sm" href="#refractometer">Refractometer</a>
            <a class="btn-sm" href="#specific-gravity">SG Calc</a>
            <a class="btn-sm" href="#birefringence">DR Calc</a>
            <button type="button" class="btn-sm primary" data-gpacopy="${esc(m.id)}">Copy</button>
          </div>
        </div>
        <div class="result-grid" style="margin-bottom:.55rem">
          ${ATLAS_NUMBERS.map(n => `
            <div class="metric">
              <span class="metric-label">${esc(n.label)}</span>
              <strong class="metric-value">${esc(formatAtlasInterval(m.numbers[n.key], n.digits))}</strong>
            </div>
          `).join('')}
        </div>
        <div style="display:grid;gap:.22rem;font-size:.84rem">
          ${ATLAS_TERMS.filter(t => (m.terms[t.key] || []).length).map(t => `
            <div><strong>${esc(t.label)}:</strong> ${esc(m.terms[t.key].join(', '))}</div>
          `).join('')}
          ${Object.entries(m.details || {}).map(([k, v]) => `<div><strong>${esc(k)}:</strong> ${esc(v)}</div>`).join('')}
          ${(m.notes || []).map(note => `<div class="muted">• ${esc(note)}</div>`).join('')}
          <div class="muted" style="font-size:.76rem;margin-top:.2rem">Source: ${esc(source)}</div>
        </div>
      </div>
    `;
  }

  function render(atlas) {
    if (!alive) return;
    const activeRangeKeys = ATLAS_NUMBERS.map(n => n.key).filter(k => state.endpoints[k][0].trim() || state.endpoints[k][1].trim());
    const ranges = {};
    let hasRangeError = false;
    for (const k of activeRangeKeys) {
      const r = atlasRange(k, state.endpoints[k][0], state.endpoints[k][1]);
      if (!r) hasRangeError = true;
      ranges[k] = r;
    }
    const activeTermCount = Object.values(state.terms).filter(Boolean).length;
    const totalActiveFilters = activeRangeKeys.length + activeTermCount;
    const noDrCount = atlas.materials.filter(m => !m.numbers?.Birefringence).length;
    const drFilterActive = Boolean(state.endpoints.Birefringence?.[0]?.trim() || state.endpoints.Birefringence?.[1]?.trim());

    const results = hasRangeError ? [] : applyAtlasFilter(atlas.materials, {
      query: state.query,
      chart: state.chart,
      ranges,
      terms: state.terms,
      sort: state.sort,
      descending: state.descending,
    });

    const selected = state.expandedId ? atlas.materialsById[state.expandedId] : null;

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Gemological Property Charts A &amp; B · ${atlas.materials.length} Documented Materials</p>
          <h1>Gem Property Atlas</h1>
          <p class="muted">Searchable gemstone property atlas with pinned-column comparison table, RI/SG/DR/Mohs range overlap filters, optical term filters, and direct tool handoffs.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm" id="gpa-copy-list" ${results.length ? '' : 'disabled'}>Copy Filtered (${results.length})</button>
          <button type="button" class="btn-sm" id="gpa-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="grid-2" style="margin-bottom:.65rem">
          <div class="field">
            <label for="gpa-q">Search materials and aliases</label>
            <input type="search" id="gpa-q" value="${esc(state.query)}" placeholder="e.g., Hematite, Corundum, Spinel, Alexandrite…">
          </div>
          <div class="grid-2">
            <div class="field">
              <label for="gpa-sort">Sort by</label>
              <select id="gpa-sort">
                <option value="" ${state.sort === '' ? 'selected' : ''}>Material Name</option>
                ${ATLAS_NUMBERS.map(n => `<option value="${n.key}" ${state.sort === n.key ? 'selected' : ''}>${esc(n.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="gpa-dir">Order</label>
              <select id="gpa-dir">
                <option value="asc" ${!state.descending ? 'selected' : ''}>Ascending</option>
                <option value="desc" ${state.descending ? 'selected' : ''}>Descending</option>
              </select>
            </div>
          </div>
        </div>

        <div class="actions" style="margin-bottom:.5rem">
          ${[['', 'Both Charts'], ['A', 'Chart A'], ['B', 'Chart B']].map(([v, lbl]) => `
            <button type="button" class="btn-sm ${state.chart === v ? 'primary' : ''}" data-gpachart="${v}">${lbl}</button>
          `).join('')}
          <span class="muted">|</span>
          <button type="button" class="btn-sm ${state.viewMode === 'table' ? 'primary' : ''}" data-gpaview="table">Pinned Table</button>
          <button type="button" class="btn-sm ${state.viewMode === 'cards' ? 'primary' : ''}" data-gpaview="cards">Cards</button>
          <button type="button" class="btn-sm ${state.showFilters || totalActiveFilters ? 'primary' : ''}" id="gpa-toggle-filters">Filters${totalActiveFilters ? ` (${totalActiveFilters})` : ''}</button>
          ${state.viewMode === 'table' ? `<button type="button" class="btn-sm ${state.showColumns ? 'primary' : ''}" id="gpa-toggle-cols">Columns (${state.columns.length})</button>` : ''}
        </div>

        ${state.viewMode === 'table' && state.showColumns ? `
          <div class="source-box" style="margin-bottom:.55rem">
            <p class="sidebar-label" style="margin-top:0">Visible Table Columns (Material stays pinned left)</p>
            <div class="actions">
              ${[...ATLAS_NUMBERS, ...ATLAS_TERMS].map(col => `
                <button type="button" class="btn-sm ${state.columns.includes(col.key) ? 'primary' : ''}" data-gpacol="${col.key}">${esc(col.label)}</button>
              `).join('')}
            </div>
          </div>
        ` : ''}

        ${state.showFilters ? `
          <div class="source-box" style="margin-bottom:.55rem">
            <p class="muted" style="font-size:.82rem;margin-top:0">Numerical ranges overlap stated chart intervals; leave an endpoint blank for an open bound.${drFilterActive ? ` <strong>Note:</strong> ${noDrCount} isotropic/opaque materials have no DR.` : ` (${noDrCount} isotropic/opaque materials have no DR.)`}</p>
            <div class="grid-2">
              ${ATLAS_NUMBERS.map(n => `
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:.45rem">
                  <div class="field">
                    <label for="gpa-min-${n.key}">${esc(n.label)} Min</label>
                    <input type="number" step="any" id="gpa-min-${n.key}" value="${esc(state.endpoints[n.key][0])}" placeholder="${n.min}">
                  </div>
                  <div class="field">
                    <label for="gpa-max-${n.key}">${esc(n.label)} Max</label>
                    <input type="number" step="any" id="gpa-max-${n.key}" value="${esc(state.endpoints[n.key][1])}" placeholder="${n.max}">
                  </div>
                </div>
              `).join('')}
            </div>
            ${hasRangeError ? '<div class="notice-banner err" style="margin-top:.55rem">Enter valid endpoints with the lower value first.</div>' : ''}
            <div class="grid-3" style="margin-top:.65rem">
              ${ATLAS_TERMS.map(t => `
                <div class="field">
                  <label for="gpa-term-${t.key}">${esc(t.label)}</label>
                  <select id="gpa-term-${t.key}">
                    <option value="">Any ${esc(t.label)}</option>
                    ${(atlas.termOptions[t.key] || []).map(opt => `<option value="${esc(opt)}" ${state.terms[t.key] === opt ? 'selected' : ''}>${esc(opt)}</option>`).join('')}
                  </select>
                </div>
              `).join('')}
            </div>
          </div>
        ` : ''}

        <div class="muted" style="font-size:.84rem"><strong>${results.length}</strong> of ${atlas.materials.length} materials · Source: ${esc(atlas.source)}</div>
      </section>

      ${selected ? `<section class="card" style="margin-bottom:1rem">${renderDetailCard(selected, atlas.source)}</section>` : ''}

      <section class="card">
        ${!results.length ? '<p class="muted">No chart materials match these criteria.</p>' : state.viewMode === 'table' ? `
          <p class="muted" style="font-size:.8rem;margin-top:0">Click any material row to inspect full details, aliases &amp; notes. Scroll horizontally for more columns (Material stays pinned).</p>
          <div class="table-wrap" style="max-height:560px;overflow:auto">
            <table>
              <thead>
                <tr>
                  <th style="position:sticky;left:0;z-index:3;background:var(--panel);border-right:1px solid var(--line)">Material</th>
                  ${state.columns.map(k => `<th>${esc((ATLAS_NUMBER_BY_KEY[k] || ATLAS_TERM_BY_KEY[k])?.label || k)}</th>`).join('')}
                </tr>
              </thead>
              <tbody>
                ${results.map(m => `
                  <tr data-gpamat="${esc(m.id)}" style="cursor:pointer;${state.expandedId === m.id ? 'background:var(--accent-soft)' : ''}">
                    <td style="position:sticky;left:0;z-index:2;background:${state.expandedId === m.id ? 'var(--panel)' : 'var(--surface)'};border-right:1px solid var(--line);font-weight:700">${esc(m.name)} <span class="muted" style="font-weight:500;font-size:.74rem">(${esc(m.id)})</span></td>
                    ${state.columns.map(k => {
                      const numSpec = ATLAS_NUMBER_BY_KEY[k];
                      if (numSpec) return `<td class="mono">${esc(formatAtlasInterval(m.numbers[k], numSpec.digits))}</td>`;
                      return `<td>${esc((m.terms[k] || []).join(', ') || '—')}</td>`;
                    }).join('')}
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        ` : `
          <div class="grid-2">
            ${results.map(m => `
              <article class="card" style="padding:.85rem">
                <button type="button" data-gpamat="${esc(m.id)}" style="width:100%;text-align:left;background:none;border:0;padding:0;color:inherit;cursor:pointer;font:inherit">
                  <div style="display:flex;justify-content:space-between;align-items:baseline;gap:.4rem">
                    <strong>${esc(m.name)}</strong>
                    <span class="pill">${esc(m.id)}</span>
                  </div>
                  <div class="muted" style="font-size:.82rem;margin-top:.2rem">
                    ${[
                      m.numbers.RI ? `RI ${formatAtlasInterval(m.numbers.RI, 3)}` : null,
                      m.numbers.SG ? `SG ${formatAtlasInterval(m.numbers.SG, 2)}` : null,
                      m.numbers.Hardness ? `Mohs ${formatAtlasInterval(m.numbers.Hardness, 1)}` : null,
                      m.terms.Character?.[0] || null,
                    ].filter(Boolean).join(' · ')}
                  </div>
                </button>
                ${state.expandedId === m.id ? renderDetailCard(m, atlas.source) : ''}
              </article>
            `).join('')}
          </div>
        `}
      </section>
    `;

    const qEl = container.querySelector('#gpa-q');
    qEl?.addEventListener('input', e => {
      state.query = e.target.value;
      const pos = e.target.selectionStart;
      render(atlas);
      const next = container.querySelector('#gpa-q');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#gpa-sort')?.addEventListener('change', e => { state.sort = e.target.value; render(atlas); });
    container.querySelector('#gpa-dir')?.addEventListener('change', e => { state.descending = e.target.value === 'desc'; render(atlas); });
    container.querySelectorAll('[data-gpachart]').forEach(b => b.addEventListener('click', () => {
      state.chart = b.getAttribute('data-gpachart');
      state.expandedId = null;
      render(atlas);
    }));
    container.querySelectorAll('[data-gpaview]').forEach(b => b.addEventListener('click', () => {
      state.viewMode = b.getAttribute('data-gpaview');
      render(atlas);
    }));
    container.querySelector('#gpa-toggle-filters')?.addEventListener('click', () => { state.showFilters = !state.showFilters; render(atlas); });
    container.querySelector('#gpa-toggle-cols')?.addEventListener('click', () => { state.showColumns = !state.showColumns; render(atlas); });
    container.querySelectorAll('[data-gpacol]').forEach(b => b.addEventListener('click', () => {
      const k = b.getAttribute('data-gpacol');
      if (state.columns.includes(k)) {
        if (state.columns.length > 1) state.columns = state.columns.filter(c => c !== k);
      } else {
        state.columns = [...state.columns, k];
      }
      render(atlas);
    }));
    for (const n of ATLAS_NUMBERS) {
      container.querySelector(`#gpa-min-${n.key}`)?.addEventListener('change', e => { state.endpoints[n.key][0] = e.target.value; render(atlas); });
      container.querySelector(`#gpa-max-${n.key}`)?.addEventListener('change', e => { state.endpoints[n.key][1] = e.target.value; render(atlas); });
    }
    for (const t of ATLAS_TERMS) {
      container.querySelector(`#gpa-term-${t.key}`)?.addEventListener('change', e => { state.terms[t.key] = e.target.value; render(atlas); });
    }
    container.querySelectorAll('[data-gpamat]').forEach(el => el.addEventListener('click', () => {
      const id = el.getAttribute('data-gpamat');
      state.expandedId = state.expandedId === id ? null : id;
      render(atlas);
    }));
    container.querySelectorAll('[data-gpacopy]').forEach(b => b.addEventListener('click', e => {
      e.stopPropagation();
      const m = atlas.materialsById[b.getAttribute('data-gpacopy')];
      if (m) ctx.copyText(formatAtlasMaterialSummary(m, atlas.source), `${m.name} copied`);
    }));
    container.querySelector('#gpa-copy-list')?.addEventListener('click', () => {
      const lines = [
        `Gem Property Atlas (${results.length} / ${atlas.materials.length} materials · ${atlas.source})`,
        ...results.slice(0, 50).map(m => `${m.name} (${m.id}): RI ${formatAtlasInterval(m.numbers.RI, 3)} | SG ${formatAtlasInterval(m.numbers.SG, 2)} | Mohs ${formatAtlasInterval(m.numbers.Hardness, 1)}`),
      ];
      ctx.copyText(lines.join('\n'), `Copied ${Math.min(results.length, 50)} atlas rows`);
    });
    container.querySelector('#gpa-reset')?.addEventListener('click', () => {
      state = defaultState();
      render(atlas);
    });
  }

  function boot() {
    if (cachedAtlas) {
      render(cachedAtlas);
      return;
    }
    renderLoading();
    loadGemPropertyAtlasLazy()
      .then(a => { if (alive) render(a); })
      .catch(err => { if (alive) renderError(err); });
  }

  boot();
  return () => { alive = false; };
}
