package com.roshanravan.mineralatlas.cycle2

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * ISOLATED CYCLE II HARDENED ENGINE — Track 9: Brokerage & Trade Contract.
 *
 * Audit corrections implemented:
 * - Deterministic largest-remainder (Hamilton) commission split allocation (e.g., 2 cents split
 *   30/30/30/10% -> exact payouts 1, 1, 0, 0; sum ALWAYS == totalCommissionMinor).
 * - Progressive (marginal slice) AND Whole-Amount (cliff bracket) commission tiers implemented separately.
 * - Signed settlement balances with ZERO silent clamping of negative seller net proceeds (explicit deficit flag).
 * - Settlement blocked unless split allocations total 10000 bp (100.00%) AND settlement evidence is recorded.
 * - Append-only agreement revision history, review trail, settlement evidence, and optimistic versioning.
 * - Checked integer arithmetic (`CheckedMoneyMath`) + explicit currency precision (`CurrencySpec`).
 */

enum class DealType(val label: String) {
    BROKERAGE_MANDATE("Brokerage Mandate (Draft)"),
    PURCHASE_MEMO("Purchase Deal Memo (Draft)"),
    SALE_AGREEMENT_DRAFT("Sale Terms Summary (Draft)"),
    JOINT_VENTURE_MEMO("Joint-Venture Split Memo (Draft)"),
}

enum class DealStatus { DRAFT, ACTIVE, SETTLED, CANCELLED }

enum class CommissionPayer(val label: String) { SELLER("Seller Pays"), BUYER("Buyer Pays"), SPLIT("Split 50/50") }

enum class CommissionRounding(val mode: RoundingMode) {
    HALF_UP(RoundingMode.HALF_UP),
    HALF_EVEN(RoundingMode.HALF_EVEN),
    FLOOR(RoundingMode.FLOOR),
}

data class CommissionTierBracket(
    val upToMinorInclusive: Long?, // null = unbounded top tier
    val rateBp: Int,
) {
    init {
        require(upToMinorInclusive == null || upToMinorInclusive > 0L) { "Bracket ceiling must be > 0 or null" }
        require(rateBp in 0..10_000) { "Bracket rate must be 0..10000 bp" }
    }
}

sealed class CommissionSchedule {
    data class Flat(val rateBp: Int) : CommissionSchedule() {
        init { require(rateBp in 0..10_000) }
    }

    /** Marginal progressive slices: each slice of gross amount pays that slice's bracket rate. */
    data class Progressive(val brackets: List<CommissionTierBracket>) : CommissionSchedule() {
        init { validateBrackets(brackets) }
    }

    /** Whole-amount cliff schedule: entire gross amount pays the single bracket rate matching grossMinor. */
    data class WholeAmount(val brackets: List<CommissionTierBracket>) : CommissionSchedule() {
        init { validateBrackets(brackets) }
    }

    companion object {
        private fun validateBrackets(brackets: List<CommissionTierBracket>) {
            require(brackets.isNotEmpty()) { "At least one commission bracket required" }
            var prev = 0L
            brackets.forEachIndexed { idx, b ->
                val cap = b.upToMinorInclusive
                if (idx < brackets.lastIndex) {
                    require(cap != null && cap > prev) { "Non-final brackets must have strictly increasing finite ceilings" }
                    prev = cap
                } else {
                    require(cap == null || cap > prev) { "Final bracket ceiling must exceed previous ceiling or be unbounded" }
                }
            }
        }
    }
}

data class BrokerSplitShare(
    val recipientPartyId: String,
    val recipientLabel: String,
    val shareBp: Int,
) {
    init {
        require(recipientPartyId.isNotBlank())
        require(shareBp in 1..10_000) { "Split share must be 1..10000 bp" }
    }
}

data class AgreementRevision(
    val agreementVersion: Int,
    val summaryText: String,
    val reviewedBy: String,
    val reviewedAtIso: String,
) {
    init {
        require(agreementVersion >= 1 && summaryText.isNotBlank() && reviewedBy.isNotBlank() && reviewedAtIso.isNotBlank())
    }
}

data class SettlementEvidenceRecord(
    val id: String,
    val evidenceKind: String,
    val reference: String,
    val amountMinor: Long,
    val currency: CurrencySpec,
    val recordedAtIso: String,
) {
    init {
        require(id.isNotBlank() && evidenceKind.isNotBlank() && reference.isNotBlank() && recordedAtIso.isNotBlank())
    }
}

