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
import androidx.compose.ui.text.style.TextOverflow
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
    var memoryItems by remember { mutableStateOf(DiamondPriceStore.loadMemory(context)) }
    var sessionToken by remember { mutableStateOf<DiamondAuthToken?>(null) }
    var isSyncing by remember { mutableStateOf(false) }

    // Active specification state (19 unified shapes; actual shape kept separate from benchmark!)
    var shape by rememberSaveable { mutableStateOf(settings.defaultShape) }
    var benchmarkShape by rememberSaveable { mutableStateOf(settings.defaultShape.defaultBenchmark) }
    var manualBenchmarkOverride by rememberSaveable { mutableStateOf(false) }
    var weightText by rememberSaveable { mutableStateOf("1.50") }
    var colorGrade by rememberSaveable { mutableStateOf(settings.defaultColor) }
    var clarityGrade by rememberSaveable { mutableStateOf(settings.defaultClarity) }
    var showCalcNotes by rememberSaveable { mutableStateOf(false) }

    // Reference / Manual price & 3-way bidirectional commercial fields
    var manualReferenceText by rememberSaveable { mutableStateOf("10000") }
    var discountText by rememberSaveable { mutableStateOf(settings.defaultDiscountPct) }
    var netPerCtText by rememberSaveable { mutableStateOf("7500") }
    var netTotalText by rememberSaveable { mutableStateOf("11250") }
    var lastEditedField by rememberSaveable { mutableStateOf(DiamondEditableField.AdjustmentPct) }
    var lockMode by rememberSaveable { mutableStateOf(settings.defaultLockMode) }
    var copyFormat by rememberSaveable { mutableStateOf(DiamondCopyFormat.Compact) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // SAF CSV Import Preview state
    var pendingCsvRaw by remember { mutableStateOf<String?>(null) }
    var pendingImportScale by remember { mutableStateOf<PriceUnitScaleMode?>(null) }
    var pendingImportPreview by remember { mutableStateOf<DiamondPriceImportPreview?>(null) }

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
            onFinished("Enter or save valid ${if (provider == DiamondPriceProviderMode.ModernApi) "Client ID & Secret" else "Username & Password"} first.")
            return
        }
        isSyncing = true
        scope.launch {
            val nowStamp = DiamondPriceStore.nowUtcStamp()
            val nowMs = System.currentTimeMillis()
            val dual = withContext(Dispatchers.IO) {
                DiamondPriceProviderClient.downloadBothLists(
                    provider = provider,
                    primaryId = primaryId,
                    secret = secret,
                    importedAtUtc = nowStamp,
                    existingToken = sessionToken,
                    nowMs = nowMs,
                )
            }
            if (dual.authToken != null) sessionToken = dual.authToken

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
                    isConnected = dual.anySuccess || dual.authToken != null,
                )
                DiamondPriceStore.saveSyncMetadata(context, nextMeta)
            }
            activeEntries = withContext(Dispatchers.IO) { DiamondPriceStore.loadActiveEntries(context) }
            syncMeta = DiamondPriceStore.loadSyncMetadata(context)
            isSyncing = false
            val summary = (messages + errors).joinToString(" | ")
            statusBanner = summary
            onFinished(summary)
        }
    }

    // Opt-in automatic sync check on screen open (STRICTLY OFF by default; requires explicit authorization + saved creds!)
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

    // Handle deep-links from Universal Tool Finder or Weight Estimator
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

    val weightBd = DiamondPriceEngine.parseDecimal(weightText)
    val effectiveEntries = remember(activeEntries, syncMeta.activeProvider) {
        if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) {
            DiamondFictionalFixtures.buildFixtureEntries()
        } else {
            activeEntries
        }
    }

    val lookup = remember(effectiveEntries, benchmarkShape, weightBd, colorGrade, clarityGrade, settings.mapFlToIf) {
        DiamondPriceEngine.lookupBenchmark(
            entries = effectiveEntries,
            benchmarkShape = benchmarkShape,
            weightCt = weightBd,
            colorGrade = colorGrade,
            clarityGrade = clarityGrade,
            mapFlToIf = settings.mapFlToIf,
        )
    }

    val matchedEntry = lookup.matchedEntry
    val useActiveListBenchmark = syncMeta.activeProvider != DiamondPriceProviderMode.Manual && matchedEntry != null
    val activeBenchmarkPerCt: BigDecimal? = if (useActiveListBenchmark) {
        matchedEntry?.pricePerCarat
    } else {
        DiamondPriceEngine.parseDecimal(manualReferenceText)?.takeIf { it > BigDecimal.ZERO }
    }

    val currentSourceLabel = when {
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
    val activeFreshness = remember(currentPubDate, useActiveListBenchmark) {
        if (!useActiveListBenchmark) "Offline Manual Ready"
        else DiamondPriceStore.evaluateFreshnessLabel(currentPubDate)
    }

    fun syncDerivedFields(res: DiamondPriceCalculationResult, skipField: DiamondEditableField?) {
        if (!res.valid) return
        if (skipField != DiamondEditableField.AdjustmentPct) {
            discountText = res.adjustmentPct?.setScale(settings.adjustmentDecimals, RoundingMode.HALF_UP)?.stripTrailingZeros()?.toPlainString() ?: ""
        }
        if (skipField != DiamondEditableField.NetPerCt) {
            netPerCtText = DiamondPriceEngine.formatCurrency(res.netPerCt, settings.currencyDecimals)
        }
        if (skipField != DiamondEditableField.NetTotal) {
            netTotalText = DiamondPriceEngine.formatCurrency(res.netTotal, settings.currencyDecimals)
        }
    }

    fun recalcFromSpecChange() {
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

    LaunchedEffect(weightText, activeBenchmarkPerCt, lockMode, colorGrade, clarityGrade, benchmarkShape) {
        recalcFromSpecChange()
    }

    val liveResult = remember(
        weightBd, activeBenchmarkPerCt, discountText, netPerCtText, netTotalText, lastEditedField,
    ) {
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

    Column(Modifier.fillMaxSize()) {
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

        when (activeTab) {
            DiamondCalcTab.Calculator -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Compact Dealer Status Bar (Source, Dates, Freshness, Quick Setup/Update)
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
                                    subtitle = "Round: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo" else syncMeta.roundPublicationDate} · Pear: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo" else syncMeta.pearPublicationDate}",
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
                                        ) { NoWrapLabel("Provider / Setup") }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Primary Everyday Dealer Controls: Unified 19-Shape Selector, Weight, Benchmark, Adaptive Color & Clarity Grids
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Unified 19-Shape Selector (Commonly traded first, followed by historical & specialty cuts)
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

                                // Carat weight (3 decimals supported) + Benchmark Override + Weight Estimator handoff
                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it },
                                    label = { Text("Carat Weight (e.g. 1.500 ct)") },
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
                                            },
                                            label = { NoWrapLabel("Ref: ${bs.label}", style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenWeightEstimator,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel("Est. Weight") }
                                }

                                // Compact Adaptive Color Grid (D–Z)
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

                                // Compact Adaptive Clarity Grid (FL–I3)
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

                    // 3. Active Benchmark / Manual Reference Card
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (useActiveListBenchmark && matchedEntry != null) {
                                    Text(
                                        "Benchmark: $${DiamondPriceEngine.formatCurrency(matchedEntry.pricePerCarat, settings.currencyDecimals)}/ct  ·  ${lookup.bracketLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    liveResult.benchmarkTotal?.let { bt ->
                                        Text(
                                            "List Total ($weightText ct): $${DiamondPriceEngine.formatCurrency(bt, settings.currencyDecimals)}" +
                                                if (lookup.usedFlToIfMapping) " · FL→IF ref" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                } else {
                                    Text(
                                        if (syncMeta.activeProvider == DiamondPriceProviderMode.Manual) {
                                            "Manual Reference (Offline)"
                                        } else {
                                            "Manual Fallback · ${lookup.statusNote}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    OutlinedTextField(
                                        value = manualReferenceText,
                                        onValueChange = { manualReferenceText = it },
                                        label = { Text("Reference USD / Carat (Optional)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    liveResult.benchmarkTotal?.let { bt ->
                                        Text(
                                            "Reference Total: $${DiamondPriceEngine.formatCurrency(bt, settings.currencyDecimals)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Bidirectional Pricing Engine (Discount %, Net $/ct, Net Total $) + Lock Mode + Quick Presets
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "Bidirectional Pricing",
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

                                // Responsive 3-field layout: stacked cleanly on narrow/scaled screens so inputs stay legible!
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val stackFields = maxWidth < 380.dp
                                    if (stackFields) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DiamondBidirectionalField(
                                                label = "Adj %",
                                                value = if (activeBenchmarkPerCt != null) discountText else "",
                                                enabled = activeBenchmarkPerCt != null,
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
                                                enabled = true,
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
                                                enabled = true,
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
                                                value = if (activeBenchmarkPerCt != null) discountText else "",
                                                enabled = activeBenchmarkPerCt != null,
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
                                                enabled = true,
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
                                                enabled = true,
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

                                // Live Result Highlight
                                if (!liveResult.valid) {
                                    Text(
                                        liveResult.errorMessage ?: "Invalid calculation inputs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                "Net $${DiamondPriceEngine.formatCurrency(liveResult.netPerCt, settings.currencyDecimals)}/ct  ·  Total $${DiamondPriceEngine.formatCurrency(liveResult.netTotal, settings.currencyDecimals)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                            val adjSummary = liveResult.adjustmentPct?.let {
                                                "Adjustment: ${DiamondPriceEngine.formatPercent(it, settings.adjustmentDecimals)} off ${benchmarkShape.key} ref"
                                            } ?: "Direct Manual Net Pricing"
                                            Text(
                                                "${liveResult.weightCt.toPlainString()} ct ${shape.label} · $colorGrade $clarityGrade · $adjSummary",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                }

                                // Quick Discount Presets & Incremental Adjustments
                                if (activeBenchmarkPerCt != null) {
                                    Text("Quick Discount Presets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        DiamondPriceEngine.QUICK_DISCOUNT_PRESETS.forEach { pct ->
                                            val isSelected = DiamondPriceEngine.parseDecimal(discountText)?.compareTo(BigDecimal(pct)) == 0
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    val next = BigDecimal(pct)
                                                    discountText = pct.toString()
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, next)
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                label = { NoWrapLabel("$pct%", style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                    ResponsiveActionRow(horizontalSpacing = 6.dp) {
                                        DiamondPriceEngine.INCREMENTAL_STEPS.forEach { step ->
                                            val lbl = if (step > 0) "+$step%" else "$step%"
                                            OutlinedButton(
                                                onClick = {
                                                    val cur = DiamondPriceEngine.parseDecimal(discountText) ?: BigDecimal.ZERO
                                                    val next = cur.add(BigDecimal(step)).max(BigDecimal("-100"))
                                                    discountText = next.stripTrailingZeros().toPlainString()
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, next)
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            ) { NoWrapLabel(lbl, style = MaterialTheme.typography.labelMedium) }
                                        }
                                    }
                                }

                                // Copy Format + Memory M+ + Reset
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
                                            )
                                            context.getSystemService(ClipboardManager::class.java)
                                                ?.setPrimaryClip(ClipData.newPlainText("Diamond Price", text))
                                            statusBanner = "Copied (${copyFormat.label}): $text"
                                        },
                                    ) { NoWrapLabel("Copy") }
                                    OutlinedButton(
                                        enabled = liveResult.valid,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = {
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
                                            )
                                            memoryItems = DiamondPriceStore.addMemoryItem(context, item)
                                            statusBanner = "Saved to Memory (${memoryItems.size} entries)."
                                        },
                                    ) { NoWrapLabel("M+ Save") }
                                    TextButton(
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = {
                                            shape = settings.defaultShape
                                            benchmarkShape = settings.defaultShape.defaultBenchmark
                                            manualBenchmarkOverride = false
                                            weightText = "1.50"
                                            colorGrade = settings.defaultColor
                                            clarityGrade = settings.defaultClarity
                                            discountText = settings.defaultDiscountPct
                                            lastEditedField = DiamondEditableField.AdjustmentPct
                                            statusBanner = "Reset calculator inputs."
                                        },
                                    ) { NoWrapLabel("Reset") }
                                }
                                statusBanner?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // 5. Compact Expandable Notes & Required Provider Disclosure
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
                    providerMode = syncMeta.activeProvider,
                    showHundreds = settings.showMatrixInHundreds,
                    onToggleHundreds = { v ->
                        settings = settings.copy(showMatrixInHundreds = v)
                        DiamondPriceStore.saveSettings(context, settings)
                    },
                    onSelectCell = { entry ->
                        benchmarkShape = entry.benchmarkShape
                        manualBenchmarkOverride = true
                        weightText = entry.minimumCarat.toPlainString()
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
                    onRecall = { item ->
                        shape = item.shape
                        benchmarkShape = item.benchmarkShape
                        manualBenchmarkOverride = true
                        weightText = item.weightCt
                        colorGrade = item.colorGrade
                        clarityGrade = item.clarityGrade
                        item.referencePerCt?.let { manualReferenceText = it }
                        netPerCtText = item.netPerCt
                        netTotalText = item.netTotal
                        item.adjustmentPct?.let {
                            discountText = it.replace("%", "").replace("+", "").trim()
                            lastEditedField = DiamondEditableField.AdjustmentPct
                        } ?: run {
                            lastEditedField = DiamondEditableField.NetPerCt
                        }
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Recalled ${item.weightCt} ct ${item.shape.label} ${item.colorGrade} ${item.clarityGrade} (${item.publicationDate})."
                    },
                    onDelete = { id -> memoryItems = DiamondPriceStore.deleteMemoryItem(context, id) },
                    onClearAll = { memoryItems = DiamondPriceStore.clearMemory(context) },
                )
            }

            DiamondCalcTab.SetupSettings -> {
                DiamondSetupAndSettingsTab(
                    settings = settings,
                    syncMeta = syncMeta,
                    activeEntryCount = activeEntries.size,
                    isSyncing = isSyncing,
                    sessionToken = sessionToken,
                    pendingPreview = pendingImportPreview,
                    pendingScale = pendingImportScale,
                    onUpdateSettings = { next ->
                        settings = next
                        DiamondPriceStore.saveSettings(context, next)
                    },
                    onSelectProvider = { nextProvider ->
                        val nextMeta = syncMeta.copy(activeProvider = nextProvider)
                        syncMeta = nextMeta
                        DiamondPriceStore.saveSyncMetadata(context, nextMeta)
                        statusBanner = "Pricing provider set to ${nextProvider.label} (no automatic credentials transmitted)."
                    },
                    onTestConnection = { provider, primaryId, secret, onResult ->
                        if (!settings.connectionAuthorized) {
                            onResult(false, "Enable 'Authorize Live Connection' before testing live endpoints.")
                        } else {
                            isSyncing = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    DiamondPriceProviderClient.testConnection(provider, primaryId, secret)
                                }
                                if (res.authToken != null) sessionToken = res.authToken
                                val updatedMeta = syncMeta.copy(
                                    lastAttemptedSyncUtc = DiamondPriceStore.nowUtcStamp(),
                                    lastSyncStatus = if (res.success) "Connection verified (${provider.label})" else "Connection test failed",
                                    lastSyncError = if (res.success) "" else res.message,
                                    isConnected = res.success,
                                )
                                DiamondPriceStore.saveSyncMetadata(context, updatedMeta)
                                syncMeta = updatedMeta
                                isSyncing = false
                                onResult(res.success, res.message)
                            }
                        }
                    },
                    onDownloadLists = { provider, primaryId, secret, onDone ->
                        performLiveDownload(provider, primaryId, secret, onDone)
                    },
                    onDisconnectSession = {
                        sessionToken = null
                        val updated = syncMeta.copy(
                            isConnected = false,
                            lastSyncStatus = "Disconnected from live session",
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
                            syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                            pendingCsvRaw = null
                            pendingImportPreview = null
                            pendingImportScale = null
                            statusBanner = "Committed ${preview.recordCount} validated pricing records locally."
                            activeTab = DiamondCalcTab.Calculator
                        }
                    },
                    onClearCache = {
                        DiamondPriceStore.clearAllCachedPriceLists(context)
                        activeEntries = emptyList()
                        syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                        statusBanner = "Cleared local diamond price cache."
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
    providerMode: DiamondPriceProviderMode,
    showHundreds: Boolean,
    onToggleHundreds: (Boolean) -> Unit,
    onSelectCell: (DiamondPriceEntry) -> Unit,
    onOpenSetup: () -> Unit,
) {
    var matrixShape by rememberSaveable { mutableStateOf(DiamondBenchmarkShape.Round) }
    val shapeEntries = remember(entries, matrixShape) { entries.filter { it.benchmarkShape == matrixShape } }
    val brackets = remember(shapeEntries) {
        shapeEntries.map { it.minimumCarat to it.maximumCarat }
            .distinct()
            .sortedBy { it.first }
    }
    var selectedBracketIdx by remember(matrixShape, brackets) { mutableIntStateOf(0) }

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
                            "Connect via Modern API / Legacy CSV, import an authorized local CSV, or switch to Fictional Demo Pricing in Setup & Settings to inspect the Price Matrix.",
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
                            "Price Matrix (${providerMode.label} — Tap Cell to Populate)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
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
                            label = { NoWrapLabel("Full USD/ct") },
                        )
                        FilterChip(
                            selected = showHundreds,
                            onClick = { onToggleHundreds(true) },
                            label = { NoWrapLabel("Hundreds (×100)") },
                        )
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

            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (showHundreds) "Traditional Hundreds (multiply × 100 for USD/ct)" else "Actual Full USD / Carat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Col", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                            clarities.forEach { cl ->
                                Text(cl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(74.dp))
                            }
                        }
                        HorizontalDivider()
                        colors.forEach { col ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(col, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                                clarities.forEach { cl ->
                                    val entry = cellMap[col to cl]
                                    if (entry != null) {
                                        val disp = if (showHundreds) {
                                            entry.pricePerCarat.divide(BigDecimal("100"), 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                                        } else {
                                            "$${DiamondPriceEngine.formatCurrency(entry.pricePerCarat, 0)}"
                                        }
                                        OutlinedButton(
                                            onClick = { onSelectCell(entry) },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                            modifier = Modifier.width(74.dp).height(38.dp),
                                        ) {
                                            NoWrapLabel(disp, style = MaterialTheme.typography.labelSmall)
                                        }
                                    } else {
                                        Text("—", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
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
    onRecall: (DiamondMemoryItem) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            AdaptiveHeaderActionRow(
                title = "Calculator Memory (${items.size})",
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
        if (items.isEmpty()) {
            item {
                Text(
                    "Tap M+ Save in the Calculator tab to store individual calculations locally. Recall any entry (MR) without losing historical values.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(items, key = { it.id }) { m ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${m.weightCt} ct ${m.shape.label} · ${m.colorGrade} ${m.clarityGrade} ${m.adjustmentPct.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Net $${m.netPerCt}/ct · Total $${m.netTotal}  (${m.sourceLabel} · ${m.publicationDate})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("Saved: ${m.savedAtUtc}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ResponsiveActionRow {
                        FilledTonalButton(
                            onClick = { onRecall(m) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("MR (Recall)") }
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
    activeEntryCount: Int,
    isSyncing: Boolean,
    sessionToken: DiamondAuthToken?,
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
    onClearCache: () -> Unit,
) {
    val context = LocalContext.current
    val storedCreds = remember(syncMeta.activeProvider) { DiamondKeystoreCredentialStore.loadCredentials(context) }
    val keystoreBackingLabel = remember { DiamondKeystoreCredentialStore.hardwareBackingStatusLabel() }

    var credId by remember(syncMeta.activeProvider) {
        mutableStateOf(if (storedCreds?.provider == syncMeta.activeProvider) storedCreds.primaryId else "")
    }
    var credSecret by remember(syncMeta.activeProvider) { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var hasStoredCreds by remember { mutableStateOf(DiamondKeystoreCredentialStore.hasCredentials(context)) }
    var credMsg by remember { mutableStateOf<String?>(null) }
    var credIsError by remember { mutableStateOf(false) }

    val activeProvider = syncMeta.activeProvider
    val isModern = activeProvider == DiamondPriceProviderMode.ModernApi
    val isLegacy = activeProvider == DiamondPriceProviderMode.LegacyApi

    fun resolveActiveCredPair(): Pair<String, String> {
        val loaded = DiamondKeystoreCredentialStore.loadCredentials(context)
        val id = credId.trim().ifBlank { loaded?.takeIf { it.provider == activeProvider }?.primaryId.orEmpty() }
        val sec = credSecret.trim().ifBlank { loaded?.takeIf { it.provider == activeProvider }?.secret.orEmpty() }
        return id to sec
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Pricing Provider Mode (Exact Build 47 Order: Modern API -> Legacy CSV -> Manual -> Authorized CSV -> Fictional Demo)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pricing Provider Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Choose your pricing source. Selecting an API provider never transmits credentials automatically; Manual Pricing stays immediately available offline when no list is loaded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DiamondPriceProviderMode.entries.forEach { mode ->
                        val desc = when (mode) {
                            DiamondPriceProviderMode.ModernApi -> "Authorized subscriber OAuth Client ID & Secret (JSON normalized Round & Pear lists)"
                            DiamondPriceProviderMode.LegacyApi -> "Authorized subscriber Legacy Username & Password HTTPS POST CSV lists"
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

        // 2. Opt-In Subscriber Authentication & Live Connectivity (Shown for Modern API & Legacy CSV Endpoint)
        if (isModern || isLegacy) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isModern) "Modern API Authentication & Sync" else "Legacy CSV Endpoint Authentication & Sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            keystoreBackingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        // Explicit connection authorization gate (never transmits without opt-in!)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Authorize Live Connection", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Required opt-in before transmitting subscriber credentials to official HTTPS endpoints.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.connectionAuthorized,
                                onCheckedChange = { onUpdateSettings(settings.copy(connectionAuthorized = it)) },
                            )
                        }

                        // Connection, Sync & Per-Shape Status Summary
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val connLabel = when {
                                    isSyncing -> "Connecting / Downloading..."
                                    syncMeta.isConnected && (sessionToken != null || isLegacy) -> "Connected (${activeProvider.label})"
                                    hasStoredCreds -> "Saved Credentials Ready (Not Connected)"
                                    else -> "Not Connected"
                                }
                                Text("Connection Status: $connLabel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Round List: ${syncMeta.roundPublicationDate} (${syncMeta.roundRecordCount} rows · ${DiamondPriceStore.evaluateFreshnessLabel(syncMeta.roundPublicationDate)})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    "Pear List: ${syncMeta.pearPublicationDate} (${syncMeta.pearRecordCount} rows · ${DiamondPriceStore.evaluateFreshnessLabel(syncMeta.pearPublicationDate)})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (syncMeta.lastSuccessfulSyncUtc.isNotBlank()) {
                                    Text("Last Successful Sync: ${syncMeta.lastSuccessfulSyncUtc}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (syncMeta.lastSyncError.isNotBlank()) {
                                    Text("Last Error: ${syncMeta.lastSyncError}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Provider-specific credential inputs
                        OutlinedTextField(
                            value = credId,
                            onValueChange = { credId = it },
                            label = { Text(if (isModern) "Client ID" else "Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = credSecret,
                            onValueChange = { credSecret = it },
                            label = {
                                Text(
                                    if (hasStoredCreds && credSecret.isEmpty()) {
                                        if (isModern) "Client Secret (Saved — leave blank to reuse)" else "Password (Saved — leave blank to reuse)"
                                    } else {
                                        if (isModern) "Client Secret" else "Password"
                                    },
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

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = settings.rememberCredentials,
                                onCheckedChange = { onUpdateSettings(settings.copy(rememberCredentials = it)) },
                            )
                            Text("Remember credentials securely in Android Keystore", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }

                        // Primary Live Connectivity Actions (Responsive FlowRow — zero compressed wrapping!)
                        ResponsiveActionRow {
                            OutlinedButton(
                                enabled = !isSyncing && credId.isNotBlank() && credSecret.isNotBlank() && settings.rememberCredentials,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val ok = DiamondKeystoreCredentialStore.saveCredentials(
                                        context,
                                        DiamondKeystoreCredentialStore.StoredCredentials(
                                            provider = activeProvider,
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

                            OutlinedButton(
                                enabled = !isSyncing && settings.connectionAuthorized,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val (id, sec) = resolveActiveCredPair()
                                    if (settings.rememberCredentials && credId.isNotBlank() && credSecret.isNotBlank()) {
                                        hasStoredCreds = DiamondKeystoreCredentialStore.saveCredentials(
                                            context,
                                            DiamondKeystoreCredentialStore.StoredCredentials(activeProvider, id, sec),
                                        )
                                    }
                                    onTestConnection(activeProvider, id, sec) { ok, msg ->
                                        credIsError = !ok
                                        credMsg = msg
                                    }
                                },
                            ) { NoWrapLabel("Test Connection") }

                            FilledTonalButton(
                                enabled = !isSyncing && settings.connectionAuthorized,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val (id, sec) = resolveActiveCredPair()
                                    if (settings.rememberCredentials && credId.isNotBlank() && credSecret.isNotBlank()) {
                                        hasStoredCreds = DiamondKeystoreCredentialStore.saveCredentials(
                                            context,
                                            DiamondKeystoreCredentialStore.StoredCredentials(activeProvider, id, sec),
                                        )
                                        credSecret = ""
                                    }
                                    onTestConnection(activeProvider, id, sec) { ok, msg ->
                                        credIsError = !ok
                                        credMsg = msg
                                    }
                                },
                            ) { NoWrapLabel("Connect") }

                            Button(
                                enabled = !isSyncing && settings.connectionAuthorized,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    val (id, sec) = resolveActiveCredPair()
                                    if (settings.rememberCredentials && credId.isNotBlank() && credSecret.isNotBlank()) {
                                        hasStoredCreds = DiamondKeystoreCredentialStore.saveCredentials(
                                            context,
                                            DiamondKeystoreCredentialStore.StoredCredentials(activeProvider, id, sec),
                                        )
                                        credSecret = ""
                                    }
                                    onDownloadLists(activeProvider, id, sec) { summary ->
                                        credIsError = summary.contains("failed", ignoreCase = true) || summary.contains("rejected", ignoreCase = true)
                                        credMsg = summary
                                    }
                                },
                            ) { NoWrapLabel(if (isSyncing) "Downloading..." else "Download / Update Lists") }
                        }

                        // MA-006/Sec 2 Fix: Credential status cleanly ABOVE Disconnect & Remove buttons!
                        HorizontalDivider()
                        AdaptiveStatusActionBlock(
                            statusText = "Stored Keystore Credentials: ${if (hasStoredCreds) "Saved (Encrypted)" else "None"}",
                            supportingText = "Credentials and secrets are never written to plain preferences, SQLite, logs, or backups.",
                        ) {
                            OutlinedButton(
                                enabled = !isSyncing && (syncMeta.isConnected || sessionToken != null),
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = {
                                    onDisconnectSession()
                                    credIsError = false
                                    credMsg = "Disconnected live session."
                                },
                            ) { NoWrapLabel("Disconnect") }
                            if (hasStoredCreds) {
                                OutlinedButton(
                                    enabled = !isSyncing,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        DiamondKeystoreCredentialStore.clearCredentials(context)
                                        onDisconnectSession()
                                        hasStoredCreds = false
                                        credId = ""
                                        credSecret = ""
                                        credIsError = false
                                        credMsg = "Removed saved encrypted credentials."
                                    },
                                ) { NoWrapLabel("Remove Saved Credentials") }
                            }
                        }

                        credMsg?.let { msg ->
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (credIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // 3. Optional Automatic Price Synchronization (Off by default!)
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Optional Automatic Price Synchronization", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Disabled by default. Requires explicit Live Connection authorization and saved credentials. Retains the last validated list if an update fails.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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

        // 4. Authorized Local CSV Import (SAF) & Local Cache Management
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Authorized CSV Import & Local Cache", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Import an authorized Round or Pear CSV locally. Shape is detected from content, malformed/overlapping brackets are rejected, and ambiguous 100× units require explicit confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ResponsiveActionRow {
                        FilledTonalButton(
                            onClick = onPickCsv,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Select CSV File") }
                        if (activeEntryCount > 0) {
                            OutlinedButton(
                                onClick = onClearCache,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Clear Cache ($activeEntryCount)") }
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

        // 5. Calculator Preferences
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Calculator Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
