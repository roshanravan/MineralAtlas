package com.roshanravan.mineralatlas

/**
 * Centralized, resolution-independent vector symbol library for the MineralAtlas
 * Gemstone & Diamond Inclusion Plotter (pure Kotlin, zero Android imports).
 *
 * Single source of truth shared across:
 *  - Symbol Picker previews
 *  - Interactive Jetpack Compose plotting canvas
 *  - Reference Plotting Legend
 *  - Pure-Kotlin SVG Export
 *  - Android Canvas PNG & PDF Export
 *  - Offline Visual Verification tooling
 *
 * Authoritative Reference:
 *  GIA Diamonds and Diamond Grading, Assignment 11 (Grading Clarity), page 20,
 *  "Plotting Symbols and Abbreviations" (15 Internal Characteristics + 11 External Characteristics).
 *  Original clean-room functional vector paths authored for MineralAtlas.
 *  MineralAtlas is NOT an official GIA product and is NOT endorsed by GIA.
 *
 * Scientific Color Palette (extracted from GIA DDG-11 p. 20 vector drawings; immune to dark-mode
 * dynamic recoloring):
 *  - Red   (#CD0D40): Internal characteristics & red components of multicolored symbols
 *  - Green (#00A786): External characteristics & green components of multicolored symbols
 *                     (replaces rasterized neon-green scan artifact with uniform GIA vector green)
 *  - Black (#1A1A1A): Extra Facet (EF), Metalwork (Metal), and girdle reference bar
 *  - Blue  (#1565C0): MineralAtlas custom observation marker only (never used for GIA standards)
 */

internal enum class PlotInk(val hex: String, val argb: Int, val label: String) {
    Red("#CD0D40", 0xFFCD0D40.toInt(), "Red (Internal)"),
    Green("#00A786", 0xFF00A786.toInt(), "Green (External)"),
    Black("#1A1A1A", 0xFF1A1A1A.toInt(), "Black (EF / Metalwork)"),
    Blue("#1565C0", 0xFF1565C0.toInt(), "Blue (Custom Note)");

    companion object {
        fun fromColorRole(role: PlotSymbolColorRole): PlotInk = when (role) {
            PlotSymbolColorRole.Red -> Red
            PlotSymbolColorRole.Green -> Green
            PlotSymbolColorRole.RedGreen -> Red
            PlotSymbolColorRole.Black -> Black
            PlotSymbolColorRole.Blue -> Blue
        }
    }
}

internal data class VecPt(val x: Float, val y: Float)

internal data class CubicSeg(
    val c1x: Float,
    val c1y: Float,
    val c2x: Float,
    val c2y: Float,
    val x: Float,
    val y: Float,
)

/**
 * Vector primitives in normalized symbol-local coordinates (-1.0f..+1.0f centered at origin).
 * Multicolored symbols are composed of independently colored primitives so individual paths
 * never collapse into a single tintable icon.
 */
internal sealed class SymbolVectorOp {
    abstract val ink: PlotInk

    data class Line(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        override val ink: PlotInk,
        val strokeFactor: Float = 1.0f,
        val dashNorm: List<Float>? = null,
    ) : SymbolVectorOp()

    data class Polyline(
        val points: List<VecPt>,
        val closed: Boolean,
        override val ink: PlotInk,
        val strokeFactor: Float = 1.0f,
        val dashNorm: List<Float>? = null,
    ) : SymbolVectorOp()

    data class CubicPath(
        val startX: Float,
        val startY: Float,
        val segments: List<CubicSeg>,
        val closed: Boolean,
        override val ink: PlotInk,
        val strokeFactor: Float = 1.0f,
        val dashNorm: List<Float>? = null,
    ) : SymbolVectorOp()

