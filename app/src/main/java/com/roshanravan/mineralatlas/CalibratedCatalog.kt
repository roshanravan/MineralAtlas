package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONObject
import java.io.FileNotFoundException
import kotlin.math.abs

internal enum class CuttingType(val label: String) {
    Faceted("Faceted"),
    Cabochon("Cabochon"),
    DoubleCabochon("Double cabochon"),
    RoseCut("Rose cut");

    companion object {
        fun fromKey(key: String?): CuttingType = entries.firstOrNull { it.name.equals(key, true) } ?: Faceted
    }
}

internal enum class CommercialSizeCategory(val label: String) {
    MicroMelee("Micro-melee"),
    Melee("Melee"),
    SmallAccent("Small accent"),
    StandardCalibrated("Standard calibrated"),
    LargerCalibrated("Larger calibrated"),
    MatchedPairs("Matched pairs"),
    LayoutSuite("Layouts & suites"),
    Specialty("Specialty");

    companion object {
        fun fromKey(key: String?): CommercialSizeCategory = entries.firstOrNull { it.name.equals(key, true) } ?: StandardCalibrated
    }
}

internal enum class AvailabilityEvidence(val label: String) {
    MultiIndependentCatalog("Multiple independent commercial catalogs"),
    WholesaleStandardCatalog("Wholesale standard catalog"),
    MountingCatalog("Standard jewelry mounting catalog"),
    SpecialOrderCustom("Special-order / custom-cut"),
    PublishedWeightTableOnly("Published weight-reference table"),
    CalculatedOnly("Scientific calculation only"),
    Unverified("Unverified");

    companion object {
        fun fromKey(key: String?): AvailabilityEvidence = entries.firstOrNull { it.name.equals(key, true) } ?: Unverified
    }
}

internal data class CalibratedSourceRecord(
    val id: String,
    val title: String,
    val authorOrInstitution: String,
    val publisher: String,
    val year: String,
    val sourceDate: String,
    val url: String?,
    val sourceType: String,
    val syndicatedGroup: String?,
    val licensingStatus: String,
    val limitations: String,
) {
    fun toReferenceDetail(extraNote: String? = null): SourceReferenceDetail = SourceReferenceDetail(
        title = title,
        authorOrInstitution = authorOrInstitution.ifBlank { null },
        publisher = publisher.ifBlank { null },
        year = year.ifBlank { null },
        sourceId = id,
        applicabilityNotes = listOfNotNull(
            extraNote?.takeIf(String::isNotBlank),
            "Audit date: $sourceDate",
            syndicatedGroup?.let { "Syndicated trade-chart family ($it); not counted as an independent confirmation where identical." },
        ).joinToString(" · "),
        limitations = limitations.ifBlank { null },
        sourceUrl = url?.takeIf(String::isNotBlank),
        licensingInfo = licensingStatus.ifBlank { null },
    )
}

internal data class CalibratedGemstoneEntry(
    val id: String,
    val name: String,
    val species: String,
    val variety: String,
    val originKind: String,
    val sgLow: Double?,
    val sgHigh: Double?,
    val aliases: List<String>,
) {
    val representativeSg: Double?
        get() = if (sgLow != null && sgHigh != null) (sgLow + sgHigh) / 2.0 else sgLow ?: sgHigh

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return "$name $species $variety $originKind ${aliases.joinToString(" ")}".lowercase().contains(q)
    }
}

internal data class CalibratedWeightObservation(
    val carats: Double,
    val sourceId: String,
    val referenceType: String,
    val conditions: String?,
    val flaggedNote: String?,
)

