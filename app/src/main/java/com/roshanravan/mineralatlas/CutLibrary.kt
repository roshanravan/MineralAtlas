package com.roshanravan.mineralatlas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.visualizer.ColorVisualizerEngine
import com.roshanravan.mineralatlas.visualizer.CutShapePreset
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundOption
import com.roshanravan.mineralatlas.visualizer.ProceduralGemFacetCanvas
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

internal enum class CutView(val label: String) {
    FaceUp("Face-up"),
    Crown("Crown"),
    Pavilion("Pavilion"),
    Side("Side profile"),
    Combined("Crown & Pavilion"),
    Unknown("Unclassified view"),
}

internal enum class CutBrowseCategory(val label: String) {
    All("All Cuts"),
    Common("Common Cuts"),
    Historic("Antique & Historic"),
    Specialty("Specialty Cuts"),
    Favorites("Favorites"),
}

internal enum class CutRenderStyle(val key: String, val label: String) {
    Monochrome("monochrome", "Monochrome"),
    ProfessionalBlue("blue", "Professional blue"),
    BrightCyan("cyan", "Bright cyan");

    companion object {
        fun fromKey(key: String?): CutRenderStyle? = entries.firstOrNull { it.key == key }
    }
}

internal enum class CutStrokePreset(val key: String, val label: String, val multiplier: Float) {
    Fine("fine", "Fine", 0.9f),
    Standard("standard", "Standard", 1.65f),
    Bold("bold", "Bold", 2.4f);

    companion object {
        fun fromKey(key: String?): CutStrokePreset? = entries.firstOrNull { it.key == key }
    }
}

internal enum class CutTableRange(val label: String, val min: Int, val max: Int) {
    Under55("< 55%", 1, 54),
    Mid55To62("55–62%", 55, 62),
    Wide63To70("63–70%", 63, 70),
    Over70("> 70%", 71, 99),
}

internal enum class CutSortOrder(val label: String) {
    Name("Name"),
    TableAsc("Table % ↑"),
    TableDesc("Table % ↓"),
}

internal data class CutPresentationState(
    val style: CutRenderStyle? = null, // null = theme-appropriate default
    val stroke: CutStrokePreset = CutStrokePreset.Standard,
    val restoreOriginal: Boolean = false,
) {
    fun effectiveStyle(isDark: Boolean): CutRenderStyle = when {
        restoreOriginal -> CutRenderStyle.Monochrome
        style != null -> style
        isDark -> CutRenderStyle.BrightCyan
        else -> CutRenderStyle.ProfessionalBlue
    }

    fun effectiveStroke(): CutStrokePreset = if (restoreOriginal) CutStrokePreset.Fine else stroke
}

internal object CutPresentationPrefs {
    private const val PREFS = "cut_artwork_prefs"
    private const val KEY_STYLE = "render_style"
    private const val KEY_STROKE = "stroke_preset"
    private const val KEY_RESTORE = "restore_original"

    fun read(context: Context): CutPresentationState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return CutPresentationState(
            style = CutRenderStyle.fromKey(sp.getString(KEY_STYLE, null)),
            stroke = CutStrokePreset.fromKey(sp.getString(KEY_STROKE, null)) ?: CutStrokePreset.Standard,
            restoreOriginal = sp.getBoolean(KEY_RESTORE, false),
        )
    }

    fun write(context: Context, state: CutPresentationState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_STYLE, state.style?.key)
            .putString(KEY_STROKE, state.stroke.key)
            .putBoolean(KEY_RESTORE, state.restoreOriginal)
            .commit()
    }
}

internal data class CutIllustration(
    val view: CutView,
    val variant: String,
    val source: String,
    val assetPath: String,
    val thumbnail: String,
)

internal data class CutReference(
    val id: String,
    val name: String,
    val family: Outline,
    val group: String,
    val style: CutStyle,
    val aliases: List<String>,
    val illustrations: List<CutIllustration>,
    val displayName: String = name,
    val tablePercent: Int? = null,
    val series: String? = null,
    val tier: String = "advanced",
    val commonRank: Int = Int.MAX_VALUE,
    val commonLabel: String? = null,
    val relatedQuery: String? = null,
    val hasVector: Boolean = false,
    val originalFilename: String? = null,
    val cuttingStyle: String? = null,
    val classificationStatus: String = "unresolved",
    val browseCategory: String = "standard",
) {
    val isCommonTier: Boolean get() = tier == "common"
    val isPrimaryCommon: Boolean get() = tier == "common"
    val isHistoricCategory: Boolean get() = browseCategory == "historic" || style == CutStyle.Historic
    val isSpecialtyCategory: Boolean get() = browseCategory == "specialty"
    val cleanTitle: String get() = if (isCommonTier && !commonLabel.isNullOrBlank()) commonLabel else displayName

    fun matches(query: String): Boolean {
        val normalized = resolveCutSearchQuery(query)
        val tokens = normalized.trim().lowercase().split(Regex("""\s+""")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return true
        val viewText = illustrations.joinToString(" ") { "${it.view.label} ${it.view.name}" }
        val tableText = tablePercent?.let { "$it% table $it table $it%" } ?: ""
        val hay = "$displayName ${commonLabel.orEmpty()} ${cuttingStyle.orEmpty()} $name $group ${family.name} ${style.name} ${series.orEmpty()} $viewText $tableText ${aliases.joinToString(" ")}".lowercase()
        return tokens.all { hay.contains(it) }
    }

    fun referenceDetails(illustration: CutIllustration): List<SourceReferenceDetail> = listOf(
        SourceReferenceDetail(
            title = formatCleanSourceLabel(illustration.source).ifBlank { "Diamond Cut Technical Archive" },
            artworkId = id,
            technicalFilename = originalFilename,
            applicabilityNotes = buildList {
                cuttingStyle?.let { add("Verified cutting style: $it") }
                if (classificationStatus == "shared_geometry") add("Shared template geometry across multiple archive series")
                if (illustration.view != CutView.Unknown) add(illustration.view.label)
                tablePercent?.let { add("Verified table percentage: $it%") }
                add("Original facet geometry preserved without alteration.")
            }.joinToString(" · "),
            licensingInfo = "Private scientific archive — retained in local private builds pending redistribution review.",
        )
    )
}

internal data class CutVectorPolyline(
    val style: Int, // 0=solid, 1=dashed, 2=dotted
    val points: FloatArray, // interleaved normalized [x0, y0, x1, y1, ...] in 0f..1f
)

internal data class CutVectorDrawing(
    val aspectWidth: Float,
    val aspectHeight: Float,
    val polylines: List<CutVectorPolyline>,
)

internal object CutVectorStore {
    @Volatile private var cachedBytes: Pair<String, ByteArray>? = null
    @Volatile private var cachedIndex: Pair<String, Map<String, Pair<Int, Int>>>? = null
    private val decodedCache = object : LinkedHashMap<String, CutVectorDrawing>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CutVectorDrawing>?): Boolean = size > 180
    }

    internal fun parseDirectory(bytes: ByteArray): Map<String, Pair<Int, Int>> {
        if (bytes.size < 8) return emptyMap()
        if (bytes[0] != 'M'.code.toByte() || bytes[1] != 'A'.code.toByte() ||
            bytes[2] != 'V'.code.toByte() || bytes[3] != '1'.code.toByte()
        ) return emptyMap()
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(4)
        val count = buf.int
        val index = HashMap<String, Pair<Int, Int>>(count * 2)
        repeat(count) {
            if (buf.remaining() < 2) return index
            val idLen = buf.short.toInt() and 0xFFFF
            if (buf.remaining() < idLen + 8) return index
            val idBytes = ByteArray(idLen)
            buf.get(idBytes)
            val off = buf.int
            val len = buf.int
            index[String(idBytes, Charsets.UTF_8)] = off to len
        }
        return index
    }

    internal fun decodePayload(bytes: ByteArray, offset: Int, length: Int): CutVectorDrawing? {
        if (offset < 0 || length < 10 || offset + length > bytes.size) return null
        val buf = ByteBuffer.wrap(bytes, offset, length).order(ByteOrder.LITTLE_ENDIAN)
        val w = buf.float.coerceAtLeast(1f)
        val h = buf.float.coerceAtLeast(1f)
        val polyCount = buf.short.toInt() and 0xFFFF
        val polys = ArrayList<CutVectorPolyline>(polyCount)
        repeat(polyCount) {
            if (buf.remaining() < 3) return@repeat
            val style = buf.get().toInt() and 0xFF
            val ptCount = buf.short.toInt() and 0xFFFF
            if (buf.remaining() < ptCount * 4) return@repeat
            val pts = FloatArray(ptCount * 2)
            for (i in 0 until ptCount) {
                pts[i * 2] = (buf.short.toInt() and 0xFFFF) / 65535f
                pts[i * 2 + 1] = (buf.short.toInt() and 0xFFFF) / 65535f
            }
            polys.add(CutVectorPolyline(style, pts))
        }
        return CutVectorDrawing(w, h, polys)
    }

    fun load(context: Context, assetId: String): CutVectorDrawing? {
        synchronized(decodedCache) {
            decodedCache[assetId]?.let { return it }
        }
        val key = context.packageCodePath
        val bytes = cachedBytes?.takeIf { it.first == key }?.second ?: try {
            context.assets.open("cuts/vectors.bin").use { it.readBytes() }.also {
                cachedBytes = key to it
                cachedIndex = key to parseDirectory(it)
            }
        } catch (_: FileNotFoundException) {
            return null
        }
        val idx = cachedIndex?.takeIf { it.first == key }?.second ?: parseDirectory(bytes).also {
            cachedIndex = key to it
        }
        val (off, len) = idx[assetId] ?: return null
        val drawing = decodePayload(bytes, off, len) ?: return null
        synchronized(decodedCache) {
            decodedCache[assetId] = drawing
        }
        return drawing
    }
}

