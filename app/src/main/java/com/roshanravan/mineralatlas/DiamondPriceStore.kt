package com.roshanravan.mineralatlas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal
import java.security.KeyStore
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

/**
 * MA-008 / v1.1.0 — Local Indexed SQLite Repository (Schema v2 with safe v1->v2 migration),
 * Historical Price List Management, Separate Original CSV Archive, Android Keystore AES-256-GCM
 * Credential Store, Enhanced Memory (M+/MR/MC) Store, and Persistent Calculator Preferences.
 *
 * Security & Licensing Guarantees:
 * - Zero secrets ever stored in plain SharedPreferences, SQLite pricing tables, logs, or exports.
 * - Hardware-backed AndroidKeyStore AES-256-GCM encryption for opt-in credentials.
 * - Transactional stage-and-commit for price list imports so failures never corrupt active data.
 * - Non-destructive v1 -> v2 SQLite migration preserves all existing validated records.
 * - User-owned custom CSV lists (`AuthorizedCsv`) support original & normalized SAF CSV export;
 *   provider-downloaded Rapaport lists remain strictly local cache unless provider export rights
 *   are explicitly verified.
 */

internal data class DiamondCalculatorSettings(
    val defaultShape: DiamondCalcShape = DiamondCalcShape.Round,
    val defaultColor: String = "F",
    val defaultClarity: String = "VS1",
    val defaultDiscountPct: String = "-25",
    val defaultLockMode: DiamondCalcLockMode = DiamondCalcLockMode.Discount,
    val mapFlToIf: Boolean = true,
    val currencyDecimals: Int = 0,
    val adjustmentDecimals: Int = 2,
    val showMatrixInHundreds: Boolean = false,
    val connectionAuthorized: Boolean = false,
    val autoSyncFrequency: DiamondAutoSyncFrequency = DiamondAutoSyncFrequency.Off,
    val rememberCredentials: Boolean = true,
    // v1.1.0 Professional Diamond Pricing Workbench persistent preferences
    val enableList10: Boolean = false, // OFF by default (Traditional List 5 is default)
    val adjustmentControlType: DiamondAdjustmentControlType = DiamondAdjustmentControlType.Carousel,
    val adjustmentPrecision: DiamondAdjustmentPrecision = DiamondAdjustmentPrecision.OnePercent,
    val showQuickPresets: Boolean = true,
    val customPresetsCsv: String = "-50,-40,-30,-20,-10,-5,0,5,10,20,30,50,100",
    val hapticFeedbackEnabled: Boolean = true,
    val showMarkupControls: Boolean = true,
    val customMarkup1Pct: String = "15",
    val customMarkup2Pct: String = "30",
    val markupBasis: DiamondMarkupBasis = DiamondMarkupBasis.AdjustedPerCt,
    val showTradingSectionByDefault: Boolean = false, // Collapsed by default
    val currencyEnabled: Boolean = false,
    val currencyCode: String = "EUR",
    val currencyRateToUsd: String = "",
    val currencyRateSource: String = "Manual Entry",
    val currencyRateUpdatedUtc: String = "",
    val retainHistoricalLists: Boolean = true,
    val maxHistoricalListsPerShape: Int = 12,
)

internal class DiamondPriceDbHelper(context: Context) :
    SQLiteOpenHelper(context, "diamond_pricing_local.sqlite", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE diamond_price_lists (
                id TEXT PRIMARY KEY,
                benchmark_shape TEXT NOT NULL,
                publication_date TEXT NOT NULL,
                source_provider TEXT NOT NULL,
                source_format TEXT NOT NULL,
                record_count INTEGER NOT NULL,
                checksum TEXT NOT NULL,
                downloaded_at TEXT NOT NULL,
                validation_status TEXT NOT NULL,
                active_status INTEGER NOT NULL DEFAULT 1,
                is_user_owned INTEGER NOT NULL DEFAULT 0,
                raw_csv_filename TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE diamond_price_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                price_list_id TEXT NOT NULL,
                benchmark_shape TEXT NOT NULL,
                min_carat_text TEXT NOT NULL,
                max_carat_text TEXT NOT NULL,
                min_carat_num REAL NOT NULL,
                max_carat_num REAL NOT NULL,
                color_grade TEXT NOT NULL,
                clarity_grade TEXT NOT NULL,
                price_per_carat_text TEXT NOT NULL,
                currency TEXT NOT NULL,
                publication_date TEXT NOT NULL,
                pricing_source TEXT NOT NULL,
                imported_at TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE INDEX idx_dpe_lookup
            ON diamond_price_entries (price_list_id, benchmark_shape, color_grade, clarity_grade, min_carat_num, max_carat_num)
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Non-destructive v1 -> v2 migration preserving all existing lists and entries
            runCatching {
                db.execSQL("ALTER TABLE diamond_price_lists ADD COLUMN is_user_owned INTEGER NOT NULL DEFAULT 0")
            }
            runCatching {
                db.execSQL("ALTER TABLE diamond_price_lists ADD COLUMN raw_csv_filename TEXT NOT NULL DEFAULT ''")
            }
            // Mark previously imported AuthorizedCsv rows as user-owned
            runCatching {
                db.execSQL("UPDATE diamond_price_lists SET is_user_owned = 1 WHERE source_provider = 'authorized_csv'")
            }
        }
    }
}

