/**
 * MineralAtlas Web — Gemstone Weight Estimator Engine
 * Exact port of `WeightEstimator.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Published methods preserved verbatim:
 * - Carmona (Fall 1998, Gems & Gemology): W = L × W × D × SG × coeff × (1 + adj/100)
 * - GIA Appraisal Diamond (1988): W = ((L + W)/2)^2 × D × coeff × (1 + adj/100)
 * - GIA Appraisal Cabochon (1988): normal (0.0026) & shallow (0.0029), bulge adj 0% or 2–6%
 * - Spherical & Ellipsoidal geometric models: V = π/6 × L × W × D -> ct = (π/1200) × L × W × D × SG
 * - Exact Reverse Dimension Solver with forward consistency verification (< 1e-9).
 */

export const WEIGHT_METHODS = {
  Published: {
    id: 'Published',
    label: 'Carmona empirical coefficient',
    correctionMin: -25,
    correctionMax: 40,
    source: 'Charles I. Carmona, Gems & Gemology (Fall 1998)',
    limitation: 'Calibrated stones and specified outlines. Outline and profile departures require gemological judgment.',
  },
  AppraisalDiamond: {
    id: 'AppraisalDiamond',
    label: 'GIA appraisal diamond coefficient',
    correctionMin: 0,
    correctionMax: 10,
    source: 'GIA Weight Estimation Formulas, Gems & Jewelry Appraising p. 176 (1988)',
    limitation: 'Baseline assumes thin-to-medium girdle. Permitted thicker-girdle bands: 0%, 2–4%, or 5–10%.',
  },
  AppraisalCabochon: {
    id: 'AppraisalCabochon',
    label: 'GIA appraisal cabochon coefficient',
    correctionMin: 0,
    correctionMax: 6,
    source: 'GIA Weight Estimation Formulas, Gems & Jewelry Appraising p. 176 (1988)',
    limitation: 'Single domes only. Bulge adjustment: 0% or 2–6%. Double domes and sugarloaf profiles excluded.',
  },
  Sphere: {
    id: 'Sphere',
    label: 'Spherical volume approximation',
    correctionMin: 0,
    correctionMax: 0,
    source: 'Exact sphere volume V = πD³/6 (5 ct = 1 g)',
    limitation: 'Assumes smooth solid sphere of uniform density. Drill holes and cavities are excluded.',
  },
  Ellipsoid: {
    id: 'Ellipsoid',
    label: 'Ellipsoidal volume approximation',
    correctionMin: 0,
    correctionMax: 0,
    source: 'Exact ellipsoid volume V = πLWD/6 (5 ct = 1 g)',
    limitation: 'Assumes smooth solid ellipsoid of uniform density.',
  },
};

