package com.roshanravan.mineralatlas.cycle2

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * ISOLATED CYCLE II FINAL HARDENED ENGINE — Track 10: AML/KYC Companion.
 *
 * Final Hardening Guarantees:
 * - ZERO arbitrary free-text fields in unprotected KYC/AML storage, logs, or exports!
 *   All items use strictly enumerated `KycItemCode` & `AmlAdvisoryCode`, strict `JurisdictionCode`
 *   token (`[A-Z0-9_-]{2,24}`), and validated encrypted `vaultRefKey` pointers.
 * - Pattern-based PII scanning retained only as defense-in-depth, NOT the sole control.
 * - Empty or all-NOT_APPLICABLE checklists NEVER classify as complete; `USER_REVIEWED` cannot be set directly on insert.
 * - Missing, unverified, vaultless, or expired evidence conservatively blocks completion.
 * - Authenticated session validity AND explicit `SessionScope` (`KYC_READ` / `KYC_WRITE` / `KYC_EXPORT`) enforced.
 * - Strictly jurisdiction-neutral: zero hardcoded statutory thresholds or automated compliance approvals.
 */

enum class EntityKind(val label: String) {
    INDIVIDUAL("Individual"),
    BUSINESS("Business / Entity"),
    TRUST_OR_ESTATE("Trust / Estate"),
    UNSPECIFIED("Unspecified"),
}

enum class KycItemCode(val defaultPrompt: String) {
    // Original Cycle II codes preserved intact
    ID_VERIFY("Counterparty identity document logged in encrypted vault"),
    ENTITY_REG("Entity registration/formation document logged in encrypted vault"),
    UBO_DOC("Beneficial ownership/control structure logged in encrypted vault"),
    SOURCE_FUNDS("Counterparty-stated source of funds logged in encrypted vault"),
    AUTHORITY("Authorized signatory verification logged in encrypted vault"),
    PERIODIC_REFRESH("Periodic KYC refresh evidence logged in encrypted vault"),
    // AML/KYC v2 Scenario-Driven codes (v1.8.0)
    CERT_OF_INCORP("Certificate of incorporation / business formation logged in vault"),
    RESALE_CERT("Resale / tax exemption certificate logged in vault"),
    UBO_DECLARATION("Beneficial ownership (25%+) declaration logged in vault"),
    AUTHORIZED_SIGNATORY_ID("Authorized signatory government ID pointer logged in vault"),
    SANCTIONS_EXTERNAL_SCREENING_LOG("External sanctions/PEP screening confirmation pointer logged in vault"),
    GOV_ID_VAULT_REF("Government-issued photo ID pointer logged in vault"),
    FORM_8300_EXTERNAL_REF("External Form 8300 / cash reporting readiness pointer logged in vault"),
}

enum class AmlTransactionProfile(val label: String, val crossBorderDefault: Boolean) {
    B2B_DOMESTIC("B2B Domestic", false),
    B2B_INTERNATIONAL("B2B International", true),
    RETAIL_DOMESTIC("Retail Domestic", false),
    RETAIL_INTERNATIONAL("Retail International", true),
}

enum class AmlDocItemState(val label: String) {
    MISSING("Missing"),
    ATTACHED("Attached"),
    WAIVED("Waived"),
}

enum class AmlBlankFormTemplate(val id: String, val title: String, val subtitle: String) {
    B2B_TRADING_PARTNER_VERIFICATION(
        "b2b_trading_partner",
        "B2B Trading Partner Verification Form",
        "Company details, resale/tax cert #, bank info, directors, AML attestation, sanctions/third-party/freight clause & optional arbitration",
    ),
    ENHANCED_KYC_UBO_PEP(
        "enhanced_kyc_ubo_pep",
        "Enhanced KYC / UBO & PEP Questionnaire",
        "Foreign buyers, high-value retail, trusts & offshore entities: ID/passport, domicile, 25%+ UBO, PEP screening & certified doc checklist",
    ),
    RETAIL_CASH_ESTATE_INTAKE(
        "retail_cash_estate_intake",
        "Retail Cash & Estate Purchase Intake Sheet",
        "ID type verified, source of goods, payment rail breakdown & Form 8300 external filing readiness",
    ),
    ANNUAL_RISK_ASSESSMENT_AUDIT(
        "annual_risk_audit",
        "Annual Risk Assessment & Program Audit Checklist",
        "Core dealer AML pillars: written risk assessment, compliance officer, senior management approval, staff training & independent testing",
    ),
}

enum class ChecklistItemState { PENDING, DOCUMENTED, NOT_APPLICABLE, FLAG_FOR_COUNSEL }

enum class EvidenceVerificationState { MISSING, UNVERIFIED, VERIFIED_BY_USER, EXPIRED }

enum class KycDossierStatus { INCOMPLETE, USER_REVIEWED, EXPIRED }

enum class PaymentRail(val label: String, val elevatedCashOrThirdPartyRisk: Boolean) {
    BANK_WIRE_NAMED_PARTY("Bank Wire (Named Counterparty)", false),
    BANK_CHECK_NAMED_PARTY("Bank Check (Named Counterparty)", false),
    CARD_PROCESSOR("Card / Merchant Processor", false),
    MEMO_CREDIT("Memo / Trade Credit", false),
    CASH_OR_EQUIVALENT("Cash / Cash Equivalent", true),
    THIRD_PARTY_PAYER("Third-Party Payer (Non-Contracting Party)", true),
    SPLIT_STRUCTURED_PAYMENTS("Split / Multiple Payments", true),
    CRYPTO_OR_UNVERIFIED("Virtual Asset / Unverified Rail", true),
}

