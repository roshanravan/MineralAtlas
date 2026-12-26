/**
 * MineralAtlas Web — Calibrated Gemstone Size & Weight Engine
 * Exact read-only port of `CalibratedCatalog.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Delegates all scientific calculated weight estimates strictly to `weight-engine.js`
 * (`estimateWeight` / `ESTIMATOR_CUTS`) and keeps Published Commercial References
 * strictly separated from Scientific Calculated Estimates.
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { ESTIMATOR_CUTS, estimateWeight, WEIGHT_METHOD_SOURCES } from './weight-engine.js';

const CUT_BY_ID = Object.fromEntries(ESTIMATOR_CUTS.map(c => [c.id, c]));

export const CUTTING_TYPES = [
  { key: 'Faceted', label: 'Faceted' },
  { key: 'Cabochon', label: 'Cabochon' },
  { key: 'DoubleCabochon', label: 'Double cabochon' },
  { key: 'RoseCut', label: 'Rose cut' },
];

export const COMMERCIAL_CATEGORIES = [
  { key: 'MicroMelee', label: 'Micro-melee' },
  { key: 'Melee', label: 'Melee' },
  { key: 'SmallAccent', label: 'Small accent' },
  { key: 'StandardCalibrated', label: 'Standard calibrated' },
  { key: 'LargerCalibrated', label: 'Larger calibrated' },
  { key: 'MatchedPairs', label: 'Matched pairs' },
  { key: 'LayoutSuite', label: 'Layouts & suites' },
  { key: 'Specialty', label: 'Specialty' },
];

export const AVAILABILITY_LABELS = {
  MultiIndependentCatalog: 'Multiple independent commercial catalogs',
  WholesaleStandardCatalog: 'Wholesale standard catalog',
  MountingCatalog: 'Standard jewelry mounting catalog',
  SpecialOrderCustom: 'Special-order / custom-cut',
  PublishedWeightTableOnly: 'Published weight-reference table',
  CalculatedOnly: 'Scientific calculation only',
  Unverified: 'Unverified',
};

export function cuttingTypeLabel(key) {
  return CUTTING_TYPES.find(t => t.key.toLowerCase() === String(key || '').toLowerCase())?.label || 'Faceted';
}

export function commercialCategoryLabel(key) {
  return COMMERCIAL_CATEGORIES.find(c => c.key.toLowerCase() === String(key || '').toLowerCase())?.label || 'Standard calibrated';
}

export function formatMm(v) {
  if (!Number.isFinite(v)) return '0';
  return v.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}

export function formatCarats(v) {
  if (!Number.isFinite(v)) return '0.00';
  return v < 0.02 ? v.toFixed(3) : v.toFixed(2);
}

export function prepareCalibratedCatalog(raw) {
  if (!raw || raw.schema !== 1) throw new Error(`Unsupported calibrated catalog schema: ${raw?.schema}`);
  const sourcesById = Object.fromEntries((raw.sources || []).map(s => [s.id, s]));
  const gemstones = (raw.gemstones || []).map(g => ({
    ...g,
    representativeSg: (g.sgLow != null && g.sgHigh != null)
      ? (g.sgLow + g.sgHigh) / 2
      : (g.sgLow ?? g.sgHigh ?? null),
  }));
  const gemstonesById = Object.fromEntries(gemstones.map(g => [g.id, g]));
  const records = (raw.records || []).map(r => {
    const isRound = String(r.outlineShape || '').toLowerCase() === 'round';
    const representativeSg = (r.sgLow != null && r.sgHigh != null)
      ? (r.sgLow + r.sgHigh) / 2
      : (r.sgLow ?? r.sgHigh ?? null);
    const obs = r.publishedObservations || [];
    const pubMin = obs.length ? Math.min(...obs.map(o => o.carats)) : null;
    const pubMax = obs.length ? Math.max(...obs.map(o => o.carats)) : null;
    return {
      ...r,
      isRound,
      representativeSg,
      dimensionLabel: isRound ? `${formatMm(r.lengthMm)} mm` : `${formatMm(r.lengthMm)} × ${formatMm(r.widthMm)} mm`,
      cuttingTypeLabel: cuttingTypeLabel(r.cuttingType),
      commercialCategoryLabel: commercialCategoryLabel(r.commercialCategory),
      evidenceLabel: AVAILABILITY_LABELS[r.evidenceClass] || 'Unverified',
      publishedRange: pubMin !== null ? { min: pubMin, max: pubMax } : null,
      estimatorCut: r.estimatorCutName ? (CUT_BY_ID[r.estimatorCutName] || null) : null,
    };
  });

  const outlineShapes = ['All', ...[...new Set(records.map(r => r.outlineShape).filter(Boolean))].sort()];
  return {
    schema: raw.schema,
    generatedDate: raw.generatedDate || '',
    sourcesById,
    gemstones,
    gemstonesById,
    records,
    outlineShapes,
  };
}

/**
 * Exact port of `parseNaturalCalibratedQuery()` in `CalibratedCatalog.kt`.
 * Examples: "sapphire oval 8x6", "emerald 7 by 5", "ruby round 2.5 mm", "oval sapphire cabochon".
 */
