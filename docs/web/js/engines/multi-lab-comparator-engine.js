/**
 * MineralAtlas Web — Multi-Lab Report Comparator Engine (Scoped / Lite, Pure JS, zero DOM)
 *
 * Exact session-only port of Android cycle2/MultiLabComparatorEngine.kt:
 * - Enforces distinct reportId, distinct composite identity (lab + reportNumber + revisionNo),
 *   and matching target itemId / componentId
 * - Preserves verbatim report terminology AND explicit ObservationState
 *   (OBSERVED, MEASURED, OPINION, NEGATIVE_FINDING, NOT_EXAMINED, NOT_REPORTED, INCONCLUSIVE, UNKNOWN)
 * - ZERO keyword-based scientific equivalence inference
 * - Explicit user-defined ComparisonParameters (when null, reports raw numerical deltas only)
 * - Direct polarity conflict detection (positive assertion vs. NEGATIVE_FINDING)
 * - Disclosure review flag whenever Treatment/Enhancement differs or conflicts
 * - Session-only Web Lite scope: JSON import/export supported; no SQLite v4 revision vault.
 */

export const MULTILAB_DISCLAIMER =
  'Side-by-side verbatim comparison only — NOT a laboratory verification, NOT cross-lab grade equivalence, ' +
  'and NEVER determines which laboratory opinion is correct. Original wording and observation states are preserved.';

export const MATERIAL_CLASSES = ['DIAMOND', 'COLORED_STONE', 'PEARL', 'OPAL', 'OTHER'];
export const REPORT_KINDS = ['ORIGINAL', 'REVISION', 'SUPPLEMENT'];
export const OBSERVATION_STATES = [
  'OBSERVED',
  'MEASURED',
  'OPINION',
  'NEGATIVE_FINDING',
  'NOT_EXAMINED',
  'NOT_REPORTED',
  'INCONCLUSIVE',
  'UNKNOWN',
];

const REQUIRES_TEXT_STATES = new Set(['OBSERVED', 'MEASURED', 'OPINION', 'NEGATIVE_FINDING']);
const NON_COMPARABLE_STATES = new Set(['NOT_EXAMINED', 'NOT_REPORTED', 'INCONCLUSIVE', 'UNKNOWN']);
const POSITIVE_ASSERTION_STATES = new Set(['OBSERVED', 'MEASURED', 'OPINION']);

export const STATUS_LABELS = {
  EXACT_TEXT_AND_STATE_MATCH: 'Exact Verbatim Text & State Match',
  WITHIN_USER_PARAMETER: 'Within User-Reviewed Comparison Parameter',
  EXCEEDS_USER_PARAMETER: 'Exceeds User-Reviewed Parameter \u2014 Review Required',
  DELTA_REPORTED_NO_TOLERANCE: 'Numeric Delta Reported (No Tolerance Parameter Set)',
  DIFFERING_TERMINOLOGY_REVIEW: 'Differing Terminology / Opinions \u2014 No Automatic Equivalence',
  INCOMPLETE_OR_NON_COMPARABLE: 'Not Examined / Not Reported / Inconclusive / Unknown',
  CONFLICT_REVIEW_REQUIRED: 'Direct Conflict (Positive vs. Negative Finding or Revision Mismatch)',
};

export const OBSERVATION_FIELDS = [
  { key: 'speciesVariety', label: 'Species / Variety' },
  { key: 'treatmentCall', label: 'Treatment / Enhancement' },
  { key: 'originOpinion', label: 'Geographic Origin Opinion' },
  { key: 'colorCall', label: 'Color Call' },
  { key: 'clarityCall', label: 'Clarity Call' },
  { key: 'cutGrade', label: 'Cut Grade' },
  { key: 'fluorescence', label: 'Fluorescence' },
];

