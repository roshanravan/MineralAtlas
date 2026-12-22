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

    // ── AML / KYC v2 Persistence (SQLite Additive Schema v4) ────────────────

    fun loadDealerProfile(context: Context): DealerProfileModel {
        val db = ProfessionalRecordStore.openWritableDb(context)
        return db.rawQuery(
            "SELECT company_name, business_address, phone_email, trade_membership, compliance_officer_name, arbitration_clause, updated_at FROM dealer_profile WHERE id = 'primary'",
            null,
        ).use { c ->
            if (!c.moveToFirst()) DealerProfileModel()
            else DealerProfileModel(
                companyName = c.getString(0),
                businessAddress = c.getString(1),
                phoneEmail = c.getString(2),
                tradeMembership = c.getString(3),
                complianceOfficerName = c.getString(4),
                arbitrationClause = c.getString(5),
                updatedAtIso = c.getString(6),
            )
        }
    }

    fun saveDealerProfile(context: Context, profile: DealerProfileModel) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val now = Instant.now().toString()
        db.insertWithOnConflict("dealer_profile", null, ContentValues().apply {
            put("id", "primary")
            put("company_name", profile.companyName.trim())
            put("business_address", profile.businessAddress.trim())
            put("phone_email", profile.phoneEmail.trim())
            put("trade_membership", profile.tradeMembership.trim())
            put("compliance_officer_name", profile.complianceOfficerName.trim())
            put("arbitration_clause", profile.arbitrationClause.trim())
            put("updated_at", now)
        }, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadRollingWindowConfig(context: Context, currencyCode: String): RollingWindowSpec {
        val db = ProfessionalRecordStore.openWritableDb(context)
        return db.rawQuery(
            "SELECT enabled, window_days, threshold_minor FROM aml_rolling_window_config WHERE currency = ?",
            arrayOf(currencyCode.uppercase()),
        ).use { c ->
            if (!c.moveToFirst()) RollingWindowSpec(enabled = false)
            else {
                val en = c.getInt(0) == 1
                val days = if (c.isNull(1)) null else c.getInt(1)
                val thr = if (c.isNull(2)) null else c.getLong(2)
                if (en && days != null && thr != null && days in 1..3650 && thr > 0L) {
                    RollingWindowSpec(enabled = true, windowDays = days, cumulativeThresholdMinor = thr)
                } else {
                    RollingWindowSpec(enabled = false, windowDays = days, cumulativeThresholdMinor = thr)
                }
            }
        }
    }

    fun saveRollingWindowConfig(context: Context, currencyCode: String, spec: RollingWindowSpec) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.insertWithOnConflict("aml_rolling_window_config", null, ContentValues().apply {
            put("currency", currencyCode.uppercase())
            put("enabled", if (spec.enabled) 1 else 0)
            if (spec.windowDays != null) put("window_days", spec.windowDays) else putNull("window_days")
            if (spec.cumulativeThresholdMinor != null) put("threshold_minor", spec.cumulativeThresholdMinor) else putNull("threshold_minor")
            put("updated_at", Instant.now().toString())
        }, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun serializeLegs(legs: List<PaymentTenderLeg>): String = StrictJson.stringify(
        StrictJson.arr(
            legs.map { leg ->
                StrictJson.obj(
                    "rail" to StrictJson.str(leg.rail.name),
                    "amountMinor" to StrictJson.num(leg.amountMinor),
                    "userRailThresholdMinor" to (leg.userRailThresholdMinor?.let { StrictJson.num(it) } ?: JValue.JNull),
                )
            }
        )
    )

    private fun parseLegs(json: String): List<PaymentTenderLeg> = runCatching {
        val arr = StrictJson.parse(json).asArray() ?: return emptyList()
        arr.items.mapNotNull { el ->
            val o = el.asObject() ?: return@mapNotNull null
            val rail = PaymentRail.entries.firstOrNull { it.name == o.fields["rail"]?.asString() } ?: return@mapNotNull null
            val amt = o.fields["amountMinor"]?.asLong() ?: return@mapNotNull null
            val thr = o.fields["userRailThresholdMinor"]?.asLong()
            PaymentTenderLeg(rail = rail, amountMinor = amt, userRailThresholdMinor = thr)
        }
    }.getOrDefault(emptyList())

    private fun serializeChecklist(items: List<AmlScenarioChecklistItem>): String = StrictJson.stringify(
        StrictJson.arr(
            items.map { item ->
                StrictJson.obj(
                    "code" to StrictJson.str(item.code.name),
                    "required" to StrictJson.bool(item.required),
                    "state" to StrictJson.str(item.state.name),
                    "vaultRef" to (item.vaultRef?.let { StrictJson.str(it) } ?: JValue.JNull),
                    "expiresOnIso" to (item.expiresOnIso?.let { StrictJson.str(it) } ?: JValue.JNull),
                    "waiverReasonCode" to (item.waiverReasonCode?.let { StrictJson.str(it) } ?: JValue.JNull),
                )
            }
        )
    )

    private fun parseChecklist(json: String): List<AmlScenarioChecklistItem> = runCatching {
        val arr = StrictJson.parse(json).asArray() ?: return emptyList()
        arr.items.mapNotNull { el ->
            val o = el.asObject() ?: return@mapNotNull null
            val code = KycItemCode.entries.firstOrNull { it.name == o.fields["code"]?.asString() } ?: return@mapNotNull null
            val req = o.fields["required"]?.asBool() ?: true
            val state = AmlDocItemState.entries.firstOrNull { it.name == o.fields["state"]?.asString() } ?: AmlDocItemState.MISSING
            val vr = o.fields["vaultRef"]?.asString()
            val exp = o.fields["expiresOnIso"]?.asString()
            val wrc = o.fields["waiverReasonCode"]?.asString()
            AmlScenarioChecklistItem(code, req, state, vr, exp, wrc)
        }
    }.getOrDefault(emptyList())

    fun saveImmutableComplianceSnapshot(
        context: Context,
        session: AuthenticatedSession,
        snapshot: AmlComplianceSnapshot,
    ) {
        session.requireValid(SessionScope.KYC_WRITE)
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.insertOrThrow("aml_compliance_snapshot", null, ContentValues().apply {
            put("id", snapshot.id)
            put("party_code_ref", snapshot.partyCodeRef)
            put("jurisdiction_code", snapshot.jurisdictionCode)
            put("transaction_profile", snapshot.transactionProfile.name)
            put("currency", snapshot.currency.code)
            put("currency_minor_digits", snapshot.currency.minorDigits)
            put("total_amount_minor", snapshot.totalAmountMinor)
            if (snapshot.userOverallThresholdMinor != null) put("user_threshold_minor", snapshot.userOverallThresholdMinor) else putNull("user_threshold_minor")
            if (snapshot.rollingWindowDays != null) put("rolling_window_days", snapshot.rollingWindowDays) else putNull("rolling_window_days")
            if (snapshot.rollingCumulativeMinor != null) put("rolling_total_minor", snapshot.rollingCumulativeMinor) else putNull("rolling_total_minor")
            put("rails_json", serializeLegs(snapshot.tenderLegs))
            put("checklist_json", serializeChecklist(snapshot.checklistItems))
            put("advisory_codes_json", StrictJson.stringify(StrictJson.arr(snapshot.advisoryCodes.map { StrictJson.str(it.name) })))
            put("vault_refs_json", StrictJson.stringify(StrictJson.arr(snapshot.vaultRefs.map { StrictJson.str(it) })))
            put("dossier_status", snapshot.dossierStatus.name)
            put("session_id", snapshot.sessionId)
            put("recorded_at_utc", snapshot.recordedAtUtc)
        })
    }

    fun listComplianceSnapshots(
        context: Context,
        partyCodeRef: String? = null,
    ): List<AmlComplianceSnapshot> {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val sql = if (partyCodeRef.isNullOrBlank()) {
            "SELECT id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits, total_amount_minor, user_threshold_minor, rolling_window_days, rolling_total_minor, rails_json, checklist_json, advisory_codes_json, vault_refs_json, dossier_status, session_id, recorded_at_utc FROM aml_compliance_snapshot ORDER BY recorded_at_utc DESC"
        } else {
            "SELECT id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits, total_amount_minor, user_threshold_minor, rolling_window_days, rolling_total_minor, rails_json, checklist_json, advisory_codes_json, vault_refs_json, dossier_status, session_id, recorded_at_utc FROM aml_compliance_snapshot WHERE party_code_ref = ? ORDER BY recorded_at_utc DESC"
        }
        val args = if (partyCodeRef.isNullOrBlank()) null else arrayOf(partyCodeRef.trim().uppercase())
        val out = ArrayList<AmlComplianceSnapshot>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val prof = AmlTransactionProfile.entries.firstOrNull { it.name == c.getString(3) } ?: AmlTransactionProfile.B2B_DOMESTIC
                val advCodes = runCatching {
                    StrictJson.parse(c.getString(12)).asArray()?.items?.mapNotNull { el ->
                        AmlAdvisoryCode.entries.firstOrNull { it.name == el.asString() }
                    }.orEmpty()
                }.getOrDefault(emptyList())
                val vRefs = runCatching {
                    StrictJson.parse(c.getString(13)).asArray()?.items?.mapNotNull { it.asString() }.orEmpty()
                }.getOrDefault(emptyList())
                val status = KycDossierStatus.entries.firstOrNull { it.name == c.getString(14) } ?: KycDossierStatus.INCOMPLETE
                out += AmlComplianceSnapshot(
                    id = c.getString(0),
                    partyCodeRef = c.getString(1),
                    jurisdictionCode = c.getString(2),
                    transactionProfile = prof,
                    currency = CurrencySpec(c.getString(4), c.getInt(5)),
                    totalAmountMinor = c.getLong(6),
                    userOverallThresholdMinor = if (c.isNull(7)) null else c.getLong(7),
                    rollingWindowDays = if (c.isNull(8)) null else c.getInt(8),
                    rollingCumulativeMinor = if (c.isNull(9)) null else c.getLong(9),
                    tenderLegs = parseLegs(c.getString(10)),
                    checklistItems = parseChecklist(c.getString(11)),
                    advisoryCodes = advCodes,
                    vaultRefs = vRefs,
                    dossierStatus = status,
                    sessionId = c.getString(15),
                    recordedAtUtc = c.getString(16),
                )
            }
        }
        return out
    }

    /** Serializes additive v4 dealer_profile + aml_compliance_snapshot + rolling configs for encrypted backup (zero buyer PII). */
    fun exportV4BackupSnapshotJson(context: Context): String {
        val dealer = loadDealerProfile(context)
        val snapshots = listComplianceSnapshots(context)
        val dealerObj = StrictJson.obj(
            "companyName" to StrictJson.str(dealer.companyName),
            "businessAddress" to StrictJson.str(dealer.businessAddress),
            "phoneEmail" to StrictJson.str(dealer.phoneEmail),
            "tradeMembership" to StrictJson.str(dealer.tradeMembership),
            "complianceOfficerName" to StrictJson.str(dealer.complianceOfficerName),
            "arbitrationClause" to StrictJson.str(dealer.arbitrationClause),
            "updatedAtIso" to StrictJson.str(dealer.updatedAtIso),
        )
        val snapsArr = StrictJson.arr(
            snapshots.map { s ->
                StrictJson.obj(
                    "id" to StrictJson.str(s.id),
                    "partyCodeRef" to StrictJson.str(s.partyCodeRef),
                    "jurisdictionCode" to StrictJson.str(s.jurisdictionCode),
                    "transactionProfile" to StrictJson.str(s.transactionProfile.name),
                    "currency" to StrictJson.str(s.currency.code),
                    "currencyMinorDigits" to StrictJson.num(s.currency.minorDigits),
                    "totalAmountMinor" to StrictJson.num(s.totalAmountMinor),
                    "userOverallThresholdMinor" to (s.userOverallThresholdMinor?.let { StrictJson.num(it) } ?: JValue.JNull),
                    "rollingWindowDays" to (s.rollingWindowDays?.let { StrictJson.num(it) } ?: JValue.JNull),
                    "rollingCumulativeMinor" to (s.rollingCumulativeMinor?.let { StrictJson.num(it) } ?: JValue.JNull),
                    "railsJson" to StrictJson.str(serializeLegs(s.tenderLegs)),
                    "checklistJson" to StrictJson.str(serializeChecklist(s.checklistItems)),
                    "advisoryCodes" to StrictJson.arr(s.advisoryCodes.map { StrictJson.str(it.name) }),
                    "vaultRefs" to StrictJson.arr(s.vaultRefs.map { StrictJson.str(it) }),
                    "dossierStatus" to StrictJson.str(s.dossierStatus.name),
                    "sessionId" to StrictJson.str(s.sessionId),
                    "recordedAtUtc" to StrictJson.str(s.recordedAtUtc),
                )
            }
        )
        return StrictJson.stringify(
            StrictJson.obj(
                "schemaVersion" to StrictJson.num(4),
                "dealerProfile" to dealerObj,
                "amlSnapshots" to snapsArr,
            )
        )
    }

    fun restoreV4BackupSnapshotJson(context: Context, rawJson: String): Int {
        val root = StrictJson.parse(rawJson).asObject() ?: return 0
        var count = 0
        root.fields["dealerProfile"]?.asObject()?.let { d ->
            val co = d.fields["companyName"]?.asString().orEmpty()
            val addr = d.fields["businessAddress"]?.asString().orEmpty()
            val pe = d.fields["phoneEmail"]?.asString().orEmpty()
            val tm = d.fields["tradeMembership"]?.asString().orEmpty()
            val off = d.fields["complianceOfficerName"]?.asString().orEmpty()
            val arb = d.fields["arbitrationClause"]?.asString().orEmpty()
            if (co.isNotBlank() || addr.isNotBlank() || off.isNotBlank()) {
                saveDealerProfile(context, DealerProfileModel(co, addr, pe, tm, off, arb))
                count++
            }
        }
        val db = ProfessionalRecordStore.openWritableDb(context)
        val existingIds = listComplianceSnapshots(context).mapTo(HashSet()) { it.id }
        root.fields["amlSnapshots"]?.asArray()?.items?.forEach { el ->
            val o = el.asObject() ?: return@forEach
            val id = o.fields["id"]?.asString() ?: return@forEach
            if (id in existingIds) return@forEach
            val advJson = StrictJson.stringify(o.fields["advisoryCodes"] ?: JValue.JArray(emptyList()))
            val vrJson = StrictJson.stringify(o.fields["vaultRefs"] ?: JValue.JArray(emptyList()))
            runCatching {
                db.insertOrThrow("aml_compliance_snapshot", null, ContentValues().apply {
                    put("id", id)
                    put("party_code_ref", o.fields["partyCodeRef"]?.asString() ?: return@runCatching)
                    put("jurisdiction_code", o.fields["jurisdictionCode"]?.asString() ?: return@runCatching)
                    put("transaction_profile", o.fields["transactionProfile"]?.asString() ?: "B2B_DOMESTIC")
                    put("currency", o.fields["currency"]?.asString() ?: "USD")
                    put("currency_minor_digits", (o.fields["currencyMinorDigits"]?.asLong() ?: 2L).toInt())
                    put("total_amount_minor", o.fields["totalAmountMinor"]?.asLong() ?: 0L)
                    o.fields["userOverallThresholdMinor"]?.asLong()?.let { put("user_threshold_minor", it) } ?: putNull("user_threshold_minor")
                    o.fields["rollingWindowDays"]?.asLong()?.toInt()?.let { put("rolling_window_days", it) } ?: putNull("rolling_window_days")
                    o.fields["rollingCumulativeMinor"]?.asLong()?.let { put("rolling_total_minor", it) } ?: putNull("rolling_total_minor")
                    put("rails_json", o.fields["railsJson"]?.asString() ?: "[]")
                    put("checklist_json", o.fields["checklistJson"]?.asString() ?: "[]")
                    put("advisory_codes_json", advJson)
                    put("vault_refs_json", vrJson)
                    put("dossier_status", o.fields["dossierStatus"]?.asString() ?: "INCOMPLETE")
                    put("session_id", o.fields["sessionId"]?.asString() ?: "restored")
                    put("recorded_at_utc", o.fields["recordedAtUtc"]?.asString() ?: Instant.now().toString())
                })
                count++
            }
        }
        return count
    }
}
