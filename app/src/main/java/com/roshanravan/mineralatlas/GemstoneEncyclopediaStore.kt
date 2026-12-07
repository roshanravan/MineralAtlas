package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object GemstoneEncyclopediaStore {
    private const val ASSET_PATH = "knowledge/gemstone_encyclopedia.json"
    private const val PREFS = "mineralatlas_gemstone_encyclopedia"
    private const val KEY_FAVORITES = "favorite_gem_ids"

    @Volatile
    private var cached: GemstoneEncyclopediaDataset? = null

    fun loadDataset(context: Context): GemstoneEncyclopediaDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseDataset(text)
        cached = parsed
        return parsed
    }

    fun parseDataset(jsonText: String): GemstoneEncyclopediaDataset {
        val root = JSONObject(jsonText)
        val sources = root.optJSONArray("sources").toList { obj ->
            EncyclopediaSource(
                id = obj.optString("id"),
                title = obj.optString("title"),
                author = obj.optString("author"),
                year = obj.optString("year"),
                tier = obj.optString("tier"),
            )
        }
        val presets = root.optJSONArray("comparisonPresets").toList { obj ->
            GemstoneComparisonPreset(
                id = obj.optString("id"),
                title = obj.optString("title"),
                subtitle = obj.optString("subtitle"),
                gemIds = obj.optJSONArray("gemIds").toStringList(),
            )
        }
        val gemstones = root.optJSONArray("gemstones").toList { obj ->
            GemstoneProfile(
                id = obj.optString("id"),
                name = obj.optString("name"),
                species = obj.optString("species"),
                group = obj.optString("group"),
                formula = obj.optString("formula"),
                crystalSystem = obj.optString("crystalSystem"),
                opticCharacter = obj.optString("opticCharacter"),
                riMin = obj.optDouble("riMin", 1.5),
                riMax = obj.optDouble("riMax", 1.5),
                dr = obj.optString("dr"),
                sgMin = obj.optDouble("sgMin", 2.5),
                sgMax = obj.optDouble("sgMax", 2.5),
                mohsMin = obj.optDouble("mohsMin", 5.0),
                mohsMax = obj.optDouble("mohsMax", 5.0),
                cleavage = obj.optString("cleavage"),
                fracture = obj.optString("fracture"),
                toughness = obj.optString("toughness"),
                dispersion = obj.optString("dispersion"),
                luster = obj.optString("luster"),
                colors = obj.optJSONArray("colors").toStringList(),
                chromophore = obj.optString("chromophore"),
                pleochroism = obj.optString("pleochroism"),
                uvSummary = obj.optString("uvSummary"),
                spectrumSummary = obj.optString("spectrumSummary"),
                inclusions = obj.optString("inclusions"),
                localities = obj.optJSONArray("localities").toStringList(),
                treatments = obj.optJSONArray("treatments").toStringList(),
                lookalikes = obj.optJSONArray("lookalikes").toStringList(),
                separationKeys = obj.optString("separationKeys"),
                clarityType = obj.optString("clarityType"),
                wearability = obj.optString("wearability"),
                ultrasonic = obj.optString("ultrasonic"),
                steam = obj.optString("steam"),
                thermalChemical = obj.optString("thermalChemical"),
                careNotes = obj.optString("careNotes"),
                tradeTermLink = obj.optString("tradeTermLink"),
                knowledgeMapLink = obj.optString("knowledgeMapLink"),
                fieldChecklist = obj.optJSONArray("fieldChecklist").toStringList(),
                sourceIds = obj.optJSONArray("sourceIds").toStringList(),
            )
        }
        return GemstoneEncyclopediaDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            comparisonPresets = presets,
            gemstones = gemstones,
        )
    }

    fun loadFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet())
            .orEmpty()
            .toSet()

    fun toggleFavorite(context: Context, gemId: String): Set<String> {
        val current = loadFavorites(context).toMutableSet()
        if (!current.add(gemId)) current.remove(gemId)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAVORITES, current)
            .apply()
        return current
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> mapper(getJSONObject(i)) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { i -> optString(i) }.filter { it.isNotBlank() }
    }
}