enum class AmlAdvisoryCode {
    EMPTY_CHECKLIST,
    PENDING_ITEM_EXISTS,
    COUNSEL_FLAG_EXISTS,
    UNVERIFIED_OR_MISSING_EVIDENCE,
    EXPIRED_EVIDENCE,
    VAULTLESS_DOCUMENTED_ITEM,
    NO_VERIFIED_EVIDENCE,
    REVIEW_DATE_MISSING,
    REVIEW_EXPIRED,
    UNKNOWN_TRANSACTION_AMOUNT,
    NO_USER_THRESHOLD_CONFIGURED,
    USER_THRESHOLD_MET,
    ELEVATED_PAYMENT_RAIL,
    CROSS_BORDER_REVIEW,
    // AML/KYC v2 advisory flags (v1.8.0)
    MISSING_REQUIRED_DOCUMENT,
    WAIVED_ITEM_RECORDED,
    DOCUMENT_EXPIRED_REVIEW_REQUIRED,
    SPLIT_TENDER_MULTI_RAIL,
    USER_RAIL_THRESHOLD_EXCEEDED,
    USER_ROLLING_THRESHOLD_EXCEEDED,
}

interface VaultRefValidator {
    fun existsInEncryptedVault(vaultRefKey: String): Boolean
}

object SensitiveFieldGuard {
    private val VAULT_KEY_REGEX = Regex("^vault:[A-Za-z0-9_:-]{6,64}$")
    private val CODE_TOKEN_REGEX = Regex("^[A-Z0-9_-]{2,24}$")
    private val SSN_REGEX = Regex("\\b\\d{3}-?\\d{2}-?\\d{4}\\b")
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PASSPORT_LIKE_REGEX = Regex("^[A-Z]{1,2}\\d{7,9}$")
    private val WHITESPACE_REGEX = Regex("\\s")

    fun validateVaultRefFormat(vaultRefKey: String?): String {
        val clean = vaultRefKey?.trim().orEmpty()
        require(VAULT_KEY_REGEX.matches(clean)) {
            "Invalid encrypted vault reference key format (expected 'vault:<id>', 12..70 chars)"
        }
        return clean
    }

    fun validateCodeToken(fieldName: String, token: String): String {
        val clean = token.trim()
        if (WHITESPACE_REGEX.containsMatchIn(clean) ||
            SSN_REGEX.containsMatchIn(clean) ||
            EMAIL_REGEX.containsMatchIn(clean) ||
            PASSPORT_LIKE_REGEX.matches(clean) ||
            !CODE_TOKEN_REGEX.matches(clean)
        ) {
            throw SecurityException(
                "Zero-PII guard blocked '$fieldName': raw names, SSNs, emails, passport numbers, and free text are prohibited. Use structured code tokens [A-Z0-9_-]{2,24} only."
            )
        }
        return clean
    }

    fun isLikelyRawPii(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return WHITESPACE_REGEX.containsMatchIn(trimmed) ||
            SSN_REGEX.containsMatchIn(trimmed) ||
            EMAIL_REGEX.containsMatchIn(trimmed) ||
            PASSPORT_LIKE_REGEX.matches(trimmed.uppercase()) ||
            !CODE_TOKEN_REGEX.matches(trimmed.uppercase())
    }
}

/** Dealer's own business identity ONLY (used solely for blank branded PDF form headers). */
data class DealerProfileModel(
    val companyName: String = "",
    val businessAddress: String = "",
    val phoneEmail: String = "",
    val tradeMembership: String = "",
    val complianceOfficerName: String = "",
    val arbitrationClause: String = "",
    val updatedAtIso: String = "",
)

data class AmlScenarioChecklistItem(
    val code: KycItemCode,
    val required: Boolean = true,
    val state: AmlDocItemState = AmlDocItemState.MISSING,
    val vaultRef: String? = null,
    val expiresOnIso: String? = null,
    val waiverReasonCode: String? = null,
) {
    init {
        if (state == AmlDocItemState.ATTACHED) {
            SensitiveFieldGuard.validateVaultRefFormat(vaultRef)
        } else if (vaultRef != null) {
            SensitiveFieldGuard.validateVaultRefFormat(vaultRef)
        }
        if (expiresOnIso != null) LocalDate.parse(expiresOnIso)
        if (state == AmlDocItemState.WAIVED) {
            require(!waiverReasonCode.isNullOrBlank()) { "WAIVED item ${code.name} requires a non-PII reason code" }
            SensitiveFieldGuard.validateCodeToken("waiverReasonCode", waiverReasonCode)
        } else if (waiverReasonCode != null) {
            SensitiveFieldGuard.validateCodeToken("waiverReasonCode", waiverReasonCode)
        }
    }

    fun isExpiredAsOf(asOfDateIso: String): Boolean =
        state == AmlDocItemState.ATTACHED &&
            expiresOnIso != null &&
            LocalDate.parse(asOfDateIso).isAfter(LocalDate.parse(expiresOnIso))
}

data class PaymentTenderLeg(
    val rail: PaymentRail,
    val amountMinor: Long,
    val userRailThresholdMinor: Long? = null,
) {
    init {
        require(amountMinor >= 0L) { "Tender leg amount must be non-negative" }
        if (userRailThresholdMinor != null) require(userRailThresholdMinor > 0L) { "Rail threshold must be positive" }
    }
}

