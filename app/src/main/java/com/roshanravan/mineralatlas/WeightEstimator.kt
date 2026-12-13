package com.roshanravan.mineralatlas

import kotlin.math.PI

internal const val WEIGHT_REFERENCE_VERSION = 1
internal const val CARMONA = "https://www.gia.edu/gems-gemology/fall-1998-estimating-weights-mounted-stones-carmona"

internal enum class Outline { Round, Oval, Cushion, Rectangle, Square, Pear, Marquise, Heart, Triangle, Octagon, Hexagon, Kite, Shield, Custom }
internal enum class CutStyle { Brilliant, Step, Mixed, Historic, Cabochon, Bead, Pearl, Other }
internal enum class WeightMethod(val label: String) {
    Published("Carmona empirical coefficient"),
    AppraisalCabochon("GIA appraisal cabochon coefficient"),
    AppraisalDiamond("GIA appraisal diamond coefficient"), Sphere("Spherical volume approximation"),
    Ellipsoid("Ellipsoidal volume approximation"), Unverified("Calculation method unverified");

    val correctionRange: ClosedFloatingPointRange<Double>?
        get() = when (this) {
            Published -> -25.0..40.0
            AppraisalCabochon -> 0.0..6.0
            AppraisalDiamond -> 0.0..10.0
            else -> null
        }
}

internal enum class EstimatorCut(
    val label: String, val outline: Outline, val style: CutStyle, val coefficient: Double? = null,
    val method: WeightMethod = if (coefficient == null) WeightMethod.Unverified else WeightMethod.Published
) {
    Round("Round brilliant", Outline.Round, CutStyle.Brilliant, .00200),
    Oval("Oval brilliant", Outline.Oval, CutStyle.Brilliant, .00210),
    Cushion("Cushion brilliant", Outline.Cushion, CutStyle.Brilliant, .00235),
    SquareCushion("Square cushion", Outline.Cushion, CutStyle.Brilliant, .00235),
    ElongatedCushion("Elongated cushion brilliant", Outline.Cushion, CutStyle.Brilliant, .00235),
    Emerald("Rectangular emerald cut", Outline.Octagon, CutStyle.Step, .00270),
    Asscher("Asscher cut", Outline.Octagon, CutStyle.Step),
    Radiant("Rectangular radiant", Outline.Octagon, CutStyle.Mixed, .00260),
    Princess("Rectangular princess with keel", Outline.Rectangle, CutStyle.Brilliant, .00290),
    Pear("Pear shape", Outline.Pear, CutStyle.Brilliant, .00200),
    Marquise("Marquise", Outline.Marquise, CutStyle.Brilliant),
    Heart("Heart with medium cleft", Outline.Heart, CutStyle.Brilliant, .00195),
    Trillion("Trillion", Outline.Triangle, CutStyle.Brilliant),
    Trilliant("Trilliant", Outline.Triangle, CutStyle.Brilliant),
    Baguette("Straight baguette", Outline.Rectangle, CutStyle.Step),
    TaperedBaguette("Tapered baguette", Outline.Rectangle, CutStyle.Step),
    SquareStep("Square step cut", Outline.Square, CutStyle.Step, .00250),
    RectangleStep("Rectangular step cut with keel", Outline.Rectangle, CutStyle.Step, .00300),
    Octagonal("Octagonal cut", Outline.Octagon, CutStyle.Mixed),
    Hexagonal("Hexagonal cut", Outline.Hexagon, CutStyle.Mixed),
    Kite("Kite cut", Outline.Kite, CutStyle.Mixed),
    Shield("Shield cut", Outline.Shield, CutStyle.Mixed),
    OldEuropean("Old European cut", Outline.Round, CutStyle.Historic),
    OldMine("Old Mine cut", Outline.Cushion, CutStyle.Historic),
    Transitional("Transitional cut", Outline.Round, CutStyle.Historic),
    Single("Single cut", Outline.Round, CutStyle.Historic),
    Rose("Rose cut", Outline.Round, CutStyle.Historic),
    DoubleRose("Double rose cut", Outline.Round, CutStyle.Historic),
    Briolette("Briolette", Outline.Pear, CutStyle.Historic),
    RoundCab("Round cabochon", Outline.Round, CutStyle.Cabochon, .00270),
    OvalCab("Oval cabochon", Outline.Oval, CutStyle.Cabochon, .00270),
    Sugarloaf("Sugarloaf cabochon", Outline.Cushion, CutStyle.Cabochon),
    DoubleCab("Double cabochon", Outline.Oval, CutStyle.Cabochon),
    Bead("Spherical bead", Outline.Round, CutStyle.Bead, method = WeightMethod.Sphere),
    Pearl("Spherical pearl", Outline.Round, CutStyle.Pearl, method = WeightMethod.Sphere),
    OvalPearl("Oval pearl", Outline.Oval, CutStyle.Pearl, method = WeightMethod.Ellipsoid),
    Custom("Other or custom shape", Outline.Custom, CutStyle.Other),
    DiamondRound("Diamond round brilliant", Outline.Round, CutStyle.Brilliant, .0061, WeightMethod.AppraisalDiamond),
    DiamondOval("Diamond oval brilliant", Outline.Oval, CutStyle.Brilliant, .0062, WeightMethod.AppraisalDiamond),
    AppraisalRoundCab("Round cabochon · GIA appraisal", Outline.Round, CutStyle.Cabochon, .0026, WeightMethod.AppraisalCabochon),
    AppraisalOvalCab("Oval cabochon · GIA appraisal", Outline.Oval, CutStyle.Cabochon, .0026, WeightMethod.AppraisalCabochon),
    ShallowRoundCab("Shallow round cabochon · GIA appraisal", Outline.Round, CutStyle.Cabochon, .0029, WeightMethod.AppraisalCabochon),
    ShallowOvalCab("Shallow oval cabochon · GIA appraisal", Outline.Oval, CutStyle.Cabochon, .0029, WeightMethod.AppraisalCabochon);

    val diameterBased get() = outline == Outline.Round
    val faceted get() = when (style) {
        CutStyle.Brilliant, CutStyle.Step, CutStyle.Mixed, CutStyle.Historic -> true
        else -> false
    }
}

