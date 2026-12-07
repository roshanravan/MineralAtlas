package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object JewelryDesignAtlasStore {
    private const val ASSET_PATH = "knowledge/jewelry_design_atlas.json"
    private const val PREFS = "mineralatlas_jewelry_descriptions"
    private const val KEY_RECORDS = "saved_descriptions_json"

    @Volatile
    private var cached: JewelryDesignAtlasDataset? = null

    fun loadDataset(context: Context): JewelryDesignAtlasDataset {
        cached?.let { return it }
        val raw = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parseJson(raw)
        cached = parsed
        return parsed
    }

    internal fun parseJson(raw: String): JewelryDesignAtlasDataset {
        val root = JSONObject(raw)
        val sources = root.optJSONArray("sources").mapObj { o ->
            DesignSourceRef(o.optString("id"), o.optString("title"), o.optString("author"), o.optString("year"), o.optString("tier"))
        }
        val entries = root.optJSONArray("entries").mapObj { o ->
            JewelryAtlasEntry(
                id = o.optString("id"),
                section = o.optString("section"),
                subCategory = o.optString("subCategory"),
                name = o.optString("name"),
                altNames = o.optString("altNames"),
                definition = o.optString("definition"),
                characteristics = o.optString("characteristics"),
                construction = o.optString("construction"),
                historicalAssociations = o.optString("historicalAssociations"),
                inspectionRepair = o.optString("inspectionRepair"),
                relatedCalcId = o.optString("relatedCalcId"),
                relatedPeriod = o.optString("relatedPeriod"),
                diagramKey = o.optString("diagramKey", "generic"),
            )
        }
        val diagrams = root.optJSONArray("anatomyDiagrams").mapObj { o ->
            AnatomyDiagram(
                id = o.optString("id"),
                title = o.optString("title"),
                category = o.optString("category"),
                viewType = o.optString("viewType"),
                description = o.optString("description"),
                hotspots = o.optJSONArray("hotspots").mapObj { h ->
                    AnatomyHotspot(
                        id = h.optString("id"),
                        label = h.optString("label"),
                        x = h.optDouble("x", 0.5).toFloat(),
                        y = h.optDouble("y", 0.5).toFloat(),
                        term = h.optString("term"),
                        function = h.optString("function"),
                        construction = h.optString("construction"),
                    )
                },
            )
        }
        val presObj = root.optJSONObject("ownerPresentation") ?: JSONObject()
        val slides = presObj.optJSONArray("slides").mapObj { s ->
            val paras = s.optJSONArray("paragraphs").toStrList().ifEmpty {
                s.optJSONArray("englishParagraphs").toStrList()
            }
            NativePresentationSlide(
                slideNumber = s.optInt("slideNumber"),
                heading = s.optString("heading").ifBlank { "Section ${s.optInt("slideNumber")}" },
                dateRange = s.optString("dateRange"),
                historyPeriodTarget = s.optString("historyPeriodTarget"),
                paragraphs = paras,
            )
        }
        val pres = OwnerPresentationDeck(
            title = presObj.optString("title"),
            author = presObj.optString("author"),
            createdDate = presObj.optString("createdDate"),
            sourceFilenames = presObj.optJSONArray("sourceFilenames").toStrList(),
            embeddedMediaNote = presObj.optString("embeddedMediaNote"),
            slides = slides,
        )
        return JewelryDesignAtlasDataset(
            schema = root.optString("schema"),
            generatedUtc = root.optString("generatedUtc"),
            sources = sources,
            entries = entries,
            anatomyDiagrams = diagrams,
            ownerPresentation = pres,
        )
    }

    fun loadSavedDescriptions(context: Context): List<JewelryDescriptionRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                JewelryDescriptionRecord(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    category = o.optString("category"),
                    styleModel = o.optString("styleModel"),
                    metalFineness = o.optString("metalFineness"),
                    metalVerification = o.optString("metalVerification"),
                    observedPurityStamps = o.optString("observedPurityStamps"),
                    gemSpeciesVariety = o.optString("gemSpeciesVariety"),
                    gemOriginStatus = o.optString("gemOriginStatus"),
                    gemShapeCut = o.optString("gemShapeCut"),
                    measurements = o.optString("measurements"),
                    stoneQuantities = o.optString("stoneQuantities"),
                    weightBasis = o.optString("weightBasis"),
                    totalGemWeightCt = o.optString("totalGemWeightCt"),
                    settings = o.optString("settings"),
                    surfaceFinishes = o.optString("surfaceFinishes"),
                    platingCoatings = o.optString("platingCoatings"),
                    constructionMethod = o.optString("constructionMethod"),
                    decorativeTechniques = o.optString("decorativeTechniques"),
                    claspsFindings = o.optString("claspsFindings"),
                    grossWeightG = o.optString("grossWeightG"),
                    estimatedNetMetalWeightG = o.optString("estimatedNetMetalWeightG"),
                    observedSignatures = o.optString("observedSignatures"),
                    condition = o.optString("condition"),
                    damage = o.optString("damage"),
                    repairsAlterations = o.optString("repairsAlterations"),
                    historicalAssociation = o.optString("historicalAssociation"),
                    userSuppliedProvenance = o.optString("userSuppliedProvenance"),
                    additionalNotes = o.optString("additionalNotes"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDescription(context: Context, rec: JewelryDescriptionRecord): List<JewelryDescriptionRecord> {
        val updated = (listOf(rec) + loadSavedDescriptions(context).filterNot { it.id == rec.id }).take(40)
        persist(context, updated)
        return updated
    }

    fun deleteDescription(context: Context, id: String): List<JewelryDescriptionRecord> {
        val updated = loadSavedDescriptions(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, list: List<JewelryDescriptionRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("title", r.title); put("category", r.category); put("styleModel", r.styleModel)
                put("metalFineness", r.metalFineness); put("metalVerification", r.metalVerification); put("observedPurityStamps", r.observedPurityStamps)
                put("gemSpeciesVariety", r.gemSpeciesVariety); put("gemOriginStatus", r.gemOriginStatus); put("gemShapeCut", r.gemShapeCut)
                put("measurements", r.measurements); put("stoneQuantities", r.stoneQuantities); put("weightBasis", r.weightBasis)
                put("totalGemWeightCt", r.totalGemWeightCt); put("settings", r.settings); put("surfaceFinishes", r.surfaceFinishes)
                put("platingCoatings", r.platingCoatings); put("constructionMethod", r.constructionMethod); put("decorativeTechniques", r.decorativeTechniques)
                put("claspsFindings", r.claspsFindings); put("grossWeightG", r.grossWeightG); put("estimatedNetMetalWeightG", r.estimatedNetMetalWeightG)
                put("observedSignatures", r.observedSignatures); put("condition", r.condition); put("damage", r.damage)
                put("repairsAlterations", r.repairsAlterations); put("historicalAssociation", r.historicalAssociation)
                put("userSuppliedProvenance", r.userSuppliedProvenance); put("additionalNotes", r.additionalNotes)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    private fun <T> JSONArray?.mapObj(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> mapper(getJSONObject(i)) }
    }

    private fun JSONArray?.toStrList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { i -> optString(i) }.filter { it.isNotBlank() }
    }
}
