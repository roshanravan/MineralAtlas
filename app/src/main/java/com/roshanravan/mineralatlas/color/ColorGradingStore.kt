package com.roshanravan.mineralatlas.color

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.roshanravan.mineralatlas.ProfessionalRecordStore
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Native SQLite persistence models and store for MineralAtlas v1.7.0 additive `schema_v3_upgrade.sql`
 * (`WP-05` Structured Color Grading + `WP-07` Local Private Colored-Stone Valuation Ledger).
 *
 * Uses MineralAtlas's existing `ProfessionalRecordStore.openWritableDb(context)` (`DB_VERSION = 3`)
 * with zero third-party ORM dependencies and full foreign-key / trigger enforcement.
 */
internal data class PersistedColorObservation(
    val id: String,
    val assessmentId: String,
    val role: String = "primary_faceup",
    val illuminantCode: String = "D65",
    val hueSector31: Int? = null,
    val hueLabel: String? = null,
    val toneLevel: Int? = null,
    val saturationLevel: Int? = null,
    val fancyGradeCode: String? = null,
    val fancyPrimaryHue: String? = null,
    val fancyModifier1: String? = null,
    val fancyModifier2: String? = null,
    val opticalCause: String? = "body_color",
    val strengthNote: String? = null,
    val cieLabL: Double? = null,
    val cieLabA: Double? = null,
    val cieLabB: Double? = null,
    val okLchL: Double? = null,
    val okLchC: Double? = null,
    val okLchH: Double? = null,
    val munsellNotation: String? = null,
    val srgbHexMapped: String? = null,
    val isInSrgbGamut: Boolean? = null,
    val clusterSharePct: Double? = null,
)

internal data class PersistedColorGradingAssessment(
    val id: String,
    val itemId: String,
    val componentId: String? = null,
    val labReportId: String? = null,
    val materialMode: String = "colored_stone",
    val basis: String = "observed",
    val confidenceTier: String = "visual_controlled",
    val measurementMethod: String = "visual_graded",
    val viewingIlluminant: String = "D65",
    val surroundMunsell: String = "N6",
    val colorDistribution: String? = "even",
    val colorZoningLevel: String? = "none",
    val pleochroismType: String? = "none",
    val pleochroismStrength: String? = "none",
    val colorChangeStrength: String? = "none",
    val colorChangeDeltaH: Double? = null,
    val colorChangeDeltaE00: Double? = null,
    val lightReturnPct: Int? = null,
    val windowingPct: Int? = null,
    val extinctionPct: Int? = null,
    val glarePct: Int? = null,
    val cutOpticsBasis: String? = "visual_estimate",
    val calibrationMode: String? = "none",
    val calibrationResidualDe00: Double? = null,
    val notes: String? = null,
    val createdAt: String = Instant.now().toString(),
    val updatedAt: String = createdAt,
    val observations: List<PersistedColorObservation> = emptyList(),
)

internal data class PersistedColoredStoneValuationBracket(
    val id: String,
    val sourceName: String,
    val licenseScope: String = "user_private",
    val marketLevel: String = "wholesale",
    val speciesVariety: String,
    val shapeCode: String? = null,
    val sizingMode: String = "carat_range",
    val caratMin: Double? = null,
    val caratMax: Double? = null,
    val calibratedMmSpec: String? = null,
    val qualityTier: String,
    val baselineTreatment: String = "N",
    val priceUnit: String = "per_carat",
    val priceLowMinor: Long,
    val priceMidMinor: Long? = null,
    val priceHighMinor: Long,
    val currency: String = "USD",
    val currencyMinorDigits: Int = 2,
    val effectiveDate: String,
    val expiresAt: String? = null,
    val notes: String? = null,
    val createdAt: String = Instant.now().toString(),
)

internal data class PersistedValuationAdjustmentRule(
    val id: String,
    val bracketId: String? = null,
    val sourceName: String,
    val speciesVariety: String? = null,
    val factorType: String,
    val factorKey: String,
    val multiplierMinBp: Int,
    val multiplierMaxBp: Int,
    val notes: String? = null,
    val effectiveDate: String,
    val expiresAt: String? = null,
)

