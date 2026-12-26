/**
 * MineralAtlas Web — Trade Credit & Counterparty Risk Engine (Scoped Lite, Pure JS, zero DOM)
 *
 * Exact stateless BigInt minor-unit port of Android cycle2/TradeCreditEngine.kt:
 * - Checked BigInt integer arithmetic (zero floating-point drift)
 * - Unknown credit limits, principals, and due dates preserved as null (NEVER coerced to 0)
 * - Historically accurate as-of exposure (filters exposures by issuedDate <= asOf, payments/conversions <= asOf)
 * - Atomic full or partial memo-to-invoice conversion what-if simulation without double-counting exposure
 * - Exact 6-bucket aging classification & 5-tier OperationalRiskBand evaluation
 * - Strictly separate per-currency totals
 * - STRICTLY in-memory session-only: zero localStorage/IndexedDB persistence.
 */

import {
  CURRENCIES,
  currencySpec,
  parseMajorToMinor,
  formatMinor,
  divideBigIntRounded,
} from './brokerage-contract-engine.js';

export { CURRENCIES, currencySpec, parseMajorToMinor, formatMinor };

export const TRADE_CREDIT_DISCLAIMER =
  'Internal operational credit & exposure tracking only — NOT a credit bureau rating, ' +
  'underwriting approval, collection notice, or financial/legal advice.';

export const CREDIT_HOLD_STATUSES = [
  { id: 'ACTIVE', label: 'Active' },
  { id: 'REVIEW', label: 'Review' },
  { id: 'HOLD', label: 'Manual Hold' },
];

export const EXPOSURE_KINDS = [
  { id: 'INVOICE', label: 'Invoice' },
  { id: 'MEMO', label: 'Memo' },
];

export const EXPOSURE_STATUSES = [
  { id: 'OPEN', label: 'Open (Invoice)', terminal: false },
  { id: 'PARTIAL', label: 'Partial Payment', terminal: false },
  { id: 'PAID', label: 'Paid', terminal: true },
  { id: 'MEMO_OPEN', label: 'Memo Open', terminal: false },
  { id: 'MEMO_PARTIALLY_CONVERTED', label: 'Memo Partially Converted', terminal: false },
  { id: 'CONVERTED_TO_INVOICE', label: 'Converted to Invoice', terminal: true },
  { id: 'CLOSED_RETURNED', label: 'Closed / Returned', terminal: true },
  { id: 'DISPUTED', label: 'Disputed', terminal: false },
  { id: 'WRITTEN_OFF', label: 'Written Off', terminal: true },
];

export const AGING_BUCKETS = [
  { id: 'CURRENT', label: 'Current (Not Past Due)' },
  { id: 'DAYS_1_30', label: '1\u201330 Days Past Due' },
  { id: 'DAYS_31_60', label: '31\u201360 Days Past Due' },
  { id: 'DAYS_61_90', label: '61\u201390 Days Past Due' },
  { id: 'DAYS_90_PLUS', label: '90+ Days Past Due' },
  { id: 'UNKNOWN_DUE_DATE', label: 'Unknown Due Date (Manual Review)' },
];

export const RISK_BANDS = {
  LOW: { id: 'LOW', label: 'Low Operational Exposure', tone: 'ok' },
  MODERATE: { id: 'MODERATE', label: 'Moderate Exposure \u2014 Monitor', tone: '' },
  ELEVATED: { id: 'ELEVATED', label: 'Elevated Exposure \u2014 Review Required', tone: 'warn' },
  INCOMPLETE_DATA: { id: 'INCOMPLETE_DATA', label: 'Incomplete Data \u2014 Manual Review Required', tone: 'warn' },
  HOLD_RECOMMENDED: { id: 'HOLD_RECOMMENDED', label: 'Hold Recommended \u2014 Limit / Past-Due / Dispute', tone: 'err' },
};