export const ESTIMATOR_CUTS = [
  { id: 'Round', label: 'Round brilliant (Colored stone)', outline: 'Round', style: 'Brilliant', coeff: 0.00200, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 60 },
  { id: 'Oval', label: 'Oval brilliant (Colored stone)', outline: 'Oval', style: 'Brilliant', coeff: 0.00210, method: 'Published', defaultRatio: 1.33, defaultDepthPct: 60 },
  { id: 'Cushion', label: 'Cushion brilliant', outline: 'Cushion', style: 'Brilliant', coeff: 0.00235, method: 'Published', defaultRatio: 1.20, defaultDepthPct: 65 },
  { id: 'SquareCushion', label: 'Square cushion', outline: 'Cushion', style: 'Brilliant', coeff: 0.00235, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 65 },
  { id: 'ElongatedCushion', label: 'Elongated cushion brilliant', outline: 'Cushion', style: 'Brilliant', coeff: 0.00235, method: 'Published', defaultRatio: 1.30, defaultDepthPct: 65 },
  { id: 'Emerald', label: 'Rectangular emerald cut', outline: 'Octagon', style: 'Step', coeff: 0.00270, method: 'Published', defaultRatio: 1.33, defaultDepthPct: 65 },
  { id: 'Radiant', label: 'Rectangular radiant', outline: 'Octagon', style: 'Mixed', coeff: 0.00260, method: 'Published', defaultRatio: 1.33, defaultDepthPct: 65 },
  { id: 'Princess', label: 'Rectangular princess with keel', outline: 'Rectangle', style: 'Brilliant', coeff: 0.00290, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 70 },
  { id: 'Pear', label: 'Pear shape', outline: 'Pear', style: 'Brilliant', coeff: 0.00200, method: 'Published', defaultRatio: 1.50, defaultDepthPct: 60 },
  { id: 'Heart', label: 'Heart with medium cleft', outline: 'Heart', style: 'Brilliant', coeff: 0.00195, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 60 },
  { id: 'SquareStep', label: 'Square step cut', outline: 'Square', style: 'Step', coeff: 0.00250, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 65 },
  { id: 'RectangleStep', label: 'Rectangular step cut with keel', outline: 'Rectangle', style: 'Step', coeff: 0.00300, method: 'Published', defaultRatio: 1.33, defaultDepthPct: 65 },
  { id: 'DiamondRound', label: 'Diamond round brilliant (GIA)', outline: 'Round', style: 'Brilliant', coeff: 0.00610, method: 'AppraisalDiamond', defaultRatio: 1.0, defaultDepthPct: 60 },
  { id: 'DiamondOval', label: 'Diamond oval brilliant (GIA)', outline: 'Oval', style: 'Brilliant', coeff: 0.00620, method: 'AppraisalDiamond', defaultRatio: 1.33, defaultDepthPct: 60 },
  { id: 'RoundCab', label: 'Round cabochon (Carmona)', outline: 'Round', style: 'Cabochon', coeff: 0.00270, method: 'Published', defaultRatio: 1.0, defaultDepthPct: 50 },
  { id: 'OvalCab', label: 'Oval cabochon (Carmona)', outline: 'Oval', style: 'Cabochon', coeff: 0.00270, method: 'Published', defaultRatio: 1.25, defaultDepthPct: 50 },
  { id: 'AppraisalRoundCab', label: 'Round cabochon (GIA appraisal)', outline: 'Round', style: 'Cabochon', coeff: 0.00260, method: 'AppraisalCabochon', defaultRatio: 1.0, defaultDepthPct: 50 },
  { id: 'AppraisalOvalCab', label: 'Oval cabochon (GIA appraisal)', outline: 'Oval', style: 'Cabochon', coeff: 0.00260, method: 'AppraisalCabochon', defaultRatio: 1.25, defaultDepthPct: 50 },
  { id: 'ShallowRoundCab', label: 'Shallow round cabochon (GIA)', outline: 'Round', style: 'Cabochon', coeff: 0.00290, method: 'AppraisalCabochon', defaultRatio: 1.0, defaultDepthPct: 35 },
  { id: 'ShallowOvalCab', label: 'Shallow oval cabochon (GIA)', outline: 'Oval', style: 'Cabochon', coeff: 0.00290, method: 'AppraisalCabochon', defaultRatio: 1.25, defaultDepthPct: 35 },
  { id: 'Bead', label: 'Spherical bead', outline: 'Round', style: 'Bead', coeff: null, method: 'Sphere', defaultRatio: 1.0, defaultDepthPct: 100 },
  { id: 'Pearl', label: 'Spherical pearl', outline: 'Round', style: 'Pearl', coeff: null, method: 'Sphere', defaultRatio: 1.0, defaultDepthPct: 100 },
  { id: 'OvalPearl', label: 'Oval pearl', outline: 'Oval', style: 'Pearl', coeff: null, method: 'Ellipsoid', defaultRatio: 1.25, defaultDepthPct: 100 },
];

