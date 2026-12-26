/**
 * MineralAtlas Web — Pearl Weight Estimator & Pearl Strand Calculator UI
 * Exact full-parity port of `PearlEngine.kt` & `PearlLabScreen.kt` (v1.8.2 Build 64).
 */

import {
  PEARL_WEIGHT_SHAPES,
  PEARL_DENSITY_PRESETS,
  STRAND_SOLVE_MODES,
  STRAND_LENGTH_PRESETS,
  MM_PER_INCH,
  getPearlShape,
  getPearlDensity,
  convertFromGrams,
  convertToGrams,
  estimatePearlWeight,
  solveRoundDiameterMmFromGrams,
  solveParcelCountFromWeight,
  calculateStrand,
} from '../engines/pearl-engine.js';
import { parseWeightNumber, decimal } from '../engines/weight-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderUnitsTable(u, label) {
  return `
    <div class="kv-list">
      <div class="kv-row"><span class="kv-label">${esc(label)} · Grams (g)</span><span class="kv-val mono">${u.grams.toFixed(3)} g</span></div>
      <div class="kv-row"><span class="kv-label">${esc(label)} · Carats (ct)</span><span class="kv-val mono">${u.carats.toFixed(2)} ct</span></div>
      <div class="kv-row"><span class="kv-label">${esc(label)} · Pearl Grains (1 gr = 0.25 ct)</span><span class="kv-val mono">${u.pearlGrains.toFixed(2)} gr</span></div>
      <div class="kv-row"><span class="kv-label">${esc(label)} · Momme (1 momme = 3.75 g)</span><span class="kv-val mono">${u.momme.toFixed(4)} momme</span></div>
      <div class="kv-row"><span class="kv-label">${esc(label)} · Kan (1 kan = 1000 momme)</span><span class="kv-val mono">${u.kan.toFixed(6)} kan</span></div>
    </div>
  `;
}

