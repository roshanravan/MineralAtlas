package com.roshanravan.mineralatlas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android platform adapter for the Fancy Color Diamond Laboratory.
 *
 * - In Private Scientific Edition builds, opens the enriched read-only `assets/laboratories/diamonds.sqlite`
 *   database copied into `noBackupFilesDir`.
 * - In Standard Edition builds (where private assets are absent), cleanly returns
 *   `FancyDiamondEngine.buildPublicCoreDataset()` with zero restricted extracts or runtime errors.
 * - Persists offline user-saved descriptions and favorite IDs in local SharedPreferences.
 */
internal object FancyDiamondStore {
    private const val ASSET_PATH = "laboratories/diamonds.sqlite"
    private const val CACHE_FILE_NAME = "mineralatlas_diamonds_lab_v070.sqlite"
    private const val PREFS_NAME = "mineralatlas_fancy_diamond_lab"
    private const val KEY_SAVED_DESCRIPTIONS = "saved_descriptions_json"
    private const val KEY_FAVORITES = "favorite_ids"

    @Volatile
    private var cachedDataset: DiamondLabDataset? = null

    fun loadDataset(context: Context): DiamondLabDataset {
        cachedDataset?.let { return it }
        val loaded = tryLoadPrivateSqlite(context) ?: FancyDiamondEngine.buildPublicCoreDataset()
        cachedDataset = loaded
        return loaded
    }

    private fun tryLoadPrivateSqlite(context: Context): DiamondLabDataset? {
        val assetStream = runCatching { context.assets.open(ASSET_PATH) }.getOrNull() ?: return null
        val target = File(context.noBackupFilesDir, CACHE_FILE_NAME)
        val bytes = assetStream.use { it.readBytes() }
        if (!target.exists() || target.length() != bytes.size.toLong()) {
            target.writeBytes(bytes)
        }
        return runCatching { readFromSqliteFile(target.absolutePath) }.getOrNull()
    }

    internal fun readFromSqliteFile(dbPath: String): DiamondLabDataset {
        val db = SQLiteDatabase.openDatabase(dbPath, null, SQLiteDatabase.OPEN_READONLY)
        db.use { sqlite ->
            val sources = mutableMapOf<String, FancyDiamondSource>()
            sqlite.rawQuery("SELECT id, title, author, publisher, year, notes FROM source", null).use { c ->
                while (c.moveToNext()) {
                    val src = FancyDiamondSource(
                        id = c.getString(0),
                        title = c.getString(1),
                        author = c.getString(2),
                        publisher = c.getString(3),
                        year = c.getInt(4),
                        notes = c.getString(5),
                    )
                    sources[src.id] = src
                }
            }

            val hues = mutableListOf<DiamondHueSpec>()
            sqlite.rawQuery(
                """SELECT id, wheel_order, name, category, dominant_family, warmth, is_special,
                   modifier_role, valid_grades_json, dz_transition, low_sat_consolidation,
                   swatch_hex, notes, source_id, locator FROM hues ORDER BY wheel_order""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val gradesJson = JSONArray(c.getString(8))
                    val validGrades = List(gradesJson.length()) { gradesJson.getString(it) }
                    hues += DiamondHueSpec(
                        id = c.getString(0),
                        wheelOrder = c.getInt(1),
                        name = c.getString(2),
                        category = c.getString(3),
                        dominantFamily = c.getString(4),
                        warmth = c.getString(5),
                        isSpecial = c.getInt(6) == 1,
                        modifierRole = c.getString(7),
                        validGrades = validGrades,
                        dzTransition = c.getString(9),
                        lowSatConsolidation = c.getString(10),
                        swatchHex = c.getString(11),
                        notes = c.getString(12),
                        sourceId = c.getString(13),
                        locator = c.getString(14),
                    )
                }
            }

            val grades = mutableListOf<DiamondGradeTerm>()
            sqlite.rawQuery(
                """SELECT id, rank_order, name, tone_range, saturation_range,
                   applies_to_yellow, applies_to_blue_pink, applies_to_white_black,
                   notes, source_id, locator FROM grade_terms ORDER BY rank_order""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    grades += DiamondGradeTerm(
                        id = c.getString(0),
                        rankOrder = c.getInt(1),
                        name = c.getString(2),
                        toneRange = c.getString(3),
                        saturationRange = c.getString(4),
                        appliesToYellow = c.getInt(5) == 1,
                        appliesToBluePink = c.getInt(6) == 1,
                        appliesToWhiteBlack = c.getInt(7) == 1,
                        notes = c.getString(8),
                        sourceId = c.getString(9),
                        locator = c.getString(10),
                    )
                }
            }

            val gwNotations = mutableListOf<GemewizardNotationSpec>()
            sqlite.rawQuery(
                """SELECT id, code, full_description, dominant_hue, modifier_strength,
                   system_boundary_note, source_id, locator FROM gemewizard_notations""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    gwNotations += GemewizardNotationSpec(
                        id = c.getString(0),
                        code = c.getString(1),
                        fullDescription = c.getString(2),
                        dominantHue = c.getString(3),
                        modifierStrength = c.getString(4),
                        systemBoundaryNote = c.getString(5),
                        sourceId = c.getString(6),
                        locator = c.getString(7),
                    )
                }
            }

            val causes = mutableListOf<ColorCauseRecord>()
            sqlite.rawQuery(
                """SELECT id, name, defect_code, optical_mechanism, spectral_features,
                   typical_hues, diamond_types, luminescence, stability_notes,
                   source_id, locator FROM color_causes""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    causes += ColorCauseRecord(
                        id = c.getString(0),
                        name = c.getString(1),
                        defectCode = c.getString(2),
                        opticalMechanism = c.getString(3),
                        spectralFeatures = c.getString(4),
                        typicalHues = c.getString(5),
                        diamondTypes = c.getString(6),
                        luminescence = c.getString(7),
                        stabilityNotes = c.getString(8),
                        sourceId = c.getString(9),
                        locator = c.getString(10),
                    )
                }
            }

