/**
 * MineralAtlas Web — Gemological Laboratories & Compliance Suite
 * Exports:
 *   - mountOpalLab (OpalLabEngine.kt + ASTM D1535 Munsell N1–N9 + C12)
 *   - mountTradeDisclosure (TradeDisclosureEngine.kt + FTC 16 CFR Part 23 + C08)
 *   - mountColoredStoneClarity (ColoredStoneClarityEngine.kt — Type I/II/III)
 *   - mountCuttingQuality (ColoredStoneClarityEngine.kt — Face-up Optical Return Simulator)
 *
 * Zero stubs; full read-only parity with Android Kotlin engines.
 */

import {
  STRUCTURES, CONSTRUCTIONS, COMMERCIAL_DESCRIPTIONS, BODY_TONES, PLAY_OF_COLOR,
  TRANSPARENCIES, POC_PATTERNS, MATRIX_PATTERNS, BRIGHTNESS_SCALES, BRIGHTNESS_VALUES,
  HYDROPHANE_STATES, TREATMENT_STATES, SYNTHESIS_STATES, STABILITY_STATES, WEIGHT_METHODS,
  SCIENTIFIC_CONFLICTS, BIBLIOGRAPHIC_SOURCES, defaultOpalInput, evaluateOpal,
  neutralToneCssHex, neutralToneLuminanceY, formatOpalCopyText,
} from '../engines/opal-lab-engine.js';

import {
  SCOPE_DISCLAIMER, MISNOMER_CAUTIONS, defaultDisclosureInput, evaluateDisclosure,
  formatDisclosureCopyText,
} from '../engines/trade-disclosure-engine.js';

