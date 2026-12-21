package com.roshanravan.mineralatlas

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.visualizer.GamutAndBasisBadgeRow
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundOption
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundSelector
import com.roshanravan.mineralatlas.visualizer.resolveSurroundColor
import com.roshanravan.mineralatlas.visualizer.toComposeColor
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class FancyDiamondTab(val label: String) {
    Explorer("Hue & Builder"),
    Compare("Compare"),
    Science("Science & Types"),
    Studies("Studies & Icons"),
}

private enum class ScienceLens(val label: String) {
    Causes("Causes of Color"),
    Types("Diamond Types"),
    Screening("Origin & Treatments"),
    Terminology("Terminology"),
}

private fun parseSwatchColor(hex: String): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(Color(0xFF78909C))

@Composable
internal fun FancyDiamondLabScreen(
    initialQuery: String = "",
    onOpenCutLibrary: (String) -> Unit = {},
    onOpenColorLab: () -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { FancyDiamondStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(FancyDiamondTab.Explorer) }
    var selectedHueName by rememberSaveable { mutableStateOf("Blue") }
    var openInterpreterSignal by rememberSaveable { mutableStateOf(false) }
    var prefillDescriptionSignal by rememberSaveable { mutableStateOf("") }
    var cleanedFilter by rememberSaveable { mutableStateOf("") }
    var savedItems by remember { mutableStateOf(FancyDiamondStore.loadSavedDescriptions(context)) }
    var favoriteIds by remember { mutableStateOf(FancyDiamondStore.loadFavorites(context)) }

    // Shared compare state so Builder & Notable Diamonds can send specimens directly to Compare
    var leftSpecimen by remember { mutableStateOf(FancyDiamondEngine.COMPARISON_PRESETS.first().second.first) }
    var rightSpecimen by remember { mutableStateOf(FancyDiamondEngine.COMPARISON_PRESETS.first().second.second) }

    // Support direct subtool & natural-language deep-links from Universal Tool Finder
    LaunchedEffect(initialQuery) {
        val raw = initialQuery.trim()
        if (raw.isEmpty()) return@LaunchedEffect
        val parts = raw.split('|', limit = 2)
        val first = parts[0].trim()
        val tail = parts.getOrNull(1)?.trim().orEmpty()
        cleanedFilter = tail
        when (first.lowercase()) {
            "subtool:explorer", "subtool:builder" -> {
                activeTab = FancyDiamondTab.Explorer
                openInterpreterSignal = false
                if (tail.isNotEmpty()) prefillDescriptionSignal = tail
                return@LaunchedEffect
            }
            "subtool:interpreter" -> {
                activeTab = FancyDiamondTab.Explorer
                openInterpreterSignal = true
                if (tail.isNotEmpty()) prefillDescriptionSignal = tail
                return@LaunchedEffect
            }
            "subtool:compare" -> {
                activeTab = FancyDiamondTab.Compare
                return@LaunchedEffect
            }
            "subtool:science" -> {
                activeTab = FancyDiamondTab.Science
                return@LaunchedEffect
            }
            "subtool:studies" -> {
                activeTab = FancyDiamondTab.Studies
                return@LaunchedEffect
            }
        }
        val q = tail.ifEmpty { raw }
        cleanedFilter = q
        dataset.findHue(q)?.let {
            selectedHueName = it.name
            activeTab = FancyDiamondTab.Explorer
            return@LaunchedEffect
        }
        val matchedHue = dataset.hues
            .sortedByDescending { it.name.length }
            .firstOrNull { q.contains(it.name, ignoreCase = true) }
        if (matchedHue != null && (q.contains("fancy", true) || q.contains("faint", true) || q.contains("light", true))) {
            selectedHueName = matchedHue.name
            prefillDescriptionSignal = q
            activeTab = FancyDiamondTab.Explorer
            return@LaunchedEffect
        }
        if (dataset.notableDiamonds.any { it.name.contains(q, ignoreCase = true) } ||
            dataset.studies.any { it.title.contains(q, ignoreCase = true) || it.hueFocus.contains(q, ignoreCase = true) }
        ) {
            activeTab = FancyDiamondTab.Studies
            return@LaunchedEffect
        }
        if (dataset.colorCauses.any { it.name.contains(q, true) || it.defectCode.contains(q, true) } ||
            dataset.diamondTypes.any { it.typeCode.contains(q, true) } ||
            dataset.treatmentsScreening.any { it.processName.contains(q, true) } ||
            dataset.terminology.any { it.term.contains(q, true) }
        ) {
            activeTab = FancyDiamondTab.Science
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Mode tabs
        PrimaryScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            edgePadding = 12.dp,
        ) {
            FancyDiamondTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            FancyDiamondTab.Explorer -> ExplorerAndBuilderTab(
                dataset = dataset,
                selectedHueName = selectedHueName,
                onSelectHue = { selectedHueName = it },
                savedItems = savedItems,
                onSave = { item -> savedItems = FancyDiamondStore.saveDescription(context, item) },
                onDeleteSaved = { id -> savedItems = FancyDiamondStore.deleteDescription(context, id) },
                onSendToCompare = { specimen ->
                    leftSpecimen = specimen
                    activeTab = FancyDiamondTab.Compare
                },
                initialOpenInterpreter = openInterpreterSignal,
                prefillDescription = prefillDescriptionSignal,
                onOpenColorLab = onOpenColorLab,
            )
            FancyDiamondTab.Compare -> CompareTab(
                dataset = dataset,
                left = leftSpecimen,
                right = rightSpecimen,
                onLeftChange = { leftSpecimen = it },
                onRightChange = { rightSpecimen = it },
            )
            FancyDiamondTab.Science -> ScienceAndScreeningTab(
                dataset = dataset,
                initialFilter = cleanedFilter,
            )
            FancyDiamondTab.Studies -> StudiesAndIconsTab(
                dataset = dataset,
                favoriteIds = favoriteIds,
                initialFilter = initialQuery,
                onToggleFavorite = { id -> favoriteIds = FancyDiamondStore.toggleFavorite(context, id) },
                onCompareNotable = { notable ->
                    val parsed = FancyDiamondEngine.interpretColorDescription(dataset, notable.giaColorGrade, NomenclatureSystem.GiaDiamond)
                    val targetHue = parsed.matchedHueSpec?.name ?: "Blue"
                    val targetGrade = parsed.recognizedGrade ?: "Fancy"
                    val targetMod = parsed.modifiers.firstOrNull()
                    leftSpecimen = ColorComparisonSpecimen(
                        title = "${notable.name} (${decimal(notable.weightCt, 2)} ct)",
                        grade = targetGrade,
                        modifier = targetMod,
                        hueName = targetHue,
                        diamondType = notable.diamondType,
                        notes = notable.scientificHighlights,
                    )
                    activeTab = FancyDiamondTab.Compare
                },
                onOpenCutLibrary = onOpenCutLibrary,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 1: INTERACTIVE 27-HUE WHEEL + DESCRIPTION BUILDER & INTERPRETER
// ---------------------------------------------------------------------------

@Composable
private fun ExplorerAndBuilderTab(
    dataset: DiamondLabDataset,
    selectedHueName: String,
    onSelectHue: (String) -> Unit,
    savedItems: List<SavedDiamondDescription>,
    onSave: (SavedDiamondDescription) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onSendToCompare: (ColorComparisonSpecimen) -> Unit,
    initialOpenInterpreter: Boolean = false,
    prefillDescription: String = "",
    onOpenColorLab: () -> Unit = {},
) {
    val selectedHue = dataset.findHue(selectedHueName) ?: dataset.hues.first()
    var selectedGrade by rememberSaveable { mutableStateOf("Fancy") }
    var upperRangeGrade by rememberSaveable { mutableStateOf("Fancy Intense") }
    var mountedRange by rememberSaveable { mutableStateOf(false) }
    var selectedModifier by rememberSaveable { mutableStateOf("None") }
    var selectedDistribution by rememberSaveable { mutableStateOf(UNKNOWN_STATE) }
    var selectedDiamondType by rememberSaveable { mutableStateOf(UNKNOWN_STATE) }
    var examNotes by rememberSaveable { mutableStateOf("") }

    var showInterpreter by rememberSaveable { mutableStateOf(initialOpenInterpreter) }
    var interpreterMode by rememberSaveable { mutableStateOf(NomenclatureSystem.GiaDiamond) }
    var interpreterInput by rememberSaveable { mutableStateOf("Fancy Deep grayish blue") }

    LaunchedEffect(initialOpenInterpreter, prefillDescription) {
        if (initialOpenInterpreter) showInterpreter = true
        if (prefillDescription.isNotBlank()) {
            interpreterInput = prefillDescription
            if (listOf("slpp", "stpr", "gy/yg", "gemewizard").any { prefillDescription.contains(it, true) }) {
                interpreterMode = NomenclatureSystem.GemewizardShorthand
                showInterpreter = true
            } else {
                val matchedGrade = selectedHue.validGrades
                    .sortedByDescending { it.length }
                    .firstOrNull { prefillDescription.contains(it, ignoreCase = true) }
                if (matchedGrade != null) selectedGrade = matchedGrade
            }
        }
    }

    // Keep grade sensible when switching to Red / White / Black (Fancy only) or Yellow (Fancy Light+)
    LaunchedEffect(selectedHue.name) {
        if (selectedGrade != UNKNOWN_STATE && selectedHue.validGrades.none { it.equals(selectedGrade, true) }) {
            selectedGrade = selectedHue.validGrades.firstOrNull { it == "Fancy" } ?: selectedHue.validGrades.first()
        }
    }

    val built = remember(selectedHue.name, selectedGrade, selectedModifier, selectedDistribution, mountedRange, upperRangeGrade) {
        FancyDiamondEngine.buildGiaColorDescription(
            dataset = dataset,
            grade = selectedGrade,
            optionalModifier = selectedModifier,
            hueName = selectedHue.name,
            distribution = selectedDistribution,
            isMountedRange = mountedRange,
            upperRangeGrade = if (mountedRange) upperRangeGrade else null,
        )
    }

    val interpreted = remember(interpreterInput, interpreterMode, dataset) {
        FancyDiamondEngine.interpretColorDescription(dataset, interpreterInput, interpreterMode)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Compact laboratory guidance banner
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (dataset.isPrivateDatabase) "Fancy Color Diamond Laboratory" else "Fancy Color Diamond Lab (Standard Core)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Illustrative hues & educational nomenclature tools only. Never grades from screen RGB or determines origin automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ContextualSourceInfoIcon(
                        references = listOf(FancyDiamondStore.toSourceReference(dataset, selectedHue.sourceId, selectedHue.locator)),
                    )
                }
            }
        }

        // Interactive 27-Hue GIA Wheel + 5 Special Categories
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdaptiveHeaderActionRow(
                        title = "GIA 27-Hue Circle & Special Categories",
                        titleStyle = MaterialTheme.typography.titleMedium,
                        inlineThresholdDp = 420.dp,
                    ) {
                        NoWrapLabel(
                            text = "Illustrative only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    GiaHueWheelCanvas(
                        hues = dataset.circleHues,
                        selectedHue = selectedHue,
                        onSelect = { onSelectHue(it.name) },
                    )

                    // Quick hue pills for 5 Special Appearance Categories
                    Text("Special appearance categories (non-hue)", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dataset.specialHues.forEach { sp ->
                            FilterChip(
                                selected = selectedHue.name == sp.name,
                                onClick = { onSelectHue(sp.name) },
                                leadingIcon = {
                                    Box(
                                        Modifier.size(12.dp).clip(CircleShape)
                                            .background(parseSwatchColor(sp.swatchHex))
                                            .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                },
                                label = { Text(sp.name) },
                            )
                        }
                    }

                    // Selected hue structured analysis
                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                .background(parseSwatchColor(selectedHue.swatchHex))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (selectedHue.isSpecial) "${selectedHue.name} · Special Category"
                                else "#${selectedHue.wheelOrder}/27 · ${selectedHue.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "${selectedHue.modifierRole} · ${selectedHue.warmth}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ContextualSourceInfoIcon(
                            references = listOf(FancyDiamondStore.toSourceReference(dataset, selectedHue.sourceId, selectedHue.locator)),
                        )
                    }

                    // Hue-specific valid GIA Fancy grades visual strip
                    Text("Applicable GIA Fancy-grade terms for ${selectedHue.name}", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FancyDiamondEngine.ALL_9_GIA_GRADES.forEach { g ->
                            val valid = selectedHue.validGrades.any { it.equals(g, true) }
                            AssistChip(
                                onClick = { if (valid) selectedGrade = g },
                                enabled = valid,
                                label = { Text(g, style = MaterialTheme.typography.labelSmall) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (selectedGrade.equals(g, true) && valid)
                                        MaterialTheme.colorScheme.secondaryContainer
                                    else Color.Transparent,
                                ),
                            )
                        }
                    }

                    Text("D–Z boundary: ${selectedHue.dzTransition}", style = MaterialTheme.typography.bodySmall)
                    Text("Low-saturation consolidation: ${selectedHue.lowSatConsolidation}", style = MaterialTheme.typography.bodySmall)
                    Text(selectedHue.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Toggle between Description Builder & Description Interpreter
        item {
            ResponsiveChipFlow(horizontalSpacing = 8.dp) {
                FilterChip(
                    selected = !showInterpreter,
                    onClick = { showInterpreter = false },
                    label = { NoWrapLabel("GIA Description Builder") },
                )
                FilterChip(
                    selected = showInterpreter,
                    onClick = { showInterpreter = true },
                    label = { NoWrapLabel("Description Interpreter") },
                )
            }
        }

        if (!showInterpreter) {
            // PROFESSIONAL GIA COLOR DESCRIPTION BUILDER
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Professional GIA Description Builder", style = MaterialTheme.typography.titleMedium)

                        // Preview box
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape)
                                        .background(parseSwatchColor(built.swatchHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        built.formattedDescription,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        buildString {
                                            append("Dominant: ${built.dominantHue}")
                                            if (built.modifyingComponents.isNotEmpty()) {
                                                append(" · Modifiers: ${built.modifyingComponents.joinToString(", ")}")
                                            }
                                            append(" · Dist.: ${built.colorDistribution}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }

                        if (!built.isValidForHue) {
                            Text(
                                "Note: Selected grade is outside typical GIA Fancy grades for ${selectedHue.name}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        // Selectors
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ToolChoice(
                                label = "Grade",
                                options = listOf(UNKNOWN_STATE) + FancyDiamondEngine.ALL_9_GIA_GRADES,
                                selected = selectedGrade,
                                display = { it },
                                change = { selectedGrade = it },
                            )
                            ToolChoice(
                                label = "Modifier",
                                options = FancyDiamondEngine.OPTIONAL_LOW_SAT_MODIFIERS,
                                selected = selectedModifier,
                                display = { it },
                                change = { selectedModifier = it },
                            )
                            ToolChoice(
                                label = "Hue",
                                options = dataset.hues.map { it.name },
                                selected = selectedHue.name,
                                display = { it },
                                change = onSelectHue,
                            )
                        }

                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ToolChoice(
                                label = "Distribution",
                                options = FancyDiamondEngine.COLOR_DISTRIBUTIONS,
                                selected = selectedDistribution,
                                display = { it },
                                change = { selectedDistribution = it },
                            )
                            ToolChoice(
                                label = "Diamond Type",
                                options = FancyDiamondEngine.DIAMOND_TYPE_CHOICES,
                                selected = selectedDiamondType,
                                display = { it },
                                change = { selectedDiamondType = it },
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(checked = mountedRange, onCheckedChange = { mountedRange = it })
                            Text("Mounted diamond grade range", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (mountedRange) {
                            ToolChoice(
                                label = "Upper range grade",
                                options = FancyDiamondEngine.ALL_9_GIA_GRADES,
                                selected = upperRangeGrade,
                                display = { it },
                                change = { upperRangeGrade = it },
                            )
                        }

                        OutlinedTextField(
                            value = examNotes,
                            onValueChange = { examNotes = it },
                            label = { Text("Examination notes (optional, offline)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Action row
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onSave(
                                        SavedDiamondDescription(
                                            id = "${System.currentTimeMillis()}-${selectedHue.name}",
                                            description = built.formattedDescription,
                                            hueName = selectedHue.name,
                                            grade = built.gradeTerm,
                                            modifier = selectedModifier.takeIf { it != "None" && it != UNKNOWN_STATE },
                                            distribution = selectedDistribution,
                                            diamondType = selectedDiamondType,
                                            notes = examNotes.trim(),
                                            createdEpochMs = System.currentTimeMillis(),
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSendToCompare(
                                        ColorComparisonSpecimen(
                                            title = "Custom Specimen",
                                            grade = selectedGrade.takeIf { it != UNKNOWN_STATE } ?: "Fancy",
                                            modifier = selectedModifier.takeIf { it != "None" && it != UNKNOWN_STATE },
                                            hueName = selectedHue.name,
                                            diamondType = selectedDiamondType,
                                            notes = examNotes.trim(),
                                        )
                                    )
                                }
                            ) {
                                ScienceIcon(ScienceGlyph.Comparison, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compare")
                            }
                            CopyValue(
                                value = "${built.formattedDescription} (Distribution: $selectedDistribution; Type: $selectedDiamondType)",
                                label = "Copy",
                            )
                        }

                        built.guidanceNotes.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            // PROFESSIONAL COLOR DESCRIPTION INTERPRETER (GIA vs GEMEWIZARD STRICT SEPARATION)
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Description & Shorthand Interpreter",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            ContextualSourceInfoIcon(
                                references = listOf(
                                    FancyDiamondStore.toSourceReference(
                                        dataset,
                                        if (interpreterMode == NomenclatureSystem.GiaDiamond) "gg" else "gw",
                                        if (interpreterMode == NomenclatureSystem.GiaDiamond) "pp. 142–148" else "p. 1",
                                    )
                                ),
                            )
                        }

                        ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                            NomenclatureSystem.entries.forEach { sys ->
                                FilterChip(
                                    selected = interpreterMode == sys,
                                    onClick = {
                                        interpreterMode = sys
                                        interpreterInput = if (sys == NomenclatureSystem.GiaDiamond) {
                                            "Fancy Deep grayish blue"
                                        } else {
                                            "Fancy slpP"
                                        }
                                    },
                                    label = { NoWrapLabel(sys.label) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = interpreterInput,
                            onValueChange = { interpreterInput = it },
                            label = {
                                Text(
                                    if (interpreterMode == NomenclatureSystem.GiaDiamond)
                                        "Enter GIA colored diamond description"
                                    else "Enter Gemewizard shorthand (e.g. Fancy slpP)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Quick test examples
                        val examples = if (interpreterMode == NomenclatureSystem.GiaDiamond) {
                            listOf("Fancy Deep grayish blue", "Fancy Intense purplish pink", "Fancy Dark grayish yellowish green", "Fancy Light to Fancy yellow")
                        } else {
                            listOf("Fancy slpP", "Fancy deep stpR", "Fancy light GY/YG")
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            examples.forEach { ex ->
                                SuggestionChip(onClick = { interpreterInput = ex }, label = { Text(ex) })
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(interpreted.interpretationSummary, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Grade: ${interpreted.recognizedGrade ?: UNKNOWN_STATE} · Dominant: ${interpreted.dominantHue ?: UNKNOWN_STATE}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (interpreted.modifiers.isNotEmpty()) {
                                    Text(
                                        "Modifiers: ${interpreted.modifiers.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                interpreted.giaEquivalenceNote?.let { eq ->
                                    Text(eq, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                interpreted.warnings.forEach { w ->
                                    Text("Caution: $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        if (interpreterMode == NomenclatureSystem.GemewizardShorthand && dataset.gemewizardNotations.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Gemewizard Reference Notations (Separate from GIA)", style = MaterialTheme.typography.labelLarge)
                            dataset.gemewizardNotations.forEach { gw ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${gw.code} → ${gw.fullDescription}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(gw.systemBoundaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Offline Descriptions
        if (savedItems.isNotEmpty()) {
            item { Text("Saved Descriptions (${savedItems.size})", style = MaterialTheme.typography.titleMedium) }
            items(savedItems, key = { it.id }) { item ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.description, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Dist.: ${item.distribution} · Type: ${item.diamondType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (item.notes.isNotBlank()) {
                                Text(item.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = {
                            onSendToCompare(
                                ColorComparisonSpecimen(
                                    title = "Saved Specimen",
                                    grade = item.grade.substringBefore(" to "),
                                    modifier = item.modifier,
                                    hueName = item.hueName,
                                    diamondType = item.diamondType,
                                    notes = item.notes,
                                )
                            )
                        }) {
                            ScienceIcon(ScienceGlyph.Comparison, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteSaved(item.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete saved description")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiaHueWheelCanvas(
    hues: List<DiamondHueSpec>,
    selectedHue: DiamondHueSpec,
    onSelect: (DiamondHueSpec) -> Unit,
) {
    if (hues.isEmpty()) return
    val outlineColor = MaterialTheme.colorScheme.outline
    val highlightColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface
    val sweep = 360f / hues.size

    Box(
        modifier = Modifier.fillMaxWidth().height(236.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(228.dp)
                .semantics {
                    contentDescription = "GIA 27-hue colored diamond wheel. Selected hue: ${selectedHue.name}."
                }
                .pointerInput(hues) {
                    detectTapGestures { tap ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tap.x - cx
                        val dy = tap.y - cy
                        val dist = hypot(dx.toDouble(), dy.toDouble())
                        val outerR = minOf(cx, cy) * 0.96
                        val innerR = minOf(cx, cy) * 0.40
                        if (dist in innerR..outerR) {
                            // 0° at 12 o'clock (-90° in standard atan2) moving clockwise
                            val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                            val normDeg = ((rawDeg % 360.0) + 360.0) % 360.0
                            val idx = (normDeg / (360.0 / hues.size)).toInt().coerceIn(0, hues.lastIndex)
                            onSelect(hues[idx])
                        }
                    }
                }
        ) {
            val radius = size.minDimension / 2f * 0.94f
            val innerRadius = radius * 0.48f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            hues.forEachIndexed { idx, hue ->
                val startAngle = -90f + idx * sweep
                val swatch = parseSwatchColor(hue.swatchHex)
                drawArc(
                    color = swatch,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                if (hue.name == selectedHue.name) {
                    drawArc(
                        color = highlightColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }
            // Subtle radial dividers
            for (idx in hues.indices) {
                val rad = ((-90.0 + idx * sweep) * PI / 180.0)
                drawLine(
                    color = surfaceColor.copy(alpha = 0.65f),
                    start = Offset(center.x + (innerRadius * cos(rad)).toFloat(), center.y + (innerRadius * sin(rad)).toFloat()),
                    end = Offset(center.x + (radius * cos(rad)).toFloat(), center.y + (radius * sin(rad)).toFloat()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            // Center hole & selected illustrative swatch
            drawCircle(color = surfaceColor, radius = innerRadius, center = center)
            drawCircle(
                color = parseSwatchColor(selectedHue.swatchHex),
                radius = innerRadius * 0.72f,
                center = center,
            )
            drawCircle(
                color = outlineColor,
                radius = innerRadius * 0.72f,
                center = center,
                style = Stroke(width = 1.25.dp.toPx()),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 2: SIDE-BY-SIDE COLOR COMPARISON
// ---------------------------------------------------------------------------

@Composable
private fun CompareTab(
    dataset: DiamondLabDataset,
    left: ColorComparisonSpecimen,
    right: ColorComparisonSpecimen,
    onLeftChange: (ColorComparisonSpecimen) -> Unit,
    onRightChange: (ColorComparisonSpecimen) -> Unit,
) {
    val comparison = remember(left, right, dataset) {
        FancyDiamondEngine.compareFancyColors(dataset, left, right)
    }
    var surroundCode by rememberSaveable { mutableStateOf(MunsellSurroundOption.MUNSELL_N6.code) }
    val activeSurround = remember(surroundCode) {
        MunsellSurroundOption.entries.firstOrNull { it.code == surroundCode } ?: MunsellSurroundOption.MUNSELL_N6
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AdaptiveHeaderActionRow(
                title = "Side-by-Side Comparison",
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

        // Benchmark Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Published & gemological comparison presets", style = MaterialTheme.typography.labelMedium)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FancyDiamondEngine.COMPARISON_PRESETS.forEach { (label, pair) ->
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
        }

        // Neutral Munsell Viewing Surround Toggle (WP-03)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Neutral viewing surround (ASTM D1535)", style = MaterialTheme.typography.labelMedium)
                MunsellSurroundSelector(selected = activeSurround, onSelect = { surroundCode = it.code })
            }
        }

        // Visual Side-by-Side Swatches & Controls
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecimenCompareCard(
                    modifier = Modifier.weight(1f),
                    heading = "Specimen A",
                    specimen = left,
                    built = comparison.leftBuilt,
                    perceptual = comparison.leftPerceptual,
                    surround = activeSurround,
                    dataset = dataset,
                    onChange = onLeftChange,
                )
                SpecimenCompareCard(
                    modifier = Modifier.weight(1f),
                    heading = "Specimen B",
                    specimen = right,
                    built = comparison.rightBuilt,
                    perceptual = comparison.rightPerceptual,
                    surround = activeSurround,
                    dataset = dataset,
                    onChange = onRightChange,
                )
            }
        }

        // Comparative Analysis Card
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Comparative Color-Space Analysis", style = MaterialTheme.typography.titleMedium)
                    val leftHue = dataset.findHue(left.hueName)
                    val rightHue = dataset.findHue(right.hueName)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill(
                            label = "Hue separation",
                            value = comparison.hueStepDistance?.let { "$it / 27 steps" } ?: "Special category",
                            modifier = Modifier.weight(1f),
                        )
                        MetricPill(
                            label = "Grade steps",
                            value = comparison.gradeRankDelta?.let {
                                when {
                                    it == 0 -> "Same tier"
                                    it > 0 -> "+$it toward B"
                                    else -> "${-it} toward A"
                                }
                            } ?: "Unranked",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    comparison.perceptualDelta?.let { delta ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill(
                                label = "CIEDE2000 (ΔE00)",
                                value = String.format(Locale.US, "%.2f", delta.deltaE2000),
                                modifier = Modifier.weight(1f),
                            )
                            MetricPill(
                                label = "ΔL* / ΔC* / Δh°",
                                value = String.format(Locale.US, "%+.1f / %+.1f / %.1f°", delta.deltaL, delta.deltaC, delta.deltaH),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    comparison.leftPerceptual?.let { lp ->
                        GamutAndBasisBadgeRow(mappedRgb = lp.mappedRgb, basisLabel = "Educational Simulation · CIE D65 / OKLCH")
                    }
                    if (leftHue != null && rightHue != null) {
                        Text(
                            "Valid Fancy grades: A (${leftHue.name}) = ${leftHue.validGrades.size} tiers · B (${rightHue.name}) = ${rightHue.validGrades.size} tiers",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    comparison.keyDifferences.forEach { diff ->
                        Text("• $diff", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Illustrative swatches show relative hue family only; never grade physical stones against a phone screen.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecimenCompareCard(
    modifier: Modifier,
    heading: String,
    specimen: ColorComparisonSpecimen,
    built: BuiltColorDescription,
    perceptual: FancyColorPerceptualPoint?,
    surround: MunsellSurroundOption,
    dataset: DiamondLabDataset,
    onChange: (ColorComparisonSpecimen) -> Unit,
) {
    OutlinedCard(modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(heading, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(resolveSurroundColor(surround))
                    .padding(6.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(8.dp))
                        .background(perceptual?.mappedRgb?.toComposeColor() ?: parseSwatchColor(built.swatchHex))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            specimen.hueName,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            if (perceptual != null) {
                Text(
                    "L* ${String.format(Locale.US, "%.1f", perceptual.lab.l)} · a* ${String.format(Locale.US, "%+.1f", perceptual.lab.a)} · b* ${String.format(Locale.US, "%+.1f", perceptual.lab.b)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(specimen.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(built.formattedDescription, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("Type: ${specimen.diamondType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            ToolChoice(
                label = "Grade",
                options = FancyDiamondEngine.ALL_9_GIA_GRADES,
                selected = specimen.grade,
                display = { it },
                change = { onChange(specimen.copy(grade = it)) },
            )
            ToolChoice(
                label = "Mod",
                options = listOf("None", "Grayish", "Brownish", "Purplish", "Orangy", "Yellowish", "Greenish", "Bluish"),
                selected = specimen.modifier ?: "None",
                display = { it },
                change = { onChange(specimen.copy(modifier = it.takeUnless { v -> v == "None" })) },
            )
            ToolChoice(
                label = "Hue",
                options = dataset.hues.map { it.name },
                selected = specimen.hueName,
                display = { it },
                change = { onChange(specimen.copy(hueName = it)) },
            )
            if (specimen.notes.isNotBlank()) {
                Text(specimen.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 3: CAUSES OF COLOR, DIAMOND TYPES, TREATMENTS & COMMERCIAL TERMINOLOGY
// ---------------------------------------------------------------------------

@Composable
private fun ScienceAndScreeningTab(
    dataset: DiamondLabDataset,
    initialFilter: String,
) {
    var lens by rememberSaveable { mutableStateOf(ScienceLens.Causes) }
    var search by rememberSaveable { mutableStateOf(initialFilter) }
    val q = search.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Filter defects, types (IaA–IIb), treatments, terms") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScienceLens.entries.forEach { itemLens ->
                    FilterChip(
                        selected = lens == itemLens,
                        onClick = { lens = itemLens },
                        label = { Text(itemLens.label) },
                    )
                }
            }
        }

        when (lens) {
            ScienceLens.Causes -> {
                val filtered = dataset.colorCauses.filter {
                    q.isEmpty() || "${it.name} ${it.defectCode} ${it.typicalHues} ${it.diamondTypes} ${it.spectralFeatures}".contains(q, true)
                }
                items(filtered, key = { it.id }) { cause ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(cause.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${cause.defectCode} · ${cause.diamondTypes}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(FancyDiamondStore.toSourceReference(dataset, cause.sourceId, cause.locator)),
                                )
                            }
                            Text("Typical hues: ${cause.typicalHues}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("Mechanism: ${cause.opticalMechanism}", style = MaterialTheme.typography.bodySmall)
                            Text("Spectroscopy: ${cause.spectralFeatures}", style = MaterialTheme.typography.bodySmall)
                            Text("Luminescence: ${cause.luminescence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(cause.stabilityNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            ScienceLens.Types -> {
                val filtered = dataset.diamondTypes.filter {
                    q.isEmpty() || "${it.typeCode} ${it.parentType} ${it.impurityStructure} ${it.irFeatures} ${it.typicalColors}".contains(q, true)
                }
                items(filtered, key = { it.id }) { dt ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(dt.typeCode, style = MaterialTheme.typography.titleMedium)
                                    Text(dt.parentType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(FancyDiamondStore.toSourceReference(dataset, dt.sourceId, dt.locator)),
                                )
                            }
                            Text("Atomic structure: ${dt.impurityStructure}", style = MaterialTheme.typography.bodySmall)
                            Text("FTIR features: ${dt.irFeatures}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("SWUV: ${dt.swuvTransparency} · Electrical: ${dt.electricalConductivity}", style = MaterialTheme.typography.bodySmall)
                            Text("Typical colors: ${dt.typicalColors}", style = MaterialTheme.typography.bodySmall)
                            Text(dt.rarityNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            ScienceLens.Screening -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Educational laboratory reference only: MineralAtlas does NOT automatically determine natural vs. treated or synthetic origin. Definitive origin requires FTIR, cryogenic UV-Vis, PL spectroscopy, and fluorescence imaging.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                val filtered = dataset.treatmentsScreening.filter {
                    q.isEmpty() || "${it.processName} ${it.category} ${it.targetColors} ${it.visualMicroscopicCues} ${it.spectroscopicLabCues}".contains(q, true)
                }
                items(filtered, key = { it.id }) { tr ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(tr.processName, style = MaterialTheme.typography.titleMedium)
                                    Text("${tr.category} · ${tr.targetColors}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(FancyDiamondStore.toSourceReference(dataset, tr.sourceId, tr.locator)),
                                )
                            }
                            Text("Visual / microscopic cues: ${tr.visualMicroscopicCues}", style = MaterialTheme.typography.bodySmall)
                            Text("Spectroscopic / lab cues: ${tr.spectroscopicLabCues}", style = MaterialTheme.typography.bodySmall)
                            Text("Reporting: ${tr.reportingPolicy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Caution: ${tr.cautionNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            ScienceLens.Terminology -> {
                val filtered = dataset.terminology.filter {
                    q.isEmpty() || "${it.term} ${it.classification} ${it.officialGiaEquivalent} ${it.description}".contains(q, true)
                }
                items(filtered, key = { it.id }) { term ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(term.term, style = MaterialTheme.typography.titleMedium)
                                    Text(term.classification, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                ContextualSourceInfoIcon(
                                    references = listOf(FancyDiamondStore.toSourceReference(dataset, term.sourceId, term.locator)),
                                )
                            }
                            Text("Official GIA equivalent: ${term.officialGiaEquivalent}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(term.description, style = MaterialTheme.typography.bodySmall)
                            Text("Trade distinction: ${term.tradeCaution}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// TAB 4: PUBLISHED RESEARCH STATISTICS & HISTORIC NOTABLE COLORED DIAMONDS
// ---------------------------------------------------------------------------

@Composable
private fun StudiesAndIconsTab(
    dataset: DiamondLabDataset,
    favoriteIds: Set<String>,
    initialFilter: String,
    onToggleFavorite: (String) -> Unit,
    onCompareNotable: (NotableDiamondProfile) -> Unit,
    onOpenCutLibrary: (String) -> Unit,
) {
    var showNotables by rememberSaveable { mutableStateOf(false) }
    var selectedStudyId by rememberSaveable { mutableStateOf(dataset.studies.firstOrNull()?.id ?: "") }
    var selectedSeriesName by rememberSaveable { mutableStateOf("") }
    var notableSearch by rememberSaveable { mutableStateOf(initialFilter) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }

    val activeStudy = dataset.studies.firstOrNull { it.id == selectedStudyId } ?: dataset.studies.firstOrNull()
    val seriesNames = remember(activeStudy) { activeStudy?.series?.map { it.seriesName }?.distinct().orEmpty() }
    LaunchedEffect(activeStudy?.id) {
        selectedSeriesName = seriesNames.firstOrNull().orEmpty()
    }
    val activePoints = remember(activeStudy, selectedSeriesName) {
        activeStudy?.series?.filter { it.seriesName == selectedSeriesName }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ResponsiveChipFlow(horizontalSpacing = 8.dp) {
                FilterChip(
                    selected = !showNotables,
                    onClick = { showNotables = false },
                    label = { NoWrapLabel("Published Research (${dataset.studies.size})") },
                )
                FilterChip(
                    selected = showNotables,
                    onClick = { showNotables = true },
                    label = { NoWrapLabel("Historic & Notable (${dataset.notableDiamonds.size})") },
                )
            }
        }

        if (!dataset.isPrivateDatabase) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Extended Research Monographs", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Extended G&G monograph statistical distributions and additional historic colored diamond profiles are not included in this build. All core 27-hue nomenclature, description builder, interpreter, and comparison tools remain fully available offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else if (!showNotables && activeStudy != null) {
            // Study selector chips
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dataset.studies.forEach { st ->
                        FilterChip(
                            selected = st.id == activeStudy.id,
                            onClick = { selectedStudyId = st.id },
                            label = { Text("${st.hueFocus} (${st.year}, n=${st.sampleSize})") },
                        )
                    }
                }
            }

            // Study summary card
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(activeStudy.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${activeStudy.year} · Sample size n = ${activeStudy.sampleSize}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            ContextualSourceInfoIcon(
                                references = listOf(FancyDiamondStore.toSourceReference(dataset, activeStudy.sourceId, activeStudy.locator)),
                            )
                        }
                        Text(activeStudy.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Series selector chips
            if (seriesNames.size > 1) {
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        seriesNames.forEach { name ->
                            FilterChip(
                                selected = name == selectedSeriesName,
                                onClick = { selectedSeriesName = name },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }

            // Interactive Bar Distribution Chart Card
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedSeriesName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val maxPct = activePoints.maxOfOrNull { it.percentValue }?.coerceAtLeast(1.0) ?: 100.0
                        activePoints.forEach { pt ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                AdaptiveLabelValueRow(
                                    label = pt.label,
                                    value = buildString {
                                        pt.countValue?.let { append("$it (${decimal(pt.percentValue, 1)}%)") }
                                            ?: append("${decimal(pt.percentValue, 1)}%")
                                    },
                                    labelStyle = MaterialTheme.typography.bodySmall,
                                    labelFontWeight = FontWeight.Medium,
                                    valueStyle = MaterialTheme.typography.bodySmall,
                                    valueColor = MaterialTheme.colorScheme.primary,
                                )
                                // Stacked or single bar
                                val fraction = (pt.percentValue / maxPct).toFloat().coerceIn(0.02f, 1f)
                                if (pt.subValueA != null && pt.subValueB != null && pt.countValue != null && pt.countValue > 0) {
                                    val shareA = (pt.subValueA.toFloat() / pt.countValue.toFloat()).coerceIn(0f, 1f)
                                    Row(
                                        Modifier.fillMaxWidth().height(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    ) {
                                        Box(
                                            Modifier.fillMaxHeight()
                                                .fillMaxWidth(fraction * shareA)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Box(
                                            Modifier.fillMaxHeight()
                                                .fillMaxWidth((fraction * (1f - shareA)).coerceAtLeast(0.01f))
                                                .background(MaterialTheme.colorScheme.tertiary)
                                        )
                                    }
                                    Text(
                                        "${pt.subLabelA}: ${pt.subValueA} · ${pt.subLabelB}: ${pt.subValueB}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Box(
                                        Modifier.fillMaxWidth().height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    ) {
                                        Box(
                                            Modifier.fillMaxHeight()
                                                .fillMaxWidth(fraction)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    if (pt.subValueA != null && pt.subValueB != null) {
                                        Text(
                                            "${pt.subLabelA}: ${pt.subValueA}% · ${pt.subLabelB}: ${pt.subValueB}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                pt.notes?.takeIf(String::isNotBlank)?.let { n ->
                                    Text(n, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // HISTORIC & NOTABLE COLORED DIAMONDS
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = notableSearch,
                        onValueChange = { notableSearch = it },
                        label = { Text("Search Hope, Dresden, Pink, Type IIb...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Saved") },
                    )
                }
            }
            val q = notableSearch.trim()
            val filtered = dataset.notableDiamonds.filter { nd ->
                (!favoritesOnly || nd.id in favoriteIds) &&
                    (q.isEmpty() || "${nd.name} ${nd.giaColorGrade} ${nd.diamondType} ${nd.cutShape} ${nd.originProvenance} ${nd.scientificHighlights}".contains(q, true))
            }
            items(filtered, key = { it.id }) { nd ->
                val isFav = nd.id in favoriteIds
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                    .background(parseSwatchColor(nd.swatchHex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            )
                            Column(Modifier.weight(1f)) {
                                Text(nd.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${decimal(nd.weightCt, 2)} ct · ${nd.giaColorGrade}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(nd.id) }) {
                                Icon(
                                    if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isFav) "Remove from favorites" else "Save favorite",
                                )
                            }
                            ContextualSourceInfoIcon(
                                references = listOf(FancyDiamondStore.toSourceReference(dataset, nd.sourceId, nd.locator)),
                            )
                        }
                        Text(
                            "${nd.diamondType} · ${nd.cutShape} · Clarity: ${nd.clarityGrade} · ${nd.notableYear}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("Provenance: ${nd.originProvenance}", style = MaterialTheme.typography.bodySmall)
                        Text(nd.scientificHighlights, style = MaterialTheme.typography.bodySmall)
                        ResponsiveActionRow {
                            TextButton(onClick = { onCompareNotable(nd) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                ScienceIcon(ScienceGlyph.Comparison, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                NoWrapLabel("Load in Compare")
                            }
                            TextButton(onClick = { onOpenCutLibrary(nd.cutShape.substringBefore(" ")) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                NoWrapLabel("View cut style")
                            }
                        }
                    }
                }
            }
        }
    }
}
