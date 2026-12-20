package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal enum class PinSurface(val defaults: List<Toolkit>) {
    Gemology(listOf(Toolkit.Carats, Toolkit.Gravity)),
    Jewelry(listOf(Toolkit.PreciousMetalsLab, Toolkit.JewelryDesignAtlas)),
    Tools(listOf(Toolkit.Birefringence, Toolkit.Units))
}

internal fun normalizePins(ids: List<String>): List<Toolkit> =
    ids.mapNotNull { id -> Toolkit.entries.firstOrNull { it.name == id } }.distinct()

internal fun List<Toolkit>.movePin(tool: Toolkit, delta: Int): List<Toolkit> {
    val from = indexOf(tool)
    val to = from + delta
    return if (from < 0 || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }
}

// ═════════════════════════════════════════════════════════════════════════════
// Unified Homepage Pinned Tools Engine (Pure Kotlin — KMP/JVM Unit-Testable)
// ═════════════════════════════════════════════════════════════════════════════

internal const val JEWELER_CALC_PIN_PREFIX = "calc.jeweler."

/**
 * Exact four default homepage pinned tools (MineralAtlas v1.0.1 specification):
 * 1. Gemstone Weight Estimator
 * 2. Diamond Price Calculator
 * 3. Precious Metal Purity & Melt Value
 * 4. Gem & Mineral Dictionary
 */
internal val DEFAULT_HOME_PIN_IDS: List<String> = listOf(
    "calc.weight_estimator",
    "calc.diamond_price_calculator",
    "calc.jeweler.pm_value",
    "ref.dictionary",
)

internal fun featureIdForJewelerCalc(calcId: String): String = "$JEWELER_CALC_PIN_PREFIX${calcId.trim()}"

internal fun featureIdForToolkit(toolkit: Toolkit): String {
    val exact = FeatureRegistry.allFeatures.firstOrNull {
        val dest = it.destination
        dest is UniversalDestination.Tool && dest.toolkitName == toolkit.name && dest.subtoolId == null
    }
    if (exact != null) return exact.id
    val anyForToolkit = FeatureRegistry.allFeatures.firstOrNull {
        val dest = it.destination
        dest is UniversalDestination.Tool && dest.toolkitName == toolkit.name
    }
    return anyForToolkit?.id ?: "toolkit.${toolkit.name}"
}

internal fun normalizeFeatureIds(ids: List<String>): List<String> =
    ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

internal fun toggleFeaturePin(current: List<String>, featureId: String): List<String> {
    val id = featureId.trim()
    if (id.isEmpty()) return normalizeFeatureIds(current)
    val clean = normalizeFeatureIds(current)
    return if (id in clean) clean - id else clean + id
}

internal fun moveFeaturePin(current: List<String>, featureId: String, delta: Int): List<String> {
    val clean = normalizeFeatureIds(current)
    val from = clean.indexOf(featureId.trim())
    val to = from + delta
    return if (from < 0 || to !in clean.indices) clean else clean.toMutableList().apply {
        add(to, removeAt(from))
    }
}

internal data class HomePinEntry(
    val id: String,
    val displayName: String,
    val description: String,
    val workspaceLabel: String,
    val categoryLabel: String,
    val glyph: ScienceGlyph,
    val destination: UniversalDestination,
    val searchTokens: String,
    val editionAvailability: EditionAvailability = EditionAvailability.ALL_EDITIONS,
)

