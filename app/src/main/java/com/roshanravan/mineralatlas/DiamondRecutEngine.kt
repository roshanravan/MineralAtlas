package com.roshanravan.mineralatlas

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

/**
 * Pure Kotlin (zero Android imports, deterministic, offline) Diamond Recut & Yield Planner Engine
 * for MineralAtlas v1.2.0+.
 *
 * Implements the six scientifically qualified Round Brilliant modules:
 *  1. Diamond Geometry Calculator (exact forward/reverse trigonometry & diagnostics)
 *  2. Round Brilliant Recut Planner (User-Defined, Balanced Proportions, Maximum Modeled Retention
 *     Within Selected Proportions)
 *  3. Weight & Yield Analysis (separate density-based & original-weight-calibrated estimates +
 *     independent Modeled Measurement Sensitivity Range without silent clamping)
 *  4. Interactive 2D Geometry Comparison (shared vertices + synchronized containment preview)
 *  5. Commercial Weight Threshold Analysis (0.30..10.00 ct + custom; impossible-threshold check)
 *  6. Exact BigDecimal Financial Recut Analysis (integrates with DiamondPriceEngine / Rapaport / CSV / Manual)
 *
 * Scientific Safeguards:
 * - Every result is explicitly classified as CALCULATED, MODELED_ESTIMATE, or CANNOT_DETERMINE.
 * - Real-world manufacturing accuracy has NOT been empirically established.
 * - Balanced Proportions is a descriptive geometric configuration, NOT a laboratory cut grade guarantee.
 * - Supports Round Brilliant diamonds only; excludes unsupported fancy-shape recuts, quantitative
 *   chip-removal yield, 2D-to-3D inclusion-removal yield, and numerical breakage probabilities.
 */

internal object RecutEngineConstants {
    const val DIAMOND_DENSITY_G_CM3: Double = 3.52
    const val CARAT_PER_MM3: Double = DIAMOND_DENSITY_G_CM3 / 200.0 // 0.0176 ct/mm³ (exact: 1 ct = 0.2 g)
    const val POLYHEDRON_K57_FACTOR: Double = 0.99806 // Verified 112-triangle 57-facet mesh / 2D frustum ratio
    const val GIA_EMPIRICAL_ROUND_FACTOR: Double = 0.0061

    // Explicitly labeled Software Scope & Model-Consistency Thresholds (NOT universal gemological rules)
    const val SCOPE_MAX_OUT_OF_ROUND_PCT: Double = 15.0
    const val CONSISTENCY_DEPTH_REJECT_PTS: Double = 4.5
    const val CONSISTENCY_DEPTH_WARN_PTS: Double = 2.0
    const val CONSISTENCY_WEIGHT_RATIO_WARN_FRAC: Double = 0.12
    const val FLOAT_EPSILON: Double = 1e-6

    val STANDARD_COMMERCIAL_THRESHOLDS_CT: List<Double> = listOf(
        0.30, 0.50, 0.70, 0.90, 1.00, 1.50, 2.00, 3.00, 4.00, 5.00, 10.00
    )

    const val EMPIRICAL_LIMITATION_NOTICE: String =
        "Real-world manufacturing accuracy has not been empirically established. Modeled estimates and sensitivity ranges reflect the idealized meridional model and supplied tolerances only."

    const val MODEL_NOT_3D_SCAN_NOTICE: String =
        "Idealized 2D meridional geometric model — NOT a physical 3D optical reconstruction of the individual diamond. Confirm actual cutting feasibility on a 3D scanner with a qualified cutter."

    const val NO_GRADE_GUARANTEE_NOTICE: String =
        "Geometric target configurations do NOT predict or guarantee official GIA/AGS cut, color, or clarity grades."

    val DECIMAL_CTX: MathContext = MathContext.DECIMAL128
}

internal enum class RecutResultClass(val label: String) {
    CALCULATED("CALCULATED"),
    MODELED_ESTIMATE("MODELED ESTIMATE"),
    CANNOT_DETERMINE("CANNOT DETERMINE"),
}

internal enum class RecutInputMode(val key: String, val label: String) {
    BASIC("basic", "Basic Mode"),
    ADVANCED("advanced", "Advanced Mode");

    companion object {
        fun fromKey(raw: String?): RecutInputMode =
            if (raw.equals("basic", ignoreCase = true)) BASIC else ADVANCED
    }
}

internal enum class RecutScenarioKind(val key: String, val label: String) {
    USER_DEFINED("user_defined", "User-Defined Target"),
    BALANCED_PROPORTIONS("balanced", "Balanced Proportions"),
    MAX_RETENTION_SELECTED("max_retention", "Maximum Modeled Retention Within Selected Proportions");

    companion object {
        fun fromKey(raw: String?): RecutScenarioKind =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: BALANCED_PROPORTIONS
    }
}

internal data class RecutTolerances(
    val dMinTolMm: Double = 0.02,
    val dMaxTolMm: Double = 0.02,
    val depthTolMm: Double = 0.02,
    val crownAngleTolDeg: Double = 0.3,
    val pavilionAngleTolDeg: Double = 0.3,
    val weightTolCt: Double = 0.005,
)

internal data class RecutDiamondInput(
    val weightCt: Double?,
    val dMinMm: Double?,
    val dMaxMm: Double?,
    val depthMm: Double?,
    val tablePct: Double? = null,
    val crownAngleDeg: Double? = null,
    val pavilionAngleDeg: Double? = null,
    val girdlePct: Double? = null,
    val culetPct: Double? = null,
    val tolerances: RecutTolerances = RecutTolerances(),
    val stoneLabel: String = "",
)

internal data class RecutTargetSpec(
    val kind: RecutScenarioKind,
    val displayName: String,
    val tablePct: Double,
    val crownAngleDeg: Double,
    val pavilionAngleDeg: Double,
    val girdlePct: Double,
    val culetPct: Double = 0.0,
    val searchSpaceDisclosed: String? = null,
) {
    companion object {
        val BALANCED_DEFAULT = RecutTargetSpec(
            kind = RecutScenarioKind.BALANCED_PROPORTIONS,
            displayName = "Balanced Proportions (57% / 34.5° / 40.8° / 3.0% G)",
            tablePct = 57.0,
            crownAngleDeg = 34.5,
            pavilionAngleDeg = 40.8,
            girdlePct = 3.0,
            culetPct = 0.0,
        )
    }
}

internal data class RecutGeometryProfile(
    val diameterMinorMm: Double,
    val diameterMajorMm: Double,
    val tablePct: Double,
    val crownAngleDeg: Double,
    val pavilionAngleDeg: Double,
    val girdlePct: Double,
    val culetPct: Double,
    val crownHeightPct: Double,
    val pavilionDepthPct: Double,
    val totalDepthPct: Double,
    val crownHeightMm: Double,
    val girdleThickMm: Double,
    val pavilionDepthMm: Double,
    val totalDepthMm: Double,
    val zTable: Double,
    val zGirdleTop: Double,
    val zGirdleBot: Double,
    val zCulet: Double,
    val rTable: Double,
    val rGirdle: Double,
    val rCulet: Double,
    val frustumVolumeMm3: Double,
    val ellipticalVolumeMm3: Double,
    val polyhedron57VolumeMm3: Double,
    val densityWeightCt: Double,
) {
    fun shiftedBy(deltaZMm: Double): RecutGeometryProfile = copy(
        zTable = zTable + deltaZMm,
        zGirdleTop = zGirdleTop + deltaZMm,
        zGirdleBot = zGirdleBot + deltaZMm,
        zCulet = zCulet + deltaZMm,
    )
}

