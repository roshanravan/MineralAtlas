import {
  COLORED_STONE_HUES_31,
  TONE_LABELS,
  CUT_SHAPES,
  RI_PRESETS,
  saturationDescriptor,
  educationalHtsToOkLch,
  okLchToXyzD65,
  xyzToLab,
  xyzD65ToDisplayRgb,
  deltaE2000,
  munsellNeutralGray,
  renderFacetCut,
} from '../engines/color-engine.js';

function detectDisplayGamut() {
  const screenP3 = Boolean(window.matchMedia && window.matchMedia('(color-gamut: p3)').matches);
  const cssP3 = Boolean(window.CSS && CSS.supports && CSS.supports('color', 'color(display-p3 1 0.5 0)'));
  let canvasP3 = false;
  try {
    const test = document.createElement('canvas');
    const c = test.getContext('2d', { colorSpace: 'display-p3' });
    canvasP3 = Boolean(c && c.getContextAttributes && c.getContextAttributes().colorSpace === 'display-p3');
  } catch {}
  return { screenP3, cssP3, canvasP3, activeP3: screenP3 && canvasP3 };
}

export function mount(container, ctx) {
  const gamut = detectDisplayGamut();

  const state = {
    hueId: 15, // G - Green (matching Android ColorLab default!)
    tone: 5,
    saturation: 5,
    shapeCode: 'OVAL',
    surroundValue: 6.0, // ASTM D1535 Munsell N6 neutral default
    ri: 1.770,
    windowing: 0,
    extinction: 15,
    pins: [], // up to 2 pinned swatches for direct A vs B CIEDE2000 comparison
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Colorimetry · CIE 15:2018 · OKLCH · CIEDE2000</p>
        <h1>Perceptual ColorLab (Preview)</h1>
        <p class="muted">31 GIA-aligned hue sectors, Tone 0–10, Saturation 1–6, ASTM D1535 neutral viewing surround, and watertight 7-cut procedural facet optics.</p>
      </div>
      <div class="actions">
        <span class="tag ${gamut.activeP3 ? 'ok' : 'warn'}" id="cl-gamut-badge" title="Runtime browser color-space check">
          ${gamut.activeP3 ? 'Surface: Display P3 Active' : 'Surface: sRGB (P3 Computed in Telemetry)'}
        </span>
      </div>
    </div>

    <div class="notice-banner" role="note">
      <strong>Educational Simulation:</strong> Uncalibrated displays cannot determine official gemstone grades or replace physical master stones under calibrated D65 lighting.
    </div>

    <div class="grid-2">
      <div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.6rem">
            <div>
              <h2 id="cl-notation" style="margin:0">G 5/5 · Green</h2>
              <p id="cl-subdesc" class="muted" style="margin:.15rem 0 0;font-size:.88rem"></p>
            </div>
            <span class="tag" id="cl-srgb-flag"></span>
          </div>

          <div class="gem-stage" id="cl-stage">
            <div class="gem-canvas-wrap">
              <canvas id="cl-canvas" width="560" height="560" aria-label="Procedural faceted gemstone preview"></canvas>
            </div>
            <div class="chip-row" aria-label="Neutral viewing surround (ASTM D1535)">
              <button type="button" class="chip" data-surround="6" aria-pressed="true">Munsell N6 (Neutral)</button>
              <button type="button" class="chip" data-surround="5" aria-pressed="false">Munsell N5 (Mid-Dark)</button>
              <button type="button" class="chip" data-surround="7" aria-pressed="false">Munsell N7 (Light)</button>
            </div>
          </div>

          <div class="telemetry-box" id="cl-telemetry" style="margin-top:.85rem"></div>

          <div class="actions" style="margin-top:.85rem">
            <button type="button" class="btn primary" id="cl-pin-btn">Pin Swatch (0/2)</button>
            <button type="button" class="btn" id="cl-copy-summary">Copy Summary</button>
            <button type="button" class="btn" id="cl-copy-full">Copy Full Telemetry</button>
          </div>
        </div>

        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.35rem">
            <h3 style="margin:0">Pinned Swatches &amp; CIEDE2000 (ΔE00) Comparison</h3>
            <button type="button" class="btn-sm" id="cl-clear-pins">Clear Pins</button>
          </div>
          <div id="cl-pins"></div>
        </div>
      </div>

      <div>
        <div class="card">
          <h3>Hue Sector (31 GIA-Aligned Hues)</h3>
          <div class="hue-grid" id="cl-hue-grid"></div>

          <div class="form-grid" style="margin-top:.9rem">
            <div class="field">
              <label for="cl-tone">Tone (0 Colorless – 10 Black): <strong id="cl-tone-val">5 · Medium</strong></label>
              <input id="cl-tone" type="range" min="0" max="10" step="1" value="${state.tone}">
            </div>
            <div class="field">
              <label for="cl-sat">Saturation (1–6): <strong id="cl-sat-val">5 · Strong</strong></label>
              <input id="cl-sat" type="range" min="1" max="6" step="1" value="${state.saturation}">
            </div>
          </div>
        </div>

        <div class="card">
          <h3>Procedural Cut Shape &amp; Cut Optics Simulator</h3>
          <div class="chip-row" id="cl-shape-row" style="margin-bottom:.85rem">
            ${CUT_SHAPES.map(s => `<button type="button" class="chip" data-shape="${s.code}" aria-pressed="${s.code === state.shapeCode}">${s.label}</button>`).join('')}
          </div>

          <div class="field" style="margin-bottom:.75rem">
            <label>Refractive Index Preset (Fresnel &amp; Critical Angle θc)</label>
            <div class="chip-row" id="cl-ri-row">
              ${RI_PRESETS.map(p => `<button type="button" class="chip" data-ri="${p.ri}" aria-pressed="${p.ri === state.ri}">${p.label}</button>`).join('')}
            </div>
          </div>

          <div class="form-grid">
            <div class="field">
              <label for="cl-window">Windowing: <strong id="cl-window-val">0%</strong></label>
              <input id="cl-window" type="range" min="0" max="60" step="5" value="${state.windowing}">
            </div>
            <div class="field">
              <label for="cl-extinct">Extinction: <strong id="cl-extinct-val">15%</strong></label>
              <input id="cl-extinct" type="range" min="0" max="60" step="5" value="${state.extinction}">
            </div>
          </div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  const canvas = $('cl-canvas');
  const ctx2d = (gamut.canvasP3
    ? canvas.getContext('2d', { colorSpace: 'display-p3' })
    : canvas.getContext('2d')) || canvas.getContext('2d');

  // Build 31-hue selector grid once with real perceptual dot swatches
  const hueGrid = $('cl-hue-grid');
  hueGrid.innerHTML = COLORED_STONE_HUES_31.map(h => {
    const lch = educationalHtsToOkLch(h.id, 5, 5);
    const rgb = xyzD65ToDisplayRgb(okLchToXyzD65(lch));
    return `<button type="button" class="hue-btn" data-hue="${h.id}" title="${h.name}"><span class="hue-dot" style="background:${rgb.cssColor(gamut.cssP3)}"></span><span>${h.abbr}</span></button>`;
  }).join('');

  let currentSnapshot = null;

  function drawGem(renderResult) {
    const W = canvas.width;
    const H = canvas.height;
    const cx = W / 2;
    const cy = H / 2;
    const scale = Math.min(W, H) * 0.44;
    const bgCss = renderResult.surroundRgb.cssColor(gamut.activeP3);

    ctx2d.clearRect(0, 0, W, H);
    ctx2d.fillStyle = bgCss;
    ctx2d.fillRect(0, 0, W, H);

    for (const f of renderResult.facets) {
      const verts = f.poly.verts;
      if (verts.length < 3) continue;
      ctx2d.beginPath();
      ctx2d.moveTo(cx + verts[0][0] * scale, cy + verts[0][1] * scale);
      for (let i = 1; i < verts.length; i++) {
        ctx2d.lineTo(cx + verts[i][0] * scale, cy + verts[i][1] * scale);
      }
      ctx2d.closePath();

      const fill = f.rgb.cssColor(gamut.activeP3);
      ctx2d.fillStyle = fill;
      ctx2d.fill();
      // Same-hue hairline closes sub-pixel seam gaps cleanly
      ctx2d.strokeStyle = fill;
      ctx2d.lineWidth = 1.4;
      ctx2d.stroke();

      if (renderResult.shapeCode !== 'CABOCHON') {
        ctx2d.strokeStyle = f.okLch.l > 0.55 ? 'rgba(0,0,0,0.22)' : 'rgba(255,255,255,0.14)';
        ctx2d.lineWidth = 1.1;
        ctx2d.stroke();
      }
    }
  }

  function renderPins(curLab) {
    const host = $('cl-pins');
    $('cl-pin-btn').textContent = `Pin Swatch (${state.pins.length}/2)`;

    if (!state.pins.length) {
      host.innerHTML = `<p class="muted" style="font-size:.86rem;margin:.35rem 0 0">Pin up to two swatches (Swatch A and Swatch B) to inspect exact pairwise <strong>CIEDE2000 (ΔE00)</strong>, ΔL*, and ΔC* differences.</p>`;
      return;
    }

    let pairBanner = '';
    if (state.pins.length === 2) {
      const a = state.pins[0];
      const b = state.pins[1];
      const abDe = deltaE2000(a.lab, b.lab);
      const dL = b.lab.l - a.lab.l;
      const dC = b.lab.c - a.lab.c;
      pairBanner = `
        <div class="metric-hero" style="margin:.4rem 0 .75rem">
          <div class="eyebrow">Pairwise CIEDE2000 (Swatch A vs. Swatch B)</div>
          <div class="metric-value mono">ΔE00 = ${abDe.toFixed(2)}</div>
          <div class="metric-sub mono">ΔL* ${dL >= 0 ? '+' : ''}${dL.toFixed(1)} · ΔC* ${dC >= 0 ? '+' : ''}${dC.toFixed(1)} · ${a.shortCode} vs ${b.shortCode}</div>
        </div>
      `;
    }

    const cards = state.pins.map((p, idx) => {
      const label = idx === 0 ? 'Swatch A' : 'Swatch B';
      const vsCurrent = deltaE2000(curLab, p.lab);
      return `
        <div class="pin-card">
          <div class="pin-swatch" style="background:${p.cssSwatch}"></div>
          <strong>${label} · ${p.shortCode}</strong>
          <div class="muted" style="font-size:.8rem">${p.hueName} · ${p.hex}</div>
          <div class="mono" style="font-size:.8rem;margin-top:.3rem">L* ${p.lab.l.toFixed(1)} · a* ${p.lab.a.toFixed(1)} · b* ${p.lab.b.toFixed(1)}</div>
          <div class="mono" style="font-size:.82rem;color:var(--accent);margin-top:.25rem">vs Current: ΔE00 = ${vsCurrent.toFixed(2)}</div>
        </div>
      `;
    }).join('');

    host.innerHTML = `${pairBanner}<div class="pin-grid">${cards}</div>`;
  }

  function render() {
    const hDef = COLORED_STONE_HUES_31.find(h => h.id === state.hueId) || COLORED_STONE_HUES_31[14];
    const satDesc = saturationDescriptor(state.saturation, hDef.isWarm);
    const toneDesc = TONE_LABELS[state.tone];

    const bodyOkLch = educationalHtsToOkLch(state.hueId, state.tone, state.saturation);
    const xyz = okLchToXyzD65(bodyOkLch);
    const lab = xyzToLab(xyz);
    const rgb = xyzD65ToDisplayRgb(xyz);
    const renderResult = renderFacetCut(bodyOkLch, state.shapeCode, state.ri, state.windowing, state.extinction, state.surroundValue);

    $('cl-notation').textContent = `${hDef.abbr} ${state.tone}/${state.saturation} · ${hDef.name}`;
    $('cl-subdesc').textContent = `${toneDesc} · ${satDesc} (${hDef.isWarm ? 'Warm' : 'Cool'} family)`;
    $('cl-tone-val').textContent = `${state.tone} · ${toneDesc}`;
    $('cl-sat-val').textContent = `${state.saturation} · ${satDesc}`;
    $('cl-window-val').textContent = `${state.windowing}%`;
    $('cl-extinct-val').textContent = `${state.extinction}%`;

    const srgbFlag = $('cl-srgb-flag');
    if (rgb.isInSrgbGamut) {
      srgbFlag.className = 'tag ok';
      srgbFlag.textContent = 'Within sRGB Gamut';
    } else if (rgb.isInDisplayP3Gamut) {
      srgbFlag.className = 'tag accent';
      srgbFlag.textContent = `Display P3 · Exceeds sRGB (ΔE00 ${rgb.gamutDeltaE00.toFixed(1)})`;
    } else {
      srgbFlag.className = 'tag warn';
      srgbFlag.textContent = `Wide Gamut · Clamped (ΔE00 ${rgb.gamutDeltaE00.toFixed(1)})`;
    }

    const stageBg = munsellNeutralGray(state.surroundValue).hex;
    $('cl-stage').style.background = stageBg;

    drawGem(renderResult);

    const phys = renderResult.physics;
    const telemetry = [
      `Notation: ${hDef.abbr} ${state.tone}/${state.saturation} (${hDef.name}, ${toneDesc}, ${satDesc})`,
      `CIE L*a*b* (D65): L* ${lab.l.toFixed(1)} · a* ${lab.a >= 0 ? '+' : ''}${lab.a.toFixed(1)} · b* ${lab.b >= 0 ? '+' : ''}${lab.b.toFixed(1)} · C* ${lab.c.toFixed(1)} · h° ${lab.h.toFixed(1)}°`,
      `OKLCH: L ${bodyOkLch.l.toFixed(3)} · C ${bodyOkLch.c.toFixed(3)} · h ${bodyOkLch.hDeg.toFixed(1)}° · sRGB ${rgb.hex}`,
      `Display P3 (0–1): (${rgb.p3R.toFixed(3)}, ${rgb.p3G.toFixed(3)}, ${rgb.p3B.toFixed(3)}) · Gamut: ${rgb.isInSrgbGamut ? 'sRGB' : rgb.isInDisplayP3Gamut ? `P3 (sRGB ΔE00 ${rgb.gamutDeltaE00.toFixed(2)})` : 'Out of P3'}`,
      `Optical Surface (RI ${phys.ri.toFixed(3)}): Light Return ~${renderResult.lightReturnPct}% · Window ${renderResult.windowingPct}% · Extinction ${renderResult.extinctionPct}% · θc ${phys.criticalAngleDeg.toFixed(1)}° · R0 ${(phys.normalFresnelReflectance * 100).toFixed(1)}%`,
      `Surround: ASTM D1535 Munsell N${state.surroundValue} · Browser Surface: ${gamut.activeP3 ? 'Display P3' : 'sRGB'}`,
    ].join('\n');
    $('cl-telemetry').textContent = telemetry;

    // Update active state on buttons
    hueGrid.querySelectorAll('.hue-btn').forEach(b => b.classList.toggle('is-active', Number(b.dataset.hue) === state.hueId));
    container.querySelectorAll('[data-surround]').forEach(b => b.setAttribute('aria-pressed', String(Number(b.dataset.surround) === state.surroundValue)));
    container.querySelectorAll('[data-shape]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.shape === state.shapeCode)));
    container.querySelectorAll('[data-ri]').forEach(b => b.setAttribute('aria-pressed', String(Number(b.dataset.ri) === state.ri)));

    currentSnapshot = {
      shortCode: `${hDef.abbr} ${state.tone}/${state.saturation}`,
      hueName: hDef.name,
      hex: rgb.hex,
      cssSwatch: rgb.cssColor(gamut.cssP3),
      lab,
      summary: `${hDef.abbr} ${state.tone}/${state.saturation} (${hDef.name}, ${toneDesc}, ${satDesc}) · sRGB ${rgb.hex} · CIE L*a*b* (${lab.l.toFixed(1)}, ${lab.a.toFixed(1)}, ${lab.b.toFixed(1)}) · Munsell N${state.surroundValue}`,
      telemetry,
    };

    renderPins(lab);
  }

  hueGrid.addEventListener('click', e => {
    const btn = e.target.closest('[data-hue]');
    if (!btn) return;
    state.hueId = Number(btn.dataset.hue);
    render();
  });

  container.querySelectorAll('[data-surround]').forEach(btn => {
    btn.addEventListener('click', () => { state.surroundValue = Number(btn.dataset.surround); render(); });
  });
  container.querySelectorAll('[data-shape]').forEach(btn => {
    btn.addEventListener('click', () => { state.shapeCode = btn.dataset.shape; render(); });
  });
  container.querySelectorAll('[data-ri]').forEach(btn => {
    btn.addEventListener('click', () => { state.ri = Number(btn.dataset.ri); render(); });
  });

  $('cl-tone').addEventListener('input', e => { state.tone = Number(e.target.value); render(); });
  $('cl-sat').addEventListener('input', e => { state.saturation = Number(e.target.value); render(); });
  $('cl-window').addEventListener('input', e => { state.windowing = Number(e.target.value); render(); });
  $('cl-extinct').addEventListener('input', e => { state.extinction = Number(e.target.value); render(); });

  $('cl-pin-btn').onclick = () => {
    if (!currentSnapshot) return;
    if (state.pins.length >= 2) {
      state.pins = [state.pins[1], currentSnapshot];
      ctx.showToast('Updated Swatch B for comparison');
    } else {
      state.pins.push(currentSnapshot);
      ctx.showToast(`Pinned as Swatch ${state.pins.length === 1 ? 'A' : 'B'}`);
    }
    render();
  };
  $('cl-clear-pins').onclick = () => {
    state.pins = [];
    render();
    ctx.showToast('Cleared pinned swatches');
  };
  $('cl-copy-summary').onclick = () => ctx.copyText(currentSnapshot.summary, 'ColorLab summary copied');
  $('cl-copy-full').onclick = () => ctx.copyText(currentSnapshot.telemetry, 'Full colorimetric telemetry copied');

  render();
}
