package com.roshanravan.mineralatlas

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class TradeColorTab(val label: String) {
    Terms("Trade Terms"),
    LabMatrix("Lab Criteria"),
    Ethics("Ethics & Rules"),
}

private fun tradeColorRefs(dataset: TradeColorDataset, sourceIds: List<String>): List<SourceReferenceDetail> {
    val refs = sourceIds.mapNotNull { dataset.sourcesById[it] }.ifEmpty { dataset.sources.take(1) }
    return refs.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original publication by Farshid Roshanravan" else "Verified gemological laboratory & standards summary",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TradeColorScreen(
    initialQuery: String = "",
    onOpenColorLab: () -> Unit = {},
    onOpenFancyDiamondLab: (String) -> Unit = {},
    onOpenPearlLab: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
    onOpenKnowledgeMap: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { TradeColorStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(TradeColorTab.Terms) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var speciesFilter by rememberSaveable { mutableStateOf("All") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var selectedTermId by rememberSaveable { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(TradeColorStore.loadFavorites(context)) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        val direct = dataset.findTerm(q)
        if (direct != null) {
            selectedTermId = direct.id
            activeTab = TradeColorTab.Terms
        } else {
            searchQuery = q
            activeTab = TradeColorTab.Terms
        }
    }

    val selectedTerm = selectedTermId?.let { dataset.termsById[it] }
    if (selectedTerm != null) {
        TradeColorDetailDialog(
            term = selectedTerm,
            dataset = dataset,
            isFavorite = selectedTerm.id in favorites,
            onToggleFavorite = { favorites = TradeColorStore.toggleFavorite(context, selectedTerm.id) },
            onOpenCanonical = { type, id ->
                selectedTermId = null
                when (type) {
                    "ColorReference" -> onOpenColorLab()
                    "FancyDiamondLab" -> onOpenFancyDiamondLab(id)
                    "PearlLab" -> onOpenPearlLab(id)
                    "KnowledgeMaps" -> onOpenKnowledgeMap(id)
                    else -> onOpenDictionary(id)
                }
            },
            onOpenDictionary = { q ->
                selectedTermId = null
                onOpenDictionary(q)
            },
            onDismiss = { selectedTermId = null },
        )
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            TradeColorTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            TradeColorTab.Terms -> {
                val speciesChips = listOf("All", "Corundum", "Tourmaline", "Garnet", "Beryl", "Spinel", "Jadeite", "Topaz", "Pearl", "Diamond")
                val filtered = remember(dataset, searchQuery, speciesFilter, favoritesOnly, favorites) {
                    TradeColorEngine.filterTerms(dataset, searchQuery, speciesFilter, favoritesOnly, favorites)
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
                                    Text("Scientific Guardrail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(TradeColorEngine.SCIENTIFIC_GUARDRAIL_NOTICE, style = MaterialTheme.typography.bodySmall)
                                }
                                ContextualSourceInfoIcon(tradeColorRefs(dataset, listOf("roshanravan_gct")))
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Pigeon's Blood, Royal Blue, Padparadscha, Paraíba...") },
                        )
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly }, label = { Text("Saved (${favorites.size})") })
                            speciesChips.forEach { sp ->
                                FilterChip(selected = speciesFilter == sp, onClick = { speciesFilter = sp }, label = { Text(sp) })
                            }
                        }
                    }
                    item {
                        AdaptiveHeaderActionRow(
                            title = if (filtered.size == 1) "1 documented term" else "${filtered.size} documented trade terms",
                            titleStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.primary),
                        ) {
                            TextButton(onClick = { onOpenKnowledgeMap("kmap_gemstone_color_terms") }) {
                                NoWrapLabel("Open Mind Map")
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { term ->
                        val isFav = term.id in favorites
                        OutlinedCard(onClick = { selectedTermId = term.id }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(term.term, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${term.gemstoneSpecies} · ${term.standardizationStatus}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = { favorites = TradeColorStore.toggleFavorite(context, term.id) }) {
                                        Icon(
                                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Bookmark term",
                                        )
                                    }
                                }
                                Text(term.scientificDescription, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Origin Limit: ${term.originLimitations}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            TradeColorTab.LabMatrix -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text("Major Gemological Laboratory Criteria", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "How international laboratories diverge on trade color terminology, heating eligibility, and geographic origin separation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(dataset.labPolicies, key = { it.lab }) { policy ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(policy.lab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(policy.stance, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Heating / Treatments: ${policy.unheatedRequired}", style = MaterialTheme.typography.bodySmall)
                                Text("Origin Separation: ${policy.originRule}", style = MaterialTheme.typography.bodySmall)
                                Text("Notes: ${policy.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            TradeColorTab.Ethics -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Ethical Debates & Standardization", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            ContextualSourceInfoIcon(tradeColorRefs(dataset, listOf("roshanravan_gct")))
                        }
                    }
                    items(dataset.ethicalGuidance, key = { it.title }) { sec ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(sec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                sec.points.forEach { pt ->
                                    Text("• $pt", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onOpenColorLab) { Text("Hue, Tone & Saturation") }
                            OutlinedButton(onClick = { onOpenFancyDiamondLab("") }) { Text("Fancy Color Diamond Lab") }
                            OutlinedButton(onClick = { onOpenPearlLab("subtool:color") }) { Text("Pearl Color Lab") }
                            OutlinedButton(onClick = { onOpenKnowledgeMap("kmap_gemstone_color_terms") }) { Text("Trade Color Mind Map") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TradeColorDetailDialog(
    term: TradeColorTerm,
    dataset: TradeColorDataset,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenCanonical: (String, String) -> Unit,
    onOpenDictionary: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(term.term, style = MaterialTheme.typography.titleLarge)
                    Text("${term.gemstoneSpecies} · ${term.standardizationStatus}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                ContextualSourceInfoIcon(tradeColorRefs(dataset, term.sourceIds))
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable
                fun Block(heading: String, body: String) {
                    Text(heading, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(body, style = MaterialTheme.typography.bodySmall)
                }

                Block("1. Commercial Usage", term.commercialUsage)
                Block("2. Scientific Description", term.scientificDescription)
                Block("3. Historical Usage", term.historicalUsage)
                Text("4. Laboratory-Specific Criteria", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                term.labCriteria.forEach { (lab, rule) ->
                    Text("• $lab: $rule", style = MaterialTheme.typography.bodySmall)
                }
                Block("5. Geographic Associations", term.geographicAssociations)
                Block("6. Origin Implications & Limitations", term.originLimitations)
                Block("7. Treatment Considerations", term.treatmentConsiderations)
                Block("8. Laboratory vs. Trade Conventions", term.labVsTradeDifferences)

                val termSummary = buildString {
                    appendLine("${term.term} (${term.gemstoneSpecies} · ${term.standardizationStatus})")
                    appendLine("Scientific: ${term.scientificDescription}")
                    appendLine("Commercial: ${term.commercialUsage}")
                    term.labCriteria.forEach { (lab, rule) -> appendLine("- $lab: $rule") }
                    appendLine("Origin Limitations: ${term.originLimitations}")
                    append("Treatments: ${term.treatmentConsiderations}")
                }.trim()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CopyValue(termSummary, "Copy Term Summary")
                    if (term.canonicalLinkType != null && term.canonicalLinkId != null) {
                        OutlinedButton(onClick = { onOpenCanonical(term.canonicalLinkType, term.canonicalLinkId) }) {
                            Text("Open Related Lab")
                        }
                    }
                    OutlinedButton(onClick = { onOpenDictionary(term.gemstoneSpecies.substringBefore("(").trim()) }) {
                        Text("Open in Dictionary")
                    }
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
