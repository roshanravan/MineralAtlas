package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object PreciousMetalsStore {
    private const val ASSET_PATH = "knowledge/precious_metals_lab.json"
    private const val PREFS = "mineralatlas_precious_metals_history"
    private const val KEY_HISTORY = "saved_calcs_json"

    @Volatile
    private var cached: PreciousMetalsDataset? = null

    fun loadDataset(context: Context): PreciousMetalsDataset {
        cached?.let { return it }
        val raw = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(raw)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): PreciousMetalsDataset {
        val root = JSONObject(raw)
        return PreciousMetalsDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            faradayConstant = root.optDouble("faradayConstantCPerMol", PreciousMetalsEngine.FARADAY_C_PER_MOL),
            troyOunceGrams = root.optDouble("troyOunceGrams", PreciousMetalsEngine.TROY_OZ_GRAMS),
            sources = root.optJSONArray("sources").mapObj { o ->
                MetalSourceRef(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
            },
            alloys = root.optJSONArray("alloys").mapObj { o ->
                AlloyProfile(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    family = o.optString("family"),
                    karat = o.optDouble("karat", 0.0),
                    fineness = o.optDouble("fineness", 0.0),
                    density = o.optDouble("density", 10.0),
                    meltingRangeC = o.optString("meltingRangeC"),
                    hardnessHv = o.optString("hardnessHv"),
                    composition = o.optString("composition"),
                    color = o.optString("color"),
                    properties = o.optString("properties"),
                    tarnish = o.optString("tarnish"),
                    testing = o.optString("testing"),
                )
            },
            finenessSystems = root.optJSONArray("finenessSystems").mapObj { o ->
                FinenessSystemRef(o.optString("id"), o.optString("system"), o.optString("base"), o.optString("examples"), o.optString("notes"))
            },
            purityStamps = root.optJSONArray("purityStamps").mapObj { o ->
                PurityStampRef(o.optString("stamp"), o.optString("metal"), o.optString("nominal"), o.optString("note"))
            },
            testingMethods = root.optJSONArray("testingMethods").mapObj { o ->
                MetalTestingRef(o.optString("id"), o.optString("name"), o.optString("type"), o.optString("strengths"), o.optString("limitations"))
            },
            platingElements = root.optJSONArray("platingElements").mapObj { o ->
                PlatingElementSpec(
                    symbol = o.optString("symbol"),
                    name = o.optString("name"),
                    molarMass = o.optDouble("molarMass"),
                    valence = o.optInt("valence", 1),
                    density = o.optDouble("density"),
                    defaultThicknessUm = o.optDouble("defaultThicknessUm", 1.0),
                    defaultEffPct = o.optDouble("defaultEffPct", 85.0),
                    notes = o.optString("notes"),
                )
            },
            wireGauges = root.optJSONArray("wireGauges").mapObj { o ->
                WireGaugeEntry(o.optInt("gauge"), o.optDouble("awgMm"), o.optDouble("swgMm"))
            },
            ringSizes = root.optJSONArray("ringSizes").mapObj { o ->
                RingSizeSpec(o.optString("us"), o.optString("uk"), o.optString("eu"), o.optString("jp"), o.optDouble("diameterMm"), o.optDouble("circumferenceMm"))
            },
            calculators = root.optJSONArray("calculators").mapObj { o ->
                CalculatorMeta(o.optInt("num"), o.optString("id"), o.optString("category"), o.optString("name"), o.optString("kind"), o.optString("formula"))
            },
        )
    }

    fun loadHistory(context: Context): List<SavedJewelerCalculation> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SavedJewelerCalculation(o.optString("id"), o.optString("calcId"), o.optString("title"), o.optString("headline"), o.optString("summary"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(context: Context, item: SavedJewelerCalculation): List<SavedJewelerCalculation> {
        val updated = (listOf(item) + loadHistory(context).filterNot { it.id == item.id }).take(40)
        persist(context, updated)
        return updated
    }

    fun deleteHistory(context: Context, id: String): List<SavedJewelerCalculation> {
        val updated = loadHistory(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, items: List<SavedJewelerCalculation>) {
        val arr = JSONArray()
        items.forEach { it ->
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("calcId", it.calcId)
                put("title", it.title)
                put("headline", it.headline)
                put("summary", it.summary)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun <T> JSONArray?.mapObj(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> mapper(getJSONObject(i)) }
    }
}
