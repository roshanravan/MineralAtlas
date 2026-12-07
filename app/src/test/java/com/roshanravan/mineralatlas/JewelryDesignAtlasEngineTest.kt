package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JewelryDesignAtlasEngineTest {

    private val sampleDataset = JewelryDesignAtlasDataset(
        schema = "mineralatlas.jewelry_design_atlas.v1",
        generatedUtc = "2026-12-07T00:00:00Z",
        sources = emptyList(),
        entries = listOf(
            JewelryAtlasEntry("set_bezel", "Settings", "Bezel", "Full Bezel Setting", "Rub-Over", "Continuous collar", "360 grip", "Strip L=P+pi*T", "Ancient", "Protects emerald", "rg_bezel", "Ancient", "setting_bezel"),
            JewelryAtlasEntry("set_prong", "Settings", "Prong", "Prong Setting", "Claw", "Vertical claws", "Max light", "Basket", "1886", "Check tips", "rg_band_weight", "Late Victorian", "setting_prong"),
            JewelryAtlasEntry("en_plique", "Enameling", "Enameling Techniques", "Plique-à-Jour Enamel", "Backless", "Translucent open cell", "Stained glass", "Open metal cell", "Art Nouveau", "Fragile", "", "Art Nouveau", "generic"),
        ),
        anatomyDiagrams = listOf(
            AnatomyDiagram("anat_ring", "Ring Anatomy", "Rings", "Front", "Desc", listOf(AnatomyHotspot("h1", "Prong", 0.4f, 0.2f, "Prong", "Grip", "Claw")))
        ),
        ownerPresentation = OwnerPresentationDeck("Periods of Vintage & Estate Jewelry", "Farshid Roshanravan", "2011-03-06", emptyList(), "Original English educational reference authored by Farshid Roshanravan (2011).", emptyList()),
    )

    @Test
    fun filtersAtlasAndComparesSettings() {
        val enamels = JewelryDesignAtlasEngine.filterEntries(sampleDataset, "plique", "Enameling")
        assertEquals(1, enamels.size)
        assertEquals("en_plique", enamels.first().id)

        val rows = JewelryDesignAtlasEngine.compareSettings(sampleDataset.entries[0], sampleDataset.entries[1])
        assertEquals(6, rows.size)
    }

    @Test
    fun descriptionBuilderSeparatesObservedReportedAndUnverified() {
        val rec = JewelryDescriptionRecord(
            id = "d1",
            title = "Estate Ring #4",
            category = "Ring",
            styleModel = "Art Deco Halo Ring",
            metalFineness = "Platinum 950",
            metalVerification = "Stamped only (not independently assayed)",
            observedPurityStamps = "PT950",
            gemSpeciesVariety = "Emerald (visually suggested)",
            gemOriginStatus = "Undetermined / Not lab-verified",
            observedSignatures = "Cartier (unverified)",
            userSuppliedProvenance = "Family heirloom from 1930s Paris",
        )
        val (text, cautions) = JewelryDesignAtlasEngine.buildProfessionalDescription(rec, JewelryDescriptionStyle.AppraisalPrep)
        assertTrue(text.contains("[OBSERVED & MEASURED METAL / CONSTRUCTION]"))
        assertTrue(text.contains("[GEMSTONE OBSERVATIONS — SEPARATED BY VERIFICATION BASIS]"))
        assertTrue(text.contains("Reported Provenance (User-Supplied, Unverified)"))
        assertTrue(text.contains("Does not constitute an independent laboratory certificate"))
        assertEquals(4, cautions.size)
    }

    @Test
    fun universalToolFinderRoutesAllPart2MasterPlanQueries() {
        assertTrue("Expected at least 73 registered features", FeatureRegistry.allFeatures.size >= 73)
        assertEquals("atlas.jewelry_styles", UniversalSearchEngine.searchFeatures("Identify a necklace style", false).first().feature.id)
        assertEquals("atlas.gemstone_settings", UniversalSearchEngine.searchFeatures("Compare bezel and prong settings", false).first().feature.id)
        assertEquals("atlas.surface_finishes", UniversalSearchEngine.searchFeatures("What is a Florentine finish?", false).first().feature.id)
        assertEquals("atlas.chain_constructions", UniversalSearchEngine.searchFeatures("What is a Byzantine chain?", false).first().feature.id)
        assertEquals("atlas.clasps_findings", UniversalSearchEngine.searchFeatures("Identify an antique brooch clasp", false).first().feature.id)
        assertEquals("atlas.decorative_enameling", UniversalSearchEngine.searchFeatures("What is plique-à-jour enamel?", false).first().feature.id)
        assertEquals("tool.jewelry_description_builder", UniversalSearchEngine.searchFeatures("Generate a professional jewelry description", false).first().feature.id)
    }
}
