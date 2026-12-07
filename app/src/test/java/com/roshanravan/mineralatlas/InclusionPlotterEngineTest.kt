package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InclusionPlotterEngineTest {

    private fun cut(
        id: String,
        name: String,
        view: CutView,
        family: Outline = Outline.Round,
        group: String = "Round brilliant",
        origFile: String? = null,
        hasVector: Boolean = true,
    ) = CutReference(
        id = id,
        name = name,
        family = family,
        group = group,
        style = CutStyle.Brilliant,
        aliases = emptyList(),
        illustrations = listOf(CutIllustration(view, "Technical", "Archive", "cuts/$id.png", "cuts/$id.png")),
        displayName = name,
        hasVector = hasVector,
        originalFilename = origFile,
    )

    @Test
    fun symbolCatalogSeparatesStandardizedAndOriginalSymbolsAndFiltersByMode() {
        assertEquals(28, InclusionPlotterEngine.ALL_SYMBOLS.size)
        val stdCount = InclusionPlotterEngine.ALL_SYMBOLS.count { it.isStandardizedGia }
        val origCount = InclusionPlotterEngine.ALL_SYMBOLS.count { !it.isStandardizedGia }
        assertEquals(22, stdCount)
        assertEquals(6, origCount)

        val diamondSymbols = InclusionPlotterEngine.symbolsForMode(PlotterMode.Diamond)
        assertTrue(diamondSymbols.any { it.id == "sym_twinning_wisp" })
        assertTrue(diamondSymbols.any { it.id == "sym_bearded_girdle" })
        assertFalse(diamondSymbols.any { it.id == "sym_silk" })

        val coloredSymbols = InclusionPlotterEngine.symbolsForMode(PlotterMode.ColoredGemstone)
        assertTrue(coloredSymbols.any { it.id == "sym_silk" })
        assertTrue(coloredSymbols.any { it.id == "sym_fingerprint" })
        assertTrue(coloredSymbols.any { it.id == "sym_two_phase" })

        val customSymbols = InclusionPlotterEngine.symbolsForMode(PlotterMode.Custom)
        assertEquals(28, customSymbols.size)
        assertEquals(14, InclusionPlotterEngine.BUILT_IN_TEMPLATES.size)
    }

    @Test
    fun cutCompatibilityExcludesSideProfilesAndUnknownViewsAndPairsExactOneToOne() {
        val refs = listOf(
            // Exact 1-to-1 Crown + Pavilion pair
            cut("sq_crn", "SqBrill64Crn", CutView.Crown, Outline.Square, "Square brilliant", "SqBrill/Crown/SqBrill64Crn.wmf"),
            cut("sq_pav", "SqBrill64Pav", CutView.Pavilion, Outline.Square, "Square brilliant", "SqBrill/Pavilion/SqBrill64Pav.wmf"),
            // Compatible Combined view
            cut("rb_comb", "Rb57", CutView.Combined, Outline.Round, "Round brilliant", "Round/Crn-Pav/Rb57.wmf"),
            // Excluded side profile disguised in Combined view
            cut("rb_prof", "Rbprofile", CutView.Combined, Outline.Round, "Round brilliant", "Round/Crn-Pav/Rbprofile.wmf"),
            // Excluded Unknown view
            cut("bead_unk", "Bead1", CutView.Unknown, Outline.Custom, "Bead", "Bead/Single/Bead1.wmf"),
            // Ambiguous duplicate stem (must NOT falsely pair!)
            cut("amb_crn_1", "Oval60Crn", CutView.Crown, Outline.Oval, "Oval brilliant", "Oval/Crown/Oval60Crn.wmf"),
            cut("amb_crn_2", "Oval60Crn", CutView.Crown, Outline.Oval, "Oval brilliant", "Oval/Crown/Oval60Crn.wmf"),
            cut("amb_pav_1", "Oval60Pav", CutView.Pavilion, Outline.Oval, "Oval brilliant", "Oval/Pavilion/Oval60Pav.wmf"),
            // Missing vector
            cut("no_vec", "NoVec", CutView.Crown, Outline.Round, "Round brilliant", "Round/Crown/NoVec.wmf", hasVector = false),
        )

        val audit = InclusionPlotterEngine.auditCutLibraryForPlotting(refs)
        assertEquals(9, audit.totalIllustrations)
        assertEquals(6, audit.compatibleCount)
        assertEquals(3, audit.excludedTotal)
        assertEquals(1, audit.excludedSideProfileCount)
        assertEquals(1, audit.excludedUnknownViewCount)
        assertEquals(1, audit.excludedNoVectorCount)

        // Strict 1-to-1 pair: ONLY sq_crn <-> sq_pav paired; ambiguous oval stem NOT paired!
        assertEquals(1, audit.verifiedPairs.size)
        val pair = audit.verifiedPairs.first()
        assertEquals("sq_crn", pair.crownCutId)
        assertEquals("sq_pav", pair.pavilionCutId)
        assertEquals(pair, audit.pairByCutId["sq_crn"])
        assertEquals(pair, audit.pairByCutId["sq_pav"])
        assertFalse(audit.pairByCutId.containsKey("amb_crn_1"))

        val sel = InclusionPlotterEngine.templateSelectionFromCut(refs.first(), audit)
        assertTrue(sel.isVerifiedPair)
        assertEquals("sq_crn", sel.crownCutId)
        assertEquals("sq_pav", sel.pavilionCutId)
    }

    @Test
    fun undoRedoAndHitTestingWorkCleanly() {
        val s1 = UnifiedPlottedSymbol("s1", "sym_crystal", PlotViewSide.Crown, 0.45f, 0.50f, 1.0f, 15f, "Table crystal")
        val s2 = UnifiedPlottedSymbol("s2", "sym_feather", PlotViewSide.Crown, 0.70f, 0.30f, 1.2f, -30f)

        var history = PlotUndoRedoHistory()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        history = history.commit(PlotLayerSnapshot(listOf(s1), emptyList()))
        history = history.commit(PlotLayerSnapshot(listOf(s1, s2), emptyList()))
        assertEquals(2, history.current.symbols.size)
        assertTrue(history.canUndo)

        history = history.undo()
        assertEquals(1, history.current.symbols.size)
        assertTrue(history.canRedo)

        history = history.redo()
        assertEquals(2, history.current.symbols.size)
        assertFalse(history.canRedo)

        val hit = InclusionPlotterEngine.hitTestSymbol(history.current.symbols, PlotViewSide.Crown, 0.46f, 0.51f)
        assertEquals("s1", hit?.id)
    }

    @Test
    fun legacyV082PlotMigratesWithZeroDataLossAndExportsValidSvgAndComparison() {
        val legacy = SavedInclusionPlot(
            id = "legacy_42",
            stoneTitle = "Colombian Emerald #42",
            species = "Emerald",
            weightCt = "3.40",
            clarityType = "Type III",
            clarityGrade = "SI",
            outlineId = "emerald",
            marks = listOf(
                PlottedMark("m1", "sym_feather", "Crown", 0.42f, 0.48f, 1.1f, "Girdle feather"),
                PlottedMark("m2", "sym_cavity", "Pavilion", 0.58f, 0.62f, 0.9f, "Pavilion cavity"),
            ),
            notes = "Cedarwood oil observation",
        )
        val migrated = InclusionPlotterEngine.migrateLegacyPlot(legacy)
        assertEquals("legacy_42", migrated.id)
        assertEquals(PlotterMode.ColoredGemstone, migrated.mode)
        assertEquals("emerald", migrated.template.builtInId)
        assertEquals("Emerald", migrated.metadata.speciesVariety)
        assertEquals("3.40", migrated.metadata.weightCt)
        assertEquals(2, migrated.symbols.size)
        assertEquals(PlotViewSide.Crown, migrated.symbols[0].view)
        assertEquals(PlotViewSide.Pavilion, migrated.symbols[1].view)

        // SVG export produces well-formed XML with Crown, Pavilion & disclaimer
        val svg = InclusionPlotterEngine.exportPlotToSvg(migrated)
        assertTrue(svg.startsWith("<svg "))
        assertTrue(svg.contains("CROWN"))
        assertTrue(svg.contains("PAVILION"))
        assertTrue(svg.contains("Colombian Emerald #42"))
        assertTrue(svg.contains("NOT an official laboratory certificate"))
        assertTrue(svg.trim().endsWith("</svg>"))

        // Text summary preserves non-certificate notice
        val summary = InclusionPlotterEngine.formatTextSummary(migrated)
        assertTrue(summary.contains("Colombian Emerald #42"))
        assertTrue(summary.contains("NOT an official laboratory certificate"))

        // Compare plots detects differences cleanly
        val updated = migrated.copy(
            id = "plot_b",
            metadata = migrated.metadata.copy(stoneTitle = "Post-Setting Check", weightCt = "3.38"),
            symbols = migrated.symbols + UnifiedPlottedSymbol("m3", "sym_chip", PlotViewSide.Crown, 0.25f, 0.5f),
        )
        val diff = InclusionPlotterEngine.comparePlots(migrated, updated)
        assertEquals(1, diff.leftCrownCount)
        assertEquals(2, diff.rightCrownCount)
        assertTrue(diff.onlyInRightSymbolTypes.contains("Chip"))
        assertNotNull(diff.metadataNotes.firstOrNull { it.contains("Weight") })
    }

    @Test
    fun universalSearchFindsUnifiedGemstoneAndDiamondInclusionPlotter() {
        val diamondPlot = UniversalSearchEngine.searchFeatures("diamond inclusion plotter", isPrivateEdition = false)
        assertEquals("lab.inclusion_plotter", diamondPlot.first().feature.id)
        assertEquals(UniversalDestination.Tool("InclusionPlotter"), diamondPlot.first().feature.destination)

        val coloredPlot = UniversalSearchEngine.searchFeatures("plot emerald inclusions", isPrivateEdition = false)
        assertEquals("lab.inclusion_plotter", coloredPlot.first().feature.id)
    }
}
