/**
 * MineralAtlas Web — Fancy Color Diamond Laboratory Suite (4 Full-Parity Tools)
 * - Fancy Color Diamond Laboratory Hub (GIA 27-Hue Circle + 5 Special Categories + 6 Diamond Types)
 * - Fancy Diamond Description Builder (hue-specific grade validation, mounted ranges & OKLCH/CIELAB)
 * - GIA & Gemewizard Shorthand Interpreter (strict system separation)
 * - Fancy Diamond Color Comparison (side-by-side GIA color space + CIEDE2000 ΔE00 + 5 presets)
 */

import {
  FANCY_DIAMOND_DATASET,
  ALL_9_GIA_GRADES,
  OPTIONAL_LOW_SAT_MODIFIERS,
  COLOR_DISTRIBUTIONS,
  DIAMOND_TYPE_CHOICES,
  NOMENCLATURE_SYSTEMS,
  FANCY_COMPARISON_PRESETS,
  UNKNOWN_STATE,
  validGradesForHue,
  buildGiaColorDescription,
  interpretColorDescription,
  compareFancyColors,
  perceptualPointFor,
} from '../engines/fancy-diamond-engine.js';
import { munsellNeutralGray } from '../engines/color-engine.js';

const N6_HEX = munsellNeutralGray(6).hex;

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderHueWheelSvg(selectedName) {
  const hues = FANCY_DIAMOND_DATASET.circleHues;
  const cx = 170;
  const cy = 170;
  const rOut = 148;
  const rIn = 82;
  const n = hues.length;
  const step = (2 * Math.PI) / n;

  const wedges = hues.map((h, i) => {
    const a0 = -Math.PI / 2 + i * step - step / 2;
    const a1 = a0 + step;
    const x1 = cx + rOut * Math.cos(a0);
    const y1 = cy + rOut * Math.sin(a0);
    const x2 = cx + rOut * Math.cos(a1);
    const y2 = cy + rOut * Math.sin(a1);
    const x3 = cx + rIn * Math.cos(a1);
    const y3 = cy + rIn * Math.sin(a1);
    const x4 = cx + rIn * Math.cos(a0);
    const y4 = cy + rIn * Math.sin(a0);
    const isSel = h.name.toLowerCase() === String(selectedName).toLowerCase();
    const d = `M ${x1.toFixed(1)} ${y1.toFixed(1)} A ${rOut} ${rOut} 0 0 1 ${x2.toFixed(1)} ${y2.toFixed(1)} L ${x3.toFixed(1)} ${y3.toFixed(1)} A ${rIn} ${rIn} 0 0 0 ${x4.toFixed(1)} ${y4.toFixed(1)} Z`;
    return `<path class="fd-wedge" data-hue="${esc(h.name)}" d="${d}" fill="${h.swatchHex}" stroke="${isSel ? '#ffffff' : 'rgba(0,0,0,0.28)'}" stroke-width="${isSel ? '3.5' : '1'}" style="cursor:pointer"><title>${h.wheelOrder}. ${esc(h.name)}</title></path>`;
  }).join('');

  const sel = FANCY_DIAMOND_DATASET.findHue(selectedName) || hues[8];
  return `
    <svg viewBox="0 0 340 340" style="width:min(100%,300px);height:auto;display:block;margin:auto" role="img" aria-label="GIA 27-Hue Colored Diamond Circle">
      <circle cx="${cx}" cy="${cy}" r="160" fill="${N6_HEX}" stroke="var(--line)" stroke-width="1.5"/>
      ${wedges}
      <circle cx="${cx}" cy="${cy}" r="${rIn - 6}" fill="${sel.swatchHex}" stroke="rgba(255,255,255,0.45)" stroke-width="2"/>
      <text x="${cx}" y="${cy - 4}" text-anchor="middle" font-size="12" font-weight="800" fill="${['Yellow', 'White', 'Greenish Yellow', 'Green-Yellow'].includes(sel.name) ? '#14272e' : '#ffffff'}">${esc(sel.name)}</text>
      <text x="${cx}" y="${cy + 14}" text-anchor="middle" font-size="10" fill="${['Yellow', 'White', 'Greenish Yellow', 'Green-Yellow'].includes(sel.name) ? '#263840' : 'rgba(255,255,255,0.88)'}">${sel.isSpecial ? 'Special Category' : `Hue #${sel.wheelOrder} / 27`}</text>
    </svg>
  `;
}

// ── 1. Fancy Color Diamond Laboratory Hub ───────────────────────────────────
export function mountFancyDiamondHub(container, ctx) {
  let selectedHue = 'Blue';
  let selectedGrade = 'Fancy Intense';

  function render() {
    const hue = FANCY_DIAMOND_DATASET.findHue(selectedHue) || FANCY_DIAMOND_DATASET.hues[0];
    const validGrades = validGradesForHue(hue.name);
    if (!validGrades.includes(selectedGrade)) selectedGrade = validGrades[Math.min(3, validGrades.length - 1)] || 'Fancy';
    const perc = perceptualPointFor(hue.swatchHex, selectedGrade, null);

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Gemology Laboratory · GIA 27-Hue Circle &amp; Perceptual D65 Simulation</p>
          <h1>Fancy Color Diamond Laboratory</h1>
          <p class="muted">Explore all 27 GIA hue-circle positions, 5 special appearance categories (Pink, Brown, Gray, White, Black), hue-specific valid grade rules, and 6 atomic Diamond Types (IaA–IIb).</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm" id="fd-copy">Copy Summary</button>
          <button type="button" class="btn-sm" id="fd-reset">Reset</button>
        </div>
      </div>

      <div class="grid-3" style="margin-bottom:1rem">
        <a class="card tool-card" href="#fancy-diamond-builder" style="text-decoration:none">
          <div class="tool-card-top"><span class="pill">Builder</span></div>
          <h3>Description Builder →</h3>
          <p class="muted">Compose GIA descriptions with hue-specific validation &amp; mounted ranges.</p>
        </a>
        <a class="card tool-card" href="#fancy-diamond-interpreter" style="text-decoration:none">
          <div class="tool-card-top"><span class="pill">Decoder</span></div>
          <h3>GIA &amp; Gemewizard Interpreter →</h3>
          <p class="muted">Strictly separate official GIA terms from Gemewizard shorthand (slpP, GY/YG).</p>
        </a>
        <a class="card tool-card" href="#fancy-diamond-compare" style="text-decoration:none">
          <div class="tool-card-top"><span class="pill">ΔE00 Compare</span></div>
          <h3>Color Comparison →</h3>
          <p class="muted">Compare two fancy diamonds side by side with 5 historic presets &amp; CIEDE2000.</p>
        </a>
      </div>

      <div class="grid-2">
        <section class="card">
          <div style="display:flex;flex-wrap:wrap;justify-content:space-between;align-items:baseline;gap:.4rem;margin-bottom:.5rem">
            <h2 style="margin:0">GIA 27-Hue Circle</h2>
            <span class="pill">Illustrative only</span>
          </div>
          <p class="muted" style="font-size:.86rem">Click any wedge on the 27-hue circle or select a special category below.</p>
          ${renderHueWheelSvg(hue.name)}
          <div style="margin-top:.75rem">
            <p class="sidebar-label" style="margin:.2rem 0 .4rem">5 Special Appearance Categories</p>
            <div class="actions">
              ${FANCY_DIAMOND_DATASET.specialHues.map(sp => `
                <button type="button" class="btn-sm ${sp.name === hue.name ? 'primary' : ''}" data-hue="${esc(sp.name)}">
                  <span style="display:inline-block;width:11px;height:11px;border-radius:50%;background:${sp.swatchHex};border:1px solid rgba(128,128,128,.5)"></span>
                  ${esc(sp.name)}
                </button>
              `).join('')}
            </div>
          </div>
        </section>

        <section class="card">
          <div style="display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:.5rem">
            <h2 style="margin:0">${esc(hue.name)}</h2>
            <span class="pill">${esc(hue.warmth)} · ${esc(hue.dominantFamily)}</span>
          </div>
          <div style="margin:.75rem 0;padding:.85rem;border-radius:.75rem;background:${N6_HEX};border:1px solid var(--line);display:flex;align-items:center;gap:.85rem;flex-wrap:wrap">
            <div style="width:68px;height:68px;border-radius:.65rem;background:${perc.mappedRgb.hex};border:2px solid rgba(255,255,255,.55);flex:none"></div>
            <div style="min-width:0;color:#14272e">
              <strong style="display:block;font-size:1.05rem">${esc(selectedGrade)} ${esc(hue.name.toLowerCase())}</strong>
              <span style="font-size:.8rem;display:block">Illustrative Munsell N6 surround · CIELAB L* ${perc.lab.l.toFixed(1)}, a* ${perc.lab.a.toFixed(1)}, b* ${perc.lab.b.toFixed(1)}</span>
              <span style="font-size:.78rem;display:block">OKLCH L ${perc.okLch.l.toFixed(3)} · C ${perc.okLch.c.toFixed(3)} · h ${perc.okLch.hDeg.toFixed(1)}° · ${perc.mappedRgb.hex}</span>
            </div>
          </div>

          <div class="field">
            <label for="fd-hub-grade">Preview Valid GIA Grade (${validGrades.length} valid for ${esc(hue.name)})</label>
            <select id="fd-hub-grade">
              ${validGrades.map(g => `<option value="${esc(g)}" ${g === selectedGrade ? 'selected' : ''}>${esc(g)}</option>`).join('')}
            </select>
          </div>

          <div class="source-box">
            <div><strong>Modifier Rule:</strong> ${esc(hue.modifierRole)}</div>
            <div><strong>D–Z Transition:</strong> ${esc(hue.dzTransition)}</div>
            <div><strong>Low-Saturation Consolidation:</strong> ${esc(hue.lowSatConsolidation)}</div>
            <div class="muted" style="margin-top:.35rem">${esc(hue.notes)}</div>
          </div>
        </section>
      </div>

      <section class="card" style="margin-top:1rem">
        <h2>Diamond Types (IaA – IIb) &amp; Core Color Causes</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Type</th><th>Impurity Structure</th><th>IR Features</th><th>SWUV</th><th>Conductivity</th><th>Typical Colors</th></tr></thead>
            <tbody>
              ${FANCY_DIAMOND_DATASET.diamondTypes.map(t => `
                <tr>
                  <td><strong>${esc(t.typeCode)}</strong></td>
                  <td>${esc(t.impurityStructure)}</td>
                  <td class="mono">${esc(t.irFeatures)}</td>
                  <td>${esc(t.swuvTransparency)}</td>
                  <td>${esc(t.electricalConductivity)}</td>
                  <td>${esc(t.typicalColors)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
        <p class="muted" style="font-size:.82rem;margin-top:.65rem">Educational simulation &amp; nomenclature reference only — official grades require physical masterstones under standardized daylight; origin/treatment determination requires laboratory FTIR, UV-Vis, and PL spectroscopy.</p>
      </section>
    `;

    container.querySelectorAll('[data-hue]').forEach(el => {
      el.addEventListener('click', () => {
        selectedHue = el.getAttribute('data-hue');
        render();
      });
    });
    container.querySelector('#fd-hub-grade')?.addEventListener('change', e => {
      selectedGrade = e.target.value;
      render();
    });
    container.querySelector('#fd-copy')?.addEventListener('click', () => {
      const text = `Fancy Diamond Reference: ${selectedGrade} ${hue.name.toLowerCase()} (${hue.category}, ${hue.warmth}) | Valid GIA Grades: ${validGrades.join(', ')} | D–Z: ${hue.dzTransition} | Illustrative OKLCH(${perc.okLch.l.toFixed(3)}, ${perc.okLch.c.toFixed(3)}, ${perc.okLch.hDeg.toFixed(1)}°)`;
      ctx.copyText(text, 'Fancy diamond summary copied');
    });
    container.querySelector('#fd-reset')?.addEventListener('click', () => {
      selectedHue = 'Blue';
      selectedGrade = 'Fancy Intense';
      render();
    });
  }

  render();
  return () => {};
}

// ── 2. Fancy Diamond Description Builder ────────────────────────────────────
export function mountFancyDiamondBuilder(container, ctx) {
  let state = {
    hueName: 'Pink',
    grade: 'Fancy Intense',
    modifier: 'Purplish',
    distribution: 'Even',
    isMountedRange: false,
    upperRangeGrade: 'Fancy Vivid',
    diamondType: UNKNOWN_STATE,
  };

  function render() {
    const validGrades = validGradesForHue(state.hueName);
    const built = buildGiaColorDescription({
      grade: state.grade,
      optionalModifier: state.modifier,
      hueName: state.hueName,
      distribution: state.distribution,
      isMountedRange: state.isMountedRange,
      upperRangeGrade: state.upperRangeGrade,
    });
    const perc = built.perceptual;

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">GIA Colored Diamond Nomenclature · Hue-Specific Validation</p>
          <h1>Fancy Diamond Description Builder</h1>
          <p class="muted">Build verified educational GIA colored diamond descriptions with hue-specific valid grade checking, low-saturation modifier rules, and mounted grade ranges.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="fdb-copy">Copy Description</button>
          <button type="button" class="btn-sm" id="fdb-reset">Reset</button>
        </div>
      </div>

      <div class="grid-2">
        <section class="card">
          <h2>Parameters</h2>
          <div class="field">
            <label for="fdb-hue">GIA Hue / Special Category (32 options)</label>
            <select id="fdb-hue">
              ${FANCY_DIAMOND_DATASET.hues.map(h => `<option value="${esc(h.name)}" ${h.name === state.hueName ? 'selected' : ''}>${h.isSpecial ? '★ ' : `${h.wheelOrder}. `}${esc(h.name)} (${h.validGrades.length} grades)</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="fdb-grade">GIA Fancy Grade (valid for ${esc(state.hueName)}: ${esc(validGrades.join(', '))})</label>
            <select id="fdb-grade">
              ${[...ALL_9_GIA_GRADES, UNKNOWN_STATE].map(g => `<option value="${esc(g)}" ${g === state.grade ? 'selected' : ''}>${esc(g)}${validGrades.includes(g) || g === UNKNOWN_STATE ? '' : ' (outside standard range)'}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="fdb-mod">Optional Secondary / Low-Saturation Modifier</label>
            <select id="fdb-mod">
              ${OPTIONAL_LOW_SAT_MODIFIERS.map(m => `<option value="${esc(m)}" ${m === state.modifier ? 'selected' : ''}>${esc(m)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="fdb-dist">Color Distribution</label>
            <select id="fdb-dist">
              ${COLOR_DISTRIBUTIONS.map(d => `<option value="${esc(d)}" ${d === state.distribution ? 'selected' : ''}>${esc(d)}</option>`).join('')}
            </select>
          </div>
          <label class="toggle-row"><input type="checkbox" id="fdb-mounted" ${state.isMountedRange ? 'checked' : ''}> Mounted Stone (Report as Grade Range)</label>
          ${state.isMountedRange ? `
            <div class="field">
              <label for="fdb-upper">Upper Range Grade</label>
              <select id="fdb-upper">
                ${ALL_9_GIA_GRADES.map(g => `<option value="${esc(g)}" ${g === state.upperRangeGrade ? 'selected' : ''}>${esc(g)}</option>`).join('')}
              </select>
            </div>
          ` : ''}
          <div class="field">
            <label for="fdb-type">Diamond Type (Optional Lab Context)</label>
            <select id="fdb-type">
              ${DIAMOND_TYPE_CHOICES.map(t => `<option value="${esc(t)}" ${t === state.diamondType ? 'selected' : ''}>${esc(t)}</option>`).join('')}
            </select>
          </div>
        </section>

        <section class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:.5rem;flex-wrap:wrap">
            <h2 style="margin:0">Composed Description</h2>
            <span class="badge ${built.isValidForHue ? 'ok' : 'warn'}">${built.isValidForHue ? 'Valid GIA Grade for Hue' : 'Outside Standard Grade Range'}</span>
          </div>

          <div style="margin:.85rem 0;padding:1rem;border-radius:.75rem;background:${N6_HEX};border:1px solid var(--line);display:flex;align-items:center;gap:.9rem;flex-wrap:wrap">
            <div style="width:74px;height:74px;border-radius:.65rem;background:${perc.mappedRgb.hex};border:2px solid rgba(255,255,255,.55);flex:none"></div>
            <div style="color:#14272e;min-width:0">
              <div style="font-size:1.25rem;font-weight:800;line-height:1.2">${esc(built.formattedDescription)}</div>
              <div style="font-size:.82rem;margin-top:.25rem">Dominant Hue: <strong>${esc(built.dominantHue)}</strong>${built.modifyingComponents.length ? ` · Modifiers: <strong>${esc(built.modifyingComponents.join(', '))}</strong>` : ''}</div>
              <div style="font-size:.78rem;margin-top:.15rem">Distribution: ${esc(built.colorDistribution)} · Type: ${esc(state.diamondType)}</div>
            </div>
          </div>

          <div class="telemetry-box">Illustrative D65 Simulation (Munsell N6 surround — NOT a masterstone grade)
CIELAB: L* ${perc.lab.l.toFixed(2)} · a* ${perc.lab.a.toFixed(2)} · b* ${perc.lab.b.toFixed(2)} · C* ${perc.lab.c.toFixed(2)} · h° ${perc.lab.h.toFixed(1)}
OKLCH : L ${perc.okLch.l.toFixed(4)} · C ${perc.okLch.c.toFixed(4)} · h ${perc.okLch.hDeg.toFixed(1)}°
sRGB  : ${perc.mappedRgb.hex} (${perc.mappedRgb.isInSrgbGamut ? 'in sRGB gamut' : `mapped ΔE00 ${perc.mappedRgb.gamutDeltaE00.toFixed(2)}`})</div>

          <h3 style="margin-top:.9rem">Validation &amp; Nomenclature Guidance</h3>
          <ul style="margin:.35rem 0 0;padding-left:1.2rem;display:grid;gap:.35rem;font-size:.88rem">
            ${built.guidanceNotes.map(n => `<li>${esc(n)}</li>`).join('')}
          </ul>
        </section>
      </div>
    `;

    container.querySelector('#fdb-hue')?.addEventListener('change', e => { state.hueName = e.target.value; render(); });
    container.querySelector('#fdb-grade')?.addEventListener('change', e => { state.grade = e.target.value; render(); });
    container.querySelector('#fdb-mod')?.addEventListener('change', e => { state.modifier = e.target.value; render(); });
    container.querySelector('#fdb-dist')?.addEventListener('change', e => { state.distribution = e.target.value; render(); });
    container.querySelector('#fdb-mounted')?.addEventListener('change', e => { state.isMountedRange = e.target.checked; render(); });
    container.querySelector('#fdb-upper')?.addEventListener('change', e => { state.upperRangeGrade = e.target.value; render(); });
    container.querySelector('#fdb-type')?.addEventListener('change', e => { state.diamondType = e.target.value; render(); });
    container.querySelector('#fdb-copy')?.addEventListener('click', () => {
      const out = `${built.formattedDescription} | Dominant: ${built.dominantHue} | Distribution: ${built.colorDistribution} | Type: ${state.diamondType}`;
      ctx.copyText(out, 'Fancy diamond description copied');
    });
    container.querySelector('#fdb-reset')?.addEventListener('click', () => {
      state = { hueName: 'Pink', grade: 'Fancy Intense', modifier: 'Purplish', distribution: 'Even', isMountedRange: false, upperRangeGrade: 'Fancy Vivid', diamondType: UNKNOWN_STATE };
      render();
    });
  }

  render();
  return () => {};
}

// ── 3. GIA & Gemewizard Shorthand Interpreter ───────────────────────────────
export function mountFancyDiamondInterpreter(container, ctx) {
  let systemId = 'GiaDiamond';
  let rawInput = 'Fancy Deep grayish blue';

  const EXAMPLES = [
    { sys: 'GiaDiamond', text: 'Fancy Deep grayish blue', label: 'GIA: Hope-style' },
    { sys: 'GiaDiamond', text: 'Fancy Light to Fancy purplish pink', label: 'GIA: Mounted Range' },
    { sys: 'GiaDiamond', text: 'Fancy canary yellow', label: 'GIA: Trade Misnomer' },
    { sys: 'GemewizardShorthand', text: 'Fancy slpP', label: 'Gemewizard: slpP' },
    { sys: 'GemewizardShorthand', text: 'Fancy Intense stpR', label: 'Gemewizard: stpR' },
    { sys: 'GemewizardShorthand', text: 'Fancy Light GY/YG', label: 'Gemewizard: GY/YG' },
  ];

  function render() {
    const res = interpretColorDescription(rawInput, systemId);
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Nomenclature Separation Guard · GIA vs. Gemewizard</p>
          <h1>GIA &amp; Gemewizard Shorthand Interpreter</h1>
          <p class="muted">Decode colored diamond descriptions while keeping official GIA report terminology strictly separated from Gemewizard shorthand (<code>slpP</code>, <code>stpR</code>, <code>GY/YG</code>).</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="fdi-copy">Copy Analysis</button>
          <button type="button" class="btn-sm" id="fdi-reset">Reset</button>
        </div>
      </div>

      <section class="card">
        <div class="actions" style="margin-bottom:.75rem">
          ${NOMENCLATURE_SYSTEMS.map(s => `
            <button type="button" class="btn-sm ${s.id === systemId ? 'primary' : ''}" data-sys="${s.id}">${esc(s.label)}</button>
          `).join('')}
        </div>

        <div class="field">
          <label for="fdi-input">Color Description Input</label>
          <input type="text" id="fdi-input" value="${esc(rawInput)}" placeholder="e.g., Fancy Deep grayish blue or Fancy slpP">
        </div>

        <div class="actions" style="margin-bottom:.9rem">
          ${EXAMPLES.map((ex, i) => `<button type="button" class="btn-sm" data-ex="${i}">${esc(ex.label)}</button>`).join('')}
        </div>

        <div class="result-grid" style="margin-bottom:.85rem">
          <div class="metric"><span class="metric-label">Recognized Grade</span><strong class="metric-value">${esc(res.recognizedGrade || 'None')}</strong></div>
          <div class="metric"><span class="metric-label">Dominant Hue</span><strong class="metric-value">${esc(res.dominantHue || '—')}</strong></div>
          <div class="metric"><span class="metric-label">Modifiers</span><strong class="metric-value">${esc(res.modifiers.length ? res.modifiers.join(', ') : 'None')}</strong></div>
          <div class="metric"><span class="metric-label">System</span><strong class="metric-value">${systemId === 'GiaDiamond' ? 'Official GIA' : 'Gemewizard'}</strong></div>
        </div>

        <div class="source-box">
          <strong>Summary:</strong> ${esc(res.interpretationSummary)}
          ${res.giaEquivalenceNote ? `<div style="margin-top:.4rem"><strong>System / Consolidation Note:</strong> ${esc(res.giaEquivalenceNote)}</div>` : ''}
        </div>

        ${res.warnings.length ? `
          <div style="margin-top:.85rem;padding:.75rem .9rem;border-radius:.65rem;background:var(--warn-bg);border:1px solid var(--warn-border);color:var(--warn-text)">
            <strong>Nomenclature Warnings</strong>
            <ul style="margin:.35rem 0 0;padding-left:1.2rem;display:grid;gap:.3rem;font-size:.88rem">
              ${res.warnings.map(w => `<li>${esc(w)}</li>`).join('')}
            </ul>
          </div>
        ` : ''}
      </section>
    `;

    container.querySelectorAll('[data-sys]').forEach(b => b.addEventListener('click', () => {
      systemId = b.getAttribute('data-sys');
      render();
    }));
    container.querySelectorAll('[data-ex]').forEach(b => b.addEventListener('click', () => {
      const ex = EXAMPLES[Number(b.getAttribute('data-ex'))];
      systemId = ex.sys;
      rawInput = ex.text;
      render();
    }));
    const inp = container.querySelector('#fdi-input');
    inp?.addEventListener('input', e => {
      rawInput = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#fdi-input');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#fdi-copy')?.addEventListener('click', () => {
      const lines = [`Input: ${rawInput}`, `Mode: ${systemId}`, `Summary: ${res.interpretationSummary}`];
      if (res.giaEquivalenceNote) lines.push(`Note: ${res.giaEquivalenceNote}`);
      if (res.warnings.length) lines.push(`Warnings: ${res.warnings.join(' | ')}`);
      ctx.copyText(lines.join('\n'), 'Interpretation copied');
    });
    container.querySelector('#fdi-reset')?.addEventListener('click', () => {
      systemId = 'GiaDiamond';
      rawInput = 'Fancy Deep grayish blue';
      render();
    });
  }

  render();
  return () => {};
}

// ── 4. Fancy Diamond Color Comparison ───────────────────────────────────────
export function mountFancyDiamondCompare(container, ctx) {
  let left = { ...FANCY_COMPARISON_PRESETS[0].left };
  let right = { ...FANCY_COMPARISON_PRESETS[0].right };

  function renderSideEditor(prefix, spec) {
    return `
      <div class="card">
        <h3>${prefix === 'l' ? 'Left Specimen' : 'Right Specimen'}</h3>
        <div class="field">
          <label for="fdc-${prefix}-title">Label</label>
          <input type="text" id="fdc-${prefix}-title" value="${esc(spec.title)}">
        </div>
        <div class="grid-2">
          <div class="field">
            <label for="fdc-${prefix}-hue">GIA Hue</label>
            <select id="fdc-${prefix}-hue">
              ${FANCY_DIAMOND_DATASET.hues.map(h => `<option value="${esc(h.name)}" ${h.name === spec.hueName ? 'selected' : ''}>${esc(h.name)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="fdc-${prefix}-grade">GIA Grade</label>
            <select id="fdc-${prefix}-grade">
              ${ALL_9_GIA_GRADES.map(g => `<option value="${esc(g)}" ${g === spec.grade ? 'selected' : ''}>${esc(g)}</option>`).join('')}
            </select>
          </div>
        </div>
        <div class="grid-2">
          <div class="field">
            <label for="fdc-${prefix}-mod">Modifier</label>
            <select id="fdc-${prefix}-mod">
              ${OPTIONAL_LOW_SAT_MODIFIERS.map(m => `<option value="${esc(m)}" ${(spec.modifier || 'None') === m ? 'selected' : ''}>${esc(m)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="fdc-${prefix}-type">Diamond Type</label>
            <select id="fdc-${prefix}-type">
              ${DIAMOND_TYPE_CHOICES.map(t => `<option value="${esc(t)}" ${t === spec.diamondType ? 'selected' : ''}>${esc(t)}</option>`).join('')}
            </select>
          </div>
        </div>
      </div>
    `;
  }

  function render() {
    const cmp = compareFancyColors(left, right);
    const d = cmp.perceptualDelta;

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Side-by-Side GIA Color Space &amp; CIEDE2000 ΔE00</p>
          <h1>Fancy Diamond Color Comparison</h1>
          <p class="muted">Compare two fancy colored diamonds across GIA's 27-hue circle, grade-space asymmetry, atomic diamond type, and illustrative D65 CIEDE2000 perceptual delta.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="fdc-copy">Copy Comparison</button>
          <button type="button" class="btn-sm" id="fdc-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <p class="sidebar-label" style="margin-top:0">Published Reference Presets (5)</p>
        <div class="actions">
          ${FANCY_COMPARISON_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.name)}</button>`).join('')}
        </div>
      </section>

      <div class="grid-2" style="margin-bottom:1rem">
        ${renderSideEditor('l', left)}
        ${renderSideEditor('r', right)}
      </div>

      <section class="card">
        <h2>Comparison Diagnostics &amp; Illustrative Swatches (Munsell N6)</h2>
        <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:.85rem;padding:.9rem;border-radius:.8rem;background:${N6_HEX};border:1px solid var(--line);margin-bottom:.9rem">
          <div style="color:#14272e">
            <div style="height:56px;border-radius:.55rem;background:${cmp.leftPerceptual.mappedRgb.hex};border:2px solid rgba(255,255,255,.55);margin-bottom:.4rem"></div>
            <strong>${esc(left.title)}</strong>
            <div style="font-size:.84rem">${esc(cmp.leftBuilt.formattedDescription)}</div>
            <div style="font-size:.76rem" class="mono">L* ${cmp.leftPerceptual.lab.l.toFixed(1)} · C* ${cmp.leftPerceptual.lab.c.toFixed(1)} · h ${cmp.leftPerceptual.lab.h.toFixed(1)}°</div>
          </div>
          <div style="color:#14272e">
            <div style="height:56px;border-radius:.55rem;background:${cmp.rightPerceptual.mappedRgb.hex};border:2px solid rgba(255,255,255,.55);margin-bottom:.4rem"></div>
            <strong>${esc(right.title)}</strong>
            <div style="font-size:.84rem">${esc(cmp.rightBuilt.formattedDescription)}</div>
            <div style="font-size:.76rem" class="mono">L* ${cmp.rightPerceptual.lab.l.toFixed(1)} · C* ${cmp.rightPerceptual.lab.c.toFixed(1)} · h ${cmp.rightPerceptual.lab.h.toFixed(1)}°</div>
          </div>
        </div>

        <div class="result-grid" style="margin-bottom:.85rem">
          <div class="metric"><span class="metric-label">CIEDE2000 ΔE00</span><strong class="metric-value">${d.deltaE2000.toFixed(2)}</strong></div>
          <div class="metric"><span class="metric-label">ΔL* (Lightness)</span><strong class="metric-value">${d.deltaL >= 0 ? '+' : ''}${d.deltaL.toFixed(2)}</strong></div>
          <div class="metric"><span class="metric-label">ΔC* (Chroma)</span><strong class="metric-value">${d.deltaC >= 0 ? '+' : ''}${d.deltaC.toFixed(2)}</strong></div>
          <div class="metric"><span class="metric-label">27-Hue Steps</span><strong class="metric-value">${cmp.hueStepDistance !== null ? `${cmp.hueStepDistance} step${cmp.hueStepDistance === 1 ? '' : 's'}` : 'Special'}</strong></div>
        </div>

        <ul style="margin:0;padding-left:1.2rem;display:grid;gap:.35rem;font-size:.9rem">
          ${cmp.keyDifferences.map(k => `<li>${esc(k)}</li>`).join('')}
        </ul>
      </section>
    `;

    container.querySelectorAll('[data-preset]').forEach(b => b.addEventListener('click', () => {
      const p = FANCY_COMPARISON_PRESETS[Number(b.getAttribute('data-preset'))];
      left = { ...p.left };
      right = { ...p.right };
      render();
    }));

    const bindSide = (prefix, target) => {
      container.querySelector(`#fdc-${prefix}-title`)?.addEventListener('change', e => { target.title = e.target.value; render(); });
      container.querySelector(`#fdc-${prefix}-hue`)?.addEventListener('change', e => { target.hueName = e.target.value; render(); });
      container.querySelector(`#fdc-${prefix}-grade`)?.addEventListener('change', e => { target.grade = e.target.value; render(); });
      container.querySelector(`#fdc-${prefix}-mod`)?.addEventListener('change', e => { target.modifier = e.target.value === 'None' ? null : e.target.value; render(); });
      container.querySelector(`#fdc-${prefix}-type`)?.addEventListener('change', e => { target.diamondType = e.target.value; render(); });
    };
    bindSide('l', left);
    bindSide('r', right);

    container.querySelector('#fdc-copy')?.addEventListener('click', () => {
      const text = [
        `Fancy Diamond Comparison: ${left.title} (${cmp.leftBuilt.formattedDescription}) vs. ${right.title} (${cmp.rightBuilt.formattedDescription})`,
        `Illustrative CIEDE2000 ΔE00: ${d.deltaE2000.toFixed(2)} | ΔL* ${d.deltaL.toFixed(2)} | ΔC* ${d.deltaC.toFixed(2)} | ΔH° ${d.deltaH.toFixed(1)}`,
        ...cmp.keyDifferences.map(k => `• ${k}`),
      ].join('\n');
      ctx.copyText(text, 'Fancy diamond comparison copied');
    });
    container.querySelector('#fdc-reset')?.addEventListener('click', () => {
      left = { ...FANCY_COMPARISON_PRESETS[0].left };
      right = { ...FANCY_COMPARISON_PRESETS[0].right };
      render();
    });
  }

  render();
  return () => {};
}
