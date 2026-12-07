package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private enum class TemplatePickerFilter(val label: String) {
    BuiltIn("Built-In (14)"),
    VerifiedPairs("Paired C+P"),
    AllVectors("All Archive Cuts"),
    CrownOnly("Crown"),
    PavilionOnly("Pavilion"),
    CombinedOnly("Combined"),
    Historic("Historic"),
    Favorites("Favorites"),
    Recent("Recent"),
}

@Composable
internal fun PlotterTemplatePickerDialog(
    cutReferences: List<CutReference>,
    audit: CutLibraryPlottingAudit,
    currentSelection: PlotTemplateSelection,
    favoriteKeys: Set<String>,
    recentKeys: List<String>,
    onToggleFavorite: (String) -> Unit,
    onSelectBuiltIn: (BuiltInOutlineTemplate) -> Unit,
    onSelectCut: (CutReference) -> Unit,
    onSelectPair: (VerifiedCutTemplatePair) -> Unit,
    onImportCustomDiagram: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val presentation = remember(context) { CutPresentationPrefs.read(context) }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember {
        mutableStateOf(
            if (audit.verifiedPairs.isNotEmpty()) TemplatePickerFilter.VerifiedPairs else TemplatePickerFilter.BuiltIn
        )
    }
    var outlineFilter by remember { mutableStateOf<Outline?>(null) }

    val cutsById = remember(cutReferences) { cutReferences.associateBy { it.id } }
    val compatibleCuts = remember(cutReferences) {
        cutReferences.filter { InclusionPlotterEngine.evaluateCutCompatibility(it).compatible }
    }
    val availableOutlines = remember(compatibleCuts) {
        compatibleCuts.map { it.family }.distinct().filter { it != Outline.Custom }.sortedBy { it.name }
    }

    val normQuery = InclusionPlotterEngine.normalizeSearch(searchQuery)

    val filteredBuiltIn = remember(normQuery, activeFilter, favoriteKeys, recentKeys) {
        InclusionPlotterEngine.BUILT_IN_TEMPLATES.filter { tpl ->
            val key = "builtin:${tpl.id}"
            val filterMatch = when (activeFilter) {
                TemplatePickerFilter.BuiltIn -> true
                TemplatePickerFilter.Historic -> tpl.isHistorical
                TemplatePickerFilter.Favorites -> key in favoriteKeys
                TemplatePickerFilter.Recent -> key in recentKeys
                else -> false
            }
            if (!filterMatch) return@filter false
            if (normQuery.isBlank()) true
            else "${tpl.label} ${tpl.shapeGroup} ${tpl.description}".lowercase().contains(normQuery)
        }
    }

    val filteredPairs = remember(audit, normQuery, activeFilter, outlineFilter, favoriteKeys, recentKeys) {
        if (activeFilter !in setOf(
                TemplatePickerFilter.VerifiedPairs,
                TemplatePickerFilter.Historic,
                TemplatePickerFilter.Favorites,
                TemplatePickerFilter.Recent,
            )
        ) {
            emptyList()
        } else {
            audit.verifiedPairs.filter { pair ->
                val key = "pair:${pair.pairId}"
                val filterMatch = when (activeFilter) {
                    TemplatePickerFilter.VerifiedPairs -> true
                    TemplatePickerFilter.Historic -> pair.isHistoric
                    TemplatePickerFilter.Favorites -> key in favoriteKeys
                    TemplatePickerFilter.Recent -> key in recentKeys
                    else -> false
                }
                if (!filterMatch) return@filter false
                if (outlineFilter != null && pair.family != outlineFilter) return@filter false
                if (normQuery.isBlank()) true
                else "${pair.displayTitle} ${pair.family.name} ${pair.group} ${pair.cuttingStyle.orEmpty()}"
                    .lowercase()
                    .contains(normQuery)
            }
        }
    }

    val filteredCuts = remember(compatibleCuts, normQuery, activeFilter, outlineFilter, favoriteKeys, recentKeys) {
        if (activeFilter in setOf(TemplatePickerFilter.BuiltIn, TemplatePickerFilter.VerifiedPairs)) {
            emptyList()
        } else {
            compatibleCuts.filter { cut ->
                val view = cut.illustrations.firstOrNull()?.view ?: CutView.Unknown
                val key = "cut:${cut.id}"
                val filterMatch = when (activeFilter) {
                    TemplatePickerFilter.AllVectors -> true
                    TemplatePickerFilter.CrownOnly -> view == CutView.Crown
                    TemplatePickerFilter.PavilionOnly -> view == CutView.Pavilion
                    TemplatePickerFilter.CombinedOnly -> view == CutView.Combined
                    TemplatePickerFilter.Historic -> cut.isHistoricCategory
                    TemplatePickerFilter.Favorites -> key in favoriteKeys
                    TemplatePickerFilter.Recent -> key in recentKeys
                    else -> false
                }
                if (!filterMatch) return@filter false
                if (outlineFilter != null && cut.family != outlineFilter) return@filter false
                if (normQuery.isBlank()) true else cut.matches(normQuery)
            }.take(160)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Select Plotting Template", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (audit.compatibleCount > 0) {
                        "${InclusionPlotterEngine.BUILT_IN_TEMPLATES.size} public + ${audit.compatibleCount} verified archive diagrams (${audit.verifiedPairs.size} Crown+Pavilion pairs · ${audit.excludedTotal} side/unclassified excluded)"
                    } else {
                        "${InclusionPlotterEngine.BUILT_IN_TEMPLATES.size} built-in public templates · Private Edition adds 2,270 vector archive cuts"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp, max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search shape, cut, table %, historic style...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TemplatePickerFilter.entries.forEach { f ->
                        val enabled = f in setOf(
                            TemplatePickerFilter.BuiltIn,
                            TemplatePickerFilter.Historic,
                            TemplatePickerFilter.Favorites,
                            TemplatePickerFilter.Recent,
                        ) || audit.compatibleCount > 0
                        if (enabled) {
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                if (audit.compatibleCount > 0 && activeFilter != TemplatePickerFilter.BuiltIn && availableOutlines.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = outlineFilter == null,
                            onClick = { outlineFilter = null },
                            label = { Text("All Shapes", style = MaterialTheme.typography.labelSmall) },
                        )
                        availableOutlines.forEach { out ->
                            FilterChip(
                                selected = outlineFilter == out,
                                onClick = { outlineFilter = if (outlineFilter == out) null else out },
                                label = { Text(out.name, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onImportCustomDiagram,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Import Custom Diagram Image (Offline Local Copy)")
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (filteredBuiltIn.isNotEmpty()) {
                        items(filteredBuiltIn, key = { "bi_${it.id}" }) { tpl ->
                            val favKey = "builtin:${tpl.id}"
                            val selected = currentSelection.source == PlotTemplateSource.BuiltIn &&
                                currentSelection.builtInId == tpl.id
                            OutlinedCard(
                                onClick = { onSelectBuiltIn(tpl) },
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BuiltInOutlineThumbnail(tpl.id, isDark, Modifier.size(44.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tpl.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${tpl.shapeGroup}${if (tpl.isHistorical) " · Historic" else ""} · Public Template",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(favKey) }) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Favorite template",
                                            tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredPairs.isNotEmpty()) {
                        items(filteredPairs, key = { "pair_${it.pairId}" }) { pair ->
                            val favKey = "pair:${pair.pairId}"
                            val crownCut = cutsById[pair.crownCutId]
                            val selected = currentSelection.isVerifiedPair && currentSelection.crownCutId == pair.crownCutId
                            OutlinedCard(
                                onClick = { onSelectPair(pair) },
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (crownCut != null) {
                                        CutArtworkView(crownCut, crownCut.illustrations.first(), presentation, Modifier.size(48.dp), thumbnail = true)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(pair.displayTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "Verified Crown + Pavilion Pair · ${pair.family.name} · ${pair.group}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(favKey) }) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Favorite pair",
                                            tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredCuts.isNotEmpty()) {
                        items(filteredCuts, key = { "cut_${it.id}" }) { cut ->
                            val favKey = "cut:${cut.id}"
                            val ill = cut.illustrations.first()
                            val hasPair = audit.pairByCutId.containsKey(cut.id)
                            OutlinedCard(onClick = { onSelectCut(cut) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CutArtworkView(cut, ill, presentation, Modifier.size(48.dp), thumbnail = true)
                                    Column(Modifier.weight(1f)) {
                                        Text(cut.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            buildList {
                                                add(ill.view.label)
                                                add(cut.family.name)
                                                cut.tablePercent?.let { add("T $it%") }
                                                if (hasPair) add("Auto-Pairs C+P")
                                            }.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(favKey) }) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Favorite cut",
                                            tint = if (favKey in favoriteKeys) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredBuiltIn.isEmpty() && filteredPairs.isEmpty() && filteredCuts.isEmpty()) {
                        item {
                            Text(
                                "No templates match the current filter or search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
internal fun BuiltInOutlineThumbnail(
    builtInId: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E3A5F)
    val bgColor = if (isDark) Color(0xFF12161E) else Color(0xFFF3F6FA)
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            drawBuiltInOutlineCompose(
                builtInId = builtInId,
                isPavilion = false,
                lineColor = lineColor,
                strokePx = 1.4.dp.toPx(),
                boxOrigin = Offset.Zero,
                boxSize = min(size.width, size.height),
            )
        }
    }
}

internal fun DrawScope.drawBuiltInOutlineCompose(
    builtInId: String,
    isPavilion: Boolean,
    lineColor: Color,
    strokePx: Float,
    boxOrigin: Offset,
    boxSize: Float,
) {
    val cx = boxOrigin.x + boxSize / 2f
    val cy = boxOrigin.y + boxSize / 2f
    val r = boxSize * 0.42f
    val mainStroke = Stroke(strokePx)
    val fineStroke = Stroke(strokePx * 0.65f)
    val fineColor = lineColor.copy(alpha = 0.68f)

    when (builtInId) {
        "round_brilliant", "old_european" -> {
            val tr = if (builtInId == "old_european") r * 0.44f else r * 0.56f
            drawCircle(lineColor, radius = r, center = Offset(cx, cy), style = mainStroke)
            if (!isPavilion) {
                val oct = Path().apply {
                    for (i in 0 until 8) {
                        val a = i * PI / 4.0 + PI / 8.0
                        val x = cx + (cos(a) * tr).toFloat()
                        val y = cy + (sin(a) * tr).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(oct, fineColor, style = fineStroke)
            }
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                val innerR = if (isPavilion) (if (builtInId == "old_european") r * 0.08f else 0f) else tr * 0.92f
                drawLine(
                    fineColor,
                    Offset(cx + (cos(a) * innerR).toFloat(), cy + (sin(a) * innerR).toFloat()),
                    Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                    strokeWidth = strokePx * 0.6f,
                )
            }
            if (builtInId == "old_european" && isPavilion) {
                drawCircle(lineColor, radius = r * 0.08f, center = Offset(cx, cy), style = fineStroke)
            }
        }
        "oval", "cabochon" -> {
            val rx = r * 0.74f
            val ry = r * 0.95f
            drawOval(lineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = mainStroke)
            if (builtInId == "oval") {
                drawOval(fineColor, Offset(cx - rx * 0.56f, cy - ry * 0.56f), Size(rx * 1.12f, ry * 1.12f), style = fineStroke)
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    val inner = if (isPavilion) 0f else 0.56f
                    drawLine(
                        fineColor,
                        Offset(cx + (cos(a) * rx * inner).toFloat(), cy + (sin(a) * ry * inner).toFloat()),
                        Offset(cx + (cos(a) * rx).toFloat(), cy + (sin(a) * ry).toFloat()),
                        strokeWidth = strokePx * 0.55f,
                    )
                }
            }
        }
        "emerald", "radiant", "asscher" -> {
            val rx = if (builtInId == "asscher") r * 0.88f else r * 0.72f
            val ry = r * 0.94f
            val cut = rx * 0.24f
            fun oct(sx: Float, sy: Float, c: Float) = Path().apply {
                moveTo(cx - sx + c, cy - sy)
                lineTo(cx + sx - c, cy - sy)
                lineTo(cx + sx, cy - sy + c)
                lineTo(cx + sx, cy + sy - c)
                lineTo(cx + sx - c, cy + sy)
                lineTo(cx - sx + c, cy + sy)
                lineTo(cx - sx, cy + sy - c)
                lineTo(cx - sx, cy - sy + c)
                close()
            }
            drawPath(oct(rx, ry, cut), lineColor, style = mainStroke)
            drawPath(oct(rx * 0.78f, ry * 0.78f, cut * 0.78f), fineColor, style = fineStroke)
            drawPath(oct(rx * 0.56f, ry * 0.56f, cut * 0.56f), fineColor, style = fineStroke)
            if (isPavilion) {
                drawLine(fineColor, Offset(cx, cy - ry * 0.25f), Offset(cx, cy + ry * 0.25f), strokeWidth = strokePx * 0.7f)
            }
        }
        "cushion", "old_mine", "princess" -> {
            val rx = r * 0.84f
            val ry = r * 0.88f
            val corner = if (builtInId == "princess") 2f else rx * 0.34f
            drawRoundRect(lineColor, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), CornerRadius(corner, corner), style = mainStroke)
            drawRoundRect(fineColor, Offset(cx - rx * 0.56f, cy - ry * 0.56f), Size(rx * 1.12f, ry * 1.12f), CornerRadius(corner * 0.5f, corner * 0.5f), style = fineStroke)
            drawLine(fineColor, Offset(cx - rx, cy - ry), Offset(cx + rx, cy + ry), strokeWidth = strokePx * 0.55f)
            drawLine(fineColor, Offset(cx + rx, cy - ry), Offset(cx - rx, cy + ry), strokeWidth = strokePx * 0.55f)
        }
        "trillion" -> {
            val outer = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.90f, cy + r * 0.72f)
                lineTo(cx - r * 0.90f, cy + r * 0.72f)
                close()
            }
            val inner = Path().apply {
                moveTo(cx, cy - r * 0.48f)
                lineTo(cx + r * 0.48f, cy + r * 0.38f)
                lineTo(cx - r * 0.48f, cy + r * 0.38f)
                close()
            }
            drawPath(outer, lineColor, style = mainStroke)
            drawPath(inner, fineColor, style = fineStroke)
        }
        else -> {
            val p = Path().apply {
                when (builtInId) {
                    "marquise" -> {
                        moveTo(cx, cy - r)
                        quadraticTo(cx + r * 0.80f, cy, cx, cy + r)
                        quadraticTo(cx - r * 0.80f, cy, cx, cy - r)
                    }
                    "heart" -> {
                        moveTo(cx, cy + r * 0.88f)
                        cubicTo(cx - r * 1.05f, cy + r * 0.25f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.35f)
                        cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.05f, cy + r * 0.25f, cx, cy + r * 0.88f)
                    }
                    else -> {
                        moveTo(cx, cy - r * 0.96f)
                        cubicTo(cx + r * 0.45f, cy - r * 0.25f, cx + r * 0.85f, cy + r * 0.85f, cx, cy + r * 0.92f)
                        cubicTo(cx - r * 0.85f, cy + r * 0.85f, cx - r * 0.45f, cy - r * 0.25f, cx, cy - r * 0.96f)
                    }
                }
                close()
            }
            drawPath(p, lineColor, style = mainStroke)
        }
    }
}

@Composable
internal fun PlotComparisonDialog(
    left: UnifiedInclusionPlot,
    right: UnifiedInclusionPlot,
    onDismiss: () -> Unit,
) {
    val diff = remember(left, right) { InclusionPlotterEngine.comparePlots(left, right) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Compare Saved Plots", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(diff.leftTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BuiltInOutlineThumbnail(left.template.builtInId, isDark, Modifier.size(64.dp))
                        Text("C: ${diff.leftCrownCount} · P: ${diff.leftPavilionCount}", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(diff.rightTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BuiltInOutlineThumbnail(right.template.builtInId, isDark, Modifier.size(64.dp))
                        Text("C: ${diff.rightCrownCount} · P: ${diff.rightPavilionCount}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(
                            "Shared Characteristics (${diff.sharedSymbolTypes.size}): ${diff.sharedSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    item {
                        Text(
                            "Only in ${diff.leftTitle}: ${diff.onlyInLeftSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item {
                        Text(
                            "Only in ${diff.rightTitle}: ${diff.onlyInRightSymbolTypes.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (diff.metadataNotes.isNotEmpty()) {
                        item {
                            HorizontalDivider()
                            Text("Metadata Differences", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        items(diff.metadataNotes) { note ->
                            Text("• $note", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
