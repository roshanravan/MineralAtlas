package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONObject

internal data class FoundationSource(val issuer: String, val edition: String, val locator: String, val url: String)
internal data class FoundationEntity(val id: String, val name: String, val kind: String, val aliases: List<String>)
internal data class FoundationRelation(val subject: String, val kind: String, val target: String, val source: String)
internal data class FoundationObservation(val entity: String, val property: String, val value: String,
    val context: String, val source: String, val wavelength: Interval? = null)

internal data class FoundationCatalog(
    val revision: String,
    val sources: Map<String, FoundationSource>,
    val entities: Map<String, FoundationEntity>,
    val relations: List<FoundationRelation>,
    val observations: List<FoundationObservation>
) {
    fun related(id: String) = relations.filter { it.subject == id || it.target == id }
    fun forEntity(id: String) = observations.filter { it.entity == id }

    fun legacyAnchor(id: String): FoundationEntity? {
        val entry = entities[id] ?: return null
        if (entry.kind == "species") return entry
        return relations.firstOrNull { it.subject == id && it.kind == "variety_of" }?.let { entities[it.target] }
    }

    fun forMineral(name: String) = entities.values.filter {
        legacyAnchor(it.id)?.name == name && forEntity(it.id).isNotEmpty()
    }

    fun search(query: String): List<FoundationEntity> = entities.values.filter { entry ->
        val terms = normalizeQuery(query).split(' ').filter(String::isNotBlank)
        val text = normalizeQuery((listOf(entry.name, entry.kind, legacyAnchor(entry.id)?.name.orEmpty()) +
            entry.aliases + forEntity(entry.id).flatMap { listOf(it.property,it.context) }).joinToString(" "))
        terms.all(text::contains)
    }.sortedBy { it.name }

    companion object {
        fun read(context: Context): FoundationCatalog {
            val json = context.resources.openRawResource(R.raw.foundation_reference).bufferedReader().use {
                JSONObject(it.readText())
            }
            require(json.getInt("schema") == 1)
            fun rows(key: String): List<JSONObject> = json.getJSONArray(key).let { array ->
                List(array.length()) { array.getJSONObject(it) }
            }
            val sources = rows("sources").associate { row ->
                row.getString("id") to FoundationSource(row.getString("issuer"), row.getString("edition"),
                    row.getString("locator"), row.getString("url"))
            }
            val entities = rows("entities").map { row ->
                val aliases = row.getJSONArray("aliases")
                FoundationEntity(row.getString("id"), row.getString("name"), row.getString("kind"),
                    List(aliases.length()) { aliases.getString(it) })
            }.associateBy(FoundationEntity::id)
            val relations = rows("relationships").map {
                FoundationRelation(it.getString("subject"), it.getString("kind"),it.getString("object"),it.getString("source"))
            }
            val observations = rows("observations").map { row ->
                val value = if (row.getString("unit") == "text") row.getString("text") else {
                    val low = row.getString("low")
                    val high = row.getString("high")
                    if (low == high) low else "$low–$high"
                }
                FoundationObservation(row.getString("entity"), row.getString("property"), value,
                    row.getString("context"), row.getString("source"),
                    if (row.getString("unit") == "nm") Interval(row.getString("low").toDouble(),
                        row.getString("high").toDouble()) else null)
            }
            return FoundationCatalog(json.getString("revision"), sources, entities, relations, observations)
        }
    }
}
