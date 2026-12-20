package com.roshanravan.mineralatlas

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

private const val ESTIMATE_NOTE = "Estimated weight based on dimensions, specific gravity and the selected calculation model. " +
    "Actual weight may differ due to cutting proportions, inclusions, cavities, girdle thickness and other physical characteristics."

private fun Bundle.weightValues() = WeightField.entries.mapNotNull { key -> getString(key.name)?.let { key to it } }.toMap()
private fun Map<WeightField, String>.weightBundle() = Bundle().also { bundle -> forEach { (key,value) -> bundle.putString(key.name,value) } }
private fun estimateDigits(value: Double) = java.math.BigDecimal.valueOf(value)
    .round(java.math.MathContext(3)).stripTrailingZeros().toPlainString()
private fun WeightEstimate.label() = "${estimateDigits(carats)} ct · ${estimateDigits(grams)} g"

private fun formulaLabel(cut: EstimatorCut) = when (cut.method) {
    WeightMethod.Published, WeightMethod.AppraisalCabochon -> "L × W × total depth × SG × ${cut.coefficient} × (1 + adjustment/100)"
    WeightMethod.AppraisalDiamond -> "Average diameter² × total depth × ${cut.coefficient} × (1 + adjustment/100)"
    WeightMethod.Sphere -> "π × diameter³ ÷ 6 × SG ÷ 200"
    WeightMethod.Ellipsoid -> "π × length × width × depth ÷ 6 × SG ÷ 200"
    WeightMethod.Unverified -> "Unavailable"
}

private fun summary(fields: Map<WeightField, String>, cut: EstimatorCut, gem: EstimatorGem?, estimate: WeightEstimate): String =
    buildString {
        appendLine("MineralAtlas · Gemstone weight estimate · reference v$WEIGHT_REFERENCE_VERSION")
        appendLine("${gem?.name ?: "Manual SG"} · ${cut.label}")
        val paired = cut.diameterBased && fields[WeightField.DiameterPair] == "true"
        appendLine(if (paired) "Maximum/minimum diameter: ${fields[WeightField.Length]} / ${fields[WeightField.Width]} mm"
            else if (cut.diameterBased) "Diameter: ${fields[WeightField.Length]} mm"
            else "Length / width: ${fields[WeightField.Length]} / ${fields[WeightField.Width]} mm")
        if (cut.method != WeightMethod.Sphere) appendLine("Total depth: ${fields[WeightField.Depth]} mm")
        if (cut.method != WeightMethod.AppraisalDiamond) appendLine("SG: ${fields[WeightField.Sg]}")
        if (cut.method != WeightMethod.AppraisalDiamond && fields[WeightField.SgOverride] != "true") gem?.source?.let { appendLine("SG reference: ${it.title} · ${it.url}") }
        appendLine("Model: ${formulaLabel(cut)}")
        appendLine("Base: ${estimateDigits(estimate.base)} ct")
        val correction = if (cut.method.correctionRange != null && fields[WeightField.Advanced] == "true")
            parseWeightNumber(fields[WeightField.Correction].orEmpty()) ?: 0.0 else 0.0
        appendLine("Combined manual adjustment: ${decimal(correction)}%")
        appendLine("Final: ${estimate.label()}")
        estimate.range?.let { appendLine("SG-only range: ${estimateDigits(it.low)}–${estimateDigits(it.high)} ct") }
        weightMethodSources[cut.method]?.let { appendLine("${it.title} · ${it.author} · ${it.date} · ${it.url}") }
        fields[WeightField.Notes]?.takeIf(String::isNotBlank)?.let { appendLine("Notes: $it") }
        append(ESTIMATE_NOTE)
    }

