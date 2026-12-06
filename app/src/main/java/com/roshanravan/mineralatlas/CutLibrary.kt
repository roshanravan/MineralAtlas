package com.roshanravan.mineralatlas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal enum class CutView(val label: String) { FaceUp("Face-up"), Crown("Crown"), Pavilion("Pavilion"), Side("Side profile"), Combined("Combined views"), Unknown("Unclassified view") }

internal data class CutIllustration(
    val id: String, val view: CutView, val variant: String,
    val source: String, val assetPath: String, val thumbnail: String
)

internal data class CutReference(
    val id: String, val name: String, val family: Outline, val style: CutStyle,
    val aliases: List<String>, val group: String,
    val illustrations: List<CutIllustration>
) {
    private val searchable = dictionaryKey(
        (listOf(name, family.name, group, style.name, id) + aliases).joinToString(" ")
    )

    fun matches(query: String): Boolean {
        val tokens = dictionaryKey(query).split(' ').filter(String::isNotBlank)
        return tokens.isEmpty() || tokens.all(searchable::contains)
    }
}

internal fun resolveCutSearchQuery(term: String): String {
    val cut = EstimatorCut.entries.firstOrNull { it.name == term } ?: return term.trim()
    return when (cut) {
        EstimatorCut.Round, EstimatorCut.DiamondRound -> "Round"
        EstimatorCut.Oval, EstimatorCut.DiamondOval -> "Oval"
        EstimatorCut.Cushion, EstimatorCut.SquareCushion, EstimatorCut.ElongatedCushion -> "Cushion"
        EstimatorCut.Emerald -> "Emerald"
        EstimatorCut.Pear -> "Pear"
        EstimatorCut.Marquise -> "Marquise"
        EstimatorCut.Heart -> "Heart"
        EstimatorCut.Trillion, EstimatorCut.Trilliant -> "Triangle"
        EstimatorCut.Shield -> "Shield"
        EstimatorCut.SquareStep -> "Square"
        EstimatorCut.Princess, EstimatorCut.Baguette, EstimatorCut.TaperedBaguette, EstimatorCut.RectangleStep -> "Rectangle"
        EstimatorCut.OldEuropean, EstimatorCut.OldMine, EstimatorCut.Transitional -> "Old Cuts"
        else -> cut.outline.name
    }
}

internal fun matchingCutReferences(references: List<CutReference>, term: String): List<CutReference> {
    val resolved = resolveCutSearchQuery(term)
    if (resolved.isBlank()) return emptyList()
    return references.filter { it.matches(resolved) }
}

private val cutAssetName = Regex("[A-Za-z0-9_-]+[.](png|webp)")
private val cutId = Regex("[A-Za-z0-9_-]{1,90}")
@Volatile private var cachedCutManifest: Pair<String, List<CutReference>>? = null

internal data class RawCutIllustration(
    val view: String, val variant: String, val source: String,
    val file: String, val thumbnail: String? = null
)

internal data class RawCutEntry(
    val id: String, val name: String, val family: String, val style: String,
    val aliases: List<String>, val group: String? = null,
    val illustrations: List<RawCutIllustration>
)

internal fun validateCutManifest(schema: Int, entries: List<RawCutEntry>): List<CutReference> {
    require(schema == 1) { "Unsupported cut manifest schema: $schema" }
    val known = mutableSetOf<String>()
    return entries.map { row ->
        val id = row.id
        require(cutId.matches(id) && known.add(id)) { "Invalid or duplicate cut id: $id" }
        require(row.name.isNotBlank()) { "Cut name must be non-blank" }
        require(row.illustrations.isNotEmpty()) { "Cut $id must have at least one illustration" }
        val family = Outline.valueOf(row.family)
        val style = CutStyle.valueOf(row.style)
        val group = row.group?.takeIf(String::isNotBlank) ?: row.family
        CutReference(
            id = id,
            name = row.name,
            family = family,
            style = style,
            aliases = row.aliases,
            group = group,
            illustrations = row.illustrations.mapIndexed { viewIndex, view ->
                val filename = view.file
                val thumbnail = view.thumbnail?.takeIf(String::isNotBlank) ?: filename
                require(cutAssetName.matches(filename) && cutAssetName.matches(thumbnail) && view.source.isNotBlank()) {
                    "Invalid asset metadata for $id:$viewIndex"
                }
                CutIllustration(
                    id = "$id:$viewIndex",
                    view = CutView.valueOf(view.view),
                    variant = view.variant,
                    source = view.source,
                    assetPath = "cuts/$filename",
                    thumbnail = "cuts/$thumbnail"
                )
            }
        )
    }
}

