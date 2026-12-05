package com.roshanravan.mineralatlas

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp

internal val LocalDictionaryNavigation = staticCompositionLocalOf<(DictionaryEntry) -> Unit> { {} }

@Composable
internal fun DictionaryLink(term: String) {
    val entry = gemDictionary.exact(term) ?: return
    val open = LocalDictionaryNavigation.current
    TextButton(onClick = { open(entry) }) { Text("Define ${entry.title}") }
}

@Composable
internal fun DictionaryScreen(repository: ScienceRepository, personal: PreferencesRepository, initial: String,
    optical: Boolean, onProfile: (Long) -> Unit) {
    val preferences by personal.state.collectAsState()
    var query by rememberSaveable(initial) { mutableStateOf(initial) }
    var category by rememberSaveable(optical) { mutableStateOf(if (optical) DictionaryCategory.Optics else null) }
    var letter by rememberSaveable { mutableStateOf<Char?>(null) }
    var menu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<DictionaryStatus?>(null) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable(initial) { mutableStateOf(gemDictionary.exact(initial)?.id) }
    var shown by rememberSaveable(query, category, letter, status, savedOnly) { mutableIntStateOf(60) }
    val bookmarks = preferences.dictionaryBookmarks
    val matches by produceState<List<DictionaryEntry>?>(null, query, category, letter, status) {
        value = withContext(Dispatchers.Default) { gemDictionary.search(query, category, letter, status) }
    }
    val results = remember(matches, savedOnly, bookmarks) {
        matches.orEmpty().filter { !savedOnly || it.id in bookmarks }
    }
    val list = rememberLazyListState()
    LaunchedEffect(query, category, letter, status, savedOnly) { list.scrollToItem(0) }
    val open = LocalDictionaryNavigation.current
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        OutlinedTextField(query, { query = it; letter = null }, singleLine = true,
            label = { Text("Search dictionary") }, modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                if (query.isNotEmpty()) TextButton(onClick = { query = ""; expanded = null }) { Text("Clear") }
            })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                TextButton(onClick = { menu = true }) { Text(category?.label ?: "All categories") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("All categories") }, onClick = { category = null; menu = false })
                    gemDictionary.entries.flatMap { it.additionalCategories + it.category }.distinct().sortedBy { it.label }.forEach { selected ->
                        DropdownMenuItem(text = { Text(selected.label) }, onClick = { category = selected; menu = false })
                    }
                }
            }
            Text(if (results.size == 1) "1 entry" else "${results.size} entries",
                Modifier.padding(top = 14.dp), style = MaterialTheme.typography.labelMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                TextButton(onClick = { statusMenu = true }) { Text(status?.label ?: "All statuses") }
                DropdownMenu(statusMenu, { statusMenu = false }) {
                    DropdownMenuItem(text = { Text("All statuses") }, onClick = { status = null; statusMenu = false })
                    DictionaryStatus.entries.forEach { selected ->
                        DropdownMenuItem(text = { Text(selected.label) }, onClick = { status = selected; statusMenu = false })
                    }
                }
            }
            FilterChip(savedOnly, { savedOnly = !savedOnly }, { Text("Bookmarks") })
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(letter == null, { letter = null }, { Text("A–Z") }) }
            items(('A'..'Z').toList()) { initial ->
                FilterChip(letter == initial, { letter = initial }, { Text(initial.toString()) })
            }
        }
        HorizontalDivider()
        LazyColumn(state = list) {
            if (matches != null && results.isEmpty()) item { Text("No matching entries.", Modifier.padding(vertical = 12.dp)) }
            items(results.take(shown), key = { it.id }) { entry ->
                val visible = expanded == entry.id
                ListItem(headlineContent = { Text(entry.title) },
                    supportingContent = { Text(listOfNotNull(entry.category.label,
                        entry.status.label.takeIf { entry.status != DictionaryStatus.Current }).joinToString(" · ")) },
                    trailingContent = { Text(if (visible) "−" else "+",
                        color = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable(onClickLabel = if (visible) "Collapse definition" else "Expand definition") {
                        expanded = if (visible) null else entry.id
                    })
                if (visible) DictionaryDefinition(entry, repository, open, onProfile, entry.id in bookmarks) {
                    personal.update { it.withDictionaryBookmark(entry.id) }
                }
                HorizontalDivider()
            }
            if (shown < results.size) item {
                TextButton(onClick = { shown += 60 }) { Text("Load more") }
            }
        }
    }
}

@Composable
private fun DictionaryDefinition(entry: DictionaryEntry, repository: ScienceRepository,
    onEntry: (DictionaryEntry) -> Unit, onProfile: (Long) -> Unit, bookmarked: Boolean, toggle: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(entry.definition)
        entry.senses.forEach { sense ->
            Text(sense.label, style = MaterialTheme.typography.titleSmall)
            Text(sense.definition)
            sense.citation?.takeUnless { it in entry.citations }?.let { DictionaryCitationText(it) }
        }
        val citations = (entry.citations + entry.senses.mapNotNull { it.citation }).distinct()
        val shareText = (listOf(entry.title, entry.definition) + entry.senses.map { "${it.label}: ${it.definition}" } +
            citations.map { "${it.author}, ${it.edition}, PDF pp. ${it.pages.joinToString()}" }).joinToString("\n")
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
        entry.citations.forEach { DictionaryCitationText(it) }
        entry.pronunciation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (entry.aliases.isNotEmpty()) Text("Also called ${entry.aliases.joinToString()}", style = MaterialTheme.typography.bodySmall)
        if (entry.abbreviations.isNotEmpty()) Text("Abbreviation ${entry.abbreviations.joinToString()}", style = MaterialTheme.typography.bodySmall)
        entry.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        for (name in entry.related) {
            gemDictionary.exact(name)?.let { next ->
                TextButton(onClick = { onEntry(next) }) { Text("See ${next.title}") }
            }
        }
        for (profile in entry.profiles) MineralReferenceLink(repository, profile, onProfile)
        if (entry.pages.isNotEmpty()) Text(
            "Historical reference · Robert M. Shipley, Dictionary of Gems and Gemology · PDF pp. ${entry.pages.joinToString()}",
            style = MaterialTheme.typography.bodySmall)
        entry.source?.let { source -> TextButton(onClick = { uri.openUri(source) }) { Text("GIA reference · online") } }
    }
}

@Composable
private fun DictionaryCitationText(citation: DictionaryCitation) {
    Text("${citation.author} · ${citation.edition} · PDF pp. ${citation.pages.joinToString()}",
        style = MaterialTheme.typography.bodySmall)
}
