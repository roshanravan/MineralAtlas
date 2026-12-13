package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android asset loader and offline SharedPreferences favorites store
 * for MineralAtlas v0.7.5 Gemstone Trade Color Terminology Atlas.
 */
internal object TradeColorStore {
    private const val ASSET_PATH = "knowledge/trade_color_terms.json"
    private const val PREFS_NAME = "mineralatlas_trade_colors"
    private const val KEY_FAVORITES = "favorite_term_ids"

    @Volatile
    private var cached: Pair<String, TradeColorDataset>? = null

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    fun loadDataset(context: Context): TradeColorDataset {
        val key = context.packageCodePath
        cached?.takeIf { it.first == key }?.let { return it.second }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrElse {
            TradeColorDataset("Farshid Roshanravan", emptyList(), emptyList(), emptyList(), emptyList())
        }
        cached = key to loaded
        return loaded
    }

    internal fun parseJson(raw: String): TradeColorDataset {
        val root = JSONObject(raw)
        val sArr = root.optJSONArray("sources") ?: JSONArray()
        val sources = (0 until sArr.length()).map { i ->
            val o = sArr.getJSONObject(i)
            TradeColorSourceRef(
                id = o.getString("id"),
                title = o.getString("title"),
                author = o.getString("author"),
                year = o.getString("year"),
                tier = o.optString("tier", "owner_original"),
            )
        }
        val pArr = root.optJSONArray("labPolicies") ?: JSONArray()
        val policies = (0 until pArr.length()).map { i ->
            val o = pArr.getJSONObject(i)
            LabPolicyProfile(
                lab = o.getString("lab"),
                stance = o.getString("stance"),
                unheatedRequired = o.getString("unheatedRequired"),
                originRule = o.getString("originRule"),
                notes = o.getString("notes"),
            )
        }
        val eArr = root.optJSONArray("ethicalGuidance") ?: JSONArray()
        val ethics = (0 until eArr.length()).map { i ->
            val o = eArr.getJSONObject(i)
            EthicalGuidanceSection(
                title = o.getString("title"),
                points = o.optJSONArray("points").toStringList(),
            )
        }
        val tArr = root.optJSONArray("terms") ?: JSONArray()
        val terms = (0 until tArr.length()).map { i ->
            val o = tArr.getJSONObject(i)
            val critObj = o.optJSONObject("labCriteria") ?: JSONObject()
            val critMap = linkedMapOf<String, String>()
            val keys = critObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                critMap[k] = critObj.optString(k)
            }
            TradeColorTerm(
                id = o.getString("id"),
                term = o.getString("term"),
                gemstoneSpecies = o.getString("gemstoneSpecies"),
                standardizationStatus = o.getString("standardizationStatus"),
                commercialUsage = o.getString("commercialUsage"),
                scientificDescription = o.getString("scientificDescription"),
                historicalUsage = o.getString("historicalUsage"),
                labCriteria = critMap,
                geographicAssociations = o.getString("geographicAssociations"),
                originLimitations = o.getString("originLimitations"),
                treatmentConsiderations = o.getString("treatmentConsiderations"),
                labVsTradeDifferences = o.getString("labVsTradeDifferences"),
                canonicalLinkType = if (o.isNull("canonicalLinkType")) null else o.optString("canonicalLinkType").ifBlank { null },
                canonicalLinkId = if (o.isNull("canonicalLinkId")) null else o.optString("canonicalLinkId").ifBlank { null },
                sourceIds = o.optJSONArray("sourceIds").toStringList(),
            )
        }
        return TradeColorDataset(
            author = root.optString("author", "Farshid Roshanravan"),
            sources = sources,
            labPolicies = policies,
            ethicalGuidance = ethics,
            terms = terms,
        )
    }

    fun loadFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toSet()

    fun toggleFavorite(context: Context, termId: String): Set<String> {
        val current = loadFavorites(context).toMutableSet()
        if (!current.add(termId)) current.remove(termId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_FAVORITES, current).apply()
        return current
    }
}