internal data class RecutGeometryAnalysis(
    val classification: RecutResultClass,
    val valid: Boolean,
    val errors: List<String>,
    val warnings: List<String>,
    val dAvgMm: Double? = null,
    val outOfRoundPct: Double? = null,
    val measuredDepthPct: Double? = null,
    val giaEmpiricalWeightCt: Double? = null,
    val giaWeightRatio: Double? = null,
    val geometricDepthPct: Double? = null,
    val depthConsistencyDiffPct: Double? = null,
    val crownHeightPct: Double? = null,
    val pavilionDepthPct: Double? = null,
    val originalProfile: RecutGeometryProfile? = null,
    val actualToModeledWeightRatio: Double? = null,
    val antiquePreservationAdvisory: String? = null,
)

internal data class RecutContainmentCheck(
    val fitsInsideIdealizedModel: Boolean,
    val violatedRegions: List<String>,
    val feasibleDeltaZMinMm: Double?,
    val feasibleDeltaZMaxMm: Double?,
    val bestPreviewDeltaZMm: Double,
)

/**
 * Modeled Measurement Sensitivity Range computed by evaluating independent valid variations
 * of (dMin, dMax, crownAngle, pavilionAngle, weight) respecting dMin <= dMax and physical bounds.
 * Explicitly NOT a statistically proven confidence interval or real-world manufacturing bound.
 */
internal data class ModeledSensitivityRange(
    val label: String = "Modeled Measurement Sensitivity Range",
    val lowWeightCt: Double,
    val centralWeightCt: Double,
    val highWeightCt: Double,
    val lowDiameterMm: Double,
    val highDiameterMm: Double,
    val evaluatedValidPerturbations: Int,
    val includedSources: List<String>,
    val excludedSources: List<String>,
    val notice: String = RecutEngineConstants.EMPIRICAL_LIMITATION_NOTICE,
)

internal data class RecutScenarioEvaluation(
    val kind: RecutScenarioKind,
    val displayName: String,
    val classification: RecutResultClass,
    val reasonIfCannotDetermine: String? = null,
    val targetSpec: RecutTargetSpec? = null,
    val maxModeledDiameterMm: Double? = null,
    val modeledFinishedDepthMm: Double? = null,
    val optimalDeltaZMm: Double? = null,
    val originalMeasuredWeightCt: Double? = null,
    /** Raw density-based 57-facet modeled weight (NEVER silently clamped). */
    val rawDensityBasedWeightCt: Double? = null,
    /** Original-weight-calibrated modeled weight: W_meas * (V_target / V_orig) (NEVER silently clamped). */
    val calibratedModeledWeightCt: Double? = null,
    /** True when raw density-based target weight exceeds original measured weight (model disagreement). */
    val densityExceedsMeasuredWarning: String? = null,
    val estimatedMaterialLossCt: Double? = null,
    val retentionPct: Double? = null,
    val sensitivityRange: ModeledSensitivityRange? = null,
    val fullDiameterContainment: RecutContainmentCheck? = null,
    val originalProfile: RecutGeometryProfile? = null,
    val inscribedTargetProfile: RecutGeometryProfile? = null,
    /** Full-diameter target shifted by the EXACT `bestPreviewDeltaZMm` evaluated by containment solver! */
    val fullDiameterPreviewProfile: RecutGeometryProfile? = null,
    val limitations: List<String> = emptyList(),
)

internal data class RecutThresholdAnalysis(
    val thresholdCt: Double,
    val arithmeticClass: RecutResultClass,
    val modeledCrossingClass: RecutResultClass,
    val originalWeightCt: Double?,
    val thresholdExceedsOriginalWeight: Boolean,
    val maxAllowableLossCt: Double?,
    val requiredRetentionPct: Double?,
    val modeledWeightCt: Double?,
    val modeledDistanceCt: Double?,
    val modeledCrossesBelow: Boolean?,
    val sensitivityRangeCrosses: Boolean?,
    val summary: String,
)

internal data class RecutFinancialInput(
    val originalWeightCt: Double?,
    val finishedWeightCt: Double?,
    val isManualFinishedWeightOverride: Boolean = false,
    val originalMarketPricePerCtUsd: BigDecimal?,
    val originalDiscountPct: BigDecimal = BigDecimal.ZERO,
    val originalAcquisitionCostUsd: BigDecimal? = null,
    val expectedFinishedPricePerCtUsd: BigDecimal?,
    val expectedFinishedDiscountPct: BigDecimal = BigDecimal.ZERO,
    val recuttingCostUsd: BigDecimal = BigDecimal.ZERO,
    val laboratoryFeeUsd: BigDecimal = BigDecimal.ZERO,
    val shippingCostUsd: BigDecimal = BigDecimal.ZERO,
    val insuranceCostUsd: BigDecimal = BigDecimal.ZERO,
    val otherExpensesUsd: BigDecimal = BigDecimal.ZERO,
    val sensitivityLowWeightCt: Double? = null,
    val sensitivityHighWeightCt: Double? = null,
    val pricingSourceNote: String = "Manual Pricing",
)

internal data class RecutFinancialResult(
    val classification: RecutResultClass,
    val errors: List<String> = emptyList(),
    val isManualFinishedWeightOverride: Boolean = false,
    val effectiveOriginalNetPerCtUsd: BigDecimal? = null,
    val effectiveFinishedNetPerCtUsd: BigDecimal? = null,
    val originalMarketValueUsd: BigDecimal? = null,
    val expectedFinishedMarketValueUsd: BigDecimal? = null,
    val totalExpensesUsd: BigDecimal? = null,
    val netMarketImprovementUsd: BigDecimal? = null,
    val tradingProfitVsAcquisitionUsd: BigDecimal? = null,
    val breakEvenFinishedPricePerCtUsd: BigDecimal? = null,
    val breakEvenFinishedWeightCt: BigDecimal? = null,
    val roiVsOriginalMarketPct: BigDecimal? = null,
    val roiVsAcquisitionPct: BigDecimal? = null,
    val netImprovementLowSensitivityUsd: BigDecimal? = null,
    val netImprovementHighSensitivityUsd: BigDecimal? = null,
    val pricingSourceNote: String = "",
)

internal enum class RecutExamObservation(val key: String, val label: String, val guidance: String) {
    FEATHERS("feathers", "Existing surface-reaching feathers", "Verify orientation relative to {111} cleavage under 10×–40× magnification with a qualified cutter."),
    CHIPS("chips", "Existing girdle or facet chips", "Calipers cannot measure 3D chip geometry; physical 3D optical scanning is required before cutting."),
    CAVITIES("cavities", "Surface cavities", "Open cavities can conceal irregular subsurface voids; specialist cutter inspection advised."),
    THIN_GIRDLE("thin_girdle", "Very thin / knife-edge girdle areas", "Elevated edge-chipping risk during dopping and blocking."),
    DURABILITY("durability", "Durability or anomalous strain concerns", "Inspect under crossed polarizers (polariscope) for severe internal strain before wheel work."),
    TREATMENTS("treatments", "Treatment concerns (fracture filling / HPHT / laser)", "Never heat or polish fracture-filled stones without prior specialist evaluation and disclosure."),
    REPAIRS("repairs", "Previous repairs or burn marks", "Review prior thermal/mechanical history with cutter."),
    ANTIQUE_PRESERVATION("antique_preservation", "Potential antique / historical cut preservation", "Evaluate intact estate/collector market value before altering historic cut proportions."),
}

