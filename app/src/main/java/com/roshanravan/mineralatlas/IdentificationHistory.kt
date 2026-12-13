package com.roshanravan.mineralatlas

import android.content.Context
import android.os.Bundle
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

internal data class IdentificationSession(
    val id: String, val timestamp: Long, val advanced: Boolean, val strict: Boolean, val criteria: Map<String, String>,
    val mode: IdentifyMode = IdentifyMode.fromSession("", advanced)
) {
    fun draft() = Bundle().also { bundle -> criteria.forEach { (key, value) -> bundle.putString(key, value) } }
}

internal class IdentificationHistory(context: Context) {
    private val storage = context.getSharedPreferences("atlas_identification", Context.MODE_PRIVATE)
    private val items = MutableStateFlow(read())
    val sessions = items.asStateFlow()

    @Synchronized
    fun save(draft: Bundle, advanced: Boolean, strict: Boolean, id: String? = null, mode: IdentifyMode = IdentifyMode.fromSession("", advanced)): String {
        val key = id ?: UUID.randomUUID().toString()
        val criteria = draft.keySet().associateWith { draft.getString(it).orEmpty() }.filterValues { it.isNotBlank() }
        val session = IdentificationSession(key, System.currentTimeMillis(), advanced, strict, criteria, mode)
        replace(listOf(session) + items.value.filterNot { it.id == key })
        return key
    }

    @Synchronized
    fun delete(id: String) = replace(items.value.filterNot { it.id == id })

    @Synchronized
    fun clear() = replace(emptyList())

    private fun replace(value: List<IdentificationSession>) {
        val array = JSONArray()
        value.forEach { session ->
            array.put(JSONObject().put("id", session.id).put("timestamp", session.timestamp).put("advanced", session.advanced)
                .put("mode", session.mode.name).put("strict", session.strict).put("criteria", JSONObject(session.criteria)))
        }
        storage.edit { putString("sessions_v1", array.toString()) }
        items.value = value
    }

    private fun read(): List<IdentificationSession> = try {
        val array = JSONArray(storage.getString("sessions_v1", "[]") ?: "[]")
        (0 until array.length()).mapNotNull { position ->
            val item = array.optJSONObject(position) ?: return@mapNotNull null
            val criteria = item.optJSONObject("criteria") ?: return@mapNotNull null
            val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            IdentificationSession(id, item.optLong("timestamp"), item.optBoolean("advanced"),
                item.optBoolean("strict"), criteria.keys().asSequence().associateWith { criteria.optString(it) },
                IdentifyMode.fromSession(item.optString("mode"), item.optBoolean("advanced")))
        }
    } catch (_: JSONException) {
        emptyList()
    }
}

internal fun Bundle.criterionText(property: Diagnostic): String {
    val text = getString(property.name).orEmpty()
    return if (property == Diagnostic.CrystalSystem) when (text) {
        "cubic / isometric" -> "cubic (isometric)"
        "noncrystalline" -> "amorphous"
        else -> text
    } else text
}

internal fun Bundle.observations(): Map<Diagnostic, Observation> = Diagnostic.entries.mapNotNull { property ->
    val text = criterionText(property)
    val value = if (property.limits != null) {
        parseReading(property, text, getString("${property.name}.high").orEmpty(),
            getString("${property.name}.tolerance").orEmpty())
    } else {
        text.split(',').map(String::trim).filter(String::isNotBlank).toSet().takeIf(Set<String>::isNotEmpty)
            ?.let { Observation.Terms(it) }
    }
    value?.let { property to it }
}.toMap()
