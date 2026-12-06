package com.roshanravan.mineralatlas

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class DictionaryHit(val id: String, val title: String, val category: DictionaryCategory, val status: DictionaryStatus,
    val match: String? = null)
internal data class DictionaryPage(val total: Int, val rows: List<DictionaryHit>)
internal data class DictionaryQuery(val text: String = "", val category: DictionaryCategory? = null,
    val letter: Char? = null, val status: DictionaryStatus? = null, val bookmarks: Set<String>? = null)

private fun dictionaryReferenceName(context: Context): String =
    if (context.assets.list("").orEmpty().contains("dictionary_local_facts.jsonl"))
        "dictionary-reference-local.sqlite"
    else "dictionary-reference-public.sqlite"

internal class DictionaryStore(private val context: Context) :
    SQLiteOpenHelper(context, dictionaryReferenceName(context), null, 9) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE term (id TEXT PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL, status TEXT NOT NULL, initial TEXT NOT NULL, detail TEXT NOT NULL)")
        db.execSQL("CREATE INDEX term_filter ON term(status, initial, id)")
        db.execSQL("CREATE TABLE name (name TEXT NOT NULL, id TEXT NOT NULL, PRIMARY KEY(name,id)) WITHOUT ROWID")
        db.execSQL("CREATE INDEX name_by_id ON name(id, name)")
        db.execSQL("CREATE TABLE category (category TEXT NOT NULL, id TEXT NOT NULL, PRIMARY KEY(category,id)) WITHOUT ROWID")
        db.execSQL("CREATE TABLE profile (name TEXT NOT NULL, id TEXT NOT NULL, PRIMARY KEY(name,id)) WITHOUT ROWID")
        db.execSQL("CREATE VIRTUAL TABLE lookup USING fts4(headword, aliases, related, meaning, tokenize=unicode61, prefix='2,3,4')")
        val reviewed = reviewedDictionaryEntries()
        val elements = context.resources.openRawResource(R.raw.element_reference).bufferedReader().use {
            readElements(it.lineSequence())
        }
        val chemicalTerms = elements.map { element ->
            DictionaryEntry(element.name, "Chemical element with atomic number ${element.number} and symbol ${element.symbol}.",
                DictionaryCategory.Chemistry, abbreviations = listOf(element.symbol),
                source = "https://iupac.org/what-we-do/periodic-table-of-elements/")
        }
        val curated = (reviewed + chemicalTerms + context.resources.openRawResource(R.raw.dictionary_fundamentals)
            .bufferedReader().use { readDictionaryFundamentals(it.lineSequence()).toList() })
            .associateBy { it.id }
            .mapValues { (_, entry) -> entry.enrichPresentation().withReviewedBibliography() }.toMutableMap()
        (dictionaryMaterialForms + dictionaryCoverageEntries).forEach { entry ->
            val prior = curated[entry.id]
            curated[entry.id] = prior?.copy(
                definition = entry.definition, aliases = (prior.aliases + entry.aliases).distinct(),
                related = (prior.related + entry.related).distinct(),
                citations = (prior.citations + entry.citations).distinct()
            ) ?: entry
        }
        val privateInput = try {
            context.assets.open("dictionary_local_facts.jsonl")
        } catch (_: java.io.FileNotFoundException) {
            null
        }
        privateInput?.bufferedReader()?.useLines { lines ->
            lines.forEach { line ->
                val row = JSONObject(line)
                val title = row.getString("title")
                val candidate = curated[dictionaryKey(title)]
                val historicalNames = row.strings("aliases").filterNot { name ->
                    title.equals("Diamond", true) && dictionaryKey(name) in setOf("bort", "carbonado")
                }
                val citation = DictionaryCitation("Pocket Minerals", "Historical mineral catalog", emptyList())
                val facts = row.strings("facts").joinToString(" ")
                if (candidate != null && title in candidate.profiles) {
                    curated[candidate.id] = candidate.copy(
                        historicalNames = historicalNames, indexText = facts,
                        citations = (candidate.citations + citation).distinct()
                    )
                } else {
                    insertEntry(db, DictionaryEntry(title,
                        "", DictionaryCategory.Mineralogy, profiles = listOf(title),
                        citations = listOf(citation), stableId = "mineral-profile-${row.getLong("id")}",
                        historicalNames = historicalNames, indexText = facts))
                }
            }
        }
        curated.values.forEach { insertEntry(db, it) }
    }

    private fun insertEntry(db: SQLiteDatabase, entry: DictionaryEntry) {
        val names = (entry.aliases + entry.abbreviations + listOf(entry.title)).map(::dictionaryKey).distinct()
        val row = db.insertOrThrow("term", null, ContentValues().apply {
            put("id", entry.id); put("title", entry.title); put("category", entry.category.name)
            put("status", entry.status.name); put("initial", dictionaryKey(entry.title).take(1).uppercase())
            put("detail", entry.encode().toString())
        })
        fun relation(table: String, column: String, values: Iterable<String>) {
            for (value in values) db.insertOrThrow(table, null, ContentValues().apply {
                put(column, value); put("id", entry.id)
            })
        }
        relation("name", "name", names)
        relation("category", "category", (entry.additionalCategories + entry.category).map { it.name })
        relation("profile", "name", entry.profiles.map(::dictionaryKey).distinct())
        db.insertOrThrow("lookup", null, ContentValues().apply {
            put("rowid", row); put("headword", dictionaryKey(entry.title)); put("aliases", names.joinToString(" "))
            put("related", (entry.related + entry.historicalNames + entry.profiles).map(::dictionaryKey).joinToString(" "))
            put("meaning", (listOf(entry.definition, entry.indexText) + entry.senses.map { it.definition }).joinToString(" "))
        })
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // This database contains replaceable reference data. Bookmarks use canonical IDs in preferences.
        listOf("lookup", "term", "name", "category", "profile").forEach { db.execSQL("DROP TABLE $it") }
        onCreate(db)
    }

    suspend fun exact(text: String): DictionaryHit? = withContext(Dispatchers.IO) {
        val key = dictionaryKey(text)
        if (key.isEmpty()) return@withContext null
        val db = readableDatabase
        db.rawQuery("SELECT id,title,category,status FROM term WHERE id=?", arrayOf(key)).use {
            if (it.moveToFirst()) return@withContext it.hit()
        }
        db.rawQuery("""SELECT t.id,t.title,t.category,t.status FROM name n JOIN term t ON t.id=n.id WHERE n.name=? ORDER BY (t.title=? COLLATE NOCASE) DESC, t.id LIMIT 2""",
            arrayOf(key, text.trim())).use { c ->
            if (!c.moveToFirst()) null else {
                val first = c.hit()
                first.takeIf { first.title.equals(text.trim(), true) || !c.moveToNext() }
            }
        }
    }

    suspend fun detail(id: String): DictionaryEntry? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT title,category,status,detail FROM term WHERE id=?", arrayOf(id)).use {
            if (it.moveToFirst()) JSONObject(it.getString(3)).entry(it.getString(0), it.getString(1), it.getString(2)) else null
        }
    }

    suspend fun forProfile(name: String): List<DictionaryHit> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("""SELECT t.id,t.title,t.category,t.status FROM profile p JOIN term t ON t.id=p.id
            WHERE p.name=? ORDER BY t.id""", arrayOf(dictionaryKey(name))).use { c ->
            buildList { while (c.moveToNext()) add(c.hit()) }
        }
    }

    suspend fun page(query: DictionaryQuery, offset: Int = 0, size: Int = 60): DictionaryPage = withContext(Dispatchers.IO) {
        require(offset >= 0 && size in 1..100)
        val key = dictionaryKey(query.text.take(160))
        val words = key.split(' ').filter { it.isNotEmpty() }
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        fun where(clause: String, arg: String) { clauses += clause; args += arg }
        if (words.isNotEmpty()) where("lookup MATCH ?", words.joinToString(" ") { "$it*" })
        query.category?.let { where("t.id IN (SELECT id FROM category WHERE category=?)", it.name) }
        query.status?.let { where("t.status=?", it.name) }
        query.letter?.let { where("t.initial=?", it.toString()) }
        query.bookmarks?.let { where("instr(?, '|' || t.id || '|')>0", it.joinToString("|", "|", "|")) }
        // Drive filtered searches from the FTS posting list rather than probing FTS once per status row.
        val from = if (words.isEmpty()) "FROM term t" else "FROM lookup CROSS JOIN term t ON t.rowid=lookup.rowid"
        val filters = clauses.joinToString(" AND ", prefix = if (clauses.isEmpty()) "" else "WHERE ")
        val db = readableDatabase
        val count = db.rawQuery("SELECT count(*) $from $filters", args.toTypedArray()).use { it.moveToFirst(); it.getInt(0) }
        if (count == 0 && words.isNotEmpty()) {
            val exactFilters = clauses.drop(1).joinToString("") { " AND $it" }
            val exact = db.rawQuery("""SELECT t.id,t.title,t.category,t.status FROM term t
                WHERE (t.id=? OR t.id IN (SELECT id FROM name WHERE name=?)) $exactFilters
                ORDER BY (t.id=?) DESC, t.id""", (listOf(key, key) + args.drop(1) + key).toTypedArray()).use { cursor ->
                val total = cursor.count
                val rows = buildList {
                    if (cursor.moveToPosition(offset)) {
                        do { add(cursor.hit()) } while (this.size < size && cursor.moveToNext())
                    }
                }
                DictionaryPage(total, rows)
            }
            if (exact.total > 0) return@withContext exact
        }
        if (count == 0 && words.isNotEmpty() && words.all { it.length >= 3 }) {
            val other = clauses.drop(1).joinToString("") { " AND $it" }
            val parts = words.joinToString(" AND ") { "instr(n.name, ?) > 0" }
            val candidates = """FROM term t WHERE EXISTS (
                SELECT 1 FROM name n WHERE n.id=t.id AND $parts) $other"""
            val values = (words + args.drop(1)).toTypedArray()
            val total = db.rawQuery("SELECT count(*) $candidates", values).use { it.moveToFirst(); it.getInt(0) }
            if (total > 0) {
                val page = db.rawQuery("""SELECT t.id,t.title,t.category,t.status $candidates
                    ORDER BY t.title COLLATE NOCASE,t.id LIMIT ? OFFSET ?""",
                    values + arrayOf(size.toString(), offset.toString())).use { c ->
                    buildList { while (c.moveToNext()) add(c.hit()) }
                }
                return@withContext DictionaryPage(total, page)
            }
        }
        if (count == 0 && words.size == 1 && key.length in 4..45) {
            val prefix = key.take(2)
            val other = clauses.drop(1).joinToString("") { " AND $it" }
            val fuzzy = db.rawQuery("""SELECT t.id,t.title,t.category,t.status,NULL,n.name FROM name n
                JOIN term t ON t.id=n.id WHERE n.name>=? AND n.name<? $other
                ORDER BY t.title COLLATE NOCASE,t.id""",
                (listOf(prefix, "$prefix\uFFFF") + args.drop(1)).toTypedArray()).use { c ->
                buildList {
                    val seen = mutableSetOf<String>()
                    while (c.moveToNext()) {
                        if (oneEditApart(c.getString(5), key) && seen.add(c.getString(0))) {
                            add(c.hit().copy(match = "Similar spelling"))
                        }
                    }
                }
            }
            return@withContext DictionaryPage(fuzzy.size, fuzzy.drop(offset).take(size))
        }
        val rank = if (words.isEmpty()) "NULL" else """CASE
            WHEN lookup.headword=? THEN 0
            WHEN EXISTS(SELECT 1 FROM name WHERE name=? AND id=t.id) THEN 1
            WHEN lookup.headword LIKE ? THEN 2
            WHEN EXISTS(SELECT 1 FROM name WHERE name LIKE ? AND id=t.id) THEN 3
            WHEN lower(lookup.related) LIKE ? THEN 4
            ELSE 5 END"""
        val ranking = if (words.isEmpty()) emptyList() else listOf(key, key, "$key%", "$key%", "%$key%")
        val rows = db.rawQuery("""SELECT t.id,t.title,t.category,t.status,$rank AS relevance $from $filters
            ORDER BY relevance,t.title COLLATE NOCASE,t.id LIMIT ? OFFSET ?""",
            (ranking + args + listOf(size.toString(), offset.toString())).toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(c.hit()) }
        }
        DictionaryPage(count, rows)
    }
}