            val types = mutableListOf<DiamondTypeProfile>()
            sqlite.rawQuery(
                """SELECT id, type_code, parent_type, impurity_structure, ir_features,
                   swuv_transparency, electrical_conductivity, typical_colors,
                   rarity_note, source_id, locator FROM diamond_types""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    types += DiamondTypeProfile(
                        id = c.getString(0),
                        typeCode = c.getString(1),
                        parentType = c.getString(2),
                        impurityStructure = c.getString(3),
                        irFeatures = c.getString(4),
                        swuvTransparency = c.getString(5),
                        electricalConductivity = c.getString(6),
                        typicalColors = c.getString(7),
                        rarityNote = c.getString(8),
                        sourceId = c.getString(9),
                        locator = c.getString(10),
                    )
                }
            }

            val treatments = mutableListOf<TreatmentScreeningRecord>()
            sqlite.rawQuery(
                """SELECT id, process_name, category, target_colors, visual_microscopic_cues,
                   spectroscopic_lab_cues, reporting_policy, caution_note,
                   source_id, locator FROM treatments_screening""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    treatments += TreatmentScreeningRecord(
                        id = c.getString(0),
                        processName = c.getString(1),
                        category = c.getString(2),
                        targetColors = c.getString(3),
                        visualMicroscopicCues = c.getString(4),
                        spectroscopicLabCues = c.getString(5),
                        reportingPolicy = c.getString(6),
                        cautionNote = c.getString(7),
                        sourceId = c.getString(8),
                        locator = c.getString(9),
                    )
                }
            }

            val terminology = mutableListOf<DiamondTerminologyRecord>()
            sqlite.rawQuery(
                """SELECT id, term, classification, official_gia_equivalent, description,
                   trade_caution, source_id, locator FROM terminology""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    terminology += DiamondTerminologyRecord(
                        id = c.getString(0),
                        term = c.getString(1),
                        classification = c.getString(2),
                        officialGiaEquivalent = c.getString(3),
                        description = c.getString(4),
                        tradeCaution = c.getString(5),
                        sourceId = c.getString(6),
                        locator = c.getString(7),
                    )
                }
            }

            val seriesByStudy = mutableMapOf<String, MutableList<DiamondStudyPoint>>()
            sqlite.rawQuery(
                """SELECT study_id, series_name, metric_unit, label, display_order,
                   count_value, percent_value, sub_value_a, sub_label_a,
                   sub_value_b, sub_label_b, notes
                   FROM study_series ORDER BY study_id, series_name, display_order""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val studyId = c.getString(0)
                    seriesByStudy.getOrPut(studyId) { mutableListOf() } += DiamondStudyPoint(
                        seriesName = c.getString(1),
                        metricUnit = c.getString(2),
                        label = c.getString(3),
                        displayOrder = c.getInt(4),
                        countValue = if (c.isNull(5)) null else c.getInt(5),
                        percentValue = c.getDouble(6),
                        subValueA = if (c.isNull(7)) null else c.getInt(7),
                        subLabelA = c.getString(8),
                        subValueB = if (c.isNull(9)) null else c.getInt(9),
                        subLabelB = c.getString(10),
                        notes = c.getString(11),
                    )
                }
            }

            val studies = mutableListOf<DiamondStudySummary>()
            sqlite.rawQuery(
                "SELECT id, title, authors, year, sample_size, hue_focus, summary, source_id, locator FROM studies ORDER BY year",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    studies += DiamondStudySummary(
                        id = id,
                        title = c.getString(1),
                        authors = c.getString(2),
                        year = c.getInt(3),
                        sampleSize = c.getInt(4),
                        hueFocus = c.getString(5),
                        summary = c.getString(6),
                        sourceId = c.getString(7),
                        locator = c.getString(8),
                        series = seriesByStudy[id].orEmpty(),
                    )
                }
            }

            val notables = mutableListOf<NotableDiamondProfile>()
            sqlite.rawQuery(
                """SELECT id, name, weight_ct, gia_color_grade, diamond_type, cut_shape,
                   clarity_grade, notable_year, origin_provenance, scientific_highlights,
                   swatch_hex, source_id, locator FROM notable_diamonds ORDER BY weight_ct DESC""",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    notables += NotableDiamondProfile(
                        id = c.getString(0),
                        name = c.getString(1),
                        weightCt = c.getDouble(2),
                        giaColorGrade = c.getString(3),
                        diamondType = c.getString(4),
                        cutShape = c.getString(5),
                        clarityGrade = c.getString(6),
                        notableYear = c.getString(7),
                        originProvenance = c.getString(8),
                        scientificHighlights = c.getString(9),
                        swatchHex = c.getString(10),
                        sourceId = c.getString(11),
                        locator = c.getString(12),
                    )
                }
            }

            return DiamondLabDataset(
                isPrivateDatabase = true,
                sources = sources,
                hues = hues,
                gradeTerms = grades,
                gemewizardNotations = gwNotations,
                colorCauses = causes,
                diamondTypes = types,
                treatmentsScreening = treatments,
                terminology = terminology,
                studies = studies,
                notableDiamonds = notables,
            )
        }
    }

    fun toSourceReference(dataset: DiamondLabDataset, sourceId: String, locator: String? = null): SourceReferenceDetail {
        val src = dataset.sourceOf(sourceId)
        return SourceReferenceDetail(
            title = src?.title ?: "Fancy Color Diamond Laboratory Reference",
            authorOrInstitution = src?.author,
            publisher = src?.publisher,
            year = src?.year?.toString(),
            pageOrChart = locator?.takeIf(String::isNotBlank),
            applicabilityNotes = src?.notes,
            limitations = "Illustrative colors and reference notes are educational aids only; official color grading and origin determination require physical laboratory examination.",
        )
    }

    fun loadSavedDescriptions(context: Context): List<SavedDiamondDescription> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_DESCRIPTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                SavedDiamondDescription(
                    id = obj.getString("id"),
                    description = obj.getString("description"),
                    hueName = obj.getString("hueName"),
                    grade = obj.getString("grade"),
                    modifier = obj.optString("modifier").takeIf(String::isNotBlank),
                    distribution = obj.optString("distribution", UNKNOWN_STATE),
                    diamondType = obj.optString("diamondType", UNKNOWN_STATE),
                    notes = obj.optString("notes", ""),
                    createdEpochMs = obj.optLong("createdEpochMs", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDescription(context: Context, item: SavedDiamondDescription): List<SavedDiamondDescription> {
        val updated = (listOf(item) + loadSavedDescriptions(context).filterNot { it.id == item.id }).take(40)
        persistSavedDescriptions(context, updated)
        return updated
    }

    fun deleteDescription(context: Context, id: String): List<SavedDiamondDescription> {
        val updated = loadSavedDescriptions(context).filterNot { it.id == id }
        persistSavedDescriptions(context, updated)
        return updated
    }

    private fun persistSavedDescriptions(context: Context, items: List<SavedDiamondDescription>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("description", item.description)
                    put("hueName", item.hueName)
                    put("grade", item.grade)
                    put("modifier", item.modifier.orEmpty())
                    put("distribution", item.distribution)
                    put("diamondType", item.diamondType)
                    put("notes", item.notes)
                    put("createdEpochMs", item.createdEpochMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_DESCRIPTIONS, arr.toString())
            .apply()
    }

    fun loadFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet())
            ?.toSet()
            ?: emptySet()

    fun toggleFavorite(context: Context, itemId: String): Set<String> {
        val current = loadFavorites(context).toMutableSet()
        if (!current.add(itemId)) current.remove(itemId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAVORITES, current)
            .apply()
        return current
    }
}
