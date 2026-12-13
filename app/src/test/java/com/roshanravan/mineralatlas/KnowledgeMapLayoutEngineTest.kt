package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class KnowledgeMapLayoutEngineTest {

    private fun buildSampleMap(childBranches: Int = 6, leavesPerBranch: Int = 4): KnowledgeMap {
        val nodes = mutableListOf<KnowledgeNode>()
        nodes += KnowledgeNode("root", null, 0, 0, "Diamond Clarity & Cut Master Map", "root", null, null, null)
        var order = 1
        for (b in 1..childBranches) {
            val bid = "b_$b"
            nodes += KnowledgeNode(bid, "root", 1, order++, "Branch $b Overview", "rounded", null, null, null)
            for (l in 1..leavesPerBranch) {
                nodes += KnowledgeNode("l_${b}_$l", bid, 2, order++, "Detail Node $b.$l", "default", null, null, null)
            }
        }
        return KnowledgeMap(
            id = "sample_map",
            slug = "sample-map",
            title = "Sample Map",
            author = "Farshid Roshanravan",
            repo = "roshanravan/sample",
            url = "https://github.com/roshanravan/sample",
            diagramType = "mindmap",
            category = "Gemology",
            summary = "Test map",
            licenseNote = "MIT",
            nodeCount = nodes.size,
            maxDepth = 2,
            nodes = nodes,
        )
    }

    @Test
    fun radialAndTreeLayoutsCenterGraphAndKeepPortraitLandscapeInViewport() {
        val map = buildSampleMap(childBranches = 6, leavesPerBranch = 4) // 1 + 6 + 24 = 31 nodes
        val defaultCollapsed = KnowledgeMapLayoutEngine.defaultCollapsedIds(map)
        assertEquals("Level-1 branches should start collapsed on >18-node maps", 6, defaultCollapsed.size)

        for (mode in KnowledgeGraphLayoutMode.entries) {
            val layout = KnowledgeMapLayoutEngine.computeLayout(map, defaultCollapsed, mode)
            assertEquals("Root + 6 Level-1 branches visible initially", 7, layout.nodes.size)

            val rootPos = layout.byId["root"]
            assertNotNull(rootPos)
            assertTrue("Root pill width should be legible (>= 138 dp)", rootPos!!.widthDp >= 138f)
            assertTrue("Root pill height should be legible (>= 48 dp)", rootPos.heightDp >= 48f)

            // Hidden descendant count badges on collapsed level-1 branches
            layout.nodes.filter { it.node.depth == 1 }.forEach { branch ->
                assertEquals(4, branch.hiddenChildCount)
                assertEquals(4, branch.totalChildCount)
            }

            // Portrait phone viewport (1080x1920 px @ 2.75 density)
            val portraitCam = KnowledgeMapLayoutEngine.computeFitTransform(layout.bounds, 1080f, 1920f, 2.75f)
            assertTrue("Portrait scale should stay legible (>= 0.32)", portraitCam.scale >= 0.32f)
            val centerScreenX = layout.bounds.centerX * portraitCam.scale * 2.75f + portraitCam.panXpx
            val centerScreenY = layout.bounds.centerY * portraitCam.scale * 2.75f + portraitCam.panYpx
            assertEquals("Graph center X must sit at viewport horizontal center", 540f, centerScreenX, 1.5f)
            assertEquals("Graph center Y must sit at viewport vertical center", 960f, centerScreenY, 1.5f)

            // Landscape viewport (2200x960 px @ 2.75 density)
            val landCam = KnowledgeMapLayoutEngine.computeFitTransform(layout.bounds, 2200f, 960f, 2.75f)
            val landCenterX = layout.bounds.centerX * landCam.scale * 2.75f + landCam.panXpx
            val landCenterY = layout.bounds.centerY * landCam.scale * 2.75f + landCam.panYpx
            assertEquals(1100f, landCenterX, 1.5f)
            assertEquals(480f, landCenterY, 1.5f)

            // Hit-testing on root center hits root
            val rootScreenX = rootPos.xDp * portraitCam.scale * 2.75f + portraitCam.panXpx
            val rootScreenY = rootPos.yDp * portraitCam.scale * 2.75f + portraitCam.panYpx
            val hit = KnowledgeMapLayoutEngine.hitTest(layout, rootScreenX, rootScreenY, portraitCam, 2.75f)
            assertEquals("root", hit?.node?.id)
        }
    }

    @Test
    fun expandedRadialAndTreeLayoutsHaveFiniteDistinctCoordinates() {
        val map = buildSampleMap(childBranches = 5, leavesPerBranch = 3)
        for (mode in KnowledgeGraphLayoutMode.entries) {
            val layout = KnowledgeMapLayoutEngine.computeLayout(map, emptySet(), mode)
            assertEquals(21, layout.nodes.size)
            layout.nodes.forEach { n ->
                assertTrue(n.xDp.isFinite() && n.yDp.isFinite())
                assertTrue(n.widthDp > 0f && n.heightDp > 0f)
            }
            // No two nodes occupy the exact same center point
            for (i in layout.nodes.indices) {
                for (j in i + 1 until layout.nodes.size) {
                    val a = layout.nodes[i]
                    val b = layout.nodes[j]
                    val dist = abs(a.xDp - b.xDp) + abs(a.yDp - b.yDp)
                    assertTrue("Nodes ${a.node.id} and ${b.node.id} collapsed onto same spot in $mode", dist > 25f)
                }
            }
        }
    }

    @Test
    fun expandAncestorsRevealsDeepSearchTargetAndCentersCamera() {
        val map = buildSampleMap(childBranches = 5, leavesPerBranch = 4) // 26 nodes > 18 threshold
        val collapsed = KnowledgeMapLayoutEngine.defaultCollapsedIds(map)
        val revealed = KnowledgeMapLayoutEngine.expandAncestorsFor(map, "l_3_2", collapsed)
        assertTrue("Target branch b_3 must be expanded", "b_3" !in revealed)
        assertTrue("Other collapsed branches remain collapsed", "b_1" in revealed)

        val layout = KnowledgeMapLayoutEngine.computeLayout(map, revealed, KnowledgeGraphLayoutMode.Radial)
        val target = layout.byId["l_3_2"]
        assertNotNull(target)
        val cam = KnowledgeMapLayoutEngine.computeCenterOnNode(target!!, 1080f, 1600f, 3.0f, 1.0f)
        val hit = KnowledgeMapLayoutEngine.hitTest(layout, 540f, 800f, cam, 3.0f)
        assertEquals("l_3_2", hit?.node?.id)

        // Far off-canvas point returns null hit
        val miss = KnowledgeMapLayoutEngine.hitTest(layout, -9999f, -9999f, cam, 3.0f)
        assertNull(miss)
    }
}
