package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.color.GemColorEngine
import kotlin.math.roundToInt

/**
 * Pure Kotlin (zero Android dependencies) Opal Classification, Play-of-Color,
 * Hydrophane & Stability Laboratory Engine (Production020 Track A).
 *
 * Enforces all scientific & QA017C guardrails:
 * - Separates scientific silica structure (Opal-A / Opal-CT / Opal-C) from commercial variety labels (CONF-OP-004).
 * - Preserves explicit brightness scale & polarity (1–5 inc/dec, 1–7 inc/dec) (CONF-OP-001).
 * - Never infers untreated status or geographic origin from N1–N9 body tone (CONF-OP-002).
 * - Never infers synthetic vs. natural solely from honeycomb/digit/lizard-skin pattern (CONF-OP-003).
 * - Enforces hydrophane non-immersion safety protocol (CONF-OP-005).
 * - Enforces C12: rejects play-of-color pattern when play-of-color is Absent, while allowing
 *   separate Matrix/Body Pattern documentation.
 * - No phone camera grading, no definitive geographic origin determination.
 */

internal data class OpalConflictGuard(
    val id: String,
    val topic: String,
    val guardRule: String,
)

internal data class OpalObservationInput(
    val structure: String = "Unknown",
    val construction: String = "Unknown",
    val commercialDesc: String = "Undetermined",
    val bodyTone: String = "Unknown",
    val playOfColor: String = "Unknown",
    val transparency: String = "Unknown",
    val pocPattern: String = "Unknown",
    val matrixPattern: String = "",
    val brightnessScale: String = "Unknown",
    val brightnessValue: String = "",
    val hydrophane: String = "Unknown",
    val treatment: String = "Unknown",
    val synthesis: String = "Unknown",
    val stability: String = "Not examined",
    val weightMethod: String = "Unknown",
    val evidenceNotes: String = "",
)

internal data class OpalEvaluationResult(
    val isValid: Boolean,
    val blockingErrors: List<String>,
    val scientificWarnings: List<String>,
    val disclosureFlags: List<String>,
    val careGuidance: List<String>,
    val structuredSummary: String,
)

internal object OpalLabEngine {

    val STRUCTURES = listOf("Unknown", "Opal-A", "Opal-CT", "Opal-C")
    val CONSTRUCTIONS = listOf("Unknown", "Solid", "Natural host rock", "Matrix", "Doublet", "Triplet", "Other composite")
    val COMMERCIAL_DESCRIPTIONS = listOf("Undetermined", "Black", "Dark", "Light/white", "Crystal", "Fire", "Boulder", "Matrix", "Common")
    val BODY_TONES = listOf("Unknown", "N1", "N2", "N3", "N4", "N5", "N6", "N7", "N8", "N9")
    val PLAY_OF_COLOR = listOf("Unknown", "Present", "Absent")
    val TRANSPARENCIES = listOf("Unknown", "Transparent", "Translucent", "Opaque")
    val POC_PATTERNS = listOf("Unknown", "Pinfire", "Broadflash", "Rolling flash", "Ribbon", "Harlequin", "Flagstone", "Cellular", "Other")
    val MATRIX_PATTERNS = listOf("", "None observed", "Ironstone host-rock veining", "Matrix speckled", "Dendritic inclusions", "Banded body color", "Leopard-spot matrix")
    val BRIGHTNESS_SCALES = listOf("Unknown", "1–5 increasing", "1–5 decreasing", "1–7 increasing", "1–7 decreasing")
    val BRIGHTNESS_VALUES = listOf("", "1", "2", "3", "4", "5", "6", "7")
    val HYDROPHANE_STATES = listOf("Unknown", "Suspected", "Reported present", "Reported absent")
    val TREATMENT_STATES = listOf("Unknown", "Reported untreated", "Reported treated", "Suspected treatment")
    val SYNTHESIS_STATES = listOf("Unknown", "Reported natural", "Reported synthetic", "Suspected synthetic", "Imitation")
    val STABILITY_STATES = listOf("Not examined", "No visible damage", "Crazing observed", "Cracks observed")
    val WEIGHT_METHODS = listOf("Unknown", "Measured", "Estimated")

