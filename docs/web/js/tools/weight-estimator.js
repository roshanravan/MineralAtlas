import {
  WEIGHT_METHODS,
  WEIGHT_METHOD_SOURCES,
  ESTIMATE_NOTE,
  CUT_STYLES,
  ESTIMATOR_CUTS,
  ESTIMATOR_GEMS,
  GIRDLE_OPTIONS,
  BULGE_OPTIONS,
  CROWN_OPTIONS,
  CULET_OPTIONS,
  DOME_OPTIONS,
  BASE_OPTIONS,
  getCutById,
  getGemByName,
  gemMatchesQuery,
  defaultReverseProportions,
  formatInterval,
  decimal,
  estimateDigits,
  parseWeightNumber,
  formulaLabel,
  weightInput,
  solveWeightDimensionsDetailed,
  buildEstimateSummary,
  outlinePoints,
  profileDiagramOffsets,
} from '../engines/weight-engine.js';

const HISTORY_KEY = 'mineralatlas-web-weight-history-v2';
const FAVORITES_KEY = 'mineralatlas-web-weight-favorites-v1';
const RECENTS_KEY = 'mineralatlas-web-weight-recents-v1';

function readJson(key, fallback) {
  try {
    const raw = JSON.parse(localStorage.getItem(key) || 'null');
    return raw !== null ? raw : fallback;
  } catch {
    return fallback;
  }
}

function writeJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch {}
}

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderOutlineSvg(cut, activeField, mini = false) {
  const pts = outlinePoints(cut.outline);
  const size = mini ? 48 : 112;
  const pad = mini ? 4 : 6;
  const unit = size - pad * 2;
  const sx = x => (pad + x * unit).toFixed(2);
  const sy = y => (pad + y * unit).toFixed(2);
  const d = pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${sx(p[0])},${sy(p[1])}`).join(' ') + ' Z';

  if (mini) {
    return `<svg viewBox="0 0 ${size} ${size}" aria-hidden="true">
      <path d="${d}" fill="var(--accent-soft)" stroke="currentColor" stroke-width="1.5"/>
    </svg>`;
  }

  const lenHl = activeField === 'Length';
  const widHl = activeField === 'Width' && !cut.diameterBased;
  const lenLine = `<line x1="${sx(0.08)}" y1="${sy(0.5)}" x2="${sx(0.92)}" y2="${sy(0.5)}"
    stroke="${lenHl ? 'var(--accent)' : 'var(--muted)'}"
    stroke-opacity="${lenHl ? '1' : '0.6'}"
    stroke-width="${lenHl ? '2.5' : '1.2'}"
    ${lenHl ? '' : 'stroke-dasharray="5 4"'}/>`;
  const widLine = cut.diameterBased ? '' : `<line x1="${sx(0.5)}" y1="${sy(0.08)}" x2="${sx(0.5)}" y2="${sy(0.92)}"
    stroke="${widHl ? 'var(--accent)' : 'var(--muted)'}"
    stroke-opacity="${widHl ? '1' : '0.6'}"
    stroke-width="${widHl ? '2.5' : '1.2'}"
    ${widHl ? '' : 'stroke-dasharray="5 4"'}/>`;

  return `<svg viewBox="0 0 ${size} ${size}" role="img" aria-label="Top outline measurement schematic of ${esc(cut.label)}">
    <path d="${d}" fill="var(--accent-soft)" stroke="currentColor" stroke-width="1.6"/>
    ${lenLine}
    ${widLine}
  </svg>`;
}

function renderSideSvg(cut, fields, activeField) {
  const W = 160;
  const H = 112;
  const px = x => (x * W).toFixed(2);
  const py = y => (y * H).toFixed(2);
  const { girdle, bulge, crown, culet, dome, curvedBase } = profileDiagramOffsets(cut, fields);

  let body = '';
  if (cut.faceted) {
    const rim = 0.49 + crown;
    const bottom = rim + Math.max(0.008, 0.035 + girdle);
    const sidePath = (r, b, d, tip) =>
      `M${px(0.31)},${py(0.18)} L${px(0.69)},${py(0.18)} L${px(0.88)},${py(r)} L${px(0.88)},${py(b)} ` +
      `Q${px(0.68 + d)},${py(0.68)} ${px(0.5 + tip)},${py(0.87)} L${px(0.5 - tip)},${py(0.87)} ` +
      `Q${px(0.32 - d)},${py(0.68)} ${px(0.12)},${py(b)} L${px(0.12)},${py(r)} Z`;

    body = `
      <path d="${sidePath(0.49, 0.525, 0, 0)}" fill="none" stroke="currentColor" stroke-opacity="0.5" stroke-width="1.4" stroke-dasharray="6 5"/>
      <path d="${sidePath(rim, bottom, bulge, culet)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>
      <line x1="${px(0.12)}" y1="${py(rim)}" x2="${px(0.88)}" y2="${py(rim)}" stroke="var(--accent)" stroke-width="1.5"/>
      <line x1="${px(0.12)}" y1="${py(bottom)}" x2="${px(0.88)}" y2="${py(bottom)}" stroke="var(--accent)" stroke-width="1.5"/>
    `;
  } else if (cut.style === 'Cabochon') {
    const topY = 0.11 - dome;
    const baseCtrlY = curvedBase ? 1.0 : 0.70;
    const d = `M${px(0.11)},${py(0.70)} C${px(0.14)},${py(topY)} ${px(0.86)},${py(topY)} ${px(0.89)},${py(0.70)} ` +
      `Q${px(0.50)},${py(baseCtrlY)} ${px(0.11)},${py(0.70)} Z`;
    body = `<path d="${d}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>`;
  } else {
    const diameter = Math.min(W, H) * 0.68;
    const rx = (cut.method === 'Ellipsoid' ? 0.80 * W : diameter) / 2;
    const ry = (cut.method === 'Ellipsoid' ? diameter * 0.74 : diameter) / 2;
    body = `<ellipse cx="${(W / 2).toFixed(2)}" cy="${(H / 2).toFixed(2)}" rx="${rx.toFixed(2)}" ry="${ry.toFixed(2)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>`;
  }

  const depthLine = activeField === 'Depth'
    ? `<line x1="${px(0.95)}" y1="${py(0.17)}" x2="${px(0.95)}" y2="${py(0.87)}" stroke="var(--accent)" stroke-width="2.6"/>`
    : `<line x1="${px(0.95)}" y1="${py(0.17)}" x2="${px(0.95)}" y2="${py(0.87)}" stroke="var(--muted)" stroke-opacity="0.45" stroke-width="1.2" stroke-dasharray="4 3"/>`;

  return `<svg viewBox="0 0 ${W} ${H}" role="img" aria-label="Side profile measurement schematic">
    ${body}
    ${depthLine}
  </svg>`;
}

