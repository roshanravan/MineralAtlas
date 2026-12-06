package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline SharedPreferences adapter for Universal Tool Finder recent searches
 * and local frequently-used tool counts. Zero network activity or telemetry.
 */
internal object UniversalSearchStore {
    private const val PREFS_NAME = "mineralatlas_universal_search"
    private const val KEY_RECENTS = "recent_queries"
    private const val KEY_COUNTS = "feature_launch_counts"
    private const val MAX_RECENTS = 12

    fun loadRecentSearches(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun recordSearch(context: Context, query: String): List<String> {
        val clean = query.trim()
        if (clean.length < 2) return loadRecentSearches(context)
        val updated = (listOf(clean) + loadRecentSearches(context).filterNot { it.equals(clean, ignoreCase = true) })
            .take(MAX_RECENTS)
        val arr = JSONArray()
        updated.forEach(arr::put)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENTS, arr.toString()).apply()
        return updated
    }

    fun clearRecentSearches(context: Context): List<String> {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_RECENTS).apply()
        return emptyList()
    }

    fun loadLaunchCounts(context: Context): Map<String, Int> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optInt(k, 0)
                    if (v > 0) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun recordFeatureLaunch(context: Context, featureId: String): Map<String, Int> {
        val counts = loadLaunchCounts(context).toMutableMap()
        counts[featureId] = (counts[featureId] ?: 0) + 1
        val obj = JSONObject()
        counts.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_COUNTS, obj.toString()).apply()
        return counts
    }

    fun recordToolkitLaunch(context: Context, toolkit: Toolkit) {
        val matching = FeatureRegistry.allFeatures.firstOrNull {
            val dest = it.destination
            dest is UniversalDestination.Tool && dest.toolkitName == toolkit.name && dest.subtoolId == null
        } ?: return
        recordFeatureLaunch(context, matching.id)
    }

    fun frequentFeatures(context: Context, isPrivateEdition: Boolean, limit: Int = 5): List<RegisteredFeature> {
        val counts = loadLaunchCounts(context)
        return counts.entries
            .sortedByDescending { it.value }
            .mapNotNull { FeatureRegistry.byId[it.key] }
            .filter { it.isImplemented && (isPrivateEdition || it.editionAvailability != EditionAvailability.PRIVATE_ONLY) }
            .take(limit)
    }
}
