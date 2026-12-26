/**
 * MineralAtlas Web — AML / KYC Threshold Checker & Printable Blank Forms Engine (Scoped Lite, Pure JS, zero DOM)
 *
 * Exact stateless port of Android cycle2/AmlKycCompanionEngine.kt (split-tender & rolling-window logic)
 * + AmlKycPdfGenerator.kt (all 4 dealer-branded blank compliance form templates):
 * - ZERO hardcoded statutory thresholds (all overall, per-rail, and rolling-window thresholds are user-defined)
 * - STRICT zero-PII enforcement: zero buyer/counterparty PII fields, zero saved snapshots, zero localStorage/IndexedDB
 * - Client-side rolling-window cumulative check over session-only dated entries
 * - All 4 blank organizational forms ready for window.print() / offline pen signature.
 */

import {
  CURRENCIES,
  currencySpec,
  parseMajorToMinor,
  formatMinor,
} from './brokerage-contract-engine.js';
import { parseIsoDateUtc, daysBetweenIso } from './trade-credit-engine.js';

export { CURRENCIES, currencySpec, parseMajorToMinor, formatMinor };

export const AML_DISCLAIMER =
  'OFFLINE ORGANIZATIONAL CHECKLIST ONLY — NOT legal advice, NOT sanctions/PEP screening, ' +
  'NOT regulatory reporting (SAR/STR/Form 8300), and NOT AML/KYC compliance certification. ' +
  'Configure review thresholds and procedures with qualified legal/compliance counsel in your jurisdiction.';

export const TRANSACTION_PROFILES = [
  { id: 'B2B_DOMESTIC', label: 'B2B Domestic', crossBorderDefault: false },
  { id: 'B2B_INTERNATIONAL', label: 'B2B International', crossBorderDefault: true },
  { id: 'RETAIL_DOMESTIC', label: 'Retail Domestic', crossBorderDefault: false },
  { id: 'RETAIL_INTERNATIONAL', label: 'Retail International', crossBorderDefault: true },
];

export const PAYMENT_RAILS = [
  { id: 'BANK_WIRE_NAMED_PARTY', label: 'Bank Wire (Named Counterparty)', elevatedRisk: false },
  { id: 'BANK_CHECK_NAMED_PARTY', label: 'Bank Check (Named Counterparty)', elevatedRisk: false },
  { id: 'CARD_PROCESSOR', label: 'Card / Merchant Processor', elevatedRisk: false },
  { id: 'MEMO_CREDIT', label: 'Memo / Trade Credit', elevatedRisk: false },
  { id: 'CASH_OR_EQUIVALENT', label: 'Cash / Cash Equivalent', elevatedRisk: true },
  { id: 'THIRD_PARTY_PAYER', label: 'Third-Party Payer (Non-Contracting Party)', elevatedRisk: true },
  { id: 'SPLIT_STRUCTURED_PAYMENTS', label: 'Split / Multiple Payments', elevatedRisk: true },
  { id: 'CRYPTO_OR_UNVERIFIED', label: 'Virtual Asset / Unverified Rail', elevatedRisk: true },
];

export const ADVISORY_LABELS = {
  NO_USER_THRESHOLD_CONFIGURED: 'No User Threshold Configured \u2014 Set Internal Review Limits',
  USER_THRESHOLD_MET: 'Total Transaction Meets/Exceeds User Overall Threshold',
  SPLIT_TENDER_MULTI_RAIL: 'Split-Tender Multi-Rail Payment Detected',
  ELEVATED_PAYMENT_RAIL: 'Elevated Cash / Third-Party / Unverified Payment Rail',
  USER_RAIL_THRESHOLD_EXCEEDED: 'Per-Rail User Threshold Exceeded',
  USER_ROLLING_THRESHOLD_EXCEEDED: 'Rolling-Window Cumulative User Threshold Exceeded',
  CROSS_BORDER_REVIEW: 'Cross-Border Transaction Profile \u2014 Enhanced Review Suggested',
};

