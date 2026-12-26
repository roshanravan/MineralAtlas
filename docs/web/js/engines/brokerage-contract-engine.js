/**
 * MineralAtlas Web — Brokerage & Trade Contract Calculator Engine (Scoped / Lite, Pure JS, zero DOM)
 *
 * Exact stateless BigInt minor-unit port of Android cycle2/BrokerageContractEngine.kt:
 * - Checked BigInt integer arithmetic (zero floating-point penny drift)
 * - Explicit ISO-4217 currency precision (USD/EUR/GBP/CHF=2, JPY=0, BHD/KWD=3)
 * - Flat, Progressive (marginal slices), and Whole-Amount (cliff bracket) commission schedules
 * - HALF_UP, HALF_EVEN (banker's), and FLOOR rounding modes
 * - Deterministic Largest-Remainder (Hamilton) multi-broker split allocation
 *   (sum(payouts) === totalCommissionMinor ALWAYS when splits sum to 10,000 bp)
 * - Signed seller net proceeds (never silently clamped to 0; explicit deficit flag)
 * - Stateless Web Lite scope: no SQLite v4 settlement persistence or revision ledger.
 */

export const NON_LEGAL_DISCLAIMER =
  'OPERATIONAL WORKSHEET ONLY — NOT a legally binding brokerage agreement, purchase contract, ' +
  'escrow instruction, or legal advice. Have qualified legal counsel draft and review binding contracts for your jurisdiction.';

export const CURRENCIES = [
  { code: 'USD', minorDigits: 2, label: 'USD (2 decimals)' },
  { code: 'EUR', minorDigits: 2, label: 'EUR (2 decimals)' },
  { code: 'GBP', minorDigits: 2, label: 'GBP (2 decimals)' },
  { code: 'CHF', minorDigits: 2, label: 'CHF (2 decimals)' },
  { code: 'JPY', minorDigits: 0, label: 'JPY (0 decimals)' },
  { code: 'BHD', minorDigits: 3, label: 'BHD (3 decimals)' },
  { code: 'KWD', minorDigits: 3, label: 'KWD (3 decimals)' },
];

export const DEAL_TYPES = [
  { id: 'BROKERAGE_MANDATE', label: 'Brokerage Mandate (Draft)' },
  { id: 'PURCHASE_MEMO', label: 'Purchase Deal Memo (Draft)' },
  { id: 'SALE_AGREEMENT_DRAFT', label: 'Sale Terms Summary (Draft)' },
  { id: 'JOINT_VENTURE_MEMO', label: 'Joint-Venture Split Memo (Draft)' },
];

export const COMMISSION_PAYERS = [
  { id: 'SELLER', label: 'Seller Pays' },
  { id: 'BUYER', label: 'Buyer Pays' },
  { id: 'SPLIT', label: 'Split 50/50' },
];

export const ROUNDING_MODES = [
  { id: 'HALF_UP', label: 'Half Up (standard commercial)' },
  { id: 'HALF_EVEN', label: 'Half Even (banker\u2019s rounding)' },
  { id: 'FLOOR', label: 'Floor (truncate fractional minor unit)' },
];

export const SCHEDULE_TYPES = [
  { id: 'FLAT', label: 'Flat Rate (%)' },
  { id: 'PROGRESSIVE', label: 'Progressive (Marginal Slices)' },
  { id: 'WHOLE_AMOUNT', label: 'Whole-Amount (Cliff Bracket)' },
];

