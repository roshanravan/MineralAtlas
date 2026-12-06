package com.roshanravan.mineralatlas

import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PearlEngineTest {
    private val publicDataset = PearlEngine.buildPublicCoreDataset()

    @Test fun publicCoreProvidesExact19GiaPearlHues3Neutrals3NearNeutrals() {
        assertFalse(publicDataset.isPrivateDatabase)
        assertEquals(19, publicDataset.circleHues.size)
        assertEquals(10, publicDataset.warmHues.size)
        assertEquals(9, publicDataset.coolHues.size)
        assertEquals(listOf("White", "Gray", "Black"), publicDataset.neutrals.map { it.name })
        assertEquals(listOf("Silver", "Cream", "Brown"), publicDataset.nearNeutrals.map { it.name })
        assertEquals(7, publicDataset.shapes.size)
        // Standard edition public core omits private research studies
        assertTrue(publicDataset.studies.isEmpty())
    }

    @Test fun exactPearlWeightUnitConversionsMatchGiaAndCibjo() {
        // 1 momme = 3.75 g = 18.75 ct = 75 pearl grains
        val oneMomme = PearlEngine.convertFromGrams(3.75)
        assertEquals(3.75, oneMomme.grams, 1e-6)
        assertEquals(18.75, oneMomme.carats, 1e-6)
        assertEquals(75.0, oneMomme.pearlGrains, 1e-6)
        assertEquals(1.0, oneMomme.momme, 1e-6)
        assertEquals(0.001, oneMomme.kan, 1e-6)

        // 1 pearl grain = 0.25 ct = 0.05 g
        assertEquals(0.05, PearlEngine.convertToGrams(1.0, "grains"), 1e-6)
        assertEquals(3.75, PearlEngine.convertToGrams(1.0, "momme"), 1e-6)
        assertEquals(3750.0, PearlEngine.convertToGrams(1.0, "kan"), 1e-6)
    }

    @Test fun shapeSpecificWeightEstimatorAndReverseSolversAreAccurate() {
        // 8.0 mm round sphere at SG 2.73: V = pi * 512 / 6 = 268.08257 mm³ -> 0.73187 g -> 3.659 ct
        val est = PearlEngine.estimatePearlWeight(PearlWeightShape.Round, 8.0, sg = 2.73, stoneCount = 1)
        assertNotNull(est)
        est!!
        val expectedG = ((PI * 512.0 / 6.0) / 1000.0) * 2.73
        assertEquals(expectedG, est.perPearl.grams, 1e-5)
        assertEquals(expectedG * 5.0, est.perPearl.carats, 1e-4)
        assertTrue(est.isEstimated)

        // Reverse diameter solver round-trips back to 8.0 mm
        val solvedD = PearlEngine.solveRoundDiameterMmFromGrams(est.perPearl.grams, 2.73)
        assertNotNull(solvedD)
        assertEquals(8.0, solvedD!!, 1e-4)

        // Parcel estimation scales linearly & reverse count recovers parcel size
        val parcel = PearlEngine.estimatePearlWeight(PearlWeightShape.Round, 6.0, sg = 2.73, stoneCount = 5000)!!
        assertEquals(parcel.perPearl.grams * 5000.0, parcel.total.grams, 1e-4)
        assertEquals(5000, PearlEngine.solveParcelCountFromWeight(parcel.total.grams, 6.0, 2.73))

        // Button oblate spheroid has lower volume than sphere of same diameter
        val button = PearlEngine.estimatePearlWeight(PearlWeightShape.Button, 10.0, depthMm = 6.0, sg = 2.73)!!
        val sphere10 = PearlEngine.estimatePearlWeight(PearlWeightShape.Round, 10.0, sg = 2.73)!!
        assertEquals(sphere10.perPearl.grams * 0.6, button.perPearl.grams, 1e-4)
    }

    @Test fun uniformAndGraduatedStrandCalculatorCoversForwardReverseAndMultiStrand() {
        // Uniform 18 in. (457.2 mm) Princess strand, 8.0 mm, 0.4 mm knot, 12 mm clasp
        val uniform = PearlEngine.calculateStrand(
            mode = StrandSolveMode.LengthToCount,
            isGraduated = false,
            centerDiameterMm = 8.0,
            targetLengthMm = 18.0 * 25.4,
            claspLengthMm = 12.0,
            knotAllowanceMm = 0.4,
            strandCount = 1,
            sg = 2.73,
        )
        assertNotNull(uniform)
        uniform!!
        assertFalse(uniform.isGraduated)
        assertTrue(uniform.pearlCountPerStrand in 51..55)
        assertTrue(uniform.styleClassification.startsWith("Princess"))
        assertEquals((uniform.pearlCountPerStrand - 1) * 0.4, uniform.totalKnotLengthMm, 1e-4)

        // Graduated symmetric strand from 5.0 mm ends to 9.0 mm center
        val grad = PearlEngine.calculateStrand(
            mode = StrandSolveMode.CountToLength,
            isGraduated = true,
            centerDiameterMm = 9.0,
            endDiameterMm = 5.0,
            targetCountPerStrand = 51,
            claspLengthMm = 12.0,
            knotAllowanceMm = 0.4,
            strandCount = 2,
            sg = 2.73,
        )!!
        assertTrue(grad.isGraduated)
        assertEquals(51, grad.pearlDiametersMm.size)
        assertEquals(5.0, grad.pearlDiametersMm.first(), 1e-4)
        assertEquals(5.0, grad.pearlDiametersMm.last(), 1e-4)
        assertEquals(9.0, grad.pearlDiametersMm[25], 1e-4)
        assertTrue(grad.totalPearlCount > 102) // 2nd outer strand has extra drape pearls

        // Reverse Length & Count -> Required Diameter
        val revDiam = PearlEngine.calculateStrand(
            mode = StrandSolveMode.LengthAndCountToDiameter,
            isGraduated = false,
            centerDiameterMm = 8.0,
            targetLengthMm = 412.0, // 12 mm clasp + 400 mm pearls (no knots) -> 50 * 8.0 mm
            targetCountPerStrand = 50,
            claspLengthMm = 12.0,
            knotAllowanceMm = 0.0,
        )!!
        assertEquals(8.0, revDiam.centerDiameterMm, 1e-4)
    }

    @Test fun descriptionBuilderEnforcesOriginAndTreatmentSafeguardsAndPreservesBothNacreScales() {
        val unverifiedNatural = PearlExaminationRecord(
            id = "e1",
            title = "Test Gulf Pearl",
            itemFormat = PearlItemFormat.Individual,
            reportedType = "Natural Saltwater (Lab Report Required)",
            originVerification = "Unverified / Visual observation only",
            treatmentStatus = "Not laboratory-tested / Unknown",
            sizeText = "6.8 mm",
            shape = "Near-round",
            circledModifier = true,
            bodycolor = "Cream",
            overtone = "Rosé (Pink)",
            orient = "Moderate",
            luster = "Very Good",
            surface = "Lightly Spotted",
            nacreScale = PearlNacreScale.Gia2025,
            nacre = "Very Good",
            matching = PEARL_NOT_APPLICABLE,
            measuredWeightText = "2.10 ct",
            notes = "",
            createdEpochMs = 0L,
        )
        val (appraisal, cautions) = PearlEngine.buildPearlDescription(unverifiedNatural, PearlDescriptionStyle.Appraisal)
        assertTrue(appraisal.contains("origin unverified — lab X-ray required"))
        assertTrue(appraisal.contains("Circled Near-round"))
        assertTrue(appraisal.contains("GIA 2025 Scale (5-Tier)"))
        assertTrue(cautions.any { it.contains("X-radiography") })
        assertTrue(cautions.any { it.contains("Untreated status is NOT assumed") })

        // Comparison never invents a numeric quality score
        val cmp = PearlEngine.comparePearls(
            PearlEngine.COMPARISON_PRESETS.first().second.first,
            PearlEngine.COMPARISON_PRESETS.first().second.second,
        )
        assertEquals(10, cmp.factorComparisons.size)
        assertTrue(cmp.observations.any { it.contains("does not invent an arbitrary numerical") })
    }
}
