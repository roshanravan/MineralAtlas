package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.cycle2.*

/**
 * Native Jetpack Compose UI for Cycle II Track 11: Multi-Lab Report Comparator
 * (Isolated v1.5.0 Candidate — Verbatim Observation States, Zero Keyword Equivalence, User-Defined Parameters Only).
 */
@Composable
internal fun MultiLabComparatorScreen() {
    var labA by rememberSaveable { mutableStateOf("Synthetic Lab Alpha") }
    var numA by rememberSaveable { mutableStateOf("1001") }
    var wtA by rememberSaveable { mutableStateOf("2.500") }
    var treatTextA by rememberSaveable { mutableStateOf("No indications of heating") }
    var treatStateA by rememberSaveable { mutableStateOf(ObservationState.NEGATIVE_FINDING) }
    var originA by rememberSaveable { mutableStateOf("Region X") }

    var labB by rememberSaveable { mutableStateOf("Synthetic Lab Beta") }
    var numB by rememberSaveable { mutableStateOf("2002") }
    var wtB by rememberSaveable { mutableStateOf("2.540") }
    var treatTextB by rememberSaveable { mutableStateOf("Heated (minor residues)") }
    var treatStateB by rememberSaveable { mutableStateOf(ObservationState.OBSERVED) }
    var originB by rememberSaveable { mutableStateOf("Region Y") }

    var userTolCtInput by rememberSaveable { mutableStateOf("") } // Blank by default — NO unverified fixed tolerances!
    var paramBasis by rememberSaveable { mutableStateOf("User-entered comparison tolerance") }

    val comparison = remember(labA, numA, wtA, treatTextA, treatStateA, originA, labB, numB, wtB, treatTextB, treatStateB, originB, userTolCtInput, paramBasis) {
        runCatching {
            val rA = StructuredLabReportInput(
                reportId = "rep_a", itemId = "item_synth_01", componentId = "comp_01",
                identity = ReportCompositeIdentity(labA, numA, revisionNo = 1, reportKind = ReportKind.ORIGINAL),
                reportDateIso = "2026-09-01", materialClass = ReportMaterialClass.COLORED_STONE,
                weightCt = wtA.toDoubleOrNull(),
                speciesVariety = LabObservation("Natural Ruby", ObservationState.OBSERVED),
                treatmentCall = LabObservation(treatTextA, treatStateA),
                originOpinion = if (originA.isBlank()) LabObservation("", ObservationState.NOT_REPORTED) else LabObservation(originA, ObservationState.OPINION),
            )
            val rB = StructuredLabReportInput(
                reportId = "rep_b", itemId = "item_synth_01", componentId = "comp_01",
                identity = ReportCompositeIdentity(labB, numB, revisionNo = 1, reportKind = ReportKind.SUPPLEMENT, parentReportId = "rep_a"),
                reportDateIso = "2026-11-15", materialClass = ReportMaterialClass.COLORED_STONE,
                weightCt = wtB.toDoubleOrNull(),
                speciesVariety = LabObservation("Natural Ruby", ObservationState.OBSERVED),
                treatmentCall = LabObservation(treatTextB, treatStateB),
                originOpinion = if (originB.isBlank()) LabObservation("", ObservationState.NOT_REPORTED) else LabObservation(originB, ObservationState.OPINION),
            )
            val tol = userTolCtInput.trim().toDoubleOrNull()
            val params = ComparisonParameters(
                weightDeltaThresholdCt = tol,
                parameterBasisLabel = if (tol == null) "No tolerance threshold set — raw deltas only" else paramBasis,
            )
            MultiLabComparatorEngine.compareValidatedReports("item_synth_01", "comp_01", listOf(rA, rB), params)
        }
    }

    ToolPage {
        Text("Multi-Lab Report Comparator", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Verbatim Comparison Only — No Cross-Lab Equivalence Claims", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(MultiLabComparatorEngine.DISCLAIMER, style = MaterialTheme.typography.bodySmall)
            }
        }

        Text("Report A (Original · Item item_synth_01 / comp_01)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(labA, { labA = it }, Modifier.weight(1f), singleLine = true, label = { Text("Lab A") })
            OutlinedTextField(numA, { numA = it }, Modifier.width(105.dp), singleLine = true, label = { Text("Report #") })
            OutlinedTextField(wtA, { wtA = it }, Modifier.width(92.dp), singleLine = true, label = { Text("ct") })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(treatTextA, { treatTextA = it }, Modifier.weight(1f), singleLine = true, label = { Text("Treatment Wording A") })
            OutlinedTextField(originA, { originA = it }, Modifier.weight(1f), singleLine = true, label = { Text("Origin Opinion A") })
        }
        ToolChoice("Observation State A", ObservationState.entries, treatStateA, { it.name }) { treatStateA = it }

        Text("Report B (Supplement · Item item_synth_01 / comp_01)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(labB, { labB = it }, Modifier.weight(1f), singleLine = true, label = { Text("Lab B") })
            OutlinedTextField(numB, { numB = it }, Modifier.width(105.dp), singleLine = true, label = { Text("Report #") })
            OutlinedTextField(wtB, { wtB = it }, Modifier.width(92.dp), singleLine = true, label = { Text("ct") })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(treatTextB, { treatTextB = it }, Modifier.weight(1f), singleLine = true, label = { Text("Treatment Wording B") })
            OutlinedTextField(originB, { originB = it }, Modifier.weight(1f), singleLine = true, label = { Text("Origin Opinion B") })
        }
        ToolChoice("Observation State B", ObservationState.entries, treatStateB, { it.name }) { treatStateB = it }

        OutlinedTextField(
            value = userTolCtInput,
            onValueChange = { userTolCtInput = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Optional User-Defined Weight Delta Parameter (ct; blank = raw delta only)") },
        )

        comparison.fold(
            onSuccess = { res ->
                res.crossLaboratoryWarning?.let { w ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Text(w, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (res.disclosureReviewFlagged) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    ) {
                        Text(
                            "C08 DISCLOSURE ALERT: Treatment disagreement detected across reports. Do NOT market as untreated; review with Trade Disclosure Checker.",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                res.fieldComparisons.forEach { fc ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${fc.fieldName} · ${fc.status.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            fc.verbatimByReport.forEach { (rep, txt) -> Text("  $rep: $txt", style = MaterialTheme.typography.bodySmall) }
                            Text(fc.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                val compSummary = buildString {
                    appendLine("Multi-Lab Report Comparison (${res.reportIds.joinToString(" vs ")})")
                    res.crossLaboratoryWarning?.let { appendLine("Note: $it") }
                    if (res.disclosureReviewFlagged) appendLine("C08 DISCLOSURE ALERT: Treatment disagreement detected.")
                    res.fieldComparisons.forEach { fc ->
                        appendLine("${fc.fieldName} [${fc.status.label}]:")
                        fc.verbatimByReport.forEach { (rep, txt) -> appendLine("  $rep: $txt") }
                        if (fc.note.isNotBlank()) appendLine("  Note: ${fc.note}")
                    }
                }.trim()
                CopyValue(compSummary, "Copy Comparison Summary")
            },
            onFailure = { err ->
                Text("Comparison blocked: ${err.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            },
        )
    }
}
