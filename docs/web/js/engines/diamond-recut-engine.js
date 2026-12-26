/**
 * MineralAtlas Web — Scientifically Qualified Round Brilliant Diamond Recut & Yield Planner Engine
 * Exact read-only port of `DiamondRecutEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Scientific Safeguards (verbatim from Android):
 * - Every result is explicitly classified as CALCULATED, MODELED_ESTIMATE, or CANNOT_DETERMINE.
 * - Real-world manufacturing accuracy has NOT been empirically established.
 * - Balanced Proportions is a descriptive geometric configuration, NOT a laboratory cut grade guarantee.
 * - Round Brilliant diamonds only; never silently clamps volume-inconsistent ratios or density weights.
 * - Zero DOM dependencies. Pure ES module.
 */

export const RECUT_CONSTANTS = {
  DIAMOND_DENSITY_G_CM3: 3.52,
  CARAT_PER_MM3: 3.52 / 200.0, // 0.0176 ct/mm³
  POLYHEDRON_K57_FACTOR: 0.99806,
  GIA_EMPIRICAL_ROUND_FACTOR: 0.0061,
  SCOPE_MAX_OUT_OF_ROUND_PCT: 15.0,
  CONSISTENCY_DEPTH_REJECT_PTS: 4.5,
  CONSISTENCY_DEPTH_WARN_PTS: 2.0,
  CONSISTENCY_WEIGHT_RATIO_WARN_FRAC: 0.12,
  FLOAT_EPSILON: 1e-6,
  STANDARD_COMMERCIAL_THRESHOLDS_CT: [0.30, 0.50, 0.70, 0.90, 1.00, 1.50, 2.00, 3.00, 4.00, 5.00, 10.00],
  EMPIRICAL_LIMITATION_NOTICE:
    'Real-world manufacturing accuracy has not been empirically established. Modeled estimates and sensitivity ranges reflect the idealized meridional model and supplied tolerances only.',
  MODEL_NOT_3D_SCAN_NOTICE:
    'Idealized 2D meridional geometric model — NOT a physical 3D optical reconstruction of the individual diamond. Confirm actual cutting feasibility on a 3D scanner with a qualified cutter.',
  NO_GRADE_GUARANTEE_NOTICE:
    'Geometric target configurations do NOT predict or guarantee official GIA/AGS cut, color, or clarity grades.',
};

export const BALANCED_TARGET_DEFAULT = {
  kind: 'BALANCED_PROPORTIONS',
  displayName: 'Balanced Proportions (57% / 34.5° / 40.8° / 3.0% G)',
  tablePct: 57.0,
  crownAngleDeg: 34.5,
  pavilionAngleDeg: 40.8,
  girdlePct: 3.0,
  culetPct: 0.0,
  searchSpaceDisclosed: null,
};

export const DEFAULT_TOLERANCES = {
  dMinTolMm: 0.02,
  dMaxTolMm: 0.02,
  depthTolMm: 0.02,
  crownAngleTolDeg: 0.3,
  pavilionAngleTolDeg: 0.3,
  weightTolCt: 0.005,
};

export const RECUT_EXAM_OBSERVATIONS = [
  { key: 'feathers', label: 'Existing surface-reaching feathers', guidance: 'Verify orientation relative to {111} cleavage under 10×–40× magnification with a qualified cutter.' },
  { key: 'chips', label: 'Existing girdle or facet chips', guidance: 'Calipers cannot measure 3D chip geometry; physical 3D optical scanning is required before cutting.' },
  { key: 'cavities', label: 'Surface cavities', guidance: 'Open cavities can conceal irregular subsurface voids; specialist cutter inspection advised.' },
  { key: 'thin_girdle', label: 'Very thin / knife-edge girdle areas', guidance: 'Elevated edge-chipping risk during dopping and blocking.' },
  { key: 'durability', label: 'Durability or anomalous strain concerns', guidance: 'Inspect under crossed polarizers (polariscope) for severe internal strain before wheel work.' },
  { key: 'treatments', label: 'Treatment concerns (fracture filling / HPHT / laser)', guidance: 'Never heat or polish fracture-filled stones without prior specialist evaluation and disclosure.' },
  { key: 'repairs', label: 'Previous repairs or burn marks', guidance: 'Review prior thermal/mechanical history with cutter.' },
  { key: 'antique_preservation', label: 'Potential antique / historical cut preservation', guidance: 'Evaluate intact estate/collector market value before altering historic cut proportions.' },
];

export const OPTIONAL_RECUT_EXAMPLES = [
  {
    name: 'Steep Crown + Deep Pavilion (1.00 ct)',
    input: { weightCt: 1.00, dMinMm: 6.30, dMaxMm: 6.30, depthMm: 4.28, tablePct: 54.0, crownAngleDeg: 38.0, pavilionAngleDeg: 43.0, girdlePct: 4.0, culetPct: 1.5, stoneLabel: 'Example: High Crown + Deep Pavilion' },
  },
  {
    name: 'Shallow Crown + Shallow Pavilion (1.00 ct)',
    input: { weightCt: 1.00, dMinMm: 6.80, dMaxMm: 6.80, depthMm: 3.66, tablePct: 64.0, crownAngleDeg: 29.0, pavilionAngleDeg: 39.2, girdlePct: 3.0, culetPct: 0.0, stoneLabel: 'Example: Shallow / Shallow' },
  },
  {
    name: 'Shallow Crown + Deep Pavilion (1.00 ct)',
    input: { weightCt: 1.00, dMinMm: 6.45, dMaxMm: 6.45, depthMm: 4.16, tablePct: 60.0, crownAngleDeg: 32.0, pavilionAngleDeg: 43.5, girdlePct: 4.5, culetPct: 0.0, stoneLabel: 'Example: Shallow Crown + Deep Pavilion' },
  },
  {
    name: 'Out-of-Round Diamond (6.42 × 6.56 mm)',
    input: { weightCt: 1.00, dMinMm: 6.42, dMaxMm: 6.56, depthMm: 3.98, tablePct: 57.0, crownAngleDeg: 34.5, pavilionAngleDeg: 40.8, girdlePct: 3.0, culetPct: 0.0, stoneLabel: 'Example: Out-of-Round' },
  },
];

