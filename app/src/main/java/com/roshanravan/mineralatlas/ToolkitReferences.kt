package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun MineralReferenceLink(repository: ScienceRepository, name: String, open: (Long) -> Unit, photo: Boolean = false) {
    val mineral by produceState<MineralSummary?>(null, repository, name) {
        value = repository.search(name)?.firstOrNull { it.mineral.name.equals(name, true) }?.mineral
    }
    val summary = mineral ?: return
    Row {
        if (photo && summary.thumbnailId != null) Thumbnail(repository, summary, Modifier.size(44.dp))
        TextButton(onClick = { open(summary.id) }) { Text("Open ${summary.name}") }
    }
}

internal val mohsStandards = listOf("Talc", "Gypsum", "Calcite", "Fluorite", "Apatite", "Orthoclase",
    "Quartz", "Topaz", "Corundum", "Diamond")

@Composable
internal fun MohsTool(repository: ScienceRepository, onOpen: (Long) -> Unit) = ToolPage {
    Text("Mohs is an ordinal scratch-resistance scale. The gap between neighboring numbers varies. " +
        "Toughness describes resistance to breaking. Durability also depends on heat, light and chemicals.")
    Text("Approximate objects · fingernail 2½, copper 3, ordinary glass about 5½. Objects vary in composition.")
    Text("Scratch testing can permanently damage specimens. Avoid it on polished, mounted, valuable, fragile or hazardous material.")
    mohsStandards.forEachIndexed { index, name ->
        val knoopRef = ScientificEnhancementsEngine.MOHS_KNOOP_TABLE.getOrNull(index)
        OutlinedCard {
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${index + 1} · $name", style = MaterialTheme.typography.titleMedium)
                if (knoopRef != null) {
                    Text(
                        "Knoop Indentation Hardness: ${knoopRef.knoopKgMm2} kg/mm² · ${knoopRef.durabilityNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                MineralReferenceLink(repository, if (name == "Apatite") "Fluorapatite" else name, onOpen, photo = true)
            }
        }
    }
}

internal enum class ComparisonStatus(val label: String) {
    Verified("Sourced"), Historical("Historical"), Unverified("Unverified"), Conflict("Conflicting source values"), Missing("Unavailable")
}

internal data class ComparisonCell(val value: String, val status: ComparisonStatus, val source: String? = null)
internal data class ComparisonRow(val label: String, val cells: List<ComparisonCell>) {
    val differs get() = cells.filter { it.status != ComparisonStatus.Missing }.map { it.value }.distinct().size > 1
}

internal fun compareProfiles(profiles: List<MineralProfile>): List<ComparisonRow> {
    val attributes = listOf("Chemical formula", "Classification", "Crystal system", "Mohs hardness", "Specific gravity",
        "Density (source units unverified)", "Refractive index (RIa)", "Refractive index (RIb)", "Refractive index (RIc)",
        "Birefringence", "Optical type", "Optical sign", "Color", "Luster", "Opacity", "Streak", "Cleavage", "Fracture",
        "Tenacity", "Habit", "Fluorescence", "Gemological properties", "Varieties")
    return attributes.map { label -> ComparisonRow(label, profiles.map { profile -> comparisonCell(profile, label) }) }
}

private fun comparisonCell(profile: MineralProfile, label: String): ComparisonCell {
    val fields = profile.sections.flatMap { it.fields }
    fun lookup(key: String) = fields.filter { it.label.equals(key, true) }.map { it.value }.distinct()
    val verifiedCrystal = verifiedCrystalClassification(profile.mineral.name).takeIf { label == "Crystal system" }
    val sg = gravityReferences.firstOrNull { it.mineral.equals(profile.mineral.name, true) }.takeIf { label == "Specific gravity" }
    val biref = supplementalBirefringence(profile.mineral.name).takeIf { label == "Birefringence" }
    if (verifiedCrystal != null) return ComparisonCell(verifiedCrystal.label, ComparisonStatus.Verified, verifiedCrystal.source)
    if (sg != null) return ComparisonCell(sg.range.display(), ComparisonStatus.Verified, sg.source)
    if (biref != null) return ComparisonCell(biref.display, ComparisonStatus.Verified, biref.source)
    val values = when (label) {
        "Crystal system" -> lookup("Historical crystal classification (unverified)")
        "Varieties" -> listOf(profile.aliases.joinToString { it.name }).filter(String::isNotBlank)
        "Gemological properties" -> listOf(profile.sections.firstOrNull { it.title == label }?.fields.orEmpty()
            .joinToString("\n") { "${it.label} · ${it.value}" }).filter(String::isNotBlank)
        else -> lookup(label)
    }
    val status = when {
        values.isEmpty() -> ComparisonStatus.Missing
        values.size > 1 -> ComparisonStatus.Conflict
        label.contains("unverified") || label in setOf("Crystal system", "Specific gravity", "Birefringence") -> ComparisonStatus.Unverified
        else -> ComparisonStatus.Historical
    }
    return ComparisonCell(values.joinToString("\n").ifBlank { "—" }, status)
}

@Composable
internal fun ComparisonTool(repository: ScienceRepository, selected: LongArray, onAdd: (Long) -> Unit,
    onRemove: (Long) -> Unit, onOpen: (Long) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val hits by produceState<List<MineralMatch>?>(null, repository, query) {
        value = if (query.isBlank()) emptyList() else repository.search(query)
    }
    val profiles by produceState(emptyList<MineralProfile>(), repository, selected) {
        value = selected.toList().mapNotNull { repository.profile(it) }
    }
    val rows = remember(profiles) { compareProfiles(profiles) }
    ToolPage {
        Text("Select two to four minerals. Differences are highlighted where values are available.")
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Search minerals to add") }, singleLine = true)
        if (hits == null && query.isNotBlank()) Text("Search requires the private catalog.")
        if (selected.size < 4) hits.orEmpty().asSequence().filter { it.mineral.id !in selected }.take(10).forEach { hit ->
            TextButton(onClick = { onAdd(hit.mineral.id); query = "" }) { Text("Add ${hit.mineral.name}") }
        }
        if (selected.size > profiles.size) Text("Loading selected profiles or records unavailable.")
        if (selected.size == 4) Text("Four minerals selected. Remove one to add another.")
        profiles.forEach { profile ->
            Row {
                TextButton(onClick = { onOpen(profile.mineral.id) }) { Text(profile.mineral.name) }
                TextButton(onClick = { onRemove(profile.mineral.id) }) { Text("Remove") }
            }
        }
        if (profiles.size >= 2) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                Column(Modifier.width(134.dp)) {
                    Text("Property", Modifier.height(76.dp), fontWeight = FontWeight.Bold)
                    rows.forEach { row ->
                        Text(row.label, Modifier.height(130.dp).padding(end = 8.dp),
                            color = if (row.differs) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
                profiles.forEachIndexed { index, profile ->
                    Column(Modifier.width(170.dp)) {
                        Text(profile.mineral.name, Modifier.height(76.dp), fontWeight = FontWeight.Bold)
                        rows.forEach { row ->
                            val cell = row.cells[index]
                            Column(Modifier.height(130.dp).padding(end = 8.dp)) {
                                Text(cell.status.label, style = MaterialTheme.typography.labelSmall)
                                Column(Modifier.weight(1f).heightIn(min = 0.dp)
                                    .verticalScroll(rememberScrollState())) {
                                    androidx.compose.foundation.text.selection.SelectionContainer {
                                        Column {
                                            Text(cell.value)
                                            cell.source?.let { Text(formatCleanSourceLabel(it), style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



@Composable
internal fun PeriodicTool(repository: ScienceRepository, onOpen: (Long) -> Unit) {
    val elements = rememberElements()
    var query by rememberSaveable { mutableStateOf("") }
    var symbol by rememberSaveable { mutableStateOf<String?>(null) }
    var mineralLookup by rememberSaveable { mutableStateOf(false) }
    val selected = elements.firstOrNull { it.symbol == symbol }
    val minerals by produceState<List<MineralSummary>?>(null, repository, symbol, mineralLookup) {
        if (symbol != null && mineralLookup) value = repository.mineralsContaining(symbol.orEmpty()).orEmpty()
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Element name, symbol or atomic number") }, singleLine = true)
        }
        if (selected != null) item {
            Text("${selected.number} · ${selected.name} (${selected.symbol})", style = MaterialTheme.typography.titleLarge)
            Text("${selected.category} · Period ${selected.period} · ${selected.group?.let { "Group $it" } ?: "f-block"}")
            Text("Standard atomic weight · ${selected.standardWeight?.let { selected.weightText } ?: "Unavailable"}")
            Text("Electron configuration · ${selected.configuration.ifBlank { "Unavailable" }}")
            Text("Reported oxidation states · ${selected.oxidation.takeIf { selected.number < 104 }?.ifBlank { "Unavailable" } ?: "Unavailable for this reference"}")
            Text("Element searches include exact parsed formulas. Variable occupancy and ambiguous formulas are excluded.")
            Button(onClick = { mineralLookup = true }) { Text("Find minerals containing ${selected.symbol}") }
            if (mineralLookup && minerals == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (mineralLookup && minerals?.isEmpty() == true) Text("No exact formulas found or scientific catalog unavailable.")
        }
        if (query.isBlank()) item {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                val periods = (1..7).map { period ->
                    (1..18).map { group -> elements.firstOrNull { it.period == period && it.group == group } }
                } + listOf(elements.filter { it.number in 57..71 }, elements.filter { it.number in 89..103 })
                periods.forEach { period ->
                    Row {
                        period.forEach { element ->
                            if (element == null) Spacer(Modifier.size(56.dp))
                            else TextButton(onClick = { symbol = element.symbol; mineralLookup = false }, modifier = Modifier.size(56.dp),
                                contentPadding = PaddingValues(2.dp)) { Text(element.symbol) }
                        }
                    }
                }
            }
        } else {
            val normalized = query.trim()
            items(elements.filter { it.name.contains(normalized, true) || it.symbol.equals(normalized, true) ||
                it.number.toString() == normalized }, key = { it.number }) { element ->
                TextButton(onClick = { symbol = element.symbol; mineralLookup = false }) {
                    Text("${element.number} · ${element.symbol} · ${element.name}")
                }
            }
        }
        if (mineralLookup) items(minerals.orEmpty(), key = { it.id }) { mineral ->
            TextButton(onClick = { onOpen(mineral.id) }) {
                Text(listOfNotNull(mineral.name, mineral.formula).joinToString(" · "))
            }
        }
    }
}

private data class CrystalReference(val system: CrystalSystem, val edges: String, val angles: String,
    val symmetry: String, val specimens: List<String>)

private val crystalReferences = listOf(
    CrystalReference(CrystalSystem.Cubic, "a = b = c", "α = β = γ = 90°", "Four threefold symmetry axes", listOf("Diamond", "Fluorite", "Spinel")),
    CrystalReference(CrystalSystem.Tetragonal, "a = b; c independent", "α = β = γ = 90°", "One principal fourfold rotation or rotoinversion axis", listOf("Zircon")),
    CrystalReference(CrystalSystem.Orthorhombic, "a, b, c independent", "α = β = γ = 90°", "Three perpendicular symmetry directions", listOf("Topaz")),
    CrystalReference(CrystalSystem.Hexagonal, "a = b; c independent", "α = β = 90°; γ = 120°", "Principal sixfold rotation or rotoinversion axis", listOf("Beryl")),
    CrystalReference(CrystalSystem.Trigonal, "a = b; c independent in hexagonal axes", "α = β = 90°; γ = 120°", "Principal threefold axis. In rhombohedral axes the edges and angles are each equal.", listOf("Corundum", "Quartz", "Calcite", "Schorl")),
    CrystalReference(CrystalSystem.Monoclinic, "a, b, c independent", "α = γ = 90°; β independent", "A unique twofold axis or mirror, or both", listOf("Orthoclase")),
    CrystalReference(CrystalSystem.Triclinic, "a, b, c independent", "α, β, γ independent", "Identity with or without inversion", listOf("Albite"))
)

@Composable
internal fun CrystalTool(repository: ScienceRepository, onOpen: (Long) -> Unit) = ToolPage {
    var selection by rememberSaveable { mutableStateOf(CrystalSystem.Cubic) }
    val reference = crystalReferences.first { it.system == selection }
    ToolChoice("Crystal system", crystalReferences.map { it.system }, selection, { it.label }) { selection = it }
    UnitCellDiagram(reference.system)
    Text("Axes · a in emerald, b in teal, c in the text color.")
    Text(reference.edges)
    Text(reference.angles)
    Text(reference.symmetry)
    for (name in reference.specimens) MineralReferenceLink(repository, name, onOpen)
    Text("Crystal systems classify point symmetry. Crystal families group related space groups. The hexagonal family includes trigonal and hexagonal systems. Lattice systems classify translational lattice symmetry. Habit describes external growth form.")
    Text("Amorphous materials lack long-range crystalline order and have no crystal system.")
}

@Composable
private fun UnitCellDiagram(system: CrystalSystem) {
    val outline = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxWidth().height(176.dp)) {
        fun point(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(size.width * x, size.height * y)
        val origin = point(.31f, .84f)
        val a = point(if (system == CrystalSystem.Cubic) .31f else .36f, -.07f)
        val b = point(if (system in listOf(CrystalSystem.Hexagonal, CrystalSystem.Trigonal)) -.14f else .13f, -.24f)
        val c = point(when (system) { CrystalSystem.Triclinic -> .10f; CrystalSystem.Monoclinic -> -.08f; else -> 0f },
            if (system == CrystalSystem.Tetragonal) -.64f else -.49f)
        val axes = listOf(a, b, c)
        for (vertex in 0..7) {
            val start = axes.foldIndexed(origin) { index, p, axis -> if (vertex and (1 shl index) != 0) p + axis else p }
            axes.forEachIndexed { index, axis ->
                if (vertex and (1 shl index) == 0)
                    drawLine(if (vertex != 0) outline.copy(alpha = .55f) else listOf(primary, tertiary, outline)[index],
                        start, start + axis, strokeWidth = if (vertex == 0) 4.dp.toPx() else 2.dp.toPx())
            }
        }
    }
}
