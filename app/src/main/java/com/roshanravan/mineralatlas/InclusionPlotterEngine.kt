package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Unified Gemstone & Diamond Inclusion Plotter Engine
 * (MineralAtlas v0.8.5).
 *
 * Clean-room implementation supporting Diamond, Colored Gemstone, and Custom plotting modes in a
 * single shared engine, reusing the existing Diamond Shapes & Cuts vector manifest (`CutReference`)
 * without duplicating artwork, with verified 1-to-1 Crown/Pavilion pair matching, full Undo/Redo
 * history, resolution-independent normalized (`0f..1f`) coordinates, SVG generation, saved-plot
 * comparison, v0.8.2 migration, and v0.9.0-ready examination metadata.
 */

internal enum class PlotterMode(val key: String, val label: String) {
    Diamond("diamond", "Diamond"),
    ColoredGemstone("colored_gemstone", "Colored Gemstone"),
    Custom("custom", "Custom");

    companion object {
        fun fromKey(raw: String?): PlotterMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ColoredGemstone
    }
}

internal enum class PlotViewSide(val key: String, val label: String) {
    Crown("Crown", "Crown"),
    Pavilion("Pavilion", "Pavilion");

    companion object {
        fun fromKey(raw: String?): PlotViewSide =
            if (raw.equals("Pavilion", ignoreCase = true)) Pavilion else Crown
    }
}

internal enum class PlotSymbolColorRole(val key: String, val label: String) {
    Red("red", "Red (Internal)"),
    Green("green", "Green (External)"),
    RedGreen("red_green", "Red + Green (Internal/Surface)"),
    Black("black", "Black (EF / Metalwork)"),
    Blue("blue", "Blue (Custom Note)");

    companion object {
        fun fromKey(raw: String?): PlotSymbolColorRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Red
    }
}

internal enum class PlotStrokeKind(val key: String, val label: String) {
    Freehand("freehand", "Freehand"),
    Line("line", "Line"),
    Curve("curve", "Curve"),
    DashedLine("dashed_line", "Dashed Line"),
    Circle("circle", "Circle / Ellipse"),
    Polygon("polygon", "Polygon"),
    ParallelLines("parallel_lines", "Parallel Lines"),
    HatchedArea("hatched_area", "Hatched Area"),
    Dot("dot", "Dot"),
    TextNote("text_note", "Text");

    companion object {
        fun fromKey(raw: String?): PlotStrokeKind =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: Freehand
    }
}

internal enum class PlotTemplateSource(val key: String, val label: String) {
    BuiltIn("builtin", "Built-In Public Template"),
    CutLibraryVector("cut_vector", "Diamond Cut Archive Vector"),
    CutLibraryClassic("cut_classic", "Classic Diamond Illustration"),
    UserCustomImage("custom_image", "User Imported Diagram");

    companion object {
        fun fromKey(raw: String?): PlotTemplateSource =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BuiltIn
    }
}

internal enum class NaturalSyntheticStatus(val key: String, val label: String) {
    NotExamined("not_examined", "Not Examined / Unknown"),
    Undetermined("undetermined", "Undetermined (Lab Referral)"),
    Natural("natural", "Natural (Observed / Stated)"),
    Synthetic("synthetic", "Synthetic / Lab-Grown"),
    Simulant("simulant", "Simulant / Imitation"),
    Composite("composite", "Composite / Assembled");

    companion object {
        fun fromKey(raw: String?): NaturalSyntheticStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: NotExamined
    }
}

internal data class UnifiedPlotSymbolDef(
    val id: String,
    val label: String,
    val shortCode: String,
    val colorRole: PlotSymbolColorRole,
    val category: String, // "Internal", "Surface-Reaching", "External Blemish", "Colored Stone / Original"
    val isStandardizedGia: Boolean,
    val applicableModes: Set<PlotterMode>,
    val description: String,
)

internal data class BuiltInOutlineTemplate(
    val id: String,
    val label: String,
    val shapeGroup: String,
    val isHistorical: Boolean = false,
    val description: String,
)

internal data class CutTemplateCompatibilityResult(
    val compatible: Boolean,
    val reason: String,
    val view: CutView,
)

internal enum class VerifiedCuletSize(val label: String) {
    NonePointed("None (Pointed)"),
    VerySmall("Very Small"),
    Small("Small"),
    Medium("Medium"),
    Large("Large"),
    Unknown("Unknown"),
}

internal enum class VerifiedTableBand(val label: String) {
    Under55("< 55%"),
    Standard55To60("55–60%"),
    Wide61To65("61–65%"),
    Over65("> 65%"),
    Unknown("Unknown"),
}

internal data class VerifiedCutTemplatePair(
    val pairId: String,
    val crownCutId: String,
    val pavilionCutId: String,
    val displayTitle: String,
    val family: Outline,
    val group: String,
    val cuttingStyle: String?,
    val isHistoric: Boolean,
    val tablePercent: Int? = null,
    val culetSize: VerifiedCuletSize = VerifiedCuletSize.Unknown,
)

internal data class CutLibraryPlottingAudit(
    val totalIllustrations: Int,
    val compatibleCount: Int,
    val compatibleCrownCount: Int,
    val compatiblePavilionCount: Int,
    val compatibleCombinedCount: Int,
    val compatibleFaceUpCount: Int,
    val excludedTotal: Int,
    val excludedSideProfileCount: Int,
    val excludedUnknownViewCount: Int,
    val excludedNoVectorCount: Int,
    val verifiedPairs: List<VerifiedCutTemplatePair>,
    val pairByCutId: Map<String, VerifiedCutTemplatePair>,
    val classicCompatibleCount: Int = 0,
    val classicSideProfileCount: Int = 0,
)

internal data class UnifiedPlottedSymbol(
    val id: String,
    val symbolId: String,
    val view: PlotViewSide,
    val normX: Float,           // 0f..1f within diagram square/frame
    val normY: Float,           // 0f..1f within diagram square/frame
    val scale: Float = 1.0f,    // 0.5f..2.6f
    val rotationDeg: Float = 0f,// -180f..180f
    val note: String = "",
    val groupId: String? = null,
)

internal data class NormPoint(
    val x: Float,
    val y: Float,
)

internal data class UnifiedPlotStroke(
    val id: String,
    val view: PlotViewSide,
    val kind: PlotStrokeKind,
    val colorRole: PlotSymbolColorRole,
    val strokeWidthNorm: Float = 0.007f, // relative to diagram min dimension
    val points: List<NormPoint>,
    val note: String = "",
    val rotationDeg: Float = 0f,
    val scaleX: Float = 1.0f,
    val scaleY: Float = 1.0f,
    val dashed: Boolean = false,
    val label: String = "",
    val groupId: String? = null,
) {
    fun centroid(): NormPoint {
        if (points.isEmpty()) return NormPoint(0.5f, 0.5f)
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        return NormPoint((minX + maxX) / 2f, (minY + maxY) / 2f)
    }

    /** Transforms a raw local point by this stroke's (scaleX, scaleY) and rotationDeg around its centroid. */
    fun transformedPoints(): List<NormPoint> {
        if (points.isEmpty()) return emptyList()
        if (rotationDeg == 0f && scaleX == 1f && scaleY == 1f) return points
        val c = centroid()
        val rad = rotationDeg * PI / 180.0
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        return points.map { pt ->
            val dx = (pt.x - c.x) * scaleX
            val dy = (pt.y - c.y) * scaleY
            NormPoint(
                x = c.x + dx * cosR - dy * sinR,
                y = c.y + dx * sinR + dy * cosR,
            )
        }
    }
}

internal data class PlotTemplateSelection(
    val source: PlotTemplateSource = PlotTemplateSource.BuiltIn,
    val builtInId: String = "round_brilliant",
    val crownCutId: String? = null,
    val pavilionCutId: String? = null,
    val displayLabel: String = "Round Brilliant",
    val customImageFilename: String? = null,
    val isVerifiedPair: Boolean = false,
    val isCombinedSingleArtwork: Boolean = false,
    val assetPath: String? = null,
    val isSideProfileTemplate: Boolean = false,
)

internal data class PlotExaminationMetadata(
    val stoneRefNumber: String = "",
    val stoneTitle: String = "",
    val speciesVariety: String = "",
    val originStatus: NaturalSyntheticStatus = NaturalSyntheticStatus.NotExamined,
    val shapeCutStyle: String = "",
    val measurementsMm: String = "",
    val weightCt: String = "",
    val clarityType: String = "Not Applicable",
    val observedClarityNote: String = "Not Examined",
    val magnification: String = "10× Loupe",
    val crownObservations: String = "",
    val pavilionObservations: String = "",
    val inclusionDescription: String = "",
    val treatmentObservations: String = "Not Examined",
    val examinationDate: String = "",
    val examinerNotes: String = "",
    val customReference: String = "",
    val nonPlottedCharacteristics: List<String> = emptyList(),
)

internal data class PlotLayerSnapshot(
    val symbols: List<UnifiedPlottedSymbol> = emptyList(),
    val strokes: List<UnifiedPlotStroke> = emptyList(),
)

internal data class PlotUndoRedoHistory(
    val undoStack: List<PlotLayerSnapshot> = emptyList(),
    val current: PlotLayerSnapshot = PlotLayerSnapshot(),
    val redoStack: List<PlotLayerSnapshot> = emptyList(),
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commit(next: PlotLayerSnapshot, maxDepth: Int = 50): PlotUndoRedoHistory {
        if (next == current) return this
        val nextUndo = (undoStack + current).takeLast(maxDepth)
        return PlotUndoRedoHistory(
            undoStack = nextUndo,
            current = next,
            redoStack = emptyList(),
        )
    }

    fun undo(): PlotUndoRedoHistory {
        if (undoStack.isEmpty()) return this
        return PlotUndoRedoHistory(
            undoStack = undoStack.dropLast(1),
            current = undoStack.last(),
            redoStack = redoStack + current,
        )
    }

    fun redo(): PlotUndoRedoHistory {
        if (redoStack.isEmpty()) return this
        return PlotUndoRedoHistory(
            undoStack = undoStack + current,
            current = redoStack.last(),
            redoStack = redoStack.dropLast(1),
        )
    }
}

internal data class UnifiedInclusionPlot(
    val id: String,
    val mode: PlotterMode = PlotterMode.ColoredGemstone,
    val template: PlotTemplateSelection = PlotTemplateSelection(),
    val metadata: PlotExaminationMetadata = PlotExaminationMetadata(),
    val symbols: List<UnifiedPlottedSymbol> = emptyList(),
    val strokes: List<UnifiedPlotStroke> = emptyList(),
    val createdEpochMs: Long = 0L,
    val updatedEpochMs: Long = 0L,
    val schemaVersion: Int = 3,
)