internal fun readCutManifest(text: String): List<CutReference> {
    val root = JSONObject(text)
    val entries = root.getJSONArray("cuts")
    val raw = List(entries.length()) { index ->
        val row = entries.getJSONObject(index)
        val names = row.getJSONArray("aliases")
        val views = row.getJSONArray("illustrations")
        RawCutEntry(
            id = row.getString("id"),
            name = row.getString("name"),
            family = row.getString("family"),
            style = row.getString("style"),
            aliases = List(names.length()) { names.getString(it) },
            group = row.optString("group", "").ifBlank { null },
            illustrations = List(views.length()) { viewIndex ->
                val view = views.getJSONObject(viewIndex)
                RawCutIllustration(
                    view = view.getString("view"),
                    variant = view.getString("variant"),
                    source = view.getString("source"),
                    file = view.getString("file"),
                    thumbnail = view.optString("thumbnail", "").ifBlank { null }
                )
            }
        )
    }
    return validateCutManifest(root.getInt("schema"), raw)
}

internal fun loadCutManifest(context: Context): List<CutReference> {
    val key = context.applicationInfo?.sourceDir.orEmpty()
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

@Composable
private fun ReferenceIllustration(cut: CutReference, illustration: CutIllustration, modifier: Modifier, thumbnail: Boolean = false) {
    val context = LocalContext.current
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
    when {
        bitmap != null -> Image(requireNotNull(bitmap).asImageBitmap(),
            "${cut.name}, ${illustration.view.label}, ${illustration.variant}", modifier, contentScale = ContentScale.Fit)
        else -> Box(modifier) { Text("Illustration unavailable") }
    }
}

internal val LocalCutNavigation = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun CutReferenceLink(term: String, onOpen: ((String) -> Unit)? = null) {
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
        Text("Browse related source drawings ($matchCount)")
    }
}