const DEG = Math.PI / 180;
const RAD = 180 / Math.PI;
const isFinitePos = v => typeof v === 'number' && Number.isFinite(v) && v > 0;
const isFiniteNonNeg = v => typeof v === 'number' && Number.isFinite(v) && v >= 0;
const round2 = v => Math.round((v + Number.EPSILON) * 100) / 100;
const round4 = v => Math.round((v + Number.EPSILON) * 10000) / 10000;

export function crownHeightPctFromAngle(tablePct, crownAngleDeg) {
  return 0.5 * (100.0 - tablePct) * Math.tan(crownAngleDeg * DEG);
}

export function crownAngleDegFromHeightPct(tablePct, crownHeightPct) {
  const denom = 0.5 * (100.0 - tablePct);
  if (denom <= 0 || !Number.isFinite(crownHeightPct) || crownHeightPct < 0) return Number.NaN;
  return Math.atan(crownHeightPct / denom) * RAD;
}

export function pavilionDepthPctFromAngle(culetPct, pavilionAngleDeg) {
  return 0.5 * (100.0 - culetPct) * Math.tan(pavilionAngleDeg * DEG);
}

export function pavilionAngleDegFromDepthPct(culetPct, pavilionDepthPct) {
  const denom = 0.5 * (100.0 - culetPct);
  if (denom <= 0 || !Number.isFinite(pavilionDepthPct) || pavilionDepthPct < 0) return Number.NaN;
  return Math.atan(pavilionDepthPct / denom) * RAD;
}

export function frustumVolumeMm3(r1, r2, h) {
  if (!Number.isFinite(r1) || !Number.isFinite(r2) || !Number.isFinite(h) || h <= 0 || r1 < 0 || r2 < 0) return 0;
  return (Math.PI * h / 3.0) * (r1 * r1 + r1 * r2 + r2 * r2);
}

export function shiftProfile(p, dz) {
  return {
    ...p,
    zTable: p.zTable + dz,
    zGirdleTop: p.zGirdleTop + dz,
    zGirdleBot: p.zGirdleBot + dz,
    zCulet: p.zCulet + dz,
  };
}

export function buildProfile(dMinMm, dMaxMm, tablePct, crownAngleDeg, pavilionAngleDeg, girdlePct, culetPct = 0) {
  const dAvg = 0.5 * (dMinMm + dMaxMm);
  const rG = dMinMm / 2.0;
  const rT = rG * (tablePct / 100.0);
  const rC = rG * (culetPct / 100.0);

  const chPct = crownHeightPctFromAngle(tablePct, crownAngleDeg);
  const pdPct = pavilionDepthPctFromAngle(culetPct, pavilionAngleDeg);
  const totPct = chPct + girdlePct + pdPct;

  const chMm = (chPct / 100.0) * dAvg;
  const gMm = (girdlePct / 100.0) * dAvg;
  const pdMm = (pdPct / 100.0) * dAvg;
  const totalDepthMm = chMm + gMm + pdMm;
  const halfG = gMm / 2.0;

  const vFrustum = frustumVolumeMm3(rT, rG, chMm) + (Math.PI * rG * rG * gMm) + frustumVolumeMm3(rG, rC, pdMm);
  const vEllip = vFrustum * (dMaxMm / dMinMm);
  const v57 = vEllip * RECUT_CONSTANTS.POLYHEDRON_K57_FACTOR;
  const wDensity = v57 * RECUT_CONSTANTS.CARAT_PER_MM3;

  return {
    diameterMinorMm: dMinMm,
    diameterMajorMm: dMaxMm,
    tablePct,
    crownAngleDeg,
    pavilionAngleDeg,
    girdlePct,
    culetPct,
    crownHeightPct: chPct,
    pavilionDepthPct: pdPct,
    totalDepthPct: totPct,
    crownHeightMm: chMm,
    girdleThickMm: gMm,
    pavilionDepthMm: pdMm,
    totalDepthMm,
    zTable: halfG + chMm,
    zGirdleTop: halfG,
    zGirdleBot: -halfG,
    zCulet: -halfG - pdMm,
    rTable: rT,
    rGirdle: rG,
    rCulet: rC,
    frustumVolumeMm3: vFrustum,
    ellipticalVolumeMm3: vEllip,
    polyhedron57VolumeMm3: v57,
    densityWeightCt: wDensity,
  };
}

