package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal enum class JewelerLabTab(val label: String, val categoryKey: String) {
    PreciousMetals("Precious Metals", "Precious Metals"),
    Bracelets("Bracelets & Bangles", "Bracelets & Bangles"),
    Necklaces("Necklaces & Chains", "Necklaces & Chains"),
    Earrings("Earrings", "Earrings"),
    Rings("Rings & Settings", "Rings & Settings"),
    Manufacturing("Manufacturing", "Manufacturing"),
    Plating("Plating & Surface", "Plating & Surface Treatments"),
    Reference("Scientific Reference", "Reference"),
}

private fun pmRefs(dataset: PreciousMetalsDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = s.tier.replace("_", " ").replaceFirstChar(Char::uppercase),
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreciousMetalsLabScreen(
    initialQuery: String = "",
    homePinnedIds: Set<String> = emptySet(),
    onToggleHomePin: (String) -> Unit = {},
    onOpenRingSize: () -> Unit = {},
    onOpenWeightEstimator: () -> Unit = {},
    onOpenCalibrated: () -> Unit = {},
    onOpenParcel: () -> Unit = {},
    onOpenPearlLab: () -> Unit = {},
    onOpenUnits: () -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { PreciousMetalsStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(JewelerLabTab.PreciousMetals) }
    var selectedCalcId by rememberSaveable { mutableStateOf("pm_value") }
    var history by remember { mutableStateOf(PreciousMetalsStore.loadHistory(context)) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim().lowercase()
        if (q.isEmpty()) return@LaunchedEffect
        val directId = dataset.calculators.firstOrNull { q.contains("calc:${it.id}") }?.id
        if (directId != null) {
            selectedCalcId = directId
            val meta = dataset.calculators.first { it.id == directId }
            activeTab = JewelerLabTab.entries.firstOrNull { it.categoryKey == meta.category } ?: JewelerLabTab.PreciousMetals
            return@LaunchedEffect
        }
        when {
            listOf("rhodium", "plating", "coating thickness", "electroplat", "faraday", "current density", "vermeil", "micron").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Plating
                selectedCalcId = when {
                    q.contains("time") || q.contains("faraday") -> "pl_deposition_time"
                    q.contains("current") -> "pl_current_density"
                    q.contains("area") -> "pl_surface_area"
                    q.contains("cost") -> "pl_material_cost"
                    q.contains("qty") || q.contains("quantity") -> "pl_metal_qty"
                    else -> "pl_thickness_conv"
                }
            }
            listOf("wax", "casting", "shrinkage", "wire", "gauge", "awg", "swg", "sheet", "tube", "jump ring", "markup", "margin", "pricing", "material cost").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Manufacturing
                selectedCalcId = when {
                    q.contains("wax") -> "mf_wax_to_metal"
                    q.contains("shrink") -> "mf_casting_shrink"
                    q.contains("yield") -> "mf_casting_yield"
                    q.contains("gauge") || q.contains("awg") || q.contains("swg") -> "mf_wire_gauge"
                    q.contains("wire") -> "mf_wire_weight"
                    q.contains("sheet") -> "mf_sheet_weight"
                    q.contains("tube") -> "mf_tube_weight"
                    q.contains("jump") -> "mf_jump_ring"
                    q.contains("markup") || q.contains("margin") || q.contains("pricing") -> "mf_jewelry_pricing"
                    q.contains("cost") -> "mf_material_cost"
                    else -> "mf_metal_volume"
                }
            }
            listOf("eternity", "halo", "pave", "pavé", "channel", "bezel", "ring band", "platinum ring", "ring resize", "ring weight").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Rings
                selectedCalcId = when {
                    q.contains("half") -> "rg_half_eternity"
                    q.contains("eternity") -> "rg_eternity"
                    q.contains("halo") -> "rg_halo"
                    q.contains("pave") || q.contains("pavé") -> "rg_pave"
                    q.contains("channel") -> "rg_channel"
                    q.contains("bezel") -> "rg_bezel"
                    q.contains("resiz") -> "rg_resize"
                    else -> "rg_band_weight"
                }
            }
            listOf("bangle", "tennis bracelet", "bracelet", "beaded bracelet").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Bracelets
                selectedCalcId = when {
                    q.contains("tennis") -> "br_tennis"
                    q.contains("hollow") || q.contains("bangle weight") -> "br_bangle_weight"
                    q.contains("bangle") -> "br_bangle_size"
                    q.contains("link") -> "br_link"
                    q.contains("resiz") -> "br_resize"
                    q.contains("bead") -> "br_beaded"
                    else -> "br_size_conv"
                }
            }
            listOf("necklace", "chain", "riviere", "rivière", "bead strand", "multi-strand", "graduated").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Necklaces
                selectedCalcId = when {
                    q.contains("multi") -> "nk_multi_strand"
                    q.contains("bead") -> "nk_bead_strand"
                    q.contains("riviere") || q.contains("rivière") || q.contains("diamond necklace") -> "nk_diamond_riviere"
                    q.contains("graduated") -> "nk_graduated_layout"
                    q.contains("chain weight") -> "nk_chain_weight"
                    q.contains("chain") -> "nk_chain_len_wt"
                    q.contains("resiz") -> "nk_resize"
                    else -> "nk_length_ref"
                }
            }
            listOf("earring", "stud", "hoop", "inside-out", "inside out").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Earrings
                selectedCalcId = when {
                    q.contains("inside") -> "er_inside_out_hoop"
                    q.contains("hoop") -> "er_hoop_weight"
                    q.contains("match") -> "er_matching_assist"
                    q.contains("pair") -> "er_pair_calc"
                    else -> "er_diamond_stud"
                }
            }
            listOf("reference", "alloy", "electrum", "pinchbeck", "zolotnik", "loth", "xrf", "fire assay", "purity stamp", "silver-topped", "platinum-topped").any { q.contains(it) } -> {
                activeTab = JewelerLabTab.Reference
            }
            else -> {
                activeTab = JewelerLabTab.PreciousMetals
                selectedCalcId = when {
                    q.contains("18k") && q.contains("14k") || q.contains("dilut") -> "pm_alloy_dilution"
                    q.contains("enrich") -> "pm_alloy_enrichment"
                    q.contains("mixed") -> "pm_mixed_karat"
                    q.contains("fineness") || q.contains("karat") -> "pm_karat_fineness"
                    q.contains("solder") -> "pm_solder_comp"
                    q.contains("refin") -> "pm_refining_return"
                    q.contains("scrap") -> "pm_scrap_parcel"
                    q.contains("offer") -> "pm_purchase_offer"
                    q.contains("net metal") -> "pm_net_weight"
                    q.contains("replace") -> "pm_replacement"
                    q.contains("density") -> "pm_density_est"
                    else -> "pm_value"
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 10.dp) {
            JewelerLabTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = {
                        activeTab = tab
                        if (tab != JewelerLabTab.Reference) {
                            val firstInCat = dataset.calculators.firstOrNull { it.category == tab.categoryKey }
                            if (firstInCat != null && dataset.calculators.none { it.id == selectedCalcId && it.category == tab.categoryKey }) {
                                selectedCalcId = firstInCat.id
                            }
                        }
                    },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        if (activeTab == JewelerLabTab.Reference) {
            PreciousMetalReferenceTab(
                dataset = dataset,
                history = history,
                onDeleteHistory = { id -> history = PreciousMetalsStore.deleteHistory(context, id) },
                onOpenCalc = { calcId ->
                    val meta = dataset.calculators.firstOrNull { it.id == calcId }
                    if (meta != null) {
                        activeTab = JewelerLabTab.entries.firstOrNull { it.categoryKey == meta.category } ?: JewelerLabTab.PreciousMetals
                        selectedCalcId = calcId
                    }
                },
            )
        } else {
            val catCalcs = remember(dataset, activeTab) { dataset.calculators.filter { it.category == activeTab.categoryKey } }
            val activeCalc = catCalcs.firstOrNull { it.id == selectedCalcId } ?: catCalcs.first()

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
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${activeTab.label} (${catCalcs.size} Calculators)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "#${activeCalc.num} · ${activeCalc.name} · ${activeCalc.kind}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            val calcPinId = remember(activeCalc.id) { featureIdForJewelerCalc(activeCalc.id) }
                            PinToggleIconButton(
                                isPinned = calcPinId in homePinnedIds,
                                label = activeCalc.name,
                                onToggle = { onToggleHomePin(calcPinId) },
                            )
                            ContextualSourceInfoIcon(pmRefs(dataset))
                        }
                    }
                }

                // Selector chips for every calculator in the current category
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        catCalcs.forEach { meta ->
                            FilterChip(
                                selected = activeCalc.id == meta.id,
                                onClick = {
                                    selectedCalcId = meta.id
                                    savedBanner = null
                                },
                                label = { Text("#${meta.num} ${meta.name.removeSuffix(" Calculator").removeSuffix(" Estimator")}") },
                            )
                        }
                    }
                }

                if (savedBanner != null) {
                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        ) {
                            Text(savedBanner!!, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item(key = activeCalc.id) {
                    JewelerCalculatorWorkspace(
                        calcId = activeCalc.id,
                        dataset = dataset,
                        onSaveResult = { res ->
                            val item = SavedJewelerCalculation(
                                id = "calc_${System.currentTimeMillis()}",
                                calcId = res.calcId,
                                title = res.title,
                                headline = res.primaryHeadline,
                                summary = res.toCopyText(),
                            )
                            history = PreciousMetalsStore.saveHistory(context, item)
                            savedBanner = "Saved '${res.title}' to offline calculation history (${history.size} saved)."
                        },
                        onOpenRingSize = onOpenRingSize,
                        onOpenWeightEstimator = onOpenWeightEstimator,
                        onOpenCalibrated = onOpenCalibrated,
                        onOpenParcel = onOpenParcel,
                        onOpenPearlLab = onOpenPearlLab,
                        onOpenUnits = onOpenUnits,
                    )
                }
            }
        }
    }
}

