package com.roshanravan.mineralatlas.color

import kotlin.math.*

/**
 * Pure-Kotlin scientific colorimetry, spectral integration, and optical surface physics engine (Phase V Reconciled).
 * Zero Android framework imports; zero third-party runtime dependencies.
 *
 * Reconciled Standards (Phases III–V):
 * - CIE 15:2018 (CIE 1931 2-deg XYZ, xyY, CIELAB, CIELCh, Standard Illuminants D65, D55, C, A)
 * - Sharma, Wu & Dalal (2005), Color Res. Appl. 30(1) (CIEDE2000)
 * - Lam (1985) / ICC v4 (Bradford Chromatic Adaptation Transform)
 * - IEC 61966-2-1:1999 (sRGB primaries & transfer function) + Display P3 (D65)
 * - Ottosson (2020) & W3C CSS Color Module Level 4 (exact-D65 OKLab/OKLCH)
 * - Newhall, Nickerson & Judd (1943) & ASTM D1535-08 (Munsell Value MgO=102.568 -> 100.000)
 * - Liu et al. (1994) & Sun et al. (2017) (Cross-illuminant color-change adapted appearance comparison)
 */
enum class ColorDataBasis {
    SCIENTIFIC_MEASUREMENT,
    USER_OBSERVATION,
    EDUCATIONAL_SIMULATION,
    EXPERIMENTAL_ESTIMATE,
}

enum class StandardIlluminant(
    val code: String,
    val cctKelvin: Int,
    val whiteX: Double,
    val whiteY: Double,
    val whiteZ: Double,
) {
    // Exact IEC 61966-2-1 D65 white point (x=0.3127, y=0.3290) for machine-epsilon sRGB & CSS4 OKLab parity
    D65("D65", 6504, 0.3127 / 0.3290, 1.0, (1.0 - 0.3127 - 0.3290) / 0.3290),
    D55("D55", 5503, 0.95682, 1.0, 0.92149),
    C("C", 6774, 0.98074, 1.0, 1.18232),
    A("A", 2856, 1.09850, 1.0, 0.35585),
}

data class CieXyz(
    val x: Double,
    val y: Double,
    val z: Double,
    val illuminant: StandardIlluminant = StandardIlluminant.D65,
)

data class CieXyy(
    val x: Double,
    val y: Double,
    val luminanceY: Double, // Normalized perfect-reflecting-diffuser scale [0.0, 1.0] (ASTM D1535-08)
    val illuminant: StandardIlluminant = StandardIlluminant.D65,
)

data class CieLab(
    val l: Double,
    val a: Double,
    val b: Double,
    val illuminant: StandardIlluminant = StandardIlluminant.D65,
) {
    val chroma: Double get() = hypot(a, b)
    val hueDeg: Double
        get() = if (chroma < 1e-12) 0.0 else ((Math.toDegrees(atan2(b, a)) % 360.0) + 360.0) % 360.0
}

data class OkLab(val l: Double, val a: Double, val b: Double)
data class OkLch(val l: Double, val c: Double, val hDeg: Double)

data class GamutMappedRgb(
    val r: Double,
    val g: Double,
    val b: Double,
    val isInSrgbGamut: Boolean,
    val isInDisplayP3Gamut: Boolean,
    val p3R: Double,
    val p3G: Double,
    val p3B: Double,
    val gamutDeltaE00: Double,
) {
    fun toHex(): String {
        val ri = (r * 255.0).roundToInt().coerceIn(0, 255)
        val gi = (g * 255.0).roundToInt().coerceIn(0, 255)
        val bi = (b * 255.0).roundToInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(ri, gi, bi)
    }
}

data class OpticalPhysicsResult(
    val refractiveIndex: Double,
    val criticalAngleDeg: Double,
    val brewsterAngleDeg: Double,
    val normalFresnelReflectance: Double,
)

data class CieCmfRow(
    val nm: Int,
    val xBar: Double,
    val yBar: Double,
    val zBar: Double,
    val sD65: Double,
    val sD55: Double,
    val sA: Double,
)

data class SpectralSample(
    val nm: Double,
    val transmittance: Double,
)

data class SpectralIntegrationResult(
    val illuminant: StandardIlluminant,
    val xyz: CieXyz,
    val lab: CieLab,
    val okLch: OkLch,
    val mappedRgb: GamutMappedRgb,
    val basis: ColorDataBasis,
)

