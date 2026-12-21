package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class ResponsiveAndHomePinsTest {

    @Test
    fun adaptiveTilePlan_neverSplitsIndividualWordsAcrossAllWidthsAndFontScales() {
        val screenWidthsDp = listOf(320f, 360f, 393f, 412f, 480f, 600f, 840f)
        val appScales = listOf(0.85f, 1.0f, 1.05f, 1.15f, 1.25f, 1.30f, 1.50f)
        val osScales = listOf(1.0f, 1.15f, 1.30f)
        val typefaceMultipliers = listOf(1.0f, 1.08f, 1.18f) // Sans Regular, Bold, Monospace/Wide
        val baseLongestWordDp = 87f // "Identification" at 14sp Sans Regular
        val baseLongestLabelDp = 152f // "Examination Workbench" at 14sp Sans Regular
        val spacing = 8f
        val stackedChrome = 22f
        val inlineChrome = 54f

        for (screenW in screenWidthsDp) {
            val contentWidth = (if (screenW >= 600f) screenW - 80f else screenW) - 60f
            for (appScale in appScales) {
                for (osScale in osScales) {
                    for (typeMult in typefaceMultipliers) {
                        val effectiveScale = appScale * osScale * typeMult
                        val longestWord = baseLongestWordDp * effectiveScale
                        val longestLabel = baseLongestLabelDp * effectiveScale
                        val plan = computeAdaptiveTilePlan(
                            availableWidthDp = contentWidth,
                            itemCount = 3,
                            longestWordWidthDp = longestWord,
                            longestLabelWidthDp = longestLabel,
                            spacingDp = spacing,
                            inlineChromeDp = inlineChrome,
                            stackedChromeDp = stackedChrome,
                            maxColumns = 3,
                        )
                        assertTrue("Columns must be within 1..3", plan.columns in 1..3)
                        if (plan.columns > 1) {
                            val colWidth = (contentWidth - (plan.columns - 1) * spacing) / plan.columns
                            val minNeeded = when (plan.presentation) {
                                AdaptiveTilePresentation.InlineColumns -> longestLabel + inlineChrome
                                AdaptiveTilePresentation.StackedColumns -> longestWord + stackedChrome
                                AdaptiveTilePresentation.FullWidthList -> 0f
                            }
                            assertTrue(
                                "Word-split risk at screen=${screenW}dp scale=$effectiveScale: colWidth=$colWidth < minNeeded=$minNeeded (plan=$plan)",
                                colWidth + 0.01f >= minNeeded,
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun adaptiveTilePlan_tabletWideUsesInlineThreeColumns_narrowExtremeScaleStacksToList() {
        val tabletPlan = computeAdaptiveTilePlan(
            availableWidthDp = 700f,
            itemCount = 3,
            longestWordWidthDp = 74f,
            longestLabelWidthDp = 112f,
        )
        assertEquals(3, tabletPlan.columns)
        assertEquals(AdaptiveTilePresentation.InlineColumns, tabletPlan.presentation)

        val narrowHugePlan = computeAdaptiveTilePlan(
            availableWidthDp = 260f,
            itemCount = 3,
            longestWordWidthDp = 74f * 1.95f,
            longestLabelWidthDp = 112f * 1.95f,
        )
        assertEquals(1, narrowHugePlan.columns)
        assertEquals(AdaptiveTilePresentation.FullWidthList, narrowHugePlan.presentation)
    }

    @Test
    fun defaultHomePins_exactFourToolsInExactOrderAndDirectNavigation() {
        val catalog = eligibleHomePinEntries(isPrivateEdition = false)
        val defaults = resolvePinnedEntries(DEFAULT_HOME_PIN_IDS, catalog)

        assertEquals(4, defaults.size)
        assertEquals(
            listOf(
                "Gemstone Weight Estimator",
                "Diamond Price Calculator",
                "Precious Metal Purity & Melt Value",
                "Gem & Mineral Dictionary",
            ),
            defaults.map { it.displayName },
        )

        // Verify direct tool navigation (never category landing pages)
        val weightDest = defaults[0].destination as UniversalDestination.Tool
        assertEquals("Carats", weightDest.toolkitName)

        val diamondDest = defaults[1].destination as UniversalDestination.Tool
        assertEquals("DiamondPriceCalculator", diamondDest.toolkitName)

        val metalDest = defaults[2].destination as UniversalDestination.Tool
        assertEquals("PreciousMetalsLab", metalDest.toolkitName)
        assertEquals("calc:pm_value", metalDest.subtoolId)

        val dictDest = defaults[3].destination as UniversalDestination.Tool
        assertEquals("Glossary", dictDest.toolkitName)
    }

    @Test
    fun preferredHomePinColumns_usesTwoOnPhonesAndCompactTabletsFourOnWideTablets() {
        assertEquals(2, preferredHomePinColumns(320))
        assertEquals(2, preferredHomePinColumns(360))
        assertEquals(2, preferredHomePinColumns(393))
        assertEquals(2, preferredHomePinColumns(412))
        assertEquals(2, preferredHomePinColumns(480))
        assertEquals(2, preferredHomePinColumns(600))
        assertEquals(4, preferredHomePinColumns(840))
    }

    @Test
    fun homePinMigration_initializesFourDefaultsOnceAndPreservesIntentionallyEmptyAndRemovedDefaults() {
        // Fresh install or Build 49 upgrade (key never existed) -> initialize exact 4 defaults
        val fresh = resolveInitialHomePins(hasStoredKey = false, storedIds = emptyList())
        assertEquals(DEFAULT_HOME_PIN_IDS, fresh)

        // Intentionally empty configuration (user removed all 4 defaults) -> NEVER re-populate defaults
        val intentionalEmpty = resolveInitialHomePins(hasStoredKey = true, storedIds = emptyList())
        assertTrue("Intentionally empty pinned list must be preserved", intentionalEmpty.isEmpty())

        // User removed one default and kept custom order -> never restore removed default
        val customOrder = listOf("ref.dictionary", "lab.inclusion_plotter")
        val migratedCustom = resolveInitialHomePins(hasStoredKey = true, storedIds = customOrder)
        assertEquals(customOrder, migratedCustom)
    }

    @Test
    fun homePinCatalog_coversAllSixWorkspacesAndDirectCalculatorTargets() {
        val sampleCalcs = listOf(
            CalculatorMeta(1, "pm_value", "metals", "Precious Metal Value Calculator", "Exact", "Value = g * fin * spot"),
            CalculatorMeta(36, "rg_band_weight", "rings", "Ring Band Weight Calculator", "Geometric", "V * rho"),
        )
        val catalog = eligibleHomePinEntries(isPrivateEdition = true, jewelerCalcs = sampleCalcs)
        val workspaces = catalog.map { it.workspaceLabel }.toSet()
        for (expected in listOf("Discover", "Mineralogy", "Identify", "Gemology", "Jewelry", "Tools")) {
            assertTrue("Expected workspace $expected in home pin catalog", expected in workspaces)
        }

        val goldCalc = catalog.firstOrNull { it.id == featureIdForJewelerCalc("pm_value") }
        assertNotNull(goldCalc)
        assertEquals("Precious Metal Purity & Melt Value", goldCalc!!.displayName)
        val dest = goldCalc.destination as UniversalDestination.Tool
        assertEquals("PreciousMetalsLab", dest.toolkitName)
        assertEquals("calc:pm_value", dest.subtoolId)
    }

    @Test
    fun homePinCatalog_editionAwareFilteringDuplicatePreventionAndUnlimitedPins() {
        val stdCatalog = eligibleHomePinEntries(isPrivateEdition = false)
        assertTrue(stdCatalog.none { it.editionAvailability == EditionAvailability.PRIVATE_ONLY })

        // Duplicate prevention on toggle & normalize
        val ids = normalizeFeatureIds(listOf("calc.diamond_price_calculator", " ", "lab.inclusion_plotter", "calc.diamond_price_calculator"))
        assertEquals(listOf("calc.diamond_price_calculator", "lab.inclusion_plotter"), ids)

        val toggledOff = toggleFeaturePin(ids, "calc.diamond_price_calculator")
        assertEquals(listOf("lab.inclusion_plotter"), toggledOff)

        val toggledBack = toggleFeaturePin(toggledOff, "calc.diamond_price_calculator")
        assertEquals(listOf("lab.inclusion_plotter", "calc.diamond_price_calculator"), toggledBack)

        // Unlimited pins: pinning 25+ features works with zero arbitrary cap
        val twentyFive = stdCatalog.take(25).map { it.id }
        assertEquals(25, resolvePinnedEntries(twentyFive, stdCatalog).size)

        // Reordering bounds & stability
        val movedUp = moveFeaturePin(toggledBack, "calc.diamond_price_calculator", -1)
        assertEquals(listOf("calc.diamond_price_calculator", "lab.inclusion_plotter"), movedUp)
        assertEquals(movedUp, moveFeaturePin(movedUp, "calc.diamond_price_calculator", -1))
        assertEquals(movedUp, moveFeaturePin(movedUp, "lab.inclusion_plotter", +1))

        // Unknown / unavailable IDs safely ignored on resolve
        val resolved = resolvePinnedEntries(listOf("nonexistent.id", "calc.diamond_price_calculator", "calc.diamond_price_calculator"), stdCatalog)
        assertEquals(listOf("calc.diamond_price_calculator"), resolved.map { it.id })
    }

    @Test
    fun homePinSearch_filtersByQueryWorkspaceAndPinnedState() {
        val sampleCalcs = listOf(
            CalculatorMeta(1, "pm_value", "metals", "Precious Metal Value Calculator", "Exact", "Value = g * fin * spot"),
        )
        val catalog = eligibleHomePinEntries(isPrivateEdition = false, jewelerCalcs = sampleCalcs)

        val goldHits = searchHomePinCatalog(catalog, query = "gold price")
        assertTrue(goldHits.any { it.id == "calc.jeweler.pm_value" })

        val jewelryOnly = searchHomePinCatalog(catalog, query = "", workspaceFilter = "Jewelry")
        assertTrue(jewelryOnly.isNotEmpty())
        assertTrue(jewelryOnly.all { it.workspaceLabel == "Jewelry" })

        val pinnedOnly = searchHomePinCatalog(
            catalog = catalog,
            query = "",
            pinnedIds = setOf("calc.diamond_price_calculator", "calc.jeweler.pm_value"),
            onlyPinned = true,
        )
        assertEquals(setOf("calc.diamond_price_calculator", "calc.jeweler.pm_value"), pinnedOnly.map { it.id }.toSet())
    }

    @Test
    fun atlasPreferences_resetToDefaultPinsPreservesAllUnrelatedUserDataAndSettings() {
        val initial = AtlasPreferences(
            favorites = listOf(10L, 20L),
            recent = listOf(99L),
            searches = listOf("corundum"),
            gemologyPins = listOf(Toolkit.Carats, Toolkit.Gravity),
            homePinnedFeatureIds = listOf("lab.inclusion_plotter"),
            showHomePinnedTools = true,
            homePinnedCollapsed = true,
            homePinnedLayoutMode = HomePinnedLayoutMode.List,
        )
        val reset = initial.withResetHomePinsToDefault()

        assertEquals(DEFAULT_HOME_PIN_IDS, reset.homePinnedFeatureIds)
        assertEquals(listOf(10L, 20L), reset.favorites)
        assertEquals(listOf(99L), reset.recent)
        assertEquals(listOf("corundum"), reset.searches)
        assertEquals(listOf(Toolkit.Carats, Toolkit.Gravity), reset.gemologyPins)
        assertTrue(reset.showHomePinnedTools)
        assertTrue(reset.homePinnedCollapsed)
        assertEquals(HomePinnedLayoutMode.List, reset.homePinnedLayoutMode)
    }

    @Test
    fun everyToolkitResolvesToStableFeatureId() {
        Toolkit.entries.forEach { tk ->
            val fid = featureIdForToolkit(tk)
            assertTrue("Blank feature ID for ${tk.name}", fid.isNotBlank())
        }
    }

    @Test
    fun recentlyUsedHistory_isMostRecentFirstDeduplicatedAndBounded() {
        var hist = emptyList<String>()
        hist = recordRecentFeatureId(hist, "lab.examination_workbench")
        hist = recordRecentFeatureId(hist, "history.period_assistant")
        hist = recordRecentFeatureId(hist, "calc.jeweler.pm_value")
        assertEquals(
            listOf("calc.jeweler.pm_value", "history.period_assistant", "lab.examination_workbench"),
            hist,
        )

        // Revisiting an older feature moves it to the top without creating duplicates
        hist = recordRecentFeatureId(hist, "lab.examination_workbench")
        assertEquals(
            listOf("lab.examination_workbench", "calc.jeweler.pm_value", "history.period_assistant"),
            hist,
        )

        // Blank entries ignored
        assertEquals(hist, recordRecentFeatureId(hist, "   "))

        // Bounded at maxSize
        var capped = emptyList<String>()
        for (i in 1..40) capped = recordRecentFeatureId(capped, "feat.$i", maxSize = 30)
        assertEquals(30, capped.size)
        assertEquals("feat.40", capped.first())
        assertEquals("feat.11", capped.last())
    }

    @Test
    fun toolkitLaunchResolutionAndPreservedFeaturesRemainAccessible() {
        assertEquals("calc.jeweler.pm_value", resolveFeatureIdForToolkitLaunch(Toolkit.PreciousMetalsLab, "calc:pm_value"))
        assertEquals("lab.examination_workbench", resolveFeatureIdForToolkitLaunch(Toolkit.ExaminationWorkbench))
        assertEquals("history.period_assistant", resolveFeatureIdForToolkitLaunch(Toolkit.PeriodAssistant))

        // Removing homepage shortcuts must NOT remove Collection, Jewelry History, or Knowledge Maps
        val catalog = eligibleHomePinEntries(isPrivateEdition = false)
        assertTrue(catalog.any { it.id == "discover.collection" })
        assertTrue(catalog.any { it.id == "history.jewelry_atlas" })
        assertTrue(catalog.any { it.id == "maps.explorer" })
    }

    @Test
    fun v171_fancyDiamondHeadingAndLongHeadersStackCleanlyOnPhones() {
        val heading = "GIA 27-Hue Circle & Special Categories"
        // On OnePlus 8T portrait (411dp screen -> ~355dp inside card padding) and all phone widths,
        // shouldUseInlineHeaderAction MUST stack "Illustrative only" cleanly below the heading!
        for (widthDp in listOf(280f, 320f, 355f, 383f, 411f, 440f)) {
            assertFalse(
                "Heading ($heading) must stack disclaimer cleanly at ${widthDp}dp",
                shouldUseInlineHeaderAction(
                    availableWidthDp = widthDp,
                    measuredTitleWidthDp = 290f,
                    inlineThresholdDp = 420f,
                    effectiveFontScale = 1.0f,
                    titleLength = heading.length,
                ),
            )
        }
        // OpticsLab long heading ("Eyepiece Scale (Contact Liquid Limit 1.81)") must also stack cleanly
        assertFalse(
            shouldUseInlineHeaderAction(
                availableWidthDp = 380f,
                measuredTitleWidthDp = 285f,
                inlineThresholdDp = 460f,
                effectiveFontScale = 1.0f,
                titleLength = "Eyepiece Scale (Contact Liquid Limit 1.81)".length,
            ),
        )
    }

    @Test
    fun v171_adaptiveLabelValueRowPreventsVerticalValueSqueezeAcrossFontScales() {
        // Short label + short value on OnePlus 8T card width (355dp) stays comfortably inline
        assertTrue(
            shouldUseInlineLabelValue(
                availableWidthDp = 355f,
                measuredLabelWidthDp = 110f,
                measuredValueWidthDp = 82f,
            ),
        )
        // Very long label ("Net Profit (after $1,250.00 expenses)") + wide value at 1.35x scale stacks cleanly
        assertFalse(
            shouldUseInlineLabelValue(
                availableWidthDp = 310f,
                measuredLabelWidthDp = 295f,
                measuredValueWidthDp = 165f,
            ),
        )
        // Narrow phone where value alone exceeds 52% width MUST stack instead of squeezing label into 1-char column
        assertFalse(
            shouldUseInlineLabelValue(
                availableWidthDp = 260f,
                measuredLabelWidthDp = 120f,
                measuredValueWidthDp = 148f,
            ),
        )
        // Landscape / wide screen keeps standard rows inline
        assertTrue(
            shouldUseInlineLabelValue(
                availableWidthDp = 680f,
                measuredLabelWidthDp = 260f,
                measuredValueWidthDp = 115f,
            ),
        )
    }
}
