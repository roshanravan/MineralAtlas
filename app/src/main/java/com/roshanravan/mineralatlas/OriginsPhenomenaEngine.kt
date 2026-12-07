package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Gemstone Origins, Provenance Audit &
 * Optical Phenomena Engine (MineralAtlas v0.7.8).
 *
 * Scientific Guardrail:
 * - Geographic origin is an expert multi-analytical laboratory opinion;
 *   color appearance alone NEVER proves geographic origin.
 */

internal data class OriginSourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
)

internal data class GemstoneDepositProfile(
    val id: String,
    val name: String,
    val country: String,
    val primaryGems: List<String>,
    val geology: String,
    val inclusions: String,
    val chemistry: String,
    val opticalUv: String,
    val limitations: String,
)

internal data class DepositComparisonPreset(
    val id: String,
    val title: String,
    val depositIds: List<String>,
)

internal data class OpticalPhenomenonProfile(
    val id: String,
    val name: String,
    val diagramKey: String,
    val mechanism: String,
    val structuralCause: String,
    val cuttingRequirement: String,
    val viewingProtocol: String,
    val classicGems: List<String>,
    val caution: String,
)

internal data class ProvenanceCheckItem(
    val id: String,
    val title: String,
    val detail: String,
)

internal data class OriginsPhenomenaDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<OriginSourceRef>,
    val depositComparisonPresets: List<DepositComparisonPreset>,
    val deposits: List<GemstoneDepositProfile>,
    val opticalPhenomena: List<OpticalPhenomenonProfile>,
    val provenanceChecklist: List<ProvenanceCheckItem>,
) {
    val depositsById: Map<String, GemstoneDepositProfile> = deposits.associateBy { it.id }
}

internal object OriginsPhenomenaEngine {

    const val ORIGIN_GUARDRAIL =
        "Geographic origin is a laboratory opinion combining microscopy, trace-element chemistry (LA-ICP-MS/EDXRF) & spectroscopy — color appearance NEVER proves geographic origin."

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun filterDeposits(
        dataset: OriginsPhenomenaDataset,
        query: String = "",
        gemFilter: String = "All",
        geologyFilter: String = "All",
    ): List<GemstoneDepositProfile> {
        val norm = normalize(query)
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.deposits.filter { d ->
            if (gemFilter != "All" && d.primaryGems.none { it.contains(gemFilter, ignoreCase = true) }) return@filter false
            if (geologyFilter != "All" && !d.geology.contains(geologyFilter, ignoreCase = true)) return@filter false
            if (tokens.isEmpty()) return@filter true
            val hay = normalize("${d.name} ${d.country} ${d.primaryGems.joinToString(" ")} ${d.geology} ${d.inclusions} ${d.chemistry}")
            tokens.all { hay.contains(it) }
        }
    }

    fun filterPhenomena(dataset: OriginsPhenomenaDataset, query: String = ""): List<OpticalPhenomenonProfile> {
        val norm = normalize(query)
        if (norm.isBlank()) return dataset.opticalPhenomena
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        return dataset.opticalPhenomena.filter { ph ->
            val hay = normalize("${ph.name} ${ph.mechanism} ${ph.structuralCause} ${ph.classicGems.joinToString(" ")} ${ph.caution}")
            tokens.all { hay.contains(it) }
        }
    }

    fun buildProvenanceAuditSummary(
        dataset: OriginsPhenomenaDataset,
        subjectLabel: String,
        checkedIds: Set<String>,
    ): String {
        val label = subjectLabel.trim().ifBlank { "Unnamed Gemstone / Jewelry Item" }
        val completed = dataset.provenanceChecklist.filter { it.id in checkedIds }
        val remaining = dataset.provenanceChecklist.filterNot { it.id in checkedIds }
        return buildString {
            appendLine("MineralAtlas Provenance & Paperwork Audit (Power of Provenance Framework)")
            appendLine("Subject: $label")
            appendLine("Verified Steps: ${completed.size} / ${dataset.provenanceChecklist.size}")
            if (completed.isNotEmpty()) {
                appendLine()
                appendLine("Completed Checks:")
                completed.forEach { appendLine("  [x] ${it.title}") }
            }
            if (remaining.isNotEmpty()) {
                appendLine()
                appendLine("Pending / Open Verification Steps:")
                remaining.forEach { appendLine("  [ ] ${it.title}") }
            }
            appendLine()
            appendLine("Note: $ORIGIN_GUARDRAIL")
        }.trim()
    }
}
