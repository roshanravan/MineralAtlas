package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class ProfessionalLaboratoryTest {
    @Test fun opticalAndMixedParcelWorkedExamples() {
        assertEquals(41.8103, criticalAngle(1.5, 1.0)!!, 0.0001)
        assertNull(criticalAngle(1.0, 1.5))
        assertEquals(1.5, parcelWeight(listOf(ParcelLine(10, .10), ParcelLine(5, .10)))!!, 1e-9)
        assertNull(parcelWeight(listOf(ParcelLine(0, .10))))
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
        assertEquals(Diagnostic.RefractiveIndex, identifySections(IdentifyMode.Gemology).first().second.first())
        assertEquals(Diagnostic.Hardness, identifySections(IdentifyMode.Mineralogy).first().second.first())
    }
}
