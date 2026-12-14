package com.roshanravan.mineralatlas

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/**
 * MA-008 / v1.1.0 — Pure Kotlin Exact-Decimal Professional Diamond Pricing Engine
 * (KMP-ready, zero Android imports).
 *
 * Uses `java.math.BigDecimal` with `MathContext.DECIMAL128` throughout to avoid floating-point
 * drift and intermediate rounding errors.
 *
 * Key capabilities:
 * - Centralized Traditional List 5 (default for all >= 6.00 ct) and optional List 10 (>= 10.00 ct
 *   with automatic List 5 fallback) reference resolver shared across Calculator, Matrix,
 *   Historical Comparisons, and Memory Recalculation.
 * - Bidirectional Discount/Premium %, Net $/ct, and Net Total solving with Lock modes.
 * - Professional Markup controls (Benchmark, Adjusted Purchase $/ct, Purchase Total) cleanly
 *   separated from Margin %.
 * - Purchase Cost, Selling Price, Additional Expenses, Gross/Net Profit, Markup %, and Margin %.
 * - Historical price list delta comparisons.
 * - Optional secondary currency conversion (USD always primary).
 * - CSV validation, normalization, 100× protection, and compatible normalized CSV export.
 *
 * Strictly zero real proprietary Rapaport price lists are bundled in this engine or anywhere
 * in MineralAtlas.
 */

internal enum class DiamondBenchmarkShape(val key: String, val label: String) {
    Round("Round", "Round"),
    Pear("Pear", "Pear (Fancy Ref.)");

    companion object {
        fun fromKey(raw: String?): DiamondBenchmarkShape =
            if (raw.equals("Pear", ignoreCase = true) || raw.equals("P", ignoreCase = true) || raw.equals("PS", ignoreCase = true)) {
                Pear
            } else {
                Round
            }
    }
}

internal enum class DiamondCalcShape(
    val code: String,
    val label: String,
    val defaultBenchmark: DiamondBenchmarkShape,
    val isExtended: Boolean = false,
) {
    Round("RD", "Round", DiamondBenchmarkShape.Round),
    Princess("PR", "Princess", DiamondBenchmarkShape.Pear),
    Cushion("CU", "Cushion", DiamondBenchmarkShape.Pear),
    Oval("OV", "Oval", DiamondBenchmarkShape.Pear),
    Emerald("EM", "Emerald", DiamondBenchmarkShape.Pear),
    Asscher("AS", "Asscher", DiamondBenchmarkShape.Pear),
    Radiant("RA", "Radiant", DiamondBenchmarkShape.Pear),
    Pear("PS", "Pear", DiamondBenchmarkShape.Pear),
    Marquise("MQ", "Marquise", DiamondBenchmarkShape.Pear),
    Heart("HT", "Heart", DiamondBenchmarkShape.Pear),
    OldEuropean("OEC", "Old European", DiamondBenchmarkShape.Round, isExtended = true),
    OldMine("OMC", "Old Mine", DiamondBenchmarkShape.Pear, isExtended = true),
    Rose("RS", "Rose Cut", DiamondBenchmarkShape.Pear, isExtended = true),
    Trillion("TR", "Trillion", DiamondBenchmarkShape.Pear, isExtended = true),
    Baguette("BG", "Baguette", DiamondBenchmarkShape.Pear, isExtended = true),
    Kite("KT", "Kite", DiamondBenchmarkShape.Pear, isExtended = true),
    Shield("SH", "Shield", DiamondBenchmarkShape.Pear, isExtended = true),
    Hexagonal("HX", "Hexagonal", DiamondBenchmarkShape.Pear, isExtended = true),
    Other("OT", "Other / Antique", DiamondBenchmarkShape.Pear, isExtended = true);

    companion object {
        fun fromCode(raw: String?): DiamondCalcShape =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: Round
    }
}

internal enum class DiamondPriceProviderMode(val key: String, val label: String, val requiresNetwork: Boolean) {
    RapaportLogin("legacy_api", "Login to Rapaport", true),
    Manual("manual", "Manual Pricing", false),
    AuthorizedCsv("authorized_csv", "CSV Import", false),
    FictionalFixture("fictional_fixture", "Demo Pricing", false);

    companion object {
        fun fromKey(raw: String?): DiamondPriceProviderMode = when (raw?.lowercase(Locale.US)) {
            "rapaport_login", "legacy_api", "modern_api" -> RapaportLogin
            "manual" -> Manual
            "authorized_csv", "csv_import" -> AuthorizedCsv
            "fictional_fixture", "demo_pricing" -> FictionalFixture
            else -> RapaportLogin
        }
    }
}

internal enum class DiamondCalcLockMode(val key: String, val label: String) {
    Discount("discount", "Lock %"),
    NetPerCt("net_per_ct", "Lock $/ct"),
    NetTotal("net_total", "Lock Total");

    companion object {
        fun fromKey(raw: String?): DiamondCalcLockMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Discount
    }
}

internal enum class DiamondEditableField {
    AdjustmentPct,
    NetPerCt,
    NetTotal,
}

internal enum class DiamondCopyFormat(val label: String) {
    Compact("Compact"),
    Detailed("Detailed"),
    DealerNotation("Dealer Memo"),
}

internal enum class PriceUnitScaleMode(val label: String, val multiplier: BigDecimal) {
    FullDollars("Full USD/ct (×1)", BigDecimal.ONE),
    PrintedHundreds("Printed Hundreds (×100)", BigDecimal("100")),
}

internal enum class DiamondPricingConvention(val key: String, val label: String) {
    ExactBracket("exact_bracket", "Standard Weight Bracket"),
    TraditionalList5("list_5", "Traditional List 5"),
    List10("list_10", "10-Carat Price List (List 10)"),
    List10FallbackToList5("list_10_fallback_list_5", "Traditional List 5 (List 10 Unavailable)"),
    ManualFallback("manual", "Manual Pricing");

    companion object {
        fun fromKey(raw: String?): DiamondPricingConvention =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ExactBracket
    }
}

internal enum class DiamondAdjustmentControlType(val key: String, val label: String) {
    Carousel("carousel", "Carousel Picker"),
    Slider("slider", "Horizontal Slider"),
    ManualOnly("manual_only", "Manual Entry Only");

    companion object {
        fun fromKey(raw: String?): DiamondAdjustmentControlType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Carousel
    }
}

internal enum class DiamondAdjustmentPrecision(val key: String, val label: String, val step: BigDecimal) {
    OnePercent("1", "1%", BigDecimal("1")),
    HalfPercent("0.5", "0.5%", BigDecimal("0.5"));

    companion object {
        fun fromKey(raw: String?): DiamondAdjustmentPrecision =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OnePercent
    }
}

internal enum class DiamondMarkupBasis(val key: String, val label: String, val shortLabel: String) {
    BenchmarkList("benchmark", "Benchmark List Price", "Benchmark"),
    AdjustedPerCt("adjusted_per_ct", "Adjusted Purchase $/ct", "Purchase $/ct"),
    PurchaseTotal("purchase_total", "Purchase Total", "Purchase Total");

    companion object {
        fun fromKey(raw: String?): DiamondMarkupBasis =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AdjustedPerCt
    }
}

internal enum class DiamondMatrixDisplayMode(val label: String) {
    BenchmarkPerCt("Benchmark $/ct"),
    AdjustedPerCt("Adjusted $/ct"),
    BenchmarkTotal("Benchmark Total"),
    AdjustedTotal("Adjusted Total"),
}

