/**
 * MineralAtlas Web — Optics Laboratory UI Suite
 * Exports: mountAbsorptionSpectra, mountUvFluorescence, mountRefractometer
 * Zero stubs; full parity with OpticsLabEngine.kt & optics_lab.json.
 */

import {
  OPTICS_LAB_DATASET,
  REFRACTOMETER_MIN,
  REFRACTOMETER_CONTACT_LIQUID_LIMIT,
  wavelengthToPosition,
  wavelengthToHex,
  filterSpectra,
  filterUvProfiles,
  analyzeRefractometer,
  formatSpectrumCopyText,
  formatRefractometerCopyText,
} from '../engines/optics-lab-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function renderSpectrumSvg(sp, prismScale, targetWl = null) {
  const W = 680, H = 92, padL = 18, padR = 18, barY = 14, barH = 44;
  const barW = W - padL - padR;

  // Build continuous 400..700 nm gradient stops aligned to current scale
  const stops = [];
  for (let wl = 400; wl <= 700; wl += 10) {
    const pos = wavelengthToPosition(wl, prismScale) * 100;
    stops.push(`<stop offset="${pos.toFixed(2)}%" stop-color="${wavelengthToHex(wl)}"/>`);
  }
  const gradId = `spg_${sp.id}_${prismScale ? 'p' : 'd'}_${Math.floor(Math.random() * 1e6)}`;

  // Spectral lines / bands / cutoffs / emissions
  const overlays = sp.features.map(f => {
    const lo = Math.max(400, f.wavelengthNm - f.widthNm / 2);
    const hi = Math.min(700, f.wavelengthNm + f.widthNm / 2);
    const x1 = padL + wavelengthToPosition(lo, prismScale) * barW;
    const x2 = padL + wavelengthToPosition(hi, prismScale) * barW;
    const xMid = padL + wavelengthToPosition(f.wavelengthNm, prismScale) * barW;
    const w = Math.max(f.kind === 'line' || f.kind === 'emission' ? 2.4 : 4, x2 - x1);
    const opacity = f.strength === 'strong' ? 0.92 : f.strength === 'moderate' ? 0.68 : 0.42;

    if (f.kind === 'emission') {
      return `
        <rect x="${(xMid - 1.6).toFixed(1)}" y="${barY}" width="3.2" height="${barH}" fill="#ffffff" opacity="${opacity}"/>
        <line x1="${xMid.toFixed(1)}" y1="${barY - 5}" x2="${xMid.toFixed(1)}" y2="${barY}" stroke="#ff5c5c" stroke-width="1.6"/>
      `;
    }
    if (f.kind === 'cutoff') {
      const isVioletCutoff = f.wavelengthNm < 520;
      const cx = isVioletCutoff ? padL : xMid;
      const cw = isVioletCutoff ? Math.max(0, xMid - padL) : Math.max(0, padL + barW - xMid);
      return `<rect x="${cx.toFixed(1)}" y="${barY}" width="${cw.toFixed(1)}" height="${barH}" fill="#05080b" opacity="${(opacity * 0.85).toFixed(2)}"/>`;
    }
    return `<rect x="${(xMid - w / 2).toFixed(1)}" y="${barY}" width="${w.toFixed(1)}" height="${barH}" fill="#05080b" opacity="${opacity}"/>`;
  }).join('');

  // Wavelength ticks
  const ticks = [400, 450, 500, 550, 600, 650, 700].map(wl => {
    const x = padL + wavelengthToPosition(wl, prismScale) * barW;
    return `
      <line x1="${x.toFixed(1)}" y1="${barY + barH}" x2="${x.toFixed(1)}" y2="${barY + barH + 5}" stroke="currentColor" opacity="0.55" stroke-width="1"/>
      <text x="${x.toFixed(1)}" y="${barY + barH + 19}" text-anchor="middle" fill="currentColor" opacity="0.78" font-size="10.5" font-family="ui-monospace,monospace">${wl}</text>
    `;
  }).join('');

  let marker = '';
  if (targetWl !== null && Number.isFinite(targetWl) && targetWl >= 400 && targetWl <= 700) {
    const mx = padL + wavelengthToPosition(targetWl, prismScale) * barW;
    marker = `
      <line x1="${mx.toFixed(1)}" y1="${barY - 8}" x2="${mx.toFixed(1)}" y2="${barY + barH + 2}" stroke="#22c55e" stroke-width="2" stroke-dasharray="3 2"/>
      <text x="${mx.toFixed(1)}" y="10" text-anchor="middle" fill="#22c55e" font-size="9.5" font-weight="700">${targetWl} nm</text>
    `;
  }

  return `
    <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block" role="img" aria-label="${esc(sp.gemName)} absorption spectrum 400 to 700 nm">
      <defs><linearGradient id="${gradId}" x1="0%" y1="0%" x2="100%" y2="0%">${stops.join('')}</linearGradient></defs>
      <rect x="${padL}" y="${barY}" width="${barW}" height="${barH}" rx="4" fill="url(#${gradId})" stroke="var(--border)" stroke-width="1"/>
      ${overlays}
      ${marker}
      ${ticks}
    </svg>
  `;
}