internal data class CalibratedSizeRecord(
    val id: String,
    val gemstoneId: String,
    val gemstoneName: String,
    val species: String,
    val variety: String,
    val originKind: String,
    val outlineShape: String,
    val cuttingStyle: String,
    val cuttingType: CuttingType,
    val lengthMm: Double,
    val widthMm: Double,
    val diameterMm: Double?,
    val depthMm: Double?,
    val toleranceMm: Double?,
    val toleranceNote: String?,
    val sgLow: Double?,
    val sgHigh: Double?,
    val commercialCategory: CommercialSizeCategory,
    val evidenceClass: AvailabilityEvidence,
    val publishedObservations: List<CalibratedWeightObservation>,
    val sourceIds: List<String>,
    val estimatorCutName: String?,
    val assumedDepthPercent: Double?,
    val conflictFlag: Boolean,
    val conflictNote: String?,
    val reviewStatus: String,
    val aliases: List<String>,
) {
    val isRound: Boolean get() = outlineShape.equals("Round", true)
    val representativeSg: Double?
        get() = if (sgLow != null && sgHigh != null) (sgLow + sgHigh) / 2.0 else sgLow ?: sgHigh
    val estimatorCut: EstimatorCut?
        get() = estimatorCutName?.let { n -> EstimatorCut.entries.firstOrNull { it.name == n } }

    fun dimensionLabel(): String = if (isRound) "${formatMm(lengthMm)} mm" else "${formatMm(lengthMm)} × ${formatMm(widthMm)} mm"

    fun publishedRange(): Pair<Double, Double>? {
        if (publishedObservations.isEmpty()) return null
        val min = publishedObservations.minOf { it.carats }
        val max = publishedObservations.maxOf { it.carats }
        return min to max
    }

    fun referenceDetails(sourcesById: Map<String, CalibratedSourceRecord>): List<SourceReferenceDetail> = buildList {
        val obsBySource = publishedObservations.groupBy { it.sourceId }
        sourceIds.forEach { sid ->
            val src = sourcesById[sid]
            val obsList = obsBySource[sid].orEmpty()
            val obsNote = obsList.joinToString("; ") { o ->
                val base = "${formatCarats(o.carats)} ct"
                listOfNotNull(base, o.conditions, o.flaggedNote).joinToString(" · ")
            }.ifBlank { null }
            val extra = listOfNotNull(
                obsNote,
                toleranceNote,
                conflictNote?.takeIf { conflictFlag },
            ).joinToString(" · ")
            if (src != null) {
                add(src.toReferenceDetail(extra))
            } else {
                add(SourceReferenceDetail(title = "Calibrated Gemstone Commercial Reference", sourceId = sid, applicabilityNotes = extra))
            }
        }
        if (estimatorCut != null) {
            weightMethodSources[estimatorCut!!.method]?.toReferenceDetail()?.let(::add)
        }
    }
}

internal data class CalibratedCatalogData(
    val schema: Int,
    val generatedDate: String,
    val sources: Map<String, CalibratedSourceRecord>,
    val gemstones: List<CalibratedGemstoneEntry>,
    val records: List<CalibratedSizeRecord>,
)

internal data class CalibratedCalculatedWeight(
    val carats: Double,
    val grams: Double,
    val sgRange: Interval?,
    val depthMm: Double,
    val depthPercent: Double,
    val cut: EstimatorCut,
    val usedSg: Double,
)

internal data class ParsedCalibratedQuery(
    val raw: String,
    val lengthMm: Double? = null,
    val widthMm: Double? = null,
    val diameterMm: Double? = null,
    val cuttingTypeHint: CuttingType? = null,
    val textTokens: List<String> = emptyList(),
)

internal data class CalibratedTransfer(
    val gemstoneName: String,
    val estimatorCut: EstimatorCut?,
    val lengthMm: Double,
    val widthMm: Double,
    val depthMm: Double?,
    val carats: Double?,
    val cabochon: Boolean,
    val summaryLabel: String,
)

internal enum class CalibratedComparisonMode(val label: String) {
    Published("Published commercial"),
    Calculated("Scientific calculated"),
}

internal data class GemstoneComparisonRow(
    val gemstone: CalibratedGemstoneEntry,
    val publishedMin: Double?,
    val publishedMax: Double?,
    val publishedCount: Int,
    val conflictFlag: Boolean,
    val calculated: CalibratedCalculatedWeight?,
    val evidenceLabel: String?,
    val sourceRefs: List<SourceReferenceDetail>,
)

internal fun formatMm(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.2f", v)
    return s.trimEnd('0').trimEnd('.')
}

internal fun formatCarats(v: Double): String = when {
    v < 0.02 -> String.format(java.util.Locale.US, "%.3f", v)
    else -> String.format(java.util.Locale.US, "%.2f", v)
}