@Composable
internal fun ProfessionalWeightTool(
    repository: ScienceRepository,
    onOpen: (Long) -> Unit,
    cabochonOnly: Boolean,
    onCutReference: (EstimatorCut) -> Unit,
    header: @Composable ColumnScope.() -> Unit,
    incomingTransfer: CalibratedTransfer? = null,
    onTransferHandled: () -> Unit = {},
    initialGemQuery: String = "",
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val baseCatalog = remember(resources) { resources.openRawResource(R.raw.estimator_gems_v1)
        .bufferedReader().use { readEstimatorGems(it.lineSequence()) } }
    val catalog by produceState(baseCatalog, repository, baseCatalog) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            enrichEstimatorGemsFromAtlas(baseCatalog, repository.gemPropertyAtlas)
        }
    }
    val storage = remember(context) { LocalWeightHistory(context) }
    var history by remember { mutableStateOf(storage.read()) }
    var favorites by remember { mutableStateOf(storage.names("favorites_v1")) }
    var recents by remember { mutableStateOf(storage.recents()) }
    var draft by rememberSaveable { mutableStateOf(Bundle()) }
    var page by rememberSaveable { mutableStateOf("") }
    var recordId by rememberSaveable { mutableStateOf<Long?>(null) }
    var active by remember { mutableStateOf<WeightField?>(null) }
    val values = remember(draft) { draft.weightValues() }
    val gem = catalog.find { it.name == values[WeightField.Gem] }
    val cut = EstimatorCut.entries.find { it.name == values[WeightField.Cut] && (!cabochonOnly || it.style == CutStyle.Cabochon) }
        ?: if (cabochonOnly) EstimatorCut.OvalCab else EstimatorCut.Round
    val advanced = values[WeightField.Advanced] == "true"
    fun set(key: WeightField, value: String) { draft = Bundle(draft).apply { putString(key.name, value) } }
    fun share(text: String) {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }, "Share weight estimate"))
    }
    fun save(item: SavedWeight) {
        history = listOf(item) + history.filterNot { it.id == item.id }
        storage.write(history)
    }
    LaunchedEffect(initialGemQuery, catalog) {
        val q = initialGemQuery.trim()
        if (q.isEmpty() || values[WeightField.Gem]?.isNotBlank() == true) return@LaunchedEffect
        val matched = catalog.firstOrNull { it.name.equals(q, true) }
            ?: catalog.firstOrNull { it.name.contains(q, true) }
            ?: return@LaunchedEffect
        draft = Bundle(draft).apply {
            putString(WeightField.Gem.name, matched.name)
            matched.sg?.let { putString(WeightField.Sg.name, decimal((it.low + it.high) / 2)) }
        }
    }
    LaunchedEffect(incomingTransfer, catalog) {
        val tr = incomingTransfer ?: return@LaunchedEffect
        val matched = catalog.firstOrNull { it.name.equals(tr.gemstoneName, true) }
            ?: catalog.firstOrNull { tr.gemstoneName.contains(it.name, true) }
        draft = Bundle().apply {
            tr.estimatorCut?.let { putString(WeightField.Cut.name, it.name) }
            if (matched != null) {
                putString(WeightField.Gem.name, matched.name)
                matched.sg?.let { putString(WeightField.Sg.name, decimal((it.low + it.high) / 2)) }
            }
            putString(WeightField.Length.name, formatMm(tr.lengthMm))
            putString(WeightField.Width.name, formatMm(tr.widthMm))
            tr.depthMm?.let { putString(WeightField.Depth.name, formatMm(it)) }
            putString(WeightField.Notes.name, "From Calibrated Size & Weight · ${tr.summaryLabel}")
        }
        recordId = null
        onTransferHandled()
    }
    BackHandler(page.isNotEmpty()) { page = "" }
    when (page) {
        "gem" -> {
            GemWeightPicker(catalog, favorites, recents, { page = "" }, { name ->
                favorites = if (name in favorites) favorites - name else favorites + name
                storage.setNames("favorites_v1", favorites)
            }) { picked ->
                val sg = picked?.sg
                draft = Bundle(draft).apply {
                    putString(WeightField.Gem.name, picked?.name.orEmpty())
                    putString(WeightField.Sg.name, sg?.let { decimal((it.low + it.high) / 2) }.orEmpty())
                    remove(WeightField.SgOverride.name)
                }
                if (picked != null) {
                    recents = (listOf(picked.name) + recents.filterNot { it == picked.name }).take(20)
                    storage.setRecents(recents)
                }
                page = ""
            }
            return
        }
        "cut" -> {
            WeightCutPicker(cut, cabochonOnly, { page = "" }) {
                set(WeightField.Cut, it.name)
                active = null
                page = ""
            }
            return
        }
        "history" -> {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("Weight calculation history", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { page = "" }) { Text("Back to calculator") }
                    if (history.isEmpty()) Text("Saved estimates will appear here.")
                }
                items(history, key = { it.id }) { item ->
                    val model = EstimatorCut.entries.find { it.name == item.fields[WeightField.Cut] } ?: EstimatorCut.Round
                    val material = catalog.find { it.name == item.fields[WeightField.Gem] }
                    OutlinedCard {
                        Column(Modifier.padding(10.dp)) {
                            val parcel = item.fields[WeightField.CalculationKind] == "parcel"
                            Text(if (parcel) "Melee and parcel" else "${material?.name ?: "Manual SG"} · ${model.label}")
                            Text("${DateFormat.getDateTimeInstance().format(Date(item.time))} · ${decimal(item.carats, 3)} ct")
                            item.fields[WeightField.Notes]?.takeIf(String::isNotBlank)?.let { Text(it) }
                            if (!parcel && (!cabochonOnly || model.style == CutStyle.Cabochon)) Row {
                                TextButton(onClick = { draft = item.fields.weightBundle(); recordId = item.id; page = "" }) { Text("Open or edit") }
                                TextButton(onClick = { draft = item.fields.weightBundle(); recordId = null; page = "" }) { Text("Duplicate") }
                            }
                            Row {
                                TextButton(onClick = {
                                    val estimate = (weightInput(item.fields, model, material) as? WeightResult.Valid)?.estimate
                                    if (parcel) share("${item.fields[WeightField.Notes]} · ${decimal(item.carats, 3)} ct")
                                    else if (estimate != null) share(summary(item.fields, model, material, estimate))
                                    else share("${material?.name ?: "Manual SG"} · ${model.label} · ${decimal(item.carats,3)} ct")
                                }) { Text("Share") }
                                TextButton(onClick = {
                                    history = history.filterNot { it.id == item.id }
                                    storage.write(history)
                                    if (recordId == item.id) recordId = null
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            return
        }
    }
    val result = remember(values, cut, gem) { weightInput(values, cut, gem) }
    ToolPage {
        header()
        DictionaryLink("Carat")
        Button(onClick = { page = "gem" }) { Text("Gemstone · ${gem?.name ?: "Manual SG"}") }
        gem?.let { material ->
            Text(listOfNotNull(material.species, material.variety?.takeUnless { it == material.name },
                material.material.label).joinToString(" · "))
            Text(material.source?.let {
                val rep = material.sg?.let { range -> decimal((range.low + range.high) / 2) }.orEmpty()
                "Documented SG ${material.sg?.display()} · representative $rep"
            } ?: "Verified SG unavailable. Enter a measured value.", style = MaterialTheme.typography.bodySmall)
            material.species?.let { MineralReferenceLink(repository, it, onOpen) }
        }
        OutlinedButton(onClick = { page = "cut" }) { Text("Cut · ${cut.label}") }
        Text(cut.method.label, style = MaterialTheme.typography.labelLarge)
        if (cut.faceted) CutReferenceLink(cut.name) { onCutReference(cut) }
        ResponsiveChipFlow(horizontalSpacing = 8.dp) {
            FilterChip(!advanced, { set(WeightField.Advanced, "false") }, { NoWrapLabel("Basic") })
            FilterChip(advanced, { set(WeightField.Advanced, "true") }, { NoWrapLabel("Advanced") })
        }
        WeightProfileDiagram(cut, values, active)
        val paired = cut.diameterBased && values[WeightField.DiameterPair] == "true"
        if (cut.diameterBased) FilterChip(paired, { set(WeightField.DiameterPair, (!paired).toString()) },
            { Text("Use maximum and minimum diameters") })
        val lengthLabel = when {
            paired -> "Maximum diameter (mm)"
            cut.diameterBased -> "Diameter (mm)"
            else -> "Length (mm)"
        }
        WeightInput(WeightField.Length, lengthLabel, values, ::set) { active = it }
        if (!cut.diameterBased || paired) WeightInput(WeightField.Width,
            if (paired) "Minimum diameter (mm)" else "Width (mm)", values, ::set) { active = it }
        if (cut == EstimatorCut.TaperedBaguette) Text("The end widths differ. A verified tapered-baguette model is unavailable.")
        if (cut.method != WeightMethod.Sphere)
            WeightInput(WeightField.Depth, "Total depth (mm)", values, ::set) { active = it }
        if (cut.method != WeightMethod.AppraisalDiamond) WeightInput(WeightField.Sg, "Specific gravity", values, { _, value ->
            draft = Bundle(draft).apply {
                putString(WeightField.Sg.name, value)
                putString(WeightField.SgOverride.name, "true")
            }
        }) { active = it }
        if (advanced) {
            fun selected(key: WeightField) = values[key].orEmpty().ifBlank { "Unknown" }
            if (cut.faceted) {
                ToolChoice("Girdle thickness", girdleOptions, selected(WeightField.Girdle), { it }) { set(WeightField.Girdle,it) }
                ToolChoice("Pavilion bulge", bulgeOptions, selected(WeightField.Bulge), { it }) { set(WeightField.Bulge,it) }
                ToolChoice("Crown profile", crownOptions, selected(WeightField.Crown), { it }) { set(WeightField.Crown,it) }
                ToolChoice("Culet", listOf("Unknown","Point","Small","Large"), selected(WeightField.Culet), { it }) { set(WeightField.Culet,it) }
            } else if (cut.style == CutStyle.Cabochon) {
                ToolChoice("Dome profile", listOf("Unknown","Low","Medium","High"), selected(WeightField.Dome), { it }) { set(WeightField.Dome,it) }
                ToolChoice("Base profile", listOf("Unknown","Flat","Convex"), selected(WeightField.Base), { it }) { set(WeightField.Base,it) }
            }
            if (cut.faceted || cut.style == CutStyle.Cabochon) {
                Text("Profile selections are visual guidance. The combined manual adjustment is the only numerical profile correction.")
                TextButton(onClick = {
                    draft = Bundle(draft).apply {
                        listOf(WeightField.Girdle, WeightField.Bulge, WeightField.Crown, WeightField.Culet,
                            WeightField.Dome, WeightField.Base, WeightField.Correction).forEach { remove(it.name) }
                    }
                }) { Text("Reset profile") }
            }
            if (cut.method.correctionRange != null) {
                WeightInput(WeightField.Correction, "Combined manual adjustment (%)", values, ::set) { active = it }
                TextButton(onClick = {
                    val raw = values[WeightField.Correction].orEmpty().trim()
                    set(WeightField.Correction, if (raw.startsWith("-")) raw.removePrefix("-")
                        else "-${raw.removePrefix("+").ifBlank { "0" }}")
                }) { Text("Change adjustment sign") }
            }
        }
        when (result) {
            is WeightResult.Invalid -> Text(result.reason, color = MaterialTheme.colorScheme.error)
            is WeightResult.Valid -> {
                val estimate = result.estimate
                SelectionContainerText("Estimated weight · ${estimate.label()}")
                estimate.range?.let { Text("SG-only range · ${estimateDigits(it.low)}–${estimateDigits(it.high)} ct") }
                var details by rememberSaveable { mutableStateOf(false) }
                TextButton(onClick = { details = !details }) { Text(if (details) "Hide calculation details" else "Calculation details") }
                val text = summary(values, cut, gem, estimate)
                if (details) androidx.compose.foundation.text.selection.SelectionContainer { Text(text) }
                OutlinedTextField(values[WeightField.Notes].orEmpty(), { set(WeightField.Notes,it) },
                    label = { Text("Notes (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row {
                    CopyValue(text, "Copy estimate")
                    TextButton(onClick = { share(text) }) { Text("Share estimate") }
                    TextButton(onClick = {
                        val now = System.currentTimeMillis()
                        val id = recordId ?: maxOf(now, (history.maxOfOrNull { it.id } ?: 0) + 1)
                        save(SavedWeight(id, now, values + (WeightField.Cut to cut.name), estimate.carats))
                        recordId = id
                        page = "history"
                    }) { Text("Save estimate") }
                }
                TransferToSharedRecordButton(buttonLabel = "Transfer to Shared Record") { itemId, compId ->
                    CalculationTransferAdapter.weightEstimateEvent(
                        itemId = itemId,
                        componentId = compId,
                        shapeName = cut.label,
                        lengthMm = scientificNumber(values[WeightField.Length].orEmpty()) ?: 0.0,
                        widthMm = scientificNumber(values[WeightField.Width].orEmpty()) ?: 0.0,
                        depthMm = scientificNumber(values[WeightField.Depth].orEmpty()) ?: 0.0,
                        sg = scientificNumber(values[WeightField.Sg].orEmpty()) ?: 0.0,
                        estimatedCt = estimate.carats,
                        methodVersion = "weight_${cut.method.name.lowercase()}_v1",
                    )
                }
            }
        }
        TextButton(onClick = { page = "history" }) { Text("Calculation history") }
        val weightRefs = buildList {
            weightMethodSources[cut.method]?.toReferenceDetail()?.let(::add)
            gem?.source?.toReferenceDetail()?.let(::add)
        }
        SourceAttributionLine(weightRefs)
        Text(ESTIMATE_NOTE, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WeightInput(key: WeightField, label: String, fields: Map<WeightField,String>,
    set: (WeightField,String) -> Unit, focus: (WeightField) -> Unit) {
    OutlinedTextField(fields[key].orEmpty(), { set(key,it) }, label = { Text(label) }, singleLine = true,
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focus(key) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Composable
private fun GemWeightPicker(catalog: List<EstimatorGem>, favorites: Set<String>, recents: List<String>,
    back: () -> Unit, favorite: (String) -> Unit, choose: (EstimatorGem?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    val filtered = when (filter) {
        "Favorites" -> catalog.filter { it.name in favorites }
        "Recent" -> recents.mapNotNull { name -> catalog.find { it.name == name } }
        "Sourced SG" -> catalog.filter { it.sg != null }
        else -> catalog
    }.filter { it.matches(query.trim()) }
    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            TextButton(onClick = back) { Text("Back to estimate") }
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search gemstones or aliases") })
            ToolChoice("Browse", listOf("All","Sourced SG","Favorites","Recent"), filter, { it }) { filter = it }
            TextButton(onClick = { choose(null) }) { Text("Manual specific gravity") }
            if (filtered.isEmpty()) Text("No gemstones match your search.")
        }
        items(filtered,key = { it.name }) { gem ->
            OutlinedCard {
                Row(Modifier.fillMaxWidth().padding(6.dp)) {
                    TextButton(onClick = { choose(gem) }, modifier = Modifier.weight(1f)) {
                        Column {
                            Text(gem.name)
                            Text(gem.sg?.let { "${it.display()} SG" } ?: "SG unavailable", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    TextButton(onClick = { favorite(gem.name) }) {
                        Text(if (gem.name in favorites) "Unfavorite" else "Favorite")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightCutPicker(selected: EstimatorCut, cabochonOnly: Boolean, back: () -> Unit, choose: (EstimatorCut) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var visual by rememberSaveable { mutableStateOf(true) }
    val visible = EstimatorCut.entries.filter {
        (!cabochonOnly || it.style == CutStyle.Cabochon) && it.label.contains(query.trim(), true) && (filter == "All" || it.style.name == filter)
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp)) {
        TextButton(onClick = back) { Text("Back to estimate") }
        OutlinedTextField(query,{ query = it }, label = { Text("Search outlines and cuts") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!cabochonOnly) ToolChoice("Style",listOf("All") + CutStyle.entries.map { it.name }, filter, { it }) { filter = it }
            FilterChip(visual, { visual = !visual }, { Text("Compact grid") })
        }
        if (visible.isEmpty()) Text("No cuts match your search.")
        LazyVerticalGrid(if (visual) GridCells.Adaptive(142.dp) else GridCells.Fixed(1),
            contentPadding = PaddingValues(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gridItems(visible,key = { it.name }) { cut ->
                OutlinedCard(onClick = { choose(cut) }, colors = CardDefaults.outlinedCardColors(
                    containerColor = if (cut == selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(8.dp)) {
                        Text(cut.label, style = MaterialTheme.typography.titleSmall)
                        val methodTag = if (cut.method == WeightMethod.Unverified) "Reference only · no calculation formula"
                            else cut.method.label
                        Text(if (cut == selected) "Selected · $methodTag" else methodTag,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
