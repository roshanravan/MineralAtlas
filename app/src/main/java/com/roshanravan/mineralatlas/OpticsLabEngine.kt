package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Absorption Spectrum Atlas (400–700 nm),
 * UV Fluorescence Atlas (LWUV 365 nm / SWUV 254 nm) & Gemological Refractometer Analyzer
 * for MineralAtlas v0.8.0.
 */

internal data class OpticsSourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
)

internal data class SpectralFeature(
    val wavelengthNm: Double,
    val widthNm: Double,
    val strength: String, // strong, moderate, weak
    val kind: String,     // line, band, cutoff, emission
)

internal data class AbsorptionSpectrumProfile(
    val id: String,
    val gemName: String,
    val chromophore: String,
    val diagnosticSummary: String,
    val features: List<SpectralFeature>,
    val keyBenchNote: String,
)

internal data class UvFluorescenceProfile(
    val id: String,
    val gem: String,
    val category: String,
    val lwuv: String,
    val swuv: String,
    val phosphorescence: String,
    val chalky: Boolean,
    val colorTag: String,
    val diagnosticNote: String,
)

internal data class RefractometerPreset(
    val id: String,
    val label: String,
    val nLow: Double,
    val nHigh: Double,
    val motion: String,
    val spotMode: Boolean,
)

internal data class OpticsLabDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<OpticsSourceRef>,
    val spectra: List<AbsorptionSpectrumProfile>,
    val uvProfiles: List<UvFluorescenceProfile>,
    val refractometerPresets: List<RefractometerPreset>,
)

internal data class RefractometerAnalysis(
    val nLow: Double,
    val nHigh: Double,
    val birefringence: Double,
    val isOtl: Boolean,
    val opticDetermination: String,
    val opticSignExplanation: String,
    val matchingGems: List<GemstoneProfile>,
)

internal object OpticsLabEngine {

    const val REFRACTOMETER_MIN = 1.300
    const val REFRACTOMETER_CONTACT_LIQUID_LIMIT = 1.810

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Maps wavelength (400–700 nm) to normalized horizontal coordinate [0..1].
     * Supports both linear Diffraction Grating scale and non-linear Prism scale
     * (prism spreads violet/blue wider and compresses red, matching real gemological prism spectroscopes).
     */
    fun wavelengthToPosition(wavelengthNm: Double, prismScale: Boolean): Float {
        val clamped = wavelengthNm.coerceIn(400.0, 700.0)
        return if (!prismScale) {
            ((clamped - 400.0) / 300.0).toFloat()
        } else {
            // Cauchy inverse-square dispersion approximation: 1/lambda^2 mapped cleanly to [0..1]
            val invMin = 1.0 / (400.0 * 400.0)
            val invMax = 1.0 / (700.0 * 700.0)
            val invCur = 1.0 / (clamped * clamped)
            ((invMin - invCur) / (invMin - invMax)).toFloat().coerceIn(0f, 1f)
        }
    }

    fun filterSpectra(
        dataset: OpticsLabDataset,
        query: String = "",
        targetWavelengthNm: Double? = null,
        toleranceNm: Double = 8.0,
    ): List<AbsorptionSpectrumProfile> {
        val norm = normalize(query)
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.spectra.filter { sp ->
            if (targetWavelengthNm != null) {
                val hitsWl = sp.features.any { f ->
                    val halfSpan = (f.widthNm / 2.0) + toleranceNm
                    abs(f.wavelengthNm - targetWavelengthNm) <= halfSpan
                }
                if (!hitsWl) return@filter false
            }
            if (tokens.isEmpty()) return@filter true
            val hay = normalize("${sp.gemName} ${sp.chromophore} ${sp.diagnosticSummary} ${sp.keyBenchNote} ${sp.features.joinToString(" ") { it.wavelengthNm.toString() }}")
            tokens.all { hay.contains(it) }
        }
    }

    fun filterUvProfiles(
        dataset: OpticsLabDataset,
        query: String = "",
        colorFilter: String = "All",
        categoryFilter: String = "All",
        chalkyOnly: Boolean = false,
        phosphorescentOnly: Boolean = false,
    ): List<UvFluorescenceProfile> {
        val norm = normalize(query)
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.uvProfiles.filter { uv ->
            if (colorFilter != "All" && !uv.colorTag.equals(colorFilter, ignoreCase = true)) return@filter false
            if (categoryFilter != "All" && !uv.category.contains(categoryFilter, ignoreCase = true)) return@filter false
            if (chalkyOnly && !uv.chalky) return@filter false
            if (phosphorescentOnly && (uv.phosphorescence.equals("None", ignoreCase = true) || uv.phosphorescence.isBlank())) return@filter false
            if (tokens.isEmpty()) return@filter true
            val hay = normalize("${uv.gem} ${uv.category} ${uv.lwuv} ${uv.swuv} ${uv.phosphorescence} ${uv.diagnosticNote}")
            tokens.all { hay.contains(it) }
        }
    }

