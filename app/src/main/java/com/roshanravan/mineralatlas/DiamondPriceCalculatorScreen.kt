package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode

private enum class DiamondCalcTab(val label: String) {
    Calculator("Calculator"),
    Matrix("Price Matrix"),
    Memory("Memory"),
    SetupSettings("Setup & Settings"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiamondPriceCalculatorScreen(
    initialQuery: String = "",
    onOpenWeightEstimator: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(DiamondCalcTab.Calculator) }
    var settings by remember { mutableStateOf(DiamondPriceStore.loadSettings(context)) }
    var syncMeta by remember { mutableStateOf(DiamondPriceStore.loadSyncMetadata(context)) }
    var activeEntries by remember { mutableStateOf(DiamondPriceStore.loadActiveEntries(context)) }
    var allPriceLists by remember { mutableStateOf(DiamondPriceStore.loadAllPriceLists(context)) }
    var memoryItems by remember { mutableStateOf(DiamondPriceStore.loadMemory(context)) }
    var isSyncing by remember { mutableStateOf(false) }

    // Active specification state — Initial Carat Weight is ALWAYS blank for new sessions!
    var shape by rememberSaveable { mutableStateOf(settings.defaultShape) }
    var benchmarkShape by rememberSaveable { mutableStateOf(settings.defaultShape.defaultBenchmark) }
    var manualBenchmarkOverride by rememberSaveable { mutableStateOf(false) }
    var weightText by rememberSaveable { mutableStateOf("") }
    var colorGrade by rememberSaveable { mutableStateOf(settings.defaultColor) }
    var clarityGrade by rememberSaveable { mutableStateOf(settings.defaultClarity) }
    var showCalcNotes by rememberSaveable { mutableStateOf(false) }

    // Reference / Manual price & 3-way bidirectional commercial fields
    var manualReferenceText by rememberSaveable { mutableStateOf("") }
    var discountText by rememberSaveable { mutableStateOf(settings.defaultDiscountPct) }
    var netPerCtText by rememberSaveable { mutableStateOf("") }
    var netTotalText by rememberSaveable { mutableStateOf("") }
    var lastEditedField by rememberSaveable { mutableStateOf(DiamondEditableField.AdjustmentPct) }
    var lockMode by rememberSaveable { mutableStateOf(settings.defaultLockMode) }
    var copyFormat by rememberSaveable { mutableStateOf(DiamondCopyFormat.Compact) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Optional Historical Price List Override (null = active current list)
    var selectedHistoricalListId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedHistoricalEntries by remember { mutableStateOf<List<DiamondPriceEntry>>(emptyList()) }
    var previousShapeEntries by remember { mutableStateOf<List<DiamondPriceEntry>>(emptyList()) }

    // Expandable Purchase / Selling / Profit trading workbench (collapsed by default!)
    var tradingExpanded by rememberSaveable { mutableStateOf(settings.showTradingSectionByDefault) }
    var purchasePerCtText by rememberSaveable { mutableStateOf("") }
    var purchaseTotalText by rememberSaveable { mutableStateOf("") }
    var sellingPerCtText by rememberSaveable { mutableStateOf("") }
    var sellingTotalText by rememberSaveable { mutableStateOf("") }
    var expensesText by rememberSaveable { mutableStateOf("") }
    var calculationNoteText by rememberSaveable { mutableStateOf("") }
    var markupResetTrigger by rememberSaveable { mutableIntStateOf(0) }

    // SAF CSV Import Preview & Export state
    var pendingCsvRaw by remember { mutableStateOf<String?>(null) }
    var pendingImportScale by remember { mutableStateOf<PriceUnitScaleMode?>(null) }
    var pendingImportPreview by remember { mutableStateOf<DiamondPriceImportPreview?>(null) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    // Reload historical list entries when selectedHistoricalListId or benchmarkShape changes
    LaunchedEffect(selectedHistoricalListId, allPriceLists) {
        selectedHistoricalEntries = if (selectedHistoricalListId != null) {
            withContext(Dispatchers.IO) { DiamondPriceStore.loadEntriesForPriceList(context, selectedHistoricalListId!!) }
        } else {
            emptyList()
        }
    }

    LaunchedEffect(benchmarkShape, allPriceLists, syncMeta.activeProvider) {
        previousShapeEntries = if (syncMeta.activeProvider != DiamondPriceProviderMode.FictionalFixture) {
            withContext(Dispatchers.IO) { DiamondPriceStore.loadPreviousEntriesForShape(context, benchmarkShape) }
        } else {
            emptyList()
        }
    }

    fun refreshLocalRepository() {
        scope.launch {
            activeEntries = withContext(Dispatchers.IO) { DiamondPriceStore.loadActiveEntries(context) }
            allPriceLists = withContext(Dispatchers.IO) { DiamondPriceStore.loadAllPriceLists(context) }
            syncMeta = DiamondPriceStore.loadSyncMetadata(context)
        }
    }

    fun performLiveDownload(
        provider: DiamondPriceProviderMode,
        primaryId: String,
        secret: String,
        onFinished: (String) -> Unit = {},
    ) {
        if (!provider.requiresNetwork) {
            onFinished("Selected provider operates locally without remote download.")
            return
        }
        if (!settings.connectionAuthorized) {
            onFinished("Enable 'Authorize Live Connection' first to transmit credentials.")
            return
        }
        if (primaryId.isBlank() || secret.isBlank()) {
            onFinished("Enter or save valid Rapaport Username & Password first.")
            return
        }
        isSyncing = true
        scope.launch {
            val nowStamp = DiamondPriceStore.nowUtcStamp()
            val nowMs = System.currentTimeMillis()
            val dual = withContext(Dispatchers.IO) {
                DiamondPriceProviderClient.downloadBothLists(
                    provider = provider,
                    username = primaryId,
                    password = secret,
                    importedAtUtc = nowStamp,
                )
            }

            val messages = mutableListOf<String>()
            val errors = mutableListOf<String>()
            withContext(Dispatchers.IO) {
                if (dual.roundOutcome.success && dual.roundOutcome.preview != null) {
                    DiamondPriceStore.commitPriceList(
                        context = context,
                        shape = DiamondBenchmarkShape.Round,
                        provider = provider,
                        sourceFormat = dual.roundOutcome.sourceFormat,
                        publicationDate = dual.roundOutcome.preview.publicationDate,
                        rawChecksumSource = dual.roundOutcome.rawChecksumSource,
                        entries = dual.roundOutcome.preview.entries,
                    )
                    messages += dual.roundOutcome.message
                } else {
                    errors += "Round: ${dual.roundOutcome.message}"
                }
                if (dual.pearOutcome.success && dual.pearOutcome.preview != null) {
                    DiamondPriceStore.commitPriceList(
                        context = context,
                        shape = DiamondBenchmarkShape.Pear,
                        provider = provider,
                        sourceFormat = dual.pearOutcome.sourceFormat,
                        publicationDate = dual.pearOutcome.preview.publicationDate,
                        rawChecksumSource = dual.pearOutcome.rawChecksumSource,
                        entries = dual.pearOutcome.preview.entries,
                    )
                    messages += dual.pearOutcome.message
                } else {
                    errors += "Pear: ${dual.pearOutcome.message}"
                }
                val latest = DiamondPriceStore.loadSyncMetadata(context)
                val nextMeta = latest.copy(
                    lastAttemptedSyncUtc = nowStamp,
                    lastAttemptEpochMs = nowMs,
                    lastSyncStatus = when {
                        dual.bothSuccess -> "Updated Round & Pear (${provider.label})"
                        dual.anySuccess -> "Partial update (${messages.joinToString("; ")})"
                        else -> "Update failed — previous valid cache preserved"
                    },
                    lastSyncError = errors.joinToString(" · "),
                    activeProvider = provider,
                    isConnected = dual.anySuccess,
                )
                DiamondPriceStore.saveSyncMetadata(context, nextMeta)
            }
            activeEntries = withContext(Dispatchers.IO) { DiamondPriceStore.loadActiveEntries(context) }
            allPriceLists = withContext(Dispatchers.IO) { DiamondPriceStore.loadAllPriceLists(context) }
            syncMeta = DiamondPriceStore.loadSyncMetadata(context)
            selectedHistoricalListId = null
            isSyncing = false
            val summary = (messages + errors).joinToString(" | ")
            statusBanner = summary
            onFinished(summary)
        }
    }

    // Opt-in automatic sync check on screen open (STRICTLY OFF by default)
    LaunchedEffect(settings.autoSyncFrequency, settings.connectionAuthorized, syncMeta.activeProvider) {
        if (syncMeta.activeProvider.requiresNetwork &&
            DiamondPriceProviderClient.shouldRunAutoSync(
                frequency = settings.autoSyncFrequency,
                autoSyncAuthorized = settings.connectionAuthorized,
                lastAttemptEpochMs = syncMeta.lastAttemptEpochMs,
                nowEpochMs = System.currentTimeMillis(),
            )
        ) {
            val stored = withContext(Dispatchers.IO) { DiamondKeystoreCredentialStore.loadCredentials(context) }
            if (stored != null && stored.provider == syncMeta.activeProvider &&
                stored.primaryId.isNotBlank() && stored.secret.isNotBlank()
            ) {
                performLiveDownload(stored.provider, stored.primaryId, stored.secret)
            }
        }
    }

    // Deep-link handling from Universal Tool Finder or Weight Estimator
    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim().lowercase()
        when {
            q.startsWith("subtool:matrix") -> activeTab = DiamondCalcTab.Matrix
            q.startsWith("subtool:memory") -> activeTab = DiamondCalcTab.Memory
            q.startsWith("subtool:setup") || q.startsWith("subtool:import") -> activeTab = DiamondCalcTab.SetupSettings
            q.startsWith("weight:") -> {
                val w = q.substringAfter("weight:").trim()
                if (DiamondPriceEngine.parseDecimal(w) != null) {
                    weightText = w
                    statusBanner = "Estimated carat weight ($w ct) transferred from Weight Estimator."
                }
            }
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw.isNullOrBlank()) {
                    statusBanner = "Could not read selected CSV file."
                } else {
                    pendingCsvRaw = raw
                    pendingImportScale = null
                    pendingImportPreview = DiamondPriceListParser.inspectAndParseCsv(
                        rawText = raw,
                        priceListId = "preview",
                        sourceLabel = "Authorized Local CSV",
                        importedAtUtc = DiamondPriceStore.nowUtcStamp(),
                        explicitScale = null,
                    )
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && !content.isNullOrBlank()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(content.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                statusBanner = if (ok) "Exported validated CSV file cleanly via Android Storage Access Framework."
                else "Could not write CSV file to selected destination."
            }
        }
    }

    val weightBd = DiamondPriceEngine.parseDecimal(weightText)?.takeIf { it > BigDecimal.ZERO }
    val effectiveEntries = remember(activeEntries, syncMeta.activeProvider, selectedHistoricalListId, selectedHistoricalEntries) {
        when {
            selectedHistoricalListId != null && selectedHistoricalEntries.isNotEmpty() -> selectedHistoricalEntries
            syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture -> DiamondFictionalFixtures.buildFixtureEntries()
            else -> activeEntries
        }
    }

    val lookup = remember(
        effectiveEntries, benchmarkShape, weightBd, colorGrade, clarityGrade, settings.mapFlToIf, settings.enableList10,
    ) {
        DiamondPriceEngine.lookupBenchmark(
            entries = effectiveEntries,
            benchmarkShape = benchmarkShape,
            weightCt = weightBd,
            colorGrade = colorGrade,
            clarityGrade = clarityGrade,
            mapFlToIf = settings.mapFlToIf,
            enableList10 = settings.enableList10,
        )
    }

    val historicalComparison = remember(
        lookup, previousShapeEntries, benchmarkShape, weightBd, colorGrade, clarityGrade,
        settings.mapFlToIf, settings.enableList10, selectedHistoricalListId,
    ) {
        if (selectedHistoricalListId != null || previousShapeEntries.isEmpty() || lookup.matchedEntry == null || weightBd == null) {
            null
        } else {
            val prevLookup = DiamondPriceEngine.lookupBenchmark(
                entries = previousShapeEntries,
                benchmarkShape = benchmarkShape,
                weightCt = weightBd,
                colorGrade = colorGrade,
                clarityGrade = clarityGrade,
                mapFlToIf = settings.mapFlToIf,
                enableList10 = settings.enableList10,
            )
            DiamondPriceEngine.compareHistoricalBenchmark(lookup, prevLookup)
        }
    }

    val matchedEntry = lookup.matchedEntry
    val useActiveListBenchmark = syncMeta.activeProvider != DiamondPriceProviderMode.Manual && matchedEntry != null
    val activeBenchmarkPerCt: BigDecimal? = if (useActiveListBenchmark) {
        matchedEntry?.pricePerCarat
    } else {
        DiamondPriceEngine.parseDecimal(manualReferenceText)?.takeIf { it > BigDecimal.ZERO }
    }

    val currentSourceLabel = when {
        selectedHistoricalListId != null && matchedEntry != null ->
            "Historical List (${matchedEntry.pricingSource})"
        syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture && matchedEntry != null ->
            "Fictional Demo (NOT Real Prices)"
        useActiveListBenchmark -> matchedEntry?.pricingSource ?: syncMeta.activeProvider.label
        activeBenchmarkPerCt != null -> "Manual Reference Price"
        else -> "Manual Pricing (Direct)"
    }
    val currentPubDate = if (useActiveListBenchmark) {
        matchedEntry?.publicationDate ?: "Unknown"
    } else {
        "Manual"
    }
    val activeFreshness = remember(currentPubDate, useActiveListBenchmark, selectedHistoricalListId) {
        when {
            selectedHistoricalListId != null -> "Historical Snapshot"
            !useActiveListBenchmark -> "Offline Manual Ready"
            else -> DiamondPriceStore.evaluateFreshnessLabel(currentPubDate)
        }
    }

    fun syncDerivedFields(res: DiamondPriceCalculationResult, skipField: DiamondEditableField?) {
        if (!res.valid) {
            if (weightBd == null) {
                if (skipField != DiamondEditableField.NetPerCt) netPerCtText = ""
                if (skipField != DiamondEditableField.NetTotal) netTotalText = ""
            }
            return
        }
        if (skipField != DiamondEditableField.AdjustmentPct) {
            discountText = res.adjustmentPct?.setScale(settings.adjustmentDecimals, RoundingMode.HALF_UP)
                ?.stripTrailingZeros()?.let { if (it.compareTo(BigDecimal.ZERO) == 0) "0" else it.toPlainString() } ?: ""
        }
        if (skipField != DiamondEditableField.NetPerCt) {
            netPerCtText = DiamondPriceEngine.formatCurrency(res.netPerCt, settings.currencyDecimals)
        }
        if (skipField != DiamondEditableField.NetTotal) {
            netTotalText = DiamondPriceEngine.formatCurrency(res.netTotal, settings.currencyDecimals)
        }
    }

    fun applyAdjustmentValue(next: BigDecimal) {
        val clean = next.stripTrailingZeros().let { if (it.compareTo(BigDecimal.ZERO) == 0) "0" else it.toPlainString() }
        discountText = clean
        lastEditedField = DiamondEditableField.AdjustmentPct
        if (weightBd != null && activeBenchmarkPerCt != null) {
            val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, next)
            syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
        }
    }

    fun recalcFromSpecChange() {
        if (weightBd == null) {
            netPerCtText = ""
            netTotalText = ""
            return
        }
        val res = DiamondPriceEngine.recalculateForLockMode(
            lockMode = lockMode,
            weightCt = weightBd,
            benchmarkPerCt = activeBenchmarkPerCt,
            currentAdjustmentPct = DiamondPriceEngine.parseDecimal(discountText),
            currentNetPerCt = DiamondPriceEngine.parseDecimal(netPerCtText),
            currentNetTotal = DiamondPriceEngine.parseDecimal(netTotalText),
        )
        syncDerivedFields(res, skipField = null)
    }

    LaunchedEffect(
        weightText, activeBenchmarkPerCt, lockMode, colorGrade, clarityGrade,
        benchmarkShape, settings.enableList10, selectedHistoricalListId,
    ) {
        recalcFromSpecChange()
    }

    val liveResult = remember(
        weightBd, activeBenchmarkPerCt, discountText, netPerCtText, netTotalText, lastEditedField,
    ) {
        if (weightBd == null) {
            DiamondPriceCalculationResult(false, "Enter carat weight to calculate pricing.")
        } else {
            when (lastEditedField) {
                DiamondEditableField.AdjustmentPct -> {
                    if (activeBenchmarkPerCt != null) {
                        DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(discountText))
                    } else {
                        DiamondPriceEngine.calculateFromNetPerCt(weightBd, null, DiamondPriceEngine.parseDecimal(netPerCtText))
                    }
                }
                DiamondEditableField.NetPerCt ->
                    DiamondPriceEngine.calculateFromNetPerCt(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(netPerCtText))
                DiamondEditableField.NetTotal ->
                    DiamondPriceEngine.calculateFromNetTotal(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(netTotalText))
            }
        }
    }

