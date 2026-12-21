package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.visualizer.DualIlluminantColorChangePanel
import com.roshanravan.mineralatlas.visualizer.PolarizedPleochroismDialPanel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class OriginsTab(val label: String) {
    Deposits("Gemstone Origins"),
    Compare("Compare Deposits"),
    Phenomena("Optical Phenomena"),
    Provenance("Provenance Audit"),
}

private fun originRefs(dataset: OriginsPhenomenaDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = if (s.tier == "owner_original") "Original publication by Farshid Roshanravan" else "Verified gemological geology & optical physics reference",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OriginsPhenomenaScreen(
    initialQuery: String = "",
    onOpenEncyclopedia: (String) -> Unit = {},
    onOpenTradeColor: (String) -> Unit = {},
    onOpenKnowledgeMap: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { OriginsPhenomenaStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(OriginsTab.Deposits) }
    var depQuery by rememberSaveable { mutableStateOf("") }
    var gemFilter by rememberSaveable { mutableStateOf("All") }
    var geoFilter by rememberSaveable { mutableStateOf("All") }
    var compareIds by remember { mutableStateOf(listOf("org_mogok_ruby", "org_montepuez_ruby", "org_thai_cambodia_ruby")) }

    var phQuery by rememberSaveable { mutableStateOf("") }
    var subjectLabel by rememberSaveable { mutableStateOf("") }
    var checkedProvIds by remember { mutableStateOf(setOf<String>()) }
    var copiedAudit by remember { mutableStateOf(false) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:phenomena", ignoreCase = true) ||
                listOf("asterism", "chatoyancy", "cat's eye", "color change", "adularescence", "labradorescence", "aventurescence", "tenebrescence", "play of color", "phenomena", "schiller").any { q.contains(it, true) } -> {
                activeTab = OriginsTab.Phenomena
                if (!q.startsWith("subtool:", true)) phQuery = q
            }
            q.startsWith("subtool:provenance", ignoreCase = true) || q.contains("provenance", true) || q.contains("paperwork", true) -> {
                activeTab = OriginsTab.Provenance
            }
            q.startsWith("subtool:compare", ignoreCase = true) || q.contains(" vs ", true) -> {
                activeTab = OriginsTab.Compare
            }
            else -> {
                depQuery = q
                activeTab = OriginsTab.Deposits
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            OriginsTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            OriginsTab.Deposits -> {
                val gemChips = listOf("All", "Ruby", "Sapphire", "Emerald", "Paraíba", "Spinel", "Garnet", "Opal", "Jadeite", "Diamond", "Alexandrite")
                val geoChips = listOf("All", "Marble", "Basalt", "Pegmatite", "Hydrothermal", "Metamorphic", "Alluvial")
                val filtered = remember(dataset, depQuery, gemFilter, geoFilter) {
                    OriginsPhenomenaEngine.filterDeposits(dataset, depQuery, gemFilter, geoFilter)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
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
                                    Text("Origin Determination Guardrail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(OriginsPhenomenaEngine.ORIGIN_GUARDRAIL, style = MaterialTheme.typography.bodySmall)
                                }
                                ContextualSourceInfoIcon(originRefs(dataset))
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = depQuery,
                            onValueChange = { depQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Mogok, Kashmir, Muzo, Montepuez, Kafubu, Nishapur...") },
                        )
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            gemChips.forEach { g ->
                                FilterChip(selected = gemFilter == g, onClick = { gemFilter = g }, label = { Text(g) })
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            geoChips.forEach { geo ->
                                FilterChip(selected = geoFilter == geo, onClick = { geoFilter = geo }, label = { Text(geo) })
                            }
                        }
                    }
                    item {
                        Text("${filtered.size} of ${dataset.deposits.size} documented gemstone deposits", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    items(filtered, key = { it.id }) { dep ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${dep.name} — ${dep.country}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${dep.primaryGems.joinToString()} · ${dep.geology}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Diagnostic Inclusions: ${dep.inclusions}", style = MaterialTheme.typography.bodySmall)
                                Text("Trace Chemistry: ${dep.chemistry}", style = MaterialTheme.typography.bodySmall)
                                Text("Optical / UV: ${dep.opticalUv}", style = MaterialTheme.typography.bodySmall)
                                Text("Origin Limitations: ${dep.limitations}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            OriginsTab.Compare -> {
                val selectedDeposits = remember(dataset, compareIds) { compareIds.mapNotNull { dataset.depositsById[it] } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text("Curated Origin Comparison Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dataset.depositComparisonPresets.forEach { preset ->
                                FilterChip(
                                    selected = compareIds == preset.depositIds,
                                    onClick = { compareIds = preset.depositIds },
                                    label = { Text(preset.title) },
                                )
                            }
                        }
                    }
                    val dimensions = listOf(
                        "Geological Host Environment" to { d: GemstoneDepositProfile -> d.geology },
                        "Diagnostic Inclusion Suite" to { d: GemstoneDepositProfile -> d.inclusions },
                        "Trace-Element Chemistry" to { d: GemstoneDepositProfile -> d.chemistry },
                        "Optical & UV Behavior" to { d: GemstoneDepositProfile -> d.opticalUv },
                        "Overlaps & Lab Limitations" to { d: GemstoneDepositProfile -> d.limitations },
                    )
                    items(dimensions) { (label, extractor) ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                selectedDeposits.forEach { d ->
                                    Column(Modifier.padding(vertical = 2.dp)) {
                                        Text("${d.name} (${d.country})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(extractor(d), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OriginsTab.Phenomena -> {
                val filtered = remember(dataset, phQuery) { OriginsPhenomenaEngine.filterPhenomena(dataset, phQuery) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = phQuery,
                            onValueChange = { phQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Asterism, Chatoyancy, Color Change, Play-of-Color, Adularescence...") },
                        )
                    }
                    if (phQuery.isBlank() || phQuery.contains("color", true) || phQuery.contains("alexandrite", true) || phQuery.contains("change", true)) {
                        item { DualIlluminantColorChangePanel() }
                    }
                    if (phQuery.isBlank() || phQuery.contains("pleochro", true) || phQuery.contains("dichro", true) || phQuery.contains("tanzanite", true)) {
                        item { PolarizedPleochroismDialPanel() }
                    }
                    items(filtered, key = { it.id }) { ph ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PhenomenonCanvasDiagram(ph.diagramKey, Modifier.size(72.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(ph.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Classic Gems: ${ph.classicGems.take(4).joinToString()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Text("Physical Mechanism: ${ph.mechanism}", style = MaterialTheme.typography.bodySmall)
                                Text("Structural Cause: ${ph.structuralCause}", style = MaterialTheme.typography.bodySmall)
                                Text("Cutting & Orientation: ${ph.cuttingRequirement}", style = MaterialTheme.typography.bodySmall)
                                Text("Viewing Light Protocol: ${ph.viewingProtocol}", style = MaterialTheme.typography.bodySmall)
                                Text("Bench Caution: ${ph.caution}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            OriginsTab.Provenance -> {
                val summaryText = remember(dataset, subjectLabel, checkedProvIds) {
                    OriginsPhenomenaEngine.buildProvenanceAuditSummary(dataset, subjectLabel, checkedProvIds)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Power of Provenance — Paperwork & Origin Audit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Structured offline checklist grounded in Farshid Roshanravan's Power of Provenance framework.", style = MaterialTheme.typography.bodySmall)
                                ResponsiveChipFlow(horizontalSpacing = 8.dp) {
                                    AssistChip(onClick = { onOpenKnowledgeMap("kmap_power_of_provenance_story_origin_paperwork_that_move_prices") }, label = { NoWrapLabel("Provenance Mind Map") })
                                    AssistChip(onClick = { onOpenTradeColor("Kashmir Blue") }, label = { NoWrapLabel("Origin vs. Color Rules") })
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = subjectLabel,
                            onValueChange = { subjectLabel = it; copiedAudit = false },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Stone / Jewelry Reference (e.g., 3.12 ct Unheated Cushion Sapphire)") },
                        )
                    }
                    items(dataset.provenanceChecklist, key = { it.id }) { item ->
                        val checked = item.id in checkedProvIds
                        OutlinedCard(
                            onClick = {
                                copiedAudit = false
                                checkedProvIds = if (checked) checkedProvIds - item.id else checkedProvIds + item.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = if (checked) CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.outlinedCardColors(),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    copiedAudit = false
                                    checkedProvIds = if (it) checkedProvIds + item.id else checkedProvIds - item.id
                                })
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        ResponsiveActionRow {
                            FilledTonalButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Provenance Audit", summaryText))
                                    copiedAudit = true
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                NoWrapLabel(if (copiedAudit) "Audit Summary Copied" else "Copy Audit Summary (${checkedProvIds.size}/${dataset.provenanceChecklist.size})")
                            }
                            TextButton(onClick = { checkedProvIds = emptySet(); copiedAudit = false }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Reset") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhenomenonCanvasDiagram(diagramKey: String, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier) {
        val r = size.minDimension * 0.44f
        val c = center
        drawCircle(color = surfaceVariant, radius = r, center = c)
        drawCircle(color = primary.copy(alpha = 0.55f), radius = r, center = c, style = Stroke(2.dp.toPx()))
        when (diagramKey) {
            "asterism" -> {
                for (deg in listOf(0.0, 60.0, 120.0)) {
                    val rad = deg * PI / 180.0
                    val dx = (cos(rad) * r * 0.86f).toFloat()
                    val dy = (sin(rad) * r * 0.86f).toFloat()
                    drawLine(Color(0xFFFFF8E1), Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                }
                drawCircle(Color.White, radius = r * 0.14f, center = c)
            }
            "chatoyancy" -> {
                drawCircle(Color(0xFF8D6E33), radius = r * 0.92f, center = c)
                drawLine(Color(0xFFFFF9C4), Offset(c.x, c.y - r * 0.88f), Offset(c.x, c.y + r * 0.88f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            }
            "color_change" -> {
                drawCircle(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF1B8A5A), Color(0xFF8E24AA), Color(0xFFC62828))),
                    radius = r * 0.88f,
                    center = c,
                )
            }
            "play_of_color" -> {
                drawCircle(Color(0xFF1A237E), radius = r * 0.9f, center = c)
                val flashes = listOf(
                    Offset(-0.35f, -0.25f) to Color(0xFF00E676),
                    Offset(0.28f, -0.30f) to Color(0xFFFF5252),
                    Offset(-0.12f, 0.25f) to Color(0xFF40C4FF),
                    Offset(0.35f, 0.22f) to Color(0xFFFFD740),
                )
                flashes.forEach { (rel, col) ->
                    drawCircle(col, radius = r * 0.22f, center = Offset(c.x + rel.x * r, c.y + rel.y * r))
                }
            }
            "adularescence", "labradorescence" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF80D8FF), Color(0xFF283593)), center = Offset(c.x - r * 0.2f, c.y - r * 0.2f), radius = r * 1.1f),
                    radius = r * 0.9f,
                    center = c,
                )
            }
            "dispersion" -> {
                val rainbow = listOf(Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA))
                rainbow.forEachIndexed { idx, col ->
                    val ang = (-35.0 + idx * 14.0) * PI / 180.0
                    drawLine(col, Offset(c.x - r * 0.7f, c.y), Offset(c.x + (cos(ang) * r * 0.85f).toFloat(), c.y + (sin(ang) * r * 0.85f).toFloat()), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            "pleochroism" -> {
                drawCircle(Color(0xFF2E7D32), radius = r * 0.48f, center = Offset(c.x - r * 0.22f, c.y))
                drawCircle(Color(0xFFD84315).copy(alpha = 0.82f), radius = r * 0.48f, center = Offset(c.x + r * 0.22f, c.y))
            }
            else -> {
                drawCircle(
                    brush = Brush.linearGradient(listOf(primary.copy(alpha = 0.35f), tertiary.copy(alpha = 0.75f))),
                    radius = r * 0.82f,
                    center = c,
                )
                drawCircle(Color.White.copy(alpha = 0.65f), radius = r * 0.22f, center = Offset(c.x - r * 0.25f, c.y - r * 0.25f))
            }
        }
    }
}
