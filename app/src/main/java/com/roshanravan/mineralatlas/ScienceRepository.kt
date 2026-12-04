package com.roshanravan.mineralatlas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class MineralSummary(val id: Long, val name: String, val formula: String?, val thumbnailId: String?)

internal class ScienceRepository(private val context: Context) {
    suspend fun browse(query: String): List<MineralSummary>? = withContext(Dispatchers.IO) {
        val path = databasePath() ?: return@withContext null
        val match = prefixQuery(query)
        val select = """SELECT mineral.id, mineral.name, formula_display,
            (SELECT photo.id FROM mineral_photo JOIN photo ON photo.id = photo_id
             WHERE mineral_id = mineral.id AND readable = 1 ORDER BY photo.id LIMIT 1)
            FROM mineral"""
        val sql = if (match == null) select else
            "$select JOIN mineral_search ON mineral_search.docid = mineral.id"
        val filter = if (match == null) "" else "AND mineral_search MATCH ?"
        SQLiteDatabase.openDatabase(path.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("$sql WHERE mineral.name IS NOT NULL $filter ORDER BY mineral.name COLLATE NOCASE, mineral.id LIMIT 100",
                match?.let { arrayOf(it) }).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(MineralSummary(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3)))
                    }
                }
            }
        }
    }

    suspend fun thumbnail(id: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("thumbnails/$id.webp").use { BitmapFactory.decodeStream(it) }
        } catch (_: FileNotFoundException) {
            null
        }
    }

    private suspend fun databasePath(): File? = installLock.withLock {
        val packageRevision = File(context.applicationInfo.sourceDir).lastModified()
        val file = File(context.cacheDir, "science-$packageRevision.sqlite")
        if (file.isFile) return@withLock file
        val asset = try {
            context.assets.open("science.sqlite")
        } catch (_: FileNotFoundException) {
            return@withLock null
        }
        val pending = File.createTempFile("science-", ".tmp", context.cacheDir)
        try {
            asset.use { input -> pending.outputStream().use(input::copyTo) }
            check(pending.renameTo(file)) { "Unable to install the scientific database" }
            context.cacheDir.listFiles()?.filter {
                it != file && it.name.startsWith("science-") && it.extension == "sqlite"
            }?.forEach(File::delete)
            file
        } finally {
            pending.delete()
        }
    }

    private companion object {
        val installLock = Mutex()
    }
}