export function validateTolerances(tol = DEFAULT_TOLERANCES) {
  const errs = [];
  if (!isFiniteNonNeg(tol.dMinTolMm) || tol.dMinTolMm > 0.5) errs.push('D_min tolerance must be between 0 and 0.50 mm.');
  if (!isFiniteNonNeg(tol.dMaxTolMm) || tol.dMaxTolMm > 0.5) errs.push('D_max tolerance must be between 0 and 0.50 mm.');
  if (!isFiniteNonNeg(tol.depthTolMm) || tol.depthTolMm > 0.5) errs.push('Depth tolerance must be between 0 and 0.50 mm.');
  if (!isFiniteNonNeg(tol.crownAngleTolDeg) || tol.crownAngleTolDeg > 3.0) errs.push('Crown angle tolerance must be between 0° and 3.0°.');
  if (!isFiniteNonNeg(tol.pavilionAngleTolDeg) || tol.pavilionAngleTolDeg > 3.0) errs.push('Pavilion angle tolerance must be between 0° and 3.0°.');
  if (!isFiniteNonNeg(tol.weightTolCt) || tol.weightTolCt > 0.25) errs.push('Weight tolerance must be between 0 and 0.25 ct.');
  return errs;
}

export function analyzeGeometry(input, mode = 'ADVANCED') {
  const errors = [];
  const warnings = [];
  const tol = input.tolerances || DEFAULT_TOLERANCES;

  if (!isFinitePos(input.weightCt) || input.weightCt > 500.0) errors.push('Enter a valid actual carat weight (0.01–500.00 ct).');
  if (!isFinitePos(input.dMinMm)) errors.push('Enter a valid positive minimum diameter D_min (mm).');
  if (!isFinitePos(input.dMaxMm)) errors.push('Enter a valid positive maximum diameter D_max (mm).');
  if (!isFinitePos(input.depthMm)) errors.push('Enter a valid positive total depth (mm).');
  if (isFinitePos(input.dMinMm) && isFinitePos(input.dMaxMm) && input.dMinMm > input.dMaxMm + 1e-9) {
    errors.push('Minimum diameter D_min cannot exceed maximum diameter D_max.');
  }
  if (mode === 'ADVANCED') errors.push(...validateTolerances(tol));

  if (errors.length) {
    return { classification: 'CANNOT_DETERMINE', valid: false, errors, warnings };
  }

  const { weightCt: w, dMinMm: dMin, dMaxMm: dMax, depthMm: depth } = input;
  const dAvg = 0.5 * (dMin + dMax);
  const outOfRoundPct = ((dMax - dMin) / dAvg) * 100.0;
  const measuredDepthPct = (depth / dAvg) * 100.0;

  if (outOfRoundPct > RECUT_CONSTANTS.SCOPE_MAX_OUT_OF_ROUND_PCT) {
    errors.push(`Out-of-roundness (${outOfRoundPct.toFixed(1)}%) exceeds this software's ${RECUT_CONSTANTS.SCOPE_MAX_OUT_OF_ROUND_PCT}% Round Brilliant scope threshold. Fancy-shape recutting is not supported.`);
  }
  if (measuredDepthPct < 38.0 || measuredDepthPct > 85.0) {
    errors.push(`Measured total depth (${measuredDepthPct.toFixed(1)}%) is outside the software's Round Brilliant geometry scope (38%–85%).`);
  }

  const giaEmpiricalWeightCt = RECUT_CONSTANTS.GIA_EMPIRICAL_ROUND_FACTOR * dAvg * dAvg * depth;
  const giaWeightRatio = giaEmpiricalWeightCt > 0 ? w / giaEmpiricalWeightCt : null;

  let geometricDepthPct = null;
  let depthConsistencyDiffPct = null;
  let crownHeightPct = null;
  let pavilionDepthPct = null;
  let originalProfile = null;
  let actualToModeledWeightRatio = null;
  let antiquePreservationAdvisory = null;

  if (!errors.length && mode === 'ADVANCED') {
    const hasAll = input.tablePct != null && input.crownAngleDeg != null && input.pavilionAngleDeg != null && input.girdlePct != null;
    if (hasAll) {
      const t = input.tablePct;
      const ca = input.crownAngleDeg;
      const pa = input.pavilionAngleDeg;
      const g = input.girdlePct;
      const c = input.culetPct ?? 0.0;

      if (!Number.isFinite(t) || t < 35 || t > 80) errors.push('Table % must be between 35% and 80%.');
      if (!Number.isFinite(ca) || ca < 18 || ca > 50) errors.push('Crown angle must be between 18° and 50°.');
      if (!Number.isFinite(pa) || pa < 32 || pa > 52) errors.push('Pavilion angle must be between 32° and 52°.');
      if (!Number.isFinite(g) || g < 0.3 || g > 14) errors.push('Girdle % must be between 0.3% and 14.0%.');
      if (!Number.isFinite(c) || c < 0 || c > 18 || c >= t) errors.push('Culet % must be between 0% and 18% (and smaller than Table %).');

      if (!errors.length) {
        const prof = buildProfile(dMin, dMax, t, ca, pa, g, c);
        crownHeightPct = prof.crownHeightPct;
        pavilionDepthPct = prof.pavilionDepthPct;
        geometricDepthPct = prof.totalDepthPct;
        depthConsistencyDiffPct = measuredDepthPct - prof.totalDepthPct;
        originalProfile = prof;
        actualToModeledWeightRatio = prof.densityWeightCt > 0 ? w / prof.densityWeightCt : null;

        if (Math.abs(depthConsistencyDiffPct) > RECUT_CONSTANTS.CONSISTENCY_DEPTH_REJECT_PTS) {
          errors.push(`Model-consistency check failed: measured Depth% (${measuredDepthPct.toFixed(2)}%) disagrees with CH%+G%+PD% (${prof.totalDepthPct.toFixed(2)}%) by ${depthConsistencyDiffPct >= 0 ? '+' : ''}${depthConsistencyDiffPct.toFixed(2)} percentage points (software rejection threshold: ±${RECUT_CONSTANTS.CONSISTENCY_DEPTH_REJECT_PTS} pts).`);
        } else if (Math.abs(depthConsistencyDiffPct) > RECUT_CONSTANTS.CONSISTENCY_DEPTH_WARN_PTS) {
          warnings.push(`Model-consistency advisory: depth residual is ${depthConsistencyDiffPct >= 0 ? '+' : ''}${depthConsistencyDiffPct.toFixed(2)} pts (software advisory threshold: ±${RECUT_CONSTANTS.CONSISTENCY_DEPTH_WARN_PTS} pts — check girdle uniformity or report rounding).`);
        }

        if (actualToModeledWeightRatio != null && Math.abs(actualToModeledWeightRatio - 1.0) > RECUT_CONSTANTS.CONSISTENCY_WEIGHT_RATIO_WARN_FRAC) {
          const pct = (actualToModeledWeightRatio - 1.0) * 100;
          warnings.push(`Model-consistency advisory: measured weight differs from density-based 57-facet modeled weight by ${pct >= 0 ? '+' : ''}${pct.toFixed(1)}% (software advisory threshold: ±12%). Verify actual geometry and compare both density-based and calibrated estimates carefully.`);
        }

        if ((t <= 53.0 && ca >= 37.0) || c >= 3.5) {
          antiquePreservationAdvisory = 'Advisory: Entered proportions resemble historic pre-modern cuts (small table, high crown, or open culet). Proportions alone cannot establish antique origin — evaluate intact antique market value before recutting.';
        }
      }
    }
  }

  return {
    classification: errors.length ? 'CANNOT_DETERMINE' : 'CALCULATED',
    valid: !errors.length,
    errors,
    warnings,
    dAvgMm: dAvg,
    outOfRoundPct,
    measuredDepthPct,
    giaEmpiricalWeightCt,
    giaWeightRatio,
    geometricDepthPct,
    depthConsistencyDiffPct,
    crownHeightPct,
    pavilionDepthPct,
    originalProfile,
    actualToModeledWeightRatio,
    antiquePreservationAdvisory,
  };
}