data class RollingWindowSpec(
    val enabled: Boolean = false,
    val windowDays: Int? = null,
    val cumulativeThresholdMinor: Long? = null,
) {
    init {
        if (enabled) {
            require(windowDays != null && windowDays in 1..3650) { "Rolling window days must be 1..3650 when enabled" }
            require(cumulativeThresholdMinor != null && cumulativeThresholdMinor > 0L) {
                "User-defined rolling threshold must be positive when enabled"
            }
        }
    }
}

data class AmlScenarioDossier(
    val id: String,
    val partyCodeRef: String,
    val jurisdictionCode: String,
    val transactionProfile: AmlTransactionProfile,
    val status: KycDossierStatus = KycDossierStatus.INCOMPLETE,
    val items: List<AmlScenarioChecklistItem>,
) {
    init {
        require(id.isNotBlank())
        SensitiveFieldGuard.validateCodeToken("partyCodeRef", partyCodeRef)
        SensitiveFieldGuard.validateCodeToken("jurisdictionCode", jurisdictionCode)
    }
}

data class AmlComplianceSnapshot(
    val id: String,
    val partyCodeRef: String,
    val jurisdictionCode: String,
    val transactionProfile: AmlTransactionProfile,
    val currency: CurrencySpec,
    val totalAmountMinor: Long,
    val userOverallThresholdMinor: Long?,
    val rollingWindowDays: Int?,
    val rollingCumulativeMinor: Long?,
    val tenderLegs: List<PaymentTenderLeg>,
    val checklistItems: List<AmlScenarioChecklistItem>,
    val advisoryCodes: List<AmlAdvisoryCode>,
    val vaultRefs: List<String>,
    val dossierStatus: KycDossierStatus,
    val sessionId: String,
    val recordedAtUtc: String,
) {
    init {
        require(id.isNotBlank() && sessionId.isNotBlank() && recordedAtUtc.isNotBlank())
        SensitiveFieldGuard.validateCodeToken("partyCodeRef", partyCodeRef)
        SensitiveFieldGuard.validateCodeToken("jurisdictionCode", jurisdictionCode)
        vaultRefs.forEach { SensitiveFieldGuard.validateVaultRefFormat(it) }
    }
}

data class AmlV2EvaluationInput(
    val session: AuthenticatedSession,
    val dossier: AmlScenarioDossier,
    val currency: CurrencySpec,
    val tenderLegs: List<PaymentTenderLeg>,
    val userOverallThresholdMinor: Long? = null,
    val rollingWindow: RollingWindowSpec = RollingWindowSpec(enabled = false),
    val asOfDateIso: String,
    val recordedAtUtc: String = Instant.now().toString(),
)

data class AmlV2EvaluationResult(
    val totalAmountMinor: Long,
    val rollingPriorMinor: Long,
    val rollingCumulativeMinor: Long,
    val checklistComplete: Boolean,
    val missingRequiredCodes: List<KycItemCode>,
    val expiredItemCodes: List<KycItemCode>,
    val triggeredRailLegs: List<PaymentRail>,
    val advisoryCodes: List<AmlAdvisoryCode>,
    val vaultRefs: List<String>,
    val counselEscalationSuggested: Boolean,
    val recordedAtUtc: String,
    val disclaimer: String = AmlKycCompanionEngine.DISCLAIMER,
)

data class AmlReviewedExportBundle(
    val sessionId: String,
    val recordedAtUtc: String,
    val renderedText: String,
    val renderedJson: String,
    val footerDisclaimer: String = AmlKycCompanionEngine.INTERNAL_WORKFLOW_FOOTER,
)

data class KycChecklistEntry(
    val code: KycItemCode,
    val requiredFor: Set<EntityKind>,
    val state: ChecklistItemState = ChecklistItemState.PENDING,
    val evidenceState: EvidenceVerificationState = EvidenceVerificationState.MISSING,
    val evidenceVaultRef: String? = null,
    val evidenceExpiresOnIso: String? = null,
) {
    init {
        if (evidenceVaultRef != null) SensitiveFieldGuard.validateVaultRefFormat(evidenceVaultRef)
        if (evidenceExpiresOnIso != null) LocalDate.parse(evidenceExpiresOnIso)
    }

    fun effectiveEvidenceState(asOfDateIso: String): EvidenceVerificationState {
        if (evidenceExpiresOnIso != null && LocalDate.parse(asOfDateIso).isAfter(LocalDate.parse(evidenceExpiresOnIso))) {
            return EvidenceVerificationState.EXPIRED
        }
        return evidenceState
    }
}

/** Zero arbitrary free-text columns — identifiers & notes live strictly behind validated `vaultRefKey`! */
data class KycDossierModel(
    val id: String,
    val partyId: String,
    val partyCodeRef: String, // Strict structured token e.g. PARTY_001 (NOT raw name/PII!)
    val jurisdictionCode: String, // Strict structured token e.g. GENERIC_INTL, USER_JURIS_A
    val entityKind: EntityKind,
    val status: KycDossierStatus = KycDossierStatus.INCOMPLETE,
    val vaultRefKey: String,
    val reviewDueDateIso: String?,
    val checklist: List<KycChecklistEntry>,
    val version: Long = 1L,
) {
    init {
        require(id.isNotBlank() && partyId.isNotBlank())
        require(version >= 1L)
        SensitiveFieldGuard.validateCodeToken("partyCodeRef", partyCodeRef)
        SensitiveFieldGuard.validateCodeToken("jurisdictionCode", jurisdictionCode)
        SensitiveFieldGuard.validateVaultRefFormat(vaultRefKey)
        if (reviewDueDateIso != null) LocalDate.parse(reviewDueDateIso)
    }
}

