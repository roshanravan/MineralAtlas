/**
 * MineralAtlas Web — Advanced Spectroscopy Companion Engine (7 Modalities + Gate C11)
 * Exact read-only port of `AdvancedSpectroscopyEngine.kt` + `ProfessionalValidation.kt` (C11)
 * (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const SCIENTIFIC_LIMITATION_NOTICE =
  'Reference metadata and local spectrum viewer only — NOT a calibrated laboratory instrument. ' +
  'Local maxima are unfiltered (no baseline correction, smoothing, or wavelength calibration). ' +
  'Peak position alone NEVER establishes species, natural vs. synthetic origin, treatment, or locality.';

export const SPECTRAL_AXES = {
  WAVELENGTH_NM: { id: 'WAVELENGTH_NM', label: 'Wavelength', unit: 'nm', allowsNegative: false },
  RAMAN_SHIFT_CM: { id: 'RAMAN_SHIFT_CM', label: 'Raman Shift', unit: 'cm⁻¹', allowsNegative: true },
  WAVENUMBER_CM: { id: 'WAVENUMBER_CM', label: 'Wavenumber (FTIR)', unit: 'cm⁻¹', allowsNegative: false },
  ENERGY_KEV: { id: 'ENERGY_KEV', label: 'Energy (EDXRF)', unit: 'keV', allowsNegative: false },
  TWO_THETA_DEG: { id: 'TWO_THETA_DEG', label: 'Diffraction Angle (2θ)', unit: '°', allowsNegative: false },
};

export const SPECTROSCOPY_MODALITIES = [
  { id: 'RAMAN', dbKey: 'raman', label: 'Raman Spectroscopy', defaultAxis: SPECTRAL_AXES.RAMAN_SHIFT_CM, dataClassNote: 'Vibrational shift (cm⁻¹); negative anti-Stokes values permitted' },
  { id: 'FTIR', dbKey: 'ftir', label: 'FTIR (Infrared)', defaultAxis: SPECTRAL_AXES.WAVENUMBER_CM, dataClassNote: 'Mid/Near-IR wavenumber (cm⁻¹); positive x required' },
  { id: 'PL', dbKey: 'pl', label: 'Photoluminescence (PL)', defaultAxis: SPECTRAL_AXES.WAVELENGTH_NM, dataClassNote: 'Emission wavelength (nm); cryo vs. room-T shifts apply' },
  { id: 'UV_VIS_NIR', dbKey: 'uvvisnir', label: 'UV-Vis-NIR Absorption', defaultAxis: SPECTRAL_AXES.WAVELENGTH_NM, dataClassNote: 'Optical absorption wavelength (nm); positive x required' },
  { id: 'LIBS', dbKey: 'libs', label: 'LIBS (Atomic Emission)', defaultAxis: SPECTRAL_AXES.WAVELENGTH_NM, dataClassNote: 'Atomic emission (nm); compare against NIST ASD atomic transitions (NOT gem absorption spectra)' },
  { id: 'EDXRF', dbKey: 'edxrf', label: 'EDXRF (X-Ray Fluorescence)', defaultAxis: SPECTRAL_AXES.ENERGY_KEV, dataClassNote: 'Elemental X-ray energy (keV); light elements (Be, B, Li) not detectable by standard air EDXRF' },
  { id: 'XRD', dbKey: 'xrd', label: 'XRD (Powder / Single-Crystal)', defaultAxis: SPECTRAL_AXES.TWO_THETA_DEG, dataClassNote: 'Diffraction angle 2θ (0–180°); COD CIF structures represent crystal models, not measured scans' },
];

export const COD_STRUCTURE_REFERENCES = [
  { codId: 'COD 9008564', mineral: 'Diamond', formula: 'C', cellSummary: 'Cubic · a = 3.5668 Å · α=β=γ=90°' },
  { codId: 'COD 9007496', mineral: 'Corundum', formula: 'Al₂O₃', cellSummary: 'Trigonal · a = 4.7602 Å, c = 12.9933 Å · γ=120°' },
  { codId: 'COD 9001364', mineral: 'Spinel', formula: 'MgAl₂O₄', cellSummary: 'Cubic · a = 8.0844 Å · α=β=γ=90°' },
  { codId: 'COD 9005017', mineral: 'Quartz', formula: 'SiO₂', cellSummary: 'Trigonal · a = 4.9137 Å, c = 5.4047 Å · γ=120°' },
  { codId: 'COD 9002556', mineral: 'Zircon', formula: 'ZrSiO₄', cellSummary: 'Tetragonal · a = 6.6175 Å, c = 5.9890 Å · α=β=γ=90°' },
];

export const REFERENCE_BANDS = [
  { id: 'SP-01', modalityId: 'RAMAN', material: 'Diamond', featureLabel: 'First-order sp³ C–C peak', position: '1332 cm⁻¹', significance: 'Primary diamond vibrational mode (sharp FWHM ~1.7–2.5 cm⁻¹ in well-ordered diamond).', ambiguityWarning: 'Does not separate natural, HPHT synthetic, or CVD synthetic alone.' },
  { id: 'SP-02', modalityId: 'RAMAN', material: 'Corundum', featureLabel: 'A1g / Eg Raman modes', position: '417, 378, 645, 750 cm⁻¹', significance: 'Confirms corundum lattice; intense Cr³⁺ R-line fluorescence (694 nm) can overwhelm 532 nm Raman.', ambiguityWarning: 'Requires 785 nm or 405 nm excitation when Cr fluorescence saturates detector.' },
  { id: 'SP-03', modalityId: 'RAMAN', material: 'Beryl / Emerald', featureLabel: 'Si–O ring & channel H₂O', position: '686, 1068 cm⁻¹; H₂O ~3598–3608 cm⁻¹', significance: 'Separates beryl lattice; Type I vs. Type II water modes relate to alkali content.', ambiguityWarning: 'Does not alone confirm geographic origin or synthetic flux vs. hydrothermal without full inspection.' },
  { id: 'SP-04', modalityId: 'RAMAN', material: 'Jadeite vs. Nephrite', featureLabel: 'Pyroxene vs. Amphibole chain', position: 'Jadeite ~699, 1039 cm⁻¹; Nephrite ~673 cm⁻¹', significance: 'Rapid non-destructive species separation on polished jade carvings.', ambiguityWarning: 'Does not detect polymer impregnation without FTIR (2800–3100 cm⁻¹ C–H stretch).' },
  { id: 'SP-05', modalityId: 'FTIR', material: 'Diamond', featureLabel: 'Nitrogen & Boron Types (Ia/Ib/IIa/IIb)', position: 'IaA 1282, IaB 1175, Ib 1130, B 2800 cm⁻¹', significance: 'Classifies diamond optical type in the 1-phonon (1000–1400 cm⁻¹) and boron (2800 cm⁻¹) regions.', ambiguityWarning: 'Type IIa includes both rare natural and HPHT/CVD synthetics; never infer origin from Type IIa alone.' },
  { id: 'SP-06', modalityId: 'FTIR', material: 'Corundum (Sapphire)', featureLabel: 'OH-related bands 3309 & 3543 cm⁻¹', position: '3309, 3232, 3185, 3543 cm⁻¹', significance: 'Hydroxyl defect bands associated with Ti-H / trace-element configurations.', ambiguityWarning: 'AMBIGUITY PRESERVED: 3309 cm⁻¹ occurs in BOTH unheated and heated sapphires; never use 3309 or 3543 cm⁻¹ alone as proof of heating or unheated status.' },
  { id: 'SP-07', modalityId: 'FTIR', material: 'Emerald / Jadeite', featureLabel: 'Organic Filler / Polymer C–H Stretch', position: '2850–3080 cm⁻¹', significance: 'Screens for oil (cedarwood), epoxy resin (Opticon), wax, or polymer (B-jade) impregnation.', ambiguityWarning: 'Requires clean surface (finger oils also show C–H bands) and quantitative interpretation.' },
  { id: 'SP-08', modalityId: 'PL', material: 'Diamond', featureLabel: 'SiV⁻ Doublet (737 nm)', position: '736.6 / 736.9 nm (cryo 77K)', significance: 'Common in CVD synthetic diamonds; also observed rarely in natural diamonds.', ambiguityWarning: 'AMBIGUITY PRESERVED: SiV⁻ is a strong indicator requiring full corroboration (strain, growth zoning, other PL centers), NOT standalone proof of CVD.' },
  { id: 'SP-09', modalityId: 'PL', material: 'Diamond', featureLabel: 'NV⁰ / NV⁻ / H3 / GR1 Centers', position: '575, 637, 503.2, 741.2 nm', significance: 'Documents irradiation (GR1), annealing (H3/NV), and HPHT color modification histories.', ambiguityWarning: 'Peak ratios depend strongly on excitation laser wavelength and sample temperature (77K vs. 295K).' },
  { id: 'SP-10', modalityId: 'UV_VIS_NIR', material: 'Corundum / Emerald / Tourmaline', featureLabel: 'Chromophore Absorption Bands', position: 'Cr³⁺ 405/555/694 nm; Fe³⁺ 377/388/450 nm; Cu²⁺ ~700/900 nm', significance: 'Documents color-causing transition-metal ions (Cr, Fe, Ti-Fe IVCT, Cu, V).', ambiguityWarning: 'Orientation (o-ray vs. e-ray polarization) strongly alters anisotropic absorption spectra.' },
  { id: 'SP-11', modalityId: 'LIBS', material: 'Corundum / Tourmaline', featureLabel: 'Light-Element Atomic Emission (Be, Li, B)', position: 'Be II 313.04/313.11 nm; Li I 670.78 nm', significance: 'Detects light elements (Be diffusion in sapphire, Li/B in tourmaline) invisible to EDXRF.', ambiguityWarning: 'Micro-destructive laser ablation (~20–100 µm pit); NIST ASD lines are atomic plasma emissions, NOT optical gem spectra.' },
  { id: 'SP-12', modalityId: 'EDXRF', material: 'Colored Stones & Metals', featureLabel: 'Transition & Heavy Element Kα/Lα Lines', position: 'Cr 5.41, Fe 6.40, Cu 8.05, Ga 9.25, Au Lα 9.71 keV', significance: 'Non-destructive surface elemental screening for gem chemistry and precious metal alloy assay.', ambiguityWarning: 'Surface-sensitive only (cannot see through thick plating); misses light elements Z < 11 in air.' },
  { id: 'SP-13', modalityId: 'XRD', material: 'Crystalline Minerals', featureLabel: 'Bragg Lattice Reflections (2θ)', position: 'Cu Kα λ=1.5406 Å · 2θ 5–90°', significance: 'Definitive crystal-structure identification via d-spacing (nλ = 2d sinθ).', ambiguityWarning: 'Powder XRD is destructive; single-crystal XRD requires specialized lab instrumentation.' },
];

export const INSTRUMENT_ADVISOR = [
  {
    question: 'Screen Diamond Type (Ia / Ib / IIa / IIb) & Synthetic Indicators',
    primaryModalities: ['FTIR', 'PL (77K)', 'UV-Vis-NIR'],
    rationale: 'FTIR classifies nitrogen/boron type; cryogenic PL screens SiV⁻ (737 nm), NV, H3, and Ni-related defects.',
    limitations: 'Type IIa requires follow-up PL and fluorescence imaging (DiamondView) before any origin conclusion.',
  },
  {
    question: 'Detect Organic Fillers in Emerald or Polymer Impregnation in Jadeite (B-Jade)',
    primaryModalities: ['FTIR', 'Raman'],
    rationale: 'FTIR identifies C–H stretching bands (2850–3080 cm⁻¹) and carbonyl/aromatic resin peaks; Raman verifies host mineral.',
    limitations: 'Clean stone thoroughly first; surface skin oils mimic C–H bands.',
  },
  {
    question: 'Detect Beryllium Diffusion in Sapphire or Lithium in Tourmaline',
    primaryModalities: ['LIBS', 'LA-ICP-MS (Lab)'],
    rationale: 'Be and Li are too light for standard air EDXRF; LIBS detects Be II (313 nm) and Li I (670.8 nm).',
    limitations: 'LIBS is micro-destructive and requires client permission on mounted/high-value gems.',
  },
  {
    question: 'Non-Destructive Precious Metal Fineness Screening',
    primaryModalities: ['EDXRF'],
    rationale: 'Rapid quantitative X-ray fluorescence of Au, Ag, Pt, Pd, Cu, Ni, Zn, Rh surface alloy.',
    limitations: 'X-ray penetration is tens of microns; heavy gold/rhodium plating over base metal can mislead readings.',
  },
  {
    question: 'Verify Crystalline Structure of Unknown Mineral or Opal-A vs. Opal-CT',
    primaryModalities: ['Raman', 'XRD'],
    rationale: 'Raman non-destructively identifies most crystalline species and distinguishes Opal-A vs. Opal-CT/C bands; XRD confirms unit-cell structure.',
    limitations: 'High fluorescence can obscure Raman; powder XRD requires scraping a micro-sample.',
  },
];

export function getModality(id) {
  return SPECTROSCOPY_MODALITIES.find(m => m.id === id) || SPECTROSCOPY_MODALITIES[0];
}

/** Exact port of ProfessionalValidation.spectralPoint (Gate C11). */
export function isValidSpectralPoint(axis, x, y) {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return false;
  if (axis.id === 'RAMAN_SHIFT_CM') return true; // Anti-Stokes negative shifts permitted
  if (axis.id === 'TWO_THETA_DEG') return x >= 0.0 && x <= 180.0;
  return x > 0.0;
}

