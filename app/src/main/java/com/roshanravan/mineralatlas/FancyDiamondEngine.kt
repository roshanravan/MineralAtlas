package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.color.*
import kotlin.math.abs
import kotlin.math.min

/**
 * Pure Kotlin (KMP-ready) domain engine for the MineralAtlas Fancy Color Diamond Laboratory.
 *
 * Scientific guardrails:
 * - Zero Android framework imports so this file can move directly into future KMP `commonMain`.
 * - Strictly separates official GIA colored diamond nomenclature from Gemewizard shorthand and
 *   colored-gemstone conventions.
 * - Illustrative swatch hex colors are strictly visual aids — NEVER maps RGB/HSV/HSL values to
 *   a fancy color grade and NEVER performs automated natural-vs-treated origin determination.
 * - Supports explicit "Unknown / Not examined" states across examination fields.
 */

internal enum class NomenclatureSystem(val label: String, val badge: String) {
    GiaDiamond("GIA Colored Diamond", "GIA"),
    GemewizardShorthand("Gemewizard Shorthand", "Gemewizard"),
}

internal data class FancyDiamondSource(
    val id: String,
    val title: String,
    val author: String?,
    val publisher: String?,
    val year: Int,
    val notes: String?,
)

internal data class DiamondHueSpec(
    val id: String,
    val wheelOrder: Int,
    val name: String,
    val category: String,
    val dominantFamily: String,
    val warmth: String,
    val isSpecial: Boolean,
    val modifierRole: String,
    val validGrades: List<String>,
    val dzTransition: String,
    val lowSatConsolidation: String,
    val swatchHex: String,
    val notes: String,
    val sourceId: String,
    val locator: String,
)

internal data class DiamondGradeTerm(
    val id: String,
    val rankOrder: Int,
    val name: String,
    val toneRange: String,
    val saturationRange: String,
    val appliesToYellow: Boolean,
    val appliesToBluePink: Boolean,
    val appliesToWhiteBlack: Boolean,
    val notes: String,
    val sourceId: String,
    val locator: String,
)

internal data class GemewizardNotationSpec(
    val id: String,
    val code: String,
    val fullDescription: String,
    val dominantHue: String,
    val modifierStrength: String,
    val systemBoundaryNote: String,
    val sourceId: String,
    val locator: String,
)

internal data class ColorCauseRecord(
    val id: String,
    val name: String,
    val defectCode: String,
    val opticalMechanism: String,
    val spectralFeatures: String,
    val typicalHues: String,
    val diamondTypes: String,
    val luminescence: String,
    val stabilityNotes: String,
    val sourceId: String,
    val locator: String,
)

internal data class DiamondTypeProfile(
    val id: String,
    val typeCode: String,
    val parentType: String,
    val impurityStructure: String,
    val irFeatures: String,
    val swuvTransparency: String,
    val electricalConductivity: String,
    val typicalColors: String,
    val rarityNote: String,
    val sourceId: String,
    val locator: String,
)

internal data class TreatmentScreeningRecord(
    val id: String,
    val processName: String,
    val category: String,
    val targetColors: String,
    val visualMicroscopicCues: String,
    val spectroscopicLabCues: String,
    val reportingPolicy: String,
    val cautionNote: String,
    val sourceId: String,
    val locator: String,
)

internal data class DiamondTerminologyRecord(
    val id: String,
    val term: String,
    val classification: String,
    val officialGiaEquivalent: String,
    val description: String,
    val tradeCaution: String,
    val sourceId: String,
    val locator: String,
)

internal data class DiamondStudyPoint(
    val seriesName: String,
    val metricUnit: String,
    val label: String,
    val displayOrder: Int,
    val countValue: Int?,
    val percentValue: Double,
    val subValueA: Int?,
    val subLabelA: String?,
    val subValueB: Int?,
    val subLabelB: String?,
    val notes: String?,
)

internal data class DiamondStudySummary(
    val id: String,
    val title: String,
    val authors: String,
    val year: Int,
    val sampleSize: Int,
    val hueFocus: String,
    val summary: String,
    val sourceId: String,
    val locator: String,
    val series: List<DiamondStudyPoint>,
)

internal data class NotableDiamondProfile(
    val id: String,
    val name: String,
    val weightCt: Double,
    val giaColorGrade: String,
    val diamondType: String,
    val cutShape: String,
    val clarityGrade: String,
    val notableYear: String,
    val originProvenance: String,
    val scientificHighlights: String,
    val swatchHex: String,
    val sourceId: String,
    val locator: String,
)

internal data class DiamondLabDataset(
    val isPrivateDatabase: Boolean,
    val sources: Map<String, FancyDiamondSource>,
    val hues: List<DiamondHueSpec>,
    val gradeTerms: List<DiamondGradeTerm>,
    val gemewizardNotations: List<GemewizardNotationSpec>,
    val colorCauses: List<ColorCauseRecord>,
    val diamondTypes: List<DiamondTypeProfile>,
    val treatmentsScreening: List<TreatmentScreeningRecord>,
    val terminology: List<DiamondTerminologyRecord>,
    val studies: List<DiamondStudySummary>,
    val notableDiamonds: List<NotableDiamondProfile>,
) {
    val circleHues: List<DiamondHueSpec> get() = hues.filter { !it.isSpecial }.sortedBy { it.wheelOrder }
    val specialHues: List<DiamondHueSpec> get() = hues.filter { it.isSpecial }.sortedBy { it.wheelOrder }

    fun findHue(name: String): DiamondHueSpec? =
        hues.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun sourceOf(sourceId: String): FancyDiamondSource? = sources[sourceId]
}

internal data class BuiltColorDescription(
    val formattedDescription: String,
    val dominantHue: String,
    val modifyingComponents: List<String>,
    val gradeTerm: String,
    val colorDistribution: String,
    val isValidForHue: Boolean,
    val guidanceNotes: List<String>,
    val swatchHex: String,
)

internal data class InterpretedColorDescription(
    val rawInput: String,
    val system: NomenclatureSystem,
    val recognizedGrade: String?,
    val dominantHue: String?,
    val modifiers: List<String>,
    val matchedHueSpec: DiamondHueSpec?,
    val interpretationSummary: String,
    val warnings: List<String>,
    val giaEquivalenceNote: String?,
)