private fun Cursor.hit() = DictionaryHit(getString(0), getString(1),
    DictionaryCategory.valueOf(getString(2)), DictionaryStatus.valueOf(getString(3)),
    if (columnCount < 5 || isNull(4)) null else when (getInt(4)) {
        0 -> "Exact term"
        1 -> "Alternative name or abbreviation"
        2, 3 -> "Name match"
        4 -> "Related terminology"
        else -> "Definition or property match"
    })

private fun DictionaryCitation.json() = JSONObject().put("author", author).put("edition", edition).put("pages", JSONArray(pages))
private fun JSONObject.citation() = DictionaryCitation(getString("author"), getString("edition"), ints("pages"))
private fun JSONObject.ints(key: String) = getJSONArray(key).let { a -> List(a.length()) { a.getInt(it) } }
private fun JSONObject.strings(key: String) = getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } }
private fun DictionaryEntry.encode() = JSONObject()
    .put("definition", definition).put("aliases", JSONArray(aliases)).put("related", JSONArray(related))
    .put("profiles", JSONArray(profiles)).put("source", source).put("pages", JSONArray(pages))
    .put("pronunciation", pronunciation).put("note", note).put("abbreviations", JSONArray(abbreviations))
    .put("historicalNames", JSONArray(historicalNames))
    .put("citations", JSONArray(citations.map { it.json() }))
    .put("senses", JSONArray(senses.map { JSONObject().put("label", it.label).put("definition", it.definition).put("citation", it.citation?.json()) }))

private fun JSONObject.entry(title: String, category: String, status: String) = DictionaryEntry(
    title, getString("definition"), DictionaryCategory.valueOf(category), strings("aliases"), strings("related"),
    strings("profiles"), DictionaryStatus.valueOf(status), optString("source").ifEmpty { null }, ints("pages"),
    optString("pronunciation").ifEmpty { null }, optString("note").ifEmpty { null }, strings("abbreviations"),
    senses = getJSONArray("senses").let { a -> List(a.length()) {
        val s = a.getJSONObject(it)
        DictionarySense(s.getString("label"), s.getString("definition"), s.optJSONObject("citation")?.citation())
    } }, citations = getJSONArray("citations").let { a -> List(a.length()) { a.getJSONObject(it).citation() } },
    historicalNames = strings("historicalNames")
)
