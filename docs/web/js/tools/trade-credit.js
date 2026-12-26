/**
 * MineralAtlas Web — Trade Credit & Counterparty Risk UI (Scoped Lite — Session-Only)
 *
 * Route: #lab-trade-credit (androidId: lab.trade_credit)
 * STRICTLY in-memory session-only: ZERO saved counterparty ledgers, ZERO localStorage/IndexedDB persistence.
 */

import {
  CURRENCIES,
  CREDIT_HOLD_STATUSES,
  EXPOSURE_KINDS,
  EXPOSURE_STATUSES,
  AGING_BUCKETS,
  TRADE_CREDIT_PRESETS,
  TRADE_CREDIT_DISCLAIMER,
  currencySpec,
  parseMajorToMinor,
  formatMinor,
  simulateMemoToInvoiceConversion,
  evaluatePartyExposure,
  formatTradeCreditCopySummary,
} from '../engines/trade-credit-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function clonePreset(p) {
  return {
    asOfDateIso: p.asOfDateIso,
    profile: { ...p.profile },
    proposedAdditional: p.proposedAdditional,
    exposures: p.exposures.map(e => ({ ...e })),
    whatIfNote: '',
  };
}

export function mount(container, ctx) {
  let state = clonePreset(TRADE_CREDIT_PRESETS[0]);

  function evaluate() {
    try {
      const spec = currencySpec(state.profile.currency);
      const limitMinor = String(state.profile.creditLimit ?? '').trim() === ''
        ? null
        : parseMajorToMinor(state.profile.creditLimit, spec.minorDigits);
      const proposedMinor = parseMajorToMinor(state.proposedAdditional || '0', spec.minorDigits);
      const exposures = state.exposures.map((e, idx) => ({
        id: e.id || `EXP-${idx + 1}`,
        kind: e.kind,
        status: e.status,
        sourceMemoId: e.sourceMemoId || null,
        currency: spec.code,
        principalMinor: String(e.principal ?? '').trim() === '' ? null : parseMajorToMinor(e.principal, spec.minorDigits),
        paidMinor: parseMajorToMinor(e.paid || '0', spec.minorDigits),
        convertedMinor: parseMajorToMinor(e.converted || '0', spec.minorDigits),
        issuedDateIso: e.issuedDateIso,
        dueDateIso: String(e.dueDateIso ?? '').trim() === '' ? null : e.dueDateIso.trim(),
      }));
      const res = evaluatePartyExposure({
        profile: {
          partyId: state.profile.partyId,
          partyLabel: state.profile.partyLabel,
          currency: spec,
          creditLimitMinor: limitMinor,
          holdStatus: state.profile.holdStatus,
        },
        exposures,
        asOfDateIso: state.asOfDateIso,
        proposedAdditionalMinor: proposedMinor,
      });
      return { ok: true, res, spec, error: null };
    } catch (err) {
      return { ok: false, res: null, spec: currencySpec('USD'), error: err?.message || String(err) };
    }
  }

  function render(focusInfo = null) {
    const { ok, res, spec, error } = evaluate();

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Laboratories &middot; Trade Credit &amp; Counterparty Risk</span>
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <h2 style="margin:0;">Trade Credit &amp; Exposure Calculator</h2>
            <span class="badge warn">Lite / Session-Only &mdash; No Save</span>
          </div>
          <p>Stateless BigInt minor-unit calculator for credit limit utilization, 6-bucket aging, and atomic memo-to-invoice exposure what-if checks. Nothing is saved to browser storage.</p>
        </div>
      </div>

      <div class="notice-banner warn" style="margin-bottom:14px;">
        <div>
          <strong>Session-Only Scope:</strong> Balances exist strictly in memory and clear when you leave or refresh. Durable SQLite v4 trigger-enforced counterparty ledgers, immutable payment trails, and encrypted backups live in <a href="../#downloads" target="_blank" rel="noopener noreferrer">MineralAtlas Android Full Edition &nearr;</a>.
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">What-If Scenario Presets:</span>
        <div class="actions">
          ${TRADE_CREDIT_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
        </div>
      </div>

      <div class="grid-2" style="align-items:start;">
        <div class="card">
          <h3 style="margin:0 0 12px;">Counterparty Profile &amp; Proposed Order</h3>
          <div class="grid-3">
            <div class="field">
              <label for="tc-pid">Party Code</label>
              <input id="tc-pid" type="text" value="${esc(state.profile.partyId)}" />
            </div>
            <div class="field">
              <label for="tc-plbl">Label (Session Only)</label>
              <input id="tc-plbl" type="text" value="${esc(state.profile.partyLabel)}" />
            </div>
            <div class="field">
              <label for="tc-asof">As-Of Date (ISO)</label>
              <input id="tc-asof" type="text" value="${esc(state.asOfDateIso)}" placeholder="YYYY-MM-DD" />
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="field">
              <label for="tc-cur">Currency (Isolated)</label>
              <select id="tc-cur">
                ${CURRENCIES.map(c => `<option value="${c.code}"${state.profile.currency === c.code ? ' selected' : ''}>${esc(c.label)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="tc-lim">Credit Limit (blank = UNKNOWN)</label>
              <input id="tc-lim" type="text" inputmode="decimal" value="${esc(state.profile.creditLimit)}" placeholder="UNKNOWN" />
            </div>
            <div class="field">
              <label for="tc-hold">Hold Status</label>
              <select id="tc-hold">
                ${CREDIT_HOLD_STATUSES.map(h => `<option value="${h.id}"${state.profile.holdStatus === h.id ? ' selected' : ''}>${esc(h.label)}</option>`).join('')}
              </select>
            </div>
          </div>

          <div class="grid-2" style="margin-top:10px;">
            <div class="field">
              <label for="tc-prop">Proposed Additional Order (${esc(state.profile.currency)})</label>
              <input id="tc-prop" type="text" inputmode="decimal" value="${esc(state.proposedAdditional)}" />
            </div>
            <div class="field">
              <label for="tc-terms">Payment Terms (days, optional)</label>
              <input id="tc-terms" type="text" inputmode="numeric" value="${esc(state.profile.paymentTermsDays)}" placeholder="e.g. 30" />
            </div>
          </div>

          <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border);">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
              <strong>Session Exposures (${state.exposures.length})</strong>
              <div class="actions">
                <button type="button" class="btn-sm" id="tc-add-inv">+ Add Invoice</button>
                <button type="button" class="btn-sm" id="tc-add-memo">+ Add Memo</button>
              </div>
            </div>

            ${state.whatIfNote ? `<div class="notice-banner ok" style="margin-bottom:10px;font-size:0.84rem;"><div>${esc(state.whatIfNote)}</div></div>` : ''}

            ${state.exposures.map((e, idx) => {
              const canConvert = e.kind === 'MEMO' && (e.status === 'MEMO_OPEN' || e.status === 'MEMO_PARTIALLY_CONVERTED') && String(e.principal ?? '').trim() !== '';
              return `
                <div class="card" style="padding:10px;margin-bottom:10px;background:var(--surface-2);">
                  <div class="grid-3">
                    <div class="field">
                      <label for="tc-eid-${idx}">Ref ID</label>
                      <input id="tc-eid-${idx}" data-exp="${idx}" data-k="id" type="text" value="${esc(e.id)}" />
                    </div>
                    <div class="field">
                      <label for="tc-ekind-${idx}">Kind</label>
                      <select id="tc-ekind-${idx}" data-exp-sel="${idx}" data-k="kind">
                        ${EXPOSURE_KINDS.map(k => `<option value="${k.id}"${e.kind === k.id ? ' selected' : ''}>${k.label}</option>`).join('')}
                      </select>
                    </div>
                    <div class="field">
                      <label for="tc-est-${idx}">Status</label>
                      <select id="tc-est-${idx}" data-exp-sel="${idx}" data-k="status">
                        ${EXPOSURE_STATUSES.map(s => `<option value="${s.id}"${e.status === s.id ? ' selected' : ''}>${esc(s.label)}</option>`).join('')}
                      </select>
                    </div>
                  </div>
                  <div class="grid-3" style="margin-top:8px;">
                    <div class="field">
                      <label for="tc-epr-${idx}">Principal (blank = UNKNOWN)</label>
                      <input id="tc-epr-${idx}" data-exp="${idx}" data-k="principal" type="text" inputmode="decimal" value="${esc(e.principal)}" placeholder="UNKNOWN" />
                    </div>
                    <div class="field">
                      <label for="tc-epd-${idx}">Paid</label>
                      <input id="tc-epd-${idx}" data-exp="${idx}" data-k="paid" type="text" inputmode="decimal" value="${esc(e.paid)}" />
                    </div>
                    <div class="field">
                      <label for="tc-ecv-${idx}">Converted (Memo)</label>
                      <input id="tc-ecv-${idx}" data-exp="${idx}" data-k="converted" type="text" inputmode="decimal" value="${esc(e.converted)}" />
                    </div>
                  </div>
                  <div class="grid-3" style="margin-top:8px;align-items:end;">
                    <div class="field">
                      <label for="tc-eiss-${idx}">Issued Date</label>
                      <input id="tc-eiss-${idx}" data-exp="${idx}" data-k="issuedDateIso" type="text" value="${esc(e.issuedDateIso)}" />
                    </div>
                    <div class="field">
                      <label for="tc-edue-${idx}">Due Date (blank = UNKNOWN)</label>
                      <input id="tc-edue-${idx}" data-exp="${idx}" data-k="dueDateIso" type="text" value="${esc(e.dueDateIso)}" placeholder="UNKNOWN" />
                    </div>
                    <div class="actions">
                      ${canConvert ? `<button type="button" class="btn-sm primary" data-conv50="${idx}">Convert 50% &rarr; Inv</button>` : ''}
                      <button type="button" class="btn-sm" data-del-exp="${idx}">Remove</button>
                    </div>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:14px;">
          ${!ok ? `
            <div class="notice-banner err"><div><strong>Validation Error:</strong> ${esc(error)}</div></div>
          ` : `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                <h3 style="margin:0;">As-Of Credit Assessment</h3>
                <span class="badge ${res.riskBand.tone === 'ok' ? 'ok' : (res.riskBand.tone ? 'warn' : '')}">${esc(res.riskBand.label)}</span>
              </div>

              <div class="result-grid" style="margin-bottom:12px;">
                <div class="metric">
                  <span class="metric-label">Known Outstanding</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.totalKnownOutstandingMinor, spec))}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Projected (+ Order)</span>
                  <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.projectedKnownMinor, spec))}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Utilization</span>
                  <span class="metric-value" style="font-size:1.05rem;">${res.utilizationBp != null ? `${(res.utilizationBp / 100).toFixed(2)}%` : 'UNKNOWN'}</span>
                </div>
                <div class="metric">
                  <span class="metric-label">Available / Over Limit</span>
                  <span class="metric-value" style="font-size:0.95rem;">${res.overLimitMinor != null && res.overLimitMinor > 0n
                    ? `OVER ${esc(formatMinor(res.overLimitMinor, spec))}`
                    : (res.availableCreditMinor != null ? esc(formatMinor(res.availableCreditMinor, spec)) : 'UNKNOWN')}</span>
                </div>
              </div>

              ${res.advisoryReasons.length ? `
                <div class="notice-banner ${res.riskBand.tone === 'err' ? 'err' : 'warn'}" style="margin-bottom:12px;">
                  <div>
                    <strong>Operational Findings:</strong>
                    <ul style="margin:6px 0 0;padding-left:18px;">
                      ${res.advisoryReasons.map(r => `<li>${esc(r)}</li>`).join('')}
                    </ul>
                  </div>
                </div>
              ` : ''}

              <h4 style="margin:10px 0 6px;">Aging Buckets (As Of ${esc(res.asOfDateIso)})</h4>
              <div class="table-wrap" style="margin-bottom:12px;">
                <table>
                  <thead><tr><th>Aging Bucket</th><th>Outstanding (${esc(spec.code)})</th></tr></thead>
                  <tbody>
                    ${AGING_BUCKETS.map(b => `
                      <tr>
                        <td>${esc(b.label)}</td>
                        <td><code>${esc(formatMinor(res.agingTotalsMinor[b.id] || 0n, spec))}</code></td>
                      </tr>
                    `).join('')}
                  </tbody>
                </table>
              </div>

              <div class="actions">
                <button type="button" class="btn-sm primary" id="tc-copy">Copy Assessment</button>
                <button type="button" class="btn-sm" id="tc-reset">Reset Session</button>
              </div>
            </div>
          `}

          <div class="source-box">
            <strong>Operational Disclaimer:</strong> ${esc(TRADE_CREDIT_DISCLAIMER)}
          </div>
        </div>
      </div>
    `;

    const bindProf = (sel, key) => {
      container.querySelector(sel)?.addEventListener('input', e => {
        state.profile[key] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    };
    bindProf('#tc-pid', 'partyId');
    bindProf('#tc-plbl', 'partyLabel');
    bindProf('#tc-lim', 'creditLimit');
    bindProf('#tc-terms', 'paymentTermsDays');

    container.querySelector('#tc-asof')?.addEventListener('input', e => { state.asOfDateIso = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });
    container.querySelector('#tc-prop')?.addEventListener('input', e => { state.proposedAdditional = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });
    container.querySelector('#tc-cur')?.addEventListener('change', e => { state.profile.currency = e.target.value; render(); });
    container.querySelector('#tc-hold')?.addEventListener('change', e => { state.profile.holdStatus = e.target.value; render(); });

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => { state = clonePreset(TRADE_CREDIT_PRESETS[Number(btn.dataset.preset)]); render(); });
    });

    container.querySelector('#tc-add-inv')?.addEventListener('click', () => {
      state.exposures.push({
        id: `INV-${100 + state.exposures.length + 1}`, kind: 'INVOICE', status: 'OPEN',
        principal: '10000.00', paid: '0.00', converted: '0.00',
        issuedDateIso: state.asOfDateIso, dueDateIso: state.asOfDateIso,
      });
      render();
    });
    container.querySelector('#tc-add-memo')?.addEventListener('click', () => {
      state.exposures.push({
        id: `MEM-${200 + state.exposures.length + 1}`, kind: 'MEMO', status: 'MEMO_OPEN',
        principal: '10000.00', paid: '0.00', converted: '0.00',
        issuedDateIso: state.asOfDateIso, dueDateIso: '',
      });
      render();
    });

    container.querySelectorAll('[data-exp]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.exposures[Number(inp.dataset.exp)][inp.dataset.k] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-exp-sel]').forEach(sel => {
      sel.addEventListener('change', e => {
        state.exposures[Number(sel.dataset.expSel)][sel.dataset.k] = e.target.value;
        render();
      });
    });
    container.querySelectorAll('[data-del-exp]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.exposures.splice(Number(btn.dataset.delExp), 1);
        render();
      });
    });
    container.querySelectorAll('[data-conv50]').forEach(btn => {
      btn.addEventListener('click', () => {
        try {
          const idx = Number(btn.dataset.conv50);
          const raw = state.exposures[idx];
          const sp = currencySpec(state.profile.currency);
          const prin = parseMajorToMinor(raw.principal, sp.minorDigits);
          const conv = parseMajorToMinor(raw.converted || '0', sp.minorDigits);
          const rem = prin - conv;
          const half = rem > 1n ? rem / 2n : rem;
          const { updatedMemo, createdInvoice } = simulateMemoToInvoiceConversion(
            { ...raw, principalMinor: prin, convertedMinor: conv, currency: sp.code },
            { invoiceId: `${raw.id}-INV${state.exposures.length + 1}`, issuedDateIso: state.asOfDateIso, dueDateIso: raw.dueDateIso || null, convertPrincipalMinor: half }
          );
          const toDec = m => {
            if (sp.minorDigits === 0) return m.toString();
            const s = m.toString().padStart(sp.minorDigits + 1, '0');
            return `${s.slice(0, s.length - sp.minorDigits)}.${s.slice(s.length - sp.minorDigits)}`;
          };
          state.exposures[idx] = { ...raw, status: updatedMemo.status, converted: toDec(updatedMemo.convertedMinor) };
          state.exposures.push({
            id: createdInvoice.id, kind: 'INVOICE', status: 'OPEN', sourceMemoId: raw.id,
            principal: toDec(createdInvoice.principalMinor), paid: '0.00', converted: '0.00',
            issuedDateIso: createdInvoice.issuedDateIso, dueDateIso: createdInvoice.dueDateIso || '',
          });
          state.whatIfNote = `Atomic 50% conversion simulated (${raw.id} \u2192 ${createdInvoice.id}): total known exposure stayed exact with zero double-counting.`;
          render();
        } catch (err) {
          state.whatIfNote = `Conversion error: ${err?.message || err}`;
          render();
        }
      });
    });

    container.querySelector('#tc-copy')?.addEventListener('click', () => {
      if (ok) ctx.copyText(formatTradeCreditCopySummary(res), 'Copied credit assessment');
    });
    container.querySelector('#tc-reset')?.addEventListener('click', () => {
      state = clonePreset(TRADE_CREDIT_PRESETS[0]);
      render();
    });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  render();
  return () => {};
}
