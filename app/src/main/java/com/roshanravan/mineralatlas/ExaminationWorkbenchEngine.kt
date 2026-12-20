package com.roshanravan.mineralatlas

import java.util.Locale

/**
 * Pure Kotlin (KMP-ready, zero Android imports) Unified Professional Examination, Description,
 * Condition & Provenance Workbench Engine (MineralAtlas v0.9.0).
 *
 * Supports multi-gemstone and multi-metal-component dossiers, ASA/USPAP-aligned separation of
 * Observed / Measured / Estimated / Reported / Verified facts, linked Unified Inclusion Plots,
 * jewelry construction/period/finish assessments, component-level condition & damage/repair logs,
 * user-supplied provenance, local media attachment references, cost/value calculation worksheets,
 * and structured offline report generation.
 *
 * Strictly zero automated grading, zero origin/treatment inference, zero hallmark image database,
 * and explicit non-appraisal / non-certificate disclaimers.
 */

internal enum class ExamFactBasis(val key: String, val label: String) {
    Observed("observed", "Observed"),
    Measured("measured", "Measured"),
    Estimated("estimated", "Estimated (Mounted / Formula)"),
    Reported("reported", "Reported / Client Stated"),
    Verified("verified", "Verified (Lab / Assay)"),
    NotExamined("not_examined", "Not Examined / Unknown");

    companion object {
        fun fromKey(raw: String?): ExamFactBasis =
            entries.firstOrNull { it.key.equals(raw, true) || it.label.equals(raw, true) } ?: NotExamined
    }
}

internal enum class ExamConditionTier(val key: String, val label: String) {
    NotExamined("not_examined", "Not Examined"),
    Excellent("excellent", "Excellent / Like New"),
    VeryGood("very_good", "Very Good — Minimal Wear"),
    Good("good", "Good — Normal Wear"),
    Fair("fair", "Fair — Visible Wear / Service Advised"),
    Poor("poor", "Poor — Structural Risk / Immediate Service");

    companion object {
        fun fromKey(raw: String?): ExamConditionTier =
            entries.firstOrNull { it.key.equals(raw, true) || it.label.equals(raw, true) } ?: NotExamined
    }
}

internal data class ExamGemstoneComponent(
    val id: String,
    val role: String = "Center Stone", // Center, Side, Accent, Melee, Halo, Pearl, Loose
    val quantity: Int = 1,
    val speciesVariety: String = "",
    val originStatus: NaturalSyntheticStatus = NaturalSyntheticStatus.NotExamined,
    val shapeCut: String = "",
    val measurementsMm: String = "",
    val weightPerStoneCt: Double = 0.0,
    val weightBasis: ExamFactBasis = ExamFactBasis.Estimated,
    val colorNote: String = "",
    val clarityNote: String = "",
    val opticalTestNotes: String = "", // RI, DR, SG, UV, Spectrum
    val treatmentObservation: String = "Not Examined",
    val linkedPlotId: String? = null,
    val linkedPlotTitle: String? = null,
    val unitCostPerCt: Double = 0.0,
    val notes: String = "",
) {
    val totalWeightCt: Double get() = (quantity.coerceAtLeast(1) * weightPerStoneCt).coerceAtLeast(0.0)
    val totalStoneCost: Double get() = (totalWeightCt * unitCostPerCt).coerceAtLeast(0.0)
}

internal data class ExamMetalComponent(
    val id: String,
    val componentRole: String = "Primary Mounting", // Shank, Head, Setting, Gallery, Chain, Clasp, Bail, Backing
    val alloyLabel: String = "18K Yellow Gold",
    val finenessThousandths: Double = 750.0, // 0..1000
    val weightGrams: Double = 0.0,
    val weightBasis: ExamFactBasis = ExamFactBasis.Measured,
    val observedPurityStamp: String = "", // Textual stamp only (no hallmark image DB)
    val observedSignatureText: String = "", // Textual signature / maker mark observation
    val verificationMethod: String = "Observed Stamp Only (Unverified)",
    val surfaceFinish: String = "High Polish",
    val platingObservation: String = "None Observed",
    val spotPricePerGramFine: Double = 0.0,
    val notes: String = "",
) {
    val pureFineMetalGrams: Double get() = (weightGrams * (finenessThousandths.coerceIn(0.0, 1000.0) / 1000.0)).coerceAtLeast(0.0)
    val metalValueEstimate: Double get() = (pureFineMetalGrams * spotPricePerGramFine).coerceAtLeast(0.0)
}