internal data class WeightSpec(val length: Double, val width: Double, val depth: Double, val sg: Double,
    val correction: Double, val sgRange: Interval? = null)
internal data class WeightEstimate(val base: Double, val carats: Double, val grams: Double, val range: Interval?)
internal sealed interface WeightResult {
    data class Valid(val estimate: WeightEstimate) : WeightResult
    data class Invalid(val reason: String) : WeightResult
}

internal enum class WeightUnknown(val label: String) {
    Overall("Overall dimensions"), Depth("Depth"), Length("Length"), Width("Width")
}

internal data class ReverseProportions(val ratio: Double, val depthPercent: Double)

internal fun defaultReverseProportions(cut: EstimatorCut): ReverseProportions = when {
    cut.method == WeightMethod.Sphere -> ReverseProportions(1.0, 100.0)
    cut.diameterBased && cut == EstimatorCut.ShallowRoundCab -> ReverseProportions(1.0, 35.0)
    cut.diameterBased && cut.style == CutStyle.Cabochon -> ReverseProportions(1.0, 50.0)
    cut.diameterBased -> ReverseProportions(1.0, 60.0)
    cut == EstimatorCut.ShallowOvalCab -> ReverseProportions(1.25, 35.0)
    cut.style == CutStyle.Cabochon -> ReverseProportions(1.25, 50.0)
    cut == EstimatorCut.OvalPearl -> ReverseProportions(1.25, 100.0)
    cut.outline == Outline.Square || cut == EstimatorCut.SquareCushion -> ReverseProportions(1.0, 65.0)
    cut == EstimatorCut.Princess -> ReverseProportions(1.0, 70.0)
    cut == EstimatorCut.Heart -> ReverseProportions(1.0, 60.0)
    cut == EstimatorCut.Pear -> ReverseProportions(1.50, 60.0)
    cut == EstimatorCut.Cushion -> ReverseProportions(1.20, 65.0)
    cut == EstimatorCut.ElongatedCushion -> ReverseProportions(1.30, 65.0)
    cut == EstimatorCut.Emerald || cut == EstimatorCut.Radiant || cut == EstimatorCut.RectangleStep -> ReverseProportions(1.33, 65.0)
    cut == EstimatorCut.Oval || cut == EstimatorCut.DiamondOval -> ReverseProportions(1.33, 60.0)
    else -> ReverseProportions(1.25, 60.0)
}

