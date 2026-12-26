/**
 * MineralAtlas Web — Diamond Grading, Proportions & LGD Screening UI Suite
 * Exports: mountDiamondGrading, mountDiamondProportions, mountLgdScreening
 * Zero stubs; full parity with DiamondGradingEngine.kt & diamond_grading_screening.json.
 */

import {
  DIAMOND_GRADING_DATASET,
  analyzeProportions,
  evaluateScreening,
  formatProportionsCopyText,
  formatScreeningCopyText,
} from '../engines/diamond-grading-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// Educational screen tint swatches (illustrative only — never calibrated masterstones)
const DZ_TINTS = {
  D: '#ffffff', E: '#fefefe', F: '#fdfdfb', G: '#fcfcf6', H: '#faf9ef', I: '#f8f6e5', J: '#f5f2da',
  K: '#f2edcd', L: '#efe8be', M: '#ece2ae', N: '#e9dc9f', O: '#e6d68f', P: '#e3cf7f', Q: '#e0c970',
  R: '#ddc262', S: '#dabb54', T: '#d7b547', U: '#d3ae3b', V: '#cfa730', W: '#cba026', X: '#c7991e',
  Y: '#c29216', Z: '#bd8b0f',
};

// ── 1. DIAMOND COLOR (D–Z) & CLARITY REFERENCE ──────────────────────────────
export function mountDiamondGrading(container, ctx) {
  let activeTab = 'color';
  let charQuery = '';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">DIAMOND SCIENCE REFERENCE · 23 COLOR GRADES · 11 CLARITY GRADES</p>
        <h1>Diamond Color (D–Z) &amp; Clarity Reference</h1>
        <p class="muted">GIA D–Z color scale (5 groups + fluorescence &amp; mounting notes), FL–I3 clarity criteria under 10× magnification, 5 clarity setting factors, and 14 clarity characteristics.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="dg-tabs" role="tablist">
          <button type="button" class="chip" data-tab="color" aria-pressed="true">D–Z Color Scale (23)</button>
          <button type="button" class="chip" data-tab="clarity" aria-pressed="false">Clarity FL–I3 (11)</button>
          <button type="button" class="chip" data-tab="factors" aria-pressed="false">5 Clarity Factors</button>
          <button type="button" class="chip" data-tab="chars" aria-pressed="false">Characteristics (14)</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="dg-copy">Copy Current Section</button>
          <button type="button" class="btn" id="dg-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="dg-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('dg-tabs').querySelectorAll('button[data-tab]').forEach(b => {
      b.setAttribute('aria-pressed', String(b.dataset.tab === activeTab));
    });

    const body = $('dg-body');
    if (activeTab === 'color') {
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem;border-left:4px solid var(--accent)">
          <strong>Educational Reference Only — Not Calibrated Masterstones</strong>
          <p class="muted" style="margin:.3rem 0 0;font-size:.86rem">Screen color swatches are illustrative approximations only. Official D–Z grading requires physical calibrated masterstones face-down on a matte white grading trough under standardized D65 illumination.</p>
        </div>
        <div style="display:grid;gap:.85rem">
          ${DIAMOND_GRADING_DATASET.colorGroups.map(g => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.5rem;margin-bottom:.6rem">
                <h3 style="margin:0">${esc(g.group)} (${esc(g.grades[0])}–${esc(g.grades[g.grades.length - 1])})</h3>
                <div style="display:flex;gap:.3rem;flex-wrap:wrap">
                  ${g.grades.map(gr => `<span style="display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:6px;background:${DZ_TINTS[gr] || '#fff'};color:#111;font-weight:700;font-size:.82rem;border:1px solid rgba(0,0,0,.22)">${esc(gr)}</span>`).join('')}
                </div>
              </div>
              <p style="margin:0 0 .35rem;font-size:.9rem"><strong>Visual Tint:</strong> ${esc(g.visualTintNote)}</p>
              <p style="margin:0 0 .35rem;font-size:.86rem"><strong>Mounting Guidance:</strong> ${esc(g.mountingNote)}</p>
              <p class="muted" style="margin:0;font-size:.84rem"><strong>Fluorescence Interaction:</strong> ${esc(g.fluorescenceNote)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (activeTab === 'clarity') {
      body.innerHTML = `
        <div class="grid-2">
          ${DIAMOND_GRADING_DATASET.clarityGrades.map(c => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.35rem">
                <strong style="font-size:1.1rem">${esc(c.grade)}</strong>
                <span class="badge">${esc(c.name)}</span>
              </div>
              <p style="margin:0;font-size:.88rem">${esc(c.criteria10x)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (activeTab === 'factors') {
      body.innerHTML = `
        <div class="grid-2">
          ${DIAMOND_GRADING_DATASET.clarityFactors.map((f, i) => `
            <div class="card">
              <div class="badge" style="margin-bottom:.4rem">Factor ${i + 1}</div>
              <h3 style="margin:0 0 .35rem">${esc(f.factor)}</h3>
              <p style="margin:0;font-size:.88rem">${esc(f.detail)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else {
      const q = charQuery.trim().toLowerCase();
      const list = DIAMOND_GRADING_DATASET.clarityCharacteristics.filter(c =>
        !q || `${c.name} ${c.kind} ${c.detail}`.toLowerCase().includes(q)
      );
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="field">
            <label for="dg-char-q">Filter Clarity Characteristics (${list.length} / ${DIAMOND_GRADING_DATASET.clarityCharacteristics.length})</label>
            <input id="dg-char-q" type="text" value="${esc(charQuery)}" placeholder="e.g. feather, crystal, twin, natural, cavity">
          </div>
        </div>
        <div class="grid-2">
          ${list.map(c => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.5rem;align-items:baseline;margin-bottom:.35rem">
                <strong>${esc(c.name)}</strong>
                <span class="badge">${esc(c.kind)}</span>
              </div>
              <p style="margin:0;font-size:.86rem">${esc(c.detail)}</p>
            </div>
          `).join('') || `<p class="muted">No matching characteristics.</p>`}
        </div>
      `;
      const inp = $('dg-char-q');
      if (inp) {
        inp.oninput = e => { charQuery = e.target.value; render(); };
      }
    }
  }

  $('dg-tabs').querySelectorAll('button[data-tab]').forEach(b => {
    b.onclick = () => { activeTab = b.dataset.tab; render(); };
  });
  $('dg-copy').onclick = () => {
    let txt = '';
    if (activeTab === 'color') {
      txt = 'MineralAtlas GIA D–Z Color Scale Reference\n' + DIAMOND_GRADING_DATASET.colorGroups.map(g => `${g.group} (${g.grades.join(', ')}): ${g.visualTintNote}`).join('\n');
    } else if (activeTab === 'clarity') {
      txt = 'MineralAtlas GIA Clarity Scale (FL–I3)\n' + DIAMOND_GRADING_DATASET.clarityGrades.map(c => `${c.grade} (${c.name}): ${c.criteria10x}`).join('\n');
    } else if (activeTab === 'factors') {
      txt = 'MineralAtlas 5 Clarity Setting Factors\n' + DIAMOND_GRADING_DATASET.clarityFactors.map(f => `${f.factor}: ${f.detail}`).join('\n');
    } else {
      txt = 'MineralAtlas Diamond Clarity Characteristics\n' + DIAMOND_GRADING_DATASET.clarityCharacteristics.map(c => `${c.name} [${c.kind}]: ${c.detail}`).join('\n');
    }
    ctx.copyText(txt, 'Diamond reference copied');
  };
  $('dg-reset').onclick = () => { activeTab = 'color'; charQuery = ''; render(); ctx.showToast('Reset to D–Z Color Scale'); };

  render();
}

// ── 2. DIAMOND PROPORTIONS & CUT GEOMETRY ANALYZER ──────────────────────────
export function mountDiamondProportions(container, ctx) {
  const defaults = { tablePct: 57.0, crownAngle: 34.5, pavilionAngle: 40.8, girdlePct: 3.5, culetPct: 0.0 };
  let state = { ...defaults };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">DIAMOND GEOMETRY · TRIGONOMETRIC CROSS-SECTION ANALYZER</p>
        <h1>Diamond Proportions &amp; Cut Geometry</h1>
        <p class="muted">Exact trigonometric Round Brilliant profile calculating Crown Height %, Pavilion Depth %, Total Depth %, and educational optical balance zones (leakage vs. extinction).</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.8rem">
          <label for="dp-preset">Documented Proportion Presets</label>
          <select id="dp-preset">
            <option value="">— Select cut preset —</option>
            ${DIAMOND_GRADING_DATASET.proportionPresets.map(p => `<option value="${esc(p.id)}">${esc(p.label)}</option>`).join('')}
          </select>
        </div>

        <div class="form-grid">
          <div class="field">
            <label for="dp-table">Table Width % (40–75%)</label>
            <input id="dp-table" type="number" min="40" max="75" step="0.5" value="57.0">
          </div>
          <div class="field">
            <label for="dp-ca">Crown Angle ° (22–46°)</label>
            <input id="dp-ca" type="number" min="22" max="46" step="0.1" value="34.5">
          </div>
          <div class="field">
            <label for="dp-pa">Pavilion Angle ° (35–46°)</label>
            <input id="dp-pa" type="number" min="35" max="46" step="0.1" value="40.8">
          </div>
          <div class="field">
            <label for="dp-girdle">Girdle Thickness % (1–10%)</label>
            <input id="dp-girdle" type="number" min="1" max="10" step="0.5" value="3.5">
          </div>
          <div class="field">
            <label for="dp-culet">Culet Size % (0–12%)</label>
            <input id="dp-culet" type="number" min="0" max="12" step="0.5" value="0.0">
          </div>
        </div>

        <div class="actions" style="margin-top:.95rem">
          <button type="button" class="btn primary" id="dp-copy">Copy Analysis</button>
          <button type="button" class="btn" id="dp-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="dp-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function renderProfileSvg(res) {
    const W = 440, H = 250;
    const cx = W / 2;
    const scale = 3.1; // 100% diameter = 310 px
    const halfD = 50 * scale;
    const halfT = (res.tablePct / 2) * scale;
    const halfC = (res.culetPct / 2) * scale;
    const ch = res.crownHeightPct * scale;
    const g = res.girdlePct * scale;
    const pd = res.pavilionDepthPct * scale;
    const topY = Math.max(20, (H - (ch + g + pd)) / 2);
    const gTop = topY + ch;
    const gBot = gTop + g;
    const botY = gBot + pd;

    const poly = [
      `${(cx - halfT).toFixed(1)},${topY.toFixed(1)}`,
      `${(cx + halfT).toFixed(1)},${topY.toFixed(1)}`,
      `${(cx + halfD).toFixed(1)},${gTop.toFixed(1)}`,
      `${(cx + halfD).toFixed(1)},${gBot.toFixed(1)}`,
      `${(cx + halfC).toFixed(1)},${botY.toFixed(1)}`,
      `${(cx - halfC).toFixed(1)},${botY.toFixed(1)}`,
      `${(cx - halfD).toFixed(1)},${gBot.toFixed(1)}`,
      `${(cx - halfD).toFixed(1)},${gTop.toFixed(1)}`,
    ].join(' ');

    const isLeak = res.pavilionAngle < 40.0;
    const isExtinct = res.pavilionAngle > 41.6;
    const rayColor = isLeak ? '#ef4444' : isExtinct ? '#f59e0b' : '#10b981';

    // Schematic light ray entering table
    const rx = cx - halfT * 0.48;
    const hitY = gBot + pd * 0.52;
    const hitX = cx - halfD + (halfD - halfC) * 0.52;
    const rayPath = isLeak
      ? `M ${rx.toFixed(1)} ${(topY - 12).toFixed(1)} L ${rx.toFixed(1)} ${hitY.toFixed(1)} L ${(rx - 22).toFixed(1)} ${(botY + 14).toFixed(1)}`
      : `M ${rx.toFixed(1)} ${(topY - 12).toFixed(1)} L ${rx.toFixed(1)} ${hitY.toFixed(1)} L ${(cx + (cx - rx)).toFixed(1)} ${hitY.toFixed(1)} L ${(cx + (cx - rx)).toFixed(1)} ${(topY - 12).toFixed(1)}`;

    return `
      <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.25rem 0 .6rem" role="img" aria-label="Round brilliant trigonometric cross-section">
        <polygon points="${poly}" fill="var(--accent)" fill-opacity="0.14" stroke="var(--accent)" stroke-width="2"/>
        <line x1="${(cx - halfD).toFixed(1)}" y1="${gTop.toFixed(1)}" x2="${(cx + halfD).toFixed(1)}" y2="${gTop.toFixed(1)}" stroke="var(--accent)" stroke-opacity="0.55" stroke-width="1"/>
        <line x1="${(cx - halfD).toFixed(1)}" y1="${gBot.toFixed(1)}" x2="${(cx + halfD).toFixed(1)}" y2="${gBot.toFixed(1)}" stroke="var(--accent)" stroke-opacity="0.55" stroke-width="1"/>
        <path d="${rayPath}" fill="none" stroke="${rayColor}" stroke-width="2" stroke-dasharray="4 3"/>
        <text x="${cx}" y="${(topY - 6).toFixed(1)}" text-anchor="middle" fill="currentColor" font-size="11" font-family="ui-monospace,monospace">Table ${res.tablePct.toFixed(1)}%</text>
        <text x="${(cx + halfD + 8).toFixed(1)}" y="${(topY + ch / 2 + 4).toFixed(1)}" fill="currentColor" opacity="0.82" font-size="10.5">CH ${res.crownHeightPct.toFixed(1)}%</text>
        <text x="${(cx + halfD + 8).toFixed(1)}" y="${(gBot + pd / 2).toFixed(1)}" fill="currentColor" opacity="0.82" font-size="10.5">PD ${res.pavilionDepthPct.toFixed(1)}%</text>
        <text x="12" y="${H - 8}" fill="${rayColor}" font-size="10.5" font-weight="600">${isLeak ? 'Schematic: Pavilion Leakage Risk (<40°)' : isExtinct ? 'Schematic: Steep Pavilion / Extinction Risk (>41.6°)' : 'Schematic: Balanced Internal Reflection'}</text>
      </svg>
    `;
  }

  function render() {
    lastRes = analyzeProportions(state.tablePct, state.crownAngle, state.pavilionAngle, state.girdlePct, state.culetPct);
    if (!lastRes) {
      $('dp-output').innerHTML = `<p class="muted">Enter valid numeric diamond proportions.</p>`;
      return;
    }
    $('dp-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">TOTAL DEPTH &amp; EDUCATIONAL ZONE</p>
        <div class="metric-value">${lastRes.totalDepthPct.toFixed(2)}% Total Depth</div>
        <p class="metric-sub" style="font-weight:600;color:var(--text)">${esc(lastRes.educationalZone)}</p>
      </div>
      ${renderProfileSvg(lastRes)}
      <div class="kv-list" style="margin-bottom:.7rem">
        <div class="kv-row"><span class="kv-label">Crown Height %</span><span class="kv-val">${lastRes.crownHeightPct.toFixed(2)}%</span></div>
        <div class="kv-row"><span class="kv-label">Pavilion Depth %</span><span class="kv-val">${lastRes.pavilionDepthPct.toFixed(2)}%</span></div>
        <div class="kv-row"><span class="kv-label">Girdle Thickness %</span><span class="kv-val">${lastRes.girdlePct.toFixed(1)}%</span></div>
        <div class="kv-row"><span class="kv-label">Culet %</span><span class="kv-val">${lastRes.culetPct.toFixed(1)}%</span></div>
      </div>
      <h3 style="margin:.3rem 0 .4rem">Optical Feedback</h3>
      <ul style="margin:0;padding-left:1.1rem;font-size:.86rem;display:grid;gap:.3rem">
        ${lastRes.opticalFeedback.map(n => `<li>${esc(n)}</li>`).join('')}
      </ul>
      <p class="muted" style="margin:.65rem 0 0;font-size:.78rem">Educational geometric reference only — not an official GIA or AGS cut grade report.</p>
    `;
  }

  $('dp-preset').onchange = e => {
    const p = DIAMOND_GRADING_DATASET.proportionPresets.find(x => x.id === e.target.value);
    if (!p) return;
    state = { tablePct: p.tablePct, crownAngle: p.crownAngle, pavilionAngle: p.pavilionAngle, girdlePct: p.girdlePct, culetPct: p.culetPct };
    $('dp-table').value = p.tablePct;
    $('dp-ca').value = p.crownAngle;
    $('dp-pa').value = p.pavilionAngle;
    $('dp-girdle').value = p.girdlePct;
    $('dp-culet').value = p.culetPct;
    render();
    ctx.showToast(`Applied ${p.label}`);
  };
  ['table', 'ca', 'pa', 'girdle', 'culet'].forEach((k, idx) => {
    const map = ['tablePct', 'crownAngle', 'pavilionAngle', 'girdlePct', 'culetPct'];
    $(`dp-${k}`).oninput = e => { state[map[idx]] = Number(e.target.value); render(); };
  });
  $('dp-copy').onclick = () => { if (lastRes) ctx.copyText(formatProportionsCopyText(lastRes), 'Proportions copied'); };
  $('dp-reset').onclick = () => {
    state = { ...defaults };
    $('dp-preset').value = '';
    $('dp-table').value = defaults.tablePct;
    $('dp-ca').value = defaults.crownAngle;
    $('dp-pa').value = defaults.pavilionAngle;
    $('dp-girdle').value = defaults.girdlePct;
    $('dp-culet').value = defaults.culetPct;
    render();
    ctx.showToast('Proportions reset');
  };

  render();
}

// ── 3. DIAMOND TYPES & LGD SCREENING WORKFLOW ───────────────────────────────
export function mountLgdScreening(container, ctx) {
  let selected = new Set();

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">SCREENING WORKFLOW · NON-PROBABILISTIC DISPOSITION ENGINE</p>
        <h1>Diamond Types &amp; LGD Screening Workflow</h1>
        <p class="muted">Evaluate observed optical, UV, physical, and instrument screening signals into transparent Pass / Refer / Alert / Inconclusive dispositions, alongside all 6 Diamond Types (IaA–IIb) and 6 instrument classes.</p>
      </div>
    </div>

    <div class="grid-2" style="margin-bottom:1rem">
      <div class="card">
        <h3 style="margin-top:0">1. Select Observed Screening Signals</h3>
        <div id="lgd-signals" style="display:grid;gap:.45rem">
          ${DIAMOND_GRADING_DATASET.screeningSignals.map(s => `
            <label class="panel" style="display:flex;align-items:flex-start;gap:.55rem;padding:.55rem .7rem;cursor:pointer">
              <input type="checkbox" data-sig="${esc(s.id)}" style="margin-top:.2rem">
              <div>
                <div style="font-size:.88rem;font-weight:600">${esc(s.label)}</div>
                <div class="muted" style="font-size:.76rem">${esc(s.category)}</div>
              </div>
            </label>
          `).join('')}
        </div>
        <div class="actions" style="margin-top:.85rem">
          <button type="button" class="btn primary" id="lgd-copy">Copy Disposition</button>
          <button type="button" class="btn" id="lgd-reset">Reset Signals</button>
        </div>
      </div>

      <div class="card" id="lgd-output"></div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <h3 style="margin-top:0">6 Diamond Types (IaA – IIb)</h3>
      <div class="grid-2">
        ${DIAMOND_GRADING_DATASET.diamondTypes.map(dt => `
          <div class="panel">
            <div style="display:flex;justify-content:space-between;gap:.5rem;margin-bottom:.25rem">
              <strong>${esc(dt.type)}</strong>
              <span class="badge">${esc(dt.nitrogen)}</span>
            </div>
            <p class="muted" style="margin:0;font-size:.83rem">${esc(dt.screeningSignificance)}</p>
          </div>
        `).join('')}
      </div>
    </div>

    <div class="card">
      <h3 style="margin-top:0">6 Screening Instrument Technology Classes</h3>
      <div class="grid-2">
        ${DIAMOND_GRADING_DATASET.screeningInstruments.map(inst => `
          <div class="panel">
            <strong>${esc(inst.name)}</strong>
            <p style="margin:.3rem 0 .25rem;font-size:.84rem"><strong>Separates:</strong> ${esc(inst.whatItSeparates)}</p>
            <p class="muted" style="margin:0;font-size:.81rem"><strong>Critical Limitation:</strong> ${esc(inst.criticalLimitation)}</p>
          </div>
        `).join('')}
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function render() {
    lastRes = evaluateScreening(selected);
    const borderCol = { alert: '#ef4444', refer: '#f59e0b', pass: '#10b981', inconclusive: '#3b82f6', idle: 'var(--border)' }[lastRes.tier];
    $('lgd-output').innerHTML = `
      <div class="metric-hero" style="border-left:4px solid ${borderCol}">
        <p class="eyebrow">SCREENING DISPOSITION</p>
        <div class="metric-value" style="font-size:clamp(1.15rem,2.1vw,1.45rem)">${esc(lastRes.disposition)}</div>
        <p class="metric-sub" style="color:var(--text)">${esc(lastRes.explanation)}</p>
      </div>
      <h3 style="margin:.75rem 0 .45rem">Recommended Next Steps</h3>
      <ul style="margin:0;padding-left:1.15rem;display:grid;gap:.4rem;font-size:.87rem">
        ${lastRes.recommendedNextSteps.map(s => `<li>${esc(s)}</li>`).join('')}
      </ul>
      <p class="muted" style="margin:.8rem 0 0;font-size:.78rem">Non-probabilistic bench triage only. Loupe inspection and thermal testers cannot conclusively separate modern CVD/HPHT lab-grown diamonds from natural stones.</p>
    `;
  }

  $('lgd-signals').querySelectorAll('input[data-sig]').forEach(cb => {
    cb.onchange = () => {
      if (cb.checked) selected.add(cb.dataset.sig);
      else selected.delete(cb.dataset.sig);
      render();
    };
  });
  $('lgd-copy').onclick = () => {
    const labels = DIAMOND_GRADING_DATASET.screeningSignals.filter(s => selected.has(s.id)).map(s => s.label);
    ctx.copyText(formatScreeningCopyText(lastRes, labels), 'Screening disposition copied');
  };
  $('lgd-reset').onclick = () => {
    selected = new Set();
    $('lgd-signals').querySelectorAll('input[data-sig]').forEach(cb => { cb.checked = false; });
    render();
    ctx.showToast('Screening signals cleared');
  };

  render();
}
