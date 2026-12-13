package com.roshanravan.mineralatlas

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Kotlin (KMP-ready, zero Android imports) density-independent mind-map layout,
 * bounding-box, auto-fit viewport & hit-testing engine for Interactive Knowledge Maps (v0.8.5).
 *
 * Solves all physical-device Visual Graph issues:
 * - Coordinates are computed strictly in logical `dp` world units (never raw pixels).
 * - Root node is centered cleanly at world (0, 0) in Radial mode and vertically centered in Tree mode.
 * - Subtree leaf weights guarantee non-overlapping branches and readable labeled node pills.
 * - `computeFitTransform` centers and fits any graph to portrait or landscape viewports automatically.
 */

internal enum class KnowledgeGraphLayoutMode(val label: String) {
    Radial("Radial Map"),
    Tree("Hierarchical Tree"),
}

internal data class PositionedGraphNode(
    val node: KnowledgeNode,
    val xDp: Float,         // Center X in logical dp world coordinates
    val yDp: Float,         // Center Y in logical dp world coordinates
    val widthDp: Float,     // Rounded pill width in dp
    val heightDp: Float,    // Rounded pill height in dp
    val branchIndex: Int,   // 0 for root, 1..N for primary branch color family
    val hiddenChildCount: Int, // > 0 when branch is collapsed
    val totalChildCount: Int,
) {
    val leftDp: Float get() = xDp - widthDp / 2f
    val rightDp: Float get() = xDp + widthDp / 2f
    val topDp: Float get() = yDp - heightDp / 2f
    val bottomDp: Float get() = yDp + heightDp / 2f

    fun containsWorldPoint(wxDp: Float, wyDp: Float, padDp: Float = 8f): Boolean =
        wxDp in (leftDp - padDp)..(rightDp + padDp) && wyDp in (topDp - padDp)..(bottomDp + padDp)
}

internal data class GraphBoundsDp(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
) {
    val width: Float get() = max(1f, maxX - minX)
    val height: Float get() = max(1f, maxY - minY)
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f
}

internal data class KnowledgeGraphLayout(
    val mode: KnowledgeGraphLayoutMode,
    val nodes: List<PositionedGraphNode>,
    val byId: Map<String, PositionedGraphNode>,
    val bounds: GraphBoundsDp,
)

internal data class GraphCameraTransform(
    val scale: Float,      // World-dp to screen-dp scale multiplier
    val panXpx: Float,     // Screen pixel X offset of world origin (0,0)
    val panYpx: Float,     // Screen pixel Y offset of world origin (0,0)
)

internal object KnowledgeMapLayoutEngine {

    /**
     * Progressive initial collapse strategy: keeps Root (depth 0) and Level-1 branches visible
     * on medium/large maps so initial viewport is immediately legible without microscopic dots.
     */
    fun defaultCollapsedIds(map: KnowledgeMap): Set<String> {
        if (map.nodeCount <= 18) return emptySet()
        return map.nodes
            .filter { it.depth >= 1 && map.childrenByParent[it.id].orEmpty().isNotEmpty() }
            .map { it.id }
            .toSet()
    }

    /**
     * Counts all hidden descendants beneath a collapsed node so the badge shows exact hidden subtree size.
     */
    fun countDescendants(map: KnowledgeMap, nodeId: String): Int {
        val kids = map.childrenByParent[nodeId].orEmpty()
        var total = kids.size
        for (k in kids) total += countDescendants(map, k.id)
        return total
    }

    /**
     * Expands all ancestor branches required to reveal a target node (e.g. from search jump).
     */
    fun expandAncestorsFor(map: KnowledgeMap, nodeId: String, currentCollapsed: Set<String>): Set<String> {
        val updated = currentCollapsed.toMutableSet()
        var cur = map.nodesById[nodeId]?.parentId
        while (cur != null) {
            updated.remove(cur)
            cur = map.nodesById[cur]?.parentId
        }
        return updated
    }

