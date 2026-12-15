package com.roshanravan.mineralatlas

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal data class ScientificField(val label: String, val value: String)
internal data class ScientificSection(val title: String, val fields: List<ScientificField>)
internal data class MineralPhoto(val id: String, val width: Int?, val height: Int?, val attribution: String?)
internal data class MineralProfile(
    val mineral: MineralSummary,
    val keyProperties: List<ScientificField>,
    val sections: List<ScientificSection>,
    val aliases: List<MineralName>,
    val photos: List<MineralPhoto>,
    val sourceFormula: String? = null,
    val referenceIds: List<String> = emptyList()
)

internal class ScienceRepository(private val context: Context) {
    val dictionary by lazy { DictionaryStore(context) }
    val foundation by lazy { FoundationCatalog.read(context) }
    val gemPropertyAtlas by lazy { AtlasData.read(context) }

    suspend fun exactMineralId(name: String): Long? = withContext(Dispatchers.IO) {
        withDatabase { exactId(it, name) }
    }

    suspend fun dictionaryProperties(entry: DictionaryEntry): List<ScientificSection> = withContext(Dispatchers.IO) {
        val name = entry.profiles.singleOrNull()?.takeIf { it == entry.title }
        val catalog = name?.let { profile ->
            withDatabase { db ->
                db.rawQuery(
                    """SELECT coalesce(nullif(m.formula_display,''),m.formula_raw), c.system,
                        p.hardness_min,p.hardness_max,p.density_min,p.density_max,p.cleavage,p.luster,
                        o.optical_type,o.optical_sign,o.ri_a_min,o.ri_a_max,o.ri_b_min,o.ri_b_max,o.ri_c_min,o.ri_c_max
                        FROM mineral m LEFT JOIN crystal_class c ON c.id=m.crystal_class_id
                        LEFT JOIN physical p ON p.mineral_id=m.id LEFT JOIN optical o ON o.mineral_id=m.id
                        WHERE m.id=?""", arrayOf(exactId(db, profile)?.toString().orEmpty())
                ).use { row ->
                    if (!row.moveToFirst()) return@use emptyList()
                    val verified = verifiedCrystalClassification(profile)?.label
                    listOfNotNull(
                        field("Chemical formula", row.getString(0)),
                        field(if (verified == "Amorphous") "Structural category" else if (verified != null)
                            "Crystal system" else "Crystal system (historical)", verified ?: row.getString(1)),
                        field("Mohs hardness", sourceRange(row.getString(2), row.getString(3))),
                        field("Density (source units unverified)", sourceRange(row.getString(4), row.getString(5))),
                        field("Cleavage", row.getString(6)), field("Luster", row.getString(7)),
                        field("Optical character", row.getString(8)), field("Optic sign", row.getString(9)),
                        field("Refractive index · source field A", sourceRange(row.getString(10), row.getString(11))),
                        field("Refractive index · source field B", sourceRange(row.getString(12), row.getString(13))),
                        field("Refractive index · source field C", sourceRange(row.getString(14), row.getString(15)))
                    )
                }
            }
        }.orEmpty()
        val atlas = (gemPropertyAtlas as? AtlasData.Ready)?.materials?.singleOrNull { it.name == entry.title }
        val chart = atlas?.let { material ->
            material.numbers.map { (property, value) ->
                val label = if (property == AtlasNumber.RI) "Refractive index · chart value" else property.label
                ScientificField(label, value.display())
            }
        }.orEmpty()
        listOfNotNull(
            catalog.takeIf { it.isNotEmpty() }?.let { ScientificSection("Pocket Minerals · ${entry.title}", it) },
            chart.takeIf { it.isNotEmpty() }?.let {
                ScientificSection("GIA Gem Property Charts A & B (1992) · Chart ${atlas?.chart}", it)
            }
        )
    }

    private fun exactId(db: SQLiteDatabase, name: String): Long? =
        db.rawQuery("SELECT id FROM mineral WHERE name=? COLLATE BINARY LIMIT 2", arrayOf(name)).use { rows ->
            if (!rows.moveToFirst()) null else rows.getLong(0).takeUnless { rows.moveToNext() }
        }

    private val indexLock = Mutex()
    private val rawLock = Mutex()
    private val databaseLock = Mutex()
    private var index: MineralSearch? = null
    private var rawMinerals: Map<Long, JSONObject>? = null
    @Volatile
    private var verifiedAssetPhotoIds: Set<String>? = null
    private val images = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun search(query: String): List<MineralMatch>? = withContext(Dispatchers.IO) {
        val search = indexLock.withLock {
            index ?: withDatabase(::loadIndex)?.also { index = it }
        }
        withContext(Dispatchers.Default) { search?.search(query) }
    }

    /**
     * Returns all minerals from the complete database that have at least one genuine,
     * locally available, readable specimen photograph asset (never placeholders or broken refs).
     */
    suspend fun eligibleFeaturedSpecimens(): List<MineralSummary> = withContext(Dispatchers.IO) {
        val search = indexLock.withLock {
            index ?: withDatabase(::loadIndex)?.also { index = it }
        } ?: return@withContext emptyList()
        val availableIds = availableSpecimenAssetIds()
        if (availableIds.isEmpty()) return@withContext emptyList()
        search.alphabetical.filter { m ->
            val tid = m.thumbnailId
            !tid.isNullOrBlank() && tid in availableIds
        }
    }

    /**
     * Session-stable dynamic Featured Specimens selection: picks a fresh random set of
     * verified-photo minerals once per cold launch and preserves it across tab switches,
     * Discover revisits, and orientation changes.
     */
    suspend fun featuredSpecimensForSession(
        count: Int = FeaturedSpecimensEngine.DEFAULT_FEATURED_COUNT,
    ): List<MineralSummary> = withContext(Dispatchers.IO) {
        FeaturedSpecimensSession.currentSelectionOrNull()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val eligible = eligibleFeaturedSpecimens()
        if (eligible.isEmpty()) return@withContext emptyList()
        FeaturedSpecimensSession.getOrSelectForSession(context, eligible, count)
    }

    private fun availableSpecimenAssetIds(): Set<String> {
        verifiedAssetPhotoIds?.let { return it }
        val ids = buildSet {
            runCatching { context.assets.list("thumbnails").orEmpty() }.getOrDefault(emptyArray()).forEach { name ->
                if (name.endsWith(".webp", ignoreCase = true)) {
                    add(name.substringBeforeLast('.'))
                }
            }
            runCatching { context.assets.list("photos").orEmpty() }.getOrDefault(emptyArray()).forEach { name ->
                if (name.endsWith(".jpg", ignoreCase = true) || name.endsWith(".jpeg", ignoreCase = true)) {
                    add(name.substringBeforeLast('.'))
                }
            }
        }
        verifiedAssetPhotoIds = ids
        return ids
    }

    suspend fun identificationCatalog(): List<IdentificationRecord>? = withContext(Dispatchers.IO) {
        withDatabase { db -> loadAdvancedIdentification(context, loadIdentificationCatalog(db), gemPropertyAtlas) }
    }

