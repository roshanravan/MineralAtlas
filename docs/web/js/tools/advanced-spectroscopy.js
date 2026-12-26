/**
 * MineralAtlas Web — Advanced Spectroscopy Companion UI (7 Modalities + Gate C11)
 * Full read-only parity with AdvancedSpectroscopyEngine.kt.
 */

import {
  SCIENTIFIC_LIMITATION_NOTICE,
  SPECTROSCOPY_MODALITIES,
  COD_STRUCTURE_REFERENCES,
  REFERENCE_BANDS,
  INSTRUMENT_ADVISOR,
  getModality,
  parseLocalSpectrum,
  syntheticDemoData,
  formatSpectroscopyCopyText,
} from '../engines/advanced-spectroscopy-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function renderSpectrumPlotSvg(parsed) {
  const W = 620, H = 220, padL = 48, padR = 18, padT = 22, padB = 34;
  const pts = parsed.points;
  if (pts.length < 2) {
    return `<p class="muted" style="font-size:.86rem">Paste or load at least 2 valid numeric XY points to render the spectrum plot.</p>`;
  }
  const xMin = pts[0].x;
  const xMax = pts[pts.length - 1].x;
  let yMin = Infinity, yMax = -Infinity;
  for (const p of pts) {
    if (p.y < yMin) yMin = p.y;
    if (p.y > yMax) yMax = p.y;
  }
  const xSpan = Math.max(1e-9, xMax - xMin);
  const ySpan = Math.max(1e-9, yMax - yMin);
  const plotW = W - padL - padR;
  const plotH = H - padT - padB;
  const sx = x => padL + ((x - xMin) / xSpan) * plotW;
  const sy = y => padT + plotH - ((y - yMin) / ySpan) * plotH;

  const polyline = pts.map(p => `${sx(p.x).toFixed(1)},${sy(p.y).toFixed(1)}`).join(' ');
  const peaksSvg = parsed.localMaxima.slice(0, 6).map(pk => {
    const px = sx(pk.x), py = sy(pk.y);
    return `
      <circle cx="${px.toFixed(1)}" cy="${py.toFixed(1)}" r="3.6" fill="#f59e0b" stroke="var(--bg)" stroke-width="1"/>
      <text x="${px.toFixed(1)}" y="${Math.max(12, py - 7).toFixed(1)}" text-anchor="middle" fill="#f59e0b" font-size="9.5" font-weight="700" font-family="ui-monospace,monospace">${pk.x}</text>
    `;
  }).join('');

  return `
    <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.45rem 0" role="img" aria-label="Local XY spectrum plot">
      <rect x="${padL}" y="${padT}" width="${plotW}" height="${plotH}" fill="var(--bg)" stroke="var(--line)" rx="4"/>
      <polyline points="${polyline}" fill="none" stroke="var(--accent)" stroke-width="2" stroke-linejoin="round"/>
      ${peaksSvg}
      <text x="${padL}" y="${H - 10}" fill="currentColor" opacity="0.78" font-size="10" font-family="ui-monospace,monospace">${xMin.toFixed(1)}</text>
      <text x="${padL + plotW / 2}" y="${H - 10}" text-anchor="middle" fill="currentColor" opacity="0.82" font-size="10.5">${esc(parsed.axis.label)} (${esc(parsed.axis.unit)})</text>
      <text x="${padL + plotW}" y="${H - 10}" text-anchor="end" fill="currentColor" opacity="0.78" font-size="10" font-family="ui-monospace,monospace">${xMax.toFixed(1)}</text>
      <text x="8" y="${padT + 8}" fill="currentColor" opacity="0.75" font-size="9.5" font-family="ui-monospace,monospace">${yMax.toFixed(2)}</text>
      <text x="8" y="${padT + plotH}" fill="currentColor" opacity="0.75" font-size="9.5" font-family="ui-monospace,monospace">${yMin.toFixed(2)}</text>
    </svg>
  `;
}

