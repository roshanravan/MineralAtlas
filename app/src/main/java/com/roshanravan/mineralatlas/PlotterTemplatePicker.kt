package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * MA-001 Exact Category Order:
 * All Archive Cuts, Favorites, Combined, Crown, Pavilion, Historic, Recent,
 * Paired Crown & Pavilion, Built-In, Custom.
 */
private enum class TemplatePickerFilter(val label: String) {
    AllArchive("All Archive Cuts"),
    Classic("Classic Illustrations"),
    ClassicSide("Classic Side-Profiles"),
    Favorites("Favorites"),
    Combined("Combined"),
    Crown("Crown"),
    Pavilion("Pavilion"),
    Historic("Historic"),
    Recent("Recent"),
    Paired("Paired Crown & Pavilion"),
    BuiltIn("Built-In"),
    Custom("Custom"),
}

private enum class TemplatePickerSort(val label: String) {
    NameAsc("A–Z"),
    NameDesc("Z–A"),
    Shape("Shape"),
    TablePct("Table %"),
}

private enum class TemplateBrowserLayout(val label: String) {
    Detailed("Detailed"),
    Compact("Compact"),
    Grid("Grid"),
}

private sealed interface PreviewTemplateTarget {
    data class BuiltIn(val tpl: BuiltInOutlineTemplate) : PreviewTemplateTarget
    data class Cut(val cut: CutReference, val preferSideProfile: Boolean = false) : PreviewTemplateTarget
    data class PairTarget(val pair: VerifiedCutTemplatePair, val crown: CutReference?, val pav: CutReference?) : PreviewTemplateTarget
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlotterTemplatePickerDialog(
    cutReferences: List<CutReference>,
    audit: CutLibraryPlottingAudit,
    currentSelection: PlotTemplateSelection,
    favoriteKeys: Set<String>,
    recentKeys: List<String>,
    onToggleFavorite: (String) -> Unit,
    onSelectBuiltIn: (BuiltInOutlineTemplate) -> Unit,
    onSelectCut: (CutReference) -> Unit,
    onSelectClassicSideProfile: (CutReference) -> Unit = onSelectCut,
    onSelectPair: (VerifiedCutTemplatePair) -> Unit,
    onImportCustomDiagram: () -> Unit,
    onSelectSavedCustomFile: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val presentation = remember(context) { CutPresentationPrefs.read(context) }
    val hasArchive = audit.compatibleCount > 0

    var searchQuery by remember { mutableStateOf("") }
    // MA-001: Default filter is All Archive Cuts in Private Edition; Built-In in Standard Edition
    var activeFilter by remember(hasArchive) {
        mutableStateOf(if (hasArchive) TemplatePickerFilter.AllArchive else TemplatePickerFilter.BuiltIn)
    }
    var outlineFilter by remember { mutableStateOf<Outline?>(null) }
    var culetFilter by remember { mutableStateOf<VerifiedCuletSize?>(null) }
    var tableBandFilter by remember { mutableStateOf<VerifiedTableBand?>(null) }
    var sortMode by remember { mutableStateOf(TemplatePickerSort.NameAsc) }
    var browserLayout by remember { mutableStateOf(TemplateBrowserLayout.Detailed) }
    var showSecondaryFilters by remember { mutableStateOf(false) }
    var previewTarget by remember { mutableStateOf<PreviewTemplateTarget?>(null) }

    val customFiles = remember(context) { InclusionPlotterStore.listCustomDiagramFiles(context) }
    val cutsById = remember(cutReferences) { cutReferences.associateBy { it.id } }
    val compatibleCuts = remember(cutReferences) {
        cutReferences.filter { InclusionPlotterEngine.evaluateCutCompatibility(it).compatible }
    }
    val availableOutlines = remember(compatibleCuts) {
        compatibleCuts.map { it.family }.distinct().filter { it != Outline.Custom }.sortedBy { it.name }
    }
    val verifiedCuletsPresent = remember(compatibleCuts) {
        compatibleCuts.map { InclusionPlotterEngine.verifiedCuletSize(it) }
            .distinct()
            .sortedBy { it.ordinal }
    }

    val normQuery = InclusionPlotterEngine.normalizeSearch(searchQuery)
    val hasActiveSecondaryFilter = outlineFilter != null || culetFilter != null || tableBandFilter != null || searchQuery.isNotBlank()

    fun clearAllFilters() {
        searchQuery = ""
        outlineFilter = null
        culetFilter = null
        tableBandFilter = null
    }

    val filteredBuiltIn = remember(normQuery, activeFilter, favoriteKeys, recentKeys, sortMode) {
        val raw = InclusionPlotterEngine.BUILT_IN_TEMPLATES.filter { tpl ->
            val key = "builtin:${tpl.id}"
            val filterMatch = when (activeFilter) {
                TemplatePickerFilter.BuiltIn -> true
                TemplatePickerFilter.Historic -> tpl.isHistorical
                TemplatePickerFilter.Favorites -> key in favoriteKeys
                TemplatePickerFilter.Recent -> key in recentKeys
                else -> false
            }
            if (!filterMatch) return@filter false
            if (normQuery.isBlank()) true
            else "${tpl.label} ${tpl.shapeGroup} ${tpl.description}".lowercase().contains(normQuery)
        }
        when (sortMode) {
            TemplatePickerSort.NameAsc -> raw.sortedBy { it.label.lowercase() }
            TemplatePickerSort.NameDesc -> raw.sortedByDescending { it.label.lowercase() }
            TemplatePickerSort.Shape -> raw.sortedBy { it.shapeGroup.lowercase() }
            TemplatePickerSort.TablePct -> raw
        }
    }

    val filteredPairs = remember(audit, normQuery, activeFilter, outlineFilter, culetFilter, tableBandFilter, favoriteKeys, recentKeys, sortMode) {
        if (activeFilter !in setOf(
                TemplatePickerFilter.Paired,
                TemplatePickerFilter.Historic,
                TemplatePickerFilter.Favorites,
                TemplatePickerFilter.Recent,
            )
        ) {
            emptyList()
        } else {
            val raw = audit.verifiedPairs.filter { pair ->
                val key = "pair:${pair.pairId}"
                val filterMatch = when (activeFilter) {
                    TemplatePickerFilter.Paired -> true
                    TemplatePickerFilter.Historic -> pair.isHistoric
                    TemplatePickerFilter.Favorites -> key in favoriteKeys
                    TemplatePickerFilter.Recent -> key in recentKeys
                    else -> false
                }
                if (!filterMatch) return@filter false
                if (outlineFilter != null && pair.family != outlineFilter) return@filter false
                if (culetFilter != null && pair.culetSize != culetFilter) return@filter false
                if (tableBandFilter != null && InclusionPlotterEngine.verifiedTableBand(pair.tablePercent) != tableBandFilter) return@filter false
                if (normQuery.isBlank()) true
                else "${pair.displayTitle} ${pair.family.name} ${pair.group} ${pair.cuttingStyle.orEmpty()} ${pair.culetSize.label}"
                    .lowercase()
                    .contains(normQuery)
            }
            when (sortMode) {
                TemplatePickerSort.NameAsc -> raw.sortedBy { it.displayTitle.lowercase() }
                TemplatePickerSort.NameDesc -> raw.sortedByDescending { it.displayTitle.lowercase() }
                TemplatePickerSort.Shape -> raw.sortedWith(compareBy<VerifiedCutTemplatePair> { it.family.name }.thenBy { it.displayTitle.lowercase() })
                TemplatePickerSort.TablePct -> raw.sortedBy { it.tablePercent ?: 999 }
            }
        }
    }

    val filteredCuts = remember(compatibleCuts, normQuery, activeFilter, outlineFilter, culetFilter, tableBandFilter, favoriteKeys, recentKeys, sortMode) {
        if (activeFilter in setOf(TemplatePickerFilter.BuiltIn, TemplatePickerFilter.Paired, TemplatePickerFilter.Custom)) {
            emptyList()
        } else {
            val raw = compatibleCuts.filter { cut ->
                val view = cut.illustrations.firstOrNull()?.view ?: CutView.Unknown
                val key = "cut:${cut.id}"
                val filterMatch = when (activeFilter) {
                    TemplatePickerFilter.AllArchive -> true
                    TemplatePickerFilter.Classic -> cut.isClassicIllustration
                    TemplatePickerFilter.ClassicSide -> cut.isClassicIllustration && cut.sideProfileIllustration != null
                    TemplatePickerFilter.Crown -> view == CutView.Crown
                    TemplatePickerFilter.Pavilion -> view == CutView.Pavilion
                    TemplatePickerFilter.Combined -> view == CutView.Combined
                    TemplatePickerFilter.Historic -> cut.isHistoricCategory
                    TemplatePickerFilter.Favorites -> key in favoriteKeys
                    TemplatePickerFilter.Recent -> key in recentKeys
                    else -> false
                }
                if (!filterMatch) return@filter false
                if (outlineFilter != null && cut.family != outlineFilter) return@filter false
                if (culetFilter != null && InclusionPlotterEngine.verifiedCuletSize(cut) != culetFilter) return@filter false
                if (tableBandFilter != null && InclusionPlotterEngine.verifiedTableBand(cut.tablePercent) != tableBandFilter) return@filter false
                if (normQuery.isBlank()) true else cut.matches(normQuery)
            }
            val sorted = when (sortMode) {
                TemplatePickerSort.NameAsc -> raw.sortedBy { it.displayName.lowercase() }
                TemplatePickerSort.NameDesc -> raw.sortedByDescending { it.displayName.lowercase() }
                TemplatePickerSort.Shape -> raw.sortedWith(compareBy<CutReference> { it.family.name }.thenBy { it.displayName.lowercase() })
                TemplatePickerSort.TablePct -> raw.sortedBy { it.tablePercent ?: 999 }
            }
            sorted.take(250)
        }
    }

    val totalShown = filteredBuiltIn.size + filteredPairs.size + filteredCuts.size +
        if (activeFilter == TemplatePickerFilter.Custom) customFiles.size else 0

    // Full-Screen Template Preview Dialog (renders BOTH Crown & Pavilion for pairs!)
    previewTarget?.let { target ->
        TemplateFullScreenPreviewDialog(
            target = target,
            presentation = presentation,
            isDark = isDark,
            onSelect = { useSide ->
                when (target) {
                    is PreviewTemplateTarget.BuiltIn -> onSelectBuiltIn(target.tpl)
                    is PreviewTemplateTarget.Cut -> if (useSide && target.cut.isClassicIllustration && target.cut.sideProfileIllustration != null) {
                        onSelectClassicSideProfile(target.cut)
                    } else {
                        onSelectCut(target.cut)
                    }
                    is PreviewTemplateTarget.PairTarget -> onSelectPair(target.pair)
                }
                previewTarget = null
            },
            onDismiss = { previewTarget = null },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Select Plotting Template", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (hasArchive) {
                                "${audit.compatibleCount} archive cuts (${audit.compatibleCombinedCount} Combined · ${audit.verifiedPairs.size} Paired C+P) · ${InclusionPlotterEngine.BUILT_IN_TEMPLATES.size} Built-In"
                            } else {
                                "${InclusionPlotterEngine.BUILT_IN_TEMPLATES.size} Authorized Built-In Templates + Custom Local Import"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                // Search + Clear
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search full cut name, shape, culet, table %, historic style...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(onClick = { searchQuery = "" }) { Text("Clear") }
                        }
                    },
                )

