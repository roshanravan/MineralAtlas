package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (KMP-ready, zero Android imports) domain engine for
 * MineralAtlas v0.7.3 Jewelry History Atlas & Historical Diamond Cut Evolution.
 */

internal enum class HistoryTaxonomy(val key: String, val label: String) {
    All("all", "All"),
    PoliticalEra("political_era", "Political Eras"),
    ArtisticMovement("artistic_movement", "Artistic Movements"),
    RevivalStyle("revival_style", "Revival Styles"),
    GlobalTradition("global_tradition", "Global Traditions");

    companion object {
        fun fromKey(k: String): HistoryTaxonomy = entries.firstOrNull { it.key.equals(k, true) } ?: PoliticalEra
    }
}

internal data class HistorySourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val tier: String,
    val license: String,
)

internal data class JewelryPeriod(
    val id: String,
    val name: String,
    val sectionGroup: String,
    val taxonomyType: String,
    val regionGroup: String,
    val dateDisplay: String,
    val startYear: Int?,
    val endYear: Int?,
    val summary: String,
    val highlights: List<String>,
    val metalsAndAlloys: List<String>,
    val gemstones: List<String>,
    val diamondCuts: List<String>,
    val settings: List<String>,
    val manufacturingTechniques: List<String>,
    val enamelingTechniques: List<String>,
    val motifs: List<String>,
    val jewelryForms: List<String>,
    val hallmarkingNotes: String,
    val authenticationConsiderations: String,
    val reproductionsAndAlterations: String,
    val overlappingPeriods: List<String>,
    val revivalStyles: List<String>,
    val isMourningRelevant: Boolean,
    val sourceIds: List<String>,
) {
    val taxonomy: HistoryTaxonomy get() = HistoryTaxonomy.fromKey(taxonomyType)
}

internal data class DiamondCutEvolutionStage(
    val id: String,
    val stageOrder: Int,
    val name: String,
    val dateRange: String,
    val primaryPeriods: List<String>,
    val structuralTraits: String,
    val tableRange: String,
    val culet: String,
    val girdle: String,
    val cutLibraryQuery: String,
    val archiveNote: String,
    val sourceIds: List<String>,
)

internal data class JewelryHouseProfile(
    val id: String,
    val name: String,
    val country: String,
    val activePeriod: String,
    val associatedPeriods: List<String>,
    val signatureTechniques: String,
    val hallmarkNotes: String,
    val sourceId: String,
)

internal data class JewelryHistoryDataset(
    val author: String,
    val sources: List<HistorySourceRef>,
    val periods: List<JewelryPeriod>,
    val cutEvolution: List<DiamondCutEvolutionStage>,
    val houses: List<JewelryHouseProfile>,
) {
    val sourcesById: Map<String, HistorySourceRef> = sources.associateBy(HistorySourceRef::id)
    val periodsById: Map<String, JewelryPeriod> = periods.associateBy(JewelryPeriod::id)

    fun findPeriod(query: String): JewelryPeriod? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        return periods.firstOrNull { it.id.equals(q, true) || it.name.equals(q, true) }
            ?: periods.firstOrNull { it.name.lowercase().contains(q) }
    }
}

internal data class HistoryFilterState(
    val query: String = "",
    val taxonomy: HistoryTaxonomy = HistoryTaxonomy.All,
    val mourningOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val materialOrCutChip: String = "",
    val yearMin: Int? = null,
    val yearMax: Int? = null,
)

internal data class PeriodComparisonRow(
    val dimension: String,
    val leftValue: String,
    val rightValue: String,
)

internal object JewelryHistoryEngine {

    val QUICK_MATERIAL_CHIPS = listOf(
        "Platinum", "Gold", "Silver", "Enamel", "Pearl", "Old Mine", "Old European", "Rose Cut", "Emerald", "Turquoise", "Jade",
    )

    val COMPARISON_PRESETS: List<Triple<String, String, String>> = listOf(
        Triple("Georgian vs. Victorian Romantic", "georgian", "early_romantic"),
        Triple("Belle Époque / Edwardian vs. Art Deco", "belle_epoque_edwardian", "art_deco"),
        Triple("Archaeological Revival vs. Etruscans", "archaeological_revival", "etruscans"),
        Triple("Persia / Iran vs. South Asia (Mughal)", "persia_iran", "south_asia"),
        Triple("Art Nouveau vs. Arts & Crafts", "art_nouveau", "arts_crafts"),
    )

