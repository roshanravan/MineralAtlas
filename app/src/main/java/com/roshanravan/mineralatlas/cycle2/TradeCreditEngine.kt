package com.roshanravan.mineralatlas.cycle2

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * ISOLATED CYCLE II HARDENED ENGINE — Track 8: Trade Credit & Counterparty Risk.
 *
 * Audit corrections implemented:
 * - Checked integer arithmetic (`CheckedMoneyMath`) with overflow protection.
 * - Unknown amounts, credit limits, and due dates preserved as `null` / UNKNOWN (never coerced to 0).
 * - Historically accurate as-of exposure (filters exposures by issuedDate <= asOf AND payments by paidDate <= asOf).
 * - Prevents principal reduction below recorded payments and enforces expected record version.
 * - Strict ExposureStatus transition state machine (terminal states reject payments & reopening).
 * - Atomic memo-to-invoice conversion without double-counting exposure.
 * - Explicit ISO-4217 currency precision (`CurrencySpec`) & strictly separate per-currency totals.
 */

enum class CreditHoldStatus { ACTIVE, REVIEW, HOLD }

enum class ExposureKind { MEMO, INVOICE }

enum class ExposureStatus(val isTerminal: Boolean) {
    MEMO_OPEN(false),
    MEMO_PARTIALLY_CONVERTED(false),
    CONVERTED_TO_INVOICE(true),
    CLOSED_RETURNED(true),
    OPEN(false),
    PARTIAL(false),
    PAID(true),
    DISPUTED(false),
    WRITTEN_OFF(true),
}

enum class AgingBucket(val label: String) {
    UNKNOWN_DUE_DATE("Unknown Due Date (Manual Review)"),
    CURRENT("Current (Not Past Due)"),
    DAYS_1_30("1–30 Days Past Due"),
    DAYS_31_60("31–60 Days Past Due"),
    DAYS_61_90("61–90 Days Past Due"),
    DAYS_90_PLUS("90+ Days Past Due"),
}

enum class OperationalRiskBand(val label: String) {
    INCOMPLETE_DATA("Incomplete Data — Manual Review Required"),
    LOW("Low Operational Exposure"),
    MODERATE("Moderate Exposure — Monitor"),
    ELEVATED("Elevated Exposure — Review Required"),
    HOLD_RECOMMENDED("Hold Recommended — Limit / Past-Due / Dispute"),
}

data class CreditProfile(
    val partyId: String,
    val partyLabel: String,
    val creditLimitMinor: Long?, // null = UNKNOWN (never coerced to 0!)
    val currency: CurrencySpec,
    val paymentTermsDays: Int?, // null = UNKNOWN
    val holdStatus: CreditHoldStatus = CreditHoldStatus.ACTIVE,
    val version: Long = 1L,
) {
    init {
        require(partyId.isNotBlank()) { "partyId required" }
        require(creditLimitMinor == null || creditLimitMinor >= 0L) { "creditLimitMinor must be non-negative or null" }
        require(paymentTermsDays == null || paymentTermsDays >= 0) { "paymentTermsDays must be non-negative or null" }
        require(version >= 1L)
    }
}

data class CreditPaymentRecord(
    val id: String,
    val exposureId: String,
    val amountMinor: Long,
    val currency: CurrencySpec,
    val paidDateIso: String,
    val reference: String = "",
) {
    init {
        require(id.isNotBlank() && exposureId.isNotBlank())
        require(amountMinor > 0L) { "Payment must be strictly positive" }
        LocalDate.parse(paidDateIso) // validate ISO date
    }
}

data class MemoConversionRecord(
    val id: String,
    val memoId: String,
    val invoiceId: String,
    val convertedMinor: Long,
    val convertedDateIso: String,
) {
    init {
        require(id.isNotBlank() && memoId.isNotBlank() && invoiceId.isNotBlank() && memoId != invoiceId)
        require(convertedMinor > 0L)
        LocalDate.parse(convertedDateIso)
    }
}

