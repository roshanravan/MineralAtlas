/**
 * MineralAtlas Web — Mohs & Knoop Hardness Reference UI (ref.mohs)
 * Full Android parity with `MohsTool` (`ToolkitReferences.kt`) & `MOHS_KNOOP_TABLE` (`ScientificEnhancementsEngine.kt`).
 */

import {
  MOHS_PRINCIPLES_NOTE,
  MOHS_OBJECTS_NOTE,
  MOHS_SAFETY_WARNING,
  MOHS_KNOOP_TABLE,
  EVERYDAY_BENCHMARKS,
  ANISOTROPY_NOTES,
  getAllComparableItems,
  compareHardness,
} from '../engines/mohs-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  const comparables = getAllComparableItems();
  let state = {
    scaleMode: 'linear', // 'linear' | 'log'
    itemAId: 'mohs-9',   // Corundum
    itemBId: 'mohs-7',   // Quartz
    selectedMohs: 9,
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Mineralogical &amp; Gemological Reference · Mohs (1812) &amp; Knoop Micro-Indentation</p>
        <h1>Mohs &amp; Knoop Hardness Reference</h1>
        <p class="muted">Interactive 10-step Mohs ordinal scratch-resistance scale paired with absolute Knoop indentation hardness (kg/mm²), nonlinear visual chart, everyday benchmarks, and scratch comparator.</p>
      </div>
    </div>

    <div class="notice-banner warn" role="note">
      <strong>Specimen Safety Warning:</strong> ${esc(MOHS_SAFETY_WARNING)}
    </div>

    <div class="grid-2">
      <div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.5rem">
            <h3 style="margin:0">Nonlinear Knoop Hardness Profile (kg/mm²)</h3>
            <div class="chip-row" role="group" aria-label="Chart scale">
              <button type="button" class="chip" id="mk-scale-lin" aria-pressed="true">Linear</button>
              <button type="button" class="chip" id="mk-scale-log" aria-pressed="false">Logarithmic</button>
            </div>
          </div>
          <p class="muted" style="font-size:.82rem;margin-top:0">${esc(MOHS_PRINCIPLES_NOTE)}</p>
          <div id="mk-bars" style="display:grid;gap:.45rem;margin-top:.7rem"></div>
        </div>

        <div class="card">
          <h3 style="margin-top:0">Pairwise Scratch &amp; Knoop Comparator</h3>
          <div class="form-grid">
            <div class="field">
              <label for="mk-a">Material / Benchmark A</label>
              <select id="mk-a">${comparables.map(c => `<option value="${c.id}">${esc(c.label)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="mk-b">Material / Benchmark B</label>
              <select id="mk-b">${comparables.map(c => `<option value="${c.id}">${esc(c.label)}</option>`).join('')}</select>
            </div>
          </div>
          <div id="mk-comp-out" style="margin-top:.75rem"></div>
          <div class="actions" style="margin-top:.8rem">
            <button type="button" class="btn primary" id="mk-copy">Copy Comparison</button>
            <button type="button" class="btn" id="mk-reset">Reset</button>
          </div>
        </div>
      </div>

      <div>
        <div class="card">
          <h3 style="margin-top:0">10-Step Mohs &amp; Knoop Reference Table</h3>
          <div id="mk-list" class="history-list"></div>
        </div>

        <div class="card">
          <h3 style="margin-top:0">Everyday Scratch Benchmarks</h3>
          <p class="muted" style="font-size:.82rem;margin-top:0">${esc(MOHS_OBJECTS_NOTE)}</p>
          <div class="kv-list">
            ${EVERYDAY_BENCHMARKS.map(b => `
              <div class="kv-row">
                <span class="kv-label">${esc(b.label)} <span class="muted">(~${b.mohs})</span></span>
                <span class="kv-val" style="font-weight:500;max-width:58%;text-align:right">${esc(b.note)}</span>
              </div>
            `).join('')}
          </div>
        </div>

        <div class="card">
          <h3 style="margin-top:0">Hardness Anisotropy vs. Toughness</h3>
          <div class="kv-list">
            ${ANISOTROPY_NOTES.map(a => `
              <div class="kv-row">
                <span class="kv-label">${esc(a.gem)}</span>
                <span class="kv-val" style="font-weight:500;max-width:72%;text-align:right">${esc(a.detail)}</span>
              </div>
            `).join('')}
          </div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  $('mk-a').value = state.itemAId;
  $('mk-b').value = state.itemBId;
  let lastCopy = '';

  function render() {
    $('mk-scale-lin').setAttribute('aria-pressed', String(state.scaleMode === 'linear'));
    $('mk-scale-log').setAttribute('aria-pressed', String(state.scaleMode === 'log'));

    const maxK = 7500;
    const maxLog = Math.log10(maxK);
    $('mk-bars').innerHTML = MOHS_KNOOP_TABLE.map(row => {
      const pct = state.scaleMode === 'linear'
        ? Math.max(1.5, (row.knoopMid / maxK) * 100)
        : Math.max(4, (Math.log10(Math.max(1, row.knoopMid)) / maxLog) * 100);
      const active = state.selectedMohs === row.mohs;
      return `
        <button type="button" data-step="${row.mohs}" style="display:grid;grid-template-columns:118px 1fr 92px;align-items:center;gap:.55rem;background:${active ? 'var(--accent-soft)' : 'var(--bg)'};border:1px solid ${active ? 'var(--accent)' : 'var(--line)'};border-radius:.5rem;padding:.38rem .55rem;cursor:pointer;color:var(--text);text-align:left;font:inherit">
          <span style="font-size:.82rem;font-weight:700">${row.mohs} · ${esc(row.mineral)}</span>
          <span style="display:block;height:10px;border-radius:999px;background:var(--panel);overflow:hidden">
            <span style="display:block;height:100%;width:${pct.toFixed(1)}%;background:var(--accent);border-radius:999px"></span>
          </span>
          <span class="mono muted" style="font-size:.76rem;text-align:right">${esc(row.knoopLabel)}</span>
        </button>
      `;
    }).join('');

    $('mk-bars').querySelectorAll('[data-step]').forEach(btn => {
      btn.onclick = () => {
        state.selectedMohs = Number(btn.dataset.step);
        state.itemAId = `mohs-${state.selectedMohs}`;
        $('mk-a').value = state.itemAId;
        render();
      };
    });

    $('mk-list').innerHTML = MOHS_KNOOP_TABLE.map(row => `
      <div class="picker-row ${state.selectedMohs === row.mohs ? 'is-selected' : ''}" style="flex-direction:column;align-items:stretch;gap:.25rem">
        <div class="actions" style="justify-content:space-between">
          <strong>${row.mohs} · ${esc(row.mineral)} <span class="muted mono" style="font-weight:500;font-size:.82rem">${esc(row.formula)}</span></strong>
          <span class="tag accent mono">Knoop ${esc(row.knoopLabel)} kg/mm²</span>
        </div>
        <div class="muted" style="font-size:.81rem">${esc(row.durabilityNote)}</div>
      </div>
    `).join('');

    const itemA = comparables.find(c => c.id === state.itemAId);
    const itemB = comparables.find(c => c.id === state.itemBId);
    const cmp = compareHardness(itemA, itemB);
    lastCopy = '';

    if (cmp) {
      lastCopy = [
        `MineralAtlas Mohs & Knoop Comparison`,
        `A: ${cmp.itemA.label} (Knoop ${cmp.itemA.knoopLabel} kg/mm²)`,
        `B: ${cmp.itemB.label} (Knoop ${cmp.itemB.knoopLabel} kg/mm²)`,
        `Outcome: ${cmp.outcome}`,
        `Mohs Step Difference: ${cmp.mohsDelta.toFixed(1)} · Approx. Knoop Ratio: ${cmp.knoopRatio.toFixed(1)}×`,
        MOHS_SAFETY_WARNING,
      ].join('\n');

      $('mk-comp-out').innerHTML = `
        <div class="metric-hero" style="margin-bottom:0">
          <div class="eyebrow">Relative Scratch Comparison · Knoop Ratio ~${cmp.knoopRatio.toFixed(1)}×</div>
          <div style="font-weight:700;font-size:.96rem;margin:.25rem 0">${esc(cmp.outcome)}</div>
          <div class="metric-sub mono">Mohs Δ = ${cmp.mohsDelta.toFixed(1)} · A: ${esc(cmp.itemA.knoopLabel)} kg/mm² vs. B: ${esc(cmp.itemB.knoopLabel)} kg/mm²</div>
        </div>
      `;
    }
  }

  $('mk-scale-lin').onclick = () => { state.scaleMode = 'linear'; render(); };
  $('mk-scale-log').onclick = () => { state.scaleMode = 'log'; render(); };
  $('mk-a').onchange = e => { state.itemAId = e.target.value; render(); };
  $('mk-b').onchange = e => { state.itemBId = e.target.value; render(); };
  $('mk-copy').onclick = () => { if (lastCopy) ctx.copyText(lastCopy, 'Mohs/Knoop comparison copied'); };
  $('mk-reset').onclick = () => {
    state = { scaleMode: 'linear', itemAId: 'mohs-9', itemBId: 'mohs-7', selectedMohs: 9 };
    $('mk-a').value = state.itemAId;
    $('mk-b').value = state.itemBId;
    render();
  };

  render();
}