    val presets = remember(settings.customPresetsCsv) { DiamondPriceEngine.parsePresetsCsv(settings.customPresetsCsv) }

    fun startNewCalculation() {
        shape = settings.defaultShape
        benchmarkShape = settings.defaultShape.defaultBenchmark
        manualBenchmarkOverride = false
        weightText = ""
        colorGrade = settings.defaultColor
        clarityGrade = settings.defaultClarity
        discountText = settings.defaultDiscountPct
        netPerCtText = ""
        netTotalText = ""
        manualReferenceText = ""
        purchasePerCtText = ""
        purchaseTotalText = ""
        sellingPerCtText = ""
        sellingTotalText = ""
        expensesText = ""
        calculationNoteText = ""
        selectedHistoricalListId = null
        lastEditedField = DiamondEditableField.AdjustmentPct
        lockMode = settings.defaultLockMode
        markupResetTrigger++
        activeTab = DiamondCalcTab.Calculator
        statusBanner = "Started new calculation — carat weight cleared; defaults, price lists, credentials, and Memory preserved."
    }

    Column(Modifier.fillMaxSize()) {
        // Pinned Workbench Header (Always accessible without scrolling — New Calculation button + Tabs)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (settings.enableList10) "List 10 ON (>=10 ct)" else "Traditional List 5",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    FilledTonalButton(
                        onClick = { startNewCalculation() },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "New Calculation",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        NoWrapLabel("New Calculation")
                    }
                }
                PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
                    DiamondCalcTab.entries.forEach { tab ->
                        val label = if (tab == DiamondCalcTab.Memory) "${tab.label} (${memoryItems.size})" else tab.label
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            text = { NoWrapLabel(label) },
                        )
                    }
                }
            }
        }

        when (activeTab) {
            DiamondCalcTab.Calculator -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Compact Dealer Status Bar (Source, Convention, Dates, Historical Switcher)
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "$currentSourceLabel · $activeFreshness",
                                    titleStyle = MaterialTheme.typography.titleSmall,
                                    titleFontWeight = FontWeight.Bold,
                                    subtitle = "Convention: ${if (settings.enableList10) "List 10 ON (>=10 ct)" else "Traditional List 5"} · Round: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo" else syncMeta.roundPublicationDate} · Pear: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo" else syncMeta.pearPublicationDate}",
                                ) {
                                    ResponsiveActionRow(horizontalSpacing = 6.dp) {
                                        if (syncMeta.activeProvider.requiresNetwork && settings.connectionAuthorized) {
                                            FilledTonalButton(
                                                enabled = !isSyncing,
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                onClick = {
                                                    scope.launch {
                                                        val stored = withContext(Dispatchers.IO) { DiamondKeystoreCredentialStore.loadCredentials(context) }
                                                        if (stored != null) {
                                                            performLiveDownload(syncMeta.activeProvider, stored.primaryId, stored.secret)
                                                        } else {
                                                            activeTab = DiamondCalcTab.SetupSettings
                                                            statusBanner = "Enter credentials in Setup & Settings to update lists."
                                                        }
                                                    }
                                                },
                                            ) { NoWrapLabel(if (isSyncing) "Updating..." else "Update Lists") }
                                        }
                                        OutlinedButton(
                                            onClick = { activeTab = DiamondCalcTab.SetupSettings },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) { NoWrapLabel("Setup") }
                                    }
                                }

                                // Optional Historical List selector bar if retained historical snapshots exist for this shape
                                val shapeHistory = remember(allPriceLists, benchmarkShape) {
                                    allPriceLists.filter { it.benchmarkShape == benchmarkShape }
                                }
                                if (shapeHistory.size > 1 && syncMeta.activeProvider != DiamondPriceProviderMode.FictionalFixture) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("List:", style = MaterialTheme.typography.labelSmall)
                                        FilterChip(
                                            selected = selectedHistoricalListId == null,
                                            onClick = { selectedHistoricalListId = null },
                                            label = { NoWrapLabel("Current", style = MaterialTheme.typography.labelSmall) },
                                        )
                                        shapeHistory.filter { !it.activeStatus }.take(6).forEach { hist ->
                                            FilterChip(
                                                selected = selectedHistoricalListId == hist.id,
                                                onClick = { selectedHistoricalListId = hist.id },
                                                label = { NoWrapLabel(hist.publicationDate, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Primary Diamond Specification Controls (19 Shapes, BLANK Carat Weight, Benchmark, Color, Clarity)
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Shape (${shape.label})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    DiamondCalcShape.entries.forEach { sh ->
                                        FilterChip(
                                            selected = shape == sh,
                                            onClick = {
                                                shape = sh
                                                if (!manualBenchmarkOverride) benchmarkShape = sh.defaultBenchmark
                                            },
                                            label = { NoWrapLabel(sh.label, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it },
                                    label = { Text("Carat Weight") },
                                    placeholder = { Text("Enter Carat Weight") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                    DiamondBenchmarkShape.entries.forEach { bs ->
                                        FilterChip(
                                            selected = benchmarkShape == bs,
                                            onClick = {
                                                benchmarkShape = bs
                                                manualBenchmarkOverride = true
                                                selectedHistoricalListId = null
                                            },
                                            label = { NoWrapLabel("Ref: ${bs.label}", style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenWeightEstimator,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel("Est. Weight") }
                                }

                                Text("Color Grade ($colorGrade)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                AdaptiveCompactTileGrid(
                                    items = DiamondPriceEngine.COLOR_GRADES,
                                    selectedItem = colorGrade,
                                    labelOf = { it },
                                    onSelect = { colorGrade = it },
                                    minCellWidthDp = 46.dp,
                                    minColumns = 5,
                                    maxColumns = 12,
                                )

                                Text("Clarity Grade ($clarityGrade)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                AdaptiveCompactTileGrid(
                                    items = DiamondPriceEngine.CLARITY_GRADES,
                                    selectedItem = clarityGrade,
                                    labelOf = { it },
                                    onSelect = { clarityGrade = it },
                                    minCellWidthDp = 58.dp,
                                    minColumns = 4,
                                    maxColumns = 12,
                                )
                                if (clarityGrade == "SI3") {
                                    Text(DiamondPriceEngine.SI3_COMMERCIAL_NOTE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }

                    // 3. Manual Reference Input (ONLY shown when Manual mode or when weight is entered & neither List 5 nor List 10 exists)
                    if (!useActiveListBenchmark) {
                        item {
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val refTitle = when {
                                        weightBd == null && syncMeta.activeProvider != DiamondPriceProviderMode.Manual ->
                                            "Enter Carat Weight above to look up ${benchmarkShape.key} benchmark (or enter Manual Reference below)"
                                        syncMeta.activeProvider == DiamondPriceProviderMode.Manual ->
                                            "Manual Reference (Offline)"
                                        else ->
                                            "Manual Reference · ${lookup.statusNote}"
                                    }
                                    Text(refTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    OutlinedTextField(
                                        value = manualReferenceText,
                                        onValueChange = { manualReferenceText = it },
                                        label = { Text("Reference USD / Carat (Optional)") },
                                        placeholder = { Text("e.g. 10000") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // 4. Interactive Discount/Premium Carousel + Bidirectional Pricing Engine
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "Discount / Premium & Bidirectional Pricing",
                                    titleStyle = MaterialTheme.typography.titleSmall,
                                    titleFontWeight = FontWeight.Bold,
                                ) {
                                    ResponsiveChipFlow(horizontalSpacing = 4.dp) {
                                        DiamondCalcLockMode.entries.forEach { lm ->
                                            FilterChip(
                                                selected = lockMode == lm,
                                                onClick = { lockMode = lm },
                                                label = { NoWrapLabel(lm.label, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }

                                // Primary Interactive Carousel / Optional Slider / Fine +/- / Quick Presets
                                DiamondAdjustmentInteractiveControl(
                                    currentAdj = DiamondPriceEngine.parseDecimal(discountText),
                                    enabled = activeBenchmarkPerCt != null || syncMeta.activeProvider != DiamondPriceProviderMode.Manual,
                                    controlType = settings.adjustmentControlType,
                                    precision = settings.adjustmentPrecision,
                                    hapticsEnabled = settings.hapticFeedbackEnabled,
                                    showQuickPresets = settings.showQuickPresets,
                                    presets = presets,
                                    onSelectAdjustment = { next -> applyAdjustmentValue(next) },
                                    onChangeControlType = { nextType ->
                                        settings = settings.copy(adjustmentControlType = nextType)
                                        DiamondPriceStore.saveSettings(context, settings)
                                    },
                                    onChangePrecision = { nextPrec ->
                                        settings = settings.copy(adjustmentPrecision = nextPrec)
                                        DiamondPriceStore.saveSettings(context, settings)
                                    },
                                )

                                // Responsive 3-field Bidirectional Numeric Inputs
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val stackFields = maxWidth < 380.dp
                                    if (stackFields) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DiamondBidirectionalField(
                                                label = "Adj %",
                                                value = discountText,
                                                enabled = activeBenchmarkPerCt != null || weightBd == null,
                                                onChange = { raw ->
                                                    discountText = raw
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            DiamondBidirectionalField(
                                                label = "Net $/ct",
                                                value = netPerCtText,
                                                enabled = weightBd != null,
                                                onChange = { raw ->
                                                    netPerCtText = raw
                                                    lastEditedField = DiamondEditableField.NetPerCt
                                                    val res = DiamondPriceEngine.calculateFromNetPerCt(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.NetPerCt)
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            DiamondBidirectionalField(
                                                label = "Net Total $",
                                                value = netTotalText,
                                                enabled = weightBd != null,
                                                onChange = { raw ->
                                                    netTotalText = raw
                                                    lastEditedField = DiamondEditableField.NetTotal
                                                    val res = DiamondPriceEngine.calculateFromNetTotal(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.NetTotal)
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    } else {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DiamondBidirectionalField(
                                                label = "Adj %",
                                                value = discountText,
                                                enabled = activeBenchmarkPerCt != null || weightBd == null,
                                                onChange = { raw ->
                                                    discountText = raw
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                modifier = Modifier.weight(0.95f),
                                            )
                                            DiamondBidirectionalField(
                                                label = "Net $/ct",
                                                value = netPerCtText,
                                                enabled = weightBd != null,
                                                onChange = { raw ->
                                                    netPerCtText = raw
                                                    lastEditedField = DiamondEditableField.NetPerCt
                                                    val res = DiamondPriceEngine.calculateFromNetPerCt(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.NetPerCt)
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                            DiamondBidirectionalField(
                                                label = "Net Total $",
                                                value = netTotalText,
                                                enabled = weightBd != null,
                                                onChange = { raw ->
                                                    netTotalText = raw
                                                    lastEditedField = DiamondEditableField.NetTotal
                                                    val res = DiamondPriceEngine.calculateFromNetTotal(weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.NetTotal)
                                                },
                                                modifier = Modifier.weight(1.05f),
                                            )
                                        }
                                    }
                                }

                                if (weightBd == null) {
                                    Text(
                                        "Enter a valid carat weight above to compute benchmark and net USD totals.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else if (!liveResult.valid) {
                                    Text(
                                        liveResult.errorMessage ?: "Enter a positive benchmark or net price to calculate.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                // Optional Calculation Note (saved with M+)
                                OutlinedTextField(
                                    value = calculationNoteText,
                                    onValueChange = { calculationNoteText = it },
                                    label = { Text("Optional Stone / Deal Note (for Memory)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                // Copy Format + Copy + M+ Save + Clear/Reset
                                ResponsiveChipFlow(horizontalSpacing = 6.dp) {
                                    DiamondCopyFormat.entries.forEach { fmt ->
                                        FilterChip(
                                            selected = copyFormat == fmt,
                                            onClick = { copyFormat = fmt },
                                            label = { NoWrapLabel(fmt.label, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                ResponsiveActionRow {
                                    FilledTonalButton(
                                        enabled = liveResult.valid,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = {
                                            val text = DiamondPriceEngine.formatCopyText(
                                                format = copyFormat,
                                                shape = shape,
                                                benchmarkShape = benchmarkShape,
                                                colorGrade = colorGrade,
                                                clarityGrade = clarityGrade,
                                                result = liveResult,
                                                sourceLabel = currentSourceLabel,
                                                publicationDate = currentPubDate,
                                                bracketLabel = lookup.bracketLabel,
                                                convention = lookup.convention,
                                            )
                                            context.getSystemService(ClipboardManager::class.java)
                                                ?.setPrimaryClip(ClipData.newPlainText("Diamond Price", text))
                                            statusBanner = "Copied (${copyFormat.label}): $text"
                                        },
                                    ) { NoWrapLabel("Copy") }

                                    if (liveResult.valid) {
                                        TransferToSharedRecordButton(buttonLabel = "Save to Record") { itemId, compId ->
                                            CalculationTransferAdapter.diamondPriceEvent(
                                                itemId = itemId,
                                                componentId = compId,
                                                shape = shape.label,
                                                carat = liveResult.weightCt.toDouble(),
                                                color = colorGrade,
                                                clarity = clarityGrade,
                                                pricePerCt = liveResult.netPerCt.toDouble(),
                                                totalPrice = liveResult.netTotal.toDouble(),
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        enabled = liveResult.valid,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = {
                                            val pTot = DiamondPriceEngine.parseDecimal(purchaseTotalText)
                                            val sTot = DiamondPriceEngine.parseDecimal(sellingTotalText)
                                            val exp = DiamondPriceEngine.parseDecimal(expensesText) ?: BigDecimal.ZERO
                                            val profitSnap = if (pTot != null && sTot != null) {
                                                DiamondPriceEngine.calculateTradeProfit(weightBd, activeBenchmarkPerCt, pTot, sTot, exp)
                                            } else null
                                            val item = DiamondMemoryItem(
                                                id = "mem_${System.currentTimeMillis()}",
                                                savedAtUtc = DiamondPriceStore.nowUtcStamp(),
                                                shape = shape,
                                                benchmarkShape = benchmarkShape,
                                                weightCt = liveResult.weightCt.toPlainString(),
                                                colorGrade = colorGrade,
                                                clarityGrade = clarityGrade,
                                                referencePerCt = liveResult.benchmarkPerCt?.let { DiamondPriceEngine.formatCurrency(it, settings.currencyDecimals) },
                                                publicationDate = currentPubDate,
                                                sourceLabel = currentSourceLabel,
                                                adjustmentPct = liveResult.adjustmentPct?.let { DiamondPriceEngine.formatPercent(it, settings.adjustmentDecimals) },
                                                netPerCt = DiamondPriceEngine.formatCurrency(liveResult.netPerCt, settings.currencyDecimals),
                                                netTotal = DiamondPriceEngine.formatCurrency(liveResult.netTotal, settings.currencyDecimals),
                                                referenceBracketLabel = lookup.bracketLabel.orEmpty(),
                                                pricingConvention = lookup.convention.label,
                                                benchmarkTotal = liveResult.benchmarkTotal?.let { DiamondPriceEngine.formatCurrency(it, settings.currencyDecimals) }.orEmpty(),
                                                purchasePerCt = purchasePerCtText,
                                                purchaseTotal = purchaseTotalText,
                                                sellingPerCt = sellingPerCtText,
                                                sellingTotal = sellingTotalText,
                                                additionalExpenses = expensesText,
                                                grossProfit = profitSnap?.takeIf { it.valid }?.let { DiamondPriceEngine.formatCurrency(it.grossProfit, settings.currencyDecimals) }.orEmpty(),
                                                netProfit = profitSnap?.takeIf { it.valid }?.let { DiamondPriceEngine.formatCurrency(it.netProfit, settings.currencyDecimals) }.orEmpty(),
                                                markupPct = profitSnap?.takeIf { it.valid }?.netMarkupPct?.let { DiamondPriceEngine.formatPercent(it, 2) }.orEmpty(),
                                                marginPct = profitSnap?.takeIf { it.valid }?.netMarginPct?.let { DiamondPriceEngine.formatPercent(it, 2) }.orEmpty(),
                                                notes = calculationNoteText.trim(),
                                            )
                                            memoryItems = DiamondPriceStore.addMemoryItem(context, item)
                                            statusBanner = "Saved to Memory (${memoryItems.size} entries)."
                                        },
                                    ) { NoWrapLabel("M+ Save") }
                                }
                                statusBanner?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // 5. Pricing Transparency, Convention, Currency Conversion & Historical Comparison Card
                    if (weightBd != null) {
                        item {
                            DiamondPricingTransparencyCard(
                                shape = shape,
                                benchmarkShape = benchmarkShape,
                                weightBd = weightBd,
                                colorGrade = colorGrade,
                                clarityGrade = clarityGrade,
                                lookup = lookup,
                                result = liveResult,
                                sourceLabel = currentSourceLabel,
                                publicationDate = currentPubDate,
                                currencyDecimals = settings.currencyDecimals,
                                adjustmentDecimals = settings.adjustmentDecimals,
                                historicalComparison = historicalComparison,
                                settings = settings,
                            )
                        }
                    }

                    // 6. Optional Quick Markup Controls (Section 8)
                    if (settings.showMarkupControls) {
                        item {
                            DiamondQuickMarkupCard(
                                weightBd = weightBd,
                                benchmarkPerCt = activeBenchmarkPerCt,
                                adjustedPurchasePerCt = if (liveResult.valid) liveResult.netPerCt else null,
                                settings = settings,
                                resetTrigger = markupResetTrigger,
                                onApplySellingToTrading = { sellPerCt, sellTotal ->
                                    if (liveResult.valid && purchaseTotalText.isBlank()) {
                                        purchasePerCtText = DiamondPriceEngine.formatCurrency(liveResult.netPerCt, settings.currencyDecimals)
                                        purchaseTotalText = DiamondPriceEngine.formatCurrency(liveResult.netTotal, settings.currencyDecimals)
                                    }
                                    sellingPerCtText = DiamondPriceEngine.formatCurrency(sellPerCt, settings.currencyDecimals)
                                    sellingTotalText = DiamondPriceEngine.formatCurrency(sellTotal, settings.currencyDecimals)
                                    tradingExpanded = true
                                    statusBanner = "Applied markup selling price to Purchase / Profit Calculator."
                                },
                                onChangeBasis = { basis ->
                                    settings = settings.copy(markupBasis = basis)
                                    DiamondPriceStore.saveSettings(context, settings)
                                },
                            )
                        }
                    }

                    // 7. Expandable Purchase Cost, Selling Price & Profit Calculator (Section 9 — collapsed by default)
                    item {
                        DiamondTradingProfitCard(
                            expanded = tradingExpanded,
                            onToggleExpanded = { tradingExpanded = !tradingExpanded },
                            weightBd = weightBd,
                            benchmarkPerCt = activeBenchmarkPerCt,
                            netPerCt = if (liveResult.valid) liveResult.netPerCt else null,
                            netTotal = if (liveResult.valid) liveResult.netTotal else null,
                            purchasePerCtText = purchasePerCtText,
                            purchaseTotalText = purchaseTotalText,
                            sellingPerCtText = sellingPerCtText,
                            sellingTotalText = sellingTotalText,
                            expensesText = expensesText,
                            currencyDecimals = settings.currencyDecimals,
                            onPurchasePerCtChange = { raw ->
                                purchasePerCtText = raw
                                val p = DiamondPriceEngine.parseDecimal(raw)
                                if (p != null && weightBd != null) {
                                    purchaseTotalText = DiamondPriceEngine.formatCurrency(p.multiply(weightBd, DiamondPriceEngine.MC), settings.currencyDecimals)
                                }
                            },
                            onPurchaseTotalChange = { raw ->
                                purchaseTotalText = raw
                                val t = DiamondPriceEngine.parseDecimal(raw)
                                if (t != null && weightBd != null) {
                                    purchasePerCtText = DiamondPriceEngine.formatCurrency(t.divide(weightBd, DiamondPriceEngine.MC), settings.currencyDecimals)
                                }
                            },
                            onSellingPerCtChange = { raw ->
                                sellingPerCtText = raw
                                val s = DiamondPriceEngine.parseDecimal(raw)
                                if (s != null && weightBd != null) {
                                    sellingTotalText = DiamondPriceEngine.formatCurrency(s.multiply(weightBd, DiamondPriceEngine.MC), settings.currencyDecimals)
                                }
                            },
                            onSellingTotalChange = { raw ->
                                sellingTotalText = raw
                                val t = DiamondPriceEngine.parseDecimal(raw)
                                if (t != null && weightBd != null) {
                                    sellingPerCtText = DiamondPriceEngine.formatCurrency(t.divide(weightBd, DiamondPriceEngine.MC), settings.currencyDecimals)
                                }
                            },
                            onExpensesChange = { expensesText = it },
                            onFillPurchaseFromNet = {
                                if (liveResult.valid) {
                                    purchasePerCtText = DiamondPriceEngine.formatCurrency(liveResult.netPerCt, settings.currencyDecimals)
                                    purchaseTotalText = DiamondPriceEngine.formatCurrency(liveResult.netTotal, settings.currencyDecimals)
                                }
                            },
                            onFillSellingFromNet = {
                                if (liveResult.valid) {
                                    sellingPerCtText = DiamondPriceEngine.formatCurrency(liveResult.netPerCt, settings.currencyDecimals)
                                    sellingTotalText = DiamondPriceEngine.formatCurrency(liveResult.netTotal, settings.currencyDecimals)
                                }
                            },
                            onClearTrading = {
                                purchasePerCtText = ""
                                purchaseTotalText = ""
                                sellingPerCtText = ""
                                sellingTotalText = ""
                                expensesText = ""
                            },
                        )
                    }

                    // 8. Compact Expandable Notes & Required Provider Disclosure
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "Benchmark Notes & Provider Disclosure",
                                    titleStyle = MaterialTheme.typography.labelLarge,
                                ) {
                                    TextButton(
                                        onClick = { showCalcNotes = !showCalcNotes },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel(if (showCalcNotes) "Hide Notes" else "Show Notes") }
                                }
                                if (showCalcNotes) {
                                    Text("• Traditional List 5 (default): diamonds >= 6.00 ct reference the 5.00–5.99 ct price/ct table while multiplying by the actual diamond weight. Enable 10-Carat Price List in Setup & Settings to use List 10 for >= 10.00 ct stones when available.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("• ${DiamondPriceEngine.PEAR_BENCHMARK_NOTE}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("• ${DiamondPriceEngine.FANCY_LGD_GUARDRAIL_NOTE}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    DiamondPriceEngine.REQUIRED_PROVIDER_DISCLOSURE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            DiamondCalcTab.Matrix -> {
                DiamondPriceMatrixTab(
                    entries = effectiveEntries,
                    allPriceLists = allPriceLists,
                    selectedHistoricalListId = selectedHistoricalListId,
                    onSelectHistoricalList = { selectedHistoricalListId = it },
                    providerMode = syncMeta.activeProvider,
                    enableList10 = settings.enableList10,
                    mapFlToIf = settings.mapFlToIf,
                    actualWeightBd = weightBd,
                    activeAdjPct = DiamondPriceEngine.parseDecimal(discountText) ?: BigDecimal.ZERO,
                    selectedColor = colorGrade,
                    selectedClarity = clarityGrade,
                    initialShape = benchmarkShape,
                    showHundreds = settings.showMatrixInHundreds,
                    onToggleHundreds = { v ->
                        settings = settings.copy(showMatrixInHundreds = v)
                        DiamondPriceStore.saveSettings(context, settings)
                    },
                    onSelectCell = { entry, preserveWeight ->
                        benchmarkShape = entry.benchmarkShape
                        manualBenchmarkOverride = true
                        if (!preserveWeight || weightBd == null) {
                            weightText = entry.minimumCarat.toPlainString()
                        }
                        colorGrade = entry.colorGrade
                        clarityGrade = entry.clarityGrade
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Loaded ${entry.benchmarkShape.key} ${entry.minimumCarat}–${entry.maximumCarat} ct ${entry.colorGrade} ${entry.clarityGrade}."
                    },
                    onOpenSetup = { activeTab = DiamondCalcTab.SetupSettings },
                )
            }

            DiamondCalcTab.Memory -> {
                DiamondMemoryTab(
                    items = memoryItems,
                    activeEntries = effectiveEntries,
                    enableList10 = settings.enableList10,
                    mapFlToIf = settings.mapFlToIf,
                    currencyDecimals = settings.currencyDecimals,
                    onRestoreOriginal = { item ->
                        shape = item.shape
                        benchmarkShape = item.benchmarkShape
                        manualBenchmarkOverride = true
                        weightText = item.weightCt
                        colorGrade = item.colorGrade
                        clarityGrade = item.clarityGrade
                        item.referencePerCt?.let { manualReferenceText = it }
                        netPerCtText = item.netPerCt
                        netTotalText = item.netTotal
                        purchasePerCtText = item.purchasePerCt
                        purchaseTotalText = item.purchaseTotal
                        sellingPerCtText = item.sellingPerCt
                        sellingTotalText = item.sellingTotal
                        expensesText = item.additionalExpenses
                        calculationNoteText = item.notes
                        item.adjustmentPct?.let {
                            discountText = it.replace("%", "").replace("+", "").trim()
                            lastEditedField = DiamondEditableField.AdjustmentPct
                        } ?: run {
                            lastEditedField = DiamondEditableField.NetPerCt
                        }
                        if (item.purchaseTotal.isNotBlank() || item.sellingTotal.isNotBlank()) {
                            tradingExpanded = true
                        }
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Restored original saved snapshot (${item.weightCt} ct ${item.shape.label} ${item.colorGrade} ${item.clarityGrade} · ${item.publicationDate})."
                    },
                    onRecalculateLatest = { item ->
                        shape = item.shape
                        benchmarkShape = item.benchmarkShape
                        manualBenchmarkOverride = true
                        selectedHistoricalListId = null
                        weightText = item.weightCt
                        colorGrade = item.colorGrade
                        clarityGrade = item.clarityGrade
                        discountText = item.adjustmentPct?.replace("%", "")?.replace("+", "")?.trim() ?: settings.defaultDiscountPct
                        lastEditedField = DiamondEditableField.AdjustmentPct
                        calculationNoteText = item.notes
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Recalculating ${item.weightCt} ct ${item.shape.label} ${item.colorGrade} ${item.clarityGrade} against current active price list (original memory snapshot untouched)."
                    },
                    onDuplicate = { item ->
                        val dup = item.copy(
                            id = "mem_${System.currentTimeMillis()}",
                            savedAtUtc = DiamondPriceStore.nowUtcStamp(),
                            notes = if (item.notes.isBlank()) "Copy" else "${item.notes} (Copy)",
                        )
                        memoryItems = DiamondPriceStore.addMemoryItem(context, dup)
                    },
                    onUpdateNote = { item, note ->
                        memoryItems = DiamondPriceStore.updateMemoryItem(context, item.copy(notes = note))
                    },
                    onDelete = { id -> memoryItems = DiamondPriceStore.deleteMemoryItem(context, id) },
                    onClearAll = { memoryItems = DiamondPriceStore.clearMemory(context) },
                )
            }

            DiamondCalcTab.SetupSettings -> {
                DiamondSetupAndSettingsTab(
                    settings = settings,
                    syncMeta = syncMeta,
                    activeEntries = activeEntries,
                    allPriceLists = allPriceLists,
                    isSyncing = isSyncing,
                    pendingPreview = pendingImportPreview,
                    pendingScale = pendingImportScale,
                    onUpdateSettings = { next ->
                        settings = next
                        DiamondPriceStore.saveSettings(context, next)
                    },
                    onSelectProvider = { nextProvider ->
                        val nextMeta = syncMeta.copy(activeProvider = nextProvider)
                        syncMeta = nextMeta
                        selectedHistoricalListId = null
                        DiamondPriceStore.saveSyncMetadata(context, nextMeta)
                        statusBanner = "Pricing provider set to ${nextProvider.label} (no automatic credentials transmitted)."
                    },
                    onTestConnection = { provider, primaryId, secret, onResult ->
                        if (!settings.connectionAuthorized) {
                            onResult(false, "Enable 'Authorize Live Connection' before testing Rapaport login.")
                        } else {
                            isSyncing = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    DiamondPriceProviderClient.testConnection(provider, primaryId, secret)
                                }
                                val diagSuffix = res.diagnostic?.let { " [${it.formatCompact()}]" }.orEmpty()
                                val updatedMeta = syncMeta.copy(
                                    lastAttemptedSyncUtc = DiamondPriceStore.nowUtcStamp(),
                                    lastSyncStatus = if (res.success) "Rapaport login verified" else "Login test failed",
                                    lastSyncError = if (res.success) "" else "${res.message}$diagSuffix",
                                    isConnected = res.success,
                                )
                                DiamondPriceStore.saveSyncMetadata(context, updatedMeta)
                                syncMeta = updatedMeta
                                isSyncing = false
                                onResult(res.success, if (res.success) res.message else "${res.message}$diagSuffix")
                            }
                        }
                    },
                    onDownloadLists = { provider, primaryId, secret, onDone ->
                        performLiveDownload(provider, primaryId, secret, onDone)
                    },
                    onDisconnectSession = {
                        val updated = syncMeta.copy(
                            isConnected = false,
                            lastSyncStatus = "Disconnected from Rapaport session",
                            lastSyncError = "",
                        )
                        DiamondPriceStore.saveSyncMetadata(context, updated)
                        syncMeta = updated
                    },
                    onPickCsv = { csvImportLauncher.launch(arrayOf("text/*", "application/csv", "*/*")) },
                    onChangePreviewScale = { sc ->
                        pendingImportScale = sc
                        val raw = pendingCsvRaw ?: return@DiamondSetupAndSettingsTab
                        pendingImportPreview = DiamondPriceListParser.inspectAndParseCsv(
                            rawText = raw,
                            priceListId = "preview",
                            sourceLabel = "Authorized Local CSV",
                            importedAtUtc = DiamondPriceStore.nowUtcStamp(),
                            explicitScale = sc,
                        )
                    },
                    onCommitCsvImport = {
                        val preview = pendingImportPreview ?: return@DiamondSetupAndSettingsTab
                        val raw = pendingCsvRaw ?: return@DiamondSetupAndSettingsTab
                        if (!preview.valid) return@DiamondSetupAndSettingsTab
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                DiamondBenchmarkShape.entries.forEach { sh ->
                                    val sub = preview.entries.filter { it.benchmarkShape == sh }
                                    if (sub.isNotEmpty()) {
                                        DiamondPriceStore.commitPriceList(
                                            context = context,
                                            shape = sh,
                                            provider = DiamondPriceProviderMode.AuthorizedCsv,
                                            sourceFormat = "CSV",
                                            publicationDate = preview.publicationDate,
                                            rawChecksumSource = raw,
                                            entries = sub,
                                        )
                                    }
                                }
                            }
                            activeEntries = withContext(Dispatchers.IO) { DiamondPriceStore.loadActiveEntries(context) }
                            allPriceLists = withContext(Dispatchers.IO) { DiamondPriceStore.loadAllPriceLists(context) }
                            syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                            pendingCsvRaw = null
                            pendingImportPreview = null
                            pendingImportScale = null
                            selectedHistoricalListId = null
                            statusBanner = "Committed ${preview.recordCount} validated pricing records locally."
                            activeTab = DiamondCalcTab.Calculator
                        }
                    },
                    onExportUserOwnedCsv = { meta, normalized ->
                        scope.launch {
                            val csvText = withContext(Dispatchers.IO) {
                                if (!meta.isUserOwned) null
                                else if (normalized) {
                                    val listEntries = DiamondPriceStore.loadEntriesForPriceList(context, meta.id)
                                    DiamondPriceListParser.formatNormalizedCsv(listEntries)
                                } else {
                                    DiamondPriceStore.readUserOwnedOriginalCsv(context, meta)
                                        ?: DiamondPriceListParser.formatNormalizedCsv(DiamondPriceStore.loadEntriesForPriceList(context, meta.id))
                                }
                            }
                            if (csvText.isNullOrBlank()) {
                                statusBanner = "Export is restricted to user-owned custom imported CSV files."
                            } else {
                                val suffix = if (normalized) "normalized" else "original"
                                val cleanDate = meta.publicationDate.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                pendingExportContent = csvText
                                csvExportLauncher.launch("MineralAtlas_${meta.benchmarkShape.key}_${cleanDate}_$suffix.csv")
                            }
                        }
                    },
                    onDeletePriceList = { listId ->
                        scope.launch {
                            withContext(Dispatchers.IO) { DiamondPriceStore.deletePriceList(context, listId) }
                            if (selectedHistoricalListId == listId) selectedHistoricalListId = null
                            refreshLocalRepository()
                            statusBanner = "Deleted selected local price list."
                        }
                    },
                    onPurgeHistorical = {
                        scope.launch {
                            withContext(Dispatchers.IO) { DiamondPriceStore.purgeHistoricalLists(context) }
                            selectedHistoricalListId = null
                            refreshLocalRepository()
                            statusBanner = "Deleted inactive historical price lists (current active lists preserved)."
                        }
                    },
                    onClearCache = {
                        DiamondPriceStore.clearAllCachedPriceLists(context)
                        activeEntries = emptyList()
                        allPriceLists = emptyList()
                        selectedHistoricalListId = null
                        syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                        statusBanner = "Cleared all locally cached diamond price lists."
                    },
                    onFetchExchangeRate = { code, onDone ->
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                DiamondPriceProviderClient.fetchUsdExchangeRate(code)
                            }
                            if (res.success && res.ratePerUsd != null) {
                                val updated = settings.copy(
                                    currencyEnabled = true,
                                    currencyCode = res.currencyCode,
                                    currencyRateToUsd = res.ratePerUsd,
                                    currencyRateSource = res.sourceLabel,
                                    currencyRateUpdatedUtc = DiamondPriceStore.nowUtcStamp(),
                                )
                                settings = updated
                                DiamondPriceStore.saveSettings(context, updated)
                            }
                            onDone(res.success, res.message)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DiamondBidirectionalField(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        label = { NoWrapLabel(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun DiamondPriceMatrixTab(
    entries: List<DiamondPriceEntry>,
    allPriceLists: List<DiamondPriceListMeta>,
    selectedHistoricalListId: String?,
    onSelectHistoricalList: (String?) -> Unit,
    providerMode: DiamondPriceProviderMode,
    enableList10: Boolean,
    mapFlToIf: Boolean,
    actualWeightBd: BigDecimal?,
    activeAdjPct: BigDecimal,
    selectedColor: String,
    selectedClarity: String,
    initialShape: DiamondBenchmarkShape,
    showHundreds: Boolean,
    onToggleHundreds: (Boolean) -> Unit,
    onSelectCell: (DiamondPriceEntry, Boolean) -> Unit,
    onOpenSetup: () -> Unit,
) {
    var matrixShape by rememberSaveable { mutableStateOf(initialShape) }
    var displayMode by rememberSaveable { mutableStateOf(DiamondMatrixDisplayMode.BenchmarkPerCt) }
    val shapeEntries = remember(entries, matrixShape) { entries.filter { it.benchmarkShape == matrixShape } }
    val brackets = remember(shapeEntries) {
        shapeEntries.map { it.minimumCarat to it.maximumCarat }
            .distinct()
            .sortedBy { it.first }
    }

    // Resolve bracket automatically from actualWeightBd via the centralized resolver (List 5 / List 10 consistent!)
    val resolvedFromActual = remember(shapeEntries, matrixShape, actualWeightBd, selectedColor, selectedClarity, mapFlToIf, enableList10) {
        if (actualWeightBd == null) null
        else DiamondPriceEngine.lookupBenchmark(
            entries = shapeEntries,
            benchmarkShape = matrixShape,
            weightCt = actualWeightBd,
            colorGrade = selectedColor,
            clarityGrade = selectedClarity,
            mapFlToIf = mapFlToIf,
            enableList10 = enableList10,
        )
    }

    var selectedBracketIdx by remember(matrixShape, brackets) { mutableIntStateOf(0) }
    LaunchedEffect(resolvedFromActual?.matchedEntry, brackets) {
        val m = resolvedFromActual?.matchedEntry ?: return@LaunchedEffect
        val idx = brackets.indexOfFirst { it.first.compareTo(m.minimumCarat) == 0 && it.second.compareTo(m.maximumCarat) == 0 }
        if (idx >= 0) selectedBracketIdx = idx
    }

    val shapeHistory = remember(allPriceLists, matrixShape) {
        allPriceLists.filter { it.benchmarkShape == matrixShape }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (entries.isEmpty()) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No Active Price List Loaded", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Log in to Rapaport, import an authorized local CSV, or switch to Demo Pricing in Setup & Settings to inspect the Price Matrix.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        FilledTonalButton(
                            onClick = onOpenSetup,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Open Setup & Settings") }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (providerMode == DiamondPriceProviderMode.FictionalFixture) {
                            "Price Matrix — FICTIONAL DEMO FIXTURE (Not Real Prices)"
                        } else {
                            "Price Matrix (${providerMode.label} · ${if (enableList10) "List 10 ON" else "Traditional List 5"})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (actualWeightBd != null && resolvedFromActual?.matchedEntry != null) {
                        Text(
                            "Active Stone: ${actualWeightBd.toPlainString()} ct · Ref Table: ${resolvedFromActual.bracketLabel} · ${resolvedFromActual.convention.label} · Highlighted: $selectedColor $selectedClarity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    ResponsiveChipFlow {
                        DiamondBenchmarkShape.entries.forEach { bs ->
                            FilterChip(
                                selected = matrixShape == bs,
                                onClick = { matrixShape = bs },
                                label = { NoWrapLabel(bs.label) },
                            )
                        }
                        FilterChip(
                            selected = !showHundreds,
                            onClick = { onToggleHundreds(false) },
                            label = { NoWrapLabel("Full USD") },
                        )
                        FilterChip(
                            selected = showHundreds,
                            enabled = displayMode == DiamondMatrixDisplayMode.BenchmarkPerCt || displayMode == DiamondMatrixDisplayMode.AdjustedPerCt,
                            onClick = { onToggleHundreds(true) },
                            label = { NoWrapLabel("Hundreds (×100)") },
                        )
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiamondMatrixDisplayMode.entries.forEach { dm ->
                            val isTotal = dm == DiamondMatrixDisplayMode.BenchmarkTotal || dm == DiamondMatrixDisplayMode.AdjustedTotal
                            FilterChip(
                                selected = displayMode == dm,
                                enabled = !isTotal || actualWeightBd != null,
                                onClick = { displayMode = dm },
                                label = { NoWrapLabel(dm.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    if (shapeHistory.size > 1 && providerMode != DiamondPriceProviderMode.FictionalFixture) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Snapshot:", style = MaterialTheme.typography.labelSmall)
                            FilterChip(
                                selected = selectedHistoricalListId == null,
                                onClick = { onSelectHistoricalList(null) },
                                label = { NoWrapLabel("Current", style = MaterialTheme.typography.labelSmall) },
                            )
                            shapeHistory.filter { !it.activeStatus }.take(6).forEach { h ->
                                FilterChip(
                                    selected = selectedHistoricalListId == h.id,
                                    onClick = { onSelectHistoricalList(h.id) },
                                    label = { NoWrapLabel(h.publicationDate, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        brackets.forEachIndexed { idx, br ->
                            FilterChip(
                                selected = idx == selectedBracketIdx,
                                onClick = { selectedBracketIdx = idx },
                                label = { NoWrapLabel("${br.first.toPlainString()}–${br.second.toPlainString()} ct", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }

        if (brackets.isNotEmpty()) {
            val activeBracket = brackets[selectedBracketIdx.coerceIn(0, brackets.lastIndex)]
            val cellMap = shapeEntries
                .filter { it.minimumCarat == activeBracket.first && it.maximumCarat == activeBracket.second }
                .associateBy { it.colorGrade to it.clarityGrade }
            val colors = DiamondPriceEngine.COLOR_GRADES.filter { c -> cellMap.keys.any { it.first == c } }
            val clarities = DiamondPriceEngine.CLARITY_GRADES.filter { cl -> cellMap.keys.any { it.second == cl } }
            val adjFactor = BigDecimal.ONE.add(activeAdjPct.divide(BigDecimal("100"), DiamondPriceEngine.MC), DiamondPriceEngine.MC).max(BigDecimal.ZERO)

            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val subtitle = when (displayMode) {
                            DiamondMatrixDisplayMode.BenchmarkPerCt ->
                                if (showHundreds) "Benchmark Hundreds (×100 = USD/ct)" else "Benchmark Full USD / Carat"
                            DiamondMatrixDisplayMode.AdjustedPerCt ->
                                "Adjusted USD/ct at ${DiamondPriceEngine.formatPercent(activeAdjPct, 2)}"
                            DiamondMatrixDisplayMode.BenchmarkTotal ->
                                "Benchmark Total for ${actualWeightBd?.toPlainString() ?: "—"} ct"
                            DiamondMatrixDisplayMode.AdjustedTotal ->
                                "Adjusted Total (${DiamondPriceEngine.formatPercent(activeAdjPct, 2)}) for ${actualWeightBd?.toPlainString() ?: "—"} ct"
                        }
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Col", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                            clarities.forEach { cl ->
                                Text(cl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
                            }
                        }
                        HorizontalDivider()
                        colors.forEach { col ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(col, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                                clarities.forEach { cl ->
                                    val entry = cellMap[col to cl]
                                    val isHighlighted = col.equals(selectedColor, ignoreCase = true) &&
                                        (cl.equals(selectedClarity, ignoreCase = true) || (selectedClarity == "FL" && mapFlToIf && cl == "IF"))
                                    if (entry != null) {
                                        val w = actualWeightBd ?: BigDecimal.ONE
                                        val amount = when (displayMode) {
                                            DiamondMatrixDisplayMode.BenchmarkPerCt -> entry.pricePerCarat
                                            DiamondMatrixDisplayMode.AdjustedPerCt -> entry.pricePerCarat.multiply(adjFactor, DiamondPriceEngine.MC)
                                            DiamondMatrixDisplayMode.BenchmarkTotal -> entry.pricePerCarat.multiply(w, DiamondPriceEngine.MC)
                                            DiamondMatrixDisplayMode.AdjustedTotal -> entry.pricePerCarat.multiply(adjFactor, DiamondPriceEngine.MC).multiply(w, DiamondPriceEngine.MC)
                                        }
                                        val disp = if (showHundreds && (displayMode == DiamondMatrixDisplayMode.BenchmarkPerCt || displayMode == DiamondMatrixDisplayMode.AdjustedPerCt)) {
                                            amount.divide(BigDecimal("100"), 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                                        } else {
                                            "$${DiamondPriceEngine.formatGroupedCurrency(amount, 0)}"
                                        }
                                        if (isHighlighted) {
                                            Button(
                                                onClick = { onSelectCell(entry, actualWeightBd != null) },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                                modifier = Modifier.width(80.dp).height(40.dp),
                                            ) {
                                                NoWrapLabel(disp, style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onSelectCell(entry, actualWeightBd != null) },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                                modifier = Modifier.width(80.dp).height(40.dp),
                                            ) {
                                                NoWrapLabel(disp, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    } else {
                                        Text("—", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(80.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                DiamondPriceEngine.REQUIRED_PROVIDER_DISCLOSURE,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiamondMemoryTab(
    items: List<DiamondMemoryItem>,
    activeEntries: List<DiamondPriceEntry>,
    enableList10: Boolean,
    mapFlToIf: Boolean,
    currencyDecimals: Int,
    onRestoreOriginal: (DiamondMemoryItem) -> Unit,
    onRecalculateLatest: (DiamondMemoryItem) -> Unit,
    onDuplicate: (DiamondMemoryItem) -> Unit,
    onUpdateNote: (DiamondMemoryItem, String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<DiamondMemoryItem?>(null) }
    var editNoteDraft by remember { mutableStateOf("") }

    val filtered = remember(items, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) items
        else items.filter { m ->
            "${m.weightCt} ${m.shape.label} ${m.colorGrade} ${m.clarityGrade} ${m.notes} ${m.sourceLabel} ${m.publicationDate}".lowercase().contains(q)
        }
    }

    editingItem?.let { target ->
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit Saved Calculation Note") },
            text = {
                OutlinedTextField(
                    value = editNoteDraft,
                    onValueChange = { editNoteDraft = it },
                    label = { Text("Note") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateNote(target, editNoteDraft.trim())
                    editingItem = null
                }) { NoWrapLabel("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { NoWrapLabel("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            AdaptiveHeaderActionRow(
                title = "Saved Calculations (${items.size})",
                titleStyle = MaterialTheme.typography.titleSmall,
                titleFontWeight = FontWeight.Bold,
            ) {
                if (items.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearAll,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("MC (Clear All)") }
                }
            }
        }
        if (items.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search saved diamonds, notes, grades…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    if (items.isEmpty()) {
                        "Tap M+ Save in the Calculator tab to store valuations locally. Restore Original preserves historical values untouched; Recalculate Latest applies your current active price list."
                    } else {
                        "No saved calculations match \"$searchQuery\"."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(filtered, key = { it.id }) { m ->
            val latestPreview = remember(m, activeEntries, enableList10, mapFlToIf) {
                val w = DiamondPriceEngine.parseDecimal(m.weightCt)
                if (w == null || activeEntries.isEmpty()) null
                else {
                    val lk = DiamondPriceEngine.lookupBenchmark(
                        entries = activeEntries,
                        benchmarkShape = m.benchmarkShape,
                        weightCt = w,
                        colorGrade = m.colorGrade,
                        clarityGrade = m.clarityGrade,
                        mapFlToIf = mapFlToIf,
                        enableList10 = enableList10,
                    )
                    val adj = DiamondPriceEngine.parseDecimal(m.adjustmentPct) ?: BigDecimal.ZERO
                    lk.matchedEntry?.let { DiamondPriceEngine.calculateFromAdjustment(w, it.pricePerCarat, adj) to lk }
                }
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${m.weightCt} ct ${m.shape.label} · ${m.colorGrade} ${m.clarityGrade} ${m.adjustmentPct.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Saved Net: $${m.netPerCt}/ct · Total $${m.netTotal}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    if (m.referenceBracketLabel.isNotBlank() || m.pricingConvention.isNotBlank()) {
                        Text(
                            "Ref: ${m.referenceBracketLabel.ifBlank { m.benchmarkShape.key }} · ${m.pricingConvention.ifBlank { m.sourceLabel }} · Date: ${m.publicationDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            "${m.sourceLabel} · Date: ${m.publicationDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (m.netProfit.isNotBlank() || m.grossProfit.isNotBlank()) {
                        Text(
                            "Trading — Buy $${m.purchaseTotal.ifBlank { "—" }} · Sell $${m.sellingTotal.ifBlank { "—" }} · Net Profit $${m.netProfit.ifBlank { m.grossProfit }} · Margin ${m.marginPct.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (m.notes.isNotBlank()) {
                        Text("Note: ${m.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                    latestPreview?.let { (calc, lk) ->
                        if (calc.valid) {
                            Text(
                                "Latest List Preview (${lk.matchedEntry?.publicationDate}): $${DiamondPriceEngine.formatGroupedCurrency(calc.netPerCt, currencyDecimals)}/ct · Total $${DiamondPriceEngine.formatGroupedCurrency(calc.netTotal, currencyDecimals)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                    Text("Saved: ${m.savedAtUtc}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ResponsiveActionRow(horizontalSpacing = 6.dp) {
                        FilledTonalButton(
                            onClick = { onRestoreOriginal(m) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Restore Original") }
                        OutlinedButton(
                            onClick = { onRecalculateLatest(m) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Recalculate Latest") }
                        TextButton(
                            onClick = {
                                editingItem = m
                                editNoteDraft = m.notes
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Edit Note") }
                        TextButton(
                            onClick = { onDuplicate(m) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Duplicate") }
                        TextButton(
                            onClick = { onDelete(m.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Delete") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiamondSetupAndSettingsTab(
    settings: DiamondCalculatorSettings,
    syncMeta: DiamondSyncMetadata,
    activeEntries: List<DiamondPriceEntry>,
    allPriceLists: List<DiamondPriceListMeta>,
    isSyncing: Boolean,
    pendingPreview: DiamondPriceImportPreview?,
    pendingScale: PriceUnitScaleMode?,
    onUpdateSettings: (DiamondCalculatorSettings) -> Unit,
    onSelectProvider: (DiamondPriceProviderMode) -> Unit,
    onTestConnection: (DiamondPriceProviderMode, String, String, (Boolean, String) -> Unit) -> Unit,
    onDownloadLists: (DiamondPriceProviderMode, String, String, (String) -> Unit) -> Unit,
    onDisconnectSession: () -> Unit,
    onPickCsv: () -> Unit,
    onChangePreviewScale: (PriceUnitScaleMode) -> Unit,
    onCommitCsvImport: () -> Unit,
    onExportUserOwnedCsv: (DiamondPriceListMeta, Boolean) -> Unit,
    onDeletePriceList: (String) -> Unit,
    onPurgeHistorical: () -> Unit,
    onClearCache: () -> Unit,
    onFetchExchangeRate: (String, (Boolean, String) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val storedCreds = remember { DiamondKeystoreCredentialStore.loadCredentials(context) }
    val keystoreBackingLabel = remember { DiamondKeystoreCredentialStore.hardwareBackingStatusLabel() }

    var credId by remember { mutableStateOf(storedCreds?.primaryId.orEmpty()) }
    var credSecret by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var hasStoredCreds by remember { mutableStateOf(storedCreds != null) }
    var credMsg by remember { mutableStateOf<String?>(null) }
    var credIsError by remember { mutableStateOf(false) }
    var fxLoading by remember { mutableStateOf(false) }
    var fxStatus by remember { mutableStateOf<String?>(null) }

    val activeProvider = syncMeta.activeProvider
    val isRapaportLogin = activeProvider == DiamondPriceProviderMode.RapaportLogin

    val roundSummary = remember(activeEntries) { DiamondPriceEngine.inspectPriceListBrackets(activeEntries, DiamondBenchmarkShape.Round) }
    val pearSummary = remember(activeEntries) { DiamondPriceEngine.inspectPriceListBrackets(activeEntries, DiamondBenchmarkShape.Pear) }
    val historicalLists = remember(allPriceLists) { allPriceLists.filter { !it.activeStatus } }
    val userOwnedActiveLists = remember(allPriceLists) { allPriceLists.filter { it.isUserOwned && it.activeStatus } }

    fun resolveActiveCredPair(): Pair<String, String> {
        val loaded = DiamondKeystoreCredentialStore.loadCredentials(context)
        val id = credId.trim().ifBlank { loaded?.primaryId.orEmpty() }
        val sec = credSecret.trim().ifBlank { loaded?.secret.orEmpty() }
        return id to sec
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Pricing Provider Mode (Exact Preserved Order)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pricing Provider Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Choose your pricing source. Selecting Login to Rapaport never transmits credentials automatically; Manual Pricing stays immediately available offline when no list is loaded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DiamondPriceProviderMode.entries.forEach { mode ->
                        val desc = when (mode) {
                            DiamondPriceProviderMode.RapaportLogin -> "Authorized Rapaport subscriber username & password (Round & Pear CSV price lists)"
                            DiamondPriceProviderMode.Manual -> "100% offline & free direct pricing without any external list"
                            DiamondPriceProviderMode.AuthorizedCsv -> "Import locally saved authorized Round/Pear CSV via Android Storage Access Framework"
                            DiamondPriceProviderMode.FictionalFixture -> "Synthetic round numbers strictly for offline testing & demos (NOT real prices)"
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = activeProvider == mode,
                                onClick = { onSelectProvider(mode) },
                            )
                            Column(Modifier.weight(1f).padding(vertical = 2.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 2. Opt-In Rapaport Subscriber Authentication & Sync (Direct HTTPS endpoints preserved!)
        if (isRapaportLogin) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Login to Rapaport", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(keystoreBackingLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Authorize Live Connection", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Required opt-in before transmitting subscriber credentials directly over HTTPS to Rapaport.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.connectionAuthorized,
                                onCheckedChange = { onUpdateSettings(settings.copy(connectionAuthorized = it)) },
                            )
                        }

                        OutlinedTextField(
                            value = credId,
                            onValueChange = { credId = it },
                            label = { Text("Rapaport Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = credSecret,
                            onValueChange = { credSecret = it },
                            label = {
                                Text(
                                    if (hasStoredCreds && credSecret.isEmpty()) "Password (Saved — leave blank to reuse)"
                                    else "Password",
                                )
                            },
                            singleLine = true,
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showSecret = !showSecret }) {
                                    NoWrapLabel(if (showSecret) "Hide" else "Show")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = settings.rememberCredentials,
                                onCheckedChange = { onUpdateSettings(settings.copy(rememberCredentials = it)) },
                            )
                            Text("Remember Credentials securely in Android Keystore", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }

                        ResponsiveActionRow {
                            OutlinedButton(
                                enabled = !isSyncing && credId.isNotBlank() && credSecret.isNotBlank() && settings.rememberCredentials,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val ok = DiamondKeystoreCredentialStore.saveCredentials(
                                        context,
                                        DiamondKeystoreCredentialStore.StoredCredentials(
                                            provider = DiamondPriceProviderMode.RapaportLogin,
                                            primaryId = credId.trim(),
                                            secret = credSecret.trim(),
                                        ),
                                    )
                                    hasStoredCreds = ok
                                    if (ok) credSecret = ""
                                    credIsError = !ok
                                    credMsg = if (ok) "Credentials encrypted and saved in Android Keystore." else "Android Keystore unavailable on this device."
                                },
                            ) { NoWrapLabel("Save Credentials") }

                            FilledTonalButton(
                                enabled = !isSyncing && settings.connectionAuthorized,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val (id, sec) = resolveActiveCredPair()
                                    if (settings.rememberCredentials && credId.isNotBlank() && credSecret.isNotBlank()) {
                                        hasStoredCreds = DiamondKeystoreCredentialStore.saveCredentials(
                                            context,
                                            DiamondKeystoreCredentialStore.StoredCredentials(DiamondPriceProviderMode.RapaportLogin, id, sec),
                                        )
                                        credSecret = ""
                                    }
                                    onTestConnection(DiamondPriceProviderMode.RapaportLogin, id, sec) { ok, msg ->
                                        credIsError = !ok
                                        credMsg = msg
                                    }
                                },
                            ) { NoWrapLabel(if (isSyncing) "Testing..." else "Login / Test Connection") }

                            Button(
                                enabled = !isSyncing && settings.connectionAuthorized,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val (id, sec) = resolveActiveCredPair()
                                    if (settings.rememberCredentials && credId.isNotBlank() && credSecret.isNotBlank()) {
                                        hasStoredCreds = DiamondKeystoreCredentialStore.saveCredentials(
                                            context,
                                            DiamondKeystoreCredentialStore.StoredCredentials(DiamondPriceProviderMode.RapaportLogin, id, sec),
                                        )
                                        credSecret = ""
                                    }
                                    onDownloadLists(DiamondPriceProviderMode.RapaportLogin, id, sec) { msg ->
                                        credIsError = msg.contains("failed", ignoreCase = true) || msg.contains("rejected", ignoreCase = true)
                                        credMsg = msg
                                    }
                                },
                            ) { NoWrapLabel(if (isSyncing) "Downloading..." else "Download / Update Price Lists") }

                            if (syncMeta.isConnected) {
                                OutlinedButton(
                                    enabled = !isSyncing,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        onDisconnectSession()
                                        credIsError = false
                                        credMsg = "Disconnected session (cached offline lists preserved)."
                                    },
                                ) { NoWrapLabel("Disconnect") }
                            }
                        }

                        if (hasStoredCreds) {
                            AdaptiveStatusActionBlock(
                                statusText = "Saved Rapaport Credentials: Stored in Android Keystore",
                                supportingText = "Removes encrypted username & password immediately.",
                            ) {
                                OutlinedButton(
                                    enabled = !isSyncing,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        DiamondKeystoreCredentialStore.clearCredentials(context)
                                        hasStoredCreds = false
                                        credId = ""
                                        credSecret = ""
                                        onDisconnectSession()
                                        credIsError = false
                                        credMsg = "Removed saved credentials from Android Keystore."
                                    },
                                ) { NoWrapLabel("Remove Saved Credentials") }
                            }
                        }

                        credMsg?.let { m ->
                            Text(
                                m,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (credIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }

                        HorizontalDivider()
                        Text("Automatic Sync Schedule (Optional — Off by Default)", style = MaterialTheme.typography.labelLarge)
                        ResponsiveChipFlow {
                            DiamondAutoSyncFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = settings.autoSyncFrequency == freq,
                                    enabled = freq == DiamondAutoSyncFrequency.Off || freq == DiamondAutoSyncFrequency.ManualOnly || settings.connectionAuthorized,
                                    onClick = { onUpdateSettings(settings.copy(autoSyncFrequency = freq)) },
                                    label = { NoWrapLabel(freq.label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Dedicated Price List Management, Historical Retention & Authorized CSV Import/Export (Sections 10 & 11)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Price List Management", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Round List: ${syncMeta.roundPublicationDate} · ${roundSummary.totalRecords} validated rows · ${DiamondPriceStore.evaluateFreshnessLabel(syncMeta.roundPublicationDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "  List 5: ${roundSummary.list5Label ?: "Unavailable"} · List 10: ${roundSummary.list10Label ?: "Unavailable"} · ${roundSummary.brackets.size} brackets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Pear List: ${syncMeta.pearPublicationDate} · ${pearSummary.totalRecords} validated rows · ${DiamondPriceStore.evaluateFreshnessLabel(syncMeta.pearPublicationDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "  List 5: ${pearSummary.list5Label ?: "Unavailable"} · List 10: ${pearSummary.list10Label ?: "Unavailable"} · ${pearSummary.brackets.size} brackets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Last Successful Sync: ${syncMeta.lastSuccessfulSyncUtc.ifBlank { "Never" }} · Retained Historical Lists: ${historicalLists.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (syncMeta.lastSyncError.isNotBlank()) {
                                Text("Last Diagnostic: ${syncMeta.lastSyncError}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    ResponsiveActionRow {
                        FilledTonalButton(
                            onClick = onPickCsv,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Import Custom CSV") }
                        if (activeEntries.isNotEmpty() || allPriceLists.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearCache,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Delete All Cached Data") }
                        }
                    }

                    // Authorized User-Owned CSV Export (SAF — Downloads / user-chosen folder)
                    if (userOwnedActiveLists.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Export User-Owned Custom CSV (Storage Access Framework)", style = MaterialTheme.typography.labelLarge)
                        userOwnedActiveLists.forEach { meta ->
                            ResponsiveActionRow(horizontalSpacing = 6.dp) {
                                OutlinedButton(
                                    onClick = { onExportUserOwnedCsv(meta, false) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Export ${meta.benchmarkShape.key} Original CSV") }
                                OutlinedButton(
                                    onClick = { onExportUserOwnedCsv(meta, true) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Export ${meta.benchmarkShape.key} Normalized CSV") }
                            }
                        }
                    } else if (activeEntries.isNotEmpty()) {
                        Text(
                            "CSV export is enabled for user-owned custom imported CSV lists. Provider-downloaded Rapaport files remain locally cached only and are not re-exported to comply with subscriber redistribution terms.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Historical Price List Retention Controls
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Retain Historical Price Lists Locally", style = MaterialTheme.typography.bodyMedium)
                            Text("Keep prior validated local price lists for date-to-date benchmark comparisons.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.retainHistoricalLists,
                            onCheckedChange = { onUpdateSettings(settings.copy(retainHistoricalLists = it)) },
                        )
                    }
                    if (settings.retainHistoricalLists) {
                        ResponsiveChipFlow {
                            Text("Max per shape:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                            listOf(3, 6, 12, 24).forEach { count ->
                                FilterChip(
                                    selected = settings.maxHistoricalListsPerShape == count,
                                    onClick = { onUpdateSettings(settings.copy(maxHistoricalListsPerShape = count)) },
                                    label = { NoWrapLabel("$count") },
                                )
                            }
                        }
                    }
                    if (historicalLists.isNotEmpty()) {
                        AdaptiveHeaderActionRow(
                            title = "Archived Historical Lists (${historicalLists.size})",
                            titleStyle = MaterialTheme.typography.labelLarge,
                        ) {
                            TextButton(
                                onClick = onPurgeHistorical,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Delete All Historical") }
                        }
                        historicalLists.take(10).forEach { h ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${h.benchmarkShape.key} · ${h.publicationDate} (${h.recordCount} rows)",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onDeletePriceList(h.id) }) { NoWrapLabel("Delete") }
                            }
                        }
                    }

                    pendingPreview?.let { p ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    if (p.valid) "Import Validation Preview (READY)" else "Import Validation Failed",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (p.valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    "Shape: ${p.detectedShape?.label ?: "Unknown"} · Records: ${p.recordCount} · Brackets: ${p.uniqueBracketCount} · Date: ${p.publicationDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                p.errors.forEach { err ->
                                    Text("• $err", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                                p.warnings.forEach { w ->
                                    Text("• $w", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                if (p.valid) {
                                    Text("Confirm Price Units (100× Protection):", style = MaterialTheme.typography.labelMedium)
                                    ResponsiveChipFlow {
                                        PriceUnitScaleMode.entries.forEach { sc ->
                                            val chosen = (pendingScale ?: p.suggestedScale) == sc
                                            FilterChip(
                                                selected = chosen,
                                                onClick = { onChangePreviewScale(sc) },
                                                label = { NoWrapLabel(sc.label, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                    Button(
                                        enabled = !p.needsUnitConfirmation || pendingScale != null,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = onCommitCsvImport,
                                    ) {
                                        NoWrapLabel(
                                            if (p.needsUnitConfirmation && pendingScale == null) "Confirm Price Units Above"
                                            else "Commit Validated Price List",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Pricing Convention (List 5 / Optional List 10) & Default Specification Preferences (Sections 3, 4, 17)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pricing Convention & Preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    // MANDATORY Section 3 Toggle: Enable 10-Carat Price List (Default OFF)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Enable 10-Carat Price List", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Use the 10-carat reference price table for diamonds weighing 10.00 ct or more when available. Otherwise, use the traditional 5-carat reference table.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.enableList10,
                            onCheckedChange = { onUpdateSettings(settings.copy(enableList10 = it)) },
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Explicit FL → IF Reference Mapping", style = MaterialTheme.typography.bodyMedium)
                            Text("Maps FL lookups explicitly to IF benchmark entries when enabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.mapFlToIf,
                            onCheckedChange = { onUpdateSettings(settings.copy(mapFlToIf = it)) },
                        )
                    }

                    HorizontalDivider()
                    Text("Interactive Adjustment Control & Presets", style = MaterialTheme.typography.labelLarge)
                    ResponsiveChipFlow {
                        DiamondAdjustmentControlType.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.adjustmentControlType == mode,
                                onClick = { onUpdateSettings(settings.copy(adjustmentControlType = mode)) },
                                label = { NoWrapLabel(mode.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    ResponsiveChipFlow {
                        Text("Step Precision:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                        DiamondAdjustmentPrecision.entries.forEach { prec ->
                            FilterChip(
                                selected = settings.adjustmentPrecision == prec,
                                onClick = { onUpdateSettings(settings.copy(adjustmentPrecision = prec)) },
                                label = { NoWrapLabel(prec.label) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Quick Percentage Presets", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showQuickPresets,
                            onCheckedChange = { onUpdateSettings(settings.copy(showQuickPresets = it)) },
                        )
                    }
                    if (settings.showQuickPresets) {
                        OutlinedTextField(
                            value = settings.customPresetsCsv,
                            onValueChange = { onUpdateSettings(settings.copy(customPresetsCsv = it)) },
                            label = { Text("Quick Presets (comma-separated, 0 = RAP)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Haptic Feedback on Percentage Selection", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.hapticFeedbackEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedbackEnabled = it)) },
                        )
                    }

                    HorizontalDivider()
                    Text("Professional Markup & Trading Controls", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Quick Markup Controls", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showMarkupControls,
                            onCheckedChange = { onUpdateSettings(settings.copy(showMarkupControls = it)) },
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = settings.customMarkup1Pct,
                            onValueChange = { onUpdateSettings(settings.copy(customMarkup1Pct = it)) },
                            label = { NoWrapLabel("Markup 1 %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = settings.customMarkup2Pct,
                            onValueChange = { onUpdateSettings(settings.copy(customMarkup2Pct = it)) },
                            label = { NoWrapLabel("Markup 2 %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ResponsiveChipFlow {
                        DiamondMarkupBasis.entries.forEach { basis ->
                            FilterChip(
                                selected = settings.markupBasis == basis,
                                onClick = { onUpdateSettings(settings.copy(markupBasis = basis)) },
                                label = { NoWrapLabel(basis.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Expand Purchase / Profit Calculator by Default", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showTradingSectionByDefault,
                            onCheckedChange = { onUpdateSettings(settings.copy(showTradingSectionByDefault = it)) },
                        )
                    }

                    HorizontalDivider()
                    Text("Default New-Session Specification (Carat Weight Always Blank)", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiamondCalcShape.entries.take(10).forEach { sh ->
                            FilterChip(
                                selected = settings.defaultShape == sh,
                                onClick = { onUpdateSettings(settings.copy(defaultShape = sh)) },
                                label = { NoWrapLabel(sh.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DiamondPriceEngine.COLOR_GRADES.take(10).forEach { col ->
                            FilterChip(
                                selected = settings.defaultColor == col,
                                onClick = { onUpdateSettings(settings.copy(defaultColor = col)) },
                                label = { NoWrapLabel(col, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DiamondPriceEngine.CLARITY_GRADES.forEach { cl ->
                            FilterChip(
                                selected = settings.defaultClarity == cl,
                                onClick = { onUpdateSettings(settings.copy(defaultClarity = cl)) },
                                label = { NoWrapLabel(cl, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = settings.defaultDiscountPct,
                        onValueChange = { onUpdateSettings(settings.copy(defaultDiscountPct = it)) },
                        label = { Text("Default Adjustment % (e.g. -25 or 0)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ResponsiveChipFlow {
                        Text("Currency Decimals:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterVertically))
                        listOf(0, 2).forEach { dec ->
                            FilterChip(
                                selected = settings.currencyDecimals == dec,
                                onClick = { onUpdateSettings(settings.copy(currencyDecimals = dec)) },
                                label = { NoWrapLabel("$dec") },
                            )
                        }
                    }
                }
            }
        }

        // 5. Optional Currency Conversion (Section 15 — USD always primary!)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Optional Secondary Currency Conversion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("USD always remains primary. Enter a manual rate or fetch a free ECB reference rate (cached offline).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.currencyEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(currencyEnabled = it)) },
                        )
                    }
                    if (settings.currencyEnabled) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DiamondPriceEngine.SUPPORTED_CURRENCIES.filter { it.first != "USD" }.forEach { (code, sym) ->
                                FilterChip(
                                    selected = settings.currencyCode.equals(code, ignoreCase = true),
                                    onClick = { onUpdateSettings(settings.copy(currencyCode = code)) },
                                    label = { NoWrapLabel("$code ($sym)", style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = settings.currencyRateToUsd,
                            onValueChange = { raw ->
                                onUpdateSettings(
                                    settings.copy(
                                        currencyRateToUsd = raw,
                                        currencyRateSource = "Manual Entry",
                                        currencyRateUpdatedUtc = DiamondPriceStore.nowUtcStamp(),
                                    ),
                                )
                            },
                            label = { Text("Exchange Rate (1 USD = ? ${settings.currencyCode})") },
                            placeholder = { Text("Enter rate manually or fetch ECB rate") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ResponsiveActionRow {
                            FilledTonalButton(
                                enabled = !fxLoading,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    fxLoading = true
                                    onFetchExchangeRate(settings.currencyCode) { _, msg ->
                                        fxLoading = false
                                        fxStatus = msg
                                    }
                                },
                            ) { NoWrapLabel(if (fxLoading) "Fetching ECB..." else "Refresh Free ECB Rate (${settings.currencyCode})") }
                        }
                        if (settings.currencyRateUpdatedUtc.isNotBlank()) {
                            val stale = DiamondPriceStore.isCurrencyRateStale(settings.currencyRateUpdatedUtc)
                            Text(
                                "Source: ${settings.currencyRateSource} · Updated: ${settings.currencyRateUpdatedUtc}" +
                                    if (stale) " · Stale (>7d)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        fxStatus?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 6. Required Legal Provider Disclosure
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Provider Disclosure & Licensing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(DiamondPriceEngine.REQUIRED_PROVIDER_DISCLOSURE, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