    val SCIENTIFIC_CONFLICTS = listOf(
        OpalConflictGuard(
            "CONF-OP-001",
            "Brightness Scale Direction & Range (1–5 vs. Reversed vs. 1–7)",
            "Always record both the numeric value AND the explicit scale range and polarity; B1 means brightest in some trade systems and dimmest in others.",
        ),
        OpalConflictGuard(
            "CONF-OP-002",
            "Commercial 'Black Opal' vs. N1–N4 Body Tone & Smoked Hydrophane",
            "Never infer untreated natural status or Australian origin from dark N1–N4 body tone alone; smoke, sugar-acid, and dye treatments darken pale hydrophane opal.",
        ),
        OpalConflictGuard(
            "CONF-OP-003",
            "Natural Ethiopian Honeycomb/Digit vs. Synthetic 'Lizard-Skin'",
            "Never conclude natural vs. synthetic solely from cellular/columnar patterns; confirm with magnification, UV reaction, RI/SG, and advanced lab testing.",
        ),
        OpalConflictGuard(
            "CONF-OP-004",
            "Mineralogical Structure (Opal-A/CT/C) vs. Commercial Variety Names",
            "Keep crystalline/amorphous silica structure separate from commercial trade descriptions (Black, Boulder, Crystal, Fire, Matrix).",
        ),
        OpalConflictGuard(
            "CONF-OP-005",
            "Hydrophane Water Immersion Risk",
            "Avoid routine water immersion testing! Hydrophane opals can absorb liquid, temporarily lose play-of-color, absorb contaminants, or craze/crack during drying.",
        ),
    )

    val BIBLIOGRAPHIC_SOURCES = listOf(
        "Gaillou et al. (2008) — Common Gem Opal Micro- to Nano-Structure (American Mineralogist)",
        "Rondeau et al. (2010) — Play-of-Color Opal from Wegel Tena, Ethiopia (GIA G&G Summer 2010)",
        "GIA Colored Stones Assignment 19: Opal (structural, assembled, treatment & care principles)",
        "GIA G&G Studies — Queensland Boulder (1993), Treated Andamooka Matrix (1991), Leopard Opal (2006), Mexifire Synthetic (2008), Dyed Purple Hydrophane (2011)",
        "LMHC Information Sheet #13 — Hydrophane Opal principles (full official text not bundled)",
        "FTC 16 CFR Part 23 (§23.24 Treatments & §23.25 Composites) — U.S. advisory guidance only",
    )

    fun evaluate(input: OpalObservationInput): OpalEvaluationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val disclosures = mutableListOf<String>()
        val care = mutableListOf<String>()

        // C12 — Mandatory play-of-color vs. pattern contradiction check
        val c12 = ProfessionalValidation.opalAssessmentConflict(
            playOfColor = input.playOfColor,
            playOfColorPattern = input.pocPattern,
            matrixPattern = input.matrixPattern,
        )
        if (c12 != null) errors += c12

        // Brightness range consistency check (CONF-OP-001)
        if (input.brightnessValue.isNotBlank()) {
            val bv = input.brightnessValue.toIntOrNull()
            if (input.brightnessScale == "Unknown") {
                errors += "Brightness value '${input.brightnessValue}' requires an explicit Brightness Scale & Polarity (CONF-OP-001)."
            } else if (input.brightnessScale.startsWith("1–5") && (bv == null || bv !in 1..5)) {
                errors += "Brightness value '${input.brightnessValue}' is outside the selected 1–5 scale."
            } else if (input.brightnessScale.startsWith("1–7") && (bv == null || bv !in 1..7)) {
                errors += "Brightness value '${input.brightnessValue}' is outside the selected 1–7 scale."
            }
        }

        // Body tone & commercial classification coherence (CONF-OP-002)
        if (input.bodyTone in listOf("N1", "N2", "N3", "N4")) {
            warnings += "Dark body tone (${input.bodyTone}) does NOT establish natural untreated color or Australian origin; screen for smoke, sugar-acid, or dye treatment and doublet/triplet backing (CONF-OP-002)."
        }
        if (input.bodyTone != "Unknown") {
            warnings += "Mobile screen body-tone chips are uncalibrated visual references only — verify under standardized neutral lighting against a physical N1–N9 neutral scale."
        }

        // Pattern synthesis caution (CONF-OP-003)
        if (input.pocPattern == "Cellular") {
            warnings += "Cellular/columnar patterns occur in both natural Ethiopian hydrophane opal (digit/honeycomb) and synthetic opal ('lizard-skin' / chicken-wire) — do not conclude origin from pattern alone (CONF-OP-003)."
        }

