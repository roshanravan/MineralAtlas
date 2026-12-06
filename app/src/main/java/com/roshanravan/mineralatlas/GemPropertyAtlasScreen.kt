package com.roshanravan.mineralatlas

import android.os.Bundle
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GemPropertyAtlas(repository: ScienceRepository, onProfile: (Long) -> Unit,
    selectedId: String, reading: Bundle?, onTransferHandled: () -> Unit,
    onIdentify: (AtlasNumber, Interval) -> Unit) {
    val data by produceState<AtlasData?>(null, repository) {
        value = withContext(Dispatchers.IO) { repository.gemPropertyAtlas }
    }
    val state = data
    if (state !is AtlasData.Ready) {
        ToolPage {
            Text(when (state) {
                null -> "Loading Gem Property Atlas…"
                AtlasData.Invalid -> "The installed private atlas could not be read."
                else -> "Gem Property Atlas is available in the private build with the local chart resource."
            })
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    var chart by rememberSaveable { mutableStateOf("") }
    var table by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showColumns by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf("") }
    var descending by rememberSaveable { mutableStateOf(false) }
    var columns by rememberSaveable { mutableStateOf(listOf("RI", "SG", "Hardness")) }
    var termValues by rememberSaveable { mutableStateOf(List(AtlasTerm.entries.size) { "" }) }
    var endpoints by rememberSaveable { mutableStateOf(List(AtlasNumber.entries.size * 2) { "" }) }
    LaunchedEffect(state, selectedId, reading) {
        if (selectedId.isNotBlank()) {
            state.materials.firstOrNull { it.id == selectedId }?.let { material ->
                query = material.name
                chart = material.chart
                expanded = material.id
                endpoints = List(AtlasNumber.entries.size * 2) { "" }
                termValues = List(AtlasTerm.entries.size) { "" }
            }
        }
        if (reading != null) {
            endpoints = AtlasNumber.entries.flatMap { property ->
                listOf(reading.getString("${property.name}.low").orEmpty(), reading.getString("${property.name}.high").orEmpty())
            }
            query = ""
            chart = ""
            expanded = null
            termValues = List(AtlasTerm.entries.size) { "" }
        }
        if (selectedId.isNotBlank() || reading != null) onTransferHandled()
    }
    val activeRanges = AtlasNumber.entries.filter { p -> endpoints[p.ordinal * 2].isNotBlank() ||
        endpoints[p.ordinal * 2 + 1].isNotBlank() }
    val ranges = activeRanges.associateWith { p -> atlasRange(p, endpoints[p.ordinal * 2], endpoints[p.ordinal * 2 + 1]) }
    val terms = AtlasTerm.entries.filter { termValues[it.ordinal].isNotEmpty() }.associateWith { termValues[it.ordinal] }
    val order = AtlasNumber.entries.firstOrNull { it.name == sort }
    val results = remember(state, query, chart, endpoints, termValues, sort, descending) {
        if (ranges.values.any { it == null }) emptyList() else AtlasFilter(query, chart,
            ranges.mapValues { requireNotNull(it.value) }, terms, order, descending).apply(state.materials)
    }
    val tableScroll = rememberScrollState()
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(query, { query = it }, singleLine = true, label = { Text("Search materials and aliases") },
                modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("" to "Both charts", "A" to "Chart A", "B" to "Chart B").forEach { (value, label) ->
                    FilterChip(chart == value, { chart = value; expanded = null }, { Text(label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!table, { table = false }, { Text("Cards") })
                FilterChip(table, { table = true }, { Text("Table") })
                FilterChip(showFilters, { showFilters = !showFilters },
                    { Text("Filters" + (activeRanges.size + terms.size).takeIf { it > 0 }?.let { " · $it" }.orEmpty()) })
                if (table) FilterChip(showColumns, { showColumns = !showColumns }, { Text("Columns") })
            }
            if (activeRanges.isNotEmpty() || terms.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                activeRanges.forEach { property ->
                    val index = property.ordinal * 2
                    InputChip(true, {
                        endpoints = endpoints.toMutableList().apply { set(index, ""); set(index + 1, "") }
                    }, label = { Text("${property.label} · ${endpoints[index].ifBlank { "…" }}–${endpoints[index + 1].ifBlank { "…" }}  ×") })
                }
                terms.forEach { (property, value) ->
                    InputChip(true, { termValues = termValues.toMutableList().apply { set(property.ordinal, "") } },
                        label = { Text("$value  ×") })
                }
            }
            if (table && showColumns) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AtlasNumber.entries.forEach { p ->
                    FilterChip(p.name in columns, {
                        columns = if (p.name in columns) columns - p.name else columns + p.name
                    }, { Text(p.label) })
                }
                AtlasTerm.entries.forEach { p ->
                    FilterChip(p.name in columns, {
                        columns = if (p.name in columns) columns - p.name else columns + p.name
                    }, { Text(p.label) })
                }
            }
            if (showFilters) {
                DictionaryLink("Refractive index")
                Text("Numerical ranges overlap the stated chart values. A blank endpoint leaves that side open.",
                    style = MaterialTheme.typography.bodySmall)
                AtlasNumber.entries.forEach { property ->
                    Text(property.label, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(2) { side ->
                            val index = property.ordinal * 2 + side
                            OutlinedTextField(endpoints[index], { text ->
                                endpoints = endpoints.toMutableList().apply { set(index, text) }.toList()
                            }, singleLine = true, modifier = Modifier.weight(1f),
                                isError = property in ranges && ranges[property] == null,
                                label = { Text(if (side == 0) "Minimum" else "Maximum") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        }
                    }
                }
                if (ranges.values.any { it == null }) Text("Enter valid endpoints with the lower value first.",
                    color = MaterialTheme.colorScheme.error)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtlasTerm.entries.forEach { property ->
                        val options = remember(state, property) {
                            state.materials.flatMap { it.terms[property].orEmpty() }.distinct().sorted()
                        }
                        AtlasMenu(property.label, termValues[property.ordinal], options.map { it to it }) { choice ->
                            termValues = termValues.toMutableList().apply { set(property.ordinal, choice) }.toList()
                        }
                    }
                    TextButton(onClick = {
                        endpoints = List(AtlasNumber.entries.size * 2) { "" }
                        termValues = List(AtlasTerm.entries.size) { "" }
                    }) { Text("Clear filters") }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${results.size} of ${state.materials.size} materials", Modifier.align(Alignment.CenterVertically),
                    style = MaterialTheme.typography.titleSmall)
                AtlasMenu("Sort", order?.label.orEmpty(), AtlasNumber.entries.map { it.label to it.label }, "Material") { name ->
                    sort = AtlasNumber.entries.firstOrNull { it.label == name }?.name.orEmpty()
                }
                TextButton(onClick = { descending = !descending }) {
                    Text(if (descending) "Descending" else "Ascending")
                }
            }
        }
        if (results.isEmpty()) item { Text("No chart materials match these criteria.") }
        if (table && results.isNotEmpty()) {
            item {
                Text("Swipe the table for more columns.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AtlasCell("Material", true, true)
                    Row(Modifier.weight(1f).horizontalScroll(tableScroll)) {
                        columns.forEach { key -> AtlasCell(
                            AtlasNumber.entries.firstOrNull { it.name == key }?.label
                                ?: AtlasTerm.entries.first { it.name == key }.label, false, true) }
                    }
                }
            }
            items(results, key = { it.id }) { material ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.small) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { expanded = if (expanded == material.id) null else material.id },
                            modifier = Modifier.width(142.dp), contentPadding = PaddingValues(horizontal = 6.dp)) { Text(material.name) }
                        Row(Modifier.weight(1f).horizontalScroll(tableScroll)) {
                            columns.forEach { key ->
                                val number = AtlasNumber.entries.firstOrNull { it.name == key }
                                AtlasCell(if (number != null) material.numbers[number]?.display() ?: "—"
                                    else material.terms[AtlasTerm.valueOf(key)].orEmpty().joinToString().ifBlank { "—" }, false)
                            }
                        }
                    }
                }
                if (expanded == material.id) AtlasDetails(material, state.source, repository, onProfile, onIdentify)
            }
        } else items(results, key = { it.id }) { material ->
            OutlinedCard {
                TextButton(onClick = { expanded = if (expanded == material.id) null else material.id },
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(material.name, style = MaterialTheme.typography.titleMedium)
                        Text(listOfNotNull("Chart ${material.chart} · Row ${material.row}",
                            material.numbers[AtlasNumber.RI]?.let { "RI ${it.display()}" },
                            material.numbers[AtlasNumber.SG]?.let { "SG ${it.display()}" }).joinToString("  ·  "),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (expanded == material.id) AtlasDetails(material, state.source, repository, onProfile, onIdentify)
            }
        }
        item {
            SourceReferencesSection(listOf(
                parseSourceReference(
                    state.source,
                    applicabilityNotes = "127 documented gemstone property chart rows (Charts A & B).",
                )
            ))
        }
    }
}

