package com.roshanravan.mineralatlas.color

import com.roshanravan.mineralatlas.*
import com.roshanravan.mineralatlas.visualizer.GemColorFeatureGateConfig
import org.junit.Assert.*
import org.junit.Test

/**
 * Comprehensive v1.7.0 GemColor Integration Unit Test Suite covering:
 * - WP-03 FancyDiamondEngine perceptual CIELAB/OKLCH/ΔE00 & grammar preservation
 * - WP-05 ReviewedExportEngine C04/C06 structured color scalars & v3 encrypted backup round-trip
 * - WP-06 Feature & Dataset licensing gates (VAL-01, VAL-02, DEC-06)
 * - WP-07 ColoredStoneValuationEngine CheckedMoneyMath, ISO 4217 currencies, Gregorian dates & staleness
 * - Optional ASTM D1535 OpalLab N1-N9 neutral luminance monotonicity
 */
class V170GemColorIntegrationTest {

    @Test
    fun testFeatureAndLicensingGatesRemainEnforced() {
        assertFalse("VAL-01 RIT Munsell must remain disabled until cleared", GemColorFeatureGateConfig.RIT_MUNSELL_TABLE_CLEARED)
        assertFalse("VAL-02 CIE CC BY-SA 4.0 must remain disabled until cleared", GemColorFeatureGateConfig.CIE_CC_BY_SA_DATASET_CLEARED)
        assertFalse("DEC-06 WP-08 PhotoColorAnalyzer must remain disabled in production", GemColorFeatureGateConfig.PHOTO_COLOR_ANALYZER_PRODUCTION_ENABLED)
    }

    @Test
    fun testOpalAstmD1535NeutralGrayscaleMonotonic() {
        var prevY = -1.0
        for (i in 1..9) {
            val tone = "N$i"
            val y = OpalLabEngine.neutralToneLuminanceY(tone)!!
            val hex = OpalLabEngine.neutralToneHex(tone)
            assertTrue("N$i luminance $y must strictly increase over $prevY", y > prevY)
            assertEquals("Opaque ARGB alpha expected", 0xFFL, (hex ushr 24) and 0xFFL)
            prevY = y
        }
    }

    @Test
    fun testFancyDiamondPerceptualComparisonAndRedGrammarPreserved() {
        val ds = FancyDiamondEngine.buildPublicCoreDataset()
        val cmp = FancyDiamondEngine.compareFancyColors(
            ds,
            ColorComparisonSpecimen("Stone A", "Fancy Vivid", null, "Yellow"),
            ColorComparisonSpecimen("Stone B", "Fancy Deep", null, "Blue"),
        )
        assertNotNull(cmp.leftPerceptual)
        assertNotNull(cmp.rightPerceptual)
        assertNotNull(cmp.perceptualDelta)
        assertTrue("Distinct hues must produce substantial ΔE00", cmp.perceptualDelta!!.deltaE2000 > 20.0)
        assertEquals(ColorDataBasis.EDUCATIONAL_SIMULATION, cmp.leftPerceptual!!.basis)

        // Ensure pure Red remains restricted to 'Fancy Red'
        val redCheck = FancyDiamondEngine.buildGiaColorDescription(ds, "Fancy Vivid", null, "Red")
        assertFalse("Pure Red must reject non-Fancy grade", redCheck.isValidForHue)
    }

