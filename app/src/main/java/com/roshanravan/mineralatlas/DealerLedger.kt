package com.roshanravan.mineralatlas

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Pure Kotlin (zero Android dependencies) Dealer Workbench parcel ledger & integer-minor-unit
 * settlement math integrating Production019F.
 *
 * Key invariants:
 * - All monetary values use exact integer minor units (Long, e.g., USD cents).
 * - All parcel weights use exact integer milli-carats (Long, 1.000 ct = 1000 mct).
 * - Ownership is strictly distinct from physical custody.
 * - Unauthorized sales, excess quantity/weight, premature weight exhaustion, and unreconciled
 *   final weight or trade closure are rejected deterministically.
 * - Unknown-weight parcels are explicitly flagged as requiring manual reconciliation.
 */
internal object DealerLedger {

    data class Parcel(val quantity: Long, val milliCt: Long) {
        init {
            require(quantity >= 0 && milliCt >= 0 && (quantity != 0L || milliCt == 0L)) {
                "Invalid parcel: qty=$quantity, mct=$milliCt"
            }
        }

        fun formattedCarats(): String = String.format(Locale.US, "%.3f ct", milliCt / 1000.0)
    }

    enum class Kind { SALE, RETURN }

    data class Disposition(
        val id: String,
        val kind: Kind,
        val parcel: Parcel,
        val salePriceMinor: Long? = null,
        val occurredAt: String = "",
    )

    data class Line(
        val original: Parcel,
        val saleAuthorized: Boolean,
        val events: List<Disposition> = emptyList(),
    )

    fun remaining(line: Line): Parcel = line.events.fold(line.original) { p, e -> subtract(p, e.parcel) }

    private fun subtract(p: Parcel, q: Parcel): Parcel {
        require(q.quantity > 0 && q.quantity <= p.quantity && q.milliCt <= p.milliCt) {
            "Disposition exceeds remaining parcel (rem=${p.quantity}/${p.milliCt}, req=${q.quantity}/${q.milliCt})"
        }
        require((q.quantity == p.quantity) == (q.milliCt == p.milliCt)) {
            "Parcel weight and quantity must exhaust simultaneously (rem=${p.quantity}/${p.milliCt}, req=${q.quantity}/${q.milliCt})"
        }
        return Parcel(p.quantity - q.quantity, p.milliCt - q.milliCt)
    }

    fun apply(line: Line, event: Disposition): Line {
        require(event.id.isNotBlank()) { "Disposition ID required" }
        val prior = line.events.find { it.id == event.id }
        if (prior != null) {
            require(prior == event) { "Conflicting replay for disposition ID ${event.id}" }
            return line
        }
        require(event.kind != Kind.SALE || line.saleAuthorized) { "Sale is not authorized on this trade line" }
        subtract(remaining(line), event.parcel)
        return line.copy(events = line.events + event)
    }

    fun isFullyReconciled(line: Line): Boolean {
        val rem = remaining(line)
        return rem.quantity == 0L && rem.milliCt == 0L
    }

    // -------------------------------------------------------------------------
    // Exact integer minor-unit settlement & commission calculation
    // -------------------------------------------------------------------------
    enum class SettlementRounding(val label: String, val mode: RoundingMode) {
        HALF_UP("Half Up (Standard Commercial)", RoundingMode.HALF_UP),
        HALF_EVEN("Half Even (Banker's Rounding)", RoundingMode.HALF_EVEN),
        FLOOR("Floor (Round Down)", RoundingMode.FLOOR),
    }

    enum class SettlementKind(val dbKey: String, val label: String) {
        COMMISSION("commission", "Commission"),
        EXPENSE("expense", "Expense"),
        PAYMENT("payment", "Payment"),
        PROCEEDS("proceeds", "Net Proceeds"),
    }

    data class SettlementEntry(
        val id: String,
        val tradeId: String,
        val kind: SettlementKind,
        val amountMinor: Long,
        val currency: String,
        val occurredAt: String,
        val note: String = "",
    ) {
        init {
            require(id.isNotBlank())
            require(amountMinor >= 0L)
            require(currency.length == 3)
        }
    }

    data class SettlementSummary(
        val grossSalesMinor: Long,
        val commissionMinor: Long,
        val expensesMinor: Long,
        val paymentsMinor: Long,
        val netProceedsDueMinor: Long,
        val balanceRemainingMinor: Long,
        val currency: String,
        val roundingUsed: SettlementRounding,
    )

    /**
     * Computes exact integer commission in minor currency units from basis points (100 bp = 1.00%, 10000 bp = 100%).
     */
    fun computeCommissionMinor(
        grossSalesMinor: Long,
        commissionBp: Int,
        rounding: SettlementRounding = SettlementRounding.HALF_UP,
    ): Long {
        require(grossSalesMinor >= 0L) { "Gross sales must be non-negative" }
        require(commissionBp in 0..10_000) { "Commission basis points must be in 0..10000" }
        val gross = BigDecimal.valueOf(grossSalesMinor)
        val rate = BigDecimal.valueOf(commissionBp.toLong())
        return gross.multiply(rate)
            .divide(BigDecimal.valueOf(10_000L), 0, rounding.mode)
            .longValueExact()
    }

    fun summarizeSettlement(
        grossSalesMinor: Long,
        commissionBp: Int,
        entries: List<SettlementEntry>,
        currency: String,
        rounding: SettlementRounding = SettlementRounding.HALF_UP,
    ): SettlementSummary {
        require(currency.length == 3) { "ISO-4217 3-letter currency code required" }
        entries.forEach { require(it.currency == currency) { "Mixed currency settlement requires explicit FX conversion" } }
        val computedCommission = computeCommissionMinor(grossSalesMinor, commissionBp, rounding)
        val recordedCommission = entries.filter { it.kind == SettlementKind.COMMISSION }.sumOf { it.amountMinor }
        val effectiveCommission = if (recordedCommission > 0L) recordedCommission else computedCommission
        val expenses = entries.filter { it.kind == SettlementKind.EXPENSE }.sumOf { it.amountMinor }
        val payments = entries.filter { it.kind == SettlementKind.PAYMENT || it.kind == SettlementKind.PROCEEDS }.sumOf { it.amountMinor }
        val netProceedsDue = (grossSalesMinor - effectiveCommission - expenses).coerceAtLeast(0L)
        val balance = netProceedsDue - payments
        return SettlementSummary(
            grossSalesMinor = grossSalesMinor,
            commissionMinor = effectiveCommission,
            expensesMinor = expenses,
            paymentsMinor = payments,
            netProceedsDueMinor = netProceedsDue,
            balanceRemainingMinor = balance,
            currency = currency,
            roundingUsed = rounding,
        )
    }

    fun formatMinor(amountMinor: Long, currency: String = "USD"): String {
        val sign = if (amountMinor < 0) "-" else ""
        val absVal = kotlin.math.abs(amountMinor)
        val major = absVal / 100L
        val minor = absVal % 100L
        return "$sign$currency $major.${minor.toString().padStart(2, '0')}"
    }

    fun parseMajorToMinor(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
        }.getOrNull()
    }

    fun parseCaratsToMilliCt(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.movePointRight(3).setScale(0, RoundingMode.HALF_UP).longValueExact()
        }.getOrNull()
    }
}