        // Composite / Assembled disclosure (FTC 23.25(d))
        if (input.construction in listOf("Doublet", "Triplet", "Other composite")) {
            disclosures += "Composite construction (${input.construction}) MUST be clearly disclosed along with differing durability and care requirements (FTC 16 CFR §23.25(d))."
            care += "NEVER immerse ${input.construction.lowercase()} opals in water, ultrasonic cleaners, or solvents — adhesive layers can delaminate or cloud."
        }

        // Hydrophane safety & care (CONF-OP-005)
        if (input.hydrophane in listOf("Suspected", "Reported present")) {
            warnings += "HYDROPHANE SAFETY (CONF-OP-005): Do NOT perform routine water immersion testing. Absorbed liquids/oils can cause reversible or permanent optical shifts and crazing on drying."
            disclosures += "Hydrophane nature and sensitivity to water, oils, cosmetics, and rapid humidity shifts should be disclosed to the buyer."
            care += "Keep dry; avoid lotions, perfumes, chemicals, ultrasonic/steam cleaning, and sudden temperature/humidity changes."
        } else {
            care += "Clean gently with a soft damp cloth only; avoid ultrasonic cleaners, steam, thermal shock, and harsh chemicals."
        }

        // Treatment & synthesis disclosure
        if (input.treatment in listOf("Reported treated", "Suspected treatment")) {
            disclosures += "Treatment status (${input.treatment}) requires explicit disclosure, permanence statement, and special care guidance (FTC 16 CFR §23.24)."
        }
        if (input.synthesis in listOf("Reported synthetic", "Suspected synthetic", "Imitation")) {
            disclosures += "Non-mined / imitation status (${input.synthesis}) requires prominent unambiguous qualification immediately preceding 'opal' (FTC 16 CFR §23.25(b))."
        }
        if (input.stability in listOf("Crazing observed", "Cracks observed")) {
            disclosures += "Observed structural instability (${input.stability}) materially affects durability and must be disclosed."
            care += "Avoid prong tightening or mechanical stress; recommend protective bezel/pendant mounting or conservation handling."
        }

        val summary = buildString {
            append("Structure: ${input.structure} | Commercial: ${input.commercialDesc} (${input.construction})")
            append(" | Tone: ${input.bodyTone} | Play-of-Color: ${input.playOfColor}")
            if (input.pocPattern != "Unknown" && input.pocPattern.isNotBlank()) append(" [Pattern: ${input.pocPattern}]")
            if (input.matrixPattern.isNotBlank()) append(" [Matrix/Body: ${input.matrixPattern}]")
            if (input.brightnessValue.isNotBlank()) append(" | Brightness: ${input.brightnessValue} (${input.brightnessScale})")
            append(" | Hydrophane: ${input.hydrophane} | Treatment: ${input.treatment} | Stability: ${input.stability}")
        }

        return OpalEvaluationResult(
            isValid = errors.isEmpty(),
            blockingErrors = errors,
            scientificWarnings = warnings,
            disclosureFlags = disclosures,
            careGuidance = care,
            structuredSummary = summary,
        )
    }

    /**
     * ASTM D1535-08 perceptual neutral grayscale sRGB preview hex for Munsell N1–N9
     * computed via [GemColorEngine.munsellNeutralGray] (illustrative display guide only —
     * never a calibrated physical master chart; CONF-OP-002).
     */
    fun neutralToneHex(tone: String): Long {
        val munsellValue = tone.removePrefix("N").toDoubleOrNull()?.takeIf { it in 1.0..9.0 } ?: 6.0
        val rgb = GemColorEngine.munsellNeutralGray(munsellValue)
        val r = (rgb.r * 255.0).roundToInt().coerceIn(0, 255).toLong()
        val g = (rgb.g * 255.0).roundToInt().coerceIn(0, 255).toLong()
        val b = (rgb.b * 255.0).roundToInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Normalized ASTM D1535-08 relative luminance Y ∈ [0, 1] for N1–N9. */
    fun neutralToneLuminanceY(tone: String): Double? {
        val v = tone.removePrefix("N").toDoubleOrNull()?.takeIf { it in 1.0..9.0 } ?: return null
        return GemColorEngine.munsellValueToY(v)
    }
}
