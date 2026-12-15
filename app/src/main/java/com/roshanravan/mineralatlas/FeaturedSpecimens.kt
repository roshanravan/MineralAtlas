package com.roshanravan.mineralatlas

import android.content.Context
import kotlin.random.Random

/**
 * Dynamic, session-stable, offline Featured Specimens engine for Discover.
 *
 * - Selects strictly from minerals with genuine, verified, readable specimen photographs.
 * - Randomly selects a fresh non-repeating set once per cold application launch across the
 *   entire eligible mineral database (never a hardcoded list).
 * - Persists a rolling window of recently shown mineral IDs offline in SharedPreferences
 *   to minimize repetition across consecutive cold launches.
 * - Keeps the selection stable throughout the active process session (tab switches,
 *   returning to Discover, orientation changes, and theme changes never regenerate it).
 */
internal object FeaturedSpecimensEngine {

    const val DEFAULT_FEATURED_COUNT: Int = 4
    const val RECENT_HISTORY_LIMIT: Int = 16

    fun selectForLaunch(
        eligibleWithVerifiedPhotos: List<MineralSummary>,
        recentlyShownIds: Set<Long>,
        count: Int = DEFAULT_FEATURED_COUNT,
        random: Random = Random.Default,
    ): List<MineralSummary> {
        if (count <= 0) return emptyList()
        val validPool = eligibleWithVerifiedPhotos
            .asSequence()
            .filter { !it.thumbnailId.isNullOrBlank() }
            .distinctBy(MineralSummary::id)
            .toList()
        if (validPool.isEmpty()) return emptyList()

        val fresh = validPool.filter { it.id !in recentlyShownIds }.shuffled(random)
        if (fresh.size >= count) return fresh.take(count)

        val fallback = validPool.filter { it.id in recentlyShownIds }.shuffled(random)
        return (fresh + fallback).take(count)
    }

    fun updateRecentHistory(
        previousHistory: List<Long>,
        selected: List<MineralSummary>,
        maxHistory: Int = RECENT_HISTORY_LIMIT,
    ): List<Long> {
        val selectedIds = selected.map(MineralSummary::id)
        return (selectedIds + previousHistory).distinct().take(maxHistory)
    }
}

internal object FeaturedSpecimensSession {
    private const val PREFS_NAME = "mineralatlas_featured_specimens"
    private const val KEY_RECENT_IDS = "recent_featured_ids"

    private val lock = Any()
    @Volatile
    private var sessionSelection: List<MineralSummary>? = null

    fun currentSelectionOrNull(): List<MineralSummary>? = sessionSelection

    fun getOrSelectForSession(
        context: Context,
        eligibleWithVerifiedPhotos: List<MineralSummary>,
        count: Int = FeaturedSpecimensEngine.DEFAULT_FEATURED_COUNT,
        random: Random = Random.Default,
    ): List<MineralSummary> {
        sessionSelection?.takeIf { it.isNotEmpty() }?.let { return it }
        synchronized(lock) {
            sessionSelection?.takeIf { it.isNotEmpty() }?.let { return it }
            if (eligibleWithVerifiedPhotos.isEmpty()) return emptyList()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val previous = prefs.getString(KEY_RECENT_IDS, "")
                .orEmpty()
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
            val chosen = FeaturedSpecimensEngine.selectForLaunch(
                eligibleWithVerifiedPhotos = eligibleWithVerifiedPhotos,
                recentlyShownIds = previous.toSet(),
                count = count,
                random = random,
            )
            if (chosen.isNotEmpty()) {
                val updated = FeaturedSpecimensEngine.updateRecentHistory(previous, chosen)
                prefs.edit().putString(KEY_RECENT_IDS, updated.joinToString(",")).apply()
                sessionSelection = chosen
            }
            return chosen
        }
    }

    internal fun resetSessionForTest() {
        synchronized(lock) {
            sessionSelection = null
        }
    }
}
