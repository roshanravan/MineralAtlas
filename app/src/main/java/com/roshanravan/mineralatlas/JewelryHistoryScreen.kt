package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class JewelryHistoryTab(val label: String) {
    Timeline("Timeline"),
    Browse("Browse & Filter"),
    Compare("Compare"),
    CutsHouses("Cuts & Houses"),
}

private fun historyReferenceDetails(dataset: JewelryHistoryDataset, sourceIds: List<String>): List<SourceReferenceDetail> {
    val refs = sourceIds.mapNotNull { dataset.sourcesById[it] }
    val resolved = refs.ifEmpty { dataset.sources.take(1) }
    return resolved.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            licensingInfo = s.license,
            applicabilityNotes = if (s.tier == "owner_original") "Original educational framework by Farshid Roshanravan" else "Verified public-domain historical reference",
        )
    }
}

@Composable
internal fun JewelryHistoryScreen(
    initialQuery: String = "",
    onOpenCutLibrary: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { JewelryHistoryStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(JewelryHistoryTab.Timeline) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var taxonomyFilter by rememberSaveable { mutableStateOf(HistoryTaxonomy.All) }
    var mourningOnly by rememberSaveable { mutableStateOf(false) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var materialChip by rememberSaveable { mutableStateOf("") }
    var selectedPeriodId by rememberSaveable { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(JewelryHistoryStore.loadFavorites(context)) }

    var compareLeftId by rememberSaveable { mutableStateOf("georgian") }
    var compareRightId by rememberSaveable { mutableStateOf("early_romantic") }

    // Support direct deep-links from Universal Tool Finder
    LaunchedEffect(initialQuery) {
        val raw = initialQuery.trim()
        if (raw.isEmpty()) return@LaunchedEffect
        val parts = raw.split('|', limit = 2)
        val first = parts[0].trim()
        val tail = parts.getOrNull(1)?.trim().orEmpty()
        when (first.lowercase()) {
            "subtool:timeline" -> { activeTab = JewelryHistoryTab.Timeline; return@LaunchedEffect }
            "subtool:compare" -> { activeTab = JewelryHistoryTab.Compare; return@LaunchedEffect }
            "subtool:cuts", "subtool:houses" -> { activeTab = JewelryHistoryTab.CutsHouses; return@LaunchedEffect }
            "subtool:mourning" -> {
                activeTab = JewelryHistoryTab.Browse
                mourningOnly = true
                return@LaunchedEffect
            }
        }
        val q = tail.ifEmpty { raw }
        if (q.contains("cut evolution", true) || dataset.houses.any { it.name.contains(q, true) }) {
            activeTab = JewelryHistoryTab.CutsHouses
            searchQuery = q
            return@LaunchedEffect
        }
        val directPeriod = dataset.findPeriod(q)
        if (directPeriod != null) {
            selectedPeriodId = directPeriod.id
            activeTab = JewelryHistoryTab.Browse
        } else {
            searchQuery = q
            activeTab = JewelryHistoryTab.Browse
        }
    }

    val selectedPeriod = selectedPeriodId?.let { dataset.periodsById[it] }
    if (selectedPeriod != null) {
        PeriodDetailDialog(
            period = selectedPeriod,
            dataset = dataset,
            isFavorite = selectedPeriod.id in favorites,
            onToggleFavorite = { favorites = JewelryHistoryStore.toggleFavorite(context, selectedPeriod.id) },
            onCompareWith = {
                compareLeftId = selectedPeriod.id
                selectedPeriodId = null
                activeTab = JewelryHistoryTab.Compare
            },
            onOpenCutLibrary = { cut ->
                selectedPeriodId = null
                onOpenCutLibrary(cut)
            },
            onOpenDictionary = { term ->
                selectedPeriodId = null
                onOpenDictionary(term)
            },
            onDismiss = { selectedPeriodId = null },
        )
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            JewelryHistoryTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            JewelryHistoryTab.Timeline -> HistoryTimelineTab(
                dataset = dataset,
                favorites = favorites,
                onOpenPeriod = { selectedPeriodId = it.id },
                onToggleFavorite = { favorites = JewelryHistoryStore.toggleFavorite(context, it) },
            )
            JewelryHistoryTab.Browse -> HistoryBrowseTab(
                dataset = dataset,
                searchQuery = searchQuery,
                onSearchQuery = { searchQuery = it },
                taxonomyFilter = taxonomyFilter,
                onTaxonomy = { taxonomyFilter = it },
                mourningOnly = mourningOnly,
                onMourningOnly = { mourningOnly = it },
                favoritesOnly = favoritesOnly,
                onFavoritesOnly = { favoritesOnly = it },
                materialChip = materialChip,
                onMaterialChip = { materialChip = if (materialChip == it) "" else it },
                favorites = favorites,
                onOpenPeriod = { selectedPeriodId = it.id },
                onToggleFavorite = { favorites = JewelryHistoryStore.toggleFavorite(context, it) },
            )
            JewelryHistoryTab.Compare -> HistoryCompareTab(
                dataset = dataset,
                leftId = compareLeftId,
                rightId = compareRightId,
                onLeftId = { compareLeftId = it },
                onRightId = { compareRightId = it },
            )
            JewelryHistoryTab.CutsHouses -> CutsAndHousesTab(
                dataset = dataset,
                initialFilter = searchQuery,
                onOpenCutLibrary = onOpenCutLibrary,
                onOpenPeriodByName = { name ->
                    dataset.findPeriod(name)?.let { selectedPeriodId = it.id }
                },
            )
        }
    }
}

@Composable
private fun HistoryTimelineTab(
    dataset: JewelryHistoryDataset,
    favorites: Set<String>,
    onOpenPeriod: (JewelryPeriod) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    var trackFilter by rememberSaveable { mutableStateOf("All") }
    val tracks = listOf("All", "Western & Revivals", "Global Traditions")
    val ordered = remember(dataset, trackFilter) {
        val base = when (trackFilter) {
            "Western & Revivals" -> dataset.periods.filter { it.taxonomy != HistoryTaxonomy.GlobalTradition }
            "Global Traditions" -> dataset.periods.filter { it.taxonomy == HistoryTaxonomy.GlobalTradition }
            else -> dataset.periods
        }
        JewelryHistoryEngine.chronologicalTimeline(base)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Chronological Jewelry Timeline", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${dataset.periods.size} periods & parallel global traditions · Overlapping spans preserved",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ContextualSourceInfoIcon(historyReferenceDetails(dataset, listOf("roshanravan_jht")))
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tracks.forEach { t ->
                    FilterChip(selected = trackFilter == t, onClick = { trackFilter = t }, label = { Text(t) })
                }
            }
        }
        // Visual Overlap Band Overview (1600–2026 modern antique/estate density)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1600 – Present Overlap Density (Western vs. Global)", style = MaterialTheme.typography.labelLarge)
                    val modernBands = remember(ordered) {
                        ordered.filter { (it.endYear ?: 0) >= 1600 && (it.startYear ?: 2026) <= 2026 }.take(14)
                    }
                    Canvas(Modifier.fillMaxWidth().height((modernBands.size * 11 + 16).coerceAtLeast(60).dp)) {
                        val minY = 1600f
                        val maxY = 2026f
                        val span = maxY - minY
                        // Vertical century guide lines
                        for (yr in listOf(1600, 1700, 1800, 1900, 2000)) {
                            val x = ((yr - minY) / span) * size.width
                            drawLine(outlineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        }
                        modernBands.forEachIndexed { idx, p ->
                            val s = (p.startYear ?: 1600).toFloat().coerceIn(minY, maxY)
                            val e = (p.endYear ?: 2026).toFloat().coerceIn(s + 15f, maxY)
                            val left = ((s - minY) / span) * size.width
                            val width = (((e - s) / span) * size.width).coerceAtLeast(8.dp.toPx())
                            val y = idx * 11.dp.toPx() + 4.dp.toPx()
                            val barColor = if (p.taxonomy == HistoryTaxonomy.GlobalTradition) secondaryColor else primaryColor
                            drawRoundRect(
                                color = barColor.copy(alpha = 0.78f),
                                topLeft = Offset(left, y),
                                size = Size(width.coerceAtMost(size.width - left), 7.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }
                    Text(
                        "Centuries: 1600 · 1700 · 1800 · 1900 · 2000 (Tap any period card below for full profile)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(ordered, key = { "tl-${it.id}" }) { period ->
            PeriodSummaryCard(
                period = period,
                isFavorite = period.id in favorites,
                onClick = { onOpenPeriod(period) },
                onToggleFavorite = { onToggleFavorite(period.id) },
            )
        }
    }
}

@Composable
private fun HistoryBrowseTab(
    dataset: JewelryHistoryDataset,
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
    taxonomyFilter: HistoryTaxonomy,
    onTaxonomy: (HistoryTaxonomy) -> Unit,
    mourningOnly: Boolean,
    onMourningOnly: (Boolean) -> Unit,
    favoritesOnly: Boolean,
    onFavoritesOnly: (Boolean) -> Unit,
    materialChip: String,
    onMaterialChip: (String) -> Unit,
    favorites: Set<String>,
    onOpenPeriod: (JewelryPeriod) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val filtered = remember(dataset, searchQuery, taxonomyFilter, mourningOnly, favoritesOnly, materialChip, favorites) {
        JewelryHistoryEngine.filterPeriods(
            dataset = dataset,
            filter = HistoryFilterState(
                query = searchQuery,
                taxonomy = taxonomyFilter,
                mourningOnly = mourningOnly,
                favoritesOnly = favoritesOnly,
                materialOrCutChip = materialChip,
            ),
            favoriteIds = favorites,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQuery,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search periods, decades (1920s), metals, cuts, motifs...") },
            )
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryTaxonomy.entries.forEach { tax ->
                    FilterChip(selected = taxonomyFilter == tax, onClick = { onTaxonomy(tax) }, label = { Text(tax.label) })
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mourningOnly, onClick = { onMourningOnly(!mourningOnly) }, label = { Text("Mourning & Sentimental") })
                FilterChip(selected = favoritesOnly, onClick = { onFavoritesOnly(!favoritesOnly) }, label = { Text("Favorites (${favorites.size})") })
                JewelryHistoryEngine.QUICK_MATERIAL_CHIPS.forEach { chip ->
                    FilterChip(selected = materialChip == chip, onClick = { onMaterialChip(chip) }, label = { Text(chip) })
                }
            }
        }
        item {
            Text(
                if (filtered.size == 1) "1 matching period" else "${filtered.size} matching periods",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(filtered, key = { "br-${it.id}" }) { period ->
            PeriodSummaryCard(
                period = period,
                isFavorite = period.id in favorites,
                onClick = { onOpenPeriod(period) },
                onToggleFavorite = { onToggleFavorite(period.id) },
            )
        }
    }
}

@Composable
private fun PeriodSummaryCard(
    period: JewelryPeriod,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(period.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${period.dateDisplay} · ${period.taxonomy.label} · ${period.regionGroup}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Bookmark period",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(period.summary, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (period.diamondCuts.isNotEmpty() || period.isMourningRelevant) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (period.isMourningRelevant) {
                        AssistChip(onClick = onClick, label = { Text("Mourning / Sentimental") })
                    }
                    period.diamondCuts.take(2).forEach { cut ->
                        AssistChip(onClick = onClick, label = { Text(cut, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodDetailDialog(
    period: JewelryPeriod,
    dataset: JewelryHistoryDataset,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCompareWith: () -> Unit,
    onOpenCutLibrary: (String) -> Unit,
    onOpenDictionary: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(period.name, style = MaterialTheme.typography.titleLarge)
                    Text("${period.dateDisplay} · ${period.regionGroup}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                ContextualSourceInfoIcon(historyReferenceDetails(dataset, period.sourceIds))
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(period.summary, style = MaterialTheme.typography.bodyMedium)

                @Composable
                fun SectionBullets(title: String, items: List<String>) {
                    if (items.isNotEmpty()) {
                        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text(items.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                }

                SectionBullets("Precious Metals & Alloys", period.metalsAndAlloys)
                SectionBullets("Characteristic Gemstones", period.gemstones)
                SectionBullets("Diamond & Gemstone Cuts", period.diamondCuts)
                SectionBullets("Settings", period.settings)
                SectionBullets("Manufacturing & Decorative Techniques", period.manufacturingTechniques)
                SectionBullets("Enameling Techniques", period.enamelingTechniques)
                SectionBullets("Common Motifs", period.motifs)
                SectionBullets("Jewelry Forms", period.jewelryForms)
                SectionBullets("Overlapping Periods", period.overlappingPeriods)
                SectionBullets("Revival Styles", period.revivalStyles)

                if (period.hallmarkingNotes.isNotBlank()) {
                    Text("Hallmarking Practices", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(period.hallmarkingNotes, style = MaterialTheme.typography.bodySmall)
                }
                if (period.authenticationConsiderations.isNotBlank()) {
                    Text("Authentication Considerations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(period.authenticationConsiderations, style = MaterialTheme.typography.bodySmall)
                }
                if (period.reproductionsAndAlterations.isNotBlank()) {
                    Text("Common Reproductions & Later Alterations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(period.reproductionsAndAlterations, style = MaterialTheme.typography.bodySmall)
                }

                // Cross-links into MineralAtlas tools
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    period.diamondCuts.firstOrNull()?.takeIf { !it.contains("Rarely", true) }?.let { cut ->
                        val query = cut.substringBefore("(").trim()
                        OutlinedButton(onClick = { onOpenCutLibrary(query) }) { Text("View $query in Cuts") }
                    }
                    period.gemstones.firstOrNull()?.let { gem ->
                        val term = gem.substringBefore("(").trim()
                        OutlinedButton(onClick = { onOpenDictionary(term) }) { Text("Dictionary: $term") }
                    }
                    OutlinedButton(onClick = onCompareWith) { Text("Compare Period") }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onToggleFavorite) { Text(if (isFavorite) "Saved" else "Bookmark") }
                Button(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}

@Composable
private fun HistoryCompareTab(
    dataset: JewelryHistoryDataset,
    leftId: String,
    rightId: String,
    onLeftId: (String) -> Unit,
    onRightId: (String) -> Unit,
) {
    val left = dataset.periodsById[leftId] ?: dataset.periods.firstOrNull()
    val right = dataset.periodsById[rightId] ?: dataset.periods.getOrNull(1) ?: left
    if (left == null || right == null) return

    val rows = remember(left.id, right.id) { JewelryHistoryEngine.comparePeriods(left, right) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Side-by-Side Period Comparison", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JewelryHistoryEngine.COMPARISON_PRESETS.forEach { (label, l, r) ->
                    if (l in dataset.periodsById && r in dataset.periodsById) {
                        SuggestionChip(onClick = { onLeftId(l); onRightId(r) }, label = { Text(label) })
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    ToolChoice("Left", dataset.periods, left, { it.name }) { onLeftId(it.id) }
                }
                Box(Modifier.weight(1f)) {
                    ToolChoice("Right", dataset.periods, right, { it.name }) { onRightId(it.id) }
                }
            }
        }
        items(rows, key = { it.dimension }) { row ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.dimension, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(left.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Text(row.leftValue, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(right.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Text(row.rightValue, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CutsAndHousesTab(
    dataset: JewelryHistoryDataset,
    initialFilter: String,
    onOpenCutLibrary: (String) -> Unit,
    onOpenPeriodByName: (String) -> Unit,
) {
    var subView by rememberSaveable { mutableStateOf("cuts") }
    var houseQuery by rememberSaveable { mutableStateOf(initialFilter) }
    val filteredHouses = remember(dataset, houseQuery) { JewelryHistoryEngine.filterHouses(dataset, houseQuery) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subView == "cuts", onClick = { subView = "cuts" }, label = { Text("Diamond Cut Evolution (${dataset.cutEvolution.size})") })
                FilterChip(selected = subView == "houses", onClick = { subView = "houses" }, label = { Text("Important Houses (${dataset.houses.size})") })
            }
        }

        if (subView == "cuts") {
            item {
                Text("Historical Diamond Cut Evolution", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Chronological development from octahedral Point Cuts to Old Mine, Old European, Transitional, Art Deco Step Cuts & Modern Brilliants — linked directly to Diamond Shapes & Cuts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(dataset.cutEvolution, key = { it.id }) { stage ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${stage.stageOrder}. ${stage.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(stage.dateRange, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            ContextualSourceInfoIcon(historyReferenceDetails(dataset, stage.sourceIds))
                        }
                        Text(stage.structuralTraits, style = MaterialTheme.typography.bodySmall)
                        Text("Table: ${stage.tableRange} · Culet: ${stage.culet} · Girdle: ${stage.girdle}", style = MaterialTheme.typography.labelSmall)
                        Text(stage.archiveNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onOpenCutLibrary(stage.cutLibraryQuery) }) {
                                Text("Open in Diamond Shapes & Cuts")
                            }
                            stage.primaryPeriods.take(2).forEach { pName ->
                                AssistChip(onClick = { onOpenPeriodByName(pName) }, label = { Text(pName) })
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = houseQuery,
                    onValueChange = { houseQuery = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search jewelry houses, countries or techniques...") },
                )
            }
            items(filteredHouses, key = { it.id }) { house ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(house.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${house.country} · ${house.activePeriod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            ContextualSourceInfoIcon(historyReferenceDetails(dataset, listOf(house.sourceId)))
                        }
                        Text(house.signatureTechniques, style = MaterialTheme.typography.bodySmall)
                        Text("Hallmarks / Marks: ${house.hallmarkNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            house.associatedPeriods.forEach { pName ->
                                AssistChip(onClick = { onOpenPeriodByName(pName) }, label = { Text(pName) })
                            }
                        }
                    }
                }
            }
        }
    }
}
