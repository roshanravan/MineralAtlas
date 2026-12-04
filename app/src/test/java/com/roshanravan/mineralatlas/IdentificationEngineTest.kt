package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class IdentificationEngineTest {
    private fun record(id: Long, name: String, vararg fields: Pair<Diagnostic, RecordedProperty>) =
        IdentificationRecord(MineralSummary(id, name, null, null), mapOf(*fields))
    private fun numeric(low: Double, high: Double = low) =
        RecordedProperty(Interval(low, high).display(), "Test fixture", ranges = listOf(Interval(low, high)))
    private fun term(vararg values: String) = RecordedProperty(values.joinToString(), "Synthetic fixture", values.toSet())
    private fun reading(low: Double, high: Double = low, tolerance: Double = 0.0) =
        Observation.Reading(Interval(low, high), tolerance)

    @Test fun representativeReferenceHardnessCases() {
        // Small independently sourced test fixtures; see docs/IDENTIFICATION.md.
        val cases = listOf(
            Triple("Diamond", 10.0, 10.0), Triple("Corundum", 9.0, 9.0),
            Triple("Beryl", 7.5, 8.0), Triple("Quartz", 7.0, 7.0),
            Triple("Spinel", 8.0, 8.0), Triple("Topaz", 8.0, 8.0),
            Triple("Fluorite", 4.0, 4.0), Triple("Calcite", 3.0, 3.0),
            Triple("Zircon", 6.0, 7.5), Triple("Schorl", 7.0, 7.0),
            Triple("Almandine", 7.0, 7.5), Triple("Chrysoberyl", 8.5, 8.5),
            Triple("Forsterite", 7.0, 7.0), Triple("Fluorapatite", 5.0, 5.0),
            Triple("Orthoclase", 6.0, 6.5)
        )
        val records = cases.mapIndexed { i, (name, low, high) ->
            record(i.toLong(), name, Diagnostic.Hardness to numeric(low, high))
        }
        for ((name, low, high) in cases) {
            assertTrue(name, identify(records, mapOf(Diagnostic.Hardness to reading(low, high)), true)
                .any { it.record.mineral.name == name && it.matches == 1 })
        }
        assertEquals(listOf("Diamond"), identify(records, mapOf(Diagnostic.Hardness to reading(10.0)), true)
            .map { it.record.mineral.name })
    }

    @Test fun exactOverlapAndInclusiveToleranceRemainDistinct() {
        val mineral = record(1, "Fixture", Diagnostic.Hardness to numeric(7.0, 8.0))
        fun outcome(observation: Observation.Reading) =
            identify(listOf(mineral), mapOf(Diagnostic.Hardness to observation), true).singleOrNull()?.evidence?.single()?.status
        assertEquals(MatchStatus.Exact, outcome(reading(7.1, 7.8)))
        assertEquals(MatchStatus.Partial, outcome(reading(6.9, 7.3)))
        assertEquals(MatchStatus.Exact, outcome(reading(6.8, tolerance = .2)))
        assertNull(outcome(reading(6.7999, tolerance = .2)))
    }

    @Test fun strictRejectsConflictButRetainsUnavailableRecords() {
        val records = listOf(
            record(1, "Measured", Diagnostic.Hardness to numeric(7.0), Diagnostic.Color to term("blue")),
            record(2, "Unmeasured"),
            record(3, "Agreeing", Diagnostic.Hardness to numeric(7.0), Diagnostic.Color to term("red")),
            record(4, "Conflicting", Diagnostic.Hardness to numeric(4.0), Diagnostic.Color to term("blue"))
        )
        val input = mapOf(Diagnostic.Hardness to reading(7.0), Diagnostic.Color to Observation.Terms(setOf("red")))
        assertEquals(listOf("Agreeing", "Unmeasured"), identify(records, input, true).map { it.record.mineral.name })
        val flexible = identify(records.reversed(), input, false)
        assertEquals(listOf("Agreeing", "Measured", "Unmeasured"), flexible.map { it.record.mineral.name })
        assertEquals(1, flexible[1].conflicts)
        assertEquals(2, flexible[2].unavailable)
        assertEquals(0, flexible[2].matches)
        assertTrue(identify(records.takeLast(1), input, false).isEmpty())
        assertTrue(identify(records, emptyMap(), true).isEmpty())
    }

    @Test fun measuredAgreementOutranksSubjectiveAgreementAndTiesAreStable() {
        val records = listOf(
            record(3, "Same", Diagnostic.Hardness to numeric(7.0)),
            record(2, "Same", Diagnostic.Hardness to numeric(7.0)),
            record(1, "Color evidence", Diagnostic.Color to term("red"))
        )
        val input = mapOf(Diagnostic.Hardness to reading(7.0), Diagnostic.Color to Observation.Terms(setOf("red")))
        assertEquals(listOf(2L, 3L, 1L), identify(records, input, false).map { it.record.mineral.id })
        assertEquals(identify(records, input, false), identify(records.reversed(), input, false))
    }

    @Test fun multipleColorsAndCandidateSpecificSuggestions() {
        val records = listOf(record(1, "A", Diagnostic.Color to term("red", "blue"), Diagnostic.RefractiveIndex to numeric(1.54)),
            record(2, "B", Diagnostic.Color to term("blue"), Diagnostic.RefractiveIndex to numeric(1.76)))
        val input = mapOf(Diagnostic.Color to Observation.Terms(setOf("red", "blue")))
        val results = identify(records, input, true)
        assertEquals(listOf(MatchStatus.Exact, MatchStatus.Partial), results.map { it.evidence.single().status })
        assertEquals(Diagnostic.RefractiveIndex, suggestedChecks(results, input.keys).single().property)
    }

    @Test fun inputsAndUninterpretableSourceDescriptionsAreRejected() {
        assertNull(parseReading(Diagnostic.Hardness, "7", "6", ""))
        assertNull(parseReading(Diagnostic.Hardness, "NaN", "", ""))
        assertNull(parseReading(Diagnostic.RefractiveIndex, "1.6", "", "-1"))
        assertNull(parseReading(Diagnostic.Hardness, "0", "", ""))
        assertEquals(.1, parseReading(Diagnostic.Hardness, "7", "8", ".1")!!.tolerance, 0.0)
        val accepted = setOf("blue", "green")
        assertEquals(accepted, diagnosticTerms("Pale blue to green", accepted, shades = true))
        assertTrue(diagnosticTerms("blue in transmitted light", accepted, shades = true).isEmpty())
        assertTrue(isIdentificationGroup("Feldspar", null))
        assertTrue(isIdentificationGroup("Example supergroup", null))
        assertFalse(isIdentificationGroup("Orthoclase", null))
    }

    @Test fun rubyPointReadingSupportsEitherRecordedSlot() {
        // Controlled-case reproduction with a synthetic comparison catalog.
        val readings = mapOf(
            Diagnostic.Color to Observation.Terms(setOf("red")),
            Diagnostic.Hardness to reading(9.0, tolerance = 0.1),
            Diagnostic.Luster to Observation.Terms(setOf("vitreous")),
            Diagnostic.Transparency to Observation.Terms(setOf("transparent")),
            Diagnostic.RefractiveIndex to reading(1.765, tolerance = 0.005),
            Diagnostic.OpticalCharacter to Observation.Terms(setOf("uniaxial")),
            Diagnostic.OpticSign to Observation.Terms(setOf("negative"))
        )
        val ruby = record(1, "Corundum",
            Diagnostic.Color to term("red"), Diagnostic.Hardness to numeric(9.0),
            Diagnostic.Luster to term("vitreous"), Diagnostic.Transparency to term("transparent"),
            Diagnostic.RefractiveIndex to RecordedProperty("RIa; RIb", "Unassigned test slots",
                ranges = listOf(Interval(1.760, 1.760), Interval(1.768, 1.768))),
            Diagnostic.OpticalCharacter to term("uniaxial"), Diagnostic.OpticSign to term("negative"))
        val weak = record(2, "Color only", Diagnostic.Color to term("red"))
        val conflicting = ruby.copy(mineral = MineralSummary(3, "Conflicting sign", null, null),
            fields = ruby.fields + (Diagnostic.OpticSign to term("positive")))
        for (strict in listOf(false, true)) {
            val results = identify(listOf(weak, conflicting, ruby), readings, strict)
            assertEquals("Corundum", results.first().record.mineral.name)
            assertEquals(7, results.first().matches)
            assertEquals(Agreement.Strong, results.first().agreement)
            assertEquals(Agreement.Insufficient, results.last().agreement)
            assertEquals(!strict, results.any { it.agreement == Agreement.Mixed })
        }
        val observedRange = readings + (Diagnostic.RefractiveIndex to reading(1.759, 1.761))
        val compatibleRange = identify(listOf(ruby), observedRange, true).single()
        assertEquals(1, compatibleRange.partial)
        assertEquals(Agreement.Strong, compatibleRange.agreement)
    }

    @Test fun sampleReferenceDoesNotExcludeAndCrystalCorrectionsAreIndividual() {
        assertEquals("Trigonal", verifiedCrystalClassification("Corundum")?.label)
        assertEquals("Hexagonal", verifiedCrystalClassification("Beryl")?.label)
        assertEquals("Amorphous", verifiedCrystalClassification("Opal")?.label)
        assertNull(verifiedCrystalClassification("Unverified fixture"))
        assertEquals(7, CrystalSystem.entries.size)
        assertNull(parseReading(Diagnostic.Birefringence, "0.01", "0.001", ""))
        assertNull(parseReading(Diagnostic.Birefringence, "Infinity", "", ""))
        val mineral = record(1, "Corundum", Diagnostic.Birefringence to supplementalBirefringence("Corundum")!!)
        fun compare(value: Double) =
            identify(listOf(mineral), mapOf(Diagnostic.Birefringence to reading(value)), true).single()
        assertEquals(MatchStatus.Exact, compare(0.009).evidence.single().status)
        assertEquals(MatchStatus.Missing, compare(0.025).evidence.single().status)
    }

}
