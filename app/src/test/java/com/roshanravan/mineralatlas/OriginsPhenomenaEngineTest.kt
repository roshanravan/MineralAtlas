package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OriginsPhenomenaEngineTest {

    private fun sampleDataset(): OriginsPhenomenaDataset = OriginsPhenomenaDataset(
        schema = "mineralatlas.origins_phenomena.v1",
        generatedUtc = "2026-12-06T00:00:00Z",
        sources = listOf(OriginSourceRef("roshanravan_provenance", "Power of Provenance", "Farshid Roshanravan", "2025", "owner_original")),
        depositComparisonPresets = listOf(DepositComparisonPreset("dcmp_ruby", "Mogok vs Mozambique", listOf("org_mogok", "org_moz"))),
        deposits = listOf(
            GemstoneDepositProfile("org_mogok", "Mogok", "Myanmar", listOf("Ruby"), "Marble-Hosted", "Rutile silk & calcite", "Low Fe", "Strong red LWUV", "Requires LA-ICP-MS"),
            GemstoneDepositProfile("org_moz", "Montepuez", "Mozambique", listOf("Ruby"), "Amphibole Metamorphic", "Amphibole & mica", "Low-to-moderate Fe", "Variable LWUV", "Color never proves origin"),
        ),
        opticalPhenomena = listOf(
            OpticalPhenomenonProfile("ph_asterism", "Asterism", "asterism", "Needle reflection", "60/120 deg rutile silk", "High-dome cabochon", "Single pinpoint light", listOf("Star Ruby"), "Beware synthetic stars"),
            OpticalPhenomenonProfile("ph_color_change", "Color Change", "color_change", "Two transmission windows", "Cr3+/V3+", "Faceted", "Daylight vs Incandescent", listOf("Alexandrite"), "Distinct from pleochroism"),
        ),
        provenanceChecklist = listOf(
            ProvenanceCheckItem("p1", "1. Verify Lab Tier", "Check GIA/SSEF/Gubelin"),
            ProvenanceCheckItem("p2", "2. Match Stone to Plot", "Check mm & weight"),
        ),
    )

    @Test
    fun filtersDepositsByGeologyAndBuildsProvenanceAudit() {
        val ds = sampleDataset()
        val marble = OriginsPhenomenaEngine.filterDeposits(ds, geologyFilter = "Marble")
        assertEquals(listOf("org_mogok"), marble.map { it.id })

        val audit = OriginsPhenomenaEngine.buildProvenanceAuditSummary(ds, "2.5 ct Ruby", setOf("p1"))
        assertTrue(audit.contains("Verified Steps: 1 / 2"))
        assertTrue(audit.contains("color appearance NEVER proves geographic origin"))
    }

    @Test
    fun universalSearchRoutesOriginsAndPhenomenaIntents() {
        val orgHits = UniversalSearchEngine.searchFeatures("mogok vs mozambique ruby origin", isPrivateEdition = false)
        assertTrue(orgHits.firstOrNull()?.feature?.id == "ref.origins_atlas")

        val phHits = UniversalSearchEngine.searchFeatures("asterism star ruby phenomenon", isPrivateEdition = false)
        assertTrue(phHits.firstOrNull()?.feature?.id == "ref.optical_phenomena")
    }
}