// ── 1. PEARL WEIGHT ESTIMATOR (lab.pearl.weight) ─────────────────────────────
export function mountPearlWeight(container, ctx) {
  let state = {
    shapeId: 'Round',
    densityId: 'Akoya',
    sg: '2.73',
    length: '8.00',
    width: '7.50',
    depth: '6.50',
    count: '1',
    // Unit converter
    convVal: '3.75',
    convUnit: 'g',
    // Reverse solver
    revGrams: '0.73',
    revParcelGrams: '35.0',
    revParcelDiam: '8.0',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Pearl Laboratory · GIA (2011) &amp; CIBJO (2020) Standards</p>
        <h1>Pearl Weight Estimator</h1>
        <p class="muted">Shape-specific geometric pearl weight across grams, carats, pearl grains, momme, and kan — plus instant unit conversion and reverse round-diameter / parcel-count solvers.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field">
            <label for="pw-shape">Pearl Shape (7 Models)</label>
            <select id="pw-shape">${PEARL_WEIGHT_SHAPES.map(s => `<option value="${s.id}">${esc(s.label)}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="pw-density">Pearl Type / SG Preset</label>
            <select id="pw-density">
              ${PEARL_DENSITY_PRESETS.map(d => `<option value="${d.id}">${esc(d.label)} (SG ${d.sg.toFixed(2)})</option>`).join('')}
              <option value="custom">Custom SG</option>
            </select>
          </div>
        </div>

        <div class="form-grid" style="margin-top:.75rem">
          <div class="field"><label for="pw-len" id="pw-len-lbl">Diameter (mm)</label><input id="pw-len" type="text" inputmode="decimal" value="${state.length}"></div>
          <div class="field" id="pw-wid-wrap" hidden><label for="pw-wid">Width (mm)</label><input id="pw-wid" type="text" inputmode="decimal" value="${state.width}"></div>
          <div class="field" id="pw-dep-wrap" hidden><label for="pw-dep" id="pw-dep-lbl">Depth (mm)</label><input id="pw-dep" type="text" inputmode="decimal" value="${state.depth}"></div>
          <div class="field"><label for="pw-sg">Specific Gravity (SG)</label><input id="pw-sg" type="text" inputmode="decimal" value="${state.sg}"></div>
          <div class="field"><label for="pw-cnt">Pearl Count</label><input id="pw-cnt" type="text" inputmode="numeric" value="${state.count}"></div>
        </div>

        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="pw-copy">Copy Estimate</button>
          <button type="button" class="btn" id="pw-reset">Reset</button>
        </div>

        <hr style="border:0;border-top:1px solid var(--line);margin:1rem 0">

        <h3 style="margin-top:0">Pearl Weight Unit Converter (g ↔ ct ↔ gr ↔ momme ↔ kan)</h3>
        <div class="form-grid">
          <div class="field"><label for="pw-conv-val">Value</label><input id="pw-conv-val" type="text" inputmode="decimal" value="${state.convVal}"></div>
          <div class="field">
            <label for="pw-conv-unit">Unit</label>
            <select id="pw-conv-unit">
              <option value="g">Grams (g)</option>
              <option value="ct">Carats (ct)</option>
              <option value="gr">Pearl Grains (gr)</option>
              <option value="momme">Momme (3.75 g)</option>
              <option value="kan">Kan (1000 momme)</option>
            </select>
          </div>
        </div>
        <div id="pw-conv-out" style="margin-top:.55rem"></div>

        <hr style="border:0;border-top:1px solid var(--line);margin:1rem 0">

        <h3 style="margin-top:0">Reverse Round Pearl Solvers</h3>
        <div class="form-grid">
          <div class="field"><label for="pw-rev-g">Single Pearl Mass (g) → Ø mm</label><input id="pw-rev-g" type="text" inputmode="decimal" value="${state.revGrams}"></div>
          <div class="field"><label for="pw-rev-pg">Parcel Mass (g) → Count</label><input id="pw-rev-pg" type="text" inputmode="decimal" value="${state.revParcelGrams}"></div>
          <div class="field"><label for="pw-rev-pd">Parcel Pearl Ø (mm)</label><input id="pw-rev-pd" type="text" inputmode="decimal" value="${state.revParcelDiam}"></div>
        </div>
        <div id="pw-rev-out" style="margin-top:.55rem"></div>
      </div>

      <div class="card" id="pw-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    const shape = getPearlShape(state.shapeId);
    $('pw-len-lbl').textContent = shape.id === 'Round' || shape.id === 'Button' ? 'Diameter (mm)' : 'Length (mm)';
    $('pw-wid-wrap').hidden = !shape.needsWidth;
    $('pw-dep-wrap').hidden = !shape.needsDepth;
    $('pw-dep-lbl').textContent = shape.id === 'Button' ? 'Height / Thickness (mm)' : 'Depth (mm)';

    const L = parseWeightNumber(state.length);
    const W = shape.needsWidth ? parseWeightNumber(state.width) : L;
    const D = shape.needsDepth ? parseWeightNumber(state.depth) : W;
    const sg = parseWeightNumber(state.sg);
    const cnt = /^\d+$/.test(String(state.count).trim()) ? Number(state.count.trim()) : null;

    const est = (L !== null && W !== null && D !== null && sg !== null && cnt !== null)
      ? estimatePearlWeight({ shapeId: state.shapeId, lengthOrDiameterMm: L, widthMm: W, depthMm: D, sg, stoneCount: cnt })
      : null;

    const out = $('pw-output');
    lastCopy = '';

    if (!est) {
      out.innerHTML = `<div class="notice-banner err">Enter positive dimensions (mm), SG between 0.5 and 10.0, and a positive whole pearl count.</div>`;
    } else {
      const showTotal = est.stoneCount > 1;
      const hero = showTotal ? est.total : est.perPearl;
      lastCopy = [
        `MineralAtlas Pearl Weight Estimate · ${est.shape.label}`,
        `Count: ${est.stoneCount} · SG: ${est.sgUsed.toFixed(2)} · Volume: ${est.volumeMm3.toFixed(1)} mm³`,
        `Per Pearl: ${est.perPearl.grams.toFixed(3)} g | ${est.perPearl.carats.toFixed(2)} ct | ${est.perPearl.pearlGrains.toFixed(2)} gr | ${est.perPearl.momme.toFixed(4)} momme`,
        showTotal ? `Total (${est.stoneCount}): ${est.total.grams.toFixed(3)} g | ${est.total.carats.toFixed(2)} ct | ${est.total.pearlGrains.toFixed(2)} gr | ${est.total.momme.toFixed(4)} momme` : '',
        ...est.notes,
      ].filter(Boolean).join('\n');

      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">${showTotal ? `Total Estimated Weight (${est.stoneCount} Pearls)` : 'Estimated Weight (1 Pearl)'} · ${esc(est.shape.label)}</div>
          <div class="metric-value mono">${hero.grams.toFixed(3)} g · ${hero.carats.toFixed(2)} ct</div>
          <div class="metric-sub mono">${hero.pearlGrains.toFixed(2)} pearl grains · ${hero.momme.toFixed(4)} momme · Vol ${est.volumeMm3.toFixed(1)} mm³/pearl</div>
        </div>
        ${renderUnitsTable(est.perPearl, 'Per Pearl')}
        ${showTotal ? `<hr style="border:0;border-top:1px solid var(--line);margin:.75rem 0">${renderUnitsTable(est.total, `Total (${est.stoneCount})`)}` : ''}
        <div class="source-box">
          ${est.notes.map(n => `<div class="muted" style="margin-bottom:.25rem">• ${esc(n)}</div>`).join('')}
        </div>
      `;
    }

    // Unit converter
    const cv = parseWeightNumber(state.convVal);
    const grams = cv !== null ? convertToGrams(cv, state.convUnit) : null;
    const convOut = $('pw-conv-out');
    if (grams !== null) {
      const u = convertFromGrams(grams);
      convOut.innerHTML = `<div class="mono" style="font-size:.84rem;background:var(--panel);padding:.55rem .7rem;border-radius:.55rem">
        ${u.grams.toFixed(3)} g = <strong>${u.carats.toFixed(2)} ct</strong> = ${u.pearlGrains.toFixed(2)} gr = <strong>${u.momme.toFixed(4)} momme</strong> = ${u.kan.toFixed(6)} kan
      </div>`;
    } else {
      convOut.innerHTML = `<span class="muted" style="font-size:.82rem">Enter a non-negative weight value.</span>`;
    }

    // Reverse solvers
    const rg = parseWeightNumber(state.revGrams);
    const rpg = parseWeightNumber(state.revParcelGrams);
    const rpd = parseWeightNumber(state.revParcelDiam);
    const effSg = sg !== null && sg > 0.5 ? sg : 2.73;
    const solvedD = rg !== null ? solveRoundDiameterMmFromGrams(rg, effSg) : null;
    const solvedCnt = rpg !== null && rpd !== null ? solveParcelCountFromWeight(rpg, rpd, effSg) : null;
    $('pw-rev-out').innerHTML = `
      <div class="kv-list" style="margin:.25rem 0 0">
        <div class="kv-row"><span class="kv-label">Estimated Round Diameter (at SG ${effSg.toFixed(2)})</span><span class="kv-val mono">${solvedD ? `${solvedD.toFixed(2)} mm` : '—'}</span></div>
        <div class="kv-row"><span class="kv-label">Estimated Round Pearl Count in Parcel</span><span class="kv-val mono">${solvedCnt ? `~${solvedCnt} pearls` : '—'}</span></div>
      </div>
    `;
  }

  $('pw-shape').onchange = e => { state.shapeId = e.target.value; render(); };
  $('pw-density').onchange = e => {
    state.densityId = e.target.value;
    if (e.target.value !== 'custom') {
      const p = getPearlDensity(e.target.value);
      state.sg = p.sg.toFixed(2);
      $('pw-sg').value = state.sg;
    }
    render();
  };
  [['pw-len', 'length'], ['pw-wid', 'width'], ['pw-dep', 'depth'], ['pw-cnt', 'count'], ['pw-conv-val', 'convVal'], ['pw-rev-g', 'revGrams'], ['pw-rev-pg', 'revParcelGrams'], ['pw-rev-pd', 'revParcelDiam']]
    .forEach(([id, k]) => $(id).addEventListener('input', e => { state[k] = e.target.value; render(); }));
  $('pw-sg').addEventListener('input', e => {
    state.sg = e.target.value;
    state.densityId = 'custom';
    $('pw-density').value = 'custom';
    render();
  });
  $('pw-conv-unit').onchange = e => { state.convUnit = e.target.value; render(); };
  $('pw-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Pearl weight estimate copied'); };
  $('pw-reset').onclick = () => {
    state = { shapeId: 'Round', densityId: 'Akoya', sg: '2.73', length: '8.00', width: '7.50', depth: '6.50', count: '1', convVal: '3.75', convUnit: 'g', revGrams: '0.73', revParcelGrams: '35.0', revParcelDiam: '8.0' };
    $('pw-shape').value = state.shapeId; $('pw-density').value = state.densityId;
    $('pw-len').value = state.length; $('pw-wid').value = state.width; $('pw-dep').value = state.depth;
    $('pw-sg').value = state.sg; $('pw-cnt').value = state.count;
    $('pw-conv-val').value = state.convVal; $('pw-conv-unit').value = state.convUnit;
    $('pw-rev-g').value = state.revGrams; $('pw-rev-pg').value = state.revParcelGrams; $('pw-rev-pd').value = state.revParcelDiam;
    render();
  };

  render();
}

