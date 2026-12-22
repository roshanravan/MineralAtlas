package com.roshanravan.mineralatlas

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

internal val LocalDictionaryNavigation = staticCompositionLocalOf<(DictionaryHit) -> Unit> { {} }

internal val LocalDictionaryStore = staticCompositionLocalOf<DictionaryStore> { error("Dictionary store unavailable") }

@Composable
internal fun DictionaryLink(term: String) {
    val store = LocalDictionaryStore.current
    val match by produceState<DictionaryHit?>(null, store, term) { value = store.exact(term) }
    val entry = match ?: return
    DictionaryEntryLink(entry)
}

@Composable
internal fun DictionaryEntryLink(entry: DictionaryHit) {
    val open = LocalDictionaryNavigation.current
    TextButton(onClick = { open(entry) }) { Text("Define ${entry.title}") }
}

@Composable
internal fun DictionaryScreen(repository: ScienceRepository, personal: PreferencesRepository, initial: String,
    optical: Boolean, onProfile: (Long) -> Unit) {
    val preferences by personal.state.collectAsState()
    var query by rememberSaveable(initial) { mutableStateOf(initial.substringBefore('\n')) }
    var category by rememberSaveable(optical) { mutableStateOf(if (optical) DictionaryCategory.Optics else null) }
    var letter by rememberSaveable { mutableStateOf<Char?>(null) }
    var menu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<DictionaryStatus?>(null) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable(initial) { mutableStateOf(initial.substringAfter('\n', dictionaryKey(initial)).ifBlank { null }) }
    var pageNumber by rememberSaveable(query, category, letter, status, savedOnly) { mutableIntStateOf(0) }
    val bookmarks = preferences.dictionaryBookmarks
    val filters = DictionaryQuery(query, category, letter, status, bookmarks.takeIf { savedOnly })
    val matches by produceState<DictionaryPage?>(null, filters, pageNumber) {
        value = null
        value = repository.dictionary.page(filters, offset = pageNumber * 60)
    }
    val results = matches?.rows.orEmpty()
    val total = matches?.total ?: 0
    val list = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(query, category, letter, status, savedOnly, pageNumber) { list.scrollToItem(0) }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        OutlinedTextField(query, { query = it; letter = null }, singleLine = true,
            label = { Text("Search dictionary") }, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                keyboardController?.hide()
                focusManager.clearFocus()
            }),
            trailingIcon = {
                if (query.isNotEmpty()) TextButton(onClick = { query = ""; expanded = null }) { Text("Clear") }
            })
        ResponsiveActionRow {
            Box {
                TextButton(onClick = { menu = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel(category?.label ?: "All categories")
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("All categories") }, onClick = { category = null; menu = false })
                    DictionaryCategory.entries.sortedBy { it.label }.forEach { selected ->
                        DropdownMenuItem(text = { Text(selected.label) }, onClick = { category = selected; menu = false })
                    }
                }
            }
            Box {
                TextButton(onClick = { statusMenu = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel(status?.label ?: "All statuses")
                }
                DropdownMenu(statusMenu, { statusMenu = false }) {
                    DropdownMenuItem(text = { Text("All statuses") }, onClick = { status = null; statusMenu = false })
                    DictionaryStatus.entries.forEach { selected ->
                        DropdownMenuItem(text = { Text(selected.label) }, onClick = { status = selected; statusMenu = false })
                    }
                }
            }
            FilterChip(savedOnly, { savedOnly = !savedOnly }, { NoWrapLabel("Bookmarks") })
        }
        Text(
            if (total == 1) "1 entry" else "$total entries",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(letter == null, { letter = null }, { Text("A–Z") }) }
            items(('A'..'Z').toList()) { initial ->
                FilterChip(letter == initial, { letter = initial }, { Text(initial.toString()) })
            }
        }
        HorizontalDivider()
        LazyColumn(state = list) {
            if (matches != null && results.isEmpty()) item { Text("No matching entries.", Modifier.padding(vertical = 12.dp)) }
            items(results, key = { it.id }) { entry ->
                val visible = expanded == entry.id
                ListItem(headlineContent = { Text(entry.title) },
                    supportingContent = { Text(listOfNotNull(entry.match, entry.category.label,
                        entry.status.label.takeIf { entry.status != DictionaryStatus.Current }).joinToString(" · ")) },
                    trailingContent = { Text(if (visible) "−" else "+",
                        color = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable(onClickLabel = if (visible) "Collapse definition" else "Expand definition") {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        expanded = if (visible) null else entry.id
                    })
                if (visible) {
                    val details by produceState<DictionaryEntry?>(null, entry.id) {
                        value = repository.dictionary.detail(entry.id)
                    }
                    details?.let { definition -> DictionaryDefinition(definition, repository, onProfile, entry.id in bookmarks) {
                        personal.update { it.withDictionaryBookmark(entry.id) }
                    } }
                }
                HorizontalDivider()
            }
            if (pageNumber > 0 || (pageNumber + 1) * 60 < total) item {
                Row {
                    TextButton(onClick = { pageNumber-- }, enabled = pageNumber > 0) { Text("Previous page") }
                    TextButton(onClick = { pageNumber++ }, enabled = (pageNumber + 1) * 60 < total) { Text("Next page") }
                }
            }
        }
    }
}

