package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (zero Android dependencies) Trade Disclosure, Nomenclature & Misnomer Checker
 * (Production020 Track C + QA017C gate C08).
 *
 * Scoped strictly to U.S. FTC 16 CFR Part 23 advisory principles (15 structured rules + C08
 * treatment contradiction review + common misnomer warnings).
 *
 * Explicit scope & legal guardrails:
 * - Advisory educational & workflow review tool only; NOT legal advice or compliance certification.
 * - International AGTA, CIBJO, and LMHC full-text standards are not bundled and remain gated.
 * - Never infers material identity or treatment status automatically from trade names.
 */

internal enum class DisclosureSeverity(val label: String) {
    CONFLICT("Conflict / Contradiction"),
    DISCLOSURE("Required Disclosure"),
    REVIEW("Manual Review"),
}

internal data class DisclosureFinding(
    val ruleId: String,
    val section: String,
    val severity: DisclosureSeverity,
    val message: String,
)

internal data class DisclosureCheckInput(
    val description: String,
    val treated: Boolean? = null,
    val treatmentPermanent: Boolean? = null,
    val specialCareRequired: Boolean? = null,
    val valueAffected: Boolean? = null,
    val nonMinedOrSynthetic: Boolean = false,
    val compositeOrAssembled: Boolean = false,
    val imitationPearl: Boolean = false,
    val culturedOrNaturalPearl: Boolean = false,
    val hollowPreciousMetal: Boolean = false,
    val rhodiumPlated: Boolean = false,
    val vermeilClaim: Boolean = false,
)

internal data class DisclosureCheckResult(
    val findings: List<DisclosureFinding>,
    val hasBlockingConflict: Boolean,
    val misnomerHits: List<Pair<String, String>>,
)

internal object TradeDisclosureEngine {

    const val SCOPE_DISCLAIMER =
        "U.S. FTC 16 CFR Part 23 advisory review only — NOT legal advice or a compliance guarantee. " +
            "Current international AGTA, CIBJO, and LMHC full texts are not bundled; verify applicable local law and trade rules independently."

    val MISNOMER_CAUTIONS: List<Pair<String, String>> = listOf(
        "smoky topaz" to "Potentially misleading name; establish whether material is smoky quartz or topaz (FTC §23.26).",
        "paraiba topaz" to "Do not infer Paraíba tourmaline identity or treatment from this trade wording (FTC §23.26).",
        "golden topaz" to "Confirm mineral identity (citrine quartz vs. imperial/precious topaz) rather than color name.",
        "mystic topaz" to "Verify substrate mineral and surface coating/diffusion treatment; name alone is not disclosure.",
        "majorca cultured" to "Verify whether the item is an imitation glass/bead pearl; imitation pearls must NOT be called 'cultured' (FTC §23.21(a)).",
        "majorica cultured" to "Imitation pearl brand must NOT be qualified as 'cultured' (FTC §23.21(a)).",
        "created ruby" to "Confirm laboratory-grown origin and prominent qualification immediately preceding 'ruby' (FTC §23.25(b)).",
        "brazilian emerald" to "Misnomer often applied to green tourmaline; confirm actual mineral species (FTC §23.26).",
        "balas ruby" to "Historical misnomer for red spinel; disclose actual species (FTC §23.26).",
        "evening emerald" to "Historical misnomer for peridot (olivine); disclose actual species (FTC §23.26).",
        "herkimer diamond" to "Doubly terminated quartz crystal, NOT diamond; clarify mineral species prominently (FTC §23.26).",
        "bohemian ruby" to "Historical misnomer for pyrope garnet or rose quartz; disclose actual species.",
        "cultured glass" to "Contradictory wording; glass beads are imitation pearls, not cultured pearls (FTC §23.21(a)).",
    )