export const BROKERAGE_PRESETS = [
  {
    label: '$250k Progressive Mandate (5%/3%/2%)',
    dealType: 'BROKERAGE_MANDATE',
    itemTitle: '4.12 ct Unheated Burmese Ruby Ring',
    currency: 'USD',
    gross: '250000.00',
    sellerExpenses: '1250.00',
    buyerExpenses: '0.00',
    payer: 'SELLER',
    rounding: 'HALF_UP',
    scheduleType: 'PROGRESSIVE',
    flatPct: '5.00',
    brackets: [
      { upTo: '50000', pct: '5.00' },
      { upTo: '150000', pct: '3.00' },
      { upTo: '', pct: '2.00' },
    ],
    splits: [
      { id: 'BRK-LEAD', label: 'Lead Broker', pct: '50.00' },
      { id: 'BRK-CO1', label: 'Co-Broker A', pct: '30.00' },
      { id: 'BRK-CO2', label: 'Introducer B', pct: '20.00' },
    ],
  },
  {
    label: '2-Cent Audit Split (30/30/30/10%)',
    dealType: 'BROKERAGE_MANDATE',
    itemTitle: 'Exact Penny Reconciliation Audit Case',
    currency: 'USD',
    gross: '0.20',
    sellerExpenses: '0.00',
    buyerExpenses: '0.00',
    payer: 'SELLER',
    rounding: 'HALF_UP',
    scheduleType: 'FLAT',
    flatPct: '10.00',
    brackets: [{ upTo: '', pct: '10.00' }],
    splits: [
      { id: 'B1', label: 'Broker 1', pct: '30.00' },
      { id: 'B2', label: 'Broker 2', pct: '30.00' },
      { id: 'B3', label: 'Broker 3', pct: '30.00' },
      { id: 'B4', label: 'Broker 4', pct: '10.00' },
    ],
  },
  {
    label: '€120k Whole-Amount Cliff (Split 50/50)',
    dealType: 'SALE_AGREEMENT_DRAFT',
    itemTitle: '3.05 ct D/IF Emerald-Cut Diamond',
    currency: 'EUR',
    gross: '120000.00',
    sellerExpenses: '450.00',
    buyerExpenses: '350.00',
    payer: 'SPLIT',
    rounding: 'HALF_EVEN',
    scheduleType: 'WHOLE_AMOUNT',
    flatPct: '4.00',
    brackets: [
      { upTo: '50000', pct: '5.00' },
      { upTo: '100000', pct: '4.00' },
      { upTo: '', pct: '3.25' },
    ],
    splits: [
      { id: 'DESK-A', label: 'Antwerp Desk', pct: '60.00' },
      { id: 'DESK-B', label: 'NY Counterparty Desk', pct: '40.00' },
    ],
  },
  {
    label: 'Seller Deficit Check (Expenses > Gross)',
    dealType: 'PURCHASE_MEMO',
    itemTitle: 'Low-Value Parcel w/ Lab & Shipping Costs',
    currency: 'USD',
    gross: '500.00',
    sellerExpenses: '520.00',
    buyerExpenses: '0.00',
    payer: 'SELLER',
    rounding: 'HALF_UP',
    scheduleType: 'FLAT',
    flatPct: '5.00',
    brackets: [{ upTo: '', pct: '5.00' }],
    splits: [{ id: 'BRK-1', label: 'House Broker', pct: '100.00' }],
  },
];

export function currencySpec(code) {
  const up = String(code || 'USD').trim().toUpperCase();
  const found = CURRENCIES.find(c => c.code === up);
  if (found) return found;
  if (/^[A-Z]{3}$/.test(up)) return { code: up, minorDigits: 2, label: `${up} (2 decimals)` };
  throw new Error(`Invalid ISO-4217 currency code: ${code}`);
}

export function parseMajorToMinor(text, minorDigits = 2) {
  const s = String(text ?? '').trim().replace(/,/g, '');
  if (!s) return 0n;
  if (!/^\d+(?:\.\d+)?$/.test(s)) {
    throw new Error(`Invalid non-negative monetary amount: "${text}"`);
  }
  const [whole, frac = ''] = s.split('.');
  if (frac.length > minorDigits) {
    throw new Error(`Too many decimal places for ${minorDigits}-decimal currency: "${text}"`);
  }
  const padded = frac.padEnd(minorDigits, '0');
  return BigInt(whole + padded);
}

export function parsePercentToBp(text) {
  const s = String(text ?? '').trim();
  if (!s || !/^\d+(?:\.\d+)?$/.test(s)) {
    throw new Error(`Invalid percentage value: "${text}"`);
  }
  const [whole, frac = ''] = s.split('.');
  if (frac.length > 2) {
    throw new Error(`Percentage supports up to 2 decimal places (basis points): "${text}"`);
  }
  const bp = Number(whole) * 100 + Number(frac.padEnd(2, '0'));
  if (!Number.isInteger(bp) || bp < 0 || bp > 10000) {
    throw new Error(`Percentage must be between 0.00% and 100.00% (got "${text}")`);
  }
  return bp;
}

export function formatMinor(amountMinor, currency) {
  const spec = typeof currency === 'string' ? currencySpec(currency) : currency;
  const val = BigInt(amountMinor);
  const neg = val < 0n;
  const abs = neg ? -val : val;
  const d = spec.minorDigits;
  if (d === 0) return `${neg ? '-' : ''}${spec.code} ${abs.toString()}`;
  const str = abs.toString().padStart(d + 1, '0');
  const whole = str.slice(0, str.length - d);
  const frac = str.slice(str.length - d);
  // Insert thousands separators for readability
  const grouped = whole.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  return `${neg ? '-' : ''}${spec.code} ${grouped}.${frac}`;
}