data class AmlAdvisoryCheckInput(
    val session: AuthenticatedSession,
    val dossier: KycDossierModel,
    val transactionAmountMinor: Long?,
    val currency: CurrencySpec,
    val userConfiguredThresholdMinor: Long?,
    val paymentRail: PaymentRail,
    val crossBorder: Boolean = false,
    val asOfDateIso: String,
)

/** Strictly structured codes ONLY — zero arbitrary free-text stored or emitted! */
data class AmlAdvisoryResult(
    val checklistComplete: Boolean,
    val deficientItemCodes: List<KycItemCode>,
    val advisoryCodes: List<AmlAdvisoryCode>,
    val counselEscalationSuggested: Boolean,
    val disclaimer: String = AmlKycCompanionEngine.DISCLAIMER,
)

object AmlKycCompanionEngine {

    const val DISCLAIMER =
        "OFFLINE ORGANIZATIONAL CHECKLIST ONLY — NOT legal advice, NOT sanctions/PEP screening, " +
            "NOT regulatory reporting (SAR/STR/Form 8300), and NOT AML/KYC compliance certification. " +
            "Configure review thresholds and procedures with qualified legal/compliance counsel in your jurisdiction."

    fun defaultChecklistFor(kind: EntityKind): List<KycChecklistEntry> {
        val all = listOf(
            KycChecklistEntry(KycItemCode.ID_VERIFY, setOf(EntityKind.INDIVIDUAL, EntityKind.BUSINESS, EntityKind.TRUST_OR_ESTATE)),
            KycChecklistEntry(KycItemCode.ENTITY_REG, setOf(EntityKind.BUSINESS, EntityKind.TRUST_OR_ESTATE)),
            KycChecklistEntry(KycItemCode.UBO_DOC, setOf(EntityKind.BUSINESS, EntityKind.TRUST_OR_ESTATE)),
            KycChecklistEntry(KycItemCode.SOURCE_FUNDS, setOf(EntityKind.INDIVIDUAL, EntityKind.BUSINESS, EntityKind.TRUST_OR_ESTATE)),
            KycChecklistEntry(KycItemCode.AUTHORITY, setOf(EntityKind.BUSINESS, EntityKind.TRUST_OR_ESTATE)),
        )
        return all.filter { kind == EntityKind.UNSPECIFIED || kind in it.requiredFor }
    }

    fun evaluateTransactionReview(
        input: AmlAdvisoryCheckInput,
        vaultValidator: VaultRefValidator,
    ): AmlAdvisoryResult {
        input.session.requireValid(SessionScope.KYC_READ)
        val validVaultKey = SensitiveFieldGuard.validateVaultRefFormat(input.dossier.vaultRefKey)
        if (!vaultValidator.existsInEncryptedVault(validVaultKey)) {
            throw SecurityException("Encrypted vault reference '$validVaultKey' is missing or unverified in confidential_vault")
        }
        val asOf = LocalDate.parse(input.asOfDateIso)
        if (input.transactionAmountMinor != null) require(input.transactionAmountMinor >= 0L)
        if (input.userConfiguredThresholdMinor != null) require(input.userConfiguredThresholdMinor > 0L)

        val d = input.dossier
        val codes = LinkedHashSet<AmlAdvisoryCode>()
        val deficient = LinkedHashSet<KycItemCode>()

        if (d.checklist.isEmpty()) codes += AmlAdvisoryCode.EMPTY_CHECKLIST

        var documentedVerifiedCount = 0
        d.checklist.forEach { item ->
            val effEv = item.effectiveEvidenceState(input.asOfDateIso)
            when (item.state) {
                ChecklistItemState.PENDING -> {
                    deficient += item.code
                    codes += AmlAdvisoryCode.PENDING_ITEM_EXISTS
                }
                ChecklistItemState.FLAG_FOR_COUNSEL -> {
                    deficient += item.code
                    codes += AmlAdvisoryCode.COUNSEL_FLAG_EXISTS
                }
                ChecklistItemState.DOCUMENTED -> {
                    val evRef = item.evidenceVaultRef
                    if (evRef == null || !vaultValidator.existsInEncryptedVault(evRef)) {
                        deficient += item.code
                        codes += AmlAdvisoryCode.VAULTLESS_DOCUMENTED_ITEM
                    } else if (effEv == EvidenceVerificationState.EXPIRED) {
                        deficient += item.code
                        codes += AmlAdvisoryCode.EXPIRED_EVIDENCE
                    } else if (effEv != EvidenceVerificationState.VERIFIED_BY_USER) {
                        deficient += item.code
                        codes += AmlAdvisoryCode.UNVERIFIED_OR_MISSING_EVIDENCE
                    } else {
                        documentedVerifiedCount++
                    }
                }
                ChecklistItemState.NOT_APPLICABLE -> Unit
            }
        }

        if (d.checklist.isNotEmpty() && documentedVerifiedCount == 0) {
            codes += AmlAdvisoryCode.NO_VERIFIED_EVIDENCE
        }

        val reviewExpired = d.reviewDueDateIso != null && asOf.isAfter(LocalDate.parse(d.reviewDueDateIso))
        if (d.reviewDueDateIso == null) codes += AmlAdvisoryCode.REVIEW_DATE_MISSING
        else if (reviewExpired) codes += AmlAdvisoryCode.REVIEW_EXPIRED

        val amt = input.transactionAmountMinor
        val thr = input.userConfiguredThresholdMinor
        if (amt == null) codes += AmlAdvisoryCode.UNKNOWN_TRANSACTION_AMOUNT
        else if (thr == null) codes += AmlAdvisoryCode.NO_USER_THRESHOLD_CONFIGURED
        else if (amt >= thr) codes += AmlAdvisoryCode.USER_THRESHOLD_MET

        if (input.paymentRail.elevatedCashOrThirdPartyRisk) codes += AmlAdvisoryCode.ELEVATED_PAYMENT_RAIL
        if (input.crossBorder) codes += AmlAdvisoryCode.CROSS_BORDER_REVIEW

        val complete = d.checklist.isNotEmpty() &&
            documentedVerifiedCount > 0 &&
            deficient.isEmpty() &&
            !reviewExpired

        val escalate = AmlAdvisoryCode.COUNSEL_FLAG_EXISTS in codes ||
            input.paymentRail == PaymentRail.THIRD_PARTY_PAYER ||
            input.paymentRail == PaymentRail.SPLIT_STRUCTURED_PAYMENTS ||
            (input.paymentRail == PaymentRail.CASH_OR_EQUIVALENT && amt != null && thr != null && amt >= thr)

        return AmlAdvisoryResult(
            checklistComplete = complete,
            deficientItemCodes = deficient.toList(),
            advisoryCodes = codes.toList(),
            counselEscalationSuggested = escalate,
        )
    }

