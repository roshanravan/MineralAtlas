package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

internal data class MineralSummary(val id: Long, val name: String, val formula: String?, val thumbnailId: String?)
internal data class MineralName(val id: Long, val name: String, val kind: String, val officialName: String?) {
    val displayKind: String
        get() = if (kind == "legacy variety") "Variety (historical source)" else kind.replaceFirstChar(Char::uppercase)
}
internal data class SearchEntry(
    val mineral: MineralSummary,
    val aliases: List<MineralName>,
    val formula: String?,
    val group: String?,
    val classification: String?,
    val crystalSystem: String?,
    val locality: String?,
    val description: String? = null
)

internal enum class MatchGroup(val heading: String?) {
    Browse(null), Names("Name and variety matches"), Related("Other matches")
}

internal data class MineralMatch(
    val mineral: MineralSummary, val reason: String? = null, val group: MatchGroup = MatchGroup.Browse
)

private val whitespace = Regex("\\s+")
private val formulaSpace = Regex("[\\s·]")
private val symbols = Regex("[A-Z][a-z]?")
private val formulaSyntax = Regex("""(?:[A-Z][a-z]?|[0-9.()\[\]{}·\s])+""")
private val elementSymbols = (
    "H He Li Be B C N O F Ne Na Mg Al Si P S Cl Ar K Ca Sc Ti V Cr Mn Fe Co Ni Cu Zn Ga Ge As " +
    "Se Br Kr Rb Sr Y Zr Nb Mo Tc Ru Rh Pd Ag Cd In Sn Sb Te I Xe Cs Ba La Ce Pr Nd Pm Sm Eu " +
    "Gd Tb Dy Ho Er Tm Yb Lu Hf Ta W Re Os Ir Pt Au Hg Tl Pb Bi Po At Rn Fr Ra Ac Th Pa U Np Pu " +
    "Am Cm Bk Cf Es Fm Md No Lr Rf Db Sg Bh Hs Mt Ds Rg Cn Nh Fl Mc Lv Ts Og"
).split(" ").associateBy { it.lowercase(Locale.ROOT) }

