package com.roshanravan.mineralatlas

import java.util.Locale

/**
 * Pure Kotlin (zero Android dependencies) profile-scoped export engine closing:
 * - C04: Scalar type enforcement & explicit nested allowlists at export boundary.
 * - C06: Explicit user review/redaction for free-text notes (default empty; never auto-included).
 *
 * Guarantees that ClientExamination and TradeDescription profiles NEVER emit costs,
 * margins, unit prices, counterparties, provenance acquisition sources, or unreviewed
 * free-text notes (generalNotes, worksheetNotes, provenanceNotes, component notes).
 */
internal data class ReviewedExportSelection(
    val profile: ProfessionalValidation.ExportProfile = ProfessionalValidation.ExportProfile.ClientExamination,
    val reviewedFreeText: Map<ProfessionalValidation.ExportField, String> = emptyMap(),
    val includeAppraisalDisclaimers: Boolean = true,
    val userConfirmedConfidentialPreview: Boolean = false,
)

internal data class ReviewedExportOutput(
    val profile: ProfessionalValidation.ExportProfile,
    val structuredScalarFields: Map<String, Any>,
    val renderedText: String,
    val renderedJson: String,
    val redactedCategories: List<String>,
)

internal object ReviewedExportEngine {

    private val CLIENT_ALLOWED_KEYS = setOf(
        "item_id", "item_title", "object_category", "examination_date", "examiner_name",
        "identification_summary", "total_gemstone_count", "total_gemstone_carats",
        "total_metal_grams", "overall_condition", "style_category", "candidate_period",
        "setting_style", "manufacturing_method",
        "structured_color_grading", "structured_color_basis",
    )

    private val TRADE_DESC_ALLOWED_KEYS = setOf(
        "item_id", "item_title", "object_category", "total_gemstone_count",
        "total_gemstone_carats", "total_metal_grams", "style_category", "setting_style",
        "trade_description",
    )

    private val COMMERCIAL_ALLOWED_KEYS = CLIENT_ALLOWED_KEYS + setOf(
        "inventory_ref", "client_or_lot_ref", "currency_code", "gemstone_cost_subtotal",
        "metal_cost_subtotal", "labor_and_overhead_subtotal", "total_cost_basis",
        "calculated_price_with_markup", "implied_gross_margin_pct",
    )

    private val APPRAISAL_ALLOWED_KEYS = CLIENT_ALLOWED_KEYS + setOf(
        "assignment_purpose", "intended_users", "scope_of_work", "value_definition",
        "effective_date", "user_entered_value", "value_currency", "standards_disclaimer",
    )