    const val INTERNAL_WORKFLOW_FOOTER = "Internal Workflow Record — Not a Statutory Filing"

    fun requiredItemsForProfile(profile: AmlTransactionProfile): List<KycItemCode> = when (profile) {
        AmlTransactionProfile.B2B_DOMESTIC -> listOf(
            KycItemCode.CERT_OF_INCORP,
            KycItemCode.RESALE_CERT,
            KycItemCode.AUTHORIZED_SIGNATORY_ID,
            KycItemCode.SANCTIONS_EXTERNAL_SCREENING_LOG,
        )
        AmlTransactionProfile.B2B_INTERNATIONAL -> listOf(
            KycItemCode.CERT_OF_INCORP,
            KycItemCode.RESALE_CERT,
            KycItemCode.UBO_DECLARATION,
            KycItemCode.AUTHORIZED_SIGNATORY_ID,
            KycItemCode.SANCTIONS_EXTERNAL_SCREENING_LOG,
        )
        AmlTransactionProfile.RETAIL_DOMESTIC -> listOf(
            KycItemCode.GOV_ID_VAULT_REF,
            KycItemCode.FORM_8300_EXTERNAL_REF,
            KycItemCode.SANCTIONS_EXTERNAL_SCREENING_LOG,
        )
        AmlTransactionProfile.RETAIL_INTERNATIONAL -> listOf(
            KycItemCode.GOV_ID_VAULT_REF,
            KycItemCode.UBO_DECLARATION,
            KycItemCode.FORM_8300_EXTERNAL_REF,
            KycItemCode.SANCTIONS_EXTERNAL_SCREENING_LOG,
        )
    }

    fun defaultScenarioChecklist(profile: AmlTransactionProfile): List<AmlScenarioChecklistItem> =
        requiredItemsForProfile(profile).map { code ->
            AmlScenarioChecklistItem(code = code, required = true, state = AmlDocItemState.MISSING)
        }

    fun detectExpiredChecklistItems(
        items: List<AmlScenarioChecklistItem>,
        asOfDateIso: String,
    ): List<KycItemCode> = items.filter { it.isExpiredAsOf(asOfDateIso) }.map { it.code }

    fun detectSnapshotStaleness(
        snapshot: AmlComplianceSnapshot,
        asOfDateIso: String,
    ): List<KycItemCode> = detectExpiredChecklistItems(snapshot.checklistItems, asOfDateIso)

