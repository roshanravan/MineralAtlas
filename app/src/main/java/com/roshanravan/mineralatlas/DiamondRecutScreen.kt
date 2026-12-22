package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Native Material 3 Jetpack Compose Diamond Recut & Yield Planner (MineralAtlas v1.2.0).
 *
 * Implements the 6 scientifically qualified Round Brilliant modules with collapsible sections,
 * blank-on-launch transaction state, optional Help & Examples, exact synchronized 2D meridional
 * Canvas overlay, Diamond Price Calculator integration, Inclusion Plotter linking, offline
 * persistence, and printable PDF export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiamondRecutPlannerScreen(
    initialQuery: String = "",
    onOpenDiamondPriceCalc: () -> Unit = {},
    onOpenInclusionPlotter: () -> Unit = {},
    onOpenWorkbench: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Persistent reusable user preferences (preserved across New Calculation)
    var inputMode by rememberSaveable { mutableStateOf(DiamondRecutStore.loadDefaultMode(context)) }
    val initTol = remember { DiamondRecutStore.loadTolerances(context) }
    var tolDMinText by rememberSaveable { mutableStateOf(initTol.dMinTolMm.toString()) }
    var tolDMaxText by rememberSaveable { mutableStateOf(initTol.dMaxTolMm.toString()) }
    var tolCaText by rememberSaveable { mutableStateOf(initTol.crownAngleTolDeg.toString()) }
    var tolPaText by rememberSaveable { mutableStateOf(initTol.pavilionAngleTolDeg.toString()) }
    var tolWtText by rememberSaveable { mutableStateOf(initTol.weightTolCt.toString()) }

    // Transaction-specific fields — strictly EMPTY on launch (never auto-filled with synthetic examples!)
    var currentEvalId by rememberSaveable { mutableStateOf("recut_${System.currentTimeMillis()}") }
    var stoneLabel by rememberSaveable { mutableStateOf("") }
    var weightText by rememberSaveable { mutableStateOf("") }
    var dMinText by rememberSaveable { mutableStateOf("") }
    var dMaxText by rememberSaveable { mutableStateOf("") }
    var depthText by rememberSaveable { mutableStateOf("") }
    var tableText by rememberSaveable { mutableStateOf("") }
    var crownAngleText by rememberSaveable { mutableStateOf("") }
    var pavilionAngleText by rememberSaveable { mutableStateOf("") }
    var girdleText by rememberSaveable { mutableStateOf("") }
    var culetText by rememberSaveable { mutableStateOf("") }

    // Target proportions for User-Defined Target
    var selectedScenarioKind by rememberSaveable { mutableStateOf(RecutScenarioKind.BALANCED_PROPORTIONS) }
    var targetTableText by rememberSaveable { mutableStateOf("57.0") }
    var targetCaText by rememberSaveable { mutableStateOf("34.5") }
    var targetPaText by rememberSaveable { mutableStateOf("40.8") }
    var targetGirdleText by rememberSaveable { mutableStateOf("3.0") }
    var targetCuletText by rememberSaveable { mutableStateOf("0.0") }

    // 2D Geometry overlay controls
    var previewFullDMin by rememberSaveable { mutableStateOf(false) }
    var diagramZoom by remember { mutableFloatStateOf(1f) }

    // Commercial threshold
    var thresholdText by rememberSaveable { mutableStateOf("1.00") }

    // Financial inputs (integrated with DiamondPriceStore)
    val activePriceEntries by produceState<List<DiamondPriceEntry>>(emptyList(), context) {
        value = withContext(Dispatchers.IO) { DiamondPriceStore.loadActiveEntries(context) }
    }
    val priceSettings = remember(context) { DiamondPriceStore.loadSettings(context) }
    var useBenchmarkLookup by rememberSaveable { mutableStateOf(false) }
    var origColor by rememberSaveable { mutableStateOf(priceSettings.defaultColor) }
    var origClarity by rememberSaveable { mutableStateOf(priceSettings.defaultClarity) }
    var finColor by rememberSaveable { mutableStateOf(priceSettings.defaultColor) }
    var finClarity by rememberSaveable { mutableStateOf(priceSettings.defaultClarity) }
    var origPriceText by rememberSaveable { mutableStateOf("") }
    var origAdjText by rememberSaveable { mutableStateOf("0") }
    var finPriceText by rememberSaveable { mutableStateOf("") }
    var finAdjText by rememberSaveable { mutableStateOf("0") }
    var acqCostText by rememberSaveable { mutableStateOf("") }
    var cutCostText by rememberSaveable { mutableStateOf("") }
    var labCostText by rememberSaveable { mutableStateOf("") }
    var shipCostText by rememberSaveable { mutableStateOf("") }
    var insCostText by rememberSaveable { mutableStateOf("") }
    var otherCostText by rememberSaveable { mutableStateOf("") }
    var manualFinWtText by rememberSaveable { mutableStateOf("") }

    // Qualitative observations, linked plot, notes
    var selectedObs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var linkedPlotId by rememberSaveable { mutableStateOf<String?>(null) }
    var examNotes by rememberSaveable { mutableStateOf("") }

    // Collapsible sections
    var expOriginal by rememberSaveable { mutableStateOf(true) }
    var expObjectives by rememberSaveable { mutableStateOf(true) }
    var expGeometry by rememberSaveable { mutableStateOf(true) }
    var expScenarios by rememberSaveable { mutableStateOf(true) }
    var expWeightYield by rememberSaveable { mutableStateOf(true) }
    var expThresholds by rememberSaveable { mutableStateOf(false) }
    var expFinancial by rememberSaveable { mutableStateOf(false) }
    var expExam by rememberSaveable { mutableStateOf(false) }
    var expSaveExport by rememberSaveable { mutableStateOf(false) }
    var showTolerances by rememberSaveable { mutableStateOf(false) }
    var showHelpExamples by remember { mutableStateOf(false) }

    var savedEvals by remember { mutableStateOf(DiamondRecutStore.loadSaved(context)) }
    val savedPlots = remember(context) { InclusionPlotterStore.loadSavedPlots(context) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var lastPdfFile by remember { mutableStateOf<File?>(null) }

    fun clearTransaction() {
        currentEvalId = "recut_${System.currentTimeMillis()}"
        stoneLabel = ""
        weightText = ""
        dMinText = ""
        dMaxText = ""
        depthText = ""
        tableText = ""
        crownAngleText = ""
        pavilionAngleText = ""
        girdleText = ""
        culetText = ""
        origPriceText = ""
        origAdjText = "0"
        finPriceText = ""
        finAdjText = "0"
        acqCostText = ""
        cutCostText = ""
        labCostText = ""
        shipCostText = ""
        insCostText = ""
        otherCostText = ""
        manualFinWtText = ""
        selectedObs = emptySet()
        linkedPlotId = null
        examNotes = ""
        previewFullDMin = false
        diagramZoom = 1f
        lastPdfFile = null
        statusMsg = "Cleared calculation. Preferences & measurement tolerances preserved."
    }

    // Build engine inputs cleanly — NEVER silently substitute missing values!
    val tolerances = RecutTolerances(
        dMinTolMm = tolDMinText.trim().toDoubleOrNull() ?: -1.0,
        dMaxTolMm = tolDMaxText.trim().toDoubleOrNull() ?: -1.0,
        crownAngleTolDeg = tolCaText.trim().toDoubleOrNull() ?: -1.0,
        pavilionAngleTolDeg = tolPaText.trim().toDoubleOrNull() ?: -1.0,
        weightTolCt = tolWtText.trim().toDoubleOrNull() ?: -1.0,
    )
    val diamondInput = RecutDiamondInput(
        weightCt = weightText.trim().replace(",", "").toDoubleOrNull(),
        dMinMm = dMinText.trim().replace(",", "").toDoubleOrNull(),
        dMaxMm = dMaxText.trim().replace(",", "").toDoubleOrNull(),
        depthMm = depthText.trim().replace(",", "").toDoubleOrNull(),
        tablePct = if (inputMode == RecutInputMode.ADVANCED) tableText.trim().toDoubleOrNull() else null,
        crownAngleDeg = if (inputMode == RecutInputMode.ADVANCED) crownAngleText.trim().toDoubleOrNull() else null,
        pavilionAngleDeg = if (inputMode == RecutInputMode.ADVANCED) pavilionAngleText.trim().toDoubleOrNull() else null,
        girdlePct = if (inputMode == RecutInputMode.ADVANCED) girdleText.trim().toDoubleOrNull() else null,
        culetPct = if (inputMode == RecutInputMode.ADVANCED) {
            if (culetText.isBlank()) 0.0 else culetText.trim().toDoubleOrNull()
        } else null,
        tolerances = tolerances,
        stoneLabel = stoneLabel,
    )

    val geomAnalysis = remember(diamondInput, inputMode) {
        DiamondRecutEngine.analyzeGeometry(diamondInput, inputMode)
    }

    val userTargetSpec = remember(targetTableText, targetCaText, targetPaText, targetGirdleText, targetCuletText) {
        RecutTargetSpec(
            kind = RecutScenarioKind.USER_DEFINED,
            displayName = "User-Defined Target",
            tablePct = targetTableText.trim().toDoubleOrNull() ?: Double.NaN,
            crownAngleDeg = targetCaText.trim().toDoubleOrNull() ?: Double.NaN,
            pavilionAngleDeg = targetPaText.trim().toDoubleOrNull() ?: Double.NaN,
            girdlePct = targetGirdleText.trim().toDoubleOrNull() ?: Double.NaN,
            culetPct = if (targetCuletText.isBlank()) 0.0 else (targetCuletText.trim().toDoubleOrNull() ?: Double.NaN),
        )
    }

    val scenarioUser = remember(diamondInput, inputMode, userTargetSpec) {
        DiamondRecutEngine.evaluateScenario(diamondInput, inputMode, userTargetSpec)
    }
    val scenarioBalanced = remember(diamondInput, inputMode) {
        DiamondRecutEngine.evaluateScenario(diamondInput, inputMode, RecutTargetSpec.BALANCED_DEFAULT)
    }
    val scenarioMaxRet = remember(diamondInput, inputMode) {
        DiamondRecutEngine.solveMaxModeledRetentionWithinSelectedProportions(diamondInput, inputMode)
    }
    val allScenarios = listOf(scenarioUser, scenarioBalanced, scenarioMaxRet)
    val activeScenario = when (selectedScenarioKind) {
        RecutScenarioKind.USER_DEFINED -> scenarioUser
        RecutScenarioKind.BALANCED_PROPORTIONS -> scenarioBalanced
        RecutScenarioKind.MAX_RETENTION_SELECTED -> scenarioMaxRet
    }

    val thresholdAnalysis = remember(diamondInput.weightCt, thresholdText, activeScenario) {
        DiamondRecutEngine.analyzeCommercialThreshold(
            originalWeightCt = diamondInput.weightCt,
            thresholdCt = thresholdText.trim().toDoubleOrNull(),
            scenario = activeScenario,
        )
    }

    // Helper to build synchronized financial result for ANY scenario (fixes prototype Balanced-substitution bug!)
    fun computeFinancialFor(scenario: RecutScenarioEvaluation, allowManualOverride: Boolean): RecutFinancialResult {
        val hasManualOverride = allowManualOverride && manualFinWtText.isNotBlank()
        val effectiveFinWt = if (hasManualOverride) {
            manualFinWtText.trim().replace(",", "").toDoubleOrNull()
        } else {
            scenario.calibratedModeledWeightCt
        }

        val origLookup = if (useBenchmarkLookup && diamondInput.weightCt != null && diamondInput.weightCt > 0.0) {
            DiamondPriceEngine.lookupBenchmark(
                entries = activePriceEntries,
                benchmarkShape = DiamondBenchmarkShape.Round,
                weightCt = BigDecimal.valueOf(diamondInput.weightCt),
                colorGrade = origColor,
                clarityGrade = origClarity,
                mapFlToIf = priceSettings.mapFlToIf,
                enableList10 = priceSettings.enableList10,
            )
        } else null

        val finLookup = if (useBenchmarkLookup && effectiveFinWt != null && effectiveFinWt > 0.0) {
            DiamondPriceEngine.lookupBenchmark(
                entries = activePriceEntries,
                benchmarkShape = DiamondBenchmarkShape.Round,
                weightCt = BigDecimal.valueOf(effectiveFinWt),
                colorGrade = finColor,
                clarityGrade = finClarity,
                mapFlToIf = priceSettings.mapFlToIf,
                enableList10 = priceSettings.enableList10,
            )
        } else null

        val origBasePrice = if (useBenchmarkLookup && origLookup?.matchedEntry != null) {
            origLookup.matchedEntry.pricePerCarat
        } else {
            DiamondPriceEngine.parseDecimal(origPriceText)
        }
        val finBasePrice = if (useBenchmarkLookup && finLookup?.matchedEntry != null) {
            finLookup.matchedEntry.pricePerCarat
        } else {
            DiamondPriceEngine.parseDecimal(finPriceText)
        }

        val srcNote = if (useBenchmarkLookup) {
            val conv = if (priceSettings.enableList10) "List 10 enabled (List 5 fallback)" else "Traditional List 5"
            "Diamond Price Calculator ($conv · ${origLookup?.bracketLabel ?: "Manual"} -> ${finLookup?.bracketLabel ?: "Manual"})"
        } else "Manual Pricing"

        fun parseExp(raw: String): BigDecimal =
            if (raw.isBlank()) BigDecimal.ZERO else (DiamondPriceEngine.parseDecimal(raw) ?: BigDecimal("-1"))

        return DiamondRecutEngine.evaluateFinancials(
            RecutFinancialInput(
                originalWeightCt = diamondInput.weightCt,
                finishedWeightCt = effectiveFinWt,
                isManualFinishedWeightOverride = hasManualOverride,
                originalMarketPricePerCtUsd = origBasePrice,
                originalDiscountPct = DiamondPriceEngine.parseDecimal(origAdjText) ?: BigDecimal.ZERO,
                originalAcquisitionCostUsd = if (acqCostText.isBlank()) null else (DiamondPriceEngine.parseDecimal(acqCostText) ?: BigDecimal("-1")),
                expectedFinishedPricePerCtUsd = finBasePrice,
                expectedFinishedDiscountPct = DiamondPriceEngine.parseDecimal(finAdjText) ?: BigDecimal.ZERO,
                recuttingCostUsd = parseExp(cutCostText),
                laboratoryFeeUsd = parseExp(labCostText),
                shippingCostUsd = parseExp(shipCostText),
                insuranceCostUsd = parseExp(insCostText),
                otherExpensesUsd = parseExp(otherCostText),
                sensitivityLowWeightCt = scenario.sensitivityRange?.lowWeightCt,
                sensitivityHighWeightCt = scenario.sensitivityRange?.highWeightCt,
                pricingSourceNote = srcNote,
            )
        )
    }

    val activeFinancial = computeFinancialFor(activeScenario, allowManualOverride = true)

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Card with New Calculation / Clear + Help & Examples
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Diamond Recut & Yield Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Round Brilliant analytical planning workbench (100% offline). Idealized geometric model — real-world manufacturing accuracy has not been empirically established.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    ResponsiveActionRow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                        Button(onClick = ::clearTransaction, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("New Calculation")
                        }
                        OutlinedButton(onClick = { showHelpExamples = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("Help & Examples")
                        }
                    }
                    ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                        RecutInputMode.entries.forEach { m ->
                            FilterChip(
                                selected = inputMode == m,
                                onClick = {
                                    inputMode = m
                                    DiamondRecutStore.saveDefaultMode(context, m)
                                },
                                label = { NoWrapLabel(m.label) },
                            )
                        }
                    }
                }
            }
        }

        if (statusMsg != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(statusMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (lastPdfFile != null) {
                            TextButton(onClick = {
                                DiamondRecutExporter.sharePdf(context, lastPdfFile!!, stoneLabel.ifBlank { "Diamond Recut Plan" })
                            }) { Text("Share PDF") }
                        }
                    }
                }
            }
        }

        // 1. Original Diamond
        item {
            ClassicDiamondReferenceCard(
                cutId = "classic_eps_01_classic_round",
                title = "Classic Round Profile Reference",
                caption = "Restored classic pinkish Round Brilliant crown, girdle, pavilion, and side-profile illustration for visual orientation alongside the analytical 2D meridional recut geometry.",
                showSideProfileByDefault = true,
                initiallyExpanded = false,
            )
        }

        item {
            CollapsibleRecutSection(
                title = "1. Original Diamond",
                badge = geomAnalysis.classification.label,
                expanded = expOriginal,
                onToggle = { expOriginal = !expOriginal },
            ) {
                OutlinedTextField(
                    value = stoneLabel,
                    onValueChange = { stoneLabel = it },
                    label = { Text("Stone Ref / Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Actual Weight (ct) · Measured", weightText, { weightText = it }, Modifier.weight(1f))
                    RecutDecimalField("Total Depth (mm) · Measured", depthText, { depthText = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Min Diameter D_min (mm)", dMinText, { dMinText = it }, Modifier.weight(1f))
                    RecutDecimalField("Max Diameter D_max (mm)", dMaxText, { dMaxText = it }, Modifier.weight(1f))
                }
                if (inputMode == RecutInputMode.ADVANCED) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecutDecimalField("Table (%) · Report", tableText, { tableText = it }, Modifier.weight(1f))
                        RecutDecimalField("Girdle (%) · Report", girdleText, { girdleText = it }, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecutDecimalField("Crown Angle (°) · Report", crownAngleText, { crownAngleText = it }, Modifier.weight(1f))
                        RecutDecimalField("Pavilion Angle (°) · Report", pavilionAngleText, { pavilionAngleText = it }, Modifier.weight(1f))
                    }
                    RecutDecimalField("Culet (%) · Report (0 if Pointed/None)", culetText, { culetText = it }, Modifier.fillMaxWidth())

                    TextButton(onClick = { showTolerances = !showTolerances }) {
                        Text(if (showTolerances) "Hide Measurement Tolerances" else "Adjust Measurement Tolerances (Saved)")
                    }
                    if (showTolerances) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecutDecimalField("±D_min (mm)", tolDMinText, { tolDMinText = it }, Modifier.weight(1f))
                            RecutDecimalField("±D_max (mm)", tolDMaxText, { tolDMaxText = it }, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecutDecimalField("±CA (°)", tolCaText, { tolCaText = it }, Modifier.weight(1f))
                            RecutDecimalField("±PA (°)", tolPaText, { tolPaText = it }, Modifier.weight(1f))
                            RecutDecimalField("±Weight (ct)", tolWtText, { tolWtText = it }, Modifier.weight(1f))
                        }
                        OutlinedButton(onClick = {
                            if (DiamondRecutEngine.validateTolerances(tolerances).isEmpty()) {
                                DiamondRecutStore.saveTolerances(context, tolerances)
                                statusMsg = "Saved default measurement tolerances."
                            }
                        }) { NoWrapLabel("Save Default Tolerances") }
                    }
                } else {
                    Text(
                        "Basic Mode computes measured geometry, commercial weight thresholds, and user-priced financials. Switch to Advanced Mode and enter Table%, Crown Angle, Pavilion Angle & Girdle% to model geometric containment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Geometry Diagnostics & Validation
                geomAnalysis.errors.forEach { err ->
                    Text("• $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                geomAnalysis.warnings.forEach { warn ->
                    Text("• $warn", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
                geomAnalysis.antiquePreservationAdvisory?.let { adv ->
                    Text(adv, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
                if (geomAnalysis.valid && geomAnalysis.dAvgMm != null) {
                    HorizontalDivider()
                    Text(
                        String.format(
                            Locale.US,
                            "Avg D: %.2f mm · OOR: %.2f%% · Measured Depth: %.2f%% · GIA Est: %.2f ct (Ratio %.2f)",
                            geomAnalysis.dAvgMm,
                            geomAnalysis.outOfRoundPct ?: 0.0,
                            geomAnalysis.measuredDepthPct ?: 0.0,
                            geomAnalysis.giaEmpiricalWeightCt ?: 0.0,
                            geomAnalysis.giaWeightRatio ?: 0.0,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    geomAnalysis.originalProfile?.let { p ->
                        Text(
                            String.format(
                                Locale.US,
                                "Crown Height: %.2f%% (%.2f mm) · Pavilion Depth: %.2f%% (%.2f mm) · Geometric Depth: %.2f%% (Δ %+.2f pts) · 57-Facet Model Wt: %.3f ct",
                                p.crownHeightPct, p.crownHeightMm, p.pavilionDepthPct, p.pavilionDepthMm,
                                p.totalDepthPct, geomAnalysis.depthConsistencyDiffPct ?: 0.0, p.densityWeightCt,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 2. Recut Objectives
        item {
            CollapsibleRecutSection(
                title = "2. Recut Objectives (User-Defined Target)",
                badge = "GEOMETRIC CONFIG",
                expanded = expObjectives,
                onToggle = { expObjectives = !expObjectives },
            ) {
                Text(
                    "Balanced Proportions (57% / 34.5° / 40.8° / 3.0% G) and User-Defined Targets describe geometric configurations ONLY — they do NOT guarantee an official GIA/AGS cut grade.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Target Table (%)", targetTableText, { targetTableText = it }, Modifier.weight(1f))
                    RecutDecimalField("Target Girdle (%)", targetGirdleText, { targetGirdleText = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Target Crown (°)", targetCaText, { targetCaText = it }, Modifier.weight(1f))
                    RecutDecimalField("Target Pavilion (°)", targetPaText, { targetPaText = it }, Modifier.weight(1f))
                    RecutDecimalField("Target Culet (%)", targetCuletText, { targetCuletText = it }, Modifier.weight(1f))
                }
            }
        }

        // 3. Interactive 2D Geometry Comparison
        item {
            CollapsibleRecutSection(
                title = "3. Interactive Geometry Comparison (2D)",
                badge = activeScenario.classification.label,
                expanded = expGeometry,
                onToggle = { expGeometry = !expGeometry },
            ) {
                ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    FilterChip(
                        selected = previewFullDMin,
                        onClick = { previewFullDMin = !previewFullDMin },
                        label = { NoWrapLabel(if (previewFullDMin) "Full D_min Containment Check ON" else "Preview at Full D_min") },
                    )
                    OutlinedButton(onClick = { diagramZoom = (diagramZoom * 1.2f).coerceAtMost(2.5f) }) { NoWrapLabel("Zoom +") }
                    OutlinedButton(onClick = { diagramZoom = (diagramZoom / 1.2f).coerceAtLeast(0.8f) }) { NoWrapLabel("Zoom −") }
                    TextButton(onClick = { diagramZoom = 1f }) { Text("Reset") }
                }
                RecutMeridionalCanvas(
                    scenario = activeScenario,
                    previewFullDMin = previewFullDMin,
                    zoom = diagramZoom,
                )
                if (previewFullDMin && activeScenario.fullDiameterContainment != null) {
                    val chk = activeScenario.fullDiameterContainment
                    Text(
                        if (chk.fitsInsideIdealizedModel) "Full D_min preview fits inside the idealized meridional profile."
                        else "CONTAINMENT FAILURE AT FULL D_min: ${chk.violatedRegions.joinToString(" ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (chk.fitsInsideIdealizedModel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    RecutEngineConstants.MODEL_NOT_3D_SCAN_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 4. Recut Scenarios (Click to select & sync Financial Analysis!)
        item {
            CollapsibleRecutSection(
                title = "4. Recut Scenarios (Tap to Select)",
                badge = activeScenario.classification.label,
                expanded = expScenarios,
                onToggle = { expScenarios = !expScenarios },
            ) {
                allScenarios.forEach { sc ->
                    val isSel = sc.kind == selectedScenarioKind
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth().clickable { selectedScenarioKind = sc.kind },
                        border = BorderStroke(
                            if (isSel) 2.dp else 1.dp,
                            if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(sc.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                AssistChip(onClick = { selectedScenarioKind = sc.kind }, label = { Text(sc.classification.label, style = MaterialTheme.typography.labelSmall) })
                            }
                            if (sc.classification == RecutResultClass.MODELED_ESTIMATE) {
                                Text(
                                    String.format(
                                        Locale.US,
                                        "Calibrated: %.3f ct (%.1f%%) · Loss: %.3f ct · Max D: %.2f mm · Depth: %.2f mm",
                                        sc.calibratedModeledWeightCt ?: 0.0,
                                        sc.retentionPct ?: 0.0,
                                        sc.estimatedMaterialLossCt ?: 0.0,
                                        sc.maxModeledDiameterMm ?: 0.0,
                                        sc.modeledFinishedDepthMm ?: 0.0,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    String.format(
                                        Locale.US,
                                        "Density-based 57-facet wt: %.3f ct · Sensitivity: %.3f–%.3f ct",
                                        sc.rawDensityBasedWeightCt ?: 0.0,
                                        sc.sensitivityRange?.lowWeightCt ?: 0.0,
                                        sc.sensitivityRange?.highWeightCt ?: 0.0,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                sc.targetSpec?.searchSpaceDisclosed?.let {
                                    Text("Search range: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                Text(sc.reasonIfCannotDetermine.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 5. Weight & Yield Details
        item {
            CollapsibleRecutSection(
                title = "5. Weight & Yield Analysis",
                badge = activeScenario.classification.label,
                expanded = expWeightYield,
                onToggle = { expWeightYield = !expWeightYield },
            ) {
                if (activeScenario.classification == RecutResultClass.MODELED_ESTIMATE) {
                    Text("Selected: ${activeScenario.displayName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        String.format(
                            Locale.US,
                            "Original Measured Weight: %.3f ct\nOriginal-Weight-Calibrated Modeled Weight: %.3f ct (%.2f%% retention, %.3f ct loss)\nDensity-Based 57-Facet Modeled Weight (un-clamped): %.3f ct\nMax Modeled Diameter: %.2f mm · Modeled Depth: %.2f mm · Shift Δz*: %+.2f mm",
                            activeScenario.originalMeasuredWeightCt ?: 0.0,
                            activeScenario.calibratedModeledWeightCt ?: 0.0,
                            activeScenario.retentionPct ?: 0.0,
                            activeScenario.estimatedMaterialLossCt ?: 0.0,
                            activeScenario.rawDensityBasedWeightCt ?: 0.0,
                            activeScenario.maxModeledDiameterMm ?: 0.0,
                            activeScenario.modeledFinishedDepthMm ?: 0.0,
                            activeScenario.optimalDeltaZMm ?: 0.0,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    activeScenario.densityExceedsMeasuredWarning?.let { w ->
                        Text(w, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                    }
                    activeScenario.sensitivityRange?.let { sr ->
                        HorizontalDivider()
                        Text(
                            "${sr.label}: ${String.format(Locale.US, "%.3f – %.3f ct", sr.lowWeightCt, sr.highWeightCt)} (${sr.evaluatedValidPerturbations} independent valid variations)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("Included: ${sr.includedSources.joinToString("; ")}", style = MaterialTheme.typography.labelSmall)
                        Text("Excluded: ${sr.excludedSources.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(sr.notice, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Text(
                        activeScenario.reasonIfCannotDetermine ?: "Enter measurements to evaluate weight and yield.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 6. Commercial Thresholds
        item {
            CollapsibleRecutSection(
                title = "6. Commercial Weight Thresholds",
                badge = thresholdAnalysis.arithmeticClass.label,
                expanded = expThresholds,
                onToggle = { expThresholds = !expThresholds },
            ) {
                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    RecutEngineConstants.STANDARD_COMMERCIAL_THRESHOLDS_CT.forEach { t ->
                        val tStr = String.format(Locale.US, "%.2f", t)
                        FilterChip(
                            selected = thresholdText.trim().toDoubleOrNull()?.let { kotlin.math.abs(it - t) < 1e-4 } == true,
                            onClick = { thresholdText = tStr },
                            label = { NoWrapLabel("$tStr ct") },
                        )
                    }
                }
                RecutDecimalField("Custom Threshold (ct)", thresholdText, { thresholdText = it }, Modifier.fillMaxWidth())
                Text(
                    thresholdAnalysis.summary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (thresholdAnalysis.thresholdExceedsOriginalWeight || thresholdAnalysis.modeledCrossesBelow == true) {
                        MaterialTheme.colorScheme.error
                    } else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Note: Commercial diamond weight thresholds are distinct from Rapaport List 5 / List 10 reference table conventions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 7. Financial Analysis (Synchronized with Selected Scenario + Diamond Price Calculator Integration!)
        item {
            CollapsibleRecutSection(
                title = "7. Financial Recut Analysis",
                badge = activeFinancial.classification.label,
                expanded = expFinancial,
                onToggle = { expFinancial = !expFinancial },
            ) {
                Text(
                    "Linked to currently selected scenario: ${activeScenario.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    FilterChip(
                        selected = useBenchmarkLookup,
                        onClick = { useBenchmarkLookup = !useBenchmarkLookup },
                        label = { NoWrapLabel(if (useBenchmarkLookup) "Diamond Price Calc Active (${activePriceEntries.size})" else "Use Diamond Price Calculator List") },
                    )
                    OutlinedButton(onClick = onOpenDiamondPriceCalc) { NoWrapLabel("Open Price Calculator") }
                }
                if (useBenchmarkLookup) {
                    Text(
                        "Color & Clarity below are for financial simulation ONLY — MineralAtlas NEVER predicts that recutting will improve color or clarity.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(origColor, { origColor = it.uppercase(Locale.US).take(2) }, label = { Text("Orig Color") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(origClarity, { origClarity = it.uppercase(Locale.US).take(4) }, label = { Text("Orig Clarity") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(finColor, { finColor = it.uppercase(Locale.US).take(2) }, label = { Text("Sim Fin Color") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(finClarity, { finClarity = it.uppercase(Locale.US).take(4) }, label = { Text("Sim Fin Clarity") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField(if (useBenchmarkLookup) "Orig Fallback $/ct" else "Original Market $/ct", origPriceText, { origPriceText = it }, Modifier.weight(1f))
                    RecutDecimalField("Orig Adj % (e.g. -25)", origAdjText, { origAdjText = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField(if (useBenchmarkLookup) "Finished Fallback $/ct" else "Expected Finished $/ct", finPriceText, { finPriceText = it }, Modifier.weight(1f))
                    RecutDecimalField("Finished Adj % (e.g. -20)", finAdjText, { finAdjText = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Acquisition Cost $ (Optional)", acqCostText, { acqCostText = it }, Modifier.weight(1f))
                    RecutDecimalField("Manual Finished Wt Override (ct)", manualFinWtText, { manualFinWtText = it }, Modifier.weight(1f))
                }
                if (manualFinWtText.isNotBlank()) {
                    Text(
                        "MANUAL OVERRIDE ACTIVE: Financial calculations are using your manual finished weight ($manualFinWtText ct) instead of the modeled scenario weight.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Recutting $", cutCostText, { cutCostText = it }, Modifier.weight(1f))
                    RecutDecimalField("Lab Fee $", labCostText, { labCostText = it }, Modifier.weight(1f))
                    RecutDecimalField("Shipping $", shipCostText, { shipCostText = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecutDecimalField("Insurance $", insCostText, { insCostText = it }, Modifier.weight(1f))
                    RecutDecimalField("Other $", otherCostText, { otherCostText = it }, Modifier.weight(1f))
                }

                if (activeFinancial.classification == RecutResultClass.CALCULATED) {
                    HorizontalDivider()
                    Text("Source: ${activeFinancial.pricingSourceNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Original Market Value: $${activeFinancial.originalMarketValueUsd}\n" +
                            "Expected Finished Value: $${activeFinancial.expectedFinishedMarketValueUsd}\n" +
                            "Total Expenses: $${activeFinancial.totalExpensesUsd}\n" +
                            "Net Market Value Improvement: $${activeFinancial.netMarketImprovementUsd} (ROI: ${activeFinancial.roiVsOriginalMarketPct ?: "—"}%)\n" +
                            "Break-Even Finished $/ct: $${activeFinancial.breakEvenFinishedPricePerCtUsd} · Break-Even Weight: ${activeFinancial.breakEvenFinishedWeightCt} ct",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    activeFinancial.tradingProfitVsAcquisitionUsd?.let { tp ->
                        Text(
                            "Trading Profit/Loss vs Acquisition Cost: $$tp (ROI: ${activeFinancial.roiVsAcquisitionPct ?: "—"}%)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (activeFinancial.netImprovementLowSensitivityUsd != null && activeFinancial.netImprovementHighSensitivityUsd != null) {
                        Text(
                            "Sensitivity Net Improvement Range: $${activeFinancial.netImprovementLowSensitivityUsd} to $${activeFinancial.netImprovementHighSensitivityUsd}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    // Compare financial results across all valid modeled scenarios
                    val validCompare = allScenarios.filter { it.classification == RecutResultClass.MODELED_ESTIMATE }
                    if (validCompare.size > 1 && manualFinWtText.isBlank()) {
                        HorizontalDivider()
                        Text("Scenario Financial Comparison", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        validCompare.forEach { sc ->
                            val f = computeFinancialFor(sc, allowManualOverride = false)
                            if (f.classification == RecutResultClass.CALCULATED) {
                                Text(
                                    "• ${sc.kind.label}: Net $${f.netMarketImprovementUsd} (Wt ${String.format(Locale.US, "%.3f", sc.calibratedModeledWeightCt ?: 0.0)} ct)",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                } else {
                    activeFinancial.errors.forEach { e ->
                        Text("• $e", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // 8. Qualitative Examination Notes & Inclusion Plot Linking
        item {
            CollapsibleRecutSection(
                title = "8. Examination Notes (Qualitative Only)",
                badge = "ADVISORY",
                expanded = expExam,
                onToggle = { expExam = !expExam },
            ) {
                Text(
                    "Qualitative observations only — never generates numerical breakage probabilities or 2D-to-3D inclusion-removal predictions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    RecutExamObservation.entries.forEach { obs ->
                        val checked = obs.key in selectedObs
                        FilterChip(
                            selected = checked,
                            onClick = { selectedObs = if (checked) selectedObs - obs.key else selectedObs + obs.key },
                            label = { Text(obs.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                if (savedPlots.isNotEmpty()) {
                    Text("Link Existing Inclusion Plot (Documentation Only — Not Used for Cutting Math)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                        FilterChip(selected = linkedPlotId == null, onClick = { linkedPlotId = null }, label = { NoWrapLabel("None") })
                        savedPlots.take(6).forEach { pl ->
                            FilterChip(
                                selected = linkedPlotId == pl.id,
                                onClick = { linkedPlotId = pl.id },
                                label = { Text(pl.metadata.stoneTitle.ifBlank { pl.id }.take(24), style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
                ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    OutlinedButton(onClick = onOpenInclusionPlotter) { NoWrapLabel("Open Inclusion Plotter") }
                    OutlinedButton(onClick = onOpenWorkbench) { NoWrapLabel("Open Examination Workbench") }
                    activeScenario?.let { sc ->
                        val likely = sc.calibratedModeledWeightCt ?: sc.sensitivityRange?.centralWeightCt ?: 0.0
                        if (likely > 0.0) {
                            TransferToSharedRecordButton(buttonLabel = "Save Recut to Record") { itemId, compId ->
                                CalculationTransferAdapter.diamondRecutEvent(
                                    itemId = itemId,
                                    componentId = compId,
                                    originalCt = sc.originalMeasuredWeightCt ?: 0.0,
                                    minCt = sc.sensitivityRange?.lowWeightCt ?: likely,
                                    likelyCt = likely,
                                    maxCt = sc.sensitivityRange?.highWeightCt ?: likely,
                                    retentionPct = sc.retentionPct ?: 0.0,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = examNotes,
                    onValueChange = { examNotes = it },
                    label = { Text("Cutter consultation / examination notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 9. Save & Export
        item {
            CollapsibleRecutSection(
                title = "9. Save & Export (${savedEvals.size} Saved)",
                badge = "OFFLINE",
                expanded = expSaveExport,
                onToggle = { expSaveExport = !expSaveExport },
            ) {
                val activeObsList = RecutExamObservation.entries.filter { it.key in selectedObs }
                ResponsiveActionRow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                    Button(onClick = {
                        val ev = SavedRecutEvaluation(
                            id = currentEvalId,
                            savedEpochMs = System.currentTimeMillis(),
                            stoneLabel = stoneLabel.ifBlank { "Round Brilliant (${weightText.ifBlank { "—" }} ct)" },
                            inputMode = inputMode,
                            weightText = weightText,
                            dMinText = dMinText,
                            dMaxText = dMaxText,
                            depthText = depthText,
                            tableText = tableText,
                            crownAngleText = crownAngleText,
                            pavilionAngleText = pavilionAngleText,
                            girdleText = girdleText,
                            culetText = culetText,
                            selectedScenarioKind = selectedScenarioKind,
                            targetTableText = targetTableText,
                            targetCrownAngleText = targetCaText,
                            targetPavilionAngleText = targetPaText,
                            targetGirdleText = targetGirdleText,
                            targetCuletText = targetCuletText,
                            thresholdText = thresholdText,
                            origColor = origColor,
                            origClarity = origClarity,
                            finColor = finColor,
                            finClarity = finClarity,
                            origPriceText = origPriceText,
                            origAdjText = origAdjText,
                            finPriceText = finPriceText,
                            finAdjText = finAdjText,
                            acqCostText = acqCostText,
                            cutCostText = cutCostText,
                            labCostText = labCostText,
                            shipCostText = shipCostText,
                            insCostText = insCostText,
                            otherCostText = otherCostText,
                            manualFinWeightOverrideText = manualFinWtText,
                            observations = selectedObs.toList(),
                            linkedPlotId = linkedPlotId,
                            notes = examNotes,
                        )
                        savedEvals = DiamondRecutStore.save(context, ev)
                        statusMsg = "Saved evaluation '${ev.stoneLabel}'."
                    }) { NoWrapLabel("Save Evaluation") }

                    FilledTonalButton(onClick = {
                        scope.launch {
                            val pdf = withContext(Dispatchers.IO) {
                                DiamondRecutExporter.exportPdf(
                                    context, stoneLabel, inputMode, geomAnalysis, activeScenario,
                                    thresholdAnalysis, activeFinancial, activeObsList, examNotes,
                                )
                            }
                            lastPdfFile = pdf
                            statusMsg = "Exported PDF (${pdf.name}). Tap Share PDF above."
                        }
                    }) { NoWrapLabel("Export PDF") }

                    OutlinedButton(onClick = {
                        val txt = DiamondRecutExporter.formatTextReport(
                            stoneLabel, inputMode, geomAnalysis, activeScenario,
                            thresholdAnalysis, activeFinancial, activeObsList, examNotes,
                        )
                        context.getSystemService(ClipboardManager::class.java)
                            ?.setPrimaryClip(ClipData.newPlainText("Diamond Recut Report", txt))
                        statusMsg = "Copied structured recut report to clipboard."
                    }) { NoWrapLabel("Copy Text") }
                }

                if (savedEvals.isNotEmpty()) {
                    HorizontalDivider()
                    savedEvals.forEach { ev ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ev.stoneLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${ev.inputMode.label} · ${ev.weightText.ifBlank { "—" }} ct", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                currentEvalId = ev.id
                                stoneLabel = ev.stoneLabel
                                inputMode = ev.inputMode
                                weightText = ev.weightText
                                dMinText = ev.dMinText
                                dMaxText = ev.dMaxText
                                depthText = ev.depthText
                                tableText = ev.tableText
                                crownAngleText = ev.crownAngleText
                                pavilionAngleText = ev.pavilionAngleText
                                girdleText = ev.girdleText
                                culetText = ev.culetText
                                selectedScenarioKind = ev.selectedScenarioKind
                                targetTableText = ev.targetTableText
                                targetCaText = ev.targetCrownAngleText
                                targetPaText = ev.targetPavilionAngleText
                                targetGirdleText = ev.targetGirdleText
                                targetCuletText = ev.targetCuletText
                                thresholdText = ev.thresholdText
                                origColor = ev.origColor
                                origClarity = ev.origClarity
                                finColor = ev.finColor
                                finClarity = ev.finClarity
                                origPriceText = ev.origPriceText
                                origAdjText = ev.origAdjText
                                finPriceText = ev.finPriceText
                                finAdjText = ev.finAdjText
                                acqCostText = ev.acqCostText
                                cutCostText = ev.cutCostText
                                labCostText = ev.labCostText
                                shipCostText = ev.shipCostText
                                insCostText = ev.insCostText
                                otherCostText = ev.otherCostText
                                manualFinWtText = ev.manualFinWeightOverrideText
                                selectedObs = ev.observations.toSet()
                                linkedPlotId = ev.linkedPlotId
                                examNotes = ev.notes
                                statusMsg = "Loaded '${ev.stoneLabel}'."
                            }) { Text("Open") }
                            TextButton(onClick = { savedEvals = DiamondRecutStore.delete(context, ev.id) }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // Optional Help & Examples Dialog (benchmarks live ONLY here — never auto-loaded on launch!)
    if (showHelpExamples) {
        AlertDialog(
            onDismissRequest = { showHelpExamples = false },
            title = { Text("Help, Methodology & Optional Examples") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            "Result Classifications:\n• CALCULATED: Direct trigonometric or accounting identity.\n• MODELED ESTIMATE: Derived from idealized centered meridional containment (Round Brilliant only).\n• CANNOT DETERMINE: Required measurements missing, invalid, or contradictory.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(RecutEngineConstants.EMPIRICAL_LIMITATION_NOTICE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        HorizontalDivider()
                        Text("Load Optional Benchmark Example:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    items(DiamondRecutEngine.OPTIONAL_EXAMPLES) { (title, ex) ->
                        OutlinedButton(
                            onClick = {
                                inputMode = RecutInputMode.ADVANCED
                                stoneLabel = ex.stoneLabel
                                weightText = String.format(Locale.US, "%.2f", ex.weightCt ?: 1.0)
                                dMinText = String.format(Locale.US, "%.2f", ex.dMinMm ?: 6.3)
                                dMaxText = String.format(Locale.US, "%.2f", ex.dMaxMm ?: 6.3)
                                depthText = String.format(Locale.US, "%.2f", ex.depthMm ?: 4.0)
                                tableText = String.format(Locale.US, "%.1f", ex.tablePct ?: 57.0)
                                crownAngleText = String.format(Locale.US, "%.1f", ex.crownAngleDeg ?: 34.5)
                                pavilionAngleText = String.format(Locale.US, "%.1f", ex.pavilionAngleDeg ?: 40.8)
                                girdleText = String.format(Locale.US, "%.1f", ex.girdlePct ?: 3.0)
                                culetText = String.format(Locale.US, "%.1f", ex.culetPct ?: 0.0)
                                showHelpExamples = false
                                statusMsg = "Loaded optional example: $title"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(title, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showHelpExamples = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun CollapsibleRecutSection(
    title: String,
    badge: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                    Text(badge, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
                Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.labelMedium)
            }
            if (expanded) {
                HorizontalDivider()
                content()
            }
        }
    }
}

@Composable
private fun RecutDecimalField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun RecutMeridionalCanvas(
    scenario: RecutScenarioEvaluation,
    previewFullDMin: Boolean,
    zoom: Float,
) {
    val orig = scenario.originalProfile
    val tgt = if (previewFullDMin) scenario.fullDiameterPreviewProfile else scenario.inscribedTargetProfile
    val containmentFailed = previewFullDMin && scenario.fullDiameterContainment?.fitsInsideIdealizedModel == false

    Surface(
        modifier = Modifier.fillMaxWidth().height(230.dp),
        color = Color(0xFFFAFBFD),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (orig == null || tgt == null) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    "CANNOT DETERMINE — Enter valid Advanced Mode measurements to render idealized 2D meridional geometry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569),
                )
            }
        } else {
            Canvas(
                modifier = Modifier.fillMaxSize().padding(10.dp).semantics {
                    contentDescription = "Idealized 2D meridional overlay comparing original and target Round Brilliant profiles."
                }
            ) {
                val maxR = max(orig.rGirdle, tgt.rGirdle) * 1.18
                val maxZ = max(orig.zTable, tgt.zTable) + 0.45
                val minZ = min(orig.zCulet, tgt.zCulet) - 0.45
                val sc = min((size.width - 40f) / (2.0 * maxR), (size.height - 24f) / (maxZ - minZ)).toFloat()
                val cx = size.width / 2f
                val cy = 12f + (maxZ * sc).toFloat()

                fun sx(r: Double) = cx + (r * sc).toFloat()
                fun sy(z: Double) = cy - (z * sc).toFloat()
                fun profilePath(p: RecutGeometryProfile) = Path().apply {
                    moveTo(sx(-p.rTable), sy(p.zTable))
                    lineTo(sx(p.rTable), sy(p.zTable))
                    lineTo(sx(p.rGirdle), sy(p.zGirdleTop))
                    lineTo(sx(p.rGirdle), sy(p.zGirdleBot))
                    lineTo(sx(p.rCulet), sy(p.zCulet))
                    lineTo(sx(-p.rCulet), sy(p.zCulet))
                    lineTo(sx(-p.rGirdle), sy(p.zGirdleBot))
                    lineTo(sx(-p.rGirdle), sy(p.zGirdleTop))
                    close()
                }

                withTransform({ scale(zoom, zoom, Offset(cx, size.height / 2f)) }) {
                    // Optical axis & girdle reference
                    drawLine(Color(0x3364748B), Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1f)
                    drawLine(Color(0x3364748B), Offset(0f, sy(0.0)), Offset(size.width, sy(0.0)), strokeWidth = 1f)

                    val origPath = profilePath(orig)
                    val tgtPath = profilePath(tgt)

                    drawPath(origPath, Color(0x28B91C1C))
                    drawPath(tgtPath, if (containmentFailed) Color(0x33DC2626) else Color(0x330F766E))

                    drawPath(
                        origPath,
                        Color(0xFFB45309),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
                        ),
                    )
                    drawPath(
                        tgtPath,
                        if (containmentFailed) Color(0xFFB91C1C) else Color(0xFF0F766E),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}