export const MULTILAB_PRESETS = [
  {
    label: 'Burmese Ruby: GIA vs. SSEF vs. G\u00fcbelin (Origin & Color Terms)',
    itemId: 'ITEM-RUBY-304',
    componentId: 'CENTER',
    parameters: {
      weightDeltaThresholdCt: 0.02,
      dimensionDeltaThresholdMm: 0.10,
      parameterBasisLabel: 'User-entered balance/gauge check (0.02 ct / 0.10 mm)',
    },
    reports: [
      {
        reportId: 'R-GIA-1',
        itemId: 'ITEM-RUBY-304',
        componentId: 'CENTER',
        laboratoryName: 'GIA',
        reportNumber: '2215904412',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2024-06-14',
        materialClass: 'COLORED_STONE',
        weightCt: 3.04,
        dimensionsMm: [9.12, 7.45, 4.62],
        speciesVariety: { originalText: 'Natural Corundum — Ruby', state: 'OBSERVED' },
        treatmentCall: { originalText: 'No indications of heating', state: 'NEGATIVE_FINDING' },
        originOpinion: { originalText: 'Burma (Myanmar)', state: 'OPINION' },
        colorCall: { originalText: 'Red (Pigeon\'s Blood)', state: 'OPINION' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: 'Oval Mixed Cut', state: 'OBSERVED' },
        fluorescence: { originalText: 'Strong Red (LWUV)', state: 'OBSERVED' },
      },
      {
        reportId: 'R-SSEF-1',
        itemId: 'ITEM-RUBY-304',
        componentId: 'CENTER',
        laboratoryName: 'SSEF',
        reportNumber: '134822',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2024-07-02',
        materialClass: 'COLORED_STONE',
        weightCt: 3.042,
        dimensionsMm: [9.14, 7.44, 4.61],
        speciesVariety: { originalText: 'Natural Ruby', state: 'OBSERVED' },
        treatmentCall: { originalText: 'No indications of heating', state: 'NEGATIVE_FINDING' },
        originOpinion: { originalText: 'Burma (Myanmar)', state: 'OPINION' },
        colorCall: { originalText: 'Red of medium strong saturation (Pigeon blood red)', state: 'OPINION' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: 'Oval, faceted', state: 'OBSERVED' },
        fluorescence: { originalText: 'Strong Red', state: 'OBSERVED' },
      },
      {
        reportId: 'R-GUB-1',
        itemId: 'ITEM-RUBY-304',
        componentId: 'CENTER',
        laboratoryName: 'G\u00fcbelin',
        reportNumber: '24080119',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2024-08-19',
        materialClass: 'COLORED_STONE',
        weightCt: 3.04,
        dimensionsMm: [9.13, 7.45, 4.63],
        speciesVariety: { originalText: 'Natural Ruby', state: 'OBSERVED' },
        treatmentCall: { originalText: 'No indications of heating', state: 'NEGATIVE_FINDING' },
        originOpinion: { originalText: 'Burma (Myanmar)', state: 'OPINION' },
        colorCall: { originalText: 'Pigeon Blood Red', state: 'OPINION' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: 'Oval faceted', state: 'OBSERVED' },
        fluorescence: { originalText: '', state: 'NOT_REPORTED' },
      },
    ],
  },
  {
    label: 'Sapphire Treatment Conflict (Unheated vs. Heated)',
    itemId: 'ITEM-SAPPHIRE-518',
    componentId: 'CENTER',
    parameters: {
      weightDeltaThresholdCt: 0.01,
      dimensionDeltaThresholdMm: 0.05,
      parameterBasisLabel: 'Tight bench tolerance (0.01 ct / 0.05 mm)',
    },
    reports: [
      {
        reportId: 'R-AGL-1',
        itemId: 'ITEM-SAPPHIRE-518',
        componentId: 'CENTER',
        laboratoryName: 'AGL',
        reportNumber: 'CS-1102944',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2023-11-10',
        materialClass: 'COLORED_STONE',
        weightCt: 5.18,
        dimensionsMm: [11.04, 8.92, 5.81],
        speciesVariety: { originalText: 'Natural Corundum — Sapphire', state: 'OBSERVED' },
        treatmentCall: { originalText: 'No gemological evidence of heat', state: 'NEGATIVE_FINDING' },
        originOpinion: { originalText: 'Ceylon (Sri Lanka)', state: 'OPINION' },
        colorCall: { originalText: 'Blue', state: 'OPINION' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: 'Cushion Mixed', state: 'OBSERVED' },
        fluorescence: { originalText: 'Inert', state: 'OBSERVED' },
      },
      {
        reportId: 'R-GIA-2',
        itemId: 'ITEM-SAPPHIRE-518',
        componentId: 'CENTER',
        laboratoryName: 'GIA',
        reportNumber: '6234819021',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2025-01-22',
        materialClass: 'COLORED_STONE',
        weightCt: 5.15,
        dimensionsMm: [11.01, 8.90, 5.79],
        speciesVariety: { originalText: 'Natural Corundum — Sapphire', state: 'OBSERVED' },
        treatmentCall: { originalText: 'Indications of heating', state: 'OBSERVED' },
        originOpinion: { originalText: 'Madagascar', state: 'OPINION' },
        colorCall: { originalText: 'Blue', state: 'OPINION' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: 'Cushion Mixed', state: 'OBSERVED' },
        fluorescence: { originalText: '', state: 'NOT_EXAMINED' },
      },
    ],
  },
  {
    label: 'Diamond Recut Revision Lineage (GIA Original vs. Rev 2)',
    itemId: 'ITEM-DIA-201',
    componentId: 'MAIN',
    parameters: {
      weightDeltaThresholdCt: null,
      dimensionDeltaThresholdMm: null,
      parameterBasisLabel: 'No tolerance threshold configured — raw deltas only',
    },
    reports: [
      {
        reportId: 'R-DIA-ORIG',
        itemId: 'ITEM-DIA-201',
        componentId: 'MAIN',
        laboratoryName: 'GIA',
        reportNumber: '5192004811',
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '2021-04-03',
        materialClass: 'DIAMOND',
        weightCt: 2.08,
        dimensionsMm: [8.14, 8.18, 5.10],
        speciesVariety: { originalText: 'Natural Diamond', state: 'OBSERVED' },
        treatmentCall: { originalText: 'None reported', state: 'NOT_REPORTED' },
        originOpinion: { originalText: '', state: 'NOT_EXAMINED' },
        colorCall: { originalText: 'F', state: 'OPINION' },
        clarityCall: { originalText: 'VS2', state: 'OPINION' },
        cutGrade: { originalText: 'Very Good', state: 'OPINION' },
        fluorescence: { originalText: 'None', state: 'OBSERVED' },
      },
      {
        reportId: 'R-DIA-REV2',
        itemId: 'ITEM-DIA-201',
        componentId: 'MAIN',
        laboratoryName: 'GIA',
        reportNumber: '5192004811',
        revisionNo: 2,
        reportKind: 'REVISION',
        parentReportId: 'R-DIA-ORIG',
        reportDateIso: '2025-02-18',
        materialClass: 'DIAMOND',
        weightCt: 2.01,
        dimensionsMm: [8.08, 8.11, 4.98],
        speciesVariety: { originalText: 'Natural Diamond', state: 'OBSERVED' },
        treatmentCall: { originalText: 'None reported', state: 'NOT_REPORTED' },
        originOpinion: { originalText: '', state: 'NOT_EXAMINED' },
        colorCall: { originalText: 'F', state: 'OPINION' },
        clarityCall: { originalText: 'VS1', state: 'OPINION' },
        cutGrade: { originalText: 'Excellent', state: 'OPINION' },
        fluorescence: { originalText: 'None', state: 'OBSERVED' },
      },
    ],
  },
];

