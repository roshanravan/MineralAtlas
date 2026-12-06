package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class CutLibraryTest {
    private val sampleEntries = listOf(
        RawCutEntry(
            id = "asset_0001",
            name = "Rb55L",
            family = "Round",
            style = "Brilliant",
            aliases = listOf("Rb55L", "RdBrill/Crn-Pav/Rb55L.wmf", "Round brilliant"),
            group = "Round brilliant",
            illustrations = listOf(
                RawCutIllustration("Combined", "Source drawing", "RdBrill/Crn-Pav/Rb55L.wmf",
                    "asset_0001.webp", "thumb_asset_0001.webp")
            )
        ),
        RawCutEntry(
            id = "asset_0002",
            name = "Em57K",
            family = "Octagon",
            style = "Step",
            aliases = listOf("Em57K", "Emerald/Crn-Pav/Em57K.wmf"),
            group = "Emerald",
            illustrations = listOf(
                RawCutIllustration("Crown", "Source drawing", "Emerald/Crown/Em57K.wmf",
                    "asset_0002.webp", null)
            )
        ),
        RawCutEntry(
            id = "asset_0003",
            name = "Tran56L",
            family = "Custom",
            style = "Historic",
            aliases = listOf("Tran56L", "Old Cuts/Transition/Crn-Pav/Tran56L.wmf"),
            group = "Old Cuts",
            illustrations = listOf(
                RawCutIllustration("Unknown", "Source drawing", "Old Cuts/Transition/Crn-Pav/Tran56L.wmf",
                    "asset_0003.webp", "thumb_asset_0003.webp")
            )
        )
    )

    @Test fun validatesSchemaOneManifestWithViewsGroupAndThumbnails() {
        val cuts = validateCutManifest(1, sampleEntries)
        assertEquals(3, cuts.size)
        assertEquals("Round brilliant", cuts[0].group)
        assertEquals(CutView.Combined, cuts[0].illustrations.single().view)
        assertEquals("cuts/thumb_asset_0001.webp", cuts[0].illustrations.single().thumbnail)
        // Thumbnail defaults to file when omitted
        assertEquals("cuts/asset_0002.webp", cuts[1].illustrations.single().thumbnail)
        assertEquals(CutView.Unknown, cuts[2].illustrations.single().view)
    }

    @Test fun rejectsInvalidSchemaDuplicateIdsAndUnsafeFilenames() {
        assertThrows(IllegalArgumentException::class.java) {
            validateCutManifest(2, emptyList())
        }
        val duplicate = listOf(sampleEntries[0], sampleEntries[0].copy(name = "Dup"))
        assertThrows(IllegalArgumentException::class.java) { validateCutManifest(1, duplicate) }

        val traversal = listOf(
            sampleEntries[0].copy(
                illustrations = listOf(
                    RawCutIllustration("Crown", "v", "s", "../secret.webp", null)
                )
            )
        )
        assertThrows(IllegalArgumentException::class.java) { validateCutManifest(1, traversal) }

        val emptyIllustrations = listOf(sampleEntries[0].copy(illustrations = emptyList()))
        assertThrows(IllegalArgumentException::class.java) { validateCutManifest(1, emptyIllustrations) }
    }

    @Test fun relevanceResolutionMatchesRelevantCutsAndHidesUnmatchedTerms() {
        val cuts = validateCutManifest(1, sampleEntries)
        assertEquals("Round", resolveCutSearchQuery("DiamondRound"))
        assertEquals("Emerald", resolveCutSearchQuery("Emerald"))
        assertEquals("Old Cuts", resolveCutSearchQuery("OldEuropean"))
        assertEquals(1, matchingCutReferences(cuts, "DiamondRound").size)
        assertEquals(1, matchingCutReferences(cuts, "Emerald").size)
        assertEquals(1, matchingCutReferences(cuts, "OldEuropean").size)
        assertEquals(1, matchingCutReferences(cuts, "round brilliant").size)
        assertTrue(matchingCutReferences(cuts, "Girdle").isEmpty())
        assertTrue(matchingCutReferences(cuts, "   ").isEmpty())
    }

    @Test fun colorContextsIntegrateAtlasEvidenceAndFoundationWithoutFabrication() {
        val foundation = FoundationCatalog(
            revision = "test",
            sources = mapOf(
                "gia.ruby" to FoundationSource("GIA", "Winter 2019", "Fig 4", "https://example.org/ruby"),
                "gia.aqua" to FoundationSource("GIA", "Fall 2016", "p. 1", "https://example.org/aqua")
            ),
            entities = mapOf(
                "gem.ruby" to FoundationEntity("gem.ruby", "Ruby", "variety", listOf("red corundum")),
                "gem.aquamarine" to FoundationEntity("gem.aquamarine", "Aquamarine", "variety", listOf("blue beryl"))
            ),
            relations = emptyList(),
            observations = listOf(
                FoundationObservation("gem.ruby", "UV–Vis absorption band", "694", "Chromium-related doublet", "gia.ruby", Interval(694.0, 694.0)),
                FoundationObservation("gem.aquamarine", "UV–Vis absorption band", "575", "Broad iron-related band", "gia.aqua", Interval(575.0, 575.0))
            )
        )
        val atlas = AtlasData.Ready(
            source = "GIA Charts A & B",
            materials = listOf(
                AtlasMaterial("A-10", "Corundum", "Corundum", listOf("Sapphire"),
                    emptyMap(), mapOf(AtlasTerm.Color to setOf("Blue", "Red", "Yellow")), emptyMap(), emptyList()),
                AtlasMaterial("A-20", "Quartz", "Quartz", emptyList(),
                    emptyMap(), mapOf(AtlasTerm.Color to setOf("Colorless", "Purple")), emptyMap(), emptyList())
            )
        )
        val identification = listOf(
            IdentificationRecord(
                mineral = MineralSummary(-1L, "Alexandrite", null, null),
                fields = emptyMap(),
                additional = mapOf(
                    Diagnostic.Absorption to listOf(RecordedProperty("649 nm, 680.5 nm", "GIA Lab Manual · p. 97")),
                    Diagnostic.Pleochroism to listOf(RecordedProperty("strong", "GIA Lab Manual · p. 97"))
                ),
                species = "Chrysoberyl",
                gemReference = true
            )
        )

        val privateContexts = buildGemColorContexts(foundation, atlas, identification)
        assertTrue(privateContexts.any { it.name == "Corundum" && it.hues.contains("Blue") && it.coloringAgents.isEmpty() })
        val ruby = privateContexts.first { it.name == "Ruby" }
        assertTrue(ruby.coloringAgents.any { it.contains("Chromium") })
        assertTrue(ruby.absorption.any { it.contains("694 nm") })
        val alex = privateContexts.first { it.name == "Alexandrite" }
        assertTrue(alex.absorption.any { it.contains("680.5 nm") })
        assertTrue(alex.phenomenaAndOptics.any { it.contains("Color-change") })
        assertTrue(alex.phenomenaAndOptics.any { it.contains("Pleochroism: strong") })
        assertTrue(alex.coloringAgents.isEmpty()) // Never fabricated when absent from sourced data

        val standardContexts = buildGemColorContexts(foundation, AtlasData.Unavailable, emptyList())
        assertEquals(2, standardContexts.size)
        assertTrue(standardContexts.any { it.name == "Ruby" && it.matches("chromium") })
        assertTrue(standardContexts.any { it.name == "Aquamarine" && it.matches("iron") })

        // Pleochroism=none alone without color/absorption/fluorescence must NOT pollute color contexts
        val noiseOnly = listOf(
            IdentificationRecord(
                mineral = MineralSummary(-99L, "NoiseOnlyGem", null, null),
                fields = emptyMap(),
                additional = mapOf(
                    Diagnostic.Pleochroism to listOf(RecordedProperty("none", "GIA Lab Manual"))
                ),
                gemReference = true
            )
        )
        val filteredContexts = buildGemColorContexts(foundation, AtlasData.Unavailable, noiseOnly)
        assertTrue(filteredContexts.none { it.name == "NoiseOnlyGem" })
    }

    @Test fun siblingViewsGroupOrderingAndAtlasSgEnrichmentWorkCleanly() {
        val cuts = validateCutManifest(1, listOf(
            RawCutEntry("a1", "SqBrill64", "Square", "Brilliant", listOf("SqBrill64"), "Square brilliant",
                listOf(RawCutIllustration("Combined", "Source drawing", "SqBrill/Crn-Pav/SqBrill64.wmf", "a1.webp", "thumb_a1.webp"))),
            RawCutEntry("a2", "SqBrill64Crn", "Square", "Brilliant", listOf("SqBrill64Crn"), "Square brilliant",
                listOf(RawCutIllustration("Crown", "Source drawing", "SqBrill/Crown/SqBrill64Crn.wmf", "a2.webp", "thumb_a2.webp"))),
            RawCutEntry("a3", "SqBrill64Pav", "Square", "Brilliant", listOf("SqBrill64Pav"), "Square brilliant",
                listOf(RawCutIllustration("Pavilion", "Source drawing", "SqBrill/Pavilion/SqBrill64Pav.wmf", "a3.webp", "thumb_a3.webp")))
        ))
        assertEquals("sqbrill64", cutStemKey("SqBrill64Crn"))
        assertEquals(2, relatedCutViews(cuts, cuts[0]).size)
        assertEquals("Rectangle", resolveCutSearchQuery("rectangular"))
        assertEquals("Emerald", resolveCutSearchQuery("Emerald cut"))
        assertEquals("Round brilliant", sortCutGroupNames(listOf("Bead", "Round brilliant", "Emerald")).first())

        val rawGems = listOf(
            EstimatorGem("Ruby", "Corundum", "Ruby", GemMaterial.Natural, Interval(3.95, 4.05),
                GemSource("GIA", "GIA", "2020", "", "SG", "Verified", ""), emptyList()),
            EstimatorGem("Chrysoberyl", "Chrysoberyl", null, GemMaterial.Natural, null, null, emptyList())
        )
        val atlas = AtlasData.Ready("GIA Charts A & B", listOf(
            AtlasMaterial("A-5", "Chrysoberyl", "Chrysoberyl", emptyList(),
                mapOf(AtlasNumber.SG to Interval(3.71, 3.75)), emptyMap(), emptyMap(), emptyList()),
            AtlasMaterial("A-6", "Ruby", "Corundum", emptyList(),
                mapOf(AtlasNumber.SG to Interval(3.90, 4.10)), emptyMap(), emptyMap(), emptyList())
        ))
        val enriched = enrichEstimatorGemsFromAtlas(rawGems, atlas)
        // Existing public SG preserved unchanged
        assertEquals(Interval(3.95, 4.05), enriched[0].sg)
        // Missing SG enriched from local GIA Atlas with provenance
        assertEquals(Interval(3.71, 3.75), enriched[1].sg)
        assertTrue(enriched[1].source?.title?.contains("Chart A, row 5") == true)
        // Standard build (AtlasData.Unavailable) leaves catalog untouched
        assertNull(enrichEstimatorGemsFromAtlas(rawGems, AtlasData.Unavailable)[1].sg)
    }
}
