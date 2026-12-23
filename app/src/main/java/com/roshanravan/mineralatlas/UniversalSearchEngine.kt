package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale
import kotlin.math.min

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Centralized Feature Registry &
 * Offline Universal Tool Finder Engine for MineralAtlas v0.7.2+.
 *
 * Guardrail: Only genuinely implemented application functionality is registered
 * and returned as operational. Future roadmap modules are never surfaced as
 * broken or placeholder tools.
 */

internal enum class FeatureCategory(val label: String) {
    LABORATORY("Laboratories"),
    CALCULATOR("Calculators"),
    IDENTIFICATION("Identification"),
    REFERENCE_ATLAS("References & Atlases"),
    JEWELRY_HISTORY("Jewelry History"),
    KNOWLEDGE_MAPS("Knowledge Maps"),
    DICTIONARY_TERMINOLOGY("Dictionary & Terms"),
    PUBLICATIONS("Research & Maps"),
    BETA_FEEDBACK("Beta & Support"),
}

internal enum class EditionAvailability {
    ALL_EDITIONS,
    PRIVATE_ENRICHED,
    PRIVATE_ONLY,
}

internal sealed interface UniversalDestination {
    data class Tool(
        val toolkitName: String,
        val subtoolId: String? = null,
        val prefillQuery: String? = null,
    ) : UniversalDestination

    data class Identify(
        val modeName: String = "Gemology",
        val prefillColor: String? = null,
    ) : UniversalDestination

    data object GemPropertyAtlas : UniversalDestination

    data object Mineralogy : UniversalDestination

    data object Collection : UniversalDestination

    data class AboutTarget(
        val sectionName: String,
        val prefillQuery: String? = null,
    ) : UniversalDestination
}

internal data class RegisteredFeature(
    val id: String,
    val displayName: String,
    val alternativeNames: List<String> = emptyList(),
    val description: String,
    val keywords: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val abbreviations: List<String> = emptyList(),
    val professionalTerms: List<String> = emptyList(),
    val category: FeatureCategory,
    val destination: UniversalDestination,
    val parentFeatureId: String? = null,
    val relatedFeatureIds: List<String> = emptyList(),
    val editionAvailability: EditionAvailability = EditionAvailability.ALL_EDITIONS,
    val isImplemented: Boolean = true,
)

internal data class FeatureSearchHit(
    val feature: RegisteredFeature,
    val score: Int,
    val matchReason: String,
    val resolvedDestination: UniversalDestination = feature.destination,
    val isRolePrioritized: Boolean = false,
)

internal object FeatureRegistry {

    internal const val ROLE_PROMOTION_MIN_BASE_SCORE = 48

    internal val GEMOLOGIST_LAB_EXPLICIT_IDS: Set<String> = setOf(
        "ref.gem_atlas", "ref.color_lab", "ref.cut_library", "ref.optics",
        "ref.gemstone_encyclopedia", "ref.gemstone_comparison", "ref.origins_atlas",
        "ref.optical_phenomena", "ref.trade_color_terms", "calc.specific_gravity",
        "calc.birefringence", "calc.ri_lookup", "calc.critical_angle",
        "calc.weight_estimator", "calc.reverse_weight", "calc.cabochon", "calc.calibrated",
        "calc.formula",
    )

    internal val GEMOLOGIST_LAB_EXCLUDED_IDS: Set<String> = setOf(
        "lab.dealer_workbench", "lab.trade_credit", "lab.brokerage_contract",
        "lab.aml_kyc_companion", "lab.earrings", "lab.necklaces_chains",
        "lab.bracelets_bangles", "lab.rings_settings", "lab.manufacturing_bench",
        "lab.plating_surface",
    )

    internal val WHOLESALER_DEALER_EXPLICIT_IDS: Set<String> = setOf(
        "calc.diamond_price_calculator", "lab.diamond_recut_planner", "lab.dealer_workbench",
        "lab.trade_credit", "lab.brokerage_contract", "lab.aml_kyc_companion",
        "lab.trade_disclosure", "lab.multi_lab_comparator", "lab.precious_metals",
        "calc.parcel", "calc.calibrated", "calc.weight_estimator", "calc.reverse_weight",
        "calc.ring_size", "ref.trade_color_terms", "lab.fancy_diamond", "lab.diamond_grading",
        "lab.pearl", "lab.opal_lab", "lab.treatments_synthetics",
        "lab.rings_settings", "lab.necklaces_chains", "lab.bracelets_bangles",
        "lab.earrings", "lab.manufacturing_bench", "lab.plating_surface",
    )

    internal val APPRAISER_EXPLICIT_IDS: Set<String> = setOf(
        "lab.examination_workbench", "lab.appraisal_companion", "lab.multi_lab_comparator",
        "lab.trade_disclosure", "lab.inclusion_plotter", "lab.diamond_grading",
        "lab.fancy_diamond", "lab.pearl", "lab.opal_lab", "lab.colored_stone_clarity",
        "lab.cutting_quality", "lab.treatments_synthetics", "lab.separation_assistant",
        "lab.precious_metals", "calc.diamond_price_calculator", "calc.weight_estimator",
        "calc.reverse_weight", "calc.cabochon", "calc.parcel", "calc.calibrated",
        "ref.cut_library", "ref.trade_color_terms", "ref.origins_atlas",
        "tool.jewelry_description_builder",
    )

    internal val COLLECTOR_STUDENT_EXPLICIT_IDS: Set<String> = setOf(
        "ref.mineralogy", "ref.gemstone_encyclopedia", "ref.gemstone_comparison",
        "ref.dictionary", "ref.mohs", "ref.periodic_table", "ref.crystals",
        "ref.birthstones_traditions", "tool.birthstone_finder", "tool.anniversary_finder",
        "tool.jewelry_gift_finder", "identify.quick", "identify.mineralogy", "identify.gemology",
        "calc.compare_minerals", "calc.ring_size", "calc.units", "calc.formula", "ref.color_lab", "ref.cut_library",
    )

    /** Every explicit feature ID referenced by [rolesForFeature] for automated ID-integrity tests. */
    internal val allRoleReferencedExplicitIds: Set<String> =
        GEMOLOGIST_LAB_EXPLICIT_IDS +
            GEMOLOGIST_LAB_EXCLUDED_IDS +
            WHOLESALER_DEALER_EXPLICIT_IDS +
            APPRAISER_EXPLICIT_IDS +
            COLLECTOR_STUDENT_EXPLICIT_IDS

    /**
     * Soft role-to-feature tags for search prioritization. Never hides or locks out tools.
     */
    fun rolesForFeature(feature: RegisteredFeature): Set<UserRole> {
        val id = feature.id
        val out = LinkedHashSet<UserRole>()
        // Gemologist / Lab (focused on gemology, mineralogy, identification & lab science)
        if (id !in GEMOLOGIST_LAB_EXCLUDED_IDS && (
                feature.category in setOf(FeatureCategory.LABORATORY, FeatureCategory.IDENTIFICATION) ||
                    id.startsWith("lab.") || id.startsWith("identify.") ||
                    id in GEMOLOGIST_LAB_EXPLICIT_IDS
                )
        ) {
            out += UserRole.GEMOLOGIST_LAB
        }
        // Wholesaler / Dealer
        if (id in WHOLESALER_DEALER_EXPLICIT_IDS ||
            id.startsWith("lab.pearl.") ||
            id.startsWith("lab.fancy_diamond.")
        ) {
            out += UserRole.WHOLESALER_DEALER
        }
        // Appraiser
        if (id in APPRAISER_EXPLICIT_IDS ||
            feature.category == FeatureCategory.JEWELRY_HISTORY ||
            id.startsWith("atlas.") ||
            id.startsWith("lab.pearl.") ||
            id.startsWith("lab.fancy_diamond.")
        ) {
            out += UserRole.APPRAISER
        }
        // Collector / Student
        if (feature.category in setOf(
                FeatureCategory.REFERENCE_ATLAS,
                FeatureCategory.JEWELRY_HISTORY,
                FeatureCategory.KNOWLEDGE_MAPS,
                FeatureCategory.DICTIONARY_TERMINOLOGY,
                FeatureCategory.PUBLICATIONS,
            ) || id in COLLECTOR_STUDENT_EXPLICIT_IDS
        ) {
            out += UserRole.COLLECTOR_STUDENT
        }
        if (out.isEmpty()) out += UserRole.ALL_TOOLS
        return out
    }

    val quickSuggestions: List<String> = listOf(
        "8x6 oval sapphire",
        "How many pearls in a necklace",
        "Calculate sapphire weight",
        "Fancy Vivid Pink",
        "Old Mine",
        "Identify a blue stone",
        "Calculate density",
        "Convert ring size",
        "Pigeon blood",
    )

