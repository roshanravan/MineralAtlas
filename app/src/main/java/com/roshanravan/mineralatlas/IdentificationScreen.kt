package com.roshanravan.mineralatlas

import android.os.Bundle
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private val laboratoryProperties = setOf(Diagnostic.Absorption, Diagnostic.Fluorescence, Diagnostic.Magnification)
private const val disclaimer = "Property matches suggest possible candidates. Laboratory testing is needed for definitive identification."

private sealed interface CatalogState {
    data object Loading : CatalogState
    data object Unavailable : CatalogState
    data object Failed : CatalogState
    data class Ready(val catalog: List<IdentificationRecord>) : CatalogState
}

@Composable
internal fun IdentificationScreen(
    repository: ScienceRepository, history: IdentificationHistory, preferences: AtlasPreferences,
    onMode: (IdentifyMode) -> Unit, onLayout: (BrowseLayout) -> Unit, onFavorite: (Long) -> Unit, onOpen: (Long) -> Unit,
    onCompare: (Long) -> Unit, onAtlas: (String) -> Unit, onAtlasMeasurements: (Map<AtlasNumber, Interval>) -> Unit, transferredReading: Bundle?, onTransferHandled: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf(Bundle()) }
    var submitted by rememberSaveable { mutableStateOf<Bundle?>(null) }
    val mode = preferences.identifyMode
    var strict by rememberSaveable { mutableStateOf(false) }
    var sessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val sessions by history.sessions.collectAsState()
    val catalog by produceState<CatalogState>(CatalogState.Loading, repository) {
        value = try {
            repository.identificationCatalog()?.let { CatalogState.Ready(it) } ?: CatalogState.Unavailable
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            CatalogState.Failed
        }
    }
    LaunchedEffect(transferredReading) {
        val reading = transferredReading ?: return@LaunchedEffect
        draft = Bundle(draft).apply {
            Diagnostic.entries.filter { reading.containsKey(it.name) }.forEach { property ->
                remove("${property.name}.high")
                remove("${property.name}.tolerance")
            }
            putAll(reading)
        }
        onMode(IdentifyMode.Gemology)
        submitted = null
        sessionId = null
        saved = false
        showHistory = false
        onTransferHandled()
    }
    fun change(key: String, value: String) {
        draft = Bundle(draft).apply { if (value.isBlank()) remove(key) else putString(key, value) }
        saved = false
    }
    fun save() {
        sessionId = history.save(draft, mode != IdentifyMode.Quick, strict, sessionId, mode)
        saved = true
    }

    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
        title = { Text("Clear identification history?") },
        text = { Text("All saved identification sessions on this device will be removed.") },
        confirmButton = { TextButton(onClick = {
            history.clear()
            sessionId = null
            saved = false
            confirmClear = false
        }) { Text("Clear history") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })

    if (showHistory) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("Identification history", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { showHistory = false }) { Text("Back to identification") }
            }
            if (sessions.isEmpty()) item { Text("No saved sessions.") }
            items(sessions, key = { it.id }) { session ->
                OutlinedCard {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(session.timestamp)),
                            style = MaterialTheme.typography.titleSmall)
                        val values = session.draft().observations()
                        Text(values.entries.joinToString(" · ") { "${it.key.label} ${it.value.display()}" })
                        Row {
                            TextButton(onClick = {
                                draft = session.draft()
                                onMode(session.mode)
                                strict = session.strict
                                sessionId = session.id
                                saved = true
                                attempted = false
                                submitted = null
                                showHistory = false
                            }) { Text("Open session") }
                            TextButton(onClick = {
                                history.delete(session.id)
                                if (sessionId == session.id) { sessionId = null; saved = false }
                            }) { Text("Delete session") }
                        }
                    }
                }
            }
            if (sessions.isNotEmpty()) item {
                TextButton(onClick = { confirmClear = true }) { Text("Clear identification history") }
            }
        }
        return
    }

    val available = catalog
    if (available !is CatalogState.Ready) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (available) {
                CatalogState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                CatalogState.Unavailable -> Text("Identification requires the scientific database in the private build.")
                CatalogState.Failed -> Text("Unable to read identification properties.")
                else -> Unit
            }
            TextButton(onClick = { showHistory = true }) { Text("Identification history") }
        }
        return
    }
    val catalogOptions = remember(available) {
        Diagnostic.entries.associateWith { property ->
            available.catalog.flatMap { it.references(property) }
        }
    }
    val active = submitted
    if (active != null) {
        val observations = remember(active) { active.observations() }
        val results by produceState<List<IdentificationResult>?>(null, available, active, strict, mode) {
            value = withContext(Dispatchers.Default) { identify(available.catalog, observations, strict, mode) }
        }
        CandidateResults(repository, results, observations.keys, preferences, saved, mode,
            onLayout = onLayout, onFavorite = onFavorite, onOpen = onOpen,
            onEdit = { submitted = null }, onSave = ::save,
            onHistory = { showHistory = true }, onCompare = onCompare, onAtlas = onAtlas,
            onAtlasMeasurements = {
                val ranges = AtlasNumber.entries.mapNotNull { property ->
                    val observation = observations[property.diagnostic] as? Observation.Reading ?: return@mapNotNull null
                    val expandedRange = observation.range.expanded(observation.tolerance)
                    property to Interval(expandedRange.low.coerceAtLeast(property.limits.start),
                        expandedRange.high.coerceAtMost(property.limits.endInclusive))
                }.toMap()
                if (ranges.isNotEmpty()) onAtlasMeasurements(ranges)
            }, hasAtlasMeasurements = observations.keys.any { diagnostic -> AtlasNumber.entries.any { it.diagnostic == diagnostic } })
        return
    }

    val observations = remember(draft) { draft.observations() }
    val invalid = Diagnostic.entries.filter { property ->
        property.limits != null && listOf(property.name, "${property.name}.high", "${property.name}.tolerance")
            .any { !draft.getString(it).isNullOrBlank() } && property !in observations
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text(mode.heading, style = MaterialTheme.typography.titleLarge)
                Text(disclaimer, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdentifyMode.entries.forEach { option ->
                        FilterChip(mode == option, { onMode(option); saved = false }, { Text(option.name) })
                    }
                }
                TextButton(onClick = { showHistory = true }) { Text("Identification history") }
                Text("Use observations and existing measurements. Scratch and streak tests can damage specimens and polished gems.",
                    style = MaterialTheme.typography.bodySmall)
                IdentificationSection("Catalog coverage", initiallyExpanded = false) {
                    Text("${available.catalog.size} eligible catalog records")
                    catalogOptions.filterValues { it.isNotEmpty() }.forEach { (property, records) ->
                        Text("${property.label} · ${records.size} records")
                    }
                    Text("Specific gravity uses its own source readings. Legacy density is not used as specific gravity.")
                }
            }
            val categories = identifySections(mode).map { (name, properties) -> name to properties.filter {
                it.limits != null || catalogOptions.getValue(it).isNotEmpty() || it == Diagnostic.CrystalSystem
            } }
            categories.filter { it.second.isNotEmpty() }.forEach { (heading, properties) ->
                item(key = heading) {
                    IdentificationSection(heading, initiallyExpanded = heading == categories.first().first,
                        preferenceKey = "${mode.name}.$heading", activeCount = properties.count { it in observations }) {
                        properties.forEach { property ->
                            CriteriaField(property, draft, catalogOptions.getValue(property), attempted && property in invalid, ::change)
                        }
                    }
                }
            }
            item {
                IdentificationSection("Review selected criteria", initiallyExpanded = false) {
                    observations.forEach { (property, value) ->
                        Text("${property.label} · ${value.display()}")
                        TextButton(onClick = {
                            draft = Bundle(draft).apply {
                                remove(property.name)
                                remove("${property.name}.high")
                                remove("${property.name}.tolerance")
                            }
                            saved = false
                        }) { Text("Clear ${property.label}") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!strict, { strict = false; saved = false }, { Text("Flexible") })
                    FilterChip(strict, { strict = true; saved = false }, { Text("Strict") })
                }
                if (strict) Text("Strict tests compatibility with available evidence. Missing values stay unavailable.")
                Row {
                    TextButton(onClick = {
                        draft = Bundle()
                        sessionId = null
                        saved = false
                        attempted = false
                    }) { Text("Clear All") }
                    TextButton(onClick = ::save, enabled = observations.isNotEmpty() && invalid.isEmpty() && !saved) {
                        Text(if (saved) "Session saved" else "Save session")
                    }
                }
            }
        }
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                val summary = observations.entries.joinToString(" · ") { "${it.key.label} ${it.value.display()}" }
                Text(if (summary.isEmpty()) "Select at least one known property." else "${observations.size} selected · $summary",
                    maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                if (observations.keys.any { property -> identifySections(mode).none { property in it.second } }) {
                    Text("Criteria from other modes remain active.", style = MaterialTheme.typography.bodySmall)
                }
                if (attempted && invalid.isNotEmpty()) Text("Check ${invalid.joinToString { it.label }}.",
                    color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    attempted = true
                    if (observations.isNotEmpty() && invalid.isEmpty()) {
                        focus.clearFocus()
                        submitted = Bundle(draft)
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(mode.action) }
            }
        }
    }
}