// ── 1. ABSORPTION SPECTRUM ATLAS (400–700 nm) ───────────────────────────────
export function mountAbsorptionSpectra(container, ctx) {
  let state = {
    query: '',
    targetWl: '',
    tolerance: 8,
    prismScale: true,
    selectedId: OPTICS_LAB_DATASET.spectra[0]?.id || '',
    compareId: 'spec_spinel_red',
  };
  if (!OPTICS_LAB_DATASET.spectra.some(s => s.id === state.compareId)) {
    state.compareId = OPTICS_LAB_DATASET.spectra[1]?.id || '';
  }

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">OPTICS LABORATORY · 30 VERIFIED VISIBLE-LIGHT SPECTRA (400–700 NM)</p>
        <h1>Absorption Spectrum Atlas</h1>
        <p class="muted">Compare Prism (non-linear Cauchy 1/λ² violet spread) vs. Diffraction Grating (linear) spectroscope scales, search by observed line wavelength, and inspect two spectra side by side.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="form-grid">
        <div class="field">
          <label for="sp-q">Search Gemstone, Chromophore or nm</label>
          <input id="sp-q" type="text" placeholder="e.g. ruby, chrome, 694, zircon, alexandrite">
        </div>
        <div class="field">
          <label for="sp-wl">Wavelength Line Finder (400–700 nm)</label>
          <input id="sp-wl" type="number" min="400" max="700" step="1" placeholder="e.g. 694 or 415">
        </div>
        <div class="field">
          <label for="sp-tol">Tolerance (± nm)</label>
          <input id="sp-tol" type="number" min="1" max="30" step="1" value="8">
        </div>
        <div class="field">
          <label for="sp-compare">Compare Second Spectrum</label>
          <select id="sp-compare">
            <option value="">— Single spectrum view —</option>
            ${OPTICS_LAB_DATASET.spectra.map(s => `<option value="${esc(s.id)}">${esc(s.gemName)}</option>`).join('')}
          </select>
        </div>
      </div>
      <div class="actions" style="margin-top:.85rem;justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" role="group" aria-label="Spectroscope scale">
          <button type="button" class="chip" id="sp-scale-prism" aria-pressed="true">Prism Scale (Non-Linear 1/λ²)</button>
          <button type="button" class="chip" id="sp-scale-diff" aria-pressed="false">Diffraction Grating (Linear)</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="sp-copy">Copy Spectrum</button>
          <button type="button" class="btn" id="sp-reset">Reset</button>
        </div>
      </div>
    </div>

    <div class="card" id="sp-stage" style="margin-bottom:1rem"></div>

    <div class="card">
      <div class="actions" style="justify-content:space-between;margin-bottom:.6rem">
        <h3 style="margin:0" id="sp-count">Spectra (30)</h3>
        <span class="muted" style="font-size:.82rem">Click any card to load onto the spectroscope stage</span>
      </div>
      <div id="sp-list" class="grid-2"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  $('sp-compare').value = state.compareId;

  function render() {
    const wlVal = state.targetWl !== '' && Number.isFinite(Number(state.targetWl)) ? Number(state.targetWl) : null;
    const matches = filterSpectra(state.query, wlVal, state.tolerance);
    if (!matches.some(s => s.id === state.selectedId) && matches.length) {
      state.selectedId = matches[0].id;
    }
    const primary = OPTICS_LAB_DATASET.spectra.find(s => s.id === state.selectedId) || matches[0] || null;
    const secondary = state.compareId ? OPTICS_LAB_DATASET.spectra.find(s => s.id === state.compareId) : null;

    $('sp-scale-prism').setAttribute('aria-pressed', String(state.prismScale));
    $('sp-scale-diff').setAttribute('aria-pressed', String(!state.prismScale));

    const stage = $('sp-stage');
    if (!primary) {
      stage.innerHTML = `<p class="muted">No spectra match your current query or wavelength filter. Try widening tolerance or resetting filters.</p>`;
    } else {
      const renderBlock = (sp, label) => `
        <div style="margin-bottom:${secondary ? '1rem' : '0'}">
          <div class="actions" style="justify-content:space-between;margin-bottom:.3rem;flex-wrap:wrap">
            <div>
              <span class="badge">${esc(label)}</span>
              <strong style="margin-left:.45rem;font-size:1.05rem">${esc(sp.gemName)}</strong>
            </div>
            <span class="muted" style="font-size:.84rem">Chromophore: <strong>${esc(sp.chromophore)}</strong></span>
          </div>
          ${renderSpectrumSvg(sp, state.prismScale, wlVal)}
          <p style="margin:.45rem 0 .25rem;font-size:.9rem">${esc(sp.diagnosticSummary)}</p>
          <p class="muted" style="margin:0 0 .45rem;font-size:.82rem"><strong>Bench Note:</strong> ${esc(sp.keyBenchNote)}</p>
          <div class="chip-row">
            ${sp.features.map(f => `<span class="badge">${f.wavelengthNm} nm · ${esc(f.strength)} ${esc(f.kind)}${f.widthNm > 3 ? ` (${f.widthNm} nm)` : ''}</span>`).join('')}
          </div>
        </div>
      `;
      stage.innerHTML = renderBlock(primary, 'Primary') + (secondary && secondary.id !== primary.id ? `<hr style="border:0;border-top:1px solid var(--border);margin:.9rem 0">${renderBlock(secondary, 'Comparison')}` : '');
    }

    $('sp-count').textContent = `Matching Spectra (${matches.length} / ${OPTICS_LAB_DATASET.spectra.length})`;
    $('sp-list').innerHTML = matches.map(sp => `
      <button type="button" class="panel" data-sid="${esc(sp.id)}" style="text-align:left;cursor:pointer;border:1px solid ${sp.id === state.selectedId ? 'var(--accent)' : 'var(--border)'};background:var(--surface-2);color:var(--text);padding:.75rem;border-radius:var(--radius)">
        <div style="display:flex;justify-content:space-between;gap:.5rem;align-items:baseline;margin-bottom:.25rem">
          <strong>${esc(sp.gemName)}</strong>
          <span class="badge">${sp.features.length} lines</span>
        </div>
        <div class="muted" style="font-size:.8rem;margin-bottom:.35rem">${esc(sp.chromophore)}</div>
        <div style="font-size:.82rem;opacity:.9">${esc(sp.diagnosticSummary.slice(0, 130))}${sp.diagnosticSummary.length > 130 ? '…' : ''}</div>
      </button>
    `).join('') || `<p class="muted">No matching spectra.</p>`;

    $('sp-list').querySelectorAll('button[data-sid]').forEach(btn => {
      btn.onclick = () => { state.selectedId = btn.dataset.sid; render(); };
    });
  }

  $('sp-q').oninput = e => { state.query = e.target.value; render(); };
  $('sp-wl').oninput = e => { state.targetWl = e.target.value; render(); };
  $('sp-tol').oninput = e => { state.tolerance = Math.max(1, Number(e.target.value) || 8); render(); };
  $('sp-compare').onchange = e => { state.compareId = e.target.value; render(); };
  $('sp-scale-prism').onclick = () => { state.prismScale = true; render(); };
  $('sp-scale-diff').onclick = () => { state.prismScale = false; render(); };
  $('sp-copy').onclick = () => {
    const primary = OPTICS_LAB_DATASET.spectra.find(s => s.id === state.selectedId);
    if (!primary) return;
    const secondary = state.compareId ? OPTICS_LAB_DATASET.spectra.find(s => s.id === state.compareId) : null;
    const text = formatSpectrumCopyText(primary) + (secondary && secondary.id !== primary.id ? '\n\n--- COMPARISON ---\n' + formatSpectrumCopyText(secondary) : '');
    ctx.copyText(text, 'Spectrum copied');
  };
  $('sp-reset').onclick = () => {
    state = { query: '', targetWl: '', tolerance: 8, prismScale: true, selectedId: OPTICS_LAB_DATASET.spectra[0]?.id || '', compareId: 'spec_spinel_red' };
    $('sp-q').value = '';
    $('sp-wl').value = '';
    $('sp-tol').value = '8';
    $('sp-compare').value = state.compareId;
    render();
    ctx.showToast('Spectrum atlas reset');
  };

  render();
}

