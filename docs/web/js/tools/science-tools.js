/**
 * MineralAtlas Web — Full-Parity Pure Scientific Calculator Tools
 * Exports mount functions for:
 *   - mountParcelCalculator   (calc.parcel)
 *   - mountSpecificGravity    (calc.specific_gravity)
 *   - mountBirefringence      (calc.birefringence)
 *   - mountCriticalAngle      (calc.critical_angle)
 *   - mountUnitConverter      (calc.units)
 *   - mountSpectroscopyUnits  (lab.spectroscopy_units)
 */

import {
  hydrostaticGravity,
  waterDensityAtCelsius,
  HEAVY_LIQUID_PRESETS,
  matchGravityCatalog,
  birefringence,
  criticalAngle,
  analyzeOpticalSurface,
  UNIT_FAMILIES,
  convertUnit,
  MELEE_SIEVE_TABLE,
  parcelWeight,
  OPTICAL_CENTER_PRESETS,
  fromWavelengthNm,
  fromWavenumberCm1,
  fromEnergyEv,
  ramanShiftCm1,
  scatteredWavelengthNm,
  decimal,
  parseWeightNumber,
} from '../engines/science-engine.js';
import { formatInterval } from '../engines/weight-engine.js';

const PARCEL_HISTORY_KEY = 'mineralatlas-web-parcel-history-v1';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ── 1. MELEE & PARCEL CALCULATOR (calc.parcel) ───────────────────────────────
export function mountParcelCalculator(container, ctx) {
  let groups = [{ count: '10', carats: '0.024' }];
  let revTotal = '';
  let revPerStone = '0.024';
  let showSieveTable = false;
  let history = (() => {
    try { return JSON.parse(localStorage.getItem(PARCEL_HISTORY_KEY) || '[]'); } catch { return []; }
  })();

  const quickSieves = ['#0', '#4', '#7', '#10', '#14', '#18']
    .map(code => MELEE_SIEVE_TABLE.find(e => e.sieve === code))
    .filter(Boolean);

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Carmona / GIA Melee Sieve Table (#000–#20)</p>
        <h1>Melee &amp; Parcel Calculator</h1>
        <p class="muted">Multi-group parcel carat summation, international melee sieve quick-fill, and reverse stone-count estimation.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <p class="muted" style="font-size:.84rem;margin-top:0">Quick Melee Sieve Reference (tap to fill Group 1 &amp; Reverse per-stone carat):</p>
        <div class="chip-row" style="margin-bottom:.75rem">
          ${quickSieves.map(s => `<button type="button" class="chip" data-sieve="${s.sieve}">${s.sieve} (${decimal(s.midMm, 2)} mm · ${s.approxCt} ct)</button>`).join('')}
        </div>

        <div id="pc-groups"></div>

        <div class="actions" style="margin-top:.75rem">
          <button type="button" class="btn-sm" id="pc-add">Add group</button>
          <button type="button" class="btn-sm" id="pc-remove">Remove last group</button>
          <button type="button" class="btn-sm" id="pc-sieve-toggle">All 29 Sieve Sizes</button>
          <button type="button" class="btn-sm" id="pc-reset">Reset</button>
        </div>

        <div id="pc-sieve-wrap" class="table-wrap" style="margin-top:.85rem;max-height:240px;overflow-y:auto" hidden>
          <table>
            <thead><tr><th>Sieve</th><th>Diameter (mm)</th><th>Approx. ct</th><th></th></tr></thead>
            <tbody>
              ${MELEE_SIEVE_TABLE.map(e => `
                <tr>
                  <td class="mono"><strong>${e.sieve}</strong></td>
                  <td class="mono">${e.minMm.toFixed(2)}–${e.maxMm.toFixed(2)}</td>
                  <td class="mono">${e.approxCt.toFixed(4)}</td>
                  <td><button type="button" class="btn-sm" data-sieve="${e.sieve}">Use</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>

        <div class="panel" style="margin-top:1rem">
          <h3 style="margin-top:0">Approximate Stone Count from Parcel Weight</h3>
          <div class="form-grid">
            <div class="field"><label for="pc-rev-total">Total parcel (ct)</label><input id="pc-rev-total" type="text" inputmode="decimal" placeholder="e.g. 2.40"></div>
            <div class="field"><label for="pc-rev-per">Per stone (ct)</label><input id="pc-rev-per" type="text" inputmode="decimal" value="${revPerStone}"></div>
          </div>
          <div id="pc-rev-out" style="margin-top:.55rem"></div>
        </div>
      </div>

      <div>
        <div class="card" id="pc-output"></div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.35rem">
            <h3 style="margin:0">Saved Parcels</h3>
            <button type="button" class="btn-sm" id="pc-clear-hist">Clear</button>
          </div>
          <div id="pc-history" class="history-list"></div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function renderGroups() {
    $('pc-groups').innerHTML = groups.map((g, i) => `
      <div class="panel" style="margin-bottom:.55rem;padding:.7rem .8rem">
        <strong style="font-size:.84rem;display:block;margin-bottom:.4rem">Group ${i + 1}</strong>
        <div class="form-grid">
          <div class="field">
            <label for="pc-c-${i}">Stone count</label>
            <input id="pc-c-${i}" data-gi="${i}" data-field="count" type="text" inputmode="numeric" value="${esc(g.count)}">
          </div>
          <div class="field">
            <label for="pc-w-${i}">Per stone (ct)</label>
            <input id="pc-w-${i}" data-gi="${i}" data-field="carats" type="text" inputmode="decimal" value="${esc(g.carats)}">
          </div>
        </div>
      </div>
    `).join('');

    $('pc-groups').querySelectorAll('input').forEach(inp => {
      inp.addEventListener('input', e => {
        groups[Number(e.target.dataset.gi)][e.target.dataset.field] = e.target.value;
        renderResults();
      });
    });
    $('pc-add').disabled = groups.length >= 20;
    $('pc-remove').hidden = groups.length <= 1;
  }

  function renderHistory() {
    const host = $('pc-history');
    if (!history.length) {
      host.innerHTML = `<p class="muted" style="font-size:.84rem;margin:0">No saved parcels yet.</p>`;
      return;
    }
    host.innerHTML = history.map(h => `
      <div class="history-item">
        <div><strong>${decimal(h.totalCarats, 3)} ct (${h.totalStones} stones)</strong><div class="muted" style="font-size:.78rem">${esc(h.summary)}</div></div>
        <span class="tag">${esc(h.ts)}</span>
      </div>
    `).join('');
  }

  function renderResults() {
    const parsed = groups.map(g => {
      const c = /^\d+$/.test(String(g.count).trim()) ? Number(g.count.trim()) : null;
      const w = parseWeightNumber(g.carats);
      return c !== null && w !== null ? { count: c, carats: w } : null;
    });
    const res = parsed.every(Boolean) ? parcelWeight(parsed) : null;
    const anyFilled = groups.some(g => g.count.trim() || g.carats.trim());
    const out = $('pc-output');

    if (res) {
      const breakdown = parsed.map(p => `${p.count} × ${decimal(p.carats, 4)} ct`).join(' + ');
      const copyTxt = `MineralAtlas Parcel Weight\nGroups: ${breakdown}\nTotal: ${decimal(res.totalCarats, 4)} ct (${decimal(res.totalGrams, 3)} g) · ${res.totalStones} ${res.totalStones === 1 ? 'stone' : 'stones'}`;
      out.innerHTML = `
        <div class="metric-hero">
          <div class="eyebrow">Total Parcel Weight</div>
          <div class="metric-value mono">${decimal(res.totalCarats, 4)} ct</div>
          <div class="metric-sub mono">${decimal(res.totalGrams, 3)} g · ${res.totalStones} ${res.totalStones === 1 ? 'stone' : 'stones'}</div>
        </div>
        <div class="kv-list">
          ${parsed.map((p, idx) => `<div class="kv-row"><span class="kv-label">Group ${idx + 1} (${p.count} × ${decimal(p.carats, 4)} ct)</span><span class="kv-val mono">${decimal(p.count * p.carats, 4)} ct</span></div>`).join('')}
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="pc-copy">Copy Total</button>
          <button type="button" class="btn" id="pc-save">Save to Local History</button>
        </div>
      `;
      $('pc-copy').onclick = () => ctx.copyText(copyTxt, 'Parcel summary copied');
      $('pc-save').onclick = () => {
        history = [{ totalCarats: res.totalCarats, totalStones: res.totalStones, summary: breakdown, ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) }, ...history].slice(0, 20);
        try { localStorage.setItem(PARCEL_HISTORY_KEY, JSON.stringify(history)); } catch {}
        renderHistory();
        ctx.showToast('Parcel saved locally');
      };
    } else if (anyFilled) {
      out.innerHTML = `<div class="notice-banner err">Enter a positive whole count (1–1,000,000) and positive carats for every group.</div>`;
    } else {
      out.innerHTML = `<p class="muted">Enter stone count and per-stone carat weight to calculate parcel total.</p>`;
    }

    // Reverse stone count
    const pt = parseWeightNumber(revTotal);
    const ps = parseWeightNumber(revPerStone);
    const revOut = $('pc-rev-out');
    if (pt !== null && ps !== null && pt > 0 && ps > 0) {
      const approx = pt / ps;
      const rounded = Math.round(approx);
      revOut.innerHTML = `<strong style="color:var(--accent)">Approximately ${rounded === 1 ? '1 stone' : `${rounded} stones`}</strong> <span class="muted mono">(${decimal(approx, 1)} exact ratio)</span>`;
    } else {
      revOut.innerHTML = `<span class="muted" style="font-size:.82rem">Enter total parcel weight and average per-stone weight to estimate stone count.</span>`;
    }
  }

  container.querySelectorAll('[data-sieve]').forEach(btn => {
    btn.addEventListener('click', () => {
      const entry = MELEE_SIEVE_TABLE.find(e => e.sieve === btn.dataset.sieve);
      if (!entry) return;
      const ctStr = String(entry.approxCt);
      if (!groups[0].count.trim()) groups[0].count = '10';
      groups[0].carats = ctStr;
      revPerStone = ctStr;
      $('pc-rev-per').value = ctStr;
      renderGroups();
      renderResults();
      ctx.showToast(`Applied sieve ${entry.sieve} (${ctStr} ct)`);
    });
  });

  $('pc-add').onclick = () => { if (groups.length < 20) { groups.push({ count: '', carats: '' }); renderGroups(); renderResults(); } };
  $('pc-remove').onclick = () => { if (groups.length > 1) { groups.pop(); renderGroups(); renderResults(); } };
  $('pc-sieve-toggle').onclick = () => { showSieveTable = !showSieveTable; $('pc-sieve-wrap').hidden = !showSieveTable; };
  $('pc-reset').onclick = () => {
    groups = [{ count: '10', carats: '0.024' }];
    revTotal = ''; revPerStone = '0.024';
    $('pc-rev-total').value = ''; $('pc-rev-per').value = revPerStone;
    renderGroups(); renderResults();
  };
  $('pc-clear-hist').onclick = () => {
    history = [];
    try { localStorage.removeItem(PARCEL_HISTORY_KEY); } catch {}
    renderHistory();
  };
  $('pc-rev-total').addEventListener('input', e => { revTotal = e.target.value; renderResults(); });
  $('pc-rev-per').addEventListener('input', e => { revPerStone = e.target.value; renderResults(); });

  renderGroups();
  renderResults();
  renderHistory();
}

// ── 2. SPECIFIC GRAVITY CALCULATOR (calc.specific_gravity) ───────────────────
export function mountSpecificGravity(container, ctx) {
  let state = { unit: 'g', air: '2.000', wet: '1.500', liquid: '0.9982', tolerance: '0.05' };

  const tempChips = [18, 20, 22, 25].map(tc => ({
    label: `${tc}°C (${waterDensityAtCelsius(tc).toFixed(4)})`,
    val: waterDensityAtCelsius(tc).toFixed(4),
  }));

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Archimedes Principle &amp; Kell (1975) Water Density</p>
        <h1>Specific Gravity Calculator (Hydrostatic)</h1>
        <p class="muted">Hydrostatic weight-in-air vs. weight-in-liquid specific gravity with water temperature compensation, heavy-liquid presets, and 138-material SG matching.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.75rem">
          <label>Balance Unit (consistent for both weights)</label>
          <div class="chip-row" id="sg-units">
            ${['g', 'ct', 'mg', 'oz t'].map(u => `<button type="button" class="chip" data-unit="${u}" aria-pressed="${u === state.unit}">${u}</button>`).join('')}
          </div>
        </div>

        <div class="form-grid">
          <div class="field"><label for="sg-air" id="sg-air-lbl">Weight in air (g)</label><input id="sg-air" type="text" inputmode="decimal" value="${state.air}"></div>
          <div class="field"><label for="sg-wet" id="sg-wet-lbl">Apparent weight in liquid (g)</label><input id="sg-wet" type="text" inputmode="decimal" value="${state.wet}"></div>
          <div class="field"><label for="sg-liq">Liquid specific gravity</label><input id="sg-liq" type="text" inputmode="decimal" value="${state.liquid}"></div>
          <div class="field"><label for="sg-tol">Lookup tolerance (± SG)</label><input id="sg-tol" type="text" inputmode="decimal" value="${state.tolerance}"></div>
        </div>

        <div style="margin-top:.85rem">
          <p class="muted" style="font-size:.8rem;margin:0 0 .35rem"><strong>Distilled Water Temperature Correction (Kell 1975):</strong></p>
          <div class="chip-row" style="margin-bottom:.55rem">
            ${tempChips.map(c => `<button type="button" class="chip" data-liq="${c.val}">${c.label}</button>`).join('')}
          </div>
          <p class="muted" style="font-size:.8rem;margin:0 0 .35rem"><strong>Reference Liquids:</strong></p>
          <div class="chip-row">
            ${HEAVY_LIQUID_PRESETS.slice(2).map(p => `<button type="button" class="chip" data-liq="${p.sg.toFixed(4)}" title="${esc(p.safetyNote)}">${esc(p.short)}</button>`).join('')}
          </div>
          <p class="muted" style="font-size:.76rem;margin:.5rem 0 0">*Heavy liquids such as bromoform &amp; methylene iodide are toxic — use fume hood/PPE; sodium polytungstate (SPT) is a non-toxic alternative.</p>
        </div>

        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="sg-copy">Copy Result</button>
          <button type="button" class="btn" id="sg-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="sg-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    $('sg-air-lbl').textContent = `Weight in air (${state.unit})`;
    $('sg-wet-lbl').textContent = `Apparent weight in liquid (${state.unit})`;
    const a = parseWeightNumber(state.air);
    const w = parseWeightNumber(state.wet);
    const l = parseWeightNumber(state.liquid);
    const t = parseWeightNumber(state.tolerance);
    const sg = a !== null && w !== null && l !== null ? hydrostaticGravity(a, w, l) : null;
    const out = $('sg-output');
    lastCopy = '';

    if (sg === null) {
      out.innerHTML = `<div class="notice-banner err">Enter positive weights with the immersed weight strictly below the air weight, and a positive liquid SG.</div>`;
      return;
    }
    const validTol = t !== null && t >= 0;
    const matches = validTol ? matchGravityCatalog(sg, t) : { verified: [], catalog: [] };
    lastCopy = `MineralAtlas Hydrostatic SG\nAir: ${state.air} ${state.unit} · In Liquid: ${state.wet} ${state.unit} · Liquid SG: ${state.liquid}\nCalculated SG: ${decimal(sg, 4)}`;

    const matchesHtml = validTol
      ? (matches.catalog.length
          ? `<div class="kv-list">${matches.catalog.slice(0, 12).map(g => `<div class="kv-row"><span class="kv-label">${esc(g.name)}${g.species && g.species !== g.name ? ` (${esc(g.species)})` : ''}</span><span class="kv-val mono">${formatInterval(g.sg)} SG</span></div>`).join('')}</div>`
          : `<p class="muted" style="font-size:.85rem">No sourced catalog materials within ±${decimal(t, 3)} SG.</p>`)
      : `<div class="notice-banner err">Enter a non-negative lookup tolerance.</div>`;

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">Calculated Specific Gravity</div>
        <div class="metric-value mono">${decimal(sg, 4)} SG</div>
        <div class="metric-sub mono">Formula: SG = ρ_liquid / (1 − W_liquid / W_air)</div>
      </div>
      <h3>Compatible Sourced Materials (±${validTol ? decimal(t, 3) : '?'} SG · ${matches.catalog.length} matches)</h3>
      ${matchesHtml}
      <p class="muted" style="font-size:.78rem;margin:.75rem 0 0">SG is dimensionless. Mountings contribute their own weight and buoyancy. Trapped air, porosity, vessel contact, liquid temperature drift, and balance error can bias results.</p>
    `;
  }

  container.querySelectorAll('[data-unit]').forEach(btn => {
    btn.onclick = () => {
      state.unit = btn.dataset.unit;
      container.querySelectorAll('[data-unit]').forEach(b => b.setAttribute('aria-pressed', String(b === btn)));
      render();
    };
  });
  container.querySelectorAll('[data-liq]').forEach(btn => {
    btn.onclick = () => {
      state.liquid = btn.dataset.liq;
      $('sg-liq').value = state.liquid;
      render();
    };
  });
  [['sg-air', 'air'], ['sg-wet', 'wet'], ['sg-liq', 'liquid'], ['sg-tol', 'tolerance']].forEach(([id, k]) => {
    $(id).addEventListener('input', e => { state[k] = e.target.value; render(); });
  });
  $('sg-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'SG result copied'); };
  $('sg-reset').onclick = () => {
    state = { unit: 'g', air: '2.000', wet: '1.500', liquid: '0.9982', tolerance: '0.05' };
    $('sg-air').value = state.air; $('sg-wet').value = state.wet;
    $('sg-liq').value = state.liquid; $('sg-tol').value = state.tolerance;
    render();
  };
  render();
}

// ── 3. BIREFRINGENCE CALCULATOR (calc.birefringence) ─────────────────────────
export function mountBirefringence(container, ctx) {
  let state = { low: '1.762', high: '1.770' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Optical Mineralogy</p>
        <h1>Birefringence Calculator</h1>
        <p class="muted">Computes double refraction (δ = n_high − n_low) from ordered refractometer readings between 1.000 and 5.000.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field"><label for="br-low">Lowest measured RI (n_low)</label><input id="br-low" type="text" inputmode="decimal" value="${state.low}"></div>
          <div class="field"><label for="br-high">Highest measured RI (n_high)</label><input id="br-high" type="text" inputmode="decimal" value="${state.high}"></div>
        </div>
        <div class="chip-row" style="margin-top:.75rem">
          <button type="button" class="chip" data-preset="1.762,1.770">Corundum (0.008)</button>
          <button type="button" class="chip" data-preset="1.577,1.583">Emerald (0.006)</button>
          <button type="button" class="chip" data-preset="1.544,1.553">Quartz (0.009)</button>
          <button type="button" class="chip" data-preset="1.654,1.690">Peridot (0.036)</button>
          <button type="button" class="chip" data-preset="1.925,1.984">High Zircon (0.059)</button>
        </div>
        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="br-copy">Copy Birefringence</button>
          <button type="button" class="btn" id="br-reset">Reset</button>
        </div>
      </div>
      <div class="card" id="br-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    const a = parseWeightNumber(state.low);
    const b = parseWeightNumber(state.high);
    const dr = a !== null && b !== null ? birefringence(a, b) : null;
    const out = $('br-output');
    lastCopy = '';

    if (dr === null) {
      out.innerHTML = `<div class="notice-banner err">Enter ordered readings between 1.000 and 5.000 (n_low ≤ n_high).</div>`;
      return;
    }
    const band = dr === 0
      ? 'Isotropic / Singly Refractive (or optic-axis orientation)'
      : dr < 0.010 ? 'Low birefringence (e.g., Beryl, Corundum, Quartz, Topaz)'
      : dr < 0.025 ? 'Moderate birefringence (e.g., Tourmaline, Chrysoberyl, Apatite)'
      : dr < 0.050 ? 'Strong birefringence (e.g., Peridot, Diopside, Olivine)'
      : 'Very strong birefringence — visible facet doubling expected (e.g., Zircon, Sphene, Calcite, Moissanite)';

    lastCopy = `MineralAtlas Birefringence\nRI Range: ${a.toFixed(4)} – ${b.toFixed(4)}\nBirefringence (δ): ${dr.toFixed(4)}\nClass: ${band}`;
    const pct = Math.min(100, (dr / 0.065) * 100);
    const drBarSvg = `
      <div class="sci-svg-card" style="margin-top:.85rem;margin-bottom:.7rem">
        <div class="sci-svg-head">
          <strong style="font-size:.82rem;">Double Refraction Magnitude Scale (δ)</strong>
          <span class="mono muted" style="font-size:.76rem;">δ = ${dr.toFixed(4)}</span>
        </div>
        <div class="sci-svg-wrap">
          <svg viewBox="0 0 420 56" role="img" aria-label="Birefringence magnitude scale from 0.000 to 0.065 showing ${dr.toFixed(4)}">
            <rect x="14" y="18" width="392" height="12" rx="6" fill="var(--surface)" stroke="var(--border)" />
            <rect x="14" y="18" width="${Math.max(4, (392 * pct) / 100).toFixed(1)}" height="12" rx="6" fill="var(--accent)" />
            <circle cx="${(14 + (392 * pct) / 100).toFixed(1)}" cy="24" r="6" fill="var(--surface)" stroke="var(--accent)" stroke-width="2.5" />
            <text x="14" y="46" fill="var(--muted)" font-size="9.5">0.000 (SR)</text>
            <text x="115" y="46" fill="var(--muted)" font-size="9.5" text-anchor="middle">0.015 (Mod.)</text>
            <text x="255" y="46" fill="var(--muted)" font-size="9.5" text-anchor="middle">0.040 (Strong)</text>
            <text x="406" y="46" fill="var(--muted)" font-size="9.5" text-anchor="end">0.065+ (Doubling)</text>
          </svg>
        </div>
      </div>
    `;
    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">Birefringence (δ = |n_high − n_low|)</div>
        <div class="metric-value mono">${dr.toFixed(4)}</div>
        <div class="metric-sub">${esc(band)}</div>
      </div>
      ${drBarSvg}
      <p class="muted" style="font-size:.82rem;margin:0">Use paired measurements from the same specimen. Crystal orientation can reduce the observed difference below the maximum birefringence.</p>
    `;
  }

  $('br-low').addEventListener('input', e => { state.low = e.target.value; render(); });
  $('br-high').addEventListener('input', e => { state.high = e.target.value; render(); });
  container.querySelectorAll('[data-preset]').forEach(btn => {
    btn.onclick = () => {
      const [lo, hi] = btn.dataset.preset.split(',');
      state.low = lo; state.high = hi;
      $('br-low').value = lo; $('br-high').value = hi;
      render();
    };
  });
  $('br-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Birefringence copied'); };
  $('br-reset').onclick = () => { state = { low: '1.762', high: '1.770' }; $('br-low').value = state.low; $('br-high').value = state.high; render(); };
  render();
}

// ── 4. CRITICAL ANGLE & OPTICAL SURFACE (calc.critical_angle) ────────────────
export function mountCriticalAngle(container, ctx) {
  let state = { incident: '1.770', transmitted: '1.000' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Snell's Law, Brewster &amp; Fresnel Optics</p>
        <h1>Critical Angle Calculator</h1>
        <p class="muted">Calculates Total Internal Reflection critical angle θc = arcsin(n₂ / n₁), Brewster polarizing angle θB, Fresnel normal reflectance R%, luster band, and lapidary pavilion guidance.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field"><label for="ca-n1">Incident medium RI (n₁)</label><input id="ca-n1" type="text" inputmode="decimal" value="${state.incident}"></div>
          <div class="field"><label for="ca-n2">Transmitted medium RI (n₂)</label><input id="ca-n2" type="text" inputmode="decimal" value="${state.transmitted}"></div>
        </div>
        <div class="chip-row" style="margin-top:.75rem">
          <button type="button" class="chip" data-n1="2.417">Diamond (2.417)</button>
          <button type="button" class="chip" data-n1="2.650">Moissanite (2.650)</button>
          <button type="button" class="chip" data-n1="1.770">Corundum (1.770)</button>
          <button type="button" class="chip" data-n1="1.580">Emerald (1.580)</button>
          <button type="button" class="chip" data-n1="1.544">Quartz (1.544)</button>
        </div>
        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="ca-copy">Copy Optical Report</button>
          <button type="button" class="btn" id="ca-reset">Reset</button>
        </div>
      </div>
      <div class="card" id="ca-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    const n1 = parseWeightNumber(state.incident);
    const n2 = parseWeightNumber(state.transmitted);
    const tc = n1 !== null && n2 !== null ? criticalAngle(n1, n2) : null;
    const optics = n1 !== null && n2 !== null ? analyzeOpticalSurface(n1, n2) : null;
    const out = $('ca-output');
    lastCopy = '';

    if (tc === null) {
      out.innerHTML = `<div class="notice-banner err">Enter a higher incident index and a lower transmitted index between 1.000 and 5.000 (n₁ &gt; n₂ ≥ 1.0).</div>`;
      return;
    }

    lastCopy = `MineralAtlas Critical Angle & Optical Surface\nn₁ = ${n1} · n₂ = ${n2}\nCritical Angle (θc): ${decimal(tc, 4)}°` +
      (optics ? `\nBrewster Angle (θB): ${decimal(optics.brewsterAngleDeg, 2)}°\nFresnel Normal Reflectance (R): ${decimal(optics.fresnelReflectancePct, 2)}%\nLuster Band: ${optics.lusterClass}\n${optics.lapidaryGuidance}` : '');

    // Build live Snell's Law / TIR inline SVG ray schematic
    const cx = 230, cy = 108, rayLen = 86;
    const rad = deg => (deg * Math.PI) / 180;
    const tcRad = rad(tc);
    // 1) Sub-critical refracted ray (theta_i = 0.60 * theta_c)
    const subIncDeg = Math.max(4, tc * 0.6);
    const subIncRad = rad(subIncDeg);
    const sinTrans = Math.min(0.995, (n1 / n2) * Math.sin(subIncRad));
    const subTransRad = Math.asin(sinTrans);
    const subStartX = cx - Math.sin(subIncRad) * rayLen;
    const subStartY = cy + Math.cos(subIncRad) * rayLen;
    const subEndX = cx + Math.sin(subTransRad) * rayLen;
    const subEndY = cy - Math.cos(subTransRad) * rayLen;
    // 2) Critical ray (theta_i = theta_c -> skims boundary at 90 deg)
    const critStartX = cx - Math.sin(tcRad) * rayLen;
    const critStartY = cy + Math.cos(tcRad) * rayLen;
    // 3) TIR ray (theta_i > theta_c -> reflects symmetrically back into n1)
    const tirDeg = Math.min(80, Math.max(tc + 12, tc * 1.32));
    const tirRad = rad(tirDeg);
    const tirStartX = cx - Math.sin(tirRad) * rayLen;
    const tirStartY = cy + Math.cos(tirRad) * rayLen;
    const tirEndX = cx + Math.sin(tirRad) * rayLen;
    const tirEndY = cy + Math.cos(tirRad) * rayLen;
    // TIR cone polygon (escape cone in lower medium: -tc .. +tc)
    const coneL = `${(cx - Math.sin(tcRad) * 92).toFixed(1)},${(cy + Math.cos(tcRad) * 92).toFixed(1)}`;
    const coneR = `${(cx + Math.sin(tcRad) * 92).toFixed(1)},${(cy + Math.cos(tcRad) * 92).toFixed(1)}`;
    // Arc marker for theta_c
    const arcR = 38;
    const arcEndX = cx - Math.sin(tcRad) * arcR;
    const arcEndY = cy + Math.cos(tcRad) * arcR;

    const snellSvg = `
      <div class="sci-svg-card" id="ca-snell-svg" style="margin-bottom:.85rem">
        <div class="sci-svg-head">
          <strong style="font-size:.82rem;">Live Snell's Law &amp; TIR Ray Schematic</strong>
          <span class="mono muted" style="font-size:.75rem;">n₁ ${n1.toFixed(3)} → n₂ ${n2.toFixed(3)} · θc ${decimal(tc, 2)}°</span>
        </div>
        <div class="sci-svg-wrap">
          <svg viewBox="0 0 460 226" role="img" aria-label="Snell law refraction and total internal reflection ray schematic for critical angle ${decimal(tc, 2)} degrees">
            <rect x="8" y="8" width="444" height="100" fill="var(--surface)" stroke="var(--border)" stroke-width="1" rx="6" />
            <rect x="8" y="108" width="444" height="94" fill="var(--accent-soft)" stroke="var(--border)" stroke-width="1" rx="6" />
            <polygon points="${cx},${cy} ${coneL} ${coneR}" fill="var(--ok-bg)" fill-opacity="0.55" />
            <line x1="8" y1="${cy}" x2="452" y2="${cy}" stroke="var(--border-strong)" stroke-width="1.6" />
            <line x1="${cx}" y1="16" x2="${cx}" y2="196" stroke="var(--muted)" stroke-width="1.1" stroke-dasharray="4,3" />
            <text x="18" y="26" fill="var(--muted)" font-size="10.5" font-weight="700">Transmitted Medium (n₂ = ${n2.toFixed(3)})</text>
            <text x="18" y="192" fill="var(--text)" font-size="10.5" font-weight="700">Gemstone Medium (n₁ = ${n1.toFixed(3)})</text>
            <text x="${cx + 6}" y="26" fill="var(--muted)" font-size="9.5">Normal (0°)</text>
            <text x="${cx}" y="192" text-anchor="middle" fill="var(--ok-text)" font-size="9.5" font-weight="700">Escape Cone (±${decimal(tc, 1)}°)</text>

            <path d="M ${cx} ${cy + arcR} A ${arcR} ${arcR} 0 0 1 ${arcEndX.toFixed(1)} ${arcEndY.toFixed(1)}" fill="none" stroke="var(--warn-border)" stroke-width="1.6" />
            <text x="${(cx - Math.sin(tcRad * 0.55) * (arcR + 13)).toFixed(1)}" y="${(cy + Math.cos(tcRad * 0.55) * (arcR + 13)).toFixed(1)}" text-anchor="middle" fill="var(--warn-text)" font-size="10" font-weight="800">θc</text>

            <line x1="${subStartX.toFixed(1)}" y1="${subStartY.toFixed(1)}" x2="${cx}" y2="${cy}" stroke="var(--ok-border)" stroke-width="2" />
            <line x1="${cx}" y1="${cy}" x2="${subEndX.toFixed(1)}" y2="${subEndY.toFixed(1)}" stroke="var(--ok-border)" stroke-width="2" stroke-dasharray="5,3" />

            <line x1="${critStartX.toFixed(1)}" y1="${critStartY.toFixed(1)}" x2="${cx}" y2="${cy}" stroke="var(--warn-border)" stroke-width="2.2" />
            <line x1="${cx}" y1="${cy}" x2="${cx + 120}" y2="${cy}" stroke="var(--warn-border)" stroke-width="2.2" />

            <line x1="${tirStartX.toFixed(1)}" y1="${tirStartY.toFixed(1)}" x2="${cx}" y2="${cy}" stroke="var(--accent)" stroke-width="2.2" />
            <line x1="${cx}" y1="${cy}" x2="${tirEndX.toFixed(1)}" y2="${tirEndY.toFixed(1)}" stroke="var(--accent)" stroke-width="2.2" />
            <circle cx="${cx}" cy="${cy}" r="3.5" fill="var(--text)" />

            <g font-size="9.8" font-weight="600">
              <circle cx="24" cy="215" r="4" fill="var(--ok-border)" />
              <text x="33" y="218.5" fill="var(--text)">Refracted (θᵢ &lt; θc)</text>
              <circle cx="164" cy="215" r="4" fill="var(--warn-border)" />
              <text x="173" y="218.5" fill="var(--text)">Critical Ray (θc = ${decimal(tc, 1)}°)</text>
              <circle cx="326" cy="215" r="4" fill="var(--accent)" />
              <text x="335" y="218.5" fill="var(--text)">Total Internal Reflection</text>
            </g>
          </svg>
        </div>
      </div>
    `;

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">Critical Angle (θc = arcsin(n₂ / n₁))</div>
        <div class="metric-value mono">${decimal(tc, 3)}°</div>
        <div class="metric-sub">Measured from the surface normal</div>
      </div>
      ${snellSvg}
      ${optics ? `
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Brewster Polarizing Angle (θB)</span><span class="kv-val mono">${decimal(optics.brewsterAngleDeg, 2)}°</span></div>
          <div class="kv-row"><span class="kv-label">Fresnel Normal Reflectance (R)</span><span class="kv-val mono">${decimal(optics.fresnelReflectancePct, 2)}%</span></div>
          <div class="kv-row"><span class="kv-label">Min. Window-Free Pavilion</span><span class="kv-val mono">≥ ${optics.minPavilionWindowFreeDeg.toFixed(1)}°</span></div>
          <div class="kv-row"><span class="kv-label">Luster Band</span><span class="kv-val">${esc(optics.lusterClass)}</span></div>
        </div>
        <p class="muted" style="font-size:.82rem;margin:0">${esc(optics.lapidaryGuidance)}</p>
      ` : ''}
    `;
  }

  $('ca-n1').addEventListener('input', e => { state.incident = e.target.value; render(); });
  $('ca-n2').addEventListener('input', e => { state.transmitted = e.target.value; render(); });
  container.querySelectorAll('[data-n1]').forEach(btn => {
    btn.onclick = () => { state.incident = btn.dataset.n1; $('ca-n1').value = state.incident; render(); };
  });
  $('ca-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Optical surface report copied'); };
  $('ca-reset').onclick = () => { state = { incident: '1.770', transmitted: '1.000' }; $('ca-n1').value = state.incident; $('ca-n2').value = state.transmitted; render(); };
  render();
}

// ── 5. UNIT CONVERTER (calc.units) ───────────────────────────────────────────
export function mountUnitConverter(container, ctx) {
  let familyIdx = 0;
  let fromIdx = 0;
  let toIdx = 1;
  let inputVal = '1.0';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological Calculators · Exact Metrology Standards</p>
        <h1>Scientific Unit Converter</h1>
        <p class="muted">Exact gemological &amp; laboratory conversions across Mass (ct, g, mg, µg, gr, oz t, dwt, kg, point, oz av, lb av, lb t), Length (mm–Å), Density, and Temperature.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.75rem">
          <label>Quantity</label>
          <div class="chip-row" id="uc-families">
            ${UNIT_FAMILIES.map((f, i) => `<button type="button" class="chip" data-fi="${i}" aria-pressed="${i === 0}">${f.label}</button>`).join('')}
          </div>
        </div>

        <div class="form-grid">
          <div class="field"><label for="uc-val">Value</label><input id="uc-val" type="text" inputmode="decimal" value="${inputVal}"></div>
          <div class="field"><label for="uc-from">From unit</label><select id="uc-from"></select></div>
          <div class="field"><label for="uc-to">To unit</label><select id="uc-to"></select></div>
        </div>

        <div class="actions" style="margin-top:.85rem">
          <button type="button" class="btn" id="uc-swap">⇄ Swap units</button>
          <button type="button" class="btn primary" id="uc-copy">Copy Result</button>
          <button type="button" class="btn" id="uc-reset">Reset</button>
        </div>
      </div>
      <div class="card" id="uc-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function populateSelects() {
    const fam = UNIT_FAMILIES[familyIdx];
    const opts = fam.units.map((u, i) => `<option value="${i}">${esc(u.label)}</option>`).join('');
    $('uc-from').innerHTML = opts;
    $('uc-to').innerHTML = opts;
    $('uc-from').value = String(fromIdx);
    $('uc-to').value = String(toIdx);
  }

  function render() {
    const fam = UNIT_FAMILIES[familyIdx];
    const fromU = fam.units[fromIdx];
    const toU = fam.units[toIdx];
    const v = parseWeightNumber(inputVal);
    const outVal = v !== null ? convertUnit(v, fromU, toU) : null;
    const out = $('uc-output');
    lastCopy = '';

    if (outVal === null) {
      out.innerHTML = `<div class="notice-banner err">Enter a finite value in range. Temperatures must be at or above absolute zero.</div>`;
      return;
    }
    const formatted = `${decimal(outVal, 9)} ${toU.label}`;
    lastCopy = `${inputVal} ${fromU.label} = ${formatted}`;

    // Also render complete family conversion table for convenience
    const allRows = fam.units.map(u => {
      const cv = convertUnit(v, fromU, u);
      return `<div class="kv-row"><span class="kv-label">${esc(u.label)}</span><span class="kv-val mono">${cv !== null ? decimal(cv, 6) : '—'}</span></div>`;
    }).join('');

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">${esc(fam.label)} Conversion</div>
        <div class="metric-value mono">${esc(formatted)}</div>
        <div class="metric-sub mono">${esc(inputVal)} ${esc(fromU.label)} → ${esc(toU.label)}</div>
      </div>
      <h3>All ${esc(fam.label)} Equivalents</h3>
      <div class="kv-list">${allRows}</div>
    `;
  }

  container.querySelectorAll('[data-fi]').forEach(btn => {
    btn.onclick = () => {
      familyIdx = Number(btn.dataset.fi);
      fromIdx = 0; toIdx = 1;
      container.querySelectorAll('[data-fi]').forEach(b => b.setAttribute('aria-pressed', String(b === btn)));
      populateSelects();
      render();
    };
  });
  $('uc-from').onchange = e => { fromIdx = Number(e.target.value); render(); };
  $('uc-to').onchange = e => { toIdx = Number(e.target.value); render(); };
  $('uc-val').addEventListener('input', e => { inputVal = e.target.value; render(); });
  $('uc-swap').onclick = () => { [fromIdx, toIdx] = [toIdx, fromIdx]; populateSelects(); render(); };
  $('uc-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Conversion copied'); };
  $('uc-reset').onclick = () => { familyIdx = 0; fromIdx = 0; toIdx = 1; inputVal = '1.0'; $('uc-val').value = inputVal; populateSelects(); render(); };

  populateSelects();
  render();
}

// ── 6. SPECTROSCOPY UNIT & RAMAN SHIFT CONVERTER (lab.spectroscopy_units) ────
export function mountSpectroscopyUnits(container, ctx) {
  let state = { wavelength: '532.0', laser: '532.0', ramanShift: '1332.0', scatteredInput: '572.58' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Optical Laboratories · CODATA 2018/2022 Constants (E = 1239.842 / λ nm)</p>
        <h1>Spectroscopy Unit &amp; Raman Shift Converter</h1>
        <p class="muted">Exact UV-Vis, FTIR, Raman &amp; Photoluminescence conversions across Wavelength (nm), Wavenumber (cm⁻¹), Photon Energy (eV), Frequency (THz), and Stokes Raman kinematics.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <h3 style="margin-top:0">Optical Peak Conversion (nm ↔ cm⁻¹ / eV / THz)</h3>
        <div class="form-grid">
          <div class="field"><label for="sp-nm">Wavelength λ (nm)</label><input id="sp-nm" type="text" inputmode="decimal" value="${state.wavelength}"></div>
          <div class="field"><label for="sp-cm1">Wavenumber ν̃ (cm⁻¹)</label><input id="sp-cm1" type="text" inputmode="decimal"></div>
          <div class="field"><label for="sp-ev">Photon Energy E (eV)</label><input id="sp-ev" type="text" inputmode="decimal"></div>
        </div>
        <div id="sp-peak-out" style="margin-top:.75rem"></div>

        <hr style="border:0;border-top:1px solid var(--line);margin:1rem 0">

        <h3 style="margin-top:0">Raman Shift Kinematics (Δν = 10⁷ · [1/λ₀ − 1/λ])</h3>
        <div class="chip-row" style="margin-bottom:.65rem">
          ${['514.5', '532.0', '785.0', '830.0'].map(l => `<button type="button" class="chip" data-laser="${l}" aria-pressed="${l === state.laser}">${l} nm laser</button>`).join('')}
        </div>
        <div class="form-grid">
          <div class="field"><label for="sp-laser">Excitation Laser λ₀ (nm)</label><input id="sp-laser" type="text" inputmode="decimal" value="${state.laser}"></div>
          <div class="field"><label for="sp-shift">Target Raman Shift Δν (cm⁻¹)</label><input id="sp-shift" type="text" inputmode="decimal" value="${state.ramanShift}"></div>
        </div>
        <div id="sp-raman-out" style="margin-top:.7rem"></div>

        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="sp-copy">Copy Summary</button>
          <button type="button" class="btn" id="sp-reset">Reset</button>
        </div>
      </div>

      <div class="card">
        <h3 style="margin-top:0">Diagnostic Gemological Optical Centers (${OPTICAL_CENTER_PRESETS.length})</h3>
        <p class="muted" style="font-size:.82rem;margin-top:0">Tap any preset to populate wavelength or Raman shift:</p>
        <div class="history-list">
          ${OPTICAL_CENTER_PRESETS.map(p => `
            <button type="button" class="picker-row" data-center="${p.id}" style="cursor:pointer;text-align:left;width:100%">
              <div style="min-width:0;flex:1">
                <strong>${esc(p.name)}</strong> <span class="muted">· ${esc(p.gemstone)}</span>
                <div class="muted" style="font-size:.78rem">${esc(p.notes)}</div>
              </div>
              <span class="tag accent mono">${p.wavelengthNm ? `${p.wavelengthNm} nm` : `${p.ramanShiftCm1} cm⁻¹`}</span>
            </button>
          `).join('')}
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function renderPeak(source = 'nm') {
    let units = null;
    if (source === 'nm') {
      const v = parseWeightNumber($('sp-nm').value);
      units = v !== null ? fromWavelengthNm(v) : null;
      if (units) { $('sp-cm1').value = units.wavenumberCm1.toFixed(2); $('sp-ev').value = units.energyEv.toFixed(4); }
    } else if (source === 'cm1') {
      const v = parseWeightNumber($('sp-cm1').value);
      units = v !== null ? fromWavenumberCm1(v) : null;
      if (units) { $('sp-nm').value = units.wavelengthNm.toFixed(2); $('sp-ev').value = units.energyEv.toFixed(4); }
    } else {
      const v = parseWeightNumber($('sp-ev').value);
      units = v !== null ? fromEnergyEv(v) : null;
      if (units) { $('sp-nm').value = units.wavelengthNm.toFixed(2); $('sp-cm1').value = units.wavenumberCm1.toFixed(2); }
    }

    const pOut = $('sp-peak-out');
    if (units) {
      pOut.innerHTML = `
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Wavenumber</span><span class="kv-val mono">${units.wavenumberCm1.toFixed(2)} cm⁻¹</span></div>
          <div class="kv-row"><span class="kv-label">Photon Energy</span><span class="kv-val mono">${units.energyEv.toFixed(4)} eV</span></div>
          <div class="kv-row"><span class="kv-label">Frequency</span><span class="kv-val mono">${units.frequencyThz.toFixed(3)} THz</span></div>
        </div>
      `;
    } else {
      pOut.innerHTML = `<div class="notice-banner err">Enter a positive optical peak value (0 &lt; λ ≤ 1,000,000 nm).</div>`;
    }
    renderRaman(units);
  }

  function renderRaman(units) {
    const l = parseWeightNumber($('sp-laser').value);
    const s = parseWeightNumber($('sp-shift').value);
    const sc = l !== null && s !== null ? scatteredWavelengthNm(l, s) : null;
    const revCheck = sc !== null && l !== null ? ramanShiftCm1(l, sc) : null;
    const rOut = $('sp-raman-out');
    if (sc !== null) {
      rOut.innerHTML = `
        <div class="metric-hero" style="margin-bottom:0">
          <div class="eyebrow">Scattered Stokes Peak (λ₀ = ${esc($('sp-laser').value)} nm)</div>
          <div class="metric-value mono">${sc.toFixed(2)} nm</div>
          <div class="metric-sub mono">Δν = ${revCheck.toFixed(1)} cm⁻¹ · Stokes offset +${(sc - l).toFixed(2)} nm</div>
        </div>
      `;
    } else {
      rOut.innerHTML = `<div class="notice-banner err">Enter a valid excitation laser wavelength and achievable Raman shift.</div>`;
    }
    lastCopy = [
      'MineralAtlas Spectroscopy & Raman Conversion',
      units ? `Peak: ${units.wavelengthNm.toFixed(2)} nm | ${units.wavenumberCm1.toFixed(2)} cm⁻¹ | ${units.energyEv.toFixed(4)} eV | ${units.frequencyThz.toFixed(3)} THz` : '',
      sc !== null ? `Raman (${$('sp-laser').value} nm laser, Δν ${$('sp-shift').value} cm⁻¹): Scattered Stokes peak = ${sc.toFixed(2)} nm` : '',
    ].filter(Boolean).join('\n');
  }

  $('sp-nm').addEventListener('input', () => renderPeak('nm'));
  $('sp-cm1').addEventListener('input', () => renderPeak('cm1'));
  $('sp-ev').addEventListener('input', () => renderPeak('ev'));
  $('sp-laser').addEventListener('input', () => renderPeak('nm'));
  $('sp-shift').addEventListener('input', () => renderPeak('nm'));

  container.querySelectorAll('[data-laser]').forEach(btn => {
    btn.onclick = () => {
      $('sp-laser').value = btn.dataset.laser;
      container.querySelectorAll('[data-laser]').forEach(b => b.setAttribute('aria-pressed', String(b === btn)));
      renderPeak('nm');
    };
  });
  container.querySelectorAll('[data-center]').forEach(btn => {
    btn.onclick = () => {
      const p = OPTICAL_CENTER_PRESETS.find(x => x.id === btn.dataset.center);
      if (!p) return;
      if (p.wavelengthNm !== null) $('sp-nm').value = String(p.wavelengthNm);
      if (p.ramanShiftCm1 !== null) $('sp-shift').value = String(p.ramanShiftCm1);
      renderPeak('nm');
      ctx.showToast(`Loaded ${p.name}`);
    };
  });
  $('sp-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Spectroscopy summary copied'); };
  $('sp-reset').onclick = () => {
    $('sp-nm').value = '532.0'; $('sp-laser').value = '532.0'; $('sp-shift').value = '1332.0';
    renderPeak('nm');
  };

  renderPeak('nm');
}