export function checkIdealizedContainment(orig, target, dNewMm) {
  const violations = [];
  if (!Number.isFinite(dNewMm) || dNewMm <= 0) {
    return { fitsInsideIdealizedModel: false, violatedRegions: ['Invalid target diameter.'], feasibleDeltaZMinMm: null, feasibleDeltaZMaxMm: null, bestPreviewDeltaZMm: 0 };
  }
  const rNew = dNewMm / 2.0;
  if (rNew > orig.rGirdle + 1e-9) {
    violations.push(`Target diameter (${dNewMm.toFixed(2)} mm) exceeds D_min (${orig.diameterMinorMm.toFixed(2)} mm).`);
  }

  const tFrac = target.tablePct / 100.0;
  const cFrac = (target.culetPct || 0) / 100.0;
  const rT = rNew * tFrac;
  const rC = rNew * cFrac;
  const ch = 0.5 * (1.0 - tFrac) * Math.tan(target.crownAngleDeg * DEG) * dNewMm;
  const pd = 0.5 * (1.0 - cFrac) * Math.tan(target.pavilionAngleDeg * DEG) * dNewMm;
  const halfG = 0.5 * (target.girdlePct / 100.0) * dNewMm;

  const origCrownSlope = orig.rGirdle > orig.rTable + 1e-9
    ? orig.crownHeightMm / (orig.rGirdle - orig.rTable)
    : Math.tan(orig.crownAngleDeg * DEG);
  const origPavSlope = orig.rGirdle > orig.rCulet + 1e-9
    ? orig.pavilionDepthMm / (orig.rGirdle - orig.rCulet)
    : Math.tan(orig.pavilionAngleDeg * DEG);

  const vertices = [
    ['Table edge', rT, halfG + ch],
    ['Upper girdle', rNew, halfG],
    ['Lower girdle', rNew, -halfG],
    ['Culet edge', rC, -halfG - pd],
  ];

  let dzMin = -Infinity;
  let dzMax = Infinity;
  let upperConflict = '';
  let lowerConflict = '';

  for (const [name, r, z] of vertices) {
    const uTable = orig.zTable - z;
    const uCrown = (orig.zGirdleTop + (orig.rGirdle - r) * origCrownSlope) - z;
    const u = Math.min(uTable, uCrown);
    if (u < dzMax) {
      dzMax = u;
      upperConflict = uCrown < uTable ? `${name} exceeds crown slope` : `${name} exceeds table height`;
    }

    const lCulet = orig.zCulet - z;
    const lPav = (orig.zGirdleBot - (orig.rGirdle - r) * origPavSlope) - z;
    const l = Math.max(lCulet, lPav);
    if (l > dzMin) {
      dzMin = l;
      lowerConflict = lPav > lCulet ? `${name} exceeds pavilion slope` : `${name} exceeds culet depth`;
    }
  }

  const bestPreviewDeltaZMm = (Number.isFinite(dzMin) && Number.isFinite(dzMax)) ? 0.5 * (dzMin + dzMax) : 0;
  if (dzMin > dzMax + 1e-9) {
    violations.push(`Containment conflict at D=${dNewMm.toFixed(2)} mm: ${upperConflict} while ${lowerConflict}.`);
  }
  const fits = violations.length === 0;
  return {
    fitsInsideIdealizedModel: fits,
    violatedRegions: violations,
    feasibleDeltaZMinMm: fits ? dzMin : null,
    feasibleDeltaZMaxMm: fits ? dzMax : null,
    bestPreviewDeltaZMm,
  };
}

