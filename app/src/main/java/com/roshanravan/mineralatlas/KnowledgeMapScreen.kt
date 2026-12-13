package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Interactive Knowledge Map Explorer UI (Overhauled in v0.8.5).
 *
 * Fixes all physical-device Visual Graph issues:
 * - True density-independent dp layout via KnowledgeMapLayoutEngine (Radial Mind Map & Hierarchical Tree)
 * - Auto-centers root & auto-fits bounding box to viewport on open, resize, orientation change & layout switch
 * - Crisp rounded labeled node pills via TextMeasurer + drawText with light/dark theme contrast
 * - Distinct branch colors, smooth cubic Bézier edges, collapsed `+N` child-count badges
 * - Centroid-anchored pinch-to-zoom, smooth panning, Zoom +/- / Fit / Reset / Full-Screen / Search-Jump
 * - Preserves selected node across layouts + preserves Tree & Outline mode, bookmarks & canonical links.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KnowledgeMapScreen(
    initialQuery: String = "",
    onOpenCanonicalLink: (linkType: String, linkId: String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val dataset = remember(context) { KnowledgeMapStore.loadDataset(context) }

    var selectedMapId by rememberSaveable { mutableStateOf<String?>(null) }
    var viewMode by rememberSaveable { mutableStateOf("graph") } // "graph" or "tree"
    var layoutMode by rememberSaveable { mutableStateOf(KnowledgeGraphLayoutMode.Radial) }
    var isFullScreen by rememberSaveable { mutableStateOf(false) }
    var catalogQuery by rememberSaveable { mutableStateOf("") }
    var mapSearchQuery by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var bookmarkedIds by remember { mutableStateOf(KnowledgeMapStore.loadBookmarkedNodeIds(context)) }
    var collapsedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusNodeRequestId by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var focusCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(initialQuery) {
        val raw = initialQuery.trim()
        if (raw.isEmpty()) return@LaunchedEffect
        val parts = raw.split('|', limit = 2)
        val first = parts[0].trim()
        val tail = parts.getOrNull(1)?.trim().orEmpty()
        val directMap = dataset.mapsById[first]
            ?: dataset.maps.firstOrNull { it.repo.equals(first, true) || it.title.contains(first, true) }
        if (directMap != null) {
            selectedMapId = directMap.id
            selectedNodeId = directMap.rootNode?.id
            collapsedIds = KnowledgeMapLayoutEngine.defaultCollapsedIds(directMap)
            if (tail.isNotEmpty()) mapSearchQuery = tail
        } else {
            catalogQuery = raw
        }
    }

    val activeMap = selectedMapId?.let { dataset.mapsById[it] }

    if (activeMap == null) {
        val categories = remember(dataset) {
            listOf("All") + dataset.maps.map(KnowledgeMap::category).distinct().sorted()
        }
        val filteredMaps = remember(dataset, catalogQuery, categoryFilter) {
            val q = catalogQuery.trim().lowercase()
            dataset.maps.filter { m ->
                (categoryFilter == "All" || m.category == categoryFilter) &&
                    (q.isEmpty() || m.title.lowercase().contains(q) || m.category.lowercase().contains(q) ||
                        m.nodes.any { it.label.lowercase().contains(q) })
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text("Interactive Knowledge Maps", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${dataset.maps.size} structured maps & timelines (${dataset.maps.sumOf { it.nodeCount }} searchable nodes) authored by ${dataset.author}. Tap any map for Radial/Tree Visual Graph or Collapsible Outline exploration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                OutlinedTextField(
                    value = catalogQuery,
                    onValueChange = { catalogQuery = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search across all 12 maps & 748 nodes...") },
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                    }
                }
            }
            items(filteredMaps, key = { it.id }) { map ->
                val refDetails = remember(map.id) {
                    listOf(
                        SourceReferenceDetail(
                            title = map.title,
                            authorOrInstitution = map.author,
                            applicabilityNotes = "GitHub repository: ${map.repo} (${map.nodeCount} nodes · ${map.maxDepth} hierarchy levels)",
                            licensingInfo = map.licenseNote,
                        )
                    )
                }
                ElevatedCard(
                    onClick = {
                        selectedMapId = map.id
                        selectedNodeId = map.rootNode?.id
                        collapsedIds = KnowledgeMapLayoutEngine.defaultCollapsedIds(map)
                        isFullScreen = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(map.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${map.category} · ${map.nodeCount} nodes · ${if (map.diagramType == "timeline_gantt") "Timeline" else "Mind Map"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            ContextualSourceInfoIcon(refDetails)
                        }
                        Text(map.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    } else {
        val visibleNodes = remember(activeMap, collapsedIds, mapSearchQuery) {
            KnowledgeMapEngine.visibleOutlineNodes(activeMap, collapsedIds, mapSearchQuery)
        }
        val selectedNode = selectedNodeId?.let { activeMap.nodesById[it] } ?: activeMap.rootNode
        val mapRef = remember(activeMap.id) {
            listOf(
                SourceReferenceDetail(
                    title = activeMap.title,
                    authorOrInstitution = activeMap.author,
                    applicabilityNotes = "Original Mermaid ${activeMap.diagramType} (${activeMap.repo})",
                    licensingInfo = activeMap.licenseNote,
                )
            )
        }

        Column(Modifier.fillMaxSize()) {
            // Compact Header Controls (hidden in optional full-screen graph mode)
            if (!isFullScreen || viewMode != "graph") {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { selectedMapId = null; mapSearchQuery = ""; isFullScreen = false }) { Text("← Maps") }
                            Text(
                                activeMap.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            ContextualSourceInfoIcon(mapRef)
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = viewMode == "graph", onClick = { viewMode = "graph" }, label = { Text("Visual Graph") })
                            FilterChip(selected = viewMode == "tree", onClick = { viewMode = "tree"; isFullScreen = false }, label = { Text("Tree & Outline") })
                            if (viewMode == "graph") {
                                FilterChip(
                                    selected = layoutMode == KnowledgeGraphLayoutMode.Radial,
                                    onClick = { layoutMode = KnowledgeGraphLayoutMode.Radial },
                                    label = { Text("Radial") },
                                )
                                FilterChip(
                                    selected = layoutMode == KnowledgeGraphLayoutMode.Tree,
                                    onClick = { layoutMode = KnowledgeGraphLayoutMode.Tree },
                                    label = { Text("Tree Layout") },
                                )
                            }
                            AssistChip(onClick = { collapsedIds = emptySet() }, label = { Text("Expand All") })
                            AssistChip(
                                onClick = {
                                    collapsedIds = activeMap.nodes
                                        .filter { it.depth >= 1 && activeMap.childrenByParent[it.id].orEmpty().isNotEmpty() }
                                        .map { it.id }
                                        .toSet()
                                },
                                label = { Text("Collapse All") },
                            )
                        }
                        // Search bar works in BOTH Visual Graph and Tree & Outline modes
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = mapSearchQuery,
                                onValueChange = { mapSearchQuery = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                label = { Text("Search & jump to node...") },
                            )
                            if (mapSearchQuery.isNotBlank()) {
                                val firstMatch = activeMap.nodes.firstOrNull { it.label.contains(mapSearchQuery.trim(), ignoreCase = true) }
                                if (firstMatch != null) {
                                    FilledTonalButton(onClick = {
                                        collapsedIds = KnowledgeMapLayoutEngine.expandAncestorsFor(activeMap, firstMatch.id, collapsedIds)
                                        selectedNodeId = firstMatch.id
                                        focusCounter++
                                        focusNodeRequestId = firstMatch.id to focusCounter
                                    }) { Text("Jump") }
                                }
                            }
                        }
                    }
                }
            }

            if (viewMode == "graph") {
                InteractiveMindMapCanvas(
                    map = activeMap,
                    collapsedIds = collapsedIds,
                    layoutMode = layoutMode,
                    searchQuery = mapSearchQuery,
                    selectedNodeId = selectedNode?.id,
                    focusNodeRequest = focusNodeRequestId,
                    isFullScreen = isFullScreen,
                    onToggleFullScreen = { isFullScreen = !isFullScreen },
                    onSelectNode = { node -> selectedNodeId = node.id },
                    onToggleBranch = { node ->
                        selectedNodeId = node.id
                        if (activeMap.childrenByParent[node.id].orEmpty().isNotEmpty() && node.depth >= 1) {
                            collapsedIds = if (node.id in collapsedIds) collapsedIds - node.id else collapsedIds + node.id
                        }
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(visibleNodes, key = { it.id }) { node ->
                        val hasChildren = activeMap.childrenByParent[node.id].orEmpty().isNotEmpty()
                        val isCollapsed = node.id in collapsedIds
                        val isSelected = selectedNode?.id == node.id
                        val indentDp = (node.depth * 14).coerceAtMost(56).dp
                        val isBookmarked = node.id in bookmarkedIds

                        OutlinedCard(
                            onClick = {
                                selectedNodeId = node.id
                                if (hasChildren) {
                                    collapsedIds = if (isCollapsed) collapsedIds - node.id else collapsedIds + node.id
                                }
                            },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier.fillMaxWidth().padding(start = indentDp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    when {
                                        hasChildren && isCollapsed -> "▸"
                                        hasChildren -> "▾"
                                        else -> "•"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        node.label,
                                        style = if (node.depth <= 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (node.depth <= 1) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    val sub = listOfNotNull(
                                        node.dateRange,
                                        if (hasChildren) "${activeMap.childrenByParent[node.id]?.size ?: 0} subtopics" else null,
                                        node.linkType?.let { "Linked: $it" },
                                    ).joinToString(" · ")
                                    if (sub.isNotEmpty()) {
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { bookmarkedIds = KnowledgeMapStore.toggleBookmark(context, node.id) }) {
                                    Icon(
                                        if (isBookmarked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Bookmark node",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Node Detail Bar (compact; hidden only in full-screen graph mode)
            if (selectedNode != null && (!isFullScreen || viewMode != "graph")) {
                val path = remember(activeMap.id, selectedNode.id) {
                    KnowledgeMapEngine.breadcrumbPath(activeMap, selectedNode.id).joinToString(" › ") { it.label }
                }
                val related = remember(activeMap.id, selectedNode.id) {
                    KnowledgeMapEngine.relatedNodes(activeMap, selectedNode.id).take(5)
                }
                val childCount = activeMap.childrenByParent[selectedNode.id].orEmpty().size
                val isSelectedCollapsed = selectedNode.id in collapsedIds
                Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        AdaptiveHeaderActionRow(
                            title = selectedNode.label,
                            titleStyle = MaterialTheme.typography.titleSmall,
                            titleFontWeight = FontWeight.SemiBold,
                        ) {
                            ResponsiveActionRow(horizontalSpacing = 6.dp) {
                                if (childCount > 0 && selectedNode.depth >= 1) {
                                    OutlinedButton(
                                        onClick = {
                                            collapsedIds = if (isSelectedCollapsed) collapsedIds - selectedNode.id else collapsedIds + selectedNode.id
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        NoWrapLabel(if (isSelectedCollapsed) "Expand (+$childCount)" else "Collapse")
                                    }
                                }
                                if (selectedNode.linkType != null && selectedNode.linkId != null) {
                                    Button(
                                        onClick = { onOpenCanonicalLink(selectedNode.linkType, selectedNode.linkId) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        NoWrapLabel("Open ${selectedNode.linkType}")
                                    }
                                }
                            }
                        }
                        if (related.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                related.forEach { rel ->
                                    AssistChip(
                                        onClick = {
                                            collapsedIds = KnowledgeMapLayoutEngine.expandAncestorsFor(activeMap, rel.id, collapsedIds)
                                            selectedNodeId = rel.id
                                            focusCounter++
                                            focusNodeRequestId = rel.id to focusCounter
                                        },
                                        label = { Text(rel.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveMindMapCanvas(
    map: KnowledgeMap,
    collapsedIds: Set<String>,
    layoutMode: KnowledgeGraphLayoutMode,
    searchQuery: String,
    selectedNodeId: String?,
    focusNodeRequest: Pair<String, Int>?,
    isFullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    onSelectNode: (KnowledgeNode) -> Unit,
    onToggleBranch: (KnowledgeNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val textMeasurer = rememberTextMeasurer()
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val layout = remember(map.id, collapsedIds, layoutMode, searchQuery) {
        KnowledgeMapLayoutEngine.computeLayout(map, collapsedIds, layoutMode, searchQuery)
    }

    var camera by remember(map.id, layoutMode) {
        mutableStateOf(GraphCameraTransform(1f, 0f, 0f))
    }

    // Automatically fit and center the graph whenever map, layout mode, collapsed state, or screen orientation/size changes
    LaunchedEffect(map.id, layoutMode, viewportSize, layout.bounds) {
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            camera = KnowledgeMapLayoutEngine.computeFitTransform(
                bounds = layout.bounds,
                viewportWidthPx = viewportSize.width.toFloat(),
                viewportHeightPx = viewportSize.height.toFloat(),
                density = density,
                paddingDp = 24f,
            )
        }
    }

    // Smooth camera focus when user jumps to a searched or related node
    LaunchedEffect(focusNodeRequest, viewportSize) {
        val targetId = focusNodeRequest?.first ?: return@LaunchedEffect
        val target = layout.byId[targetId] ?: return@LaunchedEffect
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            camera = KnowledgeMapLayoutEngine.computeCenterOnNode(
                node = target,
                viewportWidthPx = viewportSize.width.toFloat(),
                viewportHeightPx = viewportSize.height.toFloat(),
                density = density,
                targetScale = 1.05f,
            )
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canvasBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    // High-contrast distinct branch palette adapted for light and dark themes
    val branchColors = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF4DD0E1), // Cyan
                Color(0xFF81C784), // Emerald
                Color(0xFFFFB74D), // Amber
                Color(0xFFBA68C8), // Amethyst
                Color(0xFF64B5F6), // Sapphire
                Color(0xFFE57373), // Ruby
                Color(0xFFA1887F), // Bronze
                Color(0xFFFFD54F), // Gold
            )
        } else {
            listOf(
                Color(0xFF00796B), // Deep Teal
                Color(0xFF1565C0), // Sapphire Blue
                Color(0xFFC62828), // Ruby Red
                Color(0xFF6A1B9A), // Royal Purple
                Color(0xFFEF6C00), // Warm Amber
                Color(0xFF2E7D32), // Forest Emerald
                Color(0xFF4E342E), // Deep Umber
                Color(0xFF00838F), // Ocean Cyan
            )
        }
    }

    fun zoomAroundCenter(factor: Float) {
        val cx = viewportSize.width / 2f
        val cy = viewportSize.height / 2f
        val newScale = (camera.scale * factor).coerceIn(0.28f, 3.2f)
        val actual = newScale / camera.scale
        camera = GraphCameraTransform(
            scale = newScale,
            panXpx = cx - (cx - camera.panXpx) * actual,
            panYpx = cy - (cy - camera.panYpx) * actual,
        )
    }

    fun fitToScreen() {
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            camera = KnowledgeMapLayoutEngine.computeFitTransform(
                bounds = layout.bounds,
                viewportWidthPx = viewportSize.width.toFloat(),
                viewportHeightPx = viewportSize.height.toFloat(),
                density = density,
                paddingDp = 24f,
            )
        }
    }

    Box(
        modifier = modifier
            .background(canvasBg)
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(map.id, layoutMode) {
                    detectTransformGestures { centroid, drag, zoom, _ ->
                        val newScale = (camera.scale * zoom).coerceIn(0.28f, 3.2f)
                        val ratio = newScale / camera.scale
                        val newPanX = centroid.x - (centroid.x - camera.panXpx) * ratio + drag.x
                        val newPanY = centroid.y - (centroid.y - camera.panYpx) * ratio + drag.y
                        camera = GraphCameraTransform(newScale, newPanX, newPanY)
                    }
                }
                .pointerInput(layout, camera, density) {
                    detectTapGestures(
                        onTap = { tap ->
                            val hit = KnowledgeMapLayoutEngine.hitTest(layout, tap.x, tap.y, camera, density)
                            if (hit != null) {
                                if (hit.node.id == selectedNodeId && hit.totalChildCount > 0 && hit.node.depth >= 1) {
                                    onToggleBranch(hit.node)
                                } else {
                                    onSelectNode(hit.node)
                                    if (hit.hiddenChildCount > 0) {
                                        onToggleBranch(hit.node)
                                    }
                                }
                            }
                        },
                        onDoubleTap = { tap ->
                            val hit = KnowledgeMapLayoutEngine.hitTest(layout, tap.x, tap.y, camera, density)
                            if (hit != null) {
                                onToggleBranch(hit.node)
                            } else {
                                zoomAroundCenter(1.35f)
                            }
                        },
                    )
                }
                .semantics {
                    contentDescription = "Interactive ${layoutMode.label} for ${map.title} showing ${layout.nodes.size} labeled nodes."
                }
        ) {
            val pxPerDp = camera.scale * density
            fun toScreen(xDp: Float, yDp: Float): Offset =
                Offset(xDp * pxPerDp + camera.panXpx, yDp * pxPerDp + camera.panYpx)

            // 1. Draw smooth cubic Bézier connections colored by branch
            for (pNode in layout.nodes) {
                val parent = pNode.node.parentId?.let { layout.byId[it] } ?: continue
                val start = toScreen(parent.xDp, parent.yDp)
                val end = toScreen(pNode.xDp, pNode.yDp)
                val bColor = branchColors[(pNode.branchIndex - 1).coerceAtLeast(0) % branchColors.size]
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    if (layoutMode == KnowledgeGraphLayoutMode.Tree) {
                        val midX = (start.x + end.x) / 2f
                        cubicTo(midX, start.y, midX, end.y, end.x, end.y)
                    } else {
                        val ctrlX = start.x + (end.x - start.x) * 0.55f
                        val ctrlY = start.y + (end.y - start.y) * 0.18f
                        quadraticTo(ctrlX, ctrlY, end.x, end.y)
                    }
                }
                val edgeWidth = (if (pNode.node.depth == 1) 2.6f else 1.8f) * pxPerDp.coerceIn(0.8f, 3.5f)
                drawPath(path, bColor.copy(alpha = if (isDark) 0.72f else 0.60f), style = Stroke(width = edgeWidth.coerceAtLeast(1.5f)))
            }

            // 2. Draw rounded labeled node pills with crisp TextMeasurer typography
            for (pNode in layout.nodes) {
                val topLeft = toScreen(pNode.leftDp, pNode.topDp)
                val wPx = pNode.widthDp * pxPerDp
                val hPx = pNode.heightDp * pxPerDp
                // Viewport culling for fast smooth panning on large maps
                if (topLeft.x + wPx < -40f || topLeft.x > size.width + 40f || topLeft.y + hPx < -40f || topLeft.y > size.height + 40f) {
                    continue
                }
                val isSelected = pNode.node.id == selectedNodeId
                val isRoot = pNode.node.depth == 0
                val isBranch = pNode.node.depth == 1
                val branchColor = if (isRoot) primary else branchColors[(pNode.branchIndex - 1).coerceAtLeast(0) % branchColors.size]

                val fillColor = when {
                    isRoot -> primary
                    isSelected -> branchColor.copy(alpha = if (isDark) 0.42f else 0.24f)
                    isBranch -> branchColor.copy(alpha = if (isDark) 0.26f else 0.14f)
                    else -> surfaceColor
                }
                val borderColor = if (isSelected || isRoot || isBranch) branchColor else branchColor.copy(alpha = 0.65f)
                val cornerPx = (if (isRoot) 16f else if (isBranch) 12f else 9f) * pxPerDp

                drawRoundRect(
                    color = fillColor,
                    topLeft = topLeft,
                    size = Size(wPx, hPx),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
                drawRoundRect(
                    color = borderColor,
                    topLeft = topLeft,
                    size = Size(wPx, hPx),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = ((if (isSelected) 3.0f else if (isRoot || isBranch) 2.0f else 1.2f) * pxPerDp).coerceIn(1.2f, 6f)),
                )

                // Render readable label text when pill is large enough to display cleanly
                if (hPx >= 14f && wPx >= 36f) {
                    val badge = if (pNode.hiddenChildCount > 0) " (+${pNode.hiddenChildCount})" else ""
                    val labelText = pNode.node.label + badge
                    val fontSp = (if (isRoot) 12.5f else if (isBranch) 11.2f else 10.2f) * camera.scale.coerceIn(0.68f, 1.45f)
                    val textColor = if (isRoot) onPrimary else onSurface
                    val padH = (8f * pxPerDp).roundToInt().coerceAtLeast(3)
                    val maxW = (wPx.roundToInt() - padH * 2).coerceAtLeast(16)
                    val maxH = (hPx.roundToInt() - 4).coerceAtLeast(12)
                    val measured = textMeasurer.measure(
                        text = labelText,
                        style = TextStyle(
                            color = textColor,
                            fontSize = fontSp.sp,
                            fontWeight = if (isRoot || isBranch || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                        ),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        constraints = Constraints(maxWidth = maxW, maxHeight = maxH),
                    )
                    val tx = topLeft.x + (wPx - measured.size.width) / 2f
                    val ty = topLeft.y + (hPx - measured.size.height) / 2f
                    drawText(measured, topLeft = Offset(tx, ty))
                }
            }
        }

        // Top-left status chip
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
            Text(
                "${layout.nodes.size}/${map.nodeCount} nodes · ${(camera.scale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        // Floating Canvas Controls (Zoom +, Zoom -, Fit, Reset, Full-Screen)
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 3.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
        ) {
            Row(modifier = Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { zoomAroundCenter(0.8f) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("−") }
                TextButton(onClick = { zoomAroundCenter(1.25f) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("+") }
                TextButton(onClick = ::fitToScreen, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Fit") }
                TextButton(onClick = onToggleFullScreen, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(if (isFullScreen) "Exit Full" else "Full")
                }
            }
        }
    }
}