internal sealed interface ReverseWeightResult {
    data class Valid(
        val spec: WeightSpec,
        val verifiedCarats: Double,
        val ratio: Double,
        val depthPercent: Double
    ) : ReverseWeightResult

    data class Invalid(val reason: String) : ReverseWeightResult
}

internal fun solveWeightDimensionsDetailed(
    cut: EstimatorCut,
    unknown: WeightUnknown,
    target: Double,
    known: WeightSpec,
    ratio: Double = 1.0,
    depthFraction: Double = 1.0
): ReverseWeightResult {
    if (cut.method == WeightMethod.Unverified) {
        return ReverseWeightResult.Invalid("A validated calculation method is unavailable for this cut.")
    }
    if (!positive(target)) {
        return ReverseWeightResult.Invalid("Enter a positive target carat weight.")
    }
    val round = cut.diameterBased
    val sphere = cut.method == WeightMethod.Sphere
    if (sphere && unknown != WeightUnknown.Overall) {
        return ReverseWeightResult.Invalid("Spherical models use a single diameter for all axes.")
    }
    val seed = when (unknown) {
        WeightUnknown.Overall -> {
            val proportions = if (round) 1.0 else ratio
            val depth = if (sphere) 1.0 else depthFraction
            if (!proportions.isFinite() || proportions < 1.0) {
                return ReverseWeightResult.Invalid("Enter a length-to-width ratio of at least 1.0.")
            }
            if (!depth.isFinite() || depth <= 0.0) {
                return ReverseWeightResult.Invalid("Enter a positive depth percentage.")
            }
            known.copy(length = proportions, width = 1.0, depth = depth)
        }
        WeightUnknown.Depth -> known.copy(
            depth = minOf(1.0, known.length),
            width = if (round) known.length else known.width
        )
        WeightUnknown.Length -> if (round) known.copy(length = 1.0, width = 1.0)
            else known.copy(length = maxOf(known.width, if (cut.method == WeightMethod.Ellipsoid) known.depth else 0.0))
        WeightUnknown.Width -> if (round) known.copy(length = 1.0, width = 1.0)
            else known.copy(width = known.length)
    }
    val seedEstimate = estimateWeight(cut, seed)
    val seedWeight = when (seedEstimate) {
        is WeightResult.Valid -> seedEstimate.estimate.carats
        is WeightResult.Invalid -> return ReverseWeightResult.Invalid(seedEstimate.reason)
    }
    val multiplier = target / seedWeight
    if (!positive(multiplier)) {
        return ReverseWeightResult.Invalid("The target weight is outside this model's supported range.")
    }
    val solution = when {
        unknown == WeightUnknown.Overall -> Math.cbrt(multiplier).let { scale ->
            seed.copy(length = seed.length * scale, width = seed.width * scale, depth = seed.depth * scale)
        }
        unknown == WeightUnknown.Depth -> seed.copy(depth = seed.depth * multiplier)
        round -> kotlin.math.sqrt(multiplier).let { seed.copy(length = it, width = it) }
        cut.method == WeightMethod.AppraisalDiamond -> {
            val axisSum = (seed.length + seed.width) * kotlin.math.sqrt(multiplier)
            if (unknown == WeightUnknown.Length) seed.copy(length = axisSum - seed.width)
            else seed.copy(width = axisSum - seed.length)
        }
        unknown == WeightUnknown.Length -> seed.copy(length = seed.length * multiplier)
        else -> seed.copy(width = seed.width * multiplier)
    }
    val verification = estimateWeight(cut, solution)
    val verified = when (verification) {
        is WeightResult.Valid -> verification.estimate.carats
        is WeightResult.Invalid -> return ReverseWeightResult.Invalid(verification.reason)
    }
    if (kotlin.math.abs(verified / target - 1.0) >= 1e-9) {
        return ReverseWeightResult.Invalid("The solved dimensions did not pass forward consistency verification.")
    }
    return ReverseWeightResult.Valid(
        spec = solution,
        verifiedCarats = verified,
        ratio = solution.length / solution.width,
        depthPercent = (solution.depth / solution.width) * 100.0
    )
}

