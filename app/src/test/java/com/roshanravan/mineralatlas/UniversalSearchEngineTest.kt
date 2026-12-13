package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class UniversalSearchEngineTest {

    @Test
    fun registryContainsOnlyImplementedFeaturesAndUniqueIds() {
        val ids = FeatureRegistry.allFeatures.map(RegisteredFeature::id)
        assertEquals("Feature IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Registry should contain at least 30 implemented tools & subtools", ids.size >= 30)
        assertTrue("All registered features must be implemented", FeatureRegistry.allFeatures.all { it.isImplemented })

        // Standard Edition must not surface Private-Only features like Gem Property Atlas
        val standardIds = FeatureRegistry.implementedFeatures(isPrivateEdition = false).map(RegisteredFeature::id).toSet()
        val privateIds = FeatureRegistry.implementedFeatures(isPrivateEdition = true).map(RegisteredFeature::id).toSet()
        assertFalse("Standard edition must gate PRIVATE_ONLY features", "ref.gem_atlas" in standardIds)
        assertTrue("Private edition must include Gem Property Atlas", "ref.gem_atlas" in privateIds)
    }

    @Test
    fun naturalLanguageIntentsResolveToExactToolsAndSubtools() {
        fun top(query: String, isPrivate: Boolean = true): FeatureSearchHit {
            val hits = UniversalSearchEngine.searchFeatures(query, isPrivateEdition = isPrivate)
            assertTrue("Expected hits for '$query'", hits.isNotEmpty())
            return hits.first()
        }

        // 1. "Calculate sapphire weight" -> Gemstone Weight Estimator (prefill Sapphire)
        val sapWeight = top("Calculate sapphire weight")
        assertEquals("calc.weight_estimator", sapWeight.feature.id)
        assertEquals(UniversalDestination.Tool("Carats", prefillQuery = "Sapphire"), sapWeight.resolvedDestination)

        // 2. "How many pearls in a necklace" -> Pearl Strand Calculator
        val pearls = top("How many pearls in a necklace")
        assertEquals("lab.pearl.strand", pearls.feature.id)
        assertEquals("subtool:strand", (pearls.resolvedDestination as UniversalDestination.Tool).subtoolId)

        // 3. "Convert ring size" -> Ring Size Converter
        assertEquals("calc.ring_size", top("Convert ring size").feature.id)

        // 4. "Identify a blue stone" -> Identification (Gemology Mode, prefillColor = Blue)
        val idBlue = top("Identify a blue stone")
        assertEquals("identify.gemology", idBlue.feature.id)
        assertEquals(UniversalDestination.Identify(modeName = "Gemology", prefillColor = "Blue"), idBlue.resolvedDestination)

        // 5. "Fancy Vivid Pink" -> Fancy Color Diamond Lab
        val fvp = top("Fancy Vivid Pink")
        assertEquals("lab.fancy_diamond", fvp.feature.id)
        assertEquals("Fancy Vivid Pink", (fvp.resolvedDestination as UniversalDestination.Tool).prefillQuery)

        // 6. "Old Mine" -> Diamond Shapes & Cuts
        val omc = top("Old Mine")
        assertEquals("ref.cut_library", omc.feature.id)

        // 7. "Calculate density" -> Specific Gravity Calculator
        assertEquals("calc.specific_gravity", top("Calculate density").feature.id)

        // 8. "8x6 oval sapphire" -> Calibrated Size & Weight (with prefill)
        val cal = top("8x6 oval sapphire")
        assertEquals("calc.calibrated", cal.feature.id)
        assertEquals("8x6 oval sapphire", (cal.resolvedDestination as UniversalDestination.Tool).prefillQuery)

        // 9. Gemewizard shorthand -> Interpreter subtool
        val gw = top("Fancy slpP")
        assertEquals("lab.fancy_diamond.interpreter", gw.feature.id)
        assertEquals("subtool:interpreter", (gw.resolvedDestination as UniversalDestination.Tool).subtoolId)

        // 10. v0.7.3 Jewelry History Atlas resolves directly to Art Deco
        val hist1920 = top("Jewelry from the 1920s")
        assertEquals("history.jewelry_atlas", hist1920.feature.id)
        assertEquals("Art Deco", (hist1920.resolvedDestination as UniversalDestination.Tool).prefillQuery)

        // 11. v0.7.5 Gemstone Trade Color Terminology Atlas resolves "Pigeon blood" directly
        val pb = top("Pigeon blood")
        assertEquals("ref.trade_color_terms", pb.feature.id)
        assertEquals("Pigeon blood", (pb.resolvedDestination as UniversalDestination.Tool).prefillQuery)

        // 12. Upcoming roadmap concepts resolve honestly to implemented resources only
        assertTrue(top("What does 750 mean").feature.isImplemented)
    }

    @Test
    fun typoToleranceAndAbbreviationMatchingWorkOffline() {
        assertEquals(1, UniversalSearchEngine.damerauLevenshtein("saphire", "sapphire"))
        assertEquals(1, UniversalSearchEngine.damerauLevenshtein("birefringance", "birefringence"))

        // Misspelled "birefringance" still resolves to Birefringence Calculator
        val biref = UniversalSearchEngine.searchFeatures("birefringance", isPrivateEdition = false)
        assertTrue(biref.isNotEmpty())
        assertEquals("calc.birefringence", biref.first().feature.id)

        // Abbreviation "SG" resolves to Specific Gravity Calculator
        val sg = UniversalSearchEngine.searchFeatures("SG", isPrivateEdition = false)
        assertTrue(sg.isNotEmpty())
        assertEquals("calc.specific_gravity", sg.first().feature.id)

        // Diacritic folding: "Paraíba" -> normalizes cleanly
        assertEquals("paraiba", UniversalSearchEngine.normalize("Paraíba"))
    }

    @Test
    fun structuredBetaFeedbackDistinguishesCategoriesAndEditions() {
        val build = InstalledBuildInfo(
            versionName = "0.7.2",
            versionCode = 27L,
            status = "Closed Beta",
            edition = "Community Beta Edition",
            datasetRevision = null,
        )
        val sciReport = formatStructuredBetaReport(
            buildInfo = build,
            category = BetaIssueCategory.ScientificInaccuracy,
            severity = BetaIssueSeverity.High,
            testerRole = "Gemologist",
            moduleName = "Pearl Laboratory",
            summary = "SG note check",
            details = "Verify Conch pearl SG note",
            scientificReference = "CIBJO Pearl Blue Book 2020",
            manufacturer = "Google",
            model = "Pixel",
            androidRelease = "15",
            sdkInt = 35,
        )
        assertTrue(sciReport.contains("[SCIENCE]"))
        assertTrue(sciReport.contains("Community Beta Edition"))
        assertTrue(sciReport.contains("0.7.2 (Build 27)"))
        assertTrue(sciReport.contains("CIBJO Pearl Blue Book 2020"))
        assertTrue(sciReport.contains("100% offline"))
    }
}
