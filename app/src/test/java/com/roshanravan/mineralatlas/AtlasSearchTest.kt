package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasSearchTest {
    private fun fixture(
        id: Long, name: String, formula: String? = null, alias: MineralName? = null,
        locality: String? = null, classification: String? = null, system: String? = null,
        description: String? = null
    ) = SearchEntry(MineralSummary(id, name, formula, null), listOfNotNull(alias), formula,
        null, classification, system, locality, description)

    @Test fun exactNamesAndPrefixesRankAboveDocumentedSecondaryMatches() {
        val search = MineralSearch(listOf(
            fixture(1, "Beta", locality = "Alphite district"),
            fixture(2, "Alphite group"),
            fixture(3, "Alphite"),
            fixture(4, "Delta", alias = MineralName(19, "Alphite", "legacy variety", "Delta"))
        ))
        val exact = search.search("  ALPHITE  ")
        assertEquals(listOf(3L, 2L, 4L, 1L), exact.map { it.mineral.id })
        assertTrue(exact.last().reason!!.startsWith("Locality"))
        assertTrue(exact[2].reason!!.startsWith("Variety (historical source)"))
        assertEquals(listOf(MatchGroup.Names, MatchGroup.Names, MatchGroup.Names, MatchGroup.Related),
            exact.map { it.group })
        assertEquals("Exact mineral name", exact.first().reason)
        assertEquals(listOf(3L, 2L, 4L, 1L), search.search("alph").map { it.mineral.id })
        assertEquals(3L, search.search("alphtie").first().mineral.id)
    }

    @Test fun descriptionsAreSecondaryAndBrowseHasNoExplanations() {
        val search = MineralSearch(listOf(fixture(3, "Sample", description = "Commonly associated with Alphite"),
            fixture(4, "Alphite")))
        val results = search.search("alphite")
        assertEquals(listOf(MatchGroup.Names, MatchGroup.Related), results.map { it.group })
        assertTrue(results.last().reason!!.startsWith("Description"))
        assertTrue(search.search("").all { it.group == MatchGroup.Browse && it.reason == null })
    }

    @Test fun photoFitUsesLimitingDimensionAndCanFillBeyondNativePixels() {
        assertEquals(1.5f, photoFitScale(1200f, 1600f, 800, 600), 0.001f)
        assertEquals(0.5f, photoFitScale(1200f, 400f, 600, 800), 0.001f)
    }

    @Test fun indexesFormulasElementsAliasesClassificationAndCrystalSystem() {
        val search = MineralSearch(listOf(
            fixture(1, "Example", "Fe2O3", MineralName(10, "Historical word", "historical", null),
                classification = "Oxides", system = "Trigonal"),
            fixture(2, "Unrelated", "CaCO3"),
            fixture(3, "Uncertain", "FeS � H2O")
        ))
        assertEquals(1L, search.search("Ｆｅ₂Ｏ₃").single().mineral.id)
        assertTrue(search.search("fe").first().reason!!.startsWith("Element"))
        assertEquals(1L, search.search("historical word").single().mineral.id)
        assertEquals(1L, search.search("oxides").single().mineral.id)
        assertEquals(1L, search.search("trigonal").single().mineral.id)
        assertEquals(3, search.search("").size)
        assertEquals("Example", search.get(1)?.name)
    }

    @Test fun formatsStoichiometryAndExplicitChargeWithoutGuessingUnknownText() {
        assertEquals("(Pb,Ca)₃Sb₂O₈", displayFormula("(Pb,Ca)3Sb2O8"))
        assertEquals("[Fe₀.₅Mg₀.₅]₂SiO₄·2H₂O", displayFormula("[Fe0.5Mg0.5]2SiO4·2H2O"))
        assertEquals("Fe²⁺", displayFormula("Fe^2+"))
        assertEquals("SiO₂", displayFormula(" SiO2 "))
        assertEquals("CuSO₄ · 5H₂O", displayFormula("CuSO4 · 5H2O"))
        assertEquals("SO₄²⁻", displayFormula("SO4^{2-}"))
        assertEquals("Fe3+", displayFormula("Fe3+"))
        assertEquals("FeS � H2O", displayFormula("FeS � H2O"))
        assertNull(displayFormula(" "))
    }

    @Test fun preservesUnknownRangeEndpointsAndSourceTerminology() {
        assertEquals("Minimum 4.5", sourceRange("4.5", null))
        assertEquals("1.5–1.6", sourceRange("1.5", "1.6"))
        assertEquals("5", sourceRange("5", "5"))
        assertNull(sourceRange(null, null))
    }
}
