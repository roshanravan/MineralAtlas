package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONObject
import java.io.FileNotFoundException

private data class ScopedEvidence(
    val identity: Long, val name: String, val species: String?, val profileId: Long?,
    val fields: List<Pair<Diagnostic, RecordedProperty>>, val atlasId: String? = null
)

internal fun loadAdvancedIdentification(
    context: Context, catalog: List<IdentificationRecord>, atlas: AtlasData
): List<IdentificationRecord> {
    val evidence = buildList {
        try {
            context.assets.open("identification_evidence.jsonl").bufferedReader().useLines { lines ->
                lines.forEach { add(readEvidence(JSONObject(it))) }
            }
        } catch (_: FileNotFoundException) {
            // The standard build uses only its local catalog and optional chart.
        }
        val chart = atlas as? AtlasData.Ready
        chart?.materials?.forEachIndexed { index, material ->
            val citation = "${chart.source} · Chart ${material.chart}, row ${material.row}"
            val fields = buildList {
                for ((property, value) in material.numbers) {
                    add(property.diagnostic to RecordedProperty(value.display(), citation, ranges = listOf(value)))
                }
                for ((property, values) in material.terms) {
                    val diagnostic = when (property) {
                        AtlasTerm.Color -> Diagnostic.Color
                        AtlasTerm.Transparency -> Diagnostic.Transparency
                        AtlasTerm.Crystal -> Diagnostic.CrystalSystem
                        AtlasTerm.Sign -> Diagnostic.OpticSign
                        AtlasTerm.Character -> Diagnostic.OpticalCharacter
                    }
                    val refraction = values.map(::normalizeQuery).mapNotNull {
                        when (it) {
                            "singly refractive" -> "single refraction"
                            "doubly refractive" -> "double refraction"
                            "aggregate" -> "aggregate"
                            else -> null
                        }
                    }.toSet()
                    val normalized = values.map { chartObservation(diagnostic, it) }.filter {
                        diagnostic != Diagnostic.OpticalCharacter || it in setOf("uniaxial", "biaxial", "isotropic")
                    }.toSet()
                    if (normalized.isNotEmpty()) add(diagnostic to RecordedProperty(values.joinToString(), citation, normalized,
                        canContradict = diagnostic != Diagnostic.Color))
                    if (property == AtlasTerm.Character && refraction.isNotEmpty())
                        add(Diagnostic.Refraction to RecordedProperty(refraction.joinToString(), citation, refraction))
                }
            }
            val mineral = catalog.singleOrNull { it.mineral.name == material.profileName }
            add(ScopedEvidence(-20000L - index, material.name, material.profileName?.takeUnless { it == material.name },
                mineral?.mineral?.id, fields, material.id))
        }
    }
    val byProfile = catalog.associateBy { it.mineral.id }
    val knownParents = evidence.filter { it.species != null }.groupBy { dictionaryKey(it.name) }
        .mapValues { (_, sameName) -> sameName.mapNotNull { it.species?.let(::dictionaryKey) }.distinct().singleOrNull() }
    val byIdentity = evidence.groupBy { row ->
        val profile = byProfile[row.profileId]
        if (profile != null && normalizeQuery(profile.mineral.name) == normalizeQuery(row.name))
            profile.mineral.id.toString()
        else {
            val name = dictionaryKey(row.name)
            val species = row.species?.let(::dictionaryKey) ?: knownParents[name].orEmpty()
            "material:$name|$species"
        }
    }
    fun integrate(base: IdentificationRecord, sources: List<ScopedEvidence>): IdentificationRecord {
        val fields = sources.flatMap { it.fields }.groupBy({ it.first }, { it.second })
        return base.copy(additional = fields.mapValues { (_, values) -> values.distinct() },
            atlasIds = sources.mapNotNull { it.atlasId }.toSet(),
            gemReference = sources.any { row -> row.atlasId != null || row.fields.any { it.second.source.startsWith("GIA Gem Identification") } })
    }
    return catalog.map { integrate(it, byIdentity[it.mineral.id.toString()].orEmpty()) } +
        byIdentity.filterKeys { it.startsWith("material:") }.values.map { sources ->
            val first = sources.firstOrNull { it.species != null } ?: sources.first()
            val profileId = sources.mapNotNull { it.profileId }.distinct().singleOrNull()
            val hue = when (dictionaryKey(first.name)) {
                "ruby" -> setOf("red")
                "sapphire", "aquamarine" -> setOf("blue")
                "emerald" -> setOf("green")
                "amethyst" -> setOf("purple", "violet")
                else -> emptySet()
            }
            integrate(IdentificationRecord(MineralSummary(first.identity, first.name, null, null),
                emptyMap(), profileId = profileId, species = first.species, requiredGemHue = hue), sources)
        }
}

private fun readEvidence(row: JSONObject): ScopedEvidence {
    val species = row.getString("species")
    val variety = row.getString("variety")
    val source = row.getString("citation")
    val fields = row.getJSONArray("fields")
    return ScopedEvidence(-row.getLong("id"), variety.ifBlank { species }, species.takeIf { variety.isNotBlank() },
        row.optLong("profile").takeIf { it > 0 }, List(fields.length()) { index ->
            val field = fields.getJSONObject(index)
            val property = Diagnostic.valueOf(field.getString("property"))
            val range = field.optJSONArray("bounds")?.let { Interval(it.getDouble(0), it.getDouble(1)) }
            val words = field.getJSONArray("terms").let { values ->
                List(values.length()) { values.getString(it) }.toSet()
            }
            property to RecordedProperty(range?.display() ?: words.joinToString(), source,
                words, listOfNotNull(range), canContradict = !field.getBoolean("supportOnly"))
        })
}

internal val AtlasNumber.diagnostic: Diagnostic
    get() = when (this) {
        AtlasNumber.RI -> Diagnostic.RefractiveIndex
        AtlasNumber.SG -> Diagnostic.SpecificGravity
        AtlasNumber.Birefringence -> Diagnostic.Birefringence
        AtlasNumber.Hardness -> Diagnostic.Hardness
    }


internal fun chartObservation(property: Diagnostic, text: String): String {
    val value = normalizeQuery(text)
    return if (property == Diagnostic.CrystalSystem && value in setOf("cubic", "isometric")) "cubic (isometric)" else value
}
