/**
 * MineralAtlas Web — Trade Disclosure, Nomenclature & Misnomer Checker Engine
 * Exact read-only port of `TradeDisclosureEngine.kt` + `ProfessionalValidation.kt` (C08)
 * (MineralAtlas Android v1.8.2 Build 64).
 *
 * Scoped strictly to U.S. FTC 16 CFR Part 23 advisory principles.
 * Zero DOM dependencies. Pure ES module.
 */

export const SCOPE_DISCLAIMER =
  'U.S. FTC 16 CFR Part 23 advisory review only — NOT legal advice or a compliance guarantee. ' +
  'Current international AGTA, CIBJO, and LMHC full texts are not bundled; verify applicable local law and trade rules independently.';

export const DISCLOSURE_SEVERITY = {
  CONFLICT: { id: 'CONFLICT', label: 'Conflict / Contradiction' },
  DISCLOSURE: { id: 'DISCLOSURE', label: 'Required Disclosure' },
  REVIEW: { id: 'REVIEW', label: 'Manual Review' },
};

export const MISNOMER_CAUTIONS = [
  ['smoky topaz', 'Potentially misleading name; establish whether material is smoky quartz or topaz (FTC §23.26).'],
  ['paraiba topaz', 'Do not infer Paraíba tourmaline identity or treatment from this trade wording (FTC §23.26).'],
  ['golden topaz', 'Confirm mineral identity (citrine quartz vs. imperial/precious topaz) rather than color name.'],
  ['mystic topaz', 'Verify substrate mineral and surface coating/diffusion treatment; name alone is not disclosure.'],
  ['majorca cultured', "Verify whether the item is an imitation glass/bead pearl; imitation pearls must NOT be called 'cultured' (FTC §23.21(a))."],
  ['majorica cultured', "Imitation pearl brand must NOT be qualified as 'cultured' (FTC §23.21(a))."],
  ['created ruby', "Confirm laboratory-grown origin and prominent qualification immediately preceding 'ruby' (FTC §23.25(b))."],
  ['brazilian emerald', 'Misnomer often applied to green tourmaline; confirm actual mineral species (FTC §23.26).'],
  ['balas ruby', 'Historical misnomer for red spinel; disclose actual species (FTC §23.26).'],
  ['evening emerald', 'Historical misnomer for peridot (olivine); disclose actual species (FTC §23.26).'],
  ['herkimer diamond', 'Doubly terminated quartz crystal, NOT diamond; clarify mineral species prominently (FTC §23.26).'],
  ['bohemian ruby', 'Historical misnomer for pyrope garnet or rose quartz; disclose actual species.'],
  ['cultured glass', 'Contradictory wording; glass beads are imitation pearls, not cultured pearls (FTC §23.21(a)).'],
];