    val allFeatures: List<RegisteredFeature> = listOf(
        // ── Specialized Laboratories & Subtools ─────────────────────────────
        RegisteredFeature(
            id = "ref.mineralogy",
            displayName = "Mineralogy",
            alternativeNames = listOf("Mineral Encyclopedia", "Explore Minerals", "Pocket Minerals", "Mineral Profiles"),
            description = "Mineral Encyclopedia — browse & search 4,144 mineral species, chemical formulas, crystallography, localities, varieties & specimen photographs offline",
            keywords = listOf("mineralogy", "mineral encyclopedia", "minerals", "mineral profile", "explore", "pocket minerals", "species", "formula", "crystallography", "locality", "specimen"),
            synonyms = listOf("browse minerals", "mineral database", "mineral catalog", "mineral list", "mineral index"),
            abbreviations = listOf("IMA"),
            professionalTerms = listOf("Strunz classification", "crystal system", "mineral group", "type locality", "mineral species"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Mineralogy,
            relatedFeatureIds = listOf("ref.gemstone_encyclopedia", "ref.gem_atlas", "calc.compare_minerals", "identify.mineralogy", "ref.dictionary"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond",
            displayName = "Fancy Color Diamond Laboratory",
            alternativeNames = listOf("Colored Diamond Lab", "GIA Fancy Diamond Explorer", "Fancy Diamond Lab"),
            description = "GIA 27-hue color wheel, fancy grade builder, Gemewizard interpreter, compare, causes of color, diamond types & G&G studies",
            keywords = listOf("fancy", "colored diamond", "diamond color", "hue wheel", "pink diamond", "blue diamond", "yellow diamond", "red diamond", "green diamond", "chameleon"),
            synonyms = listOf("fancy diamond grading", "colored diamond chart", "diamond hue"),
            abbreviations = listOf("FCD", "GIA", "GW"),
            professionalTerms = listOf("27-hue circle", "Fancy Vivid", "Fancy Intense", "Fancy Deep", "Fancy Dark", "Type IIb", "Type IIa", "GR1", "Argyle", "Cape", "Canary"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab"),
            relatedFeatureIds = listOf("lab.fancy_diamond.interpreter", "lab.fancy_diamond.compare", "ref.cut_library", "ref.color_lab"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond.builder",
            displayName = "Fancy Diamond Description Builder",
            alternativeNames = listOf("GIA Color Description Builder", "Colored Diamond Nomenclature"),
            description = "Build and save verified GIA fancy colored diamond descriptions with hue-specific grade rules & mounted ranges",
            keywords = listOf("fancy description", "diamond grade", "mounted range", "dominant hue", "modifying color"),
            synonyms = listOf("compose fancy color", "build diamond color"),
            abbreviations = listOf("FCD", "FL", "FI", "FV"),
            professionalTerms = listOf("Fancy Light", "Fancy Intense", "Fancy Vivid", "Fancy Deep", "Fancy Dark", "low saturation consolidation"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:explorer"),
            parentFeatureId = "lab.fancy_diamond",
            relatedFeatureIds = listOf("lab.fancy_diamond.interpreter", "lab.fancy_diamond.compare"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond.interpreter",
            displayName = "GIA & Gemewizard Shorthand Interpreter",
            alternativeNames = listOf("Gemewizard Shorthand", "Fancy Diamond Interpreter"),
            description = "Interpret GIA colored diamond descriptions strictly separated from Gemewizard shorthand (slpP, stpR, GY/YG)",
            keywords = listOf("gemewizard", "shorthand", "interpreter", "slpP", "stpR", "gy/yg", "decode color"),
            synonyms = listOf("translate gemewizard", "parse fancy diamond"),
            abbreviations = listOf("GW", "slpP", "stpR", "GY/YG", "GemePro"),
            professionalTerms = listOf("Gemewizard Diamond Mode", "cross-system warning"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:interpreter"),
            parentFeatureId = "lab.fancy_diamond",
            relatedFeatureIds = listOf("lab.fancy_diamond.builder", "lab.fancy_diamond.compare"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond.compare",
            displayName = "Fancy Diamond Color Comparison",
            alternativeNames = listOf("Compare Colored Diamonds", "Side-by-Side Diamond Color"),
            description = "Compare two fancy colored diamonds side by side with published presets (Hope vs Blue Heart, Yellow vs Blue space)",
            keywords = listOf("compare diamonds", "hope diamond", "blue heart", "heart of eternity", "side by side"),
            synonyms = listOf("diamond color compare", "compare fancy hues"),
            abbreviations = listOf("FCD"),
            professionalTerms = listOf("hue angular separation", "grade-space asymmetry"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:compare"),
            parentFeatureId = "lab.fancy_diamond",
            relatedFeatureIds = listOf("lab.fancy_diamond", "lab.fancy_diamond.studies"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond.science",
            displayName = "Diamond Causes of Color, Types & Screening",
            alternativeNames = listOf("Diamond Types Ia–IIb", "Diamond Defect Centers", "HPHT & Irradiation Screening"),
            description = "13 verified causes of color, 6 diamond types (IaA–IIb), origin/treatment screening & commercial terminology",
            keywords = listOf("diamond type", "cause of color", "irradiation", "hpht", "cvd", "boron", "nitrogen", "gr1", "n3", "chameleon", "argyle"),
            synonyms = listOf("why are diamonds colored", "diamond treatments", "type 2a", "type 2b"),
            abbreviations = listOf("IaA", "IaB", "IaAB", "Ib", "IIa", "IIb", "GR1", "N3", "H3", "HPHT", "CVD", "FTIR"),
            professionalTerms = listOf("550 nm pink lamellae", "480 nm chameleon", "amber center", "plastic deformation", "C-center"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:science"),
            parentFeatureId = "lab.fancy_diamond",
            relatedFeatureIds = listOf("lab.fancy_diamond", "ref.dictionary"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.fancy_diamond.studies",
            displayName = "Historic Colored Diamonds & G&G Studies",
            alternativeNames = listOf("Notable Colored Diamonds", "G&G Colored Diamond Statistics"),
            description = "Published GIA G&G grading statistics (Blue, Pink, Yellow, Chameleon) and 22 historic colored diamond profiles",
            keywords = listOf("hope", "dresden green", "winston red", "tiffany yellow", "moussaieff red", "steinmetz pink", "wittelsbach", "studies", "statistics"),
            synonyms = listOf("famous colored diamonds", "historic diamonds"),
            abbreviations = listOf("G&G"),
            professionalTerms = listOf("King 1998", "King 2002", "King 2005", "Hainschwang 2005"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:studies"),
            parentFeatureId = "lab.fancy_diamond",
            relatedFeatureIds = listOf("lab.fancy_diamond.compare", "ref.cut_library"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),

        // ── Pearl Laboratory & Subtools ─────────────────────────────────────
        RegisteredFeature(
            id = "lab.pearl",
            displayName = "Pearl Laboratory",
            alternativeNames = listOf("GIA Pearl Lab", "Pearl Grading & Reference"),
            description = "GIA 7 Value Factors examiner, 19-hue color lab, shapes, weight & strand calculators, 15 mollusk species & X-ray ID",
            keywords = listOf("pearl", "pearls", "akoya", "south sea", "tahitian", "freshwater", "conch", "melo", "abalone", "nacre", "luster", "orient", "overtone"),
            synonyms = listOf("pearl grading", "pearl reference", "cultured pearl", "natural pearl"),
            abbreviations = listOf("CIBJO", "7VF"),
            professionalTerms = listOf("Seven Pearl Value Factors", "bodycolor", "overtone", "orient", "Pinctada", "Hyriopsis", "Keshi", "Mabe"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PearlLab"),
            relatedFeatureIds = listOf("lab.pearl.strand", "lab.pearl.weight", "lab.pearl.color_shapes", "lab.pearl.encyclopedia"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.pearl.examine",
            displayName = "Pearl Examination & Description Builder",
            alternativeNames = listOf("GIA 7 Pearl Value Factors", "Pearl Grading Worksheet"),
            description = "Examine Individual, Pair, Parcel, or Strand pearls across all 7 Value Factors (Classic 2011 + GIA 2025 5-Tier Nacre) and build descriptions",
            keywords = listOf("pearl examination", "value factors", "nacre quality", "surface blemishes", "luster", "matching", "appraisal description"),
            synonyms = listOf("grade pearl", "describe pearl", "pearl worksheet"),
            abbreviations = listOf("7VF"),
            professionalTerms = listOf("GIA Summer 2025 Nacre", "visual nacre continuity", "Inventory", "Appraisal"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:examine"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl.compare", "lab.pearl.color_shapes"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.pearl.color_shapes",
            displayName = "Pearl Color Lab & Shapes Diagrams",
            alternativeNames = listOf("19-Hue Pearl Wheel", "Pearl Shapes & Measurements"),
            description = "19-hue GIA pearl color wheel + Neutrals/Near-Neutrals, Bodycolor/Overtone/Orient orb & 13 pearl shape diagrams",
            keywords = listOf("pearl color", "pearl hue", "overtone", "orient", "peacock", "pearl shape", "baroque", "circled", "keshi", "mabe", "button", "drop"),
            synonyms = listOf("pearl color wheel", "pearl shapes"),
            abbreviations = listOf(),
            professionalTerms = listOf("bodycolor", "overtone", "orient", "semi-baroque", "blister", "coin pearl", "stick pearl"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:color"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl", "ref.color_lab"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.pearl.weight",
            displayName = "Pearl Weight Estimator",
            alternativeNames = listOf("Momme & Grain Pearl Weight Calculator", "Pearl Mass Estimator"),
            description = "Shape-specific pearl weight estimator with adjustable SG presets, forward/reverse solvers & g/ct/grains/momme/kan units",
            keywords = listOf("pearl weight", "momme", "kan", "pearl grain", "grains", "methgal", "pearl density", "pearl sg"),
            synonyms = listOf("calculate pearl weight", "estimate pearl carats", "convert momme"),
            abbreviations = listOf("mm", "ct", "gr", "momme", "SG"),
            professionalTerms = listOf("1 momme = 3.75 g", "pearl grain = 0.25 ct", "Pinctada SG"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:weight"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl.strand", "calc.weight_estimator", "calc.units"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.pearl.strand",
            displayName = "Pearl Strand Calculator",
            alternativeNames = listOf("Pearl Necklace Calculator", "Graduated Strand Estimator"),
            description = "Calculate pearl count, strand length, or average diameter for uniform & graduated knotted necklaces (1–5 strands) with visual preview",
            keywords = listOf("strand", "necklace", "how many pearls", "pearl count", "choker", "princess", "matinee", "opera", "rope", "collar", "graduated", "knotted", "clasp"),
            synonyms = listOf("pearls in a necklace", "necklace length", "pearl strand count", "knotted strand"),
            abbreviations = listOf("in", "cm", "mm"),
            professionalTerms = listOf("CIBJO Clause 4.1.6", "drape step", "graduated strand", "uniform strand"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:strand"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl.weight", "calc.parcel"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.pearl.compare",
            displayName = "Pearl Quality Comparison",
            alternativeNames = listOf("Compare Pearls Side by Side"),
            description = "Compare two pearls across all 7 GIA Value Factors side by side without invented numeric scores",
            keywords = listOf("compare pearls", "pearl comparison", "value factors compare"),
            synonyms = listOf("side by side pearl"),
            abbreviations = listOf("7VF"),
            professionalTerms = listOf("independent value factors"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:compare"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl.examine", "lab.pearl"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.pearl.encyclopedia",
            displayName = "Pearl Species, X-Ray ID & Treatments",
            alternativeNames = listOf("Mollusk Taxonomy", "Pearl Identification & Treatments"),
            description = "15 mollusk species (Akoya, South Sea, Tahitian, Conch, Melo, Abalone, Pipi, Quahog), X-radiography, micro-CT, SSEF imaging & treatments",
            keywords = listOf("mollusk", "species", "pinctada", "hyriopsis", "xray", "x-ray", "radiography", "micro-ct", "maeshori", "bleaching", "dyeing", "imitation", "pipi", "quahog", "tridacna"),
            synonyms = listOf("natural vs cultured pearl", "pearl treatments", "pearl testing"),
            abbreviations = listOf("SSEF", "CIBJO", "SC", "X-ray", "CT"),
            professionalTerms = listOf("phase-contrast", "darkfield imaging", "flame structure", "conchiolin", "Special Care (SC)"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:encyclopedia"),
            parentFeatureId = "lab.pearl",
            relatedFeatureIds = listOf("lab.pearl", "ref.dictionary"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),

        // ── Weight, Dimensions & Calibrated Reference ───────────────────────
        RegisteredFeature(
            id = "calc.weight_estimator",
            displayName = "Gemstone Weight Estimator",
            alternativeNames = listOf("Carat Weight Calculator", "Mounted Stone Weight Estimator"),
            description = "Estimate carat weight from millimeter dimensions, cutting shape, profile correction and sourced specific gravity",
            keywords = listOf("weight", "carat", "carats", "dimensions", "mm to ct", "sapphire weight", "ruby weight", "emerald weight", "diamond weight", "estimate weight"),
            synonyms = listOf("calculate gemstone weight", "calculate stone weight", "how much does a gem weigh", "stone weight"),
            abbreviations = listOf("ct", "SG", "mm", "L×W×D"),
            professionalTerms = listOf("shape factor", "bulge correction", "girdle correction", "mounted estimation"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Carats"),
            relatedFeatureIds = listOf("calc.calibrated", "calc.reverse_weight", "calc.cabochon", "calc.parcel"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "calc.cabochon",
            displayName = "Cabochon Weight Estimator",
            alternativeNames = listOf("Dome Stone Weight Calculator", "Cab Weight"),
            description = "Estimate carat weight for round and oval cabochons and double cabochons using geometric dome models",
            keywords = listOf("cabochon", "cab", "dome", "double cabochon", "star sapphire", "opal cabochon", "jade cabochon"),
            synonyms = listOf("cabochon carat weight", "calculate cabochon"),
            abbreviations = listOf("cab", "ct"),
            professionalTerms = listOf("high dome", "low dome", "double cabochon"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Cabochon"),
            relatedFeatureIds = listOf("calc.weight_estimator", "calc.calibrated"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "calc.calibrated",
            displayName = "Calibrated Size & Weight",
            alternativeNames = listOf("Calibrated Gemstone Sizes", "Standard MM to Carat Charts", "Commercial Size Reference"),
            description = "Common calibrated millimeter sizes, published commercial weight tables & gemstone comparisons across 38 gemstones",
            keywords = listOf("calibrated", "mm size", "8x6", "7x5", "6x4", "9x7", "10x8", "oval", "round", "octagon", "melee size", "standard size", "commercial weight"),
            synonyms = listOf("mm to carat chart", "calibrated stone weights", "standard gem sizes", "compare gem weights"),
            abbreviations = listOf("mm", "ct", "cal"),
            professionalTerms = listOf("supplier tolerance", "commercial weight range", "faceted vs cabochon", "Anna Miller 1988"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("Calibrated"),
            relatedFeatureIds = listOf("calc.weight_estimator", "calc.reverse_weight", "calc.parcel"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "calc.reverse_weight",
            displayName = "Reverse Weight Calculator",
            alternativeNames = listOf("Carat to MM Calculator", "Missing Dimension Solver"),
            description = "Estimate expected L × W × D dimensions or solve a missing axis from target carat weight with proportion locks",
            keywords = listOf("reverse weight", "carat to mm", "ct to mm", "missing dimension", "target weight", "find dimensions"),
            synonyms = listOf("size of 1 carat stone", "mm for carat weight", "solve depth"),
            abbreviations = listOf("ct", "mm", "L:W"),
            professionalTerms = listOf("dimension lock", "depth percentage", "proportion reset"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("ReverseWeight"),
            relatedFeatureIds = listOf("calc.weight_estimator", "calc.calibrated"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "calc.parcel",
            displayName = "Melee and Parcel Calculator",
            alternativeNames = listOf("Parcel Weight & Stone Count", "Matched Pair Calculator"),
            description = "Calculate total carat weight across stone groups, matched pairs, or estimate stone count from parcel weight",
            keywords = listOf("melee", "parcel", "stone count", "matched pair", "pavé total", "lot weight", "total carat weight"),
            synonyms = listOf("how many melee stones", "parcel total", "count stones by weight"),
            abbreviations = listOf("tcw", "ctw", "ct"),
            professionalTerms = listOf("matched pair", "multi-group parcel", "sieve melee"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Parcel"),
            relatedFeatureIds = listOf("calc.calibrated", "calc.weight_estimator", "lab.pearl.strand"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Scientific & Practical Calculators ──────────────────────────────
        RegisteredFeature(
            id = "calc.specific_gravity",
            displayName = "Specific Gravity Calculator",
            alternativeNames = listOf("Hydrostatic Density Calculator", "SG Calculator"),
            description = "Calculate hydrostatic specific gravity (weight in air vs water) and match against mineral & gem databases",
            keywords = listOf("specific gravity", "density", "hydrostatic", "weight in air", "weight in water", "archimedes"),
            synonyms = listOf("calculate density", "find sg", "measure specific gravity"),
            abbreviations = listOf("SG", "g/cm³"),
            professionalTerms = listOf("hydrostatic balance", "relative density"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Gravity"),
            relatedFeatureIds = listOf("identify.gemology", "ref.gem_atlas", "calc.weight_estimator"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.birefringence",
            displayName = "Birefringence Calculator",
            alternativeNames = listOf("Double Refraction Calculator", "DR Calculator"),
            description = "Calculate birefringence (DR) from paired refractive index readings and look up matching optical materials",
            keywords = listOf("birefringence", "double refraction", "refractometer", "ri difference", "optic sign"),
            synonyms = listOf("calculate dr", "subtract ri"),
            abbreviations = listOf("DR", "RI", "nε", "nω"),
            professionalTerms = listOf("uniaxial", "biaxial", "anisotropic", "spot reading"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Birefringence"),
            relatedFeatureIds = listOf("calc.ri_lookup", "calc.critical_angle", "identify.gemology"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.critical_angle",
            displayName = "Critical Angle Calculator",
            alternativeNames = listOf("Total Internal Reflection Calculator", "TIR Angle"),
            description = "Calculate the critical angle for total internal reflection between a gemstone and air or immersion medium",
            keywords = listOf("critical angle", "total internal reflection", "snell", "windowing", "pavilion angle", "optics"),
            synonyms = listOf("calculate tir", "light return angle"),
            abbreviations = listOf("TIR", "RI", "θc"),
            professionalTerms = listOf("Snell's law", "boundary medium", "refractive index"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("CriticalAngle"),
            relatedFeatureIds = listOf("calc.birefringence", "calc.ri_lookup"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.ring_size",
            displayName = "Ring Size Converter",
            alternativeNames = listOf("International Ring Size Chart", "US / UK / EU / Japan Ring Size"),
            description = "Convert ring sizes across US/Canada, UK/Australia, EU/ISO, Japan/China, and inside diameter or circumference",
            keywords = listOf("ring size", "finger size", "circumference", "inside diameter", "us to uk", "us to eu", "iso ring"),
            synonyms = listOf("convert ring size", "ring size chart", "ring sizing"),
            abbreviations = listOf("US", "UK", "EU", "ISO", "JP", "mm"),
            professionalTerms = listOf("mandrel size", "inside diameter", "inside circumference"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("RingSize"),
            relatedFeatureIds = listOf("calc.units", "calc.calibrated"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.formula",
            displayName = "Molar Mass Calculator",
            alternativeNames = listOf("Chemical Formula Analyzer", "Molecular Weight Calculator"),
            description = "Parse mineral chemical formulas to compute molar mass and elemental weight percentages",
            keywords = listOf("formula", "molar mass", "molecular weight", "chemistry", "composition", "elements", "stoichiometry"),
            synonyms = listOf("analyze formula", "chemical weight percent", "al2o3"),
            abbreviations = listOf("g/mol", "MW"),
            professionalTerms = listOf("empirical formula", "elemental composition"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Formula"),
            relatedFeatureIds = listOf("ref.periodic_table", "calc.units"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.units",
            displayName = "Unit Converter",
            alternativeNames = listOf("Gemological Unit Converter", "Carat / Gram / Grain / Troy Oz Converter"),
            description = "Convert mass (ct, g, mg, troy oz, dwt, grains, momme), length (mm, in), density, and temperature",
            keywords = listOf("unit converter", "convert units", "grams to carats", "troy ounce", "pennyweight", "dwt", "points", "grains", "millimeters to inches", "temperature"),
            synonyms = listOf("convert weight", "ct to g", "mm to inches", "metal weight conversion"),
            abbreviations = listOf("ct", "g", "mg", "dwt", "ozt", "gr", "mm", "in"),
            professionalTerms = listOf("metric carat = 0.20 g", "troy ounce = 31.1035 g", "pennyweight"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("Units"),
            relatedFeatureIds = listOf("lab.pearl.weight", "calc.ring_size", "calc.weight_estimator"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Identification & Analysis ───────────────────────────────────────
        RegisteredFeature(
            id = "identify.gemology",
            displayName = "Gemstone Identification (Gemology Mode)",
            alternativeNames = listOf("Advanced Identification", "Identify a Gemstone", "Gem ID Engine"),
            description = "Visual-first 7-section diagnostic identification engine matching color, RI, SG, hardness, spectrum, fluorescence & inclusions",
            keywords = listOf("identify", "identification", "gem id", "unknown stone", "what stone", "match properties", "diagnostic", "ruby", "sapphire", "emerald"),
            synonyms = listOf("identify a stone", "identify a gem", "find what gemstone this is"),
            abbreviations = listOf("ID", "RI", "SG", "UV"),
            professionalTerms = listOf("Strict vs Flexible matching", "optic character", "pleochroism", "Chelsea filter"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Identify(modeName = "Gemology"),
            relatedFeatureIds = listOf("identify.mineralogy", "ref.gem_atlas", "calc.specific_gravity", "calc.ri_lookup"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "identify.quick",
            displayName = "Quick Identification",
            alternativeNames = listOf("Fast Stone Identification"),
            description = "Streamlined identification mode prioritizing common visual and physical observations",
            keywords = listOf("quick identify", "fast id", "basic observations"),
            synonyms = listOf("simple stone id"),
            abbreviations = listOf("ID"),
            professionalTerms = listOf("common observations"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Identify(modeName = "Quick"),
            parentFeatureId = "identify.gemology",
            relatedFeatureIds = listOf("identify.gemology", "identify.mineralogy"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "identify.mineralogy",
            displayName = "Mineral Identification (Mineralogy Mode)",
            alternativeNames = listOf("Identify a Mineral Specimen"),
            description = "Physical- and crystallographic-first identification mode tailored to mineral specimens (streak, cleavage, habit, luster, hardness)",
            keywords = listOf("identify mineral", "mineralogy", "streak", "cleavage", "fracture", "crystal habit", "mohs", "specimen id"),
            synonyms = listOf("what mineral is this", "rock identification"),
            abbreviations = listOf("ID"),
            professionalTerms = listOf("crystallographic system", "tenacity", "diaphaneity"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Identify(modeName = "Mineralogy"),
            parentFeatureId = "identify.gemology",
            relatedFeatureIds = listOf("identify.gemology", "ref.mohs", "ref.crystals"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "calc.ri_lookup",
            displayName = "Refractive Index Lookup",
            alternativeNames = listOf("RI Table Lookup", "Optical Candidate Finder"),
            description = "Find candidate gemstones and minerals matching a measured refractive index reading and tolerance",
            keywords = listOf("refractive index", "ri lookup", "refractometer reading", "optical lookup", "1.762", "1.544"),
            synonyms = listOf("search by ri", "find gem by refractive index"),
            abbreviations = listOf("RI", "n"),
            professionalTerms = listOf("over the limit", "OTL", "spot reading"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Tool("Index"),
            relatedFeatureIds = listOf("calc.birefringence", "ref.gem_atlas", "identify.gemology"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.compare_minerals",
            displayName = "Mineral Comparison",
            alternativeNames = listOf("Compare Minerals Side by Side"),
            description = "Compare up to four mineral profiles side by side across physical, optical, and chemical properties",
            keywords = listOf("compare minerals", "side by side minerals", "mineral diff"),
            synonyms = listOf("compare gems", "compare two minerals"),
            abbreviations = listOf(),
            professionalTerms = listOf("side-by-side property matrix"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Tool("Compare"),
            relatedFeatureIds = listOf("ref.gem_atlas", "identify.mineralogy"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),

        // ── Scientific References & Atlases ─────────────────────────────────
        RegisteredFeature(
            id = "ref.gem_atlas",
            displayName = "Gem Property Atlas",
            alternativeNames = listOf("GIA Charts A & B", "Gemstone Property Table"),
            description = "Searchable gemstone property atlas with pinned-column comparison table and direct handoffs to Identify & SG",
            keywords = listOf("gem property atlas", "gia chart", "chart a", "chart b", "property table", "gemstone constants"),
            synonyms = listOf("gemstone chart", "gemology table", "optical constants"),
            abbreviations = listOf("GIA", "RI", "SG"),
            professionalTerms = listOf("Chart A", "Chart B", "optic character", "pleochroism"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.GemPropertyAtlas,
            relatedFeatureIds = listOf("identify.gemology", "calc.ri_lookup", "calc.specific_gravity"),
            editionAvailability = EditionAvailability.PRIVATE_ONLY,
        ),
        RegisteredFeature(
            id = "ref.cut_library",
            displayName = "Diamond Shapes & Cuts",
            alternativeNames = listOf("Classic Diamond Illustrations", "Diamond Cut Archive", "Antique & Historic Cuts", "Side-Profile Diamond Diagrams", "Table Percentage Reference"),
            description = "2,347 diamond illustrations: 50 restored Classic Pinkish Illustrations (with 49 side profiles, default) + 2,297 lossless technical WMF line drawings across Common, Antique & Historic & Specialty cuts",
            keywords = listOf("classic diamond illustrations", "pinkish illustrations", "side profile", "diamond shapes", "diamond cuts", "old mine", "old european", "transitional", "rose cut", "table cut", "single cut", "swiss cut", "asscher", "marquise", "cushion", "pear", "oval", "emerald cut", "princess", "briolette", "mazarin", "peruzzi", "table percentage", "antique cut", "plate i", "plate ii"),
            synonyms = listOf("classic illustrations", "side profile cuts", "antique diamond cuts", "historical cuts", "cut drawings", "facet diagrams"),
            abbreviations = listOf("OMC", "OEC", "RBC", "T%"),
            professionalTerms = listOf("Classic Illustrations", "Side-Profile View", "Old Mine Cut", "Old European Cut", "Transitional Cut", "Double Rose", "Antique Cushion", "Crown view", "Pavilion view"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("CutLibrary"),
            relatedFeatureIds = listOf("lab.inclusion_plotter", "lab.fancy_diamond", "calc.calibrated", "calc.weight_estimator"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "lab.diamond_grading",
            displayName = "Diamond Color (D–Z) & Clarity Reference",
            alternativeNames = listOf("D-Z Diamond Color", "GIA Diamond Clarity FL-I3", "4Cs Reference"),
            description = "23-grade GIA D–Z color scale (5 groups + fluorescence interactions), 11 clarity grades (FL–I3), 5 clarity setting factors & 14 clarity characteristics",
            keywords = listOf("d-z", "d to z", "colorless diamond", "diamond clarity", "fl", "vvs1", "vvs2", "vs1", "vs2", "si1", "si2", "i1", "feather", "pinpoint", "twinning wisp", "4cs", "laser drill"),
            synonyms = listOf("diamond color scale", "vvs1 vs vs1", "diamond clarity chart"),
            abbreviations = listOf("D-Z", "FL", "IF", "VVS", "VS", "SI"),
            professionalTerms = listOf("masterstones", "5 clarity factors", "bearding", "indented natural"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("DiamondGrading"),
            relatedFeatureIds = listOf("lab.inclusion_plotter", "lab.diamond_proportions", "lab.lgd_screening", "lab.fancy_diamond"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.diamond_proportions",
            displayName = "Diamond Proportions & Cut Geometry Analyzer",
            alternativeNames = listOf("Round Brilliant Cut Proportions", "Tolkowsky Cut Calculator"),
            description = "Interactive trigonometric diamond cross-section profile computing crown height %, pavilion depth %, total depth % & leakage/extinction optical balance",
            keywords = listOf("diamond proportions", "crown angle", "pavilion angle", "table percentage", "total depth", "tolkowsky", "fisheye", "nailhead", "culet", "girdle"),
            synonyms = listOf("check diamond proportions", "ideal cut angles", "round brilliant depth"),
            abbreviations = listOf("CA", "PA", "TD%"),
            professionalTerms = listOf("Tolkowsky 1919", "steep/deep", "fisheye leakage", "nailhead extinction"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("DiamondGrading", subtoolId = "subtool:proportions"),
            parentFeatureId = "lab.diamond_grading",
            relatedFeatureIds = listOf("lab.diamond_grading", "ref.cut_library", "history.cut_evolution"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.lgd_screening",
            displayName = "Diamond Types & LGD Screening Workflow",
            alternativeNames = listOf("Natural vs Lab-Grown Diamond Screening", "CVD & HPHT Screening"),
            description = "Interactive Natural vs. HPHT vs. CVD screening disposition engine, 6 Diamond Types (IaA–IIb) & 6 screening instrument technology classes",
            keywords = listOf("lgd", "lab grown diamond", "lab-grown", "cvd screening", "hpht screening", "type iia detector", "diamondview", "tatami strain", "si-v 737", "diamond screening"),
            synonyms = listOf("natural vs lab grown diamond", "cvd vs hpht", "screen melee diamonds"),
            abbreviations = listOf("LGD", "CVD", "HPHT", "FTIR", "PL"),
            professionalTerms = listOf("Type IIa referral", "UV-transparent", "cuboctahedral", "columnar strain"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Tool("DiamondGrading", subtoolId = "subtool:screening"),
            parentFeatureId = "lab.diamond_grading",
            relatedFeatureIds = listOf("lab.diamond_grading", "lab.fancy_diamond", "lab.treatments_synthetics"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.absorption_spectra",
            displayName = "Absorption Spectrum Atlas (400–700 nm)",
            alternativeNames = listOf("Spectroscope Reference", "Gem Absorption Lines", "Visible Spectrum Atlas"),
            description = "30 verified visible-light spectra with interactive Prism vs. Diffraction spectroscope bar, wavelength finder & side-by-side comparison",
            keywords = listOf("spectrum", "spectra", "spectroscope", "absorption", "wavelength", "nm", "653.5", "450 nm", "415 nm", "594 nm", "694 nm", "437 nm", "650 nm dye", "didymium", "prism spectroscope"),
            synonyms = listOf("search absorption line", "gemstone spectrum", "ruby spectrum", "zircon 653.5"),
            abbreviations = listOf("nm", "Cr3+", "Fe2+", "U4+"),
            professionalTerms = listOf("organ-pipe emission", "450 nm iron line", "437 nm jadeite", "didymium lines"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:spectra"),
            relatedFeatureIds = listOf("lab.uv_fluorescence", "lab.refractometer", "ref.gemstone_encyclopedia"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.uv_fluorescence",
            displayName = "UV Fluorescence Atlas (LWUV 365 / SWUV 254)",
            alternativeNames = listOf("LWUV & SWUV Reference", "Luminescence & Phosphorescence Atlas"),
            description = "32 diagnostic LWUV/SWUV & phosphorescence profiles contrasting Natural vs. Synthetic/Treated reactions (Ruby, Sapphire, Diamond, Benitoite, Jadeite, Emerald)",
            keywords = listOf("uv", "fluorescence", "lwuv", "swuv", "365 nm", "254 nm", "phosphorescence", "chalky", "luminescence", "ultraviolet", "benitoite swuv"),
            synonyms = listOf("uv lamp test", "chalky blue swuv", "diamond fluorescence", "type b jade uv"),
            abbreviations = listOf("UV", "LWUV", "SWUV"),
            professionalTerms = listOf("SWUV > LWUV", "iron quenching", "chalky blue-white", "porphyrin red"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:uv"),
            parentFeatureId = "lab.absorption_spectra",
            relatedFeatureIds = listOf("lab.absorption_spectra", "lab.treatments_synthetics"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.refractometer",
            displayName = "Interactive Gemological Refractometer",
            alternativeNames = listOf("Refractometer Trainer", "Shadow Edge & Optic Sign Analyzer"),
            description = "Interactive 1.30–1.81 hemicylinder scale with polarizer 0°/90°, rotation optic-sign solver (SR / Uniaxial ± / Biaxial / Spot / OTL) & live gemstone matcher",
            keywords = listOf("refractometer", "shadow edge", "optic sign", "uniaxial", "biaxial", "spot reading", "hemicylinder", "contact liquid", "otl"),
            synonyms = listOf("read refractometer", "uniaxial negative", "uniaxial positive", "cabochon spot ri"),
            abbreviations = listOf("RI", "DR", "OTL", "nω", "nε"),
            professionalTerms = listOf("shadow edge motion", "contact liquid 1.81", "spot method", "optic sign"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:refractometer"),
            parentFeatureId = "lab.absorption_spectra",
            relatedFeatureIds = listOf("calc.birefringence", "calc.ri_lookup", "identify.gemology"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.spectroscopy_units",
            displayName = "Spectroscopy Unit & Raman Shift Converter",
            alternativeNames = listOf("nm to cm-1 Converter", "Photon Energy eV Converter", "Raman Shift Calculator"),
            description = "Exact CODATA conversion between wavelength (nm), wavenumber (cm⁻¹), photon energy (eV), frequency (THz) & Stokes Raman shift with 10 gemological optical-center presets",
            keywords = listOf("raman", "raman shift", "wavenumber", "cm-1", "photon energy", "ev", "terahertz", "thz", "1332", "532 nm", "785 nm", "gr1", "siv", "nv center"),
            synonyms = listOf("convert nm to cm-1", "convert wavelength to ev", "diamond raman peak"),
            abbreviations = listOf("nm", "cm⁻¹", "eV", "THz", "PL"),
            professionalTerms = listOf("Stokes shift", "zero-phonon line", "CODATA constants"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:raman"),
            parentFeatureId = "lab.absorption_spectra",
            relatedFeatureIds = listOf("lab.absorption_spectra", "lab.uv_fluorescence", "lab.lgd_screening"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.origins_atlas",
            displayName = "Gemstone Origins & Provenance Atlas",
            alternativeNames = listOf("World Gemstone Deposits", "Power of Provenance Checklist", "Origin Comparison"),
            description = "36 classic & modern deposits (Mogok, Kashmir, Muzo, Montepuez, Kafubu, Merelani, Nishapur) with geology, inclusions, chemistry, origin limitations & provenance audit",
            keywords = listOf("origin", "origins", "deposit", "locality", "mogok", "montepuez", "kashmir", "muzo", "kafubu", "panjshir", "ilakaka", "merelani", "lightning ridge", "welo", "nishapur", "badakhshan", "golconda", "provenance", "paperwork"),
            synonyms = listOf("where do rubies come from", "mogok vs mozambique", "colombian vs zambian emerald", "provenance checklist"),
            abbreviations = listOf("LA-ICP-MS", "EDXRF"),
            professionalTerms = listOf("marble-hosted", "basalt-hosted", "Gondwana overlap", "three-phase inclusions", "Power of Provenance"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("OriginsPhenomena"),
            relatedFeatureIds = listOf("ref.optical_phenomena", "ref.trade_color_terms", "ref.gemstone_encyclopedia"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.optical_phenomena",
            displayName = "Optical Phenomena Atlas",
            alternativeNames = listOf("Asterism & Chatoyancy", "Color Change & Play-of-Color", "Gemstone Light Phenomena"),
            description = "14 documented optical phenomena (Asterism, Chatoyancy, Color Change, Play-of-Color, Adularescence, Labradorescence, Aventurescence, Orient, Dispersion, Pleochroism, Tenebrescence) with visual diagrams",
            keywords = listOf("asterism", "star ruby", "star sapphire", "chatoyancy", "cats eye", "cat's eye", "color change", "alexandrite effect", "play of color", "opalescence", "adularescence", "labradorescence", "aventurescence", "orient", "iridescence", "schiller", "tenebrescence", "optical phenomenon", "phenomena"),
            synonyms = listOf("why do star sapphires have stars", "how does opal play of color work", "milk and honey"),
            abbreviations = listOf(),
            professionalTerms = listOf("Bragg diffraction", "Bøggild lamellae", "silk scattering", "Cauchy dispersion"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("OriginsPhenomena", subtoolId = "subtool:phenomena"),
            parentFeatureId = "ref.origins_atlas",
            relatedFeatureIds = listOf("ref.origins_atlas", "ref.optics", "ref.gemstone_encyclopedia"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.treatments_synthetics",
            displayName = "Treatments & Enhancement Codes",
            alternativeNames = listOf("AGTA Enhancement Codes", "CIBJO Disclosure Builder", "Emerald Fillers Triage"),
            description = "18 AGTA/CIBJO/LMHC enhancement codes, disclosure builder, Emerald oil vs. Opticon/ExCel filler triage & treatment care warnings",
            keywords = listOf("treatment", "treatments", "enhancement", "agta code", "cibjo", "disclosure", "emerald oil", "cedarwood", "opticon", "excel", "permasafe", "lead glass", "beryllium diffusion", "hpht", "irradiation", "type b jade", "fracture filling"),
            synonyms = listOf("emerald fillers", "oil vs resin", "decode enhancement code", "gemstone treatment disclosure"),
            abbreviations = listOf("AGTA", "CIBJO", "LMHC", "CE", "HPHT", "F1", "F2", "F3"),
            professionalTerms = listOf("flash effect", "lattice diffusion", "Special Care", "lead-glass composite"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("TreatmentsSynthetics"),
            relatedFeatureIds = listOf("lab.separation_assistant", "ref.gemstone_encyclopedia", "ref.trade_color_terms"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.separation_assistant",
            displayName = "Natural vs. Synthetic & Simulant Separation",
            alternativeNames = listOf("Synthetic Separation Assistant", "Simulant & Doublet Identifier"),
            description = "Evaluate curved striae, gas bubbles, flux veils, chevron zoning, doubling & UV clues across 14 synthetic growth processes & simulants",
            keywords = listOf("synthetic", "simulant", "verneuil", "flame fusion", "flux", "hydrothermal", "czochralski", "cvd", "hpht diamond", "moissanite", "cubic zirconia", "doublet", "triplet", "curved striae", "gas bubbles", "nail head spicule"),
            synonyms = listOf("natural vs synthetic", "spot fake gem", "synthetic ruby", "synthetic emerald", "garnet topped doublet"),
            abbreviations = listOf("CVD", "HPHT", "GTD", "CZ", "ADR"),
            professionalTerms = listOf("curved striae", "chevron zoning", "tabby extinction", "lizard-skin opal"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Tool("TreatmentsSynthetics", subtoolId = "subtool:separation"),
            parentFeatureId = "lab.treatments_synthetics",
            relatedFeatureIds = listOf("lab.treatments_synthetics", "ref.gemstone_encyclopedia", "identify.gemology"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.gemstone_encyclopedia",
            displayName = "Gemstone Encyclopedia & Comparison",
            alternativeNames = listOf("Gemstone Reference", "Compare Gemstones", "Gemstone Care Advisor"),
            description = "91 verified gemstone species & varieties with RI/SG/Mohs filtering, side-by-side 4-stone separation & bench care rules",
            keywords = listOf("gemstone encyclopedia", "gem encyclopedia", "ruby", "sapphire", "emerald", "alexandrite", "tanzanite", "tsavorite", "demantoid", "paraiba", "spinel", "opal", "jadeite", "nephrite", "peridot", "zircon", "benitoite", "compare gemstones", "ultrasonic safe", "gem care"),
            synonyms = listOf("gemstone guide", "compare ruby and spinel", "gemstone durability", "can I put emerald in ultrasonic"),
            abbreviations = listOf("RI", "DR", "SG"),
            professionalTerms = listOf("look-alike separation", "ultrasonic safety", "cleavage risk", "clarity type"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("GemstoneEncyclopedia"),
            relatedFeatureIds = listOf("ref.trade_color_terms", "identify.gemology", "calc.calibrated", "ref.gem_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.gemstone_comparison",
            displayName = "Side-by-Side Gemstone Comparison",
            alternativeNames = listOf("Compare Gems", "Look-Alike Separation Matrix"),
            description = "Compare up to 4 gemstones side by side with automated RI/SG/optic/durability separation diagnostics & curated look-alike presets",
            keywords = listOf("compare ruby", "compare emerald", "compare sapphire", "compare jade", "compare diamond moissanite", "look-alike", "separation"),
            synonyms = listOf("ruby vs spinel", "emerald vs tsavorite", "jadeite vs nephrite", "diamond vs moissanite"),
            abbreviations = listOf("SR", "DR", "RI", "SG"),
            professionalTerms = listOf("diagnostic separator", "RI overlap", "SG separation"),
            category = FeatureCategory.IDENTIFICATION,
            destination = UniversalDestination.Tool("GemstoneEncyclopedia", subtoolId = "subtool:compare"),
            parentFeatureId = "ref.gemstone_encyclopedia",
            relatedFeatureIds = listOf("ref.gemstone_encyclopedia", "identify.gemology"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.trade_color_terms",
            displayName = "Gemstone Trade Color Terminology Atlas",
            alternativeNames = listOf("Trade Color Terms", "Gemstone Color Nomenclature", "Pigeon's Blood & Royal Blue Guide"),
            description = "16 documented trade color terms (Pigeon's Blood, Royal Blue, Cornflower Blue, Kashmir Blue, Padparadscha, Paraíba, Mandarin, Santa Maria, Jedi, Tsavorite, Imperial Jade/Topaz, Neon, Peacock, Muzo Green) with lab criteria, origin limits & ethics",
            keywords = listOf("pigeon blood", "pigeons blood", "royal blue", "cornflower", "kashmir blue", "padparadscha", "paraiba", "mandarin", "santa maria", "jedi", "tsavorite", "imperial jade", "imperial topaz", "neon", "peacock", "muzo green", "trade color"),
            synonyms = listOf("gemstone trade color terms", "color callouts", "ssef criteria", "gubelin criteria", "lmhc"),
            abbreviations = listOf("LMHC", "SSEF", "GRS", "CIBJO"),
            professionalTerms = listOf("ko-twe", "cuprian elbaite", "Type A jadeite", "beryllium diffusion", "origin limitations"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("TradeColorTerms"),
            relatedFeatureIds = listOf("ref.color_lab", "lab.fancy_diamond", "lab.pearl", "maps.explorer", "ref.dictionary"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.color_lab",
            displayName = "Hue, Tone and Saturation",
            alternativeNames = listOf("ColorLab", "Gemstone Color Reference", "Optical Color Contexts", "Cut Optics Simulator"),
            description = "Perceptual CIE/OKLCH/Display P3 31-hue, Tone 0–10 & Saturation 1–6 ColorLab with watertight 7-cut facet optics, Munsell N6 surround, live CIEDE2000 ΔE00 comparison & Copy Summary / Full Telemetry",
            keywords = listOf("hue", "tone", "saturation", "color reference", "colorlab", "gemstone color", "pleochroism", "absorption", "ciede2000", "delta e", "munsell n6", "display p3", "oklch", "cut optics", "windowing", "extinction", "31 hues", "copy telemetry", "cielab"),
            synonyms = listOf("color grading reference", "color wheel", "gem color", "copy color telemetry"),
            abbreviations = listOf("HTS"),
            professionalTerms = listOf("hue", "tone", "saturation", "pleochroism", "dichroism"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("ColorReference"),
            relatedFeatureIds = listOf("lab.fancy_diamond", "lab.pearl.color_shapes", "ref.dictionary"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "ref.dictionary",
            displayName = "Gem & Mineral Dictionary",
            alternativeNames = listOf("Gemological Glossary", "Scientific Terminology Dictionary"),
            description = "Offline searchable dictionary of gemological & mineralogical terms, trade misnomers, treatments, elements, and citations",
            keywords = listOf("dictionary", "glossary", "definition", "terminology", "meaning", "what does", "misnomer", "trade term"),
            synonyms = listOf("look up term", "define term", "gem glossary"),
            abbreviations = listOf("dict"),
            professionalTerms = listOf("misnomer", "variety", "species", "inclusion", "fracture filling", "hallmark", "karat"),
            category = FeatureCategory.DICTIONARY_TERMINOLOGY,
            destination = UniversalDestination.Tool("Glossary"),
            relatedFeatureIds = listOf("ref.optics", "lab.fancy_diamond", "lab.pearl"),
            editionAvailability = EditionAvailability.PRIVATE_ENRICHED,
        ),
        RegisteredFeature(
            id = "ref.optics",
            displayName = "Optical Properties Reference",
            alternativeNames = listOf("Optical Terminology", "Gem Optics Glossary"),
            description = "Focused offline reference of optical properties, refraction, dispersion, pleochroism, and phenomena terminology",
            keywords = listOf("optical properties", "optics", "dispersion", "asterism", "chatoyancy", "adularescence", "labradorescence", "interference"),
            synonyms = listOf("optical glossary", "light phenomena"),
            abbreviations = listOf("RI", "DR"),
            professionalTerms = listOf("isotropic", "anisotropic", "uniaxial", "biaxial", "play of color"),
            category = FeatureCategory.DICTIONARY_TERMINOLOGY,
            destination = UniversalDestination.Tool("Optics"),
            relatedFeatureIds = listOf("calc.birefringence", "calc.critical_angle", "ref.dictionary"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.mohs",
            displayName = "Mohs Hardness Scale",
            alternativeNames = listOf("Hardness Scale 1–10", "Scratch Hardness Reference"),
            description = "Interactive 10-step Mohs hardness scale linking reference minerals from Talc (1) to Diamond (10)",
            keywords = listOf("mohs", "hardness", "scratch hardness", "talc", "corundum", "diamond", "quartz", "topaz"),
            synonyms = listOf("hardness chart", "gem durability"),
            abbreviations = listOf("H"),
            professionalTerms = listOf("Mohs scale", "relative scratch resistance"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("Mohs"),
            relatedFeatureIds = listOf("identify.mineralogy", "ref.crystals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.periodic_table",
            displayName = "Periodic Table of Elements",
            alternativeNames = listOf("Elements & Chromophores", "118 Chemical Elements"),
            description = "Browse all 118 elements, atomic weights, and discover minerals by chemical composition",
            keywords = listOf("periodic table", "elements", "atomic weight", "chromophore", "chromium", "iron", "copper", "vanadium", "beryllium", "gold", "platinum"),
            synonyms = listOf("chemistry table", "element lookup"),
            abbreviations = listOf("Cr", "Fe", "Cu", "V", "Au", "Pt", "Ag"),
            professionalTerms = listOf("transition metal chromophore", "atomic number"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("Elements"),
            relatedFeatureIds = listOf("calc.formula", "ref.crystals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.crystals",
            displayName = "Crystal Systems",
            alternativeNames = listOf("Crystallography & Unit Cells", "7 Crystal Systems"),
            description = "Compare the seven crystal systems, axial relationships, symmetry, and linked mineral examples",
            keywords = listOf("crystal systems", "crystallography", "cubic", "isometric", "hexagonal", "trigonal", "tetragonal", "orthorhombic", "monoclinic", "triclinic", "unit cell"),
            synonyms = listOf("crystal shapes", "crystal symmetry"),
            abbreviations = listOf(),
            professionalTerms = listOf("Bravais lattice", "axial angles", "isometric"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("Crystals"),
            relatedFeatureIds = listOf("identify.mineralogy", "ref.mohs"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Jewelry History Atlas & Cut Evolution (v0.7.3) ──────────────────
        RegisteredFeature(
            id = "history.jewelry_atlas",
            displayName = "Jewelry History Atlas",
            alternativeNames = listOf("Antique & Period Jewelry Atlas", "Jewelry Eras Timeline", "Global Jewelry Traditions"),
            description = "Interactive timeline, 42 Western & parallel global periods (Egypt, Persia, India, Ottoman, China, Japan, Georgian, Victorian, Art Deco, Retro), comparison & houses",
            keywords = listOf("jewelry history", "antique jewelry", "vintage jewelry", "estate jewelry", "georgian", "victorian", "edwardian", "art deco", "art nouveau", "belle epoque", "retro", "renaissance", "byzantine", "egyptian", "persian", "mughal", "ottoman", "chinese jade", "japanese", "1920s", "1930s", "1940s", "1800s"),
            synonyms = listOf("jewelry from the 1920s", "period jewelry", "jewelry eras", "history of jewelry", "revival jewelry"),
            abbreviations = listOf(),
            professionalTerms = listOf("Archaeological Revival", "Gothic Revival", "Egyptian Revival", "Arts & Crafts", "Kundan", "Meenakari", "Plique-à-jour", "Guilloché", "Millegrain"),
            category = FeatureCategory.JEWELRY_HISTORY,
            destination = UniversalDestination.Tool("JewelryHistory"),
            relatedFeatureIds = listOf("history.cut_evolution", "history.mourning", "history.houses", "ref.cut_library"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "history.cut_evolution",
            displayName = "Historical Diamond Cut Evolution",
            alternativeNames = listOf("Evolution of Diamond Cuts", "Antique Cut Timeline"),
            description = "10 chronological diamond cutting stages from Point & Table cuts to Rose, Mazarin, Peruzzi, Old Mine, Old European, Transitional & Modern Brilliants",
            keywords = listOf("cut evolution", "diamond history", "point cut", "table cut", "mazarin", "peruzzi", "old mine history", "old european history", "tolkowsky"),
            synonyms = listOf("history of diamond cuts", "how diamond cuts evolved"),
            abbreviations = listOf("OMC", "OEC"),
            professionalTerms = listOf("open culet", "high crown", "Tolkowsky 1919", "step cuts"),
            category = FeatureCategory.JEWELRY_HISTORY,
            destination = UniversalDestination.Tool("JewelryHistory", subtoolId = "subtool:cuts"),
            parentFeatureId = "history.jewelry_atlas",
            relatedFeatureIds = listOf("ref.cut_library", "history.jewelry_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "history.mourning",
            displayName = "Mourning & Sentimental Jewelry",
            alternativeNames = listOf("Victorian Mourning Jewelry", "Hairwork & Jet Reference"),
            description = "Filtered historical guide to Georgian & Victorian mourning rings, hairwork, Whitby jet, lover's eyes, acrostic jewels & memento mori",
            keywords = listOf("mourning", "sentimental", "hairwork", "whitby jet", "gutta-percha", "lover's eye", "acrostic", "regard", "memento mori"),
            synonyms = listOf("hair jewelry", "memorial jewelry"),
            abbreviations = listOf(),
            professionalTerms = listOf("Whitby jet", "sepia ivory miniature", "cannetille"),
            category = FeatureCategory.JEWELRY_HISTORY,
            destination = UniversalDestination.Tool("JewelryHistory", subtoolId = "subtool:mourning"),
            parentFeatureId = "history.jewelry_atlas",
            relatedFeatureIds = listOf("history.jewelry_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "history.houses",
            displayName = "Important Jewelry Houses & Designers",
            alternativeNames = listOf("Signed Jewelry Houses", "Historic Jewelers"),
            description = "14 factual historical profiles of influential houses (Castellani, Giuliano, Tiffany, Lalique, Fabergé, Cartier, Van Cleef & Arpels, Boucheron, Chaumet, Bulgari, Winston, Belperron, Boivin, Webb)",
            keywords = listOf("castellani", "giuliano", "tiffany", "lalique", "faberge", "cartier", "van cleef", "boucheron", "chaumet", "bulgari", "harry winston", "belperron", "boivin", "david webb", "signed jewelry"),
            synonyms = listOf("jewelry designers", "famous jewelers", "maison"),
            abbreviations = listOf("VCA"),
            professionalTerms = listOf("Mystery Set", "Tutti Frutti", "Winston Cluster", "Etruscan granulation"),
            category = FeatureCategory.JEWELRY_HISTORY,
            destination = UniversalDestination.Tool("JewelryHistory", subtoolId = "subtool:houses"),
            parentFeatureId = "history.jewelry_atlas",
            relatedFeatureIds = listOf("history.jewelry_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        RegisteredFeature(
            id = "history.period_assistant",
            displayName = "Jewelry Period Identification Assistant",
            alternativeNames = listOf("Antique Jewelry Identifier", "Period & Revival Examination Assistant"),
            description = "Record metal, hallmark, gem-cut, setting, enamel, motif, clasp & repair clues to evaluate candidate periods, revivals & composite assemblies without invented percentages",
            keywords = listOf("identify jewelry period", "date antique jewelry", "jewelry authentication", "revival check", "composite jewelry", "c-clasp", "trombone clasp", "closed back", "millegrain"),
            synonyms = listOf("what era is this ring", "how old is this jewelry", "identify antique piece", "period id"),
            abbreviations = listOf(),
            professionalTerms = listOf("anachronism detection", "married piece", "later alteration", "component examination"),
            category = FeatureCategory.JEWELRY_HISTORY,
            destination = UniversalDestination.Tool("PeriodAssistant"),
            relatedFeatureIds = listOf("history.jewelry_atlas", "history.cut_evolution", "ref.cut_library"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "maps.explorer",
            displayName = "Interactive Knowledge Map Explorer",
            alternativeNames = listOf("Mind Map Explorer", "Gemology & Jewelry Mind Maps"),
            description = "Interactive visual graph & collapsible tree explorer for all 12 original Mermaid mind maps & timelines (748 searchable nodes) with canonical MineralAtlas links",
            keywords = listOf("mind map", "mind maps", "knowledge map", "knowledge graph", "visual map", "mermaid", "emerald fillers map", "provenance map", "diamond dilemma", "ruby guide map", "sapphire map"),
            synonyms = listOf("explore mind maps", "interactive mind map", "concept map", "study map"),
            abbreviations = listOf(),
            professionalTerms = listOf("hierarchical knowledge graph", "canonical links"),
            category = FeatureCategory.KNOWLEDGE_MAPS,
            destination = UniversalDestination.Tool("KnowledgeMaps"),
            relatedFeatureIds = listOf("history.jewelry_atlas", "pub.research"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Colored Stone Clarity, Cutting Quality & Inclusion Plotter (v0.8.2) ──
        RegisteredFeature(
            id = "lab.colored_stone_clarity",
            displayName = "Colored Stone Clarity Types (Type I / II / III)",
            alternativeNames = listOf("Gemstone Clarity Types", "Type I Type II Type III Clarity", "Colored Stone Clarity Lab"),
            description = "GIA colored gemstone clarity classification across 63 mapped gemstones with VVS, VS, SI and I expectations",
            keywords = listOf("type i", "type ii", "type iii", "clarity type", "colored stone clarity", "eye clean", "emerald clarity", "aquamarine clarity", "ruby clarity", "jardin"),
            synonyms = listOf("clarity types for colored stones", "what clarity type is emerald", "gemstone clarity guide"),
            abbreviations = listOf("VVS", "VS", "SI", "I1"),
            professionalTerms = listOf("Type I usually eye-clean", "Type II normally included", "Type III almost always included", "jardin"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("ColoredStoneClarity"),
            relatedFeatureIds = listOf("lab.cutting_quality", "lab.inclusion_plotter", "ref.gemstone_encyclopedia"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.cutting_quality",
            displayName = "Colored Stone Cutting Quality Evaluator",
            alternativeNames = listOf("Windowing & Extinction Evaluator", "Native Cut vs Precision Cut"),
            description = "Interactive face-up optical return simulator evaluating windowing %, extinction %, pavilion bulge, symmetry, and polish",
            keywords = listOf("windowing", "extinction", "pavilion bulge", "cutting quality", "native cut", "commercial cut", "precision cut", "bow tie", "light return"),
            synonyms = listOf("evaluate gemstone cut", "check windowing and extinction", "colored stone cut quality"),
            abbreviations = listOf("TIR"),
            professionalTerms = listOf("critical angle windowing", "pavilion bulge", "weight retention native cut", "optical return"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("ColoredStoneClarity", subtoolId = "subtool:cutting"),
            parentFeatureId = "lab.colored_stone_clarity",
            relatedFeatureIds = listOf("lab.colored_stone_clarity", "calc.critical_angle", "calc.weight_estimator"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.inclusion_plotter",
            displayName = "Gemstone & Diamond Inclusion Plotter",
            alternativeNames = listOf("Diamond Inclusion Plotter", "Colored Stone Inclusion Plotter", "Crown, Pavilion & Side-Profile Plotter", "Interactive Clarity Plot"),
            description = "Unified Diamond, Colored Gemstone & Custom plotter with 2,270 vector cut templates (446 verified C+P pairs), 50 Classic Pinkish Illustrations (49 side profiles), 14 built-in templates, 26 GIA DDG-11 symbols, 10 drawing tools, grouping, Undo/Redo & PNG/SVG/PDF export",
            keywords = listOf("inclusion plotter", "diamond plotter", "plot diamond", "plot inclusions", "side profile plot", "classic pinkish template", "inclusion diagram", "crown pavilion plot", "feather", "crystal", "pinpoint", "cloud", "twinning wisp", "bearded girdle", "silk", "fingerprint", "cavity", "chip", "blemish", "export pdf plot", "export svg plot"),
            synonyms = listOf("draw inclusions", "map diamond inclusions", "map gemstone inclusions", "plot emerald inclusions", "clarity plot", "use cut as plotting template"),
            abbreviations = listOf("PNG", "SVG", "PDF", "LDH", "ILD"),
            professionalTerms = listOf("red internal inclusion", "green external blemish", "red-green surface reaching", "crown and pavilion plot", "verified crown pavilion pair"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("InclusionPlotter"),
            relatedFeatureIds = listOf("lab.examination_workbench", "lab.diamond_grading", "lab.colored_stone_clarity", "ref.cut_library", "lab.treatments_synthetics"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.examination_workbench",
            displayName = "Unified Professional Examination Workbench",
            alternativeNames = listOf("Examination Dossier", "Condition & Provenance Workbench", "Shared Jewelry Record", "Inventory & Damage Log", "Structured Color Grading"),
            description = "Shared Jewelry Record (SQLite v3), Structured Color & Cut-Optics Grading Sheet, multi-gemstone & multi-metal dossiers, Appraisal Companion, condition/damage/repairs, provenance, attachments, reviewed C04/C06 exports & AES-256-GCM encrypted backup",
            keywords = listOf("workbench", "examination", "dossier", "shared jewelry record", "condition report", "damage log", "repairs", "alterations", "provenance", "appraisal worksheet", "inventory record", "export pdf report", "json backup", "observed signature", "purity stamp", "structured color grading", "color grading sheet", "cut optics"),
            synonyms = listOf("create examination report", "document jewelry condition", "record provenance", "multi stone worksheet", "backup dossiers"),
            abbreviations = listOf("PDF", "JSON", "SKU", "TCW"),
            professionalTerms = listOf("Observed vs Measured", "condition tier", "retipping", "reshanking", "user-supplied provenance", "reviewed export"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("ExaminationWorkbench"),
            relatedFeatureIds = listOf("lab.appraisal_companion", "lab.dealer_workbench", "lab.trade_disclosure", "lab.inclusion_plotter", "lab.precious_metals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.opal_lab",
            displayName = "Opal Laboratory",
            alternativeNames = listOf("Opal Classification Lab", "Hydrophane Opal Guide", "Play-of-Color Lab"),
            description = "Dual-layer Opal-A/CT/C vs. commercial classification, ASTM D1535 N1–N9 neutral body tone guide on Munsell N6 mat, play-of-color vs. matrix pattern guard, hydrophane safety & assembled doublet/triplet schematics",
            keywords = listOf("opal", "opal lab", "hydrophane", "play of color", "body tone", "n1 n9", "astm d1535", "munsell n6", "boulder opal", "black opal", "doublet", "triplet", "crazing", "harlequin", "pinfire", "opal-a", "opal-ct"),
            synonyms = listOf("classify opal", "check hydrophane opal", "opal doublet triplet", "opal body tone scale"),
            abbreviations = listOf("POC", "N1-N9", "LMHC"),
            professionalTerms = listOf("Opal-A", "Opal-CT", "Opal-C", "hydrophane", "play-of-color", "matrix pattern", "body tone"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("OpalLab"),
            relatedFeatureIds = listOf("lab.trade_disclosure", "lab.treatments_synthetics", "ref.origins_atlas", "calc.cabochon"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.trade_disclosure",
            displayName = "Trade Disclosure & Misnomer Checker",
            alternativeNames = listOf("FTC Jewelry Disclosure Checker", "Gemstone Misnomer Checker", "Treatment Contradiction Review"),
            description = "U.S. FTC 16 CFR Part 23 advisory disclosure review, treatment vs. description contradiction detection & gemstone, pearl, and precious metal misnomer warnings",
            keywords = listOf("disclosure", "ftc", "misnomer", "smoky topaz", "majorca", "vermeil", "rhodium", "untreated", "unheated", "hollow gold", "composite", "trade wording", "nomenclature"),
            synonyms = listOf("check jewelry description", "verify disclosure wording", "detect treatment contradiction", "check misnomers"),
            abbreviations = listOf("FTC", "16 CFR 23"),
            professionalTerms = listOf("FTC Jewelry Guides", "treatment disclosure", "misnomer", "composite disclosure", "vermeil"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("TradeDisclosure"),
            relatedFeatureIds = listOf("lab.treatments_synthetics", "lab.examination_workbench", "lab.opal_lab", "ref.dictionary"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.dealer_workbench",
            displayName = "Dealer Inventory, Memo & Consignment Workbench",
            alternativeNames = listOf("Memo & Consignment Ledger", "Jewelry Inventory Manager", "Ownership & Custody Tracker", "Colored Stone Valuation Ledger"),
            description = "Unified offline dealer workbench on Shared Jewelry Record (SQLite v3): stock tracking, incoming/outgoing memo & consignment, partial sale/return reconciliation, ownership vs. custody, integer-minor-unit settlements & private Colored-Stone Valuation Ledger",
            keywords = listOf("dealer", "inventory", "memo", "consignment", "parcel", "custody", "ownership", "settlement", "commission", "sku", "reconciliation", "partial sale", "partial return", "colored stone valuation", "valuation ledger", "price bracket", "adjustment rule", "calibrated mm"),
            synonyms = listOf("track jewelry memo", "manage consignment stock", "record partial parcel sale", "track custody"),
            abbreviations = listOf("SKU", "MCT"),
            professionalTerms = listOf("incoming memo", "outgoing memo", "consignment settlement", "ownership vs custody", "parcel reconciliation"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("DealerWorkbench"),
            relatedFeatureIds = listOf("lab.examination_workbench", "lab.trade_credit", "lab.brokerage_contract", "calc.diamond_price_calculator", "lab.trade_disclosure"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.trade_credit",
            displayName = "Trade Credit & Counterparty Risk",
            alternativeNames = listOf("Counterparty Credit Ledger", "Receivables & Memo Exposure", "Trade Aging Calculator"),
            description = "Checked-integer counterparty exposure ledger with historical as-of reconstruction, aging buckets, partial memo-to-invoice conversion without double counting, and separate multi-currency totals",
            keywords = listOf("trade credit", "counterparty", "exposure", "credit limit", "aging", "receivables", "overdue", "memo conversion", "credit hold", "payment ledger"),
            synonyms = listOf("track counterparty exposure", "check credit limit", "convert memo to invoice", "calculate receivables aging"),
            abbreviations = listOf("AR", "B2B"),
            professionalTerms = listOf("as-of historical exposure", "memo-to-invoice conversion", "aging buckets", "credit hold status", "checked integer minor units"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("TradeCredit"),
            relatedFeatureIds = listOf("lab.dealer_workbench", "lab.brokerage_contract", "lab.aml_kyc_companion", "lab.examination_workbench"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.brokerage_contract",
            displayName = "Brokerage & Trade Contract",
            alternativeNames = listOf("Commission & Split Calculator", "Multi-Broker Deal Sheet", "Trade Settlement Ledger"),
            description = "Operational jewelry brokerage calculator with flat, progressive, and whole-amount commission tiers, deterministic largest-remainder multi-broker splits, and evidence-reconciled settlement",
            keywords = listOf("brokerage", "commission", "broker split", "co-broker", "settlement", "trade contract", "progressive tier", "whole amount tier", "escrow", "net proceeds"),
            synonyms = listOf("calculate broker commission", "split brokerage payout", "reconcile deal settlement", "tiered commission"),
            abbreviations = listOf("BP"),
            professionalTerms = listOf("largest-remainder allocation", "progressive commission tier", "whole-amount commission tier", "evidence-reconciled settlement", "non-legal operational summary"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("BrokerageContract"),
            relatedFeatureIds = listOf("lab.dealer_workbench", "lab.trade_credit", "lab.aml_kyc_companion", "lab.trade_disclosure"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.aml_kyc_companion",
            displayName = "AML / KYC Dealer Compliance Workbench",
            alternativeNames = listOf("AML / KYC Organizational Companion", "KYC Checklist Companion", "Blank Branded KYC PDF Forms", "Dealer Profile & Compliance Forms"),
            description = "Offline zero-PII dealer compliance workbench: 4 Dealer-Branded Blank PDF forms, B2B/Retail scenario checklists with hard-lock gating, split-tender & user-defined rolling thresholds, immutable SQLite v4 snapshots with expiry alerts, sensitive clipboard audit snippets & Reviewed PDF/JSON exports",
            keywords = listOf("aml", "kyc", "due diligence", "beneficial owner", "ubo", "verification checklist", "encrypted vault", "compliance organizer", "counterparty review", "blank pdf forms", "dealer profile", "split tender", "rolling threshold", "form 8300", "pep", "audit snippet"),
            synonyms = listOf("organize kyc checklist", "track counterparty documents", "review high value transaction checklist", "generate blank kyc pdf", "b2b trading partner form"),
            abbreviations = listOf("AML", "KYC", "UBO", "EDD", "PEP"),
            professionalTerms = listOf("beneficial ownership checklist", "encrypted vault reference", "scoped session access", "user-defined review threshold", "split-tender multi-rail", "immutable compliance snapshot"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("AmlKycCompanion"),
            relatedFeatureIds = listOf("lab.trade_credit", "lab.brokerage_contract", "lab.dealer_workbench", "lab.trade_disclosure"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.multi_lab_comparator",
            displayName = "Multi-Lab Report Comparator",
            alternativeNames = listOf("Lab Report Comparison", "Certificate Diff Tool", "Gemological Report Comparator"),
            description = "Side-by-side structured gemological report comparison preserving verbatim observation states (Observed, Negative Finding, Opinion, Not Reported) with user-defined tolerance parameters and revision lineage",
            keywords = listOf("multi-lab", "lab report", "certificate comparison", "compare reports", "origin difference", "treatment difference", "weight variance", "report revision"),
            synonyms = listOf("compare two lab reports", "check certificate differences", "compare origin opinions"),
            abbreviations = listOf("GIA", "SSEF", "Gubelin", "AGL"),
            professionalTerms = listOf("verbatim observation state", "composite report identity", "origin opinion divergence", "user-defined weight tolerance"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("MultiLabComparator"),
            relatedFeatureIds = listOf("lab.examination_workbench", "lab.trade_disclosure", "lab.treatments_synthetics", "ref.origins_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.advanced_spectroscopy",
            displayName = "Advanced Spectroscopy Companion (7 Modalities)",
            alternativeNames = listOf("Raman FTIR PL Spectroscopy", "Local Spectrum Importer", "LIBS EDXRF XRD Reference"),
            description = "Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF & XRD reference bands, COD crystal metadata, instrument advisor & local spectrum importer with modality-specific axis validation",
            keywords = listOf("ftir", "raman", "photoluminescence", "uv-vis-nir", "libs", "edxrf", "xrd", "import spectrum", "siv", "3309", "cod cif", "local maxima"),
            synonyms = listOf("plot local spectrum", "check diamond ftir type", "spectroscopy instrument advisor"),
            abbreviations = listOf("FTIR", "PL", "LIBS", "EDXRF", "XRD", "COD"),
            professionalTerms = listOf("anti-Stokes Raman shift", "SiV doublet", "Type IIa FTIR", "unfiltered local maxima", "Bragg 2-theta"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:advanced"),
            parentFeatureId = "lab.absorption_spectra",
            relatedFeatureIds = listOf("lab.absorption_spectra", "lab.spectroscopy_units", "lab.examination_workbench"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.appraisal_companion",
            displayName = "Professional Appraisal Companion",
            alternativeNames = listOf("Appraisal Documentation Worksheet", "Valuation & Market Evidence Log", "Reviewed Export Policy"),
            description = "Structured appraisal assignment metadata, intended use/users, scope, dates, limiting conditions, market comparables, human-entered valuation snapshots & reviewed redacted exports",
            keywords = listOf("appraisal", "valuation", "market evidence", "comparable", "intended use", "effective date", "limiting conditions", "reviewed export", "encrypted backup"),
            synonyms = listOf("prepare appraisal documentation", "log comparable sales", "export redacted client report"),
            abbreviations = listOf("RRV", "FMV"),
            professionalTerms = listOf("effective date", "scope of work", "limiting conditions", "market comparables", "human-entered valuation"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("ExaminationWorkbench", subtoolId = "appraisal"),
            parentFeatureId = "lab.examination_workbench",
            relatedFeatureIds = listOf("lab.examination_workbench", "lab.trade_disclosure", "lab.dealer_workbench"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Precious Metals & Professional Jeweler's Laboratory (v0.8.3 — 60 Calculators) ──
        RegisteredFeature(
            id = "lab.precious_metals",
            displayName = "Precious Metals & Alloy Calculators (15 Tools)",
            alternativeNames = listOf("Gold Value Calculator", "Karat & Fineness Converter", "Alloy Dilution & Enrichment", "Scrap & Refining Calculator", "Solder Composition"),
            description = "15 validated calculators: metal value, karat/millesimal/zolotnik/loth, pure content, alloy prep/dilution/enrichment, mixed karat, density, replacement, scrap, refining, net metal, offer & solder",
            keywords = listOf("gold value", "18k gold", "14k gold", "karat", "fineness", "zolotnik", "loth", "alloy dilution", "alloy enrichment", "mixed karat", "scrap gold", "refining", "solder", "net metal weight", "purchase offer", "metal replacement"),
            synonyms = listOf("how much is my 18k gold worth", "convert 18k gold to 14k", "gold melt value", "karat converter"),
            abbreviations = listOf("18K", "14K", "22K", "24K", "750", "585", "925", "Pt950", "Pd950", "ozt", "dwt"),
            professionalTerms = listOf("millesimal fineness", "plumb solder", "refining recovery", "rule of mixtures density"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("PreciousMetalsLab"),
            relatedFeatureIds = listOf("lab.rings_settings", "lab.manufacturing_bench", "ref.precious_metals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.bracelets_bangles",
            displayName = "Bracelet & Bangle Calculators (7 Tools)",
            alternativeNames = listOf("Hollow Bangle Weight Estimator", "Tennis Bracelet Calculator", "Bracelet Resizing Calculator"),
            description = "7 calculators: bracelet size converter, circular/oval bangle size & solid/hollow weight, tennis bracelet TCW, link bracelet, resizing & beaded bracelet",
            keywords = listOf("bracelet", "bangle", "hollow bangle", "oval bangle", "tennis bracelet", "link bracelet", "bracelet resizing", "beaded bracelet"),
            synonyms = listOf("estimate weight of hollow bangle", "tennis bracelet total carat weight", "bangle size calculator"),
            abbreviations = listOf("TCW"),
            professionalTerms = listOf("Ramanujan ellipse perimeter", "link pitch", "hollow wall thickness"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:br_bangle_weight"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("lab.necklaces_chains", "calc.parcel", "lab.pearl.strand"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.necklaces_chains",
            displayName = "Necklace & Chain Calculators (8 Tools)",
            alternativeNames = listOf("Chain Weight Estimator", "Diamond Rivière Calculator", "Bead Strand & Multi-Strand Calculator"),
            description = "8 calculators: necklace length standards (collar–rope), chain weight & length, diamond rivière, graduated layout, bead strand, multi-strand & resizing",
            keywords = listOf("necklace", "chain weight", "chain length", "riviere", "rivière", "graduated necklace", "bead strand", "multi-strand", "choker", "princess", "matinee", "opera", "rope"),
            synonyms = listOf("how many beads fit an 18-inch necklace", "diamond necklace calculator", "chain weight estimator"),
            abbreviations = listOf("g/cm"),
            professionalTerms = listOf("rivière graduation", "nested multi-strand drape", "knotted bead strand"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:nk_bead_strand"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("lab.pearl.strand", "lab.bracelets_bangles"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.earrings",
            displayName = "Earring Calculators & Matching Assistant (5 Tools)",
            alternativeNames = listOf("Diamond Stud Calculator", "Hoop Weight & Inside-Out Hoop", "Earring Matching Assistant"),
            description = "5 calculators: diamond stud pair/single TCW, solid/hollow hoop weight, inside-out hoop stones, pair weight & user-tolerance matching assistant",
            keywords = listOf("earring", "diamond stud", "hoop earring", "inside-out hoop", "huggie", "earring matching", "earring pair"),
            synonyms = listOf("hoop earring weight", "match diamond earrings", "stud carat weight"),
            abbreviations = listOf("TCW"),
            professionalTerms = listOf("torus volume", "inside-out arc setting", "pair tolerance matching"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:er_diamond_stud"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("calc.parcel", "calc.weight_estimator"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.rings_settings",
            displayName = "Ring & Setting Calculators (8 Tools)",
            alternativeNames = listOf("Ring Band Weight Calculator", "Eternity Band Calculator", "Halo, Pavé, Channel & Bezel Calculators"),
            description = "8 calculators: ring band weight (flat/court/half-round/knife-edge), resizing metal delta, eternity & half-eternity, halo, pavé, channel & neutral-axis bezel strip",
            keywords = listOf("ring band weight", "platinum ring", "ring resizing", "eternity band", "half eternity", "halo stones", "pave", "pavé", "channel setting", "bezel strip", "bezel metal"),
            synonyms = listOf("calculate weight of a platinum ring", "how many diamonds fit an eternity band", "bezel length calculator", "pave melee calculator"),
            abbreviations = listOf("ID", "TCW"),
            professionalTerms = listOf("Pappus centroid volume", "neutral axis bending allowance", "honeycomb pavé packing"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:rg_band_weight"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("calc.ring_size", "calc.parcel", "calc.calibrated"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.manufacturing_bench",
            displayName = "Manufacturing & Bench Jeweler Calculators (11 Tools)",
            alternativeNames = listOf("Wax-to-Metal & Casting Shrinkage", "Wire Gauge (AWG/SWG) & Sheet/Tube", "Jump Ring & Jewelry Pricing"),
            description = "11 calculators: wire weight, AWG/SWG gauge converter, sheet & tube weight, wax-to-metal, casting shrinkage & yield, volume, jump ring AR, material cost & markup vs. gross margin pricing",
            keywords = listOf("wire weight", "wire gauge", "awg", "swg", "sheet metal", "metal tube", "wax to metal", "casting shrinkage", "casting yield", "metal volume", "jump ring", "aspect ratio", "material cost", "markup", "gross margin", "jewelry pricing"),
            synonyms = listOf("calculate wax-to-gold casting weight", "convert awg to mm", "markup vs margin jewelry"),
            abbreviations = listOf("AWG", "SWG", "AR"),
            professionalTerms = listOf("ASTM B258", "lost-wax density ratio", "linear vs volumetric shrinkage", "gross margin vs markup"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:mf_wax_to_metal"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("lab.precious_metals", "lab.plating_surface"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.plating_surface",
            displayName = "Plating & Surface Treatment Calculators (6 Tools)",
            alternativeNames = listOf("Rhodium Coating Thickness Converter", "Faraday Electroplating Time & Current Density"),
            description = "6 calculators: coating thickness (µm/nm/mm/µin), plating metal quantity, surface area, theoretical plating material cost, current density (A/dm²) & Faraday deposition time",
            keywords = listOf("rhodium", "plating", "coating thickness", "micron", "microinch", "vermeil", "electroplating", "current density", "faraday", "deposition time", "surface area"),
            synonyms = listOf("calculate rhodium coating thickness", "electroplating time calculator", "vermeil thickness microns"),
            abbreviations = listOf("µm", "µin", "A/dm²", "ASF"),
            professionalTerms = listOf("Faraday's law of electrolysis", "cathode current efficiency", "US FTC 2.5 micron vermeil"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:pl_thickness_conv"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("lab.manufacturing_bench", "ref.precious_metals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.precious_metals",
            displayName = "Precious Metals Metallurgy & Purity Reference",
            alternativeNames = listOf("Jewelry Alloys Density & Melting Reference", "Compact Purity Stamp & Assay Guide"),
            description = "31 documented gold, silver, platinum, palladium, historical (Electrum, Pinchbeck) & bimetallic alloys, 4 fineness systems, compact purity stamp table & XRF/acid/fire-assay testing limits",
            keywords = listOf("alloys", "precious metals reference", "platinum 950", "argentium", "electrum", "pinchbeck", "silver topped gold", "platinum topped gold", "gold filled", "vermeil", "xrf", "fire assay", "touchstone", "purity stamp"),
            synonyms = listOf("gold alloy density chart", "platinum alloy melting point", "xrf testing limitations"),
            abbreviations = listOf("XRF", "GF", "RGP", "HGE", "Pt950", "Pd950"),
            professionalTerms = listOf("bimetallic construction", "cupellation fire assay", "nominal vs assayed fineness"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "reference"),
            parentFeatureId = "lab.precious_metals",
            relatedFeatureIds = listOf("lab.precious_metals", "lab.plating_surface"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Jewelry Design, Styles, Settings & Manufacturing Atlas (v0.8.4) ──
        RegisteredFeature(
            id = "atlas.jewelry_styles",
            displayName = "Jewelry Styles & Models Atlas (68 Forms)",
            alternativeNames = listOf("Ring, Earring, Necklace, Bracelet & Brooch Styles", "Necklace Style Identifier", "Periods of Vintage & Estate Jewelry"),
            description = "68 historical and contemporary jewelry forms across rings, earrings, necklaces, bracelets, brooches & regalia + Periods of Vintage & Estate Jewelry reference",
            keywords = listOf("jewelry styles", "necklace style", "solitaire", "trilogy", "toi et moi", "riviere", "lavalier", "festoon", "sautoir", "girandole", "dormeuse", "negligee", "lariat", "torsade", "parure", "tiara", "aigrette", "locket", "jabot", "tremblant"),
            synonyms = listOf("identify a necklace style", "types of rings", "types of earrings", "brooch styles", "vintage jewelry presentation"),
            abbreviations = listOf(),
            professionalTerms = listOf("rivière", "lavalier", "en tremblant", "demi-parure", "girandole", "dormeuse"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:styles"),
            relatedFeatureIds = listOf("atlas.gemstone_settings", "atlas.jewelry_anatomy", "history.jewelry_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.gemstone_settings",
            displayName = "Gemstone Setting Atlas & Comparison (25 Settings)",
            alternativeNames = listOf("Compare Bezel and Prong Settings", "Pavé, Channel, Tension & Invisible Setting Guide"),
            description = "25 stone-setting profiles with side-by-side comparison separating retention mechanism, architecture, durability, failure points & repair considerations",
            keywords = listOf("gemstone setting", "prong setting", "bezel setting", "pave", "pavé", "micro-pave", "french pave", "channel setting", "bar setting", "flush setting", "gypsy", "invisible setting", "tension setting", "illusion", "buttercup", "belcher", "collet", "closed back", "foil backed"),
            synonyms = listOf("compare bezel and prong settings", "types of diamond settings", "shared prong vs bezel"),
            abbreviations = listOf(),
            professionalTerms = listOf("serti mystérieux", "bright cut", "cut-down collet", "v-prong"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:settings"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("lab.rings_settings", "atlas.jewelry_anatomy"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.surface_finishes",
            displayName = "Metal Surface Finishes Reference (22 Finishes)",
            alternativeNames = listOf("Florentine, Satin, Brushed, Hammered & Guilloché Finishes"),
            description = "22 surface finishes distinguishing mechanical finishes, decorative techniques & chemical patinas with wear and bench-maintenance guidance",
            keywords = listOf("surface finish", "florentine", "high polish", "satin", "brushed", "matte", "sandblasted", "frosted", "burnished", "hammered", "diamond-cut", "stippled", "bark texture", "linen texture", "engraved", "chased", "reticulated", "engine-turned", "guilloche", "oxidized", "patinated"),
            synonyms = listOf("what is a florentine finish", "metal textures", "satin vs brushed gold"),
            abbreviations = listOf(),
            professionalTerms = listOf("martelé", "ciselure", "shakudō", "rose-engine guilloché"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:finishes"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("atlas.plating_coatings", "atlas.decorative_enameling"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.plating_coatings",
            displayName = "Plating, Coatings & Surface Treatments (18 Profiles)",
            alternativeNames = listOf("Rhodium, Vermeil, Gold-Filled, PVD, DLC & Sheffield Plate"),
            description = "18 profiles distinguishing solid alloys, mechanically bonded layers, electroplated, vapor-deposited (PVD/DLC), protective & historical surface enrichments",
            keywords = listOf("vermeil", "gold-filled", "rolled gold", "sheffield plate", "rhodium plating", "black rhodium", "ruthenium", "pvd", "dlc", "e-coating", "anodizing", "depletion gilding", "fire gilding"),
            synonyms = listOf("gold filled vs gold plated", "what is vermeil", "pvd vs electroplating"),
            abbreviations = listOf("PVD", "DLC", "GF", "RGP", "HGE", "EPNS"),
            professionalTerms = listOf("mise en couleur", "FTC 2.5 micron vermeil", "diamond-like carbon"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:plating"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("lab.plating_surface", "ref.precious_metals"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.chain_constructions",
            displayName = "Chain Styles & Link Construction Atlas (21 Chains)",
            alternativeNames = listOf("Byzantine, Cuban, Figaro, Rope, Spiga, Franco & Herringbone Chains"),
            description = "21 documented chain weaves detailing link geometry, articulation, solid/hollow variations, damage risks & repair limitations linked to chain calculators",
            keywords = listOf("chain style", "byzantine chain", "cable chain", "anchor", "mariner", "curb", "cuban", "figaro", "rope chain", "wheat", "spiga", "foxtail", "snake chain", "box chain", "venetian", "herringbone", "belcher", "rolo", "singapore", "popcorn", "omega", "paperclip", "franco"),
            synonyms = listOf("what is a byzantine chain", "strongest gold chain", "types of necklace chains"),
            abbreviations = listOf(),
            professionalTerms = listOf("gourmette", "jasseron", "four-in-one weave"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:chains"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("lab.necklaces_chains", "atlas.clasps_findings"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.clasps_findings",
            displayName = "Clasps, Findings & Mechanisms Atlas (24 Mechanisms)",
            alternativeNames = listOf("Antique Brooch Clasps (C-Clasp, Trombone), Earring Backs & Box Locks"),
            description = "24 clasp, finding, hinge, earring-back & convertible mechanism profiles with failure/inspection guidance (never dating pieces solely by clasp)",
            keywords = listOf("clasp", "brooch clasp", "c-clasp", "trombone clasp", "rollover safety", "lobster clasp", "spring ring", "box clasp", "toggle", "barrel clasp", "fishhook", "omega back", "french clip", "leverback", "kidney wire", "butterfly back", "bail", "jump ring"),
            synonyms = listOf("identify an antique brooch clasp", "types of necklace clasps", "earring back types"),
            abbreviations = listOf(),
            professionalTerms = listOf("figure-8 safety catch", "tube hinge", "french wire gimp"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:clasps"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("history.period_assistant", "atlas.jewelry_anatomy"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.decorative_enameling",
            displayName = "Decorative, Manufacturing & Enameling Techniques (30 Profiles)",
            alternativeNames = listOf("Plique-à-Jour, Cloisonné, Champlevé, Filigree, Granulation & Casting"),
            description = "22 decorative/manufacturing techniques (filigree, granulation, milgrain, mokume-gane, niello, lost-wax, die-striking, laser welding, CAD/SLM) + 8 dedicated Enameling profiles",
            keywords = listOf("enamel", "plique-a-jour", "plique a jour", "cloisonne", "champleve", "basse-taille", "guilloche enamel", "grisaille", "painted enamel", "ronde bosse", "filigree", "granulation", "milgrain", "repousse", "mokume-gane", "niello", "pietra dura", "intaglio", "cameo", "electroforming", "die striking", "laser welding", "kundan"),
            synonyms = listOf("what is plique-a-jour enamel", "types of jewelry enamel", "lost wax vs die striking"),
            abbreviations = listOf("CAD", "CAM", "SLM"),
            professionalTerms = listOf("plique-à-jour", "basse-taille", "en ronde bosse", "cire perdue", "ajouré"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:enameling"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("atlas.surface_finishes", "lab.manufacturing_bench"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "atlas.jewelry_anatomy",
            displayName = "Interactive Jewelry Anatomy (10 Zoomable Diagrams)",
            alternativeNames = listOf("Ring, Setting, Bangle, Chain, Earring & Brooch Anatomy"),
            description = "10 interactive pinch-to-zoom technical anatomy diagrams with 50 clickable hotspots linked directly to Gem & Mineral Dictionary definitions",
            keywords = listOf("jewelry anatomy", "ring anatomy", "gallery", "shank", "shoulder", "cathedral", "bridge", "prong cross section", "bezel cross section", "brooch reverse", "clasp cutaway"),
            synonyms = listOf("parts of a ring", "parts of a setting", "interactive jewelry diagram"),
            abbreviations = listOf(),
            professionalTerms = listOf("cathedral arch", "under-gallery bridge", "azured open back", "bearing seat"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "subtool:anatomy"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("ref.dictionary", "atlas.gemstone_settings"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "tool.jewelry_description_builder",
            displayName = "Professional Jewelry Description Builder",
            alternativeNames = listOf("Appraisal & Inventory Description Composer", "Offline Jewelry Examination Notes"),
            description = "Structured offline description builder separating observed, measured, estimated, reported & independently verified details",
            keywords = listOf("jewelry description", "description builder", "appraisal description", "inventory description", "examination notes", "write jewelry description"),
            synonyms = listOf("generate a professional jewelry description", "compose appraisal description"),
            abbreviations = listOf(),
            professionalTerms = listOf("observed vs verified separation", "reported provenance", "appraisal preparation"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "subtool:description"),
            parentFeatureId = "atlas.jewelry_styles",
            relatedFeatureIds = listOf("lab.examination_workbench", "lab.pearl", "lab.fancy_diamond.builder", "history.period_assistant"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),

        // ── Creator Publications, Mind Maps & Beta Feedback ─────────────────
        RegisteredFeature(
            id = "pub.research",
            displayName = "Research & Publications",
            alternativeNames = listOf("Creator Publications", "Gemology Guides & Articles", "Trade Color Terms Article", "Jewelry History Timeline Article"),
            description = "15 verified open-access publications by Farshid Roshanravan (Jewelry History Timeline, Trade Color Terms, Ruby/Sapphire/Emerald Guides, Provenance, Lab-Grown Diamonds)",
            keywords = listOf("publications", "articles", "jewelry history", "pigeon blood", "royal blue", "padparadscha", "provenance", "emerald fillers", "ruby guide", "sapphire guide", "photography"),
            synonyms = listOf("read publications", "farshid roshanravan articles", "trade color terms", "jewelry from the 1920s", "art deco"),
            abbreviations = listOf("LGD"),
            professionalTerms = listOf("Pigeon's Blood", "Royal Blue", "Cornflower Blue", "Jedi Spinel", "Paraíba"),
            category = FeatureCategory.PUBLICATIONS,
            destination = UniversalDestination.AboutTarget("ResearchPublications"),
            relatedFeatureIds = listOf("pub.mind_maps", "ref.color_lab", "ref.dictionary"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "pub.mind_maps",
            displayName = "Educational Mind Maps",
            alternativeNames = listOf("Visual Knowledge Maps", "Jewelry History Mind Map"),
            description = "11 verified visual mind maps & timelines covering jewelry history, trade color terms, ruby/sapphire/emerald evaluation & diamond strategy",
            keywords = listOf("mind map", "mind maps", "knowledge map", "timeline", "diagram", "visual map"),
            synonyms = listOf("concept map", "study map"),
            abbreviations = listOf(),
            professionalTerms = listOf("Mermaid knowledge map"),
            category = FeatureCategory.PUBLICATIONS,
            destination = UniversalDestination.AboutTarget("EducationalMindMaps"),
            relatedFeatureIds = listOf("pub.research"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "beta.feedback",
            displayName = "Beta Testing & Feedback",
            alternativeNames = listOf("Report Bug", "Scientific Correction", "Community Beta Feedback", "Telegram Beta"),
            description = "Compose structured Technical Bug, Scientific Inaccuracy, Usability Issue, or Feature Suggestion reports offline",
            keywords = listOf("beta", "feedback", "bug report", "report issue", "scientific correction", "suggestion", "telegram", "community beta"),
            synonyms = listOf("submit feedback", "contact creator", "report mistake"),
            abbreviations = listOf("QA"),
            professionalTerms = listOf("Closed Beta", "Community Beta", "triage"),
            category = FeatureCategory.BETA_FEEDBACK,
            destination = UniversalDestination.AboutTarget("BetaFeedback"),
            relatedFeatureIds = listOf("tool.testing_assistant", "help.center", "pub.research"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "calc.diamond_price_calculator",
            displayName = "Diamond Price Calculator",
            alternativeNames = listOf("Rap Price Calculator", "Diamond Carat Price Calculator", "Bidirectional Diamond Pricing", "Diamond Price Matrix"),
            description = "Exact-decimal bidirectional diamond price calculator (discount %, net $/ct, net total), quick presets, authorized CSV import, price matrix & memory",
            keywords = listOf("diamond price", "rapaport", "rap", "rapnet", "price per carat", "discount", "back of rap", "diamond pricing", "price matrix", "net total"),
            synonyms = listOf("calculate diamond price", "diamond discount calculator", "rap price list", "net price per carat"),
            abbreviations = listOf("Rap", "ct", "USD/ct"),
            professionalTerms = listOf("bidirectional pricing", "Round benchmark", "Pear benchmark", "weight bracket", "authorized CSV import"),
            category = FeatureCategory.CALCULATOR,
            destination = UniversalDestination.Tool("DiamondPriceCalculator"),
            relatedFeatureIds = listOf("lab.diamond_grading", "lab.fancy_diamond", "calc.weight_estimator", "lab.diamond_recut_planner"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "lab.diamond_recut_planner",
            displayName = "Diamond Recut & Yield Planner",
            alternativeNames = listOf("Diamond Recut Calculator", "Round Brilliant Recut Planner", "Diamond Yield Estimator", "Recut Financial Analyzer"),
            description = "Scientifically qualified Round Brilliant diamond recutting workbench: geometry consistency, idealized 2D/3D containment, modeled weight retention range, commercial thresholds & financial recut analysis",
            keywords = listOf("diamond recut", "recut", "yield", "weight retention", "repolish", "re-polish", "round brilliant recut", "magic size", "commercial weight threshold", "recut financial", "pavilion angle", "crown angle", "containment"),
            synonyms = listOf("recut diamond", "estimate recut weight", "diamond recut profit", "should i recut diamond", "diamond weight loss", "keep above 1 carat"),
            abbreviations = listOf("OOR", "CA", "PA", "TD%", "ct"),
            professionalTerms = listOf("idealized meridional containment", "57-facet polyhedral verification", "modeled measurement sensitivity range", "commercial weight threshold", "break-even recut price"),
            category = FeatureCategory.LABORATORY,
            destination = UniversalDestination.Tool("DiamondRecutPlanner"),
            relatedFeatureIds = listOf("calc.diamond_price_calculator", "lab.diamond_grading", "lab.inclusion_plotter", "lab.examination_workbench"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "ref.birthstones_traditions",
            displayName = "Birthstones, Anniversaries & Gemstone Traditions",
            alternativeNames = listOf("Birthstone Guide", "Gemstone Folklore & Symbolism", "Zodiac & Navaratna Gems", "Seasonal & Planetary Gems"),
            description = "12 modern, traditional & regional birthstones (JA/AGTA/GIA, UK NAJ, Japan 2021), 31 wedding anniversaries, zodiac, seasonal, Navaratna planetary, days-of-week & historical folklore",
            keywords = listOf("birthstone", "birthstones", "anniversary", "wedding anniversary", "zodiac", "planetary", "navaratna", "seasonal", "day of week", "symbolism", "folklore", "traditions", "gift"),
            synonyms = listOf("birth month gem", "gemstone symbolism", "gemstone traditions", "historical birthstones", "regional birthstones"),
            abbreviations = listOf("JA", "AGTA", "GIA", "NAJ", "JJA"),
            professionalTerms = listOf("Hoshen", "Navaratna", "Tiffany 1870", "Acrostic REGARD", "JJA 2021 29-gem list"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("BirthstonesTraditions"),
            relatedFeatureIds = listOf("tool.birthstone_finder", "tool.anniversary_finder", "tool.jewelry_gift_finder", "ref.gemstone_encyclopedia", "history.jewelry_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "tool.birthstone_finder",
            displayName = "Interactive Birthstone Finder",
            alternativeNames = listOf("Birth Month Gemstone Finder", "Regional Birthstone Comparison"),
            description = "Find modern, traditional, and international (US, UK, Japan 2021, Ayurvedic/Tibetan) birthstones by month, exact birthday, zodiac, season, or day of week",
            keywords = listOf("birthstone finder", "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december", "birth month", "birthday gem"),
            synonyms = listOf("what is my birthstone", "find birthstone", "october birthstone", "august spinel", "december tanzanite"),
            abbreviations = listOf("JA", "AGTA", "NAJ", "JJA"),
            professionalTerms = listOf("modern birthstone", "traditional birthstone", "international birthstone"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:birthstone"),
            parentFeatureId = "ref.birthstones_traditions",
            relatedFeatureIds = listOf("ref.birthstones_traditions", "ref.gemstone_encyclopedia", "tool.jewelry_gift_finder"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "tool.anniversary_finder",
            displayName = "Interactive Wedding Anniversary Finder",
            alternativeNames = listOf("Anniversary Gemstone & Metal Guide", "Wedding Jubilee Finder"),
            description = "Look up official wedding anniversary gemstones, precious metals, and traditional vs. modern gifts across 31 milestones (Years 1–75) with Precious Metals Lab links",
            keywords = listOf("anniversary", "wedding anniversary", "anniversary gemstone", "anniversary metal", "silver jubilee", "golden jubilee", "diamond jubilee", "platinum jubilee", "25th", "50th", "10th", "20th"),
            synonyms = listOf("what gem for anniversary", "anniversary gift by year", "wedding year gemstone"),
            abbreviations = listOf("JA", "AGTA"),
            professionalTerms = listOf("Silver Jubilee", "Pearl Jubilee", "Ruby Jubilee", "Sapphire Jubilee", "Golden Jubilee", "Diamond Jubilee"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:anniversary"),
            parentFeatureId = "ref.birthstones_traditions",
            relatedFeatureIds = listOf("ref.birthstones_traditions", "lab.precious_metals", "tool.jewelry_gift_finder"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "tool.jewelry_gift_finder",
            displayName = "Interactive Jewelry Gift Finder",
            alternativeNames = listOf("Gemstone & Jewelry Gift Recommender", "Occasion Gift Advisor"),
            description = "Filter practical jewelry gift gemstones, metals, and settings by occasion, birth month, anniversary year, everyday durability, and color with care alerts",
            keywords = listOf("gift finder", "jewelry gift", "gemstone gift", "birthday gift", "anniversary gift", "engagement gift", "push present", "graduation gift", "everyday jewelry"),
            synonyms = listOf("recommend jewelry gift", "best gem for everyday ring", "what jewelry gift to buy"),
            abbreviations = listOf("Mohs"),
            professionalTerms = listOf("everyday durability", "protective bezel setting", "bench care alert"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:gift"),
            parentFeatureId = "ref.birthstones_traditions",
            relatedFeatureIds = listOf("ref.birthstones_traditions", "tool.birthstone_finder", "tool.anniversary_finder", "atlas.jewelry_styles"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "help.center",
            displayName = "Offline Help Center & User Guide",
            alternativeNames = listOf("Help Center", "User Guide", "Practical Examples", "How Do I Guides", "FAQ"),
            description = "Searchable 22-category offline help documentation, scientific formulas, limitations, troubleshooting & 17 verified practical examples",
            keywords = listOf("help", "help center", "user guide", "guide", "tutorial", "examples", "practical examples", "faq", "troubleshooting", "what's new", "onboarding", "how do i"),
            synonyms = listOf("open help", "how to use mineralatlas", "formula reference", "show examples"),
            abbreviations = listOf("FAQ"),
            professionalTerms = listOf("contextual help", "verified practical examples", "offline user guide"),
            category = FeatureCategory.BETA_FEEDBACK,
            destination = UniversalDestination.Tool("HelpCenter"),
            relatedFeatureIds = listOf("tool.testing_assistant", "beta.feedback"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "tool.testing_assistant",
            displayName = "In-App Testing Assistant",
            alternativeNames = listOf("Physical Device Testing Checklist", "QA Testing Assistant", "Beta Test Runner"),
            description = "Structured 14-category manual testing checklist (100+ test cases) with Pass/Fail tracking, regression flags, screenshot notes & TXT/CSV/JSON/PDF export",
            keywords = listOf("testing", "testing assistant", "test checklist", "qa", "physical device testing", "regression", "export test report", "pass fail"),
            synonyms = listOf("run tests", "beta test checklist", "device testing", "export qa report"),
            abbreviations = listOf("QA", "CSV", "PDF"),
            professionalTerms = listOf("regression re-test", "acceptance testing", "structured test export"),
            category = FeatureCategory.BETA_FEEDBACK,
            destination = UniversalDestination.Tool("TestingAssistant"),
            relatedFeatureIds = listOf("beta.feedback", "help.center"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
        RegisteredFeature(
            id = "discover.collection",
            displayName = "Saved Mineral Collection & Favorites",
            alternativeNames = listOf("Collection", "Favorite Minerals", "Saved Specimens"),
            description = "Review your favorited minerals and launch side-by-side specimen comparisons offline",
            keywords = listOf("collection", "favorites", "saved minerals", "bookmarks", "specimens"),
            synonyms = listOf("my minerals", "saved favorites", "mineral collection"),
            abbreviations = listOf("Fav"),
            professionalTerms = listOf("specimen collection", "mineral comparison"),
            category = FeatureCategory.REFERENCE_ATLAS,
            destination = UniversalDestination.Collection,
            relatedFeatureIds = listOf("calc.compare_minerals", "ref.gem_atlas"),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        ),
    )

    val byId: Map<String, RegisteredFeature> = allFeatures.associateBy(RegisteredFeature::id)

    fun implementedFeatures(isPrivateEdition: Boolean): List<RegisteredFeature> =
        allFeatures.filter { f ->
            f.isImplemented && (isPrivateEdition || f.editionAvailability != EditionAvailability.PRIVATE_ONLY)
        }

    fun relatedFeatures(featureId: String, isPrivateEdition: Boolean): List<RegisteredFeature> {
        val f = byId[featureId] ?: return emptyList()
        return f.relatedFeatureIds.mapNotNull { byId[it] }.filter {
            it.isImplemented && (isPrivateEdition || it.editionAvailability != EditionAvailability.PRIVATE_ONLY)
        }
    }
}

internal object UniversalSearchEngine {

    private val DIMENSION_REGEX = Regex("""\b\d+(?:\.\d+)?\s*(?:x|×|by)\s*\d+(?:\.\d+)?(?:\s*(?:x|×|by)\s*\d+(?:\.\d+)?)?\b""", RegexOption.IGNORE_CASE)
    private val SINGLE_MM_REGEX = Regex("""\b\d+(?:\.\d+)?\s*mm\b""", RegexOption.IGNORE_CASE)
    private val FANCY_GRADE_REGEX = Regex("""\b(faint|very\s+light|light|fancy\s+light|fancy\s+intense|fancy\s+vivid|fancy\s+deep|fancy\s+dark|fancy)\b""", RegexOption.IGNORE_CASE)
    private val FANCY_HUE_WORDS = listOf("pink", "blue", "yellow", "red", "green", "orange", "purple", "violet", "brown", "gray", "grey", "white", "black", "chameleon", "champagne", "cognac", "canary")
    private val GEM_WEIGHT_WORDS = listOf("sapphire", "ruby", "emerald", "diamond", "aquamarine", "amethyst", "citrine", "topaz", "tourmaline", "spinel", "garnet", "tanzanite", "peridot", "opal", "morganite", "alexandrite", "zircon", "jade", "turquoise", "quartz")
    private val IDENTIFY_COLORS = mapOf(
        "blue" to "Blue",
        "red" to "Red",
        "green" to "Green",
        "yellow" to "Yellow",
        "pink" to "Pink",
        "purple" to "Purple",
        "violet" to "Violet",
        "orange" to "Orange",
        "brown" to "Brown",
        "black" to "Black",
        "white" to "White",
        "colorless" to "Colorless",
        "clear" to "Colorless",
    )
    private val STOP_WORDS = setOf("a", "an", "the", "of", "in", "on", "for", "to", "is", "are", "how", "what", "does", "do", "my", "me", "find", "show", "open", "stone", "gem", "gemstone")

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        val noDiacritics = decomposed.replace(Regex("\\p{Mn}+"), "")
        return noDiacritics.lowercase(Locale.US)
            .replace('×', 'x')
            .replace(Regex("""[^a-z0-9./+\-\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun tokenize(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotBlank() }

    /**
     * Bounded Optimal String Alignment (Damerau-Levenshtein) edit distance
     * supporting single-character insertions, deletions, substitutions, and adjacent transpositions.
     */
    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val d = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) d[i][0] = i
        for (j in 0..n) d[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, d[i - 2][j - 2] + 1)
                }
                d[i][j] = best
            }
        }
        return d[m][n]
    }

    private fun maxTyposFor(tokenLength: Int): Int = when {
        tokenLength >= 7 -> 2
        tokenLength >= 4 -> 1
        else -> 0
    }

    /**
     * Evaluates registered implemented features against an offline user query,
     * combining natural-language intent detection, exact/prefix/synonym/professional
     * term matching, bounded Damerau-Levenshtein typo tolerance, and capped launch-frequency tie-breaks.
     */
    fun searchFeatures(
        rawQuery: String,
        isPrivateEdition: Boolean,
        categoryFilter: FeatureCategory? = null,
        launchCounts: Map<String, Int> = emptyMap(),
        limit: Int = 12,
        activeRole: UserRole = UserRole.ALL_TOOLS,
    ): List<FeatureSearchHit> {
        val norm = normalize(rawQuery)
        if (norm.isEmpty()) return emptyList()
        val tokens = tokenize(norm)
        val meaningful = tokens.filterNot { it in STOP_WORDS }.ifEmpty { tokens }
        val pool = FeatureRegistry.implementedFeatures(isPrivateEdition)
            .filter { categoryFilter == null || it.category == categoryFilter }

        val intentOverrides = detectIntents(rawQuery.trim(), norm, tokens, isPrivateEdition)
        val hits = mutableListOf<FeatureSearchHit>()

        for (feature in pool) {
            var score = 0
            var reason = ""
            var resolvedDest = feature.destination

            // 1. High-confidence natural-language intent match
            intentOverrides[feature.id]?.let { (intentScore, intentReason, intentDest) ->
                score += intentScore
                reason = intentReason
                resolvedDest = intentDest
            }

            val normName = normalize(feature.displayName)
            val normAlts = feature.alternativeNames.map(::normalize)
            val normAbbrs = feature.abbreviations.map(::normalize)
            val normSyns = feature.synonyms.map(::normalize)
            val normPro = feature.professionalTerms.map(::normalize)
            val normKeys = feature.keywords.map(::normalize)
            val normDesc = normalize(feature.description)

            // 2. Exact name or abbreviation match
            when {
                normName == norm || normAlts.any { it == norm } || normAbbrs.any { it == norm } -> {
                    score += 110
                    if (reason.isEmpty()) reason = "Exact tool match"
                }
                normName.startsWith(norm) || normAlts.any { it.startsWith(norm) } -> {
                    score += 80
                    if (reason.isEmpty()) reason = "Title match"
                }
                normName.contains(norm) || normAlts.any { it.contains(norm) } -> {
                    score += 65
                    if (reason.isEmpty()) reason = "Title match"
                }
            }

            // 3. Phrase matches in synonyms, keywords & professional terminology
            if (normSyns.any { it == norm || it.contains(norm) || norm.contains(it) }) {
                score += 65
                if (reason.isEmpty()) reason = "Intent / synonym match"
            }
            if (normPro.any { it == norm || it.contains(norm) || (it.length >= 3 && norm.contains(it)) }) {
                score += 55
                if (reason.isEmpty()) reason = "Professional terminology"
            }
            if (normKeys.any { it == norm || (it.length >= 3 && norm.contains(it)) || it.contains(norm) }) {
                score += 48
                if (reason.isEmpty()) reason = "Keyword match"
            }

            // 4. Token-level scoring with bounded Damerau-Levenshtein typo tolerance
            val vocabWords = buildSet {
                addAll(tokenize(normName))
                normAlts.forEach { addAll(tokenize(it)) }
                normSyns.forEach { addAll(tokenize(it)) }
                normKeys.forEach { addAll(tokenize(it)) }
                normPro.forEach { addAll(tokenize(it)) }
                addAll(normAbbrs)
            }
            var matchedTokens = 0
            var typoMatched = false
            for (tok in meaningful) {
                if (tok.length < 2) continue
                when {
                    tok in vocabWords -> {
                        matchedTokens++
                        score += 22
                    }
                    vocabWords.any { it.startsWith(tok) && tok.length >= 3 } -> {
                        matchedTokens++
                        score += 16
                    }
                    normDesc.contains(tok) && tok.length >= 3 -> {
                        matchedTokens++
                        score += 10
                    }
                    else -> {
                        val budget = maxTyposFor(tok.length)
                        if (budget > 0) {
                            val near = vocabWords.any { w ->
                                kotlin.math.abs(w.length - tok.length) <= budget &&
                                    damerauLevenshtein(tok, w) <= budget
                            }
                            if (near) {
                                matchedTokens++
                                typoMatched = true
                                score += 14
                            }
                        }
                    }
                }
            }
            if (meaningful.size >= 2 && matchedTokens == meaningful.size) {
                score += 24 // All query tokens covered
            }
            if (reason.isEmpty() && score > 0) {
                reason = if (typoMatched) "Spelling-tolerant match" else "Relevant tool"
            }

            if (score > 0) {
                // Capped local usage boost (never overrides exact/intent matches)
                val freqBoost = min(8, (launchCounts[feature.id] ?: 0))
                // Minimum relevance floor: only promote role-matched tools with baseScore >= 48
                // (at least a keyword, synonym, terminology, title, or intent match — never weak +10 prose hits).
                val roleMatched = activeRole != UserRole.ALL_TOOLS &&
                    score >= FeatureRegistry.ROLE_PROMOTION_MIN_BASE_SCORE &&
                    activeRole in FeatureRegistry.rolesForFeature(feature)
                val roleBoost = if (roleMatched) 45 else 0
                val finalReason = if (roleMatched) "$reason · ${activeRole.label}" else reason
                hits += FeatureSearchHit(
                    feature = feature,
                    score = score + freqBoost + roleBoost,
                    matchReason = finalReason,
                    resolvedDestination = resolvedDest,
                    isRolePrioritized = roleMatched,
                )
            }
        }

        val scoreComparator = compareByDescending<FeatureSearchHit> { it.score }
            .thenBy { it.feature.displayName }

        if (activeRole == UserRole.ALL_TOOLS) {
            return hits.sortedWith(scoreComparator).take(limit)
        }

        val prioritized = hits.filter { it.isRolePrioritized }.sortedWith(scoreComparator)
        val other = hits.filterNot { it.isRolePrioritized }.sortedWith(scoreComparator)

        if (prioritized.size + other.size <= limit || prioritized.isEmpty() || other.isEmpty()) {
            return (prioritized + other).take(limit)
        }

        // Balanced slicing: reserve at least max(4, limit / 3) slots for top-scoring "Other Categories"
        // so high-relevance non-role tools (e.g. Diamond Price Calculator or Melee & Parcel Calculator)
        // are never pushed out of the visible UI window when prioritized hits exceed limit.
        val reservedOther = min(other.size, maxOf(4, limit / 3))
        val prioTake = min(prioritized.size, (limit - reservedOther).coerceAtLeast(1))
        val otherTake = min(other.size, limit - prioTake)
        return prioritized.take(prioTake) + other.take(otherTake)
    }

    /**
     * Partitions search hits into role-prioritized tools and non-role tools ("Other Categories")
     * without hiding or filtering out any matching tool.
     */
    fun partitionByRole(
        hits: List<FeatureSearchHit>,
        activeRole: UserRole,
    ): Pair<List<FeatureSearchHit>, List<FeatureSearchHit>> {
        if (activeRole == UserRole.ALL_TOOLS) return hits to emptyList()
        val prioritized = hits.filter { it.isRolePrioritized }
        val other = hits.filterNot { it.isRolePrioritized }
        return prioritized to other
    }

    private data class IntentHit(
        val score: Int,
        val reason: String,
        val destination: UniversalDestination,
    )

    private fun detectIntents(
        rawTrimmed: String,
        norm: String,
        tokens: List<String>,
        isPrivateEdition: Boolean,
    ): Map<String, IntentHit> {
        val out = mutableMapOf<String, IntentHit>()

        // 1. Calibrated millimeter dimension pattern: e.g. "8x6 oval sapphire", "7 by 5 emerald", "2.5 mm round ruby"
        if (DIMENSION_REGEX.containsMatchIn(norm) || (SINGLE_MM_REGEX.containsMatchIn(norm) && !norm.contains("ring") && !norm.contains("strand") && !norm.contains("necklace"))) {
            out["calc.calibrated"] = IntentHit(
                score = 135,
                reason = "Calibrated dimension query",
                destination = UniversalDestination.Tool("Calibrated", prefillQuery = rawTrimmed),
            )
        }

        // 2. Pearl strand / necklace count or length: e.g. "How many pearls in a necklace"
        if (norm.contains("pearl") && listOf("necklace", "strand", "how many", "count", "choker", "princess", "matinee", "opera", "rope", "collar", "graduated", "knotted").any { norm.contains(it) }) {
            out["lab.pearl.strand"] = IntentHit(
                score = 140,
                reason = "Pearl strand calculation intent",
                destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:strand", prefillQuery = rawTrimmed),
            )
        }

        // 3. Pearl weight / momme / grain intent
        if ((norm.contains("pearl") && listOf("weight", "carat", "gram", "mass").any { norm.contains(it) }) ||
            listOf("momme", "kan", "methgal", "pearl grain").any { norm.contains(it) }
        ) {
            out["lab.pearl.weight"] = IntentHit(
                score = 130,
                reason = "Pearl weight & mass unit intent",
                destination = UniversalDestination.Tool("PearlLab", subtoolId = "subtool:weight", prefillQuery = rawTrimmed),
            )
        }

        // 4. Ring size conversion: e.g. "Convert ring size", "US 7 ring size"
        if (norm.contains("ring") && listOf("size", "convert", "chart", "diameter", "circumference", "uk", "eu", "us", "iso", "japan").any { norm.contains(it) }) {
            out["calc.ring_size"] = IntentHit(
                score = 135,
                reason = "Ring size conversion intent",
                destination = UniversalDestination.Tool("RingSize"),
            )
        }

        // 5. Gemstone weight calculation: e.g. "Calculate sapphire weight"
        val matchedGem = GEM_WEIGHT_WORDS.firstOrNull { norm.contains(it) }
        if (listOf("weight", "carat", "carats", "weigh").any { norm.contains(it) } &&
            !norm.contains("pearl") && !norm.contains("reverse") && !norm.contains("parcel") && !norm.contains("melee")
        ) {
            if (norm.contains("cabochon") || "cab" in tokens) {
                out["calc.cabochon"] = IntentHit(
                    score = 132,
                    reason = "Cabochon weight intent",
                    destination = UniversalDestination.Tool("Cabochon", prefillQuery = matchedGem ?: ""),
                )
            } else if (!DIMENSION_REGEX.containsMatchIn(norm)) {
                out["calc.weight_estimator"] = IntentHit(
                    score = 132,
                    reason = if (matchedGem != null) "Gemstone weight intent (${matchedGem.replaceFirstChar(Char::uppercase)})" else "Gemstone weight intent",
                    destination = UniversalDestination.Tool("Carats", prefillQuery = matchedGem?.replaceFirstChar(Char::uppercase) ?: ""),
                )
            }
        }

        // 6. Specific gravity / density calculation: e.g. "Calculate density"
        if (listOf("density", "specific gravity", "hydrostatic").any { norm.contains(it) } || "sg" in tokens) {
            out["calc.specific_gravity"] = IntentHit(
                score = 132,
                reason = "Density / Specific Gravity intent",
                destination = UniversalDestination.Tool("Gravity"),
            )
        }

        // 7. Identify a stone / color intent: e.g. "Identify a blue stone"
        if (listOf("identify", "identification", "what stone", "what gem", "what mineral", "unknown stone").any { norm.contains(it) }) {
            val foundColor = IDENTIFY_COLORS.entries.firstOrNull { (k, _) -> k in tokens }?.value
            val isMineralMode = norm.contains("mineral") || norm.contains("rock") || norm.contains("streak") || norm.contains("cleavage")
            val targetId = if (isMineralMode) "identify.mineralogy" else "identify.gemology"
            out[targetId] = IntentHit(
                score = 136,
                reason = if (foundColor != null) "Identify intent (Color: $foundColor)" else "Identification intent",
                destination = UniversalDestination.Identify(
                    modeName = if (isMineralMode) "Mineralogy" else "Gemology",
                    prefillColor = foundColor,
                ),
            )
        }

        // 8. Fancy Color Diamond intent: e.g. "Fancy Vivid Pink", "slpP", "Type IIb"
        if (FANCY_GRADE_REGEX.containsMatchIn(norm) && FANCY_HUE_WORDS.any { norm.contains(it) }) {
            out["lab.fancy_diamond"] = IntentHit(
                score = 138,
                reason = "GIA fancy colored diamond description",
                destination = UniversalDestination.Tool("FancyDiamondLab", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("slpp", "stpr", "gy/yg", "gemewizard").any { norm.contains(it) }) {
            out["lab.fancy_diamond.interpreter"] = IntentHit(
                score = 140,
                reason = "Gemewizard shorthand intent",
                destination = UniversalDestination.Tool("FancyDiamondLab", subtoolId = "subtool:interpreter", prefillQuery = rawTrimmed),
            )
        }

        // 9. Historical diamond cuts: e.g. "Old Mine", "OMC", "Old European", "Rose Cut"
        if (listOf("old mine", "old european", "rose cut", "table cut", "single cut", "swiss cut", "mazarin", "peruzzi", "transitional cut", "antique cushion", "asscher").any { norm.contains(it) } ||
            "omc" in tokens || "oec" in tokens
        ) {
            out["ref.cut_library"] = IntentHit(
                score = 135,
                reason = "Historical diamond cut lookup",
                destination = UniversalDestination.Tool("CutLibrary", prefillQuery = rawTrimmed),
            )
        }

        // Diamond D-Z, Clarity, Proportions & LGD Screening intents (v0.8.1)
        if (listOf("tolkowsky", "diamond proportion", "crown angle", "pavilion angle", "fisheye", "nailhead").any { norm.contains(it) }) {
            out["lab.diamond_proportions"] = IntentHit(
                score = 148,
                reason = "Diamond cut proportions geometry intent",
                destination = UniversalDestination.Tool("DiamondGrading", subtoolId = "subtool:proportions", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("cvd vs hpht", "hpht vs cvd", "lgd screening", "diamond screening", "lab grown diamond", "lab-grown diamond", "diamondview", "type iia screener").any { norm.contains(it) }) {
            out["lab.lgd_screening"] = IntentHit(
                score = 148,
                reason = "Natural vs. lab-grown diamond screening intent",
                destination = UniversalDestination.Tool("DiamondGrading", subtoolId = "subtool:screening", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("d-z", "d to z", "diamond clarity", "vvs1", "vvs2", "vs1", "vs2", "si1", "si2", "4cs").any { norm.contains(it) }) {
            out["lab.diamond_grading"] = IntentHit(
                score = 145,
                reason = "Diamond D–Z color & clarity grading intent",
                destination = UniversalDestination.Tool("DiamondGrading", prefillQuery = rawTrimmed),
            )
        }

        // Jewelry Design, Styles, Settings, Finishes, Chains, Clasps, Enameling, Anatomy & Description Builder intents (v0.8.4)
        if (listOf("generate a professional jewelry description", "jewelry description", "description builder", "appraisal description").any { norm.contains(it) }) {
            out["tool.jewelry_description_builder"] = IntentHit(
                score = 155,
                reason = "Professional Jewelry Description Builder",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "subtool:description", prefillQuery = rawTrimmed),
            )
        }
        if ((norm.contains("bezel") && norm.contains("prong")) || listOf("compare bezel", "setting comparison").any { norm.contains(it) }) {
            out["atlas.gemstone_settings"] = IntentHit(
                score = 155,
                reason = "Side-by-side gemstone setting comparison",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "subtool:compare_settings", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("florentine", "surface finish", "satin finish", "brushed finish", "hammered finish", "reticulated").any { norm.contains(it) }) {
            out["atlas.surface_finishes"] = IntentHit(
                score = 154,
                reason = "Metal Surface Finishes reference",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:finishes", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("byzantine chain", "cuban link", "figaro chain", "herringbone chain", "spiga chain", "franco chain", "chain style").any { norm.contains(it) }) {
            out["atlas.chain_constructions"] = IntentHit(
                score = 154,
                reason = "Chain Styles & Link Construction Atlas",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:chains", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("brooch clasp", "c-clasp", "trombone clasp", "antique clasp", "omega back", "leverback", "box clasp", "lobster clasp").any { norm.contains(it) }) {
            out["atlas.clasps_findings"] = IntentHit(
                score = 154,
                reason = "Clasps, Findings & Mechanisms Atlas",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:clasps", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("plique", "cloisonne", "champleve", "basse-taille", "grisaille", "enamel", "filigree", "granulation", "mokume", "niello", "kundan").any { norm.contains(it) }) {
            out["atlas.decorative_enameling"] = IntentHit(
                score = 154,
                reason = "Decorative, Manufacturing & Enameling Atlas",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:enameling", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("necklace style", "identify a necklace", "lavalier", "sautoir", "festoon", "girandole", "dormeuse", "toi et moi").any { norm.contains(it) }) {
            out["atlas.jewelry_styles"] = IntentHit(
                score = 154,
                reason = "Jewelry Styles & Models Atlas",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "section:styles", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("jewelry anatomy", "ring anatomy", "parts of a ring", "brooch anatomy").any { norm.contains(it) }) {
            out["atlas.jewelry_anatomy"] = IntentHit(
                score = 154,
                reason = "Interactive Jewelry Anatomy diagrams",
                destination = UniversalDestination.Tool("JewelryDesignAtlas", subtoolId = "subtool:anatomy", prefillQuery = rawTrimmed),
            )
        }

        // Precious Metals & Professional Jeweler's Laboratory intents (v0.8.3)
        if (listOf("18k gold worth", "gold worth", "gold value", "melt value", "spot price", "scrap gold").any { norm.contains(it) }) {
            out["lab.precious_metals"] = IntentHit(
                score = 152,
                reason = "Precious metal melt value calculation",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:pm_value", prefillQuery = rawTrimmed),
            )
        }
        if ((norm.contains("18k") && norm.contains("14k")) || listOf("alloy dilution", "alloy enrichment", "dilute gold", "enrich gold", "zolotnik", "loth").any { norm.contains(it) }) {
            val cid = if (norm.contains("zolotnik") || norm.contains("loth")) "calc:pm_karat_fineness" else if (norm.contains("enrich")) "calc:pm_alloy_enrichment" else "calc:pm_alloy_dilution"
            out["lab.precious_metals"] = IntentHit(
                score = 152,
                reason = "Alloy dilution / fineness conversion intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("platinum ring", "ring band weight", "ring weight", "eternity band", "half eternity", "halo stone", "pave stone", "pavé stone", "bezel strip", "channel setting").any { norm.contains(it) }) {
            val cid = when {
                norm.contains("half eternity") -> "calc:rg_half_eternity"
                norm.contains("eternity") -> "calc:rg_eternity"
                norm.contains("halo") -> "calc:rg_halo"
                norm.contains("pave") || norm.contains("pavé") -> "calc:rg_pave"
                norm.contains("channel") -> "calc:rg_channel"
                norm.contains("bezel") -> "calc:rg_bezel"
                else -> "calc:rg_band_weight"
            }
            out["lab.rings_settings"] = IntentHit(
                score = 152,
                reason = "Ring & setting calculation intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("hollow bangle", "bangle weight", "tennis bracelet", "bangle size", "bracelet resizing").any { norm.contains(it) }) {
            val cid = when {
                norm.contains("tennis") -> "calc:br_tennis"
                norm.contains("bangle size") -> "calc:br_bangle_size"
                norm.contains("resiz") -> "calc:br_resize"
                else -> "calc:br_bangle_weight"
            }
            out["lab.bracelets_bangles"] = IntentHit(
                score = 152,
                reason = "Bracelet & bangle calculation intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("18-inch necklace", "18 inch necklace", "beads fit", "bead strand", "chain weight", "riviere", "rivière", "multi-strand").any { norm.contains(it) }) {
            val cid = when {
                norm.contains("chain weight") -> "calc:nk_chain_weight"
                norm.contains("riviere") || norm.contains("rivière") -> "calc:nk_diamond_riviere"
                norm.contains("multi") -> "calc:nk_multi_strand"
                else -> "calc:nk_bead_strand"
            }
            out["lab.necklaces_chains"] = IntentHit(
                score = 152,
                reason = "Necklace & strand calculation intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("rhodium coating", "coating thickness", "electroplating", "faraday", "current density", "plating thickness", "plating time").any { norm.contains(it) }) {
            val cid = when {
                norm.contains("time") || norm.contains("faraday") -> "calc:pl_deposition_time"
                norm.contains("current") -> "calc:pl_current_density"
                else -> "calc:pl_thickness_conv"
            }
            out["lab.plating_surface"] = IntentHit(
                score = 152,
                reason = "Plating & surface treatment calculation intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("wax-to-gold", "wax to gold", "wax to metal", "casting weight", "casting shrinkage", "casting yield", "wire gauge", "jump ring", "markup vs margin").any { norm.contains(it) }) {
            val cid = when {
                norm.contains("shrink") -> "calc:mf_casting_shrink"
                norm.contains("yield") -> "calc:mf_casting_yield"
                norm.contains("gauge") -> "calc:mf_wire_gauge"
                norm.contains("jump") -> "calc:mf_jump_ring"
                norm.contains("markup") || norm.contains("margin") -> "calc:mf_jewelry_pricing"
                else -> "calc:mf_wax_to_metal"
            }
            out["lab.manufacturing_bench"] = IntentHit(
                score = 152,
                reason = "Manufacturing & casting calculation intent",
                destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = cid, prefillQuery = rawTrimmed),
            )
        }

        // Colored Stone Clarity, Cutting Quality & Inclusion Plotter intents (v0.8.2)
        if (listOf("type i clarity", "type ii clarity", "type iii clarity", "type 1 clarity", "type 2 clarity", "type 3 clarity", "type iii", "colored stone clarity", "jardin").any { norm.contains(it) }) {
            out["lab.colored_stone_clarity"] = IntentHit(
                score = 148,
                reason = "Colored gemstone clarity type lookup",
                destination = UniversalDestination.Tool("ColoredStoneClarity", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("windowing", "extinction", "pavilion bulge", "cutting quality", "native cut", "windowing extinction").any { norm.contains(it) }) {
            out["lab.cutting_quality"] = IntentHit(
                score = 148,
                reason = "Colored stone cutting quality evaluation intent",
                destination = UniversalDestination.Tool("ColoredStoneClarity", subtoolId = "subtool:cutting", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("inclusion plotter", "plot inclusions", "plot emerald", "inclusion diagram", "crown pavilion plot", "clarity plot").any { norm.contains(it) }) {
            out["lab.inclusion_plotter"] = IntentHit(
                score = 148,
                reason = "Interactive Crown/Pavilion inclusion plotting intent",
                destination = UniversalDestination.Tool("ColoredStoneClarity", subtoolId = "subtool:plotter", prefillQuery = rawTrimmed),
            )
        }

        // Absorption Spectrum, UV Fluorescence & Refractometer intents (v0.8.0)
        if (Regex("""\b([4-6]\d{2}(?:\.\d)?|700)\s*nm\b""").containsMatchIn(norm) || listOf("spectrum", "spectroscope", "absorption line", "didymium", "653.5").any { norm.contains(it) }) {
            out["lab.absorption_spectra"] = IntentHit(
                score = 146,
                reason = "Absorption spectrum wavelength lookup",
                destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:spectra", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("lwuv", "swuv", "fluorescence", "phosphorescence", "chalky blue", "uv lamp", "365 nm", "254 nm").any { norm.contains(it) }) {
            out["lab.uv_fluorescence"] = IntentHit(
                score = 146,
                reason = "UV fluorescence diagnostic intent",
                destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:uv", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("refractometer", "shadow edge", "spot reading", "uniaxial", "biaxial").any { norm.contains(it) }) {
            out["lab.refractometer"] = IntentHit(
                score = 146,
                reason = "Interactive refractometer & optic sign intent",
                destination = UniversalDestination.Tool("OpticsLab", subtoolId = "subtool:refractometer", prefillQuery = rawTrimmed),
            )
        }

        // Gemstone Origins & Optical Phenomena intents (v0.7.8)
        if (listOf("mogok", "montepuez", "kafubu", "panjshir", "ilakaka", "merelani", "lightning ridge", "nishapur", "golconda", "provenance checklist", "gemstone origin", "origin comparison").any { norm.contains(it) }) {
            val sub = when {
                norm.contains("provenance") -> "subtool:provenance"
                norm.contains(" vs ") -> "subtool:compare"
                else -> null
            }
            out["ref.origins_atlas"] = IntentHit(
                score = 144,
                reason = "Gemstone origins & provenance intent",
                destination = UniversalDestination.Tool("OriginsPhenomena", subtoolId = sub, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("asterism", "chatoyancy", "cat's eye", "cats eye", "adularescence", "labradorescence", "aventurescence", "play of color", "tenebrescence", "schiller", "optical phenomena", "star ruby").any { norm.contains(it) }) {
            out["ref.optical_phenomena"] = IntentHit(
                score = 144,
                reason = "Optical phenomena reference intent",
                destination = UniversalDestination.Tool("OriginsPhenomena", subtoolId = "subtool:phenomena", prefillQuery = rawTrimmed),
            )
        }

        // Treatments, Enhancement Codes & Synthetic Separation intents (v0.7.7)
        if (listOf("opticon", "cedarwood", "emerald filler", "emerald oil", "oil vs resin", "agta code", "enhancement code", "lead glass", "beryllium diffusion", "type b jade").any { norm.contains(it) }) {
            val sub = if (listOf("opticon", "cedarwood", "emerald filler", "emerald oil", "oil vs resin").any { norm.contains(it) }) "subtool:emerald" else null
            out["lab.treatments_synthetics"] = IntentHit(
                score = 144,
                reason = "Treatment & enhancement code intent",
                destination = UniversalDestination.Tool("TreatmentsSynthetics", subtoolId = sub, prefillQuery = rawTrimmed),
            )
        }
        if (listOf("curved striae", "flux veil", "chevron zoning", "nail head", "synthetic ruby", "synthetic sapphire", "synthetic emerald", "garnet topped doublet", "opal doublet", "tabby extinction", "natural vs synthetic").any { norm.contains(it) }) {
            out["lab.separation_assistant"] = IntentHit(
                score = 144,
                reason = "Natural vs. synthetic/simulant separation intent",
                destination = UniversalDestination.Tool("TreatmentsSynthetics", subtoolId = "subtool:separation", prefillQuery = rawTrimmed),
            )
        }

        // Gemstone Encyclopedia & Comparison intent (v0.7.6)
        if (listOf("compare ruby", "ruby vs", "emerald vs", "sapphire vs", "jadeite vs", "diamond vs moissanite", "compare gemstone", "compare gem").any { norm.contains(it) }) {
            out["ref.gemstone_comparison"] = IntentHit(
                score = 142,
                reason = "Side-by-side gemstone comparison intent",
                destination = UniversalDestination.Tool("GemstoneEncyclopedia", subtoolId = "subtool:compare", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("ultrasonic", "steam clean", "gem care", "gemstone care", "durability", "wearability").any { norm.contains(it) }) {
            out["ref.gemstone_encyclopedia"] = IntentHit(
                score = 136,
                reason = "Gemstone care & durability advisor",
                destination = UniversalDestination.Tool("GemstoneEncyclopedia", subtoolId = "subtool:care"),
            )
        }

        // Diamond Price Calculator intents (MA-008)
        if (listOf("diamond price", "rapaport", "rap price", "back of rap", "discount off rap", "price matrix", "price per carat", "diamond discount").any { norm.contains(it) }) {
            val sub = when {
                norm.contains("matrix") -> "subtool:matrix"
                norm.contains("memory") -> "subtool:memory"
                norm.contains("import") || norm.contains("csv") -> "subtool:setup"
                else -> null
            }
            out["calc.diamond_price_calculator"] = IntentHit(
                score = 154,
                reason = "Diamond Price Calculator intent",
                destination = UniversalDestination.Tool("DiamondPriceCalculator", subtoolId = sub, prefillQuery = rawTrimmed),
            )
        }

        // Birthstones, Anniversaries & Gemstone Traditions intents (v1.0.0-rc4)
        if (listOf("birthstone", "birthstones", "birth month", "january birthstone", "february birthstone", "march birthstone", "april birthstone", "may birthstone", "june birthstone", "july birthstone", "august birthstone", "september birthstone", "october birthstone", "november birthstone", "december birthstone").any { norm.contains(it) }) {
            out["tool.birthstone_finder"] = IntentHit(
                score = 152,
                reason = "Birthstone Finder intent",
                destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:birthstone", prefillQuery = rawTrimmed),
            )
            out["ref.birthstones_traditions"] = IntentHit(
                score = 132,
                reason = "Birthstones, Anniversaries & Traditions module",
                destination = UniversalDestination.Tool("BirthstonesTraditions", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("anniversary", "wedding anniversary", "silver jubilee", "golden jubilee", "diamond jubilee", "platinum jubilee", "pearl jubilee", "ruby jubilee").any { norm.contains(it) }) {
            out["tool.anniversary_finder"] = IntentHit(
                score = 152,
                reason = "Wedding Anniversary Finder intent",
                destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:anniversary", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("gift finder", "jewelry gift", "gemstone gift", "push present", "birthday gift", "anniversary gift").any { norm.contains(it) }) {
            out["tool.jewelry_gift_finder"] = IntentHit(
                score = 150,
                reason = "Jewelry Gift Finder intent",
                destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = "subtool:gift", prefillQuery = rawTrimmed),
            )
        }
        if (listOf("navaratna", "zodiac gem", "zodiac gemstone", "planetary gem", "day of week gem", "gemstone folklore", "gemstone symbolism", "hoshen", "acrostic").any { norm.contains(it) }) {
            val sub = if (norm.contains("navaratna") || norm.contains("planetary")) "subtool:planetary"
            else if (norm.contains("zodiac")) "subtool:zodiac"
            else "subtool:folklore"
            out["ref.birthstones_traditions"] = IntentHit(
                score = 148,
                reason = "Gemstone traditions & cultural folklore intent",
                destination = UniversalDestination.Tool("BirthstonesTraditions", subtoolId = sub, prefillQuery = rawTrimmed),
            )
        }

        // 10. Trade color terms (v0.7.5 Gemstone Trade Color Terminology Atlas implemented!)
        if (listOf("pigeon blood", "pigeons blood", "royal blue", "cornflower", "kashmir blue", "padparadscha", "paraiba", "jedi", "mandarin", "santa maria", "imperial jade", "imperial topaz", "muzo green", "tsavorite").any { norm.contains(it) }) {
            out["ref.trade_color_terms"] = IntentHit(
                score = 142,
                reason = "Gemstone Trade Color Terminology match",
                destination = UniversalDestination.Tool("TradeColorTerms", prefillQuery = rawTrimmed),
            )
            out["ref.color_lab"] = IntentHit(
                score = 88,
                reason = "Hue, Tone & Saturation reference",
                destination = UniversalDestination.Tool("ColorReference"),
            )
        }
        // Historical jewelry eras (v0.7.3 Jewelry History Atlas implemented!)
        if (listOf("1920s", "1930s", "1940s", "1800s", "art deco", "victorian", "georgian", "edwardian", "art nouveau", "belle epoque", "jewelry history", "antique jewelry", "persian jewelry", "mughal", "ottoman", "mourning jewelry").any { norm.contains(it) }) {
            val sub = if (norm.contains("mourning")) "subtool:mourning" else null
            val prefill = when {
                norm.contains("1920s") || norm.contains("art deco") -> "Art Deco"
                norm.contains("georgian") -> "Georgian"
                norm.contains("edwardian") || norm.contains("belle epoque") -> "Belle Époque / Edwardian"
                norm.contains("art nouveau") -> "Art Nouveau"
                norm.contains("persia") -> "Persia / Iran"
                else -> rawTrimmed
            }
            out["history.jewelry_atlas"] = IntentHit(
                score = 140,
                reason = "Jewelry History Atlas match",
                destination = UniversalDestination.Tool("JewelryHistory", subtoolId = sub, prefillQuery = prefill),
            )
        }
        // Fineness / precious metal codes (until v0.8.3 Hallmark Lab ships) -> implemented Dictionary & Unit Converter
        if (listOf("750", "585", "925", "950", "hallmark", "karat").any { it in tokens }) {
            out["ref.dictionary"] = IntentHit(
                score = 110,
                reason = "Implemented terminology lookup",
                destination = UniversalDestination.Tool("Glossary", prefillQuery = rawTrimmed),
            )
            out["calc.units"] = IntentHit(
                score = 88,
                reason = "Precious metal mass units",
                destination = UniversalDestination.Tool("Units"),
            )
        }

        return out
    }
}