/**
 * Normalize natural-language calibrated queries such as:
 * "sapphire oval 8x6", "emerald 7 by 5", "ruby round 2.5 mm", "oval sapphire cabochon",
 * "emerald octagon 8×6", "diamond melee 1.5 mm".
 */
internal fun parseNaturalCalibratedQuery(raw: String): ParsedCalibratedQuery {
    val cleaned = raw.trim().lowercase()
        .replace(',', '.')
        .replace('×', 'x')
        .replace(" by ", "x")
    if (cleaned.isBlank()) return ParsedCalibratedQuery(raw)

    var remainder = cleaned
    var length: Double? = null
    var width: Double? = null
    var diameter: Double? = null

    val pairRegex = Regex("""(\d+(?:\.\d+)?)\s*x\s*(\d+(?:\.\d+)?)\s*(?:mm)?""")
    val pairMatch = pairRegex.find(remainder)
    if (pairMatch != null) {
        val a = pairMatch.groupValues[1].toDoubleOrNull()
        val b = pairMatch.groupValues[2].toDoubleOrNull()
        if (a != null && b != null && a > 0 && b > 0) {
            length = maxOf(a, b)
            width = minOf(a, b)
            remainder = remainder.removeRange(pairMatch.range)
        }
    } else {
        val singleRegex = Regex("""(?<![a-z0-9.])(\d+(?:\.\d+)?)\s*(?:mm)?(?![a-z0-9.])""")
        val singleMatch = singleRegex.find(remainder)
        if (singleMatch != null) {
            val d = singleMatch.groupValues[1].toDoubleOrNull()
            if (d != null && d in 0.4..50.0) {
                diameter = d
                remainder = remainder.removeRange(singleMatch.range)
            }
        }
    }

    val cuttingTypeHint = when {
        remainder.contains("double cab") || remainder.contains("double-cab") -> CuttingType.DoubleCabochon
        remainder.contains("cabochon") || Regex("""\bcab\b""").containsMatchIn(remainder) -> CuttingType.Cabochon
        remainder.contains("rose cut") || remainder.contains("rosecut") -> CuttingType.RoseCut
        remainder.contains("faceted") -> CuttingType.Faceted
        else -> null
    }

    val stopWords = setOf("mm", "millimeter", "millimeters", "cut", "stone", "stones", "gem", "gemstone", "calibrated")
    val tokens = remainder
        .replace("cabochon", " ")
        .replace(Regex("""\bcab\b"""), " ")
        .replace("faceted", " ")
        .split(Regex("""[\s/·,-]+"""))
        .map(String::trim)
        .filter { it.isNotBlank() && it !in stopWords }

    return ParsedCalibratedQuery(
        raw = raw,
        lengthMm = length,
        widthMm = width,
        diameterMm = diameter,
        cuttingTypeHint = cuttingTypeHint,
        textTokens = tokens,
    )
}

internal fun matchesCalibratedQuery(
    record: CalibratedSizeRecord,
    parsed: ParsedCalibratedQuery,
    toleranceMm: Double = 0.0,
): Boolean {
    val tol = toleranceMm.coerceAtLeast(0.0) + 1e-6
    if (parsed.cuttingTypeHint != null && record.cuttingType != parsed.cuttingTypeHint) {
        return false
    }
    if (parsed.lengthMm != null && parsed.widthMm != null) {
        if (abs(record.lengthMm - parsed.lengthMm) > tol || abs(record.widthMm - parsed.widthMm) > tol) {
            return false
        }
    } else if (parsed.diameterMm != null) {
        val matchRound = record.isRound && abs(record.lengthMm - parsed.diameterMm) <= tol
        val matchSq = record.lengthMm == record.widthMm && abs(record.lengthMm - parsed.diameterMm) <= tol
        if (!matchRound && !matchSq) return false
    }
    if (parsed.textTokens.isEmpty()) return true

    val hay = buildString {
        append(record.gemstoneName).append(' ')
        append(record.species).append(' ')
        append(record.variety).append(' ')
        append(record.originKind).append(' ')
        append(record.outlineShape).append(' ')
        append(record.cuttingStyle).append(' ')
        append(record.cuttingType.label).append(' ')
        append(record.commercialCategory.label).append(' ')
        append(record.aliases.joinToString(" "))
    }.lowercase()

    return parsed.textTokens.all { tok ->
        when (tok) {
            "melee" -> record.commercialCategory == CommercialSizeCategory.Melee || record.commercialCategory == CommercialSizeCategory.MicroMelee
            "micro", "micromelee" -> record.commercialCategory == CommercialSizeCategory.MicroMelee
            "emeraldcut" -> record.cuttingStyle.equals("Emerald Cut", true)
            else -> hay.contains(tok)
        }
    }
}