internal data class SavedRecutEvaluation(
    val id: String,
    val savedEpochMs: Long,
    val stoneLabel: String,
    val inputMode: RecutInputMode,
    val weightText: String,
    val dMinText: String,
    val dMaxText: String,
    val depthText: String,
    val tableText: String,
    val crownAngleText: String,
    val pavilionAngleText: String,
    val girdleText: String,
    val culetText: String,
    val selectedScenarioKind: RecutScenarioKind,
    val targetTableText: String,
    val targetCrownAngleText: String,
    val targetPavilionAngleText: String,
    val targetGirdleText: String,
    val targetCuletText: String,
    val thresholdText: String,
    val origColor: String,
    val origClarity: String,
    val finColor: String,
    val finClarity: String,
    val origPriceText: String,
    val origAdjText: String,
    val finPriceText: String,
    val finAdjText: String,
    val acqCostText: String,
    val cutCostText: String,
    val labCostText: String,
    val shipCostText: String,
    val insCostText: String,
    val otherCostText: String,
    val manualFinWeightOverrideText: String,
    val observations: List<String>,
    val linkedPlotId: String? = null,
    val notes: String = "",
)

internal object DiamondRecutEngine {

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI
    private fun isFinitePos(v: Double?): Boolean = v != null && v.isFinite() && v > 0.0
    private fun isFiniteNonNeg(v: Double?): Boolean = v != null && v.isFinite() && v >= 0.0

    fun parsePositiveDouble(raw: String?): Double? =
        raw?.trim()?.replace(",", "")?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

    fun parseNonNegativeDouble(raw: String?): Double? =
        raw?.trim()?.replace(",", "")?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

    // ── Module 1: Exact Analytical Geometry Identities (CALCULATED) ──────────

    fun crownHeightPctFromAngle(tablePct: Double, crownAngleDeg: Double): Double =
        0.5 * (100.0 - tablePct) * tan(degToRad(crownAngleDeg))

    fun crownAngleDegFromHeightPct(tablePct: Double, crownHeightPct: Double): Double {
        val denom = 0.5 * (100.0 - tablePct)
        if (denom <= 0.0 || !crownHeightPct.isFinite() || crownHeightPct < 0.0) return Double.NaN
        return radToDeg(atan(crownHeightPct / denom))
    }

    fun pavilionDepthPctFromAngle(culetPct: Double, pavilionAngleDeg: Double): Double =
        0.5 * (100.0 - culetPct) * tan(degToRad(pavilionAngleDeg))

    fun pavilionAngleDegFromDepthPct(culetPct: Double, pavilionDepthPct: Double): Double {
        val denom = 0.5 * (100.0 - culetPct)
        if (denom <= 0.0 || !pavilionDepthPct.isFinite() || pavilionDepthPct < 0.0) return Double.NaN
        return radToDeg(atan(pavilionDepthPct / denom))
    }

    fun frustumVolumeMm3(r1: Double, r2: Double, h: Double): Double {
        if (!r1.isFinite() || !r2.isFinite() || !h.isFinite() || h <= 0.0 || r1 < 0.0 || r2 < 0.0) return 0.0
        return (PI * h / 3.0) * (r1 * r1 + r1 * r2 + r2 * r2)
    }

    fun buildProfile(
        dMinMm: Double,
        dMaxMm: Double,
        tablePct: Double,
        crownAngleDeg: Double,
        pavilionAngleDeg: Double,
        girdlePct: Double,
        culetPct: Double,
    ): RecutGeometryProfile {
        val dAvg = 0.5 * (dMinMm + dMaxMm)
        val rG = dMinMm / 2.0
        val tFrac = tablePct / 100.0
        val cFrac = culetPct / 100.0
        val rT = rG * tFrac
        val rC = rG * cFrac

        val chPct = crownHeightPctFromAngle(tablePct, crownAngleDeg)
        val pdPct = pavilionDepthPctFromAngle(culetPct, pavilionAngleDeg)
        val totPct = chPct + girdlePct + pdPct

        val chMm = (chPct / 100.0) * dAvg
        val gMm = (girdlePct / 100.0) * dAvg
        val pdMm = (pdPct / 100.0) * dAvg
        val totalDepthMm = chMm + gMm + pdMm
        val halfG = gMm / 2.0

        val vFrustum = frustumVolumeMm3(rT, rG, chMm) + (PI * rG * rG * gMm) + frustumVolumeMm3(rG, rC, pdMm)
        val vEllip = vFrustum * (dMaxMm / dMinMm)
        val v57 = vEllip * RecutEngineConstants.POLYHEDRON_K57_FACTOR
        val wDensity = v57 * RecutEngineConstants.CARAT_PER_MM3

        return RecutGeometryProfile(
            diameterMinorMm = dMinMm,
            diameterMajorMm = dMaxMm,
            tablePct = tablePct,
            crownAngleDeg = crownAngleDeg,
            pavilionAngleDeg = pavilionAngleDeg,
            girdlePct = girdlePct,
            culetPct = culetPct,
            crownHeightPct = chPct,
            pavilionDepthPct = pdPct,
            totalDepthPct = totPct,
            crownHeightMm = chMm,
            girdleThickMm = gMm,
            pavilionDepthMm = pdMm,
            totalDepthMm = totalDepthMm,
            zTable = halfG + chMm,
            zGirdleTop = halfG,
            zGirdleBot = -halfG,
            zCulet = -halfG - pdMm,
            rTable = rT,
            rGirdle = rG,
            rCulet = rC,
            frustumVolumeMm3 = vFrustum,
            ellipticalVolumeMm3 = vEllip,
            polyhedron57VolumeMm3 = v57,
            densityWeightCt = wDensity,
        )
    }

    fun validateTolerances(tol: RecutTolerances): List<String> = buildList {
        if (!isFiniteNonNeg(tol.dMinTolMm) || tol.dMinTolMm > 0.5) add("D_min tolerance must be between 0 and 0.50 mm.")
        if (!isFiniteNonNeg(tol.dMaxTolMm) || tol.dMaxTolMm > 0.5) add("D_max tolerance must be between 0 and 0.50 mm.")
        if (!isFiniteNonNeg(tol.depthTolMm) || tol.depthTolMm > 0.5) add("Depth tolerance must be between 0 and 0.50 mm.")
        if (!isFiniteNonNeg(tol.crownAngleTolDeg) || tol.crownAngleTolDeg > 3.0) add("Crown angle tolerance must be between 0° and 3.0°.")
        if (!isFiniteNonNeg(tol.pavilionAngleTolDeg) || tol.pavilionAngleTolDeg > 3.0) add("Pavilion angle tolerance must be between 0° and 3.0°.")
        if (!isFiniteNonNeg(tol.weightTolCt) || tol.weightTolCt > 0.25) add("Weight tolerance must be between 0 and 0.25 ct.")
    }

