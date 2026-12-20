package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class Lab(val title: String, val detail: String, val glyph: ScienceGlyph) {
    Diamond("Diamond proportions", "Round-brilliant geometry", ScienceGlyph.Diamond),
    ColorLab("Colored gemstones", "Hue, tone and saturation", ScienceGlyph.Color),
    Spectrum("Spectroscopy", "Absorption and transmission", ScienceGlyph.Spectrum),
    Inclusions("Inclusion plotting", "Map observed features", ScienceGlyph.Inclusion),
    Treatment("Treatments and disclosure", "Search evidence and reporting notes", ScienceGlyph.Treatment)
}

@Composable
internal fun GemologyHome(
    pins: List<Toolkit>,
    onPins: (List<Toolkit>) -> Unit,
    homePinnedIds: Set<String> = emptySet(),
    onToggleHomePin: (String) -> Unit = {},
    openAtlas: () -> Unit,
    openMineralogy: () -> Unit = {},
    openIdentify: () -> Unit,
    openTool: (Toolkit) -> Unit,
    onSearch: () -> Unit = {},
) {
    @Composable
    fun ToolPinAction(tool: Toolkit) {
        val fid = remember(tool) { featureIdForToolkit(tool) }
        PinToggleIconButton(
            isPinned = fid in homePinnedIds,
            label = tool.label,
            onToggle = { onToggleHomePin(fid) },
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UniversalSearchBarTrigger(
            placeholder = "Search laboratories, tools, gems & terms...",
            onClick = onSearch,
        )
        PinnedTools(PinSurface.Gemology, pins, onPins, openTool)
        ElevatedCard(onClick = openAtlas, modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            ListItem(headlineContent = { Text("Gem Property Atlas", style = MaterialTheme.typography.titleLarge) },
                supportingContent = { Text("Search and compare gemstone optical & physical properties") },
                leadingContent = { ScienceIcon(ScienceGlyph.Crystal, Modifier.size(44.dp)) },
                trailingContent = {
                    PinToggleIconButton(
                        isPinned = "ref.gem_atlas" in homePinnedIds,
                        label = "Gem Property Atlas",
                        onToggle = { onToggleHomePin("ref.gem_atlas") },
                    )
                },
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent))
        }
        OutlinedCard(onClick = openMineralogy, modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Mineralogy") },
                supportingContent = { Text("Mineral Encyclopedia · Browse species, chemical formulas, crystallography & specimen photos") },
                leadingContent = { ScienceIcon(ScienceGlyph.Crystal, Modifier.size(30.dp)) },
                trailingContent = {
                    PinToggleIconButton(
                        isPinned = "ref.mineralogy" in homePinnedIds,
                        label = "Mineralogy",
                        onToggle = { onToggleHomePin("ref.mineralogy") },
                    )
                },
            )
        }
        OutlinedCard(onClick = openIdentify, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Gemstone Identification") },
                supportingContent = { Text("Match measured properties against the mineral catalog") },
                leadingContent = { ScienceIcon(ScienceGlyph.Lens, Modifier.size(30.dp)) },
                trailingContent = {
                    PinToggleIconButton(
                        isPinned = "identify.gemology" in homePinnedIds,
                        label = "Gemstone Identification",
                        onToggle = { onToggleHomePin("identify.gemology") },
                    )
                })
        }
        OutlinedCard(onClick = { openTool(Toolkit.Glossary) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text(Toolkit.Glossary.label) },
                leadingContent = { ScienceIcon(ScienceGlyph.Book, Modifier.size(24.dp)) },
                trailingContent = { ToolPinAction(Toolkit.Glossary) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.ExaminationWorkbench) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Professional Examination Workbench", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Shared Jewelry Record, multi-stone dossiers, Appraisal Companion, reviewed exports & encrypted backup") },
                leadingContent = { ScienceIcon(ScienceGlyph.Book, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.ExaminationWorkbench) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.OpalLab) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Opal Laboratory", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Opal-A/CT/C classification, N1–N9 tone guide, play-of-color vs. matrix patterns, hydrophane safety & doublet/triplet diagrams") },
                leadingContent = { ScienceIcon(ScienceGlyph.Color, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.OpalLab) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.TradeDisclosure) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Trade Disclosure & Misnomer Checker", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("U.S. FTC 16 CFR Part 23 advisory rules, treatment contradiction checks & misnomer cautions") },
                leadingContent = { ScienceIcon(ScienceGlyph.Treatment, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.TradeDisclosure) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.MultiLabComparator) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Multi-Lab Report Comparator", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Side-by-side structured gemological report comparison with verbatim observation states & user-defined tolerances") },
                leadingContent = { ScienceIcon(ScienceGlyph.Comparison, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.MultiLabComparator) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.PreciousMetalsLab) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Precious Metals & Jeweler's Laboratory", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("60 validated calculators: precious metals, bracelets, necklaces, earrings, rings, casting, plating & metallurgy") },
                leadingContent = { ScienceIcon(ScienceGlyph.Scale, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.PreciousMetalsLab) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.JewelryDesignAtlas) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Jewelry Design, Settings & Anatomy Atlas", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("208 styles, settings, finishes, chains, clasps, enameling, 10 zoomable anatomy diagrams, Periods of Vintage & Estate Jewelry & Description Builder") },
                leadingContent = { ScienceIcon(ScienceGlyph.Book, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.JewelryDesignAtlas) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.FancyDiamondLab) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Fancy Color Diamond Laboratory", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("GIA 27-hue explorer, description builder, compare, types, screening & studies") },
                leadingContent = { ScienceIcon(ScienceGlyph.Diamond, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.FancyDiamondLab) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.DiamondGrading) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Diamond D–Z, Clarity, Cut & Screening", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("D–Z scale, FL–I3 clarity, live trigonometric proportions profile & Natural/HPHT/CVD screening") },
                leadingContent = { ScienceIcon(ScienceGlyph.Diamond, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.DiamondGrading) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.DiamondPriceCalculator) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Diamond Price Calculator", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Exact-decimal bidirectional pricing, quick presets, authorized CSV import, price matrix & memory") },
                leadingContent = { ScienceIcon(ScienceGlyph.Diamond, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.DiamondPriceCalculator) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.DiamondRecutPlanner) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Diamond Recut & Yield Planner", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Round Brilliant geometry, idealized containment, modeled yield range, commercial thresholds & financial recut analysis") },
                leadingContent = { ScienceIcon(ScienceGlyph.Diamond, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.DiamondRecutPlanner) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.ColoredStoneClarity) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Colored Stone Clarity, Cut & Plotter", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Type I/II/III clarity types (63 gems), windowing/extinction cut evaluator & interactive inclusion plotter") },
                leadingContent = { ScienceIcon(ScienceGlyph.Inclusion, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.ColoredStoneClarity) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.InclusionPlotter) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Gemstone & Diamond Inclusion Plotter", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Unified Diamond, Colored Stone & Custom Crown/Pavilion plotter with 2,270 vector cut templates, freehand & PNG/SVG/PDF export") },
                leadingContent = { ScienceIcon(ScienceGlyph.Inclusion, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.InclusionPlotter) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.PearlLab) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Pearl Laboratory", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("GIA 7 Value Factors, 19-hue color lab, shapes, weight & strand calculators, species & ID") },
                leadingContent = { ScienceIcon(ScienceGlyph.Pearl, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.PearlLab) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.OpticsLab) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Spectroscopy, UV & Refractometer Lab", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("400–700 nm Absorption Spectrum Atlas, LWUV/SWUV Atlas & Interactive 1.30–1.81 Refractometer") },
                leadingContent = { ScienceIcon(ScienceGlyph.Spectrum, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.OpticsLab) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.GemstoneEncyclopedia) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Gemstone Encyclopedia & Comparison", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("91 verified gemstone profiles · RI/SG/DR filter, 4-stone separation & bench care advisor") },
                leadingContent = { ScienceIcon(ScienceGlyph.Book, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.GemstoneEncyclopedia) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.TreatmentsSynthetics) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Treatments, Synthetics & Simulants", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("AGTA/CIBJO code decoder, Emerald fillers (Oil vs. Resin) & Natural/Synthetic separation") },
                leadingContent = { ScienceIcon(ScienceGlyph.Treatment, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.TreatmentsSynthetics) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.OriginsPhenomena) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Gemstone Origins & Optical Phenomena", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("36 classic/modern deposits, Provenance checklist & 14 optical phenomena diagrams") },
                leadingContent = { ScienceIcon(ScienceGlyph.Rays, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.OriginsPhenomena) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.TradeColorTerms) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Gemstone Trade Color Terminology", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Pigeon's Blood, Royal Blue, Padparadscha, Paraíba · Lab criteria, origin limits & ethics") },
                leadingContent = { ScienceIcon(ScienceGlyph.Color, Modifier.size(30.dp)) },
                trailingContent = { ToolPinAction(Toolkit.TradeColorTerms) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.JewelryHistory) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Jewelry History Atlas", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("42 Western & global eras, interactive timeline, comparison, cut evolution & houses") },
                leadingContent = { ScienceIcon(ScienceGlyph.Book, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.JewelryHistory) })
        }
        ElevatedCard(onClick = { openTool(Toolkit.BirthstonesTraditions) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Birthstones, Anniversaries & Traditions", style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("Modern, traditional & regional birthstones, 31 wedding anniversaries, zodiac/Navaratna lore & Gift Finder") },
                leadingContent = { ScienceIcon(ScienceGlyph.Crystal, Modifier.size(32.dp)) },
                trailingContent = { ToolPinAction(Toolkit.BirthstonesTraditions) })
        }
        OutlinedCard(onClick = { openTool(Toolkit.PeriodAssistant) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Jewelry Period Identification Assistant") },
                supportingContent = { Text("Evidence-based antique period, revival & composite examination") },
                leadingContent = { ScienceIcon(ScienceGlyph.Lens, Modifier.size(28.dp)) },
                trailingContent = { ToolPinAction(Toolkit.PeriodAssistant) })
        }
        OutlinedCard(onClick = { openTool(Toolkit.KnowledgeMaps) }, modifier = Modifier.fillMaxWidth()) {
            ListItem(headlineContent = { Text("Interactive Knowledge Maps") },
                supportingContent = { Text("12 zoomable mind maps & timelines (748 nodes) linked to MineralAtlas tools") },
                leadingContent = { ScienceIcon(ScienceGlyph.KnowledgeMap, Modifier.size(28.dp)) },
                trailingContent = { ToolPinAction(Toolkit.KnowledgeMaps) })
        }
        laboratoryGroups.filterNot { it.first == "Identification and analysis" || it.first == "Specialized laboratories" }.forEach { (category, tools) ->
            Text(category, style = MaterialTheme.typography.titleSmall)
            tools.filterNot { it in setOf(Toolkit.Mohs, Toolkit.Elements, Toolkit.Crystals, Toolkit.Formula, Toolkit.Units, Toolkit.Glossary) }
                .forEach { tool ->
                    OutlinedCard(onClick = { openTool(tool) }, modifier = Modifier.fillMaxWidth()) {
                        ListItem(headlineContent = { Text(tool.label) },
                            leadingContent = { ScienceIcon(tool.glyph, Modifier.size(24.dp)) },
                            trailingContent = { ToolPinAction(tool) })
                    }
                }
        }
    }
}

