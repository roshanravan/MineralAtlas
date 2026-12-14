package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow

class DiamondRecutEngineTest {

    private fun near(a: Double, b: Double, tol: Double = 1e-6): Boolean = abs(a - b) <= tol

    @Test
    fun analyticalGeometryIdentitiesAndScalingLawHoldExactly() {
        val ch = DiamondRecutEngine.crownHeightPctFromAngle(57.0, 34.5)
        assertTrue(near(DiamondRecutEngine.crownAngleDegFromHeightPct(57.0, ch), 34.5, 1e-12))

        val pd = DiamondRecutEngine.pavilionDepthPctFromAngle(0.0, 40.8)
        assertTrue(near(DiamondRecutEngine.pavilionAngleDegFromDepthPct(0.0, pd), 40.8, 1e-12))

        // Cylinder & cone frustum identities
        assertTrue(near(DiamondRecutEngine.frustumVolumeMm3(3.0, 3.0, 4.0), 36.0 * PI, 1e-12))
        assertTrue(near(DiamondRecutEngine.frustumVolumeMm3(3.0, 0.0, 4.0), 12.0 * PI, 1e-12))

        // Uniform k^3 volume & density weight scaling
        val p1 = DiamondRecutEngine.buildProfile(6.0, 6.0, 57.0, 34.5, 40.8, 3.0, 0.0)
        val k = 1.25
        val p2 = DiamondRecutEngine.buildProfile(6.0 * k, 6.0 * k, 57.0, 34.5, 40.8, 3.0, 0.0)
        assertTrue(near(p2.polyhedron57VolumeMm3 / p1.polyhedron57VolumeMm3, k.pow(3), 1e-12))
        assertTrue(near(p2.densityWeightCt / p1.densityWeightCt, k.pow(3), 1e-12))
    }

    @Test
    fun identicalOriginalAndTargetYieldsExact100PercentRetentionAndZeroLoss() {
        val p = DiamondRecutEngine.buildProfile(6.45, 6.45, 57.0, 34.5, 40.8, 3.0, 0.0)
        val stone = RecutDiamondInput(1.00, 6.45, 6.45, p.totalDepthMm, 57.0, 34.5, 40.8, 3.0, 0.0)
        val res = DiamondRecutEngine.evaluateScenario(stone, RecutInputMode.ADVANCED, RecutTargetSpec.BALANCED_DEFAULT)
        assertEquals(RecutResultClass.MODELED_ESTIMATE, res.classification)
        assertTrue(near(res.retentionPct!!, 100.0, 1e-9))
        assertTrue(near(res.estimatedMaterialLossCt!!, 0.0, 1e-9))
        assertTrue(near(res.maxModeledDiameterMm!!, 6.45, 1e-9))
    }

    @Test
    fun correctionA_independentDiameterTolerancePropagationVariesDMinAndDMaxIndependently() {
        val p = DiamondRecutEngine.buildProfile(6.42, 6.56, 57.0, 34.5, 40.8, 3.0, 0.0)
        val stone = RecutDiamondInput(
            1.00, 6.42, 6.56, p.totalDepthMm, 57.0, 34.5, 40.8, 3.0, 0.0,
            tolerances = RecutTolerances(dMinTolMm = 0.03, dMaxTolMm = 0.03, crownAngleTolDeg = 0.3, pavilionAngleTolDeg = 0.3, weightTolCt = 0.005),
        )
        val res = DiamondRecutEngine.evaluateScenario(stone, RecutInputMode.ADVANCED, RecutTargetSpec.BALANCED_DEFAULT)
        val sr = res.sensitivityRange
        assertNotNull(sr)
        assertEquals("Modeled Measurement Sensitivity Range", sr!!.label)
        // Independent 3x3 (dMin, dMax) * 2 (CA) * 2 (PA) = 36 valid perturbations (far more than coupled 8!)
        assertTrue("Expected >= 20 independent valid perturbations, got ${sr.evaluatedValidPerturbations}", sr.evaluatedValidPerturbations >= 20)
        assertTrue(sr.lowWeightCt < sr.centralWeightCt && sr.highWeightCt > sr.centralWeightCt)
        assertTrue(sr.excludedSources.isNotEmpty())
        assertTrue(sr.notice.contains("Real-world manufacturing accuracy has not been empirically established"))
    }