data class BrokerageDealInput(
    val dealId: String,
    val itemTitle: String,
    val dealType: DealType,
    val sellerPartyId: String,
    val sellerLabel: String,
    val buyerPartyId: String?,
    val buyerLabel: String,
    val grossMinor: Long,
    val currency: CurrencySpec,
    val schedule: CommissionSchedule,
    val commissionPayer: CommissionPayer,
    val sellerExpensesMinor: Long = 0L,
    val buyerExpensesMinor: Long = 0L,
    val splits: List<BrokerSplitShare>,
    val rounding: CommissionRounding = CommissionRounding.HALF_UP,
    val status: DealStatus = DealStatus.DRAFT,
    val agreementRevisions: List<AgreementRevision> = emptyList(),
    val settlementEvidence: List<SettlementEvidenceRecord> = emptyList(),
    val version: Long = 1L,
    val nonLegalAcknowledged: Boolean = true,
) {
    init {
        require(dealId.isNotBlank() && sellerPartyId.isNotBlank())
        require(buyerPartyId == null || buyerPartyId != sellerPartyId) { "Seller and buyer must be distinct parties" }
        require(grossMinor >= 0L && sellerExpensesMinor >= 0L && buyerExpensesMinor >= 0L)
        require(version >= 1L)
        require(nonLegalAcknowledged) { "Non-legal operational disclaimer acknowledgment is required" }
        val totalSplitBp = splits.sumOf { it.shareBp }
        require(totalSplitBp <= 10_000) { "Splits cannot exceed 10000 bp (got $totalSplitBp)" }
        settlementEvidence.forEach { ev ->
            require(ev.currency == currency) { "Settlement evidence currency mismatch (${ev.currency.code} != ${currency.code})" }
            require(ev.amountMinor >= 0L) { "Settlement evidence amount must be non-negative" }
        }
        if (status == DealStatus.SETTLED) {
            require(totalSplitBp == 10_000) { "Settled deal requires complete 10000 bp split allocation" }
            require(settlementEvidence.isNotEmpty()) { "Settled deal requires recorded settlement evidence" }
        }
    }
}

data class BrokerPayoutLine(
    val recipientPartyId: String,
    val recipientLabel: String,
    val shareBp: Int,
    val amountMinor: Long,
)

data class BrokerageCalculationResult(
    val grossMinor: Long,
    val totalCommissionMinor: Long,
    val sellerCommissionMinor: Long,
    val buyerCommissionMinor: Long,
    val sellerNetProceedsMinor: Long, // SIGNED — never silently clamped to 0!
    val sellerHasDeficitBalance: Boolean,
    val buyerTotalPayableMinor: Long,
    val brokerPayouts: List<BrokerPayoutLine>,
    val allocationComplete: Boolean,
    val currency: CurrencySpec,
    val disclaimer: String = BrokerageContractEngine.NON_LEGAL_DISCLAIMER,
)

object BrokerageContractEngine {

    const val NON_LEGAL_DISCLAIMER =
        "OPERATIONAL WORKSHEET ONLY — NOT a legally binding brokerage agreement, purchase contract, " +
            "escrow instruction, or legal advice. Have qualified legal counsel draft and review binding contracts for your jurisdiction."

    fun computeCommissionMinor(
        grossMinor: Long,
        schedule: CommissionSchedule,
        rounding: CommissionRounding = CommissionRounding.HALF_UP,
    ): Long {
        require(grossMinor >= 0L)
        return when (schedule) {
            is CommissionSchedule.Flat ->
                CheckedMoneyMath.applyBasisPointsExact(grossMinor, schedule.rateBp, rounding.mode)

            is CommissionSchedule.Progressive -> {
                var remaining = grossMinor
                var prevCeiling = 0L
                var totalScaledNumerator = BigDecimal.ZERO
                for (bracket in schedule.brackets) {
                    if (remaining <= 0L) break
                    val sliceWidth = if (bracket.upToMinorInclusive == null) {
                        remaining
                    } else {
                        minOf(remaining, CheckedMoneyMath.subtractExact(bracket.upToMinorInclusive, prevCeiling))
                    }
                    totalScaledNumerator = totalScaledNumerator.add(
                        BigDecimal.valueOf(sliceWidth).multiply(BigDecimal.valueOf(bracket.rateBp.toLong())),
                    )
                    remaining = CheckedMoneyMath.subtractExact(remaining, sliceWidth)
                    if (bracket.upToMinorInclusive != null) prevCeiling = bracket.upToMinorInclusive
                }
                require(remaining == 0L) { "Gross amount exceeds finite progressive commission brackets; add an unbounded top tier" }
                totalScaledNumerator.divide(BigDecimal.valueOf(10_000L), 0, rounding.mode).longValueExact()
            }

            is CommissionSchedule.WholeAmount -> {
                val matched = schedule.brackets.firstOrNull { b ->
                    b.upToMinorInclusive == null || grossMinor <= b.upToMinorInclusive
                } ?: throw IllegalArgumentException("Gross amount $grossMinor exceeds finite whole-amount brackets")
                CheckedMoneyMath.applyBasisPointsExact(grossMinor, matched.rateBp, rounding.mode)
            }
        }
    }

