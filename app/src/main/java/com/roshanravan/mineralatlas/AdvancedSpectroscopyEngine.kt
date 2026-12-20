package com.roshanravan.mineralatlas

import kotlin.math.abs

/**
 * Pure Kotlin (zero Android dependencies) Advanced Spectroscopy Companion Engine
 * extending MineralAtlas Optics Lab (Production020 Track B).
 *
 * Scientific & QA017C guardrails:
 * - Covers 7 analytical modalities: Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF, XRD.
 * - C11: Strict modality-specific axis/unit validation AFTER numeric parsing:
 *   - Raman shift accepts negative (anti-Stokes) values.
 *   - Wavelength (nm), Wavenumber (cm⁻¹), Energy (keV) reject x <= 0.
 *   - XRD 2θ requires 0 <= x <= 180°.
 *   - Non-finite x/y (NaN, Infinity) always rejected.
 * - Strictly separates Measured (user local import) vs. Reference Metadata vs. Simulated vs.
 *   NIST Atomic Emission Lines vs. COD Crystallographic Structures.
 * - ZERO bundled RRUFF experimental spectra.
 * - Never claims automated identification, origin, or natural/synthetic diagnosis from a peak alone.
 * - Preserves known spectral ambiguities (e.g., 3309 & 3543 cm⁻¹ in corundum; SiV 737 nm in diamond).
 */

internal enum class SpectroscopyModality(
    val dbKey: String,
    val label: String,
    val defaultAxis: ProfessionalValidation.Axis,
    val dataClassNote: String,
) {
    RAMAN("raman", "Raman Spectroscopy", ProfessionalValidation.Axis.RAMAN_SHIFT_CM, "Vibrational shift (cm⁻¹); negative anti-Stokes values permitted"),
    FTIR("ftir", "FTIR (Infrared)", ProfessionalValidation.Axis.WAVENUMBER_CM, "Mid/Near-IR wavenumber (cm⁻¹); positive x required"),
    PL("pl", "Photoluminescence (PL)", ProfessionalValidation.Axis.WAVELENGTH_NM, "Emission wavelength (nm); cryo vs. room-T shifts apply"),
    UV_VIS_NIR("uvvisnir", "UV-Vis-NIR Absorption", ProfessionalValidation.Axis.WAVELENGTH_NM, "Optical absorption wavelength (nm); positive x required"),
    LIBS("libs", "LIBS (Atomic Emission)", ProfessionalValidation.Axis.WAVELENGTH_NM, "Atomic emission (nm); compare against NIST ASD atomic transitions (NOT gem absorption spectra)"),
    EDXRF("edxrf", "EDXRF (X-Ray Fluorescence)", ProfessionalValidation.Axis.ENERGY_KEV, "Elemental X-ray energy (keV); light elements (Be, B, Li) not detectable by standard air EDXRF"),
    XRD("xrd", "XRD (Powder / Single-Crystal)", ProfessionalValidation.Axis.TWO_THETA_DEG, "Diffraction angle 2θ (0–180°); COD CIF structures represent crystal models, not measured scans"),
}

internal data class SpectralPoint(val x: Double, val y: Double)

internal data class ParsedUserSpectrum(
    val modality: SpectroscopyModality,
    val axis: ProfessionalValidation.Axis,
    val points: List<SpectralPoint>,
    val rejectedLineCount: Int,
    val rejectionReasons: List<String>,
    val localMaxima: List<SpectralPoint>,
)

internal data class SpectroscopyReferenceBand(
    val id: String,
    val modality: SpectroscopyModality,
    val material: String,
    val featureLabel: String,
    val position: String,
    val significance: String,
    val ambiguityWarning: String,
)

internal data class InstrumentAdvice(
    val question: String,
    val primaryModalities: List<String>,
    val rationale: String,
    val limitations: String,
)

internal data class CodStructureRef(
    val codId: String,
    val mineral: String,
    val formula: String,
    val cellSummary: String,
)

internal object AdvancedSpectroscopyEngine {

    const val SCIENTIFIC_LIMITATION_NOTICE =
        "Reference metadata and local spectrum viewer only — NOT a calibrated laboratory instrument. " +
            "Local maxima are unfiltered (no baseline correction, smoothing, or wavelength calibration). " +
            "Peak position alone NEVER establishes species, natural vs. synthetic origin, treatment, or locality."

