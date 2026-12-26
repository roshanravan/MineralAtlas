import {
  ESTIMATOR_CUTS,
  GEMSTONE_SG_PRESETS,
  WEIGHT_METHODS,
  getCutById,
  getGemById,
  isDiameterBased,
  parsePositiveNumber,
  estimateWeight,
  solveWeightDimensions,
} from '../engines/weight-engine.js';

const HISTORY_KEY = 'mineralatlas-web-weight-history-v1';

function loadHistory() {
  try {
    const raw = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]');
    return Array.isArray(raw) ? raw.slice(0, 20) : [];
  } catch {
    return [];
  }
}

function saveHistory(list) {
  try {
    localStorage.setItem(HISTORY_KEY, JSON.stringify(list.slice(0, 20)));
  } catch {}
}

function schematicSvg(outline, style) {
  const top = outline === 'Round'
    ? `<circle cx="70" cy="48" r="36" fill="none" stroke="currentColor" stroke-width="2"/><line x1="34" y1="48" x2="106" y2="48" stroke="var(--accent)" stroke-dasharray="4 3" stroke-width="1.6"/>`
    : outline === 'Oval' || outline === 'Pear'
      ? `<ellipse cx="70" cy="48" rx="46" ry="30" fill="none" stroke="currentColor" stroke-width="2"/><line x1="24" y1="48" x2="116" y2="48" stroke="var(--accent)" stroke-dasharray="4 3" stroke-width="1.6"/><line x1="70" y1="18" x2="70" y2="78" stroke="var(--accent)" stroke-dasharray="4 3" stroke-width="1.6"/>`
      : `<rect x="26" y="20" width="88" height="56" rx="${outline === 'Octagon' ? 12 : 6}" fill="none" stroke="currentColor" stroke-width="2"/><line x1="26" y1="48" x2="114" y2="48" stroke="var(--accent)" stroke-dasharray="4 3" stroke-width="1.6"/><line x1="70" y1="20" x2="70" y2="76" stroke="var(--accent)" stroke-dasharray="4 3" stroke-width="1.6"/>`;

  const side = style === 'Cabochon'
    ? `<path d="M22,68 Q70,8 118,68 Z" fill="none" stroke="var(--accent)" stroke-width="2"/><line x1="70" y1="26" x2="70" y2="68" stroke="currentColor" stroke-dasharray="4 3" stroke-width="1.5"/>`
    : style === 'Bead' || style === 'Pearl'
      ? `<circle cx="70" cy="48" r="34" fill="none" stroke="var(--accent)" stroke-width="2"/><line x1="70" y1="14" x2="70" y2="82" stroke="currentColor" stroke-dasharray="4 3" stroke-width="1.5"/>`
      : `<polygon points="44,24 96,24 118,44 70,82 22,44" fill="none" stroke="var(--accent)" stroke-width="2"/><line x1="22" y1="44" x2="118" y2="44" stroke="var(--accent)" stroke-width="1.5"/><line x1="70" y1="24" x2="70" y2="82" stroke="currentColor" stroke-dasharray="4 3" stroke-width="1.5"/>`;

  return `
    <div class="schematic-box" aria-label="Illustrative measurement axes">
      <div class="schematic-item"><svg viewBox="0 0 140 96">${top}</svg><span>Top view (L / W)</span></div>
      <div class="schematic-item"><svg viewBox="0 0 140 96">${side}</svg><span>Side profile (Depth)</span></div>
    </div>
  `;
}