internal data class ExamConstructionProfile(
    val styleCategory: String = "Solitaire Ring",
    val candidatePeriod: String = "Contemporary / Undetermined",
    val periodBasis: ExamFactBasis = ExamFactBasis.NotExamined,
    val settingStyle: String = "Prong Setting",
    val manufacturingMethod: String = "Lost-Wax Cast / Hand-Finished",
    val chainOrClaspMechanism: String = "Not Applicable",
    val revivalOrCompositeAlert: String = "None Observed",
    val constructionNotes: String = "",
)

internal data class ExamDamageEntry(
    val id: String,
    val category: String, // Chipped Girdle, Worn Prongs, Abraded Facets, Bent Shank, Cracked Enamel, Plating Wear, Loose Stone, Porosity
    val severity: String = "Minor", // Minor, Moderate, Severe
    val location: String = "",
    val description: String = "",
)

internal data class ExamRepairEntry(
    val id: String,
    val repairType: String, // Retipping, Resizing Seam, Reshanking, Replaced Stone, Converted Mounting, Later Clasp, Re-Plating
    val evidenceNotes: String = "",
)

internal data class ExamConditionReport(
    val overallCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val mountingCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val prongsBezelsCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val gemstonesCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val finishPlatingCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val claspHingeCondition: ExamConditionTier = ExamConditionTier.NotExamined,
    val damages: List<ExamDamageEntry> = emptyList(),
    val repairsAndAlterations: List<ExamRepairEntry> = emptyList(),
    val serviceRecommendations: String = "",
)

internal data class ExamProvenanceRecord(
    val acquisitionSource: String = "",
    val acquisitionDate: String = "",
    val priorOwnerOrEstate: String = "",
    val accompanyingLabReports: String = "",
    val boxPapersInvoices: String = "",
    val provenanceNotes: String = "",
)

internal data class ExamAttachmentRef(
    val id: String,
    val filename: String,
    val label: String,
    val kind: String = "Photo", // Photo or Document
)

internal data class ExamWorksheetInputs(
    val currencyCode: String = "USD",
    val laborBenchCost: Double = 0.0,
    val settingOverheadCost: Double = 0.0,
    val markupPercent: Double = 0.0, // Explicit markup % (separate from gross margin!)
    val worksheetNotes: String = "",
)

internal data class ExamWorksheetSummary(
    val totalGemstoneCount: Int,
    val totalGemstoneCarats: Double,
    val totalMetalGrams: Double,
    val fineMetalGramsByAlloy: Map<String, Double>,
    val gemstoneCostSubtotal: Double,
    val metalCostSubtotal: Double,
    val laborAndOverheadSubtotal: Double,
    val totalCostBasis: Double,
    val calculatedPriceWithMarkup: Double,
    val impliedGrossMarginPct: Double,
)

internal data class ExaminationDossier(
    val id: String,
    val inventoryRef: String = "",
    val itemTitle: String = "",
    val objectCategory: String = "Ring",
    val examinationPurpose: String = "Bench Examination / Inventory",
    val examinationDate: String = "",
    val examinerName: String = "",
    val clientOrLotRef: String = "",
    val identificationSummary: String = "",
    val gemstones: List<ExamGemstoneComponent> = emptyList(),
    val metals: List<ExamMetalComponent> = emptyList(),
    val construction: ExamConstructionProfile = ExamConstructionProfile(),
    val condition: ExamConditionReport = ExamConditionReport(),
    val provenance: ExamProvenanceRecord = ExamProvenanceRecord(),
    val attachments: List<ExamAttachmentRef> = emptyList(),
    val worksheet: ExamWorksheetInputs = ExamWorksheetInputs(),
    val generalNotes: String = "",
    val createdEpochMs: Long = 0L,
    val updatedEpochMs: Long = 0L,
    val schemaVersion: Int = 1,
)

internal object ExaminationWorkbenchEngine {

    const val WORKBENCH_DISCLAIMER =
        "Offline professional examination record & calculation worksheet prepared in MineralAtlas. " +
            "User-supplied provenance, reported values, and worksheet pricing are unverified unless independently documented. " +
            "This document is NOT an official gemological laboratory certificate or signed USPAP legal appraisal."

    val OBJECT_CATEGORIES = listOf(
        "Ring", "Necklace / Chain", "Bracelet / Bangle", "Earrings (Pair)", "Brooch / Pin",
        "Pendant", "Loose Gemstone", "Pearl Strand", "Suite / Parure", "Antique Objet / Watch",
    )

    val EXAMINATION_PURPOSES = listOf(
        "Bench Examination / Inventory",
        "Appraisal Preparation Worksheet",
        "Intake / Pre-Repair Condition Check",
        "Estate / Antique Review",
        "Gemological Study Record",
    )

