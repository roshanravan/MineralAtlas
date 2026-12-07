package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private enum class ColoredStoneClarityTab(val label: String) {
    ClarityTypes("Clarity Types"),
    CuttingQuality("Cutting Quality"),
    InclusionPlotter("Inclusion Plotter"),
}

private fun clarityRefs(dataset: ColoredStoneClarityDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original publication by Farshid Roshanravan" else "Verified gemological clarity & cutting standard",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColoredStoneClarityScreen(
    initialQuery: String = "",
    onOpenCriticalAngle: () -> Unit = {},
    onOpenWeightEstimator: () -> Unit = {},
    onOpenEncyclopedia: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { ColoredStoneClarityStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(ColoredStoneClarityTab.ClarityTypes) }
    var gemQuery by rememberSaveable { mutableStateOf("") }

    // Cutting quality state
    var windowingPct by rememberSaveable { mutableStateOf(12) }
    var extinctionPct by rememberSaveable { mutableStateOf(18) }
    var bulgeLevel by rememberSaveable { mutableStateOf("Slight") }
    var symmetryLevel by rememberSaveable { mutableStateOf("Good") }
    var polishLevel by rememberSaveable { mutableStateOf("Good") }
    var cutStyle by rememberSaveable { mutableStateOf("Fine Commercial") }

    // Inclusion plotter state (100% clean-room offline diagram)
    var currentPlotId by rememberSaveable { mutableStateOf("plot_${System.currentTimeMillis()}") }
    var stoneTitle by rememberSaveable { mutableStateOf("") }
    var species by rememberSaveable { mutableStateOf("Emerald") }
    var weightCt by rememberSaveable { mutableStateOf("") }
    var clarityType by rememberSaveable { mutableStateOf("Type III") }
    var clarityGrade by rememberSaveable { mutableStateOf("SI") }
    var outlineId by rememberSaveable { mutableStateOf("oval") }
    var activeView by rememberSaveable { mutableStateOf("Crown") }
    var activeSymbolId by rememberSaveable { mutableStateOf("sym_feather") }
    var symbolScale by rememberSaveable { mutableStateOf(1.0f) }
    var markNote by rememberSaveable { mutableStateOf("") }
    var benchNotes by rememberSaveable { mutableStateOf("") }
    var marks by remember { mutableStateOf<List<PlottedMark>>(emptyList()) }
    var savedPlots by remember { mutableStateOf(ColoredStoneClarityStore.loadSavedPlots(context)) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:cutting", ignoreCase = true) ||
                listOf("windowing", "extinction", "bulge", "cutting quality", "native cut", "brilliance").any { q.contains(it, true) } -> {
                activeTab = ColoredStoneClarityTab.CuttingQuality
            }
            q.startsWith("subtool:plotter", ignoreCase = true) ||
                listOf("plot", "plotter", "inclusion map", "crown pavilion", "feather", "fingerprint", "silk").any { q.contains(it, true) } -> {
                activeTab = ColoredStoneClarityTab.InclusionPlotter
            }
            else -> {
                activeTab = ColoredStoneClarityTab.ClarityTypes
                if (!q.startsWith("subtool:", ignoreCase = true)) {
                    gemQuery = q
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            ColoredStoneClarityTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            ColoredStoneClarityTab.ClarityTypes -> ClarityTypesTabContent(
                dataset = dataset,
                query = gemQuery,
                onQueryChange = { gemQuery = it },
                onOpenEncyclopedia = onOpenEncyclopedia,
            )

            ColoredStoneClarityTab.CuttingQuality -> CuttingQualityTabContent(
                windowingPct = windowingPct,
                onWindowingChange = { windowingPct = it },
                extinctionPct = extinctionPct,
                onExtinctionChange = { extinctionPct = it },
                bulgeLevel = bulgeLevel,
                onBulgeChange = { bulgeLevel = it },
                symmetryLevel = symmetryLevel,
                onSymmetryChange = { symmetryLevel = it },
                polishLevel = polishLevel,
                onPolishChange = { polishLevel = it },
                cutStyle = cutStyle,
                onCutStyleChange = { cutStyle = it },
                onOpenCriticalAngle = onOpenCriticalAngle,
                onOpenWeightEstimator = onOpenWeightEstimator,
            )

            ColoredStoneClarityTab.InclusionPlotter -> InclusionPlotterTabContent(
                dataset = dataset,
                stoneTitle = stoneTitle,
                onStoneTitleChange = { stoneTitle = it },
                species = species,
                onSpeciesChange = { species = it },
                weightCt = weightCt,
                onWeightCtChange = { weightCt = it },
                clarityType = clarityType,
                onClarityTypeChange = { clarityType = it },
                clarityGrade = clarityGrade,
                onClarityGradeChange = { clarityGrade = it },
                outlineId = outlineId,
                onOutlineChange = { outlineId = it },
                activeView = activeView,
                onActiveViewChange = { activeView = it },
                activeSymbolId = activeSymbolId,
                onActiveSymbolChange = { activeSymbolId = it },
                symbolScale = symbolScale,
                onSymbolScaleChange = { symbolScale = it },
                markNote = markNote,
                onMarkNoteChange = { markNote = it },
                benchNotes = benchNotes,
                onBenchNotesChange = { benchNotes = it },
                marks = marks,
                onAddMark = { nx, ny ->
                    if (marks.size < 120) {
                        marks = marks + PlottedMark(
                            id = "m_${System.currentTimeMillis()}_${marks.size}",
                            symbolId = activeSymbolId,
                            view = activeView,
                            normX = nx.coerceIn(0.05f, 0.95f),
                            normY = ny.coerceIn(0.05f, 0.95f),
                            scale = symbolScale,
                            note = markNote.trim(),
                        )
                        statusBanner = null
                    }
                },
                onUndo = {
                    val idx = marks.indexOfLast { it.view == activeView }
                    if (idx >= 0) {
                        marks = marks.filterIndexed { i, _ -> i != idx }
                    }
                },
                onClearView = {
                    marks = marks.filterNot { it.view == activeView }
                },
                onClearAll = {
                    marks = emptyList()
                    currentPlotId = "plot_${System.currentTimeMillis()}"
                    statusBanner = "Started blank inclusion plot."
                },
                onSavePlot = {
                    val plot = SavedInclusionPlot(
                        id = currentPlotId,
                        stoneTitle = stoneTitle.ifBlank { "${species.ifBlank { "Stone" }} Plot" },
                        species = species,
                        weightCt = weightCt,
                        clarityType = clarityType,
                        clarityGrade = clarityGrade,
                        outlineId = outlineId,
                        marks = marks,
                        notes = benchNotes,
                    )
                    savedPlots = ColoredStoneClarityStore.savePlot(context, plot)
                    statusBanner = "Saved offline plot '${plot.stoneTitle}' (${marks.size} marks)."
                },
                savedPlots = savedPlots,
                onLoadPlot = { p ->
                    currentPlotId = p.id
                    stoneTitle = p.stoneTitle
                    species = p.species
                    weightCt = p.weightCt
                    clarityType = p.clarityType
                    clarityGrade = p.clarityGrade
                    outlineId = p.outlineId
                    marks = p.marks
                    benchNotes = p.notes
                    statusBanner = "Loaded '${p.stoneTitle}' (${p.marks.size} marks)."
                },
                onDeletePlot = { id ->
                    savedPlots = ColoredStoneClarityStore.deletePlot(context, id)
                    statusBanner = "Deleted saved plot."
                },
                statusBanner = statusBanner,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClarityTypesTabContent(
    dataset: ColoredStoneClarityDataset,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
) {
    val matches = remember(dataset, query) {
        if (query.isBlank()) emptyList() else ColoredStoneClarityEngine.findClarityTypeForGem(dataset, query)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Colored Gemstone Clarity Types (Type I / II / III)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Unlike diamonds, colored stones are evaluated relative to their natural growth environment. Search ${dataset.clarityTypes.sumOf { it.gemstones.size }} mapped gemstones to confirm expected eye-clean standards.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    ContextualSourceInfoIcon(clarityRefs(dataset))
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Look up gemstone clarity type (e.g., Emerald, Ruby, Aquamarine)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (query.isNotBlank()) {
            item {
                if (matches.isEmpty()) {
                    Text("No mapped gemstone matches '$query'. Review Type I, II, and III definitions below.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Matched Gemstones (${matches.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            matches.forEach { (gem, ct) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(gem, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${ct.type} · ${ct.headline}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    TextButton(onClick = { onOpenEncyclopedia(gem) }) { Text("Encyclopedia") }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(dataset.clarityTypes, key = { it.type }) { ct ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${ct.type} — ${ct.headline}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(ct.description, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("• VVS: ${ct.vvsExpectation}", style = MaterialTheme.typography.bodySmall)
                    Text("• VS: ${ct.vsExpectation}", style = MaterialTheme.typography.bodySmall)
                    Text("• SI: ${ct.siExpectation}", style = MaterialTheme.typography.bodySmall)
                    Text("• I: ${ct.iExpectation}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(2.dp))
                    Text("Mapped Gemstones (${ct.gemstones.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ct.gemstones.forEach { gem ->
                            AssistChip(
                                onClick = { onOpenEncyclopedia(gem) },
                                label = { Text(gem, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Scientific Sources & Clean-Room Notice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    dataset.sources.forEach { s ->
                        Text("• ${s.title} — ${s.author} (${s.year})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CuttingQualityTabContent(
    windowingPct: Int,
    onWindowingChange: (Int) -> Unit,
    extinctionPct: Int,
    onExtinctionChange: (Int) -> Unit,
    bulgeLevel: String,
    onBulgeChange: (String) -> Unit,
    symmetryLevel: String,
    onSymmetryChange: (String) -> Unit,
    polishLevel: String,
    onPolishChange: (String) -> Unit,
    cutStyle: String,
    onCutStyleChange: (String) -> Unit,
    onOpenCriticalAngle: () -> Unit,
    onOpenWeightEstimator: () -> Unit,
) {
    val assessment = remember(windowingPct, extinctionPct, bulgeLevel, symmetryLevel, polishLevel, cutStyle) {
        ColoredStoneClarityEngine.evaluateCuttingQuality(
            CuttingQualityInput(
                windowingPct = windowingPct,
                extinctionPct = extinctionPct,
                bulgeLevel = bulgeLevel,
                symmetryLevel = symmetryLevel,
                polishLevel = polishLevel,
                cutStyle = cutStyle,
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Face-Up Optical Return Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Illustrative simulation of active brilliance (${assessment.brillianceEstimatePct}%), central see-through windowing ($windowingPct%), and dark extinction ($extinctionPct%).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val jewelBright = Color(0xFF1A6FA8)
                    val extinctionDark = Color(0xFF10141A)
                    val windowPale = Color(0xFFD8E6F2)
                    val strokeColor = MaterialTheme.colorScheme.outline
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .semantics {
                                contentDescription = "Colored stone face-up optical return diagram showing ${assessment.brillianceEstimatePct} percent brilliance, $windowingPct percent windowing, and $extinctionPct percent extinction."
                            }
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rx = min(size.width * 0.34f, size.height * 0.44f)
                        val ry = rx * 0.78f
                        val ovalTopLeft = Offset(cx - rx, cy - ry)
                        val ovalSize = Size(rx * 2f, ry * 2f)

                        // Base bright brilliance fill
                        drawOval(color = jewelBright, topLeft = ovalTopLeft, size = ovalSize)

                        // Extinction dark sectors around crown/pavilion bow-tie / perimeter
                        if (extinctionPct > 0) {
                            val sweep = (extinctionPct / 100f) * 360f
                            val halfSweep = sweep / 2f
                            drawArc(
                                color = extinctionDark.copy(alpha = 0.88f),
                                startAngle = -halfSweep / 2f,
                                sweepAngle = halfSweep,
                                useCenter = true,
                                topLeft = ovalTopLeft,
                                size = ovalSize,
                            )
                            drawArc(
                                color = extinctionDark.copy(alpha = 0.88f),
                                startAngle = 180f - halfSweep / 2f,
                                sweepAngle = halfSweep,
                                useCenter = true,
                                topLeft = ovalTopLeft,
                                size = ovalSize,
                            )
                        }

                        // Central window zone (proportional to sqrt(area fraction))
                        if (windowingPct > 0) {
                            val scale = sqrt(windowingPct / 100f).coerceIn(0.12f, 0.88f)
                            val wrx = rx * scale
                            val wry = ry * scale
                            drawOval(
                                color = windowPale.copy(alpha = 0.86f),
                                topLeft = Offset(cx - wrx, cy - wry),
                                size = Size(wrx * 2f, wry * 2f),
                            )
                            drawOval(
                                color = strokeColor.copy(alpha = 0.55f),
                                topLeft = Offset(cx - wrx, cy - wry),
                                size = Size(wrx * 2f, wry * 2f),
                                style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                            )
                        }

                        // Facet reference outline & table contour
                        drawOval(color = strokeColor, topLeft = ovalTopLeft, size = ovalSize, style = Stroke(2.dp.toPx()))
                        drawOval(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(cx - rx * 0.55f, cy - ry * 0.55f),
                            size = Size(rx * 1.1f, ry * 1.1f),
                            style = Stroke(1.dp.toPx()),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("■ Return ~${assessment.brillianceEstimatePct}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1A6FA8))
                        Text("■ Window $windowingPct%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("■ Extinction $extinctionPct%", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Observed Optical & Profile Parameters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Face-up Windowing: $windowingPct%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = windowingPct.toFloat(),
                        onValueChange = { onWindowingChange(it.toInt()) },
                        valueRange = 0f..80f,
                    )
                    Text("Face-up Extinction: $extinctionPct%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = extinctionPct.toFloat(),
                        onValueChange = { onExtinctionChange(it.toInt()) },
                        valueRange = 0f..80f,
                    )

                    Text("Pavilion Bulge", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("None", "Slight", "Moderate", "Heavy").forEach { lvl ->
                            FilterChip(selected = bulgeLevel == lvl, onClick = { onBulgeChange(lvl) }, label = { Text(lvl) })
                        }
                    }

                    Text("Outline & Profile Symmetry", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Excellent", "Good", "Fair", "Poor").forEach { lvl ->
                            FilterChip(selected = symmetryLevel == lvl, onClick = { onSymmetryChange(lvl) }, label = { Text(lvl) })
                        }
                    }

                    Text("Facet Polish", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Excellent", "Good", "Fair", "Poor").forEach { lvl ->
                            FilterChip(selected = polishLevel == lvl, onClick = { onPolishChange(lvl) }, label = { Text(lvl) })
                        }
                    }

                    Text("Cutting Style", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Precision / Custom", "Fine Commercial", "Native / Weight-Retention").forEach { style ->
                            FilterChip(selected = cutStyle == style, onClick = { onCutStyleChange(style) }, label = { Text(style) })
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Qualitative Cutting Assessment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(assessment.qualitativeSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    assessment.findings.forEach { f ->
                        Text("• $f", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("Bench Recommendations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    assessment.benchRecommendations.forEach { r ->
                        Text("→ $r", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenCriticalAngle) { Text("Critical Angle Calc") }
                        OutlinedButton(onClick = onOpenWeightEstimator) { Text("Weight Estimator") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InclusionPlotterTabContent(
    dataset: ColoredStoneClarityDataset,
    stoneTitle: String,
    onStoneTitleChange: (String) -> Unit,
    species: String,
    onSpeciesChange: (String) -> Unit,
    weightCt: String,
    onWeightCtChange: (String) -> Unit,
    clarityType: String,
    onClarityTypeChange: (String) -> Unit,
    clarityGrade: String,
    onClarityGradeChange: (String) -> Unit,
    outlineId: String,
    onOutlineChange: (String) -> Unit,
    activeView: String,
    onActiveViewChange: (String) -> Unit,
    activeSymbolId: String,
    onActiveSymbolChange: (String) -> Unit,
    symbolScale: Float,
    onSymbolScaleChange: (Float) -> Unit,
    markNote: String,
    onMarkNoteChange: (String) -> Unit,
    benchNotes: String,
    onBenchNotesChange: (String) -> Unit,
    marks: List<PlottedMark>,
    onAddMark: (Float, Float) -> Unit,
    onUndo: () -> Unit,
    onClearView: () -> Unit,
    onClearAll: () -> Unit,
    onSavePlot: () -> Unit,
    savedPlots: List<SavedInclusionPlot>,
    onLoadPlot: (SavedInclusionPlot) -> Unit,
    onDeletePlot: (String) -> Unit,
    statusBanner: String?,
) {
    val activeSymbol = dataset.symbolsById[activeSymbolId] ?: dataset.plottingSymbols.firstOrNull()
    val viewMarks = remember(marks, activeView) { marks.filter { it.view == activeView } }
    val crownCount = remember(marks) { marks.count { it.view == "Crown" } }
    val pavCount = remember(marks) { marks.count { it.view == "Pavilion" } }

    val summaryText = remember(dataset, stoneTitle, species, weightCt, clarityType, clarityGrade, outlineId, marks, benchNotes) {
        ColoredStoneClarityEngine.formatPlotSummary(
            dataset,
            SavedInclusionPlot(
                id = "preview",
                stoneTitle = stoneTitle,
                species = species,
                weightCt = weightCt,
                clarityType = clarityType,
                clarityGrade = clarityGrade,
                outlineId = outlineId,
                marks = marks,
                notes = benchNotes,
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Clean-Room Interactive Inclusion Plotter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Select an outline, Crown or Pavilion view, and a standard color-coded symbol (Red = internal, Green = surface/external, Red+Green = surface-reaching), then tap on the diagram to plot.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (statusBanner != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Text(statusBanner, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Outline & Crown/Pavilion Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Outline Template", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dataset.outlineTemplates.forEach { tpl ->
                        FilterChip(
                            selected = outlineId == tpl.id,
                            onClick = { onOutlineChange(tpl.id) },
                            label = { Text(tpl.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeView == "Crown",
                        onClick = { onActiveViewChange("Crown") },
                        label = { Text("Crown ($crownCount)") },
                    )
                    FilterChip(
                        selected = activeView == "Pavilion",
                        onClick = { onActiveViewChange("Pavilion") },
                        label = { Text("Pavilion ($pavCount)") },
                    )
                }
            }
        }

        // Interactive Canvas Diagram
        item {
            val outlineColor = MaterialTheme.colorScheme.onSurface
            val facetColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.large)
                    .padding(6.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .pointerInput(activeView, activeSymbolId, symbolScale, markNote) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                val ny = (offset.y / size.height.toFloat()).coerceIn(0.05f, 0.95f)
                                onAddMark(nx, ny)
                            }
                        }
                        .semantics {
                            contentDescription = "Interactive $activeView inclusion diagram for $outlineId outline with ${viewMarks.size} plotted symbols."
                        }
                ) {
                    drawStoneOutline(outlineId = outlineId, view = activeView, outlineColor = outlineColor, facetColor = facetColor)
                    viewMarks.forEach { mark ->
                        val sym = dataset.symbolsById[mark.symbolId]
                        drawPlottedSymbol(
                            symbolId = mark.symbolId,
                            colorRole = sym?.colorRole ?: "red",
                            center = Offset(mark.normX * size.width, mark.normY * size.height),
                            scale = mark.scale,
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(enabled = viewMarks.isNotEmpty(), onClick = onUndo) { Text("Undo ($activeView)") }
                OutlinedButton(enabled = viewMarks.isNotEmpty(), onClick = onClearView) { Text("Clear $activeView") }
                OutlinedButton(onClick = onClearAll) { Text("New Blank Plot") }
                Button(onClick = onSavePlot) { Text("Save Plot Offline") }
            }
        }

        // Symbol Palette
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Active Symbol: ${activeSymbol?.label ?: activeSymbolId} (${activeSymbol?.colorRole?.replace("_", "+") ?: "red"})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    activeSymbol?.let {
                        Text("${it.category} · ${it.description}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        dataset.plottingSymbols.forEach { sym ->
                            val badge = when (sym.colorRole) {
                                "green" -> "● "
                                "red_green" -> "◐ "
                                else -> "● "
                            }
                            FilterChip(
                                selected = activeSymbolId == sym.id,
                                onClick = { onActiveSymbolChange(sym.id) },
                                label = {
                                    Text(
                                        "$badge${sym.label}",
                                        color = when (sym.colorRole) {
                                            "green" -> Color(0xFF1B7A3E)
                                            "red_green" -> Color(0xFF9C4B00)
                                            else -> Color(0xFFC62828)
                                        },
                                    )
                                },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Size:", style = MaterialTheme.typography.labelMedium)
                        listOf("Small" to 0.75f, "Medium" to 1.0f, "Large" to 1.4f).forEach { (lbl, sc) ->
                            FilterChip(selected = symbolScale == sc, onClick = { onSymbolScaleChange(sc) }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = markNote,
                        onValueChange = onMarkNoteChange,
                        label = { Text("Optional note attached to next tapped mark") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Stone Metadata & Report Copy
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Stone Examination Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stoneTitle,
                            onValueChange = onStoneTitleChange,
                            label = { Text("Plot Title / Lot #") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = weightCt,
                            onValueChange = onWeightCtChange,
                            label = { Text("Weight (ct)") },
                            singleLine = true,
                            modifier = Modifier.width(110.dp),
                        )
                    }
                    OutlinedTextField(
                        value = species,
                        onValueChange = onSpeciesChange,
                        label = { Text("Gemstone Species / Variety") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Type I", "Type II", "Type III").forEach { ct ->
                            FilterChip(selected = clarityType == ct, onClick = { onClarityTypeChange(ct) }, label = { Text(ct) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Eye-Clean", "VVS", "VS", "SI", "I1", "I2", "I3").forEach { gr ->
                            FilterChip(selected = clarityGrade == gr, onClick = { onClarityGradeChange(gr) }, label = { Text(gr) })
                        }
                    }
                    OutlinedTextField(
                        value = benchNotes,
                        onValueChange = onBenchNotesChange,
                        label = { Text("Bench Notes (oil/resin clues, durability, setting notes)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HorizontalDivider()
                    Text(summaryText, style = MaterialTheme.typography.bodySmall)
                    CopyValue(value = summaryText, label = "Copy Plot Summary")
                }
            }
        }

        // Saved Offline Plots
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Offline Plots (${savedPlots.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (savedPlots.isEmpty()) {
                        Text("No saved plots yet. Tap 'Save Plot Offline' to store up to 30 examination records locally.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        savedPlots.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.stoneTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${p.species} · ${p.clarityType} · ${p.clarityGrade} · ${p.marks.size} marks", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { onLoadPlot(p) }) { Text("Load") }
                                TextButton(onClick = { onDeletePlot(p.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStoneOutline(outlineId: String, view: String, outlineColor: Color, facetColor: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = min(size.width, size.height) * 0.42f
    val stroke = Stroke(2.dp.toPx())
    val thin = Stroke(1.dp.toPx())

    when (outlineId) {
        "round" -> {
            drawCircle(outlineColor, radius = unit, center = Offset(cx, cy), style = stroke)
            val inner = unit * if (view == "Crown") 0.56f else 0.14f
            drawCircle(facetColor, radius = inner, center = Offset(cx, cy), style = thin)
            for (i in 0 until 8) {
                val a = (i * PI / 4.0).toFloat()
                drawLine(facetColor, Offset(cx + cos(a) * inner, cy + sin(a) * inner), Offset(cx + cos(a) * unit, cy + sin(a) * unit), 1.dp.toPx())
            }
        }
        "oval" -> {
            val rx = unit * 0.80f
            val ry = unit * 1.05f
            drawOval(outlineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = stroke)
            val f = if (view == "Crown") 0.56f else 0.16f
            drawOval(facetColor, Offset(cx - rx * f, cy - ry * f), Size(rx * 2f * f, ry * 2f * f), style = thin)
        }
        "cushion" -> {
            val rx = unit * 0.90f
            val ry = unit * 0.96f
            drawRoundRect(outlineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), CornerRadius(unit * 0.34f, unit * 0.34f), style = stroke)
            val f = if (view == "Crown") 0.58f else 0.20f
            drawRoundRect(facetColor, Offset(cx - rx * f, cy - ry * f), Size(rx * 2f * f, ry * 2f * f), CornerRadius(unit * 0.16f, unit * 0.16f), style = thin)
        }
        "emerald" -> {
            val rx = unit * 0.78f
            val ry = unit * 1.04f
            val cut = unit * 0.24f
            fun octPath(s: Float) = Path().apply {
                val x = rx * s
                val y = ry * s
                val c = cut * s
                moveTo(cx - x + c, cy - y)
                lineTo(cx + x - c, cy - y)
                lineTo(cx + x, cy - y + c)
                lineTo(cx + x, cy + y - c)
                lineTo(cx + x - c, cy + y)
                lineTo(cx - x + c, cy + y)
                lineTo(cx - x, cy + y - c)
                lineTo(cx - x, cy - y + c)
                close()
            }
            drawPath(octPath(1f), outlineColor, style = stroke)
            drawPath(octPath(if (view == "Crown") 0.62f else 0.32f), facetColor, style = thin)
            if (view == "Pavilion") {
                drawLine(facetColor, Offset(cx, cy - ry * 0.42f), Offset(cx, cy + ry * 0.42f), 1.2.dp.toPx())
            }
        }
        "pear" -> {
            val path = Path().apply {
                moveTo(cx, cy - unit * 1.08f)
                cubicTo(cx + unit * 0.85f, cy - unit * 0.25f, cx + unit * 0.92f, cy + unit * 0.95f, cx, cy + unit * 1.02f)
                cubicTo(cx - unit * 0.92f, cy + unit * 0.95f, cx - unit * 0.85f, cy - unit * 0.25f, cx, cy - unit * 1.08f)
                close()
            }
            drawPath(path, outlineColor, style = stroke)
            val innerScale = if (view == "Crown") 0.52f else 0.15f
            drawCircle(facetColor, unit * innerScale * 0.75f, Offset(cx, cy + unit * 0.16f), style = thin)
        }
        "marquise" -> {
            val path = Path().apply {
                moveTo(cx, cy - unit * 1.12f)
                quadraticTo(cx + unit * 0.95f, cy, cx, cy + unit * 1.12f)
                quadraticTo(cx - unit * 0.95f, cy, cx, cy - unit * 1.12f)
                close()
            }
            drawPath(path, outlineColor, style = stroke)
            drawLine(facetColor, Offset(cx, cy - unit * 0.65f), Offset(cx, cy + unit * 0.65f), 1.dp.toPx())
        }
        "trillion" -> {
            fun triPath(s: Float) = Path().apply {
                val r = unit * 1.06f * s
                val top = Offset(cx, cy - r * 0.92f)
                val br = Offset(cx + r * 0.92f, cy + r * 0.68f)
                val bl = Offset(cx - r * 0.92f, cy + r * 0.68f)
                moveTo(top.x, top.y)
                quadraticTo(cx + r * 0.56f, cy - r * 0.24f, br.x, br.y)
                quadraticTo(cx, cy + r * 0.86f, bl.x, bl.y)
                quadraticTo(cx - r * 0.56f, cy - r * 0.24f, top.x, top.y)
                close()
            }
            drawPath(triPath(1f), outlineColor, style = stroke)
            drawPath(triPath(if (view == "Crown") 0.54f else 0.16f), facetColor, style = thin)
        }
        else -> { // cabochon dome
            val rx = unit * 0.84f
            val ry = unit * 1.04f
            drawOval(outlineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = stroke)
            if (view == "Crown") {
                drawArc(
                    color = facetColor,
                    startAngle = 205f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - rx * 0.72f, cy - ry * 0.72f),
                    size = Size(rx * 1.44f, ry * 1.44f),
                    style = thin,
                )
            } else {
                drawOval(facetColor, Offset(cx - rx * 0.75f, cy - ry * 0.75f), Size(rx * 1.50f, ry * 1.50f), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
            }
        }
    }
}

private fun DrawScope.drawPlottedSymbol(symbolId: String, colorRole: String, center: Offset, scale: Float) {
    val red = Color(0xFFD32F2F)
    val green = Color(0xFF2E7D32)
    val primary = if (colorRole == "green") green else red
    val r = 10.dp.toPx() * scale
    val sw = 2.dp.toPx()

    when (symbolId) {
        "sym_crystal" -> {
            drawCircle(red, radius = r * 0.72f, center = center, style = Stroke(sw))
        }
        "sym_needle_silk" -> {
            drawLine(red, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.6.dp.toPx())
            drawLine(red, Offset(center.x - r * 0.6f, center.y - r * 0.82f), Offset(center.x + r * 0.6f, center.y + r * 0.82f), 1.5.dp.toPx())
            drawLine(red, Offset(center.x + r * 0.6f, center.y - r * 0.82f), Offset(center.x - r * 0.6f, center.y + r * 0.82f), 1.5.dp.toPx())
        }
        "sym_feather" -> {
            val p = Path().apply {
                moveTo(center.x - r, center.y + r * 0.35f)
                lineTo(center.x - r * 0.3f, center.y - r * 0.35f)
                lineTo(center.x + r * 0.3f, center.y + r * 0.25f)
                lineTo(center.x + r, center.y - r * 0.45f)
            }
            drawPath(p, red, style = Stroke(sw))
        }
        "sym_cloud" -> {
            val offsets = listOf(Offset(-0.55f, -0.25f), Offset(0.15f, -0.5f), Offset(0.55f, 0.1f), Offset(-0.15f, 0.45f), Offset(0f, 0f))
            offsets.forEach { o ->
                drawCircle(red, radius = 2.dp.toPx() * scale, center = Offset(center.x + o.x * r, center.y + o.y * r))
            }
        }
        "sym_fingerprint" -> {
            drawOval(red, Offset(center.x - r, center.y - r * 0.65f), Size(r * 2f, r * 1.3f), style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))))
            drawOval(red, Offset(center.x - r * 0.55f, center.y - r * 0.35f), Size(r * 1.1f, r * 0.7f), style = Stroke(1.2.dp.toPx()))
        }
        "sym_multiphase" -> {
            drawRect(red, Offset(center.x - r * 0.7f, center.y - r * 0.55f), Size(r * 1.4f, r * 1.1f), style = Stroke(sw))
            drawCircle(red, radius = 2.4.dp.toPx() * scale, center = Offset(center.x - r * 0.22f, center.y))
            drawRect(red, Offset(center.x + r * 0.12f, center.y - r * 0.22f), Size(r * 0.36f, r * 0.36f))
        }
        "sym_cavity" -> {
            drawCircle(red, radius = r * 0.85f, center = center, style = Stroke(sw))
            drawCircle(green, radius = r * 0.50f, center = center, style = Stroke(1.6.dp.toPx()))
        }
        "sym_filled" -> {
            drawLine(red, Offset(center.x - r, center.y - r * 0.3f), Offset(center.x + r, center.y + r * 0.3f), sw)
            drawLine(green, Offset(center.x - r * 0.7f, center.y + r * 0.25f), Offset(center.x + r * 0.7f, center.y - r * 0.25f), 1.8.dp.toPx())
        }
        "sym_indented_nat" -> {
            drawLine(red, Offset(center.x - r, center.y - r * 0.35f), Offset(center.x + r, center.y - r * 0.35f), sw)
            drawLine(green, Offset(center.x - r, center.y + r * 0.35f), Offset(center.x + r, center.y + r * 0.35f), sw)
            for (i in -1..1) {
                val dx = i * r * 0.45f
                drawLine(red, Offset(center.x + dx, center.y - r * 0.35f), Offset(center.x + dx, center.y + r * 0.35f), 1.4.dp.toPx())
            }
        }
        "sym_zoning" -> {
            val p = Path().apply {
                moveTo(center.x - r, center.y)
                lineTo(center.x, center.y - r * 0.55f)
                lineTo(center.x + r, center.y)
            }
            drawPath(p, red, style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))))
        }
        "sym_natural" -> {
            val p = Path().apply {
                moveTo(center.x, center.y - r * 0.75f)
                lineTo(center.x + r * 0.75f, center.y + r * 0.65f)
                lineTo(center.x - r * 0.75f, center.y + r * 0.65f)
                close()
            }
            drawPath(p, green, style = Stroke(sw))
        }
        "sym_nick_chip" -> {
            val p = Path().apply {
                moveTo(center.x - r * 0.75f, center.y - r * 0.5f)
                lineTo(center.x, center.y + r * 0.75f)
                lineTo(center.x + r * 0.75f, center.y - r * 0.5f)
            }
            drawPath(p, green, style = Stroke(sw))
        }
        "sym_abrasion" -> {
            for (i in -1..1) {
                val dx = i * r * 0.45f
                drawLine(green, Offset(center.x + dx - r * 0.2f, center.y - r * 0.45f), Offset(center.x + dx + r * 0.2f, center.y + r * 0.45f), 1.8.dp.toPx())
            }
        }
        else -> { // sym_extra_facet or fallback
            drawLine(primary, Offset(center.x - r, center.y - r * 0.25f), Offset(center.x + r, center.y - r * 0.25f), sw)
            drawLine(primary, Offset(center.x - r * 0.7f, center.y + r * 0.35f), Offset(center.x + r * 0.7f, center.y + r * 0.35f), 1.5.dp.toPx())
        }
    }
}