const UNTREATED_CLAIM_REGEX = /\b(untreated|unheated|no\s+treatment|natural\s+unheated|unenhanced|not\s+treated)\b/i;
const FAUX_ONLY_REGEX = /\bfaux\b/i;
const SOLID_GOLD_REGEX = /\bsolid\s+(?:\d{1,2}k\s+)?gold\b/i;
const CULTURED_REGEX = /\bcultured\b/i;
const ORIGIN_OR_UNTREATED_REGEX =
  /\b(burma|burmese|kashmir|colombian|ceylon|pigeon'?s?\s+blood|royal\s+blue|untreated|unheated|no\s+treatment|natural\s+unheated|antique\s+signed|cartier|tiffany|van\s+cleef)\b/i;

export function treatmentConflict(description, treated) {
  return treated === true && UNTREATED_CLAIM_REGEX.test(String(description ?? ''));
}

export function defaultDisclosureInput() {
  return {
    description: '',
    treated: null, // true | false | null
    treatmentPermanent: null, // true | false | null
    specialCareRequired: null, // true | false | null
    valueAffected: null, // true | false | null
    nonMinedOrSynthetic: false,
    compositeOrAssembled: false,
    imitationPearl: false,
    culturedOrNaturalPearl: false,
    hollowPreciousMetal: false,
    rhodiumPlated: false,
    vermeilClaim: false,
  };
}

export function evaluateDisclosure(rawInput = {}) {
  const input = { ...defaultDisclosureInput(), ...rawInput };
  const findings = [];
  const desc = String(input.description ?? '').trim();
  const descLower = desc.toLowerCase();

  // C08 — Mandatory contradiction detection
  if (treatmentConflict(desc, input.treated)) {
    findings.push({
      ruleId: 'C08',
      section: '23.24 / Contradiction',
      severity: DISCLOSURE_SEVERITY.CONFLICT,
      message: 'Contradiction detected: material is marked TREATED, yet the description contains untreated/unheated/no-treatment wording. Resolve before publication.',
    });
  }

  // T1..T4 — Treatment disclosure rules (FTC 16 CFR §23.24)
  if (input.treated === true) {
    if (input.treatmentPermanent === false) {
      findings.push({ ruleId: 'T1', section: '23.24(a)', severity: DISCLOSURE_SEVERITY.DISCLOSURE, message: 'State treatment and possible impermanence.' });
    }
    if (input.specialCareRequired === true) {
      findings.push({ ruleId: 'T2', section: '23.24(b)', severity: DISCLOSURE_SEVERITY.DISCLOSURE, message: 'State treatment and special care needs.' });
    }
    if (input.valueAffected !== false) {
      findings.push({ ruleId: 'T3', section: '23.24(c)', severity: DISCLOSURE_SEVERITY.DISCLOSURE, message: 'Disclose treatment affecting value.' });
    }
    if (input.treatmentPermanent === null || input.specialCareRequired === null) {
      findings.push({ ruleId: 'T4', section: '23.24', severity: DISCLOSURE_SEVERITY.REVIEW, message: 'Resolve unknown treatment permanence or special care factors.' });
    }
  } else if (input.treated === null) {
    findings.push({
      ruleId: 'T4',
      section: '23.24',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: 'Treatment status is undetermined — resolve unknown treatment factors or document examination limitations.',
    });
  }

  // G1..G4 — Non-mined / Synthetic / Imitation / Composite / Variety rules (§23.25–23.26)
  if (input.nonMinedOrSynthetic) {
    findings.push({
      ruleId: 'G1',
      section: '23.25(b)',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: "Check explicit non-mined qualification ('laboratory-grown', 'laboratory-created', '[manufacturer]-created', or 'synthetic') immediately preceding gemstone name.",
    });
  }
  if (FAUX_ONLY_REGEX.test(desc)) {
    findings.push({
      ruleId: 'G2',
      section: '23.25(b) note 1',
      severity: DISCLOSURE_SEVERITY.CONFLICT,
      message: "'Faux' alone is insufficient to qualify an imitation or non-mined gemstone.",
    });
  }
  if (input.compositeOrAssembled || ['doublet', 'triplet', 'glass-filled', 'composite', 'assembled'].some(w => descLower.includes(w))) {
    findings.push({
      ruleId: 'G3',
      section: '23.25(d)',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: 'Review composite/assembled wording, differing physical properties, and special care requirements.',
    });
  }

  // P1..P2 — Pearl rules (§23.20–23.21)
  if (input.imitationPearl && CULTURED_REGEX.test(desc)) {
    findings.push({
      ruleId: 'P1',
      section: '23.21(a)',
      severity: DISCLOSURE_SEVERITY.CONFLICT,
      message: "Imitation pearl MUST NOT be described as 'cultured'.",
    });
  }
  if (input.culturedOrNaturalPearl || descLower.includes('pearl')) {
    findings.push({
      ruleId: 'P2',
      section: '23.20',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: "Check pearl qualification ('cultured', 'imitation', or substantiated 'natural') and prominence.",
    });
  }

  // M1..M3 — Precious metal rules (§23.3–23.7)
  if (input.hollowPreciousMetal && SOLID_GOLD_REGEX.test(desc)) {
    findings.push({
      ruleId: 'M1',
      section: '23.3(c)(1) note',
      severity: DISCLOSURE_SEVERITY.CONFLICT,
      message: "Hollow gold construction should NOT be described as 'solid gold'.",
    });
  }
  if (input.rhodiumPlated || descLower.includes('rhodium')) {
    findings.push({
      ruleId: 'M2',
      section: '23.7',
      severity: DISCLOSURE_SEVERITY.DISCLOSURE,
      message: 'Disclose rhodium surface layer on precious metal.',
    });
  }
  if (input.vermeilClaim || descLower.includes('vermeil')) {
    findings.push({
      ruleId: 'M3',
      section: '23.4(b)',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: 'Verify sterling silver base, ≥10K gold coating fineness, ≥2.5 µm fine-gold equivalent thickness, and durability.',
    });
  }

  // R1..R2 — Substantiation & Misnomers (§23.1, §23.26)
  if (ORIGIN_OR_UNTREATED_REGEX.test(desc)) {
    findings.push({
      ruleId: 'R1',
      section: '23.1',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: 'Verify documented evidence for geographic origin, maker attribution, trade-color grade, or untreated claim.',
    });
  }

  const misnomerHits = MISNOMER_CAUTIONS.filter(([term]) => descLower.includes(term));
  if (misnomerHits.length > 0) {
    findings.push({
      ruleId: 'G4',
      section: '23.26',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: `Check actual mineral variety against description: ${misnomerHits.map(([t]) => t).join(', ')}.`,
    });
    findings.push({
      ruleId: 'R2',
      section: '23.1',
      severity: DISCLOSURE_SEVERITY.REVIEW,
      message: 'Investigate trade name(s); never infer mineral identity or treatment automatically from commercial terminology.',
    });
  }

  return {
    findings,
    hasBlockingConflict: findings.some(f => f.severity.id === 'CONFLICT'),
    misnomerHits,
  };
}

export function formatDisclosureCopyText(res, description = '') {
  if (!res) return '';
  const lines = [
    'MineralAtlas Trade Disclosure & Misnomer Advisory Review (U.S. FTC 16 CFR Part 23)',
    `Status: ${res.hasBlockingConflict ? 'BLOCKING CONFLICT DETECTED' : res.findings.length ? `${res.findings.length} Advisory Finding(s)` : 'No Advisory Findings Triggered'}`,
    `Reviewed Text: "${String(description ?? '').trim() || '(empty)'}"`,
    ...res.findings.map(f => `• [${f.severity.label} · ${f.ruleId} / FTC §${f.section}] ${f.message}`),
  ];
  if (res.misnomerHits.length) {
    lines.push('Misnomer Cautions:', ...res.misnomerHits.map(([t, note]) => `• "${t}": ${note}`));
  }
  lines.push(`Disclaimer: ${SCOPE_DISCLAIMER}`);
  return lines.join('\n');
}