export function canonicalKey(r) {
  return `${String(r.laboratoryName || '').trim().toLowerCase()}#${String(r.reportNumber || '').trim().toLowerCase()}#rev${Number(r.revisionNo || 1)}`;
}

export function displayLabel(r) {
  return `${r.laboratoryName} #${r.reportNumber} (rev ${Number(r.revisionNo || 1)} \u00b7 ${r.reportKind || 'ORIGINAL'})`;
}

export function formatObservation(obs) {
  const txt = String(obs?.originalText ?? '').trim();
  const st = obs?.state || 'NOT_REPORTED';
  return txt ? `"${txt}" [${st}]` : `[${st}]`;
}

export function validateComparisonInputs(targetItemId, targetComponentId, reports, parameters = {}) {
  const errors = [];
  if (!String(targetItemId || '').trim()) errors.push('Target Item ID is required.');
  if (!Array.isArray(reports) || reports.length < 2) {
    errors.push('At least two structured laboratory reports are required.');
    return errors;
  }
  const seenIds = new Set();
  const seenCanon = new Set();
  for (let i = 0; i < reports.length; i++) {
    const r = reports[i];
    const tag = `Report #${i + 1}`;
    if (!String(r.reportId || '').trim()) errors.push(`${tag}: reportId is required.`);
    else if (seenIds.has(r.reportId)) errors.push(`Duplicate reportId rejected: ${r.reportId}`);
    else seenIds.add(r.reportId);

    if (!String(r.laboratoryName || '').trim() || !String(r.reportNumber || '').trim()) {
      errors.push(`${tag}: Laboratory name and Report number are required.`);
    } else {
      const ck = canonicalKey(r);
      if (seenCanon.has(ck)) errors.push(`Duplicate composite report identity rejected: ${displayLabel(r)}`);
      else seenCanon.add(ck);
    }

    const rev = Number(r.revisionNo || 1);
    if (!Number.isInteger(rev) || rev < 1) errors.push(`${tag}: revisionNo must be >= 1.`);
    if (r.parentReportId && r.parentReportId === r.reportId) errors.push(`${tag}: self-parent report prohibited.`);
    if (String(r.itemId || '') !== String(targetItemId || '')) {
      errors.push(`${tag} (${r.reportId}) belongs to item "${r.itemId}", not target item "${targetItemId}".`);
    }
    if (targetComponentId && String(r.componentId || '') !== String(targetComponentId)) {
      errors.push(`${tag} (${r.reportId}) belongs to component "${r.componentId}", not target component "${targetComponentId}".`);
    }
    if (r.weightCt != null && r.weightCt !== '') {
      const w = Number(r.weightCt);
      if (!Number.isFinite(w) || w < 0) errors.push(`${tag}: weightCt must be finite and >= 0.`);
    }
    for (const d of r.dimensionsMm || []) {
      const n = Number(d);
      if (!Number.isFinite(n) || n <= 0) errors.push(`${tag}: all dimensions must be finite and > 0.`);
    }
    for (const f of OBSERVATION_FIELDS) {
      const obs = r[f.key] || { originalText: '', state: 'NOT_REPORTED' };
      if (REQUIRES_TEXT_STATES.has(obs.state) && !String(obs.originalText || '').trim()) {
        errors.push(`${tag} \u2014 ${f.label}: verbatim original text is required for state ${obs.state}.`);
      }
    }
  }
  if (parameters.weightDeltaThresholdCt != null && parameters.weightDeltaThresholdCt !== '') {
    const wt = Number(parameters.weightDeltaThresholdCt);
    if (!Number.isFinite(wt) || wt < 0) errors.push('Weight delta threshold must be finite and >= 0.');
  }
  if (parameters.dimensionDeltaThresholdMm != null && parameters.dimensionDeltaThresholdMm !== '') {
    const dt = Number(parameters.dimensionDeltaThresholdMm);
    if (!Number.isFinite(dt) || dt < 0) errors.push('Dimension delta threshold must be finite and >= 0.');
  }
  return errors;
}