/**
 * Delegate calculated weight estimation strictly to the validated MineralAtlas WeightEstimator engine.
 * Returns null (never fabricating an estimate) when the cut method is unverified or SG is unavailable.
 */
internal fun computeCalibratedEstimate(
    record: CalibratedSizeRecord,
    depthPercentOverride: Double? = null,
    sgOverride: Double? = null,
    correctionPercent: Double = 0.0,
): CalibratedCalculatedWeight? {
    val cut = record.estimatorCut ?: return null
    if (cut.method == WeightMethod.Unverified) return null
    val depthPct = (depthPercentOverride ?: record.assumedDepthPercent) ?: return null
    if (!depthPct.isFinite() || depthPct <= 5.0 || depthPct > 150.0) return null
    val depthMm = record.widthMm * (depthPct / 100.0)

    val isDiamond = cut.method == WeightMethod.AppraisalDiamond
    val sg = if (isDiamond) 3.52 else (sgOverride ?: record.representativeSg) ?: return null
    val sgRange = if (!isDiamond && sgOverride == null && record.sgLow != null && record.sgHigh != null && record.sgLow != record.sgHigh) {
        Interval(record.sgLow, record.sgHigh)
    } else null

    val result = estimateWeight(
        cut = cut,
        spec = WeightSpec(
            length = record.lengthMm,
            width = record.widthMm,
            depth = depthMm,
            sg = if (isDiamond) 1.0 else sg,
            correction = correctionPercent,
            sgRange = sgRange,
        ),
    ) as? WeightResult.Valid ?: return null

    return CalibratedCalculatedWeight(
        carats = result.estimate.carats,
        grams = result.estimate.grams,
        sgRange = result.estimate.range,
        depthMm = depthMm,
        depthPercent = depthPct,
        cut = cut,
        usedSg = sg,
    )
}

/**
 * Compute side-by-side comparison across selected gemstones for identical nominal dimensions and cutting geometry.
 * Keeps Published Commercial References and Scientific Calculated Estimates strictly separated.
 */
