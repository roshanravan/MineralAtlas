package com.roshanravan.mineralatlas

/**
 * Pure Kotlin clean-room professional jewelry taxonomy & conditional examination fields
 * (Production020 Track G — independently authored factual terminology only; zero third-party
 * marketplace workbook text or watch/coin entries).
 */

internal data class TaxonomySupplementEntry(
    val id: String,
    val group: String, // form | chain | closure | stringing | caution
    val term: String,
    val definition: String,
)

internal object TrackGEnhancements {

    val TAXONOMY_SUPPLEMENTS: List<TaxonomySupplementEntry> = listOf(
        // Jewelry forms
        TaxonomySupplementEntry("ENH-001", "form", "Fur clip", "Ornament with a gripping clip designed to attach to fabric or fur."),
        TaxonomySupplementEntry("ENH-002", "form", "Tie bar", "Accessory bar holding a necktie against a shirt placket."),
        TaxonomySupplementEntry("ENH-003", "form", "Tie tack", "Pin securing a necktie with a retaining clutch or chain bar."),
        TaxonomySupplementEntry("ENH-004", "form", "Hair comb", "Ornament incorporating teeth for placement in hair."),
        TaxonomySupplementEntry("ENH-005", "form", "Barrette", "Hair ornament fitted with a hinged retaining closure."),
        TaxonomySupplementEntry("ENH-006", "form", "Jewelry set", "Related pieces documented individually and linked together as a suite."),
        // Chains
        TaxonomySupplementEntry("ENH-007", "chain", "Double curb", "Curb-style chain constructed with a doubled link arrangement."),
        TaxonomySupplementEntry("ENH-008", "chain", "Boston link", "Trade name for a squared link pattern; verify link construction visually."),
        TaxonomySupplementEntry("ENH-009", "chain", "Bismark", "Trade name for interlinked multi-row links; spelling and profile vary."),
        TaxonomySupplementEntry("ENH-010", "chain", "Serpentine", "Flexible chain with S-shaped plates creating a sinuous profile."),
        TaxonomySupplementEntry("ENH-011", "chain", "Mesh", "Interconnected metal rings or woven wires forming a flexible fabric-like structure."),
        TaxonomySupplementEntry("ENH-012", "chain", "Cable", "Chain of successive uniform oval or round interlocking links."),
        // Closures & earring backs
        TaxonomySupplementEntry("ENH-013", "closure", "Leverback", "Hinged earring wire closure that snaps closed behind the ear."),
        TaxonomySupplementEntry("ENH-014", "closure", "Omega back", "Hinged loop-shaped clip support behind a post or clip earring."),
        TaxonomySupplementEntry("ENH-015", "closure", "Screw back", "Threaded post and nut earring retention mechanism."),
        TaxonomySupplementEntry("ENH-016", "closure", "La Pousette", "Trade name for a spring-loaded locking post-back mechanism."),
        TaxonomySupplementEntry("ENH-017", "closure", "Double safety clasp", "Closure incorporating two supplementary safety latches; document actual construction."),
        TaxonomySupplementEntry("ENH-018", "closure", "Box clasp", "Folded spring tongue inserted into a receiving box housing."),
        // Pearl & bead stringing
        TaxonomySupplementEntry("ENH-019", "stringing", "Individual knots", "Knots tied between every adjacent pearl or bead to prevent abrasion and loss."),
        TaxonomySupplementEntry("ENH-020", "stringing", "Unknotted strand", "Pearls or beads strung directly adjacent without intervening knots."),
        TaxonomySupplementEntry("ENH-021", "stringing", "End knots", "Knots tied near strand ends; intermediate construction recorded separately."),
        TaxonomySupplementEntry("ENH-022", "stringing", "Wire strung", "Beads supported on solid wire or nylon-coated flexible steel cable."),
        TaxonomySupplementEntry("ENH-023", "stringing", "Elastic strung", "Beads supported on stretch cord (limited longevity; inspect for fraying)."),
        TaxonomySupplementEntry("ENH-024", "stringing", "Multiple strands", "Two or more strands joined by clasp/spacers; document each strand individually."),
        // Misnomer & disclosure cautions
        TaxonomySupplementEntry("ENH-025", "caution", "Smoky topaz", "Potentially misleading name; confirm whether the gem is smoky quartz or topaz."),
        TaxonomySupplementEntry("ENH-026", "caution", "Paraiba topaz", "Do not infer Paraíba tourmaline identity or treatment from this trade wording."),
        TaxonomySupplementEntry("ENH-027", "caution", "Golden topaz", "Confirm actual mineral species (citrine quartz vs. topaz) rather than color name."),
        TaxonomySupplementEntry("ENH-028", "caution", "Created ruby", "Confirm laboratory origin and prominent disclosure wording immediately preceding 'ruby'."),
        TaxonomySupplementEntry("ENH-029", "caution", "Majorca cultured", "Verify whether the item is an imitation pearl; imitation pearls must not be called cultured."),
        TaxonomySupplementEntry("ENH-030", "caution", "Mystic topaz", "Verify substrate mineral and surface coating treatment; trade name alone is not disclosure."),
    )

    val CONDITIONAL_EXAMINATION_FIELDS: Map<String, List<String>> = mapOf(
        "ring" to listOf("ring_size", "size_system", "resizability", "sizing_min", "sizing_max"),
        "earring" to listOf("back_finding"),
        "necklace" to listOf("length_mm", "chain_type", "clasp_type"),
        "bracelet" to listOf("length_mm", "chain_type", "clasp_type"),
        "pearl" to listOf("stringing_method", "strand_count"),
        "diamond" to listOf("weight_basis", "weight_ct", "color_system", "clarity", "report_reference"),
        "metal" to listOf("observed_stamp", "purity_test_method", "verified_fineness"),
    )

    fun conditionalFieldsForCategory(objectCategory: String): List<String> {
        val lower = objectCategory.lowercase()
        val matched = LinkedHashSet<String>()
        CONDITIONAL_EXAMINATION_FIELDS.forEach { (key, fields) ->
            if (lower.contains(key)) matched.addAll(fields)
        }
        return matched.toList()
    }

    fun searchSupplements(query: String): List<TaxonomySupplementEntry> {
        val q = query.trim()
        if (q.isEmpty()) return TAXONOMY_SUPPLEMENTS
        return TAXONOMY_SUPPLEMENTS.filter {
            it.term.contains(q, ignoreCase = true) ||
                it.definition.contains(q, ignoreCase = true) ||
                it.group.contains(q, ignoreCase = true)
        }
    }
}