@Composable
internal fun JewelerResultPanel(
    result: JewelerCalcResult?,
    errorHint: String = "Enter valid positive dimensions / values to calculate.",
    onSave: (JewelerCalcResult) -> Unit,
) {
    if (result == null) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Text(errorHint, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(result.classification, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(result.primaryHeadline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (result.diagramType != CalcDiagramType.None) {
                JewelerTechnicalDiagram(result)
            }
            HorizontalDivider(Modifier.padding(vertical = 2.dp))
            result.metrics.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.46f))
                    Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.54f))
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 2.dp))
            Text("Formula: ${result.formulaUsed}", style = MaterialTheme.typography.labelSmall)
            result.assumptions.forEach { a ->
                Text("• Assumption: $a", style = MaterialTheme.typography.bodySmall)
            }
            result.limitations.forEach { l ->
                Text("⚠ Limitation: $l", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            ResponsiveActionRow {
                Button(
                    onClick = { onSave(result) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel("Save to History") }
                CopyValue(value = result.toCopyText(), label = "Copy Result")
                TransferToSharedRecordButton(buttonLabel = "Transfer to Record") { itemId, compId ->
                    CalculationTransferAdapter.preciousMetalsEvent(
                        itemId = itemId,
                        componentId = compId,
                        calculatorId = result.calcId,
                        calculatorTitle = result.title,
                        inputsSummary = mapOf("formula" to result.formulaUsed),
                        primaryOutput = result.primaryHeadline,
                        units = result.classification,
                    )
                }
            }
        }
    }
}