    private val FAUX_ONLY_REGEX = Regex("\\bfaux\\b", RegexOption.IGNORE_CASE)
    private val SOLID_GOLD_REGEX = Regex("\\bsolid\\s+(?:\\d{1,2}k\\s+)?gold\\b", RegexOption.IGNORE_CASE)
    private val CULTURED_REGEX = Regex("\\bcultured\\b", RegexOption.IGNORE_CASE)
    private val ORIGIN_OR_UNTREATED_REGEX = Regex(
        "\\b(burma|burmese|kashmir|colombian|ceylon|pigeon'?s?\\s+blood|royal\\s+blue|untreated|unheated|no\\s+treatment|natural\\s+unheated|antique\\s+signed|cartier|tiffany|van\\s+cleef)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun evaluate(input: DisclosureCheckInput): DisclosureCheckResult {
        val findings = mutableListOf<DisclosureFinding>()
        val desc = input.description.trim()
        val descLower = desc.lowercase()

        // C08 — Mandatory contradiction detection: structured treated == true vs. untreated/unheated wording
        if (ProfessionalValidation.treatmentConflict(desc, input.treated)) {
            findings += DisclosureFinding(
                ruleId = "C08",
                section = "23.24 / Contradiction",
                severity = DisclosureSeverity.CONFLICT,
                message = "Contradiction detected: material is marked TREATED, yet the description contains untreated/unheated/no-treatment wording. Resolve before publication.",
            )
        }

        // T1..T4 — Treatment disclosure rules (FTC 16 CFR §23.24)
        when (input.treated) {
            true -> {
                if (input.treatmentPermanent == false) {
                    findings += DisclosureFinding("T1", "23.24(a)", DisclosureSeverity.DISCLOSURE, "State treatment and possible impermanence.")
                }
                if (input.specialCareRequired == true) {
                    findings += DisclosureFinding("T2", "23.24(b)", DisclosureSeverity.DISCLOSURE, "State treatment and special care needs.")
                }
                if (input.valueAffected != false) {
                    findings += DisclosureFinding("T3", "23.24(c)", DisclosureSeverity.DISCLOSURE, "Disclose treatment affecting value.")
                }
                if (input.treatmentPermanent == null || input.specialCareRequired == null) {
                    findings += DisclosureFinding("T4", "23.24", DisclosureSeverity.REVIEW, "Resolve unknown treatment permanence or special care factors.")
                }
            }
            null -> {
                findings += DisclosureFinding("T4", "23.24", DisclosureSeverity.REVIEW, "Treatment status is undetermined — resolve unknown treatment factors or document examination limitations.")
            }
            false -> Unit
        }

        // G1..G4 — Non-mined / Synthetic / Imitation / Composite / Variety rules (§23.25–23.26)
        if (input.nonMinedOrSynthetic) {
            findings += DisclosureFinding("G1", "23.25(b)", DisclosureSeverity.REVIEW, "Check explicit non-mined qualification ('laboratory-grown', 'laboratory-created', '[manufacturer]-created', or 'synthetic') immediately preceding gemstone name.")
        }
        if (FAUX_ONLY_REGEX.containsMatchIn(desc)) {
            findings += DisclosureFinding("G2", "23.25(b) note 1", DisclosureSeverity.CONFLICT, "'Faux' alone is insufficient to qualify an imitation or non-mined gemstone.")
        }
        if (input.compositeOrAssembled || listOf("doublet", "triplet", "glass-filled", "composite", "assembled").any { descLower.contains(it) }) {
            findings += DisclosureFinding("G3", "23.25(d)", DisclosureSeverity.REVIEW, "Review composite/assembled wording, differing physical properties, and special care requirements.")
        }

        // P1..P2 — Pearl rules (§23.20–23.21)
        if (input.imitationPearl && CULTURED_REGEX.containsMatchIn(desc)) {
            findings += DisclosureFinding("P1", "23.21(a)", DisclosureSeverity.CONFLICT, "Imitation pearl MUST NOT be described as 'cultured'.")
        }
        if (input.culturedOrNaturalPearl || descLower.contains("pearl")) {
            findings += DisclosureFinding("P2", "23.20", DisclosureSeverity.REVIEW, "Check pearl qualification ('cultured', 'imitation', or substantiated 'natural') and prominence.")
        }

        // M1..M3 — Precious metal rules (§23.3–23.7)
        if (input.hollowPreciousMetal && SOLID_GOLD_REGEX.containsMatchIn(desc)) {
            findings += DisclosureFinding("M1", "23.3(c)(1) note", DisclosureSeverity.CONFLICT, "Hollow gold construction should NOT be described as 'solid gold'.")
        }
        if (input.rhodiumPlated || descLower.contains("rhodium")) {
            findings += DisclosureFinding("M2", "23.7", DisclosureSeverity.DISCLOSURE, "Disclose rhodium surface layer on precious metal.")
        }
        if (input.vermeilClaim || descLower.contains("vermeil")) {
            findings += DisclosureFinding("M3", "23.4(b)", DisclosureSeverity.REVIEW, "Verify sterling silver base, ≥10K gold coating fineness, ≥2.5 µm fine-gold equivalent thickness, and durability.")
        }

        // R1..R2 — Substantiation & Misnomers (§23.1, §23.26)
        if (ORIGIN_OR_UNTREATED_REGEX.containsMatchIn(desc)) {
            findings += DisclosureFinding("R1", "23.1", DisclosureSeverity.REVIEW, "Verify documented evidence for geographic origin, maker attribution, trade-color grade, or untreated claim.")
        }

        val misnomerHits = MISNOMER_CAUTIONS.filter { (term, _) -> descLower.contains(term) }
        if (misnomerHits.isNotEmpty()) {
            findings += DisclosureFinding("G4", "23.26", DisclosureSeverity.REVIEW, "Check actual mineral variety against description: ${misnomerHits.joinToString(", ") { it.first }}.")
            findings += DisclosureFinding("R2", "23.1", DisclosureSeverity.REVIEW, "Investigate trade name(s); never infer mineral identity or treatment automatically from commercial terminology.")
        }

        return DisclosureCheckResult(
            findings = findings,
            hasBlockingConflict = findings.any { it.severity == DisclosureSeverity.CONFLICT },
            misnomerHits = misnomerHits,
        )
    }

