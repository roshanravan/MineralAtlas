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

internal enum class CutBrowseTier(val label: String) {
    Common("Common Shapes"),
    Advanced("All Cutting Styles"),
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
) {
    val isCommonTier: Boolean get() = tier == "common"
    val isPrimaryCommon: Boolean get() = tier == "common"
    val cleanTitle: String get() = if (isCommonTier && !commonLabel.isNullOrBlank()) commonLabel else displayName

    fun matches(query: String): Boolean {
        val tokens = query.trim().lowercase().split(Regex("""\s+""")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return true
        val viewText = illustrations.joinToString(" ") { "${it.view.label} ${it.view.name}" }
        val tableText = tablePercent?.let { "$it% table $it table $it%" } ?: ""
        val hay = "$displayName ${commonLabel.orEmpty()} $name $group ${family.name} ${style.name} ${series.orEmpty()} $viewText $tableText ${aliases.joinToString(" ")}".lowercase()
        return tokens.all { hay.contains(it) }
    }

    fun referenceDetails(illustration: CutIllustration): List<SourceReferenceDetail> = listOf(
        SourceReferenceDetail(
            title = formatCleanSourceLabel(illustration.source).ifBlank { "Diamond Cut Technical Archive" },
            artworkId = id,
            technicalFilename = originalFilename,
            applicabilityNotes = buildList {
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
    "round", "diamondround", "round brilliant", "classic round" -> "Round"
    "oval", "diamondoval", "oval brilliant" -> "Oval"
    "emerald", "emerald cut", "octagon", "octagonal", "asscher" -> "Emerald"
    "pear", "pear brilliant", "pear (tear)" -> "Pear"
    "marquise", "marquise brilliant" -> "Marquise"
    "heart", "heart brilliant" -> "Heart"
    "cushion", "cushion (old mine)" -> "Cushion"
    "princess", "square", "square brilliant" -> "Square"
    "radiant", "rectangle", "rectangular", "rectangular brilliant" -> "Rectangle"
    "triangle", "trilliant", "trillion" -> "Triangle"
    "shield" -> "Shield"
    "baguette", "tapered baguette", "step cut", "step cuts" -> "Step"
    "bead", "briolette" -> "Bead"
    "oldeuropean", "old european", "old mine", "rose cut" -> "Old Cuts"
    else -> term.trim()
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
    return references.filter { it.matches(resolved) }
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
internal fun CutLibrary(initial: String) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val references by produceState<List<CutReference>?>(null, context) {
        value = withContext(Dispatchers.IO) { loadCutManifest(context) }
    }
    val initialQuery = remember(initial) { resolveCutSearchQuery(initial) }
    var browseTier by rememberSaveable(initial) {
        mutableStateOf(if (initialQuery.isNotBlank()) CutBrowseTier.Advanced else CutBrowseTier.Common)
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
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var viewFilter by rememberSaveable { mutableStateOf<CutView?>(null) }
    var familyFilter by rememberSaveable { mutableStateOf<Outline?>(null) }
    var styleFilter by rememberSaveable { mutableStateOf<CutStyle?>(null) }
    var tableOnly by rememberSaveable { mutableStateOf(false) }
    var tableRange by rememberSaveable { mutableStateOf<CutTableRange?>(null) }
    var sortOrder by rememberSaveable { mutableStateOf(CutSortOrder.Name) }
    var groupedMode by rememberSaveable(initial) { mutableStateOf(initialQuery.isBlank()) }
    var selectedGroup by rememberSaveable(initial) { mutableStateOf<String?>(null) }

    val allRefs = references.orEmpty()
    val commonRefs = remember(allRefs, query, favorites, favoritesOnly) {
        allRefs.filter { cut ->
            cut.isCommonTier &&
                (!favoritesOnly || cut.id in favorites) &&
                cut.matches(query)
        }.sortedWith(compareBy<CutReference>({ it.commonRank }, { it.cleanTitle.lowercase() }))
    }

    val advancedRefs = allRefs
    val availableViews = remember(advancedRefs) {
        advancedRefs.flatMap { it.illustrations }.map { it.view }.filter { it != CutView.Unknown }.distinct().sortedBy { it.ordinal }
    }
    val availableFamilies = remember(advancedRefs) {
        advancedRefs.map { it.family }.filter { it != Outline.Custom }.distinct().sortedBy { it.name }
    }
    val availableStyles = remember(advancedRefs) {
        advancedRefs.map { it.style }.filter { it != CutStyle.Other }.distinct().sortedBy { it.name }
    }
    val hasAnyTablePercent = remember(advancedRefs) { advancedRefs.any { it.tablePercent != null } }

    val filteredAdvanced = remember(
        advancedRefs, query, favorites, favoritesOnly, viewFilter, familyFilter,
        styleFilter, selectedGroup, tableOnly, tableRange, sortOrder,
    ) {
        val base = advancedRefs.filter { cut ->
            (!favoritesOnly || cut.id in favorites) &&
                (viewFilter == null || cut.illustrations.any { it.view == viewFilter }) &&
                (familyFilter == null || cut.family == familyFilter) &&
                (styleFilter == null || cut.style == styleFilter) &&
                (selectedGroup == null || cut.group == selectedGroup) &&
                (!tableOnly || cut.tablePercent != null) &&
                (tableRange == null || (cut.tablePercent != null && cut.tablePercent in tableRange!!.min..tableRange!!.max)) &&
                cut.matches(query)
        }
        when (sortOrder) {
            CutSortOrder.Name -> base.sortedBy { it.displayName.lowercase() }
            CutSortOrder.TableAsc -> base.sortedWith(compareBy<CutReference>({ it.tablePercent == null }, { it.tablePercent ?: 999 }, { it.displayName.lowercase() }))
            CutSortOrder.TableDesc -> base.sortedWith(compareBy<CutReference>({ it.tablePercent == null }, { -(it.tablePercent ?: -1) }, { it.displayName.lowercase() }))
        }
    }

    val showGroups = browseTier == CutBrowseTier.Advanced && groupedMode && selectedGroup == null &&
        query.isBlank() && !favoritesOnly && viewFilter == null && familyFilter == null &&
        styleFilter == null && !tableOnly && tableRange == null && sortOrder == CutSortOrder.Name
    val groups = remember(filteredAdvanced) {
        val byGroup = filteredAdvanced.groupBy { it.group }
        sortCutGroupNames(byGroup.keys).map { name -> name to byGroup.getValue(name) }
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
            onOpenVariations = { relatedQ ->
                selected = null
                compareWith = null
                browseTier = CutBrowseTier.Advanced
                query = relatedQ
                groupedMode = false
                selectedGroup = null
            },
            onDismiss = { selected = null; compareWith = null },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary Mode Switcher: Common Diamond Shapes vs Advanced Diamond Shapes & Cutting Styles
        if (allRefs.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = browseTier == CutBrowseTier.Common,
                        onClick = { browseTier = CutBrowseTier.Common; selectedGroup = null },
                        label = { Text(CutBrowseTier.Common.label) },
                    )
                    FilterChip(
                        selected = browseTier == CutBrowseTier.Advanced,
                        onClick = { browseTier = CutBrowseTier.Advanced },
                        label = { Text(CutBrowseTier.Advanced.label) },
                    )
                    Spacer(Modifier.weight(1f))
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

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; if (it.isNotBlank()) selectedGroup = null },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(
                        if (browseTier == CutBrowseTier.Common) "Search common diamond shapes"
                        else "Search shape, view, style or table % (e.g. Oval 67%)"
                    )
                },
            )
        }

        if (browseTier == CutBrowseTier.Common && allRefs.isNotEmpty()) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !favoritesOnly,
                        onClick = { favoritesOnly = false },
                        label = { Text("All common (${allRefs.count { it.isCommonTier }})") },
                    )
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites") },
                    )
                }
            }
            item {
                val shapeCountLabel = if (commonRefs.size == 1) "1 common diamond shape" else "${commonRefs.size} common diamond shapes"
                Text(
                    shapeCountLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(commonRefs, key = CutReference::id) { cut ->
                val illustration = cut.illustrations.first()
                val relatedCount = remember(advancedRefs, cut.relatedQuery) {
                    val q = cut.relatedQuery ?: cut.family.name
                    matchingCutReferences(advancedRefs, q).size
                }
                val subtitle = buildList {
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
                            if (relatedCount > 1) {
                                TextButton(
                                    onClick = {
                                        browseTier = CutBrowseTier.Advanced
                                        query = cut.relatedQuery ?: cut.family.name
                                        groupedMode = false
                                        selectedGroup = null
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text("View all variations ($relatedCount)", style = MaterialTheme.typography.labelMedium)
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
                            Text("Explore table percentages and specialty cutting styles", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Browse all ${advancedRefs.size} diamond drawings across Crown, Pavilion and Combined views.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(onClick = { browseTier = CutBrowseTier.Advanced }) {
                                Text("Browse all cutting styles (${advancedRefs.size})")
                            }
                        }
                    }
                }
            }
        } else if (browseTier == CutBrowseTier.Advanced) {
            item {
                if (advancedRefs.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(groupedMode && selectedGroup == null, { groupedMode = true; selectedGroup = null },
                            label = { Text("Grouped") })
                        FilterChip(!groupedMode || selectedGroup != null, { groupedMode = false },
                            label = { Text("Drawings") })
                        FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly; if (favoritesOnly) groupedMode = false },
                            label = { Text("Favorites") })
                        if (selectedGroup != null) {
                            InputChip(true, { selectedGroup = null; groupedMode = true },
                                label = { Text("$selectedGroup  ×") })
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
                        FilterChip(familyFilter == null, { familyFilter = null }, label = { Text("All shapes") })
                        availableFamilies.forEach { family ->
                            FilterChip(familyFilter == family, { familyFilter = family; groupedMode = false },
                                label = { Text(family.name) })
                        }
                    }
                }
                if (availableStyles.isNotEmpty()) {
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

            item {
                val drawingWord = if (filteredAdvanced.size == 1) "drawing" else "drawings"
                val groupWord = if (groups.size == 1) "shape group" else "shape groups"
                Text(
                    when {
                        references == null -> "Loading diamond cut library…"
                        advancedRefs.isEmpty() -> "Diamond cut diagrams are available in the Private Scientific Edition."
                        showGroups -> "${groups.size} $groupWord · ${filteredAdvanced.size} $drawingWord"
                        else -> "${filteredAdvanced.size} $drawingWord"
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
                        add(if (members.size == 1) "1 drawing" else "${members.size} drawings")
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
                items(filteredAdvanced, key = CutReference::id) { cut ->
                    val illustration = cut.illustrations.firstOrNull { viewFilter == null || it.view == viewFilter }
                        ?: cut.illustrations.first()
                    val meta = buildList {
                        add(cut.group)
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
    onOpenVariations: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val illustration = cut.illustrations.first()
    var zoom by remember(cut.id, compareCut?.id) { mutableFloatStateOf(1f) }
    var pan by remember(cut.id, compareCut?.id) { mutableStateOf(Offset.Zero) }
    val siblings = remember(allRefs, cut) { relatedCutViews(allRefs, cut) }
    val tablePeers = remember(allRefs, cut) { relatedTableVariations(allRefs, cut) }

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
                    add(cut.group)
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

                if (cut.isCommonTier && cut.relatedQuery != null) {
                    TextButton(onClick = { onOpenVariations(cut.relatedQuery) }) {
                        Text("View all ${cut.cleanTitle} variations")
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