    data class Ellipse(
        val cx: Float = 0f,
        val cy: Float = 0f,
        val rx: Float,
        val ry: Float,
        override val ink: PlotInk,
        val strokeFactor: Float = 1.0f,
        val dashNorm: List<Float>? = null,
        val fill: Boolean = false,
    ) : SymbolVectorOp()

    data class Dot(
        val cx: Float = 0f,
        val cy: Float = 0f,
        val radius: Float,
        override val ink: PlotInk,
    ) : SymbolVectorOp()
}

internal data class NonPlottedCharacteristicDef(
    val id: String,
    val name: String,
    val note: String,
    val legacySymbolId: String? = null,
)

internal object InclusionPlotSymbolLibrary {

    const val REFERENCE_ATTRIBUTION =
        "Based on standard diamond clarity plotting conventions (GIA Diamonds and Diamond Grading, Assignment 11, p. 20). Original MineralAtlas vector implementation; not an official GIA product."

    const val PLOTTING_NOTES_TEXT =
        "Naturals and extra facets are always plotted for identification purposes. Black dashed lines are used to plot metalwork on mounted stones. Internal laser drilling, bearded girdle, lizard skin, etch channels, and natural radiation stains have no standard plotting symbols and are recorded as textual report comments."

    /**
     * Five characteristics explicitly noted in GIA DDG-11 p. 20 as having NO plotting symbol.
     * Recorded strictly as textual report observations — never offered as standard plotting symbols.
     */
    val NON_PLOTTED_CHARACTERISTICS: List<NonPlottedCharacteristicDef> = listOf(
        NonPlottedCharacteristicDef(
            id = "np_internal_laser_drilling",
            name = "Internal Laser Drilling",
            note = "Non-surface-reaching laser-induced internal fracture (KM/ILD). Distinct from Laser Drill-hole (LDH), which IS plotted.",
            legacySymbolId = "sym_internal_laser",
        ),
        NonPlottedCharacteristicDef(
            id = "np_bearded_girdle",
            name = "Bearded Girdle",
            note = "Minute hair-like feathers extending inward from the girdle edge; noted in report comments rather than plotted.",
            legacySymbolId = "sym_bearded_girdle",
        ),
        NonPlottedCharacteristicDef(
            id = "np_lizard_skin",
            name = "Lizard Skin",
            note = "Wavy or bumpy uneven polish texture on a facet surface; noted in report comments rather than plotted.",
            legacySymbolId = "sym_lizard_skin",
        ),
        NonPlottedCharacteristicDef(
            id = "np_etch_channels",
            name = "Etch Channels",
            note = "Angular internal dissolution tunnels; noted in report comments rather than plotted.",
        ),
        NonPlottedCharacteristicDef(
            id = "np_natural_radiation_stains",
            name = "Natural Radiation Stains",
            note = "Green or brown natural surface/near-surface irradiation patches; noted in report comments rather than plotted.",
        ),
    )

    val LEGACY_RETIRED_SYMBOL_LABELS: Map<String, String> = mapOf(
        "sym_bearded_girdle" to "Legacy Annotation: Bearded Girdle (Non-Plotted per GIA Ref.)",
        "sym_internal_laser" to "Legacy Annotation: Internal Laser Drilling (Non-Plotted per GIA Ref.)",
        "sym_lizard_skin" to "Legacy Annotation: Lizard Skin (Non-Plotted per GIA Ref.)",
    )

