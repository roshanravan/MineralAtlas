package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (KMP-ready, zero Android imports) evidence-based Jewelry Period
 * Identification Assistant engine for MineralAtlas v0.7.4.
 *
 * Scientific & Historical Guardrails:
 * - ZERO invented probability percentages or opaque scores.
 * - Explicitly separates Supporting, Conflicting, Missing Evidence, Overlaps,
 *   Revival Candidates, and Composite / Later Alteration indicators.
 * - Supports multi-period / composite jewelry assembled from components of
 *   different eras (Mounting, Stones/Cuts, Findings/Clasps, Repairs).
 * - Never claims definitive authentication, maker attribution, or provenance.
 */

internal enum class JewelryComponentTag(val label: String) {
    Overall("Overall Piece"),
    Mounting("Mounting / Chassis"),
    Stones("Gemstones & Cuts"),
    Findings("Clasps & Findings"),
    Alterations("Repairs / Alterations"),
}

internal enum class PeriodAlignmentTier(val label: String) {
    Strong("Strong historical alignment"),
    Consistent("Consistent / partial alignment"),
    RevivalOrComposite("Possible revival or composite assembly"),
    Conflicting("Conflicting chronological indicators"),
    Insufficient("Insufficient observations"),
}

internal data class ComponentObservation(
    val component: JewelryComponentTag,
    val category: String,
    val value: String,
)

internal data class PeriodExaminationInput(
    val observations: List<ComponentObservation> = emptyList(),
    val hallmarksNote: String = "",
    val makersMarkObserved: Boolean = false,
    val provenanceNote: String = "",
)

internal data class PeriodEvaluationResult(
    val period: JewelryPeriod,
    val alignmentTier: PeriodAlignmentTier,
    val supporting: List<String>,
    val conflicting: List<String>,
    val missingEvidence: List<String>,
    val overlaps: List<String>,
    val possibleRevivals: List<String>,
    val potentialAlterations: List<String>,
    val recommendedChecks: List<String>,
)

internal object JewelryPeriodIdEngine {

    val METAL_OPTIONS = listOf(
        "High-karat gold (18K–22K)",
        "15K Gold (UK 625, 1854–1932)",
        "Rose gold (14K/18K)",
        "Silver-topped gold",
        "Platinum",
        "18K White gold",
        "Palladium",
        "Hammered silver",
        "Whitby jet / Gutta-percha",
        "Shakudō / Mokume-gane",
    )

    val GEMSTONE_OPTIONS = listOf(
        "Diamond", "Pearl", "Emerald", "Ruby", "Sapphire", "Turquoise",
        "Garnet", "Onyx", "Opal", "Moonstone", "Hairwork / Jet", "Jadeite",
        "Citrine / Aquamarine", "Synthetic ruby / sapphire",
    )

    val DIAMOND_CUT_OPTIONS = listOf(
        "Point / Table Cut",
        "Rose Cut",
        "Old Mine Cut",
        "Old European Cut",
        "Transitional Cut",
        "Emerald / Asscher / Baguette Step Cut",
        "Modern Round Brilliant",
    )

    val SETTING_OPTIONS = listOf(
        "Closed-back foiled bezel",
        "Cut-down / pinched collet",
        "Open-back claw / prong",
        "Millegrain / knife-edge platinum",
        "Calibré channel setting",
        "Invisible / Mystery Set",
        "Kundan foil setting",
        "Hand-rubbed bezel",
    )

    val MANUFACTURING_OPTIONS = listOf(
        "100% Hand-forged & pierced",
        "Granulation / Filigree",
        "Die-struck / early stamping",
        "Oxy-acetylene platinum lace",
        "Hand-hammered planished surface",
        "Lost-wax investment casting",
        "Florentine textured gold",
    )

    val ENAMEL_OPTIONS = listOf(
        "Cloisonné",
        "Champlevé",
        "Plique-à-jour",
        "Guilloché",
        "Ronde-bosse",
        "Black mourning enamel",
        "Meenakari",
        "Qajar painted enamel",
    )

    val MOTIF_OPTIONS = listOf(
        "Scarab / Lotus / Egyptian",
        "Serpent / Heart / Acrostic",
        "Garland / Bow / Lace",
        "Geometric / Chevron / Skyscraper",
        "Whiplash / Dragonfly / Flora",
        "Mourning urn / Hairwork",
        "Celtic / Medieval arch",
        "Boteh / Peacock / Dragon",
    )