data class CreditExposureRecord(
    val id: String,
    val partyId: String,
    val tradeId: String? = null,
    val kind: ExposureKind = ExposureKind.INVOICE,
    val sourceMemoId: String? = null,
    val principalMinor: Long?, // null = UNKNOWN principal (never coerced to 0!)
    val currency: CurrencySpec,
    val issuedDateIso: String,
    val dueDateIso: String?, // null = UNKNOWN due date
    val status: ExposureStatus = if (kind == ExposureKind.MEMO) ExposureStatus.MEMO_OPEN else ExposureStatus.OPEN,
    val payments: List<CreditPaymentRecord> = emptyList(),
    val conversions: List<MemoConversionRecord> = emptyList(),
    val version: Long = 1L,
) {
    init {
        require(id.isNotBlank() && partyId.isNotBlank())
        require(sourceMemoId == null || sourceMemoId != id) { "sourceMemoId cannot self-reference" }
        require(principalMinor == null || principalMinor > 0L) { "principalMinor must be > 0 or null (unknown)" }
        val issued = LocalDate.parse(issuedDateIso)
        if (dueDateIso != null) {
            require(!LocalDate.parse(dueDateIso).isBefore(issued)) { "dueDateIso cannot precede issuedDateIso" }
        }
        require(version >= 1L)
        var paidSum = 0L
        payments.forEach { p ->
            require(p.currency == currency) { "Payment currency mismatch (${p.currency.code} != ${currency.code})" }
            require(!LocalDate.parse(p.paidDateIso).isBefore(issued)) { "Payment date cannot precede issuedDateIso" }
            paidSum = CheckedMoneyMath.addExact(paidSum, p.amountMinor)
        }
        var convSum = 0L
        conversions.forEach { c ->
            require(c.memoId == id) { "Conversion memoId mismatch" }
            require(!LocalDate.parse(c.convertedDateIso).isBefore(issued)) { "Conversion date cannot precede issuedDateIso" }
            convSum = CheckedMoneyMath.addExact(convSum, c.convertedMinor)
        }
        if (principalMinor != null) {
            require(CheckedMoneyMath.addExact(paidSum, convSum) <= principalMinor) {
                "Cumulative payments ($paidSum) + conversions ($convSum) exceed principal ($principalMinor)"
            }
        } else {
            require(payments.isEmpty() && conversions.isEmpty()) { "Cannot attach payments/conversions while principal is unknown" }
        }
        if (status == ExposureStatus.PAID) {
            require(principalMinor != null && paidSum == principalMinor) {
                "Exposure cannot have status PAID unless outstanding balance is exactly zero (paid=$paidSum, principal=$principalMinor)"
            }
        }
    }

    val paidMinor: Long get() = CheckedMoneyMath.sumExact(payments.map { it.amountMinor })
    val convertedMinorTotal: Long get() = CheckedMoneyMath.sumExact(conversions.map { it.convertedMinor })

    fun paidAsOf(asOfDateIso: String): Long {
        val asOf = LocalDate.parse(asOfDateIso)
        return CheckedMoneyMath.sumExact(
            payments.filter { !LocalDate.parse(it.paidDateIso).isAfter(asOf) }.map { it.amountMinor },
        )
    }

    fun convertedAsOf(asOfDateIso: String): Long {
        val asOf = LocalDate.parse(asOfDateIso)
        return CheckedMoneyMath.sumExact(
            conversions.filter { !LocalDate.parse(it.convertedDateIso).isAfter(asOf) }.map { it.convertedMinor },
        )
    }

    /**
     * Historically accurate outstanding principal as of `asOfDateIso`.
     * Properly reconstructs partial and full memo->invoice conversions on every historical date
     * (before conversion date: memo carries full amount; on/after conversion date: memo drops by convertedMinor
     * and the linked invoice carries convertedMinor -> ZERO double-counting at any historical point!).
     */
    fun outstandingAsOf(asOfDateIso: String): Long? {
        val asOf = LocalDate.parse(asOfDateIso)
        if (LocalDate.parse(issuedDateIso).isAfter(asOf)) return 0L
        if (status == ExposureStatus.CLOSED_RETURNED || status == ExposureStatus.WRITTEN_OFF) return 0L
        val prin = principalMinor ?: return null
        val settled = CheckedMoneyMath.addExact(paidAsOf(asOfDateIso), convertedAsOf(asOfDateIso))
        return CheckedMoneyMath.subtractExact(prin, settled)
    }
}

data class MemoToInvoiceConversion(
    val updatedMemo: CreditExposureRecord,
    val createdInvoice: CreditExposureRecord,
    val receipt: OperationReceipt,
)

