package com.roshanravan.mineralatlas

import java.util.Locale
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs

internal fun positive(value: Double) = value.isFinite() && value > 0
internal fun scientificNumber(raw: String): Double? =
    raw.trim().toDoubleOrNull()?.takeIf(Double::isFinite)

internal fun hydrostaticGravity(air: Double, immersed: Double, liquid: Double): Double? {
    if (!positive(air) || !positive(immersed) || immersed >= air || !positive(liquid)) return null
    return (liquid / (1 - immersed / air)).takeIf(::positive)
}

internal fun birefringence(low: Double, high: Double): Double? =
    if (low in 1.0..5.0 && high in low..5.0) abs(high - low) else null

internal data class GravityReference(val mineral: String, val range: Interval, val source: String) {
    val representative get() = (range.low + range.high) / 2
}

internal val gravityReferences = listOf(
    GravityReference("Diamond", Interval(3.52, 3.52), "GIA laboratory reference"),
    GravityReference("Corundum", Interval(4.00, 4.03), "GIA measured Winza ruby and sapphire samples")
)

internal fun gravityMatches(gravity: Double, tolerance: Double): List<GravityReference> =
    if (!positive(gravity) || !tolerance.isFinite() || tolerance < 0) emptyList()
    else gravityReferences.filter { it.range.intersects(Interval(gravity, gravity).expanded(tolerance)) }

internal data class ScientificUnit(val label: String, val scale: Double, val zero: Double = 0.0,
    val grams: BigDecimal? = null)

private fun massUnit(label: String, grams: String): ScientificUnit {
    val exact = grams.toBigDecimal()
    return ScientificUnit(label, exact.movePointLeft(3).toDouble(), grams = exact)
}

internal enum class UnitFamily(val label: String, val units: List<ScientificUnit>) {
    Mass("Mass", listOf(massUnit("ct", "0.2"), massUnit("g", "1"),
        massUnit("mg", "0.001"), massUnit("µg", "0.000001"), massUnit("gr", "0.06479891"),
        massUnit("oz t", "31.1034768"), massUnit("dwt", "1.55517384"), massUnit("kg", "1000"),
        massUnit("point", "0.002"), massUnit("oz av", "28.349523125"),
        massUnit("lb av", "453.59237"), massUnit("lb t", "373.2417216"))),
    Length("Length", listOf(ScientificUnit("mm", .001), ScientificUnit("cm", .01), ScientificUnit("m", 1.0),
        ScientificUnit("in", .0254), ScientificUnit("µm", 1e-6), ScientificUnit("nm", 1e-9), ScientificUnit("Å", 1e-10))),
    Density("Density", listOf(ScientificUnit("g/cm³", 1000.0), ScientificUnit("kg/m³", 1.0))),
    Temperature("Temperature", listOf(ScientificUnit("°C", 1.0, -273.15),
        ScientificUnit("°F", 5.0 / 9.0, -459.67), ScientificUnit("K", 1.0)))
}

internal fun convertUnit(value: Double, from: ScientificUnit, to: ScientificUnit, family: UnitFamily): Double? {
    if (from !in family.units || to !in family.units || !value.isFinite() || value < from.zero) return null
    if (from == to) return value
    if (from.grams != null && to.grams != null) {
        return value.toBigDecimal().multiply(from.grams).divide(to.grams, MathContext.DECIMAL128)
            .toDouble().takeIf(Double::isFinite)
    }
    return (((value - from.zero) * from.scale) / to.scale + to.zero).takeIf(Double::isFinite)
}

internal fun decimal(value: Double, digits: Int = 6): String =
    if (value != 0.0 && (abs(value) < 0.000001 || abs(value) >= 1e10))
        String.format(Locale.ROOT, "%.6g", value)
    else String.format(Locale.ROOT, "%.${digits}f", value).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }
