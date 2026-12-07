package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import java.io.File

private enum class TestingViewFilter(val label: String) {
    All("All"),
    Untested("Untested"),
    Failed("Failed"),
    Partial("Partial"),
    Passed("Passed"),
    Retest("Retest Needed"),
    NewInBuild("New/Mod B43"),
}

/**
 * In-App Physical-Device Testing Assistant UI.
 * Supports 14 categories (105 cases), direct tool launch, Pass/Fail/Partial/N/A persistence,
 * local screenshot attachment, regression re-testing flags, single bug-report copy,
 * and offline TXT / CSV / JSON / PDF export with explicit device-info consent.
 */
@Composable
internal fun TestingAssistantScreen(
    isPrivateEdition: Boolean,
    onOpenTool: (Toolkit, String) -> Unit,
) {
    val context = LocalContext.current
    var records by remember { mutableStateOf(TestingAssistantStore.loadRecords(context)) }
    var includeDeviceConsent by remember { mutableStateOf(TestingAssistantStore.loadDeviceConsent(context)) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<TestCategory?>(null) }
    var selectedPriority by rememberSaveable { mutableStateOf<TestPriority?>(null) }
    var statusFilter by rememberSaveable { mutableStateOf(TestingViewFilter.All) }
    var expandedCaseId by rememberSaveable { mutableStateOf<String?>(null) }
    var screenshotTargetCaseId by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cid = screenshotTargetCaseId
        screenshotTargetCaseId = null
        if (uri != null && cid != null) {
            val savedPath = TestingAssistantStore.copyLocalScreenshot(context, cid, uri)
            if (savedPath != null) {
                val existing = records[cid] ?: TestExecutionRecord(caseId = cid)
                records = TestingAssistantStore.saveRecord(
                    context,
                    existing.copy(
                        screenshotPath = savedPath,
                        testedBuildCode = BuildConfig.VERSION_CODE,
                        testedAtUtc = TestingAssistantStore.utcNowIso(),
                    ),
                )
                Toast.makeText(context, "Local screenshot attached to $cid", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not read selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val eligibleCases = remember(isPrivateEdition) {
        TestingRegistry.allCases.filter { isPrivateEdition || !it.privateEditionOnly }
    }
    val summary = remember(eligibleCases, records) {
        TestingAssistantExporter.summarize(eligibleCases, records)
    }

    val filteredCases = remember(eligibleCases, records, query, selectedCategory, selectedPriority, statusFilter) {
        val q = query.trim().lowercase()
        eligibleCases.filter { c ->
            val r = records[c.id]
            val st = r?.status ?: TestStatus.NotTested
            val matchesCat = selectedCategory == null || c.category == selectedCategory
            val matchesPrio = selectedPriority == null || c.priority == selectedPriority
            val matchesStatus = when (statusFilter) {
                TestingViewFilter.All -> true
                TestingViewFilter.Untested -> st == TestStatus.NotTested
                TestingViewFilter.Failed -> st == TestStatus.Fail
                TestingViewFilter.Partial -> st == TestStatus.PartiallyWorking
                TestingViewFilter.Passed -> st == TestStatus.Pass
                TestingViewFilter.Retest -> TestingRegistry.needsRegressionRetest(c, r)
                TestingViewFilter.NewInBuild -> TestingRegistry.isNewOrModifiedInBuild(c, BuildConfig.VERSION_CODE)
            }
            val matchesQ = q.isEmpty() ||
                c.id.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.workspace.lowercase().contains(q) ||
                c.objective.lowercase().contains(q) ||
                c.sampleValues.lowercase().contains(q)
            matchesCat && matchesPrio && matchesStatus && matchesQ
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Reset Testing Progress?") },
            text = { Text("This clears only your Testing Assistant checkmarks and notes. It never touches Examination Dossiers, Saved Plots, favorites, or pins.") },
            confirmButton = {
                Button(onClick = {
                    records = TestingAssistantStore.clearAllRecords(context)
                    showClearConfirm = false
                    Toast.makeText(context, "Testing session reset", Toast.LENGTH_SHORT).show()
                }) { Text("Reset Session") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Progress & Export Dashboard Card
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val completed = summary.pass + summary.fail + summary.partial + summary.na
                    val progress = if (eligibleCases.isEmpty()) 0f else completed.toFloat() / eligibleCases.size.toFloat()
                    Text("Physical-Device Testing Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Completed $completed / ${eligibleCases.size} · Pass ${summary.pass} · Fail ${summary.fail} · Partial ${summary.partial} · N/A ${summary.na} · Remaining ${summary.untested}" +
                            if (summary.retest > 0) " · Retest ${summary.retest}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = includeDeviceConsent,
                            onCheckedChange = {
                                includeDeviceConsent = it
                                TestingAssistantStore.saveDeviceConsent(context, it)
                            },
                        )
                        Text(
                            "Include build & device model in exported reports (opt-in; private dossiers are never included)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val meta = TestingAssistantExporter.currentMetadata(context, isPrivateEdition, includeDeviceConsent)
                            val f = TestingAssistantExporter.exportTextFile(context, eligibleCases, records, meta)
                            TestingAssistantExporter.shareFile(context, f, "text/plain", "MineralAtlas Testing Report (TXT)")
                        }) { Text("Export TXT") }
                        OutlinedButton(onClick = {
                            val meta = TestingAssistantExporter.currentMetadata(context, isPrivateEdition, includeDeviceConsent)
                            val f = TestingAssistantExporter.exportCsvFile(context, eligibleCases, records, meta)
                            TestingAssistantExporter.shareFile(context, f, "text/csv", "MineralAtlas Testing Report (CSV)")
                        }) { Text("Export CSV") }
                        OutlinedButton(onClick = {
                            val meta = TestingAssistantExporter.currentMetadata(context, isPrivateEdition, includeDeviceConsent)
                            val f = TestingAssistantExporter.exportJsonFile(context, eligibleCases, records, meta)
                            TestingAssistantExporter.shareFile(context, f, "application/json", "MineralAtlas Testing Report (JSON)")
                        }) { Text("Export JSON") }
                        Button(onClick = {
                            val meta = TestingAssistantExporter.currentMetadata(context, isPrivateEdition, includeDeviceConsent)
                            val f = TestingAssistantExporter.exportPdfFile(context, eligibleCases, records, meta)
                            TestingAssistantExporter.shareFile(context, f, "application/pdf", "MineralAtlas Testing Report (PDF)")
                        }) { Text("Export PDF") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showClearConfirm = true }) { Text("Reset Testing Session") }
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search test ID, feature, or sample values") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear") }
                    }
                },
            )
        }

        // Status filter chips
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TestingViewFilter.entries.forEach { f ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        label = { Text(f.label) },
                    )
                }
            }
        }

        // Priority filter chips
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedPriority == null, onClick = { selectedPriority = null }, label = { Text("All Priorities") })
                TestPriority.entries.forEach { p ->
                    FilterChip(
                        selected = selectedPriority == p,
                        onClick = { selectedPriority = if (selectedPriority == p) null else p },
                        label = { Text(p.label) },
                    )
                }
            }
        }

        // 14 Category chips
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All 14 Categories") })
                TestCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        item {
            Text(
                "Showing ${filteredCases.size} of ${eligibleCases.size} test cases",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        items(filteredCases, key = ManualTestCase::id) { testCase ->
            val rec = records[testCase.id]
            val isExpanded = expandedCaseId == testCase.id
            TestCaseCard(
                testCase = testCase,
                record = rec,
                expanded = isExpanded,
                onToggleExpand = { expandedCaseId = if (isExpanded) null else testCase.id },
                onUpdateRecord = { updated ->
                    records = TestingAssistantStore.saveRecord(context, updated)
                },
                onOpenTool = {
                    val tk = testCase.launchToolkit?.let { name -> Toolkit.entries.firstOrNull { it.name == name } }
                    if (tk != null) onOpenTool(tk, testCase.launchQuery.orEmpty())
                    else Toast.makeText(context, "Navigate via: ${testCase.navigationPath}", Toast.LENGTH_SHORT).show()
                },
                onAttachScreenshot = {
                    screenshotTargetCaseId = testCase.id
                    screenshotPicker.launch(arrayOf("image/*"))
                },
                onCopyBugReport = {
                    val meta = TestingAssistantExporter.currentMetadata(context, isPrivateEdition, includeDeviceConsent)
                    val txt = TestingAssistantExporter.formatSingleBugReport(testCase, rec, meta)
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas ${testCase.id}", txt))
                    Toast.makeText(context, "Single test report copied for ${testCase.id}", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }
}

@Composable
private fun TestCaseCard(
    testCase: ManualTestCase,
    record: TestExecutionRecord?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateRecord: (TestExecutionRecord) -> Unit,
    onOpenTool: () -> Unit,
    onAttachScreenshot: () -> Unit,
    onCopyBugReport: () -> Unit,
) {
    val status = record?.status ?: TestStatus.NotTested
    val needsRetest = TestingRegistry.needsRegressionRetest(testCase, record)
    var actualInput by remember(testCase.id, record?.actualResult) { mutableStateOf(record?.actualResult.orEmpty()) }
    var notesInput by remember(testCase.id, record?.notes) { mutableStateOf(record?.notes.orEmpty()) }

    OutlinedCard(onClick = onToggleExpand, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${testCase.id} · ${testCase.priority.name} · ${testCase.workspace}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    status.label + if (needsRetest) " · Retest" else "",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when (status) {
                        TestStatus.Pass -> MaterialTheme.colorScheme.primary
                        TestStatus.Fail -> MaterialTheme.colorScheme.error
                        TestStatus.PartiallyWorking -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(testCase.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(testCase.objective, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (expanded) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp))
                Text("Path: ${testCase.navigationPath}", style = MaterialTheme.typography.labelSmall)
                Text("Sample Values: ${testCase.sampleValues}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text("Steps:", style = MaterialTheme.typography.labelMedium)
                testCase.steps.forEachIndexed { idx, s -> Text("${idx + 1}. $s", style = MaterialTheme.typography.bodySmall) }
                Text("Expected Result: ${testCase.expectedResult}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text("Scientific Basis: ${testCase.scientificBasis}", style = MaterialTheme.typography.bodySmall)
                Text("Pass Criteria: ${testCase.passCriteria}", style = MaterialTheme.typography.bodySmall)
                Text("Limitations: ${testCase.limitations}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Direct Tool Launch + Copy Single Bug Report + Screenshot
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (testCase.launchToolkit != null) {
                        Button(onClick = onOpenTool) { Text("Open Tool") }
                    }
                    OutlinedButton(onClick = onAttachScreenshot) {
                        Text(if (record?.screenshotPath != null) "Replace Screenshot" else "Attach Screenshot")
                    }
                    OutlinedButton(onClick = onCopyBugReport) { Text("Copy Issue Report") }
                }

                if (!record?.screenshotPath.isNullOrBlank()) {
                    Text(
                        "Attached local screenshot: ${File(record!!.screenshotPath!!).name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Status Picker Chips
                Text("Record Status", style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TestStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = {
                                onUpdateRecord(
                                    (record ?: TestExecutionRecord(caseId = testCase.id)).copy(
                                        status = st,
                                        actualResult = actualInput,
                                        notes = notesInput,
                                        testedBuildCode = BuildConfig.VERSION_CODE,
                                        testedAtUtc = TestingAssistantStore.utcNowIso(),
                                    ),
                                )
                            },
                            label = { Text(st.label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = actualInput,
                    onValueChange = { actualInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Observed / actual result (optional)") },
                )
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    label = { Text("Tester notes / observations") },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        onUpdateRecord(
                            (record ?: TestExecutionRecord(caseId = testCase.id)).copy(
                                status = status,
                                actualResult = actualInput,
                                notes = notesInput,
                                testedBuildCode = BuildConfig.VERSION_CODE,
                                testedAtUtc = TestingAssistantStore.utcNowIso(),
                            ),
                        )
                    }) { Text("Save Notes") }
                }
            }
        }
    }
}
