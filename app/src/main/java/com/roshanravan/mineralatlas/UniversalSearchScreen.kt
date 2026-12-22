package com.roshanravan.mineralatlas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class UniversalFilterTab(val label: String) {
    All("All"),
    Gemstones("Gemstone Profiles"),
    Mineralogy("Mineralogy"),
    Dictionary("Dictionary"),
    Tools("Tools & Labs"),
    Diamonds("Diamonds & Cuts"),
    Pearls("Pearls"),
    History("Jewelry History"),
    Maps("Knowledge Maps"),
    Help("Help & Guides"),
    Publications("Publications"),
}

private data class UnifiedGemSearchRow(
    val gem: GemstoneProfile,
    val relationNote: String? = null,
)

private data class UnifiedMineralSearchRow(
    val mineral: MineralSummary,
    val reason: String? = null,
    val isSecondaryMatch: Boolean = false,
)

/**
 * Shared Universal Search Trigger Bar placed consistently across Discover, Gemology, and Tools.
 */
@Composable
internal fun UniversalSearchBarTrigger(
    placeholder: String = "Find any tool, gem, calculator or term...",
    onClick: () -> Unit,
) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = "Universal Tool Finder", tint = MaterialTheme.colorScheme.primary)
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Unified, offline-first Universal Tool Finder & Atlas Search screen.
 * Replaces ad-hoc search while preserving and expanding all Atlas Search capabilities.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UniversalSearchScreen(
    repository: ScienceRepository,
    pinnedTools: List<Toolkit>,
    homePinnedIds: Set<String> = emptySet(),
    homePinCatalog: List<HomePinEntry> = emptyList(),
    onToggleHomePin: (String) -> Unit = {},
    onMineral: (Long) -> Unit,
    onReference: (String) -> Unit,
    onAtlas: () -> Unit,
    onOpenMineralogy: () -> Unit = {},
    onCollection: () -> Unit = {},
    onTool: (Toolkit, String) -> Unit,
    onIdentify: (IdentifyMode, String?) -> Unit,
    onAboutSection: (AboutSection) -> Unit,
    activeRole: UserRole = UserRole.ALL_TOOLS,
    onSelectRole: (UserRole) -> Unit = {},
) {
    val context = LocalContext.current
    val isPrivateEdition = remember(repository) { repository.gemPropertyAtlas is AtlasData.Ready }
    val diamondLab = remember(context) { FancyDiamondStore.loadDataset(context) }
    val pearlLab = remember(context) { PearlStore.loadDataset(context) }
    val historyAtlas = remember(context) { JewelryHistoryStore.loadDataset(context) }
    val knowledgeMaps = remember(context) { KnowledgeMapStore.loadDataset(context) }
    val tradeColors = remember(context) { TradeColorStore.loadDataset(context) }
    val gemEncyclopedia = remember(context) { GemstoneEncyclopediaStore.loadDataset(context) }
    val portfolio = remember(context) { loadCreatorPortfolio(context) }
    val cutManifest by produceState<List<CutReference>>(emptyList(), context) {
        value = withContext(Dispatchers.IO) { runCatching { loadCutManifest(context) }.getOrDefault(emptyList()) }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(UniversalFilterTab.All) }
    var recentSearches by remember { mutableStateOf(UniversalSearchStore.loadRecentSearches(context)) }
    var launchCounts by remember { mutableStateOf(UniversalSearchStore.loadLaunchCounts(context)) }

    val text = query.trim()

    fun launchDestination(dest: UniversalDestination, featureId: String? = null) {
        if (text.length >= 2) {
            recentSearches = UniversalSearchStore.recordSearch(context, text)
        }
        if (featureId != null) {
            launchCounts = UniversalSearchStore.recordFeatureLaunch(context, featureId)
        }
        when (dest) {
            is UniversalDestination.Tool -> {
                val toolkit = Toolkit.entries.firstOrNull { it.name == dest.toolkitName } ?: return
                val payload = when {
                    !dest.subtoolId.isNullOrBlank() && !dest.prefillQuery.isNullOrBlank() ->
                        "${dest.subtoolId}|${dest.prefillQuery}"
                    !dest.subtoolId.isNullOrBlank() -> dest.subtoolId
                    else -> dest.prefillQuery.orEmpty()
                }
                onTool(toolkit, payload)
            }
            is UniversalDestination.Identify -> {
                val mode = IdentifyMode.entries.firstOrNull { it.name == dest.modeName } ?: IdentifyMode.Gemology
                onIdentify(mode, dest.prefillColor)
            }
            UniversalDestination.GemPropertyAtlas -> onAtlas()
            UniversalDestination.Mineralogy -> onOpenMineralogy()
            UniversalDestination.Collection -> onCollection()
            is UniversalDestination.AboutTarget -> {
                val section = AboutSection.entries.firstOrNull { it.name == dest.sectionName } ?: AboutSection.AboutMineralAtlas
                onAboutSection(section)
            }
        }
    }

    val frequentFeatures = remember(launchCounts, isPrivateEdition) {
        UniversalSearchStore.frequentFeatures(context, isPrivateEdition, limit = 5)
    }

    val featureHits = remember(text, isPrivateEdition, launchCounts, activeFilter, activeRole) {
        if (text.isEmpty()) emptyList()
        else {
            val catFilter = when (activeFilter) {
                UniversalFilterTab.Publications -> FeatureCategory.PUBLICATIONS
                else -> null
            }
            val raw = UniversalSearchEngine.searchFeatures(
                rawQuery = text,
                isPrivateEdition = isPrivateEdition,
                categoryFilter = catFilter,
                launchCounts = launchCounts,
                limit = 16,
                activeRole = activeRole,
            )
            when (activeFilter) {
                UniversalFilterTab.All, UniversalFilterTab.Tools -> raw
                UniversalFilterTab.Diamonds -> raw.filter { it.feature.id.startsWith("lab.fancy_diamond") || it.feature.id == "ref.cut_library" || it.feature.id == "history.cut_evolution" }
                UniversalFilterTab.Pearls -> raw.filter { it.feature.id.startsWith("lab.pearl") }
                UniversalFilterTab.History -> raw.filter { it.feature.category == FeatureCategory.JEWELRY_HISTORY }
                UniversalFilterTab.Maps -> raw.filter { it.feature.category == FeatureCategory.KNOWLEDGE_MAPS }
                UniversalFilterTab.Publications -> raw
                else -> emptyList()
            }
        }
    }

    val directMinerals by produceState<List<MineralMatch>>(emptyList(), repository, text, activeFilter) {
        value = if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Mineralogy && activeFilter != UniversalFilterTab.Gemstones)) {
            emptyList()
        } else {
            repository.search(text).orEmpty().take(18)
        }
    }

    val dictionary by produceState<List<DictionaryHit>>(emptyList(), repository, text, activeFilter) {
        value = if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Dictionary)) {
            emptyList()
        } else {
            repository.dictionary.page(DictionaryQuery(text), size = 8).rows
        }
    }
    val dictionaryNavigation = LocalDictionaryNavigation.current

    val foundationRefs = remember(text, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Mineralogy)) emptyList()
        else repository.foundation.search(text).take(6)
    }

    val diamondHits = remember(text, diamondLab, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Diamonds)) emptyList()
        else buildList {
            diamondLab.hues.filter { it.name.contains(text, true) }.take(4).forEach {
                add("Fancy Hue · ${it.name}" to it.name)
            }
            diamondLab.notableDiamonds.filter { it.name.contains(text, true) || it.giaColorGrade.contains(text, true) }.take(4).forEach {
                add("Notable Diamond · ${it.name}" to it.name)
            }
            diamondLab.diamondTypes.filter { it.typeCode.contains(text, true) || it.impurityStructure.contains(text, true) }.take(3).forEach {
                add("Diamond Type · ${it.typeCode}" to it.typeCode)
            }
            diamondLab.colorCauses.filter { it.name.contains(text, true) || it.defectCode.contains(text, true) }.take(3).forEach {
                add("Color Cause · ${it.name}" to it.defectCode)
            }
            diamondLab.terminology.filter { it.term.contains(text, true) }.take(3).forEach {
                add("Diamond Term · ${it.term}" to it.term)
            }
        }.distinctBy { it.first }.take(8)
    }

    val cutHits = remember(text, cutManifest, activeFilter) {
        if (text.length < 2 || cutManifest.isEmpty() || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Diamonds)) emptyList()
        else cutManifest
            .asSequence()
            .filter { it.matches(text) }
            .distinctBy { it.cuttingStyle?.takeIf(String::isNotBlank) ?: it.cleanTitle }
            .take(5)
            .toList()
    }

    val pearlHits = remember(text, pearlLab, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Pearls)) emptyList()
        else buildList {
            pearlLab.species.filter { it.commonType.contains(text, true) || it.scientificName.contains(text, true) }.take(4).forEach {
                add("Pearl Species · ${it.commonType}" to "subtool:encyclopedia|${it.commonType}")
            }
            pearlLab.shapes.filter { it.name.contains(text, true) }.take(3).forEach {
                add("Pearl Shape · ${it.name}" to "subtool:color|${it.name}")
            }
            pearlLab.treatmentsTesting.filter { it.name.contains(text, true) }.take(3).forEach {
                add("Pearl ID & Treatment · ${it.name}" to "subtool:id|${it.name}")
            }
            pearlLab.terminology.filter { it.term.contains(text, true) }.take(3).forEach {
                add("Pearl Term · ${it.term}" to "subtool:terminology|${it.term}")
            }
        }.distinctBy { it.first }.take(8)
    }

    val historyHits = remember(text, historyAtlas, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.History)) emptyList()
        else buildList {
            JewelryHistoryEngine.filterPeriods(historyAtlas, HistoryFilterState(query = text)).take(5).forEach { p ->
                add(Triple("Jewelry Period · ${p.dateDisplay}", p.name, p.name))
            }
            JewelryHistoryEngine.filterHouses(historyAtlas, text).take(3).forEach { h ->
                add(Triple("Jewelry House · ${h.country}", h.name, "subtool:houses|${h.name}"))
            }
        }
    }

    val mapNodeHits = remember(text, knowledgeMaps, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Maps)) emptyList()
        else KnowledgeMapEngine.searchAcrossMaps(knowledgeMaps, text, limit = 6)
    }

    val tradeColorHits = remember(text, tradeColors, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Dictionary && activeFilter != UniversalFilterTab.Tools)) emptyList()
        else TradeColorEngine.filterTerms(tradeColors, query = text).take(5)
    }

    val directGemHits = remember(text, gemEncyclopedia, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Gemstones && activeFilter != UniversalFilterTab.Mineralogy && activeFilter != UniversalFilterTab.Tools)) emptyList()
        else GemstoneEncyclopediaEngine.filterGemstones(gemEncyclopedia, query = text).take(8)
    }

    val unifiedGemHits = remember(directGemHits, directMinerals, gemEncyclopedia, activeFilter) {
        if (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Gemstones) {
            emptyList()
        } else {
            val out = mutableListOf<UnifiedGemSearchRow>()
            val seen = linkedSetOf<String>()
            directGemHits.forEach { gem ->
                if (seen.add(gem.id)) out.add(UnifiedGemSearchRow(gem, relationNote = null))
            }
            // Add related gemstone profiles for direct mineral species name matches (e.g., "Corundum" -> Ruby, Sapphire)
            directMinerals
                .filter { it.group == MatchGroup.Names }
                .take(4)
                .forEach { match ->
                    GemMineralRelationshipRegistry.relatedGemstonesForMineral(match.mineral.name, gemEncyclopedia)
                        .forEach { rel ->
                            if (seen.add(rel.gem.id)) {
                                out.add(
                                    UnifiedGemSearchRow(
                                        gem = rel.gem,
                                        relationNote = "Related gemstone profile · ${rel.roleLabel} (${match.mineral.name})",
                                    ),
                                )
                            }
                        }
                }
            out.take(10)
        }
    }

    val relatedMineralsFromGems by produceState<List<UnifiedMineralSearchRow>>(emptyList(), repository, directGemHits, activeFilter) {
        value = if (directGemHits.isEmpty() || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Mineralogy)) {
            emptyList()
        } else {
            GemMineralRelationshipRegistry.relatedMineralsForGemstones(directGemHits.take(4))
                .mapNotNull { (mineralName, explanation) ->
                    val mid = repository.exactMineralId(mineralName) ?: return@mapNotNull null
                    val summary = repository.search(mineralName)
                        ?.firstOrNull { it.mineral.id == mid }
                        ?.mineral
                        ?: MineralSummary(mid, mineralName, null, null)
                    UnifiedMineralSearchRow(mineral = summary, reason = explanation, isSecondaryMatch = false)
                }
        }
    }

    val unifiedMineralHits = remember(directMinerals, relatedMineralsFromGems, activeFilter) {
        if (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Mineralogy) {
            emptyList()
        } else {
            val seenIds = linkedSetOf<Long>()
            val directNames = mutableListOf<UnifiedMineralSearchRow>()
            val relatedFromGems = mutableListOf<UnifiedMineralSearchRow>()
            val secondaryMatches = mutableListOf<UnifiedMineralSearchRow>()

            // 1. Direct mineral name & variety matches first (never outranked by secondary classification hits)
            directMinerals.filter { it.group == MatchGroup.Names }.forEach { match ->
                if (seenIds.add(match.mineral.id)) {
                    directNames.add(UnifiedMineralSearchRow(match.mineral, match.reason, isSecondaryMatch = false))
                }
            }
            // 2. Verified related mineral species for matched gemstone profiles (e.g., "Ruby" -> Corundum)
            relatedMineralsFromGems.forEach { rel ->
                if (seenIds.add(rel.mineral.id)) {
                    relatedFromGems.add(rel)
                }
            }
            // 3. Secondary formula / group / classification / locality matches
            directMinerals.filter { it.group != MatchGroup.Names }.forEach { match ->
                if (seenIds.add(match.mineral.id)) {
                    secondaryMatches.add(UnifiedMineralSearchRow(match.mineral, match.reason, isSecondaryMatch = true))
                }
            }
            (directNames + relatedFromGems + secondaryMatches).take(14)
        }
    }

    val helpHits = remember(text, activeFilter) {
        if (text.length < 2 || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Help)) emptyList()
        else HelpSearchEngine.search(text, limit = 6)
    }

    val publicationHits = remember(text, portfolio, activeFilter) {
        if (text.length < 2 || portfolio == null || (activeFilter != UniversalFilterTab.All && activeFilter != UniversalFilterTab.Publications)) emptyList()
        else buildList {
            portfolio.publications.filter { it.matches(text) }.take(5).forEach {
                add(Triple("Publication", it.title, AboutSection.ResearchPublications))
            }
            portfolio.mindMaps.filter { it.matches(text) }.take(4).forEach {
                add(Triple("Mind Map", it.title, AboutSection.EducationalMindMaps))
            }
        }
    }

    val resolvedHomePins = remember(homePinnedIds, homePinCatalog) {
        homePinCatalog.filter { it.id in homePinnedIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search tools, calculators, gems, cuts & terms") },
                placeholder = { Text("Try \"8x6 oval sapphire\" or \"how many pearls in a necklace\"") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserRole.entries.forEach { role ->
                    FilterChip(
                        selected = activeRole == role,
                        onClick = { onSelectRole(role) },
                        label = { NoWrapLabel(role.label) },
                    )
                }
            }
        }

        if (text.isEmpty()) {
            // ── Zero-Query Discovery State ──────────────────────────────────
            item {
                Text("Try searching by intent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeatureRegistry.quickSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { query = suggestion },
                            label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            if (recentSearches.isNotEmpty()) {
                item {
                    AdaptiveHeaderActionRow(
                        title = "Recent searches",
                        titleStyle = MaterialTheme.typography.titleSmall,
                        titleFontWeight = FontWeight.SemiBold,
                    ) {
                        TextButton(onClick = { recentSearches = UniversalSearchStore.clearRecentSearches(context) }) {
                            NoWrapLabel("Clear history")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentSearches.forEach { recent ->
                            AssistChip(
                                onClick = { query = recent },
                                label = { Text(recent, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }

            if (frequentFeatures.isNotEmpty()) {
                item { Text("Frequently used tools", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                items(frequentFeatures, key = { "freq-${it.id}" }) { feat ->
                    OutlinedCard(onClick = { launchDestination(feat.destination, feat.id) }, modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(feat.displayName) },
                            supportingContent = { Text(feat.description, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            overlineContent = { Text(feat.category.label) },
                            trailingContent = {
                                PinToggleIconButton(
                                    isPinned = feat.id in homePinnedIds,
                                    label = feat.displayName,
                                    onToggle = { onToggleHomePin(feat.id) },
                                )
                            },
                        )
                    }
                }
            }

            if (resolvedHomePins.isNotEmpty()) {
                item { Text("Discover Pinned Tools", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                item {
                    ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                        resolvedHomePins.forEach { entry ->
                            ElevatedAssistChip(
                                onClick = { launchDestination(entry.destination, entry.id) },
                                label = { NoWrapLabel(entry.displayName) },
                            )
                        }
                    }
                }
            }

            if (pinnedTools.isNotEmpty()) {
                item { Text("Workspace pinned tools", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                item {
                    ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                        pinnedTools.forEach { tool ->
                            ElevatedAssistChip(
                                onClick = {
                                    UniversalSearchStore.recordToolkitLaunch(context, tool)
                                    onTool(tool, "")
                                },
                                label = { NoWrapLabel(tool.label) },
                            )
                        }
                    }
                }
            }
        } else {
            // ── Active Query Category Filters ───────────────────────────────
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UniversalFilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeFilter == tab,
                            onClick = { activeFilter = tab },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }

            // ── 1. Gemstone Profiles (Direct + Related Mineral Varieties) ───
            if (unifiedGemHits.isNotEmpty()) {
                item { Text("Gemstone Profiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(unifiedGemHits, key = { "enc-${it.gem.id}" }) { row ->
                    val gem = row.gem
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.GemstoneEncyclopedia, gem.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = {
                                Text(
                                    row.relationNote ?: "Gemstone Profile · ${GemMineralRelationshipRegistry.displaySubtitle(gem)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            headlineContent = { Text(gem.name) },
                            supportingContent = {
                                Text(
                                    "RI ${gem.riDisplay} · SG ${gem.sgDisplay} · ${gem.separationKeys}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }

            // ── 2. Mineralogy (Mineral Encyclopedia + Related Species) ─────
            if (unifiedMineralHits.isNotEmpty()) {
                item { Text("Mineralogy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(unifiedMineralHits, key = { "min-${it.mineral.id}" }) { row ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onMineral(row.mineral.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = {
                                Text(
                                    if (row.isSecondaryMatch) "Mineralogy · Secondary match" else "Mineralogy · Mineral Encyclopedia",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            headlineContent = { Text(row.mineral.name) },
                            supportingContent = {
                                val detail = listOfNotNull(
                                    row.mineral.formula?.takeIf(String::isNotBlank),
                                    row.reason?.takeIf(String::isNotBlank),
                                ).joinToString(" · ")
                                if (detail.isNotBlank()) {
                                    Text(detail, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            },
                        )
                    }
                }
            }

            // ── 3. Dictionary Entries ───────────────────────────────────────
            if (dictionary.isNotEmpty()) {
                item { Text("Dictionary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(dictionary, key = { "dict-${it.id}" }) { entry ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            dictionaryNavigation(entry)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Gem & Mineral Dictionary") },
                            headlineContent = { Text(entry.title) },
                        )
                    }
                }
            }

            // ── 4. Tools & References (FeatureRegistry + Intent + Soft Role Prioritization) ──
            if (featureHits.isNotEmpty()) {
                val (prioritizedHits, otherHits) = UniversalSearchEngine.partitionByRole(featureHits, activeRole)
                item {
                    Text(
                        if (activeRole != UserRole.ALL_TOOLS && prioritizedHits.isNotEmpty()) {
                            "Tools & References · Prioritized for ${activeRole.label}"
                        } else {
                            "Tools & References"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                items(prioritizedHits, key = { "feat-prio-${it.feature.id}" }) { hit ->
                    val related = remember(hit.feature.id, isPrivateEdition) {
                        FeatureRegistry.relatedFeatures(hit.feature.id, isPrivateEdition).take(3)
                    }
                    ElevatedCard(
                        onClick = { launchDestination(hit.resolvedDestination, hit.feature.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    hit.feature.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                PinToggleIconButton(
                                    isPinned = hit.feature.id in homePinnedIds,
                                    label = hit.feature.displayName,
                                    onToggle = { onToggleHomePin(hit.feature.id) },
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    hit.feature.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                hit.feature.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                hit.matchReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (related.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    related.forEach { rel ->
                                        AssistChip(
                                            onClick = { launchDestination(rel.destination, rel.id) },
                                            label = { Text("Related: ${rel.displayName}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (otherHits.isNotEmpty()) {
                    item(key = "feat-other-divider") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HorizontalDivider(Modifier.weight(1f))
                            Text(
                                "Other Categories",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(Modifier.weight(1f))
                        }
                    }
                    items(otherHits, key = { "feat-other-${it.feature.id}" }) { hit ->
                        val related = remember(hit.feature.id, isPrivateEdition) {
                            FeatureRegistry.relatedFeatures(hit.feature.id, isPrivateEdition).take(3)
                        }
                        OutlinedCard(
                            onClick = { launchDestination(hit.resolvedDestination, hit.feature.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        hit.feature.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    PinToggleIconButton(
                                        isPinned = hit.feature.id in homePinnedIds,
                                        label = hit.feature.displayName,
                                        onToggle = { onToggleHomePin(hit.feature.id) },
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        hit.feature.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    hit.feature.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    hit.matchReason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (related.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 4.dp),
                                    ) {
                                        related.forEach { rel ->
                                            AssistChip(
                                                onClick = { launchDestination(rel.destination, rel.id) },
                                                label = { Text("Related: ${rel.displayName}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Diamond Cuts & Fancy Color Diamond Lab Entities ─────────────
            if (cutHits.isNotEmpty()) {
                item { Text("Diamond shapes & cuts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(cutHits, key = { "cut-${it.id}" }) { cut ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.CutLibrary, cut.cuttingStyle?.takeIf(String::isNotBlank) ?: cut.cleanTitle)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Diamond Cut · ${cut.family.name}") },
                            headlineContent = { Text(cut.cuttingStyle?.takeIf(String::isNotBlank) ?: cut.cleanTitle) },
                            supportingContent = {
                                val tPct = cut.tablePercent?.let { "Table ${it}%" } ?: cut.illustrations.firstOrNull()?.view?.label.orEmpty()
                                Text(tPct)
                            },
                        )
                    }
                }
            }

            if (diamondHits.isNotEmpty()) {
                item { Text("Fancy Color Diamond Lab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(diamondHits, key = { "dlab-${it.first}" }) { (label, target) ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.FancyDiamondLab, target)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Fancy Color Diamond Lab") },
                            headlineContent = { Text(label) },
                        )
                    }
                }
            }

            // ── Pearl Laboratory Entities ───────────────────────────────────
            if (pearlHits.isNotEmpty()) {
                item { Text("Pearl Laboratory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(pearlHits, key = { "plab-${it.first}" }) { (label, target) ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.PearlLab, target)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Pearl Laboratory") },
                            headlineContent = { Text(label) },
                        )
                    }
                }
            }

            // ── Trade Color Terminology Entities ────────────────────────────
            if (tradeColorHits.isNotEmpty()) {
                item { Text("Trade Color Terminology", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(tradeColorHits, key = { "tct-${it.id}" }) { term ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.TradeColorTerms, term.term)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Trade Color Term · ${term.gemstoneSpecies}") },
                            headlineContent = { Text(term.term) },
                            supportingContent = { Text(term.standardizationStatus, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            // ── Scientific Foundation References ────────────────────────────
            if (foundationRefs.isNotEmpty()) {
                item { Text("Scientific references", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(foundationRefs, key = { "fref-${it.id}" }) { ref ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onReference(ref.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Scientific Reference") },
                            headlineContent = { Text(ref.name) },
                        )
                    }
                }
            }

            // ── Jewelry History Atlas Entities ──────────────────────────────
            if (historyHits.isNotEmpty()) {
                item { Text("Jewelry History Atlas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(historyHits, key = { "hist-${it.first}-${it.second}" }) { (badge, title, target) ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.JewelryHistory, target)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text(badge) },
                            headlineContent = { Text(title) },
                        )
                    }
                }
            }

            // ── Interactive Knowledge Map Nodes ─────────────────────────────
            if (mapNodeHits.isNotEmpty()) {
                item { Text("Interactive Knowledge Maps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(mapNodeHits, key = { "kmap-${it.node.id}" }) { hit ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.KnowledgeMaps, "${hit.map.id}|${hit.node.label}")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Knowledge Map · ${hit.map.category}") },
                            headlineContent = { Text(hit.node.label) },
                            supportingContent = { Text(hit.map.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            // ── Offline Help & How-Do-I Guides ──────────────────────────────
            if (helpHits.isNotEmpty()) {
                item { Text("Help Center & How-To Guides", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(helpHits, key = { "help-${it.entry.featureId}" }) { hit ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onTool(Toolkit.HelpCenter, hit.entry.title)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text("Help Guide · ${hit.entry.category.label}") },
                            headlineContent = { Text(hit.entry.title) },
                            supportingContent = {
                                Text(
                                    hit.matchedQuestion?.let { "Answers: \"$it\" · ${hit.entry.briefSummary}" } ?: hit.entry.briefSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }

            // ── Publications & Mind Maps ────────────────────────────────────
            if (publicationHits.isNotEmpty()) {
                item { Text("Publications & mind maps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                items(publicationHits, key = { "pub-${it.first}-${it.second}" }) { (badge, title, section) ->
                    OutlinedCard(
                        onClick = {
                            recentSearches = UniversalSearchStore.recordSearch(context, text)
                            onAboutSection(section)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            overlineContent = { Text(badge) },
                            headlineContent = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            val nothingFound = unifiedGemHits.isEmpty() && unifiedMineralHits.isEmpty() && featureHits.isEmpty() && cutHits.isEmpty() && diamondHits.isEmpty() &&
                pearlHits.isEmpty() && historyHits.isEmpty() && mapNodeHits.isEmpty() && tradeColorHits.isEmpty() && dictionary.isEmpty() && foundationRefs.isEmpty() &&
                helpHits.isEmpty() && publicationHits.isEmpty()
            if (nothingFound) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No matching tools or scientific records.", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Try searching by task (e.g., \"calculate sapphire weight\", \"how many pearls in a necklace\", \"old mine\", or \"identify a blue stone\").",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
