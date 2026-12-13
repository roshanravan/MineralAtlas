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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.min

private enum class DesignAtlasTab(val label: String) {
    Browse("Atlas (208)"),
    CompareSettings("Compare Settings"),
    Anatomy("Interactive Anatomy"),
    OwnerDeck("Vintage & Estate"),
    DescriptionBuilder("Description Builder"),
}

private fun designRefs(dataset: JewelryDesignAtlasDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original educational presentation by Farshid Roshanravan" else "Verified jewelry design, setting & manufacturing reference",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JewelryDesignAtlasScreen(
    initialQuery: String = "",
    onOpenCalculator: (String) -> Unit = {},
    onOpenHistoryPeriod: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { JewelryDesignAtlasStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(DesignAtlasTab.Browse) }
    var search by rememberSaveable { mutableStateOf("") }
    var selectedSection by rememberSaveable { mutableStateOf("All") }

    // Compare Settings state
    val settingsList = remember(dataset) { dataset.entries.filter { it.section == "Settings" } }
    var leftSettingId by rememberSaveable { mutableStateOf("set_full_bezel") }
    var rightSettingId by rememberSaveable { mutableStateOf("set_prong") }

    // Description Builder saved records
    var savedDescriptions by remember { mutableStateOf(JewelryDesignAtlasStore.loadSavedDescriptions(context)) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim().lowercase()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:description") || listOf("description builder", "jewelry description", "generate a professional jewelry description").any { q.contains(it) } -> {
                activeTab = DesignAtlasTab.DescriptionBuilder
            }
            q.startsWith("subtool:anatomy") || listOf("anatomy", "parts of a ring", "gallery rail", "ring anatomy").any { q.contains(it) } -> {
                activeTab = DesignAtlasTab.Anatomy
            }
            q.startsWith("subtool:compare_settings") || (q.contains("bezel") && q.contains("prong")) -> {
                activeTab = DesignAtlasTab.CompareSettings
            }
            q.startsWith("subtool:presentation") || listOf("2011 presentation", "vintage deck", "vintage & estate", "periods of vintage", "estate jewelry presentation").any { q.contains(it) } -> {
                activeTab = DesignAtlasTab.OwnerDeck
            }
            else -> {
                activeTab = DesignAtlasTab.Browse
                selectedSection = when {
                    q.startsWith("section:enameling") || listOf("plique", "cloisonn", "champlev", "basse-taille", "grisaille", "enamel").any { q.contains(it) } -> "Enameling"
                    q.startsWith("section:finishes") || listOf("florentine", "hammered", "satin", "brushed", "sandblasted", "finish").any { q.contains(it) } -> "Finishes"
                    q.startsWith("section:chains") || listOf("byzantine", "cuban", "figaro", "herringbone", "spiga", "franco", "chain").any { q.contains(it) } -> "Chains"
                    q.startsWith("section:clasps") || listOf("clasp", "trombone", "c-clasp", "lobster", "omega back", "leverback", "brooch clasp").any { q.contains(it) } -> "Clasps & Findings"
                    q.startsWith("section:settings") || listOf("bezel", "prong", "pave", "pavé", "channel", "tension", "invisible", "collet", "gypsy").any { q.contains(it) } -> "Settings"
                    q.startsWith("section:plating") || listOf("vermeil", "gold-filled", "pvd", "dlc", "sheffield", "rhodium", "depletion").any { q.contains(it) } -> "Plating & Coatings"
                    q.startsWith("section:techniques") || listOf("filigree", "granulation", "mokume", "niello", "repousse", "kundan", "electroform").any { q.contains(it) } -> "Techniques"
                    q.startsWith("section:styles") || listOf("necklace style", "riviere", "lavalier", "sautoir", "solitaire", "toi et moi", "girandole").any { q.contains(it) } -> "Styles"
                    else -> "All"
                }
                if (!q.startsWith("section:") && !q.startsWith("subtool:")) {
                    // Preserve clean search term for specific item queries
                    val specific = listOf("florentine", "byzantine", "plique", "trombone", "c-clasp", "lavalier", "riviere", "vermeil", "mokume", "filigree", "granulation", "niello", "kundan", "pave", "bezel", "prong", "channel").firstOrNull { q.contains(it) }
                    if (specific != null) search = specific
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 10.dp) {
            DesignAtlasTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            DesignAtlasTab.Browse -> BrowseAtlasTab(
                dataset = dataset,
                search = search,
                onSearchChange = { search = it },
                selectedSection = selectedSection,
                onSectionChange = { selectedSection = it },
                onOpenCalculator = onOpenCalculator,
                onOpenHistoryPeriod = onOpenHistoryPeriod,
                onOpenDictionary = onOpenDictionary,
            )

            DesignAtlasTab.CompareSettings -> CompareSettingsTab(
                settings = settingsList,
                leftId = leftSettingId,
                onLeftChange = { leftSettingId = it },
                rightId = rightSettingId,
                onRightChange = { rightSettingId = it },
            )

            DesignAtlasTab.Anatomy -> InteractiveAnatomyTab(
                diagrams = dataset.anatomyDiagrams,
                onOpenDictionary = onOpenDictionary,
            )

            DesignAtlasTab.OwnerDeck -> OwnerPresentationTab(
                deck = dataset.ownerPresentation,
                onOpenHistoryPeriod = onOpenHistoryPeriod,
            )

            DesignAtlasTab.DescriptionBuilder -> DescriptionBuilderTab(
                savedRecords = savedDescriptions,
                onSave = { rec -> savedDescriptions = JewelryDesignAtlasStore.saveDescription(context, rec) },
                onDelete = { id -> savedDescriptions = JewelryDesignAtlasStore.deleteDescription(context, id) },
            )
        }
    }
}

