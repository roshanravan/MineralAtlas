/**
 * MineralAtlas Web — Gemological Atlases & Separation UI Suite
 * Exports:
 *   - mountTreatmentsSynthetics
 *   - mountSeparationAssistant
 *   - mountOriginsAtlas
 *   - mountOpticalPhenomena
 *   - mountTradeColorTerms
 */

import {
  TREATMENTS_SYNTHETICS_DATASET,
  SCIENTIFIC_GUARDRAIL_NOTICE as TS_GUARDRAIL,
  filterCodes,
  buildDisclosure,
  evaluateSeparation,
} from '../engines/treatments-synthetics-engine.js';

import {
  ORIGINS_PHENOMENA_DATASET,
  ORIGIN_GUARDRAIL,
  filterDeposits,
  filterPhenomena,
  buildProvenanceAuditSummary,
} from '../engines/origins-phenomena-engine.js';

import {
  TRADE_COLOR_DATASET,
  SCIENTIFIC_GUARDRAIL_NOTICE as TC_GUARDRAIL,
  filterTerms,
  formatTradeTermCopyText,
} from '../engines/trade-color-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// ═══════════════════════════════════════════════════════════════════════════
// 1. TREATMENTS & ENHANCEMENT CODES
// ═══════════════════════════════════════════════════════════════════════════
export function mountTreatmentsSynthetics(container, ctx) {
  let state = { tab: 'codes', query: '', gemName: 'Emerald', selectedCodes: new Set(['F']) };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">AGTA · CIBJO · LMHC ENHANCEMENT REFERENCE</p>
        <h1>Treatments &amp; Enhancement Codes</h1>
        <p class="muted">Browse all ${TREATMENTS_SYNTHETICS_DATASET.enhancementCodes.length} international treatment codes, compose transparent disclosure statements, and triage emerald fracture fillers.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="ts-tabs" role="tablist">
          <button type="button" class="chip" data-tab="codes" aria-pressed="true">Enhancement Codes (${TREATMENTS_SYNTHETICS_DATASET.enhancementCodes.length})</button>
          <button type="button" class="chip" data-tab="builder" aria-pressed="false">Disclosure Builder</button>
          <button type="button" class="chip" data-tab="emerald" aria-pressed="false">Emerald Filler Triage (${TREATMENTS_SYNTHETICS_DATASET.emeraldFillers.length})</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="ts-copy">Copy Disclosure</button>
          <button type="button" class="btn" id="ts-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="ts-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('ts-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('ts-body');

    if (state.tab === 'codes') {
      const list = filterCodes(state.query);
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="field">
            <label for="ts-q">Search Codes, Treatments, or Gemstones (${list.length} / ${TREATMENTS_SYNTHETICS_DATASET.enhancementCodes.length})</label>
            <input id="ts-q" type="text" value="${esc(state.query)}" placeholder="e.g. heat, beryllium, lead glass, fracture, ruby, emerald">
          </div>
        </div>
        <div class="grid-2">
          ${list.map(c => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.5rem;align-items:baseline;margin-bottom:.3rem">
                <strong style="font-size:1.05rem">${esc(c.code)} — ${esc(c.name)}</strong>
                <span class="tag accent">${esc(c.system)}</span>
              </div>
              <p style="margin:0 0 .35rem;font-size:.86rem">${esc(c.meaning)}</p>
              <p style="margin:0 0 .3rem;font-size:.82rem"><strong>Common Gems:</strong> ${esc((c.commonGems || []).join(', '))}</p>
              <p style="margin:0 0 .3rem;font-size:.82rem"><strong>Stability:</strong> ${esc(c.stability)}</p>
              <p class="muted" style="margin:0;font-size:.8rem"><strong>Care Warning:</strong> ${esc(c.careWarning)}</p>
            </div>
          `).join('') || `<p class="muted">No codes match your query.</p>`}
        </div>
      `;
      $('ts-q').oninput = e => { state.query = e.target.value; render(); };
    } else if (state.tab === 'builder') {
      const summary = buildDisclosure(state.gemName, state.selectedCodes);
      body.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <div class="field" style="margin-bottom:.75rem">
              <label for="ts-gem">Gemstone Name</label>
              <input id="ts-gem" type="text" value="${esc(state.gemName)}" placeholder="e.g. Colombian Emerald, Mozambique Ruby">
            </div>
            <p class="muted" style="font-size:.82rem;margin:0 0 .45rem">Select Applicable Enhancement Codes:</p>
            <div style="display:grid;gap:.35rem;max-height:360px;overflow:auto">
              ${TREATMENTS_SYNTHETICS_DATASET.enhancementCodes.map(c => `
                <label class="panel" style="display:flex;align-items:flex-start;gap:.5rem;padding:.48rem .65rem;cursor:pointer">
                  <input type="checkbox" data-code="${esc(c.code)}" ${state.selectedCodes.has(c.code) ? 'checked' : ''} style="margin-top:.2rem">
                  <div>
                    <strong style="font-size:.86rem">${esc(c.code)} · ${esc(c.name)}</strong>
                    <div class="muted" style="font-size:.77rem">${esc(c.system)}</div>
                  </div>
                </label>
              `).join('')}
            </div>
          </div>

          <div class="card">
            <div class="metric-hero" style="border-left:4px solid ${summary.specialCareRequired ? '#f59e0b' : 'var(--accent)'}">
              <p class="eyebrow">DISCLOSURE DRAFT</p>
              <div class="metric-value" style="font-size:1.2rem">${summary.codes.length} Code(s) Selected${summary.specialCareRequired ? ' · Special Care Required' : ''}</div>
            </div>
            <pre class="telemetry-box">${esc(summary.disclosureText)}</pre>
            ${summary.careCautions.length ? `
              <h3 style="margin:.75rem 0 .35rem">Treatment Care Warnings</h3>
              <ul style="margin:0;padding-left:1.1rem;font-size:.84rem;display:grid;gap:.25rem">
                ${summary.careCautions.map(w => `<li>${esc(w)}</li>`).join('')}
              </ul>
            ` : ''}
          </div>
        </div>
      `;
      $('ts-gem').oninput = e => { state.gemName = e.target.value; render(); };
      body.querySelectorAll('input[data-code]').forEach(cb => {
        cb.onchange = () => {
          if (cb.checked) state.selectedCodes.add(cb.dataset.code);
          else state.selectedCodes.delete(cb.dataset.code);
          render();
        };
      });
    } else {
      body.innerHTML = `
        <div class="grid-2">
          ${TREATMENTS_SYNTHETICS_DATASET.emeraldFillers.map(f => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.35rem">
                <strong>${esc(f.name)}</strong>
                <span class="tag accent">${esc(f.category)}</span>
              </div>
              <div class="kv-list">
                <div class="kv-row"><span class="kv-label">Refractive Index</span><span class="kv-val">${esc(f.refractiveIndex)}</span></div>
                <div class="kv-row"><span class="kv-label">Flash Effect</span><span class="kv-val">${esc(f.flashEffect)}</span></div>
                <div class="kv-row"><span class="kv-label">UV Reaction</span><span class="kv-val">${esc(f.uvReaction)}</span></div>
                <div class="kv-row"><span class="kv-label">Stability</span><span class="kv-val">${esc(f.stability)}</span></div>
                <div class="kv-row"><span class="kv-label">Reversibility</span><span class="kv-val">${esc(f.reversibility)}</span></div>
              </div>
              <p style="margin:.35rem 0 .25rem;font-size:.83rem"><strong>Market Impact:</strong> ${esc(f.marketImpact)}</p>
              <p class="muted" style="margin:0;font-size:.8rem"><strong>Care:</strong> ${esc(f.careGuidance)}</p>
            </div>
          `).join('')}
        </div>
      `;
    }
  }

  $('ts-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; render(); }; });
  $('ts-copy').onclick = () => {
    const summary = buildDisclosure(state.gemName, state.selectedCodes);
    ctx.copyText(summary.disclosureText, 'Disclosure statement copied');
  };
  $('ts-reset').onclick = () => { state = { tab: 'codes', query: '', gemName: 'Emerald', selectedCodes: new Set(['F']) }; render(); ctx.showToast('Treatments tool reset'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 2. NATURAL VS. SYNTHETIC & SIMULANT SEPARATION ASSISTANT
// ═══════════════════════════════════════════════════════════════════════════
export function mountSeparationAssistant(container, ctx) {
  const gemFilters = ['All', 'Ruby', 'Sapphire', 'Emerald', 'Diamond', 'Alexandrite', 'Spinel', 'Opal', 'Quartz'];
  let state = { selectedClues: new Set(), gemFilter: 'All' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">DIAGNOSTIC SEPARATION · 14 SYNTHETICS &amp; SIMULANTS · ZERO INVENTED %</p>
        <h1>Natural vs. Synthetic &amp; Simulant Separation</h1>
        <p class="muted">${esc(TS_GUARDRAIL)}</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.75rem">
          <label for="sep-gem">Target Gemstone Filter</label>
          <select id="sep-gem">${gemFilters.map(g => `<option value="${g}">${g}</option>`).join('')}</select>
        </div>
        <h3 style="margin:.2rem 0 .5rem">Observed Microscopic, Optical &amp; UV Clues</h3>
        <div id="sep-clues" style="display:grid;gap:.38rem;max-height:420px;overflow:auto">
          ${TREATMENTS_SYNTHETICS_DATASET.diagnosticClues.map(cl => `
            <label class="panel" style="display:flex;align-items:flex-start;gap:.5rem;padding:.48rem .65rem;cursor:pointer">
              <input type="checkbox" data-cl="${esc(cl.id)}" style="margin-top:.2rem">
              <div>
                <div style="font-size:.86rem;font-weight:600">${esc(cl.label)}</div>
                <div class="muted" style="font-size:.75rem">${esc(cl.category)}</div>
              </div>
            </label>
          `).join('')}
        </div>
        <div class="actions" style="margin-top:.85rem">
          <button type="button" class="btn primary" id="sep-copy">Copy Separation Report</button>
          <button type="button" class="btn" id="sep-reset">Reset Clues</button>
        </div>
      </div>

      <div class="card" id="sep-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastHits = [];

  function render() {
    lastHits = evaluateSeparation(state.selectedClues, state.gemFilter);
    $('sep-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">EVIDENCE ALIGNMENT</p>
        <div class="metric-value" style="font-size:1.25rem">${lastHits.length} Candidate Profile(s) · ${state.selectedClues.size} Clue(s) Selected</div>
        <p class="metric-sub">Evidence alignment tiers only — strictly zero invented probability scores.</p>
      </div>
      <div style="display:grid;gap:.6rem;max-height:520px;overflow:auto">
        ${lastHits.map(h => `
          <div class="panel" style="border-left:4px solid ${h.requiresAdvancedLab ? '#f59e0b' : 'var(--accent)'}">
            <div style="display:flex;justify-content:space-between;gap:.4rem;flex-wrap:wrap;margin-bottom:.25rem">
              <strong>${esc(h.entry.name)}</strong>
              <span class="tag ${h.requiresAdvancedLab ? 'warn' : 'accent'}">${esc(h.entry.category)}</span>
            </div>
            <div style="font-size:.82rem;font-weight:700;color:var(--accent);margin-bottom:.25rem">${esc(h.alignmentTier)}</div>
            <div class="muted" style="font-size:.79rem;margin-bottom:.3rem">Imitates: <strong>${esc(h.entry.imitatedGem)}</strong></div>
            ${h.matchedClues.length ? `<div class="chip-row" style="margin-bottom:.35rem">${h.matchedClues.map(m => `<span class="tag">${esc(m)}</span>`).join('')}</div>` : ''}
            <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Key Diagnostics:</strong> ${esc(h.entry.keyDiagnostics)}</p>
            <p style="margin:0 0 .25rem;font-size:.81rem"><strong>Bench Tests:</strong> ${esc(h.entry.benchTests)}</p>
            <p class="muted" style="margin:0;font-size:.79rem"><strong>Lab Referral:</strong> ${esc(h.entry.labReferralRequired)}</p>
          </div>
        `).join('') || `<p class="muted">No profiles match the selected clue combination and gemstone filter.</p>`}
      </div>
    `;
  }

  $('sep-gem').onchange = e => { state.gemFilter = e.target.value; render(); };
  $('sep-clues').querySelectorAll('input[data-cl]').forEach(cb => {
    cb.onchange = () => {
      if (cb.checked) state.selectedClues.add(cb.dataset.cl);
      else state.selectedClues.delete(cb.dataset.cl);
      render();
    };
  });
  $('sep-copy').onclick = () => {
    const txt = [
      `MineralAtlas Natural vs. Synthetic Separation Summary (Filter: ${state.gemFilter}, Clues: ${state.selectedClues.size})`,
      ...lastHits.slice(0, 8).map(h => `• ${h.entry.name} [${h.alignmentTier}] — Lab: ${h.entry.labReferralRequired}`),
      `Guardrail: ${TS_GUARDRAIL}`,
    ].join('\n');
    ctx.copyText(txt, 'Separation report copied');
  };
  $('sep-reset').onclick = () => {
    state = { selectedClues: new Set(), gemFilter: 'All' };
    $('sep-gem').value = 'All';
    $('sep-clues').querySelectorAll('input[data-cl]').forEach(cb => { cb.checked = false; });
    render();
    ctx.showToast('Separation clues cleared');
  };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 3. GEMSTONE ORIGINS & PROVENANCE ATLAS
// ═══════════════════════════════════════════════════════════════════════════
export function mountOriginsAtlas(container, ctx) {
  const gemOpts = ['All', 'Ruby', 'Sapphire', 'Emerald', 'Spinel', 'Tourmaline', 'Alexandrite', 'Opal', 'Tanzanite', 'Garnet', 'Jadeite', 'Turquoise'];
  let state = { tab: 'deposits', query: '', gemFilter: 'All', presetId: ORIGINS_PHENOMENA_DATASET.depositComparisonPresets[0]?.id || '', subject: '', checked: new Set() };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">ORIGINS &amp; PROVENANCE · ${ORIGINS_PHENOMENA_DATASET.deposits.length} CLASSIC &amp; MODERN DEPOSITS</p>
        <h1>Gemstone Origins &amp; Provenance Atlas</h1>
        <p class="muted">${esc(ORIGIN_GUARDRAIL)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="or-tabs" role="tablist">
          <button type="button" class="chip" data-tab="deposits" aria-pressed="true">Deposits (${ORIGINS_PHENOMENA_DATASET.deposits.length})</button>
          <button type="button" class="chip" data-tab="compare" aria-pressed="false">Deposit Comparisons (${ORIGINS_PHENOMENA_DATASET.depositComparisonPresets.length})</button>
          <button type="button" class="chip" data-tab="audit" aria-pressed="false">Provenance Audit (${ORIGINS_PHENOMENA_DATASET.provenanceChecklist.length})</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="or-copy">Copy Current Output</button>
          <button type="button" class="btn" id="or-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="or-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('or-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('or-body');

    if (state.tab === 'deposits') {
      const list = filterDeposits({ query: state.query, gemFilter: state.gemFilter });
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="form-grid">
            <div class="field">
              <label for="or-q">Search Locality, Country, Geology, or Inclusion (${list.length} / ${ORIGINS_PHENOMENA_DATASET.deposits.length})</label>
              <input id="or-q" type="text" value="${esc(state.query)}" placeholder="e.g. Mogok, Kashmir, Muzo, marble, rutile, copper">
            </div>
            <div class="field">
              <label for="or-gem">Primary Gemstone</label>
              <select id="or-gem">${gemOpts.map(g => `<option value="${g}"${state.gemFilter === g ? ' selected' : ''}>${g}</option>`).join('')}</select>
            </div>
          </div>
        </div>
        <div class="grid-2">
          ${list.map(d => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.25rem">
                <strong>${esc(d.name)}</strong>
                <span class="tag accent">${esc(d.country)}</span>
              </div>
              <div class="chip-row" style="margin-bottom:.45rem">${(d.primaryGems || []).map(g => `<span class="tag">${esc(g)}</span>`).join('')}</div>
              <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Geology:</strong> ${esc(d.geology)}</p>
              <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Diagnostic Inclusions:</strong> ${esc(d.inclusions)}</p>
              <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Chemistry:</strong> ${esc(d.chemistry)}</p>
              <p style="margin:0 0 .25rem;font-size:.82rem"><strong>Optical / UV:</strong> ${esc(d.opticalUv)}</p>
              <p class="muted" style="margin:0;font-size:.79rem"><strong>Origin Limitations:</strong> ${esc(d.limitations)}</p>
            </div>
          `).join('') || `<p class="muted">No deposits match your filter.</p>`}
        </div>
      `;
      $('or-q').oninput = e => { state.query = e.target.value; render(); };
      $('or-gem').onchange = e => { state.gemFilter = e.target.value; render(); };
    } else if (state.tab === 'compare') {
      const preset = ORIGINS_PHENOMENA_DATASET.depositComparisonPresets.find(p => p.id === state.presetId) || ORIGINS_PHENOMENA_DATASET.depositComparisonPresets[0];
      const byId = new Map(ORIGINS_PHENOMENA_DATASET.deposits.map(d => [d.id, d]));
      const deps = (preset?.depositIds || []).map(id => byId.get(id)).filter(Boolean);
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="chip-row" id="or-presets">
            ${ORIGINS_PHENOMENA_DATASET.depositComparisonPresets.map(p => `<button type="button" class="chip" data-pid="${esc(p.id)}" aria-pressed="${p.id === preset?.id}">${esc(p.title)}</button>`).join('')}
          </div>
        </div>
        <div class="grid-2">
          ${deps.map(d => `
            <div class="card">
              <h3 style="margin-top:0">${esc(d.name)} (${esc(d.country)})</h3>
              <div class="kv-list">
                <div class="kv-row"><span class="kv-label">Primary Gems</span><span class="kv-val">${esc((d.primaryGems || []).join(', '))}</span></div>
              </div>
              <p style="margin:.35rem 0 .25rem;font-size:.84rem"><strong>Geology:</strong> ${esc(d.geology)}</p>
              <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Inclusions:</strong> ${esc(d.inclusions)}</p>
              <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Trace Chemistry:</strong> ${esc(d.chemistry)}</p>
              <p class="muted" style="margin:0;font-size:.81rem"><strong>Limitations:</strong> ${esc(d.limitations)}</p>
            </div>
          `).join('')}
        </div>
      `;
      $('or-presets').querySelectorAll('button[data-pid]').forEach(b => { b.onclick = () => { state.presetId = b.dataset.pid; render(); }; });
    } else {
      const summary = buildProvenanceAuditSummary(state.subject, state.checked);
      body.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <div class="field" style="margin-bottom:.75rem">
              <label for="or-subj">Subject Gemstone / Lot Description</label>
              <input id="or-subj" type="text" value="${esc(state.subject)}" placeholder="e.g. 3.42 ct Unheated Oval Sapphire">
            </div>
            <div style="display:grid;gap:.4rem">
              ${ORIGINS_PHENOMENA_DATASET.provenanceChecklist.map(it => `
                <label class="panel" style="display:flex;align-items:flex-start;gap:.55rem;padding:.5rem .65rem;cursor:pointer">
                  <input type="checkbox" data-chk="${esc(it.id)}" ${state.checked.has(it.id) ? 'checked' : ''} style="margin-top:.2rem">
                  <div>
                    <strong style="font-size:.86rem">${esc(it.title)}</strong>
                    <div class="muted" style="font-size:.78rem">${esc(it.detail)}</div>
                  </div>
                </label>
              `).join('')}
            </div>
          </div>
          <div class="card">
            <div class="metric-hero">
              <p class="eyebrow">PROVENANCE AUDIT PROGRESS</p>
              <div class="metric-value">${state.checked.size} / ${ORIGINS_PHENOMENA_DATASET.provenanceChecklist.length} Verified</div>
            </div>
            <pre class="telemetry-box">${esc(summary)}</pre>
          </div>
        </div>
      `;
      $('or-subj').oninput = e => { state.subject = e.target.value; render(); };
      body.querySelectorAll('input[data-chk]').forEach(cb => {
        cb.onchange = () => {
          if (cb.checked) state.checked.add(cb.dataset.chk);
          else state.checked.delete(cb.dataset.chk);
          render();
        };
      });
    }
  }

  $('or-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; render(); }; });
  $('or-copy').onclick = () => {
    if (state.tab === 'audit') {
      ctx.copyText(buildProvenanceAuditSummary(state.subject, state.checked), 'Provenance audit copied');
    } else {
      const list = filterDeposits({ query: state.query, gemFilter: state.gemFilter });
      ctx.copyText(`MineralAtlas Gemstone Origins (${list.length} deposits)\n` + list.slice(0, 12).map(d => `• ${d.name} (${d.country}): ${d.primaryGems.join(', ')} — ${d.geology}`).join('\n') + `\nNote: ${ORIGIN_GUARDRAIL}`, 'Origins summary copied');
    }
  };
  $('or-reset').onclick = () => {
    state = { tab: 'deposits', query: '', gemFilter: 'All', presetId: ORIGINS_PHENOMENA_DATASET.depositComparisonPresets[0]?.id || '', subject: '', checked: new Set() };
    render();
    ctx.showToast('Origins atlas reset');
  };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 4. OPTICAL PHENOMENA ATLAS (14 PHENOMENA WITH LIVE SVG DIAGRAMS)
// ═══════════════════════════════════════════════════════════════════════════
function renderPhenomenonSvg(key) {
  const k = String(key || '').toLowerCase();
  const W = 240, H = 92, cx = 120, cy = 46;
  if (k.includes('aster')) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><ellipse cx="${cx}" cy="${cy}" rx="56" ry="36" fill="#1d4ed8" fill-opacity=".35" stroke="var(--accent)" stroke-width="1.6"/><line x1="${cx}" y1="${cy - 34}" x2="${cx}" y2="${cy + 34}" stroke="#fff" stroke-width="2.2"/><line x1="${cx - 46}" y1="${cy - 20}" x2="${cx + 46}" y2="${cy + 20}" stroke="#fff" stroke-width="2"/><line x1="${cx - 46}" y1="${cy + 20}" x2="${cx + 46}" y2="${cy - 20}" stroke="#fff" stroke-width="2"/><circle cx="${cx}" cy="${cy}" r="4.5" fill="#fff"/></svg>`;
  }
  if (k.includes('chatoy')) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><ellipse cx="${cx}" cy="${cy}" rx="56" ry="36" fill="#ca8a04" fill-opacity=".35" stroke="var(--accent)" stroke-width="1.6"/><ellipse cx="${cx}" cy="${cy}" rx="6" ry="34" fill="#fef08a" opacity=".92"/></svg>`;
  }
  if (k.includes('color_change') || k.includes('alex')) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><circle cx="80" cy="${cy}" r="28" fill="#10b981" fill-opacity=".68" stroke="#6ee7b7"/><text x="80" y="${cy + 4}" text-anchor="middle" fill="#fff" font-size="9.5" font-weight="700">D65</text><text x="120" y="${cy + 4}" text-anchor="middle" fill="currentColor" font-size="14">⇄</text><circle cx="160" cy="${cy}" r="28" fill="#be185d" fill-opacity=".68" stroke="#f9a8d4"/><text x="160" y="${cy + 4}" text-anchor="middle" fill="#fff" font-size="9.5" font-weight="700">Incand.</text></svg>`;
  }
  if (k.includes('play') || k.includes('opal')) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><ellipse cx="${cx}" cy="${cy}" rx="58" ry="35" fill="#0f172a" stroke="var(--accent)" stroke-width="1.5"/><polygon points="88,30 112,24 108,46 84,48" fill="#22c55e" opacity=".8"/><polygon points="116,26 144,32 138,54 114,48" fill="#3b82f6" opacity=".85"/><polygon points="134,50 158,42 154,66 128,64" fill="#ef4444" opacity=".8"/><polygon points="90,52 118,50 114,68 92,66" fill="#eab308" opacity=".85"/></svg>`;
  }
  if (k.includes('dispers')) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><line x1="20" y1="54" x2="86" y2="46" stroke="#fff" stroke-width="2.2"/><polygon points="86,18 148,74 72,74" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.6"/><line x1="128" y1="42" x2="218" y2="22" stroke="#ef4444" stroke-width="2"/><line x1="131" y1="47" x2="218" y2="46" stroke="#22c55e" stroke-width="2"/><line x1="134" y1="52" x2="218" y2="70" stroke="#3b82f6" stroke-width="2"/></svg>`;
  }
  return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;max-width:220px;height:auto;display:block;margin:.25rem 0"><defs><radialGradient id="ph_${esc(k)}"><stop offset="0%" stop-color="#38bdf8" stop-opacity=".85"/><stop offset="65%" stop-color="#0d9488" stop-opacity=".35"/><stop offset="100%" stop-color="#0f172a" stop-opacity=".15"/></radialGradient></defs><ellipse cx="${cx}" cy="${cy}" rx="58" ry="34" fill="url(#ph_${esc(k)})" stroke="var(--accent)" stroke-width="1.5"/></svg>`;
}

export function mountOpticalPhenomena(container, ctx) {
  let query = '';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">GEMOLOGICAL OPTICS · ${ORIGINS_PHENOMENA_DATASET.opticalPhenomena.length} DOCUMENTED PHENOMENA</p>
        <h1>Optical Phenomena Atlas</h1>
        <p class="muted">Mechanism, structural cause, cabochon/facet cutting orientation, viewing protocols, and classic host gemstones across all ${ORIGINS_PHENOMENA_DATASET.opticalPhenomena.length} optical phenomena.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <input id="ph-q" type="text" placeholder="Search phenomenon, mechanism, or gem (e.g. asterism, rutile, labradorite, alexandrite)..." style="max-width:420px;flex:1">
        <div class="actions">
          <button type="button" class="btn primary" id="ph-copy">Copy Filtered Atlas</button>
          <button type="button" class="btn" id="ph-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="ph-grid" class="grid-2"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    const list = filterPhenomena(query);
    $('ph-grid').innerHTML = list.map(ph => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline">
          <h3 style="margin:0">${esc(ph.name)}</h3>
          <span class="tag accent">${esc((ph.classicGems || []).length)} gems</span>
        </div>
        ${renderPhenomenonSvg(ph.diagramKey)}
        <p style="margin:.35rem 0 .25rem;font-size:.84rem"><strong>Mechanism:</strong> ${esc(ph.mechanism)}</p>
        <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Structural Cause:</strong> ${esc(ph.structuralCause)}</p>
        <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Cutting Requirement:</strong> ${esc(ph.cuttingRequirement)}</p>
        <p style="margin:0 0 .35rem;font-size:.83rem"><strong>Viewing Protocol:</strong> ${esc(ph.viewingProtocol)}</p>
        <div class="chip-row" style="margin-bottom:.35rem">${(ph.classicGems || []).map(g => `<span class="tag">${esc(g)}</span>`).join('')}</div>
        <p class="muted" style="margin:0;font-size:.79rem"><strong>Caution:</strong> ${esc(ph.caution)}</p>
      </div>
    `).join('') || `<p class="muted">No optical phenomena match your search.</p>`;
  }

  $('ph-q').oninput = e => { query = e.target.value; render(); };
  $('ph-copy').onclick = () => {
    const list = filterPhenomena(query);
    ctx.copyText(`MineralAtlas Optical Phenomena Atlas (${list.length})\n` + list.map(p => `• ${p.name}: ${p.mechanism} | Gems: ${(p.classicGems || []).join(', ')}`).join('\n'), 'Optical phenomena copied');
  };
  $('ph-reset').onclick = () => { query = ''; $('ph-q').value = ''; render(); ctx.showToast('Search cleared'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 5. GEMSTONE TRADE COLOR TERMINOLOGY ATLAS
// ═══════════════════════════════════════════════════════════════════════════
export function mountTradeColorTerms(container, ctx) {
  const FAV_KEY = 'mineralatlas-trade-color-favs';
  let favs = new Set();
  try { favs = new Set(JSON.parse(localStorage.getItem(FAV_KEY) || '[]')); } catch {}
  const saveFavs = () => { try { localStorage.setItem(FAV_KEY, JSON.stringify([...favs])); } catch {} };

  const speciesList = ['All', 'Corundum', 'Beryl', 'Tourmaline', 'Spinel', 'Garnet', 'Jadeite', 'Topaz', 'Pearl'];
  let state = { tab: 'terms', query: '', species: 'All', favOnly: false };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">TRADE COLOR TERMINOLOGY · ${TRADE_COLOR_DATASET.terms.length} DOCUMENTED TERMS · ZERO RGB MAPPING</p>
        <h1>Gemstone Trade Color Terminology Atlas</h1>
        <p class="muted">${esc(TC_GUARDRAIL)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="tc-tabs" role="tablist">
          <button type="button" class="chip" data-tab="terms" aria-pressed="true">Trade Terms (${TRADE_COLOR_DATASET.terms.length})</button>
          <button type="button" class="chip" data-tab="labs" aria-pressed="false">Lab Policies (${TRADE_COLOR_DATASET.labPolicies.length})</button>
          <button type="button" class="chip" data-tab="ethics" aria-pressed="false">Ethical Guidance (${TRADE_COLOR_DATASET.ethicalGuidance.length})</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="tc-copy">Copy Filtered Terms</button>
          <button type="button" class="btn" id="tc-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="tc-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('tc-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('tc-body');

    if (state.tab === 'terms') {
      const list = filterTerms({ query: state.query, speciesFilter: state.species, favoritesOnly: state.favOnly, favoriteIds: favs });
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="form-grid">
            <div class="field">
              <label for="tc-q">Search Term, Species, Lab Criteria, or Origin (${list.length} / ${TRADE_COLOR_DATASET.terms.length})</label>
              <input id="tc-q" type="text" value="${esc(state.query)}" placeholder="e.g. Pigeon's Blood, Royal Blue, Padparadscha, Paraíba, Jedi">
            </div>
            <div class="field">
              <label for="tc-sp">Species Filter</label>
              <select id="tc-sp">${speciesList.map(s => `<option value="${s}"${state.species === s ? ' selected' : ''}>${s}</option>`).join('')}</select>
            </div>
          </div>
          <label class="toggle-row" style="margin-top:.65rem;margin-bottom:0">
            <input type="checkbox" id="tc-fav" ${state.favOnly ? 'checked' : ''}> Show Saved Favorites Only (${favs.size})
          </label>
        </div>

        <div style="display:grid;gap:.9rem">
          ${list.map(t => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.5rem;flex-wrap:wrap;align-items:center;margin-bottom:.45rem">
                <div>
                  <h3 style="margin:0">${esc(t.term)}</h3>
                  <span class="muted" style="font-size:.82rem">${esc(t.gemstoneSpecies)} · ${esc(t.standardizationStatus)}</span>
                </div>
                <div class="actions">
                  <button type="button" class="pin-btn" data-fav="${esc(t.id)}" aria-pressed="${favs.has(t.id)}" title="Save favorite">${favs.has(t.id) ? '★' : '☆'}</button>
                  <button type="button" class="btn-sm" data-copy-term="${esc(t.id)}">Copy</button>
                </div>
              </div>
              <p style="margin:0 0 .3rem;font-size:.86rem"><strong>Scientific Description:</strong> ${esc(t.scientificDescription)}</p>
              <p style="margin:0 0 .3rem;font-size:.84rem"><strong>Commercial Usage:</strong> ${esc(t.commercialUsage)}</p>
              <p style="margin:0 0 .3rem;font-size:.84rem"><strong>Geographic Associations:</strong> ${esc(t.geographicAssociations)}</p>
              <p style="margin:0 0 .3rem;font-size:.83rem"><strong>Treatments:</strong> ${esc(t.treatmentConsiderations)}</p>
              <p class="muted" style="margin:0 0 .5rem;font-size:.81rem"><strong>Origin Limitations:</strong> ${esc(t.originLimitations)}</p>
              <div class="kv-list" style="margin-bottom:0">
                ${Object.entries(t.labCriteria || {}).map(([lab, crit]) => `<div class="kv-row"><span class="kv-label">${esc(lab)}</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(crit)}</span></div>`).join('')}
              </div>
            </div>
          `).join('') || `<p class="muted">No trade color terms match your filter.</p>`}
        </div>
      `;
      $('tc-q').oninput = e => { state.query = e.target.value; render(); };
      $('tc-sp').onchange = e => { state.species = e.target.value; render(); };
      $('tc-fav').onchange = e => { state.favOnly = e.target.checked; render(); };
      body.querySelectorAll('button[data-fav]').forEach(b => {
        b.onclick = () => {
          if (favs.has(b.dataset.fav)) favs.delete(b.dataset.fav);
          else favs.add(b.dataset.fav);
          saveFavs();
          render();
        };
      });
      body.querySelectorAll('button[data-copy-term]').forEach(b => {
        b.onclick = () => {
          const term = TRADE_COLOR_DATASET.terms.find(x => x.id === b.dataset.copyTerm);
          if (term) ctx.copyText(formatTradeTermCopyText(term), `Copied ${term.term}`);
        };
      });
    } else if (state.tab === 'labs') {
      body.innerHTML = `
        <div class="grid-2">
          ${TRADE_COLOR_DATASET.labPolicies.map(lp => `
            <div class="card">
              <h3 style="margin-top:0">${esc(lp.lab)}</h3>
              <div class="kv-list">
                <div class="kv-row"><span class="kv-label">Stance</span><span class="kv-val">${esc(lp.stance)}</span></div>
                <div class="kv-row"><span class="kv-label">Unheated Required?</span><span class="kv-val">${esc(lp.unheatedRequired)}</span></div>
                <div class="kv-row"><span class="kv-label">Origin Rule</span><span class="kv-val">${esc(lp.originRule)}</span></div>
              </div>
              <p class="muted" style="margin:.4rem 0 0;font-size:.83rem">${esc(lp.notes)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else {
      body.innerHTML = `
        <div class="grid-2">
          ${TRADE_COLOR_DATASET.ethicalGuidance.map(eg => `
            <div class="card">
              <h3 style="margin-top:0">${esc(eg.title)}</h3>
              <ul style="margin:0;padding-left:1.1rem;display:grid;gap:.35rem;font-size:.86rem">
                ${(eg.points || []).map(p => `<li>${esc(p)}</li>`).join('')}
              </ul>
            </div>
          `).join('')}
        </div>
      `;
    }
  }

  $('tc-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; render(); }; });
  $('tc-copy').onclick = () => {
    const list = filterTerms({ query: state.query, speciesFilter: state.species, favoritesOnly: state.favOnly, favoriteIds: favs });
    ctx.copyText(`MineralAtlas Trade Color Terms (${list.length})\n` + list.map(t => `• ${t.term} (${t.gemstoneSpecies}): ${t.scientificDescription}`).join('\n') + `\nGuardrail: ${TC_GUARDRAIL}`, 'Trade color terms copied');
  };
  $('tc-reset').onclick = () => { state = { tab: 'terms', query: '', species: 'All', favOnly: false }; render(); ctx.showToast('Trade color filters reset'); };

  render();
}