import {
  COLORED_STONE_CLARITY_DATASET, BULGE_LEVELS, SYMMETRY_LEVELS, POLISH_LEVELS, CUT_STYLES,
  findClarityTypeForGem, evaluateCuttingQuality, formatCuttingQualityCopyText,
} from '../engines/colored-stone-clarity-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// ═══════════════════════════════════════════════════════════════════════════
// 1. OPAL LABORATORY
// ═══════════════════════════════════════════════════════════════════════════
export function mountOpalLab(container, ctx) {
  let state = defaultOpalInput();
  const n6Bg = neutralToneCssHex('N6');

  function renderOpalSchematicSvg(construction) {
    const W = 380, H = 96;
    if (construction === 'Doublet') {
      return `
        <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.4rem 0" role="img" aria-label="Opal doublet schematic">
          <path d="M 50 56 Q 190 14 330 56 Z" fill="#10b981" fill-opacity="0.35" stroke="#10b981" stroke-width="1.8"/>
          <rect x="50" y="56" width="280" height="5" fill="#f59e0b"/>
          <rect x="50" y="61" width="280" height="22" rx="3" fill="#1e293b" stroke="var(--border)"/>
          <text x="190" y="42" text-anchor="middle" fill="currentColor" font-size="11" font-weight="600">Thin Precious Opal Slice</text>
          <text x="190" y="76" text-anchor="middle" fill="#e2e8f0" font-size="10.5">Dark Backing (Potch / Ironstone / Glass) · Cement Seam</text>
        </svg>
      `;
    }
    if (construction === 'Triplet') {
      return `
        <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.4rem 0" role="img" aria-label="Opal triplet schematic">
          <path d="M 50 50 Q 190 4 330 50 Z" fill="#cbd5e1" fill-opacity="0.28" stroke="#94a3b8" stroke-width="1.6"/>
          <rect x="50" y="50" width="280" height="10" fill="#10b981" fill-opacity="0.55" stroke="#10b981"/>
          <rect x="50" y="60" width="280" height="22" rx="3" fill="#1e293b" stroke="var(--border)"/>
          <text x="190" y="34" text-anchor="middle" fill="currentColor" font-size="10.5">Clear Protective Dome (Quartz / Glass / Plastic)</text>
          <text x="190" y="58" text-anchor="middle" fill="#fff" font-size="9.2" font-weight="700">Ultra-Thin Opal Wafer</text>
          <text x="190" y="75" text-anchor="middle" fill="#e2e8f0" font-size="10">Dark Backing Layer</text>
        </svg>
      `;
    }
    return `
      <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.4rem 0" role="img" aria-label="Solid or natural host-rock opal schematic">
        <path d="M 50 74 Q 190 12 330 74 Z" fill="#10b981" fill-opacity="0.28" stroke="#10b981" stroke-width="1.8"/>
        ${construction === 'Natural host rock' || construction === 'Matrix' ? `<rect x="50" y="64" width="280" height="18" rx="3" fill="#78350f" fill-opacity="0.55" stroke="#b45309"/>` : ''}
        <text x="190" y="54" text-anchor="middle" fill="currentColor" font-size="11" font-weight="600">${esc(construction === 'Unknown' ? 'Solid / Unspecified Construction' : construction)}</text>
      </svg>
    `;
  }

  const sel = (id, label, opts) => `
    <div class="field">
      <label for="op-${id}">${esc(label)}</label>
      <select id="op-${id}" data-k="${id}">
        ${opts.map(o => `<option value="${esc(o)}">${esc(o || '— None —')}</option>`).join('')}
      </select>
    </div>
  `;

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">OPAL LABORATORY · ASTM D1535 N1–N9 · C12 &amp; CONF-OP-001..005</p>
        <h1>Opal Classification, Play-of-Color &amp; Hydrophane Lab</h1>
        <p class="muted">Separates mineralogical silica structure (Opal-A/CT/C) from commercial trade varieties, enforces play-of-color vs. matrix pattern consistency (C12), and provides ASTM D1535-08 Munsell N1–N9 body tone swatches on a neutral N6 surround.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div style="display:flex;justify-content:space-between;align-items:baseline;flex-wrap:wrap;gap:.5rem;margin-bottom:.5rem">
        <strong>ASTM D1535-08 Neutral Body Tone Guide (Munsell N1–N9 on N6 Mat)</strong>
        <span class="muted" style="font-size:.8rem" id="op-tone-lum">Select N1–N9 to inspect luminance Y</span>
      </div>
      <div style="background:${n6Bg};padding:.75rem;border-radius:var(--radius);border:1px solid var(--border)">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(64px,1fr));gap:.45rem" id="op-tone-strip">
          ${BODY_TONES.map(t => {
            const hex = t === 'Unknown' ? '#64748b' : neutralToneCssHex(t);
            const txtCol = ['N1', 'N2', 'N3', 'N4', 'Unknown'].includes(t) ? '#ffffff' : '#111111';
            const y = neutralToneLuminanceY(t);
            return `<button type="button" data-tone="${t}" style="background:${hex};color:${txtCol};border:2px solid transparent;border-radius:8px;padding:.45rem .3rem;cursor:pointer;font-weight:700;font-size:.82rem;text-align:center">${t}<div style="font-weight:400;font-size:.7rem;opacity:.85">${y !== null ? `Y=${(y * 100).toFixed(0)}%` : '—'}</div></button>`;
          }).join('')}
        </div>
      </div>
    </div>

    <div class="grid-2" style="margin-bottom:1rem">
      <div class="card">
        <h3 style="margin-top:0">Structured Observation Sheet</h3>
        <div class="form-grid">
          ${sel('structure', 'Silica Structure (Mineralogical)', STRUCTURES)}
          ${sel('commercialDesc', 'Commercial Variety', COMMERCIAL_DESCRIPTIONS)}
          ${sel('construction', 'Construction / Assembly', CONSTRUCTIONS)}
          ${sel('transparency', 'Transparency', TRANSPARENCIES)}
          ${sel('playOfColor', 'Play-of-Color', PLAY_OF_COLOR)}
          ${sel('pocPattern', 'Play-of-Color Pattern', POC_PATTERNS)}
          ${sel('matrixPattern', 'Matrix / Host-Rock Body Pattern', MATRIX_PATTERNS)}
          ${sel('brightnessScale', 'Brightness Scale & Polarity', BRIGHTNESS_SCALES)}
          ${sel('brightnessValue', 'Brightness Value', BRIGHTNESS_VALUES)}
          ${sel('hydrophane', 'Hydrophane Behavior', HYDROPHANE_STATES)}
          ${sel('treatment', 'Treatment Status', TREATMENT_STATES)}
          ${sel('synthesis', 'Natural / Synthetic / Imitation', SYNTHESIS_STATES)}
          ${sel('stability', 'Structural Stability', STABILITY_STATES)}
          ${sel('weightMethod', 'Weight Method', WEIGHT_METHODS)}
        </div>
        <div class="field" style="margin-top:.75rem">
          <label for="op-notes">Evidence Notes (Optional)</label>
          <input id="op-notes" type="text" placeholder="e.g. 10× loupe seam check, LWUV reaction, RI">
        </div>
        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="op-copy">Copy Assessment</button>
          <button type="button" class="btn" id="op-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="op-output"></div>
    </div>

    <div class="card">
      <h3 style="margin-top:0">5 Scientific Conflict Guardrails (CONF-OP-001 – CONF-OP-005)</h3>
      <div class="grid-2" style="margin-bottom:.85rem">
        ${SCIENTIFIC_CONFLICTS.map(c => `
          <div class="panel">
            <span class="badge">${esc(c.id)}</span>
            <strong style="display:block;margin:.3rem 0 .2rem">${esc(c.topic)}</strong>
            <p class="muted" style="margin:0;font-size:.82rem">${esc(c.guardRule)}</p>
          </div>
        `).join('')}
      </div>
      <details>
        <summary style="cursor:pointer;font-weight:600;font-size:.88rem">Bibliographic Sources (${BIBLIOGRAPHIC_SOURCES.length})</summary>
        <ul style="margin:.45rem 0 0;padding-left:1.1rem;font-size:.82rem" class="muted">
          ${BIBLIOGRAPHIC_SOURCES.map(s => `<li>${esc(s)}</li>`).join('')}
        </ul>
      </details>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function syncControls() {
    container.querySelectorAll('select[data-k]').forEach(s => { s.value = state[s.dataset.k]; });
    $('op-notes').value = state.evidenceNotes;
  }

  function render() {
    lastRes = evaluateOpal(state);
    const y = neutralToneLuminanceY(state.bodyTone);
    $('op-tone-lum').textContent = y !== null ? `Selected ${state.bodyTone} · ASTM D1535 Y = ${(y * 100).toFixed(2)}%` : 'Selected: Unknown (illustrative display guide only)';
    $('op-tone-strip').querySelectorAll('button[data-tone]').forEach(b => {
      b.style.borderColor = b.dataset.tone === state.bodyTone ? '#10b981' : 'transparent';
      b.style.boxShadow = b.dataset.tone === state.bodyTone ? '0 0 0 2px rgba(16,185,129,.45)' : 'none';
    });

    const listBlock = (title, items, accent) => items.length ? `
      <div class="panel" style="border-left:4px solid ${accent};margin-bottom:.6rem">
        <strong style="display:block;margin-bottom:.25rem">${esc(title)} (${items.length})</strong>
        <ul style="margin:0;padding-left:1.1rem;font-size:.84rem;display:grid;gap:.25rem">
          ${items.map(i => `<li>${esc(i)}</li>`).join('')}
        </ul>
      </div>
    ` : '';

    $('op-output').innerHTML = `
      <div class="metric-hero" style="border-left:4px solid ${lastRes.isValid ? '#10b981' : '#ef4444'}">
        <p class="eyebrow">EVALUATION STATUS</p>
        <div class="metric-value" style="font-size:clamp(1.15rem,2vw,1.45rem)">${lastRes.isValid ? 'Scientifically Consistent Record' : 'Blocked — Resolve Contradiction'}</div>
        <p class="metric-sub" style="font-size:.81rem;font-family:ui-monospace,monospace">${esc(lastRes.structuredSummary)}</p>
      </div>
      ${renderOpalSchematicSvg(state.construction)}
      ${listBlock('Blocking Contradictions', lastRes.blockingErrors, '#ef4444')}
      ${listBlock('Required Disclosure Flags', lastRes.disclosureFlags, '#f59e0b')}
      ${listBlock('Scientific Guardrails', lastRes.scientificWarnings, '#3b82f6')}
      ${listBlock('Care & Handling Guidance', lastRes.careGuidance, '#10b981')}
    `;
  }

  $('op-tone-strip').querySelectorAll('button[data-tone]').forEach(b => {
    b.onclick = () => { state.bodyTone = b.dataset.tone; render(); };
  });
  container.querySelectorAll('select[data-k]').forEach(s => {
    s.onchange = e => { state[s.dataset.k] = e.target.value; render(); };
  });
  $('op-notes').oninput = e => { state.evidenceNotes = e.target.value; };
  $('op-copy').onclick = () => { if (lastRes) ctx.copyText(formatOpalCopyText(lastRes, state), 'Opal assessment copied'); };
  $('op-reset').onclick = () => { state = defaultOpalInput(); syncControls(); render(); ctx.showToast('Opal Lab reset'); };

  syncControls();
  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 2. TRADE DISCLOSURE & MISNOMER CHECKER (U.S. FTC 16 CFR PART 23)