data class CreditPortfolioAssessment(
    val partyId: String,
    val currency: CurrencySpec,
    val creditLimitMinor: Long?, // null = UNKNOWN
    val totalKnownOutstandingMinor: Long,
    val availableCreditMinor: Long?, // null if limit unknown
    val overLimitMinor: Long?, // null if limit unknown
    val utilizationBp: Int?, // null if limit unknown or zero
    val agingTotalsMinor: Map<AgingBucket, Long>,
    val maxDaysPastDue: Long,
    val disputedOutstandingMinor: Long,
    val unknownPrincipalCount: Int,
    val unknownDueDateCount: Int,
    val riskBand: OperationalRiskBand,
    val advisoryReasons: List<String>,
    val disclaimer: String = TradeCreditEngine.DISCLAIMER,
)

object TradeCreditEngine {

    const val DISCLAIMER =
        "Internal operational credit & exposure tracking only — NOT a credit bureau rating, " +
            "underwriting approval, collection notice, or financial/legal advice."

    private val ALLOWED_TRANSITIONS: Map<ExposureStatus, Set<ExposureStatus>> = mapOf(
        ExposureStatus.MEMO_OPEN to setOf(ExposureStatus.MEMO_PARTIALLY_CONVERTED, ExposureStatus.CONVERTED_TO_INVOICE, ExposureStatus.CLOSED_RETURNED, ExposureStatus.DISPUTED),
        ExposureStatus.MEMO_PARTIALLY_CONVERTED to setOf(ExposureStatus.CONVERTED_TO_INVOICE, ExposureStatus.CLOSED_RETURNED, ExposureStatus.DISPUTED),
        ExposureStatus.OPEN to setOf(ExposureStatus.PARTIAL, ExposureStatus.PAID, ExposureStatus.DISPUTED, ExposureStatus.WRITTEN_OFF),
        ExposureStatus.PARTIAL to setOf(ExposureStatus.PAID, ExposureStatus.DISPUTED, ExposureStatus.WRITTEN_OFF),
        ExposureStatus.DISPUTED to setOf(ExposureStatus.OPEN, ExposureStatus.PARTIAL, ExposureStatus.PAID, ExposureStatus.WRITTEN_OFF, ExposureStatus.CLOSED_RETURNED),
        ExposureStatus.CONVERTED_TO_INVOICE to emptySet(),
        ExposureStatus.CLOSED_RETURNED to emptySet(),
        ExposureStatus.PAID to emptySet(),
        ExposureStatus.WRITTEN_OFF to emptySet(),
    )

    fun canTransition(from: ExposureStatus, to: ExposureStatus): Boolean =
        from == to || to in (ALLOWED_TRANSITIONS[from] ?: emptySet())

    fun transitionStatus(
        exposure: CreditExposureRecord,
        target: ExposureStatus,
        expectedVersion: Long,
    ): CreditExposureRecord {
        if (exposure.version != expectedVersion) {
            throw OptimisticConcurrencyException("Expected version $expectedVersion, actual ${exposure.version} for ${exposure.id}")
        }
        require(canTransition(exposure.status, target)) {
            "Invalid exposure status transition: ${exposure.status} -> $target"
        }
        if (target == ExposureStatus.PAID) {
            val prin = requireNotNull(exposure.principalMinor) { "Cannot mark PAID with unknown principal" }
            require(exposure.paidMinor == prin) { "Cannot mark PAID unless paidMinor ($exposure.paidMinor) == principalMinor ($prin)" }
        }
        return exposure.copy(status = target, version = CheckedMoneyMath.addExact(exposure.version, 1L))
    }

    fun updatePrincipal(
        exposure: CreditExposureRecord,
        newPrincipalMinor: Long,
        expectedVersion: Long,
    ): CreditExposureRecord {
        if (exposure.version != expectedVersion) {
            throw OptimisticConcurrencyException("Expected version $expectedVersion, actual ${exposure.version} for ${exposure.id}")
        }
        require(!exposure.status.isTerminal) { "Cannot modify principal on terminal exposure ${exposure.id} (${exposure.status})" }
        require(newPrincipalMinor > 0L) { "New principal must be > 0" }
        val alreadySettled = CheckedMoneyMath.addExact(exposure.paidMinor, exposure.convertedMinorTotal)
        require(newPrincipalMinor >= alreadySettled) {
            "Cannot reduce principal ($newPrincipalMinor) below recorded payments + conversions ($alreadySettled)"
        }
        val nextStatus = when {
            exposure.kind == ExposureKind.INVOICE && newPrincipalMinor == exposure.paidMinor -> ExposureStatus.PAID
            exposure.kind == ExposureKind.MEMO && newPrincipalMinor == exposure.convertedMinorTotal -> ExposureStatus.CONVERTED_TO_INVOICE
            else -> exposure.status
        }
        return exposure.copy(
            principalMinor = newPrincipalMinor,
            status = nextStatus,
            version = CheckedMoneyMath.addExact(exposure.version, 1L),
        )
    }

