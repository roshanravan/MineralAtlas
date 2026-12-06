package com.roshanravan.mineralatlas

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin (KMP-ready) domain engine for the MineralAtlas Pearl Laboratory (v0.7.1).
 *
 * Scientific guardrails:
 * - Zero Android / Compose imports so this engine moves cleanly into future KMP `commonMain`.
 * - Never fabricates missing scientific values or invents a composite numerical pearl quality score.
 * - Never grades pearls from screen RGB values and never automatically claims natural origin or
 *   untreated status without laboratory verification.
 * - Preserves both Classic GIA Pearls (2011) nacre terms and the GIA Summer 2025 5-tier Nacre scale.
 */

internal const val PEARL_UNKNOWN = "Unknown"
internal const val PEARL_NOT_EXAMINED = "Not examined"
internal const val PEARL_NOT_APPLICABLE = "Not applicable"

internal enum class PearlItemFormat(val label: String) {
    Individual("Individual Pearl"),
    Pair("Matched Pair"),
    Parcel("Parcel / Lot"),
    Strand("Strand / Necklace"),
}

internal enum class PearlDescriptionStyle(val label: String) {
    Inventory("Inventory"),
    Examination("Examination"),
    Appraisal("Appraisal"),
}

internal enum class PearlNacreScale(val label: String) {
    Gia2025("GIA 2025 Scale (5-Tier)"),
    GiaClassic2011("GIA Classic Scale (2011)"),
}

internal enum class PearlWeightShape(
    val label: String,
    val needsWidth: Boolean,
    val needsDepth: Boolean,
    val formulaNote: String,
    val approximateWarning: String?,
) {
    Round("Round", false, false, "Sphere: V = π·d³/6", null),
    NearRound("Near-round", true, false, "Spheroid: V = π·d₁·d₂·d̄/6", null),
    Oval("Oval", true, true, "Triaxial ellipsoid: V = π·L·W·D/6", null),
    Button("Button", false, true, "Oblate spheroid: V = π·d²·h/6", null),
    Drop("Drop / Teardrop", true, false, "Tapered rotational solid: V ≈ 0.88·π·W²·L/6", "Taper factor (0.88) is geometric approximation for symmetrical drops."),
    SemiBaroque("Semi-baroque", true, true, "Ellipsoid approximation: V ≈ π·L·W·D/6", "Approximate model only — irregular contours require direct scale weighing."),
    Baroque("Baroque", true, true, "Ellipsoid approximation: V ≈ π·L·W·D/6", "Rough geometric approximation only — weigh irregular baroque pearls directly."),
}

internal enum class PearlDensityPreset(val label: String, val sg: Double, val rangeNote: String) {
    Akoya("Akoya Cultured (P. fucata)", 2.73, "2.70–2.78"),
    SouthSea("South Sea Cultured (P. maxima)", 2.73, "2.65–2.78"),
    Tahitian("Tahitian Cultured (P. margaritifera)", 2.69, "2.61–2.78"),
    Freshwater("Freshwater Cultured (H. cumingii)", 2.72, "2.66–2.78"),
    NaturalSaltwater("Natural Saltwater (P. radiata)", 2.71, "2.66–2.78"),
    ConchMelo("Conch / Melo Non-Nacreous", 2.85, "2.80–2.87"),
    Abalone("Abalone (Haliotis spp.)", 2.68, "2.61–2.74"),
}

internal enum class StrandSolveMode(val label: String) {
    LengthToCount("Length → Pearl Count"),
    CountToLength("Count → Finished Length"),
    LengthAndCountToDiameter("Length & Count → Diameter"),
}

internal data class PearlSource(
    val id: String,
    val title: String,
    val author: String?,
    val publisher: String?,
    val year: Int,
    val notes: String?,
)