    fun evaluateV2Compliance(
        input: AmlV2EvaluationInput,
        priorSnapshots: List<AmlComplianceSnapshot> = emptyList(),
    ): AmlV2EvaluationResult {
        input.session.requireValid(SessionScope.KYC_READ)
        require(input.tenderLegs.isNotEmpty()) { "At least one payment tender leg is required" }
        if (input.userOverallThresholdMinor != null) {
            require(input.userOverallThresholdMinor > 0L) { "Overall user threshold must be positive" }
        }
        val asOf = LocalDate.parse(input.asOfDateIso)
        val totalMinor = CheckedMoneyMath.sumExact(input.tenderLegs.map { it.amountMinor })
        val codes = LinkedHashSet<AmlAdvisoryCode>()
        val missingRequired = LinkedHashSet<KycItemCode>()
        val expiredItems = LinkedHashSet<KycItemCode>()
        val vaultRefs = LinkedHashSet<String>()

        if (input.dossier.items.isEmpty()) {
            codes += AmlAdvisoryCode.EMPTY_CHECKLIST
        }

        var attachedValidCount = 0
        input.dossier.items.forEach { item ->
            when (item.state) {
                AmlDocItemState.MISSING -> {
                    if (item.required) {
                        missingRequired += item.code
                        codes += AmlAdvisoryCode.MISSING_REQUIRED_DOCUMENT
                    }
                }
                AmlDocItemState.ATTACHED -> {
                    val ref = SensitiveFieldGuard.validateVaultRefFormat(item.vaultRef)
                    vaultRefs += ref
                    if (item.isExpiredAsOf(input.asOfDateIso)) {
                        expiredItems += item.code
                        codes += AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED
                    } else {
                        attachedValidCount++
                    }
                }
                AmlDocItemState.WAIVED -> {
                    codes += AmlAdvisoryCode.WAIVED_ITEM_RECORDED
                }
            }
        }

        if (input.dossier.items.isNotEmpty() && attachedValidCount == 0 && missingRequired.isEmpty()) {
            codes += AmlAdvisoryCode.NO_VERIFIED_EVIDENCE
        }

        if (input.tenderLegs.size > 1) {
            codes += AmlAdvisoryCode.SPLIT_TENDER_MULTI_RAIL
        }

        val triggeredRails = LinkedHashSet<PaymentRail>()
        input.tenderLegs.forEach { leg ->
            if (leg.rail.elevatedCashOrThirdPartyRisk) {
                codes += AmlAdvisoryCode.ELEVATED_PAYMENT_RAIL
            }
            if (leg.userRailThresholdMinor != null && leg.amountMinor >= leg.userRailThresholdMinor) {
                triggeredRails += leg.rail
                codes += AmlAdvisoryCode.USER_RAIL_THRESHOLD_EXCEEDED
            }
        }

        val overallThr = input.userOverallThresholdMinor
        if (overallThr == null && input.tenderLegs.all { it.userRailThresholdMinor == null } && !input.rollingWindow.enabled) {
            codes += AmlAdvisoryCode.NO_USER_THRESHOLD_CONFIGURED
        } else if (overallThr != null && totalMinor >= overallThr) {
            codes += AmlAdvisoryCode.USER_THRESHOLD_MET
        }

        var rollingPriorMinor = 0L
        if (input.rollingWindow.enabled) {
            val days = input.rollingWindow.windowDays!!
            val rollThr = input.rollingWindow.cumulativeThresholdMinor!!
            val cutoffDate = asOf.minusDays(days.toLong())
            priorSnapshots
                .filter { snap ->
                    snap.partyCodeRef == input.dossier.partyCodeRef &&
                        snap.currency.code == input.currency.code
                }
                .forEach { snap ->
                    val snapDate = runCatching {
                        Instant.parse(snap.recordedAtUtc).atZone(ZoneOffset.UTC).toLocalDate()
                    }.getOrElse { LocalDate.parse(snap.recordedAtUtc.take(10)) }
                    if (!snapDate.isBefore(cutoffDate) && !snapDate.isAfter(asOf)) {
                        rollingPriorMinor = CheckedMoneyMath.addExact(rollingPriorMinor, snap.totalAmountMinor)
                    }
                }
            val cumulative = CheckedMoneyMath.addExact(rollingPriorMinor, totalMinor)
            if (cumulative >= rollThr) {
                codes += AmlAdvisoryCode.USER_ROLLING_THRESHOLD_EXCEEDED
            }
        }
        val rollingCumulative = CheckedMoneyMath.addExact(rollingPriorMinor, totalMinor)

        if (input.dossier.transactionProfile.crossBorderDefault) {
            codes += AmlAdvisoryCode.CROSS_BORDER_REVIEW
        }

        val complete = input.dossier.items.isNotEmpty() &&
            missingRequired.isEmpty() &&
            expiredItems.isEmpty()

        val escalate = AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED in codes ||
            AmlAdvisoryCode.USER_RAIL_THRESHOLD_EXCEEDED in codes ||
            AmlAdvisoryCode.USER_ROLLING_THRESHOLD_EXCEEDED in codes ||
            input.tenderLegs.any { it.rail == PaymentRail.THIRD_PARTY_PAYER || it.rail == PaymentRail.SPLIT_STRUCTURED_PAYMENTS } ||
            (input.tenderLegs.any { it.rail == PaymentRail.CASH_OR_EQUIVALENT } &&
                (AmlAdvisoryCode.USER_THRESHOLD_MET in codes || AmlAdvisoryCode.USER_RAIL_THRESHOLD_EXCEEDED in codes))

        return AmlV2EvaluationResult(
            totalAmountMinor = totalMinor,
            rollingPriorMinor = rollingPriorMinor,
            rollingCumulativeMinor = rollingCumulative,
            checklistComplete = complete,
            missingRequiredCodes = missingRequired.toList(),
            expiredItemCodes = expiredItems.toList(),
            triggeredRailLegs = triggeredRails.toList(),
            advisoryCodes = codes.toList(),
            vaultRefs = vaultRefs.toList(),
            counselEscalationSuggested = escalate,
            recordedAtUtc = input.recordedAtUtc,
        )
    }