    fun classifyAging(dueDateIso: String?, asOfDateIso: String): Pair<AgingBucket, Long> {
        if (dueDateIso.isNullOrBlank()) return AgingBucket.UNKNOWN_DUE_DATE to 0L
        val due = LocalDate.parse(dueDateIso)
        val asOf = LocalDate.parse(asOfDateIso)
        val daysPastDue = ChronoUnit.DAYS.between(due, asOf).coerceAtLeast(0L)
        val bucket = when {
            daysPastDue == 0L -> AgingBucket.CURRENT
            daysPastDue <= 30L -> AgingBucket.DAYS_1_30
            daysPastDue <= 60L -> AgingBucket.DAYS_31_60
            daysPastDue <= 90L -> AgingBucket.DAYS_61_90
            else -> AgingBucket.DAYS_90_PLUS
        }
        return bucket to daysPastDue
    }

    fun applyPayment(
        exposure: CreditExposureRecord,
        payment: CreditPaymentRecord,
        expectedVersion: Long,
    ): CreditExposureRecord {
        if (exposure.version != expectedVersion) {
            throw OptimisticConcurrencyException("Expected version $expectedVersion, actual ${exposure.version} for ${exposure.id}")
        }
        require(payment.exposureId == exposure.id) { "Exposure ID mismatch" }
        require(payment.currency == exposure.currency) { "Currency mismatch (${payment.currency.code} != ${exposure.currency.code})" }
        val prior = exposure.payments.find { it.id == payment.id }
        if (prior != null) {
            if (prior != payment) throw ConflictingOperationReplayException("Conflicting replay for payment ${payment.id}")
            return exposure
        }
        require(!exposure.status.isTerminal) { "Cannot record payment on terminal exposure (${exposure.status})" }
        require(exposure.kind == ExposureKind.INVOICE || exposure.status == ExposureStatus.DISPUTED) {
            "Convert open memo to invoice before recording settlement payments"
        }
        val prin = requireNotNull(exposure.principalMinor) { "Cannot apply payment while principal is unknown" }
        require(!LocalDate.parse(payment.paidDateIso).isBefore(LocalDate.parse(exposure.issuedDateIso))) {
            "Payment date ${payment.paidDateIso} precedes issuedDate ${exposure.issuedDateIso}"
        }
        val newPaid = CheckedMoneyMath.addExact(exposure.paidMinor, payment.amountMinor)
        require(newPaid <= prin) { "Payment ($newPaid) exceeds principal ($prin)" }
        val nextStatus = when {
            newPaid == prin -> ExposureStatus.PAID
            exposure.status == ExposureStatus.DISPUTED -> ExposureStatus.DISPUTED
            else -> ExposureStatus.PARTIAL
        }
        return exposure.copy(
            payments = exposure.payments + payment,
            status = nextStatus,
            version = CheckedMoneyMath.addExact(exposure.version, 1L),
        )
    }