data class SpectralColorChangeResult(
    val daylightIlluminant: StandardIlluminant,
    val incandescentIlluminant: StandardIlluminant,
    val daylightXyz: CieXyz,
    val daylightLab: CieLab,
    val daylightOkLch: OkLch,
    val incandescentXyz: CieXyz,
    val incandescentLab: CieLab,
    val incandescentOkLch: OkLch,
    val hueShiftDeg: Double,
    val adaptedAppearanceDeltaE2000: Double,
    val basis: ColorDataBasis,
)

object GemColorEngine {
    const val MUNSELL_1943_MGO_SCALE = 102.568

    private const val LAB_EPS = 216.0 / 24389.0
    private const val LAB_KAPPA = 24389.0 / 27.0

    // Bradford cone-response matrix (Lam 1985 / ICC v4)
    private val M_BRADFORD = arrayOf(
        doubleArrayOf(0.8951000, 0.2664000, -0.1614000),
        doubleArrayOf(-0.7502000, 1.7135000, 0.0367000),
        doubleArrayOf(0.0389000, -0.0685000, 1.0296000),
    )
    private val M_BRADFORD_INV = invert3x3(M_BRADFORD)

    // Analytically derived IEC 61966-2-1 sRGB <-> XYZ(D65) & Display P3 <-> XYZ(D65) matrices
    private val M_SRGB_TO_XYZ = deriveRgbToXyzMatrix(0.64, 0.33, 0.30, 0.60, 0.15, 0.06, StandardIlluminant.D65)
    private val M_XYZ_TO_SRGB = invert3x3(M_SRGB_TO_XYZ)
    private val M_P3_TO_XYZ = deriveRgbToXyzMatrix(0.680, 0.320, 0.265, 0.690, 0.150, 0.060, StandardIlluminant.D65)
    private val M_XYZ_TO_P3 = invert3x3(M_P3_TO_XYZ)

    // W3C CSS Color Module Level 4 exact-D65 OKLab matrices (white residual < 5e-16)
    private val M1_OKLAB_CSS4 = arrayOf(
        doubleArrayOf(0.8190224379967030, 0.3619062600528904, -0.1288737815209879),
        doubleArrayOf(0.0329836539323885, 0.9292868615863434, 0.0361446663506424),
        doubleArrayOf(0.0481771893596242, 0.2642395317527308, 0.6335478284694309),
    )
    private val M2_OKLAB_CSS4 = arrayOf(
        doubleArrayOf(0.2104542683093140, 0.7936177747023054, -0.0040720430116193),
        doubleArrayOf(1.9779985324311684, -2.4285922420485799, 0.4505937096174110),
        doubleArrayOf(0.0259040424655478, 0.7827717124575296, -0.8086757549230774),
    )
    private val M1_OKLAB_INV = invert3x3(M1_OKLAB_CSS4)
    private val M2_OKLAB_INV = invert3x3(M2_OKLAB_CSS4)

    fun mul3(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )

    fun mulMat3(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> =
        Array(3) { i ->
            DoubleArray(3) { j ->
                a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j]
            }
        }

