package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Colored Gemstone Clarity Types (Type I/II/III),
 * Cutting Quality Evaluator & Clean-Room Inclusion Plotting Engine (MineralAtlas v0.8.2).
 *
 * Clean-room implementation: zero GPL-2.0 code derived from external repositories.
 */

internal data class ClaritySourceRef(val id: String, val title: String, val author: String, val year: String, val tier: String)

internal data class ClarityTypeProfile(
    val type: String,
    val headline: String,
    val description: String,
    val vvsExpectation: String,
    val vsExpectation: String,
    val siExpectation: String,
    val iExpectation: String,
    val gemstones: List<String>,
)

internal data class PlottingSymbolDef(
    val id: String,
    val label: String,
    val colorRole: String, // red, green, red_green
    val category: String,
    val description: String,
)

internal data class OutlineTemplateDef(val id: String, val label: String)

internal data class ColoredStoneClarityDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<ClaritySourceRef>,
    val clarityTypes: List<ClarityTypeProfile>,
    val plottingSymbols: List<PlottingSymbolDef>,
    val outlineTemplates: List<OutlineTemplateDef>,
) {
    val symbolsById: Map<String, PlottingSymbolDef> = plottingSymbols.associateBy { it.id }
}

internal data class CuttingQualityInput(
    val windowingPct: Int,    // 0..100
    val extinctionPct: Int,   // 0..100
    val bulgeLevel: String,   // None, Slight, Moderate, Heavy
    val symmetryLevel: String,// Excellent, Good, Fair, Poor
    val polishLevel: String,  // Excellent, Good, Fair, Poor
    val cutStyle: String,     // Precision / Custom, Fine Commercial, Native / Weight-Retention
)

internal data class CuttingQualityAssessment(
    val brillianceEstimatePct: Int,
    val qualitativeSummary: String,
    val findings: List<String>,
    val benchRecommendations: List<String>,
)

internal data class PlottedMark(
    val id: String,
    val symbolId: String,
    val view: String,       // "Crown" or "Pavilion"
    val normX: Float,       // 0.0..1.0 within diagram box
    val normY: Float,       // 0.0..1.0 within diagram box
    val scale: Float = 1.0f,
    val note: String = "",
)

internal data class SavedInclusionPlot(
    val id: String,
    val stoneTitle: String,
    val species: String,
    val weightCt: String,
    val clarityType: String,
    val clarityGrade: String,
    val outlineId: String,
    val marks: List<PlottedMark>,
    val notes: String,
)

internal object ColoredStoneClarityEngine {

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun findClarityTypeForGem(dataset: ColoredStoneClarityDataset, query: String): List<Pair<String, ClarityTypeProfile>> {
        val norm = normalize(query)
        val out = mutableListOf<Pair<String, ClarityTypeProfile>>()
        dataset.clarityTypes.forEach { ct ->
            ct.gemstones.forEach { g ->
                if (norm.isBlank() || normalize(g).contains(norm) || normalize(ct.type).contains(norm)) {
                    out += g to ct
                }
            }
        }
        return out
    }

