package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.min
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

            // Shares the single unified Gemstone & Diamond Inclusion Plotter & saved-plot store!
            ColoredStoneClarityTab.InclusionPlotter -> InclusionPlotterScreen(
                defaultMode = PlotterMode.ColoredGemstone,
                embedded = true,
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

                        drawOval(color = jewelBright, topLeft = ovalTopLeft, size = ovalSize)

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