@Composable
internal fun LabControl(label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    suffix: String, change: (Float) -> Unit) {
    Text("$label · ${decimal(value.toDouble(), 1)}$suffix", style = MaterialTheme.typography.labelLarge)
    Slider(value = value, onValueChange = change, valueRange = range,
        modifier = Modifier.semantics { contentDescription = label })
}

@Composable
private fun PreciseProportion(label: String, value: Float, range: ClosedFloatingPointRange<Float>, change: (Float) -> Unit) {
    var text by rememberSaveable { mutableStateOf(decimal(value.toDouble(), 1)) }
    OutlinedTextField(text, {
        text = it
        parseWeightNumber(it)?.toFloat()?.takeIf { number -> number in range }?.let(change)
    }, singleLine = true, label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
        isError = text.isNotBlank() && parseWeightNumber(text)?.toFloat()?.let { it in range } != true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}
@Composable
internal fun DiamondLab() = ToolPage {
    var table by rememberSaveable { mutableFloatStateOf(57f) }
    var crown by rememberSaveable { mutableFloatStateOf(34.5f) }
    var pavilion by rememberSaveable { mutableFloatStateOf(40.8f) }
    var girdle by rememberSaveable { mutableFloatStateOf(3f) }
    var baseline by rememberSaveable { mutableStateOf(floatArrayOf()) }
    val current = BrilliantGeometry(table, crown, pavilion, girdle)
    val comparison = baseline.takeIf { it.size == 4 }?.let { BrilliantGeometry(it[0], it[1], it[2], it[3]) }
    val ink = MaterialTheme.colorScheme.primary
    val ghost = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics {
        contentDescription = "Round brilliant cross section. Calculated depth ${decimal(current.totalDepth, 1)} percent."
    }) {
        fun profile(g: BrilliantGeometry) = Path().apply {
            val unit = minOf(size.width * .86f, size.height / 1.05f)
            val x = size.width / 2
            val y = size.height * .35f
            val c = (g.crownHeight / 100 * unit).toFloat()
            val p = (g.pavilionDepth / 100 * unit).toFloat()
            val t = g.table / 200 * unit
            val r = unit / 2
            val depth = g.girdle / 100 * unit
            moveTo(x - t, y - c); lineTo(x + t, y - c); lineTo(x + r, y)
            lineTo(x + r, y + depth); lineTo(x, y + depth + p)
            lineTo(x - r, y + depth); lineTo(x - r, y); close()
        }
        comparison?.let { drawPath(profile(it), ghost, style = Stroke(2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))) }
        val path = profile(current)
        drawPath(path, ink.copy(alpha = .16f))
        drawPath(path, ink, style = Stroke(2.dp.toPx()))
    }
    SelectionContainerText("Calculated depth · ${decimal(current.totalDepth, 1)}%")
    Text("Crown ${decimal(current.crownHeight, 1)}% · Pavilion ${decimal(current.pavilionDepth, 1)}%")
    comparison?.let {
        val delta = current.totalDepth - it.totalDepth
        Text("Dashed reference · ${decimal(it.totalDepth, 1)}% depth")
        Text("Depth difference · ${if (delta > 0) "+" else ""}${decimal(delta, 1)} percentage points")
        TextButton(onClick = { baseline = floatArrayOf() }) { Text("Clear comparison") }
    }
    TextButton(onClick = { baseline = floatArrayOf(table, crown, pavilion, girdle) }) { Text("Pin profile for comparison") }
    var precise by rememberSaveable { mutableStateOf(false) }
    FilterChip(precise, { precise = !precise }, { Text("Precise values") })
    if (precise) {
        PreciseProportion("Table (%)",table,48f..72f) { table=it }
        PreciseProportion("Crown angle (°)",crown,22f..42f) { crown=it }
        PreciseProportion("Pavilion angle (°)",pavilion,35f..45f) { pavilion=it }
        PreciseProportion("Girdle (%)",girdle,0f..8f) { girdle=it }
    } else {
        LabControl("Table", table, 48f..72f, "%") { table = it }
        LabControl("Crown angle", crown, 22f..42f, "°") { crown = it }
        LabControl("Pavilion angle", pavilion, 35f..45f, "°") { pavilion = it }
        LabControl("Girdle", girdle, 0f..8f, "%") { girdle = it }
    }
    Text("Educational geometry for a symmetric section with a pointed culet. This tool does not estimate a GIA cut grade.")
}

