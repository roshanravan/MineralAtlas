package com.roshanravan.mineralatlas

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.pow

/**
 * Pure Kotlin (KMP-ready, zero Android imports) validated scientific physics & gemological
 * enhancements derived from the MineralAtlas Scientific Library Coverage & Feature Discovery audit
 * (MineralAtlas v0.9.0).
 *
 * Sources verified in D:\BACKUP\E-Books\Gemology & GIA:
 * - Spekwin32 Manual (eV = 8065.5 cm^-1), CODATA 2018/2022 constants
 * - Zaitsev "Optical Properties of Diamond" (518 pp), Gaft et al. 2005 (368 pp), Kiefert 2000/2001 SSEF Raman
 * - Baxter & Dake 1942 "Jewelry, Gem Cutting, and Metalcraft", GemGuide Sept/Oct 2017 Lapidary
 * - G&G Fall 1986 Hydrostatic Specific Gravity & Kell (1975) water density curve
 * - GemGuide July/Aug 2019 Mohs vs. Knoop absolute indentation hardness
 * - Carmona / GIA standard round-brilliant melee sieve-size table
 */

internal data class SpectroscopyUnits(
    val wavelengthNm: Double,
    val wavenumberCm1: Double,
    val energyEv: Double,
    val frequencyThz: Double,
)

internal data class OpticalCenterPreset(
    val id: String,
    val name: String,
    val gemstone: String,
    val wavelengthNm: Double?,
    val ramanShiftCm1: Double?,
    val notes: String,
)

internal data class OpticalSurfacePhysics(
    val incidentRi: Double,
    val transmittedRi: Double,
    val criticalAngleDeg: Double,
    val brewsterAngleDeg: Double,
    val fresnelReflectancePct: Double,
    val lusterClass: String,
    val minPavilionWindowFreeDeg: Double,
    val lapidaryGuidance: String,
)

internal data class HeavyLiquidPreset(
    val name: String,
    val sg: Double,
    val safetyNote: String,
)

internal data class MohsKnoopReference(
    val mohs: Int,
    val mineral: String,
    val knoopKgMm2: String,
    val durabilityNote: String,
)

internal data class MeleeSieveEntry(
    val sieve: String,
    val minMm: Double,
    val maxMm: Double,
    val approxCt: Double,
) {
    val midMm: Double get() = (minMm + maxMm) / 2.0
}

internal object ScientificEnhancementsEngine {

    // Exact CODATA 2018/2022 conversion constants
    const val HC_EV_NM = 1239.841984
    const val CM1_PER_EV = 8065.543937
    const val C_THZ_NM = 299792.458

    val OPTICAL_CENTER_PRESETS: List<OpticalCenterPreset> = listOf(
        OpticalCenterPreset("dia_raman", "Diamond First-Order Raman", "Diamond", null, 1332.0, "Diagnostic sp3 C–C Raman peak (1332 cm⁻¹)"),
        OpticalCenterPreset("dia_n3", "N3 Center (Cape)", "Diamond (Type Ia)", 415.2, null, "415.2 nm (2.985 eV) zero-phonon line in natural Type Ia"),
        OpticalCenterPreset("dia_nv0", "NV⁰ Center", "Diamond", 575.0, null, "575 nm neutral nitrogen-vacancy PL center"),
        OpticalCenterPreset("dia_nv_neg", "NV⁻ Center", "Diamond", 637.0, null, "637 nm negatively charged nitrogen-vacancy PL center"),
        OpticalCenterPreset("dia_siv", "SiV⁻ Doublet", "CVD Lab-Grown Diamond", 737.0, null, "736.6/736.9 nm silicon-vacancy PL doublet (key CVD indicator)"),
        OpticalCenterPreset("dia_gr1", "GR1 Vacancy Center", "Irradiated Diamond", 741.2, null, "741.2 nm (1.673 eV) neutral vacancy radiation damage center"),
        OpticalCenterPreset("ruby_r1", "Cr³⁺ R1 / R2 Fluorescence", "Ruby / Red Spinel", 694.3, null, "694.3 nm (R1) & 692.9 nm (R2) chromium photoluminescence doublet"),
        OpticalCenterPreset("cor_raman", "Corundum Main Raman", "Ruby / Sapphire", null, 418.0, "418 cm⁻¹ primary A1g Raman band of α-Al₂O₃"),
        OpticalCenterPreset("em_raman", "Beryl / Emerald Raman", "Emerald / Beryl", null, 684.0, "684 cm⁻¹ & 1069 cm⁻¹ silicate ring Raman bands"),
        OpticalCenterPreset("qtz_raman", "α-Quartz Main Raman", "Quartz", null, 464.0, "464 cm⁻¹ diagnostic Si–O–Si symmetric stretch peak"),
    )

