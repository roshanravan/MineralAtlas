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
    fun giaReferenceCatalogHasExact15InternalAnd11ExternalSymbolsWithAuthoritativeCodesAndColors() {
        assertEquals(32, InclusionPlotterEngine.ALL_SYMBOLS.size)
        val std = InclusionPlotterEngine.ALL_SYMBOLS.filter { it.isStandardizedGia }
        val orig = InclusionPlotterEngine.ALL_SYMBOLS.filter { !it.isStandardizedGia }
        assertEquals(26, std.size)
        assertEquals(6, orig.size)
        assertEquals(15, InclusionPlotterEngine.STANDARD_INTERNAL_SYMBOLS.size)
        assertEquals(11, InclusionPlotterEngine.STANDARD_EXTERNAL_SYMBOLS.size)

        // Exact 15 Internal Characteristics & Abbreviations (GIA DDG-11 p. 20)
        val expectedInternal = listOf(
            "sym_bruise" to ("Bruise" to "Br"),
            "sym_cavity" to ("Cavity" to "Cv"),
            "sym_chip" to ("Chip" to "Ch"),
            "sym_cleavage" to ("Cleavage" to "Clv"),
            "sym_cloud" to ("Cloud" to "Cld"),
            "sym_crystal" to ("Crystal" to "Xtl"),
            "sym_feather" to ("Feather" to "Ftr"),
            "sym_grain_center" to ("Grain Center" to "GrCnt"),
            "sym_indented_natural" to ("Indented Natural" to "IndN"),
            "sym_internal_graining" to ("Internal Graining" to "IntGr"),
            "sym_knot" to ("Knot" to "K"),
            "sym_laser_drill_hole" to ("Laser Drill-hole" to "LDH"),
            "sym_needle" to ("Needle" to "Ndl"),
            "sym_pinpoint" to ("Pinpoint" to "Pp"),
            "sym_twinning_wisp" to ("Twinning Wisp" to "W"),
        )
        expectedInternal.forEach { (id, nameAbbr) ->
            val def = InclusionPlotterEngine.SYMBOLS_BY_ID[id]
            assertNotNull("Missing internal symbol $id", def)
            assertEquals(nameAbbr.first, def!!.label)
            assertEquals(nameAbbr.second, def.shortCode)
            assertEquals("Internal", def.category)
            assertTrue("Missing vector ops for $id", InclusionPlotSymbolLibrary.opsFor(id).isNotEmpty())
        }

        // Exact 11 External Characteristics & Abbreviations (GIA DDG-11 p. 20)
        val expectedExternal = listOf(
            "sym_abrasion" to ("Abrasions" to "Abr"),
            "sym_natural" to ("Natural" to "N"),
            "sym_natural_girdle" to ("Natural confined to girdle" to "N"),
            "sym_nick" to ("Nick" to "Nk"),
            "sym_pit" to ("Pit" to "Pit"),
            "sym_polish_line" to ("Polish Lines" to "PL"),
            "sym_burn_mark" to ("Burn Mark" to "Brn"),
            "sym_scratch" to ("Scratch" to "S"),
            "sym_surface_graining" to ("Surface Graining" to "SGr"),
            "sym_extra_facet" to ("Extra Facet" to "EF"),
            "sym_metalwork" to ("Metalwork" to "Metal"),
        )
        expectedExternal.forEach { (id, nameAbbr) ->
            val def = InclusionPlotterEngine.SYMBOLS_BY_ID[id]
            assertNotNull("Missing external symbol $id", def)
            assertEquals(nameAbbr.first, def!!.label)
            assertEquals(nameAbbr.second, def.shortCode)
            assertEquals("External", def.category)
            assertTrue("Missing vector ops for $id", InclusionPlotSymbolLibrary.opsFor(id).isNotEmpty())
        }

        // Verify exact scientific color ink arrangements in vector ops!
        // Multicolored internal: Cavity, Indented Natural, Knot, Laser Drill-hole MUST have BOTH Red & Green ops
        listOf("sym_cavity", "sym_indented_natural", "sym_knot", "sym_laser_drill_hole").forEach { id ->
            val inks = InclusionPlotSymbolLibrary.opsFor(id).map { it.ink }.toSet()
            assertTrue("$id must contain Red ink", PlotInk.Red in inks)
            assertTrue("$id must contain Green ink", PlotInk.Green in inks)
        }
        // Chip MUST be Red only (NOT Red+Green!)
        assertEquals(setOf(PlotInk.Red), InclusionPlotSymbolLibrary.opsFor("sym_chip").map { it.ink }.toSet())
        // Extra Facet & Metalwork MUST be Black!
        assertEquals(setOf(PlotInk.Black), InclusionPlotSymbolLibrary.opsFor("sym_extra_facet").map { it.ink }.toSet())
        assertEquals(setOf(PlotInk.Black), InclusionPlotSymbolLibrary.opsFor("sym_metalwork").map { it.ink }.toSet())
        // Metalwork MUST be rendered as distinct dashed black segments!
        val metalOps = InclusionPlotSymbolLibrary.opsFor("sym_metalwork")
        assertTrue("Metalwork must retain dashed line appearance (>= 4 segments)", metalOps.size >= 4)
        // Cloud MUST be rendered as discrete red dots!
        val cloudOps = InclusionPlotSymbolLibrary.opsFor("sym_cloud")
        assertTrue("Cloud must render as a finely dotted oval (>= 16 dots)", cloudOps.size >= 16 && cloudOps.all { it is SymbolVectorOp.Dot })

        // Non-plotted characteristics MUST NOT exist in standard symbol catalog
        val diamondSymbols = InclusionPlotterEngine.symbolsForMode(PlotterMode.Diamond)
        assertFalse(diamondSymbols.any { it.id == "sym_bearded_girdle" })
        assertFalse(diamondSymbols.any { it.id == "sym_internal_laser" })
        assertFalse(diamondSymbols.any { it.id == "sym_lizard_skin" })
        assertFalse(diamondSymbols.any { it.id == "sym_silk" })
        assertEquals(5, InclusionPlotSymbolLibrary.NON_PLOTTED_CHARACTERISTICS.size)

        val coloredSymbols = InclusionPlotterEngine.symbolsForMode(PlotterMode.ColoredGemstone)
        assertTrue(coloredSymbols.any { it.id == "sym_silk" })
        assertTrue(coloredSymbols.any { it.id == "sym_fingerprint" })
        assertTrue(coloredSymbols.any { it.id == "sym_two_phase" })

        assertEquals(32, InclusionPlotterEngine.symbolsForMode(PlotterMode.Custom).size)
        assertEquals(14, InclusionPlotterEngine.BUILT_IN_TEMPLATES.size)
    }

    @Test
    fun cutCompatibilityExcludesSideProfilesAndUnknownViewsAndPairsExactOneToOne() {
        val refs = listOf(
            cut("sq_crn", "SqBrill64Crn", CutView.Crown, Outline.Square, "Square brilliant", "SqBrill/Crown/SqBrill64Crn.wmf"),
            cut("sq_pav", "SqBrill64Pav", CutView.Pavilion, Outline.Square, "Square brilliant", "SqBrill/Pavilion/SqBrill64Pav.wmf"),
            cut("rb_comb", "Rb57", CutView.Combined, Outline.Round, "Round brilliant", "Round/Crn-Pav/Rb57.wmf"),
            cut("rb_prof", "Rbprofile", CutView.Combined, Outline.Round, "Round brilliant", "Round/Crn-Pav/Rbprofile.wmf"),
            cut("bead_unk", "Bead1", CutView.Unknown, Outline.Custom, "Bead", "Bead/Single/Bead1.wmf"),
            cut("amb_crn_1", "Oval60Crn", CutView.Crown, Outline.Oval, "Oval brilliant", "Oval/Crown/Oval60Crn.wmf"),
            cut("amb_crn_2", "Oval60Crn", CutView.Crown, Outline.Oval, "Oval brilliant", "Oval/Crown/Oval60Crn.wmf"),
            cut("amb_pav_1", "Oval60Pav", CutView.Pavilion, Outline.Oval, "Oval brilliant", "Oval/Pavilion/Oval60Pav.wmf"),
            cut("no_vec", "NoVec", CutView.Crown, Outline.Round, "Round brilliant", "Round/Crown/NoVec.wmf", hasVector = false),
        )

        val audit = InclusionPlotterEngine.auditCutLibraryForPlotting(refs)
        assertEquals(9, audit.totalIllustrations)
        assertEquals(6, audit.compatibleCount)
        assertEquals(3, audit.excludedTotal)
        assertEquals(1, audit.excludedSideProfileCount)
        assertEquals(1, audit.excludedUnknownViewCount)
        assertEquals(1, audit.excludedNoVectorCount)

        assertEquals(1, audit.verifiedPairs.size)
        val pair = audit.verifiedPairs.first()
        assertEquals("sq_crn", pair.crownCutId)
        assertEquals("sq_pav", pair.pavilionCutId)
        assertFalse(audit.pairByCutId.containsKey("amb_crn_1"))

        val sel = InclusionPlotterEngine.templateSelectionFromCut(refs.first(), audit)
        assertTrue(sel.isVerifiedPair)
    }

    @Test
    fun editableStrokesGroupingMovementRotationScalingAndUndoRedoWorkCleanly() {
        val s1 = UnifiedPlottedSymbol("s1", "sym_crystal", PlotViewSide.Crown, 0.45f, 0.50f, 1.0f, 15f, "Table crystal")
        val redPath = UnifiedPlotStroke(
            id = "st_red",
            view = PlotViewSide.Crown,
            kind = PlotStrokeKind.Freehand,
            colorRole = PlotSymbolColorRole.Red,
            points = listOf(NormPoint(0.30f, 0.30f), NormPoint(0.38f, 0.34f), NormPoint(0.42f, 0.40f)),
        )
        val greenPath = UnifiedPlotStroke(
            id = "st_green",
            view = PlotViewSide.Crown,
            kind = PlotStrokeKind.Line,
            colorRole = PlotSymbolColorRole.Green,
            points = listOf(NormPoint(0.32f, 0.32f), NormPoint(0.40f, 0.36f)),
        )

        var history = PlotUndoRedoHistory()
        history = history.commit(PlotLayerSnapshot(listOf(s1), listOf(redPath, greenPath)))

        // Hit-testing finds editable stroke
        val hitStroke = InclusionPlotterEngine.hitTestStroke(history.current.strokes, PlotViewSide.Crown, 0.38f, 0.34f)
        assertNotNull(hitStroke)
        assertEquals("st_green", hitStroke?.id) // topmost stroke at shared point

        // Move, rotate & resize a freehand stroke
        val moved = InclusionPlotterEngine.moveStroke(redPath, 0.05f, -0.05f)
        assertEquals(0.35f, moved.points.first().x, 1e-4f)
        assertEquals(0.25f, moved.points.first().y, 1e-4f)
        val rotated = moved.copy(rotationDeg = 45f, scaleX = 1.25f, scaleY = 1.25f)
        assertEquals(3, rotated.transformedPoints().size)

        // Group Red + Green paths into one multicolored characteristic without losing independent colors!
        val grouped = InclusionPlotterEngine.groupItems(history.current, emptySet(), setOf("st_red", "st_green"), "grp_1")
        history = history.commit(grouped)
        assertEquals("grp_1", history.current.strokes[0].groupId)
        assertEquals("grp_1", history.current.strokes[1].groupId)
        assertEquals(PlotSymbolColorRole.Red, history.current.strokes[0].colorRole)
        assertEquals(PlotSymbolColorRole.Green, history.current.strokes[1].colorRole)

        // Move, rotate & scale the entire group coherently
        val movedGrp = InclusionPlotterEngine.moveGroup(history.current, "grp_1", 0.04f, 0.02f)
        val rotatedGrp = InclusionPlotterEngine.rotateGroup(movedGrp, "grp_1", 30f)
        val scaledGrp = InclusionPlotterEngine.scaleGroup(rotatedGrp, "grp_1", 1.15f)
        history = history.commit(scaledGrp)
        assertEquals(PlotSymbolColorRole.Red, history.current.strokes[0].colorRole)
        assertEquals(PlotSymbolColorRole.Green, history.current.strokes[1].colorRole)

        // Ungroup preserves independent colors & Undo/Redo restores cleanly
        val ungrouped = InclusionPlotterEngine.ungroupItems(history.current, "grp_1")
        history = history.commit(ungrouped)
        assertEquals(null, history.current.strokes[0].groupId)

        history = history.undo()
        assertEquals("grp_1", history.current.strokes[0].groupId)
        history = history.redo()
        assertEquals(null, history.current.strokes[0].groupId)
    }

    @Test
    fun legacyPlotsPreserveRetiredSymbolsAndSvgExportContainsAccurateVectorColors() {
        val legacy = SavedInclusionPlot(
            id = "legacy_42",
            stoneTitle = "Diamond & Emerald Check",
            species = "Diamond",
            weightCt = "1.50",
            clarityType = "Not Applicable",
            clarityGrade = "VS2",
            outlineId = "round_brilliant",
            marks = listOf(
                PlottedMark("m1", "sym_cavity", "Crown", 0.42f, 0.48f, 1.1f, "Cavity"),
                PlottedMark("m2", "sym_extra_facet", "Pavilion", 0.58f, 0.62f, 0.9f, "EF"),
                PlottedMark("m3", "sym_bearded_girdle", "Crown", 0.20f, 0.50f, 1.0f, "Old BG mark"),
            ),
            notes = "Historical record",
        )
        val migrated = InclusionPlotterEngine.migrateLegacyPlot(legacy).copy(
            metadata = PlotExaminationMetadata(
                stoneTitle = "Diamond & Emerald Check",
                nonPlottedCharacteristics = listOf("Bearded Girdle", "Etch Channels"),
            ),
            strokes = listOf(
                UnifiedPlotStroke(
                    id = "st_metal",
                    view = PlotViewSide.Crown,
                    kind = PlotStrokeKind.DashedLine,
                    colorRole = PlotSymbolColorRole.Black,
                    points = listOf(NormPoint(0.2f, 0.2f), NormPoint(0.4f, 0.2f)),
                ),
            ),
        )
        // Legacy retired symbol ID is preserved intact as legacy annotation rather than deleted
        assertEquals("sym_bearded_girdle", migrated.symbols[2].symbolId)
        assertTrue(InclusionPlotSymbolLibrary.isLegacyRetiredSymbol("sym_bearded_girdle"))
        assertTrue(InclusionPlotterEngine.displayLabelForSymbolId("sym_bearded_girdle").contains("Legacy"))

        // SVG export includes exact GIA vector hex colors (Red #CD0D40, Green #00A786, Black #1A1A1A) & comments
        val svg = InclusionPlotterEngine.exportPlotToSvg(migrated)
        assertTrue(svg.startsWith("<svg "))
        assertTrue(svg.contains("#CD0D40"))
        assertTrue(svg.contains("#00A786"))
        assertTrue(svg.contains("#1A1A1A"))
        assertTrue(svg.contains("Non-Plotted Report Comments: Bearded Girdle, Etch Channels"))
        assertTrue(svg.contains("NOT an official laboratory certificate"))
        assertTrue(svg.trim().endsWith("</svg>"))

        val summary = InclusionPlotterEngine.formatTextSummary(migrated)
        assertTrue(summary.contains("Non-Plotted Characteristics"))
        assertTrue(summary.contains("Bearded Girdle"))
    }

    @Test
    fun universalSearchFindsUnifiedGemstoneAndDiamondInclusionPlotter() {
        val diamondPlot = UniversalSearchEngine.searchFeatures("diamond inclusion plotter", isPrivateEdition = false)
        assertEquals("lab.inclusion_plotter", diamondPlot.first().feature.id)
        assertEquals(UniversalDestination.Tool("InclusionPlotter"), diamondPlot.first().feature.destination)

        val coloredPlot = UniversalSearchEngine.searchFeatures("plot emerald inclusions", isPrivateEdition = false)
        assertEquals("lab.inclusion_plotter", coloredPlot.first().feature.id)
    }

    @Test
    fun classicIllustrationsAndSideProfilesWorkAsOptionalPlotTemplatesWithSvgSupport() {
        val classicRound = CutReference(
            id = "classic_eps_01_classic_round",
            name = "Classic round",
            displayName = "Classic round",
            family = Outline.Round,
            group = "Classic Illustrations",
            style = CutStyle.Brilliant,
            aliases = listOf("Round Brilliant", "Classic round"),
            illustrations = listOf(
                CutIllustration(
                    view = CutView.Combined,
                    variant = "Complete Classic Multi-View",
                    source = "Classic Diamond Shapes Archive (Plate I)",
                    assetPath = "cuts/classic_eps_01_classic_round.webp",
                    thumbnail = "cuts/thumb_classic_eps_01_classic_round.webp",
                ),
                CutIllustration(
                    view = CutView.Side,
                    variant = "Side-Profile View",
                    source = "Classic Diamond Shapes Archive (Plate I)",
                    assetPath = "cuts/classic_eps_01_classic_round_side.webp",
                    thumbnail = "cuts/thumb_classic_eps_01_classic_round_side.webp",
                ),
            ),
            hasVector = false,
            collection = "classic",
            plateOrder = 1,
            sourcePlate = "Plate I — Diamond shapes collection - part 1",
            hasCrownView = true,
            hasPavilionView = true,
            hasSideProfile = true,
        )

        val compat = InclusionPlotterEngine.evaluateCutCompatibility(classicRound)
        assertTrue(compat.compatible)

        val audit = InclusionPlotterEngine.auditCutLibraryForPlotting(listOf(classicRound))
        assertEquals(1, audit.classicCompatibleCount)
        assertEquals(1, audit.classicSideProfileCount)
        assertEquals(1, audit.compatibleCount)

        val multiSel = InclusionPlotterEngine.templateSelectionFromCut(classicRound, audit)
        assertEquals(PlotTemplateSource.CutLibraryClassic, multiSel.source)
        assertEquals("cuts/classic_eps_01_classic_round.webp", multiSel.assetPath)
        assertFalse(multiSel.isSideProfileTemplate)

        val sideSel = InclusionPlotterEngine.templateSelectionFromClassicCut(classicRound, useSideProfile = true)
        assertEquals(PlotTemplateSource.CutLibraryClassic, sideSel.source)
        assertEquals("cuts/classic_eps_01_classic_round_side.webp", sideSel.assetPath)
        assertTrue(sideSel.isSideProfileTemplate)

        val plot = UnifiedInclusionPlot(
            id = "classic_side_plot_1",
            mode = PlotterMode.Diamond,
            template = sideSel,
            metadata = PlotExaminationMetadata(stoneTitle = "Girdle Feather Check"),
            symbols = listOf(UnifiedPlottedSymbol("s1", "sym_feather", PlotViewSide.Crown, 0.5f, 0.5f)),
            strokes = emptyList(),
        )
        val svg = InclusionPlotterEngine.exportPlotToSvg(plot, embeddedTemplateDataUri = "data:image/png;base64,AAAA")
        assertTrue(svg.contains("CLASSIC SIDE PROFILE"))
        assertTrue(svg.contains("data:image/png;base64,AAAA"))
    }
}