                // MA-001 Exact Category Order chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TemplatePickerFilter.entries.forEach { f ->
                        val enabled = when (f) {
                            TemplatePickerFilter.Classic -> audit.classicCompatibleCount > 0
                            TemplatePickerFilter.ClassicSide -> audit.classicSideProfileCount > 0
                            TemplatePickerFilter.Favorites,
                            TemplatePickerFilter.Historic,
                            TemplatePickerFilter.Recent,
                            TemplatePickerFilter.BuiltIn,
                            TemplatePickerFilter.Custom -> true
                            else -> hasArchive
                        }
                        if (enabled) {
                            val badgeCount = when (f) {
                                TemplatePickerFilter.AllArchive -> audit.compatibleCount
                                TemplatePickerFilter.Classic -> audit.classicCompatibleCount
                                TemplatePickerFilter.ClassicSide -> audit.classicSideProfileCount
                                TemplatePickerFilter.Favorites -> favoriteKeys.size
                                TemplatePickerFilter.Combined -> audit.compatibleCombinedCount
                                TemplatePickerFilter.Crown -> audit.compatibleCrownCount
                                TemplatePickerFilter.Pavilion -> audit.compatiblePavilionCount
                                TemplatePickerFilter.Paired -> audit.verifiedPairs.size
                                TemplatePickerFilter.BuiltIn -> InclusionPlotterEngine.BUILT_IN_TEMPLATES.size
                                TemplatePickerFilter.Custom -> customFiles.size
                                TemplatePickerFilter.Recent -> recentKeys.size
                                TemplatePickerFilter.Historic -> null
                            }
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = {
                                    Text(
                                        if (badgeCount != null) "${f.label} ($badgeCount)" else f.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }

                // Layout, Sort, Secondary Filters toggle & Clear Filters bar
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TemplateBrowserLayout.entries.forEach { lay ->
                        FilterChip(
                            selected = browserLayout == lay,
                            onClick = { browserLayout = lay },
                            label = { Text(lay.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    AssistChip(
                        onClick = {
                            val vals = TemplatePickerSort.entries
                            sortMode = vals[(sortMode.ordinal + 1) % vals.size]
                        },
                        label = { Text("Sort: ${sortMode.label}", style = MaterialTheme.typography.labelSmall) },
                    )
                    if (hasArchive && activeFilter !in setOf(TemplatePickerFilter.BuiltIn, TemplatePickerFilter.Custom)) {
                        FilterChip(
                            selected = showSecondaryFilters || outlineFilter != null || culetFilter != null || tableBandFilter != null,
                            onClick = { showSecondaryFilters = !showSecondaryFilters },
                            label = { Text("Shape / Culet / Table %", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    if (hasActiveSecondaryFilter) {
                        TextButton(onClick = ::clearAllFilters) {
                            Text("Clear Filters", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Secondary Verified Metadata Filters (Shape, Culet Size, Table %)
                if (showSecondaryFilters && hasArchive && activeFilter !in setOf(TemplatePickerFilter.BuiltIn, TemplatePickerFilter.Custom)) {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Shape", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = outlineFilter == null, onClick = { outlineFilter = null }, label = { Text("All", style = MaterialTheme.typography.labelSmall) })
                                availableOutlines.forEach { out ->
                                    FilterChip(
                                        selected = outlineFilter == out,
                                        onClick = { outlineFilter = if (outlineFilter == out) null else out },
                                        label = { Text(out.name, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            Text("Verified Culet Size (Unknown remains Unknown)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = culetFilter == null, onClick = { culetFilter = null }, label = { Text("All", style = MaterialTheme.typography.labelSmall) })
                                verifiedCuletsPresent.forEach { c ->
                                    FilterChip(
                                        selected = culetFilter == c,
                                        onClick = { culetFilter = if (culetFilter == c) null else c },
                                        label = { Text(c.label, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            Text("Verified Table %", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = tableBandFilter == null, onClick = { tableBandFilter = null }, label = { Text("All", style = MaterialTheme.typography.labelSmall) })
                                VerifiedTableBand.entries.forEach { tb ->
                                    FilterChip(
                                        selected = tableBandFilter == tb,
                                        onClick = { tableBandFilter = if (tableBandFilter == tb) null else tb },
                                        label = { Text(tb.label, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    "Showing $totalShown matching template(s) · Tap any item to load or Preview for full-screen inspection",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Results list / grid
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Custom tab: Import action + previously imported local custom diagrams
                    if (activeFilter == TemplatePickerFilter.Custom) {
                        item {
                            FilledTonalButton(
                                onClick = onImportCustomDiagram,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Import Custom Diagram Image (Offline Local Copy)")
                            }
                        }
                        if (customFiles.isEmpty()) {
                            item {
                                Text(
                                    "No custom diagrams imported yet. Tap the button above to import any local PNG, JPG, or WebP faceting outline offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        } else {
                            items(customFiles, key = { "cust_$it" }) { fname ->
                                OutlinedCard(onClick = { onSelectSavedCustomFile(fname) }, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(fname, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("Saved Local Custom Diagram", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { onSelectSavedCustomFile(fname) }) { Text("Use") }
                                    }
                                }
                            }
                        }
                    }

                    // Built-In Public Templates (both Crown & Pavilion previews)
                    if (filteredBuiltIn.isNotEmpty()) {
                        items(filteredBuiltIn, key = { "bi_${it.id}" }) { tpl ->
                            val favKey = "builtin:${tpl.id}"
                            val selected = currentSelection.source == PlotTemplateSource.BuiltIn &&
                                currentSelection.builtInId == tpl.id
                            OutlinedCard(
                                onClick = { onSelectBuiltIn(tpl) },
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val thumbSize = if (browserLayout == TemplateBrowserLayout.Compact) 48.dp else 64.dp
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        BuiltInOutlineThumbnail(tpl.id, isDark, Modifier.size(thumbSize), isPavilion = false)
                                        if (browserLayout != TemplateBrowserLayout.Compact) {
                                            BuiltInOutlineThumbnail(tpl.id, isDark, Modifier.size(thumbSize), isPavilion = true)
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(tpl.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Built-In Crown & Pavilion · ${tpl.shapeGroup}${if (tpl.isHistorical) " · Historic" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (browserLayout == TemplateBrowserLayout.Detailed) {
                                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        IconButton(onClick = { onToggleFavorite(favKey) }, modifier = Modifier.size(36.dp)) {
                                            Icon(
                                                Icons.Filled.Star,
                                                contentDescription = "Favorite template",
                                                tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            )
                                        }
                                        TextButton(
                                            onClick = { previewTarget = PreviewTemplateTarget.BuiltIn(tpl) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        ) { Text("Preview", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                    }

                    // Paired Crown & Pavilion (renders BOTH Crown AND Pavilion thumbnails side-by-side!)
                    if (filteredPairs.isNotEmpty()) {
                        items(filteredPairs, key = { "pair_${it.pairId}" }) { pair ->
                            val favKey = "pair:${pair.pairId}"
                            val crownCut = cutsById[pair.crownCutId]
                            val pavCut = cutsById[pair.pavilionCutId]
                            val selected = currentSelection.isVerifiedPair &&
                                currentSelection.crownCutId == pair.crownCutId &&
                                currentSelection.pavilionCutId == pair.pavilionCutId
                            OutlinedCard(
                                onClick = { onSelectPair(pair) },
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val thumbSize = if (browserLayout == TemplateBrowserLayout.Compact) 52.dp else 68.dp
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (crownCut != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    CutArtworkView(crownCut, crownCut.illustrations.first(), presentation, Modifier.size(thumbSize), thumbnail = true)
                                                    Text("Crown", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            if (pavCut != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    CutArtworkView(pavCut, pavCut.illustrations.first(), presentation, Modifier.size(thumbSize), thumbnail = true)
                                                    Text("Pavilion", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(pair.displayTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                buildList {
                                                    add("Paired Crown & Pavilion (2 Files)")
                                                    add(pair.family.name)
                                                    pair.tablePercent?.let { add("Table $it%") }
                                                    if (pair.culetSize != VerifiedCuletSize.Unknown) add("Culet: ${pair.culetSize.label}")
                                                }.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            IconButton(onClick = { onToggleFavorite(favKey) }, modifier = Modifier.size(36.dp)) {
                                                Icon(
                                                    Icons.Filled.Star,
                                                    contentDescription = "Favorite pair",
                                                    tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                )
                                            }
                                            TextButton(
                                                onClick = { previewTarget = PreviewTemplateTarget.PairTarget(pair, crownCut, pavCut) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            ) { Text("Preview", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Individual Archive Cuts (Grid 2-column OR Compact/Detailed full-name cards!)
                    if (filteredCuts.isNotEmpty()) {
                        if (browserLayout == TemplateBrowserLayout.Grid) {
                            val rows = filteredCuts.chunked(2)
                            items(rows, key = { "grid_${it.first().id}" }) { rowCuts ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowCuts.forEach { cut ->
                                        val isSideTab = activeFilter == TemplatePickerFilter.ClassicSide && cut.sideProfileIllustration != null
                                        val ill = if (isSideTab) cut.sideProfileIllustration!! else cut.illustrations.first()
                                        val favKey = "cut:${cut.id}"
                                        OutlinedCard(
                                            onClick = { if (isSideTab) onSelectClassicSideProfile(cut) else onSelectCut(cut) },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                CutArtworkView(cut, ill, presentation, Modifier.size(84.dp), thumbnail = true)
                                                Text(cut.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    "${if (isSideTab) "Classic Side Profile" else ill.view.label} · ${cut.family.name}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    TextButton(
                                                        onClick = { previewTarget = PreviewTemplateTarget.Cut(cut, preferSideProfile = isSideTab) },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                    ) { Text("Preview", style = MaterialTheme.typography.labelSmall) }
                                                    IconButton(onClick = { onToggleFavorite(favKey) }, modifier = Modifier.size(28.dp)) {
                                                        Icon(
                                                            Icons.Filled.Star,
                                                            contentDescription = "Favorite cut",
                                                            tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (rowCuts.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(filteredCuts, key = { "cut_${it.id}" }) { cut ->
                                val isSideTab = activeFilter == TemplatePickerFilter.ClassicSide && cut.sideProfileIllustration != null
                                val favKey = "cut:${cut.id}"
                                val ill = if (isSideTab) cut.sideProfileIllustration!! else cut.illustrations.first()
                                val culet = InclusionPlotterEngine.verifiedCuletSize(cut)
                                val hasPair = ill.view != CutView.Combined && !cut.isClassicIllustration && audit.pairByCutId.containsKey(cut.id)
                                OutlinedCard(
                                    onClick = { if (isSideTab) onSelectClassicSideProfile(cut) else onSelectCut(cut) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        val thumbSize = if (browserLayout == TemplateBrowserLayout.Compact) 52.dp else 72.dp
                                        CutArtworkView(cut, ill, presentation, Modifier.size(thumbSize), thumbnail = true)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            // MA-001: Complete multiline display name (never truncated to 1 line!)
                                            Text(cut.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                buildList {
                                                    if (cut.isClassicIllustration) {
                                                        add(if (isSideTab) "Classic Side Profile" else "Classic Multi-View")
                                                        cut.series?.let { add(it) }
                                                    } else {
                                                        add(if (ill.view == CutView.Combined) "Combined (1 Artwork)" else ill.view.label)
                                                    }
                                                    add(cut.family.name)
                                                    cut.tablePercent?.let { add("Table $it%") }
                                                    if (culet != VerifiedCuletSize.Unknown) add("Culet: ${culet.label}")
                                                    if (hasPair) add("Pairs C+P")
                                                }.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasPair || cut.isClassicIllustration) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            IconButton(onClick = { onToggleFavorite(favKey) }, modifier = Modifier.size(36.dp)) {
                                                Icon(
                                                    Icons.Filled.Star,
                                                    contentDescription = "Favorite cut",
                                                    tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                )
                                            }
                                            TextButton(
                                                onClick = { previewTarget = PreviewTemplateTarget.Cut(cut, preferSideProfile = isSideTab) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            ) { Text("Preview", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (totalShown == 0 && activeFilter != TemplatePickerFilter.Custom) {
                        item {
                            Text(
                                "No templates match the current filter or search. Tap Clear Filters to view all available templates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateFullScreenPreviewDialog(
    target: PreviewTemplateTarget,
    presentation: CutPresentationState,
    isDark: Boolean,
    onSelect: (useSideProfile: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var previewSideProfile by remember(target) {
        mutableStateOf(target is PreviewTemplateTarget.Cut && target.preferSideProfile && target.cut.sideProfileIllustration != null)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).wrapContentHeight(),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (target) {
                    is PreviewTemplateTarget.BuiltIn -> {
                        Text(target.tpl.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BuiltInOutlineThumbnail(target.tpl.id, isDark, Modifier.size(148.dp), isPavilion = false)
                                Text("Crown View", style = MaterialTheme.typography.labelMedium)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BuiltInOutlineThumbnail(target.tpl.id, isDark, Modifier.size(148.dp), isPavilion = true)
                                Text("Pavilion View", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(target.tpl.description, style = MaterialTheme.typography.bodySmall)
                    }
                    is PreviewTemplateTarget.PairTarget -> {
                        Text(target.pair.displayTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Paired Crown & Pavilion (2 Matched Files) · ${target.pair.family.name}" +
                                (target.pair.tablePercent?.let { " · Table $it%" } ?: "") +
                                (if (target.pair.culetSize != VerifiedCuletSize.Unknown) " · Culet: ${target.pair.culetSize.label}" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            target.crown?.let { c ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CutArtworkView(c, c.illustrations.first(), presentation, Modifier.size(152.dp), thumbnail = false)
                                    Text("Crown", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            target.pav?.let { p ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CutArtworkView(p, p.illustrations.first(), presentation, Modifier.size(152.dp), thumbnail = false)
                                    Text("Pavilion", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    is PreviewTemplateTarget.Cut -> {
                        val sideIll = target.cut.sideProfileIllustration
                        val ill = if (previewSideProfile && sideIll != null) sideIll else target.cut.illustrations.first()
                        val culet = InclusionPlotterEngine.verifiedCuletSize(target.cut)
                        Text(target.cut.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${ill.view.label} · ${target.cut.family.name}" +
                                (target.cut.sourcePlate?.let { " · $it" } ?: "") +
                                (target.cut.tablePercent?.let { " · Table $it%" } ?: "") +
                                (if (culet != VerifiedCuletSize.Unknown) " · Culet: ${culet.label}" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (target.cut.isClassicIllustration && sideIll != null) {
                            ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                FilterChip(
                                    selected = !previewSideProfile,
                                    onClick = { previewSideProfile = false },
                                    label = { NoWrapLabel("Complete Multi-View") },
                                )
                                FilterChip(
                                    selected = previewSideProfile,
                                    onClick = { previewSideProfile = true },
                                    label = { NoWrapLabel("Side-Profile View") },
                                )
                            }
                        }
                        CutArtworkView(target.cut, ill, presentation, Modifier.size(260.dp), thumbnail = false)
                    }
                }
                ResponsiveActionRow(horizontalSpacing = 8.dp) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Cancel") }
                    Button(onClick = { onSelect(previewSideProfile) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        NoWrapLabel(if (previewSideProfile) "Use Side-Profile Template" else "Use This Template")
                    }
                }
            }
        }
    }
}

@Composable
internal fun BuiltInOutlineThumbnail(
    builtInId: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isPavilion: Boolean = false,
) {
    val lineColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E3A5F)
    val bgColor = if (isDark) Color(0xFF12161E) else Color(0xFFF3F6FA)
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            drawBuiltInOutlineCompose(
                builtInId = builtInId,
                isPavilion = isPavilion,
                lineColor = lineColor,
                strokePx = 1.4.dp.toPx(),
                boxOrigin = Offset.Zero,
                boxSize = min(size.width, size.height),
            )
        }
    }
}

internal fun DrawScope.drawBuiltInOutlineCompose(
    builtInId: String,
    isPavilion: Boolean,
    lineColor: Color,
    strokePx: Float,
    boxOrigin: Offset,
    boxSize: Float,
) {
    val cx = boxOrigin.x + boxSize / 2f
    val cy = boxOrigin.y + boxSize / 2f
    val r = boxSize * 0.42f
    val mainStroke = Stroke(strokePx)
    val fineStroke = Stroke(strokePx * 0.65f)
    val fineColor = lineColor.copy(alpha = 0.68f)

    when (builtInId) {
        "round_brilliant", "old_european" -> {
            val tr = if (builtInId == "old_european") r * 0.44f else r * 0.56f
            drawCircle(lineColor, radius = r, center = Offset(cx, cy), style = mainStroke)
            if (!isPavilion) {
                val oct = Path().apply {
                    for (i in 0 until 8) {
                        val a = i * PI / 4.0 + PI / 8.0
                        val x = cx + (cos(a) * tr).toFloat()
                        val y = cy + (sin(a) * tr).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(oct, fineColor, style = fineStroke)
            }
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                val innerR = if (isPavilion) (if (builtInId == "old_european") r * 0.08f else 0f) else tr * 0.92f
                drawLine(
                    fineColor,
                    Offset(cx + (cos(a) * innerR).toFloat(), cy + (sin(a) * innerR).toFloat()),
                    Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                    strokeWidth = strokePx * 0.6f,
                )
            }
            if (builtInId == "old_european" && isPavilion) {
                drawCircle(lineColor, radius = r * 0.08f, center = Offset(cx, cy), style = fineStroke)
            }
        }
        "oval", "cabochon" -> {
            val rx = r * 0.74f
            val ry = r * 0.95f
            drawOval(lineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = mainStroke)
            if (builtInId == "oval") {
                drawOval(fineColor, Offset(cx - rx * 0.56f, cy - ry * 0.56f), Size(rx * 1.12f, ry * 1.12f), style = fineStroke)
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    val inner = if (isPavilion) 0f else 0.56f
                    drawLine(
                        fineColor,
                        Offset(cx + (cos(a) * rx * inner).toFloat(), cy + (sin(a) * ry * inner).toFloat()),
                        Offset(cx + (cos(a) * rx).toFloat(), cy + (sin(a) * ry).toFloat()),
                        strokeWidth = strokePx * 0.55f,
                    )
                }
            }
        }
        "emerald", "radiant", "asscher" -> {
            val rx = if (builtInId == "asscher") r * 0.88f else r * 0.72f
            val ry = r * 0.94f
            val cut = rx * 0.24f
            fun oct(sx: Float, sy: Float, c: Float) = Path().apply {
                moveTo(cx - sx + c, cy - sy)
                lineTo(cx + sx - c, cy - sy)
                lineTo(cx + sx, cy - sy + c)
                lineTo(cx + sx, cy + sy - c)
                lineTo(cx + sx - c, cy + sy)
                lineTo(cx - sx + c, cy + sy)
                lineTo(cx - sx, cy + sy - c)
                lineTo(cx - sx, cy - sy + c)
                close()
            }
            drawPath(oct(rx, ry, cut), lineColor, style = mainStroke)
            drawPath(oct(rx * 0.78f, ry * 0.78f, cut * 0.78f), fineColor, style = fineStroke)
            drawPath(oct(rx * 0.56f, ry * 0.56f, cut * 0.56f), fineColor, style = fineStroke)
            if (isPavilion) {
                drawLine(fineColor, Offset(cx, cy - ry * 0.25f), Offset(cx, cy + ry * 0.25f), strokeWidth = strokePx * 0.7f)
            }
        }
        "cushion", "old_mine", "princess" -> {
            val rx = r * 0.84f
            val ry = r * 0.88f
            val corner = if (builtInId == "princess") 2f else rx * 0.34f
            drawRoundRect(lineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), CornerRadius(corner, corner), style = mainStroke)
            if (!isPavilion) {
                drawRoundRect(fineColor, Offset(cx - rx * 0.56f, cy - ry * 0.56f), Size(rx * 1.12f, ry * 1.12f), CornerRadius(corner * 0.5f, corner * 0.5f), style = fineStroke)
            }
            drawLine(fineColor, Offset(cx - rx, cy - ry), Offset(cx + rx, cy + ry), strokeWidth = strokePx * 0.55f)
            drawLine(fineColor, Offset(cx + rx, cy - ry), Offset(cx - rx, cy + ry), strokeWidth = strokePx * 0.55f)
            if (isPavilion) {
                drawLine(fineColor, Offset(cx, cy - ry), Offset(cx, cy + ry), strokeWidth = strokePx * 0.55f)
                drawLine(fineColor, Offset(cx - rx, cy), Offset(cx + rx, cy), strokeWidth = strokePx * 0.55f)
            }
        }
        "trillion" -> {
            val outer = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.90f, cy + r * 0.72f)
                lineTo(cx - r * 0.90f, cy + r * 0.72f)
                close()
            }
            val inner = Path().apply {
                moveTo(cx, cy - r * 0.48f)
                lineTo(cx + r * 0.48f, cy + r * 0.38f)
                lineTo(cx - r * 0.48f, cy + r * 0.38f)
                close()
            }
            drawPath(outer, lineColor, style = mainStroke)
            drawPath(inner, fineColor, style = fineStroke)
        }
        else -> {
            val p = Path().apply {
                when (builtInId) {
                    "marquise" -> {
                        moveTo(cx, cy - r)
                        quadraticTo(cx + r * 0.80f, cy, cx, cy + r)
                        quadraticTo(cx - r * 0.80f, cy, cx, cy - r)
                    }
                    "heart" -> {
                        moveTo(cx, cy + r * 0.88f)
                        cubicTo(cx - r * 1.05f, cy + r * 0.25f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.35f)
                        cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.05f, cy + r * 0.25f, cx, cy + r * 0.88f)
                    }
                    else -> {
                        moveTo(cx, cy - r * 0.96f)
                        cubicTo(cx + r * 0.45f, cy - r * 0.25f, cx + r * 0.85f, cy + r * 0.85f, cx, cy + r * 0.92f)
                        cubicTo(cx - r * 0.85f, cy + r * 0.85f, cx - r * 0.45f, cy - r * 0.25f, cx, cy - r * 0.96f)
                    }
                }
                close()
            }
            drawPath(p, lineColor, style = mainStroke)
        }
    }
}

@Composable
internal fun PlotComparisonDialog(
    left: UnifiedInclusionPlot,
    right: UnifiedInclusionPlot,
    onDismiss: () -> Unit,
) {
    val diff = remember(left, right) { InclusionPlotterEngine.comparePlots(left, right) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Compare Saved Plots", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(diff.leftTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        BuiltInOutlineThumbnail(left.template.builtInId, isDark, Modifier.size(64.dp))
                        Text("C: ${diff.leftCrownCount} · P: ${diff.leftPavilionCount}", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(diff.rightTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        BuiltInOutlineThumbnail(right.template.builtInId, isDark, Modifier.size(64.dp))
                        Text("C: ${diff.rightCrownCount} · P: ${diff.rightPavilionCount}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(
                            "Shared Characteristics (${diff.sharedSymbolTypes.size}): ${diff.sharedSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    item {
                        Text(
                            "Only in ${diff.leftTitle}: ${diff.onlyInLeftSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item {
                        Text(
                            "Only in ${diff.rightTitle}: ${diff.onlyInRightSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (diff.metadataNotes.isNotEmpty()) {
                        item {
                            HorizontalDivider()
                            Text("Metadata Differences", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        items(diff.metadataNotes) { note ->
                            Text("• $note", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
