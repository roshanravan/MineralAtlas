package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android asset loader and offline SharedPreferences favorites store
 * for MineralAtlas v0.7.3 Jewelry History Atlas.
 *
 * Loads redistribution-cleared owner-authored & US public-domain dataset from
 * `assets/knowledge/jewelry_history.json` across all editions (Private, Standard, Community Beta).
 */
internal object JewelryHistoryStore {
    private const val ASSET_PATH = "knowledge/jewelry_history.json"
    private const val PREFS_NAME = "mineralatlas_jewelry_history"
    private const val KEY_FAVORITES = "favorite_period_ids"

    @Volatile
    private var cached: Pair<String, JewelryHistoryDataset>? = null

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val v = optString(i).trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    }

    fun loadDataset(context: Context): JewelryHistoryDataset {
        val key = context.packageCodePath
        cached?.takeIf { it.first == key }?.let { return it.second }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrElse {
            JewelryHistoryDataset(
                author = "Farshid Roshanravan",
                sources = emptyList(),
                periods = emptyList(),
                cutEvolution = emptyList(),
                houses = emptyList(),
            )
        }
        cached = key to loaded
        return loaded
    }

    internal fun parseJson(raw: String): JewelryHistoryDataset {
        val root = JSONObject(raw)
        val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
        val sources = (0 until sourcesArr.length()).map { i ->
            val o = sourcesArr.getJSONObject(i)
            HistorySourceRef(
                id = o.getString("id"),
                title = o.getString("title"),
                author = o.getString("author"),
                year = o.getString("year"),
                tier = o.optString("tier", "owner_original"),
                license = o.optString("license", ""),
            )
        }
        val periodsArr = root.optJSONArray("periods") ?: JSONArray()
        val periods = (0 until periodsArr.length()).map { i ->
            val o = periodsArr.getJSONObject(i)
            JewelryPeriod(
                id = o.getString("id"),
                name = o.getString("name"),
                sectionGroup = o.optString("sectionGroup", ""),
                taxonomyType = o.optString("taxonomyType", "political_era"),
                regionGroup = o.optString("regionGroup", ""),
                dateDisplay = o.optString("dateDisplay", ""),
                startYear = if (o.isNull("startYear")) null else o.optInt("startYear"),
                endYear = if (o.isNull("endYear")) null else o.optInt("endYear"),
                summary = o.optString("summary", ""),
                highlights = o.optJSONArray("highlights").toStringList(),
                metalsAndAlloys = o.optJSONArray("metalsAndAlloys").toStringList(),
                gemstones = o.optJSONArray("gemstones").toStringList(),
                diamondCuts = o.optJSONArray("diamondCuts").toStringList(),
                settings = o.optJSONArray("settings").toStringList(),
                manufacturingTechniques = o.optJSONArray("manufacturingTechniques").toStringList(),
                enamelingTechniques = o.optJSONArray("enamelingTechniques").toStringList(),
                motifs = o.optJSONArray("motifs").toStringList(),
                jewelryForms = o.optJSONArray("jewelryForms").toStringList(),
                hallmarkingNotes = o.optString("hallmarkingNotes", ""),
                authenticationConsiderations = o.optString("authenticationConsiderations", ""),
                reproductionsAndAlterations = o.optString("reproductionsAndAlterations", ""),
                overlappingPeriods = o.optJSONArray("overlappingPeriods").toStringList(),
                revivalStyles = o.optJSONArray("revivalStyles").toStringList(),
                isMourningRelevant = o.optBoolean("isMourningRelevant", false),
                sourceIds = o.optJSONArray("sourceIds").toStringList(),
            )
        }
        val cutsArr = root.optJSONArray("cutEvolution") ?: JSONArray()
        val cuts = (0 until cutsArr.length()).map { i ->
            val o = cutsArr.getJSONObject(i)
            DiamondCutEvolutionStage(
                id = o.getString("id"),
                stageOrder = o.optInt("stageOrder", i + 1),
                name = o.getString("name"),
                dateRange = o.optString("dateRange", ""),
                primaryPeriods = o.optJSONArray("primaryPeriods").toStringList(),
                structuralTraits = o.optString("structuralTraits", ""),
                tableRange = o.optString("tableRange", ""),
                culet = o.optString("culet", ""),
                girdle = o.optString("girdle", ""),
                cutLibraryQuery = o.optString("cutLibraryQuery", ""),
                archiveNote = o.optString("archiveNote", ""),
                sourceIds = o.optJSONArray("sources").toStringList(),
            )
        }
        val housesArr = root.optJSONArray("houses") ?: JSONArray()
        val houses = (0 until housesArr.length()).map { i ->
            val o = housesArr.getJSONObject(i)
            JewelryHouseProfile(
                id = o.getString("id"),
                name = o.getString("name"),
                country = o.optString("country", ""),
                activePeriod = o.optString("activePeriod", ""),
                associatedPeriods = o.optJSONArray("associatedPeriods").toStringList(),
                signatureTechniques = o.optString("signatureTechniques", ""),
                hallmarkNotes = o.optString("hallmarkNotes", ""),
                sourceId = o.optString("sourceId", "roshanravan_jht"),
            )
        }
        return JewelryHistoryDataset(
            author = root.optString("author", "Farshid Roshanravan"),
            sources = sources,
            periods = periods,
            cutEvolution = cuts.sortedBy(DiamondCutEvolutionStage::stageOrder),
            houses = houses,
        )
    }

    fun loadFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toSet()

    fun toggleFavorite(context: Context, periodId: String): Set<String> {
        val current = loadFavorites(context).toMutableSet()
        if (!current.add(periodId)) current.remove(periodId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_FAVORITES, current).apply()
        return current
    }
}