@Composable
private fun AtlasCell(value: String, first: Boolean, header: Boolean = false) {
    Text(value, Modifier.width(if (first) 142.dp else 110.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        style = if (header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall)
}

@Composable
private fun AtlasMenu(label: String, value: String, values: List<Pair<String, String>>, default: String = "Any",
    onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text("$label · ${value.ifBlank { default }}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf("" to default) + values).forEach { (key, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onSelect(key) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AtlasDetails(material: AtlasMaterial, source: String, repository: ScienceRepository,
    onProfile: (Long) -> Unit, onIdentify: (AtlasNumber, Interval) -> Unit) {
    val mineral by produceState<Long?>(null, material.profileName, repository) {
        value = material.profileName?.let { repository.exactMineralId(it) }
    }
    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        HorizontalDivider()
        DictionaryLink(material.name)
        Text("${formatCleanSourceLabel(source)} · Chart ${material.chart}", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (material.aliases.isNotEmpty()) Text("Chart search names · ${material.aliases.joinToString()}")
        material.numbers.forEach { (property, range) -> Text("${property.label}  ${range.display()}") }
        material.terms.forEach { (property, terms) -> Text("${property.label}  ${terms.joinToString()}") }
        material.details.forEach { (property, detail) -> Text("$property  $detail", style = MaterialTheme.typography.bodySmall) }
        if (material.notes.isNotEmpty()) Text(material.notes.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        val transferable = AtlasNumber.entries
            .filter(material.numbers::containsKey)
        if (transferable.isNotEmpty()) Text("Review chart values before using them as identification criteria.",
            style = MaterialTheme.typography.bodySmall)
        SourceReferencesSection(listOf(
            parseSourceReference(
                source,
                applicabilityNotes = "Chart ${material.chart}, entry ${material.row}",
            )
        ))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            mineral?.let { id -> TextButton(onClick = { onProfile(id) }) { Text("Open ${material.profileName} profile") } }
            transferable.forEach { property ->
                material.numbers[property]?.let { range ->
                    TextButton(onClick = { onIdentify(property, range) }) { Text("Use ${property.label} in Identify") }
                }
            }
        }
    }
}
