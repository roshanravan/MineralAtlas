package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class ProfessionalLaboratoryTest {
    @Test fun opticalAndMixedParcelWorkedExamples() {
        // Critical angle: arcsin(n2 / n1) * 180 / pi
        assertEquals(41.8103, criticalAngle(1.5, 1.0)!!, 0.0001)
        assertEquals(24.4397, criticalAngle(2.417, 1.0)!!, 0.0001) // Diamond/Air
        assertEquals(34.4892, criticalAngle(1.766, 1.0)!!, 0.0001) // Corundum/Air
        assertEquals(40.4292, criticalAngle(1.542, 1.0)!!, 0.0001) // Quartz/Air
        assertNull(criticalAngle(1.0, 1.5))
        assertNull(criticalAngle(1.5, 1.5))
        assertNull(criticalAngle(0.9, 1.0))
        assertNull(criticalAngle(5.5, 1.0))

        // Hydrostatic specific gravity: air / (air - wet) * liquidSg
        assertEquals(4.0, hydrostaticGravity(4.0, 3.0, 1.0)!!, 1e-9)
        assertEquals(3.52, hydrostaticGravity(3.52, 2.52, 1.0)!!, 1e-9)
        assertEquals(2.72 * 0.998, hydrostaticGravity(2.72, 1.72, 0.998)!!, 1e-9)
        assertNull(hydrostaticGravity(0.0, 0.0, 1.0))
        assertNull(hydrostaticGravity(2.0, 2.0, 1.0))
        assertNull(hydrostaticGravity(2.0, 2.5, 1.0))
        assertNull(hydrostaticGravity(4.0, 3.0, 0.0))

        // Birefringence: high - low for ordered valid RI readings
        assertEquals(0.008, birefringence(1.762, 1.770)!!, 1e-9)
        assertEquals(0.009, birefringence(1.544, 1.553)!!, 1e-9)
        assertEquals(0.0, birefringence(1.718, 1.718)!!, 1e-9)
        assertNull(birefringence(1.770, 1.762))
        assertNull(birefringence(0.95, 1.50))

        // Melee and parcel calculator
        assertEquals(1.5, parcelWeight(listOf(ParcelLine(10, .10), ParcelLine(5, .10)))!!, 1e-9)
        assertEquals(3.75, parcelWeight(listOf(ParcelLine(25, .05), ParcelLine(10, .25)))!!, 1e-9)
        assertNull(parcelWeight(emptyList()))
        assertNull(parcelWeight(listOf(ParcelLine(0, .10))))
        assertNull(parcelWeight(listOf(ParcelLine(5, -0.10))))
    }

    @Test fun laboratoryDiagnosticCriteriaActivelyScoreAndRankCandidates() {
        val rubyRec = IdentificationRecord(
            mineral = MineralSummary(-1L, "Ruby", null, null),
            fields = emptyMap(),
            additional = mapOf(
                Diagnostic.Absorption to listOf(RecordedProperty("693 nm, 668 nm", "GIA Lab Manual", setOf("693 nm", "668 nm"))),
                Diagnostic.Fluorescence to listOf(RecordedProperty("longwave red", "GIA Lab Manual", setOf("longwave red"))),
                Diagnostic.Pleochroism to listOf(RecordedProperty("strong", "GIA Lab Manual", setOf("strong"))),
                Diagnostic.Magnification to listOf(RecordedProperty("fingerprint", "GIA Lab Manual", setOf("fingerprint")))
            ),
            species = "Corundum", gemReference = true
        )
        val diamondRec = IdentificationRecord(
            mineral = MineralSummary(-2L, "Diamond", null, null),
            fields = emptyMap(),
            additional = mapOf(
                Diagnostic.Dispersion to listOf(RecordedProperty("0.044", "GIA Lab Manual", ranges = listOf(Interval(0.044, 0.044)))),
                Diagnostic.Pleochroism to listOf(RecordedProperty("none", "GIA Lab Manual", setOf("none"))),
                Diagnostic.Absorption to listOf(RecordedProperty("415.5 nm", "GIA Lab Manual", setOf("415.5 nm")))
            ),
            gemReference = true
        )
        val zirconRec = IdentificationRecord(
            mineral = MineralSummary(-3L, "Zircon", null, null),
            fields = emptyMap(),
            additional = mapOf(
                Diagnostic.Absorption to listOf(RecordedProperty("653.5 nm", "GIA Lab Manual", setOf("653.5 nm"))),
                Diagnostic.Doubling to listOf(RecordedProperty("strong", "GIA Lab Manual", setOf("strong")))
            ),
            gemReference = true
        )
        val catalog = listOf(rubyRec, diamondRec, zirconRec)

        val rubyHits = identify(catalog, mapOf(
            Diagnostic.Absorption to Observation.Terms(setOf("693 nm")),
            Diagnostic.Fluorescence to Observation.Terms(setOf("longwave red")),
            Diagnostic.Pleochroism to Observation.Terms(setOf("strong")),
            Diagnostic.Magnification to Observation.Terms(setOf("fingerprint"))
        ), false, IdentifyMode.Gemology)
        assertEquals("Ruby", rubyHits.first().record.mineral.name)
        assertEquals(4, rubyHits.first().matches)

        val diamondHits = identify(catalog, mapOf(
            Diagnostic.Dispersion to Observation.Reading(Interval(0.044, 0.044), 0.003),
            Diagnostic.Absorption to Observation.Terms(setOf("415.5 nm"))
        ), false, IdentifyMode.Gemology)
        assertEquals("Diamond", diamondHits.first().record.mineral.name)
        assertEquals(2, diamondHits.first().matches)

        val zirconHits = identify(catalog, mapOf(
            Diagnostic.Absorption to Observation.Terms(setOf("653.5 nm")),
            Diagnostic.Doubling to Observation.Terms(setOf("strong"))
        ), false, IdentifyMode.Gemology)
        assertEquals("Zircon", zirconHits.first().record.mineral.name)
        assertEquals(2, zirconHits.first().matches)
    }

    @Test fun forwardAndReverseEstimatesShareCoefficients() {
        val spec = WeightSpec(8.0, 6.0, 3.0, 4.0, 0.0)
        val standard = estimateWeight(EstimatorCut.AppraisalOvalCab, spec) as WeightResult.Valid
        val shallow = estimateWeight(EstimatorCut.ShallowOvalCab, spec) as WeightResult.Valid
        assertEquals(1.4976, standard.estimate.carats, 1e-9)
        assertEquals(1.6704, shallow.estimate.carats, 1e-9)
        assertEquals(3.0, reverseDepth(EstimatorCut.AppraisalOvalCab, 8.0, 6.0, 4.0, 1.4976)!!, 1e-9)
        val diamond = estimateWeight(EstimatorCut.DiamondRound, WeightSpec(6.5, 6.5, 4.0, 3.52, 0.0)) as WeightResult.Valid
        assertEquals(1.0309, diamond.estimate.carats, 1e-9)
        assertTrue(estimateWeight(EstimatorCut.DiamondRound, WeightSpec(6.5, 6.5, 4.0, 3.52, 1.0)) is WeightResult.Invalid)
        assertNull(reverseDepth(EstimatorCut.DoubleCab, 8.0, 6.0, 4.0, 1.0))
    }

    @Test fun normalizePinnedStableIdsAndMoveWithoutDuplicates() {
        val pins = normalizePins(listOf("Gravity", "missing", "Gravity", "RingSize"))
        assertEquals(listOf(Toolkit.Gravity, Toolkit.RingSize), pins)
        assertEquals(listOf(Toolkit.RingSize, Toolkit.Gravity), pins.movePin(Toolkit.RingSize, -1))
        assertEquals(pins, pins.movePin(Toolkit.Gravity, -1))
        assertEquals(IdentifyMode.Mineralogy, IdentifyMode.fromSession("", true))
        assertEquals(IdentifyMode.Gemology, IdentifyMode.fromSession("Gemology", false))
        val gemSections = identifySections(IdentifyMode.Gemology)
        assertEquals(
            listOf(
                "Visual observations",
                "Optical properties",
                "Physical properties",
                "Spectroscopic properties",
                "Fluorescence",
                "Microscopic observations",
                "Crystallographic properties",
            ),
            gemSections.map { it.first },
        )
        assertEquals(Diagnostic.Color, gemSections[0].second.first())
        assertEquals(Diagnostic.RefractiveIndex, gemSections[1].second.first())
        assertEquals(Diagnostic.SpecificGravity, gemSections[2].second.first())
        // Verify all 21 diagnostic properties are preserved without removal or duplication
        val allGemProps = gemSections.flatMap { it.second }
        assertEquals(Diagnostic.entries.size, allGemProps.size)
        assertEquals(Diagnostic.entries.toSet(), allGemProps.toSet())
        // Mode-specific distinctness preserved for Quick and Mineralogy
        assertEquals("Common observations", identifySections(IdentifyMode.Quick).first().first)
        assertEquals(Diagnostic.Color, identifySections(IdentifyMode.Quick).first().second.first())
        assertEquals("Physical and crystallographic properties", identifySections(IdentifyMode.Mineralogy).first().first)
        assertEquals(Diagnostic.Hardness, identifySections(IdentifyMode.Mineralogy).first().second.first())
        val allMinProps = identifySections(IdentifyMode.Mineralogy).flatMap { it.second }
        assertEquals(Diagnostic.entries.toSet(), allMinProps.toSet())
        // Catalog coverage must not appear as an identification section in any mode
        IdentifyMode.entries.forEach { m ->
            assertTrue(identifySections(m).none { it.first.contains("coverage", ignoreCase = true) })
        }
    }
}
