/**
 * MineralAtlas Web — Pearl Weight & Strand Calculation Engine
 * Exact read-only port of `PearlEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Conversion standards (GIA Pearls 2011 p. 155 & CIBJO 2020 p. 12):
 *   1 ct = 0.20 g | 1 g = 5.0 ct | 1 pearl grain = 0.25 ct = 0.05 g
 *   1 momme = 3.75 g = 18.75 ct | 1 kan = 1000 momme = 3750 g
 *   1 inch = 25.4 mm
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const GRAMS_PER_CARAT = 0.2;
export const CARATS_PER_GRAM = 5.0;
export const GRAINS_PER_CARAT = 4.0;
export const GRAMS_PER_MOMME = 3.75;
export const MOMME_PER_KAN = 1000.0;
export const MM_PER_INCH = 25.4;
const DROP_TAPER_FACTOR = 0.88;

export const PEARL_WEIGHT_SHAPES = [
  { id: 'Round', label: 'Round', needsWidth: false, needsDepth: false, formulaNote: 'Sphere: V = π·d³/6', approximateWarning: null },
  { id: 'NearRound', label: 'Near-round', needsWidth: true, needsDepth: false, formulaNote: 'Spheroid: V = π·d₁·d₂·d̄/6', approximateWarning: null },
  { id: 'Oval', label: 'Oval', needsWidth: true, needsDepth: true, formulaNote: 'Triaxial ellipsoid: V = π·L·W·D/6', approximateWarning: null },
  { id: 'Button', label: 'Button', needsWidth: false, needsDepth: true, formulaNote: 'Oblate spheroid: V = π·d²·h/6', approximateWarning: null },
  { id: 'Drop', label: 'Drop / Teardrop', needsWidth: true, needsDepth: false, formulaNote: 'Tapered rotational solid: V ≈ 0.88·π·W²·L/6', approximateWarning: 'Taper factor (0.88) is geometric approximation for symmetrical drops.' },
  { id: 'SemiBaroque', label: 'Semi-baroque', needsWidth: true, needsDepth: true, formulaNote: 'Ellipsoid approximation: V ≈ π·L·W·D/6', approximateWarning: 'Approximate model only — irregular contours require direct scale weighing.' },
  { id: 'Baroque', label: 'Baroque', needsWidth: true, needsDepth: true, formulaNote: 'Ellipsoid approximation: V ≈ π·L·W·D/6', approximateWarning: 'Rough geometric approximation only — weigh irregular baroque pearls directly.' },
];

export const PEARL_DENSITY_PRESETS = [
  { id: 'Akoya', label: 'Akoya Cultured (P. fucata)', sg: 2.73, rangeNote: '2.70–2.78' },
  { id: 'SouthSea', label: 'South Sea Cultured (P. maxima)', sg: 2.73, rangeNote: '2.65–2.78' },
  { id: 'Tahitian', label: 'Tahitian Cultured (P. margaritifera)', sg: 2.69, rangeNote: '2.61–2.78' },
  { id: 'Freshwater', label: 'Freshwater Cultured (H. cumingii)', sg: 2.72, rangeNote: '2.66–2.78' },
  { id: 'NaturalSaltwater', label: 'Natural Saltwater (P. radiata)', sg: 2.71, rangeNote: '2.66–2.78' },
  { id: 'ConchMelo', label: 'Conch / Melo Non-Nacreous', sg: 2.85, rangeNote: '2.80–2.87' },
  { id: 'Abalone', label: 'Abalone (Haliotis spp.)', sg: 2.68, rangeNote: '2.61–2.74' },
];

export const STRAND_SOLVE_MODES = [
  { id: 'LengthToCount', label: 'Length → Pearl Count' },
  { id: 'CountToLength', label: 'Count → Finished Length' },
  { id: 'LengthAndCountToDiameter', label: 'Length & Count → Diameter' },
];

export const STRAND_LENGTH_PRESETS = [
  { label: 'Collar 13"', inches: 13 },
  { label: 'Choker 16"', inches: 16 },
  { label: 'Princess 18"', inches: 18 },
  { label: 'Matinee 22"', inches: 22 },
  { label: 'Opera 32"', inches: 32 },
  { label: 'Rope 38"', inches: 38 },
];

export function getPearlShape(id) {
  return PEARL_WEIGHT_SHAPES.find(s => s.id === id) || PEARL_WEIGHT_SHAPES[0];
}

export function getPearlDensity(id) {
  return PEARL_DENSITY_PRESETS.find(d => d.id === id) || PEARL_DENSITY_PRESETS[0];
}

export function convertFromGrams(grams) {
  const safeG = Number.isFinite(grams) ? Math.max(0, grams) : 0;
  const carats = safeG * CARATS_PER_GRAM;
  const pearlGrains = carats * GRAINS_PER_CARAT;
  const momme = safeG / GRAMS_PER_MOMME;
  return {
    grams: safeG,
    carats,
    pearlGrains,
    momme,
    kan: momme / MOMME_PER_KAN,
  };
}

export function convertToGrams(value, unit) {
  if (!Number.isFinite(value) || value < 0) return null;
  switch (String(unit || '').toLowerCase()) {
    case 'g':
    case 'grams':
      return value;
    case 'ct':
    case 'carats':
      return value * GRAMS_PER_CARAT;
    case 'gr':
    case 'grains':
    case 'pearl grains':
      return (value / GRAINS_PER_CARAT) * GRAMS_PER_CARAT;
    case 'momme':
      return value * GRAMS_PER_MOMME;
    case 'kan':
      return value * GRAMS_PER_MOMME * MOMME_PER_KAN;
    default:
      return value;
  }
}

export function estimatePearlWeight({
  shapeId = 'Round',
  lengthOrDiameterMm,
  widthMm = lengthOrDiameterMm,
  depthMm = widthMm,
  sg = 2.73,
  stoneCount = 1,
}) {
  const shape = getPearlShape(shapeId);
  if (
    !Number.isFinite(lengthOrDiameterMm) || lengthOrDiameterMm <= 0 ||
    !Number.isFinite(sg) || sg <= 0.5 || sg > 10.0 ||
    !Number.isInteger(stoneCount) || stoneCount <= 0
  ) {
    return null;
  }
  const d1 = lengthOrDiameterMm;
  const d2 = shape.needsWidth ? Math.max(0.1, Number.isFinite(widthMm) ? widthMm : d1) : d1;
  let d3;
  if (shape.id === 'Round') d3 = d1;
  else if (shape.id === 'NearRound') d3 = (d1 + d2) / 2.0;
  else if (shape.id === 'Button') d3 = Math.max(0.1, Number.isFinite(depthMm) ? depthMm : d2);
  else if (shape.id === 'Drop') d3 = d2;
  else d3 = Math.max(0.1, Number.isFinite(depthMm) ? depthMm : d2);

  const baseEllipsoidMm3 = (Math.PI / 6.0) * d1 * d2 * d3;
  const volumeMm3 = shape.id === 'Drop' ? baseEllipsoidMm3 * DROP_TAPER_FACTOR : baseEllipsoidMm3;
  const gramsOne = (volumeMm3 / 1000.0) * sg;
  const perPearl = convertFromGrams(gramsOne);
  const total = convertFromGrams(gramsOne * stoneCount);

  const notes = [
    `Estimated weight via ${shape.formulaNote} at SG ${sg.toFixed(2)} (not a scale measurement).`,
  ];
  if (shape.approximateWarning) notes.push(shape.approximateWarning);
  notes.push('Drill holes, hollow cavities, bead-vs-nacre density differences, or mabe resin backings will alter actual measured mass.');

  return {
    perPearl,
    total,
    stoneCount,
    volumeMm3,
    sgUsed: sg,
    shape,
    isEstimated: true,
    notes,
  };
}

export function solveRoundDiameterMmFromGrams(grams, sg) {
  if (!Number.isFinite(grams) || grams <= 0 || !Number.isFinite(sg) || sg <= 0.5) return null;
  const volumeMm3 = (grams / sg) * 1000.0;
  return Math.cbrt((6.0 * volumeMm3) / Math.PI);
}

export function solveParcelCountFromWeight(totalGrams, diameterMm, sg) {
  const single = estimatePearlWeight({ shapeId: 'Round', lengthOrDiameterMm: diameterMm, sg, stoneCount: 1 });
  if (!single || !Number.isFinite(totalGrams) || totalGrams <= 0 || single.perPearl.grams <= 0) return null;
  return Math.max(1, Math.round(totalGrams / single.perPearl.grams));
}

export function classifyStrandLength(inches) {
  if (inches < 12.0) return 'Short / Choker-Collar (<12 in.)';
  if (inches <= 13.5) return 'Collar (12–13 in.)';
  if (inches <= 16.5) return 'Choker (14–16 in.)';
  if (inches <= 19.5) return 'Princess (17–19 in.)';
  if (inches <= 25.0) return 'Matinee (20–24 in.)';
  if (inches <= 36.0) return 'Opera (30–36 in.)';
  return 'Rope / Lariat (>36 in.)';
}

export function buildGraduatedDiameterSeries(count, centerMm, endMm, isGraduated) {
  if (count <= 0) return [];
  if (!isGraduated || count === 1 || Math.abs(centerMm - endMm) < 1e-6) {
    return Array.from({ length: count }, () => centerMm);
  }
  const mid = (count - 1) / 2.0;
  return Array.from({ length: count }, (_, idx) => {
    const t = mid === 0 ? 1.0 : 1.0 - Math.abs(idx - mid) / mid;
    return endMm + (centerMm - endMm) * t;
  });
}

export function calculateStrand({
  mode = 'LengthToCount',
  isGraduated = false,
  centerDiameterMm = 8.0,
  endDiameterMm = centerDiameterMm,
  targetLengthMm = 457.2,
  targetCountPerStrand = 55,
  claspLengthMm = 12.0,
  knotAllowanceMm = 0.4,
  strandCount = 1,
  sg = 2.73,
  multiStrandStepMm = 12.7,
}) {
  if (
    !Number.isInteger(strandCount) || strandCount < 1 || strandCount > 8 ||
    !Number.isFinite(claspLengthMm) || claspLengthMm < 0 ||
    !Number.isFinite(knotAllowanceMm) || knotAllowanceMm < 0 ||
    !Number.isFinite(sg) || sg <= 0.5 || sg > 10.0 ||
    !Number.isFinite(centerDiameterMm)
  ) {
    return null;
  }

  const safeCenter = Math.max(1.0, centerDiameterMm);
  const safeEnd = isGraduated
    ? Math.min(safeCenter, Math.max(1.0, Number.isFinite(endDiameterMm) ? endDiameterMm : safeCenter))
    : safeCenter;
  const avgDiam = (safeCenter + safeEnd) / 2.0;

  let solvedCenter;
  let solvedEnd;
  let countPerBaseStrand;

  if (mode === 'LengthToCount') {
    if (!Number.isFinite(targetLengthMm)) return null;
    const usableMm = targetLengthMm - claspLengthMm;
    if (usableMm <= safeEnd) return null;
    solvedCenter = safeCenter;
    solvedEnd = safeEnd;
    countPerBaseStrand = Math.max(1, Math.round((usableMm + knotAllowanceMm) / (avgDiam + knotAllowanceMm)));
  } else if (mode === 'CountToLength') {
    if (!Number.isInteger(targetCountPerStrand) || targetCountPerStrand < 1) return null;
    solvedCenter = safeCenter;
    solvedEnd = safeEnd;
    countPerBaseStrand = targetCountPerStrand;
  } else if (mode === 'LengthAndCountToDiameter') {
    if (!Number.isFinite(targetLengthMm) || !Number.isInteger(targetCountPerStrand) || targetCountPerStrand < 1) return null;
    const usableMm = targetLengthMm - claspLengthMm;
    if (usableMm <= 0) return null;
    const totalKnots = Math.max(0, targetCountPerStrand - 1) * knotAllowanceMm;
    const requiredAvg = (usableMm - totalKnots) / targetCountPerStrand;
    if (requiredAvg < 0.5) return null;
    if (isGraduated && safeCenter > safeEnd) {
      const ratio = safeEnd / safeCenter;
      solvedCenter = (2.0 * requiredAvg) / (1.0 + ratio);
      solvedEnd = solvedCenter * ratio;
    } else {
      solvedCenter = requiredAvg;
      solvedEnd = requiredAvg;
    }
    countPerBaseStrand = targetCountPerStrand;
  } else {
    return null;
  }

  const baseDiameters = buildGraduatedDiameterSeries(countPerBaseStrand, solvedCenter, solvedEnd, isGraduated);
  const basePearlSpanMm = baseDiameters.reduce((acc, v) => acc + v, 0);
  const baseKnotMm = Math.max(0, baseDiameters.length - 1) * knotAllowanceMm;
  const finishedBaseMm = basePearlSpanMm + baseKnotMm + claspLengthMm;

  let totalPearlsAll = 0;
  let totalGramsAll = 0;
  for (let s = 0; s < strandCount; s++) {
    const extraCount = s === 0 ? 0 : Math.round((s * multiStrandStepMm) / (avgDiam + knotAllowanceMm));
    const strandDiams = s === 0
      ? baseDiameters
      : buildGraduatedDiameterSeries(countPerBaseStrand + extraCount, solvedCenter, solvedEnd, isGraduated);
    totalPearlsAll += strandDiams.length;
    for (const d of strandDiams) {
      totalGramsAll += (((Math.PI / 6.0) * d * d * d) / 1000.0) * sg;
    }
  }

  const lengthIn = finishedBaseMm / MM_PER_INCH;
  const styleClassification = classifyStrandLength(lengthIn);
  const notes = [
    isGraduated
      ? `Symmetric graduated strand from ${solvedEnd.toFixed(1)} mm near clasp to ${solvedCenter.toFixed(1)} mm center pearl.`
      : `Uniform strand at ${solvedCenter.toFixed(1)} mm diameter (CIBJO: round stated sizes downwards).`,
    knotAllowanceMm > 0
      ? `Includes ${knotAllowanceMm.toFixed(2)} mm silk knot spacing across ${Math.max(0, countPerBaseStrand - 1)} intervals (${baseKnotMm.toFixed(1)} mm total).`
      : 'Unknotted calculation (0.0 mm knot allowance).',
  ];
  if (strandCount > 1) {
    notes.push(`${strandCount}-strand layout adds +${multiStrandStepMm.toFixed(1)} mm (+${(multiStrandStepMm / MM_PER_INCH).toFixed(2)} in.) drape per outer strand.`);
  }
  notes.push(`Estimated weight assumes spherical solid pearls at SG ${sg.toFixed(2)}; clasp metal weight is excluded.`);

  return {
    isGraduated,
    pearlCountPerStrand: countPerBaseStrand,
    strandCount,
    totalPearlCount: totalPearlsAll,
    finishedLengthMm: finishedBaseMm,
    finishedLengthCm: finishedBaseMm / 10.0,
    finishedLengthInches: lengthIn,
    claspLengthMm,
    knotAllowanceMm,
    totalKnotLengthMm: baseKnotMm,
    centerDiameterMm: solvedCenter,
    endDiameterMm: solvedEnd,
    pearlDiametersMm: baseDiameters,
    estimatedTotalWeight: convertFromGrams(totalGramsAll),
    styleClassification,
    notes,
  };
}
