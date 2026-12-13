package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExaminationWorkbenchEngineTest {

    @Test
    fun multiComponentWorksheetAndReportsComputeExactTotalsAndDisclaimers() {
        val dossier = ExaminationDossier(
            id = "exam_001",
            inventoryRef = "INV-2026-088",
            itemTitle = "Art Deco Sapphire & Diamond Ring",
            objectCategory = "Ring",
            examinationPurpose = "Appraisal Preparation Worksheet",
            examinationDate = "2026-12-07",
            examinerName = "F. Roshanravan",
            gemstones = listOf(
                ExamGemstoneComponent(
                    id = "g1",
                    role = "Center Stone",
                    quantity = 1,
                    speciesVariety = "Blue Sapphire",
                    originStatus = NaturalSyntheticStatus.Natural,
                    shapeCut = "Cushion Mixed",
                    measurementsMm = "8.10 x 6.90 x 4.80",
                    weightPerStoneCt = 2.45,
                    weightBasis = ExamFactBasis.Estimated,
                    colorNote = "Vivid Royal Blue",
                    clarityNote = "Minor silk",
                    opticalTestNotes = "RI 1.762-1.770, DR 0.008",
                    treatmentObservation = "No heat evidence observed at 40x",
                    linkedPlotId = "plot_sapphire_1",
                    linkedPlotTitle = "Sapphire Plot #1",
                    unitCostPerCt = 4000.0,
                ),
                ExamGemstoneComponent(
                    id = "g2",
                    role = "Side Stone",
                    quantity = 12,
                    speciesVariety = "Diamond",
                    originStatus = NaturalSyntheticStatus.Natural,
                    shapeCut = "Single Cut",
                    weightPerStoneCt = 0.025,
                    weightBasis = ExamFactBasis.Estimated,
                    unitCostPerCt = 1200.0,
                ),
            ),
            metals = listOf(
                ExamMetalComponent(
                    id = "m1",
                    componentRole = "Primary Mounting",
                    alloyLabel = "Pt950 Platinum",
                    finenessThousandths = 950.0,
                    weightGrams = 6.0,
                    observedPurityStamp = "PLAT",
                    observedSignatureText = "Hand-engraved #419",
                    verificationMethod = "XRF Surface Verified",
                    spotPricePerGramFine = 35.0,
                ),
                ExamMetalComponent(
                    id = "m2",
                    componentRole = "Inner Sizing Bar",
                    alloyLabel = "18K White Gold",
                    finenessThousandths = 750.0,
                    weightGrams = 1.2,
                    verificationMethod = "Observed Stamp Only (Unverified)",
                    spotPricePerGramFine = 80.0,
                ),
            ),
            construction = ExamConstructionProfile(
                styleCategory = "Art Deco Target Ring",
                candidatePeriod = "Art Deco (c. 1920–1935)",
                periodBasis = ExamFactBasis.Observed,
                settingStyle = "Milgrain Bezel & Bead Pavé",
                manufacturingMethod = "Die-Struck & Hand-Pierced Filigree",
            ),
            condition = ExamConditionReport(
                overallCondition = ExamConditionTier.VeryGood,
                mountingCondition = ExamConditionTier.VeryGood,
                prongsBezelsCondition = ExamConditionTier.Good,
                gemstonesCondition = ExamConditionTier.VeryGood,
                damages = listOf(ExamDamageEntry("d1", "Abraded Facet Junctions", "Minor", "Crown bezel edge", "Light wear")),
                repairsAndAlterations = listOf(ExamRepairEntry("r1", "Ring Resizing Seam", "18K white gold sizing bar added inside shank")),
            ),
            provenance = ExamProvenanceRecord(
                priorOwnerOrEstate = "New York Private Estate (Client Stated)",
                accompanyingLabReports = "SSEF #123456 (copy supplied)",
            ),
            worksheet = ExamWorksheetInputs(
                currencyCode = "USD",
                laborBenchCost = 450.0,
                settingOverheadCost = 150.0,
                markupPercent = 25.0,
            ),
        )

        val ws = ExaminationWorkbenchEngine.computeWorksheetSummary(dossier)
        assertEquals(13, ws.totalGemstoneCount)
        assertEquals(2.75, ws.totalGemstoneCarats, 0.0001)
        assertEquals(7.20, ws.totalMetalGrams, 0.0001)
        assertEquals(5.70, ws.fineMetalGramsByAlloy["Pt950 Platinum"] ?: 0.0, 0.001)
        assertEquals(0.90, ws.fineMetalGramsByAlloy["18K White Gold"] ?: 0.0, 0.001)

        // Costs: Gems = 2.45*4000 (9800) + 0.30*1200 (360) = 10160
        // Metals = 5.70*35 (199.5) + 0.90*80 (72.0) = 271.5
        // Labor+Overhead = 600 -> Total Cost = 11031.5 -> +25% markup = 13789.375 -> 20% gross margin!
        assertEquals(10160.0, ws.gemstoneCostSubtotal, 0.01)
        assertEquals(271.5, ws.metalCostSubtotal, 0.01)
        assertEquals(600.0, ws.laborAndOverheadSubtotal, 0.01)
        assertEquals(11031.5, ws.totalCostBasis, 0.01)
        assertEquals(13789.375, ws.calculatedPriceWithMarkup, 0.01)
        assertEquals(20.0, ws.impliedGrossMarginPct, 0.01)

        val trade = ExaminationWorkbenchEngine.formatTradeDescription(dossier)
        assertTrue(trade.contains("Pt950 Platinum"))
        assertTrue(trade.contains("Blue Sapphire"))
        assertTrue(trade.contains("PLAT"))

        val full = ExaminationWorkbenchEngine.formatFullExaminationDossier(dossier)
        assertTrue(full.contains("INV-2026-088"))
        assertTrue(full.contains("Sapphire Plot #1"))
        assertTrue(full.contains("Abraded Facet Junctions"))
        assertTrue(full.contains("Ring Resizing Seam"))
        assertTrue(full.contains("NOT an official gemological laboratory certificate"))
    }

    @Test
    fun universalSearchFindsExaminationWorkbenchAndSpectroscopyUnits() {
        val wb = UniversalSearchEngine.searchFeatures("examination dossier condition report", isPrivateEdition = false)
        assertEquals("lab.examination_workbench", wb.first().feature.id)

        val raman = UniversalSearchEngine.searchFeatures("raman shift wavenumber", isPrivateEdition = false)
        assertEquals("lab.spectroscopy_units", raman.first().feature.id)
    }
}