internal data class DiamondPriceEntry(
    val id: Long = 0L,
    val priceListId: String,
    val benchmarkShape: DiamondBenchmarkShape,
    val minimumCarat: BigDecimal,
    val maximumCarat: BigDecimal,
    val colorGrade: String,
    val clarityGrade: String,
    val pricePerCarat: BigDecimal, // ALWAYS normalized to actual USD/ct
    val currency: String = "USD",
    val publicationDate: String = "Unknown",
    val pricingSource: String = "manual",
    val importedAtUtc: String = "",
)

internal data class DiamondPriceListMeta(
    val id: String,
    val benchmarkShape: DiamondBenchmarkShape,
    val publicationDate: String,
    val sourceProvider: DiamondPriceProviderMode,
    val sourceFormat: String, // "CSV", "JSON", "FIXTURE"
    val recordCount: Int,
    val checksum: String,
    val downloadedAtUtc: String,
    val validationStatus: String,
    val activeStatus: Boolean = true,
    val isUserOwned: Boolean = false,
    val rawCsvFilename: String = "",
)

internal data class DiamondListBracketSummary(
    val shape: DiamondBenchmarkShape,
    val totalRecords: Int,
    val brackets: List<Pair<BigDecimal, BigDecimal>>,
    val hasList5: Boolean,
    val hasList10: Boolean,
    val list5Label: String?,
    val list10Label: String?,
)

internal data class DiamondPriceCalculationResult(
    val valid: Boolean,
    val errorMessage: String? = null,
    val weightCt: BigDecimal = BigDecimal.ZERO,
    val benchmarkPerCt: BigDecimal? = null,
    val benchmarkTotal: BigDecimal? = null,
    val adjustmentPct: BigDecimal? = null,
    val netPerCt: BigDecimal = BigDecimal.ZERO,
    val netTotal: BigDecimal = BigDecimal.ZERO,
    val hasReferenceBenchmark: Boolean = false,
)

internal data class DiamondBracketLookupResult(
    val matchedEntry: DiamondPriceEntry?,
    val bracketLabel: String?,
    val effectiveClarityUsed: String,
    val usedFlToIfMapping: Boolean,
    val statusNote: String,
    val convention: DiamondPricingConvention = DiamondPricingConvention.ExactBracket,
    val isList10Fallback: Boolean = false,
    val actualWeightCt: BigDecimal? = null,
)

internal data class DiamondMarkupResult(
    val valid: Boolean,
    val errorMessage: String? = null,
    val markupPct: BigDecimal = BigDecimal.ZERO,
    val basis: DiamondMarkupBasis = DiamondMarkupBasis.AdjustedPerCt,
    val costBasisTotal: BigDecimal = BigDecimal.ZERO,
    val sellingPerCt: BigDecimal = BigDecimal.ZERO,
    val sellingTotal: BigDecimal = BigDecimal.ZERO,
    val profitAmount: BigDecimal = BigDecimal.ZERO,
    val impliedMarginPct: BigDecimal = BigDecimal.ZERO,
    val sellingAdjVsBenchmarkPct: BigDecimal? = null,
)

internal data class DiamondTradeProfitResult(
    val valid: Boolean,
    val errorMessage: String? = null,
    val purchasePerCt: BigDecimal = BigDecimal.ZERO,
    val purchaseTotal: BigDecimal = BigDecimal.ZERO,
    val sellingPerCt: BigDecimal = BigDecimal.ZERO,
    val sellingTotal: BigDecimal = BigDecimal.ZERO,
    val additionalExpenses: BigDecimal = BigDecimal.ZERO,
    val totalCostWithExpenses: BigDecimal = BigDecimal.ZERO,
    val grossProfit: BigDecimal = BigDecimal.ZERO,
    val netProfit: BigDecimal = BigDecimal.ZERO,
    val grossMarkupPct: BigDecimal? = null,
    val netMarkupPct: BigDecimal? = null,
    val grossMarginPct: BigDecimal? = null,
    val netMarginPct: BigDecimal? = null,
    val purchaseAdjVsBenchmarkPct: BigDecimal? = null,
    val sellingAdjVsBenchmarkPct: BigDecimal? = null,
)

internal data class DiamondHistoricalComparison(
    val previousPerCt: BigDecimal,
    val currentPerCt: BigDecimal,
    val deltaPerCt: BigDecimal,
    val deltaPct: BigDecimal?,
    val previousDate: String,
    val currentDate: String,
    val previousBracketLabel: String,
    val currentBracketLabel: String,
)

internal data class DiamondPriceImportPreview(
    val valid: Boolean,
    val detectedShape: DiamondBenchmarkShape?,
    val publicationDate: String,
    val recordCount: Int,
    val uniqueBracketCount: Int,
    val rawMedianPrice: BigDecimal?,
    val needsUnitConfirmation: Boolean,
    val suggestedScale: PriceUnitScaleMode,
    val warnings: List<String>,
    val errors: List<String>,
    val entries: List<DiamondPriceEntry>,
)

internal data class DiamondMemoryItem(
    val id: String,
    val savedAtUtc: String,
    val shape: DiamondCalcShape,
    val benchmarkShape: DiamondBenchmarkShape,
    val weightCt: String,
    val colorGrade: String,
    val clarityGrade: String,
    val referencePerCt: String?,
    val publicationDate: String,
    val sourceLabel: String,
    val adjustmentPct: String?,
    val netPerCt: String,
    val netTotal: String,
    // v1.1.0 backward-compatible professional fields
    val referenceBracketLabel: String = "",
    val pricingConvention: String = "",
    val benchmarkTotal: String = "",
    val purchasePerCt: String = "",
    val purchaseTotal: String = "",
    val sellingPerCt: String = "",
    val sellingTotal: String = "",
    val additionalExpenses: String = "",
    val grossProfit: String = "",
    val netProfit: String = "",
    val markupPct: String = "",
    val marginPct: String = "",
    val notes: String = "",
)

internal data class DiamondSyncMetadata(
    val lastSuccessfulSyncUtc: String = "",
    val lastAttemptedSyncUtc: String = "",
    val lastAttemptEpochMs: Long = 0L,
    val lastSyncStatus: String = "Not connected yet — Manual Pricing active",
    val lastSyncError: String = "",
    val roundPublicationDate: String = "None",
    val pearPublicationDate: String = "None",
    val roundRecordCount: Int = 0,
    val pearRecordCount: Int = 0,
    val activeProvider: DiamondPriceProviderMode = DiamondPriceProviderMode.RapaportLogin,
    val isConnected: Boolean = false,
)

internal object DiamondPriceEngine {
    val MC: MathContext = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MIN_ADJUSTMENT = BigDecimal("-100")
    private val FIVE = BigDecimal("5.00")
    private val SIX = BigDecimal("6.00")
    private val TEN = BigDecimal("10.00")

    const val REQUIRED_PROVIDER_DISCLOSURE =
        "Rapaport pricing data is proprietary and requires authorized access. MineralAtlas is an independent application and is not affiliated with or endorsed by Rapaport."

    const val PEAR_BENCHMARK_NOTE =
        "Pear list is used as a trade reference benchmark for fancy shapes—not a shape-specific market valuation. No automatic shape discount is applied."

