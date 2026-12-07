package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Comprehensive Gemstone Encyclopedia &
 * Multi-Gemstone Diagnostic Comparison Engine (MineralAtlas v0.7.6).
 */

internal data class EncyclopediaSource(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
)

internal data class GemstoneComparisonPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val gemIds: List<String>,
)

internal data class GemstoneProfile(
    val id: String,
    val name: String,
    val species: String,
    val group: String,
    val formula: String,
    val crystalSystem: String,
    val opticCharacter: String,
    val riMin: Double,
    val riMax: Double,
    val dr: String,
    val sgMin: Double,
    val sgMax: Double,
    val mohsMin: Double,
    val mohsMax: Double,
    val cleavage: String,
    val fracture: String,
    val toughness: String,
    val dispersion: String,
    val luster: String,
    val colors: List<String>,
    val chromophore: String,
    val pleochroism: String,
    val uvSummary: String,
    val spectrumSummary: String,
    val inclusions: String,
    val localities: List<String>,
    val treatments: List<String>,
    val lookalikes: List<String>,
    val separationKeys: String,
    val clarityType: String,
    val wearability: String,
    val ultrasonic: String,
    val steam: String,
    val thermalChemical: String,
    val careNotes: String,
    val tradeTermLink: String = "",
    val knowledgeMapLink: String = "",
    val fieldChecklist: List<String> = emptyList(),
    val sourceIds: List<String> = emptyList(),
) {
    val riDisplay: String
        get() = if (abs(riMax - riMin) < 0.0005) {
            String.format(Locale.US, "%.3f", riMin) + if (riMin >= 1.81) " (OTL)" else ""
        } else {
            String.format(Locale.US, "%.3f–%.3f", riMin, riMax) + if (riMax >= 1.81) " (OTL)" else ""
        }

    val sgDisplay: String
        get() = if (abs(sgMax - sgMin) < 0.005) {
            String.format(Locale.US, "%.2f", sgMin)
        } else {
            String.format(Locale.US, "%.2f–%.2f", sgMin, sgMax)
        }

    val mohsDisplay: String
        get() = if (abs(mohsMax - mohsMin) < 0.05) {
            formatMohs(mohsMin)
        } else {
            "${formatMohs(mohsMin)}–${formatMohs(mohsMax)}"
        }

    val isUltrasonicForbidden: Boolean
        get() = ultrasonic.startsWith("NEVER", ignoreCase = true)

    val isSteamForbidden: Boolean
        get() = steam.startsWith("NEVER", ignoreCase = true)

    val durabilityTier: String
        get() = when {
            wearability.startsWith("Excellent", ignoreCase = true) -> "Excellent"
            wearability.startsWith("Very Good", ignoreCase = true) -> "Very Good"
            wearability.startsWith("Good", ignoreCase = true) -> "Good"
            wearability.startsWith("Fair", ignoreCase = true) -> "Fair"
            else -> "Delicate / Collector"
        }

    private fun formatMohs(v: Double): String =
        if (abs(v - v.toInt()) < 0.05) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
}

internal data class GemstoneEncyclopediaDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<EncyclopediaSource>,
    val comparisonPresets: List<GemstoneComparisonPreset>,
    val gemstones: List<GemstoneProfile>,
) {
    val gemsById: Map<String, GemstoneProfile> = gemstones.associateBy { it.id }
    val sourcesById: Map<String, EncyclopediaSource> = sources.associateBy { it.id }

    fun findGem(query: String): GemstoneProfile? {
        val norm = GemstoneEncyclopediaEngine.normalize(query)
        if (norm.isBlank()) return null
        return gemstones.firstOrNull { GemstoneEncyclopediaEngine.normalize(it.id) == norm }
            ?: gemstones.firstOrNull { GemstoneEncyclopediaEngine.normalize(it.name) == norm }
            ?: gemstones.firstOrNull { GemstoneEncyclopediaEngine.normalize(it.name).startsWith(norm) }
            ?: gemstones.firstOrNull { GemstoneEncyclopediaEngine.normalize(it.name).contains(norm) }
    }
}

internal data class DiagnosticSeparatorReport(
    val gems: List<GemstoneProfile>,
    val riSeparationNote: String,
    val sgSeparationNote: String,
    val opticSeparationNote: String,
    val durabilityNote: String,
    val topDiagnosticActions: List<String>,
)