// ── 2. PEARL STRAND CALCULATOR (lab.pearl.strand) ────────────────────────────
function renderStrandSvg(res) {
  const diams = res.pearlDiametersMm;
  const maxShow = Math.min(diams.length, 31);
  const sample = diams.length <= maxShow
    ? diams
    : Array.from({ length: maxShow }, (_, i) => diams[Math.round((i * (diams.length - 1)) / (maxShow - 1))]);

  const maxD = Math.max(...sample, 1);
  const W = 440;
  const H = 96;
  const cx = W / 2;
  const cy = 22;
  const rx = 185;
  const ry = 56;

  const circles = sample.map((d, i) => {
    const t = sample.length === 1 ? 0.5 : i / (sample.length - 1);
    const angle = Math.PI * (0.08 + 0.84 * t);
    const x = cx - rx * Math.cos(angle);
    const y = cy + ry * Math.sin(angle);
    const r = Math.max(3.5, (d / maxD) * 10.5);
    return `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="${r.toFixed(1)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.4"/>`;
  }).join('');

  return `
    <div style="background:var(--bg);border:1px solid var(--line);border-radius:.75rem;padding:.6rem;margin-bottom:.85rem;text-align:center">
      <svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:440px;height:90px;display:block;margin:0 auto" role="img" aria-label="Illustrative pearl strand layout">
        <path d="M ${(cx - rx).toFixed(1)},${(cy + 14).toFixed(1)} Q ${cx},${(cy + ry * 1.9).toFixed(1)} ${(cx + rx).toFixed(1)},${(cy + 14).toFixed(1)}" fill="none" stroke="var(--muted)" stroke-opacity="0.4" stroke-width="1.2" stroke-dasharray="3 3"/>
        <rect x="${(cx - 12).toFixed(1)}" y="6" width="24" height="10" rx="4" fill="var(--panel)" stroke="var(--muted)" stroke-width="1.2"/>
        ${circles}
      </svg>
      <span class="muted" style="font-size:.75rem">${res.isGraduated ? `Graduated (${res.endDiameterMm.toFixed(1)} → ${res.centerDiameterMm.toFixed(1)} mm)` : `Uniform (${res.centerDiameterMm.toFixed(1)} mm)`} · ${res.pearlCountPerStrand} pearls/strand${res.strandCount > 1 ? ` × ${res.strandCount} strands` : ''}</span>
    </div>
  `;
}

