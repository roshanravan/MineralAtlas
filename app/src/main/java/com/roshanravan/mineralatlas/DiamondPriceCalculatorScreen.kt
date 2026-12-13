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

    // Active provider & specification state
    var shape by rememberSaveable { mutableStateOf(settings.defaultShape) }
    var showExtendedShapes by rememberSaveable { mutableStateOf(false) }
    var benchmarkShape by rememberSaveable { mutableStateOf(settings.defaultShape.defaultBenchmark) }
    var manualBenchmarkOverride by rememberSaveable { mutableStateOf(false) }
    var weightText by rememberSaveable { mutableStateOf("1.50") }
    var colorGrade by rememberSaveable { mutableStateOf(settings.defaultColor) }
    var clarityGrade by rememberSaveable { mutableStateOf(settings.defaultClarity) }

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

    val useActiveListBenchmark = syncMeta.activeProvider != DiamondPriceProviderMode.Manual && lookup.matchedEntry != null
    val activeBenchmarkPerCt: BigDecimal? = if (useActiveListBenchmark) {
        lookup.matchedEntry?.pricePerCarat
    } else {
        DiamondPriceEngine.parseDecimal(manualReferenceText)?.takeIf { it > BigDecimal.ZERO }
    }

    val currentSourceLabel = when {
        syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture && lookup.matchedEntry != null ->
            "Fictional Demo Fixture (NOT Real Prices)"
        useActiveListBenchmark -> lookup.matchedEntry?.pricingSource ?: syncMeta.activeProvider.label
        activeBenchmarkPerCt != null -> "Manual Reference Price"
        else -> "Manual Pricing (Direct)"
    }
    val currentPubDate = if (useActiveListBenchmark) {
        lookup.matchedEntry?.publicationDate ?: "Unknown"
    } else {
        "Manual"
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

    // Recalculate cleanly whenever diamond specification or active benchmark changes (respecting lock mode!)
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
                    text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            DiamondCalcTab.Calculator -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Source, Publication Dates & Freshness Banner
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Diamond Price Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { activeTab = DiamondCalcTab.SetupSettings }) { Text("Provider / Import") }
                                }
                                Text(
                                    "Source: $currentSourceLabel · Date: $currentPubDate",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "Round List: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo Fixture" else syncMeta.roundPublicationDate}  ·  Pear List: ${if (syncMeta.activeProvider == DiamondPriceProviderMode.FictionalFixture) "Demo Fixture" else syncMeta.pearPublicationDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    DiamondPriceEngine.FANCY_LGD_GUARDRAIL_NOTE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // 2. Diamond Specification (Shape, Benchmark Override, Weight, Color, Clarity)
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Diamond Specification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    TextButton(onClick = { showExtendedShapes = !showExtendedShapes }) {
                                        Text(if (showExtendedShapes) "Core Shapes" else "Antique & Specialty")
                                    }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DiamondCalcShape.entries.filter { showExtendedShapes || !it.isExtended }.forEach { sh ->
                                        FilterChip(
                                            selected = shape == sh,
                                            onClick = {
                                                shape = sh
                                                if (!manualBenchmarkOverride) benchmarkShape = sh.defaultBenchmark
                                            },
                                            label = { Text(sh.label, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                // Benchmark list selector (Round vs Pear)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Benchmark:", style = MaterialTheme.typography.labelMedium)
                                    DiamondBenchmarkShape.entries.forEach { bs ->
                                        FilterChip(
                                            selected = benchmarkShape == bs,
                                            onClick = {
                                                benchmarkShape = bs
                                                manualBenchmarkOverride = true
                                            },
                                            label = { Text(bs.label, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                if (shape != DiamondCalcShape.Round && benchmarkShape == DiamondBenchmarkShape.Pear) {
                                    Text(
                                        DiamondPriceEngine.PEAR_BENCHMARK_NOTE,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Carat weight (3 decimals supported) + optional Weight Estimator link
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = weightText,
                                        onValueChange = { weightText = it },
                                        label = { Text("Weight (ct, e.g. 1.500)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(onClick = onOpenWeightEstimator) { Text("Est. Weight") }
                                }

                                // Color D–Z chips
                                Text("Color ($colorGrade)", style = MaterialTheme.typography.labelMedium)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    DiamondPriceEngine.COLOR_GRADES.forEach { c ->
                                        FilterChip(
                                            selected = colorGrade == c,
                                            onClick = { colorGrade = c },
                                            label = { Text(c, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }

                                // Clarity FL–I3 chips
                                Text("Clarity ($clarityGrade)", style = MaterialTheme.typography.labelMedium)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    DiamondPriceEngine.CLARITY_GRADES.forEach { cl ->
                                        FilterChip(
                                            selected = clarityGrade == cl,
                                            onClick = { clarityGrade = cl },
                                            label = { Text(cl, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                if (clarityGrade == "SI3") {
                                    Text(DiamondPriceEngine.SI3_COMMERCIAL_NOTE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }

                    // 3. Benchmark / Manual Reference Card
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (useActiveListBenchmark && lookup.matchedEntry != null) {
                                    val entry = lookup.matchedEntry!!
                                    Text(
                                        "Active Benchmark: $${DiamondPriceEngine.formatCurrency(entry.pricePerCarat, settings.currencyDecimals)}/ct  ·  Bracket: ${lookup.bracketLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(lookup.statusNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    liveResult.benchmarkTotal?.let { bt ->
                                        Text(
                                            "Benchmark Total (${weightText} ct): $${DiamondPriceEngine.formatCurrency(bt, settings.currencyDecimals)}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                } else {
                                    Text(
                                        if (syncMeta.activeProvider == DiamondPriceProviderMode.Manual) {
                                            "Manual Reference Price (Offline — Leave Blank for Direct Net Pricing)"
                                        } else {
                                            lookup.statusNote
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    OutlinedTextField(
                                        value = manualReferenceText,
                                        onValueChange = { manualReferenceText = it },
                                        label = { Text("Manual Reference USD / Carat (Optional)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    liveResult.benchmarkTotal?.let { bt ->
                                        Text(
                                            "Manual Reference Total: $${DiamondPriceEngine.formatCurrency(bt, settings.currencyDecimals)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Bidirectional Commercial Fields (Discount %, Net $/ct, Net Total $) + Quick Controls
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Bidirectional Pricing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        DiamondCalcLockMode.entries.forEach { lm ->
                                            FilterChip(
                                                selected = lockMode == lm,
                                                onClick = { lockMode = lm },
                                                label = { Text(lm.label, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }

                                // 3 independently editable commercial fields
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = if (activeBenchmarkPerCt != null) discountText else "",
                                        onValueChange = { raw ->
                                            discountText = raw
                                            lastEditedField = DiamondEditableField.AdjustmentPct
                                            val res = DiamondPriceEngine.calculateFromAdjustment(
                                                weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw),
                                            )
                                            syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                        },
                                        enabled = activeBenchmarkPerCt != null,
                                        label = { Text("Adj. %") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    OutlinedTextField(
                                        value = netPerCtText,
                                        onValueChange = { raw ->
                                            netPerCtText = raw
                                            lastEditedField = DiamondEditableField.NetPerCt
                                            val res = DiamondPriceEngine.calculateFromNetPerCt(
                                                weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw),
                                            )
                                            syncDerivedFields(res, skipField = DiamondEditableField.NetPerCt)
                                        },
                                        label = { Text("Net $/ct") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1.05f),
                                    )
                                    OutlinedTextField(
                                        value = netTotalText,
                                        onValueChange = { raw ->
                                            netTotalText = raw
                                            lastEditedField = DiamondEditableField.NetTotal
                                            val res = DiamondPriceEngine.calculateFromNetTotal(
                                                weightBd, activeBenchmarkPerCt, DiamondPriceEngine.parseDecimal(raw),
                                            )
                                            syncDerivedFields(res, skipField = DiamondEditableField.NetTotal)
                                        },
                                        label = { Text("Net Total $") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1.1f),
                                    )
                                }

                                if (!liveResult.valid && liveResult.errorMessage != null) {
                                    Text(
                                        liveResult.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                } else if (liveResult.valid) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                "Net: $${DiamondPriceEngine.formatCurrency(liveResult.netPerCt, 2)}/ct   ·   Total: $${DiamondPriceEngine.formatCurrency(liveResult.netTotal, 2)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            liveResult.adjustmentPct?.let { adj ->
                                                Text(
                                                    "Adjustment: ${DiamondPriceEngine.formatPercent(adj, settings.adjustmentDecimals)}  (Benchmark Total $${DiamondPriceEngine.formatCurrency(liveResult.benchmarkTotal ?: BigDecimal.ZERO, 2)})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick Absolute Presets (-5% to -50%)
                                if (activeBenchmarkPerCt != null) {
                                    Text("Quick Absolute Discount Presets", style = MaterialTheme.typography.labelSmall)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DiamondPriceEngine.QUICK_DISCOUNT_PRESETS.forEach { pct ->
                                            FilterChip(
                                                selected = DiamondPriceEngine.parseDecimal(discountText)?.compareTo(BigDecimal(pct)) == 0,
                                                onClick = {
                                                    discountText = pct.toString()
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, BigDecimal(pct))
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                label = { Text("$pct%", style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                    // Incremental Adjustments (-5, -1, +1, +5 percentage points)
                                    Text("Incremental Step (Percentage Points)", style = MaterialTheme.typography.labelSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DiamondPriceEngine.INCREMENTAL_STEPS.forEach { step ->
                                            OutlinedButton(
                                                onClick = {
                                                    val cur = DiamondPriceEngine.parseDecimal(discountText) ?: BigDecimal.ZERO
                                                    val next = cur.add(BigDecimal(step)).max(BigDecimal("-100"))
                                                    discountText = next.stripTrailingZeros().toPlainString()
                                                    lastEditedField = DiamondEditableField.AdjustmentPct
                                                    val res = DiamondPriceEngine.calculateFromAdjustment(weightBd, activeBenchmarkPerCt, next)
                                                    syncDerivedFields(res, skipField = DiamondEditableField.AdjustmentPct)
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(if (step > 0) "+$step" else "$step", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }

                                // Copy format, M+ Memory & Reset
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        enabled = liveResult.valid,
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
                                    ) { Text("Copy (${copyFormat.label})") }
                                    FilledTonalButton(
                                        onClick = {
                                            val vals = DiamondCopyFormat.entries
                                            copyFormat = vals[(copyFormat.ordinal + 1) % vals.size]
                                        },
                                    ) { Text("Format") }
                                    FilledTonalButton(
                                        enabled = liveResult.valid,
                                        onClick = {
                                            val item = DiamondMemoryItem(
                                                id = "dm_${System.currentTimeMillis()}",
                                                savedAtUtc = DiamondPriceStore.nowUtcStamp(),
                                                shape = shape,
                                                benchmarkShape = benchmarkShape,
                                                weightCt = weightText,
                                                colorGrade = colorGrade,
                                                clarityGrade = clarityGrade,
                                                referencePerCt = liveResult.benchmarkPerCt?.let { DiamondPriceEngine.formatCurrency(it, 2) },
                                                publicationDate = currentPubDate,
                                                sourceLabel = currentSourceLabel,
                                                adjustmentPct = liveResult.adjustmentPct?.let { DiamondPriceEngine.formatPercent(it, 2) },
                                                netPerCt = DiamondPriceEngine.formatCurrency(liveResult.netPerCt, 2),
                                                netTotal = DiamondPriceEngine.formatCurrency(liveResult.netTotal, 2),
                                            )
                                            memoryItems = DiamondPriceStore.addMemoryItem(context, item)
                                            statusBanner = "Saved to Memory (M+): ${item.weightCt} ct ${item.colorGrade} ${item.clarityGrade}"
                                        },
                                    ) { Text("M+") }
                                    OutlinedButton(
                                        onClick = {
                                            shape = settings.defaultShape
                                            benchmarkShape = settings.defaultShape.defaultBenchmark
                                            manualBenchmarkOverride = false
                                            weightText = "1.50"
                                            colorGrade = settings.defaultColor
                                            clarityGrade = settings.defaultClarity
                                            discountText = settings.defaultDiscountPct
                                            manualReferenceText = "10000"
                                            lastEditedField = DiamondEditableField.AdjustmentPct
                                            recalcFromSpecChange()
                                            statusBanner = "Reset calculator inputs."
                                        },
                                    ) { Text("Reset") }
                                }
                            }
                        }
                    }

                    statusBanner?.let { msg ->
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), modifier = Modifier.fillMaxWidth()) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }

                    // Required Legal Provider Disclosure (MA-008 Section 22)
                    item {
                        Text(
                            DiamondPriceEngine.REQUIRED_PROVIDER_DISCLOSURE,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            DiamondCalcTab.Matrix -> {
                DiamondPriceMatrixTab(
                    entries = effectiveEntries,
                    showHundreds = settings.showMatrixInHundreds,
                    onToggleHundreds = { v ->
                        settings = settings.copy(showMatrixInHundreds = v)
                        DiamondPriceStore.saveSettings(context, settings)
                    },
                    onSelectCell = { entry ->
                        benchmarkShape = entry.benchmarkShape
                        if (entry.benchmarkShape == DiamondBenchmarkShape.Round) shape = DiamondCalcShape.Round
                        weightText = entry.minimumCarat.toPlainString()
                        colorGrade = entry.colorGrade
                        clarityGrade = entry.clarityGrade
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Loaded ${entry.benchmarkShape.key} ${entry.minimumCarat}–${entry.maximumCarat} ct ${entry.colorGrade} ${entry.clarityGrade} ($${DiamondPriceEngine.formatCurrency(entry.pricePerCarat, 0)}/ct)."
                    },
                )
            }

            DiamondCalcTab.Memory -> {
                DiamondMemoryTab(
                    items = memoryItems,
                    onRecall = { item ->
                        shape = item.shape
                        benchmarkShape = item.benchmarkShape
                        weightText = item.weightCt
                        colorGrade = item.colorGrade
                        clarityGrade = item.clarityGrade
                        if (item.referencePerCt != null) manualReferenceText = item.referencePerCt
                        netPerCtText = item.netPerCt
                        netTotalText = item.netTotal
                        item.adjustmentPct?.replace("%", "")?.replace("+", "")?.let { discountText = it }
                        activeTab = DiamondCalcTab.Calculator
                        statusBanner = "Recalled (MR): ${item.weightCt} ct ${item.colorGrade} ${item.clarityGrade}"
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
                    pendingPreview = pendingImportPreview,
                    pendingScale = pendingImportScale,
                    onUpdateSettings = { next ->
                        settings = next
                        DiamondPriceStore.saveSettings(context, next)
                    },
                    onSelectProvider = { prov ->
                        syncMeta = syncMeta.copy(activeProvider = prov, lastSyncStatus = "Active provider: ${prov.label}")
                        DiamondPriceStore.saveSyncMetadata(context, syncMeta)
                        statusBanner = "Provider switched to ${prov.label}."
                    },
                    onPickCsv = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/octet-stream", "*/*")) },
                    onChangePreviewScale = { sc ->
                        pendingImportScale = sc
                        pendingCsvRaw?.let { raw ->
                            pendingImportPreview = DiamondPriceListParser.inspectAndParseCsv(
                                rawText = raw,
                                priceListId = "preview",
                                sourceLabel = "Authorized Local CSV",
                                importedAtUtc = DiamondPriceStore.nowUtcStamp(),
                                explicitScale = sc,
                            )
                        }
                    },
                    onCommitCsvImport = {
                        val preview = pendingImportPreview
                        val raw = pendingCsvRaw
                        if (preview != null && preview.valid && raw != null) {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    val shapes = preview.entries.map { it.benchmarkShape }.distinct()
                                    shapes.forEach { sh ->
                                        DiamondPriceStore.commitPriceList(
                                            context = context,
                                            shape = sh,
                                            provider = DiamondPriceProviderMode.AuthorizedCsv,
                                            sourceFormat = "CSV",
                                            publicationDate = preview.publicationDate,
                                            rawChecksumSource = raw,
                                            entries = preview.entries,
                                        )
                                    }
                                }
                                activeEntries = DiamondPriceStore.loadActiveEntries(context)
                                syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                                pendingCsvRaw = null
                                pendingImportPreview = null
                                pendingImportScale = null
                                statusBanner = "Imported ${preview.recordCount} validated price records locally."
                            }
                        }
                    },
                    onClearCache = {
                        DiamondPriceStore.clearAllCachedPriceLists(context)
                        activeEntries = emptyList()
                        syncMeta = DiamondPriceStore.loadSyncMetadata(context)
                        statusBanner = "Cleared all local cached price lists."
                    },
                )
            }
        }
    }
}

@Composable
private fun DiamondPriceMatrixTab(
    entries: List<DiamondPriceEntry>,
    showHundreds: Boolean,
    onToggleHundreds: (Boolean) -> Unit,
    onSelectCell: (DiamondPriceEntry) -> Unit,
) {
    var selectedShape by remember { mutableStateOf(DiamondBenchmarkShape.Round) }
    val shapeEntries = remember(entries, selectedShape) { entries.filter { it.benchmarkShape == selectedShape } }
    val brackets = remember(shapeEntries) {
        shapeEntries.map { it.minimumCarat to it.maximumCarat }.distinct().sortedBy { it.first }
    }
    var selectedBracketIdx by remember(brackets) { mutableIntStateOf(brackets.indexOfFirst { it.first == BigDecimal("1.50") }.coerceAtLeast(0)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Price Matrix Viewer (Tap Cell to Populate Calculator)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        DiamondBenchmarkShape.entries.forEach { sh ->
                            FilterChip(
                                selected = selectedShape == sh,
                                onClick = { selectedShape = sh },
                                label = { Text(sh.label) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        FilterChip(
                            selected = showHundreds,
                            onClick = { onToggleHundreds(!showHundreds) },
                            label = { Text(if (showHundreds) "Hundreds (×100)" else "Full USD ($)") },
                        )
                    }
                    if (brackets.isEmpty()) {
                        Text(
                            "No active price list loaded. Import an authorized CSV or enable Fictional Demo Fixtures in Setup & Settings to inspect the matrix. (Bulk export is intentionally disabled.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            brackets.forEachIndexed { idx, (lo, hi) ->
                                FilterChip(
                                    selected = selectedBracketIdx == idx,
                                    onClick = { selectedBracketIdx = idx },
                                    label = { Text("${lo.toPlainString()}–${hi.toPlainString()} ct", style = MaterialTheme.typography.labelSmall) },
                                )
                            }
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
                            if (showHundreds) "Values shown in Traditional Hundreds (multiply × 100 for USD/ct)" else "Values shown in Actual Full USD / Carat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        // Header Row
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Col", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                            clarities.forEach { cl ->
                                Text(cl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp))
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
                                            modifier = Modifier.width(68.dp).height(34.dp),
                                        ) {
                                            Text(disp, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    } else {
                                        Text("—", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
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
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Calculator Memory (${items.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (items.isNotEmpty()) {
                    TextButton(onClick = onClearAll) { Text("MC (Clear All)") }
                }
            }
        }
        if (items.isEmpty()) {
            item {
                Text(
                    "Tap M+ in the Calculator tab to store individual calculations locally. Recall any entry (MR) without losing historical values.",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onRecall(m) }) { Text("MR (Recall)") }
                        TextButton(onClick = { onDelete(m.id) }) { Text("Delete") }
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
    pendingPreview: DiamondPriceImportPreview?,
    pendingScale: PriceUnitScaleMode?,
    onUpdateSettings: (DiamondCalculatorSettings) -> Unit,
    onSelectProvider: (DiamondPriceProviderMode) -> Unit,
    onPickCsv: () -> Unit,
    onChangePreviewScale: (PriceUnitScaleMode) -> Unit,
    onCommitCsvImport: () -> Unit,
    onClearCache: () -> Unit,
) {
    val context = LocalContext.current
    var credId by remember { mutableStateOf("") }
    var credSecret by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var hasStoredCreds by remember { mutableStateOf(DiamondKeystoreCredentialStore.hasCredentials(context)) }
    var credMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Provider Selection
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pricing Provider Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Manual Pricing works 100% offline and free. Eligible subscribers must supply their own authorized access—MineralAtlas does not sell subscriptions or bundle real price lists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DiamondPriceProviderMode.entries.forEach { mode ->
                        val isLiveProvider = mode.requiresNetwork
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = syncMeta.activeProvider == mode,
                                enabled = !isLiveProvider || settings.liveTestingUnlocked,
                                onClick = { onSelectProvider(mode) },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                if (isLiveProvider && !settings.liveTestingUnlocked) {
                                    Text(
                                        "Disabled pending live subscriber connectivity & licensing validation.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Authorized Local CSV Import (SAF)
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Authorized CSV Import (Storage Access Framework)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Import an authorized Round or Pear CSV file locally. Shape is detected from content, overlapping brackets and malformed rows are rejected, and ambiguous 100× units require explicit confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onPickCsv) { Text("Select CSV File") }
                        if (activeEntryCount > 0) {
                            OutlinedButton(onClick = onClearCache) { Text("Clear Cache ($activeEntryCount)") }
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
                                    "Detected Shape: ${p.detectedShape?.label ?: "Unknown"} · Records: ${p.recordCount} · Brackets: ${p.uniqueBracketCount} · Date: ${p.publicationDate}",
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PriceUnitScaleMode.entries.forEach { sc ->
                                            val chosen = (pendingScale ?: p.suggestedScale) == sc
                                            FilterChip(
                                                selected = chosen,
                                                onClick = { onChangePreviewScale(sc) },
                                                label = { Text(sc.label, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                    Button(
                                        enabled = !p.needsUnitConfirmation || pendingScale != null,
                                        onClick = onCommitCsvImport,
                                    ) {
                                        Text(
                                            if (p.needsUnitConfirmation && pendingScale == null) "Select Price Units Above to Confirm"
                                            else "Commit Validated Price List Locally",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Secure Keystore Credential Storage & Live Testing Gate
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Account Security (Android Keystore AES-256-GCM)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Credentials are encrypted locally using Android Keystore hardware-backed AES-256-GCM and never written to plain preferences, SQLite, logs, or backups. Live Legacy/Modern API sync stays disabled until verified with an authorized subscriber account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Stored Keystore Credentials: ${if (hasStoredCreds) "Saved (Encrypted)" else "None"}", style = MaterialTheme.typography.labelMedium)
                        if (hasStoredCreds) {
                            OutlinedButton(onClick = {
                                DiamondKeystoreCredentialStore.clearCredentials(context)
                                hasStoredCreds = false
                                credId = ""
                                credSecret = ""
                                credMsg = "Encrypted credentials wiped."
                            }) { Text("Disconnect / Wipe") }
                        }
                    }
                    OutlinedTextField(
                        value = credId,
                        onValueChange = { credId = it },
                        label = { Text("Username / Client ID (Optional Local Test)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = credSecret,
                        onValueChange = { credSecret = it },
                        label = { Text("Password / Client Secret") },
                        singleLine = true,
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            TextButton(onClick = { showSecret = !showSecret }) {
                                Text(if (showSecret) "Hide" else "Show")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = credId.isNotBlank() && credSecret.isNotBlank(),
                            onClick = {
                                val ok = DiamondKeystoreCredentialStore.saveCredentials(
                                    context,
                                    DiamondKeystoreCredentialStore.StoredCredentials(
                                        provider = syncMeta.activeProvider,
                                        primaryId = credId.trim(),
                                        secret = credSecret,
                                    ),
                                )
                                hasStoredCreds = ok
                                credSecret = ""
                                credMsg = if (ok) "Saved encrypted credentials in Android Keystore." else "Keystore unavailable on this device."
                            },
                        ) { Text("Save in Keystore") }
                    }
                    credMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                }
            }
        }

        // 4. Calculator Preferences
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Calculator Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Explicit FL → IF Reference Mapping", style = MaterialTheme.typography.bodyMedium)
                            Text("When enabled, FL lookups explicitly map to IF benchmark entries with clear notice.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.mapFlToIf,
                            onCheckedChange = { onUpdateSettings(settings.copy(mapFlToIf = it)) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Currency Decimals:", style = MaterialTheme.typography.labelMedium)
                        listOf(0, 2).forEach { dec ->
                            FilterChip(
                                selected = settings.currencyDecimals == dec,
                                onClick = { onUpdateSettings(settings.copy(currencyDecimals = dec)) },
                                label = { Text("$dec") },
                            )
                        }
                    }
                }
            }
        }

        // 5. Required Legal Provider Disclosure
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
