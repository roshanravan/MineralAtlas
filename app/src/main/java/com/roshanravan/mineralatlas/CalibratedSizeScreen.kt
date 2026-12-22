package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class CalibratedMode(val label: String) {
    CommonSizes("Common Sizes"),
    PublishedReferences("Published Tables"),
    CompareGemstones("Compare Gems"),
}

@Composable
private fun ShapeOutlineGlyph(shape: String, tint: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier) {
        val stroke = Stroke(width = 1.6.dp.toPx())
        val pad = 2.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        when (shape.lowercase()) {
            "round" -> drawCircle(tint, radius = minOf(w, h) / 2f, style = stroke)
            "oval" -> drawOval(tint, topLeft = Offset(pad, pad + h * 0.14f), size = Size(w, h * 0.72f), style = stroke)
            "square" -> drawRect(tint, topLeft = Offset(pad, pad), size = Size(w, h), style = stroke)
            "rectangle" -> drawRect(tint, topLeft = Offset(pad, pad + h * 0.18f), size = Size(w, h * 0.64f), style = stroke)
            "cushion" -> drawRoundRect(tint, topLeft = Offset(pad, pad), size = Size(w, h), cornerRadius = CornerRadius(w * 0.28f), style = stroke)
            "octagon" -> {
                val c = minOf(w, h) * 0.25f
                val p = Path().apply {
                    moveTo(pad + c, pad); lineTo(pad + w - c, pad)
                    lineTo(pad + w, pad + c); lineTo(pad + w, pad + h - c)
                    lineTo(pad + w - c, pad + h); lineTo(pad + c, pad + h)
                    lineTo(pad, pad + h - c); lineTo(pad, pad + c); close()
                }
                drawPath(p, tint, style = stroke)
            }
            "pear" -> {
                val p = Path().apply {
                    moveTo(size.width / 2f, pad)
                    cubicTo(pad + w, pad + h * 0.55f, pad + w * 0.9f, pad + h, size.width / 2f, pad + h)
                    cubicTo(pad + w * 0.1f, pad + h, pad, pad + h * 0.55f, size.width / 2f, pad)
                }
                drawPath(p, tint, style = stroke)
            }
            "marquise" -> {
                val p = Path().apply {
                    moveTo(size.width / 2f, pad)
                    quadraticTo(pad + w, size.height / 2f, size.width / 2f, pad + h)
                    quadraticTo(pad, size.height / 2f, size.width / 2f, pad)
                }
                drawPath(p, tint, style = stroke)
            }
            "triangle" -> {
                val p = Path().apply {
                    moveTo(size.width / 2f, pad)
                    lineTo(pad + w, pad + h)
                    lineTo(pad, pad + h)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            "heart" -> {
                val p = Path().apply {
                    moveTo(size.width / 2f, pad + h)
                    cubicTo(pad, pad + h * 0.62f, pad, pad + h * 0.15f, size.width / 2f, pad + h * 0.32f)
                    cubicTo(pad + w, pad + h * 0.15f, pad + w, pad + h * 0.62f, size.width / 2f, pad + h)
                }
                drawPath(p, tint, style = stroke)
            }
            else -> drawCircle(tint, radius = minOf(w, h) / 2f, style = stroke)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalibratedSizeAndWeightScreen(
    historicalRows: List<CalibratedWeight>,
    header: @Composable ColumnScope.() -> Unit,
    initialQuery: String = "",
    onSendToForwardWeight: (CalibratedTransfer) -> Unit,
    onSendToReverseWeight: (CalibratedTransfer) -> Unit,
    onSendToParcel: (Double) -> Unit,
) {
    val context = LocalContext.current
    val catalog by produceState<CalibratedCatalogData?>(null, context) {
        value = withContext(Dispatchers.IO) { loadCalibratedCatalog(context) }
    }
    var mode by rememberSaveable { mutableStateOf(CalibratedMode.CommonSizes) }

    // Compare Gemstones state lifted so Common Sizes detail can jump directly into Compare!
    var cmpOutline by rememberSaveable { mutableStateOf("Oval") }
    var cmpCuttingType by rememberSaveable { mutableStateOf(CuttingType.Faceted) }
    var cmpLength by rememberSaveable { mutableStateOf("8") }
    var cmpWidth by rememberSaveable { mutableStateOf("6") }
    var cmpDepthPct by rememberSaveable { mutableStateOf("60") }
    var cmpSelectedGems by rememberSaveable {
        mutableStateOf(listOf("ruby", "blue_sapphire", "emerald", "aquamarine", "spinel", "tanzanite", "tourmaline", "amethyst", "peridot", "blue_topaz"))
    }

    ToolPage {
        header()
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalibratedMode.entries.forEach { m ->
                FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
            }
        }
        when (mode) {
            CalibratedMode.CommonSizes -> CommonCalibratedSizesSection(
                catalog = catalog,
                initialQuery = initialQuery,
                onSendToForwardWeight = onSendToForwardWeight,
                onSendToReverseWeight = onSendToReverseWeight,
                onSendToParcel = onSendToParcel,
                onJumpToCompare = { rec ->
                    cmpOutline = rec.outlineShape
                    cmpCuttingType = rec.cuttingType
                    cmpLength = formatMm(rec.lengthMm)
                    cmpWidth = formatMm(rec.widthMm)
                    cmpDepthPct = formatMm(rec.assumedDepthPercent ?: if (rec.cuttingType == CuttingType.Cabochon) 50.0 else 60.0)
                    if (rec.gemstoneId !in cmpSelectedGems) {
                        cmpSelectedGems = listOf(rec.gemstoneId) + cmpSelectedGems.take(9)
                    }
                    mode = CalibratedMode.CompareGemstones
                },
            )
            CalibratedMode.PublishedReferences -> PublishedWeightReferencesSection(
                catalog = catalog,
                historicalRows = historicalRows,
                onSendToForwardWeight = onSendToForwardWeight,
                onSendToParcel = onSendToParcel,
            )
            CalibratedMode.CompareGemstones -> CompareGemstonesSection(
                catalog = catalog,
                outline = cmpOutline,
                onOutline = { cmpOutline = it },
                cuttingType = cmpCuttingType,
                onCuttingType = { cmpCuttingType = it },
                lengthText = cmpLength,
                onLengthText = { cmpLength = it },
                widthText = cmpWidth,
                onWidthText = { cmpWidth = it },
                depthPctText = cmpDepthPct,
                onDepthPctText = { cmpDepthPct = it },
                selectedGemIds = cmpSelectedGems,
                onSelectedGemIds = { cmpSelectedGems = it },
                onSendToForwardWeight = onSendToForwardWeight,
                onSendToParcel = onSendToParcel,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.CommonCalibratedSizesSection(
    catalog: CalibratedCatalogData?,
    initialQuery: String = "",
    onSendToForwardWeight: (CalibratedTransfer) -> Unit,
    onSendToReverseWeight: (CalibratedTransfer) -> Unit,
    onSendToParcel: (Double) -> Unit,
    onJumpToCompare: (CalibratedSizeRecord) -> Unit,
) {
    if (catalog == null) {
        Text("Loading calibrated gemstone catalog…", style = MaterialTheme.typography.bodySmall)
        return
    }
    var searchText by rememberSaveable { mutableStateOf(initialQuery) }
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) searchText = initialQuery
    }
    var selectedGemId by rememberSaveable { mutableStateOf("") }
    var selectedShape by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf<CuttingType?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf<CommercialSizeCategory?>(null) }
    var toleranceText by rememberSaveable { mutableStateOf("0") }
    var page by rememberSaveable(searchText, selectedGemId, selectedShape, selectedType, selectedCategory, toleranceText) {
        mutableIntStateOf(0)
    }
    var detailRecordId by rememberSaveable { mutableStateOf<String?>(null) }

    val parsed = remember(searchText) { parseNaturalCalibratedQuery(searchText) }
    val matchTol = parseWeightNumber(toleranceText)?.coerceIn(0.0, 2.0) ?: 0.0

    val allShapes = remember(catalog) {
        listOf("Round", "Oval", "Octagon", "Square", "Cushion", "Pear", "Marquise", "Heart", "Triangle", "Rectangle")
            .filter { s -> catalog.records.any { it.outlineShape.equals(s, true) } }
    }

    val filtered = remember(catalog, parsed, selectedGemId, selectedShape, selectedType, selectedCategory, matchTol) {
        catalog.records.filter { rec ->
            (selectedGemId.isEmpty() || rec.gemstoneId == selectedGemId) &&
                (selectedShape.isEmpty() || rec.outlineShape.equals(selectedShape, true)) &&
                (selectedType == null || rec.cuttingType == selectedType) &&
                (selectedCategory == null || rec.commercialCategory == selectedCategory) &&
                matchesCalibratedQuery(rec, parsed, matchTol)
        }
    }

    val detailRec = detailRecordId?.let { id -> catalog.records.firstOrNull { it.id == id } }
    if (detailRec != null) {
        CalibratedRecordDetailDialog(
            record = detailRec,
            sources = catalog.sources,
            onSendToForwardWeight = { detailRecordId = null; onSendToForwardWeight(it) },
            onSendToReverseWeight = { detailRecordId = null; onSendToReverseWeight(it) },
            onSendToParcel = { detailRecordId = null; onSendToParcel(it) },
            onJumpToCompare = { detailRecordId = null; onJumpToCompare(detailRec) },
            onDismiss = { detailRecordId = null },
        )
    }

    OutlinedTextField(
        value = searchText,
        onValueChange = { searchText = it },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Search (e.g. sapphire oval 8x6, ruby 2.5 mm)") },
    )

    // Searchable Gemstone selector
    val gemOptions = remember(catalog) { listOf("") + catalog.gemstones.map { it.id } }
    val gemLabels = remember(catalog) { catalog.gemstones.associate { it.id to it.name } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolChoice(
            label = "Gemstone",
            options = gemOptions,
            selected = selectedGemId,
            display = { if (it.isEmpty()) "All (${catalog.gemstones.size})" else gemLabels[it] ?: it },
        ) { selectedGemId = it }
        if (searchText.isNotBlank() || selectedGemId.isNotEmpty() || selectedShape.isNotEmpty() ||
            selectedType != null || selectedCategory != null || toleranceText != "0"
        ) {
            TextButton(onClick = {
                searchText = ""
                selectedGemId = ""
                selectedShape = ""
                selectedType = null
                selectedCategory = null
                toleranceText = "0"
            }) { Text("Reset") }
        }
    }

    // Shape selector with clean vector outline glyphs
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = selectedShape.isEmpty(), onClick = { selectedShape = "" }, label = { Text("All shapes") })
        allShapes.forEach { shape ->
            val active = selectedShape.equals(shape, true)
            FilterChip(
                selected = active,
                onClick = { selectedShape = if (active) "" else shape },
                leadingIcon = {
                    ShapeOutlineGlyph(
                        shape = shape,
                        tint = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                label = { Text(shape) },
            )
        }
    }

    // Cutting type selector (strictly separating Faceted vs Cabochon vs Double Cabochon vs Rose Cut)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All cut types") })
        CuttingType.entries.forEach { ct ->
            FilterChip(
                selected = selectedType == ct,
                onClick = { selectedType = if (selectedType == ct) null else ct },
                label = { Text(ct.label) },
            )
        }
    }

    // Commercial size classification filter
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All size classes") })
        listOf(
            CommercialSizeCategory.MicroMelee,
            CommercialSizeCategory.Melee,
            CommercialSizeCategory.SmallAccent,
            CommercialSizeCategory.StandardCalibrated,
            CommercialSizeCategory.LargerCalibrated,
            CommercialSizeCategory.MatchedPairs,
            CommercialSizeCategory.Specialty,
        ).forEach { cat ->
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                label = { Text(cat.label) },
            )
        }
    }

    // Optional matching tolerance when searching specific replacement dimensions
    if (parsed.lengthMm != null || parsed.diameterMm != null) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Match tolerance:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf("0" to "Exact", "0.1" to "±0.1 mm", "0.2" to "±0.2 mm", "0.3" to "±0.3 mm").forEach { (valStr, lbl) ->
                FilterChip(selected = toleranceText == valStr, onClick = { toleranceText = valStr }, label = { Text(lbl) })
            }
        }
    }

    val pageSize = 25
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val countLabel = if (filtered.size == 1) "1 calibrated size" else "${filtered.size} calibrated sizes"
    Text(countLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

    if (filtered.isEmpty()) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("No verified calibrated sizes match these filters.", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Not every gemstone is commercially calibrated in every shape, cut type or dimension. Try widening your matching tolerance or resetting filters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    filtered.drop(safePage * pageSize).take(pageSize).forEach { rec ->
        val pubRange = rec.publishedRange()
        val calc = remember(rec.id) { computeCalibratedEstimate(rec) }
        val weightSummary = when {
            pubRange != null && pubRange.first != pubRange.second ->
                "${formatCarats(pubRange.first)}–${formatCarats(pubRange.second)} ct (published range)"
            pubRange != null -> "${formatCarats(pubRange.first)} ct (published)"
            calc != null -> "~${formatCarats(calc.carats)} ct (Est.)"
            else -> "Dimensions only"
        }
        OutlinedCard(onClick = { detailRecordId = rec.id }, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ShapeOutlineGlyph(rec.outlineShape, MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.dimensionLabel(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("· ${rec.gemstoneName}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "${rec.cuttingStyle} · ${rec.cuttingType.label} · ${rec.commercialCategory.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(weightSummary, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        if (rec.conflictFlag) {
                            Text("· References differ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                ContextualSourceInfoIcon(references = rec.referenceDetails(catalog.sources))
            }
        }
    }

    if (totalPages > 1) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (safePage > 0) {
                TextButton(onClick = { page = safePage - 1 }) { Text("Previous") }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Text("Page ${safePage + 1} of $totalPages", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (safePage + 1 < totalPages) {
                TextButton(onClick = { page = safePage + 1 }) { Text("Next") }
            } else {
                Spacer(Modifier.width(1.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibratedRecordDetailDialog(
    record: CalibratedSizeRecord,
    sources: Map<String, CalibratedSourceRecord>,
    onSendToForwardWeight: (CalibratedTransfer) -> Unit,
    onSendToReverseWeight: (CalibratedTransfer) -> Unit,
    onSendToParcel: (Double) -> Unit,
    onJumpToCompare: () -> Unit,
    onDismiss: () -> Unit,
) {
    var depthPctText by remember(record.id) {
        mutableStateOf(record.assumedDepthPercent?.let(::formatMm) ?: "")
    }
    val customDepthPct = parseWeightNumber(depthPctText)
    val calc = remember(record.id, customDepthPct) {
        computeCalibratedEstimate(record, depthPercentOverride = customDepthPct)
    }
    val pubRange = record.publishedRange()
    val transferCarats = pubRange?.first ?: calc?.carats

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${record.gemstoneName} · ${record.dimensionLabel()}", style = MaterialTheme.typography.titleMedium)
                    Text("${record.cuttingStyle} · ${record.cuttingType.label}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ContextualSourceInfoIcon(references = record.referenceDetails(sources))
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    buildList {
                        add(record.commercialCategory.label)
                        if (record.originKind != "Natural") add(record.originKind)
                        add(record.evidenceClass.label)
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Documented tolerance & mounting compatibility note
                record.toleranceMm?.let { tol ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Documented tolerance: ±${formatMm(tol)} mm", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Nominal size does not guarantee mounting fit. Total depth, girdle thickness, corner geometry, pavilion profile and bezel vs. prong construction affect seating.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // A. Published commercial reference weight(s)
                if (record.publishedObservations.isNotEmpty()) {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (record.publishedObservations.size == 1) "Published commercial reference"
                                else "Observed published commercial range",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            val valuesLine = record.publishedObservations.map { "${formatCarats(it.carats)} ct" }.distinct().joinToString(" · ")
                            Text(valuesLine, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            if (record.conflictFlag && !record.conflictNote.isNullOrBlank()) {
                                Text(record.conflictNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }

                // B. Scientific calculated estimate (via shared WeightEstimator — strictly separated!)
                if (record.estimatorCut != null) {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Scientific calculated estimate", style = MaterialTheme.typography.titleSmall)
                            if (calc != null) {
                                Text(
                                    "~${formatCarats(calc.carats)} ct (${formatCarats(calc.grams)} g) · Est.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "Assumed depth ${formatMm(calc.depthMm)} mm (${formatMm(calc.depthPercent)}%) · SG ${decimal(calc.usedSg, 2)} · ${calc.cut.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = depthPctText,
                                    onValueChange = { depthPctText = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    label = { Text("Assumed depth %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                                TextButton(onClick = {
                                    val next = ((parseWeightNumber(depthPctText) ?: 60.0) - 5.0).coerceAtLeast(25.0)
                                    depthPctText = formatMm(next)
                                }) { Text("−5%") }
                                TextButton(onClick = {
                                    val next = ((parseWeightNumber(depthPctText) ?: 60.0) + 5.0).coerceAtMost(100.0)
                                    depthPctText = formatMm(next)
                                }) { Text("+5%") }
                            }
                        }
                    }
                } else {
                    Text(
                        "No validated formula coefficient exists for ${record.cuttingStyle} in the shared calculator; calculated weight is withheld rather than fabricated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Quick matched pair preview
                transferCarats?.let { singleCt ->
                    Text(
                        "Single: ${formatCarats(singleCt)} ct · Matched pair (2): ${formatCarats(singleCt * 2.0)} ct",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                // Direct tool integrations
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (record.estimatorCut != null) {
                        OutlinedButton(onClick = {
                            onSendToForwardWeight(
                                CalibratedTransfer(
                                    gemstoneName = record.gemstoneName,
                                    estimatorCut = record.estimatorCut,
                                    lengthMm = record.lengthMm,
                                    widthMm = record.widthMm,
                                    depthMm = calc?.depthMm,
                                    carats = transferCarats,
                                    cabochon = record.cuttingType == CuttingType.Cabochon,
                                    summaryLabel = "${record.gemstoneName} ${record.dimensionLabel()}",
                                )
                            )
                        }) { Text("Weight Estimator") }
                        if (transferCarats != null) {
                            OutlinedButton(onClick = {
                                onSendToReverseWeight(
                                    CalibratedTransfer(
                                        gemstoneName = record.gemstoneName,
                                        estimatorCut = record.estimatorCut,
                                        lengthMm = record.lengthMm,
                                        widthMm = record.widthMm,
                                        depthMm = calc?.depthMm,
                                        carats = transferCarats,
                                        cabochon = record.cuttingType == CuttingType.Cabochon,
                                        summaryLabel = "${record.gemstoneName} ${record.dimensionLabel()}",
                                    )
                                )
                            }) { Text("Reverse Weight") }
                        }
                    }
                    if (transferCarats != null) {
                        OutlinedButton(onClick = { onSendToParcel(transferCarats) }) { Text("Melee & Parcel") }
                    }
                    OutlinedButton(onClick = onJumpToCompare) { Text("Compare Gems") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

private enum class PublishedScopeFilter(val label: String) {
    All("All references"),
    Historical("Historical appraisal"),
    Commercial("Commercial tables"),
}

private data class UnifiedPublishedRow(
    val id: String,
    val material: String,
    val shape: String,
    val cuttingType: CuttingType,
    val lengthMm: Double,
    val widthMm: Double,
    val caratsLabel: String,
    val primaryCarats: Double,
    val scope: PublishedScopeFilter,
    val conditionLabel: String,
    val estimatorCut: EstimatorCut?,
    val references: List<SourceReferenceDetail>,
)

@Composable
private fun ColumnScope.PublishedWeightReferencesSection(
    catalog: CalibratedCatalogData?,
    historicalRows: List<CalibratedWeight>,
    onSendToForwardWeight: (CalibratedTransfer) -> Unit,
    onSendToParcel: (Double) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var scopeFilter by rememberSaveable { mutableStateOf(PublishedScopeFilter.All) }
    var cutFilter by rememberSaveable { mutableStateOf<CuttingType?>(null) }
    var shapeFilter by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable(query, scopeFilter, cutFilter, shapeFilter) { mutableIntStateOf(0) }

    val allRows = remember(catalog, historicalRows) {
        buildList {
            // Historical appraisal rows (private edition — preserved intact!)
            historicalRows.forEachIndexed { idx, row ->
                val isCab = row.table.contains("cabochon", true)
                val cType = if (isCab) CuttingType.Cabochon else CuttingType.Faceted
                val niceShape = row.shape.replaceFirstChar { it.uppercase() }
                val estCut = when {
                    isCab && row.shape.equals("round", true) -> EstimatorCut.RoundCab
                    isCab && row.shape.equals("oval", true) -> EstimatorCut.OvalCab
                    !isCab && row.shape.equals("round", true) -> EstimatorCut.Round
                    !isCab && row.shape.equals("oval", true) -> EstimatorCut.Oval
                    !isCab && row.shape.equals("pear", true) -> EstimatorCut.Pear
                    !isCab && row.shape.equals("rectangular", true) -> EstimatorCut.Emerald
                    !isCab && row.shape.equals("square", true) -> EstimatorCut.SquareStep
                    !isCab && row.shape.equals("heart", true) -> EstimatorCut.Heart
                    else -> null
                }
                val cond = when (row.table.lowercase()) {
                    "standard cabochon" -> "Standard dome cabochon appraisal table"
                    "opal cabochon" -> "Opal cabochon appraisal table"
                    "caliber-cut" -> if (row.shape.equals("heart", true)) "Caliber-cut appraisal table (60% depth, no bulge)"
                    else "Caliber-cut faceted appraisal table"
                    else -> row.table
                }
                add(
                    UnifiedPublishedRow(
                        id = "hist_$idx",
                        material = row.material,
                        shape = niceShape,
                        cuttingType = cType,
                        lengthMm = row.length,
                        widthMm = row.width,
                        caratsLabel = "${formatCarats(row.carats)} ct",
                        primaryCarats = row.carats,
                        scope = PublishedScopeFilter.Historical,
                        conditionLabel = cond,
                        estimatorCut = estCut,
                        references = listOf(
                            SourceReferenceDetail(
                                title = "Gems & Jewelry Appraising",
                                authorOrInstitution = "Anna M. Miller",
                                publisher = "Van Nostrand Reinhold",
                                year = "1988",
                                pageOrChart = "p. ${row.printedPage} (${row.table})",
                                applicabilityNotes = cond,
                                licensingInfo = "Historical appraisal table retained strictly in private scientific builds.",
                            )
                        ),
                    )
                )
            }
            // Contemporary commercial published rows (available in both Standard and Private!)
            catalog?.records.orEmpty().filter { it.publishedObservations.isNotEmpty() }.forEach { rec ->
                val range = rec.publishedRange() ?: return@forEach
                val ctLbl = if (range.first != range.second) "${formatCarats(range.first)}–${formatCarats(range.second)} ct"
                else "${formatCarats(range.first)} ct"
                add(
                    UnifiedPublishedRow(
                        id = "comm_${rec.id}",
                        material = rec.gemstoneName,
                        shape = rec.outlineShape,
                        cuttingType = rec.cuttingType,
                        lengthMm = rec.lengthMm,
                        widthMm = rec.widthMm,
                        caratsLabel = ctLbl,
                        primaryCarats = range.first,
                        scope = PublishedScopeFilter.Commercial,
                        conditionLabel = "${rec.cuttingStyle} · ${rec.evidenceClass.label}",
                        estimatorCut = rec.estimatorCut,
                        references = rec.referenceDetails(catalog!!.sources),
                    )
                )
            }
        }
    }

    val parsed = remember(query) { parseNaturalCalibratedQuery(query) }
    val shapes = remember(allRows) { allRows.map { it.shape }.distinct().sorted() }
    val filtered = remember(allRows, parsed, scopeFilter, cutFilter, shapeFilter) {
        allRows.filter { row ->
            (scopeFilter == PublishedScopeFilter.All || row.scope == scopeFilter) &&
                (cutFilter == null || row.cuttingType == cutFilter) &&
                (shapeFilter.isEmpty() || row.shape.equals(shapeFilter, true)) &&
                (parsed.cuttingTypeHint == null || row.cuttingType == parsed.cuttingTypeHint) &&
                (parsed.lengthMm == null || (kotlin.math.abs(row.lengthMm - parsed.lengthMm) < 0.05 && kotlin.math.abs(row.widthMm - (parsed.widthMm ?: parsed.lengthMm)) < 0.05)) &&
                (parsed.diameterMm == null || (row.lengthMm == row.widthMm && kotlin.math.abs(row.lengthMm - parsed.diameterMm) < 0.05)) &&
                parsed.textTokens.all { tok ->
                    "${row.material} ${row.shape} ${row.cuttingType.label} ${row.conditionLabel}".lowercase().contains(tok)
                }
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Search published tables (material, shape, size)") },
    )

    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PublishedScopeFilter.entries.forEach { s ->
            FilterChip(selected = scopeFilter == s, onClick = { scopeFilter = s }, label = { Text(s.label) })
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = cutFilter == null, onClick = { cutFilter = null }, label = { Text("All cut types") })
        FilterChip(selected = cutFilter == CuttingType.Faceted, onClick = { cutFilter = CuttingType.Faceted }, label = { Text("Faceted") })
        FilterChip(selected = cutFilter == CuttingType.Cabochon, onClick = { cutFilter = CuttingType.Cabochon }, label = { Text("Cabochon") })
        shapes.forEach { sh ->
            FilterChip(selected = shapeFilter.equals(sh, true), onClick = { shapeFilter = if (shapeFilter.equals(sh, true)) "" else sh }, label = { Text(sh) })
        }
    }

    if (historicalRows.isEmpty() && scopeFilter == PublishedScopeFilter.Historical) {
        Text("Additional historical appraisal tables are not included in this edition.", style = MaterialTheme.typography.bodySmall)
    }

    val pageSize = 20
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    Text(
        if (filtered.size == 1) "1 reference result" else "${filtered.size} reference results",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    filtered.drop(safePage * pageSize).take(pageSize).forEach { row ->
        val dims = if (row.lengthMm == row.widthMm && row.shape.equals("Round", true)) "${formatMm(row.lengthMm)} mm"
        else "${formatMm(row.lengthMm)} × ${formatMm(row.widthMm)} mm"
        OutlinedCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${row.material} · ${row.shape} (${row.cuttingType.label})", style = MaterialTheme.typography.titleSmall)
                    Text("$dims · ${row.caratsLabel}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "${if (row.scope == PublishedScopeFilter.Historical) "Historical appraisal" else "Commercial reference"} · ${row.conditionLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ResponsiveActionRow {
                        row.estimatorCut?.let { est ->
                            TextButton(
                                onClick = {
                                    onSendToForwardWeight(
                                        CalibratedTransfer(
                                            gemstoneName = row.material,
                                            estimatorCut = est,
                                            lengthMm = row.lengthMm,
                                            widthMm = row.widthMm,
                                            depthMm = null,
                                            carats = row.primaryCarats,
                                            cabochon = row.cuttingType == CuttingType.Cabochon,
                                            summaryLabel = "${row.material} $dims",
                                        )
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Estimate") }
                        }
                        TextButton(
                            onClick = { onSendToParcel(row.primaryCarats) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Parcel") }
                    }
                }
                ContextualSourceInfoIcon(references = row.references)
            }
        }
    }

    if (totalPages > 1) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (safePage > 0) TextButton(onClick = { page = safePage - 1 }) { Text("Previous") } else Spacer(Modifier.width(1.dp))
            Text("Page ${safePage + 1} of $totalPages", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (safePage + 1 < totalPages) TextButton(onClick = { page = safePage + 1 }) { Text("Next") } else Spacer(Modifier.width(1.dp))
        }
    }
    Text("Published reference weights apply to stated cutting conditions. Physical weighing is preferred when possible.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.CompareGemstonesSection(
    catalog: CalibratedCatalogData?,
    outline: String,
    onOutline: (String) -> Unit,
    cuttingType: CuttingType,
    onCuttingType: (CuttingType) -> Unit,
    lengthText: String,
    onLengthText: (String) -> Unit,
    widthText: String,
    onWidthText: (String) -> Unit,
    depthPctText: String,
    onDepthPctText: (String) -> Unit,
    selectedGemIds: List<String>,
    onSelectedGemIds: (List<String>) -> Unit,
    onSendToForwardWeight: (CalibratedTransfer) -> Unit,
    onSendToParcel: (Double) -> Unit,
) {
    if (catalog == null) {
        Text("Loading comparison catalog…", style = MaterialTheme.typography.bodySmall)
        return
    }
    var cmpMethod by rememberSaveable { mutableStateOf(CalibratedComparisonMode.Published) }
    var gemPickerOpen by rememberSaveable { mutableStateOf(false) }

    // Two clearly differentiated comparison methods (Section 16)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CalibratedComparisonMode.entries.forEach { m ->
            FilterChip(selected = cmpMethod == m, onClick = { cmpMethod = m }, label = { Text(m.label) })
        }
    }
    Text(
        if (cmpMethod == CalibratedComparisonMode.Published)
            "Published commercial reference comparison for identical nominal dimensions."
        else
            "Scientific calculated comparison holding nominal L × W × D and cutting geometry constant while changing gemstone SG.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // Quick calibrated presets + shape/type controls
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            Triple("Oval 8×6", "Oval", "8" to "6"),
            Triple("Oval 7×5", "Oval", "7" to "5"),
            Triple("Emerald 7×5", "Octagon", "7" to "5"),
            Triple("Round 6 mm", "Round", "6" to "6"),
            Triple("Round 2.5 mm", "Round", "2.5" to "2.5"),
        ).forEach { (lbl, sh, dims) ->
            AssistChip(onClick = {
                onOutline(sh)
                onLengthText(dims.first)
                onWidthText(dims.second)
            }, label = { Text(lbl) })
        }
    }

    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Oval", "Round", "Octagon", "Cushion", "Square", "Pear", "Heart").forEach { sh ->
            FilterChip(
                selected = outline.equals(sh, true),
                onClick = {
                    onOutline(sh)
                    if (sh.equals("Round", true) || sh.equals("Square", true)) onWidthText(lengthText)
                },
                label = { Text(sh) },
            )
        }
    }
    ResponsiveChipFlow(horizontalSpacing = 8.dp) {
        FilterChip(selected = cuttingType == CuttingType.Faceted, onClick = {
            onCuttingType(CuttingType.Faceted); onDepthPctText("60")
        }, label = { NoWrapLabel("Faceted") })
        FilterChip(selected = cuttingType == CuttingType.Cabochon, onClick = {
            onCuttingType(CuttingType.Cabochon); onDepthPctText("50")
        }, label = { NoWrapLabel("Cabochon") })
    }

    val isRound = outline.equals("Round", true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = lengthText,
            onValueChange = {
                onLengthText(it)
                if (isRound) onWidthText(it)
            },
            singleLine = true,
            modifier = Modifier.weight(1f),
            label = { Text(if (isRound) "Diameter (mm)" else "Length (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        if (!isRound) {
            OutlinedTextField(
                value = widthText,
                onValueChange = onWidthText,
                singleLine = true,
                modifier = Modifier.weight(1f),
                label = { Text("Width (mm)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        if (cmpMethod == CalibratedComparisonMode.Calculated) {
            OutlinedTextField(
                value = depthPctText,
                onValueChange = onDepthPctText,
                singleLine = true,
                modifier = Modifier.weight(1f),
                label = { Text("Depth %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
    }

    // Material selection management
    val matWord = if (selectedGemIds.size == 1) "1 gemstone selected" else "${selectedGemIds.size} gemstones selected"
    AdaptiveHeaderActionRow(
        title = matWord,
        titleStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
    ) {
        TextButton(onClick = { gemPickerOpen = !gemPickerOpen }) {
            NoWrapLabel(if (gemPickerOpen) "Done selecting" else "Select gemstones")
        }
    }

    if (gemPickerOpen) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            catalog.gemstones.forEach { gem ->
                val picked = gem.id in selectedGemIds
                FilterChip(
                    selected = picked,
                    onClick = {
                        onSelectedGemIds(if (picked) selectedGemIds - gem.id else selectedGemIds + gem.id)
                    },
                    label = { Text(gem.name) },
                )
            }
        }
    }

    val l = parseWeightNumber(lengthText)
    val w = if (isRound) l else parseWeightNumber(widthText)
    val depthPct = parseWeightNumber(depthPctText)?.coerceIn(20.0, 120.0) ?: 60.0
    val estCut = when {
        cuttingType == CuttingType.Cabochon && outline.equals("Round", true) -> EstimatorCut.RoundCab
        cuttingType == CuttingType.Cabochon && outline.equals("Oval", true) -> EstimatorCut.OvalCab
        cuttingType == CuttingType.Cabochon -> null
        outline.equals("Round", true) -> EstimatorCut.Round
        outline.equals("Oval", true) -> EstimatorCut.Oval
        outline.equals("Octagon", true) -> EstimatorCut.Emerald
        outline.equals("Cushion", true) -> EstimatorCut.Cushion
        outline.equals("Square", true) -> EstimatorCut.SquareStep
        outline.equals("Pear", true) -> EstimatorCut.Pear
        outline.equals("Heart", true) -> EstimatorCut.Heart
        else -> null
    }

    if (l == null || w == null || l <= 0 || w <= 0) {
        Text("Enter positive millimeter dimensions to compare gemstones.", style = MaterialTheme.typography.bodySmall)
        return
    }
    val safeL = maxOf(l, w)
    val safeW = minOf(l, w)

    val rows = remember(catalog, selectedGemIds, outline, cuttingType, safeL, safeW, estCut, depthPct) {
        compareGemstonesAtGeometry(catalog, selectedGemIds, outline, cuttingType, safeL, safeW, estCut, depthPct)
    }
    val maxWeight = remember(rows, cmpMethod) {
        rows.mapNotNull { row ->
            if (cmpMethod == CalibratedComparisonMode.Published) row.publishedMax else row.calculated?.carats
        }.maxOrNull()?.coerceAtLeast(0.01) ?: 1.0
    }

    if (rows.isNotEmpty()) {
        val cmpSummary = buildString {
            appendLine("Calibrated Gemstone Comparison (${String.format(java.util.Locale.US, "%.2f", safeL)}×${String.format(java.util.Locale.US, "%.2f", safeW)} mm · $outline · ${cuttingType.label} · ${cmpMethod.label})")
            rows.forEach { row ->
                val wLabel = if (cmpMethod == CalibratedComparisonMode.Published) {
                    when {
                        row.publishedMin == null -> "No commercial reference"
                        row.publishedMax != null && row.publishedMax != row.publishedMin ->
                            "${formatCarats(row.publishedMin)}–${formatCarats(row.publishedMax)} ct"
                        else -> "${formatCarats(row.publishedMin)} ct"
                    }
                } else {
                    row.calculated?.let { "~${formatCarats(it.carats)} ct (Est.)" } ?: "Formula unavailable"
                }
                appendLine("- ${row.gemstone.name}: $wLabel")
            }
        }.trim()
        CopyValue(cmpSummary, "Copy Comparison")
    }

    rows.forEach { row ->
        val displayWeight = if (cmpMethod == CalibratedComparisonMode.Published) {
            when {
                row.publishedMin == null -> "No commercial reference"
                row.publishedMax != null && row.publishedMax != row.publishedMin ->
                    "${formatCarats(row.publishedMin)}–${formatCarats(row.publishedMax)} ct"
                else -> "${formatCarats(row.publishedMin)} ct"
            }
        } else {
            row.calculated?.let { "~${formatCarats(it.carats)} ct (Est.)" } ?: "Formula unavailable"
        }
        val barValue = if (cmpMethod == CalibratedComparisonMode.Published) row.publishedMax else row.calculated?.carats
        val ratio = ((barValue ?: 0.0) / maxWeight).toFloat().coerceIn(0f, 1f)

        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.gemstone.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            buildList {
                                row.gemstone.representativeSg?.let { add("SG ${decimal(it, 2)}") }
                                if (row.gemstone.originKind != "Natural") add(row.gemstone.originKind)
                                if (cmpMethod == CalibratedComparisonMode.Published && row.conflictFlag) add("References differ")
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(displayWeight, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    ContextualSourceInfoIcon(references = row.sourceRefs)
                }
                if (barValue != null && barValue > 0.0) {
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                    )
                }
                val actionCt = if (cmpMethod == CalibratedComparisonMode.Published) row.publishedMin else row.calculated?.carats
                if (actionCt != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.calculated?.let { c ->
                            TextButton(
                                onClick = {
                                    onSendToForwardWeight(
                                        CalibratedTransfer(
                                            gemstoneName = row.gemstone.name,
                                            estimatorCut = c.cut,
                                            lengthMm = safeL,
                                            widthMm = safeW,
                                            depthMm = c.depthMm,
                                            carats = actionCt,
                                            cabochon = cuttingType == CuttingType.Cabochon,
                                            summaryLabel = "${row.gemstone.name} ${formatMm(safeL)}×${formatMm(safeW)} mm",
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(0.dp),
                            ) { Text("Estimate") }
                        }
                        TextButton(
                            onClick = { onSendToParcel(actionCt) },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text("Parcel") }
                    }
                }
            }
        }
    }

    Text(
        "Real gemstones may differ in depth percentage, pavilion bulge, girdle thickness and cutting proportions even at identical nominal millimeter dimensions.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
