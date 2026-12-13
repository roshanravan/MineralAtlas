package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiamondGradingEngineTest {

    @Test
    fun tolkowskyProportionsComputeAccurateTrigonometryAndExcellentZone() {
        val tol = DiamondGradingEngine.analyzeProportions(
            tablePct = 53.0,
            crownAngleDeg = 34.5,
            pavilionAngleDeg = 40.75,
            girdlePct = 2.5,
            culetPct = 0.0,
        )
        // Crown height = (47 / 2) * tan(34.5°) ≈ 16.15%
        assertEquals(16.15, tol.crownHeightPct, 0.25)
        // Pavilion depth = 50 * tan(40.75°) ≈ 43.09%
        assertEquals(43.09, tol.pavilionDepthPct, 0.25)
        assertEquals(61.74, tol.totalDepthPct, 0.35)
        assertTrue(tol.educationalZone.contains("Excellent-Target"))

        val shallow = DiamondGradingEngine.analyzeProportions(64.0, 29.0, 38.5, 2.5, 0.0)
        assertTrue(shallow.opticalFeedback.any { it.contains("fisheye", ignoreCase = true) })
    }

    @Test
    fun screeningWorkflowDistinguishesSimulantReferAndNaturalTypeIa() {
        val moiss = DiamondGradingEngine.evaluateScreening(setOf("sig_doubling_elec"))
        assertTrue(moiss.disposition.startsWith("ALERT"))

        val typeIIa = DiamondGradingEngine.evaluateScreening(setOf("sig_uv_transparent"))
        assertTrue(typeIIa.disposition.startsWith("REFER"))

        val naturalIa = DiamondGradingEngine.evaluateScreening(setOf("sig_cape_415", "sig_tatami"))
        assertTrue(naturalIa.disposition.startsWith("PASS"))
    }

    @Test
    fun universalSearchRoutesDiamondGradingAndScreeningIntents() {
        assertEquals("lab.diamond_proportions", UniversalSearchEngine.searchFeatures("tolkowsky diamond proportions crown angle", false).firstOrNull()?.feature?.id)
        assertEquals("lab.lgd_screening", UniversalSearchEngine.searchFeatures("cvd vs hpht diamond screening", false).firstOrNull()?.feature?.id)
    }
}