    @Test
    fun correctionB_doesNotSilentlyClampDensityWeightWhenExceedingMeasuredWeight() {
        // Construct a stone whose measured weight (0.80 ct) is well below its idealized volume weight (~0.98 ct)
        val p = DiamondRecutEngine.buildProfile(6.45, 6.45, 57.0, 34.5, 40.8, 3.0, 0.0)
        val lightStone = RecutDiamondInput(0.80, 6.45, 6.45, p.totalDepthMm, 57.0, 34.5, 40.8, 3.0, 0.0)
        val res = DiamondRecutEngine.evaluateScenario(lightStone, RecutInputMode.ADVANCED, RecutTargetSpec.BALANCED_DEFAULT)
        assertEquals(RecutResultClass.MODELED_ESTIMATE, res.classification)
        // Raw density-based weight MUST NOT be silently clamped to 0.80 ct!
        assertTrue("Raw density weight should remain un-clamped > 0.90 ct, got ${res.rawDensityBasedWeightCt}", res.rawDensityBasedWeightCt!! > 0.90)
        assertNotNull("Must emit explicit warning when density weight exceeds measured weight", res.densityExceedsMeasuredWarning)
        assertTrue(near(res.calibratedModeledWeightCt!!, 0.80, 1e-6))
    }

    @Test
    fun correctionD_maxRetentionDisclosesSearchSpaceAndExceedsOrEqualsBalanced() {
        val p = DiamondRecutEngine.buildProfile(6.45, 6.45, 60.0, 32.0, 43.5, 4.5, 0.0)
        val stone = RecutDiamondInput(1.00, 6.45, 6.45, p.totalDepthMm, 60.0, 32.0, 43.5, 4.5, 0.0)
        val bal = DiamondRecutEngine.evaluateScenario(stone, RecutInputMode.ADVANCED, RecutTargetSpec.BALANCED_DEFAULT)
        val maxRet = DiamondRecutEngine.solveMaxModeledRetentionWithinSelectedProportions(stone, RecutInputMode.ADVANCED)
        assertEquals(RecutResultClass.MODELED_ESTIMATE, maxRet.classification)
        assertTrue(maxRet.displayName.startsWith("Maximum Modeled Retention Within Selected Proportions"))
        assertNotNull(maxRet.targetSpec?.searchSpaceDisclosed)
        assertTrue(maxRet.calibratedModeledWeightCt!! >= bal.calibratedModeledWeightCt!! - 1e-9)
    }

    @Test
    fun correctionE_rejectsMissingNegativeInvalidCuletAndInvalidTolerances() {
        // Missing fields (blank new calculation)
        val empty = RecutDiamondInput(null, null, null, null)
        assertEquals(RecutResultClass.CANNOT_DETERMINE, DiamondRecutEngine.analyzeGeometry(empty, RecutInputMode.BASIC).classification)

        // Basic mode missing proportions returns CANNOT_DETERMINE for recut scenario
        val basic = RecutDiamondInput(1.10, 6.50, 6.55, 4.10)
        assertEquals(RecutResultClass.CALCULATED, DiamondRecutEngine.analyzeGeometry(basic, RecutInputMode.BASIC).classification)
        assertEquals(RecutResultClass.CANNOT_DETERMINE, DiamondRecutEngine.evaluateScenario(basic, RecutInputMode.BASIC, RecutTargetSpec.BALANCED_DEFAULT).classification)

        // Invalid culet > 18% and negative tolerance
        val badCulet = RecutDiamondInput(1.0, 6.4, 6.4, 4.0, 57.0, 34.5, 40.8, 3.0, 22.0)
        assertFalse(DiamondRecutEngine.analyzeGeometry(badCulet, RecutInputMode.ADVANCED).valid)

        val badTol = RecutDiamondInput(1.0, 6.4, 6.4, 3.98, 57.0, 34.5, 40.8, 3.0, 0.0, tolerances = RecutTolerances(dMinTolMm = -0.01))
        assertFalse(DiamondRecutEngine.analyzeGeometry(badTol, RecutInputMode.ADVANCED).valid)

        // Contradictory lab report depth (> 4.5 pts)
        val badDepth = RecutDiamondInput(1.0, 6.45, 6.45, 3.25, 54.0, 38.0, 43.0, 4.0, 0.0)
        assertFalse(DiamondRecutEngine.analyzeGeometry(badDepth, RecutInputMode.ADVANCED).valid)
    }

    @Test
    fun fullDiameterPreviewProfileUsesExactContainmentDeltaZAndFlagsFailures() {
        val shal = DiamondRecutEngine.buildProfile(6.80, 6.80, 64.0, 29.0, 39.2, 3.0, 0.0)
        val stone = RecutDiamondInput(1.00, 6.80, 6.80, shal.totalDepthMm, 64.0, 29.0, 39.2, 3.0, 0.0)
        val res = DiamondRecutEngine.evaluateScenario(stone, RecutInputMode.ADVANCED, RecutTargetSpec.BALANCED_DEFAULT)
        assertNotNull(res.fullDiameterContainment)
        assertFalse(res.fullDiameterContainment!!.fitsInsideIdealizedModel)
        assertTrue(res.fullDiameterContainment!!.violatedRegions.isNotEmpty())
        assertNotNull(res.fullDiameterPreviewProfile)
        // Preview profile girdle midpoint must match solver's exact bestPreviewDeltaZMm!
        val midG = 0.5 * (res.fullDiameterPreviewProfile!!.zGirdleTop + res.fullDiameterPreviewProfile!!.zGirdleBot)
        assertTrue(near(midG, res.fullDiameterContainment!!.bestPreviewDeltaZMm, 1e-6))
    }

