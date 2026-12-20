package com.roshanravan.mineralatlas

import android.content.ContentValues
import android.content.Context
import com.roshanravan.mineralatlas.cycle2.*
import java.time.Instant

/**
 * Isolated Android v1.5.0 Integration Candidate — Feature Gate Configuration & SQLite v2 Adapter.
 *
 * Keeps unaccepted scientific tolerances, statutory regulatory thresholds, sanctions/PEP screening,
 * and automated compliance decisions strictly DISABLED until independent review & authorization.
 */
internal object Cycle2FeatureGateConfig {
    const val UNVERIFIED_STATUTORY_THRESHOLDS_ENABLED = false
    const val AUTOMATED_COMPLIANCE_DECISIONS_ENABLED = false
    const val FIXED_SCIENTIFIC_LAB_TOLERANCES_ENABLED = false
    const val SYNTHETIC_CANDIDATE_MODE = true
}

/**
 * Native SQLite v2 persistence adapter bridging `Cycle2RepositoryContracts` onto
 * `ProfessionalRecordStore` (`mineralatlas_professional.db` schema v2) with
 * `PRAGMA foreign_keys = ON`, append-only `operation_receipt`, and `confidential_vault`.
 */
internal object Cycle2SqliteStore {

    fun recordOperationReceipt(context: Context, receipt: OperationReceipt): Boolean {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.rawQuery(
            "SELECT domain, payload_sha256 FROM operation_receipt WHERE operation_id = ?",
            arrayOf(receipt.operationId),
        ).use { c ->
            if (c.moveToFirst()) {
                val same = c.getString(0) == receipt.domain && c.getString(1) == receipt.payloadSha256
                if (!same) throw ConflictingOperationReplayException("Conflicting operation receipt replay: ${receipt.operationId}")
                return false
            }
        }
        db.insertOrThrow("operation_receipt", null, ContentValues().apply {
            put("operation_id", receipt.operationId)
            put("domain", receipt.domain)
            put("payload_sha256", receipt.payloadSha256)
            put("recorded_at", receipt.recordedAtIso)
        })
        return true
    }

    fun vaultRefExists(context: Context, vaultRefKey: String): Boolean {
        val clean = SensitiveFieldGuard.validateVaultRefFormat(vaultRefKey)
        val db = ProfessionalRecordStore.openWritableDb(context)
        return db.rawQuery(
            "SELECT 1 FROM confidential_vault WHERE id = ? OR field_key = ?",
            arrayOf(clean, clean),
        ).use { it.moveToFirst() }
    }

    fun saveCreditProfile(context: Context, profile: CreditProfile) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.beginTransaction()
        try {
            ProfessionalRecordStore.upsertParty(context, profile.partyId, profile.partyLabel)
            db.insertWithOnConflict("credit_profile", null, ContentValues().apply {
                put("party_id", profile.partyId)
                if (profile.creditLimitMinor != null) put("credit_limit_minor", profile.creditLimitMinor) else putNull("credit_limit_minor")
                put("currency", profile.currency.code)
                put("currency_minor_digits", profile.currency.minorDigits)
                if (profile.paymentTermsDays != null) put("payment_terms_days", profile.paymentTermsDays) else putNull("payment_terms_days")
                put("hold_status", profile.holdStatus.name.lowercase())
                put("version", profile.version)
                put("updated_at", Instant.now().toString())
            }, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun persistComparisonSession(context: Context, sessionId: String, result: MultiLabComparisonResult) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.beginTransaction()
        try {
            val paramsJson = StrictJson.stringify(
                StrictJson.obj(
                    "weightDeltaThresholdCt" to (result.parametersUsed.weightDeltaThresholdCt?.let { StrictJson.num(it) } ?: JValue.JNull),
                    "dimensionDeltaThresholdMm" to (result.parametersUsed.dimensionDeltaThresholdMm?.let { StrictJson.num(it) } ?: JValue.JNull),
                    "basis" to StrictJson.str(result.parametersUsed.parameterBasisLabel),
                ),
            )
            val summaryJson = StrictJson.stringify(
                StrictJson.obj(
                    "hasConflict" to StrictJson.bool(result.hasConflictOrParameterExceedance),
                    "disclosureFlag" to StrictJson.bool(result.disclosureReviewFlagged),
                    "fieldCount" to StrictJson.num(result.fieldComparisons.size),
                ),
            )
            db.insertOrThrow("lab_comparison_session", null, ContentValues().apply {
                put("id", sessionId)
                put("item_id", result.itemId)
                if (result.componentId != null) put("component_id", result.componentId)
                put("parameters_json", paramsJson)
                put("discrepancy_summary_json", summaryJson)
                put("created_at", Instant.now().toString())
            })
            result.reportIds.forEach { rid ->
                db.insertOrThrow("lab_comparison_member", null, ContentValues().apply {
                    put("session_id", sessionId)
                    put("report_id", rid)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