export function mount(container, ctx, options = {}) {
  const cabochonOnly = Boolean(options.cabochonOnly);
  const initialMode = options.initialMode === 'reverse' ? 'reverse' : 'forward';
  const SOURCED_SG_GEMS = ESTIMATOR_GEMS.filter(g => g.sg !== null && Number.isFinite(g.sg.representative));
  const SOURCED_SG_NAMES = new Set(SOURCED_SG_GEMS.map(g => g.name));
  const availableCuts = cabochonOnly ? ESTIMATOR_CUTS.filter(c => c.style === 'Cabochon') : ESTIMATOR_CUTS;
  const verifiedCuts = availableCuts.filter(c => c.method !== 'Unverified');
  const refOnlyCutsCount = availableCuts.length - verifiedCuts.length;
  const defaultCutId = cabochonOnly ? 'OvalCab' : 'Oval';
  const defaultCut = getCutById(defaultCutId);
  const defaultRev = defaultReverseProportions(defaultCut);

  let state = {
    mode: initialMode, // 'forward' | 'reverse'
    picker: null,    // null | 'gem' | 'cut'
    gemQuery: '',
    gemFilter: 'Sourced SG', // 'Sourced SG' | 'Favorites' | 'Recent'
    cutQuery: '',
    cutFilter: cabochonOnly ? 'Cabochon' : 'All',
    showReferenceCuts: false,
    activeField: null,
    showDetails: false,
    editingRecordId: null,
    // Exact Android WeightField map
    fields: {
      Gem: 'Sapphire',
      Cut: defaultCutId,
      Length: '8.00',
      Width: '6.00',
      Depth: cabochonOnly ? '3.50' : '3.80',
      Sg: '4',
      SgOverride: 'false',
      DiameterPair: 'false',
      Advanced: 'false',
      Girdle: 'Unknown',
      Bulge: 'Unknown',
      Crown: 'Unknown',
      Culet: 'Unknown',
      Dome: 'Unknown',
      Base: 'Unknown',
      Correction: '',
      Notes: '',
    },
    // Reverse solver state
    revUnknown: 'Overall',
    revTarget: '1.50',
    revRatio: String(defaultRev.ratio),
    revDepthPct: String(defaultRev.depthPercent),
    history: readJson(HISTORY_KEY, []),
    favorites: readJson(FAVORITES_KEY, ['Ruby', 'Sapphire', 'Emerald', 'Diamond']),
    recents: readJson(RECENTS_KEY, ['Sapphire', 'Ruby', 'Emerald']),
  };

  const titleText = cabochonOnly
    ? 'Cabochon Weight Estimator'
    : initialMode === 'reverse'
      ? 'Reverse Weight Calculator'
      : 'Gemstone Weight Estimator';
  const subtitleText = cabochonOnly
    ? `Dedicated cabochon weight estimator (Carmona & GIA normal/shallow single-dome formulas, Dome/Base diagrams, ${SOURCED_SG_GEMS.length} sourced-SG materials + Manual SG & Reverse solver).`
    : initialMode === 'reverse'
      ? `Solve target carat weight into exact L × W × D, missing depth, length, or width with < 10⁻⁹ forward verification across ${verifiedCuts.length} verified cuts and ${SOURCED_SG_GEMS.length} sourced-SG materials.`
      : `Full Android-parity mounted-stone estimator with ${verifiedCuts.length} verified cuts, ${SOURCED_SG_GEMS.length} sourced-SG materials (+ Manual SG override), interactive profile diagrams, paired diameters, and Reverse Dimension solver.`;

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Carmona (1998) · GIA (1988) · OpenStax Geometry</p>
        <h1>${titleText}</h1>
        <p class="muted">${subtitleText}</p>
      </div>
      <div class="chip-row" role="tablist" aria-label="Calculator mode">
        <button type="button" class="chip" id="we-mode-forward" aria-pressed="${initialMode === 'forward'}">Forward Weight</button>
        <button type="button" class="chip" id="we-mode-reverse" aria-pressed="${initialMode === 'reverse'}">Reverse Dimension Solver</button>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field">
            <label>Gemstone Material (${SOURCED_SG_GEMS.length} Sourced-SG Materials)</label>
            <button type="button" class="picker-trigger" id="we-open-gem">
              <span id="we-gem-trigger-text"></span>
              <span class="tag">Change</span>
            </button>
          </div>
          <div class="field">
            <label>${cabochonOnly ? `Cabochon Cut (${verifiedCuts.length} Verified Profiles)` : `Cut Shape &amp; Formula (${verifiedCuts.length} Verified Cuts)`}</label>
            <button type="button" class="picker-trigger" id="we-open-cut">
              <span id="we-cut-trigger-text"></span>
              <span class="tag">Change</span>
            </button>
          </div>
        </div>

        <div id="we-gem-meta" class="muted" style="font-size:.82rem;margin-top:.55rem"></div>
        <div id="we-diamond-guard" class="notice-banner warn" style="margin-top:.55rem" hidden></div>
        <div id="we-picker-host"></div>

        <div class="actions" style="justify-content:space-between;margin-top:.75rem">
          <div class="chip-row" role="group" aria-label="Complexity mode">
            <button type="button" class="chip" id="we-level-basic" aria-pressed="true">Basic</button>
            <button type="button" class="chip" id="we-level-advanced" aria-pressed="false">Advanced</button>
          </div>
          <span class="tag accent" id="we-method-badge"></span>
        </div>

        <div id="we-diagrams"></div>

        <div id="we-pair-wrap" hidden>
          <label class="toggle-row">
            <input type="checkbox" id="we-pair-cb">
            <span>Use maximum and minimum diameters</span>
          </label>
        </div>

        <div id="we-tapered-note" class="notice-banner warn" hidden>
          The end widths differ. A verified tapered-baguette model is unavailable.
        </div>

        <div id="we-forward-fields" class="form-grid" style="margin-top:.45rem">
          <div class="field">
            <label for="we-length" id="we-length-label">Length (mm)</label>
            <input id="we-length" type="text" inputmode="decimal" autocomplete="off">
          </div>
          <div class="field" id="we-width-wrap">
            <label for="we-width" id="we-width-label">Width (mm)</label>
            <input id="we-width" type="text" inputmode="decimal" autocomplete="off">
          </div>
          <div class="field" id="we-depth-wrap">
            <label for="we-depth">Total depth (mm)</label>
            <input id="we-depth" type="text" inputmode="decimal" autocomplete="off">
          </div>
        </div>

        <div id="we-reverse-fields" style="margin-top:.5rem" hidden>
          <div class="form-grid">
            <div class="field">
              <label for="we-rev-unknown">Solve For</label>
              <select id="we-rev-unknown">
                <option value="Overall">Overall dimensions (L × W × D)</option>
                <option value="Depth">Depth (mm)</option>
                <option value="Length">Length (mm)</option>
                <option value="Width">Width (mm)</option>
              </select>
            </div>
            <div class="field">
              <label for="we-rev-target">Target Carat Weight (ct)</label>
              <input id="we-rev-target" type="text" inputmode="decimal" autocomplete="off">
            </div>
          </div>
          <div class="form-grid" id="we-rev-prop-wrap" style="margin-top:.65rem">
            <div class="field" id="we-rev-ratio-wrap">
              <label for="we-rev-ratio">Length : Width ratio</label>
              <input id="we-rev-ratio" type="text" inputmode="decimal" autocomplete="off">
            </div>
            <div class="field" id="we-rev-depthpct-wrap">
              <label for="we-rev-depthpct">Depth % (of width)</label>
              <input id="we-rev-depthpct" type="text" inputmode="decimal" autocomplete="off">
            </div>
          </div>
          <div class="form-grid" id="we-rev-known-wrap" style="margin-top:.65rem" hidden>
            <div class="field" id="we-rev-l-wrap"><label for="we-rev-l" id="we-rev-l-label">Known Length (mm)</label><input id="we-rev-l" type="text" inputmode="decimal"></div>
            <div class="field" id="we-rev-w-wrap"><label for="we-rev-w">Known Width (mm)</label><input id="we-rev-w" type="text" inputmode="decimal"></div>
            <div class="field" id="we-rev-d-wrap"><label for="we-rev-d">Known Depth (mm)</label><input id="we-rev-d" type="text" inputmode="decimal"></div>
          </div>
        </div>

        <div class="form-grid" style="margin-top:.75rem">
          <div class="field" id="we-sg-wrap">
            <label for="we-sg">Specific gravity <span id="we-sg-override-tag"></span></label>
            <div class="actions" style="flex-wrap:nowrap">
              <input id="we-sg" type="text" inputmode="decimal" autocomplete="off">
              <button type="button" class="btn-sm" id="we-sg-restore" hidden title="Restore preset SG">Preset</button>
            </div>
          </div>
        </div>

        <div id="we-advanced-panel" class="panel" style="margin-top:.85rem" hidden>
          <div class="actions" style="justify-content:space-between;margin-bottom:.5rem">
            <strong style="font-size:.9rem">Advanced Profile &amp; Manual Adjustment</strong>
            <button type="button" class="btn-sm" id="we-reset-profile">Reset profile</button>
          </div>
          <div id="we-faceted-profiles" class="form-grid" hidden>
            <div class="field">
              <label for="we-girdle">Girdle thickness</label>
              <select id="we-girdle">${GIRDLE_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="we-bulge">Pavilion bulge</label>
              <select id="we-bulge">${BULGE_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="we-crown">Crown profile</label>
              <select id="we-crown">${CROWN_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="we-culet">Culet</label>
              <select id="we-culet">${CULET_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
          </div>
          <div id="we-cab-profiles" class="form-grid" hidden>
            <div class="field">
              <label for="we-dome">Dome profile</label>
              <select id="we-dome">${DOME_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="we-base">Base profile</label>
              <select id="we-base">${BASE_OPTIONS.map(o => `<option value="${o}">${o}</option>`).join('')}</select>
            </div>
          </div>
          <p id="we-profile-guidance" class="muted" style="font-size:.8rem;margin:.55rem 0 .65rem" hidden>
            Profile selections are visual guidance. The combined manual adjustment is the only numerical profile correction.
          </p>
          <div id="we-corr-wrap" hidden>
            <div class="field">
              <label for="we-corr" id="we-corr-label">Combined manual adjustment (%)</label>
              <div class="actions" style="flex-wrap:nowrap">
                <input id="we-corr" type="text" inputmode="decimal" placeholder="0" autocomplete="off">
                <button type="button" class="btn-sm" id="we-corr-sign" title="Change adjustment sign">± Sign</button>
              </div>
            </div>
            <div id="we-corr-bands" class="muted" style="font-size:.78rem;margin-top:.3rem"></div>
          </div>
        </div>

        <div class="field" style="margin-top:.8rem">
          <label for="we-notes">Notes (optional — included in copied summary &amp; saved history)</label>
          <textarea id="we-notes" rows="2" placeholder="Mounting type, client ref, girdle observations…"></textarea>
        </div>

        <div class="actions" style="margin-top:.85rem">
          <button type="button" class="btn primary" id="we-save-btn">Save estimate</button>
          <button type="button" class="btn" id="we-copy-btn">Copy estimate</button>
          <button type="button" class="btn" id="we-reset-btn">Reset all</button>
        </div>
      </div>

      <div>
        <div class="card" id="we-output"></div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.4rem">
            <h3 style="margin:0">Calculation History (<span id="we-hist-count">0</span>)</h3>
            <button type="button" class="btn-sm" id="we-clear-hist">Clear all</button>
          </div>
          <div id="we-history" class="history-list"></div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastSummary = '';
  let lastCarats = null;
  let lastReverseSolution = null;

  function syncInputsFromState() {
    const f = state.fields;
    $('we-length').value = f.Length;
    $('we-width').value = f.Width;
    $('we-depth').value = f.Depth;
    $('we-sg').value = f.Sg;
    $('we-corr').value = f.Correction;
    $('we-notes').value = f.Notes;
    $('we-pair-cb').checked = f.DiameterPair === 'true';
    $('we-girdle').value = f.Girdle || 'Unknown';
    $('we-bulge').value = f.Bulge || 'Unknown';
    $('we-crown').value = f.Crown || 'Unknown';
    $('we-culet').value = f.Culet || 'Unknown';
    $('we-dome').value = f.Dome || 'Unknown';
    $('we-base').value = f.Base || 'Unknown';
    $('we-rev-unknown').value = state.revUnknown;
    $('we-rev-target').value = state.revTarget;
    $('we-rev-ratio').value = state.revRatio;
    $('we-rev-depthpct').value = state.revDepthPct;
    $('we-rev-l').value = f.Length;
    $('we-rev-w').value = f.Width;
    $('we-rev-d').value = f.Depth;
  }

  function renderPicker() {
    const host = $('we-picker-host');
    if (!state.picker) {
      host.innerHTML = '';
      return;
    }

    if (state.picker === 'gem') {
      const favSet = new Set(state.favorites.filter(n => SOURCED_SG_NAMES.has(n)));
      let pool = SOURCED_SG_GEMS;
      if (state.gemFilter === 'Favorites') pool = SOURCED_SG_GEMS.filter(g => favSet.has(g.name));
      else if (state.gemFilter === 'Recent') pool = state.recents.filter(n => SOURCED_SG_NAMES.has(n)).map(n => getGemByName(n)).filter(Boolean);

      const visible = pool.filter(g => gemMatchesQuery(g, state.gemQuery));
      const rowsHtml = visible.length
        ? visible.map(g => {
            const selected = state.fields.Gem === g.name;
            const isFav = favSet.has(g.name);
            const sgText = `${formatInterval(g.sg)} SG`;
            const sub = [g.species, g.variety && g.variety !== g.name ? g.variety : null, g.materialLabel].filter(Boolean).join(' · ');
            return `
              <div class="picker-row ${selected ? 'is-selected' : ''}">
                <button type="button" class="picker-row-main" data-pick-gem="${esc(g.name)}">
                  <strong>${esc(g.name)}</strong>
                  <div class="muted" style="font-size:.76rem">${esc(sgText)}${sub ? ' · ' + esc(sub) : ''}</div>
                </button>
                <button type="button" class="btn-sm" data-fav-gem="${esc(g.name)}" aria-label="Toggle favorite ${esc(g.name)}">${isFav ? '★' : '☆'}</button>
              </div>
            `;
          }).join('')
        : `<p class="muted" style="font-size:.85rem;margin:.4rem 0">No sourced-SG gemstones match your search. Use <strong>Manual SG</strong> to enter any custom SG.</p>`;

      host.innerHTML = `
        <div class="picker-panel" role="region" aria-label="Gemstone catalog picker">
          <div class="actions" style="justify-content:space-between;margin-bottom:.5rem">
            <strong>Select Gemstone (${visible.length} of ${SOURCED_SG_GEMS.length} sourced-SG)</strong>
            <div class="actions">
              <button type="button" class="btn-sm primary" id="we-pick-manual-sg">Manual SG</button>
              <button type="button" class="btn-sm" id="we-close-picker">Close</button>
            </div>
          </div>
          <input type="search" id="we-gem-search" placeholder="Search ${SOURCED_SG_GEMS.length} sourced-SG gemstones, species, or aliases…" value="${esc(state.gemQuery)}">
          <div class="chip-row" style="margin-top:.55rem">
            ${['Sourced SG', 'Favorites', 'Recent'].map(f =>
              `<button type="button" class="chip" data-gem-filter="${f}" aria-pressed="${state.gemFilter === f}">${f}</button>`
            ).join('')}
          </div>
          <div class="picker-list">${rowsHtml}</div>
        </div>
      `;

      const searchEl = $('we-gem-search');
      searchEl.focus();
      searchEl.setSelectionRange(searchEl.value.length, searchEl.value.length);
      searchEl.addEventListener('input', e => { state.gemQuery = e.target.value; renderPicker(); });
      $('we-close-picker').onclick = () => { state.picker = null; renderPicker(); };
      $('we-pick-manual-sg').onclick = () => {
        state.fields.Gem = '';
        state.fields.SgOverride = 'false';
        state.picker = null;
        renderPicker();
        render();
      };
      host.querySelectorAll('[data-gem-filter]').forEach(btn => {
        btn.onclick = () => { state.gemFilter = btn.dataset.gemFilter; renderPicker(); };
      });
      host.querySelectorAll('[data-pick-gem]').forEach(btn => {
        btn.onclick = () => {
          const picked = getGemByName(btn.dataset.pickGem);
          if (!picked) return;
          state.fields.Gem = picked.name;
          state.fields.Sg = picked.sg ? decimal(picked.sg.representative) : '';
          state.fields.SgOverride = 'false';
          $('we-sg').value = state.fields.Sg;
          state.recents = [picked.name, ...state.recents.filter(n => n !== picked.name)].slice(0, 20);
          writeJson(RECENTS_KEY, state.recents);
          state.picker = null;
          renderPicker();
          render();
        };
      });
      host.querySelectorAll('[data-fav-gem]').forEach(btn => {
        btn.onclick = () => {
          const name = btn.dataset.favGem;
          state.favorites = state.favorites.includes(name)
            ? state.favorites.filter(n => n !== name)
            : [...state.favorites, name];
          writeJson(FAVORITES_KEY, state.favorites);
          renderPicker();
        };
      });
      return;
    }

    if (state.picker === 'cut') {
      const q = state.cutQuery.trim().toLowerCase();
      const cutPool = state.showReferenceCuts ? availableCuts : verifiedCuts;
      const visible = cutPool.filter(c =>
        (cabochonOnly || state.cutFilter === 'All' || c.style === state.cutFilter) &&
        (!q || c.label.toLowerCase().includes(q) || c.outline.toLowerCase().includes(q) || c.style.toLowerCase().includes(q))
      );

      const tilesHtml = visible.length
        ? visible.map(c => {
            const selected = state.fields.Cut === c.id;
            const mTag = c.method === 'Unverified'
              ? 'Reference only · no formula'
              : WEIGHT_METHODS[c.method].label;
            return `
              <button type="button" class="cut-tile ${selected ? 'is-selected' : ''}" data-pick-cut="${c.id}">
                ${renderOutlineSvg(c, null, true)}
                <span class="cut-tile-name">${esc(c.label)}</span>
                <span class="cut-tile-meta">${esc(mTag)}</span>
              </button>
            `;
          }).join('')
        : `<p class="muted" style="font-size:.85rem;margin:.4rem 0">No cuts match your search.</p>`;

      host.innerHTML = `
        <div class="picker-panel" role="region" aria-label="Cut shape picker">
          <div class="actions" style="justify-content:space-between;margin-bottom:.5rem">
            <strong>Select Cut Shape (${visible.length} of ${cutPool.length}${state.showReferenceCuts ? ' total' : ' verified'})</strong>
            <div class="actions">
              ${refOnlyCutsCount > 0 ? `<button type="button" class="btn-sm ${state.showReferenceCuts ? 'primary' : ''}" id="we-toggle-ref-cuts">${state.showReferenceCuts ? 'Verified formulas only' : `Show reference-only cuts (${refOnlyCutsCount})`}</button>` : ''}
              <button type="button" class="btn-sm" id="we-close-picker">Close</button>
            </div>
          </div>
          <input type="search" id="we-cut-search" placeholder="Search outlines &amp; cuts…" value="${esc(state.cutQuery)}">
          ${cabochonOnly ? '' : `<div class="chip-row" style="margin-top:.55rem">
            ${['All', ...CUT_STYLES].map(s =>
              `<button type="button" class="chip" data-cut-filter="${s}" aria-pressed="${state.cutFilter === s}">${s}</button>`
            ).join('')}
          </div>`}
          <div class="cut-grid">${tilesHtml}</div>
        </div>
      `;

      const searchEl = $('we-cut-search');
      searchEl.focus();
      searchEl.setSelectionRange(searchEl.value.length, searchEl.value.length);
      searchEl.addEventListener('input', e => { state.cutQuery = e.target.value; renderPicker(); });
      $('we-toggle-ref-cuts')?.addEventListener('click', () => {
        state.showReferenceCuts = !state.showReferenceCuts;
        renderPicker();
      });
      $('we-close-picker').onclick = () => { state.picker = null; renderPicker(); };
      host.querySelectorAll('[data-cut-filter]').forEach(btn => {
        btn.onclick = () => { state.cutFilter = btn.dataset.cutFilter; renderPicker(); };
      });
      host.querySelectorAll('[data-pick-cut]').forEach(btn => {
        btn.onclick = () => {
          state.fields.Cut = btn.dataset.pickCut;
          const cut = getCutById(state.fields.Cut);
          const props = defaultReverseProportions(cut);
          state.revRatio = String(props.ratio);
          state.revDepthPct = String(props.depthPercent);
          $('we-rev-ratio').value = state.revRatio;
          $('we-rev-depthpct').value = state.revDepthPct;
          state.activeField = null;
          state.picker = null;
          renderPicker();
          render();
        };
      });
    }
  }

  function renderDiagrams(cut) {
    const caption = cut.faceted
      ? 'Measurement axes: Length/Diameter, Width, and Total Depth (table to culet). Dashed line shows reference profile.'
      : cut.style === 'Cabochon'
        ? 'Measurement axes: Length/Diameter, Width, and Total Depth (dome apex to base).'
        : 'Measurement axes: full diameter or ellipsoid axes.';

    $('we-diagrams').innerHTML = `
      <div class="schematic-box">
        <div class="schematic-item">
          <span>Top view</span>
          ${renderOutlineSvg(cut, state.activeField, false)}
        </div>
        <div class="schematic-item">
          <span>Side view</span>
          ${renderSideSvg(cut, state.fields, state.activeField)}
        </div>
      </div>
      <p class="muted" style="font-size:.78rem;margin:0 0 .25rem">${caption}</p>
      <p class="muted" style="font-size:.74rem;margin:0 0 .5rem">Measurement schematic only · outline axes are illustrative, not facet geometry.</p>
    `;
  }

  function renderHistory() {
    $('we-hist-count').textContent = String(state.history.length);
    const host = $('we-history');
    if (!state.history.length) {
      host.innerHTML = `<p class="muted" style="font-size:.85rem;margin:0">Saved estimates will appear here. Click <strong>Save estimate</strong> to log calculations locally.</p>`;
      return;
    }
    host.innerHTML = state.history.map(item => {
      const cut = getCutById(item.fields.Cut);
      const gem = getGemByName(item.fields.Gem);
      const title = `${gem ? gem.name : 'Manual SG'} · ${cut.label}`;
      const when = new Date(item.time).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
      return `
        <div class="history-item">
          <div style="min-width:0;flex:1">
            <strong>${esc(title)}</strong>
            <div class="muted mono" style="font-size:.8rem">${when} · ${decimal(item.carats, 3)} ct</div>
            ${item.fields.Notes ? `<div class="muted" style="font-size:.78rem">${esc(item.fields.Notes)}</div>` : ''}
          </div>
          <div class="actions">
            <button type="button" class="btn-sm" data-hist-open="${item.id}">Open</button>
            <button type="button" class="btn-sm" data-hist-dup="${item.id}">Duplicate</button>
            <button type="button" class="btn-sm" data-hist-copy="${item.id}">Copy</button>
            <button type="button" class="btn-sm" data-hist-del="${item.id}" aria-label="Delete record">✕</button>
          </div>
        </div>
      `;
    }).join('');

    host.querySelectorAll('[data-hist-open]').forEach(btn => {
      btn.onclick = () => {
        const rec = state.history.find(h => String(h.id) === btn.dataset.histOpen);
        if (!rec) return;
        state.fields = { ...state.fields, ...rec.fields };
        state.editingRecordId = rec.id;
        state.mode = 'forward';
        syncInputsFromState();
        render();
        ctx.showToast('Loaded record for editing');
      };
    });
    host.querySelectorAll('[data-hist-dup]').forEach(btn => {
      btn.onclick = () => {
        const rec = state.history.find(h => String(h.id) === btn.dataset.histDup);
        if (!rec) return;
        state.fields = { ...state.fields, ...rec.fields };
        state.editingRecordId = null;
        state.mode = 'forward';
        syncInputsFromState();
        render();
        ctx.showToast('Duplicated record into calculator');
      };
    });
    host.querySelectorAll('[data-hist-copy]').forEach(btn => {
      btn.onclick = () => {
        const rec = state.history.find(h => String(h.id) === btn.dataset.histCopy);
        if (!rec) return;
        const cut = getCutById(rec.fields.Cut);
        const gem = getGemByName(rec.fields.Gem);
        const res = weightInput(rec.fields, cut, gem);
        const txt = res.valid
          ? buildEstimateSummary(rec.fields, cut, gem, res.estimate)
          : `${gem ? gem.name : 'Manual SG'} · ${cut.label} · ${decimal(rec.carats, 3)} ct`;
        ctx.copyText(txt, 'Saved estimate copied');
      };
    });
    host.querySelectorAll('[data-hist-del]').forEach(btn => {
      btn.onclick = () => {
        const id = Number(btn.dataset.histDel);
        state.history = state.history.filter(h => h.id !== id);
        if (state.editingRecordId === id) state.editingRecordId = null;
        writeJson(HISTORY_KEY, state.history);
        renderHistory();
        ctx.showToast('Record deleted');
      };
    });
  }

  function renderSources(cut, gem) {
    const items = [];
    const mSrc = WEIGHT_METHOD_SOURCES[cut.method];
    if (mSrc) items.push(mSrc);
    if (gem && gem.source && state.fields.SgOverride !== 'true' && cut.method !== 'AppraisalDiamond') {
      items.push(gem.source);
    }
    if (!items.length) return `<p class="muted" style="font-size:.78rem;margin:.75rem 0 0">${ESTIMATE_NOTE}</p>`;
    return `
      <div class="source-box">
        <strong style="display:block;margin-bottom:.35rem">Scientific References &amp; Scope</strong>
        ${items.map(s => `
          <div style="margin-bottom:.4rem">
            <strong>${esc(s.title)}</strong> · ${esc(s.author)} (${esc(s.date)})
            ${s.url ? ` · <a href="${esc(s.url)}" target="_blank" rel="noopener noreferrer">Reference</a>` : ''}
            <div class="muted">${esc(s.limitations)}</div>
          </div>
        `).join('')}
        <div class="muted" style="margin-top:.45rem;border-top:1px solid var(--line);padding-top:.45rem">${ESTIMATE_NOTE}</div>
      </div>
    `;
  }

  function render() {
    const cut = getCutById(state.fields.Cut);
    const gem = getGemByName(state.fields.Gem);
    const methodInfo = WEIGHT_METHODS[cut.method];
    const advanced = state.fields.Advanced === 'true';
    const paired = cut.diameterBased && state.fields.DiameterPair === 'true';
    const diamondModel = cut.method === 'AppraisalDiamond';
    const sphere = cut.method === 'Sphere';

    $('we-mode-forward').setAttribute('aria-pressed', String(state.mode === 'forward'));
    $('we-mode-reverse').setAttribute('aria-pressed', String(state.mode === 'reverse'));
    $('we-level-basic').setAttribute('aria-pressed', String(!advanced));
    $('we-level-advanced').setAttribute('aria-pressed', String(advanced));

    $('we-gem-trigger-text').textContent = gem ? gem.name : 'Manual SG';
    $('we-cut-trigger-text').textContent = cut.label;
    $('we-method-badge').textContent = methodInfo.label;

    if (gem) {
      const sub = [gem.species, gem.variety && gem.variety !== gem.name ? gem.variety : null, gem.materialLabel].filter(Boolean).join(' · ');
      const sgLine = gem.sg
        ? `Documented SG ${formatInterval(gem.sg)} · representative ${decimal(gem.sg.representative)}`
        : 'Verified SG unavailable. Enter a measured value.';
      $('we-gem-meta').innerHTML = `${esc(sub)}<br>${esc(sgLine)}`;
    } else {
      $('we-gem-meta').textContent = 'Manual specific gravity mode · enter a measured SG value.';
    }

    const guardEl = $('we-diamond-guard');
    if (diamondModel && (!gem || gem.name !== 'Diamond')) {
      guardEl.hidden = false;
      guardEl.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:.5rem;flex-wrap:wrap;width:100%">
          <span><strong>GIA Diamond Formula Active:</strong> Locks SG to Diamond (3.52) regardless of the selected material (${esc(gem ? gem.name : 'Manual SG')}).</span>
          <button type="button" class="btn-sm primary" id="we-sync-diamond-gem">Set material to Diamond</button>
        </div>
      `;
      guardEl.querySelector('#we-sync-diamond-gem')?.addEventListener('click', () => {
        const dia = getGemByName('Diamond');
        if (dia) {
          state.fields.Gem = dia.name;
          state.fields.Sg = dia.sg ? decimal(dia.sg.representative) : '3.52';
          state.fields.SgOverride = 'false';
          $('we-sg').value = state.fields.Sg;
          render();
        }
      });
    } else if (gem && gem.name === 'Diamond' && !cabochonOnly && (cut.id === 'Round' || cut.id === 'Oval')) {
      const targetDiaCut = cut.id === 'Round' ? 'DiamondRound' : 'DiamondOval';
      const targetLabel = cut.id === 'Round' ? 'GIA Round Diamond' : 'GIA Oval Diamond';
      guardEl.hidden = false;
      guardEl.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:.5rem;flex-wrap:wrap;width:100%">
          <span><strong>Diamond Tip:</strong> You are using a Carmona colored-stone coefficient on Diamond. Switch to the dedicated <strong>${targetLabel}</strong> formula?</span>
          <button type="button" class="btn-sm primary" id="we-switch-diamond-cut">Use ${targetLabel}</button>
        </div>
      `;
      guardEl.querySelector('#we-switch-diamond-cut')?.addEventListener('click', () => {
        state.fields.Cut = targetDiaCut;
        const nextCut = getCutById(targetDiaCut);
        const props = defaultReverseProportions(nextCut);
        state.revRatio = String(props.ratio);
        state.revDepthPct = String(props.depthPercent);
        $('we-rev-ratio').value = state.revRatio;
        $('we-rev-depthpct').value = state.revDepthPct;
        render();
      });
    } else {
      guardEl.hidden = true;
      guardEl.innerHTML = '';
    }

    renderDiagrams(cut);

    $('we-forward-fields').hidden = state.mode !== 'forward';
    $('we-reverse-fields').hidden = state.mode !== 'reverse';
    $('we-pair-wrap').hidden = !(state.mode === 'forward' && cut.diameterBased);
    $('we-tapered-note').hidden = cut.id !== 'TaperedBaguette';

    $('we-length-label').textContent = paired
      ? 'Maximum diameter (mm)'
      : cut.diameterBased ? 'Diameter (mm)' : 'Length (mm)';
    $('we-width-wrap').hidden = cut.diameterBased && !paired;
    $('we-width-label').textContent = paired ? 'Minimum diameter (mm)' : 'Width (mm)';
    $('we-depth-wrap').hidden = sphere;

    $('we-sg-wrap').hidden = diamondModel;
    const isOverridden = Boolean(gem && gem.sg && state.fields.SgOverride === 'true');
    $('we-sg-override-tag').textContent = isOverridden ? '(custom override)' : '';
    $('we-sg-restore').hidden = !isOverridden;

    // Advanced panel
    $('we-advanced-panel').hidden = !advanced;
    if (advanced) {
      $('we-faceted-profiles').hidden = !cut.faceted;
      $('we-cab-profiles').hidden = cut.style !== 'Cabochon';
      const showProfileNote = cut.faceted || cut.style === 'Cabochon';
      $('we-profile-guidance').hidden = !showProfileNote;
      $('we-reset-profile').hidden = !showProfileNote;
      $('we-corr-wrap').hidden = !methodInfo.hasCorrection;
      if (methodInfo.hasCorrection) {
        $('we-corr-label').textContent = `Combined manual adjustment (${methodInfo.correctionMin}% to +${methodInfo.correctionMax}%)`;
        $('we-corr-bands').textContent = cut.method === 'AppraisalDiamond'
          ? 'Permitted GIA diamond girdle bands: 0%, 2–4%, or 5–10%.'
          : cut.method === 'AppraisalCabochon'
            ? 'Permitted GIA cabochon bulge adjustment: 0% or 2–6%.'
            : 'Permitted Carmona profile adjustment: -25% to +40%.';
      }
    }

    // Reverse visibility
    if (state.mode === 'reverse') {
      const u = state.revUnknown;
      $('we-rev-prop-wrap').hidden = u !== 'Overall';
      $('we-rev-ratio-wrap').hidden = cut.diameterBased;
      $('we-rev-depthpct-wrap').hidden = sphere;
      $('we-rev-known-wrap').hidden = u === 'Overall';
      $('we-rev-l-wrap').hidden = u === 'Length';
      $('we-rev-l-label').textContent = cut.diameterBased ? 'Known Diameter (mm)' : 'Known Length (mm)';
      $('we-rev-w-wrap').hidden = cut.diameterBased || u === 'Width';
      $('we-rev-d-wrap').hidden = sphere || u === 'Depth';
    }

    const out = $('we-output');
    lastSummary = '';
    lastCarats = null;
    lastReverseSolution = null;

    if (state.mode === 'forward') {
      const res = weightInput(state.fields, cut, gem);
      if (!res.valid) {
        out.innerHTML = `<div class="notice-banner err">${esc(res.reason)}</div>${renderSources(cut, gem)}`;
        renderHistory();
        return;
      }
      const est = res.estimate;
      const summaryText = buildEstimateSummary(state.fields, cut, gem, est);
      lastSummary = summaryText;
      lastCarats = est.carats;

      const corr = (methodInfo.hasCorrection && advanced)
        ? (parseWeightNumber(state.fields.Correction) ?? 0)
        : 0;
      const dimSummary = sphere
        ? `Ø ${state.fields.Length} mm`
        : paired
          ? `Ø max/min ${state.fields.Length} / ${state.fields.Width} × ${state.fields.Depth} mm`
          : cut.diameterBased
            ? `Ø ${state.fields.Length} × ${state.fields.Depth} mm`
            : `${state.fields.Length} × ${state.fields.Width} × ${state.fields.Depth} mm`;

      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">Estimated Weight · ${esc(methodInfo.label)}</div>
          <div class="metric-value mono">${estimateDigits(est.carats)} ct</div>
          <div class="metric-sub mono">${estimateDigits(est.grams)} g · ${decimal(est.carats, 3)} ct exact · ${decimal(est.grains, 2)} gr</div>
        </div>
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Gemstone / SG</span><span class="kv-val">${esc(gem ? gem.name : 'Manual SG')}${diamondModel ? ' (GIA Diamond Formula)' : ` · SG ${esc(state.fields.Sg)}`}</span></div>
          <div class="kv-row"><span class="kv-label">Cut &amp; Dimensions</span><span class="kv-val">${esc(cut.label)} · ${esc(dimSummary)}</span></div>
          <div class="kv-row"><span class="kv-label">Formula</span><span class="kv-val mono" style="font-size:.82rem">${esc(formulaLabel(cut))}</span></div>
          <div class="kv-row"><span class="kv-label">Base weight (0% adj.)</span><span class="kv-val mono">${estimateDigits(est.base)} ct (${decimal(est.base, 3)} ct)</span></div>
          <div class="kv-row"><span class="kv-label">Combined manual adjustment</span><span class="kv-val mono">${corr > 0 ? '+' : ''}${decimal(corr)}%</span></div>
          ${est.range ? `<div class="kv-row"><span class="kv-label">SG-only range (${formatInterval(gem.sg)})</span><span class="kv-val mono">${estimateDigits(est.range.low)}–${estimateDigits(est.range.high)} ct</span></div>` : ''}
        </div>
        <div class="actions" style="margin-top:.5rem">
          <button type="button" class="btn-sm" id="we-toggle-details">${state.showDetails ? 'Hide calculation details' : 'Calculation details'}</button>
        </div>
        ${state.showDetails ? `<div class="telemetry-box" style="margin-top:.6rem">${esc(summaryText)}</div>` : ''}
        ${renderSources(cut, gem)}
      `;

      $('we-toggle-details').onclick = () => { state.showDetails = !state.showDetails; render(); };
    } else {
      // Reverse Dimension Solver
      if (cut.method === 'AppraisalDiamond' && gem && gem.species !== 'Diamond') {
        out.innerHTML = `<div class="notice-banner err">Use the diamond appraisal formula only for diamond.</div>${renderSources(cut, gem)}`;
        renderHistory();
        return;
      }
      if ((cut.method === 'Published' || cut.method === 'AppraisalCabochon') && gem && gem.species === 'Diamond') {
        out.innerHTML = `<div class="notice-banner err">This published coefficient is for colored stones. A diamond-specific estimate is unavailable for the selected cut.</div>${renderSources(cut, gem)}`;
        renderHistory();
        return;
      }

      const target = parseWeightNumber(state.revTarget);
      const ratio = parseWeightNumber(state.revRatio) ?? defaultReverseProportions(cut).ratio;
      const depthPct = parseWeightNumber(state.revDepthPct) ?? defaultReverseProportions(cut).depthPercent;
      const sg = diamondModel ? 1.0 : (parseWeightNumber(state.fields.Sg) ?? 0);
      const corr = (methodInfo.hasCorrection && advanced && state.fields.Correction.trim() !== '')
        ? parseWeightNumber(state.fields.Correction)
        : 0.0;
      if (corr === null) {
        out.innerHTML = `<div class="notice-banner err">Enter a valid signed percentage for the manual adjustment.</div>${renderSources(cut, gem)}`;
        renderHistory();
        return;
      }
      const kL = parseWeightNumber($('we-rev-l').value) ?? 8.0;
      const kW = cut.diameterBased ? kL : (parseWeightNumber($('we-rev-w').value) ?? 6.0);
      const kD = sphere ? kL : (parseWeightNumber($('we-rev-d').value) ?? 3.8);

      const res = solveWeightDimensionsDetailed(
        cut,
        state.revUnknown,
        target,
        { length: kL, width: kW, depth: kD, sg, correction: corr, sgRange: null },
        ratio,
        depthPct / 100.0
      );
      if (!res.valid) {
        out.innerHTML = `<div class="notice-banner err">${esc(res.reason)}</div>${renderSources(cut, gem)}`;
        renderHistory();
        return;
      }
      lastReverseSolution = res.spec;
      lastCarats = res.verifiedCarats;
      const s = res.spec;
      const dimOut = sphere
        ? `Ø ${s.length.toFixed(2)} mm`
        : cut.diameterBased
          ? `Ø ${s.length.toFixed(2)} × ${s.depth.toFixed(2)} mm`
          : `${s.length.toFixed(2)} × ${s.width.toFixed(2)} × ${s.depth.toFixed(2)} mm`;

      lastSummary = [
        `MineralAtlas · Reverse Dimension Solver · reference v1`,
        `${gem ? gem.name : 'Manual SG'} · ${cut.label}`,
        `Target: ${decimal(target, 3)} ct (verified ${decimal(res.verifiedCarats, 4)} ct · ${decimal(res.grams, 3)} g)`,
        `Solved dimensions: ${dimOut} (L:W ${res.ratio.toFixed(2)}:1 · Depth ${res.depthPercent.toFixed(1)}%)`,
        `Model: ${formulaLabel(cut)} · Adjustment: ${decimal(corr)}%`,
        ESTIMATE_NOTE,
      ].join('\n');

      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">Solved Dimensions · Target ${decimal(target, 3)} ct</div>
          <div class="metric-value mono">${esc(dimOut)}</div>
          <div class="metric-sub mono">Forward verification: ${res.verifiedCarats.toFixed(4)} ct (${res.grams.toFixed(3)} g · error &lt; 10⁻⁹)</div>
        </div>
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Length / Width / Depth</span><span class="kv-val mono">${s.length.toFixed(2)} / ${s.width.toFixed(2)} / ${s.depth.toFixed(2)} mm</span></div>
          <div class="kv-row"><span class="kv-label">Resulting L : W Ratio</span><span class="kv-val mono">${res.ratio.toFixed(2)} : 1</span></div>
          <div class="kv-row"><span class="kv-label">Depth % (of width)</span><span class="kv-val mono">${res.depthPercent.toFixed(1)}%</span></div>
          <div class="kv-row"><span class="kv-label">Combined manual adjustment</span><span class="kv-val mono">${corr > 0 ? '+' : ''}${decimal(corr)}%</span></div>
        </div>
        <div class="actions" style="margin-top:.55rem">
          <button type="button" class="btn-sm primary" id="we-apply-rev">Apply dimensions to Forward</button>
        </div>
        ${renderSources(cut, gem)}
      `;

      $('we-apply-rev').onclick = () => {
        if (!lastReverseSolution) return;
        state.fields.Length = lastReverseSolution.length.toFixed(2);
        state.fields.Width = lastReverseSolution.width.toFixed(2);
        state.fields.Depth = lastReverseSolution.depth.toFixed(2);
        state.fields.DiameterPair = 'false';
        state.mode = 'forward';
        syncInputsFromState();
        render();
        ctx.showToast('Solved dimensions applied to Forward mode');
      };
    }

    renderHistory();
  }

  // Wire events
  $('we-mode-forward').onclick = () => { state.mode = 'forward'; render(); };
  $('we-mode-reverse').onclick = () => { state.mode = 'reverse'; render(); };
  $('we-level-basic').onclick = () => { state.fields.Advanced = 'false'; render(); };
  $('we-level-advanced').onclick = () => { state.fields.Advanced = 'true'; render(); };
  $('we-open-gem').onclick = () => { state.picker = state.picker === 'gem' ? null : 'gem'; renderPicker(); };
  $('we-open-cut').onclick = () => { state.picker = state.picker === 'cut' ? null : 'cut'; renderPicker(); };

  const bindField = (id, key, activeName = null) => {
    const el = $(id);
    el.addEventListener('input', e => {
      state.fields[key] = e.target.value;
      if (key === 'Length') $('we-rev-l').value = e.target.value;
      if (key === 'Width') $('we-rev-w').value = e.target.value;
      if (key === 'Depth') $('we-rev-d').value = e.target.value;
      render();
    });
    if (activeName) {
      el.addEventListener('focus', () => { state.activeField = activeName; renderDiagrams(getCutById(state.fields.Cut)); });
    }
  };

  bindField('we-length', 'Length', 'Length');
  bindField('we-width', 'Width', 'Width');
  bindField('we-depth', 'Depth', 'Depth');
  bindField('we-corr', 'Correction');
  bindField('we-notes', 'Notes');

  $('we-sg').addEventListener('input', e => {
    state.fields.Sg = e.target.value;
    state.fields.SgOverride = 'true';
    render();
  });
  $('we-sg-restore').onclick = () => {
    const gem = getGemByName(state.fields.Gem);
    if (gem && gem.sg) {
      state.fields.Sg = decimal(gem.sg.representative);
      state.fields.SgOverride = 'false';
      $('we-sg').value = state.fields.Sg;
      render();
    }
  };

  $('we-pair-cb').addEventListener('change', e => {
    state.fields.DiameterPair = String(e.target.checked);
    if (e.target.checked && (!state.fields.Width || parseWeightNumber(state.fields.Width) > parseWeightNumber(state.fields.Length))) {
      state.fields.Width = state.fields.Length;
      $('we-width').value = state.fields.Width;
    }
    render();
  });

  ['Girdle', 'Bulge', 'Crown', 'Culet', 'Dome', 'Base'].forEach(k => {
    const id = `we-${k.toLowerCase()}`;
    $(id).addEventListener('change', e => { state.fields[k] = e.target.value; render(); });
  });

  $('we-reset-profile').onclick = () => {
    state.fields.Girdle = 'Unknown';
    state.fields.Bulge = 'Unknown';
    state.fields.Crown = 'Unknown';
    state.fields.Culet = 'Unknown';
    state.fields.Dome = 'Unknown';
    state.fields.Base = 'Unknown';
    state.fields.Correction = '';
    syncInputsFromState();
    render();
    ctx.showToast('Profile reset');
  };

  $('we-corr-sign').onclick = () => {
    const raw = (state.fields.Correction || '').trim();
    state.fields.Correction = raw.startsWith('-')
      ? raw.slice(1)
      : `-${raw.replace(/^\+/, '') || '0'}`;
    $('we-corr').value = state.fields.Correction;
    render();
  };

  $('we-rev-unknown').onchange = e => { state.revUnknown = e.target.value; render(); };
  $('we-rev-target').addEventListener('input', e => { state.revTarget = e.target.value; render(); });
  $('we-rev-ratio').addEventListener('input', e => { state.revRatio = e.target.value; render(); });
  $('we-rev-depthpct').addEventListener('input', e => { state.revDepthPct = e.target.value; render(); });
  ['we-rev-l', 'we-rev-w', 'we-rev-d'].forEach(id => $(id).addEventListener('input', render));

  $('we-copy-btn').onclick = () => {
    if (!lastSummary) { ctx.showToast('Complete a valid estimate first'); return; }
    ctx.copyText(lastSummary, 'Estimate copied to clipboard');
  };

  $('we-save-btn').onclick = () => {
    if (lastCarats === null) { ctx.showToast('Complete a valid estimate first'); return; }
    const now = Date.now();
    const id = state.editingRecordId || Math.max(now, ...state.history.map(h => h.id + 1));
    const snapshot = state.mode === 'reverse' && lastReverseSolution
      ? {
          ...state.fields,
          Length: lastReverseSolution.length.toFixed(2),
          Width: lastReverseSolution.width.toFixed(2),
          Depth: lastReverseSolution.depth.toFixed(2),
          DiameterPair: 'false',
        }
      : { ...state.fields };
    const record = { id, time: now, fields: snapshot, carats: lastCarats };
    state.history = [record, ...state.history.filter(h => h.id !== id)].slice(0, 30);
    state.editingRecordId = id;
    writeJson(HISTORY_KEY, state.history);
    renderHistory();
    ctx.showToast('Saved estimate to local history');
  };

  $('we-clear-hist').onclick = () => {
    state.history = [];
    state.editingRecordId = null;
    writeJson(HISTORY_KEY, []);
    renderHistory();
    ctx.showToast('History cleared');
  };

  $('we-reset-btn').onclick = () => {
    state.editingRecordId = null;
    state.fields = {
      Gem: 'Sapphire',
      Cut: 'Oval',
      Length: '8.00',
      Width: '6.00',
      Depth: '3.80',
      Sg: '4',
      SgOverride: 'false',
      DiameterPair: 'false',
      Advanced: 'false',
      Girdle: 'Unknown',
      Bulge: 'Unknown',
      Crown: 'Unknown',
      Culet: 'Unknown',
      Dome: 'Unknown',
      Base: 'Unknown',
      Correction: '',
      Notes: '',
    };
    state.revUnknown = 'Overall';
    state.revTarget = '1.50';
    state.revRatio = '1.33';
    state.revDepthPct = '60';
    syncInputsFromState();
    render();
    ctx.showToast('Calculator reset');
  };

  syncInputsFromState();
  render();
}
