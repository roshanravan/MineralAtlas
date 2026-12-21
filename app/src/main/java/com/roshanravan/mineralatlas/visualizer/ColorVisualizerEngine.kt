package com.roshanravan.mineralatlas.visualizer

import com.roshanravan.mineralatlas.color.*
import kotlin.math.*

enum class CutShapePreset(val code: String, val label: String, val aspectRatio: Double) {
    ROUND_BRILLIANT("ROUND_BRILLIANT", "Round Brilliant", 1.0),
    OVAL("OVAL", "Oval", 1.35),
    CUSHION("CUSHION", "Cushion", 1.10),
    EMERALD_STEP("EMERALD_STEP", "Emerald Cut", 1.40),
    PEAR("PEAR", "Pear", 1.48),
    PRINCESS("PRINCESS", "Princess", 1.0),
    CABOCHON("CABOCHON", "Oval Cabochon", 1.33),
}

enum class FacetZone { TABLE, CROWN_STAR, CROWN_BEZEL, PAVILION_DEEP, GIRDLE_FLASH }

data class FacetPolygon(
    val vertices: List<Pair<Double, Double>>,
    val zone: FacetZone,
    val baseLightnessDelta: Double,
    val chromaFactor: Double = 1.0,
)

data class RenderedFacet(
    val polygon: FacetPolygon,
    val mappedRgb: GamutMappedRgb,
    val okLch: OkLch,
)

data class FacetRenderResult(
    val shape: CutShapePreset,
    val facets: List<RenderedFacet>,
    val opticalPhysics: OpticalPhysicsResult,
    val simulatedLightReturnPct: Int,
    val windowingPct: Int,
    val extinctionPct: Int,
    val surroundRgb: GamutMappedRgb,
    val basis: ColorDataBasis = ColorDataBasis.EDUCATIONAL_SIMULATION,
)

/**
 * Pure-Kotlin procedural gemstone facet & optical-phenomena visualization model (PROTO-2).
 * Zero raster BLOBs; preserves perceptual OKLCH hue across facet shading, windowing, and extinction.
 */
object ColorVisualizerEngine {

    fun educationalHtsToOkLch(hueId: Int, tone: Int, saturation: Int): OkLch {
        val hDef = GemNomenclatureValidator.COLORED_STONE_HUES_31.first { it.id == hueId }
        val okL = when (tone.coerceIn(0, 10)) {
            0 -> 0.97; 1 -> 0.91; 2 -> 0.84; 3 -> 0.75; 4 -> 0.66
            5 -> 0.56; 6 -> 0.46; 7 -> 0.35; 8 -> 0.25; 9 -> 0.16; else -> 0.08
        }
        val toneEnvelope = sin(PI * ((10 - tone.coerceIn(1, 9)) / 10.0)).coerceIn(0.25, 1.0)
        val satFrac = when (saturation.coerceIn(1, 6)) {
            1 -> 0.14; 2 -> 0.28; 3 -> 0.44; 4 -> 0.64; 5 -> 0.84; else -> 1.00
        }
        val maxC = 0.23 * toneEnvelope
        return OkLch(okL, maxC * satFrac, hDef.nominalOkLchHueDeg)
    }

    fun generateFacetMesh(shape: CutShapePreset): List<FacetPolygon> {
        val aspect = shape.aspectRatio
        fun ellipsePt(r: Double, angleRad: Double): Pair<Double, Double> =
            (r * cos(angleRad) / aspect) to (r * sin(angleRad))

        return when (shape) {
            CutShapePreset.EMERALD_STEP, CutShapePreset.PRINCESS -> {
                val chamfer = if (shape == CutShapePreset.EMERALD_STEP) 0.22 else 0.04
                val sx = 1.0 / aspect
                val sy = 1.0
                fun oct(scale: Double): List<Pair<Double, Double>> {
                    val x = sx * scale; val y = sy * scale; val cx = chamfer * sx * scale; val cy = chamfer * sy * scale
                    return listOf(
                        -x + cx to -y, x - cx to -y, x to -y + cy, x to y - cy,
                        x - cx to y, -x + cx to y, -x to y - cy, -x to -y + cy,
                    )
                }
                val outer = oct(0.95); val mid = oct(0.74); val tbl = oct(0.54)
                buildList {
                    for (i in 0 until 8) {
                        val j = (i + 1) % 8
                        add(FacetPolygon(listOf(outer[i], outer[j], mid[j], mid[i]), if (i % 2 == 0) FacetZone.PAVILION_DEEP else FacetZone.CROWN_BEZEL, if (i % 2 == 0) -0.14 else 0.09))
                        add(FacetPolygon(listOf(mid[i], mid[j], tbl[j], tbl[i]), if (i % 2 == 0) FacetZone.CROWN_STAR else FacetZone.GIRDLE_FLASH, if (i % 2 == 0) 0.12 else -0.07))
                    }
                    add(FacetPolygon(tbl, FacetZone.TABLE, 0.0))
                }
            }
            CutShapePreset.CABOCHON -> {
                val rings = listOf(0.95, 0.72, 0.48, 0.24)
                val segs = 24
                buildList {
                    for (ri in 0 until rings.size - 1) {
                        val rOut = rings[ri]; val rIn = rings[ri + 1]
                        for (i in 0 until segs) {
                            val a0 = 2.0 * PI * i / segs; val a1 = 2.0 * PI * (i + 1) / segs
                            val highlight = if (i in 15..19 && ri >= 1) 0.22 else (-0.12 + ri * 0.07)
                            add(FacetPolygon(
                                listOf(ellipsePt(rOut, a0), ellipsePt(rOut, a1), ellipsePt(rIn, a1), ellipsePt(rIn, a0)),
                                if (ri == 0) FacetZone.PAVILION_DEEP else FacetZone.CROWN_BEZEL,
                                highlight,
                            ))
                        }
                    }
                    val cap = (0 until segs).map { ellipsePt(rings.last(), 2.0 * PI * it / segs) }
                    add(FacetPolygon(cap, FacetZone.TABLE, 0.14))
                }
            }
            else -> {
                val n = 12
                fun shapePt(r: Double, i: Int, phase: Double = 0.0): Pair<Double, Double> {
                    val a = 2.0 * PI * (i + phase) / n
                    var x = r * cos(a) / aspect
                    var y = r * sin(a)
                    if (shape == CutShapePreset.PEAR && y < 0) {
                        val taper = (1.0 + 0.45 * y).coerceAtLeast(0.15)
                        x *= taper
                    } else if (shape == CutShapePreset.CUSHION) {
                        val p = 0.78
                        x = sign(x) * abs(x).pow(p) * r.pow(1.0 - p)
                        y = sign(y) * abs(y).pow(p) * r.pow(1.0 - p)
                    }
                    return x to y
                }
                val outer = (0 until n).map { shapePt(0.95, it) }
                val star = (0 until n).map { shapePt(0.73, it, 0.5) }
                val table = (0 until n).map { shapePt(0.50, it) }
                buildList {
                    for (i in 0 until n) {
                        val j = (i + 1) % n
                        // Outer crown ring: two complementary triangles tile [outer[i], outer[j], star[j], star[i]] seamlessly
                        add(FacetPolygon(listOf(outer[i], outer[j], star[i]), if (i % 2 == 0) FacetZone.PAVILION_DEEP else FacetZone.CROWN_BEZEL, if (i % 2 == 0) -0.15 else 0.11))
                        add(FacetPolygon(listOf(outer[j], star[j], star[i]), FacetZone.GIRDLE_FLASH, if (i % 3 == 0) 0.16 else -0.09))
                        // Inner crown ring: two complementary triangles tile [star[i], star[j], table[j], table[i]] with ZERO gaps
                        add(FacetPolygon(listOf(star[i], table[j], table[i]), FacetZone.CROWN_STAR, if (i % 2 == 0) 0.08 else -0.06))
                        add(FacetPolygon(listOf(star[i], star[j], table[j]), FacetZone.CROWN_BEZEL, if (i % 2 == 0) -0.05 else 0.10))
                    }
                    add(FacetPolygon(table, FacetZone.TABLE, 0.0))
                }
            }
        }
    }