    /**
     * Complete vector definitions for all 26 GIA standard plotting representations
     * (15 Internal + 11 External) plus 6 Colored-Stone / Original bench symbols.
     */
    private val VECTOR_MAP: Map<String, List<SymbolVectorOp>> = mapOf(
        // ====================================================================
        // 15 INTERNAL CHARACTERISTICS (GIA DDG-11 p. 20)
        // ====================================================================

        // 1. Bruise (Br) — Red small crossing X strokes
        "sym_bruise" to listOf(
            SymbolVectorOp.Line(-0.42f, -0.52f, 0.44f, 0.52f, PlotInk.Red, 1.05f),
            SymbolVectorOp.Line(0.50f, -0.44f, -0.48f, 0.48f, PlotInk.Red, 1.05f),
        ),

        // 2. Cavity (Cv) — Green irregular closed outline + Red parallel diagonal internal hatching
        "sym_cavity" to listOf(
            // Internal red hatching lines clipped inside the irregular green contour
            SymbolVectorOp.Line(-0.78f, -0.10f, -0.06f, -0.60f, PlotInk.Red, 0.90f),
            SymbolVectorOp.Line(-0.80f, 0.22f, 0.34f, -0.56f, PlotInk.Red, 0.90f),
            SymbolVectorOp.Line(-0.62f, 0.46f, 0.62f, -0.38f, PlotInk.Red, 0.90f),
            SymbolVectorOp.Line(-0.34f, 0.60f, 0.78f, -0.14f, PlotInk.Red, 0.90f),
            SymbolVectorOp.Line(0.02f, 0.64f, 0.80f, 0.14f, PlotInk.Red, 0.90f),
            // Outer irregular organic closed green rim drawn on top so strokes meet cleanly
            SymbolVectorOp.CubicPath(
                startX = -0.82f,
                startY = -0.16f,
                segments = listOf(
                    CubicSeg(-0.78f, -0.62f, -0.10f, -0.74f, 0.42f, -0.52f),
                    CubicSeg(0.84f, -0.34f, 0.94f, 0.16f, 0.68f, 0.46f),
                    CubicSeg(0.42f, 0.74f, -0.26f, 0.76f, -0.64f, 0.46f),
                    CubicSeg(-0.86f, 0.28f, -0.86f, 0.08f, -0.82f, -0.16f),
                ),
                closed = true,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
            ),
        ),

        // 3. Chip (Ch) — Red ONLY open inverted-V angular caret (∧)
        "sym_chip" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.72f, 0.42f), VecPt(0.10f, -0.50f), VecPt(0.62f, 0.48f)),
                closed = false,
                ink = PlotInk.Red,
                strokeFactor = 1.05f,
            ),
        ),

        // 4. Cleavage (Clv) — Red two parallel slanted diagonal lines (//)
        "sym_cleavage" to listOf(
            SymbolVectorOp.Line(-0.56f, 0.62f, 0.20f, -0.58f, PlotInk.Red, 1.05f),
            SymbolVectorOp.Line(-0.14f, 0.62f, 0.62f, -0.58f, PlotInk.Red, 1.05f),
        ),

        // 5. Cloud (Cld) — Red finely dotted horizontal oval perimeter (22 discrete dots for renderer-independent fidelity)
        "sym_cloud" to (0 until 22).map { i ->
            val a = i * (2.0 * kotlin.math.PI / 22.0)
            SymbolVectorOp.Dot(
                cx = (0.94 * kotlin.math.cos(a)).toFloat(),
                cy = (0.60 * kotlin.math.sin(a)).toFloat(),
                radius = 0.068f,
                ink = PlotInk.Red,
            )
        },

        // 6. Crystal (Xtl) — Red irregular organic closed crystal outline (NOT a geometric circle)
        "sym_crystal" to listOf(
            SymbolVectorOp.CubicPath(
                startX = -0.68f,
                startY = -0.06f,
                segments = listOf(
                    CubicSeg(-0.66f, -0.44f, -0.18f, -0.60f, 0.22f, -0.46f),
                    CubicSeg(0.56f, -0.34f, 0.78f, -0.08f, 0.68f, 0.20f),
                    CubicSeg(0.58f, 0.46f, 0.08f, 0.60f, -0.28f, 0.50f),
                    CubicSeg(-0.56f, 0.42f, -0.70f, 0.18f, -0.68f, -0.06f),
                ),
                closed = true,
                ink = PlotInk.Red,
                strokeFactor = 1.05f,
            ),
        ),

        // 7. Feather (Ftr) — Red sinuous S-curved fracture line
        "sym_feather" to listOf(
            SymbolVectorOp.CubicPath(
                startX = -0.82f,
                startY = 0.50f,
                segments = listOf(
                    CubicSeg(-0.34f, 0.52f, -0.30f, -0.26f, 0.12f, -0.36f),
                    CubicSeg(0.42f, -0.42f, 0.64f, -0.30f, 0.80f, -0.48f),
                ),
                closed = false,
                ink = PlotInk.Red,
                strokeFactor = 1.05f,
            ),
        ),

        // 8. Grain Center (GrCnt) — Red 6-ray intersecting asterisk (longer horizontal + two diagonals)
        "sym_grain_center" to listOf(
            SymbolVectorOp.Line(-0.74f, 0.0f, 0.74f, 0.0f, PlotInk.Red, 1.0f),
            SymbolVectorOp.Line(-0.34f, -0.46f, 0.34f, 0.46f, PlotInk.Red, 1.0f),
            SymbolVectorOp.Line(0.34f, -0.46f, -0.34f, 0.46f, PlotInk.Red, 1.0f),
        ),

        // 9. Indented Natural (IndN) — Red outer inverted-V + Green inner nested inverted-V
        "sym_indented_natural" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.62f, 0.52f), VecPt(0.02f, -0.72f), VecPt(0.64f, 0.52f)),
                closed = false,
                ink = PlotInk.Red,
                strokeFactor = 1.05f,
            ),
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.50f, 0.74f), VecPt(0.02f, -0.24f), VecPt(0.54f, 0.74f)),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
            ),
        ),

        // 10. Internal Graining (IntGr) — Red gently waving finely-dashed line (6 discrete dashes)
        "sym_internal_graining" to listOf(
            SymbolVectorOp.Line(-0.96f, 0.48f, -0.74f, 0.36f, PlotInk.Red, 0.95f),
            SymbolVectorOp.Line(-0.58f, 0.26f, -0.36f, 0.10f, PlotInk.Red, 0.95f),
            SymbolVectorOp.Line(-0.22f, -0.02f, 0.02f, -0.14f, PlotInk.Red, 0.95f),
            SymbolVectorOp.Line(0.18f, -0.18f, 0.42f, -0.22f, PlotInk.Red, 0.95f),
            SymbolVectorOp.Line(0.56f, -0.26f, 0.76f, -0.34f, PlotInk.Red, 0.95f),
            SymbolVectorOp.Line(0.86f, -0.40f, 0.98f, -0.48f, PlotInk.Red, 0.95f),
        ),

        // 11. Knot (K) — Green outer irregular crystal polygon + Red inner nested polygon
        "sym_knot" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(
                    VecPt(-0.64f, -0.34f),
                    VecPt(0.04f, -0.72f),
                    VecPt(0.60f, -0.36f),
                    VecPt(0.68f, 0.34f),
                    VecPt(0.16f, 0.70f),
                    VecPt(-0.44f, 0.44f),
                ),
                closed = true,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
            ),
            SymbolVectorOp.Polyline(
                points = listOf(
                    VecPt(-0.36f, -0.22f),
                    VecPt(0.04f, -0.44f),
                    VecPt(0.36f, -0.16f),
                    VecPt(0.38f, 0.28f),
                    VecPt(-0.04f, 0.42f),
                    VecPt(-0.28f, 0.18f),
                ),
                closed = true,
                ink = PlotInk.Red,
                strokeFactor = 1.0f,
            ),
        ),

        // 12. Laser Drill-hole (LDH) — Green outer small ring + Red central dot
        "sym_laser_drill_hole" to listOf(
            SymbolVectorOp.Ellipse(
                cx = 0f,
                cy = 0f,
                rx = 0.46f,
                ry = 0.48f,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
                fill = false,
            ),
            SymbolVectorOp.Dot(0f, 0f, 0.14f, PlotInk.Red),
        ),

        // 13. Needle (Ndl) — Red single short straight slanted line (/)
        "sym_needle" to listOf(
            SymbolVectorOp.Line(-0.44f, 0.44f, 0.44f, -0.44f, PlotInk.Red, 1.05f),
        ),

        // 14. Pinpoint (Pp) — Red tiny solid dot
        "sym_pinpoint" to listOf(
            SymbolVectorOp.Dot(0f, 0f, 0.17f, PlotInk.Red),
        ),

        // 15. Twinning Wisp (W) — Red curved arc with two perpendicular crossing ticks near both ends
        "sym_twinning_wisp" to listOf(
            SymbolVectorOp.CubicPath(
                startX = -0.84f,
                startY = 0.44f,
                segments = listOf(
                    CubicSeg(-0.36f, 0.46f, 0.36f, 0.04f, 0.78f, -0.48f),
                ),
                closed = false,
                ink = PlotInk.Red,
                strokeFactor = 1.05f,
            ),
            // Lower-left crossing tick
            SymbolVectorOp.Line(-0.56f, 0.16f, -0.34f, 0.64f, PlotInk.Red, 0.95f),
            // Upper-right crossing tick
            SymbolVectorOp.Line(0.42f, -0.52f, 0.76f, -0.18f, PlotInk.Red, 0.95f),
        ),

        // ====================================================================
        // 11 EXTERNAL CHARACTERISTICS (GIA DDG-11 p. 20)
        // ====================================================================

        // 16. Abrasions (Abr) — Green textured zig-zag / micro-hatched edge strip
        "sym_abrasion" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(
                    VecPt(-0.88f, -0.06f), VecPt(-0.74f, 0.24f),
                    VecPt(-0.58f, -0.12f), VecPt(-0.42f, 0.22f),
                    VecPt(-0.26f, -0.16f), VecPt(-0.10f, 0.18f),
                    VecPt(0.06f, -0.18f), VecPt(0.22f, 0.16f),
                    VecPt(0.38f, -0.22f), VecPt(0.54f, 0.12f),
                    VecPt(0.70f, -0.24f), VecPt(0.86f, 0.08f),
                ),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 0.90f,
            ),
            SymbolVectorOp.Line(-0.86f, 0.06f, 0.86f, -0.08f, PlotInk.Green, 0.70f),
        ),

        // 17. Natural (N) — Green open inverted-V angular caret (∧)
        "sym_natural" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.66f, 0.44f), VecPt(0.02f, -0.54f), VecPt(0.66f, 0.46f)),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
            ),
        ),

        // 18. Natural confined to girdle (N) — Green stroke parallel outside Black girdle reference bar
        "sym_natural_girdle" to listOf(
            SymbolVectorOp.Line(-0.68f, -0.02f, 0.66f, -0.32f, PlotInk.Green, 1.10f),
            SymbolVectorOp.Line(-0.74f, 0.30f, 0.74f, 0.00f, PlotInk.Black, 1.00f),
        ),

        // 19. Nick (Nk) — Small sharp downward-pointing open Green V-notch (∨)
        "sym_nick" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.32f, -0.34f), VecPt(0.0f, 0.36f), VecPt(0.32f, -0.34f)),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 1.10f,
            ),
        ),

        // 20. Pit (Pit) — Green tiny solid dot
        "sym_pit" to listOf(
            SymbolVectorOp.Dot(0f, 0f, 0.17f, PlotInk.Green),
        ),

        // 21. Polish Lines (PL) — Green closely spaced parallel diagonal hatching strokes (//////)
        "sym_polish_line" to listOf(
            SymbolVectorOp.Line(-0.74f, 0.48f, -0.26f, -0.48f, PlotInk.Green, 0.90f),
            SymbolVectorOp.Line(-0.48f, 0.48f, 0.00f, -0.48f, PlotInk.Green, 0.90f),
            SymbolVectorOp.Line(-0.22f, 0.48f, 0.26f, -0.48f, PlotInk.Green, 0.90f),
            SymbolVectorOp.Line(0.04f, 0.48f, 0.52f, -0.48f, PlotInk.Green, 0.90f),
            SymbolVectorOp.Line(0.30f, 0.48f, 0.78f, -0.48f, PlotInk.Green, 0.90f),
        ),

        // 22. Burn Mark (Brn) — Green irregular looped/curly hazy surface squiggle
        "sym_burn_mark" to listOf(
            SymbolVectorOp.CubicPath(
                startX = -0.62f,
                startY = 0.44f,
                segments = listOf(
                    CubicSeg(-0.76f, -0.02f, -0.62f, -0.52f, -0.24f, -0.44f),
                    CubicSeg(0.08f, -0.38f, 0.02f, 0.06f, -0.24f, 0.02f),
                    CubicSeg(-0.46f, -0.02f, -0.22f, -0.56f, 0.24f, -0.44f),
                    CubicSeg(0.64f, -0.34f, 0.74f, 0.10f, 0.46f, 0.24f),
                    CubicSeg(0.24f, 0.34f, 0.14f, -0.06f, 0.40f, -0.08f),
                    CubicSeg(0.68f, -0.10f, 0.76f, 0.30f, 0.56f, 0.48f),
                ),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 0.98f,
            ),
        ),

        // 23. Scratch (S) — Green short gently kinked linear scratch stroke
        "sym_scratch" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(
                    VecPt(-0.76f, 0.22f),
                    VecPt(-0.14f, 0.26f),
                    VecPt(0.28f, -0.18f),
                    VecPt(0.76f, -0.24f),
                ),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 1.05f,
            ),
        ),

        // 24. Surface Graining (SGr) — Green gently curving finely-dashed line (6 discrete dashes)
        "sym_surface_graining" to listOf(
            SymbolVectorOp.Line(-0.96f, 0.42f, -0.74f, 0.30f, PlotInk.Green, 0.95f),
            SymbolVectorOp.Line(-0.58f, 0.22f, -0.36f, 0.10f, PlotInk.Green, 0.95f),
            SymbolVectorOp.Line(-0.20f, 0.02f, 0.04f, -0.08f, PlotInk.Green, 0.95f),
            SymbolVectorOp.Line(0.20f, -0.12f, 0.44f, -0.18f, PlotInk.Green, 0.95f),
            SymbolVectorOp.Line(0.58f, -0.22f, 0.78f, -0.32f, PlotInk.Green, 0.95f),
            SymbolVectorOp.Line(0.88f, -0.38f, 0.98f, -0.44f, PlotInk.Green, 0.95f),
        ),

        // 25. Extra Facet (EF) — BLACK tall narrow open inverted-V acute wedge (Λ)
        "sym_extra_facet" to listOf(
            SymbolVectorOp.Polyline(
                points = listOf(VecPt(-0.42f, 0.72f), VecPt(0.0f, -0.78f), VecPt(0.42f, 0.72f)),
                closed = false,
                ink = PlotInk.Black,
                strokeFactor = 1.10f,
            ),
        ),

        // 26. Metalwork (Metal) — BLACK gently curved dashed line (5 discrete dashes for crisp legibility at all scales)
        "sym_metalwork" to listOf(
            SymbolVectorOp.Line(-0.92f, 0.28f, -0.68f, 0.18f, PlotInk.Black, 1.10f),
            SymbolVectorOp.Line(-0.50f, 0.12f, -0.24f, 0.04f, PlotInk.Black, 1.10f),
            SymbolVectorOp.Line(-0.06f, -0.01f, 0.20f, -0.07f, PlotInk.Black, 1.10f),
            SymbolVectorOp.Line(0.38f, -0.12f, 0.62f, -0.19f, PlotInk.Black, 1.10f),
            SymbolVectorOp.Line(0.76f, -0.23f, 0.92f, -0.28f, PlotInk.Black, 1.10f),
        ),

        // ====================================================================
        // 6 COLORED-STONE & MINERALATLAS ORIGINAL BENCH SYMBOLS
        // ====================================================================

        "sym_silk" to listOf(
            SymbolVectorOp.Line(-0.82f, -0.48f, 0.82f, 0.48f, PlotInk.Red, 0.85f),
            SymbolVectorOp.Line(-0.82f, 0.48f, 0.82f, -0.48f, PlotInk.Red, 0.85f),
            SymbolVectorOp.Line(-0.86f, 0.0f, 0.86f, 0.0f, PlotInk.Red, 0.85f),
        ),
        "sym_fingerprint" to listOf(
            SymbolVectorOp.Ellipse(0f, 0f, 0.86f, 0.62f, PlotInk.Red, 0.85f, dashNorm = listOf(0.18f, 0.14f)),
            SymbolVectorOp.Ellipse(0f, 0f, 0.46f, 0.32f, PlotInk.Red, 0.85f, dashNorm = listOf(0.14f, 0.12f)),
        ),
        "sym_two_phase" to listOf(
            SymbolVectorOp.Ellipse(0f, 0f, 0.78f, 0.56f, PlotInk.Red, 1.0f),
            SymbolVectorOp.Dot(0.20f, -0.08f, 0.20f, PlotInk.Red),
        ),
        "sym_color_zoning" to listOf(
            SymbolVectorOp.Line(-0.80f, -0.34f, 0.80f, -0.34f, PlotInk.Red, 0.90f, dashNorm = listOf(0.24f, 0.14f)),
            SymbolVectorOp.Line(-0.80f, 0.00f, 0.80f, 0.00f, PlotInk.Red, 0.90f, dashNorm = listOf(0.24f, 0.14f)),
            SymbolVectorOp.Line(-0.80f, 0.34f, 0.80f, 0.34f, PlotInk.Red, 0.90f, dashNorm = listOf(0.24f, 0.14f)),
        ),
        "sym_filled_fissure" to listOf(
            SymbolVectorOp.CubicPath(
                startX = -0.80f,
                startY = 0.36f,
                segments = listOf(CubicSeg(-0.20f, -0.40f, 0.30f, -0.26f, 0.80f, -0.32f)),
                closed = false,
                ink = PlotInk.Red,
                strokeFactor = 1.0f,
            ),
            SymbolVectorOp.CubicPath(
                startX = -0.72f,
                startY = 0.62f,
                segments = listOf(CubicSeg(-0.16f, -0.10f, 0.26f, 0.04f, 0.74f, -0.04f)),
                closed = false,
                ink = PlotInk.Green,
                strokeFactor = 0.95f,
            ),
        ),
        "sym_custom_marker" to listOf(
            SymbolVectorOp.Ellipse(0f, 0f, 0.66f, 0.66f, PlotInk.Blue, 1.0f),
            SymbolVectorOp.Line(-0.92f, 0f, 0.92f, 0f, PlotInk.Blue, 0.80f),
            SymbolVectorOp.Line(0f, -0.92f, 0f, 0.92f, PlotInk.Blue, 0.80f),
        ),
    )

    private val LEGACY_FALLBACK_OPS: List<SymbolVectorOp> = listOf(
        SymbolVectorOp.Polyline(
            points = listOf(VecPt(0f, -0.72f), VecPt(0.72f, 0f), VecPt(0f, 0.72f), VecPt(-0.72f, 0f)),
            closed = true,
            ink = PlotInk.Blue,
            strokeFactor = 0.95f,
            dashNorm = listOf(0.18f, 0.14f),
        ),
    )

    fun opsFor(symbolId: String): List<SymbolVectorOp> = VECTOR_MAP[symbolId] ?: LEGACY_FALLBACK_OPS

    fun isLegacyRetiredSymbol(symbolId: String): Boolean = symbolId in LEGACY_RETIRED_SYMBOL_LABELS

    /**
     * Emits pure SVG vector markup for a symbol centered at (0, 0) scaled by radius `r`.
     * Uses the exact same vector paths and scientific colors as Compose & Android Canvas.
     */
    fun appendSvgOps(
        sb: StringBuilder,
        symbolId: String,
        r: Float,
        baseStrokeWidth: Float,
        fmt: (Float) -> String,
    ) {
        opsFor(symbolId).forEach { op ->
            val col = op.ink.hex
            when (op) {
                is SymbolVectorOp.Dot -> {
                    sb.appendLine("""    <circle cx="${fmt(op.cx * r)}" cy="${fmt(op.cy * r)}" r="${fmt((op.radius * r).coerceAtLeast(1.0f))}" fill="$col"/>""")
                }
                is SymbolVectorOp.Line -> {
                    val sw = fmt((baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.0f))
                    val dash = op.dashNorm?.joinToString(",") { fmt((it * r).coerceAtLeast(1.0f)) }
                        ?.let { """ stroke-dasharray="$it"""" } ?: ""
                    sb.appendLine("""    <line x1="${fmt(op.x1 * r)}" y1="${fmt(op.y1 * r)}" x2="${fmt(op.x2 * r)}" y2="${fmt(op.y2 * r)}" stroke="$col" stroke-width="$sw" stroke-linecap="round"$dash/>""")
                }
                is SymbolVectorOp.Polyline -> {
                    val sw = fmt((baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.0f))
                    val dash = op.dashNorm?.joinToString(",") { fmt((it * r).coerceAtLeast(1.0f)) }
                        ?.let { """ stroke-dasharray="$it"""" } ?: ""
                    val pts = op.points.joinToString(" ") { "${fmt(it.x * r)},${fmt(it.y * r)}" }
                    val tag = if (op.closed) "polygon" else "polyline"
                    sb.appendLine("""    <$tag points="$pts" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round" stroke-linejoin="round"$dash/>""")
                }
                is SymbolVectorOp.CubicPath -> {
                    val sw = fmt((baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.0f))
                    val dash = op.dashNorm?.joinToString(",") { fmt((it * r).coerceAtLeast(1.0f)) }
                        ?.let { """ stroke-dasharray="$it"""" } ?: ""
                    val d = buildString {
                        append("M ${fmt(op.startX * r)} ${fmt(op.startY * r)}")
                        op.segments.forEach { seg ->
                            append(" C ${fmt(seg.c1x * r)} ${fmt(seg.c1y * r)} ${fmt(seg.c2x * r)} ${fmt(seg.c2y * r)} ${fmt(seg.x * r)} ${fmt(seg.y * r)}")
                        }
                        if (op.closed) append(" Z")
                    }
                    sb.appendLine("""    <path d="$d" fill="none" stroke="$col" stroke-width="$sw" stroke-linecap="round" stroke-linejoin="round"$dash/>""")
                }
                is SymbolVectorOp.Ellipse -> {
                    val sw = fmt((baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.0f))
                    val dash = op.dashNorm?.joinToString(",") { fmt((it * r).coerceAtLeast(1.0f)) }
                        ?.let { """ stroke-dasharray="$it"""" } ?: ""
                    val fillAttr = if (op.fill) col else "none"
                    val strokeAttr = if (op.fill) "none" else col
                    sb.appendLine("""    <ellipse cx="${fmt(op.cx * r)}" cy="${fmt(op.cy * r)}" rx="${fmt(op.rx * r)}" ry="${fmt(op.ry * r)}" fill="$fillAttr" stroke="$strokeAttr" stroke-width="$sw" stroke-linecap="round"$dash/>""")
                }
            }
        }
    }
}