export function parseNaturalCalibratedQuery(raw) {
  const cleaned = String(raw ?? '')
    .trim()
    .toLowerCase()
    .replace(/,/g, '.')
    .replace(/×/g, 'x')
    .replace(/ by /g, 'x');
  if (!cleaned) {
    return { raw, lengthMm: null, widthMm: null, diameterMm: null, cuttingTypeHint: null, textTokens: [] };
  }

  let remainder = cleaned;
  let lengthMm = null;
  let widthMm = null;
  let diameterMm = null;

  const pairMatch = /(\d+(?:\.\d+)?)\s*x\s*(\d+(?:\.\d+)?)\s*(?:mm)?/.exec(remainder);
  if (pairMatch) {
    const a = Number(pairMatch[1]);
    const b = Number(pairMatch[2]);
    if (Number.isFinite(a) && Number.isFinite(b) && a > 0 && b > 0) {
      lengthMm = Math.max(a, b);
      widthMm = Math.min(a, b);
      remainder = remainder.slice(0, pairMatch.index) + ' ' + remainder.slice(pairMatch.index + pairMatch[0].length);
    }
  } else {
    const singleMatch = /(?:^|[^a-z0-9.])(\d+(?:\.\d+)?)\s*(?:mm)?(?=$|[^a-z0-9.])/.exec(remainder);
    if (singleMatch) {
      const d = Number(singleMatch[1]);
      if (Number.isFinite(d) && d >= 0.4 && d <= 50.0) {
        diameterMm = d;
        remainder = remainder.slice(0, singleMatch.index) + ' ' + remainder.slice(singleMatch.index + singleMatch[0].length);
      }
    }
  }

  let cuttingTypeHint = null;
  if (remainder.includes('double cab') || remainder.includes('double-cab')) cuttingTypeHint = 'DoubleCabochon';
  else if (remainder.includes('cabochon') || /\bcab\b/.test(remainder)) cuttingTypeHint = 'Cabochon';
  else if (remainder.includes('rose cut') || remainder.includes('rosecut')) cuttingTypeHint = 'RoseCut';
  else if (remainder.includes('faceted')) cuttingTypeHint = 'Faceted';

  const stopWords = new Set(['mm', 'millimeter', 'millimeters', 'cut', 'stone', 'stones', 'gem', 'gemstone', 'calibrated']);
  const textTokens = remainder
    .replace(/cabochon/g, ' ')
    .replace(/\bcab\b/g, ' ')
    .replace(/faceted/g, ' ')
    .split(/[\s/·,-]+/)
    .map(s => s.trim())
    .filter(s => s && !stopWords.has(s));

  return { raw, lengthMm, widthMm, diameterMm, cuttingTypeHint, textTokens };
}

