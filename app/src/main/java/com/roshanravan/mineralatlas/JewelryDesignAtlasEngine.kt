package com.roshanravan.mineralatlas

import java.text.Normalizer
import java.util.Locale

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Jewelry Design, Styles, Settings, Finishes,
 * Plating/Coatings, Chains, Clasps/Findings, Manufacturing/Enameling, Interactive Anatomy,
 * Owner 2011 Presentation & Professional Jewelry Description Builder Engine (MineralAtlas v0.8.4).
 *
 * Reusable data structures (`JewelryDescriptionRecord`) directly prepare the foundation for v0.9.0.
 */

internal data class DesignSourceRef(val id: String, val title: String, val author: String, val year: String, val tier: String)

internal data class JewelryAtlasEntry(
    val id: String,
    val section: String,        // Styles, Settings, Finishes, Plating & Coatings, Chains, Clasps & Findings, Techniques, Enameling
    val subCategory: String,
    val name: String,
    val altNames: String,
    val definition: String,
    val characteristics: String,
    val construction: String,
    val historicalAssociations: String,
    val inspectionRepair: String,
    val relatedCalcId: String,
    val relatedPeriod: String,
    val diagramKey: String,
)

internal data class AnatomyHotspot(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val term: String,
    val function: String,
    val construction: String,
)

internal data class AnatomyDiagram(
    val id: String,
    val title: String,
    val category: String,
    val viewType: String,
    val description: String,
    val hotspots: List<AnatomyHotspot>,
)

internal data class NativePresentationSlide(
    val slideNumber: Int,
    val heading: String,
    val dateRange: String,
    val historyPeriodTarget: String,
    val paragraphs: List<String>,
)

internal data class OwnerPresentationDeck(
    val title: String,
    val author: String,
    val createdDate: String,
    val sourceFilenames: List<String>,
    val embeddedMediaNote: String,
    val slides: List<NativePresentationSlide>,
)

internal data class JewelryDesignAtlasDataset(
    val schema: String,
    val generatedUtc: String,
    val sources: List<DesignSourceRef>,
    val entries: List<JewelryAtlasEntry>,
    val anatomyDiagrams: List<AnatomyDiagram>,
    val ownerPresentation: OwnerPresentationDeck,
)

internal enum class JewelryDescriptionStyle(val label: String) {
    Inventory("Inventory Record"),
    AppraisalPrep("Appraisal Preparation"),
    ExaminationNotes("Bench Examination Notes"),
}

/**
 * Reusable structured jewelry examination & description model (v0.8.4 foundation for v0.9.0 Workbench).
 * Explicitly separates Observed, Measured, Estimated, Reported, and Independently Verified fields.
 */
internal data class JewelryDescriptionRecord(
    val id: String,
    val title: String = "",
    val category: String = "Ring",
    val styleModel: String = "Solitaire Ring",
    val metalFineness: String = "18K Yellow Gold (750)",
    val metalVerification: String = "Stamped only (not independently assayed)",
    val observedPurityStamps: String = "750",
    val gemSpeciesVariety: String = "Undetermined / Not examined",
    val gemOriginStatus: String = "Undetermined / Not lab-verified",
    val gemShapeCut: String = "Round Brilliant",
    val measurements: String = "Not measured",
    val stoneQuantities: String = "1 center",
    val weightBasis: String = "Estimated (mounted)",
    val totalGemWeightCt: String = "Not examined",
    val settings: String = "4-Prong / Claw Setting",
    val surfaceFinishes: String = "High Polish",
    val platingCoatings: String = "None observed / Unknown",
    val constructionMethod: String = "Cast / Undetermined",
    val decorativeTechniques: String = "None observed",
    val claspsFindings: String = "Not applicable",
    val grossWeightG: String = "Not weighed",
    val estimatedNetMetalWeightG: String = "Not calculated",
    val observedSignatures: String = "None observed",
    val condition: String = "Good (normal light wear)",
    val damage: String = "None observed at 10×",
    val repairsAlterations: String = "None observed / Unknown",
    val historicalAssociation: String = "Undetermined / Contemporary style",
    val userSuppliedProvenance: String = "",
    val additionalNotes: String = "",
)

internal object JewelryDesignAtlasEngine {

