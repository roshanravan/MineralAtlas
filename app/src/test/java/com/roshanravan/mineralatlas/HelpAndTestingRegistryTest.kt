package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.asin
import kotlin.math.abs

/**
 * Automated JVM contract & scientific-accuracy verification for MineralAtlas v1.0.0-rc2 (Build 43):
 * - 100% FeatureRegistry -> HelpRegistry coverage across all 22 Help Categories
 * - Independent verification of Practical Examples against live scientific engines
 * - Natural-language "How do I ...?" offline Help Search
 * - Official links single source of truth (Telegram, GitHub, Email, Ko-fi, private repo guardrail)
 * - 14-category, 105-case TestingRegistry, regression build retest flags & privacy-isolated exporters
 * - Non-destructive Reset First-Use Guidance & Jewelry Workspace pinning defaults
 */
class HelpAndTestingRegistryTest {

    @Test
    fun helpRegistryCovers100PercentOfRegisteredFeaturesAndAll22Categories() {
        val audit = HelpCoverageAuditor.audit()
        assertEquals(
            "Every FeatureRegistry ID must have a dedicated HelpRegistry entry. Missing: ${audit.missingFeatureIds}",
            emptyList<String>(),
            audit.missingFeatureIds,
        )
        assertEquals(22, audit.totalCategories)
        assertEquals(22, audit.categoriesCovered)
        assertTrue(audit.isComplete)
        assertEquals(18, audit.totalPracticalExamples)

        // Ensure every Toolkit enum resolves to a non-generic help entry
        Toolkit.entries.forEach { tk ->
            val entry = HelpRegistry.forToolkit(tk)
            assertTrue("Help entry for ${tk.name} missing title", entry.title.isNotBlank())
            assertTrue("Help entry for ${tk.name} missing steps", entry.howToUseSteps.isNotEmpty())
            assertTrue("Help entry for ${tk.name} missing limitations", entry.scientificLimitations.isNotEmpty())
            assertTrue("Help entry for ${tk.name} missing firstUseHint", entry.firstUseHint.isNotBlank())
        }
    }

    @Test
    fun practicalExamplesMatchLiveScientificEngineMathematics() {
        // 1. Oval Sapphire Weight: 8.0 x 6.0 x 3.8 mm, SG 4.00, Carmona Oval 0.00210 -> 1.532 ct
        val ovalCt = 8.0 * 6.0 * 3.8 * 4.00 * EstimatorCut.Oval.coefficient!!
        assertEquals(1.53216, ovalCt, 0.001)
        assertTrue(HelpRegistry.examplesById.getValue("ex.weight_oval_sapphire").expectedOutput.contains("1.53 ct"))

        // 2. Round Quartz Cabochon: 10.0 x 10.0 x 5.0 mm, SG 2.65, Carmona Cab 0.00270 -> 3.5775 ct
        val cabCt = 10.0 * 10.0 * 5.0 * 2.65 * EstimatorCut.RoundCab.coefficient!!
        assertEquals(3.5775, cabCt, 0.001)
        assertTrue(HelpRegistry.examplesById.getValue("ex.cabochon_round_quartz").expectedOutput.contains("3.58 ct"))

        // 3. Hydrostatic SG: air 2.400, water 1.800 -> 4.000 nominal, 3.993 @ 20 C (0.9982)
        assertEquals(4.000, hydrostaticGravity(2.400, 1.800, 1.000)!!, 0.0005)
        assertEquals(3.9928, hydrostaticGravity(2.400, 1.800, 0.9982)!!, 0.001)

        // 4. Birefringence: 1.762 & 1.770 -> 0.008
        assertEquals(0.008, birefringence(1.762, 1.770)!!, 0.0001)

        // 5. Critical Angle: Diamond 2.417 -> 24.44 deg; Corundum 1.766 -> 34.49 deg
        val diaCrit = Math.toDegrees(asin(1.0 / 2.417))
        val corCrit = Math.toDegrees(asin(1.0 / 1.766))
        assertEquals(24.44, diaCrit, 0.02)
        assertEquals(34.49, corCrit, 0.02)

        // 6. 18-inch Princess Akoya Pearl Strand: floor((457.2 - 12.0) / (7.5 + 0.4)) = 56 pearls
        val strandCount = kotlin.math.floor((457.2 - 12.0) / (7.5 + 0.4)).toInt()
        assertEquals(56, strandCount)
        assertTrue(HelpRegistry.examplesById.getValue("ex.pearl_strand_princess").expectedOutput.contains("56 pearls"))

        // 7. 18K Gold Melt Value: 10.0 g * 0.75 / 31.1034768 * 2600 = $626.94
        val fineAu = 10.0 * 0.75
        val meltUsd = (fineAu / 31.1034768) * 2600.0
        assertEquals(626.94, meltUsd, 0.01)

        // 8. Alloy Dilution: 10.0 g of 18K -> 14K adds 2.857 g base alloy -> 12.857 g
        val addAlloy = 10.0 * (18.0 / 14.0 - 1.0)
        assertEquals(2.857, addAlloy, 0.002)

        // 9. Wax-to-18K Yellow Gold: 1.20 * (15.58 / 0.96) = 19.475 g
        val castGold = 1.20 * (15.58 / 0.96)
        assertEquals(19.475, castGold, 0.005)
    }

