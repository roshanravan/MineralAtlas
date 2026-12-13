package com.roshanravan.mineralatlas

import android.content.Context
import java.io.FileNotFoundException
import java.text.Normalizer
import java.util.Locale
import org.json.JSONObject

internal enum class AtlasNumber(val label: String, val limits: ClosedFloatingPointRange<Double>) {
    RI("RI", 1.0..5.0), SG("Specific gravity", 0.1..30.0),
    Birefringence("Birefringence", 0.0..4.0), Hardness("Mohs hardness", 1.0..10.0)
}

internal enum class AtlasTerm(val label: String) {
    Color("Color"), Transparency("Transparency"), Character("Optical character"),
    Sign("Optic sign"), Crystal("Crystal system")
}

internal data class AtlasMaterial(
    val id: String, val name: String, val profileName: String?, val aliases: List<String>,
    val numbers: Map<AtlasNumber, Interval>, val terms: Map<AtlasTerm, Set<String>>,
    val details: Map<String, String>, val notes: List<String>
) {
    val chart: String get() = id.substringBefore('-')
    val row: Int get() = id.substringAfter('-').toInt()
    private val searchable = searchKey((listOfNotNull(name, profileName) + aliases).joinToString(" "))
    fun matchesWords(words: List<String>) = words.all(searchable::contains)
}

private fun searchKey(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
    .replace(Regex("""\p{M}+"""), "").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

internal data class AtlasFilter(
    val query: String = "", val chart: String = "",
    val ranges: Map<AtlasNumber, Interval> = emptyMap(),
    val terms: Map<AtlasTerm, String> = emptyMap(),
    val sort: AtlasNumber? = null, val descending: Boolean = false
) {
    fun apply(materials: List<AtlasMaterial>): List<AtlasMaterial> {
        val words = searchKey(query).split(' ').filter(String::isNotEmpty)
        val names = compareBy<AtlasMaterial> { searchKey(it.name) }.thenBy { it.id }
        val direction = if (descending) -1 else 1
        val order = sort
        val comparator = if (order == null) {
            if (descending) names.reversed() else names
        } else {
            compareBy<AtlasMaterial> { it.numbers[order] == null }
                .thenBy { it.numbers[order]?.low?.times(direction) }.then(names)
        }
        return materials.filter { material ->
            (chart.isEmpty() || material.chart == chart) && material.matchesWords(words) &&
                ranges.all { (property, range) -> material.numbers[property]?.intersects(range) == true } &&
                terms.all { (property, value) -> value in material.terms[property].orEmpty() }
        }.sortedWith(comparator)
    }
}

internal fun atlasRange(property: AtlasNumber, lower: String, upper: String): Interval? {
    val low = if (lower.isBlank()) property.limits.start else lower.trim().toDoubleOrNull() ?: return null
    val high = if (upper.isBlank()) property.limits.endInclusive else upper.trim().toDoubleOrNull() ?: return null
    return Interval(low, high).takeIf { low in property.limits && high in property.limits && low <= high }
}

internal sealed interface AtlasData {
    data object Unavailable : AtlasData
    data object Invalid : AtlasData
    data class Ready(val source: String, val materials: List<AtlasMaterial>) : AtlasData

    companion object {
        fun read(context: Context): AtlasData = try {
            val root = context.assets.open("gem_property_atlas.json").bufferedReader().use { JSONObject(it.readText()) }
            require(root.getInt("schema") == 1)
            val data = root.getJSONArray("materials")
            val materials = List(data.length()) { index ->
                val row = data.getJSONObject(index)
                val id = row.getString("id")
                require(id.matches(Regex("[AB]-[1-9][0-9]?")))
                val numbers = row.getJSONObject("numbers")
                val terms = row.getJSONObject("terms")
                val details = row.getJSONObject("details")
                AtlasMaterial(id, row.getString("name"), row.optString("profile").ifBlank { null },
                    row.strings("aliases"), AtlasNumber.entries.filter { numbers.has(it.name) }.associateWith {
                        val values = numbers.getJSONArray(it.name)
                        require(values.length() == 2)
                        requireNotNull(atlasRange(it, values.getDouble(0).toString(), values.getDouble(1).toString()))
                    }, AtlasTerm.entries.filter { terms.has(it.name) }.associateWith {
                        terms.strings(it.name).toSet()
                    }, details.keys().asSequence().associateWith(details::getString), row.strings("notes"))
            }
            require(materials.map { it.id }.toSet().size == materials.size)
            Ready(root.getString("source"), materials)
        } catch (_: FileNotFoundException) {
            Unavailable
        } catch (_: Exception) {
            Invalid
        }
    }
}

private fun JSONObject.strings(key: String): List<String> =
    optJSONArray(key)?.let { values -> List(values.length()) { values.getString(it) } }.orEmpty()
