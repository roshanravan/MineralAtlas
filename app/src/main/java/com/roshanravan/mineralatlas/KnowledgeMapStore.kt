package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android asset loader & offline SharedPreferences bookmarks store
 * for MineralAtlas v0.7.4 Interactive Knowledge Map Explorer.
 */
internal object KnowledgeMapStore {
    private const val ASSET_PATH = "knowledge/knowledge_maps.json"
    private const val PREFS_NAME = "mineralatlas_knowledge_maps"
    private const val KEY_BOOKMARKS = "bookmarked_node_ids"

    @Volatile
    private var cached: Pair<String, KnowledgeMapDataset>? = null

    fun loadDataset(context: Context): KnowledgeMapDataset {
        val key = context.packageCodePath
        cached?.takeIf { it.first == key }?.let { return it.second }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrElse {
            KnowledgeMapDataset(author = "Farshid Roshanravan", maps = emptyList())
        }
        cached = key to loaded
        return loaded
    }

    internal fun parseJson(raw: String): KnowledgeMapDataset {
        val root = JSONObject(raw)
        val mapsArr = root.optJSONArray("maps") ?: JSONArray()
        val maps = (0 until mapsArr.length()).map { i ->
            val mo = mapsArr.getJSONObject(i)
            val nodesArr = mo.optJSONArray("nodes") ?: JSONArray()
            val nodes = (0 until nodesArr.length()).map { j ->
                val no = nodesArr.getJSONObject(j)
                KnowledgeNode(
                    id = no.getString("id"),
                    parentId = if (no.isNull("parentId")) null else no.optString("parentId").ifBlank { null },
                    depth = no.optInt("depth", 0),
                    order = no.optInt("order", j),
                    label = no.getString("label"),
                    shape = no.optString("shape", "default"),
                    dateRange = if (no.isNull("dateRange")) null else no.optString("dateRange").ifBlank { null },
                    linkType = if (no.isNull("linkType")) null else no.optString("linkType").ifBlank { null },
                    linkId = if (no.isNull("linkId")) null else no.optString("linkId").ifBlank { null },
                )
            }
            KnowledgeMap(
                id = mo.getString("id"),
                slug = mo.optString("slug", mo.getString("id")),
                title = mo.getString("title"),
                author = mo.optString("author", "Farshid Roshanravan"),
                repo = mo.optString("repo", ""),
                url = mo.optString("url", ""),
                diagramType = mo.optString("diagramType", "mindmap"),
                category = mo.optString("category", "Gemology"),
                summary = mo.optString("summary", ""),
                licenseNote = mo.optString("licenseNote", ""),
                nodeCount = mo.optInt("nodeCount", nodes.size),
                maxDepth = mo.optInt("maxDepth", 1),
                nodes = nodes,
            )
        }
        return KnowledgeMapDataset(author = root.optString("author", "Farshid Roshanravan"), maps = maps)
    }

    fun loadBookmarkedNodeIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_BOOKMARKS, emptySet()).orEmpty().toSet()

    fun toggleBookmark(context: Context, nodeId: String): Set<String> {
        val current = loadBookmarkedNodeIds(context).toMutableSet()
        if (!current.add(nodeId)) current.remove(nodeId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_BOOKMARKS, current).apply()
        return current
    }
}
