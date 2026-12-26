/**
 * MineralAtlas Web — Opal Classification, Play-of-Color & Hydrophane Laboratory Engine
 * Exact read-only port of `OpalLabEngine.kt` + `ProfessionalValidation.kt` (C12)
 * (MineralAtlas Android v1.8.2 Build 64).
 *
 * Reuses ASTM D1535-08 Munsell Neutral Value polynomial from `./color-engine.js`.
 * Zero DOM dependencies. Pure ES module.
 */

import { munsellNeutralGray, munsellValueToY } from './color-engine.js';

export const STRUCTURES = ['Unknown', 'Opal-A', 'Opal-CT', 'Opal-C'];
export const CONSTRUCTIONS = ['Unknown', 'Solid', 'Natural host rock', 'Matrix', 'Doublet', 'Triplet', 'Other composite'];
export const COMMERCIAL_DESCRIPTIONS = ['Undetermined', 'Black', 'Dark', 'Light/white', 'Crystal', 'Fire', 'Boulder', 'Matrix', 'Common'];
export const BODY_TONES = ['Unknown', 'N1', 'N2', 'N3', 'N4', 'N5', 'N6', 'N7', 'N8', 'N9'];
export const PLAY_OF_COLOR = ['Unknown', 'Present', 'Absent'];
export const TRANSPARENCIES = ['Unknown', 'Transparent', 'Translucent', 'Opaque'];
export const POC_PATTERNS = ['Unknown', 'Pinfire', 'Broadflash', 'Rolling flash', 'Ribbon', 'Harlequin', 'Flagstone', 'Cellular', 'Other'];
export const MATRIX_PATTERNS = ['', 'None observed', 'Ironstone host-rock veining', 'Matrix speckled', 'Dendritic inclusions', 'Banded body color', 'Leopard-spot matrix'];
export const BRIGHTNESS_SCALES = ['Unknown', '1–5 increasing', '1–5 decreasing', '1–7 increasing', '1–7 decreasing'];
export const BRIGHTNESS_VALUES = ['', '1', '2', '3', '4', '5', '6', '7'];
export const HYDROPHANE_STATES = ['Unknown', 'Suspected', 'Reported present', 'Reported absent'];
export const TREATMENT_STATES = ['Unknown', 'Reported untreated', 'Reported treated', 'Suspected treatment'];
export const SYNTHESIS_STATES = ['Unknown', 'Reported natural', 'Reported synthetic', 'Suspected synthetic', 'Imitation'];
export const STABILITY_STATES = ['Not examined', 'No visible damage', 'Crazing observed', 'Cracks observed'];
export const WEIGHT_METHODS = ['Unknown', 'Measured', 'Estimated'];

export const SCIENTIFIC_CONFLICTS = [
  {
    id: 'CONF-OP-001',
    topic: 'Brightness Scale Direction & Range (1–5 vs. Reversed vs. 1–7)',
    guardRule: 'Always record both the numeric value AND the explicit scale range and polarity; B1 means brightest in some trade systems and dimmest in others.',
  },
  {
    id: 'CONF-OP-002',
    topic: "Commercial 'Black Opal' vs. N1–N4 Body Tone & Smoked Hydrophane",
    guardRule: 'Never infer untreated natural status or Australian origin from dark N1–N4 body tone alone; smoke, sugar-acid, and dye treatments darken pale hydrophane opal.',
  },
  {
    id: 'CONF-OP-003',
    topic: "Natural Ethiopian Honeycomb/Digit vs. Synthetic 'Lizard-Skin'",
    guardRule: 'Never conclude natural vs. synthetic solely from cellular/columnar patterns; confirm with magnification, UV reaction, RI/SG, and advanced lab testing.',
  },
  {
    id: 'CONF-OP-004',
    topic: 'Mineralogical Structure (Opal-A/CT/C) vs. Commercial Variety Names',
    guardRule: 'Keep crystalline/amorphous silica structure separate from commercial trade descriptions (Black, Boulder, Crystal, Fire, Matrix).',
  },
  {
    id: 'CONF-OP-005',
    topic: 'Hydrophane Water Immersion Risk',
    guardRule: 'Avoid routine water immersion testing! Hydrophane opals can absorb liquid, temporarily lose play-of-color, absorb contaminants, or craze/crack during drying.',
  },
];

export const BIBLIOGRAPHIC_SOURCES = [
  'Gaillou et al. (2008) — Common Gem Opal Micro- to Nano-Structure (American Mineralogist)',
  'Rondeau et al. (2010) — Play-of-Color Opal from Wegel Tena, Ethiopia (GIA G&G Summer 2010)',
  'GIA Colored Stones Assignment 19: Opal (structural, assembled, treatment & care principles)',
  'GIA G&G Studies — Queensland Boulder (1993), Treated Andamooka Matrix (1991), Leopard Opal (2006), Mexifire Synthetic (2008), Dyed Purple Hydrophane (2011)',
  'LMHC Information Sheet #13 — Hydrophane Opal principles (full official text not bundled)',
  'FTC 16 CFR Part 23 (§23.24 Treatments & §23.25 Composites) — U.S. advisory guidance only',
];