@Composable
private fun JewelerTechnicalDiagram(result: JewelerCalcResult) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
            .padding(8.dp)
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .semantics { contentDescription = "Technical diagram: ${result.diagramLabel}" }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val stroke = Stroke(2.dp.toPx())
            when (result.diagramType) {
                CalcDiagramType.AlloyBar -> {
                    val pureFrac = (result.diagramParamA / 100.0).toFloat().coerceIn(0f, 1f)
                    val barW = w * 0.86f
                    val barH = 34.dp.toPx()
                    val left = (w - barW) / 2f
                    val top = cy - barH / 2f
                    drawRect(Color(0xFFD4AF37), Offset(left, top), Size(barW * pureFrac, barH))
                    drawRect(Color(0xFF90A4AE), Offset(left + barW * pureFrac, top), Size(barW * (1f - pureFrac), barH))
                    drawRect(outline, Offset(left, top), Size(barW, barH), style = stroke)
                }
                CalcDiagramType.RingProfile -> {
                    val bw = (result.diagramParamA.toFloat().coerceIn(1.5f, 12f) / 12f) * w * 0.45f
                    val bt = (result.diagramParamB.toFloat().coerceIn(0.8f, 4.5f) / 4.5f) * h * 0.65f
                    val k = result.diagramParamC
                    if (k >= 0.98) {
                        drawRect(primary.copy(alpha = 0.25f), Offset(cx - bw / 2f, cy - bt / 2f), Size(bw, bt))
                        drawRect(primary, Offset(cx - bw / 2f, cy - bt / 2f), Size(bw, bt), style = stroke)
                    } else if (k <= 0.60) {
                        val p = Path().apply {
                            moveTo(cx - bw / 2f, cy + bt / 2f)
                            lineTo(cx, cy - bt / 2f)
                            lineTo(cx + bw / 2f, cy + bt / 2f)
                            close()
                        }
                        drawPath(p, primary.copy(alpha = 0.25f))
                        drawPath(p, primary, style = stroke)
                    } else {
                        drawOval(primary.copy(alpha = 0.25f), Offset(cx - bw / 2f, cy - bt / 2f), Size(bw, bt))
                        drawOval(primary, Offset(cx - bw / 2f, cy - bt / 2f), Size(bw, bt), style = stroke)
                    }
                }
                CalcDiagramType.StoneCircle -> {
                    val count = result.diagramParamA.toInt().coerceIn(4, 48)
                    val deg = result.diagramParamB.toFloat().coerceIn(90f, 360f)
                    val ringR = min(w, h) * 0.38f
                    drawCircle(outline, ringR, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                    val startDeg = -90f - deg / 2f
                    val step = if (deg >= 359f) 360f / count else deg / maxOf(1, count - 1)
                    val stoneR = (2f * PI.toFloat() * ringR / maxOf(12, count) * 0.36f).coerceIn(3f, 8f)
                    for (i in 0 until count) {
                        val rad = ((startDeg + i * step) * PI / 180.0).toFloat()
                        val sx = cx + cos(rad) * ringR
                        val sy = cy + sin(rad) * ringR
                        drawCircle(tertiary.copy(alpha = 0.35f), stoneR, Offset(sx, sy))
                        drawCircle(primary, stoneR, Offset(sx, sy), style = Stroke(1.3.dp.toPx()))
                    }
                }
                CalcDiagramType.BangleProfile -> {
                    val rOut = min(w, h) * 0.36f
                    val hollow = result.diagramParamC > 0.0
                    drawCircle(primary.copy(alpha = 0.22f), rOut, Offset(cx, cy))
                    drawCircle(primary, rOut, Offset(cx, cy), style = stroke)
                    if (hollow) {
                        val wallFrac = (result.diagramParamC / maxOf(1.0, result.diagramParamA)).toFloat().coerceIn(0.08f, 0.4f)
                        val rIn = rOut * (1f - 2f * wallFrac).coerceIn(0.25f, 0.85f)
                        drawCircle(Color.White, rIn, Offset(cx, cy))
                        drawCircle(outline, rIn, Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
                    }
                }
                CalcDiagramType.ChainLayout -> {
                    val n = result.diagramParamA.toInt().coerceIn(5, 21)
                    val maxR = min(h * 0.28f, (w * 0.82f) / (n * 2.2f))
                    val endRatio = if (result.diagramParamB > 0 && result.diagramParamC > 0) (result.diagramParamC / result.diagramParamB).toFloat().coerceIn(0.35f, 1.0f) else 1.0f
                    val span = w * 0.84f
                    val startX = (w - span) / 2f
                    drawLine(outline, Offset(startX, cy), Offset(startX + span, cy), 1.2.dp.toPx())
                    val mid = (n - 1) / 2f
                    for (i in 0 until n) {
                        val t = if (mid == 0f) 1f else 1f - (kotlin.math.abs(i - mid) / mid)
                        val r = maxR * (endRatio + (1f - endRatio) * t)
                        val x = startX + (i.toFloat() / maxOf(1, n - 1)) * span
                        drawCircle(tertiary.copy(alpha = 0.32f), r, Offset(x, cy))
                        drawCircle(primary, r, Offset(x, cy), style = Stroke(1.4.dp.toPx()))
                    }
                }
                CalcDiagramType.WireCrossSection -> {
                    val r = min(w, h) * 0.32f
                    drawCircle(primary.copy(alpha = 0.22f), r, Offset(cx, cy))
                    drawCircle(primary, r, Offset(cx, cy), style = stroke)
                }
                CalcDiagramType.PlatingFilm -> {
                    val baseH = h * 0.45f
                    val filmH = (result.diagramParamA.toFloat().coerceIn(0.1f, 5f) / 5f * h * 0.24f).coerceAtLeast(6.dp.toPx())
                    val left = w * 0.12f
                    val bw = w * 0.76f
                    drawRect(Color(0xFFB0BEC5), Offset(left, cy), Size(bw, baseH * 0.7f))
                    drawRect(Color(0xFFD4AF37), Offset(left, cy - filmH), Size(bw, filmH))
                    drawRect(outline, Offset(left, cy - filmH), Size(bw, filmH + baseH * 0.7f), style = stroke)
                }
                CalcDiagramType.None -> Unit
            }
        }
        if (result.diagramLabel.isNotBlank()) {
            Text(
                result.diagramLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
internal fun NumInput(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreciousMetalReferenceTab(
    dataset: PreciousMetalsDataset,
    history: List<SavedJewelerCalculation>,
    onDeleteHistory: (String) -> Unit,
    onOpenCalc: (String) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var family by rememberSaveable { mutableStateOf("All") }
    val families = listOf("All", "Gold", "Silver", "Platinum", "Palladium", "Historical", "Bimetallic")
    val filteredAlloys = remember(dataset, search, family) {
        PreciousMetalsEngine.filterAlloys(dataset, search, family)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Precious Metals & Metallurgy Scientific Reference", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${dataset.alloys.size} documented alloys & bimetallics · 4 fineness systems · compact purity stamp table (no hallmark image recognition DB).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    ContextualSourceInfoIcon(pmRefs(dataset))
                }
            }
        }

        // Saved History Card
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Calculation History (${history.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (history.isEmpty()) {
                        Text("Tap 'Save to History' in any of the 60 calculators to store results locally offline.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        history.take(8).forEach { h ->
                            AdaptiveStatusActionBlock(
                                statusText = h.title,
                                supportingText = h.headline,
                                statusStyle = MaterialTheme.typography.bodyMedium,
                            ) {
                                TextButton(onClick = { onOpenCalc(h.calcId) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Open") }
                                CopyValue(value = h.summary, label = "Copy")
                                TextButton(onClick = { onDeleteHistory(h.id) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Delete") }
                            }
                        }
                    }
                }
            }
        }

        // Alloy Search & Filter
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search alloys, densities, Pt950, Argentium, Electrum, Pinchbeck...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                families.forEach { fam ->
                    FilterChip(selected = family == fam, onClick = { family = fam }, label = { Text(fam) })
                }
            }
        }

        items(filteredAlloys, key = { it.id }) { a ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("ρ ${PreciousMetalsEngine.fmt(a.density, 2)} g/cm³", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("${a.family} · ${a.composition}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text("Melt: ${a.meltingRangeC} · Hardness: ${a.hardnessHv} · Color: ${a.color}", style = MaterialTheme.typography.bodySmall)
                    Text(a.properties, style = MaterialTheme.typography.bodySmall)
                    Text("Tarnish/Oxidation: ${a.tarnish}", style = MaterialTheme.typography.bodySmall)
                    Text("Testing: ${a.testing}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Fineness Systems
        item {
            Text("International & Historical Fineness Systems", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(dataset.finenessSystems, key = { it.id }) { fs ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${fs.system} (${fs.base})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(fs.examples, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(fs.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Compact Textual Purity Stamp Reference
        item {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Compact Numerical Purity Stamp Reference", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("IMPORTANT: A purity stamp NEVER proves actual metal composition. Counterfeit, plated, and mis-stamped items are common. Always verify with XRF, SG, or assay.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(dataset.purityStamps, key = { it.stamp }) { st ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${st.stamp} — ${st.metal} (${st.nominal})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Text(st.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Testing & Layered Constructions
        item {
            Text("Assay, Testing Limitations & Layered Constructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(dataset.testingMethods, key = { it.id }) { tm ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${tm.name} (${tm.type})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Strengths: ${tm.strengths}", style = MaterialTheme.typography.bodySmall)
                    Text("Limitations: ${tm.limitations}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