internal fun workspaceLabelForFeature(feature: RegisteredFeature): String = when {
    feature.destination is UniversalDestination.Identify -> "Identify"
    feature.destination is UniversalDestination.GemPropertyAtlas -> "Gemology"
    feature.destination is UniversalDestination.Mineralogy -> "Mineralogy"
    feature.destination is UniversalDestination.Collection -> "Discover"
    feature.id.startsWith("history.") ||
        feature.id.startsWith("atlas.") ||
        feature.id.startsWith("lab.precious_metals") ||
        feature.id.startsWith("lab.bracelets_") ||
        feature.id.startsWith("lab.necklaces_") ||
        feature.id.startsWith("lab.earrings") ||
        feature.id.startsWith("lab.rings_") ||
        feature.id.startsWith("lab.manufacturing_") ||
        feature.id.startsWith("lab.plating_") ||
        feature.id == "ref.precious_metals" ||
        feature.id == "tool.jewelry_description_builder" ||
        feature.id.startsWith("ref.birthstones") ||
        feature.id.startsWith("tool.birthstone") ||
        feature.id.startsWith("tool.anniversary") ||
        feature.id.startsWith("tool.jewelry_gift") ||
        feature.id in setOf("lab.dealer_workbench", "lab.trade_credit", "lab.brokerage_contract", "lab.aml_kyc_companion") -> "Jewelry"
    feature.id in setOf("ref.mineralogy", "ref.mohs", "ref.periodic_table", "ref.crystals", "ref.dictionary", "ref.optics", "calc.compare_minerals") -> "Mineralogy"
    feature.id.startsWith("maps.") || feature.id.startsWith("pub.") || feature.id.startsWith("beta.") || feature.id == "help.center" || feature.id == "tool.testing_assistant" -> "Discover"
    feature.category == FeatureCategory.CALCULATOR -> "Tools"
    else -> "Gemology"
}

internal fun glyphForDestination(destination: UniversalDestination): ScienceGlyph = when (destination) {
    is UniversalDestination.Tool -> Toolkit.entries.firstOrNull { it.name == destination.toolkitName }?.glyph ?: ScienceGlyph.Crystal
    is UniversalDestination.Identify -> ScienceGlyph.Lens
    UniversalDestination.GemPropertyAtlas -> ScienceGlyph.Crystal
    UniversalDestination.Mineralogy -> ScienceGlyph.Crystal
    UniversalDestination.Collection -> ScienceGlyph.Collection
    is UniversalDestination.AboutTarget -> ScienceGlyph.Book
}

internal fun eligibleHomePinEntries(
    isPrivateEdition: Boolean,
    jewelerCalcs: List<CalculatorMeta> = emptyList(),
): List<HomePinEntry> {
    val entries = LinkedHashMap<String, HomePinEntry>()

    // 1. All implemented registered features across all 6 workspaces (edition-aware).
    FeatureRegistry.allFeatures.forEach { feat ->
        if (!feat.isImplemented) return@forEach
        if (!isPrivateEdition && feat.editionAvailability == EditionAvailability.PRIVATE_ONLY) return@forEach
        val ws = workspaceLabelForFeature(feat)
        val tokens = buildString {
            append(feat.displayName).append(' ')
            append(feat.alternativeNames.joinToString(" ")).append(' ')
            append(feat.description).append(' ')
            append(feat.keywords.joinToString(" ")).append(' ')
            append(feat.synonyms.joinToString(" ")).append(' ')
            append(feat.abbreviations.joinToString(" ")).append(' ')
            append(feat.professionalTerms.joinToString(" ")).append(' ')
            append(ws).append(' ')
            append(feat.category.label)
        }.lowercase()
        entries[feat.id] = HomePinEntry(
            id = feat.id,
            displayName = feat.displayName,
            description = feat.description,
            workspaceLabel = ws,
            categoryLabel = feat.category.label,
            glyph = glyphForDestination(feat.destination),
            destination = feat.destination,
            searchTokens = tokens,
            editionAvailability = feat.editionAvailability,
        )
    }

    // 2. All 60 individual Precious Metals & Jeweler's Lab calculators for direct launch.
    val allCalcs = if (jewelerCalcs.any { it.id == "pm_value" }) {
        jewelerCalcs
    } else {
        listOf(
            CalculatorMeta(
                num = 1,
                id = "pm_value",
                category = "metals",
                name = "Precious Metal Value Calculator",
                kind = "Exact Mathematical (Intrinsic Melt Value)",
                formula = "Value = Weight_g × (Fineness / 1000) × (SpotPricePerOzt / 31.1034768)",
            ),
        ) + jewelerCalcs
    }
    allCalcs.forEach { calc ->
        val pinId = featureIdForJewelerCalc(calc.id)
        if (pinId in entries) return@forEach
        val glyph = when (calc.category) {
            "plating" -> ScienceGlyph.Treatment
            "earrings" -> ScienceGlyph.Diamond
            "necklaces" -> ScienceGlyph.Pearl
            "rings" -> ScienceGlyph.Ring
            else -> ScienceGlyph.Scale
        }
        val categoryTitle = when (calc.category) {
            "metals" -> "Precious Metals"
            "bracelets" -> "Bracelets & Bangles"
            "necklaces" -> "Necklaces & Chains"
            "earrings" -> "Earrings & Pairs"
            "rings" -> "Rings & Settings"
            "manufacturing" -> "Manufacturing & Bench"
            "plating" -> "Plating & Electrochemistry"
            else -> "Jeweler Calculator"
        }
        val isMeltValue = calc.id == "pm_value"
        val displayTitle = if (isMeltValue) "Precious Metal Purity & Melt Value" else calc.name
        val extraKeywords = if (isMeltValue) "Precious Metal Value Calculator gold price spot melt purity karat fineness silver platinum palladium" else ""
        entries[pinId] = HomePinEntry(
            id = pinId,
            displayName = displayTitle,
            description = "$categoryTitle · ${calc.kind}",
            workspaceLabel = "Jewelry",
            categoryLabel = categoryTitle,
            glyph = glyph,
            destination = UniversalDestination.Tool("PreciousMetalsLab", subtoolId = "calc:${calc.id}"),
            searchTokens = "$displayTitle ${calc.name} $categoryTitle ${calc.kind} ${calc.formula} $extraKeywords jewelry calculator".lowercase(),
            editionAvailability = EditionAvailability.ALL_EDITIONS,
        )
    }

    return entries.values.toList()
}

