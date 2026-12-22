package com.roshanravan.mineralatlas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.time.Instant

/**
 * Dedicated offline transactional SQLite store (`mineralatlas_professional.db`) for
 * MineralAtlas Production020 Shared Jewelry Record, Cross-Tool Calculations, Opal Lab,
 * Spectroscopy Records, Trade Disclosure Reviews, Appraisal Documentation, and Dealer Workbench.
 *
 * Design guarantees:
 * - Separate database from read-only scientific reference assets (`ScienceRepository` untouched).
 * - `PRAGMA foreign_keys = ON` enforced per connection via `onConfigure`.
 * - Lossless, atomic, idempotent migration from legacy `mineralatlas_exam_workbench/dossiers_v1_json`:
 *   preserves original SharedPreferences intact, removes 100/120 caps, preserves unknown fields
 *   and attachment references, reports missing media, and activates SQLite only after verification.
 * - Confidential notes encrypted at rest via AndroidKeyStore AES-256-GCM (`confidential_vault`).
 * - Excluded from Android cloud backup & device transfer via `allowBackup="false"` and backup XMLs.
 */

internal data class MigrationStatusReport(
    val activeStore: String, // "sqlite_v1" or "legacy_prefs"
    val legacyBatchesImported: Int,
    val migratedRecordCount: Int,
    val missingAttachmentFiles: List<String>,
    val lastError: String? = null,
)

internal data class PersistedOpalAssessment(
    val id: String,
    val itemId: String,
    val componentId: String?,
    val structure: String,
    val construction: String,
    val commercialDesc: String,
    val bodyTone: String,
    val playOfColor: String,
    val transparency: String,
    val pocPattern: String?,
    val matrixPattern: String?,
    val brightnessScale: String,
    val brightnessValue: String?,
    val hydrophane: String,
    val treatment: String,
    val synthesis: String,
    val stability: String,
    val weightMethod: String,
    val evidenceNotes: String,
    val createdAt: String,
)

internal data class PersistedSpectrumRecord(
    val id: String,
    val itemId: String,
    val componentId: String?,
    val modality: String,
    val axis: String,
    val origin: String,
    val pointCount: Int,
    val dataJson: String,
    val sourceLabel: String,
    val createdAt: String,
)

internal data class PersistedDisclosureReview(
    val id: String,
    val itemId: String,
    val descriptionText: String,
    val findingsJson: String,
    val reviewedAt: String,
)

internal data class AppraisalAssignmentRecord(
    val id: String,
    val clientId: String?,
    val clientName: String,
    val purpose: String,
    val intendedUsers: String,
    val scopeOfWork: String,
    val valueDefinition: String,
    val examinationDate: String,
    val effectiveDate: String,
    val limitingConditions: String,
    val createdAt: String,
)

internal data class AppraisalValuationRecord(
    val id: String,
    val assignmentId: String,
    val itemId: String,
    val amountMinor: Long?,
    val currency: String,
    val methodNote: String,
    val enteredBy: String,
    val snapshotJson: String,
    val createdAt: String,
)

internal data class MarketEvidenceRecord(
    val id: String,
    val valuationId: String,
    val sourceType: String,
    val description: String,
    val saleDate: String,
    val amountMinor: Long?,
    val currency: String,
    val adjustments: String,
)

internal data class PartyRecord(val id: String, val name: String)

internal data class OwnershipRecord(
    val id: String,
    val itemId: String,
    val partyId: String,
    val partyName: String,
    val shareBp: Int,
    val effectiveFrom: String,
    val effectiveTo: String?,
)

internal data class CustodyRecord(
    val id: String,
    val itemId: String,
    val partyId: String,
    val partyName: String,
    val eventAt: String,
    val location: String,
    val state: String,
)

internal data class InventoryRecord(
    val itemId: String,
    val itemTitle: String,
    val sku: String?,
    val quantity: Long?,
    val weightMilliCt: Long?,
    val committedQty: Long,
    val committedMilliCt: Long,
)

internal data class TradeRecord(
    val id: String,
    val kind: String, // memo | consignment
    val direction: String, // incoming | outgoing
    val partyId: String,
    val partyName: String,
    val dueDate: String?,
    val status: String, // open | settled | cancelled
    val commissionBp: Int,
    val currency: String,
    val createdAt: String,
    val lines: List<TradeLineRecord>,
    val settlements: List<DealerLedger.SettlementEntry>,
)

internal data class TradeLineRecord(
    val id: String,
    val tradeId: String,
    val itemId: String,
    val itemTitle: String,
    val qty: Long,
    val weightMilliCt: Long?,
    val saleAuthorized: Boolean,
    val agreedMinor: Long?,
    val dispositions: List<DealerLedger.Disposition>,
)

internal data class HistoryEventRecord(
    val id: Long,
    val itemId: String?,
    val at: String,
    val domain: String,
    val action: String,
    val summary: String,
)

internal object ProfessionalRecordStore {
    private const val DB_NAME = "mineralatlas_professional.db"
    private const val DB_VERSION = 4
    private const val SCHEMA_ASSET = "professional/schema_v1.sql"
    private const val SCHEMA_V2_UPGRADE_ASSET = "professional/schema_v2_upgrade.sql"
    private const val SCHEMA_V3_UPGRADE_ASSET = "professional/schema_v3_upgrade.sql"
    private const val SCHEMA_V4_UPGRADE_ASSET = "professional/schema_v4_upgrade.sql"
    private val SQL_DELIMITER_REGEX = Regex("""(?m)^\s*--@@\s*$""")
    private const val LEGACY_PREFS = "mineralatlas_exam_workbench"
    private const val LEGACY_KEY = "dossiers_v1_json"
    private const val MEDIA_DIR = "workbench_media"

    @Volatile
    private var helperInstance: ProfDbHelper? = null

    private val lock = Any()
    private var lastMigrationStatus = MigrationStatusReport(
        activeStore = "legacy_prefs",
        legacyBatchesImported = 0,
        migratedRecordCount = 0,
        missingAttachmentFiles = emptyList(),
    )

    private class ProfDbHelper(private val appContext: Context) :
        SQLiteOpenHelper(appContext, DB_NAME, null, DB_VERSION) {

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.setForeignKeyConstraintsEnabled(true)
        }

