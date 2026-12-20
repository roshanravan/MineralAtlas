package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.Locale

private enum class WorkbenchTab(val label: String) {
    Overview("Overview"),
    Gemstones("Gemstones"),
    MetalsBuild("Metals & Build"),
    Condition("Condition"),
    Provenance("Provenance"),
    Report("Worksheet & Report"),
    ProWorkstation("Appraisal & Export"),
}

/**
 * Unified Professional Examination, Description, Condition & Provenance Workbench (MineralAtlas v0.9.0).
 *
 * Offline multi-gemstone, multi-metal-component dossier workspace integrating MineralAtlas tools,
 * linked Unified Inclusion Plots, local photo/document attachments, cost/value worksheet rollups,
 * printable PDF / Text / JSON backup export & restore, and explicit non-appraisal disclaimers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExaminationWorkbenchScreen(
    initialQuery: String = "",
    onOpenIdentify: () -> Unit = {},
    onOpenPlotter: () -> Unit = {},
    onOpenWeight: () -> Unit = {},
    onOpenMetalsLab: () -> Unit = {},
    onOpenDesignAtlas: () -> Unit = {},
    onOpenPeriodAssistant: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(WorkbenchTab.Overview) }
    var dossier by remember {
        mutableStateOf(
            ExaminationDossier(
                id = "exam_${System.currentTimeMillis()}",
                examinationDate = runCatching { LocalDate.now().toString() }.getOrDefault(""),
            )
        )
    }
    var savedDossiers by remember { mutableStateOf(ExaminationWorkbenchStore.loadDossiers(context)) }
    val savedPlots = remember(context) { InclusionPlotterStore.loadSavedPlots(context) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var lastExportedFile by remember { mutableStateOf<Pair<File, String>?>(null) }
    var pendingAttachKind by remember { mutableStateOf("Photo") }
    var pendingAttachLabel by remember { mutableStateOf("") }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ref = withContext(Dispatchers.IO) {
                    ExaminationWorkbenchStore.importLocalAttachment(context, uri, pendingAttachLabel, pendingAttachKind)
                }
                if (ref != null) {
                    dossier = dossier.copy(attachments = dossier.attachments + ref)
                    pendingAttachLabel = ""
                    statusMessage = "Attached local ${ref.kind}: ${ref.label}"
                } else {
                    statusMessage = "Could not import selected file."
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    val (count, merged) = ExaminationWorkbenchStore.mergeImportedDossiers(context, raw)
                    savedDossiers = merged
                    statusMessage = "Imported $count examination dossier(s) from offline JSON backup."
                } else {
                    statusMessage = "Selected JSON backup was empty or unreadable."
                }
            }
        }
    }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) return@LaunchedEffect
        activeTab = when {
            q.contains("appraisal") || q.contains("disclosure") || q.contains("vault") || q.contains("reviewed") || q.contains("calculation") -> WorkbenchTab.ProWorkstation
            q.contains("condition") || q.contains("damage") || q.contains("repair") -> WorkbenchTab.Condition
            q.contains("provenance") || q.contains("photo") || q.contains("attach") -> WorkbenchTab.Provenance
            q.contains("worksheet") || q.contains("report") || q.contains("pdf") || q.contains("backup") -> WorkbenchTab.Report
            q.contains("metal") || q.contains("stamp") || q.contains("signature") -> WorkbenchTab.MetalsBuild
            q.contains("gemstone") || q.contains("stone") -> WorkbenchTab.Gemstones
            else -> WorkbenchTab.Overview
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 8.dp) {
            WorkbenchTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        if (statusMessage != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(statusMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (lastExportedFile != null) {
                        TextButton(onClick = {
                            val (file, mime) = lastExportedFile!!
                            ExaminationWorkbenchExporter.shareFile(context, file, mime, dossier.itemTitle.ifBlank { "MineralAtlas Examination Report" })
                        }) { Text("Share") }
                    }
                    TextButton(onClick = { statusMessage = null }) { Text("×") }
                }
            }
        }

        when (activeTab) {
            WorkbenchTab.Overview -> WorkbenchOverviewTab(
                dossier = dossier,
                savedDossiers = savedDossiers,
                onChange = { dossier = it },
                onNewDossier = {
                    dossier = ExaminationDossier(
                        id = "exam_${System.currentTimeMillis()}",
                        examinationDate = runCatching { LocalDate.now().toString() }.getOrDefault(""),
                    )
                    statusMessage = "Started new blank examination dossier."
                },
                onSaveDossier = {
                    val named = dossier.copy(
                        itemTitle = dossier.itemTitle.ifBlank {
                            dossier.inventoryRef.ifBlank { "${dossier.objectCategory} Examination" }
                        }
                    )
                    dossier = named
                    savedDossiers = ExaminationWorkbenchStore.saveDossier(context, named)
                    lastExportedFile = null
                    statusMessage = "Saved dossier '${named.itemTitle}'."
                },
                onLoadDossier = { loaded ->
                    dossier = loaded
                    statusMessage = "Loaded '${loaded.itemTitle}'."
                },
                onDuplicateDossier = { src ->
                    val (copy, list) = ExaminationWorkbenchStore.duplicateDossier(context, src)
                    savedDossiers = list
                    statusMessage = "Duplicated '${copy.itemTitle}'."
                },
                onDeleteDossier = { id ->
                    savedDossiers = ExaminationWorkbenchStore.deleteDossier(context, id)
                    statusMessage = "Deleted examination dossier."
                },
                onOpenIdentify = onOpenIdentify,
                onOpenPlotter = onOpenPlotter,
                onOpenWeight = onOpenWeight,
                onOpenMetalsLab = onOpenMetalsLab,
                onOpenDesignAtlas = onOpenDesignAtlas,
                onOpenPeriodAssistant = onOpenPeriodAssistant,
            )

            WorkbenchTab.Gemstones -> WorkbenchGemstonesTab(
                gemstones = dossier.gemstones,
                savedPlots = savedPlots,
                onChange = { dossier = dossier.copy(gemstones = it) },
                onOpenPlotter = onOpenPlotter,
                onOpenWeight = onOpenWeight,
                onOpenIdentify = onOpenIdentify,
            )

            WorkbenchTab.MetalsBuild -> WorkbenchMetalsAndBuildTab(
                metals = dossier.metals,
                construction = dossier.construction,
                onMetalsChange = { dossier = dossier.copy(metals = it) },
                onConstructionChange = { dossier = dossier.copy(construction = it) },
                onOpenMetalsLab = onOpenMetalsLab,
                onOpenDesignAtlas = onOpenDesignAtlas,
                onOpenPeriodAssistant = onOpenPeriodAssistant,
            )

            WorkbenchTab.Condition -> WorkbenchConditionTab(
                condition = dossier.condition,
                onChange = { dossier = dossier.copy(condition = it) },
            )

            WorkbenchTab.Provenance -> WorkbenchProvenanceTab(
                provenance = dossier.provenance,
                attachments = dossier.attachments,
                attachLabel = pendingAttachLabel,
                onAttachLabelChange = { pendingAttachLabel = it },
                onProvenanceChange = { dossier = dossier.copy(provenance = it) },
                onAttachPhoto = {
                    pendingAttachKind = "Photo"
                    attachLauncher.launch(arrayOf("image/*"))
                },
                onAttachDoc = {
                    pendingAttachKind = "Document"
                    attachLauncher.launch(arrayOf("application/pdf", "image/*", "text/*"))
                },
                onRemoveAttachment = { id ->
                    dossier = dossier.copy(attachments = dossier.attachments.filterNot { it.id == id })
                },
            )

            WorkbenchTab.Report -> WorkbenchWorksheetReportTab(
                dossier = dossier,
                savedCount = savedDossiers.size,
                onWorksheetChange = { dossier = dossier.copy(worksheet = it) },
                onGeneralNotesChange = { dossier = dossier.copy(generalNotes = it) },
                onCopyTrade = {
                    val txt = ExaminationWorkbenchEngine.formatTradeDescription(dossier)
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Trade Description", txt))
                    statusMessage = "Copied trade description to clipboard."
                },
                onCopyFull = {
                    val txt = ExaminationWorkbenchEngine.formatFullExaminationDossier(dossier)
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Examination Dossier", txt))
                    statusMessage = "Copied full examination dossier to clipboard."
                },
                onExportPdf = {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) { ExaminationWorkbenchExporter.exportPdf(context, dossier) }
                        lastExportedFile = file to "application/pdf"
                        statusMessage = "Exported PDF (${file.name}). Tap Share to send."
                    }
                },
                onExportText = {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) { ExaminationWorkbenchExporter.exportText(context, dossier) }
                        lastExportedFile = file to "text/plain"
                        statusMessage = "Exported Text Report (${file.name}). Tap Share to send."
                    }
                },
                onExportJsonBackup = {
                    scope.launch {
                        val list = if (savedDossiers.isEmpty()) listOf(dossier) else savedDossiers
                        val file = withContext(Dispatchers.IO) { ExaminationWorkbenchExporter.exportJsonBackup(context, list) }
                        lastExportedFile = file to "application/json"
                        statusMessage = "Exported JSON Backup (${list.size} dossier(s)). Tap Share to save externally."
                    }
                },
                onImportJsonBackup = {
                    importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                },
            )

            WorkbenchTab.ProWorkstation -> ToolPage {
                ExaminationProWorkstationPanel(
                    dossier = dossier,
                    allDossiers = if (savedDossiers.isEmpty()) listOf(dossier) else savedDossiers,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkbenchOverviewTab(
    dossier: ExaminationDossier,
    savedDossiers: List<ExaminationDossier>,
    onChange: (ExaminationDossier) -> Unit,
    onNewDossier: () -> Unit,
    onSaveDossier: () -> Unit,
    onLoadDossier: (ExaminationDossier) -> Unit,
    onDuplicateDossier: (ExaminationDossier) -> Unit,
    onDeleteDossier: (String) -> Unit,
    onOpenIdentify: () -> Unit,
    onOpenPlotter: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenMetalsLab: () -> Unit,
    onOpenDesignAtlas: () -> Unit,
    onOpenPeriodAssistant: () -> Unit,
) {
    val ws = remember(dossier) { ExaminationWorkbenchEngine.computeWorksheetSummary(dossier) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Unified Professional Examination Workbench", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Multi-gemstone & multi-metal dossier integrating identification, weight, inclusion plots, construction, condition, provenance & worksheet reports — 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Live Totals: ${ws.totalGemstoneCount} stone(s) (${String.format(Locale.US, "%.3f", ws.totalGemstoneCarats)} ct) · ${dossier.metals.size} metal part(s) (${String.format(Locale.US, "%.2f", ws.totalMetalGrams)} g) · ${dossier.condition.damages.size} damage / ${dossier.condition.repairsAndAlterations.size} repair notes",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = onSaveDossier) { Text("Save Dossier") }
                        OutlinedButton(onClick = onNewDossier) { Text("New Blank") }
                    }
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Item & Inventory Record", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(dossier.inventoryRef, { onChange(dossier.copy(inventoryRef = it)) }, label = { Text("Inventory / SKU #") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(dossier.examinationDate, { onChange(dossier.copy(examinationDate = it)) }, label = { Text("Exam Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(dossier.itemTitle, { onChange(dossier.copy(itemTitle = it)) }, label = { Text("Item Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(dossier.examinerName, { onChange(dossier.copy(examinerName = it)) }, label = { Text("Examiner Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(dossier.clientOrLotRef, { onChange(dossier.copy(clientOrLotRef = it)) }, label = { Text("Client / Lot Ref") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text("Object Category", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExaminationWorkbenchEngine.OBJECT_CATEGORIES.forEach { cat ->
                            FilterChip(selected = dossier.objectCategory == cat, onClick = { onChange(dossier.copy(objectCategory = cat)) }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Examination Purpose", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExaminationWorkbenchEngine.EXAMINATION_PURPOSES.forEach { p ->
                            FilterChip(selected = dossier.examinationPurpose == p, onClick = { onChange(dossier.copy(examinationPurpose = p)) }, label = { Text(p, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = dossier.identificationSummary,
                        onValueChange = { onChange(dossier.copy(identificationSummary = it)) },
                        label = { Text("Gemstone Identification Session Notes") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Integrated MineralAtlas Laboratories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AssistChip(onClick = onOpenIdentify, label = { Text("Gem Identify") })
                        AssistChip(onClick = onOpenPlotter, label = { Text("Inclusion Plotter") })
                        AssistChip(onClick = onOpenWeight, label = { Text("Weight Estimator") })
                        AssistChip(onClick = onOpenMetalsLab, label = { Text("Precious Metals Lab") })
                        AssistChip(onClick = onOpenDesignAtlas, label = { Text("Design & Settings Atlas") })
                        AssistChip(onClick = onOpenPeriodAssistant, label = { Text("Period ID Assistant") })
                    }
                }
            }
        }

        item {
            Text("Saved Examination Dossiers (${savedDossiers.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        items(savedDossiers, key = { it.id }) { d ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(d.itemTitle.ifBlank { d.inventoryRef.ifBlank { "Untitled Dossier" } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${d.objectCategory} · ${d.examinationDate.ifBlank { "No Date" }} · ${d.gemstones.size} stone group(s) · ${d.metals.size} metal(s) · ${d.condition.overallCondition.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ResponsiveActionRow(horizontalSpacing = 4.dp) {
                        TextButton(onClick = { onLoadDossier(d) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Open / Edit") }
                        TextButton(onClick = { onDuplicateDossier(d) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Duplicate") }
                        TextButton(onClick = { onDeleteDossier(d.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Delete", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkbenchProvenanceTab(
    provenance: ExamProvenanceRecord,
    attachments: List<ExamAttachmentRef>,
    attachLabel: String,
    onAttachLabelChange: (String) -> Unit,
    onProvenanceChange: (ExamProvenanceRecord) -> Unit,
    onAttachPhoto: () -> Unit,
    onAttachDoc: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("User-Supplied Provenance (Unverified Unless Documented)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(provenance.acquisitionSource, { onProvenanceChange(provenance.copy(acquisitionSource = it)) }, label = { Text("Acquisition Source / Auction / Dealer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance.acquisitionDate, { onProvenanceChange(provenance.copy(acquisitionDate = it)) }, label = { Text("Acquisition Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance.priorOwnerOrEstate, { onProvenanceChange(provenance.copy(priorOwnerOrEstate = it)) }, label = { Text("Prior Owner / Estate Reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance.accompanyingLabReports, { onProvenanceChange(provenance.copy(accompanyingLabReports = it)) }, label = { Text("Accompanying Lab Reports (GIA / SSEF / Gübelin / AGL #)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance.boxPapersInvoices, { onProvenanceChange(provenance.copy(boxPapersInvoices = it)) }, label = { Text("Original Box / Invoices / Papers") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(provenance.provenanceNotes, { onProvenanceChange(provenance.copy(provenanceNotes = it)) }, label = { Text("Provenance Notes") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local Photos & Supporting Documents (${attachments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Stored strictly offline inside device local storage (never uploaded).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(attachLabel, onAttachLabelChange, label = { Text("Label for next attachment (e.g., Front View, Stamp Macro)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ResponsiveActionRow {
                        Button(onClick = onAttachPhoto, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Attach Photo") }
                        OutlinedButton(onClick = onAttachDoc, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Attach PDF / Doc") }
                    }
                    attachments.forEach { a ->
                        AdaptiveStatusActionBlock(
                            statusText = "• [${a.kind}] ${a.label} (${a.filename})",
                            statusStyle = MaterialTheme.typography.bodySmall,
                        ) {
                            TextButton(onClick = { onRemoveAttachment(a.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Remove", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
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
private fun WorkbenchWorksheetReportTab(
    dossier: ExaminationDossier,
    savedCount: Int,
    onWorksheetChange: (ExamWorksheetInputs) -> Unit,
    onGeneralNotesChange: (String) -> Unit,
    onCopyTrade: () -> Unit,
    onCopyFull: () -> Unit,
    onExportPdf: () -> Unit,
    onExportText: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
) {
    val ws = remember(dossier) { ExaminationWorkbenchEngine.computeWorksheetSummary(dossier) }
    val tradeDesc = remember(dossier) { ExaminationWorkbenchEngine.formatTradeDescription(dossier) }
    var laborText by remember(dossier.id) { mutableStateOf(if (dossier.worksheet.laborBenchCost > 0) dossier.worksheet.laborBenchCost.toString() else "") }
    var overheadText by remember(dossier.id) { mutableStateOf(if (dossier.worksheet.settingOverheadCost > 0) dossier.worksheet.settingOverheadCost.toString() else "") }
    var markupText by remember(dossier.id) { mutableStateOf(if (dossier.worksheet.markupPercent > 0) dossier.worksheet.markupPercent.toString() else "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cost & Value Calculation Worksheet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dossier.worksheet.currencyCode,
                            onValueChange = { onWorksheetChange(dossier.worksheet.copy(currencyCode = it.uppercase(Locale.US).take(4))) },
                            label = { Text("Currency") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                        OutlinedTextField(
                            value = laborText,
                            onValueChange = {
                                laborText = it
                                onWorksheetChange(dossier.worksheet.copy(laborBenchCost = it.trim().toDoubleOrNull() ?: 0.0))
                            },
                            label = { Text("Labor / Bench") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.1f),
                        )
                        OutlinedTextField(
                            value = overheadText,
                            onValueChange = {
                                overheadText = it
                                onWorksheetChange(dossier.worksheet.copy(settingOverheadCost = it.trim().toDoubleOrNull() ?: 0.0))
                            },
                            label = { Text("Overhead") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                    OutlinedTextField(
                        value = markupText,
                        onValueChange = {
                            markupText = it
                            onWorksheetChange(dossier.worksheet.copy(markupPercent = it.trim().toDoubleOrNull() ?: 0.0))
                        },
                        label = { Text("Markup % (distinct from Gross Margin %)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HorizontalDivider()
                    val ccy = dossier.worksheet.currencyCode.ifBlank { "USD" }
                    Text("Gemstone Cost Subtotal: ${String.format(Locale.US, "%.2f", ws.gemstoneCostSubtotal)} $ccy", style = MaterialTheme.typography.bodySmall)
                    Text("Metal Fine-Content Subtotal: ${String.format(Locale.US, "%.2f", ws.metalCostSubtotal)} $ccy", style = MaterialTheme.typography.bodySmall)
                    Text("Labor & Overhead Subtotal: ${String.format(Locale.US, "%.2f", ws.laborAndOverheadSubtotal)} $ccy", style = MaterialTheme.typography.bodySmall)
                    Text("Total Cost Basis: ${String.format(Locale.US, "%.2f", ws.totalCostBasis)} $ccy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Worksheet Price: ${String.format(Locale.US, "%.2f", ws.calculatedPriceWithMarkup)} $ccy  (Implied Gross Margin: ${String.format(Locale.US, "%.1f", ws.impliedGrossMarginPct)}%)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("General Examination Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = dossier.generalNotes,
                        onValueChange = onGeneralNotesChange,
                        label = { Text("Additional observations or limitations") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generated Trade Description Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(tradeDesc, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = onExportPdf) { Text("Export PDF") }
                        FilledTonalButton(onClick = onExportText) { Text("Export Text") }
                        OutlinedButton(onClick = onCopyTrade) { Text("Copy Trade Desc") }
                        OutlinedButton(onClick = onCopyFull) { Text("Copy Full Report") }
                    }
                    HorizontalDivider()
                    Text("Offline JSON Backup & Restore ($savedCount saved)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    ResponsiveActionRow {
                        OutlinedButton(onClick = onExportJsonBackup, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Backup JSON") }
                        OutlinedButton(onClick = onImportJsonBackup, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Restore JSON") }
                    }
                }
            }
        }

        item {
            Text(
                ExaminationWorkbenchEngine.WORKBENCH_DISCLAIMER,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
