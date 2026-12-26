/**
 * MineralAtlas Web — Colored Stone Clarity Types (Type I/II/III) & Cutting Quality Engine
 * Exact read-only port of `ColoredStoneClarityEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { COLORED_STONE_CLARITY_DATASET } from './wave4-data.js';

export { COLORED_STONE_CLARITY_DATASET };

export const BULGE_LEVELS = ['None', 'Slight', 'Moderate', 'Heavy'];
export const SYMMETRY_LEVELS = ['Excellent', 'Good', 'Fair', 'Poor'];
export const POLISH_LEVELS = ['Excellent', 'Good', 'Fair', 'Poor'];
export const CUT_STYLES = ['Precision / Custom', 'Fine Commercial', 'Native / Weight-Retention'];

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

export function findClarityTypeForGem(query = '', typeFilter = 'All', dataset = COLORED_STONE_CLARITY_DATASET) {
  const norm = normalize(query);
  const out = [];
  for (const ct of dataset.clarityTypes) {
    if (typeFilter !== 'All' && ct.type !== typeFilter) continue;
    for (const gem of ct.gemstones) {
      if (!norm || normalize(gem).includes(norm) || normalize(ct.type).includes(norm)) {
        out.push({ gem, profile: ct });
      }
    }
  }
  return out;
}

/**
 * Transparent qualitative assessment of colored stone cutting quality — zero arbitrary numeric grade score.
 */
export function evaluateCuttingQuality({
  windowingPct = 10,
  extinctionPct = 15,
  bulgeLevel = 'Slight',
  symmetryLevel = 'Good',
  polishLevel = 'Good',
  cutStyle = 'Fine Commercial',
} = {}) {
  const win = Math.min(100, Math.max(0, Math.round(Number(windowingPct) || 0)));
  const ext = Math.min(100, Math.max(0, Math.round(Number(extinctionPct) || 0)));
  const brillianceEstimatePct = Math.min(100, Math.max(0, 100 - win - ext));

  const findings = [];
  const benchRecommendations = [];

  if (win >= 35) {
    findings.push(`Pronounced windowing (${win}%): pavilion facets cut shallower than the gemstone's critical angle leak light straight through the stone.`);
    benchRecommendations.push('Verify gemstone critical angle in Critical Angle Calculator; recutting can close the window at a carat weight cost.');
  } else if (win >= 15) {
    findings.push(`Moderate windowing (${win}%): partial see-through zone visible face-up, common in commercial/native weight-retention cuts.`);
  } else {
    findings.push(`Minimal to no windowing (${win}%): pavilion angles properly exceed critical angle.`);
  }

  if (ext >= 40) {
    findings.push(`Heavy extinction (${ext}%): dark lifeless zones caused by overly steep pavilion angles or over-dark bodytone.`);
    benchRecommendations.push('Evaluate face-up color in diffused daylight; consider lighter-tone rough or shallower pavilion geometry.');
  } else if (ext >= 20) {
    findings.push(`Moderate extinction (${ext}%): noticeable dark patches in portions of the face-up pattern.`);
  } else {
    findings.push(`Low extinction (${ext}%): bright, lively light return across face-up area.`);
  }

  if (bulgeLevel === 'Moderate' || bulgeLevel === 'Heavy') {
    findings.push(`${bulgeLevel} pavilion bulge: hidden excess weight below the girdle makes the stone face up smaller per carat (apply bulge factor in Weight Estimator!).`);
    benchRecommendations.push('Measure exact L × W × D mm dimensions — judge value by face-up millimeter spread rather than carat weight alone.');
  }
  if (symmetryLevel === 'Fair' || symmetryLevel === 'Poor') {
    findings.push(`${symmetryLevel} outline/profile symmetry (off-center culet, uneven shoulders, or wavy girdle): may require custom seat cutting during setting.`);
  }
  if (polishLevel === 'Fair' || polishLevel === 'Poor') {
    findings.push(`${polishLevel} polish (drag lines or facet-junction abrasion): light repolish can noticeably sharpen luster.`);
  }

  let qualitativeSummary;
  if (
    brillianceEstimatePct >= 70 &&
    win <= 10 &&
    ext <= 20 &&
    (bulgeLevel === 'None' || bulgeLevel === 'Slight') &&
    (symmetryLevel === 'Excellent' || symmetryLevel === 'Good')
  ) {
    qualitativeSummary = `Fine / Precision Optical Return (~${brillianceEstimatePct}% active return; well-controlled windowing & extinction)`;
  } else if (brillianceEstimatePct >= 45 && win <= 30 && ext <= 35) {
    qualitativeSummary = `Good Commercial Cut Balance (~${brillianceEstimatePct}% active return; typical trade compromise between color, spread & weight)`;
  } else {
    qualitativeSummary = `Compromised Optical Balance (~${brillianceEstimatePct}% active return — significant windowing, extinction, or bulge trade-offs)`;
  }

  if (!benchRecommendations.length) {
    benchRecommendations.push('Strong optical balance — verify face-up color and durability before setting.');
  }

  return {
    windowingPct: win,
    extinctionPct: ext,
    brillianceEstimatePct,
    bulgeLevel,
    symmetryLevel,
    polishLevel,
    cutStyle,
    qualitativeSummary,
    findings,
    benchRecommendations,
  };
}

export function formatCuttingQualityCopyText(res) {
  if (!res) return '';
  return [
    'MineralAtlas Colored Stone Cutting Quality Evaluation',
    `Summary: ${res.qualitativeSummary}`,
    `Active Brilliance Return: ~${res.brillianceEstimatePct}% | Windowing: ${res.windowingPct}% | Extinction: ${res.extinctionPct}%`,
    `Pavilion Bulge: ${res.bulgeLevel} | Symmetry: ${res.symmetryLevel} | Polish: ${res.polishLevel} | Cut Style: ${res.cutStyle}`,
    'Optical Findings:',
    ...res.findings.map(f => `• ${f}`),
    'Bench Recommendations:',
    ...res.benchRecommendations.map(r => `• ${r}`),
  ].join('\n');
}