export function divideBigIntRounded(numerator, denominator, mode = 'HALF_UP') {
  const num = BigInt(numerator);
  const den = BigInt(denominator);
  if (den <= 0n) throw new Error('Denominator must be positive');
  if (num < 0n) throw new Error('Numerator must be non-negative');
  const q = num / den;
  const r = num % den;
  if (r === 0n || mode === 'FLOOR') return q;
  const twiceR = r * 2n;
  if (mode === 'HALF_UP') {
    return twiceR >= den ? q + 1n : q;
  }
  if (mode === 'HALF_EVEN') {
    if (twiceR > den) return q + 1n;
    if (twiceR < den) return q;
    return (q % 2n === 0n) ? q : q + 1n;
  }
  throw new Error(`Unsupported rounding mode: ${mode}`);
}

export function applyBasisPointsExact(amountMinor, rateBp, rounding = 'HALF_UP') {
  const amt = BigInt(amountMinor);
  if (amt < 0n) throw new Error('Amount must be non-negative');
  if (!Number.isInteger(rateBp) || rateBp < 0 || rateBp > 10000) {
    throw new Error(`Basis points out of range: ${rateBp}`);
  }
  return divideBigIntRounded(amt * BigInt(rateBp), 10000n, rounding);
}

export function validateBrackets(brackets) {
  if (!Array.isArray(brackets) || brackets.length === 0) {
    throw new Error('At least one commission bracket is required.');
  }
  let prev = 0n;
  for (let i = 0; i < brackets.length; i++) {
    const b = brackets[i];
    if (!Number.isInteger(b.rateBp) || b.rateBp < 0 || b.rateBp > 10000) {
      throw new Error(`Bracket ${i + 1} rate must be 0..10000 bp.`);
    }
    const cap = b.upToMinorInclusive == null ? null : BigInt(b.upToMinorInclusive);
    if (cap !== null && cap <= 0n) {
      throw new Error(`Bracket ${i + 1} ceiling must be > 0 or unbounded.`);
    }
    if (i < brackets.length - 1) {
      if (cap === null || cap <= prev) {
        throw new Error(`Bracket ${i + 1} must have a finite ceiling strictly greater than the previous bracket.`);
      }
      prev = cap;
    } else if (cap !== null && cap <= prev) {
      throw new Error('Final bracket ceiling must exceed previous ceiling or be unbounded.');
    }
  }
}

export function computeCommissionMinor(grossMinor, schedule, rounding = 'HALF_UP') {
  const gross = BigInt(grossMinor);
  if (gross < 0n) throw new Error('Gross amount must be non-negative.');
  if (schedule.type === 'FLAT') {
    const comm = applyBasisPointsExact(gross, schedule.rateBp, rounding);
    return {
      totalCommissionMinor: comm,
      tierBreakdown: [{ label: `Flat ${(schedule.rateBp / 100).toFixed(2)}%`, sliceMinor: gross, rateBp: schedule.rateBp, commissionMinor: comm }],
    };
  }
  if (schedule.type === 'PROGRESSIVE') {
    validateBrackets(schedule.brackets);
    let remaining = gross;
    let prevCeiling = 0n;
    let totalScaledNumerator = 0n;
    const tierBreakdown = [];
    for (let i = 0; i < schedule.brackets.length; i++) {
      const b = schedule.brackets[i];
      if (remaining <= 0n) break;
      const cap = b.upToMinorInclusive == null ? null : BigInt(b.upToMinorInclusive);
      const width = cap === null ? remaining : (remaining < (cap - prevCeiling) ? remaining : (cap - prevCeiling));
      const scaled = width * BigInt(b.rateBp);
      totalScaledNumerator += scaled;
      tierBreakdown.push({
        label: cap === null ? `Above previous @ ${(b.rateBp / 100).toFixed(2)}%` : `Slice up to ceiling #${i + 1} @ ${(b.rateBp / 100).toFixed(2)}%`,
        sliceMinor: width,
        rateBp: b.rateBp,
        commissionMinor: divideBigIntRounded(scaled, 10000n, rounding),
      });
      remaining -= width;
      if (cap !== null) prevCeiling = cap;
    }
    if (remaining > 0n) {
      throw new Error('Gross amount exceeds finite progressive brackets; leave the top bracket ceiling empty (unbounded).');
    }
    const totalCommissionMinor = divideBigIntRounded(totalScaledNumerator, 10000n, rounding);
    return { totalCommissionMinor, tierBreakdown };
  }
  if (schedule.type === 'WHOLE_AMOUNT') {
    validateBrackets(schedule.brackets);
    const matched = schedule.brackets.find(b => b.upToMinorInclusive == null || gross <= BigInt(b.upToMinorInclusive));
    if (!matched) {
      throw new Error('Gross amount exceeds finite whole-amount brackets; leave the top bracket ceiling empty (unbounded).');
    }
    const comm = applyBasisPointsExact(gross, matched.rateBp, rounding);
    return {
      totalCommissionMinor: comm,
      tierBreakdown: [{ label: `Matched whole-amount tier @ ${(matched.rateBp / 100).toFixed(2)}%`, sliceMinor: gross, rateBp: matched.rateBp, commissionMinor: comm }],
    };
  }
  throw new Error(`Unknown schedule type: ${schedule.type}`);
}

