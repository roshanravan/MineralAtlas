package com.roshanravan.mineralatlas

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundOption
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundSelector
import com.roshanravan.mineralatlas.visualizer.resolveSurroundColor
import com.roshanravan.mineralatlas.visualizer.resolveSurroundOnColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private enum class PearlLabTab(val label: String) {
    Examine("Examine & Build"),
    ColorShapes("Color & Shapes"),
    WeightStrand("Weight & Strand"),
    Compare("Compare"),
    Encyclopedia("Encyclopedia & ID"),
}

private enum class PearlEncyclopediaLens(val label: String) {
    Species("Species & Types"),
    IdTreatments("ID, X-Ray & Treatments"),
    Terminology("Terminology"),
    Research("Research & Strands"),
}

private fun parsePearlColor(hex: String): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(Color(0xFFE0E0E0))

@Composable
internal fun PearlLabScreen(
    initialQuery: String = "",
    onOpenColorLab: () -> Unit = {},
    onOpenUnitConverter: () -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { PearlStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(PearlLabTab.Examine) }
    var initialStrandSubMode by rememberSaveable { mutableStateOf(false) }
    var initialEncyclopediaLens by rememberSaveable { mutableStateOf(PearlEncyclopediaLens.Species) }
    var cleanedFilter by rememberSaveable { mutableStateOf("") }
    var savedExams by remember { mutableStateOf(PearlStore.loadExaminations(context)) }

    // Shared compare state so Examination tab can send any pearl directly to Compare
    var leftCompare by remember { mutableStateOf(PearlEngine.COMPARISON_PRESETS.first().second.first) }
    var rightCompare by remember { mutableStateOf(PearlEngine.COMPARISON_PRESETS.first().second.second) }

    // Direct subtool & query deep-linking from Universal Tool Finder
    LaunchedEffect(initialQuery) {
        val raw = initialQuery.trim()
        if (raw.isEmpty()) return@LaunchedEffect
        val parts = raw.split('|', limit = 2)
        val first = parts[0].trim()
        val tail = parts.getOrNull(1)?.trim().orEmpty()
        cleanedFilter = tail
        when (first.lowercase()) {
            "subtool:examine" -> { activeTab = PearlLabTab.Examine; return@LaunchedEffect }
            "subtool:color", "subtool:shapes" -> { activeTab = PearlLabTab.ColorShapes; return@LaunchedEffect }
            "subtool:weight" -> { initialStrandSubMode = false; activeTab = PearlLabTab.WeightStrand; return@LaunchedEffect }
            "subtool:strand" -> { initialStrandSubMode = true; activeTab = PearlLabTab.WeightStrand; return@LaunchedEffect }
            "subtool:compare" -> { activeTab = PearlLabTab.Compare; return@LaunchedEffect }
            "subtool:encyclopedia", "subtool:species" -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.Species
                activeTab = PearlLabTab.Encyclopedia
                return@LaunchedEffect
            }
            "subtool:id" -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.IdTreatments
                activeTab = PearlLabTab.Encyclopedia
                return@LaunchedEffect
            }
            "subtool:terminology" -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.Terminology
                activeTab = PearlLabTab.Encyclopedia
                return@LaunchedEffect
            }
        }
        val q = tail.ifEmpty { raw }
        cleanedFilter = q
        when {
            q.contains("strand", true) || q.contains("necklace", true) || q.contains("graduated", true) -> {
                initialStrandSubMode = true
                activeTab = PearlLabTab.WeightStrand
            }
            q.contains("momme", true) || q.contains("weight", true) -> {
                initialStrandSubMode = false
                activeTab = PearlLabTab.WeightStrand
            }
            dataset.findHue(q) != null || dataset.shapes.any { it.name.contains(q, true) } ->
                activeTab = PearlLabTab.ColorShapes
            dataset.treatmentsTesting.any { it.name.contains(q, true) } -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.IdTreatments
                activeTab = PearlLabTab.Encyclopedia
            }
            dataset.terminology.any { it.term.contains(q, true) } -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.Terminology
                activeTab = PearlLabTab.Encyclopedia
            }
            dataset.species.any { it.commonType.contains(q, true) || it.scientificName.contains(q, true) } -> {
                initialEncyclopediaLens = PearlEncyclopediaLens.Species
                activeTab = PearlLabTab.Encyclopedia
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            edgePadding = 12.dp,
        ) {
            PearlLabTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            PearlLabTab.Examine -> PearlExamineAndBuildTab(
                dataset = dataset,
                savedExams = savedExams,
                onSave = { rec -> savedExams = PearlStore.saveExamination(context, rec) },
                onDelete = { id -> savedExams = PearlStore.deleteExamination(context, id) },
                onSendToCompare = { rec ->
                    leftCompare = rec
                    activeTab = PearlLabTab.Compare
                },
            )
            PearlLabTab.ColorShapes -> PearlColorAndShapesTab(
                dataset = dataset,
                initialQuery = cleanedFilter,
            )
            PearlLabTab.WeightStrand -> PearlWeightAndStrandTab(
                dataset = dataset,
                initialStrandMode = initialStrandSubMode,
                onOpenUnitConverter = onOpenUnitConverter,
            )
            PearlLabTab.Compare -> PearlCompareTab(
                dataset = dataset,
                left = leftCompare,
                right = rightCompare,
                onLeftChange = { leftCompare = it },
                onRightChange = { rightCompare = it },
            )
            PearlLabTab.Encyclopedia -> PearlEncyclopediaTab(
                dataset = dataset,
                initialFilter = cleanedFilter,
                initialLens = initialEncyclopediaLens,
                onOpenColorLab = onOpenColorLab,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 1: PEARL EXAMINATION (7 VALUE FACTORS) & PROFESSIONAL DESCRIPTION BUILDER
// ---------------------------------------------------------------------------

@Composable
private fun PearlExamineAndBuildTab(
    dataset: PearlLabDataset,
    savedExams: List<PearlExaminationRecord>,
    onSave: (PearlExaminationRecord) -> Unit,
    onDelete: (String) -> Unit,
    onSendToCompare: (PearlExaminationRecord) -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var title by rememberSaveable { mutableStateOf("Pearl Specimen") }
    var itemFormat by rememberSaveable { mutableStateOf(PearlItemFormat.Individual) }
    var descStyle by rememberSaveable { mutableStateOf(PearlDescriptionStyle.Examination) }
    var reportedType by rememberSaveable { mutableStateOf(PearlEngine.REPORTED_PEARL_TYPES[1]) }
    var originVerification by rememberSaveable { mutableStateOf(PearlEngine.ORIGIN_VERIFICATION_CHOICES.first()) }
    var treatmentStatus by rememberSaveable { mutableStateOf(PearlEngine.TREATMENT_STATUS_CHOICES.first()) }
    var sizeText by rememberSaveable { mutableStateOf("8.0–8.5 mm") }
    var shape by rememberSaveable { mutableStateOf("Round") }
    var circledModifier by rememberSaveable { mutableStateOf(false) }
    var bodycolor by rememberSaveable { mutableStateOf("White") }
    var overtone by rememberSaveable { mutableStateOf("Rosé (Pink)") }
    var orient by rememberSaveable { mutableStateOf(PEARL_NOT_EXAMINED) }
    var luster by rememberSaveable { mutableStateOf("Very Good") }
    var surface by rememberSaveable { mutableStateOf("Lightly Spotted") }
    var nacreScale by rememberSaveable { mutableStateOf(PearlNacreScale.Gia2025) }
    var nacre by rememberSaveable { mutableStateOf("Very Good") }
    var matching by rememberSaveable { mutableStateOf(PEARL_NOT_APPLICABLE) }
    var measuredWeightText by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    // Adjust matching & nacre choices sensibly when switching format or nacre scale
    LaunchedEffect(itemFormat) {
        if (itemFormat == PearlItemFormat.Individual) {
            matching = PEARL_NOT_APPLICABLE
        } else if (matching == PEARL_NOT_APPLICABLE) {
            matching = "Very Good"
        }
    }
    LaunchedEffect(nacreScale) {
        val valid = if (nacreScale == PearlNacreScale.Gia2025) PearlEngine.NACRE_GIA_2025 else PearlEngine.NACRE_CLASSIC_2011
        if (nacre !in valid && nacre !in setOf(PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE)) {
            nacre = valid.first()
        }
    }

    val currentExam = PearlExaminationRecord(
        id = editingId ?: "exam-${System.currentTimeMillis()}",
        title = title.trim().ifBlank { "Pearl Examination" },
        itemFormat = itemFormat,
        reportedType = reportedType,
        originVerification = originVerification,
        treatmentStatus = treatmentStatus,
        sizeText = sizeText.trim(),
        shape = shape,
        circledModifier = circledModifier,
        bodycolor = bodycolor,
        overtone = overtone,
        orient = orient,
        luster = luster,
        surface = surface,
        nacreScale = nacreScale,
        nacre = nacre,
        matching = matching,
        measuredWeightText = measuredWeightText.trim(),
        notes = notes.trim(),
        createdEpochMs = System.currentTimeMillis(),
    )

    val (generatedDesc, cautions) = remember(currentExam, descStyle) {
        PearlEngine.buildPearlDescription(currentExam, descStyle)
    }
    val allStates = listOf(PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE)

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (dataset.isPrivateDatabase) "Pearl Laboratory · GIA 7 Value Factors" else "Pearl Laboratory (Standard Core)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Independent factor evaluation only — never invents a composite numerical quality score or assumes unverified natural/untreated status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ContextualSourceInfoIcon(
                        references = listOf(
                            PearlStore.toSourceReference(dataset, "gia11", "Assignment 1, pp. 19–37"),
                            PearlStore.toSourceReference(dataset, if (dataset.isPrivateDatabase) "gg_pearl25" else "pearl_public_core", "Summer 2025, pp. 210–211"),
                        ),
                    )
                }
            }
        }

        // Format & Specimen Metadata
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdaptiveHeaderActionRow(
                        title = if (editingId != null) "Editing Saved Examination" else "New Pearl Examination",
                        titleStyle = MaterialTheme.typography.titleMedium,
                    ) {
                        if (editingId != null) {
                            TextButton(onClick = { editingId = null }) { NoWrapLabel("New blank") }
                        }
                    }

                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PearlItemFormat.entries.forEach { fmt ->
                            FilterChip(selected = itemFormat == fmt, onClick = { itemFormat = fmt }, label = { Text(fmt.label) })
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Specimen / Lot label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolChoice("Type", PearlEngine.REPORTED_PEARL_TYPES, reportedType, { it }) { reportedType = it }
                        ToolChoice("Origin", PearlEngine.ORIGIN_VERIFICATION_CHOICES, originVerification, { it }) { originVerification = it }
                    }
                    ToolChoice("Treatment", PearlEngine.TREATMENT_STATUS_CHOICES, treatmentStatus, { it }) { treatmentStatus = it }

                    HorizontalDivider()
                    Text("Seven Value Factors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

                    // 1. Size & Measured Weight
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sizeText,
                            onValueChange = { sizeText = it },
                            label = { Text("1. Size (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = measuredWeightText,
                            onValueChange = { measuredWeightText = it },
                            label = { Text("Measured wt (opt.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // 2. Shape + Circled
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ToolChoice("2. Shape", PearlEngine.GIA_7_SHAPES + allStates, shape, { it }) { shape = it }
                        FilterChip(selected = circledModifier, onClick = { circledModifier = !circledModifier }, label = { Text("Circled") })
                    }

                    // 3. Color (Bodycolor, Overtone, Orient)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolChoice("3a. Bodycolor", dataset.hues.map { it.name } + allStates, bodycolor, { it }) { bodycolor = it }
                        ToolChoice("3b. Overtone", dataset.overtones.map { it.name } + allStates, overtone, { it }) { overtone = it }
                        ToolChoice("3c. Orient", PearlEngine.ORIENT_CHOICES, orient, { it }) { orient = it }
                    }

                    // 4. Luster & 5. Surface
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolChoice("4. Luster", PearlEngine.LUSTER_GRADES + allStates, luster, { it }) { luster = it }
                        ToolChoice("5. Surface", PearlEngine.SURFACE_GRADES + allStates, surface, { it }) { surface = it }
                    }

                    // 6. Nacre (Dual 2025 / Classic 2011 Scale Preservation)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PearlNacreScale.entries.forEach { sc ->
                            FilterChip(selected = nacreScale == sc, onClick = { nacreScale = sc }, label = { Text(sc.label) })
                        }
                    }
                    val nacreOptions = (if (nacreScale == PearlNacreScale.Gia2025) PearlEngine.NACRE_GIA_2025 else PearlEngine.NACRE_CLASSIC_2011) + allStates
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolChoice("6. Nacre", nacreOptions, nacre, { it }) { nacre = it }
                        ToolChoice("7. Matching", PearlEngine.MATCHING_GRADES + allStates, matching, { it }) { matching = it }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Examination remarks (optional, offline)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Professional Description Builder Output
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Professional Description Builder", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        ContextualSourceInfoIcon(
                            references = listOf(PearlStore.toSourceReference(dataset, if (dataset.isPrivateDatabase) "cibjo20" else "pearl_public_core", "Clauses 4.1–4.5")),
                        )
                    }
                    ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                        PearlDescriptionStyle.entries.forEach { st ->
                            FilterChip(selected = descStyle == st, onClick = { descStyle = st }, label = { NoWrapLabel(st.label) })
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(generatedDesc, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    cautions.forEach { c ->
                        Text("Caution: $c", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val toSave = currentExam.copy(id = editingId ?: "exam-${System.currentTimeMillis()}")
                            onSave(toSave)
                            editingId = toSave.id
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editingId != null) "Update Saved" else "Save Offline")
                        }
                        OutlinedButton(onClick = { onSendToCompare(currentExam) }) {
                            ScienceIcon(ScienceGlyph.Comparison, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compare")
                        }
                        CopyValue(value = generatedDesc, label = "Copy")
                    }
                }
            }
        }

        // Saved Offline Notebook
        if (savedExams.isNotEmpty()) {
            item { Text("Saved Pearl Examinations (${savedExams.size})", style = MaterialTheme.typography.titleMedium) }
            items(savedExams, key = { it.id }) { rec ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${rec.title} · ${rec.itemFormat.label}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${rec.sizeText.ifBlank { PEARL_NOT_EXAMINED }} · ${rec.shape} · ${rec.bodycolor} · Luster: ${rec.luster}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("Nacre: ${rec.nacre} (${rec.nacreScale.label})", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = {
                            editingId = rec.id
                            title = rec.title
                            itemFormat = rec.itemFormat
                            reportedType = rec.reportedType
                            originVerification = rec.originVerification
                            treatmentStatus = rec.treatmentStatus
                            sizeText = rec.sizeText
                            shape = rec.shape
                            circledModifier = rec.circledModifier
                            bodycolor = rec.bodycolor
                            overtone = rec.overtone
                            orient = rec.orient
                            luster = rec.luster
                            surface = rec.surface
                            nacreScale = rec.nacreScale
                            nacre = rec.nacre
                            matching = rec.matching
                            measuredWeightText = rec.measuredWeightText
                            notes = rec.notes
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit examination")
                        }
                        IconButton(onClick = { onSendToCompare(rec) }) {
                            ScienceIcon(ScienceGlyph.Comparison, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDelete(rec.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete examination")
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 2: INTERACTIVE PEARL COLOR LAB (19 HUES + NEUTRALS + OVERTONE/ORIENT) & SHAPES
// ---------------------------------------------------------------------------

@Composable
private fun PearlColorAndShapesTab(dataset: PearlLabDataset, initialQuery: String) {
    var selectedHueName by rememberSaveable { mutableStateOf("White") }
    var selectedOvertoneName by rememberSaveable { mutableStateOf(dataset.overtones.getOrNull(1)?.name ?: "None (Bodycolor Only)") }
    var showOrient by rememberSaveable { mutableStateOf(true) }
    var selectedShapeName by rememberSaveable { mutableStateOf("Round") }
    var surroundCode by rememberSaveable { mutableStateOf(MunsellSurroundOption.MUNSELL_N6.code) }
    val activeSurround = remember(surroundCode) {
        MunsellSurroundOption.entries.firstOrNull { it.code == surroundCode } ?: MunsellSurroundOption.MUNSELL_N6
    }

    LaunchedEffect(initialQuery) {
        dataset.findHue(initialQuery)?.let { selectedHueName = it.name }
        dataset.shapes.firstOrNull { it.name.contains(initialQuery, true) }?.let { selectedShapeName = it.name }
    }

    val selectedHue = dataset.findHue(selectedHueName) ?: dataset.hues.first()
    val selectedOvertone = dataset.overtones.firstOrNull { it.name == selectedOvertoneName } ?: dataset.overtones.first()
    val selectedShape = dataset.shapes.firstOrNull { it.name == selectedShapeName } ?: dataset.shapes.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 19-Hue Pearl Color Wheel + Neutrals/Near-Neutrals + Illustrative Orb Preview
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("GIA 19-Hue Pearl Color Reference", style = MaterialTheme.typography.titleMedium)
                            Text("10 Warm · 9 Cool · 3 Neutrals · 3 Near-Neutrals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ContextualSourceInfoIcon(
                            references = listOf(PearlStore.toSourceReference(dataset, selectedHue.sourceId, selectedHue.locator)),
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Pearl19HueWheelCanvas(
                            hues = dataset.circleHues,
                            selectedHue = selectedHue,
                            onSelect = { selectedHueName = it.name },
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(resolveSurroundColor(activeSurround))
                                .padding(10.dp),
                        ) {
                            IllustrativePearlOrb(
                                bodyHex = selectedHue.swatchHex,
                                overtoneHex = if (selectedOvertone.name.startsWith("None")) null else selectedOvertone.swatchHex,
                                orient = showOrient,
                                lusterGrade = "Excellent",
                                sizeDp = 104,
                            )
                            Text(
                                "Educational preview · ${activeSurround.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = resolveSurroundOnColor(activeSurround),
                            )
                        }
                    }

                    Text("Neutral Viewing Surround (ASTM D1535)", style = MaterialTheme.typography.labelMedium)
                    MunsellSurroundSelector(selected = activeSurround, onSelect = { surroundCode = it.code })

                    Text("Neutrals & Near-Neutrals", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (dataset.neutrals + dataset.nearNeutrals).forEach { n ->
                            FilterChip(
                                selected = selectedHue.name == n.name,
                                onClick = { selectedHueName = n.name },
                                leadingIcon = {
                                    Box(
                                        Modifier.size(12.dp).clip(CircleShape)
                                            .background(parsePearlColor(n.swatchHex))
                                            .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                },
                                label = { Text(n.name) },
                            )
                        }
                    }

                    Text("Overtone & Orient Overlay", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dataset.overtones.forEach { ov ->
                            FilterChip(
                                selected = selectedOvertone.name == ov.name,
                                onClick = { selectedOvertoneName = ov.name },
                                label = { Text(ov.name.substringBefore(" (")) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = showOrient, onCheckedChange = { showOrient = it })
                        Text("Show iridescent orient shimmer (illustrative)", style = MaterialTheme.typography.bodySmall)
                    }

                    HorizontalDivider()
                    Text(
                        "${selectedHue.name} (${selectedHue.hueGroup}) · Overtone: ${selectedOvertone.name}${if (showOrient) " · Orient present" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(selectedHue.notes, style = MaterialTheme.typography.bodySmall)
                    Text(selectedOvertone.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Interactive Pearl Shapes & Measurement Diagrams
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Pearl Shapes & Measurement Diagrams", style = MaterialTheme.typography.titleMedium)
                            Text("7 Official GIA shapes + documented commercial forms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ContextualSourceInfoIcon(
                            references = listOf(PearlStore.toSourceReference(dataset, selectedShape.sourceId, selectedShape.locator)),
                        )
                    }

                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dataset.shapes.forEach { sh ->
                            FilterChip(
                                selected = selectedShape.name == sh.name,
                                onClick = { selectedShapeName = sh.name },
                                label = { Text(sh.name.substringBefore(" (")) },
                            )
                        }
                    }

                    PearlShapeDiagramCanvas(shapeName = selectedShape.name)

                    Text(
                        "${selectedShape.name} · ${selectedShape.shapeGroup}${if (selectedShape.isOfficialGia) " (Official GIA)" else " (Documented Form)"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Measurement axes: ${selectedShape.measurementAxes}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text("Volume model: ${selectedShape.volumeModel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(selectedShape.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Pearl19HueWheelCanvas(
    hues: List<PearlHueSpec>,
    selectedHue: PearlHueSpec,
    onSelect: (PearlHueSpec) -> Unit,
) {
    if (hues.isEmpty()) return
    val surfaceColor = MaterialTheme.colorScheme.surface
    val highlightColor = MaterialTheme.colorScheme.onSurface
    val sweep = 360f / hues.size

    Canvas(
        modifier = Modifier
            .size(176.dp)
            .semantics { contentDescription = "GIA 19-hue pearl color wheel. Selected: ${selectedHue.name}." }
            .pointerInput(hues) {
                detectTapGestures { tap ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dist = hypot((tap.x - cx).toDouble(), (tap.y - cy).toDouble())
                    if (dist in (minOf(cx, cy) * 0.34)..(minOf(cx, cy) * 0.96)) {
                        val rawDeg = Math.toDegrees(atan2((tap.y - cy).toDouble(), (tap.x - cx).toDouble())) + 90.0
                        val normDeg = ((rawDeg % 360.0) + 360.0) % 360.0
                        val idx = (normDeg / (360.0 / hues.size)).toInt().coerceIn(0, hues.lastIndex)
                        onSelect(hues[idx])
                    }
                }
            }
    ) {
        val r = size.minDimension / 2f * 0.94f
        val innerR = r * 0.44f
        val topLeft = Offset(center.x - r, center.y - r)
        val arcSize = Size(r * 2f, r * 2f)
        hues.forEachIndexed { idx, hue ->
            val start = -90f + idx * sweep
            drawArc(
                color = parsePearlColor(hue.swatchHex),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            if (hue.name == selectedHue.name) {
                drawArc(
                    color = highlightColor,
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.8.dp.toPx()),
                )
            }
        }
        drawCircle(color = surfaceColor, radius = innerR, center = center)
        drawCircle(color = parsePearlColor(selectedHue.swatchHex), radius = innerR * 0.72f, center = center)
    }
}

@Composable
internal fun IllustrativePearlOrb(
    bodyHex: String,
    overtoneHex: String?,
    orient: Boolean,
    lusterGrade: String,
    sizeDp: Int = 88,
) {
    val body = parsePearlColor(bodyHex)
    val overtone = overtoneHex?.let(::parsePearlColor)
    val outline = MaterialTheme.colorScheme.outline
    val highlightRadiusFactor = when (lusterGrade) {
        "Excellent" -> 0.16f
        "Very Good" -> 0.24f
        "Good" -> 0.34f
        "Fair" -> 0.48f
        else -> 0.62f
    }
    val highlightAlpha = when (lusterGrade) {
        "Excellent" -> 0.92f
        "Very Good" -> 0.78f
        "Good" -> 0.58f
        "Fair" -> 0.36f
        else -> 0.18f
    }

    Canvas(Modifier.size(sizeDp.dp).semantics { contentDescription = "Illustrative pearl appearance preview." }) {
        val r = size.minDimension / 2f * 0.92f
        val lightCenter = Offset(center.x - r * 0.32f, center.y - r * 0.32f)
        // Base spherical shading
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), body, body.copy(alpha = 0.85f)),
                center = lightCenter,
                radius = r * 1.45f,
            ),
            radius = r,
            center = center,
        )
        // Overtone translucent veil
        if (overtone != null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, overtone.copy(alpha = 0.36f), overtone.copy(alpha = 0.18f)),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
        }
        // Subtle orient rainbow band
        if (orient) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0x38F48FB1), Color(0x3880DEEA), Color(0x38A5D6A7),
                        Color(0x38CE93D8), Color(0x38FFE082), Color(0x38F48FB1),
                    ),
                    center = center,
                ),
                radius = r * 0.86f,
                center = center,
                style = Stroke(width = r * 0.14f),
            )
        }
        // Luster specular highlight (sharp = Excellent, wide diffuse = Poor)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = highlightAlpha), Color.Transparent),
                center = lightCenter,
                radius = r * highlightRadiusFactor * 2.1f,
            ),
            radius = r * highlightRadiusFactor * 2.1f,
            center = lightCenter,
        )
        drawCircle(color = outline.copy(alpha = 0.6f), radius = r, center = center, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun PearlShapeDiagramCanvas(shapeName: String) {
    val ink = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))

    Canvas(
        Modifier.fillMaxWidth().height(148.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .semantics { contentDescription = "Measurement schematic for $shapeName pearl shape." }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val h = size.height * 0.68f
        val stroke = Stroke(2.2.dp.toPx())
        val lower = shapeName.lowercase()

        when {
            lower.startsWith("round") -> {
                val r = h * 0.48f
                drawCircle(ink.copy(alpha = 0.14f), r, Offset(cx, cy))
                drawCircle(ink, r, Offset(cx, cy), style = stroke)
                // Drill axis (horizontal) & diameter axis (vertical perpendicular to drill)
                drawLine(axisColor, Offset(cx - r * 1.25f, cy), Offset(cx + r * 1.25f, cy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawLine(accent, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 2.dp.toPx())
            }
            lower.startsWith("near-round") -> {
                val rx = h * 0.50f; val ry = h * 0.44f
                drawOval(ink.copy(alpha = 0.14f), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
                drawOval(ink, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = stroke)
                drawLine(accent, Offset(cx - rx, cy), Offset(cx + rx, cy), strokeWidth = 1.8.dp.toPx())
                drawLine(accent, Offset(cx, cy - ry), Offset(cx, cy + ry), strokeWidth = 1.8.dp.toPx())
            }
            lower.startsWith("oval") -> {
                val rx = h * 0.68f; val ry = h * 0.42f
                drawOval(ink.copy(alpha = 0.14f), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
                drawOval(ink, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = stroke)
                drawLine(accent, Offset(cx - rx, cy), Offset(cx + rx, cy), strokeWidth = 1.8.dp.toPx())
                drawLine(axisColor, Offset(cx, cy - ry), Offset(cx, cy + ry), strokeWidth = 1.4.dp.toPx(), pathEffect = dash)
            }
            lower.startsWith("button") || lower.startsWith("coin") -> {
                val rx = h * 0.64f; val ry = if (lower.startsWith("coin")) h * 0.18f else h * 0.30f
                drawOval(ink.copy(alpha = 0.14f), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
                drawOval(ink, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = stroke)
                drawLine(accent, Offset(cx - rx, cy), Offset(cx + rx, cy), strokeWidth = 1.8.dp.toPx())
                drawLine(accent, Offset(cx, cy - ry), Offset(cx, cy + ry), strokeWidth = 1.8.dp.toPx())
            }
            lower.startsWith("drop") -> {
                val path = Path().apply {
                    moveTo(cx, cy - h * 0.52f)
                    cubicTo(cx + h * 0.30f, cy - h * 0.10f, cx + h * 0.44f, cy + h * 0.25f, cx, cy + h * 0.50f)
                    cubicTo(cx - h * 0.44f, cy + h * 0.25f, cx - h * 0.30f, cy - h * 0.10f, cx, cy - h * 0.52f)
                    close()
                }
                drawPath(path, ink.copy(alpha = 0.14f))
                drawPath(path, ink, style = stroke)
                drawLine(accent, Offset(cx, cy - h * 0.52f), Offset(cx, cy + h * 0.50f), strokeWidth = 1.8.dp.toPx())
                drawLine(axisColor, Offset(cx - h * 0.34f, cy + h * 0.16f), Offset(cx + h * 0.34f, cy + h * 0.16f), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
            }
            lower.startsWith("blister") || lower.startsWith("mabe") -> {
                val rx = h * 0.62f; val domeH = h * 0.52f
                val baseY = cy + h * 0.24f
                val path = Path().apply {
                    moveTo(cx - rx, baseY)
                    cubicTo(cx - rx, baseY - domeH * 1.35f, cx + rx, baseY - domeH * 1.35f, cx + rx, baseY)
                    close()
                }
                drawPath(path, ink.copy(alpha = 0.14f))
                drawPath(path, ink, style = stroke)
                if (lower.startsWith("mabe")) {
                    // Mother-of-pearl flat backing layer
                    drawLine(accent, Offset(cx - rx, baseY + 6.dp.toPx()), Offset(cx + rx, baseY + 6.dp.toPx()), strokeWidth = 3.dp.toPx())
                }
                drawLine(accent, Offset(cx, baseY - domeH), Offset(cx, baseY), strokeWidth = 1.8.dp.toPx())
            }
            lower.startsWith("circled") -> {
                val rx = h * 0.56f; val ry = h * 0.44f
                drawOval(ink.copy(alpha = 0.14f), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
                drawOval(ink, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = stroke)
                for (dx in listOf(-0.24f, 0.0f, 0.24f)) {
                    drawLine(accent, Offset(cx + rx * dx, cy - ry * 0.92f), Offset(cx + rx * dx, cy + ry * 0.92f), strokeWidth = 1.6.dp.toPx())
                }
            }
            else -> {
                // Semi-baroque / Baroque / Keshi / Stick asymmetric organic silhouette
                val path = Path().apply {
                    moveTo(cx - h * 0.56f, cy - h * 0.12f)
                    cubicTo(cx - h * 0.42f, cy - h * 0.52f, cx + h * 0.12f, cy - h * 0.36f, cx + h * 0.52f, cy - h * 0.22f)
                    cubicTo(cx + h * 0.68f, cy + h * 0.12f, cx + h * 0.32f, cy + h * 0.48f, cx - h * 0.08f, cy + h * 0.38f)
                    cubicTo(cx - h * 0.44f, cy + h * 0.48f, cx - h * 0.66f, cy + h * 0.18f, cx - h * 0.56f, cy - h * 0.12f)
                    close()
                }
                drawPath(path, ink.copy(alpha = 0.14f))
                drawPath(path, ink, style = stroke)
                drawLine(accent, Offset(cx - h * 0.56f, cy), Offset(cx + h * 0.58f, cy), strokeWidth = 1.6.dp.toPx(), pathEffect = dash)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 3: PEARL WEIGHT ESTIMATOR & PROFESSIONAL STRAND CALCULATOR
// ---------------------------------------------------------------------------

@Composable
private fun PearlWeightAndStrandTab(
    dataset: PearlLabDataset,
    initialStrandMode: Boolean = false,
    onOpenUnitConverter: () -> Unit = {},
) {
    var showStrandCalc by rememberSaveable { mutableStateOf(initialStrandMode) }
    LaunchedEffect(initialStrandMode) { showStrandCalc = initialStrandMode }

    // Weight Estimator state
    var weightReverse by rememberSaveable { mutableStateOf(false) }
    var weightShape by rememberSaveable { mutableStateOf(PearlWeightShape.Round) }
    var densityPreset by rememberSaveable { mutableStateOf(PearlDensityPreset.Akoya) }
    var sgText by rememberSaveable { mutableStateOf(decimal(PearlDensityPreset.Akoya.sg, 2)) }
    var dim1Text by rememberSaveable { mutableStateOf("8.0") }
    var dim2Text by rememberSaveable { mutableStateOf("7.5") }
    var dim3Text by rememberSaveable { mutableStateOf("6.0") }
    var countText by rememberSaveable { mutableStateOf("1") }
    var measuredGramsText by rememberSaveable { mutableStateOf("") }
    var targetWeightText by rememberSaveable { mutableStateOf("1.0") }
    var targetWeightUnit by rememberSaveable { mutableStateOf("ct") }

    // Strand Calculator state
    var strandMode by rememberSaveable { mutableStateOf(StrandSolveMode.LengthToCount) }
    var isGraduated by rememberSaveable { mutableStateOf(false) }
    var useInches by rememberSaveable { mutableStateOf(true) }
    var centerMmText by rememberSaveable { mutableStateOf("8.0") }
    var endMmText by rememberSaveable { mutableStateOf("5.0") }
    var lengthText by rememberSaveable { mutableStateOf("18.0") }
    var strandPearlCountText by rememberSaveable { mutableStateOf("54") }
    var claspMmText by rememberSaveable { mutableStateOf("12.0") }
    var knotMmText by rememberSaveable { mutableStateOf("0.4") }
    var strandCountText by rememberSaveable { mutableStateOf("1") }
    var strandPreset by rememberSaveable { mutableStateOf(PearlDensityPreset.Akoya) }

    val sgVal = parseWeightNumber(sgText) ?: densityPreset.sg
    val dim1 = parseWeightNumber(dim1Text) ?: 0.0
    val dim2 = parseWeightNumber(dim2Text) ?: dim1
    val dim3 = parseWeightNumber(dim3Text) ?: dim2
    val stoneCnt = countText.toIntOrNull()?.coerceIn(1, 100_000) ?: 1

    val weightEst = remember(weightShape, dim1, dim2, dim3, sgVal, stoneCnt) {
        PearlEngine.estimatePearlWeight(weightShape, dim1, dim2, dim3, sgVal, stoneCnt)
    }
    val reverseGrams = parseWeightNumber(targetWeightText)?.let { PearlEngine.convertToGrams(it, targetWeightUnit) } ?: 0.0
    val reverseDiamMm = remember(reverseGrams, sgVal) { PearlEngine.solveRoundDiameterMmFromGrams(reverseGrams, sgVal) }
    val reverseParcelCnt = remember(reverseGrams, dim1, sgVal) { PearlEngine.solveParcelCountFromWeight(reverseGrams, dim1, sgVal) }

    val strandRes = remember(
        strandMode, isGraduated, useInches, centerMmText, endMmText, lengthText,
        strandPearlCountText, claspMmText, knotMmText, strandCountText, strandPreset,
    ) {
        val lenInput = parseWeightNumber(lengthText) ?: 18.0
        val lenMm = if (useInches) lenInput * PearlEngine.MM_PER_INCH else lenInput * 10.0
        PearlEngine.calculateStrand(
            mode = strandMode,
            isGraduated = isGraduated,
            centerDiameterMm = parseWeightNumber(centerMmText) ?: 8.0,
            endDiameterMm = parseWeightNumber(endMmText) ?: 5.0,
            targetLengthMm = lenMm,
            targetCountPerStrand = strandPearlCountText.toIntOrNull()?.coerceIn(1, 500) ?: 54,
            claspLengthMm = parseWeightNumber(claspMmText) ?: 12.0,
            knotAllowanceMm = parseWeightNumber(knotMmText) ?: 0.4,
            strandCount = strandCountText.toIntOrNull()?.coerceIn(1, 5) ?: 1,
            sg = strandPreset.sg,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ResponsiveChipFlow(horizontalSpacing = 8.dp) {
                FilterChip(
                    selected = !showStrandCalc,
                    onClick = { showStrandCalc = false },
                    label = { NoWrapLabel("Pearl Weight Estimator") },
                )
                FilterChip(
                    selected = showStrandCalc,
                    onClick = { showStrandCalc = true },
                    label = { NoWrapLabel("Strand Calculator") },
                )
            }
        }

        if (!showStrandCalc) {
            // PEARL WEIGHT ESTIMATOR
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Pearl Weight Estimator", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            ContextualSourceInfoIcon(
                                references = listOf(PearlStore.toSourceReference(dataset, "gia11", "Assignment 4 p. 155; CIBJO 2020 p. 12")),
                            )
                        }

                        ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                            FilterChip(selected = !weightReverse, onClick = { weightReverse = false }, label = { NoWrapLabel("Forward (mm → wt)") })
                            FilterChip(selected = weightReverse, onClick = { weightReverse = true }, label = { NoWrapLabel("Reverse (wt → mm/qty)") })
                        }

                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolChoice("Shape", PearlWeightShape.entries, weightShape, { it.label }) { weightShape = it }
                            ToolChoice("Density Preset", PearlDensityPreset.entries, densityPreset, { it.label }) {
                                densityPreset = it
                                sgText = decimal(it.sg, 2)
                            }
                        }

                        if (!weightReverse) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dim1Text, onValueChange = { dim1Text = it }, singleLine = true,
                                    label = { Text(if (weightShape == PearlWeightShape.Round || weightShape == PearlWeightShape.Button) "Diameter (mm)" else "Length (mm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                if (weightShape.needsWidth) {
                                    OutlinedTextField(
                                        value = dim2Text, onValueChange = { dim2Text = it }, singleLine = true,
                                        label = { Text("Width (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (weightShape.needsDepth) {
                                    OutlinedTextField(
                                        value = dim3Text, onValueChange = { dim3Text = it }, singleLine = true,
                                        label = { Text(if (weightShape == PearlWeightShape.Button) "Height (mm)" else "Depth (mm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sgText, onValueChange = { sgText = it }, singleLine = true,
                                    label = { Text("SG (${densityPreset.rangeNote})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = countText, onValueChange = { countText = it }, singleLine = true,
                                    label = { Text("Pearl count") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = measuredGramsText, onValueChange = { measuredGramsText = it }, singleLine = true,
                                label = { Text("Measured scale weight in grams (optional comparison)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            weightEst?.let { est ->
                                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            if (est.stoneCount == 1) "ESTIMATED WEIGHT (1 pearl · geometric model)"
                                            else "ESTIMATED PARCEL TOTAL (${est.stoneCount} pearls · geometric model)",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        Text(
                                            "${decimal(est.total.carats, 2)} ct · ${decimal(est.total.grams, 3)} g",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "${decimal(est.total.pearlGrains, 2)} pearl grains · ${decimal(est.total.momme, 4)} momme",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (est.stoneCount > 1) {
                                            Text(
                                                "Per pearl: ${decimal(est.perPearl.carats, 2)} ct (${decimal(est.perPearl.grams, 3)} g · ${decimal(est.perPearl.pearlGrains, 2)} gr)",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        parseWeightNumber(measuredGramsText)?.takeIf { it > 0.0 }?.let { measG ->
                                            val meas = PearlEngine.convertFromGrams(measG)
                                            val deltaPct = if (est.total.grams > 0) ((measG - est.total.grams) / est.total.grams) * 100.0 else 0.0
                                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                            Text(
                                                "MEASURED WEIGHT: ${decimal(meas.carats, 2)} ct (${decimal(meas.grams, 3)} g · ${decimal(meas.pearlGrains, 2)} gr · ${decimal(meas.momme, 4)} momme) · Δ vs. est.: ${if (deltaPct >= 0) "+" else ""}${decimal(deltaPct, 1)}%",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                                CopyValue(
                                    value = "Estimated Pearl Weight (${est.shape.label}, qty ${est.stoneCount}, SG ${decimal(est.sgUsed, 2)}): ${decimal(est.total.carats, 2)} ct / ${decimal(est.total.grams, 3)} g / ${decimal(est.total.pearlGrains, 2)} gr / ${decimal(est.total.momme, 4)} momme",
                                    label = "Copy estimate",
                                )
                                est.notes.forEach { n ->
                                    Text("• $n", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            // Reverse Weight mode
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = targetWeightText, onValueChange = { targetWeightText = it }, singleLine = true,
                                    label = { Text("Target / parcel weight") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                ToolChoice("Unit", listOf("ct", "g", "grains", "momme"), targetWeightUnit, { it }) { targetWeightUnit = it }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sgText, onValueChange = { sgText = it }, singleLine = true,
                                    label = { Text("SG") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = dim1Text, onValueChange = { dim1Text = it }, singleLine = true,
                                    label = { Text("Single pearl mm (for qty)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            val conv = PearlEngine.convertFromGrams(reverseGrams)
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("EXACT WEIGHT CONVERSION", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "${decimal(conv.carats, 2)} ct · ${decimal(conv.grams, 3)} g · ${decimal(conv.pearlGrains, 2)} gr · ${decimal(conv.momme, 4)} momme",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    reverseDiamMm?.let { d ->
                                        Text("Estimated single round diameter: ${decimal(d, 2)} mm (SG ${decimal(sgVal, 2)})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    reverseParcelCnt?.let { cnt ->
                                        Text("Approx. parcel quantity at ${decimal(dim1, 1)} mm round: ~$cnt pearls", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // PROFESSIONAL STRAND CALCULATOR
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Professional Strand Calculator", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            ContextualSourceInfoIcon(
                                references = listOf(PearlStore.toSourceReference(dataset, "gia11", "Assignment 8, p. 294; CIBJO 2020 p. 13")),
                            )
                        }

                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StrandSolveMode.entries.forEach { m ->
                                FilterChip(selected = strandMode == m, onClick = { strandMode = m }, label = { Text(m.label) })
                            }
                        }

                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !isGraduated, onClick = { isGraduated = false }, label = { Text("Uniform") })
                            FilterChip(selected = isGraduated, onClick = { isGraduated = true }, label = { Text("Graduated") })
                            FilterChip(selected = useInches, onClick = {
                                if (!useInches) {
                                    val cm = parseWeightNumber(lengthText) ?: 45.7
                                    lengthText = decimal(cm / 2.54, 1)
                                    useInches = true
                                }
                            }, label = { Text("Inches") })
                            FilterChip(selected = !useInches, onClick = {
                                if (useInches) {
                                    val ins = parseWeightNumber(lengthText) ?: 18.0
                                    lengthText = decimal(ins * 2.54, 1)
                                    useInches = false
                                }
                            }, label = { Text("cm") })
                        }

                        // Quick standard necklace length chips
                        if (strandMode != StrandSolveMode.CountToLength) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Collar 13\"" to 13.0, "Choker 16\"" to 16.0, "Princess 18\"" to 18.0, "Matinee 22\"" to 22.0, "Opera 32\"" to 32.0, "Rope 40\"" to 40.0).forEach { (lbl, ins) ->
                                    SuggestionChip(
                                        onClick = { lengthText = if (useInches) decimal(ins, 1) else decimal(ins * 2.54, 1) },
                                        label = { Text(lbl) },
                                    )
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (strandMode != StrandSolveMode.CountToLength) {
                                OutlinedTextField(
                                    value = lengthText, onValueChange = { lengthText = it }, singleLine = true,
                                    label = { Text(if (useInches) "Length (in)" else "Length (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (strandMode != StrandSolveMode.LengthToCount) {
                                OutlinedTextField(
                                    value = strandPearlCountText, onValueChange = { strandPearlCountText = it }, singleLine = true,
                                    label = { Text("Pearls / strand") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (strandMode != StrandSolveMode.LengthAndCountToDiameter) {
                                OutlinedTextField(
                                    value = centerMmText, onValueChange = { centerMmText = it }, singleLine = true,
                                    label = { Text(if (isGraduated) "Center (mm)" else "Diameter (mm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (isGraduated && strandMode != StrandSolveMode.LengthAndCountToDiameter) {
                                OutlinedTextField(
                                    value = endMmText, onValueChange = { endMmText = it }, singleLine = true,
                                    label = { Text("End (mm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = knotMmText, onValueChange = { knotMmText = it }, singleLine = true,
                                label = { Text("Knot gap (mm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = claspMmText, onValueChange = { claspMmText = it }, singleLine = true,
                                label = { Text("Clasp (mm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = strandCountText, onValueChange = { strandCountText = it }, singleLine = true,
                                label = { Text("Strands (1–5)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        ToolChoice("Pearl Type (SG)", PearlDensityPreset.entries, strandPreset, { "${it.label} (${decimal(it.sg, 2)})" }) { strandPreset = it }

                        strandRes?.let { res ->
                            // Interactive Graphical Necklace Strand Visualization
                            StrandVisualizationCanvas(result = res)

                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(res.styleClassification, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "${res.pearlCountPerStrand} pearls/strand${if (res.strandCount > 1) " (${res.totalPearlCount} total across ${res.strandCount} strands)" else ""}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "Finished length: ${decimal(res.finishedLengthInches, 2)} in. (${decimal(res.finishedLengthCm, 1)} cm) · Clasp ${decimal(res.claspLengthMm, 1)} mm · Knots ${decimal(res.totalKnotLengthMm, 1)} mm",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Diameter: ${if (res.isGraduated) "${decimal(res.endDiameterMm, 1)}–${decimal(res.centerDiameterMm, 1)} mm graduated" else "${decimal(res.centerDiameterMm, 2)} mm uniform"}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Est. pearl weight: ${decimal(res.estimatedTotalWeight.grams, 2)} g · ${decimal(res.estimatedTotalWeight.carats, 1)} ct · ${decimal(res.estimatedTotalWeight.momme, 2)} momme · ${decimal(res.estimatedTotalWeight.pearlGrains, 1)} gr",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            CopyValue(
                                value = "Pearl Strand (${res.styleClassification}, ${if (res.isGraduated) "Graduated ${decimal(res.endDiameterMm, 1)}-${decimal(res.centerDiameterMm, 1)} mm" else "Uniform ${decimal(res.centerDiameterMm, 1)} mm"}): ${res.pearlCountPerStrand} pearls/strand (${res.totalPearlCount} total), ${decimal(res.finishedLengthInches, 2)} in / ${decimal(res.finishedLengthCm, 1)} cm, Est. weight ${decimal(res.estimatedTotalWeight.grams, 2)} g (${decimal(res.estimatedTotalWeight.momme, 2)} momme)",
                                label = "Copy strand summary",
                            )
                            res.notes.forEach { n ->
                                Text("• $n", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StrandVisualizationCanvas(result: StrandCalculationResult) {
    val pearlInk = MaterialTheme.colorScheme.primary
    val claspColor = MaterialTheme.colorScheme.tertiary
    val cordColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Canvas(
        Modifier.fillMaxWidth().height(166.dp)
            .background(surfaceColor, RoundedCornerShape(12.dp))
            .semantics {
                contentDescription = "Graphical strand preview: ${result.pearlCountPerStrand} pearls, ${if (result.isGraduated) "graduated" else "uniform"}, ${result.strandCount} strand(s)."
            }
    ) {
        val cx = size.width / 2f
        val topY = size.height * 0.14f
        val baseRx = size.width * 0.40f
        val baseRy = size.height * 0.36f
        val displayCount = min(result.pearlDiametersMm.size, 55)
        val maxD = result.centerDiameterMm.coerceAtLeast(1.0)

        for (s in 0 until min(result.strandCount, 5)) {
            val scale = 1f + s * 0.11f
            val rx = (baseRx * scale).coerceAtMost(size.width * 0.46f)
            val ry = (baseRy * scale).coerceAtMost(size.height * 0.44f)
            val cy = topY + ry + 6.dp.toPx()

            // Necklace silk cord
            drawOval(
                color = cordColor.copy(alpha = 0.55f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // Draw proportionally sized pearls around the oval (skipping top clasp arc)
            val startDeg = -72.0
            val endDeg = 252.0
            for (i in 0 until displayCount) {
                val frac = if (displayCount == 1) 0.5 else i.toDouble() / (displayCount - 1).toDouble()
                val srcIdx = ((frac * (result.pearlDiametersMm.size - 1)).toInt()).coerceIn(0, result.pearlDiametersMm.lastIndex)
                val dMm = result.pearlDiametersMm[srcIdx]
                val rad = Math.toRadians(startDeg + frac * (endDeg - startDeg))
                val px = cx + (rx * cos(rad)).toFloat()
                val py = cy + (ry * sin(rad)).toFloat()
                val baseRadiusPx = (min(size.width, size.height) * 0.036f).coerceIn(3.dp.toPx(), 7.5.dp.toPx())
                val pr = (baseRadiusPx * (dMm / maxD).toFloat()).coerceAtLeast(2.2.dp.toPx())
                drawCircle(color = Color.White, radius = pr, center = Offset(px, py))
                drawCircle(color = pearlInk.copy(alpha = 0.22f), radius = pr, center = Offset(px, py))
                drawCircle(color = pearlInk, radius = pr, center = Offset(px, py), style = Stroke(0.9.dp.toPx()))
            }
        }
        // Clasp indicator at top center
        drawRoundRect(
            color = claspColor,
            topLeft = Offset(cx - 12.dp.toPx(), topY - 4.dp.toPx()),
            size = Size(24.dp.toPx(), 10.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
        )
    }
}

// ---------------------------------------------------------------------------
// TAB 4: SIDE-BY-SIDE PEARL QUALITY COMPARISON (NO INVENTED COMPOSITE SCORE)
// ---------------------------------------------------------------------------

@Composable
private fun PearlCompareTab(
    dataset: PearlLabDataset,
    left: PearlExaminationRecord,
    right: PearlExaminationRecord,
    onLeftChange: (PearlExaminationRecord) -> Unit,
    onRightChange: (PearlExaminationRecord) -> Unit,
) {
    val comparison = remember(left, right) { PearlEngine.comparePearls(left, right) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AdaptiveHeaderActionRow(
                title = "Side-by-Side Pearl Comparison",
                titleStyle = MaterialTheme.typography.titleMedium,
            ) {
                TextButton(
                    onClick = {
                        val tmp = left
                        onLeftChange(right)
                        onRightChange(tmp)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    NoWrapLabel("Swap")
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PearlEngine.COMPARISON_PRESETS.forEach { (label, pair) ->
                    SuggestionChip(
                        onClick = {
                            onLeftChange(pair.first)
                            onRightChange(pair.second)
                        },
                        label = { Text(label) },
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PearlCompareCard(Modifier.weight(1f), "Specimen A", left, dataset, onLeftChange)
                PearlCompareCard(Modifier.weight(1f), "Specimen B", right, dataset, onRightChange)
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Independent 7 Value Factors Matrix", style = MaterialTheme.typography.titleMedium)
                    comparison.factorComparisons.forEach { (factor, lVal, rVal) ->
                        HorizontalDivider()
                        Text(factor, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(lVal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(rVal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider()
                    comparison.observations.forEach { obs ->
                        Text("• $obs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PearlCompareCard(
    modifier: Modifier,
    heading: String,
    rec: PearlExaminationRecord,
    dataset: PearlLabDataset,
    onChange: (PearlExaminationRecord) -> Unit,
) {
    val hueHex = dataset.findHue(rec.bodycolor)?.swatchHex ?: "#F5F5F5"
    val ovHex = dataset.overtones.firstOrNull { it.name == rec.overtone }?.takeUnless { it.name.startsWith("None") }?.swatchHex

    OutlinedCard(modifier) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(heading, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IllustrativePearlOrb(
                bodyHex = hueHex,
                overtoneHex = ovHex,
                orient = rec.orient !in setOf("None", PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE, PEARL_UNKNOWN),
                lusterGrade = rec.luster,
                sizeDp = 72,
            )
            Text(rec.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            ToolChoice("Luster", PearlEngine.LUSTER_GRADES + PEARL_NOT_EXAMINED, rec.luster, { it }) { onChange(rec.copy(luster = it)) }
            ToolChoice("Surface", PearlEngine.SURFACE_GRADES + PEARL_NOT_EXAMINED, rec.surface, { it }) { onChange(rec.copy(surface = it)) }
            ToolChoice("Shape", PearlEngine.GIA_7_SHAPES, rec.shape, { it }) { onChange(rec.copy(shape = it)) }
            ToolChoice("Color", dataset.hues.map { it.name }, rec.bodycolor, { it }) { onChange(rec.copy(bodycolor = it)) }
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 5: PEARL ENCYCLOPEDIA, SPECIES, IDENTIFICATION/X-RAY & RESEARCH CHARTS
// ---------------------------------------------------------------------------

@Composable
private fun PearlEncyclopediaTab(
    dataset: PearlLabDataset,
    initialFilter: String,
    initialLens: PearlEncyclopediaLens = PearlEncyclopediaLens.Species,
    onOpenColorLab: () -> Unit = {},
) {
    var lens by rememberSaveable { mutableStateOf(initialLens) }
    var query by rememberSaveable { mutableStateOf(initialFilter) }
    LaunchedEffect(initialLens) { lens = initialLens }
    LaunchedEffect(initialFilter) { if (initialFilter.isNotBlank()) query = initialFilter }
    var waterFilter by rememberSaveable { mutableStateOf("All") }
    val q = query.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search species, X-ray, treatments, CIBJO, momme...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PearlEncyclopediaLens.entries.forEach { itemLens ->
                    FilterChip(selected = lens == itemLens, onClick = { lens = itemLens }, label = { Text(itemLens.label) })
                }
            }
        }

        when (lens) {
            PearlEncyclopediaLens.Species -> {
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Saltwater", "Freshwater", "Non-Nacreous").forEach { wf ->
                            FilterChip(selected = waterFilter == wf, onClick = { waterFilter = wf }, label = { Text(wf) })
                        }
                    }
                }
                val filtered = dataset.species.filter { sp ->
                    val waterOk = when (waterFilter) {
                        "Saltwater" -> sp.habitatWater.contains("Saltwater", true) && sp.isNacreous
                        "Freshwater" -> sp.habitatWater.contains("Freshwater", true)
                        "Non-Nacreous" -> !sp.isNacreous
                        else -> true
                    }
                    waterOk && (q.isEmpty() || "${sp.commonType} ${sp.scientificName} ${sp.commonMollusk} ${sp.keyRegions} ${sp.typicalColors} ${sp.notes}".contains(q, true))
                }
                items(filtered, key = { it.id }) { sp ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(sp.commonType, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${sp.scientificName} · ${sp.commonMollusk}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(PearlStore.toSourceReference(dataset, sp.sourceId, sp.locator)),
                                )
                            }
                            Text(
                                "${sp.habitatWater} · ${if (sp.isNacreous) "Nacreous" else "Non-nacreous"} · Typical size: ${sp.typicalSizeMm}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text("Formation / Nucleation: ${sp.nucleationMethod}", style = MaterialTheme.typography.bodySmall)
                            Text("Typical colors: ${sp.typicalColors}", style = MaterialTheme.typography.bodySmall)
                            Text("Regions: ${sp.keyRegions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(sp.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            PearlEncyclopediaLens.IdTreatments -> {
                item {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Examination limitation notice: Visual inspection and candling cannot definitively separate natural pearls from non-beaded cultured pearls or confirm untreated status. Laboratory X-radiography, micro-CT, and spectroscopy are required.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                val filtered = dataset.treatmentsTesting.filter {
                    q.isEmpty() || "${it.name} ${it.category} ${it.targetPearls} ${it.visualCues} ${it.labTestingCues}".contains(q, true)
                }
                items(filtered, key = { it.id }) { tr ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(tr.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${tr.category} · ${tr.targetPearls}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(PearlStore.toSourceReference(dataset, tr.sourceId, tr.locator)),
                                )
                            }
                            Text("Visual / microscopic cues: ${tr.visualCues}", style = MaterialTheme.typography.bodySmall)
                            Text("Laboratory testing: ${tr.labTestingCues}", style = MaterialTheme.typography.bodySmall)
                            Text("Disclosure: ${tr.disclosureNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            PearlEncyclopediaLens.Terminology -> {
                val filtered = dataset.terminology.filter {
                    q.isEmpty() || "${it.term} ${it.category} ${it.definition}".contains(q, true)
                }
                items(filtered, key = { it.id }) { term ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(term.term, style = MaterialTheme.typography.titleMedium)
                                    Text(term.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(PearlStore.toSourceReference(dataset, term.sourceId, term.locator)),
                                )
                            }
                            Text(term.definition, style = MaterialTheme.typography.bodySmall)
                            DictionaryLink(term.term.substringBefore(" &").substringBefore(" ("))
                        }
                    }
                }
            }

            PearlEncyclopediaLens.Research -> {
                if (dataset.studies.isNotEmpty()) {
                    items(dataset.studies, key = { it.id }) { st ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(st.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${st.authors} (${st.year})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    ContextualSourceInfoIcon(
                                        references = listOf(PearlStore.toSourceReference(dataset, st.sourceId, st.locator)),
                                    )
                                }
                                Text(st.summary, style = MaterialTheme.typography.bodySmall)
                                val maxVal = st.series.maxOfOrNull { it.numericValue }?.coerceAtLeast(1.0) ?: 1.0
                                st.series.forEach { pt ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        AdaptiveLabelValueRow(
                                            label = pt.label,
                                            value = "${pt.countValue ?: decimal(pt.numericValue, 1)} ${pt.metricUnit}",
                                            labelStyle = MaterialTheme.typography.bodySmall,
                                            labelFontWeight = FontWeight.Medium,
                                            valueStyle = MaterialTheme.typography.bodySmall,
                                            valueColor = MaterialTheme.colorScheme.primary,
                                        )
                                        Box(
                                            Modifier.fillMaxWidth().height(9.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        ) {
                                            Box(
                                                Modifier.fillMaxHeight()
                                                    .fillMaxWidth((pt.numericValue / maxVal).toFloat().coerceIn(0.04f, 1f))
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        pt.notes?.let { n ->
                                            Text(n, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Text("Standard Strand Lengths & Trade Weight Units", style = MaterialTheme.typography.titleMedium) }
                items(dataset.strandStandards, key = { it.id }) { ss ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${ss.styleName} · ${ss.lengthInches} (${ss.lengthCm})", style = MaterialTheme.typography.titleSmall)
                                Text(ss.typicalUse, style = MaterialTheme.typography.bodySmall)
                                Text(ss.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ContextualSourceInfoIcon(
                                references = listOf(PearlStore.toSourceReference(dataset, ss.sourceId, ss.locator)),
                            )
                        }
                    }
                }
            }
        }
    }
}