internal fun solveWeightDimensions(
    cut: EstimatorCut,
    unknown: WeightUnknown,
    target: Double,
    known: WeightSpec,
    ratio: Double = 1.0,
    depthFraction: Double = 1.0
): WeightSpec? = (solveWeightDimensionsDetailed(cut, unknown, target, known, ratio, depthFraction)
    as? ReverseWeightResult.Valid)?.spec

private val decimalInput = Regex("[+-]?(?:[0-9]+(?:[.,][0-9]+)?|[.,][0-9]+)")
internal fun parseWeightNumber(value: String): Double? =
    value.trim().takeIf(decimalInput::matches)?.replace(',', '.')?.toDoubleOrNull()?.takeIf(Double::isFinite)

internal fun estimateWeight(cut: EstimatorCut, spec: WeightSpec): WeightResult {
    fun invalid(reason: String) = WeightResult.Invalid(reason)
    if (cut.method == WeightMethod.Unverified) return invalid("A validated calculation method is unavailable for this cut.")
    val (length, width, depth, sg, correction, sgRange) = spec
    if (listOf(length, width, depth).any { !it.isFinite() || it <= 0 || it > 1000 })
        return invalid("Enter positive dimensions up to 1,000 mm.")
    if (!sg.isFinite() || sg <= 0 || sg > 30) return invalid("Enter a specific gravity above 0 and at most 30.")
    if (width > length) return invalid("Length must be the largest face-up dimension. Check the length and width.")
    if (cut.method == WeightMethod.Sphere && (length != width || length != depth))
        return invalid("The spherical model requires one diameter for all three axes.")
    if (cut.method == WeightMethod.Ellipsoid && depth > length)
        return invalid("Use the longest axis as length for the ellipsoidal model.")
    val allowed = cut.method.correctionRange ?: (0.0..0.0)
    if (correction !in allowed)
        return invalid("The selected method permits a correction from ${allowed.start} to ${allowed.endInclusive}%.")
    if (cut.method == WeightMethod.AppraisalDiamond && correction != 0.0 && correction !in 2.0..4.0 && correction !in 5.0..10.0)
        return invalid("Enter 0%, 2–4% or 5–10%, as appropriate for the measured girdle.")
    if (cut.method == WeightMethod.AppraisalCabochon && correction != 0.0 && correction !in 2.0..6.0)
        return invalid("Enter 0% or a 2–6% correction for a bulging profile.")
    if (sgRange != null && (sgRange.low > sg || sgRange.high < sg || sgRange.low <= 0 || sgRange.high > 30 ||
            !sgRange.low.isFinite() || !sgRange.high.isFinite()))
        return invalid("The SG interval must be valid and contain the selected value.")
    val coefficient = cut.coefficient ?: (PI / 1200.0)
    val diamondModel = cut.method == WeightMethod.AppraisalDiamond
    val averageDiameter = (length + width) / 2
    val base = if (diamondModel) averageDiameter * averageDiameter * depth * coefficient
        else length * width * depth * sg * coefficient
    val final = base * (1 + correction / 100)
    if (!positive(final)) return invalid("The calculated weight is outside the supported range.")
    val range = sgRange?.takeIf { !diamondModel && it.low != it.high }?.let { Interval(final * (it.low / sg), final * (it.high / sg)) }
    return WeightResult.Valid(WeightEstimate(base, final, final * .2, range))
}

internal enum class GemMaterial(val label: String) {
    Natural("Natural mineral or gem material"), Synthetic("Laboratory-grown material"),
    Organic("Organic material"), Biogenic("Biogenic material"), Amorphous("Amorphous material"),
    Aggregate("Rock or mineral aggregate"), Composite("Composite material")
}