export const GEMSTONE_SG_PRESETS = [
  { id: 'custom', name: 'Custom / Manual SG', species: null, sg: null, low: null, high: null },
  { id: 'diamond', name: 'Diamond', species: 'Diamond', sg: 3.52, low: 3.51, high: 3.53 },
  { id: 'ruby', name: 'Ruby (Corundum)', species: 'Corundum', sg: 4.00, low: 3.97, high: 4.05 },
  { id: 'sapphire', name: 'Sapphire (Corundum)', species: 'Corundum', sg: 4.00, low: 3.97, high: 4.05 },
  { id: 'emerald', name: 'Emerald (Beryl)', species: 'Beryl', sg: 2.72, low: 2.67, high: 2.78 },
  { id: 'aquamarine', name: 'Aquamarine / Morganite (Beryl)', species: 'Beryl', sg: 2.72, low: 2.68, high: 2.80 },
  { id: 'quartz', name: 'Quartz (Amethyst / Citrine / Rock Crystal)', species: 'Quartz', sg: 2.66, low: 2.65, high: 2.67 },
  { id: 'spinel', name: 'Spinel', species: 'Spinel', sg: 3.60, low: 3.58, high: 3.64 },
  { id: 'alexandrite', name: 'Alexandrite / Chrysoberyl', species: 'Chrysoberyl', sg: 3.73, low: 3.70, high: 3.75 },
  { id: 'topaz', name: 'Topaz', species: 'Topaz', sg: 3.53, low: 3.49, high: 3.57 },
  { id: 'tourmaline', name: 'Tourmaline', species: 'Tourmaline', sg: 3.06, low: 3.00, high: 3.12 },
  { id: 'tanzanite', name: 'Tanzanite (Zoisite)', species: 'Zoisite', sg: 3.35, low: 3.28, high: 3.38 },
  { id: 'peridot', name: 'Peridot (Olivine)', species: 'Olivine', sg: 3.34, low: 3.28, high: 3.48 },
  { id: 'almandine', name: 'Almandine Garnet', species: 'Garnet', sg: 4.05, low: 3.95, high: 4.20 },
  { id: 'pyrope', name: 'Pyrope Garnet', species: 'Garnet', sg: 3.75, low: 3.65, high: 3.87 },
  { id: 'spessartine', name: 'Spessartine Garnet', species: 'Garnet', sg: 4.15, low: 4.12, high: 4.20 },
  { id: 'tsavorite', name: 'Tsavorite / Grossular Garnet', species: 'Garnet', sg: 3.61, low: 3.57, high: 3.73 },
  { id: 'demantoid', name: 'Demantoid / Andradite Garnet', species: 'Garnet', sg: 3.85, low: 3.82, high: 3.88 },
  { id: 'zircon_high', name: 'Zircon (High)', species: 'Zircon', sg: 4.69, low: 4.60, high: 4.71 },
  { id: 'opal', name: 'Opal', species: 'Opal', sg: 2.15, low: 1.98, high: 2.25 },
  { id: 'jadeite', name: 'Jadeite', species: 'Jadeite', sg: 3.34, low: 3.30, high: 3.38 },
  { id: 'nephrite', name: 'Nephrite', species: 'Nephrite', sg: 2.95, low: 2.90, high: 3.03 },
  { id: 'turquoise', name: 'Turquoise', species: 'Turquoise', sg: 2.76, low: 2.60, high: 2.85 },
  { id: 'lapis', name: 'Lapis Lazuli', species: 'Aggregate', sg: 2.75, low: 2.50, high: 2.95 },
  { id: 'pearl', name: 'Pearl (Natural / Cultured)', species: 'Pearl', sg: 2.73, low: 2.60, high: 2.85 },
  { id: 'moissanite', name: 'Synthetic Moissanite', species: 'SiC', sg: 3.22, low: 3.21, high: 3.23 },
  { id: 'cz', name: 'Cubic Zirconia (CZ)', species: 'CZ', sg: 5.80, low: 5.60, high: 6.00 },
];

export function getCutById(id) {
  return ESTIMATOR_CUTS.find(c => c.id === id) || ESTIMATOR_CUTS[0];
}

export function getGemById(id) {
  return GEMSTONE_SG_PRESETS.find(g => g.id === id) || GEMSTONE_SG_PRESETS[0];
}

export function parsePositiveNumber(raw) {
  if (raw === null || raw === undefined) return null;
  const s = String(raw).trim().replace(',', '.');
  if (!/^[+-]?(?:\d+(?:\.\d+)?|\.\d+)$/.test(s)) return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
}

export function isDiameterBased(cut) {
  return cut.outline === 'Round';
}

export function estimateWeight(cut, spec) {
  const methodInfo = WEIGHT_METHODS[cut.method];
  if (!methodInfo) return { valid: false, reason: 'A validated calculation method is unavailable for this cut.' };

  const { length, width, depth, sg, correction = 0, sgRange = null } = spec;
  if (![length, width, depth].every(v => Number.isFinite(v) && v > 0 && v <= 1000)) {
    return { valid: false, reason: 'Enter positive dimensions up to 1,000 mm.' };
  }
  const diamondModel = cut.method === 'AppraisalDiamond';
  const effectiveSg = diamondModel ? 1.0 : sg;
  if (!Number.isFinite(effectiveSg) || effectiveSg <= 0 || effectiveSg > 30) {
    return { valid: false, reason: 'Enter a specific gravity above 0 and at most 30.' };
  }
  if (width > length) {
    return { valid: false, reason: 'Length must be the largest face-up dimension (Length ≥ Width).' };
  }
  if (cut.method === 'Sphere' && (length !== width || length !== depth)) {
    return { valid: false, reason: 'The spherical model requires one diameter for all three axes.' };
  }
  if (cut.method === 'Ellipsoid' && depth > length) {
    return { valid: false, reason: 'Use the longest axis as length for the ellipsoidal model.' };
  }
  if (!Number.isFinite(correction) || correction < methodInfo.correctionMin || correction > methodInfo.correctionMax) {
    return { valid: false, reason: `The selected method permits a manual adjustment from ${methodInfo.correctionMin}% to ${methodInfo.correctionMax}%.` };
  }
  if (cut.method === 'AppraisalDiamond' && correction !== 0 && !(correction >= 2 && correction <= 4) && !(correction >= 5 && correction <= 10)) {
    return { valid: false, reason: 'GIA diamond girdle adjustment permits 0%, 2–4%, or 5–10%.' };
  }
  if (cut.method === 'AppraisalCabochon' && correction !== 0 && !(correction >= 2 && correction <= 6)) {
    return { valid: false, reason: 'GIA cabochon bulge adjustment permits 0% or 2–6%.' };
  }

  const coeff = cut.coeff != null ? cut.coeff : (Math.PI / 1200.0);
  const avgDiam = (length + width) / 2.0;
  const base = diamondModel
    ? avgDiam * avgDiam * depth * coeff
    : length * width * depth * effectiveSg * coeff;
  const carats = base * (1.0 + correction / 100.0);
  if (!Number.isFinite(carats) || carats <= 0) {
    return { valid: false, reason: 'Calculated weight is outside supported range.' };
  }

  let range = null;
  if (sgRange && !diamondModel && sgRange.low != null && sgRange.high != null && sgRange.low !== sgRange.high) {
    range = {
      low: carats * (sgRange.low / effectiveSg),
      high: carats * (sgRange.high / effectiveSg),
    };
  }

  return {
    valid: true,
    base,
    carats,
    grams: carats * 0.2,
    grains: carats * 4.0,
    coeff,
    method: methodInfo,
    range,
  };
}

