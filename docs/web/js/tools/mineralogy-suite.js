/**
 * MineralAtlas Web — Text-Only Mineralogy Suite UI (Scoped / Lite)
 *
 * Exports:
 * - mountMineralogy(container, ctx)         -> #ref-mineralogy        (ref.mineralogy)
 * - mountIdentifyMineralogy(container, ctx) -> #identify-mineralogy   (identify.mineralogy)
 * - mountCompareMinerals(container, ctx)    -> #calc-compare-minerals (calc.compare_minerals)
 *
 * All 3 tools share one lazy-loaded text-only JSON index (docs/web/data/mineralogy_index.json,
 * 4,144 mineral species, ZERO photos — the 133.9 MiB specimen photo archive stays Android-only).
 */

import {
  MINERALOGY_IDENTIFY_SECTIONS,
  MINERAL_COMPARE_PRESETS,
  MINERAL_ID_PRESETS,
  DIAGNOSTIC_BY_KEY,
  loadMineralogyData,
  filterMinerals,
  identifyMinerals,
  formatMineralProfileCopy,
  formatMineralCompareCopy,
  formatIdentifyCopySummary,
} from '../engines/mineralogy-engine.js';
import {
  loadFavoriteMineralIds,
  toggleFavoriteMineral,
  consumePendingCompareIds,
} from '../engines/mineral-collection-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderLoading(container, title, subtitle) {
  container.innerHTML = `
    <div class="tool-header">
      <div>
        <span class="eyebrow">Mineralogy &middot; Scoped Web Lite (Text-Only Lazy Index)</span>
        <h2>${esc(title)}</h2>
        <p>${esc(subtitle)}</p>
      </div>
    </div>
    <div class="card"><p class="muted" style="margin:0;">Loading lazy text-only mineralogy index (<code>mineralogy_index.json</code>, 4,144 species, zero photos)\u2026</p></div>
  `;
}

function renderError(container, err, onRetry) {
  container.innerHTML = `
    <div class="notice-banner err"><div><strong>Could not load mineralogy index.</strong> ${esc(err?.message || err)}</div></div>
    <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="min-retry">Retry</button></div>
  `;
  container.querySelector('#min-retry')?.addEventListener('click', onRetry);
}

// ── 1. Mineralogy Encyclopedia (Text-Only Lite) ──────────────────────────────

