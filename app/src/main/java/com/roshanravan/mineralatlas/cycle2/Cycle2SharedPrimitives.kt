package com.roshanravan.mineralatlas.cycle2

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.time.Instant

/**
 * ISOLATED CYCLE II FINAL HARDENED SHARED ARCHITECTURE PRIMITIVES.
 * Provides checked integer arithmetic, ISO-4217 currency precision, multi-currency separation,
 * optimistic concurrency, durable idempotent operation receipts, and scoped authenticated sessions.
 */

object CheckedMoneyMath {
    fun addExact(a: Long, b: Long): Long = Math.addExact(a, b)
    fun subtractExact(a: Long, b: Long): Long = Math.subtractExact(a, b)
    fun multiplyExact(a: Long, b: Long): Long = Math.multiplyExact(a, b)

    fun sumExact(values: Iterable<Long>): Long {
        var acc = 0L
        for (v in values) acc = Math.addExact(acc, v)
        return acc
    }

    fun applyBasisPointsExact(amountMinor: Long, basisPoints: Int, mode: RoundingMode): Long {
        require(basisPoints in 0..10_000) { "Basis points out of range: $basisPoints" }
        return BigDecimal.valueOf(amountMinor)
            .multiply(BigDecimal.valueOf(basisPoints.toLong()))
            .divide(BigDecimal.valueOf(10_000L), 0, mode)
            .longValueExact()
    }

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

data class CurrencySpec(
    val code: String,
    val minorDigits: Int,
) {
    init {
        require(code.length == 3 && code == code.uppercase() && code.all { it in 'A'..'Z' }) {
            "Currency must be 3 uppercase ISO-4217 letters: $code"
        }
        require(minorDigits in 0..4) { "Unsupported currency minorDigits: $minorDigits" }
    }

    fun formatMinor(amountMinor: Long): String {
        val neg = amountMinor < 0L
        val absBd = BigDecimal.valueOf(amountMinor).abs().movePointLeft(minorDigits)
        return "${if (neg) "-" else ""}$code ${absBd.toPlainString()}"
    }

    companion object {
        val USD = CurrencySpec("USD", 2)
        val EUR = CurrencySpec("EUR", 2)
        val GBP = CurrencySpec("GBP", 2)
        val CHF = CurrencySpec("CHF", 2)
        val JPY = CurrencySpec("JPY", 0)
        val BHD = CurrencySpec("BHD", 3)
        val KWD = CurrencySpec("KWD", 3)

        fun forCode(code: String): CurrencySpec = when (code.uppercase()) {
            "USD" -> USD
            "EUR" -> EUR
            "GBP" -> GBP
            "CHF" -> CHF
            "JPY" -> JPY
            "BHD" -> BHD
            "KWD" -> KWD
            else -> CurrencySpec(code.uppercase(), 2)
        }
    }
}

data class MultiCurrencyTotals(
    val byCurrency: Map<CurrencySpec, Long>,
) {
    fun totalFor(currency: CurrencySpec): Long = byCurrency[currency] ?: 0L
}

data class OperationReceipt(
    val operationId: String,
    val domain: String,
    val payloadSha256: String,
    val recordedAtIso: String = Instant.now().toString(),
) {
    init {
        require(operationId.isNotBlank()) { "operationId required" }
        require(domain.isNotBlank()) { "domain required" }
        require(payloadSha256.length == 64) { "payloadSha256 must be 64-char hex" }
    }
}

enum class SessionScope {
    CREDIT_READ,
    CREDIT_WRITE,
    BROKERAGE_WRITE,
    KYC_READ,
    KYC_WRITE,
    KYC_EXPORT,
    MULTILAB_WRITE,
}

data class AuthenticatedSession(
    val actorId: String,
    val authMethod: String,
    val isAuthenticated: Boolean,
    val isExpired: Boolean = false,
    val scopes: Set<SessionScope> = emptySet(),
) {
    fun requireValid(requiredScope: SessionScope? = null) {
        if (!isAuthenticated || isExpired || actorId.isBlank() || authMethod.isBlank()) {
            throw SecurityException("Authenticated non-expired session is required for restricted access")
        }
        if (requiredScope != null && requiredScope !in scopes) {
            throw SecurityException("Authenticated session lacks required scope: ${requiredScope.name}")
        }
    }
}

class OptimisticConcurrencyException(message: String) : IllegalStateException(message)
class ConflictingOperationReplayException(message: String) : IllegalStateException(message)
class InterruptedTransactionException(message: String) : RuntimeException(message)