        private fun execScript(db: SQLiteDatabase, assetPath: String) {
            val sql = appContext.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            SQL_DELIMITER_REGEX.split(sql)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.lines().all { ln -> ln.trim().isEmpty() || ln.trim().startsWith("--") } }
                .forEach { db.execSQL(it) }
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.beginTransaction()
            try {
                execScript(db, SCHEMA_ASSET)
                execScript(db, SCHEMA_V2_UPGRADE_ASSET)
                execScript(db, SCHEMA_V3_UPGRADE_ASSET)
                execScript(db, SCHEMA_V4_UPGRADE_ASSET)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.beginTransaction()
            try {
                if (oldVersion < 2 && newVersion >= 2) {
                    execScript(db, SCHEMA_V2_UPGRADE_ASSET)
                }
                if (oldVersion < 3 && newVersion >= 3) {
                    execScript(db, SCHEMA_V3_UPGRADE_ASSET)
                }
                if (oldVersion < 4 && newVersion >= 4) {
                    execScript(db, SCHEMA_V4_UPGRADE_ASSET)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    internal fun openWritableDb(context: Context): SQLiteDatabase = db(context)

    private fun db(context: Context): SQLiteDatabase {
        val h = helperInstance ?: synchronized(lock) {
            helperInstance ?: ProfDbHelper(context.applicationContext).also { helperInstance = it }
        }
        val database = h.writableDatabase
        database.setForeignKeyConstraintsEnabled(true)
        return database
    }

    private fun nowIso(): String = Instant.now().toString()

    // =========================================================================
    // Lossless Legacy Migration (019D contract)
    // =========================================================================
    fun ensureMigrated(context: Context): MigrationStatusReport = synchronized(lock) {
        val database = db(context)
        val raw = context.applicationContext
            .getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .getString(LEGACY_KEY, null)

        val mediaDir = File(context.applicationContext.filesDir, MEDIA_DIR)
        if (raw.isNullOrBlank()) {
            setMeta(database, "active_store", "sqlite_v1")
            val count = queryCount(database, "SELECT count(*) FROM item")
            lastMigrationStatus = MigrationStatusReport("sqlite_v1", queryCount(database, "SELECT count(*) FROM legacy_import"), count, emptyList())
            return lastMigrationStatus
        }

        return try {
            val plan = LegacyMigrationPlanner.planFromRawJson(raw) { fname ->
                File(mediaDir, File(fname).name).isFile
            }
            val alreadyImported = database.rawQuery(
                "SELECT 1 FROM legacy_import WHERE source_sha256 = ?",
                arrayOf(plan.sourceSha256),
            ).use { it.moveToFirst() }

            if (!alreadyImported) {
                database.beginTransaction()
                try {
                    val now = nowIso()
                    database.insertOrThrow("legacy_import", null, ContentValues().apply {
                        put("batch_id", plan.batchId)
                        put("source_sha256", plan.sourceSha256)
                        put("raw_json", plan.rawSourceJson)
                        put("record_count", plan.records.size)
                        put("imported_at", now)
                        put("verified", 0)
                    })
                    plan.records.forEach { rec ->
                        database.insertOrThrow("legacy_dossier", null, ContentValues().apply {
                            put("id", rec.id)
                            put("batch_id", plan.batchId)
                            put("ordinal", rec.ordinal)
                            put("raw_json", rec.rawJson)
                        })
                        upsertNormalizedDossierTx(database, rec.dossier, legacyDossierId = rec.id, extraUnknown = rec.unknownFields)
                    }
                    val stagedCount = queryCount(
                        database,
                        "SELECT count(*) FROM legacy_dossier WHERE batch_id = ?",
                        arrayOf(plan.batchId),
                    )
                    require(stagedCount == plan.records.size) {
                        "Staged count mismatch: expected ${plan.records.size}, got $stagedCount"
                    }
                    database.execSQL(
                        "UPDATE legacy_import SET verified = 1 WHERE batch_id = ?",
                        arrayOf(plan.batchId),
                    )
                    insertHistoryTx(
                        database,
                        itemId = null,
                        domain = "migration",
                        action = "legacy_import_verified",
                        summary = "Imported ${plan.records.size} legacy dossiers (missing media: ${plan.attachmentAudit.missingFiles.size})",
                    )
                    setMeta(database, "active_store", "sqlite_v1")
                    setMeta(database, "last_missing_media", plan.attachmentAudit.missingFiles.joinToString("|"))
                    database.setTransactionSuccessful()
                } finally {
                    database.endTransaction()
                }
            } else {
                setMeta(database, "active_store", "sqlite_v1")
            }

            val batches = queryCount(database, "SELECT count(*) FROM legacy_import WHERE verified = 1")
            val total = queryCount(database, "SELECT count(*) FROM item")
            lastMigrationStatus = MigrationStatusReport(
                activeStore = getMeta(database, "active_store") ?: "sqlite_v1",
                legacyBatchesImported = batches,
                migratedRecordCount = total,
                missingAttachmentFiles = plan.attachmentAudit.missingFiles,
                lastError = null,
            )
            lastMigrationStatus
        } catch (t: Throwable) {
            // Do NOT activate sqlite_v1 if migration failed; keep legacy SharedPreferences intact!
            lastMigrationStatus = MigrationStatusReport(
                activeStore = getMeta(database, "active_store") ?: "legacy_prefs",
                legacyBatchesImported = queryCount(database, "SELECT count(*) FROM legacy_import WHERE verified = 1"),
                migratedRecordCount = queryCount(database, "SELECT count(*) FROM item"),
                missingAttachmentFiles = emptyList(),
                lastError = t.message ?: t.javaClass.simpleName,
            )
            lastMigrationStatus
        }
    }

    fun getMigrationStatus(context: Context): MigrationStatusReport {
        ensureMigrated(context)
        return lastMigrationStatus
    }

    fun isSqliteActive(context: Context): Boolean {
        val status = ensureMigrated(context)
        return status.activeStore == "sqlite_v1"
    }

    // =========================================================================
    // Shared Jewelry Record / Examination Dossier CRUD (No 100/120 caps!)
    // =========================================================================
    fun loadAllDossiers(context: Context): List<ExaminationDossier> = synchronized(lock) {
        val status = ensureMigrated(context)
        if (status.activeStore != "sqlite_v1") return emptyList()
        val database = db(context)
        val out = ArrayList<ExaminationDossier>()
        database.rawQuery(
            "SELECT s.dossier_json FROM dossier_snapshot s JOIN item i ON i.id = s.item_id ORDER BY i.updated_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                runCatching { LegacyMigrationPlanner.parseSingleDossier(c.getString(0)) }
                    .getOrNull()?.let { out += it }
            }
        }
        out
    }

    fun saveDossier(context: Context, dossier: ExaminationDossier): List<ExaminationDossier> = synchronized(lock) {
        ensureMigrated(context)
        val nowMs = System.currentTimeMillis()
        val stamped = dossier.copy(
            id = dossier.id.trim().ifBlank { "exam_${nowMs}_${(100..999).random()}" },
            createdEpochMs = if (dossier.createdEpochMs == 0L) nowMs else dossier.createdEpochMs,
            updatedEpochMs = nowMs,
        )
        val database = db(context)
        database.beginTransaction()
        try {
            upsertNormalizedDossierTx(database, stamped, legacyDossierId = null, extraUnknown = emptyMap())
            insertHistoryTx(database, stamped.id, "examination", "save_dossier", "Saved ${stamped.itemTitle.ifBlank { stamped.id }}")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        loadAllDossiers(context)
    }

    fun deleteDossier(context: Context, itemId: String): List<ExaminationDossier> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            // Only remove editable snapshot/metadata if no append-only ledger/trade rows reference it
            val hasLinkedTrades = queryCount(database, "SELECT count(*) FROM trade_line WHERE item_id = ?", arrayOf(itemId)) > 0
            val hasCalcs = queryCount(database, "SELECT count(*) FROM calculation_event WHERE item_id = ?", arrayOf(itemId)) > 0
            if (hasLinkedTrades || hasCalcs) {
                database.delete("dossier_snapshot", "item_id = ?", arrayOf(itemId))
                insertHistoryTx(database, itemId, "examination", "archive_dossier", "Archived dossier snapshot (linked ledger/calculations preserved)")
            } else {
                database.delete("evidence_component", "evidence_id IN (SELECT id FROM evidence WHERE item_id = ?)", arrayOf(itemId))
                database.delete("evidence", "item_id = ?", arrayOf(itemId))
                database.delete("treatment_record", "item_id = ?", arrayOf(itemId))
                database.delete("disclosure_review", "item_id = ?", arrayOf(itemId))
                database.delete("opal_assessment", "item_id = ?", arrayOf(itemId))
                database.delete("spectrum_record", "item_id = ?", arrayOf(itemId))
                database.delete("lab_report", "item_id = ?", arrayOf(itemId))
                database.delete("examination", "item_id = ?", arrayOf(itemId))
                database.delete("attribute", "item_id = ?", arrayOf(itemId))
                database.delete("component", "item_id = ?", arrayOf(itemId))
                database.delete("classification", "item_id = ?", arrayOf(itemId))
                database.delete("dossier_snapshot", "item_id = ?", arrayOf(itemId))
                database.delete("inventory", "item_id = ?", arrayOf(itemId))
                database.delete("ownership", "item_id = ?", arrayOf(itemId))
                database.delete("set_member", "set_id = ? OR member_id = ?", arrayOf(itemId, itemId))
                database.delete("item", "id = ?", arrayOf(itemId))
                insertHistoryTx(database, itemId, "examination", "delete_dossier", "Deleted unlinked dossier $itemId")
            }
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        loadAllDossiers(context)
    }

    fun mergeImportedDossiers(context: Context, rawJson: String): Pair<Int, List<ExaminationDossier>> = synchronized(lock) {
        ensureMigrated(context)
        val plan = LegacyMigrationPlanner.planFromRawJson(rawJson)
        val database = db(context)
        database.beginTransaction()
        try {
            plan.records.forEach { rec ->
                upsertNormalizedDossierTx(database, rec.dossier, legacyDossierId = null, extraUnknown = rec.unknownFields)
            }
            insertHistoryTx(database, null, "examination", "import_json", "Merged ${plan.records.size} dossiers from JSON")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        plan.records.size to loadAllDossiers(context)
    }

    private fun upsertNormalizedDossierTx(
        database: SQLiteDatabase,
        dossier: ExaminationDossier,
        legacyDossierId: String?,
        extraUnknown: Map<String, JValue>,
    ) {
        val now = nowIso()
        val itemKind = when {
            dossier.objectCategory.contains("Loose", ignoreCase = true) -> "loose"
            dossier.objectCategory.contains("Parcel", ignoreCase = true) -> "parcel"
            dossier.objectCategory.contains("Suite", ignoreCase = true) ||
                dossier.objectCategory.contains("Set", ignoreCase = true) -> "set"
            else -> "jewelry"
        }
        val grossG = dossier.metals.sumOf { it.weightGrams.coerceAtLeast(0.0) } +
            dossier.gemstones.sumOf { it.totalWeightCt * 0.2 }

        val existingCreated = database.rawQuery("SELECT created_at FROM item WHERE id = ?", arrayOf(dossier.id))
            .use { if (it.moveToFirst()) it.getString(0) else null }

        if (existingCreated == null) {
            database.insertOrThrow("item", null, ContentValues().apply {
                put("id", dossier.id)
                put("title", dossier.itemTitle.ifBlank { dossier.inventoryRef.ifBlank { "Untitled Examination" } })
                put("kind", itemKind)
                put("gross_g", grossG.coerceAtLeast(0.0))
                if (legacyDossierId != null) put("legacy_dossier_id", legacyDossierId)
                put("created_at", now)
                put("updated_at", now)
            })
        } else {
            database.update("item", ContentValues().apply {
                put("title", dossier.itemTitle.ifBlank { dossier.inventoryRef.ifBlank { "Untitled Examination" } })
                put("kind", itemKind)
                put("gross_g", grossG.coerceAtLeast(0.0))
                put("updated_at", now)
            }, "id = ?", arrayOf(dossier.id))
        }

        val serialized = LegacyMigrationPlanner.serializeDossier(dossier, extraUnknown)
        database.insertWithOnConflict("dossier_snapshot", null, ContentValues().apply {
            put("item_id", dossier.id)
            put("dossier_json", serialized)
            put("updated_at", now)
        }, SQLiteDatabase.CONFLICT_REPLACE)

        database.insertWithOnConflict("classification", null, ContentValues().apply {
            put("item_id", dossier.id)
            put("category", dossier.objectCategory)
            put("period", dossier.construction.candidatePeriod)
        }, SQLiteDatabase.CONFLICT_REPLACE)

        // Upsert components (never delete components referenced by calculation_event or evidence_component)
        dossier.gemstones.forEach { g ->
            val compId = g.id.ifBlank { "${dossier.id}_g_${g.hashCode()}" }
            val wb = when (g.weightBasis) {
                ExamFactBasis.Measured -> "measured"
                ExamFactBasis.Estimated -> "estimated"
                ExamFactBasis.Reported -> "reported"
                else -> "unknown"
            }
            val exists = queryCount(database, "SELECT count(*) FROM component WHERE id = ?", arrayOf(compId)) > 0
            val cv = ContentValues().apply {
                put("id", compId)
                put("item_id", dossier.id)
                put("kind", "gem")
                put("material", g.speciesVariety.ifBlank { "Gemstone" })
                put("count", g.quantity.coerceAtLeast(1))
                put("weight_ct", g.totalWeightCt.coerceAtLeast(0.0))
                put("weight_basis", wb)
            }
            if (exists) database.update("component", cv, "id = ?", arrayOf(compId))
            else database.insertOrThrow("component", null, cv)
        }

        dossier.metals.forEach { m ->
            val compId = m.id.ifBlank { "${dossier.id}_m_${m.hashCode()}" }
            val wb = when (m.weightBasis) {
                ExamFactBasis.Measured -> "measured"
                ExamFactBasis.Estimated -> "estimated"
                ExamFactBasis.Reported -> "reported"
                else -> "unknown"
            }
            val exists = queryCount(database, "SELECT count(*) FROM component WHERE id = ?", arrayOf(compId)) > 0
            val cv = ContentValues().apply {
                put("id", compId)
                put("item_id", dossier.id)
                put("kind", "metal")
                put("material", m.alloyLabel.ifBlank { "Precious Metal" })
                put("count", 1)
                put("weight_ct", (m.weightGrams.coerceAtLeast(0.0) * 5.0))
                put("weight_basis", wb)
                put("hallmark", m.observedPurityStamp)
                put("fineness", m.finenessThousandths.toInt().coerceIn(0, 1000))
            }
            if (exists) database.update("component", cv, "id = ?", arrayOf(compId))
            else database.insertOrThrow("component", null, cv)
        }

        // Record evidence entries for attachments & linked inclusion plots
        dossier.attachments.forEach { a ->
            val evId = "att_${dossier.id}_${a.id}"
            database.insertWithOnConflict("evidence", null, ContentValues().apply {
                put("id", evId)
                put("item_id", dossier.id)
                put("kind", a.kind)
                put("locator", a.filename)
                put("source", a.label)
            }, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    // =========================================================================
    // C03 — Append-Only Cross-Tool Calculation Transfers (Idempotent)
    // =========================================================================
    fun recordCalculationEvent(
        context: Context,
        event: ProfessionalValidation.CalculationTransferEvent,
    ): Boolean = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        // Idempotent replay check: identical ID with identical payload is a safe no-op; conflicting payload throws!
        database.rawQuery(
            "SELECT item_id, component_id, tool, method, basis, inputs_json, units, result_json FROM calculation_event WHERE id = ?",
            arrayOf(event.id),
        ).use { c ->
            if (c.moveToFirst()) {
                val same = c.getString(0) == event.itemId &&
                    (if (c.isNull(1)) null else c.getString(1)) == event.componentId &&
                    c.getString(2) == event.tool &&
                    c.getString(3) == event.method &&
                    c.getString(4) == event.basis &&
                    c.getString(5) == event.inputsJson &&
                    c.getString(6) == event.units &&
                    c.getString(7) == event.resultJson
                require(same) { "Conflicting calculation_event replay for id ${event.id}" }
                return false
            }
        }
        database.beginTransaction()
        try {
            database.insertOrThrow("calculation_event", null, ContentValues().apply {
                put("id", event.id)
                put("item_id", event.itemId)
                if (event.componentId != null) put("component_id", event.componentId)
                put("tool", event.tool)
                put("method", event.method)
                put("basis", event.basis)
                put("inputs_json", event.inputsJson)
                put("units", event.units)
                put("result_json", event.resultJson)
                put("created_at", event.createdAt)
            })
            insertHistoryTx(database, event.itemId, "calculation", "transfer_${event.tool}", "Recorded ${event.tool} (${event.method}, ${event.basis})")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        true
    }

    fun listCalculationEvents(context: Context, itemId: String? = null): List<ProfessionalValidation.CalculationTransferEvent> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val sql = if (itemId == null) {
            "SELECT id, item_id, component_id, tool, method, basis, inputs_json, units, result_json, created_at FROM calculation_event ORDER BY created_at DESC"
        } else {
            "SELECT id, item_id, component_id, tool, method, basis, inputs_json, units, result_json, created_at FROM calculation_event WHERE item_id = ? ORDER BY created_at DESC"
        }
        val args = if (itemId == null) null else arrayOf(itemId)
        val out = ArrayList<ProfessionalValidation.CalculationTransferEvent>()
        database.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out += ProfessionalValidation.CalculationTransferEvent(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    componentId = if (c.isNull(2)) null else c.getString(2),
                    tool = c.getString(3),
                    method = c.getString(4),
                    basis = c.getString(5),
                    inputsJson = c.getString(6),
                    units = c.getString(7),
                    resultJson = c.getString(8),
                    createdAt = c.getString(9),
                )
            }
        }
        out
    }

    // =========================================================================
    // Track A — Opal Lab Assessments (C12 enforced in Kotlin + SQLite trigger)
    // =========================================================================
    fun saveOpalAssessment(context: Context, rec: PersistedOpalAssessment) = synchronized(lock) {
        ensureMigrated(context)
        val conflict = ProfessionalValidation.opalAssessmentConflict(rec.playOfColor, rec.pocPattern, rec.matrixPattern)
        require(conflict == null) { conflict ?: "Opal contradiction" }
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertWithOnConflict("opal_assessment", null, ContentValues().apply {
                put("id", rec.id)
                put("item_id", rec.itemId)
                if (rec.componentId != null) put("component_id", rec.componentId)
                put("structure", rec.structure)
                put("construction", rec.construction)
                put("commercial_desc", rec.commercialDesc)
                put("body_tone", rec.bodyTone)
                put("play_of_color", rec.playOfColor)
                put("transparency", rec.transparency)
                if (rec.pocPattern != null) put("poc_pattern", rec.pocPattern)
                if (rec.matrixPattern != null) put("matrix_pattern", rec.matrixPattern)
                put("brightness_scale", rec.brightnessScale)
                if (rec.brightnessValue != null) put("brightness_value", rec.brightnessValue)
                put("hydrophane", rec.hydrophane)
                put("treatment", rec.treatment)
                put("synthesis", rec.synthesis)
                put("stability", rec.stability)
                put("weight_method", rec.weightMethod)
                put("evidence_notes", rec.evidenceNotes)
                put("created_at", rec.createdAt)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            insertHistoryTx(database, rec.itemId, "opal_lab", "save_assessment", "${rec.structure} / ${rec.commercialDesc} (${rec.bodyTone})")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listOpalAssessments(context: Context, itemId: String? = null): List<PersistedOpalAssessment> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val sql = if (itemId == null) {
            "SELECT id, item_id, component_id, structure, construction, commercial_desc, body_tone, play_of_color, transparency, poc_pattern, matrix_pattern, brightness_scale, brightness_value, hydrophane, treatment, synthesis, stability, weight_method, evidence_notes, created_at FROM opal_assessment ORDER BY created_at DESC"
        } else {
            "SELECT id, item_id, component_id, structure, construction, commercial_desc, body_tone, play_of_color, transparency, poc_pattern, matrix_pattern, brightness_scale, brightness_value, hydrophane, treatment, synthesis, stability, weight_method, evidence_notes, created_at FROM opal_assessment WHERE item_id = ? ORDER BY created_at DESC"
        }
        val out = ArrayList<PersistedOpalAssessment>()
        database.rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += PersistedOpalAssessment(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    componentId = if (c.isNull(2)) null else c.getString(2),
                    structure = c.getString(3),
                    construction = c.getString(4),
                    commercialDesc = c.getString(5),
                    bodyTone = c.getString(6),
                    playOfColor = c.getString(7),
                    transparency = c.getString(8),
                    pocPattern = if (c.isNull(9)) null else c.getString(9),
                    matrixPattern = if (c.isNull(10)) null else c.getString(10),
                    brightnessScale = c.getString(11),
                    brightnessValue = if (c.isNull(12)) null else c.getString(12),
                    hydrophane = c.getString(13),
                    treatment = c.getString(14),
                    synthesis = c.getString(15),
                    stability = c.getString(16),
                    weightMethod = c.getString(17),
                    evidenceNotes = if (c.isNull(18)) "" else c.getString(18),
                    createdAt = c.getString(19),
                )
            }
        }
        out
    }

    // =========================================================================
    // Track B — Spectroscopy Records
    // =========================================================================
    fun saveSpectrumRecord(context: Context, rec: PersistedSpectrumRecord) = synchronized(lock) {
        ensureMigrated(context)
        StrictJson.parse(rec.dataJson) // strict API 26 JSON validation
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertWithOnConflict("spectrum_record", null, ContentValues().apply {
                put("id", rec.id)
                put("item_id", rec.itemId)
                if (rec.componentId != null) put("component_id", rec.componentId)
                put("modality", rec.modality)
                put("axis", rec.axis)
                put("origin", rec.origin)
                put("point_count", rec.pointCount)
                put("data_json", rec.dataJson)
                put("source_label", rec.sourceLabel)
                put("created_at", rec.createdAt)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            insertHistoryTx(database, rec.itemId, "spectroscopy", "attach_spectrum", "${rec.modality} (${rec.origin}, ${rec.pointCount} pts)")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listSpectrumRecords(context: Context, itemId: String? = null): List<PersistedSpectrumRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val sql = if (itemId == null) {
            "SELECT id, item_id, component_id, modality, axis, origin, point_count, data_json, source_label, created_at FROM spectrum_record ORDER BY created_at DESC"
        } else {
            "SELECT id, item_id, component_id, modality, axis, origin, point_count, data_json, source_label, created_at FROM spectrum_record WHERE item_id = ? ORDER BY created_at DESC"
        }
        val out = ArrayList<PersistedSpectrumRecord>()
        database.rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += PersistedSpectrumRecord(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    componentId = if (c.isNull(2)) null else c.getString(2),
                    modality = c.getString(3),
                    axis = c.getString(4),
                    origin = c.getString(5),
                    pointCount = c.getInt(6),
                    dataJson = c.getString(7),
                    sourceLabel = if (c.isNull(8)) "" else c.getString(8),
                    createdAt = c.getString(9),
                )
            }
        }
        out
    }

    // =========================================================================
    // Track C — Trade Disclosure Reviews
    // =========================================================================
    fun saveDisclosureReview(context: Context, rec: PersistedDisclosureReview) = synchronized(lock) {
        ensureMigrated(context)
        StrictJson.parse(rec.findingsJson)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertWithOnConflict("disclosure_review", null, ContentValues().apply {
                put("id", rec.id)
                put("item_id", rec.itemId)
                put("description_text", rec.descriptionText)
                put("findings_json", rec.findingsJson)
                put("reviewed_at", rec.reviewedAt)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            insertHistoryTx(database, rec.itemId, "disclosure", "save_review", "Saved advisory FTC disclosure review")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listDisclosureReviews(context: Context, itemId: String? = null): List<PersistedDisclosureReview> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val sql = if (itemId == null) {
            "SELECT id, item_id, description_text, findings_json, reviewed_at FROM disclosure_review ORDER BY reviewed_at DESC"
        } else {
            "SELECT id, item_id, description_text, findings_json, reviewed_at FROM disclosure_review WHERE item_id = ? ORDER BY reviewed_at DESC"
        }
        val out = ArrayList<PersistedDisclosureReview>()
        database.rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += PersistedDisclosureReview(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    descriptionText = c.getString(2),
                    findingsJson = c.getString(3),
                    reviewedAt = c.getString(4),
                )
            }
        }
        out
    }

    // =========================================================================
    // Track D — Appraisal Assignments, Valuations & Market Evidence
    // =========================================================================
    fun saveAppraisalAssignment(context: Context, rec: AppraisalAssignmentRecord) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            val clientId = rec.clientId?.takeIf { it.isNotBlank() } ?: if (rec.clientName.isNotBlank()) {
                val pid = "party_client_${rec.clientName.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                upsertPartyTx(database, pid, rec.clientName.trim())
                pid
            } else null
            database.insertWithOnConflict("assignment", null, ContentValues().apply {
                put("id", rec.id)
                if (clientId != null) put("client_id", clientId)
                put("purpose", rec.purpose)
                put("intended_users", rec.intendedUsers)
                put("scope_of_work", rec.scopeOfWork)
                put("value_definition", rec.valueDefinition)
                put("examination_date", rec.examinationDate)
                put("effective_date", rec.effectiveDate.ifBlank { nowIso().take(10) })
                put("limiting_conditions", rec.limitingConditions)
                put("created_at", rec.createdAt.ifBlank { nowIso() })
            }, SQLiteDatabase.CONFLICT_REPLACE)
            insertHistoryTx(database, null, "appraisal", "save_assignment", "Saved assignment ${rec.id} (${rec.purpose})")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun saveAppraisalValuation(context: Context, rec: AppraisalValuationRecord) = synchronized(lock) {
        ensureMigrated(context)
        StrictJson.parse(rec.snapshotJson)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertWithOnConflict("valuation", null, ContentValues().apply {
                put("id", rec.id)
                put("assignment_id", rec.assignmentId)
                put("item_id", rec.itemId)
                if (rec.amountMinor != null) put("amount_minor", rec.amountMinor)
                put("currency", rec.currency.take(3).uppercase().ifBlank { "USD" })
                put("method_note", rec.methodNote)
                put("entered_by", rec.enteredBy.ifBlank { "user" })
                put("snapshot_json", rec.snapshotJson)
                put("created_at", rec.createdAt.ifBlank { nowIso() })
            }, SQLiteDatabase.CONFLICT_REPLACE)
            insertHistoryTx(database, rec.itemId, "appraisal", "save_valuation", "User-entered valuation recorded (not auto-generated)")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun saveMarketEvidence(context: Context, rec: MarketEvidenceRecord) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertWithOnConflict("market_evidence", null, ContentValues().apply {
                put("id", rec.id)
                put("valuation_id", rec.valuationId)
                put("source_type", rec.sourceType)
                put("description", rec.description)
                put("sale_date", rec.saleDate)
                if (rec.amountMinor != null) put("amount_minor", rec.amountMinor)
                put("currency", rec.currency.take(3).uppercase().ifBlank { "USD" })
                put("adjustments", rec.adjustments)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listAppraisalAssignments(context: Context): List<AppraisalAssignmentRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val out = ArrayList<AppraisalAssignmentRecord>()
        database.rawQuery(
            """
            SELECT a.id, a.client_id, COALESCE(p.name, ''), COALESCE(a.purpose, ''), COALESCE(a.intended_users, ''),
                   COALESCE(a.scope_of_work, ''), COALESCE(a.value_definition, ''), COALESCE(a.examination_date, ''),
                   a.effective_date, COALESCE(a.limiting_conditions, ''), a.created_at
            FROM assignment a LEFT JOIN party p ON p.id = a.client_id
            ORDER BY a.created_at DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out += AppraisalAssignmentRecord(
                    id = c.getString(0),
                    clientId = if (c.isNull(1)) null else c.getString(1),
                    clientName = c.getString(2),
                    purpose = c.getString(3),
                    intendedUsers = c.getString(4),
                    scopeOfWork = c.getString(5),
                    valueDefinition = c.getString(6),
                    examinationDate = c.getString(7),
                    effectiveDate = c.getString(8),
                    limitingConditions = c.getString(9),
                    createdAt = c.getString(10),
                )
            }
        }
        out
    }

    fun listValuationsForItem(context: Context, itemId: String): List<AppraisalValuationRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val out = ArrayList<AppraisalValuationRecord>()
        database.rawQuery(
            "SELECT id, assignment_id, item_id, amount_minor, COALESCE(currency,'USD'), COALESCE(method_note,''), entered_by, snapshot_json, created_at FROM valuation WHERE item_id = ? ORDER BY created_at DESC",
            arrayOf(itemId),
        ).use { c ->
            while (c.moveToNext()) {
                out += AppraisalValuationRecord(
                    id = c.getString(0),
                    assignmentId = c.getString(1),
                    itemId = c.getString(2),
                    amountMinor = if (c.isNull(3)) null else c.getLong(3),
                    currency = c.getString(4),
                    methodNote = c.getString(5),
                    enteredBy = c.getString(6),
                    snapshotJson = c.getString(7),
                    createdAt = c.getString(8),
                )
            }
        }
        out
    }

    fun listMarketEvidence(context: Context, valuationId: String): List<MarketEvidenceRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val out = ArrayList<MarketEvidenceRecord>()
        database.rawQuery(
            "SELECT id, valuation_id, source_type, COALESCE(description,''), COALESCE(sale_date,''), amount_minor, COALESCE(currency,'USD'), COALESCE(adjustments,'') FROM market_evidence WHERE valuation_id = ?",
            arrayOf(valuationId),
        ).use { c ->
            while (c.moveToNext()) {
                out += MarketEvidenceRecord(
                    id = c.getString(0),
                    valuationId = c.getString(1),
                    sourceType = c.getString(2),
                    description = c.getString(3),
                    saleDate = c.getString(4),
                    amountMinor = if (c.isNull(5)) null else c.getLong(5),
                    currency = c.getString(6),
                    adjustments = c.getString(7),
                )
            }
        }
        out
    }

    // =========================================================================
    // Track F — Dealer Workbench: Parties, Ownership, Custody, Inventory, Trades
    // =========================================================================
    fun upsertParty(context: Context, id: String, name: String): PartyRecord = synchronized(lock) {
        ensureMigrated(context)
        val cleanId = id.trim().ifBlank { "party_${System.currentTimeMillis()}" }
        val cleanName = name.trim().ifBlank { "Unnamed Counterparty" }
        val database = db(context)
        database.beginTransaction()
        try {
            upsertPartyTx(database, cleanId, cleanName)
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        PartyRecord(cleanId, cleanName)
    }

    private fun upsertPartyTx(database: SQLiteDatabase, id: String, name: String) {
        val exists = queryCount(database, "SELECT count(*) FROM party WHERE id = ?", arrayOf(id)) > 0
        if (exists) {
            database.update("party", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id))
        } else {
            database.insertOrThrow("party", null, ContentValues().apply {
                put("id", id)
                put("name", name)
            })
        }
    }

    fun listParties(context: Context): List<PartyRecord> = synchronized(lock) {
        ensureMigrated(context)
        val out = ArrayList<PartyRecord>()
        db(context).rawQuery("SELECT id, name FROM party ORDER BY name ASC", null).use { c ->
            while (c.moveToNext()) out += PartyRecord(c.getString(0), c.getString(1))
        }
        out
    }

    fun recordOwnership(
        context: Context,
        id: String,
        itemId: String,
        partyId: String,
        shareBp: Int,
        effectiveFrom: String,
        effectiveTo: String? = null,
    ) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertOrThrow("ownership", null, ContentValues().apply {
                put("id", id)
                put("item_id", itemId)
                put("party_id", partyId)
                put("share_bp", shareBp)
                put("effective_from", effectiveFrom)
                if (!effectiveTo.isNullOrBlank()) put("effective_to", effectiveTo)
            })
            insertHistoryTx(database, itemId, "ownership", "add_share", "Party $partyId share ${shareBp / 100.0}% from $effectiveFrom")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listOwnership(context: Context, itemId: String? = null): List<OwnershipRecord> = synchronized(lock) {
        ensureMigrated(context)
        val sql = if (itemId == null) {
            "SELECT o.id, o.item_id, o.party_id, p.name, o.share_bp, o.effective_from, o.effective_to FROM ownership o JOIN party p ON p.id = o.party_id ORDER BY o.effective_from DESC"
        } else {
            "SELECT o.id, o.item_id, o.party_id, p.name, o.share_bp, o.effective_from, o.effective_to FROM ownership o JOIN party p ON p.id = o.party_id WHERE o.item_id = ? ORDER BY o.effective_from DESC"
        }
        val out = ArrayList<OwnershipRecord>()
        db(context).rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += OwnershipRecord(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    partyId = c.getString(2),
                    partyName = c.getString(3),
                    shareBp = c.getInt(4),
                    effectiveFrom = c.getString(5),
                    effectiveTo = if (c.isNull(6)) null else c.getString(6),
                )
            }
        }
        out
    }

    fun recordCustody(
        context: Context,
        id: String,
        itemId: String,
        partyId: String,
        location: String,
        state: String,
        eventAt: String = nowIso(),
    ) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertOrThrow("custody", null, ContentValues().apply {
                put("id", id)
                put("item_id", itemId)
                put("party_id", partyId)
                put("event_at", eventAt)
                put("location", location)
                put("state", state)
            })
            insertHistoryTx(database, itemId, "custody", "event_$state", "Custody -> $state at $location")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listCustody(context: Context, itemId: String? = null): List<CustodyRecord> = synchronized(lock) {
        ensureMigrated(context)
        val sql = if (itemId == null) {
            "SELECT c.id, c.item_id, c.party_id, p.name, c.event_at, COALESCE(c.location,''), c.state FROM custody c JOIN party p ON p.id = c.party_id ORDER BY c.event_at DESC"
        } else {
            "SELECT c.id, c.item_id, c.party_id, p.name, c.event_at, COALESCE(c.location,''), c.state FROM custody c JOIN party p ON p.id = c.party_id WHERE c.item_id = ? ORDER BY c.event_at DESC"
        }
        val out = ArrayList<CustodyRecord>()
        db(context).rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += CustodyRecord(
                    id = c.getString(0),
                    itemId = c.getString(1),
                    partyId = c.getString(2),
                    partyName = c.getString(3),
                    eventAt = c.getString(4),
                    location = c.getString(5),
                    state = c.getString(6),
                )
            }
        }
        out
    }

    fun upsertInventory(
        context: Context,
        itemId: String,
        sku: String?,
        quantity: Long?,
        weightMilliCt: Long?,
    ) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            val exists = queryCount(database, "SELECT count(*) FROM inventory WHERE item_id = ?", arrayOf(itemId)) > 0
            val cv = ContentValues().apply {
                put("item_id", itemId)
                if (!sku.isNullOrBlank()) put("sku", sku.trim()) else putNull("sku")
                if (quantity != null) put("quantity", quantity) else putNull("quantity")
                if (weightMilliCt != null) put("weight_mct", weightMilliCt) else putNull("weight_mct")
            }
            if (exists) database.update("inventory", cv, "item_id = ?", arrayOf(itemId))
            else database.insertOrThrow("inventory", null, cv)
            insertHistoryTx(database, itemId, "inventory", "upsert", "SKU=${sku ?: "-"} qty=${quantity ?: "?"} mct=${weightMilliCt ?: "?"}")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listInventory(context: Context): List<InventoryRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val out = ArrayList<InventoryRecord>()
        database.rawQuery(
            """
            SELECT inv.item_id, i.title, inv.sku, inv.quantity, inv.weight_mct,
                   COALESCE((SELECT SUM(l.qty - COALESCE((SELECT SUM(d.qty) FROM disposition d WHERE d.line_id = l.id AND d.kind = 'return'), 0))
                             FROM trade_line l JOIN trade t ON t.id = l.trade_id
                             WHERE l.item_id = inv.item_id AND t.direction = 'outgoing' AND t.status <> 'cancelled'), 0),
                   COALESCE((SELECT SUM(COALESCE(l.weight_mct, 0) - COALESCE((SELECT SUM(COALESCE(d.weight_mct, 0)) FROM disposition d WHERE d.line_id = l.id AND d.kind = 'return'), 0))
                             FROM trade_line l JOIN trade t ON t.id = l.trade_id
                             WHERE l.item_id = inv.item_id AND t.direction = 'outgoing' AND t.status <> 'cancelled'), 0)
            FROM inventory inv JOIN item i ON i.id = inv.item_id
            ORDER BY i.title ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out += InventoryRecord(
                    itemId = c.getString(0),
                    itemTitle = c.getString(1),
                    sku = if (c.isNull(2)) null else c.getString(2),
                    quantity = if (c.isNull(3)) null else c.getLong(3),
                    weightMilliCt = if (c.isNull(4)) null else c.getLong(4),
                    committedQty = c.getLong(5),
                    committedMilliCt = c.getLong(6),
                )
            }
        }
        out
    }

    fun createTradeWithLine(
        context: Context,
        tradeId: String,
        kind: String, // memo | consignment
        direction: String, // incoming | outgoing
        partyId: String,
        dueDate: String?,
        commissionBp: Int,
        currency: String,
        lineId: String,
        itemId: String,
        qty: Long,
        weightMilliCt: Long?,
        saleAuthorized: Boolean,
        agreedMinor: Long?,
    ) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            // C10 guard: for outgoing trades with inventory tracking, enforce known weight & stock check in Kotlin AND SQLite
            if (direction == "outgoing") {
                val inv = listInventory(context).firstOrNull { it.itemId == itemId }
                if (inv != null && inv.quantity != null) {
                    val ok = ProfessionalValidation.canAllocate(
                        stock = ProfessionalValidation.Stock(inv.quantity, inv.weightMilliCt, authorized = true),
                        committed = ProfessionalValidation.Allocation(inv.committedQty, inv.committedMilliCt),
                        request = ProfessionalValidation.Allocation(qty, weightMilliCt),
                    )
                    require(ok) {
                        if (inv.weightMilliCt == null || weightMilliCt == null) {
                            "Unknown parcel weight requires manual reconciliation before outgoing allocation (C10)."
                        } else {
                            "Requested outgoing allocation ($qty pcs / $weightMilliCt mct) exceeds remaining inventory."
                        }
                    }
                }
            }
            val now = nowIso()
            database.insertOrThrow("trade", null, ContentValues().apply {
                put("id", tradeId)
                put("kind", kind)
                put("direction", direction)
                put("party_id", partyId)
                if (!dueDate.isNullOrBlank()) put("due_date", dueDate)
                put("status", "open")
                put("commission_bp", commissionBp.coerceIn(0, 10_000))
                put("currency", currency.take(3).uppercase().ifBlank { "USD" })
                put("created_at", now)
            })
            database.insertOrThrow("trade_line", null, ContentValues().apply {
                put("id", lineId)
                put("trade_id", tradeId)
                put("item_id", itemId)
                put("qty", qty)
                if (weightMilliCt != null) put("weight_mct", weightMilliCt)
                put("sale_authorized", if (saleAuthorized) 1 else 0)
                if (agreedMinor != null) put("agreed_minor", agreedMinor)
            })
            val custodyState = when {
                kind == "memo" && direction == "outgoing" -> "memo_out"
                kind == "memo" && direction == "incoming" -> "memo_in"
                kind == "consignment" && direction == "outgoing" -> "consign_out"
                else -> "consign_in"
            }
            database.insertOrThrow("custody", null, ContentValues().apply {
                put("id", "cust_${tradeId}_${lineId}")
                put("item_id", itemId)
                put("party_id", partyId)
                put("event_at", now)
                put("location", "$direction $kind ($tradeId)")
                put("state", custodyState)
            })
            insertHistoryTx(database, itemId, "dealer_trade", "create_${direction}_$kind", "Trade $tradeId qty=$qty mct=${weightMilliCt ?: "unknown"}")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun recordDisposition(
        context: Context,
        dispositionId: String,
        lineId: String,
        kind: DealerLedger.Kind,
        qty: Long,
        weightMilliCt: Long?,
        salePriceMinor: Long? = null,
    ) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertOrThrow("disposition", null, ContentValues().apply {
                put("id", dispositionId)
                put("line_id", lineId)
                put("kind", if (kind == DealerLedger.Kind.SALE) "sale" else "return")
                put("qty", qty)
                if (weightMilliCt != null) put("weight_mct", weightMilliCt)
                put("occurred_at", nowIso())
                if (salePriceMinor != null) put("sale_price_minor", salePriceMinor)
            })
            insertHistoryTx(database, null, "dealer_trade", "disposition_${kind.name.lowercase()}", "Line $lineId qty=$qty mct=${weightMilliCt ?: "unknown"}")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun recordSettlement(context: Context, entry: DealerLedger.SettlementEntry) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.insertOrThrow("settlement", null, ContentValues().apply {
                put("id", entry.id)
                put("trade_id", entry.tradeId)
                put("kind", entry.kind.dbKey)
                put("amount_minor", entry.amountMinor)
                put("currency", entry.currency)
                put("occurred_at", entry.occurredAt.ifBlank { nowIso() })
                put("note", entry.note)
            })
            insertHistoryTx(database, null, "dealer_settlement", entry.kind.dbKey, "Trade ${entry.tradeId} ${DealerLedger.formatMinor(entry.amountMinor, entry.currency)}")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun settleTrade(context: Context, tradeId: String) = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        database.beginTransaction()
        try {
            database.execSQL("UPDATE trade SET status = 'settled' WHERE id = ?", arrayOf(tradeId))
            insertHistoryTx(database, null, "dealer_trade", "settle_trade", "Settled reconciled trade $tradeId")
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun listTrades(context: Context): List<TradeRecord> = synchronized(lock) {
        ensureMigrated(context)
        val database = db(context)
        val out = ArrayList<TradeRecord>()
        database.rawQuery(
            """
            SELECT t.id, t.kind, t.direction, t.party_id, p.name, t.due_date, t.status,
                   COALESCE(t.commission_bp, 0), COALESCE(t.currency, 'USD'), t.created_at
            FROM trade t JOIN party p ON p.id = t.party_id
            ORDER BY t.created_at DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val tid = c.getString(0)
                val lines = loadTradeLines(database, tid)
                val settlements = loadSettlements(database, tid)
                out += TradeRecord(
                    id = tid,
                    kind = c.getString(1),
                    direction = c.getString(2),
                    partyId = c.getString(3),
                    partyName = c.getString(4),
                    dueDate = if (c.isNull(5)) null else c.getString(5),
                    status = c.getString(6),
                    commissionBp = c.getInt(7),
                    currency = c.getString(8),
                    createdAt = c.getString(9),
                    lines = lines,
                    settlements = settlements,
                )
            }
        }
        out
    }

    private fun loadTradeLines(database: SQLiteDatabase, tradeId: String): List<TradeLineRecord> {
        val out = ArrayList<TradeLineRecord>()
        database.rawQuery(
            """
            SELECT l.id, l.trade_id, l.item_id, i.title, l.qty, l.weight_mct, l.sale_authorized, l.agreed_minor
            FROM trade_line l JOIN item i ON i.id = l.item_id
            WHERE l.trade_id = ?
            """.trimIndent(),
            arrayOf(tradeId),
        ).use { c ->
            while (c.moveToNext()) {
                val lid = c.getString(0)
                val dispositions = ArrayList<DealerLedger.Disposition>()
                database.rawQuery(
                    "SELECT id, kind, qty, COALESCE(weight_mct, 0), sale_price_minor, occurred_at FROM disposition WHERE line_id = ? ORDER BY occurred_at ASC",
                    arrayOf(lid),
                ).use { dc ->
                    while (dc.moveToNext()) {
                        dispositions += DealerLedger.Disposition(
                            id = dc.getString(0),
                            kind = if (dc.getString(1) == "sale") DealerLedger.Kind.SALE else DealerLedger.Kind.RETURN,
                            parcel = DealerLedger.Parcel(dc.getLong(2), dc.getLong(3)),
                            salePriceMinor = if (dc.isNull(4)) null else dc.getLong(4),
                            occurredAt = dc.getString(5),
                        )
                    }
                }
                out += TradeLineRecord(
                    id = lid,
                    tradeId = c.getString(1),
                    itemId = c.getString(2),
                    itemTitle = c.getString(3),
                    qty = c.getLong(4),
                    weightMilliCt = if (c.isNull(5)) null else c.getLong(5),
                    saleAuthorized = c.getInt(6) == 1,
                    agreedMinor = if (c.isNull(7)) null else c.getLong(7),
                    dispositions = dispositions,
                )
            }
        }
        return out
    }

    private fun loadSettlements(database: SQLiteDatabase, tradeId: String): List<DealerLedger.SettlementEntry> {
        val out = ArrayList<DealerLedger.SettlementEntry>()
        database.rawQuery(
            "SELECT id, trade_id, kind, amount_minor, currency, occurred_at, COALESCE(note,'') FROM settlement WHERE trade_id = ? ORDER BY occurred_at ASC",
            arrayOf(tradeId),
        ).use { c ->
            while (c.moveToNext()) {
                val kind = DealerLedger.SettlementKind.entries.firstOrNull { it.dbKey == c.getString(2) }
                    ?: DealerLedger.SettlementKind.PAYMENT
                out += DealerLedger.SettlementEntry(
                    id = c.getString(0),
                    tradeId = c.getString(1),
                    kind = kind,
                    amountMinor = c.getLong(3),
                    currency = c.getString(4),
                    occurredAt = c.getString(5),
                    note = c.getString(6),
                )
            }
        }
        return out
    }

    // =========================================================================
    // Confidential Encrypted Vault (AndroidKeyStore AES-256-GCM)
    // =========================================================================
    fun putEncryptedNote(
        context: Context,
        scopeType: String,
        scopeId: String,
        fieldKey: String,
        plaintext: String,
        cipher: ProfessionalCipher = ProfessionalCrypto.createAndroidKeystoreCipher(),
    ) = synchronized(lock) {
        ensureMigrated(context)
        val envelope = cipher.encrypt(plaintext)
        val database = db(context)
        database.insertWithOnConflict("confidential_vault", null, ContentValues().apply {
            put("id", "${scopeType}_${scopeId}_$fieldKey")
            put("scope_type", scopeType)
            put("scope_id", scopeId)
            put("field_key", fieldKey)
            put("ciphertext_b64", envelope.ciphertextB64)
            put("iv_b64", envelope.ivB64)
            put("key_alias", envelope.keyAlias)
            put("updated_at", nowIso())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getEncryptedNote(
        context: Context,
        scopeType: String,
        scopeId: String,
        fieldKey: String,
        cipher: ProfessionalCipher = ProfessionalCrypto.createAndroidKeystoreCipher(),
    ): String? = synchronized(lock) {
        ensureMigrated(context)
        db(context).rawQuery(
            "SELECT ciphertext_b64, iv_b64, key_alias FROM confidential_vault WHERE scope_type = ? AND scope_id = ? AND field_key = ?",
            arrayOf(scopeType, scopeId, fieldKey),
        ).use { c ->
            if (!c.moveToFirst()) return null
            val env = EncryptedEnvelope(c.getString(0), c.getString(1), c.getString(2))
            runCatching { cipher.decrypt(env) }.getOrNull()
        }
    }

    // =========================================================================
    // History & Metadata Helpers
    // =========================================================================
    fun listHistoryEvents(context: Context, itemId: String? = null, limit: Int = 50): List<HistoryEventRecord> = synchronized(lock) {
        ensureMigrated(context)
        val sql = if (itemId == null) {
            "SELECT id, item_id, at, domain, action, summary FROM history_event ORDER BY id DESC LIMIT $limit"
        } else {
            "SELECT id, item_id, at, domain, action, summary FROM history_event WHERE item_id = ? ORDER BY id DESC LIMIT $limit"
        }
        val out = ArrayList<HistoryEventRecord>()
        db(context).rawQuery(sql, if (itemId == null) null else arrayOf(itemId)).use { c ->
            while (c.moveToNext()) {
                out += HistoryEventRecord(
                    id = c.getLong(0),
                    itemId = if (c.isNull(1)) null else c.getString(1),
                    at = c.getString(2),
                    domain = c.getString(3),
                    action = c.getString(4),
                    summary = c.getString(5),
                )
            }
        }
        out
    }

    private fun insertHistoryTx(database: SQLiteDatabase, itemId: String?, domain: String, action: String, summary: String) {
        database.insertOrThrow("history_event", null, ContentValues().apply {
            if (itemId != null) put("item_id", itemId)
            put("at", nowIso())
            put("domain", domain)
            put("action", action)
            put("summary", summary)
        })
    }

    private fun setMeta(database: SQLiteDatabase, key: String, value: String) {
        database.insertWithOnConflict("meta", null, ContentValues().apply {
            put("key", key)
            put("value", value)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun getMeta(database: SQLiteDatabase, key: String): String? =
        database.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(key)).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    private fun queryCount(database: SQLiteDatabase, sql: String, args: Array<String>? = null): Int =
        database.rawQuery(sql, args).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
}