    fun analyzeGeometry(input: RecutDiamondInput, mode: RecutInputMode): RecutGeometryAnalysis {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (!isFinitePos(input.weightCt) || input.weightCt!! > 500.0) {
            errors.add("Enter a valid actual carat weight (0.01–500.00 ct).")
        }
        if (!isFinitePos(input.dMinMm)) errors.add("Enter a valid positive minimum diameter D_min (mm).")
        if (!isFinitePos(input.dMaxMm)) errors.add("Enter a valid positive maximum diameter D_max (mm).")
        if (!isFinitePos(input.depthMm)) errors.add("Enter a valid positive total depth (mm).")

        if (isFinitePos(input.dMinMm) && isFinitePos(input.dMaxMm) && input.dMinMm!! > input.dMaxMm!! + 1e-9) {
            errors.add("Minimum diameter D_min cannot exceed maximum diameter D_max.")
        }

        if (mode == RecutInputMode.ADVANCED) {
            errors.addAll(validateTolerances(input.tolerances))
        }

        if (errors.isNotEmpty()) {
            return RecutGeometryAnalysis(
                classification = RecutResultClass.CANNOT_DETERMINE,
                valid = false,
                errors = errors,
                warnings = warnings,
            )
        }

        val w = input.weightCt!!
        val dMin = input.dMinMm!!
        val dMax = input.dMaxMm!!
        val depth = input.depthMm!!
        val dAvg = 0.5 * (dMin + dMax)
        val oorPct = ((dMax - dMin) / dAvg) * 100.0
        val measuredDepthPct = (depth / dAvg) * 100.0

        if (oorPct > RecutEngineConstants.SCOPE_MAX_OUT_OF_ROUND_PCT) {
            errors.add(
                "Out-of-roundness (${String.format(Locale.US, "%.1f%%", oorPct)}) exceeds this software's " +
                    "${RecutEngineConstants.SCOPE_MAX_OUT_OF_ROUND_PCT.toInt()}% Round Brilliant scope threshold. Fancy-shape recutting is not supported."
            )
        }
        if (measuredDepthPct !in 38.0..85.0) {
            errors.add(
                "Measured total depth (${String.format(Locale.US, "%.1f%%", measuredDepthPct)}) is outside the software's Round Brilliant geometry scope (38%–85%)."
            )
        }

        val giaEst = RecutEngineConstants.GIA_EMPIRICAL_ROUND_FACTOR * dAvg * dAvg * depth
        val giaRatio = if (giaEst > 0.0) w / giaEst else null

        var geomDepthPct: Double? = null
        var depthDiffPct: Double? = null
        var chPct: Double? = null
        var pdPct: Double? = null
        var origProfile: RecutGeometryProfile? = null
        var actToModelRatio: Double? = null
        var antiqueNote: String? = null

        if (errors.isEmpty() && mode == RecutInputMode.ADVANCED) {
            val missing = buildList {
                if (input.tablePct == null) add("Table %")
                if (input.crownAngleDeg == null) add("Crown Angle (°)")
                if (input.pavilionAngleDeg == null) add("Pavilion Angle (°)")
                if (input.girdlePct == null) add("Girdle %")
            }
            if (missing.isEmpty()) {
                val t = input.tablePct!!
                val ca = input.crownAngleDeg!!
                val pa = input.pavilionAngleDeg!!
                val g = input.girdlePct!!
                val c = input.culetPct ?: 0.0

                if (!t.isFinite() || t !in 35.0..80.0) errors.add("Table % must be between 35% and 80%.")
                if (!ca.isFinite() || ca !in 18.0..50.0) errors.add("Crown angle must be between 18° and 50°.")
                if (!pa.isFinite() || pa !in 32.0..52.0) errors.add("Pavilion angle must be between 32° and 52°.")
                if (!g.isFinite() || g !in 0.3..14.0) errors.add("Girdle % must be between 0.3% and 14.0%.")
                if (!c.isFinite() || c !in 0.0..18.0 || c >= t) errors.add("Culet % must be between 0% and 18% (and smaller than Table %).")

                if (errors.isEmpty()) {
                    val prof = buildProfile(dMin, dMax, t, ca, pa, g, c)
                    chPct = prof.crownHeightPct
                    pdPct = prof.pavilionDepthPct
                    geomDepthPct = prof.totalDepthPct
                    depthDiffPct = measuredDepthPct - prof.totalDepthPct
                    origProfile = prof
                    actToModelRatio = if (prof.densityWeightCt > 0.0) w / prof.densityWeightCt else null

                    if (abs(depthDiffPct) > RecutEngineConstants.CONSISTENCY_DEPTH_REJECT_PTS) {
                        errors.add(
                            "Model-consistency check failed: measured Depth% (${String.format(Locale.US, "%.2f%%", measuredDepthPct)}) " +
                                "disagrees with CH%+G%+PD% (${String.format(Locale.US, "%.2f%%", prof.totalDepthPct)}) by " +
                                "${String.format(Locale.US, "%+.2f", depthDiffPct)} percentage points (software rejection threshold: ±${RecutEngineConstants.CONSISTENCY_DEPTH_REJECT_PTS} pts)."
                        )
                    } else if (abs(depthDiffPct) > RecutEngineConstants.CONSISTENCY_DEPTH_WARN_PTS) {
                        warnings.add(
                            "Model-consistency advisory: depth residual is ${String.format(Locale.US, "%+.2f", depthDiffPct)} pts " +
                                "(software advisory threshold: ±${RecutEngineConstants.CONSISTENCY_DEPTH_WARN_PTS} pts — check girdle uniformity or report rounding)."
                        )
                    }

                    if (actToModelRatio != null && abs(actToModelRatio - 1.0) > RecutEngineConstants.CONSISTENCY_WEIGHT_RATIO_WARN_FRAC) {
                        warnings.add(
                            "Model-consistency advisory: measured weight differs from density-based 57-facet modeled weight by " +
                                "${String.format(Locale.US, "%+.1f%%", (actToModelRatio - 1.0) * 100.0)} (software advisory threshold: ±${(RecutEngineConstants.CONSISTENCY_WEIGHT_RATIO_WARN_FRAC * 100).toInt()}%). " +
                                "Verify actual geometry and compare both density-based and calibrated estimates carefully."
                        )
                    }

                    if ((t <= 53.0 && ca >= 37.0) || c >= 3.5) {
                        antiqueNote = "Advisory: Entered proportions resemble historic pre-modern cuts (small table, high crown, or open culet). " +
                            "Proportions alone cannot establish antique origin — evaluate intact antique market value before recutting."
                    }
                }
            }
        }

        return RecutGeometryAnalysis(
            classification = if (errors.isEmpty()) RecutResultClass.CALCULATED else RecutResultClass.CANNOT_DETERMINE,
            valid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            dAvgMm = dAvg,
            outOfRoundPct = oorPct,
            measuredDepthPct = measuredDepthPct,
            giaEmpiricalWeightCt = giaEst,
            giaWeightRatio = giaRatio,
            geometricDepthPct = geomDepthPct,
            depthConsistencyDiffPct = depthDiffPct,
            crownHeightPct = chPct,
            pavilionDepthPct = pdPct,
            originalProfile = origProfile,
            actualToModeledWeightRatio = actToModelRatio,
            antiquePreservationAdvisory = antiqueNote,
        )
    }

    // ── Module 2 & 4: Idealized Meridional Containment & Synchronized Preview ─

    fun checkIdealizedContainment(
        orig: RecutGeometryProfile,
        target: RecutTargetSpec,
        dNewMm: Double,
    ): RecutContainmentCheck {
        val violations = mutableListOf<String>()
        if (!dNewMm.isFinite() || dNewMm <= 0.0) {
            return RecutContainmentCheck(false, listOf("Invalid target diameter."), null, null, 0.0)
        }
        val rNew = dNewMm / 2.0
        if (rNew > orig.rGirdle + 1e-9) {
            violations.add("Target diameter (${String.format(Locale.US, "%.2f", dNewMm)} mm) exceeds D_min (${String.format(Locale.US, "%.2f", orig.diameterMinorMm)} mm).")
        }

        val tFrac = target.tablePct / 100.0
        val cFrac = target.culetPct / 100.0
        val rT = rNew * tFrac
        val rC = rNew * cFrac
        val ch = 0.5 * (1.0 - tFrac) * tan(degToRad(target.crownAngleDeg)) * dNewMm
        val pd = 0.5 * (1.0 - cFrac) * tan(degToRad(target.pavilionAngleDeg)) * dNewMm
        val halfG = 0.5 * (target.girdlePct / 100.0) * dNewMm

        val origCrownSlope = if (orig.rGirdle > orig.rTable + 1e-9) {
            orig.crownHeightMm / (orig.rGirdle - orig.rTable)
        } else tan(degToRad(orig.crownAngleDeg))
        val origPavSlope = if (orig.rGirdle > orig.rCulet + 1e-9) {
            orig.pavilionDepthMm / (orig.rGirdle - orig.rCulet)
        } else tan(degToRad(orig.pavilionAngleDeg))

        val vertices = listOf(
            Triple("Table edge", rT, halfG + ch),
            Triple("Upper girdle", rNew, halfG),
            Triple("Lower girdle", rNew, -halfG),
            Triple("Culet edge", rC, -halfG - pd),
        )

        var dzMin = Double.NEGATIVE_INFINITY
        var dzMax = Double.POSITIVE_INFINITY
        var upperConflict = ""
        var lowerConflict = ""

        for ((name, r, z) in vertices) {
            val uTable = orig.zTable - z
            val uCrown = (orig.zGirdleTop + (orig.rGirdle - r) * origCrownSlope) - z
            val u = min(uTable, uCrown)
            if (u < dzMax) {
                dzMax = u
                upperConflict = if (uCrown < uTable) "$name exceeds crown slope" else "$name exceeds table height"
            }

            val lCulet = orig.zCulet - z
            val lPav = (orig.zGirdleBot - (orig.rGirdle - r) * origPavSlope) - z
            val l = max(lCulet, lPav)
            if (l > dzMin) {
                dzMin = l
                lowerConflict = if (lPav > lCulet) "$name exceeds pavilion slope" else "$name exceeds culet depth"
            }
        }

        // Exact synchronized vertical offset for 2D preview: splits the feasible window (or evenly splits conflict!)
        val bestPreviewDz = if (dzMin.isFinite() && dzMax.isFinite()) 0.5 * (dzMin + dzMax) else 0.0

        if (dzMin > dzMax + 1e-9) {
            violations.add("Containment conflict at D=${String.format(Locale.US, "%.2f", dNewMm)} mm: $upperConflict while $lowerConflict.")
        }

        val fits = violations.isEmpty()
        return RecutContainmentCheck(
            fitsInsideIdealizedModel = fits,
            violatedRegions = violations,
            feasibleDeltaZMinMm = if (fits) dzMin else null,
            feasibleDeltaZMaxMm = if (fits) dzMax else null,
            bestPreviewDeltaZMm = bestPreviewDz,
        )
    }

