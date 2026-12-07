package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (KMP-ready, zero Android imports) domain engine for
 * MineralAtlas v0.7.5 Gemstone Trade Color Terminology Atlas.
 *
 * Scientific Guardrails:
 * - Strictly ZERO automatic RGB/HSV/HSL assignment of trade color terms.
 * - Strictly ZERO inference of geographic origin from color description alone.
 */

internal data class TradeColorSourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
)

internal data class LabPolicyProfile(
    val lab: String,
    val stance: String,
    val unheatedRequired: String,
    val originRule: String,
    val notes: String,
)

internal data class EthicalGuidanceSection(
    val title: String,
    val points: List<String>,
)

internal data class TradeColorTerm(
    val id: String,
    val term: String,
    val gemstoneSpecies: String,
    val standardizationStatus: String,
    val commercialUsage: String,
    val scientificDescription: String,
    val historicalUsage: String,
    val labCriteria: Map<String, String>,
    val geographicAssociations: String,
    val originLimitations: String,
    val treatmentConsiderations: String,
    val labVsTradeDifferences: String,
    val canonicalLinkType: String?,
    val canonicalLinkId: String?,
    val sourceIds: List<String>,
)

internal data class TradeColorDataset(
    val author: String,
    val sources: List<TradeColorSourceRef>,
    val labPolicies: List<LabPolicyProfile>,
    val ethicalGuidance: List<EthicalGuidanceSection>,
    val terms: List<TradeColorTerm>,
) {
    val sourcesById: Map<String, TradeColorSourceRef> = sources.associateBy(TradeColorSourceRef::id)
    val termsById: Map<String, TradeColorTerm> = terms.associateBy(TradeColorTerm::id)

    fun findTerm(query: String): TradeColorTerm? {
        val q = UniversalSearchEngine.normalize(query)
        if (q.isEmpty()) return null
        return terms.firstOrNull { UniversalSearchEngine.normalize(it.id) == q || UniversalSearchEngine.normalize(it.term) == q }
            ?: terms.firstOrNull { UniversalSearchEngine.normalize(it.term).contains(q) || q.contains(UniversalSearchEngine.normalize(it.term)) }
    }
}

internal object TradeColorEngine {

    const val SCIENTIFIC_GUARDRAIL_NOTICE =
        "Trade color terms are never assigned from RGB, HSV, HSL, or screen colors, and a color description never proves geographic origin. Evaluate color, treatments, and origin independently."

    fun filterTerms(
        dataset: TradeColorDataset,
        query: String = "",
        speciesFilter: String = "All",
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
    ): List<TradeColorTerm> {
        val normQ = UniversalSearchEngine.normalize(query)
        return dataset.terms.filter { t ->
            if (favoritesOnly && t.id !in favoriteIds) return@filter false
            if (speciesFilter != "All" && !t.gemstoneSpecies.contains(speciesFilter, ignoreCase = true)) return@filter false
            if (normQ.isEmpty()) return@filter true
            val hay = UniversalSearchEngine.normalize(
                "${t.term} ${t.gemstoneSpecies} ${t.standardizationStatus} ${t.commercialUsage} ${t.scientificDescription} ${t.historicalUsage} ${t.geographicAssociations} ${t.treatmentConsiderations}",
            )
            val tokens = UniversalSearchEngine.tokenize(normQ)
            tokens.all { hay.contains(it) }
        }
    }
}
