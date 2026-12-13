package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun FoundationSearch(repository: ScienceRepository, onMineral: (Long) -> Unit,
    onReference: (String) -> Unit, onAtlas: () -> Unit, onTool: (Toolkit, String) -> Unit) {
    val context = LocalContext.current
    val diamondLab = remember(context) { FancyDiamondStore.loadDataset(context) }
    val pearlLab = remember(context) { PearlStore.loadDataset(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val text = query.trim()
    val minerals by produceState<List<MineralMatch>>(emptyList(), repository, text) {
        value = emptyList()
        if (text.isNotEmpty()) value = repository.search(text).orEmpty()
    }
    val dictionary by produceState(emptyList<DictionaryHit>(), repository, text) {
        value = if (text.isBlank()) emptyList() else repository.dictionary.page(DictionaryQuery(text), size = 8).rows
    }
    val dictionaryNavigation = LocalDictionaryNavigation.current
    val catalog = repository.foundation
    val references = catalog.search(text)
    val atlas = text.isNotEmpty() && ("Gem Property Atlas".contains(text, true) ||
        (repository.gemPropertyAtlas as? AtlasData.Ready)?.materials?.any {
            it.matchesWords(text.lowercase().split(' ').filter(String::isNotBlank))
        } == true)
    val tools = Toolkit.entries.filter { it.label.contains(text, true) || it.description.contains(text, true) }
        .takeIf { text.isNotEmpty() }.orEmpty()
    val diamondHits = remember(text, diamondLab) {
        if (text.length < 2) emptyList()
        else buildList {
            diamondLab.hues.filter { it.name.contains(text, true) }.take(4).forEach {
                add("Fancy Color Hue · ${it.name}" to it.name)
            }
            diamondLab.notableDiamonds.filter { it.name.contains(text, true) || it.giaColorGrade.contains(text, true) }.take(4).forEach {
                add("Notable Diamond · ${it.name}" to it.name)
            }
            diamondLab.diamondTypes.filter { it.typeCode.contains(text, true) || it.impurityStructure.contains(text, true) }.take(3).forEach {
                add("Diamond Type · ${it.typeCode}" to it.typeCode)
            }
            diamondLab.colorCauses.filter { it.name.contains(text, true) || it.defectCode.contains(text, true) }.take(3).forEach {
                add("Color Cause · ${it.name}" to it.defectCode)
            }
            diamondLab.terminology.filter { it.term.contains(text, true) }.take(3).forEach {
                add("Diamond Terminology · ${it.term}" to it.term)
            }
        }.distinctBy { it.first }.take(8)
    }
    val pearlHits = remember(text, pearlLab) {
        if (text.length < 2) emptyList()
        else buildList {
            pearlLab.species.filter { it.commonType.contains(text, true) || it.scientificName.contains(text, true) }.take(4).forEach {
                add("Pearl Species · ${it.commonType}" to it.commonType)
            }
            pearlLab.shapes.filter { it.name.contains(text, true) }.take(3).forEach {
                add("Pearl Shape · ${it.name}" to it.name)
            }
            pearlLab.treatmentsTesting.filter { it.name.contains(text, true) }.take(3).forEach {
                add("Pearl ID & Treatment · ${it.name}" to it.name)
            }
            pearlLab.terminology.filter { it.term.contains(text, true) }.take(3).forEach {
                add("Pearl Terminology · ${it.term}" to it.term)
            }
            if (listOf("strand", "momme", "graduated", "choker", "matinee", "opera").any { it.contains(text, true) }) {
                add("Pearl Strand & Weight Calculator" to "strand")
            }
        }.distinctBy { it.first }.take(8)
    }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            OutlinedTextField(query, { query = it }, singleLine = true,
                label = { Text("Search minerals, properties and tools") }, modifier = Modifier.fillMaxWidth())
        }
        if (diamondHits.isNotEmpty()) item { Text("Fancy Color Diamond Lab", style = MaterialTheme.typography.titleMedium) }
        items(diamondHits, key = { "diamond-lab-${it.first}" }) { (label, target) ->
            TextButton(onClick = { onTool(Toolkit.FancyDiamondLab, target) }) { Text(label) }
        }
        if (pearlHits.isNotEmpty()) item { Text("Pearl Laboratory", style = MaterialTheme.typography.titleMedium) }
        items(pearlHits, key = { "pearl-lab-${it.first}" }) { (label, target) ->
            TextButton(onClick = { onTool(Toolkit.PearlLab, target) }) { Text(label) }
        }
        if (references.isNotEmpty()) item { Text("Scientific references", style = MaterialTheme.typography.titleMedium) }
        items(references, key = { it.id }) {
            TextButton(onClick = { onReference(it.id) }) { Text(it.name) }
        }
        if (dictionary.isNotEmpty()) item { Text("Dictionary", style = MaterialTheme.typography.titleMedium) }
        items(dictionary, key = { "dictionary-${it.id}" }) { entry ->
            TextButton(onClick = { dictionaryNavigation(entry) }) { Text(entry.title) }
        }
        if (atlas || tools.isNotEmpty()) item { Text("Labs and tools", style = MaterialTheme.typography.titleMedium) }
        if (atlas) item { TextButton(onClick = onAtlas) { Text("Gem Property Atlas") } }
        items(tools, key = { "tool-${it.name}" }) { TextButton(onClick = { onTool(it, "") }) { Text(it.label) } }
        if (minerals.isNotEmpty()) item { Text("Mineral profiles", style = MaterialTheme.typography.titleMedium) }
        items(minerals, key = { it.mineral.id }) {
            TextButton(onClick = { onMineral(it.mineral.id) }) { Text(it.mineral.name) }
        }
        if (text.isNotEmpty() && diamondHits.isEmpty() && pearlHits.isEmpty() && references.isEmpty() && minerals.isEmpty() && dictionary.isEmpty() && !atlas && tools.isEmpty())
            item { Text("No matching references or tools.") }
    }
}

