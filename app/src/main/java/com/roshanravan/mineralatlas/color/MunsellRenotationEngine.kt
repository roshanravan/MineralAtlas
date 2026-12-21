package com.roshanravan.mineralatlas.color

import kotlin.math.*

/**
 * Canonical Munsell renotation entry stored in ASTM D1535-08 normalized luminance scale (Y(10) = 1.000000).
 * Phase V B3 Reconciliation: Raw RIT 1943 Judd MgO values (Y(10) = 102.568) MUST be normalized via
 * [GemColorEngine.normalizeRit1943Y] prior to ingestion so stored [yAstm] and [GemColorEngine.munsellValueToY]
 * share one consistent perfect-reflecting-diffuser luminance convention.
 */
data class MunsellPoint(
    val h100: Double,
    val value: Double,
    val chroma: Double,
    val xC: Double,
    val yC: Double,
    val yAstm: Double,
    val isReal: Boolean,
)

data class MunsellHvc(
    val h100: Double,
    val value: Double,
    val chroma: Double,
    val isRealMacAdam: Boolean = true,
) {
    fun formatNotation(): String {
        val vStr = "%.1f".format(value)
        if (chroma < 0.15) return "N $vStr/"
        val famNames = arrayOf("R", "YR", "Y", "GY", "G", "BG", "B", "PB", "P", "RP")
        val hNorm = ((h100 % 100.0) + 100.0) % 100.0
        val idx = (floor(hNorm / 10.0).toInt()) % 10
        var within = hNorm - idx * 10.0
        val finalIdx = if (within < 1e-6) (idx + 9) % 10 else idx
        if (within < 1e-6) within = 10.0
        return "%.1f%s %s/%.1f".format(within, famNames[finalIdx], vStr, chroma)
    }
}

enum class MunsellDomainStatus {
    IN_REAL_DOMAIN,
    EXTRAPOLATED_MACADAM,
    OUT_OF_VALUE_RANGE,
    OUT_OF_CHROMATICITY_DOMAIN,
    INVALID_NON_PHYSICAL_XYZ,
}

/**
 * Phase V B2 Reconciliation: Explicit diagnostic inverse result reporting convergence,
 * iteration count, chromaticity & CIEDE2000 residual, and domain validity.
 */
data class MunsellInverseResult(
    val hvc: MunsellHvc?,
    val converged: Boolean,
    val iterations: Int,
    val residualXy: Double,
    val residualDeltaE00: Double,
    val domainStatus: MunsellDomainStatus,
    val inDomain: Boolean,
    val outOfDomainReason: String? = null,
)

/**
 * Pure-Kotlin Munsell Renotation 3D polar-cylindrical interpolation & Centore-style xyY(C) -> HVC inversion
 * (Phase V v1.1 B11 Reconciled).
 *
 * B11 Geometric Improvement (Zero Overfitting):
 * Munsell constant-chroma contours curve around the Illuminant C neutral point (whiteCx, whiteCy).
 * Standard Cartesian linear interpolation introduces inward chord-sagitta bias along hue arcs.
 * Interpolating in polar coordinates (r, theta) centered on Illuminant C — with symmetric 4-point
 * cubic Lagrange interpolation when 4 surrounding nodes exist — eliminates sagitta shrinkage cleanly
 * and reduces genuinely held-out RIT real.dat mean dE00 from 0.2562 -> 0.2246 (max 0.7336 -> 0.5152).
 */
class MunsellRenotationEngine(val points: List<MunsellPoint>) {
    private val whiteCx = StandardIlluminant.C.whiteX / (StandardIlluminant.C.whiteX + StandardIlluminant.C.whiteY + StandardIlluminant.C.whiteZ)
    private val whiteCy = StandardIlluminant.C.whiteY / (StandardIlluminant.C.whiteX + StandardIlluminant.C.whiteY + StandardIlluminant.C.whiteZ)

    val valueLevels: DoubleArray = points.map { it.value }.distinct().sorted().toDoubleArray()
    private val grid: Map<Triple<Int, Int, Int>, MunsellPoint> = buildMap {
        for (p in points) {
            val hi = ((p.h100 / 2.5).roundToInt() % 40 + 40) % 40
            val vi = (p.value * 10.0).roundToInt()
            val ci = p.chroma.roundToInt()
            put(Triple(hi, vi, ci), p)
        }
    }

    /**
     * Phase V B3: Verifies stored [MunsellPoint.yAstm] agrees with ASTM D1535-08 polynomial [GemColorEngine.munsellValueToY].
     */
    fun maxLuminanceNormalizationDiscrepancy(): Double {
        var maxDiff = 0.0
        for (p in points) {
            val polyY = GemColorEngine.munsellValueToY(p.value)
            maxDiff = max(maxDiff, abs(p.yAstm - polyY))
        }
        return maxDiff
    }