export const AML_PRESETS = [
  {
    label: 'Split Cash + Wire ($10k / $25k)',
    currency: 'USD',
    profileId: 'RETAIL_DOMESTIC',
    asOfDateIso: '2026-06-15',
    overallThreshold: '25000.00',
    rollingEnabled: true,
    rollingDays: '365',
    rollingThreshold: '50000.00',
    tenderLegs: [
      { rail: 'CASH_OR_EQUIVALENT', amount: '10500.00', railThreshold: '10000.00' },
      { rail: 'BANK_WIRE_NAMED_PARTY', amount: '18000.00', railThreshold: '' },
    ],
    priorEvents: [
      { dateIso: '2026-04-10', amount: '24000.00' },
    ],
  },
  {
    label: 'B2B International Wire (Single Named Party)',
    currency: 'USD',
    profileId: 'B2B_INTERNATIONAL',
    asOfDateIso: '2026-06-15',
    overallThreshold: '50000.00',
    rollingEnabled: false,
    rollingDays: '90',
    rollingThreshold: '',
    tenderLegs: [
      { rail: 'BANK_WIRE_NAMED_PARTY', amount: '42000.00', railThreshold: '' },
    ],
    priorEvents: [],
  },
  {
    label: 'Third-Party Payer Escalation Check',
    currency: 'EUR',
    profileId: 'B2B_DOMESTIC',
    asOfDateIso: '2026-06-15',
    overallThreshold: '20000.00',
    rollingEnabled: true,
    rollingDays: '30',
    rollingThreshold: '30000.00',
    tenderLegs: [
      { rail: 'THIRD_PARTY_PAYER', amount: '16500.00', railThreshold: '10000.00' },
    ],
    priorEvents: [
      { dateIso: '2026-06-02', amount: '15000.00' },
    ],
  },
];

export const BLANK_FORM_TEMPLATES = [
  {
    id: 'b2b_trading_partner',
    title: 'B2B Trading Partner Verification Form',
    subtitle: 'Company details, resale/tax cert #, bank info, directors, AML attestation, sanctions/third-party/freight clause & optional arbitration',
  },
  {
    id: 'enhanced_kyc_ubo_pep',
    title: 'Enhanced KYC / UBO & PEP Questionnaire',
    subtitle: 'Foreign buyers, high-value retail, trusts & offshore entities: ID/passport, domicile, 25%+ UBO, PEP screening & certified doc checklist',
  },
  {
    id: 'retail_cash_estate_intake',
    title: 'Retail Cash & Estate Purchase Intake Sheet',
    subtitle: 'ID type verified, source of goods, payment rail breakdown & external cash reporting readiness',
  },
  {
    id: 'annual_risk_audit',
    title: 'Annual Risk Assessment & Program Audit Checklist',
    subtitle: 'Core dealer AML pillars: written risk assessment, compliance officer, senior management approval, staff training & independent testing',
  },
];

