package com.roshanravan.mineralatlas

import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

internal fun plotInkComposeColor(ink: PlotInk): Color = Color(ink.argb)

internal fun roleToComposeColor(role: PlotSymbolColorRole): Color =
    plotInkComposeColor(PlotInk.fromColorRole(role))

/**
 * Neutral scientific plotting sheet background so Red (#CD0D40), Green (#00A786),
 * and Black (#1A1A1A) symbols ALWAYS retain their true scientific color classification
 * and contrast in both Light and Dark themes.
 */
internal fun scientificPlotCanvasBg(isDark: Boolean): Color =
    if (isDark) Color(0xFFECEFF4) else Color(0xFFFAFBFD)

internal fun scientificPlotFacetColor(): Color = Color(0xFF1E3A5F)

/**
 * Renders any symbol from `InclusionPlotSymbolLibrary` centered at `(cx, cy)` with radius `r`.
 * Used identically by the Symbol Picker, Reference Legend, and Interactive Plotting Canvas.
 */
internal fun DrawScope.drawSymbolOpsCompose(
    symbolId: String,
    cx: Float,
    cy: Float,
    r: Float,
    baseStrokeWidth: Float,
) {
    InclusionPlotSymbolLibrary.opsFor(symbolId).forEach { op ->
        val col = plotInkComposeColor(op.ink)
        when (op) {
            is SymbolVectorOp.Dot -> {
                drawCircle(
                    color = col,
                    radius = (op.radius * r).coerceAtLeast(1.1f),
                    center = Offset(cx + op.cx * r, cy + op.cy * r),
                )
            }
            is SymbolVectorOp.Line -> {
                val sw = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.3f)
                val pe = op.dashNorm?.let { d ->
                    PathEffect.dashPathEffect(d.map { (it * r).coerceAtLeast(1.4f) }.toFloatArray())
                }
                drawLine(
                    color = col,
                    start = Offset(cx + op.x1 * r, cy + op.y1 * r),
                    end = Offset(cx + op.x2 * r, cy + op.y2 * r),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                    pathEffect = pe,
                )
            }
            is SymbolVectorOp.Polyline -> {
                if (op.points.size < 2) return@forEach
                val sw = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.3f)
                val pe = op.dashNorm?.let { d ->
                    PathEffect.dashPathEffect(d.map { (it * r).coerceAtLeast(1.4f) }.toFloatArray())
                }
                val path = Path().apply {
                    op.points.forEachIndexed { i, pt ->
                        val px = cx + pt.x * r
                        val py = cy + pt.y * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    if (op.closed) close()
                }
                drawPath(
                    path = path,
                    color = col,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe),
                )
            }
            is SymbolVectorOp.CubicPath -> {
                val sw = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.3f)
                val pe = op.dashNorm?.let { d ->
                    PathEffect.dashPathEffect(d.map { (it * r).coerceAtLeast(1.4f) }.toFloatArray())
                }
                val path = Path().apply {
                    moveTo(cx + op.startX * r, cy + op.startY * r)
                    op.segments.forEach { seg ->
                        cubicTo(
                            cx + seg.c1x * r, cy + seg.c1y * r,
                            cx + seg.c2x * r, cy + seg.c2y * r,
                            cx + seg.x * r, cy + seg.y * r,
                        )
                    }
                    if (op.closed) close()
                }
                drawPath(
                    path = path,
                    color = col,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe),
                )
            }
            is SymbolVectorOp.Ellipse -> {
                val sw = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.3f)
                val pe = op.dashNorm?.let { d ->
                    PathEffect.dashPathEffect(d.map { (it * r).coerceAtLeast(1.4f) }.toFloatArray())
                }
                val tl = Offset(cx + (op.cx - op.rx) * r, cy + (op.cy - op.ry) * r)
                val sz = Size(op.rx * 2f * r, op.ry * 2f * r)
                if (op.fill) {
                    drawOval(color = col, topLeft = tl, size = sz)
                } else {
                    drawOval(
                        color = col,
                        topLeft = tl,
                        size = sz,
                        style = Stroke(width = sw, cap = StrokeCap.Round, pathEffect = pe),
                    )
                }
            }
        }
    }
}

/**
 * Renders any editable Freehand or Manual Drawing object on Jetpack Compose Canvas,
 * honoring rotation, non-uniform scaling, dashed line style, shapes, text, and selection halo.
 */