    val FINDING_OPTIONS = listOf(
        "Simple C-clasp & extended pin",
        "Tube hinge",
        "Trombone clasp",
        "Modern roll-over safety catch",
        "Omega / paddle clip-back",
        "Box clasp with safety",
    )

    val ALTERATION_OPTIONS = listOf(
        "Lead / soft solder repair",
        "Re-tipped prongs / rebuilt gallery",
        "Converted brooch or pendant",
        "Replacement modern-cut stones",
        "Modern laser weld seam",
    )

    private fun extractKeywords(label: String): List<String> {
        val low = label.lowercase()
        return when {
            low.contains("15k") -> listOf("15k", "15ct", "625")
            low.contains("silver-topped") -> listOf("silver-topped")
            low.contains("platinum") -> listOf("platinum")
            low.contains("white gold") -> listOf("white gold")
            low.contains("rose gold") -> listOf("rose gold")
            low.contains("palladium") -> listOf("palladium")
            low.contains("hammered silver") -> listOf("hammered silver", "silver")
            low.contains("whitby jet") -> listOf("jet", "gutta-percha", "vulcanite")
            low.contains("shakud") -> listOf("shakud", "mokume")
            low.contains("high-karat") -> listOf("18k", "22k", "high-karat", "yellow gold")
            low.contains("point / table") -> listOf("point cut", "table cut")
            low.contains("rose cut") -> listOf("rose cut")
            low.contains("old mine") -> listOf("old mine")
            low.contains("old european") -> listOf("old european")
            low.contains("transitional") -> listOf("transitional")
            low.contains("emerald / asscher") -> listOf("baguette", "emerald cut", "asscher", "step", "carré", "french cut")
            low.contains("modern round") -> listOf("modern round brilliant")
            low.contains("closed-back") -> listOf("closed-back", "foil")
            low.contains("cut-down") -> listOf("cut-down", "collet")
            low.contains("open-back") -> listOf("open-back", "claw", "prong")
            low.contains("millegrain") -> listOf("millegrain", "knife-edge")
            low.contains("calibr") -> listOf("calibré", "channel")
            low.contains("mystery set") -> listOf("mystery set", "invisible")
            low.contains("kundan") -> listOf("kundan")
            low.contains("plique") -> listOf("plique-à-jour", "plique")
            low.contains("guilloch") -> listOf("guilloch")
            low.contains("ronde-bosse") -> listOf("ronde-bosse")
            low.contains("meenakari") -> listOf("meenakari")
            low.contains("qajar") -> listOf("qajar")
            low.contains("mourning enamel") -> listOf("mourning enamel", "black enamel")
            low.contains("scarab") -> listOf("scarab", "egypt", "lotus", "sphinx")
            low.contains("serpent") -> listOf("serpent", "heart", "acrostic", "clasped hands")
            low.contains("garland") -> listOf("garland", "bow", "lace", "ribbon")
            low.contains("geometric") -> listOf("geometric", "chevron", "skyscraper", "ziggurat")
            low.contains("whiplash") -> listOf("whiplash", "dragonfly", "iris", "orchid", "flora")
            low.contains("mourning urn") -> listOf("mourning", "hairwork", "urn", "weeping willow")
            low.contains("celtic") -> listOf("celtic", "pointed arch", "quatrefoil", "medieval")
            low.contains("boteh") -> listOf("boteh", "peacock", "dragon", "paisley")
            low.contains("c-clasp") -> listOf("c-clasp", "pin")
            low.contains("trombone") -> listOf("trombone")
            low.contains("florentine") -> listOf("florentine", "textured")
            low.contains("oxy-acetylene") -> listOf("oxy-acetylene", "platinum lace", "pierced platinum")
            low.contains("granulation") -> listOf("granulation", "filigree")
            low.contains("hand-forged") -> listOf("hand-forged", "hand-pierced")
            else -> listOf(low.substringBefore("(").substringBefore("/").trim())
        }
    }