    fun buildExport(
        dossier: ExaminationDossier,
        selection: ReviewedExportSelection,
        assignment: AppraisalAssignmentRecord? = null,
        valuation: AppraisalValuationRecord? = null,
        disclosureFindingsSummary: String = "",
        extraRawFields: Map<String, Any?> = emptyMap(),
        structuredColorSummary: String = "",
        structuredColorBasis: String = "",
    ): ReviewedExportOutput {
        val ws = ExaminationWorkbenchEngine.computeWorksheetSummary(dossier)
        val reviewedNotes = ProfessionalValidation.reviewedExport(selection.reviewedFreeText)
        val redacted = mutableListOf<String>()

        val candidateRaw = LinkedHashMap<String, Any?>()
        candidateRaw.putAll(extraRawFields) // Intentionally tested against C04 allowlist & scalar guard!
        candidateRaw["item_id"] = dossier.id
        candidateRaw["item_title"] = dossier.itemTitle
        candidateRaw["inventory_ref"] = dossier.inventoryRef
        candidateRaw["object_category"] = dossier.objectCategory
        candidateRaw["examination_date"] = dossier.examinationDate
        candidateRaw["examiner_name"] = dossier.examinerName
        candidateRaw["client_or_lot_ref"] = dossier.clientOrLotRef
        candidateRaw["identification_summary"] = dossier.identificationSummary
        candidateRaw["total_gemstone_count"] = ws.totalGemstoneCount
        candidateRaw["total_gemstone_carats"] = ws.totalGemstoneCarats
        candidateRaw["total_metal_grams"] = ws.totalMetalGrams
        candidateRaw["overall_condition"] = dossier.condition.overallCondition.label
        candidateRaw["style_category"] = dossier.construction.styleCategory
        candidateRaw["candidate_period"] = dossier.construction.candidatePeriod
        candidateRaw["setting_style"] = dossier.construction.settingStyle
        candidateRaw["manufacturing_method"] = dossier.construction.manufacturingMethod
        if (structuredColorSummary.isNotBlank()) candidateRaw["structured_color_grading"] = structuredColorSummary
        if (structuredColorBasis.isNotBlank()) candidateRaw["structured_color_basis"] = structuredColorBasis
        candidateRaw["trade_description"] = ExaminationWorkbenchEngine.formatTradeDescription(dossier)
        // Confidential worksheet values (excluded unless profile explicitly permits!)
        candidateRaw["currency_code"] = dossier.worksheet.currencyCode
        candidateRaw["gemstone_cost_subtotal"] = ws.gemstoneCostSubtotal
        candidateRaw["metal_cost_subtotal"] = ws.metalCostSubtotal
        candidateRaw["labor_and_overhead_subtotal"] = ws.laborAndOverheadSubtotal
        candidateRaw["total_cost_basis"] = ws.totalCostBasis
        candidateRaw["calculated_price_with_markup"] = ws.calculatedPriceWithMarkup
        candidateRaw["implied_gross_margin_pct"] = ws.impliedGrossMarginPct
        // Unreviewed notes MUST NEVER pass through candidateRaw (C06)
        candidateRaw["generalNotes"] = dossier.generalNotes
        candidateRaw["worksheetNotes"] = dossier.worksheet.worksheetNotes
        candidateRaw["provenanceNotes"] = dossier.provenance.provenanceNotes
        candidateRaw["acquisitionSource"] = dossier.provenance.acquisitionSource

        if (assignment != null) {
            candidateRaw["assignment_purpose"] = assignment.purpose
            candidateRaw["intended_users"] = assignment.intendedUsers
            candidateRaw["scope_of_work"] = assignment.scopeOfWork
            candidateRaw["value_definition"] = assignment.valueDefinition
            candidateRaw["effective_date"] = assignment.effectiveDate
        }
        if (valuation != null) {
            candidateRaw["user_entered_value"] = valuation.amountMinor?.let {
                DealerLedger.formatMinor(it, valuation.currency)
            } ?: "Not Entered"
            candidateRaw["value_currency"] = valuation.currency
        }
        candidateRaw["standards_disclaimer"] =
            "Documentation aid only. MineralAtlas does not certify USPAP, ASA, NAJA, IVS, or legal compliance, and never auto-generates appraisal values."

        val allowed = when (selection.profile) {
            ProfessionalValidation.ExportProfile.ClientExamination -> {
                redacted += listOf("Commercial costs & margins", "Counterparties & acquisition source", "Unreviewed internal/worksheet/provenance notes")
                CLIENT_ALLOWED_KEYS
            }
            ProfessionalValidation.ExportProfile.TradeDescription -> {
                redacted += listOf("Commercial costs & margins", "Counterparties & provenance", "Examiner/client refs & unreviewed internal notes")
                TRADE_DESC_ALLOWED_KEYS
            }
            ProfessionalValidation.ExportProfile.MemoDocument,
            ProfessionalValidation.ExportProfile.ConsignmentDocument -> {
                redacted += listOf("Purchase cost basis & margins", "Unreviewed internal & appraisal notes")
                CLIENT_ALLOWED_KEYS + setOf("inventory_ref", "client_or_lot_ref")
            }
            ProfessionalValidation.ExportProfile.InternalCommercialWorksheet -> {
                redacted += listOf("Unreviewed free-text notes (unless explicitly approved)")
                COMMERCIAL_ALLOWED_KEYS
            }
            ProfessionalValidation.ExportProfile.AppraisalDocumentation -> {
                redacted += listOf("Internal purchase cost basis & margins", "Unreviewed free-text notes")
                APPRAISAL_ALLOWED_KEYS
            }
            ProfessionalValidation.ExportProfile.ProtectedFullBackup -> {
                COMMERCIAL_ALLOWED_KEYS + APPRAISAL_ALLOWED_KEYS
            }
        }

        // C04 enforcement: strict allowlist + scalar-only filter (blocks nested maps/lists/objects!)
        val safeScalars = ProfessionalValidation.sanitizeExportMap(candidateRaw, allowed)

        // Build safe component summaries (strictly scalar allowlisted, zero costs or component free-text notes unless Internal)
        val gemLines = dossier.gemstones.mapIndexed { idx, g ->
            val base = "${idx + 1}. ${g.quantity}x ${g.speciesVariety.ifBlank { "Gemstone" }} (${g.role}), " +
                "${g.shapeCut.ifBlank { "Shape unspecified" }}, " +
                "${String.format(Locale.US, "%.2f", g.totalWeightCt)} ct (${g.weightBasis.label}), " +
                "Origin: ${g.originStatus.label}, Treatment: ${g.treatmentObservation}"
            if (selection.profile.allowsCommercialCosts && g.unitCostPerCt > 0.0) {
                "$base | Cost/ct: ${dossier.worksheet.currencyCode} ${String.format(Locale.US, "%.2f", g.unitCostPerCt)}"
            } else base
        }

        val metalLines = dossier.metals.mapIndexed { idx, m ->
            val base = "${idx + 1}. ${m.componentRole}: ${m.alloyLabel} (${m.finenessThousandths.toInt()}/1000), " +
                "${String.format(Locale.US, "%.2f", m.weightGrams)} g (${m.weightBasis.label}), " +
                "Stamp: ${m.observedPurityStamp.ifBlank { "None observed" }} [${m.verificationMethod}]"
            if (selection.profile.allowsCommercialCosts && m.spotPricePerGramFine > 0.0) {
                "$base | Melt Est: ${dossier.worksheet.currencyCode} ${String.format(Locale.US, "%.2f", m.metalValueEstimate)}"
            } else base
        }

        val text = buildString {
            appendLine("MINERALATLAS — ${selection.profile.label.uppercase(Locale.US)}")
            appendLine("Profile ID: ${selection.profile.id}")
            if (selection.profile.requiresProtectionWarning) {
                appendLine("CONFIDENTIALITY NOTICE: Contains restricted professional/commercial data. Review before sharing.")
            }
            appendLine("------------------------------------------------------------")
            safeScalars.forEach { (k, v) ->
                appendLine("${k.replace('_', ' ').replaceFirstChar { it.uppercase(Locale.US) }}: $v")
            }
            if (gemLines.isNotEmpty()) {
                appendLine()
                appendLine("GEMSTONE COMPONENTS")
                gemLines.forEach { appendLine("  $it") }
            }
            if (metalLines.isNotEmpty()) {
                appendLine()
                appendLine("METAL COMPONENTS")
                metalLines.forEach { appendLine("  $it") }
            }
            if (disclosureFindingsSummary.isNotBlank()) {
                appendLine()
                appendLine("ADVISORY DISCLOSURE CHECK (FTC 16 CFR Part 23 Scope Only)")
                appendLine(disclosureFindingsSummary)
            }
            if (reviewedNotes.isNotEmpty()) {
                appendLine()
                appendLine("USER-REVIEWED NOTES (EXPLICITLY APPROVED FOR THIS EXPORT)")
                reviewedNotes.forEach { (k, v) ->
                    appendLine("  ${k.uppercase(Locale.US)}: $v")
                }
            }
            appendLine()
            appendLine("REDACTED BY POLICY: ${if (redacted.isEmpty()) "None (Protected Full Backup)" else redacted.joinToString("; ")}")
            appendLine()
            appendLine(ExaminationWorkbenchEngine.WORKBENCH_DISCLAIMER)
            if (selection.profile == ProfessionalValidation.ExportProfile.AppraisalDocumentation || selection.includeAppraisalDisclaimers) {
                appendLine("Not legal advice and not a USPAP, ASA, NAJA, or IVS compliance certification.")
            }
        }

        val jsonObj = LinkedHashMap<String, JValue>()
        jsonObj["profile"] = StrictJson.str(selection.profile.id)
        val scalarFieldsJson = LinkedHashMap<String, JValue>()
        safeScalars.forEach { (k, v) ->
            scalarFieldsJson[k] = when (v) {
                is String -> StrictJson.str(v)
                is Boolean -> StrictJson.bool(v)
                is Int -> StrictJson.num(v)
                is Long -> StrictJson.num(v)
                is Double -> StrictJson.num(v)
                else -> StrictJson.str(v.toString())
            }
        }
        jsonObj["fields"] = JValue.JObject(scalarFieldsJson)
        val reviewedJson = LinkedHashMap<String, JValue>()
        reviewedNotes.forEach { (k, v) -> reviewedJson[k] = StrictJson.str(v) }
        jsonObj["reviewedNotes"] = JValue.JObject(reviewedJson)
        jsonObj["redactedCategories"] = StrictJson.arr(redacted.map { StrictJson.str(it) })

        return ReviewedExportOutput(
            profile = selection.profile,
            structuredScalarFields = safeScalars,
            renderedText = text,
            renderedJson = StrictJson.stringify(JValue.JObject(jsonObj)),
            redactedCategories = redacted,
        )
    }