    val ATLAS_SECTIONS = listOf(
        "All",
        "Styles",
        "Settings",
        "Finishes",
        "Plating & Coatings",
        "Chains",
        "Clasps & Findings",
        "Techniques",
        "Enameling",
    )

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase(Locale.US)
            .replace(Regex("[^a-z0-9./+\\-\\s]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    fun filterEntries(
        dataset: JewelryDesignAtlasDataset,
        query: String,
        section: String = "All",
        subCategory: String? = null,
    ): List<JewelryAtlasEntry> {
        val norm = normalize(query)
        return dataset.entries.filter { e ->
            (section == "All" || e.section.equals(section, ignoreCase = true)) &&
                (subCategory.isNullOrBlank() || subCategory == "All" || e.subCategory.equals(subCategory, ignoreCase = true)) &&
                (norm.isBlank() || normalize("${e.name} ${e.altNames} ${e.section} ${e.subCategory} ${e.definition} ${e.characteristics} ${e.construction} ${e.historicalAssociations} ${e.inspectionRepair}").contains(norm))
        }
    }

    fun compareSettings(left: JewelryAtlasEntry, right: JewelryAtlasEntry): List<Triple<String, String, String>> = listOf(
        Triple("Category", left.subCategory, right.subCategory),
        Triple("Definition", left.definition, right.definition),
        Triple("Retention & Characteristics", left.characteristics, right.characteristics),
        Triple("Construction", left.construction, right.construction),
        Triple("Historical Context", left.historicalAssociations, right.historicalAssociations),
        Triple("Inspection, Damage & Repair", left.inspectionRepair, right.inspectionRepair),
    )

    /**
     * Generates an editable professional description cleanly distinguishing
     * Observed, Measured, Estimated, Reported, and Independently Verified data.
     * Never automatically asserts authenticity, origin, age, maker attribution, or treatment status.
     */
    fun buildProfessionalDescription(
        rec: JewelryDescriptionRecord,
        style: JewelryDescriptionStyle,
    ): Pair<String, List<String>> {
        val cautions = mutableListOf<String>()
        if (rec.metalVerification.contains("Stamped only", ignoreCase = true)) {
            cautions.add("Metal fineness reflects observed stamp only; verify solid composition via XRF or assay before certifying.")
        }
        if (rec.gemOriginStatus.contains("Undetermined", ignoreCase = true) || rec.gemOriginStatus.contains("Unverified", ignoreCase = true)) {
            cautions.add("Gemstone identity/natural origin/treatment status is NOT independently lab-verified.")
        }
        if (rec.observedSignatures.isNotBlank() && !rec.observedSignatures.equals("None observed", ignoreCase = true)) {
            cautions.add("Observed signature/mark ('${rec.observedSignatures}') is recorded verbatim without implying verified maker authentication.")
        }
        if (rec.userSuppliedProvenance.isNotBlank()) {
            cautions.add("User-supplied provenance is documented separately as reported information, not independently verified fact.")
        }

        val header = when (style) {
            JewelryDescriptionStyle.Inventory -> "INVENTORY DESCRIPTION (MineralAtlas Offline Draft)"
            JewelryDescriptionStyle.AppraisalPrep -> "APPRAISAL PREPARATION RECORD (MineralAtlas Draft — Not a Certified Valuation)"
            JewelryDescriptionStyle.ExaminationNotes -> "BENCH EXAMINATION NOTES (MineralAtlas Offline Draft)"
        }

        val text = buildString {
            appendLine(header)
            if (rec.title.isNotBlank()) appendLine("Item Title / Lot: ${rec.title}")
            appendLine("Object: One ${rec.styleModel} (${rec.category}).")
            appendLine()
            appendLine("[OBSERVED & MEASURED METAL / CONSTRUCTION]")
            appendLine("• Metal Description: ${rec.metalFineness} [${rec.metalVerification}].")
            appendLine("• Observed Purity Stamps: ${rec.observedPurityStamps.ifBlank { "None observed" }}.")
            appendLine("• Observed Signatures / Marks: ${rec.observedSignatures.ifBlank { "None observed" }}.")
            appendLine("• Construction & Manufacturing: ${rec.constructionMethod}.")
            appendLine("• Settings: ${rec.settings}.")
            appendLine("• Surface Finish & Coatings: ${rec.surfaceFinishes}; Plating/Coating: ${rec.platingCoatings}.")
            appendLine("• Decorative Techniques: ${rec.decorativeTechniques}.")
            appendLine("• Clasps & Findings: ${rec.claspsFindings}.")
            appendLine("• Measured Gross Weight: ${rec.grossWeightG} · Estimated Net Metal Weight: ${rec.estimatedNetMetalWeightG}.")
            appendLine()
            appendLine("[GEMSTONE OBSERVATIONS — SEPARATED BY VERIFICATION BASIS]")
            appendLine("• Species / Variety: ${rec.gemSpeciesVariety} (${rec.gemOriginStatus}).")
            appendLine("• Shape / Cut & Quantity: ${rec.gemShapeCut}; Quantity: ${rec.stoneQuantities}.")
            appendLine("• Measurements: ${rec.measurements}.")
            appendLine("• Weight (${rec.weightBasis}): ${rec.totalGemWeightCt}.")
            appendLine()
            appendLine("[CONDITION, ALTERATIONS & HISTORICAL CONTEXT]")
            appendLine("• Overall Condition: ${rec.condition}.")
            appendLine("• Observed Damage / Wear: ${rec.damage}.")
            appendLine("• Observed Repairs / Alterations: ${rec.repairsAlterations}.")
            appendLine("• Stylistic / Historical Association (non-definitive): ${rec.historicalAssociation}.")
            if (rec.userSuppliedProvenance.isNotBlank()) {
                appendLine("• Reported Provenance (User-Supplied, Unverified): ${rec.userSuppliedProvenance}.")
            }
            if (rec.additionalNotes.isNotBlank()) {
                appendLine("• Examiner Notes: ${rec.additionalNotes}")
            }
            appendLine()
            appendLine("Disclosure: Separates observed, measured, estimated, and reported information. Does not constitute an independent laboratory certificate, maker authentication, or legal appraisal.")
        }.trim()

        return text to cautions
    }
}