internal data class ColorComparisonSpecimen(
    val title: String,
    val grade: String,
    val modifier: String?,
    val hueName: String,
    val diamondType: String = UNKNOWN_STATE,
    val notes: String = "",
)

internal data class FancyColorPerceptualPoint(
    val lab: CieLab,
    val okLch: OkLch,
    val mappedRgb: GamutMappedRgb,
    val basis: ColorDataBasis = ColorDataBasis.EDUCATIONAL_SIMULATION,
)

internal data class FancyColorPerceptualDelta(
    val deltaE2000: Double,
    val deltaL: Double,
    val deltaC: Double,
    val deltaH: Double,
)

internal data class FancyColorComparison(
    val left: ColorComparisonSpecimen,
    val right: ColorComparisonSpecimen,
    val leftBuilt: BuiltColorDescription,
    val rightBuilt: BuiltColorDescription,
    val hueStepDistance: Int?,
    val gradeRankDelta: Int?,
    val sameWarmthFamily: Boolean,
    val keyDifferences: List<String>,
    val leftPerceptual: FancyColorPerceptualPoint? = null,
    val rightPerceptual: FancyColorPerceptualPoint? = null,
    val perceptualDelta: FancyColorPerceptualDelta? = null,
)

internal data class SavedDiamondDescription(
    val id: String,
    val description: String,
    val hueName: String,
    val grade: String,
    val modifier: String?,
    val distribution: String,
    val diamondType: String,
    val notes: String,
    val createdEpochMs: Long,
)

internal const val UNKNOWN_STATE = "Unknown / Not examined"

internal object FancyDiamondEngine {
    val ALL_9_GIA_GRADES: List<String> = listOf(
        "Faint",
        "Very Light",
        "Light",
        "Fancy Light",
        "Fancy",
        "Fancy Intense",
        "Fancy Vivid",
        "Fancy Deep",
        "Fancy Dark",
    )

    val YELLOW_BROWN_GIA_GRADES: List<String> = listOf(
        "Fancy Light",
        "Fancy",
        "Fancy Intense",
        "Fancy Vivid",
        "Fancy Deep",
        "Fancy Dark",
    )

    val FANCY_ONLY_GRADES: List<String> = listOf("Fancy")

    val OPTIONAL_LOW_SAT_MODIFIERS: List<String> = listOf(
        "None",
        "Grayish",
        "Gray",
        "Brownish",
        "Brown",
        "Purplish",
        "Pinkish",
        "Orangy",
        "Yellowish",
        "Greenish",
        "Bluish",
        "Violetish",
        UNKNOWN_STATE,
    )

    val COLOR_DISTRIBUTIONS: List<String> = listOf(
        UNKNOWN_STATE,
        "Even",
        "Uneven",
    )

    val DIAMOND_TYPE_CHOICES: List<String> = listOf(
        UNKNOWN_STATE,
        "Type IaA",
        "Type IaB",
        "Type IaAB",
        "Type Ib",
        "Type IIa",
        "Type IIb",
    )

    private val GRADE_RANK: Map<String, Int> = ALL_9_GIA_GRADES.withIndex().associate { it.value.lowercase() to (it.index + 1) }

    // Ordered longest-first so multi-word grades match before shorter prefixes
    private val ORDERED_GRADES_FOR_PARSING: List<String> = listOf(
        "Fancy Intense",
        "Fancy Vivid",
        "Fancy Light",
        "Fancy Deep",
        "Fancy Dark",
        "Very Light",
        "Fancy",
        "Light",
        "Faint",
    )

    private val GIA_MODIFIER_WORDS: List<String> = listOf(
        "grayish",
        "greyish",
        "gray",
        "grey",
        "brownish",
        "brown",
        "purplish",
        "purple",
        "pinkish",
        "orangy",
        "orangey",
        "yellowish",
        "greenish",
        "bluish",
        "violetish",
        "reddish",
    )

    private val GEMEWIZARD_HUE_CODES: Map<Char, String> = mapOf(
        'R' to "Red",
        'O' to "Orange",
        'Y' to "Yellow",
        'G' to "Green",
        'B' to "Blue",
        'V' to "Violet",
        'P' to "Pink / Purple (context-dependent in Gemewizard)",
    )

    private val GEMEWIZARD_MODIFIER_CHAR: Map<Char, String> = mapOf(
        'r' to "reddish",
        'o' to "orangy",
        'y' to "yellowish",
        'g' to "greenish",
        'b' to "bluish",
        'v' to "violetish",
        'p' to "purplish",
        'k' to "pinkish",
        'n' to "brownish",
    )

    fun validGradesForHue(dataset: DiamondLabDataset, hueName: String): List<String> =
        dataset.findHue(hueName)?.validGrades ?: ALL_9_GIA_GRADES

    fun gradeRank(grade: String?): Int? = grade?.trim()?.lowercase()?.let { GRADE_RANK[it] }

    /**
     * Compose an educational GIA colored diamond description with strict hue-specific validation.
     * Never derives grades from RGB/HSV/HSL values and never infers natural vs. treated origin.
     */
    fun buildGiaColorDescription(
        dataset: DiamondLabDataset,
        grade: String,
        optionalModifier: String?,
        hueName: String,
        distribution: String = UNKNOWN_STATE,
        isMountedRange: Boolean = false,
        upperRangeGrade: String? = null,
    ): BuiltColorDescription {
        val hueSpec = dataset.findHue(hueName)
        val validGrades = hueSpec?.validGrades ?: ALL_9_GIA_GRADES
        val cleanGrade = grade.trim().ifBlank { UNKNOWN_STATE }
        val cleanModifier = optionalModifier?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("None", ignoreCase = true) && it != UNKNOWN_STATE
        }
        val cleanDistribution = distribution.trim().ifBlank { UNKNOWN_STATE }

        val notes = mutableListOf<String>()
        val isUnknownGrade = cleanGrade == UNKNOWN_STATE
        val validForHue = isUnknownGrade || validGrades.any { it.equals(cleanGrade, ignoreCase = true) }

