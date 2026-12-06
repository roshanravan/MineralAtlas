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

    @Test fun tablePercentVariationsVectorDecodeAndPresentationDefaults() {
        val oval53 = RawCutEntry(
            id = "o53", name = "Oval53Crn", family = "Oval", style = "Brilliant",
            aliases = listOf("Oval53Crn", "53%"), group = "Oval brilliant",
            illustrations = listOf(RawCutIllustration("Crown", "Table 53%", "Diamond Cut Technical Archive", "o53.webp", "thumb_o53.webp")),
            displayName = "Oval Brilliant — Crown View · Table 53%", tablePercent = 53, series = "Oval Brilliant", hasVector = true
        )
        val oval67 = RawCutEntry(
            id = "o67", name = "Oval67Crn", family = "Oval", style = "Brilliant",
            aliases = listOf("Oval67Crn", "67%"), group = "Oval brilliant",
            illustrations = listOf(RawCutIllustration("Crown", "Table 67%", "Diamond Cut Technical Archive", "o67.webp", "thumb_o67.webp")),
            displayName = "Oval Brilliant — Crown View · Table 67%", tablePercent = 67, series = "Oval Brilliant", hasVector = true
        )
        val cuts = validateCutManifest(1, listOf(oval67, oval53))
        assertTrue(cuts[0].matches("oval 67%"))
        assertTrue(cuts[0].matches("table 67"))
        val peers = relatedTableVariations(cuts, cuts[0])
        assertEquals(listOf(53, 67), peers.map { it.tablePercent })

        // Theme-appropriate presentation defaults & restore-original override
        val def = CutPresentationState()
        assertEquals(CutRenderStyle.BrightCyan, def.effectiveStyle(isDark = true))
        assertEquals(CutRenderStyle.ProfessionalBlue, def.effectiveStyle(isDark = false))
        assertEquals(CutStrokePreset.Standard, def.effectiveStroke())
        val orig = def.copy(restoreOriginal = true)
        assertEquals(CutRenderStyle.Monochrome, orig.effectiveStyle(isDark = true))
        assertEquals(CutStrokePreset.Fine, orig.effectiveStroke())

        // Binary MAV1 vector directory & payload decoding
        val idBytes = "o67".toByteArray(Charsets.UTF_8)
        val payload = java.nio.ByteBuffer.allocate(10 + 3 + 8).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
            putFloat(100f); putFloat(200f); putShort(1)
            put(1.toByte()); putShort(2)
            putShort(0); putShort(0)
            putShort(65535.toShort()); putShort(65535.toShort())
        }.array()
        val headerSize = 8 + 2 + idBytes.size + 8
        val bundle = java.nio.ByteBuffer.allocate(headerSize + payload.size).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
            put("MAV1".toByteArray(Charsets.US_ASCII))
            putInt(1)
            putShort(idBytes.size.toShort()); put(idBytes); putInt(headerSize); putInt(payload.size)
            put(payload)
        }.array()
        val dir = CutVectorStore.parseDirectory(bundle)
        assertEquals(1, dir.size)
        val (off, len) = dir.getValue("o67")
        val decoded = requireNotNull(CutVectorStore.decodePayload(bundle, off, len))
        assertEquals(100f, decoded.aspectWidth, 1e-4f)
        assertEquals(200f, decoded.aspectHeight, 1e-4f)
        assertEquals(1, decoded.polylines.size)
        assertEquals(1, decoded.polylines[0].style)
        assertEquals(1f, decoded.polylines[0].points[2], 1e-4f)
    }

    @Test fun cleanSourceAttributionRemovesRawFilenamesAndFormatsCompactSummaries() {
        assertEquals("GIA Gem Identification Lab Manual", formatCleanSourceLabel("GI_LabManual.pdf"))
        assertEquals("GIA Gem Property Charts A & B", formatCleanSourceLabel("Gem Property Chart A&B.pdf"))
        assertEquals("Dictionary of Gems and Gemology", formatCleanSourceLabel("Dictionary Of Gems And Gemology.pdf"))
        assertEquals("GIA Gem Identification Lab Manual",
            formatCleanSourceLabel("GIA Gem Identification Lab Manual · PDF p. 101 · printed p. 97 · transparent red gems"))
        val detail = parseSourceReference("GIA Gem Identification Lab Manual · PDF p. 101 · printed p. 97 · transparent red gems")
        assertEquals("Gemological Institute of America", detail.authorOrInstitution)
        assertEquals("p. 97", detail.pageOrChart)
        assertEquals("transparent red gems", detail.applicabilityNotes)

        // Compact single-source vs multi-source summaries
        val dictRef = danai2009(75, 76).toReferenceDetail()
        assertEquals("Dictionary of Gems and Gemology", dictRef.title)
        assertEquals("Mohsen Manutchehr-Danai", dictRef.authorOrInstitution)
        assertEquals("Springer", dictRef.publisher)
        assertEquals("3rd ed.", dictRef.edition)
        assertEquals("2009", dictRef.year)
        assertEquals("pp. 75, 76", dictRef.pageOrChart)
        assertEquals("Source: Dictionary of Gems and Gemology", formatCompactSourceSummary(listOf(dictRef)))
        // Multiple pages from the same publication still collapse to one clean "Source: <Title>"
        assertEquals("Source: Dictionary of Gems and Gemology", formatCompactSourceSummary(listOf(dictRef, danai2009(255).toReferenceDetail())))
        // Three distinct publications show "Sources (3)"
        assertEquals(
            "Sources (3)",
            formatCompactSourceSummary(listOf(
                dictRef,
                parseSourceReference("GI_LabManual.pdf"),
                parseSourceReference("Gem Property Chart A&B.pdf"),
            ))
        )

        // Strip technical file extensions cleanly
        assertFalse(formatCleanSourceLabel("OvalBrill/Crown/Oval67Crn.wmf").contains(".wmf"))
        assertFalse(formatCleanSourceLabel("Pocket Minerals SQLite").contains("SQLite"))
        assertFalse(formatCleanSourceLabel("science.sqlite").contains(".sqlite"))
        assertFalse(formatCleanSourceLabel("atlas.json").contains(".json"))
    }
}
