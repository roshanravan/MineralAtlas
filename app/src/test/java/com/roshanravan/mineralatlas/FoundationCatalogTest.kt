package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class FoundationCatalogTest {
    private val species = FoundationEntity("mineral.test", "Specimen", "species", emptyList())
    private val variety = FoundationEntity("gem.test", "Blue variety", "variety", listOf("Blue gem"))
    private val catalog = FoundationCatalog("fixture", emptyMap(), listOf(species,variety).associateBy { it.id },
        listOf(FoundationRelation(variety.id,"variety_of",species.id,"fixture")),
        listOf(FoundationObservation(variety.id,"Refractive index","1.6","Synthetic","fixture")))

    @Test fun searchUsesParentVarietyAliasAndProperty() {
        assertEquals(listOf(variety),catalog.search("Specimen refractive"))
        assertEquals(listOf(variety),catalog.search("BLUE GEM"))
        assertTrue(catalog.search("thermal").isEmpty())
    }

    @Test fun scopedEntriesLinkToLegacySpeciesWithoutFlattening() {
        assertEquals(species,catalog.legacyAnchor(variety.id))
        assertEquals(listOf(variety),catalog.forMineral(species.name))
        assertTrue(catalog.forMineral(variety.name).isEmpty())
        assertNull(catalog.legacyAnchor("unknown"))
    }
}
