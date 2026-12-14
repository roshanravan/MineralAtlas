package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline persistence store for Diamond Recut & Yield Planner saved evaluations
 * and reusable user preferences (input mode & measurement tolerances preserved across New Calculation).
 */
internal object DiamondRecutStore {
    private const val PREFS = "mineralatlas_diamond_recut_prefs"
    private const val KEY_SAVED = "saved_recut_evaluations_v1_json"
    private const val KEY_PREF_MODE = "pref_recut_input_mode"
    private const val KEY_PREF_TOL_DMIN = "pref_tol_dmin"
    private const val KEY_PREF_TOL_DMAX = "pref_tol_dmax"
    private const val KEY_PREF_TOL_CA = "pref_tol_ca"
    private const val KEY_PREF_TOL_PA = "pref_tol_pa"
    private const val KEY_PREF_TOL_WT = "pref_tol_wt"

    fun loadDefaultMode(context: Context): RecutInputMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PREF_MODE, null)
        return RecutInputMode.fromKey(raw)
    }

    fun saveDefaultMode(context: Context, mode: RecutInputMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PREF_MODE, mode.key)
            .apply()
    }

    fun loadTolerances(context: Context): RecutTolerances {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return RecutTolerances(
            dMinTolMm = sp.getString(KEY_PREF_TOL_DMIN, null)?.toDoubleOrNull()?.coerceIn(0.0, 0.5) ?: 0.02,
            dMaxTolMm = sp.getString(KEY_PREF_TOL_DMAX, null)?.toDoubleOrNull()?.coerceIn(0.0, 0.5) ?: 0.02,
            crownAngleTolDeg = sp.getString(KEY_PREF_TOL_CA, null)?.toDoubleOrNull()?.coerceIn(0.0, 3.0) ?: 0.3,
            pavilionAngleTolDeg = sp.getString(KEY_PREF_TOL_PA, null)?.toDoubleOrNull()?.coerceIn(0.0, 3.0) ?: 0.3,
            weightTolCt = sp.getString(KEY_PREF_TOL_WT, null)?.toDoubleOrNull()?.coerceIn(0.0, 0.25) ?: 0.005,
        )
    }

    fun saveTolerances(context: Context, tol: RecutTolerances) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PREF_TOL_DMIN, tol.dMinTolMm.toString())
            .putString(KEY_PREF_TOL_DMAX, tol.dMaxTolMm.toString())
            .putString(KEY_PREF_TOL_CA, tol.crownAngleTolDeg.toString())
            .putString(KEY_PREF_TOL_PA, tol.pavilionAngleTolDeg.toString())
            .putString(KEY_PREF_TOL_WT, tol.weightTolCt.toString())
            .apply()
    }

    fun loadSaved(context: Context): List<SavedRecutEvaluation> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SAVED, null)
            ?: return emptyList()
        return parseJson(raw)
    }

    fun save(context: Context, eval: SavedRecutEvaluation): List<SavedRecutEvaluation> {
        val stamped = eval.copy(savedEpochMs = System.currentTimeMillis())
        val current = loadSaved(context)
        val updated = (listOf(stamped) + current.filterNot { it.id == stamped.id }).take(60)
        persist(context, updated)
        return updated
    }

    fun delete(context: Context, id: String): List<SavedRecutEvaluation> {
        val updated = loadSaved(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, list: List<SavedRecutEvaluation>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SAVED, serializeJson(list))
            .apply()
    }

    internal fun serializeJson(list: List<SavedRecutEvaluation>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("savedEpochMs", e.savedEpochMs)
                put("stoneLabel", e.stoneLabel)
                put("inputMode", e.inputMode.key)
                put("weightText", e.weightText)
                put("dMinText", e.dMinText)
                put("dMaxText", e.dMaxText)
                put("depthText", e.depthText)
                put("tableText", e.tableText)
                put("crownAngleText", e.crownAngleText)
                put("pavilionAngleText", e.pavilionAngleText)
                put("girdleText", e.girdleText)
                put("culetText", e.culetText)
                put("selectedScenarioKind", e.selectedScenarioKind.key)
                put("targetTableText", e.targetTableText)
                put("targetCrownAngleText", e.targetCrownAngleText)
                put("targetPavilionAngleText", e.targetPavilionAngleText)
                put("targetGirdleText", e.targetGirdleText)
                put("targetCuletText", e.targetCuletText)
                put("thresholdText", e.thresholdText)
                put("origColor", e.origColor)
                put("origClarity", e.origClarity)
                put("finColor", e.finColor)
                put("finClarity", e.finClarity)
                put("origPriceText", e.origPriceText)
                put("origAdjText", e.origAdjText)
                put("finPriceText", e.finPriceText)
                put("finAdjText", e.finAdjText)
                put("acqCostText", e.acqCostText)
                put("cutCostText", e.cutCostText)
                put("labCostText", e.labCostText)
                put("shipCostText", e.shipCostText)
                put("insCostText", e.insCostText)
                put("otherCostText", e.otherCostText)
                put("manualFinWeightOverrideText", e.manualFinWeightOverrideText)
                put("observations", JSONArray().apply { e.observations.forEach { put(it) } })
                put("linkedPlotId", e.linkedPlotId ?: JSONObject.NULL)
                put("notes", e.notes)
            })
        }
        return arr.toString()
    }

    internal fun parseJson(raw: String): List<SavedRecutEvaluation> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val obsArr = o.optJSONArray("observations")
            val obs = if (obsArr != null) List(obsArr.length()) { j -> obsArr.optString(j) }.filter(String::isNotBlank) else emptyList()
            SavedRecutEvaluation(
                id = o.optString("id"),
                savedEpochMs = o.optLong("savedEpochMs", 0L),
                stoneLabel = o.optString("stoneLabel"),
                inputMode = RecutInputMode.fromKey(o.optString("inputMode")),
                weightText = o.optString("weightText"),
                dMinText = o.optString("dMinText"),
                dMaxText = o.optString("dMaxText"),
                depthText = o.optString("depthText"),
                tableText = o.optString("tableText"),
                crownAngleText = o.optString("crownAngleText"),
                pavilionAngleText = o.optString("pavilionAngleText"),
                girdleText = o.optString("girdleText"),
                culetText = o.optString("culetText"),
                selectedScenarioKind = RecutScenarioKind.fromKey(o.optString("selectedScenarioKind")),
                targetTableText = o.optString("targetTableText"),
                targetCrownAngleText = o.optString("targetCrownAngleText"),
                targetPavilionAngleText = o.optString("targetPavilionAngleText"),
                targetGirdleText = o.optString("targetGirdleText"),
                targetCuletText = o.optString("targetCuletText"),
                thresholdText = o.optString("thresholdText"),
                origColor = o.optString("origColor", "G"),
                origClarity = o.optString("origClarity", "VS2"),
                finColor = o.optString("finColor", "G"),
                finClarity = o.optString("finClarity", "VS2"),
                origPriceText = o.optString("origPriceText"),
                origAdjText = o.optString("origAdjText"),
                finPriceText = o.optString("finPriceText"),
                finAdjText = o.optString("finAdjText"),
                acqCostText = o.optString("acqCostText"),
                cutCostText = o.optString("cutCostText"),
                labCostText = o.optString("labCostText"),
                shipCostText = o.optString("shipCostText"),
                insCostText = o.optString("insCostText"),
                otherCostText = o.optString("otherCostText"),
                manualFinWeightOverrideText = o.optString("manualFinWeightOverrideText"),
                observations = obs,
                linkedPlotId = o.optString("linkedPlotId").takeIf { it.isNotBlank() && it != "null" },
                notes = o.optString("notes"),
            )
        }
    }.getOrDefault(emptyList())
}