export const TRADE_CREDIT_PRESETS = [
  {
    label: 'Active Trade Account ($100k Limit, 62% Utilized)',
    asOfDateIso: '2026-06-15',
    profile: { partyId: 'PTY-NY-01', partyLabel: 'Trade Counterparty A', currency: 'USD', creditLimit: '100000.00', paymentTermsDays: '30', holdStatus: 'ACTIVE' },
    proposedAdditional: '12000.00',
    exposures: [
      { id: 'INV-101', kind: 'INVOICE', status: 'OPEN', principal: '35000.00', paid: '0.00', converted: '0.00', issuedDateIso: '2026-05-25', dueDateIso: '2026-06-24' },
      { id: 'MEM-204', kind: 'MEMO', status: 'MEMO_OPEN', principal: '15000.00', paid: '0.00', converted: '0.00', issuedDateIso: '2026-06-05', dueDateIso: '2026-07-05' },
    ],
  },
  {
    label: 'Over-Limit + 65 DPD Hold Recommended',
    asOfDateIso: '2026-06-15',
    profile: { partyId: 'PTY-ANT-02', partyLabel: 'Trade Counterparty B', currency: 'USD', creditLimit: '75000.00', paymentTermsDays: '30', holdStatus: 'ACTIVE' },
    proposedAdditional: '25000.00',
    exposures: [
      { id: 'INV-088', kind: 'INVOICE', status: 'PARTIAL', principal: '60000.00', paid: '10000.00', converted: '0.00', issuedDateIso: '2026-03-12', dueDateIso: '2026-04-11' },
      { id: 'INV-112', kind: 'INVOICE', status: 'OPEN', principal: '18000.00', paid: '0.00', converted: '0.00', issuedDateIso: '2026-05-01', dueDateIso: '2026-05-31' },
    ],
  },
  {
    label: 'Partial Memo-to-Invoice (Zero Double-Count)',
    asOfDateIso: '2026-06-15',
    profile: { partyId: 'PTY-GVA-03', partyLabel: 'Memo Counterparty C', currency: 'EUR', creditLimit: '80000.00', paymentTermsDays: '45', holdStatus: 'ACTIVE' },
    proposedAdditional: '0.00',
    exposures: [
      { id: 'MEM-500', kind: 'MEMO', status: 'MEMO_PARTIALLY_CONVERTED', principal: '50000.00', paid: '0.00', converted: '20000.00', issuedDateIso: '2026-05-15', dueDateIso: '2026-06-29' },
      { id: 'INV-500A', kind: 'INVOICE', status: 'OPEN', principal: '20000.00', paid: '0.00', converted: '0.00', issuedDateIso: '2026-06-01', dueDateIso: '2026-07-16', sourceMemoId: 'MEM-500' },
    ],
  },
  {
    label: 'Unknown Limit & Due Date',
    asOfDateIso: '2026-06-15',
    profile: { partyId: 'PTY-NEW-04', partyLabel: 'Unrated Counterparty D', currency: 'USD', creditLimit: '', paymentTermsDays: '', holdStatus: 'ACTIVE' },
    proposedAdditional: '10000.00',
    exposures: [
      { id: 'MEM-701', kind: 'MEMO', status: 'MEMO_OPEN', principal: '22500.00', paid: '0.00', converted: '0.00', issuedDateIso: '2026-06-01', dueDateIso: '' },
    ],
  },
];

const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

export function parseIsoDateUtc(iso) {
  const s = String(iso ?? '').trim();
  if (!ISO_DATE_RE.test(s)) throw new Error(`Invalid ISO date (expected YYYY-MM-DD): "${iso}"`);
  const [y, m, d] = s.split('-').map(Number);
  const dt = Date.UTC(y, m - 1, d);
  const check = new Date(dt);
  if (check.getUTCFullYear() !== y || check.getUTCMonth() !== m - 1 || check.getUTCDate() !== d) {
    throw new Error(`Invalid calendar date: "${iso}"`);
  }
  return dt;
}

export function daysBetweenIso(fromIso, toIso) {
  const a = parseIsoDateUtc(fromIso);
  const b = parseIsoDateUtc(toIso);
  return Math.round((b - a) / 86400000);
}

