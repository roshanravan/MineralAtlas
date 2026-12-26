/**
 * MineralAtlas Web — Pure Scientific & Gemological Calculation Engine
 * Exact read-only port of:
 *   - `GemCalculations.kt` (Hydrostatic SG, Birefringence, UnitFamily / convertUnit)
 *   - `ProfessionalScientificTools.kt` (Critical Angle, Parcel Weight)
 *   - `ScientificEnhancementsEngine.kt` (Kell/Tanaka water density, Optical Surface Physics,
 *      CODATA 2018/2022 Spectroscopy & Raman kinematics, Melee Sieve Table #000–#20)
 * from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { ESTIMATOR_GEMS, decimal, positive, parseWeightNumber } from './weight-engine.js';

// ── Exact CODATA 2018/2022 constants ──
export const HC_EV_NM = 1239.841984;
export const CM1_PER_EV = 8065.543937;
export const C_THZ_NM = 299792.458;

// ── Hydrostatic Specific Gravity (GemCalculations.kt + ScientificEnhancementsEngine.kt) ──
export function hydrostaticGravity(air, immersed, liquid = 1.0) {
  if (!positive(air) || !positive(immersed) || immersed >= air || !positive(liquid)) return null;
  const sg = liquid / (1 - immersed / air);
  return positive(sg) ? sg : null;
}

/**
 * Kell (1975) / Tanaka precision distilled-water density (g/cm³) from 10 °C to 35 °C.
 */
export function waterDensityAtCelsius(tempC) {
  const t = Math.min(35.0, Math.max(10.0, tempC));
  const raw = 1.0 - ((t + 288.9414) / (508929.2 * (t + 68.12963))) * Math.pow(t - 3.9863, 2);
  return Math.min(1.0, Math.max(0.994, raw));
}

export const HEAVY_LIQUID_PRESETS = [
  { name: 'Distilled Water (20 °C)', short: '20°C (0.9982)', sg: 0.9982, safetyNote: 'Standard hydrostatic immersion liquid (safe, non-toxic).' },
  { name: 'Distilled Water (25 °C)', short: '25°C (0.9970)', sg: 0.9970, safetyNote: 'Warm room hydrostatic immersion correction (-0.12% vs. 20 °C).' },
  { name: 'Saturated Salt Water', short: 'Salt 1.08', sg: 1.0800, safetyNote: 'Safe amber (~1.08) vs. plastic/copal float-sink screening.' },
  { name: 'Sodium Polytungstate (SPT)', short: 'SPT 2.89', sg: 2.8900, safetyNote: 'Non-toxic heavy liquid alternative (~2.85–3.10 SG; quartz floats, beryl/calcite near neutral).' },
  { name: 'Bromoform (Ref Only)', short: 'Bromoform 2.89*', sg: 2.8900, safetyNote: 'CAUTION: Toxic & volatile — fume hood & PPE required; reference benchmark only.' },
  { name: 'Methylene Iodide (Ref Only)', short: 'MI 3.32*', sg: 3.3200, safetyNote: 'CAUTION: Toxic & light-sensitive — fume hood & PPE required; reference benchmark only.' },
];

export const VERIFIED_GRAVITY_REFERENCES = [
  { mineral: 'Diamond', low: 3.52, high: 3.52, source: 'GIA laboratory reference' },
  { mineral: 'Corundum', low: 4.00, high: 4.03, source: 'GIA measured Winza ruby and sapphire samples' },
];

export function matchGravityCatalog(gravity, tolerance) {
  if (!positive(gravity) || !Number.isFinite(tolerance) || tolerance < 0) return { verified: [], catalog: [] };
  const lo = gravity - tolerance;
  const hi = gravity + tolerance;
  const verified = VERIFIED_GRAVITY_REFERENCES.filter(r => r.high >= lo && r.low <= hi);
  const catalog = ESTIMATOR_GEMS.filter(g => g.sg && g.sg.high >= lo && g.sg.low <= hi);
  return { verified, catalog };
}

// ── Birefringence (GemCalculations.kt) ──
export function birefringence(low, high) {
  if (!Number.isFinite(low) || !Number.isFinite(high)) return null;
  if (low < 1.0 || low > 5.0 || high < low || high > 5.0) return null;
  return Math.abs(high - low);
}

