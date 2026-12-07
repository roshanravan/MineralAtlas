package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScientificEnhancementsEngineTest {

    @Test
    fun spectroscopyUnitAndRamanShiftConversionsMatchCodataPhysics() {
        val u532 = ScientificEnhancementsEngine.fromWavelengthNm(532.0)
        assertNotNull(u532)
        assertEquals(18796.99, u532!!.wavenumberCm1, 0.05)
        assertEquals(2.3305, u532.energyEv, 0.001)
        assertEquals(563.52, u532.frequencyThz, 0.05)

        // Round trip from eV & cm^-1
        val fromEv = ScientificEnhancementsEngine.fromEnergyEv(u532.energyEv)!!
        assertEquals(532.0, fromEv.wavelengthNm, 0.01)

        // Diamond 1332 cm^-1 Stokes Raman peak with 532 nm green laser -> ~572.60 nm
        val scattered = ScientificEnhancementsEngine.scatteredWavelengthNm(532.0, 1332.0)!!
        assertEquals(572.57, scattered, 0.1)
        val backShift = ScientificEnhancementsEngine.ramanShiftCm1(532.0, scattered)!!
        assertEquals(1332.0, backShift, 0.05)

        assertNull(ScientificEnhancementsEngine.fromWavelengthNm(0.0))
        assertNull(ScientificEnhancementsEngine.fromWavelengthNm(-10.0))
        assertEquals(10, ScientificEnhancementsEngine.OPTICAL_CENTER_PRESETS.size)
    }

    @Test
    fun opticalSurfacePhysicsComputesCriticalBrewsterAndFresnelReflectance() {
        // Diamond n = 2.417 in air (n2 = 1.0)
        val dia = ScientificEnhancementsEngine.analyzeOpticalSurface(2.417, 1.0)!!
        assertEquals(24.44, dia.criticalAngleDeg, 0.1)
        assertEquals(67.52, dia.brewsterAngleDeg, 0.1)
        assertEquals(17.19, dia.fresnelReflectancePct, 0.15)
        assertTrue(dia.lusterClass.contains("Adamantine"))

        // Corundum n = 1.766
        val cor = ScientificEnhancementsEngine.analyzeOpticalSurface(1.766, 1.0)!!
        assertEquals(34.49, cor.criticalAngleDeg, 0.1)
        assertEquals(7.67, cor.fresnelReflectancePct, 0.15)

        // Invalid n1 <= n2 rejected
        assertNull(ScientificEnhancementsEngine.analyzeOpticalSurface(1.0, 1.0))
    }

    @Test
    fun waterDensityTemperatureCurveAndTablesAreAccurate() {
        val rho20 = ScientificEnhancementsEngine.waterDensityAtCelsius(20.0)
        val rho25 = ScientificEnhancementsEngine.waterDensityAtCelsius(25.0)
        assertEquals(0.9982, rho20, 0.0001)
        assertEquals(0.9970, rho25, 0.0001)
        assertTrue(rho20 > rho25)

        assertEquals(10, ScientificEnhancementsEngine.MOHS_KNOOP_TABLE.size)
        assertEquals("Diamond", ScientificEnhancementsEngine.MOHS_KNOOP_TABLE.last().mineral)
        assertTrue(ScientificEnhancementsEngine.MELEE_SIEVE_TABLE.size >= 25)
    }
}