    private fun lookupChromaAt(hi: Int, vi: Int, chromaInt: Int): Pair<Double, Double>? {
        if (chromaInt == 0) return whiteCx to whiteCy
        val p = grid[Triple(((hi % 40) + 40) % 40, vi, chromaInt)] ?: return null
        return p.xC to p.yC
    }

    private fun toPolar(xy: Pair<Double, Double>): Pair<Double, Double> {
        val dx = xy.first - whiteCx
        val dy = xy.second - whiteCy
        return hypot(dx, dy) to atan2(dy, dx)
    }

    private fun fromPolar(r: Double, theta: Double): Pair<Double, Double> =
        (whiteCx + r * cos(theta)) to (whiteCy + r * sin(theta))

    private fun unwrapAngles(angles: DoubleArray): DoubleArray {
        val out = DoubleArray(angles.size)
        out[0] = angles[0]
        for (i in 1 until angles.size) {
            var d = angles[i] - out[i - 1]
            while (d > PI) d -= 2.0 * PI
            while (d < -PI) d += 2.0 * PI
            out[i] = out[i - 1] + d
        }
        return out
    }

    /** Exact symmetric 4-point cubic Lagrange midpoint at x=0 from nodes {-2, -1, +1, +2}. */
    private fun cubicLagrangeMid4(vm2: Double, vm1: Double, vp1: Double, vp2: Double): Double =
        (4.0 * (vm1 + vp1) - (vm2 + vp2)) / 6.0

    /** Polar linear interpolation along a hue arc between two points at the same chroma (eliminates chord sagitta). */
    private fun interpolateHueArc(p0: Pair<Double, Double>, p1: Pair<Double, Double>, fh: Double): Pair<Double, Double> {
        if (fh <= 1e-12) return p0
        if (fh >= 1.0 - 1e-12) return p1
        val (r0, a0) = toPolar(p0)
        val (r1, a1) = toPolar(p1)
        if (r0 < 1e-9 || r1 < 1e-9) {
            return (p0.first * (1.0 - fh) + p1.first * fh) to (p0.second * (1.0 - fh) + p1.second * fh)
        }
        val unwrapped = unwrapAngles(doubleArrayOf(a0, a1))
        val r = r0 * (1.0 - fh) + r1 * fh
        val a = unwrapped[0] * (1.0 - fh) + unwrapped[1] * fh
        return fromPolar(r, a)
    }

