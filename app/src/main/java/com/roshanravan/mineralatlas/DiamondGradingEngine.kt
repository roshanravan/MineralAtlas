package com.roshanravan.mineralatlas

import kotlin.math.PI
import kotlin.math.tan

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Diamond Color (D–Z), Clarity (FL–I3),
 * Round Brilliant Proportions Geometry & Natural vs. HPHT/CVD Screening Engine (MineralAtlas v0.8.1).
 *
 * Scientific Guardrails:
 * - Screen color bars are educational references only (NEVER calibrated grading masterstones).
 * - Proportion zone assessments are educational geometric references (NOT official GIA cut reports).
 * - Screening workflow uses non-probabilistic disposition tiers (Pass / Refer / Alert) and never claims
 *   loupe-only certainty against modern CVD/HPHT lab-grown diamonds.
 */

internal data class DiamondGradingSource(val id: String, val title: String, val author: String, val year: String, val tier: String)
internal data class DiamondColorGroup(val id: String, val group: String, val grades: List<String>, val visualTintNote: String, val mountingNote: String, val fluorescenceNote: String)
internal data class DiamondClarityGrade(val grade: String, val name: String, val criteria10x: String)
internal data class DiamondClarityFactor(val factor: String, val detail: String)
internal data class DiamondClarityCharacteristic(val name: String, val kind: String, val detail: String)
internal data class DiamondProportionPreset(val id: String, val label: String, val tablePct: Double, val crownAngle: Double, val pavilionAngle: Double, val girdlePct: Double, val culetPct: Double)
internal data class DiamondScreeningTypeEntry(val type: String, val nitrogen: String, val screeningSignificance: String)
internal data class ScreeningInstrumentProfile(val name: String, val whatItSeparates: String, val criticalLimitation: String)
internal data class ScreeningSignalItem(val id: String, val label: String, val category: String)

internal data class DiamondGradingDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<DiamondGradingSource>,
    val colorGroups: List<DiamondColorGroup>,
    val clarityGrades: List<DiamondClarityGrade>,
    val clarityFactors: List<DiamondClarityFactor>,
    val clarityCharacteristics: List<DiamondClarityCharacteristic>,
    val proportionPresets: List<DiamondProportionPreset>,
    val diamondTypes: List<DiamondScreeningTypeEntry>,
    val screeningInstruments: List<ScreeningInstrumentProfile>,
    val screeningSignals: List<ScreeningSignalItem>,
)

internal data class ProportionAnalysisResult(
    val tablePct: Double,
    val crownAngle: Double,
    val pavilionAngle: Double,
    val girdlePct: Double,
    val culetPct: Double,
    val crownHeightPct: Double,
    val pavilionDepthPct: Double,
    val totalDepthPct: Double,
    val educationalZone: String,
    val opticalFeedback: List<String>,
)

internal data class ScreeningDispositionResult(
    val disposition: String,
    val explanation: String,
    val recommendedNextSteps: List<String>,
)

internal object DiamondGradingEngine {

    /**
     * Exact trigonometric Round Brilliant cross-section calculation + documented educational proportion zones.
     */
    fun analyzeProportions(
        tablePct: Double,
        crownAngleDeg: Double,
        pavilionAngleDeg: Double,
        girdlePct: Double = 3.5,
        culetPct: Double = 0.0,
    ): ProportionAnalysisResult {
        val t = tablePct.coerceIn(40.0, 75.0)
        val ca = crownAngleDeg.coerceIn(22.0, 46.0)
        val pa = pavilionAngleDeg.coerceIn(35.0, 46.0)
        val g = girdlePct.coerceIn(1.0, 10.0)
        val c = culetPct.coerceIn(0.0, 12.0)

        val crownHeight = ((100.0 - t) / 2.0) * tan(ca * PI / 180.0)
        val pavilionDepth = ((100.0 - c) / 2.0) * tan(pa * PI / 180.0)
        val totalDepth = crownHeight + g + pavilionDepth

        val notes = mutableListOf<String>()
        if (pa < 40.0) notes.add("Shallow pavilion angle (<40.0°): risk of light leakage / 'fisheye' girdle reflection.")
        if (pa > 41.6) notes.add("Steep pavilion angle (>41.6°): risk of dark center 'nailhead' extinction.")
        if (ca < 31.5) notes.add("Low crown angle (<31.5°): reduced dispersion (spectral fire).")
        if (ca > 36.5) notes.add("High crown angle (>36.5°): elevated crown profile (typical of antique OEC/OMC or steep modern cuts).")
        if (t < 52.0) notes.add("Small table (<52%): vintage/historic proportion profile (compare in Historical Cut Evolution).")
        if (t > 62.0) notes.add("Wide table (>62%): prioritizes spread over crown fire.")
        if (totalDepth > 64.5) notes.add("Deep total depth (>64.5%): stone faces up smaller than average for its carat weight.")
        if (totalDepth < 57.5) notes.add("Shallow total depth (<57.5%): risk of light leakage across table.")
        if (c >= 3.0) notes.add("Visible open culet (${String.format(java.util.Locale.US, "%.1f", c)}%): classic indicator of antique Old Mine / Old European cuts.")
        if (notes.isEmpty()) notes.add("Well-balanced crown/pavilion inverse relationship supporting strong brightness and fire.")

        val zone = when {
            t in 52.0..62.0 && ca in 31.5..36.5 && pa in 40.4..41.2 && totalDepth in 58.0..63.2 && g <= 5.0 && c <= 1.5 ->
                "Educational Zone: Excellent-Target Proportions (Balanced Light Return)"
            t in 50.0..64.0 && ca in 30.0..37.5 && pa in 40.0..41.8 && totalDepth in 56.5..64.5 && c <= 2.5 ->
                "Educational Zone: Very Good / Good Proportions"
            c >= 3.0 && t <= 53.0 && ca >= 36.0 ->
                "Historic / Antique Cut Profile (Old European / Old Mine Geometry)"
            else ->
                "Educational Zone: Fair / Poor Optical Balance (Leakage or Extinction Risk)"
        }

        return ProportionAnalysisResult(
            tablePct = t,
            crownAngle = ca,
            pavilionAngle = pa,
            girdlePct = g,
            culetPct = c,
            crownHeightPct = crownHeight,
            pavilionDepthPct = pavilionDepth,
            totalDepthPct = totalDepth,
            educationalZone = zone,
            opticalFeedback = notes,
        )
    }

