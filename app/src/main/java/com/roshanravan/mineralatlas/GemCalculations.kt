package com.roshanravan.mineralatlas

import java.util.Locale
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

internal data class ScientificUnit(val label: String, val scale: Double, val zero: Double = 0.0)
internal enum class UnitFamily(val label: String, val units: List<ScientificUnit>) {
    Mass("Mass", listOf(ScientificUnit("ct", .0002), ScientificUnit("g", .001),
        ScientificUnit("mg", .000001), ScientificUnit("µg", .000000001), ScientificUnit("gr", .00006479891),
        ScientificUnit("oz t", .0311034768), ScientificUnit("dwt", .00155517384), ScientificUnit("kg", 1.0))),
    Length("Length", listOf(ScientificUnit("mm", .001), ScientificUnit("cm", .01), ScientificUnit("m", 1.0),
        ScientificUnit("in", .0254), ScientificUnit("µm", 1e-6), ScientificUnit("nm", 1e-9), ScientificUnit("Å", 1e-10))),
    Density("Density", listOf(ScientificUnit("g/cm³", 1000.0), ScientificUnit("kg/m³", 1.0))),
    Temperature("Temperature", listOf(ScientificUnit("°C", 1.0, -273.15),
        ScientificUnit("°F", 5.0 / 9.0, -459.67), ScientificUnit("K", 1.0)))
}

internal fun convertUnit(value: Double, from: ScientificUnit, to: ScientificUnit, family: UnitFamily): Double? {
    if (from !in family.units || to !in family.units || !value.isFinite() || value < from.zero) return null
    if (from == to) return value
    return (((value - from.zero) * from.scale) / to.scale + to.zero).takeIf(Double::isFinite)
}

internal fun decimal(value: Double, digits: Int = 6): String =
    if (value != 0.0 && (abs(value) < 0.000001 || abs(value) >= 1e10))
        String.format(Locale.ROOT, "%.6g", value)
    else String.format(Locale.ROOT, "%.${digits}f", value).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }
