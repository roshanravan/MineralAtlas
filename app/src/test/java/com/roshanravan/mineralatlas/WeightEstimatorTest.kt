package com.roshanravan.mineralatlas

import java.io.File
import kotlin.math.PI
import org.junit.Assert.*
import org.junit.Test

class WeightEstimatorTest {
    private fun estimate(cut: EstimatorCut, spec: WeightSpec) = (estimateWeight(cut, spec) as WeightResult.Valid).estimate
    private val registry get() = File("src/main/res/raw/estimator_gems_v1.txt").takeIf(File::exists)
        ?: File("app/src/main/res/raw/estimator_gems_v1.txt")

    @Test fun inverseModelsRecoverMeasuredDimensions() {
        EstimatorCut.entries.filter { it.method != WeightMethod.Unverified }.forEach { cut ->
            val sphere = cut.method == WeightMethod.Sphere
            val original = WeightSpec(10.0, if (cut.diameterBased) 10.0 else 8.0,
                if (sphere) 10.0 else 5.0, 3.52, 0.0)
            val target = estimate(cut, original).carats
            val unknowns = when {
                sphere -> listOf(WeightUnknown.Overall)
                cut.diameterBased -> listOf(WeightUnknown.Overall, WeightUnknown.Length, WeightUnknown.Depth)
                else -> WeightUnknown.entries
            }
            unknowns.forEach { unknown ->
                val solved = solveWeightDimensions(cut, unknown, target, original,
                    original.length / original.width, original.depth / original.width)
                assertNotNull("${cut.name} ${unknown.name}", solved)
                requireNotNull(solved)
                assertEquals(original.length, solved.length, 1e-10)
                assertEquals(original.width, solved.width, 1e-10)
                assertEquals(original.depth, solved.depth, 1e-10)
            }
        }
    }

    @Test fun reverseWeightRejectsInvalidProportionsAndUnsupportedModels() {
        val known = WeightSpec(10.0, 8.0, 5.0, 4.0, 0.0)
        assertNull(solveWeightDimensions(EstimatorCut.Oval, WeightUnknown.Overall, 1.0, known, 0.5, 0.6))
        assertNull(solveWeightDimensions(EstimatorCut.Oval, WeightUnknown.Overall, 1.0, known, 1.3, Double.NaN))
        assertNull(solveWeightDimensions(EstimatorCut.TaperedBaguette, WeightUnknown.Depth, 1.0, known))
        assertNull(solveWeightDimensions(EstimatorCut.Oval, WeightUnknown.Width, 1000.0, known))
        assertTrue(solveWeightDimensionsDetailed(EstimatorCut.DiamondRound, WeightUnknown.Overall, 1.0,
            WeightSpec(Double.NaN, Double.NaN, Double.NaN, 1.0, 1.0), 1.0, 0.6) is ReverseWeightResult.Invalid)
    }

    @Test fun reverseWeightMatchesIndependentWorkedFormulasAndAvoidsDiamondDoubleSg() {
        // Independent check: Diamond round brilliant 1.00 ct, 60% depth, 0% girdle
        // D^2 * (0.60 * D) * 0.0061 = 1.00 => D = cbrt(1.00 / 0.00366)
        val expectedDiamondDiameter = Math.cbrt(1.0 / (0.60 * 0.0061))
        val diamondSg1 = solveWeightDimensionsDetailed(
            EstimatorCut.DiamondRound, WeightUnknown.Overall, 1.0,
            WeightSpec(Double.NaN, Double.NaN, Double.NaN, 1.0, 0.0), 1.0, 0.60
        ) as ReverseWeightResult.Valid
        val diamondSg352 = solveWeightDimensionsDetailed(
            EstimatorCut.DiamondRound, WeightUnknown.Overall, 1.0,
            WeightSpec(Double.NaN, Double.NaN, Double.NaN, 3.52, 0.0), 1.0, 0.60
        ) as ReverseWeightResult.Valid
        assertEquals(expectedDiamondDiameter, diamondSg1.spec.length, 1e-10)
        assertEquals(diamondSg1.spec.length, diamondSg352.spec.length, 1e-12)
        assertEquals(diamondSg1.spec.depth, diamondSg352.spec.depth, 1e-12)
        assertEquals(1.0, diamondSg1.verifiedCarats, 1e-9)

        // Independent check: Oval corundum (SG 4.00, Carmona 0.00210), 2.00 ct, L:W 1.33, depth 60% of width
        val expectedWidth = Math.cbrt(2.0 / (1.33 * 0.60 * 4.00 * 0.00210))
        val oval = solveWeightDimensionsDetailed(
            EstimatorCut.Oval, WeightUnknown.Overall, 2.0,
            WeightSpec(Double.NaN, Double.NaN, Double.NaN, 4.00, 0.0), 1.33, 0.60
        ) as ReverseWeightResult.Valid
        assertEquals(expectedWidth, oval.spec.width, 1e-10)
        assertEquals(expectedWidth * 1.33, oval.spec.length, 1e-10)
        assertEquals(expectedWidth * 0.60, oval.spec.depth, 1e-10)
        assertEquals(2.0, oval.verifiedCarats, 1e-9)

        // Default proportions produce valid forward-consistent solutions for every calculable cut
        EstimatorCut.entries.filter { it.method != WeightMethod.Unverified }.forEach { cut ->
            val defaults = defaultReverseProportions(cut)
            val sg = if (cut.method == WeightMethod.AppraisalDiamond) 1.0 else 3.52
            val res = solveWeightDimensionsDetailed(
                cut, WeightUnknown.Overall, 1.5,
                WeightSpec(Double.NaN, Double.NaN, Double.NaN, sg, 0.0),
                defaults.ratio, defaults.depthPercent / 100.0
            )
            assertTrue("Default proportions failed for ${cut.name}: $res", res is ReverseWeightResult.Valid)
            assertEquals(1.5, (res as ReverseWeightResult.Valid).verifiedCarats, 1e-9)
        }
    }

    @Test fun allPublishedCutCoefficients() {
        val expected = mapOf(
            EstimatorCut.Round to 2.0, EstimatorCut.Oval to 2.1,
            EstimatorCut.Cushion to 2.35, EstimatorCut.SquareCushion to 2.35, EstimatorCut.ElongatedCushion to 2.35,
            EstimatorCut.Emerald to 2.7, EstimatorCut.Radiant to 2.6, EstimatorCut.Princess to 2.9,
            EstimatorCut.Pear to 2.0, EstimatorCut.Heart to 1.95, EstimatorCut.SquareStep to 2.5,
            EstimatorCut.RectangleStep to 3.0, EstimatorCut.RoundCab to 2.7, EstimatorCut.OvalCab to 2.7
        )
        assertEquals(EstimatorCut.entries.filter { it.method == WeightMethod.Published }.toSet(), expected.keys)
        expected.forEach { (cut, carats) ->
            assertEquals(cut.label, carats, estimate(cut, WeightSpec(10.0, 10.0, 2.5, 4.0, 0.0)).carats, 1e-10)
        }
    }

    @Test fun carmonaBoxAAndSgOnlyRange() {
        val result = estimate(EstimatorCut.OvalCab, WeightSpec(10.02, 7.59, 5.65, 4.0, -10.0, Interval(3.95, 4.05)))
        assertEquals(4.64, result.base, .005)
        assertEquals(4.18, result.carats, .005)
        assertEquals(.83532255048, result.grams, 1e-10)
        assertEquals(result.carats * 3.95 / 4.0, result.range!!.low, 1e-12)
        assertEquals(result.carats * 4.05 / 4.0, result.range.high, 1e-12)
    }