internal fun compareGemstonesAtGeometry(
    catalog: CalibratedCatalogData,
    gemstoneIds: List<String>,
    outlineShape: String,
    cuttingType: CuttingType,
    lengthMm: Double,
    widthMm: Double,
    estimatorCut: EstimatorCut?,
    depthPercent: Double,
): List<GemstoneComparisonRow> {
    val gemsById = catalog.gemstones.associateBy { it.id }
    val depthMm = widthMm * (depthPercent / 100.0)
    return gemstoneIds.mapNotNull { gid ->
        val gem = gemsById[gid] ?: return@mapNotNull null
        val matchingRecs = catalog.records.filter { rec ->
            rec.gemstoneId == gid &&
                rec.outlineShape.equals(outlineShape, true) &&
                rec.cuttingType == cuttingType &&
                abs(rec.lengthMm - lengthMm) < 0.01 &&
                abs(rec.widthMm - widthMm) < 0.01
        }
        val allObs = matchingRecs.flatMap { it.publishedObservations }
        val pubMin = allObs.minOfOrNull { it.carats }
        val pubMax = allObs.maxOfOrNull { it.carats }
        val conflict = matchingRecs.any { it.conflictFlag } || (pubMin != null && pubMax != null && (pubMax - pubMin) >= 0.05)

        val isDiamond = gid == "diamond" || gid == "lab_diamond"
        val effectiveCut = when {
            estimatorCut == null -> null
            isDiamond && outlineShape.equals("Round", true) && cuttingType == CuttingType.Faceted -> EstimatorCut.DiamondRound
            isDiamond && outlineShape.equals("Oval", true) && cuttingType == CuttingType.Faceted -> EstimatorCut.DiamondOval
            isDiamond -> null // Avoid extrapolating colored-stone Carmona coefficients onto diamond outlines
            else -> estimatorCut
        }
        val calc: CalibratedCalculatedWeight? = if (effectiveCut != null && effectiveCut.method != WeightMethod.Unverified) {
            val sg = gem.representativeSg
            val isDiaModel = effectiveCut.method == WeightMethod.AppraisalDiamond
            if (isDiaModel || sg != null) {
                val res = estimateWeight(
                    effectiveCut,
                    WeightSpec(
                        length = lengthMm,
                        width = widthMm,
                        depth = depthMm,
                        sg = if (isDiaModel) 1.0 else sg!!,
                        correction = 0.0,
                        sgRange = if (!isDiaModel && gem.sgLow != null && gem.sgHigh != null && gem.sgLow != gem.sgHigh) {
                            Interval(gem.sgLow, gem.sgHigh)
                        } else null,
                    ),
                ) as? WeightResult.Valid
                res?.let {
                    CalibratedCalculatedWeight(
                        carats = it.estimate.carats,
                        grams = it.estimate.grams,
                        sgRange = it.estimate.range,
                        depthMm = depthMm,
                        depthPercent = depthPercent,
                        cut = effectiveCut,
                        usedSg = if (isDiaModel) 3.52 else sg!!,
                    )
                }
            } else null
        } else null

        val refs = buildList {
            matchingRecs.forEach { addAll(it.referenceDetails(catalog.sources)) }
            if (effectiveCut != null) weightMethodSources[effectiveCut.method]?.toReferenceDetail()?.let(::add)
        }
        GemstoneComparisonRow(
            gemstone = gem,
            publishedMin = pubMin,
            publishedMax = pubMax,
            publishedCount = allObs.size,
            conflictFlag = conflict,
            calculated = calc,
            evidenceLabel = matchingRecs.firstOrNull()?.evidenceClass?.label,
            sourceRefs = refs,
        )
    }
}