    const val SI3_COMMERCIAL_NOTE =
        "SI3 is a commercial trade clarity designation, not an official GIA clarity grade."

    const val FANCY_LGD_GUARDRAIL_NOTE =
        "Natural colorless (D–Z) benchmark pricing does not apply automatically to fancy-colored or laboratory-grown diamonds—use Manual Pricing for those stones."

    val COLOR_GRADES: List<String> = ('D'..'Z').map { it.toString() }
    val CLARITY_GRADES: List<String> = listOf("FL", "IF", "VVS1", "VVS2", "VS1", "VS2", "SI1", "SI2", "SI3", "I1", "I2", "I3")
    val DEFAULT_QUICK_PRESETS: List<Int> = listOf(-50, -40, -30, -20, -10, -5, 0, 5, 10, 20, 30, 50, 100)
    val QUICK_DISCOUNT_PRESETS: List<Int> = DEFAULT_QUICK_PRESETS
    val INCREMENTAL_STEPS: List<Int> = listOf(-5, -1, +1, +5)

    val SUPPORTED_CURRENCIES: List<Pair<String, String>> = listOf(
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "CHF" to "CHF ",
        "CAD" to "CA$",
        "AUD" to "A$",
        "ILS" to "₪",
        "AED" to "AED ",
        "INR" to "₹",
        "HKD" to "HK$",
        "JPY" to "¥",
        "SGD" to "S$",
        "CNY" to "¥",
    )

    fun currencySymbolFor(code: String): String =
        SUPPORTED_CURRENCIES.firstOrNull { it.first.equals(code, ignoreCase = true) }?.second
            ?: "${code.uppercase(Locale.US)} "

    fun parsePresetsCsv(raw: String?): List<Int> {
        val parsed = raw.orEmpty()
            .split(',', ';', ' ')
            .mapNotNull { it.trim().replace("%", "").replace("+", "").toIntOrNull() }
            .filter { it >= -99 && it <= 500 }
            .distinct()
            .sorted()
        return if (parsed.isEmpty()) DEFAULT_QUICK_PRESETS else parsed
    }

    fun buildCarouselSteps(
        precision: DiamondAdjustmentPrecision,
        minPct: Int = -99,
        maxPct: Int = 100,
    ): List<BigDecimal> {
        val step = precision.step
        val out = mutableListOf<BigDecimal>()
        var cur = BigDecimal(minPct)
        val limit = BigDecimal(maxPct)
        while (cur <= limit) {
            out += cur.stripTrailingZeros().let { if (it.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else it }
            cur = cur.add(step)
        }
        return out
    }

    fun formatCarouselTick(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "RAP"
        val clean = value.stripTrailingZeros().toPlainString()
        return if (value > BigDecimal.ZERO) "+$clean%" else "$clean%"
    }

    fun parseDecimal(raw: String?): BigDecimal? {
        val clean = raw?.trim()?.replace("$", "")?.replace(",", "")?.replace("%", "")?.trim().orEmpty()
        if (clean.isEmpty() || clean == "-" || clean == "+" || clean == ".") return null
        return runCatching { BigDecimal(clean) }.getOrNull()
    }

    fun formatCurrency(value: BigDecimal, decimals: Int = 2): String =
        value.setScale(decimals.coerceIn(0, 4), RoundingMode.HALF_UP).toPlainString()

    fun formatGroupedCurrency(value: BigDecimal, decimals: Int = 2): String {
        val scaled = value.setScale(decimals.coerceIn(0, 4), RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        val neg = plain.startsWith("-")
        val body = if (neg) plain.substring(1) else plain
        val parts = body.split(".")
        val intPart = parts[0].reversed().chunked(3).joinToString(",").reversed()
        val fracPart = if (parts.size > 1) ".${parts[1]}" else ""
        return (if (neg) "-" else "") + intPart + fracPart
    }

    fun formatPercent(value: BigDecimal, decimals: Int = 2): String {
        val scaled = value.setScale(decimals.coerceIn(0, 4), RoundingMode.HALF_UP).stripTrailingZeros()
        val text = if (scaled.compareTo(BigDecimal.ZERO) == 0) "0" else scaled.toPlainString()
        return if (scaled > BigDecimal.ZERO) "+$text%" else "$text%"
    }

    fun formatSignedMoney(value: BigDecimal, decimals: Int = 2, symbol: String = "$"): String {
        val absText = formatGroupedCurrency(value.abs(), decimals)
        return when {
            value > BigDecimal.ZERO -> "+$symbol$absText"
            value < BigDecimal.ZERO -> "-$symbol$absText"
            else -> "$symbol$absText"
        }
    }

    /**
     * Exact bidirectional calculation from Weight (W), optional Benchmark USD/ct (R),
     * and Signed Adjustment % (D).
     *   Benchmark Total = W × R
     *   P = R × (1 + D/100)
     *   T = W × P
     */
    fun calculateFromAdjustment(
        weightCt: BigDecimal?,
        benchmarkPerCt: BigDecimal?,
        adjustmentPct: BigDecimal?,
    ): DiamondPriceCalculationResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Enter a carat weight greater than zero.")
        }
        if (benchmarkPerCt == null || benchmarkPerCt <= BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Enter a positive benchmark or manual reference price/ct.")
        }
        val adj = adjustmentPct ?: BigDecimal.ZERO
        if (adj < MIN_ADJUSTMENT) {
            return DiamondPriceCalculationResult(false, "Adjustment cannot be below -100%.")
        }
        val factor = BigDecimal.ONE.add(adj.divide(HUNDRED, MC), MC)
        val benchTotal = weightCt.multiply(benchmarkPerCt, MC)
        val netPerCt = benchmarkPerCt.multiply(factor, MC).max(BigDecimal.ZERO)
        val netTotal = weightCt.multiply(netPerCt, MC).max(BigDecimal.ZERO)
        return DiamondPriceCalculationResult(
            valid = true,
            weightCt = weightCt,
            benchmarkPerCt = benchmarkPerCt,
            benchmarkTotal = benchTotal,
            adjustmentPct = adj,
            netPerCt = netPerCt,
            netTotal = netTotal,
            hasReferenceBenchmark = true,
        )
    }

