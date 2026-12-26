/**
 * MineralAtlas Web — Optics Lab Engine (Absorption Spectra, UV Fluorescence & Refractometer)
 * Exact read-only port of `OpticsLabEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { OPTICS_LAB_DATASET, OPTICS_GEM_CATALOG } from './wave4-data.js';

export { OPTICS_LAB_DATASET, OPTICS_GEM_CATALOG };

export const REFRACTOMETER_MIN = 1.300;
export const REFRACTOMETER_CONTACT_LIQUID_LIMIT = 1.810;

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

/**
 * Maps wavelength (400–700 nm) to normalized horizontal coordinate [0..1].
 * Linear Diffraction Grating scale or Cauchy inverse-square Prism scale.
 */
export function wavelengthToPosition(wavelengthNm, prismScale) {
  const clamped = Math.min(700.0, Math.max(400.0, Number(wavelengthNm) || 400.0));
  if (!prismScale) {
    return (clamped - 400.0) / 300.0;
  }
  const invMin = 1.0 / (400.0 * 400.0);
  const invMax = 1.0 / (700.0 * 700.0);
  const invCur = 1.0 / (clamped * clamped);
  return Math.min(1.0, Math.max(0.0, (invMin - invCur) / (invMin - invMax)));
}

/** Approximate visible-light RGB hex for 400–700 nm spectroscope background rendering. */
export function wavelengthToHex(nm) {
  const w = Math.min(700, Math.max(380, Number(nm) || 550));
  let r = 0, g = 0, b = 0;
  if (w >= 380 && w < 440) { r = -(w - 440) / (440 - 380); b = 1; }
  else if (w >= 440 && w < 490) { g = (w - 440) / (490 - 440); b = 1; }
  else if (w >= 490 && w < 510) { g = 1; b = -(w - 510) / (510 - 490); }
  else if (w >= 510 && w < 580) { r = (w - 510) / (580 - 510); g = 1; }
  else if (w >= 580 && w < 645) { r = 1; g = -(w - 645) / (645 - 580); }
  else if (w >= 645 && w <= 700) { r = 1; }
  let factor = 1.0;
  if (w < 420) factor = 0.35 + 0.65 * (w - 380) / (420 - 380);
  else if (w > 660) factor = 0.35 + 0.65 * (700 - w) / (700 - 660);
  const toByte = c => Math.round(255 * Math.pow(Math.max(0, c * factor), 0.8));
  return '#' + [toByte(r), toByte(g), toByte(b)].map(v => v.toString(16).padStart(2, '0')).join('');
}

export function filterSpectra(
  query = '',
  targetWavelengthNm = null,
  toleranceNm = 8.0,
  dataset = OPTICS_LAB_DATASET,
) {
  const norm = normalize(query);
  const tokens = norm ? norm.split(' ').filter(Boolean) : [];
  const hasWl = targetWavelengthNm !== null && targetWavelengthNm !== '' && Number.isFinite(Number(targetWavelengthNm));
  const wlNum = hasWl ? Number(targetWavelengthNm) : null;
  const tol = Number.isFinite(Number(toleranceNm)) ? Math.max(0, Number(toleranceNm)) : 8.0;

  return dataset.spectra.filter(sp => {
    if (wlNum !== null) {
      const hitsWl = sp.features.some(f => {
        const halfSpan = (f.widthNm / 2.0) + tol;
        return Math.abs(f.wavelengthNm - wlNum) <= halfSpan;
      });
      if (!hitsWl) return false;
    }
    if (!tokens.length) return true;
    const hay = normalize(
      `${sp.gemName} ${sp.chromophore} ${sp.diagnosticSummary} ${sp.keyBenchNote} ${sp.features.map(f => f.wavelengthNm).join(' ')}`
    );
    return tokens.every(t => hay.includes(t));
  });
}

export function filterUvProfiles(
  {
    query = '',
    colorFilter = 'All',
    categoryFilter = 'All',
    chalkyOnly = false,
    phosphorescentOnly = false,
  } = {},
  dataset = OPTICS_LAB_DATASET,
) {
  const norm = normalize(query);
  const tokens = norm ? norm.split(' ').filter(Boolean) : [];
  const cfLow = String(colorFilter || 'All').toLowerCase();
  const catLow = String(categoryFilter || 'All').toLowerCase();

  return dataset.uvProfiles.filter(uv => {
    if (cfLow !== 'all' && String(uv.colorTag || '').toLowerCase() !== cfLow) return false;
    if (catLow !== 'all' && !String(uv.category || '').toLowerCase().includes(catLow)) return false;
    if (chalkyOnly && !uv.chalky) return false;
    if (phosphorescentOnly) {
      const p = String(uv.phosphorescence || '').trim().toLowerCase();
      if (!p || p === 'none') return false;
    }
    if (!tokens.length) return true;
    const hay = normalize(`${uv.gem} ${uv.category} ${uv.lwuv} ${uv.swuv} ${uv.phosphorescence} ${uv.diagnosticNote}`);
    return tokens.every(t => hay.includes(t));
  });
}

/**
 * Analyzes refractometer shadow-edge readings and rotation motion to compute
 * optic character, optic sign, birefringence (DR), and candidate gemstone matches.
 */