export function evaluateAmlThresholds({
  currencyCode = 'USD',
  profileId = 'B2B_DOMESTIC',
  asOfDateIso = '2026-06-15',
  tenderLegs = [],
  userOverallThresholdMinor = null,
  rollingWindow = { enabled: false, windowDays: null, cumulativeThresholdMinor: null },
  priorEvents = [],
} = {}) {
  const currency = currencySpec(currencyCode);
  parseIsoDateUtc(asOfDateIso);
  if (!Array.isArray(tenderLegs) || tenderLegs.length === 0) {
    throw new Error('At least one payment tender leg is required.');
  }
  if (userOverallThresholdMinor != null && BigInt(userOverallThresholdMinor) <= 0n) {
    throw new Error('Overall user threshold must be strictly positive (or left blank).');
  }
  if (rollingWindow.enabled) {
    const wd = Number(rollingWindow.windowDays);
    if (!Number.isInteger(wd) || wd < 1 || wd > 3650) {
      throw new Error('Rolling window days must be an integer between 1 and 3650.');
    }
    if (rollingWindow.cumulativeThresholdMinor == null || BigInt(rollingWindow.cumulativeThresholdMinor) <= 0n) {
      throw new Error('User-defined rolling cumulative threshold must be positive when rolling window is enabled.');
    }
  }

  let totalAmountMinor = 0n;
  const codes = new Set();
  const triggeredRailLegs = new Set();

  if (tenderLegs.length > 1) codes.add('SPLIT_TENDER_MULTI_RAIL');

  for (const leg of tenderLegs) {
    const amt = BigInt(leg.amountMinor);
    if (amt < 0n) throw new Error('Tender leg amount must be non-negative.');
    totalAmountMinor += amt;
    const railMeta = PAYMENT_RAILS.find(r => r.id === leg.rail);
    if (!railMeta) throw new Error(`Unknown payment rail: ${leg.rail}`);
    if (railMeta.elevatedRisk) codes.add('ELEVATED_PAYMENT_RAIL');
    if (leg.userRailThresholdMinor != null) {
      const rThr = BigInt(leg.userRailThresholdMinor);
      if (rThr <= 0n) throw new Error('Per-rail user threshold must be strictly positive.');
      if (amt >= rThr) {
        triggeredRailLegs.add(leg.rail);
        codes.add('USER_RAIL_THRESHOLD_EXCEEDED');
      }
    }
  }

  const anyRailThr = tenderLegs.some(l => l.userRailThresholdMinor != null);
  if (userOverallThresholdMinor == null && !anyRailThr && !rollingWindow.enabled) {
    codes.add('NO_USER_THRESHOLD_CONFIGURED');
  } else if (userOverallThresholdMinor != null && totalAmountMinor >= BigInt(userOverallThresholdMinor)) {
    codes.add('USER_THRESHOLD_MET');
  }

  let rollingPriorMinor = 0n;
  let priorInWindowCount = 0;
  if (rollingWindow.enabled) {
    const windowDays = Number(rollingWindow.windowDays);
    const rollThr = BigInt(rollingWindow.cumulativeThresholdMinor);
    for (const ev of priorEvents || []) {
      const d = daysBetweenIso(ev.dateIso, asOfDateIso);
      const amt = BigInt(ev.amountMinor);
      if (amt < 0n) throw new Error('Prior event amount must be non-negative.');
      if (d >= 0 && d <= windowDays) {
        rollingPriorMinor += amt;
        priorInWindowCount++;
      }
    }
    if (rollingPriorMinor + totalAmountMinor >= rollThr) {
      codes.add('USER_ROLLING_THRESHOLD_EXCEEDED');
    }
  }
  const rollingCumulativeMinor = rollingPriorMinor + totalAmountMinor;

  const profile = TRANSACTION_PROFILES.find(p => p.id === profileId) || TRANSACTION_PROFILES[0];
  if (profile.crossBorderDefault) codes.add('CROSS_BORDER_REVIEW');

  const advisoryCodes = [...codes];
  const counselEscalationSuggested =
    codes.has('USER_RAIL_THRESHOLD_EXCEEDED') ||
    codes.has('USER_ROLLING_THRESHOLD_EXCEEDED') ||
    tenderLegs.some(l => l.rail === 'THIRD_PARTY_PAYER' || l.rail === 'SPLIT_STRUCTURED_PAYMENTS') ||
    (tenderLegs.some(l => l.rail === 'CASH_OR_EQUIVALENT') && (codes.has('USER_THRESHOLD_MET') || codes.has('USER_RAIL_THRESHOLD_EXCEEDED')));

  return {
    currency,
    profile,
    asOfDateIso,
    totalAmountMinor,
    rollingPriorMinor,
    rollingCumulativeMinor,
    priorInWindowCount,
    triggeredRailLegs: [...triggeredRailLegs],
    advisoryCodes,
    counselEscalationSuggested,
    disclaimer: AML_DISCLAIMER,
  };
}