internal fun normalizeQuery(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
    .lowercase(Locale.ROOT).trim().replace(whitespace, " ")

internal fun displayFormula(raw: String?): String? {
    val source = raw?.trim()?.replace(whitespace, " ")?.takeIf(String::isNotEmpty) ?: return null
    val scripts = "₀₁₂₃₄₅₆₇₈₉"
    val raised = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    val explicitCharge = Regex("\\^(?:\\{([0-9]*)([+-])\\}|([0-9]*)([+-]))")
    val charged = explicitCharge.replace(source) { match ->
        val quantity = match.groups[1]?.value ?: match.groupValues[3]
        val sign = match.groups[2]?.value ?: match.groupValues[4]
        quantity.map { raised[it - '0'] }.joinToString("") + if (sign == "+") "⁺" else "⁻"
    }
    if ('\uFFFD' in source || Regex("\\d\\s*-\\s*\\d").containsMatchIn(source)) return charged
    val quantity = Regex("(?<=[A-Za-z)\\]}])\\d+(?:\\.\\d+)?(?![\\d.])")
    return quantity.replace(charged) { match ->
        // A trailing bare sign can make its preceding number ambiguous.
        if (charged.getOrNull(match.range.last + 1) in listOf('+', '-')) {
            match.value
        } else {
            match.value.map { digit -> if (digit == '.') '.' else scripts[digit - '0'] }.joinToString("")
        }
    }
}

internal class MineralSearch(entries: List<SearchEntry>) {
    private val records = entries.map(::IndexedMineral).sortedWith(
        compareBy<IndexedMineral> { it.name }.thenBy { it.source.mineral.id }
    )
    val alphabetical = records.map { it.source.mineral }
    private val mineralsById = alphabetical.associateBy(MineralSummary::id)

    fun get(id: Long): MineralSummary? = mineralsById[id]

    fun search(input: String): List<MineralMatch> {
        val query = normalizeQuery(input.take(160))
        if (query.isEmpty()) return alphabetical.map { MineralMatch(it) }
        val compactFormula = query.replace(formulaSpace, "")
        val element = elementSymbols[query]
        val matches = records.mapNotNull { record -> record.match(query, compactFormula, element) }
        if (matches.isNotEmpty()) return matches.sortedBy(RankedMatch::rank).map(RankedMatch::match)
        return records.mapNotNull { record ->
            typoDistance(query, record.name)?.let { distance ->
                distance to MineralMatch(record.source.mineral, "Similar mineral name", MatchGroup.Names)
            }
        }.sortedBy { it.first }.map { it.second }
    }
}

private data class RankedMatch(val rank: Int, val match: MineralMatch)

private class IndexedMineral(val source: SearchEntry) {
    val name = normalizeQuery(source.mineral.name)
    private val names = source.aliases.map { it to normalizeQuery(it.name) }
    private val formula = normalizeQuery(source.formula.orEmpty()).replace(formulaSpace, "")
    private val elements = source.formula.orEmpty().let { value ->
        if (!formulaSyntax.matches(value)) emptySet() else symbols.findAll(value).map { it.value }
            .toSet().takeIf { found -> found.all { it.lowercase(Locale.ROOT) in elementSymbols && elementSymbols[it.lowercase(Locale.ROOT)] == it } }
            .orEmpty()
    }
    private val context = listOf(
        "Mineral group" to source.group, "Classification" to source.classification,
        "Crystal system" to source.crystalSystem, "Locality" to source.locality,
        "Description" to source.description
    ).mapNotNull { (label, value) -> value?.let { Triple(label, value, normalizeQuery(value)) } }

    fun match(query: String, compactFormula: String, element: String?): RankedMatch? {
        fun ranked(rank: Int, reason: String, group: MatchGroup = MatchGroup.Related) =
            RankedMatch(rank, MineralMatch(source.mineral, reason, group))

        if (name == query) return ranked(0, "Exact mineral name", MatchGroup.Names)
        if (name.startsWith(query)) return ranked(1, "Mineral name starts with query", MatchGroup.Names)
        val alias = names.firstOrNull { (_, normalized) -> normalized == query }
            ?: names.firstOrNull { (_, normalized) -> normalized.startsWith(query) }
        if (alias != null) {
            val (entry, normalized) = alias
            return ranked(if (normalized == query) 2 else 3, "${entry.displayKind} · ${entry.name}", MatchGroup.Names)
        }
        if (name.contains(query)) return ranked(4, "Mineral name contains query", MatchGroup.Names)
        if (formula == compactFormula && compactFormula.isNotEmpty()) return ranked(5, "Chemical formula")
        if (element != null && element in elements) return ranked(6, "Element in source formula · $element")
        if (compactFormula.length >= 2 && formula.contains(compactFormula)) return ranked(7, "Chemical formula")
        for ((label, original, normalized) in context) {
            if (normalized.contains(query)) return ranked(8, "$label · $original")
        }
        return null
    }
}

private fun typoDistance(query: String, name: String): Int? {
    if (query.length !in 4..24 || query.any { !it.isLetter() }) return null
    val limit = if (query.length < 8) 1 else 2
    var best = limit + 1
    val lengths = (query.length - limit)..minOf(name.length, query.length + limit)
    for (length in lengths) {
        var previous = IntArray(length + 1) { it }
        var beforePrevious = previous
        for (i in query.indices) {
            val current = IntArray(length + 1)
            current[0] = i + 1
            for (j in 0 until length) {
                val replacement = previous[j] + if (query[i] == name[j]) 0 else 1
                current[j + 1] = minOf(replacement, current[j] + 1, previous[j + 1] + 1)
                if (i > 0 && j > 0 && query[i] == name[j - 1] && query[i - 1] == name[j]) {
                    current[j + 1] = minOf(current[j + 1], beforePrevious[j - 1] + 1)
                }
            }
            beforePrevious = previous
            previous = current
        }
        best = minOf(best, previous[length])
    }
    return best.takeIf { it <= limit }
}