export function matchesCalibratedQuery(record, parsed, toleranceMm = 0) {
  const tol = Math.max(0, Number(toleranceMm) || 0) + 1e-6;
  if (parsed.cuttingTypeHint && record.cuttingType !== parsed.cuttingTypeHint) return false;

  if (parsed.lengthMm !== null && parsed.widthMm !== null) {
    if (Math.abs(record.lengthMm - parsed.lengthMm) > tol || Math.abs(record.widthMm - parsed.widthMm) > tol) return false;
  } else if (parsed.diameterMm !== null) {
    const matchRound = record.isRound && Math.abs(record.lengthMm - parsed.diameterMm) <= tol;
    const matchSq = record.lengthMm === record.widthMm && Math.abs(record.lengthMm - parsed.diameterMm) <= tol;
    if (!matchRound && !matchSq) return false;
  }

  if (!parsed.textTokens.length) return true;

  const hay = [
    record.gemstoneName, record.species, record.variety, record.originKind,
    record.outlineShape, record.cuttingStyle, record.cuttingTypeLabel,
    record.commercialCategoryLabel, (record.aliases || []).join(' '),
  ].join(' ').toLowerCase();

  return parsed.textTokens.every(tok => {
    if (tok === 'melee') return record.commercialCategory === 'Melee' || record.commercialCategory === 'MicroMelee';
    if (tok === 'micro' || tok === 'micromelee') return record.commercialCategory === 'MicroMelee';
    if (tok === 'emeraldcut') return String(record.cuttingStyle || '').toLowerCase() === 'emerald cut';
    return hay.includes(tok);
  });
}

export function filterCalibratedRecords(catalog, {
  query = '',
  gemstoneId = 'All',
  outlineShape = 'All',
  cuttingType = 'All',
  commercialCategory = 'All',
  toleranceMm = 0,
} = {}) {
  const parsed = parseNaturalCalibratedQuery(query);
  return catalog.records.filter(r => {
    if (gemstoneId !== 'All' && r.gemstoneId !== gemstoneId) return false;
    if (outlineShape !== 'All' && r.outlineShape !== outlineShape) return false;
    if (cuttingType !== 'All' && r.cuttingType !== cuttingType) return false;
    if (commercialCategory !== 'All' && r.commercialCategory !== commercialCategory) return false;
    return matchesCalibratedQuery(r, parsed, toleranceMm);
  });
}

/**
 * Exact port of `computeCalibratedEstimate()` in `CalibratedCatalog.kt`.
 * Strictly delegates to `weight-engine.js`; returns null if cut is Unverified or SG is missing.
 */
export function computeCalibratedEstimate(record, {
  depthPercentOverride = null,
  sgOverride = null,
  correctionPercent = 0,
} = {}) {
  const cut = record?.estimatorCut;
  if (!cut || cut.method === 'Unverified') return null;
  const depthPct = depthPercentOverride != null ? depthPercentOverride : record.assumedDepthPercent;
  if (!Number.isFinite(depthPct) || depthPct <= 5 || depthPct > 150) return null;
  const depthMm = record.widthMm * (depthPct / 100.0);

  const isDiamond = cut.method === 'AppraisalDiamond';
  const sg = isDiamond ? 3.52 : (sgOverride != null ? sgOverride : record.representativeSg);
  if (!Number.isFinite(sg) || sg <= 0) return null;

  const sgRange = (!isDiamond && sgOverride == null && record.sgLow != null && record.sgHigh != null && record.sgLow !== record.sgHigh)
    ? { low: record.sgLow, high: record.sgHigh }
    : null;

  const res = estimateWeight(cut, {
    length: record.lengthMm,
    width: record.widthMm,
    depth: depthMm,
    sg: isDiamond ? 1.0 : sg,
    correction: correctionPercent,
    sgRange,
  });
  if (!res.valid) return null;

  return {
    carats: res.estimate.carats,
    grams: res.estimate.grams,
    sgRange: res.estimate.range,
    depthMm,
    depthPercent: depthPct,
    cut,
    usedSg: sg,
    methodSource: WEIGHT_METHOD_SOURCES[cut.method] || null,
  };
}

/**
 * Exact port of `compareGemstonesAtGeometry()` in `CalibratedCatalog.kt`.
 */