    fun solveMaxContainedDiameter(
        orig: RecutGeometryProfile,
        target: RecutTargetSpec,
    ): Triple<Double, Double, RecutGeometryProfile>? {
        val atCap = checkIdealizedContainment(orig, target, orig.diameterMinorMm)
        val dStar: Double
        val dzStar: Double
        if (atCap.fitsInsideIdealizedModel) {
            dStar = orig.diameterMinorMm
            dzStar = atCap.bestPreviewDeltaZMm
        } else {
            var lo = 0.0
            var hi = orig.diameterMinorMm
            repeat(64) {
                val mid = 0.5 * (lo + hi)
                if (checkIdealizedContainment(orig, target, mid).fitsInsideIdealizedModel) lo = mid else hi = mid
            }
            val chk = checkIdealizedContainment(orig, target, lo)
            if (!chk.fitsInsideIdealizedModel || lo <= 0.0) return null
            dStar = lo
            dzStar = chk.bestPreviewDeltaZMm
        }
        val targetProf = buildProfile(
            dMinMm = dStar,
            dMaxMm = dStar,
            tablePct = target.tablePct,
            crownAngleDeg = target.crownAngleDeg,
            pavilionAngleDeg = target.pavilionAngleDeg,
            girdlePct = target.girdlePct,
            culetPct = target.culetPct,
        ).shiftedBy(dzStar)
        return Triple(dStar, dzStar, targetProf)
    }

    /**
     * Correction A: Independent Measurement Sensitivity Range evaluation.
     * Varies D_min, D_max, Crown Angle, Pavilion Angle, and Weight INDEPENDENTLY across valid
     * combinations obeying D_min' <= D_max' and geometric constraints (never coupling D_min/D_max
     * solely in opposite directions!).
     */
    private fun computeModeledSensitivityRange(
        input: RecutDiamondInput,
        target: RecutTargetSpec,
        centralWeightCt: Double,
        centralDiameterMm: Double,
    ): ModeledSensitivityRange {
        val tol = input.tolerances
        val w0 = input.weightCt!!
        val dMin0 = input.dMinMm!!
        val dMax0 = input.dMaxMm!!
        val t0 = input.tablePct!!
        val ca0 = input.crownAngleDeg!!
        val pa0 = input.pavilionAngleDeg!!
        val g0 = input.girdlePct!!
        val c0 = input.culetPct ?: 0.0

        val dMinSteps = if (tol.dMinTolMm > 0.0) listOf(-tol.dMinTolMm, 0.0, tol.dMinTolMm) else listOf(0.0)
        val dMaxSteps = if (tol.dMaxTolMm > 0.0) listOf(-tol.dMaxTolMm, 0.0, tol.dMaxTolMm) else listOf(0.0)
        val caSteps = if (tol.crownAngleTolDeg > 0.0) listOf(-tol.crownAngleTolDeg, tol.crownAngleTolDeg) else listOf(0.0)
        val paSteps = if (tol.pavilionAngleTolDeg > 0.0) listOf(-tol.pavilionAngleTolDeg, tol.pavilionAngleTolDeg) else listOf(0.0)
        val wSteps = if (tol.weightTolCt > 0.0) listOf(-tol.weightTolCt, tol.weightTolCt) else listOf(0.0)

        var lowW = centralWeightCt
        var highW = centralWeightCt
        var lowD = centralDiameterMm
        var highD = centralDiameterMm
        var validCount = 0

        for (ddMin in dMinSteps) {
            for (ddMax in dMaxSteps) {
                val dMinP = dMin0 + ddMin
                val dMaxP = dMax0 + ddMax
                if (dMinP <= 0.5 || dMaxP < dMinP - 1e-9) continue
                val dMaxValid = max(dMinP, dMaxP)
                for (dca in caSteps) {
                    val caP = ca0 + dca
                    if (caP !in 18.0..50.0) continue
                    for (dpa in paSteps) {
                        val paP = pa0 + dpa
                        if (paP !in 32.0..52.0) continue
                        val origP = buildProfile(dMinP, dMaxValid, t0, caP, paP, g0, c0)
                        val solP = solveMaxContainedDiameter(origP, target) ?: continue
                        val ratioP = solP.third.polyhedron57VolumeMm3 / origP.polyhedron57VolumeMm3
                        if (!ratioP.isFinite() || ratioP <= 0.0 || ratioP > 1.0 + RecutEngineConstants.FLOAT_EPSILON) continue
                        val cleanRatio = min(1.0, ratioP)
                        validCount++
                        lowD = min(lowD, solP.first)
                        highD = max(highD, solP.first)
                        for (dw in wSteps) {
                            val wP = w0 + dw
                            if (wP <= 0.0) continue
                            val estW = wP * cleanRatio
                            lowW = min(lowW, estW)
                            highW = max(highW, estW)
                        }
                    }
                }
            }
        }

        return ModeledSensitivityRange(
            lowWeightCt = lowW,
            centralWeightCt = centralWeightCt,
            highWeightCt = highW,
            lowDiameterMm = lowD,
            highDiameterMm = highD,
            evaluatedValidPerturbations = validCount,
            includedSources = listOf(
                "Independent D_min (±${String.format(Locale.US, "%.3f", tol.dMinTolMm)} mm) & D_max (±${String.format(Locale.US, "%.3f", tol.dMaxTolMm)} mm) variations respecting D_min ≤ D_max",
                "Crown Angle (±${String.format(Locale.US, "%.2f", tol.crownAngleTolDeg)}°) & Pavilion Angle (±${String.format(Locale.US, "%.2f", tol.pavilionAngleTolDeg)}°)",
                "Carat Scale (±${String.format(Locale.US, "%.4f", tol.weightTolCt)} ct)",
            ),
            excludedSources = listOf(
                "Unmeasured 3D girdle waviness, facet azimuth asymmetry, painting/digging",
                "Subsurface inclusions, feathers, chips, or cleavage planes",
                "Polishing wheel loss & manufacturing variability",
                "Empirical cutter calibration (not established)",
            ),
        )
    }

