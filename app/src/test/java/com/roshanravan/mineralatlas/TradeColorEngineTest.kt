package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class TradeColorEngineTest {

    private fun sampleDataset(): TradeColorDataset = TradeColorDataset(
        author = "Farshid Roshanravan",
        sources = listOf(TradeColorSourceRef("roshanravan_gct", "Trade Color Terms", "Farshid Roshanravan", "2025", "owner_original")),
        labPolicies = listOf(LabPolicyProfile("SSEF & Gübelin", "Strict", "Yes", "Independent", "Harmonized 2015")),
        ethicalGuidance = listOf(EthicalGuidanceSection("Guardrails", listOf("No RGB assignment"))),
        terms = listOf(
            TradeColorTerm(
                id = "pigeon_blood", term = "Pigeon's Blood", gemstoneSpecies = "Ruby (Corundum)",
                standardizationStatus = "Strict Lab Callout",
                commercialUsage = "Top vivid red ruby designation",
                scientificDescription = "Cr3+ vivid red with strong red fluorescence",
                historicalUsage = "Mogok Myanmar ko-twe",
                labCriteria = mapOf("SSEF & Gübelin" to "Strictly unheated", "GRS" to "Allows standard heat"),
                geographicAssociations = "Myanmar, Mozambique",
                originLimitations = "Color NEVER proves Burmese origin.",
                treatmentConsiderations = "Glass filling disqualifies across all labs.",
                labVsTradeDifferences = "Dealers apply more broadly than labs.",
                canonicalLinkType = "ColorReference", canonicalLinkId = "Ruby",
                sourceIds = listOf("roshanravan_gct"),
            ),
            TradeColorTerm(
                id = "paraiba", term = "Paraíba", gemstoneSpecies = "Cuprian Elbaite Tourmaline",
                standardizationStatus = "Harmonized by LMHC (IS #6)",
                commercialUsage = "Neon blue/green Cu-bearing tourmaline",
                scientificDescription = "Cu2+ and Mn chromophores",
                historicalUsage = "1989 Paraíba State Brazil",
                labCriteria = mapOf("LMHC" to "Cu-bearing elbaite regardless of origin"),
                geographicAssociations = "Brazil, Mozambique, Nigeria",
                originLimitations = "Variety name does NOT prove Brazilian origin.",
                treatmentConsiderations = "Low-temperature heating common.",
                labVsTradeDifferences = "LMHC allows African deposits with Cu.",
                canonicalLinkType = "ColorReference", canonicalLinkId = "Tourmaline",
                sourceIds = listOf("roshanravan_gct"),
            ),
        ),
    )

    @Test
    fun filtersByDiacriticNormalizedQueryAndSpecies() {
        val ds = sampleDataset()

        // ASCII "paraiba" matches accented "Paraíba"
        val p = TradeColorEngine.filterTerms(ds, query = "paraiba")
        assertEquals(listOf("paraiba"), p.map(TradeColorTerm::id))

        // Species filter isolates Corundum
        val c = TradeColorEngine.filterTerms(ds, speciesFilter = "Corundum")
        assertEquals(listOf("pigeon_blood"), c.map(TradeColorTerm::id))

        // Guardrail notice explicitly forbids RGB assignment and origin-from-color inference
        assertTrue(TradeColorEngine.SCIENTIFIC_GUARDRAIL_NOTICE.contains("RGB"))
        assertTrue(TradeColorEngine.SCIENTIFIC_GUARDRAIL_NOTICE.contains("never proves geographic origin"))
    }
}