// ═══════════════════════════════════════════════════════════════════════════
export function mountTradeDisclosure(container, ctx) {
  let state = defaultDisclosureInput();
  let misQuery = '';

  const SCENARIOS = [
    {
      label: 'C08 Treated/Unheated Conflict',
      data: { ...defaultDisclosureInput(), description: 'Natural unheated Burma ruby ring, vivid pigeon blood color', treated: true, treatmentPermanent: false, specialCareRequired: true, valueAffected: true },
    },
    {
      label: 'Misnomer: Smoky Topaz',
      data: { ...defaultDisclosureInput(), description: '14K yellow gold vintage smoky topaz pendant', treated: false },
    },
    {
      label: 'Imitation Cultured Pearl (P1)',
      data: { ...defaultDisclosureInput(), description: 'Majorca cultured pearl necklace 18 inch', treated: false, imitationPearl: true },
    },
    {
      label: 'Hollow "Solid Gold" (M1)',
      data: { ...defaultDisclosureInput(), description: 'Solid 14K gold rope chain with rhodium accents', treated: false, hollowPreciousMetal: true, rhodiumPlated: true },
    },
  ];

  const triSelect = (id, label) => `
    <div class="field">
      <label for="td-${id}">${esc(label)}</label>
      <select id="td-${id}" data-tri="${id}">
        <option value="null">Unknown / Not Specified</option>
        <option value="true">Yes</option>
        <option value="false">No</option>
      </select>
    </div>
  `;

  const boolCheck = (id, label) => `
    <label style="display:inline-flex;align-items:center;gap:.45rem;font-size:.86rem;cursor:pointer">
      <input type="checkbox" id="td-${id}" data-bool="${id}"> ${esc(label)}
    </label>
  `;

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">TRADE COMPLIANCE ADVISORY · U.S. FTC 16 CFR PART 23 · GATE C08</p>
        <h1>Trade Disclosure &amp; Misnomer Checker</h1>
        <p class="muted">${esc(SCOPE_DISCLAIMER)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="chip-row" id="td-scenarios">
        <span class="muted" style="font-size:.82rem;align-self:center;margin-right:.25rem">Test Scenarios:</span>
        ${SCENARIOS.map((s, i) => `<button type="button" class="chip" data-sc="${i}">${esc(s.label)}</button>`).join('')}
      </div>
    </div>

    <div class="grid-2" style="margin-bottom:1rem">
      <div class="card">
        <div class="field" style="margin-bottom:.8rem">
          <label for="td-desc">Merchandise / Listing Description</label>
          <textarea id="td-desc" rows="4" placeholder="Paste or type a gemstone, pearl, or jewelry description to review against FTC 16 CFR Part 23 rules and misnomer cautions..."></textarea>
        </div>

        <div class="form-grid" style="margin-bottom:.8rem">
          ${triSelect('treated', 'Material Treated?')}
          ${triSelect('treatmentPermanent', 'Treatment Permanent?')}
          ${triSelect('specialCareRequired', 'Special Care Required?')}
          ${triSelect('valueAffected', 'Value Materially Affected?')}
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(185px,1fr));gap:.5rem;margin-bottom:.9rem">
          ${boolCheck('nonMinedOrSynthetic', 'Non-Mined / Lab-Grown / Synthetic')}
          ${boolCheck('compositeOrAssembled', 'Composite / Doublet / Glass-Filled')}
          ${boolCheck('imitationPearl', 'Imitation Pearl')}
          ${boolCheck('culturedOrNaturalPearl', 'Cultured / Natural Pearl')}
          ${boolCheck('hollowPreciousMetal', 'Hollow Precious Metal')}
          ${boolCheck('rhodiumPlated', 'Rhodium Plated')}
          ${boolCheck('vermeilClaim', 'Vermeil Claim')}
        </div>

        <div class="actions">
          <button type="button" class="btn primary" id="td-copy">Copy Advisory Report</button>
          <button type="button" class="btn" id="td-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="td-output"></div>
    </div>

    <div class="card">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap;margin-bottom:.6rem">
        <h3 style="margin:0">Documented Misnomer Cautions (${MISNOMER_CAUTIONS.length})</h3>
        <input id="td-mis-q" type="text" placeholder="Filter misnomers..." style="max-width:240px">
      </div>
      <div id="td-mis-list" class="grid-2"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function syncControls() {
    $('td-desc').value = state.description;
    container.querySelectorAll('select[data-tri]').forEach(s => {
      const v = state[s.dataset.tri];
      s.value = v === true ? 'true' : v === false ? 'false' : 'null';
    });
    container.querySelectorAll('input[data-bool]').forEach(cb => {
      cb.checked = !!state[cb.dataset.bool];
    });
  }

  function render() {
    lastRes = evaluateDisclosure(state);
    const statusColor = lastRes.hasBlockingConflict ? '#ef4444' : lastRes.findings.length ? '#f59e0b' : '#10b981';
    const sevCol = id => id === 'CONFLICT' ? '#ef4444' : id === 'DISCLOSURE' ? '#f59e0b' : '#3b82f6';

    $('td-output').innerHTML = `
      <div class="metric-hero" style="border-left:4px solid ${statusColor};margin-bottom:.75rem">
        <p class="eyebrow">ADVISORY REVIEW RESULT</p>
        <div class="metric-value" style="font-size:clamp(1.15rem,2vw,1.45rem)">${lastRes.hasBlockingConflict ? 'Blocking Conflict Detected' : lastRes.findings.length ? `${lastRes.findings.length} Advisory Finding(s)` : 'No Conflicts Triggered'}</div>
        <p class="metric-sub">Advisory check only — confirm final legal wording independently.</p>
      </div>
      <div style="display:grid;gap:.55rem">
        ${lastRes.findings.map(f => `
          <div class="panel" style="border-left:4px solid ${sevCol(f.severity.id)}">
            <div style="display:flex;justify-content:space-between;gap:.4rem;flex-wrap:wrap;margin-bottom:.25rem">
              <strong>${esc(f.ruleId)} · FTC §${esc(f.section)}</strong>
              <span class="badge">${esc(f.severity.label)}</span>
            </div>
            <p style="margin:0;font-size:.86rem">${esc(f.message)}</p>
          </div>
        `).join('') || `<p class="muted">No FTC Part 23 advisory findings triggered for the current structured inputs and wording.</p>`}
      </div>
      ${lastRes.misnomerHits.length ? `
        <h3 style="margin:.8rem 0 .4rem">Triggered Misnomer Warnings (${lastRes.misnomerHits.length})</h3>
        <div style="display:grid;gap:.45rem">
          ${lastRes.misnomerHits.map(([term, note]) => `
            <div class="panel" style="border-left:4px solid #ef4444">
              <strong>"${esc(term)}"</strong>
              <p class="muted" style="margin:.2rem 0 0;font-size:.84rem">${esc(note)}</p>
            </div>
          `).join('')}
        </div>
      ` : ''}
    `;

    const mq = misQuery.trim().toLowerCase();
    const filteredMis = MISNOMER_CAUTIONS.filter(([t, n]) => !mq || t.includes(mq) || n.toLowerCase().includes(mq));
    $('td-mis-list').innerHTML = filteredMis.map(([t, n]) => `
      <div class="panel">
        <strong style="text-transform:capitalize">${esc(t)}</strong>
        <p class="muted" style="margin:.2rem 0 0;font-size:.82rem">${esc(n)}</p>
      </div>
    `).join('') || `<p class="muted">No matching misnomers.</p>`;
  }

  $('td-desc').oninput = e => { state.description = e.target.value; render(); };
  container.querySelectorAll('select[data-tri]').forEach(s => {
    s.onchange = e => {
      state[s.dataset.tri] = e.target.value === 'true' ? true : e.target.value === 'false' ? false : null;
      render();
    };
  });
  container.querySelectorAll('input[data-bool]').forEach(cb => {
    cb.onchange = e => { state[cb.dataset.bool] = e.target.checked; render(); };
  });
  $('td-scenarios').querySelectorAll('button[data-sc]').forEach(b => {
    b.onclick = () => {
      state = { ...SCENARIOS[Number(b.dataset.sc)].data };
      syncControls();
      render();
      ctx.showToast(`Loaded scenario: ${SCENARIOS[Number(b.dataset.sc)].label}`);
    };
  });
  $('td-mis-q').oninput = e => { misQuery = e.target.value; render(); };
  $('td-copy').onclick = () => { if (lastRes) ctx.copyText(formatDisclosureCopyText(lastRes, state.description), 'Disclosure report copied'); };
  $('td-reset').onclick = () => { state = defaultDisclosureInput(); misQuery = ''; $('td-mis-q').value = ''; syncControls(); render(); ctx.showToast('Disclosure checker reset'); };

  syncControls();
  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 3. COLORED STONE CLARITY TYPES (TYPE I / II / III)
// ═══════════════════════════════════════════════════════════════════════════
export function mountColoredStoneClarity(container, ctx) {
  let query = '';
  let typeFilter = 'All';
  const totalGems = COLORED_STONE_CLARITY_DATASET.clarityTypes.reduce((a, t) => a + t.gemstones.length, 0);

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">COLORED GEMSTONE GRADING · ${totalGems} MAPPED GEMSTONES</p>
        <h1>Colored Stone Clarity Types (Type I / II / III)</h1>
        <p class="muted">GIA colored gemstone clarity classification contrasting Type I (normally eye-clean), Type II (typically included), and Type III (almost always included) expectations across VVS, VS, SI, and I grades.</p>
      </div>
    </div>

    <div class="grid-3" style="margin-bottom:1rem">
      ${COLORED_STONE_CLARITY_DATASET.clarityTypes.map(ct => `
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.35rem">
            <h3 style="margin:0">${esc(ct.type)}</h3>
            <span class="badge">${ct.gemstones.length} gems</span>
          </div>
          <div style="font-weight:600;font-size:.88rem;margin-bottom:.35rem">${esc(ct.headline)}</div>
          <p class="muted" style="font-size:.82rem;margin:0 0 .55rem">${esc(ct.description)}</p>
          <div style="font-size:.8rem;display:grid;gap:.25rem">
            <div><strong>VVS:</strong> ${esc(ct.vvsExpectation)}</div>
            <div><strong>VS:</strong> ${esc(ct.vsExpectation)}</div>
            <div><strong>SI:</strong> ${esc(ct.siExpectation)}</div>
            <div><strong>I:</strong> ${esc(ct.iExpectation)}</div>
          </div>
        </div>
      `).join('')}
    </div>

    <div class="card">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap;margin-bottom:.75rem">
        <div class="chip-row" id="csc-types">
          ${['All', 'Type I', 'Type II', 'Type III'].map(t => `<button type="button" class="chip" data-t="${t}" aria-pressed="${t === 'All'}">${t}</button>`).join('')}
        </div>
        <div class="actions">
          <input id="csc-q" type="text" placeholder="Search gemstone (e.g. Emerald, Ruby, Aquamarine)..." style="min-width:220px">
          <button type="button" class="btn primary" id="csc-copy">Copy List</button>
          <button type="button" class="btn" id="csc-reset">Reset</button>
        </div>
      </div>
      <h3 id="csc-count" style="margin:0 0 .6rem">Mapped Gemstones (${totalGems})</h3>
      <div id="csc-grid" class="grid-3"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('csc-types').querySelectorAll('button[data-t]').forEach(b => {
      b.setAttribute('aria-pressed', String(b.dataset.t === typeFilter));
    });
    const list = findClarityTypeForGem(query, typeFilter);
    $('csc-count').textContent = `Mapped Gemstones (${list.length} / ${totalGems})`;
    $('csc-grid').innerHTML = list.map(({ gem, profile }) => `
      <div class="panel">
        <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.2rem">
          <strong>${esc(gem)}</strong>
          <span class="badge">${esc(profile.type)}</span>
        </div>
        <div class="muted" style="font-size:.78rem">${esc(profile.headline)}</div>
      </div>
    `).join('') || `<p class="muted">No gemstones match your query.</p>`;
  }

  $('csc-types').querySelectorAll('button[data-t]').forEach(b => {
    b.onclick = () => { typeFilter = b.dataset.t; render(); };
  });
  $('csc-q').oninput = e => { query = e.target.value; render(); };
  $('csc-copy').onclick = () => {
    const list = findClarityTypeForGem(query, typeFilter);
    const txt = `MineralAtlas Colored Stone Clarity Types (${list.length} gemstones)\n` + list.map(x => `• ${x.gem}: ${x.profile.type} (${x.profile.headline})`).join('\n');
    ctx.copyText(txt, 'Clarity list copied');
  };
  $('csc-reset').onclick = () => { query = ''; typeFilter = 'All'; $('csc-q').value = ''; render(); ctx.showToast('Clarity filter reset'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 4. COLORED STONE CUTTING QUALITY EVALUATOR
// ═══════════════════════════════════════════════════════════════════════════
export function mountCuttingQuality(container, ctx) {
  const defaults = { windowingPct: 10, extinctionPct: 15, bulgeLevel: 'Slight', symmetryLevel: 'Good', polishLevel: 'Good', cutStyle: 'Fine Commercial' };
  let state = { ...defaults };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">COLORED STONE OPTICS · FACE-UP RETURN SIMULATOR</p>
        <h1>Colored Stone Cutting Quality Evaluator</h1>
        <p class="muted">Transparent qualitative evaluation of face-up optical return — balancing active brilliance %, windowing %, extinction %, pavilion bulge, symmetry, and polish with zero invented numeric grade scores.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.8rem">
          <label for="cq-win">Windowing % (<strong id="cq-win-val">10%</strong>)</label>
          <input id="cq-win" type="range" min="0" max="100" step="5" value="10">
        </div>
        <div class="field" style="margin-bottom:.8rem">
          <label for="cq-ext">Extinction % (<strong id="cq-ext-val">15%</strong>)</label>
          <input id="cq-ext" type="range" min="0" max="100" step="5" value="15">
        </div>
        <div class="form-grid">
          <div class="field">
            <label for="cq-bulge">Pavilion Bulge</label>
            <select id="cq-bulge">${BULGE_LEVELS.map(v => `<option value="${v}">${v}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="cq-sym">Outline / Profile Symmetry</label>
            <select id="cq-sym">${SYMMETRY_LEVELS.map(v => `<option value="${v}">${v}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="cq-pol">Polish Quality</label>
            <select id="cq-pol">${POLISH_LEVELS.map(v => `<option value="${v}">${v}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="cq-style">Cut Style</label>
            <select id="cq-style">${CUT_STYLES.map(v => `<option value="${esc(v)}">${esc(v)}</option>`).join('')}</select>
          </div>
        </div>
        <div class="actions" style="margin-top:.95rem">
          <button type="button" class="btn primary" id="cq-copy">Copy Evaluation</button>
          <button type="button" class="btn" id="cq-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="cq-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function renderOpticalSvg(res) {
    const W = 400, H = 190, cx = 200, cy = 88;
    const winRx = Math.sqrt(res.windowingPct / 100) * 84;
    const winRy = Math.sqrt(res.windowingPct / 100) * 58;
    const extAlpha = Math.min(0.88, (res.extinctionPct / 100) * 1.15);

    return `
      <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;margin:.35rem 0 .6rem" role="img" aria-label="Face-up optical return simulation">
        <defs>
          <pattern id="cq-grid" width="12" height="12" patternUnits="userSpaceOnUse">
            <path d="M 12 0 L 0 0 0 12" fill="none" stroke="currentColor" stroke-opacity="0.22" stroke-width="1"/>
          </pattern>
        </defs>
        <ellipse cx="${cx}" cy="${cy}" rx="108" ry="72" fill="#059669" fill-opacity="0.82" stroke="#34d399" stroke-width="2"/>
        <!-- Facet rays -->
        <polygon points="${cx - 64},${cy - 40} ${cx + 64},${cy - 40} ${cx + 88},${cy} ${cx + 64},${cy + 40} ${cx - 64},${cy + 40} ${cx - 88},${cy}" fill="#34d399" fill-opacity="0.28" stroke="#a7f3d0" stroke-width="1"/>
        <!-- Extinction zones on shoulders -->
        ${res.extinctionPct > 0 ? `
          <path d="M ${cx - 106} ${cy} Q ${cx - 62} ${cy - 68} ${cx - 16} ${cy - 68} L ${cx - 40} ${cy} L ${cx - 16} ${cy + 68} Q ${cx - 62} ${cy + 68} ${cx - 106} ${cy} Z" fill="#020617" opacity="${extAlpha.toFixed(2)}"/>
          <path d="M ${cx + 106} ${cy} Q ${cx + 62} ${cy - 68} ${cx + 16} ${cy - 68} L ${cx + 40} ${cy} L ${cx + 16} ${cy + 68} Q ${cx + 62} ${cy + 68} ${cx + 106} ${cy} Z" fill="#020617" opacity="${extAlpha.toFixed(2)}"/>
        ` : ''}
        <!-- Windowing see-through zone -->
        ${res.windowingPct > 0 ? `
          <ellipse cx="${cx}" cy="${cy}" rx="${winRx.toFixed(1)}" ry="${winRy.toFixed(1)}" fill="var(--bg)" fill-opacity="0.85" stroke="#fde047" stroke-width="1.3" stroke-dasharray="3 2"/>
          <ellipse cx="${cx}" cy="${cy}" rx="${winRx.toFixed(1)}" ry="${winRy.toFixed(1)}" fill="url(#cq-grid)"/>
        ` : ''}
        <text x="${cx}" y="${H - 10}" text-anchor="middle" fill="currentColor" font-size="11" font-family="ui-monospace,monospace">Active Return ~${res.brillianceEstimatePct}% · Window ${res.windowingPct}% · Extinction ${res.extinctionPct}%</text>
      </svg>
    `;
  }

  function syncControls() {
    $('cq-win').value = state.windowingPct;
    $('cq-ext').value = state.extinctionPct;
    $('cq-bulge').value = state.bulgeLevel;
    $('cq-sym').value = state.symmetryLevel;
    $('cq-pol').value = state.polishLevel;
    $('cq-style').value = state.cutStyle;
  }

  function render() {
    $('cq-win-val').textContent = `${state.windowingPct}%`;
    $('cq-ext-val').textContent = `${state.extinctionPct}%`;
    lastRes = evaluateCuttingQuality(state);

    $('cq-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">FACE-UP OPTICAL RETURN ESTIMATE</p>
        <div class="metric-value">~${lastRes.brillianceEstimatePct}% Active Return</div>
        <p class="metric-sub" style="color:var(--text)">${esc(lastRes.qualitativeSummary)}</p>
      </div>
      ${renderOpticalSvg(lastRes)}
      <h3 style="margin:.3rem 0 .35rem">Optical Findings</h3>
      <ul style="margin:0 0 .65rem;padding-left:1.1rem;font-size:.85rem;display:grid;gap:.25rem">
        ${lastRes.findings.map(f => `<li>${esc(f)}</li>`).join('')}
      </ul>
      <h3 style="margin:.3rem 0 .35rem">Bench Recommendations</h3>
      <ul style="margin:0;padding-left:1.1rem;font-size:.85rem;display:grid;gap:.25rem">
        ${lastRes.benchRecommendations.map(r => `<li>${esc(r)}</li>`).join('')}
      </ul>
    `;
  }

  $('cq-win').oninput = e => { state.windowingPct = Number(e.target.value); render(); };
  $('cq-ext').oninput = e => { state.extinctionPct = Number(e.target.value); render(); };
  $('cq-bulge').onchange = e => { state.bulgeLevel = e.target.value; render(); };
  $('cq-sym').onchange = e => { state.symmetryLevel = e.target.value; render(); };
  $('cq-pol').onchange = e => { state.polishLevel = e.target.value; render(); };
  $('cq-style').onchange = e => { state.cutStyle = e.target.value; render(); };
  $('cq-copy').onclick = () => { if (lastRes) ctx.copyText(formatCuttingQualityCopyText(lastRes), 'Cutting evaluation copied'); };
  $('cq-reset').onclick = () => { state = { ...defaults }; syncControls(); render(); ctx.showToast('Cutting evaluator reset'); };

  syncControls();
  render();
}