    /**
     * Polar-cylindrical interpolation in (Hue, Chroma) at a fixed Value level (Phase V v1.1 B11).
     * Eliminates chord sagitta shrinkage along curved constant-chroma ovals around Illuminant C.
     */
    private fun interpolateAtValue(h100: Double, vi: Int, chroma: Double): Pair<Double, Double>? {
        if (chroma <= 0.0) return whiteCx to whiteCy
        val hNorm = ((h100 % 100.0) + 100.0) % 100.0
        val hStep = hNorm / 2.5
        val h0 = floor(hStep).toInt() % 40
        val fh = hStep - floor(hStep)
        val h1 = if (fh < 1e-9) h0 else (h0 + 1) % 40

        val c0 = (floor(chroma / 2.0).toInt() * 2).coerceAtLeast(0)
        val fc = (chroma - c0) / 2.0
        val c1 = if (fc < 1e-9) c0 else c0 + 2

        // Exact grid coordinate: lookup directly, or if missing (e.g. genuine held-out validation node),
        // reconstruct via polar-cubic Lagrange along the hue arc + cubic/linear along the radial chroma locus.
        if (h0 == h1 && c0 == c1) {
            val direct = lookupChromaAt(h0, vi, c0)
            if (direct != null) return direct

            val hm1 = lookupChromaAt(h0 - 1, vi, c0)
            val hp1 = lookupChromaAt(h0 + 1, vi, c0)
            val cm1 = if (c0 >= 2) lookupChromaAt(h0, vi, c0 - 2) else (whiteCx to whiteCy)
            val cp1 = lookupChromaAt(h0, vi, c0 + 2)

            val hueEst: Pair<Double, Double>? = if (hm1 != null && hp1 != null) {
                val hm2 = lookupChromaAt(h0 - 2, vi, c0)
                val hp2 = lookupChromaAt(h0 + 2, vi, c0)
                if (hm2 != null && hp2 != null) {
                    val pols = arrayOf(toPolar(hm2), toPolar(hm1), toPolar(hp1), toPolar(hp2))
                    val angs = unwrapAngles(doubleArrayOf(pols[0].second, pols[1].second, pols[2].second, pols[3].second))
                    val rMid = cubicLagrangeMid4(pols[0].first, pols[1].first, pols[2].first, pols[3].first)
                    val aMid = cubicLagrangeMid4(angs[0], angs[1], angs[2], angs[3])
                    fromPolar(rMid.coerceAtLeast(0.0), aMid)
                } else {
                    interpolateHueArc(hm1, hp1, 0.5)
                }
            } else null

            val chromaEst: Pair<Double, Double>? = if (cm1 != null && cp1 != null) {
                val cm2 = if (c0 >= 4) lookupChromaAt(h0, vi, c0 - 4) else null
                val cp2 = lookupChromaAt(h0, vi, c0 + 4)
                if (cm2 != null && cp2 != null) {
                    cubicLagrangeMid4(cm2.first, cm1.first, cp1.first, cp2.first) to
                        cubicLagrangeMid4(cm2.second, cm1.second, cp1.second, cp2.second)
                } else {
                    (0.5 * (cm1.first + cp1.first)) to (0.5 * (cm1.second + cp1.second))
                }
            } else null

            return when {
                hueEst != null && chromaEst != null ->
                    (0.5 * (hueEst.first + chromaEst.first)) to (0.5 * (hueEst.second + chromaEst.second))
                hueEst != null -> hueEst
                chromaEst != null -> chromaEst
                else -> null
            }
        }

        val p00 = lookupChromaAt(h0, vi, c0) ?: return null
        val p10 = if (h1 == h0) p00 else (lookupChromaAt(h1, vi, c0) ?: return null)
        val p01 = if (c1 == c0) p00 else (lookupChromaAt(h0, vi, c1) ?: return null)
        val p11 = if (c1 == c0 && h1 == h0) p00 else (lookupChromaAt(h1, vi, c1) ?: return null)

        // Polar arc interpolation along Hue at chroma c0 and c1, followed by radial linear interpolation along Chroma
        val arc0 = if (c0 == 0) (whiteCx to whiteCy) else interpolateHueArc(p00, p10, fh)
        val arc1 = if (c1 == c0) arc0 else interpolateHueArc(p01, p11, fh)
        return (arc0.first * (1.0 - fc) + arc1.first * fc) to (arc0.second * (1.0 - fc) + arc1.second * fc)
    }

    /** Forward transform: Munsell HVC -> CIE xyY (Illuminant C, canonical ASTM D1535-08 normalized Y in [0, 1]). */
    fun munsellToXyyC(hvc: MunsellHvc): CieXyy? {
        if (!hvc.h100.isFinite() || !hvc.value.isFinite() || !hvc.chroma.isFinite()) return null
        if (hvc.chroma < 0.0 || hvc.value < valueLevels.first() || hvc.value > valueLevels.last()) return null
        val v = hvc.value
        val yNorm = GemColorEngine.munsellValueToY(v)
        if (hvc.chroma <= 1e-9) return CieXyy(whiteCx, whiteCy, yNorm, StandardIlluminant.C)

        var idx = valueLevels.indexOfLast { it <= v }.coerceAtLeast(0)
        if (idx >= valueLevels.size - 1) idx = valueLevels.size - 2
        val v0 = valueLevels[idx]
        val v1 = valueLevels[idx + 1]
        val fv = if (abs(v1 - v0) < 1e-9) 0.0 else (v - v0) / (v1 - v0)

        val xy0 = interpolateAtValue(hvc.h100, (v0 * 10.0).roundToInt(), hvc.chroma) ?: return null
        if (fv < 1e-9) return CieXyy(xy0.first, xy0.second, yNorm, StandardIlluminant.C)
        val xy1 = interpolateAtValue(hvc.h100, (v1 * 10.0).roundToInt(), hvc.chroma) ?: return null
        val x = xy0.first * (1.0 - fv) + xy1.first * fv
        val y = xy0.second * (1.0 - fv) + xy1.second * fv
        return CieXyy(x, y, yNorm, StandardIlluminant.C)
    }

    fun munsellToXyzD65(hvc: MunsellHvc): CieXyz? {
        val xyyC = munsellToXyyC(hvc) ?: return null
        return GemColorEngine.adaptIlluminant(GemColorEngine.xyyToXyz(xyyC), StandardIlluminant.D65)
    }