    /**
     * Exact bidirectional calculation from Weight (W), optional Benchmark USD/ct (R),
     * and Net Price/ct (P).
     *   T = W × P
     *   D = (P/R − 1) × 100   (only when R > 0)
     */
    fun calculateFromNetPerCt(
        weightCt: BigDecimal?,
        benchmarkPerCt: BigDecimal?,
        netPerCt: BigDecimal?,
    ): DiamondPriceCalculationResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Enter a carat weight greater than zero.")
        }
        if (netPerCt == null || netPerCt < BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Net price per carat cannot be negative.")
        }
        val netTotal = weightCt.multiply(netPerCt, MC)
        val hasRef = benchmarkPerCt != null && benchmarkPerCt > BigDecimal.ZERO
        val benchTotal = if (hasRef) weightCt.multiply(benchmarkPerCt!!, MC) else null
        val adj = if (hasRef) {
            netPerCt.divide(benchmarkPerCt!!, MC).subtract(BigDecimal.ONE, MC).multiply(HUNDRED, MC)
        } else {
            null
        }
        return DiamondPriceCalculationResult(
            valid = true,
            weightCt = weightCt,
            benchmarkPerCt = if (hasRef) benchmarkPerCt else null,
            benchmarkTotal = benchTotal,
            adjustmentPct = adj,
            netPerCt = netPerCt,
            netTotal = netTotal,
            hasReferenceBenchmark = hasRef,
        )
    }

    /**
     * Exact bidirectional calculation from Weight (W), optional Benchmark USD/ct (R),
     * and Net Total (T).
     *   P = T / W
     *   D = (T / (W × R) − 1) × 100   (only when R > 0)
     */
    fun calculateFromNetTotal(
        weightCt: BigDecimal?,
        benchmarkPerCt: BigDecimal?,
        netTotal: BigDecimal?,
    ): DiamondPriceCalculationResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Enter a carat weight greater than zero.")
        }
        if (netTotal == null || netTotal < BigDecimal.ZERO) {
            return DiamondPriceCalculationResult(false, "Net total price cannot be negative.")
        }
        val netPerCt = netTotal.divide(weightCt, MC)
        val hasRef = benchmarkPerCt != null && benchmarkPerCt > BigDecimal.ZERO
        val benchTotal = if (hasRef) weightCt.multiply(benchmarkPerCt!!, MC) else null
        val adj = if (hasRef) {
            netTotal.divide(benchTotal!!, MC).subtract(BigDecimal.ONE, MC).multiply(HUNDRED, MC)
        } else {
            null
        }
        return DiamondPriceCalculationResult(
            valid = true,
            weightCt = weightCt,
            benchmarkPerCt = if (hasRef) benchmarkPerCt else null,
            benchmarkTotal = benchTotal,
            adjustmentPct = adj,
            netPerCt = netPerCt,
            netTotal = netTotal,
            hasReferenceBenchmark = hasRef,
        )
    }

    fun recalculateForLockMode(
        lockMode: DiamondCalcLockMode,
        weightCt: BigDecimal?,
        benchmarkPerCt: BigDecimal?,
        currentAdjustmentPct: BigDecimal?,
        currentNetPerCt: BigDecimal?,
        currentNetTotal: BigDecimal?,
    ): DiamondPriceCalculationResult = when (lockMode) {
        DiamondCalcLockMode.Discount ->
            if (benchmarkPerCt != null && benchmarkPerCt > BigDecimal.ZERO) {
                calculateFromAdjustment(weightCt, benchmarkPerCt, currentAdjustmentPct ?: BigDecimal.ZERO)
            } else {
                calculateFromNetPerCt(weightCt, null, currentNetPerCt)
            }
        DiamondCalcLockMode.NetPerCt -> calculateFromNetPerCt(weightCt, benchmarkPerCt, currentNetPerCt)
        DiamondCalcLockMode.NetTotal -> calculateFromNetTotal(weightCt, benchmarkPerCt, currentNetTotal)
    }

    /**
     * Centralized Professional Diamond Benchmark Reference Resolver.
     *
     * Rules:
     * 1. Below 6.00 ct: matches the exact applicable weight bracket without silently rounding
     *    0.99 into 1.00 or jumping across gaps (e.g., 0.995 stays unmatched if uncovered).
     * 2. 6.00 ct and above (Traditional List 5 default, `enableList10 = false`):
     *    ALWAYS resolves reference price/ct from the 5.00–5.99 ct (List 5) reference table
     *    regardless of how large the actual stone is (6.5 ct, 10 ct, 25 ct, 50 ct, 100+ ct).
     *    Total valuation ALWAYS uses the actual diamond weight.
     * 3. 10.00 ct and above with `enableList10 = true`:
     *    - 6.00 ct to < 10.00 ct uses List 5.
     *    - >= 10.00 ct uses the available 10-carat reference bracket (without assuming its upper
     *      boundary). If List 10 is unavailable for the selected shape/color/clarity, cleanly
     *      falls back to List 5 and marks `isList10Fallback = true` and
     *      `convention = List10FallbackToList5`.
     * 4. Never fabricates or extrapolates missing prices.
     */
    fun lookupBenchmark(
        entries: List<DiamondPriceEntry>,
        benchmarkShape: DiamondBenchmarkShape,
        weightCt: BigDecimal?,
        colorGrade: String,
        clarityGrade: String,
        mapFlToIf: Boolean = true,
        enableList10: Boolean = false,
    ): DiamondBracketLookupResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondBracketLookupResult(
                matchedEntry = null,
                bracketLabel = null,
                effectiveClarityUsed = clarityGrade,
                usedFlToIfMapping = false,
                statusNote = "Enter a valid carat weight.",
                convention = DiamondPricingConvention.ManualFallback,
                actualWeightCt = weightCt,
            )
        }
        if (entries.isEmpty()) {
            return DiamondBracketLookupResult(
                matchedEntry = null,
                bracketLabel = null,
                effectiveClarityUsed = clarityGrade,
                usedFlToIfMapping = false,
                statusNote = "No active price list loaded — Manual Pricing active.",
                convention = DiamondPricingConvention.ManualFallback,
                actualWeightCt = weightCt,
            )
        }
        val colorUp = colorGrade.trim().uppercase(Locale.US)
        val clarityUp = clarityGrade.trim().uppercase(Locale.US)

        fun resolveForClarity(targetClarity: String, mappedFl: Boolean): DiamondBracketLookupResult? {
            val matchingSpec = entries.filter { e ->
                e.benchmarkShape == benchmarkShape &&
                    e.colorGrade.equals(colorUp, ignoreCase = true) &&
                    e.clarityGrade.equals(targetClarity, ignoreCase = true)
            }
            if (matchingSpec.isEmpty()) return null

            val list5Entry = findList5Entry(matchingSpec)
            val list10Entry = findList10Entry(matchingSpec, weightCt)

            // Case A: Below 6.00 ct -> exact applicable weight bracket
            if (weightCt < SIX) {
                val exact = matchingSpec.firstOrNull { e ->
                    weightCt >= e.minimumCarat && weightCt <= e.maximumCarat
                } ?: return null
                val label = formatBracketLabel(exact)
                val isInsideList5 = exact.minimumCarat.compareTo(FIVE) >= 0 && exact.minimumCarat < SIX
                val conv = if (isInsideList5) DiamondPricingConvention.TraditionalList5 else DiamondPricingConvention.ExactBracket
                val flSuffix = if (mappedFl) " (FL→IF ref)" else ""
                return DiamondBracketLookupResult(
                    matchedEntry = exact,
                    bracketLabel = label,
                    effectiveClarityUsed = targetClarity,
                    usedFlToIfMapping = mappedFl,
                    statusNote = "Matched ${benchmarkShape.key} $label · $colorUp $targetClarity$flSuffix",
                    convention = conv,
                    isList10Fallback = false,
                    actualWeightCt = weightCt,
                )
            }

            // Case B: 10.00 ct or more with List 10 enabled
            if (enableList10 && weightCt >= TEN) {
                if (list10Entry != null) {
                    val label = formatBracketLabel(list10Entry)
                    val flSuffix = if (mappedFl) " (FL→IF ref)" else ""
                    return DiamondBracketLookupResult(
                        matchedEntry = list10Entry,
                        bracketLabel = label,
                        effectiveClarityUsed = targetClarity,
                        usedFlToIfMapping = mappedFl,
                        statusNote = "List 10 reference ($label) applied to ${weightCt.toPlainString()} ct ${benchmarkShape.key} $colorUp $targetClarity$flSuffix",
                        convention = DiamondPricingConvention.List10,
                        isList10Fallback = false,
                        actualWeightCt = weightCt,
                    )
                }
                if (list5Entry != null) {
                    val label = formatBracketLabel(list5Entry)
                    val flSuffix = if (mappedFl) " (FL→IF ref)" else ""
                    return DiamondBracketLookupResult(
                        matchedEntry = list5Entry,
                        bracketLabel = label,
                        effectiveClarityUsed = targetClarity,
                        usedFlToIfMapping = mappedFl,
                        statusNote = "List 10 unavailable for ${benchmarkShape.key} $colorUp $targetClarity — fell back to Traditional List 5 ($label)$flSuffix",
                        convention = DiamondPricingConvention.List10FallbackToList5,
                        isList10Fallback = true,
                        actualWeightCt = weightCt,
                    )
                }
                return null
            }

            // Case C: >= 6.00 ct (Traditional List 5 default, or 6.00–9.99 ct when List 10 is ON)
            if (list5Entry != null) {
                val label = formatBracketLabel(list5Entry)
                val flSuffix = if (mappedFl) " (FL→IF ref)" else ""
                return DiamondBracketLookupResult(
                    matchedEntry = list5Entry,
                    bracketLabel = label,
                    effectiveClarityUsed = targetClarity,
                    usedFlToIfMapping = mappedFl,
                    statusNote = "Traditional List 5 ($label) applied to ${weightCt.toPlainString()} ct ${benchmarkShape.key} $colorUp $targetClarity$flSuffix",
                    convention = DiamondPricingConvention.TraditionalList5,
                    isList10Fallback = false,
                    actualWeightCt = weightCt,
                )
            }
            return null
        }

        // 1. Direct clarity match
        resolveForClarity(clarityUp, mappedFl = false)?.let { return it }

        // 2. Explicit optional FL -> IF mapping
        if (clarityUp == "FL" && mapFlToIf) {
            resolveForClarity("IF", mappedFl = true)?.let { return it }
        }

        return DiamondBracketLookupResult(
            matchedEntry = null,
            bracketLabel = null,
            effectiveClarityUsed = clarityUp,
            usedFlToIfMapping = false,
            statusNote = "No applicable benchmark entry for ${benchmarkShape.key} ${weightCt.toPlainString()} ct $colorUp $clarityUp — Manual Pricing available.",
            convention = DiamondPricingConvention.ManualFallback,
            actualWeightCt = weightCt,
        )
    }

    private fun findList5Entry(specEntries: List<DiamondPriceEntry>): DiamondPriceEntry? =
        specEntries.firstOrNull { e ->
            e.minimumCarat.compareTo(FIVE) == 0 && e.maximumCarat < SIX
        } ?: specEntries
            .filter { e -> e.minimumCarat >= FIVE && e.minimumCarat < SIX }
            .minByOrNull { it.minimumCarat }

    /**
     * Dynamically locates the 10-carat reference bracket without assuming any fixed upper boundary.
     * Supports 10.00–10.99, 10.00–99.99, 10.00–100.00, etc.
     */
    private fun findList10Entry(specEntries: List<DiamondPriceEntry>, actualWeight: BigDecimal): DiamondPriceEntry? {
        val tenPlus = specEntries.filter { it.minimumCarat >= TEN }
        if (tenPlus.isEmpty()) return null
        // If actual weight fits directly inside a specific >=10 bracket, use it; otherwise use the canonical 10.00 bracket
        return tenPlus.firstOrNull { actualWeight >= it.minimumCarat && actualWeight <= it.maximumCarat }
            ?: tenPlus.firstOrNull { it.minimumCarat.compareTo(TEN) == 0 }
            ?: tenPlus.minByOrNull { it.minimumCarat }
    }

    fun formatBracketLabel(entry: DiamondPriceEntry): String =
        "${entry.minimumCarat.toPlainString()}–${entry.maximumCarat.toPlainString()} ct"

    fun inspectPriceListBrackets(
        entries: List<DiamondPriceEntry>,
        shape: DiamondBenchmarkShape,
    ): DiamondListBracketSummary {
        val filtered = entries.filter { it.benchmarkShape == shape }
        val brackets = filtered
            .map { it.minimumCarat to it.maximumCarat }
            .distinct()
            .sortedBy { it.first }
        val list5 = brackets.firstOrNull { it.first.compareTo(FIVE) == 0 && it.second < SIX }
            ?: brackets.firstOrNull { it.first >= FIVE && it.first < SIX }
        val list10 = brackets.firstOrNull { it.first.compareTo(TEN) == 0 }
            ?: brackets.firstOrNull { it.first >= TEN }
        return DiamondListBracketSummary(
            shape = shape,
            totalRecords = filtered.size,
            brackets = brackets,
            hasList5 = list5 != null,
            hasList10 = list10 != null,
            list5Label = list5?.let { "${it.first.toPlainString()}–${it.second.toPlainString()} ct" },
            list10Label = list10?.let { "${it.first.toPlainString()}–${it.second.toPlainString()} ct" },
        )
    }

    /**
     * Calculates selling price and profit from a configured Markup % against an explicit basis
     * (Benchmark List Price, Adjusted Purchase $/ct, or Purchase Total).
     * Never falsely combines markup % with discount %.
     */
    fun calculateMarkup(
        weightCt: BigDecimal?,
        markupPct: BigDecimal?,
        basis: DiamondMarkupBasis,
        benchmarkPerCt: BigDecimal?,
        adjustedPurchasePerCt: BigDecimal?,
        purchaseTotalOverride: BigDecimal? = null,
    ): DiamondMarkupResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondMarkupResult(false, "Enter a valid carat weight first.")
        }
        if (markupPct == null || markupPct < MIN_ADJUSTMENT) {
            return DiamondMarkupResult(false, "Enter a valid markup percentage (>= -100%).")
        }
        val costTotal: BigDecimal = when (basis) {
            DiamondMarkupBasis.BenchmarkList -> {
                if (benchmarkPerCt == null || benchmarkPerCt <= BigDecimal.ZERO) {
                    return DiamondMarkupResult(false, "Benchmark list price is unavailable for Benchmark markup basis.")
                }
                weightCt.multiply(benchmarkPerCt, MC)
            }
            DiamondMarkupBasis.AdjustedPerCt -> {
                if (adjustedPurchasePerCt == null || adjustedPurchasePerCt <= BigDecimal.ZERO) {
                    return DiamondMarkupResult(false, "Enter a positive adjusted purchase $/ct.")
                }
                weightCt.multiply(adjustedPurchasePerCt, MC)
            }
            DiamondMarkupBasis.PurchaseTotal -> {
                val baseTotal = purchaseTotalOverride
                    ?: adjustedPurchasePerCt?.multiply(weightCt, MC)
                if (baseTotal == null || baseTotal <= BigDecimal.ZERO) {
                    return DiamondMarkupResult(false, "Enter a positive purchase total.")
                }
                baseTotal
            }
        }
        val factor = BigDecimal.ONE.add(markupPct.divide(HUNDRED, MC), MC)
        val sellingTotal = costTotal.multiply(factor, MC).max(BigDecimal.ZERO)
        val sellingPerCt = sellingTotal.divide(weightCt, MC)
        val profit = sellingTotal.subtract(costTotal, MC)
        val marginPct = if (sellingTotal > BigDecimal.ZERO) {
            profit.divide(sellingTotal, MC).multiply(HUNDRED, MC)
        } else {
            BigDecimal.ZERO
        }
        val sellAdjVsBench = if (benchmarkPerCt != null && benchmarkPerCt > BigDecimal.ZERO) {
            sellingPerCt.divide(benchmarkPerCt, MC).subtract(BigDecimal.ONE, MC).multiply(HUNDRED, MC)
        } else {
            null
        }
        return DiamondMarkupResult(
            valid = true,
            markupPct = markupPct,
            basis = basis,
            costBasisTotal = costTotal,
            sellingPerCt = sellingPerCt,
            sellingTotal = sellingTotal,
            profitAmount = profit,
            impliedMarginPct = marginPct,
            sellingAdjVsBenchmarkPct = sellAdjVsBench,
        )
    }

    /**
     * Exact professional dealer Purchase / Selling / Expenses / Profit / Markup / Margin solver.
     *
     * Formulas:
     *   Gross Profit = Selling Total − Purchase Total
     *   Net Profit = Selling Total − Purchase Total − Additional Expenses
     *   Gross Markup % = Gross Profit / Purchase Total × 100
     *   Net Markup % = Net Profit / (Purchase Total + Additional Expenses) × 100
     *   Gross Margin % = Gross Profit / Selling Total × 100
     *   Net Margin % = Net Profit / Selling Total × 100
     */
    fun calculateTradeProfit(
        weightCt: BigDecimal?,
        benchmarkPerCt: BigDecimal?,
        purchaseTotal: BigDecimal?,
        sellingTotal: BigDecimal?,
        additionalExpenses: BigDecimal? = BigDecimal.ZERO,
    ): DiamondTradeProfitResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondTradeProfitResult(false, "Enter a valid carat weight.")
        }
        if (purchaseTotal == null || purchaseTotal < BigDecimal.ZERO) {
            return DiamondTradeProfitResult(false, "Enter a valid non-negative purchase price.")
        }
        if (sellingTotal == null || sellingTotal < BigDecimal.ZERO) {
            return DiamondTradeProfitResult(false, "Enter a valid non-negative selling price.")
        }
        val expenses = (additionalExpenses ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
        val purchasePerCt = purchaseTotal.divide(weightCt, MC)
        val sellingPerCt = sellingTotal.divide(weightCt, MC)
        val totalCost = purchaseTotal.add(expenses, MC)
        val grossProfit = sellingTotal.subtract(purchaseTotal, MC)
        val netProfit = sellingTotal.subtract(totalCost, MC)

        val grossMarkupPct = if (purchaseTotal > BigDecimal.ZERO) {
            grossProfit.divide(purchaseTotal, MC).multiply(HUNDRED, MC)
        } else null
        val netMarkupPct = if (totalCost > BigDecimal.ZERO) {
            netProfit.divide(totalCost, MC).multiply(HUNDRED, MC)
        } else null
        val grossMarginPct = if (sellingTotal > BigDecimal.ZERO) {
            grossProfit.divide(sellingTotal, MC).multiply(HUNDRED, MC)
        } else null
        val netMarginPct = if (sellingTotal > BigDecimal.ZERO) {
            netProfit.divide(sellingTotal, MC).multiply(HUNDRED, MC)
        } else null

        val hasBench = benchmarkPerCt != null && benchmarkPerCt > BigDecimal.ZERO
        val buyAdj = if (hasBench) {
            purchasePerCt.divide(benchmarkPerCt!!, MC).subtract(BigDecimal.ONE, MC).multiply(HUNDRED, MC)
        } else null
        val sellAdj = if (hasBench) {
            sellingPerCt.divide(benchmarkPerCt!!, MC).subtract(BigDecimal.ONE, MC).multiply(HUNDRED, MC)
        } else null

        return DiamondTradeProfitResult(
            valid = true,
            purchasePerCt = purchasePerCt,
            purchaseTotal = purchaseTotal,
            sellingPerCt = sellingPerCt,
            sellingTotal = sellingTotal,
            additionalExpenses = expenses,
            totalCostWithExpenses = totalCost,
            grossProfit = grossProfit,
            netProfit = netProfit,
            grossMarkupPct = grossMarkupPct,
            netMarkupPct = netMarkupPct,
            grossMarginPct = grossMarginPct,
            netMarginPct = netMarginPct,
            purchaseAdjVsBenchmarkPct = buyAdj,
            sellingAdjVsBenchmarkPct = sellAdj,
        )
    }

    fun compareHistoricalBenchmark(
        currentLookup: DiamondBracketLookupResult,
        previousLookup: DiamondBracketLookupResult,
    ): DiamondHistoricalComparison? {
        val curr = currentLookup.matchedEntry ?: return null
        val prev = previousLookup.matchedEntry ?: return null
        val delta = curr.pricePerCarat.subtract(prev.pricePerCarat, MC)
        val deltaPct = if (prev.pricePerCarat > BigDecimal.ZERO) {
            delta.divide(prev.pricePerCarat, MC).multiply(HUNDRED, MC)
        } else null
        return DiamondHistoricalComparison(
            previousPerCt = prev.pricePerCarat,
            currentPerCt = curr.pricePerCarat,
            deltaPerCt = delta,
            deltaPct = deltaPct,
            previousDate = prev.publicationDate,
            currentDate = curr.publicationDate,
            previousBracketLabel = previousLookup.bracketLabel ?: formatBracketLabel(prev),
            currentBracketLabel = currentLookup.bracketLabel ?: formatBracketLabel(curr),
        )
    }

    fun convertFromUsd(usdAmount: BigDecimal, ratePerUsd: BigDecimal?): BigDecimal? {
        if (ratePerUsd == null || ratePerUsd <= BigDecimal.ZERO) return null
        return usdAmount.multiply(ratePerUsd, MC)
    }

    /**
     * Formats individual calculation copy text (Compact, Detailed, or Dealer Memo).
     * Never copies secrets, raw API responses, or bulk matrices.
     */
    fun formatCopyText(
        format: DiamondCopyFormat,
        shape: DiamondCalcShape,
        benchmarkShape: DiamondBenchmarkShape,
        colorGrade: String,
        clarityGrade: String,
        result: DiamondPriceCalculationResult,
        sourceLabel: String,
        publicationDate: String,
        bracketLabel: String? = null,
        convention: DiamondPricingConvention? = null,
    ): String {
        if (!result.valid) return "Incomplete calculation"
        val wStr = result.weightCt.setScale(2, RoundingMode.HALF_UP).toPlainString()
        val pStr = "$${formatCurrency(result.netPerCt, 0)}/ct"
        val tStr = "$${formatCurrency(result.netTotal, 0)}"
        val adjStr = result.adjustmentPct?.let { " ${formatPercent(it, 2)}" }.orEmpty()
        return when (format) {
            DiamondCopyFormat.Compact ->
                "$wStr $colorGrade $clarityGrade ${shape.code}$adjStr | $pStr | $tStr"
            DiamondCopyFormat.DealerNotation ->
                "${shape.label} ${result.weightCt.toPlainString()}ct $colorGrade/$clarityGrade" +
                    (result.adjustmentPct?.let { " (${formatPercent(it, 2)} off ${benchmarkShape.key} ref${bracketLabel?.let { b -> " $b" }.orEmpty()})" } ?: " (Manual)") +
                    " -> $${formatCurrency(result.netPerCt, 2)}/ct | Total $${formatCurrency(result.netTotal, 2)}"
            DiamondCopyFormat.Detailed -> buildString {
                appendLine("Diamond Price Calculation")
                appendLine("Spec: ${result.weightCt.toPlainString()} ct ${shape.label} · Color $colorGrade · Clarity $clarityGrade")
                if (result.hasReferenceBenchmark && result.benchmarkPerCt != null && result.benchmarkTotal != null) {
                    val bracketPart = bracketLabel?.let { " · Ref Table: $it" }.orEmpty()
                    val convPart = convention?.let { " · ${it.label}" }.orEmpty()
                    appendLine("Reference ($sourceLabel · ${benchmarkShape.key}$bracketPart$convPart · Date: $publicationDate): $${formatCurrency(result.benchmarkPerCt, 2)}/ct (Total $${formatCurrency(result.benchmarkTotal, 2)})")
                    result.adjustmentPct?.let { appendLine("Adjustment: ${formatPercent(it, 2)}") }
                } else {
                    appendLine("Source: Manual Pricing (no benchmark discount)")
                }
                append("Net: $${formatCurrency(result.netPerCt, 2)}/ct · Net Total: $${formatCurrency(result.netTotal, 2)}")
            }
        }
    }
}

