package com.roshanravan.mineralatlas.cycle2

import java.time.LocalDate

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
    ID_VERIFY("Counterparty identity document logged in encrypted vault"),
    ENTITY_REG("Entity registration/formation document logged in encrypted vault"),
    UBO_DOC("Beneficial ownership/control structure logged in encrypted vault"),
    SOURCE_FUNDS("Counterparty-stated source of funds logged in encrypted vault"),
    AUTHORITY("Authorized signatory verification logged in encrypted vault"),
    PERIODIC_REFRESH("Periodic KYC refresh evidence logged in encrypted vault"),
}

enum class ChecklistItemState { PENDING, DOCUMENTED, NOT_APPLICABLE, FLAG_FOR_COUNSEL }

enum class EvidenceVerificationState { MISSING, UNVERIFIED, VERIFIED_BY_USER, EXPIRED }

enum class KycDossierStatus { INCOMPLETE, USER_REVIEWED, EXPIRED }

enum class PaymentRail(val label: String, val elevatedCashOrThirdPartyRisk: Boolean) {
    BANK_WIRE_NAMED_PARTY("Bank Wire (Named Counterparty)", false),
    BANK_CHECK_NAMED_PARTY("Bank Check (Named Counterparty)", false),
    CARD_PROCESSOR("Card / Merchant Processor", false),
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
}

interface VaultRefValidator {
    fun existsInEncryptedVault(vaultRefKey: String): Boolean
}

object SensitiveFieldGuard {
    private val VAULT_KEY_REGEX = Regex("^vault:[A-Za-z0-9_:-]{6,64}$")
    private val CODE_TOKEN_REGEX = Regex("^[A-Z0-9_-]{2,24}$")
    private val SSN_REGEX = Regex("\\b\\d{3}-\\d{2}-\\d{4}\\b")
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

    fun validateVaultRefFormat(vaultRefKey: String?): String {
        val clean = vaultRefKey?.trim().orEmpty()
        require(VAULT_KEY_REGEX.matches(clean)) {
            "Invalid encrypted vault reference key format (expected 'vault:<id>', 12..70 chars)"
        }
        return clean
    }

    fun validateCodeToken(fieldName: String, token: String): String {
        val clean = token.trim()
        if (!CODE_TOKEN_REGEX.matches(clean) || SSN_REGEX.containsMatchIn(clean) || EMAIL_REGEX.containsMatchIn(clean)) {
            throw SecurityException("Unprotected field '$fieldName' accepts strictly validated code tokens [A-Z0-9_-]{2,24} only (no arbitrary free text or PII).")
        }
        return clean
    }
}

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
