package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object ColoredStoneClarityStore {
    private const val ASSET_PATH = "knowledge/colored_stone_clarity_plotting.json"
    private const val PREFS = "mineralatlas_inclusion_plots"
    private const val KEY_PLOTS = "saved_plots_json"

    @Volatile
    private var cached: ColoredStoneClarityDataset? = null

    fun loadDataset(context: Context): ColoredStoneClarityDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(text)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): ColoredStoneClarityDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").toList { o ->
            ClaritySourceRef(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
        }
        val types = root.optJSONArray("clarityTypes").toList { o ->
            ClarityTypeProfile(
                type = o.optString("type"),
                headline = o.optString("headline"),
                description = o.optString("description"),
                vvsExpectation = o.optString("vvsExpectation"),
                vsExpectation = o.optString("vsExpectation"),
                siExpectation = o.optString("siExpectation"),
                iExpectation = o.optString("iExpectation"),
                gemstones = o.optJSONArray("gemstones").toStringList(),
            )
        }
        val symbols = root.optJSONArray("plottingSymbols").toList { o ->
            PlottingSymbolDef(o.optString("id"), o.optString("label"), o.optString("colorRole"), o.optString("category"), o.optString("description"))
        }
        val outlines = root.optJSONArray("outlineTemplates").toList { o ->
            OutlineTemplateDef(o.optString("id"), o.optString("label"))
        }
        return ColoredStoneClarityDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            clarityTypes = types,
            plottingSymbols = symbols,
            outlineTemplates = outlines,
        )
    }

    fun loadSavedPlots(context: Context): List<SavedInclusionPlot> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PLOTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val marksArr = o.optJSONArray("marks") ?: JSONArray()
                val marks = List(marksArr.length()) { j ->
                    val m = marksArr.getJSONObject(j)
                    PlottedMark(
                        id = m.optString("id"),
                        symbolId = m.optString("symbolId"),
                        view = m.optString("view", "Crown"),
                        normX = m.optDouble("normX", 0.5).toFloat(),
                        normY = m.optDouble("normY", 0.5).toFloat(),
                        scale = m.optDouble("scale", 1.0).toFloat(),
                        note = m.optString("note"),
                    )
                }
                SavedInclusionPlot(
                    id = o.optString("id"),
                    stoneTitle = o.optString("stoneTitle"),
                    species = o.optString("species"),
                    weightCt = o.optString("weightCt"),
                    clarityType = o.optString("clarityType", "Type II"),
                    clarityGrade = o.optString("clarityGrade", "VS"),
                    outlineId = o.optString("outlineId", "oval"),
                    marks = marks,
                    notes = o.optString("notes"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePlot(context: Context, plot: SavedInclusionPlot): List<SavedInclusionPlot> {
        val updated = listOf(plot) + loadSavedPlots(context).filterNot { it.id == plot.id }
        persistPlots(context, updated.take(30))
        return updated.take(30)
    }

    fun deletePlot(context: Context, plotId: String): List<SavedInclusionPlot> {
        val updated = loadSavedPlots(context).filterNot { it.id == plotId }
        persistPlots(context, updated)
        return updated
    }

    private fun persistPlots(context: Context, plots: List<SavedInclusionPlot>) {
        val arr = JSONArray()
        plots.forEach { p ->
            val marksArr = JSONArray()
            p.marks.forEach { m ->
                marksArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("symbolId", m.symbolId)
                    put("view", m.view)
                    put("normX", m.normX.toDouble())
                    put("normY", m.normY.toDouble())
                    put("scale", m.scale.toDouble())
                    put("note", m.note)
                })
            }
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("stoneTitle", p.stoneTitle)
                put("species", p.species)
                put("weightCt", p.weightCt)
                put("clarityType", p.clarityType)
                put("clarityGrade", p.clarityGrade)
                put("outlineId", p.outlineId)
                put("marks", marksArr)
                put("notes", p.notes)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PLOTS, arr.toString()).apply()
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