    val DAMAGE_CATEGORIES = listOf(
        "Chipped Girdle / Crown", "Abraded Facet Junctions", "Surface Scratch / Polish Wear",
        "Worn / Thin Prongs", "Loose Stone in Setting", "Bent / Cracked Shank",
        "Solder Seam / Porosity", "Plating Wear / Loss", "Cracked / Missing Enamel",
        "Nacre Peeling / Blemish", "Clasp / Hinge Tension Loss", "Other Damage",
    )

    val REPAIR_TYPES = listOf(
        "Prong Retipping / Rebuilding", "Ring Resizing Seam", "Half / Full Reshanking",
        "Replaced Stone / Matching", "Later Clasp / Finding", "Brooch-to-Pendant Conversion",
        "Re-Plating / Rhodium Flash", "Laser Weld Repair", "Enamel Restoration", "Other Alteration",
    )

    fun computeWorksheetSummary(dossier: ExaminationDossier): ExamWorksheetSummary {
        val totalGems = dossier.gemstones.sumOf { it.quantity.coerceAtLeast(1) }
        val totalCt = dossier.gemstones.sumOf { it.totalWeightCt }
        val totalMetalG = dossier.metals.sumOf { it.weightGrams.coerceAtLeast(0.0) }
        val fineByAlloy = linkedMapOf<String, Double>()
        dossier.metals.forEach { m ->
            val key = m.alloyLabel.ifBlank { "Unspecified Alloy" }
            fineByAlloy[key] = (fineByAlloy[key] ?: 0.0) + m.pureFineMetalGrams
        }
        val gemCost = dossier.gemstones.sumOf { it.totalStoneCost }
        val metalCost = dossier.metals.sumOf { it.metalValueEstimate }
        val labor = dossier.worksheet.laborBenchCost.coerceAtLeast(0.0) +
            dossier.worksheet.settingOverheadCost.coerceAtLeast(0.0)
        val totalCost = gemCost + metalCost + labor
        val markup = dossier.worksheet.markupPercent.coerceAtLeast(0.0)
        val price = totalCost * (1.0 + markup / 100.0)
        val marginPct = if (price > 0.0) ((price - totalCost) / price) * 100.0 else 0.0

        return ExamWorksheetSummary(
            totalGemstoneCount = totalGems,
            totalGemstoneCarats = totalCt,
            totalMetalGrams = totalMetalG,
            fineMetalGramsByAlloy = fineByAlloy,
            gemstoneCostSubtotal = gemCost,
            metalCostSubtotal = metalCost,
            laborAndOverheadSubtotal = labor,
            totalCostBasis = totalCost,
            calculatedPriceWithMarkup = price,
            impliedGrossMarginPct = marginPct,
        )
    }

    fun formatTradeDescription(dossier: ExaminationDossier): String {
        val summary = computeWorksheetSummary(dossier)
        val primaryMetal = dossier.metals.firstOrNull()
        val primaryGem = dossier.gemstones.firstOrNull()
        return buildString {
            append("One ")
            if (dossier.construction.candidatePeriod.isNotBlank() &&
                !dossier.construction.candidatePeriod.startsWith("Contemporary / Undetermined")
            ) {
                append("${dossier.construction.candidatePeriod} (${dossier.construction.periodBasis.label.lowercase(Locale.US)}) ")
            }
            if (primaryMetal != null) {
                append("${primaryMetal.alloyLabel} (${primaryMetal.verificationMethod}) ")
            }
            append("${dossier.construction.styleCategory.ifBlank { dossier.objectCategory }}")
            if (dossier.construction.settingStyle.isNotBlank()) {
                append(", ${dossier.construction.settingStyle.lowercase(Locale.US)}")
            }
            if (primaryGem != null) {
                append(", set with ")
                append(
                    dossier.gemstones.joinToString("; ") { g ->
                        val qtyStr = if (g.quantity > 1) "${g.quantity}× " else "one "
                        val wtStr = if (g.totalWeightCt > 0.0) {
                            String.format(Locale.US, "%.2f ct (%s)", g.totalWeightCt, g.weightBasis.label.lowercase(Locale.US))
                        } else {
                            "weight not recorded"
                        }
                        "$qtyStr${g.shapeCut.ifBlank { "cut" }} ${g.speciesVariety.ifBlank { "gemstone" }} [${g.originStatus.label}], $wtStr"
                    }
                )
            }
            if (summary.totalMetalGrams > 0.0) {
                append(String.format(Locale.US, ". Total recorded metal mass: %.2f g", summary.totalMetalGrams))
            }
            if (primaryMetal?.observedPurityStamp?.isNotBlank() == true) {
                append(". Observed stamp: '${primaryMetal.observedPurityStamp}'")
            }
            if (primaryMetal?.observedSignatureText?.isNotBlank() == true) {
                append("; observed signature: '${primaryMetal.observedSignatureText}'")
            }
            if (dossier.condition.overallCondition != ExamConditionTier.NotExamined) {
                append(". Overall observed condition: ${dossier.condition.overallCondition.label}")
            }
            append(".")
        }
    }

