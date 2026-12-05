package com.roshanravan.mineralatlas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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

internal enum class CutView(val label: String) { FaceUp("Face-up"), Crown("Crown"), Pavilion("Pavilion"), Side("Side profile") }

internal data class CutIllustration(
    val id: String, val view: CutView, val variant: String,
    val source: String, val assetPath: String? = null
)

internal data class CutReference(
    val id: String, val name: String, val family: Outline, val style: CutStyle,
    val aliases: List<String>, val schematic: EstimatorCut?,
    val illustrations: List<CutIllustration>
) {
    fun matches(query: String) = listOf(name, family.name, style.name, id).plus(aliases)
        .any { dictionaryKey(it).contains(dictionaryKey(query)) }
}

internal val nativeCutReferences = EstimatorCut.entries.filter { it.faceted }.map { cut ->
    val aliases = when (cut) {
        EstimatorCut.Emerald -> listOf("emerald cut", "rectangular step-cut")
        EstimatorCut.OldEuropean -> listOf("old European brilliant")
        EstimatorCut.OldMine -> listOf("old mine brilliant")
        EstimatorCut.Round -> listOf("round cut")
        else -> emptyList()
    }
    CutReference(cut.name, cut.label, cut.outline, cut.style, aliases, cut,
        listOf(CutIllustration("${cut.name}:schematic", CutView.FaceUp, "Estimator schematic", "MineralAtlas")))
}

private val cutAssetName = Regex("[A-Za-z0-9_-]+[.](png|webp)")
private val cutId = Regex("[A-Za-z0-9_-]{1,90}")

internal fun readCutManifest(text: String): List<CutReference> {
    val root = JSONObject(text)
    require(root.getInt("schema") == 1)
    val entries = root.getJSONArray("cuts")
    val known = mutableSetOf<String>()
    return List(entries.length()) { index ->
        val row = entries.getJSONObject(index)
        val id = row.getString("id")
        require(cutId.matches(id) && known.add(id) && nativeCutReferences.none { it.id == id })
        val names = row.getJSONArray("aliases")
        val views = row.getJSONArray("illustrations")
        require(views.length() > 0)
        CutReference(id, row.getString("name").also { require(it.isNotBlank()) },
            Outline.valueOf(row.getString("family")), CutStyle.valueOf(row.getString("style")),
            List(names.length()) { names.getString(it) }, null,
            List(views.length()) { viewIndex ->
                val view = views.getJSONObject(viewIndex)
                val filename = view.getString("file")
                require(cutAssetName.matches(filename) && view.getString("source").isNotBlank())
                CutIllustration("$id:$viewIndex", CutView.valueOf(view.getString("view")),
                    view.getString("variant"), view.getString("source"), "cuts/$filename")
            })
    }
}

private fun loadCutManifest(context: Context): List<CutReference> = try {
    context.assets.open("cuts/manifest.json").bufferedReader().use { readCutManifest(it.readText()) }
} catch (_: FileNotFoundException) {
    emptyList()
} catch (_: IllegalArgumentException) {
    emptyList()
} catch (_: org.json.JSONException) {
    emptyList()
}

@Composable
private fun ReferenceIllustration(cut: CutReference, illustration: CutIllustration, modifier: Modifier) {
    val context = LocalContext.current
    val path = illustration.assetPath
    val bitmap by produceState<Bitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) {
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
                if (options.outWidth !in 1..4096 || options.outHeight !in 1..4096) null
                else context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            } catch (_: FileNotFoundException) { null }
        }
    }
    when {
        cut.schematic != null -> CutDrawing(cut.schematic, modifier)
        bitmap != null -> Image(requireNotNull(bitmap).asImageBitmap(),
            "${cut.name}, ${illustration.view.label}, ${illustration.variant}", modifier, contentScale = ContentScale.Fit)
        else -> Box(modifier) { Text("Illustration unavailable") }
    }
}

internal val LocalCutNavigation = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun CutReferenceLink(term: String) {
    val query = dictionaryKey(term)
    val exact = nativeCutReferences.singleOrNull { ref ->
        (listOf(ref.name) + ref.aliases).any { dictionaryKey(it) == query }
    } ?: return
    val open = LocalCutNavigation.current
    TextButton(onClick = { open(exact.id) }) { Text("Open cut illustration") }
}

@Composable
internal fun CutLibrary(initial: String) {
    val context = LocalContext.current
    val supplied by produceState(emptyList<CutReference>(), context) {
        value = withContext(Dispatchers.IO) { loadCutManifest(context) }
    }
    val references = nativeCutReferences + supplied
    var query by rememberSaveable(initial) { mutableStateOf("") }
    var selected by rememberSaveable(initial) { mutableStateOf(initial.ifBlank { null }) }
    var zoom by rememberSaveable(selected) { mutableFloatStateOf(1f) }
    val selectedCut = references.firstOrNull { it.id == selected }
    if (selectedCut != null) AlertDialog(onDismissRequest = { selected = null }, title = { Text(selectedCut.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${selectedCut.family.name} · ${selectedCut.style.name}")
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
                Text(if (selectedCut.schematic != null) "Original MineralAtlas outline schematic. Facet geometry is illustrative."
                    else illustration.source, style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { selected = null }) { Text("Close") } })
    ToolPage {
        OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text("Search cuts, names or shape families") })
        references.filter { it.matches(query) }.groupBy { it.style }.forEach { (style, cuts) ->
            Text(style.name, style = MaterialTheme.typography.titleMedium)
            cuts.forEach { cut ->
                OutlinedCard(onClick = { selected = cut.id }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(headlineContent = { Text(cut.name) },
                        leadingContent = { ReferenceIllustration(cut, cut.illustrations.first(), Modifier.size(46.dp)) },
                        supportingContent = { Text(cut.family.name) })
                }
            }
        }
    }
}