// ── Critical Angle & Optical Surface Physics (ProfessionalScientificTools.kt + ScientificEnhancementsEngine.kt) ──
export function criticalAngle(incident, transmitted = 1.0) {
  if (!Number.isFinite(incident) || !Number.isFinite(transmitted)) return null;
  if (incident < 1.0 || incident > 5.0 || transmitted < 1.0 || transmitted >= incident) return null;
  return (Math.asin(transmitted / incident) * 180.0) / Math.PI;
}

export function analyzeOpticalSurface(incidentRi, transmittedRi = 1.0) {
  if (!Number.isFinite(incidentRi) || !Number.isFinite(transmittedRi)) return null;
  if (incidentRi < 1.01 || incidentRi > 5.0 || transmittedRi < 1.0 || transmittedRi >= incidentRi) return null;
  const critical = (Math.asin(transmittedRi / incidentRi) * 180.0) / Math.PI;
  const brewster = (Math.atan(incidentRi / transmittedRi) * 180.0) / Math.PI;
  const ratio = (incidentRi - transmittedRi) / (incidentRi + transmittedRi);
  const reflectancePct = ratio * ratio * 100.0;
  let lusterClass;
  if (incidentRi >= 2.20) lusterClass = 'Adamantine (high surface brilliance, e.g., Diamond, Moissanite, Demantoid/Zircon high end)';
  else if (incidentRi >= 1.85) lusterClass = 'Sub-Adamantine (strong luster, e.g., High Zircon, Sphene, Demantoid)';
  else if (incidentRi >= 1.65) lusterClass = 'Sub-Adamantine to Vitreous (bright polish, e.g., Corundum, Spinel, Garnet, Tanzanite)';
  else if (incidentRi >= 1.50) lusterClass = 'Vitreous (classic glass-like polish, e.g., Beryl, Quartz, Tourmaline, Topaz)';
  else lusterClass = 'Low Vitreous to Sub-Vitreous / Waxy (e.g., Opal, Fluorite)';
  const minPavilionWindowFreeDeg = Math.min(48.0, critical + 2.0);
  const lapidaryGuidance =
    `Pavilion main angles below ${critical.toFixed(1)}° leak light (windowing). ` +
    `Precision faceting typically starts ≥ ${minPavilionWindowFreeDeg.toFixed(1)}° (often ~40°–43° for corundum/beryl/quartz to balance tilt & brilliance).`;
  return {
    incidentRi,
    transmittedRi,
    criticalAngleDeg: critical,
    brewsterAngleDeg: brewster,
    fresnelReflectancePct: reflectancePct,
    lusterClass,
    minPavilionWindowFreeDeg,
    lapidaryGuidance,
  };
}

// ── Unit Converter (GemCalculations.kt) ──
export const UNIT_FAMILIES = [
  {
    id: 'Mass',
    label: 'Mass',
    units: [
      { label: 'ct', grams: 0.2, scale: 0.0002, zero: 0 },
      { label: 'g', grams: 1, scale: 0.001, zero: 0 },
      { label: 'mg', grams: 0.001, scale: 1e-6, zero: 0 },
      { label: 'µg', grams: 0.000001, scale: 1e-9, zero: 0 },
      { label: 'gr', grams: 0.06479891, scale: 0.00006479891, zero: 0 },
      { label: 'oz t', grams: 31.1034768, scale: 0.0311034768, zero: 0 },
      { label: 'dwt', grams: 1.55517384, scale: 0.00155517384, zero: 0 },
      { label: 'kg', grams: 1000, scale: 1.0, zero: 0 },
      { label: 'point', grams: 0.002, scale: 0.000002, zero: 0 },
      { label: 'oz av', grams: 28.349523125, scale: 0.028349523125, zero: 0 },
      { label: 'lb av', grams: 453.59237, scale: 0.45359237, zero: 0 },
      { label: 'lb t', grams: 373.2417216, scale: 0.3732417216, zero: 0 },
    ],
  },
  {
    id: 'Length',
    label: 'Length',
    units: [
      { label: 'mm', scale: 0.001, zero: 0 },
      { label: 'cm', scale: 0.01, zero: 0 },
      { label: 'm', scale: 1.0, zero: 0 },
      { label: 'in', scale: 0.0254, zero: 0 },
      { label: 'µm', scale: 1e-6, zero: 0 },
      { label: 'nm', scale: 1e-9, zero: 0 },
      { label: 'Å', scale: 1e-10, zero: 0 },
    ],
  },
  {
    id: 'Density',
    label: 'Density',
    units: [
      { label: 'g/cm³', scale: 1000.0, zero: 0 },
      { label: 'kg/m³', scale: 1.0, zero: 0 },
    ],
  },
  {
    id: 'Temperature',
    label: 'Temperature',
    units: [
      { label: '°C', scale: 1.0, zero: -273.15 },
      { label: '°F', scale: 5.0 / 9.0, zero: -459.67 },
      { label: 'K', scale: 1.0, zero: 0.0 },
    ],
  },
];