    /**
     * Hard-locks dossier completion: blocks marking a dossier USER_REVIEWED while ANY required
     * item is MISSING or ANY attached vault reference is expired, and requires a valid, non-expired
     * authenticated session with KYC_WRITE scope.
     */
    fun markScenarioDossierReviewed(
        session: AuthenticatedSession,
        dossier: AmlScenarioDossier,
        asOfDateIso: String,
    ): AmlScenarioDossier {
        session.requireValid(SessionScope.KYC_WRITE)
        require(dossier.items.isNotEmpty()) { "Cannot mark empty KYC dossier reviewed" }
        val missing = dossier.items.filter { it.required && it.state == AmlDocItemState.MISSING }
        if (missing.isNotEmpty()) {
            throw IllegalStateException(
                "Hard-lock blocked review: required document(s) still MISSING: ${missing.joinToString(", ") { it.code.name }}"
            )
        }
        val expired = detectExpiredChecklistItems(dossier.items, asOfDateIso)
        if (expired.isNotEmpty()) {
            throw IllegalStateException(
                "Hard-lock blocked review (${AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED.name}): expired document(s): ${expired.joinToString(", ") { it.name }}"
            )
        }
        return dossier.copy(status = KycDossierStatus.USER_REVIEWED)
    }

    /**
     * Produces a strictly non-PII plain-text clipboard audit snippet containing ONLY structured
     * codes, payment rail(s), amounts vs. user thresholds, advisory enum flags, vault pointers,
     * and UTC timestamp. Intended to be copied with ClipDescription.EXTRA_IS_SENSITIVE = true on API 33+.
     */
    fun formatNonPiiAuditSnippet(
        session: AuthenticatedSession,
        dossier: AmlScenarioDossier,
        currency: CurrencySpec,
        tenderLegs: List<PaymentTenderLeg>,
        userOverallThresholdMinor: Long?,
        rollingWindow: RollingWindowSpec,
        result: AmlV2EvaluationResult,
    ): String {
        session.requireValid(SessionScope.KYC_EXPORT)
        val railPart = tenderLegs.joinToString(" + ") { leg ->
            val thr = leg.userRailThresholdMinor?.let { " / thr ${currency.formatMinor(it)}" } ?: ""
            "${leg.rail.name}(${currency.formatMinor(leg.amountMinor)}$thr)"
        }
        val overallPart = userOverallThresholdMinor?.let { currency.formatMinor(it) } ?: "UNCONFIGURED"
        val rollingPart = if (rollingWindow.enabled) {
            " | Rolling(${rollingWindow.windowDays}d): ${currency.formatMinor(result.rollingCumulativeMinor)} vs ${currency.formatMinor(rollingWindow.cumulativeThresholdMinor!!)}"
        } else ""
        val flagsPart = result.advisoryCodes.joinToString(",").ifBlank { "NONE" }
        val vaultsPart = result.vaultRefs.joinToString(",").ifBlank { "NONE" }
        return buildString {
            appendLine("AML/KYC AUDIT SNIPPET [ZERO-PII]")
            appendLine("Party: ${dossier.partyCodeRef} | Juris: ${dossier.jurisdictionCode} | Scenario: ${dossier.transactionProfile.name} | Status: ${dossier.status.name}")
            appendLine("Rails: $railPart")
            appendLine("Total: ${currency.formatMinor(result.totalAmountMinor)} vs User Threshold: $overallPart$rollingPart")
            appendLine("Flags: $flagsPart")
            appendLine("Vault Refs: $vaultsPart")
            append("UTC: ${result.recordedAtUtc} | $INTERNAL_WORKFLOW_FOOTER")
        }
    }