    val COD_STRUCTURE_REFERENCES = listOf(
        CodStructureRef("COD 9008564", "Diamond", "C", "Cubic · a = 3.5668 Å · α=β=γ=90°"),
        CodStructureRef("COD 9007496", "Corundum", "Al₂O₃", "Trigonal · a = 4.7602 Å, c = 12.9933 Å · γ=120°"),
        CodStructureRef("COD 9001364", "Spinel", "MgAl₂O₄", "Cubic · a = 8.0844 Å · α=β=γ=90°"),
        CodStructureRef("COD 9005017", "Quartz", "SiO₂", "Trigonal · a = 4.9137 Å, c = 5.4047 Å · γ=120°"),
        CodStructureRef("COD 9002556", "Zircon", "ZrSiO₄", "Tetragonal · a = 6.6175 Å, c = 5.9890 Å · α=β=γ=90°"),
    )

    val REFERENCE_BANDS = listOf(
        SpectroscopyReferenceBand("SP-01", SpectroscopyModality.RAMAN, "Diamond", "First-order sp³ C–C peak", "1332 cm⁻¹", "Primary diamond vibrational mode (sharp FWHM ~1.7–2.5 cm⁻¹ in well-ordered diamond).", "Does not separate natural, HPHT synthetic, or CVD synthetic alone."),
        SpectroscopyReferenceBand("SP-02", SpectroscopyModality.RAMAN, "Corundum", "A1g / Eg Raman modes", "417, 378, 645, 750 cm⁻¹", "Confirms corundum lattice; intense Cr³⁺ R-line fluorescence (694 nm) can overwhelm 532 nm Raman.", "Requires 785 nm or 405 nm excitation when Cr fluorescence saturates detector."),
        SpectroscopyReferenceBand("SP-03", SpectroscopyModality.RAMAN, "Beryl / Emerald", "Si–O ring & channel H₂O", "686, 1068 cm⁻¹; H₂O ~3598–3608 cm⁻¹", "Separates beryl lattice; Type I vs. Type II water modes relate to alkali content.", "Does not alone confirm geographic origin or synthetic flux vs. hydrothermal without full inspection."),
        SpectroscopyReferenceBand("SP-04", SpectroscopyModality.RAMAN, "Jadeite vs. Nephrite", "Pyroxene vs. Amphibole chain", "Jadeite ~699, 1039 cm⁻¹; Nephrite ~673 cm⁻¹", "Rapid non-destructive species separation on polished jade carvings.", "Does not detect polymer impregnation without FTIR (2800–3100 cm⁻¹ C–H stretch)."),
        SpectroscopyReferenceBand("SP-05", SpectroscopyModality.FTIR, "Diamond", "Nitrogen & Boron Types (Ia/Ib/IIa/IIb)", "IaA 1282, IaB 1175, Ib 1130, B 2800 cm⁻¹", "Classifies diamond optical type in the 1-phonon (1000–1400 cm⁻¹) and boron (2800 cm⁻¹) regions.", "Type IIa includes both rare natural and HPHT/CVD synthetics; never infer origin from Type IIa alone."),
        SpectroscopyReferenceBand("SP-06", SpectroscopyModality.FTIR, "Corundum (Sapphire)", "OH-related bands 3309 & 3543 cm⁻¹", "3309, 3232, 3185, 3543 cm⁻¹", "Hydroxyl defect bands associated with Ti-H / trace-element configurations.", "AMBIGUITY PRESERVED: 3309 cm⁻¹ occurs in BOTH unheated and heated sapphires; never use 3309 or 3543 cm⁻¹ alone as proof of heating or unheated status."),
        SpectroscopyReferenceBand("SP-07", SpectroscopyModality.FTIR, "Emerald / Jadeite", "Organic Filler / Polymer C–H Stretch", "2850–3080 cm⁻¹", "Screens for oil (cedarwood), epoxy resin (Opticon), wax, or polymer (B-jade) impregnation.", "Requires clean surface (finger oils also show C–H bands) and quantitative interpretation."),
        SpectroscopyReferenceBand("SP-08", SpectroscopyModality.PL, "Diamond", "SiV⁻ Doublet (737 nm)", "736.6 / 736.9 nm (cryo 77K)", "Common in CVD synthetic diamonds; also observed rarely in natural diamonds.", "AMBIGUITY PRESERVED: SiV⁻ is a strong indicator requiring full corroboration (strain, growth zoning, other PL centers), NOT standalone proof of CVD."),
        SpectroscopyReferenceBand("SP-09", SpectroscopyModality.PL, "Diamond", "NV⁰ / NV⁻ / H3 / GR1 Centers", "575, 637, 503.2, 741.2 nm", "Documents irradiation (GR1), annealing (H3/NV), and HPHT color modification histories.", "Peak ratios depend strongly on excitation laser wavelength and sample temperature (77K vs. 295K)."),
        SpectroscopyReferenceBand("SP-10", SpectroscopyModality.UV_VIS_NIR, "Corundum / Emerald / Tourmaline", "Chromophore Absorption Bands", "Cr³⁺ 405/555/694 nm; Fe³⁺ 377/388/450 nm; Cu²⁺ ~700/900 nm", "Documents color-causing transition-metal ions (Cr, Fe, Ti-Fe IVCT, Cu, V).", "Orientation (o-ray vs. e-ray polarization) strongly alters anisotropic absorption spectra."),
        SpectroscopyReferenceBand("SP-11", SpectroscopyModality.LIBS, "Corundum / Tourmaline", "Light-Element Atomic Emission (Be, Li, B)", "Be II 313.04/313.11 nm; Li I 670.78 nm", "Detects light elements (Be diffusion in sapphire, Li/B in tourmaline) invisible to EDXRF.", "Micro-destructive laser ablation (~20–100 µm pit); NIST ASD lines are atomic plasma emissions, NOT optical gem spectra."),
        SpectroscopyReferenceBand("SP-12", SpectroscopyModality.EDXRF, "Colored Stones & Metals", "Transition & Heavy Element Kα/Lα Lines", "Cr 5.41, Fe 6.40, Cu 8.05, Ga 9.25, Au Lα 9.71 keV", "Non-destructive surface elemental screening for gem chemistry and precious metal alloy assay.", "Surface-sensitive only (cannot see through thick plating); misses light elements Z < 11 in air."),
        SpectroscopyReferenceBand("SP-13", SpectroscopyModality.XRD, "Crystalline Minerals", "Bragg Lattice Reflections (2θ)", "Cu Kα λ=1.5406 Å · 2θ 5–90°", "Definitive crystal-structure identification via d-spacing (nλ = 2d sinθ).", "Powder XRD is destructive; single-crystal XRD requires specialized lab instrumentation."),
    )

