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
    RefractiveIndex("Refractive index (unitless)", 6, false, 1.0..5.0, 0.005),
    Birefringence("Birefringence (unitless)", 6, false, 0.0..4.0, 0.001),
    OpticalCharacter("Optical character", 4),
    OpticSign("Optic sign", 3),
    SpecificGravity("Specific gravity (unitless)", 5, limits = 0.1..30.0, defaultTolerance = 0.05),
    Refraction("Refraction behavior", 4),
    Pleochroism("Pleochroism", 3),
    Dispersion("Dispersion (unitless)", 3, limits = 0.0..1.0, defaultTolerance = 0.003),
    Absorption("Absorption spectrum", 4),
    Fluorescence("UV fluorescence", 3),
    Magnification("Magnification", 3),
    Doubling("Facet doubling", 3)
}

internal data class Interval(val low: Double, val high: Double) {
    fun intersects(other: Interval): Boolean = low <= other.high + 1e-9 && high + 1e-9 >= other.low
    fun contains(other: Interval): Boolean = low <= other.low + 1e-9 && high + 1e-9 >= other.high
    fun expanded(tolerance: Double) = Interval(low - tolerance, high + tolerance)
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
    val display: String, val source: String, val terms: Set<String> = emptySet(),
    val ranges: List<Interval> = emptyList(), val canContradict: Boolean = true
)

internal data class IdentificationRecord(
    val mineral: MineralSummary, val fields: Map<Diagnostic, RecordedProperty>,
    val additional: Map<Diagnostic, List<RecordedProperty>> = emptyMap(),
    val profileId: Long? = mineral.id.takeIf { it > 0 },
    val species: String? = null,
    val atlasIds: Set<String> = emptySet(),
    val gemReference: Boolean = false,
    val requiredGemHue: Set<String> = emptySet()
) {
    fun references(property: Diagnostic) = listOfNotNull(fields[property]) + additional[property].orEmpty()
}

internal enum class MatchStatus(val label: String) {
    Exact("Match"), Partial("Partial match"), Conflict("Conflict"), Missing("Unavailable")
}

internal data class PropertyMatch(
    val property: Diagnostic, val observation: Observation, val recorded: RecordedProperty?, val status: MatchStatus,
    val references: List<Pair<RecordedProperty, MatchStatus>> = emptyList()
)

internal enum class Agreement(val label: String) {
    Strong("Strong agreement"), Good("Good agreement"), Partial("Partial agreement"),
    Mixed("Mixed evidence"), Insufficient("Insufficient evidence"), Incompatible("Incompatible")
}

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
    val comparable = evidence.size - unavailable
    private val totalWeight = evidence.sumOf { it.property.weight }
    private val availableWeight = evidence.filter { it.status != MatchStatus.Missing }.sumOf { it.property.weight }
    private val supportedWeight = evidence.sumOf {
        when (it.status) {
            MatchStatus.Exact -> 2 * it.property.weight
            MatchStatus.Partial -> it.property.weight
            else -> 0
        }
    }
    val agreement = when {
        conflicts > 0 && matches + partial == 0 -> Agreement.Incompatible
        conflicts > 0 -> Agreement.Mixed
        matches + partial == 0 || (evidence.size > 2 && matches + partial == 1) ||
            supportedWeight * 5 < totalWeight * 3 -> Agreement.Insufficient
        comparable >= 3 && matches >= 2 && availableWeight * 5 >= totalWeight * 4 &&
            supportedWeight * 5 >= totalWeight * 8 -> Agreement.Strong
        comparable >= 2 && availableWeight * 3 >= totalWeight * 2 &&
            supportedWeight * 5 >= totalWeight * 6 -> Agreement.Good
        else -> Agreement.Partial
    }
    val diagnosticSupport = evidence.count { it.property in varietyDiagnostics &&
        (it.status == MatchStatus.Exact || it.status == MatchStatus.Partial) }
    val lowEvidence = agreement == Agreement.Insufficient ||
        (agreement == Agreement.Mixed && (matches + partial < 2 || score <= 0))
    val quality = agreement.label
}

private val varietyDiagnostics = setOf(Diagnostic.RefractiveIndex, Diagnostic.Birefringence,
    Diagnostic.SpecificGravity, Diagnostic.OpticalCharacter, Diagnostic.Refraction, Diagnostic.Absorption, Diagnostic.OpticSign)