internal fun resolvePinnedEntries(
    pinnedIds: List<String>,
    catalog: List<HomePinEntry>,
): List<HomePinEntry> {
    val byId = catalog.associateBy { it.id }
    return normalizeFeatureIds(pinnedIds).mapNotNull { byId[it] }
}

internal fun searchHomePinCatalog(
    catalog: List<HomePinEntry>,
    query: String,
    workspaceFilter: String? = null,
    pinnedIds: Set<String> = emptySet(),
    onlyPinned: Boolean = false,
): List<HomePinEntry> {
    val qTokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return catalog.filter { entry ->
        if (onlyPinned && entry.id !in pinnedIds) return@filter false
        if (!workspaceFilter.isNullOrBlank() && workspaceFilter != "All" && !entry.workspaceLabel.equals(workspaceFilter, ignoreCase = true)) {
            return@filter false
        }
        if (qTokens.isEmpty()) true
        else qTokens.all { tok -> entry.searchTokens.contains(tok) }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Reusable Pin Action Button (Feature Finder, Tool Listings, Individual Tools)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
internal fun PinToggleIconButton(
    isPinned: Boolean,
    label: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onToggle,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
                contentDescription = if (isPinned) "Unpin $label from Discover Home" else "Pin $label to Discover Home"
            },
    ) {
        ScienceIcon(
            glyph = if (isPinned) ScienceGlyph.PinFilled else ScienceGlyph.Pin,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Discover Homepage Pinned Tools Section
// ═════════════════════════════════════════════════════════════════════════════

internal fun preferredHomePinColumns(screenWidthDp: Int): Int = when {
    screenWidthDp >= 720 -> 4
    else -> 2
}

@Composable
internal fun HomePinnedToolsSection(
    pinnedIds: List<String>,
    layoutMode: HomePinnedLayoutMode,
    collapsed: Boolean,
    catalog: List<HomePinEntry>,
    onTogglePin: (String) -> Unit,
    onMovePin: (String, Int) -> Unit,
    onResetDefaultPins: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onChangeLayoutMode: (HomePinnedLayoutMode) -> Unit,
    onOpenDestination: (UniversalDestination, String) -> Unit,
) {
    val pinnedEntries = remember(pinnedIds, catalog) { resolvePinnedEntries(pinnedIds, catalog) }
    val pinnedIdSet = remember(pinnedIds) { normalizeFeatureIds(pinnedIds).toSet() }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val gridMaxCols = preferredHomePinColumns(screenWidthDp)
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showManageDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AdaptiveHeaderActionRow(
            title = "Pinned Tools",
            titleStyle = MaterialTheme.typography.titleMedium,
            subtitle = when {
                collapsed -> "Collapsed · ${pinnedEntries.size} shortcut${if (pinnedEntries.size == 1) "" else "s"}"
                pinnedEntries.isNotEmpty() -> "${pinnedEntries.size} direct shortcut${if (pinnedEntries.size == 1) "" else "s"}"
                else -> "Customizable direct shortcuts"
            },
            inlineThresholdDp = 240.dp,
        ) {
            TextButton(
                onClick = onToggleCollapsed,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                NoWrapLabel(if (collapsed) "Expand" else "Collapse")
            }
        }

        if (!collapsed) {
            ResponsiveActionRow(horizontalSpacing = 8.dp, verticalSpacing = 4.dp) {
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    NoWrapLabel("Add Tools")
                }
                OutlinedButton(
                    onClick = { showManageDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    NoWrapLabel("Manage Pins")
                }
            }
            if (pinnedEntries.isEmpty()) {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "No tools are currently pinned. Add any calculator, laboratory, or reference from across all workspaces and Mineralogy, or restore the default four shortcuts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ResponsiveActionRow {
                            FilledTonalButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                NoWrapLabel("Add Tools")
                            }
                            OutlinedButton(
                                onClick = onResetDefaultPins,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                NoWrapLabel("Reset to Default Pins")
                            }
                        }
                    }
                }
            } else if (layoutMode == HomePinnedLayoutMode.List) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pinnedEntries.forEach { entry ->
                        Surface(
                            onClick = { onOpenDestination(entry.destination, entry.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ScienceIcon(entry.glyph, Modifier.size(22.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        entry.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${entry.workspaceLabel} · ${entry.categoryLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Automatic & Grid modes: compact 2-column grid on phones (3–4 on tablets),
                // automatically switching to 1-column full-width list when screen width or
                // effective accessibility typography requires it.
                val tiles = remember(pinnedEntries) {
                    pinnedEntries.map { entry ->
                        AdaptiveNavTile(
                            id = entry.id,
                            label = entry.displayName,
                            glyph = entry.glyph,
                            subtitle = entry.workspaceLabel,
                            onClick = { onOpenDestination(entry.destination, entry.id) },
                        )
                    }
                }
                AdaptiveNavigationTileGroup(
                    tiles = tiles,
                    maxColumns = gridMaxCols,
                    promoteSingleOrphanFullWidth = true,
                )
            }
        }
    }

    if (showAddDialog) {
        HomePinPickerDialog(
            catalog = catalog,
            pinnedIds = pinnedIdSet,
            onTogglePin = onTogglePin,
            onDismiss = { showAddDialog = false },
        )
    }

    if (showManageDialog) {
        HomePinManageDialog(
            pinnedEntries = pinnedEntries,
            layoutMode = layoutMode,
            onMovePin = onMovePin,
            onRemovePin = onTogglePin,
            onResetDefaultPins = onResetDefaultPins,
            onChangeLayoutMode = onChangeLayoutMode,
            onOpenAdd = {
                showManageDialog = false
                showAddDialog = true
            },
            onDismiss = { showManageDialog = false },
        )
    }
}

@Composable
internal fun HomePinPickerDialog(
    catalog: List<HomePinEntry>,
    pinnedIds: Set<String>,
    onTogglePin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var workspaceFilter by rememberSaveable { mutableStateOf("All") }
    var onlyPinned by rememberSaveable { mutableStateOf(false) }

    val workspaces = remember { listOf("All", "Gemology", "Mineralogy", "Jewelry", "Tools", "Identify", "Discover") }
    val filtered = remember(catalog, query, workspaceFilter, pinnedIds, onlyPinned) {
        searchHomePinCatalog(
            catalog = catalog,
            query = query,
            workspaceFilter = workspaceFilter,
            pinnedIds = pinnedIds,
            onlyPinned = onlyPinned,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Tools to Discover") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search tools & calculators") },
                    placeholder = { Text("Gold price, diamond, ring, plotter...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = onlyPinned,
                        onClick = { onlyPinned = !onlyPinned },
                        label = { NoWrapLabel("Pinned (${pinnedIds.size})") },
                    )
                    workspaces.forEach { ws ->
                        FilterChip(
                            selected = !onlyPinned && workspaceFilter == ws,
                            onClick = {
                                onlyPinned = false
                                workspaceFilter = ws
                            },
                            label = { NoWrapLabel(ws) },
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        "No matching tools found for this filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            val isPinned = entry.id in pinnedIds
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ScienceIcon(entry.glyph, Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                entry.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                "${entry.workspaceLabel} · ${entry.categoryLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Text(
                                        entry.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    ResponsiveActionRow {
                                        if (isPinned) {
                                            FilledTonalButton(
                                                onClick = { onTogglePin(entry.id) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                ScienceIcon(ScienceGlyph.PinFilled, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                NoWrapLabel("Pinned · Tap to Unpin")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onTogglePin(entry.id) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                ScienceIcon(ScienceGlyph.Pin, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                NoWrapLabel("Pin to Home")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { NoWrapLabel("Done") }
        },
    )
}

@Composable
internal fun HomePinManageDialog(
    pinnedEntries: List<HomePinEntry>,
    layoutMode: HomePinnedLayoutMode,
    onMovePin: (String, Int) -> Unit,
    onRemovePin: (String) -> Unit,
    onResetDefaultPins: () -> Unit,
    onChangeLayoutMode: (HomePinnedLayoutMode) -> Unit,
    onOpenAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Pinned Tools") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Layout mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ResponsiveChipFlow {
                    HomePinnedLayoutMode.entries.forEach { option ->
                        FilterChip(
                            selected = layoutMode == option,
                            onClick = { onChangeLayoutMode(option) },
                            label = { NoWrapLabel(option.label) },
                        )
                    }
                }
                ResponsiveActionRow {
                    OutlinedButton(onClick = onOpenAdd, modifier = Modifier.heightIn(min = 48.dp)) {
                        NoWrapLabel("Add Tools")
                    }
                    OutlinedButton(onClick = onResetDefaultPins, modifier = Modifier.heightIn(min = 48.dp)) {
                        NoWrapLabel("Reset to Default Pins")
                    }
                }
                if (pinnedEntries.isEmpty()) {
                    Text(
                        "No tools are pinned. Tap Add Tools to pin any feature or Reset to Default Pins to restore the four standard shortcuts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(pinnedEntries, key = { it.id }) { entry ->
                            val idx = pinnedEntries.indexOfFirst { it.id == entry.id }
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        "${idx + 1}. ${entry.displayName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${entry.workspaceLabel} · ${entry.categoryLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    ResponsiveActionRow {
                                        TextButton(
                                            enabled = idx > 0,
                                            onClick = { onMovePin(entry.id, -1) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) { NoWrapLabel("Move Up") }
                                        TextButton(
                                            enabled = idx in 0 until pinnedEntries.lastIndex,
                                            onClick = { onMovePin(entry.id, 1) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) { NoWrapLabel("Move Down") }
                                        TextButton(
                                            onClick = { onRemovePin(entry.id) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) { NoWrapLabel("Remove") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { NoWrapLabel("Done") }
        },
    )
}

// ═════════════════════════════════════════════════════════════════════════════
// Existing Workspace Pinned Tools Strip (Gemology, Jewelry, Tools)
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PinnedTools(surface: PinSurface, pins: List<Toolkit>, onChange: (List<Toolkit>) -> Unit, open: (Toolkit) -> Unit) {
    var manage by remember { mutableStateOf(false) }
    AdaptiveHeaderActionRow(
        title = "Pinned Tools",
        titleStyle = MaterialTheme.typography.titleSmall,
    ) {
        TextButton(onClick = { manage = true }) { NoWrapLabel("Manage Pinned Tools") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        pins.forEach { tool -> AssistChip(onClick = { open(tool) }, label = { NoWrapLabel(tool.label) }) }
    }
    if (manage) AlertDialog(
        onDismissRequest = { manage = false },
        title = { Text("Pinned tools · ${surface.name}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(pins + Toolkit.entries.filterNot { it in pins }, key = { it.name }) { tool ->
                    val index = pins.indexOf(tool)
                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(tool.label, style = MaterialTheme.typography.labelLarge)
                        ResponsiveActionRow {
                            TextButton(
                                onClick = { onChange(if (index >= 0) pins - tool else pins + tool) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                NoWrapLabel(if (index >= 0) "Unpin" else "Pin")
                            }
                            if (index >= 0) {
                                TextButton(
                                    enabled = index > 0,
                                    onClick = { onChange(pins.movePin(tool, -1)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Move up") }
                                TextButton(
                                    enabled = index < pins.lastIndex,
                                    onClick = { onChange(pins.movePin(tool, 1)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Move down") }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = { onChange(surface.defaults) }) { NoWrapLabel("Restore defaults") } },
        confirmButton = { TextButton(onClick = { manage = false }) { NoWrapLabel("Done") } },
    )
}

// ═════════════════════════════════════════════════════════════════════════════
// Recently Used Tools, Calculators, Laboratories & References Screen
// ═════════════════════════════════════════════════════════════════════════════

@Composable
internal fun RecentlyUsedScreen(
    recentFeatureIds: List<String>,
    catalog: List<HomePinEntry>,
    homePinnedIds: Set<String>,
    onToggleHomePin: (String) -> Unit,
    onOpenDestination: (UniversalDestination, String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenFeatureFinder: () -> Unit,
) {
    val entries = remember(recentFeatureIds, catalog) { resolvePinnedEntries(recentFeatureIds, catalog) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AdaptiveHeaderActionRow(
                title = "Recently Used",
                titleStyle = MaterialTheme.typography.titleLarge,
                subtitle = if (entries.isEmpty()) {
                    "Your recently accessed tools and references appear here"
                } else {
                    "${entries.size} recent item${if (entries.size == 1) "" else "s"} · most recent first"
                },
            ) {
                if (entries.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        NoWrapLabel("Clear History")
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "No recently used tools yet.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Tools, calculators, laboratories, and scientific references you open across MineralAtlas are tracked locally on this device in most-recent-first order for one-tap return.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ResponsiveActionRow {
                            FilledTonalButton(
                                onClick = onOpenFeatureFinder,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                NoWrapLabel("Open Feature Finder")
                            }
                        }
                    }
                }
            }
        } else {
            items(entries, key = { "recent-${it.id}" }) { entry ->
                OutlinedCard(
                    onClick = { onOpenDestination(entry.destination, entry.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ListItem(
                        headlineContent = {
                            Text(
                                entry.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        supportingContent = {
                            Text(
                                "${entry.workspaceLabel} · ${entry.categoryLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = { ScienceIcon(entry.glyph, Modifier.size(26.dp)) },
                        trailingContent = {
                            PinToggleIconButton(
                                isPinned = entry.id in homePinnedIds,
                                label = entry.displayName,
                                onToggle = { onToggleHomePin(entry.id) },
                            )
                        },
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear recently used history?") },
            text = {
                Text("This clears your local list of recently accessed tools and references. Your favorites, pinned tools, saved dossiers, and inclusion plots will not be affected.")
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { NoWrapLabel("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                ) {
                    NoWrapLabel("Clear History")
                }
            },
        )
    }
}
