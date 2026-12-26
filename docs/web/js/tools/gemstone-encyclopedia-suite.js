/**
 * MineralAtlas Web — Gemstone Encyclopedia (91 Profiles) & Multi-Gemstone Diagnostic Comparison
 * Exact read-only port of `GemstoneEncyclopediaEngine.kt` & `gemstone_encyclopedia.json`
 * (MineralAtlas Android v1.8.2 Build 64).
 */

import {
  GEMSTONES,
  GEMSTONES_BY_ID,
  GEMSTONE_GROUPS,
  GEMSTONE_OPTIC_FILTERS,
  GEMSTONE_DURABILITY_FILTERS,
  CARE_SAFETY_MODES,
  GEMSTONE_COMPARISON_PRESETS,
  filterGemstones,
  analyzeComparison,
} from '../engines/gemstone-encyclopedia-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

let sharedCompareIds = ['gem_ruby', 'gem_spinel', 'gem_rubellite'];

// ── 1. Gemstone Encyclopedia (91 Verified Profiles) ─────────────────────────
export function mountGemstoneEncyclopedia(container, ctx) {
  let filters = {
    query: '',
    groupFilter: 'All',
    opticFilter: 'All',
    durabilityFilter: 'All',
    careMode: 'All',
    targetRi: '',
    targetSg: '',
  };
  let selectedId = GEMSTONES[0]?.id || null;

  function render() {
    const riNum = filters.targetRi.trim() ? Number(filters.targetRi) : null;
    const sgNum = filters.targetSg.trim() ? Number(filters.targetSg) : null;
    const matches = filterGemstones({
      query: filters.query,
      groupFilter: filters.groupFilter,
      opticFilter: filters.opticFilter,
      durabilityFilter: filters.durabilityFilter,
      careMode: filters.careMode,
      targetRi: Number.isFinite(riNum) ? riNum : null,
      targetSg: Number.isFinite(sgNum) ? sgNum : null,
    });
    const selected = GEMSTONES_BY_ID[selectedId] || matches[0] || GEMSTONES[0];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Verified Gemological Reference · ${GEMSTONES.length} Species &amp; Varieties</p>
          <h1>Gemstone Encyclopedia</h1>
          <p class="muted">Filter all ${GEMSTONES.length} verified gemstones by RI (±0.025), SG (±0.12), optic character, durability, and bench care safety rules (ultrasonic/steam/cleavage/acid).</p>
        </div>
        <div class="actions">
          <a class="btn-sm" href="#gemstone-comparison">Open 4-Stone Comparison →</a>
          <button type="button" class="btn-sm" id="ge-reset">Reset Filters</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="grid-3">
          <div class="field">
            <label for="ge-q">Search (name, species, inclusions, locality, chromophore)</label>
            <input type="search" id="ge-q" value="${esc(filters.query)}" placeholder="e.g., Ruby, Cr3+, Muzo, horsetail…">
          </div>
          <div class="field">
            <label for="ge-group">Mineral Group</label>
            <select id="ge-group">${GEMSTONE_GROUPS.map(g => `<option value="${esc(g)}" ${g === filters.groupFilter ? 'selected' : ''}>${esc(g)}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="ge-optic">Optic Character</label>
            <select id="ge-optic">${GEMSTONE_OPTIC_FILTERS.map(o => `<option value="${esc(o)}" ${o === filters.opticFilter ? 'selected' : ''}>${esc(o)}</option>`).join('')}</select>
          </div>
        </div>
        <div class="grid-3">
          <div class="field">
            <label for="ge-dur">Durability Tier</label>
            <select id="ge-dur">${GEMSTONE_DURABILITY_FILTERS.map(d => `<option value="${esc(d)}" ${d === filters.durabilityFilter ? 'selected' : ''}>${esc(d)}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="ge-ri">Target RI (±0.025)</label>
            <input type="number" step="0.005" id="ge-ri" value="${esc(filters.targetRi)}" placeholder="e.g., 1.765">
          </div>
          <div class="field">
            <label for="ge-sg">Target SG (±0.12)</label>
            <input type="number" step="0.05" id="ge-sg" value="${esc(filters.targetSg)}" placeholder="e.g., 4.00">
          </div>
        </div>
        <div class="actions" style="margin-top:.35rem">
          ${CARE_SAFETY_MODES.map(m => `<button type="button" class="btn-sm ${m === filters.careMode ? 'primary' : ''}" data-care="${esc(m)}">${esc(m)}</button>`).join('')}
        </div>
      </section>

      <div class="grid-2">
        <section class="card">
          <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.5rem">
            <h2 style="margin:0">Matching Gemstones</h2>
            <span class="pill">${matches.length} / ${GEMSTONES.length}</span>
          </div>
          <div class="picker-list" style="max-height:540px">
            ${matches.length ? matches.map(g => `
              <div class="picker-row ${selected && g.id === selected.id ? 'is-selected' : ''}">
                <button type="button" class="picker-row-main" data-gem="${esc(g.id)}">
                  <strong>${esc(g.name)}</strong> <span class="muted">(${esc(g.species)})</span>
                  <div class="muted" style="font-size:.78rem">RI ${esc(g.riDisplay)} · SG ${esc(g.sgDisplay)} · Mohs ${esc(g.mohsDisplay)} · ${esc(g.opticCharacter)}</div>
                </button>
                ${g.isUltrasonicForbidden ? '<span class="badge warn" title="Ultrasonic cleaning forbidden">No US</span>' : ''}
              </div>
            `).join('') : '<p class="muted">No gemstones match these filters.</p>'}
          </div>
        </section>

        <section class="card">
          ${selected ? `
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:.5rem;flex-wrap:wrap">
              <div>
                <h2 style="margin:0">${esc(selected.name)}</h2>
                <p class="muted" style="margin:.15rem 0">${esc(selected.species)} · ${esc(selected.group)} · <span class="mono">${esc(selected.formula)}</span></p>
              </div>
              <div class="actions">
                <button type="button" class="btn-sm primary" id="ge-add-cmp">+ Compare</button>
                <button type="button" class="btn-sm" id="ge-copy">Copy Profile</button>
              </div>
            </div>

            <div class="result-grid" style="margin:.75rem 0">
              <div class="metric"><span class="metric-label">Refractive Index</span><strong class="metric-value">${esc(selected.riDisplay)}</strong></div>
              <div class="metric"><span class="metric-label">Birefringence (DR)</span><strong class="metric-value">${esc(selected.dr)}</strong></div>
              <div class="metric"><span class="metric-label">Specific Gravity</span><strong class="metric-value">${esc(selected.sgDisplay)}</strong></div>
              <div class="metric"><span class="metric-label">Mohs Hardness</span><strong class="metric-value">${esc(selected.mohsDisplay)}</strong></div>
            </div>

            <div class="source-box" style="margin-top:0">
              <div><strong>Crystal System:</strong> ${esc(selected.crystalSystem)} · <strong>Optic:</strong> ${esc(selected.opticCharacter)}</div>
              <div><strong>Cleavage / Fracture:</strong> ${esc(selected.cleavage)} / ${esc(selected.fracture)} · <strong>Toughness:</strong> ${esc(selected.toughness)}</div>
              <div><strong>Dispersion / Luster:</strong> ${esc(selected.dispersion)} / ${esc(selected.luster)} · <strong>Clarity Type:</strong> ${esc(selected.clarityType)}</div>
              <div><strong>Chromophore:</strong> ${esc(selected.chromophore)} · <strong>Pleochroism:</strong> ${esc(selected.pleochroism)}</div>
              <div><strong>UV Fluorescence:</strong> ${esc(selected.uvSummary)}</div>
              <div><strong>Spectrum:</strong> ${esc(selected.spectrumSummary)}</div>
              <div><strong>Typical Inclusions:</strong> ${esc(selected.inclusions)}</div>
              <div><strong>Key Localities:</strong> ${esc((selected.localities || []).join(', '))}</div>
              <div><strong>Common Treatments:</strong> ${esc((selected.treatments || []).join('; '))}</div>
              <div><strong>Look-Alikes &amp; Separation:</strong> ${esc((selected.lookalikes || []).join(', '))} — ${esc(selected.separationKeys)}</div>
            </div>

            <div style="margin-top:.75rem;padding:.7rem .85rem;border-radius:.65rem;background:${selected.isUltrasonicForbidden || selected.isSteamForbidden ? 'var(--warn-bg)' : 'var(--ok-bg)'};border:1px solid ${selected.isUltrasonicForbidden || selected.isSteamForbidden ? 'var(--warn-border)' : 'var(--ok-border)'};color:${selected.isUltrasonicForbidden || selected.isSteamForbidden ? 'var(--warn-text)' : 'var(--ok-text)'};font-size:.85rem">
              <strong>Bench Care &amp; Wearability (${esc(selected.durabilityTier)})</strong>
              <div><strong>Ultrasonic:</strong> ${esc(selected.ultrasonic)} · <strong>Steam:</strong> ${esc(selected.steam)}</div>
              <div><strong>Thermal/Chemical:</strong> ${esc(selected.thermalChemical)}</div>
              <div>${esc(selected.careNotes)}</div>
            </div>
          ` : ''}
        </section>
      </div>
    `;

    const qEl = container.querySelector('#ge-q');
    qEl?.addEventListener('input', e => {
      filters.query = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#ge-q');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#ge-group')?.addEventListener('change', e => { filters.groupFilter = e.target.value; render(); });
    container.querySelector('#ge-optic')?.addEventListener('change', e => { filters.opticFilter = e.target.value; render(); });
    container.querySelector('#ge-dur')?.addEventListener('change', e => { filters.durabilityFilter = e.target.value; render(); });
    container.querySelector('#ge-ri')?.addEventListener('change', e => { filters.targetRi = e.target.value; render(); });
    container.querySelector('#ge-sg')?.addEventListener('change', e => { filters.targetSg = e.target.value; render(); });
    container.querySelectorAll('[data-care]').forEach(b => b.addEventListener('click', () => {
      filters.careMode = b.getAttribute('data-care');
      render();
    }));
    container.querySelectorAll('[data-gem]').forEach(b => b.addEventListener('click', () => {
      selectedId = b.getAttribute('data-gem');
      render();
    }));
    container.querySelector('#ge-add-cmp')?.addEventListener('click', () => {
      if (selected && !sharedCompareIds.includes(selected.id)) {
        sharedCompareIds = [...sharedCompareIds.slice(-3), selected.id];
      }
      ctx.showToast(`Added ${selected.name} to comparison`);
      window.location.hash = '#gemstone-comparison';
    });
    container.querySelector('#ge-copy')?.addEventListener('click', () => {
      if (!selected) return;
      const txt = [
        `${selected.name} (${selected.species} · ${selected.formula})`,
        `RI: ${selected.riDisplay} | DR: ${selected.dr} | Optic: ${selected.opticCharacter} | SG: ${selected.sgDisplay} | Mohs: ${selected.mohsDisplay}`,
        `Crystal: ${selected.crystalSystem} | Cleavage: ${selected.cleavage} | Toughness: ${selected.toughness}`,
        `Inclusions: ${selected.inclusions}`,
        `Care: Ultrasonic=${selected.ultrasonic}; Steam=${selected.steam}`,
      ].join('\n');
      ctx.copyText(txt, `${selected.name} profile copied`);
    });
    container.querySelector('#ge-reset')?.addEventListener('click', () => {
      filters = { query: '', groupFilter: 'All', opticFilter: 'All', durabilityFilter: 'All', careMode: 'All', targetRi: '', targetSg: '' };
      selectedId = GEMSTONES[0]?.id || null;
      render();
    });
  }

  render();
  return () => {};
}

// ── 2. Side-by-Side Gemstone Comparison (2–4 Stones) ────────────────────────
export function mountGemstoneComparison(container, ctx) {
  function render() {
    const gems = sharedCompareIds.map(id => GEMSTONES_BY_ID[id]).filter(Boolean);
    const diag = analyzeComparison(gems);
    const available = GEMSTONES.filter(g => !sharedCompareIds.includes(g.id));

    const ROWS = [
      ['Species & Group', g => `${g.species} (${g.group})`],
      ['Formula', g => g.formula],
      ['Refractive Index', g => g.riDisplay],
      ['Birefringence (DR)', g => g.dr],
      ['Optic Character', g => g.opticCharacter],
      ['Specific Gravity', g => g.sgDisplay],
      ['Mohs Hardness', g => g.mohsDisplay],
      ['Crystal System', g => g.crystalSystem],
      ['Cleavage / Toughness', g => `${g.cleavage} · ${g.toughness}`],
      ['Pleochroism', g => g.pleochroism],
      ['UV Fluorescence', g => g.uvSummary],
      ['Spectrum', g => g.spectrumSummary],
      ['Clarity Type', g => g.clarityType],
      ['Ultrasonic / Steam', g => `US: ${g.ultrasonic} · Steam: ${g.steam}`],
    ];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Diagnostic Separation Engine · Up to 4 Gemstones</p>
          <h1>Side-by-Side Gemstone Comparison</h1>
          <p class="muted">Compare 2–4 gemstones across RI, SG, optic character, cleavage, fluorescence, and cleaning rules with automated bench separation diagnostics.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="gc-copy">Copy Separation Report</button>
          <button type="button" class="btn-sm" id="gc-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <p class="sidebar-label" style="margin-top:0">Curated Look-Alike Presets (${GEMSTONE_COMPARISON_PRESETS.length})</p>
        <div class="actions" style="margin-bottom:.85rem">
          ${GEMSTONE_COMPARISON_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-gpreset="${i}" title="${esc(p.subtitle)}">${esc(p.title)}</button>`).join('')}
        </div>

        <div style="display:flex;flex-wrap:wrap;gap:.5rem;align-items:center">
          ${gems.map(g => `
            <span class="pill" style="display:inline-flex;align-items:center;gap:.35rem">
              ${esc(g.name)}
              ${gems.length > 2 ? `<button type="button" data-rm="${esc(g.id)}" aria-label="Remove ${esc(g.name)}" style="border:0;background:none;color:inherit;cursor:pointer;padding:0;font-weight:800">✕</button>` : ''}
            </span>
          `).join('')}
          ${gems.length < 4 ? `
            <select id="gc-add" aria-label="Add gemstone to comparison" style="min-height:34px;padding:.25rem .5rem">
              <option value="">+ Add gemstone (up to 4)…</option>
              ${available.map(g => `<option value="${esc(g.id)}">${esc(g.name)} (RI ${esc(g.riDisplay)}, SG ${esc(g.sgDisplay)})</option>`).join('')}
            </select>
          ` : '<span class="muted" style="font-size:.82rem">Max 4 stones selected</span>'}
        </div>
      </section>

      <section class="card" style="margin-bottom:1rem">
        <h2>Automated Diagnostic Separators</h2>
        <div class="grid-2">
          <div class="source-box" style="margin-top:0"><strong>Refractometer (RI):</strong> ${esc(diag.riSeparationNote)}</div>
          <div class="source-box" style="margin-top:0"><strong>Specific Gravity (SG):</strong> ${esc(diag.sgSeparationNote)}</div>
          <div class="source-box" style="margin-top:0"><strong>Polariscope / Optic Class:</strong> ${esc(diag.opticSeparationNote)}</div>
          <div class="source-box" style="margin-top:0"><strong>Durability &amp; Cleaning:</strong> ${esc(diag.durabilityNote)}</div>
        </div>
        ${diag.topDiagnosticActions.length ? `
          <div style="margin-top:.75rem;padding:.7rem .85rem;border-radius:.65rem;background:var(--ok-bg);border:1px solid var(--ok-border);color:var(--ok-text);font-size:.88rem">
            <strong>Primary Bench Actions</strong>
            <ul style="margin:.3rem 0 0;padding-left:1.2rem;display:grid;gap:.25rem">
              ${diag.topDiagnosticActions.map(a => `<li>${esc(a)}</li>`).join('')}
            </ul>
          </div>
        ` : ''}
      </section>

      <section class="card">
        <h2>Property Matrix</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Property</th>${gems.map(g => `<th>${esc(g.name)}</th>`).join('')}</tr></thead>
            <tbody>
              ${ROWS.map(([label, fn]) => `
                <tr>
                  <td><strong>${esc(label)}</strong></td>
                  ${gems.map(g => `<td>${esc(fn(g))}</td>`).join('')}
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </section>
    `;

    container.querySelectorAll('[data-gpreset]').forEach(b => b.addEventListener('click', () => {
      const p = GEMSTONE_COMPARISON_PRESETS[Number(b.getAttribute('data-gpreset'))];
      sharedCompareIds = [...p.gemIds].slice(0, 4);
      render();
    }));
    container.querySelectorAll('[data-rm]').forEach(b => b.addEventListener('click', () => {
      const id = b.getAttribute('data-rm');
      sharedCompareIds = sharedCompareIds.filter(x => x !== id);
      render();
    }));
    container.querySelector('#gc-add')?.addEventListener('change', e => {
      if (e.target.value && sharedCompareIds.length < 4 && !sharedCompareIds.includes(e.target.value)) {
        sharedCompareIds = [...sharedCompareIds, e.target.value];
        render();
      }
    });
    container.querySelector('#gc-copy')?.addEventListener('click', () => {
      const lines = [
        `Gemstone Comparison: ${gems.map(g => g.name).join(' vs. ')}`,
        `RI: ${diag.riSeparationNote}`,
        `SG: ${diag.sgSeparationNote}`,
        `Optic: ${diag.opticSeparationNote}`,
        `Durability: ${diag.durabilityNote}`,
        ...gems.map(g => `• ${g.name}: RI ${g.riDisplay}, DR ${g.dr}, SG ${g.sgDisplay}, Mohs ${g.mohsDisplay}, ${g.opticCharacter}`),
      ];
      ctx.copyText(lines.join('\n'), 'Gemstone separation report copied');
    });
    container.querySelector('#gc-reset')?.addEventListener('click', () => {
      sharedCompareIds = ['gem_ruby', 'gem_spinel', 'gem_rubellite'];
      render();
    });
  }

  render();
  return () => {};
}