/**
 * Reverse Dimension Solver — exact port of `solveWeightDimensionsDetailed()` in `WeightEstimator.kt`.
 * unknown: 'Overall' | 'Depth' | 'Length' | 'Width'
 */
export function solveWeightDimensions(cut, unknown, targetCarats, known, ratio = 1.0, depthFraction = 0.6) {
  if (!Number.isFinite(targetCarats) || targetCarats <= 0) {
    return { valid: false, reason: 'Enter a positive target carat weight.' };
  }
  const round = isDiameterBased(cut);
  const sphere = cut.method === 'Sphere';
  if (sphere && unknown !== 'Overall') {
    return { valid: false, reason: 'Spherical models use a single diameter for all axes. Use Overall dimensions.' };
  }

  let seed;
  if (unknown === 'Overall') {
    const prop = round ? 1.0 : ratio;
    const dep = sphere ? 1.0 : depthFraction;
    if (!Number.isFinite(prop) || prop < 1.0) {
      return { valid: false, reason: 'Enter a length-to-width ratio of at least 1.0.' };
    }
    if (!Number.isFinite(dep) || dep <= 0) {
      return { valid: false, reason: 'Enter a positive depth percentage.' };
    }
    seed = { ...known, length: prop, width: 1.0, depth: dep };
  } else if (unknown === 'Depth') {
    seed = {
      ...known,
      width: round ? known.length : known.width,
      depth: Math.min(1.0, known.length),
    };
  } else if (unknown === 'Length') {
    seed = round
      ? { ...known, length: 1.0, width: 1.0 }
      : { ...known, length: Math.max(known.width, cut.method === 'Ellipsoid' ? known.depth : 0.0) };
  } else {
    seed = round
      ? { ...known, length: 1.0, width: 1.0 }
      : { ...known, width: known.length };
  }

  const seedEst = estimateWeight(cut, seed);
  if (!seedEst.valid) return { valid: false, reason: seedEst.reason };

  const multiplier = targetCarats / seedEst.carats;
  if (!Number.isFinite(multiplier) || multiplier <= 0) {
    return { valid: false, reason: 'Target weight is outside supported model range.' };
  }

  let solution;
  if (unknown === 'Overall') {
    const s = Math.cbrt(multiplier);
    solution = { ...seed, length: seed.length * s, width: seed.width * s, depth: seed.depth * s };
  } else if (unknown === 'Depth') {
    solution = { ...seed, depth: seed.depth * multiplier };
  } else if (round) {
    const d = Math.sqrt(multiplier);
    solution = { ...seed, length: d, width: d };
  } else if (cut.method === 'AppraisalDiamond') {
    const axisSum = (seed.length + seed.width) * Math.sqrt(multiplier);
    solution = unknown === 'Length'
      ? { ...seed, length: axisSum - seed.width }
      : { ...seed, width: axisSum - seed.length };
  } else if (unknown === 'Length') {
    solution = { ...seed, length: seed.length * multiplier };
  } else {
    solution = { ...seed, width: seed.width * multiplier };
  }

  const verify = estimateWeight(cut, solution);
  if (!verify.valid) return { valid: false, reason: verify.reason };
  if (Math.abs(verify.carats / targetCarats - 1.0) >= 1e-9) {
    return { valid: false, reason: 'Solved dimensions failed forward consistency verification.' };
  }

  return {
    valid: true,
    spec: solution,
    verifiedCarats: verify.carats,
    grams: verify.grams,
    ratio: solution.length / solution.width,
    depthPercent: (solution.depth / solution.width) * 100.0,
    method: verify.method,
  };
}