    /**
     * Transparent qualitative assessment of colored stone cutting quality — zero arbitrary numeric grade score.
     */
    fun evaluateCuttingQuality(input: CuttingQualityInput): CuttingQualityAssessment {
        val win = input.windowingPct.coerceIn(0, 100)
        val ext = input.extinctionPct.coerceIn(0, 100)
        val brilliance = (100 - win - ext).coerceIn(0, 100)

        val findings = mutableListOf<String>()
        val recs = mutableListOf<String>()

        when {
            win >= 35 -> {
                findings.add("Pronounced windowing ($win%): pavilion facets cut shallower than the gemstone's critical angle leak light straight through the stone.")
                recs.add("Verify gemstone critical angle in Critical Angle Calculator; recutting can close the window at a carat weight cost.")
            }
            win in 15..34 -> findings.add("Moderate windowing ($win%): partial see-through zone visible face-up, common in commercial/native weight-retention cuts.")
            else -> findings.add("Minimal to no windowing ($win%): pavilion angles properly exceed critical angle.")
        }

        when {
            ext >= 40 -> {
                findings.add("Heavy extinction ($ext%): dark lifeless zones caused by overly steep pavilion angles or over-dark bodytone.")
                recs.add("Evaluate face-up color in diffused daylight; consider lighter-tone rough or shallower pavilion geometry.")
            }
            ext in 20..39 -> findings.add("Moderate extinction ($ext%): noticeable dark patches in portions of the face-up pattern.")
            else -> findings.add("Low extinction ($ext%): bright, lively light return across face-up area.")
        }

        if (input.bulgeLevel == "Moderate" || input.bulgeLevel == "Heavy") {
            findings.add("${input.bulgeLevel} pavilion bulge: hidden excess weight below the girdle makes the stone face up smaller per carat (apply bulge factor in Weight Estimator!).")
            recs.add("Measure exact L × W × D mm dimensions — judge value by face-up millimeter spread rather than carat weight alone.")
        }
        if (input.symmetryLevel == "Fair" || input.symmetryLevel == "Poor") {
            findings.add("${input.symmetryLevel} outline/profile symmetry (off-center culet, uneven shoulders, or wavy girdle): may require custom seat cutting during setting.")
        }
        if (input.polishLevel == "Fair" || input.polishLevel == "Poor") {
            findings.add("${input.polishLevel} polish (drag lines or facet-junction abrasion): light repolish can noticeably sharpen luster.")
        }

        val summary = when {
            brilliance >= 70 && win <= 10 && ext <= 20 && input.bulgeLevel in setOf("None", "Slight") && input.symmetryLevel in setOf("Excellent", "Good") ->
                "Fine / Precision Optical Return (~$brilliance% active return; well-controlled windowing & extinction)"
            brilliance >= 45 && win <= 30 && ext <= 35 ->
                "Good Commercial Cut Balance (~$brilliance% active return; typical trade compromise between color, spread & weight)"
            else ->
                "Compromised Optical Balance (~$brilliance% active return — significant windowing, extinction, or bulge trade-offs)"
        }
        if (recs.isEmpty()) {
            recs.add("Strong optical balance — verify face-up color and durability before setting.")
        }

        return CuttingQualityAssessment(
            brillianceEstimatePct = brilliance,
            qualitativeSummary = summary,
            findings = findings,
            benchRecommendations = recs,
        )
    }

    fun formatPlotSummary(dataset: ColoredStoneClarityDataset, plot: SavedInclusionPlot): String {
        val crownMarks = plot.marks.filter { it.view == "Crown" }
        val pavMarks = plot.marks.filter { it.view == "Pavilion" }
        return buildString {
            appendLine("MineralAtlas Colored Stone Clarity & Inclusion Plot Summary")
            appendLine("Stone: ${plot.stoneTitle.ifBlank { "Untitled Stone" }} (${plot.species.ifBlank { "Species unspecified" }})")
            if (plot.weightCt.isNotBlank()) appendLine("Weight: ${plot.weightCt} ct")
            appendLine("Clarity Classification: ${plot.clarityType} · Observed Grade: ${plot.clarityGrade}")
            appendLine("Outline Template: ${plot.outlineId.replaceFirstChar(Char::uppercase)}")
            appendLine("Plotted Characteristics (${plot.marks.size} total — ${crownMarks.size} Crown, ${pavMarks.size} Pavilion):")
            if (plot.marks.isEmpty()) {
                appendLine("  • None plotted (eye-clean / no marks recorded).")
            } else {
                plot.marks.groupBy { "${it.view} · ${dataset.symbolsById[it.symbolId]?.label ?: it.symbolId}" }
                    .forEach { (k, list) ->
                        val notesPart = list.mapNotNull { it.note.takeIf(String::isNotBlank) }.joinToString("; ")
                        appendLine("  • $k (×${list.size})${if (notesPart.isNotBlank()) " — $notesPart" else ""}")
                    }
            }
            if (plot.notes.isNotBlank()) {
                appendLine("Bench Notes: ${plot.notes}")
            }
            appendLine("Note: Personal offline examination record (not an official laboratory certificate).")
        }.trim()
    }
}
