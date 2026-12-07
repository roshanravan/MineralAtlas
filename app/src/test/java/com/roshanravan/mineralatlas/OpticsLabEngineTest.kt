package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpticsLabEngineTest {

    private fun sampleDataset(): OpticsLabDataset = OpticsLabDataset(
        schema = "mineralatlas.optics_lab.v1",
        generatedUtc = "2026-12-06T00:00:00Z",
        sources = listOf(OpticsSourceRef("sp", "Spectroscopy", "MineralAtlas", "2026", "scientific_facts")),
        spectra = listOf(
            AbsorptionSpectrumProfile("spec_zircon", "Zircon", "U4+", "653.5 nm line", listOf(SpectralFeature(653.5, 2.0, "strong", "line")), "Diagnostic 653.5 nm"),
            AbsorptionSpectrumProfile("spec_sapphire", "Blue Sapphire", "Fe3+", "450 nm line", listOf(SpectralFeature(450.0, 5.0, "strong", "line")), "450 nm Fe"),
        ),
        uvProfiles = listOf(
            UvFluorescenceProfile("uv_benitoite", "Benitoite", "Natural", "Inert", "Electric Chalky Blue", "None", true, "Blue", "Diagnostic SWUV"),
            UvFluorescenceProfile("uv_hpht", "HPHT Diamond", "Synthetic", "Inert", "Strong Greenish-Yellow", "Strong persistent", false, "Green", "SWUV > LWUV"),
        ),
        refractometerPresets = listOf(RefractometerPreset("ref_ruby", "Ruby", 1.762, 1.770, "one_const_one_moves_high", false)),
    )

    @Test
    fun wavelengthSearchAndPrismDispersionScaleWork() {
        val ds = sampleDataset()
        val zHits = OpticsLabEngine.filterSpectra(ds, targetWavelengthNm = 653.5)
        assertEquals(listOf("spec_zircon"), zHits.map { it.id })

        val linear550 = OpticsLabEngine.wavelengthToPosition(550.0, prismScale = false)
        val prism550 = OpticsLabEngine.wavelengthToPosition(550.0, prismScale = true)
        assertEquals(0.5f, linear550, 0.01f)
        assertTrue("Prism scale stretches violet/blue so 550 nm shifts rightward past 0.5", prism550 > 0.65f)
    }

    @Test
    fun uvFiltersAndRefractometerOpticSignWork() {
        val ds = sampleDataset()
        val chalky = OpticsLabEngine.filterUvProfiles(ds, chalkyOnly = true)
        assertEquals(listOf("uv_benitoite"), chalky.map { it.id })

        val phospho = OpticsLabEngine.filterUvProfiles(ds, phosphorescentOnly = true)
        assertEquals(listOf("uv_hpht"), phospho.map { it.id })

        val uniaxialNeg = OpticsLabEngine.analyzeRefractometer(1.762, 1.770, "one_const_one_moves_high", false, null)
        assertEquals(0.008, uniaxialNeg.birefringence, 0.0005)
        assertTrue(uniaxialNeg.opticDetermination.contains("Uniaxial Negative"))

        val otl = OpticsLabEngine.analyzeRefractometer(1.810, 1.810, "otl", false, null)
        assertTrue(otl.isOtl)
    }

    @Test
    fun universalSearchRoutesSpectraUvAndRefractometerIntents() {
        assertEquals("lab.absorption_spectra", UniversalSearchEngine.searchFeatures("653.5 nm zircon spectrum", false).firstOrNull()?.feature?.id)
        assertEquals("lab.uv_fluorescence", UniversalSearchEngine.searchFeatures("chalky blue swuv benitoite", false).firstOrNull()?.feature?.id)
        assertEquals("lab.refractometer", UniversalSearchEngine.searchFeatures("refractometer 1.762 1.770", false).firstOrNull()?.feature?.id)
    }
}