@Composable
internal fun CutLibrary(initial: String) {
    val context = LocalContext.current
    val references by produceState<List<CutReference>?>(null, context) {
        value = withContext(Dispatchers.IO) { loadCutManifest(context) }
    }
    var query by rememberSaveable(initial) { mutableStateOf(resolveCutSearchQuery(initial)) }
    var selected by rememberSaveable(initial) { mutableStateOf<String?>(null) }
    var zoom by rememberSaveable(selected) { mutableFloatStateOf(1f) }
    val favoritesFile = remember(context) { context.getSharedPreferences("cut_artwork_favorites", Context.MODE_PRIVATE) }
    var favorites by remember(context) { mutableStateOf(favoritesFile.getStringSet("ids", emptySet()).orEmpty().toSet()) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var viewFilter by rememberSaveable { mutableStateOf<CutView?>(null) }
    var familyFilter by rememberSaveable { mutableStateOf<Outline?>(null) }
    var styleFilter by rememberSaveable { mutableStateOf<CutStyle?>(null) }
    val availableViews = remember(references) {
        references.orEmpty().flatMap { it.illustrations }.map { it.view }.distinct().sortedBy { it.ordinal }
    }
    val availableFamilies = remember(references) {
        references.orEmpty().map { it.family }.distinct().sortedBy { it.name }
    }
    val availableStyles = remember(references) {
        references.orEmpty().map { it.style }.distinct().sortedBy { it.name }
    }
    val filtered = remember(references, query, favorites, favoritesOnly, viewFilter, familyFilter, styleFilter) {
        references.orEmpty().filter { cut ->
            (!favoritesOnly || cut.id in favorites) &&
                (familyFilter == null || cut.family == familyFilter) &&
                (styleFilter == null || cut.style == styleFilter) &&
                (viewFilter == null || cut.illustrations.any { it.view == viewFilter }) &&
                cut.matches(query)
        }.sortedWith(compareBy({ it.group }, { it.name }, { it.id }))
    }
    val selectedCut = references.orEmpty().firstOrNull { it.id == selected }
    if (selectedCut != null) AlertDialog(onDismissRequest = { selected = null }, title = { Text(selectedCut.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${selectedCut.group} · ${selectedCut.family.name} · ${selectedCut.style.name}")
                var illustrationIndex by rememberSaveable(selected) { mutableIntStateOf(0) }
                val illustration = selectedCut.illustrations[illustrationIndex]
                if (selectedCut.illustrations.size > 1) {
                    ToolChoice("Illustration", selectedCut.illustrations.indices.toList(), illustrationIndex,
                        { index -> selectedCut.illustrations[index].let { "${it.view.label} · ${it.variant}" } }) {
                        illustrationIndex = it
                    }
                } else Text("${illustration.view.label} · ${illustration.variant}", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    ReferenceIllustration(selectedCut, illustration, Modifier.width((240 * zoom).dp).height((200 * zoom).dp))
                }
                Row {
                    TextButton(enabled = zoom > 1f, onClick = { zoom -= .25f }) { Text("Zoom out") }
                    TextButton(enabled = zoom < 2.5f, onClick = { zoom += .25f }) { Text("Zoom in") }
                }
                Text("Source · ${illustration.source}", style = MaterialTheme.typography.bodySmall)
                Text("Source geometry and archive label retained without invented cut names or views.",
                    style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    favorites = if (selectedCut.id in favorites) favorites - selectedCut.id else favorites + selectedCut.id
                    favoritesFile.edit().putStringSet("ids", favorites).apply()
                }) {
                    Text(if (selectedCut.id in favorites) "Remove favorite" else "Add to favorites")
                }
            }
        }, confirmButton = { TextButton(onClick = { selected = null }) { Text("Close") } })
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("Search source names, shape families or cutting styles") })
        }
        item {
            if (availableViews.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly }, label = { Text("Favorites") })
                    FilterChip(viewFilter == null, { viewFilter = null }, label = { Text("All views") })
                    availableViews.forEach { view ->
                        FilterChip(viewFilter == view, { viewFilter = view }, label = { Text(view.label) })
                    }
                }
            }
            if (availableFamilies.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(familyFilter == null, { familyFilter = null }, label = { Text("All shapes") })
                    availableFamilies.forEach { family ->
                        FilterChip(familyFilter == family, { familyFilter = family }, label = { Text(family.name) })
                    }
                }
            }
            if (availableStyles.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(styleFilter == null, { styleFilter = null }, label = { Text("All styles") })
                    availableStyles.forEach { style ->
                        FilterChip(styleFilter == style, { styleFilter = style }, label = { Text(style.name) })
                    }
                }
            }
            Text(when {
                references == null -> "Loading source artwork"
                references.orEmpty().isEmpty() -> "Source cut artwork is available in the private build. Standard builds use outline measurement schematics in the weight estimator."
                else -> "${filtered.size} drawings · source archive labels retained (not individually verified cut names)"
            }, style = MaterialTheme.typography.bodySmall)
        }
        items(filtered, key = CutReference::id) { cut ->
            val illustration = cut.illustrations.first()
            OutlinedCard(onClick = { selected = cut.id }, modifier = Modifier.fillMaxWidth()) {
                ListItem(headlineContent = { Text(cut.name) },
                    leadingContent = { ReferenceIllustration(cut, illustration, Modifier.size(54.dp), thumbnail = true) },
                    supportingContent = { Text("${cut.group} · ${cut.style.name} · ${illustration.view.label}") })
            }
        }
    }
}