internal fun resolveCutSearchQuery(term: String): String = when (term.trim().lowercase()) {
    "round", "diamondround" -> "Round"
    "round brilliant", "classic round" -> "Round Brilliant"
    "oval", "diamondoval" -> "Oval"
    "oval brilliant" -> "Oval Brilliant"
    "emerald" -> "Emerald"
    "emerald cut" -> "Emerald Cut"
    "asscher", "asscher cut", "square emerald", "square emerald cut" -> "Square Emerald (Asscher-Style)"
    "octagon", "octagonal" -> "Octagon"
    "pear", "pear (tear)" -> "Pear"
    "pear brilliant" -> "Pear Brilliant"
    "marquise" -> "Marquise"
    "marquise brilliant" -> "Marquise Brilliant"
    "heart" -> "Heart"
    "heart brilliant" -> "Heart Brilliant"
    "cushion" -> "Cushion"
    "cushion brilliant" -> "Cushion Brilliant"
    "antique cushion", "old cushion" -> "Antique Cushion"
    "princess", "princess cut" -> "Princess Cut"
    "square", "square brilliant" -> "Square"
    "radiant", "radiant cut" -> "Radiant Cut"
    "rectangle", "rectangular", "rectangular brilliant" -> "Rectangle"
    "triangle" -> "Triangle"
    "trilliant", "trillion" -> "Trilliant"
    "shield", "shield cut" -> "Shield"
    "baguette", "straight baguette" -> "Straight Baguette"
    "tapered baguette" -> "Tapered Baguette"
    "step cut", "step cuts" -> "Step"
    "bead" -> "Bead"
    "briolette", "briolette cut" -> "Briolette"
    "old mine", "old mine cut", "omc", "mine cut", "cushion (old mine)" -> "Old Mine Cut"
    "old european", "old european cut", "oec", "oldeuropean" -> "Old European Cut"
    "transitional", "transitional cut", "transitional round" -> "Transitional Cut"
    "rose", "rose cut" -> "Rose Cut"
    "double rose", "double rose cut" -> "Double Rose Cut"
    "single cut", "8/8", "8/8 cut" -> "Single Cut"
    "swiss", "swiss cut", "16/16", "16/16 cut" -> "Swiss Cut"
    "table cut" -> "Table Cut"
    "mazarin", "mazarin cut" -> "Mazarin Cut"
    "peruzzi", "peruzzi cut", "perruzi" -> "Peruzzi Cut"
    "lisbon", "lisbon cut" -> "Lisbon Cut"
    "pendeloque", "pendeloque cut", "pendlog" -> "Pendeloque Cut"
    "french", "french cut", "french square" -> "French Cut"
    "carre", "carré", "carre cut", "carré cut" -> "Carré Cut"
    else -> term.trim()
}

internal fun verifiedStyleVariations(references: List<CutReference>, cuttingStyle: String?): List<CutReference> {
    if (cuttingStyle.isNullOrBlank()) return emptyList()
    return references.filter { it.cuttingStyle == cuttingStyle }
}

internal fun outlineFamilyReferences(references: List<CutReference>, outline: Outline): List<CutReference> {
    if (outline == Outline.Custom) return emptyList()
    return references.filter { it.family == outline }
}

internal fun rankCutSearchResults(results: List<CutReference>, query: String): List<CutReference> {
    val q = resolveCutSearchQuery(query).trim().lowercase()
    if (q.isBlank()) return results
    return results.sortedWith(
        compareBy<CutReference>(
            { cut ->
                val cs = cut.cuttingStyle?.lowercase().orEmpty()
                val title = cut.cleanTitle.lowercase()
                when {
                    cs == q || title == q -> 0
                    cs.startsWith(q) || title.startsWith(q) -> 1
                    cut.isCommonTier && (cs.contains(q) || title.contains(q)) -> 2
                    cs.contains(q) || title.contains(q) -> 3
                    cut.isCommonTier -> 4
                    else -> 5
                }
            },
            { cut ->
                when (cut.illustrations.firstOrNull()?.view) {
                    CutView.Combined -> 0
                    CutView.Crown -> 1
                    CutView.Pavilion -> 2
                    else -> 3
                }
            },
            { it.commonRank },
            { it.displayName.lowercase() },
        )
    )
}

internal fun cutStemKey(name: String): String =
    name.trim().lowercase().replace(Regex("""(crn|pav)$"""), "")

internal fun relatedCutViews(references: List<CutReference>, target: CutReference): List<CutReference> {
    val stem = cutStemKey(target.name)
    if (stem.length < 2) return emptyList()
    return references.filter { other ->
        other.id != target.id && cutStemKey(other.name) == stem
    }.sortedBy { it.illustrations.firstOrNull()?.view?.ordinal ?: 99 }
}

