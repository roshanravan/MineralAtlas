/**
 * MineralAtlas Web — Diamond Recut & Yield Planner (Scientifically Qualified Round Brilliant Workbench)
 * Exact read-only port of `DiamondRecutEngine.kt` & `DiamondRecutScreen.kt` (Modules 1–6, manual pricing).
 */

import {
  RECUT_CONSTANTS,
  BALANCED_TARGET_DEFAULT,
  RECUT_EXAM_OBSERVATIONS,
  OPTIONAL_RECUT_EXAMPLES,
  analyzeGeometry,
  evaluateScenario,
  solveMaxModeledRetentionWithinSelectedProportions,
  analyzeCommercialThreshold,
  evaluateFinancials,
} from '../engines/diamond-recut-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function profilePolygonPoints(p, cx, cy, scale) {
  const pts = [
    [-p.rTable, p.zTable],
    [p.rTable, p.zTable],
    [p.rGirdle, p.zGirdleTop],
    [p.rGirdle, p.zGirdleBot],
    [p.rCulet, p.zCulet],
    [-p.rCulet, p.zCulet],
    [-p.rGirdle, p.zGirdleBot],
    [-p.rGirdle, p.zGirdleTop],
  ];
  return pts.map(([r, z]) => `${(cx + r * scale).toFixed(1)},${(cy - z * scale).toFixed(1)}`).join(' ');
}

function renderOverlaySvg(orig, target) {
  if (!orig) return '';
  const w = 420;
  const h = 270;
  const maxR = Math.max(orig.rGirdle, target?.rGirdle || 0, 1);
  const maxZ = Math.max(orig.zTable, target?.zTable || 0, 0.5);
  const minZ = Math.min(orig.zCulet, target?.zCulet || 0, -0.5);
  const scale = Math.min((w * 0.40) / maxR, (h * 0.68) / Math.max(0.5, maxZ - minZ));
  const cx = w / 2;
  const cy = h * 0.58 + ((maxZ + minZ) * 0.5) * scale;

  return `
    <svg viewBox="0 0 ${w} ${h}" style="width:100%;max-width:440px;height:auto;display:block;margin:auto;background:var(--bg);border:1px solid var(--line);border-radius:.75rem" role="img" aria-label="2D idealized meridional diamond recut overlay">
      <line x1="20" y1="${cy.toFixed(1)}" x2="${w - 20}" y2="${cy.toFixed(1)}" stroke="var(--line)" stroke-dasharray="4 4"/>
      <line x1="${cx}" y1="48" x2="${cx}" y2="${h - 14}" stroke="var(--line)" stroke-dasharray="4 4"/>
      <polygon points="${profilePolygonPoints(orig, cx, cy, scale)}" fill="rgba(128,150,160,0.16)" stroke="var(--muted)" stroke-width="2" stroke-dasharray="5 3"/>
      ${target ? `<polygon points="${profilePolygonPoints(target, cx, cy, scale)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.4"/>` : ''}
      <text x="14" y="22" font-size="11" fill="var(--muted)">Dashed: Original (${orig.diameterMinorMm.toFixed(2)} mm · ${orig.totalDepthPct.toFixed(1)}%)</text>
      ${target ? `<text x="14" y="38" font-size="11" font-weight="700" fill="var(--accent)">Solid: Inscribed Target (${target.diameterMinorMm.toFixed(2)} mm · ${target.totalDepthPct.toFixed(1)}%)</text>` : ''}
    </svg>
  `;
}