export function mountPearlStrand(container, ctx) {
  let state = {
    mode: 'LengthToCount',
    isGraduated: false,
    lengthUnit: 'in', // 'in' | 'cm' | 'mm'
    targetLength: '18',
    targetCount: '55',
    centerDiam: '8.0',
    endDiam: '5.5',
    claspMm: '12.0',
    knotMm: '0.4',
    strandCount: '1',
    densityId: 'Akoya',
    sg: '2.73',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Pearl Laboratory · Uniform, Graduated &amp; Multi-Strand Necklace Engineering</p>
        <h1>Pearl Strand Calculator</h1>
        <p class="muted">Forward and reverse strand solver with silk knot allowance, clasp length, graduated center-to-end taper, multi-strand drape, necklace style classification, and total weight across g, ct, grains, momme, and kan.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.7rem">
          <label>Solve Mode</label>
          <div class="chip-row" id="ps-modes">
            ${STRAND_SOLVE_MODES.map(m => `<button type="button" class="chip" data-mode="${m.id}" aria-pressed="${m.id === state.mode}">${esc(m.label)}</button>`).join('')}
          </div>
        </div>

        <label class="toggle-row">
          <input type="checkbox" id="ps-grad">
          <span>Graduated strand (larger center pearl tapering toward clasp)</span>
        </label>

        <div id="ps-length-presets" style="margin:.45rem 0 .7rem">
          <p class="muted" style="font-size:.78rem;margin:0 0 .35rem">Standard Necklace Lengths:</p>
          <div class="chip-row">
            ${STRAND_LENGTH_PRESETS.map(p => `<button type="button" class="chip" data-in="${p.inches}">${esc(p.label)}</button>`).join('')}
          </div>
        </div>

        <div class="form-grid">
          <div class="field" id="ps-len-wrap">
            <label for="ps-len" id="ps-len-lbl">Target Finished Length (in)</label>
            <div class="actions" style="flex-wrap:nowrap">
              <input id="ps-len" type="text" inputmode="decimal" value="${state.targetLength}">
              <select id="ps-len-unit" style="width:76px;flex-shrink:0" aria-label="Length unit">
                <option value="in">in</option>
                <option value="cm">cm</option>
                <option value="mm">mm</option>
              </select>
            </div>
          </div>
          <div class="field" id="ps-cnt-wrap" hidden>
            <label for="ps-cnt">Pearls per Strand</label>
            <input id="ps-cnt" type="text" inputmode="numeric" value="${state.targetCount}">
          </div>
          <div class="field" id="ps-center-wrap">
            <label for="ps-center" id="ps-center-lbl">Pearl Diameter (mm)</label>
            <input id="ps-center" type="text" inputmode="decimal" value="${state.centerDiam}">
          </div>
          <div class="field" id="ps-end-wrap" hidden>
            <label for="ps-end">End Diameter near Clasp (mm)</label>
            <input id="ps-end" type="text" inputmode="decimal" value="${state.endDiam}">
          </div>
        </div>

        <div class="form-grid" style="margin-top:.75rem">
          <div class="field"><label for="ps-clasp">Clasp Length (mm)</label><input id="ps-clasp" type="text" inputmode="decimal" value="${state.claspMm}"></div>
          <div class="field"><label for="ps-knot">Silk Knot Allowance (mm)</label><input id="ps-knot" type="text" inputmode="decimal" value="${state.knotMm}"></div>
          <div class="field"><label for="ps-strands">Strands (1–8)</label><input id="ps-strands" type="text" inputmode="numeric" value="${state.strandCount}"></div>
          <div class="field">
            <label for="ps-density">Pearl SG Preset</label>
            <select id="ps-density">
              ${PEARL_DENSITY_PRESETS.map(d => `<option value="${d.id}">${esc(d.label)} (${d.sg.toFixed(2)})</option>`).join('')}
              <option value="custom">Custom SG</option>
            </select>
          </div>
          <div class="field"><label for="ps-sg">Specific Gravity (SG)</label><input id="ps-sg" type="text" inputmode="decimal" value="${state.sg}"></div>
        </div>

        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="ps-copy">Copy Strand Spec</button>
          <button type="button" class="btn" id="ps-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="ps-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function toMm(rawVal, unit) {
    const v = parseWeightNumber(rawVal);
    if (v === null) return null;
    if (unit === 'in') return v * MM_PER_INCH;
    if (unit === 'cm') return v * 10.0;
    return v;
  }

  function render() {
    $('ps-len-wrap').hidden = state.mode === 'CountToLength';
    $('ps-length-presets').hidden = state.mode === 'CountToLength';
    $('ps-cnt-wrap').hidden = state.mode === 'LengthToCount';
    $('ps-center-wrap').hidden = state.mode === 'LengthAndCountToDiameter' && !state.isGraduated;
    $('ps-end-wrap').hidden = !state.isGraduated;
    $('ps-len-lbl').textContent = `Target Finished Length (${state.lengthUnit})`;
    $('ps-center-lbl').textContent = state.isGraduated
      ? (state.mode === 'LengthAndCountToDiameter' ? 'Center Ratio Ref (mm)' : 'Center Pearl Diameter (mm)')
      : 'Pearl Diameter (mm)';

    const targetLengthMm = toMm(state.targetLength, state.lengthUnit) ?? 457.2;
    const targetCount = /^\d+$/.test(String(state.targetCount).trim()) ? Number(state.targetCount.trim()) : null;
    const centerMm = parseWeightNumber(state.centerDiam);
    const endMm = state.isGraduated ? parseWeightNumber(state.endDiam) : centerMm;
    const claspMm = parseWeightNumber(state.claspMm);
    const knotMm = parseWeightNumber(state.knotMm);
    const strands = /^\d+$/.test(String(state.strandCount).trim()) ? Number(state.strandCount.trim()) : null;
    const sg = parseWeightNumber(state.sg);

    const res = (centerMm !== null && endMm !== null && claspMm !== null && knotMm !== null && strands !== null && sg !== null && (state.mode === 'LengthToCount' || targetCount !== null))
      ? calculateStrand({
          mode: state.mode,
          isGraduated: state.isGraduated,
          centerDiameterMm: centerMm,
          endDiameterMm: endMm,
          targetLengthMm,
          targetCountPerStrand: targetCount ?? 55,
          claspLengthMm: claspMm,
          knotAllowanceMm: knotMm,
          strandCount: strands,
          sg,
        })
      : null;

    const out = $('ps-output');
    lastCopy = '';

    if (!res) {
      out.innerHTML = `<div class="notice-banner err">Enter valid positive dimensions, strand count (1–8), non-negative clasp/knot allowances, and SG (0.5–10.0). Target length must exceed clasp length.</div>`;
      return;
    }

    const w = res.estimatedTotalWeight;
    lastCopy = [
      `MineralAtlas Pearl Strand Specification · ${res.styleClassification}`,
      `Layout: ${res.isGraduated ? `Graduated ${res.endDiameterMm.toFixed(1)}–${res.centerDiameterMm.toFixed(1)} mm` : `Uniform ${res.centerDiameterMm.toFixed(1)} mm`} · ${res.strandCount} ${res.strandCount === 1 ? 'strand' : 'strands'}`,
      `Pearl Count: ${res.pearlCountPerStrand} per base strand (${res.totalPearlCount} total)`,
      `Finished Base Length: ${res.finishedLengthInches.toFixed(2)} in (${res.finishedLengthCm.toFixed(1)} cm / ${res.finishedLengthMm.toFixed(1)} mm)`,
      `Clasp: ${res.claspLengthMm.toFixed(1)} mm · Knots: ${res.totalKnotLengthMm.toFixed(1)} mm (${res.knotAllowanceMm.toFixed(2)} mm/knot)`,
      `Estimated Weight (excl. clasp): ${w.grams.toFixed(2)} g · ${w.carats.toFixed(1)} ct · ${w.pearlGrains.toFixed(1)} gr · ${w.momme.toFixed(2)} momme`,
      ...res.notes,
    ].join('\n');

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">${esc(res.styleClassification)}</div>
        <div class="metric-value mono">${res.totalPearlCount} pearls · ${res.finishedLengthInches.toFixed(2)}"</div>
        <div class="metric-sub mono">${res.finishedLengthCm.toFixed(1)} cm (${res.finishedLengthMm.toFixed(1)} mm) · ~${w.grams.toFixed(2)} g (~${w.carats.toFixed(1)} ct / ~${w.momme.toFixed(2)} momme)</div>
      </div>

      ${renderStrandSvg(res)}

      <div class="kv-list">
        <div class="kv-row"><span class="kv-label">Base Strand Count / Total</span><span class="kv-val mono">${res.pearlCountPerStrand} / ${res.totalPearlCount} pearls</span></div>
        <div class="kv-row"><span class="kv-label">Solved Diameter(s)</span><span class="kv-val mono">${res.isGraduated ? `${res.endDiameterMm.toFixed(2)} → ${res.centerDiameterMm.toFixed(2)} mm` : `${res.centerDiameterMm.toFixed(2)} mm uniform`}</span></div>
        <div class="kv-row"><span class="kv-label">Clasp / Total Knot Span</span><span class="kv-val mono">${res.claspLengthMm.toFixed(1)} mm / ${res.totalKnotLengthMm.toFixed(1)} mm</span></div>
        <div class="kv-row"><span class="kv-label">Estimated Weight (g / ct)</span><span class="kv-val mono">${w.grams.toFixed(2)} g · ${w.carats.toFixed(2)} ct</span></div>
        <div class="kv-row"><span class="kv-label">Estimated Weight (grains / momme / kan)</span><span class="kv-val mono">${w.pearlGrains.toFixed(1)} gr · ${w.momme.toFixed(3)} momme · ${w.kan.toFixed(5)} kan</span></div>
      </div>

      <div class="source-box">
        ${res.notes.map(n => `<div class="muted" style="margin-bottom:.25rem">• ${esc(n)}</div>`).join('')}
      </div>
    `;
  }

  container.querySelectorAll('[data-mode]').forEach(btn => {
    btn.onclick = () => {
      state.mode = btn.dataset.mode;
      container.querySelectorAll('[data-mode]').forEach(b => b.setAttribute('aria-pressed', String(b === btn)));
      render();
    };
  });
  container.querySelectorAll('[data-in]').forEach(btn => {
    btn.onclick = () => {
      const inches = Number(btn.dataset.in);
      if (state.lengthUnit === 'in') state.targetLength = String(inches);
      else if (state.lengthUnit === 'cm') state.targetLength = (inches * 2.54).toFixed(1);
      else state.targetLength = (inches * MM_PER_INCH).toFixed(1);
      $('ps-len').value = state.targetLength;
      render();
    };
  });
  $('ps-grad').addEventListener('change', e => { state.isGraduated = e.target.checked; render(); });
  $('ps-len-unit').onchange = e => {
    const mm = toMm(state.targetLength, state.lengthUnit) ?? 457.2;
    state.lengthUnit = e.target.value;
    state.targetLength = state.lengthUnit === 'in'
      ? decimal(mm / MM_PER_INCH, 2)
      : state.lengthUnit === 'cm' ? decimal(mm / 10, 1) : decimal(mm, 1);
    $('ps-len').value = state.targetLength;
    render();
  };
  $('ps-density').onchange = e => {
    state.densityId = e.target.value;
    if (e.target.value !== 'custom') {
      state.sg = getPearlDensity(e.target.value).sg.toFixed(2);
      $('ps-sg').value = state.sg;
    }
    render();
  };
  [['ps-len', 'targetLength'], ['ps-cnt', 'targetCount'], ['ps-center', 'centerDiam'], ['ps-end', 'endDiam'], ['ps-clasp', 'claspMm'], ['ps-knot', 'knotMm'], ['ps-strands', 'strandCount']]
    .forEach(([id, k]) => $(id).addEventListener('input', e => { state[k] = e.target.value; render(); }));
  $('ps-sg').addEventListener('input', e => { state.sg = e.target.value; state.densityId = 'custom'; $('ps-density').value = 'custom'; render(); });
  $('ps-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Strand specification copied'); };
  $('ps-reset').onclick = () => {
    state = { mode: 'LengthToCount', isGraduated: false, lengthUnit: 'in', targetLength: '18', targetCount: '55', centerDiam: '8.0', endDiam: '5.5', claspMm: '12.0', knotMm: '0.4', strandCount: '1', densityId: 'Akoya', sg: '2.73' };
    container.querySelectorAll('[data-mode]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.mode === state.mode)));
    $('ps-grad').checked = false; $('ps-len-unit').value = 'in'; $('ps-len').value = '18'; $('ps-cnt').value = '55';
    $('ps-center').value = '8.0'; $('ps-end').value = '5.5'; $('ps-clasp').value = '12.0'; $('ps-knot').value = '0.4';
    $('ps-strands').value = '1'; $('ps-density').value = 'Akoya'; $('ps-sg').value = '2.73';
    render();
  };

  render();
}
