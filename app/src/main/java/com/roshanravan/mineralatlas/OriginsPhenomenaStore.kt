package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object OriginsPhenomenaStore {
    private const val ASSET_PATH = "knowledge/origins_phenomena.json"

    @Volatile
    private var cached: OriginsPhenomenaDataset? = null

    fun loadDataset(context: Context): OriginsPhenomenaDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(text)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): OriginsPhenomenaDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").toList { o ->
            OriginSourceRef(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
        }
        val presets = root.optJSONArray("depositComparisonPresets").toList { o ->
            DepositComparisonPreset(o.optString("id"), o.optString("title"), o.optJSONArray("depositIds").toStringList())
        }
        val deposits = root.optJSONArray("deposits").toList { o ->
            GemstoneDepositProfile(
                id = o.optString("id"),
                name = o.optString("name"),
                country = o.optString("country"),
                primaryGems = o.optJSONArray("primaryGems").toStringList(),
                geology = o.optString("geology"),
                inclusions = o.optString("inclusions"),
                chemistry = o.optString("chemistry"),
                opticalUv = o.optString("opticalUv"),
                limitations = o.optString("limitations"),
            )
        }
        val phenomena = root.optJSONArray("opticalPhenomena").toList { o ->
            OpticalPhenomenonProfile(
                id = o.optString("id"),
                name = o.optString("name"),
                diagramKey = o.optString("diagramKey"),
                mechanism = o.optString("mechanism"),
                structuralCause = o.optString("structuralCause"),
                cuttingRequirement = o.optString("cuttingRequirement"),
                viewingProtocol = o.optString("viewingProtocol"),
                classicGems = o.optJSONArray("classicGems").toStringList(),
                caution = o.optString("caution"),
            )
        }
        val checklist = root.optJSONArray("provenanceChecklist").toList { o ->
            ProvenanceCheckItem(o.optString("id"), o.optString("title"), o.optString("detail"))
        }
        return OriginsPhenomenaDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            depositComparisonPresets = presets,
            deposits = deposits,
            opticalPhenomena = phenomena,
            provenanceChecklist = checklist,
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