export function convertUnit(value, fromUnit, toUnit) {
  if (!fromUnit || !toUnit || !Number.isFinite(value)) return null;
  if (value < fromUnit.zero) return null;
  if (fromUnit.label === toUnit.label) return value;
  if (fromUnit.grams !== undefined && toUnit.grams !== undefined) {
    const out = (value * fromUnit.grams) / toUnit.grams;
    return Number.isFinite(out) ? out : null;
  }
  const out = (((value - fromUnit.zero) * fromUnit.scale) / toUnit.scale) + toUnit.zero;
  return Number.isFinite(out) ? out : null;
}

// ── Melee & Parcel Weight (ProfessionalScientificTools.kt + ScientificEnhancementsEngine.kt) ──
export const MELEE_SIEVE_TABLE = [
  { sieve: '#000', minMm: 0.70, maxMm: 0.80, approxCt: 0.0025 },
  { sieve: '#00', minMm: 0.80, maxMm: 0.90, approxCt: 0.0040 },
  { sieve: '#0', minMm: 0.90, maxMm: 1.00, approxCt: 0.0050 },
  { sieve: '#1', minMm: 1.00, maxMm: 1.10, approxCt: 0.0065 },
  { sieve: '#2', minMm: 1.10, maxMm: 1.20, approxCt: 0.0080 },
  { sieve: '#3', minMm: 1.20, maxMm: 1.30, approxCt: 0.0100 },
  { sieve: '#4', minMm: 1.30, maxMm: 1.40, approxCt: 0.0125 },
  { sieve: '#5', minMm: 1.40, maxMm: 1.50, approxCt: 0.0150 },
  { sieve: '#6', minMm: 1.50, maxMm: 1.60, approxCt: 0.0180 },
  { sieve: '#6.5', minMm: 1.60, maxMm: 1.70, approxCt: 0.0200 },
  { sieve: '#7', minMm: 1.70, maxMm: 1.80, approxCt: 0.0240 },
  { sieve: '#7.5', minMm: 1.80, maxMm: 1.90, approxCt: 0.0280 },
  { sieve: '#8', minMm: 1.90, maxMm: 2.00, approxCt: 0.0330 },
  { sieve: '#8.5', minMm: 2.00, maxMm: 2.10, approxCt: 0.0380 },
  { sieve: '#9', minMm: 2.10, maxMm: 2.20, approxCt: 0.0430 },
  { sieve: '#9.5', minMm: 2.20, maxMm: 2.30, approxCt: 0.0500 },
  { sieve: '#10', minMm: 2.30, maxMm: 2.40, approxCt: 0.0560 },
  { sieve: '#10.5', minMm: 2.40, maxMm: 2.50, approxCt: 0.0630 },
  { sieve: '#11', minMm: 2.50, maxMm: 2.60, approxCt: 0.0700 },
  { sieve: '#11.5', minMm: 2.60, maxMm: 2.70, approxCt: 0.0800 },
  { sieve: '#12', minMm: 2.70, maxMm: 2.80, approxCt: 0.0900 },
  { sieve: '#13', minMm: 2.80, maxMm: 3.00, approxCt: 0.1050 },
  { sieve: '#14', minMm: 3.00, maxMm: 3.10, approxCt: 0.1150 },
  { sieve: '#15', minMm: 3.10, maxMm: 3.20, approxCt: 0.1250 },
  { sieve: '#16', minMm: 3.20, maxMm: 3.40, approxCt: 0.1450 },
  { sieve: '#17', minMm: 3.40, maxMm: 3.60, approxCt: 0.1750 },
  { sieve: '#18', minMm: 3.60, maxMm: 3.80, approxCt: 0.2000 },
  { sieve: '#19', minMm: 3.80, maxMm: 4.00, approxCt: 0.2400 },
  { sieve: '#20', minMm: 4.00, maxMm: 4.10, approxCt: 0.2650 },
].map(e => ({ ...e, midMm: (e.minMm + e.maxMm) / 2.0 }));

