package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Treatments, Enhancement Codes,
 * Natural vs. Synthetic vs. Simulant Separation & Emerald Filler Triage Engine (MineralAtlas v0.7.7).
 *
 * Scientific Guardrails:
 * - Zero invented probability percentages.
 * - Never claims bench-only proof where advanced lab spectroscopy (FTIR/Raman/PL/LA-ICP-MS) is mandatory.
 */

internal data class TreatmentSourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
)

internal data class EnhancementCodeEntry(
    val code: String,
    val name: String,
    val system: String,
    val meaning: String,
    val commonGems: List<String>,
    val stability: String,
    val careWarning: String,
    val disclosurePhrase: String,
)

internal data class EmeraldFillerEntry(
    val id: String,
    val name: String,
    val category: String,
    val refractiveIndex: String,
    val flashEffect: String,
    val uvReaction: String,
    val stability: String,
    val reversibility: String,
    val marketImpact: String,
    val careGuidance: String,
)

internal data class SyntheticSimulantEntry(
    val id: String,
    val name: String,
    val category: String,
    val imitatedGem: String,
    val keyDiagnostics: String,
    val diagnosticClueTags: List<String>,
    val benchTests: String,
    val labReferralRequired: String,
)

internal data class DiagnosticClueItem(
    val id: String,
    val label: String,
    val category: String,
)

internal data class TreatmentsSyntheticsDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<TreatmentSourceRef>,
    val enhancementCodes: List<EnhancementCodeEntry>,
    val emeraldFillers: List<EmeraldFillerEntry>,
    val syntheticsAndSimulants: List<SyntheticSimulantEntry>,
    val diagnosticClues: List<DiagnosticClueItem>,
)

internal data class DisclosureSummary(
    val gemstone: String,
    val codes: List<EnhancementCodeEntry>,
    val disclosureText: String,
    val specialCareRequired: Boolean,
    val careCautions: List<String>,
)

internal data class SeparationEvaluationHit(
    val entry: SyntheticSimulantEntry,
    val matchedClues: List<String>,
    val alignmentTier: String,
    val requiresAdvancedLab: Boolean,
)

internal object TreatmentsSyntheticsEngine {

    const val SCIENTIFIC_GUARDRAIL_NOTICE =
        "Bench observations narrow candidates and trigger laboratory referrals; absence of synthetic inclusions never proves natural/untreated origin without advanced spectroscopy (FTIR, Raman, PL, LA-ICP-MS, or DiamondView)."

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun filterCodes(dataset: TreatmentsSyntheticsDataset, query: String): List<EnhancementCodeEntry> {
        val norm = normalize(query)
        if (norm.isBlank()) return dataset.enhancementCodes
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.enhancementCodes.filter { c ->
            val hay = normalize("${c.code} ${c.name} ${c.system} ${c.meaning} ${c.commonGems.joinToString(" ")} ${c.careWarning}")
            tokens.all { hay.contains(it) }
        }
    }

    fun buildDisclosure(
        dataset: TreatmentsSyntheticsDataset,
        gemstoneName: String,
        selectedCodes: Set<String>,
    ): DisclosureSummary {
        val gem = gemstoneName.trim().ifBlank { "Gemstone" }
        val entries = dataset.enhancementCodes.filter { it.code in selectedCodes }
        if (entries.isEmpty()) {
            return DisclosureSummary(
                gemstone = gem,
                codes = emptyList(),
                disclosureText = "Select one or more AGTA/CIBJO/LMHC enhancement codes to compose a transparent disclosure statement for $gem.",
                specialCareRequired = false,
                careCautions = emptyList(),
            )
        }
        val specialCareCodes = setOf("F", "F1 / F2 / F3 (Minor / Moderate / Significant)", "CE (Composite)", "H(c) / H(d)", "U", "D", "I", "C", "O", "W")
        val specialCare = entries.any { it.code in specialCareCodes || it.careWarning.contains("NEVER", ignoreCase = true) }
        val phrases = entries.map { it.disclosurePhrase.replace("[Gemstone]", gem) }
        val text = buildString {
            appendLine("MineralAtlas Enhancement Disclosure Draft (AGTA / CIBJO / LMHC Reference)")
            appendLine("Gemstone: $gem")
            appendLine("Codes: ${entries.joinToString(", ") { it.code }}")
            appendLine()
            phrases.forEach { appendLine("• $it") }
            if (specialCare) {
                appendLine()
                appendLine("SPECIAL CARE REQUIRED: Do not expose to ultrasonic cleaning, steam, harsh chemicals, or torch heat without verifying treatment limits.")
            }
        }.trim()
        return DisclosureSummary(
            gemstone = gem,
            codes = entries,
            disclosureText = text,
            specialCareRequired = specialCare,
            careCautions = entries.map { "${it.code}: ${it.careWarning}" },
        )
    }

    /**
     * Evaluates observed microscopic, optical, UV, or physical clues against synthetic & simulant diagnostics.
     * Transparent evidence alignment tiers only — strictly zero invented probability percentages.
     */
    fun evaluateSeparation(
        dataset: TreatmentsSyntheticsDataset,
        selectedClueIds: Set<String>,
        targetGemFilter: String = "All",
    ): List<SeparationEvaluationHit> {
        val clueLabels = dataset.diagnosticClues.associate { it.id to it.label }
        val pool = dataset.syntheticsAndSimulants.filter { entry ->
            targetGemFilter == "All" ||
                entry.imitatedGem.contains(targetGemFilter, ignoreCase = true) ||
                entry.name.contains(targetGemFilter, ignoreCase = true)
        }
        if (selectedClueIds.isEmpty()) {
            return pool.map { e ->
                SeparationEvaluationHit(
                    entry = e,
                    matchedClues = emptyList(),
                    alignmentTier = "Reference diagnostic profile (select observed clues above to evaluate)",
                    requiresAdvancedLab = e.labReferralRequired.contains("MANDATORY", ignoreCase = true),
                )
            }
        }
        return pool.mapNotNull { entry ->
            val matched = entry.diagnosticClueTags.filter { it in selectedClueIds }
            if (matched.isEmpty()) return@mapNotNull null
            val tier = when {
                matched.size >= 2 -> "Strong diagnostic alignment (${matched.size} concordant indicators)"
                else -> "Consistent single indicator — corroborate with secondary tests"
            }
            SeparationEvaluationHit(
                entry = entry,
                matchedClues = matched.map { clueLabels[it] ?: it },
                alignmentTier = tier,
                requiresAdvancedLab = entry.labReferralRequired.contains("MANDATORY", ignoreCase = true),
            )
        }.sortedWith(compareByDescending<SeparationEvaluationHit> { it.matchedClues.size }.thenBy { it.entry.name })
    }

    fun filterSynthetics(dataset: TreatmentsSyntheticsDataset, query: String, category: String = "All"): List<SyntheticSimulantEntry> {
        val norm = normalize(query)
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.syntheticsAndSimulants.filter { s ->
            if (category != "All" && !s.category.contains(category, ignoreCase = true)) return@filter false
            if (tokens.isEmpty()) return@filter true
            val hay = normalize("${s.name} ${s.category} ${s.imitatedGem} ${s.keyDiagnostics} ${s.benchTests}")
            tokens.all { hay.contains(it) }
        }
    }
}