export function mount(container, ctx) {
  const defaultState = () => ({
    mode: 'ADVANCED',
    scenarioKind: 'BALANCED_PROPORTIONS',
    weightCt: '1.00',
    dMinMm: '6.30',
    dMaxMm: '6.30',
    depthMm: '4.28',
    tablePct: '54.0',
    crownAngleDeg: '38.0',
    pavilionAngleDeg: '43.0',
    girdlePct: '4.0',
    culetPct: '1.5',
    targetTablePct: '57.0',
    targetCrownAngleDeg: '34.5',
    targetPavilionAngleDeg: '40.8',
    targetGirdlePct: '3.0',
    targetCuletPct: '0.0',
    thresholdCt: '0.70',
    origPricePerCt: '4200',
    finPricePerCt: '5800',
    recuttingCost: '350',
    labFee: '120',
    checkedObs: new Set(),
  });
  let state = defaultState();

  const num = v => {
    const s = String(v ?? '').trim();
    if (!s) return null;
    const n = Number(s);
    return Number.isFinite(n) ? n : null;
  };

  function render() {
    const input = {
      weightCt: num(state.weightCt),
      dMinMm: num(state.dMinMm),
      dMaxMm: num(state.dMaxMm),
      depthMm: num(state.depthMm),
      tablePct: num(state.tablePct),
      crownAngleDeg: num(state.crownAngleDeg),
      pavilionAngleDeg: num(state.pavilionAngleDeg),
      girdlePct: num(state.girdlePct),
      culetPct: num(state.culetPct) ?? 0,
    };
    const geom = analyzeGeometry(input, state.mode);
    let evalRes;
    if (state.scenarioKind === 'MAX_RETENTION_SELECTED') {
      evalRes = solveMaxModeledRetentionWithinSelectedProportions(input, state.mode);
    } else if (state.scenarioKind === 'USER_DEFINED') {
      evalRes = evaluateScenario(input, state.mode, {
        kind: 'USER_DEFINED',
        displayName: `User-Defined (${state.targetTablePct}% / ${state.targetCrownAngleDeg}° / ${state.targetPavilionAngleDeg}°)`,
        tablePct: num(state.targetTablePct) ?? 57,
        crownAngleDeg: num(state.targetCrownAngleDeg) ?? 34.5,
        pavilionAngleDeg: num(state.targetPavilionAngleDeg) ?? 40.8,
        girdlePct: num(state.targetGirdlePct) ?? 3.0,
        culetPct: num(state.targetCuletPct) ?? 0.0,
      });
    } else {
      evalRes = evaluateScenario(input, state.mode, BALANCED_TARGET_DEFAULT);
    }

    const thr = analyzeCommercialThreshold(input.weightCt, num(state.thresholdCt), evalRes);
    const fin = evaluateFinancials({
      originalWeightCt: input.weightCt,
      finishedWeightCt: evalRes.calibratedModeledWeightCt ?? null,
      originalMarketPricePerCtUsd: num(state.origPricePerCt),
      expectedFinishedPricePerCtUsd: num(state.finPricePerCt),
      recuttingCostUsd: num(state.recuttingCost) ?? 0,
      laboratoryFeeUsd: num(state.labFee) ?? 0,
      sensitivityLowWeightCt: evalRes.sensitivityRange?.lowWeightCt ?? null,
      sensitivityHighWeightCt: evalRes.sensitivityRange?.highWeightCt ?? null,
    });

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Round Brilliant Geometry &amp; Meridional LP · Scientifically Qualified Engine</p>
          <h1>Diamond Recut &amp; Yield Planner</h1>
          <p class="muted">Idealized 2D convex meridional containment, 57-facet polyhedron volume modeling (<code>K57 = 0.99806</code>), independent measurement sensitivity range, commercial weight thresholds &amp; manual financial break-even analysis.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="dr-copy">Copy Recut Report</button>
          <button type="button" class="btn-sm" id="dr-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <p class="sidebar-label" style="margin-top:0">Optional Benchmark Archetypes (GIA DDG-17 Reference Examples)</p>
        <div class="actions">
          ${OPTIONAL_RECUT_EXAMPLES.map((ex, i) => `<button type="button" class="btn-sm" data-rex="${i}">${esc(ex.name)}</button>`).join('')}
        </div>
      </section>

      <div class="grid-2" style="margin-bottom:1rem">
        <section class="card">
          <h2>1. Original Round Brilliant Measurements</h2>
          <div class="grid-2">
            <div class="field"><label for="dr-w">Actual Weight (ct)</label><input type="number" step="0.01" id="dr-w" value="${esc(state.weightCt)}"></div>
            <div class="field"><label for="dr-depth">Total Depth (mm)</label><input type="number" step="0.01" id="dr-depth" value="${esc(state.depthMm)}"></div>
            <div class="field"><label for="dr-dmin">D_min (mm)</label><input type="number" step="0.01" id="dr-dmin" value="${esc(state.dMinMm)}"></div>
            <div class="field"><label for="dr-dmax">D_max (mm)</label><input type="number" step="0.01" id="dr-dmax" value="${esc(state.dMaxMm)}"></div>
          </div>
          <div class="grid-3" style="margin-top:.55rem">
            <div class="field"><label for="dr-tbl">Table %</label><input type="number" step="0.5" id="dr-tbl" value="${esc(state.tablePct)}"></div>
            <div class="field"><label for="dr-ca">Crown Angle (°)</label><input type="number" step="0.1" id="dr-ca" value="${esc(state.crownAngleDeg)}"></div>
            <div class="field"><label for="dr-pa">Pavilion Angle (°)</label><input type="number" step="0.1" id="dr-pa" value="${esc(state.pavilionAngleDeg)}"></div>
            <div class="field"><label for="dr-g">Girdle %</label><input type="number" step="0.1" id="dr-g" value="${esc(state.girdlePct)}"></div>
            <div class="field"><label for="dr-c">Culet %</label><input type="number" step="0.1" id="dr-c" value="${esc(state.culetPct)}"></div>
          </div>

          <h3 style="margin-top:.95rem">2. Target Recut Scenario</h3>
          <div class="field">
            <label for="dr-scen">Scenario</label>
            <select id="dr-scen">
              <option value="BALANCED_PROPORTIONS" ${state.scenarioKind === 'BALANCED_PROPORTIONS' ? 'selected' : ''}>Balanced Proportions (57% / 34.5° / 40.8° / 3.0% G)</option>
              <option value="MAX_RETENTION_SELECTED" ${state.scenarioKind === 'MAX_RETENTION_SELECTED' ? 'selected' : ''}>Maximum Modeled Retention Within Selected Proportions</option>
              <option value="USER_DEFINED" ${state.scenarioKind === 'USER_DEFINED' ? 'selected' : ''}>User-Defined Target Proportions</option>
            </select>
          </div>
          ${state.scenarioKind === 'USER_DEFINED' ? `
            <div class="grid-3">
              <div class="field"><label for="dr-ttbl">Target Table %</label><input type="number" step="0.5" id="dr-ttbl" value="${esc(state.targetTablePct)}"></div>
              <div class="field"><label for="dr-tca">Target CA (°)</label><input type="number" step="0.1" id="dr-tca" value="${esc(state.targetCrownAngleDeg)}"></div>
              <div class="field"><label for="dr-tpa">Target PA (°)</label><input type="number" step="0.1" id="dr-tpa" value="${esc(state.targetPavilionAngleDeg)}"></div>
              <div class="field"><label for="dr-tg">Target Girdle %</label><input type="number" step="0.1" id="dr-tg" value="${esc(state.targetGirdlePct)}"></div>
              <div class="field"><label for="dr-tc">Target Culet %</label><input type="number" step="0.1" id="dr-tc" value="${esc(state.targetCuletPct)}"></div>
            </div>
          ` : ''}
        </section>

        <section class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.5rem;margin-bottom:.6rem">
            <h2 style="margin:0">Modeled Yield &amp; 2D Overlay</h2>
            <span class="badge ${evalRes.classification === 'MODELED_ESTIMATE' ? 'ok' : 'warn'}">${esc(evalRes.classification.replace('_', ' '))}</span>
          </div>

          ${evalRes.classification === 'MODELED_ESTIMATE' ? `
            ${renderOverlaySvg(evalRes.originalProfile, evalRes.inscribedTargetProfile)}
            <div class="result-grid" style="margin-top:.85rem">
              <div class="metric"><span class="metric-label">Calibrated Yield</span><strong class="metric-value">${evalRes.calibratedModeledWeightCt.toFixed(3)} ct</strong></div>
              <div class="metric"><span class="metric-label">Weight Retention</span><strong class="metric-value">${evalRes.retentionPct.toFixed(1)}%</strong></div>
              <div class="metric"><span class="metric-label">Material Loss</span><strong class="metric-value">-${evalRes.estimatedMaterialLossCt.toFixed(3)} ct</strong></div>
              <div class="metric"><span class="metric-label">Max Diameter</span><strong class="metric-value">${evalRes.maxModeledDiameterMm.toFixed(2)} mm</strong></div>
              <div class="metric"><span class="metric-label">Raw Density Est.</span><strong class="metric-value">${evalRes.rawDensityBasedWeightCt.toFixed(3)} ct</strong></div>
              <div class="metric"><span class="metric-label">Sensitivity Range</span><strong class="metric-value">${evalRes.sensitivityRange.lowWeightCt.toFixed(3)}–${evalRes.sensitivityRange.highWeightCt.toFixed(3)} ct</strong></div>
            </div>
          ` : `
            <div class="notice-banner err"><strong>CANNOT DETERMINE:</strong> ${esc(evalRes.reasonIfCannotDetermine)}</div>
          `}

          ${geom.warnings?.length ? `
            <div class="notice-banner warn" style="margin-top:.75rem">${geom.warnings.map(w => `<div>${esc(w)}</div>`).join('')}</div>
          ` : ''}
          ${geom.antiquePreservationAdvisory ? `
            <div class="notice-banner warn" style="margin-top:.55rem">${esc(geom.antiquePreservationAdvisory)}</div>
          ` : ''}
        </section>
      </div>

      <div class="grid-2">
        <section class="card">
          <h2>3. Commercial Weight Threshold</h2>
          <div class="field">
            <label for="dr-thr">Target Carat Threshold (ct)</label>
            <select id="dr-thr">
              ${RECUT_CONSTANTS.STANDARD_COMMERCIAL_THRESHOLDS_CT.map(t => `<option value="${t.toFixed(2)}" ${Math.abs(t - (num(state.thresholdCt) || 0.7)) < 0.005 ? 'selected' : ''}>${t.toFixed(2)} ct</option>`).join('')}
            </select>
          </div>
          <div class="source-box" style="margin-top:.5rem">
            <strong>${esc(thr.modeledCrossingClass.replace('_', ' '))}:</strong> ${esc(thr.summary)}
          </div>
        </section>

        <section class="card">
          <h2>4. Manual Financial Recut Analysis (USD)</h2>
          <div class="grid-2">
            <div class="field"><label for="dr-op">Original $/ct</label><input type="number" step="50" id="dr-op" value="${esc(state.origPricePerCt)}"></div>
            <div class="field"><label for="dr-fp">Expected Finished $/ct</label><input type="number" step="50" id="dr-fp" value="${esc(state.finPricePerCt)}"></div>
            <div class="field"><label for="dr-rc">Recutting Cost ($)</label><input type="number" step="25" id="dr-rc" value="${esc(state.recuttingCost)}"></div>
            <div class="field"><label for="dr-lf">Lab Fee ($)</label><input type="number" step="10" id="dr-lf" value="${esc(state.labFee)}"></div>
          </div>
          ${fin.classification === 'CALCULATED' ? `
            <div class="result-grid" style="margin-top:.75rem">
              <div class="metric"><span class="metric-label">Original Value</span><strong class="metric-value">$${fin.originalMarketValueUsd.toLocaleString('en-US', { minimumFractionDigits: 2 })}</strong></div>
              <div class="metric"><span class="metric-label">Finished Value</span><strong class="metric-value">$${fin.expectedFinishedMarketValueUsd.toLocaleString('en-US', { minimumFractionDigits: 2 })}</strong></div>
              <div class="metric"><span class="metric-label">Net Improvement</span><strong class="metric-value">${fin.netMarketImprovementUsd >= 0 ? '+' : ''}$${fin.netMarketImprovementUsd.toLocaleString('en-US', { minimumFractionDigits: 2 })}</strong></div>
              <div class="metric"><span class="metric-label">Break-Even $/ct</span><strong class="metric-value">$${fin.breakEvenFinishedPricePerCtUsd.toLocaleString('en-US', { minimumFractionDigits: 2 })}</strong></div>
            </div>
          ` : `<p class="muted">${esc(fin.errors.join(' '))}</p>`}
        </section>
      </div>

      <section class="card" style="margin-top:1rem">
        <h2>Physical Inspection Checklist &amp; Scientific Limitations</h2>
        <div class="grid-2">
          ${RECUT_EXAM_OBSERVATIONS.map(o => `
            <label class="toggle-row" style="align-items:flex-start">
              <input type="checkbox" data-obs="${o.key}" ${state.checkedObs.has(o.key) ? 'checked' : ''}>
              <span><strong>${esc(o.label)}</strong><br><span class="muted" style="font-size:.8rem;font-weight:400">${esc(o.guidance)}</span></span>
            </label>
          `).join('')}
        </div>
        <p class="muted" style="font-size:.82rem;margin-top:.65rem">${esc(RECUT_CONSTANTS.MODEL_NOT_3D_SCAN_NOTICE)} ${esc(RECUT_CONSTANTS.EMPIRICAL_LIMITATION_NOTICE)}</p>
      </section>
    `;

    const bind = (id, key) => {
      container.querySelector(`#${id}`)?.addEventListener('change', e => { state[key] = e.target.value; render(); });
    };
    bind('dr-w', 'weightCt'); bind('dr-depth', 'depthMm'); bind('dr-dmin', 'dMinMm'); bind('dr-dmax', 'dMaxMm');
    bind('dr-tbl', 'tablePct'); bind('dr-ca', 'crownAngleDeg'); bind('dr-pa', 'pavilionAngleDeg');
    bind('dr-g', 'girdlePct'); bind('dr-c', 'culetPct'); bind('dr-scen', 'scenarioKind');
    bind('dr-ttbl', 'targetTablePct'); bind('dr-tca', 'targetCrownAngleDeg'); bind('dr-tpa', 'targetPavilionAngleDeg');
    bind('dr-tg', 'targetGirdlePct'); bind('dr-tc', 'targetCuletPct'); bind('dr-thr', 'thresholdCt');
    bind('dr-op', 'origPricePerCt'); bind('dr-fp', 'finPricePerCt'); bind('dr-rc', 'recuttingCost'); bind('dr-lf', 'labFee');

    container.querySelectorAll('[data-rex]').forEach(b => b.addEventListener('click', () => {
      const ex = OPTIONAL_RECUT_EXAMPLES[Number(b.getAttribute('data-rex'))].input;
      state.weightCt = String(ex.weightCt);
      state.dMinMm = String(ex.dMinMm);
      state.dMaxMm = String(ex.dMaxMm);
      state.depthMm = String(ex.depthMm);
      state.tablePct = String(ex.tablePct);
      state.crownAngleDeg = String(ex.crownAngleDeg);
      state.pavilionAngleDeg = String(ex.pavilionAngleDeg);
      state.girdlePct = String(ex.girdlePct);
      state.culetPct = String(ex.culetPct);
      render();
    }));
    container.querySelectorAll('[data-obs]').forEach(cb => cb.addEventListener('change', e => {
      const k = cb.getAttribute('data-obs');
      if (e.target.checked) state.checkedObs.add(k);
      else state.checkedObs.delete(k);
    }));
    container.querySelector('#dr-copy')?.addEventListener('click', () => {
      const lines = [
        `Diamond Recut & Yield Planner (${evalRes.displayName})`,
        `Classification: ${evalRes.classification}`,
        `Original: ${state.weightCt} ct | ${state.dMinMm}×${state.dMaxMm}×${state.depthMm} mm | T ${state.tablePct}% / CA ${state.crownAngleDeg}° / PA ${state.pavilionAngleDeg}° / G ${state.girdlePct}%`,
      ];
      if (evalRes.classification === 'MODELED_ESTIMATE') {
        lines.push(`Calibrated Modeled Yield: ${evalRes.calibratedModeledWeightCt.toFixed(3)} ct (${evalRes.retentionPct.toFixed(1)}% retention, -${evalRes.estimatedMaterialLossCt.toFixed(3)} ct loss)`);
        lines.push(`Max Modeled Diameter: ${evalRes.maxModeledDiameterMm.toFixed(2)} mm | Sensitivity Range: ${evalRes.sensitivityRange.lowWeightCt.toFixed(3)}–${evalRes.sensitivityRange.highWeightCt.toFixed(3)} ct`);
      }
      lines.push(`Threshold (${state.thresholdCt} ct): ${thr.summary}`);
      if (fin.classification === 'CALCULATED') {
        lines.push(`Financials: Orig $${fin.originalMarketValueUsd} -> Fin $${fin.expectedFinishedMarketValueUsd} | Net $${fin.netMarketImprovementUsd} | Break-Even $${fin.breakEvenFinishedPricePerCtUsd}/ct`);
      }
      ctx.copyText(lines.join('\n'), 'Diamond recut report copied');
    });
    container.querySelector('#dr-reset')?.addEventListener('click', () => { state = defaultState(); render(); });
  }

  render();
  return () => {};
}