    fun formatFullExaminationDossier(dossier: ExaminationDossier): String {
        val ws = computeWorksheetSummary(dossier)
        val ccy = dossier.worksheet.currencyCode.ifBlank { "USD" }
        return buildString {
            appendLine("MINERALATLAS PROFESSIONAL EXAMINATION DOSSIER")
            appendLine("==================================================")
            appendLine("Item: ${dossier.itemTitle.ifBlank { "Untitled Item" }} (${dossier.objectCategory})")
            if (dossier.inventoryRef.isNotBlank()) appendLine("Inventory / Ref #: ${dossier.inventoryRef}")
            appendLine("Purpose: ${dossier.examinationPurpose} · Date: ${dossier.examinationDate.ifBlank { "Not Recorded" }}")
            if (dossier.examinerName.isNotBlank()) appendLine("Examiner: ${dossier.examinerName}")
            if (dossier.clientOrLotRef.isNotBlank()) appendLine("Client / Lot Ref: ${dossier.clientOrLotRef}")
            appendLine()
            appendLine("1. SUMMARY TRADE DESCRIPTION")
            appendLine(formatTradeDescription(dossier))
            if (dossier.identificationSummary.isNotBlank()) {
                appendLine("Identification Session Summary: ${dossier.identificationSummary}")
            }
            appendLine()
            appendLine("2. GEMSTONE COMPONENTS (${dossier.gemstones.size} groups · ${ws.totalGemstoneCount} stones · ${String.format(Locale.US, "%.3f", ws.totalGemstoneCarats)} ct total)")
            if (dossier.gemstones.isEmpty()) {
                appendLine("  • None recorded.")
            } else {
                dossier.gemstones.forEachIndexed { idx, g ->
                    appendLine(
                        "  ${idx + 1}. [${g.role}] ${g.quantity}× ${g.speciesVariety.ifBlank { "Unspecified" }} (${g.originStatus.label}) · " +
                            "${g.shapeCut.ifBlank { "Shape unspecified" }} · ${g.measurementsMm.ifBlank { "Meas. —" }} · " +
                            "${String.format(Locale.US, "%.3f", g.totalWeightCt)} ct [${g.weightBasis.label}]"
                    )
                    if (g.colorNote.isNotBlank() || g.clarityNote.isNotBlank()) {
                        appendLine("     Color/Clarity: ${g.colorNote.ifBlank { "—" }} | ${g.clarityNote.ifBlank { "—" }}")
                    }
                    if (g.opticalTestNotes.isNotBlank()) appendLine("     Optical/Lab Tests: ${g.opticalTestNotes}")
                    appendLine("     Treatments Observed: ${g.treatmentObservation}")
                    if (!g.linkedPlotTitle.isNullOrBlank()) appendLine("     Linked Inclusion Plot: ${g.linkedPlotTitle} (ID: ${g.linkedPlotId})")
                    if (g.notes.isNotBlank()) appendLine("     Notes: ${g.notes}")
                }
            }
            appendLine()
            appendLine("3. PRECIOUS METAL & STRUCTURAL COMPONENTS (${dossier.metals.size} · ${String.format(Locale.US, "%.2f", ws.totalMetalGrams)} g total)")
            if (dossier.metals.isEmpty()) {
                appendLine("  • None recorded.")
            } else {
                dossier.metals.forEachIndexed { idx, m ->
                    appendLine(
                        "  ${idx + 1}. [${m.componentRole}] ${m.alloyLabel} (${String.format(Locale.US, "%.1f", m.finenessThousandths)}‰) · " +
                            "${String.format(Locale.US, "%.2f", m.weightGrams)} g [${m.weightBasis.label}] (Fine: ${String.format(Locale.US, "%.2f", m.pureFineMetalGrams)} g)"
                    )
                    appendLine("     Verification: ${m.verificationMethod} · Finish: ${m.surfaceFinish} · Plating: ${m.platingObservation}")
                    if (m.observedPurityStamp.isNotBlank() || m.observedSignatureText.isNotBlank()) {
                        appendLine("     Observed Stamp: '${m.observedPurityStamp.ifBlank { "None" }}' · Observed Signature: '${m.observedSignatureText.ifBlank { "None" }}'")
                    }
                    if (m.notes.isNotBlank()) appendLine("     Notes: ${m.notes}")
                }
            }
            appendLine()
            appendLine("4. CONSTRUCTION, STYLE & PERIOD ASSESSMENT")
            val c = dossier.construction
            appendLine("  Style: ${c.styleCategory} · Setting: ${c.settingStyle} · Method: ${c.manufacturingMethod}")
            appendLine("  Period Candidate: ${c.candidatePeriod} [${c.periodBasis.label}] · Mechanism/Clasp: ${c.chainOrClaspMechanism}")
            appendLine("  Revival / Composite Alert: ${c.revivalOrCompositeAlert}")
            if (c.constructionNotes.isNotBlank()) appendLine("  Notes: ${c.constructionNotes}")
            appendLine()
            appendLine("5. CONDITION, DAMAGE, REPAIRS & ALTERATIONS")
            val cond = dossier.condition
            appendLine("  Overall: ${cond.overallCondition.label} | Mounting: ${cond.mountingCondition.label} | Prongs/Bezels: ${cond.prongsBezelsCondition.label}")
            appendLine("  Gemstones: ${cond.gemstonesCondition.label} | Finish/Plating: ${cond.finishPlatingCondition.label} | Clasp/Hinge: ${cond.claspHingeCondition.label}")
            if (cond.damages.isNotEmpty()) {
                appendLine("  Documented Damage (${cond.damages.size}):")
                cond.damages.forEach { d ->
                    appendLine("    • [${d.severity}] ${d.category}${if (d.location.isNotBlank()) " @ ${d.location}" else ""}: ${d.description}")
                }
            }
            if (cond.repairsAndAlterations.isNotEmpty()) {
                appendLine("  Observed Repairs & Alterations (${cond.repairsAndAlterations.size}):")
                cond.repairsAndAlterations.forEach { r ->
                    appendLine("    • ${r.repairType}: ${r.evidenceNotes}")
                }
            }
            if (cond.serviceRecommendations.isNotBlank()) appendLine("  Bench Recommendations: ${cond.serviceRecommendations}")
            appendLine()
            appendLine("6. USER-SUPPLIED PROVENANCE & ATTACHMENTS (Unverified unless independently documented)")
            val p = dossier.provenance
            if (p.acquisitionSource.isNotBlank() || p.acquisitionDate.isNotBlank()) {
                appendLine("  Acquisition: ${p.acquisitionSource.ifBlank { "—" }} (${p.acquisitionDate.ifBlank { "Date unspecified" }})")
            }
            if (p.priorOwnerOrEstate.isNotBlank()) appendLine("  Prior Owner / Estate: ${p.priorOwnerOrEstate}")
            if (p.accompanyingLabReports.isNotBlank()) appendLine("  Accompanying Lab Reports: ${p.accompanyingLabReports}")
            if (p.boxPapersInvoices.isNotBlank()) appendLine("  Box / Papers / Invoices: ${p.boxPapersInvoices}")
            if (p.provenanceNotes.isNotBlank()) appendLine("  Provenance Notes: ${p.provenanceNotes}")
            if (dossier.attachments.isNotEmpty()) {
                appendLine("  Local Attachments (${dossier.attachments.size}): " + dossier.attachments.joinToString(", ") { "${it.kind}: ${it.label}" })
            }
            appendLine()
            appendLine("7. COST & VALUE CALCULATION WORKSHEET ($ccy)")
            appendLine(String.format(Locale.US, "  Gemstone Subtotal: %.2f %s", ws.gemstoneCostSubtotal, ccy))
            appendLine(String.format(Locale.US, "  Metal Fine-Content Subtotal: %.2f %s", ws.metalCostSubtotal, ccy))
            appendLine(String.format(Locale.US, "  Labor & Setting Overhead: %.2f %s", ws.laborAndOverheadSubtotal, ccy))
            appendLine(String.format(Locale.US, "  Total Cost Basis: %.2f %s", ws.totalCostBasis, ccy))
            appendLine(
                String.format(
                    Locale.US,
                    "  Worksheet Price (%.1f%% Markup | %.1f%% Gross Margin): %.2f %s",
                    dossier.worksheet.markupPercent,
                    ws.impliedGrossMarginPct,
                    ws.calculatedPriceWithMarkup,
                    ccy,
                )
            )
            if (dossier.generalNotes.isNotBlank()) {
                appendLine()
                appendLine("8. GENERAL EXAMINATION NOTES")
                appendLine("  ${dossier.generalNotes}")
            }
            appendLine()
            appendLine(WORKBENCH_DISCLAIMER)
        }.trim()
    }
}
