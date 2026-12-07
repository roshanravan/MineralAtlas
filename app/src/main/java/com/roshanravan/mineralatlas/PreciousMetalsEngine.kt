package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Precious Metals & Professional Jeweler's Laboratory Engine
 * for MineralAtlas v0.8.3 (60 scientifically validated calculators across 7 categories + Scientific Reference).
 *
 * Reuses PearlEngine.calculateStrand & PearlEngine.buildGraduatedDiameterSeries without duplicating strand math.
 * Distinguishes exact mathematical calculations from geometric estimates and theoretical electrochemistry.
 * Strictly excludes hazardous chemical bath recipes, unsupported universal casting shrinkage, and universal matching scores.
 */

internal data class MetalSourceRef(val id: String, val title: String, val author: String, val year: String, val tier: String)

internal data class AlloyProfile(
    val id: String,
    val name: String,
    val family: String,
    val karat: Double,
    val fineness: Double,
    val density: Double,
    val meltingRangeC: String,
    val hardnessHv: String,
    val composition: String,
    val color: String,
    val properties: String,
    val tarnish: String,
    val testing: String,
)

internal data class FinenessSystemRef(val id: String, val system: String, val base: String, val examples: String, val notes: String)
internal data class PurityStampRef(val stamp: String, val metal: String, val nominal: String, val note: String)
internal data class MetalTestingRef(val id: String, val name: String, val type: String, val strengths: String, val limitations: String)

internal data class PlatingElementSpec(
    val symbol: String,
    val name: String,
    val molarMass: Double,
    val valence: Int,
    val density: Double,
    val defaultThicknessUm: Double,
    val defaultEffPct: Double,
    val notes: String,
)

internal data class WireGaugeEntry(val gauge: Int, val awgMm: Double, val swgMm: Double)
internal data class RingSizeSpec(val us: String, val uk: String, val eu: String, val jp: String, val diameterMm: Double, val circumferenceMm: Double)
internal data class CalculatorMeta(val num: Int, val id: String, val category: String, val name: String, val kind: String, val formula: String)

internal data class PreciousMetalsDataset(
    val schema: String,
    val generatedUtc: String,
    val faradayConstant: Double,
    val troyOunceGrams: Double,
    val sources: List<MetalSourceRef>,
    val alloys: List<AlloyProfile>,
    val finenessSystems: List<FinenessSystemRef>,
    val purityStamps: List<PurityStampRef>,
    val testingMethods: List<MetalTestingRef>,
    val platingElements: List<PlatingElementSpec>,
    val wireGauges: List<WireGaugeEntry>,
    val ringSizes: List<RingSizeSpec>,
    val calculators: List<CalculatorMeta>,
)

internal enum class CalcDiagramType {
    None, AlloyBar, RingProfile, StoneCircle, BangleProfile, ChainLayout, WireCrossSection, PlatingFilm
}

internal data class JewelerCalcResult(
    val calcId: String,
    val title: String,
    val classification: String, // Exact Mathematical, Geometric Estimate, Theoretical Faraday's Law, etc.
    val primaryHeadline: String,
    val metrics: List<Pair<String, String>>,
    val formulaUsed: String,
    val assumptions: List<String>,
    val limitations: List<String>,
    val sourceRef: String,
    val diagramType: CalcDiagramType = CalcDiagramType.None,
    val diagramParamA: Double = 0.0,
    val diagramParamB: Double = 0.0,
    val diagramParamC: Double = 0.0,
    val diagramLabel: String = "",
) {
    fun toCopyText(): String = buildString {
        appendLine("MineralAtlas Professional Jeweler's Lab — $title")
        appendLine("Classification: $classification")
        appendLine("Result: $primaryHeadline")
        metrics.forEach { (k, v) -> appendLine("  • $k: $v") }
        appendLine("Formula: $formulaUsed")
        if (assumptions.isNotEmpty()) appendLine("Assumptions: ${assumptions.joinToString("; ")}")
        if (limitations.isNotEmpty()) appendLine("Limitations: ${limitations.joinToString("; ")}")
        appendLine("Source: $sourceRef")
    }.trim()
}

internal data class SavedJewelerCalculation(
    val id: String,
    val calcId: String,
    val title: String,
    val headline: String,
    val summary: String,
)

internal object PreciousMetalsEngine {
    const val TROY_OZ_GRAMS = 31.1034768
    const val DWT_GRAMS = 1.55517384
    const val GRAIN_GRAMS = 0.06479891
    const val CARAT_GRAMS = 0.2
    const val MM_PER_INCH = 25.4
    const val FARADAY_C_PER_MOL = 96485.33212

