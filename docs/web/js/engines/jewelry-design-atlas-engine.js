/**
 * MineralAtlas Web — Jewelry Design Atlas, Interactive Anatomy & Description Builder Engine
 * Exact read-only port of `JewelryDesignAtlasEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { JEWELRY_DESIGN_ATLAS_DATASET } from './wave6-data.js';

export { JEWELRY_DESIGN_ATLAS_DATASET };

export const ATLAS_SECTIONS = [
  'All', 'Styles', 'Settings', 'Finishes', 'Plating & Coatings',
  'Chains', 'Clasps & Findings', 'Techniques', 'Enameling',
];

export const DESCRIPTION_STYLES = [
  { id: 'Inventory', label: 'Inventory Record' },
  { id: 'AppraisalPrep', label: 'Appraisal Preparation' },
  { id: 'ExaminationNotes', label: 'Bench Examination Notes' },
];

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

export function filterAtlasEntries(
  query = '',
  section = 'All',
  subCategory = 'All',
  dataset = JEWELRY_DESIGN_ATLAS_DATASET,
) {
  const norm = normalize(query);
  const secLow = String(section || 'All').toLowerCase();
  const subLow = String(subCategory || 'All').toLowerCase();
  return dataset.entries.filter(e => {
    if (secLow !== 'all' && String(e.section || '').toLowerCase() !== secLow) return false;
    if (subLow !== 'all' && subLow !== '' && String(e.subCategory || '').toLowerCase() !== subLow) return false;
    if (!norm) return true;
    const hay = normalize(`${e.name} ${e.altNames} ${e.section} ${e.subCategory} ${e.definition} ${e.characteristics} ${e.construction} ${e.historicalAssociations} ${e.inspectionRepair}`);
    return hay.includes(norm);
  });
}

export function compareSettings(left, right) {
  if (!left || !right) return [];
  return [
    { dimension: 'Category', left: left.subCategory, right: right.subCategory },
    { dimension: 'Definition', left: left.definition, right: right.definition },
    { dimension: 'Retention & Characteristics', left: left.characteristics, right: right.characteristics },
    { dimension: 'Construction', left: left.construction, right: right.construction },
    { dimension: 'Historical Context', left: left.historicalAssociations, right: right.historicalAssociations },
    { dimension: 'Inspection, Damage & Repair', left: left.inspectionRepair, right: right.inspectionRepair },
  ];
}

export function defaultDescriptionRecord() {
  return {
    title: '',
    category: 'Ring',
    styleModel: 'Solitaire Ring',
    metalFineness: '18K Yellow Gold (750)',
    metalVerification: 'Stamped only (not independently assayed)',
    observedPurityStamps: '750',
    gemSpeciesVariety: 'Undetermined / Not examined',
    gemOriginStatus: 'Undetermined / Not lab-verified',
    gemShapeCut: 'Round Brilliant',
    measurements: 'Not measured',
    stoneQuantities: '1 center',
    weightBasis: 'Estimated (mounted)',
    totalGemWeightCt: 'Not examined',
    settings: '4-Prong / Claw Setting',
    surfaceFinishes: 'High Polish',
    platingCoatings: 'None observed / Unknown',
    constructionMethod: 'Cast / Undetermined',
    decorativeTechniques: 'None observed',
    claspsFindings: 'Not applicable',
    grossWeightG: 'Not weighed',
    estimatedNetMetalWeightG: 'Not calculated',
    observedSignatures: 'None observed',
    condition: 'Good (normal light wear)',
    damage: 'None observed at 10×',
    repairsAlterations: 'None observed / Unknown',
    historicalAssociation: 'Undetermined / Contemporary style',
    userSuppliedProvenance: '',
    additionalNotes: '',
  };
}

export function buildProfessionalDescription(rawRec = {}, styleId = 'Inventory') {
  const rec = { ...defaultDescriptionRecord(), ...rawRec };
  const cautions = [];

  if (/stamped only/i.test(rec.metalVerification)) {
    cautions.push('Metal fineness reflects observed stamp only; verify solid composition via XRF or assay before certifying.');
  }
  if (/undetermined|unverified/i.test(rec.gemOriginStatus)) {
    cautions.push('Gemstone identity/natural origin/treatment status is NOT independently lab-verified.');
  }
  if (rec.observedSignatures.trim() && !/^none observed$/i.test(rec.observedSignatures.trim())) {
    cautions.push(`Observed signature/mark ('${rec.observedSignatures.trim()}') is recorded verbatim without implying verified maker authentication.`);
  }
  if (rec.userSuppliedProvenance.trim()) {
    cautions.push('User-supplied provenance is documented separately as reported information, not independently verified fact.');
  }

  const header = styleId === 'AppraisalPrep'
    ? 'APPRAISAL PREPARATION RECORD (MineralAtlas Draft — Not a Certified Valuation)'
    : styleId === 'ExaminationNotes'
      ? 'BENCH EXAMINATION NOTES (MineralAtlas Offline Draft)'
      : 'INVENTORY DESCRIPTION (MineralAtlas Offline Draft)';

  const lines = [header];
  if (rec.title.trim()) lines.push(`Item Title / Lot: ${rec.title.trim()}`);
  lines.push(
    `Object: One ${rec.styleModel} (${rec.category}).`,
    '',
    '[OBSERVED & MEASURED METAL / CONSTRUCTION]',
    `• Metal Description: ${rec.metalFineness} [${rec.metalVerification}].`,
    `• Observed Purity Stamps: ${rec.observedPurityStamps.trim() || 'None observed'}.`,
    `• Observed Signatures / Marks: ${rec.observedSignatures.trim() || 'None observed'}.`,
    `• Construction & Manufacturing: ${rec.constructionMethod}.`,
    `• Settings: ${rec.settings}.`,
    `• Surface Finish & Coatings: ${rec.surfaceFinishes}; Plating/Coating: ${rec.platingCoatings}.`,
    `• Decorative Techniques: ${rec.decorativeTechniques}.`,
    `• Clasps & Findings: ${rec.claspsFindings}.`,
    `• Measured Gross Weight: ${rec.grossWeightG} · Estimated Net Metal Weight: ${rec.estimatedNetMetalWeightG}.`,
    '',
    '[GEMSTONE OBSERVATIONS — SEPARATED BY VERIFICATION BASIS]',
    `• Species / Variety: ${rec.gemSpeciesVariety} (${rec.gemOriginStatus}).`,
    `• Shape / Cut & Quantity: ${rec.gemShapeCut}; Quantity: ${rec.stoneQuantities}.`,
    `• Measurements: ${rec.measurements}.`,
    `• Weight (${rec.weightBasis}): ${rec.totalGemWeightCt}.`,
    '',
    '[CONDITION, ALTERATIONS & HISTORICAL CONTEXT]',
    `• Overall Condition: ${rec.condition}.`,
    `• Observed Damage / Wear: ${rec.damage}.`,
    `• Observed Repairs / Alterations: ${rec.repairsAlterations}.`,
    `• Stylistic / Historical Association (non-definitive): ${rec.historicalAssociation}.`,
  );
  if (rec.userSuppliedProvenance.trim()) {
    lines.push(`• Reported Provenance (User-Supplied, Unverified): ${rec.userSuppliedProvenance.trim()}.`);
  }
  if (rec.additionalNotes.trim()) {
    lines.push(`• Examiner Notes: ${rec.additionalNotes.trim()}`);
  }
  lines.push(
    '',
    'Disclosure: Separates observed, measured, estimated, and reported information. Does not constitute an independent laboratory certificate, maker authentication, or legal appraisal.',
  );

  return { text: lines.join('\n'), cautions };
}
