package com.roshanravan.mineralatlas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android platform adapter for the MineralAtlas Pearl Laboratory (v0.7.1).
 *
 * - In Private Scientific Edition builds, opens read-only `assets/laboratories/pearls.sqlite`
 *   copied into `noBackupFilesDir`.
 * - In Standard Edition builds, cleanly returns `PearlEngine.buildPublicCoreDataset()` with
 *   zero restricted extracts or runtime errors.
 * - Persists offline user Pearl Examinations & favorites in local SharedPreferences.
 */
internal object PearlStore {
    private const val ASSET_PATH = "laboratories/pearls.sqlite"
    private const val CACHE_FILE_NAME = "mineralatlas_pearls_lab_v071.sqlite"
    private const val PREFS_NAME = "mineralatlas_pearl_lab"
    private const val KEY_EXAMS = "saved_pearl_examinations_json"

    @Volatile
    private var cachedDataset: PearlLabDataset? = null

    fun loadDataset(context: Context): PearlLabDataset {
        cachedDataset?.let { return it }
        val loaded = tryLoadPrivateSqlite(context) ?: PearlEngine.buildPublicCoreDataset()
        cachedDataset = loaded
        return loaded
    }

    private fun tryLoadPrivateSqlite(context: Context): PearlLabDataset? {
        val stream = runCatching { context.assets.open(ASSET_PATH) }.getOrNull() ?: return null
        val target = File(context.noBackupFilesDir, CACHE_FILE_NAME)
        val bytes = stream.use { it.readBytes() }
        if (!target.exists() || target.length() != bytes.size.toLong()) {
            target.writeBytes(bytes)
        }
        return runCatching { readFromSqliteFile(target.absolutePath) }.getOrNull()
    }

    internal fun readFromSqliteFile(dbPath: String): PearlLabDataset {
        val db = SQLiteDatabase.openDatabase(dbPath, null, SQLiteDatabase.OPEN_READONLY)
        db.use { sqlite ->
            val sources = mutableMapOf<String, PearlSource>()
            sqlite.rawQuery("SELECT id, title, author, publisher, year, notes FROM source", null).use { c ->
                while (c.moveToNext()) {
                    val s = PearlSource(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4), c.getString(5))
                    sources[s.id] = s
                }
            }

            val hues = mutableListOf<PearlHueSpec>()
            sqlite.rawQuery(
                "SELECT id, wheel_order, name, hue_group, is_neutral, is_near_neutral, swatch_hex, notes, source_id, locator FROM pearl_hues ORDER BY wheel_order",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    hues += PearlHueSpec(
                        id = c.getString(0), wheelOrder = c.getInt(1), name = c.getString(2),
                        hueGroup = c.getString(3), isNeutral = c.getInt(4) == 1, isNearNeutral = c.getInt(5) == 1,
                        swatchHex = c.getString(6), notes = c.getString(7), sourceId = c.getString(8), locator = c.getString(9),
                    )
                }
            }