export function analyzeRefractometer(
  readingA,
  readingB,
  motion = 'one_const_one_moves_high',
  spotMode = false,
  gemstones = OPTICS_GEM_CATALOG,
) {
  const a = Number(readingA);
  const b = Number(readingB);
  if (!Number.isFinite(a) || !Number.isFinite(b)) return null;

  const clamp = v => Math.min(REFRACTOMETER_CONTACT_LIQUID_LIMIT, Math.max(REFRACTOMETER_MIN, v));
  const low = clamp(Math.min(a, b));
  const high = clamp(Math.max(a, b));
  const isOtl = motion === 'otl' || low >= 1.805;
  const dr = (isOtl || spotMode) ? 0.0 : Math.max(0.0, high - low);

  let opticDetermination = '';
  let opticSignExplanation = '';

  if (isOtl) {
    opticDetermination = 'Over-The-Limit (OTL ≥ 1.81)';
    opticSignExplanation =
      'Shadow edge sits at or above contact liquid (1.79–1.81). Use SG, polariscope, loupe doubling, dispersion & spectroscopy (candidates: Diamond, Moissanite, CZ, Zircon, Demantoid, Sphene, Sphalerite, Almandine/Spessartine).';
  } else if (spotMode || motion === 'spot') {
    opticDetermination = 'Spot Reading (Cabochon / Curved Surface, ±0.02)';
    opticSignExplanation =
      `Single hazy spot reading approximates average RI (~${low.toFixed(2)}); confirm SR vs. DR vs. AGG with polariscope.`;
  } else if (motion === 'single_constant' || dr < 0.0005) {
    opticDetermination = 'Isotropic (SR — Single Refraction)';
    opticSignExplanation =
      'Single constant shadow edge across 360° rotation indicates Isometric (cubic) crystal or amorphous glass/opal (or optic-axis cut of DR stone — check second facet!).';
  } else if (motion === 'one_const_one_moves_high') {
    opticDetermination = `Uniaxial Negative (−) · DR ${dr.toFixed(3)}`;
    opticSignExplanation =
      `High shadow edge stays constant (nω = ${high.toFixed(3)}) while lower edge moves (nε = ${low.toFixed(3)}) -> Uniaxial (−), e.g., Corundum, Beryl, Tourmaline.`;
  } else if (motion === 'one_const_one_moves_low') {
    opticDetermination = `Uniaxial Positive (+) · DR ${dr.toFixed(3)}`;
    opticSignExplanation =
      `Low shadow edge stays constant (nω = ${low.toFixed(3)}) while higher edge moves (nε = ${high.toFixed(3)}) -> Uniaxial (+), e.g., Quartz, Zircon, Benitoite.`;
  } else {
    opticDetermination = `Biaxial (DR ${dr.toFixed(3)})`;
    opticSignExplanation =
      `Both shadow edges move during rotation (nα = ${low.toFixed(3)}, nγ = ${high.toFixed(3)}). Determine (+) vs. (−) by comparing midpoint to intermediate nβ reading across multiple facet orientations.`;
  }

  let matchingGems = [];
  if (Array.isArray(gemstones)) {
    if (isOtl) {
      matchingGems = gemstones.filter(g => g.riMax >= 1.805);
    } else {
      const tol = (spotMode || motion === 'spot') ? 0.025 : 0.012;
      matchingGems = gemstones.filter(g => {
        const riMatch = !(high + tol < g.riMin || g.riMax + tol < low);
        const oc = String(g.opticCharacter || '').toUpperCase();
        let opticOk = true;
        if (spotMode || motion === 'spot') opticOk = true;
        else if (motion === 'single_constant') opticOk = oc.includes('SR') || oc.includes('AGG');
        else opticOk = oc.includes('DR');
        return riMatch && opticOk;
      });
    }
  }

  return {
    nLow: low,
    nHigh: high,
    birefringence: dr,
    isOtl,
    opticDetermination,
    opticSignExplanation,
    matchingGems,
  };
}

export function formatSpectrumCopyText(sp) {
  if (!sp) return '';
  const feats = sp.features.map(f => `${f.wavelengthNm} nm (${f.strength} ${f.kind}, w=${f.widthNm} nm)`).join('; ');
  return [
    `MineralAtlas Absorption Spectrum — ${sp.gemName}`,
    `Chromophore: ${sp.chromophore}`,
    `Diagnostic Summary: ${sp.diagnosticSummary}`,
    `Spectral Features: ${feats}`,
    `Bench Note: ${sp.keyBenchNote}`,
  ].join('\n');
}

export function formatRefractometerCopyText(analysis) {
  if (!analysis) return '';
  const gems = analysis.matchingGems.slice(0, 10).map(g => `${g.name} (${g.riMin.toFixed(3)}–${g.riMax.toFixed(3)} ${g.opticCharacter})`).join('; ');
  return [
    `MineralAtlas Refractometer Analysis`,
    `Determination: ${analysis.opticDetermination}`,
    `Readings: n_low = ${analysis.nLow.toFixed(3)}, n_high = ${analysis.nHigh.toFixed(3)}, DR = ${analysis.birefringence.toFixed(3)}`,
    `Explanation: ${analysis.opticSignExplanation}`,
    `Candidate Matches (${analysis.matchingGems.length}): ${gems || 'None within tolerance'}`,
  ].join('\n');
}
