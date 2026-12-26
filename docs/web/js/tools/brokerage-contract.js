/**
 * MineralAtlas Web — Brokerage & Trade Contract Calculator UI (Scoped / Lite)
 *
 * Route: #lab-brokerage-contract (androidId: lab.brokerage_contract)
 * Stateless BigInt minor-unit commission tiers & Hamilton largest-remainder split calculator.
 * Persistent SQLite v4 contract revisions and evidence-reconciled settlement remain Android-only.
 */

import {
  CURRENCIES,
  DEAL_TYPES,
  COMMISSION_PAYERS,
  ROUNDING_MODES,
  SCHEDULE_TYPES,
  BROKERAGE_PRESETS,
  NON_LEGAL_DISCLAIMER,
  currencySpec,
  parseMajorToMinor,
  parsePercentToBp,
  formatMinor,
  computeBrokerageDeal,
  renderBrokerageSummary,
} from '../engines/brokerage-contract-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  let state = clonePreset(BROKERAGE_PRESETS[0]);
  state.sellerLabel = 'Consignor / Seller';
  state.buyerLabel = 'Trade Buyer';
  state.includeInternalSplits = true;

  function clonePreset(p) {
    return {
      dealType: p.dealType,
      itemTitle: p.itemTitle,
      sellerLabel: 'Consignor / Seller',
      buyerLabel: 'Trade Buyer',
      currency: p.currency,
      gross: p.gross,
      sellerExpenses: p.sellerExpenses,
      buyerExpenses: p.buyerExpenses,
      payer: p.payer,
      rounding: p.rounding,
      scheduleType: p.scheduleType,
      flatPct: p.flatPct,
      brackets: p.brackets.map(b => ({ ...b })),
      splits: p.splits.map(s => ({ ...s })),
      includeInternalSplits: true,
    };
  }

  function evaluate() {
    try {
      const spec = currencySpec(state.currency);
      const grossMinor = parseMajorToMinor(state.gross, spec.minorDigits);
      const sellerExpensesMinor = parseMajorToMinor(state.sellerExpenses, spec.minorDigits);
      const buyerExpensesMinor = parseMajorToMinor(state.buyerExpenses, spec.minorDigits);
      let schedule;
      if (state.scheduleType === 'FLAT') {
        schedule = { type: 'FLAT', rateBp: parsePercentToBp(state.flatPct) };
      } else {
        const brackets = state.brackets.map(b => ({
          upToMinorInclusive: String(b.upTo ?? '').trim() ? parseMajorToMinor(b.upTo, spec.minorDigits) : null,
          rateBp: parsePercentToBp(b.pct),
        }));
        schedule = { type: state.scheduleType, brackets };
      }
      const splits = state.splits
        .filter(s => String(s.pct ?? '').trim() !== '')
        .map((s, idx) => ({
          recipientPartyId: s.id || `BRK-${idx + 1}`,
          recipientLabel: s.label || `Broker ${idx + 1}`,
          shareBp: parsePercentToBp(s.pct),
        }));
      const res = computeBrokerageDeal({
        dealType: state.dealType,
        itemTitle: state.itemTitle,
        sellerLabel: state.sellerLabel,
        buyerLabel: state.buyerLabel,
        currencyCode: spec.code,
        grossMinor,
        sellerExpensesMinor,
        buyerExpensesMinor,
        schedule,
        commissionPayer: state.payer,
        rounding: state.rounding,
        splits,
      });
      return { ok: true, res, error: null };
    } catch (err) {
      return { ok: false, res: null, error: err?.message || String(err) };
    }
  }

  function render(focusInfo = null) {
    const { ok, res, error } = evaluate();

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Laboratories &middot; Scoped Web Lite (Stateless BigInt Engine)</span>
          <h2>Brokerage &amp; Trade Contract Calculator</h2>
          <p>Stateless checked-integer commission tier calculator (Flat, Progressive slices, Whole-Amount cliff) and exact Largest-Remainder (Hamilton) multi-broker splits. Encrypted SQLite v4 contract revisions and settlement evidence stay in Android Full Edition.</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Quick Trade Presets:</span>
        <div class="actions">
          ${BROKERAGE_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
        </div>
      </div>

      <div class="grid-2" style="align-items:start;">
        <div class="card">
          <h3 style="margin:0 0 12px;">Deal &amp; Commission Terms</h3>
          <div class="grid-2">
            <div class="field">
              <label for="brk-dtype">Deal Type</label>
              <select id="brk-dtype">
                ${DEAL_TYPES.map(d => `<option value="${d.id}"${state.dealType === d.id ? ' selected' : ''}>${esc(d.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="brk-cur">ISO-4217 Currency</label>
              <select id="brk-cur">
                ${CURRENCIES.map(c => `<option value="${c.code}"${state.currency === c.code ? ' selected' : ''}>${esc(c.label)}</option>`).join('')}
              </select>
            </div>
          </div>

          <div class="field" style="margin-top:10px;">
            <label for="brk-item">Item / Lot Description</label>
            <input id="brk-item" type="text" value="${esc(state.itemTitle)}" placeholder="e.g. 4.12 ct Unheated Burmese Ruby Ring" />
          </div>

          <div class="grid-2" style="margin-top:10px;">
            <div class="field">
              <label for="brk-seller">Seller Label</label>
              <input id="brk-seller" type="text" value="${esc(state.sellerLabel)}" />
            </div>
            <div class="field">
              <label for="brk-buyer">Buyer Label</label>
              <input id="brk-buyer" type="text" value="${esc(state.buyerLabel)}" />
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="field">
              <label for="brk-gross">Gross Price (${esc(state.currency)})</label>
              <input id="brk-gross" type="text" inputmode="decimal" value="${esc(state.gross)}" />
            </div>
            <div class="field">
              <label for="brk-sexp">Seller Expenses</label>
              <input id="brk-sexp" type="text" inputmode="decimal" value="${esc(state.sellerExpenses)}" />
            </div>
            <div class="field">
              <label for="brk-bexp">Buyer Expenses</label>
              <input id="brk-bexp" type="text" inputmode="decimal" value="${esc(state.buyerExpenses)}" />
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="field">
              <label for="brk-sched">Schedule Type</label>
              <select id="brk-sched">
                ${SCHEDULE_TYPES.map(s => `<option value="${s.id}"${state.scheduleType === s.id ? ' selected' : ''}>${esc(s.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="brk-payer">Commission Payer</label>
              <select id="brk-payer">
                ${COMMISSION_PAYERS.map(p => `<option value="${p.id}"${state.payer === p.id ? ' selected' : ''}>${esc(p.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="brk-round">Rounding Mode</label>
              <select id="brk-round">
                ${ROUNDING_MODES.map(r => `<option value="${r.id}"${state.rounding === r.id ? ' selected' : ''}>${esc(r.label)}</option>`).join('')}
              </select>
            </div>
          </div>

          ${state.scheduleType === 'FLAT' ? `
            <div class="field" style="margin-top:10px;">
              <label for="brk-flat">Flat Commission Rate (%)</label>
              <input id="brk-flat" type="text" inputmode="decimal" value="${esc(state.flatPct)}" placeholder="e.g. 5.00" />
            </div>
          ` : `
            <div style="margin-top:12px;padding-top:10px;border-top:1px solid var(--border);">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                <strong>Commission Brackets (${state.scheduleType === 'PROGRESSIVE' ? 'Marginal Slices' : 'Whole-Amount Cliff'})</strong>
                <button type="button" class="btn-sm" id="brk-add-tier">+ Add tier</button>
              </div>
              ${state.brackets.map((b, idx) => `
                <div class="grid-3" style="margin-bottom:8px;align-items:end;">
                  <div class="field">
                    <label for="brk-cap-${idx}">Up to (${esc(state.currency)}, blank = top)</label>
                    <input id="brk-cap-${idx}" data-tier-cap="${idx}" type="text" inputmode="decimal" value="${esc(b.upTo)}" placeholder="Unbounded" />
                  </div>
                  <div class="field">
                    <label for="brk-pct-${idx}">Rate (%)</label>
                    <input id="brk-pct-${idx}" data-tier-pct="${idx}" type="text" inputmode="decimal" value="${esc(b.pct)}" />
                  </div>
                  <div class="actions">
                    <button type="button" class="btn-sm" data-del-tier="${idx}"${state.brackets.length <= 1 ? ' disabled' : ''}>Remove</button>
                  </div>
                </div>
              `).join('')}
            </div>
          `}

          <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border);">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
              <strong>Multi-Broker Splits (Must Total 100.00%)</strong>
              <button type="button" class="btn-sm" id="brk-add-split">+ Add broker</button>
            </div>
            ${state.splits.map((s, idx) => `
              <div class="grid-3" style="margin-bottom:8px;align-items:end;">
                <div class="field">
                  <label for="brk-slbl-${idx}">Recipient Label</label>
                  <input id="brk-slbl-${idx}" data-sp-lbl="${idx}" type="text" value="${esc(s.label)}" />
                </div>
                <div class="field">
                  <label for="brk-spct-${idx}">Share (%)</label>
                  <input id="brk-spct-${idx}" data-sp-pct="${idx}" type="text" inputmode="decimal" value="${esc(s.pct)}" />
                </div>
                <div class="actions">
                  <button type="button" class="btn-sm" data-del-split="${idx}"${state.splits.length <= 1 ? ' disabled' : ''}>Remove</button>
                </div>
              </div>
            `).join('')}
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:14px;">
          ${!ok ? `
            <div class="notice-banner err"><div><strong>Validation Error:</strong> ${esc(error)}</div></div>
          ` : `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                <h3 style="margin:0;">Exact Minor-Unit Settlement Summary</h3>
                <span class="badge ${res.allocationComplete ? 'ok' : 'warn'}">${res.allocationComplete ? 'Splits 100.00% Complete' : `Splits ${(res.totalSplitBp / 100).toFixed(2)}%`}</span>
              </div>

              ${res.sellerHasDeficitBalance ? `
                <div class="notice-banner err" style="margin-bottom:12px;">
                  <div><strong>Seller Deficit Balance:</strong> Deductions exceed gross price. Seller owes <code>${esc(formatMinor(-res.sellerNetProceedsMinor, res.currency))}</code> (never silently clamped to zero).</div>
                </div>
              ` : ''}

              <div class="result-grid" style="margin-bottom:12px;">
                <div class="metric">
                  <span class="metric-label">Gross Price</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.grossMinor, res.currency))}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Total Commission (${res.effectiveRatePct.toFixed(2)}%)</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.totalCommissionMinor, res.currency))}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Seller Net Proceeds</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.sellerNetProceedsMinor, res.currency))}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Buyer Total Payable</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.buyerTotalPayableMinor, res.currency))}</span>
                </div>
              </div>

              <div class="table-wrap" style="margin-bottom:12px;">
                <table>
                  <thead><tr><th>Commission Breakdown</th><th>Slice</th><th>Rate</th><th>Amount</th></tr></thead>
                  <tbody>
                    ${res.tierBreakdown.map(t => `
                      <tr>
                        <td>${esc(t.label)}</td>
                        <td><code>${esc(formatMinor(t.sliceMinor, res.currency))}</code></td>
                        <td>${(t.rateBp / 100).toFixed(2)}%</td>
                        <td><code>${esc(formatMinor(t.commissionMinor, res.currency))}</code></td>
                      </tr>
                    `).join('')}
                  </tbody>
                </table>
              </div>

              ${res.allocationComplete ? `
                <h4 style="margin:12px 0 6px;">Exact Largest-Remainder (Hamilton) Broker Payouts</h4>
                <div class="table-wrap" style="margin-bottom:12px;">
                  <table>
                    <thead><tr><th>Recipient</th><th>Share</th><th>Exact Payout</th><th>Tie / Residual</th></tr></thead>
                    <tbody>
                      ${res.brokerPayouts.map(p => `
                        <tr>
                          <td><strong>${esc(p.recipientLabel)}</strong></td>
                          <td>${(p.shareBp / 100).toFixed(2)}%</td>
                          <td><code>${esc(formatMinor(p.amountMinor, res.currency))}</code></td>
                          <td class="muted" style="font-size:0.82rem;">${p.receivedResidualUnit ? '<span class="badge ok">+1 minor unit</span>' : 'Exact floor'}</td>
                        </tr>
                      `).join('')}
                    </tbody>
                  </table>
                </div>
              ` : `
                <div class="notice-banner warn" style="margin-bottom:12px;">
                  <div>Broker splits total <strong>${(res.totalSplitBp / 100).toFixed(2)}%</strong>. Adjust shares to exactly <strong>100.00%</strong> to calculate deterministic Hamilton payouts.</div>
                </div>
              `}

              <div class="actions">
                <button type="button" class="btn-sm primary" id="brk-copy">Copy Deal Summary</button>
                <button type="button" class="btn-sm" id="brk-copy-client">Copy Client-Only (Hide Splits)</button>
                <button type="button" class="btn-sm" id="brk-reset">Reset</button>
              </div>
            </div>
          `}

          <div class="source-box">
            <strong>Non-Legal Operational Disclaimer:</strong> ${esc(NON_LEGAL_DISCLAIMER)}
          </div>
        </div>
      </div>
    `;

    const bindVal = (sel, key) => {
      container.querySelector(sel)?.addEventListener('input', e => {
        state[key] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    };
    bindVal('#brk-item', 'itemTitle');
    bindVal('#brk-seller', 'sellerLabel');
    bindVal('#brk-buyer', 'buyerLabel');
    bindVal('#brk-gross', 'gross');
    bindVal('#brk-sexp', 'sellerExpenses');
    bindVal('#brk-bexp', 'buyerExpenses');
    bindVal('#brk-flat', 'flatPct');

    container.querySelector('#brk-dtype')?.addEventListener('change', e => { state.dealType = e.target.value; render(); });
    container.querySelector('#brk-cur')?.addEventListener('change', e => { state.currency = e.target.value; render(); });
    container.querySelector('#brk-sched')?.addEventListener('change', e => { state.scheduleType = e.target.value; render(); });
    container.querySelector('#brk-payer')?.addEventListener('change', e => { state.payer = e.target.value; render(); });
    container.querySelector('#brk-round')?.addEventListener('change', e => { state.rounding = e.target.value; render(); });

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        state = clonePreset(BROKERAGE_PRESETS[Number(btn.dataset.preset)]);
        render();
      });
    });

    container.querySelector('#brk-add-tier')?.addEventListener('click', () => {
      state.brackets.push({ upTo: '', pct: '2.00' });
      render();
    });
    container.querySelectorAll('[data-del-tier]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.brackets.splice(Number(btn.dataset.delTier), 1);
        render();
      });
    });
    container.querySelectorAll('[data-tier-cap]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.brackets[Number(inp.dataset.tierCap)].upTo = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-tier-pct]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.brackets[Number(inp.dataset.tierPct)].pct = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });

    container.querySelector('#brk-add-split')?.addEventListener('click', () => {
      const n = state.splits.length + 1;
      state.splits.push({ id: `BRK-${n}`, label: `Co-Broker ${n}`, pct: '0.00' });
      render();
    });
    container.querySelectorAll('[data-del-split]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.splits.splice(Number(btn.dataset.delSplit), 1);
        render();
      });
    });
    container.querySelectorAll('[data-sp-lbl]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.splits[Number(inp.dataset.spLbl)].label = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-sp-pct]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.splits[Number(inp.dataset.spPct)].pct = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });

    container.querySelector('#brk-copy')?.addEventListener('click', () => {
      if (ok) ctx.copyText(renderBrokerageSummary(res, { includeInternalSplits: true }), 'Copied full brokerage summary');
    });
    container.querySelector('#brk-copy-client')?.addEventListener('click', () => {
      if (ok) ctx.copyText(renderBrokerageSummary(res, { includeInternalSplits: false }), 'Copied client-only summary');
    });
    container.querySelector('#brk-reset')?.addEventListener('click', () => {
      state = clonePreset(BROKERAGE_PRESETS[0]);
      render();
    });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) {
        el.focus();
        if (typeof focusInfo.pos === 'number' && el.setSelectionRange) {
          el.setSelectionRange(focusInfo.pos, focusInfo.pos);
        }
      }
    }
  }

  render();
  return () => {};
}
