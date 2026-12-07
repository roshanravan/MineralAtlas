package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object TreatmentsSyntheticsStore {
    private const val ASSET_PATH = "knowledge/treatments_synthetics.json"

    @Volatile
    private var cached: TreatmentsSyntheticsDataset? = null

    fun loadDataset(context: Context): TreatmentsSyntheticsDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(text)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): TreatmentsSyntheticsDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").toList { o ->
            TreatmentSourceRef(
                id = o.optString("id"),
                title = o.optString("title"),
                author = o.optString("author"),
                year = o.optString("year"),
                tier = o.optString("tier"),
            )
        }
        val codes = root.optJSONArray("enhancementCodes").toList { o ->
            EnhancementCodeEntry(
                code = o.optString("code"),
                name = o.optString("name"),
                system = o.optString("system"),
                meaning = o.optString("meaning"),
                commonGems = o.optJSONArray("commonGems").toStringList(),
                stability = o.optString("stability"),
                careWarning = o.optString("careWarning"),
                disclosurePhrase = o.optString("disclosurePhrase"),
            )
        }
        val fillers = root.optJSONArray("emeraldFillers").toList { o ->
            EmeraldFillerEntry(
                id = o.optString("id"),
                name = o.optString("name"),
                category = o.optString("category"),
                refractiveIndex = o.optString("refractiveIndex"),
                flashEffect = o.optString("flashEffect"),
                uvReaction = o.optString("uvReaction"),
                stability = o.optString("stability"),
                reversibility = o.optString("reversibility"),
                marketImpact = o.optString("marketImpact"),
                careGuidance = o.optString("careGuidance"),
            )
        }
        val synthetics = root.optJSONArray("syntheticsAndSimulants").toList { o ->
            SyntheticSimulantEntry(
                id = o.optString("id"),
                name = o.optString("name"),
                category = o.optString("category"),
                imitatedGem = o.optString("imitatedGem"),
                keyDiagnostics = o.optString("keyDiagnostics"),
                diagnosticClueTags = o.optJSONArray("diagnosticClueTags").toStringList(),
                benchTests = o.optString("benchTests"),
                labReferralRequired = o.optString("labReferralRequired"),
            )
        }
        val clues = root.optJSONArray("diagnosticClues").toList { o ->
            DiagnosticClueItem(
                id = o.optString("id"),
                label = o.optString("label"),
                category = o.optString("category"),
            )
        }
        return TreatmentsSyntheticsDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            enhancementCodes = codes,
            emeraldFillers = fillers,
            syntheticsAndSimulants = synthetics,
            diagnosticClues = clues,
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> mapper(getJSONObject(i)) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { i -> optString(i) }.filter { it.isNotBlank() }
    }
}