export function mount(container, ctx) {
  let state = {
    mode: 'forward', // 'forward' | 'reverse'
    cutId: 'Oval',
    gemId: 'sapphire',
    length: '8.00',
    width: '6.00',
    depth: '3.80',
    sg: '4.00',
    correction: '0',
    // reverse state
    unknown: 'Overall',
    targetCt: '1.50',
    ratio: '1.33',
    depthPct: '60',
    history: loadHistory(),
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Carmona (1998) &amp; GIA (1988)</p>
        <h1>Gemstone Weight Estimator</h1>
        <p class="muted">Forward mounted-stone weight estimation and Reverse Dimension solver with published shape coefficients.</p>
      </div>
      <div class="chip-row" role="tablist" aria-label="Calculator mode">
        <button type="button" class="chip" id="we-mode-forward" aria-pressed="true">Forward Weight</button>
        <button type="button" class="chip" id="we-mode-reverse" aria-pressed="false">Reverse Dimension Solver</button>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field">
            <label for="we-gem">Gemstone SG Preset</label>
            <select id="we-gem">${GEMSTONE_SG_PRESETS.map(g => `<option value="${g.id}">${g.name}${g.sg ? ` (SG ${g.sg.toFixed(2)})` : ''}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="we-cut">Cut Shape &amp; Formula</label>
            <select id="we-cut">${ESTIMATOR_CUTS.map(c => `<option value="${c.id}">${c.label}</option>`).join('')}</select>
          </div>
        </div>

        <div id="we-schematic"></div>

        <div id="we-forward-fields" class="form-grid">
          <div class="field">
            <label for="we-length" id="we-length-label">Length (mm)</label>
            <input id="we-length" type="number" step="0.01" min="0.01" max="1000" value="${state.length}">
          </div>
          <div class="field" id="we-width-wrap">
            <label for="we-width">Width (mm)</label>
            <input id="we-width" type="number" step="0.01" min="0.01" max="1000" value="${state.width}">
          </div>
          <div class="field" id="we-depth-wrap">
            <label for="we-depth">Total Depth (mm)</label>
            <input id="we-depth" type="number" step="0.01" min="0.01" max="1000" value="${state.depth}">
          </div>
        </div>

        <div id="we-reverse-fields" hidden>
          <div class="form-grid">
            <div class="field">
              <label for="we-unknown">Solve For</label>
              <select id="we-unknown">
                <option value="Overall">Overall Dimensions (L × W × D)</option>
                <option value="Depth">Missing Depth (mm)</option>
                <option value="Length">Missing Length (mm)</option>
                <option value="Width">Missing Width (mm)</option>
              </select>
            </div>
            <div class="field">
              <label for="we-target">Target Carat Weight (ct)</label>
              <input id="we-target" type="number" step="0.01" min="0.01" value="${state.targetCt}">
            </div>
          </div>
          <div class="form-grid" id="we-rev-prop-wrap" style="margin-top:.75rem">
            <div class="field" id="we-rev-ratio-wrap">
              <label for="we-ratio">Length : Width Ratio</label>
              <input id="we-ratio" type="number" step="0.01" min="1.0" value="${state.ratio}">
            </div>
            <div class="field" id="we-rev-depthpct-wrap">
              <label for="we-depthpct">Depth % (of Width)</label>
              <input id="we-depthpct" type="number" step="1" min="10" max="150" value="${state.depthPct}">
            </div>
          </div>
          <div class="form-grid" id="we-rev-known-wrap" style="margin-top:.75rem" hidden>
            <div class="field" id="we-rev-l-wrap"><label for="we-rev-l">Known Length (mm)</label><input id="we-rev-l" type="number" step="0.01" value="${state.length}"></div>
            <div class="field" id="we-rev-w-wrap"><label for="we-rev-w">Known Width (mm)</label><input id="we-rev-w" type="number" step="0.01" value="${state.width}"></div>
            <div class="field" id="we-rev-d-wrap"><label for="we-rev-d">Known Depth (mm)</label><input id="we-rev-d" type="number" step="0.01" value="${state.depth}"></div>
          </div>
        </div>

        <div class="form-grid" style="margin-top:.8rem">
          <div class="field" id="we-sg-wrap">
            <label for="we-sg">Specific Gravity (SG)</label>
            <input id="we-sg" type="number" step="0.01" min="0.01" max="30" value="${state.sg}">
          </div>
          <div class="field" id="we-corr-wrap">
            <label for="we-corr" id="we-corr-label">Profile / Girdle Adjustment (%)</label>
            <input id="we-corr" type="number" step="1" value="${state.correction}">
          </div>
        </div>

        <div class="actions" style="margin-top:1rem">
          <button type="button" class="btn primary" id="we-save-btn">Save to History</button>
          <button type="button" class="btn" id="we-copy-btn">Copy Summary</button>
          <button type="button" class="btn" id="we-reset-btn">Reset</button>
        </div>
      </div>

      <div>
        <div class="card" id="we-output"></div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.35rem">
            <h3 style="margin:0">Local Calculation History</h3>
            <button type="button" class="btn-sm" id="we-clear-hist">Clear</button>
          </div>
          <div id="we-history" class="history-list"></div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  $('we-gem').value = state.gemId;
  $('we-cut').value = state.cutId;

  let lastSummary = '';
  let lastValidRecord = null;

  function render() {
    const cut = getCutById(state.cutId);
    const gem = getGemById(state.gemId);
    const round = isDiameterBased(cut);
    const sphere = cut.method === 'Sphere';
    const diamondModel = cut.method === 'AppraisalDiamond';
    const methodInfo = WEIGHT_METHODS[cut.method];

    $('we-mode-forward').setAttribute('aria-pressed', String(state.mode === 'forward'));
    $('we-mode-reverse').setAttribute('aria-pressed', String(state.mode === 'reverse'));
    $('we-forward-fields').hidden = state.mode !== 'forward';
    $('we-reverse-fields').hidden = state.mode !== 'reverse';
    $('we-schematic').innerHTML = schematicSvg(cut.outline, cut.style);

    $('we-length-label').textContent = round ? 'Diameter (mm)' : 'Length (mm)';
    $('we-width-wrap').hidden = round;
    $('we-depth-wrap').hidden = sphere;
    $('we-sg-wrap').hidden = diamondModel;

    const allowsCorr = methodInfo.correctionMin !== 0 || methodInfo.correctionMax !== 0;
    $('we-corr-wrap').hidden = !allowsCorr;
    if (allowsCorr) {
      $('we-corr-label').textContent = `Profile / Girdle Adj. (${methodInfo.correctionMin}% to +${methodInfo.correctionMax}%)`;
    }

    if (state.mode === 'reverse') {
      const u = state.unknown;
      $('we-rev-prop-wrap').hidden = u !== 'Overall';
      $('we-rev-ratio-wrap').hidden = round;
      $('we-rev-depthpct-wrap').hidden = sphere;
      $('we-rev-known-wrap').hidden = u === 'Overall';
      $('we-rev-l-wrap').hidden = u === 'Length';
      $('we-rev-w-wrap').hidden = round || u === 'Width';
      $('we-rev-d-wrap').hidden = sphere || u === 'Depth';
    }

    const sgVal = diamondModel ? 1.0 : parsePositiveNumber(state.sg);
    const corrVal = allowsCorr ? (parsePositiveNumber(state.correction) ?? 0) : 0;
    const sgRange = (!diamondModel && gem.low != null && gem.high != null && Math.abs((sgVal || 0) - gem.sg) < 0.005)
      ? { low: gem.low, high: gem.high } : null;

    const out = $('we-output');
    lastValidRecord = null;
    lastSummary = '';

    // Guardrail parity with WeightEstimator.kt
    if (diamondModel && gem.species && gem.species !== 'Diamond') {
      out.innerHTML = `<div class="notice-banner err">Use the GIA diamond appraisal formula only for Diamond (selected preset: ${gem.name}).</div>`;
      return;
    }
    if ((cut.method === 'Published' || cut.method === 'AppraisalCabochon') && gem.species === 'Diamond') {
      out.innerHTML = `<div class="notice-banner warn">For Diamond, select <strong>Diamond round brilliant (GIA)</strong> or <strong>Diamond oval brilliant (GIA)</strong> rather than colored-stone Carmona coefficients.</div>`;
      return;
    }

    if (state.mode === 'forward') {
      const L = parsePositiveNumber(state.length);
      const W = round ? L : parsePositiveNumber(state.width);
      const D = sphere ? L : parsePositiveNumber(state.depth);
      const res = estimateWeight(cut, { length: L, width: W, depth: D, sg: sgVal, correction: corrVal, sgRange });
      if (!res.valid) {
        out.innerHTML = `<div class="notice-banner err">${res.reason}</div>`;
        return;
      }
      const rangeLine = res.range
        ? `<div class="kv-row"><span class="kv-label">SG Interval Range (${gem.low.toFixed(2)}–${gem.high.toFixed(2)})</span><span class="kv-val mono">${res.range.low.toFixed(2)} – ${res.range.high.toFixed(2)} ct</span></div>`
        : '';
      const dimLabel = sphere ? `Ø ${L.toFixed(2)} mm` : round ? `Ø ${L.toFixed(2)} × ${D.toFixed(2)} mm` : `${L.toFixed(2)} × ${W.toFixed(2)} × ${D.toFixed(2)} mm`;
      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">Estimated Weight (${res.method.label})</div>
          <div class="metric-value mono">${res.carats.toFixed(2)} ct</div>
          <div class="metric-sub mono">${res.grams.toFixed(3)} g · ${res.grains.toFixed(2)} gr</div>
        </div>
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Gemstone / SG</span><span class="kv-val">${gem.name}${diamondModel ? ' (GIA Diamond Formula)' : ` · SG ${sgVal.toFixed(2)}`}</span></div>
          <div class="kv-row"><span class="kv-label">Cut &amp; Dimensions</span><span class="kv-val">${cut.label} · ${dimLabel}</span></div>
          <div class="kv-row"><span class="kv-label">Shape Coefficient</span><span class="kv-val mono">${res.coeff.toFixed(5)}</span></div>
          <div class="kv-row"><span class="kv-label">Base Weight (0% adj.)</span><span class="kv-val mono">${res.base.toFixed(3)} ct</span></div>
          ${corrVal !== 0 ? `<div class="kv-row"><span class="kv-label">Manual Adjustment</span><span class="kv-val mono">${corrVal > 0 ? '+' : ''}${corrVal}%</span></div>` : ''}
          ${rangeLine}
        </div>
        <p class="muted" style="font-size:.82rem;margin-bottom:0"><strong>Reference:</strong> ${res.method.source}. ${res.method.limitation}</p>
      `;
      lastSummary = `MineralAtlas Weight Estimate\n${gem.name} · ${cut.label}\nDimensions: ${dimLabel}${diamondModel ? '' : ` · SG ${sgVal.toFixed(2)}`}${corrVal ? ` · Adj ${corrVal > 0 ? '+' : ''}${corrVal}%` : ''}\nEstimated Weight: ${res.carats.toFixed(2)} ct (${res.grams.toFixed(3)} g)\nMethod: ${res.method.label} (coeff ${res.coeff.toFixed(5)})`;
      lastValidRecord = {
        mode: 'Forward',
        label: `${res.carats.toFixed(2)} ct · ${gem.name} (${cut.label})`,
        detail: `${dimLabel}${diamondModel ? '' : ` · SG ${sgVal.toFixed(2)}`}`,
        ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      };
    } else {
      const target = parsePositiveNumber(state.targetCt);
      const ratio = parsePositiveNumber(state.ratio) ?? cut.defaultRatio;
      const depthPct = parsePositiveNumber(state.depthPct) ?? cut.defaultDepthPct;
      const knownL = parsePositiveNumber($('we-rev-l').value) ?? 8.0;
      const knownW = round ? knownL : (parsePositiveNumber($('we-rev-w').value) ?? 6.0);
      const knownD = sphere ? knownL : (parsePositiveNumber($('we-rev-d').value) ?? 3.8);
      const res = solveWeightDimensions(
        cut, state.unknown, target,
        { length: knownL, width: knownW, depth: knownD, sg: sgVal, correction: corrVal },
        ratio, depthPct / 100.0
      );
      if (!res.valid) {
        out.innerHTML = `<div class="notice-banner err">${res.reason}</div>`;
        return;
      }
      const s = res.spec;
      const dimOut = sphere
        ? `Ø ${s.length.toFixed(2)} mm`
        : round
          ? `Ø ${s.length.toFixed(2)} × ${s.depth.toFixed(2)} mm`
          : `${s.length.toFixed(2)} × ${s.width.toFixed(2)} × ${s.depth.toFixed(2)} mm`;
      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">Solved Dimensions (Target ${target.toFixed(2)} ct)</div>
          <div class="metric-value mono">${dimOut}</div>
          <div class="metric-sub mono">Forward check: ${res.verifiedCarats.toFixed(4)} ct (${res.grams.toFixed(3)} g)</div>
        </div>
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Length / Width / Depth</span><span class="kv-val mono">${s.length.toFixed(2)} / ${s.width.toFixed(2)} / ${s.depth.toFixed(2)} mm</span></div>
          <div class="kv-row"><span class="kv-label">Resulting L:W Ratio</span><span class="kv-val mono">${res.ratio.toFixed(2)} : 1</span></div>
          <div class="kv-row"><span class="kv-label">Depth % (of Width)</span><span class="kv-val mono">${res.depthPercent.toFixed(1)}%</span></div>
          <div class="kv-row"><span class="kv-label">Method</span><span class="kv-val">${res.method.label}</span></div>
        </div>
        <p class="muted" style="font-size:.82rem;margin-bottom:0"><strong>Verification:</strong> Forward round-trip error &lt; 10⁻⁹. ${res.method.limitation}</p>
      `;
      lastSummary = `MineralAtlas Reverse Dimension Solve\nTarget: ${target.toFixed(2)} ct · ${gem.name} · ${cut.label}\nSolved Dimensions: ${dimOut} (Ratio ${res.ratio.toFixed(2)}:1, Depth ${res.depthPercent.toFixed(1)}%)\nMethod: ${res.method.label}`;
      lastValidRecord = {
        mode: 'Reverse',
        label: `${dimOut} → ${target.toFixed(2)} ct`,
        detail: `${gem.name} · ${cut.label}`,
        ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      };
    }

    renderHistory();
  }

  function renderHistory() {
    const host = $('we-history');
    if (!state.history.length) {
      host.innerHTML = `<p class="muted" style="font-size:.85rem;margin:0">No saved estimates yet. Click <strong>Save to History</strong> to log a calculation locally.</p>`;
      return;
    }
    host.innerHTML = state.history.map(item => `
      <div class="history-item">
        <div><strong>${item.label}</strong><div class="muted" style="font-size:.8rem">${item.mode} · ${item.detail}</div></div>
        <span class="tag">${item.ts}</span>
      </div>
    `).join('');
  }

  $('we-mode-forward').onclick = () => { state.mode = 'forward'; render(); };
  $('we-mode-reverse').onclick = () => { state.mode = 'reverse'; render(); };

  $('we-gem').onchange = e => {
    state.gemId = e.target.value;
    const gem = getGemById(state.gemId);
    if (gem.sg != null) {
      state.sg = gem.sg.toFixed(2);
      $('we-sg').value = state.sg;
    }
    if (gem.species === 'Diamond' && !state.cutId.startsWith('Diamond')) {
      state.cutId = 'DiamondRound';
      $('we-cut').value = state.cutId;
    } else if (gem.species !== 'Diamond' && state.cutId.startsWith('Diamond')) {
      state.cutId = 'Oval';
      $('we-cut').value = state.cutId;
    }
    render();
  };

  $('we-cut').onchange = e => {
    state.cutId = e.target.value;
    const cut = getCutById(state.cutId);
    state.ratio = String(cut.defaultRatio);
    state.depthPct = String(cut.defaultDepthPct);
    $('we-ratio').value = state.ratio;
    $('we-depthpct').value = state.depthPct;
    if (cut.method === 'AppraisalDiamond' && state.gemId !== 'diamond') {
      state.gemId = 'diamond';
      $('we-gem').value = 'diamond';
    }
    render();
  };

  const bindInput = (id, key) => {
    $(id).addEventListener('input', e => { state[key] = e.target.value; render(); });
  };
  bindInput('we-length', 'length');
  bindInput('we-width', 'width');
  bindInput('we-depth', 'depth');
  bindInput('we-sg', 'sg');
  bindInput('we-corr', 'correction');
  bindInput('we-target', 'targetCt');
  bindInput('we-ratio', 'ratio');
  bindInput('we-depthpct', 'depthPct');
  $('we-unknown').onchange = e => { state.unknown = e.target.value; render(); };
  ['we-rev-l', 'we-rev-w', 'we-rev-d'].forEach(id => $(id).addEventListener('input', render));

  $('we-copy-btn').onclick = () => {
    if (!lastSummary) { ctx.showToast('Complete a valid estimate first'); return; }
    ctx.copyText(lastSummary, 'Weight estimate copied');
  };
  $('we-save-btn').onclick = () => {
    if (!lastValidRecord) { ctx.showToast('Complete a valid estimate first'); return; }
    state.history = [lastValidRecord, ...state.history].slice(0, 20);
    saveHistory(state.history);
    renderHistory();
    ctx.showToast('Saved to local history');
  };
  $('we-clear-hist').onclick = () => {
    state.history = [];
    saveHistory([]);
    renderHistory();
    ctx.showToast('History cleared');
  };
  $('we-reset-btn').onclick = () => {
    state.length = '8.00'; state.width = '6.00'; state.depth = '3.80';
    state.correction = '0'; state.targetCt = '1.50';
    $('we-length').value = state.length; $('we-width').value = state.width;
    $('we-depth').value = state.depth; $('we-corr').value = state.correction;
    $('we-target').value = state.targetCt;
    render();
  };

  render();
}