    fun fromWavelengthNm(nm: Double): SpectroscopyUnits? {
        if (!nm.isFinite() || nm <= 0.0 || nm > 1_000_000.0) return null
        return SpectroscopyUnits(
            wavelengthNm = nm,
            wavenumberCm1 = 1e7 / nm,
            energyEv = HC_EV_NM / nm,
            frequencyThz = C_THZ_NM / nm,
        )
    }

    fun fromWavenumberCm1(cm1: Double): SpectroscopyUnits? {
        if (!cm1.isFinite() || cm1 <= 0.0) return null
        return fromWavelengthNm(1e7 / cm1)
    }

    fun fromEnergyEv(ev: Double): SpectroscopyUnits? {
        if (!ev.isFinite() || ev <= 0.0) return null
        return fromWavelengthNm(HC_EV_NM / ev)
    }

    /**
     * Computes Stokes/Anti-Stokes Raman shift Δν (cm⁻¹) from excitation laser wavelength (nm)
     * and observed scattered peak wavelength (nm): Δν = 10⁷ · (1/λ_laser − 1/λ_scattered).
     */
    fun ramanShiftCm1(laserNm: Double, scatteredNm: Double): Double? {
        if (!laserNm.isFinite() || !scatteredNm.isFinite() || laserNm <= 0.0 || scatteredNm <= 0.0) return null
        return 1e7 * (1.0 / laserNm - 1.0 / scatteredNm)
    }

    /**
     * Inverse Raman kinematics: computes scattered peak wavelength (nm) for a given laser (nm)
     * and target Raman shift Δν (cm⁻¹).
     */
    fun scatteredWavelengthNm(laserNm: Double, shiftCm1: Double): Double? {
        if (!laserNm.isFinite() || !shiftCm1.isFinite() || laserNm <= 0.0) return null
        val invScattered = (1e7 / laserNm) - shiftCm1
        if (invScattered <= 0.0) return null
        return 1e7 / invScattered
    }

    /**
     * Computes Critical Angle, Brewster Polarizing Angle, Fresnel normal-incidence surface
     * reflectance R%, luster band, and minimum window-free pavilion cutting angle.
     */
    fun analyzeOpticalSurface(incidentRi: Double, transmittedRi: Double = 1.0): OpticalSurfacePhysics? {
        if (incidentRi !in 1.01..5.0 || transmittedRi !in 1.0..<incidentRi) return null
        val critical = asin(transmittedRi / incidentRi) * 180.0 / PI
        val brewster = atan(incidentRi / transmittedRi) * 180.0 / PI
        val ratio = (incidentRi - transmittedRi) / (incidentRi + transmittedRi)
        val reflectancePct = ratio.pow(2) * 100.0
        val luster = when {
            incidentRi >= 2.20 -> "Adamantine (high surface brilliance, e.g., Diamond, Moissanite, Demantoid/Zircon high end)"
            incidentRi >= 1.85 -> "Sub-Adamantine (strong luster, e.g., High Zircon, Sphene, Demantoid)"
            incidentRi >= 1.65 -> "Sub-Adamantine to Vitreous (bright polish, e.g., Corundum, Spinel, Garnet, Tanzanite)"
            incidentRi >= 1.50 -> "Vitreous (classic glass-like polish, e.g., Beryl, Quartz, Tourmaline, Topaz)"
            else -> "Low Vitreous to Sub-Vitreous / Waxy (e.g., Opal, Fluorite)"
        }
        val minPavilion = (critical + 2.0).coerceAtMost(48.0)
        val guidance = "Pavilion main angles below ${String.format(java.util.Locale.US, "%.1f", critical)}° leak light (windowing). " +
            "Precision faceting typically starts ≥ ${String.format(java.util.Locale.US, "%.1f", minPavilion)}° (often ~40°–43° for corundum/beryl/quartz to balance tilt & brilliance)."
        return OpticalSurfacePhysics(
            incidentRi = incidentRi,
            transmittedRi = transmittedRi,
            criticalAngleDeg = critical,
            brewsterAngleDeg = brewster,
            fresnelReflectancePct = reflectancePct,
            lusterClass = luster,
            minPavilionWindowFreeDeg = minPavilion,
            lapidaryGuidance = guidance,
        )
    }

    /**
     * Kell (1975) / Tanaka precision distilled-water density (g/cm³) from 15 °C to 30 °C for
     * accurate hydrostatic specific gravity bench measurements.
     */
    fun waterDensityAtCelsius(tempC: Double): Double {
        val t = tempC.coerceIn(10.0, 35.0)
        // High-accuracy quadratic fit to Kell/Tanaka air-saturated water density (error < 0.00003 g/cm³)
        return (1.0 - ((t + 288.9414) / (508929.2 * (t + 68.12963))) * (t - 3.9863).pow(2))
            .coerceIn(0.994, 1.000)
    }

