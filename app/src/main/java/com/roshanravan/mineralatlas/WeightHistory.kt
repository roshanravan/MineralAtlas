package com.roshanravan.mineralatlas

import android.content.Context
import androidx.core.content.edit
import java.util.Base64

internal enum class WeightField {
    Gem, Cut, Length, Width, Depth, Sg, Correction, DiameterPair, Advanced, Girdle, Bulge, Crown, Culet, Dome, Base, Notes, SgOverride, CalculationKind
}

internal data class SavedWeight(val id: Long, val time: Long, val fields: Map<WeightField, String>, val carats: Double)

internal object WeightHistoryCodec {
    fun encode(items: List<SavedWeight>): String = items.joinToString("\n") { item ->
        listOf(item.id, item.time, item.carats, item.fields.entries.joinToString(",") { (key, value) ->
            "${key.name}:${Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))}"
        }).joinToString("|")
    }

    fun decode(raw: String): List<SavedWeight> = raw.lineSequence().filter(String::isNotBlank).mapNotNull { line ->
        runCatching {
            val parts = line.split('|', limit = 4)
            val values = parts[3].split(',').filter(String::isNotBlank).mapNotNull {
                val (key, value) = it.split(':', limit = 2)
                WeightField.entries.find { entry -> entry.name == key }?.let { entry ->
                    entry to Base64.getUrlDecoder().decode(value).toString(Charsets.UTF_8)
                }
            }.toMap()
            SavedWeight(parts[0].toLong(), parts[1].toLong(), values, parts[2].toDouble().also { require(positive(it)) })
        }.getOrNull()
    }.toList()
}

internal class LocalWeightHistory(context: Context) {
    private val store = context.getSharedPreferences("weight_estimator", Context.MODE_PRIVATE)
    fun read(): List<SavedWeight> = WeightHistoryCodec.decode(store.getString("calculations_v1", "").orEmpty())
    fun write(items: List<SavedWeight>) {
        store.edit { putString("calculations_v1", WeightHistoryCodec.encode(items)) }
    }
    fun names(key: String): Set<String> = store.getStringSet(key, emptySet()).orEmpty().toSet()
    fun setNames(key: String, names: Set<String>) { store.edit { putStringSet(key, names.toSet()) } }
    fun recents(): List<String> = store.getString("recents_v1", "").orEmpty().split('\n').filter(String::isNotBlank)
    fun setRecents(entries: List<String>) { store.edit { putString("recents_v1", entries.take(20).joinToString("\n")) } }
}
