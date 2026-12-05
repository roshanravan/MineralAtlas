package com.roshanravan.mineralatlas

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

internal enum class AtlasTheme(val label: String) {
    System("System"), Light("Light"), Dark("Dark"), Amoled("AMOLED")
}

internal enum class BrowseLayout(val label: String) {
    List("List"), Grid("Grid")
}

internal data class AtlasPreferences(
    val theme: AtlasTheme = AtlasTheme.System,
    val dynamicColors: Boolean = false,
    val layout: BrowseLayout = BrowseLayout.List,
    val favorites: List<Long> = emptyList(),
    val recent: List<Long> = emptyList(),
    val searches: List<String> = emptyList(),
    val dictionaryBookmarks: Set<String> = emptySet(),
    val identifyMode: IdentifyMode = IdentifyMode.Quick,
    val gemologyPins: List<Toolkit> = PinSurface.Gemology.defaults,
    val toolPins: List<Toolkit> = PinSurface.Tools.defaults
) {
    fun withDictionaryBookmark(id: String) = copy(dictionaryBookmarks =
        if (id in dictionaryBookmarks) dictionaryBookmarks - id else dictionaryBookmarks + id)
    fun withFavorite(id: Long) = copy(favorites = if (id in favorites) favorites - id else listOf(id) + favorites)
    fun withViewed(id: Long) = copy(recent = (listOf(id) + (recent - id)).take(20))
    fun withSearch(query: String): AtlasPreferences {
        val value = query.trim().take(160)
        if (value.isEmpty()) return this
        return copy(searches = (listOf(value) + searches.filterNot { it.equals(value, ignoreCase = true) }).take(12))
    }
}

internal class PreferencesRepository(context: Context) {
    private val storage = context.getSharedPreferences("atlas_personal", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(AtlasPreferences(
        theme = AtlasTheme.entries.firstOrNull { it.name == storage.getString("theme", null) } ?: AtlasTheme.System,
        dynamicColors = storage.getBoolean("dynamic", false),
        layout = BrowseLayout.entries.firstOrNull { it.name == storage.getString("layout", null) } ?: BrowseLayout.List,
        favorites = readArray("favorites") { array, i -> array.optLong(i, -1).takeIf { it >= 0 } },
        recent = readArray("recent") { array, i -> array.optLong(i, -1).takeIf { it >= 0 } },
        searches = readArray("searches") { array, i -> array.optString(i).takeIf(String::isNotBlank) },
        dictionaryBookmarks = readArray("dictionary_bookmarks") { a, i -> a.optString(i).takeIf(String::isNotBlank) }.toSet(),
        identifyMode = IdentifyMode.entries.firstOrNull { it.name == storage.getString("identify_mode", null) } ?: IdentifyMode.Quick,
        gemologyPins = readPins("pinned_gemology", PinSurface.Gemology),
        toolPins = readPins("pinned_tools", PinSurface.Tools)
    ))
    val state = mutable.asStateFlow()

    @Synchronized
    fun update(change: (AtlasPreferences) -> AtlasPreferences) {
        val updated = change(mutable.value)
        if (updated == mutable.value) return
        storage.edit {
            if (updated.identifyMode != mutable.value.identifyMode) putString("identify_mode", updated.identifyMode.name)
            if (updated.gemologyPins != mutable.value.gemologyPins) putString("pinned_gemology", JSONArray(updated.gemologyPins.map { it.name }).toString())
            if (updated.toolPins != mutable.value.toolPins) putString("pinned_tools", JSONArray(updated.toolPins.map { it.name }).toString())
            putString("theme", updated.theme.name)
            putBoolean("dynamic", updated.dynamicColors)
            putString("layout", updated.layout.name)
            putString("favorites", JSONArray(updated.favorites).toString())
            putString("recent", JSONArray(updated.recent).toString())
            putString("searches", JSONArray(updated.searches).toString())
            if (updated.dictionaryBookmarks != mutable.value.dictionaryBookmarks) {
                putString("dictionary_bookmarks", JSONArray(updated.dictionaryBookmarks.toList().sorted()).toString())
            }
        }
        mutable.value = updated
    }

    private fun readPins(key: String, surface: PinSurface): List<Toolkit> =
        if (!storage.contains(key)) surface.defaults else normalizePins(readArray(key) { a, i -> a.optString(i) })

    private fun <T : Any> readArray(key: String, parse: (JSONArray, Int) -> T?): List<T> {
        val value = storage.getString(key, null) ?: return emptyList()
        val array = try {
            JSONArray(value)
        } catch (_: org.json.JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { parse(array, it) }
    }
}
