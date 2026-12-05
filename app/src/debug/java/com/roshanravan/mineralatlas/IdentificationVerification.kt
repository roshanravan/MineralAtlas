package com.roshanravan.mineralatlas

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** Checks reference and matcher behavior through the installed private APK. */
class IdentificationVerification : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val output = Bundle()
        try {
            val repository = ScienceRepository(targetContext)
            val result = runBlocking {
                val records = requireNotNull(repository.identificationCatalog())
                val atlas = repository.gemPropertyAtlas as AtlasData.Ready
                check(atlas.materials.size == 127)
                check(records.flatMap { it.atlasIds }.toSet() == atlas.materials.map { it.id }.toSet())
                check(records.filter { it.mineral.id > 0 }.map { it.mineral.id }.distinct().size > 4000)
                check(records.map { it.mineral.id }.distinct().size == records.size)
                val observations = JSONObject()
                fun reading(low: Double, high: Double = low, tolerance: Double = 0.0) =
                    Observation.Reading(Interval(low, high), tolerance)
                fun terms(vararg values: String) = Observation.Terms(values.toSet())
                fun verify(label: String, target: String, observed: Map<Diagnostic, Observation>): IdentificationResult {
                    val rank = identify(records, observed, false)
                    val match = requireNotNull(rank.firstOrNull { it.record.mineral.name.equals(target, true) }) { label }
                    check(match.matches + match.partial >= 2) { "$label: ${match.quality}" }
                    observations.put(label, JSONObject().put("target", match.record.mineral.name)
                        .put("rank", rank.indexOf(match) + 1).put("agreement", match.quality)
                        .put("support", match.matches + match.partial).put("conflicts", match.conflicts))
                    return match
                }
                val diamond = verify("Diamond reference", "Diamond", mapOf(
                    Diagnostic.SpecificGravity to reading(3.52, tolerance = 0.03),
                    Diagnostic.Hardness to reading(10.0),
                    Diagnostic.Refraction to terms("single refraction")
                ))
                check(diamond.record.references(Diagnostic.Refraction).any { it.source.contains("Lab Manual") })
                check(diamond.record.references(Diagnostic.SpecificGravity).any { it.source.contains("Gemmo.eu") })
                verify("Corundum reading range", "Corundum", mapOf(
                    Diagnostic.RefractiveIndex to reading(1.762, 1.770, 0.004),
                    Diagnostic.SpecificGravity to reading(4.0, tolerance = 0.05),
                    Diagnostic.Hardness to reading(9.0)
                ))
                verify("Quartz", "Quartz", mapOf(
                    Diagnostic.RefractiveIndex to reading(1.544, 1.553, 0.003),
                    Diagnostic.SpecificGravity to reading(2.65, tolerance = 0.03),
                    Diagnostic.Hardness to reading(7.0)
                ))
                val conflict = mapOf(Diagnostic.Hardness to reading(3.0), Diagnostic.SpecificGravity to reading(3.52))
                check(identify(records, conflict, false).any { it.record.mineral.id == diamond.record.mineral.id && it.conflicts > 0 })
                check(identify(records, conflict, true).none { it.record.mineral.id == diamond.record.mineral.id })
                check(identify(records, mapOf(Diagnostic.SpecificGravity to reading(3.52, tolerance = 0.20)), false)
                    .count { !it.lowEvidence } > 1)
                check(identify(records, emptyMap(), false).isEmpty())
                JSONObject().put("atlasRecords", atlas.materials.size).put("candidateRecords", records.size)
                    .put("legacyCandidates", records.count { it.mineral.id > 0 })
                    .put("representativeCases", observations).put("conflictAndStrictPass", true)
                    .put("ambiguousAndEmptyPass", true)
                    .put("diagnosticCoverage", JSONObject(Diagnostic.entries.associate { property ->
                        property.name to records.count { it.references(property).isNotEmpty() }
                    }))
            }
            output.putString("stream", result.toString(2))
            finish(Activity.RESULT_OK, output)
        } catch (error: Exception) {
            output.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, output)
        }
    }
}
