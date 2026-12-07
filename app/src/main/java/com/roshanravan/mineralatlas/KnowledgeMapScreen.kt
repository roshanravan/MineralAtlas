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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * Interactive Knowledge Map Explorer UI (v0.7.4).
 * Renders Farshid Roshanravan's 12 structured Mermaid mind maps & timelines (748 nodes)
 * as interactive zoomable/pannable graphs AND collapsible tree outlines with canonical
 * deep-links into MineralAtlas tools (never static screenshots).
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
    var viewMode by rememberSaveable { mutableStateOf("tree") } // "tree" or "graph"
    var catalogQuery by rememberSaveable { mutableStateOf("") }
    var mapSearchQuery by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var bookmarkedIds by remember { mutableStateOf(KnowledgeMapStore.loadBookmarkedNodeIds(context)) }
    var collapsedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedNodeId by rememberSaveable { mutableStateOf<String?>(null) }

    // Support direct deep-links from Universal Tool Finder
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
            if (tail.isNotEmpty()) mapSearchQuery = tail
        } else {
            catalogQuery = raw
        }
    }

    val activeMap = selectedMapId?.let { dataset.mapsById[it] }

    if (activeMap == null) {
        // ── Catalog of All 12 Original Mind Maps & Timelines ────────────────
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
                    "${dataset.maps.size} structured maps & timelines (${dataset.maps.sumOf { it.nodeCount }} searchable nodes) authored by ${dataset.author}. Tap any map for interactive Graph & Outline exploration.",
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
                        // Collapse deep nodes (> level 1) initially on very large maps for crisp navigation
                        collapsedIds = if (map.nodeCount > 60) {
                            map.nodes.filter { it.depth >= 1 && map.childrenByParent[it.id]?.isNotEmpty() == true }.map { it.id }.toSet()
                        } else emptySet()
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
        // ── Active Interactive Map Viewer (Graph + Collapsible Tree) ────────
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
            // Map Header Controls
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selectedMapId = null; mapSearchQuery = "" }) { Text("← All Maps") }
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
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = viewMode == "tree", onClick = { viewMode = "tree" }, label = { Text("Tree & Outline") })
                        FilterChip(selected = viewMode == "graph", onClick = { viewMode = "graph" }, label = { Text("Visual Graph") })
                        AssistChip(onClick = { collapsedIds = emptySet() }, label = { Text("Expand All") })
                        AssistChip(
                            onClick = {
                                collapsedIds = activeMap.nodes.filter { it.depth >= 1 && activeMap.childrenByParent[it.id]?.isNotEmpty() == true }.map { it.id }.toSet()
                            },
                            label = { Text("Collapse Deep") },
                        )
                    }
                }
            }

            if (viewMode == "graph") {
                InteractiveGraphCanvas(
                    map = activeMap,
                    visibleNodes = visibleNodes,
                    selectedNodeId = selectedNode?.id,
                    onSelectAndToggle = { node ->
                        selectedNodeId = node.id
                        if (activeMap.childrenByParent[node.id]?.isNotEmpty() == true && node.depth >= 1) {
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
                    item {
                        OutlinedTextField(
                            value = mapSearchQuery,
                            onValueChange = { mapSearchQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Filter topics inside this map...") },
                        )
                    }
                    items(visibleNodes, key = { it.id }) { node ->
                        val hasChildren = activeMap.childrenByParent[node.id]?.isNotEmpty() == true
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

            // Selected Node Detail Bar (Breadcrumb + Related + Direct MineralAtlas Link)
            if (selectedNode != null) {
                val path = remember(activeMap.id, selectedNode.id) {
                    KnowledgeMapEngine.breadcrumbPath(activeMap, selectedNode.id).joinToString(" › ") { it.label }
                }
                val related = remember(activeMap.id, selectedNode.id) {
                    KnowledgeMapEngine.relatedNodes(activeMap, selectedNode.id).take(4)
                }
                Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(selectedNode.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (selectedNode.linkType != null && selectedNode.linkId != null) {
                                Button(onClick = { onOpenCanonicalLink(selectedNode.linkType, selectedNode.linkId) }) {
                                    Text("Open in ${selectedNode.linkType}")
                                }
                            }
                        }
                        if (related.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                related.forEach { rel ->
                                    AssistChip(onClick = { selectedNodeId = rel.id }, label = { Text(rel.label, maxLines = 1, overflow = TextOverflow.Ellipsis) })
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
private fun InteractiveGraphCanvas(
    map: KnowledgeMap,
    visibleNodes: List<KnowledgeNode>,
    selectedNodeId: String?,
    onSelectAndToggle: (KnowledgeNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember(map.id) { mutableFloatStateOf(1f) }
    var pan by remember(map.id) { mutableStateOf(Offset(24f, 24f)) }

    // Deterministic layered layout coordinates (depth -> X column, pre-order row -> Y)
    val positions = remember(visibleNodes) {
        val mapPos = mutableMapOf<String, Offset>()
        val capped = visibleNodes.take(90)
        capped.forEachIndexed { idx, node ->
            val x = 60f + node.depth * 195f
            val y = 48f + idx * 46f
            mapPos[node.id] = Offset(x, y)
        }
        mapPos
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(modifier = modifier.background(bg).clipToBounds()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(map.id) {
                    detectTransformGestures { _, drag, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.45f, 2.8f)
                        pan += drag
                    }
                }
                .pointerInput(positions, scale, pan) {
                    detectTapGestures { tap ->
                        val world = Offset((tap.x - pan.x) / scale, (tap.y - pan.y) / scale)
                        val hit = visibleNodes.take(90).minByOrNull { node ->
                            val pos = positions[node.id] ?: return@minByOrNull Float.MAX_VALUE
                            hypot(world.x - pos.x, world.y - pos.y)
                        }
                        if (hit != null) {
                            val pos = positions[hit.id]
                            if (pos != null && hypot(world.x - pos.x, world.y - pos.y) <= 44f) {
                                onSelectAndToggle(hit)
                            }
                        }
                    }
                },
        ) {
            // Draw curved edges first
            for (node in visibleNodes.take(90)) {
                val pPos = node.parentId?.let { positions[it] } ?: continue
                val cPos = positions[node.id] ?: continue
                val start = Offset(pPos.x * scale + pan.x, pPos.y * scale + pan.y)
                val end = Offset(cPos.x * scale + pan.x, cPos.y * scale + pan.y)
                drawLine(
                    color = outline,
                    start = start,
                    end = end,
                    strokeWidth = (1.6f * scale).coerceAtLeast(1f),
                )
            }
            // Draw nodes
            for (node in visibleNodes.take(90)) {
                val pos = positions[node.id] ?: continue
                val center = Offset(pos.x * scale + pan.x, pos.y * scale + pan.y)
                val isSelected = node.id == selectedNodeId
                val nodeColor = when {
                    isSelected -> primary
                    node.depth == 0 -> primary
                    node.linkType != null -> tertiary
                    else -> secondary
                }
                val r = (if (node.depth == 0) 15f else if (node.depth == 1) 11f else 8f) * scale
                drawRoundRect(
                    color = nodeColor.copy(alpha = if (isSelected) 0.95f else 0.72f),
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(r, r),
                )
                if (isSelected) {
                    drawCircle(color = primary, radius = r + 4f * scale, center = center, style = Stroke(2f * scale))
                }
            }
        }
        Text(
            "Pinch to zoom · Drag to pan · Tap any node to inspect/expand (${visibleNodes.size} visible)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        )
    }
}
