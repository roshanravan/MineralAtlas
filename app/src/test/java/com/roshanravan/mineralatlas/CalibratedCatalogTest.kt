package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibratedCatalogTest {
    private val sampleSources = mapOf(
        "nafco_2026" to CalibratedSourceRecord(
            id = "nafco_2026", title = "NAFCO Gems Size Chart", authorOrInstitution = "NAFCO Gems",
            publisher = "NAFCO Gems", year = "2026", sourceDate = "2026-12-06",
            url = "https://www.nafcogems.com/tools/size-chart", sourceType = "WholesaleCatalog",
            syndicatedGroup = null, licensingStatus = "Factual summary", limitations = "Cut depth varies",
        ),
        "gggems_2025" to CalibratedSourceRecord(
            id = "gggems_2025", title = "GGGems Size and Weight", authorOrInstitution = "GGGems",
            publisher = "GGGems", year = "2025", sourceDate = "2026-12-06",
            url = "https://www.gggems.com/size_and_weight.htm", sourceType = "TradeWeightChart",
            syndicatedGroup = null, licensingStatus = "Factual summary", limitations = "Standard proportions",
        ),
        "gemselect_2026" to CalibratedSourceRecord(
            id = "gemselect_2026", title = "GemSelect Calibrated Chart", authorOrInstitution = "GemSelect",
            publisher = "GemSelect", year = "2026", sourceDate = "2026-12-06",
            url = "https://www.gemselect.com/calibrated-size/calibrated-size-chart.php", sourceType = "TradeWeightChart",
            syndicatedGroup = "syndicated_trade_chart_a", licensingStatus = "Factual summary", limitations = "Syndicated columns",
        ),
    )

    private fun sampleRec(
        id: String, gemId: String, gemName: String, species: String, outline: String, style: String,
        cutType: CuttingType, l: Double, w: Double, sg: Double, estCut: String?, depthPct: Double?,
        cat: CommercialSizeCategory = CommercialSizeCategory.StandardCalibrated,
        obs: List<CalibratedWeightObservation> = emptyList(),
        conflict: Boolean = false,
        tol: Double? = 0.2,
    ) = CalibratedSizeRecord(
        id = id, gemstoneId = gemId, gemstoneName = gemName, species = species, variety = gemName,
        originKind = "Natural", outlineShape = outline, cuttingStyle = style, cuttingType = cutType,
        lengthMm = l, widthMm = w, diameterMm = if (outline == "Round") l else null, depthMm = null,
        toleranceMm = tol, toleranceNote = tol?.let { "±$it mm" }, sgLow = sg, sgHigh = sg,
        commercialCategory = cat, evidenceClass = AvailabilityEvidence.MultiIndependentCatalog,
        publishedObservations = obs, sourceIds = obs.map { it.sourceId }.distinct(),
        estimatorCutName = estCut, assumedDepthPercent = depthPct, conflictFlag = conflict,
        conflictNote = if (conflict) "References diverge" else null, reviewStatus = "Verified",
        aliases = listOf(species.lowercase()),
    )

    @Test fun naturalLanguageQueryNormalizesSeparatorsAliasesAndCutTypes() {
        val q1 = parseNaturalCalibratedQuery("sapphire oval 8x6")
        assertEquals(8.0, q1.lengthMm)
        assertEquals(6.0, q1.widthMm)
        assertTrue("sapphire" in q1.textTokens && "oval" in q1.textTokens)

        val q2 = parseNaturalCalibratedQuery("emerald 7 by 5")
        assertEquals(7.0, q2.lengthMm)
        assertEquals(5.0, q2.widthMm)

        val q3 = parseNaturalCalibratedQuery("ruby round 2,5 mm")
        assertEquals(2.5, q3.diameterMm)
        assertTrue("ruby" in q3.textTokens && "round" in q3.textTokens)

        val q4 = parseNaturalCalibratedQuery("oval sapphire cabochon")
        assertEquals(CuttingType.Cabochon, q4.cuttingTypeHint)
        assertTrue("sapphire" in q4.textTokens && "oval" in q4.textTokens)

        val q5 = parseNaturalCalibratedQuery("emerald octagon 8×6")
        assertEquals(8.0, q5.lengthMm)
        assertEquals(6.0, q5.widthMm)
        assertTrue("octagon" in q5.textTokens)

        val q6 = parseNaturalCalibratedQuery("diamond melee 1.5 mm")
        assertEquals(1.5, q6.diameterMm)
        assertTrue("melee" in q6.textTokens && "diamond" in q6.textTokens)
    }

    @Test fun facetedAndCabochonRecordsStayStrictlySeparatedAndRespectTolerance() {
        val saphFacet = sampleRec(
            "saph_oval_8x6", "blue_sapphire", "Blue Sapphire", "Corundum", "Oval", "Oval Faceted",
            CuttingType.Faceted, 8.0, 6.0, 4.00, "Oval", 60.0,
            obs = listOf(
                CalibratedWeightObservation(1.55, "gemselect_2026", "PublishedCommercial", null, null),
                CalibratedWeightObservation(1.65, "gggems_2025", "PublishedCommercial", null, null),
            ),
            conflict = true,
        )
        val saphCab = sampleRec(
            "saph_cab_8x6", "blue_sapphire", "Blue Sapphire", "Corundum", "Oval", "Oval Cabochon",
            CuttingType.Cabochon, 8.0, 6.0, 4.00, "OvalCab", 50.0,
        )

        assertTrue(matchesCalibratedQuery(saphCab, parseNaturalCalibratedQuery("oval sapphire cabochon 8x6")))
        assertFalse(matchesCalibratedQuery(saphFacet, parseNaturalCalibratedQuery("oval sapphire cabochon 8x6")))
        assertTrue(matchesCalibratedQuery(saphFacet, parseNaturalCalibratedQuery("sapphire oval 8.1x6.1"), toleranceMm = 0.2))
        assertFalse(matchesCalibratedQuery(saphFacet, parseNaturalCalibratedQuery("sapphire oval 8.1x6.1"), toleranceMm = 0.0))

        // Published conflict range preserved without silent averaging
        assertEquals(1.55 to 1.65, saphFacet.publishedRange())
        assertTrue(saphFacet.conflictFlag)
    }

    @Test fun scientificCalculationUsesSharedEngineAndWithholdsUnverifiedCuts() {
        val rubyOval = sampleRec(
            "ruby_8x6", "ruby", "Ruby", "Corundum", "Oval", "Oval Faceted",
            CuttingType.Faceted, 8.0, 6.0, 4.00, "Oval", 60.0,
        )
        val emOval = sampleRec(
            "em_8x6", "emerald", "Emerald", "Beryl", "Oval", "Oval Faceted",
            CuttingType.Faceted, 8.0, 6.0, 2.72, "Oval", 60.0,
        )
        val diamondRound = sampleRec(
            "dia_65", "diamond", "Diamond", "Diamond", "Round", "Round Brilliant",
            CuttingType.Faceted, 6.5, 6.5, 3.52, "DiamondRound", 60.0,
        )
        val emeraldMarquise = sampleRec(
            "em_mq", "emerald", "Emerald", "Beryl", "Marquise", "Marquise Faceted",
            CuttingType.Faceted, 8.0, 4.0, 2.72, null, null,
        )

        val rubyEst = computeCalibratedEstimate(rubyOval)
        val emEst = computeCalibratedEstimate(emOval)
        val diaEst = computeCalibratedEstimate(diamondRound)
        val mqEst = computeCalibratedEstimate(emeraldMarquise)

        assertNotNull(rubyEst)
        assertNotNull(emEst)
        assertNotNull(diaEst)
        assertNull(mqEst) // Unverified cut MUST withhold fabricated weight!

        // Ruby (SG 4.00) must weigh proportionally more than Emerald (SG 2.72) at identical 8x6x3.6 mm
        assertEquals(rubyEst!!.carats / emEst!!.carats, 4.00 / 2.72, 1e-6)
        // 6.5 mm round diamond at 60% depth (3.9 mm) -> 6.5^2 * 3.9 * 0.0061 = 1.005 ct (NO double SG!)
        assertEquals(6.5 * 6.5 * 3.9 * 0.0061, diaEst!!.carats, 1e-6)
    }

    @Test fun gemstoneComparisonSeparatesPublishedCommercialAndCalculatedMethods() {
        val gems = listOf(
            CalibratedGemstoneEntry("ruby", "Ruby", "Corundum", "Ruby", "Natural", 4.00, 4.00, emptyList()),
            CalibratedGemstoneEntry("emerald", "Emerald", "Beryl", "Emerald", "Natural", 2.72, 2.72, emptyList()),
            CalibratedGemstoneEntry("spinel", "Spinel", "Spinel", "", "Natural", 3.60, 3.60, emptyList()),
        )
        val recs = listOf(
            sampleRec(
                "r1", "ruby", "Ruby", "Corundum", "Oval", "Oval Faceted", CuttingType.Faceted, 8.0, 6.0, 4.00, "Oval", 60.0,
                obs = listOf(
                    CalibratedWeightObservation(1.55, "gemselect_2026", "PublishedCommercial", null, null),
                    CalibratedWeightObservation(1.65, "gggems_2025", "PublishedCommercial", null, null),
                ),
                conflict = true,
            ),
            sampleRec(
                "e1", "emerald", "Emerald", "Beryl", "Oval", "Oval Faceted", CuttingType.Faceted, 8.0, 6.0, 2.72, "Oval", 60.0,
                obs = listOf(CalibratedWeightObservation(1.13, "gggems_2025", "PublishedCommercial", null, null)),
            ),
        )
        val cat = CalibratedCatalogData(1, "2026-12-06", sampleSources, gems, recs)
        val rows = compareGemstonesAtGeometry(cat, listOf("ruby", "spinel", "emerald"), "Oval", CuttingType.Faceted, 8.0, 6.0, EstimatorCut.Oval, 60.0)
        assertEquals(3, rows.size)
        // Ruby has conflict range 1.55..1.65; Spinel has NO published commercial row but HAS valid calculated estimate
        assertEquals(1.55, rows[0].publishedMin)
        assertEquals(1.65, rows[0].publishedMax)
        assertTrue(rows[0].conflictFlag)
        assertNull(rows[1].publishedMin)
        assertNotNull(rows[1].calculated)
        // Calculated weights strictly follow SG order: Ruby (4.00) > Spinel (3.60) > Emerald (2.72)
        assertTrue(rows[0].calculated!!.carats > rows[1].calculated!!.carats)
        assertTrue(rows[1].calculated!!.carats > rows[2].calculated!!.carats)
    }

    @Test fun sourceReferenceDetailPreservesCompleteInternalProvenanceFields() {
        val src = sampleSources.getValue("nafco_2026")
        val detail = src.toReferenceDetail("0.09 ct")
        assertEquals("NAFCO Gems Size Chart", detail.title)
        assertEquals("NAFCO Gems", detail.authorOrInstitution)
        assertEquals("2026", detail.year)
        assertEquals("nafco_2026", detail.sourceId)
        assertEquals("https://www.nafcogems.com/tools/size-chart", detail.sourceUrl)
        assertEquals("Factual summary", detail.licensingInfo)
        assertEquals("Cut depth varies", detail.limitations)
    }
}
