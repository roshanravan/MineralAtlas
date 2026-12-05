package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

internal enum class DictionaryCategory(val label: String) {
    Gemology("Gemology"), Mineralogy("Mineralogy"), Crystallography("Crystallography"),
    Geology("Geology"), Physical("Physical properties"), Chemistry("Chemical terminology"),
    Nomenclature("Gemstone nomenclature"), Diamond("Diamond terminology"), Color("Colored gemstones"),
    Instruments("Gemological instruments"), Appraisal("Appraisal"),
    Optics("Optical properties"), Variety("Gemstone varieties"), Science("Scientific terminology"),
    Cutting("Lapidary and cutting"), Jewelry("Jewelry and appraisal"), Organic("Pearls and organic materials"),
    Treatment("Treatments and enhancements"), Synthetic("Synthetic and imitation materials"),
    Historical("Historical names"), Trade("Trade names"), Misnomer("Misleading names"),
    Abbreviation("Scientific abbreviations"), Authorities("Historical authorities")
}

internal enum class DictionaryStatus(val label: String) {
    Current("Current"), Historical("Historical"), Obsolete("Obsolete"), Misleading("Misleading"),
    Commercial("Commercial"), Alternative("Alternative")
}

internal data class DictionaryCitation(val author: String, val edition: String, val pages: List<Int>)
internal data class DictionarySense(val label: String, val definition: String, val citation: DictionaryCitation? = null)

internal data class DictionaryEntry(
    val title: String, val definition: String, val category: DictionaryCategory,
    val aliases: List<String> = emptyList(), val related: List<String> = emptyList(),
    val profiles: List<String> = emptyList(), val status: DictionaryStatus = DictionaryStatus.Current,
    val source: String? = null, val pages: List<Int> = emptyList(),
    val pronunciation: String? = null, val note: String? = null,
    val abbreviations: List<String> = emptyList(),
    val additionalCategories: Set<DictionaryCategory> = emptySet(),
    val senses: List<DictionarySense> = emptyList(), val citations: List<DictionaryCitation> = emptyList()
) {
    val id = dictionaryKey(title)
}

private val accents = Regex("""\p{M}+""")
private val punctuation = Regex("""[^\p{L}\p{N}]+""")