    /**
     * Deterministic Largest-Remainder (Hamilton) exact reconciliation.
     * Invariant: sum(payouts) == totalCommissionMinor ALWAYS when splits sum to 10000 bp.
     * Tie-breaker order: (1) largest exact remainder, (2) largest shareBp, (3) deterministic input index.
     */
    fun allocateCommissionLargestRemainder(
        totalCommissionMinor: Long,
        splits: List<BrokerSplitShare>,
    ): List<BrokerPayoutLine> {
        require(totalCommissionMinor >= 0L)
        require(splits.isNotEmpty()) { "At least one split recipient required" }
        require(splits.sumOf { it.shareBp } == 10_000) {
            "Complete 10000 bp (100.00%) split allocation required (got ${splits.sumOf { it.shareBp }})"
        }
        val denom = BigDecimal.valueOf(10_000L)
        data class WorkRow(val idx: Int, val share: BrokerSplitShare, val floorAmt: Long, val remNum: BigDecimal)
        val rows = splits.mapIndexed { idx, s ->
            val num = BigDecimal.valueOf(totalCommissionMinor).multiply(BigDecimal.valueOf(s.shareBp.toLong()))
            val qr = num.divideAndRemainder(denom)
            WorkRow(idx = idx, share = s, floorAmt = qr[0].longValueExact(), remNum = qr[1])
        }
        val floorSum = CheckedMoneyMath.sumExact(rows.map { it.floorAmt })
        val residual = CheckedMoneyMath.subtractExact(totalCommissionMinor, floorSum).toInt()
        require(residual in 0..rows.size) { "Unexpected largest-remainder residual: $residual" }

        val winners = rows.sortedWith(
            compareByDescending<WorkRow> { it.remNum }
                .thenByDescending { it.share.shareBp }
                .thenBy { it.idx },
        ).take(residual).map { it.idx }.toSet()

        val payouts = rows.map { r ->
            val extra = if (r.idx in winners) 1L else 0L
            BrokerPayoutLine(
                recipientPartyId = r.share.recipientPartyId,
                recipientLabel = r.share.recipientLabel,
                shareBp = r.share.shareBp,
                amountMinor = CheckedMoneyMath.addExact(r.floorAmt, extra),
            )
        }
        check(CheckedMoneyMath.sumExact(payouts.map { it.amountMinor }) == totalCommissionMinor)
        return payouts
    }

    fun computeDeal(input: BrokerageDealInput): BrokerageCalculationResult {
        val totalComm = computeCommissionMinor(input.grossMinor, input.schedule, input.rounding)
        val (sellerComm, buyerComm) = when (input.commissionPayer) {
            CommissionPayer.SELLER -> totalComm to 0L
            CommissionPayer.BUYER -> 0L to totalComm
            CommissionPayer.SPLIT -> {
                val half = totalComm / 2L
                CheckedMoneyMath.subtractExact(totalComm, half) to half
            }
        }
        val sellerDeductions = CheckedMoneyMath.addExact(sellerComm, input.sellerExpensesMinor)
        // Signed balance — NEVER silently clamped to 0!
        val sellerNet = CheckedMoneyMath.subtractExact(input.grossMinor, sellerDeductions)
        val buyerTotal = CheckedMoneyMath.addExact(
            CheckedMoneyMath.addExact(input.grossMinor, buyerComm),
            input.buyerExpensesMinor,
        )
        val complete = input.splits.isNotEmpty() && input.splits.sumOf { it.shareBp } == 10_000
        val payouts = if (complete) allocateCommissionLargestRemainder(totalComm, input.splits) else emptyList()

        return BrokerageCalculationResult(
            grossMinor = input.grossMinor,
            totalCommissionMinor = totalComm,
            sellerCommissionMinor = sellerComm,
            buyerCommissionMinor = buyerComm,
            sellerNetProceedsMinor = sellerNet,
            sellerHasDeficitBalance = sellerNet < 0L,
            buyerTotalPayableMinor = buyerTotal,
            brokerPayouts = payouts,
            allocationComplete = complete,
            currency = input.currency,
        )
    }