    @Test fun geometricModelsAndInvalidCombinations() {
        val sphere = WeightSpec(10.0,10.0,10.0,3.0,0.0)
        assertEquals(2.5 * PI, estimate(EstimatorCut.Bead,sphere).carats, 1e-10)
        assertEquals(2.5 * PI, estimate(EstimatorCut.Pearl,sphere).carats, 1e-10)
        assertEquals(PI * .6, estimate(EstimatorCut.OvalPearl,WeightSpec(10.0,6.0,4.0,3.0,0.0)).carats, 1e-10)
        assertTrue(estimateWeight(EstimatorCut.Pearl,sphere.copy(width = 9.0)) is WeightResult.Invalid)
        assertTrue(estimateWeight(EstimatorCut.Pearl,sphere.copy(correction = 1.0)) is WeightResult.Invalid)
        assertTrue(estimateWeight(EstimatorCut.OvalPearl,sphere.copy(depth = 11.0)) is WeightResult.Invalid)
        assertTrue(estimateWeight(EstimatorCut.Asscher,sphere) is WeightResult.Invalid)
    }

    @Test fun decimalValidationAndSingleProfileAdjustment() {
        assertEquals(1.64,parseWeightNumber("1,64")!!, 1e-12)
        listOf("", "NaN", "Infinity", "1,000.6", "5e300").forEach { assertNull(parseWeightNumber(it)) }
        val data = mapOf(WeightField.Length to "10", WeightField.Width to "8", WeightField.Depth to "5",
            WeightField.Sg to "4", WeightField.Advanced to "true", WeightField.Correction to "10")
        val normal = weightInput(data,EstimatorCut.Oval,null)
        val profiled = weightInput(data + (WeightField.Bulge to "Extreme") + (WeightField.Girdle to "Thick"),EstimatorCut.Oval,null)
        assertEquals(normal,profiled)
        assertEquals(3.696,(normal as WeightResult.Valid).estimate.carats,1e-12)
        for (value in listOf("0","-1","1001","")) assertTrue(weightInput(
            data + (WeightField.Width to value), EstimatorCut.Oval,null) is WeightResult.Invalid)
        assertTrue(weightInput(data + (WeightField.Width to "11"),EstimatorCut.Oval,null) is WeightResult.Invalid)
        assertTrue(weightInput(data + (WeightField.Correction to "41"),EstimatorCut.Oval,null) is WeightResult.Invalid)
    }

    @Test fun registrySourceIntegrityAndDiamondScope() {
        val rows = registry.useLines { readEstimatorGems(it) }
        assertEquals(138, rows.size)
        assertEquals(43, rows.count { it.sg != null })
        assertTrue(rows.first { it.name == "Cubic Zirconia" }.matches("CZ"))
        assertEquals("Beryl",rows.first { it.name == "Emerald" }.species)
        assertNull(rows.first { it.name == "Glass" }.sg)
        rows.filter { it.sg != null }.forEach { assertTrue(it.source!!.url.startsWith("https://")) }
        assertEquals(setOf(WeightMethod.Published, WeightMethod.AppraisalCabochon, WeightMethod.AppraisalDiamond,
            WeightMethod.Sphere, WeightMethod.Ellipsoid), weightMethodSources.keys)
        val diamond = rows.first { it.name == "Diamond" }
        assertTrue(weightInput(emptyMap(),EstimatorCut.Round,diamond) is WeightResult.Invalid)
    }

    @Test fun historyCodecPreservesNotesAndSkipsMalformedRows() {
        val item = SavedWeight(8,9,mapOf(WeightField.Gem to "Ruby", WeightField.Cut to "Oval",
            WeightField.Notes to "Mounted | teal, pale\n2nd measurement · ✓", WeightField.Correction to "-10"),2.5)
        val encoded = WeightHistoryCodec.encode(listOf(item))
        assertEquals(listOf(item),WeightHistoryCodec.decode("bad record\n$encoded"))
        assertEquals(emptyList<SavedWeight>(),WeightHistoryCodec.decode(""))
    }
}
