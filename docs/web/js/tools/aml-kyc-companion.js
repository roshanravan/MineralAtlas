/**
 * MineralAtlas Web — AML / KYC Threshold Checker & Printable Blank Forms UI (Scoped Lite)
 *
 * Route: #lab-aml-kyc-companion (androidId: lab.aml_kyc_companion)
 * STRICTLY zero buyer PII fields, zero saved snapshots, zero localStorage/IndexedDB persistence.
 * Supports user-defined split-tender & rolling-window checks + window.print() blank dealer forms.
 */

import {
  CURRENCIES,
  TRANSACTION_PROFILES,
  PAYMENT_RAILS,
  ADVISORY_LABELS,
  AML_PRESETS,
  BLANK_FORM_TEMPLATES,
  AML_DISCLAIMER,
  currencySpec,
  parseMajorToMinor,
  formatMinor,
  evaluateAmlThresholds,
  buildBlankFormDocument,
  formatAmlThresholdCopySummary,
} from '../engines/aml-kyc-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function clonePreset(p) {
  return {
    tab: 'threshold',
    currency: p.currency,
    profileId: p.profileId,
    asOfDateIso: p.asOfDateIso,
    overallThreshold: p.overallThreshold,
    rollingEnabled: p.rollingEnabled,
    rollingDays: p.rollingDays,
    rollingThreshold: p.rollingThreshold,
    tenderLegs: p.tenderLegs.map(l => ({ ...l })),
    priorEvents: p.priorEvents.map(e => ({ ...e })),
    templateId: BLANK_FORM_TEMPLATES[0].id,
    dealer: {
      companyName: '',
      businessAddress: '',
      phoneEmail: '',
      tradeMembership: '',
      complianceOfficerName: '',
      arbitrationClause: '',
    },
  };
}

