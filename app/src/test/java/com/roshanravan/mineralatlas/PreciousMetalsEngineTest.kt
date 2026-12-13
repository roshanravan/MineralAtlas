package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreciousMetalsEngineTest {

    private val sampleDataset = PreciousMetalsDataset(
        schema = "mineralatlas.precious_metals_lab.v1",
        generatedUtc = "2026-12-07T00:00:00Z",
        faradayConstant = PreciousMetalsEngine.FARADAY_C_PER_MOL,
        troyOunceGrams = PreciousMetalsEngine.TROY_OZ_GRAMS,
        sources = emptyList(),
        alloys = listOf(
            AlloyProfile("au18", "18K Yellow Gold", "Gold", 18.0, 750.0, 15.58, "905-950 C", "130 HV", "75 Au", "Yellow", "Benchmark", "Low", "XRF"),
            AlloyProfile("pt950", "Platinum 950 Ru", "Platinum", 0.0, 950.0, 20.70, "1780 C", "135 HV", "95 Pt 5 Ru", "White", "Strong", "None", "XRF"),
        ),
        finenessSystems = emptyList(),
        purityStamps = emptyList(),
        testingMethods = emptyList(),
        platingElements = emptyList(),
        wireGauges = listOf(WireGaugeEntry(18, 1.024, 1.219), WireGaugeEntry(20, 0.812, 0.914)),
        ringSizes = listOf(RingSizeSpec("7", "N½", "54.4", "14", 17.35, 54.51)),
        calculators = emptyList(),
    )

    @Test
    fun preciousMetalCalculators1To15ValidateExactMath() {
        // #1 Value: 31.1034768 g @ 1000 permille @ $2000/ozt == $2000.00
        val v = PreciousMetalsEngine.calcMetalValue(31.1034768, 1000.0, 2000.0, "USD")!!
        assertTrue(v.primaryHeadline.contains("2000.00"))

        // #2 Karat/Fineness/Zolotnik/Loth
        val k18 = PreciousMetalsEngine.calcKaratFineness(18.0, "Karat")!!
        assertTrue(k18.primaryHeadline.contains("750.0"))
        val z56 = PreciousMetalsEngine.calcKaratFineness(56.0, "Zolotnik")!!
        assertTrue(z56.primaryHeadline.contains("583.3"))
        val l13 = PreciousMetalsEngine.calcKaratFineness(13.0, "Loth")!!
        assertTrue(l13.primaryHeadline.contains("812.5"))

        // #3 Pure content & #4 Alloy prep
        assertNotNull(PreciousMetalsEngine.calcPureContent(10.0, 750.0))
        assertNotNull(PreciousMetalsEngine.calcAlloyPreparation(20.0, 750.0, 50.0))

        // #5 Dilution & #6 Enrichment round-trip
        val dil = PreciousMetalsEngine.calcAlloyDilution(10.0, 1000.0, 750.0)!!
        assertTrue(dil.primaryHeadline.contains("3.333"))
        val enr = PreciousMetalsEngine.calcAlloyEnrichment(10.0, 585.0, 750.0, 999.9)!!
        assertTrue(enr.primaryHeadline.contains("6.603"))
        assertNull(PreciousMetalsEngine.calcAlloyDilution(10.0, 585.0, 750.0)) // invalid direction

        // #7 Mixed karat, #8 Weight convert, #9 Density, #10 Replacement
        val mix = PreciousMetalsEngine.calcMixedKarat(listOf(10.0 to 750.0, 10.0 to 585.0))!!
        assertTrue(mix.primaryHeadline.contains("667.50"))
        val wt = PreciousMetalsEngine.calcMetalWeightConvert(1.0, "ozt")!!
        assertTrue(wt.primaryHeadline.contains("31.1035"))
        val den = PreciousMetalsEngine.calcMetalDensity(listOf(Triple("Au", 75.0, 19.32), Triple("Ag", 12.5, 10.49), Triple("Cu", 12.5, 8.96)))!!
        assertTrue(den.primaryHeadline.contains("15.4"))
        val rep = PreciousMetalsEngine.calcMetalReplacement(5.0, 15.58, 20.70)!!
        assertTrue(rep.primaryHeadline.contains("6.643"))

        // #11 Scrap, #12 Refining, #13 Net Weight, #14 Offer, #15 Solder
        assertNotNull(PreciousMetalsEngine.calcScrapParcel(listOf(10.0 to 750.0, 5.0 to 585.0), 2650.0))
        assertNotNull(PreciousMetalsEngine.calcRefiningReturn(10.0, 750.0, 2650.0, 98.0, 25.0))
        val net = PreciousMetalsEngine.calcNetMetalWeight(10.0, 5.0, 0.5)!!
        assertTrue(net.primaryHeadline.contains("8.500"))
        assertNotNull(PreciousMetalsEngine.calcPurchaseOffer(10.0, 750.0, 2650.0, 20.0))
        assertNotNull(PreciousMetalsEngine.calcSolderComposition(18.0, "Medium", 5.0))
    }

    @Test
    fun braceletNecklaceEarringRingCalculators16To43Validate() {
        // #16..#22 Bracelets & Bangles (including PearlEngine delegation)
        assertNotNull(PreciousMetalsEngine.calcBraceletSize(165.0, "Comfort"))
        assertNotNull(PreciousMetalsEngine.calcBangleSize(62.0, 52.0, true))
        val hollow = PreciousMetalsEngine.calcBangleWeight(62.0, 52.0, 5.0, 3.0, 0.5, "Flat", 15.58)!!
        val solid = PreciousMetalsEngine.calcBangleWeight(62.0, 52.0, 5.0, 3.0, 0.0, "Flat", 15.58)!!
        assertTrue(hollow.primaryHeadline.contains("Hollow"))
        assertTrue(solid.primaryHeadline.contains("Solid"))
        assertNotNull(PreciousMetalsEngine.calcTennisBracelet(177.8, 10.0, 3.0, 0.8, 0.10))
        assertNotNull(PreciousMetalsEngine.calcLinkBracelet(177.8, 10.0, 8.0, 0.6, 1.2))
        assertNotNull(PreciousMetalsEngine.calcBraceletResize(177.8, 190.5, 6.5, 0.5))
        assertNotNull(PreciousMetalsEngine.calcBeadedBracelet(177.8, 8.0, 0.3, 10.0, 2.65))

        // #23..#30 Necklaces & Chains (including PearlEngine delegation)
        assertTrue(PreciousMetalsEngine.calcNecklaceLength(18.0, "in")!!.primaryHeadline.contains("Princess"))
        assertNotNull(PreciousMetalsEngine.calcChainWeight(45.0, 0.35, 13.07, 15.58, 1.0))
        assertNotNull(PreciousMetalsEngine.calcChainLengthWeight(45.0, 15.0, 60.0, true))
        assertNotNull(PreciousMetalsEngine.calcDiamondRiviere(406.4, 12.0, 4.0, 2.5, 0.8, true))
        assertNotNull(PreciousMetalsEngine.calcGraduatedLayout(35, 5.0, 2.5, 0.6, 3.52))
        assertNotNull(PreciousMetalsEngine.calcBeadStrand(457.2, 8.0, 6.0, true, 0.4, 12.0, 2.72))
        assertNotNull(PreciousMetalsEngine.calcMultiStrand(457.2, 2, 25.4, 7.5, 0.4, 14.0, 2.72))
        assertNotNull(PreciousMetalsEngine.calcNecklaceResize(457.2, 508.0, 18.0, 6.0))

        // #31..#35 Earrings (including zero-score matching)
        assertNotNull(PreciousMetalsEngine.calcDiamondStud(1.0, true))
        assertNotNull(PreciousMetalsEngine.calcHoopWeight(25.0, 2.5, 0.4, 330.0, 15.58))
        assertNotNull(PreciousMetalsEngine.calcInsideOutHoop(25.0, 2.8, 2.0, 0.5, 0.03))
        assertNotNull(PreciousMetalsEngine.calcEarringPair(2.4, 0.5))
        val matchOk = PreciousMetalsEngine.calcEarringMatching(6.50, 6.48, 3.98, 1.01, 6.54, 6.50, 4.02, 1.03)!!
        assertTrue(matchOk.primaryHeadline.contains("Within User Tolerances"))
        val matchFail = PreciousMetalsEngine.calcEarringMatching(6.50, 6.48, 3.98, 1.01, 7.10, 6.50, 4.02, 1.25)!!
        assertTrue(matchFail.primaryHeadline.contains("Exceed"))

        // #36..#43 Rings & Settings
        assertNotNull(PreciousMetalsEngine.calcRingBandWeight(17.35, 4.0, 1.8, "Comfort-Fit / Court", 20.70))
        assertNotNull(PreciousMetalsEngine.calcRingResize(17.35, 18.19, 3.0, 1.8, 15.58))
        assertNotNull(PreciousMetalsEngine.calcEternityBand(17.35, 1.8, 2.5, 0.35, 0.06))
        assertNotNull(PreciousMetalsEngine.calcHalfEternity(17.35, 1.8, 180.0, 2.5, 0.35, 0.06))
        assertNotNull(PreciousMetalsEngine.calcHaloStones("Oval", 8.0, 6.0, 0.3, 1.3, 0.25, 0.01))
        assertNotNull(PreciousMetalsEngine.calcPaveStones(18.0, 4.0, 1.3, 0.25, 0.01))
        assertNotNull(PreciousMetalsEngine.calcChannelSetting(22.0, 2.5, 0.1, 0.10))
        val bez = PreciousMetalsEngine.calcBezelMetal(6.0, 6.0, false, 2.5, 0.8, 15.58)!!
        assertTrue(bez.primaryHeadline.contains("21.36")) // pi * (6.0 + 0.8) = 21.3628 mm
    }

    @Test
    fun manufacturingAndPlatingCalculators44To60ValidateFaradayAndPricing() {
        // #44..#54 Manufacturing
        assertNotNull(PreciousMetalsEngine.calcWireWeight("Round", 1.5, 1.5, 100.0, 15.58))
        val awg18 = PreciousMetalsEngine.calcWireGauge(sampleDataset, 18.0, "AWG")!!
        assertTrue(awg18.primaryHeadline.contains("1.024"))
        assertNotNull(PreciousMetalsEngine.calcSheetWeight(50.0, 20.0, 1.0, 15.58))
        assertNotNull(PreciousMetalsEngine.calcTubeWeight(4.0, 0.5, 100.0, 15.58))
        assertNotNull(PreciousMetalsEngine.calcWaxToMetal(1.2, 0.98, 15.58, 8.0))
        assertNotNull(PreciousMetalsEngine.calcCastingShrinkage(17.35, 2.5))
        assertNotNull(PreciousMetalsEngine.calcCastingYield(35.0, 18.5, 15.8))
        assertNotNull(PreciousMetalsEngine.calcMetalVolume(15.58, 15.58, true))
        assertNotNull(PreciousMetalsEngine.calcJumpRing(5.0, 1.2, 50, 15.58))
        assertNotNull(PreciousMetalsEngine.calcMaterialCost(6.5, 68.0, 8.0, 320.0, 25.0, 3.5, 65.0, 40.0))
        val pricing = PreciousMetalsEngine.calcJewelryPricing(100.0, 2.0, 1.0)!!
        assertTrue(pricing.metrics.first().second.contains("Markup 100.0%"))
        assertTrue(pricing.metrics.first().second.contains("Gross Margin 50.0%"))

        // #55..#60 Plating & Faraday's Law
        val thick = PreciousMetalsEngine.calcCoatingThickness(2.5, "µm")!!
        assertTrue(thick.primaryHeadline.contains("98.43")) // 2.5 um = 98.425 uin (Vermeil)
        assertNotNull(PreciousMetalsEngine.calcPlatingQuantity(10.0, 0.5, 12.41))
        assertNotNull(PreciousMetalsEngine.calcSurfaceArea("Ring Band (ID, W, T)", 17.35, 4.0, 1.8, 1.2))
        assertNotNull(PreciousMetalsEngine.calcPlatingMaterialCost(10.0, 0.5, 12.41, 210.0, 15.0))
        assertNotNull(PreciousMetalsEngine.calcCurrentDensity(10.0, 0.5, true))
        // Faraday: 10 cm2 * 0.5 um * 12.41 g/cm3 = 0.006205 g Rh; t = (0.006205*3*96485.33212)/(102.9055*0.5*0.80) = 43.63 s
        val faraday = PreciousMetalsEngine.calcDepositionTime(10.0, 0.5, 12.41, 102.9055, 3, 0.5, 80.0)!!
        assertTrue(faraday.primaryHeadline.contains("43.6 s"))
    }

    @Test
    fun universalToolFinderRoutesMasterPlanQueries() {
        assertTrue("Expected at least 64 registered features", FeatureRegistry.allFeatures.size >= 64)
        assertEquals("lab.precious_metals", UniversalSearchEngine.searchFeatures("How much is my 18K gold worth?", false).first().feature.id)
        assertEquals("lab.precious_metals", UniversalSearchEngine.searchFeatures("Convert 18K gold to 14K", false).first().feature.id)
        assertEquals("lab.rings_settings", UniversalSearchEngine.searchFeatures("Calculate the weight of a platinum ring", false).first().feature.id)
        assertEquals("lab.rings_settings", UniversalSearchEngine.searchFeatures("How many diamonds fit an eternity band?", false).first().feature.id)
        assertEquals("lab.bracelets_bangles", UniversalSearchEngine.searchFeatures("Estimate the weight of a hollow bangle", false).first().feature.id)
        assertEquals("lab.bracelets_bangles", UniversalSearchEngine.searchFeatures("Calculate a tennis bracelet's total carat weight", false).first().feature.id)
        assertEquals("lab.necklaces_chains", UniversalSearchEngine.searchFeatures("How many beads fit an 18-inch necklace?", false).first().feature.id)
        assertEquals("lab.plating_surface", UniversalSearchEngine.searchFeatures("Calculate rhodium coating thickness", false).first().feature.id)
        assertEquals("lab.manufacturing_bench", UniversalSearchEngine.searchFeatures("Calculate wax-to-gold casting weight", false).first().feature.id)
    }
}
