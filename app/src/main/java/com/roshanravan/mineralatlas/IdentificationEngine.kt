package com.roshanravan.mineralatlas

internal enum class Diagnostic(
    val label: String, val weight: Int, val quick: Boolean = false,
    val limits: ClosedFloatingPointRange<Double>? = null, val defaultTolerance: Double = 0.0
) {
    Color("Color", 1, true),
    Hardness("Mohs hardness", 4, true, 1.0..10.0, 0.25),
    Luster("Luster", 2, true),
    Transparency("Transparency", 2, true),
    Streak("Streak", 2, true),
    CrystalSystem("Crystal system", 4, true),
    Cleavage("Cleavage quality", 2),
    Tenacity("Tenacity", 2),
    Habit("Crystal habit", 2),
    RefractiveIndex("Refractive index (unitless)", 5, false, 1.0..5.0, 0.005),
    OpticalCharacter("Optical character", 4),
    OpticSign("Optic sign", 3)
}

internal data class Interval(val low: Double, val high: Double) {
    fun intersects(other: Interval): Boolean = low <= other.high + 1e-9 && high + 1e-9 >= other.low
    fun display(): String = if (low == high) low.toString() else "$low–$high"
}

internal sealed interface Observation {
    fun display(): String
    data class Terms(val values: Set<String>) : Observation {
        override fun display() = values.sorted().joinToString(", ")
    }
    data class Reading(val range: Interval, val tolerance: Double) : Observation {
        override fun display() = range.display()
    }
}

internal fun parseReading(property: Diagnostic, lowText: String, highText: String, toleranceText: String): Observation.Reading? {
    val limits = property.limits ?: return null
    val low = lowText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in limits } ?: return null
    val high = if (highText.isBlank()) low else
        highText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in limits && it >= low } ?: return null
    val tolerance = if (toleranceText.isBlank()) property.defaultTolerance else
        toleranceText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..(limits.endInclusive - limits.start) }
            ?: return null
    return Observation.Reading(Interval(low, high), tolerance)
}

internal data class RecordedProperty(
    val display: String, val source: String, val terms: Set<String> = emptySet(), val ranges: List<Interval> = emptyList()
)

internal data class IdentificationRecord(val mineral: MineralSummary, val fields: Map<Diagnostic, RecordedProperty>)

internal enum class MatchStatus(val label: String) {
    Exact("Match"), Partial("Partial match"), Conflict("Conflict"), Missing("Unavailable")
}

internal data class PropertyMatch(
    val property: Diagnostic, val observation: Observation, val recorded: RecordedProperty?, val status: MatchStatus
)

internal data class IdentificationResult(val record: IdentificationRecord, val evidence: List<PropertyMatch>) {
    val matches = evidence.count { it.status == MatchStatus.Exact }
    val partial = evidence.count { it.status == MatchStatus.Partial }
    val conflicts = evidence.count { it.status == MatchStatus.Conflict }
    val unavailable = evidence.count { it.status == MatchStatus.Missing }
    val score = evidence.sumOf {
        it.property.weight * when (it.status) {
            MatchStatus.Exact -> 2
            MatchStatus.Partial -> 1
            MatchStatus.Conflict -> -2
            MatchStatus.Missing -> 0
        }
    }
    val quality = when {
        unavailable == evidence.size -> "No comparable data"
        conflicts > 0 -> "Mixed evidence"
        partial > 0 || unavailable > 0 -> "Partial agreement"
        else -> "Agreement on all selected properties"
    }
}

internal fun identify(
    records: List<IdentificationRecord>, observations: Map<Diagnostic, Observation>, strict: Boolean
): List<IdentificationResult> {
    if (observations.isEmpty()) return emptyList()
    return records.mapNotNull { record ->
        val evidence = observations.entries.sortedBy { it.key.ordinal }.map { (property, observation) ->
            val recorded = record.fields[property]
            val status = if (recorded == null) MatchStatus.Missing else when (observation) {
                is Observation.Terms -> when {
                    recorded.terms.containsAll(observation.values) -> MatchStatus.Exact
                    recorded.terms.any { it in observation.values } -> MatchStatus.Partial
                    else -> MatchStatus.Conflict
                }
                is Observation.Reading -> when {
                    recorded.ranges.any { observation.range.low >= it.low - 1e-9 &&
                        observation.range.high <= it.high + 1e-9 } -> MatchStatus.Exact
                    recorded.ranges.any { it.intersects(Interval(
                        observation.range.low - observation.tolerance, observation.range.high + observation.tolerance
                    )) } -> MatchStatus.Partial
                    else -> MatchStatus.Conflict
                }
            }
            PropertyMatch(property, observation, recorded, status)
        }
        val candidate = IdentificationResult(record, evidence)
        if (candidate.conflicts > 0 && (strict || candidate.matches + candidate.partial == 0)) null else candidate
    }.sortedWith(compareBy<IdentificationResult> { it.matches + it.partial == 0 }
        .thenByDescending { it.score }.thenBy { it.conflicts }.thenByDescending { it.matches }
        .thenBy { normalizeQuery(it.record.mineral.name) }.thenBy { it.record.mineral.id })
}

internal data class DiagnosticDifference(val property: Diagnostic, val first: String, val second: String)

internal fun suggestedChecks(results: List<IdentificationResult>, used: Set<Diagnostic>): List<DiagnosticDifference> {
    val leading = results.filter { it.matches + it.partial > 0 }.take(2)
    if (leading.size != 2) return emptyList()
    return Diagnostic.entries.sortedByDescending { it.weight }.mapNotNull { property ->
        if (property in used) return@mapNotNull null
        val first = leading[0].record.fields[property] ?: return@mapNotNull null
        val second = leading[1].record.fields[property] ?: return@mapNotNull null
        val distinct = if (property.limits != null) first.ranges.none { a ->
            second.ranges.any { b -> a.intersects(Interval(b.low - property.defaultTolerance, b.high + property.defaultTolerance)) }
        } else first.terms.intersect(second.terms).isEmpty()
        if (distinct) DiagnosticDifference(property, "${leading[0].record.mineral.name} · ${first.display}",
            "${leading[1].record.mineral.name} · ${second.display}") else null
    }.take(3)
}