    suspend fun profile(id: Long): MineralProfile? = withContext(Dispatchers.IO) {
        withDatabase { db ->
            val normalized = db.rawQuery(
                """SELECT m.name, m.formula_raw, m.group_name, m.name_origin, m.description,
                   m.classification_id, cls.description, c.system, c.point_group, c.space_group,
                   p.hardness_min,p.hardness_max,p.density_min,p.density_max,
                   o.ri_a_min,o.ri_a_max,o.ri_b_min,o.ri_b_max,o.ri_c_min,o.ri_c_max
                   FROM mineral m LEFT JOIN classification cls ON cls.id=m.classification_id
                   LEFT JOIN crystal_class c ON c.id=m.crystal_class_id
                   LEFT JOIN physical p ON p.mineral_id=m.id
                   LEFT JOIN optical o ON o.mineral_id=m.id WHERE m.id=?""",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) (0 until cursor.columnCount).map(cursor::getString) else null
            } ?: return@withDatabase null
            val raw = rawLock.withLock {
                (rawMinerals ?: readRawMinerals(db).also { rawMinerals = it })[id]
            } ?: JSONObject()
            val photoList = db.rawQuery(
                """SELECT p.id, p.width, p.height, p.attribution FROM mineral_photo mp
                   JOIN photo p ON p.id=mp.photo_id WHERE mp.mineral_id=? AND p.readable=1 ORDER BY p.id""",
                arrayOf(id.toString())
            ).use { cursor ->
                cursor.readList {
                    MineralPhoto(getString(0), getInt(1).takeUnless { isNull(1) },
                        getInt(2).takeUnless { isNull(2) }, getString(3))
                }
            }
            val gemology = referenceFields(db,
                "SELECT property,value FROM gemological_property WHERE mineral_id=? ORDER BY property", id)
            val indexFields = listOfNotNull(
                field("Refractive index (RIa)", sourceRange(normalized[14], normalized[15])),
                field("Refractive index (RIb)", sourceRange(normalized[16], normalized[17])),
                field("Refractive index (RIc)", sourceRange(normalized[18], normalized[19]))
            )
            val density = field("Density (source units unverified)", sourceRange(normalized[12], normalized[13]))
            val hardness = field("Mohs hardness", sourceRange(normalized[10], normalized[11]))
            val verifiedCrystal = verifiedCrystalClassification(normalized[0].orEmpty())
            val crystal = field(if (verifiedCrystal?.label == "Amorphous") "Structural category" else "Crystal system",
                verifiedCrystal?.label)
            val legacyCrystal = field("Historical crystal classification (unverified)", normalized[7])
            val birefringence = supplementalBirefringence(normalized[0].orEmpty())
            val keyProperties = listOfNotNull(
                hardness, density, crystal ?: legacyCrystal
            ) + indexFields + gemology.filter { it.label.equals("Birefringence", true) || it.label.equals("Specific gravity", true) }
            val uniaxial = raw.source("OpticalType").equals("Uniaxial", ignoreCase = true)
            val labels = listOf(
                ScientificSection("General information", listOfNotNull(
                    field("Name origin", normalized[3]), field("Description", normalized[4])
                )),
                ScientificSection("Physical properties",
                    listOfNotNull(hardness, density) +
                        raw.fields("Hardness relation" to "HardnessRel", "Luster" to "Luster", "Cleavage" to "Cleavage",
                            "Cleavage count" to "Cleavages", "Tenacity" to "Tenacity", "Streak" to "Streak",
                            "Color" to "Color", "Opacity" to "Opacity", "Fracture" to "Fracture") +
                        listOfNotNull(
                            field("Legacy hardness endpoints", raw.sourceRange("HardnessMin", "HardnessMax")),
                            field("Legacy density endpoints", raw.sourceRange("DensityMin", "DensityMax"))
                        )),
                ScientificSection("Optical properties", indexFields + listOfNotNull(
                    field("Birefringence (sample reference)", birefringence?.let { "${it.display} · ${it.source}" })
                ) +
                    raw.fields("Optical type" to "OpticalType", "Optical sign" to "Sign", "Fluorescence" to "Fluorescence",
                        "Reported 2V angle (field I)" to "AngleI2V", "Reported 2V angle (field II)" to "AngleII2V") +
                    listOfNotNull(
                        field("Index notation", if (uniaxial && indexFields.isNotEmpty())
                            "Uniaxial indices use ω and ε. The source does not verify which field represents each ray." else null),
                        field("Source RIa endpoints", raw.sourceRange("RIa", "RIa2")),
                        field("Source RIb endpoints", raw.sourceRange("RIb", "RIb2")),
                        field("Source RIc endpoints", raw.sourceRange("RIc", "RIc2"))
                    )),
                ScientificSection("Crystallography", listOfNotNull(
                    crystal, legacyCrystal,
                    field("Point group", normalized[8]),
                    field("Space group", raw.source("SpaceGroup") ?: normalized[9])
                ) + raw.fields("Cell edge a" to "ALength", "Cell edge b" to "BLength",
                    "Cell edge c" to "CLength", "Habit" to "Habit", "Twinning" to "Twinning") +
                    listOfNotNull(field("Cell edge units", if (listOf("ALength", "BLength", "CLength").any { raw.source(it) != null })
                        "Units are unverified in the underlying catalog record." else null))),
                ScientificSection("Chemistry and classification", listOfNotNull(
                    field("Chemical formula", displayFormula(normalized[1])),
                    field("Mineral group", normalized[2]),
                    field("Strunz code", normalized[5] ?: raw.source("StrunzID")),
                    field("Classification", normalized[6])
                )),
                ScientificSection("Gemological properties", gemology),
                ScientificSection("Geological occurrence", referenceFields(db,
                    "SELECT 'Occurrence',description FROM occurrence WHERE mineral_id=? ORDER BY id", id)),
                ScientificSection("Localities", raw.fields("Type locality" to "TypeLocal")),
            )
            MineralProfile(
                MineralSummary(id, normalized[0] ?: "Mineral $id", displayFormula(normalized[1]), photoList.firstOrNull()?.id),
                keyProperties, labels, readAliases(db, id)[id].orEmpty(), photoList, normalized[1],
                normalized[0]?.let { name ->
                    foundation.forMineral(name).takeIf { it.isNotEmpty() && exactId(db, name) == id }
                        ?.map { it.id }
                }.orEmpty()
            )
        }
    }

    suspend fun mineralsContaining(symbol: String): List<MineralSummary>? = withContext(Dispatchers.IO) {
        withDatabase { db ->
            db.rawQuery("SELECT id,name,formula_raw FROM mineral WHERE name IS NOT NULL AND formula_raw IS NOT NULL ORDER BY name COLLATE NOCASE,id", null)
                .use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val formula = cursor.getString(2)
                            val parsed = parseFormula(formula) as? FormulaResult.Parsed ?: continue
                            if (symbol in parsed.atoms) add(MineralSummary(cursor.getLong(0), cursor.getString(1), displayFormula(formula), null))
                        }
                    }
                }
        }
    }

    suspend fun thumbnail(id: String): Bitmap? = bitmap("thumbnails/$id.webp")

    suspend fun photograph(id: String): Bitmap? = bitmap("photos/$id.jpg") ?: thumbnail(id)

    suspend fun datasetVersion(): String? = withContext(Dispatchers.IO) {
        withDatabase { db ->
            db.rawQuery("SELECT value FROM metadata WHERE key='database_version'", null).use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }
    }

    private suspend fun bitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        images.get(path) ?: try {
            context.assets.open(path).use { BitmapFactory.decodeStream(it) }?.also { images.put(path, it) }
        } catch (_: FileNotFoundException) {
            null
        }
    }

    private fun loadIndex(db: SQLiteDatabase): MineralSearch {
        val aliases = readAliases(db)
        val records = db.rawQuery(
            """SELECT m.id,m.name,m.formula_raw,m.group_name,m.classification_id,cls.description,c.system,
               (SELECT group_concat(description, ' ') FROM locality WHERE mineral_id=m.id),
               (SELECT p.id FROM photo p JOIN mineral_photo mp ON p.id=mp.photo_id
               WHERE mp.mineral_id=m.id AND p.readable=1 ORDER BY p.id LIMIT 1),m.description
               FROM mineral m LEFT JOIN classification cls ON cls.id=m.classification_id
               LEFT JOIN crystal_class c ON c.id=m.crystal_class_id WHERE m.name IS NOT NULL""", null
        ).use { cursor ->
            cursor.readList {
                val id = getLong(0)
                val formula = getString(2)
                val classification = listOfNotNull(getString(4), getString(5)).joinToString(" ").ifBlank { null }
                SearchEntry(MineralSummary(id, getString(1), displayFormula(formula), getString(8)),
                    aliases[id].orEmpty(), formula, getString(3), classification, verifiedCrystalClassification(getString(1))?.label, getString(7), getString(9))
            }
        }
        return MineralSearch(records)
    }

    private fun readAliases(db: SQLiteDatabase, id: Long? = null): Map<Long, List<MineralName>> {
        val filter = if (id == null) "" else " AND mineral_id=?"
        return db.rawQuery(
            """SELECT mineral_id,id,name,kind,official_name FROM alternate_name
               WHERE mineral_id IS NOT NULL AND name IS NOT NULL $filter ORDER BY name COLLATE NOCASE,id""",
            id?.let { arrayOf(it.toString()) }
        ).use { cursor ->
            cursor.readList { getLong(0) to MineralName(getLong(1), getString(2), getString(3), getString(4)) }
                .groupBy({ it.first }, { it.second })
        }
    }

    private fun readRawMinerals(db: SQLiteDatabase): Map<Long, JSONObject> =
        db.rawQuery("SELECT payload FROM raw_record WHERE source_table='dbo_Minerals'", null).use { cursor ->
            cursor.readList { JSONObject(getString(0)) }.associateBy { it.getLong("MineralID") }
        }

    private fun referenceFields(db: SQLiteDatabase, sql: String, id: Long): List<ScientificField> =
        db.rawQuery(sql, arrayOf(id.toString())).use { cursor ->
            cursor.readList { ScientificField(getString(0), getString(1)) }
        }

    private suspend inline fun <T> withDatabase(read: (SQLiteDatabase) -> T): T? {
        val path = databasePath() ?: return null
        return SQLiteDatabase.openDatabase(path.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use(read)
    }

    private suspend fun databasePath(): File? = databaseLock.withLock {
        val asset = try {
            context.assets.open("science.sqlite")
        } catch (_: FileNotFoundException) {
            return@withLock null
        }
        asset.use { input ->
            val packageFile = File(context.applicationInfo.sourceDir)
            val revision = "${packageFile.path.hashCode()}-${packageFile.lastModified()}"
            val file = File(context.cacheDir, "science-$revision.sqlite")
            if (file.isFile) return@withLock file
            val pending = File.createTempFile("science-", ".tmp", context.cacheDir)
            try {
                pending.outputStream().use(input::copyTo)
                check(pending.renameTo(file)) { "Unable to install the scientific database" }
                context.cacheDir.listFiles()?.filter {
                    it != file && it.name.startsWith("science-") && it.extension == "sqlite"
                }?.forEach(File::delete)
                file
            } finally {
                pending.delete()
            }
        }
    }
}

private inline fun <T> Cursor.readList(read: Cursor.() -> T): List<T> = buildList {
    while (moveToNext()) add(read())
}

private fun field(label: String, value: String?): ScientificField? =
    value?.takeIf(String::isNotBlank)?.let { ScientificField(label, it) }

private fun JSONObject.source(key: String): String? =
    if (isNull(key)) null else optString(key).trim().takeIf(String::isNotEmpty)

private fun JSONObject.fields(vararg labels: Pair<String, String>): List<ScientificField> =
    labels.mapNotNull { (label, key) -> field(label, source(key)) }

internal fun sourceRange(low: String?, high: String?): String? = when {
    low != null && high != null && low == high -> low
    low != null && high != null -> "$low–$high"
    low != null -> "Minimum $low"
    high != null -> "Maximum $high"
    else -> null
}

private fun JSONObject.sourceRange(lower: String, upper: String) =
    sourceRange(source(lower), source(upper))