internal data class PearlHueSpec(
    val id: String,
    val wheelOrder: Int,
    val name: String,
    val hueGroup: String,
    val isNeutral: Boolean,
    val isNearNeutral: Boolean,
    val swatchHex: String,
    val notes: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlOvertoneSpec(
    val id: String,
    val name: String,
    val toneGroup: String,
    val swatchHex: String,
    val description: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlValueFactorRecord(
    val id: String,
    val factorOrder: Int,
    val factorName: String,
    val category: String,
    val gradeTerm: String,
    val gradeRank: Int,
    val definition: String,
    val observationProtocol: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlShapeSpec(
    val id: String,
    val displayOrder: Int,
    val name: String,
    val shapeGroup: String,
    val isOfficialGia: Boolean,
    val measurementAxes: String,
    val volumeModel: String,
    val description: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlSpeciesProfile(
    val id: String,
    val commonType: String,
    val scientificName: String,
    val commonMollusk: String,
    val habitatWater: String,
    val nucleationMethod: String,
    val typicalSizeMm: String,
    val typicalColors: String,
    val keyRegions: String,
    val isNacreous: Boolean,
    val notes: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlTreatmentTestingRecord(
    val id: String,
    val name: String,
    val category: String,
    val targetPearls: String,
    val visualCues: String,
    val labTestingCues: String,
    val disclosureNotes: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlStrandStandard(
    val id: String,
    val styleName: String,
    val lengthInches: String,
    val lengthCm: String,
    val typicalUse: String,
    val notes: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlTerminologyEntry(
    val id: String,
    val term: String,
    val category: String,
    val definition: String,
    val sourceId: String,
    val locator: String,
)

internal data class PearlStudyPoint(
    val seriesName: String,
    val metricUnit: String,
    val label: String,
    val displayOrder: Int,
    val countValue: Int?,
    val numericValue: Double,
    val notes: String?,
)

internal data class PearlStudySummary(
    val id: String,
    val title: String,
    val authors: String,
    val year: Int,
    val sampleSize: Int,
    val summary: String,
    val sourceId: String,
    val locator: String,
    val series: List<PearlStudyPoint>,
)

internal data class PearlLabDataset(
    val isPrivateDatabase: Boolean,
    val sources: Map<String, PearlSource>,
    val hues: List<PearlHueSpec>,
    val overtones: List<PearlOvertoneSpec>,
    val valueFactors: List<PearlValueFactorRecord>,
    val shapes: List<PearlShapeSpec>,
    val species: List<PearlSpeciesProfile>,
    val treatmentsTesting: List<PearlTreatmentTestingRecord>,
    val strandStandards: List<PearlStrandStandard>,
    val terminology: List<PearlTerminologyEntry>,
    val studies: List<PearlStudySummary>,
) {
    val circleHues: List<PearlHueSpec> get() = hues.filter { !it.isNeutral && !it.isNearNeutral }.sortedBy { it.wheelOrder }
    val warmHues: List<PearlHueSpec> get() = circleHues.filter { it.hueGroup.equals("Warm", true) }
    val coolHues: List<PearlHueSpec> get() = circleHues.filter { it.hueGroup.equals("Cool", true) }
    val neutrals: List<PearlHueSpec> get() = hues.filter { it.isNeutral }.sortedBy { it.wheelOrder }
    val nearNeutrals: List<PearlHueSpec> get() = hues.filter { it.isNearNeutral }.sortedBy { it.wheelOrder }

    fun findHue(name: String): PearlHueSpec? = hues.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
    fun sourceOf(sourceId: String): PearlSource? = sources[sourceId]
}

internal data class PearlWeightUnits(
    val grams: Double,
    val carats: Double,
    val pearlGrains: Double,
    val momme: Double,
    val kan: Double,
)

internal data class PearlWeightEstimate(
    val perPearl: PearlWeightUnits,
    val total: PearlWeightUnits,
    val stoneCount: Int,
    val volumeMm3: Double,
    val sgUsed: Double,
    val shape: PearlWeightShape,
    val isEstimated: Boolean = true,
    val notes: List<String>,
)

internal data class StrandCalculationResult(
    val isGraduated: Boolean,
    val pearlCountPerStrand: Int,
    val strandCount: Int,
    val totalPearlCount: Int,
    val finishedLengthMm: Double,
    val finishedLengthCm: Double,
    val finishedLengthInches: Double,
    val claspLengthMm: Double,
    val knotAllowanceMm: Double,
    val totalKnotLengthMm: Double,
    val centerDiameterMm: Double,
    val endDiameterMm: Double,
    val pearlDiametersMm: List<Double>,
    val estimatedTotalWeight: PearlWeightUnits,
    val styleClassification: String,
    val notes: List<String>,
)

internal data class PearlExaminationRecord(
    val id: String,
    val title: String,
    val itemFormat: PearlItemFormat,
    val reportedType: String,
    val originVerification: String,
    val treatmentStatus: String,
    val sizeText: String,
    val shape: String,
    val circledModifier: Boolean,
    val bodycolor: String,
    val overtone: String,
    val orient: String,
    val luster: String,
    val surface: String,
    val nacreScale: PearlNacreScale,
    val nacre: String,
    val matching: String,
    val measuredWeightText: String,
    val notes: String,
    val createdEpochMs: Long,
)

internal data class PearlComparisonResult(
    val left: PearlExaminationRecord,
    val right: PearlExaminationRecord,
    val factorComparisons: List<Triple<String, String, String>>,
    val observations: List<String>,
)

internal object PearlEngine {
    // Exact conversion constants (GIA Pearls 2011 p. 155 & CIBJO 2020 p. 12)
    const val GRAMS_PER_CARAT = 0.2
    const val CARATS_PER_GRAM = 5.0
    const val GRAINS_PER_CARAT = 4.0 // 1 pearl grain = 0.25 ct = 0.05 g
    const val GRAMS_PER_MOMME = 3.75 // 1 momme = 3.75 g = 18.75 ct
    const val MOMME_PER_KAN = 1000.0
    const val MM_PER_INCH = 25.4
    private const val DROP_TAPER_FACTOR = 0.88

    val GIA_7_SHAPES: List<String> = listOf(
        "Round", "Near-round", "Oval", "Button", "Drop", "Semi-baroque", "Baroque",
    )

    val LUSTER_GRADES: List<String> = listOf(
        "Excellent", "Very Good", "Good", "Fair", "Poor",
    )

    val SURFACE_GRADES: List<String> = listOf(
        "Clean", "Lightly Spotted", "Moderately Spotted", "Heavily Spotted",
    )

    val NACRE_CLASSIC_2011: List<String> = listOf(
        "Acceptable", "Nucleus Visible", "Chalky Appearance", "Peeling / Cracked",
    )

    val NACRE_GIA_2025: List<String> = listOf(
        "Excellent", "Very Good", "Good", "Fair", "Poor",
    )

    val MATCHING_GRADES: List<String> = listOf(
        "Excellent", "Very Good", "Good", "Fair", "Poor",
    )

    val ORIENT_CHOICES: List<String> = listOf(
        PEARL_NOT_EXAMINED, "None", "Weak", "Moderate", "Strong", PEARL_UNKNOWN, PEARL_NOT_APPLICABLE,
    )

    val REPORTED_PEARL_TYPES: List<String> = listOf(
        PEARL_UNKNOWN,
        "Akoya Cultured (Beaded, Saltwater)",
        "South Sea Cultured (Beaded, Saltwater)",
        "Tahitian Cultured (Beaded, Saltwater)",
        "Freshwater Cultured (Non-Beaded)",
        "Freshwater Cultured (Beaded / Edison)",
        "Keshi Cultured (Non-Beaded)",
        "Mabe / Assembled Blister Cultured",
        "Sea of Cortez Cultured (Saltwater)",
        "Natural Saltwater (Lab Report Required)",
        "Natural Freshwater (Lab Report Required)",
        "Conch Non-Nacreous (Lab Report Required)",
        "Melo Non-Nacreous (Lab Report Required)",
        "Abalone Pearl",
        "Imitation / Simulated Pearl",
    )

    val ORIGIN_VERIFICATION_CHOICES: List<String> = listOf(
        "Unverified / Visual observation only",
        "Reported by vendor (unverified)",
        "Laboratory X-ray verified (cultured)",
        "Laboratory X-ray verified (natural)",
        PEARL_NOT_EXAMINED,
    )

    val TREATMENT_STATUS_CHOICES: List<String> = listOf(
        "Not laboratory-tested / Unknown",
        "Routine processing assumed (bleaching/polishing)",
        "Disclosed: Bleached",
        "Disclosed: Maeshori / Luster enhanced",
        "Disclosed: Dyed / Color treated",
        "Disclosed: Irradiated",
        "Disclosed: Coated / Waxed / Oiled",
        "Laboratory-verified: No indications of color treatment",
        PEARL_NOT_EXAMINED,
    )

    fun convertFromGrams(grams: Double): PearlWeightUnits {
        val safeG = grams.coerceAtLeast(0.0)
        val ct = safeG * CARATS_PER_GRAM
        val grains = ct * GRAINS_PER_CARAT
        val momme = safeG / GRAMS_PER_MOMME
        return PearlWeightUnits(
            grams = safeG,
            carats = ct,
            pearlGrains = grains,
            momme = momme,
            kan = momme / MOMME_PER_KAN,
        )
    }

    fun convertToGrams(value: Double, unit: String): Double = when (unit.lowercase()) {
        "g", "grams" -> value
        "ct", "carats" -> value * GRAMS_PER_CARAT
        "gr", "grains", "pearl grains" -> (value / GRAINS_PER_CARAT) * GRAMS_PER_CARAT
        "momme" -> value * GRAMS_PER_MOMME
        "kan" -> value * GRAMS_PER_MOMME * MOMME_PER_KAN
        else -> value
    }.coerceAtLeast(0.0)

    /**
     * Forward shape-specific pearl weight estimation (individual or parcel).
     * Clearly distinguishes geometric estimates from scale-measured weight.
     */
    fun estimatePearlWeight(
        shape: PearlWeightShape,
        lengthOrDiameterMm: Double,
        widthMm: Double = lengthOrDiameterMm,
        depthMm: Double = widthMm,
        sg: Double = PearlDensityPreset.Akoya.sg,
        stoneCount: Int = 1,
    ): PearlWeightEstimate? {
        if (lengthOrDiameterMm <= 0.0 || sg <= 0.5 || sg > 10.0 || stoneCount <= 0) return null
        val d1 = lengthOrDiameterMm
        val d2 = if (shape.needsWidth) widthMm.coerceAtLeast(0.1) else d1
        val d3 = when (shape) {
            PearlWeightShape.Round -> d1
            PearlWeightShape.NearRound -> (d1 + d2) / 2.0
            PearlWeightShape.Button -> depthMm.coerceAtLeast(0.1)
            PearlWeightShape.Drop -> d2
            else -> depthMm.coerceAtLeast(0.1)
        }
        val baseEllipsoidMm3 = (PI / 6.0) * d1 * d2 * d3
        val volumeMm3 = if (shape == PearlWeightShape.Drop) baseEllipsoidMm3 * DROP_TAPER_FACTOR else baseEllipsoidMm3
        // 1 cm³ = 1,000 mm³; mass(g) = volume(cm³) × SG
        val gramsOne = (volumeMm3 / 1000.0) * sg
        val perPearl = convertFromGrams(gramsOne)
        val total = convertFromGrams(gramsOne * stoneCount)

        val notes = buildList {
            add("Estimated weight via ${shape.formulaNote} at SG ${formatFixed(sg, 2)} (not a scale measurement).")
            shape.approximateWarning?.let(::add)
            add("Drill holes, hollow cavities, bead-vs-nacre density differences, or mabe resin backings will alter actual measured mass.")
        }
        return PearlWeightEstimate(
            perPearl = perPearl,
            total = total,
            stoneCount = stoneCount,
            volumeMm3 = volumeMm3,
            sgUsed = sg,
            shape = shape,
            isEstimated = true,
            notes = notes,
        )
    }

    /**
     * Reverse solver: estimate spherical pearl diameter (mm) from target weight (grams) and SG.
     */
    fun solveRoundDiameterMmFromGrams(grams: Double, sg: Double): Double? {
        if (grams <= 0.0 || sg <= 0.5) return null
        val volumeMm3 = (grams / sg) * 1000.0
        return cbrt((6.0 * volumeMm3) / PI)
    }

    /**
     * Reverse parcel count: estimate approximate number of round pearls in a parcel of given total weight (grams).
     */
    fun solveParcelCountFromWeight(totalGrams: Double, diameterMm: Double, sg: Double): Int? {
        val single = estimatePearlWeight(PearlWeightShape.Round, diameterMm, sg = sg, stoneCount = 1) ?: return null
        if (totalGrams <= 0.0 || single.perPearl.grams <= 0.0) return null
        return (totalGrams / single.perPearl.grams).roundToInt().coerceAtLeast(1)
    }

    fun classifyStrandLength(inches: Double): String = when {
        inches < 12.0 -> "Short / Choker-Collar (<12 in.)"
        inches <= 13.5 -> "Collar (12–13 in.)"
        inches <= 16.5 -> "Choker (14–16 in.)"
        inches <= 19.5 -> "Princess (17–19 in.)"
        inches <= 25.0 -> "Matinee (20–24 in.)"
        inches <= 36.0 -> "Opera (30–36 in.)"
        else -> "Rope / Lariat (>36 in.)"
    }

    /**
     * Professional Uniform & Graduated Strand Calculator supporting forward and reverse solving,
     * knot allowances, clasp length, multi-strand drape step, metric/imperial, and total weight.
     */
    fun calculateStrand(
        mode: StrandSolveMode,
        isGraduated: Boolean,
        centerDiameterMm: Double,
        endDiameterMm: Double = centerDiameterMm,
        targetLengthMm: Double = 457.2, // 18 in. Princess
        targetCountPerStrand: Int = 55,
        claspLengthMm: Double = 12.0,
        knotAllowanceMm: Double = 0.4,
        strandCount: Int = 1,
        sg: Double = PearlDensityPreset.Akoya.sg,
        multiStrandStepMm: Double = 12.7, // +0.5 in. per outer strand
    ): StrandCalculationResult? {
        if (strandCount < 1 || strandCount > 8 || claspLengthMm < 0.0 || knotAllowanceMm < 0.0 || sg <= 0.5) return null

        val safeCenter = centerDiameterMm.coerceAtLeast(1.0)
        val safeEnd = if (isGraduated) endDiameterMm.coerceIn(1.0, safeCenter) else safeCenter
        val avgDiam = (safeCenter + safeEnd) / 2.0

        val solvedCenter: Double
        val solvedEnd: Double
        val countPerBaseStrand: Int

        when (mode) {
            StrandSolveMode.LengthToCount -> {
                val usableMm = targetLengthMm - claspLengthMm
                if (usableMm <= safeEnd) return null
                solvedCenter = safeCenter
                solvedEnd = safeEnd
                // Exact iterative count so graduated symmetric pearl sum fits closest to usableMm
                val est = ((usableMm + knotAllowanceMm) / (avgDiam + knotAllowanceMm)).roundToInt().coerceAtLeast(1)
                countPerBaseStrand = est
            }
            StrandSolveMode.CountToLength -> {
                if (targetCountPerStrand < 1) return null
                solvedCenter = safeCenter
                solvedEnd = safeEnd
                countPerBaseStrand = targetCountPerStrand
            }
            StrandSolveMode.LengthAndCountToDiameter -> {
                val usableMm = targetLengthMm - claspLengthMm
                if (targetCountPerStrand < 1 || usableMm <= 0.0) return null
                val totalKnots = max(0, targetCountPerStrand - 1) * knotAllowanceMm
                val requiredAvg = (usableMm - totalKnots) / targetCountPerStrand
                if (requiredAvg < 0.5) return null
                if (isGraduated && safeCenter > safeEnd) {
                    val ratio = safeEnd / safeCenter
                    solvedCenter = (2.0 * requiredAvg) / (1.0 + ratio)
                    solvedEnd = solvedCenter * ratio
                } else {
                    solvedCenter = requiredAvg
                    solvedEnd = requiredAvg
                }
                countPerBaseStrand = targetCountPerStrand
            }
        }

        val baseDiameters = buildGraduatedDiameterSeries(countPerBaseStrand, solvedCenter, solvedEnd, isGraduated)
        val basePearlSpanMm = baseDiameters.sum()
        val baseKnotMm = max(0, baseDiameters.size - 1) * knotAllowanceMm
        val finishedBaseMm = basePearlSpanMm + baseKnotMm + claspLengthMm

        // Accumulate across multi-strand necklace (outer strands lengthen by multiStrandStepMm)
        var totalPearlsAll = 0
        var totalGramsAll = 0.0
        for (s in 0 until strandCount) {
            val extraCount = if (s == 0) 0 else ((s * multiStrandStepMm) / (avgDiam + knotAllowanceMm)).roundToInt()
            val strandDiams = if (s == 0) baseDiameters else buildGraduatedDiameterSeries(
                countPerBaseStrand + extraCount,
                solvedCenter,
                solvedEnd,
                isGraduated,
            )
            totalPearlsAll += strandDiams.size
            for (d in strandDiams) {
                totalGramsAll += (((PI / 6.0) * d.pow(3)) / 1000.0) * sg
            }
        }

        val lengthIn = finishedBaseMm / MM_PER_INCH
        val style = classifyStrandLength(lengthIn)
        val notes = buildList {
            add(
                if (isGraduated) {
                    "Symmetric graduated strand from ${formatFixed(solvedEnd, 1)} mm near clasp to ${formatFixed(solvedCenter, 1)} mm center pearl."
                } else {
                    "Uniform strand at ${formatFixed(solvedCenter, 1)} mm diameter (CIBJO: round stated sizes downwards)."
                }
            )
            if (knotAllowanceMm > 0.0) {
                add("Includes ${formatFixed(knotAllowanceMm, 2)} mm silk knot spacing across ${max(0, countPerBaseStrand - 1)} intervals (${formatFixed(baseKnotMm, 1)} mm total).")
            } else {
                add("Unknotted calculation (0.0 mm knot allowance).")
            }
            if (strandCount > 1) {
                add("$strandCount-strand layout adds +${formatFixed(multiStrandStepMm, 1)} mm (+${formatFixed(multiStrandStepMm / MM_PER_INCH, 2)} in.) drape per outer strand.")
            }
            add("Estimated weight assumes spherical solid pearls at SG ${formatFixed(sg, 2)}; clasp metal weight is excluded.")
        }

        return StrandCalculationResult(
            isGraduated = isGraduated,
            pearlCountPerStrand = countPerBaseStrand,
            strandCount = strandCount,
            totalPearlCount = totalPearlsAll,
            finishedLengthMm = finishedBaseMm,
            finishedLengthCm = finishedBaseMm / 10.0,
            finishedLengthInches = lengthIn,
            claspLengthMm = claspLengthMm,
            knotAllowanceMm = knotAllowanceMm,
            totalKnotLengthMm = baseKnotMm,
            centerDiameterMm = solvedCenter,
            endDiameterMm = solvedEnd,
            pearlDiametersMm = baseDiameters,
            estimatedTotalWeight = convertFromGrams(totalGramsAll),
            styleClassification = style,
            notes = notes,
        )
    }

    internal fun buildGraduatedDiameterSeries(
        count: Int,
        centerMm: Double,
        endMm: Double,
        isGraduated: Boolean,
    ): List<Double> {
        if (count <= 0) return emptyList()
        if (!isGraduated || count == 1 || abs(centerMm - endMm) < 1e-6) {
            return List(count) { centerMm }
        }
        val mid = (count - 1) / 2.0
        return List(count) { idx ->
            val t = if (mid == 0.0) 1.0 else 1.0 - (abs(idx - mid) / mid)
            endMm + (centerMm - endMm) * t
        }
    }

    /**
     * Generate a professional Inventory, Examination, or Appraisal pearl description incorporating
     * all applicable Seven Value Factors with strict origin/treatment verification safeguards.
     */
    fun buildPearlDescription(
        exam: PearlExaminationRecord,
        style: PearlDescriptionStyle,
    ): Pair<String, List<String>> {
        val cautions = mutableListOf<String>()
        val isNaturalClaimed = exam.reportedType.contains("Natural", ignoreCase = true) ||
            exam.reportedType.contains("Conch", ignoreCase = true) ||
            exam.reportedType.contains("Melo", ignoreCase = true)
        val isNaturalVerified = exam.originVerification.contains("verified (natural)", ignoreCase = true)
        if (isNaturalClaimed && !isNaturalVerified) {
            cautions += "Natural pearl origin cannot be claimed from visual examination alone — laboratory X-radiography verification is required."
        }
        if (exam.treatmentStatus.contains("Not laboratory-tested", ignoreCase = true) ||
            exam.treatmentStatus == PEARL_NOT_EXAMINED
        ) {
            cautions += "Untreated status is NOT assumed; report clearly states treatment status was not laboratory-tested."
        }
        if (exam.itemFormat == PearlItemFormat.Individual && exam.matching != PEARL_NOT_APPLICABLE) {
            cautions += "Matching normally applies to pairs, parcels, and strands (set Matching to Not applicable for single pearls)."
        }

        val shapePhrase = if (exam.circledModifier && exam.shape !in setOf(PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE)) {
            "Circled ${exam.shape}"
        } else {
            exam.shape
        }

        val colorPhrase = buildString {
            append(exam.bodycolor)
            if (exam.overtone !in setOf("None", "None (Bodycolor Only)", PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE) && exam.overtone.isNotBlank()) {
                append(" with ${exam.overtone} overtone")
            }
            if (exam.orient !in setOf("None", PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE) && exam.orient.isNotBlank()) {
                append(" and ${exam.orient.lowercase()} orient")
            }
        }

        val originTag = when {
            isNaturalClaimed && !isNaturalVerified -> "${exam.reportedType.substringBefore(" (")} [origin unverified — lab X-ray required]"
            else -> exam.reportedType
        }

        val nacreLabel = "${exam.nacre} (${exam.nacreScale.label})"

        val text = when (style) {
            PearlDescriptionStyle.Inventory -> buildString {
                append("${exam.itemFormat.label}: $originTag")
                if (exam.sizeText.isNotBlank()) append(" · Size: ${exam.sizeText}")
                append(" · Shape: $shapePhrase · Color: $colorPhrase")
                append(" · Luster: ${exam.luster} · Surface: ${exam.surface} · Nacre: $nacreLabel")
                if (exam.itemFormat != PearlItemFormat.Individual) append(" · Matching: ${exam.matching}")
                if (exam.measuredWeightText.isNotBlank()) append(" · Measured Wt: ${exam.measuredWeightText}")
                append(" · Treatment: ${exam.treatmentStatus}")
            }
            PearlDescriptionStyle.Examination -> buildString {
                appendLine("PEARL EXAMINATION RECORD (${exam.itemFormat.label})")
                appendLine("Reported Type: $originTag")
                appendLine("Origin Verification: ${exam.originVerification}")
                appendLine("Treatment / Processing: ${exam.treatmentStatus}")
                appendLine("1. Size: ${exam.sizeText.ifBlank { PEARL_NOT_EXAMINED }}")
                appendLine("2. Shape: $shapePhrase")
                appendLine("3. Color: $colorPhrase")
                appendLine("4. Luster: ${exam.luster}")
                appendLine("5. Surface Quality: ${exam.surface}")
                appendLine("6. Nacre Quality: $nacreLabel")
                appendLine("7. Matching: ${if (exam.itemFormat == PearlItemFormat.Individual) PEARL_NOT_APPLICABLE else exam.matching}")
                if (exam.measuredWeightText.isNotBlank()) appendLine("Measured Weight: ${exam.measuredWeightText}")
                if (exam.notes.isNotBlank()) appendLine("Notes: ${exam.notes}")
            }.trimEnd()
            PearlDescriptionStyle.Appraisal -> buildString {
                append("One ${exam.itemFormat.label.lowercase()} described as $originTag")
                if (exam.sizeText.isNotBlank()) append(", measuring ${exam.sizeText}")
                append(", $shapePhrase shape, $colorPhrase color, ${exam.luster.lowercase()} luster, ")
                append("${exam.surface.lowercase()} surface, ${exam.nacre.lowercase()} nacre (${exam.nacreScale.label})")
                if (exam.itemFormat != PearlItemFormat.Individual && exam.matching != PEARL_NOT_APPLICABLE) {
                    append(", and ${exam.matching.lowercase()} matching")
                }
                append(". ")
                if (exam.measuredWeightText.isNotBlank()) append("Measured weight: ${exam.measuredWeightText}. ")
                append("Origin verification: ${exam.originVerification}. Treatment status: ${exam.treatmentStatus}.")
                if (exam.notes.isNotBlank()) append(" Remarks: ${exam.notes}.")
            }
        }
        return text to cautions
    }

    /**
     * Side-by-side quality comparison across all 7 Value Factors.
     * Deliberately NEVER invents a composite numerical quality score.
     */
    fun comparePearls(left: PearlExaminationRecord, right: PearlExaminationRecord): PearlComparisonResult {
        val rows = listOf(
            Triple("Reported Type", left.reportedType, right.reportedType),
            Triple("Size", left.sizeText.ifBlank { PEARL_NOT_EXAMINED }, right.sizeText.ifBlank { PEARL_NOT_EXAMINED }),
            Triple("Shape", if (left.circledModifier) "Circled ${left.shape}" else left.shape, if (right.circledModifier) "Circled ${right.shape}" else right.shape),
            Triple("Bodycolor / Overtone", "${left.bodycolor} (${left.overtone})", "${right.bodycolor} (${right.overtone})"),
            Triple("Orient", left.orient, right.orient),
            Triple("Luster", left.luster, right.luster),
            Triple("Surface Quality", left.surface, right.surface),
            Triple("Nacre Quality", "${left.nacre} [${left.nacreScale.label}]", "${right.nacre} [${right.nacreScale.label}]"),
            Triple("Matching", left.matching, right.matching),
            Triple("Treatment Status", left.treatmentStatus, right.treatmentStatus),
        )
        val obs = buildList {
            fun rank(list: List<String>, value: String): Int? = list.indexOfFirst { it.equals(value, true) }.takeIf { it >= 0 }
            val lLuster = rank(LUSTER_GRADES, left.luster)
            val rLuster = rank(LUSTER_GRADES, right.luster)
            if (lLuster != null && rLuster != null && lLuster != rLuster) {
                add("Luster difference: ${if (lLuster < rLuster) left.title else right.title} shows sharper, brighter surface reflections (${left.luster} vs. ${right.luster}).")
            }
            val lSurf = rank(SURFACE_GRADES, left.surface)
            val rSurf = rank(SURFACE_GRADES, right.surface)
            if (lSurf != null && rSurf != null && lSurf != rSurf) {
                add("Surface cleanliness: ${if (lSurf < rSurf) left.title else right.title} exhibits fewer surface blemishes (${left.surface} vs. ${right.surface}).")
            }
            if (left.shape != right.shape) {
                add("Shape comparison: ${left.shape} vs. ${right.shape} — spherical forms typically command higher rarity within the same mollusk type.")
            }
            if (left.nacreScale != right.nacreScale) {
                add("Note: Specimens use different GIA Nacre scales (${left.nacreScale.label} vs. ${right.nacreScale.label}); compare durability and nacre continuity directly.")
            }
            add("Factors are evaluated independently per GIA 7 Value Factors — MineralAtlas does not invent an arbitrary numerical composite pearl score.")
        }
        return PearlComparisonResult(left, right, rows, obs)
    }

    val COMPARISON_PRESETS: List<Pair<String, Pair<PearlExaminationRecord, PearlExaminationRecord>>> = listOf(
        "Fine vs. Commercial Akoya Strand" to Pair(
            PearlExaminationRecord("p1", "Fine Japanese Akoya", PearlItemFormat.Strand, "Akoya Cultured (Beaded, Saltwater)", "Laboratory X-ray verified (cultured)", "Disclosed: Bleached", "7.5–8.0 mm (18 in.)", "Round", false, "White", "Rosé (Pink)", "Weak", "Excellent", "Clean", PearlNacreScale.Gia2025, "Excellent", "Excellent", "", "Crisp mirror-like reflections", 0L),
            PearlExaminationRecord("p2", "Commercial Akoya", PearlItemFormat.Strand, "Akoya Cultured (Beaded, Saltwater)", "Reported by vendor (unverified)", "Disclosed: Bleached", "6.5–7.0 mm (18 in.)", "Near-round", false, "Cream", "None (Bodycolor Only)", "None", "Good", "Moderately Spotted", PearlNacreScale.Gia2025, "Good", "Good", "", "Slight hazy reflection edges", 0L),
        ),
        "Australian White vs. Golden South Sea" to Pair(
            PearlExaminationRecord("p3", "Australian White South Sea", PearlItemFormat.Individual, "South Sea Cultured (Beaded, Saltwater)", "Laboratory X-ray verified (cultured)", "Not laboratory-tested / Unknown", "13.2 mm", "Round", false, "White", "Silver", "Moderate", "Very Good", "Lightly Spotted", PearlNacreScale.Gia2025, "Very Good", PEARL_NOT_APPLICABLE, "", "Thick satiny silver-lipped P. maxima nacre", 0L),
            PearlExaminationRecord("p4", "Philippine Golden South Sea", PearlItemFormat.Individual, "South Sea Cultured (Beaded, Saltwater)", "Laboratory X-ray verified (cultured)", "Laboratory-verified: No indications of color treatment", "12.8 mm", "Round", false, "Orangy Yellow", "Cream / Golden", "Weak", "Excellent", "Clean", PearlNacreScale.Gia2025, "Excellent", PEARL_NOT_APPLICABLE, "", "Rich natural gold-lipped P. maxima bodycolor", 0L),
        ),
        "Tahitian Peacock vs. Dyed Freshwater" to Pair(
            PearlExaminationRecord("p5", "Tahitian Peacock Cultured", PearlItemFormat.Individual, "Tahitian Cultured (Beaded, Saltwater)", "Laboratory X-ray verified (cultured)", "Laboratory-verified: No indications of color treatment", "11.4 mm", "Round", false, "Black", "Peacock (Green with Pink/Purple)", "Strong", "Excellent", "Lightly Spotted", PearlNacreScale.Gia2025, "Very Good", PEARL_NOT_APPLICABLE, "", "Natural P. margaritifera dark nacre", 0L),
            PearlExaminationRecord("p6", "Dyed Black Freshwater", PearlItemFormat.Individual, "Freshwater Cultured (Non-Beaded)", "Unverified / Visual observation only", "Disclosed: Dyed / Color treated", "9.2 × 8.4 mm", "Oval", false, "Black", "Blue", "None", "Good", "Lightly Spotted", PearlNacreScale.GiaClassic2011, "Acceptable", PEARL_NOT_APPLICABLE, "", "Dye concentration visible inside drill hole", 0L),
        ),
        "Natural Gulf vs. Beaded Cultured" to Pair(
            PearlExaminationRecord("p7", "Natural Persian Gulf (Basra)", PearlItemFormat.Individual, "Natural Saltwater (Lab Report Required)", "Laboratory X-ray verified (natural)", "Laboratory-verified: No indications of color treatment", "6.2 × 5.8 mm", "Near-round", false, "Cream", "Rosé (Pink)", "Strong", "Very Good", "Lightly Spotted", PearlNacreScale.Gia2025, "Very Good", PEARL_NOT_APPLICABLE, "1.65 ct (6.60 gr)", "Concentric nacre verified by microradiography", 0L),
            PearlExaminationRecord("p8", "Beaded Saltwater Cultured", PearlItemFormat.Individual, "Akoya Cultured (Beaded, Saltwater)", "Laboratory X-ray verified (cultured)", "Disclosed: Bleached", "6.5 mm", "Round", false, "White", "Silver", "Weak", "Very Good", "Clean", PearlNacreScale.GiaClassic2011, "Acceptable", PEARL_NOT_APPLICABLE, "1.98 ct (7.92 gr)", "Distinct shell bead nucleus on X-radiograph", 0L),
        ),
    )

    private fun formatFixed(value: Double, decimals: Int): String {
        val factor = 10.0.pow(decimals)
        val rounded = (value * factor).roundToInt() / factor
        val text = rounded.toString()
        val dot = text.indexOf('.')
        if (decimals == 0) return rounded.roundToInt().toString()
        if (dot < 0) return "$text.${"0".repeat(decimals)}"
        val currentDec = text.length - dot - 1
        return if (currentDec >= decimals) text.substring(0, dot + 1 + decimals) else text + "0".repeat(decimals - currentDec)
    }

    /**
     * Clean, independently authored Standard Edition public core dataset (zero restricted private extracts).
     * Private Scientific Edition replaces this cleanly with the enriched `assets/laboratories/pearls.sqlite`.
     */
    fun buildPublicCoreDataset(): PearlLabDataset {
        val src = PearlSource(
            id = "pearl_public_core",
            title = "MineralAtlas Pearl Laboratory Public Core",
            author = "MineralAtlas Scientific Core",
            publisher = "MineralAtlas",
            year = 2026,
            notes = "Independently compiled standard pearl nomenclature, weight geometry, and strand calculations for Standard Edition. Install Private Scientific Edition for full GIA/CIBJO/SSEF monographs and encyclopedia records.",
        )
        val warm = listOf(
            "Purplish Red" to "#A9325A", "Red" to "#C0392B", "Orangy Red" to "#D35436",
            "Reddish Orange" to "#DC7633", "Orange" to "#E67E22", "Yellowish Orange" to "#EB984E",
            "Orangy Yellow" to "#F5B041", "Yellow" to "#F4D03F", "Greenish Yellow" to "#D4DC53",
            "Yellowish Green" to "#9CCC65",
        ).mapIndexed { i, (name, hex) ->
            PearlHueSpec("pub.ph.${i + 1}", i + 1, name, "Warm", false, false, hex, "Illustrative warm pearl hue position.", src.id, "Public Core")
        }
        val cool = listOf(
            "Green" to "#43A047", "Bluish Green" to "#26A69A", "Blue-Green" to "#00897B",
            "Green-Blue" to "#00838F", "Greenish Blue" to "#0288D1", "Blue" to "#1E88E5",
            "Violet" to "#5E35B1", "Purple" to "#8E24AA", "Reddish Purple" to "#AB47BC",
        ).mapIndexed { i, (name, hex) ->
            PearlHueSpec("pub.ph.${i + 11}", i + 11, name, "Cool", false, false, hex, "Illustrative cool pearl hue position.", src.id, "Public Core")
        }
        val neutrals = listOf(
            PearlHueSpec("pub.pn.1", 20, "White", "Neutral", true, false, "#F5F5F5", "Achromatic neutral white.", src.id, "Public Core"),
            PearlHueSpec("pub.pn.2", 21, "Gray", "Neutral", true, false, "#90A4AE", "Achromatic neutral gray.", src.id, "Public Core"),
            PearlHueSpec("pub.pn.3", 22, "Black", "Neutral", true, false, "#263238", "Achromatic neutral black.", src.id, "Public Core"),
            PearlHueSpec("pub.pnn.1", 23, "Silver", "Near-Neutral", false, true, "#CFD8DC", "Near-neutral cool silver.", src.id, "Public Core"),
            PearlHueSpec("pub.pnn.2", 24, "Cream", "Near-Neutral", false, true, "#FFF3E0", "Near-neutral warm cream.", src.id, "Public Core"),
            PearlHueSpec("pub.pnn.3", 25, "Brown", "Near-Neutral", false, true, "#8D6E63", "Near-neutral brown.", src.id, "Public Core"),
        )
        val overtones = listOf(
            PearlOvertoneSpec("pub.ov.0", "None (Bodycolor Only)", "Neutral", "#FFFFFF", "Bodycolor only.", src.id, "Public Core"),
            PearlOvertoneSpec("pub.ov.1", "Rosé (Pink)", "Warm", "#F8BBD0", "Translucent pink overtone.", src.id, "Public Core"),
            PearlOvertoneSpec("pub.ov.2", "Silver", "Cool / Near-Neutral", "#CFD8DC", "Bright silver sheen.", src.id, "Public Core"),
            PearlOvertoneSpec("pub.ov.3", "Green", "Cool", "#81C784", "Translucent green overtone.", src.id, "Public Core"),
            PearlOvertoneSpec("pub.ov.4", "Peacock (Green with Pink/Purple)", "Multi-Overtone", "#26A69A", "Green with pink/purple iridescent accents.", src.id, "Public Core"),
            PearlOvertoneSpec("pub.ov.5", "Orient (Iridescent Rainbow)", "Phenomenon", "#80DEEA", "Multi-color rainbow iridescence.", src.id, "Public Core"),
        )
        val shapes = listOf(
            PearlShapeSpec("pub.sh.1", 1, "Round", "Spherical", true, "Single diameter (d)", "Sphere: V = π·d³/6", "Visually spherical.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.2", 2, "Near-round", "Spherical", true, "Min × max diameter", "Spheroid approx.", "Minor departure from spherical.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.3", 3, "Oval", "Symmetrical", true, "Length × width (× depth)", "Ellipsoid: V = π·L·W·D/6", "Symmetrical elongated outline.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.4", 4, "Button", "Symmetrical", true, "Diameter × height", "Oblate spheroid: V = π·d²·h/6", "Flattened circular dome outline.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.5", 5, "Drop", "Symmetrical", true, "Length × max width", "Tapered solid: V ≈ 0.88·π·W²·L/6", "Symmetrical pear/teardrop outline.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.6", 6, "Semi-baroque", "Baroque", true, "L × W × D", "Ellipsoid approx.", "Slightly irregular outline.", src.id, "Public Core"),
            PearlShapeSpec("pub.sh.7", 7, "Baroque", "Baroque", true, "L × W × D", "Approximate only; weigh directly", "Noticeably irregular asymmetric outline.", src.id, "Public Core"),
        )
        val species = listOf(
            PearlSpeciesProfile("pub.sp.1", "Akoya Cultured", "Pinctada fucata", "Akoya oyster", "Saltwater", "Bead-nucleated", "2–10 mm", "White, cream, silver", "Japan, China, Vietnam", true, "Classic round saltwater cultured pearl.", src.id, "Public Core"),
            PearlSpeciesProfile("pub.sp.2", "South Sea Cultured", "Pinctada maxima", "Silver/Gold-lipped oyster", "Saltwater", "Bead-nucleated", "9–20+ mm", "White, silver, golden", "Australia, Indonesia, Philippines, Myanmar", true, "Large thick-nacre saltwater cultured pearl.", src.id, "Public Core"),
            PearlSpeciesProfile("pub.sp.3", "Tahitian Cultured", "Pinctada margaritifera", "Black-lipped oyster", "Saltwater", "Bead-nucleated", "8–16+ mm", "Black, gray, green, peacock", "French Polynesia", true, "Naturally dark saltwater cultured pearl.", src.id, "Public Core"),
            PearlSpeciesProfile("pub.sp.4", "Freshwater Cultured", "Hyriopsis cumingii", "Triangle mussel", "Freshwater", "Tissue or bead-nucleated", "3–14+ mm", "White, pink, peach, lavender", "China", true, "Abundant freshwater cultured pearl.", src.id, "Public Core"),
            PearlSpeciesProfile("pub.sp.5", "Conch Pearl", "Strombus gigas", "Queen conch", "Saltwater (Natural)", "Natural non-nacreous", "3–12 mm", "Pink, salmon, orange", "Caribbean Sea", false, "Non-nacreous porcelain pearl with flame structure.", src.id, "Public Core"),
        )
        return PearlLabDataset(
            isPrivateDatabase = false,
            sources = mapOf(src.id to src),
            hues = warm + cool + neutrals,
            overtones = overtones,
            valueFactors = emptyList(),
            shapes = shapes,
            species = species,
            treatmentsTesting = listOf(
                PearlTreatmentTestingRecord("pub.tr.1", "Natural vs. Cultured Separation", "Laboratory Testing", "All pearls",
                    "Inspect drill holes under 10× magnification; never claim natural origin visually.",
                    "Definitive separation requires gemological laboratory X-radiography or micro-CT.",
                    "Always disclose cultured status and treatments per CIBJO/GIA guidance.", src.id, "Public Core"),
            ),
            strandStandards = listOf(
                PearlStrandStandard("pub.st.1", "Collar", "12–13 in.", "30–33 cm", "Mid-neck fit", "Standard necklace length.", src.id, "Public Core"),
                PearlStrandStandard("pub.st.2", "Choker", "14–16 in.", "36–41 cm", "Base of neck", "Standard necklace length.", src.id, "Public Core"),
                PearlStrandStandard("pub.st.3", "Princess", "17–19 in.", "43–48 cm", "Below collarbone", "Classic 18-in. length.", src.id, "Public Core"),
                PearlStrandStandard("pub.st.4", "Matinee", "20–24 in.", "51–61 cm", "Top of bust", "Standard necklace length.", src.id, "Public Core"),
                PearlStrandStandard("pub.st.5", "Opera", "30–36 in.", "76–91 cm", "Below bust / double", "Standard necklace length.", src.id, "Public Core"),
                PearlStrandStandard("pub.st.6", "Rope", "Over 36 in.", "Over 91 cm", "Multi-wrap / knotted", "Standard necklace length.", src.id, "Public Core"),
            ),
            terminology = listOf(
                PearlTerminologyEntry("pub.tm.1", "Momme & Pearl Grain", "Weight Units", "1 momme = 3.75 g = 18.75 ct; 1 pearl grain = 0.25 ct = 0.05 g.", src.id, "Public Core"),
            ),
            studies = emptyList(),
        )
    }
}
