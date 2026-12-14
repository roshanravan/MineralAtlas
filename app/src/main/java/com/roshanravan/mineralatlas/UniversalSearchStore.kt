package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin helper keeping recently used feature history most-recent-first,
 * deduplicated by stable Feature ID, and bounded.
 */
internal fun recordRecentFeatureId(
    current: List<String>,
    featureId: String,
    maxSize: Int = 30,
): List<String> {
    val clean = featureId.trim()
    if (clean.isEmpty()) return normalizeFeatureIds(current).take(maxSize)
    return (listOf(clean) + normalizeFeatureIds(current).filterNot { it == clean }).take(maxSize)
}

/**
 * Resolve a stable Feature ID for a Toolkit navigation target (including subtools and
 * individual Precious Metals & Jeweler's Lab calculators).
 */
internal fun resolveFeatureIdForToolkitLaunch(toolkit: Toolkit, value: String = ""): String {
    val subToken = value.substringBefore('|').trim()
    if (toolkit == Toolkit.PreciousMetalsLab && subToken.startsWith("calc:")) {
        val calcId = subToken.removePrefix("calc:").trim()
        if (calcId.isNotEmpty()) return featureIdForJewelerCalc(calcId)
    }
    if (subToken.isNotEmpty()) {
        val exactSub = FeatureRegistry.allFeatures.firstOrNull {
            val d = it.destination
            d is UniversalDestination.Tool && d.toolkitName == toolkit.name && d.subtoolId == subToken
        }
        if (exactSub != null) return exactSub.id
    }
    return featureIdForToolkit(toolkit)
}

/**
 * Offline SharedPreferences adapter for Universal Tool Finder recent searches,
 * recently used features (most-recent-first), and local frequently-used tool counts.
 * Zero network activity or telemetry.
 */
internal object UniversalSearchStore {
    private const val PREFS_NAME = "mineralatlas_universal_search"
    private const val KEY_RECENTS = "recent_queries"
    private const val KEY_COUNTS = "feature_launch_counts"
    private const val KEY_RECENT_FEATURES = "recent_feature_ids"
    private const val MAX_RECENTS = 12
    private const val MAX_RECENT_FEATURES = 30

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

    fun loadRecentFeatureIds(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_FEATURES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            normalizeFeatureIds(
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                },
            ).take(MAX_RECENT_FEATURES)
        }.getOrDefault(emptyList())
    }

    fun recordRecentFeature(context: Context, featureId: String): List<String> {
        val updated = recordRecentFeatureId(loadRecentFeatureIds(context), featureId, MAX_RECENT_FEATURES)
        val arr = JSONArray()
        updated.forEach(arr::put)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT_FEATURES, arr.toString()).apply()
        return updated
    }

    fun clearRecentFeatures(context: Context): List<String> {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT_FEATURES, "[]").apply()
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
        val clean = featureId.trim()
        if (clean.isEmpty()) return loadLaunchCounts(context)
        recordRecentFeature(context, clean)
        val counts = loadLaunchCounts(context).toMutableMap()
        counts[clean] = (counts[clean] ?: 0) + 1
        val obj = JSONObject()
        counts.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_COUNTS, obj.toString()).apply()
        return counts
    }

    fun recordToolkitLaunch(context: Context, toolkit: Toolkit, value: String = "") {
        val featureId = resolveFeatureIdForToolkitLaunch(toolkit, value)
        recordFeatureLaunch(context, featureId)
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