internal fun dictionaryKey(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
        .replace(accents, "").replace(punctuation, " ").trim()

internal class DictionaryIndex(entries: List<DictionaryEntry>) {
    private data class SearchRow(val entry: DictionaryEntry, val names: List<String>,
        val related: String, val definition: String)
    val entries = entries.sortedBy { it.id }
    private val rows = this.entries.map { entry ->
        SearchRow(entry, (entry.aliases + entry.abbreviations).map(::dictionaryKey),
            dictionaryKey((entry.related + entry.profiles).joinToString(" ")),
            dictionaryKey((listOf(entry.definition) + entry.senses.map { it.definition }).joinToString(" ")))
    }
    private val identities = this.entries.associateBy { it.id }
    private val names = rows.flatMap { row -> row.names.map { it to row.entry } }
        .groupBy({ it.first }, { it.second })
    private val postings = buildMap<String, MutableList<Int>> {
        rows.forEachIndexed { id, row ->
            val searchable = (row.names + row.entry.id + row.related + row.definition).joinToString(" ")
            (1..3).forEach { size ->
                searchable.windowed(size).filterNot { ' ' in it }.toSet().forEach { part ->
                    getOrPut(part) { mutableListOf() }.add(id)
                }
            }
        }
    }.mapValues { it.value.toIntArray() }

    init {
        require(identities.size == entries.size)
        require(entries.all { entry -> entry.related.all { dictionaryKey(it) in identities } })
    }

    fun exact(term: String): DictionaryEntry? {
        val key = dictionaryKey(term)
        return identities[key] ?: names[key]?.distinct()?.singleOrNull()
    }

    fun forProfile(name: String): List<DictionaryEntry> =
        entries.filter { entry -> entry.profiles.any { it.equals(name, ignoreCase = true) } }

    fun search(query: String, category: DictionaryCategory? = null, initial: Char? = null,
        status: DictionaryStatus? = null, limit: Int = Int.MAX_VALUE): List<DictionaryEntry> {
        val key = dictionaryKey(query)
        val words = key.split(' ').filter(String::isNotEmpty)
        val parts = words.flatMap { it.windowed(minOf(it.length, 3)) }.distinct()
        val candidates = if (parts.isEmpty()) rows.indices.asSequence() else {
            val lists = parts.map { postings[it] ?: intArrayOf() }.sortedBy { it.size }
            lists.first().asSequence().filter { id -> lists.drop(1).all { it.binarySearch(id) >= 0 } }
        }
        fun filtered(ids: Sequence<Int>) = ids.map { rows[it] }.filter { row ->
            (category == null || row.entry.category == category || category in row.entry.additionalCategories) &&
                (initial == null || row.entry.id.firstOrNull()?.uppercaseChar() == initial) &&
                (status == null || row.entry.status == status)
        }
        val ranked = Array(7) { mutableListOf<DictionaryEntry>() }
        filtered(candidates).forEach { row ->
            val rank = when {
                key.isEmpty() || row.entry.id == key -> 0
                key in row.names -> 1
                row.entry.id.startsWith(key) -> 2
                row.names.any { it.startsWith(key) } -> 3
                words.all { word -> (row.names + row.entry.id).any { word in it } } -> 4
                words.all { it in row.related } -> 5
                words.all { it in row.definition } -> 6
                else -> return@forEach
            }
            ranked[rank].add(row.entry)
        }
        if (ranked.all { it.isEmpty() } && key.length in 4..45 && words.size == 1) {
            return filtered(rows.indices.asSequence()).filter { row ->
                (row.names + row.entry.id).any { oneEditApart(key, it) }
            }.take(limit).map { it.entry }.toList()
        }
        return ranked.asSequence().flatMap { it.asSequence() }.take(limit).toList()
    }
}

private fun oneEditApart(a: String, b: String): Boolean {
    if (kotlin.math.abs(a.length - b.length) > 1) return false
    if (a.length > b.length) return oneEditApart(b, a)
    val first = a.indices.firstOrNull { a[it] != b[it] } ?: return true
    if (a.length < b.length) return a.regionMatches(first, b, first + 1, a.length - first)
    if (a.regionMatches(first + 1, b, first + 1, a.length - first - 1)) return true
    return first + 1 < a.length && a[first] == b[first + 1] && a[first + 1] == b[first] &&
        a.regionMatches(first + 2, b, first + 2, a.length - first - 2)
}

internal data class ReferenceTerm(val title: String, val definition: String, val related: String? = null)

internal val opticalTerms = listOf(
    ReferenceTerm("Refractive index", "The ratio of light speed in vacuum to its phase speed in a material. Report the wavelength when known."),
    ReferenceTerm("Single refraction", "Light propagates with one index for the direction and conditions examined. This can occur in isotropic material or along an optic axis."),
    ReferenceTerm("Double refraction", "An anisotropic crystal generally supports two orthogonally polarized waves with different indices for a propagation direction.", "Birefringence"),
    ReferenceTerm("Isotropic", "The optical response is direction independent in an unstressed homogeneous sample."),
    ReferenceTerm("Anisotropic", "The optical response depends on direction. Crystal symmetry governs the permitted index relationships."),
    ReferenceTerm("Uniaxial positive", "The principal extraordinary index ε exceeds the ordinary index ω."),
    ReferenceTerm("Uniaxial negative", "The principal extraordinary index ε is less than the ordinary index ω."),
    ReferenceTerm("Biaxial positive", "The acute bisectrix is parallel to the principal direction Z, associated with the highest principal index γ."),
    ReferenceTerm("Biaxial negative", "The acute bisectrix is parallel to the principal direction X, associated with the lowest principal index α."),
    ReferenceTerm("Birefringence", "The difference between two refractive indices. Maximum birefringence uses the largest and smallest principal indices of the same material under comparable conditions."),
    ReferenceTerm("Pleochroism", "Variation in absorption color with polarization and viewing direction.", "Dichroism"),
    ReferenceTerm("Dichroism", "Two distinct principal absorption colors, typical of colored uniaxial crystals."),
    ReferenceTerm("Trichroism", "Three distinct principal absorption colors possible in colored biaxial crystals."),
    ReferenceTerm("Dispersion", "Change in refractive index with wavelength. It can separate white light into spectral colors."),
    ReferenceTerm("Optic axes", "Propagation directions for which the two refractive indices coincide. Uniaxial materials have one and biaxial materials have two."),
    ReferenceTerm("Interference figures", "Patterns produced with convergent polarized light. Their geometry can help identify optic character and sign."),
    ReferenceTerm("Anomalous double refraction", "Birefringent effects in a nominally isotropic material, often caused by internal strain."),
    ReferenceTerm("Optical absorption", "The loss of transmitted light energy at particular wavelengths. Selective absorption helps determine body color."),
    ReferenceTerm("Fluorescence", "Luminescence during excitation that usually fades promptly when excitation stops.", "Phosphorescence"),
    ReferenceTerm("Phosphorescence", "Luminescence that persists after excitation is removed."),
    ReferenceTerm("Refractometer", "Measures a critical-angle boundary to estimate refractive index within the instrument and contact liquid limits."),
    ReferenceTerm("Polariscope", "Uses crossed polarizers to observe extinction or optical effects as a transparent specimen rotates."),
    ReferenceTerm("Dichroscope", "Separates orthogonal transmitted polarizations to compare absorption colors."),
    ReferenceTerm("Spectroscope", "Spreads light into wavelengths to show absorption bands or lines."),
    ReferenceTerm("Conoscope observation", "Uses convergent polarized light to inspect interference figures, often with a lens or interference sphere.")
)

internal val glossaryTerms = opticalTerms + listOf(
    ReferenceTerm("Crystal habit", "The outward growth form of a crystal or aggregate."),
    ReferenceTerm("Cleavage", "Preferential breakage along planes controlled by crystal structure."),
    ReferenceTerm("Fracture", "The appearance of a broken surface away from cleavage planes."),
    ReferenceTerm("Tenacity", "A material’s response to deformation or breaking, such as brittle or malleable behavior."),
    ReferenceTerm("Streak", "The color of a mineral’s powder. Producing it can damage a specimen."),
    ReferenceTerm("Hardness", "Resistance to scratching on the Mohs scale. This differs from resistance to breaking."),
    ReferenceTerm("Specific gravity", "The dimensionless ratio of a specimen’s density to a reference water density."),
    ReferenceTerm("Density", "Mass per unit volume, reported with units such as g/cm³."),
    ReferenceTerm("Solid solution", "Variation in composition within a crystal structure as atoms substitute for one another."),
    ReferenceTerm("Inclusion", "A substance or feature enclosed within a mineral, such as a crystal, fluid or gas."),
    ReferenceTerm("Treatment", "A process applied to change the appearance or durability of a gem, such as heating or fracture filling."),
    ReferenceTerm("Synthetic gem", "A human-grown material with substantially the same composition and crystal structure as its natural counterpart."),
    ReferenceTerm("Simulant", "A material used to imitate another gem’s appearance while having different properties."),
    ReferenceTerm("Type locality", "A locality associated with the original description of a mineral species."),
    ReferenceTerm("Paragenesis", "The association and formation sequence of minerals in a geological setting."),
    ReferenceTerm("Corundum", "Aluminium oxide mineral. Ruby is its red gem variety."),
    ReferenceTerm("Beryl", "A beryllium aluminium silicate. Emerald is its green gem variety associated with chromium and/or vanadium.")
)