export function defaultOpalInput() {
  return {
    structure: 'Unknown',
    construction: 'Unknown',
    commercialDesc: 'Undetermined',
    bodyTone: 'Unknown',
    playOfColor: 'Unknown',
    transparency: 'Unknown',
    pocPattern: 'Unknown',
    matrixPattern: '',
    brightnessScale: 'Unknown',
    brightnessValue: '',
    hydrophane: 'Unknown',
    treatment: 'Unknown',
    synthesis: 'Unknown',
    stability: 'Not examined',
    weightMethod: 'Unknown',
    evidenceNotes: '',
  };
}

/** Exact port of ProfessionalValidation.opalConflict & opalAssessmentConflict (C12). */
export function opalConflict(playAbsent, colorPattern) {
  if (!playAbsent) return false;
  const cleaned = String(colorPattern ?? '').trim();
  if (!cleaned || cleaned.toLowerCase() === 'unknown' || cleaned.toLowerCase() === 'none') {
    return false;
  }
  return true;
}

export function opalAssessmentConflict(playOfColor, playOfColorPattern, matrixPattern) {
  const playAbsent = String(playOfColor ?? '').trim().toLowerCase() === 'absent';
  if (opalConflict(playAbsent, playOfColorPattern)) {
    return `Contradiction (C12): Play-of-color is marked Absent, yet play-of-color pattern '${String(playOfColorPattern).trim()}' is selected. Clear the play-of-color pattern or record host-rock/body patterns separately in Matrix/Body Pattern.`;
  }
  // Matrix/body patterns remain explicitly allowed when play-of-color is absent.
  void matrixPattern;
  return null;
}

export function evaluateOpal(rawInput = {}) {
  const input = { ...defaultOpalInput(), ...rawInput };
  const blockingErrors = [];
  const scientificWarnings = [];
  const disclosureFlags = [];
  const careGuidance = [];

  // C12 — Mandatory play-of-color vs. pattern contradiction check
  const c12 = opalAssessmentConflict(input.playOfColor, input.pocPattern, input.matrixPattern);
  if (c12) blockingErrors.push(c12);

  // Brightness range consistency check (CONF-OP-001)
  const bvStr = String(input.brightnessValue ?? '').trim();
  if (bvStr) {
    const bv = /^\d+$/.test(bvStr) ? Number(bvStr) : NaN;
    if (input.brightnessScale === 'Unknown') {
      blockingErrors.push(`Brightness value '${bvStr}' requires an explicit Brightness Scale & Polarity (CONF-OP-001).`);
    } else if (input.brightnessScale.startsWith('1–5') && (!Number.isInteger(bv) || bv < 1 || bv > 5)) {
      blockingErrors.push(`Brightness value '${bvStr}' is outside the selected 1–5 scale.`);
    } else if (input.brightnessScale.startsWith('1–7') && (!Number.isInteger(bv) || bv < 1 || bv > 7)) {
      blockingErrors.push(`Brightness value '${bvStr}' is outside the selected 1–7 scale.`);
    }
  }

  // Body tone & commercial classification coherence (CONF-OP-002)
  if (['N1', 'N2', 'N3', 'N4'].includes(input.bodyTone)) {
    scientificWarnings.push(
      `Dark body tone (${input.bodyTone}) does NOT establish natural untreated color or Australian origin; screen for smoke, sugar-acid, or dye treatment and doublet/triplet backing (CONF-OP-002).`
    );
  }
  if (input.bodyTone !== 'Unknown') {
    scientificWarnings.push(
      'Screen body-tone chips are uncalibrated visual references only — verify under standardized neutral lighting against a physical N1–N9 neutral scale.'
    );
  }

  // Pattern synthesis caution (CONF-OP-003)
  if (input.pocPattern === 'Cellular') {
    scientificWarnings.push(
      "Cellular/columnar patterns occur in both natural Ethiopian hydrophane opal (digit/honeycomb) and synthetic opal ('lizard-skin' / chicken-wire) — do not conclude origin from pattern alone (CONF-OP-003)."
    );
  }

  // Composite / Assembled disclosure (FTC 23.25(d))
  if (['Doublet', 'Triplet', 'Other composite'].includes(input.construction)) {
    disclosureFlags.push(
      `Composite construction (${input.construction}) MUST be clearly disclosed along with differing durability and care requirements (FTC 16 CFR §23.25(d)).`
    );
    careGuidance.push(
      `NEVER immerse ${input.construction.toLowerCase()} opals in water, ultrasonic cleaners, or solvents — adhesive layers can delaminate or cloud.`
    );
  }

  // Hydrophane safety & care (CONF-OP-005)
  if (['Suspected', 'Reported present'].includes(input.hydrophane)) {
    scientificWarnings.push(
      'HYDROPHANE SAFETY (CONF-OP-005): Do NOT perform routine water immersion testing. Absorbed liquids/oils can cause reversible or permanent optical shifts and crazing on drying.'
    );
    disclosureFlags.push(
      'Hydrophane nature and sensitivity to water, oils, cosmetics, and rapid humidity shifts should be disclosed to the buyer.'
    );
    careGuidance.push(
      'Keep dry; avoid lotions, perfumes, chemicals, ultrasonic/steam cleaning, and sudden temperature/humidity changes.'
    );
  } else {
    careGuidance.push(
      'Clean gently with a soft damp cloth only; avoid ultrasonic cleaners, steam, thermal shock, and harsh chemicals.'
    );
  }

  // Treatment & synthesis disclosure
  if (['Reported treated', 'Suspected treatment'].includes(input.treatment)) {
    disclosureFlags.push(
      `Treatment status (${input.treatment}) requires explicit disclosure, permanence statement, and special care guidance (FTC 16 CFR §23.24).`
    );
  }
  if (['Reported synthetic', 'Suspected synthetic', 'Imitation'].includes(input.synthesis)) {
    disclosureFlags.push(
      `Non-mined / imitation status (${input.synthesis}) requires prominent unambiguous qualification immediately preceding 'opal' (FTC 16 CFR §23.25(b)).`
    );
  }
  if (['Crazing observed', 'Cracks observed'].includes(input.stability)) {
    disclosureFlags.push(
      `Observed structural instability (${input.stability}) materially affects durability and must be disclosed.`
    );
    careGuidance.push(
      'Avoid prong tightening or mechanical stress; recommend protective bezel/pendant mounting or conservation handling.'
    );
  }

  let structuredSummary =
    `Structure: ${input.structure} | Commercial: ${input.commercialDesc} (${input.construction})` +
    ` | Tone: ${input.bodyTone} | Play-of-Color: ${input.playOfColor}`;
  if (input.pocPattern !== 'Unknown' && String(input.pocPattern).trim()) {
    structuredSummary += ` [Pattern: ${input.pocPattern}]`;
  }
  if (String(input.matrixPattern).trim()) {
    structuredSummary += ` [Matrix/Body: ${input.matrixPattern}]`;
  }
  if (bvStr) {
    structuredSummary += ` | Brightness: ${bvStr} (${input.brightnessScale})`;
  }
  structuredSummary += ` | Hydrophane: ${input.hydrophane} | Treatment: ${input.treatment} | Stability: ${input.stability}`;

  return {
    isValid: blockingErrors.length === 0,
    blockingErrors,
    scientificWarnings,
    disclosureFlags,
    careGuidance,
    structuredSummary,
  };
}