internal data class PlotComparisonDiff(
    val leftTitle: String,
    val rightTitle: String,
    val leftCrownCount: Int,
    val rightCrownCount: Int,
    val leftPavilionCount: Int,
    val rightPavilionCount: Int,
    val sharedSymbolTypes: List<String>,
    val onlyInLeftSymbolTypes: List<String>,
    val onlyInRightSymbolTypes: List<String>,
    val metadataNotes: List<String>,
)

internal object InclusionPlotterEngine {

    const val DISCLAIMER_TEXT =
        "Offline personal examination record. MineralAtlas does NOT automatically determine clarity grade, origin, or treatment status, and this plot is NOT an official laboratory certificate."

    private val SIDE_PROFILE_REGEX = Regex("""(profile|side[_-]?view|persp|3d|cross[_-]?section)""", RegexOption.IGNORE_CASE)

    /**
     * 14 clean-room built-in public templates available in ALL editions (Standard, Community Beta & Private).
     */
    val BUILT_IN_TEMPLATES: List<BuiltInOutlineTemplate> = listOf(
        BuiltInOutlineTemplate("round_brilliant", "Round Brilliant", "Round", false, "Standard 57/58-facet round brilliant crown & pavilion reference"),
        BuiltInOutlineTemplate("oval", "Oval Brilliant", "Oval", false, "Classic oval outline with table, star/bezel and pavilion main guides"),
        BuiltInOutlineTemplate("emerald", "Emerald / Octagon Step", "Emerald", false, "Truncated rectangular step-cut crown & pavilion concentric rows"),
        BuiltInOutlineTemplate("cushion", "Cushion", "Cushion", false, "Pillow-cornered cushion outline with concentric table & pavilion diagonals"),
        BuiltInOutlineTemplate("pear", "Pear Brilliant", "Pear", false, "Teardrop pear outline with tapered point and rounded belly"),
        BuiltInOutlineTemplate("marquise", "Marquise Brilliant", "Marquise", false, "Navette / boat-shaped pointed marquise outline"),
        BuiltInOutlineTemplate("princess", "Princess / Square Modified", "Square", false, "Sharp-cornered square outline with chevron/diagonal facets"),
        BuiltInOutlineTemplate("radiant", "Radiant Cut", "Rectangle", false, "Cropped-corner rectangular brilliant outline"),
        BuiltInOutlineTemplate("asscher", "Square Emerald (Asscher-Style)", "Square", false, "Square cropped-corner concentric step-cut outline"),
        BuiltInOutlineTemplate("heart", "Heart Brilliant", "Heart", false, "Symmetric lobed heart outline with cleft and point"),
        BuiltInOutlineTemplate("trillion", "Trillion / Triangular", "Triangle", false, "Curved-side triangular outline with concentric triangular table"),
        BuiltInOutlineTemplate("cabochon", "Cabochon (Domed Oval)", "Cabochon", false, "Unfaceted domed oval outline for cabochons, star stones & opals"),
        BuiltInOutlineTemplate("old_european", "Old European Cut (Historic)", "Historic", true, "High-crown circular antique brilliant with small table & open culet"),
        BuiltInOutlineTemplate("old_mine", "Old Mine Cut (Historic)", "Historic", true, "Squarish cushion antique brilliant with small table & prominent culet"),
    )