    fun validateTargetSpec(target: RecutTargetSpec): List<String> = buildList {
        if (!target.tablePct.isFinite() || target.tablePct !in 45.0..72.0) add("Target Table % must be between 45% and 72%.")
        if (!target.crownAngleDeg.isFinite() || target.crownAngleDeg !in 24.0..42.0) add("Target Crown Angle must be between 24° and 42°.")
        if (!target.pavilionAngleDeg.isFinite() || target.pavilionAngleDeg !in 37.0..45.0) add("Target Pavilion Angle must be between 37° and 45°.")
        if (!target.girdlePct.isFinite() || target.girdlePct !in 0.5..8.0) add("Target Girdle % must be between 0.5% and 8.0%.")
        if (!target.culetPct.isFinite() || target.culetPct !in 0.0..10.0 || target.culetPct >= target.tablePct) {
            add("Target Culet % must be between 0% and 10% (and smaller than Target Table %).")
        }
    }

    /**
     * Evaluates a specific target geometry inside `input` without silent clamping.
     */
    fun evaluateScenario(
        input: RecutDiamondInput,
        mode: RecutInputMode,
        target: RecutTargetSpec,
    ): RecutScenarioEvaluation {
        val geom = analyzeGeometry(input, mode)
        if (!geom.valid) {
            return RecutScenarioEvaluation(
                kind = target.kind,
                displayName = target.displayName,
                classification = RecutResultClass.CANNOT_DETERMINE,
                reasonIfCannotDetermine = geom.errors.joinToString(" "),
                originalMeasuredWeightCt = input.weightCt,
            )
        }
        val orig = geom.originalProfile ?: return RecutScenarioEvaluation(
            kind = target.kind,
            displayName = target.displayName,
            classification = RecutResultClass.CANNOT_DETERMINE,
            reasonIfCannotDetermine = "Original crown and pavilion geometry (Table %, Crown Angle, Pavilion Angle, Girdle %) is required in Advanced Mode to evaluate modeled containment.",
            originalMeasuredWeightCt = input.weightCt,
        )

        val targetErrors = validateTargetSpec(target)
        if (targetErrors.isNotEmpty()) {
            return RecutScenarioEvaluation(
                kind = target.kind,
                displayName = target.displayName,
                classification = RecutResultClass.CANNOT_DETERMINE,
                reasonIfCannotDetermine = targetErrors.joinToString(" "),
                originalMeasuredWeightCt = input.weightCt,
            )
        }

        val fullChk = checkIdealizedContainment(orig, target, orig.diameterMinorMm)
        val fullPreviewProf = buildProfile(
            dMinMm = orig.diameterMinorMm,
            dMaxMm = orig.diameterMinorMm,
            tablePct = target.tablePct,
            crownAngleDeg = target.crownAngleDeg,
            pavilionAngleDeg = target.pavilionAngleDeg,
            girdlePct = target.girdlePct,
            culetPct = target.culetPct,
        ).shiftedBy(fullChk.bestPreviewDeltaZMm)

        val sol = solveMaxContainedDiameter(orig, target) ?: return RecutScenarioEvaluation(
            kind = target.kind,
            displayName = target.displayName,
            classification = RecutResultClass.CANNOT_DETERMINE,
            reasonIfCannotDetermine = "No valid centered circular target is contained inside the idealized meridional profile.",
            originalMeasuredWeightCt = input.weightCt,
            fullDiameterContainment = fullChk,
            originalProfile = orig,
            fullDiameterPreviewProfile = fullPreviewProf,
        )

        val (dStar, dzStar, inscribed) = sol
        val rawVolRatio = inscribed.polyhedron57VolumeMm3 / orig.polyhedron57VolumeMm3

        // Correction B: Distinguish floating-point epsilon from true physical inconsistency — NO silent clamping!
        if (!rawVolRatio.isFinite() || rawVolRatio <= 0.0 || rawVolRatio > 1.0 + RecutEngineConstants.FLOAT_EPSILON) {
            return RecutScenarioEvaluation(
                kind = target.kind,
                displayName = target.displayName,
                classification = RecutResultClass.CANNOT_DETERMINE,
                reasonIfCannotDetermine = "Modeling inconsistency detected: inscribed target volume exceeded original modeled volume (ratio = ${String.format(Locale.US, "%.6f", rawVolRatio)}). Result suppressed rather than silently clamped.",
                originalMeasuredWeightCt = input.weightCt,
            )
        }
        val cleanRatio = if (rawVolRatio > 1.0) 1.0 else rawVolRatio // only collapses <= 1e-6 floating rounding
        val origW = input.weightCt!!
        val rawDensityW = inscribed.densityWeightCt
        val calibratedW = origW * cleanRatio
        val lossCt = origW - calibratedW
        val retPct = cleanRatio * 100.0

        val densityWarning = if (rawDensityW > origW + 1e-4) {
            "Model disagreement: raw density-based target weight (${String.format(Locale.US, "%.3f", rawDensityW)} ct) exceeds actual measured stone weight (${String.format(Locale.US, "%.3f", origW)} ct) because the actual stone weighs less than its idealized volume model. Value is preserved un-clamped for diagnostic transparency."
        } else null

        val sensitivity = computeModeledSensitivityRange(input, target, calibratedW, dStar)

        val limitations = buildList {
            add(RecutEngineConstants.MODEL_NOT_3D_SCAN_NOTICE)
            add(RecutEngineConstants.NO_GRADE_GUARANTEE_NOTICE)
            add(RecutEngineConstants.EMPIRICAL_LIMITATION_NOTICE)
            target.searchSpaceDisclosed?.let { add("Evaluated search space: $it (local grid maximum within selected bounds, not claimed as an unconstrained global optimum).") }
            densityWarning?.let { add(it) }
        }

        return RecutScenarioEvaluation(
            kind = target.kind,
            displayName = target.displayName,
            classification = RecutResultClass.MODELED_ESTIMATE,
            targetSpec = target,
            maxModeledDiameterMm = dStar,
            modeledFinishedDepthMm = inscribed.totalDepthMm,
            optimalDeltaZMm = dzStar,
            originalMeasuredWeightCt = origW,
            rawDensityBasedWeightCt = rawDensityW,
            calibratedModeledWeightCt = calibratedW,
            densityExceedsMeasuredWarning = densityWarning,
            estimatedMaterialLossCt = lossCt,
            retentionPct = retPct,
            sensitivityRange = sensitivity,
            fullDiameterContainment = fullChk,
            originalProfile = orig,
            inscribedTargetProfile = inscribed,
            fullDiameterPreviewProfile = fullPreviewProf,
            limitations = limitations,
        )
    }