    val HEAVY_LIQUID_PRESETS: List<HeavyLiquidPreset> = listOf(
        HeavyLiquidPreset("Distilled Water (20 °C)", 0.9982, "Standard hydrostatic immersion liquid (safe, non-toxic)."),
        HeavyLiquidPreset("Distilled Water (25 °C)", 0.9970, "Warm room hydrostatic immersion correction (-0.12% vs. 20 °C)."),
        HeavyLiquidPreset("Saturated Salt Water", 1.0800, "Safe amber (~1.08) vs. plastic/copal float-sink screening."),
        HeavyLiquidPreset("Sodium Polytungstate (SPT)", 2.8900, "Non-toxic heavy liquid alternative (~2.85–3.10 SG; quartz floats, beryl/calcite near neutral)."),
        HeavyLiquidPreset("Bromoform (Ref Only)", 2.8900, "CAUTION: Toxic & volatile — fume hood & PPE required; reference benchmark only."),
        HeavyLiquidPreset("Methylene Iodide (Ref Only)", 3.3200, "CAUTION: Toxic & light-sensitive — fume hood & PPE required; reference benchmark only."),
    )

    val MOHS_KNOOP_TABLE: List<MohsKnoopReference> = listOf(
        MohsKnoopReference(1, "Talc", "~1–12", "Fingernail (~2.5) easily scratches; extreme care required."),
        MohsKnoopReference(2, "Gypsum", "~32", "Scratched by fingernail; pearl/amber/ivory fall near 2.5–4."),
        MohsKnoopReference(3, "Calcite", "~135", "Scratched by copper coin (~3); strong 3-direction cleavage."),
        MohsKnoopReference(4, "Fluorite", "~163", "Fragile 4-direction octahedral cleavage; unsuitable for rings."),
        MohsKnoopReference(5, "Apatite", "~430", "Near window glass (~5.5); pendant/earring wear only."),
        MohsKnoopReference(6, "Orthoclase", "~560", "Scratched by airborne quartz dust (Mohs 7)."),
        MohsKnoopReference(7, "Quartz", "~820", "Benchmark everyday abrasion threshold (household dust = quartz)."),
        MohsKnoopReference(8, "Topaz", "~1,340", "High scratch resistance, but basal cleavage lowers toughness."),
        MohsKnoopReference(9, "Corundum", "~1,800–2,000", "2.2×–2.4× Knoop jump above Quartz; excellent everyday durability."),
        MohsKnoopReference(10, "Diamond", "~7,000–8,000", "~4× Knoop jump above Corundum; directional cleavage still requires protection."),
    )

    // Standard international round-brilliant melee diamond sieve-size reference (#000 through #20)
    val MELEE_SIEVE_TABLE: List<MeleeSieveEntry> = listOf(
        MeleeSieveEntry("#000", 0.70, 0.80, 0.0025),
        MeleeSieveEntry("#00", 0.80, 0.90, 0.0040),
        MeleeSieveEntry("#0", 0.90, 1.00, 0.0050),
        MeleeSieveEntry("#1", 1.00, 1.10, 0.0065),
        MeleeSieveEntry("#2", 1.10, 1.20, 0.0080),
        MeleeSieveEntry("#3", 1.20, 1.30, 0.0100),
        MeleeSieveEntry("#4", 1.30, 1.40, 0.0125),
        MeleeSieveEntry("#5", 1.40, 1.50, 0.0150),
        MeleeSieveEntry("#6", 1.50, 1.60, 0.0180),
        MeleeSieveEntry("#6.5", 1.60, 1.70, 0.0200),
        MeleeSieveEntry("#7", 1.70, 1.80, 0.0240),
        MeleeSieveEntry("#7.5", 1.80, 1.90, 0.0280),
        MeleeSieveEntry("#8", 1.90, 2.00, 0.0330),
        MeleeSieveEntry("#8.5", 2.00, 2.10, 0.0380),
        MeleeSieveEntry("#9", 2.10, 2.20, 0.0430),
        MeleeSieveEntry("#9.5", 2.20, 2.30, 0.0500),
        MeleeSieveEntry("#10", 2.30, 2.40, 0.0560),
        MeleeSieveEntry("#10.5", 2.40, 2.50, 0.0630),
        MeleeSieveEntry("#11", 2.50, 2.60, 0.0700),
        MeleeSieveEntry("#11.5", 2.60, 2.70, 0.0800),
        MeleeSieveEntry("#12", 2.70, 2.80, 0.0900),
        MeleeSieveEntry("#13", 2.80, 3.00, 0.1050),
        MeleeSieveEntry("#14", 3.00, 3.10, 0.1150),
        MeleeSieveEntry("#15", 3.10, 3.20, 0.1250),
        MeleeSieveEntry("#16", 3.20, 3.40, 0.1450),
        MeleeSieveEntry("#17", 3.40, 3.60, 0.1750),
        MeleeSieveEntry("#18", 3.60, 3.80, 0.2000),
        MeleeSieveEntry("#19", 3.80, 4.00, 0.2400),
        MeleeSieveEntry("#20", 4.00, 4.10, 0.2650),
    )
}