    /** Wraps an explicit Protected Full Backup in an authenticated AES-256-GCM passphrase envelope (v1/v3/v4 compatible). */
    fun createProtectedEncryptedBackupJson(
        dossiers: List<ExaminationDossier>,
        passphrase: CharArray,
        v3ColorAndValuationJson: String? = null,
        v4AmlComplianceJson: String? = null,
    ): String {
        val rawPayload = LegacyMigrationPlanner.serializeDossiersList(dossiers)
        val env = ProfessionalCrypto.encryptForBackup(rawPayload, passphrase)
        val v3Env = v3ColorAndValuationJson?.takeIf { it.isNotBlank() }?.let {
            ProfessionalCrypto.encryptForBackup(it, passphrase)
        }
        val v4Env = v4AmlComplianceJson?.takeIf { it.isNotBlank() }?.let {
            ProfessionalCrypto.encryptForBackup(it, passphrase)
        }
        val fields = mutableListOf(
            "format" to StrictJson.str("mineralatlas_protected_backup_v1"),
            "cipher" to StrictJson.str("AES-256-GCM"),
            "kdf" to StrictJson.str(env.keyAlias),
            "saltB64" to StrictJson.str(env.saltB64),
            "ivB64" to StrictJson.str(env.ivB64),
            "ciphertextB64" to StrictJson.str(env.ciphertextB64),
            "recordCount" to StrictJson.num(dossiers.size),
        )
        if (v3Env != null || v4Env != null) {
            fields += "schemaVersion" to StrictJson.num(if (v4Env != null) 4 else 3)
        }
        if (v3Env != null) {
            fields += "v3SaltB64" to StrictJson.str(v3Env.saltB64)
            fields += "v3IvB64" to StrictJson.str(v3Env.ivB64)
            fields += "v3CiphertextB64" to StrictJson.str(v3Env.ciphertextB64)
        }
        if (v4Env != null) {
            fields += "v4SaltB64" to StrictJson.str(v4Env.saltB64)
            fields += "v4IvB64" to StrictJson.str(v4Env.ivB64)
            fields += "v4CiphertextB64" to StrictJson.str(v4Env.ciphertextB64)
        }
        return StrictJson.stringify(StrictJson.obj(*fields.toTypedArray()))
    }

