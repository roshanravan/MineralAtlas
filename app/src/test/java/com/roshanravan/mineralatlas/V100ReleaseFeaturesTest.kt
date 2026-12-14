package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Comprehensive JVM verification suite for MineralAtlas v1.0.0 (Build 46) features:
 * - MA-001: Inclusion Plotter verified defaults (Round Brilliant None Culet, Cushion Brilliant),
 *           multi-path pairing, VerifiedCuletSize & VerifiedTableBand, Combined vs Paired separation.
 * - MA-002: Precious Metal Market Price References (unit conversions, Kitco links, HTTPS validation, paste parsing).
 * - MA-003: Application Update Checker (SemVer ordering, anti-downgrade, private asset exclusion, SHA-256, schedule dedup).
 * - MA-004: Font Customization & Accessibility (capped relative scale, WCAG 2.1 contrast ratios).
 * - MA-006: Birthstone calendar date validation (reject April 31 / Feb 30, accept Feb 29).
 * - MA-008: Professional Diamond Price Calculator (all 8 Appendix A Section 21 acceptance cases,
 *           exact bracket boundaries, FL->IF mapping, missing grade fallback, CSV/JSON validation, 100x protection).
 */
class V100ReleaseFeaturesTest {

    // ── MA-001: Inclusion Plotter Defaults & Pairing ──────────────────────────

    private fun testCut(
        id: String,
        name: String,
        view: CutView,
        family: Outline,
        group: String,
        origFile: String,
        tablePct: Int? = null,
    ) = CutReference(
        id = id,
        name = name,
        family = family,
        group = group,
        style = CutStyle.Brilliant,
        aliases = emptyList(),
        illustrations = listOf(CutIllustration(view, "Technical", "Archive", "cuts/$id.webp", "cuts/$id.webp")),
        displayName = name,
        hasVector = true,
        originalFilename = origFile,
        tablePercent = tablePct,
    )

    @Test
    fun ma001FactoryDefaultsSelectNoneCuletRoundBrilliantAndCushionBrilliant() {
        val cuts = listOf(
            testCut(
                id = InclusionPlotterEngine.DIAMOND_DEFAULT_CROWN_ID,
                name = "Round Brilliant Crown (57% Table)",
                view = CutView.Crown,
                family = Outline.Round,
                group = "Round brilliant",
                origFile = "RdBrill/Crown/Rb57.wmf",
                tablePct = 57,
            ),
            testCut(
                id = InclusionPlotterEngine.DIAMOND_DEFAULT_PAVILION_ID,
                name = "Round Brilliant Pavilion (Pointed Culet)",
                view = CutView.Pavilion,
                family = Outline.Round,
                group = "Round brilliant",
                origFile = "RdBrill/Pavilion/RBpavP.wmf",
            ),
            testCut(
                id = "asset_large_culet_trap",
                name = "Round Brilliant Large Culet",
                view = CutView.Combined,
                family = Outline.Round,
                group = "Round brilliant",
                origFile = "RdBrill/Crn-Pav/Rb57L.wmf",
                tablePct = 57,
            ),
            testCut(
                id = InclusionPlotterEngine.COLORED_GEM_DEFAULT_CROWN_ID,
                name = "Cushion Brilliant Crown",
                view = CutView.Crown,
                family = Outline.Cushion,
                group = "Cushion brilliant",
                origFile = "Cushion/Crown/CushbrilCrn.wmf · CushMix/Crown/CushbrilCrn.wmf",
            ),
            testCut(
                id = InclusionPlotterEngine.COLORED_GEM_DEFAULT_PAVILION_ID,
                name = "Cushion Brilliant Pavilion",
                view = CutView.Pavilion,
                family = Outline.Cushion,
                group = "Cushion brilliant",
                origFile = "Cushion/Pavilion/CushbrilPav.wmf",
            ),
        )
        val audit = InclusionPlotterEngine.auditCutLibraryForPlotting(cuts)
        // Multi-path " · " splitting matches CushbrilCrn <-> CushbrilPav AND canonical RB 57% None-Culet pair!
        assertEquals(2, audit.verifiedPairs.size)

        val diamondDefault = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.Diamond, cuts)
        assertTrue(diamondDefault.isVerifiedPair)
        assertFalse(diamondDefault.isCombinedSingleArtwork)
        assertEquals(InclusionPlotterEngine.DIAMOND_DEFAULT_CROWN_ID, diamondDefault.crownCutId)
        assertEquals(InclusionPlotterEngine.DIAMOND_DEFAULT_PAVILION_ID, diamondDefault.pavilionCutId)
        assertFalse(diamondDefault.displayLabel.contains("Large Culet", ignoreCase = true))