/**
 * Deterministic Largest-Remainder (Hamilton) exact reconciliation.
 * Tie-breaker order: (1) largest exact remainder, (2) largest shareBp, (3) deterministic input index.
 */
export function allocateCommissionLargestRemainder(totalCommissionMinor, splits) {
  const total = BigInt(totalCommissionMinor);
  if (total < 0n) throw new Error('Total commission must be non-negative.');
  if (!Array.isArray(splits) || splits.length === 0) {
    throw new Error('At least one split recipient is required.');
  }
  let sumBp = 0;
  for (const s of splits) {
    if (!Number.isInteger(s.shareBp) || s.shareBp < 1 || s.shareBp > 10000) {
      throw new Error(`Split share must be 1..10000 bp (got ${s.shareBp}).`);
    }
    sumBp += s.shareBp;
  }
  if (sumBp !== 10000) {
    throw new Error(`Complete 10000 bp (100.00%) split allocation required (got ${sumBp} bp).`);
  }

  const rows = splits.map((s, idx) => {
    const num = total * BigInt(s.shareBp);
    return {
      idx,
      share: s,
      floorAmt: num / 10000n,
      remNum: num % 10000n,
    };
  });

  const floorSum = rows.reduce((acc, r) => acc + r.floorAmt, 0n);
  const residual = Number(total - floorSum);
  if (residual < 0 || residual > rows.length) {
    throw new Error(`Unexpected largest-remainder residual: ${residual}`);
  }

  const sorted = [...rows].sort((a, b) => {
    if (b.remNum !== a.remNum) return b.remNum > a.remNum ? 1 : -1;
    if (b.share.shareBp !== a.share.shareBp) return b.share.shareBp - a.share.shareBp;
    return a.idx - b.idx;
  });
  const winners = new Set(sorted.slice(0, residual).map(r => r.idx));

  const payouts = rows.map(r => ({
    recipientPartyId: r.share.recipientPartyId,
    recipientLabel: r.share.recipientLabel,
    shareBp: r.share.shareBp,
    remainderBp: Number(r.remNum),
    receivedResidualUnit: winners.has(r.idx),
    amountMinor: r.floorAmt + (winners.has(r.idx) ? 1n : 0n),
  }));

  const checkSum = payouts.reduce((acc, p) => acc + p.amountMinor, 0n);
  if (checkSum !== total) {
    throw new Error('Internal reconciliation invariant violated.');
  }
  return payouts;
}