    val INSTRUMENT_ADVISOR = listOf(
        InstrumentAdvice(
            "Screen Diamond Type (Ia / Ib / IIa / IIb) & Synthetic Indicators",
            listOf("FTIR", "PL (77K)", "UV-Vis-NIR"),
            "FTIR classifies nitrogen/boron type; cryogenic PL screens SiV⁻ (737 nm), NV, H3, and Ni-related defects.",
            "Type IIa requires follow-up PL and fluorescence imaging (DiamondView) before any origin conclusion.",
        ),
        InstrumentAdvice(
            "Detect Organic Fillers in Emerald or Polymer Impregnation in Jadeite (B-Jade)",
            listOf("FTIR", "Raman"),
            "FTIR identifies C–H stretching bands (2850–3080 cm⁻¹) and carbonyl/aromatic resin peaks; Raman verifies host mineral.",
            "Clean stone thoroughly first; surface skin oils mimic C–H bands.",
        ),
        InstrumentAdvice(
            "Detect Beryllium Diffusion in Sapphire or Lithium in Tourmaline",
            listOf("LIBS", "LA-ICP-MS (Lab)"),
            "Be and Li are too light for standard air EDXRF; LIBS detects Be II (313 nm) and Li I (670.8 nm).",
            "LIBS is micro-destructive and requires client permission on mounted/high-value gems.",
        ),
        InstrumentAdvice(
            "Non-Destructive Precious Metal Fineness Screening",
            listOf("EDXRF"),
            "Rapid quantitative X-ray fluorescence of Au, Ag, Pt, Pd, Cu, Ni, Zn, Rh surface alloy.",
            "X-ray penetration is tens of microns; heavy gold/rhodium plating over base metal can mislead readings.",
        ),
        InstrumentAdvice(
            "Verify Crystalline Structure of Unknown Mineral or Opal-A vs. Opal-CT",
            listOf("Raman", "XRD"),
            "Raman non-destructively identifies most crystalline species and distinguishes Opal-A vs. Opal-CT/C bands; XRD confirms unit-cell structure.",
            "High fluorescence can obscure Raman; powder XRD requires scraping a micro-sample.",
        ),
    )