/** ASTM D1535-08 perceptual neutral grayscale hex string (#RRGGBB) for Munsell N1–N9. */
export function neutralToneCssHex(tone) {
  const n = Number(String(tone ?? '').replace(/^N/i, ''));
  const v = Number.isFinite(n) && n >= 1.0 && n <= 9.0 ? n : 6.0;
  const rgb = munsellNeutralGray(v);
  const toHex = c => Math.min(255, Math.max(0, Math.round(c * 255))).toString(16).padStart(2, '0');
  return `#${toHex(rgb.r)}${toHex(rgb.g)}${toHex(rgb.b)}`;
}

/** Normalized ASTM D1535-08 relative luminance Y ∈ [0, 1] for N1–N9. */
export function neutralToneLuminanceY(tone) {
  const n = Number(String(tone ?? '').replace(/^N/i, ''));
  if (!Number.isFinite(n) || n < 1.0 || n > 9.0) return null;
  return munsellValueToY(n);
}

export function formatOpalCopyText(res, input = {}) {
  if (!res) return '';
  const lines = [
    'MineralAtlas Opal Laboratory Assessment',
    `Status: ${res.isValid ? 'VALID' : 'BLOCKED — Resolve Contradictions'}`,
    res.structuredSummary,
  ];
  if (res.blockingErrors.length) {
    lines.push('Blocking Errors:', ...res.blockingErrors.map(e => `• ${e}`));
  }
  if (res.disclosureFlags.length) {
    lines.push('Disclosure Flags:', ...res.disclosureFlags.map(d => `• ${d}`));
  }
  if (res.scientificWarnings.length) {
    lines.push('Scientific Guardrails:', ...res.scientificWarnings.map(w => `• ${w}`));
  }
  if (res.careGuidance.length) {
    lines.push('Care Guidance:', ...res.careGuidance.map(c => `• ${c}`));
  }
  if (input.evidenceNotes && String(input.evidenceNotes).trim()) {
    lines.push(`Evidence Notes: ${String(input.evidenceNotes).trim()}`);
  }
  return lines.join('\n');
}
