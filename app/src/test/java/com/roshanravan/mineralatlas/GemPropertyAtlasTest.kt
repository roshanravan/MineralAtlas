package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class GemPropertyAtlasTest {
    private val alpha = AtlasMaterial("A-1", "Example Alpha", "Species Alpha", listOf("Citríne Fixture"),
        mapOf(AtlasNumber.RI to Interval(1.5, 1.6), AtlasNumber.SG to Interval(2.5, 2.8)),
        mapOf(AtlasTerm.Color to setOf("Yellow"), AtlasTerm.Sign to setOf("Positive")), emptyMap(), emptyList())
    private val beta = alpha.copy(id = "B-1", name = "Example Beta", profileName = null, aliases = emptyList(),
        numbers = mapOf(AtlasNumber.RI to Interval(1.7, 1.8)),
        terms = mapOf(AtlasTerm.Color to setOf("Blue")))
    private val gamma = beta.copy(id = "B-2", name = "Example Gamma", numbers = emptyMap())
    private val rows = listOf(beta, gamma, alpha)

    @Test fun combinedChartRangeAndTermFiltersUseOverlap() {
        val filter = AtlasFilter("citrine fixture", "A", mapOf(
            AtlasNumber.RI to Interval(1.6, 1.65), AtlasNumber.SG to Interval(2.55, 2.75)
        ), mapOf(AtlasTerm.Color to "Yellow", AtlasTerm.Sign to "Positive"))
        assertEquals(listOf(alpha), filter.apply(rows))
        assertTrue(filter.copy(chart = "B").apply(rows).isEmpty())
        assertTrue(filter.copy(terms = mapOf(AtlasTerm.Sign to "Negative")).apply(rows).isEmpty())
        assertEquals(listOf(alpha), AtlasFilter("species alpha").apply(rows))
    }

    @Test fun numericSortKeepsMissingValuesLastInBothDirections() {
        assertEquals(listOf(alpha, beta, gamma), AtlasFilter(sort = AtlasNumber.RI).apply(rows))
        assertEquals(listOf(beta, alpha, gamma), AtlasFilter(sort = AtlasNumber.RI, descending = true).apply(rows))
    }

    @Test fun rangeAcceptsOpenEndpointAndRejectsInvalidNumbers() {
        assertEquals(Interval(1.0, 1.7), atlasRange(AtlasNumber.RI, "", "1.7"))
        assertEquals(Interval(2.5, 30.0), atlasRange(AtlasNumber.SG, "2.5", ""))
        assertNull(atlasRange(AtlasNumber.RI, "NaN", ""))
        assertNull(atlasRange(AtlasNumber.Hardness, "8", "3"))
        assertNull(atlasRange(AtlasNumber.Hardness, "11", ""))
    }
}