    @Test
    fun testColoredStoneValuationCheckedMoneyMathAndStaleness() {
        val bracket = ValuationBracketInput(
            id = "csb_test_1",
            sourceName = "Private Dealer Sheet",
            licenseScope = "user_private",
            marketLevel = "wholesale",
            speciesVariety = "Blue Sapphire",
            sizingMode = "carat_range",
            caratMin = 1.0,
            caratMax = 2.99,
            qualityTier = "Fine",
            baselineTreatment = "N",
            priceUnit = "per_carat",
            priceLowMinor = 200_000L,  // $2,000.00 / ct
            priceMidMinor = 250_000L,  // $2,500.00 / ct
            priceHighMinor = 300_000L, // $3,000.00 / ct
            currency = "USD",
            currencyMinorDigits = 2,
            effectiveDate = "2026-01-15",
            expiresAt = "2026-06-30",
        )
        val ruleHeat = AdjustmentRuleInput(
            id = "var_heat",
            sourceName = "Internal Schedule",
            factorType = "enhancement",
            factorKey = "H (Heated)",
            multiplierMinBp = 6000, // 0.60x
            multiplierMaxBp = 7000, // 0.70x
            effectiveDate = "2026-01-15",
            expiresAt = "2026-12-31",
        )
        val fresh = ColoredStoneValuationEngine.calculateValuation(
            bracket = bracket,
            rules = listOf(ruleHeat),
            asOfDateIso = "2026-03-01",
            weightCarats = 2.0,
        )
        assertFalse(fresh.isStale)
        assertEquals(400_000L, fresh.baseLowMinor)
        assertEquals(500_000L, fresh.baseMidMinor)
        assertEquals(600_000L, fresh.baseHighMinor)
        assertEquals(240_000L, fresh.adjustedLowMinor)  // 400,000 * 0.60
        assertEquals(325_000L, fresh.adjustedMidMinor)  // 500,000 * 0.65
        assertEquals(420_000L, fresh.adjustedHighMinor) // 600,000 * 0.70
        assertTrue(fresh.auditSnapshotJson.contains("\"bracket_id\":\"csb_test_1\""))

        // Premium adjustment > 10,000 bp (e.g., 2.50x unheated origin premium = 25,000 bp)
        val rulePremium = AdjustmentRuleInput("var_prem", "Schedule", "origin", "Unheated Classic", 20_000, 25_000, "2026-01-15")
        val premRes = ColoredStoneValuationEngine.calculateValuation(bracket, listOf(rulePremium), "2026-03-01", weightCarats = 1.0)
        assertEquals(400_000L, premRes.adjustedLowMinor)
        assertEquals(750_000L, premRes.adjustedHighMinor)

        // Stale quote detection after expiry
        val stale = ColoredStoneValuationEngine.calculateValuation(
            bracket = bracket,
            rules = listOf(ruleHeat),
            asOfDateIso = "2026-07-01",
            weightCarats = 2.0,
        )
        assertTrue(stale.isStale)
        assertNotNull(stale.stalenessNote)

        // Zero-decimal JPY calibrated_mm per-piece bracket
        val jpyBracket = ValuationBracketInput(
            id = "csb_jpy",
            sourceName = "Tokyo Parcel Sheet",
            licenseScope = "user_private",
            marketLevel = "wholesale",
            speciesVariety = "Spinel",
            sizingMode = "calibrated_mm",
            calibratedMmSpec = "6x4 mm Oval",
            qualityTier = "Commercial",
            baselineTreatment = "N",
            priceUnit = "per_piece",
            priceLowMinor = 15_000L,
            priceMidMinor = 18_000L,
            priceHighMinor = 22_000L,
            currency = "JPY",
            currencyMinorDigits = 0,
            effectiveDate = "2024-02-29", // valid leap day
        )
        val jpyRes = ColoredStoneValuationEngine.calculateValuation(jpyBracket, emptyList(), "2026-03-01", quantityPieces = 3)
        assertEquals(45_000L, jpyRes.adjustedLowMinor)
        assertEquals("JPY 45000", ColoredStoneValuationEngine.formatMinor(jpyRes.adjustedLowMinor, "JPY", 0))
    }

