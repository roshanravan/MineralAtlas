package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PlotToolMode(val label: String) {
    PlaceSymbol("Place"),
    SelectEdit("Select/Move"),
    Freehand("Freehand"),
    Line("Line"),
    Curve("Curve"),
    PanZoom("Pan/Zoom"),
}

private enum class PlotterSubPanel(val label: String) {
    SymbolsLegend("Symbols & Legend"),
    Metadata("Exam Metadata"),
    SavedExport("Saved & Export"),
}

/**
 * Unified Gemstone & Diamond Inclusion Plotter (MineralAtlas v0.8.5).
 *
 * Single shared interactive plotter supporting Diamond, Colored Gemstone, and Custom modes,
 * reusing the existing Diamond Shapes & Cuts vector manifest (`CutVectorStore`), with verified
 * Crown/Pavilion pairs, built-in public outlines, custom image import, tap-to-place/move/resize/
 * rotate/delete symbols, freehand/line/curve annotations, full Undo/Redo, zoom/pan/fit, optional
 * orientation grid, side-by-side plot comparison, and PNG/SVG/PDF export + Android Share.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InclusionPlotterScreen(
    initialQuery: String = "",
    defaultMode: PlotterMode? = null,
    embedded: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Load shared cut library manifest & compute verified plotting compatibility audit asynchronously
    val cutReferences by produceState<List<CutReference>>(emptyList(), context) {
        value = withContext(Dispatchers.IO) { loadCutManifest(context) }
    }
    val cutAudit = remember(cutReferences) {
        InclusionPlotterEngine.auditCutLibraryForPlotting(cutReferences)
    }

    // MA-001 (Build 47): General Inclusion Plotter ALWAYS opens in Diamond mode by default
    // (Round Brilliant · 57% Table · None/Pointed Culet · Crown & Pavilion side by side).
    // Embedded callers (such as Colored Stone Clarity Tab 3) may pass defaultMode = ColoredGemstone.
    val initialMode = defaultMode ?: PlotterMode.Diamond
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var activeView by rememberSaveable { mutableStateOf(PlotViewSide.Crown) }
    var dualViewMode by rememberSaveable { mutableStateOf(true) }
    var toolMode by rememberSaveable { mutableStateOf(PlotToolMode.PlaceSymbol) }
    var activeSubPanel by rememberSaveable { mutableStateOf(PlotterSubPanel.SymbolsLegend) }

    var currentPlotId by rememberSaveable { mutableStateOf("plot_${System.currentTimeMillis()}") }
    // Keep hasUserPickedTemplate paired with in-memory template so config changes (rotation / font scale)
    // still upgrade the initial Built-In placeholder once the verified Private archive cut manifest loads.
    var hasUserPickedTemplate by remember { mutableStateOf(false) }
    var template by remember {
        mutableStateOf(
            InclusionPlotterStore.loadPersonalDefault(context, initialMode)
                ?: InclusionPlotterEngine.factoryDefaultTemplate(initialMode, emptyList())
        )
    }
    var pendingTemplateChange by remember { mutableStateOf<Pair<PlotterMode?, PlotTemplateSelection>?>(null) }
    var metadata by remember {
        mutableStateOf(
            PlotExaminationMetadata(
                examinationDate = runCatching { LocalDate.now().toString() }.getOrDefault(""),
                speciesVariety = if (initialMode == PlotterMode.Diamond) "Diamond" else "",
            )
        )
    }
    var history by remember { mutableStateOf(PlotUndoRedoHistory()) }
    var selectedSymbolId by remember { mutableStateOf<String?>(null) }

    fun resolveDefaultForMode(targetMode: PlotterMode): PlotTemplateSelection =
        InclusionPlotterStore.loadPersonalDefault(context, targetMode)
            ?: InclusionPlotterEngine.factoryDefaultTemplate(targetMode, cutReferences)

    fun hasActiveAnnotations(): Boolean =
        history.current.symbols.isNotEmpty() || history.current.strokes.isNotEmpty()

    fun applyTemplateChange(
        targetMode: PlotterMode?,
        nextTemplate: PlotTemplateSelection,
        resetAnnotations: Boolean,
        markUserPicked: Boolean = true,
    ) {
        if (targetMode != null) {
            mode = targetMode
            if (targetMode == PlotterMode.Diamond && metadata.speciesVariety.isBlank()) {
                metadata = metadata.copy(speciesVariety = "Diamond")
            }
        }
        template = nextTemplate
        hasUserPickedTemplate = markUserPicked
        dualViewMode = !nextTemplate.isCombinedSingleArtwork &&
            (nextTemplate.isVerifiedPair || nextTemplate.source == PlotTemplateSource.BuiltIn)
        if (resetAnnotations) {
            currentPlotId = "plot_${System.currentTimeMillis()}"
            history = PlotUndoRedoHistory()
            selectedSymbolId = null
        }
    }

    fun requestTemplateChange(
        targetMode: PlotterMode?,
        nextTemplate: PlotTemplateSelection,
        markUserPicked: Boolean = true,
    ) {
        if (hasActiveAnnotations() && nextTemplate != template) {
            pendingTemplateChange = targetMode to nextTemplate
        } else {
            applyTemplateChange(targetMode, nextTemplate, resetAnnotations = false, markUserPicked = markUserPicked)
        }
    }

    // Once Private cutReferences finish loading on a fresh unmodified plot, upgrade factory default to verified archive pair
    LaunchedEffect(cutReferences, mode) {
        if (cutReferences.isNotEmpty() && !hasUserPickedTemplate && !hasActiveAnnotations() && initialQuery.isBlank()) {
            val resolved = resolveDefaultForMode(mode)
            if (resolved != template) {
                template = resolved
                dualViewMode = !resolved.isCombinedSingleArtwork &&
                    (resolved.isVerifiedPair || resolved.source == PlotTemplateSource.BuiltIn)
            }
        }
    }

    // Active placement / drawing defaults
    var activeSymbolDefId by rememberSaveable { mutableStateOf("sym_feather") }
    var defaultScale by rememberSaveable { mutableFloatStateOf(1.0f) }
    var defaultRotation by rememberSaveable { mutableFloatStateOf(0f) }
    var drawColorRole by rememberSaveable { mutableStateOf(PlotSymbolColorRole.Red) }
    var drawStrokeWidth by rememberSaveable { mutableFloatStateOf(0.007f) }
    var showGrid by rememberSaveable { mutableStateOf(true) }

    // Canvas viewport transform
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    // Saved plots, template favorites/recents & dialogs
    var savedPlots by remember { mutableStateOf(InclusionPlotterStore.loadSavedPlots(context)) }
    var favTemplates by remember { mutableStateOf(InclusionPlotterStore.loadFavoriteTemplates(context)) }
    var recentTemplates by remember { mutableStateOf(InclusionPlotterStore.loadRecentTemplates(context)) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var compareTargetPlot by remember { mutableStateOf<UnifiedInclusionPlot?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var lastExportedFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    // Parse initialQuery handoffs:
    //  - "mode:diamond" / "mode:colored" / "mode:custom"
    //  - "cut:<cutId>" (from Diamond Shapes & Cuts "Use as Plotting Template"!)
    LaunchedEffect(initialQuery, cutReferences) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("cut:", ignoreCase = true) -> {
                val targetId = q.substringAfter("cut:").trim()
                val match = cutReferences.firstOrNull { it.id == targetId }
                if (match != null && InclusionPlotterEngine.evaluateCutCompatibility(match).compatible) {
                    mode = PlotterMode.Diamond
                    template = InclusionPlotterEngine.templateSelectionFromCut(match, cutAudit)
                    val view = match.illustrations.firstOrNull()?.view
                    if (view == CutView.Pavilion && !template.isVerifiedPair) {
                        activeView = PlotViewSide.Pavilion
                    } else {
                        activeView = PlotViewSide.Crown
                    }
                    metadata = metadata.copy(
                        speciesVariety = metadata.speciesVariety.ifBlank { "Diamond" },
                        shapeCutStyle = match.cuttingStyle ?: match.displayName,
                    )
                    recentTemplates = InclusionPlotterStore.recordRecentTemplate(context, "cut:${match.id}")
                    statusMessage = "Loaded template: ${template.displayLabel}"
                }
            }
            q.startsWith("mode:diamond", ignoreCase = true) || q.equals("diamond", ignoreCase = true) -> {
                mode = PlotterMode.Diamond
                if (!hasUserPickedTemplate && !hasActiveAnnotations()) {
                    template = resolveDefaultForMode(PlotterMode.Diamond)
                    dualViewMode = !template.isCombinedSingleArtwork
                }
                if (metadata.speciesVariety.isBlank()) {
                    metadata = metadata.copy(speciesVariety = "Diamond")
                }
            }
            q.startsWith("mode:custom", ignoreCase = true) -> {
                mode = PlotterMode.Custom
            }
            q.startsWith("mode:colored", ignoreCase = true) -> {
                mode = PlotterMode.ColoredGemstone
                if (!hasUserPickedTemplate && !hasActiveAnnotations()) {
                    template = resolveDefaultForMode(PlotterMode.ColoredGemstone)
                    dualViewMode = !template.isCombinedSingleArtwork
                }
            }
        }
    }

    // Load vector diagrams for Crown & Pavilion when using a Cut Library vector template
    val crownVector by produceState<CutVectorDrawing?>(null, template.crownCutId) {
        val id = template.crownCutId
        value = if (id != null) withContext(Dispatchers.IO) { CutVectorStore.load(context, id) } else null
    }
    val pavilionVector by produceState<CutVectorDrawing?>(null, template.pavilionCutId) {
        val id = template.pavilionCutId
        value = if (id != null) withContext(Dispatchers.IO) { CutVectorStore.load(context, id) } else null
    }
    val customBitmap by produceState<Bitmap?>(null, template.customImageFilename) {
        val fname = template.customImageFilename
        value = if (fname != null) withContext(Dispatchers.IO) { InclusionPlotterStore.loadCustomDiagramBitmap(context, fname) } else null
    }

    val importDiagramLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedName = withContext(Dispatchers.IO) {
                    InclusionPlotterStore.importCustomDiagramImage(context, uri)
                }
                if (savedName != null) {
                    mode = PlotterMode.Custom
                    template = PlotTemplateSelection(
                        source = PlotTemplateSource.UserCustomImage,
                        builtInId = template.builtInId,
                        displayLabel = "Custom Imported Diagram",
                        customImageFilename = savedName,
                    )
                    showTemplatePicker = false
                    statusMessage = "Imported custom local diagram (offline only)."
                } else {
                    statusMessage = "Could not read selected image file."
                }
            }
        }
    }

    fun buildCurrentPlot(): UnifiedInclusionPlot = UnifiedInclusionPlot(
        id = currentPlotId,
        mode = mode,
        template = template,
        metadata = metadata.copy(
            stoneTitle = metadata.stoneTitle.ifBlank {
                metadata.stoneRefNumber.ifBlank { "${metadata.speciesVariety.ifBlank { mode.label }} Plot" }
            }
        ),
        symbols = history.current.symbols,
        strokes = history.current.strokes,
    )

    val modeSymbols = remember(mode) { InclusionPlotterEngine.symbolsForMode(mode) }
    LaunchedEffect(modeSymbols) {
        if (modeSymbols.none { it.id == activeSymbolDefId }) {
            activeSymbolDefId = modeSymbols.firstOrNull()?.id ?: "sym_crystal"
        }
    }

    val activeSnapshot = history.current
    val selectedSymbol = activeSnapshot.symbols.firstOrNull { it.id == selectedSymbolId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Header & Mode Switcher (Diamond / Colored Gemstone / Custom)
        item {
            PlotterHeaderCard(
                mode = mode,
                template = template,
                cutAudit = cutAudit,
                onModeChange = { next ->
                    if (next == mode) return@PlotterHeaderCard
                    val nextDefault = resolveDefaultForMode(next)
                    if (next == PlotterMode.Custom) {
                        mode = next
                    } else {
                        requestTemplateChange(next, nextDefault, markUserPicked = false)
                    }
                },
                onOpenTemplatePicker = { showTemplatePicker = true },
                onSetPersonalDefault = {
                    InclusionPlotterStore.savePersonalDefault(context, mode, template)
                    statusMessage = "Saved '${template.displayLabel}' as your personal ${mode.label} default."
                },
                onResetFactoryDefaults = {
                    InclusionPlotterStore.clearPersonalDefaults(context)
                    val factory = InclusionPlotterEngine.factoryDefaultTemplate(mode, cutReferences)
                    requestTemplateChange(mode, factory, markUserPicked = false)
                    statusMessage = "Restored factory defaults (Diamond: Round Brilliant 57% None Culet; Colored Gem: Cushion Brilliant)."
                },
            )
        }

        // 2. Crown / Pavilion / Dual Side-by-Side + Canvas Tool Bar + Undo/Redo/Zoom/Fit
        item {
            val supportsDualView = !template.isCombinedSingleArtwork &&
                (template.isVerifiedPair || template.source == PlotTemplateSource.BuiltIn)
            PlotterToolbarCard(
                activeView = activeView,
                dualViewMode = dualViewMode && supportsDualView,
                supportsDualView = supportsDualView,
                isCombinedSingleArtwork = template.isCombinedSingleArtwork,
                crownCount = activeSnapshot.symbols.count { it.view == PlotViewSide.Crown } +
                    activeSnapshot.strokes.count { it.view == PlotViewSide.Crown },
                pavilionCount = activeSnapshot.symbols.count { it.view == PlotViewSide.Pavilion } +
                    activeSnapshot.strokes.count { it.view == PlotViewSide.Pavilion },
                toolMode = toolMode,
                showGrid = showGrid,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                zoom = zoom,
                onViewChange = {
                    dualViewMode = false
                    activeView = it
                    selectedSymbolId = null
                },
                onEnableDualView = {
                    dualViewMode = true
                    selectedSymbolId = null
                },
                onToolModeChange = { toolMode = it },
                onToggleGrid = { showGrid = !showGrid },
                onUndo = {
                    history = history.undo()
                    selectedSymbolId = null
                },
                onRedo = {
                    history = history.redo()
                    selectedSymbolId = null
                },
                onZoomIn = { zoom = (zoom * 1.25f).coerceAtMost(4.5f) },
                onZoomOut = {
                    zoom = (zoom / 1.25f).coerceAtLeast(0.8f)
                    if (zoom <= 1.02f) pan = Offset.Zero
                },
                onFit = { zoom = 1f; pan = Offset.Zero },
                onClearView = {
                    history = history.commit(
                        activeSnapshot.copy(
                            symbols = activeSnapshot.symbols.filterNot { it.view == activeView },
                            strokes = activeSnapshot.strokes.filterNot { it.view == activeView },
                        )
                    )
                    selectedSymbolId = null
                    statusMessage = "Cleared ${activeView.label} view."
                },
                onNewBlank = {
                    currentPlotId = "plot_${System.currentTimeMillis()}"
                    history = PlotUndoRedoHistory()
                    selectedSymbolId = null
                    zoom = 1f
                    pan = Offset.Zero
                    statusMessage = "Started new blank inclusion plot."
                },
            )
        }

        // 3. Interactive Plotting Canvas (Dual Crown+Pavilion Side-by-Side OR Single View)
        item {
            val supportsDualView = !template.isCombinedSingleArtwork &&
                (template.isVerifiedPair || template.source == PlotTemplateSource.BuiltIn)
            if (dualViewMode && supportsDualView) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(PlotViewSide.Crown to crownVector, PlotViewSide.Pavilion to pavilionVector).forEach { (side, vec) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "${side.label} (${activeSnapshot.symbols.count { it.view == side } + activeSnapshot.strokes.count { it.view == side }})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeView == side) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            PlotterInteractiveCanvas(
                                activeView = side,
                                template = template,
                                activeVector = vec,
                                customBitmap = customBitmap,
                                symbols = activeSnapshot.symbols.filter { it.view == side },
                                strokes = activeSnapshot.strokes.filter { it.view == side },
                                selectedSymbolId = selectedSymbolId,
                                toolMode = toolMode,
                                drawColorRole = drawColorRole,
                                drawStrokeWidth = drawStrokeWidth,
                                showGrid = showGrid,
                                zoom = zoom,
                                pan = pan,
                                isDark = isDark,
                                onTransform = { newZoom, newPan ->
                                    zoom = newZoom
                                    pan = newPan
                                },
                                onPlaceSymbol = { nx, ny ->
                                    activeView = side
                                    val newSym = UnifiedPlottedSymbol(
                                        id = "s_${System.currentTimeMillis()}_${activeSnapshot.symbols.size}",
                                        symbolId = activeSymbolDefId,
                                        view = side,
                                        normX = nx.coerceIn(0.03f, 0.97f),
                                        normY = ny.coerceIn(0.03f, 0.97f),
                                        scale = defaultScale,
                                        rotationDeg = defaultRotation,
                                    )
                                    history = history.commit(activeSnapshot.copy(symbols = activeSnapshot.symbols + newSym))
                                    selectedSymbolId = newSym.id
                                    statusMessage = null
                                },
                                onSelectSymbol = { id ->
                                    activeView = side
                                    selectedSymbolId = id
                                },
                                onMoveSelectedSymbol = { symId, nx, ny ->
                                    val updated = activeSnapshot.symbols.map { s ->
                                        if (s.id == symId) s.copy(normX = nx.coerceIn(0.03f, 0.97f), normY = ny.coerceIn(0.03f, 0.97f))
                                        else s
                                    }
                                    history = history.commit(activeSnapshot.copy(symbols = updated))
                                },
                                onAddStroke = { kind, pts ->
                                    if (pts.size >= 2) {
                                        activeView = side
                                        val st = UnifiedPlotStroke(
                                            id = "st_${System.currentTimeMillis()}_${activeSnapshot.strokes.size}",
                                            view = side,
                                            kind = kind,
                                            colorRole = drawColorRole,
                                            strokeWidthNorm = drawStrokeWidth,
                                            points = pts,
                                        )
                                        history = history.commit(activeSnapshot.copy(strokes = activeSnapshot.strokes + st))
                                        statusMessage = null
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                val activeVector = if (activeView == PlotViewSide.Crown) crownVector else pavilionVector
                PlotterInteractiveCanvas(
                    activeView = activeView,
                    template = template,
                    activeVector = activeVector,
                    customBitmap = customBitmap,
                    symbols = activeSnapshot.symbols.filter { it.view == activeView },
                    strokes = activeSnapshot.strokes.filter { it.view == activeView },
                    selectedSymbolId = selectedSymbolId,
                    toolMode = toolMode,
                    drawColorRole = drawColorRole,
                    drawStrokeWidth = drawStrokeWidth,
                    showGrid = showGrid,
                    zoom = zoom,
                    pan = pan,
                    isDark = isDark,
                    onTransform = { newZoom, newPan ->
                        zoom = newZoom
                        pan = newPan
                    },
                    onPlaceSymbol = { nx, ny ->
                        val newSym = UnifiedPlottedSymbol(
                            id = "s_${System.currentTimeMillis()}_${activeSnapshot.symbols.size}",
                            symbolId = activeSymbolDefId,
                            view = activeView,
                            normX = nx.coerceIn(0.03f, 0.97f),
                            normY = ny.coerceIn(0.03f, 0.97f),
                            scale = defaultScale,
                            rotationDeg = defaultRotation,
                        )
                        history = history.commit(activeSnapshot.copy(symbols = activeSnapshot.symbols + newSym))
                        selectedSymbolId = newSym.id
                        statusMessage = null
                    },
                    onSelectSymbol = { id -> selectedSymbolId = id },
                    onMoveSelectedSymbol = { symId, nx, ny ->
                        val updated = activeSnapshot.symbols.map { s ->
                            if (s.id == symId) s.copy(normX = nx.coerceIn(0.03f, 0.97f), normY = ny.coerceIn(0.03f, 0.97f))
                            else s
                        }
                        history = history.commit(activeSnapshot.copy(symbols = updated))
                    },
                    onAddStroke = { kind, pts ->
                        if (pts.size >= 2) {
                            val st = UnifiedPlotStroke(
                                id = "st_${System.currentTimeMillis()}_${activeSnapshot.strokes.size}",
                                view = activeView,
                                kind = kind,
                                colorRole = drawColorRole,
                                strokeWidthNorm = drawStrokeWidth,
                                points = pts,
                            )
                            history = history.commit(activeSnapshot.copy(strokes = activeSnapshot.strokes + st))
                            statusMessage = null
                        }
                    },
                )
            }
        }

        // 4. Selected Symbol Live Inspector (Resize, Rotate, Note, Delete)
        if (selectedSymbol != null) {
            item {
                SelectedSymbolInspectorCard(
                    symbol = selectedSymbol,
                    onUpdate = { updatedSym ->
                        history = history.commit(
                            activeSnapshot.copy(
                                symbols = activeSnapshot.symbols.map { if (it.id == updatedSym.id) updatedSym else it }
                            )
                        )
                    },
                    onDelete = {
                        history = history.commit(
                            activeSnapshot.copy(symbols = activeSnapshot.symbols.filterNot { it.id == selectedSymbol.id })
                        )
                        selectedSymbolId = null
                    },
                    onDeselect = { selectedSymbolId = null },
                )
            }
        }

        // Drawing ink controls when Freehand / Line / Curve is active
        if (toolMode in setOf(PlotToolMode.Freehand, PlotToolMode.Line, PlotToolMode.Curve)) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${toolMode.label} Drawing Settings", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(PlotSymbolColorRole.Red, PlotSymbolColorRole.Green, PlotSymbolColorRole.Blue).forEach { role ->
                                FilterChip(
                                    selected = drawColorRole == role,
                                    onClick = { drawColorRole = role },
                                    label = { Text(role.label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        Text("Stroke Width: ${(drawStrokeWidth * 1000).roundToInt()}‰", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = drawStrokeWidth,
                            onValueChange = { drawStrokeWidth = it },
                            valueRange = 0.003f..0.018f,
                        )
                    }
                }
            }
        }

        if (statusMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(statusMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (lastExportedFile != null) {
                            TextButton(onClick = {
                                val (file, mime) = lastExportedFile!!
                                InclusionPlotterExporter.shareExportedFile(context, file, mime, buildCurrentPlot().metadata.stoneTitle)
                            }) { Text("Share") }
                        }
                    }
                }
            }
        }

        // 5. Sub-Panel Switcher (Symbols & Legend / Exam Metadata / Saved & Export)
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                PlotterSubPanel.entries.forEachIndexed { idx, panel ->
                    SegmentedButton(
                        selected = activeSubPanel == panel,
                        onClick = { activeSubPanel = panel },
                        shape = SegmentedButtonDefaults.itemShape(idx, PlotterSubPanel.entries.size),
                        label = { Text(panel.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }

        when (activeSubPanel) {
            PlotterSubPanel.SymbolsLegend -> {
                item {
                    PlotterSymbolsAndLegendPanel(
                        modeSymbols = modeSymbols,
                        activeSymbolDefId = activeSymbolDefId,
                        defaultScale = defaultScale,
                        defaultRotation = defaultRotation,
                        plottedSymbols = activeSnapshot.symbols,
                        onSelectSymbolDef = { id ->
                            activeSymbolDefId = id
                            if (toolMode != PlotToolMode.PlaceSymbol) toolMode = PlotToolMode.PlaceSymbol
                        },
                        onScaleChange = { defaultScale = it },
                        onRotationChange = { defaultRotation = it },
                    )
                }
            }

            PlotterSubPanel.Metadata -> {
                item {
                    PlotterMetadataPanel(
                        mode = mode,
                        metadata = metadata,
                        onChange = { metadata = it },
                    )
                }
            }

            PlotterSubPanel.SavedExport -> {
                item {
                    PlotterExportAndSaveCard(
                        onSave = {
                            val plot = buildCurrentPlot()
                            savedPlots = InclusionPlotterStore.savePlot(context, plot)
                            lastExportedFile = null
                            statusMessage = "Saved '${plot.metadata.stoneTitle}' (${plot.symbols.size} symbols, ${plot.strokes.size} strokes)."
                        },
                        onCopySummary = {
                            val summary = InclusionPlotterEngine.formatTextSummary(buildCurrentPlot())
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("Inclusion Plot Summary", summary))
                            statusMessage = "Copied examination summary to clipboard."
                        },
                        onExportPng = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportPng(context, plot, crownVector, pavilionVector, customBitmap)
                                }
                                lastExportedFile = file to "image/png"
                                statusMessage = "Exported PNG (${file.name}). Tap Share to send."
                            }
                        },
                        onExportSvg = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportSvg(context, plot, crownVector, pavilionVector)
                                }
                                lastExportedFile = file to "image/svg+xml"
                                statusMessage = "Exported SVG (${file.name}). Tap Share to send."
                            }
                        },
                        onExportPdf = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportPdf(context, plot, crownVector, pavilionVector, customBitmap)
                                }
                                lastExportedFile = file to "application/pdf"
                                statusMessage = "Exported Printable PDF (${file.name}). Tap Share to send."
                            }
                        },
                        onSharePdf = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportPdf(context, plot, crownVector, pavilionVector, customBitmap)
                                }
                                lastExportedFile = file to "application/pdf"
                                InclusionPlotterExporter.shareExportedFile(context, file, "application/pdf", plot.metadata.stoneTitle)
                            }
                        },
                    )
                }

                item {
                    Text("Saved Plots (${savedPlots.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                if (savedPlots.isEmpty()) {
                    item {
                        Text(
                            "No saved plots yet. Save your current working plot above to access it offline anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(savedPlots, key = { it.id }) { p ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    p.metadata.stoneTitle.ifBlank { p.metadata.stoneRefNumber.ifBlank { "Untitled Plot" } },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${p.mode.label} · ${p.metadata.speciesVariety.ifBlank { "Unspecified" }} · ${p.template.displayLabel} · ${p.symbols.size} sym · ${p.strokes.size} draw",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        currentPlotId = p.id
                                        mode = p.mode
                                        template = p.template
                                        metadata = p.metadata
                                        history = PlotUndoRedoHistory(current = PlotLayerSnapshot(p.symbols, p.strokes))
                                        selectedSymbolId = null
                                        statusMessage = "Opened '${p.metadata.stoneTitle}'."
                                    }) { Text("Open / Edit") }
                                    TextButton(onClick = {
                                        val (copy, list) = InclusionPlotterStore.duplicatePlot(context, p)
                                        savedPlots = list
                                        statusMessage = "Duplicated as '${copy.metadata.stoneTitle}'."
                                    }) { Text("Duplicate") }
                                    TextButton(onClick = { compareTargetPlot = p }) { Text("Compare") }
                                    TextButton(onClick = {
                                        savedPlots = InclusionPlotterStore.deletePlot(context, p.id)
                                        statusMessage = "Deleted saved plot."
                                    }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Disclaimer Footer
        item {
            Text(
                InclusionPlotterEngine.DISCLAIMER_TEXT,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
    }

    if (showTemplatePicker) {
        PlotterTemplatePickerDialog(
            cutReferences = cutReferences,
            audit = cutAudit,
            currentSelection = template,
            favoriteKeys = favTemplates,
            recentKeys = recentTemplates,
            onToggleFavorite = { key -> favTemplates = InclusionPlotterStore.toggleFavoriteTemplate(context, key) },
            onSelectBuiltIn = { bi ->
                val next = PlotTemplateSelection(
                    source = PlotTemplateSource.BuiltIn,
                    builtInId = bi.id,
                    displayLabel = bi.label,
                )
                recentTemplates = InclusionPlotterStore.recordRecentTemplate(context, "builtin:${bi.id}")
                showTemplatePicker = false
                requestTemplateChange(null, next)
                statusMessage = "Template: ${bi.label}"
            },
            onSelectCut = { cut ->
                val next = InclusionPlotterEngine.templateSelectionFromCut(cut, cutAudit)
                recentTemplates = InclusionPlotterStore.recordRecentTemplate(context, "cut:${cut.id}")
                showTemplatePicker = false
                requestTemplateChange(null, next)
                statusMessage = "Template: ${next.displayLabel}"
            },
            onSelectPair = { pair ->
                val next = PlotTemplateSelection(
                    source = PlotTemplateSource.CutLibraryVector,
                    builtInId = InclusionPlotterEngine.builtInFallbackForOutline(pair.family),
                    crownCutId = pair.crownCutId,
                    pavilionCutId = pair.pavilionCutId,
                    displayLabel = "${pair.displayTitle} (Paired Crown & Pavilion)",
                    isVerifiedPair = true,
                    isCombinedSingleArtwork = false,
                )
                recentTemplates = InclusionPlotterStore.recordRecentTemplate(context, "pair:${pair.pairId}")
                showTemplatePicker = false
                requestTemplateChange(null, next)
                statusMessage = "Paired Template: ${pair.displayTitle}"
            },
            onImportCustomDiagram = {
                importDiagramLauncher.launch(arrayOf("image/*"))
            },
            onSelectSavedCustomFile = { fname ->
                val next = PlotTemplateSelection(
                    source = PlotTemplateSource.UserCustomImage,
                    builtInId = template.builtInId,
                    displayLabel = "Custom Diagram ($fname)",
                    customImageFilename = fname,
                )
                showTemplatePicker = false
                requestTemplateChange(PlotterMode.Custom, next)
                statusMessage = "Loaded custom diagram: $fname"
            },
            onDismiss = { showTemplatePicker = false },
        )
    }

    // MA-001 Confirmation Dialog: Preserve existing annotations when switching mode/template
    pendingTemplateChange?.let { (nextMode, nextTpl) ->
        AlertDialog(
            onDismissRequest = { pendingTemplateChange = null },
            title = { Text("Change Template With Active Annotations?") },
            text = {
                Text(
                    "Your current plot has ${activeSnapshot.symbols.size} symbol(s) and ${activeSnapshot.strokes.size} drawing(s). " +
                        "Switch to '${nextTpl.displayLabel}' while keeping your existing annotations, or start a fresh blank plot?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    applyTemplateChange(nextMode, nextTpl, resetAnnotations = false)
                    pendingTemplateChange = null
                }) { Text("Keep Annotations") }
            },
            dismissButton = {
                ResponsiveActionRow(horizontalSpacing = 6.dp) {
                    OutlinedButton(onClick = {
                        applyTemplateChange(nextMode, nextTpl, resetAnnotations = true)
                        pendingTemplateChange = null
                    }) { NoWrapLabel("Start Fresh") }
                    TextButton(onClick = { pendingTemplateChange = null }) { NoWrapLabel("Cancel") }
                }
            },
        )
    }

    if (compareTargetPlot != null) {
        PlotComparisonDialog(
            left = buildCurrentPlot(),
            right = compareTargetPlot!!,
            onDismiss = { compareTargetPlot = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotterHeaderCard(
    mode: PlotterMode,
    template: PlotTemplateSelection,
    cutAudit: CutLibraryPlottingAudit,
    onModeChange: (PlotterMode) -> Unit,
    onOpenTemplatePicker: () -> Unit,
    onSetPersonalDefault: () -> Unit,
    onResetFactoryDefaults: () -> Unit,
) {
    var showTemplateOptions by rememberSaveable { mutableStateOf(false) }
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Compact responsive mode switcher — FlowRow prevents "Custom" from ever wrapping vertically!
            ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                PlotterMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { onModeChange(m) },
                        label = { NoWrapLabel(m.label) },
                    )
                }
            }
            // Complete multiline selected template display + compact Browse / Options row
            Text(
                template.displayLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                FilledTonalButton(
                    onClick = onOpenTemplatePicker,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    NoWrapLabel(if (cutAudit.compatibleCount > 0) "Browse Templates (${cutAudit.compatibleCount})" else "Browse Templates")
                }
                OutlinedButton(
                    onClick = { showTemplateOptions = !showTemplateOptions },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    NoWrapLabel(if (showTemplateOptions) "Hide Options" else "Defaults & Info")
                }
            }
            if (showTemplateOptions) {
                HorizontalDivider()
                Text(
                    "Red internal · Green external · Red+Green surface-reaching",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    when {
                        template.isCombinedSingleArtwork -> "Combined Single Artwork (Crown & Pavilion in one diagram)"
                        template.isVerifiedPair -> "Paired Crown & Pavilion (2 Matched Vector Files · Independent Coordinates)"
                        template.source == PlotTemplateSource.BuiltIn -> "Built-In Public Template (Crown & Pavilion)"
                        template.source == PlotTemplateSource.UserCustomImage -> "Custom Local Imported Diagram"
                        else -> "Single-View Archive Vector"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    OutlinedButton(
                        onClick = onSetPersonalDefault,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        NoWrapLabel("Set as ${mode.label} Default")
                    }
                    TextButton(
                        onClick = onResetFactoryDefaults,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        NoWrapLabel("Reset Defaults")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlotterToolbarCard(
    activeView: PlotViewSide,
    dualViewMode: Boolean,
    supportsDualView: Boolean,
    isCombinedSingleArtwork: Boolean,
    crownCount: Int,
    pavilionCount: Int,
    toolMode: PlotToolMode,
    showGrid: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    zoom: Float,
    onViewChange: (PlotViewSide) -> Unit,
    onEnableDualView: () -> Unit,
    onToolModeChange: (PlotToolMode) -> Unit,
    onToggleGrid: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFit: () -> Unit,
    onClearView: () -> Unit,
    onNewBlank: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isCombinedSingleArtwork) {
                Text(
                    "Combined View Diagram (Crown & Pavilion shown together · ${crownCount + pavilionCount} mark(s))",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    if (supportsDualView) {
                        FilterChip(
                            selected = dualViewMode,
                            onClick = onEnableDualView,
                            label = { NoWrapLabel("Both (${crownCount + pavilionCount})") },
                        )
                    }
                    FilterChip(
                        selected = !dualViewMode && activeView == PlotViewSide.Crown,
                        onClick = { onViewChange(PlotViewSide.Crown) },
                        label = { NoWrapLabel("Crown ($crownCount)") },
                    )
                    FilterChip(
                        selected = !dualViewMode && activeView == PlotViewSide.Pavilion,
                        onClick = { onViewChange(PlotViewSide.Pavilion) },
                        label = { NoWrapLabel("Pavilion ($pavilionCount)") },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlotToolMode.entries.forEach { tm ->
                    FilterChip(
                        selected = toolMode == tm,
                        onClick = { onToolModeChange(tm) },
                        label = { Text(tm.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
                TextButton(onClick = onRedo, enabled = canRedo) { Text("Redo") }
                TextButton(onClick = onZoomOut) { Text("−") }
                Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = onZoomIn) { Text("+") }
                TextButton(onClick = onFit) { Text("Fit") }
                TextButton(onClick = onToggleGrid) { Text(if (showGrid) "Grid On" else "Grid Off") }
                TextButton(onClick = onClearView) { Text("Clear View") }
                TextButton(onClick = onNewBlank) { Text("New") }
            }
        }
    }
}

@Composable
private fun PlotterInteractiveCanvas(
    activeView: PlotViewSide,
    template: PlotTemplateSelection,
    activeVector: CutVectorDrawing?,
    customBitmap: Bitmap?,
    symbols: List<UnifiedPlottedSymbol>,
    strokes: List<UnifiedPlotStroke>,
    selectedSymbolId: String?,
    toolMode: PlotToolMode,
    drawColorRole: PlotSymbolColorRole,
    drawStrokeWidth: Float,
    showGrid: Boolean,
    zoom: Float,
    pan: Offset,
    isDark: Boolean,
    onTransform: (Float, Offset) -> Unit,
    onPlaceSymbol: (Float, Float) -> Unit,
    onSelectSymbol: (String?) -> Unit,
    onMoveSelectedSymbol: (String, Float, Float) -> Unit,
    onAddStroke: (PlotStrokeKind, List<NormPoint>) -> Unit,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var liveStrokePoints by remember { mutableStateOf<List<NormPoint>>(emptyList()) }
    var draggingSymbolId by remember { mutableStateOf<String?>(null) }

    val latestToolMode by rememberUpdatedState(toolMode)
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)
    val latestSymbols by rememberUpdatedState(symbols)
    val latestSelectedId by rememberUpdatedState(selectedSymbolId)

    fun screenToNorm(pos: Offset): NormPoint? {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return null
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        // Invert center-anchored zoom + pan
        val localX = (pos.x - cx - latestPan.x) / latestZoom + cx
        val localY = (pos.y - cy - latestPan.y) / latestZoom + cy
        val box = min(w, h) * 0.90f
        val ox = (w - box) / 2f
        val oy = (h - box) / 2f
        return NormPoint(
            x = ((localX - ox) / box).coerceIn(0.02f, 0.98f),
            y = ((localY - oy) / box).coerceIn(0.02f, 0.98f),
        )
    }

    val canvasBg = if (isDark) Color(0xFF10151D) else Color(0xFFFAFBFD)
    val facetColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E3A5F)
    val gridColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        color = canvasBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .semantics {
                        contentDescription = "Interactive ${activeView.label} inclusion plotting canvas with ${symbols.size} plotted symbols and ${strokes.size} annotations."
                    }
                    .pointerInput(activeView, toolMode) {
                        if (toolMode == PlotToolMode.PanZoom) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                val nextZoom = (latestZoom * zoomChange).coerceIn(0.8f, 4.5f)
                                val nextPan = if (nextZoom <= 1.01f) Offset.Zero else latestPan + panChange
                                onTransform(nextZoom, nextPan)
                            }
                        } else {
                            detectTapGestures { offset ->
                                val pt = screenToNorm(offset) ?: return@detectTapGestures
                                when (latestToolMode) {
                                    PlotToolMode.PlaceSymbol -> onPlaceSymbol(pt.x, pt.y)
                                    PlotToolMode.SelectEdit -> {
                                        val hit = InclusionPlotterEngine.hitTestSymbol(latestSymbols, activeView, pt.x, pt.y)
                                        onSelectSymbol(hit?.id)
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .pointerInput(activeView, toolMode) {
                        if (toolMode in setOf(PlotToolMode.SelectEdit, PlotToolMode.Freehand, PlotToolMode.Line, PlotToolMode.Curve)) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val pt = screenToNorm(start) ?: return@detectDragGestures
                                    if (latestToolMode == PlotToolMode.SelectEdit) {
                                        val hit = InclusionPlotterEngine.hitTestSymbol(latestSymbols, activeView, pt.x, pt.y)
                                        draggingSymbolId = hit?.id ?: latestSelectedId
                                        if (hit != null) onSelectSymbol(hit.id)
                                    } else {
                                        liveStrokePoints = listOf(pt)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = screenToNorm(change.position) ?: return@detectDragGestures
                                    if (latestToolMode == PlotToolMode.SelectEdit) {
                                        val id = draggingSymbolId
                                        if (id != null) {
                                            onMoveSelectedSymbol(id, pt.x, pt.y)
                                        }
                                    } else {
                                        liveStrokePoints = if (latestToolMode == PlotToolMode.Line && liveStrokePoints.isNotEmpty()) {
                                            listOf(liveStrokePoints.first(), pt)
                                        } else {
                                            (liveStrokePoints + pt).takeLast(140)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (latestToolMode != PlotToolMode.SelectEdit && liveStrokePoints.size >= 2) {
                                        val kind = when (latestToolMode) {
                                            PlotToolMode.Line -> PlotStrokeKind.Line
                                            PlotToolMode.Curve -> PlotStrokeKind.Curve
                                            else -> PlotStrokeKind.Freehand
                                        }
                                        onAddStroke(kind, liveStrokePoints)
                                    }
                                    liveStrokePoints = emptyList()
                                    draggingSymbolId = null
                                },
                                onDragCancel = {
                                    liveStrokePoints = emptyList()
                                    draggingSymbolId = null
                                },
                            )
                        }
                    },
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val box = min(size.width, size.height) * 0.90f
                val ox = (size.width - box) / 2f
                val oy = (size.height - box) / 2f

                withTransform({
                    translate(left = pan.x, top = pan.y)
                    scale(scaleX = zoom, scaleY = zoom, pivot = Offset(cx, cy))
                }) {
                    // Optional alignment grid & 12-3-6-9 crosshairs
                    if (showGrid) {
                        val step = box / 8f
                        for (i in 0..8) {
                            val gx = ox + i * step
                            val gy = oy + i * step
                            drawLine(gridColor, Offset(gx, oy), Offset(gx, oy + box), strokeWidth = 1f)
                            drawLine(gridColor, Offset(ox, gy), Offset(ox + box, gy), strokeWidth = 1f)
                        }
                        val axisColor = gridColor.copy(alpha = (gridColor.alpha * 2.2f).coerceAtMost(0.35f))
                        drawLine(axisColor, Offset(ox + box / 2f, oy), Offset(ox + box / 2f, oy + box), strokeWidth = 1.4f)
                        drawLine(axisColor, Offset(ox, oy + box / 2f), Offset(ox + box, oy + box / 2f), strokeWidth = 1.4f)
                    }

                    // Diagram Layer: Custom Bitmap -> Cut Library Vector -> Built-In Outline
                    if (template.source == PlotTemplateSource.UserCustomImage && customBitmap != null) {
                        val pad = box * 0.05f
                        val inner = box - pad * 2f
                        val sc = min(inner / customBitmap.width.toFloat(), inner / customBitmap.height.toFloat())
                        val dw = (customBitmap.width * sc).roundToInt().coerceAtLeast(1)
                        val dh = (customBitmap.height * sc).roundToInt().coerceAtLeast(1)
                        val dx = (ox + (box - dw) / 2f).roundToInt()
                        val dy = (oy + (box - dh) / 2f).roundToInt()
                        drawImage(
                            image = customBitmap.asImageBitmap(),
                            dstOffset = IntOffset(dx, dy),
                            dstSize = IntSize(dw, dh),
                        )
                    } else if (activeVector != null) {
                        val pad = box * 0.06f
                        val inner = box - pad * 2f
                        val sc = min(inner / activeVector.aspectWidth, inner / activeVector.aspectHeight)
                        val dw = activeVector.aspectWidth * sc
                        val dh = activeVector.aspectHeight * sc
                        val vx = ox + (box - dw) / 2f
                        val vy = oy + (box - dh) / 2f
                        val strokePx = 1.35.dp.toPx()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(strokePx * 3.5f, strokePx * 2.5f))
                        val dot = PathEffect.dashPathEffect(floatArrayOf(strokePx * 1.4f, strokePx * 2.2f))
                        activeVector.polylines.forEach { poly ->
                            val pts = poly.points
                            if (pts.size < 4) return@forEach
                            val p = Path().apply {
                                moveTo(vx + pts[0] * dw, vy + pts[1] * dh)
                                var i = 2
                                while (i + 1 < pts.size) {
                                    lineTo(vx + pts[i] * dw, vy + pts[i + 1] * dh)
                                    i += 2
                                }
                            }
                            val pe = when (poly.style) {
                                1 -> dash
                                2 -> dot
                                else -> null
                            }
                            drawPath(
                                path = p,
                                color = if (poly.style != 0) facetColor.copy(alpha = 0.8f) else facetColor,
                                style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe),
                            )
                        }
                    } else {
                        drawBuiltInOutlineCompose(
                            builtInId = template.builtInId,
                            isPavilion = activeView == PlotViewSide.Pavilion,
                            lineColor = facetColor,
                            strokePx = 1.6.dp.toPx(),
                            boxOrigin = Offset(ox, oy),
                            boxSize = box,
                        )
                    }

                    // Existing saved strokes
                    strokes.forEach { st ->
                        drawUnifiedStrokeCompose(st.kind, st.colorRole, st.strokeWidthNorm, st.points, ox, oy, box)
                    }

                    // Active live stroke preview
                    if (liveStrokePoints.size >= 2) {
                        val previewKind = when (toolMode) {
                            PlotToolMode.Line -> PlotStrokeKind.Line
                            PlotToolMode.Curve -> PlotStrokeKind.Curve
                            else -> PlotStrokeKind.Freehand
                        }
                        drawUnifiedStrokeCompose(previewKind, drawColorRole, drawStrokeWidth, liveStrokePoints, ox, oy, box)
                    }

                    // Plotted symbols
                    symbols.forEach { sym ->
                        drawUnifiedSymbolCompose(
                            sym = sym,
                            isSelected = sym.id == selectedSymbolId,
                            ox = ox,
                            oy = oy,
                            box = box,
                        )
                    }
                }
            }

            // Corner view + mode badge
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    "${activeView.label} · ${toolMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

private fun roleToComposeColor(role: PlotSymbolColorRole): Color = when (role) {
    PlotSymbolColorRole.Red -> Color(0xFFD32F2F)
    PlotSymbolColorRole.Green -> Color(0xFF2E7D32)
    PlotSymbolColorRole.RedGreen -> Color(0xFFD32F2F)
    PlotSymbolColorRole.Blue -> Color(0xFF1565C0)
}

private fun DrawScope.drawUnifiedStrokeCompose(
    kind: PlotStrokeKind,
    colorRole: PlotSymbolColorRole,
    widthNorm: Float,
    points: List<NormPoint>,
    ox: Float,
    oy: Float,
    box: Float,
) {
    if (points.size < 2) return
    val col = roleToComposeColor(colorRole)
    val sw = (widthNorm * box).coerceIn(1.8f, 14f)
    when (kind) {
        PlotStrokeKind.Line -> {
            val a = points.first()
            val b = points.last()
            drawLine(
                color = col,
                start = Offset(ox + a.x * box, oy + a.y * box),
                end = Offset(ox + b.x * box, oy + b.y * box),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
        PlotStrokeKind.Curve -> {
            val a = points.first()
            val b = points.last()
            val mid = points[points.size / 2]
            val p = Path().apply {
                moveTo(ox + a.x * box, oy + a.y * box)
                quadraticTo(ox + mid.x * box, oy + mid.y * box, ox + b.x * box, oy + b.y * box)
            }
            drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        PlotStrokeKind.Freehand -> {
            val p = Path().apply {
                points.forEachIndexed { idx, pt ->
                    val px = ox + pt.x * box
                    val py = oy + pt.y * box
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawUnifiedSymbolCompose(
    sym: UnifiedPlottedSymbol,
    isSelected: Boolean,
    ox: Float,
    oy: Float,
    box: Float,
) {
    val def = InclusionPlotterEngine.SYMBOLS_BY_ID[sym.symbolId]
    val red = Color(0xFFD32F2F)
    val green = Color(0xFF2E7D32)
    val col = roleToComposeColor(def?.colorRole ?: PlotSymbolColorRole.Red)
    val cx = ox + sym.normX * box
    val cy = oy + sym.normY * box
    val r = (box * 0.036f * sym.scale).coerceIn(6f, 44f)
    val sw = (1.9.dp.toPx() * sym.scale.coerceIn(0.75f, 1.4f))

    if (isSelected) {
        drawCircle(
            color = Color(0xFF0284C7).copy(alpha = 0.20f),
            radius = r * 1.65f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = Color(0xFF0284C7),
            radius = r * 1.65f,
            center = Offset(cx, cy),
            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
        )
    }

    rotate(degrees = sym.rotationDeg, pivot = Offset(cx, cy)) {
        when (sym.symbolId) {
            "sym_pinpoint" -> drawCircle(col, radius = r * 0.34f, center = Offset(cx, cy))
            "sym_cloud" -> drawCircle(
                col,
                radius = r * 1.15f,
                center = Offset(cx, cy),
                style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5f, 4.5f))),
            )
            "sym_needle" -> drawLine(col, Offset(cx - r * 1.3f, cy - r * 0.3f), Offset(cx + r * 1.3f, cy + r * 0.3f), strokeWidth = sw, cap = StrokeCap.Round)
            "sym_feather", "sym_filled_fissure" -> {
                val p = Path().apply {
                    moveTo(cx - r, cy + r * 0.45f)
                    quadraticTo(cx, cy - r * 0.7f, cx + r, cy - r * 0.2f)
                }
                drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round))
                if (sym.symbolId == "sym_filled_fissure") {
                    val p2 = Path().apply {
                        moveTo(cx - r * 0.8f, cy + r * 0.72f)
                        quadraticTo(cx, cy - r * 0.28f, cx + r * 0.8f, cy + r * 0.1f)
                    }
                    drawPath(p2, green, style = Stroke(sw * 0.85f, cap = StrokeCap.Round))
                }
            }
            "sym_cavity", "sym_knot", "sym_indented_natural", "sym_chip" -> {
                drawCircle(green, radius = r * 0.95f, center = Offset(cx, cy), style = Stroke(sw))
                drawCircle(red, radius = r * 0.56f, center = Offset(cx, cy), style = Stroke(sw))
            }
            "sym_silk" -> {
                drawLine(col, Offset(cx - r, cy - r * 0.55f), Offset(cx + r, cy + r * 0.55f), strokeWidth = sw * 0.8f)
                drawLine(col, Offset(cx - r, cy + r * 0.55f), Offset(cx + r, cy - r * 0.55f), strokeWidth = sw * 0.8f)
                drawLine(col, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = sw * 0.8f)
            }
            "sym_fingerprint" -> {
                drawCircle(col, radius = r * 1.05f, center = Offset(cx, cy), style = Stroke(sw * 0.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f))))
                drawCircle(col, radius = r * 0.55f, center = Offset(cx, cy), style = Stroke(sw * 0.8f))
            }
            "sym_two_phase" -> {
                drawCircle(col, radius = r * 0.85f, center = Offset(cx, cy), style = Stroke(sw))
                drawCircle(col, radius = r * 0.26f, center = Offset(cx + r * 0.22f, cy - r * 0.12f))
            }
            "sym_polish_line", "sym_abrasion", "sym_scratch", "sym_lizard_skin" -> {
                drawLine(green, Offset(cx - r, cy - r * 0.35f), Offset(cx + r, cy - r * 0.35f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(green, Offset(cx - r * 0.85f, cy + r * 0.35f), Offset(cx + r * 0.85f, cy + r * 0.35f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "sym_natural", "sym_extra_facet", "sym_nick", "sym_burn_mark" -> {
                val tri = Path().apply {
                    moveTo(cx, cy - r * 0.9f)
                    lineTo(cx + r * 0.85f, cy + r * 0.7f)
                    lineTo(cx - r * 0.85f, cy + r * 0.7f)
                    close()
                }
                drawPath(tri, green, style = Stroke(sw, join = StrokeJoin.Round))
            }
            "sym_custom_marker" -> {
                drawCircle(col, radius = r * 0.8f, center = Offset(cx, cy), style = Stroke(sw))
                drawLine(col, Offset(cx - r * 1.1f, cy), Offset(cx + r * 1.1f, cy), strokeWidth = sw * 0.75f)
                drawLine(col, Offset(cx, cy - r * 1.1f), Offset(cx, cy + r * 1.1f), strokeWidth = sw * 0.75f)
            }
            else -> {
                // Crystal, Twinning Wisp, Graining, Bearded Girdle, Laser Drill, Color Zoning
                val poly = Path().apply {
                    moveTo(cx - r * 0.85f, cy)
                    lineTo(cx, cy - r * 0.75f)
                    lineTo(cx + r * 0.85f, cy)
                    lineTo(cx, cy + r * 0.75f)
                    close()
                }
                drawPath(poly, col, style = Stroke(sw, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun SelectedSymbolInspectorCard(
    symbol: UnifiedPlottedSymbol,
    onUpdate: (UnifiedPlottedSymbol) -> Unit,
    onDelete: () -> Unit,
    onDeselect: () -> Unit,
) {
    val def = InclusionPlotterEngine.SYMBOLS_BY_ID[symbol.symbolId]
    var noteDraft by remember(symbol.id) { mutableStateOf(symbol.note) }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Selected: ${def?.label ?: symbol.symbolId} (${symbol.view.label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDeselect) { Text("Done") }
            }
            Text("Tip: Switch to Select/Move to drag this symbol on the diagram.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Size: ${(symbol.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = symbol.scale,
                onValueChange = { onUpdate(symbol.copy(scale = it)) },
                valueRange = 0.5f..2.4f,
            )
            Text("Rotation: ${symbol.rotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = symbol.rotationDeg,
                onValueChange = { onUpdate(symbol.copy(rotationDeg = it)) },
                valueRange = -180f..180f,
            )
            OutlinedTextField(
                value = noteDraft,
                onValueChange = {
                    noteDraft = it
                    onUpdate(symbol.copy(note = it))
                },
                label = { Text("Observation note for this symbol") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotterSymbolsAndLegendPanel(
    modeSymbols: List<UnifiedPlotSymbolDef>,
    activeSymbolDefId: String,
    defaultScale: Float,
    defaultRotation: Float,
    plottedSymbols: List<UnifiedPlottedSymbol>,
    onSelectSymbolDef: (String) -> Unit,
    onScaleChange: (Float) -> Unit,
    onRotationChange: (Float) -> Unit,
) {
    val activeDef = InclusionPlotterEngine.SYMBOLS_BY_ID[activeSymbolDefId]

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Plotting Symbols (${modeSymbols.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Badges: [Std] = Standardized GIA-aligned convention · [Orig] = Colored-Stone / MineralAtlas bench symbol",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    modeSymbols.forEach { sym ->
                        val badge = if (sym.isStandardizedGia) "Std" else "Orig"
                        FilterChip(
                            selected = sym.id == activeSymbolDefId,
                            onClick = { onSelectSymbolDef(sym.id) },
                            label = {
                                Text(
                                    "${sym.label} [$badge]",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
                if (activeDef != null) {
                    Text(
                        "${activeDef.label} · ${activeDef.colorRole.label} · ${if (activeDef.isStandardizedGia) "Standardized" else "Original/Custom"} — ${activeDef.description}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("Placement Size: ${(defaultScale * 100).roundToInt()}% · Angle: ${defaultRotation.roundToInt()}°", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(value = defaultScale, onValueChange = onScaleChange, valueRange = 0.5f..2.2f, modifier = Modifier.weight(1f))
                    Slider(value = defaultRotation, onValueChange = onRotationChange, valueRange = -180f..180f, modifier = Modifier.weight(1f))
                }
            }
        }

        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Active Plot Legend (${plottedSymbols.size} marks)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (plottedSymbols.isEmpty()) {
                    Text("Tap on the diagram in Place mode to record inclusions or blemishes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    plottedSymbols.groupBy { "${it.view.label} · ${it.symbolId}" }.forEach { (_, list) ->
                        val first = list.first()
                        val def = InclusionPlotterEngine.SYMBOLS_BY_ID[first.symbolId]
                        val tag = if (def?.isStandardizedGia == true) "Std" else "Orig"
                        val notes = list.mapNotNull { it.note.takeIf(String::isNotBlank) }.joinToString("; ")
                        Text(
                            "• ${first.view.label} — ${def?.label ?: first.symbolId} [$tag] ×${list.size}${if (notes.isNotBlank()) " ($notes)" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotterMetadataPanel(
    mode: PlotterMode,
    metadata: PlotExaminationMetadata,
    onChange: (PlotExaminationMetadata) -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Professional Examination Metadata", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = metadata.stoneRefNumber,
                    onValueChange = { onChange(metadata.copy(stoneRefNumber = it)) },
                    label = { Text("Ref / Inventory #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = metadata.examinationDate,
                    onValueChange = { onChange(metadata.copy(examinationDate = it)) },
                    label = { Text("Exam Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = metadata.stoneTitle,
                onValueChange = { onChange(metadata.copy(stoneTitle = it)) },
                label = { Text("Stone Title / Description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = metadata.speciesVariety,
                    onValueChange = { onChange(metadata.copy(speciesVariety = it)) },
                    label = { Text("Species / Variety") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = metadata.shapeCutStyle,
                    onValueChange = { onChange(metadata.copy(shapeCutStyle = it)) },
                    label = { Text("Shape / Cut") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = metadata.measurementsMm,
                    onValueChange = { onChange(metadata.copy(measurementsMm = it)) },
                    label = { Text("Measurements (mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = metadata.weightCt,
                    onValueChange = { onChange(metadata.copy(weightCt = it)) },
                    label = { Text("Weight (ct)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Text("Natural / Synthetic Status (never auto-inferred)", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NaturalSyntheticStatus.entries.forEach { st ->
                    FilterChip(
                        selected = metadata.originStatus == st,
                        onClick = { onChange(metadata.copy(originStatus = st)) },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Text("Magnification Used", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("10× Loupe", "10×–40× Microscope", "20×–60× Microscope", "Unaided Eye", "Not Recorded").forEach { mag ->
                    FilterChip(
                        selected = metadata.magnification == mag,
                        onClick = { onChange(metadata.copy(magnification = mag)) },
                        label = { Text(mag, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            if (mode == PlotterMode.ColoredGemstone) {
                Text("Colored Stone Clarity Type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Type I", "Type II", "Type III", "Not Applicable", "Not Examined").forEach { ct ->
                        FilterChip(
                            selected = metadata.clarityType == ct,
                            onClick = { onChange(metadata.copy(clarityType = ct)) },
                            label = { Text(ct, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = metadata.observedClarityNote,
                onValueChange = { onChange(metadata.copy(observedClarityNote = it)) },
                label = { Text("Observed Clarity Note (manual bench note only)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.treatmentObservations,
                onValueChange = { onChange(metadata.copy(treatmentObservations = it)) },
                label = { Text("Treatment Observations (e.g., Not Examined, Fissure Filler)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.crownObservations,
                onValueChange = { onChange(metadata.copy(crownObservations = it)) },
                label = { Text("Crown Observations") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.pavilionObservations,
                onValueChange = { onChange(metadata.copy(pavilionObservations = it)) },
                label = { Text("Pavilion Observations") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.inclusionDescription,
                onValueChange = { onChange(metadata.copy(inclusionDescription = it)) },
                label = { Text("Inclusion Descriptions") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.examinerNotes,
                onValueChange = { onChange(metadata.copy(examinerNotes = it)) },
                label = { Text("Examiner Notes") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = metadata.customReference,
                onValueChange = { onChange(metadata.copy(customReference = it)) },
                label = { Text("Custom Reference / Lab Report #") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotterExportAndSaveCard(
    onSave: () -> Unit,
    onCopySummary: () -> Unit,
    onExportPng: () -> Unit,
    onExportSvg: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Save, Export & Share (100% Offline)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onSave) { Text("Save Plot") }
                FilledTonalButton(onClick = onExportPng) { Text("Export PNG") }
                FilledTonalButton(onClick = onExportSvg) { Text("Export SVG") }
                FilledTonalButton(onClick = onExportPdf) { Text("Export PDF") }
                OutlinedButton(onClick = onSharePdf) { Text("Share PDF") }
                OutlinedButton(onClick = onCopySummary) { Text("Copy Text") }
            }
        }
    }
}