    /**
     * Checks documented historical anachronisms where an observed feature post-dates
     * the period's end year (helping distinguish genuine period pieces from reproductions
     * or composite/altered jewelry).
     */
    private fun detectAnachronisms(period: JewelryPeriod, obs: ComponentObservation): String? {
        val endY = period.endYear ?: return null
        val low = obs.value.lowercase()
        return when {
            low.contains("platinum") && endY < 1890 ->
                "${obs.value} (${obs.component.label}) became practical for fine jewelry only in the late 1890s–1900s, post-dating ${period.name} (${period.dateDisplay})."
            low.contains("white gold") && endY < 1912 ->
                "Commercial 18K White gold (${obs.component.label}) was introduced around 1912–1915, post-dating ${period.name}."
            low.contains("modern round brilliant") && endY < 1930 ->
                "Modern Round Brilliant proportions (${obs.component.label}) developed post-1919/1930s — suggests either a later period, reproduction, or replacement stone."
            low.contains("mystery set") && endY < 1933 ->
                "Mystery Set was patented in 1933 (Van Cleef & Arpels), post-dating ${period.name}."
            low.contains("synthetic ruby") && endY < 1902 ->
                "Verneuil flame-fusion synthetic ruby/sapphire (${obs.component.label}) entered trade after 1902, post-dating ${period.name}."
            low.contains("15k") && (period.startYear ?: 0) > 1935 ->
                "UK 15ct (625) gold standard was abolished in 1932, pre-dating ${period.name}."
            low.contains("modern roll-over safety") && endY < 1910 ->
                "Modern roll-over safety catch (${obs.component.label}) post-dates ${period.name} (common later retrofit on antique brooches)."
            low.contains("laser weld") && endY < 1990 ->
                "Laser weld seam (${obs.component.label}) indicates modern repair/alteration rather than original ${period.name} fabrication."
            low.contains("old european") && endY < 1875 ->
                "Lathe-bruted Old European Cut (${obs.component.label}) emerged c. 1880s, post-dating ${period.name}."
            else -> null
        }
    }

    fun evaluate(
        dataset: JewelryHistoryDataset,
        input: PeriodExaminationInput,
        limit: Int = 8,
    ): List<PeriodEvaluationResult> {
        val activeObs = input.observations.filter { it.value.isNotBlank() }
        if (activeObs.isEmpty() && input.hallmarksNote.isBlank()) return emptyList()

        val alterationObs = activeObs.filter { it.component == JewelryComponentTag.Alterations || it.category == "Alterations" }
        val nonAltObs = activeObs.filterNot { it in alterationObs }
        val distinctComponents = nonAltObs.map { it.component }.toSet()

        val results = mutableListOf<Pair<Int, PeriodEvaluationResult>>()

        for (period in dataset.periods) {
            val hay = buildString {
                append(period.name).append(' ').append(period.summary).append(' ')
                append(period.metalsAndAlloys.joinToString(" ")).append(' ')
                append(period.gemstones.joinToString(" ")).append(' ')
                append(period.diamondCuts.joinToString(" ")).append(' ')
                append(period.settings.joinToString(" ")).append(' ')
                append(period.manufacturingTechniques.joinToString(" ")).append(' ')
                append(period.enamelingTechniques.joinToString(" ")).append(' ')
                append(period.motifs.joinToString(" ")).append(' ')
                append(period.jewelryForms.joinToString(" ")).append(' ')
                append(period.hallmarkingNotes).append(' ')
                append(period.authenticationConsiderations)
            }.lowercase()

            val supporting = mutableListOf<String>()
            val conflicting = mutableListOf<String>()

            for (obs in nonAltObs) {
                val anachronism = detectAnachronisms(period, obs)
                if (anachronism != null) {
                    conflicting += anachronism
                    continue
                }
                val keys = extractKeywords(obs.value)
                if (keys.any { k -> k.length >= 3 && hay.contains(k) }) {
                    supporting += "${obs.category}: ${obs.value} (${obs.component.label})"
                }
            }

            if (input.hallmarksNote.isNotBlank()) {
                val hq = input.hallmarksNote.trim().lowercase()
                if (period.hallmarkingNotes.lowercase().contains(hq) ||
                    (hq.contains("625") && period.hallmarkingNotes.contains("15ct", true)) ||
                    (hq.contains("dog") && period.hallmarkingNotes.contains("dog", true)) ||
                    (hq.contains("eagle") && period.hallmarkingNotes.contains("eagle", true))
                ) {
                    supporting += "Hallmark note aligns with ${period.name} assay practices (${input.hallmarksNote.trim()})"
                }
            }

            if (supporting.isEmpty() && conflicting.isEmpty()) continue

            // Identify missing high-value diagnostic categories
            val recordedCats = nonAltObs.map { it.category }.toSet()
            val missing = buildList {
                if ("Metal" !in recordedCats) add("Metal / alloy composition not recorded")
                if ("Diamond Cut" !in recordedCats && period.diamondCuts.isNotEmpty()) add("Diamond / gemstone cutting style not examined")
                if ("Setting" !in recordedCats) add("Setting & gallery construction not recorded")
                if ("Findings" !in recordedCats) add("Clasps, hinges & pin findings not inspected")
                if (input.hallmarksNote.isBlank() && !input.makersMarkObserved) add("Hallmarks & maker's marks not recorded")
            }

            // Detect possible later alterations or multi-period composite assembly
            val alterations = buildList {
                alterationObs.forEach { add("Observed alteration: ${it.value}") }
                if (conflicting.isNotEmpty() && supporting.isNotEmpty()) {
                    add("Mixed era signals detected — inspect whether stones, clasps, or mountings originate from different historical periods (composite/married piece or conversion).")
                }
                if (distinctComponents.size >= 2 && conflicting.isNotEmpty()) {
                    add("Component-level discrepancy across ${distinctComponents.joinToString(", ") { it.label }}.")
                }
            }

            val revivals = buildList {
                addAll(period.revivalStyles)
                if (period.taxonomy == HistoryTaxonomy.RevivalStyle) {
                    add("This entry itself is a historical revival style — verify construction & marks against original ancient/medieval pieces.")
                }
            }.distinct()

            val tier = when {
                supporting.size >= 3 && conflicting.isEmpty() && alterationObs.isEmpty() -> PeriodAlignmentTier.Strong
                supporting.isNotEmpty() && (conflicting.isNotEmpty() || alterationObs.isNotEmpty() || period.taxonomy == HistoryTaxonomy.RevivalStyle) ->
                    PeriodAlignmentTier.RevivalOrComposite
                supporting.isNotEmpty() && conflicting.isEmpty() -> PeriodAlignmentTier.Consistent
                supporting.isEmpty() && conflicting.isNotEmpty() -> PeriodAlignmentTier.Conflicting
                else -> PeriodAlignmentTier.Insufficient
            }

            val nextChecks = buildList {
                if (period.hallmarkingNotes.isNotBlank()) add("Verify assay/hallmark expectations: ${period.hallmarkingNotes}")
                if (period.authenticationConsiderations.isNotBlank()) add("Bench check: ${period.authenticationConsiderations}")
                if (period.reproductionsAndAlterations.isNotBlank()) add("Reproduction watch: ${period.reproductionsAndAlterations}")
            }

            // Internal deterministic sort key ONLY (NEVER shown as a probability percentage!)
            val sortRank = supporting.size * 20 - conflicting.size * 12 +
                (if (tier == PeriodAlignmentTier.Strong) 15 else 0) +
                (if (tier == PeriodAlignmentTier.RevivalOrComposite && supporting.size >= 2) 8 else 0)

            results += sortRank to PeriodEvaluationResult(
                period = period,
                alignmentTier = tier,
                supporting = supporting,
                conflicting = conflicting,
                missingEvidence = missing,
                overlaps = period.overlappingPeriods,
                possibleRevivals = revivals,
                potentialAlterations = alterations,
                recommendedChecks = nextChecks,
            )
        }

        return results
            .filter { it.second.supporting.isNotEmpty() }
            .sortedWith(compareByDescending<Pair<Int, PeriodEvaluationResult>> { it.first }.thenBy { it.second.period.name })
            .map { it.second }
            .take(limit)
    }

