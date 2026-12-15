package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import java.io.File

class MineralogyAndRelationshipsTest {

    private fun loadProductionGemstoneIds(): List<String> {
        val file = listOf(
            File("app/src/main/assets/knowledge/gemstone_encyclopedia.json"),
            File("src/main/assets/knowledge/gemstone_encyclopedia.json"),
        ).first { it.isFile }
        val text = file.readText(Charsets.UTF_8)
        return Regex("\"id\"\\s*:\\s*\"(gem_[a-z0-9_]+)\"").findAll(text).map { it.groupValues[1] }.toList()
    }

    @Test
    fun all91GemstoneProfilesHaveExplicitAuditedRelationshipEntries() {
        val jsonGemIds = loadProductionGemstoneIds()
        assertEquals(91, jsonGemIds.size)
        val missing = jsonGemIds.filter { GemMineralRelationshipRegistry.mappingForGem(it) == null }
        assertTrue("Unmapped gemstone profiles: $missing", missing.isEmpty())

        val mappedWithMinerals = GemMineralRelationshipRegistry.allMappings.count { it.mineralLinks.isNotEmpty() }
        val nonMineralOrSynthetic = GemMineralRelationshipRegistry.allMappings.count { it.mineralLinks.isEmpty() }
        assertEquals(81, mappedWithMinerals)
        assertEquals(10, nonMineralOrSynthetic)
    }

    @Test
    fun verifiedKeyGemstoneToMineralAndBidirectionalMappings() {
        val expectedPrimary = mapOf(
            "gem_ruby" to "Corundum",
            "gem_blue_sapphire" to "Corundum",
            "gem_emerald" to "Beryl",
            "gem_aquamarine" to "Beryl",
            "gem_morganite" to "Beryl",
            "gem_alexandrite" to "Chrysoberyl",
            "gem_amethyst" to "Quartz",
            "gem_citrine_ametrine" to "Quartz",
            "gem_tanzanite" to "Zoisite",
            "gem_tsavorite" to "Grossular",
            "gem_demantoid" to "Andradite",
            "gem_kunzite" to "Spodumene",
            "gem_opal" to "Opal",
        )
        expectedPrimary.forEach { (gemId, mineral) ->
            val m = GemMineralRelationshipRegistry.mappingForGem(gemId)
            assertNotNull("Missing mapping for $gemId", m)
            assertEquals(mineral, m!!.mineralLinks.first().mineralName)
        }

        // Opal must be classified as Mineraloid, never forced as crystalline species
        assertEquals(GemMineralRelationType.Mineraloid, GemMineralRelationshipRegistry.mappingForGem("gem_opal")!!.relationType)

        // Lapis Lazuli must be MineralAggregate with Lazurite, Calcite, Pyrite
        val lapis = GemMineralRelationshipRegistry.mappingForGem("gem_lapis_lazuli")!!
        assertEquals(GemMineralRelationType.MineralAggregate, lapis.relationType)
        assertEquals(listOf("Lazurite", "Calcite", "Pyrite"), lapis.mineralLinks.map { it.mineralName })

        // Non-mineral / organic / natural glass / synthetic references must carry ZERO forced mineral links
        listOf(
            "gem_amber", "gem_coral", "gem_pearl_ref", "gem_onyx_jet", "gem_ammolite",
            "gem_moldavite", "gem_obsidian", "gem_synthetic_moissanite", "gem_cubic_zirconia",
            "gem_emerald_hydrothermal_ref",
        ).forEach { nonMinId ->
            val m = GemMineralRelationshipRegistry.mappingForGem(nonMinId)!!
            assertTrue("$nonMinId must have no forced mineral link", m.mineralLinks.isEmpty())
        }
    }

