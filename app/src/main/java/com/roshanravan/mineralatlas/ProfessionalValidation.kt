package com.roshanravan.mineralatlas

import java.util.Locale

/**
 * Pure Kotlin (zero Android dependencies) professional validation & reliability gates
 * integrating Production019E and closing QA017C acceptance gates:
 * - C03: Persisted typed calculation history (append-only, idempotent, never overwrites measured values)
 * - C04: Scalar type enforcement & explicit nested allowlists at export boundary
 * - C06: Explicit user review/redaction for free-text notes (default empty, zero automatic inclusion)
 * - C08: Treatment contradiction detection between structured status and merchandise description
 * - C10: Cumulative atomic quantity & weight allocation with unknown-weight manual gating
 * - C11: Modality-specific spectroscopy axis/unit domain validation (negative Raman shifts allowed)
 * - C12: Opal play-of-color vs. pattern consistency (matrix patterns allowed when play-of-color is absent)
 *
 * Advisory engineering validation only; NOT a legal compliance determination or gemological diagnosis.
 */
internal object ProfessionalValidation {

    // -------------------------------------------------------------------------
    // C11 — Modality-specific spectral axis validation
    // -------------------------------------------------------------------------
    enum class Axis(val label: String, val unit: String, val allowsNegative: Boolean) {
        WAVELENGTH_NM("Wavelength", "nm", false),
        RAMAN_SHIFT_CM("Raman Shift", "cm⁻¹", true),
        WAVENUMBER_CM("Wavenumber (FTIR)", "cm⁻¹", false),
        ENERGY_KEV("Energy (EDXRF)", "keV", false),
        TWO_THETA_DEG("Diffraction Angle (2θ)", "°", false),
    }

    fun spectralPoint(axis: Axis, x: Double, y: Double): Boolean =
        x.isFinite() && y.isFinite() && when (axis) {
            Axis.RAMAN_SHIFT_CM -> true // Anti-Stokes / low-shift negative values can be physically meaningful
            Axis.TWO_THETA_DEG -> x in 0.0..180.0
            else -> x > 0.0
        }

