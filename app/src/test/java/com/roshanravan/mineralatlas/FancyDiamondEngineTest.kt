package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FancyDiamondEngineTest {
    private val publicDataset = FancyDiamondEngine.buildPublicCoreDataset()

    @Test fun publicCoreProvidesExact27GiaHuesAnd5SpecialCategories() {
        assertFalse(publicDataset.isPrivateDatabase)
        assertEquals(27, publicDataset.circleHues.size)
        assertEquals(5, publicDataset.specialHues.size)
        assertEquals("Red", publicDataset.circleHues.first().name)
        assertEquals("Yellow", publicDataset.circleHues[8].name)
        assertEquals("Green", publicDataset.circleHues[13].name)
        assertEquals("Blue", publicDataset.circleHues[18].name)
        assertEquals("Purplish Red", publicDataset.circleHues.last().name)
        assertEquals(listOf("Pink", "Brown", "Gray", "White", "Black"), publicDataset.specialHues.map { it.name })
        // Standard edition public core must omit private research studies & historic profiles
        assertTrue(publicDataset.studies.isEmpty())
        assertTrue(publicDataset.notableDiamonds.isEmpty())
    }

    @Test fun hueSpecificGradeRulesEnforceGiaBoundaries() {
        assertEquals(listOf("Fancy"), FancyDiamondEngine.validGradesForHue(publicDataset, "Red"))
        assertEquals(listOf("Fancy"), FancyDiamondEngine.validGradesForHue(publicDataset, "White"))
        assertEquals(listOf("Fancy"), FancyDiamondEngine.validGradesForHue(publicDataset, "Black"))

        val yellowGrades = FancyDiamondEngine.validGradesForHue(publicDataset, "Yellow")
        assertEquals(6, yellowGrades.size)
        assertEquals("Fancy Light", yellowGrades.first())
        assertFalse(yellowGrades.contains("Faint"))

        val blueGrades = FancyDiamondEngine.validGradesForHue(publicDataset, "Blue")
        assertEquals(9, blueGrades.size)
        assertEquals("Faint", blueGrades.first())
        assertEquals("Fancy Dark", blueGrades.last())
    }

    @Test fun giaBuilderComposesDominantFinalHueMountedRangesAndUnknownStates() {
        val hope = FancyDiamondEngine.buildGiaColorDescription(
            dataset = publicDataset,
            grade = "Fancy Deep",
            optionalModifier = "Grayish",
            hueName = "Blue",
            distribution = "Even",
        )
        assertEquals("Fancy Deep grayish blue", hope.formattedDescription)
        assertEquals("Blue", hope.dominantHue)
        assertEquals(listOf("Grayish"), hope.modifyingComponents)
        assertTrue(hope.isValidForHue)

        val invalidYellow = FancyDiamondEngine.buildGiaColorDescription(
            dataset = publicDataset,
            grade = "Faint",
            optionalModifier = null,
            hueName = "Yellow",
        )
        assertFalse(invalidYellow.isValidForHue)
        assertTrue(invalidYellow.guidanceNotes.any { it.contains("D–Z") || it.contains("Fancy Light") })

        val mounted = FancyDiamondEngine.buildGiaColorDescription(
            dataset = publicDataset,
            grade = "Fancy Light",
            optionalModifier = null,
            hueName = "Yellow",
            isMountedRange = true,
            upperRangeGrade = "Fancy",
        )
        assertEquals("Fancy Light to Fancy yellow", mounted.formattedDescription)

        val unknown = FancyDiamondEngine.buildGiaColorDescription(
            dataset = publicDataset,
            grade = UNKNOWN_STATE,
            optionalModifier = UNKNOWN_STATE,
            hueName = "Pink",
            distribution = UNKNOWN_STATE,
        )
        assertTrue(unknown.isValidForHue)
        assertEquals("[Grade not examined] pink", unknown.formattedDescription)
        assertEquals(UNKNOWN_STATE, unknown.colorDistribution)
    }

    @Test fun interpreterStrictlySeparatesGiaFromGemewizardShorthand() {
        val giaParsed = FancyDiamondEngine.interpretColorDescription(
            publicDataset,
            "Fancy Dark grayish yellowish green",
            NomenclatureSystem.GiaDiamond,
        )
        assertEquals("Fancy Dark", giaParsed.recognizedGrade)
        assertEquals("Green", giaParsed.dominantHue)
        assertTrue(giaParsed.modifiers.contains("Grayish"))
        assertTrue(giaParsed.modifiers.contains("Yellowish"))

        // Entering Gemewizard shorthand inside GIA mode must trigger an explicit separation warning
        val crossMode = FancyDiamondEngine.interpretColorDescription(
            publicDataset,
            "Fancy slpP",
            NomenclatureSystem.GiaDiamond,
        )
        assertTrue(crossMode.warnings.any { it.contains("Gemewizard shorthand") })

        // Decoding in Gemewizard mode decodes slpP, stpR, and GY/YG cleanly while preserving separation warning
        val gwSlpp = FancyDiamondEngine.interpretColorDescription(
            publicDataset,
            "Fancy slpP",
            NomenclatureSystem.GemewizardShorthand,
        )
        assertEquals("Fancy", gwSlpp.recognizedGrade)
        assertEquals("Pink", gwSlpp.dominantHue)
        assertTrue(gwSlpp.interpretationSummary.contains("slightly purplish Pink"))
        assertNotNull(gwSlpp.giaEquivalenceNote)
        assertTrue(gwSlpp.warnings.any { it.contains("separate from official GIA") })

        val gwEqual = FancyDiamondEngine.interpretColorDescription(
            publicDataset,
            "Fancy light GY/YG",
            NomenclatureSystem.GemewizardShorthand,
        )
        assertEquals("Fancy Light", gwEqual.recognizedGrade)
        assertTrue(gwEqual.dominantHue.orEmpty().contains("Equal"))
        assertTrue(gwEqual.giaEquivalenceNote.orEmpty().contains("final hue is always dominant"))
    }

    @Test fun sideBySideComparisonComputesHueSeparationAndYellowBlueAsymmetry() {
        val yellow = ColorComparisonSpecimen("Yellow", "Fancy", null, "Yellow", "Type IaAB")
        val blue = ColorComparisonSpecimen("Blue", "Fancy", null, "Blue", "Type IIb")
        val cmp = FancyDiamondEngine.compareFancyColors(publicDataset, yellow, blue)

        // Yellow (#9) to Blue (#19) is 10 steps on 27-hue circle
        assertEquals(10, cmp.hueStepDistance)
        assertEquals(0, cmp.gradeRankDelta)
        assertFalse(cmp.sameWarmthFamily)
        assertTrue(cmp.keyDifferences.any { it.contains("1/3") })
        assertTrue(cmp.keyDifferences.any { it.contains("Asymmetrical grade spaces") })
    }
}