@Composable
private fun IdentificationSection(
    heading: String, initiallyExpanded: Boolean, preferenceKey: String? = null,
    activeCount: Int? = null, content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val storage = remember(context) { context.getSharedPreferences("identify_sections", Context.MODE_PRIVATE) }
    var expanded by rememberSaveable(heading, preferenceKey) {
        mutableStateOf(preferenceKey?.let { storage.getBoolean(it, initiallyExpanded) } ?: initiallyExpanded)
    }
    OutlinedCard {
        Column(Modifier.padding(8.dp)) {
            TextButton(onClick = {
                expanded = !expanded
                preferenceKey?.let { storage.edit().putBoolean(it, expanded).apply() }
            }, modifier = Modifier.fillMaxWidth()) {
                val count = activeCount?.let { " · $it selected" }.orEmpty()
                Text("$heading$count   ${if (expanded) "−" else "+"}")
            }
            if (expanded) Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CriteriaField(
    property: Diagnostic, draft: Bundle, records: List<RecordedProperty>, invalid: Boolean, onChange: (String, String) -> Unit
) {
    val name = property.name
    val current = draft.criterionText(property)
    var info by rememberSaveable(property.name) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(property.label, style = MaterialTheme.typography.titleSmall)
        IconButton(onClick = { info = true }) { Icon(Icons.Default.Info, "About ${property.label}") }
    }
    if (info) AlertDialog(onDismissRequest = { info = false }, title = { Text(property.label) },
        text = { Column {
            Text(if (property.limits == null) "Select an observation supported by examination of the specimen."
                else "Enter a measured value or interval with its tolerance. Leave unmeasured criteria blank.")
            DictionaryLink(property.label.substringBefore(" ("))
        } }, confirmButton = { TextButton(onClick = { info = false }) { Text("Close") } })
    val domain = property.limits
    if (domain != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(current, { onChange(name, it) }, modifier = Modifier.weight(1f),
                label = { Text("Reading or min.") }, singleLine = true, isError = invalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            val upper = "$name.high"
            OutlinedTextField(draft.getString(upper).orEmpty(), { onChange(upper, it) }, modifier = Modifier.weight(1f),
                label = { Text("Max. (optional)") }, singleLine = true, isError = invalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        val tolerance = "$name.tolerance"
        OutlinedTextField(draft.getString(tolerance).orEmpty(), { onChange(tolerance, it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Tolerance ±") }, placeholder = { Text(property.defaultTolerance.toString()) },
            singleLine = true, isError = invalid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Text("Range ${domain.start}–${domain.endInclusive}. Leave blank if untested.",
            style = MaterialTheme.typography.bodySmall)
    } else {
        val choices = remember(property, records) {
            if (property == Diagnostic.CrystalSystem)
                CrystalSystem.entries.map { normalizeQuery(it.label) } + "amorphous"
            else records.flatMap { it.terms }.distinct().sorted()
        }
        val selected = current.split(',').filter(String::isNotBlank)
        var filter by rememberSaveable(property.name) { mutableStateOf("") }
        val displayed = if (choices.size <= 18) choices else {
            OutlinedTextField(filter, { filter = it }, label = { Text("Filter observation choices") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            (selected + choices.filter { it.contains(filter.trim(), ignoreCase = true) }.take(18)).distinct()
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FilterChip(selected.isEmpty(), { onChange(name, "") }, { Text("Unknown") })
            displayed.forEach { option ->
                val swatch = if (property == Diagnostic.Color || property == Diagnostic.Streak) identificationColorSwatch(option) else null
                FilterChip(
                    selected = option in selected,
                    onClick = {
                        val values = if (option in selected) selected - option
                        else if (property == Diagnostic.Color || property in laboratoryProperties) selected + option else listOf(option)
                        onChange(name, values.joinToString(","))
                    },
                    label = { Text(if (option == "amorphous") "Amorphous (structural category)"
                        else if (option == "cubic (isometric)") "Cubic (Isometric)" else option.replaceFirstChar(Char::uppercase)) },
                    leadingIcon = swatch?.let { color ->
                        {
                            Box(
                                Modifier.size(14.dp)
                                    .background(color, CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }
                )
            }
        }
    }
}

private fun identificationColorSwatch(name: String): Color? = when (normalizeQuery(name)) {
    "black" -> Color(0xFF1A1A1A)
    "blue" -> Color(0xFF2B6CB0)
    "brown" -> Color(0xFF8B5A2B)
    "colorless" -> Color(0xFFF5F8FA)
    "gray", "grey" -> Color(0xFF8A949E)
    "green" -> Color(0xFF2F855A)
    "orange" -> Color(0xFFDD6B20)
    "pink" -> Color(0xFFED64A6)
    "purple" -> Color(0xFF805AD5)
    "red" -> Color(0xFFC53030)
    "violet" -> Color(0xFF6B46C1)
    "white" -> Color(0xFFFFFFFF)
    "yellow" -> Color(0xFFECC94B)
    else -> null
}

@Composable
private fun CandidateResults(
    repository: ScienceRepository, results: List<IdentificationResult>?, used: Set<Diagnostic>,
    preferences: AtlasPreferences, saved: Boolean, mode: IdentifyMode, onLayout: (BrowseLayout) -> Unit,
    onFavorite: (Long) -> Unit, onOpen: (Long) -> Unit, onEdit: () -> Unit, onSave: () -> Unit,
    onHistory: () -> Unit, onCompare: (Long) -> Unit, onAtlas: (String) -> Unit,
    onAtlasMeasurements: () -> Unit, hasAtlasMeasurements: Boolean
) {
    var selection by rememberSaveable { mutableStateOf(ResultBand.Strong.name) }
    var fullScope by rememberSaveable { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    val groups = remember(results, mode, fullScope) {
        results.orEmpty().filter { mode != IdentifyMode.Gemology || fullScope || it.record.gemReference }.groupBy { it.band() }
    }
    val band = ResultBand.valueOf(selection).takeIf { it in groups } ?: ResultBand.entries.firstOrNull { it in groups } ?: ResultBand.Strong
    val supported = groups[ResultBand.Strong].orEmpty() + groups[ResultBand.Partial].orEmpty()
    val detail = remember(results, detailId) { results?.find { it.record.mineral.id == detailId } }
    if (detail != null) AlertDialog(
        onDismissRequest = { detailId = null },
        title = { Text(detail.record.mineral.name) },
        text = { LazyColumn { item { CandidateCard(repository, detail, preferences, onFavorite, onOpen, onCompare, onAtlas, showName = false) } } },
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        confirmButton = { TextButton(onClick = { detailId = null }) { Text("Close") } }
    )
    val shown = groups[band].orEmpty()
    val checks = remember(results, used) { suggestedChecks(results.orEmpty(), used) }
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(results?.let { "${supported.size} supported candidates" } ?: "Matching minerals", style = MaterialTheme.typography.titleLarge)
            Text(disclaimer, style = MaterialTheme.typography.bodySmall)
            Row {
                TextButton(onClick = onEdit) { Text("Edit Search Criteria") }
                TextButton(onClick = onSave, enabled = !saved) { Text(if (saved) "Session saved" else "Save session") }
            }
            TextButton(onClick = onHistory) { Text("Identification history") }
            if (hasAtlasMeasurements) TextButton(onClick = onAtlasMeasurements) { Text("Compare measurements in Gem Property Atlas") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrowseLayout.entries.forEach { layout ->
                    FilterChip(layout == preferences.layout, { onLayout(layout) }, { Text(layout.label) })
                }
            }
            if (results == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (results?.isEmpty() == true) Text("No candidates met these criteria. Edit the criteria or use Flexible matching.")
            if (mode == IdentifyMode.Gemology) FilterChip(fullScope, { fullScope = !fullScope }, { Text("Include full mineral catalog") })
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ResultBand.entries.forEach { option ->
                    val count = groups[option]?.size ?: 0
                    FilterChip(band == option, { selection = option.name }, { Text("${option.label} · $count") },
                        enabled = count > 0)
                }
            }
            if (band == ResultBand.Strong && checks.isNotEmpty()) IdentificationSection("Candidate differences to check", initiallyExpanded = false) {
                checks.forEach { difference ->
                    Text(difference.property.label, style = MaterialTheme.typography.titleSmall)
                    Text(difference.first)
                    Text(difference.second)
                    Text("The reference values do not overlap for these two candidates.", style = MaterialTheme.typography.bodySmall)
                }
                Text("Consult existing measurements where possible and avoid tests that can damage the specimen.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (preferences.layout == BrowseLayout.Grid) {
        LazyVerticalGrid(GridCells.Adaptive(145.dp), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) { header() }
            items(shown, key = { it.record.mineral.id }) { candidate ->
                CompactCandidate(repository, candidate) { detailId = candidate.record.mineral.id }
            }
        }
    } else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { header() }
        items(shown, key = { it.record.mineral.id }) { candidate ->
            CompactCandidate(repository, candidate) { detailId = candidate.record.mineral.id }
        }
    }
}

@Composable
private fun CompactCandidate(repository: ScienceRepository, result: IdentificationResult, onDetails: () -> Unit) {
    OutlinedCard(onClick = onDetails, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Thumbnail(repository, result.record.mineral, Modifier.size(34.dp))
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(result.record.mineral.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall)
                result.record.species?.let { Text(it, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                Text("${result.quality} · ${result.comparable}/${result.evidence.size}",
                    maxLines = 2, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CandidateCard(
    repository: ScienceRepository, result: IdentificationResult, preferences: AtlasPreferences,
    onFavorite: (Long) -> Unit, onOpen: (Long) -> Unit, onCompare: (Long) -> Unit, onAtlas: (String) -> Unit, showName: Boolean = true
) {
    val mineral = result.record.mineral
    val profile = result.record.profileId
    val favorite = profile != null && profile in preferences.favorites
    OutlinedCard {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumbnail(repository, mineral, Modifier.size(52.dp))
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    if (showName) Text(mineral.name, style = MaterialTheme.typography.titleMedium)
                    mineral.formula?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    result.record.species?.let { Text("Species · $it", style = MaterialTheme.typography.bodySmall) }
                }
                if (profile != null) IconButton(onClick = { onFavorite(profile) }) {
                    Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (favorite) "Remove ${mineral.name} from favorites" else "Add ${mineral.name} to favorites")
                }
            }
            Text(result.quality, style = MaterialTheme.typography.titleSmall)
            Text("${result.comparable} of ${result.evidence.size} properties comparable", style = MaterialTheme.typography.bodySmall)
            Text("${result.matches} matches · ${result.partial} partial · ${result.conflicts} conflicts · ${result.unavailable} unavailable",
                style = MaterialTheme.typography.bodySmall)
            result.evidence.filter { it.status == MatchStatus.Exact || it.status == MatchStatus.Partial }
                .joinToString(", ") { it.property.label }.takeIf(String::isNotBlank)?.let {
                    Text("Supporting properties: $it", style = MaterialTheme.typography.bodySmall)
                }
            IdentificationSection("Match explanation", initiallyExpanded = false) {
                result.evidence.forEach { entry ->
                    Text("${entry.property.label} · ${entry.status.label}", style = MaterialTheme.typography.titleSmall)
                    Text("Observed ${entry.observation.display()}")
                    if (entry.observation is Observation.Reading) Text("Tolerance ±${entry.observation.tolerance}")
                    if (entry.references.isEmpty()) Text("No comparable local reference")
                    entry.references.forEach { (reference, agreement) ->
                        Text("${reference.display} · ${if (agreement == MatchStatus.Missing) "Inconclusive" else agreement.label}")
                        Text(formatCleanSourceLabel(reference.source), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val used = result.evidence.map { it.property }.toSet()
            val next = listOf(Diagnostic.RefractiveIndex, Diagnostic.SpecificGravity, Diagnostic.Refraction,
                Diagnostic.Pleochroism, Diagnostic.Absorption, Diagnostic.Fluorescence, Diagnostic.Magnification)
                .filter { it !in used && result.record.references(it).isNotEmpty() }.take(3)
            if (next.isNotEmpty()) IdentificationSection("Recommended examinations", initiallyExpanded = false) {
                next.forEach { property ->
                    Text(property.label, style = MaterialTheme.typography.titleSmall)
                    Text(result.record.references(property).map { it.display }.distinct().take(4).joinToString(" · "))
                }
            }
            val references = result.evidence.flatMap { item -> item.references.map { it.first.source } }.distinct()
            if (references.isNotEmpty()) {
                SourceReferencesSection(references.map(::parseSourceReference))
            }
            if (profile != null) {
                TextButton(onClick = { onOpen(profile) }) { Text("Open mineral profile") }
                TextButton(onClick = { onCompare(profile) }) { Text("Compare mineral") }
            }
            DictionaryLink(mineral.name)
            result.record.atlasIds.forEachIndexed { idx, id ->
                TextButton(onClick = { onAtlas(id) }) {
                    Text(if (result.record.atlasIds.size > 1) "Open Gem Property Atlas (${idx + 1})" else "Open Gem Property Atlas")
                }
            }
        }
    }
}