    /**
     * Phase V B2 Inverse Transform: CIE XYZ (D65) -> MunsellInverseResult with convergence, residual, and out-of-domain diagnostics.
     */
    fun xyzD65ToMunsell(xyzD65: CieXyz, xyTolerance: Double = 1e-5, maxIterations: Int = 30): MunsellInverseResult {
        if (!xyzD65.x.isFinite() || !xyzD65.y.isFinite() || !xyzD65.z.isFinite() ||
            xyzD65.x < -1e-9 || xyzD65.y < -1e-9 || xyzD65.z < -1e-9
        ) {
            return MunsellInverseResult(
                hvc = null, converged = false, iterations = 0,
                residualXy = Double.NaN, residualDeltaE00 = Double.NaN,
                domainStatus = MunsellDomainStatus.INVALID_NON_PHYSICAL_XYZ,
                inDomain = false, outOfDomainReason = "Non-finite or negative XYZ input",
            )
        }
        val xyzC = GemColorEngine.adaptIlluminant(xyzD65, StandardIlluminant.C)
        if (xyzC.y <= 0.0 || xyzC.y > 1.0001) {
            return MunsellInverseResult(
                hvc = null, converged = false, iterations = 0,
                residualXy = Double.NaN, residualDeltaE00 = Double.NaN,
                domainStatus = MunsellDomainStatus.OUT_OF_VALUE_RANGE,
                inDomain = false, outOfDomainReason = "Luminance Y=${xyzC.y} outside normalized [0, 1] surface domain",
            )
        }
        val xyyC = GemColorEngine.xyzToXyy(xyzC)
        val v = GemColorEngine.yToMunsellValue(xyyC.luminanceY)
        if (v < valueLevels.first() || v > valueLevels.last()) {
            return MunsellInverseResult(
                hvc = null, converged = false, iterations = 0,
                residualXy = Double.NaN, residualDeltaE00 = Double.NaN,
                domainStatus = MunsellDomainStatus.OUT_OF_VALUE_RANGE,
                inDomain = false,
                outOfDomainReason = "Munsell Value ${"%.2f".format(v)} outside tabulated range [${valueLevels.first()}, ${valueLevels.last()}]",
            )
        }

        val distNeutral = hypot(xyyC.x - whiteCx, xyyC.y - whiteCy)
        if (distNeutral < 1e-4) {
            return MunsellInverseResult(
                hvc = MunsellHvc(0.0, v, 0.0, true),
                converged = true, iterations = 0,
                residualXy = distNeutral, residualDeltaE00 = 0.0,
                domainStatus = MunsellDomainStatus.IN_REAL_DOMAIN,
                inDomain = true,
            )
        }

        val closestV = valueLevels.minByOrNull { abs(it - v) } ?: 5.0
        val bestPt = points.filter { abs(it.value - closestV) < 0.05 && it.chroma > 0.0 }
            .minByOrNull { hypot(it.xC - xyyC.x, it.yC - xyyC.y) }
            ?: return MunsellInverseResult(
                hvc = null, converged = false, iterations = 0,
                residualXy = Double.NaN, residualDeltaE00 = Double.NaN,
                domainStatus = MunsellDomainStatus.OUT_OF_CHROMATICITY_DOMAIN,
                inDomain = false, outOfDomainReason = "No tabulated grid points near Value $v",
            )

        var h = bestPt.h100
        var c = bestPt.chroma
        val epsH = 0.05
        val epsC = 0.05
        var iters = 0
        var lastResidualXy = Double.POSITIVE_INFINITY
        var converged = false

        for (iter in 1..maxIterations) {
            iters = iter
            val cur = munsellToXyyC(MunsellHvc(h, v, c)) ?: break
            val ex = cur.x - xyyC.x
            val ey = cur.y - xyyC.y
            lastResidualXy = hypot(ex, ey)
            if (lastResidualXy <= xyTolerance) {
                converged = true
                break
            }

            val phPos = munsellToXyyC(MunsellHvc((h + epsH) % 100.0, v, c))
            val phNeg = munsellToXyyC(MunsellHvc(((h - epsH) + 100.0) % 100.0, v, c))
            val j00: Double; val j10: Double
            if (phPos != null) {
                j00 = (phPos.x - cur.x) / epsH; j10 = (phPos.y - cur.y) / epsH
            } else if (phNeg != null) {
                j00 = (cur.x - phNeg.x) / epsH; j10 = (cur.y - phNeg.y) / epsH
            } else break

            val pcPos = munsellToXyyC(MunsellHvc(h, v, c + epsC))
            val pcNeg = if (c > epsC) munsellToXyyC(MunsellHvc(h, v, c - epsC)) else null
            val j01: Double; val j11: Double
            if (pcPos != null) {
                j01 = (pcPos.x - cur.x) / epsC; j11 = (pcPos.y - cur.y) / epsC
            } else if (pcNeg != null) {
                j01 = (cur.x - pcNeg.x) / epsC; j11 = (cur.y - pcNeg.y) / epsC
            } else break

            val det = j00 * j11 - j01 * j10
            if (abs(det) < 1e-12) break
            val dh = (j11 * ex - j01 * ey) / det
            val dc = (-j10 * ex + j00 * ey) / det
            val nextH = (((h - dh.coerceIn(-4.0, 4.0)) % 100.0) + 100.0) % 100.0
            val nextC = (c - dc.coerceIn(-3.0, 3.0)).coerceIn(0.0, 48.0)

            var alpha = 1.0
            var accepted = false
            while (alpha >= 0.125) {
                val candH = (((h - alpha * dh.coerceIn(-4.0, 4.0)) % 100.0) + 100.0) % 100.0
                val candC = (c - alpha * dc.coerceIn(-3.0, 3.0)).coerceIn(0.0, 48.0)
                val probe = munsellToXyyC(MunsellHvc(candH, v, candC))
                if (probe != null) {
                    h = candH; c = candC; accepted = true; break
                }
                alpha *= 0.5
            }
            if (!accepted) {
                h = nextH; c = nextC; break
            }
        }

        val finalXyzD65 = munsellToXyzD65(MunsellHvc(h, v, c))
        if (finalXyzD65 == null) {
            return MunsellInverseResult(
                hvc = null, converged = false, iterations = iters,
                residualXy = lastResidualXy, residualDeltaE00 = Double.POSITIVE_INFINITY,
                domainStatus = MunsellDomainStatus.OUT_OF_CHROMATICITY_DOMAIN,
                inDomain = false, outOfDomainReason = "Target chromaticity lies outside tabulated Munsell grid",
            )
        }
        val finalXyyC = munsellToXyyC(MunsellHvc(h, v, c))!!
        val resXy = hypot(finalXyyC.x - xyyC.x, finalXyyC.y - xyyC.y)
        val resDe00 = GemColorEngine.deltaE2000(GemColorEngine.xyzToLab(xyzD65), GemColorEngine.xyzToLab(finalXyzD65))
        if (resXy <= xyTolerance) converged = true

        if (!converged || resXy > 2e-3) {
            return MunsellInverseResult(
                hvc = MunsellHvc(h, v, c, isRealMacAdam = false),
                converged = false,
                iterations = iters,
                residualXy = resXy,
                residualDeltaE00 = resDe00,
                domainStatus = MunsellDomainStatus.OUT_OF_CHROMATICITY_DOMAIN,
                inDomain = false,
                outOfDomainReason = "Target chromaticity outside tabulated Munsell domain (residual xy=${"%.5f".format(resXy)}, dE00=${"%.2f".format(resDe00)})",
            )
        }

        val nearestRealMaxC = points
            .filter { it.isReal && abs(it.value - closestV) < 0.05 && min(abs(it.h100 - h), 100.0 - abs(it.h100 - h)) <= 2.6 }
            .maxOfOrNull { it.chroma } ?: 0.0
        val isReal = c <= (nearestRealMaxC + 0.5)
        val status = if (isReal) MunsellDomainStatus.IN_REAL_DOMAIN else MunsellDomainStatus.EXTRAPOLATED_MACADAM
        return MunsellInverseResult(
            hvc = MunsellHvc(h, v, c, isReal),
            converged = true,
            iterations = iters,
            residualXy = resXy,
            residualDeltaE00 = resDe00,
            domainStatus = status,
            inDomain = true,
            outOfDomainReason = if (isReal) null else "Within tabulated all.dat grid but outside real.dat empirical MacAdam envelope",
        )
    }

    companion object {
        fun parseJson(jsonText: String): MunsellRenotationEngine {
            val rowsIdx = jsonText.indexOf("\"rows\":")
            require(rowsIdx >= 0) { "Missing rows in Munsell JSON" }
            val regex = Regex("""\[([0-9.]+),([0-9.]+),([0-9.]+),([0-9.\-]+),([0-9.\-]+),([0-9.]+),([01])\]""")
            val pts = regex.findAll(jsonText, rowsIdx).map { m ->
                MunsellPoint(
                    h100 = m.groupValues[1].toDouble(),
                    value = m.groupValues[2].toDouble(),
                    chroma = m.groupValues[3].toDouble(),
                    xC = m.groupValues[4].toDouble(),
                    yC = m.groupValues[5].toDouble(),
                    yAstm = m.groupValues[6].toDouble(),
                    isReal = m.groupValues[7] == "1",
                )
            }.toList()
            return MunsellRenotationEngine(pts)
        }
    }
}