@Composable
private fun DictionaryDefinition(entry: DictionaryEntry, repository: ScienceRepository,
    onProfile: (Long) -> Unit, bookmarked: Boolean, toggle: () -> Unit) {
    val context = LocalContext.current
    val properties by produceState(emptyList<ScientificSection>(), repository, entry.id) {
        value = repository.dictionaryProperties(entry)
    }
    val citations = entry.localReferences() + properties.mapNotNull { section ->
        if (section.title.startsWith("GIA ")) DictionaryCitation("Gemological Institute of America",
            section.title.removePrefix("GIA "), emptyList()) else null
    }
    val shareText = (listOf(entry.title, entry.definition).filter(String::isNotBlank) +
        entry.senses.map { "${it.label}: ${it.definition}" } +
        properties.flatMap { section -> listOf(section.title) + section.fields.map { "${it.label}: ${it.value}" } }).joinToString("\n")
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (entry.definition.isNotBlank()) Text(entry.definition)
        entry.senses.forEach { sense ->
            Text(sense.label, style = MaterialTheme.typography.titleSmall)
            Text(sense.definition)
        }
        Row {
            CopyValue(shareText, "Copy")
            TextButton(onClick = {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }, null))
            }) { Text("Share") }
            TextButton(onClick = toggle) { Text(if (bookmarked) "Remove bookmark" else "Bookmark") }
        }
        entry.pronunciation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (properties.isNotEmpty()) ExpandableSection("Scientific properties") {
            properties.forEach { section ->
                Text(section.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(vertical = 4.dp))
                section.fields.forEach { field ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(field.label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(field.value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        for (profile in entry.profiles) MineralReferenceLink(repository, profile, onProfile)
        if (entry.category == DictionaryCategory.Cutting) {
            val matchedClassicCut by produceState<CutReference?>(null, context, entry.title) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    findClassicCutForGlossaryTerm(entry.title, loadCutManifest(context))
                }
            }
            matchedClassicCut?.let { classicCut ->
                ClassicDiamondReferenceCard(
                    cutId = classicCut.id,
                    title = "${classicCut.displayName} — Classic Illustration",
                    caption = classicCut.description ?: "Restored classic pinkish diamond cut illustration for ${entry.title}.",
                    showSideProfileByDefault = false,
                    initiallyExpanded = false,
                )
            }
            CutReferenceLink(entry.title)
        }
        if ((entry.related + entry.aliases + entry.abbreviations).isNotEmpty()) ExpandableSection("Related terminology") {
            if (entry.aliases.isNotEmpty()) Text("Alternative names · ${entry.aliases.joinToString()}")
            if (entry.abbreviations.isNotEmpty()) Text("Abbreviations · ${entry.abbreviations.joinToString()}")
            for (name in entry.related) {
                val target by produceState<DictionaryHit?>(null, repository, name) { value = repository.dictionary.exact(name) }
                val open = LocalDictionaryNavigation.current
                val match = target
                if (match == null) Text(name) else TextButton(onClick = { open(match) }) { Text(match.title) }
            }
        }
        if (entry.historicalNames.isNotEmpty() || entry.note != null) ExpandableSection("Historical information") {
            if (entry.historicalNames.isNotEmpty()) Text("Names in the historical catalog · ${entry.historicalNames.joinToString()}")
            entry.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if (citations.isNotEmpty()) {
            SourceAttributionLine(
                references = citations.map(DictionaryCitation::toReferenceDetail),
            )
        }
    }
}

private fun DictionaryCitation.display(): String =
    listOfNotNull(author, formatCleanSourceLabel(edition), pages.takeIf { it.isNotEmpty() }?.let { "pp. ${it.joinToString()}" }).joinToString(" · ")

private fun DictionaryEntry.localReferences(): List<DictionaryCitation> {
    val reference = when {
        source?.contains("gia.edu/gem-treatment") == true -> "Gemological Institute of America" to "An Introduction to Gem Treatments"
        source?.contains("gia.edu/gia-about/4cs") == true -> "Gemological Institute of America" to "Diamond 4Cs · Carat Weight"
        source?.contains("gia.edu/") == true -> "Gemological Institute of America" to "Gem Encyclopedia"
        source?.contains("cnmnc.units.it") == true -> "International Mineralogical Association" to "Commission on New Minerals, Nomenclature and Classification"
        source?.contains("iupac.org") == true -> "International Union of Pure and Applied Chemistry" to "Periodic Table of the Elements"
        else -> null
    }
    return (citations + senses.mapNotNull { it.citation } +
        listOfNotNull(reference?.let { DictionaryCitation(it.first, it.second, emptyList()) },
            pages.takeIf { it.isNotEmpty() }?.let {
                DictionaryCitation("Robert M. Shipley", "Dictionary of Gems and Gemology", it)
            })).distinct()
}