internal fun relatedTableVariations(references: List<CutReference>, target: CutReference): List<CutReference> {
    val targetSeries = target.series ?: return emptyList()
    val targetView = target.illustrations.firstOrNull()?.view ?: return emptyList()
    // Group by series + view + any culet/keel suffix (e.g. K1, S, L) so comparisons isolate table % cleanly!
    val targetSuffix = Regex("""(?:K\d+|[LMPS])$""").find(target.name)?.value ?: ""
    return references.filter { other ->
        other.series == targetSeries &&
            other.tablePercent != null &&
            other.illustrations.firstOrNull()?.view == targetView &&
            (Regex("""(?:K\d+|[LMPS])$""").find(other.name)?.value ?: "") == targetSuffix
    }.sortedBy { it.tablePercent }
}

private val PRIMARY_CUT_GROUP_ORDER = listOf(
    "Round brilliant", "Round", "Oval brilliant", "Oval", "Cushion", "Emerald",
    "Square brilliant", "Square", "Rectangular brilliant", "Pear brilliant", "Pear",
    "Marquise brilliant", "Marquise", "Heart brilliant", "Heart", "Trilliant", "Triangle",
    "Old Cuts", "Round · Old Cuts", "Old Cuts · Cushion", "Shield",
    "Step cuts", "Shield · Step", "Specialty cuts", "Bead"
)

internal fun sortCutGroupNames(groups: Collection<String>): List<String> = groups.sortedWith(
    compareBy<String>({ PRIMARY_CUT_GROUP_ORDER.indexOf(it).let { idx -> if (idx >= 0) idx else 999 } }, { it.lowercase() })
)

internal fun matchingCutReferences(references: List<CutReference>, term: String): List<CutReference> {
    val resolved = resolveCutSearchQuery(term)
    if (resolved.isBlank()) return emptyList()
    val exactStyleMatches = references.filter { cut ->
        val cs = cut.cuttingStyle ?: return@filter false
        cs.equals(resolved, ignoreCase = true) ||
            (resolved.equals("Rose Cut", ignoreCase = true) && cs.equals("Double Rose Cut", ignoreCase = true))
    }
    if (exactStyleMatches.isNotEmpty()) return rankCutSearchResults(exactStyleMatches, resolved)
    return rankCutSearchResults(references.filter { it.matches(resolved) }, resolved)
}

private val CUT_ID = Regex("""^[A-Za-z0-9_-]{1,90}$""")
private val CUT_FILE = Regex("""^[A-Za-z0-9_-]+\.(png|webp)$""")
@Volatile private var cachedCutManifest: Pair<String, List<CutReference>>? = null

internal data class RawCutIllustration(
    val view: String, val variant: String, val source: String,
    val file: String, val thumbnail: String? = null,
)

internal data class RawCutEntry(
    val id: String, val name: String, val family: String,
    val style: String, val aliases: List<String>, val group: String = family,
    val illustrations: List<RawCutIllustration>,
    val displayName: String = name, val tablePercent: Int? = null, val series: String? = null,
    val tier: String = "advanced", val commonRank: Int = Int.MAX_VALUE, val commonLabel: String? = null,
    val relatedQuery: String? = null, val hasVector: Boolean = false,
    val originalFilename: String? = null,
    val cuttingStyle: String? = null,
    val classificationStatus: String = "unresolved",
    val browseCategory: String = "standard",
)

internal fun validateCutManifest(schema: Int, entries: List<RawCutEntry>): List<CutReference> {
    require(schema == 1) { "Unsupported cut manifest schema" }
    val ids = mutableSetOf<String>()
    return entries.map { item ->
        require(CUT_ID.matches(item.id) && ids.add(item.id)) { "Invalid cut id" }
        require(item.name.isNotBlank() && item.illustrations.isNotEmpty()) { "Incomplete cut entry" }
        val family = Outline.entries.firstOrNull { it.name == item.family } ?: error("Invalid cut family")
        val style = CutStyle.entries.firstOrNull { it.name == item.style } ?: error("Invalid cut style")
        val group = item.group.ifBlank { family.name }
        CutReference(
            id = item.id,
            name = item.name,
            family = family,
            group = group,
            style = style,
            aliases = item.aliases,
            illustrations = item.illustrations.map { draw ->
                val thumb = draw.thumbnail?.ifBlank { null } ?: draw.file
                require(CUT_FILE.matches(draw.file) && CUT_FILE.matches(thumb) && draw.source.isNotBlank()) {
                    "Invalid illustration entry"
                }
                CutIllustration(
                    view = CutView.entries.firstOrNull { it.name == draw.view } ?: error("Invalid cut view"),
                    variant = draw.variant.ifBlank { "Technical drawing" },
                    source = draw.source,
                    assetPath = "cuts/${draw.file}",
                    thumbnail = "cuts/$thumb",
                )
            },
            displayName = item.displayName.ifBlank { item.name },
            tablePercent = item.tablePercent?.takeIf { it in 10..99 },
            series = item.series?.takeIf(String::isNotBlank),
            tier = item.tier.ifBlank { "advanced" },
            commonRank = item.commonRank,
            commonLabel = item.commonLabel?.takeIf(String::isNotBlank),
            relatedQuery = item.relatedQuery?.takeIf(String::isNotBlank),
            hasVector = item.hasVector,
            originalFilename = item.originalFilename?.takeIf(String::isNotBlank),
            cuttingStyle = item.cuttingStyle?.takeIf(String::isNotBlank),
            classificationStatus = item.classificationStatus.ifBlank { "unresolved" },
            browseCategory = item.browseCategory.ifBlank { "standard" },
        )
    }
}

internal fun readCutManifest(text: String): List<CutReference> {
    val root = JSONObject(text)
    val cuts = root.getJSONArray("cuts")
    val entries = (0 until cuts.length()).map { i ->
        val item = cuts.getJSONObject(i)
        val aliases = item.optJSONArray("aliases")
        val drawings = item.getJSONArray("illustrations")
        RawCutEntry(
            id = item.getString("id"),
            name = item.getString("name"),
            family = item.getString("family"),
            group = item.optString("group").ifBlank { item.getString("family") },
            style = item.getString("style"),
            aliases = if (aliases == null) emptyList() else (0 until aliases.length()).map(aliases::getString),
            illustrations = (0 until drawings.length()).map { j ->
                val draw = drawings.getJSONObject(j)
                val file = draw.getString("file")
                RawCutIllustration(
                    view = draw.getString("view"),
                    variant = draw.optString("variant").ifBlank { "Technical drawing" },
                    source = draw.getString("source"),
                    file = file,
                    thumbnail = draw.optString("thumbnail").ifBlank { file },
                )
            },
            displayName = item.optString("displayName").ifBlank { item.getString("name") },
            tablePercent = if (item.has("tablePercent") && !item.isNull("tablePercent")) item.optInt("tablePercent", -1).takeIf { it > 0 } else null,
            series = item.optString("series").ifBlank { null },
            tier = item.optString("tier").ifBlank { "advanced" },
            commonRank = item.optInt("commonRank", Int.MAX_VALUE),
            commonLabel = item.optString("commonLabel").ifBlank { null },
            relatedQuery = item.optString("relatedQuery").ifBlank { null },
            hasVector = item.optBoolean("hasVector", false),
            originalFilename = item.optString("originalFilename").ifBlank { null },
            cuttingStyle = item.optString("cuttingStyle").ifBlank { null },
            classificationStatus = item.optString("classificationStatus").ifBlank { "unresolved" },
            browseCategory = item.optString("browseCategory").ifBlank { "standard" },
        )
    }
    return validateCutManifest(root.getInt("schema"), entries)
}

