package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant

/**
 * Interactive Trade Disclosure, Nomenclature & Misnomer Checker UI (Production020 Track C).
 * Enforces FTC 16 CFR Part 23 advisory scope + C08 treatment contradiction checks.
 */
@Composable
internal fun TradeDisclosureScreen(initialQuery: String = "") {
    val context = LocalContext.current
    var description by rememberSaveable { mutableStateOf(initialQuery) }
    var treatedState by rememberSaveable { mutableStateOf("Unknown") } // Unknown, Treated, Untreated
    var permanentState by rememberSaveable { mutableStateOf("Unknown") }
    var specialCare by rememberSaveable { mutableStateOf(false) }
    var nonMined by rememberSaveable { mutableStateOf(false) }
    var composite by rememberSaveable { mutableStateOf(false) }
    var imitationPearl by rememberSaveable { mutableStateOf(false) }
    var hollowGold by rememberSaveable { mutableStateOf(false) }
    var rhodiumPlated by rememberSaveable { mutableStateOf(false) }
    var vermeilClaim by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val input = DisclosureCheckInput(
        description = description,
        treated = when (treatedState) {
            "Treated" -> true
            "Untreated" -> false
            else -> null
        },
        treatmentPermanent = when (permanentState) {
            "Permanent" -> true
            "Not Permanent" -> false
            else -> null
        },
        specialCareRequired = if (specialCare) true else null,
        nonMinedOrSynthetic = nonMined,
        compositeOrAssembled = composite,
        imitationPearl = imitationPearl,
        hollowPreciousMetal = hollowGold,
        rhodiumPlated = rhodiumPlated,
        vermeilClaim = vermeilClaim,
    )
    val result = remember(input) { TradeDisclosureEngine.evaluate(input) }

    ToolPage {
        Text("Trade Disclosure & Misnomer Checker", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Advisory Scope (U.S. FTC 16 CFR Part 23)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(TradeDisclosureEngine.SCOPE_DISCLAIMER, style = MaterialTheme.typography.bodySmall)
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            label = { Text("Merchandise Description to Review") },
            placeholder = { Text("e.g., Untreated 18K solid gold ring with smoky topaz and Majorca cultured pearl") },
        )

        ResponsiveChipFlow {
            ToolChoice("Treatment Status", listOf("Unknown", "Treated", "Untreated"), treatedState, { it }) { treatedState = it }
            ToolChoice("Permanence", listOf("Unknown", "Permanent", "Not Permanent"), permanentState, { it }) { permanentState = it }
        }

        ResponsiveChipFlow {
            FilterChip(selected = specialCare, onClick = { specialCare = !specialCare }, label = { NoWrapLabel("Special Care") })
            FilterChip(selected = nonMined, onClick = { nonMined = !nonMined }, label = { NoWrapLabel("Non-Mined / Synthetic") })
            FilterChip(selected = composite, onClick = { composite = !composite }, label = { NoWrapLabel("Composite / Assembled") })
            FilterChip(selected = imitationPearl, onClick = { imitationPearl = !imitationPearl }, label = { NoWrapLabel("Imitation Pearl") })
            FilterChip(selected = hollowGold, onClick = { hollowGold = !hollowGold }, label = { NoWrapLabel("Hollow Gold") })
            FilterChip(selected = rhodiumPlated, onClick = { rhodiumPlated = !rhodiumPlated }, label = { NoWrapLabel("Rhodium Plated") })
            FilterChip(selected = vermeilClaim, onClick = { vermeilClaim = !vermeilClaim }, label = { NoWrapLabel("Vermeil") })
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = if (result.hasBlockingConflict) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (result.hasBlockingConflict) "Contradiction / High-Risk Issue Detected (${result.findings.size} finding(s))"
                    else "Advisory Review Results (${result.findings.size} finding(s))",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (result.findings.isEmpty()) {
                    Text("No FTC advisory triggers fired for the entered text and toggles. Always verify independently.", style = MaterialTheme.typography.bodySmall)
                } else {
                    result.findings.forEach { f ->
                        Text(
                            "[${f.ruleId} · §${f.section} · ${f.severity.label}] ${f.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (f.severity == DisclosureSeverity.CONFLICT) MaterialTheme.colorScheme.error else LocalContentColor.current,
                        )
                    }
                }
            }
        }

        if (result.misnomerHits.isNotEmpty()) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Misnomer & Caution Term Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    result.misnomerHits.forEach { (term, note) ->
                        Text("• $term: $note", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        val disclosureCopyText = buildString {
            appendLine("Trade Disclosure Review (FTC 16 CFR Part 23 Advisory)")
            if (description.isNotBlank()) appendLine("Text: ${description.trim()}")
            appendLine("Status: $treatedState · Permanence: $permanentState")
            if (result.findings.isEmpty()) {
                appendLine("Findings: None triggered (independent verification still required).")
            } else {
                appendLine("Findings (${result.findings.size}):")
                result.findings.forEach { f -> appendLine("- [${f.ruleId} §${f.section} ${f.severity.label}] ${f.message}") }
            }
            if (result.misnomerHits.isNotEmpty()) {
                appendLine("Misnomer Alerts:")
                result.misnomerHits.forEach { (t, n) -> appendLine("- $t: $n") }
            }
        }.trim()
        ResponsiveActionRow {
            Button(
                onClick = { showSaveDialog = true },
                enabled = description.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel("Save Review to Shared Record") }
            CopyValue(disclosureCopyText, "Copy Disclosure Review")
            OutlinedButton(
                onClick = { description = ""; feedback = null },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel("Clear") }
        }
        feedback?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }

        Text("Common Trade Misnomer Reference (${TradeDisclosureEngine.MISNOMER_CAUTIONS.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TradeDisclosureEngine.MISNOMER_CAUTIONS.forEach { (term, note) ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(term.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showSaveDialog) {
        val dossiers = remember { ProfessionalRecordStore.loadAllDossiers(context) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Disclosure Review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dossiers.isEmpty()) {
                        Text("Create a Shared Jewelry Record in Examination Workbench first.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        dossiers.take(10).forEach { d ->
                            OutlinedCard(
                                onClick = {
                                    val findingsJson = StrictJson.stringify(
                                        StrictJson.arr(
                                            result.findings.map { f ->
                                                StrictJson.obj(
                                                    "ruleId" to StrictJson.str(f.ruleId),
                                                    "section" to StrictJson.str(f.section),
                                                    "severity" to StrictJson.str(f.severity.name),
                                                    "message" to StrictJson.str(f.message),
                                                )
                                            },
                                        ),
                                    )
                                    feedback = runCatching {
                                        ProfessionalRecordStore.saveDisclosureReview(
                                            context,
                                            PersistedDisclosureReview(
                                                id = "disc_${System.currentTimeMillis()}",
                                                itemId = d.id,
                                                descriptionText = description,
                                                findingsJson = findingsJson,
                                                reviewedAt = Instant.now().toString(),
                                            ),
                                        )
                                        "Saved advisory review (${result.findings.size} finding(s)) to '${d.itemTitle.ifBlank { d.id }}'."
                                    }.getOrElse { "Save failed: ${it.message}" }
                                    showSaveDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListItem(headlineContent = { Text(d.itemTitle.ifBlank { d.id }) }, supportingContent = { Text(d.objectCategory) })
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { NoWrapLabel("Close") } },
        )
    }
}
