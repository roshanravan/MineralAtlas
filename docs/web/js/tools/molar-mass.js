/**
 * MineralAtlas Web — Molar Mass Calculator UI (calc.formula)
 * Full Android parity with `FormulaTool` (`ToolkitScreens.kt`) & `FormulaChemistry.kt`.
 */

import {
  ELEMENTS,
  FORMULA_PRESETS,
  parseFormula,
  molarMass,
} from '../engines/formula-engine.js';
import { decimal } from '../engines/weight-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  let formula = 'CuSO₄·5H₂O';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Gemological &amp; Mineralogical Chemistry · 118 IUPAC Elements</p>
        <h1>Molar Mass Calculator</h1>
        <p class="muted">Parse mineral and gemstone chemical formulas (including nested brackets, Unicode subscripts, and middle-dot hydration) to compute exact molar mass and elemental mass percentages.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field">
          <label for="mm-input">Chemical Formula</label>
          <div class="actions" style="flex-wrap:nowrap">
            <input id="mm-input" type="text" autocomplete="off" spellcheck="false" value="${esc(formula)}" placeholder="e.g. CuSO₄·5H₂O or Be3Al2Si6O18">
            <button type="button" class="btn-sm" id="mm-dot" title="Insert middle dot for hydration">·</button>
          </div>
          <span class="muted" style="font-size:.78rem">Supports ASCII or Unicode subscripts (<code>SiO2</code> / <code>SiO₂</code>), nested <code>()</code> / <code>[]</code>, and hydration dots <code>·</code>.</span>
        </div>

        <div style="margin-top:.85rem">
          <p class="muted" style="font-size:.8rem;margin:0 0 .4rem"><strong>Mineral &amp; Gemstone Formula Presets:</strong></p>
          <div class="chip-row">
            ${FORMULA_PRESETS.map(p => `<button type="button" class="chip" data-formula="${esc(p.formula)}">${esc(p.name)} (${esc(p.formula)})</button>`).join('')}
          </div>
        </div>

        <div class="actions" style="margin-top:.95rem">
          <button type="button" class="btn primary" id="mm-copy-full">Copy Full Breakdown</button>
          <button type="button" class="btn" id="mm-copy-formula">Copy Formula</button>
          <button type="button" class="btn" id="mm-reset">Reset</button>
        </div>

        <p class="muted" style="font-size:.78rem;margin:.85rem 0 0">
          Uses MineralAtlas's bundled <code>element_reference.tsv</code> (${ELEMENTS.length} elements). Elements lacking IUPAC standard atomic weights (e.g. Tc, Pm, Po–Ac, Np–Og) are cleanly flagged rather than approximated.
        </p>
      </div>

      <div class="card" id="mm-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastSummary = '';

  function render() {
    const out = $('mm-output');
    lastSummary = '';
    const parsed = parseFormula(formula);
    if (!parsed.valid) {
      out.innerHTML = `<div class="notice-banner err">${esc(parsed.reason)}</div>`;
      return;
    }
    const res = molarMass(parsed);
    if (!res) {
      out.innerHTML = `<div class="notice-banner err">A standard atomic weight is unavailable for at least one element in this formula.</div>`;
      return;
    }

    const rowsHtml = res.composition.map(r => `
      <tr>
        <td class="mono"><strong>${esc(r.symbol)}</strong> <span class="muted">(${r.number})</span></td>
        <td>${esc(r.name)}</td>
        <td class="mono">${decimal(r.count, 4)}</td>
        <td class="mono">${decimal(r.atomicWeight, 5)}</td>
        <td class="mono">${decimal(r.mass, 4)}</td>
        <td class="mono">
          <strong>${decimal(r.massPercent, 3)}%</strong>
          <div style="height:5px;border-radius:3px;background:var(--panel);margin-top:3px;overflow:hidden;min-width:60px">
            <div style="height:100%;width:${Math.min(100, r.massPercent).toFixed(1)}%;background:var(--accent)"></div>
          </div>
        </td>
      </tr>
    `).join('');

    lastSummary = [
      `MineralAtlas Molar Mass · ${formula.trim()}`,
      `Total Molar Mass: ${decimal(res.total, 4)} g/mol`,
      ...res.composition.map(r => `${r.symbol} (${r.name}): ${decimal(r.count)} atoms · ${decimal(r.mass, 4)} g/mol · ${decimal(r.massPercent, 3)} mass %`),
    ].join('\n');

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">Calculated Molar Mass (${esc(formula.trim())})</div>
        <div class="metric-value mono">${decimal(res.total, 4)} g/mol</div>
        <div class="metric-sub mono">${res.composition.length} ${res.composition.length === 1 ? 'element' : 'elements'} · ${decimal(res.composition.reduce((a, r) => a + r.count, 0), 4)} total atoms/formula unit</div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Symbol</th>
              <th>Element</th>
              <th>Atoms</th>
              <th>Atomic Wt</th>
              <th>Mass (g/mol)</th>
              <th>Mass %</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;
  }

  $('mm-input').addEventListener('input', e => { formula = e.target.value; render(); });
  $('mm-dot').onclick = () => {
    const inp = $('mm-input');
    const pos = inp.selectionStart ?? inp.value.length;
    inp.value = inp.value.slice(0, pos) + '·' + inp.value.slice(inp.selectionEnd ?? pos);
    formula = inp.value;
    inp.focus();
    inp.setSelectionRange(pos + 1, pos + 1);
    render();
  };
  container.querySelectorAll('[data-formula]').forEach(btn => {
    btn.onclick = () => {
      formula = btn.dataset.formula;
      $('mm-input').value = formula;
      render();
    };
  });
  $('mm-copy-full').onclick = () => {
    if (!lastSummary) { ctx.showToast('Enter a valid formula first'); return; }
    ctx.copyText(lastSummary, 'Molar mass breakdown copied');
  };
  $('mm-copy-formula').onclick = () => {
    if (!formula.trim()) { ctx.showToast('Formula is empty'); return; }
    ctx.copyText(formula.trim(), 'Formula copied');
  };
  $('mm-reset').onclick = () => {
    formula = 'CuSO₄·5H₂O';
    $('mm-input').value = formula;
    render();
  };

  render();
}
