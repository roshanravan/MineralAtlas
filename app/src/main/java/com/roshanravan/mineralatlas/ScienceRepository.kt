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
    val photos: List<MineralPhoto>
)

internal class ScienceRepository(private val context: Context) {
    private val indexLock = Mutex()
    private val rawLock = Mutex()
    private val databaseLock = Mutex()
    private var index: MineralSearch? = null
    private var rawMinerals: Map<Long, JSONObject>? = null
    private val images = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun search(query: String): List<MineralMatch>? = withContext(Dispatchers.IO) {
        val search = indexLock.withLock {
            index ?: withDatabase(::loadIndex)?.also { index = it }
        }
        withContext(Dispatchers.Default) { search?.search(query) }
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
            val keyProperties = listOfNotNull(
                field("Mohs hardness", sourceRange(normalized[10], normalized[11])),
                field("Density (legacy)", sourceRange(normalized[12], normalized[13])),
                field("Crystal system", normalized[7]),
                field("Refractive index α", sourceRange(normalized[14], normalized[15])),
                field("Refractive index β", sourceRange(normalized[16], normalized[17])),
                field("Refractive index γ", sourceRange(normalized[18], normalized[19]))
            ) + gemology.filter { it.label.equals("Birefringence", true) || it.label.equals("Specific gravity", true) }
            val labels = listOf(
                ScientificSection("General information", listOfNotNull(
                    field("Name origin", normalized[3]), field("Description", normalized[4])
                )),
                ScientificSection("Physical properties",
                    keyProperties.filter { it.label == "Mohs hardness" || it.label == "Density (legacy)" } +
                        raw.fields("Hardness relation" to "HardnessRel", "Luster" to "Luster", "Cleavage" to "Cleavage",
                            "Cleavage count" to "Cleavages", "Tenacity" to "Tenacity", "Streak" to "Streak",
                            "Color" to "Color", "Opacity" to "Opacity") +
                        listOfNotNull(
                            field("Legacy hardness endpoints", raw.sourceRange("HardnessMin", "HardnessMax")),
                            field("Legacy density endpoints", raw.sourceRange("DensityMin", "DensityMax"))
                        )),
                ScientificSection("Optical properties", keyProperties.filter { it.label.startsWith("Refractive") } +
                    raw.fields("Optical type" to "OpticalType", "Optical sign" to "Sign",
                        "Optic angle I (2V)" to "AngleI2V", "Optic angle II (2V)" to "AngleII2V") +
                    listOfNotNull(
                        field("Legacy index α endpoints", raw.sourceRange("RIa", "RIa2")),
                        field("Legacy index β endpoints", raw.sourceRange("RIb", "RIb2")),
                        field("Legacy index γ endpoints", raw.sourceRange("RIc", "RIc2"))
                    )),
                ScientificSection("Crystallography", listOfNotNull(
                    field("Crystal system", normalized[7]), field("Point group", normalized[8]),
                    field("Space group", raw.source("SpaceGroup") ?: normalized[9])
                ) + raw.fields("Unit cell a" to "ALength", "Unit cell b" to "BLength", "Unit cell c" to "CLength",
                    "Habit" to "Habit", "Twinning" to "Twinning")),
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
                ScientificSection("Scientific references", referenceFields(db,
                    """SELECT 'Reference', citation FROM scientific_reference r JOIN mineral_reference mr
                       ON r.id=mr.reference_id WHERE mr.mineral_id=? ORDER BY r.id""", id))
            )
            MineralProfile(
                MineralSummary(id, normalized[0] ?: "Mineral $id", displayFormula(normalized[1]), photoList.firstOrNull()?.id),
                keyProperties, labels, readAliases(db, id)[id].orEmpty(), photoList
            )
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
                WHERE mp.mineral_id=m.id AND p.readable=1 ORDER BY p.id LIMIT 1)
               FROM mineral m LEFT JOIN classification cls ON cls.id=m.classification_id
               LEFT JOIN crystal_class c ON c.id=m.crystal_class_id WHERE m.name IS NOT NULL""", null
        ).use { cursor ->
            cursor.readList {
                val id = getLong(0)
                val formula = getString(2)
                val classification = listOfNotNull(getString(4), getString(5)).joinToString(" ").ifBlank { null }
                SearchEntry(MineralSummary(id, getString(1), displayFormula(formula), getString(8)),
                    aliases[id].orEmpty(), formula, getString(3), classification, getString(6), getString(7))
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