export function solveMaxContainedDiameter(orig, target) {
  const atCap = checkIdealizedContainment(orig, target, orig.diameterMinorMm);
  let dStar;
  let dzStar;
  if (atCap.fitsInsideIdealizedModel) {
    dStar = orig.diameterMinorMm;
    dzStar = atCap.bestPreviewDeltaZMm;
  } else {
    let lo = 0.0;
    let hi = orig.diameterMinorMm;
    for (let i = 0; i < 64; i++) {
      const mid = 0.5 * (lo + hi);
      if (checkIdealizedContainment(orig, target, mid).fitsInsideIdealizedModel) lo = mid;
      else hi = mid;
    }
    const chk = checkIdealizedContainment(orig, target, lo);
    if (!chk.fitsInsideIdealizedModel || lo <= 0) return null;
    dStar = lo;
    dzStar = chk.bestPreviewDeltaZMm;
  }
  const profile = shiftProfile(
    buildProfile(dStar, dStar, target.tablePct, target.crownAngleDeg, target.pavilionAngleDeg, target.girdlePct, target.culetPct || 0),
    dzStar
  );
  return { dStar, dzStar, profile };
}

function computeModeledSensitivityRange(input, target, centralWeightCt, centralDiameterMm) {
  const tol = input.tolerances || DEFAULT_TOLERANCES;
  const { weightCt: w0, dMinMm: dMin0, dMaxMm: dMax0, tablePct: t0, crownAngleDeg: ca0, pavilionAngleDeg: pa0, girdlePct: g0 } = input;
  const c0 = input.culetPct ?? 0;

  const dMinSteps = tol.dMinTolMm > 0 ? [-tol.dMinTolMm, 0, tol.dMinTolMm] : [0];
  const dMaxSteps = tol.dMaxTolMm > 0 ? [-tol.dMaxTolMm, 0, tol.dMaxTolMm] : [0];
  const caSteps = tol.crownAngleTolDeg > 0 ? [-tol.crownAngleTolDeg, tol.crownAngleTolDeg] : [0];
  const paSteps = tol.pavilionAngleTolDeg > 0 ? [-tol.pavilionAngleTolDeg, tol.pavilionAngleTolDeg] : [0];
  const wSteps = tol.weightTolCt > 0 ? [-tol.weightTolCt, tol.weightTolCt] : [0];

  let lowW = centralWeightCt;
  let highW = centralWeightCt;
  let lowD = centralDiameterMm;
  let highD = centralDiameterMm;
  let validCount = 0;

  for (const ddMin of dMinSteps) {
    for (const ddMax of dMaxSteps) {
      const dMinP = dMin0 + ddMin;
      const dMaxP = dMax0 + ddMax;
      if (dMinP <= 0.5 || dMaxP < dMinP - 1e-9) continue;
      const dMaxValid = Math.max(dMinP, dMaxP);
      for (const dca of caSteps) {
        const caP = ca0 + dca;
        if (caP < 18 || caP > 50) continue;
        for (const dpa of paSteps) {
          const paP = pa0 + dpa;
          if (paP < 32 || paP > 52) continue;
          const origP = buildProfile(dMinP, dMaxValid, t0, caP, paP, g0, c0);
          const solP = solveMaxContainedDiameter(origP, target);
          if (!solP) continue;
          const ratioP = solP.profile.polyhedron57VolumeMm3 / origP.polyhedron57VolumeMm3;
          if (!Number.isFinite(ratioP) || ratioP <= 0 || ratioP > 1 + RECUT_CONSTANTS.FLOAT_EPSILON) continue;
          const cleanRatio = Math.min(1, ratioP);
          validCount++;
          lowD = Math.min(lowD, solP.dStar);
          highD = Math.max(highD, solP.dStar);
          for (const dw of wSteps) {
            const wP = w0 + dw;
            if (wP <= 0) continue;
            const estW = wP * cleanRatio;
            lowW = Math.min(lowW, estW);
            highW = Math.max(highW, estW);
          }
        }
      }
    }
  }

  return {
    label: 'Modeled Measurement Sensitivity Range',
    lowWeightCt: lowW,
    centralWeightCt,
    highWeightCt: highW,
    lowDiameterMm: lowD,
    highDiameterMm: highD,
    evaluatedValidPerturbations: validCount,
    notice: RECUT_CONSTANTS.EMPIRICAL_LIMITATION_NOTICE,
  };
}

export function validateTargetSpec(target) {
  const errs = [];
  if (!Number.isFinite(target.tablePct) || target.tablePct < 45 || target.tablePct > 72) errs.push('Target Table % must be between 45% and 72%.');
  if (!Number.isFinite(target.crownAngleDeg) || target.crownAngleDeg < 24 || target.crownAngleDeg > 42) errs.push('Target Crown Angle must be between 24° and 42°.');
  if (!Number.isFinite(target.pavilionAngleDeg) || target.pavilionAngleDeg < 37 || target.pavilionAngleDeg > 45) errs.push('Target Pavilion Angle must be between 37° and 45°.');
  if (!Number.isFinite(target.girdlePct) || target.girdlePct < 0.5 || target.girdlePct > 8.0) errs.push('Target Girdle % must be between 0.5% and 8.0%.');
  const c = target.culetPct ?? 0;
  if (!Number.isFinite(c) || c < 0 || c > 10 || c >= target.tablePct) errs.push('Target Culet % must be between 0% and 10% (and smaller than Target Table %).');
  return errs;
}