    fun buildReviewedComplianceDossierExport(
        session: AuthenticatedSession,
        snapshot: AmlComplianceSnapshot,
        asOfDateIso: String,
        dealerCompanyName: String = "",
    ): AmlReviewedExportBundle {
        session.requireValid(SessionScope.KYC_EXPORT)
        val staleItems = detectSnapshotStaleness(snapshot, asOfDateIso)
        val allFlags = (snapshot.advisoryCodes + if (staleItems.isNotEmpty()) listOf(AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED) else emptyList()).distinct()

        val text = buildString {
            appendLine("MINERALATLAS REVIEWED COMPLIANCE DOSSIER (STRICT ZERO-PII)")
            if (dealerCompanyName.isNotBlank()) appendLine("Dealer Organization: ${dealerCompanyName.trim()}")
            appendLine("Snapshot ID: ${snapshot.id}")
            appendLine("Session ID: ${snapshot.sessionId} | Actor: ${session.actorId}")
            appendLine("Recorded UTC: ${snapshot.recordedAtUtc} | Evaluated As-Of: $asOfDateIso")
            appendLine("Party Code: ${snapshot.partyCodeRef} | Jurisdiction Code: ${snapshot.jurisdictionCode}")
            appendLine("Transaction Profile: ${snapshot.transactionProfile.name} (${snapshot.transactionProfile.label})")
            appendLine("Dossier Status: ${if (staleItems.isNotEmpty()) "EXPIRED_REVIEW_REQUIRED" else snapshot.dossierStatus.name}")
            appendLine("Total Amount: ${snapshot.currency.formatMinor(snapshot.totalAmountMinor)}")
            appendLine("User Overall Threshold: ${snapshot.userOverallThresholdMinor?.let { snapshot.currency.formatMinor(it) } ?: "Not Configured"}")
            if (snapshot.rollingWindowDays != null && snapshot.rollingCumulativeMinor != null) {
                appendLine("User Rolling Window (${snapshot.rollingWindowDays}d): ${snapshot.currency.formatMinor(snapshot.rollingCumulativeMinor)}")
            }
            appendLine("")
            appendLine("PAYMENT RAILS (SPLIT-TENDER):")
            snapshot.tenderLegs.forEachIndexed { idx, leg ->
                val thrStr = leg.userRailThresholdMinor?.let { " | User Rail Threshold: ${snapshot.currency.formatMinor(it)}" } ?: ""
                appendLine("  ${idx + 1}. ${leg.rail.name}: ${snapshot.currency.formatMinor(leg.amountMinor)}$thrStr")
            }
            appendLine("")
            appendLine("SCENARIO CHECKLIST:")
            snapshot.checklistItems.forEach { item ->
                val detail = when (item.state) {
                    AmlDocItemState.MISSING -> "MISSING"
                    AmlDocItemState.ATTACHED -> "ATTACHED (${item.vaultRef})" + (item.expiresOnIso?.let { " exp:$it" } ?: "") + (if (item.isExpiredAsOf(asOfDateIso)) " [EXPIRED]" else "")
                    AmlDocItemState.WAIVED -> "WAIVED (reason:${item.waiverReasonCode})"
                }
                appendLine("  - ${item.code.name}: $detail")
            }
            appendLine("")
            appendLine("TRIGGERED ADVISORY ENUM FLAGS: ${allFlags.joinToString(", ").ifBlank { "NONE" }}")
            appendLine("LINKED VAULT POINTERS: ${snapshot.vaultRefs.joinToString(", ").ifBlank { "NONE" }}")
            appendLine("")
            appendLine(DISCLAIMER)
            append(INTERNAL_WORKFLOW_FOOTER)
        }

        fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        val railsJson = snapshot.tenderLegs.joinToString(",") { leg ->
            val thr = leg.userRailThresholdMinor?.toString() ?: "null"
            """{"rail":"${leg.rail.name}","amountMinor":${leg.amountMinor},"userRailThresholdMinor":$thr}"""
        }
        val itemsJson = snapshot.checklistItems.joinToString(",") { item ->
            val vr = item.vaultRef?.let { "\"${esc(it)}\"" } ?: "null"
            val exp = item.expiresOnIso?.let { "\"${esc(it)}\"" } ?: "null"
            val wrc = item.waiverReasonCode?.let { "\"${esc(it)}\"" } ?: "null"
            """{"code":"${item.code.name}","required":${item.required},"state":"${item.state.name}","vaultRef":$vr,"expiresOnIso":$exp,"waiverReasonCode":$wrc}"""
        }
        val flagsJson = allFlags.joinToString(",") { "\"${it.name}\"" }
        val vaultsJson = snapshot.vaultRefs.joinToString(",") { "\"${esc(it)}\"" }
        val json = buildString {
            append("{")
            append("\"format\":\"mineralatlas_aml_reviewed_dossier_v2\",")
            append("\"snapshotId\":\"${esc(snapshot.id)}\",")
            append("\"sessionId\":\"${esc(snapshot.sessionId)}\",")
            append("\"recordedAtUtc\":\"${esc(snapshot.recordedAtUtc)}\",")
            append("\"asOfDateIso\":\"${esc(asOfDateIso)}\",")
            append("\"partyCodeRef\":\"${esc(snapshot.partyCodeRef)}\",")
            append("\"jurisdictionCode\":\"${esc(snapshot.jurisdictionCode)}\",")
            append("\"transactionProfile\":\"${snapshot.transactionProfile.name}\",")
            append("\"dossierStatus\":\"${snapshot.dossierStatus.name}\",")
            append("\"currency\":\"${snapshot.currency.code}\",")
            append("\"totalAmountMinor\":${snapshot.totalAmountMinor},")
            append("\"userOverallThresholdMinor\":${snapshot.userOverallThresholdMinor ?: "null"},")
            append("\"rollingWindowDays\":${snapshot.rollingWindowDays ?: "null"},")
            append("\"rollingCumulativeMinor\":${snapshot.rollingCumulativeMinor ?: "null"},")
            append("\"tenderLegs\":[$railsJson],")
            append("\"checklist\":[$itemsJson],")
            append("\"advisoryCodes\":[$flagsJson],")
            append("\"vaultRefs\":[$vaultsJson],")
            append("\"footerDisclaimer\":\"${esc(INTERNAL_WORKFLOW_FOOTER)}\"")
            append("}")
        }

        return AmlReviewedExportBundle(
            sessionId = snapshot.sessionId,
            recordedAtUtc = snapshot.recordedAtUtc,
            renderedText = text,
            renderedJson = json,
            footerDisclaimer = INTERNAL_WORKFLOW_FOOTER,
        )
    }

    fun renderRedactedAuditSummary(
        session: AuthenticatedSession,
        dossierId: String,
        result: AmlAdvisoryResult,
    ): String {
        session.requireValid(SessionScope.KYC_EXPORT)
        return buildString {
            appendLine("AML/KYC STRUCTURED AUDIT SUMMARY (ZERO FREE TEXT / ZERO PII)")
            appendLine("Dossier Ref: $dossierId | Complete: ${result.checklistComplete} | Counsel Escalation: ${result.counselEscalationSuggested}")
            appendLine("Deficient Codes: ${result.deficientItemCodes.joinToString(", ").ifBlank { "NONE" }}")
            appendLine("Advisory Codes: ${result.advisoryCodes.joinToString(", ").ifBlank { "NONE" }}")
            appendLine(DISCLAIMER)
        }
    }
}