        val coloredDefault = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.ColoredGemstone, cuts)
        assertTrue(coloredDefault.isVerifiedPair)
        assertEquals(InclusionPlotterEngine.COLORED_GEM_DEFAULT_CROWN_ID, coloredDefault.crownCutId)
        assertEquals(InclusionPlotterEngine.COLORED_GEM_DEFAULT_PAVILION_ID, coloredDefault.pavilionCutId)

        // Standard edition (empty archive) falls back cleanly to authorized Built-In vectors
        val stdDiamond = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.Diamond, emptyList())
        assertEquals(PlotTemplateSource.BuiltIn, stdDiamond.source)
        assertEquals("round_brilliant", stdDiamond.builtInId)
        val stdColored = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.ColoredGemstone, emptyList())
        assertEquals(PlotTemplateSource.BuiltIn, stdColored.source)
        assertEquals("cushion", stdColored.builtInId)
    }

    @Test
    fun ma001VerifiedCuletAndTableClassificationDistinguishesPointedFromLarge() {
        val pointed = testCut("p", "RB Pointed", CutView.Combined, Outline.Round, "Round brilliant", "RdBrill/Crn-Pav/Rb57P.wmf", 57)
        val large = testCut("l", "RB Large", CutView.Combined, Outline.Round, "Round brilliant", "RdBrill/Crn-Pav/Rb57L.wmf", 57)
        val small = testCut("s", "RB Small", CutView.Combined, Outline.Round, "Round brilliant", "RdBrill/Crn-Pav/Rb57S.wmf", 57)
        val medium = testCut("m", "RB Medium", CutView.Combined, Outline.Round, "Round brilliant", "RdBrill/Crn-Pav/Rb57M.wmf", 57)

        assertEquals(VerifiedCuletSize.NonePointed, InclusionPlotterEngine.verifiedCuletSize(pointed))
        assertEquals(VerifiedCuletSize.Large, InclusionPlotterEngine.verifiedCuletSize(large))
        assertEquals(VerifiedCuletSize.Small, InclusionPlotterEngine.verifiedCuletSize(small))
        assertEquals(VerifiedCuletSize.Medium, InclusionPlotterEngine.verifiedCuletSize(medium))
        assertEquals(VerifiedTableBand.Standard55To60, InclusionPlotterEngine.verifiedTableBand(pointed.tablePercent))
    }

    // ── MA-002: Precious Metal Market Price References ────────────────────────

    @Test
    fun ma002PreciousMetalUnitConversionsAndHttpsUrlValidation() {
        val usdPerOzt = 3110.34768
        assertEquals(100.0, PreciousMetalPriceEngine.perGramFromTroyOz(usdPerOzt)!!, 0.0001)
        assertEquals(155.517384, PreciousMetalPriceEngine.perDwtFromTroyOz(usdPerOzt)!!, 0.0001)
        assertEquals(6.479891, PreciousMetalPriceEngine.perGrainFromTroyOz(usdPerOzt)!!, 0.0001)
        assertEquals(100000.0, PreciousMetalPriceEngine.perKgFromTroyOz(usdPerOzt)!!, 0.01)

        // Round-trip gram -> troy oz
        assertEquals(usdPerOzt, PreciousMetalPriceEngine.troyOzFromPerGram(100.0)!!, 0.0001)

        // Paste sanitization
        assertEquals(2650.45, PreciousMetalPriceEngine.parsePastedPrice("USD $2,650.45 / oz")!!, 0.001)
        assertNull(PreciousMetalPriceEngine.parsePastedPrice("not a number"))

        // HTTPS-only custom URL guard
        assertNotNull(PreciousMetalPriceEngine.validateCustomHttpsUrl("https://www.kitco.com/charts/gold"))
        assertNull(PreciousMetalPriceEngine.validateCustomHttpsUrl("http://insecure.example.com"))
        assertNull(PreciousMetalPriceEngine.validateCustomHttpsUrl("javascript:alert(1)"))
        assertTrue(PreciousMetalKind.Gold.kitcoUrl.startsWith("https://www.kitco.com/"))
        assertTrue(PreciousMetalKind.Platinum.kitcoUrl.startsWith("https://www.kitco.com/"))
    }

    // ── MA-003: Application Update Checker ───────────────────────────────────

    @Test
    fun ma003SemVerComparisonExcludesPrivateAssetsAndBlocksDowngrades() {
        val v100 = SemanticVersion.parse("v1.0.0")!!
        val v100rc4 = SemanticVersion.parse("1.0.0-rc4")!!
        val v101 = SemanticVersion.parse("v1.0.1")!!
        val v095 = SemanticVersion.parse("0.9.5")!!

        assertTrue(v100 > v100rc4)
        assertTrue(v101 > v100)
        assertTrue(v100 > v095)

        val release = GitHubReleaseRecord(
            tagName = "v1.0.1",
            name = "MineralAtlas v1.0.1",
            htmlUrl = "https://github.com/roshanravan/MineralAtlas/releases/tag/v1.0.1",
            body = "Bug fixes.\nMineralAtlas-v1.0.1-standard.apk SHA-256: abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789\nMineralAtlas-v1.0.1-full.apk SHA-256: 1111222233334444555566667777888899990000aaaabbbbccccddddeeeeffff",
            isPrerelease = false,
            isDraft = false,
            publishedAt = "2026-12-20T00:00:00Z",
            assets = listOf(
                ReleaseAssetCandidate(
                    name = "MineralAtlas-v1.0.1-full.apk",
                    downloadUrl = "https://github.com/roshanravan/MineralAtlas/releases/download/v1.0.1/MineralAtlas-v1.0.1-full.apk",
                    sizeBytes = 183_000_000L,
                    updatedAt = "2026-12-20T00:00:00Z",
                ),
                ReleaseAssetCandidate(
                    name = "MineralAtlas-v1.0.1-standard.apk",
                    downloadUrl = "https://github.com/roshanravan/MineralAtlas/releases/download/v1.0.1/MineralAtlas-v1.0.1-standard.apk",
                    sizeBytes = 11_650_000L,
                    updatedAt = "2026-12-20T00:00:00Z",
                ),
            ),
        )

        // Permanent Single-Edition Policy (v1.0.1+): ALL channels resolve strictly to *-full.apk
        for (ch in listOf("full", "private", "standard", "community-beta")) {
            val fullEval = AppUpdateEngine.evaluateReleases(
                releases = listOf(release),
                installedVersionName = "1.0.0",
                installedBuildCode = 49,
                editionChannel = ch,
                includePrereleases = false,
                checkedAtUtc = "2026-12-20 01:00 UTC",
            )
            assertEquals(UpdateAvailabilityStatus.UpdateAvailable, fullEval.status)
            assertEquals("MineralAtlas-v1.0.1-full.apk", fullEval.compatibleAsset?.name)
            assertEquals("1111222233334444555566667777888899990000aaaabbbbccccddddeeeeffff", fullEval.expectedSha256)
            if (ch == "standard" || ch == "community-beta") {
                assertTrue(fullEval.signingCompatibilityNote.contains("unified", ignoreCase = true))
            }
        }

        // Never falls back to legacy *-standard.apk when a release omits *-full.apk
        val stdOnlyRelease = release.copy(assets = release.assets.filter { it.name.contains("standard") })
        for (ch in listOf("full", "standard")) {
            val missing = AppUpdateEngine.evaluateReleases(
                releases = listOf(stdOnlyRelease),
                installedVersionName = "1.0.0",
                installedBuildCode = 49,
                editionChannel = ch,
                includePrereleases = false,
                checkedAtUtc = "2026-12-20 01:00 UTC",
            )
            assertEquals(UpdateAvailabilityStatus.PrivateManualNotice, missing.status)
            assertNull(missing.compatibleAsset)
        }

        // Single-edition v1.0.1 release (only *-full.apk attached) works cleanly for both Full and legacy Standard installs
        val fullOnlyRelease = release.copy(assets = release.assets.filter { it.name.contains("full") })
        val stdToFull = AppUpdateEngine.evaluateReleases(
            releases = listOf(fullOnlyRelease),
            installedVersionName = "1.0.0",
            installedBuildCode = 49,
            editionChannel = "standard",
            includePrereleases = false,
            checkedAtUtc = "2026-12-20 01:00 UTC",
        )
        assertEquals(UpdateAvailabilityStatus.UpdateAvailable, stdToFull.status)
        assertEquals("MineralAtlas-v1.0.1-full.apk", stdToFull.compatibleAsset?.name)

        // Never offers downgrade
        val noDowngrade = AppUpdateEngine.evaluateReleases(
            releases = listOf(release),
            installedVersionName = "1.1.0",
            installedBuildCode = 52,
            editionChannel = "full",
            includePrereleases = false,
            checkedAtUtc = "2026-12-20 01:00 UTC",
        )
        assertEquals(UpdateAvailabilityStatus.UpToDate, noDowngrade.status)

        // Automatic schedule default OFF never runs automatically
        assertFalse(AppUpdateEngine.shouldRunAutomaticCheck(UpdateCheckFrequency.Off, 0L, 1_000_000_000L))
        assertTrue(AppUpdateEngine.shouldRunAutomaticCheck(UpdateCheckFrequency.Weekly, 0L, 1_000_000_000L))
        assertFalse(AppUpdateEngine.shouldRunAutomaticCheck(UpdateCheckFrequency.Weekly, 1_000_000_000L, 1_000_100_000L))
    }

    // ── MA-004: Font Customization & Accessibility ───────────────────────────

    @Test
    fun ma004FontScaleSafetyCapAndWcagContrastRatios() {
        // Caps runaway double-scaling to <= 2.0x total (param order: systemFontScale, userFontScale)
        assertEquals(1.5f, AccessibilityTypographyEngine.safeRelativeScale(1.0f, 1.5f), 0.001f)
        assertEquals(1.0f, AccessibilityTypographyEngine.safeRelativeScale(2.0f, 1.5f), 0.001f)
        assertTrue(AccessibilityTypographyEngine.safeRelativeScale(1.5f, 1.5f) * 1.5f <= 2.01f)

        // High contrast achieves WCAG AAA (>= 7:1) on both Light & Dark
        val lightHighContrast = AccessibilityTypographyEngine.contrastRatio(0xFF000000L, 0xFFFFFFFFL)
        assertTrue("Expected >= 7.0, got $lightHighContrast", lightHighContrast >= 7.0)
        val darkHighContrast = AccessibilityTypographyEngine.contrastRatio(0xFFFFFFFFL, 0xFF000000L)
        assertTrue("Expected >= 7.0, got $darkHighContrast", darkHighContrast >= 7.0)
    }

    // ── MA-006: Birthstone Impossible Calendar Date Validation ───────────────

    @Test
    fun ma006BirthstoneDateValidationRejectsApril31AndAllowsFeb29() {
        assertEquals(30, BirthstonesTraditionsEngine.maxDaysInMonth(4))
        assertEquals(29, BirthstonesTraditionsEngine.maxDaysInMonth(2))
        assertEquals(31, BirthstonesTraditionsEngine.maxDaysInMonth(1))

        assertNotNull(BirthstonesTraditionsEngine.validateMonthDay(4, 31))
        assertNotNull(BirthstonesTraditionsEngine.validateMonthDay(6, 31))
        assertNotNull(BirthstonesTraditionsEngine.validateMonthDay(2, 30))
        assertNotNull(BirthstonesTraditionsEngine.validateMonthDay(2, 31))
        assertNotNull(BirthstonesTraditionsEngine.validateMonthDay(1, 0))

        // Feb 29 MUST remain valid for leap-year birthdays (no year entered)
        assertNull(BirthstonesTraditionsEngine.validateMonthDay(2, 29))
        assertEquals("Pisces", BirthstonesTraditionsEngine.resolveZodiacSignName(2, 29))
        assertNull(BirthstonesTraditionsEngine.validateMonthDay(4, 30))
    }

    // ── MA-008: Professional Diamond Price Calculator (Full Appendix A §21) ──

    private fun bd(s: String): BigDecimal = BigDecimal(s)

    @Test
    fun ma008AllEightAppendixAAcceptanceTableCasesPassExactly() {
        // Case 1: 1.50 ct, Ref $10,000, Discount -25% -> Benchmark $15,000 | Net/ct $7,500 | Net Total $11,250
        val c1 = DiamondPriceEngine.calculateFromAdjustment(bd("1.50"), bd("10000"), bd("-25"))
        assertTrue(c1.valid)
        assertEquals(0, bd("15000.00").compareTo(c1.benchmarkTotal))
        assertEquals(0, bd("7500.00").compareTo(c1.netPerCt))
        assertEquals(0, bd("11250.00").compareTo(c1.netTotal))

        // Case 2: 2.00 ct, Ref $10,000, Premium +15% -> Benchmark $20,000 | Net/ct $11,500 | Net Total $23,000
        val c2 = DiamondPriceEngine.calculateFromAdjustment(bd("2.00"), bd("10000"), bd("15"))
        assertTrue(c2.valid)
        assertEquals(0, bd("20000.00").compareTo(c2.benchmarkTotal))
        assertEquals(0, bd("11500.00").compareTo(c2.netPerCt))
        assertEquals(0, bd("23000.00").compareTo(c2.netTotal))

        // Case 3: 1.50 ct, Ref $10,000, Net Total $12,000 -> Net/ct $8,000 | Discount -20%
        val c3 = DiamondPriceEngine.calculateFromNetTotal(bd("1.50"), bd("10000"), bd("12000"))
        assertTrue(c3.valid)
        assertEquals(0, bd("8000.00").compareTo(c3.netPerCt))
        assertEquals(0, bd("-20.00").compareTo(c3.adjustmentPct))

        // Case 4: 1.50 ct, Ref $10,000, Net/ct $6,500 -> Discount -35% | Net Total $9,750
        val c4 = DiamondPriceEngine.calculateFromNetPerCt(bd("1.50"), bd("10000"), bd("6500"))
        assertTrue(c4.valid)
        assertEquals(0, bd("-35.00").compareTo(c4.adjustmentPct))
        assertEquals(0, bd("9750.00").compareTo(c4.netTotal))

        // Case 5: 1.00 ct, Ref $8,000, Discount 0% -> Net/ct $8,000 | Net Total $8,000
        val c5 = DiamondPriceEngine.calculateFromAdjustment(bd("1.00"), bd("8000"), bd("0"))
        assertTrue(c5.valid)
        assertEquals(0, bd("8000.00").compareTo(c5.netPerCt))
        assertEquals(0, bd("8000.00").compareTo(c5.netTotal))

        // Case 6: 1.00 ct, Ref $8,000, Discount -100% -> Net/ct $0 | Net Total $0
        val c6 = DiamondPriceEngine.calculateFromAdjustment(bd("1.00"), bd("8000"), bd("-100"))
        assertTrue(c6.valid)
        assertEquals(0, BigDecimal.ZERO.compareTo(c6.netPerCt))
        assertEquals(0, BigDecimal.ZERO.compareTo(c6.netTotal))

        // Case 7: Weight 0 -> validation error
        val c7 = DiamondPriceEngine.calculateFromAdjustment(BigDecimal.ZERO, bd("8000"), bd("-10"))
        assertFalse(c7.valid)
        assertNotNull(c7.errorMessage)

        // Case 8: Discount -101% -> validation error
        val c8 = DiamondPriceEngine.calculateFromAdjustment(bd("1.00"), bd("8000"), bd("-101"))
        assertFalse(c8.valid)
        assertNotNull(c8.errorMessage)
    }

    @Test
    fun ma008ExactCaratBracketBoundariesNeverRoundUpAndParsersProtect100xUnits() {
        val demoRows = DiamondFictionalFixtures.buildFixtureEntries()
        assertTrue(demoRows.size >= 500)

        // Exact boundaries: 0.99 stays in 0.90-0.99, NEVER rounds up to 1.00-1.49!
        val r099 = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondBenchmarkShape.Round, bd("0.99"), "F", "VS1",
        )
        val r100 = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondBenchmarkShape.Round, bd("1.00"), "F", "VS1",
        )
        assertNotNull(r099.matchedEntry)
        assertNotNull(r100.matchedEntry)
        assertEquals("0.90–0.99 ct", r099.bracketLabel)
        assertEquals("1.00–1.49 ct", r100.bracketLabel)

        // 3-decimal carat 0.995 does NOT silently jump to 1.00
        val r0995 = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondBenchmarkShape.Round, bd("0.995"), "F", "VS1",
        )
        assertNull(r0995.matchedEntry)

        // Fancy shape (Cushion) maps cleanly to Pear benchmark while preserving actual shape
        assertEquals(DiamondBenchmarkShape.Pear, DiamondCalcShape.Cushion.defaultBenchmark)
        val cushionHit = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondCalcShape.Cushion.defaultBenchmark, bd("1.50"), "F", "VS1",
        )
        assertNotNull(cushionHit.matchedEntry)

        // Explicit FL -> IF optional mapping
        val flUnmapped = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondBenchmarkShape.Round, bd("1.50"), "F", "FL", mapFlToIf = false,
        )
        val flMapped = DiamondPriceEngine.lookupBenchmark(
            demoRows, DiamondBenchmarkShape.Round, bd("1.50"), "F", "FL", mapFlToIf = true,
        )
        assertNull(flUnmapped.matchedEntry)
        assertNotNull(flMapped.matchedEntry)
        assertTrue(flMapped.usedFlToIfMapping)

        // CSV parser rejects HTML responses & supports 100x unit confirmation
        val htmlErr = DiamondPriceListParser.inspectAndParseCsv(
            "<html><body>401 Unauthorized</body></html>", "t1", "CSV", "2026-12-12",
        )
        assertFalse(htmlErr.valid)
        assertTrue(htmlErr.errors.isNotEmpty())

        val hundredsCsv = "BR,IF,D,1.00,1.49,145,2026-12-01\nBR,VS1,F,1.50,1.99,100,2026-12-01\n"
        val parsedHundreds = DiamondPriceListParser.inspectAndParseCsv(
            hundredsCsv, "t2", "CSV", "2026-12-12", explicitScale = null,
        )
        assertTrue(parsedHundreds.valid)
        assertEquals(2, parsedHundreds.entries.size)
        assertEquals(PriceUnitScaleMode.PrintedHundreds, parsedHundreds.suggestedScale)
        assertTrue(parsedHundreds.needsUnitConfirmation)
        // Stored normalized to FULL USD/ct (100 * 100 = 10000)
        assertEquals(0, bd("10000.00").compareTo(parsedHundreds.entries[1].pricePerCarat))

        // Overlapping brackets rejected
        val overlapCsv = "BR,VS1,F,1.00,1.50,10000,2026-12-01\nBR,VS1,F,1.40,1.99,12000,2026-12-01\n"
        val overlapRes = DiamondPriceListParser.inspectAndParseCsv(
            overlapCsv, "t3", "CSV", "2026-12-12", explicitScale = PriceUnitScaleMode.FullDollars,
        )
        assertFalse(overlapRes.valid)
        assertTrue(overlapRes.errors.any { it.contains("Overlapping") })

        // Full-dollar electronic Rapaport CSV format validates cleanly with zero 100x drift
        val fullDollarCsv = "BR,VS1,F,1.50,1.99,10000.00,2026-12-01\nPS,VS1,F,1.50,1.99,8500.00,2026-12-01\n"
        val csvFullRes = DiamondPriceListParser.inspectAndParseCsv(fullDollarCsv, "r1", "Rapaport", "2026-12-12")
        assertTrue(csvFullRes.valid)
        assertFalse(csvFullRes.needsUnitConfirmation)
        assertEquals(2, csvFullRes.entries.size)
        assertEquals(0, bd("10000.00").compareTo(csvFullRes.entries.first().pricePerCarat))

        // Copy formats & required Rapaport attribution disclosure
        val c1 = DiamondPriceEngine.calculateFromAdjustment(bd("1.50"), bd("10000"), bd("-25"))
        val copyRes = DiamondPriceEngine.formatCopyText(
            DiamondCopyFormat.Detailed,
            DiamondCalcShape.Round,
            DiamondBenchmarkShape.Round,
            "F",
            "VS1",
            c1,
            sourceLabel = "Fictional Demo Fixture",
            publicationDate = DiamondFictionalFixtures.FIXTURE_DATE,
        )
        assertTrue(copyRes.contains("Fictional Demo"))
        assertTrue(copyRes.contains("1.50 ct"))
        assertTrue(DiamondPriceEngine.REQUIRED_PROVIDER_DISCLOSURE.contains("not affiliated"))
    }

    @Test
    fun v110TraditionalList5AndOptionalList10PricingConventionsWorkAcrossAllWeights() {
        val demoRows = DiamondFictionalFixtures.buildFixtureEntries()
        // 1. Default (enableList10 = false): ALL weights >= 6.00 ct use 5.00–5.99 ct (List 5) while using ACTUAL weight for total!
        for (w in listOf("5.50", "5.99", "6.00", "6.50", "8.00", "9.99", "10.00", "15.00", "25.00", "50.00", "100.00")) {
            val lk = DiamondPriceEngine.lookupBenchmark(
                entries = demoRows,
                benchmarkShape = DiamondBenchmarkShape.Round,
                weightCt = bd(w),
                colorGrade = "F",
                clarityGrade = "VVS1",
                enableList10 = false,
            )
            assertNotNull("List 5 must resolve for $w ct", lk.matchedEntry)
            assertEquals("5.00–5.99 ct", lk.bracketLabel)
            assertEquals(DiamondPricingConvention.TraditionalList5, lk.convention)
            assertFalse(lk.isList10Fallback)
            val calc = DiamondPriceEngine.calculateFromAdjustment(bd(w), lk.matchedEntry!!.pricePerCarat, bd("0"))
            assertTrue(calc.valid)
            assertEquals(0, bd(w).multiply(lk.matchedEntry!!.pricePerCarat).compareTo(calc.netTotal))
        }

        // 2. List 10 ON: 6.00–9.99 uses List 5; >= 10.00 uses List 10!
        val lk8 = DiamondPriceEngine.lookupBenchmark(demoRows, DiamondBenchmarkShape.Round, bd("8.00"), "F", "VVS1", enableList10 = true)
        assertEquals("5.00–5.99 ct", lk8.bracketLabel)
        assertEquals(DiamondPricingConvention.TraditionalList5, lk8.convention)

        for (w in listOf("10.00", "10.50", "15.00", "50.00", "100.00")) {
            val lk10 = DiamondPriceEngine.lookupBenchmark(demoRows, DiamondBenchmarkShape.Round, bd(w), "F", "VVS1", enableList10 = true)
            assertNotNull("List 10 must resolve for $w ct", lk10.matchedEntry)
            assertEquals("10.00–10.99 ct", lk10.bracketLabel)
            assertEquals(DiamondPricingConvention.List10, lk10.convention)
            assertFalse(lk10.isList10Fallback)
        }

        // 3. List 10 ON when List 10 unavailable for that spec -> transparent fallback to List 5!
        val noList10Rows = demoRows.filter { it.minimumCarat < bd("10.00") }
        val fallback = DiamondPriceEngine.lookupBenchmark(noList10Rows, DiamondBenchmarkShape.Pear, bd("12.50"), "F", "VS1", enableList10 = true)
        assertNotNull(fallback.matchedEntry)
        assertEquals("5.00–5.99 ct", fallback.bracketLabel)
        assertEquals(DiamondPricingConvention.List10FallbackToList5, fallback.convention)
        assertTrue(fallback.isList10Fallback)

        // 4. Markup vs Margin & Trading Profit math
        val markup = DiamondPriceEngine.calculateMarkup(
            weightCt = bd("2.00"),
            markupPct = bd("25"),
            basis = DiamondMarkupBasis.AdjustedPerCt,
            benchmarkPerCt = bd("10000"),
            adjustedPurchasePerCt = bd("8000"),
        )
        assertTrue(markup.valid)
        assertEquals(0, bd("10000.00").compareTo(markup.sellingPerCt))
        assertEquals(0, bd("20000.00").compareTo(markup.sellingTotal))
        assertEquals(0, bd("20.00").compareTo(markup.impliedMarginPct)) // 25% markup == 20% margin!

        val profit = DiamondPriceEngine.calculateTradeProfit(
            weightCt = bd("2.00"),
            benchmarkPerCt = bd("10000"),
            purchaseTotal = bd("15000"),
            sellingTotal = bd("20000"),
            additionalExpenses = bd("1000"),
        )
        assertTrue(profit.valid)
        assertEquals(0, bd("5000.00").compareTo(profit.grossProfit))
        assertEquals(0, bd("4000.00").compareTo(profit.netProfit))
        assertEquals(0, bd("25.00").compareTo(profit.grossMarginPct!!))
        assertEquals(0, bd("20.00").compareTo(profit.netMarginPct!!))
        assertEquals(0, bd("25.00").compareTo(profit.netMarkupPct!!)) // 4000 / 16000 = 25%

        // 5. Normalized CSV round-trip & carousel steps
        val csvOut = DiamondPriceListParser.formatNormalizedCsv(demoRows.take(5))
        val reParsed = DiamondPriceListParser.inspectAndParseCsv(csvOut, "rt", "Custom", "2026-12-14", PriceUnitScaleMode.FullDollars)
        assertTrue(reParsed.valid)
        assertEquals(5, reParsed.recordCount)
        assertEquals(200, DiamondPriceEngine.buildCarouselSteps(DiamondAdjustmentPrecision.OnePercent).size)
        assertEquals(399, DiamondPriceEngine.buildCarouselSteps(DiamondAdjustmentPrecision.HalfPercent).size)
        assertFalse(DiamondCalculatorSettings().enableList10)
        assertEquals(DiamondAdjustmentControlType.Carousel, DiamondCalculatorSettings().adjustmentControlType)
    }
}
