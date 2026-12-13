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
    Red("red", "Internal (Red)"),
    Green("green", "External / Blemish (Green)"),
    RedGreen("red_green", "Surface-Reaching (Red + Green)"),
    Blue("blue", "Custom / Note (Blue)");

    companion object {
        fun fromKey(raw: String?): PlotSymbolColorRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Red
    }
}

internal enum class PlotStrokeKind(val key: String, val label: String) {
    Freehand("freehand", "Freehand"),
    Line("line", "Line"),
    Curve("curve", "Curve");

    companion object {
        fun fromKey(raw: String?): PlotStrokeKind =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Freehand
    }
}

internal enum class PlotTemplateSource(val key: String, val label: String) {
    BuiltIn("builtin", "Built-In Public Template"),
    CutLibraryVector("cut_vector", "Diamond Cut Archive Vector"),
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
)

internal data class UnifiedPlottedSymbol(
    val id: String,
    val symbolId: String,
    val view: PlotViewSide,
    val normX: Float,           // 0f..1f within diagram square/frame
    val normY: Float,           // 0f..1f within diagram square/frame
    val scale: Float = 1.0f,    // 0.5f..2.4f
    val rotationDeg: Float = 0f,// -180f..180f
    val note: String = "",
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
)

internal data class PlotTemplateSelection(
    val source: PlotTemplateSource = PlotTemplateSource.BuiltIn,
    val builtInId: String = "round_brilliant",
    val crownCutId: String? = null,
    val pavilionCutId: String? = null,
    val displayLabel: String = "Round Brilliant",
    val customImageFilename: String? = null,
    val isVerifiedPair: Boolean = false,
    val isCombinedSingleArtwork: Boolean = false,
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
    val schemaVersion: Int = 2,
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
     * 28 verified plotting symbols explicitly distinguishing Standardized GIA-aligned symbols (22)
     * from Colored-Stone / MineralAtlas Original symbols (6).
     */
    val ALL_SYMBOLS: List<UnifiedPlotSymbolDef> = listOf(
        // ── Standardized GIA-aligned Internal Inclusions (Red) ──────────────
        UnifiedPlotSymbolDef("sym_crystal", "Crystal", "Xtl", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Mineral crystal enclosed within the host stone (solid red closed contour)."),
        UnifiedPlotSymbolDef("sym_pinpoint", "Pinpoint", "Pp", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Minute crystal appearing as a tiny dot at 10× magnification (red dot)."),
        UnifiedPlotSymbolDef("sym_cloud", "Cloud", "Cld", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Tightly grouped cluster of pinpoints appearing hazy (red dotted perimeter)."),
        UnifiedPlotSymbolDef("sym_feather", "Feather", "Fth", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Internal break, cleavage, or fracture reflecting light (red feathered line)."),
        UnifiedPlotSymbolDef("sym_needle", "Needle", "Ndl", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Long, thin, rod-like included crystal (fine red linear bar)."),
        UnifiedPlotSymbolDef("sym_twinning_wisp", "Twinning Wisp", "TW", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Series of pinpoints, clouds, or crystals aligned along a diamond twinning plane (red wavy ribbon)."),
        UnifiedPlotSymbolDef("sym_internal_graining", "Internal Graining", "IG", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Internal irregular crystal growth lines, planes, or phantom zones (red dashed lines)."),
        UnifiedPlotSymbolDef("sym_bearded_girdle", "Bearded Girdle", "BG", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Fine hair-like feathers extending inward from the girdle edge (short red tick strokes)."),
        UnifiedPlotSymbolDef("sym_laser_drill_hole", "Laser Drill Hole", "LDH", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Surface-reaching microscopic laser tunnel bored to reach an internal inclusion (red straight line with dot)."),
        UnifiedPlotSymbolDef("sym_internal_laser", "Internal Laser Drilling", "ILD", PlotSymbolColorRole.Red, "Internal", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Non-surface-reaching laser-induced internal fracture network (KM/ILD; red zigzag cluster)."),

        // ── Standardized GIA-aligned Surface-Reaching Features (Red + Green) ─
        UnifiedPlotSymbolDef("sym_knot", "Knot", "Knt", PlotSymbolColorRole.RedGreen, "Surface-Reaching", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Included diamond crystal reaching the polished surface (red polygon bordered in green)."),
        UnifiedPlotSymbolDef("sym_indented_natural", "Indented Natural", "IN", PlotSymbolColorRole.RedGreen, "Surface-Reaching", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Portion of original rough crystal surface dipping below the finished contour (red & green bracketed outline)."),
        UnifiedPlotSymbolDef("sym_cavity", "Cavity", "Cav", PlotSymbolColorRole.RedGreen, "Surface-Reaching", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Large or angular surface opening where a crystal dropped out or fractured (red ring with green rim)."),
        UnifiedPlotSymbolDef("sym_chip", "Chip", "Chp", PlotSymbolColorRole.RedGreen, "Surface-Reaching", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Shallow opening at the girdle edge, facet junction, or culet (red/green notched wedge)."),

        // ── Standardized GIA-aligned External Blemishes (Green) ─────────────
        UnifiedPlotSymbolDef("sym_natural", "Natural", "Nat", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Unpolished original rough crystal skin left on or near the girdle (green double-bar outline)."),
        UnifiedPlotSymbolDef("sym_extra_facet", "Extra Facet", "EF", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Unplanned facet placed without symmetry, often near girdle or pavilion (green outlined polygon)."),
        UnifiedPlotSymbolDef("sym_polish_line", "Polish Line", "PL", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Fine parallel wheel-polishing lines confined to a single facet (parallel green strokes)."),
        UnifiedPlotSymbolDef("sym_abrasion", "Abrasion", "Abr", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Series of minute nicks along facet junctions giving a white fuzzy appearance (green hatched edge)."),
        UnifiedPlotSymbolDef("sym_nick", "Nick", "Nck", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Small notch on a girdle or facet edge with negligible depth (small green V-notch)."),
        UnifiedPlotSymbolDef("sym_scratch", "Scratch", "Scr", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.ColoredGemstone, PlotterMode.Custom),
            "Thin linear white surface mark across one or more facets (curved green line)."),
        UnifiedPlotSymbolDef("sym_burn_mark", "Burn Mark", "Brn", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Hazy whitish surface clouding caused by excessive heat during polishing or torch work (green stippled ring)."),
        UnifiedPlotSymbolDef("sym_lizard_skin", "Lizard Skin", "LS", PlotSymbolColorRole.Green, "External Blemish", true,
            setOf(PlotterMode.Diamond, PlotterMode.Custom),
            "Wavy or bumpy uneven polish texture on a facet surface (green wavy parallel arcs)."),

        // ── Colored-Stone & MineralAtlas Original Bench Symbols (6) ─────────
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

    val SYMBOLS_BY_ID: Map<String, UnifiedPlotSymbolDef> = ALL_SYMBOLS.associateBy { it.id }

    fun symbolsForMode(mode: PlotterMode): List<UnifiedPlotSymbolDef> =
        if (mode == PlotterMode.Custom) ALL_SYMBOLS else ALL_SYMBOLS.filter { mode in it.applicableModes }

    /**
     * Evaluates whether a `CutReference` from the shared Diamond Shapes & Cuts library is valid
     * for inclusion plotting. Excludes side profiles, 3D/perspective drawings, and unclassified
     * `Unknown` views while preserving all verified Crown, Pavilion, Combined, and Face-up geometry.
     */
    fun evaluateCutCompatibility(cut: CutReference): CutTemplateCompatibilityResult {
        val view = cut.illustrations.firstOrNull()?.view ?: CutView.Unknown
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
    fun templateSelectionFromCut(
        cut: CutReference,
        audit: CutLibraryPlottingAudit,
    ): PlotTemplateSelection {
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
            UnifiedPlottedSymbol(
                id = m.id.ifBlank { "migrated_${m.symbolId}_${m.normX}_${m.normY}" },
                symbolId = if (m.symbolId in SYMBOLS_BY_ID) m.symbolId else "sym_custom_marker",
                view = PlotViewSide.fromKey(m.view),
                normX = m.normX.coerceIn(0.03f, 0.97f),
                normY = m.normY.coerceIn(0.03f, 0.97f),
                scale = m.scale.coerceIn(0.5f, 2.4f),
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
            val radius = (hitRadiusNorm * s.scale.coerceIn(0.7f, 1.8f)).coerceAtLeast(0.045f)
            hypot((s.normX - normX).toDouble(), (s.normY - normY).toDouble()) <= radius
        }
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
                    val tag = if (def?.isStandardizedGia == true) "Std" else "Orig"
                    "${s.view.label} · ${def?.label ?: s.symbolId} [$tag]"
                }.forEach { (k, list) ->
                    val notesStr = list.mapNotNull { it.note.takeIf(String::isNotBlank) }.joinToString("; ")
                    appendLine("  • $k (×${list.size})${if (notesStr.isNotBlank()) " — $notesStr" else ""}")
                }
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

        fun colorHex(role: PlotSymbolColorRole): String = when (role) {
            PlotSymbolColorRole.Red -> "#D32F2F"
            PlotSymbolColorRole.Green -> "#2E7D32"
            PlotSymbolColorRole.RedGreen -> "#D32F2F"
            PlotSymbolColorRole.Blue -> "#1565C0"
        }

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
                if (st.points.size < 2) return@forEach
                val col = colorHex(st.colorRole)
                val sw = fmt((st.strokeWidthNorm * box).coerceIn(1.2f, 10f))
                when (st.kind) {
                    PlotStrokeKind.Line -> {
                        val a = st.points.first()
                        val b = st.points.last()
                        sb.appendLine("""  <line x1="${fmt(ox + a.x * box)}" y1="${fmt(oy + a.y * box)}" x2="${fmt(ox + b.x * box)}" y2="${fmt(oy + b.y * box)}" stroke="$col" stroke-width="$sw" stroke-linecap="round"/>""")
                    }
                    PlotStrokeKind.Curve -> {
                        val a = st.points.first()
                        val b = st.points.last()
                        val mid = st.points[st.points.size / 2]
                        sb.appendLine("""  <path d="M ${fmt(ox + a.x * box)} ${fmt(oy + a.y * box)} Q ${fmt(ox + mid.x * box)} ${fmt(oy + mid.y * box)} ${fmt(ox + b.x * box)} ${fmt(oy + b.y * box)}" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round"/>""")
                    }
                    PlotStrokeKind.Freehand -> {
                        val pts = st.points.joinToString(" ") { "${fmt(ox + it.x * box)},${fmt(oy + it.y * box)}" }
                        sb.appendLine("""  <polyline points="$pts" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round" stroke-linejoin="round"/>""")
                    }
                }
            }

            plot.symbols.filter { it.view == side }.forEach { sym ->
                val def = SYMBOLS_BY_ID[sym.symbolId]
                val col = colorHex(def?.colorRole ?: PlotSymbolColorRole.Red)
                val sx = ox + sym.normX * box
                val sy = oy + sym.normY * box
                val r = 10f * sym.scale
                sb.appendLine("""  <g transform="translate(${fmt(sx)},${fmt(sy)}) rotate(${fmt(sym.rotationDeg)})">""")
                when (sym.symbolId) {
                    "sym_pinpoint" -> sb.appendLine("""    <circle cx="0" cy="0" r="${fmt(r * 0.32f)}" fill="$col"/>""")
                    "sym_cloud" -> sb.appendLine("""    <circle cx="0" cy="0" r="${fmt(r * 1.15f)}" fill="none" stroke="$col" stroke-width="1.6" stroke-dasharray="2.5,3"/>""")
                    "sym_needle" -> sb.appendLine("""    <line x1="${fmt(-r * 1.3f)}" y1="${fmt(-r * 0.4f)}" x2="${fmt(r * 1.3f)}" y2="${fmt(r * 0.4f)}" stroke="$col" stroke-width="1.8"/>""")
                    "sym_feather", "sym_filled_fissure" -> {
                        sb.appendLine("""    <path d="M ${fmt(-r)} ${fmt(r * 0.4f)} Q 0 ${fmt(-r * 0.7f)} ${fmt(r)} ${fmt(-r * 0.2f)}" fill="none" stroke="$col" stroke-width="1.8"/>""")
                        if (sym.symbolId == "sym_filled_fissure") {
                            sb.appendLine("""    <path d="M ${fmt(-r * 0.8f)} ${fmt(r * 0.7f)} Q 0 ${fmt(-r * 0.3f)} ${fmt(r * 0.8f)} ${fmt(r * 0.1f)}" fill="none" stroke="#2E7D32" stroke-width="1.4"/>""")
                        }
                    }
                    "sym_cavity", "sym_knot", "sym_indented_natural", "sym_chip" -> {
                        sb.appendLine("""    <circle cx="0" cy="0" r="${fmt(r * 0.9f)}" fill="none" stroke="#2E7D32" stroke-width="2.0"/>""")
                        sb.appendLine("""    <circle cx="0" cy="0" r="${fmt(r * 0.55f)}" fill="none" stroke="#D32F2F" stroke-width="1.6"/>""")
                    }
                    "sym_silk" -> {
                        sb.appendLine("""    <line x1="${fmt(-r)}" y1="${fmt(-r * 0.6f)}" x2="${fmt(r)}" y2="${fmt(r * 0.6f)}" stroke="$col" stroke-width="1.3"/>""")
                        sb.appendLine("""    <line x1="${fmt(-r)}" y1="${fmt(r * 0.6f)}" x2="${fmt(r)}" y2="${fmt(-r * 0.6f)}" stroke="$col" stroke-width="1.3"/>""")
                        sb.appendLine("""    <line x1="${fmt(-r)}" y1="0" x2="${fmt(r)}" y2="0" stroke="$col" stroke-width="1.3"/>""")
                    }
                    "sym_polish_line", "sym_abrasion", "sym_scratch" -> {
                        sb.appendLine("""    <line x1="${fmt(-r)}" y1="${fmt(-r * 0.3f)}" x2="${fmt(r)}" y2="${fmt(-r * 0.3f)}" stroke="#2E7D32" stroke-width="1.6"/>""")
                        sb.appendLine("""    <line x1="${fmt(-r * 0.8f)}" y1="${fmt(r * 0.3f)}" x2="${fmt(r * 0.8f)}" y2="${fmt(r * 0.3f)}" stroke="#2E7D32" stroke-width="1.6"/>""")
                    }
                    else -> {
                        sb.appendLine("""    <circle cx="0" cy="0" r="${fmt(r * 0.75f)}" fill="none" stroke="$col" stroke-width="1.8"/>""")
                        sb.appendLine("""    <text x="0" y="${fmt(r * 0.28f)}" font-size="${fmt((r * 0.72f).coerceIn(7f, 16f))}" text-anchor="middle" fill="$col" font-family="sans-serif">${esc(def?.shortCode ?: "X")}</text>""")
                    }
                }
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

            // Crown Panel
            appendLine("""  <rect x="${fmt(crownOx)}" y="${fmt(crownOy)}" width="${fmt(panelSize)}" height="${fmt(panelSize)}" rx="10" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
            appendLine("""  <text x="${fmt(crownOx + panelSize / 2f)}" y="${fmt(crownOy - 10f)}" font-size="14" font-weight="bold" text-anchor="middle" fill="#1E293B" font-family="sans-serif">CROWN</text>""")
            if (crownVector != null) {
                appendVectorCut(this, crownVector, crownOx, crownOy, panelSize)
            } else {
                appendBuiltInOutline(this, plot.template.builtInId, crownOx, crownOy, panelSize, false)
            }
            appendMarksForSide(this, PlotViewSide.Crown, crownOx, crownOy, panelSize)

            // Pavilion Panel
            appendLine("""  <rect x="${fmt(pavOx)}" y="${fmt(pavOy)}" width="${fmt(panelSize)}" height="${fmt(panelSize)}" rx="10" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
            appendLine("""  <text x="${fmt(pavOx + panelSize / 2f)}" y="${fmt(pavOy - 10f)}" font-size="14" font-weight="bold" text-anchor="middle" fill="#1E293B" font-family="sans-serif">PAVILION</text>""")
            if (pavilionVector != null) {
                appendVectorCut(this, pavilionVector, pavOx, pavOy, panelSize)
            } else {
                appendBuiltInOutline(this, plot.template.builtInId, pavOx, pavOy, panelSize, true)
            }
            appendMarksForSide(this, PlotViewSide.Pavilion, pavOx, pavOy, panelSize)

            // Legend & Notes Footer
            val usedSummary = plot.symbols.groupBy { it.symbolId }.entries.take(8).joinToString("   |   ") { (id, list) ->
                val def = SYMBOLS_BY_ID[id]
                "${def?.label ?: id} (×${list.size})"
            }.ifBlank { "No symbols plotted" }
            appendLine("""  <text x="40" y="555" font-size="12" font-weight="bold" fill="#0F172A" font-family="sans-serif">Key (Red = Internal · Green = External · Red+Green = Surface-Reaching · Blue = Custom):</text>""")
            appendLine("""  <text x="40" y="578" font-size="11.5" fill="#334155" font-family="sans-serif">${esc(usedSummary)}</text>""")
            if (m.treatmentObservations.isNotBlank()) {
                appendLine("""  <text x="40" y="606" font-size="11.5" fill="#334155" font-family="sans-serif">Treatments Observed: ${esc(m.treatmentObservations)} · Clarity Note: ${esc(m.observedClarityNote)}</text>""")
            }
            if (m.inclusionDescription.isNotBlank() || m.examinerNotes.isNotBlank()) {
                val combinedNotes = listOf(m.inclusionDescription, m.examinerNotes).filter(String::isNotBlank).joinToString(" — ").take(140)
                appendLine("""  <text x="40" y="630" font-size="11.5" fill="#334155" font-family="sans-serif">Notes: ${esc(combinedNotes)}</text>""")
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