internal object DiamondPriceListParser {

    /**
     * Validates raw CSV text (e.g. authorized user CSV import or Rapaport CSV).
     * Rejects HTML login pages, auth errors, empty content, malformed/overlapping brackets,
     * duplicates, and negative prices. Detects shape from content (not filename alone) and
     * flags ambiguous 100× pricing units for explicit confirmation.
     */
    fun inspectAndParseCsv(
        rawText: String,
        priceListId: String,
        sourceLabel: String,
        importedAtUtc: String,
        explicitScale: PriceUnitScaleMode? = null,
    ): DiamondPriceImportPreview {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return invalidPreview("Imported file is empty.")
        }
        val lowerHead = trimmed.take(400).lowercase(Locale.US)
        if (listOf("<html", "<!doctype", "<form", "login", "unauthorized", "access denied").any { lowerHead.contains(it) }) {
            return invalidPreview("Rejected non-CSV response (looks like HTML login or authentication error page).")
        }

        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return invalidPreview("No data rows found in CSV.")

        val delimiter = when {
            lines.first().count { it == ';' } > lines.first().count { it == ',' } -> ';'
            lines.first().count { it == '\t' } > lines.first().count { it == ',' } -> '\t'
            else -> ','
        }

        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()

        val firstCols = splitCsvLine(lines.first(), delimiter)
        val hasHeader = firstCols.any {
            it.lowercase(Locale.US) in setOf("shape", "clarity", "color", "low_size", "high_size", "caratprice", "price", "date")
        }
        val dataLines = if (hasHeader) lines.drop(1) else lines
        if (dataLines.isEmpty()) return invalidPreview("CSV contains only a header row and zero price records.")

