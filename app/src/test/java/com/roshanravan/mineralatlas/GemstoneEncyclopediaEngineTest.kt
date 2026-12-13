package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GemstoneEncyclopediaEngineTest {

    private fun sampleDataset(): GemstoneEncyclopediaDataset {
        val ruby = GemstoneProfile(
            id = "gem_ruby", name = "Ruby", species = "Corundum", group = "Corundum",
            formula = "Al2O3 (+Cr)", crystalSystem = "Trigonal", opticCharacter = "DR (Uniaxial -)",
            riMin = 1.762, riMax = 1.770, dr = "0.008", sgMin = 3.97, sgMax = 4.05,
            mohsMin = 9.0, mohsMax = 9.0, cleavage = "None (parting)", fracture = "Conchoidal",
            toughness = "Excellent", dispersion = "0.018", luster = "Vitreous",
            colors = listOf("Red", "Purplish Red"), chromophore = "Cr3+",
            pleochroism = "Strong dichroism", uvSummary = "Strong red LWUV",
            spectrumSummary = "694/692 nm Cr doublet", inclusions = "Rutile silk",
            localities = listOf("Myanmar", "Mozambique"), treatments = listOf("Standard heat"),
            lookalikes = listOf("Red Spinel", "Rubellite"), separationKeys = "DR 0.008 separates from SR Spinel",
            clarityType = "Type II", wearability = "Excellent (daily rings)",
            ultrasonic = "Safe if untreated", steam = "Safe if untreated",
            thermalChemical = "Lead-glass filler etched by acids", careNotes = "Check fractures",
        )
        val spinel = GemstoneProfile(
            id = "gem_spinel", name = "Spinel", species = "Spinel", group = "Spinel",
            formula = "MgAl2O4", crystalSystem = "Isometric (Cubic)", opticCharacter = "SR (Isotropic)",
            riMin = 1.712, riMax = 1.736, dr = "None (SR)", sgMin = 3.58, sgMax = 3.64,
            mohsMin = 8.0, mohsMax = 8.0, cleavage = "None", fracture = "Conchoidal",
            toughness = "Very Good", dispersion = "0.020", luster = "Vitreous",
            colors = listOf("Red", "Pink", "Cobalt Blue"), chromophore = "Cr3+ / Co2+",
            pleochroism = "None", uvSummary = "Organ-pipe red LWUV",
            spectrumSummary = "685 nm Cr lines", inclusions = "Octahedral negative crystals",
            localities = listOf("Myanmar", "Tanzania"), treatments = listOf("Mostly untreated"),
            lookalikes = listOf("Ruby"), separationKeys = "Isotropic SR 1.718 separates from Ruby DR",
            clarityType = "Type II", wearability = "Very Good (daily rings)",
            ultrasonic = "Safe if clean", steam = "Safe",
            thermalChemical = "Stable", careNotes = "Warm soapy water",
        )
        val emerald = GemstoneProfile(
            id = "gem_emerald", name = "Emerald", species = "Beryl", group = "Beryl",
            formula = "Be3Al2Si6O18 (+Cr, V)", crystalSystem = "Hexagonal", opticCharacter = "DR (Uniaxial -)",
            riMin = 1.565, riMax = 1.602, dr = "0.006", sgMin = 2.67, sgMax = 2.78,
            mohsMin = 7.5, mohsMax = 8.0, cleavage = "Imperfect basal", fracture = "Conchoidal",
            toughness = "Poor to Fair", dispersion = "0.014", luster = "Vitreous",
            colors = listOf("Green", "Bluish Green"), chromophore = "Cr3+ / V3+",
            pleochroism = "Distinct", uvSummary = "Inert to weak red",
            spectrumSummary = "683/680 nm Cr lines", inclusions = "Three-phase inclusions",
            localities = listOf("Colombia", "Zambia"), treatments = listOf("Cedarwood oil / resin"),
            lookalikes = listOf("Tsavorite"), separationKeys = "RI 1.58 & SG 2.72 separate from Tsavorite",
            clarityType = "Type III", wearability = "Fair (protective setting)",
            ultrasonic = "NEVER — breaks fractures & removes fillers", steam = "NEVER",
            thermalChemical = "Avoid heat and solvents", careNotes = "Lukewarm soapy water only",
        )
        val paraiba = GemstoneProfile(
            id = "gem_paraiba", name = "Paraíba Tourmaline", species = "Tourmaline", group = "Tourmaline",
            formula = "Complex Borosilicate (+Cu)", crystalSystem = "Trigonal", opticCharacter = "DR (Uniaxial -)",
            riMin = 1.616, riMax = 1.644, dr = "0.018", sgMin = 3.02, sgMax = 3.12,
            mohsMin = 7.0, mohsMax = 7.5, cleavage = "Indistinct", fracture = "Conchoidal",
            toughness = "Fair to Good", dispersion = "0.017", luster = "Vitreous",
            colors = listOf("Neon Blue", "Electric Turquoise"), chromophore = "Cu2+",
            pleochroism = "Strong", uvSummary = "Inert",
            spectrumSummary = "Broad Cu2+ ~700 nm", inclusions = "Native copper platelets",
            localities = listOf("Brazil", "Mozambique", "Nigeria"), treatments = listOf("Low-temperature heat"),
            lookalikes = listOf("Neon Apatite"), separationKeys = "DR 0.018 & Cu confirm Paraíba",
            clarityType = "Type II/III", wearability = "Good",
            ultrasonic = "NEVER", steam = "NEVER",
            thermalChemical = "Heat-sensitive", careNotes = "Lukewarm soapy water only",
        )
        return GemstoneEncyclopediaDataset(
            schema = "mineralatlas.gemstone_encyclopedia.v1",
            generatedUtc = "2026-12-06T00:00:00Z",
            sources = listOf(EncyclopediaSource("min_constants", "Constants", "MineralAtlas", "2026", "scientific_facts")),
            comparisonPresets = listOf(GemstoneComparisonPreset("cmp_red", "Ruby vs Spinel", "DR vs SR", listOf("gem_ruby", "gem_spinel"))),
            gemstones = listOf(ruby, spinel, emerald, paraiba),
        )
    }

    @Test
    fun filteringByDiacriticQueryAndRiSgWorks() {
        val ds = sampleDataset()
        val paraiba = GemstoneEncyclopediaEngine.filterGemstones(ds, query = "paraiba")
        assertEquals(listOf("gem_paraiba"), paraiba.map { it.id })

        val corundumHits = GemstoneEncyclopediaEngine.filterGemstones(ds, targetRi = 1.766, targetSg = 4.00)
        assertEquals(listOf("gem_ruby"), corundumHits.map { it.id })
        assertFalse(corundumHits.any { it.id == "gem_emerald" })
    }

    @Test
    fun comparisonAnalysisDetectsSrVsDrAndCleanSeparation() {
        val ds = sampleDataset()
        val pair = listOf("gem_ruby", "gem_spinel").map { ds.gemsById[it]!! }
        val report = GemstoneEncyclopediaEngine.analyzeComparison(pair)
        assertEquals(2, report.gems.size)
        assertTrue(report.riSeparationNote.contains("Clean RI separation"))
        assertTrue(report.opticSeparationNote.contains("SR") && report.opticSeparationNote.contains("DR"))
    }

    @Test
    fun careAdvisorFlagsEmeraldAndParaibaUltrasonicBan() {
        val ds = sampleDataset()
        val forbidden = GemstoneEncyclopediaEngine.filterByCareSafety(ds, "Ultrasonic Forbidden")
        assertTrue(forbidden.any { it.id == "gem_emerald" })
        assertTrue(forbidden.any { it.id == "gem_paraiba" })
        assertFalse(forbidden.any { it.id == "gem_spinel" })
    }

    @Test
    fun universalSearchRoutesComparisonAndCareIntents() {
        val cmpHits = UniversalSearchEngine.searchFeatures("compare ruby and spinel", isPrivateEdition = false)
        assertTrue("Expected ref.gemstone_comparison top hit", cmpHits.firstOrNull()?.feature?.id == "ref.gemstone_comparison")

        val careHits = UniversalSearchEngine.searchFeatures("ultrasonic safe gemstones", isPrivateEdition = false)
        assertTrue("Expected ref.gemstone_encyclopedia top hit", careHits.firstOrNull()?.feature?.id == "ref.gemstone_encyclopedia")
    }
}