    /**
     * Parses user-supplied local two-column numeric text (CSV, TSV, whitespace, or comment-prefixed RRUFF-style text)
     * with strict C11 modality-specific axis validation. Rejects unsupported binary/JCAMP compressed formats clearly.
     */
    fun parseLocalSpectrum(
        rawText: String,
        modality: SpectroscopyModality,
        axis: ProfessionalValidation.Axis = modality.defaultAxis,
    ): ParsedUserSpectrum {
        val reasons = mutableListOf<String>()
        if (rawText.isBlank()) {
            return ParsedUserSpectrum(modality, axis, emptyList(), 0, listOf("Empty spectrum input."), emptyList())
        }
        if (rawText.contains("##JCAMP-DX", ignoreCase = true) &&
            (rawText.contains("SQZ", ignoreCase = true) || rawText.contains("DIF", ignoreCase = true) || rawText.contains("DUP", ignoreCase = true))
        ) {
            return ParsedUserSpectrum(
                modality,
                axis,
                emptyList(),
                0,
                listOf("Compressed JCAMP-DX (SQZ/DIF/DUP) is not supported by this simple two-column parser. Export uncompressed XY pairs instead."),
                emptyList(),
            )
        }

        val points = ArrayList<SpectralPoint>()
        var rejected = 0
        rawText.lineSequence().forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("##") || trimmed.startsWith("//")) {
                return@forEachIndexed
            }
            val tokens = trimmed.split(Regex("[,;\\t\\s]+")).filter { it.isNotBlank() }
            if (tokens.size < 2) {
                rejected++
                if (reasons.size < 5) reasons += "Line ${idx + 1}: expected 2 numeric columns."
                return@forEachIndexed
            }
            val x = tokens[0].toDoubleOrNull()
            val y = tokens[1].toDoubleOrNull()
            if (x == null || y == null) {
                // Skip single header line silently if line 0 is text labels like "wavelength,intensity"
                if (idx == 0 && points.isEmpty()) return@forEachIndexed
                rejected++
                if (reasons.size < 5) reasons += "Line ${idx + 1}: non-numeric value ('${tokens[0]}', '${tokens[1]}')."
                return@forEachIndexed
            }
            if (!ProfessionalValidation.spectralPoint(axis, x, y)) {
                rejected++
                if (reasons.size < 5) {
                    reasons += "Line ${idx + 1}: invalid (${x}, ${y}) for ${axis.label} (${axis.unit})."
                }
                return@forEachIndexed
            }
            points += SpectralPoint(x, y)
        }

        val sorted = points.sortedBy { it.x }
        val maxima = findLocalMaxima(sorted)
        return ParsedUserSpectrum(
            modality = modality,
            axis = axis,
            points = sorted,
            rejectedLineCount = rejected,
            rejectionReasons = reasons,
            localMaxima = maxima,
        )
    }

    /**
     * Unfiltered local maxima detector (explicitly documented as noise-sensitive, no smoothing/fitting).
     */
    fun findLocalMaxima(points: List<SpectralPoint>, maxPeaks: Int = 10): List<SpectralPoint> {
        if (points.size < 3) return emptyList()
        val yMin = points.minOf { it.y }
        val yMax = points.maxOf { it.y }
        val span = (yMax - yMin).takeIf { it > 0.0 } ?: return emptyList()
        val threshold = yMin + span * 0.15
        val peaks = mutableListOf<SpectralPoint>()
        for (i in 1 until points.lastIndex) {
            val prev = points[i - 1]
            val cur = points[i]
            val next = points[i + 1]
            if (cur.y >= threshold && cur.y > prev.y && cur.y >= next.y) {
                if (peaks.none { abs(it.x - cur.x) < 1e-6 }) peaks += cur
            }
        }
        return peaks.sortedByDescending { it.y }.take(maxPeaks)
    }

    /** Explicit synthetic demonstration dataset (clearly labeled SIMULATED, never real experimental data). */
    fun syntheticDemoData(modality: SpectroscopyModality): String = when (modality) {
        SpectroscopyModality.RAMAN -> """
            # SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)
            -150.0, 0.05
            -50.0, 0.08
            0.0, 0.12
            500.0, 0.10
            1320.0, 0.15
            1332.0, 1.00
            1344.0, 0.14
            1600.0, 0.09
        """.trimIndent()
        SpectroscopyModality.FTIR -> """
            # SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)
            1000.0, 0.10
            1175.0, 0.55
            1282.0, 0.92
            1400.0, 0.12
            2000.0, 0.35
            3107.0, 0.42
        """.trimIndent()
        else -> """
            # SYNTHETIC DEMO ONLY (NOT EXPERIMENTAL MEASURED DATA)
            400.0, 0.20
            500.0, 0.45
            555.0, 0.85
            620.0, 0.30
            694.0, 0.98
            750.0, 0.15
        """.trimIndent()
    }
}
