package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentsSyntheticsEngineTest {

    private fun sampleDataset(): TreatmentsSyntheticsDataset = TreatmentsSyntheticsDataset(
        schema = "mineralatlas.treatments_synthetics.v1",
        generatedUtc = "2026-12-06T00:00:00Z",
        sources = listOf(TreatmentSourceRef("agta", "AGTA Codes", "AGTA", "2025", "standards_summary")),
        enhancementCodes = listOf(
            EnhancementCodeEntry("H", "Heating", "AGTA/CIBJO", "Thermal enhancement", listOf("Ruby"), "Excellent", "Standard care", "Heat-treated natural [Gemstone] (H)."),
            EnhancementCodeEntry("CE (Composite)", "Lead-Glass Composite", "LMHC/CIBJO", "Lead-glass filled ruby", listOf("Ruby"), "Poor", "NEVER ultrasonic or acids", "Lead-glass filled composite [Gemstone] (Special Care)."),
            EnhancementCodeEntry("U", "Lattice Diffusion", "AGTA/LMHC", "Be/Ti diffusion", listOf("Sapphire"), "Good", "Disqualifies Padparadscha", "Lattice-diffused natural [Gemstone] (U)."),
        ),
        emeraldFillers = listOf(
            EmeraldFillerEntry("ef_cedarwood", "Traditional Cedarwood Oil", "Natural Oil", "1.515", "None", "Weak", "Moderate", "High", "Accepted when disclosed", "NEVER ultrasonic"),
        ),
        syntheticsAndSimulants = listOf(
            SyntheticSimulantEntry("syn_verneuil", "Flame-Fusion Synthetic Ruby", "Synthetic (Melt)", "Ruby", "Curved striae & gas bubbles", listOf("curved_striae", "gas_bubbles"), "Microscope", "Recommended"),
            SyntheticSimulantEntry("syn_cvd", "CVD Lab-Grown Diamond", "Synthetic (CVD)", "Diamond", "Columnar strain & SiV", listOf("swuv_stronger_phosphorescence", "columnar_strain"), "Cross-polars", "MANDATORY — FTIR/PL/DiamondView"),
            SyntheticSimulantEntry("sim_moissanite", "Synthetic Moissanite", "Diamond Simulant", "Diamond", "0.043 doubling", listOf("facet_doubling", "passes_thermal_electrical"), "10x loupe doubling", "Not needed"),
        ),
        diagnosticClues = listOf(
            DiagnosticClueItem("curved_striae", "Curved Striae", "Microscopy"),
            DiagnosticClueItem("gas_bubbles", "Gas Bubbles", "Microscopy"),
            DiagnosticClueItem("facet_doubling", "Back-Facet Doubling", "Optics"),
            DiagnosticClueItem("swuv_stronger_phosphorescence", "SWUV > LWUV + Phosphorescence", "UV"),
        ),
    )

    @Test
    fun disclosureBuilderFlagsSpecialCareForCompositeAndDiffusion() {
        val ds = sampleDataset()
        val heatOnly = TreatmentsSyntheticsEngine.buildDisclosure(ds, "Ruby", setOf("H"))
        assertFalse(heatOnly.specialCareRequired)
        assertTrue(heatOnly.disclosureText.contains("Heat-treated natural Ruby (H)"))

        val composite = TreatmentsSyntheticsEngine.buildDisclosure(ds, "Ruby", setOf("CE (Composite)"))
        assertTrue(composite.specialCareRequired)
        assertTrue(composite.disclosureText.contains("SPECIAL CARE REQUIRED"))
    }

    @Test
    fun separationEvaluatorRanksMultiClueMatchAndFlagsMandatoryLabReferral() {
        val ds = sampleDataset()
        val verneuilHits = TreatmentsSyntheticsEngine.evaluateSeparation(ds, setOf("curved_striae", "gas_bubbles"), "Ruby")
        assertEquals(listOf("syn_verneuil"), verneuilHits.map { it.entry.id })
        assertTrue(verneuilHits.first().alignmentTier.contains("Strong diagnostic alignment"))
        assertFalse("Must never fabricate percentage scores", verneuilHits.first().alignmentTier.contains("%"))

        val cvdHits = TreatmentsSyntheticsEngine.evaluateSeparation(ds, setOf("swuv_stronger_phosphorescence"), "Diamond")
        assertTrue(cvdHits.first().requiresAdvancedLab)
    }

    @Test
    fun universalSearchRoutesTreatmentsAndEmeraldFillerIntents() {
        val efHits = UniversalSearchEngine.searchFeatures("emerald oil vs opticon", isPrivateEdition = false)
        assertTrue(efHits.firstOrNull()?.feature?.id == "lab.treatments_synthetics")

        val sepHits = UniversalSearchEngine.searchFeatures("curved striae synthetic ruby", isPrivateEdition = false)
        assertTrue(sepHits.firstOrNull()?.feature?.id == "lab.separation_assistant")
    }
}