internal fun loadCutManifest(context: Context): List<CutReference> {
    val key = context.packageCodePath
    cachedCutManifest?.takeIf { it.first == key }?.let { return it.second }
    val loaded = try {
        context.assets.open("cuts/manifest.json").bufferedReader().use { readCutManifest(it.readText()) }
    } catch (_: FileNotFoundException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    } catch (_: org.json.JSONException) {
        emptyList()
    }
    cachedCutManifest = key to loaded
    return loaded
}

internal fun cutCanvasColors(presentation: CutPresentationState, isDark: Boolean): Pair<Color, Color> {
    val style = presentation.effectiveStyle(isDark)
    if (presentation.restoreOriginal) {
        return Color.White to Color(0xFF111111)
    }
    val bg = if (isDark) Color(0xFF12161E) else Color(0xFFF3F6FA)
    val stroke = when (style) {
        CutRenderStyle.Monochrome -> if (isDark) Color(0xFFE6EDF5) else Color(0xFF14181F)
        CutRenderStyle.ProfessionalBlue -> if (isDark) Color(0xFF60A5FA) else Color(0xFF134E8E)
        CutRenderStyle.BrightCyan -> if (isDark) Color(0xFF22E6FF) else Color(0xFF0284C7)
    }
    return bg to stroke
}

