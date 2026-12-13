package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object DiamondGradingStore {
    private const val ASSET_PATH = "knowledge/diamond_grading_screening.json"

    @Volatile
    private var cached: DiamondGradingDataset? = null

    fun loadDataset(context: Context): DiamondGradingDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(text)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): DiamondGradingDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").toList { o ->
            DiamondGradingSource(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
        }
        val colorGroups = root.optJSONArray("colorGroups").toList { o ->
            DiamondColorGroup(
                id = o.optString("id"),
                group = o.optString("group"),
                grades = o.optJSONArray("grades").toStringList(),
                visualTintNote = o.optString("visualTintNote"),
                mountingNote = o.optString("mountingNote"),
                fluorescenceNote = o.optString("fluorescenceNote"),
            )
        }
        val clarityGrades = root.optJSONArray("clarityGrades").toList { o ->
            DiamondClarityGrade(o.optString("grade"), o.optString("name"), o.optString("criteria10x"))
        }
        val clarityFactors = root.optJSONArray("clarityFactors").toList { o ->
            DiamondClarityFactor(o.optString("factor"), o.optString("detail"))
        }
        val clarityChars = root.optJSONArray("clarityCharacteristics").toList { o ->
            DiamondClarityCharacteristic(o.optString("name"), o.optString("kind"), o.optString("detail"))
        }
        val presets = root.optJSONArray("proportionPresets").toList { o ->
            DiamondProportionPreset(
                id = o.optString("id"),
                label = o.optString("label"),
                tablePct = o.optDouble("tablePct", 57.0),
                crownAngle = o.optDouble("crownAngle", 34.5),
                pavilionAngle = o.optDouble("pavilionAngle", 40.8),
                girdlePct = o.optDouble("girdlePct", 3.5),
                culetPct = o.optDouble("culetPct", 0.0),
            )
        }
        val types = root.optJSONArray("diamondTypes").toList { o ->
            DiamondScreeningTypeEntry(o.optString("type"), o.optString("nitrogen"), o.optString("screeningSignificance"))
        }
        val instruments = root.optJSONArray("screeningInstruments").toList { o ->
            ScreeningInstrumentProfile(o.optString("name"), o.optString("whatItSeparates"), o.optString("criticalLimitation"))
        }
        val signals = root.optJSONArray("screeningSignals").toList { o ->
            ScreeningSignalItem(o.optString("id"), o.optString("label"), o.optString("category"))
        }
        return DiamondGradingDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            colorGroups = colorGroups,
            clarityGrades = clarityGrades,
            clarityFactors = clarityFactors,
            clarityCharacteristics = clarityChars,
            proportionPresets = presets,
            diamondTypes = types,
            screeningInstruments = instruments,
            screeningSignals = signals,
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
