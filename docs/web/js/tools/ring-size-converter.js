/**
 * MineralAtlas Web — International Ring Size Converter UI
 * Exact read-only port of `RingSizeTool()` in `ProfessionalScientificTools.kt`
 * with interactive 43-row international correspondence chart, nearest-mm solver,
 * analytical π conversion, Copy Result & Reset.
 */

import {
  RING_SCALE_LABELS,
  RING_SIZE_ROWS,
  RING_BOUNDS,
  lookupRingSize,
  formatRingRowSummary,
} from '../engines/ring-size-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

const PLACEHOLDERS = [
  'e.g., 6, 7.5, 9.25',
  'e.g., L, M.5, O, Z1',
  'e.g., 12.75, 15.25',
  'e.g., 12, 15, 20',
  'e.g., 16.5 (14.1–22.6 mm)',
  'e.g., 51.8 (44.3–71.0 mm)',
];

const QUICK_EXAMPLES = [
  { sys: 0, val: '6', label: 'US 6' },
  { sys: 0, val: '7', label: 'US 7' },
  { sys: 0, val: '8.5', label: 'US 8.5' },
  { sys: 1, val: 'M', label: 'UK M' },
  { sys: 4, val: '17.3', label: 'Ø 17.3 mm' },
  { sys: 5, val: '54.4', label: 'C 54.4 mm' },
];