export function mountMineralogy(container, ctx) {
  let alive = true;
  let data = null;
  const state = {
    query: '',
    system: '',
    letter: '',
    minHardness: '',
    maxHardness: '',
    onlyWithRI: false,
    expandedId: null,
    page: 0,
  };
  const PAGE_SIZE = 60;
  const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');

  const load = () => {
    renderLoading(
      container,
      'Mineralogy Encyclopedia (Text-Only Lite)',
      'Search all 4,144 mineral species by name, formula, crystal system, Strunz classification, Mohs hardness & RI. The 133.9 MiB specimen photo archive remains Android-only.'
    );
    loadMineralogyData()
      .then(d => { if (!alive) return; data = d; render(); })
      .catch(err => { if (!alive) return; renderError(container, err, load); });
  };

  function render(focusInfo = null) {
    if (!data) return;
    const res = filterMinerals(data, {
      query: state.query,
      system: state.system,
      letter: state.letter,
      minHardness: state.minHardness,
      maxHardness: state.maxHardness,
      onlyWithRI: state.onlyWithRI,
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
          <span class="eyebrow">Reference &amp; Atlases &middot; Scoped Web Lite (${data.counts.total.toLocaleString()} Species, Text-Only)</span>
          <h2>Mineralogy Encyclopedia</h2>
          <p>Full text/property index of all ${data.counts.total.toLocaleString()} mineral species (chemical formulas, crystal systems, Mohs hardness, SG, RI, cleavage, luster, Strunz codes &amp; occurrences). Specimen photographs (133.9 MiB) remain in Android Full Edition.</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div class="grid-3">
          <div class="field">
            <label for="min-q">Search mineral, formula, group, or alias</label>
            <input id="min-q" type="text" value="${esc(state.query)}" placeholder="e.g. Corundum, Beryl, SiO2, Spinel, Garnet\u2026" />
          </div>
          <div class="field">
            <label for="min-sys">Crystal System</label>
            <select id="min-sys">
              <option value=""${state.system === '' ? ' selected' : ''}>All crystal systems</option>
              ${[...data.systems].sort().map(s => `<option value="${esc(s)}"${state.system === s ? ' selected' : ''}>${esc(s)}</option>`).join('')}
            </select>
          </div>
          <div class="grid-2">
            <div class="field">
              <label for="min-hmin">Mohs Min <span class="muted" style="font-weight:400;">(${data.counts.withHardness.toLocaleString()} with Mohs)</span></label>
              <input id="min-hmin" type="text" inputmode="decimal" value="${esc(state.minHardness)}" placeholder="1" />
            </div>
            <div class="field">
              <label for="min-hmax">Mohs Max</label>
              <input id="min-hmax" type="text" inputmode="decimal" value="${esc(state.maxHardness)}" placeholder="10" />
            </div>
          </div>
        </div>

        <div class="actions" style="margin-top:10px;">
          <button type="button" class="btn-sm${state.onlyWithRI ? ' primary' : ''}" id="min-ri-only">With RI recorded (${data.counts.withRI.toLocaleString()})</button>
          <button type="button" class="btn-sm" id="min-reset">Reset filters</button>
          <button type="button" class="btn-sm" id="min-goto-id">Identify a Mineral &rarr;</button>
          <button type="button" class="btn-sm" id="min-goto-cmp">Compare Minerals &rarr;</button>
          <button type="button" class="btn-sm" id="min-goto-shelf">Bookmarks Shelf (${loadFavoriteMineralIds().length}) &rarr;</button>
        </div>

        <div class="actions" style="margin-top:10px;gap:4px;">
          <button type="button" class="btn-sm${state.letter === '' ? ' primary' : ''}" data-letter="">A\u2013Z</button>
          ${LETTERS.map(l => `<button type="button" class="btn-sm${state.letter === l ? ' primary' : ''}" data-letter="${l}" style="min-width:30px;padding:4px 7px;">${l}</button>`).join('')}
        </div>
      </div>

      <div class="actions" style="margin-bottom:10px;justify-content:space-between;">
        <span class="pill">${res.total.toLocaleString()} mineral ${res.total === 1 ? 'species' : 'species'}</span>
        ${totalPages > 1 ? `<span class="muted" style="font-size:0.83rem;">Page ${state.page + 1} / ${totalPages}</span>` : ''}
      </div>

      <div class="card" style="padding:0;overflow:hidden;">
        ${res.rows.length === 0 ? `
          <div style="padding:18px;"><p class="muted" style="margin:0;">No minerals match the active filters.</p></div>
        ` : res.rows.map(m => {
          const open = state.expandedId === m.id;
          const summaryBits = [
            m.formula || null,
            m.crystalSystem || null,
            m.hardnessDisplay ? `H ${m.hardnessDisplay}` : null,
            m.sgDisplay ? `SG ${m.sgDisplay}` : null,
            m.riDisplay ? `RI ${m.riDisplay}` : null,
          ].filter(Boolean);
          return `
            <div style="border-bottom:1px solid var(--border);">
              <button type="button" data-toggle="${m.id}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;">
                <div style="min-width:0;">
                  <div style="font-weight:700;font-size:0.96rem;">
                    ${esc(m.name)}
                    ${m.group ? `<span class="pill" style="margin-left:6px;">${esc(m.group)}</span>` : ''}
                  </div>
                  <div class="muted" style="font-size:0.81rem;margin-top:2px;">${esc(summaryBits.join(' \u00b7 ') || 'Mineral species')}</div>
                </div>
                <span style="color:var(--accent);font-weight:700;font-size:1.1rem;flex:0 0 auto;">${open ? '\u2212' : '+'}</span>
              </button>
              ${open ? `
                <div style="padding:8px 16px 16px;background:var(--surface-2);">
                  <div class="result-grid" style="margin-bottom:10px;">
                    <div class="metric"><span class="metric-label">Formula</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.formula || '\u2014')}</span></div>
                    <div class="metric"><span class="metric-label">Crystal System</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.crystalSystem || '\u2014')}</span></div>
                    <div class="metric"><span class="metric-label">Mohs Hardness</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.hardnessDisplay || '\u2014')}</span></div>
                    <div class="metric"><span class="metric-label">Density / SG</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.sgDisplay || '\u2014')}</span></div>
                  </div>
                  <div class="grid-2" style="font-size:0.86rem;gap:8px;">
                    <div><strong>Optical:</strong> ${esc([m.riDisplay ? `RI ${m.riDisplay}` : null, m.opticalType, m.opticalSign].filter(Boolean).join(' \u00b7 ') || '\u2014')}</div>
                    <div><strong>Luster / Opacity:</strong> ${esc([m.luster, m.opacity].filter(Boolean).join(' \u00b7 ') || '\u2014')}</div>
                    <div><strong>Color / Streak:</strong> ${esc([m.color, m.streak ? `Streak: ${m.streak}` : null].filter(Boolean).join(' \u00b7 ') || '\u2014')}</div>
                    <div><strong>Cleavage / Tenacity:</strong> ${esc([m.cleavage, m.tenacity].filter(Boolean).join(' \u00b7 ') || '\u2014')}</div>
                    <div><strong>Habit / Twinning:</strong> ${esc([m.habit, m.twinning].filter(Boolean).join(' \u00b7 ') || '\u2014')}</div>
                    <div><strong>Classification:</strong> ${esc([m.strunz, m.classification].filter(Boolean).join(' \u2014 ') || '\u2014')}</div>
                  </div>
                  ${m.aliases.length ? `<p class="muted" style="font-size:0.82rem;margin:8px 0 0;"><strong>Aliases:</strong> ${esc(m.aliases.join(', '))}</p>` : ''}
                  ${m.occurrence ? `<p class="muted" style="font-size:0.82rem;margin:6px 0 0;"><strong>Occurrence:</strong> ${esc(m.occurrence)}</p>` : ''}
                  <div class="actions" style="margin-top:10px;">
                    <button type="button" class="btn-sm primary" data-copy-min="${m.id}">Copy profile</button>
                    <button type="button" class="btn-sm${loadFavoriteMineralIds().includes(m.id) ? ' primary' : ''}" data-fav-min="${m.id}">${loadFavoriteMineralIds().includes(m.id) ? '\u2605 Saved in Shelf' : '\u2606 Bookmark Mineral'}</button>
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
            <button type="button" class="btn-sm" id="min-prev"${state.page === 0 ? ' disabled' : ''}>Previous</button>
            <button type="button" class="btn-sm" id="min-next"${state.page >= totalPages - 1 ? ' disabled' : ''}>Next</button>
          </div>
        </div>
      ` : ''}
    `;

    const bind = (sel, key) => {
      container.querySelector(sel)?.addEventListener('input', e => {
        state[key] = e.target.value;
        state.page = 0;
        if (key === 'query') state.letter = '';
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    };
    bind('#min-q', 'query');
    bind('#min-hmin', 'minHardness');
    bind('#min-hmax', 'maxHardness');

    container.querySelector('#min-sys')?.addEventListener('change', e => { state.system = e.target.value; state.page = 0; render(); });
    container.querySelector('#min-ri-only')?.addEventListener('click', () => { state.onlyWithRI = !state.onlyWithRI; state.page = 0; render(); });
    container.querySelector('#min-reset')?.addEventListener('click', () => {
      state.query = ''; state.system = ''; state.letter = ''; state.minHardness = ''; state.maxHardness = ''; state.onlyWithRI = false; state.expandedId = null; state.page = 0;
      render();
    });
    container.querySelector('#min-goto-id')?.addEventListener('click', () => ctx.navigate('identify-mineralogy'));
    container.querySelector('#min-goto-cmp')?.addEventListener('click', () => ctx.navigate('calc-compare-minerals'));
    container.querySelector('#min-goto-shelf')?.addEventListener('click', () => ctx.navigate('discover-collection'));
    container.querySelectorAll('[data-fav-min]').forEach(btn => {
      btn.addEventListener('click', () => {
        const resFav = toggleFavoriteMineral(Number(btn.dataset.favMin));
        ctx.showToast(resFav.saved ? 'Saved to Mineral Bookmarks Shelf' : 'Removed from Mineral Bookmarks Shelf');
        render();
      });
    });
    container.querySelectorAll('[data-letter]').forEach(btn => {
      btn.addEventListener('click', () => { state.letter = btn.dataset.letter; state.page = 0; render(); });
    });
    container.querySelectorAll('[data-toggle]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.toggle);
        state.expandedId = state.expandedId === id ? null : id;
        render();
      });
    });
    container.querySelectorAll('[data-copy-min]').forEach(btn => {
      btn.addEventListener('click', () => {
        const m = data.byId.get(Number(btn.dataset.copyMin));
        if (m) ctx.copyText(formatMineralProfileCopy(m), `Copied ${m.name}`);
      });
    });
    container.querySelector('#min-prev')?.addEventListener('click', () => { if (state.page > 0) { state.page--; render(); } });
    container.querySelector('#min-next')?.addEventListener('click', () => { if (state.page < totalPages - 1) { state.page++; render(); } });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) {
        el.focus();
        if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos);
      }
    }
  }

  load();
  return () => { alive = false; };
}