    fun decryptProtectedBackupJson(encryptedJson: String, passphrase: CharArray): List<ExaminationDossier> =
        decryptProtectedBackupWithV3(encryptedJson, passphrase).first

    fun decryptProtectedBackupWithV3(encryptedJson: String, passphrase: CharArray): Pair<List<ExaminationDossier>, String?> {
        val (dossiers, v3Plain, _) = decryptProtectedBackupAll(encryptedJson, passphrase)
        return dossiers to v3Plain
    }

    fun decryptProtectedBackupAll(encryptedJson: String, passphrase: CharArray): Triple<List<ExaminationDossier>, String?, String?> {
        val obj = StrictJson.parse(encryptedJson).asObject()
            ?: throw IllegalArgumentException("Invalid protected backup container")
        require(obj.fields["format"]?.asString() == "mineralatlas_protected_backup_v1") {
            "Unsupported backup container format"
        }
        val env = EncryptedEnvelope(
            ciphertextB64 = obj.fields["ciphertextB64"]?.asString() ?: error("Missing ciphertext"),
            ivB64 = obj.fields["ivB64"]?.asString() ?: error("Missing iv"),
            keyAlias = obj.fields["kdf"]?.asString() ?: "",
            saltB64 = obj.fields["saltB64"]?.asString() ?: error("Missing salt"),
        )
        val plaintext = ProfessionalCrypto.decryptFromBackup(env, passphrase)
        val dossiers = LegacyMigrationPlanner.planFromRawJson(plaintext).records.map { it.dossier }
        val v3Cipher = obj.fields["v3CiphertextB64"]?.asString()
        val v3Plain = if (!v3Cipher.isNullOrBlank()) {
            val v3Env = EncryptedEnvelope(
                ciphertextB64 = v3Cipher,
                ivB64 = obj.fields["v3IvB64"]?.asString() ?: error("Missing v3 iv"),
                keyAlias = obj.fields["kdf"]?.asString() ?: "",
                saltB64 = obj.fields["v3SaltB64"]?.asString() ?: error("Missing v3 salt"),
            )
            ProfessionalCrypto.decryptFromBackup(v3Env, passphrase)
        } else null
        val v4Cipher = obj.fields["v4CiphertextB64"]?.asString()
        val v4Plain = if (!v4Cipher.isNullOrBlank()) {
            val v4Env = EncryptedEnvelope(
                ciphertextB64 = v4Cipher,
                ivB64 = obj.fields["v4IvB64"]?.asString() ?: error("Missing v4 iv"),
                keyAlias = obj.fields["kdf"]?.asString() ?: "",
                saltB64 = obj.fields["v4SaltB64"]?.asString() ?: error("Missing v4 salt"),
            )
            ProfessionalCrypto.decryptFromBackup(v4Env, passphrase)
        } else null
        return Triple(dossiers, v3Plain, v4Plain)
    }
}