/**
 * Exact mirror of AmlKycPdfGenerator.buildBlankFormLines() — dealer's own optional header only,
 * all buyer/counterparty fields strictly blank for offline pen signature or external eSign.
 */
export function buildBlankFormDocument(templateId, dealer = {}) {
  const tpl = BLANK_FORM_TEMPLATES.find(t => t.id === templateId) || BLANK_FORM_TEMPLATES[0];
  const co = String(dealer.companyName || '').trim() || '[DEALER COMPANY NAME \u2014 ENTER OPTIONAL HEADER ABOVE]';
  const addr = String(dealer.businessAddress || '').trim() || '[Dealer Business Address]';
  const contact = String(dealer.phoneEmail || '').trim() || '[Dealer Phone / Email]';
  const member = String(dealer.tradeMembership || '').trim();
  const officer = String(dealer.complianceOfficerName || '').trim();
  const arb = String(dealer.arbitrationClause || '').trim();

  let sections = [];
  if (tpl.id === 'b2b_trading_partner') {
    sections = [
      {
        heading: 'SECTION 1 \u2014 TRADING PARTNER COMPANY DETAILS (COMPLETE OFFLINE)',
        lines: [
          'Legal Entity Name: ___________________________________________________________',
          'DBA / Trade Name: ____________________________________________________________',
          'Registered Business Address: _________________________________________________',
          'Country / State of Formation: ______________________  Year Formed: ___________',
          'Resale / Tax Exemption Certificate #: ________________  Jurisdiction: ________',
          'Primary Business Phone / Email: ______________________________________________',
        ],
      },
      {
        heading: 'SECTION 2 \u2014 BANKING & SETTLEMENT REFERENCES',
        lines: [
          'Primary Bank Name: ___________________________________________________________',
          'Bank Branch / City / SWIFT or Routing: _______________________________________',
          'Named Account Holder (must match contracting entity): ________________________',
        ],
      },
      {
        heading: 'SECTION 3 \u2014 DIRECTORS, OFFICERS & 25%+ BENEFICIAL OWNERS',
        lines: [
          '1. Name / Title / Ownership %: _______________________________________________',
          '2. Name / Title / Ownership %: _______________________________________________',
          '3. Authorized Signatory Name & Title: ________________________________________',
        ],
      },
      {
        heading: 'SECTION 4 \u2014 AML POLICY ATTESTATION & SANCTIONS / THIRD-PARTY / FREIGHT CLAUSE',
        lines: [
          '[ ] Partner maintains an active AML/CFT compliance program in its jurisdiction.',
          '[ ] Partner attests that neither the entity nor its beneficial owners appear on applicable sanctions lists (OFAC / UN / EU / UK / local lists).',
          '[ ] Third-Party Funding Restriction: Payments must originate strictly from the named contracting entity unless pre-approved in writing by Compliance.',
          '[ ] Freight-Forwarder / Third-Party Delivery Restriction: Shipments to unverified freight forwarders or undisclosed third parties require written pre-clearance.',
        ],
      },
      ...(arb ? [{ heading: 'SECTION 5 \u2014 ARBITRATION / DISPUTE RESOLUTION CLAUSE (DEALER-SUPPLIED)', lines: [arb] }] : []),
      {
        heading: 'AUTHORIZED SIGNATURE',
        lines: [
          'Authorized Signatory Signature: ___________________________  Date: ___________',
          'Printed Name & Title: ________________________________________________________',
        ],
      },
    ];
  } else if (tpl.id === 'enhanced_kyc_ubo_pep') {
    sections = [
      {
        heading: 'SECTION 1 \u2014 SUBJECT / ENTITY IDENTIFICATION (COMPLETE OFFLINE)',
        lines: [
          'Applicability: Foreign Buyers \u00b7 High-Value Retail \u00b7 Trusts \u00b7 Offshore Entities',
          'Full Legal Name / Entity / Trust Name: _______________________________________',
          'Entity Structure: [ ] Individual  [ ] Corp/LLC  [ ] Trust  [ ] Offshore Entity',
          'Government ID / Passport # (record externally): ______________________________',
          'Issuing Country: ________________________  Expiry Date: ______________________',
          'Proof of Domicile / Residential Address Verified: ____________________________',
        ],
      },
      {
        heading: 'SECTION 2 \u2014 BENEFICIAL OWNERSHIP (25%+ EQUITY OR EFFECTIVE CONTROL)',
        lines: [
          'UBO 1 \u2014 Name / Nationality / Ownership % / Role: _____________________________',
          'UBO 2 \u2014 Name / Nationality / Ownership % / Role: _____________________________',
          'UBO 3 \u2014 Name / Nationality / Ownership % / Role: _____________________________',
          '[ ] Trust / Foundation: Settlor, Trustee, Protector & Beneficiaries attached.',
        ],
      },
      {
        heading: 'SECTION 3 \u2014 POLITICALLY EXPOSED PERSON (PEP) & EXTERNAL SCREENING ATTESTATION',
        lines: [
          'Is any signatory, UBO, or close associate a PEP?  [ ] No   [ ] Yes (detail below)',
          'PEP Details (if Yes): ________________________________________________________',
          'Source of Funds / Source of Wealth Statement: ________________________________',
          'External Sanctions / PEP Screening Provider & Log Ref #: _____________________',
        ],
      },
      {
        heading: 'SECTION 4 \u2014 CERTIFIED DOCUMENT CHECKLIST (STORE FILES OUTSIDE APP)',
        lines: [
          '[ ] Certified Government Photo ID / Passport   [ ] Proof of Address (< 90 days)',
          '[ ] Certificate of Incorporation / Good Standing [ ] Signed UBO Declaration',
          '[ ] Board Resolution / Power of Attorney       [ ] External Screening Receipt',
          'Subject / Signatory Signature: ____________________________  Date: ___________',
          'Compliance Officer Review Signature: ______________________  Date: ___________',
        ],
      },
    ];
  } else if (tpl.id === 'retail_cash_estate_intake') {
    sections = [
      {
        heading: 'SECTION 1 \u2014 RETAIL / ESTATE TRANSACTION INTAKE (COMPLETE OFFLINE)',
        lines: [
          'Transaction Reference / Internal Party Code: _________________________________',
          'Date: ___________________  Location / Counter: _______________________________',
          'Transaction Type: [ ] Retail Sale  [ ] Estate Purchase  [ ] Trade-In  [ ] Memo',
        ],
      },
      {
        heading: 'SECTION 2 \u2014 GOVERNMENT ID TYPE VERIFIED (EXTERNAL RECORD)',
        lines: [
          '[ ] Driver\u2019s License  [ ] Passport  [ ] National ID  [ ] Resident Card',
          'Issuing Authority: _______________________  Expiry Date: _____________________',
          'External Vault / Paper File Reference Key (vault:...): _______________________',
        ],
      },
      {
        heading: 'SECTION 3 \u2014 SOURCE OF GOODS (ESTATE / TRADE-IN) & PAYMENT RAIL BREAKDOWN',
        lines: [
          'Customer-Stated Source of Goods / Ownership History: _________________________',
          'Item Description / Inventory Ref #: __________________________________________',
          'Payment Rail(s): [ ] Cash/Equiv  [ ] Wire  [ ] Check  [ ] Card  [ ] Split',
          'Split-Tender Amounts Recorded Externally: ____________________________________',
        ],
      },
      {
        heading: 'SECTION 4 \u2014 FORM 8300 / CASH REPORTING EXTERNAL FILING READINESS',
        lines: [
          '[ ] Verified whether single or related cash/cash-equivalent payments require external statutory cash reporting (e.g., IRS/FinCEN Form 8300 in the US or equivalent local filing) per Compliance Officer procedures.',
          '[ ] External Filing Reference # (if applicable): _____________________________',
          '[ ] Customer Written Notice / Acknowledgment prepared (if applicable).',
          'Customer Signature: _______________________________________  Date: ___________',
          'Dealer Representative Signature: __________________________  Date: ___________',
        ],
      },
    ];
  } else {
    sections = [
      {
        heading: 'PILLAR 1 \u2014 WRITTEN RISK ASSESSMENT',
        lines: [
          `Review Year: ____________  Compliance Officer: ${officer || '_______________________'}`,
          '[ ] Geographic, product (loose diamonds/gems/bullion/estate), customer (B2B vs retail/foreign), and payment-rail risks reviewed and documented annually.',
          'Notes / External Document Ref: _______________________________________________',
        ],
      },
      {
        heading: 'PILLAR 2 \u2014 DESIGNATED COMPLIANCE OFFICER',
        lines: [
          '[ ] Qualified AML Compliance Officer designated in writing with authority to enforce policies, review red flags, and escalate to counsel.',
          'Appointment / Review Date: ___________________________________________________',
        ],
      },
      {
        heading: 'PILLAR 3 \u2014 SENIOR MANAGEMENT APPROVAL',
        lines: [
          '[ ] Written AML/KYC policy, user-defined internal review thresholds, and annual risk assessment formally approved by Senior Management / Ownership.',
          'Approval Date & Sign-Off: ____________________________________________________',
        ],
      },
      {
        heading: 'PILLAR 4 \u2014 ONGOING STAFF TRAINING',
        lines: [
          '[ ] Sales, memo, accounting, and shipping personnel completed annual AML red-flag, split-tender, third-party payment, and record-retention training.',
          'Training Log Ref & Completion Date: __________________________________________',
        ],
      },
      {
        heading: 'PILLAR 5 \u2014 INDEPENDENT TESTING & AUDIT',
        lines: [
          '[ ] Independent testing of AML program controls conducted by qualified external reviewer or independent internal personnel not overseeing daily AML execution.',
          'Audit Report Ref & Remediation Target Date: __________________________________',
          'Compliance Officer Signature: _____________________________  Date: ___________',
          'Senior Management Approval Signature: _____________________  Date: ___________',
        ],
      },
    ];
  }

  return {
    template: tpl,
    header: { companyName: co, address: addr, contact, membership: member, officer },
    banner: 'BLANK FORM FOR EXTERNAL COMPLETION / SIGNATURE \u2014 DO NOT ENTER BUYER PII INTO MINERALATLAS',
    sections,
    footer: 'DISCLAIMER: Blank organizational form template only \u2014 NOT legal advice and NOT a statutory filing.',
  };
}