    @Test
    fun commercialThresholdFlagsImpossibleThresholdAboveOriginalWeight() {
        val imp = DiamondRecutEngine.analyzeCommercialThreshold(0.92, 1.00, null)
        assertTrue(imp.thresholdExceedsOriginalWeight)
        assertTrue(imp.summary.contains("Impossible", ignoreCase = true))

        val ok = DiamondRecutEngine.analyzeCommercialThreshold(1.12, 1.00, null)
        assertFalse(ok.thresholdExceedsOriginalWeight)
        assertTrue(near(ok.maxAllowableLossCt!!, 0.12, 1e-9))
    }

    @Test
    fun financialAnalysisValidatesInputsSeparatesMarketVsTradingProfitAndHonorsManualOverride() {
        // Missing price -> CANNOT_DETERMINE (never misleading $0!)
        val missing = DiamondRecutEngine.evaluateFinancials(
            RecutFinancialInput(1.20, 1.05, false, null, BigDecimal.ZERO, null, BigDecimal("5000"))
        )
        assertEquals(RecutResultClass.CANNOT_DETERMINE, missing.classification)

        // Negative expense rejected
        val negExp = DiamondRecutEngine.evaluateFinancials(
            RecutFinancialInput(1.20, 1.05, false, BigDecimal("4000"), BigDecimal.ZERO, null, BigDecimal("5500"), recuttingCostUsd = BigDecimal("-50"))
        )
        assertEquals(RecutResultClass.CANNOT_DETERMINE, negExp.classification)

        // Physically impossible finished weight override (> original) rejected
        val impossibleWt = DiamondRecutEngine.evaluateFinancials(
            RecutFinancialInput(1.20, 1.35, true, BigDecimal("4000"), BigDecimal.ZERO, null, BigDecimal("5500"))
        )
        assertEquals(RecutResultClass.CANNOT_DETERMINE, impossibleWt.classification)

        // Exact valid financial calculation with separate discounts, acquisition cost, and itemized expenses
        val fin = DiamondRecutEngine.evaluateFinancials(
            RecutFinancialInput(
                originalWeightCt = 1.20,
                finishedWeightCt = 1.05,
                isManualFinishedWeightOverride = false,
                originalMarketPricePerCtUsd = BigDecimal("5000.00"),
                originalDiscountPct = BigDecimal("-20"), // Net $4,000/ct -> $4,800.00
                originalAcquisitionCostUsd = BigDecimal("4200.00"),
                expectedFinishedPricePerCtUsd = BigDecimal("7000.00"),
                expectedFinishedDiscountPct = BigDecimal("-20"), // Net $5,600/ct -> $5,880.00
                recuttingCostUsd = BigDecimal("250.00"),
                laboratoryFeeUsd = BigDecimal("180.00"),
                shippingCostUsd = BigDecimal("50.00"),
                insuranceCostUsd = BigDecimal("40.00"),
                otherExpensesUsd = BigDecimal("30.00"), // Total expenses = $550.00
            )
        )
        assertEquals(RecutResultClass.CALCULATED, fin.classification)
        assertEquals(BigDecimal("4800.00"), fin.originalMarketValueUsd)
        assertEquals(BigDecimal("5880.00"), fin.expectedFinishedMarketValueUsd)
        assertEquals(BigDecimal("550.00"), fin.totalExpensesUsd)
        assertEquals(BigDecimal("530.00"), fin.netMarketImprovementUsd)
        assertEquals(BigDecimal("1130.00"), fin.tradingProfitVsAcquisitionUsd)
        assertEquals(BigDecimal("5095.24"), fin.breakEvenFinishedPricePerCtUsd)
        assertEquals(BigDecimal("0.9554"), fin.breakEvenFinishedWeightCt)
    }

    @Test
    fun universalSearchFindsDiamondRecutAndYieldPlanner() {
        val hits = UniversalSearchEngine.searchFeatures("diamond recut yield planner", isPrivateEdition = true)
        assertTrue(hits.isNotEmpty())
        assertEquals("lab.diamond_recut_planner", hits.first().feature.id)
        assertEquals(UniversalDestination.Tool("DiamondRecutPlanner"), hits.first().feature.destination)
    }
}