export function computeBrokerageDeal({
  dealType = 'BROKERAGE_MANDATE',
  itemTitle = '',
  sellerLabel = 'Seller',
  buyerLabel = 'Buyer',
  currencyCode = 'USD',
  grossMinor = 0n,
  sellerExpensesMinor = 0n,
  buyerExpensesMinor = 0n,
  schedule = { type: 'FLAT', rateBp: 500 },
  commissionPayer = 'SELLER',
  rounding = 'HALF_UP',
  splits = [],
} = {}) {
  const currency = currencySpec(currencyCode);
  const gross = BigInt(grossMinor);
  const sellerExp = BigInt(sellerExpensesMinor);
  const buyerExp = BigInt(buyerExpensesMinor);
  if (gross < 0n || sellerExp < 0n || buyerExp < 0n) {
    throw new Error('Gross price and expenses must be non-negative.');
  }

  const { totalCommissionMinor, tierBreakdown } = computeCommissionMinor(gross, schedule, rounding);
  let sellerCommissionMinor = 0n;
  let buyerCommissionMinor = 0n;
  if (commissionPayer === 'SELLER') {
    sellerCommissionMinor = totalCommissionMinor;
  } else if (commissionPayer === 'BUYER') {
    buyerCommissionMinor = totalCommissionMinor;
  } else if (commissionPayer === 'SPLIT') {
    buyerCommissionMinor = totalCommissionMinor / 2n;
    sellerCommissionMinor = totalCommissionMinor - buyerCommissionMinor;
  } else {
    throw new Error(`Unsupported commission payer: ${commissionPayer}`);
  }

  const sellerNetProceedsMinor = gross - (sellerCommissionMinor + sellerExp);
  const buyerTotalPayableMinor = gross + buyerCommissionMinor + buyerExp;
  const totalSplitBp = splits.reduce((acc, s) => acc + (Number(s.shareBp) || 0), 0);
  if (totalSplitBp > 10000) {
    throw new Error(`Broker splits cannot exceed 100.00% (currently ${(totalSplitBp / 100).toFixed(2)}%).`);
  }
  const allocationComplete = splits.length > 0 && totalSplitBp === 10000;
  const brokerPayouts = allocationComplete
    ? allocateCommissionLargestRemainder(totalCommissionMinor, splits)
    : [];

  return {
    dealType,
    itemTitle,
    sellerLabel,
    buyerLabel,
    currency,
    grossMinor: gross,
    totalCommissionMinor,
    sellerCommissionMinor,
    buyerCommissionMinor,
    sellerExpensesMinor: sellerExp,
    buyerExpensesMinor: buyerExp,
    sellerNetProceedsMinor,
    sellerHasDeficitBalance: sellerNetProceedsMinor < 0n,
    buyerTotalPayableMinor,
    commissionPayer,
    rounding,
    tierBreakdown,
    totalSplitBp,
    allocationComplete,
    brokerPayouts,
    effectiveRatePct: gross > 0n ? Number((totalCommissionMinor * 1000000n) / gross) / 10000 : 0,
    disclaimer: NON_LEGAL_DISCLAIMER,
  };
}

export function renderBrokerageSummary(result, { includeInternalSplits = true } = {}) {
  const dt = DEAL_TYPES.find(d => d.id === result.dealType)?.label || result.dealType;
  const payer = COMMISSION_PAYERS.find(p => p.id === result.commissionPayer)?.label || result.commissionPayer;
  const lines = [
    `MINERALATLAS WEB (SCOPED LITE) \u2014 ${dt.toUpperCase()}`,
    `Item: ${result.itemTitle || 'Unspecified'}`,
    `Seller: ${result.sellerLabel || 'Seller'} | Buyer: ${result.buyerLabel || 'Undisclosed / TBD'}`,
    `Gross Price: ${formatMinor(result.grossMinor, result.currency)}`,
    `Total Commission (${payer}, ${result.effectiveRatePct.toFixed(4)}% eff.): ${formatMinor(result.totalCommissionMinor, result.currency)}`,
    `Seller Expenses: ${formatMinor(result.sellerExpensesMinor, result.currency)} | Buyer Expenses: ${formatMinor(result.buyerExpensesMinor, result.currency)}`,
    `Seller Net Proceeds: ${formatMinor(result.sellerNetProceedsMinor, result.currency)}${result.sellerHasDeficitBalance ? ' [DEFICIT OWED BY SELLER]' : ''}`,
    `Buyer Total Payable: ${formatMinor(result.buyerTotalPayableMinor, result.currency)}`,
  ];
  if (includeInternalSplits && result.brokerPayouts.length) {
    lines.push('');
    lines.push('INTERNAL CO-BROKER SPLIT (LARGEST-REMAINDER EXACT):');
    for (const p of result.brokerPayouts) {
      lines.push(`  \u2022 ${p.recipientLabel} (${(p.shareBp / 100).toFixed(2)}%): ${formatMinor(p.amountMinor, result.currency)}`);
    }
  } else if (!result.allocationComplete) {
    lines.push(`Broker Splits: Incomplete (${(result.totalSplitBp / 100).toFixed(2)}% / 100.00%)`);
  }
  lines.push('');
  lines.push(NON_LEGAL_DISCLAIMER);
  return lines.join('\n');
}