    fun renderFacetCut(
        bodyOkLch: OkLch,
        shape: CutShapePreset,
        refractiveIndex: Double = 1.77,
        windowingPct: Int = 0,
        extinctionPct: Int = 15,
        surroundMunsellValue: Double = 6.0,
    ): FacetRenderResult {
        val wPct = windowingPct.coerceIn(0, 80)
        val ePct = extinctionPct.coerceIn(0, 80)
        val lightRet = (100 - wPct - ePct).coerceIn(0, 100)
        val physics = GemColorEngine.analyzeOpticalSurface(refractiveIndex)
        val surroundRgb = GemColorEngine.munsellNeutralGray(surroundMunsellValue)
        val surroundOkL = GemColorEngine.xyzD65ToOkLab(GemColorEngine.srgbToXyzD65(surroundRgb.r, surroundRgb.g, surroundRgb.b)).l
        val mesh = generateFacetMesh(shape)

        val wFactor = wPct / 100.0
        val eFactor = ePct / 100.0
        val rendered = mesh.mapIndexed { idx, poly ->
            var l = (bodyOkLch.l + poly.baseLightnessDelta).coerceIn(0.03, 0.98)
            var c = bodyOkLch.c * poly.chromaFactor
            if (poly.zone == FacetZone.TABLE || (poly.zone == FacetZone.CROWN_STAR && wFactor > 0.25)) {
                val blend = if (poly.zone == FacetZone.TABLE) wFactor * 0.85 else (wFactor - 0.25) * 0.6
                l = l * (1.0 - blend) + surroundOkL * blend
                c *= (1.0 - blend * 0.85)
            }
            if (poly.zone == FacetZone.PAVILION_DEEP || (poly.zone == FacetZone.GIRDLE_FLASH && idx % 2 == 0 && eFactor > 0.35)) {
                val dark = (eFactor * 1.15).coerceIn(0.0, 0.92)
                l *= (1.0 - dark)
                c *= (1.0 - dark * 0.6)
            }
            if (poly.zone == FacetZone.GIRDLE_FLASH && poly.baseLightnessDelta > 0.1) {
                l = (l + physics.normalFresnelReflectance * 0.6).coerceAtMost(0.98)
            }
            val facetLch = OkLch(l.coerceIn(0.02, 0.99), c.coerceAtLeast(0.0), bodyOkLch.hDeg)
            val rgb = GemColorEngine.xyzD65ToDisplayRgb(GemColorEngine.okLchToXyzD65(facetLch))
            RenderedFacet(poly, rgb, facetLch)
        }
        return FacetRenderResult(shape, rendered, physics, lightRet, wPct, ePct, surroundRgb)
    }

    fun interpolatePleochroism(ray1: OkLch, ray2: OkLch, polarizerAngleDeg: Double): OkLch {
        val rad = Math.toRadians(polarizerAngleDeg)
        val w1 = cos(rad).pow(2)
        val w2 = sin(rad).pow(2)
        val a1 = GemColorEngine.okLchToOkLab(ray1)
        val a2 = GemColorEngine.okLchToOkLab(ray2)
        return GemColorEngine.okLabToOkLch(OkLab(a1.l * w1 + a2.l * w2, a1.a * w1 + a2.a * w2, a1.b * w1 + a2.b * w2))
    }
}