internal object GemstoneEncyclopediaEngine {

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun filterGemstones(
        dataset: GemstoneEncyclopediaDataset,
        query: String = "",
        groupFilter: String = "All",
        colorFilter: String = "All",
        opticFilter: String = "All",
        durabilityFilter: String = "All",
        minMohs: Double? = null,
        targetRi: Double? = null,
        riTolerance: Double = 0.025,
        targetSg: Double? = null,
        sgTolerance: Double = 0.12,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
    ): List<GemstoneProfile> {
        val normQ = normalize(query)
        val tokens = normQ.split(' ').filter { it.isNotBlank() }

        return dataset.gemstones.filter { g ->
            if (favoritesOnly && g.id !in favoriteIds) return@filter false
            if (groupFilter != "All" && !g.group.equals(groupFilter, ignoreCase = true)) return@filter false
            if (colorFilter != "All" && g.colors.none { it.contains(colorFilter, ignoreCase = true) }) return@filter false
            if (opticFilter != "All") {
                val ok = when (opticFilter) {
                    "Isotropic (SR)" -> g.opticCharacter.contains("SR", ignoreCase = true)
                    "Doubly Refractive (DR)" -> g.opticCharacter.contains("DR", ignoreCase = true)
                    "Aggregate (AGG)" -> g.opticCharacter.contains("AGG", ignoreCase = true)
                    else -> true
                }
                if (!ok) return@filter false
            }
            if (durabilityFilter != "All" && !g.durabilityTier.equals(durabilityFilter, ignoreCase = true)) return@filter false
            if (minMohs != null && g.mohsMax < minMohs) return@filter false
            if (targetRi != null && (targetRi < g.riMin - riTolerance || targetRi > g.riMax + riTolerance)) return@filter false
            if (targetSg != null && (targetSg < g.sgMin - sgTolerance || targetSg > g.sgMax + sgTolerance)) return@filter false

            if (tokens.isEmpty()) return@filter true
            val haystack = normalize(
                listOf(
                    g.name, g.species, g.group, g.formula, g.crystalSystem, g.opticCharacter,
                    g.colors.joinToString(" "), g.chromophore, g.inclusions,
                    g.localities.joinToString(" "), g.treatments.joinToString(" "),
                    g.lookalikes.joinToString(" "), g.separationKeys, g.tradeTermLink,
                ).joinToString(" "),
            )
            tokens.all { tok -> haystack.contains(tok) }
        }
    }