    /**
     * Atomic full OR partial memo-to-invoice conversion without double-counting exposure.
     * Supports partial conversion (`convertPrincipalMinor < remaining`) leaving memo `MEMO_PARTIALLY_CONVERTED`
     * AND full conversion (`convertPrincipalMinor == remaining`) transitioning memo to `CONVERTED_TO_INVOICE`.
     */
    fun planMemoToInvoiceConversion(
        memo: CreditExposureRecord,
        invoiceId: String,
        invoiceIssuedDateIso: String,
        invoiceDueDateIso: String?,
        operationId: String,
        expectedMemoVersion: Long,
        convertPrincipalMinor: Long? = null, // null = full remaining memo principal
    ): MemoToInvoiceConversion {
        require(memo.kind == ExposureKind.MEMO) { "Source exposure ${memo.id} is not a MEMO" }
        require(memo.status == ExposureStatus.MEMO_OPEN || memo.status == ExposureStatus.MEMO_PARTIALLY_CONVERTED) {
            "Only open/partially-converted memos can convert (current: ${memo.status})"
        }
        if (memo.version != expectedMemoVersion) {
            throw OptimisticConcurrencyException("Expected memo version $expectedMemoVersion, actual ${memo.version}")
        }
        require(invoiceId.isNotBlank() && invoiceId != memo.id) { "Distinct invoiceId required" }
        val totalPrin = requireNotNull(memo.principalMinor) { "Cannot convert memo with unknown principal" }
        val remainingMemo = CheckedMoneyMath.subtractExact(totalPrin, memo.convertedMinorTotal)
        val amtToConvert = convertPrincipalMinor ?: remainingMemo
        require(amtToConvert > 0L && amtToConvert <= remainingMemo) {
            "Conversion amount ($amtToConvert) must be in 1..$remainingMemo"
        }
        val convLink = MemoConversionRecord(
            id = "mconv_${operationId}",
            memoId = memo.id,
            invoiceId = invoiceId,
            convertedMinor = amtToConvert,
            convertedDateIso = invoiceIssuedDateIso,
        )
        val nextStatus = if (amtToConvert == remainingMemo) {
            ExposureStatus.CONVERTED_TO_INVOICE
        } else {
            ExposureStatus.MEMO_PARTIALLY_CONVERTED
        }
        val updatedMemo = memo.copy(
            status = nextStatus,
            conversions = memo.conversions + convLink,
            version = CheckedMoneyMath.addExact(memo.version, 1L),
        )
        val invoice = CreditExposureRecord(
            id = invoiceId,
            partyId = memo.partyId,
            tradeId = memo.tradeId,
            kind = ExposureKind.INVOICE,
            sourceMemoId = memo.id,
            principalMinor = amtToConvert,
            currency = memo.currency,
            issuedDateIso = invoiceIssuedDateIso,
            dueDateIso = invoiceDueDateIso,
            status = ExposureStatus.OPEN,
            payments = emptyList(),
            version = 1L,
        )
        val hash = CheckedMoneyMath.sha256Hex("convert|${memo.id}|$invoiceId|$invoiceIssuedDateIso|${invoiceDueDateIso.orEmpty()}|$amtToConvert")
        return MemoToInvoiceConversion(
            updatedMemo = updatedMemo,
            createdInvoice = invoice,
            receipt = OperationReceipt(operationId = operationId, domain = "credit_memo_convert", payloadSha256 = hash),
        )
    }

