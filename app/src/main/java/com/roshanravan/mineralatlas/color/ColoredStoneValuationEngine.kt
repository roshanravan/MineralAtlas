package com.roshanravan.mineralatlas.color

import com.roshanravan.mineralatlas.cycle2.CheckedMoneyMath
import com.roshanravan.mineralatlas.cycle2.CurrencySpec
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Pure-Kotlin (zero Android dependencies) Local Private Colored Gemstone Valuation Engine (`WP-07`).
 *
 * Governance & Math Guardrails (`DEC-08` / `VAL-08`):
 * - Ships ZERO pre-populated commercial prices and ZERO fabricated market adjustment factors.
 * - Uses Cycle II's checked integer minor-unit arithmetic ([CheckedMoneyMath] + [CurrencySpec])
 *   with overflow protection (`Math.addExact`, `Math.multiplyExact`, `applyBasisPointsExact`).
 * - Supports both `carat_range` (per-carat × milli-carats or per-piece) and `calibrated_mm`
 *   (linked to MineralAtlas's 1,301-record `calibrated_catalog.json`).
 * - Validates all 157 ISO 4217 currencies (`B12`), strict Gregorian dates (`B13`), quote staleness,
 *   and produces an immutable JSON snapshot suitable for append-only `calculation_event` storage.
 */
internal data class ValuationBracketInput(
    val id: String,
    val sourceName: String,
    val licenseScope: String,
    val marketLevel: String,
    val speciesVariety: String,
    val sizingMode: String,
    val caratMin: Double? = null,
    val caratMax: Double? = null,
    val calibratedMmSpec: String? = null,
    val qualityTier: String,
    val baselineTreatment: String,
    val priceUnit: String,
    val priceLowMinor: Long,
    val priceMidMinor: Long? = null,
    val priceHighMinor: Long,
    val currency: String,
    val currencyMinorDigits: Int = CurrencySpec.forCode(currency).minorDigits,
    val effectiveDate: String,
    val expiresAt: String? = null,
)

internal data class AdjustmentRuleInput(
    val id: String,
    val sourceName: String,
    val factorType: String,
    val factorKey: String,
    val multiplierMinBp: Int,
    val multiplierMaxBp: Int,
    val effectiveDate: String,
    val expiresAt: String? = null,
)

internal data class AppliedAdjustmentBreakdown(
    val ruleId: String,
    val factorType: String,
    val factorKey: String,
    val multiplierMinBp: Int,
    val multiplierMaxBp: Int,
    val lowAfterMinor: Long,
    val midAfterMinor: Long?,
    val highAfterMinor: Long,
)

internal data class ColoredStoneValuationResult(
    val bracketId: String,
    val sourceName: String,
    val licenseScope: String,
    val marketLevel: String,
    val currency: String,
    val currencyMinorDigits: Int,
    val quantityPieces: Int,
    val weightMilliCarats: Long?,
    val baseLowMinor: Long,
    val baseMidMinor: Long?,
    val baseHighMinor: Long,
    val adjustedLowMinor: Long,
    val adjustedMidMinor: Long?,
    val adjustedHighMinor: Long,
    val isStale: Boolean,
    val stalenessNote: String?,
    val breakdown: List<AppliedAdjustmentBreakdown>,
    val auditSnapshotJson: String,
)

internal object ColoredStoneValuationEngine {

    const val MIN_MULTIPLIER_BP = 500     // 0.05x
    const val MAX_MULTIPLIER_BP = 50_000  // 5.00x
    const val BASIS_POINT_SCALE = 10_000L // 1.00x

    const val PRIVATE_LEDGER_DISCLAIMER =
        "Transparent user-private & comparable-sales mathematical ledger only. MineralAtlas ships ZERO commercial colored-stone prices or market adjustment factors, and does NOT provide automated appraisal values (DEC-08)."

    fun validateBracket(input: ValuationBracketInput): List<String> {
        val errors = mutableListOf<String>()
        if (input.sourceName.isBlank()) errors += "Source name is required."
        if (input.speciesVariety.isBlank()) errors += "Species/variety is required."
        if (input.qualityTier.isBlank()) errors += "Quality tier is required."
        if (input.baselineTreatment.isBlank()) errors += "Baseline treatment is required."
        if (input.licenseScope !in setOf("user_private", "public_auction_comp", "licensed_feed")) {
            errors += "Invalid license scope '${input.licenseScope}'."
        }
        if (input.marketLevel !in setOf("wholesale", "retail_replacement", "auction_hammer")) {
            errors += "Invalid market level '${input.marketLevel}'."
        }
        if (input.priceUnit !in setOf("per_carat", "per_piece")) {
            errors += "Invalid price unit '${input.priceUnit}'."
        }
        when (input.sizingMode) {
            "carat_range" -> {
                if (input.caratMin == null || input.caratMax == null) errors += "Carat range requires both carat_min and carat_max."
                else {
                    if (input.caratMin <= 0.0) errors += "carat_min must be > 0."
                    if (input.caratMax < input.caratMin) errors += "carat_max must be >= carat_min."
                }
                if (!input.calibratedMmSpec.isNullOrBlank()) errors += "calibrated_mm_spec must be blank for carat_range mode."
            }
            "calibrated_mm" -> {
                if (input.calibratedMmSpec.isNullOrBlank()) errors += "calibrated_mm_spec is required for calibrated_mm mode."
                if (input.caratMin != null || input.caratMax != null) errors += "Carat bounds must be null for calibrated_mm mode."
            }
            else -> errors += "sizing_mode must be 'carat_range' or 'calibrated_mm'."
        }
        if (input.priceLowMinor < 0L) errors += "Low price must be >= 0."
        if (input.priceHighMinor < input.priceLowMinor) errors += "High price must be >= low price."
        if (input.priceMidMinor != null && (input.priceMidMinor < input.priceLowMinor || input.priceMidMinor > input.priceHighMinor)) {
            errors += "Mid price must fall within [low, high]."
        }
        if (!GemNomenclatureValidator.isValidIso4217Currency(input.currency)) {
            errors += "Invalid ISO 4217 active circulating currency code '${input.currency}'."
        }
        if (input.currencyMinorDigits !in 0..4) errors += "currency_minor_digits must be in 0..4."
        if (!GemNomenclatureValidator.isValidGregorianIsoDate(input.effectiveDate)) {
            errors += "Invalid Gregorian ISO date for effective_date '${input.effectiveDate}'."
        }
        if (input.expiresAt != null) {
            if (!GemNomenclatureValidator.isValidGregorianIsoDate(input.expiresAt)) {
                errors += "Invalid Gregorian ISO date for expires_at '${input.expiresAt}'."
            } else if (input.expiresAt < input.effectiveDate) {
                errors += "expires_at must be >= effective_date."
            }
        }
        return errors
    }

    fun validateRule(rule: AdjustmentRuleInput): List<String> {
        val errors = mutableListOf<String>()
        if (rule.sourceName.isBlank()) errors += "Rule source_name is required."
        if (rule.factorKey.isBlank()) errors += "Rule factor_key is required."
        if (rule.factorType !in setOf("enhancement", "origin", "cut_windowing", "cut_extinction", "fluorescence", "lab_cert", "retail_markup")) {
            errors += "Invalid factor_type '${rule.factorType}'."
        }
        if (rule.multiplierMinBp !in MIN_MULTIPLIER_BP..MAX_MULTIPLIER_BP) {
            errors += "multiplier_min_bp must be in $MIN_MULTIPLIER_BP..$MAX_MULTIPLIER_BP (0.05x..5.00x)."
        }
        if (rule.multiplierMaxBp !in rule.multiplierMinBp..MAX_MULTIPLIER_BP) {
            errors += "multiplier_max_bp must be in ${rule.multiplierMinBp}..$MAX_MULTIPLIER_BP."
        }
        if (!GemNomenclatureValidator.isValidGregorianIsoDate(rule.effectiveDate)) {
            errors += "Invalid effective_date '${rule.effectiveDate}'."
        }
        if (rule.expiresAt != null && (!GemNomenclatureValidator.isValidGregorianIsoDate(rule.expiresAt) || rule.expiresAt < rule.effectiveDate)) {
            errors += "Invalid or earlier expires_at '${rule.expiresAt}'."
        }
        return errors
    }

    /**
     * Computes exact integer minor-unit Low / Mid / High adjusted totals using Cycle II's
     * overflow-checked arithmetic ([CheckedMoneyMath]).
     */
    fun calculateValuation(
        bracket: ValuationBracketInput,
        rules: List<AdjustmentRuleInput>,
        asOfDateIso: String,
        weightCarats: Double? = null,
        quantityPieces: Int = 1,
    ): ColoredStoneValuationResult {
        val brErrs = validateBracket(bracket)
        require(brErrs.isEmpty()) { "Invalid bracket: ${brErrs.joinToString("; ")}" }
        require(GemNomenclatureValidator.isValidGregorianIsoDate(asOfDateIso)) { "Invalid asOfDateIso: $asOfDateIso" }
        require(quantityPieces >= 1) { "quantityPieces must be >= 1" }
        rules.forEach { r ->
            val rErrs = validateRule(r)
            require(rErrs.isEmpty()) { "Invalid rule '${r.id}': ${rErrs.joinToString("; ")}" }
        }

        val weightMct: Long? = if (bracket.priceUnit == "per_carat") {
            require(weightCarats != null && weightCarats.isFinite() && weightCarats > 0.0) {
                "Positive weightCarats is required for per_carat valuation."
            }
            (weightCarats * 1000.0).roundToLong().also { require(it > 0L) }
        } else null

        fun scaleUnitPrice(unitMinor: Long): Long = if (bracket.priceUnit == "per_carat") {
            // Exact half-up integer division: (unitMinor * weightMct + 500) / 1000
            val num = CheckedMoneyMath.addExact(CheckedMoneyMath.multiplyExact(unitMinor, weightMct!!), 500L)
            num / 1000L
        } else {
            CheckedMoneyMath.multiplyExact(unitMinor, quantityPieces.toLong())
        }

        val baseLow = scaleUnitPrice(bracket.priceLowMinor)
        val baseMid = bracket.priceMidMinor?.let(::scaleUnitPrice)
        val baseHigh = scaleUnitPrice(bracket.priceHighMinor)

        var curLow = baseLow
        var curMid = baseMid
        var curHigh = baseHigh
        val breakdown = mutableListOf<AppliedAdjustmentBreakdown>()

        fun applyAdjustmentBpExact(amountMinor: Long, bp: Int): Long {
            require(bp in MIN_MULTIPLIER_BP..MAX_MULTIPLIER_BP) { "Adjustment bp out of range: $bp" }
            return BigDecimal.valueOf(amountMinor)
                .multiply(BigDecimal.valueOf(bp.toLong()))
                .divide(BigDecimal.valueOf(BASIS_POINT_SCALE), 0, RoundingMode.HALF_UP)
                .longValueExact()
        }

        for (rule in rules) {
            val midBp = ((rule.multiplierMinBp.toLong() + rule.multiplierMaxBp.toLong()) / 2L).toInt()
            curLow = applyAdjustmentBpExact(curLow, rule.multiplierMinBp)
            curMid = curMid?.let { applyAdjustmentBpExact(it, midBp) }
            curHigh = applyAdjustmentBpExact(curHigh, rule.multiplierMaxBp)
            breakdown += AppliedAdjustmentBreakdown(
                ruleId = rule.id,
                factorType = rule.factorType,
                factorKey = rule.factorKey,
                multiplierMinBp = rule.multiplierMinBp,
                multiplierMaxBp = rule.multiplierMaxBp,
                lowAfterMinor = curLow,
                midAfterMinor = curMid,
                highAfterMinor = curHigh,
            )
        }

        val expiredBracket = bracket.expiresAt != null && asOfDateIso > bracket.expiresAt
        val expiredRules = rules.filter { it.expiresAt != null && asOfDateIso > it.expiresAt }
        val stale = expiredBracket || expiredRules.isNotEmpty()
        val staleNote = when {
            expiredBracket && expiredRules.isNotEmpty() ->
                "STALE QUOTE: Bracket expired ${bracket.expiresAt} and ${expiredRules.size} adjustment rule(s) expired prior to $asOfDateIso."
            expiredBracket ->
                "STALE QUOTE: Bracket expired ${bracket.expiresAt} (as of $asOfDateIso). Verify contemporary market evidence."
            expiredRules.isNotEmpty() ->
                "STALE RULE: ${expiredRules.size} adjustment rule(s) expired prior to $asOfDateIso."
            else -> null
        }

        val ruleIdsJson = rules.joinToString(",") { "\"${escapeJson(it.id)}\"" }
        val auditJson = buildString {
            append("{")
            append("\"engine\":\"ColoredStoneValuationEngine\",")
            append("\"bracket_id\":\"${escapeJson(bracket.id)}\",")
            append("\"source_name\":\"${escapeJson(bracket.sourceName)}\",")
            append("\"license_scope\":\"${escapeJson(bracket.licenseScope)}\",")
            append("\"market_level\":\"${escapeJson(bracket.marketLevel)}\",")
            append("\"effective_date\":\"${escapeJson(bracket.effectiveDate)}\",")
            append("\"as_of_date\":\"${escapeJson(asOfDateIso)}\",")
            append("\"currency\":\"${escapeJson(bracket.currency)}\",")
            append("\"currency_minor_digits\":${bracket.currencyMinorDigits},")
            append("\"rule_ids\":[$ruleIdsJson],")
            append("\"adjusted_low_minor\":$curLow,")
            append("\"adjusted_mid_minor\":${curMid ?: "null"},")
            append("\"adjusted_high_minor\":$curHigh,")
            append("\"is_stale\":$stale")
            append("}")
        }

        return ColoredStoneValuationResult(
            bracketId = bracket.id,
            sourceName = bracket.sourceName,
            licenseScope = bracket.licenseScope,
            marketLevel = bracket.marketLevel,
            currency = bracket.currency,
            currencyMinorDigits = bracket.currencyMinorDigits,
            quantityPieces = quantityPieces,
            weightMilliCarats = weightMct,
            baseLowMinor = baseLow,
            baseMidMinor = baseMid,
            baseHighMinor = baseHigh,
            adjustedLowMinor = curLow,
            adjustedMidMinor = curMid,
            adjustedHighMinor = curHigh,
            isStale = stale,
            stalenessNote = staleNote,
            breakdown = breakdown,
            auditSnapshotJson = auditJson,
        )
    }

    fun formatMinor(amountMinor: Long, currency: String, minorDigits: Int = CurrencySpec.forCode(currency).minorDigits): String {
        val d = minorDigits.coerceIn(0, 4)
        if (d == 0) return "$currency $amountMinor"
        val scale = 10.0.pow(d).roundToLong()
        val sign = if (amountMinor < 0) "-" else ""
        val absVal = kotlin.math.abs(amountMinor)
        val major = absVal / scale
        val frac = (absVal % scale).toString().padStart(d, '0')
        return "$currency $sign$major.$frac"
    }

    fun parseMajorToMinorExact(raw: String, minorDigits: Int): Long? {
        val clean = raw.trim().replace(",", "")
        if (clean.isEmpty()) return null
        val d = minorDigits.coerceIn(0, 4)
        val parts = clean.split('.')
        if (parts.size > 2) return null
        val major = parts[0].toLongOrNull() ?: return null
        if (major < 0) return null
        val scale = 10.0.pow(d).roundToLong()
        if (parts.size == 1) return CheckedMoneyMath.multiplyExact(major, scale)
        val fracRaw = parts[1]
        if (fracRaw.any { !it.isDigit() }) return null
        if (d == 0) return if (fracRaw.all { it == '0' }) major else null
        if (fracRaw.length > d) return null
        val fracPadded = fracRaw.padEnd(d, '0').toLongOrNull() ?: return null
        return CheckedMoneyMath.addExact(CheckedMoneyMath.multiplyExact(major, scale), fracPadded)
    }

    const val CSV_TEMPLATE_HEADER =
        "source_name,license_scope,market_level,species_variety,sizing_mode,carat_min,carat_max,calibrated_mm_spec,quality_tier,baseline_treatment,price_unit,price_low_major,price_mid_major,price_high_major,currency,effective_date,expires_at"

    private fun escapeJson(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}