            val overtones = mutableListOf<PearlOvertoneSpec>()
            sqlite.rawQuery(
                "SELECT id, name, tone_group, swatch_hex, description, source_id, locator FROM pearl_overtones",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    overtones += PearlOvertoneSpec(
                        id = c.getString(0), name = c.getString(1), toneGroup = c.getString(2),
                        swatchHex = c.getString(3), description = c.getString(4), sourceId = c.getString(5), locator = c.getString(6),
                    )
                }
            }

            val valueFactors = mutableListOf<PearlValueFactorRecord>()
            sqlite.rawQuery(
                "SELECT id, factor_order, factor_name, category, grade_term, grade_rank, definition, observation_protocol, source_id, locator FROM value_factors ORDER BY factor_order, grade_rank",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    valueFactors += PearlValueFactorRecord(
                        id = c.getString(0), factorOrder = c.getInt(1), factorName = c.getString(2),
                        category = c.getString(3), gradeTerm = c.getString(4), gradeRank = c.getInt(5),
                        definition = c.getString(6), observationProtocol = c.getString(7), sourceId = c.getString(8), locator = c.getString(9),
                    )
                }
            }

            val shapes = mutableListOf<PearlShapeSpec>()
            sqlite.rawQuery(
                "SELECT id, display_order, name, shape_group, is_official_gia, measurement_axes, volume_model, description, source_id, locator FROM pearl_shapes ORDER BY display_order",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    shapes += PearlShapeSpec(
                        id = c.getString(0), displayOrder = c.getInt(1), name = c.getString(2),
                        shapeGroup = c.getString(3), isOfficialGia = c.getInt(4) == 1,
                        measurementAxes = c.getString(5), volumeModel = c.getString(6),
                        description = c.getString(7), sourceId = c.getString(8), locator = c.getString(9),
                    )
                }
            }

            val species = mutableListOf<PearlSpeciesProfile>()
            sqlite.rawQuery(
                "SELECT id, common_type, scientific_name, common_mollusk, habitat_water, nucleation_method, typical_size_mm, typical_colors, key_regions, nacreous, notes, source_id, locator FROM mollusk_species",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    species += PearlSpeciesProfile(
                        id = c.getString(0), commonType = c.getString(1), scientificName = c.getString(2),
                        commonMollusk = c.getString(3), habitatWater = c.getString(4), nucleationMethod = c.getString(5),
                        typicalSizeMm = c.getString(6), typicalColors = c.getString(7), keyRegions = c.getString(8),
                        isNacreous = c.getInt(9) == 1, notes = c.getString(10), sourceId = c.getString(11), locator = c.getString(12),
                    )
                }
            }

            val treatments = mutableListOf<PearlTreatmentTestingRecord>()
            sqlite.rawQuery(
                "SELECT id, name, category, target_pearls, visual_cues, lab_testing_cues, disclosure_notes, source_id, locator FROM treatments_testing",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    treatments += PearlTreatmentTestingRecord(
                        id = c.getString(0), name = c.getString(1), category = c.getString(2),
                        targetPearls = c.getString(3), visualCues = c.getString(4), labTestingCues = c.getString(5),
                        disclosureNotes = c.getString(6), sourceId = c.getString(7), locator = c.getString(8),
                    )
                }
            }

            val strands = mutableListOf<PearlStrandStandard>()
            sqlite.rawQuery(
                "SELECT id, style_name, length_inches, length_cm, typical_use, notes, source_id, locator FROM strand_standards",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    strands += PearlStrandStandard(
                        id = c.getString(0), styleName = c.getString(1), lengthInches = c.getString(2),
                        lengthCm = c.getString(3), typicalUse = c.getString(4), notes = c.getString(5),
                        sourceId = c.getString(6), locator = c.getString(7),
                    )
                }
            }

            val terminology = mutableListOf<PearlTerminologyEntry>()
            sqlite.rawQuery(
                "SELECT id, term, category, definition, source_id, locator FROM pearl_terminology",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    terminology += PearlTerminologyEntry(
                        id = c.getString(0), term = c.getString(1), category = c.getString(2),
                        definition = c.getString(3), sourceId = c.getString(4), locator = c.getString(5),
                    )
                }
            }

            val seriesByStudy = mutableMapOf<String, MutableList<PearlStudyPoint>>()
            sqlite.rawQuery(
                "SELECT study_id, series_name, metric_unit, label, display_order, count_value, numeric_value, notes FROM pearl_study_series ORDER BY study_id, series_name, display_order",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    seriesByStudy.getOrPut(c.getString(0)) { mutableListOf() } += PearlStudyPoint(
                        seriesName = c.getString(1), metricUnit = c.getString(2), label = c.getString(3),
                        displayOrder = c.getInt(4), countValue = if (c.isNull(5)) null else c.getInt(5),
                        numericValue = c.getDouble(6), notes = c.getString(7),
                    )
                }
            }

            val studies = mutableListOf<PearlStudySummary>()
            sqlite.rawQuery(
                "SELECT id, title, authors, year, sample_size, summary, source_id, locator FROM pearl_studies ORDER BY year",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    studies += PearlStudySummary(
                        id = id, title = c.getString(1), authors = c.getString(2), year = c.getInt(3),
                        sampleSize = c.getInt(4), summary = c.getString(5), sourceId = c.getString(6),
                        locator = c.getString(7), series = seriesByStudy[id].orEmpty(),
                    )
                }
            }

            return PearlLabDataset(
                isPrivateDatabase = true,
                sources = sources,
                hues = hues,
                overtones = overtones,
                valueFactors = valueFactors,
                shapes = shapes,
                species = species,
                treatmentsTesting = treatments,
                strandStandards = strands,
                terminology = terminology,
                studies = studies,
            )
        }
    }

    fun toSourceReference(dataset: PearlLabDataset, sourceId: String, locator: String? = null): SourceReferenceDetail {
        val src = dataset.sourceOf(sourceId)
        return SourceReferenceDetail(
            title = src?.title ?: "Pearl Laboratory Scientific Reference",
            authorOrInstitution = src?.author,
            publisher = src?.publisher,
            year = src?.year?.toString(),
            pageOrChart = locator?.takeIf(String::isNotBlank),
            applicabilityNotes = src?.notes,
            limitations = "Illustrative visuals and geometric estimates are educational examination aids; definitive natural/cultured origin and treatment determinations require gemological laboratory testing.",
        )
    }

    fun loadExaminations(context: Context): List<PearlExaminationRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_EXAMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PearlExaminationRecord(
                    id = o.getString("id"),
                    title = o.optString("title", "Pearl Examination"),
                    itemFormat = PearlItemFormat.entries.firstOrNull { it.name == o.optString("itemFormat") } ?: PearlItemFormat.Individual,
                    reportedType = o.optString("reportedType", PEARL_UNKNOWN),
                    originVerification = o.optString("originVerification", PearlEngine.ORIGIN_VERIFICATION_CHOICES.first()),
                    treatmentStatus = o.optString("treatmentStatus", PearlEngine.TREATMENT_STATUS_CHOICES.first()),
                    sizeText = o.optString("sizeText", ""),
                    shape = o.optString("shape", PEARL_NOT_EXAMINED),
                    circledModifier = o.optBoolean("circledModifier", false),
                    bodycolor = o.optString("bodycolor", "White"),
                    overtone = o.optString("overtone", "None (Bodycolor Only)"),
                    orient = o.optString("orient", PEARL_NOT_EXAMINED),
                    luster = o.optString("luster", PEARL_NOT_EXAMINED),
                    surface = o.optString("surface", PEARL_NOT_EXAMINED),
                    nacreScale = PearlNacreScale.entries.firstOrNull { it.name == o.optString("nacreScale") } ?: PearlNacreScale.Gia2025,
                    nacre = o.optString("nacre", PEARL_NOT_EXAMINED),
                    matching = o.optString("matching", PEARL_NOT_APPLICABLE),
                    measuredWeightText = o.optString("measuredWeightText", ""),
                    notes = o.optString("notes", ""),
                    createdEpochMs = o.optLong("createdEpochMs", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveExamination(context: Context, record: PearlExaminationRecord): List<PearlExaminationRecord> {
        val updated = (listOf(record) + loadExaminations(context).filterNot { it.id == record.id }).take(50)
        persistExaminations(context, updated)
        return updated
    }

    fun deleteExamination(context: Context, id: String): List<PearlExaminationRecord> {
        val updated = loadExaminations(context).filterNot { it.id == id }
        persistExaminations(context, updated)
        return updated
    }

    private fun persistExaminations(context: Context, items: List<PearlExaminationRecord>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("itemFormat", r.itemFormat.name)
                    put("reportedType", r.reportedType)
                    put("originVerification", r.originVerification)
                    put("treatmentStatus", r.treatmentStatus)
                    put("sizeText", r.sizeText)
                    put("shape", r.shape)
                    put("circledModifier", r.circledModifier)
                    put("bodycolor", r.bodycolor)
                    put("overtone", r.overtone)
                    put("orient", r.orient)
                    put("luster", r.luster)
                    put("surface", r.surface)
                    put("nacreScale", r.nacreScale.name)
                    put("nacre", r.nacre)
                    put("matching", r.matching)
                    put("measuredWeightText", r.measuredWeightText)
                    put("notes", r.notes)
                    put("createdEpochMs", r.createdEpochMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXAMS, arr.toString())
            .apply()
    }
}
