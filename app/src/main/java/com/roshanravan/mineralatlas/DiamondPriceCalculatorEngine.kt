package com.roshanravan.mineralatlas

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/**
 * MA-008 — Pure Kotlin Exact-Decimal Diamond Price Calculator Engine (KMP-ready, zero Android imports).
 *
 * Uses `java.math.BigDecimal` with `MathContext.DECIMAL128` throughout to avoid floating-point
 * drift and intermediate rounding errors. Supports bidirectional editing across Discount %,
 * Net Price/ct, and Net Total; exact bracket lookup; CSV & JSON validation/normalization with
 * explicit 100× protection; fictional demo fixtures; memory entries; and dealer copy formats.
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
    ModernApi("modern_api", "Modern API", true),
    LegacyApi("legacy_api", "Legacy CSV Endpoint", true),
    Manual("manual", "Manual Pricing", false),
    AuthorizedCsv("authorized_csv", "Authorized CSV Import", false),
    FictionalFixture("fictional_fixture", "Fictional Demo Pricing", false);

    companion object {
        fun fromKey(raw: String?): DiamondPriceProviderMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ModernApi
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
    val activeProvider: DiamondPriceProviderMode = DiamondPriceProviderMode.ModernApi,
    val isConnected: Boolean = false,
)

internal object DiamondPriceEngine {
    val MC: MathContext = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MIN_ADJUSTMENT = BigDecimal("-100")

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
    val QUICK_DISCOUNT_PRESETS: List<Int> = listOf(-5, -10, -15, -20, -25, -30, -35, -40, -45, -50)
    val INCREMENTAL_STEPS: List<Int> = listOf(-5, -1, +1, +5)

    fun parseDecimal(raw: String?): BigDecimal? {
        val clean = raw?.trim()?.replace("$", "")?.replace(",", "")?.replace("%", "")?.trim().orEmpty()
        if (clean.isEmpty() || clean == "-" || clean == "+" || clean == ".") return null
        return runCatching { BigDecimal(clean) }.getOrNull()
    }

    fun formatCurrency(value: BigDecimal, decimals: Int = 2): String =
        value.setScale(decimals.coerceIn(0, 4), RoundingMode.HALF_UP).toPlainString()

    fun formatPercent(value: BigDecimal, decimals: Int = 2): String {
        val scaled = value.setScale(decimals.coerceIn(0, 4), RoundingMode.HALF_UP).stripTrailingZeros()
        val text = if (scaled.compareTo(BigDecimal.ZERO) == 0) "0" else scaled.toPlainString()
        return if (scaled > BigDecimal.ZERO) "+$text%" else "$text%"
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
            return DiamondPriceCalculationResult(false, "Carat weight must be greater than zero.")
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
            return DiamondPriceCalculationResult(false, "Carat weight must be greater than zero.")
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
            return DiamondPriceCalculationResult(false, "Carat weight must be greater than zero.")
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
                calculateFromNetPerCt(weightCt, null, currentNetPerCt ?: BigDecimal.ZERO)
            }
        DiamondCalcLockMode.NetPerCt -> calculateFromNetPerCt(weightCt, benchmarkPerCt, currentNetPerCt)
        DiamondCalcLockMode.NetTotal -> calculateFromNetTotal(weightCt, benchmarkPerCt, currentNetTotal)
    }

    /**
     * Resolves an exact weight bracket from active entries without ever silently rounding
     * 0.99 into 1.00 or extrapolating missing grades/weights.
     */
    fun lookupBenchmark(
        entries: List<DiamondPriceEntry>,
        benchmarkShape: DiamondBenchmarkShape,
        weightCt: BigDecimal?,
        colorGrade: String,
        clarityGrade: String,
        mapFlToIf: Boolean = true,
    ): DiamondBracketLookupResult {
        if (weightCt == null || weightCt <= BigDecimal.ZERO) {
            return DiamondBracketLookupResult(null, null, clarityGrade, false, "Enter a valid carat weight.")
        }
        if (entries.isEmpty()) {
            return DiamondBracketLookupResult(null, null, clarityGrade, false, "No active price list loaded — Manual Pricing active.")
        }
        val colorUp = colorGrade.trim().uppercase(Locale.US)
        val clarityUp = clarityGrade.trim().uppercase(Locale.US)
        val exact = entries.firstOrNull { e ->
            e.benchmarkShape == benchmarkShape &&
                e.colorGrade.equals(colorUp, ignoreCase = true) &&
                e.clarityGrade.equals(clarityUp, ignoreCase = true) &&
                weightCt >= e.minimumCarat &&
                weightCt <= e.maximumCarat
        }
        if (exact != null) {
            return DiamondBracketLookupResult(
                matchedEntry = exact,
                bracketLabel = "${exact.minimumCarat.toPlainString()}–${exact.maximumCarat.toPlainString()} ct",
                effectiveClarityUsed = exact.clarityGrade,
                usedFlToIfMapping = false,
                statusNote = "Matched ${benchmarkShape.key} ${exact.minimumCarat.toPlainString()}–${exact.maximumCarat.toPlainString()} ct · $colorUp $clarityUp",
            )
        }
        // Explicit, optional FL -> IF reference mapping
        if (clarityUp == "FL" && mapFlToIf) {
            val ifMatch = entries.firstOrNull { e ->
                e.benchmarkShape == benchmarkShape &&
                    e.colorGrade.equals(colorUp, ignoreCase = true) &&
                    e.clarityGrade.equals("IF", ignoreCase = true) &&
                    weightCt >= e.minimumCarat &&
                    weightCt <= e.maximumCarat
            }
            if (ifMatch != null) {
                return DiamondBracketLookupResult(
                    matchedEntry = ifMatch,
                    bracketLabel = "${ifMatch.minimumCarat.toPlainString()}–${ifMatch.maximumCarat.toPlainString()} ct",
                    effectiveClarityUsed = "IF",
                    usedFlToIfMapping = true,
                    statusNote = "FL mapped explicitly to IF reference (${ifMatch.minimumCarat.toPlainString()}–${ifMatch.maximumCarat.toPlainString()} ct)",
                )
            }
        }
        return DiamondBracketLookupResult(
            matchedEntry = null,
            bracketLabel = null,
            effectiveClarityUsed = clarityUp,
            usedFlToIfMapping = false,
            statusNote = "No benchmark entry for ${benchmarkShape.key} ${weightCt.toPlainString()} ct $colorUp $clarityUp — Manual Pricing available.",
        )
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
                    (result.adjustmentPct?.let { " (${formatPercent(it, 2)} off ${benchmarkShape.key} ref)" } ?: " (Manual)") +
                    " -> $${formatCurrency(result.netPerCt, 2)}/ct | Total $${formatCurrency(result.netTotal, 2)}"
            DiamondCopyFormat.Detailed -> buildString {
                appendLine("Diamond Price Calculation")
                appendLine("Spec: ${result.weightCt.toPlainString()} ct ${shape.label} · Color $colorGrade · Clarity $clarityGrade")
                if (result.hasReferenceBenchmark && result.benchmarkPerCt != null && result.benchmarkTotal != null) {
                    appendLine("Reference ($sourceLabel · ${benchmarkShape.key} · Date: $publicationDate): $${formatCurrency(result.benchmarkPerCt, 2)}/ct (Total $${formatCurrency(result.benchmarkTotal, 2)})")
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
     * Validates raw CSV text (e.g. authorized user CSV import or legacy CSV test fixture).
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

        // Detect optional header row
        val firstCols = splitCsvLine(lines.first(), delimiter)
        val hasHeader = firstCols.any {
            it.lowercase(Locale.US) in setOf("shape", "clarity", "color", "low_size", "high_size", "caratprice", "price", "date")
        }
        val dataLines = if (hasHeader) lines.drop(1) else lines
        if (dataLines.isEmpty()) return invalidPreview("CSV contains only a header row and zero price records.")

        // Temporary raw rows before optional scale confirmation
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
            // Support both (Shape, Clarity, Color, Low, High, Price, Date) and (Shape, Low, High, Color, Clarity, Price, Date)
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

        // Check overlapping weight brackets for identical (shape, color, clarity)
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
        // 100× safety check: printed lists often express hundreds (median < 800), electronic lists full USD (median >= 800)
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
     * Separate parser for Modern API JSON normalized list records (e.g.
     * `{"shape":"Round","low_size":1.50,"high_size":1.99,"color":"F","clarity":"VS1","caratprice":"10000.0000","date":"..."}`).
     * Pure Kotlin minimal JSON array/object parser so it runs cleanly in JVM unit tests without Android org.json stubs!
     */
    fun inspectAndParseModernJson(
        rawJson: String,
        priceListId: String,
        sourceLabel: String,
        importedAtUtc: String,
        explicitScale: PriceUnitScaleMode? = PriceUnitScaleMode.FullDollars,
    ): DiamondPriceImportPreview {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || (!trimmed.startsWith("[") && !trimmed.startsWith("{"))) {
            return invalidPreview("Rejected non-JSON response.")
        }
        val objPattern = Regex("""\{[^{}]+\}""")
        val matches = objPattern.findAll(trimmed).toList()
        if (matches.isEmpty()) return invalidPreview("No pricing objects found in JSON payload.")

        fun extractField(obj: String, key: String): String? {
            val m = Regex(""""$key"\s*:\s*(?:"([^"]*)"|([0-9.+\-]+))""", RegexOption.IGNORE_CASE).find(obj)
            return m?.groups?.get(1)?.value ?: m?.groups?.get(2)?.value
        }

        val csvLines = mutableListOf("shape,low_size,high_size,color,clarity,caratprice,date")
        for (m in matches) {
            val o = m.value
            val sh = extractField(o, "shape") ?: continue
            val low = extractField(o, "low_size") ?: continue
            val high = extractField(o, "high_size") ?: continue
            val col = extractField(o, "color") ?: continue
            val clar = extractField(o, "clarity") ?: continue
            val price = extractField(o, "caratprice") ?: extractField(o, "price") ?: continue
            val dt = extractField(o, "date") ?: "Unknown"
            csvLines += "$sh,$low,$high,$col,$clar,$price,$dt"
        }
        if (csvLines.size <= 1) return invalidPreview("JSON response does not match expected diamond price list schema.")
        return inspectAndParseCsv(
            rawText = csvLines.joinToString("\n"),
            priceListId = priceListId,
            sourceLabel = sourceLabel,
            importedAtUtc = importedAtUtc,
            explicitScale = explicitScale,
        )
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
            BigDecimal("5.00") to BigDecimal("5.99") to BigDecimal("32000"),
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
                        // Round synthetic demo prices cleanly to nearest $100; 1.50–1.99 F VS1 Round = exact $10,000!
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