export function classifyAging(dueDateIso, asOfDateIso) {
  if (!String(dueDateIso ?? '').trim()) {
    return { bucket: 'UNKNOWN_DUE_DATE', daysPastDue: 0 };
  }
  const diff = daysBetweenIso(dueDateIso, asOfDateIso);
  const daysPastDue = diff > 0 ? diff : 0;
  let bucket = 'CURRENT';
  if (daysPastDue === 0) bucket = 'CURRENT';
  else if (daysPastDue <= 30) bucket = 'DAYS_1_30';
  else if (daysPastDue <= 60) bucket = 'DAYS_31_60';
  else if (daysPastDue <= 90) bucket = 'DAYS_61_90';
  else bucket = 'DAYS_90_PLUS';
  return { bucket, daysPastDue };
}

export function outstandingAsOf(exposure, asOfDateIso) {
  const asOfMs = parseIsoDateUtc(asOfDateIso);
  const issuedMs = parseIsoDateUtc(exposure.issuedDateIso);
  if (issuedMs > asOfMs) return 0n;
  if (exposure.status === 'CLOSED_RETURNED' || exposure.status === 'WRITTEN_OFF') return 0n;
  if (exposure.principalMinor == null) return null; // UNKNOWN preserved!

  const paidMinor = Array.isArray(exposure.payments)
    ? exposure.payments.reduce((acc, p) => (parseIsoDateUtc(p.paidDateIso) <= asOfMs ? acc + BigInt(p.amountMinor) : acc), 0n)
    : BigInt(exposure.paidMinor || 0n);

  const convMinor = Array.isArray(exposure.conversions)
    ? exposure.conversions.reduce((acc, c) => (parseIsoDateUtc(c.convertedDateIso) <= asOfMs ? acc + BigInt(c.convertedMinor) : acc), 0n)
    : BigInt(exposure.convertedMinor || 0n);

  const settled = paidMinor + convMinor;
  if (settled > BigInt(exposure.principalMinor)) {
    throw new Error(`Exposure ${exposure.id}: payments + conversions exceed principal.`);
  }
  return BigInt(exposure.principalMinor) - settled;
}

/**
 * Atomic partial or full memo-to-invoice conversion without double-counting exposure.
 */
export function simulateMemoToInvoiceConversion(memo, {
  invoiceId,
  issuedDateIso,
  dueDateIso = null,
  convertPrincipalMinor = null,
} = {}) {
  if (memo.kind !== 'MEMO') throw new Error(`Exposure ${memo.id} is not a MEMO.`);
  if (memo.status !== 'MEMO_OPEN' && memo.status !== 'MEMO_PARTIALLY_CONVERTED') {
    throw new Error(`Only open/partially-converted memos can convert (status: ${memo.status}).`);
  }
  if (memo.principalMinor == null) throw new Error('Cannot convert memo with unknown principal.');
  const alreadyConv = BigInt(memo.convertedMinor || 0n);
  const remaining = BigInt(memo.principalMinor) - alreadyConv;
  const amt = convertPrincipalMinor == null ? remaining : BigInt(convertPrincipalMinor);
  if (amt <= 0n || amt > remaining) {
    throw new Error(`Conversion amount must be between 1 and remaining memo balance (${remaining}).`);
  }
  parseIsoDateUtc(issuedDateIso);
  if (dueDateIso) {
    if (parseIsoDateUtc(dueDateIso) < parseIsoDateUtc(issuedDateIso)) {
      throw new Error('Invoice due date cannot precede issued date.');
    }
  }
  const nextConv = alreadyConv + amt;
  const updatedMemo = {
    ...memo,
    convertedMinor: nextConv,
    status: nextConv === BigInt(memo.principalMinor) ? 'CONVERTED_TO_INVOICE' : 'MEMO_PARTIALLY_CONVERTED',
  };
  const createdInvoice = {
    id: invoiceId || `${memo.id}-INV`,
    kind: 'INVOICE',
    sourceMemoId: memo.id,
    principalMinor: amt,
    paidMinor: 0n,
    convertedMinor: 0n,
    currency: memo.currency,
    issuedDateIso,
    dueDateIso: dueDateIso || null,
    status: 'OPEN',
  };
  return { updatedMemo, createdInvoice };
}