    fun invert3x3(m: Array<DoubleArray>): Array<DoubleArray> {
        val a = m[0][0]; val b = m[0][1]; val c = m[0][2]
        val d = m[1][0]; val e = m[1][1]; val f = m[1][2]
        val g = m[2][0]; val h = m[2][1]; val i = m[2][2]
        val det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)
        require(abs(det) > 1e-18) { "Singular 3x3 matrix" }
        return arrayOf(
            doubleArrayOf((e * i - f * h) / det, (c * h - b * i) / det, (b * f - c * e) / det),
            doubleArrayOf((f * g - d * i) / det, (a * i - c * g) / det, (c * d - a * f) / det),
            doubleArrayOf((d * h - e * g) / det, (b * g - a * h) / det, (a * e - b * d) / det),
        )
    }

    private fun deriveRgbToXyzMatrix(
        rx: Double, ry: Double, gx: Double, gy: Double, bx: Double, by: Double, white: StandardIlluminant
    ): Array<DoubleArray> {
        val p = arrayOf(
            doubleArrayOf(rx / ry, gx / gy, bx / by),
            doubleArrayOf(1.0, 1.0, 1.0),
            doubleArrayOf((1.0 - rx - ry) / ry, (1.0 - gx - gy) / gy, (1.0 - bx - by) / by),
        )
        val s = mul3(invert3x3(p), doubleArrayOf(white.whiteX, white.whiteY, white.whiteZ))
        return Array(3) { r -> DoubleArray(3) { c -> p[r][c] * s[c] } }
    }

    fun xyyToXyz(xyy: CieXyy): CieXyz {
        require(xyy.x.isFinite() && xyy.y.isFinite() && xyy.luminanceY.isFinite()) { "Non-finite xyY input" }
        if (xyy.y <= 1e-12 || xyy.luminanceY <= 0.0) return CieXyz(0.0, 0.0, 0.0, xyy.illuminant)
        return CieXyz(
            x = xyy.x * xyy.luminanceY / xyy.y,
            y = xyy.luminanceY,
            z = (1.0 - xyy.x - xyy.y) * xyy.luminanceY / xyy.y,
            illuminant = xyy.illuminant,
        )
    }

    fun xyzToXyy(xyz: CieXyz): CieXyy {
        require(xyz.x.isFinite() && xyz.y.isFinite() && xyz.z.isFinite()) { "Non-finite XYZ input" }
        val sum = xyz.x + xyz.y + xyz.z
        if (sum <= 1e-12) {
            val ws = xyz.illuminant.whiteX + xyz.illuminant.whiteY + xyz.illuminant.whiteZ
            return CieXyy(xyz.illuminant.whiteX / ws, xyz.illuminant.whiteY / ws, 0.0, xyz.illuminant)
        }
        return CieXyy(xyz.x / sum, xyz.y / sum, xyz.y, xyz.illuminant)
    }

    fun bradfordMatrix(src: StandardIlluminant, dst: StandardIlluminant): Array<DoubleArray> {
        if (src == dst) {
            return arrayOf(
                doubleArrayOf(1.0, 0.0, 0.0),
                doubleArrayOf(0.0, 1.0, 0.0),
                doubleArrayOf(0.0, 0.0, 1.0),
            )
        }
        val cs = mul3(M_BRADFORD, doubleArrayOf(src.whiteX, src.whiteY, src.whiteZ))
        val cd = mul3(M_BRADFORD, doubleArrayOf(dst.whiteX, dst.whiteY, dst.whiteZ))
        val diag = arrayOf(
            doubleArrayOf(cd[0] / cs[0], 0.0, 0.0),
            doubleArrayOf(0.0, cd[1] / cs[1], 0.0),
            doubleArrayOf(0.0, 0.0, cd[2] / cs[2]),
        )
        return mulMat3(M_BRADFORD_INV, mulMat3(diag, M_BRADFORD))
    }

    fun adaptIlluminant(xyz: CieXyz, target: StandardIlluminant): CieXyz {
        if (xyz.illuminant == target) return xyz
        val m = bradfordMatrix(xyz.illuminant, target)
        val out = mul3(m, doubleArrayOf(xyz.x, xyz.y, xyz.z))
        return CieXyz(out[0], out[1], out[2], target)
    }

    private fun labF(t: Double): Double = if (t > LAB_EPS) cbrt(t) else (LAB_KAPPA * t + 16.0) / 116.0
    private fun labFInv(f: Double): Double {
        val f3 = f * f * f
        return if (f3 > LAB_EPS) f3 else (116.0 * f - 16.0) / LAB_KAPPA
    }

    fun xyzToLab(xyz: CieXyz): CieLab {
        require(xyz.x.isFinite() && xyz.y.isFinite() && xyz.z.isFinite()) { "Non-finite XYZ input" }
        val ill = xyz.illuminant
        val fx = labF(xyz.x / ill.whiteX)
        val fy = labF(xyz.y / ill.whiteY)
        val fz = labF(xyz.z / ill.whiteZ)
        return CieLab(116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz), ill)
    }

    fun labToXyz(lab: CieLab): CieXyz {
        require(lab.l.isFinite() && lab.a.isFinite() && lab.b.isFinite()) { "Non-finite Lab input" }
        val ill = lab.illuminant
        val fy = (lab.l + 16.0) / 116.0
        val fx = fy + lab.a / 500.0
        val fz = fy - lab.b / 200.0
        return CieXyz(labFInv(fx) * ill.whiteX, labFInv(fy) * ill.whiteY, labFInv(fz) * ill.whiteZ, ill)
    }

    fun xyzD65ToOkLab(xyz: CieXyz): OkLab {
        val d65 = if (xyz.illuminant == StandardIlluminant.D65) xyz else adaptIlluminant(xyz, StandardIlluminant.D65)
        val lms = mul3(M1_OKLAB_CSS4, doubleArrayOf(d65.x, d65.y, d65.z))
        val lmsC = doubleArrayOf(cbrt(lms[0]), cbrt(lms[1]), cbrt(lms[2]))
        val ok = mul3(M2_OKLAB_CSS4, lmsC)
        return OkLab(ok[0], ok[1], ok[2])
    }

    fun okLabToXyzD65(ok: OkLab): CieXyz {
        val lmsC = mul3(M2_OKLAB_INV, doubleArrayOf(ok.l, ok.a, ok.b))
        val lms = doubleArrayOf(lmsC[0] * lmsC[0] * lmsC[0], lmsC[1] * lmsC[1] * lmsC[1], lmsC[2] * lmsC[2] * lmsC[2])
        val xyz = mul3(M1_OKLAB_INV, lms)
        return CieXyz(xyz[0], xyz[1], xyz[2], StandardIlluminant.D65)
    }

    fun okLabToOkLch(ok: OkLab): OkLch {
        val c = hypot(ok.a, ok.b)
        val h = if (c < 1e-12) 0.0 else ((Math.toDegrees(atan2(ok.b, ok.a)) % 360.0) + 360.0) % 360.0
        return OkLch(ok.l, c, h)
    }

    fun okLchToOkLab(lch: OkLch): OkLab {
        val rad = Math.toRadians(lch.hDeg)
        return OkLab(lch.l, lch.c * cos(rad), lch.c * sin(rad))
    }

    fun okLchToXyzD65(lch: OkLch): CieXyz = okLabToXyzD65(okLchToOkLab(lch))

    fun srgbLinearize(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    fun srgbCompand(c: Double): Double {
        val clamped = c.coerceIn(0.0, 1.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
    }

    fun linearSrgbToXyzD65(rLin: Double, gLin: Double, bLin: Double): CieXyz {
        val out = mul3(M_SRGB_TO_XYZ, doubleArrayOf(rLin, gLin, bLin))
        return CieXyz(out[0], out[1], out[2], StandardIlluminant.D65)
    }

    fun srgbToXyzD65(r: Double, g: Double, b: Double): CieXyz =
        linearSrgbToXyzD65(srgbLinearize(r), srgbLinearize(g), srgbLinearize(b))

    private fun isUnitGamut(lin: DoubleArray, tol: Double = 1e-6): Boolean =
        lin[0] >= -tol && lin[0] <= 1.0 + tol &&
            lin[1] >= -tol && lin[1] <= 1.0 + tol &&
            lin[2] >= -tol && lin[2] <= 1.0 + tol

    private fun mapToGamutByOkLchChroma(lch: OkLch, xyzToRgbMat: Array<DoubleArray>): Pair<DoubleArray, CieXyz> {
        if (lch.l >= 1.0) return doubleArrayOf(1.0, 1.0, 1.0) to okLchToXyzD65(OkLch(1.0, 0.0, 0.0))
        if (lch.l <= 0.0) return doubleArrayOf(0.0, 0.0, 0.0) to okLchToXyzD65(OkLch(0.0, 0.0, 0.0))
        var lo = 0.0
        var hi = lch.c
        var bestLin = mul3(xyzToRgbMat, with(okLchToXyzD65(OkLch(lch.l, 0.0, lch.hDeg))) { doubleArrayOf(x, y, z) })
        var bestXyz = okLchToXyzD65(OkLch(lch.l, 0.0, lch.hDeg))
        repeat(20) {
            val mid = 0.5 * (lo + hi)
            val candXyz = okLchToXyzD65(OkLch(lch.l, mid, lch.hDeg))
            val candLin = mul3(xyzToRgbMat, doubleArrayOf(candXyz.x, candXyz.y, candXyz.z))
            if (isUnitGamut(candLin, tol = 0.0)) {
                lo = mid
                bestLin = candLin
                bestXyz = candXyz
            } else {
                hi = mid
            }
        }
        return bestLin to bestXyz
    }

    fun xyzD65ToDisplayRgb(xyz: CieXyz): GamutMappedRgb {
        val d65 = if (xyz.illuminant == StandardIlluminant.D65) xyz else adaptIlluminant(xyz, StandardIlluminant.D65)
        val rawSrgb = mul3(M_XYZ_TO_SRGB, doubleArrayOf(d65.x, d65.y, d65.z))
        val rawP3 = mul3(M_XYZ_TO_P3, doubleArrayOf(d65.x, d65.y, d65.z))
        val inSrgb = isUnitGamut(rawSrgb)
        val inP3 = isUnitGamut(rawP3)

        val lch = okLabToOkLch(xyzD65ToOkLab(d65))
        val (mappedSrgbLin, mappedSrgbXyz) = if (inSrgb) rawSrgb to d65 else mapToGamutByOkLchChroma(lch, M_XYZ_TO_SRGB)
        val (mappedP3Lin, _) = if (inP3) rawP3 to d65 else mapToGamutByOkLchChroma(lch, M_XYZ_TO_P3)

        val dE = if (inSrgb) 0.0 else deltaE2000(xyzToLab(d65), xyzToLab(mappedSrgbXyz))
        return GamutMappedRgb(
            r = srgbCompand(mappedSrgbLin[0]),
            g = srgbCompand(mappedSrgbLin[1]),
            b = srgbCompand(mappedSrgbLin[2]),
            isInSrgbGamut = inSrgb,
            isInDisplayP3Gamut = inP3,
            p3R = srgbCompand(mappedP3Lin[0]),
            p3G = srgbCompand(mappedP3Lin[1]),
            p3B = srgbCompand(mappedP3Lin[2]),
            gamutDeltaE00 = dE,
        )
    }

    /**
     * Exact CIEDE2000 per CIE 15:2018 & Sharma, Wu & Dalal (2005).
     * Phase V B5 Reconciliation: Strictly requires matching reference illuminants.
     * Use [deltaE2000WithBradfordCat] for explicit chromatic adaptation of two colors under different white points,
     * or [deltaE2000ColorChangeAppearance] for comparing adapted perceived appearances across viewing illuminants.
     */
    fun deltaE2000(
        lab1: CieLab,
        lab2: CieLab,
        kL: Double = 1.0,
        kC: Double = 1.0,
        kH: Double = 1.0,
    ): Double {
        require(lab1.illuminant == lab2.illuminant) {
            "CIEDE2000 requires matching reference illuminants (got ${lab1.illuminant.code} vs ${lab2.illuminant.code}). " +
                "Call deltaE2000WithBradfordCat() or deltaE2000ColorChangeAppearance() explicitly."
        }
        return deltaE2000Raw(lab1.l, lab1.a, lab1.b, lab2.l, lab2.a, lab2.b, kL, kC, kH)
    }

    /**
     * Explicit Bradford chromatic adaptation of [lab2] into [lab1]'s reference illuminant prior to CIEDE2000.
     * Appropriate when converting coordinates expressed under one reference white (e.g. Illuminant C) into another (D65).
     */
    fun deltaE2000WithBradfordCat(
        lab1: CieLab,
        lab2: CieLab,
        kL: Double = 1.0,
        kC: Double = 1.0,
        kH: Double = 1.0,
    ): Double {
        val adapted2 = if (lab1.illuminant == lab2.illuminant) {
            lab2
        } else {
            xyzToLab(adaptIlluminant(labToXyz(lab2), lab1.illuminant))
        }
        return deltaE2000Raw(lab1.l, lab1.a, lab1.b, adapted2.l, adapted2.a, adapted2.b, kL, kC, kH)
    }

    /**
     * Adapted-appearance cross-illuminant CIEDE2000 for color-change gemstones (Liu et al. 1994; Sun et al. 2017).
     * Compares the observer's white-adapted CIELAB coordinates under illuminant 1 directly against the observer's
     * white-adapted CIELAB coordinates under illuminant 2 (each Lab already normalized to its own viewing white point).
     */
    fun deltaE2000ColorChangeAppearance(
        adaptedLabUnderIllum1: CieLab,
        adaptedLabUnderIllum2: CieLab,
        kL: Double = 1.0,
        kC: Double = 1.0,
        kH: Double = 1.0,
    ): Double = deltaE2000Raw(
        adaptedLabUnderIllum1.l, adaptedLabUnderIllum1.a, adaptedLabUnderIllum1.b,
        adaptedLabUnderIllum2.l, adaptedLabUnderIllum2.a, adaptedLabUnderIllum2.b,
        kL, kC, kH,
    )

    private fun deltaE2000Raw(
        l1: Double, a1: Double, b1: Double,
        l2: Double, a2: Double, b2: Double,
        kL: Double, kC: Double, kH: Double,
    ): Double {
        require(kL > 0.0 && kC > 0.0 && kH > 0.0) { "CIEDE2000 parametric weights must be > 0" }
        val c1 = hypot(a1, b1)
        val c2 = hypot(a2, b2)
        val cBar = 0.5 * (c1 + c2)
        val cBar7 = cBar.pow(7)
        val g = 0.5 * (1.0 - sqrt(cBar7 / (cBar7 + 25.0.pow(7))))
        val a1p = (1.0 + g) * a1
        val a2p = (1.0 + g) * a2
        val c1p = hypot(a1p, b1)
        val c2p = hypot(a2p, b2)
        val h1p = if (a1p == 0.0 && b1 == 0.0) 0.0 else ((Math.toDegrees(atan2(b1, a1p)) % 360.0) + 360.0) % 360.0
        val h2p = if (a2p == 0.0 && b2 == 0.0) 0.0 else ((Math.toDegrees(atan2(b2, a2p)) % 360.0) + 360.0) % 360.0

        val dLp = l2 - l1
        val dCp = c2p - c1p
        val dhp = when {
            c1p * c2p == 0.0 -> 0.0
            abs(h2p - h1p) <= 180.0 -> h2p - h1p
            h2p - h1p > 180.0 -> h2p - h1p - 360.0
            else -> h2p - h1p + 360.0
        }
        val dHp = 2.0 * sqrt(c1p * c2p) * sin(Math.toRadians(dhp / 2.0))

        val lBarp = 0.5 * (l1 + l2)
        val cBarp = 0.5 * (c1p + c2p)
        val hBarp = when {
            c1p * c2p == 0.0 -> h1p + h2p
            abs(h1p - h2p) <= 180.0 -> 0.5 * (h1p + h2p)
            h1p + h2p < 360.0 -> 0.5 * (h1p + h2p + 360.0)
            else -> 0.5 * (h1p + h2p - 360.0)
        }
        val t = 1.0 -
            0.17 * cos(Math.toRadians(hBarp - 30.0)) +
            0.24 * cos(Math.toRadians(2.0 * hBarp)) +
            0.32 * cos(Math.toRadians(3.0 * hBarp + 6.0)) -
            0.20 * cos(Math.toRadians(4.0 * hBarp - 63.0))

        val dTheta = 30.0 * exp(-((hBarp - 275.0) / 25.0).pow(2))
        val cBarp7 = cBarp.pow(7)
        val rC = 2.0 * sqrt(cBarp7 / (cBarp7 + 25.0.pow(7)))
        val lDiff50Sq = (lBarp - 50.0).pow(2)
        val sL = 1.0 + (0.015 * lDiff50Sq) / sqrt(20.0 + lDiff50Sq)
        val sC = 1.0 + 0.045 * cBarp
        val sH = 1.0 + 0.015 * cBarp * t
        val rT = -sin(Math.toRadians(2.0 * dTheta)) * rC

        val termL = dLp / (kL * sL)
        val termC = dCp / (kC * sC)
        val termH = dHp / (kH * sH)
        return sqrt((termL * termL + termC * termC + termH * termH + rT * termC * termH).coerceAtLeast(0.0))
    }

    // ASTM D1535-08 normalized Munsell Value polynomial: V in [0..10] -> Y in [0..1] (perfect reflecting diffuser = 1.0)
    fun munsellValueToY(value: Double): Double {
        val v = value.coerceIn(0.0, 10.0)
        val yPct = 1.1914 * v - 0.22533 * v.pow(2) + 0.23352 * v.pow(3) - 0.020484 * v.pow(4) + 0.00081939 * v.pow(5)
        return (yPct / 100.0).coerceIn(0.0, 1.0)
    }

    fun yToMunsellValue(yNormalized: Double): Double {
        require(yNormalized.isFinite()) { "Non-finite luminance Y" }
        val yTarget = yNormalized.coerceIn(0.0, 1.0) * 100.0
        if (yTarget <= 0.0) return 0.0
        if (yTarget >= 100.0) return 10.0
        var v = 5.0
        repeat(30) {
            val f = (1.1914 * v - 0.22533 * v.pow(2) + 0.23352 * v.pow(3) - 0.020484 * v.pow(4) + 0.00081939 * v.pow(5)) - yTarget
            val df = 1.1914 - 0.45066 * v + 0.70056 * v.pow(2) - 0.081936 * v.pow(3) + 0.00409695 * v.pow(4)
            val dv = f / df
            v = (v - dv).coerceIn(0.0, 10.0)
            if (abs(dv) < 1e-13) return v
        }
        return v
    }

    /** Convert historical 1943 Judd MgO luminance (Y(10)=102.568) to ASTM D1535-08 normalized Y in [0, 1]. */
    fun normalizeRit1943Y(rawRitY0to100: Double): Double =
        (rawRitY0to100 / MUNSELL_1943_MGO_SCALE).coerceIn(0.0, 1.0)

    fun munsellNeutralGray(value: Double): GamutMappedRgb {
        val y = munsellValueToY(value)
        val xyz = CieXyz(
            StandardIlluminant.D65.whiteX * y,
            y,
            StandardIlluminant.D65.whiteZ * y,
            StandardIlluminant.D65,
        )
        return xyzD65ToDisplayRgb(xyz)
    }

    fun analyzeOpticalSurface(refractiveIndex: Double): OpticalPhysicsResult {
        require(refractiveIndex >= 1.0 && refractiveIndex.isFinite()) { "Refractive index must be >= 1.0" }
        val crit = Math.toDegrees(asin(1.0 / refractiveIndex))
        val brewster = Math.toDegrees(atan(refractiveIndex))
        val r0 = ((refractiveIndex - 1.0) / (refractiveIndex + 1.0)).pow(2)
        return OpticalPhysicsResult(refractiveIndex, crit, brewster, r0)
    }

    /** Exact analytical CIE 15:2018 Planckian relative SPD for Standard Illuminant A (T = 2855.54 K, S(560)=100). */
    fun illuminantAPlanckSpd(nm: Double): Double {
        require(nm > 0.0 && nm.isFinite()) { "Wavelength must be positive finite" }
        val c2 = 1.4388e-2
        val t = 2855.54
        val lamRef = 560.0e-9
        val lam = nm * 1.0e-9
        return 100.0 * (lamRef / lam).pow(5) * ((exp(c2 / (lamRef * t)) - 1.0) / (exp(c2 / (lam * t)) - 1.0))
    }

    /**
     * Phase V B5 Reconciliation: Strict spectral input validation prior to CIE tristimulus integration.
     */
    fun validateSpectrumInput(samples: List<SpectralSample>) {
        require(samples.size >= 10) { "Spectrum requires at least 10 samples (got ${samples.size})" }
        for (i in samples.indices) {
            val s = samples[i]
            require(s.nm.isFinite() && s.transmittance.isFinite()) { "Non-finite spectral sample at index $i" }
            require(s.transmittance in 0.0..1.0) {
                "Spectral transmittance out of physical bounds [0.0, 1.0] at ${s.nm} nm: ${s.transmittance}"
            }
            if (i > 0) {
                val prev = samples[i - 1]
                require(s.nm > prev.nm) {
                    "Spectral wavelengths must be strictly increasing (index $i: ${s.nm} <= ${prev.nm})"
                }
                require((s.nm - prev.nm) <= 20.0) {
                    "Spectral sampling gap too wide (${s.nm - prev.nm} nm > 20 nm) between ${prev.nm} and ${s.nm} nm"
                }
            }
        }
        require(samples.first().nm <= 400.0 && samples.last().nm >= 700.0) {
            "Spectrum must span at least 400..700 nm visible range (got ${samples.first().nm}..${samples.last().nm} nm)"
        }
    }

    /** Piecewise-linear interpolation of a validated spectrum onto wavelength [nm] (clamped at endpoints). */
    fun interpolateValidatedSpectrum(samples: List<SpectralSample>, nm: Double): Double {
        if (nm <= samples.first().nm) return samples.first().transmittance
        if (nm >= samples.last().nm) return samples.last().transmittance
        var lo = 0
        var hi = samples.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (samples[mid].nm <= nm) lo = mid else hi = mid
        }
        val s0 = samples[lo]
        val s1 = samples[hi]
        val f = (nm - s0.nm) / (s1.nm - s0.nm)
        return s0.transmittance * (1.0 - f) + s1.transmittance * f
    }

    private fun spdForIlluminant(row: CieCmfRow, illuminant: StandardIlluminant): Double = when (illuminant) {
        StandardIlluminant.D65 -> row.sD65
        StandardIlluminant.D55 -> row.sD55
        StandardIlluminant.A -> row.sA
        StandardIlluminant.C -> throw IllegalArgumentException(
            "Spectral integration table covers D65, D55, and A; Illuminant C SPD is not bundled (use Bradford CAT for Munsell C)."
        )
    }

    /**
     * CIE 15:2018 spectral transmission integration (380..780 nm, 5 nm grid) supporting D65, D55, and CIE A.
     */
    fun integrateSpectrum(
        samples: List<SpectralSample>,
        illuminant: StandardIlluminant,
        cmfRows: List<CieCmfRow>,
        basis: ColorDataBasis = ColorDataBasis.EDUCATIONAL_SIMULATION,
    ): SpectralIntegrationResult {
        validateSpectrumInput(samples)
        require(cmfRows.size >= 81) { "Expected full 380..780 nm 5 nm CIE CMF table (81 rows)" }
        var x = 0.0; var y = 0.0; var z = 0.0; var kDen = 0.0
        for (r in cmfRows) {
            val spd = spdForIlluminant(r, illuminant)
            val t = interpolateValidatedSpectrum(samples, r.nm.toDouble())
            x += t * spd * r.xBar
            y += t * spd * r.yBar
            z += t * spd * r.zBar
            kDen += spd * r.yBar
        }
        val k = 1.0 / kDen
        val xyz = CieXyz(x * k, y * k, z * k, illuminant)
        val lab = xyzToLab(xyz)
        val d65ForDisplay = adaptIlluminant(xyz, StandardIlluminant.D65)
        val okLch = okLabToOkLch(xyzD65ToOkLab(d65ForDisplay))
        val rgb = xyzD65ToDisplayRgb(d65ForDisplay)
        return SpectralIntegrationResult(illuminant, xyz, lab, okLch, rgb, basis)
    }

    /**
     * Dual-illuminant spectral color-change integration supporting D65 -> A and D55 -> A.
     */
    fun integrateColorChangeSpectrum(
        samples: List<SpectralSample>,
        cmfRows: List<CieCmfRow>,
        daylightIlluminant: StandardIlluminant = StandardIlluminant.D65,
        incandescentIlluminant: StandardIlluminant = StandardIlluminant.A,
        basis: ColorDataBasis = ColorDataBasis.EDUCATIONAL_SIMULATION,
    ): SpectralColorChangeResult {
        require(daylightIlluminant == StandardIlluminant.D65 || daylightIlluminant == StandardIlluminant.D55) {
            "Daylight illuminant for color-change integration must be D65 or D55"
        }
        val day = integrateSpectrum(samples, daylightIlluminant, cmfRows, basis)
        val inc = integrateSpectrum(samples, incandescentIlluminant, cmfRows, basis)
        val rawDh = abs(inc.lab.hueDeg - day.lab.hueDeg)
        val hueShift = if (rawDh > 180.0) 360.0 - rawDh else rawDh
        val dE = deltaE2000ColorChangeAppearance(day.lab, inc.lab)
        return SpectralColorChangeResult(
            daylightIlluminant = daylightIlluminant,
            incandescentIlluminant = incandescentIlluminant,
            daylightXyz = day.xyz,
            daylightLab = day.lab,
            daylightOkLch = day.okLch,
            incandescentXyz = inc.xyz,
            incandescentLab = inc.lab,
            incandescentOkLch = inc.okLch,
            hueShiftDeg = hueShift,
            adaptedAppearanceDeltaE2000 = dE,
            basis = basis,
        )
    }

    /** Compact zero-dependency parser for cie_cmf_2deg_5nm_d65_d55_a.json (7-column rows array). */
    fun parseCmfJson(jsonText: String): List<CieCmfRow> {
        val rowsIdx = jsonText.indexOf("\"rows\":")
        require(rowsIdx >= 0) { "Missing rows in CMF JSON" }
        val regex = Regex("""\[(\d+),([0-9.\-eE]+),([0-9.\-eE]+),([0-9.\-eE]+),([0-9.\-eE]+),([0-9.\-eE]+),([0-9.\-eE]+)\]""")
        return regex.findAll(jsonText, rowsIdx).map { m ->
            CieCmfRow(
                nm = m.groupValues[1].toInt(),
                xBar = m.groupValues[2].toDouble(),
                yBar = m.groupValues[3].toDouble(),
                zBar = m.groupValues[4].toDouble(),
                sD65 = m.groupValues[5].toDouble(),
                sD55 = m.groupValues[6].toDouble(),
                sA = m.groupValues[7].toDouble(),
            )
        }.toList()
    }
}