    @Test
    fun gemstoneSubtitleAvoidsRedundantSpeciesGroupDuplicationAndFormatsFormula() {
        val ruby = GemstoneProfile(
            id = "gem_ruby", name = "Ruby", species = "Corundum", group = "Corundum",
            formula = "Al2O3 (+Cr)", crystalSystem = "Trigonal", opticCharacter = "DR (Uniaxial -)",
            riMin = 1.762, riMax = 1.770, dr = "0.008",
            sgMin = 3.97, sgMax = 4.05, mohsMin = 9.0, mohsMax = 9.0,
            cleavage = "None", fracture = "Conchoidal", toughness = "Excellent", dispersion = "0.018",
            luster = "Vitreous", colors = listOf("Red"), chromophore = "Cr", pleochroism = "Strong",
            uvSummary = "Strong red", spectrumSummary = "694 nm", inclusions = "Silk",
            localities = emptyList(), treatments = emptyList(), lookalikes = emptyList(),
            separationKeys = "RI", clarityType = "Type II", wearability = "Excellent",
            ultrasonic = "Safe", steam = "Safe", thermalChemical = "Stable", careNotes = "",
            fieldChecklist = emptyList(), tradeTermLink = "", knowledgeMapLink = "", sourceIds = emptyList(),
        )
        val subtitle = GemMineralRelationshipRegistry.displaySubtitle(ruby)
        assertFalse("Subtitle must not contain redundant 'Corundum (Corundum)'", subtitle.contains("Corundum (Corundum)"))
        assertTrue("Subtitle should explain variety relationship", subtitle.startsWith("Variety of Corundum"))
        assertTrue("Formula should be formatted with Unicode subscripts", subtitle.contains("Al₂O₃"))
    }

    @Test
    fun mineralSearchRanksCorundumFirstForCorunAboveSecondaryClassificationMatches() {
        val corundum = SearchEntry(
            mineral = MineralSummary(816L, "Corundum", "Al₂O₃", null),
            aliases = listOf(MineralName(1L, "Ruby", "legacy variety", null)),
            formula = "Al2O3", group = "Hematite Group", classification = "Oxide",
            crystalSystem = "Trigonal", locality = "Mogok", description = "Aluminum oxide",
        )
        val secondary = SearchEntry(
            mineral = MineralSummary(9999L, "Aluminite", "Al₂SO₄(OH)₄·7H₂O", null),
            aliases = emptyList(),
            formula = "Al2SO4(OH)4", group = "Corundum-bearing alteration", classification = "Corundum associate",
            crystalSystem = "Monoclinic", locality = null, description = "Found near corundum",
        )
        val search = MineralSearch(listOf(secondary, corundum))
        val hits = search.search("corun")
        assertEquals(2, hits.size)
        assertEquals("Corundum", hits.first().mineral.name)
        assertEquals(MatchGroup.Names, hits.first().group)
        assertEquals(MatchGroup.Related, hits[1].group)

        // Searching "ruby" finds Corundum via legacy variety alias
        val rubyHits = search.search("ruby")
        assertTrue(rubyHits.any { it.mineral.name == "Corundum" && it.group == MatchGroup.Names })
    }

    @Test
    fun mineralogyFeatureIsRegisteredSearchablePinnableAndPreservesOwnerDefaultPins() {
        val hits = UniversalSearchEngine.searchFeatures("mineralogy", isPrivateEdition = true)
        assertTrue("Mineralogy must appear in Global Search", hits.any { it.feature.id == "ref.mineralogy" })
        assertEquals(UniversalDestination.Mineralogy, hits.first { it.feature.id == "ref.mineralogy" }.feature.destination)

        val help = HelpRegistry.forFeatureId("ref.mineralogy")
        assertNotNull("Mineralogy must resolve contextual help", help)

        val pinEntries = eligibleHomePinEntries(isPrivateEdition = true)
        assertTrue("Mineralogy must be pinnable on Discover", pinEntries.any { it.id == "ref.mineralogy" })

        // Owner's 4 approved default pinned tools MUST remain strictly unchanged
        assertEquals(
            listOf(
                "calc.weight_estimator",
                "calc.diamond_price_calculator",
                "calc.jeweler.pm_value",
                "ref.dictionary",
            ),
            DEFAULT_HOME_PIN_IDS,
        )
    }