export function evaluatePartyExposure({
  profile,
  exposures = [],
  asOfDateIso,
  proposedAdditionalMinor = 0n,
} = {}) {
  parseIsoDateUtc(asOfDateIso);
  const currency = typeof profile.currency === 'string' ? currencySpec(profile.currency) : profile.currency;
  const proposed = BigInt(proposedAdditionalMinor || 0n);
  if (proposed < 0n) throw new Error('Proposed additional exposure must be non-negative.');

  const agingTotalsMinor = {};
  for (const b of AGING_BUCKETS) agingTotalsMinor[b.id] = 0n;

  let totalKnownOutstandingMinor = 0n;
  let maxDaysPastDue = 0;
  let disputedOutstandingMinor = 0n;
  let unknownPrincipalCount = 0;
  let unknownDueDateCount = 0;

  const evaluatedRows = [];
  for (const e of exposures) {
    if (e.currency && e.currency !== currency.code) {
      throw new Error(`Mixed currency exposure (${e.currency} vs ${currency.code}) must be evaluated separately.`);
    }
    if (e.dueDateIso && parseIsoDateUtc(e.dueDateIso) < parseIsoDateUtc(e.issuedDateIso)) {
      throw new Error(`Exposure ${e.id}: due date cannot precede issued date.`);
    }
    if (e.status === 'PAID') {
      if (e.principalMinor == null || BigInt(e.paidMinor || 0n) !== BigInt(e.principalMinor)) {
        throw new Error(`Exposure ${e.id}: cannot have status PAID unless paid equals principal.`);
      }
    }
    const rem = outstandingAsOf(e, asOfDateIso);
    let agingInfo = { bucket: 'CURRENT', daysPastDue: 0 };
    if (rem === null) {
      unknownPrincipalCount++;
      if (!e.dueDateIso) unknownDueDateCount++;
      agingInfo = { bucket: 'UNKNOWN_DUE_DATE', daysPastDue: 0 };
    } else if (rem > 0n) {
      totalKnownOutstandingMinor += rem;
      agingInfo = classifyAging(e.dueDateIso, asOfDateIso);
      if (agingInfo.bucket === 'UNKNOWN_DUE_DATE') unknownDueDateCount++;
      agingTotalsMinor[agingInfo.bucket] += rem;
      if (agingInfo.daysPastDue > maxDaysPastDue) maxDaysPastDue = agingInfo.daysPastDue;
      if (e.status === 'DISPUTED') disputedOutstandingMinor += rem;
    }
    evaluatedRows.push({
      ...e,
      outstandingMinor: rem,
      agingBucket: agingInfo.bucket,
      daysPastDue: agingInfo.daysPastDue,
    });
  }

  const projectedKnownMinor = totalKnownOutstandingMinor + proposed;
  const limit = profile.creditLimitMinor == null ? null : BigInt(profile.creditLimitMinor);
  let availableCreditMinor = null;
  let overLimitMinor = null;
  let utilizationBp = null;

  if (limit !== null) {
    availableCreditMinor = projectedKnownMinor >= limit ? 0n : (limit - projectedKnownMinor);
    overLimitMinor = projectedKnownMinor > limit ? (projectedKnownMinor - limit) : 0n;
    utilizationBp = limit === 0n ? null : Number(divideBigIntRounded(projectedKnownMinor * 10000n, limit, 'HALF_UP'));
  }

  const advisoryReasons = [];
  if (profile.holdStatus === 'HOLD') advisoryReasons.push('Manual credit HOLD active on counterparty profile.');
  if (limit === null) advisoryReasons.push('Credit limit is UNKNOWN (not assumed zero); manual underwriting review required.');
  if (unknownPrincipalCount > 0) advisoryReasons.push(`${unknownPrincipalCount} active exposure(s) have UNKNOWN principal; totals reflect known balances only.`);
  if (unknownDueDateCount > 0) advisoryReasons.push(`${unknownDueDateCount} active exposure(s) have UNKNOWN due date.`);
  if (overLimitMinor !== null && overLimitMinor > 0n) advisoryReasons.push(`Projected exposure exceeds limit by ${formatMinor(overLimitMinor, currency)}.`);
  if (disputedOutstandingMinor > 0n) advisoryReasons.push(`Disputed balance outstanding: ${formatMinor(disputedOutstandingMinor, currency)}.`);
  if (maxDaysPastDue > 60) advisoryReasons.push(`Severe delinquency: ${maxDaysPastDue} days past due.`);
  else if (maxDaysPastDue > 30) advisoryReasons.push(`Past-due balance: ${maxDaysPastDue} days past due.`);
  else if (maxDaysPastDue > 0) advisoryReasons.push(`Balance is ${maxDaysPastDue} days past due (1\u201330 bucket).`);
  if (utilizationBp !== null && utilizationBp >= 8000 && (overLimitMinor === null || overLimitMinor === 0n)) {
    advisoryReasons.push(`High utilization (${(utilizationBp / 100).toFixed(2)}%).`);
  }

  let riskBandId = 'LOW';
  if (profile.holdStatus === 'HOLD' || (overLimitMinor !== null && overLimitMinor > 0n) || maxDaysPastDue > 60 || disputedOutstandingMinor > 0n) {
    riskBandId = 'HOLD_RECOMMENDED';
  } else if (limit === null || unknownPrincipalCount > 0) {
    riskBandId = 'INCOMPLETE_DATA';
  } else if (profile.holdStatus === 'REVIEW' || maxDaysPastDue > 30 || (utilizationBp !== null && utilizationBp >= 8000)) {
    riskBandId = 'ELEVATED';
  } else if (maxDaysPastDue > 0 || (utilizationBp !== null && utilizationBp >= 5000)) {
    riskBandId = 'MODERATE';
  }

  return {
    partyId: profile.partyId || 'SESSION',
    partyLabel: profile.partyLabel || 'Counterparty',
    currency,
    asOfDateIso,
    creditLimitMinor: limit,
    totalKnownOutstandingMinor,
    proposedAdditionalMinor: proposed,
    projectedKnownMinor,
    availableCreditMinor,
    overLimitMinor,
    utilizationBp,
    agingTotalsMinor,
    maxDaysPastDue,
    disputedOutstandingMinor,
    unknownPrincipalCount,
    unknownDueDateCount,
    riskBand: RISK_BANDS[riskBandId],
    advisoryReasons,
    rows: evaluatedRows,
    disclaimer: TRADE_CREDIT_DISCLAIMER,
  };
}