    /**
     * 32 plotting symbols explicitly separating all 26 authoritative GIA DDG-11 (p. 20)
     * standard representations (15 Internal + 11 External) from 6 Colored-Stone / MineralAtlas
     * original bench symbols.
     *
     * Characteristics explicitly listed as NOT plotted in GIA DDG-11 p. 20 (Internal Laser Drilling,
     * Bearded Girdle, Lizard Skin, Etch Channels, Natural Radiation Stains) are intentionally
     * excluded from the standard symbol catalog and recorded under Non-Plotted Report Comments.
     */
    val ALL_SYMBOLS: List<UnifiedPlotSymbolDef> = listOf(
        // ── 15 Standard Internal Characteristics (GIA DDG-11, p. 20) ────────
        UnifiedPlotSymbolDef("sym_bruise", "Bruise", "Br", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Small impact area accompanied by root-like radiating feathers (red crossing X strokes)."),
        UnifiedPlotSymbolDef("sym_cavity", "Cavity", "Cv", PlotSymbolColorRole.RedGreen, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Angular or rounded surface opening where a crystal dropped out (green outline with parallel diagonal red hatching)."),
        UnifiedPlotSymbolDef("sym_chip", "Chip", "Ch", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Shallow opening at the girdle edge, facet junction, or culet (open red inverted-V caret)."),
        UnifiedPlotSymbolDef("sym_cleavage", "Cleavage", "Clv", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Straight planar break parallel to a crystallographic cleavage direction (two parallel slanted red strokes)."),
        UnifiedPlotSymbolDef("sym_cloud", "Cloud", "Cld", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Tightly grouped cluster of pinpoints appearing hazy (finely dotted red oval perimeter)."),
        UnifiedPlotSymbolDef("sym_crystal", "Crystal", "Xtl", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Mineral crystal enclosed within the host stone (irregular organic closed red outline)."),
        UnifiedPlotSymbolDef("sym_feather", "Feather", "Ftr", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Internal break, fracture, or fissure reflecting light (sinuous S-curved red line)."),
        UnifiedPlotSymbolDef("sym_grain_center", "Grain Center", "GrCnt", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Small concentrated area of crystal structure distortion (red 6-ray intersecting asterisk)."),
        UnifiedPlotSymbolDef("sym_indented_natural", "Indented Natural", "IndN", PlotSymbolColorRole.RedGreen, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Original rough crystal surface dipping below the finished contour (outer red inverted-V with nested inner green inverted-V)."),
        UnifiedPlotSymbolDef("sym_internal_graining", "Internal Graining", "IntGr", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Internal irregular crystal growth lines, planes, or phantom zones (gently waving dashed red line)."),
        UnifiedPlotSymbolDef("sym_knot", "Knot", "K", PlotSymbolColorRole.RedGreen, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Included diamond crystal reaching the polished surface (outer green irregular polygon enclosing an inner red polygon)."),
        UnifiedPlotSymbolDef("sym_laser_drill_hole", "Laser Drill-hole", "LDH", PlotSymbolColorRole.RedGreen, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Surface-reaching microscopic laser tunnel bored to reach an inclusion (small green ring with central red dot)."),
        UnifiedPlotSymbolDef("sym_needle", "Needle", "Ndl", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Long, thin, rod-like included crystal (short straight slanted red stroke)."),
        UnifiedPlotSymbolDef("sym_pinpoint", "Pinpoint", "Pp", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Minute crystal appearing as a tiny dot at 10× magnification (solid red pinpoint dot)."),
        UnifiedPlotSymbolDef("sym_twinning_wisp", "Twinning Wisp", "W", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Series of pinpoints, clouds, or crystals aligned along a twinning plane (curved red arc crossed near both ends by short ticks)."),

        // ── 11 Standard External Characteristics (GIA DDG-11, p. 20) ────────
        UnifiedPlotSymbolDef("sym_abrasion", "Abrasions", "Abr", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Series of minute nicks along facet junctions giving a white fuzzy appearance (green jagged micro-hatched edge strip)."),
        UnifiedPlotSymbolDef("sym_natural", "Natural", "N", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Unpolished portion of original rough crystal skin (open green inverted-V caret; plotted for identification)."),
        UnifiedPlotSymbolDef("sym_natural_girdle", "Natural confined to girdle", "N", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Original rough natural restricted strictly to the girdle width (green line parallel outside black girdle reference line)."),
        UnifiedPlotSymbolDef("sym_nick", "Nick", "Nk", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Small notch on a girdle or facet edge with negligible depth (small downward-pointing green V-notch)."),
        UnifiedPlotSymbolDef("sym_pit", "Pit", "Pit", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Small shallow surface opening resembling a tiny dot (solid green dot)."),
        UnifiedPlotSymbolDef("sym_polish_line", "Polish Lines", "PL", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Fine parallel wheel-polishing lines confined to a single facet (tightly spaced parallel diagonal green strokes)."),
        UnifiedPlotSymbolDef("sym_burn_mark", "Burn Mark", "Brn", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Hazy whitish surface clouding caused by polishing or torch heat (irregular curly looped green squiggle)."),
        UnifiedPlotSymbolDef("sym_scratch", "Scratch", "S", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Thin linear white surface mark across one or more facets (slender gently kinked green stroke)."),
        UnifiedPlotSymbolDef("sym_surface_graining", "Surface Graining", "SGr", PlotSymbolColorRole.Green, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Surface expression of internal crystal growth irregularity (gently curving dashed green line)."),
        UnifiedPlotSymbolDef("sym_extra_facet", "Extra Facet", "EF", PlotSymbolColorRole.Black, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Unplanned facet placed without symmetry, plotted for identification (tall narrow black open inverted-V wedge)."),
        UnifiedPlotSymbolDef("sym_metalwork", "Metalwork", "Metal", PlotSymbolColorRole.Black, "External", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Prong, bezel, or mounting metalwork obstructing view on a mounted stone (gently curved black dashed line)."),

        // ── 6 Colored-Stone & MineralAtlas Original Bench Symbols ───────────
        UnifiedPlotSymbolDef("sym_silk", "Silk (Intersecting Needles)", "Slk", PlotSymbolColorRole.Red, "Colored Stone / Original", false,
            setOf(PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Fine intersecting rutile/boehmite needles typical in corundum and colored stones (MineralAtlas original red 60° crosshatch)."),
        UnifiedPlotSymbolDef("sym_fingerprint", "Fingerprint / Healing Veil", "FP", PlotSymbolColorRole.Red, "Colored Stone / Original", false,
            setOf(PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Partially healed fracture plane of tiny fluid droplets resembling a fingerprint (MineralAtlas original red lacy loop)."),
        UnifiedPlotSymbolDef("sym_two_phase", "2-/3-Phase Inclusion", "2P", PlotSymbolColorRole.Red, "Colored Stone / Original", false,
            setOf(PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Negative crystal cavity containing liquid + gas bubble (± solid crystal) (MineralAtlas original red oval with inner dot)."),
        UnifiedPlotSymbolDef("sym_color_zoning", "Color Zoning / Growth Band", "CZ", PlotSymbolColorRole.Red, "Colored Stone / Original", false,
            setOf(PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Angular or straight color/growth bands visible under diffused light (MineralAtlas original parallel dashed red bands)."),
        UnifiedPlotSymbolDef("sym_filled_fissure", "Filled Fissure (F)", "FF", PlotSymbolColorRole.RedGreen, "Colored Stone / Original", false,
            setOf(PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Surface-reaching fracture showing oil, resin, or glass filler evidence (MineralAtlas original red/green fissure marker)."),
        UnifiedPlotSymbolDef("sym_custom_marker", "Custom Observation Marker", "Obs", PlotSymbolColorRole.Blue, "Colored Stone / Original", false,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "User-defined observation pin for custom bench notes or non-standard features (MineralAtlas original blue reticle)."),
    )

    val STANDARD_INTERNAL_SYMBOLS: List<UnifiedPlotSymbolDef> =
        ALL_SYMBOLS.filter { it.isStandardizedGia && it.category == "Internal" }

    val STANDARD_EXTERNAL_SYMBOLS: List<UnifiedPlotSymbolDef> =
        ALL_SYMBOLS.filter { it.isStandardizedGia && it.category == "External" }

    val SYMBOLS_BY_ID: Map<String, UnifiedPlotSymbolDef> = ALL_SYMBOLS.associateBy { it.id }

    fun displayLabelForSymbolId(symbolId: String): String =
        SYMBOLS_BY_ID[symbolId]?.label
            ?: InclusionPlotSymbolLibrary.LEGACY_RETIRED_SYMBOL_LABELS[symbolId]
            ?: "Legacy Custom ($symbolId)"

    fun shortCodeForSymbolId(symbolId: String): String =
        SYMBOLS_BY_ID[symbolId]?.shortCode ?: "Leg"

    fun symbolsForMode(mode: PlotterMode): List<UnifiedPlotSymbolDef> =
        if (mode == PlotterMode.Custom) ALL_SYMBOLS else ALL_SYMBOLS.filter { mode in it.applicableModes }

    /**
     * Evaluates whether a `CutReference` from the shared Diamond Shapes & Cuts library is valid
     * for inclusion plotting. Excludes side profiles, 3D/perspective drawings, and unclassified
     * `Unknown` views while preserving all verified Crown, Pavilion, Combined, and Face-up geometry.
     */
    fun evaluateCutCompatibility(cut: CutReference): CutTemplateCompatibilityResult {
        val view = cut.illustrations.firstOrNull()?.view ?: CutView.Unknown
        if (cut.isClassicIllustration) {
            val detail = if (cut.hasSideProfile) {
                "Classic multi-view & side-profile diamond illustration"
            } else {
                "Classic multi-view diamond illustration"
            }
            return CutTemplateCompatibilityResult(true, detail, CutView.Combined)
        }
        if (!cut.hasVector) {
            return CutTemplateCompatibilityResult(false, "Missing lossless vector facet geometry", view)
        }
        val nameCheck = "${cut.originalFilename.orEmpty()} ${cut.displayName} ${cut.name}"
        if (view == CutView.Side || SIDE_PROFILE_REGEX.containsMatchIn(nameCheck)) {
            return CutTemplateCompatibilityResult(false, "Side-profile illustration (unsuitable for face-up/pavilion plotting)", CutView.Side)
        }
        if (view == CutView.Unknown) {
            return CutTemplateCompatibilityResult(false, "Unclassified or multi-view bead/sheet diagram (excluded from plotting)", view)
        }
        return CutTemplateCompatibilityResult(true, "Verified ${view.label} facet geometry", view)
    }

    /**
     * Verified archive factory-default asset IDs resolved from `.local/private-v02/cuts/manifest.json`:
     * - Diamond: Round Brilliant Crown (Table 57%, `RdBrill/Crown/Rb57.wmf`) + Round Brilliant Pavilion
     *   (Culet: None / Pointed, `RdBrill/Pavilion/RBpavP.wmf`). Never uses Large Culet.
     * - Colored Gemstone: Cushion Brilliant Crown (`Cushion/Crown/CushbrilCrn.wmf`) + Cushion Brilliant
     *   Pavilion (`Cushion/Pavilion/CushbrilPav.wmf`).
     */
    const val DIAMOND_DEFAULT_CROWN_ID = "asset_2c9190ac788972542d21958e27ee9e4be4bf3365672725b7346669d351f200f0"
    const val DIAMOND_DEFAULT_PAVILION_ID = "asset_6e2c730926aaab657461462d8bb5b1e559789cc80bd1a0a1d59b3e2a510ddb85"
    const val DIAMOND_FALLBACK_COMBINED_ID = "asset_ef434bbc9479a10258251a9b87120ea025f8863c5913b1b11560849526bcd6ee"
    const val COLORED_GEM_DEFAULT_CROWN_ID = "asset_61db5dbd4cc23365fc26d3a3aecc73a9844976911115e51ea38bf6143ddb8893"
    const val COLORED_GEM_DEFAULT_PAVILION_ID = "asset_a888139d835d37bb6262f317f42907ec89c3415976601f44fd8e052e976848c4"
    const val COLORED_GEM_FALLBACK_COMBINED_ID = "asset_73cbe87229ac8be9639e347ef1cc68b09417fd88a6f4e9d96d71c93c9712c5ed"

    fun verifiedCuletSize(cut: CutReference): VerifiedCuletSize {
        val text = "${cut.displayName} ${cut.originalFilename.orEmpty()}".lowercase(Locale.US)
        return when {
            text.contains("very small culet") -> VerifiedCuletSize.VerySmall
            text.contains("pointed culet") || text.contains("none culet") ||
                text.contains("rbpavp.wmf") || Regex("""rb\d{2}p\.wmf""").containsMatchIn(text) ->
                VerifiedCuletSize.NonePointed
            text.contains("small culet") || text.contains("rbpavs.wmf") ||
                Regex("""rb\d{2}s\.wmf""").containsMatchIn(text) ->
                VerifiedCuletSize.Small
            text.contains("medium culet") || text.contains("rbpavm.wmf") ||
                Regex("""rb\d{2}m\.wmf""").containsMatchIn(text) ->
                VerifiedCuletSize.Medium
            text.contains("large culet") || text.contains("rbpavl.wmf") ||
                Regex("""rb\d{2}l\.wmf""").containsMatchIn(text) ->
                VerifiedCuletSize.Large
            else -> VerifiedCuletSize.Unknown
        }
    }

    fun verifiedTableBand(tablePercent: Int?): VerifiedTableBand = when {
        tablePercent == null -> VerifiedTableBand.Unknown
        tablePercent < 55 -> VerifiedTableBand.Under55
        tablePercent in 55..60 -> VerifiedTableBand.Standard55To60
        tablePercent in 61..65 -> VerifiedTableBand.Wide61To65
        else -> VerifiedTableBand.Over65
    }

    /**
     * Resolves the verified factory default template for Diamond, Colored Gemstone, or Custom mode.
     * Uses exact verified Private archive Crown+Pavilion pairs when present, and authorized
     * Built-In public templates in Standard Edition. Never selects Large Culet for Diamond.
     */
    fun factoryDefaultTemplate(
        mode: PlotterMode,
        cutReferences: List<CutReference>,
    ): PlotTemplateSelection {
        val byId = cutReferences.associateBy { it.id }
        return when (mode) {
            PlotterMode.Diamond -> {
                val crown = byId[DIAMOND_DEFAULT_CROWN_ID]
                val pav = byId[DIAMOND_DEFAULT_PAVILION_ID]
                val combined = byId[DIAMOND_FALLBACK_COMBINED_ID]
                when {
                    crown != null && pav != null -> PlotTemplateSelection(
                        source = PlotTemplateSource.CutLibraryVector,
                        builtInId = "round_brilliant",
                        crownCutId = crown.id,
                        pavilionCutId = pav.id,
                        displayLabel = "Round Brilliant — Crown & Pavilion · Table 57% · Culet: None (Pointed)",
                        isVerifiedPair = true,
                        isCombinedSingleArtwork = false,
                    )
                    combined != null -> PlotTemplateSelection(
                        source = PlotTemplateSource.CutLibraryVector,
                        builtInId = "round_brilliant",
                        crownCutId = combined.id,
                        pavilionCutId = combined.id,
                        displayLabel = "Round Brilliant (Culet: None) — Crown & Pavilion · Table 57%",
                        isVerifiedPair = false,
                        isCombinedSingleArtwork = true,
                    )
                    else -> PlotTemplateSelection(
                        source = PlotTemplateSource.BuiltIn,
                        builtInId = "round_brilliant",
                        displayLabel = "Round Brilliant (Built-In Crown & Pavilion)",
                        isVerifiedPair = false,
                        isCombinedSingleArtwork = false,
                    )
                }
            }
            PlotterMode.ColoredGemstone -> {
                val crown = byId[COLORED_GEM_DEFAULT_CROWN_ID]
                val pav = byId[COLORED_GEM_DEFAULT_PAVILION_ID]
                val combined = byId[COLORED_GEM_FALLBACK_COMBINED_ID]
                when {
                    crown != null && pav != null -> PlotTemplateSelection(
                        source = PlotTemplateSource.CutLibraryVector,
                        builtInId = "cushion",
                        crownCutId = crown.id,
                        pavilionCutId = pav.id,
                        displayLabel = "Cushion Brilliant — Crown & Pavilion",
                        isVerifiedPair = true,
                        isCombinedSingleArtwork = false,
                    )
                    combined != null -> PlotTemplateSelection(
                        source = PlotTemplateSource.CutLibraryVector,
                        builtInId = "cushion",
                        crownCutId = combined.id,
                        pavilionCutId = combined.id,
                        displayLabel = "Cushion Brilliant — Crown & Pavilion",
                        isVerifiedPair = false,
                        isCombinedSingleArtwork = true,
                    )
                    else -> PlotTemplateSelection(
                        source = PlotTemplateSource.BuiltIn,
                        builtInId = "cushion",
                        displayLabel = "Cushion Brilliant (Built-In Crown & Pavilion)",
                        isVerifiedPair = false,
                        isCombinedSingleArtwork = false,
                    )
                }
            }
            PlotterMode.Custom -> PlotTemplateSelection(
                source = PlotTemplateSource.BuiltIn,
                builtInId = "round_brilliant",
                displayLabel = "Round Brilliant (Built-In — Import Custom Diagram Anytime)",
                isVerifiedPair = false,
                isCombinedSingleArtwork = false,
            )
        }
    }

    /**
     * Audits the full `CutReference` list and builds strictly verified 1-to-1 Crown ↔ Pavilion pairs,
     * splitting deduplicated multi-path `originalFilename` entries (` · `) so shared crowns/pavilions
     * such as Cushion Brilliant pair cleanly without inventing or guessing ambiguous matches.
     */
    fun auditCutLibraryForPlotting(references: List<CutReference>): CutLibraryPlottingAudit {
        var compatibleCrown = 0
        var compatiblePavilion = 0
        var compatibleCombined = 0
        var compatibleFaceUp = 0
        var excludedSide = 0
        var excludedUnknown = 0
        var excludedNoVector = 0
        var classicCompatible = 0
        var classicSideProfiles = 0

        val crownBuckets = mutableMapOf<String, MutableList<CutReference>>()
        val pavilionBuckets = mutableMapOf<String, MutableList<CutReference>>()
        val byId = references.associateBy { it.id }

        references.forEach { cut ->
            val res = evaluateCutCompatibility(cut)
            if (!res.compatible) {
                when {
                    !cut.hasVector -> excludedNoVector++
                    res.view == CutView.Side -> excludedSide++
                    else -> excludedUnknown++
                }
                return@forEach
            }
            if (cut.isClassicIllustration) {
                classicCompatible++
                if (cut.hasSideProfile && cut.sideProfileIllustration != null) {
                    classicSideProfiles++
                }
            }
            when (res.view) {
                CutView.Crown -> {
                    compatibleCrown++
                    pairMatchKeys(cut).forEach { key ->
                        crownBuckets.getOrPut(key) { mutableListOf() }.add(cut)
                    }
                }
                CutView.Pavilion -> {
                    compatiblePavilion++
                    pairMatchKeys(cut).forEach { key ->
                        pavilionBuckets.getOrPut(key) { mutableListOf() }.add(cut)
                    }
                }
                CutView.Combined -> compatibleCombined++
                CutView.FaceUp -> compatibleFaceUp++
                else -> excludedUnknown++
            }
        }

        val pairs = mutableListOf<VerifiedCutTemplatePair>()
        val pairByCutId = mutableMapOf<String, VerifiedCutTemplatePair>()
        val seenPairs = mutableSetOf<Pair<String, String>>()

        // Canonical verified Round Brilliant Crown (57% table) + Pointed/None Culet Pavilion pair
        val rbCrown = byId[DIAMOND_DEFAULT_CROWN_ID]
        val rbPav = byId[DIAMOND_DEFAULT_PAVILION_ID]
        if (rbCrown != null && rbPav != null) {
            val canonicalRb = VerifiedCutTemplatePair(
                pairId = "pair_${rbCrown.id}_${rbPav.id}",
                crownCutId = rbCrown.id,
                pavilionCutId = rbPav.id,
                displayTitle = "Round Brilliant · Table 57% · Culet: None (Pointed)",
                family = Outline.Round,
                group = "Round Brilliant",
                cuttingStyle = "Round Brilliant",
                isHistoric = false,
                tablePercent = 57,
                culetSize = VerifiedCuletSize.NonePointed,
            )
            pairs.add(canonicalRb)
            seenPairs.add(rbCrown.id to rbPav.id)
            pairByCutId[rbCrown.id] = canonicalRb
            pairByCutId[rbPav.id] = canonicalRb
        }

        for ((key, crowns) in crownBuckets) {
            val pavs = pavilionBuckets[key] ?: continue
            if (crowns.size == 1 && pavs.size == 1) {
                val c = crowns.first()
                val p = pavs.first()
                if (c.family == p.family && seenPairs.add(c.id to p.id)) {
                    val baseTitle = if (key.endsWith("|cushbril")) {
                        "Cushion Brilliant"
                    } else {
                        c.displayName
                            .replace(Regex("""\s*[—–\-]\s*Crown(?:\s+View)?$""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""\s*\(Crown\)$""", RegexOption.IGNORE_CASE), "")
                            .trim()
                            .ifBlank { c.cleanTitle }
                    }
                    val culet = verifiedCuletSize(p).takeIf { it != VerifiedCuletSize.Unknown }
                        ?: verifiedCuletSize(c)
                    val pair = VerifiedCutTemplatePair(
                        pairId = "pair_${c.id}_${p.id}",
                        crownCutId = c.id,
                        pavilionCutId = p.id,
                        displayTitle = baseTitle,
                        family = c.family,
                        group = c.group,
                        cuttingStyle = p.cuttingStyle ?: c.cuttingStyle,
                        isHistoric = c.isHistoricCategory || p.isHistoricCategory,
                        tablePercent = c.tablePercent ?: p.tablePercent,
                        culetSize = culet,
                    )
                    pairs.add(pair)
                    pairByCutId.putIfAbsent(c.id, pair)
                    pairByCutId.putIfAbsent(p.id, pair)
                }
            }
        }

        pairs.sortBy { it.displayTitle.lowercase(Locale.US) }

        val compatibleCount = compatibleCrown + compatiblePavilion + compatibleCombined + compatibleFaceUp
        val excludedTotal = excludedSide + excludedUnknown + excludedNoVector

        return CutLibraryPlottingAudit(
            totalIllustrations = references.size,
            compatibleCount = compatibleCount,
            compatibleCrownCount = compatibleCrown,
            compatiblePavilionCount = compatiblePavilion,
            compatibleCombinedCount = compatibleCombined,
            compatibleFaceUpCount = compatibleFaceUp,
            excludedTotal = excludedTotal,
            excludedSideProfileCount = excludedSide,
            excludedUnknownViewCount = excludedUnknown,
            excludedNoVectorCount = excludedNoVector,
            verifiedPairs = pairs,
            pairByCutId = pairByCutId,
            classicCompatibleCount = classicCompatible,
            classicSideProfileCount = classicSideProfiles,
        )
    }

    internal fun pairMatchKeys(cut: CutReference): Set<String> {
        val raw = cut.originalFilename?.replace('\\', '/')?.trim().orEmpty()
        if (raw.isNotBlank()) {
            val out = linkedSetOf<String>()
            raw.split(" · ").forEach { path ->
                val clean = path.trim()
                if (clean.isEmpty()) return@forEach
                val parts = clean.split('/').filter(String::isNotBlank)
                val filename = parts.lastOrNull() ?: return@forEach
                val dirNorm = parts.dropLast(1)
                    .map { seg ->
                        when (seg.lowercase(Locale.US)) {
                            "crown", "pavilion", "pavillion" -> "_view_"
                            else -> seg.lowercase(Locale.US)
                        }
                    }
                    .joinToString("/")
                val stemNoExt = filename.substringBeforeLast('.').lowercase(Locale.US)
                val normalizedStem = stemNoExt
                    .replace(Regex("""(crn|crown|pav|pavilion)$"""), "")
                    .replace(Regex("""[_-]+$"""), "")
                if (normalizedStem.length >= 2) {
                    out += "${cut.family.name}|$dirNorm|$normalizedStem"
                }
            }
            if (out.isNotEmpty()) return out
        }
        val stem = cutStemKey(cut.name)
        if (stem.length < 2) return emptySet()
        return setOf("${cut.family.name}|name|$stem")
    }

    internal fun pairMatchKey(cut: CutReference): String? = pairMatchKeys(cut).firstOrNull()

    /**
     * Resolves a `CutReference` (and its verified Crown/Pavilion pair, if any) into a
     * `PlotTemplateSelection` for the unified plotter, distinguishing Combined single-file
     * artworks from Paired two-file Crown+Pavilion templates.
     */
    fun templateSelectionFromClassicCut(
        cut: CutReference,
        useSideProfile: Boolean = false,
    ): PlotTemplateSelection {
        val chosen = if (useSideProfile && cut.sideProfileIllustration != null) {
            cut.sideProfileIllustration!!
        } else {
            cut.primaryIllustration
        }
        val actualSide = chosen.view == CutView.Side
        return PlotTemplateSelection(
            source = PlotTemplateSource.CutLibraryClassic,
            builtInId = builtInFallbackForOutline(cut.family),
            crownCutId = cut.id,
            pavilionCutId = cut.id,
            displayLabel = if (actualSide) {
                "${cut.displayName} — Classic Side Profile"
            } else {
                "${cut.displayName} — Classic Multi-View"
            },
            isVerifiedPair = false,
            isCombinedSingleArtwork = true,
            assetPath = chosen.assetPath,
            isSideProfileTemplate = actualSide,
        )
    }

    fun templateSelectionFromCut(
        cut: CutReference,
        audit: CutLibraryPlottingAudit,
    ): PlotTemplateSelection {
        if (cut.isClassicIllustration) {
            return templateSelectionFromClassicCut(cut, useSideProfile = false)
        }
        val view = cut.illustrations.firstOrNull()?.view ?: CutView.Combined
        if (view == CutView.Combined) {
            return PlotTemplateSelection(
                source = PlotTemplateSource.CutLibraryVector,
                builtInId = builtInFallbackForOutline(cut.family),
                crownCutId = cut.id,
                pavilionCutId = cut.id,
                displayLabel = cut.displayName,
                isVerifiedPair = false,
                isCombinedSingleArtwork = true,
            )
        }
        val pair = audit.pairByCutId[cut.id]
        if (pair != null) {
            return PlotTemplateSelection(
                source = PlotTemplateSource.CutLibraryVector,
                builtInId = builtInFallbackForOutline(cut.family),
                crownCutId = pair.crownCutId,
                pavilionCutId = pair.pavilionCutId,
                displayLabel = "${pair.displayTitle} (Paired Crown & Pavilion)",
                isVerifiedPair = true,
                isCombinedSingleArtwork = false,
            )
        }
        return when (view) {
            CutView.Crown -> PlotTemplateSelection(
                source = PlotTemplateSource.CutLibraryVector,
                builtInId = builtInFallbackForOutline(cut.family),
                crownCutId = cut.id,
                pavilionCutId = null,
                displayLabel = cut.displayName,
                isVerifiedPair = false,
                isCombinedSingleArtwork = false,
            )
            CutView.Pavilion -> PlotTemplateSelection(
                source = PlotTemplateSource.CutLibraryVector,
                builtInId = builtInFallbackForOutline(cut.family),
                crownCutId = null,
                pavilionCutId = cut.id,
                displayLabel = cut.displayName,
                isVerifiedPair = false,
                isCombinedSingleArtwork = false,
            )
            else -> PlotTemplateSelection(
                source = PlotTemplateSource.CutLibraryVector,
                builtInId = builtInFallbackForOutline(cut.family),
                crownCutId = cut.id,
                pavilionCutId = cut.id,
                displayLabel = cut.displayName,
                isVerifiedPair = false,
                isCombinedSingleArtwork = true,
            )
        }
    }

    fun builtInFallbackForOutline(outline: Outline): String = when (outline) {
        Outline.Round -> "round_brilliant"
        Outline.Oval -> "oval"
        Outline.Octagon -> "emerald"
        Outline.Cushion -> "cushion"
        Outline.Pear -> "pear"
        Outline.Marquise -> "marquise"
        Outline.Square -> "princess"
        Outline.Rectangle -> "radiant"
        Outline.Heart -> "heart"
        Outline.Triangle -> "trillion"
        else -> "round_brilliant"
    }

    /**
     * Migrates legacy `v0.8.2` `SavedInclusionPlot` records cleanly with zero data loss.
     */
    fun migrateLegacyPlot(legacy: SavedInclusionPlot): UnifiedInclusionPlot {
        val builtIn = BUILT_IN_TEMPLATES.firstOrNull {
            it.id == legacy.outlineId ||
                (legacy.outlineId == "round" && it.id == "round_brilliant") ||
                (legacy.outlineId == "square" && it.id == "princess")
        } ?: BUILT_IN_TEMPLATES.first()

        val migratedSymbols = legacy.marks.map { m ->
            val keptId = when {
                m.symbolId in SYMBOLS_BY_ID -> m.symbolId
                InclusionPlotSymbolLibrary.isLegacyRetiredSymbol(m.symbolId) -> m.symbolId
                else -> "sym_custom_marker"
            }
            UnifiedPlottedSymbol(
                id = m.id.ifBlank { "migrated_${m.symbolId}_${m.normX}_${m.normY}" },
                symbolId = keptId,
                view = PlotViewSide.fromKey(m.view),
                normX = m.normX.coerceIn(0.03f, 0.97f),
                normY = m.normY.coerceIn(0.03f, 0.97f),
                scale = m.scale.coerceIn(0.5f, 2.6f),
                rotationDeg = 0f,
                note = m.note,
            )
        }

        return UnifiedInclusionPlot(
            id = legacy.id,
            mode = PlotterMode.ColoredGemstone,
            template = PlotTemplateSelection(
                source = PlotTemplateSource.BuiltIn,
                builtInId = builtIn.id,
                displayLabel = builtIn.label,
            ),
            metadata = PlotExaminationMetadata(
                stoneTitle = legacy.stoneTitle,
                speciesVariety = legacy.species,
                weightCt = legacy.weightCt,
                clarityType = legacy.clarityType.ifBlank { "Not Applicable" },
                observedClarityNote = legacy.clarityGrade.ifBlank { "Not Examined" },
                examinerNotes = legacy.notes,
            ),
            symbols = migratedSymbols,
            strokes = emptyList(),
            schemaVersion = 2,
        )
    }

    /**
     * Finds the topmost symbol near a normalized `(normX, normY)` tap point on the active view.
     */
    fun hitTestSymbol(
        symbols: List<UnifiedPlottedSymbol>,
        view: PlotViewSide,
        normX: Float,
        normY: Float,
        hitRadiusNorm: Float = 0.065f,
    ): UnifiedPlottedSymbol? {
        return symbols.asReversed().firstOrNull { s ->
            if (s.view != view) return@firstOrNull false
            val radius = (hitRadiusNorm * s.scale.coerceIn(0.7f, 1.8f)).coerceAtLeast(0.052f)
            hypot((s.normX - normX).toDouble(), (s.normY - normY).toDouble()) <= radius
        }
    }

    private fun pointToSegmentDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Double {
        val dx = (bx - ax).toDouble()
        val dy = (by - ay).toDouble()
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-9) return hypot((px - ax).toDouble(), (py - ay).toDouble())
        val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0.0, 1.0)
        return hypot(px - (ax + t * dx), py - (ay + t * dy))
    }

    /**
     * Finds the topmost editable freehand/manual stroke near `(normX, normY)` on the active view,
     * honoring rotation, scaling, circles, polygons, dots, and text annotations.
     */
    fun hitTestStroke(
        strokes: List<UnifiedPlotStroke>,
        view: PlotViewSide,
        normX: Float,
        normY: Float,
        hitToleranceNorm: Float = 0.052f,
    ): UnifiedPlotStroke? {
        return strokes.asReversed().firstOrNull { st ->
            if (st.view != view || st.points.isEmpty()) return@firstOrNull false
            val pts = st.transformedPoints()
            when (st.kind) {
                PlotStrokeKind.Dot, PlotStrokeKind.TextNote -> {
                    val p = pts.first()
                    hypot((p.x - normX).toDouble(), (p.y - normY).toDouble()) <= hitToleranceNorm * 1.25
                }
                PlotStrokeKind.Circle, PlotStrokeKind.HatchedArea -> {
                    val minX = pts.minOf { it.x } - hitToleranceNorm * 0.5f
                    val maxX = pts.maxOf { it.x } + hitToleranceNorm * 0.5f
                    val minY = pts.minOf { it.y } - hitToleranceNorm * 0.5f
                    val maxY = pts.maxOf { it.y } + hitToleranceNorm * 0.5f
                    normX in minX..maxX && normY in minY..maxY
                }
                else -> {
                    if (pts.size == 1) {
                        hypot((pts[0].x - normX).toDouble(), (pts[0].y - normY).toDouble()) <= hitToleranceNorm
                    } else {
                        var minDist = Double.MAX_VALUE
                        for (i in 0 until pts.lastIndex) {
                            val d = pointToSegmentDist(normX, normY, pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y)
                            if (d < minDist) minDist = d
                        }
                        if (st.kind == PlotStrokeKind.Polygon && pts.size >= 3) {
                            val dClose = pointToSegmentDist(normX, normY, pts.last().x, pts.last().y, pts.first().x, pts.first().y)
                            if (dClose < minDist) minDist = dClose
                        }
                        minDist <= hitToleranceNorm
                    }
                }
            }
        }
    }

    fun moveStroke(stroke: UnifiedPlotStroke, dx: Float, dy: Float): UnifiedPlotStroke {
        if (stroke.points.isEmpty()) return stroke
        val minX = stroke.points.minOf { it.x }
        val maxX = stroke.points.maxOf { it.x }
        val minY = stroke.points.minOf { it.y }
        val maxY = stroke.points.maxOf { it.y }
        val clampedDx = dx.coerceIn(0.02f - minX, 0.98f - maxX)
        val clampedDy = dy.coerceIn(0.02f - minY, 0.98f - maxY)
        return stroke.copy(
            points = stroke.points.map { NormPoint(it.x + clampedDx, it.y + clampedDy) }
        )
    }

    fun duplicateSymbol(sym: UnifiedPlottedSymbol, newId: String): UnifiedPlottedSymbol = sym.copy(
        id = newId,
        normX = (sym.normX + 0.035f).coerceIn(0.03f, 0.97f),
        normY = (sym.normY + 0.035f).coerceIn(0.03f, 0.97f),
        groupId = null,
    )

    fun duplicateStroke(stroke: UnifiedPlotStroke, newId: String): UnifiedPlotStroke =
        moveStroke(stroke.copy(id = newId, groupId = null), 0.035f, 0.035f)

    /**
     * Groups selected symbols and/or strokes into one cohesive multicolored object
     * while preserving every component's independent scientific color.
     */
    fun groupItems(
        snapshot: PlotLayerSnapshot,
        symbolIds: Set<String>,
        strokeIds: Set<String>,
        groupId: String,
    ): PlotLayerSnapshot {
        if (symbolIds.size + strokeIds.size < 2) return snapshot
        return snapshot.copy(
            symbols = snapshot.symbols.map { if (it.id in symbolIds) it.copy(groupId = groupId) else it },
            strokes = snapshot.strokes.map { if (it.id in strokeIds) it.copy(groupId = groupId) else it },
        )
    }

    fun ungroupItems(snapshot: PlotLayerSnapshot, groupId: String): PlotLayerSnapshot = snapshot.copy(
        symbols = snapshot.symbols.map { if (it.groupId == groupId) it.copy(groupId = null) else it },
        strokes = snapshot.strokes.map { if (it.groupId == groupId) it.copy(groupId = null) else it },
    )

    fun moveGroup(snapshot: PlotLayerSnapshot, groupId: String, dx: Float, dy: Float): PlotLayerSnapshot = snapshot.copy(
        symbols = snapshot.symbols.map { s ->
            if (s.groupId == groupId) {
                s.copy(
                    normX = (s.normX + dx).coerceIn(0.02f, 0.98f),
                    normY = (s.normY + dy).coerceIn(0.02f, 0.98f),
                )
            } else s
        },
        strokes = snapshot.strokes.map { st ->
            if (st.groupId == groupId) moveStroke(st, dx, dy) else st
        },
    )

    fun rotateGroup(snapshot: PlotLayerSnapshot, groupId: String, deltaDeg: Float): PlotLayerSnapshot {
        val gSyms = snapshot.symbols.filter { it.groupId == groupId }
        val gStrokes = snapshot.strokes.filter { it.groupId == groupId }
        val allPts = gSyms.map { NormPoint(it.normX, it.normY) } + gStrokes.flatMap { it.points }
        if (allPts.isEmpty()) return snapshot
        val cx = (allPts.minOf { it.x } + allPts.maxOf { it.x }) / 2f
        val cy = (allPts.minOf { it.y } + allPts.maxOf { it.y }) / 2f
        val rad = deltaDeg * PI / 180.0
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        fun rotPt(p: NormPoint): NormPoint {
            val dx = p.x - cx
            val dy = p.y - cy
            return NormPoint(
                (cx + dx * cosR - dy * sinR).coerceIn(0.02f, 0.98f),
                (cy + dx * sinR + dy * cosR).coerceIn(0.02f, 0.98f),
            )
        }
        return snapshot.copy(
            symbols = snapshot.symbols.map { s ->
                if (s.groupId == groupId) {
                    val np = rotPt(NormPoint(s.normX, s.normY))
                    s.copy(normX = np.x, normY = np.y, rotationDeg = ((s.rotationDeg + deltaDeg + 540f) % 360f) - 180f)
                } else s
            },
            strokes = snapshot.strokes.map { st ->
                if (st.groupId == groupId) {
                    st.copy(
                        points = st.points.map(::rotPt),
                        rotationDeg = ((st.rotationDeg + deltaDeg + 540f) % 360f) - 180f,
                    )
                } else st
            },
        )
    }

    fun scaleGroup(snapshot: PlotLayerSnapshot, groupId: String, factor: Float): PlotLayerSnapshot {
        val f = factor.coerceIn(0.5f, 2.0f)
        val gSyms = snapshot.symbols.filter { it.groupId == groupId }
        val gStrokes = snapshot.strokes.filter { it.groupId == groupId }
        val allPts = gSyms.map { NormPoint(it.normX, it.normY) } + gStrokes.flatMap { it.points }
        if (allPts.isEmpty()) return snapshot
        val cx = (allPts.minOf { it.x } + allPts.maxOf { it.x }) / 2f
        val cy = (allPts.minOf { it.y } + allPts.maxOf { it.y }) / 2f
        fun scalePt(p: NormPoint): NormPoint = NormPoint(
            (cx + (p.x - cx) * f).coerceIn(0.02f, 0.98f),
            (cy + (p.y - cy) * f).coerceIn(0.02f, 0.98f),
        )
        return snapshot.copy(
            symbols = snapshot.symbols.map { s ->
                if (s.groupId == groupId) {
                    val np = scalePt(NormPoint(s.normX, s.normY))
                    s.copy(normX = np.x, normY = np.y, scale = (s.scale * f).coerceIn(0.5f, 2.6f))
                } else s
            },
            strokes = snapshot.strokes.map { st ->
                if (st.groupId == groupId) {
                    st.copy(points = st.points.map(::scalePt))
                } else st
            },
        )
    }

    fun duplicateGroup(snapshot: PlotLayerSnapshot, groupId: String, newGroupId: String, idPrefix: String): PlotLayerSnapshot {
        val dupSyms = snapshot.symbols.filter { it.groupId == groupId }.mapIndexed { idx, s ->
            s.copy(
                id = "${idPrefix}_s_$idx",
                normX = (s.normX + 0.035f).coerceIn(0.03f, 0.97f),
                normY = (s.normY + 0.035f).coerceIn(0.03f, 0.97f),
                groupId = newGroupId,
            )
        }
        val dupStrokes = snapshot.strokes.filter { it.groupId == groupId }.mapIndexed { idx, st ->
            moveStroke(st.copy(id = "${idPrefix}_st_$idx", groupId = newGroupId), 0.035f, 0.035f)
        }
        return snapshot.copy(
            symbols = snapshot.symbols + dupSyms,
            strokes = snapshot.strokes + dupStrokes,
        )
    }

    fun deleteGroup(snapshot: PlotLayerSnapshot, groupId: String): PlotLayerSnapshot = snapshot.copy(
        symbols = snapshot.symbols.filterNot { it.groupId == groupId },
        strokes = snapshot.strokes.filterNot { it.groupId == groupId },
    )

    fun reorderSymbol(symbols: List<UnifiedPlottedSymbol>, id: String, bringForward: Boolean): List<UnifiedPlottedSymbol> {
        val idx = symbols.indexOfFirst { it.id == id }
        if (idx < 0) return symbols
        val target = if (bringForward) (idx + 1).coerceAtMost(symbols.lastIndex) else (idx - 1).coerceAtLeast(0)
        if (target == idx) return symbols
        val mut = symbols.toMutableList()
        val item = mut.removeAt(idx)
        mut.add(target, item)
        return mut
    }

    fun reorderStroke(strokes: List<UnifiedPlotStroke>, id: String, bringForward: Boolean): List<UnifiedPlotStroke> {
        val idx = strokes.indexOfFirst { it.id == id }
        if (idx < 0) return strokes
        val target = if (bringForward) (idx + 1).coerceAtMost(strokes.lastIndex) else (idx - 1).coerceAtLeast(0)
        if (target == idx) return strokes
        val mut = strokes.toMutableList()
        val item = mut.removeAt(idx)
        mut.add(target, item)
        return mut
    }

    /**
     * Compares two saved plots side-by-side (useful for pre/post-setting, repair, or lab check).
     */
    fun comparePlots(left: UnifiedInclusionPlot, right: UnifiedInclusionPlot): PlotComparisonDiff {
        val leftLabels = left.symbols.map { SYMBOLS_BY_ID[it.symbolId]?.label ?: it.symbolId }.toSet()
        val rightLabels = right.symbols.map { SYMBOLS_BY_ID[it.symbolId]?.label ?: it.symbolId }.toSet()
        val notes = buildList {
            if (left.mode != right.mode) add("Mode changed: ${left.mode.label} vs. ${right.mode.label}")
            if (left.metadata.speciesVariety != right.metadata.speciesVariety) {
                add("Species/Variety: '${left.metadata.speciesVariety.ifBlank { "Unspecified" }}' vs. '${right.metadata.speciesVariety.ifBlank { "Unspecified" }}'")
            }
            if (left.metadata.weightCt != right.metadata.weightCt) {
                add("Weight: '${left.metadata.weightCt.ifBlank { "—" }}' ct vs. '${right.metadata.weightCt.ifBlank { "—" }}' ct")
            }
            if (left.metadata.measurementsMm != right.metadata.measurementsMm) {
                add("Measurements: '${left.metadata.measurementsMm.ifBlank { "—" }}' vs. '${right.metadata.measurementsMm.ifBlank { "—" }}'")
            }
            if (left.metadata.treatmentObservations != right.metadata.treatmentObservations) {
                add("Treatment notes: '${left.metadata.treatmentObservations}' vs. '${right.metadata.treatmentObservations}'")
            }
            if (left.strokes.size != right.strokes.size) {
                add("Freehand/line annotations: ${left.strokes.size} vs. ${right.strokes.size}")
            }
        }
        return PlotComparisonDiff(
            leftTitle = left.metadata.stoneTitle.ifBlank { left.metadata.stoneRefNumber.ifBlank { "Plot A" } },
            rightTitle = right.metadata.stoneTitle.ifBlank { right.metadata.stoneRefNumber.ifBlank { "Plot B" } },
            leftCrownCount = left.symbols.count { it.view == PlotViewSide.Crown },
            rightCrownCount = right.symbols.count { it.view == PlotViewSide.Crown },
            leftPavilionCount = left.symbols.count { it.view == PlotViewSide.Pavilion },
            rightPavilionCount = right.symbols.count { it.view == PlotViewSide.Pavilion },
            sharedSymbolTypes = (leftLabels intersect rightLabels).sorted(),
            onlyInLeftSymbolTypes = (leftLabels - rightLabels).sorted(),
            onlyInRightSymbolTypes = (rightLabels - leftLabels).sorted(),
            metadataNotes = notes,
        )
    }

    /**
     * Generates a clean, printable text summary of a unified plot for clipboard/notes.
     */
    fun formatTextSummary(plot: UnifiedInclusionPlot): String {
        val m = plot.metadata
        val crownSyms = plot.symbols.filter { it.view == PlotViewSide.Crown }
        val pavSyms = plot.symbols.filter { it.view == PlotViewSide.Pavilion }
        return buildString {
            appendLine("MineralAtlas Gemstone & Diamond Inclusion Plot")
            appendLine("Mode: ${plot.mode.label} · Template: ${plot.template.displayLabel}")
            if (m.stoneRefNumber.isNotBlank()) appendLine("Ref / Inventory #: ${m.stoneRefNumber}")
            appendLine("Stone: ${m.stoneTitle.ifBlank { "Untitled Specimen" }} (${m.speciesVariety.ifBlank { "Species unspecified" }})")
            appendLine("Status: ${m.originStatus.label}")
            if (m.shapeCutStyle.isNotBlank()) appendLine("Shape / Cut: ${m.shapeCutStyle}")
            if (m.measurementsMm.isNotBlank() || m.weightCt.isNotBlank()) {
                appendLine("Measurements / Weight: ${m.measurementsMm.ifBlank { "—" }} mm · ${m.weightCt.ifBlank { "—" }} ct")
            }
            appendLine("Magnification: ${m.magnification.ifBlank { "Not recorded" }} · Date: ${m.examinationDate.ifBlank { "Not recorded" }}")
            if (plot.mode == PlotterMode.ColoredGemstone) {
                appendLine("Clarity Type: ${m.clarityType} · Observed Clarity Note: ${m.observedClarityNote}")
            } else {
                appendLine("Observed Clarity Note: ${m.observedClarityNote}")
            }
            appendLine("Treatment Observations: ${m.treatmentObservations}")
            appendLine("Plotted Symbols (${plot.symbols.size} total — ${crownSyms.size} Crown, ${pavSyms.size} Pavilion) & ${plot.strokes.size} Annotations:")
            if (plot.symbols.isEmpty()) {
                appendLine("  • No symbols plotted.")
            } else {
                plot.symbols.groupBy { s ->
                    val def = SYMBOLS_BY_ID[s.symbolId]
                    val tag = when {
                        def?.isStandardizedGia == true -> def.shortCode
                        def != null -> "Orig:${def.shortCode}"
                        else -> "Legacy"
                    }
                    "${s.view.label} · ${displayLabelForSymbolId(s.symbolId)} ($tag)"
                }.forEach { (k, list) ->
                    val notesStr = list.mapNotNull { it.note.takeIf(String::isNotBlank) }.joinToString("; ")
                    appendLine("  • $k (×${list.size})${if (notesStr.isNotBlank()) " — $notesStr" else ""}")
                }
            }
            if (m.nonPlottedCharacteristics.isNotEmpty()) {
                appendLine("Non-Plotted Characteristics (Report Comments): ${m.nonPlottedCharacteristics.joinToString(", ")}")
            }
            if (m.crownObservations.isNotBlank()) appendLine("Crown Notes: ${m.crownObservations}")
            if (m.pavilionObservations.isNotBlank()) appendLine("Pavilion Notes: ${m.pavilionObservations}")
            if (m.inclusionDescription.isNotBlank()) appendLine("Inclusion Description: ${m.inclusionDescription}")
            if (m.examinerNotes.isNotBlank()) appendLine("Examiner Notes: ${m.examinerNotes}")
            if (m.customReference.isNotBlank()) appendLine("Custom Reference: ${m.customReference}")
            appendLine(DISCLAIMER_TEXT)
        }.trim()
    }

    /**
     * Pure Kotlin SVG exporter producing a clean, self-contained vector diagram (Crown & Pavilion
     * side-by-side + plotted symbols + freehand/line/curve annotations + legend + examination metadata).
     */
    fun exportPlotToSvg(
        plot: UnifiedInclusionPlot,
        crownVector: CutVectorDrawing? = null,
        pavilionVector: CutVectorDrawing? = null,
        embeddedTemplateDataUri: String? = null,
    ): String {
        val width = 1000
        val height = 760
        val panelSize = 390f
        val crownOx = 70f
        val crownOy = 120f
        val pavOx = 540f
        val pavOy = 120f

        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        fun fmt(v: Float): String = String.format(Locale.US, "%.1f", v)

        fun colorHex(role: PlotSymbolColorRole): String = PlotInk.fromColorRole(role).hex

        fun appendVectorCut(sb: StringBuilder, vec: CutVectorDrawing, ox: Float, oy: Float, box: Float) {
            val pad = 16f
            val inner = box - pad * 2f
            val sc = min(inner / vec.aspectWidth, inner / vec.aspectHeight)
            val dw = vec.aspectWidth * sc
            val dh = vec.aspectHeight * sc
            val sx = ox + (box - dw) / 2f
            val sy = oy + (box - dh) / 2f
            vec.polylines.forEach { poly ->
                val pts = poly.points
                if (pts.size < 4) return@forEach
                val ptStr = buildString {
                    var i = 0
                    while (i + 1 < pts.size) {
                        if (i > 0) append(' ')
                        append(fmt(sx + pts[i] * dw))
                        append(',')
                        append(fmt(sy + pts[i + 1] * dh))
                        i += 2
                    }
                }
                val dash = when (poly.style) {
                    1 -> " stroke-dasharray=\"6,4\""
                    2 -> " stroke-dasharray=\"2,3\""
                    else -> ""
                }
                sb.appendLine("""  <polyline points="$ptStr" fill="none" stroke="#1E3A5F" stroke-width="1.35"$dash />""")
            }
        }

        fun appendBuiltInOutline(sb: StringBuilder, builtInId: String, ox: Float, oy: Float, box: Float, isPavilion: Boolean) {
            val cx = ox + box / 2f
            val cy = oy + box / 2f
            val r = box * 0.42f
            val stroke = "#1E3A5F"
            when (builtInId) {
                "round_brilliant", "old_european" -> {
                    val tr = if (builtInId == "old_european") r * 0.44f else r * 0.56f
                    sb.appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r)}" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                    if (!isPavilion) {
                        val oct = (0 until 8).joinToString(" ") { i ->
                            val a = i * PI / 4.0 + PI / 8.0
                            "${fmt(cx + (cos(a) * tr).toFloat())},${fmt(cy + (sin(a) * tr).toFloat())}"
                        }
                        sb.appendLine("""  <polygon points="$oct" fill="none" stroke="$stroke" stroke-width="1.2"/>""")
                    }
                    for (i in 0 until 8) {
                        val a = i * PI / 4.0
                        val innerR = if (isPavilion) (if (builtInId == "old_european") r * 0.08f else 0f) else tr * 0.92f
                        sb.appendLine("""  <line x1="${fmt(cx + (cos(a) * innerR).toFloat())}" y1="${fmt(cy + (sin(a) * innerR).toFloat())}" x2="${fmt(cx + (cos(a) * r).toFloat())}" y2="${fmt(cy + (sin(a) * r).toFloat())}" stroke="$stroke" stroke-width="1.0" opacity="0.65"/>""")
                    }
                    if (builtInId == "old_european" && isPavilion) {
                        sb.appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r * 0.08f)}" fill="none" stroke="$stroke" stroke-width="1.2"/>""")
                    }
                }
                "emerald", "radiant", "asscher" -> {
                    val rx = if (builtInId == "asscher") r * 0.88f else r * 0.72f
                    val ry = r * 0.94f
                    val cut = rx * 0.24f
                    fun octPts(sx: Float, sy: Float, c: Float): String = listOf(
                        cx - sx + c to cy - sy, cx + sx - c to cy - sy,
                        cx + sx to cy - sy + c, cx + sx to cy + sy - c,
                        cx + sx - c to cy + sy, cx - sx + c to cy + sy,
                        cx - sx to cy + sy - c, cx - sx to cy - sy + c,
                    ).joinToString(" ") { "${fmt(it.first)},${fmt(it.second)}" }
                    sb.appendLine("""  <polygon points="${octPts(rx, ry, cut)}" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                    sb.appendLine("""  <polygon points="${octPts(rx * 0.62f, ry * 0.62f, cut * 0.62f)}" fill="none" stroke="$stroke" stroke-width="1.1" opacity="0.7"/>""")
                    if (isPavilion) {
                        sb.appendLine("""  <line x1="${fmt(cx)}" y1="${fmt(cy - ry * 0.22f)}" x2="${fmt(cx)}" y2="${fmt(cy + ry * 0.22f)}" stroke="$stroke" stroke-width="1.1"/>""")
                    }
                }
                "oval", "cabochon" -> {
                    val rx = r * 0.74f
                    val ry = r * 0.95f
                    sb.appendLine("""  <ellipse cx="${fmt(cx)}" cy="${fmt(cy)}" rx="${fmt(rx)}" ry="${fmt(ry)}" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                    if (builtInId == "oval") {
                        sb.appendLine("""  <ellipse cx="${fmt(cx)}" cy="${fmt(cy)}" rx="${fmt(rx * 0.56f)}" ry="${fmt(ry * 0.56f)}" fill="none" stroke="$stroke" stroke-width="1.1" opacity="0.7"/>""")
                    }
                }
                "cushion", "old_mine", "princess" -> {
                    val rx = r * 0.84f
                    val ry = r * 0.88f
                    val corner = if (builtInId == "princess") 2f else rx * 0.34f
                    sb.appendLine("""  <rect x="${fmt(cx - rx)}" y="${fmt(cy - ry)}" width="${fmt(rx * 2)}" height="${fmt(ry * 2)}" rx="${fmt(corner)}" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                    sb.appendLine("""  <rect x="${fmt(cx - rx * 0.56f)}" y="${fmt(cy - ry * 0.56f)}" width="${fmt(rx * 1.12f)}" height="${fmt(ry * 1.12f)}" rx="${fmt(corner * 0.5f)}" fill="none" stroke="$stroke" stroke-width="1.1" opacity="0.7"/>""")
                    sb.appendLine("""  <line x1="${fmt(cx - rx)}" y1="${fmt(cy - ry)}" x2="${fmt(cx + rx)}" y2="${fmt(cy + ry)}" stroke="$stroke" stroke-width="0.9" opacity="0.5"/>""")
                    sb.appendLine("""  <line x1="${fmt(cx + rx)}" y1="${fmt(cy - ry)}" x2="${fmt(cx - rx)}" y2="${fmt(cy + ry)}" stroke="$stroke" stroke-width="0.9" opacity="0.5"/>""")
                }
                "trillion" -> {
                    val pts = "${fmt(cx)},${fmt(cy - r * 0.92f)} ${fmt(cx + r * 0.9f)},${fmt(cy + r * 0.72f)} ${fmt(cx - r * 0.9f)},${fmt(cy + r * 0.72f)}"
                    val inner = "${fmt(cx)},${fmt(cy - r * 0.48f)} ${fmt(cx + r * 0.48f)},${fmt(cy + r * 0.38f)} ${fmt(cx - r * 0.48f)},${fmt(cy + r * 0.38f)}"
                    sb.appendLine("""  <polygon points="$pts" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                    sb.appendLine("""  <polygon points="$inner" fill="none" stroke="$stroke" stroke-width="1.1" opacity="0.7"/>""")
                }
                else -> {
                    // Pear, Marquise, Heart smooth SVG path
                    val pathD = when (builtInId) {
                        "marquise" -> "M ${fmt(cx)} ${fmt(cy - r)} Q ${fmt(cx + r * 0.8f)} ${fmt(cy)} ${fmt(cx)} ${fmt(cy + r)} Q ${fmt(cx - r * 0.8f)} ${fmt(cy)} ${fmt(cx)} ${fmt(cy - r)} Z"
                        "heart" -> "M ${fmt(cx)} ${fmt(cy + r * 0.88f)} C ${fmt(cx - r * 1.05f)} ${fmt(cy + r * 0.25f)} ${fmt(cx - r * 0.95f)} ${fmt(cy - r * 0.85f)} ${fmt(cx)} ${fmt(cy - r * 0.35f)} C ${fmt(cx + r * 0.95f)} ${fmt(cy - r * 0.85f)} ${fmt(cx + r * 1.05f)} ${fmt(cy + r * 0.25f)} ${fmt(cx)} ${fmt(cy + r * 0.88f)} Z"
                        else -> "M ${fmt(cx)} ${fmt(cy - r * 0.96f)} C ${fmt(cx + r * 0.45f)} ${fmt(cy - r * 0.25f)} ${fmt(cx + r * 0.85f)} ${fmt(cy + r * 0.85f)} ${fmt(cx)} ${fmt(cy + r * 0.92f)} C ${fmt(cx - r * 0.85f)} ${fmt(cy + r * 0.85f)} ${fmt(cx - r * 0.45f)} ${fmt(cy - r * 0.25f)} ${fmt(cx)} ${fmt(cy - r * 0.96f)} Z"
                    }
                    sb.appendLine("""  <path d="$pathD" fill="none" stroke="$stroke" stroke-width="1.8"/>""")
                }
            }
        }

        fun appendMarksForSide(sb: StringBuilder, side: PlotViewSide, ox: Float, oy: Float, box: Float) {
            plot.strokes.filter { it.view == side }.forEach { st ->
                val pts = st.transformedPoints()
                if (pts.isEmpty()) return@forEach
                val col = colorHex(st.colorRole)
                val swNum = (st.strokeWidthNorm * box).coerceIn(1.2f, 10f)
                val sw = fmt(swNum)
                val dashAttr = if (st.dashed || st.kind == PlotStrokeKind.DashedLine) {
                    """ stroke-dasharray="${fmt(swNum * 3.2f)},${fmt(swNum * 2.2f)}""""
                } else ""
                when (st.kind) {
                    PlotStrokeKind.Dot -> {
                        val p = pts.first()
                        sb.appendLine("""  <circle cx="${fmt(ox + p.x * box)}" cy="${fmt(oy + p.y * box)}" r="${fmt((swNum * 1.15f).coerceAtLeast(2.2f))}" fill="$col"/>""")
                    }
                    PlotStrokeKind.TextNote -> {
                        val p = pts.first()
                        val txt = st.label.ifBlank { st.note }.ifBlank { "Note" }
                        val fs = fmt((12f * ((st.scaleX + st.scaleY) / 2f)).coerceIn(8f, 26f))
                        val cx = ox + p.x * box
                        val cy = oy + p.y * box
                        sb.appendLine("""  <text x="${fmt(cx)}" y="${fmt(cy)}" transform="rotate(${fmt(st.rotationDeg)},${fmt(cx)},${fmt(cy)})" font-size="$fs" font-weight="bold" fill="$col" font-family="sans-serif">${esc(txt)}</text>""")
                    }
                    PlotStrokeKind.Line, PlotStrokeKind.DashedLine -> {
                        if (pts.size < 2) return@forEach
                        val a = pts.first()
                        val b = pts.last()
                        sb.appendLine("""  <line x1="${fmt(ox + a.x * box)}" y1="${fmt(oy + a.y * box)}" x2="${fmt(ox + b.x * box)}" y2="${fmt(oy + b.y * box)}" stroke="$col" stroke-width="$sw" stroke-linecap="round"$dashAttr/>""")
                    }
                    PlotStrokeKind.Curve -> {
                        if (pts.size < 2) return@forEach
                        val a = pts.first()
                        val b = pts.last()
                        val mid = pts[pts.size / 2]
                        sb.appendLine("""  <path d="M ${fmt(ox + a.x * box)} ${fmt(oy + a.y * box)} Q ${fmt(ox + mid.x * box)} ${fmt(oy + mid.y * box)} ${fmt(ox + b.x * box)} ${fmt(oy + b.y * box)}" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round"$dashAttr/>""")
                    }
                    PlotStrokeKind.Circle -> {
                        if (pts.size < 2) return@forEach
                        val a = st.points.first()
                        val b = st.points.last()
                        val cx = ox + ((a.x + b.x) / 2f) * box
                        val cy = oy + ((a.y + b.y) / 2f) * box
                        val rx = (abs(b.x - a.x) / 2f * st.scaleX * box).coerceAtLeast(3f)
                        val ry = (abs(b.y - a.y) / 2f * st.scaleY * box).coerceAtLeast(3f)
                        sb.appendLine("""  <ellipse cx="${fmt(cx)}" cy="${fmt(cy)}" rx="${fmt(rx)}" ry="${fmt(ry)}" transform="rotate(${fmt(st.rotationDeg)},${fmt(cx)},${fmt(cy)})" fill="none" stroke="$col" stroke-width="$sw"$dashAttr/>""")
                    }
                    PlotStrokeKind.Polygon -> {
                        if (pts.size < 2) return@forEach
                        val ptStr = pts.joinToString(" ") { "${fmt(ox + it.x * box)},${fmt(oy + it.y * box)}" }
                        sb.appendLine("""  <polygon points="$ptStr" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round" stroke-linejoin="round"$dashAttr/>""")
                    }
                    PlotStrokeKind.ParallelLines -> {
                        if (pts.size < 2) return@forEach
                        val a = pts.first()
                        val b = pts.last()
                        val ax = ox + a.x * box
                        val ay = oy + a.y * box
                        val bx = ox + b.x * box
                        val by = oy + b.y * box
                        val len = hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat().coerceAtLeast(1f)
                        val nx = -(by - ay) / len
                        val ny = (bx - ax) / len
                        val gap = (swNum * 2.6f).coerceIn(4f, 12f)
                        for (k in -1..1) {
                            val off = k * gap
                            sb.appendLine("""  <line x1="${fmt(ax + nx * off)}" y1="${fmt(ay + ny * off)}" x2="${fmt(bx + nx * off)}" y2="${fmt(by + ny * off)}" stroke="$col" stroke-width="$sw" stroke-linecap="round"$dashAttr/>""")
                        }
                    }
                    PlotStrokeKind.HatchedArea -> {
                        if (pts.size < 2) return@forEach
                        val a = st.points.first()
                        val b = st.points.last()
                        val cx = ox + ((a.x + b.x) / 2f) * box
                        val cy = oy + ((a.y + b.y) / 2f) * box
                        val rx = (abs(b.x - a.x) / 2f * st.scaleX * box).coerceAtLeast(5f)
                        val ry = (abs(b.y - a.y) / 2f * st.scaleY * box).coerceAtLeast(5f)
                        sb.appendLine("""  <g transform="translate(${fmt(cx)},${fmt(cy)}) rotate(${fmt(st.rotationDeg)})">""")
                        sb.appendLine("""    <ellipse cx="0" cy="0" rx="${fmt(rx)}" ry="${fmt(ry)}" fill="none" stroke="$col" stroke-width="$sw"/>""")
                        for (k in -2..2) {
                            val frac = k / 3.0f
                            val yOff = frac * ry * 0.85f
                            val halfW = rx * kotlin.math.sqrt((1f - (yOff / ry) * (yOff / ry)).coerceAtLeast(0f)) * 0.9f
                            sb.appendLine("""    <line x1="${fmt(-halfW)}" y1="${fmt(yOff + ry * 0.18f)}" x2="${fmt(halfW)}" y2="${fmt(yOff - ry * 0.18f)}" stroke="$col" stroke-width="${fmt(swNum * 0.8f)}" stroke-linecap="round"/>""")
                        }
                        sb.appendLine("""  </g>""")
                    }
                    PlotStrokeKind.Freehand -> {
                        if (pts.size < 2) return@forEach
                        val ptStr = pts.joinToString(" ") { "${fmt(ox + it.x * box)},${fmt(oy + it.y * box)}" }
                        sb.appendLine("""  <polyline points="$ptStr" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round" stroke-linejoin="round"$dashAttr/>""")
                    }
                }
            }

            plot.symbols.filter { it.view == side }.forEach { sym ->
                val sx = ox + sym.normX * box
                val sy = oy + sym.normY * box
                val r = 11.5f * sym.scale
                val baseSw = (1.65f * sym.scale.coerceIn(0.75f, 1.5f))
                sb.appendLine("""  <g transform="translate(${fmt(sx)},${fmt(sy)}) rotate(${fmt(sym.rotationDeg)})">""")
                InclusionPlotSymbolLibrary.appendSvgOps(sb, sym.symbolId, r, baseSw, ::fmt)
                sb.appendLine("""  </g>""")
            }
        }

        val m = plot.metadata
        val title = m.stoneTitle.ifBlank { m.stoneRefNumber.ifBlank { "MineralAtlas Inclusion Plot" } }
        val subtitle = listOfNotNull(
            plot.mode.label,
            m.speciesVariety.takeIf(String::isNotBlank),
            m.weightCt.takeIf(String::isNotBlank)?.let { "$it ct" },
            m.measurementsMm.takeIf(String::isNotBlank)?.let { "$it mm" },
            m.examinationDate.takeIf(String::isNotBlank),
        ).joinToString(" · ")

        return buildString {
            appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height" width="$width" height="$height">""")
            appendLine("""  <rect width="100%" height="100%" fill="#FFFFFF"/>""")
            appendLine("""  <text x="40" y="42" font-size="22" font-weight="bold" fill="#0F172A" font-family="sans-serif">${esc(title)}</text>""")
            appendLine("""  <text x="40" y="66" font-size="13" fill="#475569" font-family="sans-serif">${esc(subtitle)}</text>""")
            appendLine("""  <text x="40" y="86" font-size="11" fill="#64748B" font-family="sans-serif">Template: ${esc(plot.template.displayLabel)} · Magnification: ${esc(m.magnification)} · Status: ${esc(m.originStatus.label)}</text>""")

            if (plot.template.source == PlotTemplateSource.CutLibraryClassic &&
                !embeddedTemplateDataUri.isNullOrBlank() &&
                plot.symbols.none { it.view == PlotViewSide.Pavilion } &&
                plot.strokes.none { it.view == PlotViewSide.Pavilion }
            ) {
                val singleBox = 410f
                val singleOx = (width - singleBox) / 2f
                val singleOy = 115f
                val heading = if (plot.template.isSideProfileTemplate) "CLASSIC SIDE PROFILE" else "CLASSIC MULTI-VIEW"
                appendLine("""  <rect x="${fmt(singleOx)}" y="${fmt(singleOy)}" width="${fmt(singleBox)}" height="${fmt(singleBox)}" rx="10" fill="#FFFFFF" stroke="#CBD5E1" stroke-width="1.2"/>""")
                appendLine("""  <text x="${fmt(singleOx + singleBox / 2f)}" y="${fmt(singleOy - 10f)}" font-size="14" font-weight="bold" text-anchor="middle" fill="#1E293B" font-family="sans-serif">$heading</text>""")
                appendLine("""  <image href="$embeddedTemplateDataUri" x="${fmt(singleOx + 16f)}" y="${fmt(singleOy + 16f)}" width="${fmt(singleBox - 32f)}" height="${fmt(singleBox - 32f)}" preserveAspectRatio="xMidYMid meet"/>""")
                appendMarksForSide(this, PlotViewSide.Crown, singleOx, singleOy, singleBox)
            } else {
                // Crown Panel
                appendLine("""  <rect x="${fmt(crownOx)}" y="${fmt(crownOy)}" width="${fmt(panelSize)}" height="${fmt(panelSize)}" rx="10" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
                appendLine("""  <text x="${fmt(crownOx + panelSize / 2f)}" y="${fmt(crownOy - 10f)}" font-size="14" font-weight="bold" text-anchor="middle" fill="#1E293B" font-family="sans-serif">CROWN</text>""")
                if (!embeddedTemplateDataUri.isNullOrBlank() && plot.template.source == PlotTemplateSource.CutLibraryClassic) {
                    appendLine("""  <image href="$embeddedTemplateDataUri" x="${fmt(crownOx + 14f)}" y="${fmt(crownOy + 14f)}" width="${fmt(panelSize - 28f)}" height="${fmt(panelSize - 28f)}" preserveAspectRatio="xMidYMid meet"/>""")
                } else if (crownVector != null) {
                    appendVectorCut(this, crownVector, crownOx, crownOy, panelSize)
                } else {
                    appendBuiltInOutline(this, plot.template.builtInId, crownOx, crownOy, panelSize, false)
                }
                appendMarksForSide(this, PlotViewSide.Crown, crownOx, crownOy, panelSize)

                // Pavilion Panel
                appendLine("""  <rect x="${fmt(pavOx)}" y="${fmt(pavOy)}" width="${fmt(panelSize)}" height="${fmt(panelSize)}" rx="10" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
                appendLine("""  <text x="${fmt(pavOx + panelSize / 2f)}" y="${fmt(pavOy - 10f)}" font-size="14" font-weight="bold" text-anchor="middle" fill="#1E293B" font-family="sans-serif">PAVILION</text>""")
                if (!embeddedTemplateDataUri.isNullOrBlank() && plot.template.source == PlotTemplateSource.CutLibraryClassic) {
                    appendLine("""  <image href="$embeddedTemplateDataUri" x="${fmt(pavOx + 14f)}" y="${fmt(pavOy + 14f)}" width="${fmt(panelSize - 28f)}" height="${fmt(panelSize - 28f)}" preserveAspectRatio="xMidYMid meet"/>""")
                } else if (pavilionVector != null) {
                    appendVectorCut(this, pavilionVector, pavOx, pavOy, panelSize)
                } else {
                    appendBuiltInOutline(this, plot.template.builtInId, pavOx, pavOy, panelSize, true)
                }
                appendMarksForSide(this, PlotViewSide.Pavilion, pavOx, pavOy, panelSize)
            }

            // Legend & Notes Footer
            val usedSummary = plot.symbols.groupBy { it.symbolId }.entries.take(8).joinToString("   |   ") { (id, list) ->
                val def = SYMBOLS_BY_ID[id]
                val abbr = def?.shortCode?.let { " ($it)" } ?: ""
                "${displayLabelForSymbolId(id)}$abbr ×${list.size}"
            }.ifBlank { "No standard symbols plotted" }
            appendLine("""  <text x="40" y="555" font-size="12" font-weight="bold" fill="#0F172A" font-family="sans-serif">Key (Red = Internal · Green = External · Red+Green = Cavity/IndN/Knot/LDH · Black = EF/Metalwork):</text>""")
            appendLine("""  <text x="40" y="578" font-size="11.5" fill="#334155" font-family="sans-serif">${esc(usedSummary)}</text>""")
            if (m.nonPlottedCharacteristics.isNotEmpty()) {
                appendLine("""  <text x="40" y="598" font-size="11.5" fill="#334155" font-family="sans-serif">Non-Plotted Report Comments: ${esc(m.nonPlottedCharacteristics.joinToString(", "))}</text>""")
            }
            if (m.treatmentObservations.isNotBlank()) {
                appendLine("""  <text x="40" y="618" font-size="11.5" fill="#334155" font-family="sans-serif">Treatments Observed: ${esc(m.treatmentObservations)} · Clarity Note: ${esc(m.observedClarityNote)}</text>""")
            }
            if (m.inclusionDescription.isNotBlank() || m.examinerNotes.isNotBlank()) {
                val combinedNotes = listOf(m.inclusionDescription, m.examinerNotes).filter(String::isNotBlank).joinToString(" — ").take(140)
                appendLine("""  <text x="40" y="640" font-size="11.5" fill="#334155" font-family="sans-serif">Notes: ${esc(combinedNotes)}</text>""")
            }
            appendLine("""  <text x="40" y="725" font-size="10.5" fill="#64748B" font-family="sans-serif">${esc(DISCLAIMER_TEXT)}</text>""")
            appendLine("""</svg>""")
        }
    }

    fun normalizeSearch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase(Locale.US).trim()
    }
}