    /** Convenience evaluator that inspects an ExaminationDossier directly for C08 contradictions & disclosures. */
    fun evaluateDossier(dossier: ExaminationDossier): DisclosureCheckResult {
        val desc = buildString {
            append(dossier.itemTitle).append(' ')
            append(dossier.identificationSummary).append(' ')
            append(ExaminationWorkbenchEngine.formatTradeDescription(dossier))
        }
        val anyTreated = dossier.gemstones.any { g ->
            val t = g.treatmentObservation.lowercase()
            t.contains("heated") || t.contains("treated") || t.contains("filled") ||
                t.contains("dyed") || t.contains("diffused") || t.contains("irradiated") ||
                t.contains("oiled") || t.contains("hpht") || t.contains("bleached") || t.contains("coated")
        }.let { treated ->
            when {
                treated -> true
                dossier.gemstones.isNotEmpty() && dossier.gemstones.all {
                    it.treatmentObservation.contains("no treatment", true) ||
                        it.treatmentObservation.contains("unheated", true)
                } -> false
                else -> null
            }
        }
        val anyNonMined = dossier.gemstones.any {
            it.originStatus == NaturalSyntheticStatus.Synthetic ||
                it.originStatus == NaturalSyntheticStatus.Simulant
        }
        val anyComposite = dossier.gemstones.any {
            it.originStatus == NaturalSyntheticStatus.Composite ||
                it.treatmentObservation.contains("glass-filled", true) ||
                it.treatmentObservation.contains("doublet", true) ||
                it.treatmentObservation.contains("triplet", true)
        }
        val anyRhodium = dossier.metals.any { it.platingObservation.contains("rhodium", true) }
        val anyPearl = dossier.gemstones.any { it.speciesVariety.contains("pearl", true) } ||
            dossier.objectCategory.contains("pearl", true)

        return evaluate(
            DisclosureCheckInput(
                description = desc,
                treated = anyTreated,
                nonMinedOrSynthetic = anyNonMined,
                compositeOrAssembled = anyComposite,
                culturedOrNaturalPearl = anyPearl,
                rhodiumPlated = anyRhodium,
            ),
        )
    }
}
