/**
 * MineralAtlas Web — Refractive Index Lookup UI
 *
 * Route: #ri-lookup (androidId: calc.ri_lookup)
 * Lazy-loads docs/web/data/ri_lookup_index.json (3,243 RI-indexed materials:
 * 121 GIA Chart A & B gemstones + 3,122 mineral species from science.sqlite).
 */

import {
  OPTIC_CHARACTER_OPTIONS,
  OPTIC_SIGN_OPTIONS,
  RI_PRESETS,
  loadRiLookupData,
  lookupRefractiveIndex,
  formatRiCopySummary,
} from '../engines/ri-lookup-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  let alive = true;
  let data = null;
  const state = {
    low: '1.762',
    high: '1.770',
    tolerance: '0.005',
    birefringence: '0.008',
    drTolerance: '0.004',
    character: 'uniaxial',
    sign: 'negative',
    scope: 'all',
    strict: true,
    query: '',
    showLowEvidence: false,
    page: 0,
  };
  const PAGE_SIZE = 50;

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; Lazy Dataset</span>
          <h2>Refractive Index Lookup</h2>
          <p>Match measured refractometer readings, birefringence, optical character &amp; optic sign against GIA Charts A &amp; B and mineralogical RI records.</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy RI lookup index (<code>ri_lookup_index.json</code>) on demand\u2026</p></div>
    `;
    loadRiLookupData()
      .then(d => { if (!alive) return; data = d; render(); })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Failed to load RI lookup index.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="ri-retry">Retry</button></div>
        `;
        container.querySelector('#ri-retry')?.addEventListener('click', load);
      });
  };

  function render() {
    if (!data) return;
    const res = lookupRefractiveIndex(data, state);
    const activeList = state.showLowEvidence ? res.lowEvidence : res.supported;
    const totalPages = Math.max(1, Math.ceil(activeList.length / PAGE_SIZE));
    if (state.page >= totalPages) state.page = 0;
    const slice = activeList.slice(state.page * PAGE_SIZE, (state.page + 1) * PAGE_SIZE);

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; ${data.counts.total.toLocaleString()} RI Records</span>
          <h2>Refractive Index Lookup</h2>
          <p>Search ${data.counts.giaChart} GIA Chart A &amp; B gemstones and ${data.counts.minerals.toLocaleString()} mineral species by measured RI, tolerance, birefringence, optical character, and optic sign.</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div style="margin-bottom:10px;">
          <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Quick Gemological Presets:</span>
          <div class="actions">
            ${RI_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
          </div>
        </div>

        <div class="grid-3">
          <div class="field">
            <label for="ri-low">RI reading or minimum (1.000\u20135.000)</label>
            <input id="ri-low" type="text" inputmode="decimal" value="${esc(state.low)}" placeholder="e.g. 1.762" />
          </div>
          <div class="field">
            <label for="ri-high">RI maximum (optional)</label>
            <input id="ri-high" type="text" inputmode="decimal" value="${esc(state.high)}" placeholder="e.g. 1.770" />
          </div>
          <div class="field">
            <label for="ri-tol">RI tolerance (&plusmn;)</label>
            <input id="ri-tol" type="text" inputmode="decimal" value="${esc(state.tolerance)}" placeholder="0.005" />
          </div>
        </div>

        <div class="grid-3" style="margin-top:10px;">
          <div class="field">
            <label for="ri-dr">Birefringence / DR (optional)</label>
            <input id="ri-dr" type="text" inputmode="decimal" value="${esc(state.birefringence)}" placeholder="e.g. 0.008" />
          </div>
          <div class="field">
            <label for="ri-char">Optical character</label>
            <select id="ri-char">
              ${OPTIC_CHARACTER_OPTIONS.map(o => `<option value="${o.id}"${state.character === o.id ? ' selected' : ''}>${esc(o.label)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="ri-sign">Optic sign</label>
            <select id="ri-sign">
              ${OPTIC_SIGN_OPTIONS.map(o => `<option value="${o.id}"${state.sign === o.id ? ' selected' : ''}>${esc(o.label)}</option>`).join('')}
            </select>
          </div>
        </div>

        <div class="grid-3" style="margin-top:10px;">
          <div class="field">
            <label for="ri-scope">Catalog scope</label>
            <select id="ri-scope">
              <option value="all"${state.scope === 'all' ? ' selected' : ''}>All (${data.counts.total.toLocaleString()} materials)</option>
              <option value="gia"${state.scope === 'gia' ? ' selected' : ''}>GIA Charts A &amp; B Only (${data.counts.giaChart})</option>
              <option value="mineral"${state.scope === 'mineral' ? ' selected' : ''}>Mineral Species Only (${data.counts.minerals.toLocaleString()})</option>
            </select>
          </div>
          <div class="field">
            <label for="ri-q">Filter by name or crystal system</label>
            <input id="ri-q" type="text" value="${esc(state.query)}" placeholder="Optional name filter\u2026" />
          </div>
          <div class="field">
            <label>Compatibility mode</label>
            <div class="actions" style="padding-top:4px;">
              <button type="button" class="btn-sm${state.strict ? ' primary' : ''}" id="ri-strict-toggle">${state.strict ? 'Strict compatibility' : 'Flexible (allow 1 conflict)'}</button>
            </div>
          </div>
        </div>

        <div class="actions" style="margin-top:12px;">
          <button type="button" class="btn-sm primary" id="ri-copy">Copy top candidates</button>
          <button type="button" class="btn-sm" id="ri-reset">Reset</button>
          <button type="button" class="btn-sm" id="ri-goto-atlas">Gem Property Atlas &rarr;</button>
          <button type="button" class="btn-sm" id="ri-goto-biref">Birefringence Calc &rarr;</button>
          <button type="button" class="btn-sm" id="ri-goto-refract">Refractometer Guide &rarr;</button>
        </div>
      </div>

      ${!res.valid ? `<div class="notice-banner err"><div>${esc(res.error)}</div></div>` : ''}

      ${res.valid ? `
        <div class="result-grid" style="margin-bottom:14px;">
          <div class="metric">
            <span class="metric-label">Supported Candidates</span>
            <span class="metric-value">${res.supported.length}</span>
          </div>
          <div class="metric">
            <span class="metric-label">Low-Evidence Candidates</span>
            <span class="metric-value">${res.lowEvidence.length}</span>
          </div>
          <div class="metric">
            <span class="metric-label">Active Window</span>
            <span class="metric-value" style="font-size:0.95rem;">${res.parsed?.riRange ? `${res.parsed.riRange.min.toFixed(3)}\u2013${res.parsed.riRange.max.toFixed(3)}` : 'Unbounded'}</span>
          </div>
        </div>

        <div class="actions" style="margin-bottom:10px;">
          <button type="button" class="btn-sm${!state.showLowEvidence ? ' primary' : ''}" id="ri-tab-sup">Supported (${res.supported.length})</button>
          <button type="button" class="btn-sm${state.showLowEvidence ? ' primary' : ''}" id="ri-tab-low">Low Evidence (${res.lowEvidence.length})</button>
        </div>

        ${res.awaitingInput ? `
          <div class="card"><p class="muted" style="margin:0;">Enter a refractive index reading, birefringence, optical character, optic sign, or name filter above.</p></div>
        ` : slice.length === 0 ? `
          <div class="card"><p class="muted" style="margin:0;">No candidates match these measurements. Try widening the RI tolerance or switching to Flexible compatibility.</p></div>
        ` : `
          <div class="card">
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Material</th>
                    <th>RI Range</th>
                    <th>Birefringence</th>
                    <th>Optics</th>
                    <th>Crystal System</th>
                    <th>Match Evidence</th>
                  </tr>
                </thead>
                <tbody>
                  ${slice.map(r => `
                    <tr>
                      <td>
                        <strong>${esc(r.name)}</strong>
                        <div style="margin-top:2px;">
                          <span class="badge ${r.kind === 'G' ? 'ok' : ''}">${r.kind === 'G' ? 'GIA Chart' : 'Mineral'}</span>
                          ${r.otl ? '<span class="badge warn">OTL &gt; 1.81</span>' : ''}
                        </div>
                      </td>
                      <td><code>${esc(r.riDisplay)}</code></td>
                      <td>${r.drMin != null ? `<code>${r.drMin === r.drMax ? r.drMin.toFixed(4) : `${r.drMin.toFixed(4)}\u2013${r.drMax.toFixed(4)}`}</code>` : '<span class="muted">\u2014</span>'}</td>
                      <td>${esc([r.opticType, r.opticSign].filter(Boolean).join(' ') || '\u2014')}</td>
                      <td class="muted">${esc(r.crystalSystem || '\u2014')}</td>
                      <td style="font-size:0.82rem;">
                        <div><strong>${esc(r.quality)}</strong> (${r.comparable}/${r.evidence.length})</div>
                        <div class="muted">${r.evidence.map(e => `${esc(e.property)}: ${esc(e.status)}`).join(' \u00b7 ')}</div>
                      </td>
                    </tr>
                  `).join('')}
                </tbody>
              </table>
            </div>
            ${totalPages > 1 ? `
              <div class="actions" style="margin-top:12px;justify-content:space-between;">
                <span class="muted" style="font-size:0.84rem;">Page ${state.page + 1} of ${totalPages} (${activeList.length} candidates)</span>
                <div class="actions">
                  <button type="button" class="btn-sm" id="ri-prev"${state.page === 0 ? ' disabled' : ''}>Previous</button>
                  <button type="button" class="btn-sm" id="ri-next"${state.page >= totalPages - 1 ? ' disabled' : ''}>Next</button>
                </div>
              </div>
            ` : ''}
          </div>
        `}
      ` : ''}

      <div class="source-box" style="margin-top:14px;">
        <strong>Optical Note:</strong> Standard gemological refractometers use contact liquid up to ~1.81 RI; higher-index materials (OTL) require reflectivity meters, immersion, or spectroscopy. Orientation can reduce apparent birefringence below a crystal's maximum value.
      </div>
    `;

    const bindInput = (id, key) => {
      container.querySelector(`#${id}`)?.addEventListener('input', e => {
        state[key] = e.target.value;
        state.page = 0;
        render();
        const el = container.querySelector(`#${id}`);
        if (el) { el.focus(); const len = String(state[key]).length; el.setSelectionRange(len, len); }
      });
    };
    bindInput('ri-low', 'low');
    bindInput('ri-high', 'high');
    bindInput('ri-tol', 'tolerance');
    bindInput('ri-dr', 'birefringence');
    bindInput('ri-q', 'query');

    container.querySelector('#ri-char')?.addEventListener('change', e => { state.character = e.target.value; state.page = 0; render(); });
    container.querySelector('#ri-sign')?.addEventListener('change', e => { state.sign = e.target.value; state.page = 0; render(); });
    container.querySelector('#ri-scope')?.addEventListener('change', e => { state.scope = e.target.value; state.page = 0; render(); });
    container.querySelector('#ri-strict-toggle')?.addEventListener('click', () => { state.strict = !state.strict; state.page = 0; render(); });
    container.querySelector('#ri-tab-sup')?.addEventListener('click', () => { state.showLowEvidence = false; state.page = 0; render(); });
    container.querySelector('#ri-tab-low')?.addEventListener('click', () => { state.showLowEvidence = true; state.page = 0; render(); });
    container.querySelector('#ri-prev')?.addEventListener('click', () => { if (state.page > 0) { state.page--; render(); } });
    container.querySelector('#ri-next')?.addEventListener('click', () => { if (state.page < totalPages - 1) { state.page++; render(); } });

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        const p = RI_PRESETS[Number(btn.dataset.preset)];
        if (!p) return;
        state.low = p.low;
        state.high = p.high;
        state.birefringence = p.dr;
        state.character = p.character;
        state.sign = p.sign;
        state.tolerance = '0.005';
        state.page = 0;
        render();
      });
    });

    container.querySelector('#ri-reset')?.addEventListener('click', () => {
      state.low = '';
      state.high = '';
      state.tolerance = '0.005';
      state.birefringence = '';
      state.character = 'unknown';
      state.sign = 'unknown';
      state.scope = 'all';
      state.strict = true;
      state.query = '';
      state.showLowEvidence = false;
      state.page = 0;
      render();
    });

    container.querySelector('#ri-copy')?.addEventListener('click', () => {
      ctx.copyText(formatRiCopySummary(state, res), 'Copied RI lookup results');
    });
    container.querySelector('#ri-goto-atlas')?.addEventListener('click', () => ctx.navigate('gem-property-atlas'));
    container.querySelector('#ri-goto-biref')?.addEventListener('click', () => ctx.navigate('birefringence'));
    container.querySelector('#ri-goto-refract')?.addEventListener('click', () => ctx.navigate('refractometer'));
  }

  load();
  return () => { alive = false; };
}