    /**
     * Correction D: Maximum Modeled Retention Within Selected Proportions (discloses evaluated bounds!).
     */
    fun solveMaxModeledRetentionWithinSelectedProportions(
        input: RecutDiamondInput,
        mode: RecutInputMode,
        tables: List<Double> = listOf(54.0, 56.0, 58.0, 60.0),
        crownAngles: List<Double> = listOf(33.0, 34.0, 34.5, 35.0, 35.5),
        pavilionAngles: List<Double> = listOf(40.6, 40.8, 41.0, 41.2),
        girdles: List<Double> = listOf(2.5, 3.0, 3.5),
    ): RecutScenarioEvaluation {
        val searchNote = "Table ${tables.first().toInt()}–${tables.last().toInt()}%, CA ${crownAngles.first()}–${crownAngles.last()}°, " +
            "PA ${pavilionAngles.first()}–${pavilionAngles.last()}°, Girdle ${girdles.first()}–${girdles.last()}%, Total Depth 59.0–63.0%"
        val geom = analyzeGeometry(input, mode)
        if (!geom.valid || geom.originalProfile == null) {
            return evaluateScenario(
                input,
                mode,
                RecutTargetSpec.BALANCED_DEFAULT.copy(
                    kind = RecutScenarioKind.MAX_RETENTION_SELECTED,
                    displayName = "Maximum Modeled Retention Within Selected Proportions",
                    searchSpaceDisclosed = searchNote,
                ),
            )
        }

        val orig = geom.originalProfile
        var bestVol = -1.0
        var bestSpec: RecutTargetSpec? = null

        for (t in tables) {
            for (ca in crownAngles) {
                for (pa in pavilionAngles) {
                    for (g in girdles) {
                        val depthSum = crownHeightPctFromAngle(t, ca) + g + pavilionDepthPctFromAngle(0.0, pa)
                        if (depthSum !in 59.0..63.0) continue
                        val candidate = RecutTargetSpec(
                            kind = RecutScenarioKind.MAX_RETENTION_SELECTED,
                            displayName = "Maximum Modeled Retention Within Selected Proportions (${String.format(Locale.US, "%.0f", t)}% / ${String.format(Locale.US, "%.1f", ca)}° / ${String.format(Locale.US, "%.1f", pa)}°)",
                            tablePct = t,
                            crownAngleDeg = ca,
                            pavilionAngleDeg = pa,
                            girdlePct = g,
                            culetPct = 0.0,
                            searchSpaceDisclosed = searchNote,
                        )
                        val sol = solveMaxContainedDiameter(orig, candidate) ?: continue
                        if (sol.third.polyhedron57VolumeMm3 > bestVol) {
                            bestVol = sol.third.polyhedron57VolumeMm3
                            bestSpec = candidate
                        }
                    }
                }
            }
        }
        return evaluateScenario(
            input,
            mode,
            bestSpec ?: RecutTargetSpec.BALANCED_DEFAULT.copy(
                kind = RecutScenarioKind.MAX_RETENTION_SELECTED,
                displayName = "Maximum Modeled Retention Within Selected Proportions",
                searchSpaceDisclosed = searchNote,
            ),
        )
    }

    // ── Module 5: Commercial Weight Threshold Analysis ────────────────────────

    fun analyzeCommercialThreshold(
        originalWeightCt: Double?,
        thresholdCt: Double?,
        scenario: RecutScenarioEvaluation? = null,
    ): RecutThresholdAnalysis {
        if (!isFinitePos(originalWeightCt) || !isFinitePos(thresholdCt)) {
            return RecutThresholdAnalysis(
                thresholdCt = thresholdCt ?: 0.0,
                arithmeticClass = RecutResultClass.CANNOT_DETERMINE,
                modeledCrossingClass = RecutResultClass.CANNOT_DETERMINE,
                originalWeightCt = originalWeightCt,
                thresholdExceedsOriginalWeight = false,
                maxAllowableLossCt = null,
                requiredRetentionPct = null,
                modeledWeightCt = null,
                modeledDistanceCt = null,
                modeledCrossesBelow = null,
                sensitivityRangeCrosses = null,
                summary = "Enter both a valid original diamond weight and a positive commercial threshold.",
            )
        }
        val origW = originalWeightCt!!
        val thr = thresholdCt!!

        if (thr > origW + 1e-9) {
            return RecutThresholdAnalysis(
                thresholdCt = thr,
                arithmeticClass = RecutResultClass.CALCULATED,
                modeledCrossingClass = RecutResultClass.CALCULATED,
                originalWeightCt = origW,
                thresholdExceedsOriginalWeight = true,
                maxAllowableLossCt = 0.0,
                requiredRetentionPct = (thr / origW) * 100.0,
                modeledWeightCt = scenario?.calibratedModeledWeightCt,
                modeledDistanceCt = scenario?.calibratedModeledWeightCt?.let { it - thr },
                modeledCrossesBelow = true,
                sensitivityRangeCrosses = false,
                summary = "Impossible to reach or preserve ${String.format(Locale.US, "%.2f", thr)} ct through material removal — original stone weighs ${String.format(Locale.US, "%.2f", origW)} ct.",
            )
        }

        val maxLoss = origW - thr
        val reqRet = (thr / origW) * 100.0
        val modeledW = scenario?.calibratedModeledWeightCt
        val sens = scenario?.sensitivityRange

        if (modeledW == null || scenario.classification != RecutResultClass.MODELED_ESTIMATE) {
            return RecutThresholdAnalysis(
                thresholdCt = thr,
                arithmeticClass = RecutResultClass.CALCULATED,
                modeledCrossingClass = RecutResultClass.CANNOT_DETERMINE,
                originalWeightCt = origW,
                thresholdExceedsOriginalWeight = false,
                maxAllowableLossCt = maxLoss,
                requiredRetentionPct = reqRet,
                modeledWeightCt = null,
                modeledDistanceCt = null,
                modeledCrossesBelow = null,
                sensitivityRangeCrosses = null,
                summary = "Preserving ${String.format(Locale.US, "%.2f", thr)} ct allows at most ${String.format(Locale.US, "%.3f", maxLoss)} ct loss (requires ≥ ${String.format(Locale.US, "%.2f%%", reqRet)} retention). Switch to Advanced Mode to model threshold crossing.",
            )
        }

        val dist = modeledW - thr
        val crosses = modeledW < thr
        val sensCrosses = sens != null && (sens.lowWeightCt < thr && sens.highWeightCt >= thr)
        val summary = when {
            crosses -> "Modeled finished weight (${String.format(Locale.US, "%.3f", modeledW)} ct) drops ${String.format(Locale.US, "%.3f", abs(dist))} ct BELOW the ${String.format(Locale.US, "%.2f", thr)} ct threshold."
            sensCrosses -> "Modeled finished weight (${String.format(Locale.US, "%.3f", modeledW)} ct) is above ${String.format(Locale.US, "%.2f", thr)} ct, but the Modeled Measurement Sensitivity Range (${String.format(Locale.US, "%.3f", sens!!.lowWeightCt)}–${String.format(Locale.US, "%.3f", sens.highWeightCt)} ct) crosses the threshold."
            else -> "Modeled finished weight (${String.format(Locale.US, "%.3f", modeledW)} ct) sits +${String.format(Locale.US, "%.3f", dist)} ct above ${String.format(Locale.US, "%.2f", thr)} ct (does not guarantee physical retention without 3D scan)."
        }

        return RecutThresholdAnalysis(
            thresholdCt = thr,
            arithmeticClass = RecutResultClass.CALCULATED,
            modeledCrossingClass = RecutResultClass.MODELED_ESTIMATE,
            originalWeightCt = origW,
            thresholdExceedsOriginalWeight = false,
            maxAllowableLossCt = maxLoss,
            requiredRetentionPct = reqRet,
            modeledWeightCt = modeledW,
            modeledDistanceCt = dist,
            modeledCrossesBelow = crosses,
            sensitivityRangeCrosses = sensCrosses,
            summary = summary,
        )
    }

    // ── Module 6: Exact BigDecimal Financial Recut Analysis ───────────────────