        if (!validForHue && hueSpec != null) {
            notes += if (hueSpec.validGrades == FANCY_ONLY_GRADES) {
                "GIA assigns 'Fancy' only for ${hueSpec.name} diamonds (${hueSpec.dzTransition})."
            } else {
                "'$cleanGrade' is outside standard GIA Fancy grades for ${hueSpec.name}. Valid GIA grades: ${hueSpec.validGrades.joinToString(", ")}. ${hueSpec.dzTransition}"
            }
        }

        if (hueSpec != null && cleanModifier != null) {
            if (hueSpec.name.equals("White", ignoreCase = true) || hueSpec.name.equals("Black", ignoreCase = true)) {
                notes += "GIA typically reports opalescent white and opaque black diamonds simply as 'Fancy ${hueSpec.name.lowercase()}' without secondary hue modifiers."
            }
            if (cleanModifier.equals("Brownish", ignoreCase = true) || cleanModifier.equals("Brown", ignoreCase = true)) {
                if (hueSpec.warmth.startsWith("Cool")) {
                    notes += "Cool hues (${hueSpec.name}) typically consolidate toward Grayish/Gray at low saturation rather than Brownish."
                }
            }
            if (cleanModifier.equals("Grayish", ignoreCase = true) || cleanModifier.equals("Gray", ignoreCase = true)) {
                if (hueSpec.name.equals("Red", ignoreCase = true) || hueSpec.name.equals("Orange", ignoreCase = true)) {
                    notes += "Warm red/orange hues typically shift toward Pink or Brownish/Brown at lower saturation."
                }
            }
            if (hueSpec.name.lowercase().contains(cleanModifier.lowercase().removeSuffix("ish"))) {
                notes += "Modifier '$cleanModifier' overlaps with hue '${hueSpec.name}'; avoid duplicating the same color family."
            }
        }

        val hueLower = hueName.trim().lowercase()
        val gradePart = when {
            isUnknownGrade -> "[Grade not examined]"
            isMountedRange && !upperRangeGrade.isNullOrBlank() && upperRangeGrade != UNKNOWN_STATE && upperRangeGrade != cleanGrade ->
                "$cleanGrade to $upperRangeGrade"
            else -> cleanGrade
        }
        if (isMountedRange) {
            notes += "Mounted colored diamonds are reported as a grade range (e.g., Fancy Light to Fancy) because settings affect light return."
        }

        val modifierPart = cleanModifier?.lowercase()
        val formatted = buildList {
            add(gradePart)
            if (modifierPart != null) add(modifierPart)
            add(hueLower)
        }.joinToString(" ")

        // Determine dominant final hue & modifying parts
        val hueTokens = hueLower.split(" ", "-").filter(String::isNotBlank)
        val dominant = hueTokens.lastOrNull()?.replaceFirstChar { it.uppercase() } ?: hueName
        val modifyingList = buildList {
            if (cleanModifier != null) add(cleanModifier)
            if (hueTokens.size > 1) {
                addAll(hueTokens.dropLast(1).map { it.replaceFirstChar(Char::uppercase) })
            }
        }.distinct()

        if (hueSpec != null && hueTokens.size > 1) {
            notes += "In GIA colored diamond nomenclature, the final term ('$dominant') is always the dominant color."
        }
        if (cleanDistribution != UNKNOWN_STATE) {
            notes += "Color distribution ($cleanDistribution) is reported separately from the Fancy grade."
        }
        notes += "Educational description aid only — official grades require face-up visual comparison against physical masterstones in a standardized daylight box."