export function formatTradeCreditCopySummary(res) {
  const lines = [
    `MINERALATLAS WEB (LITE / SESSION-ONLY) \u2014 TRADE CREDIT & EXPOSURE CHECK`,
    `Counterparty: ${res.partyLabel} (${res.partyId}) | As-Of: ${res.asOfDateIso} | Currency: ${res.currency.code}`,
    `Risk Band: ${res.riskBand.label}`,
    `Credit Limit: ${res.creditLimitMinor != null ? formatMinor(res.creditLimitMinor, res.currency) : 'UNKNOWN'}`,
    `Known Outstanding: ${formatMinor(res.totalKnownOutstandingMinor, res.currency)} | Proposed Order: ${formatMinor(res.proposedAdditionalMinor, res.currency)}`,
    `Projected Exposure: ${formatMinor(res.projectedKnownMinor, res.currency)}${res.utilizationBp != null ? ` (${(res.utilizationBp / 100).toFixed(2)}% utilization)` : ''}`,
    `Available Credit: ${res.availableCreditMinor != null ? formatMinor(res.availableCreditMinor, res.currency) : 'UNKNOWN'} | Over Limit: ${res.overLimitMinor != null ? formatMinor(res.overLimitMinor, res.currency) : 'UNKNOWN'}`,
    `Max Days Past Due: ${res.maxDaysPastDue} d`,
  ];
  if (res.advisoryReasons.length) {
    lines.push('', 'Advisory Findings:');
    for (const r of res.advisoryReasons) lines.push(`  \u2022 ${r}`);
  }
  lines.push('', TRADE_CREDIT_DISCLAIMER);
  return lines.join('\n');
}