export function formatAmlThresholdCopySummary(res, tenderLegs, overallThrMinor, rollingWindow) {
  const lines = [
    `MINERALATLAS WEB (LITE / ZERO-PII / NO SAVE) \u2014 AML THRESHOLD CHECK`,
    `Profile: ${res.profile.label} | As-Of: ${res.asOfDateIso} | Currency: ${res.currency.code}`,
    `Tender Legs: ${tenderLegs.map(l => `${l.rail}(${formatMinor(l.amountMinor, res.currency)})`).join(' + ')}`,
    `Transaction Total: ${formatMinor(res.totalAmountMinor, res.currency)} vs. User Overall Threshold: ${overallThrMinor != null ? formatMinor(overallThrMinor, res.currency) : 'UNCONFIGURED'}`,
  ];
  if (rollingWindow.enabled) {
    lines.push(`Rolling Window (${rollingWindow.windowDays}d): Prior ${formatMinor(res.rollingPriorMinor, res.currency)} + Current = ${formatMinor(res.rollingCumulativeMinor, res.currency)} vs. ${formatMinor(rollingWindow.cumulativeThresholdMinor, res.currency)}`);
  }
  lines.push(`Advisory Flags: ${res.advisoryCodes.length ? res.advisoryCodes.join(', ') : 'NONE'}`);
  lines.push(`Counsel Escalation Suggested: ${res.counselEscalationSuggested ? 'YES' : 'NO'}`);
  lines.push('', AML_DISCLAIMER);
  return lines.join('\n');
}