    // -------------------------------------------------------------------------
    // C12 — Opal play-of-color vs. pattern contradiction check
    // -------------------------------------------------------------------------
    fun opalConflict(playAbsent: Boolean, colorPattern: String?): Boolean {
        if (!playAbsent) return false
        val cleaned = colorPattern?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned.equals("unknown", ignoreCase = true) || cleaned.equals("none", ignoreCase = true)) {
            return false
        }
        return true
    }

    /**
     * Distinguishes play-of-color patterns (invalid when play-of-color is absent)
     * from host-rock / matrix / body patterns (permitted even when play-of-color is absent).
     */
    fun opalAssessmentConflict(
        playOfColor: String,
        playOfColorPattern: String?,
        matrixPattern: String?,
    ): String? {
        val playAbsent = playOfColor.trim().equals("Absent", ignoreCase = true)
        if (opalConflict(playAbsent, playOfColorPattern)) {
            return "Contradiction (C12): Play-of-color is marked Absent, yet play-of-color pattern '${playOfColorPattern?.trim()}' is selected. Clear the play-of-color pattern or record host-rock/body patterns separately in Matrix/Body Pattern."
        }
        // Matrix patterns are explicitly permitted even when play-of-color is absent.
        @Suppress("UNUSED_VARIABLE")
        val unusedMatrixOk = matrixPattern
        return null
    }

    // -------------------------------------------------------------------------
    // C08 — Treatment vs. merchandise description contradiction check
    // -------------------------------------------------------------------------
    private val UNTREATED_CLAIM_REGEX = Regex(
        "\\b(untreated|unheated|no\\s+treatment|natural\\s+unheated|unenhanced|not\\s+treated)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun treatmentConflict(description: String, treated: Boolean?): Boolean =
        treated == true && UNTREATED_CLAIM_REGEX.containsMatchIn(description)

    // -------------------------------------------------------------------------
    // C10 — Cumulative atomic stock allocation & unknown-weight gating
    // -------------------------------------------------------------------------
    data class Stock(val quantity: Long, val weightMilliCt: Long?, val authorized: Boolean)
    data class Allocation(val quantity: Long, val weightMilliCt: Long?)

    fun canAllocate(stock: Stock, committed: Allocation, request: Allocation): Boolean {
        if (!stock.authorized ||
            stock.quantity < 0 ||
            committed.quantity !in 0..stock.quantity ||
            request.quantity <= 0 ||
            request.quantity > stock.quantity - committed.quantity
        ) {
            return false
        }
        if (listOfNotNull(stock.weightMilliCt, committed.weightMilliCt, request.weightMilliCt).any { it < 0 }) {
            return false
        }
        val weight = stock.weightMilliCt ?: return false // unknown weight requires manual reconciliation
        val used = committed.weightMilliCt ?: return false
        val asked = request.weightMilliCt ?: return false
        return used <= weight && asked <= weight - used
    }

    // -------------------------------------------------------------------------
    // C04 & C06 — Strict Export Profiles, Scalar Allowlists & Reviewed Free-Text
    // -------------------------------------------------------------------------
    enum class ExportProfile(
        val id: String,
        val label: String,
        val description: String,
        val allowsCommercialCosts: Boolean,
        val allowsCounterparties: Boolean,
        val allowsAppraisalSection: Boolean,
        val requiresProtectionWarning: Boolean,
    ) {
        ClientExamination(
            id = "client_examination",
            label = "Client Examination Summary",
            description = "Observed/measured gemological & physical findings only. Excludes costs, margins, counterparties, and unreviewed internal notes.",
            allowsCommercialCosts = false,
            allowsCounterparties = false,
            allowsAppraisalSection = false,
            requiresProtectionWarning = false,
        ),
        TradeDescription(
            id = "trade_description",
            label = "Trade Description & Disclosure Sheet",
            description = "Merchandise description with structured treatment/composite disclosures. Excludes private costs, provenance sources, and internal notes.",
            allowsCommercialCosts = false,
            allowsCounterparties = false,
            allowsAppraisalSection = false,
            requiresProtectionWarning = false,
        ),
        MemoDocument(
            id = "memo_document",
            label = "Memo Schedule (Non-Legal Reference)",
            description = "Item descriptions, quantities, weights, and agreed memo amounts. Excludes purchase cost basis and unrelated counterparties.",
            allowsCommercialCosts = false,
            allowsCounterparties = true,
            allowsAppraisalSection = false,
            requiresProtectionWarning = true,
        ),
        ConsignmentDocument(
            id = "consignment_document",
            label = "Consignment Schedule (Non-Legal Reference)",
            description = "Consigned items, commission terms, and settlement summary. Excludes internal purchase cost and private appraisal notes.",
            allowsCommercialCosts = false,
            allowsCounterparties = true,
            allowsAppraisalSection = false,
            requiresProtectionWarning = true,
        ),
        InternalCommercialWorksheet(
            id = "internal_commercial",
            label = "Internal Commercial Worksheet (Confidential)",
            description = "CONFIDENTIAL: Includes cost basis, labor, overhead, markup, and margin. Review carefully before sharing.",
            allowsCommercialCosts = true,
            allowsCounterparties = true,
            allowsAppraisalSection = false,
            requiresProtectionWarning = true,
        ),
        AppraisalDocumentation(
            id = "appraisal_documentation",
            label = "Appraisal Documentation Package",
            description = "Structured assignment metadata, examination findings, market evidence, and user-entered value opinion with explicit standards disclaimer.",
            allowsCommercialCosts = false,
            allowsCounterparties = true,
            allowsAppraisalSection = true,
            requiresProtectionWarning = true,
        ),
        ProtectedFullBackup(
            id = "protected_full_backup",
            label = "Protected Full Backup (Encrypted / Explicit)",
            description = "CONFIDENTIAL FULL BACKUP: Contains all structured records and optional encrypted vault data. Never share publicly.",
            allowsCommercialCosts = true,
            allowsCounterparties = true,
            allowsAppraisalSection = true,
            requiresProtectionWarning = true,
        ),
    }

    enum class ExportField { CATEGORY, MATERIAL, CONDITION, OBSERVATIONS, DISCLOSURES, PROVENANCE_SUMMARY, LIMITATIONS }

    /**
     * C06: Free-text notes are NEVER included automatically.
     * Only scalar text fields explicitly reviewed and approved by the user are emitted.
     */
    fun reviewedExport(reviewed: Map<ExportField, String>): Map<String, String> =
        reviewed.mapKeys { it.key.name.lowercase(Locale.ROOT) }
            .filterValues { it.isNotBlank() }
            .toMap()

    /**
     * C04: Enforces scalar types (String, Number, Boolean) and explicit typed allowlists
     * at the export boundary, blocking nested maps/objects/lists and non-allowlisted keys
     * (such as nested confidential notes, cost basis, or counterparty records).
     */
    fun sanitizeExportMap(
        raw: Map<String, Any?>,
        allowedKeys: Set<String>,
    ): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        for ((key, value) in raw) {
            if (key !in allowedKeys || value == null) continue
            when (value) {
                is String -> out[key] = value
                is Boolean -> out[key] = value
                is Int, is Long -> out[key] = value
                is Double -> if (value.isFinite()) out[key] = value
                is Float -> if (value.isFinite()) out[key] = value.toDouble()
                else -> {
                    // Explicitly drop nested Map, Collection, or arbitrary objects (C04 guard)
                }
            }
        }
        return out
    }

    // -------------------------------------------------------------------------
    // C03 — Persisted typed calculation history (append-only & idempotent)
    // -------------------------------------------------------------------------
    data class Calculation(
        val id: String,
        val itemId: String,
        val componentId: String,
        val method: String,
        val valueCt: Double,
    )

    fun appendEstimate(
        existing: List<Calculation>,
        event: Calculation,
        itemId: String,
        componentIds: Set<String>,
    ): List<Calculation> {
        require(
            event.id.isNotBlank() &&
                event.method.isNotBlank() &&
                event.itemId == itemId &&
                event.componentId in componentIds &&
                event.valueCt.isFinite() &&
                event.valueCt > 0.0
        )
        val prior = existing.find { it.id == event.id }
        require(prior == null || prior == event) { "Conflicting calculation event ID: ${event.id}" }
        return if (prior == null) existing + event else existing
    }

    data class CalculationTransferEvent(
        val id: String,
        val itemId: String,
        val componentId: String?,
        val tool: String,
        val method: String,
        val basis: String, // measured, estimated, reported, observed, verified, unknown
        val inputsJson: String,
        val units: String,
        val resultJson: String,
        val createdAt: String,
    ) {
        init {
            require(id.isNotBlank()) { "Calculation event id required" }
            require(itemId.isNotBlank()) { "Calculation item id required" }
            require(tool.isNotBlank()) { "Calculation tool required" }
            require(method.isNotBlank()) { "Calculation method required" }
            require(basis in VALID_BASES) { "Invalid calculation basis: $basis" }
            require(units.isNotBlank()) { "Calculation units required" }
            // Validate strict JSON payloads (API 26 SQLite lacks json_valid())
            StrictJson.parse(inputsJson)
            StrictJson.parse(resultJson)
        }

        companion object {
            val VALID_BASES = setOf("measured", "estimated", "reported", "observed", "verified", "unknown")
        }
    }

    fun appendTransferEvent(
        existing: List<CalculationTransferEvent>,
        event: CalculationTransferEvent,
        itemId: String,
        componentIds: Set<String>,
    ): List<CalculationTransferEvent> {
        require(event.itemId == itemId) { "Item mismatch" }
        if (event.componentId != null) {
            require(event.componentId in componentIds) { "Component mismatch: ${event.componentId}" }
        }
        val prior = existing.find { it.id == event.id }
        require(prior == null || prior == event) { "Conflicting calculation transfer ID: ${event.id}" }
        return if (prior == null) existing + event else existing
    }
}