internal fun parseCalibratedCatalog(jsonText: String): CalibratedCatalogData {
    val root = JSONObject(jsonText)
    val schema = root.getInt("schema")
    require(schema == 1) { "Unsupported calibrated catalog schema: $schema" }
    val generatedDate = root.optString("generatedDate", "")

    val sourcesArr = root.getJSONArray("sources")
    val sources = LinkedHashMap<String, CalibratedSourceRecord>()
    for (i in 0 until sourcesArr.length()) {
        val o = sourcesArr.getJSONObject(i)
        val rec = CalibratedSourceRecord(
            id = o.getString("id"),
            title = o.getString("title"),
            authorOrInstitution = o.optString("authorOrInstitution"),
            publisher = o.optString("publisher"),
            year = o.optString("year"),
            sourceDate = o.optString("sourceDate"),
            url = if (o.isNull("url")) null else o.optString("url").ifBlank { null },
            sourceType = o.optString("sourceType"),
            syndicatedGroup = if (o.isNull("syndicatedGroup")) null else o.optString("syndicatedGroup").ifBlank { null },
            licensingStatus = o.optString("licensingStatus"),
            limitations = o.optString("limitations"),
        )
        sources[rec.id] = rec
    }

    val gemsArr = root.getJSONArray("gemstones")
    val gemstones = (0 until gemsArr.length()).map { i ->
        val o = gemsArr.getJSONObject(i)
        val aliasArr = o.optJSONArray("aliases")
        CalibratedGemstoneEntry(
            id = o.getString("id"),
            name = o.getString("name"),
            species = o.optString("species"),
            variety = o.optString("variety"),
            originKind = o.optString("originKind", "Natural"),
            sgLow = if (o.has("sgLow") && !o.isNull("sgLow")) o.getDouble("sgLow") else null,
            sgHigh = if (o.has("sgHigh") && !o.isNull("sgHigh")) o.getDouble("sgHigh") else null,
            aliases = if (aliasArr == null) emptyList() else (0 until aliasArr.length()).map(aliasArr::getString),
        )
    }

    val recsArr = root.getJSONArray("records")
    val records = (0 until recsArr.length()).map { i ->
        val o = recsArr.getJSONObject(i)
        val obsArr = o.optJSONArray("publishedObservations")
        val obs = if (obsArr == null) emptyList() else (0 until obsArr.length()).map { j ->
            val ob = obsArr.getJSONObject(j)
            CalibratedWeightObservation(
                carats = ob.getDouble("carats"),
                sourceId = ob.getString("sourceId"),
                referenceType = ob.optString("referenceType", "PublishedCommercial"),
                conditions = if (ob.isNull("conditions")) null else ob.optString("conditions").ifBlank { null },
                flaggedNote = if (ob.isNull("flaggedNote")) null else ob.optString("flaggedNote").ifBlank { null },
            )
        }
        val sIdsArr = o.optJSONArray("sourceIds")
        val aArr = o.optJSONArray("aliases")
        CalibratedSizeRecord(
            id = o.getString("id"),
            gemstoneId = o.getString("gemstoneId"),
            gemstoneName = o.getString("gemstoneName"),
            species = o.optString("species"),
            variety = o.optString("variety"),
            originKind = o.optString("originKind", "Natural"),
            outlineShape = o.getString("outlineShape"),
            cuttingStyle = o.getString("cuttingStyle"),
            cuttingType = CuttingType.fromKey(o.optString("cuttingType")),
            lengthMm = o.getDouble("lengthMm"),
            widthMm = o.getDouble("widthMm"),
            diameterMm = if (o.has("diameterMm") && !o.isNull("diameterMm")) o.getDouble("diameterMm") else null,
            depthMm = if (o.has("depthMm") && !o.isNull("depthMm")) o.getDouble("depthMm") else null,
            toleranceMm = if (o.has("toleranceMm") && !o.isNull("toleranceMm")) o.getDouble("toleranceMm") else null,
            toleranceNote = if (o.isNull("toleranceNote")) null else o.optString("toleranceNote").ifBlank { null },
            sgLow = if (o.has("sgLow") && !o.isNull("sgLow")) o.getDouble("sgLow") else null,
            sgHigh = if (o.has("sgHigh") && !o.isNull("sgHigh")) o.getDouble("sgHigh") else null,
            commercialCategory = CommercialSizeCategory.fromKey(o.optString("commercialCategory")),
            evidenceClass = AvailabilityEvidence.fromKey(o.optString("evidenceClass")),
            publishedObservations = obs,
            sourceIds = if (sIdsArr == null) emptyList() else (0 until sIdsArr.length()).map(sIdsArr::getString),
            estimatorCutName = if (o.isNull("estimatorCutName")) null else o.optString("estimatorCutName").ifBlank { null },
            assumedDepthPercent = if (o.has("assumedDepthPercent") && !o.isNull("assumedDepthPercent")) o.getDouble("assumedDepthPercent") else null,
            conflictFlag = o.optBoolean("conflictFlag", false),
            conflictNote = if (o.isNull("conflictNote")) null else o.optString("conflictNote").ifBlank { null },
            reviewStatus = o.optString("reviewStatus", "Verified"),
            aliases = if (aArr == null) emptyList() else (0 until aArr.length()).map(aArr::getString),
        )
    }
    return CalibratedCatalogData(schema, generatedDate, sources, gemstones, records)
}

@Volatile private var cachedCalibratedCatalog: Pair<String, CalibratedCatalogData>? = null

internal fun loadCalibratedCatalog(context: Context): CalibratedCatalogData? {
    val key = context.packageCodePath
    cachedCalibratedCatalog?.takeIf { it.first == key }?.let { return it.second }
    val loaded = try {
        context.assets.open("calibrated/calibrated_catalog.json").bufferedReader().use { parseCalibratedCatalog(it.readText()) }
    } catch (_: FileNotFoundException) {
        null
    } catch (_: Exception) {
        null
    }
    if (loaded != null) cachedCalibratedCatalog = key to loaded
    return loaded
}
