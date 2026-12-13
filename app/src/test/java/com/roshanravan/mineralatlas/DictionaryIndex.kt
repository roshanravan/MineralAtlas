package com.roshanravan.mineralatlas

internal val gemDictionary by lazy { DictionaryIndex(reviewedDictionaryEntries()) }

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
