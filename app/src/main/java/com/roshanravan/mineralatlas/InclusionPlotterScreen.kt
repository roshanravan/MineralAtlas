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
    SelectEdit("Select/Edit"),
    Freehand("Freehand"),
    ManualDraw("Manual Draw"),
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
    var selectedStrokeId by remember { mutableStateOf<String?>(null) }
    var multiSelectMode by rememberSaveable { mutableStateOf(false) }
    var multiSelectedSymbolIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var multiSelectedStrokeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var manualShapeKind by rememberSaveable { mutableStateOf(PlotStrokeKind.Line) }
    var drawDashed by rememberSaveable { mutableStateOf(false) }
    var pendingTextDraft by rememberSaveable { mutableStateOf("Note") }
    var showLegendDialog by remember { mutableStateOf(false) }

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
            selectedStrokeId = null
            multiSelectedSymbolIds = emptySet()
            multiSelectedStrokeIds = emptySet()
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
                val rawTarget = q.substringAfter("cut:").trim()
                val preferSide = rawTarget.startsWith("side:", ignoreCase = true)
                val targetId = if (preferSide) rawTarget.substringAfter("side:").trim() else rawTarget
                val match = cutReferences.firstOrNull { it.id == targetId }
                if (match != null && InclusionPlotterEngine.evaluateCutCompatibility(match).compatible) {
                    mode = PlotterMode.Diamond
                    template = if (match.isClassicIllustration) {
                        InclusionPlotterEngine.templateSelectionFromClassicCut(match, useSideProfile = preferSide)
                    } else {
                        InclusionPlotterEngine.templateSelectionFromCut(match, cutAudit)
                    }
                    dualViewMode = !template.isCombinedSingleArtwork && template.isVerifiedPair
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
    val classicTemplateBitmap by produceState<Bitmap?>(null, template.source, template.assetPath, template.crownCutId, cutReferences) {
        if (template.source != PlotTemplateSource.CutLibraryClassic) {
            value = null
            return@produceState
        }
        val resolvedPath = template.assetPath ?: cutReferences.firstOrNull { it.id == template.crownCutId }?.let { c ->
            if (template.isSideProfileTemplate && c.sideProfileIllustration != null) c.sideProfileIllustration!!.assetPath
            else c.primaryIllustration.assetPath
        }
        value = if (resolvedPath != null) {
            withContext(Dispatchers.IO) {
                runCatching { context.assets.open(resolvedPath).use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()
            }
        } else null
    }
    val activeTemplateBitmap = if (template.source == PlotTemplateSource.CutLibraryClassic) classicTemplateBitmap else customBitmap
    val activeClassicCut = remember(template.source, template.crownCutId, cutReferences) {
        if (template.source == PlotTemplateSource.CutLibraryClassic) {
            cutReferences.firstOrNull { it.id == template.crownCutId && it.isClassicIllustration }
        } else null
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
    val selectedStroke = activeSnapshot.strokes.firstOrNull { it.id == selectedStrokeId }
    val activeGroupId: String? = selectedSymbol?.groupId ?: selectedStroke?.groupId

    fun clearSelection() {
        selectedSymbolId = null
        selectedStrokeId = null
        multiSelectedSymbolIds = emptySet()
        multiSelectedStrokeIds = emptySet()
    }

    fun selectObjectAt(side: PlotViewSide, nx: Float, ny: Float) {
        activeView = side
        val hitSym = InclusionPlotterEngine.hitTestSymbol(activeSnapshot.symbols, side, nx, ny)
        val hitStroke = if (hitSym == null) InclusionPlotterEngine.hitTestStroke(activeSnapshot.strokes, side, nx, ny) else null
        if (multiSelectMode) {
            when {
                hitSym != null -> {
                    multiSelectedSymbolIds = if (hitSym.id in multiSelectedSymbolIds) multiSelectedSymbolIds - hitSym.id else multiSelectedSymbolIds + hitSym.id
                    selectedSymbolId = hitSym.id
                    selectedStrokeId = null
                }
                hitStroke != null -> {
                    multiSelectedStrokeIds = if (hitStroke.id in multiSelectedStrokeIds) multiSelectedStrokeIds - hitStroke.id else multiSelectedStrokeIds + hitStroke.id
                    selectedStrokeId = hitStroke.id
                    selectedSymbolId = null
                }
            }
        } else {
            selectedSymbolId = hitSym?.id
            selectedStrokeId = hitStroke?.id
            multiSelectedSymbolIds = emptySet()
            multiSelectedStrokeIds = emptySet()
        }
    }

    fun commitDragObject(symId: String?, strokeId: String?, dx: Float, dy: Float) {
        if (kotlin.math.abs(dx) < 1e-4f && kotlin.math.abs(dy) < 1e-4f) return
        val gId = symId?.let { id -> activeSnapshot.symbols.firstOrNull { it.id == id }?.groupId }
            ?: strokeId?.let { id -> activeSnapshot.strokes.firstOrNull { it.id == id }?.groupId }
        val next = when {
            gId != null -> InclusionPlotterEngine.moveGroup(activeSnapshot, gId, dx, dy)
            symId != null -> activeSnapshot.copy(
                symbols = activeSnapshot.symbols.map { s ->
                    if (s.id == symId) s.copy(normX = (s.normX + dx).coerceIn(0.02f, 0.98f), normY = (s.normY + dy).coerceIn(0.02f, 0.98f))
                    else s
                }
            )
            strokeId != null -> activeSnapshot.copy(
                strokes = activeSnapshot.strokes.map { st ->
                    if (st.id == strokeId) InclusionPlotterEngine.moveStroke(st, dx, dy) else st
                }
            )
            else -> activeSnapshot
        }
        history = history.commit(next)
    }

    fun addManualObject(side: PlotViewSide, kind: PlotStrokeKind, pts: List<NormPoint>) {
        if (pts.isEmpty()) return
        activeView = side
        val st = UnifiedPlotStroke(
            id = "st_${System.currentTimeMillis()}_${activeSnapshot.strokes.size}",
            view = side,
            kind = kind,
            colorRole = drawColorRole,
            strokeWidthNorm = drawStrokeWidth,
            points = pts,
            dashed = drawDashed || kind == PlotStrokeKind.DashedLine,
            label = if (kind == PlotStrokeKind.TextNote) pendingTextDraft.ifBlank { "Note" } else "",
        )
        history = history.commit(activeSnapshot.copy(strokes = activeSnapshot.strokes + st))
        selectedStrokeId = st.id
        selectedSymbolId = null
        statusMessage = null
    }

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

        // Optional quick toggle between Complete Multi-View & Side-Profile when using a Classic Illustration
        val classicCutForToggle = activeClassicCut
        if (classicCutForToggle != null && classicCutForToggle.sideProfileIllustration != null) {
            item {
                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    FilterChip(
                        selected = !template.isSideProfileTemplate,
                        onClick = {
                            if (template.isSideProfileTemplate) {
                                val next = InclusionPlotterEngine.templateSelectionFromClassicCut(classicCutForToggle, useSideProfile = false)
                                requestTemplateChange(null, next)
                            }
                        },
                        label = { NoWrapLabel("Complete Multi-View") },
                    )
                    FilterChip(
                        selected = template.isSideProfileTemplate,
                        onClick = {
                            if (!template.isSideProfileTemplate) {
                                val next = InclusionPlotterEngine.templateSelectionFromClassicCut(classicCutForToggle, useSideProfile = true)
                                requestTemplateChange(null, next)
                            }
                        },
                        label = { NoWrapLabel("Side-Profile View") },
                    )
                }
            }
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
                    clearSelection()
                },
                onEnableDualView = {
                    dualViewMode = true
                    clearSelection()
                },
                onToolModeChange = { toolMode = it },
                onToggleGrid = { showGrid = !showGrid },
                onUndo = {
                    history = history.undo()
                    clearSelection()
                },
                onRedo = {
                    history = history.redo()
                    clearSelection()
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
                    clearSelection()
                    statusMessage = "Cleared ${activeView.label} view."
                },
                onNewBlank = {
                    currentPlotId = "plot_${System.currentTimeMillis()}"
                    history = PlotUndoRedoHistory()
                    clearSelection()
                    zoom = 1f
                    pan = Offset.Zero
                    statusMessage = "Started new blank inclusion plot."
                },
                onOpenLegend = { showLegendDialog = true },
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
                                customBitmap = activeTemplateBitmap,
                                symbols = activeSnapshot.symbols.filter { it.view == side },
                                strokes = activeSnapshot.strokes.filter { it.view == side },
                                selectedSymbolId = selectedSymbolId,
                                selectedStrokeId = selectedStrokeId,
                                multiSelectedSymbolIds = multiSelectedSymbolIds,
                                multiSelectedStrokeIds = multiSelectedStrokeIds,
                                activeGroupId = activeGroupId,
                                toolMode = toolMode,
                                manualShapeKind = manualShapeKind,
                                drawColorRole = drawColorRole,
                                drawStrokeWidth = drawStrokeWidth,
                                drawDashed = drawDashed,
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
                                    selectedStrokeId = null
                                    statusMessage = null
                                },
                                onTapSelect = { nx, ny -> selectObjectAt(side, nx, ny) },
                                onCommitDrag = { symId, strokeId, dx, dy -> commitDragObject(symId, strokeId, dx, dy) },
                                onAddStroke = { kind, pts -> addManualObject(side, kind, pts) },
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
                    customBitmap = activeTemplateBitmap,
                    symbols = activeSnapshot.symbols.filter { it.view == activeView },
                    strokes = activeSnapshot.strokes.filter { it.view == activeView },
                    selectedSymbolId = selectedSymbolId,
                    selectedStrokeId = selectedStrokeId,
                    multiSelectedSymbolIds = multiSelectedSymbolIds,
                    multiSelectedStrokeIds = multiSelectedStrokeIds,
                    activeGroupId = activeGroupId,
                    toolMode = toolMode,
                    manualShapeKind = manualShapeKind,
                    drawColorRole = drawColorRole,
                    drawStrokeWidth = drawStrokeWidth,
                    drawDashed = drawDashed,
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
                        selectedStrokeId = null
                        statusMessage = null
                    },
                    onTapSelect = { nx, ny -> selectObjectAt(activeView, nx, ny) },
                    onCommitDrag = { symId, strokeId, dx, dy -> commitDragObject(symId, strokeId, dx, dy) },
                    onAddStroke = { kind, pts -> addManualObject(activeView, kind, pts) },
                )
            }
        }

        // 4A. Multi-Select & Multicolored Grouping Bar (when in Select/Edit mode)
        if (toolMode == PlotToolMode.SelectEdit) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                            FilterChip(
                                selected = multiSelectMode,
                                onClick = {
                                    multiSelectMode = !multiSelectMode
                                    if (!multiSelectMode) {
                                        multiSelectedSymbolIds = emptySet()
                                        multiSelectedStrokeIds = emptySet()
                                    }
                                },
                                label = { NoWrapLabel(if (multiSelectMode) "Multi-Select ON" else "Multi-Select (Group)") },
                            )
                            val totalMulti = multiSelectedSymbolIds.size + multiSelectedStrokeIds.size
                            if (totalMulti >= 2) {
                                FilledTonalButton(onClick = {
                                    val gid = "grp_${System.currentTimeMillis()}"
                                    history = history.commit(
                                        InclusionPlotterEngine.groupItems(activeSnapshot, multiSelectedSymbolIds, multiSelectedStrokeIds, gid)
                                    )
                                    multiSelectMode = false
                                    multiSelectedSymbolIds = emptySet()
                                    multiSelectedStrokeIds = emptySet()
                                    statusMessage = "Grouped $totalMulti items into one multicolored characteristic."
                                }) { NoWrapLabel("Group ($totalMulti)") }
                            }
                            if (activeGroupId != null) {
                                OutlinedButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.rotateGroup(activeSnapshot, activeGroupId, -15f))
                                }) { NoWrapLabel("Grp -15°") }
                                OutlinedButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.rotateGroup(activeSnapshot, activeGroupId, 15f))
                                }) { NoWrapLabel("Grp +15°") }
                                OutlinedButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.scaleGroup(activeSnapshot, activeGroupId, 1.15f))
                                }) { NoWrapLabel("Grp +") }
                                OutlinedButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.scaleGroup(activeSnapshot, activeGroupId, 0.87f))
                                }) { NoWrapLabel("Grp −") }
                                OutlinedButton(onClick = {
                                    val ng = "grp_${System.currentTimeMillis()}"
                                    history = history.commit(InclusionPlotterEngine.duplicateGroup(activeSnapshot, activeGroupId, ng, "dup_${System.currentTimeMillis()}"))
                                    statusMessage = "Duplicated grouped characteristic."
                                }) { NoWrapLabel("Dup Group") }
                                OutlinedButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.ungroupItems(activeSnapshot, activeGroupId))
                                    statusMessage = "Ungrouped items (individual colors preserved)."
                                }) { NoWrapLabel("Ungroup") }
                                TextButton(onClick = {
                                    history = history.commit(InclusionPlotterEngine.deleteGroup(activeSnapshot, activeGroupId))
                                    clearSelection()
                                }) { Text("Delete Group", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                        if (multiSelectMode) {
                            Text(
                                "Tap 2+ symbols or red/green strokes to group them into one multicolored characteristic.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 4B. Selected Standard Symbol Live Inspector (Resize, Rotate, Duplicate, Z-order, Note, Delete)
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
                    onDuplicate = {
                        val dup = InclusionPlotterEngine.duplicateSymbol(selectedSymbol, "s_${System.currentTimeMillis()}_${activeSnapshot.symbols.size}")
                        history = history.commit(activeSnapshot.copy(symbols = activeSnapshot.symbols + dup))
                        selectedSymbolId = dup.id
                    },
                    onBringForward = {
                        history = history.commit(activeSnapshot.copy(symbols = InclusionPlotterEngine.reorderSymbol(activeSnapshot.symbols, selectedSymbol.id, true)))
                    },
                    onSendBackward = {
                        history = history.commit(activeSnapshot.copy(symbols = InclusionPlotterEngine.reorderSymbol(activeSnapshot.symbols, selectedSymbol.id, false)))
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

        // 4C. Selected Freehand / Manual Drawing Inspector (Color, Width, Rotate, Resize, Duplicate, Z-order, Delete)
        if (selectedStroke != null) {
            item {
                SelectedStrokeInspectorCard(
                    stroke = selectedStroke,
                    onUpdate = { updatedSt ->
                        history = history.commit(
                            activeSnapshot.copy(
                                strokes = activeSnapshot.strokes.map { if (it.id == updatedSt.id) updatedSt else it }
                            )
                        )
                    },
                    onDuplicate = {
                        val dup = InclusionPlotterEngine.duplicateStroke(selectedStroke, "st_${System.currentTimeMillis()}_${activeSnapshot.strokes.size}")
                        history = history.commit(activeSnapshot.copy(strokes = activeSnapshot.strokes + dup))
                        selectedStrokeId = dup.id
                    },
                    onBringForward = {
                        history = history.commit(activeSnapshot.copy(strokes = InclusionPlotterEngine.reorderStroke(activeSnapshot.strokes, selectedStroke.id, true)))
                    },
                    onSendBackward = {
                        history = history.commit(activeSnapshot.copy(strokes = InclusionPlotterEngine.reorderStroke(activeSnapshot.strokes, selectedStroke.id, false)))
                    },
                    onDelete = {
                        history = history.commit(
                            activeSnapshot.copy(strokes = activeSnapshot.strokes.filterNot { it.id == selectedStroke.id })
                        )
                        selectedStrokeId = null
                    },
                    onDeselect = { selectedStrokeId = null },
                )
            }
        }

        // Drawing ink & shape controls when Freehand or Manual Draw is active
        if (toolMode == PlotToolMode.Freehand || toolMode == PlotToolMode.ManualDraw) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (toolMode == PlotToolMode.Freehand) "Freehand Ink Settings" else "Manual Drawing Tools & Ink",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (toolMode == PlotToolMode.ManualDraw) {
                            ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                listOf(
                                    PlotStrokeKind.Line,
                                    PlotStrokeKind.DashedLine,
                                    PlotStrokeKind.Curve,
                                    PlotStrokeKind.Circle,
                                    PlotStrokeKind.Polygon,
                                    PlotStrokeKind.ParallelLines,
                                    PlotStrokeKind.HatchedArea,
                                    PlotStrokeKind.Dot,
                                    PlotStrokeKind.TextNote,
                                ).forEach { sk ->
                                    FilterChip(
                                        selected = manualShapeKind == sk,
                                        onClick = { manualShapeKind = sk },
                                        label = { NoWrapLabel(sk.label) },
                                    )
                                }
                            }
                            if (manualShapeKind == PlotStrokeKind.TextNote) {
                                OutlinedTextField(
                                    value = pendingTextDraft,
                                    onValueChange = { pendingTextDraft = it },
                                    label = { Text("Text annotation (tap canvas to place)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Text("Scientific Plotting Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                            listOf(
                                PlotSymbolColorRole.Red to "Red",
                                PlotSymbolColorRole.Green to "Green",
                                PlotSymbolColorRole.Black to "Black",
                                PlotSymbolColorRole.Blue to "Blue",
                            ).forEach { (role, shortLabel) ->
                                FilterChip(
                                    selected = drawColorRole == role,
                                    onClick = { drawColorRole = role },
                                    leadingIcon = {
                                        Box(
                                            Modifier
                                                .size(12.dp)
                                                .background(roleToComposeColor(role), MaterialTheme.shapes.extraSmall)
                                        )
                                    },
                                    label = { NoWrapLabel(shortLabel) },
                                )
                            }
                            FilterChip(
                                selected = drawDashed,
                                onClick = { drawDashed = !drawDashed },
                                label = { NoWrapLabel(if (drawDashed) "Dashed ON" else "Solid") },
                            )
                        }
                        Text("Stroke Width: ${(drawStrokeWidth * 1000).roundToInt()}‰", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = drawStrokeWidth,
                            onValueChange = { drawStrokeWidth = it },
                            valueRange = 0.003f..0.018f,
                        )
                        Text(
                            "Tip: Completed strokes are editable vector objects — switch to Select/Edit to move, rotate, resize, recolor, or group Red+Green paths.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        plottedStrokes = activeSnapshot.strokes,
                        nonPlottedSelected = metadata.nonPlottedCharacteristics,
                        onSelectSymbolDef = { id ->
                            activeSymbolDefId = id
                            if (toolMode != PlotToolMode.PlaceSymbol) toolMode = PlotToolMode.PlaceSymbol
                        },
                        onScaleChange = { defaultScale = it },
                        onRotationChange = { defaultRotation = it },
                        onToggleNonPlotted = { name ->
                            val cur = metadata.nonPlottedCharacteristics
                            val next = if (name in cur) cur - name else cur + name
                            metadata = metadata.copy(nonPlottedCharacteristics = next)
                        },
                        onOpenLegendDialog = { showLegendDialog = true },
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
                                    InclusionPlotterExporter.exportPng(context, plot, crownVector, pavilionVector, activeTemplateBitmap)
                                }
                                lastExportedFile = file to "image/png"
                                statusMessage = "Exported PNG (${file.name}). Tap Share to send."
                            }
                        },
                        onExportSvg = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportSvg(context, plot, crownVector, pavilionVector, activeTemplateBitmap)
                                }
                                lastExportedFile = file to "image/svg+xml"
                                statusMessage = "Exported SVG (${file.name}). Tap Share to send."
                            }
                        },
                        onExportPdf = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportPdf(context, plot, crownVector, pavilionVector, activeTemplateBitmap)
                                }
                                lastExportedFile = file to "application/pdf"
                                statusMessage = "Exported Printable PDF (${file.name}). Tap Share to send."
                            }
                        },
                        onSharePdf = {
                            val plot = buildCurrentPlot()
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InclusionPlotterExporter.exportPdf(context, plot, crownVector, pavilionVector, activeTemplateBitmap)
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
            onSelectClassicSideProfile = { cut ->
                val next = InclusionPlotterEngine.templateSelectionFromClassicCut(cut, useSideProfile = true)
                recentTemplates = InclusionPlotterStore.recordRecentTemplate(context, "cut:${cut.id}")
                showTemplatePicker = false
                requestTemplateChange(null, next)
                statusMessage = "Side-Profile Template: ${next.displayLabel}"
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

    if (showLegendDialog) {
        PlottingLegendReferenceDialog(onDismiss = { showLegendDialog = false })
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
                        template.source == PlotTemplateSource.CutLibraryClassic && template.isSideProfileTemplate ->
                            "Classic Pinkish Side-Profile Illustration (Crown, Girdle & Pavilion)"
                        template.source == PlotTemplateSource.CutLibraryClassic ->
                            "Classic Pinkish Multi-View Illustration (Crown, Pavilion & Side Profile)"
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
    onOpenLegend: () -> Unit,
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
                TextButton(onClick = onOpenLegend) { Text("Legend Ref") }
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
    selectedStrokeId: String?,
    multiSelectedSymbolIds: Set<String>,
    multiSelectedStrokeIds: Set<String>,
    activeGroupId: String?,
    toolMode: PlotToolMode,
    manualShapeKind: PlotStrokeKind,
    drawColorRole: PlotSymbolColorRole,
    drawStrokeWidth: Float,
    drawDashed: Boolean,
    showGrid: Boolean,
    zoom: Float,
    pan: Offset,
    isDark: Boolean,
    onTransform: (Float, Offset) -> Unit,
    onPlaceSymbol: (Float, Float) -> Unit,
    onTapSelect: (Float, Float) -> Unit,
    onCommitDrag: (String?, String?, Float, Float) -> Unit,
    onAddStroke: (PlotStrokeKind, List<NormPoint>) -> Unit,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var liveStrokePoints by remember { mutableStateOf<List<NormPoint>>(emptyList()) }
    var draggingSymbolId by remember { mutableStateOf<String?>(null) }
    var draggingStrokeId by remember { mutableStateOf<String?>(null) }
    var dragStartNorm by remember { mutableStateOf<NormPoint?>(null) }
    var dragLiveDelta by remember { mutableStateOf(NormPoint(0f, 0f)) }

    val latestToolMode by rememberUpdatedState(toolMode)
    val latestManualKind by rememberUpdatedState(manualShapeKind)
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)
    val latestSymbols by rememberUpdatedState(symbols)
    val latestStrokes by rememberUpdatedState(strokes)
    val latestSelectedSymId by rememberUpdatedState(selectedSymbolId)
    val latestSelectedStrokeId by rememberUpdatedState(selectedStrokeId)

    fun screenToNorm(pos: Offset): NormPoint? {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return null
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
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

    // Neutral light-paper background preserves true scientific Red/Green/Black colors in BOTH themes!
    val canvasBg = scientificPlotCanvasBg(isDark)
    val facetColor = scientificPlotFacetColor()
    val gridColor = Color.Black.copy(alpha = 0.08f)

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
                    .pointerInput(activeView, toolMode, manualShapeKind) {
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
                                    PlotToolMode.SelectEdit -> onTapSelect(pt.x, pt.y)
                                    PlotToolMode.ManualDraw -> {
                                        if (latestManualKind == PlotStrokeKind.Dot || latestManualKind == PlotStrokeKind.TextNote) {
                                            onAddStroke(latestManualKind, listOf(pt))
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .pointerInput(activeView, toolMode, manualShapeKind) {
                        if (toolMode in setOf(PlotToolMode.SelectEdit, PlotToolMode.Freehand, PlotToolMode.ManualDraw)) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val pt = screenToNorm(start) ?: return@detectDragGestures
                                    if (latestToolMode == PlotToolMode.SelectEdit) {
                                        val hitSym = InclusionPlotterEngine.hitTestSymbol(latestSymbols, activeView, pt.x, pt.y)
                                        val hitStroke = if (hitSym == null) {
                                            InclusionPlotterEngine.hitTestStroke(latestStrokes, activeView, pt.x, pt.y)
                                        } else null
                                        if (hitSym != null) {
                                            draggingSymbolId = hitSym.id
                                            draggingStrokeId = null
                                            onTapSelect(pt.x, pt.y)
                                        } else if (hitStroke != null) {
                                            draggingSymbolId = null
                                            draggingStrokeId = hitStroke.id
                                            onTapSelect(pt.x, pt.y)
                                        } else {
                                            draggingSymbolId = latestSelectedSymId
                                            draggingStrokeId = latestSelectedStrokeId
                                        }
                                        dragStartNorm = pt
                                        dragLiveDelta = NormPoint(0f, 0f)
                                    } else if (latestToolMode == PlotToolMode.Freehand ||
                                        (latestToolMode == PlotToolMode.ManualDraw && latestManualKind !in setOf(PlotStrokeKind.Dot, PlotStrokeKind.TextNote))
                                    ) {
                                        liveStrokePoints = listOf(pt)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = screenToNorm(change.position) ?: return@detectDragGestures
                                    if (latestToolMode == PlotToolMode.SelectEdit) {
                                        val origin = dragStartNorm ?: return@detectDragGestures
                                        if (draggingSymbolId != null || draggingStrokeId != null) {
                                            dragLiveDelta = NormPoint(pt.x - origin.x, pt.y - origin.y)
                                        }
                                    } else {
                                        val kind = if (latestToolMode == PlotToolMode.Freehand) PlotStrokeKind.Freehand else latestManualKind
                                        liveStrokePoints = if (kind in setOf(
                                                PlotStrokeKind.Line,
                                                PlotStrokeKind.DashedLine,
                                                PlotStrokeKind.Circle,
                                                PlotStrokeKind.ParallelLines,
                                                PlotStrokeKind.HatchedArea,
                                            ) && liveStrokePoints.isNotEmpty()
                                        ) {
                                            listOf(liveStrokePoints.first(), pt)
                                        } else {
                                            (liveStrokePoints + pt).takeLast(240)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (latestToolMode == PlotToolMode.SelectEdit) {
                                        if (draggingSymbolId != null || draggingStrokeId != null) {
                                            onCommitDrag(draggingSymbolId, draggingStrokeId, dragLiveDelta.x, dragLiveDelta.y)
                                        }
                                        dragLiveDelta = NormPoint(0f, 0f)
                                        dragStartNorm = null
                                        draggingSymbolId = null
                                        draggingStrokeId = null
                                    } else if (liveStrokePoints.size >= 2) {
                                        val kind = if (latestToolMode == PlotToolMode.Freehand) PlotStrokeKind.Freehand else latestManualKind
                                        onAddStroke(kind, liveStrokePoints)
                                        liveStrokePoints = emptyList()
                                    } else {
                                        liveStrokePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    liveStrokePoints = emptyList()
                                    dragLiveDelta = NormPoint(0f, 0f)
                                    dragStartNorm = null
                                    draggingSymbolId = null
                                    draggingStrokeId = null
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

                val dragGroupId = draggingSymbolId?.let { id -> symbols.firstOrNull { it.id == id }?.groupId }
                    ?: draggingStrokeId?.let { id -> strokes.firstOrNull { it.id == id }?.groupId }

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

                    // Diagram Layer: Classic / Custom Bitmap -> Cut Library Vector -> Built-In Outline
                    if ((template.source == PlotTemplateSource.UserCustomImage || template.source == PlotTemplateSource.CutLibraryClassic) && customBitmap != null) {
                        if (template.source == PlotTemplateSource.CutLibraryClassic) {
                            drawRect(color = Color.White)
                        }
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

                    // Existing saved editable strokes & manual drawings
                    strokes.forEach { st ->
                        val isDragged = st.id == draggingStrokeId || (dragGroupId != null && st.groupId == dragGroupId)
                        val previewStroke = if (isDragged) InclusionPlotterEngine.moveStroke(st, dragLiveDelta.x, dragLiveDelta.y) else st
                        val isSel = st.id == selectedStrokeId || st.id in multiSelectedStrokeIds || (activeGroupId != null && st.groupId == activeGroupId)
                        drawEditableStrokeCompose(previewStroke, isSel, ox, oy, box)
                    }

                    // Active live stroke preview during draw drag
                    if (liveStrokePoints.size >= 2) {
                        val previewKind = if (toolMode == PlotToolMode.Freehand) PlotStrokeKind.Freehand else manualShapeKind
                        val liveSt = UnifiedPlotStroke(
                            id = "_live_",
                            view = activeView,
                            kind = previewKind,
                            colorRole = drawColorRole,
                            strokeWidthNorm = drawStrokeWidth,
                            points = liveStrokePoints,
                            dashed = drawDashed || previewKind == PlotStrokeKind.DashedLine,
                        )
                        drawEditableStrokeCompose(liveSt, isSelected = false, ox = ox, oy = oy, box = box)
                    }

                    // Plotted standard & original symbols (from centralized InclusionPlotSymbolLibrary)
                    symbols.forEach { sym ->
                        val isDragged = sym.id == draggingSymbolId || (dragGroupId != null && sym.groupId == dragGroupId)
                        val previewSym = if (isDragged) {
                            sym.copy(
                                normX = (sym.normX + dragLiveDelta.x).coerceIn(0.02f, 0.98f),
                                normY = (sym.normY + dragLiveDelta.y).coerceIn(0.02f, 0.98f),
                            )
                        } else sym
                        val isSel = sym.id == selectedSymbolId || sym.id in multiSelectedSymbolIds || (activeGroupId != null && sym.groupId == activeGroupId)
                        drawUnifiedSymbolCompose(
                            sym = previewSym,
                            isSelected = isSel,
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
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    "${activeView.label} · ${if (toolMode == PlotToolMode.ManualDraw) manualShapeKind.label else toolMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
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
    val cx = ox + sym.normX * box
    val cy = oy + sym.normY * box
    val r = (box * 0.038f * sym.scale).coerceIn(7f, 48f)
    val baseSw = (1.85.dp.toPx() * sym.scale.coerceIn(0.75f, 1.45f))

    if (isSelected) {
        drawCircle(
            color = Color(0xFF0284C7).copy(alpha = 0.18f),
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
        drawSymbolOpsCompose(
            symbolId = sym.symbolId,
            cx = cx,
            cy = cy,
            r = r,
            baseStrokeWidth = baseSw,
        )
    }
}

@Composable
private fun SelectedSymbolInspectorCard(
    symbol: UnifiedPlottedSymbol,
    onUpdate: (UnifiedPlottedSymbol) -> Unit,
    onDuplicate: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDelete: () -> Unit,
    onDeselect: () -> Unit,
) {
    val def = InclusionPlotterEngine.SYMBOLS_BY_ID[symbol.symbolId]
    var noteDraft by remember(symbol.id) { mutableStateOf(symbol.note) }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SymbolVectorPreviewBox(symbolId = symbol.symbolId, sizeDp = 34.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        "${InclusionPlotterEngine.displayLabelForSymbolId(symbol.symbolId)} (${InclusionPlotterEngine.shortCodeForSymbolId(symbol.symbolId)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${symbol.view.label}${if (symbol.groupId != null) " · Grouped" else ""} · Standard scientific color locked",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDeselect) { Text("Done") }
            }
            ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                OutlinedButton(onClick = { onUpdate(symbol.copy(rotationDeg = ((symbol.rotationDeg - 15f + 540f) % 360f) - 180f)) }) { NoWrapLabel("−15°") }
                OutlinedButton(onClick = { onUpdate(symbol.copy(rotationDeg = ((symbol.rotationDeg + 15f + 540f) % 360f) - 180f)) }) { NoWrapLabel("+15°") }
                OutlinedButton(onClick = { onUpdate(symbol.copy(rotationDeg = 0f)) }) { NoWrapLabel("Reset 0°") }
                OutlinedButton(onClick = onDuplicate) { NoWrapLabel("Duplicate") }
                OutlinedButton(onClick = onBringForward) { NoWrapLabel("Front") }
                OutlinedButton(onClick = onSendBackward) { NoWrapLabel("Back") }
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
            Text("Size: ${(symbol.scale * 100).roundToInt()}% (proportions preserved)", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = symbol.scale,
                onValueChange = { onUpdate(symbol.copy(scale = it)) },
                valueRange = 0.5f..2.6f,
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
                label = { Text("Observation note for ${def?.label ?: "this symbol"}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SelectedStrokeInspectorCard(
    stroke: UnifiedPlotStroke,
    onUpdate: (UnifiedPlotStroke) -> Unit,
    onDuplicate: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDelete: () -> Unit,
    onDeselect: () -> Unit,
) {
    var labelDraft by remember(stroke.id) { mutableStateOf(stroke.label) }
    var noteDraft by remember(stroke.id) { mutableStateOf(stroke.note) }
    var showAdvancedStretch by remember(stroke.id) { mutableStateOf(kotlin.math.abs(stroke.scaleX - stroke.scaleY) > 0.02f) }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Selected ${stroke.kind.label} (${stroke.view.label})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Editable vector object${if (stroke.groupId != null) " · Grouped" else ""} — drag in Select/Edit to move",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDeselect) { Text("Done") }
            }
            ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                listOf(
                    PlotSymbolColorRole.Red to "Red",
                    PlotSymbolColorRole.Green to "Green",
                    PlotSymbolColorRole.Black to "Black",
                    PlotSymbolColorRole.Blue to "Blue",
                ).forEach { (role, lbl) ->
                    FilterChip(
                        selected = stroke.colorRole == role,
                        onClick = { onUpdate(stroke.copy(colorRole = role)) },
                        leadingIcon = {
                            Box(Modifier.size(12.dp).background(roleToComposeColor(role), MaterialTheme.shapes.extraSmall))
                        },
                        label = { NoWrapLabel(lbl) },
                    )
                }
                FilterChip(
                    selected = stroke.dashed || stroke.kind == PlotStrokeKind.DashedLine,
                    onClick = { onUpdate(stroke.copy(dashed = !stroke.dashed)) },
                    label = { NoWrapLabel(if (stroke.dashed) "Dashed" else "Solid") },
                )
            }
            ResponsiveActionRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                OutlinedButton(onClick = { onUpdate(stroke.copy(rotationDeg = ((stroke.rotationDeg - 15f + 540f) % 360f) - 180f)) }) { NoWrapLabel("−15°") }
                OutlinedButton(onClick = { onUpdate(stroke.copy(rotationDeg = ((stroke.rotationDeg + 15f + 540f) % 360f) - 180f)) }) { NoWrapLabel("+15°") }
                OutlinedButton(onClick = { onUpdate(stroke.copy(rotationDeg = 0f, scaleX = 1f, scaleY = 1f)) }) { NoWrapLabel("Reset") }
                OutlinedButton(onClick = onDuplicate) { NoWrapLabel("Duplicate") }
                OutlinedButton(onClick = onBringForward) { NoWrapLabel("Front") }
                OutlinedButton(onClick = onSendBackward) { NoWrapLabel("Back") }
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
            Text("Uniform Resize: ${(((stroke.scaleX + stroke.scaleY) / 2f) * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = ((stroke.scaleX + stroke.scaleY) / 2f).coerceIn(0.4f, 2.5f),
                onValueChange = { s -> onUpdate(stroke.copy(scaleX = s, scaleY = s)) },
                valueRange = 0.4f..2.5f,
            )
            TextButton(onClick = { showAdvancedStretch = !showAdvancedStretch }) {
                Text(if (showAdvancedStretch) "Hide Independent X / Y Scale" else "Advanced: Independent X / Y Scale")
            }
            if (showAdvancedStretch) {
                Text(
                    "Width (X): ${(stroke.scaleX * 100).roundToInt()}% · Height (Y): ${(stroke.scaleY * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = stroke.scaleX.coerceIn(0.4f, 2.5f),
                        onValueChange = { sx -> onUpdate(stroke.copy(scaleX = sx)) },
                        valueRange = 0.4f..2.5f,
                        modifier = Modifier.weight(1f),
                    )
                    Slider(
                        value = stroke.scaleY.coerceIn(0.4f, 2.5f),
                        onValueChange = { sy -> onUpdate(stroke.copy(scaleY = sy)) },
                        valueRange = 0.4f..2.5f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text("Rotation: ${stroke.rotationDeg.roundToInt()}° · Stroke Width: ${(stroke.strokeWidthNorm * 1000).roundToInt()}‰", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Slider(
                    value = stroke.rotationDeg,
                    onValueChange = { onUpdate(stroke.copy(rotationDeg = it)) },
                    valueRange = -180f..180f,
                    modifier = Modifier.weight(1f),
                )
                Slider(
                    value = stroke.strokeWidthNorm,
                    onValueChange = { onUpdate(stroke.copy(strokeWidthNorm = it)) },
                    valueRange = 0.003f..0.020f,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = labelDraft,
                onValueChange = {
                    labelDraft = it
                    onUpdate(stroke.copy(label = it))
                },
                label = { Text(if (stroke.kind == PlotStrokeKind.TextNote) "Text annotation content" else "Optional characteristic label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = noteDraft,
                onValueChange = {
                    noteDraft = it
                    onUpdate(stroke.copy(note = it))
                },
                label = { Text("Notes") },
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
    plottedStrokes: List<UnifiedPlotStroke>,
    nonPlottedSelected: List<String>,
    onSelectSymbolDef: (String) -> Unit,
    onScaleChange: (Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onToggleNonPlotted: (String) -> Unit,
    onOpenLegendDialog: () -> Unit,
) {
    val activeDef = InclusionPlotterEngine.SYMBOLS_BY_ID[activeSymbolDefId]
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val normQ = InclusionPlotterEngine.normalizeSearch(searchQuery)

    val filtered = remember(modeSymbols, normQ) {
        if (normQ.isEmpty()) modeSymbols
        else modeSymbols.filter {
            InclusionPlotterEngine.normalizeSearch(it.label).contains(normQ) ||
                InclusionPlotterEngine.normalizeSearch(it.shortCode).contains(normQ) ||
                InclusionPlotterEngine.normalizeSearch(it.category).contains(normQ)
        }
    }
    val internalSyms = filtered.filter { it.isStandardizedGia && it.category == "Internal" }
    val externalSyms = filtered.filter { it.isStandardizedGia && it.category == "External" }
    val originalSyms = filtered.filter { !it.isStandardizedGia }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Plotting Symbols (${modeSymbols.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onOpenLegendDialog) { NoWrapLabel("Full Legend Ref") }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search symbol name or abbr. (e.g., Cv, IndN, LDH, EF, Metal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (internalSyms.isNotEmpty()) {
                    Text("Internal Characteristics (${internalSyms.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    SymbolPickerChipGroup(internalSyms, activeSymbolDefId, onSelectSymbolDef)
                }
                if (externalSyms.isNotEmpty()) {
                    Text("External Characteristics (${externalSyms.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    SymbolPickerChipGroup(externalSyms, activeSymbolDefId, onSelectSymbolDef)
                }
                if (originalSyms.isNotEmpty()) {
                    Text("Colored Stone / MineralAtlas Original (${originalSyms.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    SymbolPickerChipGroup(originalSyms, activeSymbolDefId, onSelectSymbolDef)
                }

                if (activeDef != null) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SymbolVectorPreviewBox(symbolId = activeDef.id, sizeDp = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${activeDef.label} (${activeDef.shortCode}) · ${activeDef.category}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(activeDef.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("Default Size: ${(defaultScale * 100).roundToInt()}% · Angle: ${defaultRotation.roundToInt()}°", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(value = defaultScale, onValueChange = onScaleChange, valueRange = 0.5f..2.2f, modifier = Modifier.weight(1f))
                    Slider(value = defaultRotation, onValueChange = onRotationChange, valueRange = -180f..180f, modifier = Modifier.weight(1f))
                }
            }
        }

        // Non-Plotted Characteristics (Report Comments) — per GIA DDG-11 p. 20
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Non-Plotted Characteristics (Report Comments)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "These characteristics have NO standard plotting symbols and are recorded as textual report comments (distinct from plotted Laser Drill-hole LDH).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                    InclusionPlotSymbolLibrary.NON_PLOTTED_CHARACTERISTICS.forEach { np ->
                        val selected = np.name in nonPlottedSelected
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleNonPlotted(np.name) },
                            label = { NoWrapLabel(np.name) },
                        )
                    }
                }
            }
        }

        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Active Plot Legend (${plottedSymbols.size} symbols · ${plottedStrokes.size} drawings)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (plottedSymbols.isEmpty() && plottedStrokes.isEmpty() && nonPlottedSelected.isEmpty()) {
                    Text("Tap on the diagram in Place mode to plot characteristics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    plottedSymbols.groupBy { "${it.view.label} · ${it.symbolId}" }.forEach { (_, list) ->
                        val first = list.first()
                        val abbr = InclusionPlotterEngine.shortCodeForSymbolId(first.symbolId)
                        val notes = list.mapNotNull { it.note.takeIf(String::isNotBlank) }.joinToString("; ")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) {
                            SymbolVectorPreviewBox(symbolId = first.symbolId, sizeDp = 24.dp)
                            Text(
                                "${first.view.label} — ${InclusionPlotterEngine.displayLabelForSymbolId(first.symbolId)} ($abbr) ×${list.size}${if (notes.isNotBlank()) " ($notes)" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    if (nonPlottedSelected.isNotEmpty()) {
                        Text(
                            "Report Comments: ${nonPlottedSelected.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymbolPickerChipGroup(
    symbols: List<UnifiedPlotSymbolDef>,
    activeSymbolDefId: String,
    onSelectSymbolDef: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        symbols.forEach { sym ->
            FilterChip(
                selected = sym.id == activeSymbolDefId,
                onClick = { onSelectSymbolDef(sym.id) },
                leadingIcon = { SymbolVectorPreviewBox(symbolId = sym.id, sizeDp = 22.dp) },
                label = {
                    Text(
                        "${sym.label} (${sym.shortCode})",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
            )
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