export function evaluateScenario(input, mode = 'ADVANCED', target = BALANCED_TARGET_DEFAULT) {
  const geom = analyzeGeometry(input, mode);
  if (!geom.valid) {
    return { kind: target.kind, displayName: target.displayName, classification: 'CANNOT_DETERMINE', reasonIfCannotDetermine: geom.errors.join(' '), originalMeasuredWeightCt: input.weightCt, geom };
  }
  const orig = geom.originalProfile;
  if (!orig) {
    return { kind: target.kind, displayName: target.displayName, classification: 'CANNOT_DETERMINE', reasonIfCannotDetermine: 'Original crown and pavilion geometry (Table %, Crown Angle, Pavilion Angle, Girdle %) is required in Advanced Mode to evaluate modeled containment.', originalMeasuredWeightCt: input.weightCt, geom };
  }
  const tErrs = validateTargetSpec(target);
  if (tErrs.length) {
    return { kind: target.kind, displayName: target.displayName, classification: 'CANNOT_DETERMINE', reasonIfCannotDetermine: tErrs.join(' '), originalMeasuredWeightCt: input.weightCt, geom };
  }

  const fullChk = checkIdealizedContainment(orig, target, orig.diameterMinorMm);
  const fullPreviewProf = shiftProfile(
    buildProfile(orig.diameterMinorMm, orig.diameterMinorMm, target.tablePct, target.crownAngleDeg, target.pavilionAngleDeg, target.girdlePct, target.culetPct || 0),
    fullChk.bestPreviewDeltaZMm
  );

  const sol = solveMaxContainedDiameter(orig, target);
  if (!sol) {
    return { kind: target.kind, displayName: target.displayName, classification: 'CANNOT_DETERMINE', reasonIfCannotDetermine: 'No valid centered circular target is contained inside the idealized meridional profile.', originalMeasuredWeightCt: input.weightCt, fullDiameterContainment: fullChk, originalProfile: orig, fullDiameterPreviewProfile: fullPreviewProf, geom };
  }

  const { dStar, dzStar, profile: inscribed } = sol;
  const rawVolRatio = inscribed.polyhedron57VolumeMm3 / orig.polyhedron57VolumeMm3;
  if (!Number.isFinite(rawVolRatio) || rawVolRatio <= 0 || rawVolRatio > 1 + RECUT_CONSTANTS.FLOAT_EPSILON) {
    return { kind: target.kind, displayName: target.displayName, classification: 'CANNOT_DETERMINE', reasonIfCannotDetermine: `Modeling inconsistency detected: inscribed target volume exceeded original modeled volume (ratio = ${rawVolRatio.toFixed(6)}). Result suppressed rather than silently clamped.`, originalMeasuredWeightCt: input.weightCt, geom };
  }

  const cleanRatio = Math.min(1, rawVolRatio);
  const origW = input.weightCt;
  const rawDensityW = inscribed.densityWeightCt;
  const calibratedW = origW * cleanRatio;
  const lossCt = origW - calibratedW;
  const retentionPct = cleanRatio * 100.0;
  const densityExceedsMeasuredWarning = rawDensityW > origW + 1e-4
    ? `Model disagreement: raw density-based target weight (${rawDensityW.toFixed(3)} ct) exceeds actual measured stone weight (${origW.toFixed(3)} ct) because the actual stone weighs less than its idealized volume model. Value is preserved un-clamped for diagnostic transparency.`
    : null;

  const sensitivityRange = computeModeledSensitivityRange(input, target, calibratedW, dStar);
  const limitations = [
    RECUT_CONSTANTS.MODEL_NOT_3D_SCAN_NOTICE,
    RECUT_CONSTANTS.NO_GRADE_GUARANTEE_NOTICE,
    RECUT_CONSTANTS.EMPIRICAL_LIMITATION_NOTICE,
  ];
  if (target.searchSpaceDisclosed) limitations.push(`Evaluated search space: ${target.searchSpaceDisclosed} (local grid maximum within selected bounds, not claimed as an unconstrained global optimum).`);
  if (densityExceedsMeasuredWarning) limitations.push(densityExceedsMeasuredWarning);

  return {
    kind: target.kind,
    displayName: target.displayName,
    classification: 'MODELED_ESTIMATE',
    targetSpec: target,
    maxModeledDiameterMm: dStar,
    modeledFinishedDepthMm: inscribed.totalDepthMm,
    optimalDeltaZMm: dzStar,
    originalMeasuredWeightCt: origW,
    rawDensityBasedWeightCt: rawDensityW,
    calibratedModeledWeightCt: calibratedW,
    densityExceedsMeasuredWarning,
    estimatedMaterialLossCt: lossCt,
    retentionPct,
    sensitivityRange,
    fullDiameterContainment: fullChk,
    originalProfile: orig,
    inscribedTargetProfile: inscribed,
    fullDiameterPreviewProfile: fullPreviewProf,
    limitations,
    geom,
  };
}