@Composable
internal fun CutArtworkView(
    cut: CutReference,
    illustration: CutIllustration,
    presentation: CutPresentationState,
    modifier: Modifier,
    thumbnail: Boolean = false,
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bgColor, strokeColor) = cutCanvasColors(presentation, isDark)
    val effectiveStroke = presentation.effectiveStroke()

    if (cut.hasVector) {
        val vector by produceState<CutVectorDrawing?>(null, cut.id) {
            value = withContext(Dispatchers.IO) { CutVectorStore.load(context, cut.id) }
        }
        Surface(
            modifier = modifier,
            color = bgColor,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            val drawing = vector
            if (drawing != null) {
                Canvas(Modifier.fillMaxSize().padding(if (thumbnail) 4.dp else 10.dp)) {
                    val scale = min(size.width / drawing.aspectWidth, size.height / drawing.aspectHeight)
                    val drawW = drawing.aspectWidth * scale
                    val drawH = drawing.aspectHeight * scale
                    val ox = (size.width - drawW) / 2f
                    val oy = (size.height - drawH) / 2f
                    // Clamp stroke width intelligently relative to canvas size so thumbnails stay crisp
                    // and small facets never merge or lose junctions at any zoom or preset!
                    val minDim = min(size.width, size.height)
                    val baseDp = if (thumbnail) 0.72f else 1.15f
                    val maxSafePx = (minDim * (if (thumbnail) 0.032f else 0.015f)).coerceAtLeast(1.2f)
                    val strokePx = (baseDp * density * effectiveStroke.multiplier).coerceIn(1.0f, maxSafePx)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(strokePx * 3.5f, strokePx * 2.5f))
                    val dotEffect = PathEffect.dashPathEffect(floatArrayOf(strokePx * 1.4f, strokePx * 2.2f))

                    drawing.polylines.forEach { poly ->
                        val pts = poly.points
                        if (pts.size < 4) return@forEach
                        val path = Path()
                        path.moveTo(ox + pts[0] * drawW, oy + pts[1] * drawH)
                        var i = 2
                        while (i + 1 < pts.size) {
                            path.lineTo(ox + pts[i] * drawW, oy + pts[i + 1] * drawH)
                            i += 2
                        }
                        val pe = when (poly.style) {
                            1 -> dashEffect
                            2 -> dotEffect
                            else -> null
                        }
                        drawPath(
                            path = path,
                            color = if (poly.style != 0) strokeColor.copy(alpha = 0.85f) else strokeColor,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe),
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("…", style = MaterialTheme.typography.labelSmall, color = strokeColor.copy(alpha = 0.6f))
                }
            }
        }
        return
    }

    // Raster path for extracted EPS multi-view shapes and full EPS reference sheets
    val path = if (thumbnail) illustration.thumbnail else illustration.assetPath
    val bitmap by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
                if (options.outWidth !in 1..4096 || options.outHeight !in 1..4096) null
                else context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            } catch (_: FileNotFoundException) { null }
        }
    }
    // Extracted EPS shapes have transparent RGBA backgrounds and crisp violet/rose lines that read
    // cleanly on a soft light-tinted card in both light and dark/AMOLED themes without harsh glare.
    val epsSurface = if (presentation.restoreOriginal) Color.White
    else if (isDark) Color(0xFFECEFF6) else Color(0xFFF6F8FC)
    Surface(
        modifier = modifier,
        color = epsSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (bitmap != null) {
            Image(
                requireNotNull(bitmap).asImageBitmap(),
                "${cut.displayName}, ${illustration.view.label}",
                Modifier.fillMaxSize().padding(if (thumbnail) 3.dp else 8.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                Text("Unavailable", color = Color.DarkGray, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

internal val LocalCutNavigation = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun CutReferenceLink(term: String, label: String? = null, onOpen: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    val resolved = remember(term) { resolveCutSearchQuery(term) }
    val matchCount by produceState(0, context, resolved) {
        value = if (resolved.isBlank()) 0 else withContext(Dispatchers.IO) {
            matchingCutReferences(loadCutManifest(context), resolved).size
        }
    }
    if (matchCount <= 0) return
    val open = LocalCutNavigation.current
    TextButton(onClick = { (onOpen ?: open)(resolved) }) {
        Text(if (label != null) "$label ($matchCount)" else "Browse related diamond cuts ($matchCount)")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresentationControlsBar(
    presentation: CutPresentationState,
    isDark: Boolean,
    onUpdate: (CutPresentationState) -> Unit,
) {
    val activeStyle = presentation.effectiveStyle(isDark)
    val activeStroke = presentation.effectiveStroke()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Artwork style & line thickness", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CutRenderStyle.entries.forEach { st ->
                FilterChip(
                    selected = !presentation.restoreOriginal && activeStyle == st,
                    onClick = { onUpdate(presentation.copy(style = st, restoreOriginal = false)) },
                    label = { Text(st.label) },
                )
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CutStrokePreset.entries.forEach { preset ->
                FilterChip(
                    selected = !presentation.restoreOriginal && activeStroke == preset,
                    onClick = { onUpdate(presentation.copy(stroke = preset, restoreOriginal = false)) },
                    label = { Text(preset.label) },
                )
            }
            FilterChip(
                selected = presentation.restoreOriginal,
                onClick = { onUpdate(CutPresentationState(style = CutRenderStyle.Monochrome, stroke = CutStrokePreset.Fine, restoreOriginal = !presentation.restoreOriginal)) },
                label = { Text("Original") },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CutLibrary(
    initial: String,
    onUseAsPlottingTemplate: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val references by produceState<List<CutReference>?>(null, context) {
        value = withContext(Dispatchers.IO) { loadCutManifest(context) }
    }
    val initialQuery = remember(initial) { resolveCutSearchQuery(initial) }
    var browseCategory by rememberSaveable(initial) {
        mutableStateOf(if (initialQuery.isNotBlank()) CutBrowseCategory.All else CutBrowseCategory.Common)
    }
    var query by rememberSaveable(initial) { mutableStateOf(initialQuery) }
    var selected by rememberSaveable(initial) { mutableStateOf<String?>(null) }
    var compareWith by rememberSaveable(selected) { mutableStateOf<String?>(null) }
    var showStyleControls by rememberSaveable { mutableStateOf(false) }

    var presentation by remember(context) { mutableStateOf(CutPresentationPrefs.read(context)) }
    val updatePresentation: (CutPresentationState) -> Unit = { next ->
        presentation = next
        CutPresentationPrefs.write(context, next)
    }

    val favoritesFile = remember(context) { context.getSharedPreferences("cut_artwork_favorites", Context.MODE_PRIVATE) }
    var favorites by remember(context) { mutableStateOf(favoritesFile.getStringSet("ids", emptySet()).orEmpty().toSet()) }
    var viewFilter by rememberSaveable { mutableStateOf<CutView?>(null) }
    var familyFilter by rememberSaveable { mutableStateOf<Outline?>(null) }
    var styleFilter by rememberSaveable { mutableStateOf<CutStyle?>(null) }
    var cuttingStyleFilter by rememberSaveable(initial) { mutableStateOf<String?>(null) }
    var tableOnly by rememberSaveable { mutableStateOf(false) }
    var tableRange by rememberSaveable { mutableStateOf<CutTableRange?>(null) }
    var sortOrder by rememberSaveable { mutableStateOf(CutSortOrder.Name) }
    var groupedMode by rememberSaveable(initial) { mutableStateOf(initialQuery.isBlank()) }
    var selectedGroup by rememberSaveable(initial) { mutableStateOf<String?>(null) }

    val allRefs = references.orEmpty()
    val isSearchingGlobally = query.isNotBlank()

    val styleCountsByName = remember(allRefs) {
        allRefs.mapNotNull { it.cuttingStyle }.groupingBy { it }.eachCount()
    }
    val outlineCountsByFamily = remember(allRefs) {
        allRefs.filter { it.family != Outline.Custom }.groupingBy { it.family }.eachCount()
    }

    val commonRefs = remember(allRefs) {
        allRefs.filter { it.isCommonTier }
            .sortedWith(compareBy<CutReference>({ it.commonRank }, { it.cleanTitle.lowercase() }))
    }

    val availableViews = remember(allRefs) {
        allRefs.flatMap { it.illustrations }.map { it.view }.filter { it != CutView.Unknown }.distinct().sortedBy { it.ordinal }
    }
    val availableFamilies = remember(allRefs) {
        allRefs.map { it.family }.filter { it != Outline.Custom }.distinct().sortedBy { it.name }
    }
    val availableStyles = remember(allRefs) {
        allRefs.map { it.style }.filter { it != CutStyle.Other }.distinct().sortedBy { it.name }
    }
    val hasAnyTablePercent = remember(allRefs) { allRefs.any { it.tablePercent != null } }

    // Global search ALWAYS spans the complete artwork library; category filtering applies when browsing without an active query.
    val categoryScopedRefs = remember(allRefs, browseCategory, favorites, isSearchingGlobally) {
        if (isSearchingGlobally) allRefs
        else when (browseCategory) {
            CutBrowseCategory.All -> allRefs
            CutBrowseCategory.Common -> commonRefs
            CutBrowseCategory.Historic -> allRefs.filter { it.isHistoricCategory }
            CutBrowseCategory.Specialty -> allRefs.filter { it.isSpecialtyCategory }
            CutBrowseCategory.Favorites -> allRefs.filter { it.id in favorites }
        }
    }

    val filteredRefs = remember(
        categoryScopedRefs, query, isSearchingGlobally, viewFilter, familyFilter,
        styleFilter, cuttingStyleFilter, selectedGroup, tableOnly, tableRange, sortOrder,
    ) {
        val base = if (isSearchingGlobally) {
            matchingCutReferences(categoryScopedRefs, query)
        } else {
            categoryScopedRefs
        }.filter { cut ->
            (viewFilter == null || cut.illustrations.any { it.view == viewFilter }) &&
                (familyFilter == null || cut.family == familyFilter) &&
                (styleFilter == null || cut.style == styleFilter) &&
                (cuttingStyleFilter == null || cut.cuttingStyle == cuttingStyleFilter) &&
                (selectedGroup == null || cut.group == selectedGroup || cut.cuttingStyle == selectedGroup) &&
                (!tableOnly || cut.tablePercent != null) &&
                (tableRange == null || (cut.tablePercent != null && cut.tablePercent in tableRange!!.min..tableRange!!.max))
        }
        when {
            sortOrder == CutSortOrder.TableAsc -> base.sortedWith(compareBy<CutReference>({ it.tablePercent == null }, { it.tablePercent ?: 999 }, { it.displayName.lowercase() }))
            sortOrder == CutSortOrder.TableDesc -> base.sortedWith(compareBy<CutReference>({ it.tablePercent == null }, { -(it.tablePercent ?: -1) }, { it.displayName.lowercase() }))
            isSearchingGlobally -> base // Preserve relevance ranking from matchingCutReferences
            else -> base.sortedBy { it.displayName.lowercase() }
        }
    }

    val showCommonCards = !isSearchingGlobally && browseCategory == CutBrowseCategory.Common &&
        viewFilter == null && familyFilter == null && styleFilter == null && cuttingStyleFilter == null &&
        !tableOnly && tableRange == null && sortOrder == CutSortOrder.Name

    val showGroups = !isSearchingGlobally && !showCommonCards &&
        browseCategory in setOf(CutBrowseCategory.All, CutBrowseCategory.Historic, CutBrowseCategory.Specialty) &&
        groupedMode && selectedGroup == null && cuttingStyleFilter == null &&
        viewFilter == null && familyFilter == null && styleFilter == null &&
        !tableOnly && tableRange == null && sortOrder == CutSortOrder.Name

    val groups = remember(filteredRefs, browseCategory) {
        if (browseCategory == CutBrowseCategory.Historic) {
            val byStyle = filteredRefs.groupBy { it.cuttingStyle ?: "Shared Historical Geometry" }
            val historicOrder = listOf(
                "Old Mine Cut", "Old European Cut", "Transitional Cut", "Antique Cushion",
                "Rose Cut", "Double Rose Cut", "Single Cut", "Swiss Cut", "Table Cut",
                "Mazarin Cut", "Peruzzi Cut", "Lisbon Cut", "Pendeloque Cut", "Antique Marquise",
                "Early Brilliant", "20th-Century Cut", "English Round", "Half Brilliant",
                "French Cut", "Carré Cut",
            )
            byStyle.keys.sortedWith(
                compareBy<String>({ historicOrder.indexOf(it).let { idx -> if (idx >= 0) idx else 999 } }, { it.lowercase() })
            ).map { name -> name to byStyle.getValue(name) }
        } else {
            val byGroup = filteredRefs.groupBy { it.group }
            sortCutGroupNames(byGroup.keys).map { name -> name to byGroup.getValue(name) }
        }
    }

    val selectedCut = allRefs.firstOrNull { it.id == selected }
    if (selectedCut != null) {
        val compareCut = compareWith?.let { cid -> allRefs.firstOrNull { it.id == cid } }
        CutDetailDialog(
            cut = selectedCut,
            compareCut = compareCut,
            allRefs = allRefs,
            presentation = presentation,
            isDark = isDark,
            isFavorite = selectedCut.id in favorites,
            onUpdatePresentation = updatePresentation,
            onSelectCut = { nextId -> selected = nextId; compareWith = null },
            onSetCompare = { cid -> compareWith = cid },
            onToggleFavorite = {
                favorites = if (selectedCut.id in favorites) favorites - selectedCut.id else favorites + selectedCut.id
                favoritesFile.edit().putStringSet("ids", favorites).apply()
            },
            onOpenCuttingStyle = { styleName ->
                selected = null
                compareWith = null
                browseCategory = CutBrowseCategory.All
                query = ""
                cuttingStyleFilter = styleName
                familyFilter = null
                styleFilter = null
                selectedGroup = null
                groupedMode = false
            },
            onOpenOutlineFamily = { outline ->
                selected = null
                compareWith = null
                browseCategory = CutBrowseCategory.All
                query = ""
                cuttingStyleFilter = null
                familyFilter = outline
                styleFilter = null
                selectedGroup = null
                groupedMode = false
            },
            onUseAsPlottingTemplate = onUseAsPlottingTemplate?.let { cb ->
                { cutId ->
                    selected = null
                    compareWith = null
                    cb(cutId)
                }
            },
            onDismiss = { selected = null; compareWith = null },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary Browsing Categories: All Cuts · Common Cuts · Antique & Historic · Specialty Cuts · Favorites
        if (allRefs.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CutBrowseCategory.entries.forEach { cat ->
                            val isSelected = !isSearchingGlobally && browseCategory == cat
                            val chipLabel = when (cat) {
                                CutBrowseCategory.Favorites -> if (favorites.isNotEmpty()) "${cat.label} (${favorites.size})" else cat.label
                                else -> cat.label
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    browseCategory = cat
                                    query = ""
                                    selectedGroup = null
                                    cuttingStyleFilter = null
                                    familyFilter = null
                                    styleFilter = null
                                    viewFilter = null
                                    tableOnly = false
                                    tableRange = null
                                    sortOrder = CutSortOrder.Name
                                    groupedMode = cat in setOf(CutBrowseCategory.All, CutBrowseCategory.Historic, CutBrowseCategory.Specialty)
                                },
                                label = { Text(chipLabel) },
                            )
                        }
                    }
                    TextButton(onClick = { showStyleControls = !showStyleControls }) {
                        Text(if (showStyleControls) "Hide style" else "Style")
                    }
                }
            }
        }

        if (showStyleControls && allRefs.isNotEmpty()) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(12.dp)) {
                        PresentationControlsBar(presentation, isDark, updatePresentation)
                    }
                }
            }
        }

        // Global search across the entire artwork library (never silently restricted to Common Cuts)
        item {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isNotBlank()) {
                        selectedGroup = null
                        cuttingStyleFilter = null
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(
                        if (allRefs.isNotEmpty()) "Search all ${allRefs.size} cuts (e.g. Old Mine, Rose Cut, Oval 67%)"
                        else "Search diamond shapes, styles or table %"
                    )
                },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                } else null,
            )
        }

        if (showCommonCards && allRefs.isNotEmpty()) {
            item {
                val shapeCountLabel = if (commonRefs.size == 1) "1 common cut" else "${commonRefs.size} common & classic cuts · ${allRefs.size} total drawings in library"
                Text(
                    shapeCountLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(commonRefs, key = CutReference::id) { cut ->
                val illustration = cut.illustrations.first()
                val verifiedStyleCount = cut.cuttingStyle?.let { styleCountsByName[it] ?: 0 } ?: 0
                val outlineCount = if (cut.family != Outline.Custom) outlineCountsByFamily[cut.family] ?: 0 else 0
                val subtitle = buildList {
                    if (cut.family != Outline.Custom) add("${cut.family.name} outline")
                    if (cut.style != CutStyle.Other) add(cut.style.name)
                    if (illustration.view != CutView.Unknown) add(illustration.view.label)
                    cut.tablePercent?.let { add("Table $it%") }
                }.joinToString(" · ")
                OutlinedCard(onClick = { selected = cut.id }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CutArtworkView(cut, illustration, presentation, Modifier.size(68.dp), thumbnail = true)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(cut.cleanTitle, style = MaterialTheme.typography.titleSmall)
                            if (subtitle.isNotBlank()) {
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (cut.cuttingStyle != null && verifiedStyleCount > 1) {
                                    TextButton(
                                        onClick = {
                                            browseCategory = CutBrowseCategory.All
                                            query = ""
                                            cuttingStyleFilter = cut.cuttingStyle
                                            familyFilter = null
                                            styleFilter = null
                                            selectedGroup = null
                                            groupedMode = false
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Text("${cut.cuttingStyle} variations ($verifiedStyleCount)", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (cut.family != Outline.Custom && outlineCount > verifiedStyleCount && outlineCount > 1) {
                                    TextButton(
                                        onClick = {
                                            browseCategory = CutBrowseCategory.All
                                            query = ""
                                            cuttingStyleFilter = null
                                            familyFilter = cut.family
                                            styleFilter = null
                                            selectedGroup = null
                                            groupedMode = false
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Text("Explore related ${cut.family.name.lowercase()} cuts ($outlineCount)", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (commonRefs.isNotEmpty()) {
                item {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Explore historical, specialty and table-percentage cuts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Browse all ${allRefs.size} verified diamond drawings across Crown, Pavilion and Combined views.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { browseCategory = CutBrowseCategory.Historic; groupedMode = true }) {
                                    Text("Antique & Historic (${allRefs.count { it.isHistoricCategory }})")
                                }
                                TextButton(onClick = { browseCategory = CutBrowseCategory.All; groupedMode = true }) {
                                    Text("Browse all cuts (${allRefs.size})")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Advanced graphical filters preserved for All Cuts, Antique & Historic, Specialty Cuts, Favorites, and Global Search
            if (allRefs.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!isSearchingGlobally && browseCategory in setOf(CutBrowseCategory.All, CutBrowseCategory.Historic, CutBrowseCategory.Specialty)) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = groupedMode && selectedGroup == null && cuttingStyleFilter == null,
                                    onClick = { groupedMode = true; selectedGroup = null; cuttingStyleFilter = null },
                                    label = { Text("Grouped") },
                                )
                                FilterChip(
                                    selected = !groupedMode || selectedGroup != null || cuttingStyleFilter != null,
                                    onClick = { groupedMode = false },
                                    label = { Text("Drawings") },
                                )
                                if (cuttingStyleFilter != null) {
                                    InputChip(true, { cuttingStyleFilter = null }, label = { Text("$cuttingStyleFilter  ×") })
                                }
                                if (selectedGroup != null) {
                                    InputChip(true, { selectedGroup = null; groupedMode = true }, label = { Text("$selectedGroup  ×") })
                                }
                            }
                        } else if (cuttingStyleFilter != null || selectedGroup != null) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (cuttingStyleFilter != null) {
                                    InputChip(true, { cuttingStyleFilter = null }, label = { Text("$cuttingStyleFilter  ×") })
                                }
                                if (selectedGroup != null) {
                                    InputChip(true, { selectedGroup = null }, label = { Text("$selectedGroup  ×") })
                                }
                            }
                        }
                        if (availableViews.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(viewFilter == null, { viewFilter = null }, label = { Text("All views") })
                                availableViews.forEach { view ->
                                    FilterChip(viewFilter == view, { viewFilter = view; groupedMode = false },
                                        label = { Text(view.label) })
                                }
                            }
                        }
                        if (availableFamilies.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(familyFilter == null, { familyFilter = null }, label = { Text("All outlines") })
                                availableFamilies.forEach { family ->
                                    FilterChip(familyFilter == family, { familyFilter = family; groupedMode = false },
                                        label = { Text(family.name) })
                                }
                            }
                        }
                        if (availableStyles.isNotEmpty() && browseCategory != CutBrowseCategory.Historic) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(styleFilter == null, { styleFilter = null }, label = { Text("All styles") })
                                availableStyles.forEach { st ->
                                    FilterChip(styleFilter == st, { styleFilter = st; groupedMode = false },
                                        label = { Text(st.name) })
                                }
                            }
                        }
                        if (hasAnyTablePercent) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(tableOnly && tableRange == null, {
                                    tableOnly = !tableOnly; if (!tableOnly) tableRange = null; if (tableOnly) groupedMode = false
                                }, label = { Text("Has table %") })
                                CutTableRange.entries.forEach { r ->
                                    FilterChip(tableRange == r, {
                                        tableRange = if (tableRange == r) null else r
                                        if (tableRange != null) { tableOnly = true; groupedMode = false }
                                    }, label = { Text("Table ${r.label}") })
                                }
                                CutSortOrder.entries.forEach { ord ->
                                    FilterChip(sortOrder == ord, {
                                        sortOrder = ord
                                        if (ord != CutSortOrder.Name) { tableOnly = true; groupedMode = false }
                                    }, label = { Text("Sort: ${ord.label}") })
                                }
                            }
                        }
                    }
                }
            }

            item {
                val drawingWord = if (filteredRefs.size == 1) "drawing" else "drawings"
                val groupWord = if (browseCategory == CutBrowseCategory.Historic) {
                    if (groups.size == 1) "historical cutting style" else "historical cutting styles"
                } else {
                    if (groups.size == 1) "cut group" else "cut groups"
                }
                Text(
                    when {
                        references == null -> "Loading diamond cut library…"
                        allRefs.isEmpty() -> "Extended diamond cut diagram archives are not included in this edition."
                        isSearchingGlobally -> "Searching all ${allRefs.size} cuts · ${filteredRefs.size} $drawingWord"
                        browseCategory == CutBrowseCategory.Favorites && filteredRefs.isEmpty() -> "No favorite diamond drawings saved yet."
                        showGroups -> "${groups.size} $groupWord · ${filteredRefs.size} $drawingWord"
                        else -> "${filteredRefs.size} $drawingWord"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (showGroups) {
                items(groups, key = { it.first }) { (groupName, members) ->
                    val rep = members.firstOrNull { it.illustrations.first().view == CutView.Combined } ?: members.first()
                    val stylesLabel = members.map { it.style }.filter { it != CutStyle.Other }.map { it.name }.distinct().take(2).joinToString(" / ")
                    val tableCount = members.count { it.tablePercent != null }
                    val supporting = buildList {
                        add(if (members.size == 1) "1 verified drawing" else "${members.size} drawings")
                        if (stylesLabel.isNotBlank()) add(stylesLabel)
                        if (tableCount > 0) add("$tableCount with table %")
                    }.joinToString(" · ")
                    OutlinedCard(onClick = { selectedGroup = groupName; groupedMode = false }) {
                        ListItem(
                            leadingContent = {
                                CutArtworkView(rep, rep.illustrations.first(), presentation, Modifier.size(56.dp), thumbnail = true)
                            },
                            headlineContent = { Text(groupName) },
                            supportingContent = { Text(supporting) },
                        )
                    }
                }
            } else {
                items(filteredRefs, key = CutReference::id) { cut ->
                    val illustration = cut.illustrations.firstOrNull { viewFilter == null || it.view == viewFilter }
                        ?: cut.illustrations.first()
                    val meta = buildList {
                        cut.cuttingStyle?.let { add(it) } ?: add(cut.group)
                        if (cut.family != Outline.Custom) add("${cut.family.name} outline")
                        if (cut.style != CutStyle.Other) add(cut.style.name)
                        if (illustration.view != CutView.Unknown) add(illustration.view.label)
                        cut.tablePercent?.let { add("Table $it%") }
                    }.joinToString(" · ")
                    OutlinedCard(onClick = { selected = cut.id }) {
                        ListItem(
                            leadingContent = {
                                CutArtworkView(cut, illustration, presentation, Modifier.size(56.dp), thumbnail = true)
                            },
                            headlineContent = { Text(cut.displayName) },
                            supportingContent = { Text(meta) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CutDetailDialog(
    cut: CutReference,
    compareCut: CutReference?,
    allRefs: List<CutReference>,
    presentation: CutPresentationState,
    isDark: Boolean,
    isFavorite: Boolean,
    onUpdatePresentation: (CutPresentationState) -> Unit,
    onSelectCut: (String) -> Unit,
    onSetCompare: (String?) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenCuttingStyle: (String) -> Unit,
    onOpenOutlineFamily: (Outline) -> Unit,
    onUseAsPlottingTemplate: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val illustration = cut.illustrations.first()
    val plotCompatibility = remember(cut) { InclusionPlotterEngine.evaluateCutCompatibility(cut) }
    var zoom by remember(cut.id, compareCut?.id) { mutableFloatStateOf(1f) }
    var pan by remember(cut.id, compareCut?.id) { mutableStateOf(Offset.Zero) }
    var showColorOpticsPreview by remember(cut.id) { mutableStateOf(false) }
    var previewHueId by remember(cut.id) { mutableIntStateOf(15) }
    var previewRi by remember(cut.id) { mutableDoubleStateOf(1.77) }
    val mappedPreset = remember(cut.family, cut.name) {
        val n = "${cut.family.name} ${cut.name}".lowercase()
        when {
            "cabochon" in n -> CutShapePreset.CABOCHON
            "oval" in n -> CutShapePreset.OVAL
            "cushion" in n -> CutShapePreset.CUSHION
            "emerald" in n || "octagon" in n || "step" in n || "baguette" in n -> CutShapePreset.EMERALD_STEP
            "pear" in n || "drop" in n -> CutShapePreset.PEAR
            "princess" in n || "square" in n -> CutShapePreset.PRINCESS
            else -> CutShapePreset.ROUND_BRILLIANT
        }
    }
    val siblings = remember(allRefs, cut) { relatedCutViews(allRefs, cut) }
    val tablePeers = remember(allRefs, cut) { relatedTableVariations(allRefs, cut) }
    val verifiedStyleCount = remember(allRefs, cut.cuttingStyle) {
        verifiedStyleVariations(allRefs, cut.cuttingStyle).size
    }
    val outlineCount = remember(allRefs, cut.family) {
        outlineFamilyReferences(allRefs, cut.family).size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(cut.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                ContextualSourceInfoIcon(references = cut.referenceDetails(illustration))
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val subtitle = buildList {
                    cut.cuttingStyle?.let { add(it) } ?: add(cut.group)
                    if (cut.family != Outline.Custom) add("${cut.family.name} outline")
                    if (cut.style != CutStyle.Other) add(cut.style.name)
                    if (illustration.view != CutView.Unknown) add(illustration.view.label)
                    cut.tablePercent?.let { add("Table $it%") }
                }.joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (compareCut != null) {
                    // Side-by-side comparison view
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CutArtworkView(cut, illustration, presentation, Modifier.fillMaxWidth().height(150.dp))
                            Text(
                                cut.tablePercent?.let { "Table $it%" } ?: cut.displayName,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CutArtworkView(compareCut, compareCut.illustrations.first(), presentation, Modifier.fillMaxWidth().height(150.dp))
                            Text(
                                compareCut.tablePercent?.let { "Table $it%" } ?: compareCut.displayName,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    TextButton(onClick = { onSetCompare(null) }) { Text("Exit side-by-side comparison") }
                } else {
                    // Pinch-to-zoom & pan interactive viewer
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clipToBounds()
                            .pointerInput(cut.id) {
                                detectTransformGestures { _, panChange, zoomChange, _ ->
                                    val nextZoom = (zoom * zoomChange).coerceIn(1f, 6f)
                                    zoom = nextZoom
                                    pan = if (nextZoom <= 1.01f) Offset.Zero else pan + panChange
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CutArtworkView(
                            cut = cut,
                            illustration = illustration,
                            presentation = presentation,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = zoom,
                                    scaleY = zoom,
                                    translationX = pan.x,
                                    translationY = pan.y,
                                ),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            zoom = (zoom - 0.5f).coerceAtLeast(1f)
                            if (zoom <= 1.01f) pan = Offset.Zero
                        }, enabled = zoom > 1f) { Text("Zoom −") }
                        TextButton(onClick = { zoom = (zoom + 0.5f).coerceAtMost(6f) }, enabled = zoom < 6f) { Text("Zoom +") }
                        if (zoom > 1.01f) {
                            TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Reset") }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Inline quick appearance switcher for vector drawings
                if (cut.hasVector) {
                    PresentationControlsBar(presentation, isDark, onUpdatePresentation)
                }

                // Optional WP-04 Perceptual Color & Cut-Optics Preview (Munsell N6 surround)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showColorOpticsPreview,
                        onClick = { showColorOpticsPreview = !showColorOpticsPreview },
                        label = { Text("Perceptual Color & Optics Preview", style = MaterialTheme.typography.labelSmall) },
                    )
                }
                if (showColorOpticsPreview) {
                    val render = remember(mappedPreset, previewHueId, previewRi) {
                        ColorVisualizerEngine.renderFacetCut(
                            bodyOkLch = ColorVisualizerEngine.educationalHtsToOkLch(previewHueId, tone = 5, saturation = 5),
                            shape = mappedPreset,
                            refractiveIndex = previewRi,
                            windowingPct = 0,
                            extinctionPct = 15,
                            surroundMunsellValue = 6.0,
                        )
                    }
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProceduralGemFacetCanvas(
                                renderResult = render,
                                description = "Perceptual OKLCH color preview for ${cut.displayName} (${mappedPreset.label}) on Munsell N6 surround",
                                surround = MunsellSurroundOption.MUNSELL_N6,
                                modifier = Modifier.fillMaxWidth().height(150.dp),
                            )
                            Text(
                                "${mappedPreset.label} · Educational Simulation · θc = ${String.format(Locale.US, "%.1f°", render.opticalPhysics.criticalAngleDeg)} · Fresnel R₀ = ${String.format(Locale.US, "%.1f%%", render.opticalPhysics.normalFresnelReflectance * 100.0)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Emerald" to 15, "Ruby" to 31, "Sapphire" to 25, "Topaz" to 7).forEach { (lbl, hid) ->
                                    FilterChip(selected = previewHueId == hid, onClick = { previewHueId = hid }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("RI 1.54" to 1.544, "RI 1.58" to 1.58, "RI 1.77" to 1.77, "RI 2.42" to 2.417).forEach { (lbl, ri) ->
                                    FilterChip(selected = kotlin.math.abs(previewRi - ri) < 0.01, onClick = { previewRi = ri }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                        }
                    }
                }

                // Related table percentage variations & comparison
                if (tablePeers.size > 1) {
                    Text("Table percentage variations (${cut.series})", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tablePeers.forEach { peer ->
                            val isCurrent = peer.id == cut.id
                            FilterChip(
                                selected = isCurrent,
                                onClick = { if (!isCurrent) onSelectCut(peer.id) },
                                label = { Text("${peer.tablePercent}%") },
                            )
                        }
                    }
                    val compareCandidate = tablePeers.firstOrNull {
                        it.id != cut.id && kotlin.math.abs((it.tablePercent ?: 0) - (cut.tablePercent ?: 0)) >= 6
                    } ?: tablePeers.firstOrNull { it.id != cut.id }
                    if (compareCandidate != null && compareCut == null) {
                        TextButton(onClick = { onSetCompare(compareCandidate.id) }) {
                            Text("Compare with Table ${compareCandidate.tablePercent}%")
                        }
                    }
                }

                // Sibling views (Crown / Pavilion / Combined)
                val cleanSiblings = siblings.filter { it.illustrations.first().view != CutView.Unknown }
                if (cleanSiblings.isNotEmpty()) {
                    Text("Related views", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cleanSiblings.forEach { sib ->
                            val sibView = sib.illustrations.first().view.label
                            AssistChip(onClick = { onSelectCut(sib.id) }, label = { Text(sibView) })
                        }
                    }
                }

                if (cut.cuttingStyle != null && verifiedStyleCount > 1) {
                    TextButton(onClick = { onOpenCuttingStyle(cut.cuttingStyle) }) {
                        Text("View ${cut.cuttingStyle} variations ($verifiedStyleCount)")
                    }
                }
                if (cut.family != Outline.Custom && outlineCount > verifiedStyleCount && outlineCount > 1) {
                    TextButton(onClick = { onOpenOutlineFamily(cut.family) }) {
                        Text("Explore related ${cut.family.name.lowercase()} cuts ($outlineCount)")
                    }
                }

                if (onUseAsPlottingTemplate != null) {
                    if (plotCompatibility.compatible) {
                        FilledTonalButton(
                            onClick = { onUseAsPlottingTemplate(cut.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Use as Plotting Template")
                        }
                    } else {
                        Text(
                            "Not used as plotting template: ${plotCompatibility.reason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TextButton(onClick = onToggleFavorite) {
                    Text(if (isFavorite) "Remove favorite" else "Add to favorites")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