export function parcelWeight(lines) {
  if (!Array.isArray(lines) || lines.length === 0) return null;
  let total = 0;
  let totalStones = 0;
  for (const line of lines) {
    if (!Number.isInteger(line.count) || line.count < 1 || line.count > 1_000_000 || !positive(line.carats)) {
      return null;
    }
    total += line.count * line.carats;
    totalStones += line.count;
  }
  return positive(total) ? { totalCarats: total, totalGrams: total * 0.2, totalStones } : null;
}

// ── Spectroscopy Units & Raman Kinematics (ScientificEnhancementsEngine.kt) ──
export const OPTICAL_CENTER_PRESETS = [
  { id: 'dia_raman', name: 'Diamond First-Order Raman', gemstone: 'Diamond', wavelengthNm: null, ramanShiftCm1: 1332.0, notes: 'Diagnostic sp3 C–C Raman peak (1332 cm⁻¹)' },
  { id: 'dia_n3', name: 'N3 Center (Cape)', gemstone: 'Diamond (Type Ia)', wavelengthNm: 415.2, ramanShiftCm1: null, notes: '415.2 nm (2.985 eV) zero-phonon line in natural Type Ia' },
  { id: 'dia_nv0', name: 'NV⁰ Center', gemstone: 'Diamond', wavelengthNm: 575.0, ramanShiftCm1: null, notes: '575 nm neutral nitrogen-vacancy PL center' },
  { id: 'dia_nv_neg', name: 'NV⁻ Center', gemstone: 'Diamond', wavelengthNm: 637.0, ramanShiftCm1: null, notes: '637 nm negatively charged nitrogen-vacancy PL center' },
  { id: 'dia_siv', name: 'SiV⁻ Doublet', gemstone: 'CVD Lab-Grown Diamond', wavelengthNm: 737.0, ramanShiftCm1: null, notes: '736.6/736.9 nm silicon-vacancy PL doublet (key CVD indicator)' },
  { id: 'dia_gr1', name: 'GR1 Vacancy Center', gemstone: 'Irradiated Diamond', wavelengthNm: 741.2, ramanShiftCm1: null, notes: '741.2 nm (1.673 eV) neutral vacancy radiation damage center' },
  { id: 'ruby_r1', name: 'Cr³⁺ R1 / R2 Fluorescence', gemstone: 'Ruby / Red Spinel', wavelengthNm: 694.3, ramanShiftCm1: null, notes: '694.3 nm (R1) & 692.9 nm (R2) chromium photoluminescence doublet' },
  { id: 'cor_raman', name: 'Corundum Main Raman', gemstone: 'Ruby / Sapphire', wavelengthNm: null, ramanShiftCm1: 418.0, notes: '418 cm⁻¹ primary A1g Raman band of α-Al₂O₃' },
  { id: 'em_raman', name: 'Beryl / Emerald Raman', gemstone: 'Emerald / Beryl', wavelengthNm: null, ramanShiftCm1: 684.0, notes: '684 cm⁻¹ & 1069 cm⁻¹ silicate ring Raman bands' },
  { id: 'qtz_raman', name: 'α-Quartz Main Raman', gemstone: 'Quartz', wavelengthNm: null, ramanShiftCm1: 464.0, notes: '464 cm⁻¹ diagnostic Si–O–Si symmetric stretch peak' },
];

export function fromWavelengthNm(nm) {
  if (!Number.isFinite(nm) || nm <= 0 || nm > 1_000_000) return null;
  return {
    wavelengthNm: nm,
    wavenumberCm1: 1e7 / nm,
    energyEv: HC_EV_NM / nm,
    frequencyThz: C_THZ_NM / nm,
  };
}

export function fromWavenumberCm1(cm1) {
  if (!Number.isFinite(cm1) || cm1 <= 0) return null;
  return fromWavelengthNm(1e7 / cm1);
}

export function fromEnergyEv(ev) {
  if (!Number.isFinite(ev) || ev <= 0) return null;
  return fromWavelengthNm(HC_EV_NM / ev);
}

export function ramanShiftCm1(laserNm, scatteredNm) {
  if (!Number.isFinite(laserNm) || !Number.isFinite(scatteredNm) || laserNm <= 0 || scatteredNm <= 0) return null;
  return 1e7 * (1.0 / laserNm - 1.0 / scatteredNm);
}

export function scatteredWavelengthNm(laserNm, shiftCm1) {
  if (!Number.isFinite(laserNm) || !Number.isFinite(shiftCm1) || laserNm <= 0) return null;
  const invScattered = (1e7 / laserNm) - shiftCm1;
  if (invScattered <= 0) return null;
  return 1e7 / invScattered;
}

export { decimal, parseWeightNumber };