export function solveMaxModeledRetentionWithinSelectedProportions(
  input,
  mode = 'ADVANCED',
  tables = [54, 56, 58, 60],
  crownAngles = [33.0, 34.0, 34.5, 35.0, 35.5],
  pavilionAngles = [40.6, 40.8, 41.0, 41.2],
  girdles = [2.5, 3.0, 3.5],
) {
  const searchNote = `Table ${tables[0]}–${tables.at(-1)}%, CA ${crownAngles[0]}–${crownAngles.at(-1)}°, PA ${pavilionAngles[0]}–${pavilionAngles.at(-1)}°, Girdle ${girdles[0]}–${girdles.at(-1)}%, Total Depth 59.0–63.0%`;
  const geom = analyzeGeometry(input, mode);
  if (!geom.valid || !geom.originalProfile) {
    return evaluateScenario(input, mode, { ...BALANCED_TARGET_DEFAULT, kind: 'MAX_RETENTION_SELECTED', displayName: 'Maximum Modeled Retention Within Selected Proportions', searchSpaceDisclosed: searchNote });
  }
  const orig = geom.originalProfile;
  let bestVol = -1;
  let bestSpec = null;
  for (const t of tables) {
    for (const ca of crownAngles) {
      for (const pa of pavilionAngles) {
        for (const g of girdles) {
          const depthSum = crownHeightPctFromAngle(t, ca) + g + pavilionDepthPctFromAngle(0, pa);
          if (depthSum < 59.0 || depthSum > 63.0) continue;
          const cand = {
            kind: 'MAX_RETENTION_SELECTED',
            displayName: `Max Modeled Retention (${t}% / ${ca.toFixed(1)}° / ${pa.toFixed(1)}° / ${g.toFixed(1)}% G)`,
            tablePct: t,
            crownAngleDeg: ca,
            pavilionAngleDeg: pa,
            girdlePct: g,
            culetPct: 0.0,
            searchSpaceDisclosed: searchNote,
          };
          const sol = solveMaxContainedDiameter(orig, cand);
          if (sol && sol.profile.polyhedron57VolumeMm3 > bestVol) {
            bestVol = sol.profile.polyhedron57VolumeMm3;
            bestSpec = cand;
          }
        }
      }
    }
  }
  return evaluateScenario(input, mode, bestSpec || { ...BALANCED_TARGET_DEFAULT, kind: 'MAX_RETENTION_SELECTED', displayName: 'Maximum Modeled Retention Within Selected Proportions', searchSpaceDisclosed: searchNote });
}

export function analyzeCommercialThreshold(originalWeightCt, thresholdCt, scenario = null) {
  if (!isFinitePos(originalWeightCt) || !isFinitePos(thresholdCt)) {
    return { thresholdCt: thresholdCt || 0, arithmeticClass: 'CANNOT_DETERMINE', modeledCrossingClass: 'CANNOT_DETERMINE', thresholdExceedsOriginalWeight: false, summary: 'Enter both a valid original diamond weight and a positive commercial threshold.' };
  }
  if (thresholdCt > originalWeightCt + 1e-9) {
    return {
      thresholdCt,
      arithmeticClass: 'CALCULATED',
      modeledCrossingClass: 'CALCULATED',
      originalWeightCt,
      thresholdExceedsOriginalWeight: true,
      maxAllowableLossCt: 0,
      requiredRetentionPct: (thresholdCt / originalWeightCt) * 100,
      modeledWeightCt: scenario?.calibratedModeledWeightCt ?? null,
      modeledDistanceCt: scenario?.calibratedModeledWeightCt != null ? scenario.calibratedModeledWeightCt - thresholdCt : null,
      modeledCrossesBelow: true,
      sensitivityRangeCrosses: false,
      summary: `Impossible to reach or preserve ${thresholdCt.toFixed(2)} ct through material removal — original stone weighs ${originalWeightCt.toFixed(2)} ct.`,
    };
  }
  const maxAllowableLossCt = originalWeightCt - thresholdCt;
  const requiredRetentionPct = (thresholdCt / originalWeightCt) * 100;
  const modeledW = scenario?.calibratedModeledWeightCt;
  const sens = scenario?.sensitivityRange;
  if (modeledW == null || scenario.classification !== 'MODELED_ESTIMATE') {
    return {
      thresholdCt,
      arithmeticClass: 'CALCULATED',
      modeledCrossingClass: 'CANNOT_DETERMINE',
      originalWeightCt,
      thresholdExceedsOriginalWeight: false,
      maxAllowableLossCt,
      requiredRetentionPct,
      summary: `Preserving ${thresholdCt.toFixed(2)} ct allows at most ${maxAllowableLossCt.toFixed(3)} ct loss (requires ≥ ${requiredRetentionPct.toFixed(2)}% retention). Switch to Advanced Mode to model threshold crossing.`,
    };
  }
  const dist = modeledW - thresholdCt;
  const crosses = modeledW < thresholdCt;
  const sensCrosses = Boolean(sens && sens.lowWeightCt < thresholdCt && sens.highWeightCt >= thresholdCt);
  const summary = crosses
    ? `Modeled finished weight (${modeledW.toFixed(3)} ct) drops ${Math.abs(dist).toFixed(3)} ct BELOW the ${thresholdCt.toFixed(2)} ct threshold.`
    : sensCrosses
      ? `Modeled finished weight (${modeledW.toFixed(3)} ct) is above ${thresholdCt.toFixed(2)} ct, but the Modeled Measurement Sensitivity Range (${sens.lowWeightCt.toFixed(3)}–${sens.highWeightCt.toFixed(3)} ct) crosses the threshold.`
      : `Modeled finished weight (${modeledW.toFixed(3)} ct) sits +${dist.toFixed(3)} ct above ${thresholdCt.toFixed(2)} ct (does not guarantee physical retention without 3D scan).`;
  return {
    thresholdCt,
    arithmeticClass: 'CALCULATED',
    modeledCrossingClass: 'MODELED_ESTIMATE',
    originalWeightCt,
    thresholdExceedsOriginalWeight: false,
    maxAllowableLossCt,
    requiredRetentionPct,
    modeledWeightCt: modeledW,
    modeledDistanceCt: dist,
    modeledCrossesBelow: crosses,
    sensitivityRangeCrosses: sensCrosses,
    summary,
  };
}

