package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

private enum class DiamondGradingTab(val label: String) {
    ColorClarity("D–Z & Clarity"),
    Proportions("Cut & Proportions"),
    Screening("Types & LGD Screening"),
}

private fun diamondGradingRefs(dataset: DiamondGradingDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original publication by Farshid Roshanravan" else "Verified diamond grading & optical geometry reference",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiamondGradingScreen(
    initialQuery: String = "",
    onOpenFancyDiamondLab: () -> Unit = {},
    onOpenCutLibrary: (String) -> Unit = {},
    onOpenKnowledgeMap: (String) -> Unit = {},
    onOpenInclusionPlotter: () -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { DiamondGradingStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(DiamondGradingTab.ColorClarity) }

    // Proportions state
    var tablePct by rememberSaveable { mutableStateOf(57.0) }
    var crownAngle by rememberSaveable { mutableStateOf(34.5) }
    var pavilionAngle by rememberSaveable { mutableStateOf(40.8) }
    var girdlePct by rememberSaveable { mutableStateOf(3.5) }
    var culetPct by rememberSaveable { mutableStateOf(0.0) }

    // Screening state
    var selectedSignals by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:proportions", ignoreCase = true) ||
                listOf("proportion", "crown angle", "pavilion", "tolkowsky", "fisheye", "nailhead", "cut grade").any { q.contains(it, true) } -> {
                activeTab = DiamondGradingTab.Proportions
            }
            q.startsWith("subtool:screening", ignoreCase = true) ||
                listOf("cvd", "hpht", "lgd", "lab grown", "lab-grown", "type iia", "diamondview", "screening", "tatami").any { q.contains(it, true) } -> {
                activeTab = DiamondGradingTab.Screening
            }
            else -> activeTab = DiamondGradingTab.ColorClarity
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            DiamondGradingTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            DiamondGradingTab.ColorClarity -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("GIA D–Z Color & FL–I3 Clarity Reference", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Educational grading guide only — smartphone displays are NOT calibrated D–Z masterstones. Beyond Z, open Fancy Color Diamond Laboratory.", style = MaterialTheme.typography.bodySmall)
                                }
                                ContextualSourceInfoIcon(diamondGradingRefs(dataset))
                            }
                        }
                    }
                    item {
                        AdaptiveHeaderActionRow(
                            title = "D–Z Color Scale (23 Grades · 5 Groups)",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            titleFontWeight = FontWeight.Bold,
                        ) {
                            TextButton(onClick = onOpenFancyDiamondLab) { NoWrapLabel("Fancy Color Lab") }
                        }
                    }
                    items(dataset.colorGroups, key = { it.id }) { cg ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${cg.group} (${cg.grades.first()}–${cg.grades.last()})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Grades: ${cg.grades.joinToString(" · ")}", style = MaterialTheme.typography.labelMedium)
                                Text(cg.visualTintNote, style = MaterialTheme.typography.bodySmall)
                                Text("Mounting: ${cg.mountingNote}", style = MaterialTheme.typography.bodySmall)
                                Text("Fluorescence: ${cg.fluorescenceNote}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        AdaptiveHeaderActionRow(
                            title = "GIA Clarity Scale (10× Magnification)",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            titleFontWeight = FontWeight.Bold,
                        ) {
                            FilledTonalButton(onClick = onOpenInclusionPlotter, modifier = Modifier.heightIn(min = 48.dp)) {
                                NoWrapLabel("Diamond Plotter")
                            }
                        }
                    }
                    items(dataset.clarityGrades, key = { it.grade }) { cl ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${cl.grade} — ${cl.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(cl.criteria10x, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("5 Clarity Setting Factors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(dataset.clarityFactors, key = { it.factor }) { f ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(f.factor, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(f.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Clarity Characteristics & Treatments (${dataset.clarityCharacteristics.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(dataset.clarityCharacteristics, key = { it.name }) { ch ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(ch.kind, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(ch.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            DiamondGradingTab.Proportions -> {
                val analysis = remember(tablePct, crownAngle, pavilionAngle, girdlePct, culetPct) {
                    DiamondGradingEngine.analyzeProportions(tablePct, crownAngle, pavilionAngle, girdlePct, culetPct)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dataset.proportionPresets.forEach { preset ->
                                AssistChip(
                                    onClick = {
                                        tablePct = preset.tablePct
                                        crownAngle = preset.crownAngle
                                        pavilionAngle = preset.pavilionAngle
                                        girdlePct = preset.girdlePct
                                        culetPct = preset.culetPct
                                    },
                                    label = { Text(preset.label) },
                                )
                            }
                        }
                    }
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "Live Cross-Section Profile",
                                    titleStyle = MaterialTheme.typography.titleSmall,
                                    titleFontWeight = FontWeight.Bold,
                                ) {
                                    TextButton(onClick = { onOpenCutLibrary("Round Brilliant") }) { NoWrapLabel("Cut Library") }
                                }
                                DiamondCrossSectionCanvas(analysis, Modifier.fillMaxWidth().height(155.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AssistChip(onClick = {}, label = { Text("Crown H: ${String.format(Locale.US, "%.1f", analysis.crownHeightPct)}%") })
                                    AssistChip(onClick = {}, label = { Text("Pavilion D: ${String.format(Locale.US, "%.1f", analysis.pavilionDepthPct)}%") })
                                    AssistChip(onClick = {}, label = { Text("Total Depth: ${String.format(Locale.US, "%.1f", analysis.totalDepthPct)}%") })
                                }
                            }
                        }
                    }
                    item {
                        ClassicDiamondReferenceCard(
                            cutId = "classic_eps_01_classic_round",
                            title = "Classic Round Side-Profile Illustration",
                            caption = "Compare the live trigonometric proportion cross-section against the restored classic pinkish Round Brilliant side-profile and multi-view illustration.",
                            showSideProfileByDefault = true,
                            initiallyExpanded = false,
                            onOpenInCutLibrary = onOpenCutLibrary,
                        )
                    }
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(analysis.educationalZone, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                analysis.opticalFeedback.forEach { note ->
                                    Text("• $note", style = MaterialTheme.typography.bodySmall)
                                }
                                val propSummary = buildString {
                                    appendLine("Diamond Proportions Analysis (${analysis.educationalZone})")
                                    appendLine(
                                        "Table: ${String.format(Locale.US, "%.1f", tablePct)}% · Crown Angle: ${String.format(Locale.US, "%.1f", crownAngle)}° · Pavilion Angle: ${String.format(Locale.US, "%.2f", pavilionAngle)}° · Girdle: ${String.format(Locale.US, "%.1f", girdlePct)}% · Culet: ${String.format(Locale.US, "%.1f", culetPct)}%"
                                    )
                                    appendLine(
                                        "Crown H: ${String.format(Locale.US, "%.1f", analysis.crownHeightPct)}% · Pavilion D: ${String.format(Locale.US, "%.1f", analysis.pavilionDepthPct)}% · Total Depth: ${String.format(Locale.US, "%.1f", analysis.totalDepthPct)}%"
                                    )
                                    analysis.opticalFeedback.forEach { appendLine("- $it") }
                                }.trim()
                                CopyValue(propSummary, "Copy Proportions")
                            }
                        }
                    }
                    item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Table: ${String.format(Locale.US, "%.1f", tablePct)}%", style = MaterialTheme.typography.labelLarge)
                                Slider(value = tablePct.toFloat(), onValueChange = { tablePct = Math.round(it * 2.0) / 2.0 }, valueRange = 42f..72f)

                                Text("Crown Angle: ${String.format(Locale.US, "%.1f", crownAngle)}°", style = MaterialTheme.typography.labelLarge)
                                Slider(value = crownAngle.toFloat(), onValueChange = { crownAngle = Math.round(it * 2.0) / 2.0 }, valueRange = 25f..44f)

                                Text("Pavilion Angle: ${String.format(Locale.US, "%.2f", pavilionAngle)}°", style = MaterialTheme.typography.labelLarge)
                                Slider(value = pavilionAngle.toFloat(), onValueChange = { pavilionAngle = Math.round(it * 10.0) / 10.0 }, valueRange = 37f..45f)

                                Text("Girdle Thickness: ${String.format(Locale.US, "%.1f", girdlePct)}%", style = MaterialTheme.typography.labelLarge)
                                Slider(value = girdlePct.toFloat(), onValueChange = { girdlePct = Math.round(it * 2.0) / 2.0 }, valueRange = 1.5f..8.0f)

                                Text("Culet Size: ${String.format(Locale.US, "%.1f", culetPct)}%", style = MaterialTheme.typography.labelLarge)
                                Slider(value = culetPct.toFloat(), onValueChange = { culetPct = Math.round(it * 2.0) / 2.0 }, valueRange = 0f..10f)
                            }
                        }
                    }
                }
            }

            DiamondGradingTab.Screening -> {
                val disposition = remember(selectedSignals) { DiamondGradingEngine.evaluateScreening(selectedSignals) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Diamond Types & Lab-Grown Diamond Screening Protocol", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Grounded in Farshid Roshanravan's Lab-Grown Diamond Screening, 2025 Playbook & Diamond Grading Shift guides.", style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssistChip(onClick = { onOpenKnowledgeMap("kmap_lab_grown_diamond_strategies_2025") }, label = { Text("2025 LGD Mind Map") })
                                    AssistChip(onClick = { onOpenKnowledgeMap("kmap_diamond_grading_shift") }, label = { Text("Grading Shift Timeline") })
                                    AssistChip(onClick = { onOpenKnowledgeMap("kmap_diamond_dilemma") }, label = { Text("Diamond Dilemma Map") })
                                }
                            }
                        }
                    }
                    item {
                        AdaptiveHeaderActionRow(
                            title = "Select Observed Screening Signals (${selectedSignals.size})",
                            titleStyle = MaterialTheme.typography.titleSmall,
                            titleFontWeight = FontWeight.Bold,
                        ) {
                            if (selectedSignals.isNotEmpty()) {
                                TextButton(onClick = { selectedSignals = emptySet() }) { NoWrapLabel("Clear") }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dataset.screeningSignals.forEach { sig ->
                                val active = sig.id in selectedSignals
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedSignals = if (active) selectedSignals - sig.id else selectedSignals + sig.id },
                                    label = { Text(sig.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = if (disposition.disposition.startsWith("ALERT") || disposition.disposition.startsWith("REFER")) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                            ),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(disposition.disposition, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(disposition.explanation, style = MaterialTheme.typography.bodySmall)
                                disposition.recommendedNextSteps.forEach { step ->
                                    Text("• $step", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Text("Diamond Types (IaA – IIb)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(dataset.diamondTypes, key = { it.type }) { dt ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(dt.type, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Nitrogen / Defect: ${dt.nitrogen}", style = MaterialTheme.typography.bodySmall)
                                Text("Screening Significance: ${dt.screeningSignificance}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Text("Screening Instrument Classes & Limitations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(dataset.screeningInstruments, key = { it.name }) { inst ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(inst.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Separates: ${inst.whatItSeparates}", style = MaterialTheme.typography.bodySmall)
                                Text("Critical Limitation: ${inst.criticalLimitation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiamondCrossSectionCanvas(
    p: ProportionAnalysisResult,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        val diameter = size.width * 0.72f
        val scale = diameter / 100f
        val cx = size.width / 2f
        val totalPx = (p.totalDepthPct.toFloat() * scale).coerceAtMost(size.height * 0.86f)
        val effScale = if (p.totalDepthPct > 0.0) (totalPx / p.totalDepthPct.toFloat()).coerceAtMost(scale) else scale
        val halfW = 50f * effScale
        val halfTable = (p.tablePct.toFloat() / 2f) * effScale
        val halfCulet = (p.culetPct.toFloat() / 2f) * effScale
        val crownH = p.crownHeightPct.toFloat() * effScale
        val girdleH = p.girdlePct.toFloat() * effScale
        val pavH = p.pavilionDepthPct.toFloat() * effScale

        val topY = (size.height - (crownH + girdleH + pavH)) / 2f
        val girdleTopY = topY + crownH
        val girdleBotY = girdleTopY + girdleH
        val culetY = girdleBotY + pavH

        val outline = Path().apply {
            moveTo(cx - halfTable, topY)
            lineTo(cx + halfTable, topY)
            lineTo(cx + halfW, girdleTopY)
            lineTo(cx + halfW, girdleBotY)
            lineTo(cx + halfCulet, culetY)
            lineTo(cx - halfCulet, culetY)
            lineTo(cx - halfW, girdleBotY)
            lineTo(cx - halfW, girdleTopY)
            close()
        }
        drawPath(outline, color = primary.copy(alpha = 0.14f))
        drawPath(outline, color = primary, style = Stroke(width = 2.2.dp.toPx()))
        // Girdle horizontal lines
        drawLine(primary.copy(alpha = 0.7f), Offset(cx - halfW, girdleTopY), Offset(cx + halfW, girdleTopY), strokeWidth = 1.4.dp.toPx())
        drawLine(primary.copy(alpha = 0.7f), Offset(cx - halfW, girdleBotY), Offset(cx + halfW, girdleBotY), strokeWidth = 1.4.dp.toPx())
        // Illustrative light ray path inside diamond
        val isBalanced = p.pavilionAngle in 40.2..41.5
        val rayColor = if (isBalanced) Color(0xFF00C853) else tertiary
        drawLine(rayColor, Offset(cx - halfTable * 0.45f, topY - 10f), Offset(cx - halfTable * 0.45f, girdleBotY + pavH * 0.55f), strokeWidth = 1.8.dp.toPx())
        drawLine(rayColor, Offset(cx - halfTable * 0.45f, girdleBotY + pavH * 0.55f), Offset(cx + halfTable * 0.45f, girdleBotY + pavH * 0.55f), strokeWidth = 1.8.dp.toPx())
        if (isBalanced) {
            drawLine(rayColor, Offset(cx + halfTable * 0.45f, girdleBotY + pavH * 0.55f), Offset(cx + halfTable * 0.45f, topY - 10f), strokeWidth = 1.8.dp.toPx())
        } else {
            // Leakage ray exiting pavilion
            drawLine(Color(0xFFE53935), Offset(cx + halfTable * 0.45f, girdleBotY + pavH * 0.55f), Offset(cx + halfTable * 0.75f, culetY + 6f), strokeWidth = 1.8.dp.toPx())
        }
    }
}
