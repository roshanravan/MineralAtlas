package com.roshanravan.mineralatlas.visualizer

import com.roshanravan.mineralatlas.ScientificEnhancementsEngine
import com.roshanravan.mineralatlas.color.*
import org.junit.Assert.*
import org.junit.Test
import java.util.ArrayDeque
import kotlin.math.*

class ColorVisualizerTest {

    @Test
    fun testAll31HuesAnd7CutShapesRenderCleanly() {
        var totalFacets = 0
        for (h in GemNomenclatureValidator.COLORED_STONE_HUES_31) {
            for (tone in listOf(2, 5, 8)) {
                for (sat in listOf(1, 4, 6)) {
                    val lch = ColorVisualizerEngine.educationalHtsToOkLch(h.id, tone, sat)
                    val rgb = GemColorEngine.xyzD65ToDisplayRgb(GemColorEngine.okLchToXyzD65(lch))
                    assertTrue(rgb.r in 0.0..1.0 && rgb.g in 0.0..1.0 && rgb.b in 0.0..1.0)
                }
            }
        }
        val sapphireLch = ColorVisualizerEngine.educationalHtsToOkLch(25, 6, 5)
        for (shape in CutShapePreset.entries) {
            val res = ColorVisualizerEngine.renderFacetCut(sapphireLch, shape, 1.77, windowingPct = 10, extinctionPct = 15)
            assertTrue("Shape ${shape.code} must have facets", res.facets.isNotEmpty())
            assertEquals(75, res.simulatedLightReturnPct)
            assertEquals(ColorDataBasis.EDUCATIONAL_SIMULATION, res.basis)
            totalFacets += res.facets.size
        }
        assertEquals("7 watertight cuts must contain 303 closed facets after inner-crown fix", 303, totalFacets)
        println("METRIC|proto2_total_facets_across_7_cuts|$totalFacets")
    }