        data class RawRow(
            val shape: DiamondBenchmarkShape,
            val clarity: String,
            val color: String,
            val minCt: BigDecimal,
            val maxCt: BigDecimal,
            val rawPrice: BigDecimal,
            val pubDate: String,
        )

        val rows = mutableListOf<RawRow>()
        val seenKeys = mutableSetOf<String>()
        var duplicateCount = 0

        dataLines.forEachIndexed { idx, line ->
            val cols = splitCsvLine(line, delimiter)
            if (cols.size < 6) {
                errors += "Row ${idx + 1}: expected at least 6 columns (shape, clarity, color, low_size, high_size, price[, date])."
                return@forEachIndexed
            }
            val shapeRaw = cols[0].trim().uppercase(Locale.US)
            val shape = when {
                shapeRaw in setOf("BR", "RD", "ROUND", "RB") -> DiamondBenchmarkShape.Round
                shapeRaw in setOf("PS", "PR", "PEAR", "FANCY") -> DiamondBenchmarkShape.Pear
                else -> {
                    errors += "Row ${idx + 1}: unrecognized benchmark shape '${cols[0]}'."
                    return@forEachIndexed
                }
            }
            val col1IsDecimal = DiamondPriceEngine.parseDecimal(cols[1]) != null
            val clarity: String
            val color: String
            val minCt: BigDecimal?
            val maxCt: BigDecimal?
            if (col1IsDecimal) {
                minCt = DiamondPriceEngine.parseDecimal(cols[1])
                maxCt = DiamondPriceEngine.parseDecimal(cols[2])
                color = cols[3].trim().uppercase(Locale.US)
                clarity = cols[4].trim().uppercase(Locale.US)
            } else {
                clarity = cols[1].trim().uppercase(Locale.US)
                color = cols[2].trim().uppercase(Locale.US)
                minCt = DiamondPriceEngine.parseDecimal(cols[3])
                maxCt = DiamondPriceEngine.parseDecimal(cols[4])
            }
            val price = DiamondPriceEngine.parseDecimal(cols[5])
            val dateVal = cols.getOrNull(6)?.trim()?.ifBlank { "Unknown" } ?: "Unknown"

            if (color !in DiamondPriceEngine.COLOR_GRADES) {
                errors += "Row ${idx + 1}: unsupported color grade '$color'."
                return@forEachIndexed
            }
            if (clarity !in DiamondPriceEngine.CLARITY_GRADES) {
                errors += "Row ${idx + 1}: unsupported clarity grade '$clarity'."
                return@forEachIndexed
            }
            if (minCt == null || maxCt == null || minCt <= BigDecimal.ZERO || maxCt < minCt) {
                errors += "Row ${idx + 1}: invalid weight bracket '${cols[3]}..${cols[4]}'."
                return@forEachIndexed
            }
            if (price == null || price <= BigDecimal.ZERO) {
                errors += "Row ${idx + 1}: invalid non-positive price '${cols[5]}'."
                return@forEachIndexed
            }
            val key = "${shape.key}|${minCt.stripTrailingZeros().toPlainString()}|${maxCt.stripTrailingZeros().toPlainString()}|$color|$clarity"
            if (!seenKeys.add(key)) {
                duplicateCount++
                return@forEachIndexed
            }
            rows += RawRow(shape, clarity, color, minCt, maxCt, price, dateVal)
        }