@Composable
internal fun FoundationReference(repository: ScienceRepository, id: String,
    onReference: (String) -> Unit, onMineral: (Long) -> Unit) {
    val catalog = repository.foundation
    val entity = catalog.entities[id]
    val anchor = catalog.legacyAnchor(id)
    val mineral by produceState<Long?>(null, repository, anchor) {
        value = anchor?.let { repository.exactMineralId(it.name) }
    }
    ToolPage {
        if (entity == null) {
            Text("Scientific reference unavailable.")
            return@ToolPage
        }
        Text(entity.name, style = MaterialTheme.typography.headlineSmall)
        Text("${entity.kind.replaceFirstChar(Char::uppercase)} · ${catalog.revision}")
        mineral?.let { key ->
            TextButton(onClick = { onMineral(key) }) { Text("Open ${anchor?.name} mineral profile") }
        }
        for (row in catalog.forEntity(id)) {
            val source = catalog.sources.getValue(row.source)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(row.property, style = MaterialTheme.typography.titleMedium)
                    DictionaryLink(row.property)
                    SelectionContainerText(row.value + if (row.wavelength == null) "" else " nm")
                    Text(row.context)
                    SourceAttributionLine(listOf(
                        SourceReferenceDetail(
                            title = formatCleanSourceLabel(source.edition),
                            authorOrInstitution = source.issuer,
                            pageOrChart = source.locator.takeIf(String::isNotBlank),
                            applicabilityNotes = source.url.takeIf(String::isNotBlank),
                        )
                    ))
                }
            }
        }
        for (relation in catalog.related(id)) {
            val other = catalog.entities.getValue(if (relation.subject == id) relation.target else relation.subject)
            val label = when {
                relation.kind == "reported_treatment_case" -> "Related published case"
                relation.subject == id -> "Parent mineral"
                else -> "Gem variety"
            }
            TextButton(onClick = { onReference(other.id) }) { Text("$label · ${other.name}") }
        }
    }
}