    private fun pointInPolygonOrOnEdge(px: Double, py: Double, verts: List<Pair<Double, Double>>, eps: Double = 1e-4): Boolean {
        var inside = false
        val n = verts.size
        var j = n - 1
        for (i in 0 until n) {
            val (xi, yi) = verts[i]
            val (xj, yj) = verts[j]
            // Distance to segment check to eliminate floating-point boundary cracks
            val dx = xj - xi
            val dy = yj - yi
            val len2 = dx * dx + dy * dy
            if (len2 > 1e-12) {
                val t = (((px - xi) * dx + (py - yi) * dy) / len2).coerceIn(0.0, 1.0)
                val cx = xi + t * dx
                val cy = yi + t * dy
                if (hypot(px - cx, py - cy) <= eps) return true
            }
            val intersect = ((yi > py) != (yj > py)) &&
                (px < (xj - xi) * (py - yi) / (yj - yi + 1e-18) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    @Test
    fun testAll7CutShapesHaveZeroInteriorBackgroundBleedHolesAndValidGeometry() {
        val grid = 160 // Pure-Kotlin analytical coverage grid spanning [-1.1, +1.1]
        val rubyLch = ColorVisualizerEngine.educationalHtsToOkLch(1, 5, 6)

        for (shape in CutShapePreset.entries) {
            val res = ColorVisualizerEngine.renderFacetCut(rubyLch, shape, 1.77, windowingPct = 0, extinctionPct = 15)
            for (f in res.facets) {
                assertTrue("Facet in ${shape.code} must have >= 3 vertices", f.polygon.vertices.size >= 3)
                var signedArea2 = 0.0
                for (k in f.polygon.vertices.indices) {
                    val (vx, vy) = f.polygon.vertices[k]
                    val (nx, ny) = f.polygon.vertices[(k + 1) % f.polygon.vertices.size]
                    assertTrue("Non-finite vertex in ${shape.code}", vx.isFinite() && vy.isFinite())
                    signedArea2 += (vx * ny - nx * vy)
                }
                assertTrue("Degenerate zero-area facet in ${shape.code}", abs(signedArea2) > 1e-6)
            }

            val covered = BooleanArray(grid * grid)
            var coveredCount = 0
            for (gy in 0 until grid) {
                val py = -1.1 + 2.2 * (gy + 0.5) / grid
                for (gx in 0 until grid) {
                    val px = -1.1 + 2.2 * (gx + 0.5) / grid
                    val hit = res.facets.any { pointInPolygonOrOnEdge(px, py, it.polygon.vertices) }
                    if (hit) {
                        covered[gy * grid + gx] = true
                        coveredCount++
                    }
                }
            }

            // Flood-fill all uncovered exterior cells from the grid border
            val exterior = BooleanArray(grid * grid)
            val queue = ArrayDeque<Int>()
            fun enqueueIfUncovered(x: Int, y: Int) {
                val idx = y * grid + x
                if (!covered[idx] && !exterior[idx]) {
                    exterior[idx] = true
                    queue.add(idx)
                }
            }
            for (x in 0 until grid) {
                enqueueIfUncovered(x, 0)
                enqueueIfUncovered(x, grid - 1)
            }
            for (y in 0 until grid) {
                enqueueIfUncovered(0, y)
                enqueueIfUncovered(grid - 1, y)
            }
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val x = idx % grid
                val y = idx / grid
                if (x > 0) enqueueIfUncovered(x - 1, y)
                if (x + 1 < grid) enqueueIfUncovered(x + 1, y)
                if (y > 0) enqueueIfUncovered(x, y - 1)
                if (y + 1 < grid) enqueueIfUncovered(x, y + 1)
            }

            var interiorHoleCells = 0
            for (i in 0 until grid * grid) {
                if (!covered[i] && !exterior[i]) interiorHoleCells++
            }
            assertTrue("Shape ${shape.code} must cover substantial interior area", coveredCount > 3_500)
            assertEquals(
                "Shape ${shape.code} has $interiorHoleCells interior background-bleed hole cells!",
                0,
                interiorHoleCells,
            )
        }
    }

    @Test
    fun testOpticalSurfacePhysicsParityWithScientificEnhancementsEngine() {
        for (ri in listOf(1.544, 1.77, 2.417)) {
            val legacy = ScientificEnhancementsEngine.analyzeOpticalSurface(ri)!!
            val color = GemColorEngine.analyzeOpticalSurface(ri)
            assertEquals("Critical angle drift at RI=$ri", legacy.criticalAngleDeg, color.criticalAngleDeg, 1e-9)
            assertEquals("Brewster angle drift at RI=$ri", legacy.brewsterAngleDeg, color.brewsterAngleDeg, 1e-9)
            assertEquals("Fresnel reflectance drift at RI=$ri", legacy.fresnelReflectancePct, color.normalFresnelReflectance * 100.0, 1e-9)
        }
    }

    @Test
    fun testWindowingAndExtinctionModulateTableAndPavilionCorrectly() {
        val rubyLch = ColorVisualizerEngine.educationalHtsToOkLch(31, 5, 6)
        val ideal = ColorVisualizerEngine.renderFacetCut(rubyLch, CutShapePreset.OVAL, 1.77, windowingPct = 0, extinctionPct = 10)
        val windowed = ColorVisualizerEngine.renderFacetCut(rubyLch, CutShapePreset.OVAL, 1.77, windowingPct = 55, extinctionPct = 10)
        val extinct = ColorVisualizerEngine.renderFacetCut(rubyLch, CutShapePreset.OVAL, 1.77, windowingPct = 0, extinctionPct = 60)

        val tableIdeal = ideal.facets.first { it.polygon.zone == FacetZone.TABLE }
        val tableWindowed = windowed.facets.first { it.polygon.zone == FacetZone.TABLE }
        assertTrue("Windowing must reduce table chroma", tableWindowed.okLch.c < tableIdeal.okLch.c * 0.65)

        val pavIdeal = ideal.facets.first { it.polygon.zone == FacetZone.PAVILION_DEEP }
        val pavExtinct = extinct.facets.first { it.polygon.zone == FacetZone.PAVILION_DEEP }
        assertTrue("Extinction must darken deep pavilion facets", pavExtinct.okLch.l < pavIdeal.okLch.l * 0.5)
    }

    @Test
    fun testPleochroismInterpolationBoundaries() {
        val rayO = ColorVisualizerEngine.educationalHtsToOkLch(24, 5, 5)
        val rayE = ColorVisualizerEngine.educationalHtsToOkLch(27, 6, 5)
        val at0 = ColorVisualizerEngine.interpolatePleochroism(rayO, rayE, 0.0)
        val at90 = ColorVisualizerEngine.interpolatePleochroism(rayO, rayE, 90.0)
        val at45 = ColorVisualizerEngine.interpolatePleochroism(rayO, rayE, 45.0)
        assertEquals(rayO.l, at0.l, 1e-6)
        assertEquals(rayE.l, at90.l, 1e-6)
        assertTrue(at45.l in min(rayO.l, rayE.l)..max(rayO.l, rayE.l))
    }
}