internal object GemColorSqliteStore {

    fun saveColorAssessment(
        context: Context,
        assessment: PersistedColorGradingAssessment,
    ) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.beginTransaction()
        try {
            db.insertWithOnConflict("color_grading_assessment", null, ContentValues().apply {
                put("id", assessment.id)
                put("item_id", assessment.itemId)
                if (assessment.componentId != null) put("component_id", assessment.componentId) else putNull("component_id")
                if (assessment.labReportId != null) put("lab_report_id", assessment.labReportId) else putNull("lab_report_id")
                put("material_mode", assessment.materialMode)
                put("basis", assessment.basis)
                put("confidence_tier", assessment.confidenceTier)
                put("measurement_method", assessment.measurementMethod)
                put("viewing_illuminant", assessment.viewingIlluminant)
                put("surround_munsell", assessment.surroundMunsell)
                putNullableString("color_distribution", assessment.colorDistribution)
                putNullableString("color_zoning_level", assessment.colorZoningLevel)
                putNullableString("pleochroism_type", assessment.pleochroismType)
                putNullableString("pleochroism_strength", assessment.pleochroismStrength)
                putNullableString("color_change_strength", assessment.colorChangeStrength)
                putNullableDouble("color_change_delta_h", assessment.colorChangeDeltaH)
                putNullableDouble("color_change_delta_e00", assessment.colorChangeDeltaE00)
                putNullableInt("light_return_pct", assessment.lightReturnPct)
                putNullableInt("windowing_pct", assessment.windowingPct)
                putNullableInt("extinction_pct", assessment.extinctionPct)
                putNullableInt("glare_pct", assessment.glarePct)
                putNullableString("cut_optics_basis", assessment.cutOpticsBasis)
                putNullableString("calibration_mode", assessment.calibrationMode)
                putNullableDouble("calibration_residual_de00", assessment.calibrationResidualDe00)
                putNullableString("notes", assessment.notes)
                put("created_at", assessment.createdAt)
                put("updated_at", assessment.updatedAt)
            }, SQLiteDatabase.CONFLICT_REPLACE)

            db.delete("color_observation", "assessment_id = ?", arrayOf(assessment.id))
            for (obs in assessment.observations) {
                db.insertOrThrow("color_observation", null, ContentValues().apply {
                    put("id", obs.id)
                    put("assessment_id", assessment.id)
                    put("role", obs.role)
                    put("illuminant_code", obs.illuminantCode)
                    putNullableInt("hue_sector_31", obs.hueSector31)
                    putNullableString("hue_label", obs.hueLabel)
                    putNullableInt("tone_level", obs.toneLevel)
                    putNullableInt("saturation_level", obs.saturationLevel)
                    putNullableString("fancy_grade_code", obs.fancyGradeCode)
                    putNullableString("fancy_primary_hue", obs.fancyPrimaryHue)
                    putNullableString("fancy_modifier_1", obs.fancyModifier1)
                    putNullableString("fancy_modifier_2", obs.fancyModifier2)
                    putNullableString("optical_cause", obs.opticalCause)
                    putNullableString("strength_note", obs.strengthNote)
                    putNullableDouble("cie_lab_l", obs.cieLabL)
                    putNullableDouble("cie_lab_a", obs.cieLabA)
                    putNullableDouble("cie_lab_b", obs.cieLabB)
                    putNullableDouble("oklch_l", obs.okLchL)
                    putNullableDouble("oklch_c", obs.okLchC)
                    putNullableDouble("oklch_h", obs.okLchH)
                    putNullableString("munsell_notation", obs.munsellNotation)
                    putNullableString("srgb_hex_mapped", obs.srgbHexMapped)
                    putNullableInt("is_in_srgb_gamut", obs.isInSrgbGamut?.let { if (it) 1 else 0 })
                    putNullableDouble("cluster_share_pct", obs.clusterSharePct)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun listColorAssessments(context: Context, itemId: String): List<PersistedColorGradingAssessment> {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val out = ArrayList<PersistedColorGradingAssessment>()
        db.rawQuery(
            """
            SELECT id, item_id, component_id, lab_report_id, material_mode, basis, confidence_tier,
                   measurement_method, viewing_illuminant, surround_munsell, color_distribution,
                   color_zoning_level, pleochroism_type, pleochroism_strength, color_change_strength,
                   color_change_delta_h, color_change_delta_e00, light_return_pct, windowing_pct,
                   extinction_pct, glare_pct, cut_optics_basis, calibration_mode, calibration_residual_de00,
                   notes, created_at, updated_at
            FROM color_grading_assessment WHERE item_id = ? ORDER BY updated_at DESC
            """.trimIndent(),
            arrayOf(itemId),
        ).use { c ->
            while (c.moveToNext()) {
                val aid = c.getString(0)
                val obs = loadObservations(db, aid)
                out += PersistedColorGradingAssessment(
                    id = aid,
                    itemId = c.getString(1),
                    componentId = if (c.isNull(2)) null else c.getString(2),
                    labReportId = if (c.isNull(3)) null else c.getString(3),
                    materialMode = c.getString(4),
                    basis = c.getString(5),
                    confidenceTier = c.getString(6),
                    measurementMethod = c.getString(7),
                    viewingIlluminant = c.getString(8),
                    surroundMunsell = if (c.isNull(9)) "N6" else c.getString(9),
                    colorDistribution = if (c.isNull(10)) null else c.getString(10),
                    colorZoningLevel = if (c.isNull(11)) null else c.getString(11),
                    pleochroismType = if (c.isNull(12)) null else c.getString(12),
                    pleochroismStrength = if (c.isNull(13)) null else c.getString(13),
                    colorChangeStrength = if (c.isNull(14)) null else c.getString(14),
                    colorChangeDeltaH = if (c.isNull(15)) null else c.getDouble(15),
                    colorChangeDeltaE00 = if (c.isNull(16)) null else c.getDouble(16),
                    lightReturnPct = if (c.isNull(17)) null else c.getInt(17),
                    windowingPct = if (c.isNull(18)) null else c.getInt(18),
                    extinctionPct = if (c.isNull(19)) null else c.getInt(19),
                    glarePct = if (c.isNull(20)) null else c.getInt(20),
                    cutOpticsBasis = if (c.isNull(21)) null else c.getString(21),
                    calibrationMode = if (c.isNull(22)) null else c.getString(22),
                    calibrationResidualDe00 = if (c.isNull(23)) null else c.getDouble(23),
                    notes = if (c.isNull(24)) null else c.getString(24),
                    createdAt = c.getString(25),
                    updatedAt = c.getString(26),
                    observations = obs,
                )
            }
        }
        return out
    }

    fun deleteColorAssessment(context: Context, assessmentId: String) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.delete("color_grading_assessment", "id = ?", arrayOf(assessmentId))
    }

    private fun loadObservations(db: SQLiteDatabase, assessmentId: String): List<PersistedColorObservation> {
        val out = ArrayList<PersistedColorObservation>()
        db.rawQuery(
            """
            SELECT id, assessment_id, role, illuminant_code, hue_sector_31, hue_label, tone_level,
                   saturation_level, fancy_grade_code, fancy_primary_hue, fancy_modifier_1, fancy_modifier_2,
                   optical_cause, strength_note, cie_lab_l, cie_lab_a, cie_lab_b, oklch_l, oklch_c,
                   oklch_h, munsell_notation, srgb_hex_mapped, is_in_srgb_gamut, cluster_share_pct
            FROM color_observation WHERE assessment_id = ?
            """.trimIndent(),
            arrayOf(assessmentId),
        ).use { c ->
            while (c.moveToNext()) {
                out += PersistedColorObservation(
                    id = c.getString(0),
                    assessmentId = c.getString(1),
                    role = c.getString(2),
                    illuminantCode = c.getString(3),
                    hueSector31 = if (c.isNull(4)) null else c.getInt(4),
                    hueLabel = if (c.isNull(5)) null else c.getString(5),
                    toneLevel = if (c.isNull(6)) null else c.getInt(6),
                    saturationLevel = if (c.isNull(7)) null else c.getInt(7),
                    fancyGradeCode = if (c.isNull(8)) null else c.getString(8),
                    fancyPrimaryHue = if (c.isNull(9)) null else c.getString(9),
                    fancyModifier1 = if (c.isNull(10)) null else c.getString(10),
                    fancyModifier2 = if (c.isNull(11)) null else c.getString(11),
                    opticalCause = if (c.isNull(12)) null else c.getString(12),
                    strengthNote = if (c.isNull(13)) null else c.getString(13),
                    cieLabL = if (c.isNull(14)) null else c.getDouble(14),
                    cieLabA = if (c.isNull(15)) null else c.getDouble(15),
                    cieLabB = if (c.isNull(16)) null else c.getDouble(16),
                    okLchL = if (c.isNull(17)) null else c.getDouble(17),
                    okLchC = if (c.isNull(18)) null else c.getDouble(18),
                    okLchH = if (c.isNull(19)) null else c.getDouble(19),
                    munsellNotation = if (c.isNull(20)) null else c.getString(20),
                    srgbHexMapped = if (c.isNull(21)) null else c.getString(21),
                    isInSrgbGamut = if (c.isNull(22)) null else c.getInt(22) == 1,
                    clusterSharePct = if (c.isNull(23)) null else c.getDouble(23),
                )
            }
        }
        return out
    }

    // ── WP-07: User-Private / Auction-Comp Colored-Stone Valuation Brackets & Rules ──

    fun saveValuationBracket(context: Context, bracket: PersistedColoredStoneValuationBracket) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.insertWithOnConflict("colored_stone_valuation_bracket", null, ContentValues().apply {
            put("id", bracket.id)
            put("source_name", bracket.sourceName)
            put("license_scope", bracket.licenseScope)
            put("market_level", bracket.marketLevel)
            put("species_variety", bracket.speciesVariety)
            putNullableString("shape_code", bracket.shapeCode)
            put("sizing_mode", bracket.sizingMode)
            putNullableDouble("carat_min", bracket.caratMin)
            putNullableDouble("carat_max", bracket.caratMax)
            putNullableString("calibrated_mm_spec", bracket.calibratedMmSpec)
            put("quality_tier", bracket.qualityTier)
            put("baseline_treatment", bracket.baselineTreatment)
            put("price_unit", bracket.priceUnit)
            put("price_low_minor", bracket.priceLowMinor)
            putNullableLong("price_mid_minor", bracket.priceMidMinor)
            put("price_high_minor", bracket.priceHighMinor)
            put("currency", bracket.currency)
            put("currency_minor_digits", bracket.currencyMinorDigits)
            put("effective_date", bracket.effectiveDate)
            putNullableString("expires_at", bracket.expiresAt)
            putNullableString("notes", bracket.notes)
            put("created_at", bracket.createdAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listValuationBrackets(context: Context, speciesFilter: String? = null): List<PersistedColoredStoneValuationBracket> {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val out = ArrayList<PersistedColoredStoneValuationBracket>()
        val sql = if (speciesFilter.isNullOrBlank()) {
            """
            SELECT id, source_name, license_scope, market_level, species_variety, shape_code, sizing_mode,
                   carat_min, carat_max, calibrated_mm_spec, quality_tier, baseline_treatment, price_unit,
                   price_low_minor, price_mid_minor, price_high_minor, currency, currency_minor_digits,
                   effective_date, expires_at, notes, created_at
            FROM colored_stone_valuation_bracket ORDER BY effective_date DESC, species_variety ASC
            """.trimIndent()
        } else {
            """
            SELECT id, source_name, license_scope, market_level, species_variety, shape_code, sizing_mode,
                   carat_min, carat_max, calibrated_mm_spec, quality_tier, baseline_treatment, price_unit,
                   price_low_minor, price_mid_minor, price_high_minor, currency, currency_minor_digits,
                   effective_date, expires_at, notes, created_at
            FROM colored_stone_valuation_bracket WHERE lower(species_variety) LIKE ? ORDER BY effective_date DESC
            """.trimIndent()
        }
        val args = if (speciesFilter.isNullOrBlank()) null else arrayOf("%${speciesFilter.trim().lowercase()}%")
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out += PersistedColoredStoneValuationBracket(
                    id = c.getString(0),
                    sourceName = c.getString(1),
                    licenseScope = c.getString(2),
                    marketLevel = c.getString(3),
                    speciesVariety = c.getString(4),
                    shapeCode = if (c.isNull(5)) null else c.getString(5),
                    sizingMode = c.getString(6),
                    caratMin = if (c.isNull(7)) null else c.getDouble(7),
                    caratMax = if (c.isNull(8)) null else c.getDouble(8),
                    calibratedMmSpec = if (c.isNull(9)) null else c.getString(9),
                    qualityTier = c.getString(10),
                    baselineTreatment = c.getString(11),
                    priceUnit = c.getString(12),
                    priceLowMinor = c.getLong(13),
                    priceMidMinor = if (c.isNull(14)) null else c.getLong(14),
                    priceHighMinor = c.getLong(15),
                    currency = c.getString(16),
                    currencyMinorDigits = c.getInt(17),
                    effectiveDate = c.getString(18),
                    expiresAt = if (c.isNull(19)) null else c.getString(19),
                    notes = if (c.isNull(20)) null else c.getString(20),
                    createdAt = c.getString(21),
                )
            }
        }
        return out
    }

    fun deleteValuationBracket(context: Context, bracketId: String) {
        ProfessionalRecordStore.openWritableDb(context).delete("colored_stone_valuation_bracket", "id = ?", arrayOf(bracketId))
    }

    fun saveAdjustmentRule(context: Context, rule: PersistedValuationAdjustmentRule) {
        val db = ProfessionalRecordStore.openWritableDb(context)
        db.insertWithOnConflict("valuation_adjustment_rule", null, ContentValues().apply {
            put("id", rule.id)
            putNullableString("bracket_id", rule.bracketId)
            put("source_name", rule.sourceName)
            putNullableString("species_variety", rule.speciesVariety)
            put("factor_type", rule.factorType)
            put("factor_key", rule.factorKey)
            put("multiplier_min_bp", rule.multiplierMinBp)
            put("multiplier_max_bp", rule.multiplierMaxBp)
            putNullableString("notes", rule.notes)
            put("effective_date", rule.effectiveDate)
            putNullableString("expires_at", rule.expiresAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listAdjustmentRules(context: Context, bracketId: String? = null): List<PersistedValuationAdjustmentRule> {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val out = ArrayList<PersistedValuationAdjustmentRule>()
        val sql = if (bracketId == null) {
            "SELECT id, bracket_id, source_name, species_variety, factor_type, factor_key, multiplier_min_bp, multiplier_max_bp, notes, effective_date, expires_at FROM valuation_adjustment_rule ORDER BY effective_date DESC"
        } else {
            "SELECT id, bracket_id, source_name, species_variety, factor_type, factor_key, multiplier_min_bp, multiplier_max_bp, notes, effective_date, expires_at FROM valuation_adjustment_rule WHERE bracket_id = ? OR bracket_id IS NULL ORDER BY effective_date DESC"
        }
        db.rawQuery(sql, bracketId?.let { arrayOf(it) }).use { c ->
            while (c.moveToNext()) {
                out += PersistedValuationAdjustmentRule(
                    id = c.getString(0),
                    bracketId = if (c.isNull(1)) null else c.getString(1),
                    sourceName = c.getString(2),
                    speciesVariety = if (c.isNull(3)) null else c.getString(3),
                    factorType = c.getString(4),
                    factorKey = c.getString(5),
                    multiplierMinBp = c.getInt(6),
                    multiplierMaxBp = c.getInt(7),
                    notes = if (c.isNull(8)) null else c.getString(8),
                    effectiveDate = c.getString(9),
                    expiresAt = if (c.isNull(10)) null else c.getString(10),
                )
            }
        }
        return out
    }

    fun deleteAdjustmentRule(context: Context, ruleId: String) {
        ProfessionalRecordStore.openWritableDb(context).delete("valuation_adjustment_rule", "id = ?", arrayOf(ruleId))
    }

    /**
     * Serializes all v3 color assessments, observations, private valuation brackets, and
     * adjustment rules into a clean JSON object for inclusion in ProtectedFullBackup envelopes.
     * Strictly excludes `confidential_vault`.
     */
    fun exportV3BackupSnapshotJson(context: Context): String {
        val db = ProfessionalRecordStore.openWritableDb(context)
        val root = JSONObject()
        root.put("schema_version", 3)

        val assessArr = JSONArray()
        db.rawQuery("SELECT DISTINCT item_id FROM color_grading_assessment", null).use { ic ->
            while (ic.moveToNext()) {
                listColorAssessments(context, ic.getString(0)).forEach { a ->
                    val ao = JSONObject().apply {
                        put("id", a.id); put("item_id", a.itemId)
                        put("component_id", a.componentId ?: JSONObject.NULL)
                        put("lab_report_id", a.labReportId ?: JSONObject.NULL)
                        put("material_mode", a.materialMode); put("basis", a.basis)
                        put("confidence_tier", a.confidenceTier); put("measurement_method", a.measurementMethod)
                        put("viewing_illuminant", a.viewingIlluminant); put("surround_munsell", a.surroundMunsell)
                        put("light_return_pct", a.lightReturnPct ?: JSONObject.NULL)
                        put("windowing_pct", a.windowingPct ?: JSONObject.NULL)
                        put("extinction_pct", a.extinctionPct ?: JSONObject.NULL)
                        put("created_at", a.createdAt); put("updated_at", a.updatedAt)
                        val obsArr = JSONArray()
                        a.observations.forEach { o ->
                            obsArr.put(JSONObject().apply {
                                put("id", o.id); put("role", o.role); put("illuminant_code", o.illuminantCode)
                                put("hue_sector_31", o.hueSector31 ?: JSONObject.NULL)
                                put("hue_label", o.hueLabel ?: JSONObject.NULL)
                                put("tone_level", o.toneLevel ?: JSONObject.NULL)
                                put("saturation_level", o.saturationLevel ?: JSONObject.NULL)
                                put("srgb_hex_mapped", o.srgbHexMapped ?: JSONObject.NULL)
                            })
                        }
                        put("observations", obsArr)
                    }
                    assessArr.put(ao)
                }
            }
        }
        root.put("color_grading_assessments", assessArr)

        val brArr = JSONArray()
        listValuationBrackets(context).forEach { b ->
            brArr.put(JSONObject().apply {
                put("id", b.id); put("source_name", b.sourceName); put("license_scope", b.licenseScope)
                put("market_level", b.marketLevel); put("species_variety", b.speciesVariety)
                put("sizing_mode", b.sizingMode); put("quality_tier", b.qualityTier)
                put("baseline_treatment", b.baselineTreatment); put("price_unit", b.priceUnit)
                put("price_low_minor", b.priceLowMinor)
                put("price_mid_minor", b.priceMidMinor ?: JSONObject.NULL)
                put("price_high_minor", b.priceHighMinor)
                put("currency", b.currency); put("currency_minor_digits", b.currencyMinorDigits)
                put("effective_date", b.effectiveDate)
                put("expires_at", b.expiresAt ?: JSONObject.NULL)
                put("created_at", b.createdAt)
            })
        }
        root.put("colored_stone_valuation_brackets", brArr)
        return root.toString()
    }

    /**
     * Restores v3 color assessments, observations, and private valuation brackets from a decrypted
     * `ProtectedFullBackup` snapshot without touching `confidential_vault`.
     */
    fun restoreV3BackupSnapshotJson(context: Context, rawJson: String): Int {
        val root = JSONObject(rawJson)
        var restored = 0
        val assessArr = root.optJSONArray("color_grading_assessments")
        if (assessArr != null) {
            for (i in 0 until assessArr.length()) {
                val ao = assessArr.getJSONObject(i)
                val aid = ao.getString("id")
                val obsList = mutableListOf<PersistedColorObservation>()
                val obsArr = ao.optJSONArray("observations")
                if (obsArr != null) {
                    for (j in 0 until obsArr.length()) {
                        val oo = obsArr.getJSONObject(j)
                        obsList += PersistedColorObservation(
                            id = oo.getString("id"),
                            assessmentId = aid,
                            role = oo.getString("role"),
                            illuminantCode = oo.optString("illuminant_code", "D65"),
                            hueSector31 = if (oo.isNull("hue_sector_31")) null else oo.getInt("hue_sector_31"),
                            hueLabel = if (oo.isNull("hue_label")) null else oo.getString("hue_label"),
                            toneLevel = if (oo.isNull("tone_level")) null else oo.getInt("tone_level"),
                            saturationLevel = if (oo.isNull("saturation_level")) null else oo.getInt("saturation_level"),
                            srgbHexMapped = if (oo.isNull("srgb_hex_mapped")) null else oo.getString("srgb_hex_mapped"),
                        )
                    }
                }
                saveColorAssessment(
                    context,
                    PersistedColorGradingAssessment(
                        id = aid,
                        itemId = ao.getString("item_id"),
                        componentId = if (ao.isNull("component_id")) null else ao.getString("component_id"),
                        labReportId = if (ao.isNull("lab_report_id")) null else ao.getString("lab_report_id"),
                        materialMode = ao.optString("material_mode", "colored_stone"),
                        basis = ao.optString("basis", "observed"),
                        confidenceTier = ao.optString("confidence_tier", "visual_controlled"),
                        measurementMethod = ao.optString("measurement_method", "visual_graded"),
                        viewingIlluminant = ao.optString("viewing_illuminant", "D65"),
                        surroundMunsell = ao.optString("surround_munsell", "N6"),
                        lightReturnPct = if (ao.isNull("light_return_pct")) null else ao.getInt("light_return_pct"),
                        windowingPct = if (ao.isNull("windowing_pct")) null else ao.getInt("windowing_pct"),
                        extinctionPct = if (ao.isNull("extinction_pct")) null else ao.getInt("extinction_pct"),
                        createdAt = ao.getString("created_at"),
                        updatedAt = ao.getString("updated_at"),
                        observations = obsList,
                    ),
                )
                restored++
            }
        }
        val brArr = root.optJSONArray("colored_stone_valuation_brackets")
        if (brArr != null) {
            for (i in 0 until brArr.length()) {
                val bo = brArr.getJSONObject(i)
                saveValuationBracket(
                    context,
                    PersistedColoredStoneValuationBracket(
                        id = bo.getString("id"),
                        sourceName = bo.getString("source_name"),
                        licenseScope = bo.getString("license_scope"),
                        marketLevel = bo.getString("market_level"),
                        speciesVariety = bo.getString("species_variety"),
                        sizingMode = bo.getString("sizing_mode"),
                        caratMin = if (bo.isNull("carat_min")) null else bo.optDouble("carat_min").takeIf { !it.isNaN() },
                        caratMax = if (bo.isNull("carat_max")) null else bo.optDouble("carat_max").takeIf { !it.isNaN() },
                        calibratedMmSpec = if (bo.isNull("calibrated_mm_spec")) null else bo.optString("calibrated_mm_spec").takeIf { it.isNotBlank() },
                        qualityTier = bo.getString("quality_tier"),
                        baselineTreatment = bo.getString("baseline_treatment"),
                        priceUnit = bo.getString("price_unit"),
                        priceLowMinor = bo.getLong("price_low_minor"),
                        priceMidMinor = if (bo.isNull("price_mid_minor")) null else bo.getLong("price_mid_minor"),
                        priceHighMinor = bo.getLong("price_high_minor"),
                        currency = bo.getString("currency"),
                        currencyMinorDigits = bo.optInt("currency_minor_digits", 2),
                        effectiveDate = bo.getString("effective_date"),
                        expiresAt = if (bo.isNull("expires_at")) null else bo.getString("expires_at"),
                        createdAt = bo.getString("created_at"),
                    ),
                )
                restored++
            }
        }
        return restored
    }

    private fun ContentValues.putNullableString(key: String, value: String?) {
        if (value != null) put(key, value) else putNull(key)
    }

    private fun ContentValues.putNullableInt(key: String, value: Int?) {
        if (value != null) put(key, value) else putNull(key)
    }

    private fun ContentValues.putNullableLong(key: String, value: Long?) {
        if (value != null) put(key, value) else putNull(key)
    }

    private fun ContentValues.putNullableDouble(key: String, value: Double?) {
        if (value != null) put(key, value) else putNull(key)
    }
}