    private fun estimateNodePillSizeDp(node: KnowledgeNode, hiddenCount: Int): Pair<Float, Float> {
        val suffixLen = if (hiddenCount > 0) 5 else 0
        val effectiveChars = (node.label.length + suffixLen).coerceIn(6, 46)
        return when (node.depth) {
            0 -> {
                val w = (effectiveChars * 7.8f + 36f).coerceIn(138f, 226f)
                val h = if (effectiveChars > 24) 60f else 48f
                w to h
            }
            1 -> {
                val w = (effectiveChars * 6.9f + 30f).coerceIn(112f, 196f)
                val h = if (effectiveChars > 22) 50f else 40f
                w to h
            }
            else -> {
                val w = (effectiveChars * 6.3f + 24f).coerceIn(96f, 184f)
                val h = if (effectiveChars > 24) 44f else 34f
                w to h
            }
        }
    }

    fun computeLayout(
        map: KnowledgeMap,
        collapsedIds: Set<String>,
        mode: KnowledgeGraphLayoutMode,
        searchQuery: String = "",
    ): KnowledgeGraphLayout {
        val visible = KnowledgeMapEngine.visibleOutlineNodes(map, collapsedIds, searchQuery)
        if (visible.isEmpty()) {
            return KnowledgeGraphLayout(mode, emptyList(), emptyMap(), GraphBoundsDp(-100f, 100f, -100f, 100f))
        }
        val visibleIds = visible.map(KnowledgeNode::id).toSet()
        val root = visible.firstOrNull { it.parentId == null || it.parentId !in visibleIds } ?: visible.first()

        fun visChildren(id: String): List<KnowledgeNode> =
            map.childrenByParent[id].orEmpty().filter { it.id in visibleIds }

        // Assign each node its top-level branch color index (1..K)
        val branchIndexById = mutableMapOf<String, Int>()
        branchIndexById[root.id] = 0
        visChildren(root.id).forEachIndexed { idx, child ->
            fun tagBranch(n: KnowledgeNode, bIdx: Int) {
                branchIndexById[n.id] = bIdx
                visChildren(n.id).forEach { tagBranch(it, bIdx) }
            }
            tagBranch(child, idx + 1)
        }

        // Compute visible leaf count per subtree for non-overlapping space allocation
        val weightById = mutableMapOf<String, Int>()
        fun calcWeight(n: KnowledgeNode): Int {
            val kids = visChildren(n.id)
            val w = if (kids.isEmpty()) 1 else kids.sumOf { calcWeight(it) }
            weightById[n.id] = w
            return w
        }
        calcWeight(root)

        val positioned = mutableListOf<PositionedGraphNode>()
        fun addPositioned(node: KnowledgeNode, xDp: Float, yDp: Float) {
            val allKids = map.childrenByParent[node.id].orEmpty()
            val hidden = if (node.id in collapsedIds && allKids.isNotEmpty()) countDescendants(map, node.id) else 0
            val (w, h) = estimateNodePillSizeDp(node, hidden)
            positioned += PositionedGraphNode(
                node = node,
                xDp = xDp,
                yDp = yDp,
                widthDp = w,
                heightDp = h,
                branchIndex = branchIndexById[node.id] ?: 1,
                hiddenChildCount = hidden,
                totalChildCount = allKids.size,
            )
        }

        when (mode) {
            KnowledgeGraphLayoutMode.Tree -> {
                val colGapDp = 235f
                val rowGapDp = 56f
                var leafCursor = 0
                val yMap = mutableMapOf<String, Float>()
                fun assignY(n: KnowledgeNode): Float {
                    val kids = visChildren(n.id)
                    val y = if (kids.isEmpty()) {
                        (leafCursor++) * rowGapDp
                    } else {
                        val childYs = kids.map { assignY(it) }
                        (childYs.first() + childYs.last()) / 2f
                    }
                    yMap[n.id] = y
                    return y
                }
                val rootY = assignY(root)
                // Center root cleanly at (0, 0) in world coordinates
                fun emitTree(n: KnowledgeNode, depth: Int) {
                    val x = depth * colGapDp
                    val y = (yMap[n.id] ?: 0f) - rootY
                    addPositioned(n, x, y)
                    visChildren(n.id).forEach { emitTree(it, depth + 1) }
                }
                emitTree(root, 0)
            }

            KnowledgeGraphLayoutMode.Radial -> {
                addPositioned(root, 0f, 0f)
                val topKids = visChildren(root.id)
                val totalLeaves = max(1, weightById[root.id] ?: 1)
                // Compute ring radii dynamically so dense branches never collide
                val ring1Radius = max(210f, topKids.size * 34f).coerceAtMost(380f)
                val ringStep = 215f

                fun placeRadial(node: KnowledgeNode, depth: Int, startAngle: Double, sweepAngle: Double) {
                    val kids = visChildren(node.id)
                    if (kids.isEmpty()) return
                    val subTotal = max(1, kids.sumOf { weightById[it.id] ?: 1 })
                    var cursorAngle = startAngle
                    val radius = if (depth == 1) ring1Radius else ring1Radius + (depth - 1) * ringStep
                    for (child in kids) {
                        val w = weightById[child.id] ?: 1
                        val childSweep = sweepAngle * (w.toDouble() / subTotal.toDouble())
                        val midAngle = cursorAngle + childSweep / 2.0
                        // Slightly elliptical aspect factor (1.28x horizontal) improves wide pill readability!
                        val x = (cos(midAngle) * radius * 1.28).toFloat()
                        val y = (sin(midAngle) * radius * 0.92).toFloat()
                        addPositioned(child, x, y)
                        placeRadial(child, depth + 1, cursorAngle, childSweep)
                        cursorAngle += childSweep
                    }
                }
                if (topKids.isNotEmpty()) {
                    // Start at -90 deg (12 o'clock) for balanced visual symmetry
                    placeRadial(root, 1, -PI / 2.0, 2.0 * PI)
                }
            }
        }

        val minX = positioned.minOf { it.leftDp } - 28f
        val maxX = positioned.maxOf { it.rightDp } + 28f
        val minY = positioned.minOf { it.topDp } - 28f
        val maxY = positioned.maxOf { it.bottomDp } + 28f

        return KnowledgeGraphLayout(
            mode = mode,
            nodes = positioned,
            byId = positioned.associateBy { it.node.id },
            bounds = GraphBoundsDp(minX, maxX, minY, maxY),
        )
    }