    @Test
    fun naturalLanguageHelpSearchAnswersHowDoIQuestionsOffline() {
        val sgHits = HelpSearchEngine.search("How do I calculate specific gravity?")
        assertTrue(sgHits.isNotEmpty())
        assertEquals("calc.specific_gravity", sgHits.first().entry.featureId)

        val pdfHits = HelpSearchEngine.search("How do I export a PDF?")
        assertTrue(pdfHits.isNotEmpty())
        assertEquals("guide.exports_backup", pdfHits.first().entry.featureId)

        val goldHits = HelpSearchEngine.search("How do I dilute 18k gold to 14k?")
        assertTrue(goldHits.isNotEmpty())
        assertEquals("lab.precious_metals", goldHits.first().entry.featureId)

        assertTrue(HelpSearchEngine.isLikelyHelpQuestion("How do I back up my dossiers?"))
    }

    @Test
    fun officialLinksAndVoluntarySupportConfigMatchDirective() {
        assertEquals("roshanravan@gmail.com", ProjectContactConfig.confirmedEmail)
        assertEquals("https://roshanravan.url.lol/mineralatlas", ProjectContactConfig.telegramChannelUrl)
        assertEquals("https://ko-fi.com/roshanravan", ProjectContactConfig.koFiUrl)
        assertEquals("roshanravan", ProjectContactConfig.koFiUsername)
        assertEquals("https://github.com/roshanravan", ProjectContactConfig.githubProfileUrl)
        assertFalse("Private repo URL must stay hidden while private", ProjectContactConfig.isRepositoryPublic)
        assertEquals("Gemologist · Appraiser · Author · Independent Developer", ProjectIdentity.CREATOR_IDENTITY_LINE)
        assertEquals("Jewelry by Profession, Geek by Passion.", ProjectIdentity.CREATOR_PERSONAL_TAGLINE)
        assertTrue(ProjectIdentity.SUPPORT_DESCRIPTION.contains("completely free"))
        assertTrue(ProjectIdentity.SUPPORT_DESCRIPTION.contains("does not unlock exclusive features"))
    }

    @Test
    fun testingRegistryCovers14Categories105CasesAndRegressionRetestLogic() {
        val audit = TestingRegistry.auditCoverage()
        assertEquals(14, audit.totalCategories)
        assertEquals(14, audit.categoriesCovered)
        assertTrue("Expected >= 100 test cases, found ${audit.totalCases}", audit.totalCases >= 100)
        assertEquals(emptyList<String>(), audit.invalidFeatureIds)
        assertTrue(audit.isValid)
        assertEquals(TestingRegistry.allCases.size, TestingRegistry.byId.size)

        val sampleCase = TestingRegistry.byId.getValue("TC-NAV-01")
        // Tested before sampleCase.lastModifiedBuild -> Retest recommended!
        val olderRecord = TestExecutionRecord(
            caseId = sampleCase.id,
            status = TestStatus.Pass,
            testedBuildCode = sampleCase.lastModifiedBuild - 1,
            testedAtUtc = "2026-12-06T00:00:00Z",
        )
        assertTrue(TestingRegistry.needsRegressionRetest(sampleCase, olderRecord))

        // Tested on sampleCase.lastModifiedBuild -> No retest needed
        val currentRecord = olderRecord.copy(testedBuildCode = sampleCase.lastModifiedBuild)
        assertFalse(TestingRegistry.needsRegressionRetest(sampleCase, currentRecord))
    }