// ── 2. UV FLUORESCENCE ATLAS (LWUV 365 / SWUV 254) ──────────────────────────
export function mountUvFluorescence(container, ctx) {
  const colorTags = ['All', ...new Set(OPTICS_LAB_DATASET.uvProfiles.map(u => u.colorTag).filter(Boolean))];
  const categories = ['All', ...new Set(OPTICS_LAB_DATASET.uvProfiles.map(u => u.category).filter(Boolean))];
  let state = { query: '', colorFilter: 'All', categoryFilter: 'All', chalkyOnly: false, phosphorescentOnly: false };

  const swatchForTag = tag => ({
    red: '#ef4444', blue: '#3b82f6', yellow: '#eab308', green: '#22c55e',
    orange: '#f97316', violet: '#a855f7', white: '#e2e8f0', inert: '#64748b',
  }[String(tag || '').toLowerCase()] || '#10b981');

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">OPTICS LABORATORY · 32 DIAGNOSTIC LUMINESCENCE PROFILES</p>
        <h1>UV Fluorescence Atlas (LWUV 365 / SWUV 254)</h1>
        <p class="muted">Compare long-wave (365 nm) and short-wave (254 nm) fluorescence, chalkiness, and phosphorescence across natural, synthetic, and treated gemstones. Always use UV-protective eyewear with 254 nm SWUV.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="form-grid">
        <div class="field">
          <label for="uv-q">Search Gemstone, Reaction or Diagnostic Clue</label>
          <input id="uv-q" type="text" placeholder="e.g. ruby, diamond, benitoite, synthetic, chalky">
        </div>
        <div class="field">
          <label for="uv-cat">Category</label>
          <select id="uv-cat">${categories.map(c => `<option value="${esc(c)}">${esc(c)}</option>`).join('')}</select>
        </div>
      </div>
      <div class="chip-row" id="uv-colors" style="margin-top:.7rem">
        ${colorTags.map(c => `<button type="button" class="chip" data-col="${esc(c)}" aria-pressed="${c === 'All'}">${esc(c)}</button>`).join('')}
      </div>
      <div class="actions" style="margin-top:.75rem;justify-content:space-between;flex-wrap:wrap">
        <div class="actions">
          <label style="display:inline-flex;align-items:center;gap:.4rem;font-size:.86rem;cursor:pointer">
            <input type="checkbox" id="uv-chalky"> Chalky Only
          </label>
          <label style="display:inline-flex;align-items:center;gap:.4rem;font-size:.86rem;cursor:pointer">
            <input type="checkbox" id="uv-phos"> Phosphorescent Only
          </label>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="uv-copy">Copy Filtered List</button>
          <button type="button" class="btn" id="uv-reset">Reset</button>
        </div>
      </div>
    </div>

    <div class="card">
      <h3 id="uv-count" style="margin-top:0">Profiles (32)</h3>
      <div id="uv-grid" class="grid-2"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    const list = filterUvProfiles(state);
    $('uv-count').textContent = `Diagnostic UV Profiles (${list.length} / ${OPTICS_LAB_DATASET.uvProfiles.length})`;
    $('uv-colors').querySelectorAll('button[data-col]').forEach(b => {
      b.setAttribute('aria-pressed', String(b.dataset.col === state.colorFilter));
    });

    $('uv-grid').innerHTML = list.map(u => `
      <div class="panel" style="border-left:4px solid ${swatchForTag(u.colorTag)}">
        <div style="display:flex;justify-content:space-between;gap:.5rem;align-items:baseline;margin-bottom:.3rem">
          <strong>${esc(u.gem)}</strong>
          <span class="badge">${esc(u.colorTag)}</span>
        </div>
        <div class="muted" style="font-size:.78rem;margin-bottom:.4rem">${esc(u.category)}${u.chalky ? ' · Chalky' : ''}</div>
        <div style="font-size:.85rem;display:grid;gap:.2rem;margin-bottom:.45rem">
          <div><strong>LWUV 365 nm:</strong> ${esc(u.lwuv)}</div>
          <div><strong>SWUV 254 nm:</strong> ${esc(u.swuv)}</div>
          <div><strong>Phosphorescence:</strong> ${esc(u.phosphorescence)}</div>
        </div>
        <div class="muted" style="font-size:.81rem">${esc(u.diagnosticNote)}</div>
      </div>
    `).join('') || `<p class="muted">No UV profiles match the active filters.</p>`;
  }

  $('uv-q').oninput = e => { state.query = e.target.value; render(); };
  $('uv-cat').onchange = e => { state.categoryFilter = e.target.value; render(); };
  $('uv-chalky').onchange = e => { state.chalkyOnly = e.target.checked; render(); };
  $('uv-phos').onchange = e => { state.phosphorescentOnly = e.target.checked; render(); };
  $('uv-colors').querySelectorAll('button[data-col]').forEach(b => {
    b.onclick = () => { state.colorFilter = b.dataset.col; render(); };
  });
  $('uv-copy').onclick = () => {
    const list = filterUvProfiles(state);
    const txt = [
      `MineralAtlas UV Fluorescence Reference (${list.length} profiles)`,
      ...list.map(u => `• ${u.gem} [${u.category}] — LWUV: ${u.lwuv} | SWUV: ${u.swuv} | Phos: ${u.phosphorescence} | Note: ${u.diagnosticNote}`),
    ].join('\n');
    ctx.copyText(txt, 'UV profiles copied');
  };
  $('uv-reset').onclick = () => {
    state = { query: '', colorFilter: 'All', categoryFilter: 'All', chalkyOnly: false, phosphorescentOnly: false };
    $('uv-q').value = '';
    $('uv-cat').value = 'All';
    $('uv-chalky').checked = false;
    $('uv-phos').checked = false;
    render();
    ctx.showToast('UV filters reset');
  };

  render();
}