internal data class GemSource(val title: String, val author: String, val date: String, val url: String,
    val applies: String, val verification: String, val limitations: String)
internal data class EstimatorGem(val name: String, val species: String?, val variety: String?, val material: GemMaterial,
    val sg: Interval?, val source: GemSource?, val aliases: List<String>) {
    fun matches(query: String): Boolean =
        (listOfNotNull(name, species, variety) + aliases).any { normalizeQuery(it).contains(normalizeQuery(query)) }
}

internal fun readEstimatorGems(lines: Sequence<String>): List<EstimatorGem> = lines.filter(String::isNotBlank).map { line ->
    val row = line.split('|')
    require(row.size == 10)
    fun value(index: Int) = row[index].takeUnless { it == "-" }
    val low = value(4)?.toDouble()
    val high = value(5)?.toDouble()
    val source = value(6)?.let {
        val title = row[7]
        GemSource(title, row[8], row[9].substringBefore(';', "Undated"),
            it, "Specific gravity", "Published reference checked", row[9].substringAfter(';', row[9]))
    }
    require((low == null) == (high == null) && (low == null) == (source == null))
    require(low == null || (positive(low) && high != null && high >= low && high <= 30))
    val aliases = when (row[0]) {
        "Rock Crystal" -> listOf("clear quartz")
        "Sphene (Titanite)" -> listOf("sphene", "titanite")
        "Laboratory-grown Diamond" -> listOf("lab diamond", "synthetic diamond")
        "Cubic Zirconia" -> listOf("CZ")
        "YAG" -> listOf("yttrium aluminium garnet")
        "GGG" -> listOf("gadolinium gallium garnet")
        else -> emptyList()
    }
    EstimatorGem(row[0], value(1), value(2), GemMaterial.valueOf(row[3]),
        if (low != null && high != null) Interval(low, high) else null, source, aliases)
}.sortedBy { normalizeQuery(it.name) }.toList().also { entries ->
    require(entries.map { normalizeQuery(it.name) }.distinct().size == entries.size)
}

internal fun enrichEstimatorGemsFromAtlas(gems: List<EstimatorGem>, atlas: AtlasData): List<EstimatorGem> {
    val ready = atlas as? AtlasData.Ready ?: return gems
    val byKey = mutableMapOf<String, MutableList<AtlasMaterial>>()
    ready.materials.forEach { material ->
        if (AtlasNumber.SG !in material.numbers) return@forEach
        val keys = (listOfNotNull(material.name, material.profileName) + material.aliases)
            .map(::normalizeQuery).filter(String::isNotBlank).distinct()
        keys.forEach { key -> byKey.getOrPut(key) { mutableListOf() }.add(material) }
    }
    return gems.map { gem ->
        if (gem.sg != null) return@map gem
        val candidates = (listOf(gem.name) + gem.aliases + listOfNotNull(gem.species))
            .map(::normalizeQuery)
            .firstNotNullOfOrNull { key -> byKey[key]?.firstOrNull() }
            ?: return@map gem
        val sg = candidates.numbers[AtlasNumber.SG] ?: return@map gem
        gem.copy(
            sg = sg,
            source = GemSource(
                title = "${ready.source} · Chart ${candidates.chart}, row ${candidates.row}",
                author = "Gemological Institute of America",
                date = "1992",
                url = "",
                applies = "Specific gravity (${candidates.name})",
                verification = "Local private GIA Chart reference",
                limitations = "Documented chart SG range for ${candidates.name}; midpoint is used as the representative starting value."
            )
        )
    }
}