export function mount(container, ctx) {
  let state = clonePreset(AML_PRESETS[0]);

  function evaluate() {
    try {
      const spec = currencySpec(state.currency);
      const overallThrMinor = String(state.overallThreshold ?? '').trim() === ''
        ? null
        : parseMajorToMinor(state.overallThreshold, spec.minorDigits);
      const tenderLegs = state.tenderLegs.map(l => ({
        rail: l.rail,
        amountMinor: parseMajorToMinor(l.amount || '0', spec.minorDigits),
        userRailThresholdMinor: String(l.railThreshold ?? '').trim() === ''
          ? null
          : parseMajorToMinor(l.railThreshold, spec.minorDigits),
      }));
      const rollingWindow = state.rollingEnabled
        ? {
            enabled: true,
            windowDays: Number(state.rollingDays),
            cumulativeThresholdMinor: String(state.rollingThreshold ?? '').trim() === ''
              ? null
              : parseMajorToMinor(state.rollingThreshold, spec.minorDigits),
          }
        : { enabled: false, windowDays: null, cumulativeThresholdMinor: null };
      const priorEvents = state.priorEvents.map(e => ({
        dateIso: e.dateIso,
        amountMinor: parseMajorToMinor(e.amount || '0', spec.minorDigits),
      }));
      const res = evaluateAmlThresholds({
        currencyCode: spec.code,
        profileId: state.profileId,
        asOfDateIso: state.asOfDateIso,
        tenderLegs,
        userOverallThresholdMinor: overallThrMinor,
        rollingWindow,
        priorEvents,
      });
      return { ok: true, res, spec, tenderLegs, overallThrMinor, rollingWindow, error: null };
    } catch (err) {
      return { ok: false, res: null, spec: currencySpec('USD'), error: err?.message || String(err) };
    }
  }

  function render(focusInfo = null) {
    const evalOut = evaluate();
    const blankDoc = buildBlankFormDocument(state.templateId, state.dealer);

    let tabBody = '';
    if (state.tab === 'threshold') {
      const { ok, res, spec, error } = evalOut;
      tabBody = `
        <div class="card no-print" style="margin-bottom:14px;">
          <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Sample User-Defined Threshold Scenarios (Zero Hardcoded Statutory Limits):</span>
          <div class="actions">
            ${AML_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
          </div>
        </div>

        <div class="grid-2 no-print" style="align-items:start;">
          <div class="card">
            <h3 style="margin:0 0 12px;">User-Defined Threshold &amp; Payment Rails</h3>
            <div class="grid-3">
              <div class="field">
                <label for="aml-cur">Currency</label>
                <select id="aml-cur">
                  ${CURRENCIES.map(c => `<option value="${c.code}"${state.currency === c.code ? ' selected' : ''}>${esc(c.label)}</option>`).join('')}
                </select>
              </div>
              <div class="field">
                <label for="aml-prof">Transaction Profile</label>
                <select id="aml-prof">
                  ${TRANSACTION_PROFILES.map(p => `<option value="${p.id}"${state.profileId === p.id ? ' selected' : ''}>${esc(p.label)}</option>`).join('')}
                </select>
              </div>
              <div class="field">
                <label for="aml-asof">Evaluation Date (ISO)</label>
                <input id="aml-asof" type="text" value="${esc(state.asOfDateIso)}" placeholder="YYYY-MM-DD" />
              </div>
            </div>

            <div class="field" style="margin-top:10px;">
              <label for="aml-overall">User-Defined Overall Review Threshold (${esc(state.currency)}, blank = unconfigured)</label>
              <input id="aml-overall" type="text" inputmode="decimal" value="${esc(state.overallThreshold)}" placeholder="Set per your compliance counsel" />
            </div>

            <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border);">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                <strong>Payment Tender Legs (Split-Tender Check)</strong>
                <button type="button" class="btn-sm" id="aml-add-leg">+ Add payment leg</button>
              </div>
              ${state.tenderLegs.map((l, idx) => `
                <div class="card" style="padding:10px;margin-bottom:8px;background:var(--surface-2);">
                  <div class="field" style="margin-bottom:8px;">
                    <label for="aml-rail-${idx}">Payment Rail</label>
                    <select id="aml-rail-${idx}" data-leg-rail="${idx}">
                      ${PAYMENT_RAILS.map(r => `<option value="${r.id}"${l.rail === r.id ? ' selected' : ''}>${esc(r.label)}</option>`).join('')}
                    </select>
                  </div>
                  <div class="grid-3" style="align-items:end;">
                    <div class="field">
                      <label for="aml-lamt-${idx}">Amount (${esc(state.currency)})</label>
                      <input id="aml-lamt-${idx}" data-leg="${idx}" data-k="amount" type="text" inputmode="decimal" value="${esc(l.amount)}" />
                    </div>
                    <div class="field">
                      <label for="aml-lthr-${idx}">Rail Threshold (optional)</label>
                      <input id="aml-lthr-${idx}" data-leg="${idx}" data-k="railThreshold" type="text" inputmode="decimal" value="${esc(l.railThreshold)}" placeholder="User-defined" />
                    </div>
                    <div class="actions">
                      <button type="button" class="btn-sm" data-del-leg="${idx}"${state.tenderLegs.length <= 1 ? ' disabled' : ''}>Remove</button>
                    </div>
                  </div>
                </div>
              `).join('')}
            </div>

            <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border);">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                <strong>User-Defined Rolling Window (Session Only)</strong>
                <button type="button" class="btn-sm${state.rollingEnabled ? ' primary' : ''}" id="aml-roll-toggle">${state.rollingEnabled ? 'Rolling Window: ON' : 'Rolling Window: OFF'}</button>
              </div>
              ${state.rollingEnabled ? `
                <div class="grid-2" style="margin-bottom:10px;">
                  <div class="field">
                    <label for="aml-rdays">Window Days (1\u20133650)</label>
                    <input id="aml-rdays" type="number" min="1" max="3650" value="${esc(state.rollingDays)}" />
                  </div>
                  <div class="field">
                    <label for="aml-rthr">Cumulative Threshold (${esc(state.currency)})</label>
                    <input id="aml-rthr" type="text" inputmode="decimal" value="${esc(state.rollingThreshold)}" placeholder="User-defined" />
                  </div>
                </div>
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
                  <span class="muted" style="font-size:0.82rem;">Prior Related Amounts in Session (No PII / Date + Amount only):</span>
                  <button type="button" class="btn-sm" id="aml-add-prior">+ Add prior amount</button>
                </div>
                ${state.priorEvents.map((ev, idx) => `
                  <div class="grid-3" style="margin-bottom:8px;align-items:end;">
                    <div class="field"><label for="aml-pdt-${idx}">Prior Date (ISO)</label><input id="aml-pdt-${idx}" data-prior="${idx}" data-k="dateIso" type="text" value="${esc(ev.dateIso)}" /></div>
                    <div class="field"><label for="aml-pamt-${idx}">Amount</label><input id="aml-pamt-${idx}" data-prior="${idx}" data-k="amount" type="text" inputmode="decimal" value="${esc(ev.amount)}" /></div>
                    <div class="actions"><button type="button" class="btn-sm" data-del-prior="${idx}">Remove</button></div>
                  </div>
                `).join('')}
              ` : ''}
            </div>
          </div>

          <div style="display:flex;flex-direction:column;gap:14px;">
            ${!ok ? `
              <div class="notice-banner err"><div><strong>Validation Error:</strong> ${esc(error)}</div></div>
            ` : `
              <div class="card">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                  <h3 style="margin:0;">Threshold Evaluation Output</h3>
                  <span class="badge ${res.counselEscalationSuggested ? 'warn' : 'ok'}">${res.counselEscalationSuggested ? 'Counsel / Compliance Escalation Suggested' : 'No User Threshold Escalation'}</span>
                </div>

                <div class="result-grid" style="margin-bottom:12px;">
                  <div class="metric">
                    <span class="metric-label">Current Transaction Total</span>
                    <span class="metric-value" style="font-size:1.05rem;">${esc(formatMinor(res.totalAmountMinor, spec))}</span>
                  </div>
                  <div class="metric">
                    <span class="metric-label">Rolling Cumulative</span>
                    <span class="metric-value" style="font-size:1.05rem;">${state.rollingEnabled ? esc(formatMinor(res.rollingCumulativeMinor, spec)) : 'Disabled'}</span>
                  </div>
                  <div class="metric">
                    <span class="metric-label">Active Advisory Flags</span>
                    <span class="metric-value">${res.advisoryCodes.length}</span>
                  </div>
                </div>

                ${res.advisoryCodes.length ? `
                  <div class="notice-banner ${res.counselEscalationSuggested ? 'err' : 'warn'}" style="margin-bottom:12px;">
                    <div>
                      <strong>Advisory Codes Triggered:</strong>
                      <ul style="margin:6px 0 0;padding-left:18px;">
                        ${res.advisoryCodes.map(c => `<li><code>${esc(c)}</code> &mdash; ${esc(ADVISORY_LABELS[c] || c)}</li>`).join('')}
                      </ul>
                    </div>
                  </div>
                ` : '<div class="notice-banner ok" style="margin-bottom:12px;"><div>No user-defined thresholds exceeded for this session check.</div></div>'}

                <div class="actions">
                  <button type="button" class="btn-sm primary" id="aml-copy">Copy Zero-PII Summary</button>
                  <button type="button" class="btn-sm" id="aml-reset">Reset Session</button>
                </div>
              </div>
            `}

            <div class="source-box">
              <strong>Compliance Disclaimer:</strong> ${esc(AML_DISCLAIMER)}
            </div>
          </div>
        </div>
      `;
    } else {
      tabBody = `
        <div class="card no-print" style="margin-bottom:14px;">
          <div class="grid-2" style="margin-bottom:10px;">
            <div class="field">
              <label for="aml-tpl">Select Blank Dealer-Branded Form Template (4 Official Templates)</label>
              <select id="aml-tpl">
                ${BLANK_FORM_TEMPLATES.map(t => `<option value="${t.id}"${state.templateId === t.id ? ' selected' : ''}>${esc(t.title)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label>Print / Save PDF via Browser</label>
              <div class="actions" style="padding-top:4px;">
                <button type="button" class="btn-sm primary" id="aml-print">Print / Save Blank Form (PDF)</button>
                <button type="button" class="btn-sm" id="aml-clear-dealer">Clear Dealer Header</button>
              </div>
            </div>
          </div>

          <p class="muted" style="font-size:0.82rem;margin:0 0 10px;">Optional: enter <strong>only your own dealer organization header</strong> for printing (never saved to browser storage; all buyer/counterparty fields stay strictly blank).</p>
          <div class="grid-3">
            <div class="field"><label for="aml-dco">Dealer Company Name</label><input id="aml-dco" data-dealer="companyName" type="text" value="${esc(state.dealer.companyName)}" placeholder="Optional dealer letterhead" /></div>
            <div class="field"><label for="aml-daddr">Dealer Business Address</label><input id="aml-daddr" data-dealer="businessAddress" type="text" value="${esc(state.dealer.businessAddress)}" placeholder="Optional" /></div>
            <div class="field"><label for="aml-dcon">Dealer Phone / Email</label><input id="aml-dcon" data-dealer="phoneEmail" type="text" value="${esc(state.dealer.phoneEmail)}" placeholder="Optional" /></div>
          </div>
          <div class="grid-3" style="margin-top:8px;">
            <div class="field"><label for="aml-dmem">Trade Membership / Bourse</label><input id="aml-dmem" data-dealer="tradeMembership" type="text" value="${esc(state.dealer.tradeMembership)}" placeholder="e.g. DDC / WFDB / JVC" /></div>
            <div class="field"><label for="aml-doff">Compliance Officer</label><input id="aml-doff" data-dealer="complianceOfficerName" type="text" value="${esc(state.dealer.complianceOfficerName)}" placeholder="Optional" /></div>
            <div class="field"><label for="aml-darb">Arbitration Clause (B2B Form)</label><input id="aml-darb" data-dealer="arbitrationClause" type="text" value="${esc(state.dealer.arbitrationClause)}" placeholder="Optional dealer clause" /></div>
          </div>
        </div>

        <article class="aml-print-sheet" id="aml-print-sheet">
          <div class="aml-print-head">
            <div class="aml-print-co">${esc(blankDoc.header.companyName)}</div>
            <div>${esc(blankDoc.header.address)}</div>
            <div>Contact: ${esc(blankDoc.header.contact)}</div>
            ${blankDoc.header.membership ? `<div>Trade Association / Bourse Membership: ${esc(blankDoc.header.membership)}</div>` : ''}
            ${blankDoc.header.officer ? `<div>Designated Compliance Officer: ${esc(blankDoc.header.officer)}</div>` : ''}
          </div>
          <h3 class="aml-print-title">${esc(blankDoc.template.title)}</h3>
          <div class="aml-print-banner">${esc(blankDoc.banner)}</div>
          ${blankDoc.sections.map(sec => `
            <div class="aml-print-sec">
              <h4>${esc(sec.heading)}</h4>
              ${sec.lines.map(ln => `<div class="aml-print-line">${esc(ln)}</div>`).join('')}
            </div>
          `).join('')}
          <div class="aml-print-foot">${esc(blankDoc.footer)}</div>
        </article>
      `;
    }

    container.innerHTML = `
      <div class="tool-header no-print">
        <div>
          <span class="eyebrow">Laboratories &middot; AML / KYC Dealer Compliance</span>
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <h2 style="margin:0;">AML / KYC Threshold Checker &amp; Blank Forms</h2>
            <span class="badge ok">Lite / Zero-PII / No Save</span>
          </div>
          <p>Client-side split-tender &amp; rolling-window threshold checker (100% user-defined limits) plus 4 printable blank dealer compliance checklists. Zero buyer PII fields and zero browser persistence.</p>
        </div>
      </div>

      <div class="notice-banner warn no-print" style="margin-bottom:14px;">
        <div>
          <strong>Zero-PII &amp; No-Save Web Scope:</strong> Never enter buyer names, SSNs, emails, or ID numbers here. Immutable SQLite v4 compliance snapshots, hard-lock scenario checklists, native PDF generation, and Android API 33+ sensitive-clipboard handling live in <a href="../#downloads" target="_blank" rel="noopener noreferrer">MineralAtlas Android Full Edition &nearr;</a>.
        </div>
      </div>

      <div class="actions no-print" style="margin-bottom:14px;">
        <button type="button" class="btn-sm${state.tab === 'threshold' ? ' primary' : ''}" data-tab="threshold">Rolling-Window &amp; Split-Tender Checker</button>
        <button type="button" class="btn-sm${state.tab === 'forms' ? ' primary' : ''}" data-tab="forms">Printable Blank Forms (4 Templates)</button>
      </div>

      ${tabBody}
    `;

    container.querySelectorAll('[data-tab]').forEach(btn => {
      btn.addEventListener('click', () => { state.tab = btn.dataset.tab; render(); });
    });
    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => { state = clonePreset(AML_PRESETS[Number(btn.dataset.preset)]); render(); });
    });

    container.querySelector('#aml-cur')?.addEventListener('change', e => { state.currency = e.target.value; render(); });
    container.querySelector('#aml-prof')?.addEventListener('change', e => { state.profileId = e.target.value; render(); });
    container.querySelector('#aml-asof')?.addEventListener('input', e => { state.asOfDateIso = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });
    container.querySelector('#aml-overall')?.addEventListener('input', e => { state.overallThreshold = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });
    container.querySelector('#aml-roll-toggle')?.addEventListener('click', () => { state.rollingEnabled = !state.rollingEnabled; render(); });
    container.querySelector('#aml-rdays')?.addEventListener('input', e => { state.rollingDays = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });
    container.querySelector('#aml-rthr')?.addEventListener('input', e => { state.rollingThreshold = e.target.value; render({ id: e.target.id, pos: e.target.selectionStart }); });

    container.querySelector('#aml-add-leg')?.addEventListener('click', () => {
      state.tenderLegs.push({ rail: 'BANK_WIRE_NAMED_PARTY', amount: '5000.00', railThreshold: '' });
      render();
    });
    container.querySelectorAll('[data-leg-rail]').forEach(sel => {
      sel.addEventListener('change', e => { state.tenderLegs[Number(sel.dataset.legRail)].rail = e.target.value; render(); });
    });
    container.querySelectorAll('[data-leg]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.tenderLegs[Number(inp.dataset.leg)][inp.dataset.k] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-del-leg]').forEach(btn => {
      btn.addEventListener('click', () => { state.tenderLegs.splice(Number(btn.dataset.delLeg), 1); render(); });
    });

    container.querySelector('#aml-add-prior')?.addEventListener('click', () => {
      state.priorEvents.push({ dateIso: state.asOfDateIso, amount: '5000.00' });
      render();
    });
    container.querySelectorAll('[data-prior]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.priorEvents[Number(inp.dataset.prior)][inp.dataset.k] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-del-prior]').forEach(btn => {
      btn.addEventListener('click', () => { state.priorEvents.splice(Number(btn.dataset.delPrior), 1); render(); });
    });

    container.querySelector('#aml-copy')?.addEventListener('click', () => {
      if (evalOut.ok) {
        ctx.copyText(
          formatAmlThresholdCopySummary(evalOut.res, evalOut.tenderLegs, evalOut.overallThrMinor, evalOut.rollingWindow),
          'Copied zero-PII threshold summary'
        );
      }
    });
    container.querySelector('#aml-reset')?.addEventListener('click', () => {
      state = clonePreset(AML_PRESETS[0]);
      render();
    });

    container.querySelector('#aml-tpl')?.addEventListener('change', e => { state.templateId = e.target.value; render(); });
    container.querySelectorAll('[data-dealer]').forEach(inp => {
      inp.addEventListener('input', e => {
        state.dealer[inp.dataset.dealer] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelector('#aml-clear-dealer')?.addEventListener('click', () => {
      state.dealer = { companyName: '', businessAddress: '', phoneEmail: '', tradeMembership: '', complianceOfficerName: '', arbitrationClause: '' };
      render();
    });
    container.querySelector('#aml-print')?.addEventListener('click', () => {
      window.print();
    });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  render();
  return () => {};
}