        if (duplicateCount > 0) warnings += "Skipped $duplicateCount duplicate row(s)."
        if (rows.isEmpty()) {
            return invalidPreview(errors.firstOrNull() ?: "No valid pricing records found.")
        }

        val shapes = rows.map { it.shape }.toSet()
        if (shapes.size > 1) {
            warnings += "File contains both Round and Pear rows; each shape is indexed separately."
        }

        val grouped = rows.groupBy { Triple(it.shape, it.color, it.clarity) }
        for ((grp, list) in grouped) {
            val sorted = list.sortedBy { it.minCt }
            for (i in 0 until sorted.size - 1) {
                if (sorted[i].maxCt >= sorted[i + 1].minCt) {
                    errors += "Overlapping weight brackets for ${grp.first.key} ${grp.second} ${grp.third}: " +
                        "${sorted[i].minCt}–${sorted[i].maxCt} overlaps ${sorted[i + 1].minCt}–${sorted[i + 1].maxCt}."
                    break
                }
            }
        }

        if (errors.isNotEmpty()) {
            return DiamondPriceImportPreview(
                valid = false,
                detectedShape = rows.firstOrNull()?.shape,
                publicationDate = rows.firstOrNull { it.pubDate != "Unknown" }?.pubDate ?: "Unknown",
                recordCount = 0,
                uniqueBracketCount = 0,
                rawMedianPrice = null,
                needsUnitConfirmation = false,
                suggestedScale = PriceUnitScaleMode.FullDollars,
                warnings = warnings,
                errors = errors.take(10),
                entries = emptyList(),
            )
        }

