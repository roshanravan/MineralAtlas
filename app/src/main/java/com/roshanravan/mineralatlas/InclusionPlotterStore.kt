package com.roshanravan.mineralatlas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Offline persistence store for Unified Gemstone & Diamond Inclusion Plots, Template Favorites,
 * Recently Used Templates, User-Imported Custom Local Diagrams, and automatic zero-loss migration
 * from MineralAtlas v0.8.2 `ColoredStoneClarityStore` (`mineralatlas_inclusion_plots`).
 */
internal object InclusionPlotterStore {
    private const val PREFS = "mineralatlas_unified_plots"
    private const val KEY_PLOTS = "unified_plots_v2_json"
    private const val KEY_MIGRATED_V082 = "migrated_v082_plots"
    private const val KEY_FAV_TEMPLATES = "favorite_template_ids"
    private const val KEY_RECENT_TEMPLATES = "recent_template_ids"
    private const val KEY_PERSONAL_DEFAULT_PREFIX = "personal_default_tpl_"
    private const val CUSTOM_TEMPLATE_DIR = "custom_plot_templates"

    fun loadSavedPlots(context: Context): List<UnifiedInclusionPlot> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_PLOTS, null)
        val existing = if (raw.isNullOrBlank()) emptyList() else parsePlotsJson(raw)

        if (!sp.getBoolean(KEY_MIGRATED_V082, false)) {
            val legacyPlots = ColoredStoneClarityStore.loadSavedPlots(context)
            val existingIds = existing.map { it.id }.toSet()
            val migrated = legacyPlots
                .filter { it.id !in existingIds }
                .map { InclusionPlotterEngine.migrateLegacyPlot(it) }
            val merged = (existing + migrated).take(80)
            if (migrated.isNotEmpty()) {
                persistPlots(context, merged)
            }
            sp.edit().putBoolean(KEY_MIGRATED_V082, true).apply()
            return merged
        }
        return existing
    }

    fun savePlot(context: Context, plot: UnifiedInclusionPlot): List<UnifiedInclusionPlot> {
        val now = System.currentTimeMillis()
        val stamped = plot.copy(
            createdEpochMs = if (plot.createdEpochMs == 0L) now else plot.createdEpochMs,
            updatedEpochMs = now,
        )
        val current = loadSavedPlots(context)
        val updated = (listOf(stamped) + current.filterNot { it.id == stamped.id }).take(80)
        persistPlots(context, updated)
        return updated
    }

    fun duplicatePlot(context: Context, source: UnifiedInclusionPlot): Pair<UnifiedInclusionPlot, List<UnifiedInclusionPlot>> {
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = "plot_${now}_${(100..999).random()}",
            metadata = source.metadata.copy(
                stoneTitle = "${source.metadata.stoneTitle.ifBlank { "Untitled Plot" }} (Copy)",
            ),
            createdEpochMs = now,
            updatedEpochMs = now,
        )
        val updated = savePlot(context, copy)
        return copy to updated
    }

    fun deletePlot(context: Context, plotId: String): List<UnifiedInclusionPlot> {
        val updated = loadSavedPlots(context).filterNot { it.id == plotId }
        persistPlots(context, updated)
        return updated
    }

    fun mergeImportedPlots(context: Context, rawJson: String): Pair<Int, List<UnifiedInclusionPlot>> {
        val imported = parsePlotsJson(rawJson)
        if (imported.isEmpty()) return 0 to loadSavedPlots(context)
        val byId = loadSavedPlots(context).associateBy { it.id }.toMutableMap()
        var count = 0
        imported.forEach { p ->
            byId[p.id] = p
            count++
        }
        val merged = byId.values.sortedByDescending { it.updatedEpochMs }.take(100)
        persistPlots(context, merged)
        return count to merged
    }

    // ── Favorite & Recently Used Templates ──────────────────────────────────

    fun loadFavoriteTemplates(context: Context): Set<String> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return sp.getStringSet(KEY_FAV_TEMPLATES, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavoriteTemplate(context: Context, templateKey: String): Set<String> {
        val next = loadFavoriteTemplates(context).toMutableSet()
        if (!next.add(templateKey)) next.remove(templateKey)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_FAV_TEMPLATES, next)
            .apply()
        return next
    }

    fun loadRecentTemplates(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_TEMPLATES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter(String::isNotBlank)
        }.getOrDefault(emptyList())
    }

    fun recordRecentTemplate(context: Context, templateKey: String): List<String> {
        val updated = (listOf(templateKey) + loadRecentTemplates(context).filterNot { it == templateKey }).take(16)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_RECENT_TEMPLATES, arr.toString())
            .apply()
        return updated
    }

    // ── Local Custom Diagram Import (Android Document Picker — Offline Only) ─

    fun importCustomDiagramImage(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, CUSTOM_TEMPLATE_DIR).apply { mkdirs() }
            val filename = "custom_diag_${System.currentTimeMillis()}.png"
            val target = File(dir, filename)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val rawBmp = BitmapFactory.decodeStream(input) ?: return null
                // Scale down huge photos to max 1280px so plotting stays snappy & low-memory
                val maxDim = maxOf(rawBmp.width, rawBmp.height)
                val finalBmp = if (maxDim > 1280) {
                    val ratio = 1280f / maxDim
                    Bitmap.createScaledBitmap(
                        rawBmp,
                        (rawBmp.width * ratio).toInt().coerceAtLeast(1),
                        (rawBmp.height * ratio).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    rawBmp
                }
                FileOutputStream(target).use { out ->
                    finalBmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                if (finalBmp !== rawBmp) finalBmp.recycle()
                rawBmp.recycle()
            } ?: return null
            filename
        }.getOrNull()
    }

    fun loadCustomDiagramBitmap(context: Context, filename: String?): Bitmap? {
        if (filename.isNullOrBlank()) return null
        val safeName = File(filename).name
        val file = File(File(context.filesDir, CUSTOM_TEMPLATE_DIR), safeName)
        if (!file.isFile) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun listCustomDiagramFiles(context: Context): List<String> {
        val dir = File(context.filesDir, CUSTOM_TEMPLATE_DIR)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name }
            ?: emptyList()
    }

    // ── Personal Default Templates per Mode (MA-001) ────────────────────────

    fun loadPersonalDefault(context: Context, mode: PlotterMode): PlotTemplateSelection? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PERSONAL_DEFAULT_PREFIX + mode.key, null) ?: return null
        return runCatching {
            val tplObj = JSONObject(raw)
            PlotTemplateSelection(
                source = PlotTemplateSource.fromKey(tplObj.optString("source")),
                builtInId = tplObj.optString("builtInId", "round_brilliant"),
                crownCutId = tplObj.optString("crownCutId").takeIf { it.isNotBlank() && it != "null" },
                pavilionCutId = tplObj.optString("pavilionCutId").takeIf { it.isNotBlank() && it != "null" },
                displayLabel = tplObj.optString("displayLabel", "Round Brilliant"),
                customImageFilename = tplObj.optString("customImageFilename").takeIf { it.isNotBlank() && it != "null" },
                isVerifiedPair = tplObj.optBoolean("isVerifiedPair", false),
                isCombinedSingleArtwork = tplObj.optBoolean("isCombinedSingleArtwork", false),
                assetPath = tplObj.optString("assetPath").takeIf { it.isNotBlank() && it != "null" },
                isSideProfileTemplate = tplObj.optBoolean("isSideProfileTemplate", false),
            )
        }.getOrNull()
    }

    fun savePersonalDefault(context: Context, mode: PlotterMode, selection: PlotTemplateSelection) {
        val tpl = JSONObject().apply {
            put("source", selection.source.key)
            put("builtInId", selection.builtInId)
            put("crownCutId", selection.crownCutId ?: JSONObject.NULL)
            put("pavilionCutId", selection.pavilionCutId ?: JSONObject.NULL)
            put("displayLabel", selection.displayLabel)
            put("customImageFilename", selection.customImageFilename ?: JSONObject.NULL)
            put("isVerifiedPair", selection.isVerifiedPair)
            put("isCombinedSingleArtwork", selection.isCombinedSingleArtwork)
            put("assetPath", selection.assetPath ?: JSONObject.NULL)
            put("isSideProfileTemplate", selection.isSideProfileTemplate)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PERSONAL_DEFAULT_PREFIX + mode.key, tpl.toString())
            .apply()
    }

    fun clearPersonalDefaults(context: Context) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        PlotterMode.entries.forEach { editor.remove(KEY_PERSONAL_DEFAULT_PREFIX + it.key) }
        editor.apply()
    }

    // ── Pure JSON Serialization / Deserialization (Testable in JVM!) ────────

    internal fun serializePlotsJson(plots: List<UnifiedInclusionPlot>): String {
        val arr = JSONArray()
        plots.forEach { p ->
            val syms = JSONArray()
            p.symbols.forEach { s ->
                syms.put(JSONObject().apply {
                    put("id", s.id)
                    put("symbolId", s.symbolId)
                    put("view", s.view.key)
                    put("normX", s.normX.toDouble())
                    put("normY", s.normY.toDouble())
                    put("scale", s.scale.toDouble())
                    put("rotationDeg", s.rotationDeg.toDouble())
                    put("note", s.note)
                    put("groupId", s.groupId ?: JSONObject.NULL)
                })
            }
            val strokes = JSONArray()
            p.strokes.forEach { st ->
                val pts = JSONArray()
                st.points.forEach { pt ->
                    pts.put(JSONArray().apply {
                        put(pt.x.toDouble())
                        put(pt.y.toDouble())
                    })
                }
                strokes.put(JSONObject().apply {
                    put("id", st.id)
                    put("view", st.view.key)
                    put("kind", st.kind.key)
                    put("colorRole", st.colorRole.key)
                    put("strokeWidthNorm", st.strokeWidthNorm.toDouble())
                    put("points", pts)
                    put("note", st.note)
                    put("rotationDeg", st.rotationDeg.toDouble())
                    put("scaleX", st.scaleX.toDouble())
                    put("scaleY", st.scaleY.toDouble())
                    put("dashed", st.dashed)
                    put("label", st.label)
                    put("groupId", st.groupId ?: JSONObject.NULL)
                })
            }
            val tpl = JSONObject().apply {
                put("source", p.template.source.key)
                put("builtInId", p.template.builtInId)
                put("crownCutId", p.template.crownCutId ?: JSONObject.NULL)
                put("pavilionCutId", p.template.pavilionCutId ?: JSONObject.NULL)
                put("displayLabel", p.template.displayLabel)
                put("customImageFilename", p.template.customImageFilename ?: JSONObject.NULL)
                put("isVerifiedPair", p.template.isVerifiedPair)
                put("isCombinedSingleArtwork", p.template.isCombinedSingleArtwork)
                put("assetPath", p.template.assetPath ?: JSONObject.NULL)
                put("isSideProfileTemplate", p.template.isSideProfileTemplate)
            }
            val m = p.metadata
            val meta = JSONObject().apply {
                put("stoneRefNumber", m.stoneRefNumber)
                put("stoneTitle", m.stoneTitle)
                put("speciesVariety", m.speciesVariety)
                put("originStatus", m.originStatus.key)
                put("shapeCutStyle", m.shapeCutStyle)
                put("measurementsMm", m.measurementsMm)
                put("weightCt", m.weightCt)
                put("clarityType", m.clarityType)
                put("observedClarityNote", m.observedClarityNote)
                put("magnification", m.magnification)
                put("crownObservations", m.crownObservations)
                put("pavilionObservations", m.pavilionObservations)
                put("inclusionDescription", m.inclusionDescription)
                put("treatmentObservations", m.treatmentObservations)
                put("examinationDate", m.examinationDate)
                put("examinerNotes", m.examinerNotes)
                put("customReference", m.customReference)
                put("nonPlottedCharacteristics", JSONArray().apply { m.nonPlottedCharacteristics.forEach { put(it) } })
            }
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("mode", p.mode.key)
                put("template", tpl)
                put("metadata", meta)
                put("symbols", syms)
                put("strokes", strokes)
                put("createdEpochMs", p.createdEpochMs)
                put("updatedEpochMs", p.updatedEpochMs)
                put("schemaVersion", p.schemaVersion)
            })
        }
        return arr.toString()
    }

    internal fun parsePlotsJson(raw: String): List<UnifiedInclusionPlot> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val tplObj = o.optJSONObject("template")
            val tpl = if (tplObj != null) {
                PlotTemplateSelection(
                    source = PlotTemplateSource.fromKey(tplObj.optString("source")),
                    builtInId = tplObj.optString("builtInId", "round_brilliant"),
                    crownCutId = tplObj.optString("crownCutId").takeIf { it.isNotBlank() && it != "null" },
                    pavilionCutId = tplObj.optString("pavilionCutId").takeIf { it.isNotBlank() && it != "null" },
                    displayLabel = tplObj.optString("displayLabel", "Round Brilliant"),
                    customImageFilename = tplObj.optString("customImageFilename").takeIf { it.isNotBlank() && it != "null" },
                    isVerifiedPair = tplObj.optBoolean("isVerifiedPair", false),
                    isCombinedSingleArtwork = tplObj.optBoolean("isCombinedSingleArtwork", false),
                    assetPath = tplObj.optString("assetPath").takeIf { it.isNotBlank() && it != "null" },
                    isSideProfileTemplate = tplObj.optBoolean("isSideProfileTemplate", false),
                )
            } else {
                PlotTemplateSelection()
            }
            val metaObj = o.optJSONObject("metadata")
            val meta = if (metaObj != null) {
                PlotExaminationMetadata(
                    stoneRefNumber = metaObj.optString("stoneRefNumber"),
                    stoneTitle = metaObj.optString("stoneTitle"),
                    speciesVariety = metaObj.optString("speciesVariety"),
                    originStatus = NaturalSyntheticStatus.fromKey(metaObj.optString("originStatus")),
                    shapeCutStyle = metaObj.optString("shapeCutStyle"),
                    measurementsMm = metaObj.optString("measurementsMm"),
                    weightCt = metaObj.optString("weightCt"),
                    clarityType = metaObj.optString("clarityType", "Not Applicable"),
                    observedClarityNote = metaObj.optString("observedClarityNote", "Not Examined"),
                    magnification = metaObj.optString("magnification", "10× Loupe"),
                    crownObservations = metaObj.optString("crownObservations"),
                    pavilionObservations = metaObj.optString("pavilionObservations"),
                    inclusionDescription = metaObj.optString("inclusionDescription"),
                    treatmentObservations = metaObj.optString("treatmentObservations", "Not Examined"),
                    examinationDate = metaObj.optString("examinationDate"),
                    examinerNotes = metaObj.optString("examinerNotes"),
                    customReference = metaObj.optString("customReference"),
                    nonPlottedCharacteristics = metaObj.optJSONArray("nonPlottedCharacteristics")?.let { npArr ->
                        List(npArr.length()) { idx -> npArr.optString(idx) }.filter(String::isNotBlank)
                    } ?: emptyList(),
                )
            } else {
                PlotExaminationMetadata()
            }
            val symsArr = o.optJSONArray("symbols") ?: JSONArray()
            val syms = List(symsArr.length()) { j ->
                val s = symsArr.getJSONObject(j)
                UnifiedPlottedSymbol(
                    id = s.optString("id"),
                    symbolId = s.optString("symbolId"),
                    view = PlotViewSide.fromKey(s.optString("view")),
                    normX = s.optDouble("normX", 0.5).toFloat(),
                    normY = s.optDouble("normY", 0.5).toFloat(),
                    scale = s.optDouble("scale", 1.0).toFloat(),
                    rotationDeg = s.optDouble("rotationDeg", 0.0).toFloat(),
                    note = s.optString("note"),
                    groupId = s.optString("groupId").takeIf { it.isNotBlank() && it != "null" },
                )
            }
            val strokesArr = o.optJSONArray("strokes") ?: JSONArray()
            val strokes = List(strokesArr.length()) { j ->
                val st = strokesArr.getJSONObject(j)
                val ptsArr = st.optJSONArray("points") ?: JSONArray()
                val pts = List(ptsArr.length()) { k ->
                    val pair = ptsArr.optJSONArray(k)
                    NormPoint(
                        x = pair?.optDouble(0, 0.5)?.toFloat() ?: 0.5f,
                        y = pair?.optDouble(1, 0.5)?.toFloat() ?: 0.5f,
                    )
                }
                UnifiedPlotStroke(
                    id = st.optString("id"),
                    view = PlotViewSide.fromKey(st.optString("view")),
                    kind = PlotStrokeKind.fromKey(st.optString("kind")),
                    colorRole = PlotSymbolColorRole.fromKey(st.optString("colorRole")),
                    strokeWidthNorm = st.optDouble("strokeWidthNorm", 0.007).toFloat(),
                    points = pts,
                    note = st.optString("note"),
                    rotationDeg = st.optDouble("rotationDeg", 0.0).toFloat(),
                    scaleX = st.optDouble("scaleX", 1.0).toFloat(),
                    scaleY = st.optDouble("scaleY", 1.0).toFloat(),
                    dashed = st.optBoolean("dashed", false),
                    label = st.optString("label"),
                    groupId = st.optString("groupId").takeIf { it.isNotBlank() && it != "null" },
                )
            }
            UnifiedInclusionPlot(
                id = o.optString("id"),
                mode = PlotterMode.fromKey(o.optString("mode")),
                template = tpl,
                metadata = meta,
                symbols = syms,
                strokes = strokes,
                createdEpochMs = o.optLong("createdEpochMs", 0L),
                updatedEpochMs = o.optLong("updatedEpochMs", 0L),
                schemaVersion = o.optInt("schemaVersion", 2),
            )
        }
    }.getOrDefault(emptyList())

    private fun persistPlots(context: Context, plots: List<UnifiedInclusionPlot>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PLOTS, serializePlotsJson(plots))
            .apply()
    }
}