    @Test
    fun testColoredStoneValuationNegativeValidationGuards() {
        val badCurrency = ValuationBracketInput(
            id = "b1", sourceName = "S", licenseScope = "user_private", marketLevel = "wholesale",
            speciesVariety = "Ruby", sizingMode = "carat_range", caratMin = 1.0, caratMax = 2.0,
            qualityTier = "Fine", baselineTreatment = "N", priceUnit = "per_carat",
            priceLowMinor = 100L, priceHighMinor = 200L, currency = "ZZZ", effectiveDate = "2026-02-28",
        )
        assertTrue(ColoredStoneValuationEngine.validateBracket(badCurrency).any { it.contains("ISO 4217") })

        val badDate = badCurrency.copy(currency = "USD", effectiveDate = "2026-02-31")
        assertTrue(ColoredStoneValuationEngine.validateBracket(badDate).any { it.contains("Gregorian") })

        val badSizing = badCurrency.copy(currency = "USD", calibratedMmSpec = "7x5 mm")
        assertTrue(ColoredStoneValuationEngine.validateBracket(badSizing).any { it.contains("calibrated_mm_spec") })

        val badBand = badCurrency.copy(currency = "USD", priceLowMinor = 500L, priceHighMinor = 200L)
        assertTrue(ColoredStoneValuationEngine.validateBracket(badBand).any { it.contains("High price") })

        val badRule = AdjustmentRuleInput("r1", "S", "enhancement", "H", 400, 10000, "2026-01-01")
        assertTrue(ColoredStoneValuationEngine.validateRule(badRule).any { it.contains("multiplier_min_bp") })
    }

    @Test
    fun testReviewedExportC04StructuredColorAndEncryptedV3BackupRoundTrip() {
        val dossier = ExaminationDossier(
            id = "item_v170_1",
            itemTitle = "2.15 ct Burmese Ruby Ring",
            objectCategory = "Ring",
            generalNotes = "SECRET_UNREVIEWED_INTERNAL_NOTE",
            worksheet = ExamWorksheetInputs(currencyCode = "USD", worksheetNotes = "SECRET_COST_NOTE"),
        )
        val exp = ReviewedExportEngine.buildExport(
            dossier = dossier,
            selection = ReviewedExportSelection(profile = ProfessionalValidation.ExportProfile.ClientExamination),
            structuredColorSummary = "slpR 5/6 (slightly purplish Red, Medium, Vivid) · Illuminant: D65 (N6)",
            structuredColorBasis = "observed / visual_controlled (visual_graded)",
            extraRawFields = mapOf("colored_stone_valuation_bracket" to "LEAK_TEST"),
        )
        assertTrue(exp.renderedText.contains("slpR 5/6"))
        assertFalse("Unreviewed note must NEVER leak into Client export", exp.renderedText.contains("SECRET_UNREVIEWED_INTERNAL_NOTE"))
        assertFalse("Unallowed bracket key must NEVER leak into Client export", exp.renderedText.contains("LEAK_TEST"))

        // PBKDF2 + AES-256-GCM encrypted backup round-trip preserving BOTH dossiers and v3 color/valuation JSON
        val v3Sample = """{"schema_version":3,"color_grading_assessments":[{"id":"cga_1","item_id":"item_v170_1"}],"colored_stone_valuation_brackets":[]}"""
        val pass = "MineralAtlas-v170-TestPass!".toCharArray()
        val enc = ReviewedExportEngine.createProtectedEncryptedBackupJson(listOf(dossier), pass, v3Sample)
        assertFalse("Ciphertext must not expose plaintext", enc.contains("Burmese Ruby") || enc.contains("cga_1"))
        val (restoredDossiers, restoredV3) = ReviewedExportEngine.decryptProtectedBackupWithV3(enc, pass)
        assertEquals(1, restoredDossiers.size)
        assertEquals("item_v170_1", restoredDossiers.first().id)
        assertEquals(v3Sample, restoredV3)
    }

    @Test
    fun testV170ToolsDiscoverableInUniversalSearch() {
        assertEquals("ref.color_lab", UniversalSearchEngine.searchFeatures("ciede2000 munsell n6", true).first().feature.id)
        assertEquals("lab.dealer_workbench", UniversalSearchEngine.searchFeatures("colored stone valuation ledger", true).first().feature.id)
        assertEquals("lab.examination_workbench", UniversalSearchEngine.searchFeatures("structured color grading sheet", true).first().feature.id)
        assertEquals("lab.opal_lab", UniversalSearchEngine.searchFeatures("astm d1535 opal", true).first().feature.id)
    }
}