export function compareGemstonesAtGeometry(catalog, {
  gemstoneIds,
  outlineShape,
  cuttingType = 'Faceted',
  lengthMm,
  widthMm,
  estimatorCutName,
  depthPercent,
}) {
  const baseCut = estimatorCutName ? (CUT_BY_ID[estimatorCutName] || null) : null;
  const depthMm = widthMm * (depthPercent / 100.0);

  return gemstoneIds.map(gid => {
    const gem = catalog.gemstonesById[gid];
    if (!gem) return null;
    const matchingRecs = catalog.records.filter(r =>
      r.gemstoneId === gid
      && r.outlineShape.toLowerCase() === String(outlineShape).toLowerCase()
      && r.cuttingType === cuttingType
      && Math.abs(r.lengthMm - lengthMm) < 0.01
      && Math.abs(r.widthMm - widthMm) < 0.01
    );
    const allObs = matchingRecs.flatMap(r => r.publishedObservations || []);
    const publishedMin = allObs.length ? Math.min(...allObs.map(o => o.carats)) : null;
    const publishedMax = allObs.length ? Math.max(...allObs.map(o => o.carats)) : null;
    const conflictFlag = matchingRecs.some(r => r.conflictFlag)
      || (publishedMin !== null && publishedMax !== null && (publishedMax - publishedMin) >= 0.05);

    const isDiamond = gid === 'diamond' || gid === 'lab_diamond';
    let effectiveCut = baseCut;
    if (baseCut && isDiamond) {
      if (outlineShape.toLowerCase() === 'round' && cuttingType === 'Faceted') effectiveCut = CUT_BY_ID.DiamondRound;
      else if (outlineShape.toLowerCase() === 'oval' && cuttingType === 'Faceted') effectiveCut = CUT_BY_ID.DiamondOval;
      else effectiveCut = null;
    }

    let calculated = null;
    if (effectiveCut && effectiveCut.method !== 'Unverified') {
      const isDiaModel = effectiveCut.method === 'AppraisalDiamond';
      const sg = gem.representativeSg;
      if (isDiaModel || sg != null) {
        const res = estimateWeight(effectiveCut, {
          length: lengthMm,
          width: widthMm,
          depth: depthMm,
          sg: isDiaModel ? 1.0 : sg,
          correction: 0,
          sgRange: (!isDiaModel && gem.sgLow != null && gem.sgHigh != null && gem.sgLow !== gem.sgHigh)
            ? { low: gem.sgLow, high: gem.sgHigh }
            : null,
        });
        if (res.valid) {
          calculated = {
            carats: res.estimate.carats,
            grams: res.estimate.grams,
            sgRange: res.estimate.range,
            depthMm,
            depthPercent,
            cut: effectiveCut,
            usedSg: isDiaModel ? 3.52 : sg,
          };
        }
      }
    }

    return {
      gemstone: gem,
      publishedMin,
      publishedMax,
      publishedCount: allObs.length,
      conflictFlag,
      calculated,
      evidenceLabel: matchingRecs[0]?.evidenceLabel || null,
    };
  }).filter(Boolean);
}

export const CALIBRATED_GEOMETRY_PRESETS = [
  { id: 'oval-8x6', label: 'Oval Faceted 8 × 6 mm (62%)', outlineShape: 'Oval', cuttingType: 'Faceted', lengthMm: 8, widthMm: 6, estimatorCutName: 'Oval', depthPercent: 62 },
  { id: 'round-65', label: 'Round Faceted 6.5 mm (61.5%)', outlineShape: 'Round', cuttingType: 'Faceted', lengthMm: 6.5, widthMm: 6.5, estimatorCutName: 'Round', depthPercent: 61.5 },
  { id: 'emerald-8x6', label: 'Emerald Cut 8 × 6 mm (65%)', outlineShape: 'Octagon', cuttingType: 'Faceted', lengthMm: 8, widthMm: 6, estimatorCutName: 'Emerald', depthPercent: 65 },
  { id: 'cushion-7x7', label: 'Square Cushion 7 × 7 mm (65%)', outlineShape: 'Cushion', cuttingType: 'Faceted', lengthMm: 7, widthMm: 7, estimatorCutName: 'SquareCushion', depthPercent: 65 },
  { id: 'oval-cab-10x8', label: 'Oval Cabochon 10 × 8 mm (52%)', outlineShape: 'Oval', cuttingType: 'Cabochon', lengthMm: 10, widthMm: 8, estimatorCutName: 'OvalCab', depthPercent: 52 },
];