export function evaluateFinancials(input) {
  const errors = [];
  if (!isFinitePos(input.originalWeightCt)) errors.push('Enter a valid original diamond weight.');
  if (!isFinitePos(input.finishedWeightCt)) errors.push('No valid expected finished weight available.');
  else if (isFinitePos(input.originalWeightCt) && input.finishedWeightCt > input.originalWeightCt + 1e-6) {
    errors.push(`Expected finished weight (${input.finishedWeightCt.toFixed(3)} ct) cannot exceed original weight (${input.originalWeightCt.toFixed(3)} ct).`);
  }
  if (!isFinitePos(input.originalMarketPricePerCtUsd)) errors.push('Enter a positive original market price per carat (USD).');
  if (!isFinitePos(input.expectedFinishedPricePerCtUsd)) errors.push('Enter a positive expected finished price per carat (USD).');
  const origDisc = input.originalDiscountPct ?? 0;
  const finDisc = input.expectedFinishedDiscountPct ?? 0;
  if (origDisc < -100 || finDisc < -100) errors.push('Price adjustment percentage cannot be below -100%.');
  const expFields = [
    ['Recutting cost', input.recuttingCostUsd ?? 0],
    ['Laboratory fee', input.laboratoryFeeUsd ?? 0],
    ['Shipping cost', input.shippingCostUsd ?? 0],
    ['Insurance cost', input.insuranceCostUsd ?? 0],
    ['Other expenses', input.otherExpensesUsd ?? 0],
  ];
  for (const [name, amt] of expFields) {
    if (!isFiniteNonNeg(amt)) errors.push(`${name} cannot be negative.`);
  }
  if (input.originalAcquisitionCostUsd != null && !isFiniteNonNeg(input.originalAcquisitionCostUsd)) {
    errors.push('Acquisition cost cannot be negative.');
  }
  if (errors.length) return { classification: 'CANNOT_DETERMINE', errors };

  const effOrigPerCt = round2(input.originalMarketPricePerCtUsd * (1 + origDisc / 100));
  const effFinPerCt = round2(input.expectedFinishedPricePerCtUsd * (1 + finDisc / 100));
  if (effOrigPerCt <= 0 || effFinPerCt <= 0) {
    return { classification: 'CANNOT_DETERMINE', errors: ['Effective net price per carat after adjustment must be strictly positive.'] };
  }

  const origVal = round2(input.originalWeightCt * effOrigPerCt);
  const finVal = round2(input.finishedWeightCt * effFinPerCt);
  const totalExp = round2(expFields.reduce((s, [, v]) => s + v, 0));
  const netMarketImprovementUsd = round2(finVal - origVal - totalExp);
  const tradingProfitVsAcquisitionUsd = input.originalAcquisitionCostUsd != null
    ? round2(finVal - input.originalAcquisitionCostUsd - totalExp)
    : null;
  const breakEvenFinishedPricePerCtUsd = round2((origVal + totalExp) / input.finishedWeightCt);
  const breakEvenFinishedWeightCt = round4((origVal + totalExp) / effFinPerCt);
  const mktBasis = origVal + totalExp;
  const roiVsOriginalMarketPct = mktBasis > 0 ? round2((netMarketImprovementUsd / mktBasis) * 100) : null;
  const roiVsAcquisitionPct = (input.originalAcquisitionCostUsd != null && tradingProfitVsAcquisitionUsd != null && (input.originalAcquisitionCostUsd + totalExp) > 0)
    ? round2((tradingProfitVsAcquisitionUsd / (input.originalAcquisitionCostUsd + totalExp)) * 100)
    : null;

  return {
    classification: 'CALCULATED',
    errors: [],
    effectiveOriginalNetPerCtUsd: effOrigPerCt,
    effectiveFinishedNetPerCtUsd: effFinPerCt,
    originalMarketValueUsd: origVal,
    expectedFinishedMarketValueUsd: finVal,
    totalExpensesUsd: totalExp,
    netMarketImprovementUsd,
    tradingProfitVsAcquisitionUsd,
    breakEvenFinishedPricePerCtUsd,
    breakEvenFinishedWeightCt,
    roiVsOriginalMarketPct,
    roiVsAcquisitionPct,
    netImprovementLowSensitivityUsd: isFinitePos(input.sensitivityLowWeightCt) ? round2(input.sensitivityLowWeightCt * effFinPerCt - origVal - totalExp) : null,
    netImprovementHighSensitivityUsd: isFinitePos(input.sensitivityHighWeightCt) ? round2(input.sensitivityHighWeightCt * effFinPerCt - origVal - totalExp) : null,
  };
}
