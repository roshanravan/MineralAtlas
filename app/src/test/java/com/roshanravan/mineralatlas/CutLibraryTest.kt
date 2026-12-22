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
            validateCutManifest(99, emptyList())
        }
        assertEquals(3, validateCutManifest(2, sampleEntries).size)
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
        assertEquals("Old European Cut", resolveCutSearchQuery("OldEuropean"))
        assertEquals("Old Mine Cut", resolveCutSearchQuery("OMC"))
        assertEquals("Old Mine Cut", resolveCutSearchQuery("old mine"))
        assertEquals("Old European Cut", resolveCutSearchQuery("OEC"))
        assertEquals("Transitional Cut", resolveCutSearchQuery("transitional"))
        assertEquals("Antique Cushion", resolveCutSearchQuery("antique cushion"))
        assertEquals("Rose Cut", resolveCutSearchQuery("rose cut"))
        assertEquals("Single Cut", resolveCutSearchQuery("single cut"))
        assertEquals("Swiss Cut", resolveCutSearchQuery("swiss cut"))
        assertEquals("Table Cut", resolveCutSearchQuery("table cut"))
        assertEquals(1, matchingCutReferences(cuts, "DiamondRound").size)
        assertEquals(1, matchingCutReferences(cuts, "Emerald").size)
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
        assertEquals("Emerald Cut", resolveCutSearchQuery("Emerald cut"))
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

    @Test fun historicalCutsDoNotConflateAndVariationCountsStayStyleSpecific() {
        val omc = RawCutEntry(
            id = "omc_1", name = "Mine1", family = "Cushion", style = "Historic",
            aliases = listOf("Old Mine", "Old Mine Cut", "OMC", "Old Cut"),
            group = "Old Cuts",
            illustrations = listOf(RawCutIllustration("Combined", "Crown & Pavilion", "Diamond Cut Technical Archive", "omc_1.webp", "thumb_omc_1.webp")),
            displayName = "Old Mine Cut — Crown & Pavilion",
            cuttingStyle = "Old Mine Cut", classificationStatus = "verified", browseCategory = "historic",
        )
        val oec = RawCutEntry(
            id = "oec_1", name = "Eur54L", family = "Round", style = "Historic",
            aliases = listOf("Old European", "Old European Cut", "OEC", "Old Cut"),
            group = "Old Cuts",
            illustrations = listOf(RawCutIllustration("Combined", "Table 54%", "Diamond Cut Technical Archive", "oec_1.webp", "thumb_oec_1.webp")),
            displayName = "Old European Cut — Crown & Pavilion · Table 54%",
            tablePercent = 54, series = "Old European",
            cuttingStyle = "Old European Cut", classificationStatus = "verified", browseCategory = "historic",
        )
        val tran = RawCutEntry(
            id = "tran_1", name = "Tran58L", family = "Round", style = "Historic",
            aliases = listOf("Transitional", "Transitional Cut", "Old Cut"),
            group = "Old Cuts",
            illustrations = listOf(RawCutIllustration("Combined", "Table 58%", "Diamond Cut Technical Archive", "tran_1.webp", "thumb_tran_1.webp")),
            displayName = "Transitional Cut — Crown & Pavilion · Table 58%",
            tablePercent = 58, series = "Transitional Round",
            cuttingStyle = "Transitional Cut", classificationStatus = "verified", browseCategory = "historic",
        )
        val rose = RawCutEntry(
            id = "rose_1", name = "Roshol1", family = "Round", style = "Historic",
            aliases = listOf("Rose Cut", "Dutch Rose", "Old Cut"),
            group = "Old Cuts",
            illustrations = listOf(RawCutIllustration("Combined", "Crown & Pavilion", "Diamond Cut Technical Archive", "rose_1.webp", "thumb_rose_1.webp")),
            displayName = "Dutch Rose Cut — Crown & Pavilion",
            cuttingStyle = "Rose Cut", classificationStatus = "verified", browseCategory = "historic",
        )
        val dblRose = RawCutEntry(
            id = "rose_2", name = "Rosdbl", family = "Round", style = "Historic",
            aliases = listOf("Double Rose", "Double Rose Cut", "Rose Cut", "Old Cut"),
            group = "Old Cuts",
            illustrations = listOf(RawCutIllustration("Combined", "Crown & Pavilion", "Diamond Cut Technical Archive", "rose_2.webp", "thumb_rose_2.webp")),
            displayName = "Double Rose Cut — Crown & Pavilion",
            cuttingStyle = "Double Rose Cut", classificationStatus = "verified", browseCategory = "historic",
        )
        val genericRound = RawCutEntry(
            id = "rd_generic", name = "Round75", family = "Round", style = "Other",
            aliases = listOf("Round75", "Round"),
            group = "Round",
            illustrations = listOf(RawCutIllustration("Combined", "Crown & Pavilion", "Diamond Cut Technical Archive", "rd_generic.webp", "thumb_rd_generic.webp")),
            displayName = "Round Cut — Crown & Pavilion · Variation 1",
            cuttingStyle = null, classificationStatus = "unresolved", browseCategory = "standard",
        )
        val cuts = validateCutManifest(1, listOf(omc, oec, tran, rose, dblRose, genericRound))

        // Distinct historical cutting styles are never treated as interchangeable synonyms
        assertEquals(listOf("omc_1"), matchingCutReferences(cuts, "Old Mine").map { it.id })
        assertEquals(listOf("omc_1"), matchingCutReferences(cuts, "OMC").map { it.id })
        assertEquals(listOf("oec_1"), matchingCutReferences(cuts, "Old European").map { it.id })
        assertEquals(listOf("oec_1"), matchingCutReferences(cuts, "OEC").map { it.id })
        assertEquals(listOf("tran_1"), matchingCutReferences(cuts, "Transitional").map { it.id })
        assertEquals(setOf("rose_1", "rose_2"), matchingCutReferences(cuts, "Rose Cut").map { it.id }.toSet())
        assertEquals(listOf("rose_2"), matchingCutReferences(cuts, "Double Rose Cut").map { it.id })

        // Partial search "old" returns ALL relevant historical cutting styles (including Old Mine Cut!)
        val oldHits = matchingCutReferences(cuts, "old").map { it.id }.toSet()
        assertTrue(oldHits.containsAll(setOf("omc_1", "oec_1", "tran_1", "rose_1", "rose_2")))
        assertFalse(oldHits.contains("rd_generic"))

        // Style-specific variation counts remain separate from broad outline-family counts
        assertEquals(1, verifiedStyleVariations(cuts, "Old European Cut").size)
        assertEquals(1, verifiedStyleVariations(cuts, "Old Mine Cut").size)
        assertEquals(5, outlineFamilyReferences(cuts, Outline.Round).size)
        assertEquals(1, outlineFamilyReferences(cuts, Outline.Cushion).size)
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseJvmJson(text: String): Any? {
        var idx = 0
        fun skipWs() { while (idx < text.length && text[idx].isWhitespace()) idx++ }
        fun parseStr(): String {
            idx++ // skip '"'
            val sb = StringBuilder()
            while (idx < text.length) {
                val c = text[idx++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    when (val esc = text[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> { sb.append(text.substring(idx, idx + 4).toInt(16).toChar()); idx += 4 }
                        else -> sb.append(esc)
                    }
                } else sb.append(c)
            }
            error("Unterminated JSON string")
        }
        fun parseVal(): Any? {
            skipWs()
            return when (text[idx]) {
                '{' -> {
                    idx++
                    val map = LinkedHashMap<String, Any?>()
                    skipWs()
                    if (text[idx] == '}') { idx++; return map }
                    while (true) {
                        skipWs()
                        val k = parseStr()
                        skipWs(); idx++ // ':'
                        map[k] = parseVal()
                        skipWs()
                        if (text[idx] == ',') { idx++; continue }
                        idx++; break
                    }
                    map
                }
                '[' -> {
                    idx++
                    val list = ArrayList<Any?>()
                    skipWs()
                    if (text[idx] == ']') { idx++; return list }
                    while (true) {
                        list.add(parseVal())
                        skipWs()
                        if (text[idx] == ',') { idx++; continue }
                        idx++; break
                    }
                    list
                }
                '"' -> parseStr()
                't' -> { idx += 4; true }
                'f' -> { idx += 5; false }
                'n' -> { idx += 4; null }
                else -> {
                    val start = idx
                    while (idx < text.length && text[idx] in "-0123456789.eE+") idx++
                    val num = text.substring(start, idx)
                    if ('.' in num || 'e' in num || 'E' in num) num.toDouble() else num.toLong()
                }
            }
        }
        return parseVal()
    }

    @Suppress("UNCHECKED_CAST")
    @Test fun liveLocalPrivateCutManifestPreservesAll2297IndividualDrawingsAndHistoricalCuts() {
        val localManifest = java.io.File("../.local/private-v02/cuts/manifest.json")
        if (!localManifest.isFile) return // Skipped cleanly in Standard CI builds without private assets
        val root = parseJvmJson(localManifest.readText(Charsets.UTF_8)) as Map<String, Any?>
        val rawCuts = (root["cuts"] as List<Map<String, Any?>>).map { item ->
            val drawings = (item["illustrations"] as List<Map<String, Any?>>).map { d ->
                RawCutIllustration(
                    view = d["view"] as String,
                    variant = (d["variant"] as? String).orEmpty(),
                    source = d["source"] as String,
                    file = d["file"] as String,
                    thumbnail = d["thumbnail"] as? String,
                )
            }
            RawCutEntry(
                id = item["id"] as String,
                name = item["name"] as String,
                family = item["family"] as String,
                style = item["style"] as String,
                aliases = (item["aliases"] as? List<String>).orEmpty(),
                group = (item["group"] as? String) ?: (item["family"] as String),
                illustrations = drawings,
                displayName = (item["displayName"] as? String) ?: (item["name"] as String),
                tablePercent = (item["tablePercent"] as? Number)?.toInt(),
                series = item["series"] as? String,
                tier = (item["tier"] as? String) ?: "advanced",
                commonRank = (item["commonRank"] as? Number)?.toInt() ?: Int.MAX_VALUE,
                commonLabel = item["commonLabel"] as? String,
                relatedQuery = item["relatedQuery"] as? String,
                hasVector = (item["hasVector"] as? Boolean) ?: false,
                originalFilename = item["originalFilename"] as? String,
                cuttingStyle = item["cuttingStyle"] as? String,
                classificationStatus = (item["classificationStatus"] as? String) ?: "unresolved",
                browseCategory = (item["browseCategory"] as? String) ?: "standard",
                collection = (item["collection"] as? String) ?: "technical",
                plateOrder = (item["plateOrder"] as? Number)?.toInt(),
                sourcePlate = item["sourcePlate"] as? String,
                hasCrownView = (item["hasCrownView"] as? Boolean) ?: false,
                hasPavilionView = (item["hasPavilionView"] as? Boolean) ?: false,
                hasSideProfile = (item["hasSideProfile"] as? Boolean) ?: false,
                description = item["description"] as? String,
            )
        }
        val cuts = validateCutManifest((root["schema"] as Number).toInt(), rawCuts)
        val classicCuts = cuts.filter { it.isClassicIllustration }
        val techCuts = cuts.filterNot { it.isClassicIllustration }

        // v1.7.2: 50 restored Classic Pinkish Illustrations (49 with side-profile views) + 2,297 preserved WMF drawings = 2,347 total
        assertEquals(2347, cuts.size)
        assertEquals(50, classicCuts.size)
        assertEquals(49, classicCuts.count { it.hasSideProfile && it.sideProfileIllustration != null })
        assertEquals(25, classicCuts.count { it.series == "Plate I" })
        assertEquals(25, classicCuts.count { it.series == "Plate II" })
        assertEquals(1..50, classicCuts.mapNotNull { it.plateOrder }.min()..classicCuts.mapNotNull { it.plateOrder }.max())
        assertTrue(classicCuts.none { it.name.contains("collection", ignoreCase = true) }) // zero composite sheets as shapes

        // Glossary mapping & classic sorting verification
        assertEquals("classic_eps_01_classic_round", findClassicCutForGlossaryTerm("Round Brilliant", cuts)?.id)
        assertEquals("classic_eps_06_asscher", findClassicCutForGlossaryTerm("Asscher", cuts)?.id)
        assertEquals("classic_eps_28_briolette", findClassicCutForGlossaryTerm("Briolette", cuts)?.id)
        assertEquals("classic_eps_19_cushion_old_mine", findClassicCutForGlossaryTerm("Old Mine Cut", cuts)?.id)
        assertEquals("classic_eps_11_trillion", findClassicCutForGlossaryTerm("Trillion", cuts)?.id)
        assertEquals("classic_eps_03_trilliant", findClassicCutForGlossaryTerm("Trilliant", cuts)?.id)
        assertEquals("classic_eps_12_emerald", findClassicCutForGlossaryTerm("Emerald Cut", cuts)?.id)
        assertEquals(classicCuts.first().id, sortCutReferences(classicCuts.reversed(), CutSortOrder.PlateOrder).first().id)

        // All 2,297 original WMF technical line drawings remain 100% preserved
        assertEquals(2297, techCuts.size)
        assertTrue(techCuts.none { it.originalFilename.orEmpty().lowercase().contains(".eps") })
        assertTrue(techCuts.all { it.hasVector })
        assertEquals(27, techCuts.count { it.isCommonTier })
        assertEquals(164, techCuts.count { it.browseCategory == "historic" })

        // Exact verified technical cutting-style counts remain preserved intact
        assertEquals(9, verifiedStyleVariations(techCuts, "Old Mine Cut").size)
        assertEquals(26, verifiedStyleVariations(techCuts, "Old European Cut").size)
        assertEquals(23, verifiedStyleVariations(techCuts, "Transitional Cut").size)
        assertEquals(6, verifiedStyleVariations(techCuts, "Antique Cushion").size)
        assertEquals(39, verifiedStyleVariations(techCuts, "Rose Cut").size)
        assertEquals(1, verifiedStyleVariations(techCuts, "Double Rose Cut").size)
        assertEquals(6, verifiedStyleVariations(techCuts, "Single Cut").size)
        assertEquals(3, verifiedStyleVariations(techCuts, "Swiss Cut").size)
        assertEquals(6, verifiedStyleVariations(techCuts, "Table Cut").size)
        assertEquals(3, verifiedStyleVariations(techCuts, "Mazarin Cut").size)
        assertEquals(3, verifiedStyleVariations(techCuts, "Peruzzi Cut").size)
        assertEquals(3, verifiedStyleVariations(techCuts, "Lisbon Cut").size)
        assertEquals(3, verifiedStyleVariations(techCuts, "Pendeloque Cut").size)
        assertEquals(103, verifiedStyleVariations(techCuts, "Round Brilliant").size)
        assertEquals(132, verifiedStyleVariations(techCuts, "Oval Brilliant").size)
        assertEquals(73, verifiedStyleVariations(techCuts, "Princess Cut (Square)").size)
        assertEquals(62, verifiedStyleVariations(techCuts, "Emerald Cut").size)

        // Broad outline counts remain preserved on technical drawings
        assertEquals(585, outlineFamilyReferences(techCuts, Outline.Round).size)
        assertEquals(212, outlineFamilyReferences(techCuts, Outline.Oval).size)
        assertEquals(257, outlineFamilyReferences(techCuts, Outline.Square).size)
        assertEquals(84, outlineFamilyReferences(techCuts, Outline.Octagon).size)
        assertEquals(79, outlineFamilyReferences(techCuts, Outline.Cushion).size)

        // End-to-end historical search & alias verification (exact WMF counts + restored classic matches)
        assertEquals(9, matchingCutReferences(techCuts, "Old Mine").size)
        assertEquals(9, matchingCutReferences(techCuts, "OMC").size)
        assertEquals(26, matchingCutReferences(techCuts, "Old European").size)
        assertEquals(26, matchingCutReferences(techCuts, "OEC").size)
        assertEquals(23, matchingCutReferences(techCuts, "Transitional").size)
        assertEquals(40, matchingCutReferences(techCuts, "Rose Cut").size)
        assertEquals(6, matchingCutReferences(techCuts, "Single Cut").size)
        assertEquals(3, matchingCutReferences(techCuts, "Swiss Cut").size)
        assertEquals(6, matchingCutReferences(techCuts, "Table Cut").size)
        assertEquals(6, matchingCutReferences(techCuts, "Antique Cushion").size)

        // Unified 2,347 manifest search returns BOTH restored classic illustrations and technical WMF cuts
        listOf("Old Mine", "Single Cut", "Swiss Cut", "Table Cut", "Rose Cut").forEach { term ->
            val hits = matchingCutReferences(cuts, term)
            assertTrue("Expected classic illustration match for $term", hits.any { it.isClassicIllustration })
            assertTrue("Expected technical WMF match for $term", hits.any { !it.isClassicIllustration })
        }

        val oldSearch = matchingCutReferences(cuts, "old")
        val oldStyles = oldSearch.mapNotNull { it.cuttingStyle }.toSet()
        assertTrue(oldStyles.containsAll(setOf(
            "Old Mine Cut", "Old European Cut", "Transitional Cut", "Antique Cushion",
            "Rose Cut", "Double Rose Cut", "Single Cut", "Swiss Cut", "Table Cut",
            "Mazarin Cut", "Peruzzi Cut", "Lisbon Cut", "Pendeloque Cut",
        )))
    }
}