    /**
     * Automatically fits and centers the graph bounding box into the active viewport (portrait or landscape),
     * converting cleanly between dp world units and screen pixels using `density`.
     */
    fun computeFitTransform(
        bounds: GraphBoundsDp,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        density: Float,
        paddingDp: Float = 24f,
    ): GraphCameraTransform {
        if (viewportWidthPx <= 1f || viewportHeightPx <= 1f || density <= 0.1f) {
            return GraphCameraTransform(1f, viewportWidthPx / 2f, viewportHeightPx / 2f)
        }
        val availWdp = max(80f, viewportWidthPx / density - paddingDp * 2f)
        val availHdp = max(80f, viewportHeightPx / density - paddingDp * 2f)
        val rawScale = min(availWdp / bounds.width, availHdp / bounds.height)
        val clampedScale = rawScale.coerceIn(0.32f, 1.35f)
        val panXpx = (viewportWidthPx / 2f) - bounds.centerX * clampedScale * density
        val panYpx = (viewportHeightPx / 2f) - bounds.centerY * clampedScale * density
        return GraphCameraTransform(clampedScale, panXpx, panYpx)
    }

    /**
     * Centers the camera on a specific node at a comfortable legible zoom level.
     */
    fun computeCenterOnNode(
        node: PositionedGraphNode,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        density: Float,
        targetScale: Float = 1.0f,
    ): GraphCameraTransform {
        val s = targetScale.coerceIn(0.45f, 2.4f)
        val panXpx = (viewportWidthPx / 2f) - node.xDp * s * density
        val panYpx = (viewportHeightPx / 2f) - node.yDp * s * density
        return GraphCameraTransform(s, panXpx, panYpx)
    }

    fun screenPxToWorldDp(
        screenXpx: Float,
        screenYpx: Float,
        camera: GraphCameraTransform,
        density: Float,
    ): Pair<Float, Float> {
        val factor = max(0.01f, camera.scale * density)
        return ((screenXpx - camera.panXpx) / factor) to ((screenYpx - camera.panYpx) / factor)
    }

    fun hitTest(
        layout: KnowledgeGraphLayout,
        screenXpx: Float,
        screenYpx: Float,
        camera: GraphCameraTransform,
        density: Float,
    ): PositionedGraphNode? {
        val (wx, wy) = screenPxToWorldDp(screenXpx, screenYpx, camera, density)
        // Prefer front-most hit (reverse draw order)
        return layout.nodes.asReversed().firstOrNull { it.containsWorldPoint(wx, wy, padDp = 10f) }
    }
}
