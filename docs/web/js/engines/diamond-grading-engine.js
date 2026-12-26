/**
 * MineralAtlas Web — Diamond Grading, Proportions Geometry & LGD Screening Engine
 * Exact read-only port of `DiamondGradingEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Scientific Guardrails:
 * - Screen color bars are educational references only (NEVER calibrated grading masterstones).
 * - Proportion zone assessments are educational geometric references (NOT official GIA cut reports).
 * - Screening workflow uses non-probabilistic disposition tiers (Pass / Refer / Alert / Inconclusive).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { DIAMOND_GRADING_DATASET } from './wave4-data.js';

export { DIAMOND_GRADING_DATASET };

export function analyzeProportions(
  tablePct,
  crownAngleDeg,
  pavilionAngleDeg,
  girdlePct = 3.5,
  culetPct = 0.0,
) {
  const num = v => Number(v);
  if (![tablePct, crownAngleDeg, pavilionAngleDeg, girdlePct, culetPct].every(v => Number.isFinite(num(v)))) {
    return null;
  }

  const t = Math.min(75.0, Math.max(40.0, num(tablePct)));
  const ca = Math.min(46.0, Math.max(22.0, num(crownAngleDeg)));
  const pa = Math.min(46.0, Math.max(35.0, num(pavilionAngleDeg)));
  const g = Math.min(10.0, Math.max(1.0, num(girdlePct)));
  const c = Math.min(12.0, Math.max(0.0, num(culetPct)));

  const crownHeightPct = ((100.0 - t) / 2.0) * Math.tan((ca * Math.PI) / 180.0);
  const pavilionDepthPct = ((100.0 - c) / 2.0) * Math.tan((pa * Math.PI) / 180.0);
  const totalDepthPct = crownHeightPct + g + pavilionDepthPct;

  const opticalFeedback = [];
  if (pa < 40.0) opticalFeedback.push("Shallow pavilion angle (<40.0°): risk of light leakage / 'fisheye' girdle reflection.");
  if (pa > 41.6) opticalFeedback.push("Steep pavilion angle (>41.6°): risk of dark center 'nailhead' extinction.");
  if (ca < 31.5) opticalFeedback.push('Low crown angle (<31.5°): reduced dispersion (spectral fire).');
  if (ca > 36.5) opticalFeedback.push('High crown angle (>36.5°): elevated crown profile (typical of antique OEC/OMC or steep modern cuts).');
  if (t < 52.0) opticalFeedback.push('Small table (<52%): vintage/historic proportion profile (compare in Historical Cut Evolution).');
  if (t > 62.0) opticalFeedback.push('Wide table (>62%): prioritizes spread over crown fire.');
  if (totalDepthPct > 64.5) opticalFeedback.push('Deep total depth (>64.5%): stone faces up smaller than average for its carat weight.');
  if (totalDepthPct < 57.5) opticalFeedback.push('Shallow total depth (<57.5%): risk of light leakage across table.');
  if (c >= 3.0) opticalFeedback.push(`Visible open culet (${c.toFixed(1)}%): classic indicator of antique Old Mine / Old European cuts.`);
  if (!opticalFeedback.length) {
    opticalFeedback.push('Well-balanced crown/pavilion inverse relationship supporting strong brightness and fire.');
  }

  let educationalZone;
  if (t >= 52.0 && t <= 62.0 && ca >= 31.5 && ca <= 36.5 && pa >= 40.4 && pa <= 41.2 && totalDepthPct >= 58.0 && totalDepthPct <= 63.2 && g <= 5.0 && c <= 1.5) {
    educationalZone = 'Educational Zone: Excellent-Target Proportions (Balanced Light Return)';
  } else if (t >= 50.0 && t <= 64.0 && ca >= 30.0 && ca <= 37.5 && pa >= 40.0 && pa <= 41.8 && totalDepthPct >= 56.5 && totalDepthPct <= 64.5 && c <= 2.5) {
    educationalZone = 'Educational Zone: Very Good / Good Proportions';
  } else if (c >= 3.0 && t <= 53.0 && ca >= 36.0) {
    educationalZone = 'Historic / Antique Cut Profile (Old European / Old Mine Geometry)';
  } else {
    educationalZone = 'Educational Zone: Fair / Poor Optical Balance (Leakage or Extinction Risk)';
  }

  return {
    tablePct: t,
    crownAngle: ca,
    pavilionAngle: pa,
    girdlePct: g,
    culetPct: c,
    crownHeightPct,
    pavilionDepthPct,
    totalDepthPct,
    educationalZone,
    opticalFeedback,
  };
}

export function evaluateScreening(selectedSignalIds) {
  const ids = new Set(selectedSignalIds || []);
  if (ids.size === 0) {
    return {
      tier: 'idle',
      disposition: 'Awaiting Screening Observations',
      explanation: 'Select one or more observed optical, UV, physical, or screener signals above to evaluate disposition.',
      recommendedNextSteps: [
        'Step 1: Confirm stone is diamond (rule out CZ & Synthetic Moissanite via dual thermal/electrical + 10× doubling check).',
        'Step 2: Screen Type Ia vs. Type IIa (UV-transparency screener or 415.5 nm spectroscopy).',
        'Step 3: Refer ALL Type IIa, Type Ib, Type IIb, or anomalous SWUV/phosphorescence stones to FTIR/PL/DiamondView.',
      ],
    };
  }

  const simulantSet = ['sig_doubling_elec', 'sig_fails_thermal'];
  const lgdSet = ['sig_uv_transparent', 'sig_swuv_phospho', 'sig_magnetic_flux', 'sig_columnar_strain'];
  const naturalSet = ['sig_cape_415', 'sig_lwuv_blue', 'sig_tatami', 'sig_natural_xtals'];

  const simulantAlerts = simulantSet.filter(s => ids.has(s));
  const lgdTriggers = lgdSet.filter(s => ids.has(s));
  const naturalCues = naturalSet.filter(s => ids.has(s));

  if (simulantAlerts.length > 0) {
    return {
      tier: 'alert',
      disposition: 'ALERT — Diamond Simulant Indicators Detected',
      explanation:
        'Selected signals indicate non-diamond simulant behavior (Synthetic Moissanite if back-facet doubling + conductive; Cubic Zirconia/glass if thermal test fails & high SG).',
      recommendedNextSteps: [
        'Verify pavilion facet-edge doubling at an off-axis angle under 10× magnification (Moissanite DR 0.043).',
        'Cross-check millimeter weight estimate vs. actual carat weight (CZ weighs ~1.7× diamond for identical mm size).',
      ],
    };
  }

  if (lgdTriggers.length > 0) {
    const parts = [`One or more high-priority screening triggers detected (${lgdTriggers.length} trigger(s)).`];
    if (lgdTriggers.includes('sig_magnetic_flux')) {
      parts.push('Metallic flux/magnet response strongly flags HPHT lab-grown diamond.');
    }
    if (lgdTriggers.includes('sig_columnar_strain')) {
      parts.push('Columnar strain/graphitic pinpoints strongly flag CVD lab-grown diamond.');
    }
    if (lgdTriggers.includes('sig_uv_transparent')) {
      parts.push('Type IIa UV-transparency occurs in ~1–2% of natural diamonds AND in nearly all colorless CVD/HPHT lab-grown diamonds.');
    }
    return {
      tier: 'refer',
      disposition: 'REFER — Mandatory Laboratory Verification (Type IIa / Potential HPHT or CVD)',
      explanation: parts.join(' '),
      recommendedNextSteps: [
        'Submit to a recognized gemological laboratory for FTIR + Cryo-Photoluminescence (PL 737 nm SiV / 883 nm Ni) + DiamondView deep-UV imaging.',
        'Do NOT declare natural or lab-grown status from thermal testers or loupe inspection alone.',
      ],
    };
  }

  if (naturalCues.length >= 2) {
    return {
      tier: 'pass',
      disposition: 'PASS (Bench Screen) — Concordant Natural Type Ia Indicators',
      explanation:
        `Multiple concordant Type Ia indicators (${naturalCues.length} cues) align with natural diamond growth. Remember that natural Type Ia diamonds can still undergo HPHT or irradiation color treatments.`,
      recommendedNextSteps: [
        'Verify absence of laser drill holes (L) and fracture-filling flash effects under darkfield lighting.',
        'For high-value or fancy-colored stones, confirm natural color origin via an independent laboratory certificate.',
      ],
    };
  }

  return {
    tier: 'inconclusive',
    disposition: 'INCONCLUSIVE — Corroborate With Type IIa UV Screener',
    explanation: 'A single bench cue is insufficient to rule out modern CVD/HPHT lab-grown diamonds.',
    recommendedNextSteps: [
      'Run UV-transparency Type IIa screening and check SWUV vs. LWUV + phosphorescence in a darkened cabinet.',
      'Inspect under cross-polarized filters for natural tatami vs. CVD columnar strain.',
    ],
  };
}

export function formatProportionsCopyText(res) {
  if (!res) return '';
  return [
    'MineralAtlas Diamond Proportions & Cut Geometry Analysis',
    `Zone: ${res.educationalZone}`,
    `Table: ${res.tablePct.toFixed(1)}% | Crown Angle: ${res.crownAngle.toFixed(1)}° | Pavilion Angle: ${res.pavilionAngle.toFixed(1)}°`,
    `Girdle: ${res.girdlePct.toFixed(1)}% | Culet: ${res.culetPct.toFixed(1)}%`,
    `Computed Crown Height: ${res.crownHeightPct.toFixed(2)}% | Pavilion Depth: ${res.pavilionDepthPct.toFixed(2)}% | Total Depth: ${res.totalDepthPct.toFixed(2)}%`,
    'Optical Feedback:',
    ...res.opticalFeedback.map(n => `• ${n}`),
    'Note: Educational geometric reference only — not an official GIA cut grade.',
  ].join('\n');
}

export function formatScreeningCopyText(res, selectedLabels = []) {
  if (!res) return '';
  return [
    'MineralAtlas Diamond Types & LGD Screening Disposition',
    `Disposition: ${res.disposition}`,
    `Observed Signals (${selectedLabels.length}): ${selectedLabels.join('; ') || 'None'}`,
    `Assessment: ${res.explanation}`,
    'Recommended Next Steps:',
    ...res.recommendedNextSteps.map(s => `• ${s}`),
  ].join('\n');
}