export function mountAdvancedSpectroscopy(container, ctx) {
  let state = {
    modalityId: 'RAMAN',
    activeTab: 'importer',
    rawText: syntheticDemoData('RAMAN'),
    bandFilter: 'ALL',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">ADVANCED SPECTROSCOPY · 7 ANALYTICAL MODALITIES · GATE C11</p>
        <h1>Advanced Spectroscopy Companion</h1>
        <p class="muted">${esc(SCIENTIFIC_LIMITATION_NOTICE)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap;margin-bottom:.65rem">
        <div class="chip-row" id="as-tabs" role="tablist">
          <button type="button" class="chip" data-tab="importer" aria-pressed="true">Local Spectrum Viewer (C11)</button>
          <button type="button" class="chip" data-tab="bands" aria-pressed="false">Reference Bands (${REFERENCE_BANDS.length})</button>
          <button type="button" class="chip" data-tab="advisor" aria-pressed="false">Instrument Advisor (${INSTRUMENT_ADVISOR.length})</button>
          <button type="button" class="chip" data-tab="cod" aria-pressed="false">COD Crystal Refs (${COD_STRUCTURE_REFERENCES.length})</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="as-copy">Copy Summary</button>
          <button type="button" class="btn" id="as-reset">Reset</button>
        </div>
      </div>
      <div class="chip-row" id="as-mods" aria-label="Spectroscopy modality">
        ${SPECTROSCOPY_MODALITIES.map(m => `<button type="button" class="chip" data-mod="${m.id}" aria-pressed="${m.id === state.modalityId}">${esc(m.label)}</button>`).join('')}
      </div>
    </div>

    <div id="as-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastParsed = null;

  function render() {
    $('as-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.activeTab)));
    $('as-mods').querySelectorAll('button[data-mod]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.mod === state.modalityId)));

    const mod = getModality(state.modalityId);
    const body = $('as-body');

    if (state.activeTab === 'importer') {
      lastParsed = parseLocalSpectrum(state.rawText, state.modalityId);
      const isSim = /SYNTHETIC DEMO ONLY/i.test(state.rawText);
      body.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <div style="display:flex;justify-content:space-between;align-items:baseline;flex-wrap:wrap;gap:.4rem;margin-bottom:.4rem">
              <strong>${esc(mod.label)} · ${esc(mod.defaultAxis.label)} (${esc(mod.defaultAxis.unit)})</strong>
              <span class="tag ${isSim ? 'warn' : 'accent'}">${isSim ? 'SIMULATED DEMO' : 'USER LOCAL DATA'}</span>
            </div>
            <p class="muted" style="font-size:.82rem;margin:0 0 .6rem">${esc(mod.dataClassNote)}</p>
            <div class="field" style="margin-bottom:.65rem">
              <label for="as-raw">Two-Column XY Numeric Data (CSV / TSV / Whitespace)</label>
              <textarea id="as-raw" rows="10" style="font-family:ui-monospace,monospace;font-size:.82rem">${esc(state.rawText)}</textarea>
            </div>
            <div class="actions">
              <button type="button" class="btn" id="as-demo">Load Synthetic Demo</button>
              <label class="btn" style="cursor:pointer">Import Local File<input id="as-file" type="file" accept=".csv,.tsv,.txt,.xy" hidden></label>
              <button type="button" class="btn" id="as-clear">Clear Text</button>
            </div>
          </div>

          <div class="card">
            <div class="metric-hero">
              <p class="eyebrow">C11 VALIDATION &amp; PEAK SUMMARY</p>
              <div class="metric-value" style="font-size:clamp(1.2rem,2.2vw,1.6rem)">${lastParsed.points.length} Valid Points · ${lastParsed.localMaxima.length} Local Maxima</div>
              <p class="metric-sub">${lastParsed.rejectedLineCount ? `${lastParsed.rejectedLineCount} line(s) rejected by Gate C11 axis domain validation` : `All parsed points satisfy ${mod.defaultAxis.label} (${mod.defaultAxis.unit}) domain rules`}</p>
            </div>
            ${renderSpectrumPlotSvg(lastParsed)}
            ${lastParsed.rejectionReasons.length ? `
              <div class="notice-banner warn" style="margin:.5rem 0;font-size:.82rem">
                <strong>Gate C11 Validation Messages:</strong>
                <ul style="margin:.3rem 0 0;padding-left:1.1rem">${lastParsed.rejectionReasons.map(r => `<li>${esc(r)}</li>`).join('')}</ul>
              </div>
            ` : ''}
            <h3 style="margin:.5rem 0 .35rem">Unfiltered Local Maxima (No Baseline / Smoothing)</h3>
            <div class="kv-list">
              ${lastParsed.localMaxima.map((p, i) => `<div class="kv-row"><span class="kv-label">Peak #${i + 1}</span><span class="kv-val mono">${p.x} ${esc(lastParsed.axis.unit)} (y = ${p.y})</span></div>`).join('') || `<p class="muted" style="font-size:.85rem">No local maxima above 15% span threshold.</p>`}
            </div>
          </div>
        </div>
      `;

      $('as-raw').oninput = e => { state.rawText = e.target.value; render(); };
      $('as-demo').onclick = () => { state.rawText = syntheticDemoData(state.modalityId); render(); ctx.showToast(`Loaded synthetic ${mod.label} demo`); };
      $('as-clear').onclick = () => { state.rawText = ''; render(); };
      $('as-file').onchange = async e => {
        const file = e.target.files?.[0];
        if (!file) return;
        state.rawText = await file.text();
        render();
        ctx.showToast(`Imported ${file.name}`);
      };
    } else if (state.activeTab === 'bands') {
      const filtered = REFERENCE_BANDS.filter(b => state.bandFilter === 'ALL' || b.modalityId === state.bandFilter);
      body.innerHTML = `
        <div class="card">
          <div class="actions" style="justify-content:space-between;flex-wrap:wrap;margin-bottom:.75rem">
            <h3 style="margin:0">Verified Reference Bands (${filtered.length} / ${REFERENCE_BANDS.length})</h3>
            <div class="chip-row" id="as-bf">
              <button type="button" class="chip" data-bf="ALL" aria-pressed="${state.bandFilter === 'ALL'}">All Modalities</button>
              <button type="button" class="chip" data-bf="${state.modalityId}" aria-pressed="${state.bandFilter === state.modalityId}">Selected (${esc(mod.id)})</button>
            </div>
          </div>
          <div class="grid-2">
            ${filtered.map(b => `
              <div class="panel">
                <div style="display:flex;justify-content:space-between;gap:.4rem;margin-bottom:.25rem">
                  <strong>${esc(b.material)} — ${esc(b.featureLabel)}</strong>
                  <span class="tag accent">${esc(b.modalityId)}</span>
                </div>
                <div class="mono" style="font-size:.84rem;font-weight:700;margin-bottom:.3rem">${esc(b.position)}</div>
                <p style="margin:0 0 .3rem;font-size:.84rem">${esc(b.significance)}</p>
                <p class="muted" style="margin:0;font-size:.8rem"><strong>Ambiguity / Limit:</strong> ${esc(b.ambiguityWarning)}</p>
              </div>
            `).join('')}
          </div>
        </div>
      `;
      $('as-bf').querySelectorAll('button[data-bf]').forEach(btn => {
        btn.onclick = () => { state.bandFilter = btn.dataset.bf; render(); };
      });
    } else if (state.activeTab === 'advisor') {
      body.innerHTML = `
        <div class="grid-2">
          ${INSTRUMENT_ADVISOR.map(a => `
            <div class="card">
              <h3 style="margin-top:0">${esc(a.question)}</h3>
              <div class="chip-row" style="margin-bottom:.5rem">${a.primaryModalities.map(m => `<span class="tag accent">${esc(m)}</span>`).join('')}</div>
              <p style="margin:0 0 .35rem;font-size:.86rem"><strong>Rationale:</strong> ${esc(a.rationale)}</p>
              <p class="muted" style="margin:0;font-size:.82rem"><strong>Limitations:</strong> ${esc(a.limitations)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else {
      body.innerHTML = `
        <div class="card">
          <h3 style="margin-top:0">Crystallography Open Database (COD) Reference Models (${COD_STRUCTURE_REFERENCES.length})</h3>
          <p class="muted" style="font-size:.85rem">Crystal structure metadata only — COD CIF models represent ideal crystallographic lattices, never measured XRD scans.</p>
          <div class="grid-2">
            ${COD_STRUCTURE_REFERENCES.map(c => `
              <div class="panel">
                <div style="display:flex;justify-content:space-between;gap:.5rem;margin-bottom:.25rem">
                  <strong>${esc(c.mineral)} (${esc(c.formula)})</strong>
                  <span class="tag">${esc(c.codId)}</span>
                </div>
                <div class="mono muted" style="font-size:.82rem">${esc(c.cellSummary)}</div>
              </div>
            `).join('')}
          </div>
        </div>
      `;
    }
  }

  $('as-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.activeTab = b.dataset.tab; render(); }; });
  $('as-mods').querySelectorAll('button[data-mod]').forEach(b => {
    b.onclick = () => {
      state.modalityId = b.dataset.mod;
      if (/SYNTHETIC DEMO ONLY/i.test(state.rawText) || !state.rawText.trim()) {
        state.rawText = syntheticDemoData(state.modalityId);
      }
      render();
    };
  });
  $('as-copy').onclick = () => {
    const p = lastParsed || parseLocalSpectrum(state.rawText, state.modalityId);
    ctx.copyText(formatSpectroscopyCopyText(p), 'Spectroscopy summary copied');
  };
  $('as-reset').onclick = () => {
    state = { modalityId: 'RAMAN', activeTab: 'importer', rawText: syntheticDemoData('RAMAN'), bandFilter: 'ALL' };
    render();
    ctx.showToast('Spectroscopy companion reset');
  };

  render();
}