    fun evaluateFinancials(input: RecutFinancialInput): RecutFinancialResult {
        val ctx = RecutEngineConstants.DECIMAL_CTX
        val hundred = BigDecimal("100")
        val errors = mutableListOf<String>()

        if (!isFinitePos(input.originalWeightCt)) errors.add("Enter a valid original diamond weight.")
        if (!isFinitePos(input.finishedWeightCt)) {
            errors.add("No valid expected finished weight available (run a modeled scenario or enter a manual finished weight).")
        } else if (isFinitePos(input.originalWeightCt) && input.finishedWeightCt!! > input.originalWeightCt!! + 1e-6) {
            errors.add("Expected finished weight (${String.format(Locale.US, "%.3f", input.finishedWeightCt)} ct) cannot exceed original weight (${String.format(Locale.US, "%.3f", input.originalWeightCt)} ct).")
        }

        if (input.originalMarketPricePerCtUsd == null || input.originalMarketPricePerCtUsd <= BigDecimal.ZERO) {
            errors.add("Enter a positive original market price per carat (USD).")
        }
        if (input.expectedFinishedPricePerCtUsd == null || input.expectedFinishedPricePerCtUsd <= BigDecimal.ZERO) {
            errors.add("Enter a positive expected finished price per carat (USD).")
        }
        if (input.originalDiscountPct < BigDecimal("-100") || input.expectedFinishedDiscountPct < BigDecimal("-100")) {
            errors.add("Price adjustment percentage cannot be below -100%.")
        }
        if (input.originalAcquisitionCostUsd != null && input.originalAcquisitionCostUsd < BigDecimal.ZERO) {
            errors.add("Acquisition cost cannot be negative.")
        }
        val expenses = listOf(
            "Recutting cost" to input.recuttingCostUsd,
            "Laboratory fee" to input.laboratoryFeeUsd,
            "Shipping cost" to input.shippingCostUsd,
            "Insurance cost" to input.insuranceCostUsd,
            "Other expenses" to input.otherExpensesUsd,
        )
        expenses.forEach { (name, amt) ->
            if (amt < BigDecimal.ZERO) errors.add("$name cannot be negative.")
        }

        if (errors.isNotEmpty()) {
            return RecutFinancialResult(
                classification = RecutResultClass.CANNOT_DETERMINE,
                errors = errors,
                isManualFinishedWeightOverride = input.isManualFinishedWeightOverride,
                pricingSourceNote = input.pricingSourceNote,
            )
        }

        val origFactor = BigDecimal.ONE.add(input.originalDiscountPct.divide(hundred, ctx), ctx)
        val finFactor = BigDecimal.ONE.add(input.expectedFinishedDiscountPct.divide(hundred, ctx), ctx)
        val effOrigPerCt = input.originalMarketPricePerCtUsd!!.multiply(origFactor, ctx).setScale(2, RoundingMode.HALF_UP)
        val effFinPerCt = input.expectedFinishedPricePerCtUsd!!.multiply(finFactor, ctx).setScale(2, RoundingMode.HALF_UP)

        if (effOrigPerCt <= BigDecimal.ZERO || effFinPerCt <= BigDecimal.ZERO) {
            return RecutFinancialResult(
                classification = RecutResultClass.CANNOT_DETERMINE,
                errors = listOf("Effective net price per carat after adjustment must be strictly positive."),
                isManualFinishedWeightOverride = input.isManualFinishedWeightOverride,
                pricingSourceNote = input.pricingSourceNote,
            )
        }

        val wOrig = BigDecimal.valueOf(input.originalWeightCt!!)
        val wFin = BigDecimal.valueOf(input.finishedWeightCt!!)

        val origVal = wOrig.multiply(effOrigPerCt, ctx).setScale(2, RoundingMode.HALF_UP)
        val finVal = wFin.multiply(effFinPerCt, ctx).setScale(2, RoundingMode.HALF_UP)
        val totalExp = input.recuttingCostUsd
            .add(input.laboratoryFeeUsd, ctx)
            .add(input.shippingCostUsd, ctx)
            .add(input.insuranceCostUsd, ctx)
            .add(input.otherExpensesUsd, ctx)
            .setScale(2, RoundingMode.HALF_UP)

        val netMarketImp = finVal.subtract(origVal, ctx).subtract(totalExp, ctx).setScale(2, RoundingMode.HALF_UP)
        val tradingProfit = input.originalAcquisitionCostUsd?.let { acq ->
            finVal.subtract(acq, ctx).subtract(totalExp, ctx).setScale(2, RoundingMode.HALF_UP)
        }

        val breakEvenPerCt = origVal.add(totalExp, ctx).divide(wFin, ctx).setScale(2, RoundingMode.HALF_UP)
        val breakEvenWt = origVal.add(totalExp, ctx).divide(effFinPerCt, ctx).setScale(4, RoundingMode.HALF_UP)

        val mktBasis = origVal.add(totalExp, ctx)
        val roiMkt = if (mktBasis > BigDecimal.ZERO) {
            netMarketImp.divide(mktBasis, ctx).multiply(hundred, ctx).setScale(2, RoundingMode.HALF_UP)
        } else null

        val roiAcq = input.originalAcquisitionCostUsd?.let { acq ->
            val basis = acq.add(totalExp, ctx)
            if (basis > BigDecimal.ZERO && tradingProfit != null) {
                tradingProfit.divide(basis, ctx).multiply(hundred, ctx).setScale(2, RoundingMode.HALF_UP)
            } else null
        }

        val lowSensNet = if (!input.isManualFinishedWeightOverride && isFinitePos(input.sensitivityLowWeightCt)) {
            BigDecimal.valueOf(input.sensitivityLowWeightCt!!).multiply(effFinPerCt, ctx)
                .subtract(origVal, ctx).subtract(totalExp, ctx).setScale(2, RoundingMode.HALF_UP)
        } else null

        val highSensNet = if (!input.isManualFinishedWeightOverride && isFinitePos(input.sensitivityHighWeightCt)) {
            BigDecimal.valueOf(input.sensitivityHighWeightCt!!).multiply(effFinPerCt, ctx)
                .subtract(origVal, ctx).subtract(totalExp, ctx).setScale(2, RoundingMode.HALF_UP)
        } else null

        return RecutFinancialResult(
            classification = RecutResultClass.CALCULATED,
            isManualFinishedWeightOverride = input.isManualFinishedWeightOverride,
            effectiveOriginalNetPerCtUsd = effOrigPerCt,
            effectiveFinishedNetPerCtUsd = effFinPerCt,
            originalMarketValueUsd = origVal,
            expectedFinishedMarketValueUsd = finVal,
            totalExpensesUsd = totalExp,
            netMarketImprovementUsd = netMarketImp,
            tradingProfitVsAcquisitionUsd = tradingProfit,
            breakEvenFinishedPricePerCtUsd = breakEvenPerCt,
            breakEvenFinishedWeightCt = breakEvenWt,
            roiVsOriginalMarketPct = roiMkt,
            roiVsAcquisitionPct = roiAcq,
            netImprovementLowSensitivityUsd = lowSensNet,
            netImprovementHighSensitivityUsd = highSensNet,
            pricingSourceNote = input.pricingSourceNote,
        )
    }

    /** Optional benchmark examples — strictly located in Help & Examples, NEVER auto-loaded on launch! */
    val OPTIONAL_EXAMPLES: List<Pair<String, RecutDiamondInput>> = listOf(
        "Steep Crown + Deep Pavilion (1.00 ct)" to RecutDiamondInput(
            1.00, 6.30, 6.30, 4.28, 54.0, 38.0, 43.0, 4.0, 1.5, stoneLabel = "Example: High Crown + Deep Pavilion"
        ),
        "Shallow Crown + Shallow Pavilion (1.00 ct)" to RecutDiamondInput(
            1.00, 6.80, 6.80, 3.66, 64.0, 29.0, 39.2, 3.0, 0.0, stoneLabel = "Example: Shallow / Shallow"
        ),
        "Shallow Crown + Deep Pavilion (1.00 ct)" to RecutDiamondInput(
            1.00, 6.45, 6.45, 4.16, 60.0, 32.0, 43.5, 4.5, 0.0, stoneLabel = "Example: Shallow Crown + Deep Pavilion"
        ),
        "Out-of-Round Diamond (6.42 × 6.56 mm)" to RecutDiamondInput(
            1.00, 6.42, 6.56, 3.98, 57.0, 34.5, 40.8, 3.0, 0.0, stoneLabel = "Example: Out-of-Round"
        ),
    )
}