    /**
     * Computes clear, factual bench-diagnostic separation guidance for 2–4 compared gemstones.
     */
    fun analyzeComparison(gems: List<GemstoneProfile>): DiagnosticSeparatorReport {
        if (gems.size < 2) {
            return DiagnosticSeparatorReport(
                gems = gems,
                riSeparationNote = "Select at least two gemstones to analyze diagnostic optical and physical separators.",
                sgSeparationNote = "",
                opticSeparationNote = "",
                durabilityNote = "",
                topDiagnosticActions = emptyList(),
            )
        }

        val actions = mutableListOf<String>()

        // 1. RI Overlap Analysis
        val riOverlaps = mutableListOf<String>()
        val otlGems = gems.filter { it.riMin >= 1.81 }
        for (i in gems.indices) {
            for (j in i + 1 until gems.size) {
                val a = gems[i]
                val b = gems[j]
                val overlaps = !(a.riMax + 0.005 < b.riMin || b.riMax + 0.005 < a.riMin)
                if (overlaps) riOverlaps.add("${a.name} & ${b.name}")
            }
        }
        val riNote = when {
            riOverlaps.isEmpty() && otlGems.isEmpty() -> {
                actions.add("Refractometer (RI) cleanly separates every selected gemstone with non-overlapping RI intervals.")
                "Clean RI separation across all ${gems.size} stones (no overlapping intervals)."
            }
            otlGems.isNotEmpty() -> {
                actions.add("Standard refractometer (1.81 limit) will show OTL for ${otlGems.joinToString { it.name }} — combine with SG, polariscope, and loupe doubling check.")
                "Over-the-limit (OTL ≥ 1.81) present (${otlGems.joinToString { it.name }}); " +
                    if (riOverlaps.isEmpty()) "in-range stones do not overlap." else "overlaps: ${riOverlaps.joinToString()}."
            }
            else -> {
                actions.add("RI intervals overlap for ${riOverlaps.joinToString()} — confirm using optic character (SR vs. DR), birefringence, SG, and inclusions.")
                "RI overlap detected between: ${riOverlaps.joinToString()}."
            }
        }

        // 2. SG Overlap Analysis
        val sgOverlaps = mutableListOf<String>()
        for (i in gems.indices) {
            for (j in i + 1 until gems.size) {
                val a = gems[i]
                val b = gems[j]
                val overlaps = !(a.sgMax + 0.05 < b.sgMin || b.sgMax + 0.05 < a.sgMin)
                if (overlaps) sgOverlaps.add("${a.name} & ${b.name}")
            }
        }
        val sgNote = if (sgOverlaps.isEmpty()) {
            actions.add("Hydrostatic Specific Gravity cleanly separates all ${gems.size} stones (loose stones).")
            "Clean SG separation across all ${gems.size} stones (${gems.joinToString { "${it.name}: ${it.sgDisplay}" }})."
        } else {
            "SG ranges overlap for ${sgOverlaps.joinToString()} — rely on optical/spectroscopic diagnostics."
        }

        // 3. Optic Character (SR vs. DR vs. AGG)
        val hasSr = gems.any { it.opticCharacter.contains("SR", ignoreCase = true) }
        val hasDr = gems.any { it.opticCharacter.contains("DR", ignoreCase = true) }
        val hasAgg = gems.any { it.opticCharacter.contains("AGG", ignoreCase = true) }
        val opticNote = when {
            hasSr && hasDr -> {
                actions.add("Polariscope / dichroscope provides rapid separation between isotropic (SR) and doubly refractive (DR) candidates.")
                "Mixed SR (isotropic) and DR (anisotropic) stones — polariscope & dichroscope are high-value primary checks."
            }
            hasAgg && (hasSr || hasDr) -> {
                "Includes aggregate (AGG) material alongside single-crystal species — polariscope shows uniform brightness (AGG) vs. 4× blink (DR) or dark (SR)."
            }
            else -> {
                "All selected stones share similar optical class (${gems.first().opticCharacter.substringBefore(" ")}) — compare exact DR magnitude, optic sign, and spectrum."
            }
        }

        // 4. Durability & Cleaning Contrast
        val ultraForbidden = gems.filter { it.isUltrasonicForbidden }
        val mohsSpan = gems.maxOf { it.mohsMax } - gems.minOf { it.mohsMin }
        val durabilityNote = buildString {
            append("Mohs range spans ${gems.minOf { it.mohsMin }} to ${gems.maxOf { it.mohsMax }}")
            if (mohsSpan >= 2.0) append(" (major wearability contrast)")
            if (ultraForbidden.isNotEmpty()) {
                append(". Ultrasonic/steam FORBIDDEN for: ${ultraForbidden.joinToString { it.name }}.")
            } else {
                append(". Verify fracture/filler absence before ultrasonic cleaning.")
            }
        }

        return DiagnosticSeparatorReport(
            gems = gems,
            riSeparationNote = riNote,
            sgSeparationNote = sgNote,
            opticSeparationNote = opticNote,
            durabilityNote = durabilityNote,
            topDiagnosticActions = actions,
        )
    }

    fun filterByCareSafety(
        dataset: GemstoneEncyclopediaDataset,
        mode: String,
    ): List<GemstoneProfile> = when (mode) {
        "Daily Rings" -> dataset.gemstones.filter { it.durabilityTier == "Excellent" || it.durabilityTier == "Very Good" }
        "Ultrasonic Forbidden" -> dataset.gemstones.filter { it.isUltrasonicForbidden }
        "Cleavage Risk" -> dataset.gemstones.filter {
            it.cleavage.contains("Perfect", ignoreCase = true) || it.toughness.contains("cleavage", ignoreCase = true)
        }
        "Chemical / Acid Sensitive" -> dataset.gemstones.filter {
            it.thermalChemical.contains("acid", ignoreCase = true) ||
                it.thermalChemical.contains("solvent", ignoreCase = true) ||
                it.thermalChemical.contains("dissolve", ignoreCase = true)
        }
        "Light / Heat Sensitive" -> dataset.gemstones.filter {
            it.thermalChemical.contains("fade", ignoreCase = true) ||
                it.thermalChemical.contains("heat", ignoreCase = true) ||
                it.thermalChemical.contains("thermal shock", ignoreCase = true)
        }
        else -> dataset.gemstones
    }
}
