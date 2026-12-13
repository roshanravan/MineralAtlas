package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object OpticsLabStore {
    private const val ASSET_PATH = "knowledge/optics_lab.json"

    @Volatile
    private var cached: OpticsLabDataset? = null

    fun loadDataset(context: Context): OpticsLabDataset {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(text)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): OpticsLabDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").toList { o ->
            OpticsSourceRef(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
        }
        val spectra = root.optJSONArray("spectra").toList { o ->
            val feats = o.optJSONArray("features").toList { f ->
                SpectralFeature(
                    wavelengthNm = f.optDouble("wavelengthNm", 550.0),
                    widthNm = f.optDouble("widthNm", 3.0),
                    strength = f.optString("strength", "moderate"),
                    kind = f.optString("kind", "line"),
                )
            }
            AbsorptionSpectrumProfile(
                id = o.optString("id"),
                gemName = o.optString("gemName"),
                chromophore = o.optString("chromophore"),
                diagnosticSummary = o.optString("diagnosticSummary"),
                features = feats,
                keyBenchNote = o.optString("keyBenchNote"),
            )
        }
        val uvs = root.optJSONArray("uvProfiles").toList { o ->
            UvFluorescenceProfile(
                id = o.optString("id"),
                gem = o.optString("gem"),
                category = o.optString("category"),
                lwuv = o.optString("lwuv"),
                swuv = o.optString("swuv"),
                phosphorescence = o.optString("phosphorescence"),
                chalky = o.optBoolean("chalky", false),
                colorTag = o.optString("colorTag"),
                diagnosticNote = o.optString("diagnosticNote"),
            )
        }
        val presets = root.optJSONArray("refractometerPresets").toList { o ->
            RefractometerPreset(
                id = o.optString("id"),
                label = o.optString("label"),
                nLow = o.optDouble("nLow", 1.544),
                nHigh = o.optDouble("nHigh", 1.553),
                motion = o.optString("motion", "single_constant"),
                spotMode = o.optBoolean("spotMode", false),
            )
        }
        return OpticsLabDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            spectra = spectra,
            uvProfiles = uvs,
            refractometerPresets = presets,
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> mapper(getJSONObject(i)) }
    }
}