    fun appendAgreementRevision(
        deal: BrokerageDealInput,
        summaryText: String,
        reviewedBy: String,
        reviewedAtIso: String,
        expectedVersion: Long,
    ): BrokerageDealInput {
        if (deal.version != expectedVersion) {
            throw OptimisticConcurrencyException("Expected deal version $expectedVersion, actual ${deal.version}")
        }
        require(deal.status != DealStatus.SETTLED && deal.status != DealStatus.CANCELLED) {
            "Cannot revise ${deal.status} deal"
        }
        val nextRevNo = (deal.agreementRevisions.maxOfOrNull { it.agreementVersion } ?: 0) + 1
        val rev = AgreementRevision(nextRevNo, summaryText, reviewedBy, reviewedAtIso)
        return deal.copy(
            agreementRevisions = deal.agreementRevisions + rev,
            version = CheckedMoneyMath.addExact(deal.version, 1L),
        )
    }

    fun settleDeal(
        deal: BrokerageDealInput,
        evidenceList: List<SettlementEvidenceRecord>,
        expectedVersion: Long,
    ): Pair<BrokerageDealInput, BrokerageCalculationResult> {
        if (deal.version != expectedVersion) {
            throw OptimisticConcurrencyException("Expected deal version $expectedVersion, actual ${deal.version}")
        }
        require(deal.status == DealStatus.ACTIVE || deal.status == DealStatus.DRAFT) {
            "Deal ${deal.dealId} cannot transition from ${deal.status} to SETTLED"
        }
        require(evidenceList.isNotEmpty()) { "At least one settlement evidence record required" }
        evidenceList.forEach { ev ->
            require(ev.currency == deal.currency) { "Settlement evidence currency mismatch" }
            require(ev.amountMinor >= 0L) { "Settlement evidence amount must be non-negative" }
        }
        val calc = computeDeal(deal)
        require(calc.allocationComplete) { "Cannot settle deal with incomplete brokerage split allocations (must equal 10000 bp)" }
        require(CheckedMoneyMath.sumExact(calc.brokerPayouts.map { it.amountMinor }) == calc.totalCommissionMinor)
        val combinedEvidence = deal.settlementEvidence + evidenceList
        val totalEvidenceMinor = CheckedMoneyMath.sumExact(combinedEvidence.map { it.amountMinor })
        require(totalEvidenceMinor == calc.totalCommissionMinor) {
            "Settlement evidence total ($totalEvidenceMinor) does not reconcile with total commission (${calc.totalCommissionMinor})"
        }
        val updated = deal.copy(
            status = DealStatus.SETTLED,
            settlementEvidence = combinedEvidence,
            version = CheckedMoneyMath.addExact(deal.version, 1L),
        )
        return updated to calc
    }

    fun renderDealSummary(
        input: BrokerageDealInput,
        result: BrokerageCalculationResult,
        includeInternalBrokerSplits: Boolean = false,
        reviewedTermsText: String = "",
    ): String = buildString {
        appendLine("MINERALATLAS — ${input.dealType.label.uppercase()}")
        appendLine("Deal ID: ${input.dealId} (v${input.version}, Revisions: ${input.agreementRevisions.size}) | Item: ${input.itemTitle}")
        appendLine("Seller: ${input.sellerLabel} | Buyer: ${input.buyerLabel.ifBlank { "Undisclosed / TBD" }}")
        appendLine("Gross Price: ${result.currency.formatMinor(result.grossMinor)}")
        appendLine("Commission (${input.commissionPayer.label}): ${result.currency.formatMinor(result.totalCommissionMinor)}")
        appendLine("Seller Net Proceeds: ${result.currency.formatMinor(result.sellerNetProceedsMinor)}${if (result.sellerHasDeficitBalance) " [DEFICIT OWED BY SELLER]" else ""}")
        appendLine("Buyer Total Payable: ${result.currency.formatMinor(result.buyerTotalPayableMinor)}")
        if (includeInternalBrokerSplits && result.brokerPayouts.isNotEmpty()) {
            appendLine()
            appendLine("INTERNAL CO-BROKER SPLIT (CONFIDENTIAL):")
            result.brokerPayouts.forEach { p ->
                appendLine("  • ${p.recipientLabel} (${p.shareBp / 100.0}%): ${result.currency.formatMinor(p.amountMinor)}")
            }
        }
        if (reviewedTermsText.isNotBlank()) {
            appendLine()
            appendLine("USER-REVIEWED OPERATIONAL TERMS:")
            appendLine(reviewedTermsText.trim())
        }
        appendLine()
        appendLine(NON_LEGAL_DISCLAIMER)
    }
}