    fun evaluatePartyExposure(
        profile: CreditProfile,
        exposures: List<CreditExposureRecord>,
        asOfDateIso: String,
        proposedAdditionalMinor: Long = 0L,
    ): CreditPortfolioAssessment {
        require(proposedAdditionalMinor >= 0L)
        LocalDate.parse(asOfDateIso)
        val partyExposures = exposures.filter { it.partyId == profile.partyId }
        partyExposures.forEach { e ->
            require(e.currency == profile.currency) {
                "Mixed currency exposure (${e.currency.code} vs ${profile.currency.code}) must be evaluated separately."
            }
        }

        val aging = linkedMapOf<AgingBucket, Long>().apply {
            AgingBucket.entries.forEach { put(it, 0L) }
        }
        var totalKnownOutstanding = 0L
        var maxPastDue = 0L
        var disputedMinor = 0L
        var unknownPrincipalCount = 0
        var unknownDueDateCount = 0

        partyExposures.forEach { e ->
            val rem = e.outstandingAsOf(asOfDateIso)
            if (rem == null) {
                unknownPrincipalCount++
                if (e.dueDateIso == null) unknownDueDateCount++
            } else if (rem > 0L) {
                totalKnownOutstanding = CheckedMoneyMath.addExact(totalKnownOutstanding, rem)
                val (bucket, dpd) = classifyAging(e.dueDateIso, asOfDateIso)
                if (bucket == AgingBucket.UNKNOWN_DUE_DATE) unknownDueDateCount++
                aging[bucket] = CheckedMoneyMath.addExact(aging[bucket] ?: 0L, rem)
                if (dpd > maxPastDue) maxPastDue = dpd
                if (e.status == ExposureStatus.DISPUTED) {
                    disputedMinor = CheckedMoneyMath.addExact(disputedMinor, rem)
                }
            }
        }

        val projectedKnown = CheckedMoneyMath.addExact(totalKnownOutstanding, proposedAdditionalMinor)
        val limit = profile.creditLimitMinor
        val available: Long?
        val overLimit: Long?
        val utilBp: Int?
        if (limit == null) {
            available = null
            overLimit = null
            utilBp = null
        } else {
            available = if (projectedKnown >= limit) 0L else CheckedMoneyMath.subtractExact(limit, projectedKnown)
            overLimit = if (projectedKnown > limit) CheckedMoneyMath.subtractExact(projectedKnown, limit) else 0L
            utilBp = if (limit == 0L) {
                null
            } else {
                BigDecimal.valueOf(projectedKnown)
                    .multiply(BigDecimal.valueOf(10_000L))
                    .divide(BigDecimal.valueOf(limit), 0, RoundingMode.HALF_UP)
                    .intValueExact()
            }
        }

        val reasons = mutableListOf<String>()
        if (profile.holdStatus == CreditHoldStatus.HOLD) reasons += "Manual credit HOLD active on counterparty profile."
        if (limit == null) reasons += "Credit limit is UNKNOWN (not assumed zero); manual underwriting review required."
        if (unknownPrincipalCount > 0) reasons += "$unknownPrincipalCount active exposure(s) have UNKNOWN principal; totals reflect known balances only."
        if (unknownDueDateCount > 0) reasons += "$unknownDueDateCount active exposure(s) have UNKNOWN due date."
        if (overLimit != null && overLimit > 0L) reasons += "Projected exposure exceeds limit by ${profile.currency.formatMinor(overLimit)}."
        if (disputedMinor > 0L) reasons += "Disputed balance outstanding: ${profile.currency.formatMinor(disputedMinor)}."
        if (maxPastDue > 60L) reasons += "Severe delinquency: $maxPastDue days past due."
        else if (maxPastDue > 30L) reasons += "Past-due balance: $maxPastDue days past due."
        else if (maxPastDue > 0L) reasons += "Balance is $maxPastDue days past due (1–30 bucket)."
        if (utilBp != null && utilBp >= 8000 && (overLimit == null || overLimit == 0L)) {
            reasons += "High utilization (${utilBp / 100.0}%)."
        }

        val band = when {
            profile.holdStatus == CreditHoldStatus.HOLD || (overLimit != null && overLimit > 0L) || maxPastDue > 60L || disputedMinor > 0L ->
                OperationalRiskBand.HOLD_RECOMMENDED
            limit == null || unknownPrincipalCount > 0 ->
                OperationalRiskBand.INCOMPLETE_DATA
            profile.holdStatus == CreditHoldStatus.REVIEW || maxPastDue > 30L || (utilBp != null && utilBp >= 8000) ->
                OperationalRiskBand.ELEVATED
            maxPastDue > 0L || (utilBp != null && utilBp >= 5000) ->
                OperationalRiskBand.MODERATE
            else ->
                OperationalRiskBand.LOW
        }

        return CreditPortfolioAssessment(
            partyId = profile.partyId,
            currency = profile.currency,
            creditLimitMinor = limit,
            totalKnownOutstandingMinor = totalKnownOutstanding,
            availableCreditMinor = available,
            overLimitMinor = overLimit,
            utilizationBp = utilBp,
            agingTotalsMinor = aging,
            maxDaysPastDue = maxPastDue,
            disputedOutstandingMinor = disputedMinor,
            unknownPrincipalCount = unknownPrincipalCount,
            unknownDueDateCount = unknownDueDateCount,
            riskBand = band,
            advisoryReasons = reasons,
        )
    }

    /** Evaluates multi-currency exposures strictly separated by currency (never sums USD + EUR + JPY). */
    fun evaluateSeparateCurrencyTotals(exposures: List<CreditExposureRecord>, asOfDateIso: String): MultiCurrencyTotals {
        val map = LinkedHashMap<CurrencySpec, Long>()
        exposures.forEach { e ->
            val rem = e.outstandingAsOf(asOfDateIso)
            if (rem != null && rem > 0L) {
                map[e.currency] = CheckedMoneyMath.addExact(map[e.currency] ?: 0L, rem)
            }
        }
        return MultiCurrencyTotals(map)
    }
}
