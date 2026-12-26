/**
 * MineralAtlas Web — Treatments, Enhancement Codes & Synthetic/Simulant Separation Engine
 * Exact read-only port of `TreatmentsSyntheticsEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { TREATMENTS_SYNTHETICS_DATASET } from './wave5-data.js';

export { TREATMENTS_SYNTHETICS_DATASET };

export const SCIENTIFIC_GUARDRAIL_NOTICE =
  'Bench observations narrow candidates and trigger laboratory referrals; absence of synthetic inclusions never proves natural/untreated origin without advanced spectroscopy (FTIR, Raman, PL, LA-ICP-MS, or DiamondView).';

export function normalize(raw) {
  return String(raw ?? '')
    .trim()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9./+\-\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function filterCodes(query = '', dataset = TREATMENTS_SYNTHETICS_DATASET) {
  const norm = normalize(query);
  if (!norm) return dataset.enhancementCodes;
  const tokens = norm.split(' ').filter(Boolean);
  return dataset.enhancementCodes.filter(c => {
    const hay = normalize(`${c.code} ${c.name} ${c.system} ${c.meaning} ${(c.commonGems || []).join(' ')} ${c.careWarning}`);
    return tokens.every(t => hay.includes(t));
  });
}

const SPECIAL_CARE_CODES = new Set([
  'F', 'F1 / F2 / F3 (Minor / Moderate / Significant)', 'CE (Composite)',
  'H(c) / H(d)', 'U', 'D', 'I', 'C', 'O', 'W',
]);

export function buildDisclosure(gemstoneName, selectedCodes, dataset = TREATMENTS_SYNTHETICS_DATASET) {
  const gem = String(gemstoneName ?? '').trim() || 'Gemstone';
  const codeSet = new Set(selectedCodes || []);
  const entries = dataset.enhancementCodes.filter(c => codeSet.has(c.code));
  if (!entries.length) {
    return {
      gemstone: gem,
      codes: [],
      disclosureText: `Select one or more AGTA/CIBJO/LMHC enhancement codes to compose a transparent disclosure statement for ${gem}.`,
      specialCareRequired: false,
      careCautions: [],
    };
  }
  const specialCareRequired = entries.some(c => SPECIAL_CARE_CODES.has(c.code) || /never/i.test(c.careWarning || ''));
  const phrases = entries.map(c => String(c.disclosurePhrase || '').replace(/\[Gemstone\]/g, gem));
  const lines = [
    'MineralAtlas Enhancement Disclosure Draft (AGTA / CIBJO / LMHC Reference)',
    `Gemstone: ${gem}`,
    `Codes: ${entries.map(e => e.code).join(', ')}`,
    '',
    ...phrases.map(p => `• ${p}`),
  ];
  if (specialCareRequired) {
    lines.push('', 'SPECIAL CARE REQUIRED: Do not expose to ultrasonic cleaning, steam, harsh chemicals, or torch heat without verifying treatment limits.');
  }
  return {
    gemstone: gem,
    codes: entries,
    disclosureText: lines.join('\n'),
    specialCareRequired,
    careCautions: entries.map(e => `${e.code}: ${e.careWarning}`),
  };
}

export function evaluateSeparation(selectedClueIds, targetGemFilter = 'All', dataset = TREATMENTS_SYNTHETICS_DATASET) {
  const clueSet = new Set(selectedClueIds || []);
  const clueLabels = new Map(dataset.diagnosticClues.map(c => [c.id, c.label]));
  const filterLow = String(targetGemFilter || 'All').toLowerCase();
  const pool = dataset.syntheticsAndSimulants.filter(entry =>
    filterLow === 'all' ||
    String(entry.imitatedGem || '').toLowerCase().includes(filterLow) ||
    String(entry.name || '').toLowerCase().includes(filterLow)
  );

  if (clueSet.size === 0) {
    return pool.map(entry => ({
      entry,
      matchedClues: [],
      alignmentTier: 'Reference diagnostic profile (select observed clues above to evaluate)',
      requiresAdvancedLab: /mandatory/i.test(entry.labReferralRequired || ''),
    }));
  }

  return pool
    .map(entry => {
      const matched = (entry.diagnosticClueTags || []).filter(tag => clueSet.has(tag));
      if (!matched.length) return null;
      return {
        entry,
        matchedClues: matched.map(id => clueLabels.get(id) || id),
        alignmentTier: matched.length >= 2
          ? `Strong diagnostic alignment (${matched.length} concordant indicators)`
          : 'Consistent single indicator — corroborate with secondary tests',
        requiresAdvancedLab: /mandatory/i.test(entry.labReferralRequired || ''),
      };
    })
    .filter(Boolean)
    .sort((a, b) => (b.matchedClues.length - a.matchedClues.length) || a.entry.name.localeCompare(b.entry.name));
}

export function filterSynthetics(query = '', category = 'All', dataset = TREATMENTS_SYNTHETICS_DATASET) {
  const norm = normalize(query);
  const tokens = norm ? norm.split(' ').filter(Boolean) : [];
  const catLow = String(category || 'All').toLowerCase();
  return dataset.syntheticsAndSimulants.filter(s => {
    if (catLow !== 'all' && !String(s.category || '').toLowerCase().includes(catLow)) return false;
    if (!tokens.length) return true;
    const hay = normalize(`${s.name} ${s.category} ${s.imitatedGem} ${s.keyDiagnostics} ${s.benchTests}`);
    return tokens.every(t => hay.includes(t));
  });
}
