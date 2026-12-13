package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorPortfolioTest {
    @Test fun officialProjectIdentityMatchesOwnerSpecification() {
        assertEquals("MineralAtlas", ProjectIdentity.APP_NAME)
        assertEquals("Mineralogy · Gemology · Science", ProjectIdentity.SUBTITLE)
        assertEquals("Farshid Roshanravan", ProjectIdentity.CREATOR_NAME)
        assertEquals("Owner of Rayan Gems Inc.", ProjectIdentity.AFFILIATION)
        assertEquals("New York, USA", ProjectIdentity.LOCATION)
        assertEquals("Originally Pocket Minerals", ProjectIdentity.ORIGIN_LINE)
        assertEquals("Established 2009 · Reimagined 2026", ProjectIdentity.TIMELINE_LINE)
        assertEquals(
            "Bridging gemological science, professional experience and technological innovation.",
            ProjectIdentity.TAGLINE,
        )
        assertEquals("Official Release", ProjectIdentity.DEVELOPMENT_STATUS)
        assertEquals(9, ProjectIdentity.professionalExpertise.size)
        assertEquals(
            listOf(
                "Diamond Dealers Club of New York (DDC)",
                "World Federation of Diamond Bourses (WFDB)",
            ),
            ProjectIdentity.professionalAffiliations,
        )
    }

    @Test fun creatorBiographyExcludesUnverifiedCredentials() {
        val fullText = (
            ProjectIdentity.creatorBiographyParagraphs +
                ProjectIdentity.professionalExpertise +
                listOf(ProjectIdentity.CREATOR_FULL_ROLES, ProjectIdentity.CREATOR_STARTUP_ROLES)
            ).joinToString(" ")
        assertFalse(fullText.contains("AJP", ignoreCase = true))
        assertFalse(fullText.contains("M.Sc", ignoreCase = true))
        assertFalse(fullText.contains("roshanravan.omg.lol", ignoreCase = true))
    }

    @Test fun contactConfigUsesOwnerConfirmedEmail() {
        assertEquals("roshanravan@gmail.com", ProjectContactConfig.confirmedEmail)
        assertEquals(6, ProjectContactConfig.contactCategories.size)
    }

    @Test fun diagnosticAndBugTemplatesIncludeNonSensitiveBuildDetails() {
        val info = InstalledBuildInfo(
            versionName = "0.6.0",
            versionCode = 21L,
            status = ProjectIdentity.DEVELOPMENT_STATUS,
            edition = "Private Scientific Edition",
            datasetRevision = "2026.03",
        )
        val diag = formatDiagnosticDeviceInfo(info, "Google", "Pixel 9", "16", 36)
        assertTrue(diag.contains("Application: MineralAtlas"))
        assertTrue(diag.contains("Version: 0.6.0 (Build 21)"))
        assertTrue(diag.contains("Status: Official Release"))
        assertTrue(diag.contains("Edition: Private Scientific Edition"))
        assertTrue(diag.contains("Scientific database revision: 2026.03"))
        assertTrue(diag.contains("Device: Google Pixel 9"))
        assertTrue(diag.contains("Android: 16 (API 36)"))

        val template = formatBugReportTemplate(info, "Google", "Pixel 9", "16", 36)
        assertTrue(template.contains("=== MineralAtlas Closed Beta Bug Report ==="))
        assertTrue(template.contains("Application version: 0.6.0 (Build 21)"))
        assertTrue(template.contains("Application edition: Private Scientific Edition"))
        assertTrue(template.contains("Steps to reproduce:"))
        assertTrue(template.contains("Expected behavior:"))
        assertTrue(template.contains("Actual behavior:"))
        assertTrue(template.contains("Severity (Low / Medium / High / Crash):"))
    }

    @Test fun portfolioSearchMatchesTitleCategoryAndAbstract() {
        val pub = CreatorPublication(
            id = "emerald-fillers",
            title = "Dealer's Guide to Emerald Fillers (2025)",
            author = "Farshid Roshanravan",
            category = "Colored Stones",
            date = "2025",
            type = "Technical Guide",
            platform = "GitHub",
            url = "https://github.com/roshanravan/Dealer-s-Guide-to-Emerald-Fillers-2025",
            abstract = "Overview of clarity enhancement oils and resins.",
            hasMindMap = true,
        )
        assertTrue(pub.matches(""))
        assertTrue(pub.matches("emerald"))
        assertTrue(pub.matches("colored stones"))
        assertTrue(pub.matches("resins"))
        assertFalse(pub.matches("spinel"))

        val map = CreatorMindMap(
            id = "diamond-dilemma-map",
            title = "The Diamond Dilemma — Visual Knowledge Map",
            category = "Diamonds & Lab-Grown",
            description = "Consumer psychology and natural vs lab-grown diamond dynamics.",
            url = "https://github.com/roshanravan/diamond-dilemma",
            format = "Mermaid Mind Map (GitHub)",
        )
        assertTrue(map.matches("psychology"))
        assertTrue(map.matches("mermaid"))
        assertFalse(map.matches("sapphire"))
    }

    @Test fun welcomeCompletedIsUpgradeSafeAndRespectsFreshInstall() {
        // Fresh install: no flag, no prior prefs, not upgraded -> show welcome once
        assertFalse(defaultWelcomeCompleted(hasStoredFlag = false, storedFlag = false, hasPriorPreferences = false, upgradedInstall = false))
        // Upgrading user with prior preferences -> skip welcome
        assertTrue(defaultWelcomeCompleted(hasStoredFlag = false, storedFlag = false, hasPriorPreferences = true, upgradedInstall = false))
        // Upgrading user even with untouched defaults -> skip welcome
        assertTrue(defaultWelcomeCompleted(hasStoredFlag = false, storedFlag = false, hasPriorPreferences = false, upgradedInstall = true))
        // Stored flag explicitly true -> skip welcome
        assertTrue(defaultWelcomeCompleted(hasStoredFlag = true, storedFlag = true, hasPriorPreferences = false, upgradedInstall = false))
        // Stored flag explicitly false -> show welcome
        assertFalse(defaultWelcomeCompleted(hasStoredFlag = true, storedFlag = false, hasPriorPreferences = true, upgradedInstall = true))
    }

    @Test fun aboutHubCoversAllApprovedSectionsIncludingDatabaseInfo() {
        assertEquals(16, AboutSection.entries.size)
        assertTrue(AboutSection.ScientificDatabaseInfo in AboutSection.entries)
        assertTrue(AboutSection.BetaFeedback in AboutSection.entries)
        assertTrue(AboutSection.entries.all { it.title.isNotBlank() && it.subtitle.isNotBlank() })
    }
}