export function mount(container, ctx) {
  let systemIndex = 0;
  let value = '7';
  let tableFilter = '';

  function render() {
    const res = lookupRingSize(systemIndex, value);
    const matchedRows = new Set(res.matches.map(r => r.sourceRow));
    const q = tableFilter.trim().toLowerCase();
    const visibleRows = q
      ? RING_SIZE_ROWS.filter(r =>
          `${r.diameter} ${r.circumference} ${r.us} ${r.uk} ${r.switzerland} ${r.asia} ${r.euIso}`.toLowerCase().includes(q)
        )
      : RING_SIZE_ROWS;

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Jewelry Sizing Reference · 43-Row International Correspondence Chart</p>
          <h1>Ring Size Converter</h1>
          <p class="muted">Convert ring sizes across US/Canada, UK/Australia, Switzerland (EU/ISO), Asia (Japan/China), inside diameter (mm), and inside circumference (mm).</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="rs-copy" ${res.matches.length || res.analytical ? '' : 'disabled'}>Copy Result</button>
          <button type="button" class="btn-sm" id="rs-reset">Reset</button>
        </div>
      </div>

      <div class="grid-2" style="margin-bottom:1rem">
        <section class="card">
          <h2>Input Scale &amp; Value</h2>
          <div class="field">
            <label for="rs-scale">Input Scale</label>
            <select id="rs-scale">
              ${RING_SCALE_LABELS.map((lbl, i) => `<option value="${i}" ${i === systemIndex ? 'selected' : ''}>${esc(lbl)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="rs-val">${esc(RING_SCALE_LABELS[systemIndex])}</label>
            <input type="text" id="rs-val" value="${esc(value)}" placeholder="${esc(PLACEHOLDERS[systemIndex])}" inputmode="${systemIndex === 1 ? 'text' : 'decimal'}">
          </div>
          <p class="sidebar-label" style="margin:.7rem 0 .35rem">Quick Presets</p>
          <div class="actions">
            ${QUICK_EXAMPLES.map((ex, i) => `<button type="button" class="btn-sm" data-rsex="${i}">${esc(ex.label)}</button>`).join('')}
          </div>
          <p class="muted" style="font-size:.82rem;margin-top:.75rem">Physical measurements (${RING_BOUNDS.minDiameter.toFixed(1)}–${RING_BOUNDS.maxDiameter.toFixed(1)} mm diameter · ${RING_BOUNDS.minCircumference.toFixed(1)}–${RING_BOUNDS.maxCircumference.toFixed(1)} mm circumference) return the nearest chart row. Regional labels and fit can vary by maker and band width.</p>
        </section>

        <section class="card">
          <h2>Conversion Result</h2>
          ${res.status === 'empty' ? '<p class="muted">Enter a regional ring size or millimeter measurement, or click any row in the 43-row chart below.</p>' : ''}
          ${res.message ? `<div class="notice-banner ${res.status === 'invalid' ? 'err' : 'warn'}">${esc(res.message)}</div>` : ''}

          ${res.analytical ? `
            <div class="result-grid" style="margin-bottom:.75rem">
              <div class="metric"><span class="metric-label">Exact Inside Diameter</span><strong class="metric-value">${res.analytical.diameterMm.toFixed(2)} mm</strong></div>
              <div class="metric"><span class="metric-label">Exact Circumference (π·d)</span><strong class="metric-value">${res.analytical.circumferenceMm.toFixed(2)} mm</strong></div>
            </div>
          ` : ''}

          ${res.matches.map(row => `
            <div class="source-box" style="margin-top:.35rem">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.4rem;margin-bottom:.5rem">
                <strong>${row.diameter.toFixed(1)} mm diameter · ${row.circumference.toFixed(1)} mm circumference</strong>
                <span class="pill">Chart Row #${row.sourceRow}${res.nearestDeltaMm != null ? ` (Δ ${res.nearestDeltaMm.toFixed(2)} mm)` : ''}</span>
              </div>
              <div class="result-grid">
                <div class="metric"><span class="metric-label">US / Canada</span><strong class="metric-value">${esc(row.us || '—')}</strong></div>
                <div class="metric"><span class="metric-label">UK / Australia</span><strong class="metric-value">${esc(row.uk || '—')}</strong></div>
                <div class="metric"><span class="metric-label">Switzerland</span><strong class="metric-value">${esc(row.switzerland || '—')}</strong></div>
                <div class="metric"><span class="metric-label">Asia (JP/CN)</span><strong class="metric-value">${esc(row.asia || '—')}</strong></div>
                <div class="metric"><span class="metric-label">ISO / EU (≈ C mm)</span><strong class="metric-value">${row.euIso}</strong></div>
              </div>
            </div>
          `).join('')}
        </section>
      </div>

      <section class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.6rem;margin-bottom:.65rem">
          <h2 style="margin:0">International Ring Size Reference Chart (${visibleRows.length} / ${RING_SIZE_ROWS.length} rows)</h2>
          <input type="search" id="rs-filter" value="${esc(tableFilter)}" placeholder="Filter table (e.g., 7.5, O, 17.3)…" style="max-width:260px">
        </div>
        <p class="muted" style="font-size:.82rem;margin-top:0">Click any row to load its exact millimeter and regional equivalents.</p>
        <div class="table-wrap" style="max-height:460px;overflow:auto">
          <table>
            <thead>
              <tr><th>Row</th><th>Diameter (mm)</th><th>Circumference (mm)</th><th>US / Canada</th><th>UK / Australia</th><th>Switzerland</th><th>Asia</th><th>ISO/EU</th></tr>
            </thead>
            <tbody>
              ${visibleRows.map(row => `
                <tr data-rsrow="${row.sourceRow}" style="cursor:pointer;${matchedRows.has(row.sourceRow) ? 'background:var(--accent-soft)' : ''}">
                  <td class="muted">#${row.sourceRow}</td>
                  <td class="mono"><strong>${row.diameter.toFixed(1)}</strong></td>
                  <td class="mono">${row.circumference.toFixed(1)}</td>
                  <td><strong>${esc(row.us || '—')}</strong></td>
                  <td>${esc(row.uk || '—')}</td>
                  <td>${esc(row.switzerland || '—')}</td>
                  <td>${esc(row.asia || '—')}</td>
                  <td class="mono">${row.euIso}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </section>
    `;

    container.querySelector('#rs-scale')?.addEventListener('change', e => {
      systemIndex = Number(e.target.value);
      value = '';
      render();
    });
    const valEl = container.querySelector('#rs-val');
    valEl?.addEventListener('input', e => {
      value = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#rs-val');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    const filEl = container.querySelector('#rs-filter');
    filEl?.addEventListener('input', e => {
      tableFilter = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#rs-filter');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelectorAll('[data-rsex]').forEach(b => b.addEventListener('click', () => {
      const ex = QUICK_EXAMPLES[Number(b.getAttribute('data-rsex'))];
      systemIndex = ex.sys;
      value = ex.val;
      render();
    }));
    container.querySelectorAll('[data-rsrow]').forEach(tr => tr.addEventListener('click', () => {
      const sr = Number(tr.getAttribute('data-rsrow'));
      const found = RING_SIZE_ROWS.find(r => r.sourceRow === sr);
      if (found) {
        systemIndex = 4;
        value = found.diameter.toFixed(1);
        render();
      }
    }));
    container.querySelector('#rs-copy')?.addEventListener('click', () => {
      const parts = [];
      if (res.analytical) {
        parts.push(`Analytical: Ø ${res.analytical.diameterMm.toFixed(2)} mm · C ${res.analytical.circumferenceMm.toFixed(2)} mm`);
      }
      res.matches.forEach(r => parts.push(formatRingRowSummary(r)));
      if (parts.length) ctx.copyText(parts.join('\n\n'), 'Ring size conversion copied');
    });
    container.querySelector('#rs-reset')?.addEventListener('click', () => {
      systemIndex = 0;
      value = '7';
      tableFilter = '';
      render();
    });
  }

  render();
  return () => {};
}