    fun filterPeriods(
        dataset: JewelryHistoryDataset,
        filter: HistoryFilterState,
        favoriteIds: Set<String> = emptySet(),
    ): List<JewelryPeriod> {
        val q = filter.query.trim().lowercase()
        val chip = filter.materialOrCutChip.trim().lowercase()
        return dataset.periods.filter { p ->
            if (filter.taxonomy != HistoryTaxonomy.All && p.taxonomy != filter.taxonomy) return@filter false
            if (filter.mourningOnly && !p.isMourningRelevant) return@filter false
            if (filter.favoritesOnly && p.id !in favoriteIds) return@filter false
            if (filter.yearMin != null && p.endYear != null && p.endYear < filter.yearMin) return@filter false
            if (filter.yearMax != null && p.startYear != null && p.startYear > filter.yearMax) return@filter false

            val hay = buildString {
                append(p.name).append(' ').append(p.sectionGroup).append(' ').append(p.regionGroup).append(' ')
                append(p.dateDisplay).append(' ').append(p.summary).append(' ')
                append(p.metalsAndAlloys.joinToString(" ")).append(' ')
                append(p.gemstones.joinToString(" ")).append(' ')
                append(p.diamondCuts.joinToString(" ")).append(' ')
                append(p.settings.joinToString(" ")).append(' ')
                append(p.manufacturingTechniques.joinToString(" ")).append(' ')
                append(p.enamelingTechniques.joinToString(" ")).append(' ')
                append(p.motifs.joinToString(" ")).append(' ')
                append(p.jewelryForms.joinToString(" ")).append(' ')
                append(p.hallmarkingNotes)
            }.lowercase()

            if (chip.isNotEmpty() && !hay.contains(chip)) return@filter false
            if (q.isNotEmpty()) {
                val tokens = q.split(Regex("\\s+")).filter(String::isNotBlank)
                // Support decade queries like "1920s" or "1850s"
                val decadeMatch = Regex("""\b(\d{4})s?\b""").find(q)?.groupValues?.get(1)?.toIntOrNull()
                val matchesDecade = decadeMatch != null && p.startYear != null && p.endYear != null &&
                    decadeMatch in p.startYear..p.endYear
                if (!matchesDecade && !tokens.all { hay.contains(it) }) return@filter false
            }
            true
        }
    }

    fun comparePeriods(left: JewelryPeriod, right: JewelryPeriod): List<PeriodComparisonRow> = listOf(
        PeriodComparisonRow("Date Range", left.dateDisplay, right.dateDisplay),
        PeriodComparisonRow("Classification", left.taxonomy.label, right.taxonomy.label),
        PeriodComparisonRow("Geographic Context", left.regionGroup, right.regionGroup),
        PeriodComparisonRow("Metals & Alloys", left.metalsAndAlloys.joinToString(", ").ifEmpty { "See profile notes" }, right.metalsAndAlloys.joinToString(", ").ifEmpty { "See profile notes" }),
        PeriodComparisonRow("Signature Gemstones", left.gemstones.joinToString(", ").ifEmpty { "See profile notes" }, right.gemstones.joinToString(", ").ifEmpty { "See profile notes" }),
        PeriodComparisonRow("Diamond Cuts", left.diamondCuts.joinToString(", ").ifEmpty { "Minimal / not characteristic" }, right.diamondCuts.joinToString(", ").ifEmpty { "Minimal / not characteristic" }),
        PeriodComparisonRow("Settings", left.settings.joinToString(", ").ifEmpty { "See profile notes" }, right.settings.joinToString(", ").ifEmpty { "See profile notes" }),
        PeriodComparisonRow("Enameling", left.enamelingTechniques.joinToString(", ").ifEmpty { "Not a primary focus" }, right.enamelingTechniques.joinToString(", ").ifEmpty { "Not a primary focus" }),
        PeriodComparisonRow("Motifs", left.motifs.joinToString(", ").ifEmpty { "See profile notes" }, right.motifs.joinToString(", ").ifEmpty { "See profile notes" }),
        PeriodComparisonRow("Hallmarking", left.hallmarkingNotes, right.hallmarkingNotes),
        PeriodComparisonRow("Authentication Cues", left.authenticationConsiderations, right.authenticationConsiderations),
    )

    fun chronologicalTimeline(periods: List<JewelryPeriod>): List<JewelryPeriod> =
        periods.sortedWith(compareBy<JewelryPeriod> { it.startYear ?: 10000 }.thenBy { it.name })

    fun filterHouses(dataset: JewelryHistoryDataset, query: String): List<JewelryHouseProfile> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return dataset.houses
        return dataset.houses.filter { h ->
            "${h.name} ${h.country} ${h.activePeriod} ${h.signatureTechniques} ${h.associatedPeriods.joinToString(" ")}".lowercase().contains(q)
        }
    }
}