export function findLocalMaxima(points, maxPeaks = 10) {
  if (!points || points.length < 3) return [];
  let yMin = Infinity, yMax = -Infinity;
  for (const p of points) {
    if (p.y < yMin) yMin = p.y;
    if (p.y > yMax) yMax = p.y;
  }
  const span = yMax - yMin;
  if (!(span > 0)) return [];
  const threshold = yMin + span * 0.15;
  const peaks = [];
  for (let i = 1; i < points.length - 1; i++) {
    const prev = points[i - 1];
    const cur = points[i];
    const next = points[i + 1];
    if (cur.y >= threshold && cur.y > prev.y && cur.y >= next.y) {
      if (!peaks.some(p => Math.abs(p.x - cur.x) < 1e-6)) peaks.push(cur);
    }
  }
  return peaks.sort((a, b) => b.y - a.y).slice(0, maxPeaks);
}

export function parseLocalSpectrum(rawText, modalityId, axisOverride = null) {
  const modality = getModality(modalityId);
  const axis = axisOverride || modality.defaultAxis;
  const text = String(rawText ?? '');
  const rejectionReasons = [];

  if (!text.trim()) {
    return { modality, axis, points: [], rejectedLineCount: 0, rejectionReasons: ['Empty spectrum input.'], localMaxima: [] };
  }
  if (/##JCAMP-DX/i.test(text) && /(SQZ|DIF|DUP)/i.test(text)) {
    return {
      modality,
      axis,
      points: [],
      rejectedLineCount: 0,
      rejectionReasons: ['Compressed JCAMP-DX (SQZ/DIF/DUP) is not supported by this simple two-column parser. Export uncompressed XY pairs instead.'],
      localMaxima: [],
    };
  }

  const points = [];
  let rejectedLineCount = 0;
  const lines = text.split(/\r?\n/);

  lines.forEach((line, idx) => {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#') || trimmed.startsWith('##') || trimmed.startsWith('//')) return;
    const tokens = trimmed.split(/[,;\t\s]+/).filter(Boolean);
    if (tokens.length < 2) {
      rejectedLineCount++;
      if (rejectionReasons.length < 5) rejectionReasons.push(`Line ${idx + 1}: expected 2 numeric columns.`);
      return;
    }
    const x = Number(tokens[0]);
    const y = Number(tokens[1]);
    if (tokens[0] === '' || tokens[1] === '' || Number.isNaN(x) || Number.isNaN(y)) {
      if (idx === 0 && points.length === 0) return; // skip CSV header row
      rejectedLineCount++;
      if (rejectionReasons.length < 5) rejectionReasons.push(`Line ${idx + 1}: non-numeric value ('${tokens[0]}', '${tokens[1]}').`);
      return;
    }
    if (!isValidSpectralPoint(axis, x, y)) {
      rejectedLineCount++;
      if (rejectionReasons.length < 5) rejectionReasons.push(`Line ${idx + 1}: invalid (${x}, ${y}) for ${axis.label} (${axis.unit}).`);
      return;
    }
    points.push({ x, y });
  });

  points.sort((a, b) => a.x - b.x);
  const localMaxima = findLocalMaxima(points);
  return { modality, axis, points, rejectedLineCount, rejectionReasons, localMaxima };
}

