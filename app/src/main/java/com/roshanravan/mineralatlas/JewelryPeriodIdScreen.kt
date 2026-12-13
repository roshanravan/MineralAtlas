package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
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
import androidx.compose.ui.unit.dp

/**
 * Evidence-based Jewelry Period Identification Assistant UI (v0.7.4).
 * Supports multi-component / composite jewelry examination without invented probabilities.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JewelryPeriodIdScreen(
    onOpenPeriod: (String) -> Unit = {},
    onOpenCutLibrary: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val historyDataset = remember(context) { JewelryHistoryStore.loadDataset(context) }

    var activeComponent by rememberSaveable { mutableStateOf(JewelryComponentTag.Overall) }
    var observations by remember { mutableStateOf<List<ComponentObservation>>(emptyList()) }
    var hallmarksNote by rememberSaveable { mutableStateOf("") }
    var makersMarkObserved by rememberSaveable { mutableStateOf(false) }
    var provenanceNote by rememberSaveable { mutableStateOf("") }
    var activeSection by rememberSaveable { mutableStateOf("Metal") }

    val input = remember(observations, hallmarksNote, makersMarkObserved, provenanceNote) {
        PeriodExaminationInput(observations, hallmarksNote, makersMarkObserved, provenanceNote)
    }
    val results = remember(historyDataset, input) {
        JewelryPeriodIdEngine.evaluate(historyDataset, input, limit = 8)
    }

    fun toggleObservation(category: String, value: String) {
        val existing = observations.firstOrNull { it.category == category && it.value == value }
        observations = if (existing != null) {
            observations - existing
        } else {
            observations + ComponentObservation(
                component = if (category == "Alterations") JewelryComponentTag.Alterations else activeComponent,
                category = category,
                value = value,
            )
        }
    }

    val sections = listOf(
        "Metal" to JewelryPeriodIdEngine.METAL_OPTIONS,
        "Diamond Cut" to JewelryPeriodIdEngine.DIAMOND_CUT_OPTIONS,
        "Gemstone" to JewelryPeriodIdEngine.GEMSTONE_OPTIONS,
        "Setting" to JewelryPeriodIdEngine.SETTING_OPTIONS,
        "Manufacturing" to JewelryPeriodIdEngine.MANUFACTURING_OPTIONS,
        "Enameling" to JewelryPeriodIdEngine.ENAMEL_OPTIONS,
        "Motif" to JewelryPeriodIdEngine.MOTIF_OPTIONS,
        "Findings" to JewelryPeriodIdEngine.FINDING_OPTIONS,
        "Alterations" to JewelryPeriodIdEngine.ALTERATION_OPTIONS,
    )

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
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Evidence-Based Period Examination", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Record physical, metallurgical, gem-cut, setting, motif, clasp & repair observations by component. Returns transparent alignment, conflicts, revivals & composite-assembly alerts — never definitive authentication or invented percentages.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // Component Tag Selector (supports multi-period / married / composite jewelry!)
        item {
            Text("Tag new observations to component:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JewelryComponentTag.entries.forEach { tag ->
                    FilterChip(
                        selected = activeComponent == tag,
                        onClick = { activeComponent = tag },
                        label = { Text(tag.label) },
                    )
                }
            }
        }

        // Observation Category Tabs
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sections.forEach { (cat, _) ->
                    val count = observations.count { it.category == cat }
                    FilterChip(
                        selected = activeSection == cat,
                        onClick = { activeSection = cat },
                        label = { Text(if (count > 0) "$cat ($count)" else cat) },
                    )
                }
            }
        }

        // Active Category Observation Chips
        item {
            val opts = sections.firstOrNull { it.first == activeSection }?.second.orEmpty()
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$activeSection observations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        opts.forEach { opt ->
                            val selected = observations.any { it.category == activeSection && it.value == opt }
                            FilterChip(
                                selected = selected,
                                onClick = { toggleObservation(activeSection, opt) },
                                label = { Text(opt) },
                            )
                        }
                    }
                }
            }
        }

        // Hallmarks, Maker's Mark & Provenance Notes
        item {
            OutlinedTextField(
                value = hallmarksNote,
                onValueChange = { hallmarksNote = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hallmarks / assay stamps observed (e.g., 15ct, 625, dog's head, 750)") },
            )
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = makersMarkObserved, onCheckedChange = { makersMarkObserved = it })
                    Text("Maker's mark / signature observed", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                if (observations.isNotEmpty() || hallmarksNote.isNotBlank()) {
                    TextButton(
                        onClick = {
                            observations = emptyList()
                            hallmarksNote = ""
                            makersMarkObserved = false
                            provenanceNote = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Reset all") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = provenanceNote,
                onValueChange = { provenanceNote = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Provenance / box / paperwork notes (optional)") },
            )
        }

        // Active Recorded Observations Summary Chips
        if (observations.isNotEmpty()) {
            item {
                Text("Recorded observations (${observations.size})", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    observations.forEach { obs ->
                        InputChip(
                            selected = true,
                            onClick = { observations = observations - obs },
                            label = { Text("[${obs.component.label}] ${obs.value}") },
                        )
                    }
                }
            }
        }

        // Evaluation Results
        if (results.isNotEmpty()) {
            item {
                AdaptiveHeaderActionRow(
                    title = "Candidate Historical Periods (${results.size})",
                    titleStyle = MaterialTheme.typography.titleMedium,
                    titleFontWeight = FontWeight.SemiBold,
                ) {
                    TextButton(
                        onClick = {
                            val txt = JewelryPeriodIdEngine.formatExaminationSummary(input, results)
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("Jewelry Period Examination", txt))
                            Toast.makeText(context, "Examination summary copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Copy summary") }
                }
            }
            items(results, key = { it.period.id }) { res ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(res.period.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${res.period.dateDisplay} · ${res.period.regionGroup}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = when (res.alignmentTier) {
                                    PeriodAlignmentTier.Strong -> MaterialTheme.colorScheme.primaryContainer
                                    PeriodAlignmentTier.RevivalOrComposite -> MaterialTheme.colorScheme.tertiaryContainer
                                    PeriodAlignmentTier.Conflicting -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                            ) {
                                Text(
                                    res.alignmentTier.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Text("Supporting (${res.supporting.size}): ${res.supporting.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)

                        if (res.conflicting.isNotEmpty()) {
                            Text(
                                "Conflicting / Anachronisms: ${res.conflicting.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (res.potentialAlterations.isNotEmpty()) {
                            Text(
                                "Alterations / Composite Assembly: ${res.potentialAlterations.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                        if (res.possibleRevivals.isNotEmpty()) {
                            Text("Possible Revivals: ${res.possibleRevivals.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (res.overlaps.isNotEmpty()) {
                            Text("Historical Overlaps: ${res.overlaps.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (res.missingEvidence.isNotEmpty()) {
                            Text(
                                "Missing Evidence: ${res.missingEvidence.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (res.recommendedChecks.isNotEmpty()) {
                            Text(
                                "Recommended Examination: ${res.recommendedChecks.first()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { onOpenPeriod(res.period.name) }) { Text("Open in History Atlas") }
                            res.period.diamondCuts.firstOrNull()?.takeIf { !it.contains("Rarely", true) }?.let { cut ->
                                OutlinedButton(onClick = { onOpenCutLibrary(cut.substringBefore("(").trim()) }) {
                                    Text("Inspect ${cut.substringBefore("(").trim()}")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(
                        "Select two or more observed traits above (e.g., Platinum + Calibré channel + Baguette cut, or Silver-topped gold + Closed-back foil + Old Mine Cut) to evaluate candidate historical periods.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