internal val weightMethodSources = mapOf(
    WeightMethod.Published to GemSource("Estimating Weights of Mounted Colored Stones", "Charles I. Carmona",
        "Fall 1998", CARMONA, "Outline coefficients and profile-adjustment method", "Published empirical model",
        "Calibrated stones and specified outlines. Outline and profile departures require judgment."),
    WeightMethod.AppraisalCabochon to GemSource("Gems and Jewelry Appraising · Weight Estimation Formulas, p. 176",
        "GIA formula reproduced in the appraisal reference", "1988", "",
        "Single domes. Separate normal and shallow coefficients.", "Published empirical model",
        "Manual bulge correction is capped at 6%. Double domes and sugarloaf profiles are excluded."),
    WeightMethod.AppraisalDiamond to GemSource("Gems and Jewelry Appraising · Weight Estimation Formulas, p. 176",
        "GIA formula reproduced in the appraisal reference", "1988", "",
        "Round and oval diamond. Diameter is averaged for ovals.", "Published empirical model",
        "Baseline represents a thin-to-medium girdle. The supplied thicker-girdle bands are +2–4% and +5–10%."),
    WeightMethod.Sphere to GemSource("Sphere and ellipsoid volume", "OpenStax", "2016",
        "https://openstax.org/books/calculus-volume-3/pages/5-5-triple-integrals-in-cylindrical-and-spherical-coordinates",
        "Sphere V = πD³/6. Uniform density and SG-to-density convention for mass.", "Approximate geometric model",
        "Smooth solid sphere. Drill holes, shape departures, cavities and uneven density are excluded from the volume model."),
    WeightMethod.Ellipsoid to GemSource("Volume under changes of variables", "OpenStax", "2016",
        "https://openstax.org/books/calculus-volume-3/pages/5-7-change-of-variables-in-multiple-integrals",
        "Ellipsoid V = πLWD/6 using three full axis lengths.", "Approximate geometric model",
        "Smooth solid ellipsoid with uniform density. Irregular and hollow pearls need a different model.")
)

internal fun weightInput(fields: Map<WeightField, String>, cut: EstimatorCut, gem: EstimatorGem?): WeightResult {
    if (cut.method == WeightMethod.Unverified) return WeightResult.Invalid("Calculation method unverified for this cut.")
    if (cut.method == WeightMethod.AppraisalDiamond && gem != null && gem.species != "Diamond")
        return WeightResult.Invalid("Use the diamond appraisal formula only for diamond.")
    if (cut.method in setOf(WeightMethod.Published, WeightMethod.AppraisalCabochon) && gem?.species == "Diamond")
        return WeightResult.Invalid("This published coefficient is for colored stones. A diamond-specific estimate is unavailable for the selected cut.")
    fun number(field: WeightField) = parseWeightNumber(fields[field].orEmpty())
    val length = number(WeightField.Length) ?: return WeightResult.Invalid("Enter the length or diameter in millimeters.")
    val paired = cut.diameterBased && fields[WeightField.DiameterPair] == "true"
    val width = if (cut.diameterBased && !paired) length else number(WeightField.Width)
        ?: return WeightResult.Invalid(if (paired) "Enter the minimum diameter." else "Enter the width.")
    if (paired && width > length) return WeightResult.Invalid("Maximum diameter must be at least the minimum diameter.")
    val average = if (paired) (length + width) / 2.0 else length
    if (paired && (length !in 0.0..1000.0 || width <= 0.0 || length <= 0.0))
        return WeightResult.Invalid("Enter positive diameters up to 1,000 mm.")
    val depth = if (cut.method == WeightMethod.Sphere) average else number(WeightField.Depth)
        ?: return WeightResult.Invalid("Enter total depth in millimeters.")
    val sg = if (cut.method == WeightMethod.AppraisalDiamond) 1.0 else number(WeightField.Sg) ?: return WeightResult.Invalid("Enter specific gravity or choose a sourced gemstone.")
    val adjustment = if (cut.method.correctionRange != null && fields[WeightField.Advanced] == "true") {
        val field = fields[WeightField.Correction]
        if (field.isNullOrBlank()) 0.0 else parseWeightNumber(field)
            ?: return WeightResult.Invalid("Enter a valid signed percentage for the manual adjustment.")
    } else 0.0
    return estimateWeight(cut, WeightSpec(average, if (cut.diameterBased) average else width, depth, sg, adjustment,
        gem?.sg?.takeUnless { fields[WeightField.SgOverride] == "true" || cut.method == WeightMethod.AppraisalDiamond }))
}