    @Test
    fun dynamicFeaturedSpecimensExcludesMissingPhotosAndVariesAcrossColdLaunches() {
        val pool = buildList {
            for (i in 1L..40L) {
                add(MineralSummary(i, "Mineral $i", "SiO₂", thumbnailId = "photo_$i"))
            }
            // Add broken / missing / blank thumbnail records that MUST be excluded
            add(MineralSummary(1001L, "NoPhotoA", "FeS₂", thumbnailId = null))
            add(MineralSummary(1002L, "BlankPhotoB", "CaCO₃", thumbnailId = "   "))
            // Add duplicate ID to ensure deduplication
            add(MineralSummary(1L, "Mineral 1 dup", "SiO₂", thumbnailId = "photo_1"))
        }

        var history = emptyList<Long>()
        val launches = mutableListOf<List<MineralSummary>>()
        repeat(4) { launchIdx ->
            val selected = FeaturedSpecimensEngine.selectForLaunch(
                eligibleWithVerifiedPhotos = pool,
                recentlyShownIds = history.toSet(),
                count = 4,
                random = Random(100 + launchIdx),
            )
            assertEquals(4, selected.size)
            assertEquals("Zero duplicates inside single selection", 4, selected.map { it.id }.distinct().size)
            assertTrue("Every selected specimen must have a valid thumbnailId", selected.all { !it.thumbnailId.isNullOrBlank() && it.id <= 40L })
            assertTrue("Consecutive launches must not repeat recently shown IDs", selected.none { it.id in history })
            history = FeaturedSpecimensEngine.updateRecentHistory(history, selected)
            launches.add(selected)
        }
        // All 16 items across 4 consecutive launches are distinct
        assertEquals(16, launches.flatten().map { it.id }.distinct().size)

        // Empty photo pool returns empty list cleanly (never falls back to placeholder minerals)
        val noPhotos = listOf(MineralSummary(99L, "NoPhoto", null, null))
        assertTrue(FeaturedSpecimensEngine.selectForLaunch(noPhotos, emptySet(), 4).isEmpty())
    }

    @Test
    fun adaptiveHeaderActionRowStacksOnNarrowAndLargeAccessibilityFontScales() {
        // Small phone (320 dp) -> must stack below result count, never compress or overlap
        assertFalse(
            shouldUseInlineHeaderAction(
                availableWidthDp = 288f,
                measuredTitleWidthDp = 86f,
                inlineThresholdDp = 340f,
                effectiveFontScale = 1.0f,
                titleLength = 13,
            ),
        )
        // Standard phone (392 dp - 32 dp padding = 360 dp) at 100% scale -> fits cleanly inline
        assertTrue(
            shouldUseInlineHeaderAction(
                availableWidthDp = 360f,
                measuredTitleWidthDp = 90f,
                inlineThresholdDp = 340f,
                effectiveFontScale = 1.0f,
                titleLength = 13,
            ),
        )
        // Standard phone at 130% accessibility font scale -> stacks cleanly
        assertFalse(
            shouldUseInlineHeaderAction(
                availableWidthDp = 360f,
                measuredTitleWidthDp = 120f,
                inlineThresholdDp = 340f,
                effectiveFontScale = 1.30f,
                titleLength = 13,
            ),
        )
        // Tablet / landscape (720 dp) at 100% scale -> inline
        assertTrue(
            shouldUseInlineHeaderAction(
                availableWidthDp = 720f,
                measuredTitleWidthDp = 96f,
                inlineThresholdDp = 340f,
                effectiveFontScale = 1.0f,
                titleLength = 13,
            ),
        )
    }
}