        return BuiltColorDescription(
            formattedDescription = formatted,
            dominantHue = dominant,
            modifyingComponents = modifyingList,
            gradeTerm = if (isMountedRange && !upperRangeGrade.isNullOrBlank() && upperRangeGrade != UNKNOWN_STATE) {
                "$cleanGrade to $upperRangeGrade"
            } else {
                cleanGrade
            },
            colorDistribution = cleanDistribution,
            isValidForHue = validForHue,
            guidanceNotes = notes,
            swatchHex = hueSpec?.swatchHex ?: "#90A4AE",
        )
    }

    /**
     * Interpret either a GIA colored diamond description OR a Gemewizard shorthand string,
     * keeping the two conventions strictly separated.
     */
    fun interpretColorDescription(
        dataset: DiamondLabDataset,
        rawInput: String,
        system: NomenclatureSystem,
    ): InterpretedColorDescription {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return InterpretedColorDescription(
                rawInput = rawInput,
                system = system,
                recognizedGrade = null,
                dominantHue = null,
                modifiers = emptyList(),
                matchedHueSpec = null,
                interpretationSummary = "Enter a color description to inspect its grade, dominant hue, and modifying components.",
                warnings = emptyList(),
                giaEquivalenceNote = null,
            )
        }
        return when (system) {
            NomenclatureSystem.GiaDiamond -> interpretGia(dataset, trimmed)
            NomenclatureSystem.GemewizardShorthand -> interpretGemewizard(dataset, trimmed)
        }
    }

    private fun interpretGia(dataset: DiamondLabDataset, input: String): InterpretedColorDescription {
        val warnings = mutableListOf<String>()
        // Detect accidental Gemewizard shorthand or colored-stone phrasing inside GIA mode
        if (Regex("""\b(sl|st)[a-z][A-Z]\b""").containsMatchIn(input) ||
            Regex("""\b[A-Z]{2}/[A-Z]{2}\b""").containsMatchIn(input)
        ) {
            warnings += "Input contains Gemewizard shorthand (e.g., slpP, stpR, GY/YG). Switch to Gemewizard Shorthand mode to decode it; GIA colored diamond reports do not use this shorthand."
        }
        if (Regex("""\b(slightly|strongly|very strongly|moderately)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input)) {
            warnings += "Words like 'slightly' or 'strongly' belong to colored-gemstone or Gemewizard descriptions, not official GIA colored diamond report nomenclature."
        }
        if (Regex("""\b(olive|canary|champagne|cognac|peacock|chocolate)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input)) {
            warnings += "Commercial/historical trade term detected (e.g., canary, champagne, olive). GIA reports use its 27-hue circle + Pink/Brown/Gray/White/Black terms."
        }

        val lower = input.lowercase().replace(Regex("""\s+"""), " ")
        var remainder = lower
        var detectedGrade: String? = null
        for (grade in ORDERED_GRADES_FOR_PARSING) {
            val gLow = grade.lowercase()
            if (remainder == gLow || remainder.startsWith("$gLow ")) {
                detectedGrade = grade
                remainder = remainder.removePrefix(gLow).trim()
                break
            }
        }

        // Handle mounted range e.g. "Fancy Light to Fancy yellow"
        if (detectedGrade != null && remainder.startsWith("to ")) {
            val afterTo = remainder.removePrefix("to ").trim()
            for (grade in ORDERED_GRADES_FOR_PARSING) {
                val gLow = grade.lowercase()
                if (afterTo.startsWith("$gLow ")) {
                    detectedGrade = "$detectedGrade to $grade"
                    remainder = afterTo.removePrefix(gLow).trim()
                    break
                }
            }
        }

        // Extract leading low-saturation / secondary modifiers until remainder matches a known hue
        val matchedModifiers = mutableListOf<String>()
        var matchedHue: DiamondHueSpec? = dataset.hues.firstOrNull { it.name.equals(remainder, ignoreCase = true) }

        if (matchedHue == null && remainder.isNotEmpty()) {
            val words = remainder.split(" ").toMutableList()
            while (words.size > 1 && matchedHue == null) {
                val candidateFull = words.joinToString(" ")
                matchedHue = dataset.hues.firstOrNull { it.name.equals(candidateFull, ignoreCase = true) }
                if (matchedHue != null) break
                val first = words.first()
                if (first in GIA_MODIFIER_WORDS || first.endsWith("ish") || first.contains("-")) {
                    matchedModifiers += first.replaceFirstChar(Char::uppercase)
                    words.removeAt(0)
                    matchedHue = dataset.hues.firstOrNull { it.name.equals(words.joinToString(" "), ignoreCase = true) }
                } else {
                    break
                }
            }
            if (matchedHue == null && words.isNotEmpty()) {
                val lastWord = words.last()
                if (lastWord.contains("-")) {
                    val parts = lastWord.split("-")
                    if (parts.size == 2) {
                        matchedModifiers += parts[0].replaceFirstChar(Char::uppercase)
                        matchedHue = dataset.findHue(parts[1])
                    }
                } else {
                    matchedHue = dataset.findHue(lastWord)
                    if (matchedHue != null && words.size > 1) {
                        matchedModifiers += words.dropLast(1).map { it.replaceFirstChar(Char::uppercase) }
                    }
                }
            }
        }

        val dominantHue = matchedHue?.let { spec ->
            spec.name.split(" ", "-").lastOrNull()?.replaceFirstChar(Char::uppercase) ?: spec.name
        } ?: remainder.split(" ", "-").lastOrNull()?.takeIf(String::isNotBlank)?.replaceFirstChar(Char::uppercase)

        // Include internal hue modifiers (e.g., "Yellowish" in "Yellowish Green")
        val allModifiers = buildList {
            addAll(matchedModifiers)
            matchedHue?.name?.split(" ", "-")?.dropLast(1)?.forEach { token ->
                val clean = token.replaceFirstChar(Char::uppercase)
                if (none { it.equals(clean, ignoreCase = true) }) add(clean)
            }
        }

        // Validate grade applicability against matched hue
        val singleGrade = detectedGrade?.substringBefore(" to ")
        if (singleGrade != null && matchedHue != null && matchedHue.validGrades.none { it.equals(singleGrade, ignoreCase = true) }) {
            warnings += "'$singleGrade' is not a standard GIA Fancy grade for ${matchedHue.name} (${matchedHue.dzTransition})."
        }

        val summary = buildString {
            append(detectedGrade ?: "No GIA Fancy grade specified")
            append(" · Dominant: ")
            append(dominantHue ?: UNKNOWN_STATE)
            if (allModifiers.isNotEmpty()) {
                append(" · Modifiers: ")
                append(allModifiers.joinToString(", "))
            }
            if (matchedHue != null) {
                append(" (${matchedHue.category})")
            }
        }

        return InterpretedColorDescription(
            rawInput = input,
            system = NomenclatureSystem.GiaDiamond,
            recognizedGrade = detectedGrade,
            dominantHue = dominantHue,
            modifiers = allModifiers,
            matchedHueSpec = matchedHue,
            interpretationSummary = summary,
            warnings = warnings,
            giaEquivalenceNote = matchedHue?.lowSatConsolidation,
        )
    }

    private fun interpretGemewizard(dataset: DiamondLabDataset, input: String): InterpretedColorDescription {
        val warnings = mutableListOf(
            "Gemewizard Diamond Mode shorthand is a commercial communication system and MUST be kept separate from official GIA colored diamond report terminology."
        )
        val lower = input.lowercase().replace(Regex("""\s+"""), " ")
        var detectedGrade: String? = null
        var rest = input
        for (g in ORDERED_GRADES_FOR_PARSING) {
            if (lower.startsWith(g.lowercase() + " ") || lower == g.lowercase()) {
                detectedGrade = g
                rest = input.substring(g.length).trim()
                break
            }
        }
        if (detectedGrade != null && (detectedGrade.equals("Faint", true) || detectedGrade.equals("Very Light", true) || detectedGrade.equals("Fancy Deep", true))) {
            warnings += "Gemewizard Diamond Mode help sheet lists 6 fancy grades (Light, Fancy Light, Fancy, Fancy Intense, Fancy Vivid, Fancy Dark); '$detectedGrade' is an extended or GIA grade."
        }

        // Pattern 1: Equal hue notation e.g. GY/YG
        val equalMatch = Regex("""\b([ROYGBVP])([ROYGBVP])/([ROYGBVP])([ROYGBVP])\b""").find(rest)
        if (equalMatch != null) {
            val c1 = GEMEWIZARD_HUE_CODES[equalMatch.groupValues[1].first()] ?: equalMatch.groupValues[1]
            val c2 = GEMEWIZARD_HUE_CODES[equalMatch.groupValues[2].first()] ?: equalMatch.groupValues[2]
            return InterpretedColorDescription(
                rawInput = input,
                system = NomenclatureSystem.GemewizardShorthand,
                recognizedGrade = detectedGrade,
                dominantHue = "Equal $c1 / $c2",
                modifiers = listOf("Equal dual-hue notation (${equalMatch.value})"),
                matchedHueSpec = null,
                interpretationSummary = "${detectedGrade ?: "Grade unspecified"} · Equal amounts of $c1 and $c2 (${equalMatch.value}).",
                warnings = warnings,
                giaEquivalenceNote = "In GIA nomenclature there is no equal dual-hue shorthand: the final hue is always dominant (e.g., Green-Yellow = yellow dominant; Yellow-Green = green dominant).",
            )
        }

        // Pattern 2: Shorthand like slpP, stpR, slgY
        val shortMatch = Regex("""\b(sl|st)([roygbvpknc])([ROYGBVP])\b""").find(rest)
        if (shortMatch != null) {
            val strength = if (shortMatch.groupValues[1] == "sl") "slightly" else "strongly"
            val modWord = GEMEWIZARD_MODIFIER_CHAR[shortMatch.groupValues[2].first()] ?: shortMatch.groupValues[2]
            val domCode = shortMatch.groupValues[3].first()
            val domName = when (domCode) {
                'P' -> if (shortMatch.groupValues[2] == "p" && strength == "slightly") "Pink" else "Pink / Purple"
                else -> GEMEWIZARD_HUE_CODES[domCode] ?: domCode.toString()
            }
            val giaHint = if (strength == "strongly") {
                "GIA expresses strong modifying hues via hyphenation (e.g., Purple-Red) without the word 'strongly'."
            } else {
                "GIA uses the '-ish' modifier directly (e.g., Purplish Pink) without the word 'slightly'."
            }
            return InterpretedColorDescription(
                rawInput = input,
                system = NomenclatureSystem.GemewizardShorthand,
                recognizedGrade = detectedGrade,
                dominantHue = domName,
                modifiers = listOf("$strength $modWord"),
                matchedHueSpec = dataset.findHue(domName.substringBefore(" /")),
                interpretationSummary = "${detectedGrade ?: "Grade unspecified"} · $strength $modWord $domName (${shortMatch.value}).",
                warnings = warnings,
                giaEquivalenceNote = giaHint,
            )
        }

        // Fallback descriptive Gemewizard text
        return InterpretedColorDescription(
            rawInput = input,
            system = NomenclatureSystem.GemewizardShorthand,
            recognizedGrade = detectedGrade,
            dominantHue = rest.split(" ").lastOrNull()?.replaceFirstChar(Char::uppercase),
            modifiers = rest.split(" ").dropLast(1).filter(String::isNotBlank),
            matchedHueSpec = dataset.findHue(rest),
            interpretationSummary = "${detectedGrade ?: "Grade unspecified"} · $rest (Gemewizard descriptive format).",
            warnings = warnings,
            giaEquivalenceNote = "Confirm hue and grade independently against GIA's 27-hue circle and 9 Fancy-grade terms before citing as a GIA grade.",
        )
    }

    /**
     * Compare two fancy colored diamond descriptions side by side across GIA color space.
     */
    fun compareFancyColors(
        dataset: DiamondLabDataset,
        left: ColorComparisonSpecimen,
        right: ColorComparisonSpecimen,
    ): FancyColorComparison {
        val leftBuilt = buildGiaColorDescription(dataset, left.grade, left.modifier, left.hueName)
        val rightBuilt = buildGiaColorDescription(dataset, right.grade, right.modifier, right.hueName)
        val leftHue = dataset.findHue(left.hueName)
        val rightHue = dataset.findHue(right.hueName)

        val stepDistance = if (leftHue != null && rightHue != null && !leftHue.isSpecial && !rightHue.isSpecial) {
            val raw = abs(leftHue.wheelOrder - rightHue.wheelOrder)
            min(raw, 27 - raw)
        } else {
            null
        }

        val leftRank = gradeRank(left.grade)
        val rightRank = gradeRank(right.grade)
        val rankDelta = if (leftRank != null && rightRank != null) rightRank - leftRank else null

        val sameWarmth = leftHue != null && rightHue != null && leftHue.warmth == rightHue.warmth

        val diffs = buildList {
            if (leftBuilt.formattedDescription.equals(rightBuilt.formattedDescription, ignoreCase = true)) {
                add("Both specimens share the same verbal GIA color description; visual comparison still depends on exact position within the color-space volume and cut geometry.")
            } else {
                add("Left: ${leftBuilt.formattedDescription} (dominant: ${leftBuilt.dominantHue}) vs. Right: ${rightBuilt.formattedDescription} (dominant: ${rightBuilt.dominantHue}).")
            }
            if (stepDistance != null) {
                add(
                    when (stepDistance) {
                        0 -> "Same position on GIA's 27-hue circle (${leftHue?.name})."
                        1 -> "Adjacent hues on GIA's 27-hue circle (1 step apart)."
                        else -> "Separated by $stepDistance steps around GIA's 27-hue circle (~${stepDistance * 360 / 27}°)."
                    }
                )
            } else if (leftHue != null && rightHue != null && (leftHue.isSpecial || rightHue.isSpecial)) {
                add("Includes special GIA appearance category (${listOfNotNull(leftHue.takeIf { it.isSpecial }?.name, rightHue.takeIf { it.isSpecial }?.name).joinToString(" & ")}).")
            }
            if (leftHue != null && rightHue != null && leftHue.validGrades.size != rightHue.validGrades.size) {
                add("Asymmetrical grade spaces: ${leftHue.name} supports ${leftHue.validGrades.size} Fancy grades (${leftHue.validGrades.first()}–${leftHue.validGrades.last()}), whereas ${rightHue.name} supports ${rightHue.validGrades.size} (${rightHue.validGrades.first()}–${rightHue.validGrades.last()}).")
            }
            if ((leftHue?.dominantFamily == "Yellow" && rightHue?.dominantFamily == "Blue") ||
                (leftHue?.dominantFamily == "Blue" && rightHue?.dominantFamily == "Yellow")
            ) {
                add("Saturation asymmetry (King 1994 Fig. 22): natural blue diamonds span less than 1/3 the saturation range of yellow diamonds, so a Fancy blue requires far lower visual saturation than a Fancy yellow.")
            }
            if (left.modifier != right.modifier && (!left.modifier.isNullOrBlank() || !right.modifier.isNullOrBlank())) {
                add("Modifier contrast: '${left.modifier ?: "None"}' vs. '${right.modifier ?: "None"}' (grayish/brownish modifiers reduce purity/saturation relative to straight hues).")
            }
            if (left.diamondType != UNKNOWN_STATE && right.diamondType != UNKNOWN_STATE && left.diamondType != right.diamondType) {
                add("Diamond type contrast: ${left.diamondType} vs. ${right.diamondType} — different atomic defect structures and screening profiles.")
            }
        }

        val leftPerc = perceptualPointFor(leftBuilt.swatchHex, left.grade, left.modifier)
        val rightPerc = perceptualPointFor(rightBuilt.swatchHex, right.grade, right.modifier)
        val percDelta = comparePerceptualPoints(leftPerc, rightPerc)

        return FancyColorComparison(
            left = left,
            right = right,
            leftBuilt = leftBuilt,
            rightBuilt = rightBuilt,
            hueStepDistance = stepDistance,
            gradeRankDelta = rankDelta,
            sameWarmthFamily = sameWarmth,
            keyDifferences = diffs,
            leftPerceptual = leftPerc,
            rightPerceptual = rightPerc,
            perceptualDelta = percDelta,
        )
    }

    /**
     * Derives illustrative D65 CIELAB / OKLCH / Display P3 perceptual coordinates for a fancy diamond
     * swatch modulated by GIA grade tone/saturation level (strictly [ColorDataBasis.EDUCATIONAL_SIMULATION];
     * NEVER represents official GIA physical masterstone thresholds).
     */
    fun perceptualPointFor(swatchHex: String, grade: String, modifier: String? = null): FancyColorPerceptualPoint {
        val clean = swatchHex.trim().removePrefix("#")
        val r = (clean.substring(0, 2).toIntOrNull(16) ?: 144) / 255.0
        val g = (clean.substring(2, 4).toIntOrNull(16) ?: 164) / 255.0
        val b = (clean.substring(4, 6).toIntOrNull(16) ?: 174) / 255.0
        val baseLch = GemColorEngine.okLabToOkLch(GemColorEngine.xyzD65ToOkLab(GemColorEngine.srgbToXyzD65(r, g, b)))
        val (lMul, cMul) = when (grade) {
            "Faint" -> 1.18 to 0.28
            "Very Light" -> 1.12 to 0.42
            "Light" -> 1.07 to 0.58
            "Fancy Light" -> 1.04 to 0.72
            "Fancy" -> 1.00 to 0.90
            "Fancy Intense" -> 0.98 to 1.12
            "Fancy Vivid" -> 1.01 to 1.24
            "Fancy Deep" -> 0.76 to 1.06
            "Fancy Dark" -> 0.64 to 0.62
            else -> 1.00 to 0.90
        }
        val modCMul = when {
            modifier.isNullOrBlank() -> 1.0
            modifier.contains("Gray", ignoreCase = true) || modifier.contains("Brown", ignoreCase = true) -> 0.72
            else -> 0.92
        }
        val modLch = OkLch(
            l = (baseLch.l * lMul).coerceIn(0.12, 0.96),
            c = (baseLch.c * cMul * modCMul).coerceIn(0.0, 0.28),
            hDeg = baseLch.hDeg,
        )
        val xyz = GemColorEngine.okLchToXyzD65(modLch)
        val lab = GemColorEngine.xyzToLab(xyz)
        val rgb = GemColorEngine.xyzD65ToDisplayRgb(xyz)
        return FancyColorPerceptualPoint(lab = lab, okLch = modLch, mappedRgb = rgb)
    }

    fun comparePerceptualPoints(a: FancyColorPerceptualPoint, b: FancyColorPerceptualPoint): FancyColorPerceptualDelta {
        val de00 = GemColorEngine.deltaE2000(a.lab, b.lab)
        val dL = b.lab.l - a.lab.l
        val dC = b.lab.chroma - a.lab.chroma
        val rawH = abs(b.lab.hueDeg - a.lab.hueDeg)
        val dH = min(rawH, 360.0 - rawH)
        return FancyColorPerceptualDelta(deltaE2000 = de00, deltaL = dL, deltaC = dC, deltaH = dH)
    }

    val COMPARISON_PRESETS: List<Pair<String, Pair<ColorComparisonSpecimen, ColorComparisonSpecimen>>> = listOf(
        "Hope vs. Blue Heart (G&G 2003)" to Pair(
            ColorComparisonSpecimen("The Hope Diamond (45.52 ct)", "Fancy Deep", "Grayish", "Blue", "Type IIb", "Strong orange-red SWUV phosphorescence; grayish modifier lowers saturation vs. Blue Heart."),
            ColorComparisonSpecimen("The Blue Heart (30.62 ct)", "Fancy Deep", null, "Blue", "Type IIb", "Pure Fancy Deep blue without grayish modifier; higher visual saturation.")
        ),
        "Blue Heart vs. Heart of Eternity" to Pair(
            ColorComparisonSpecimen("The Blue Heart (30.62 ct)", "Fancy Deep", null, "Blue", "Type IIb", "Medium-to-dark tone with strong saturation (Fancy Deep)."),
            ColorComparisonSpecimen("Heart of Eternity (27.64 ct)", "Fancy Vivid", null, "Blue", "Type IIb", "Lighter tone with maximum saturation (Fancy Vivid — ~1% of King 1998 blue study).")
        ),
        "Yellow vs. Blue Grade Space" to Pair(
            ColorComparisonSpecimen("Fancy Yellow (Cape Type Ia)", "Fancy", null, "Yellow", "Type IaAB", "Requires saturation above Z masterstone; wide saturation space."),
            ColorComparisonSpecimen("Fancy Blue (Boron Type IIb)", "Fancy", null, "Blue", "Type IIb", "No D–Z range; <1/3 the saturation width of yellow (King 1994 Fig. 22).")
        ),
        "Argyle Type Ia vs. Golconda Type IIa Pink" to Pair(
            ColorComparisonSpecimen("Argyle Purplish Pink", "Fancy Intense", "Purplish", "Pink", "Type IaAB", "78% of King 2002 pinks are Type I; color often concentrated in parallel pink graining."),
            ColorComparisonSpecimen("Steinmetz / Golconda Pink", "Fancy Vivid", null, "Pink", "Type IIa", "22% of King 2002 pinks are Type II; typically more evenly distributed color.")
        ),
        "Classic vs. Reverse Chameleon" to Pair(
            ColorComparisonSpecimen("Classic Chameleon (Room Temp)", "Fancy Dark", "Grayish", "Yellowish Green", "Type IaA", "31/39 in Hainschwang 2005; shifts to intense yellow on heating (~150°C) or dark storage."),
            ColorComparisonSpecimen("Reverse Chameleon (Room Temp)", "Light", null, "Yellow", "Type IaB", "8/39 in Hainschwang 2005; shifts to greener yellow on heating only (not photochromic).")
        ),
    )

    /**
     * Clean, independently authored Standard Edition public core dataset (zero restricted private extracts).
     * Private Scientific Edition replaces this seamlessly with the full enriched `diamonds.sqlite`.
     */
    fun buildPublicCoreDataset(): DiamondLabDataset {
        val publicSource = FancyDiamondSource(
            id = "public_core",
            title = "MineralAtlas Fancy Diamond Public Reference",
            author = "MineralAtlas Scientific Core",
            publisher = "MineralAtlas",
            year = 2026,
            notes = "Independently compiled standard colored diamond nomenclature and defect physics reference.",
        )
        val hueEntries = listOf(
            Triple(1, "Red", "#B71C1C"),
            Triple(2, "Orangy Red", "#C62828"),
            Triple(3, "Reddish Orange", "#D84315"),
            Triple(4, "Orange", "#E65100"),
            Triple(5, "Yellowish Orange", "#EF6C00"),
            Triple(6, "Yellow-Orange", "#F57C00"),
            Triple(7, "Orange-Yellow", "#FB8C00"),
            Triple(8, "Orangy Yellow", "#FFA726"),
            Triple(9, "Yellow", "#FDD835"),
            Triple(10, "Greenish Yellow", "#D4E157"),
            Triple(11, "Green-Yellow", "#C0CA33"),
            Triple(12, "Yellow-Green", "#9CCC65"),
            Triple(13, "Yellowish Green", "#7CB342"),
            Triple(14, "Green", "#2E7D32"),
            Triple(15, "Bluish Green", "#00897B"),
            Triple(16, "Blue-Green", "#00838F"),
            Triple(17, "Green-Blue", "#0277BD"),
            Triple(18, "Greenish Blue", "#0288D1"),
            Triple(19, "Blue", "#1565C0"),
            Triple(20, "Violetish Blue", "#283593"),
            Triple(21, "Bluish Violet", "#4527A0"),
            Triple(22, "Violet", "#5E35B1"),
            Triple(23, "Purple", "#6A1B9A"),
            Triple(24, "Reddish Purple", "#8E24AA"),
            Triple(25, "Red-Purple", "#AD1457"),
            Triple(26, "Purple-Red", "#C2185B"),
            Triple(27, "Purplish Red", "#AD1457"),
        ).map { (order, name, hex) ->
            val dom = name.split(" ", "-").last()
            val grades = when {
                name == "Red" -> FANCY_ONLY_GRADES
                dom == "Yellow" -> YELLOW_BROWN_GIA_GRADES
                else -> ALL_9_GIA_GRADES
            }
            val warmth = when (dom) {
                "Red", "Orange", "Yellow" -> "Warm"
                "Blue", "Violet", "Green" -> "Cool"
                else -> "Transition"
            }
            DiamondHueSpec(
                id = "public.hue.$order",
                wheelOrder = order,
                name = name,
                category = "Hue Circle",
                dominantFamily = dom,
                warmth = warmth,
                isSpecial = false,
                modifierRole = if (name.contains(" ") || name.contains("-")) "$dom dominant (final hue)" else "Single dominant hue",
                validGrades = grades,
                dzTransition = if (dom == "Yellow") "Paler tones use D–Z; Fancy grades begin at Fancy Light." else "No D–Z equivalent.",
                lowSatConsolidation = if (warmth == "Warm") "Low saturation consolidates toward Brownish/Brown or Pink." else "Low saturation consolidates toward Grayish/Gray.",
                swatchHex = hex,
                notes = "Illustrative visual position on the 27-hue diamond circle (never for screen-based grading).",
                sourceId = "public_core",
                locator = "Public Core",
            )
        }
        val specials = listOf(
            DiamondHueSpec("public.special.pink", 28, "Pink", "Special Appearance Category", "Pink", "Warm", true,
                "Paler/lower-saturation red-to-purple/orange substitute", ALL_9_GIA_GRADES,
                "No D–Z equivalent; Faint through Fancy Vivid.", "Consolidates to Brownish Pink / Brown-Pink at low saturation.",
                "#F48FB1", "Special non-hue appearance category.", "public_core", "Public Core"),
            DiamondHueSpec("public.special.brown", 29, "Brown", "Special Appearance Category", "Brown", "Warm", true,
                "Low-saturation / dark warm appearance", YELLOW_BROWN_GIA_GRADES,
                "K–Z uses Faint/Very Light/Light brown; Fancy grades start at Fancy Light.", "Warm hues consolidate into Brown at low saturation.",
                "#795548", "Special non-hue appearance category.", "public_core", "Public Core"),
            DiamondHueSpec("public.special.gray", 30, "Gray", "Special Appearance Category", "Gray", "Cool / Achromatic", true,
                "Low-saturation achromatic / cool appearance", ALL_9_GIA_GRADES,
                "K–Z uses Faint/Very Light/Light gray; Fancy grades start at Fancy Light.", "Cool hues consolidate into Gray at very low saturation.",
                "#78909C", "Special non-hue appearance category.", "public_core", "Public Core"),
            DiamondHueSpec("public.special.white", 31, "White", "Special Appearance Category", "White", "Achromatic", true,
                "Milky / opalescent translucent diamond", FANCY_ONLY_GRADES,
                "Uses Fancy white only.", "Single Fancy grade only.", "#ECEFF1", "Special non-hue appearance category.", "public_core", "Public Core"),
            DiamondHueSpec("public.special.black", 32, "Black", "Special Appearance Category", "Black", "Achromatic", true,
                "Opaque dark inclusion-colored diamond", FANCY_ONLY_GRADES,
                "Uses Fancy black only.", "Single Fancy grade only.", "#263238", "Special non-hue appearance category.", "public_core", "Public Core"),
        )
        val grades = ALL_9_GIA_GRADES.mapIndexed { idx, name ->
            DiamondGradeTerm(
                id = "public.grade.${idx + 1}",
                rankOrder = idx + 1,
                name = name,
                toneRange = when (name) {
                    "Faint", "Very Light", "Light", "Fancy Light" -> "Light"
                    "Fancy Deep" -> "Medium to Dark"
                    "Fancy Dark" -> "Dark"
                    else -> "Light to Medium"
                },
                saturationRange = when (name) {
                    "Faint", "Very Light", "Light" -> "Weak"
                    "Fancy Light" -> "Moderate-Low"
                    "Fancy" -> "Moderate"
                    "Fancy Intense" -> "Strong"
                    "Fancy Vivid" -> "Very Strong"
                    "Fancy Deep" -> "Moderate to Strong"
                    else -> "Low to Moderate"
                },
                appliesToYellow = idx >= 3,
                appliesToBluePink = true,
                appliesToWhiteBlack = name == "Fancy",
                notes = "Standard colored-diamond tone/saturation reference term; never assigned automatically from screen color.",
                sourceId = "public_core",
                locator = "Public Core",
            )
        }
        val types = listOf(
            DiamondTypeProfile("pub.iaa", "Type IaA", "Type I", "Nitrogen pairs (A aggregates)", "1282 cm⁻¹", "Opaque <300 nm", "Nonconductive", "Colorless, yellow, brown", "Common natural nitrogen form", "public_core", "Public Core"),
            DiamondTypeProfile("pub.iab", "Type IaB", "Type I", "Four nitrogen + vacancy (B aggregates)", "1175 cm⁻¹", "Opaque <300 nm", "Nonconductive", "Colorless, yellow, white", "High-temperature mantle aggregation", "public_core", "Public Core"),
            DiamondTypeProfile("pub.iaab", "Type IaAB", "Type I", "Mixed A + B nitrogen aggregates", "1282 & 1175 cm⁻¹", "Opaque <300 nm", "Nonconductive", "Most natural D–Z, yellow, pink, brown", "Vast majority of natural diamonds", "public_core", "Public Core"),
            DiamondTypeProfile("pub.ib", "Type Ib", "Type I", "Isolated single nitrogen (C-center)", "1344 & 1130 cm⁻¹", "Opaque <300 nm", "Nonconductive", "Intense yellow, orange", "Rare in nature; common in HPHT yellow synthetics", "public_core", "Public Core"),
            DiamondTypeProfile("pub.iia", "Type IIa", "Type II", "No IR-detectable nitrogen or boron", "No 1-phonon N peaks", "Transparent to ~225 nm", "Nonconductive", "Colorless, brown, pink, green", "Rare (~1–2% natural); requires HPHT/CVD screening", "public_core", "Public Core"),
            DiamondTypeProfile("pub.iib", "Type IIb", "Type II", "Substitutional boron acceptor", "2802 & 2455 cm⁻¹", "Transparent to ~225 nm", "Semiconductive", "Blue, grayish blue, gray", "Exceedingly rare (<0.1% natural)", "public_core", "Public Core"),
        )
        return DiamondLabDataset(
            isPrivateDatabase = false,
            sources = mapOf(publicSource.id to publicSource),
            hues = hueEntries + specials,
            gradeTerms = grades,
            gemewizardNotations = listOf(
                GemewizardNotationSpec("pub.gw.1", "Fancy slpP", "Fancy slightly purplish Pink", "Pink", "sl = slightly", "Keep strictly separate from GIA nomenclature.", "public_core", "Public Core"),
                GemewizardNotationSpec("pub.gw.2", "Fancy light GY/YG", "Equal Green-Yellow / Yellow-Green", "Equal G & Y", "Equal dual hue", "GIA always makes the final hue dominant.", "public_core", "Public Core"),
            ),
            colorCauses = listOf(
                ColorCauseRecord("pub.c.n3", "Nitrogen Aggregates (N3 / Cape)", "N3 (3N + V)", "Absorbs violet/blue light", "415.2 nm line", "Yellow", "Type Ia", "Often blue LWUV", "Most common cause of natural yellow.", "public_core", "Public Core"),
                ColorCauseRecord("pub.c.b", "Substitutional Boron", "Boron acceptor", "Absorbs IR and red light", "2802 cm⁻¹ IR", "Blue / Grayish Blue", "Type IIb", "Usually LWUV inert; occasional red/blue phosphorescence", "Electrically conductive.", "public_core", "Public Core"),
                ColorCauseRecord("pub.c.def", "Plastic Deformation", "Slip-plane defects / 550 nm band", "Absorbs green-yellow or broad spectrum", "550 nm broad band / graining", "Pink, Red, Brown", "Type Ia & IIa", "Variable", "Characteristic parallel graining.", "public_core", "Public Core"),
                ColorCauseRecord("pub.c.gr1", "Radiation Vacancy (GR1)", "GR1 (V⁰)", "Absorbs red/orange light", "741.2 nm line", "Green / Blue-Green", "Type Ia & IIa", "Weak / inert", "Occurs naturally and via lab irradiation; lab origin test required.", "public_core", "Public Core"),
            ),
            diamondTypes = types,
            treatmentsScreening = listOf(
                TreatmentScreeningRecord("pub.tr.1", "Color Origin & Treatment Screening", "Examination Reference", "All fancy colors",
                    "Check facet junctions for coatings, naturals for radiation stains, and graining patterns.",
                    "Definitive origin requires FTIR, cryogenic UV-Vis, photoluminescence (PL), and fluorescence imaging.",
                    "MineralAtlas never determines natural vs. treated origin automatically.",
                    "Consult published gemological monographs and certified laboratory reports for full treatment and screening analyses.", "public_core", "Core Reference"),
            ),
            terminology = listOf(
                DiamondTerminologyRecord("pub.tm.1", "Champagne / Cognac & Canary", "Commercial Trade Terms", "Brown / Intense-Vivid Yellow",
                    "Popular trade descriptors that are distinct from official GIA report grades.",
                    "Always verify official laboratory nomenclature separately.", "public_core", "Public Core"),
            ),
            studies = emptyList(),
            notableDiamonds = emptyList(),
        )
    }
}