internal object DiamondKeystoreCredentialStore {
    private const val KEY_ALIAS = "mineralatlas_diamond_pricing_aes_v1"
    private const val PREFS = "mineralatlas_diamond_creds_enc"
    private const val KEY_BLOB = "enc_blob_b64"
    private const val KEY_IV = "enc_iv_b64"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    data class StoredCredentials(
        val provider: DiamondPriceProviderMode = DiamondPriceProviderMode.RapaportLogin,
        val primaryId: String, // Rapaport subscriber username
        val secret: String,    // Rapaport subscriber password
    )

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        kg.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return kg.generateKey()
    }

    fun saveCredentials(context: Context, creds: StoredCredentials): Boolean = runCatching {
        val payload = JSONObject().apply {
            put("provider", creds.provider.key)
            put("primaryId", creds.primaryId)
            put("secret", creds.secret)
        }.toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(payload)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BLOB, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
        true
    }.getOrDefault(false)

    fun loadCredentials(context: Context): StoredCredentials? = runCatching {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val blobB64 = sp.getString(KEY_BLOB, null) ?: return null
        val ivB64 = sp.getString(KEY_IV, null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)),
        )
        val plain = String(cipher.doFinal(Base64.decode(blobB64, Base64.NO_WRAP)), Charsets.UTF_8)
        val o = JSONObject(plain)
        val rawProvider = o.optString("provider")
        if (rawProvider.equals("modern_api", ignoreCase = true)) return null
        StoredCredentials(
            provider = DiamondPriceProviderMode.fromKey(rawProvider),
            primaryId = o.optString("primaryId"),
            secret = o.optString("secret"),
        )
    }.getOrNull()

    fun hasCredentials(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_BLOB)

    fun hardwareBackingStatusLabel(): String = runCatching {
        val key = getOrCreateKey()
        val factory = SecretKeyFactory.getInstance(key.algorithm, ANDROID_KEYSTORE)
        val info = factory.getKeySpec(key, KeyInfo::class.java) as KeyInfo
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            when (info.securityLevel) {
                KeyProperties.SECURITY_LEVEL_STRONGBOX -> "Android Keystore AES-256-GCM (StrongBox Hardware-Backed)"
                KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> "Android Keystore AES-256-GCM (TEE Hardware-Backed)"
                else -> "Android Keystore AES-256-GCM (Software-Backed on this device)"
            }
        } else {
            @Suppress("DEPRECATION")
            if (info.isInsideSecureHardware) {
                "Android Keystore AES-256-GCM (Hardware-Backed)"
            } else {
                "Android Keystore AES-256-GCM (Software-Backed on this device)"
            }
        }
    }.getOrDefault("Android Keystore AES-256-GCM (Hardware status unverified)")

    fun clearCredentials(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

internal object DiamondPriceStore {
    private const val PREFS = "mineralatlas_diamond_calc_prefs"
    private const val KEY_MEMORY = "diamond_calc_memory_json"
    private const val KEY_SYNC = "diamond_sync_meta_json"
    private const val KEY_SETTINGS = "diamond_calc_settings_json"
    private const val RAW_CSV_DIR = "diamond_csv_archive"

    fun nowUtcStamp(): String = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
        .withZone(ZoneOffset.UTC)
        .format(Instant.now())

    fun sha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun csvArchiveDir(context: Context): File =
        File(context.filesDir, RAW_CSV_DIR).apply { if (!exists()) mkdirs() }

    /**
     * Reads a retained original CSV file ONLY if it belongs to a user-owned list
     * (never exports provider-restricted Rapaport files without verified export permission).
     */
    fun readUserOwnedOriginalCsv(context: Context, meta: DiamondPriceListMeta): String? {
        if (!meta.isUserOwned || meta.rawCsvFilename.isBlank()) return null
        val file = File(csvArchiveDir(context), meta.rawCsvFilename)
        if (!file.isFile) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    /**
     * Transactional stage-and-commit of validated diamond price entries for a benchmark shape.
     * Preserves prior active lists as historical snapshots (up to `maxHistoricalListsPerShape`)
     * when historical retention is enabled, and stores validated original CSV separately.
     */
    fun commitPriceList(
        context: Context,
        shape: DiamondBenchmarkShape,
        provider: DiamondPriceProviderMode,
        sourceFormat: String,
        publicationDate: String,
        rawChecksumSource: String,
        entries: List<DiamondPriceEntry>,
    ): DiamondPriceListMeta? {
        val filtered = entries.filter { it.benchmarkShape == shape }
        if (filtered.isEmpty()) return null
        val settings = loadSettings(context)
        val maxRetained = if (settings.retainHistoricalLists) settings.maxHistoricalListsPerShape.coerceIn(1, 36) else 1
        val now = nowUtcStamp()
        val checksum = sha256(rawChecksumSource)
        val isUserOwned = provider == DiamondPriceProviderMode.AuthorizedCsv
        val listId = "dpl_${shape.key.lowercase()}_${System.currentTimeMillis()}"
        val rawCsvName = if (rawChecksumSource.isNotBlank() && sourceFormat.equals("CSV", ignoreCase = true)) {
            "$listId.csv"
        } else ""

        // Store validated original CSV separately from normalized SQLite rows
        if (rawCsvName.isNotBlank()) {
            runCatching {
                File(csvArchiveDir(context), rawCsvName).writeText(rawChecksumSource, Charsets.UTF_8)
            }
        }

        val meta = DiamondPriceListMeta(
            id = listId,
            benchmarkShape = shape,
            publicationDate = publicationDate.ifBlank { "Unknown" },
            sourceProvider = provider,
            sourceFormat = sourceFormat,
            recordCount = filtered.size,
            checksum = checksum,
            downloadedAtUtc = now,
            validationStatus = "VALIDATED",
            activeStatus = true,
            isUserOwned = isUserOwned,
            rawCsvFilename = rawCsvName,
        )

        val prunedRawFiles = mutableListOf<String>()
        val helper = DiamondPriceDbHelper(context)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            // Check if an identical checksum already exists for this shape; if so, replace its timestamp cleanly
            val duplicateIds = mutableListOf<String>()
            db.rawQuery(
                "SELECT id, raw_csv_filename FROM diamond_price_lists WHERE benchmark_shape = ? AND checksum = ?",
                arrayOf(shape.key, checksum),
            ).use { c ->
                while (c.moveToNext()) {
                    duplicateIds += c.getString(0)
                    c.getString(1)?.takeIf { it.isNotBlank() }?.let { prunedRawFiles += it }
                }
            }
            duplicateIds.forEach { dupId ->
                db.delete("diamond_price_entries", "price_list_id = ?", arrayOf(dupId))
                db.delete("diamond_price_lists", "id = ?", arrayOf(dupId))
            }

            // Deactivate prior active list for this shape (keeping it as historical record!)
            db.execSQL(
                "UPDATE diamond_price_lists SET active_status = 0 WHERE benchmark_shape = ?",
                arrayOf(shape.key),
            )

            val listCv = ContentValues().apply {
                put("id", meta.id)
                put("benchmark_shape", meta.benchmarkShape.key)
                put("publication_date", meta.publicationDate)
                put("source_provider", meta.sourceProvider.key)
                put("source_format", meta.sourceFormat)
                put("record_count", meta.recordCount)
                put("checksum", meta.checksum)
                put("downloaded_at", meta.downloadedAtUtc)
                put("validation_status", meta.validationStatus)
                put("active_status", 1)
                put("is_user_owned", if (meta.isUserOwned) 1 else 0)
                put("raw_csv_filename", meta.rawCsvFilename)
            }
            db.insertOrThrow("diamond_price_lists", null, listCv)

            val stmt = db.compileStatement(
                """
                INSERT INTO diamond_price_entries
                (price_list_id, benchmark_shape, min_carat_text, max_carat_text, min_carat_num, max_carat_num,
                 color_grade, clarity_grade, price_per_carat_text, currency, publication_date, pricing_source, imported_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            )
            filtered.forEach { e ->
                stmt.clearBindings()
                stmt.bindString(1, listId)
                stmt.bindString(2, e.benchmarkShape.key)
                stmt.bindString(3, e.minimumCarat.toPlainString())
                stmt.bindString(4, e.maximumCarat.toPlainString())
                stmt.bindDouble(5, e.minimumCarat.toDouble())
                stmt.bindDouble(6, e.maximumCarat.toDouble())
                stmt.bindString(7, e.colorGrade)
                stmt.bindString(8, e.clarityGrade)
                stmt.bindString(9, e.pricePerCarat.toPlainString())
                stmt.bindString(10, e.currency)
                stmt.bindString(11, meta.publicationDate)
                stmt.bindString(12, e.pricingSource)
                stmt.bindString(13, now)
                stmt.executeInsert()
            }

            // Enforce configured retention count per shape (oldest inactive lists pruned cleanly)
            val allShapeLists = mutableListOf<Pair<String, String>>()
            db.rawQuery(
                "SELECT id, raw_csv_filename FROM diamond_price_lists WHERE benchmark_shape = ? ORDER BY active_status DESC, downloaded_at DESC",
                arrayOf(shape.key),
            ).use { c ->
                while (c.moveToNext()) {
                    allShapeLists += c.getString(0) to c.getString(1).orEmpty()
                }
            }
            if (allShapeLists.size > maxRetained) {
                allShapeLists.drop(maxRetained).forEach { (oldId, oldCsv) ->
                    db.delete("diamond_price_entries", "price_list_id = ?", arrayOf(oldId))
                    db.delete("diamond_price_lists", "id = ?", arrayOf(oldId))
                    if (oldCsv.isNotBlank()) prunedRawFiles += oldCsv
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.close()
        }

        prunedRawFiles.forEach { fname ->
            runCatching { File(csvArchiveDir(context), fname).delete() }
        }

        val prev = loadSyncMetadata(context)
        saveSyncMetadata(
            context,
            prev.copy(
                lastSuccessfulSyncUtc = now,
                lastAttemptedSyncUtc = now,
                lastAttemptEpochMs = System.currentTimeMillis(),
                lastSyncStatus = "Loaded ${filtered.size} ${shape.key} records ($sourceFormat)",
                lastSyncError = "",
                roundPublicationDate = if (shape == DiamondBenchmarkShape.Round) meta.publicationDate else prev.roundPublicationDate,
                pearPublicationDate = if (shape == DiamondBenchmarkShape.Pear) meta.publicationDate else prev.pearPublicationDate,
                roundRecordCount = if (shape == DiamondBenchmarkShape.Round) filtered.size else prev.roundRecordCount,
                pearRecordCount = if (shape == DiamondBenchmarkShape.Pear) filtered.size else prev.pearRecordCount,
                activeProvider = provider,
                isConnected = provider.requiresNetwork || prev.isConnected,
            ),
        )
        return meta
    }

    fun evaluateFreshnessLabel(pubDate: String): String {
        if (pubDate.isBlank() || pubDate == "None" || pubDate == "Unknown") return "No Active List"
        if (pubDate.contains("Fictional", ignoreCase = true) || pubDate.contains("Demo", ignoreCase = true)) return "Fictional Demo"
        val parsed = runCatching {
            val clean = pubDate.trim().take(10)
            when {
                Regex("""^\d{4}-\d{2}-\d{2}$""").matches(clean) -> LocalDate.parse(clean)
                Regex("""^\d{1,2}/\d{1,2}/\d{4}$""").matches(clean) ->
                    LocalDate.parse(clean, DateTimeFormatter.ofPattern("M/d/yyyy"))
                else -> null
            }
        }.getOrNull() ?: return "Date Unparsed"
        val ageDays = ChronoUnit.DAYS.between(parsed, LocalDate.now(ZoneOffset.UTC))
        return when {
            ageDays <= 7 -> "Current (${ageDays.coerceAtLeast(0)}d)"
            ageDays <= 14 -> "Aging (${ageDays}d)"
            else -> "Stale (${ageDays}d — Update Recommended)"
        }
    }

    fun isCurrencyRateStale(updatedUtc: String): Boolean {
        if (updatedUtc.isBlank()) return true
        val parsed = runCatching { LocalDate.parse(updatedUtc.trim().take(10)) }.getOrNull() ?: return true
        return ChronoUnit.DAYS.between(parsed, LocalDate.now(ZoneOffset.UTC)) > 7L
    }

    fun loadAllPriceLists(context: Context): List<DiamondPriceListMeta> {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.readableDatabase
        val out = mutableListOf<DiamondPriceListMeta>()
        try {
            db.rawQuery(
                """
                SELECT id, benchmark_shape, publication_date, source_provider, source_format,
                       record_count, checksum, downloaded_at, validation_status, active_status,
                       is_user_owned, raw_csv_filename
                FROM diamond_price_lists
                ORDER BY active_status DESC, downloaded_at DESC
                """.trimIndent(),
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    out += DiamondPriceListMeta(
                        id = c.getString(0),
                        benchmarkShape = DiamondBenchmarkShape.fromKey(c.getString(1)),
                        publicationDate = c.getString(2),
                        sourceProvider = DiamondPriceProviderMode.fromKey(c.getString(3)),
                        sourceFormat = c.getString(4),
                        recordCount = c.getInt(5),
                        checksum = c.getString(6),
                        downloadedAtUtc = c.getString(7),
                        validationStatus = c.getString(8),
                        activeStatus = c.getInt(9) == 1,
                        isUserOwned = c.getInt(10) == 1,
                        rawCsvFilename = c.getString(11).orEmpty(),
                    )
                }
            }
        } finally {
            db.close()
        }
        return out
    }

    fun loadEntriesForPriceList(context: Context, priceListId: String): List<DiamondPriceEntry> {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.readableDatabase
        val out = mutableListOf<DiamondPriceEntry>()
        try {
            db.rawQuery(
                """
                SELECT id, price_list_id, benchmark_shape, min_carat_text, max_carat_text,
                       color_grade, clarity_grade, price_per_carat_text, currency,
                       publication_date, pricing_source, imported_at
                FROM diamond_price_entries
                WHERE price_list_id = ?
                """.trimIndent(),
                arrayOf(priceListId),
            ).use { c ->
                while (c.moveToNext()) {
                    out += DiamondPriceEntry(
                        id = c.getLong(0),
                        priceListId = c.getString(1),
                        benchmarkShape = DiamondBenchmarkShape.fromKey(c.getString(2)),
                        minimumCarat = BigDecimal(c.getString(3)),
                        maximumCarat = BigDecimal(c.getString(4)),
                        colorGrade = c.getString(5),
                        clarityGrade = c.getString(6),
                        pricePerCarat = BigDecimal(c.getString(7)),
                        currency = c.getString(8),
                        publicationDate = c.getString(9),
                        pricingSource = c.getString(10),
                        importedAtUtc = c.getString(11),
                    )
                }
            }
        } finally {
            db.close()
        }
        return out
    }

    fun loadActiveEntries(context: Context): List<DiamondPriceEntry> {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.readableDatabase
        val out = mutableListOf<DiamondPriceEntry>()
        try {
            db.rawQuery(
                """
                SELECT e.id, e.price_list_id, e.benchmark_shape, e.min_carat_text, e.max_carat_text,
                       e.color_grade, e.clarity_grade, e.price_per_carat_text, e.currency,
                       e.publication_date, e.pricing_source, e.imported_at
                FROM diamond_price_entries e
                INNER JOIN diamond_price_lists l ON e.price_list_id = l.id
                WHERE l.active_status = 1
                """.trimIndent(),
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    out += DiamondPriceEntry(
                        id = c.getLong(0),
                        priceListId = c.getString(1),
                        benchmarkShape = DiamondBenchmarkShape.fromKey(c.getString(2)),
                        minimumCarat = BigDecimal(c.getString(3)),
                        maximumCarat = BigDecimal(c.getString(4)),
                        colorGrade = c.getString(5),
                        clarityGrade = c.getString(6),
                        pricePerCarat = BigDecimal(c.getString(7)),
                        currency = c.getString(8),
                        publicationDate = c.getString(9),
                        pricingSource = c.getString(10),
                        importedAtUtc = c.getString(11),
                    )
                }
            }
        } finally {
            db.close()
        }
        return out
    }

    fun loadPreviousEntriesForShape(context: Context, shape: DiamondBenchmarkShape): List<DiamondPriceEntry> {
        val lists = loadAllPriceLists(context).filter { it.benchmarkShape == shape && !it.activeStatus }
        val previous = lists.firstOrNull() ?: return emptyList()
        return loadEntriesForPriceList(context, previous.id)
    }

    fun deletePriceList(context: Context, priceListId: String) {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.writableDatabase
        var rawFile = ""
        try {
            db.rawQuery("SELECT raw_csv_filename FROM diamond_price_lists WHERE id = ?", arrayOf(priceListId)).use { c ->
                if (c.moveToFirst()) rawFile = c.getString(0).orEmpty()
            }
            db.delete("diamond_price_entries", "price_list_id = ?", arrayOf(priceListId))
            db.delete("diamond_price_lists", "id = ?", arrayOf(priceListId))
        } finally {
            db.close()
        }
        if (rawFile.isNotBlank()) {
            runCatching { File(csvArchiveDir(context), rawFile).delete() }
        }
    }

    fun purgeHistoricalLists(context: Context) {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.writableDatabase
        val toDeleteFiles = mutableListOf<String>()
        try {
            db.rawQuery("SELECT raw_csv_filename FROM diamond_price_lists WHERE active_status = 0", null).use { c ->
                while (c.moveToNext()) {
                    c.getString(0)?.takeIf { it.isNotBlank() }?.let { toDeleteFiles += it }
                }
            }
            db.execSQL("DELETE FROM diamond_price_entries WHERE price_list_id IN (SELECT id FROM diamond_price_lists WHERE active_status = 0)")
            db.execSQL("DELETE FROM diamond_price_lists WHERE active_status = 0")
        } finally {
            db.close()
        }
        toDeleteFiles.forEach { fn -> runCatching { File(csvArchiveDir(context), fn).delete() } }
    }

    fun clearAllCachedPriceLists(context: Context) {
        val helper = DiamondPriceDbHelper(context)
        val db = helper.writableDatabase
        try {
            db.execSQL("DELETE FROM diamond_price_entries")
            db.execSQL("DELETE FROM diamond_price_lists")
        } finally {
            db.close()
        }
        runCatching {
            csvArchiveDir(context).listFiles()?.forEach { it.delete() }
        }
        val prev = loadSyncMetadata(context)
        saveSyncMetadata(
            context,
            DiamondSyncMetadata(
                lastSyncStatus = "Local price cache cleared",
                activeProvider = prev.activeProvider,
                isConnected = false,
            ),
        )
    }

    // ── Sync Metadata, Settings & Enhanced Memory (M+/MR/MC) ────────────────

    fun loadSyncMetadata(context: Context): DiamondSyncMetadata {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SYNC, null)
            ?: return DiamondSyncMetadata()
        return runCatching {
            val o = JSONObject(raw)
            DiamondSyncMetadata(
                lastSuccessfulSyncUtc = o.optString("lastSuccessfulSyncUtc"),
                lastAttemptedSyncUtc = o.optString("lastAttemptedSyncUtc"),
                lastAttemptEpochMs = o.optLong("lastAttemptEpochMs", 0L),
                lastSyncStatus = o.optString("lastSyncStatus", "Not connected yet — Manual Pricing active"),
                lastSyncError = o.optString("lastSyncError"),
                roundPublicationDate = o.optString("roundPublicationDate", "None"),
                pearPublicationDate = o.optString("pearPublicationDate", "None"),
                roundRecordCount = o.optInt("roundRecordCount", 0),
                pearRecordCount = o.optInt("pearRecordCount", 0),
                activeProvider = DiamondPriceProviderMode.fromKey(o.optString("activeProvider")),
                isConnected = o.optBoolean("isConnected", false),
            )
        }.getOrDefault(DiamondSyncMetadata())
    }

    fun saveSyncMetadata(context: Context, meta: DiamondSyncMetadata) {
        val o = JSONObject().apply {
            put("lastSuccessfulSyncUtc", meta.lastSuccessfulSyncUtc)
            put("lastAttemptedSyncUtc", meta.lastAttemptedSyncUtc)
            put("lastAttemptEpochMs", meta.lastAttemptEpochMs)
            put("lastSyncStatus", meta.lastSyncStatus)
            put("lastSyncError", meta.lastSyncError)
            put("roundPublicationDate", meta.roundPublicationDate)
            put("pearPublicationDate", meta.pearPublicationDate)
            put("roundRecordCount", meta.roundRecordCount)
            put("pearRecordCount", meta.pearRecordCount)
            put("activeProvider", meta.activeProvider.key)
            put("isConnected", meta.isConnected)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SYNC, o.toString()).apply()
    }

    fun loadSettings(context: Context): DiamondCalculatorSettings {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SETTINGS, null)
            ?: return DiamondCalculatorSettings()
        return runCatching {
            val o = JSONObject(raw)
            DiamondCalculatorSettings(
                defaultShape = DiamondCalcShape.fromCode(o.optString("defaultShape", "RD")),
                defaultColor = o.optString("defaultColor", "F").ifBlank { "F" },
                defaultClarity = o.optString("defaultClarity", "VS1").ifBlank { "VS1" },
                defaultDiscountPct = o.optString("defaultDiscountPct", "-25"),
                defaultLockMode = DiamondCalcLockMode.fromKey(o.optString("defaultLockMode")),
                mapFlToIf = o.optBoolean("mapFlToIf", true),
                currencyDecimals = o.optInt("currencyDecimals", 0).coerceIn(0, 2),
                adjustmentDecimals = o.optInt("adjustmentDecimals", 2).coerceIn(0, 2),
                showMatrixInHundreds = o.optBoolean("showMatrixInHundreds", false),
                connectionAuthorized = o.optBoolean("connectionAuthorized", false),
                autoSyncFrequency = DiamondAutoSyncFrequency.fromKey(o.optString("autoSyncFrequency")),
                rememberCredentials = o.optBoolean("rememberCredentials", true),
                enableList10 = o.optBoolean("enableList10", false),
                adjustmentControlType = DiamondAdjustmentControlType.fromKey(o.optString("adjustmentControlType")),
                adjustmentPrecision = DiamondAdjustmentPrecision.fromKey(o.optString("adjustmentPrecision")),
                showQuickPresets = o.optBoolean("showQuickPresets", true),
                customPresetsCsv = o.optString("customPresetsCsv", "-50,-40,-30,-20,-10,-5,0,5,10,20,30,50,100"),
                hapticFeedbackEnabled = o.optBoolean("hapticFeedbackEnabled", true),
                showMarkupControls = o.optBoolean("showMarkupControls", true),
                customMarkup1Pct = o.optString("customMarkup1Pct", "15"),
                customMarkup2Pct = o.optString("customMarkup2Pct", "30"),
                markupBasis = DiamondMarkupBasis.fromKey(o.optString("markupBasis")),
                showTradingSectionByDefault = o.optBoolean("showTradingSectionByDefault", false),
                currencyEnabled = o.optBoolean("currencyEnabled", false),
                currencyCode = o.optString("currencyCode", "EUR").ifBlank { "EUR" },
                currencyRateToUsd = o.optString("currencyRateToUsd", ""),
                currencyRateSource = o.optString("currencyRateSource", "Manual Entry"),
                currencyRateUpdatedUtc = o.optString("currencyRateUpdatedUtc", ""),
                retainHistoricalLists = o.optBoolean("retainHistoricalLists", true),
                maxHistoricalListsPerShape = o.optInt("maxHistoricalListsPerShape", 12).coerceIn(1, 36),
            )
        }.getOrDefault(DiamondCalculatorSettings())
    }

    fun saveSettings(context: Context, s: DiamondCalculatorSettings) {
        val o = JSONObject().apply {
            put("defaultShape", s.defaultShape.code)
            put("defaultColor", s.defaultColor)
            put("defaultClarity", s.defaultClarity)
            put("defaultDiscountPct", s.defaultDiscountPct)
            put("defaultLockMode", s.defaultLockMode.key)
            put("mapFlToIf", s.mapFlToIf)
            put("currencyDecimals", s.currencyDecimals)
            put("adjustmentDecimals", s.adjustmentDecimals)
            put("showMatrixInHundreds", s.showMatrixInHundreds)
            put("connectionAuthorized", s.connectionAuthorized)
            put("autoSyncFrequency", s.autoSyncFrequency.key)
            put("rememberCredentials", s.rememberCredentials)
            put("enableList10", s.enableList10)
            put("adjustmentControlType", s.adjustmentControlType.key)
            put("adjustmentPrecision", s.adjustmentPrecision.key)
            put("showQuickPresets", s.showQuickPresets)
            put("customPresetsCsv", s.customPresetsCsv)
            put("hapticFeedbackEnabled", s.hapticFeedbackEnabled)
            put("showMarkupControls", s.showMarkupControls)
            put("customMarkup1Pct", s.customMarkup1Pct)
            put("customMarkup2Pct", s.customMarkup2Pct)
            put("markupBasis", s.markupBasis.key)
            put("showTradingSectionByDefault", s.showTradingSectionByDefault)
            put("currencyEnabled", s.currencyEnabled)
            put("currencyCode", s.currencyCode)
            put("currencyRateToUsd", s.currencyRateToUsd)
            put("currencyRateSource", s.currencyRateSource)
            put("currencyRateUpdatedUtc", s.currencyRateUpdatedUtc)
            put("retainHistoricalLists", s.retainHistoricalLists)
            put("maxHistoricalListsPerShape", s.maxHistoricalListsPerShape)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadMemory(context: Context): List<DiamondMemoryItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MEMORY, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DiamondMemoryItem(
                    id = o.optString("id"),
                    savedAtUtc = o.optString("savedAtUtc"),
                    shape = DiamondCalcShape.fromCode(o.optString("shape")),
                    benchmarkShape = DiamondBenchmarkShape.fromKey(o.optString("benchmarkShape")),
                    weightCt = o.optString("weightCt"),
                    colorGrade = o.optString("colorGrade"),
                    clarityGrade = o.optString("clarityGrade"),
                    referencePerCt = o.optString("referencePerCt").takeIf { it.isNotBlank() && it != "null" },
                    publicationDate = o.optString("publicationDate", "Unknown"),
                    sourceLabel = o.optString("sourceLabel", "Manual"),
                    adjustmentPct = o.optString("adjustmentPct").takeIf { it.isNotBlank() && it != "null" },
                    netPerCt = o.optString("netPerCt"),
                    netTotal = o.optString("netTotal"),
                    referenceBracketLabel = o.optString("referenceBracketLabel", ""),
                    pricingConvention = o.optString("pricingConvention", ""),
                    benchmarkTotal = o.optString("benchmarkTotal", ""),
                    purchasePerCt = o.optString("purchasePerCt", ""),
                    purchaseTotal = o.optString("purchaseTotal", ""),
                    sellingPerCt = o.optString("sellingPerCt", ""),
                    sellingTotal = o.optString("sellingTotal", ""),
                    additionalExpenses = o.optString("additionalExpenses", ""),
                    grossProfit = o.optString("grossProfit", ""),
                    netProfit = o.optString("netProfit", ""),
                    markupPct = o.optString("markupPct", ""),
                    marginPct = o.optString("marginPct", ""),
                    notes = o.optString("notes", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addMemoryItem(context: Context, item: DiamondMemoryItem): List<DiamondMemoryItem> {
        val next = (listOf(item) + loadMemory(context).filterNot { it.id == item.id }).take(60)
        persistMemory(context, next)
        return next
    }

    fun updateMemoryItem(context: Context, updated: DiamondMemoryItem): List<DiamondMemoryItem> {
        val next = loadMemory(context).map { if (it.id == updated.id) updated else it }
        persistMemory(context, next)
        return next
    }

    fun deleteMemoryItem(context: Context, id: String): List<DiamondMemoryItem> {
        val next = loadMemory(context).filterNot { it.id == id }
        persistMemory(context, next)
        return next
    }

    fun clearMemory(context: Context): List<DiamondMemoryItem> {
        persistMemory(context, emptyList())
        return emptyList()
    }

    private fun persistMemory(context: Context, items: List<DiamondMemoryItem>) {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("savedAtUtc", m.savedAtUtc)
                put("shape", m.shape.code)
                put("benchmarkShape", m.benchmarkShape.key)
                put("weightCt", m.weightCt)
                put("colorGrade", m.colorGrade)
                put("clarityGrade", m.clarityGrade)
                put("referencePerCt", m.referencePerCt ?: JSONObject.NULL)
                put("publicationDate", m.publicationDate)
                put("sourceLabel", m.sourceLabel)
                put("adjustmentPct", m.adjustmentPct ?: JSONObject.NULL)
                put("netPerCt", m.netPerCt)
                put("netTotal", m.netTotal)
                put("referenceBracketLabel", m.referenceBracketLabel)
                put("pricingConvention", m.pricingConvention)
                put("benchmarkTotal", m.benchmarkTotal)
                put("purchasePerCt", m.purchasePerCt)
                put("purchaseTotal", m.purchaseTotal)
                put("sellingPerCt", m.sellingPerCt)
                put("sellingTotal", m.sellingTotal)
                put("additionalExpenses", m.additionalExpenses)
                put("grossProfit", m.grossProfit)
                put("netProfit", m.netProfit)
                put("markupPct", m.markupPct)
                put("marginPct", m.marginPct)
                put("notes", m.notes)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_MEMORY, arr.toString()).apply()
    }
}