internal fun identify(
    records: List<IdentificationRecord>, observations: Map<Diagnostic, Observation>, strict: Boolean, mode: IdentifyMode = IdentifyMode.Quick
): List<IdentificationResult> {
    if (observations.isEmpty()) return emptyList()
    return records.mapNotNull { record ->
        val evidence = observations.entries.sortedBy { it.key.ordinal }.map { (property, observation) ->
            val references = record.references(property).map { recorded ->
                val comparison = when (observation) {
                is Observation.Terms -> when {
                    observation.values.isEmpty() || recorded.terms.isEmpty() -> MatchStatus.Missing
                    recorded.terms.containsAll(observation.values) -> MatchStatus.Exact
                    recorded.terms.any { it in observation.values } -> MatchStatus.Partial
                    else -> MatchStatus.Conflict
                }
                is Observation.Reading -> when {
                    recorded.ranges.isEmpty() -> MatchStatus.Missing
                    observation.range.low == observation.range.high &&
                        recorded.ranges.any { it.intersects(observation.range.expanded(observation.tolerance)) } -> MatchStatus.Exact
                    recorded.ranges.any { it.contains(observation.range) } -> MatchStatus.Exact
                    recorded.ranges.any { it.intersects(observation.range.expanded(observation.tolerance)) } -> MatchStatus.Partial
                    else -> MatchStatus.Conflict
                }
                }
                recorded to if (comparison == MatchStatus.Conflict && !recorded.canContradict) MatchStatus.Missing else comparison
            }
            val support = references.firstOrNull { it.second == MatchStatus.Exact }
                ?: references.firstOrNull { it.second == MatchStatus.Partial }
            val conflicts = references.firstOrNull { it.second == MatchStatus.Conflict }
            val status = when {
                support != null && conflicts != null -> MatchStatus.Partial
                support != null -> support.second
                conflicts != null -> MatchStatus.Conflict
                else -> MatchStatus.Missing
            }
            PropertyMatch(property, observation, (support ?: conflicts ?: references.firstOrNull())?.first, status, references)
        }
        val candidate = IdentificationResult(record, evidence)
        val selectedHue = (observations[Diagnostic.Color] as? Observation.Terms)?.values.orEmpty()
        val conditionMet = record.requiredGemHue.isEmpty() || (selectedHue.isNotEmpty() &&
            selectedHue.all { it in record.requiredGemHue } && candidate.diagnosticSupport >= 2 && candidate.conflicts == 0)
        if ((strict && candidate.conflicts > 0) ||
            (candidate.agreement == Agreement.Incompatible && mode != IdentifyMode.Gemology) ||
            (mode == IdentifyMode.Gemology && !conditionMet)) null else candidate
    }.sortedWith(compareBy<IdentificationResult> { it.lowEvidence }.thenBy { it.agreement.ordinal }
        .thenByDescending { it.score }.thenBy { it.conflicts }.thenByDescending { it.comparable }.thenByDescending { it.matches }
        .thenByDescending { mode == IdentifyMode.Gemology && it.record.gemReference }
        .thenBy { normalizeQuery(it.record.mineral.name) }.thenBy { it.record.mineral.id })
}

internal data class DiagnosticDifference(val property: Diagnostic, val first: String, val second: String)

internal fun suggestedChecks(results: List<IdentificationResult>, used: Set<Diagnostic>): List<DiagnosticDifference> {
    val leading = results.filterNot { it.lowEvidence }.take(2)
    if (leading.size != 2) return emptyList()
    return listOf(Diagnostic.RefractiveIndex, Diagnostic.Birefringence, Diagnostic.OpticalCharacter,
        Diagnostic.OpticSign, Diagnostic.SpecificGravity, Diagnostic.Refraction, Diagnostic.CrystalSystem, Diagnostic.Transparency, Diagnostic.Habit,
        Diagnostic.Luster, Diagnostic.Color).mapNotNull { property ->
        if (property in used) return@mapNotNull null
        val first = leading[0].record.references(property).singleOrNull() ?: return@mapNotNull null
        val second = leading[1].record.references(property).singleOrNull() ?: return@mapNotNull null
        if (!first.canContradict || !second.canContradict) return@mapNotNull null
        val distinct = if (property.limits != null) first.ranges.none { a ->
            second.ranges.any { b -> a.expanded(property.defaultTolerance).intersects(b.expanded(property.defaultTolerance)) }
        } else first.terms.intersect(second.terms).isEmpty()
        if (distinct) DiagnosticDifference(property, "${leading[0].record.mineral.name} · ${first.display}",
            "${leading[1].record.mineral.name} · ${second.display}") else null
    }.take(3)
}
