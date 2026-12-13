package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class GemologyTest {
    @Test fun exactMassFactorsExtendExistingConverter() {
        val family = UnitFamily.Mass
        val units = family.units.associateBy { it.label }
        val gram = units.getValue("g")
        val grams = mapOf("ct" to .2, "mg" to .001, "kg" to 1000.0, "gr" to .06479891, "dwt" to 1.55517384,
            "oz t" to 31.1034768, "point" to .002, "oz av" to 28.349523125, "lb av" to 453.59237,
            "lb t" to 373.2417216, "µg" to .000001)
        for ((name, expected) in grams) {
            val unit = units.getValue(name)
            assertEquals(expected, convertUnit(1.0, unit, gram, family)!!, 1e-12)
            assertEquals(1.0, convertUnit(expected, gram, unit, family)!!, 1e-12)
        }
        assertEquals(100.0, convertUnit(1.0, units.getValue("ct"), units.getValue("point"), family)!!, 0.0)
        assertNull(convertUnit(Double.POSITIVE_INFINITY, gram, units.getValue("lb av"), family))
    }

    @Test fun roundBrilliantSectionSeparatesCrownPavilionAndGirdle() {
        val model = BrilliantGeometry(60f, 45f, 45f, 3f)
        assertEquals(20.0, model.crownHeight, 1e-12)
        assertEquals(50.0, model.pavilionDepth, 1e-12)
        assertEquals(73.0, model.totalDepth, 1e-12)
        assertEquals(2.0, model.copy(girdle = 5f).totalDepth - model.totalDepth, 1e-12)
    }

    @Test fun teachingTransmissionHasExpectedPeakAndSymmetry() {
        assertEquals(1f, teachingTransmission(480f, 550f, 0f), 0f)
        assertEquals(.1f, teachingTransmission(550f, 550f, 1f), 1e-6f)
        assertEquals(teachingTransmission(526f,550f,1f), teachingTransmission(574f,550f,1f), 1e-6f)
        assertTrue(teachingTransmission(700f,550f,1f) > teachingTransmission(550f,550f,1f))
    }
}