// ── 3. INTERACTIVE GEMOLOGICAL REFRACTOMETER ────────────────────────────────
export function mountRefractometer(container, ctx) {
  let state = {
    nA: 1.762,
    nB: 1.770,
    motion: 'one_const_one_moves_high',
    spotMode: false,
    polarizerDeg: 0,
  };

  const MOTIONS = [
    ['single_constant', 'Single Constant Shadow Edge (SR / Isotropic)'],
    ['one_const_one_moves_high', 'High Edge Constant, Low Moves (Uniaxial −)'],
    ['one_const_one_moves_low', 'Low Edge Constant, High Moves (Uniaxial +)'],
    ['both_move', 'Both Shadow Edges Move (Biaxial)'],
    ['spot', 'Spot Reading (Cabochon / Curved, ±0.02)'],
    ['otl', 'Over-The-Limit (OTL ≥ 1.81)'],
  ];

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">OPTICS LABORATORY · 1.30–1.81 HEMICYLINDER &amp; 91-GEM MATCHER</p>
        <h1>Interactive Gemological Refractometer</h1>
        <p class="muted">Enter shadow-edge readings and rotation behavior to determine optic character (SR / Uniaxial ± / Biaxial / Spot / OTL), birefringence (DR), and candidate gemstones.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.75rem">
          <label for="rf-preset">Quick Gemstone Presets</label>
          <select id="rf-preset">
            <option value="">— Select preset reading —</option>
            ${OPTICS_LAB_DATASET.refractometerPresets.map(p => `<option value="${esc(p.id)}">${esc(p.label)} (${p.nLow.toFixed(3)}–${p.nHigh.toFixed(3)})</option>`).join('')}
          </select>
        </div>

        <div class="form-grid">
          <div class="field">
            <label for="rf-a">Shadow Edge A (1.300–1.810)</label>
            <input id="rf-a" type="number" min="${REFRACTOMETER_MIN}" max="${REFRACTOMETER_CONTACT_LIQUID_LIMIT}" step="0.001" value="1.762">
          </div>
          <div class="field">
            <label for="rf-b">Shadow Edge B (1.300–1.810)</label>
            <input id="rf-b" type="number" min="${REFRACTOMETER_MIN}" max="${REFRACTOMETER_CONTACT_LIQUID_LIMIT}" step="0.001" value="1.770">
          </div>
          <div class="field" style="grid-column:1/-1">
            <label for="rf-motion">360° Rotation Shadow-Edge Motion</label>
            <select id="rf-motion">
              ${MOTIONS.map(([v, lbl]) => `<option value="${v}">${esc(lbl)}</option>`).join('')}
            </select>
          </div>
        </div>

        <div class="actions" style="margin-top:.85rem;justify-content:space-between;flex-wrap:wrap">
          <div class="chip-row">
            <button type="button" class="chip" id="rf-pol-0" aria-pressed="true">Polarizer 0° (n_low)</button>
            <button type="button" class="chip" id="rf-pol-90" aria-pressed="false">Polarizer 90° (n_high)</button>
          </div>
          <label style="display:inline-flex;align-items:center;gap:.4rem;font-size:.86rem;cursor:pointer">
            <input type="checkbox" id="rf-spot"> Spot Reading Mode
          </label>
        </div>

        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="rf-copy">Copy Analysis</button>
          <button type="button" class="btn" id="rf-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="rf-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  $('rf-motion').value = state.motion;

  function renderScaleSvg(res) {
    const W = 540, H = 104, pad = 22, barY = 26, barH = 38;
    const span = REFRACTOMETER_CONTACT_LIQUID_LIMIT - REFRACTOMETER_MIN;
    const xOf = ri => pad + ((ri - REFRACTOMETER_MIN) / span) * (W - 2 * pad);
    const xLow = xOf(res.nLow);
    const xHigh = xOf(res.nHigh);
    const activeX = state.polarizerDeg === 0 ? xLow : xHigh;

    const ticks = [1.30, 1.40, 1.50, 1.60, 1.70, 1.80].map(v => {
      const x = xOf(v);
      return `
        <line x1="${x.toFixed(1)}" y1="${barY + barH}" x2="${x.toFixed(1)}" y2="${barY + barH + 6}" stroke="currentColor" opacity="0.6"/>
        <text x="${x.toFixed(1)}" y="${barY + barH + 20}" text-anchor="middle" fill="currentColor" opacity="0.8" font-size="11" font-family="ui-monospace,monospace">${v.toFixed(2)}</text>
      `;
    }).join('');

    return `
      <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.5rem 0 .7rem" role="img" aria-label="Refractometer scale 1.30 to 1.81">
        <rect x="${pad}" y="${barY}" width="${W - 2 * pad}" height="${barH}" rx="4" fill="#d9f99d" opacity="0.18" stroke="var(--border)"/>
        <rect x="${pad}" y="${barY}" width="${Math.max(0, activeX - pad).toFixed(1)}" height="${barH}" rx="4" fill="#0f172a" opacity="0.62"/>
        <line x1="${xLow.toFixed(1)}" y1="${barY - 5}" x2="${xLow.toFixed(1)}" y2="${barY + barH + 4}" stroke="#10b981" stroke-width="2.4"/>
        <line x1="${xHigh.toFixed(1)}" y1="${barY - 5}" x2="${xHigh.toFixed(1)}" y2="${barY + barH + 4}" stroke="#f59e0b" stroke-width="2.4"/>
        <text x="${xLow.toFixed(1)}" y="${barY - 9}" text-anchor="middle" fill="#10b981" font-size="10" font-weight="700">${res.nLow.toFixed(3)}</text>
        ${Math.abs(xHigh - xLow) > 26 ? `<text x="${xHigh.toFixed(1)}" y="${barY - 9}" text-anchor="middle" fill="#f59e0b" font-size="10" font-weight="700">${res.nHigh.toFixed(3)}</text>` : ''}
        ${ticks}
      </svg>
    `;
  }

  let lastAnalysis = null;

  function render() {
    $('rf-pol-0').setAttribute('aria-pressed', String(state.polarizerDeg === 0));
    $('rf-pol-90').setAttribute('aria-pressed', String(state.polarizerDeg === 90));
    lastAnalysis = analyzeRefractometer(state.nA, state.nB, state.motion, state.spotMode);
    if (!lastAnalysis) {
      $('rf-output').innerHTML = `<p class="muted">Enter valid numeric shadow-edge readings between 1.300 and 1.810.</p>`;
      return;
    }

    $('rf-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">OPTIC DETERMINATION</p>
        <div class="metric-value" style="font-size:clamp(1.2rem,2.2vw,1.55rem)">${esc(lastAnalysis.opticDetermination)}</div>
        <p class="metric-sub">${esc(lastAnalysis.opticSignExplanation)}</p>
      </div>
      ${renderScaleSvg(lastAnalysis)}
      <div class="kv-list" style="margin-bottom:.75rem">
        <div class="kv-row"><span class="kv-label">Low Shadow Edge</span><span class="kv-val">${lastAnalysis.nLow.toFixed(3)}</span></div>
        <div class="kv-row"><span class="kv-label">High Shadow Edge</span><span class="kv-val">${lastAnalysis.nHigh.toFixed(3)}</span></div>
        <div class="kv-row"><span class="kv-label">Birefringence (DR)</span><span class="kv-val">${lastAnalysis.birefringence.toFixed(3)}</span></div>
        <div class="kv-row"><span class="kv-label">Polarizer View</span><span class="kv-val">${state.polarizerDeg}° (${state.polarizerDeg === 0 ? 'Low edge' : 'High edge'})</span></div>
      </div>
      <h3 style="margin:.4rem 0 .45rem">Candidate Gemstone Matches (${lastAnalysis.matchingGems.length})</h3>
      <div style="display:grid;gap:.4rem;max-height:260px;overflow:auto">
        ${lastAnalysis.matchingGems.map(g => `
          <div class="panel" style="padding:.5rem .65rem;display:flex;justify-content:space-between;gap:.5rem;align-items:center">
            <div>
              <strong>${esc(g.name)}</strong>
              <div class="muted" style="font-size:.78rem">${esc(g.species)} · SG ${g.sgMin.toFixed(2)}–${g.sgMax.toFixed(2)}</div>
            </div>
            <div style="text-align:right;font-family:ui-monospace,monospace;font-size:.82rem">
              <div>${g.riMin.toFixed(3)}–${g.riMax.toFixed(3)}</div>
              <span class="badge">${esc(g.opticCharacter)}</span>
            </div>
          </div>
        `).join('') || `<p class="muted">No catalog gemstones fall within tolerance for this reading and optic character.</p>`}
      </div>
    `;
  }

  $('rf-preset').onchange = e => {
    const p = OPTICS_LAB_DATASET.refractometerPresets.find(x => x.id === e.target.value);
    if (!p) return;
    state.nA = p.nLow;
    state.nB = p.nHigh;
    state.motion = p.motion;
    state.spotMode = !!p.spotMode;
    $('rf-a').value = p.nLow.toFixed(3);
    $('rf-b').value = p.nHigh.toFixed(3);
    $('rf-motion').value = p.motion;
    $('rf-spot').checked = state.spotMode;
    render();
    ctx.showToast(`Loaded ${p.label}`);
  };
  $('rf-a').oninput = e => { state.nA = Number(e.target.value); render(); };
  $('rf-b').oninput = e => { state.nB = Number(e.target.value); render(); };
  $('rf-motion').onchange = e => { state.motion = e.target.value; if (state.motion === 'spot') { state.spotMode = true; $('rf-spot').checked = true; } render(); };
  $('rf-spot').onchange = e => { state.spotMode = e.target.checked; render(); };
  $('rf-pol-0').onclick = () => { state.polarizerDeg = 0; render(); };
  $('rf-pol-90').onclick = () => { state.polarizerDeg = 90; render(); };
  $('rf-copy').onclick = () => { if (lastAnalysis) ctx.copyText(formatRefractometerCopyText(lastAnalysis), 'Refractometer analysis copied'); };
  $('rf-reset').onclick = () => {
    state = { nA: 1.762, nB: 1.770, motion: 'one_const_one_moves_high', spotMode: false, polarizerDeg: 0 };
    $('rf-preset').value = '';
    $('rf-a').value = '1.762';
    $('rf-b').value = '1.770';
    $('rf-motion').value = state.motion;
    $('rf-spot').checked = false;
    render();
    ctx.showToast('Refractometer reset');
  };

  render();
}