    /**
     * Analyzes refractometer shadow-edge readings and rotation motion to compute
     * optic character, optic sign, birefringence (DR), and candidate gemstone matches.
     */
    fun analyzeRefractometer(
        readingA: Double,
        readingB: Double,
        motion: String, // single_constant, one_const_one_moves_high, one_const_one_moves_low, both_move, spot, otl
        spotMode: Boolean,
        encyclopedia: GemstoneEncyclopediaDataset?,
    ): RefractometerAnalysis {
        val low = minOf(readingA, readingB).coerceIn(REFRACTOMETER_MIN, REFRACTOMETER_CONTACT_LIQUID_LIMIT)
        val high = maxOf(readingA, readingB).coerceIn(REFRACTOMETER_MIN, REFRACTOMETER_CONTACT_LIQUID_LIMIT)
        val isOtl = motion == "otl" || low >= 1.805
        val dr = if (isOtl || spotMode) 0.0 else (high - low).coerceAtLeast(0.0)

        val (opticDet, signNote) = when {
            isOtl -> "Over-The-Limit (OTL ≥ 1.81)" to
                "Shadow edge sits at or above contact liquid (1.79–1.81). Use SG, polariscope, loupe doubling, dispersion & spectroscopy (candidates: Diamond, Moissanite, CZ, Zircon, Demantoid, Sphene, Sphalerite, Almandine/Spessartine)."
            spotMode || motion == "spot" -> "Spot Reading (Cabochon / Curved Surface, ±0.02)" to
                "Single hazy spot reading approximates average RI (~${String.format(Locale.US, "%.2f", low)}); confirm SR vs. DR vs. AGG with polariscope."
            motion == "single_constant" || dr < 0.0005 -> "Isotropic (SR — Single Refraction)" to
                "Single constant shadow edge across 360° rotation indicates Isometric (cubic) crystal or amorphous glass/opal (or optic-axis cut of DR stone — check second facet!)."
            motion == "one_const_one_moves_high" -> "Uniaxial Negative (−) · DR ${String.format(Locale.US, "%.3f", dr)}" to
                "High shadow edge stays constant (nω = ${String.format(Locale.US, "%.3f", high)}) while lower edge moves (nε = ${String.format(Locale.US, "%.3f", low)}) -> Uniaxial (−), e.g., Corundum, Beryl, Tourmaline."
            motion == "one_const_one_moves_low" -> "Uniaxial Positive (+) · DR ${String.format(Locale.US, "%.3f", dr)}" to
                "Low shadow edge stays constant (nω = ${String.format(Locale.US, "%.3f", low)}) while higher edge moves (nε = ${String.format(Locale.US, "%.3f", high)}) -> Uniaxial (+), e.g., Quartz, Zircon, Benitoite."
            else -> "Biaxial (DR ${String.format(Locale.US, "%.3f", dr)})" to
                "Both shadow edges move during rotation (nα = ${String.format(Locale.US, "%.3f", low)}, nγ = ${String.format(Locale.US, "%.3f", high)}). Determine (+) vs. (−) by comparing midpoint to intermediate nβ reading across multiple facet orientations."
        }

        val matches = if (encyclopedia == null) {
            emptyList()
        } else if (isOtl) {
            encyclopedia.gemstones.filter { it.riMax >= 1.805 }
        } else {
            val tol = if (spotMode || motion == "spot") 0.025 else 0.012
            encyclopedia.gemstones.filter { g ->
                val riMatch = !(high + tol < g.riMin || g.riMax + tol < low)
                val opticOk = when {
                    spotMode || motion == "spot" -> true
                    motion == "single_constant" -> g.opticCharacter.contains("SR", true) || g.opticCharacter.contains("AGG", true)
                    else -> g.opticCharacter.contains("DR", true)
                }
                riMatch && opticOk
            }
        }

        return RefractometerAnalysis(
            nLow = low,
            nHigh = high,
            birefringence = dr,
            isOtl = isOtl,
            opticDetermination = opticDet,
            opticSignExplanation = signNote,
            matchingGems = matches,
        )
    }
}
