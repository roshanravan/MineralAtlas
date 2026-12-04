package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class ToolkitTest {
    private fun parsed(input: String) = parseFormula(input) as FormulaResult.Parsed

    @Test fun hydrostaticValidationAndLookup() {
        assertEquals(4.0, hydrostaticGravity(8.0, 6.0, 1.0)!!, 1e-12)
        assertEquals(3.2, hydrostaticGravity(8.0, 6.0, .8)!!, 1e-12)
        assertNull(hydrostaticGravity(6.0, 6.0, 1.0))
        assertNull(hydrostaticGravity(6.0, 7.0, 1.0))
        assertNull(hydrostaticGravity(6.0, 0.0, 1.0))
        assertNull(hydrostaticGravity(8.0, 6.0, Double.NaN))
        assertEquals(listOf("Corundum"), gravityMatches(3.98, .02).map { it.mineral })
        assertTrue(gravityMatches(4.0, -.1).isEmpty())
        assertTrue(gravityMatches(12.0, .02).isEmpty())
    }

    @Test fun birefringenceAndWeightBoundaryChecks() {
        assertEquals(.009, birefringence(1.760, 1.769)!!, 1e-12)
        assertEquals(0.0, birefringence(1.5, 1.5)!!, 0.0)
        assertNull(birefringence(1.6, 1.5))
        assertNull(birefringence(.5, 1.5))
        assertEquals(4.1766127524, (estimateWeight(EstimatorCut.OvalCab, WeightSpec(10.02, 7.59, 5.65, 4.0, -10.0)) as WeightResult.Valid).estimate.carats, 1e-8)
        assertTrue(estimateWeight(EstimatorCut.Round, WeightSpec(3.0, 3.0, 0.0, 4.0, 0.0)) is WeightResult.Invalid)
        assertTrue(estimateWeight(EstimatorCut.Asscher, WeightSpec(3.0, 3.0, 2.0, 4.0, 0.0)) is WeightResult.Invalid)
        assertTrue(estimateWeight(EstimatorCut.Round, WeightSpec(3.0, 3.0, 2.0, 4.0, 41.0)) is WeightResult.Invalid)
        assertNull(scientificNumber(""))
        assertNull(scientificNumber("Infinity"))
    }

    @Test fun unitConversionsIncludingAbsoluteZero() {
        fun check(kind: UnitFamily, input: Double, from: String, to: String, expected: Double) {
            val a = kind.units.first { it.label == from }
            val b = kind.units.first { it.label == to }
            assertEquals(expected, convertUnit(input, a, b, kind)!!, 1e-10)
            assertEquals(input, convertUnit(expected, b, a, kind)!!, 1e-10)
        }
        check(UnitFamily.Mass, 1.0, "oz t", "g", 31.1034768)
        check(UnitFamily.Mass, 1.0, "ct", "mg", 200.0)
        check(UnitFamily.Length, 1.0, "in", "mm", 25.4)
        check(UnitFamily.Length, 1.0, "Å", "nm", .1)
        check(UnitFamily.Density, 2.3, "g/cm³", "kg/m³", 2300.0)
        check(UnitFamily.Temperature, -40.0, "°C", "°F", -40.0)
        check(UnitFamily.Temperature, 0.0, "K", "°C", -273.15)
        val units = UnitFamily.Temperature.units
        assertNull(convertUnit(-274.0, units[0], units[2], UnitFamily.Temperature))
    }

    @Test fun formulasKeepExactElementBoundariesAndRejectAmbiguity() {
        assertEquals(mapOf("Cu" to 1.0, "S" to 1.0, "O" to 9.0, "H" to 10.0), parsed("CuSO₄·5H₂O").atoms)
        assertEquals(mapOf("Ca" to 5.0, "P" to 3.0, "O" to 12.0, "F" to 1.0), parsed("Ca₅(PO₄)₃F").atoms)
        assertEquals(mapOf("Mg" to 1.0, "Si" to 2.0, "O" to 6.0), parsed("[Mg0.5(SiO3)]2").atoms)
        assertEquals(setOf("Ca", "Cl", "Cu", "O"), parsed("CaCl2·CuO").atoms.keys)
        assertFalse("C" in parsed("CaCl2·CuO").atoms)
        for (ambiguous in listOf("", "Fe1-xS", "(Pb,Ca)3Sb2O8", "REEPO4", "Ca[OH)2", "CuSO4.5H2O", "SiO0", "Na·")) {
            assertTrue(ambiguous, parseFormula(ambiguous) is FormulaResult.Invalid)
        }
    }

    @Test fun molarMassAndMissingStandardWeight() {
        val elements = readElements(sequenceOf(
            "8\tO\tOxygen\t15.999\tNonmetal\t[He]2s2 2p4\t-2",
            "14\tSi\tSilicon\t28.085\tMetalloid\t[Ne]3s2 3p2\t+4",
            "43\tTc\tTechnetium\t96.90636\tTransition metal\t[Kr]\t+7"
        ))
        val quartz = molarMass(parsed("SiO2"), elements)!!
        assertEquals(60.083, quartz.total, 1e-9)
        assertEquals(100.0, quartz.composition.sumOf { it.mass / quartz.total * 100 }, 1e-8)
        assertNull(molarMass(parsed("TcO2"), elements))
        assertEquals(14, elements[1].group)
        assertEquals(3, elements[1].period)
    }

    @Test fun comparisonPreservesConflictingUnverifiedAndMissingData() {
        fun mineral(name: String, vararg data: ScientificField) = MineralProfile(
            MineralSummary(1, name, null, null), emptyList(),
            listOf(ScientificSection("Fixture", data.toList())), emptyList(), emptyList()
        )
        val rows = compareProfiles(listOf(mineral("Corundum", ScientificField("Color", "Red"),
            ScientificField("Color", "Blue")), mineral("Fixture", ScientificField("Color", "Green"),
            ScientificField("Density (source units unverified)", "3.2"))))
        assertTrue(rows.first { it.label == "Color" }.differs)
        assertEquals(ComparisonStatus.Conflict, rows.first { it.label == "Color" }.cells[0].status)
        assertEquals(listOf(ComparisonStatus.Missing, ComparisonStatus.Unverified),
            rows.first { it.label.startsWith("Density") }.cells.map { it.status })
        assertEquals(ComparisonStatus.Verified, rows.first { it.label == "Crystal system" }.cells[0].status)
    }

    @Test fun opticalLookupSharesStrictAndFlexibleRankingForEmerald() {
        // Synthetic comparison fixtures around typical gemological readings.
        fun point(x: Double) = RecordedProperty(x.toString(), "Fixture", ranges = listOf(Interval(x, x)))
        fun term(value: String) = RecordedProperty(value, "Fixture", setOf(value))
        val beryl = IdentificationRecord(MineralSummary(1, "Beryl", null, null), mapOf(
            Diagnostic.RefractiveIndex to point(1.58),
            Diagnostic.OpticalCharacter to term("uniaxial"),
            Diagnostic.OpticSign to term("negative"),
            Diagnostic.Color to term("green")))
        val contradiction = beryl.copy(mineral = MineralSummary(2, "Other measured specimen", null, null),
            fields = beryl.fields + (Diagnostic.OpticSign to term("positive")))
        val incomplete = beryl.copy(mineral = MineralSummary(3, "Color-only specimen", null, null),
            fields = mapOf(Diagnostic.Color to term("green")))
        val observations = mapOf(
            Diagnostic.RefractiveIndex to parseReading(Diagnostic.RefractiveIndex, "1.58", "", ".005")!!,
            Diagnostic.OpticalCharacter to Observation.Terms(setOf("uniaxial")),
            Diagnostic.OpticSign to Observation.Terms(setOf("negative")),
            Diagnostic.Color to Observation.Terms(setOf("green")))
        for (strict in listOf(false, true)) {
            val result = identify(listOf(incomplete, contradiction, beryl), observations, strict)
            assertEquals("Beryl", result.first().record.mineral.name)
            assertEquals(Agreement.Strong, result.first().agreement)
            assertTrue(result.last().lowEvidence)
            assertEquals(!strict, result.any { it.agreement == Agreement.Mixed })
        }
    }

}