export function syntheticDemoData(modalityId) {
  if (modalityId === 'RAMAN') {
    return [
      '# SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)',
      '-150.0, 0.05',
      '-50.0, 0.08',
      '0.0, 0.12',
      '500.0, 0.10',
      '1320.0, 0.15',
      '1332.0, 1.00',
      '1344.0, 0.14',
      '1600.0, 0.09',
    ].join('\n');
  }
  if (modalityId === 'FTIR') {
    return [
      '# SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)',
      '1000.0, 0.10',
      '1175.0, 0.55',
      '1282.0, 0.92',
      '1400.0, 0.12',
      '2000.0, 0.35',
      '3107.0, 0.42',
    ].join('\n');
  }
  if (modalityId === 'XRD') {
    return [
      '# SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)',
      '15.0, 0.05',
      '25.6, 0.72',
      '35.1, 0.95',
      '37.8, 0.48',
      '43.4, 1.00',
      '52.5, 0.52',
      '57.5, 0.86',
      '70.0, 0.10',
    ].join('\n');
  }
  if (modalityId === 'EDXRF') {
    return [
      '# SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)',
      '4.00, 0.05',
      '5.41, 0.78',
      '6.40, 0.95',
      '8.05, 0.42',
      '9.71, 0.88',
      '12.00, 0.08',
    ].join('\n');
  }
  return [
    '# SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)',
    '400.0, 0.20',
    '500.0, 0.45',
    '555.0, 0.85',
    '620.0, 0.30',
    '694.0, 0.98',
    '750.0, 0.15',
  ].join('\n');
}

export function formatSpectroscopyCopyText(parsed) {
  if (!parsed) return '';
  const peaks = parsed.localMaxima.map(p => `${p.x} ${parsed.axis.unit} (y=${p.y})`).join(', ');
  return [
    `MineralAtlas Advanced Spectroscopy Summary (${parsed.modality.label})`,
    `Axis: ${parsed.axis.label} (${parsed.axis.unit}) | Valid Points: ${parsed.points.length} | Rejected Lines: ${parsed.rejectedLineCount}`,
    `Unfiltered Local Maxima (${parsed.localMaxima.length}): ${peaks || 'None detected'}`,
    `Note: ${SCIENTIFIC_LIMITATION_NOTICE}`,
  ].join('\n');
}