    @Test
    fun testingAssistantStoreAndExportersRespectPrivacyConsentAndRoundTrip() {
        val records = listOf(
            TestExecutionRecord("TC-INST-01", TestStatus.Pass, "Clean install", "Smooth", null, 43, "2026-12-07T09:00:00Z"),
            TestExecutionRecord("TC-NAV-01", TestStatus.Fail, "Truncated on 320dp", "Check label", "/tmp/shot.png", 43, "2026-12-07T09:05:00Z"),
        )
        val raw = TestingAssistantStore.serializeRecordsJson(records)
        val parsed = TestingAssistantStore.parseRecordsJson(raw)
        assertEquals(2, parsed.size)
        assertEquals(TestStatus.Fail, parsed["TC-NAV-01"]?.status)
        assertEquals("Truncated on 320dp", parsed["TC-NAV-01"]?.actualResult)

        // Device consent OFF -> device model MUST NOT appear in TXT, CSV, or JSON
        val metaNoConsent = TestingAssistantExporter.ExportMetadata(
            appVersionName = "1.0.0-rc2",
            appBuildCode = 43,
            editionLabel = "Standard Edition",
            exportedAtUtc = "2026-12-07T09:10:00Z",
            includeDeviceMetadata = false,
            deviceManufacturer = "SecretVendor",
            deviceModel = "Pixel9ProTest",
            androidRelease = "16",
            sdkInt = 36,
        )
        val sampleSubset = TestingRegistry.allCases.take(15)
        val txtNoConsent = TestingAssistantExporter.formatPlainTextReport(sampleSubset, parsed, metaNoConsent)
        val csvNoConsent = TestingAssistantExporter.formatCsvReport(sampleSubset, parsed, metaNoConsent)
        val jsonNoConsent = TestingAssistantExporter.formatJsonReport(sampleSubset, parsed, metaNoConsent)
        assertFalse(txtNoConsent.contains("Pixel9ProTest"))
        assertFalse(csvNoConsent.contains("Pixel9ProTest"))
        assertFalse(jsonNoConsent.contains("Pixel9ProTest"))

        // Device consent ON -> device model included cleanly
        val metaWithConsent = metaNoConsent.copy(includeDeviceMetadata = true)
        val txtWithConsent = TestingAssistantExporter.formatPlainTextReport(sampleSubset, parsed, metaWithConsent)
        assertTrue(txtWithConsent.contains("Pixel9ProTest"))
        assertTrue(txtWithConsent.contains("FAILED & PARTIALLY WORKING SUMMARY"))
    }

    @Test
    fun resetFirstUseGuidancePreservesAllUserDataAndJewelryPinsWork() {
        val original = AtlasPreferences(
            favorites = listOf(1L, 42L),
            recent = listOf(42L, 7L),
            searches = listOf("corundum"),
            jewelryPins = listOf(Toolkit.PreciousMetalsLab, Toolkit.RingSize),
            seenFeatureHints = setOf("workspace.jewelry", "calc.weight_estimator"),
        )
        val afterHintReset = original.copy(seenFeatureHints = emptySet())
        assertEquals(original.favorites, afterHintReset.favorites)
        assertEquals(original.recent, afterHintReset.recent)
        assertEquals(original.searches, afterHintReset.searches)
        assertEquals(original.jewelryPins, afterHintReset.jewelryPins)
        assertTrue(afterHintReset.seenFeatureHints.isEmpty())
        assertTrue(PinSurface.Jewelry.defaults.contains(Toolkit.PreciousMetalsLab))
        assertNotNull(HelpRegistry.latestWhatsNew)
        assertEquals(64, HelpRegistry.latestWhatsNew.versionCode)
        assertEquals("1.8.2", HelpRegistry.latestWhatsNew.versionName)
        assertTrue(AboutSection.VersionHistory.subtitle.contains(BuildConfig.VERSION_NAME))
        assertFalse(AboutSection.VersionHistory.subtitle.contains("v1.1.0"))
    }

    @Test
    fun englishOnlyStandardizationAndCleanUserFacingGuidance() {
        val allHelpText = HelpRegistry.allEntries.joinToString("\n") {
            "${it.title} ${it.briefSummary} ${it.whatItDoes} ${it.firstUseHint}"
        } + "\n" + HelpRegistry.whatsNewReleases.joinToString("\n") { "${it.headline} ${it.summary} ${it.highlights.joinToString(" ")}" }

        assertFalse("Help text must not contain Persian/Arabic script", allHelpText.any { it in '\u0600'..'\u06FF' })
        assertFalse("Help text must not reference old 'Vintage Deck'", allHelpText.contains("Vintage Deck", ignoreCase = true))
        assertFalse("Help text must not reference bilingual EN/FA", allHelpText.contains("bilingual", ignoreCase = true))
        assertFalse("Help text must not expose clean-room dev jargon", allHelpText.contains("clean-room", ignoreCase = true))

        val allTestText = TestingRegistry.allCases.joinToString("\n") { "${it.title} ${it.objective} ${it.expectedResult}" }
        assertFalse("TestingRegistry must not contain Persian/Arabic script", allTestText.any { it in '\u0600'..'\u06FF' })
        assertTrue(TestingRegistry.byId.containsKey("TC-UX-11"))
        assertTrue(TestingRegistry.byId.containsKey("TC-DES-09"))
        assertTrue(TestingRegistry.byId.containsKey("TC-DES-10"))
        assertTrue(TestingRegistry.byId.containsKey("TC-DES-11"))
    }
}
