package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Test

class AdvancedIdentificationEvidenceTest {
    @Test fun disagreementStaysVisibleAlongsideSupport() {
        val property = Diagnostic.SpecificGravity
        val supporting = RecordedProperty("3.52", "Chart", ranges = listOf(Interval(3.52, 3.52)))
        val differing = RecordedProperty("3.9", "Catalog", ranges = listOf(Interval(3.9, 3.9)))
        val material = IdentificationRecord(MineralSummary(1, "Reference", null, null), mapOf(property to supporting),
            mapOf(property to listOf(differing)))
        val observed = mapOf(property to Observation.Reading(Interval(3.52, 3.52), 0.0))
        val evidence = identify(listOf(material), observed, strict = false).single().evidence.single()
        assertEquals(MatchStatus.Partial, evidence.status)
        assertEquals(listOf(MatchStatus.Exact, MatchStatus.Conflict), evidence.references.map { it.second })
    }

    @Test fun sampleSpecificObservationDoesNotExcludeCandidate() {
        val property = Diagnostic.Fluorescence
        val reference = RecordedProperty("Longwave blue", "Observed sample", setOf("longwave blue"), canContradict = false)
        val material = IdentificationRecord(MineralSummary(1, "Reference", null, null), mapOf(property to reference))
        val observed = mapOf(property to Observation.Terms(setOf("shortwave red")))
        val evidence = identify(listOf(material), observed, strict = true).single().evidence.single()
        assertEquals(MatchStatus.Missing, evidence.status)
    }

    @Test fun chartCrystalClassificationUsesIdentificationVocabulary() {
        assertEquals("cubic (isometric)", chartObservation(Diagnostic.CrystalSystem, "Cubic"))
        assertEquals("colorless", chartObservation(Diagnostic.Color, "Colorless"))
    }
}