        val sortedPrices = rows.map { it.rawPrice }.sorted()
        val median = sortedPrices[sortedPrices.size / 2]
        val looksLikeHundreds = median < BigDecimal("800")
        val suggestedScale = if (looksLikeHundreds) PriceUnitScaleMode.PrintedHundreds else PriceUnitScaleMode.FullDollars
        val needsConfirm = explicitScale == null && looksLikeHundreds
        val activeScale = explicitScale ?: suggestedScale
        if (needsConfirm) {
            warnings += "Raw median price is ${median.toPlainString()} — please confirm whether prices are Printed Hundreds (×100) or Full USD/ct (×1) before importing."
        }

        val pubDate = rows.firstOrNull { it.pubDate != "Unknown" }?.pubDate ?: "Unknown"
        if (pubDate == "Unknown") warnings += "Publication date not found in file — displayed honestly as Unknown."

        val entries = rows.map { r ->
            DiamondPriceEntry(
                priceListId = priceListId,
                benchmarkShape = r.shape,
                minimumCarat = r.minCt,
                maximumCarat = r.maxCt,
                colorGrade = r.color,
                clarityGrade = r.clarity,
                pricePerCarat = r.rawPrice.multiply(activeScale.multiplier, DiamondPriceEngine.MC),
                currency = "USD",
                publicationDate = pubDate,
                pricingSource = sourceLabel,
                importedAtUtc = importedAtUtc,
            )
        }

        val uniqueBrackets = entries.map { "${it.minimumCarat.toPlainString()}-${it.maximumCarat.toPlainString()}" }.toSet().size
        return DiamondPriceImportPreview(
            valid = true,
            detectedShape = if (shapes.size == 1) shapes.first() else DiamondBenchmarkShape.Round,
            publicationDate = pubDate,
            recordCount = entries.size,
            uniqueBracketCount = uniqueBrackets,
            rawMedianPrice = median,
            needsUnitConfirmation = needsConfirm,
            suggestedScale = suggestedScale,
            warnings = warnings,
            errors = emptyList(),
            entries = entries,
        )
    }

    /**
     * Serializes validated pricing records to MineralAtlas-compatible normalized CSV
     * (Full USD/ct units, preserving effective dates and round-trip compatibility).
     */
    fun formatNormalizedCsv(entries: List<DiamondPriceEntry>): String = buildString {
        appendLine("Shape,Clarity,Color,Low_Size,High_Size,CaratPrice,Date")
        entries
            .sortedWith(
                compareBy<DiamondPriceEntry> { it.benchmarkShape.ordinal }
                    .thenBy { it.minimumCarat }
                    .thenBy { DiamondPriceEngine.COLOR_GRADES.indexOf(it.colorGrade).let { i -> if (i < 0) 99 else i } }
                    .thenBy { DiamondPriceEngine.CLARITY_GRADES.indexOf(it.clarityGrade).let { i -> if (i < 0) 99 else i } },
            )
            .forEach { e ->
                val shapeCode = if (e.benchmarkShape == DiamondBenchmarkShape.Round) "BR" else "PS"
                val price = e.pricePerCarat.setScale(2, RoundingMode.HALF_UP).toPlainString()
                appendLine("$shapeCode,${e.clarityGrade},${e.colorGrade},${e.minimumCarat.toPlainString()},${e.maximumCarat.toPlainString()},$price,${e.publicationDate}")
            }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    out += cur.toString().trim()
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        out += cur.toString().trim()
        return out
    }

    private fun invalidPreview(reason: String) = DiamondPriceImportPreview(
        valid = false,
        detectedShape = null,
        publicationDate = "Unknown",
        recordCount = 0,
        uniqueBracketCount = 0,
        rawMedianPrice = null,
        needsUnitConfirmation = false,
        suggestedScale = PriceUnitScaleMode.FullDollars,
        warnings = emptyList(),
        errors = listOf(reason),
        entries = emptyList(),
    )
}

/**
 * Strictly FICTIONAL demonstration fixtures for offline workflow exploration and automated tests.
 * Uses clean round synthetic numbers (e.g. $10,000/ct for 1.50–1.99 F VS1 Round) — NEVER real Rapaport data.
 */
internal object DiamondFictionalFixtures {
    const val FIXTURE_DATE = "Fictional Demo Fixture (Synthetic)"

    fun buildFixtureEntries(): List<DiamondPriceEntry> {
        val brackets = listOf(
            BigDecimal("0.30") to BigDecimal("0.39") to BigDecimal("2000"),
            BigDecimal("0.50") to BigDecimal("0.69") to BigDecimal("3500"),
            BigDecimal("0.70") to BigDecimal("0.89") to BigDecimal("5000"),
            BigDecimal("0.90") to BigDecimal("0.99") to BigDecimal("6500"),
            BigDecimal("1.00") to BigDecimal("1.49") to BigDecimal("8500"),
            BigDecimal("1.50") to BigDecimal("1.99") to BigDecimal("10000"),
            BigDecimal("2.00") to BigDecimal("2.99") to BigDecimal("14000"),
            BigDecimal("3.00") to BigDecimal("3.99") to BigDecimal("20000"),
            BigDecimal("4.00") to BigDecimal("4.99") to BigDecimal("26000"),
            BigDecimal("5.00") to BigDecimal("5.99") to BigDecimal("32000"),
            BigDecimal("10.00") to BigDecimal("10.99") to BigDecimal("48000"),
        )
        val colors = listOf("D" to 1.25, "E" to 1.12, "F" to 1.00, "G" to 0.90, "H" to 0.80, "I" to 0.70, "J" to 0.60)
        val clarities = listOf("IF" to 1.30, "VVS1" to 1.20, "VVS2" to 1.10, "VS1" to 1.00, "VS2" to 0.90, "SI1" to 0.75, "SI2" to 0.60, "I1" to 0.40)

        val out = mutableListOf<DiamondPriceEntry>()
        for (shape in DiamondBenchmarkShape.entries) {
            val shapeMult = if (shape == DiamondBenchmarkShape.Round) 1.0 else 0.85
            for ((range, basePrice) in brackets) {
                for ((col, cMult) in colors) {
                    for ((clar, clMult) in clarities) {
                        val raw = basePrice.multiply(BigDecimal.valueOf(shapeMult * cMult * clMult), DiamondPriceEngine.MC)
                        val rounded100 = raw.divide(BigDecimal("100"), 0, RoundingMode.HALF_UP).multiply(BigDecimal("100"))
                        out += DiamondPriceEntry(
                            priceListId = "fixture_${shape.key.lowercase(Locale.US)}",
                            benchmarkShape = shape,
                            minimumCarat = range.first,
                            maximumCarat = range.second,
                            colorGrade = col,
                            clarityGrade = clar,
                            pricePerCarat = rounded100,
                            currency = "USD",
                            publicationDate = FIXTURE_DATE,
                            pricingSource = "Fictional Demo Fixture",
                            importedAtUtc = "Synthetic Demo",
                        )
                    }
                }
            }
        }
        return out
    }
}
