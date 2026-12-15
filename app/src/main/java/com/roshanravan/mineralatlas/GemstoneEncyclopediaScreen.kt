package com.roshanravan.mineralatlas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class EncyclopediaTab(val label: String) {
    Browse("Encyclopedia"),
    Compare("Compare"),
    Care("Care & Durability"),
}

private fun encyclopediaRefs(dataset: GemstoneEncyclopediaDataset, sourceIds: List<String>): List<SourceReferenceDetail> {
    val refs = sourceIds.mapNotNull { dataset.sourcesById[it] }.ifEmpty { dataset.sources.take(1) }
    return refs.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = when (s.tier) {
                "owner_original" -> "Original field manual by Farshid Roshanravan"
                "standards_summary" -> "Verified international gemological nomenclature summary"
                else -> "Verified mineralogical and gemological optical/physical constants"
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GemstoneEncyclopediaScreen(
    initialQuery: String = "",
    repository: ScienceRepository? = null,
    onOpenMineralProfile: (Long) -> Unit = {},
    onOpenIdentify: (String) -> Unit = {},
    onOpenWeight: (String) -> Unit = {},
    onOpenCalibrated: (String) -> Unit = {},
    onOpenTradeColor: (String) -> Unit = {},
    onOpenKnowledgeMap: (String) -> Unit = {},
    onOpenPearlLab: () -> Unit = {},
    onOpenFancyDiamondLab: () -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { GemstoneEncyclopediaStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(EncyclopediaTab.Browse) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var groupFilter by rememberSaveable { mutableStateOf("All") }
    var colorFilter by rememberSaveable { mutableStateOf("All") }
    var opticFilter by rememberSaveable { mutableStateOf("All") }
    var riText by rememberSaveable { mutableStateOf("") }
    var sgText by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var selectedGemId by rememberSaveable { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(GemstoneEncyclopediaStore.loadFavorites(context)) }
    var compareIds by remember { mutableStateOf(listOf("gem_ruby", "gem_spinel", "gem_rubellite")) }
    var careFilter by rememberSaveable { mutableStateOf("All") }
    var showAddCompareDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:compare", ignoreCase = true) -> {
                activeTab = EncyclopediaTab.Compare
                val rest = q.substringAfter("|", "").trim()
                if (rest.isNotBlank()) {
                    val preset = dataset.comparisonPresets.firstOrNull {
                        it.id.equals(rest, ignoreCase = true) || it.title.contains(rest, ignoreCase = true)
                    }
                    if (preset != null) compareIds = preset.gemIds
                }
            }
            q.startsWith("subtool:care", ignoreCase = true) -> {
                activeTab = EncyclopediaTab.Care
            }
            else -> {
                val direct = dataset.findGem(q)
                if (direct != null) {
                    selectedGemId = direct.id
                    activeTab = EncyclopediaTab.Browse
                } else {
                    searchQuery = q
                    activeTab = EncyclopediaTab.Browse
                }
            }
        }
    }

    val selectedGem = selectedGemId?.let { dataset.gemsById[it] }
    if (selectedGem != null) {
        GemstoneMonographDialog(
            gem = selectedGem,
            dataset = dataset,
            repository = repository,
            isFavorite = selectedGem.id in favorites,
            isInCompare = selectedGem.id in compareIds,
            onToggleFavorite = { favorites = GemstoneEncyclopediaStore.toggleFavorite(context, selectedGem.id) },
            onToggleCompare = {
                compareIds = if (selectedGem.id in compareIds) {
                    compareIds - selectedGem.id
                } else {
                    (compareIds + selectedGem.id).distinct().take(4)
                }
            },
            onOpenMineralProfile = { mineralId ->
                selectedGemId = null
                onOpenMineralProfile(mineralId)
            },
            onOpenCompareTab = {
                if (selectedGem.id !in compareIds) {
                    compareIds = (compareIds + selectedGem.id).distinct().take(4)
                }
                selectedGemId = null
                activeTab = EncyclopediaTab.Compare
            },
            onOpenIdentify = {
                val color = selectedGem.colors.firstOrNull().orEmpty()
                selectedGemId = null
                onOpenIdentify(color)
            },
            onOpenWeight = {
                selectedGemId = null
                onOpenWeight(selectedGem.name)
            },
            onOpenCalibrated = {
                selectedGemId = null
                onOpenCalibrated(selectedGem.name)
            },
            onOpenTradeColor = { term ->
                selectedGemId = null
                onOpenTradeColor(term)
            },
            onOpenKnowledgeMap = { mapId ->
                selectedGemId = null
                onOpenKnowledgeMap(mapId)
            },
            onOpenPearlLab = {
                selectedGemId = null
                onOpenPearlLab()
            },
            onOpenFancyDiamondLab = {
                selectedGemId = null
                onOpenFancyDiamondLab()
            },
            onOpenDictionary = { term ->
                selectedGemId = null
                onOpenDictionary(term)
            },
            onDismiss = { selectedGemId = null },
        )
    }

    if (showAddCompareDialog) {
        var pickerQuery by remember { mutableStateOf("") }
        val candidates = remember(dataset, pickerQuery, compareIds) {
            GemstoneEncyclopediaEngine.filterGemstones(dataset, query = pickerQuery)
                .filterNot { it.id in compareIds }
        }
        AlertDialog(
            onDismissRequest = { showAddCompareDialog = false },
            title = { Text("Add Gemstone to Compare (max 4)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search gemstone name or species") },
                    )
                    Column(
                        Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        candidates.take(25).forEach { g ->
                            OutlinedCard(
                                onClick = {
                                    compareIds = (compareIds + g.id).distinct().take(4)
                                    showAddCompareDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Text("RI ${g.riDisplay} · SG ${g.sgDisplay} · ${g.opticCharacter}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddCompareDialog = false }) { Text("Close") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            EncyclopediaTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = {
                        val badge = if (tab == EncyclopediaTab.Compare) " (${compareIds.size})" else ""
                        Text("${tab.label}$badge", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                )
            }
        }

        when (activeTab) {
            EncyclopediaTab.Browse -> {
                val groups = listOf("All", "Corundum", "Beryl", "Diamond", "Chrysoberyl", "Spinel", "Tourmaline", "Garnet", "Topaz", "Quartz", "Opal", "Jade", "Zoisite", "Olivine", "Zircon", "Feldspar", "Organic", "Synthetic Reference")
                val colors = listOf("All", "Red", "Blue", "Green", "Yellow", "Pink", "Purple", "Orange", "Black", "Colorless")
                val optics = listOf("All", "Isotropic (SR)", "Doubly Refractive (DR)", "Aggregate (AGG)")
                val parsedRi = riText.trim().toDoubleOrNull()
                val parsedSg = sgText.trim().toDoubleOrNull()
                val filtered = remember(dataset, searchQuery, groupFilter, colorFilter, opticFilter, parsedRi, parsedSg, favoritesOnly, favorites) {
                    GemstoneEncyclopediaEngine.filterGemstones(
                        dataset = dataset,
                        query = searchQuery,
                        groupFilter = groupFilter,
                        colorFilter = colorFilter,
                        opticFilter = opticFilter,
                        targetRi = parsedRi,
                        targetSg = parsedSg,
                        favoritesOnly = favoritesOnly,
                        favoriteIds = favorites,
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Comprehensive Gemstone Encyclopedia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${dataset.gemstones.size} verified gemstone species, varieties & diagnostic benchmarks with RI/SG/DR filtering, side-by-side separation & bench care rules.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                ContextualSourceInfoIcon(encyclopediaRefs(dataset, listOf("min_constants", "roshanravan_ruby", "roshanravan_sapphire", "roshanravan_emerald")))
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Ruby, Paraíba, Tsavorite, Benitoite, 450 nm, silk...") },
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = riText,
                                onValueChange = { riText = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                label = { Text("RI (±0.025)") },
                                placeholder = { Text("e.g. 1.762") },
                            )
                            OutlinedTextField(
                                value = sgText,
                                onValueChange = { sgText = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                label = { Text("SG (±0.12)") },
                                placeholder = { Text("e.g. 4.00") },
                            )
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly }, label = { Text("Saved (${favorites.size})") })
                            groups.forEach { g ->
                                FilterChip(selected = groupFilter == g, onClick = { groupFilter = g }, label = { Text(g) })
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            optics.forEach { o ->
                                FilterChip(selected = opticFilter == o, onClick = { opticFilter = o }, label = { Text(o) })
                            }
                            colors.filter { it != "All" }.forEach { c ->
                                FilterChip(
                                    selected = colorFilter == c,
                                    onClick = { colorFilter = if (colorFilter == c) "All" else c },
                                    label = { Text(c) },
                                )
                            }
                        }
                    }
                    item {
                        AdaptiveHeaderActionRow(
                            title = "${filtered.size} of ${dataset.gemstones.size} gemstone profiles",
                            titleStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.primary),
                        ) {
                            if (searchQuery.isNotBlank() || groupFilter != "All" || colorFilter != "All" || opticFilter != "All" || riText.isNotBlank() || sgText.isNotBlank() || favoritesOnly) {
                                TextButton(onClick = {
                                    searchQuery = ""
                                    groupFilter = "All"
                                    colorFilter = "All"
                                    opticFilter = "All"
                                    riText = ""
                                    sgText = ""
                                    favoritesOnly = false
                                }) { NoWrapLabel("Reset Filters") }
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { gem ->
                        val isFav = gem.id in favorites
                        val isCmp = gem.id in compareIds
                        ElevatedCard(
                            onClick = { selectedGemId = gem.id },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(gem.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${gem.species} · ${gem.crystalSystem} · ${gem.opticCharacter}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = {
                                        compareIds = if (isCmp) compareIds - gem.id else (compareIds + gem.id).distinct().take(4)
                                    }) {
                                        Icon(
                                            if (isCmp) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = "Compare",
                                            tint = if (isCmp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { favorites = GemstoneEncyclopediaStore.toggleFavorite(context, gem.id) }) {
                                        Icon(
                                            if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Save gemstone",
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AssistChip(onClick = { selectedGemId = gem.id }, label = { Text("RI ${gem.riDisplay}") })
                                    AssistChip(onClick = { selectedGemId = gem.id }, label = { Text("SG ${gem.sgDisplay}") })
                                    AssistChip(onClick = { selectedGemId = gem.id }, label = { Text("Mohs ${gem.mohsDisplay}") })
                                    AssistChip(onClick = { selectedGemId = gem.id }, label = { Text(gem.clarityType) })
                                }
                                Text(gem.separationKeys, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            EncyclopediaTab.Compare -> {
                val comparedGems = remember(dataset, compareIds) { compareIds.mapNotNull { dataset.gemsById[it] } }
                val report = remember(comparedGems) { GemstoneEncyclopediaEngine.analyzeComparison(comparedGems) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("Curated Look-Alike Separation Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dataset.comparisonPresets.forEach { preset ->
                                FilterChip(
                                    selected = compareIds == preset.gemIds,
                                    onClick = { compareIds = preset.gemIds },
                                    label = { Text(preset.title) },
                                )
                            }
                        }
                    }
                    item {
                        AdaptiveHeaderActionRow(
                            title = "Selected (${comparedGems.size} / 4)",
                            titleStyle = MaterialTheme.typography.titleSmall,
                            titleFontWeight = FontWeight.SemiBold,
                        ) {
                            if (comparedGems.size < 4) {
                                FilledTonalButton(
                                    onClick = { showAddCompareDialog = true },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    NoWrapLabel("Add Gem")
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            comparedGems.forEach { g ->
                                InputChip(
                                    selected = true,
                                    onClick = { selectedGemId = g.id },
                                    label = { Text(g.name) },
                                    trailingIcon = {
                                        IconButton(onClick = { compareIds = compareIds - g.id }, modifier = Modifier.size(18.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove")
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (comparedGems.size >= 2) {
                        item {
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Diagnostic Separation Analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("• RI: ${report.riSeparationNote}", style = MaterialTheme.typography.bodySmall)
                                    Text("• SG: ${report.sgSeparationNote}", style = MaterialTheme.typography.bodySmall)
                                    Text("• Optics: ${report.opticSeparationNote}", style = MaterialTheme.typography.bodySmall)
                                    Text("• Durability: ${report.durabilityNote}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        val rows = listOf(
                            "Species / Formula" to { g: GemstoneProfile -> "${g.species}\n${g.formula}" },
                            "RI & DR" to { g: GemstoneProfile -> "${g.riDisplay}\nDR: ${g.dr}" },
                            "Optic Character" to { g: GemstoneProfile -> "${g.opticCharacter}\n${g.crystalSystem}" },
                            "Specific Gravity" to { g: GemstoneProfile -> g.sgDisplay },
                            "Mohs & Toughness" to { g: GemstoneProfile -> "Mohs ${g.mohsDisplay}\n${g.toughness}" },
                            "Cleavage" to { g: GemstoneProfile -> g.cleavage },
                            "Dispersion / Fire" to { g: GemstoneProfile -> g.dispersion },
                            "Pleochroism" to { g: GemstoneProfile -> g.pleochroism },
                            "UV Fluorescence" to { g: GemstoneProfile -> g.uvSummary },
                            "Spectrum" to { g: GemstoneProfile -> g.spectrumSummary },
                            "Key Inclusions" to { g: GemstoneProfile -> g.inclusions },
                            "Common Treatments" to { g: GemstoneProfile -> g.treatments.joinToString("; ") },
                            "Ultrasonic / Steam" to { g: GemstoneProfile -> "Ultrasonic: ${g.ultrasonic}\nSteam: ${g.steam}" },
                        )
                        items(rows) { (label, extractor) ->
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    comparedGems.forEach { g ->
                                        Column(Modifier.padding(vertical = 2.dp)) {
                                            Text(g.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text(extractor(g), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            EncyclopediaTab.Care -> {
                val modes = listOf("All", "Daily Rings", "Ultrasonic Forbidden", "Cleavage Risk", "Chemical / Acid Sensitive", "Light / Heat Sensitive")
                val careList = remember(dataset, careFilter) {
                    GemstoneEncyclopediaEngine.filterByCareSafety(dataset, careFilter)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Bench & Retail Care Advisor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Hardness (scratch resistance) does NOT equal toughness. Always verify absence of fracture fillings, surface coatings, and basal/prismatic cleavages before ultrasonic, steam, or torch work.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            modes.forEach { m ->
                                FilterChip(selected = careFilter == m, onClick = { careFilter = m }, label = { Text(m) })
                            }
                        }
                    }
                    item {
                        Text("${careList.size} gemstones in '$careFilter'", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    items(careList, key = { "care_${it.id}" }) { gem ->
                        OutlinedCard(onClick = { selectedGemId = gem.id }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(gem.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("Mohs ${gem.mohsDisplay}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("Wearability: ${gem.wearability}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Ultrasonic: ${gem.ultrasonic} · Steam: ${gem.steam}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (gem.isUltrasonicForbidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text("Thermal / Chemical: ${gem.thermalChemical}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GemstoneMonographDialog(
    gem: GemstoneProfile,
    dataset: GemstoneEncyclopediaDataset,
    repository: ScienceRepository?,
    isFavorite: Boolean,
    isInCompare: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleCompare: () -> Unit,
    onOpenMineralProfile: (Long) -> Unit,
    onOpenCompareTab: () -> Unit,
    onOpenIdentify: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenCalibrated: () -> Unit,
    onOpenTradeColor: (String) -> Unit,
    onOpenKnowledgeMap: (String) -> Unit,
    onOpenPearlLab: () -> Unit,
    onOpenFancyDiamondLab: () -> Unit,
    onOpenDictionary: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val mapping = remember(gem.id) { GemMineralRelationshipRegistry.mappingForGem(gem.id) }
    val subtitle = remember(gem.id) { GemMineralRelationshipRegistry.displaySubtitle(gem) }
    val resolvedMineralTargets by produceState<List<Pair<MineralTargetLink, Long>>>(emptyList(), repository, mapping) {
        value = if (repository == null || mapping == null || mapping.mineralLinks.isEmpty()) {
            emptyList()
        } else {
            mapping.mineralLinks.mapNotNull { link ->
                repository.exactMineralId(link.mineralName)?.let { mid -> link to mid }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(gem.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                ContextualSourceInfoIcon(encyclopediaRefs(dataset, gem.sourceIds))
                IconButton(onClick = onToggleFavorite) {
                    Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Save")
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (resolvedMineralTargets.isNotEmpty()) {
                    val primary = resolvedMineralTargets.first()
                    val secondary = resolvedMineralTargets.drop(1)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = mapping?.relationType?.label ?: "Mineralogy",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = { onOpenMineralProfile(primary.second) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "View Mineral Profile: ${primary.first.mineralName}",
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (secondary.isNotEmpty()) {
                                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                    secondary.forEach { (link, mid) ->
                                        AssistChip(
                                            onClick = { onOpenMineralProfile(mid) },
                                            label = { NoWrapLabel("${link.mineralName} (${link.role})") },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                MonographBlock("Optical & Physical Constants", listOf(
                    "Crystal System: ${gem.crystalSystem} · Optic Character: ${gem.opticCharacter}",
                    "Refractive Index: ${gem.riDisplay} · Birefringence (DR): ${gem.dr}",
                    "Specific Gravity: ${gem.sgDisplay} · Mohs Hardness: ${gem.mohsDisplay}",
                    "Cleavage: ${gem.cleavage} · Fracture: ${gem.fracture}",
                    "Toughness: ${gem.toughness} · Dispersion: ${gem.dispersion} · Luster: ${gem.luster}",
                    "Clarity Type: ${gem.clarityType}",
                ))
                MonographBlock("Color, Pleochroism & Spectroscopy", listOf(
                    "Colors: ${gem.colors.joinToString()}",
                    "Cause of Color / Chromophore: ${gem.chromophore}",
                    "Pleochroism: ${gem.pleochroism}",
                    "UV Fluorescence: ${gem.uvSummary}",
                    "Absorption Spectrum: ${gem.spectrumSummary}",
                ))
                MonographBlock("Inclusions, Separation & Look-Alikes", listOf(
                    "Diagnostic Inclusions: ${gem.inclusions}",
                    "Common Look-Alikes: ${gem.lookalikes.joinToString()}",
                    "Bench Separation Keys: ${gem.separationKeys}",
                ))
                MonographBlock("Origins & Treatments", listOf(
                    "Notable Localities: ${gem.localities.joinToString()}",
                    "Known Treatments / Enhancements: ${gem.treatments.joinToString("; ")}",
                ))
                MonographBlock("Care, Cleaning & Wearability", listOf(
                    "Wearability: ${gem.wearability}",
                    "Ultrasonic: ${gem.ultrasonic}",
                    "Steam: ${gem.steam}",
                    "Thermal & Chemical: ${gem.thermalChemical}",
                    "Bench Note: ${gem.careNotes}",
                ))
                if (gem.fieldChecklist.isNotEmpty()) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Field Evaluation Checklist (Farshid Roshanravan)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            gem.fieldChecklist.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = onOpenCompareTab, label = { Text(if (isInCompare) "View in Compare" else "Add & Compare") })
                    AssistChip(onClick = onOpenIdentify, label = { Text("Identify") })
                    AssistChip(onClick = onOpenWeight, label = { Text("Weight Est.") })
                    AssistChip(onClick = onOpenCalibrated, label = { Text("Calibrated Sizes") })
                    if (gem.tradeTermLink.isNotBlank()) {
                        AssistChip(onClick = { onOpenTradeColor(gem.tradeTermLink) }, label = { Text("Trade Color: ${gem.tradeTermLink}") })
                    }
                    if (gem.knowledgeMapLink.isNotBlank()) {
                        AssistChip(onClick = { onOpenKnowledgeMap(gem.knowledgeMapLink) }, label = { Text("Field Mind Map") })
                    }
                    if (gem.id == "gem_pearl_ref") {
                        AssistChip(onClick = onOpenPearlLab, label = { Text("Open Pearl Lab") })
                    }
                    if (gem.id == "gem_diamond") {
                        AssistChip(onClick = onOpenFancyDiamondLab, label = { Text("Fancy Diamond Lab") })
                    }
                    AssistChip(onClick = { onOpenDictionary(gem.species) }, label = { Text("Dictionary") })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun MonographBlock(title: String, lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        lines.forEach { line ->
            Text(line, style = MaterialTheme.typography.bodySmall)
        }
    }
}