internal fun DrawScope.drawEditableStrokeCompose(
    stroke: UnifiedPlotStroke,
    isSelected: Boolean,
    ox: Float,
    oy: Float,
    box: Float,
) {
    val pts = stroke.transformedPoints()
    if (pts.isEmpty()) return
    val col = roleToComposeColor(stroke.colorRole)
    val sw = (stroke.strokeWidthNorm * box).coerceIn(1.8f, 16f)
    val pe = if (stroke.dashed || stroke.kind == PlotStrokeKind.DashedLine) {
        PathEffect.dashPathEffect(floatArrayOf(sw * 3.2f, sw * 2.2f))
    } else null

    if (isSelected) {
        val minX = ox + pts.minOf { it.x } * box - 8f
        val maxX = ox + pts.maxOf { it.x } * box + 8f
        val minY = oy + pts.minOf { it.y } * box - 8f
        val maxY = oy + pts.maxOf { it.y } * box + 8f
        drawRect(
            color = Color(0xFF0284C7).copy(alpha = 0.14f),
            topLeft = Offset(minX, minY),
            size = Size((maxX - minX).coerceAtLeast(22f), (maxY - minY).coerceAtLeast(22f)),
        )
        drawRect(
            color = Color(0xFF0284C7),
            topLeft = Offset(minX, minY),
            size = Size((maxX - minX).coerceAtLeast(22f), (maxY - minY).coerceAtLeast(22f)),
            style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
        )
    }

    when (stroke.kind) {
        PlotStrokeKind.Dot -> {
            val p = pts.first()
            drawCircle(
                color = col,
                radius = (sw * 1.15f).coerceAtLeast(3.5f),
                center = Offset(ox + p.x * box, oy + p.y * box),
            )
        }
        PlotStrokeKind.TextNote -> {
            val p = pts.first()
            val cx = ox + p.x * box
            val cy = oy + p.y * box
            val txt = stroke.label.ifBlank { stroke.note }.ifBlank { "Note" }
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = PlotInk.fromColorRole(stroke.colorRole).argb
                textSize = (13.dp.toPx() * ((stroke.scaleX + stroke.scaleY) / 2f)).coerceIn(10f, 44f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            rotate(degrees = stroke.rotationDeg, pivot = Offset(cx, cy)) {
                drawContext.canvas.nativeCanvas.drawText(txt, cx, cy, paint)
            }
        }
        PlotStrokeKind.Line, PlotStrokeKind.DashedLine -> {
            if (pts.size < 2) return
            val a = pts.first()
            val b = pts.last()
            drawLine(
                color = col,
                start = Offset(ox + a.x * box, oy + a.y * box),
                end = Offset(ox + b.x * box, oy + b.y * box),
                strokeWidth = sw,
                cap = StrokeCap.Round,
                pathEffect = pe,
            )
        }
        PlotStrokeKind.Curve -> {
            if (pts.size < 2) return
            val a = pts.first()
            val b = pts.last()
            val mid = pts[pts.size / 2]
            val p = Path().apply {
                moveTo(ox + a.x * box, oy + a.y * box)
                quadraticTo(ox + mid.x * box, oy + mid.y * box, ox + b.x * box, oy + b.y * box)
            }
            drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe))
        }
        PlotStrokeKind.Circle -> {
            if (stroke.points.size < 2) return
            val a = stroke.points.first()
            val b = stroke.points.last()
            val cx = ox + ((a.x + b.x) / 2f) * box
            val cy = oy + ((a.y + b.y) / 2f) * box
            val rx = (abs(b.x - a.x) / 2f * stroke.scaleX * box).coerceAtLeast(4f)
            val ry = (abs(b.y - a.y) / 2f * stroke.scaleY * box).coerceAtLeast(4f)
            rotate(degrees = stroke.rotationDeg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = col,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(sw, cap = StrokeCap.Round, pathEffect = pe),
                )
            }
        }
        PlotStrokeKind.Polygon -> {
            if (pts.size < 2) return
            val p = Path().apply {
                pts.forEachIndexed { idx, pt ->
                    val px = ox + pt.x * box
                    val py = oy + pt.y * box
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe))
        }
        PlotStrokeKind.ParallelLines -> {
            if (pts.size < 2) return
            val a = pts.first()
            val b = pts.last()
            val ax = ox + a.x * box
            val ay = oy + a.y * box
            val bx = ox + b.x * box
            val by = oy + b.y * box
            val len = hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat().coerceAtLeast(1f)
            val nx = -(by - ay) / len
            val ny = (bx - ax) / len
            val gap = (sw * 2.6f).coerceIn(4f, 14f)
            for (k in -1..1) {
                val off = k * gap
                drawLine(
                    color = col,
                    start = Offset(ax + nx * off, ay + ny * off),
                    end = Offset(bx + nx * off, by + ny * off),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                    pathEffect = pe,
                )
            }
        }
        PlotStrokeKind.HatchedArea -> {
            if (stroke.points.size < 2) return
            val a = stroke.points.first()
            val b = stroke.points.last()
            val cx = ox + ((a.x + b.x) / 2f) * box
            val cy = oy + ((a.y + b.y) / 2f) * box
            val rx = (abs(b.x - a.x) / 2f * stroke.scaleX * box).coerceAtLeast(6f)
            val ry = (abs(b.y - a.y) / 2f * stroke.scaleY * box).coerceAtLeast(6f)
            rotate(degrees = stroke.rotationDeg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = col,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
                for (k in -2..2) {
                    val yOff = (k / 3.0f) * ry * 0.85f
                    val halfW = rx * sqrt((1f - (yOff / ry) * (yOff / ry)).coerceAtLeast(0f)) * 0.9f
                    drawLine(
                        color = col,
                        start = Offset(cx - halfW, cy + yOff + ry * 0.18f),
                        end = Offset(cx + halfW, cy + yOff - ry * 0.18f),
                        strokeWidth = (sw * 0.8f).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        PlotStrokeKind.Freehand -> {
            if (pts.size < 2) return
            val p = Path().apply {
                pts.forEachIndexed { idx, pt ->
                    val px = ox + pt.x * box
                    val py = oy + pt.y * box
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pe))
        }
    }
}

/**
 * Crisp neutral-backed vector preview badge used inside the Symbol Picker, Selected Inspector,
 * and Reference Plotting Legend so every symbol matches the canvas 1-to-1.
 */
@Composable
internal fun SymbolVectorPreviewBox(
    symbolId: String,
    sizeDp: Dp = 30.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(sizeDp),
        shape = MaterialTheme.shapes.extraSmall,
        color = Color(0xFFFAFBFD),
        border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
    ) {
        Canvas(Modifier.fillMaxSize().padding(3.dp)) {
            val r = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(4f)
            drawSymbolOpsCompose(
                symbolId = symbolId,
                cx = size.width / 2f,
                cy = size.height / 2f,
                r = r,
                baseStrokeWidth = (r * 0.17f).coerceIn(1.3f, 2.8f),
            )
        }
    }
}

/**
 * Complete offline Plotting Legend Reference Dialog covering all 15 Internal Characteristics,
 * 11 External Characteristics, color conventions, plotting rules, and 5 non-plotted characteristics.
 */
@Composable
internal fun PlottingLegendReferenceDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Diamond Clarity Plotting Legend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "26 Standard Representations (15 Internal · 11 External)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Color Conventions", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("• Red (#CD0D40): Internal characteristics", style = MaterialTheme.typography.bodySmall)
                            Text("• Red + Green: Cavity, Indented Natural, Knot, Laser Drill-hole", style = MaterialTheme.typography.bodySmall)
                            Text("• Green (#00A786): External characteristics (blemishes)", style = MaterialTheme.typography.bodySmall)
                            Text("• Black (#1A1A1A): Extra Facet (EF) & dashed Metalwork (Metal)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Text("INTERNAL CHARACTERISTICS (15)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                }
                items(InclusionPlotterEngine.STANDARD_INTERNAL_SYMBOLS, key = { it.id }) { sym ->
                    LegendSymbolRow(sym)
                }
                item {
                    Text("EXTERNAL CHARACTERISTICS (11)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
                items(InclusionPlotterEngine.STANDARD_EXTERNAL_SYMBOLS, key = { it.id }) { sym ->
                    LegendSymbolRow(sym)
                }
                item {
                    Text("CHARACTERISTICS WITHOUT PLOTTING SYMBOLS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
                items(InclusionPlotSymbolLibrary.NON_PLOTTED_CHARACTERISTICS, key = { it.id }) { np ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text("• ${np.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(np.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Text(
                        InclusionPlotSymbolLibrary.PLOTTING_NOTES_TEXT,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        InclusionPlotSymbolLibrary.REFERENCE_ATTRIBUTION,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun LegendSymbolRow(sym: UnifiedPlotSymbolDef) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SymbolVectorPreviewBox(symbolId = sym.id, sizeDp = 34.dp)
        Column(Modifier.weight(1f)) {
            Text(
                "${sym.label} (${sym.shortCode})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                sym.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