    fun formatExaminationSummary(input: PeriodExaminationInput, results: List<PeriodEvaluationResult>): String = buildString {
        appendLine("=== MineralAtlas Jewelry Period Examination Summary ===")
        appendLine("Note: Evidence-based historical guidance only — not definitive authentication, maker attribution, or provenance.")
        appendLine("Recorded Observations (${input.observations.size}):")
        input.observations.forEach { appendLine("• [${it.component.label}] ${it.category}: ${it.value}") }
        if (input.hallmarksNote.isNotBlank()) appendLine("• Hallmarks / Marks: ${input.hallmarksNote}")
        if (input.provenanceNote.isNotBlank()) appendLine("• Provenance Notes: ${input.provenanceNote}")
        appendLine()
        appendLine("Candidate Historical Periods:")
        results.take(4).forEach { r ->
            appendLine("- ${r.period.name} (${r.period.dateDisplay}) — ${r.alignmentTier.label}")
            appendLine("  Supporting: ${r.supporting.joinToString("; ")}")
            if (r.conflicting.isNotEmpty()) appendLine("  Conflicting: ${r.conflicting.joinToString("; ")}")
            if (r.possibleRevivals.isNotEmpty()) appendLine("  Revivals to consider: ${r.possibleRevivals.joinToString(", ")}")
            if (r.potentialAlterations.isNotEmpty()) appendLine("  Alteration / Composite notes: ${r.potentialAlterations.joinToString("; ")}")
        }
    }
}
