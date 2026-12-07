package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class TreatmentsTab(val label: String) {
    Decoder("Code Decoder"),
    EmeraldFillers("Emerald Fillers"),
    Separation("Separation ID"),
    Synthetics("Synthetics & Simulants"),
}

private fun treatmentRefs(dataset: TreatmentsSyntheticsDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original publication by Farshid Roshanravan" else "Verified gemological enhancement & separation summary",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TreatmentsSyntheticsScreen(
    initialQuery: String = "",
    onOpenEncyclopedia: (String) -> Unit = {},
    onOpenKnowledgeMap: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { TreatmentsSyntheticsStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(TreatmentsTab.Decoder) }
    var codeQuery by rememberSaveable { mutableStateOf("") }
    var gemstoneName by rememberSaveable { mutableStateOf("Ruby") }
    var selectedCodes by remember { mutableStateOf(setOf("H")) }
    var copiedNotice by remember { mutableStateOf(false) }

    var selectedClues by remember { mutableStateOf(setOf<String>()) }
    var targetGemFilter by rememberSaveable { mutableStateOf("All") }

    var synQuery by rememberSaveable { mutableStateOf("") }
    var synCategory by rememberSaveable { mutableStateOf("All") }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:emerald", ignoreCase = true) || q.contains("opticon", true) || q.contains("cedarwood", true) || q.contains("emerald filler", true) -> {
                activeTab = TreatmentsTab.EmeraldFillers
            }
            q.startsWith("subtool:separation", ignoreCase = true) || q.contains("striae", true) || q.contains("separate", true) -> {
                activeTab = TreatmentsTab.Separation
            }
            q.startsWith("subtool:synthetics", ignoreCase = true) || q.contains("synthetic", true) || q.contains("simulant", true) || q.contains("doublet", true) -> {
                activeTab = TreatmentsTab.Synthetics
                if (!q.startsWith("subtool:", true)) synQuery = q
            }
            else -> {
                codeQuery = q
                activeTab = TreatmentsTab.Decoder
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            TreatmentsTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            TreatmentsTab.Decoder -> {
                val filteredCodes = remember(dataset, codeQuery) { TreatmentsSyntheticsEngine.filterCodes(dataset, codeQuery) }
                val disclosure = remember(dataset, gemstoneName, selectedCodes) {
                    TreatmentsSyntheticsEngine.buildDisclosure(dataset, gemstoneName, selectedCodes)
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
                                    Text("AGTA / CIBJO / LMHC Code Decoder & Disclosure Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Tap codes below to decode stability, care alerts, and compose compliant disclosure phrasing.", style = MaterialTheme.typography.bodySmall)
                                }
                                ContextualSourceInfoIcon(treatmentRefs(dataset))
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = gemstoneName,
                            onValueChange = { gemstoneName = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Gemstone for disclosure draft (e.g., Ruby, Emerald, Sapphire)") },
                        )
                    }
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = if (disclosure.specialCareRequired) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (disclosure.specialCareRequired) "Disclosure Draft · SPECIAL CARE" else "Disclosure Draft",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    TextButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Disclosure", disclosure.disclosureText))
                                        copiedNotice = true
                                    }) {
                                        Text(if (copiedNotice) "Copied" else "Copy")
                                    }
                                }
                                Text(disclosure.disclosureText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = codeQuery,
                            onValueChange = { codeQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Filter codes (H, F, CE, U, HPHT, R, B, D, I, O, diffusion, glass)...") },
                        )
                    }
                    items(filteredCodes, key = { it.code }) { c ->
                        val active = c.code in selectedCodes
                        OutlinedCard(
                            onClick = {
                                copiedNotice = false
                                selectedCodes = if (active) selectedCodes - c.code else selectedCodes + c.code
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = if (active) CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else CardDefaults.outlinedCardColors(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${c.code} — ${c.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(c.system, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(c.meaning, style = MaterialTheme.typography.bodySmall)
                                Text("Common Gems: ${c.commonGems.joinToString()}", style = MaterialTheme.typography.labelSmall)
                                Text("Stability: ${c.stability}", style = MaterialTheme.typography.bodySmall)
                                Text("Care: ${c.careWarning}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            TreatmentsTab.EmeraldFillers -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Emerald Clarity-Filler Triage (2025 Dealer Guide)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Compares Untreated, Cedarwood Oil, Mineral Oil, Opticon, Hardened Epoxy (ExCel/Permasafe), and Dyed Fillers across RI match, flash effects, UV, reversibility & care.", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(onClick = { onOpenKnowledgeMap("kmap_dealer_s_guide_to_emerald_fillers_2025") }, label = { Text("Open Emerald Fillers Mind Map") })
                                    AssistChip(onClick = { onOpenEncyclopedia("gem_emerald") }, label = { Text("Emerald Profile") })
                                }
                            }
                        }
                    }
                    items(dataset.emeraldFillers, key = { it.id }) { ef ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ef.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(ef.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Refractive Index: ${ef.refractiveIndex}", style = MaterialTheme.typography.bodySmall)
                                Text("Flash Effect: ${ef.flashEffect}", style = MaterialTheme.typography.bodySmall)
                                Text("UV Reaction: ${ef.uvReaction}", style = MaterialTheme.typography.bodySmall)
                                Text("Stability: ${ef.stability}", style = MaterialTheme.typography.bodySmall)
                                Text("Reversibility: ${ef.reversibility}", style = MaterialTheme.typography.bodySmall)
                                Text("Market & Disclosure: ${ef.marketImpact}", style = MaterialTheme.typography.bodySmall)
                                Text("Care: ${ef.careGuidance}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            TreatmentsTab.Separation -> {
                val targetGems = listOf("All", "Ruby", "Sapphire", "Emerald", "Diamond", "Spinel", "Opal", "Alexandrite")
                val hits = remember(dataset, selectedClues, targetGemFilter) {
                    TreatmentsSyntheticsEngine.evaluateSeparation(dataset, selectedClues, targetGemFilter)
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
                                Text("Natural vs. Synthetic vs. Simulant Separation Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(TreatmentsSyntheticsEngine.SCIENTIFIC_GUARDRAIL_NOTICE, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            targetGems.forEach { tg ->
                                FilterChip(selected = targetGemFilter == tg, onClick = { targetGemFilter = tg }, label = { Text(tg) })
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Select Observed Clues (${selectedClues.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (selectedClues.isNotEmpty()) {
                                TextButton(onClick = { selectedClues = emptySet() }) { Text("Clear Clues") }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dataset.diagnosticClues.forEach { clue ->
                                val picked = clue.id in selectedClues
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedClues = if (picked) selectedClues - clue.id else selectedClues + clue.id
                                    },
                                    label = { Text(clue.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            if (selectedClues.isEmpty()) "Showing ${hits.size} diagnostic profiles (select observed clues above)" else "${hits.size} aligned synthetic/simulant candidates",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(hits, key = { "sep_${it.entry.id}" }) { hit ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(hit.entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${hit.entry.category} · Imitates: ${hit.entry.imitatedGem}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(hit.alignmentTier, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                if (hit.matchedClues.isNotEmpty()) {
                                    Text("Matched Clues: ${hit.matchedClues.joinToString()}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Bench Checks: ${hit.entry.benchTests}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Lab Referral: ${hit.entry.labReferralRequired}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hit.requiresAdvancedLab) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            TreatmentsTab.Synthetics -> {
                val categories = listOf("All", "Melt", "Solution", "HPHT", "CVD", "Simulant", "Assembled", "Composite")
                val filtered = remember(dataset, synQuery, synCategory) {
                    TreatmentsSyntheticsEngine.filterSynthetics(dataset, synQuery, synCategory)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = synQuery,
                            onValueChange = { synQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Verneuil, Flux, Hydrothermal, CVD, HPHT, Moissanite, GTD...") },
                        )
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { cat ->
                                FilterChip(selected = synCategory == cat, onClick = { synCategory = cat }, label = { Text(cat) })
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { s ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${s.category} · Imitates: ${s.imitatedGem}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Key Diagnostics: ${s.keyDiagnostics}", style = MaterialTheme.typography.bodySmall)
                                Text("Bench Tests: ${s.benchTests}", style = MaterialTheme.typography.bodySmall)
                                Text("Lab Verification: ${s.labReferralRequired}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(onClick = { onOpenDictionary(s.name.substringBefore("(").trim()) }, label = { Text("Dictionary") })
                                    if (s.name.contains("Diamond", true)) {
                                        AssistChip(onClick = { onOpenKnowledgeMap("kmap_lab_grown_diamond_strategies_2025") }, label = { Text("LGD Mind Map") })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