@Composable
internal fun InclusionLab() = ToolPage {
    var x by rememberSaveable { mutableFloatStateOf(50f) }
    var y by rememberSaveable { mutableFloatStateOf(50f) }
    var points by rememberSaveable { mutableStateOf(floatArrayOf()) }
    val ink = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)) {
        Canvas(Modifier.fillMaxWidth().height(180.dp).pointerInput(Unit) {
            detectTapGestures {
                val diameter = minOf(size.width, size.height) * .84f
                x = ((it.x - (size.width - diameter) / 2) / diameter * 100).coerceIn(0f, 100f)
                y = ((it.y - (size.height - diameter) / 2) / diameter * 100).coerceIn(0f, 100f)
            }
        }.semantics {
            contentDescription = "Inclusion plot. ${points.size / 2} markers. Cursor at ${x.toInt()}, ${y.toInt()}."
        }) {
            val diameter = minOf(size.width, size.height) * .84f
            val origin = center - Offset(diameter / 2, diameter / 2)
            fun pos(x: Float, y: Float) = origin + Offset(x / 100 * diameter, y / 100 * diameter)
            drawCircle(axis, diameter / 2, style = Stroke(1.dp.toPx()))
            for (index in points.indices step 2) drawCircle(ink, 4.dp.toPx(), pos(points[index], points[index + 1]))
            drawCircle(ink, 7.dp.toPx(), pos(x,y), style = Stroke(1.dp.toPx()))
        }
    }
    LabControl("Horizontal position", x, 0f..100f, "%") { x = it }
    LabControl("Vertical position", y, 0f..100f, "%") { y = it }
    ResponsiveActionRow {
        Button(
            enabled = points.size < 80 && (x - 50) * (x - 50) + (y - 50) * (y - 50) <= 2500,
            onClick = { points += floatArrayOf(x, y) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { NoWrapLabel("Add marker") }
        OutlinedButton(
            enabled = points.isNotEmpty(),
            onClick = { points = points.copyOf(points.size - 2) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { NoWrapLabel("Undo") }
    }
    Text("${points.size / 2} plotted features · coordinates in percent", style = MaterialTheme.typography.labelLarge)
    Text("Face-up sketch for recording observed locations. Marker position alone cannot establish origin or treatment.")
}

private val treatmentTopics = listOf(
    "Heating" to "Record the reported result, the method and the source. Appearance alone is insufficient to establish heat treatment.",
    "Filling" to "Record the reported filler and location separately, with any observed effects or source qualifications.",
    "Coating" to "Record the reported surface layer and any documented handling advice as separate observations.",
    "Composite" to "Record the components and assembled structure separately from the identity of any individual gemstone.",
    "Disclosure" to "Keep observed features, seller statements and laboratory conclusions separate. Record the issuer and edition when entering a code."
)

@Composable
internal fun TreatmentLab(onSource: () -> Unit) = ToolPage {
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(query, { query = it }, singleLine = true, label = { Text("Search treatment topics") },
        modifier = Modifier.fillMaxWidth())
    val hits = treatmentTopics.filter { (title, text) ->
        title.contains(query.trim(), true) || text.contains(query.trim(), true)
    }
    if (hits.isEmpty()) Text("No matching topics.")
    hits.forEach { (title, text) ->
        var expanded by remember(title) { mutableStateOf(false) }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp)) {
                TextButton(onClick = { expanded = !expanded }) { Text(title) }
                if (expanded) Text(text, Modifier.padding(8.dp))
            }
        }
    }
    TextButton(onClick = onSource) { Text("Open cited coating reference") }
}
