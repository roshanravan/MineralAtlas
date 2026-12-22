package com.roshanravan.mineralatlas

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private sealed interface BrowseState {
    data object Loading : BrowseState
    data object Unavailable : BrowseState
    data object Failed : BrowseState
    data class Results(val matches: List<MineralMatch>, val query: String) : BrowseState
}

@Composable
private fun rememberBrowse(repository: ScienceRepository, query: String = ""): BrowseState {
    var state by remember(repository) { mutableStateOf<BrowseState>(BrowseState.Loading) }
    LaunchedEffect(repository, query) {
        if (query.isNotBlank()) delay(100)
        state = try {
            repository.search(query)?.let { BrowseState.Results(it, query) } ?: BrowseState.Unavailable
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            BrowseState.Failed
        }
    }
    return state
}

@Composable
internal fun Explore(
    repository: ScienceRepository, personal: PreferencesRepository, preferences: AtlasPreferences, onOpen: (Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showSuggestions by rememberSaveable { mutableStateOf(false) }
    val browsing = rememberBrowse(repository, query)
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var positionedQuery by rememberSaveable { mutableStateOf("") }
    val resultQuery = (browsing as? BrowseState.Results)?.query?.let(::normalizeQuery)
    LaunchedEffect(resultQuery) {
        if (resultQuery != null && resultQuery != positionedQuery) {
            listState.requestScrollToItem(0)
            gridState.requestScrollToItem(0)
            positionedQuery = resultQuery
        }
    }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun submit(search: String) {
        query = search
        showSuggestions = false
        personal.update { it.withSearch(search) }
        focus.clearFocus()
        keyboard?.hide()
    }

    fun open(id: Long) {
        submit(query)
        onOpen(id)
    }

    Column(Modifier.fillMaxSize()) {
        if (browsing != BrowseState.Unavailable) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(160); showSuggestions = true },
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                shape = RoundedCornerShape(24.dp), leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Minerals, varieties, synonyms or formulas") },
                label = { Text("Search Mineralogy") },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { query = ""; showSuggestions = false }) {
                        Icon(Icons.Filled.Close, "Clear search")
                    } }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit(query) })
            )
        }
        when (browsing) {
            BrowseState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            BrowseState.Unavailable -> InlineMessage(
                "This build has no scientific database. A private build can include the local Pocket Minerals reference."
            )
            BrowseState.Failed -> InlineMessage("Unable to read the scientific database.")
            is BrowseState.Results -> {
                val results = browsing.matches
                val groups = remember(results) { results.groupBy(MineralMatch::group) }
                val suggestions = if (showSuggestions && query.isNotBlank() && query == browsing.query) {
                    results.asSequence().filter { it.group == MatchGroup.Names }
                        .map { it.mineral.name }.filter { !it.equals(query, ignoreCase = true) }.distinct().take(3).toList()
                } else emptyList()
                if (suggestions.isNotEmpty()) {
                    ResponsiveChipFlow(Modifier.padding(horizontal = 16.dp)) {
                        suggestions.forEach { name ->
                            SuggestionChip(onClick = { submit(name) }, label = { NoWrapLabel(name) })
                        }
                    }
                }
                if (query.isBlank() && preferences.searches.isNotEmpty()) {
                    Text("Recent searches", modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.labelMedium)
                    ResponsiveChipFlow(Modifier.padding(horizontal = 16.dp)) {
                        preferences.searches.take(3).forEach { search ->
                            SuggestionChip(onClick = { submit(search) }, label = { NoWrapLabel(search) })
                        }
                    }
                }
                val formattedCount = remember(results.size) {
                    if (results.size == 1) "1 result" else "%,d results".format(java.util.Locale.US, results.size)
                }
                AdaptiveHeaderActionRow(
                    title = formattedCount,
                    titleStyle = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    inlineThresholdDp = 340.dp,
                ) {
                    BrowseLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = preferences.layout == layout,
                            onClick = { personal.update { it.copy(layout = layout) } },
                            label = { NoWrapLabel(layout.label) },
                        )
                    }
                }
                if (results.isEmpty()) {
                    InlineMessage("No matching minerals.")
                } else {
                    if (preferences.layout == BrowseLayout.Grid) {
                        LazyVerticalGrid(columns = GridCells.Adaptive(164.dp), state = gridState,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            groups.forEach { (group, matches) ->
                                group.heading?.let { title ->
                                    item(key = group, span = { GridItemSpan(maxLineSpan) }) { ResultHeading(title) }
                                }
                                items(matches, key = { it.mineral.id }) { match ->
                                    MineralTile(repository, match) { open(match.mineral.id) }
                                }
                            }
                        }
                    } else LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        groups.forEach { (group, matches) ->
                            group.heading?.let { title -> item(key = group) { ResultHeading(title) } }
                            items(matches, key = { it.mineral.id }) { match ->
                                MineralRow(repository, match) { open(match.mineral.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultHeading(title: String) {
    Text(title, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
}

@Composable
internal fun Discover(
    repository: ScienceRepository,
    preferences: AtlasPreferences,
    homePinCatalog: List<HomePinEntry>,
    onOpen: (Long) -> Unit,
    onAtlasSearch: () -> Unit,
    onOpenMineralogy: () -> Unit = {},
    onCollection: () -> Unit,
    onOpenWorkbench: () -> Unit = {},
    onOpenJewelryId: () -> Unit = {},
    onOpenRecentlyUsed: () -> Unit = {},
    onToggleHomePin: (String) -> Unit = {},
    onMoveHomePin: (String, Int) -> Unit = { _, _ -> },
    onResetDefaultHomePins: () -> Unit = {},
    onToggleHomePinnedCollapsed: () -> Unit = {},
    onChangeHomePinLayoutMode: (HomePinnedLayoutMode) -> Unit = {},
    onOpenPinnedDestination: (UniversalDestination, String) -> Unit = { _, _ -> },
    onSelectRole: (UserRole) -> Unit = {},
) {
    val context = LocalContext.current
    val browsing = rememberBrowse(repository)
    val all = (browsing as? BrowseState.Results)?.matches?.map { it.mineral }.orEmpty()
    val byId = remember(all) { all.associateBy(MineralSummary::id) }
    val gemDataset = remember(context) { GemstoneEncyclopediaStore.loadDataset(context) }
    val featured by produceState<List<MineralSummary>>(
        initialValue = FeaturedSpecimensSession.currentSelectionOrNull().orEmpty(),
        repository,
    ) {
        value = repository.featuredSpecimensForSession(FeaturedSpecimensEngine.DEFAULT_FEATURED_COUNT)
    }
    val quickNavTiles = remember(onOpenWorkbench, onOpenJewelryId, onOpenRecentlyUsed) {
        listOf(
            AdaptiveNavTile(
                id = "discover.examination_workbench",
                label = "Examination Workbench",
                iconRes = R.drawable.ic_quick_workbench,
                onClick = onOpenWorkbench,
            ),
            AdaptiveNavTile(
                id = "discover.jewelry_identification",
                label = "Jewelry Identification",
                iconRes = R.drawable.ic_quick_jewelry_id,
                onClick = onOpenJewelryId,
            ),
            AdaptiveNavTile(
                id = "discover.recently_used",
                label = "Recently Used",
                iconRes = R.drawable.ic_quick_recently_used,
                onClick = onOpenRecentlyUsed,
            ),
        )
    }
    LazyVerticalGrid(columns = GridCells.Adaptive(190.dp), contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            var roleMenuOpen by remember { mutableStateOf(false) }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdaptiveHeaderActionRow(
                        title = "Discover. Identify. Understand.",
                        titleStyle = MaterialTheme.typography.titleLarge,
                        inlineThresholdDp = 300.dp,
                    ) {
                        Box {
                            FilterChip(
                                selected = preferences.activeRole != UserRole.ALL_TOOLS,
                                onClick = { roleMenuOpen = true },
                                label = { NoWrapLabel("Role: ${preferences.activeRole.label}") },
                            )
                            DropdownMenu(expanded = roleMenuOpen, onDismissRequest = { roleMenuOpen = false }) {
                                UserRole.entries.forEach { role ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    role.label,
                                                    fontWeight = if (preferences.activeRole == role) FontWeight.Bold else FontWeight.Normal,
                                                )
                                                Text(
                                                    role.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            onSelectRole(role)
                                            roleMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = onAtlasSearch,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Search tools, gems & atlas", maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    AdaptiveNavigationTileGroup(
                        tiles = quickNavTiles,
                        maxColumns = 3,
                        promoteSingleOrphanFullWidth = true,
                    )
                }
            }
        }
        if (preferences.showHomePinnedTools) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HomePinnedToolsSection(
                    pinnedIds = preferences.homePinnedFeatureIds,
                    layoutMode = preferences.homePinnedLayoutMode,
                    collapsed = preferences.homePinnedCollapsed,
                    catalog = homePinCatalog,
                    onTogglePin = onToggleHomePin,
                    onMovePin = onMoveHomePin,
                    onResetDefaultPins = onResetDefaultHomePins,
                    onToggleCollapsed = onToggleHomePinnedCollapsed,
                    onChangeLayoutMode = onChangeHomePinLayoutMode,
                    onOpenDestination = onOpenPinnedDestination,
                )
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            val mineralogyPinned = "ref.mineralogy" in normalizeFeatureIds(preferences.homePinnedFeatureIds)
            val mineralCountLabel = if (all.isNotEmpty()) {
                "Mineral Encyclopedia · %,d minerals, formulas, photos & localities".format(java.util.Locale.US, all.size)
            } else {
                "Mineral Encyclopedia · Browse species, formulas, varieties & localities"
            }
            OutlinedCard(onClick = onOpenMineralogy, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("Mineralogy", style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text(mineralCountLabel, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { ScienceIcon(ScienceGlyph.Crystal, Modifier.size(30.dp)) },
                    trailingContent = {
                        PinToggleIconButton(
                            isPinned = mineralogyPinned,
                            label = "Mineralogy",
                            onToggle = { onToggleHomePin("ref.mineralogy") },
                        )
                    },
                )
            }
        }
        if (featured.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("Featured specimens", style = MaterialTheme.typography.titleMedium) }
            items(featured, key = { "featured-${it.id}" }) { mineral ->
                val relatedGems = remember(mineral.name, gemDataset) {
                    GemMineralRelationshipRegistry.relatedGemstonesForMineral(mineral.name, gemDataset)
                        .take(2)
                        .joinToString(", ") { it.gem.name }
                }
                val reason = if (relatedGems.isNotBlank()) "Gemstones: $relatedGems" else null
                MineralTile(repository, MineralMatch(mineral, reason = reason)) { onOpen(mineral.id) }
            }
        }
        val groups = listOf("Recently viewed" to preferences.recent, "Favorites" to preferences.favorites)
        for ((label, ids) in groups) {
            val minerals = ids.mapNotNull(byId::get).take(5)
            if (minerals.isEmpty()) continue
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (label == "Favorites") {
                    AdaptiveHeaderActionRow(
                        title = label,
                        titleStyle = MaterialTheme.typography.titleMedium,
                        inlineThresholdDp = 260.dp,
                    ) {
                        TextButton(onClick = onCollection, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("Open Collection")
                        }
                    }
                } else {
                    Text(label, style = MaterialTheme.typography.titleMedium)
                }
            }
            items(minerals, key = { "$label-${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { mineral ->
                MineralRow(repository, MineralMatch(mineral)) { onOpen(mineral.id) }
            }
        }
    }
}

@Composable
internal fun Collection(repository: ScienceRepository, preferences: AtlasPreferences, onOpen: (Long) -> Unit, onCompare: (Long) -> Unit) {
    val browsing = rememberBrowse(repository)
    val byId = (browsing as? BrowseState.Results)?.matches?.associateBy { it.mineral.id }.orEmpty()
    val favorites = preferences.favorites.mapNotNull(byId::get)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Favorites", style = MaterialTheme.typography.titleLarge) }
        when {
            browsing == BrowseState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            favorites.isEmpty() -> item { Text("Favorite minerals from their profiles to keep them here.") }
            else -> items(favorites, key = { it.mineral.id }) { match ->
                Column {
                    MineralRow(repository, match) { onOpen(match.mineral.id) }
                    TextButton(onClick = { onCompare(match.mineral.id) }) { Text("Compare ${match.mineral.name}") }
                }
            }
        }
    }
}

@Composable
private fun MineralRow(repository: ScienceRepository, match: MineralMatch, onOpen: () -> Unit) {
    val mineral = match.mineral
    ListItem(modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(mineral.name) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                mineral.formula?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                MatchExplanation(match.reason)
            }
        },
        leadingContent = { Thumbnail(repository, mineral, Modifier.size(56.dp)) })
}

@Composable
private fun MineralTile(repository: ScienceRepository, match: MineralMatch, onOpen: () -> Unit) {
    val mineral = match.mineral
    OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Thumbnail(repository, mineral, Modifier.fillMaxWidth().height(104.dp))
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(mineral.name, style = MaterialTheme.typography.titleSmall,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(mineral.formula.orEmpty(), style = MaterialTheme.typography.bodySmall,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            MatchExplanation(match.reason, minLines = 2)
        }
    }
}

@Composable
private fun MatchExplanation(reason: String?, minLines: Int = 1) {
    if (reason != null) Text(reason, minLines = minLines, maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun CrystalPlaceholder(modifier: Modifier = Modifier, contentDescription: String? = null) {
    Image(painterResource(R.drawable.mineralatlas_crystal), contentDescription, modifier)
}

@Composable
internal fun Thumbnail(repository: ScienceRepository, mineral: MineralSummary, modifier: Modifier = Modifier) {
    val id = mineral.thumbnailId
    val image by produceState<Bitmap?>(null, id, repository) {
        value = id?.let { repository.thumbnail(it) }
    }
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center) {
        val photo = image
        if (photo != null) Image(photo.asImageBitmap(), contentDescription = "Photograph of ${mineral.name}",
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else CrystalPlaceholder(Modifier.fillMaxHeight(.82f).aspectRatio(1f), "Photo unavailable")
    }
}

@Composable
internal fun InlineMessage(text: String) {
    Text(text, modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.bodyLarge)
}