    /**
     * Evaluates observed diamond screening signals into transparent non-probabilistic disposition tiers.
     */
    fun evaluateScreening(selectedSignalIds: Set<String>): ScreeningDispositionResult {
        if (selectedSignalIds.isEmpty()) {
            return ScreeningDispositionResult(
                disposition = "Awaiting Screening Observations",
                explanation = "Select one or more observed optical, UV, physical, or screener signals above to evaluate disposition.",
                recommendedNextSteps = listOf(
                    "Step 1: Confirm stone is diamond (rule out CZ & Synthetic Moissanite via dual thermal/electrical + 10× doubling check).",
                    "Step 2: Screen Type Ia vs. Type IIa (UV-transparency screener or 415.5 nm spectroscopy).",
                    "Step 3: Refer ALL Type IIa, Type Ib, Type IIb, or anomalous SWUV/phosphorescence stones to FTIR/PL/DiamondView.",
                ),
            )
        }
        val simulantAlerts = selectedSignalIds.intersect(setOf("sig_doubling_elec", "sig_fails_thermal"))
        val lgdTriggers = selectedSignalIds.intersect(setOf("sig_uv_transparent", "sig_swuv_phospho", "sig_magnetic_flux", "sig_columnar_strain"))
        val naturalCues = selectedSignalIds.intersect(setOf("sig_cape_415", "sig_lwuv_blue", "sig_tatami", "sig_natural_xtals"))

        return when {
            simulantAlerts.isNotEmpty() -> ScreeningDispositionResult(
                disposition = "ALERT — Diamond Simulant Indicators Detected",
                explanation = "Selected signals indicate non-diamond simulant behavior (Synthetic Moissanite if back-facet doubling + conductive; Cubic Zirconia/glass if thermal test fails & high SG).",
                recommendedNextSteps = listOf(
                    "Verify pavilion facet-edge doubling at an off-axis angle under 10× magnification (Moissanite DR 0.043).",
                    "Cross-check millimeter weight estimate vs. actual carat weight (CZ weighs ~1.7× diamond for identical mm size).",
                ),
            )
            lgdTriggers.isNotEmpty() -> ScreeningDispositionResult(
                disposition = "REFER — Mandatory Laboratory Verification (Type IIa / Potential HPHT or CVD)",
                explanation = buildString {
                    append("One or more high-priority screening triggers detected (${lgdTriggers.size} trigger(s)). ")
                    if ("sig_magnetic_flux" in lgdTriggers) append("Metallic flux/magnet response strongly flags HPHT lab-grown diamond. ")
                    if ("sig_columnar_strain" in lgdTriggers) append("Columnar strain/graphitic pinpoints strongly flag CVD lab-grown diamond. ")
                    if ("sig_uv_transparent" in lgdTriggers) append("Type IIa UV-transparency occurs in ~1–2% of natural diamonds AND in nearly all colorless CVD/HPHT lab-grown diamonds. ")
                }.trim(),
                recommendedNextSteps = listOf(
                    "Submit to a recognized gemological laboratory for FTIR + Cryo-Photoluminescence (PL 737 nm SiV / 883 nm Ni) + DiamondView deep-UV imaging.",
                    "Do NOT declare natural or lab-grown status from thermal testers or loupe inspection alone.",
                ),
            )
            naturalCues.size >= 2 -> ScreeningDispositionResult(
                disposition = "PASS (Bench Screen) — Concordant Natural Type Ia Indicators",
                explanation = "Multiple concordant Type Ia indicators (${naturalCues.size} cues) align with natural diamond growth. Remember that natural Type Ia diamonds can still undergo HPHT or irradiation color treatments.",
                recommendedNextSteps = listOf(
                    "Verify absence of laser drill holes (L) and fracture-filling flash effects under darkfield lighting.",
                    "For high-value or fancy-colored stones, confirm natural color origin via an independent laboratory certificate.",
                ),
            )
            else -> ScreeningDispositionResult(
                disposition = "INCONCLUSIVE — Corroborate With Type IIa UV Screener",
                explanation = "A single bench cue is insufficient to rule out modern CVD/HPHT lab-grown diamonds.",
                recommendedNextSteps = listOf(
                    "Run UV-transparency Type IIa screening and check SWUV vs. LWUV + phosphorescence in a darkened cabinet.",
                    "Inspect under cross-polarized filters for natural tatami vs. CVD columnar strain.",
                ),
            )
        }
    }
}