    fun fmt(v: Double, d: Int = 2): String = String.format(Locale.US, "%.${d}f", v)

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 1: PRECIOUS METAL CALCULATORS (#1 – #15)
    // ═══════════════════════════════════════════════════════════════════════

    // #1 Precious Metal Value Calculator
    fun calcMetalValue(weightGrams: Double, finenessPermille: Double, spotPricePerTroyOz: Double, currency: String = "USD"): JewelerCalcResult? {
        if (weightGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerTroyOz < 0) return null
        val fineGrams = weightGrams * (finenessPermille / 1000.0)
        val pricePerFineGram = spotPricePerTroyOz / TROY_OZ_GRAMS
        val fineOz = fineGrams / TROY_OZ_GRAMS
        val value = fineGrams * pricePerFineGram
        return JewelerCalcResult(
            calcId = "pm_value",
            title = "Precious Metal Value Calculator",
            classification = "Exact Mathematical (Intrinsic Melt Value)",
            primaryHeadline = "$currency ${fmt(value, 2)}",
            metrics = listOf(
                "Fine Metal Weight" to "${fmt(fineGrams, 3)} g (${fmt(fineOz, 4)} ozt)",
                "Price per Fine Gram" to "$currency ${fmt(pricePerFineGram, 2)} / g",
                "Price per Alloy Gram (${fmt(finenessPermille, 1)}‰)" to "$currency ${fmt(pricePerFineGram * finenessPermille / 1000.0, 2)} / g",
                "Gross Alloy Weight" to "${fmt(weightGrams, 3)} g (${fmt(weightGrams / DWT_GRAMS, 2)} dwt)",
            ),
            formulaUsed = "Value = Weight_g × (Fineness / 1000) × (SpotPricePerOzt / 31.1034768)",
            assumptions = listOf("Uses user-entered spot price ($currency ${fmt(spotPricePerTroyOz, 2)}/ozt) and fineness ${fmt(finenessPermille, 1)}‰."),
            limitations = listOf("Intrinsic melt value only — excludes refining fees, design/labor value, gemstones, or dealer spread. A purity stamp does not guarantee assayed fineness."),
            sourceRef = "ISO 9202 Fineness Standard · Troy Ounce = 31.1034768 g",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = finenessPermille / 10.0,
            diagramParamB = 100.0 - (finenessPermille / 10.0),
            diagramLabel = "${fmt(finenessPermille / 10.0, 1)}% Pure · ${fmt(100.0 - finenessPermille / 10.0, 1)}% Alloy",
        )
    }

    // #2 Karat & Fineness Converter (Karat, Millesimal, %, Russian Zolotnik /96, German Loth /16)
    fun calcKaratFineness(value: Double, inputSystem: String): JewelerCalcResult? {
        if (value <= 0) return null
        val millesimal = when (inputSystem) {
            "Karat" -> if (value > 24.0) return null else (value / 24.0) * 1000.0
            "Millesimal" -> if (value > 1000.0) return null else value
            "Percent" -> if (value > 100.0) return null else value * 10.0
            "Zolotnik" -> if (value > 96.0) return null else (value / 96.0) * 1000.0
            "Loth" -> if (value > 16.0) return null else (value / 16.0) * 1000.0
            else -> return null
        }
        val karat = (millesimal / 1000.0) * 24.0
        val pct = millesimal / 10.0
        val zolotnik = (millesimal / 1000.0) * 96.0
        val loth = (millesimal / 1000.0) * 16.0
        return JewelerCalcResult(
            calcId = "pm_karat_fineness",
            title = "Karat & Fineness Converter",
            classification = "Exact Mathematical",
            primaryHeadline = "${fmt(millesimal, 1)}‰ (${fmt(karat, 2)}K · ${fmt(pct, 2)}%)",
            metrics = listOf(
                "Millesimal Fineness (ISO 9202)" to "${fmt(millesimal, 2)} ‰",
                "Gold Karat (24-part)" to "${fmt(karat, 2)} K",
                "Weight Percentage" to "${fmt(pct, 2)} %",
                "Historical Russian Zolotnik (96-part)" to "${fmt(zolotnik, 2)} zolotnik",
                "Historical German/Austrian Loth (16-part)" to "${fmt(loth, 2)} loth",
            ),
            formulaUsed = "‰ = (K/24)×1000 = %×10 = (Zolotnik/96)×1000 = (Loth/16)×1000",
            assumptions = listOf("Converted from $inputSystem = ${fmt(value, 2)}."),
            limitations = listOf("Karat applies to gold only; Loth applies historically to silver. Nominal stamp values can differ slightly from exact fractions (e.g., 14K = 583.3‰ vs. 585‰ European mark)."),
            sourceRef = "ISO 9202 · CIBJO Precious Metals Blue Book · Corti (2003)",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = pct,
            diagramParamB = 100.0 - pct,
            diagramLabel = "${fmt(pct, 1)}% Fine Metal",
        )
    }

    // #3 Pure Metal Content Calculator
    fun calcPureContent(grossGrams: Double, finenessPermille: Double): JewelerCalcResult? {
        if (grossGrams <= 0 || finenessPermille !in 0.1..1000.0) return null
        val fine = grossGrams * finenessPermille / 1000.0
        val alloy = grossGrams - fine
        return JewelerCalcResult(
            calcId = "pm_pure_content",
            title = "Pure Metal Content Calculator",
            classification = "Exact Mathematical",
            primaryHeadline = "${fmt(fine, 3)} g Fine · ${fmt(alloy, 3)} g Alloy Metals",
            metrics = listOf(
                "Fine Precious Metal" to "${fmt(fine, 3)} g (${fmt(fine / TROY_OZ_GRAMS, 4)} ozt · ${fmt(fine / DWT_GRAMS, 3)} dwt)",
                "Non-Precious / Alloying Base" to "${fmt(alloy, 3)} g (${fmt(100.0 - finenessPermille / 10.0, 2)}%)",
                "Gross Weight" to "${fmt(grossGrams, 3)} g",
            ),
            formulaUsed = "Fine = Gross × (Fineness / 1000); Alloy = Gross − Fine",
            assumptions = listOf("Assumes solid homogeneous alloy at ${fmt(finenessPermille, 1)}‰."),
            limitations = listOf("Does not apply to plated, gold-filled, vermeil, or bimetallic pieces."),
            sourceRef = "Grimwade — Basic Metallurgy of the Precious Metals",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = finenessPermille / 10.0,
            diagramParamB = 100.0 - finenessPermille / 10.0,
            diagramLabel = "${fmt(fine, 2)} g Fine / ${fmt(alloy, 2)} g Base",
        )
    }

    // #4 Alloy Preparation Calculator
    fun calcAlloyPreparation(targetTotalGrams: Double, targetFineness: Double, silverShareOfBasePct: Double = 50.0): JewelerCalcResult? {
        if (targetTotalGrams <= 0 || targetFineness !in 1.0..999.9 || silverShareOfBasePct !in 0.0..100.0) return null
        val pureNeeded = targetTotalGrams * (targetFineness / 1000.0)
        val masterBase = targetTotalGrams - pureNeeded
        val agPart = masterBase * (silverShareOfBasePct / 100.0)
        val cuPart = masterBase - agPart
        return JewelerCalcResult(
            calcId = "pm_alloy_prep",
            title = "Alloy Preparation Calculator",
            classification = "Exact Mathematical Mass Balance",
            primaryHeadline = "${fmt(pureNeeded, 3)} g Fine + ${fmt(masterBase, 3)} g Master Alloy",
            metrics = listOf(
                "Fine Precious Metal (1000‰)" to "${fmt(pureNeeded, 3)} g",
                "Total Master / Base Alloy" to "${fmt(masterBase, 3)} g",
                "Example Split — Silver (${fmt(silverShareOfBasePct, 0)}% of base)" to "${fmt(agPart, 3)} g",
                "Example Split — Copper/Other (${fmt(100.0 - silverShareOfBasePct, 0)}% of base)" to "${fmt(cuPart, 3)} g",
                "Finished Batch Weight" to "${fmt(targetTotalGrams, 3)} g @ ${fmt(targetFineness, 1)}‰",
            ),
            formulaUsed = "Pure = TargetWeight × (TargetFineness / 1000); MasterAlloy = TargetWeight − Pure",
            assumptions = listOf("Assumes 999.9+ pure starting bullion and zero volatilization loss."),
            limitations = listOf("Allow slight over-fineness tolerance (+1–2‰) when casting to satisfy statutory assay minimums; zinc volatilizes at high melt temperatures."),
            sourceRef = "Corti (WGC) · Handy & Harman (1914)",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = targetFineness / 10.0,
            diagramParamB = 100.0 - targetFineness / 10.0,
            diagramLabel = "${fmt(pureNeeded, 2)}g Pure + ${fmt(masterBase, 2)}g Master",
        )
    }

    // #5 Alloy Dilution Calculator (e.g., 18K -> 14K or 24K -> 18K)
    fun calcAlloyDilution(currentGrams: Double, currentFineness: Double, targetFineness: Double): JewelerCalcResult? {
        if (currentGrams <= 0 || currentFineness !in 1.0..1000.0 || targetFineness !in 1.0..<currentFineness) return null
        val addedBase = currentGrams * (currentFineness - targetFineness) / targetFineness
        val finalWeight = currentGrams + addedBase
        val fineMetal = currentGrams * (currentFineness / 1000.0)
        return JewelerCalcResult(
            calcId = "pm_alloy_dilution",
            title = "Alloy Dilution Calculator",
            classification = "Exact Mathematical Mass Balance",
            primaryHeadline = "Add ${fmt(addedBase, 3)} g Alloy Base → ${fmt(finalWeight, 3)} g @ ${fmt(targetFineness, 1)}‰",
            metrics = listOf(
                "Base / Master Alloy to Add (0‰)" to "${fmt(addedBase, 3)} g",
                "Final Total Batch Weight" to "${fmt(finalWeight, 3)} g",
                "Conserved Fine Metal" to "${fmt(fineMetal, 3)} g (${fmt(fineMetal / finalWeight * 1000.0, 2)}‰ verified)",
                "Target Karat Equivalent" to "${fmt(targetFineness * 24.0 / 1000.0, 2)} K",
            ),
            formulaUsed = "AddedBase = W × (F_current − F_target) / F_target",
            assumptions = listOf("Added alloy contains 0‰ of the target precious metal."),
            limitations = listOf("Verify base alloy color compatibility (yellow vs. rose vs. white) before melting."),
            sourceRef = "Grimwade — Basic Metallurgy · Gee (1881)",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = targetFineness / 10.0,
            diagramParamB = 100.0 - targetFineness / 10.0,
            diagramLabel = "Diluted to ${fmt(targetFineness, 0)}‰",
        )
    }

    // #6 Alloy Enrichment Calculator (e.g., 14K -> 18K by adding 24K)
    fun calcAlloyEnrichment(currentGrams: Double, currentFineness: Double, targetFineness: Double, addedFineness: Double = 999.9): JewelerCalcResult? {
        if (currentGrams <= 0 || currentFineness !in 1.0..<targetFineness || targetFineness !in 1.0..<addedFineness || addedFineness > 1000.0) return null
        val addedFine = currentGrams * (targetFineness - currentFineness) / (addedFineness - targetFineness)
        val finalWeight = currentGrams + addedFine
        val verifyF = (currentGrams * currentFineness + addedFine * addedFineness) / finalWeight
        return JewelerCalcResult(
            calcId = "pm_alloy_enrichment",
            title = "Alloy Enrichment Calculator",
            classification = "Exact Mathematical Mass Balance",
            primaryHeadline = "Add ${fmt(addedFine, 3)} g (${fmt(addedFineness, 1)}‰) → ${fmt(finalWeight, 3)} g @ ${fmt(targetFineness, 1)}‰",
            metrics = listOf(
                "High-Fineness Metal to Add" to "${fmt(addedFine, 3)} g @ ${fmt(addedFineness, 1)}‰",
                "Final Batch Weight" to "${fmt(finalWeight, 3)} g",
                "Round-Trip Verified Fineness" to "${fmt(verifyF, 2)} ‰ (${fmt(verifyF * 24.0 / 1000.0, 2)} K)",
            ),
            formulaUsed = "AddedMetal = W × (F_target − F_current) / (F_added − F_target)",
            assumptions = listOf("Assumes accurate assayed starting fineness (${fmt(currentFineness, 1)}‰) and clean uncontaminated scrap."),
            limitations = listOf("Do not mix solder-heavy or unknown white-gold nickel scrap with yellow gold without refining."),
            sourceRef = "Grimwade — Basic Metallurgy · Handy & Harman (1914)",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = targetFineness / 10.0,
            diagramParamB = 100.0 - targetFineness / 10.0,
            diagramLabel = "Enriched to ${fmt(targetFineness, 0)}‰",
        )
    }

    // #7 Mixed Karat Calculator (up to 4 lots)
    fun calcMixedKarat(lots: List<Pair<Double, Double>>): JewelerCalcResult? {
        val valid = lots.filter { it.first > 0 && it.second in 0.0..1000.0 }
        if (valid.isEmpty()) return null
        val totalW = valid.sumOf { it.first }
        val totalFine = valid.sumOf { it.first * (it.second / 1000.0) }
        val mixedF = (totalFine / totalW) * 1000.0
        val mixedK = mixedF * 24.0 / 1000.0
        return JewelerCalcResult(
            calcId = "pm_mixed_karat",
            title = "Mixed Karat Calculator",
            classification = "Exact Weighted Mass Balance",
            primaryHeadline = "${fmt(mixedF, 2)}‰ (${fmt(mixedK, 2)}K) · ${fmt(totalW, 3)} g total",
            metrics = listOf(
                "Resulting Fineness" to "${fmt(mixedF, 2)} ‰ (${fmt(mixedF / 10.0, 2)}%)",
                "Resulting Karat" to "${fmt(mixedK, 2)} K",
                "Total Combined Weight" to "${fmt(totalW, 3)} g",
                "Total Fine Precious Metal" to "${fmt(totalFine, 3)} g",
                "Lots Combined" to "${valid.size}",
            ),
            formulaUsed = "F_mix = Σ(W_i × F_i) / Σ(W_i)",
            assumptions = listOf("Assumes all lots belong to the same precious metal family and melt homogeneously."),
            limitations = listOf("Mixed melt may fall between legal hallmark grades (e.g., 16K) and require enrichment or dilution before hallmarking."),
            sourceRef = "ISO 9202 Mass Balance",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = mixedF / 10.0,
            diagramParamB = 100.0 - mixedF / 10.0,
            diagramLabel = "${fmt(mixedK, 2)}K Blend",
        )
    }

    // #8 Metal Weight Converter
    fun calcMetalWeightConvert(value: Double, fromUnit: String): JewelerCalcResult? {
        if (value <= 0) return null
        val grams = when (fromUnit) {
            "g" -> value
            "kg" -> value * 1000.0
            "ozt" -> value * TROY_OZ_GRAMS
            "dwt" -> value * DWT_GRAMS
            "gr" -> value * GRAIN_GRAMS
            "ct" -> value * CARAT_GRAMS
            else -> return null
        }
        return JewelerCalcResult(
            calcId = "pm_weight_conv",
            title = "Metal Weight Converter",
            classification = "Exact International Mass Conversion",
            primaryHeadline = "${fmt(grams, 4)} g = ${fmt(grams / TROY_OZ_GRAMS, 4)} ozt",
            metrics = listOf(
                "Grams (g)" to fmt(grams, 4),
                "Kilograms (kg)" to fmt(grams / 1000.0, 6),
                "Troy Ounces (ozt)" to fmt(grams / TROY_OZ_GRAMS, 5),
                "Pennyweights (dwt)" to fmt(grams / DWT_GRAMS, 4),
                "Troy Grains (gr)" to fmt(grams / GRAIN_GRAMS, 3),
                "Metric Carats (ct)" to fmt(grams / CARAT_GRAMS, 3),
            ),
            formulaUsed = "1 ozt = 31.1034768 g = 20 dwt = 480 grains; 1 ct = 0.2 g",
            assumptions = listOf("Input: ${fmt(value, 4)} $fromUnit."),
            limitations = listOf("Uses troy ounces (31.1034768 g), NOT avoirdupois ounces (28.3495 g)."),
            sourceRef = "NIST Special Publication 811 · CIBJO",
        )
    }

    // #9 Metal Density Estimator (Harmonic Rule of Mixtures for custom alloy)
    fun calcMetalDensity(components: List<Triple<String, Double, Double>>): JewelerCalcResult? {
        // Triple(name, weightPercent, pureDensityGcm3)
        val valid = components.filter { it.second > 0 && it.third > 0 }
        val sumPct = valid.sumOf { it.second }
        if (valid.isEmpty() || abs(sumPct - 100.0) > 0.5) return null
        val invDensity = valid.sumOf { (it.second / sumPct) / it.third }
        val rho = 1.0 / invDensity
        return JewelerCalcResult(
            calcId = "pm_density_est",
            title = "Metal Density Estimator",
            classification = "Theoretical Rule-of-Mixtures Estimate",
            primaryHeadline = "${fmt(rho, 2)} g/cm³ (estimated alloy density)",
            metrics = listOf(
                "Theoretical Alloy Density" to "${fmt(rho, 3)} g/cm³",
                "Volume per 10 g" to "${fmt(10.0 / rho, 3)} cm³",
                "Composition Sum" to "${fmt(sumPct, 1)}% (${valid.joinToString(" + ") { "${fmt(it.second, 1)}% ${it.first}" }})",
            ),
            formulaUsed = "ρ_alloy = 1 / Σ(w_i / ρ_i)",
            assumptions = listOf("Ideal volume additivity of constituent pure elements at 20 °C."),
            limitations = listOf("Real solid-solution alloys and castings typically vary ±1–3% due to lattice contraction/expansion and cast porosity."),
            sourceRef = "Grimwade — Basic Metallurgy · Corti (WGC)",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = valid.first().second,
            diagramParamB = 100.0 - valid.first().second,
            diagramLabel = "ρ ≈ ${fmt(rho, 2)} g/cm³",
        )
    }

    // #10 Metal Replacement Weight Calculator
    fun calcMetalReplacement(originalGrams: Double, originalDensity: Double, targetDensity: Double): JewelerCalcResult? {
        if (originalGrams <= 0 || originalDensity <= 0 || targetDensity <= 0) return null
        val ratio = targetDensity / originalDensity
        val newGrams = originalGrams * ratio
        val volCm3 = originalGrams / originalDensity
        return JewelerCalcResult(
            calcId = "pm_replacement",
            title = "Metal Replacement Weight Calculator",
            classification = "Exact Constant-Volume Ratio",
            primaryHeadline = "${fmt(newGrams, 3)} g (×${fmt(ratio, 3)} ratio)",
            metrics = listOf(
                "Target Alloy Weight" to "${fmt(newGrams, 3)} g (${fmt(newGrams / DWT_GRAMS, 2)} dwt)",
                "Density Ratio (ρ_new / ρ_old)" to fmt(ratio, 4),
                "Weight Difference" to "${if (newGrams >= originalGrams) "+" else ""}${fmt(newGrams - originalGrams, 3)} g",
                "Model Volume" to "${fmt(volCm3, 4)} cm³ (${fmt(volCm3 * 1000.0, 1)} mm³)",
            ),
            formulaUsed = "W_new = W_old × (ρ_new / ρ_old)",
            assumptions = listOf("Identical finished metal volume (excluding gemstones and hollow wall changes)."),
            limitations = listOf("Different casting shrinkage or wall thickness adjustments (e.g., thinner platinum prongs vs. gold) will alter final weight."),
            sourceRef = "PGI / World Gold Council Casting Conversion",
        )
    }

    // #11 Scrap & Parcel Calculator
    fun calcScrapParcel(lots: List<Pair<Double, Double>>, spotPricePerOz: Double, currency: String = "USD"): JewelerCalcResult? {
        val valid = lots.filter { it.first > 0 && it.second in 0.1..1000.0 }
        if (valid.isEmpty() || spotPricePerOz < 0) return null
        val gross = valid.sumOf { it.first }
        val fineG = valid.sumOf { it.first * (it.second / 1000.0) }
        val priceG = spotPricePerOz / TROY_OZ_GRAMS
        val meltVal = fineG * priceG
        return JewelerCalcResult(
            calcId = "pm_scrap_parcel",
            title = "Scrap & Parcel Calculator",
            classification = "Exact Multi-Lot Melt Valuation",
            primaryHeadline = "$currency ${fmt(meltVal, 2)} (${fmt(fineG, 3)} g fine)",
            metrics = listOf(
                "Total Gross Scrap Weight" to "${fmt(gross, 3)} g",
                "Total Fine Metal Content" to "${fmt(fineG, 3)} g (${fmt(fineG / TROY_OZ_GRAMS, 4)} ozt)",
                "Average Parcel Fineness" to "${fmt(fineG / gross * 1000.0, 1)} ‰",
                "Total Intrinsic Melt Value" to "$currency ${fmt(meltVal, 2)}",
            ),
            formulaUsed = "TotalFine = Σ(W_i × F_i/1000); MeltValue = TotalFine × (Spot / 31.1034768)",
            assumptions = listOf("${valid.size} verified-metal lots at $currency ${fmt(spotPricePerOz, 2)}/ozt."),
            limitations = listOf("Deduct all gemstones, watch movements, steel springs inside clasps, and solder joints before weighing."),
            sourceRef = "CIBJO / Refining Trade Settlement Practice",
        )
    }

    // #12 Refining Return Calculator
    fun calcRefiningReturn(grossGrams: Double, finenessPermille: Double, spotPricePerOz: Double, recoveryPct: Double, assayFee: Double, currency: String = "USD"): JewelerCalcResult? {
        if (grossGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerOz < 0 || recoveryPct !in 1.0..100.0 || assayFee < 0) return null
        val fineG = grossGrams * (finenessPermille / 1000.0)
        val paidFineG = fineG * (recoveryPct / 100.0)
        val grossVal = fineG * (spotPricePerOz / TROY_OZ_GRAMS)
        val netReturn = max(0.0, paidFineG * (spotPricePerOz / TROY_OZ_GRAMS) - assayFee)
        val effectivePct = if (grossVal > 0) (netReturn / grossVal) * 100.0 else 0.0
        return JewelerCalcResult(
            calcId = "pm_refining_return",
            title = "Refining Return Calculator",
            classification = "Commercial Settlement Formula",
            primaryHeadline = "$currency ${fmt(netReturn, 2)} (${fmt(effectivePct, 1)}% effective)",
            metrics = listOf(
                "Gross Intrinsic Melt Value" to "$currency ${fmt(grossVal, 2)}",
                "Payable Fine Metal (${fmt(recoveryPct, 1)}%)" to "${fmt(paidFineG, 3)} g",
                "Melt / Assay / Treatment Fee" to "$currency ${fmt(assayFee, 2)}",
                "Estimated Net Refining Payout" to "$currency ${fmt(netReturn, 2)}",
            ),
            formulaUsed = "NetReturn = (Fine_g × Recovery% × SpotPerGram) − Fees",
            assumptions = listOf("User-entered recovery (${fmt(recoveryPct, 1)}%) and fixed assay/melt fee ($currency ${fmt(assayFee, 2)})."),
            limitations = listOf("Actual refiner settlement depends on fire-assay melt loss, stone burnout, and refiner fee schedule."),
            sourceRef = "Commercial Precious Metal Refining Settlement",
        )
    }

    // #13 Net Metal Weight Calculator
    fun calcNetMetalWeight(grossGrams: Double, totalGemCarats: Double, otherNonMetalGrams: Double = 0.0): JewelerCalcResult? {
        if (grossGrams <= 0 || totalGemCarats < 0 || otherNonMetalGrams < 0) return null
        val gemGrams = totalGemCarats * CARAT_GRAMS
        val netMetal = grossGrams - gemGrams - otherNonMetalGrams
        if (netMetal < 0) return null
        return JewelerCalcResult(
            calcId = "pm_net_weight",
            title = "Net Metal Weight Calculator",
            classification = "Exact Deduction (or Estimated if Gem Carats Estimated)",
            primaryHeadline = "${fmt(netMetal, 3)} g Net Metal",
            metrics = listOf(
                "Gross Mounted Weight" to "${fmt(grossGrams, 3)} g",
                "Gemstone Deduction (${fmt(totalGemCarats, 2)} ct)" to "−${fmt(gemGrams, 3)} g",
                "Non-Metal Deduction (springs, enamel, cement)" to "−${fmt(otherNonMetalGrams, 3)} g",
                "Estimated Net Metal Weight" to "${fmt(netMetal, 3)} g (${fmt(netMetal / DWT_GRAMS, 2)} dwt)",
            ),
            formulaUsed = "NetMetal_g = Gross_g − (TotalGemCarats × 0.2) − NonMetal_g",
            assumptions = listOf("1 metric carat = 0.200 g exact."),
            limitations = listOf("If gemstone weights are estimated via dimensions, resulting net metal weight is an estimate only. Watch for hidden steel clasp springs or loaded bangles."),
            sourceRef = "Metric Carat Standard (1 ct = 200 mg)",
        )
    }

    // #14 Purchase Offer Calculator
    fun calcPurchaseOffer(netGrams: Double, finenessPermille: Double, spotPricePerOz: Double, marginPct: Double, fixedDeduction: Double = 0.0, currency: String = "USD"): JewelerCalcResult? {
        if (netGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerOz < 0 || marginPct !in 0.0..95.0 || fixedDeduction < 0) return null
        val fineG = netGrams * (finenessPermille / 1000.0)
        val meltVal = fineG * (spotPricePerOz / TROY_OZ_GRAMS)
        val offer = max(0.0, meltVal * (1.0 - marginPct / 100.0) - fixedDeduction)
        val perGramOffer = offer / netGrams
        return JewelerCalcResult(
            calcId = "pm_purchase_offer",
            title = "Purchase Offer Calculator",
            classification = "Commercial Buying Formula",
            primaryHeadline = "$currency ${fmt(offer, 2)} (${fmt(100.0 - marginPct, 1)}% of melt)",
            metrics = listOf(
                "Intrinsic Melt Value" to "$currency ${fmt(meltVal, 2)}",
                "Buyer Margin / Spread (${fmt(marginPct, 1)}%)" to "−$currency ${fmt(meltVal * marginPct / 100.0, 2)}",
                "Fixed Handling / Testing Deduction" to "−$currency ${fmt(fixedDeduction, 2)}",
                "Offer Price per Gross Gram" to "$currency ${fmt(perGramOffer, 2)} / g",
            ),
            formulaUsed = "Offer = MeltValue × (1 − Margin%) − FixedDeduction",
            assumptions = listOf("User-entered buying margin (${fmt(marginPct, 1)}%) and spot price."),
            limitations = listOf("Applies to bullion/scrap buying; antique, signed, or estate jewelry may carry value far above metal melt."),
            sourceRef = "Retail / Estate Precious Metal Purchasing Practice",
        )
    }

    // #15 Solder Composition Calculator
    fun calcSolderComposition(karat: Double, grade: String, batchGrams: Double): JewelerCalcResult? {
        if (karat !in 8.0..22.0 || batchGrams <= 0) return null
        val auPct = (karat / 24.0) * 100.0
        val remPct = 100.0 - auPct
        // Documented cadmium-free bench gold solder balance (higher Zn/In lowers flow point)
        val (znShare, agShare, flowRange) = when (grade) {
            "Hard" -> Triple(0.18, 0.42, "760–815 °C (approx.)")
            "Medium" -> Triple(0.28, 0.37, "715–765 °C (approx.)")
            "Easy" -> Triple(0.38, 0.32, "670–725 °C (approx.)")
            else -> Triple(0.45, 0.28, "630–680 °C (approx.)") // Extra-Easy
        }
        val cuShare = max(0.0, 1.0 - znShare - agShare)
        val auG = batchGrams * auPct / 100.0
        val agG = batchGrams * (remPct * agShare) / 100.0
        val cuG = batchGrams * (remPct * cuShare) / 100.0
        val znG = batchGrams * (remPct * znShare) / 100.0
        return JewelerCalcResult(
            calcId = "pm_solder_comp",
            title = "Solder Composition Calculator",
            classification = "Cadmium-Free Metallurgical Estimate",
            primaryHeadline = "${fmt(karat, 0)}K $grade Solder (${fmt(batchGrams, 2)} g · $flowRange)",
            metrics = listOf(
                "Fine Gold (${fmt(auPct, 1)}%)" to "${fmt(auG, 3)} g",
                "Fine Silver (${fmt(remPct * agShare, 1)}%)" to "${fmt(agG, 3)} g",
                "Copper (${fmt(remPct * cuShare, 1)}%)" to "${fmt(cuG, 3)} g",
                "Zinc / Indium Flow Depressant (${fmt(remPct * znShare, 1)}%)" to "${fmt(znG, 3)} g",
                "Indicative Flow Range" to flowRange,
            ),
            formulaUsed = "Plumb Karat Au% preserved; remaining (100−Au%) partitioned into Ag, Cu, and Zn/In flow depressant",
            assumptions = listOf("Cadmium-free plumb karat gold solder formulation for yellow gold."),
            limitations = listOf("Actual solidus/liquidus depends heavily on exact ternary/quaternary phase diagram and manufacturer deoxidizers. Never use cadmium-bearing solders due to toxic fumes."),
            sourceRef = "Grimwade — Basic Metallurgy · World Gold Council Soldering Handbook",
            diagramType = CalcDiagramType.AlloyBar,
            diagramParamA = auPct,
            diagramParamB = remPct,
            diagramLabel = "${fmt(karat, 0)}K $grade Plumb Solder",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 2: BRACELET & BANGLE CALCULATORS (#16 – #22)
    // ═══════════════════════════════════════════════════════════════════════

    // #16 Bracelet Size Converter
    fun calcBraceletSize(wristMm: Double, fitStyle: String): JewelerCalcResult? {
        if (wristMm !in 90.0..300.0) return null
        val allowanceMm = when (fitStyle) {
            "Snug" -> 12.7
            "Comfort" -> 19.05
            "Loose" -> 25.4
            else -> 19.05
        }
        val finishedMm = wristMm + allowanceMm
        val sizeBand = when {
            finishedMm < 165 -> "XS / Petite"
            finishedMm < 178 -> "S (6.5–7.0 in)"
            finishedMm < 191 -> "M (7.0–7.5 in)"
            finishedMm < 205 -> "L (7.5–8.0 in)"
            else -> "XL (8.0+ in)"
        }
        return JewelerCalcResult(
            calcId = "br_size_conv",
            title = "Bracelet Size Converter",
            classification = "Exact Conversion + Fit Allowance",
            primaryHeadline = "${fmt(finishedMm / 10.0, 1)} cm (${fmt(finishedMm / MM_PER_INCH, 2)} in) · $sizeBand",
            metrics = listOf(
                "Wrist Circumference" to "${fmt(wristMm / 10.0, 1)} cm (${fmt(wristMm / MM_PER_INCH, 2)} in)",
                "Fit Allowance ($fitStyle)" to "+${fmt(allowanceMm, 1)} mm (+${fmt(allowanceMm / MM_PER_INCH, 2)} in)",
                "Recommended Finished Length" to "${fmt(finishedMm, 1)} mm (${fmt(finishedMm / MM_PER_INCH, 2)} in)",
            ),
            formulaUsed = "FinishedLength = WristCircumference + FitAllowance",
            assumptions = listOf("Standard allowances: Snug +0.5 in (12.7 mm), Comfort +0.75 in (19.1 mm), Loose +1.0 in (25.4 mm)."),
            limitations = listOf("Thick-walled cuffs, wide link bracelets, or large-diameter bead strands require extra inner-circumference clearance."),
            sourceRef = "Standard Jewelry Sizing Conventions",
        )
    }

    // #17 Bangle Size Calculator (Circular & Oval)
    fun calcBangleSize(innerMajorMm: Double, innerMinorMm: Double, isOval: Boolean): JewelerCalcResult? {
        if (innerMajorMm !in 35.0..110.0) return null
        val minor = if (isOval) innerMinorMm else innerMajorMm
        if (minor !in 30.0..innerMajorMm) return null
        val a = innerMajorMm / 2.0
        val b = minor / 2.0
        // Ramanujan's high-precision ellipse perimeter approximation
        val innerCirc = if (!isOval) PI * innerMajorMm else PI * (3.0 * (a + b) - sqrt((3.0 * a + b) * (a + 3.0 * b)))
        val equivDiam = innerCirc / PI
        val indianSize = when {
            equivDiam < 55.5 -> "2-2 (XS)"
            equivDiam < 58.7 -> "2-4 (S)"
            equivDiam < 61.9 -> "2-6 (M)"
            equivDiam < 65.1 -> "2-8 (L)"
            else -> "2-10+ (XL)"
        }
        return JewelerCalcResult(
            calcId = "br_bangle_size",
            title = "Bangle Size Calculator",
            classification = "Exact Geometric / Ramanujan Ellipse",
            primaryHeadline = "Inner Circ. ${fmt(innerCirc, 1)} mm (${fmt(innerCirc / MM_PER_INCH, 2)} in) · $indianSize",
            metrics = listOf(
                "Shape" to if (isOval) "Oval (${fmt(innerMajorMm, 1)} × ${fmt(minor, 1)} mm ID)" else "Round (${fmt(innerMajorMm, 1)} mm ID)",
                "Inner Circumference" to "${fmt(innerCirc, 1)} mm (${fmt(innerCirc / 10.0, 2)} cm)",
                "Equivalent Round Diameter" to "${fmt(equivDiam, 2)} mm (${fmt(equivDiam / MM_PER_INCH, 2)} in)",
                "Reference Bangle Size Band" to indianSize,
            ),
            formulaUsed = if (isOval) "P ≈ π[3(a+b) − √((3a+b)(a+3b))]" else "C = π × InnerDiameter",
            assumptions = listOf("Slip-on solid bangles must clear the widest folded-hand knuckle circumference; hinged oval bangles fit wrist directly."),
            limitations = listOf("Regional bangle size codes vary slightly by workshop."),
            sourceRef = "Standard Bangle Sizing · Ramanujan Ellipse Geometry",
            diagramType = CalcDiagramType.BangleProfile,
            diagramParamA = innerMajorMm,
            diagramParamB = minor,
            diagramParamC = 0.0,
            diagramLabel = if (isOval) "Oval ${fmt(innerMajorMm, 0)}×${fmt(minor, 0)} mm" else "Round ${fmt(innerMajorMm, 0)} mm",
        )
    }

    // #18 Bangle Metal Weight Estimator (Solid & Hollow, Round/D-Shape/Flat)
    fun calcBangleWeight(innerMajorMm: Double, innerMinorMm: Double, widthMm: Double, thicknessMm: Double, wallThicknessMm: Double, profile: String, density: Double): JewelerCalcResult? {
        if (innerMajorMm !in 35.0..110.0 || innerMinorMm !in 30.0..innerMajorMm || widthMm <= 0 || thicknessMm <= 0 || density <= 0) return null
        val isHollow = wallThicknessMm > 0 && wallThicknessMm * 2.0 < minOf(widthMm, thicknessMm)
        val kArea = when (profile) {
            "Flat" -> 1.0
            "D-Shape / Half-Round" -> PI / 4.0
            "Round Tube/Wire" -> PI / 4.0
            else -> 0.85 // Comfort-fit oval
        }
        val outerArea = kArea * widthMm * thicknessMm
        val innerHoleArea = if (isHollow) kArea * (widthMm - 2.0 * wallThicknessMm) * (thicknessMm - 2.0 * wallThicknessMm) else 0.0
        val netArea = max(0.0, outerArea - innerHoleArea)
        val aMid = (innerMajorMm + thicknessMm) / 2.0
        val bMid = (innerMinorMm + thicknessMm) / 2.0
        val meanCirc = PI * (3.0 * (aMid + bMid) - sqrt((3.0 * aMid + bMid) * (aMid + 3.0 * bMid)))
        val volMm3 = netArea * meanCirc
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "br_bangle_weight",
            title = "Bangle Metal Weight Estimator",
            classification = "Geometric Volume Estimate (Pappus)",
            primaryHeadline = "${fmt(grams, 2)} g (${if (isHollow) "Hollow ${fmt(wallThicknessMm, 2)} mm wall" else "Solid"})",
            metrics = listOf(
                "Estimated Metal Weight" to "${fmt(grams, 2)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)",
                "Cross-Section Net Area" to "${fmt(netArea, 2)} mm² ($profile)",
                "Mean Path Circumference" to "${fmt(meanCirc, 1)} mm",
                "Metal Volume" to "${fmt(volMm3 / 1000.0, 3)} cm³",
            ),
            formulaUsed = "W = (A_outer − A_inner) × MeanPerimeter × ρ / 1000",
            assumptions = listOf("Uniform $profile cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Excludes hinges, safety clasps, stone cutouts, and decorative engraving; hollow weights vary significantly with wall thickness tolerance."),
            sourceRef = "Pappus Centroid Volume Theorem",
            diagramType = CalcDiagramType.BangleProfile,
            diagramParamA = widthMm,
            diagramParamB = thicknessMm,
            diagramParamC = if (isHollow) wallThicknessMm else 0.0,
            diagramLabel = "$profile · ${if (isHollow) "Hollow" else "Solid"}",
        )
    }

    // #19 Tennis Bracelet Calculator
    fun calcTennisBracelet(lengthMm: Double, claspMm: Double, stoneDiamMm: Double, settingGapMm: Double, caratPerStone: Double): JewelerCalcResult? {
        if (lengthMm <= claspMm || stoneDiamMm <= 0.5 || settingGapMm < 0 || caratPerStone <= 0) return null
        val usable = lengthMm - claspMm
        val pitch = stoneDiamMm + settingGapMm
        val count = floor(usable / pitch).toInt().coerceAtLeast(1)
        val tcw = count * caratPerStone
        val actualLength = count * pitch + claspMm
        return JewelerCalcResult(
            calcId = "br_tennis",
            title = "Tennis Bracelet Calculator",
            classification = "Geometric Layout Estimate",
            primaryHeadline = "$count stones · ${fmt(tcw, 2)} ct TCW",
            metrics = listOf(
                "Estimated Stone Count" to "$count stones",
                "Estimated Total Carat Weight" to "${fmt(tcw, 2)} ct",
                "Link Pitch (Stone + Metal Gap)" to "${fmt(pitch, 2)} mm",
                "Actual Fitted Length" to "${fmt(actualLength, 1)} mm (${fmt(actualLength / MM_PER_INCH, 2)} in)",
            ),
            formulaUsed = "Count = floor((Length − Clasp) / (StoneDiam + Gap)); TCW = Count × CaratPerStone",
            assumptions = listOf("Uniform stones (${fmt(stoneDiamMm, 2)} mm, ${fmt(caratPerStone, 3)} ct each) with ${fmt(settingGapMm, 2)} mm metal articulation gap."),
            limitations = listOf("4-prong basket, bezel, and S-link hinges have different link pitches; always confirm against CAD/bench sample."),
            sourceRef = "Geometric Pitch Layout · Melee & Parcel Standard",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = count.toDouble(),
            diagramParamB = stoneDiamMm,
            diagramParamC = settingGapMm,
            diagramLabel = "$count links @ ${fmt(pitch, 1)} mm pitch",
        )
    }

    // #20 Link Bracelet Calculator
    fun calcLinkBracelet(lengthMm: Double, claspMm: Double, linkPitchMm: Double, weightPerLinkG: Double, claspWeightG: Double): JewelerCalcResult? {
        if (lengthMm <= claspMm || linkPitchMm <= 0.5 || weightPerLinkG <= 0 || claspWeightG < 0) return null
        val count = floor((lengthMm - claspMm) / linkPitchMm).toInt().coerceAtLeast(1)
        val totalG = count * weightPerLinkG + claspWeightG
        val finishedMm = count * linkPitchMm + claspMm
        return JewelerCalcResult(
            calcId = "br_link",
            title = "Link Bracelet Calculator",
            classification = "Exact Pitch & Unit-Weight Model",
            primaryHeadline = "$count links · ${fmt(totalG, 2)} g total",
            metrics = listOf(
                "Link Count" to "$count links",
                "Links Metal Weight" to "${fmt(count * weightPerLinkG, 2)} g",
                "Total Bracelet Weight (incl. clasp)" to "${fmt(totalG, 2)} g",
                "Finished Length" to "${fmt(finishedMm, 1)} mm (${fmt(finishedMm / MM_PER_INCH, 2)} in)",
            ),
            formulaUsed = "Count = floor((L − Clasp) / Pitch); Weight = Count × W_link + W_clasp",
            assumptions = listOf("Requires measured/CAD single-link pitch (${fmt(linkPitchMm, 2)} mm) and weight (${fmt(weightPerLinkG, 3)} g)."),
            limitations = listOf("Articulation overlap reduces effective pitch below outer link length — measure effective center-to-center pitch."),
            sourceRef = "Mechanical Link Pitch Geometry",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = count.toDouble(),
            diagramParamB = linkPitchMm,
            diagramLabel = "$count links · ${fmt(totalG, 1)} g",
        )
    }

    // #21 Bracelet Resizing Calculator
    fun calcBraceletResize(currentLenMm: Double, targetLenMm: Double, linkPitchMm: Double, weightPerLinkG: Double): JewelerCalcResult? {
        if (currentLenMm <= 0 || targetLenMm <= 0 || linkPitchMm <= 0.5 || weightPerLinkG < 0) return null
        val deltaMm = targetLenMm - currentLenMm
        val deltaLinks = (deltaMm / linkPitchMm).roundToInt()
        val achievedLen = currentLenMm + deltaLinks * linkPitchMm
        val deltaWeight = deltaLinks * weightPerLinkG
        return JewelerCalcResult(
            calcId = "br_resize",
            title = "Bracelet Resizing Calculator",
            classification = "Exact Pitch Adjustment",
            primaryHeadline = "${if (deltaLinks >= 0) "Add +$deltaLinks" else "Remove ${abs(deltaLinks)}"} links (${if (deltaWeight >= 0) "+" else ""}${fmt(deltaWeight, 2)} g)",
            metrics = listOf(
                "Requested Length Change" to "${if (deltaMm >= 0) "+" else ""}${fmt(deltaMm, 1)} mm",
                "Whole Links to Add / Remove" to "${if (deltaLinks >= 0) "+" else ""}$deltaLinks links",
                "Achieved New Length" to "${fmt(achievedLen, 1)} mm (${fmt(achievedLen / MM_PER_INCH, 2)} in)",
                "Estimated Metal Weight Delta" to "${if (deltaWeight >= 0) "+" else ""}${fmt(deltaWeight, 2)} g",
            ),
            formulaUsed = "ΔLinks = round((L_target − L_current) / Pitch); ΔWeight = ΔLinks × W_link",
            assumptions = listOf("Discrete link pitch = ${fmt(linkPitchMm, 2)} mm."),
            limitations = listOf("Non-modular or tapered designs cannot be adjusted symmetrically by arbitrary link counts."),
            sourceRef = "Bench Jewelry Repair & Resizing",
        )
    }

    // #22 Beaded Bracelet Calculator (directly reuses PearlEngine.calculateStrand!)
    fun calcBeadedBracelet(targetLengthMm: Double, beadDiamMm: Double, spacingMm: Double, claspMm: Double, sg: Double): JewelerCalcResult? {
        val strand = PearlEngine.calculateStrand(
            mode = StrandSolveMode.LengthToCount,
            isGraduated = false,
            centerDiameterMm = beadDiamMm,
            endDiameterMm = beadDiamMm,
            targetLengthMm = targetLengthMm,
            claspLengthMm = claspMm,
            knotAllowanceMm = spacingMm,
            strandCount = 1,
            sg = sg,
        ) ?: return null
        return JewelerCalcResult(
            calcId = "br_beaded",
            title = "Beaded Bracelet Calculator",
            classification = "Reuses PearlEngine Strand Geometry",
            primaryHeadline = "${strand.totalPearlCount} beads · ${fmt(strand.estimatedTotalWeight.grams, 2)} g (${fmt(strand.estimatedTotalWeight.carats, 1)} ct)",
            metrics = listOf(
                "Bead Count" to "${strand.totalPearlCount} beads (${fmt(beadDiamMm, 1)} mm)",
                "Finished Length" to "${fmt(strand.finishedLengthMm, 1)} mm (${fmt(strand.finishedLengthInches, 2)} in)",
                "Knot / Spacer Total" to "${fmt(strand.totalKnotLengthMm, 1)} mm",
                "Estimated Bead Weight (SG ${fmt(sg, 2)})" to "${fmt(strand.estimatedTotalWeight.grams, 2)} g (${fmt(strand.estimatedTotalWeight.carats, 1)} ct)",
            ),
            formulaUsed = "Delegated to PearlEngine.calculateStrand (exact spherical volume & spacing)",
            assumptions = listOf("Spherical beads at SG ${fmt(sg, 2)}; drill-hole weight reduction (~1–4%) neglected."),
            limitations = listOf("Large-diameter beads (≥10 mm) require extra outer-path length compared to wrist circumference."),
            sourceRef = "MineralAtlas PearlEngine · Shared Strand Engine",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = strand.totalPearlCount.toDouble(),
            diagramParamB = beadDiamMm,
            diagramParamC = spacingMm,
            diagramLabel = "${strand.totalPearlCount} beads · ${fmt(beadDiamMm, 1)} mm",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 3: NECKLACE & CHAIN CALCULATORS (#23 – #30)
    // ═══════════════════════════════════════════════════════════════════════

    // #23 Necklace Length Reference & Converter
    fun calcNecklaceLength(value: Double, unit: String): JewelerCalcResult? {
        if (value <= 0) return null
        val mm = when (unit) {
            "in" -> value * MM_PER_INCH
            "cm" -> value * 10.0
            "mm" -> value
            else -> return null
        }
        val inches = mm / MM_PER_INCH
        val style = PearlEngine.classifyStrandLength(inches)
        return JewelerCalcResult(
            calcId = "nk_length_ref",
            title = "Necklace Length Reference & Converter",
            classification = "Exact Unit Conversion + Trade Standards",
            primaryHeadline = "${fmt(inches, 1)} in · ${fmt(mm / 10.0, 1)} cm ($style)",
            metrics = listOf(
                "Standard Classification" to style,
                "Inches" to "${fmt(inches, 2)} in",
                "Centimeters" to "${fmt(mm / 10.0, 2)} cm",
                "Millimeters" to "${fmt(mm, 1)} mm",
                "Reference Scale" to "Collar 12–13\" · Choker 14–16\" · Princess 17–19\" · Matinee 20–24\" · Opera 30–36\" · Rope >36\"",
            ),
            formulaUsed = "1 in = 25.4 mm = 2.54 cm (classifications synced with PearlEngine)",
            assumptions = listOf("Standard adult necklace drape categories."),
            limitations = listOf("Visual drop on the neck varies with individual neck circumference and pendant weight."),
            sourceRef = "GIA / CIBJO Necklace Length Standards",
        )
    }

    // #24 Chain Weight Estimator
    fun calcChainWeight(lengthCm: Double, refWeightPerCmG: Double, refDensity: Double, targetDensity: Double, hollowFillRatio: Double = 1.0): JewelerCalcResult? {
        if (lengthCm <= 0 || refWeightPerCmG <= 0 || refDensity <= 0 || targetDensity <= 0 || hollowFillRatio !in 0.1..1.0) return null
        val adjustedPerCm = refWeightPerCmG * (targetDensity / refDensity) * hollowFillRatio
        val totalG = lengthCm * adjustedPerCm
        return JewelerCalcResult(
            calcId = "nk_chain_weight",
            title = "Chain Weight Estimator",
            classification = "Proportional Empirical Estimate",
            primaryHeadline = "${fmt(totalG, 2)} g (${fmt(adjustedPerCm, 3)} g/cm)",
            metrics = listOf(
                "Estimated Chain Weight" to "${fmt(totalG, 2)} g (${fmt(totalG / DWT_GRAMS, 2)} dwt)",
                "Adjusted Linear Density" to "${fmt(adjustedPerCm, 3)} g/cm",
                "Construction Factor" to if (hollowFillRatio < 0.99) "Hollow (${fmt(hollowFillRatio * 100.0, 0)}% of solid)" else "Solid (100%)",
                "Chain Length" to "${fmt(lengthCm, 1)} cm (${fmt(lengthCm / 2.54, 1)} in)",
            ),
            formulaUsed = "W = Length_cm × RefGramsPerCm × (ρ_target / ρ_ref) × HollowFactor",
            assumptions = listOf("Requires known/measured reference weight-per-cm for the specific chain weave (Cable, Curb, Cuban, Rope, Byzantine, etc.)."),
            limitations = listOf("Because chain weave packing varies wildly across manufacturers, MineralAtlas never fabricates universal weight-per-mm tables; always weigh a known sample length when quoting."),
            sourceRef = "Empirical Chain Scaling · Zero Fabricated Weave Factors",
        )
    }

    // #25 Chain Length & Weight Calculator (Forward & Reverse)
    fun calcChainLengthWeight(knownLengthCm: Double, knownWeightG: Double, targetInput: Double, solveForWeight: Boolean): JewelerCalcResult? {
        if (knownLengthCm <= 0 || knownWeightG <= 0 || targetInput <= 0) return null
        val gPerCm = knownWeightG / knownLengthCm
        val resultVal = if (solveForWeight) targetInput * gPerCm else targetInput / gPerCm
        return JewelerCalcResult(
            calcId = "nk_chain_len_wt",
            title = "Chain Length & Weight Calculator",
            classification = "Exact Linear Proportion (Forward / Reverse)",
            primaryHeadline = if (solveForWeight) "${fmt(resultVal, 2)} g @ ${fmt(targetInput, 1)} cm" else "${fmt(resultVal, 1)} cm (${fmt(resultVal / 2.54, 1)} in) @ ${fmt(targetInput, 2)} g",
            metrics = listOf(
                "Unit Linear Weight" to "${fmt(gPerCm, 4)} g/cm (${fmt(gPerCm * 2.54, 3)} g/in)",
                (if (solveForWeight) "Target Weight" else "Solved Length") to (if (solveForWeight) "${fmt(resultVal, 2)} g" else "${fmt(resultVal, 1)} cm (${fmt(resultVal / 2.54, 2)} in)"),
            ),
            formulaUsed = if (solveForWeight) "W_target = (W_known / L_known) × L_target" else "L_target = W_target / (W_known / L_known)",
            assumptions = listOf("Uniform chain gauge and clasp weight negligible or excluded from known sample."),
            limitations = listOf("For heavy clasps on short chains, subtract clasp weight before scaling."),
            sourceRef = "Exact Proportional Scaling",
        )
    }

    // #26 Diamond Necklace / Rivière Calculator (Uniform or Graduated)
    fun calcDiamondRiviere(lengthMm: Double, claspMm: Double, centerDiamMm: Double, endDiamMm: Double, linkGapMm: Double, graduated: Boolean): JewelerCalcResult? {
        if (lengthMm <= claspMm || centerDiamMm <= 1.0 || endDiamMm <= 0.8 || endDiamMm > centerDiamMm || linkGapMm < 0) return null
        val usable = lengthMm - claspMm
        val avgDiam = if (graduated) (centerDiamMm + endDiamMm) / 2.0 else centerDiamMm
        val count = floor(usable / (avgDiam + linkGapMm)).toInt().coerceAtLeast(3)
        val series = PearlEngine.buildGraduatedDiameterSeries(count, centerDiamMm, if (graduated) endDiamMm else centerDiamMm, graduated)
        // Standard round brilliant diamond carat estimate: ct ≈ d^3 × 0.0037 (equivalent to d×d×(0.61d)×0.0061)
        val tcw = series.sumOf { d -> d.pow(3) * 0.00372 }
        val totalSpan = series.sum() + count * linkGapMm + claspMm
        return JewelerCalcResult(
            calcId = "nk_diamond_riviere",
            title = "Diamond Necklace / Rivière Calculator",
            classification = "Geometric Layout & Carat Estimate",
            primaryHeadline = "$count diamonds · ~${fmt(tcw, 2)} ct TCW",
            metrics = listOf(
                "Layout" to if (graduated) "Graduated (${fmt(endDiamMm, 1)} → ${fmt(centerDiamMm, 1)} → ${fmt(endDiamMm, 1)} mm)" else "Uniform (${fmt(centerDiamMm, 1)} mm)",
                "Estimated Diamond Count" to "$count stones",
                "Estimated Total Carat Weight" to "~${fmt(tcw, 2)} ct",
                "Center Stone Est. Carat" to "~${fmt(centerDiamMm.pow(3) * 0.00372, 2)} ct",
                "Finished Length" to "${fmt(totalSpan, 1)} mm (${fmt(totalSpan / MM_PER_INCH, 2)} in)",
            ),
            formulaUsed = "Graduated series via PearlEngine; Round diamond ct ≈ 0.0061 × d² × (0.61·d)",
            assumptions = listOf("Round brilliant ideal-depth (~61%) diamonds; ${fmt(linkGapMm, 2)} mm link pitch clearance."),
            limitations = listOf("Carat totals are geometric estimates; actual parcel weights vary by cut depth and girdle thickness."),
            sourceRef = "GIA Round Brilliant Weight Formula · PearlEngine Graduated Series",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = count.toDouble(),
            diagramParamB = centerDiamMm,
            diagramParamC = if (graduated) endDiamMm else centerDiamMm,
            diagramLabel = "$count stones · ~${fmt(tcw, 1)} ct",
        )
    }

    // #27 Graduated Gemstone Layout Calculator (reuses PearlEngine.buildGraduatedDiameterSeries)
    fun calcGraduatedLayout(count: Int, centerMm: Double, endMm: Double, gapMm: Double, sg: Double): JewelerCalcResult? {
        if (count !in 3..300 || centerMm <= 0.5 || endMm <= 0.5 || endMm > centerMm || gapMm < 0 || sg <= 0.5) return null
        val series = PearlEngine.buildGraduatedDiameterSeries(count, centerMm, endMm, true)
        val totalSpanMm = series.sum() + max(0, count - 1) * gapMm
        // Faceted round standard approximation: ct ≈ d^3 * 0.62 * sg * 0.0018
        val estCarats = series.sumOf { d -> d.pow(3) * 0.62 * sg * 0.0018 }
        return JewelerCalcResult(
            calcId = "nk_graduated_layout",
            title = "Graduated Gemstone Layout Calculator",
            classification = "Reuses PearlEngine Graduated Series",
            primaryHeadline = "$count stones · Span ${fmt(totalSpanMm, 1)} mm · ~${fmt(estCarats, 2)} ct",
            metrics = listOf(
                "Stone Count" to "$count (symmetric graduation)",
                "Size Progression" to "${fmt(endMm, 2)} mm ends → ${fmt(centerMm, 2)} mm center",
                "Total Linear Span (incl. gaps)" to "${fmt(totalSpanMm, 1)} mm (${fmt(totalSpanMm / MM_PER_INCH, 2)} in)",
                "Estimated Faceted Round TCW (SG ${fmt(sg, 2)})" to "~${fmt(estCarats, 2)} ct",
            ),
            formulaUsed = "d_i = d_end + (d_center − d_end)×(1 − |i − mid|/mid); Weight via WeightEstimator round geometry",
            assumptions = listOf("Symmetric linear graduation across $count round gemstones at SG ${fmt(sg, 2)}."),
            limitations = listOf("Fancy shapes (ovals, pears, cushions) require individual calibrated weights."),
            sourceRef = "MineralAtlas PearlEngine + WeightEstimator",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = count.toDouble(),
            diagramParamB = centerMm,
            diagramParamC = endMm,
            diagramLabel = "Graduated ${fmt(endMm, 1)}–${fmt(centerMm, 1)} mm",
        )
    }

    // #28 Bead Strand Calculator (direct delegation to PearlEngine.calculateStrand)
    fun calcBeadStrand(targetLengthMm: Double, beadDiamMm: Double, endDiamMm: Double, graduated: Boolean, knotMm: Double, claspMm: Double, sg: Double): JewelerCalcResult? {
        val r = PearlEngine.calculateStrand(
            mode = StrandSolveMode.LengthToCount,
            isGraduated = graduated,
            centerDiameterMm = beadDiamMm,
            endDiameterMm = if (graduated) endDiamMm else beadDiamMm,
            targetLengthMm = targetLengthMm,
            claspLengthMm = claspMm,
            knotAllowanceMm = knotMm,
            strandCount = 1,
            sg = sg,
        ) ?: return null
        return JewelerCalcResult(
            calcId = "nk_bead_strand",
            title = "Bead Strand Calculator",
            classification = "Shared PearlEngine Strand Engine",
            primaryHeadline = "${r.totalPearlCount} beads · ${fmt(r.finishedLengthInches, 1)} in (${r.styleClassification})",
            metrics = listOf(
                "Bead Count" to "${r.totalPearlCount} beads",
                "Finished Length" to "${fmt(r.finishedLengthCm, 1)} cm (${fmt(r.finishedLengthInches, 2)} in)",
                "Knot / Spacer Allowance" to "${fmt(r.totalKnotLengthMm, 1)} mm total",
                "Estimated Weight (SG ${fmt(sg, 2)})" to "${fmt(r.estimatedTotalWeight.grams, 2)} g (${fmt(r.estimatedTotalWeight.carats, 1)} ct)",
            ),
            formulaUsed = "Delegated directly to PearlEngine.calculateStrand",
            assumptions = r.notes,
            limitations = listOf("Assumes spherical beads; oval/rondelle beads require axial drill-length entry."),
            sourceRef = "MineralAtlas PearlEngine · CIBJO",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = r.totalPearlCount.toDouble(),
            diagramParamB = r.centerDiameterMm,
            diagramParamC = r.endDiameterMm,
            diagramLabel = "${r.totalPearlCount} beads · ${r.styleClassification}",
        )
    }

    // #29 Multi-Strand Necklace Calculator (direct delegation to PearlEngine.calculateStrand)
    fun calcMultiStrand(innerLengthMm: Double, strandCount: Int, stepMm: Double, beadDiamMm: Double, knotMm: Double, claspMm: Double, sg: Double): JewelerCalcResult? {
        val r = PearlEngine.calculateStrand(
            mode = StrandSolveMode.LengthToCount,
            isGraduated = false,
            centerDiameterMm = beadDiamMm,
            targetLengthMm = innerLengthMm,
            claspLengthMm = claspMm,
            knotAllowanceMm = knotMm,
            strandCount = strandCount,
            sg = sg,
            multiStrandStepMm = stepMm,
        ) ?: return null
        val outerLengthMm = r.finishedLengthMm + (strandCount - 1) * stepMm
        return JewelerCalcResult(
            calcId = "nk_multi_strand",
            title = "Multi-Strand Necklace Calculator",
            classification = "Shared PearlEngine Multi-Strand Engine",
            primaryHeadline = "$strandCount strands · ${r.totalPearlCount} total beads · ${fmt(r.estimatedTotalWeight.grams, 1)} g",
            metrics = listOf(
                "Inner Strand Length" to "${fmt(r.finishedLengthCm, 1)} cm (${fmt(r.finishedLengthInches, 1)} in · ${r.pearlCountPerStrand} beads)",
                "Outer Strand Length" to "${fmt(outerLengthMm / 10.0, 1)} cm (${fmt(outerLengthMm / MM_PER_INCH, 1)} in)",
                "Total Beads Across $strandCount Strands" to "${r.totalPearlCount} beads",
                "Estimated Total Bead Weight" to "${fmt(r.estimatedTotalWeight.grams, 2)} g (${fmt(r.estimatedTotalWeight.carats, 1)} ct)",
            ),
            formulaUsed = "Delegated directly to PearlEngine.calculateStrand (nested outer drape +${fmt(stepMm, 1)} mm/strand)",
            assumptions = r.notes,
            limitations = listOf("Torsade/twisted multi-strand necklaces require additional ~10–15% length for twist take-up."),
            sourceRef = "MineralAtlas PearlEngine",
            diagramType = CalcDiagramType.ChainLayout,
            diagramParamA = r.totalPearlCount.toDouble(),
            diagramParamB = beadDiamMm,
            diagramLabel = "$strandCount strands · ${r.totalPearlCount} beads",
        )
    }

    // #30 Necklace Resizing Calculator
    fun calcNecklaceResize(currentLenMm: Double, targetLenMm: Double, currentWeightG: Double, unitPitchMm: Double): JewelerCalcResult? {
        if (currentLenMm <= 0 || targetLenMm <= 0 || currentWeightG < 0 || unitPitchMm <= 0.2) return null
        val deltaMm = targetLenMm - currentLenMm
        val units = (deltaMm / unitPitchMm).roundToInt()
        val deltaWeight = if (currentWeightG > 0) currentWeightG * (deltaMm / currentLenMm) else 0.0
        return JewelerCalcResult(
            calcId = "nk_resize",
            title = "Necklace Resizing Calculator",
            classification = "Proportional & Pitch Estimate",
            primaryHeadline = "${if (deltaMm >= 0) "Lengthen +" else "Shorten −"}${fmt(abs(deltaMm), 1)} mm (${if (units >= 0) "+$units" else "$units"} links/beads)",
            metrics = listOf(
                "Length Delta" to "${if (deltaMm >= 0) "+" else ""}${fmt(deltaMm, 1)} mm (${if (deltaMm >= 0) "+" else ""}${fmt(deltaMm / MM_PER_INCH, 2)} in)",
                "Estimated Link / Bead Delta" to "${if (units >= 0) "+" else ""}$units units @ ${fmt(unitPitchMm, 1)} mm pitch",
                "Estimated Weight Change" to "${if (deltaWeight >= 0) "+" else ""}${fmt(deltaWeight, 2)} g",
                "New Style Category" to PearlEngine.classifyStrandLength(targetLenMm / MM_PER_INCH),
            ),
            formulaUsed = "ΔUnits = round((L_target − L_current) / Pitch); ΔWeight ≈ W_current × (ΔL / L_current)",
            assumptions = listOf("Uniform chain/strand construction along adjusted section."),
            limitations = listOf("Graduated necklaces must be lengthened/shortened symmetrically near the clasp ends."),
            sourceRef = "Bench Jewelry Resizing Practice",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 4: EARRING CALCULATORS (#31 – #35)
    // ═══════════════════════════════════════════════════════════════════════

    // #31 Diamond Stud Calculator (Forward & Reverse)
    fun calcDiamondStud(inputCarats: Double, inputIsPairTcw: Boolean): JewelerCalcResult? {
        if (inputCarats <= 0) return null
        val singleCt = if (inputIsPairTcw) inputCarats / 2.0 else inputCarats
        val pairTcw = singleCt * 2.0
        val estDiamMm = (singleCt / 0.00372).pow(1.0 / 3.0)
        return JewelerCalcResult(
            calcId = "er_diamond_stud",
            title = "Diamond Stud Calculator",
            classification = "Exact TCW + Ideal-Cut Diameter Estimate",
            primaryHeadline = "${fmt(pairTcw, 2)} ct Pair (${fmt(singleCt, 2)} ct each · ~${fmt(estDiamMm, 2)} mm)",
            metrics = listOf(
                "Pair Total Carat Weight (TCW)" to "${fmt(pairTcw, 2)} ct",
                "Single Stud Carat Weight" to "${fmt(singleCt, 3)} ct",
                "Approx. Round Brilliant Diameter" to "~${fmt(estDiamMm, 2)} mm each",
                "Approx. 4-Prong Setting Outer Width" to "~${fmt(estDiamMm + 0.8, 1)} mm",
            ),
            formulaUsed = "PairTCW = 2 × SingleCt; d ≈ (SingleCt / 0.00372)^(1/3) mm",
            assumptions = listOf("Round brilliant cut at ~61% total depth."),
            limitations = listOf("Deep-cut diamonds face up smaller and shallow cuts face up larger than the nominal diameter."),
            sourceRef = "GIA Round Brilliant Geometry",
        )
    }

    // #32 Hoop Earring Weight Calculator (Solid & Hollow Torus Arc)
    fun calcHoopWeight(outerDiamMm: Double, tubeDiamMm: Double, wallMm: Double, arcDegrees: Double, density: Double): JewelerCalcResult? {
        if (outerDiamMm !in 6.0..120.0 || tubeDiamMm <= 0.5 || tubeDiamMm * 2.0 >= outerDiamMm || arcDegrees !in 90.0..360.0 || density <= 0) return null
        val isHollow = wallMm > 0 && wallMm * 2.0 < tubeDiamMm
        val rMajor = (outerDiamMm - tubeDiamMm) / 2.0
        val rOut = tubeDiamMm / 2.0
        val rIn = if (isHollow) rOut - wallMm else 0.0
        val arcFrac = arcDegrees / 360.0
        // Torus volume = 2 * pi^2 * R * (rOut^2 - rIn^2)
        val volOneMm3 = arcFrac * 2.0 * PI * PI * rMajor * (rOut * rOut - rIn * rIn)
        val singleG = (volOneMm3 / 1000.0) * density
        val pairG = singleG * 2.0
        val comfortNote = when {
            singleG <= 4.0 -> "Very comfortable everyday ear weight (≤4 g/ear)."
            singleG <= 8.0 -> "Moderate statement weight (4–8 g/ear)."
            else -> "Heavy per-ear weight (>8 g/ear) — consider hollow tubing or ear-support backs."
        }
        return JewelerCalcResult(
            calcId = "er_hoop_weight",
            title = "Hoop Earring Weight Calculator",
            classification = "Geometric Torus Estimate",
            primaryHeadline = "${fmt(pairG, 2)} g Pair (${fmt(singleG, 2)} g each)",
            metrics = listOf(
                "Pair Metal Weight" to "${fmt(pairG, 2)} g",
                "Single Hoop Weight" to "${fmt(singleG, 2)} g",
                "Inner Hoop Diameter" to "${fmt(outerDiamMm - 2.0 * tubeDiamMm, 1)} mm",
                "Construction" to if (isHollow) "Hollow (${fmt(wallMm, 2)} mm wall)" else "Solid Round Wire/Tube",
                "Wear Comfort Note" to comfortNote,
            ),
            formulaUsed = "V_one = (Arc°/360) × 2π²R(r_out² − r_in²); Pair = 2 × V_one × ρ / 1000",
            assumptions = listOf("Circular cross-section hoop over ${fmt(arcDegrees, 0)}° arc at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Excludes post, click-top hinge, and internal solder."),
            sourceRef = "Torus / Pappus Geometric Volume",
            diagramType = CalcDiagramType.BangleProfile,
            diagramParamA = tubeDiamMm,
            diagramParamB = tubeDiamMm,
            diagramParamC = if (isHollow) wallMm else 0.0,
            diagramLabel = "Hoop Ø${fmt(outerDiamMm, 0)}mm · ${if (isHollow) "Hollow" else "Solid"}",
        )
    }

    // #33 Inside-Out Hoop Calculator
    fun calcInsideOutHoop(outerDiamMm: Double, hoopThickMm: Double, stoneDiamMm: Double, gapMm: Double, caratPerStone: Double): JewelerCalcResult? {
        if (outerDiamMm !in 10.0..100.0 || hoopThickMm <= 1.0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null
        val innerDiamMm = max(4.0, outerDiamMm - 2.0 * hoopThickMm)
        val pitch = stoneDiamMm + gapMm
        val outerFrontCount = floor((PI * outerDiamMm * 0.5) / pitch).toInt().coerceAtLeast(1)
        val innerBackCount = floor((PI * innerDiamMm * 0.5) / pitch).toInt().coerceAtLeast(1)
        val perEarring = outerFrontCount + innerBackCount
        val pairTotal = perEarring * 2
        val pairTcw = pairTotal * caratPerStone
        return JewelerCalcResult(
            calcId = "er_inside_out_hoop",
            title = "Inside-Out Hoop Calculator",
            classification = "Geometric Arc-Layout Estimate",
            primaryHeadline = "$pairTotal stones/pair ($perEarring each) · ${fmt(pairTcw, 2)} ct TCW",
            metrics = listOf(
                "Outer Front Half (per earring)" to "$outerFrontCount stones (on Ø${fmt(outerDiamMm, 1)} mm outer arc)",
                "Inner Back Half (per earring)" to "$innerBackCount stones (on Ø${fmt(innerDiamMm, 1)} mm inner arc)",
                "Total Stones per Pair" to "$pairTotal stones",
                "Estimated Pair TCW" to "${fmt(pairTcw, 2)} ct",
            ),
            formulaUsed = "OuterCount = floor(0.5·π·OD / Pitch); InnerCount = floor(0.5·π·ID / Pitch); Pair = 2×(Outer+Inner)",
            assumptions = listOf("180° outer-front and 180° inner-back stone setting at ${fmt(pitch, 2)} mm stone pitch."),
            limitations = listOf("Hinge and latch zones typically consume 1–2 stone positions near top/bottom."),
            sourceRef = "Circular Arc Packing Geometry",
            diagramType = CalcDiagramType.StoneCircle,
            diagramParamA = outerFrontCount.toDouble(),
            diagramParamB = 180.0,
            diagramLabel = "$outerFrontCount outer + $innerBackCount inner / ear",
        )
    }

    // #34 Earring Pair Calculator
    fun calcEarringPair(singleMetalG: Double, singleGemCt: Double): JewelerCalcResult? {
        if (singleMetalG < 0 || singleGemCt < 0 || (singleMetalG == 0.0 && singleGemCt == 0.0)) return null
        val singleTotalG = singleMetalG + singleGemCt * CARAT_GRAMS
        val pairMetalG = singleMetalG * 2.0
        val pairGemCt = singleGemCt * 2.0
        val pairTotalG = singleTotalG * 2.0
        return JewelerCalcResult(
            calcId = "er_pair_calc",
            title = "Earring Pair Calculator",
            classification = "Exact Mathematical",
            primaryHeadline = "${fmt(pairTotalG, 2)} g Pair (${fmt(singleTotalG, 2)} g/ear) · ${fmt(pairGemCt, 2)} ct TCW",
            metrics = listOf(
                "Pair Gross Weight" to "${fmt(pairTotalG, 2)} g (${fmt(singleTotalG, 2)} g per earring)",
                "Pair Net Metal Weight" to "${fmt(pairMetalG, 2)} g (${fmt(singleMetalG, 2)} g each)",
                "Pair Total Gem Weight" to "${fmt(pairGemCt, 2)} ct (${fmt(singleGemCt, 2)} ct each)",
                "Ear Comfort Guidance" to if (singleTotalG <= 5.0) "Light–Medium (comfortable for extended wear)" else "Statement weight (>5 g/ear)",
            ),
            formulaUsed = "PairGross = 2 × (SingleMetal_g + SingleGem_ct × 0.2)",
            assumptions = listOf("Matched left and right earrings."),
            limitations = listOf("Include earring backs/butterfly nuts if weighing complete retail assembly."),
            sourceRef = "Exact Mass Balance",
        )
    }

    // #35 Earring Matching Assistant (User-Defined Tolerances — ZERO universal score!)
    fun calcEarringMatching(l1: Double, w1: Double, d1: Double, ct1: Double, l2: Double, w2: Double, d2: Double, ct2: Double, dimTolMm: Double = 0.20, ctTolPct: Double = 5.0): JewelerCalcResult? {
        if (l1 <= 0 || w1 <= 0 || l2 <= 0 || w2 <= 0 || dimTolMm <= 0 || ctTolPct <= 0) return null
        val dL = abs(l1 - l2)
        val dW = abs(w1 - w2)
        val dD = abs(d1 - d2)
        val avgCt = (ct1 + ct2) / 2.0
        val ctDiffPct = if (avgCt > 0) (abs(ct1 - ct2) / avgCt) * 100.0 else 0.0
        val checks = listOf(
            "Length Δ" to "${fmt(dL, 2)} mm (${if (dL <= dimTolMm) "Within" else "EXCEEDS"} ±${fmt(dimTolMm, 2)} mm)",
            "Width Δ" to "${fmt(dW, 2)} mm (${if (dW <= dimTolMm) "Within" else "EXCEEDS"} ±${fmt(dimTolMm, 2)} mm)",
            "Depth Δ" to "${fmt(dD, 2)} mm (${if (dD <= dimTolMm * 1.5) "Within" else "EXCEEDS"} ±${fmt(dimTolMm * 1.5, 2)} mm)",
            "Weight Δ" to "${fmt(abs(ct1 - ct2), 3)} ct (${fmt(ctDiffPct, 1)}% — ${if (ctDiffPct <= ctTolPct) "Within" else "EXCEEDS"} ±${fmt(ctTolPct, 1)}%)",
        )
        val allWithin = dL <= dimTolMm && dW <= dimTolMm && dD <= dimTolMm * 1.5 && ctDiffPct <= ctTolPct
        return JewelerCalcResult(
            calcId = "er_matching_assist",
            title = "Earring Matching Assistant",
            classification = "User-Tolerance Comparison (Zero Universal Score)",
            primaryHeadline = if (allWithin) "All Measurements Within User Tolerances" else "One or More Dimensions Exceed User Tolerances",
            metrics = checks + listOf("Pair Combined Weight" to "${fmt(ct1 + ct2, 2)} ct"),
            formulaUsed = "Compares |L1−L2|, |W1−W2|, |D1−D2| vs. ±Tol_mm and |ct1−ct2|/avg vs. ±Tol_%",
            assumptions = listOf("Evaluated strictly against user-defined tolerances (±${fmt(dimTolMm, 2)} mm face-up, ±${fmt(ctTolPct, 1)}% weight)."),
            limitations = listOf("Color, clarity, brilliance, fluorescence, and cut appearance must always be matched visually side-by-side under controlled lighting. No artificial numeric matching score is invented."),
            sourceRef = "Gemological Pair-Matching Tolerance Practice",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 5: RING & SETTING CALCULATORS (#36 – #43)
    // ═══════════════════════════════════════════════════════════════════════

    // #36 Ring Band Weight Calculator
    fun calcRingBandWeight(innerDiamMm: Double, widthMm: Double, thicknessMm: Double, profile: String, density: Double): JewelerCalcResult? {
        if (innerDiamMm !in 11.0..26.0 || widthMm <= 0.5 || thicknessMm <= 0.4 || density <= 0) return null
        val areaFactor = when (profile) {
            "Flat" -> 1.00
            "Half-Round / D-Shape" -> PI / 4.0
            "Comfort-Fit / Court" -> 0.85
            "Knife-Edge" -> 0.55
            else -> 0.85
        }
        val areaMm2 = areaFactor * widthMm * thicknessMm
        val meanCircMm = PI * (innerDiamMm + thicknessMm)
        val volMm3 = areaMm2 * meanCircMm
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "rg_band_weight",
            title = "Ring Band Weight Calculator",
            classification = "Geometric Estimate (Pappus Centroid)",
            primaryHeadline = "${fmt(grams, 2)} g ($profile · ID ${fmt(innerDiamMm, 2)} mm)",
            metrics = listOf(
                "Estimated Band Weight" to "${fmt(grams, 2)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)",
                "Inner Circumference" to "${fmt(PI * innerDiamMm, 2)} mm",
                "Cross-Section Area ($profile)" to "${fmt(areaMm2, 2)} mm²",
                "Estimated Metal Volume" to "${fmt(volMm3 / 1000.0, 3)} cm³",
            ),
            formulaUsed = "V = k_profile × W × T × π × (ID + T); Weight = (V / 1000) × ρ",
            assumptions = listOf("Uniform un-tapered shank (${fmt(widthMm, 1)} mm wide × ${fmt(thicknessMm, 1)} mm thick) at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Excludes head/gallery, hollowed under-galleries, stone cutouts, and heavy shank taper."),
            sourceRef = "Pappus Theorem · ISO 8653 Ring Sizing",
            diagramType = CalcDiagramType.RingProfile,
            diagramParamA = widthMm,
            diagramParamB = thicknessMm,
            diagramParamC = areaFactor,
            diagramLabel = "$profile ${fmt(widthMm, 1)}×${fmt(thicknessMm, 1)} mm",
        )
    }

    // #37 Ring Resizing Calculator
    fun calcRingResize(oldDiamMm: Double, newDiamMm: Double, widthMm: Double, thicknessMm: Double, density: Double): JewelerCalcResult? {
        if (oldDiamMm !in 11.0..26.0 || newDiamMm !in 11.0..26.0 || widthMm <= 0 || thicknessMm <= 0 || density <= 0) return null
        val oldCirc = PI * oldDiamMm
        val newCirc = PI * newDiamMm
        val deltaLen = newCirc - oldCirc
        val volDeltaMm3 = abs(deltaLen) * (widthMm * thicknessMm * 0.85)
        val metalDeltaG = (volDeltaMm3 / 1000.0) * density * if (deltaLen >= 0) 1.0 else -1.0
        return JewelerCalcResult(
            calcId = "rg_resize",
            title = "Ring Resizing Calculator",
            classification = "Exact Circumference Delta + Metal Estimate",
            primaryHeadline = "${if (deltaLen >= 0) "Add +" else "Remove −"}${fmt(abs(deltaLen), 2)} mm strip (~${if (metalDeltaG >= 0) "+" else ""}${fmt(metalDeltaG, 2)} g)",
            metrics = listOf(
                "Old → New Inner Circumference" to "${fmt(oldCirc, 2)} mm → ${fmt(newCirc, 2)} mm",
                "Sizing Strip Length (Neutral Axis)" to "${if (deltaLen >= 0) "+" else ""}${fmt(deltaLen, 2)} mm",
                "Estimated Sizing Metal Weight" to "${if (metalDeltaG >= 0) "+" else ""}${fmt(metalDeltaG, 2)} g",
                "Bench Caution" to if (abs(newDiamMm - oldDiamMm) > 1.5) "Large resize (>2 US sizes) — inspect pavé/prong tension closely!" else "Standard resize range.",
            ),
            formulaUsed = "ΔC = π × (D_new − D_old); ΔWeight ≈ ΔC × (0.85·W·T) × ρ / 1000",
            assumptions = listOf("Assumes comfort-fit/court shank cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Full eternity bands, tension settings, and heavy enamel rings generally cannot be conventionally cut-and-solder resized."),
            sourceRef = "ISO 8653 · Bench Goldsmithing Resizing",
        )
    }

    // #38 Eternity Band Calculator
    fun calcEternityBand(innerDiamMm: Double, settingHeightMm: Double, stoneDiamMm: Double, gapMm: Double, caratPerStone: Double): JewelerCalcResult? {
        if (innerDiamMm !in 11.0..26.0 || settingHeightMm < 0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null
        val outerStonePathCirc = PI * (innerDiamMm + 2.0 * settingHeightMm)
        val pitch = stoneDiamMm + gapMm
        val count = floor(outerStonePathCirc / pitch).toInt().coerceAtLeast(1)
        val tcw = count * caratPerStone
        val residualMm = outerStonePathCirc - (count * pitch)
        return JewelerCalcResult(
            calcId = "rg_eternity",
            title = "Eternity Band Calculator",
            classification = "Geometric Circular Packing Estimate",
            primaryHeadline = "$count stones · ${fmt(tcw, 2)} ct TCW",
            metrics = listOf(
                "Full-Circle Stone Count" to "$count stones",
                "Estimated Total Carat Weight" to "${fmt(tcw, 2)} ct",
                "Stone-Girdle Path Circumference" to "${fmt(outerStonePathCirc, 2)} mm",
                "Residual Circumference Spread" to "${fmt(residualMm, 2)} mm (${fmt(residualMm / count, 3)} mm/stone)",
            ),
            formulaUsed = "Circ = π × (ID + 2×SettingHeight); Count = floor(Circ / (StoneDiam + Gap))",
            assumptions = listOf("Stones seated at radial height +${fmt(settingHeightMm, 1)} mm above inner finger diameter."),
            limitations = listOf("Actual CAD stone count may adjust by ±1 stone to close the circle evenly without an awkward metal gap."),
            sourceRef = "Circular Setting Geometry",
            diagramType = CalcDiagramType.StoneCircle,
            diagramParamA = count.toDouble(),
            diagramParamB = 360.0,
            diagramLabel = "$count stones · 360° Eternity",
        )
    }

    // #39 Half-Eternity Calculator
    fun calcHalfEternity(innerDiamMm: Double, settingHeightMm: Double, coverageDeg: Double, stoneDiamMm: Double, gapMm: Double, caratPerStone: Double): JewelerCalcResult? {
        if (innerDiamMm !in 11.0..26.0 || coverageDeg !in 60.0..300.0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null
        val arcMm = (coverageDeg / 360.0) * PI * (innerDiamMm + 2.0 * settingHeightMm)
        val pitch = stoneDiamMm + gapMm
        val count = floor(arcMm / pitch).toInt().coerceAtLeast(1)
        val tcw = count * caratPerStone
        return JewelerCalcResult(
            calcId = "rg_half_eternity",
            title = "Half-Eternity Calculator",
            classification = "Geometric Arc Layout Estimate",
            primaryHeadline = "$count stones (${fmt(coverageDeg, 0)}° arc) · ${fmt(tcw, 2)} ct TCW",
            metrics = listOf(
                "Stone Count" to "$count stones",
                "Estimated Total Carat Weight" to "${fmt(tcw, 2)} ct",
                "Set Arc Length" to "${fmt(arcMm, 2)} mm (${fmt(coverageDeg, 0)}°)",
                "Plain Sizing-Bar Arc Remaining" to "${fmt(360.0 - coverageDeg, 0)}° (allows conventional resizing)",
            ),
            formulaUsed = "Arc = (Coverage°/360) × π × (ID + 2×H); Count = floor(Arc / (d + Gap))",
            assumptions = listOf("Coverage = ${fmt(coverageDeg, 0)}° (180° = Half-Eternity, 270° = Three-Quarter Eternity)."),
            limitations = listOf("Keep at least 90°–120° plain metal at bottom shank to preserve resizing ability."),
            sourceRef = "Circular Arc Setting Geometry",
            diagramType = CalcDiagramType.StoneCircle,
            diagramParamA = count.toDouble(),
            diagramParamB = coverageDeg,
            diagramLabel = "$count stones · ${fmt(coverageDeg, 0)}° Arc",
        )
    }

    // #40 Halo Stone Calculator
    fun calcHaloStones(centerShape: String, centerLengthMm: Double, centerWidthMm: Double, airlineGapMm: Double, meleeDiamMm: Double, meleeGapMm: Double, meleeCarat: Double): JewelerCalcResult? {
        if (centerLengthMm <= 2.0 || centerWidthMm <= 2.0 || airlineGapMm < 0 || meleeDiamMm <= 0.5 || meleeGapMm < 0 || meleeCarat <= 0) return null
        val offset = airlineGapMm + (meleeDiamMm / 2.0)
        val haloPerim = when (centerShape) {
            "Round" -> PI * (centerLengthMm + 2.0 * offset)
            "Oval" -> {
                val a = centerLengthMm / 2.0 + offset
                val b = centerWidthMm / 2.0 + offset
                PI * (3.0 * (a + b) - sqrt((3.0 * a + b) * (a + 3.0 * b)))
            }
            "Emerald / Cushion" -> {
                val cornerR = minOf(centerLengthMm, centerWidthMm) * 0.2 + offset
                2.0 * max(0.0, centerLengthMm - 2.0 * (cornerR - offset)) +
                    2.0 * max(0.0, centerWidthMm - 2.0 * (cornerR - offset)) +
                    2.0 * PI * cornerR
            }
            else -> 2.0 * (centerLengthMm + centerWidthMm) + 2.0 * PI * offset
        }
        val count = floor(haloPerim / (meleeDiamMm + meleeGapMm)).toInt().coerceAtLeast(4)
        val tcw = count * meleeCarat
        return JewelerCalcResult(
            calcId = "rg_halo",
            title = "Halo Stone Calculator",
            classification = "Geometric Perimeter Estimate",
            primaryHeadline = "$count melee stones · ${fmt(tcw, 2)} ct Halo TCW",
            metrics = listOf(
                "Estimated Halo Melee Count" to "$count stones (${fmt(meleeDiamMm, 2)} mm each)",
                "Estimated Halo TCW" to "${fmt(tcw, 2)} ct",
                "Melee Centerline Perimeter" to "${fmt(haloPerim, 2)} mm",
                "Center Stone + Airline" to "$centerShape ${fmt(centerLengthMm, 1)}×${fmt(centerWidthMm, 1)} mm (+${fmt(airlineGapMm, 2)} mm gap)",
            ),
            formulaUsed = "Count = floor(HaloCenterlinePerimeter / (MeleeDiam + Gap))",
            assumptions = listOf("Single-row uniform halo around $centerShape center."),
            limitations = listOf("Sharp corners on princess/marquise/pear halos require custom corner stone sizing."),
            sourceRef = "CAD Halo Perimeter Geometry",
            diagramType = CalcDiagramType.StoneCircle,
            diagramParamA = count.toDouble(),
            diagramParamB = 360.0,
            diagramLabel = "$count Halo Melee ($centerShape)",
        )
    }

    // #41 Pavé Stone Calculator
    fun calcPaveStones(lengthMm: Double, widthMm: Double, meleeDiamMm: Double, beadGapMm: Double, meleeCarat: Double): JewelerCalcResult? {
        if (lengthMm <= 1.0 || widthMm <= 1.0 || meleeDiamMm <= 0.5 || beadGapMm < 0 || meleeCarat <= 0) return null
        val pitch = meleeDiamMm + beadGapMm
        val rowPitch = pitch * 0.8660254 // Hexagonal / honeycomb close-packing height = sqrt(3)/2
        val rows = if (widthMm < pitch) 1 else (1 + floor((widthMm - meleeDiamMm) / rowPitch).toInt()).coerceAtLeast(1)
        val stonesEven = floor(lengthMm / pitch).toInt().coerceAtLeast(1)
        val stonesOdd = if (rows > 1) floor((lengthMm - pitch * 0.5) / pitch).toInt().coerceAtLeast(1) else stonesEven
        var total = 0
        for (r in 0 until rows) total += if (r % 2 == 0) stonesEven else stonesOdd
        val tcw = total * meleeCarat
        return JewelerCalcResult(
            calcId = "rg_pave",
            title = "Pavé Stone Calculator",
            classification = "Hexagonal / Honeycomb Packing Estimate",
            primaryHeadline = "$total melee across $rows row(s) · ${fmt(tcw, 2)} ct TCW",
            metrics = listOf(
                "Estimated Stone Count" to "$total stones ($rows staggered row(s))",
                "Estimated Pavé TCW" to "${fmt(tcw, 2)} ct",
                "Pavé Zone Area" to "${fmt(lengthMm * widthMm, 1)} mm² (${fmt(lengthMm, 1)} × ${fmt(widthMm, 1)} mm)",
                "Center-to-Center Pitch" to "${fmt(pitch, 2)} mm (row spacing ${fmt(rowPitch, 2)} mm)",
            ),
            formulaUsed = "Honeycomb packing: RowSpacing = (d + Gap) × √3/2",
            assumptions = listOf("Flat or gently curved pavé field with ${fmt(beadGapMm, 2)} mm shared-bead wall clearance."),
            limitations = listOf("Double-curved bombé surfaces, borders, and tapered galleries reduce effective packable count by 10–25%."),
            sourceRef = "Hexagonal Circle Packing Geometry",
        )
    }

    // #42 Channel Setting Calculator
    fun calcChannelSetting(channelLengthMm: Double, stoneLengthMm: Double, clearanceMm: Double, caratPerStone: Double): JewelerCalcResult? {
        if (channelLengthMm <= 1.0 || stoneLengthMm <= 0.5 || clearanceMm < 0 || caratPerStone <= 0) return null
        val pitch = stoneLengthMm + clearanceMm
        val count = floor(channelLengthMm / pitch).toInt().coerceAtLeast(1)
        val usedMm = count * pitch
        val leftoverMm = channelLengthMm - usedMm
        return JewelerCalcResult(
            calcId = "rg_channel",
            title = "Channel Setting Calculator",
            classification = "Geometric Linear Estimate",
            primaryHeadline = "$count stones · ${fmt(count * caratPerStone, 2)} ct TCW",
            metrics = listOf(
                "Stone Count" to "$count stones",
                "Estimated TCW" to "${fmt(count * caratPerStone, 2)} ct",
                "Occupied Channel Length" to "${fmt(usedMm, 2)} mm of ${fmt(channelLengthMm, 2)} mm",
                "Residual End Gap" to "${fmt(leftoverMm, 2)} mm ${if (leftoverMm > 0.4) "(adjust channel length or stone size!)" else "(tight fit)"}",
            ),
            formulaUsed = "Count = floor(ChannelLength / (StoneLength + Clearance))",
            assumptions = listOf("Uniform princess/baguette/round stones (${fmt(stoneLengthMm, 2)} mm) with ${fmt(clearanceMm, 2)} mm inter-stone clearance."),
            limitations = listOf("Curved ring channels have slightly different inner-girdle vs. table spacing; never let diamond girdles touch hard under pressure."),
            sourceRef = "Bench Stone-Setting Channel Geometry",
        )
    }

    // #43 Bezel Metal Calculator (Exact Neutral-Axis Strip Bending Formula)
    fun calcBezelMetal(stoneLengthMm: Double, stoneWidthMm: Double, isOval: Boolean, bezelHeightMm: Double, stripThickMm: Double, density: Double): JewelerCalcResult? {
        if (stoneLengthMm <= 1.0 || stoneWidthMm <= 1.0 || bezelHeightMm <= 0.5 || stripThickMm <= 0.1 || density <= 0) return null
        val perim = if (!isOval && abs(stoneLengthMm - stoneWidthMm) < 1e-6) {
            PI * stoneLengthMm
        } else {
            val a = stoneLengthMm / 2.0
            val b = stoneWidthMm / 2.0
            PI * (3.0 * (a + b) - sqrt((3.0 * a + b) * (a + 3.0 * b)))
        }
        // Neutral-axis bending allowance: add pi * thickness
        val stripLenMm = perim + PI * stripThickMm
        val volMm3 = stripLenMm * bezelHeightMm * stripThickMm
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "rg_bezel",
            title = "Bezel Metal Calculator",
            classification = "Exact Neutral-Axis Bending Formula",
            primaryHeadline = "Cut Strip ${fmt(stripLenMm, 2)} mm · ${fmt(grams, 2)} g",
            metrics = listOf(
                "Stone Girdle Perimeter" to "${fmt(perim, 2)} mm",
                "Required Blank Strip Length" to "${fmt(stripLenMm, 2)} mm (includes +π·t = +${fmt(PI * stripThickMm, 2)} mm bending allowance)",
                "Strip Dimensions" to "${fmt(stripLenMm, 2)} × ${fmt(bezelHeightMm, 2)} × ${fmt(stripThickMm, 2)} mm",
                "Estimated Bezel Strip Weight" to "${fmt(grams, 3)} g",
            ),
            formulaUsed = "StripLength = StonePerimeter + π × Thickness; Weight = L × H × T × ρ / 1000",
            assumptions = listOf("Neutral bending axis at mid-thickness; density = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Add ~0.5–1.0 mm extra for filing/fitting seam and stone-girdle tolerance if hand-fitting cabochons."),
            sourceRef = "McCreight — The Complete Metalsmith · Neutral Axis Bending",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 6: MANUFACTURING & BENCH JEWELER CALCULATORS (#44 – #54)
    // ═══════════════════════════════════════════════════════════════════════

    // #44 Wire Weight Calculator
    fun calcWireWeight(profile: String, dimAMm: Double, dimBMm: Double, lengthMm: Double, density: Double): JewelerCalcResult? {
        if (dimAMm <= 0 || lengthMm <= 0 || density <= 0) return null
        val b = if (profile in setOf("Round", "Square")) dimAMm else dimBMm
        if (b <= 0) return null
        val areaMm2 = when (profile) {
            "Round" -> PI * dimAMm * dimAMm / 4.0
            "Square" -> dimAMm * dimAMm
            "Rectangular" -> dimAMm * b
            "Half-Round" -> PI * dimAMm * b / 4.0
            "Oval" -> PI * dimAMm * b / 4.0
            else -> PI * dimAMm * dimAMm / 4.0
        }
        val volMm3 = areaMm2 * lengthMm
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "mf_wire_weight",
            title = "Wire Weight Calculator",
            classification = "Exact Geometric Formula",
            primaryHeadline = "${fmt(grams, 3)} g (${fmt(grams / (lengthMm / 100.0), 3)} g per 10 cm)",
            metrics = listOf(
                "Wire Weight" to "${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 3)} dwt)",
                "Cross-Section Area ($profile)" to "${fmt(areaMm2, 3)} mm²",
                "Length" to "${fmt(lengthMm, 1)} mm (${fmt(lengthMm / MM_PER_INCH, 2)} in)",
                "Metal Volume" to "${fmt(volMm3 / 1000.0, 4)} cm³",
            ),
            formulaUsed = "W = Area × Length × ρ / 1000",
            assumptions = listOf("Uniform solid $profile wire at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Drawn wire tolerances typically ±0.02 mm."),
            sourceRef = "Exact Solid Geometry · Handy & Harman (1914)",
            diagramType = CalcDiagramType.WireCrossSection,
            diagramParamA = dimAMm,
            diagramParamB = b,
            diagramLabel = "$profile Wire ${fmt(dimAMm, 2)} mm",
        )
    }

    // #45 Wire Gauge Converter (Exact ASTM B258 AWG & BSI SWG)
    fun calcWireGauge(dataset: PreciousMetalsDataset, inputValue: Double, inputMode: String): JewelerCalcResult? {
        if (inputValue < 0) return null
        val mm: Double
        val nearestAwg: WireGaugeEntry
        val nearestSwg: WireGaugeEntry
        when (inputMode) {
            "AWG" -> {
                val g = inputValue.roundToInt().coerceIn(0, 36)
                mm = 0.127 * 92.0.pow((36 - g) / 39.0)
                nearestAwg = dataset.wireGauges.minByOrNull { abs(it.gauge - g) } ?: WireGaugeEntry(g, mm, mm)
                nearestSwg = dataset.wireGauges.minByOrNull { abs(it.swgMm - mm) } ?: nearestAwg
            }
            "SWG" -> {
                val g = inputValue.roundToInt().coerceIn(0, 36)
                nearestSwg = dataset.wireGauges.minByOrNull { abs(it.gauge - g) } ?: return null
                mm = nearestSwg.swgMm
                nearestAwg = dataset.wireGauges.minByOrNull { abs(it.awgMm - mm) } ?: nearestSwg
            }
            "in" -> {
                if (inputValue <= 0) return null
                mm = inputValue * MM_PER_INCH
                nearestAwg = dataset.wireGauges.minByOrNull { abs(it.awgMm - mm) } ?: return null
                nearestSwg = dataset.wireGauges.minByOrNull { abs(it.swgMm - mm) } ?: return null
            }
            else -> { // mm
                if (inputValue <= 0) return null
                mm = inputValue
                nearestAwg = dataset.wireGauges.minByOrNull { abs(it.awgMm - mm) } ?: return null
                nearestSwg = dataset.wireGauges.minByOrNull { abs(it.swgMm - mm) } ?: return null
            }
        }
        return JewelerCalcResult(
            calcId = "mf_wire_gauge",
            title = "Wire Gauge Converter",
            classification = "Exact ASTM B258 (AWG) & BSI (SWG)",
            primaryHeadline = "${fmt(mm, 3)} mm · Nearest ${nearestAwg.gauge} AWG / ${nearestSwg.gauge} SWG",
            metrics = listOf(
                "Millimeters" to "${fmt(mm, 3)} mm",
                "Inches" to "${fmt(mm / MM_PER_INCH, 4)} in",
                "Nearest American Wire Gauge (AWG / B&S)" to "${nearestAwg.gauge} AWG (${fmt(nearestAwg.awgMm, 3)} mm)",
                "Nearest British Standard Wire Gauge (SWG)" to "${nearestSwg.gauge} SWG (${fmt(nearestSwg.swgMm, 3)} mm)",
                "Round Cross-Section Area" to "${fmt(PI * mm * mm / 4.0, 4)} mm²",
            ),
            formulaUsed = "AWG: d = 0.127 × 92^((36 − n) / 39) mm; SWG: BSI table",
            assumptions = listOf("Input mode: $inputMode."),
            limitations = listOf("Jewelry sheet/wire suppliers in North America use B&S/AWG; UK workshops historically use SWG."),
            sourceRef = "ASTM B258 · British Standard Wire Gauge",
        )
    }

    // #46 Sheet Metal Weight Calculator
    fun calcSheetWeight(lengthMm: Double, widthMm: Double, thickMm: Double, density: Double): JewelerCalcResult? {
        if (lengthMm <= 0 || widthMm <= 0 || thickMm <= 0 || density <= 0) return null
        val volMm3 = lengthMm * widthMm * thickMm
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "mf_sheet_weight",
            title = "Sheet Metal Weight Calculator",
            classification = "Exact Geometric Formula",
            primaryHeadline = "${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)",
            metrics = listOf(
                "Sheet Weight" to "${fmt(grams, 3)} g (${fmt(grams / TROY_OZ_GRAMS, 4)} ozt)",
                "Area (one side)" to "${fmt(lengthMm * widthMm / 100.0, 2)} cm²",
                "Volume" to "${fmt(volMm3 / 1000.0, 4)} cm³",
            ),
            formulaUsed = "W = L × W × T × ρ / 1000",
            assumptions = listOf("Uniform flat rolled sheet at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Rolled sheet thickness tolerances are typically ±0.01–0.03 mm."),
            sourceRef = "Exact Rectangular Volume",
        )
    }

    // #47 Metal Tube Weight Calculator
    fun calcTubeWeight(outerDiamMm: Double, wallThickMm: Double, lengthMm: Double, density: Double): JewelerCalcResult? {
        if (outerDiamMm <= 0 || wallThickMm <= 0 || wallThickMm * 2.0 >= outerDiamMm || lengthMm <= 0 || density <= 0) return null
        val innerDiamMm = outerDiamMm - 2.0 * wallThickMm
        val areaMm2 = (PI / 4.0) * (outerDiamMm * outerDiamMm - innerDiamMm * innerDiamMm)
        val volMm3 = areaMm2 * lengthMm
        val grams = (volMm3 / 1000.0) * density
        return JewelerCalcResult(
            calcId = "mf_tube_weight",
            title = "Metal Tube Weight Calculator",
            classification = "Exact Hollow-Cylinder Formula",
            primaryHeadline = "${fmt(grams, 3)} g (ID ${fmt(innerDiamMm, 2)} mm)",
            metrics = listOf(
                "Tube Weight" to "${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 3)} dwt)",
                "Inner Diameter (ID)" to "${fmt(innerDiamMm, 2)} mm",
                "Annular Wall Area" to "${fmt(areaMm2, 3)} mm²",
                "Metal Volume" to "${fmt(volMm3 / 1000.0, 4)} cm³",
            ),
            formulaUsed = "W = (π/4) × (OD² − (OD − 2·t)²) × L × ρ / 1000",
            assumptions = listOf("Seamless uniform cylindrical tubing at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Seamless vs. seamed hinge tubing tolerances vary slightly."),
            sourceRef = "Hollow Cylinder Geometry",
            diagramType = CalcDiagramType.BangleProfile,
            diagramParamA = outerDiamMm,
            diagramParamB = outerDiamMm,
            diagramParamC = wallThickMm,
            diagramLabel = "Tube OD ${fmt(outerDiamMm, 1)} · Wall ${fmt(wallThickMm, 2)} mm",
        )
    }

    // #48 Wax-to-Metal Calculator
    fun calcWaxToMetal(waxGrams: Double, waxDensity: Double, metalDensity: Double, buttonGrams: Double): JewelerCalcResult? {
        if (waxGrams <= 0 || waxDensity !in 0.7..1.4 || metalDensity <= 0 || buttonGrams < 0) return null
        val ratio = metalDensity / waxDensity
        val castingOnlyG = waxGrams * ratio
        val totalChargeG = castingOnlyG + buttonGrams
        return JewelerCalcResult(
            calcId = "mf_wax_to_metal",
            title = "Wax-to-Metal Calculator",
            classification = "Exact Density Ratio + User Button",
            primaryHeadline = "${fmt(totalChargeG, 2)} g Total Charge (${fmt(castingOnlyG, 2)} g castings)",
            metrics = listOf(
                "Casting + Sprue Metal Needed" to "${fmt(castingOnlyG, 2)} g (ratio ×${fmt(ratio, 2)})",
                "Casting Button Reserve (user-defined)" to "+${fmt(buttonGrams, 2)} g",
                "Total Crucible Metal Charge" to "${fmt(totalChargeG, 2)} g (${fmt(totalChargeG / DWT_GRAMS, 2)} dwt)",
                "Wax / Resin Volume" to "${fmt(waxGrams / waxDensity, 3)} cm³",
            ),
            formulaUsed = "TotalCharge = Wax_g × (ρ_metal / ρ_wax) + Button_g",
            assumptions = listOf("Editable wax/castable-resin density = ${fmt(waxDensity, 2)} g/cm³ (carving wax ~0.95–0.98; 3D castable resin ~1.05–1.18)."),
            limitations = listOf("Weigh sprued wax tree together or add sprue weight separately; button size depends on flask/centrifugal vs. vacuum casting setup."),
            sourceRef = "Handbook of Investment Casting · PGI Casting Tech",
        )
    }

    // #49 Casting Shrinkage Calculator (User-defined linear % ONLY — zero universal assumptions!)
    fun calcCastingShrinkage(finishedDimMm: Double, userLinearShrinkPct: Double): JewelerCalcResult? {
        if (finishedDimMm <= 0 || userLinearShrinkPct !in 0.0..15.0) return null
        val s = userLinearShrinkPct / 100.0
        val cadDimMm = finishedDimMm / (1.0 - s)
        val volShrinkPct = (1.0 - (1.0 - s).pow(3)) * 100.0
        return JewelerCalcResult(
            calcId = "mf_casting_shrink",
            title = "Casting Shrinkage Calculator",
            classification = "User-Defined Linear Scaling (Zero Hardcoded %)",
            primaryHeadline = "Scale CAD / Wax to ${fmt(cadDimMm, 3)} mm (+${fmt((cadDimMm / finishedDimMm - 1.0) * 100.0, 2)}%)",
            metrics = listOf(
                "Target Finished Dimension" to "${fmt(finishedDimMm, 3)} mm",
                "Required Pre-Shrinkage CAD / Master" to "${fmt(cadDimMm, 3)} mm",
                "Applied Linear Shrinkage (user-defined)" to "${fmt(userLinearShrinkPct, 2)} %",
                "Equivalent Volumetric Shrinkage" to "${fmt(volShrinkPct, 2)} %",
            ),
            formulaUsed = "D_master = D_finished / (1 − s); Volumetric = 1 − (1 − s)³",
            assumptions = listOf("Isotropic linear shrinkage using user's measured shop factor (${fmt(userLinearShrinkPct, 2)}%)."),
            limitations = listOf("No universal casting shrinkage exists — wax injection, rubber mold, 3D resin curing, investment expansion, and alloy solidification vary by workshop. Calibrate with test bars."),
            sourceRef = "Investment Casting Process Engineering",
        )
    }

    // #50 Casting Yield Calculator
    fun calcCastingYield(totalChargeG: Double, finishedCastingsG: Double, sprueButtonG: Double): JewelerCalcResult? {
        if (totalChargeG <= 0 || finishedCastingsG < 0 || sprueButtonG < 0 || finishedCastingsG + sprueButtonG > totalChargeG + 1e-6) return null
        val yieldPct = (finishedCastingsG / totalChargeG) * 100.0
        val spruePct = (sprueButtonG / totalChargeG) * 100.0
        val lossG = max(0.0, totalChargeG - finishedCastingsG - sprueButtonG)
        val lossPct = (lossG / totalChargeG) * 100.0
        return JewelerCalcResult(
            calcId = "mf_casting_yield",
            title = "Casting Yield Calculator",
            classification = "Exact Workshop Mass Balance",
            primaryHeadline = "${fmt(yieldPct, 1)}% Net Yield · ${fmt(lossG, 2)} g Unrecovered (${fmt(lossPct, 2)}%)",
            metrics = listOf(
                "Finished Castings Yield" to "${fmt(finishedCastingsG, 2)} g (${fmt(yieldPct, 1)}%)",
                "Recoverable Sprues & Button" to "${fmt(sprueButtonG, 2)} g (${fmt(spruePct, 1)}%)",
                "Process / Polishing / Grinding Loss" to "${fmt(lossG, 2)} g (${fmt(lossPct, 2)}%)",
            ),
            formulaUsed = "Yield% = Castings / TotalCharge × 100; Loss = TotalCharge − Castings − RecoverableSprue",
            assumptions = listOf("Based on actual measured crucible charge, finished pieces, and weighed sprues/button."),
            limitations = listOf("Bench filings and polishing sweeps are partially recoverable via periodic refining."),
            sourceRef = "Jewelry Manufacturing Mass Balance",
        )
    }

    // #51 Metal Volume Calculator (Forward & Reverse)
    fun calcMetalVolume(inputValue: Double, density: Double, solveForVolume: Boolean): JewelerCalcResult? {
        if (inputValue <= 0 || density <= 0) return null
        val volCm3 = if (solveForVolume) inputValue / density else inputValue
        val massG = if (solveForVolume) inputValue else inputValue * density
        return JewelerCalcResult(
            calcId = "mf_metal_volume",
            title = "Metal Volume Calculator",
            classification = "Exact Physical Relation (m = ρ·V)",
            primaryHeadline = if (solveForVolume) "${fmt(volCm3, 4)} cm³ (${fmt(volCm3 * 1000.0, 1)} mm³)" else "${fmt(massG, 3)} g (${fmt(massG / DWT_GRAMS, 2)} dwt)",
            metrics = listOf(
                "Metal Mass" to "${fmt(massG, 3)} g",
                "Volume (cm³ / mL)" to "${fmt(volCm3, 4)} cm³",
                "Volume (mm³ — CAD output)" to "${fmt(volCm3 * 1000.0, 1)} mm³",
                "Density Used" to "${fmt(density, 2)} g/cm³",
            ),
            formulaUsed = "V_cm3 = Mass_g / ρ; Mass_g = V_cm3 × ρ",
            assumptions = listOf("Solid non-porous metal at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("CAD mm³ volumes assume finished geometry prior to hand-polishing loss (~2–5%)."),
            sourceRef = "Exact Density Relation",
        )
    }

    // #52 Jump Ring Calculator
    fun calcJumpRing(mandrelIdMm: Double, wireDiamMm: Double, ringCount: Int, density: Double): JewelerCalcResult? {
        if (mandrelIdMm <= 0.5 || wireDiamMm <= 0.2 || ringCount !in 1..100_000 || density <= 0) return null
        val aspectRatio = mandrelIdMm / wireDiamMm
        val outerDiamMm = mandrelIdMm + 2.0 * wireDiamMm
        val wirePerRingMm = PI * (mandrelIdMm + wireDiamMm)
        val totalWireMm = wirePerRingMm * ringCount
        val areaMm2 = PI * wireDiamMm * wireDiamMm / 4.0
        val totalGrams = (areaMm2 * totalWireMm / 1000.0) * density
        return JewelerCalcResult(
            calcId = "mf_jump_ring",
            title = "Jump Ring Calculator",
            classification = "Exact Mandrel & Aspect Ratio",
            primaryHeadline = "AR ${fmt(aspectRatio, 2)} · ${fmt(totalWireMm / 10.0, 1)} cm wire · ${fmt(totalGrams, 2)} g",
            metrics = listOf(
                "Aspect Ratio (AR = ID / Wire Ø)" to fmt(aspectRatio, 2),
                "Outer Ring Diameter (OD)" to "${fmt(outerDiamMm, 2)} mm",
                "Wire per Single Ring (Neutral Axis)" to "${fmt(wirePerRingMm, 2)} mm",
                "Total Wire Needed ($ringCount rings)" to "${fmt(totalWireMm, 1)} mm (${fmt(totalWireMm / 10.0, 1)} cm)",
                "Estimated Metal Weight" to "${fmt(totalGrams, 3)} g (${fmt(totalGrams / ringCount, 4)} g/ring)",
            ),
            formulaUsed = "AR = ID / d; WirePerRing = π × (ID + d); Weight = N × WirePerRing × (πd²/4) × ρ / 1000",
            assumptions = listOf("Zero saw-kerf loss and zero springback; real wire coils spring open slightly (~3–8% depending on temper)."),
            limitations = listOf("Add ~5–10% extra wire length for coil end waste and saw-blade kerf."),
            sourceRef = "McCreight — The Complete Metalsmith · Chainmaille AR Standard",
        )
    }

    // #53 Material Cost Calculator
    fun calcMaterialCost(metalGrams: Double, metalPricePerG: Double, lossPct: Double, gemCost: Double, findingsCost: Double, laborHours: Double, laborRate: Double, overhead: Double, currency: String = "USD"): JewelerCalcResult? {
        if (metalGrams < 0 || metalPricePerG < 0 || lossPct !in 0.0..50.0 || gemCost < 0 || findingsCost < 0 || laborHours < 0 || laborRate < 0 || overhead < 0) return null
        val metalCost = metalGrams * metalPricePerG * (1.0 + lossPct / 100.0)
        val laborCost = laborHours * laborRate
        val totalCost = metalCost + gemCost + findingsCost + laborCost + overhead
        return JewelerCalcResult(
            calcId = "mf_material_cost",
            title = "Material Cost Calculator",
            classification = "Workshop Cost Accounting",
            primaryHeadline = "$currency ${fmt(totalCost, 2)} Total Production Cost",
            metrics = listOf(
                "Precious Metal (incl. +${fmt(lossPct, 1)}% loss)" to "$currency ${fmt(metalCost, 2)}",
                "Gemstones & Melee" to "$currency ${fmt(gemCost, 2)}",
                "Findings / Chain / Setting Parts" to "$currency ${fmt(findingsCost, 2)}",
                "Bench Labor (${fmt(laborHours, 1)} h × $currency ${fmt(laborRate, 2)})" to "$currency ${fmt(laborCost, 2)}",
                "Overhead / Assay / Packaging" to "$currency ${fmt(overhead, 2)}",
                "Total Landed Cost" to "$currency ${fmt(totalCost, 2)}",
            ),
            formulaUsed = "Cost = Metal×(1+Loss%) + Gems + Findings + (Hours×Rate) + Overhead",
            assumptions = listOf("User-entered shop loss factor (${fmt(lossPct, 1)}%) and rates."),
            limitations = listOf("Tracks direct production cost; use Jewelry Pricing Calculator for wholesale/retail margin vs. markup."),
            sourceRef = "Standard Jewelry Workshop Costing",
        )
    }

    // #54 Jewelry Pricing Calculator (Explicit Markup vs. Gross Margin separation!)
    fun calcJewelryPricing(unitCost: Double, wholesaleMultiplier: Double, retailMultiplier: Double, currency: String = "USD"): JewelerCalcResult? {
        if (unitCost <= 0 || wholesaleMultiplier < 1.0 || retailMultiplier < 1.0) return null
        val wholesale = unitCost * wholesaleMultiplier
        val retail = wholesale * retailMultiplier
        val wsMarkupPct = ((wholesale - unitCost) / unitCost) * 100.0
        val wsMarginPct = ((wholesale - unitCost) / wholesale) * 100.0
        val totalMarkupPct = ((retail - unitCost) / unitCost) * 100.0
        val retailMarginPct = ((retail - wholesale) / retail) * 100.0
        val directMarginPct = ((retail - unitCost) / retail) * 100.0
        return JewelerCalcResult(
            calcId = "mf_jewelry_pricing",
            title = "Jewelry Pricing Calculator",
            classification = "Exact Financial — Markup ≠ Gross Margin",
            primaryHeadline = "Wholesale $currency ${fmt(wholesale, 2)} · Retail $currency ${fmt(retail, 2)}",
            metrics = listOf(
                "Wholesale Price (×${fmt(wholesaleMultiplier, 2)})" to "$currency ${fmt(wholesale, 2)} (Markup ${fmt(wsMarkupPct, 1)}% · Gross Margin ${fmt(wsMarginPct, 1)}%)",
                "Retail Price (×${fmt(retailMultiplier, 2)} over WS)" to "$currency ${fmt(retail, 2)} (Retailer Gross Margin ${fmt(retailMarginPct, 1)}%)",
                "Direct-to-Consumer vs. Cost" to "Markup ${fmt(totalMarkupPct, 1)}% · Gross Margin ${fmt(directMarginPct, 1)}%",
                "Key Distinction" to "100% Markup (×2.0) = 50.0% Gross Margin; never confuse Markup% with Margin%.",
            ),
            formulaUsed = "Markup% = (Price − Cost)/Cost × 100; GrossMargin% = (Price − Cost)/Price × 100",
            assumptions = listOf("Cost = $currency ${fmt(unitCost, 2)}; Wholesale ×${fmt(wholesaleMultiplier, 2)}; Retail ×${fmt(retailMultiplier, 2)}."),
            limitations = listOf("Excludes VAT/sales taxes, payment processing fees, and discounting."),
            sourceRef = "Standard Retail & Wholesale Accounting Definitions",
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PART 7: PLATING & SURFACE TREATMENT CALCULATORS (#55 – #60)
    // ═══════════════════════════════════════════════════════════════════════

    // #55 Coating Thickness Converter
    fun calcCoatingThickness(value: Double, fromUnit: String): JewelerCalcResult? {
        if (value <= 0) return null
        val um = when (fromUnit) {
            "µm" -> value
            "nm" -> value / 1000.0
            "mm" -> value * 1000.0
            "µin" -> value / 39.37007874
            else -> return null
        }
        val ftcNote = when {
            um < 0.175 -> "Below 0.175 µm (7 µin): Flash / Gold Wash tier under US FTC."
            um < 0.5 -> "0.175–0.5 µm: Light Electroplate (typical decorative rhodium topcoat)."
            um < 2.5 -> "0.5–2.5 µm: Standard Jewelry Electroplate."
            else -> "≥2.5 µm (≈100 µin): Meets US FTC minimum thickness for Heavy Gold Electroplate / Vermeil (if ≥10K over sterling)."
        }
        return JewelerCalcResult(
            calcId = "pl_thickness_conv",
            title = "Coating Thickness Converter",
            classification = "Exact Unit Conversion",
            primaryHeadline = "${fmt(um, 3)} µm = ${fmt(um * 39.37007874, 2)} µin",
            metrics = listOf(
                "Microns (µm)" to fmt(um, 4),
                "Nanometers (nm)" to fmt(um * 1000.0, 1),
                "Millimeters (mm)" to fmt(um / 1000.0, 6),
                "Microinches (µin / millionths of an inch)" to fmt(um * 39.37007874, 2),
                "Regulatory Context (US FTC)" to ftcNote,
            ),
            formulaUsed = "1 µm = 1,000 nm = 0.001 mm = 39.3700787 µin",
            assumptions = listOf("Exact SI / international inch definition (1 in = 25.4 mm)."),
            limitations = listOf("Minimum legal plating thicknesses vary by country (e.g., France Plaqué Or ≥3 µm for jewelry / ≥5 µm for watches)."),
            sourceRef = "US FTC 16 CFR Part 23 · ISO 27874",
            diagramType = CalcDiagramType.PlatingFilm,
            diagramParamA = um,
            diagramLabel = "${fmt(um, 2)} µm Coating Layer",
        )
    }

    // #56 Plating Metal Quantity Estimator
    fun calcPlatingQuantity(areaCm2: Double, thicknessUm: Double, density: Double): JewelerCalcResult? {
        if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0) return null
        val volCm3 = areaCm2 * (thicknessUm * 1e-4)
        val massG = volCm3 * density
        val massMg = massG * 1000.0
        return JewelerCalcResult(
            calcId = "pl_metal_qty",
            title = "Plating Metal Quantity Estimator",
            classification = "Exact Uniform-Film Geometry (Theoretical)",
            primaryHeadline = "${fmt(massMg, 2)} mg (${fmt(massG, 5)} g)",
            metrics = listOf(
                "Theoretical Deposited Metal Mass" to "${fmt(massMg, 3)} mg (${fmt(massG, 5)} g)",
                "Deposited Film Volume" to "${fmt(volCm3 * 1000.0, 4)} mm³",
                "Coverage Rate" to "${fmt((thicknessUm * 1e-4) * density * 1000.0, 3)} mg/cm²",
            ),
            formulaUsed = "Mass_g = Area_cm² × (Thickness_µm × 10⁻⁴ cm/µm) × ρ",
            assumptions = listOf("Uniform pore-free deposit of ${fmt(thicknessUm, 2)} µm over ${fmt(areaCm2, 2)} cm² at ρ = ${fmt(density, 2)} g/cm³."),
            limitations = listOf("Actual industrial consumption is higher due to edge-buildup (high current density corners), rack plating, and bath drag-out."),
            sourceRef = "Uniform Film Geometry · Electroplating Fundamentals",
            diagramType = CalcDiagramType.PlatingFilm,
            diagramParamA = thicknessUm,
            diagramLabel = "${fmt(massMg, 1)} mg @ ${fmt(thicknessUm, 2)} µm",
        )
    }

    // #57 Surface Area Estimator
    fun calcSurfaceArea(shape: String, dimA: Double, dimB: Double, dimC: Double, complexityFactor: Double = 1.0): JewelerCalcResult? {
        if (dimA <= 0 || complexityFactor !in 0.5..3.0) return null
        val baseMm2 = when (shape) {
            "Ring Band (ID, W, T)" -> {
                if (dimB <= 0 || dimC <= 0) return null
                // Outer + inner + 2 side edges
                val meanCirc = PI * (dimA + dimC)
                meanCirc * 2.0 * (dimB + dimC)
            }
            "Flat Sheet (L, W, T)" -> {
                if (dimB <= 0 || dimC < 0) return null
                2.0 * (dimA * dimB + dimA * dimC + dimB * dimC)
            }
            "Wire / Chain (Ø, Length)" -> {
                if (dimB <= 0) return null
                PI * dimA * dimB
            }
            else -> { // Sphere / Bead (Ø)
                PI * dimA * dimA
            }
        }
        val adjMm2 = baseMm2 * complexityFactor
        val cm2 = adjMm2 / 100.0
        val dm2 = cm2 / 100.0
        return JewelerCalcResult(
            calcId = "pl_surface_area",
            title = "Surface Area Estimator",
            classification = "Geometric Surface Estimate",
            primaryHeadline = "${fmt(cm2, 2)} cm² (${fmt(dm2, 4)} dm²)",
            metrics = listOf(
                "Estimated Surface Area (cm²)" to "${fmt(cm2, 2)} cm²",
                "Electroplating Area (dm²)" to "${fmt(dm2, 4)} dm² (1 dm² = 100 cm²)",
                "Surface Area (mm²)" to "${fmt(adjMm2, 1)} mm²",
                "Applied Complexity Factor" to "×${fmt(complexityFactor, 2)}",
            ),
            formulaUsed = "Geometric surface area × user complexity factor (1 dm² = 100 cm² = 10,000 mm²)",
            assumptions = listOf("Shape: $shape with user-defined filigree/setting complexity factor ×${fmt(complexityFactor, 2)}."),
            limitations = listOf("Intricate pavé galleries, chains, and openwork filigree have significantly larger true surface areas than smooth geometric solids."),
            sourceRef = "Surface Geometry for Electroplating",
        )
    }

    // #58 Theoretical Plating Material Cost Calculator
    fun calcPlatingMaterialCost(areaCm2: Double, thicknessUm: Double, density: Double, metalPricePerG: Double, dragoutPct: Double, currency: String = "USD"): JewelerCalcResult? {
        if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0 || metalPricePerG < 0 || dragoutPct !in 0.0..100.0) return null
        val filmMassG = areaCm2 * (thicknessUm * 1e-4) * density
        val totalMetalUsedG = filmMassG * (1.0 + dragoutPct / 100.0)
        val cost = totalMetalUsedG * metalPricePerG
        return JewelerCalcResult(
            calcId = "pl_material_cost",
            title = "Theoretical Plating Material Cost Calculator",
            classification = "Theoretical Material Cost Only",
            primaryHeadline = "$currency ${fmt(cost, 3)} (${fmt(totalMetalUsedG * 1000.0, 2)} mg metal)",
            metrics = listOf(
                "Theoretical Deposited Mass" to "${fmt(filmMassG * 1000.0, 3)} mg",
                "Allowance for Drag-Out / Rack (+${fmt(dragoutPct, 0)}%)" to "${fmt(totalMetalUsedG * 1000.0, 3)} mg total",
                "Theoretical Metal Cost" to "$currency ${fmt(cost, 3)}",
            ),
            formulaUsed = "Cost = Area_cm² × Thickness_µm × 10⁻⁴ × ρ × (1 + DragOut%) × PricePerGram",
            assumptions = listOf("Uses user metal salt/bullion cost ($currency ${fmt(metalPricePerG, 2)}/g) and drag-out loss (${fmt(dragoutPct, 0)}%)."),
            limitations = listOf("Excludes bath replenishment chemistry, electricity, surface prep, ultrasonic cleaning, waste treatment, and bench labor. Commercial rhodium salts cost substantially more per gram of Rh than spot metal."),
            sourceRef = "Electroplating Material Accounting",
        )
    }

    // #59 Electroplating Current Density Calculator (Forward & Reverse)
    fun calcCurrentDensity(areaCm2: Double, currentOrJ: Double, solveForDensity: Boolean): JewelerCalcResult? {
        if (areaCm2 <= 0 || currentOrJ <= 0) return null
        val areaDm2 = areaCm2 / 100.0
        val currentA = if (solveForDensity) currentOrJ else currentOrJ * areaDm2
        val densityAdm2 = if (solveForDensity) currentOrJ / areaDm2 else currentOrJ
        val densityAsf = densityAdm2 * 9.290304 // Amps per square foot
        return JewelerCalcResult(
            calcId = "pl_current_density",
            title = "Electroplating Current Density Calculator",
            classification = "Exact Electrical Relation",
            primaryHeadline = if (solveForDensity) "${fmt(densityAdm2, 2)} A/dm² (${fmt(densityAsf, 1)} ASF)" else "Set Rectifier to ${fmt(currentA, 3)} A",
            metrics = listOf(
                "Current Density (A/dm²)" to "${fmt(densityAdm2, 3)} A/dm²",
                "Current Density (A/ft² · ASF)" to "${fmt(densityAsf, 2)} ASF",
                "Total DC Current (I)" to "${fmt(currentA, 3)} A",
                "Immersed Cathode Area" to "${fmt(areaCm2, 2)} cm² (${fmt(areaDm2, 4)} dm²)",
            ),
            formulaUsed = "J (A/dm²) = I (A) / Area (dm²); 1 dm² = 100 cm²; 1 A/dm² = 9.2903 ASF",
            assumptions = listOf("Uniform current distribution across immersed piece."),
            limitations = listOf("Always follow the specific commercial plating solution manufacturer's datasheet for safe voltage/current density range. MineralAtlas does not supply chemical bath recipes."),
            sourceRef = "Electrochemical Engineering Standard",
        )
    }

    // #60 Theoretical Electroplating Deposition Time Calculator (Faraday's Law)
    fun calcDepositionTime(areaCm2: Double, thicknessUm: Double, density: Double, molarMass: Double, valence: Int, currentA: Double, efficiencyPct: Double): JewelerCalcResult? {
        if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0 || molarMass <= 0 || valence !in 1..6 || currentA <= 0 || efficiencyPct !in 1.0..100.0) return null
        val massG = areaCm2 * (thicknessUm * 1e-4) * density
        val eta = efficiencyPct / 100.0
        val seconds = (massG * valence * FARADAY_C_PER_MOL) / (molarMass * currentA * eta)
        val minutes = seconds / 60.0
        val eceMgPerC = (molarMass / (valence * FARADAY_C_PER_MOL)) * 1000.0
        return JewelerCalcResult(
            calcId = "pl_deposition_time",
            title = "Theoretical Electroplating Deposition Time",
            classification = "Faraday's Law of Electrolysis (Theoretical)",
            primaryHeadline = "${fmt(minutes, 2)} min (${fmt(seconds, 1)} s)",
            metrics = listOf(
                "Theoretical Deposition Time" to "${fmt(seconds, 1)} seconds (${fmt(minutes, 2)} minutes)",
                "Target Deposited Metal Mass" to "${fmt(massG * 1000.0, 3)} mg",
                "Electrochemical Equivalent (ECE)" to "${fmt(eceMgPerC, 4)} mg/C (M=${fmt(molarMass, 2)}, n=$valence)",
                "Cathode Current Efficiency (η)" to "${fmt(efficiencyPct, 1)}% at ${fmt(currentA, 3)} A",
            ),
            formulaUsed = "t = (m × n × F) / (M × I × η); F = 96,485.33212 C/mol",
            assumptions = listOf("Uniform current density, constant cathode efficiency (${fmt(efficiencyPct, 1)}%), valence n=$valence."),
            limitations = listOf("THEORETICAL CALCULATION ONLY — actual industrial plating time depends on bath temperature, agitation, metal concentration, throwing power, and piece geometry. Follow manufacturer datasheets; zero hazardous bath recipes are provided."),
            sourceRef = "Faraday's Law · NIST CODATA F = 96,485.33212 C/mol · IUPAC",
            diagramType = CalcDiagramType.PlatingFilm,
            diagramParamA = thicknessUm,
            diagramLabel = "${fmt(thicknessUm, 2)} µm in ~${fmt(minutes, 1)} min",
        )
    }

    fun filterAlloys(dataset: PreciousMetalsDataset, query: String, family: String? = null): List<AlloyProfile> {
        val norm = normalize(query)
        return dataset.alloys.filter { a ->
            (family == null || family == "All" || a.family.equals(family, ignoreCase = true)) &&
                (norm.isBlank() || normalize("${a.name} ${a.family} ${a.composition} ${a.properties} ${a.testing} ${a.fineness.toInt()} ${a.karat.toInt()}k").contains(norm))
        }
    }
}
