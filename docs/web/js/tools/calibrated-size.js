/**
 * MineralAtlas Web — Calibrated Gemstone Size & Weight UI (Lazy-Loaded 1,301-Record Catalog)
 * Exact read-only port of `CalibratedCatalog.kt` & `CalibratedSizeScreen.kt` (38 gemstones,
 * 1,301 calibrated records, natural-language query parser, Published Commercial vs.
 * Scientific Calculated weight separation, and Multi-Gemstone Geometry Comparison).
 *
 * Data asset `./data/calibrated_catalog.json` is kept strictly OUTSIDE `PRECACHE_URLS`
 * and fetched lazily on demand only when this tool is opened.
 */

import {
  CUTTING_TYPES,
  COMMERCIAL_CATEGORIES,
  CALIBRATED_GEOMETRY_PRESETS,
  prepareCalibratedCatalog,
  filterCalibratedRecords,
  computeCalibratedEstimate,
  compareGemstonesAtGeometry,
  formatMm,
  formatCarats,
} from '../engines/calibrated-engine.js';

let cachedCatalog = null;
let inflightPromise = null;

async function loadCalibratedCatalogLazy() {
  if (cachedCatalog) return cachedCatalog;
  if (!inflightPromise) {
    inflightPromise = fetch('./data/calibrated_catalog.json')
      .then(resp => {
        if (!resp.ok) throw new Error(`HTTP ${resp.status} loading calibrated catalog`);
        return resp.json();
      })
      .then(raw => {
        cachedCatalog = prepareCalibratedCatalog(raw);
        return cachedCatalog;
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
  let activeTab = 'browse'; // 'browse' | 'compare'
  let filters = {
    query: '',
    gemstoneId: 'All',
    outlineShape: 'All',
    cuttingType: 'All',
    commercialCategory: 'All',
    toleranceMm: 0.0,
    onlyWithFormula: false,
  };
  let selectedRecordId = null;
  let depthOverride = '';
  let correctionPct = 0;

  let cmpPresetIdx = 0;
  let cmpGemIds = ['ruby', 'blue_sapphire', 'emerald', 'amethyst', 'diamond'];
  let cmpDepthOverride = '';

  function renderLoading() {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Lazy-Loaded Reference · 38 Gemstones · 1,301 Calibrated Records</p>
          <h1>Calibrated Size &amp; Weight</h1>
          <p class="muted">Loading calibrated gemstone catalog on demand…</p>
        </div>
      </div>
      <section class="card"><p class="muted">Fetching <code>./data/calibrated_catalog.json</code> (loaded lazily outside initial PWA precache)…</p></section>
    `;
  }

  function renderError(err) {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Calibrated Size &amp; Weight</p>
          <h1>Calibrated Catalog Unavailable Offline</h1>
        </div>
      </div>
      <section class="card">
        <div class="notice-banner err">${esc(err?.message || 'Could not load calibrated_catalog.json.')}</div>
        <p class="muted">Because the 1,301-record calibrated catalog is loaded lazily outside the initial PWA precache, visit this page once while online to cache it in your browser.</p>
        <button type="button" class="btn-sm primary" id="cal-retry">Retry Load</button>
      </section>
    `;
    container.querySelector('#cal-retry')?.addEventListener('click', boot);
  }

  function render(catalog) {
    if (!alive) return;
    const withFormulaTotal = catalog.records.filter(r => computeCalibratedEstimate(r) !== null).length;
    const rawMatches = filterCalibratedRecords(catalog, filters);
    const matches = filters.onlyWithFormula
      ? rawMatches.filter(r => computeCalibratedEstimate(r) !== null)
      : rawMatches;
    const shown = matches.slice(0, 120);
    const selected = matches.find(r => r.id === selectedRecordId) || matches[0] || null;
    if (selected) selectedRecordId = selected.id;

    const dOv = depthOverride.trim() ? Number(depthOverride) : null;
    const calcEst = selected ? computeCalibratedEstimate(selected, {
      depthPercentOverride: Number.isFinite(dOv) ? dOv : null,
      correctionPercent: Number(correctionPct) || 0,
    }) : null;

    const preset = CALIBRATED_GEOMETRY_PRESETS[cmpPresetIdx] || CALIBRATED_GEOMETRY_PRESETS[0];
    const cmpDepth = cmpDepthOverride.trim() && Number.isFinite(Number(cmpDepthOverride))
      ? Number(cmpDepthOverride)
      : preset.depthPercent;
    const cmpRows = compareGemstonesAtGeometry(catalog, {
      gemstoneIds: cmpGemIds,
      outlineShape: preset.outlineShape,
      cuttingType: preset.cuttingType,
      lengthMm: preset.lengthMm,
      widthMm: preset.widthMm,
      estimatorCutName: preset.estimatorCutName,
      depthPercent: cmpDepth,
    });

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Commercial &amp; Scientific Reference · ${catalog.gemstones.length} Gemstones · ${catalog.records.length.toLocaleString()} Calibrated Sizes</p>
          <h1>Calibrated Size &amp; Weight</h1>
          <p class="muted">Search commercial calibrated millimeter sizes, compare published trade weight tables against live scientific weight calculations, and compare multiple gemstones at identical geometry.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm ${activeTab === 'browse' ? 'primary' : ''}" data-caltab="browse">Browse &amp; Search (${catalog.records.length})</button>
          <button type="button" class="btn-sm ${activeTab === 'compare' ? 'primary' : ''}" data-caltab="compare">Compare Gemstones</button>
          <button type="button" class="btn-sm" id="cal-reset">Reset</button>
        </div>
      </div>

      ${activeTab === 'browse' ? `
        <section class="card" style="margin-bottom:1rem">
          <div class="grid-3">
            <div class="field">
              <label for="cal-q">Natural-Language Search (e.g., "sapphire oval 8x6", "ruby 2.5 mm", "emerald cab")</label>
              <input type="search" id="cal-q" value="${esc(filters.query)}" placeholder="sapphire oval 8x6, diamond melee 1.5 mm…">
            </div>
            <div class="field">
              <label for="cal-gem">Gemstone (${catalog.gemstones.length})</label>
              <select id="cal-gem">
                <option value="All">All Gemstones</option>
                ${catalog.gemstones.map(g => `<option value="${esc(g.id)}" ${g.id === filters.gemstoneId ? 'selected' : ''}>${esc(g.name)} (${g.species})</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="cal-shape">Outline Shape</label>
              <select id="cal-shape">
                ${catalog.outlineShapes.map(s => `<option value="${esc(s)}" ${s === filters.outlineShape ? 'selected' : ''}>${esc(s)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="grid-3">
            <div class="field">
              <label for="cal-cut">Cutting Type</label>
              <select id="cal-cut">
                <option value="All">All Cutting Types</option>
                ${CUTTING_TYPES.map(t => `<option value="${t.key}" ${t.key === filters.cuttingType ? 'selected' : ''}>${esc(t.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="cal-cat">Commercial Category</label>
              <select id="cal-cat">
                <option value="All">All Categories</option>
                ${COMMERCIAL_CATEGORIES.map(c => `<option value="${c.key}" ${c.key === filters.commercialCategory ? 'selected' : ''}>${esc(c.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="cal-tol">Dimension Tolerance: ±${Number(filters.toleranceMm).toFixed(2)} mm</label>
              <input type="range" id="cal-tol" min="0" max="1" step="0.1" value="${filters.toleranceMm}">
            </div>
          </div>
          <div class="actions" style="margin-top:.55rem">
            <button type="button" class="btn-sm ${!filters.onlyWithFormula ? 'primary' : ''}" id="cal-scope-all">All (${catalog.records.length.toLocaleString()})</button>
            <button type="button" class="btn-sm ${filters.onlyWithFormula ? 'primary' : ''}" id="cal-scope-formula">With live formula (${withFormulaTotal.toLocaleString()})</button>
          </div>
        </section>

        <div class="grid-2">
          <section class="card">
            <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.5rem;flex-wrap:wrap;gap:.4rem">
              <h2 style="margin:0">Matching Records</h2>
              <span class="pill">${matches.length} found${matches.length > shown.length ? ` (showing ${shown.length})` : ''}</span>
            </div>
            <div class="picker-list" style="max-height:520px">
              ${shown.length ? shown.map(r => {
                const pubTxt = r.publishedRange
                  ? (r.publishedRange.min === r.publishedRange.max ? `${formatCarats(r.publishedRange.min)} ct` : `${formatCarats(r.publishedRange.min)}–${formatCarats(r.publishedRange.max)} ct`)
                  : 'Calc only';
                return `
                  <div class="picker-row ${selected && r.id === selected.id ? 'is-selected' : ''}">
                    <button type="button" class="picker-row-main" data-calrec="${esc(r.id)}">
                      <strong>${esc(r.gemstoneName)} · ${esc(r.dimensionLabel)}</strong>
                      <div class="muted" style="font-size:.78rem">${esc(r.outlineShape)} (${esc(r.cuttingStyle)}) · ${esc(r.commercialCategoryLabel)} · Pub: ${esc(pubTxt)}</div>
                    </button>
                    ${r.conflictFlag ? '<span class="badge warn" title="Published sources differ">Diff</span>' : ''}
                  </div>
                `;
              }).join('') : '<p class="muted">No calibrated records match these filters.</p>'}
            </div>
          </section>

          <section class="card">
            ${selected ? `
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:.5rem;flex-wrap:wrap">
                <div>
                  <h2 style="margin:0">${esc(selected.gemstoneName)} · ${esc(selected.dimensionLabel)}</h2>
                  <p class="muted" style="margin:.15rem 0">${esc(selected.outlineShape)} · ${esc(selected.cuttingStyle)} (${esc(selected.cuttingTypeLabel)}) · ${esc(selected.commercialCategoryLabel)}</p>
                </div>
                <button type="button" class="btn-sm primary" id="cal-copy-rec">Copy Record</button>
              </div>

              <div class="result-grid" style="margin:.75rem 0">
                <div class="metric">
                  <span class="metric-label">Published Commercial</span>
                  <strong class="metric-value">${selected.publishedRange ? (selected.publishedRange.min === selected.publishedRange.max ? `${formatCarats(selected.publishedRange.min)} ct` : `${formatCarats(selected.publishedRange.min)}–${formatCarats(selected.publishedRange.max)} ct`) : 'Not listed'}</strong>
                </div>
                <div class="metric">
                  <span class="metric-label">Scientific Calculated</span>
                  <strong class="metric-value" style="${calcEst ? '' : 'font-size:.86rem'}">${calcEst ? `${formatCarats(calcEst.carats)} ct` : 'Published chart only (no analytic formula)'}</strong>
                </div>
                <div class="metric">
                  <span class="metric-label">SG Reference</span>
                  <strong class="metric-value">${selected.sgLow != null && selected.sgHigh != null ? (selected.sgLow === selected.sgHigh ? selected.sgLow.toFixed(2) : `${selected.sgLow.toFixed(2)}–${selected.sgHigh.toFixed(2)}`) : '—'}</strong>
                </div>
              </div>

              ${calcEst ? `
                <div class="grid-2" style="margin-bottom:.65rem">
                  <div class="field">
                    <label for="cal-dov">Depth % Override (default ${selected.assumedDepthPercent ?? '—'}%)</label>
                    <input type="number" step="0.5" min="20" max="120" id="cal-dov" value="${esc(depthOverride)}" placeholder="${selected.assumedDepthPercent ?? ''}">
                  </div>
                  <div class="field">
                    <label for="cal-corr">Profile Adjustment: ${correctionPct >= 0 ? '+' : ''}${correctionPct}%</label>
                    <input type="range" id="cal-corr" min="${calcEst.cut.method === 'Published' ? -25 : 0}" max="${calcEst.cut.method === 'Published' ? 40 : (calcEst.cut.method === 'AppraisalDiamond' ? 10 : 6)}" step="1" value="${correctionPct}">
                  </div>
                </div>
                <div class="source-box" style="margin-top:0">
                  <strong>Scientific Estimate Detail:</strong> ${formatCarats(calcEst.carats)} ct (${calcEst.grams.toFixed(3)} g) using <code>${esc(calcEst.cut.label)}</code> at depth ${calcEst.depthMm.toFixed(2)} mm (${calcEst.depthPercent.toFixed(1)}%), SG ${calcEst.usedSg.toFixed(2)}${calcEst.sgRange ? ` · SG interval ${formatCarats(calcEst.sgRange.low)}–${formatCarats(calcEst.sgRange.high)} ct` : ''}.
                </div>
              ` : ''}

              ${selected.conflictFlag && selected.conflictNote ? `<div class="notice-banner warn" style="margin-top:.65rem">${esc(selected.conflictNote)}</div>` : ''}

              <div class="source-box">
                <div><strong>Availability Evidence:</strong> ${esc(selected.evidenceLabel)}</div>
                ${selected.toleranceNote ? `<div><strong>Tolerance:</strong> ${esc(selected.toleranceNote)}</div>` : ''}
                ${selected.publishedObservations?.length ? `
                  <div style="margin-top:.45rem"><strong>Published Trade Observations (${selected.publishedObservations.length}):</strong></div>
                  <ul style="margin:.25rem 0 0;padding-left:1.15rem;display:grid;gap:.2rem;font-size:.82rem">
                    ${selected.publishedObservations.map(o => {
                      const src = catalog.sourcesById[o.sourceId];
                      return `<li><strong>${formatCarats(o.carats)} ct</strong> — ${esc(src?.title || o.sourceId)}${o.conditions ? ` (${esc(o.conditions)})` : ''}${o.flaggedNote ? ` · ${esc(o.flaggedNote)}` : ''}</li>`;
                    }).join('')}
                  </ul>
                ` : ''}
              </div>
            ` : '<p class="muted">Select a calibrated record to inspect published vs. calculated weights.</p>'}
          </section>
        </div>
      ` : `
        <section class="card" style="margin-bottom:1rem">
          <h2>Compare Gemstones at Identical Nominal Geometry</h2>
          <p class="muted">Published Commercial references and Scientific Calculated estimates are kept strictly separated.</p>
          <div class="actions" style="margin-bottom:.75rem">
            ${CALIBRATED_GEOMETRY_PRESETS.map((p, i) => `<button type="button" class="btn-sm ${i === cmpPresetIdx ? 'primary' : ''}" data-cpreset="${i}">${esc(p.label)}</button>`).join('')}
          </div>
          <div class="grid-2" style="margin-bottom:.75rem">
            <div class="field">
              <label for="cal-cmp-depth">Assumed Depth % (default ${preset.depthPercent}%)</label>
              <input type="number" step="0.5" min="20" max="120" id="cal-cmp-depth" value="${esc(cmpDepthOverride)}" placeholder="${preset.depthPercent}">
            </div>
            <div class="field">
              <label for="cal-cmp-add">Add Gemstone to Comparison (up to 8)</label>
              <select id="cal-cmp-add">
                <option value="">+ Add gemstone…</option>
                ${catalog.gemstones.filter(g => !cmpGemIds.includes(g.id)).map(g => `<option value="${esc(g.id)}">${esc(g.name)} (SG ${g.representativeSg ? g.representativeSg.toFixed(2) : '—'})</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions">
            ${cmpGemIds.map(id => {
              const g = catalog.gemstonesById[id];
              return g ? `<span class="pill">${esc(g.name)}${cmpGemIds.length > 2 ? ` <button type="button" data-crm="${esc(id)}" style="border:0;background:none;color:inherit;cursor:pointer;padding:0;font-weight:800">✕</button>` : ''}</span>` : '';
            }).join('')}
            <button type="button" class="btn-sm primary" id="cal-copy-cmp">Copy Comparison</button>
          </div>
        </section>

        <section class="card">
          <h2>${esc(preset.outlineShape)} ${esc(preset.cuttingType)} · ${formatMm(preset.lengthMm)} × ${formatMm(preset.widthMm)} mm (Depth ${cmpDepth.toFixed(1)}%)</h2>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Gemstone</th><th>SG</th><th>Published Commercial</th><th>Scientific Calculated</th><th>SG Weight Range</th><th>Evidence</th></tr></thead>
              <tbody>
                ${cmpRows.map(row => {
                  const pub = row.publishedMin !== null
                    ? (row.publishedMin === row.publishedMax ? `${formatCarats(row.publishedMin)} ct` : `${formatCarats(row.publishedMin)}–${formatCarats(row.publishedMax)} ct`)
                    : '—';
                  const calc = row.calculated ? `${formatCarats(row.calculated.carats)} ct` : 'Published chart only (no analytic formula)';
                  const rng = row.calculated?.sgRange ? `${formatCarats(row.calculated.sgRange.low)}–${formatCarats(row.calculated.sgRange.high)} ct` : '—';
                  return `
                    <tr>
                      <td><strong>${esc(row.gemstone.name)}</strong>${row.conflictFlag ? ' <span class="badge warn">Diff</span>' : ''}</td>
                      <td class="mono">${row.gemstone.representativeSg ? row.gemstone.representativeSg.toFixed(2) : '—'}</td>
                      <td class="mono">${esc(pub)}</td>
                      <td class="mono"><strong>${esc(calc)}</strong></td>
                      <td class="mono">${esc(rng)}</td>
                      <td>${esc(row.evidenceLabel || 'Calculated')}</td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        </section>
      `}
    `;

    container.querySelectorAll('[data-caltab]').forEach(b => b.addEventListener('click', () => {
      activeTab = b.getAttribute('data-caltab');
      render(catalog);
    }));
    const qEl = container.querySelector('#cal-q');
    qEl?.addEventListener('input', e => {
      filters.query = e.target.value;
      const pos = e.target.selectionStart;
      render(catalog);
      const next = container.querySelector('#cal-q');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#cal-gem')?.addEventListener('change', e => { filters.gemstoneId = e.target.value; render(catalog); });
    container.querySelector('#cal-shape')?.addEventListener('change', e => { filters.outlineShape = e.target.value; render(catalog); });
    container.querySelector('#cal-cut')?.addEventListener('change', e => { filters.cuttingType = e.target.value; render(catalog); });
    container.querySelector('#cal-cat')?.addEventListener('change', e => { filters.commercialCategory = e.target.value; render(catalog); });
    container.querySelector('#cal-tol')?.addEventListener('input', e => { filters.toleranceMm = Number(e.target.value); render(catalog); });
    container.querySelector('#cal-scope-all')?.addEventListener('click', () => { filters.onlyWithFormula = false; render(catalog); });
    container.querySelector('#cal-scope-formula')?.addEventListener('click', () => { filters.onlyWithFormula = true; render(catalog); });
    container.querySelectorAll('[data-calrec]').forEach(b => b.addEventListener('click', () => {
      selectedRecordId = b.getAttribute('data-calrec');
      depthOverride = '';
      correctionPct = 0;
      render(catalog);
    }));
    container.querySelector('#cal-dov')?.addEventListener('change', e => { depthOverride = e.target.value; render(catalog); });
    container.querySelector('#cal-corr')?.addEventListener('input', e => { correctionPct = Number(e.target.value); render(catalog); });
    container.querySelector('#cal-copy-rec')?.addEventListener('click', () => {
      if (!selected) return;
      const pub = selected.publishedRange
        ? `${formatCarats(selected.publishedRange.min)}–${formatCarats(selected.publishedRange.max)} ct`
        : 'Not listed';
      const lines = [
        `Calibrated Size: ${selected.gemstoneName} · ${selected.dimensionLabel} (${selected.outlineShape} · ${selected.cuttingStyle})`,
        `Published Commercial: ${pub}`,
        calcEst ? `Scientific Calculated: ${formatCarats(calcEst.carats)} ct (${calcEst.grams.toFixed(3)} g @ ${calcEst.depthPercent.toFixed(1)}% depth, SG ${calcEst.usedSg.toFixed(2)})` : 'Scientific Calculated: Published chart only (no analytic formula)',
        `Evidence: ${selected.evidenceLabel}`,
      ];
      ctx.copyText(lines.join('\n'), 'Calibrated record copied');
    });

    container.querySelectorAll('[data-cpreset]').forEach(b => b.addEventListener('click', () => {
      cmpPresetIdx = Number(b.getAttribute('data-cpreset'));
      cmpDepthOverride = '';
      render(catalog);
    }));
    container.querySelector('#cal-cmp-depth')?.addEventListener('change', e => { cmpDepthOverride = e.target.value; render(catalog); });
    container.querySelector('#cal-cmp-add')?.addEventListener('change', e => {
      if (e.target.value && cmpGemIds.length < 8 && !cmpGemIds.includes(e.target.value)) {
        cmpGemIds = [...cmpGemIds, e.target.value];
        render(catalog);
      }
    });
    container.querySelectorAll('[data-crm]').forEach(b => b.addEventListener('click', () => {
      const id = b.getAttribute('data-crm');
      cmpGemIds = cmpGemIds.filter(x => x !== id);
      render(catalog);
    }));
    container.querySelector('#cal-copy-cmp')?.addEventListener('click', () => {
      const lines = [
        `Calibrated Geometry Comparison: ${preset.outlineShape} ${preset.cuttingType} ${formatMm(preset.lengthMm)}×${formatMm(preset.widthMm)} mm (${cmpDepth.toFixed(1)}% depth)`,
        ...cmpRows.map(r => `• ${r.gemstone.name}: Pub ${r.publishedMin != null ? `${formatCarats(r.publishedMin)}–${formatCarats(r.publishedMax)} ct` : '—'} | Calc ${r.calculated ? `${formatCarats(r.calculated.carats)} ct` : 'Published chart only (no analytic formula)'}`),
      ];
      ctx.copyText(lines.join('\n'), 'Calibrated comparison copied');
    });
    container.querySelector('#cal-reset')?.addEventListener('click', () => {
      filters = { query: '', gemstoneId: 'All', outlineShape: 'All', cuttingType: 'All', commercialCategory: 'All', toleranceMm: 0.0, onlyWithFormula: false };
      depthOverride = '';
      correctionPct = 0;
      cmpPresetIdx = 0;
      cmpGemIds = ['ruby', 'blue_sapphire', 'emerald', 'amethyst', 'diamond'];
      cmpDepthOverride = '';
      render(catalog);
    });
  }

  function boot() {
    if (cachedCatalog) {
      render(cachedCatalog);
      return;
    }
    renderLoading();
    loadCalibratedCatalogLazy()
      .then(cat => { if (alive) render(cat); })
      .catch(err => { if (alive) renderError(err); });
  }

  boot();
  return () => { alive = false; };
}