function compareObservationField(fieldName, reports, fieldKey) {
  const obsList = reports.map(r => r[fieldKey] || { originalText: '', state: 'NOT_REPORTED' });
  const verbatimByReport = {};
  for (let i = 0; i < reports.length; i++) {
    verbatimByReport[displayLabel(reports[i])] = formatObservation(obsList[i]);
  }
  const states = new Set(obsList.map(o => o.state));

  const nonComp = [...states].filter(s => NON_COMPARABLE_STATES.has(s));
  if (nonComp.length > 0) {
    return {
      fieldName,
      verbatimByReport,
      status: 'INCOMPLETE_OR_NON_COMPARABLE',
      statusLabel: STATUS_LABELS.INCOMPLETE_OR_NON_COMPARABLE,
      note: `One or more reports state ${nonComp.join(', ')} \u2014 do not treat absence of testing/reporting as a negative finding or match.`,
    };
  }

  const hasPos = [...states].some(s => POSITIVE_ASSERTION_STATES.has(s));
  const hasNeg = states.has('NEGATIVE_FINDING');
  if (hasPos && hasNeg) {
    return {
      fieldName,
      verbatimByReport,
      status: 'CONFLICT_REVIEW_REQUIRED',
      statusLabel: STATUS_LABELS.CONFLICT_REVIEW_REQUIRED,
      note: 'Direct conflict between positive finding/opinion and negative finding across reports \u2014 preserve both verbatim and review independently; do not choose one automatically.',
    };
  }

  const exactPairs = new Set(obsList.map(o => `${o.state}:::${String(o.originalText || '').trim()}`));
  if (exactPairs.size === 1) {
    return {
      fieldName,
      verbatimByReport,
      status: 'EXACT_TEXT_AND_STATE_MATCH',
      statusLabel: STATUS_LABELS.EXACT_TEXT_AND_STATE_MATCH,
      note: `Verbatim text and observation state (${obsList[0].state}) match identically.`,
    };
  }
  return {
    fieldName,
    verbatimByReport,
    status: 'DIFFERING_TERMINOLOGY_REVIEW',
    statusLabel: STATUS_LABELS.DIFFERING_TERMINOLOGY_REVIEW,
    note: 'Reports use differing wording or opinion states \u2014 preserved verbatim without inferring scientific equivalence or deciding which lab is correct.',
  };
}