@Composable
private fun BrowseAtlasTab(
    dataset: JewelryDesignAtlasDataset,
    search: String,
    onSearchChange: (String) -> Unit,
    selectedSection: String,
    onSectionChange: (String) -> Unit,
    onOpenCalculator: (String) -> Unit,
    onOpenHistoryPeriod: (String) -> Unit,
    onOpenDictionary: (String) -> Unit,
) {
    val filtered = remember(dataset, search, selectedSection) {
        JewelryDesignAtlasEngine.filterEntries(dataset, search, selectedSection)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Jewelry Design, Styles, Settings & Manufacturing Atlas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${dataset.entries.size} illustrated profiles across Styles, Settings, Finishes, Plating, Chains, Clasps, Manufacturing & Enameling.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    ContextualSourceInfoIcon(designRefs(dataset))
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = onSearchChange,
                label = { Text("Search styles, settings, Florentine, Byzantine, plique-à-jour, C-clasp...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JewelryDesignAtlasEngine.ATLAS_SECTIONS.forEach { sec ->
                    FilterChip(selected = selectedSection == sec, onClick = { onSectionChange(sec) }, label = { Text(sec) })
                }
            }
            Text("Showing ${filtered.size} of ${dataset.entries.size} entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        items(filtered, key = { it.id }) { e ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(e.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${e.section} · ${e.subCategory}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (e.altNames.isNotBlank()) {
                        Text("Also known as: ${e.altNames}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (e.diagramKey != "generic") {
                        MiniTechnicalGlyph(e.diagramKey)
                    }
                    Text(e.definition, style = MaterialTheme.typography.bodySmall)
                    Text("Characteristics: ${e.characteristics}", style = MaterialTheme.typography.bodySmall)
                    Text("Construction: ${e.construction}", style = MaterialTheme.typography.bodySmall)
                    if (e.historicalAssociations.isNotBlank()) {
                        Text("History: ${e.historicalAssociations}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Inspection & Repair: ${e.inspectionRepair}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ResponsiveActionRow(horizontalSpacing = 6.dp) {
                        if (e.relatedCalcId.isNotBlank()) {
                            TextButton(onClick = { onOpenCalculator("calc:${e.relatedCalcId}") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                NoWrapLabel("Open Calculator")
                            }
                        }
                        if (e.relatedPeriod.isNotBlank()) {
                            TextButton(onClick = { onOpenHistoryPeriod(e.relatedPeriod) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                NoWrapLabel("Period: ${e.relatedPeriod}")
                            }
                        }
                        TextButton(onClick = { onOpenDictionary(e.name.split(" ", "/").first()) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("Dictionary")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTechnicalGlyph(diagramKey: String) {
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(64.dp).background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.small)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val sw = Stroke(1.8.dp.toPx())
        when (diagramKey) {
            "setting_prong" -> {
                val p = Path().apply {
                    moveTo(cx - 24f, cy - 12f); lineTo(cx + 24f, cy - 12f); lineTo(cx + 34f, cy); lineTo(cx, cy + 22f); lineTo(cx - 34f, cy); close()
                }
                drawPath(p, accent.copy(alpha = 0.25f)); drawPath(p, accent, style = sw)
                drawLine(primary, Offset(cx - 38f, cy - 16f), Offset(cx - 34f, cy + 22f), 3.dp.toPx())
                drawLine(primary, Offset(cx + 38f, cy - 16f), Offset(cx + 34f, cy + 22f), 3.dp.toPx())
            }
            "setting_bezel" -> {
                val p = Path().apply {
                    moveTo(cx - 26f, cy - 10f); lineTo(cx + 26f, cy - 10f); lineTo(cx + 34f, cy + 2f); lineTo(cx, cy + 20f); lineTo(cx - 34f, cy + 2f); close()
                }
                drawPath(p, accent.copy(alpha = 0.25f)); drawPath(p, accent, style = sw)
                drawRect(primary.copy(alpha = 0.2f), Offset(cx - 42f, cy - 12f), Size(8f, 34f))
                drawRect(primary.copy(alpha = 0.2f), Offset(cx + 34f, cy - 12f), Size(8f, 34f))
                drawLine(primary, Offset(cx - 42f, cy - 12f), Offset(cx - 24f, cy - 12f), 2.5.dp.toPx())
                drawLine(primary, Offset(cx + 24f, cy - 12f), Offset(cx + 42f, cy - 12f), 2.5.dp.toPx())
            }
            "setting_channel" -> {
                drawLine(primary, Offset(cx - 80f, cy - 16f), Offset(cx + 80f, cy - 16f), 3.dp.toPx())
                drawLine(primary, Offset(cx - 80f, cy + 16f), Offset(cx + 80f, cy + 16f), 3.dp.toPx())
                for (i in -2..2) {
                    drawRect(accent.copy(alpha = 0.25f), Offset(cx + i * 28f - 12f, cy - 12f), Size(24f, 24f))
                    drawRect(accent, Offset(cx + i * 28f - 12f, cy - 12f), Size(24f, 24f), style = Stroke(1.3.dp.toPx()))
                }
            }
            "setting_pave" -> {
                for (i in -3..3) {
                    val sx = cx + i * 24f
                    drawCircle(accent.copy(alpha = 0.25f), 9f, Offset(sx, cy))
                    drawCircle(accent, 9f, Offset(sx, cy), style = Stroke(1.2.dp.toPx()))
                    drawCircle(primary, 2.5f, Offset(sx + 12f, cy - 8f))
                    drawCircle(primary, 2.5f, Offset(sx + 12f, cy + 8f))
                }
            }
            "chain_cable", "chain_curb", "chain_rope", "chain_byzantine", "chain_box" -> {
                for (i in -3..3) {
                    val x = cx + i * 24f
                    if (diagramKey == "chain_box") {
                        drawRect(primary, Offset(x - 10f, cy - 10f), Size(20f, 20f), style = sw)
                    } else {
                        drawOval(primary, Offset(x - 14f, cy - 9f), Size(28f, 18f), style = sw)
                        if (diagramKey == "chain_byzantine") {
                            drawOval(accent, Offset(x - 8f, cy - 13f), Size(16f, 26f), style = Stroke(1.2.dp.toPx()))
                        }
                    }
                }
            }
            else -> drawLine(outline, Offset(cx - 40f, cy), Offset(cx + 40f, cy), 1.5.dp.toPx())
        }
    }
}

@Composable
private fun CompareSettingsTab(
    settings: List<JewelryAtlasEntry>,
    leftId: String,
    onLeftChange: (String) -> Unit,
    rightId: String,
    onRightChange: (String) -> Unit,
) {
    val left = settings.firstOrNull { it.id == leftId } ?: settings.first()
    val right = settings.firstOrNull { it.id == rightId } ?: settings.last()
    val rows = remember(left, right) { JewelryDesignAtlasEngine.compareSettings(left, right) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Side-by-Side Setting Comparison", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Setting A: ${left.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.forEach { s ->
                            FilterChip(selected = s.id == left.id, onClick = { onLeftChange(s.id) }, label = { Text(s.name.removeSuffix(" Setting")) })
                        }
                    }
                    Text("Setting B: ${right.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.forEach { s ->
                            FilterChip(selected = s.id == right.id, onClick = { onRightChange(s.id) }, label = { Text(s.name.removeSuffix(" Setting")) })
                        }
                    }
                }
            }
        }
        items(rows) { (dim, lVal, rVal) ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(dim, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(left.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(lVal, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(right.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            Text(rVal, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveAnatomyTab(
    diagrams: List<AnatomyDiagram>,
    onOpenDictionary: (String) -> Unit,
) {
    var selectedDiagramId by rememberSaveable { mutableStateOf(diagrams.firstOrNull()?.id ?: "") }
    val diagram = diagrams.firstOrNull { it.id == selectedDiagramId } ?: return
    var selectedHotspotId by rememberSaveable(diagram.id) { mutableStateOf(diagram.hotspots.firstOrNull()?.id ?: "") }
    var zoom by remember(diagram.id) { mutableFloatStateOf(1f) }
    var pan by remember(diagram.id) { mutableStateOf(Offset.Zero) }
    val activeHotspot = diagram.hotspots.firstOrNull { it.id == selectedHotspotId } ?: diagram.hotspots.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Interactive Jewelry Anatomy (${diagrams.size} Technical Diagrams)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Tap any numbered hotspot on the diagram or chip below to inspect component function, construction & Dictionary definition. Pinch to zoom & drag to pan.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                diagrams.forEach { d ->
                    FilterChip(selected = d.id == diagram.id, onClick = { selectedDiagramId = d.id }, label = { Text("${d.category} (${d.viewType.split(" ").first()})") })
                }
            }
        }
        item {
            val ink = MaterialTheme.colorScheme.onSurface
            val accent = MaterialTheme.colorScheme.primary
            val highlight = MaterialTheme.colorScheme.tertiary
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(diagram.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(diagram.description, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Reset View") }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clipToBounds()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
                            .pointerInput(diagram.id) {
                                detectTransformGestures { _, panChange, zoomChange, _ ->
                                    zoom = (zoom * zoomChange).coerceIn(1f, 3.5f)
                                    pan = if (zoom <= 1.01f) Offset.Zero else Offset(
                                        (pan.x + panChange.x).coerceIn(-220f, 220f),
                                        (pan.y + panChange.y).coerceIn(-180f, 180f),
                                    )
                                }
                            }
                            .pointerInput(diagram.id) {
                                detectTapGestures { tap ->
                                    val nx = tap.x / size.width.toFloat()
                                    val ny = tap.y / size.height.toFloat()
                                    val nearest = diagram.hotspots.minByOrNull { hypot(it.x - nx, it.y - ny) }
                                    if (nearest != null) selectedHotspotId = nearest.id
                                }
                            }
                    ) {
                        Canvas(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer(scaleX = zoom, scaleY = zoom, translationX = pan.x, translationY = pan.y)
                                .semantics { contentDescription = "Interactive anatomy diagram: ${diagram.title}" }
                        ) {
                            drawAnatomyBlueprint(diagram.id, ink, accent)
                            diagram.hotspots.forEach { hs ->
                                val pt = Offset(hs.x * size.width, hs.y * size.height)
                                val isSel = hs.id == activeHotspot?.id
                                drawCircle(if (isSel) highlight else accent, radius = if (isSel) 11.dp.toPx() else 7.dp.toPx(), center = pt)
                                drawCircle(Color.White, radius = if (isSel) 4.dp.toPx() else 2.5.dp.toPx(), center = pt)
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        diagram.hotspots.forEachIndexed { idx, hs ->
                            FilterChip(
                                selected = hs.id == activeHotspot?.id,
                                onClick = { selectedHotspotId = hs.id },
                                label = { Text("${idx + 1}. ${hs.label}") },
                            )
                        }
                    }
                }
            }
        }
        if (activeHotspot != null) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(activeHotspot.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Function: ${activeHotspot.function}", style = MaterialTheme.typography.bodySmall)
                        Text("Construction: ${activeHotspot.construction}", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onOpenDictionary(activeHotspot.term) }) {
                            Text("Look up '${activeHotspot.term}' in Gem & Mineral Dictionary")
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAnatomyBlueprint(id: String, ink: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = min(size.width, size.height) * 0.36f
    val sw = Stroke(2.2.dp.toPx())
    val thin = Stroke(1.2.dp.toPx())
    when (id) {
        "anat_ring_front", "anat_ring_side" -> {
            drawCircle(ink, u * 0.92f, Offset(cx, cy + u * 0.32f), style = sw)
            drawCircle(ink.copy(alpha = 0.55f), u * 0.72f, Offset(cx, cy + u * 0.32f), style = thin)
            val gem = Path().apply {
                moveTo(cx - u * 0.36f, cy - u * 0.78f); lineTo(cx + u * 0.36f, cy - u * 0.78f)
                lineTo(cx + u * 0.50f, cy - u * 0.54f); lineTo(cx, cy - u * 0.16f)
                lineTo(cx - u * 0.50f, cy - u * 0.54f); close()
            }
            drawPath(gem, accent.copy(alpha = 0.18f)); drawPath(gem, accent, style = sw)
        }
        "anat_setting_xsec" -> {
            // Left: Prong cross-section; Right: Bezel cross-section
            val lx = size.width * 0.30f; val rx = size.width * 0.72f
            drawRect(ink, Offset(lx - 45f, cy - 38f), Size(10f, 80f), style = thin)
            drawRect(ink, Offset(lx + 35f, cy - 38f), Size(10f, 80f), style = thin)
            drawLine(accent, Offset(lx - 35f, cy - 22f), Offset(lx + 35f, cy - 22f), 2.dp.toPx())
            drawLine(accent, Offset(lx - 35f, cy - 22f), Offset(lx, cy + 28f), 2.dp.toPx())
            drawLine(accent, Offset(lx + 35f, cy - 22f), Offset(lx, cy + 28f), 2.dp.toPx())
            drawRect(ink, Offset(rx - 48f, cy - 32f), Size(12f, 82f), style = sw)
            drawRect(ink, Offset(rx + 36f, cy - 32f), Size(12f, 82f), style = sw)
            drawLine(accent, Offset(rx - 36f, cy - 18f), Offset(rx + 36f, cy - 18f), 2.dp.toPx())
            drawLine(accent, Offset(rx - 36f, cy - 18f), Offset(rx, cy + 26f), 2.dp.toPx())
            drawLine(accent, Offset(rx + 36f, cy - 18f), Offset(rx, cy + 26f), 2.dp.toPx())
        }
        "anat_bangle" -> {
            drawOval(ink, Offset(cx - u * 1.15f, cy - u * 0.85f), Size(u * 2.3f, u * 1.7f), style = sw)
            drawOval(ink.copy(alpha = 0.5f), Offset(cx - u * 0.96f, cy - u * 0.66f), Size(u * 1.92f, u * 1.32f), style = thin)
        }
        "anat_chain_link" -> {
            for (i in -2..2) {
                drawOval(ink, Offset(cx + i * 44f - 28f, cy - 18f), Size(56f, 36f), style = sw)
            }
        }
        "anat_necklace" -> {
            drawOval(ink, Offset(cx - u * 0.9f, cy - u * 1.05f), Size(u * 1.8f, u * 1.65f), style = sw)
            drawCircle(accent.copy(alpha = 0.2f), u * 0.34f, Offset(cx, cy + u * 0.78f))
            drawCircle(accent, u * 0.34f, Offset(cx, cy + u * 0.78f), style = sw)
        }
        "anat_brooch" -> {
            drawRoundRect(ink, Offset(cx - u * 1.25f, cy - u * 0.65f), Size(u * 2.5f, u * 1.3f), CornerRadius(24f, 24f), style = sw)
            drawLine(accent, Offset(cx - u * 0.95f, cy), Offset(cx + u * 0.95f, cy), 2.5.dp.toPx())
        }
        else -> {
            drawRoundRect(ink, Offset(cx - u * 1.1f, cy - u * 0.75f), Size(u * 2.2f, u * 1.5f), CornerRadius(18f, 18f), style = sw)
            drawLine(accent, Offset(cx - u * 0.8f, cy), Offset(cx + u * 0.8f, cy), 1.8.dp.toPx())
        }
    }
}

@Composable
private fun OwnerPresentationTab(
    deck: OwnerPresentationDeck,
    onOpenHistoryPeriod: (String) -> Unit,
) {
    var sectionQuery by rememberSaveable { mutableStateOf("") }
    val filteredSections = remember(deck, sectionQuery) {
        val q = sectionQuery.trim().lowercase()
        deck.slides.filter { s ->
            s.paragraphs.isNotEmpty() && (
                q.isBlank() ||
                    s.heading.lowercase().contains(q) ||
                    s.dateRange.lowercase().contains(q) ||
                    s.paragraphs.any { it.lowercase().contains(q) }
                )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(deck.title.ifBlank { "Periods of Vintage & Estate Jewelry" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Authored by ${deck.author} · ${deck.createdDate} · ${deck.slides.size} Historical Sections", style = MaterialTheme.typography.labelMedium)
                    if (deck.embeddedMediaNote.isNotBlank()) {
                        Text(deck.embeddedMediaNote, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = sectionQuery,
                onValueChange = { sectionQuery = it },
                label = { Text("Search periods (Georgian, Victorian, Art Nouveau, Edwardian, Art Deco, Retro...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(filteredSections, key = { it.slideNumber }) { section ->
            val periodTarget = section.historyPeriodTarget.ifBlank {
                val joined = "${section.heading}\n${section.paragraphs.joinToString("\n")}"
                listOf("Georgian", "Early Victorian", "Mid-Victorian", "Late Victorian", "Arts and Crafts", "Art Nouveau", "Edwardian", "Art Deco", "Retro")
                    .firstOrNull { joined.contains(it, ignoreCase = true) }
                    .orEmpty()
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(section.heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            if (section.dateRange.isNotBlank()) {
                                Text(section.dateRange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (periodTarget.isNotBlank()) {
                            TextButton(onClick = { onOpenHistoryPeriod(periodTarget) }) { Text("History Atlas") }
                        }
                    }
                    section.paragraphs.forEach { p ->
                        Text(p, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DescriptionBuilderTab(
    savedRecords: List<JewelryDescriptionRecord>,
    onSave: (JewelryDescriptionRecord) -> Unit,
    onDelete: (String) -> Unit,
) {
    var recId by rememberSaveable { mutableStateOf("desc_${System.currentTimeMillis()}") }
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Ring") }
    var styleModel by rememberSaveable { mutableStateOf("Solitaire Ring") }
    var metalFineness by rememberSaveable { mutableStateOf("18K Yellow Gold (750)") }
    var metalVerification by rememberSaveable { mutableStateOf("Stamped only (not independently assayed)") }
    var observedStamps by rememberSaveable { mutableStateOf("750") }
    var gemSpecies by rememberSaveable { mutableStateOf("Undetermined / Not examined") }
    var gemOriginStatus by rememberSaveable { mutableStateOf("Undetermined / Not lab-verified") }
    var gemShapeCut by rememberSaveable { mutableStateOf("Round Brilliant") }
    var measurements by rememberSaveable { mutableStateOf("Not measured") }
    var stoneQuantities by rememberSaveable { mutableStateOf("1 center") }
    var weightBasis by rememberSaveable { mutableStateOf("Estimated (mounted)") }
    var totalGemWeight by rememberSaveable { mutableStateOf("Not examined") }
    var settings by rememberSaveable { mutableStateOf("4-Prong / Claw Setting") }
    var surfaceFinishes by rememberSaveable { mutableStateOf("High Polish") }
    var platingCoatings by rememberSaveable { mutableStateOf("None observed / Unknown") }
    var construction by rememberSaveable { mutableStateOf("Cast / Undetermined") }
    var decorativeTech by rememberSaveable { mutableStateOf("None observed") }
    var claspsFindings by rememberSaveable { mutableStateOf("Not applicable") }
    var grossWeight by rememberSaveable { mutableStateOf("Not weighed") }
    var netMetalWeight by rememberSaveable { mutableStateOf("Not calculated") }
    var observedSignatures by rememberSaveable { mutableStateOf("None observed") }
    var condition by rememberSaveable { mutableStateOf("Good (normal light wear)") }
    var damage by rememberSaveable { mutableStateOf("None observed at 10×") }
    var repairs by rememberSaveable { mutableStateOf("None observed / Unknown") }
    var historicalAssoc by rememberSaveable { mutableStateOf("Undetermined / Contemporary style") }
    var provenance by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var descStyle by rememberSaveable { mutableStateOf(JewelryDescriptionStyle.Inventory) }
    var banner by remember { mutableStateOf<String?>(null) }

    val currentRecord = JewelryDescriptionRecord(
        id = recId, title = title, category = category, styleModel = styleModel,
        metalFineness = metalFineness, metalVerification = metalVerification, observedPurityStamps = observedStamps,
        gemSpeciesVariety = gemSpecies, gemOriginStatus = gemOriginStatus, gemShapeCut = gemShapeCut,
        measurements = measurements, stoneQuantities = stoneQuantities, weightBasis = weightBasis,
        totalGemWeightCt = totalGemWeight, settings = settings, surfaceFinishes = surfaceFinishes,
        platingCoatings = platingCoatings, constructionMethod = construction, decorativeTechniques = decorativeTech,
        claspsFindings = claspsFindings, grossWeightG = grossWeight, estimatedNetMetalWeightG = netMetalWeight,
        observedSignatures = observedSignatures, condition = condition, damage = damage,
        repairsAlterations = repairs, historicalAssociation = historicalAssoc, userSuppliedProvenance = provenance,
        additionalNotes = notes,
    )
    val (generatedText, cautions) = remember(currentRecord, descStyle) {
        JewelryDesignAtlasEngine.buildProfessionalDescription(currentRecord, descStyle)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Professional Jewelry Description Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Separates Observed, Measured, Estimated, Reported & Independently Verified details. Never auto-asserts authenticity, origin, age, or treatment status.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (banner != null) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text(banner!!, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JewelryDescriptionStyle.entries.forEach { st ->
                            FilterChip(selected = descStyle == st, onClick = { descStyle = st }, label = { Text(st.label) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Item Title / Lot #") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Ring", "Earrings", "Necklace", "Bracelet", "Brooch", "Pendant").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(styleModel, { styleModel = it }, label = { Text("Style & Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(metalFineness, { metalFineness = it }, label = { Text("Metal & Fineness") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Stamped only (not independently assayed)", "XRF surface-tested", "Fire-assayed / Lab verified", "Reported / Unverified", "Unknown / Not examined").forEach { mv ->
                            FilterChip(selected = metalVerification == mv, onClick = { metalVerification = mv }, label = { Text(mv.split(" (").first()) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(observedStamps, { observedStamps = it }, label = { Text("Observed Stamps") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(observedSignatures, { observedSignatures = it }, label = { Text("Observed Signatures") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(gemSpecies, { gemSpecies = it }, label = { Text("Gemstone Species / Variety") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Undetermined / Not lab-verified", "Natural (Lab-Verified)", "Synthetic (Lab-Verified)", "Reported Natural (Unverified)").forEach { gos ->
                            FilterChip(selected = gemOriginStatus == gos, onClick = { gemOriginStatus = gos }, label = { Text(gos) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(gemShapeCut, { gemShapeCut = it }, label = { Text("Shape & Cut") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(stoneQuantities, { stoneQuantities = it }, label = { Text("Quantities") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(measurements, { measurements = it }, label = { Text("Measurements (mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(totalGemWeight, { totalGemWeight = it }, label = { Text("Gem Weight (ct)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Measured (loose)", "Estimated (mounted)", "Reported", "Unknown").forEach { wb ->
                            FilterChip(selected = weightBasis == wb, onClick = { weightBasis = wb }, label = { Text(wb) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(settings, { settings = it }, label = { Text("Settings") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(surfaceFinishes, { surfaceFinishes = it }, label = { Text("Surface Finishes") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(platingCoatings, { platingCoatings = it }, label = { Text("Plating / Coatings") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(construction, { construction = it }, label = { Text("Construction") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(decorativeTech, { decorativeTech = it }, label = { Text("Decorative Techniques") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(claspsFindings, { claspsFindings = it }, label = { Text("Clasps & Findings") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(grossWeight, { grossWeight = it }, label = { Text("Gross Wt (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(netMetalWeight, { netMetalWeight = it }, label = { Text("Est. Net Metal (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(condition, { condition = it }, label = { Text("Condition") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(damage, { damage = it }, label = { Text("Damage") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(repairs, { repairs = it }, label = { Text("Repairs & Alterations") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(historicalAssoc, { historicalAssoc = it }, label = { Text("Historical / Stylistic Association") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance, { provenance = it }, label = { Text("User-Supplied Provenance (Reported Only)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Additional Examiner Notes") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Generated Editable Description", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    cautions.forEach { c ->
                        Text("⚠ $c", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    HorizontalDivider()
                    Text(generatedText, style = MaterialTheme.typography.bodySmall)
                    ResponsiveActionRow {
                        Button(
                            onClick = {
                                val toSave = currentRecord.copy(title = title.ifBlank { "$styleModel ($metalFineness)" })
                                onSave(toSave)
                                banner = "Saved '${toSave.title}' offline."
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Save Description") }
                        CopyValue(value = generatedText, label = "Copy Description")
                        OutlinedButton(
                            onClick = { recId = "desc_${System.currentTimeMillis()}"; title = ""; banner = "Started new draft." },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("New") }
                    }
                }
            }
        }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Offline Descriptions (${savedRecords.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (savedRecords.isEmpty()) {
                        Text("No saved descriptions yet. Save structured descriptions here or use the Examination Workbench for full multi-stone dossiers.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        savedRecords.forEach { r ->
                            AdaptiveStatusActionBlock(
                                statusText = r.title,
                                supportingText = "${r.category} · ${r.metalFineness} · ${r.settings}",
                                statusStyle = MaterialTheme.typography.bodyMedium,
                            ) {
                                TextButton(
                                    onClick = {
                                        recId = r.id; title = r.title; category = r.category; styleModel = r.styleModel
                                        metalFineness = r.metalFineness; metalVerification = r.metalVerification; observedStamps = r.observedPurityStamps
                                        gemSpecies = r.gemSpeciesVariety; gemOriginStatus = r.gemOriginStatus; gemShapeCut = r.gemShapeCut
                                        measurements = r.measurements; stoneQuantities = r.stoneQuantities; weightBasis = r.weightBasis
                                        totalGemWeight = r.totalGemWeightCt; settings = r.settings; surfaceFinishes = r.surfaceFinishes
                                        platingCoatings = r.platingCoatings; construction = r.constructionMethod; decorativeTech = r.decorativeTechniques
                                        claspsFindings = r.claspsFindings; grossWeight = r.grossWeightG; netMetalWeight = r.estimatedNetMetalWeightG
                                        observedSignatures = r.observedSignatures; condition = r.condition; damage = r.damage
                                        repairs = r.repairsAlterations; historicalAssoc = r.historicalAssociation; provenance = r.userSuppliedProvenance; notes = r.additionalNotes
                                        banner = "Loaded '${r.title}'."
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Load") }
                                TextButton(onClick = { onDelete(r.id) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}