// ── 2. Mineral Identification (Mineralogy Mode, Text-Only Lite) ──────────────

export function mountIdentifyMineralogy(container, ctx) {
  let alive = true;
  let data = null;
  let rawObs = {};
  let strict = true;
  let expandedId = null;
  const openSections = new Set(['1. Physical & Crystallographic Properties', '2. Visual Observations']);

  const load = () => {
    renderLoading(
      container,
      'Mineral Identification (Mineralogy Mode — Lite)',
      'Physical- and crystallographic-first diagnostic engine across 4,141 mineral species using Mohs hardness, streak, luster, cleavage, habit, crystal system, SG & RI (zero photos).'
    );
    loadMineralogyData()
      .then(d => { if (!alive) return; data = d; render(); })
      .catch(err => { if (!alive) return; renderError(container, err, load); });
  };

  function renderField(propKey) {
    const meta = DIAGNOSTIC_BY_KEY[propKey];
    if (!meta) return '';
    if (meta.kind === 'reading') {
      const cur = rawObs[propKey] || { low: '', high: '', tol: String(meta.defaultTolerance) };
      return `
        <div class="card" style="padding:12px;background:var(--surface-2);">
          <div style="font-weight:600;font-size:0.88rem;margin-bottom:8px;">${esc(meta.label)} <span class="muted" style="font-weight:400;">(weight ${meta.weight})</span></div>
          <div class="grid-3">
            <div class="field"><label for="mid-low-${propKey}">Reading / Min</label><input id="mid-low-${propKey}" data-read="${propKey}" data-part="low" type="text" inputmode="decimal" value="${esc(cur.low || '')}" placeholder="${meta.limits[0]}\u2013${meta.limits[1]}" /></div>
            <div class="field"><label for="mid-high-${propKey}">Max (optional)</label><input id="mid-high-${propKey}" data-read="${propKey}" data-part="high" type="text" inputmode="decimal" value="${esc(cur.high || '')}" placeholder="Optional" /></div>
            <div class="field"><label for="mid-tol-${propKey}">Tolerance (&plusmn;)</label><input id="mid-tol-${propKey}" data-read="${propKey}" data-part="tol" type="text" inputmode="decimal" value="${esc(cur.tol ?? String(meta.defaultTolerance))}" /></div>
          </div>
        </div>
      `;
    }
    const terms = data.vocab[propKey] || [];
    const selected = new Set(rawObs[propKey]?.values || []);
    return `
      <div class="card" style="padding:12px;background:var(--surface-2);">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;">
          <div style="font-weight:600;font-size:0.88rem;">${esc(meta.label)} <span class="muted" style="font-weight:400;">(weight ${meta.weight})</span></div>
          ${selected.size ? `<span class="badge ok">${selected.size} selected</span>` : ''}
        </div>
        <div class="actions" style="gap:6px;">
          ${terms.map(t => `<button type="button" class="btn-sm${selected.has(t) ? ' primary' : ''}" data-tprop="${propKey}" data-tval="${esc(t)}">${esc(t)}</button>`).join('')}
        </div>
      </div>
    `;
  }

  function render(focusInfo = null) {
    if (!data) return;
    const { observations, errors, results, checks } = identifyMinerals(data, rawObs, { strict });
    const obsCount = Object.keys(observations).length;
    const strongCount = results.filter(r => r.band === 'Strong agreement').length;

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; Scoped Web Lite (${data.counts.identifiable.toLocaleString()} Species, Text-Only)</span>
          <h2>Mineral Identification (Mineralogy Mode)</h2>
          <p>Physical- and crystallographic-first identification engine prioritizing Mohs hardness, streak, luster, cleavage, tenacity, habit, crystal system, SG &amp; RI across ${data.counts.identifiable.toLocaleString()} minerals (zero photos).</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Diagnostic Mineral Presets:</span>
        <div class="actions" style="margin-bottom:10px;">
          ${MINERAL_ID_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
        </div>
        <div class="actions" style="justify-content:space-between;">
          <div class="actions">
            <button type="button" class="btn-sm${strict ? ' primary' : ''}" id="mid-strict">${strict ? 'Strict mode (0 conflicts)' : 'Flexible mode'}</button>
            <button type="button" class="btn-sm primary" id="mid-copy"${obsCount === 0 ? ' disabled' : ''}>Copy diagnosis</button>
            <button type="button" class="btn-sm" id="mid-reset">Reset</button>
          </div>
          <div class="actions">
            <button type="button" class="btn-sm" id="mid-goto-gem">Gemology Mode &rarr;</button>
            <button type="button" class="btn-sm" id="mid-goto-enc">Mineralogy Index &rarr;</button>
          </div>
        </div>
      </div>

      ${errors.length ? `<div class="notice-banner err" style="margin-bottom:14px;"><div>${errors.map(esc).join(' ')}</div></div>` : ''}

      <div style="display:flex;flex-direction:column;gap:12px;margin-bottom:14px;">
        ${MINERALOGY_IDENTIFY_SECTIONS.map(sec => {
          const open = openSections.has(sec.title);
          const active = sec.keys.filter(k => Boolean(observations[k])).length;
          return `
            <section class="card" style="padding:0;overflow:hidden;">
              <button type="button" data-sec="${esc(sec.title)}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;cursor:pointer;">
                <span style="font-weight:700;font-size:0.95rem;">${esc(sec.title)} ${active ? `<span class="badge ok" style="margin-left:6px;">${active} active</span>` : ''}</span>
                <span style="color:var(--accent);font-weight:700;">${open ? '\u2212' : '+'}</span>
              </button>
              ${open ? `<div style="padding:0 16px 16px;display:flex;flex-direction:column;gap:10px;">${sec.keys.map(renderField).join('')}</div>` : ''}
            </section>
          `;
        }).join('')}
      </div>

      <div class="result-grid" style="margin-bottom:14px;">
        <div class="metric"><span class="metric-label">Active Observations</span><span class="metric-value">${obsCount}</span></div>
        <div class="metric"><span class="metric-label">Strong / Good</span><span class="metric-value">${strongCount}</span></div>
        <div class="metric"><span class="metric-label">Total Candidates</span><span class="metric-value">${results.length}</span></div>
      </div>

      ${checks.length ? `
        <div class="notice-banner ok" style="margin-bottom:14px;">
          <div><strong>Suggested Next Discriminating Tests:</strong>
            <ul style="margin:6px 0 0;padding-left:18px;">
              ${checks.map(c => `<li><strong>${esc(c.label)}:</strong> ${esc(c.first)} <em>vs.</em> ${esc(c.second)}</li>`).join('')}
            </ul>
          </div>
        </div>
      ` : ''}

      ${obsCount === 0 ? `
        <div class="card"><p class="muted" style="margin:0;">Enter physical/crystallographic observations or select a preset above to identify matching minerals.</p></div>
      ` : results.length === 0 ? `
        <div class="card"><p class="muted" style="margin:0;">No minerals match under current strictness/tolerances.</p></div>
      ` : `
        <div class="card" style="padding:0;overflow:hidden;">
          ${results.slice(0, 60).map(r => {
            const open = expandedId === r.record.id;
            return `
              <div style="border-bottom:1px solid var(--border);">
                <button type="button" data-cand="${r.record.id}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;">
                  <div>
                    <div style="font-weight:700;">${esc(r.record.name)} <span class="badge ${r.band === 'Strong agreement' ? 'ok' : ''}" style="margin-left:6px;">${esc(r.agreement)}</span></div>
                    <div class="muted" style="font-size:0.8rem;margin-top:2px;">Score ${r.score} &middot; ${r.matches} exact, ${r.partial} partial, ${r.conflicts} conflicts ${r.record.formula ? `&middot; ${esc(r.record.formula)}` : ''}</div>
                  </div>
                  <span style="color:var(--accent);font-weight:700;">${open ? '\u2212' : '+'}</span>
                </button>
                ${open ? `
                  <div style="padding:8px 16px 14px;background:var(--surface-2);">
                    <div class="table-wrap">
                      <table>
                        <thead><tr><th>Property</th><th>Observed</th><th>Status</th><th>Recorded</th></tr></thead>
                        <tbody>
                          ${r.evidence.map(ev => `
                            <tr>
                              <td><strong>${esc(ev.label)}</strong></td>
                              <td><code>${esc(ev.observation.display)}</code></td>
                              <td><span class="badge ${ev.status === 'Exact' ? 'ok' : (ev.status === 'Conflict' ? 'warn' : '')}">${esc(ev.status)}</span></td>
                              <td>${esc(ev.recorded?.display || 'Unavailable')}</td>
                            </tr>
                          `).join('')}
                        </tbody>
                      </table>
                    </div>
                  </div>
                ` : ''}
              </div>
            `;
          }).join('')}
        </div>
      `}
    `;

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        rawObs = JSON.parse(JSON.stringify(MINERAL_ID_PRESETS[Number(btn.dataset.preset)].obs));
        expandedId = null;
        render();
      });
    });
    container.querySelector('#mid-strict')?.addEventListener('click', () => { strict = !strict; render(); });
    container.querySelector('#mid-reset')?.addEventListener('click', () => { rawObs = {}; expandedId = null; render(); });
    container.querySelector('#mid-copy')?.addEventListener('click', () => {
      ctx.copyText(formatIdentifyCopySummary('mineralogy', observations, results, checks), 'Copied mineral identification');
    });
    container.querySelector('#mid-goto-gem')?.addEventListener('click', () => ctx.navigate('identify-gemology'));
    container.querySelector('#mid-goto-enc')?.addEventListener('click', () => ctx.navigate('ref-mineralogy'));
    container.querySelectorAll('[data-sec]').forEach(btn => {
      btn.addEventListener('click', () => {
        const s = btn.dataset.sec;
        if (openSections.has(s)) openSections.delete(s); else openSections.add(s);
        render();
      });
    });
    container.querySelectorAll('[data-tprop]').forEach(btn => {
      btn.addEventListener('click', () => {
        const p = btn.dataset.tprop, v = btn.dataset.tval;
        const cur = new Set(rawObs[p]?.values || []);
        if (cur.has(v)) cur.delete(v); else cur.add(v);
        if (cur.size) rawObs[p] = { kind: 'terms', values: [...cur] }; else delete rawObs[p];
        render();
      });
    });
    container.querySelectorAll('[data-read]').forEach(inp => {
      inp.addEventListener('input', e => {
        const p = inp.dataset.read, part = inp.dataset.part;
        const meta = DIAGNOSTIC_BY_KEY[p];
        if (!rawObs[p]) rawObs[p] = { kind: 'reading', low: '', high: '', tol: String(meta.defaultTolerance) };
        rawObs[p][part] = e.target.value;
        if (!rawObs[p].low && !rawObs[p].high) delete rawObs[p];
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-cand]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.cand);
        expandedId = expandedId === id ? null : id;
        render();
      });
    });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  load();
  return () => { alive = false; };
}

// ── 3. Mineral Comparison (2–4 Side-by-Side Text Profiles, Lite) ─────────────

export function mountCompareMinerals(container, ctx) {
  let alive = true;
  let data = null;
  let selectedIds = [];
  let searchQ = '';

  const load = () => {
    renderLoading(
      container,
      'Mineral Comparison (Text-Only Lite)',
      'Compare 2\u20134 mineral profiles side by side across formula, crystal system, Mohs hardness, SG, RI, optics, luster, cleavage, streak & habit (zero photos).'
    );
    loadMineralogyData()
      .then(d => {
        if (!alive) return;
        data = d;
        const pending = consumePendingCompareIds();
        const validPending = pending ? pending.filter(id => d.byId.has(id)) : [];
        selectedIds = validPending.length >= 2
          ? validPending
          : ['quartz', 'corundum', 'topaz', 'beryl'].map(n => d.byName.get(n)?.id).filter(Boolean);
        render();
      })
      .catch(err => { if (!alive) return; renderError(container, err, load); });
  };

  function render(focusInfo = null) {
    if (!data) return;
    const chosen = selectedIds.map(id => data.byId.get(id)).filter(Boolean);
    const suggestions = searchQ.trim()
      ? filterMinerals(data, { query: searchQ, limit: 12 }).rows.filter(m => !selectedIds.includes(m.id))
      : [];

    const rows = [
      ['Chemical Formula', m => m.formula || '\u2014'],
      ['Crystal System', m => m.crystalSystem || '\u2014'],
      ['Point / Space Group', m => [m.pointGroup, m.spaceGroup].filter(Boolean).join(' \u00b7 ') || '\u2014'],
      ['Mohs Hardness', m => m.hardnessDisplay || '\u2014'],
      ['Density / SG', m => m.sgDisplay || '\u2014'],
      ['Refractive Index', m => m.riDisplay || '\u2014'],
      ['Optical Character / Sign', m => [m.opticalType, m.opticalSign].filter(Boolean).join(' ') || '\u2014'],
      ['Luster', m => m.luster || '\u2014'],
      ['Opacity', m => m.opacity || '\u2014'],
      ['Cleavage', m => m.cleavage || '\u2014'],
      ['Tenacity', m => m.tenacity || '\u2014'],
      ['Streak', m => m.streak || '\u2014'],
      ['Color', m => m.color || '\u2014'],
      ['Crystal Habit', m => m.habit || '\u2014'],
      ['Mineral Group / Strunz', m => [m.group, m.strunz].filter(Boolean).join(' \u00b7 ') || '\u2014'],
      ['Classification', m => m.classification || '\u2014'],
    ];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; Scoped Web Lite (2\u20134 Text Profiles)</span>
          <h2>Mineral Comparison</h2>
          <p>Compare up to 4 species from the ${data.counts.total.toLocaleString()}-mineral text index side by side across physical, optical, crystallographic &amp; chemical properties (zero photos).</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Comparison Presets:</span>
        <div class="actions" style="margin-bottom:12px;">
          ${MINERAL_COMPARE_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
        </div>

        <div class="grid-2" style="align-items:end;">
          <div class="field">
            <label for="mcmp-q">Add a mineral (up to 4 total)</label>
            <input id="mcmp-q" type="text" value="${esc(searchQ)}" placeholder="Type mineral name (e.g. Garnet, Pyrite, Calcite)\u2026"${selectedIds.length >= 4 ? ' disabled' : ''} />
          </div>
          <div class="actions">
            <button type="button" class="btn-sm primary" id="mcmp-copy"${chosen.length < 2 ? ' disabled' : ''}>Copy comparison table</button>
            <button type="button" class="btn-sm" id="mcmp-clear">Clear selection</button>
            <button type="button" class="btn-sm" id="mcmp-goto-enc">Browse Mineralogy &rarr;</button>
          </div>
        </div>

        ${suggestions.length ? `
          <div class="actions" style="margin-top:10px;">
            ${suggestions.map(m => `<button type="button" class="btn-sm" data-add="${m.id}">+ ${esc(m.name)}${m.crystalSystem ? ` (${esc(m.crystalSystem)})` : ''}</button>`).join('')}
          </div>
        ` : ''}

        <div class="actions" style="margin-top:10px;">
          <span class="muted" style="font-size:0.82rem;">Selected (${chosen.length}/4):</span>
          ${chosen.map(m => `<button type="button" class="btn-sm primary" data-rem="${m.id}">${esc(m.name)} &times;</button>`).join('')}
        </div>
      </div>

      ${chosen.length < 2 ? `
        <div class="card"><p class="muted" style="margin:0;">Select at least 2 minerals above (or choose a preset) to view side-by-side comparison.</p></div>
      ` : `
        <div class="card">
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Property</th>
                  ${chosen.map(m => `<th>${esc(m.name)}</th>`).join('')}
                </tr>
              </thead>
              <tbody>
                ${rows.map(([lbl, fn]) => `
                  <tr>
                    <td><strong>${esc(lbl)}</strong></td>
                    ${chosen.map(m => `<td>${esc(fn(m))}</td>`).join('')}
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `}
    `;

    container.querySelector('#mcmp-q')?.addEventListener('input', e => {
      searchQ = e.target.value;
      render({ id: e.target.id, pos: e.target.selectionStart });
    });
    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        const p = MINERAL_COMPARE_PRESETS[Number(btn.dataset.preset)];
        selectedIds = p.names.map(n => data.byName.get(n.toLowerCase())?.id).filter(Boolean);
        searchQ = '';
        render();
      });
    });
    container.querySelectorAll('[data-add]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.add);
        if (selectedIds.length < 4 && !selectedIds.includes(id)) selectedIds.push(id);
        searchQ = '';
        render();
      });
    });
    container.querySelectorAll('[data-rem]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.rem);
        selectedIds = selectedIds.filter(x => x !== id);
        render();
      });
    });
    container.querySelector('#mcmp-clear')?.addEventListener('click', () => { selectedIds = []; render(); });
    container.querySelector('#mcmp-copy')?.addEventListener('click', () => {
      ctx.copyText(formatMineralCompareCopy(chosen), 'Copied mineral comparison');
    });
    container.querySelector('#mcmp-goto-enc')?.addEventListener('click', () => ctx.navigate('ref-mineralogy'));

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  load();
  return () => { alive = false; };
}