export function compareReports({
  targetItemId,
  targetComponentId = null,
  reports = [],
  parameters = {},
} = {}) {
  const errors = validateComparisonInputs(targetItemId, targetComponentId, reports, parameters);
  if (errors.length > 0) return { valid: false, errors };

  const wtParam = parameters.weightDeltaThresholdCt != null && parameters.weightDeltaThresholdCt !== ''
    ? Number(parameters.weightDeltaThresholdCt) : null;
  const dimParam = parameters.dimensionDeltaThresholdMm != null && parameters.dimensionDeltaThresholdMm !== ''
    ? Number(parameters.dimensionDeltaThresholdMm) : null;
  const basisLabel = String(parameters.parameterBasisLabel || '').trim() ||
    (wtParam == null && dimParam == null ? 'No tolerance threshold configured \u2014 raw deltas only' : 'User-defined session tolerance');

  const byId = new Map(reports.map(r => [r.reportId, r]));
  const revisionLinksDetected = [];
  for (const r of reports) {
    if (r.parentReportId) {
      const parent = byId.get(r.parentReportId);
      if (parent) revisionLinksDetected.push(`${displayLabel(r)} \u2192 ${r.reportKind} of ${displayLabel(parent)}`);
      else revisionLinksDetected.push(`${displayLabel(r)} \u2192 references external parent ${r.parentReportId}`);
    }
  }

  const distinctLabs = [...new Set(reports.map(r => r.laboratoryName.trim().toLowerCase()))];
  const crossLaboratoryWarning = distinctLabs.length > 1
    ? `Cross-laboratory comparison (${[...new Set(reports.map(r => r.laboratoryName.trim()))].join(' vs. ')}): nomenclature, grading scales, and origin opinions are NOT officially equivalent across laboratories.`
    : null;

  const fieldComparisons = [];

  // 1. Carat Weight
  const weights = reports.map(r => r.weightCt != null && r.weightCt !== '' ? Number(r.weightCt) : null);
  const presentWeights = weights.filter(w => w !== null);
  const weightSpreadCt = presentWeights.length >= 2 ? Math.abs(Math.max(...presentWeights) - Math.min(...presentWeights)) : null;
  if (presentWeights.length > 0) {
    const wtMap = {};
    reports.forEach((r, idx) => {
      wtMap[displayLabel(r)] = weights[idx] !== null ? `${weights[idx].toFixed(4)} ct` : '[NOT_REPORTED]';
    });
    let status, note;
    if (presentWeights.length < reports.length || weightSpreadCt === null) {
      status = 'INCOMPLETE_OR_NON_COMPARABLE';
      note = 'Weight not reported on all compared documents.';
    } else if (wtParam === null) {
      status = 'DELTA_REPORTED_NO_TOLERANCE';
      note = `Weight spread \u0394 = ${weightSpreadCt.toFixed(4)} ct (${basisLabel}).`;
    } else if (weightSpreadCt <= wtParam + 1e-12) {
      status = 'WITHIN_USER_PARAMETER';
      note = `Weight spread \u0394 = ${weightSpreadCt.toFixed(4)} ct \u2264 user parameter ${wtParam.toFixed(4)} ct (${basisLabel}).`;
    } else {
      status = 'EXCEEDS_USER_PARAMETER';
      note = `Weight spread \u0394 = ${weightSpreadCt.toFixed(4)} ct exceeds user parameter ${wtParam.toFixed(4)} ct (${basisLabel}) \u2014 verify stone identity or recut.`;
    }
    fieldComparisons.push({ fieldName: 'Carat Weight', verbatimByReport: wtMap, status, statusLabel: STATUS_LABELS[status], note });
  }

  // 2. Measurements (mm)
  const dimLists = reports.map(r => (r.dimensionsMm || []).map(Number).filter(n => Number.isFinite(n) && n > 0));
  const allHaveDims = dimLists.every(d => d.length > 0);
  const sameDimLen = allHaveDims && new Set(dimLists.map(d => d.length)).size === 1;
  let maxDimensionSpreadMm = null;
  if (sameDimLen) {
    const axes = dimLists[0].length;
    let maxS = 0;
    for (let ax = 0; ax < axes; ax++) {
      const vals = dimLists.map(d => d[ax]);
      const sp = Math.abs(Math.max(...vals) - Math.min(...vals));
      if (sp > maxS) maxS = sp;
    }
    maxDimensionSpreadMm = maxS;
    const dimMap = {};
    reports.forEach((r, idx) => {
      dimMap[displayLabel(r)] = `${dimLists[idx].map(d => d.toFixed(2)).join(' \u00d7 ')} mm`;
    });
    let status, note;
    if (dimParam === null) {
      status = 'DELTA_REPORTED_NO_TOLERANCE';
      note = `Max axis spread \u0394 = ${maxDimensionSpreadMm.toFixed(2)} mm (${basisLabel}).`;
    } else if (maxDimensionSpreadMm <= dimParam + 1e-12) {
      status = 'WITHIN_USER_PARAMETER';
      note = `Max axis spread \u0394 = ${maxDimensionSpreadMm.toFixed(2)} mm \u2264 user parameter ${dimParam.toFixed(2)} mm.`;
    } else {
      status = 'EXCEEDS_USER_PARAMETER';
      note = `Max axis spread \u0394 = ${maxDimensionSpreadMm.toFixed(2)} mm exceeds user parameter ${dimParam.toFixed(2)} mm \u2014 verify stone identity.`;
    }
    fieldComparisons.push({ fieldName: 'Measurements (mm)', verbatimByReport: dimMap, status, statusLabel: STATUS_LABELS[status], note });
  }

  // 3. Structured Verbatim Observation Fields
  let treatCmp = null;
  for (const f of OBSERVATION_FIELDS) {
    const cmp = compareObservationField(f.label, reports, f.key);
    if (f.key === 'treatmentCall') treatCmp = cmp;
    fieldComparisons.push(cmp);
  }

  const hasConflictOrParameterExceedance = fieldComparisons.some(
    c => c.status === 'CONFLICT_REVIEW_REQUIRED' || c.status === 'EXCEEDS_USER_PARAMETER'
  );
  const disclosureReviewFlagged = Boolean(
    treatCmp && (treatCmp.status === 'CONFLICT_REVIEW_REQUIRED' || treatCmp.status === 'DIFFERING_TERMINOLOGY_REVIEW')
  );

  return {
    valid: true,
    errors: [],
    itemId: targetItemId,
    componentId: targetComponentId,
    reportLabels: reports.map(displayLabel),
    revisionLinksDetected,
    crossLaboratoryWarning,
    weightSpreadCt,
    maxDimensionSpreadMm,
    parametersUsed: { weightDeltaThresholdCt: wtParam, dimensionDeltaThresholdMm: dimParam, parameterBasisLabel: basisLabel },
    fieldComparisons,
    hasConflictOrParameterExceedance,
    disclosureReviewFlagged,
    disclaimer: MULTILAB_DISCLAIMER,
  };
}

export function formatMultiLabCopySummary(res) {
  if (!res || !res.valid) return '';
  const lines = [
    `MINERALATLAS WEB (SCOPED LITE) \u2014 MULTI-LAB REPORT COMPARISON`,
    `Item: ${res.itemId}${res.componentId ? ` / Component: ${res.componentId}` : ''}`,
    `Reports: ${res.reportLabels.join(' | ')}`,
  ];
  if (res.crossLaboratoryWarning) lines.push(`Warning: ${res.crossLaboratoryWarning}`);
  if (res.revisionLinksDetected.length) lines.push(`Revisions: ${res.revisionLinksDetected.join('; ')}`);
  if (res.disclosureReviewFlagged) lines.push('FLAG: Treatment / Enhancement disclosure review required.');
  lines.push('');
  for (const c of res.fieldComparisons) {
    lines.push(`${c.fieldName} \u2014 ${c.statusLabel}`);
    for (const [rl, val] of Object.entries(c.verbatimByReport)) {
      lines.push(`  - ${rl}: ${val}`);
    }
    lines.push(`  Note: ${c.note}`);
  }
  lines.push('');
  lines.push(MULTILAB_DISCLAIMER);
  return lines.join('\n');
}
