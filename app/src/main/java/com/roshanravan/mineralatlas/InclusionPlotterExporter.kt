package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Offline exporter for Unified Gemstone & Diamond Inclusion Plots:
 *  - High-resolution PNG (`Bitmap` + Android `Canvas`)
 *  - Self-contained Vector SVG (delegating to `InclusionPlotterEngine.exportPlotToSvg`)
 *  - Printable A4/Letter PDF (`android.graphics.pdf.PdfDocument`)
 *  - Standard Android Share Sheet via `FileProvider` (zero network permissions!)
 */
internal object InclusionPlotterExporter {
    private const val EXPORT_SUBDIR = "plot_exports"

    private fun exportDir(context: Context): File =
        File(context.cacheDir, EXPORT_SUBDIR).apply { mkdirs() }

    private fun safeFileBase(plot: UnifiedInclusionPlot): String {
        val raw = plot.metadata.stoneRefNumber.ifBlank { plot.metadata.stoneTitle }.ifBlank { "mineralatlas_plot" }
        return raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(36).ifBlank { "mineralatlas_plot" }
    }

    fun exportSvg(
        context: Context,
        plot: UnifiedInclusionPlot,
        crownVector: CutVectorDrawing?,
        pavilionVector: CutVectorDrawing?,
        rasterTemplateBitmap: Bitmap? = null,
    ): File {
        val embeddedUri = if (plot.template.source == PlotTemplateSource.CutLibraryClassic && rasterTemplateBitmap != null) {
            runCatching {
                val baos = java.io.ByteArrayOutputStream()
                rasterTemplateBitmap.compress(Bitmap.CompressFormat.PNG, 92, baos)
                "data:image/png;base64," + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
            }.getOrNull()
        } else null
        val svg = InclusionPlotterEngine.exportPlotToSvg(plot, crownVector, pavilionVector, embeddedUri)
        val file = File(exportDir(context), "${safeFileBase(plot)}_${System.currentTimeMillis()}.svg")
        file.writeText(svg, Charsets.UTF_8)
        return file
    }

    fun exportPng(
        context: Context,
        plot: UnifiedInclusionPlot,
        crownVector: CutVectorDrawing?,
        pavilionVector: CutVectorDrawing?,
        customBitmap: Bitmap?,
    ): File {
        val width = 1600
        val height = 1220
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        renderPlotDocument(canvas, width.toFloat(), height.toFloat(), plot, crownVector, pavilionVector, customBitmap)
        val file = File(exportDir(context), "${safeFileBase(plot)}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        bmp.recycle()
        return file
    }

    fun exportPdf(
        context: Context,
        plot: UnifiedInclusionPlot,
        crownVector: CutVectorDrawing?,
        pavilionVector: CutVectorDrawing?,
        customBitmap: Bitmap?,
    ): File {
        // US Letter Landscape 792 x 612 pt (clean printable sheet)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(792, 612, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.save()
        val scale = 792f / 1600f
        canvas.scale(scale, scale)
        renderPlotDocument(canvas, 1600f, 1220f, plot, crownVector, pavilionVector, customBitmap)
        canvas.restore()
        doc.finishPage(page)

        val file = File(exportDir(context), "${safeFileBase(plot)}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String, title: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Inclusion Plot").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderPlotDocument(
        canvas: Canvas,
        width: Float,
        height: Float,
        plot: UnifiedInclusionPlot,
        crownVector: CutVectorDrawing?,
        pavilionVector: CutVectorDrawing?,
        customBitmap: Bitmap?,
    ) {
        canvas.drawColor(Color.WHITE)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 22f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 19f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 16f
        }

        val m = plot.metadata
        val heading = m.stoneTitle.ifBlank { m.stoneRefNumber.ifBlank { "MineralAtlas Inclusion Plot" } }
        canvas.drawText(heading, 60f, 64f, titlePaint)
        val subLine = listOfNotNull(
            plot.mode.label,
            m.speciesVariety.takeIf(String::isNotBlank),
            m.weightCt.takeIf(String::isNotBlank)?.let { "$it ct" },
            m.measurementsMm.takeIf(String::isNotBlank)?.let { "$it mm" },
            m.examinationDate.takeIf(String::isNotBlank),
        ).joinToString(" · ")
        canvas.drawText(subLine, 60f, 100f, subPaint)
        canvas.drawText(
            "Template: ${plot.template.displayLabel} · Status: ${m.originStatus.label} · Mag: ${m.magnification}",
            60f,
            132f,
            smallPaint,
        )

        val panelSize = 620f
        val panelTop = 185f
        val crownLeft = 110f
        val pavLeft = 870f

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }

        val isSingleClassicExport = plot.template.source == PlotTemplateSource.CutLibraryClassic &&
            customBitmap != null &&
            plot.symbols.none { it.view == PlotViewSide.Pavilion } &&
            plot.strokes.none { it.view == PlotViewSide.Pavilion }

        if (isSingleClassicExport) {
            val singleRect = RectF((width - panelSize) / 2f, panelTop, (width + panelSize) / 2f, panelTop + panelSize)
            val whiteCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(singleRect, 16f, 16f, whiteCardBg)
            canvas.drawRoundRect(singleRect, 16f, 16f, cardBorder)
            val labelText = if (plot.template.isSideProfileTemplate) "CLASSIC SIDE PROFILE" else "CLASSIC MULTI-VIEW"
            canvas.drawText(labelText, singleRect.centerX(), panelTop - 16f, labelPaint)
            drawTemplateLayer(canvas, singleRect, plot.template, crownVector, customBitmap, isPavilion = false)
            drawPlotMarks(canvas, singleRect, plot, PlotViewSide.Crown)
        } else {
            // Crown panel
            val crownRect = RectF(crownLeft, panelTop, crownLeft + panelSize, panelTop + panelSize)
            canvas.drawRoundRect(crownRect, 16f, 16f, cardBg)
            canvas.drawRoundRect(crownRect, 16f, 16f, cardBorder)
            canvas.drawText("CROWN", crownRect.centerX(), panelTop - 16f, labelPaint)
            drawTemplateLayer(canvas, crownRect, plot.template, crownVector, customBitmap, isPavilion = false)
            drawPlotMarks(canvas, crownRect, plot, PlotViewSide.Crown)

            // Pavilion panel
            val pavRect = RectF(pavLeft, panelTop, pavLeft + panelSize, panelTop + panelSize)
            canvas.drawRoundRect(pavRect, 16f, 16f, cardBg)
            canvas.drawRoundRect(pavRect, 16f, 16f, cardBorder)
            canvas.drawText("PAVILION", pavRect.centerX(), panelTop - 16f, labelPaint)
            drawTemplateLayer(canvas, pavRect, plot.template, pavilionVector, customBitmap, isPavilion = true)
            drawPlotMarks(canvas, pavRect, plot, PlotViewSide.Pavilion)
        }

        // Footer metadata & legend
        var y = panelTop + panelSize + 48f
        val legendHeader = Paint(smallPaint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        canvas.drawText(
            "Legend — Red: Internal · Green: External · Red+Green: Cavity/IndN/Knot/LDH · Black: Extra Facet/Metalwork",
            60f,
            y,
            legendHeader,
        )
        y += 32f
        val usedSummary = plot.symbols.groupBy { it.symbolId }.entries.take(10).joinToString("  |  ") { (id, list) ->
            val def = InclusionPlotterEngine.SYMBOLS_BY_ID[id]
            val abbr = def?.shortCode?.let { " ($it)" } ?: " [Legacy]"
            "${InclusionPlotterEngine.displayLabelForSymbolId(id)}$abbr ×${list.size}"
        }.ifBlank { "No standard symbols plotted" }
        canvas.drawText(usedSummary.take(130), 60f, y, smallPaint)
        y += 30f
        if (m.nonPlottedCharacteristics.isNotEmpty()) {
            canvas.drawText("Non-Plotted Report Comments: ${m.nonPlottedCharacteristics.joinToString(", ").take(105)}", 60f, y, smallPaint)
            y += 28f
        }
        val metaRow = buildList {
            if (m.stoneRefNumber.isNotBlank()) add("Ref #: ${m.stoneRefNumber}")
            if (m.observedClarityNote.isNotBlank()) add("Clarity Note: ${m.observedClarityNote}")
            if (m.treatmentObservations.isNotBlank()) add("Treatments: ${m.treatmentObservations}")
            if (m.customReference.isNotBlank()) add("Custom Ref: ${m.customReference}")
        }.joinToString(" · ")
        if (metaRow.isNotBlank()) {
            canvas.drawText(metaRow.take(130), 60f, y, smallPaint)
            y += 30f
        }
        val notesRow = listOf(m.crownObservations, m.pavilionObservations, m.inclusionDescription, m.examinerNotes)
            .filter(String::isNotBlank)
            .joinToString(" | ")
        if (notesRow.isNotBlank()) {
            canvas.drawText("Notes: ${notesRow.take(130)}", 60f, y, smallPaint)
        }
        canvas.drawText(InclusionPlotterEngine.DISCLAIMER_TEXT, 60f, height - 36f, mutedPaint)
    }

    private fun drawTemplateLayer(
        canvas: Canvas,
        rect: RectF,
        template: PlotTemplateSelection,
        vector: CutVectorDrawing?,
        customBitmap: Bitmap?,
        isPavilion: Boolean,
    ) {
        if ((template.source == PlotTemplateSource.UserCustomImage || template.source == PlotTemplateSource.CutLibraryClassic) && customBitmap != null) {
            val pad = 18f
            val innerW = rect.width() - pad * 2f
            val innerH = rect.height() - pad * 2f
            val sc = min(innerW / customBitmap.width.toFloat(), innerH / customBitmap.height.toFloat())
            val dw = customBitmap.width * sc
            val dh = customBitmap.height * sc
            val dst = RectF(
                rect.centerX() - dw / 2f,
                rect.centerY() - dh / 2f,
                rect.centerX() + dw / 2f,
                rect.centerY() + dh / 2f,
            )
            canvas.drawBitmap(customBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            return
        }

        if (vector != null) {
            val pad = 22f
            val innerW = rect.width() - pad * 2f
            val innerH = rect.height() - pad * 2f
            val sc = min(innerW / vector.aspectWidth, innerH / vector.aspectHeight)
            val dw = vector.aspectWidth * sc
            val dh = vector.aspectHeight * sc
            val ox = rect.left + (rect.width() - dw) / 2f
            val oy = rect.top + (rect.height() - dh) / 2f
            val solid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E3A5F")
                style = Paint.Style.STROKE
                strokeWidth = 2.1f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val dashed = Paint(solid).apply { pathEffect = DashPathEffect(floatArrayOf(10f, 7f), 0f) }
            val dotted = Paint(solid).apply { pathEffect = DashPathEffect(floatArrayOf(3f, 5f), 0f) }

            vector.polylines.forEach { poly ->
                val pts = poly.points
                if (pts.size < 4) return@forEach
                val path = Path().apply {
                    moveTo(ox + pts[0] * dw, oy + pts[1] * dh)
                    var i = 2
                    while (i + 1 < pts.size) {
                        lineTo(ox + pts[i] * dw, oy + pts[i + 1] * dh)
                        i += 2
                    }
                }
                val p = when (poly.style) {
                    1 -> dashed
                    2 -> dotted
                    else -> solid
                }
                canvas.drawPath(path, p)
            }
            return
        }

        // Built-in public outline template fallback
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A5F")
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        val fine = Paint(stroke).apply {
            strokeWidth = 1.6f
            alpha = 180
        }
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = rect.width() * 0.42f

        when (template.builtInId) {
            "round_brilliant", "old_european" -> {
                val tr = if (template.builtInId == "old_european") r * 0.44f else r * 0.56f
                canvas.drawCircle(cx, cy, r, stroke)
                if (!isPavilion) {
                    val oct = Path().apply {
                        for (i in 0 until 8) {
                            val a = i * PI / 4.0 + PI / 8.0
                            val x = cx + (cos(a) * tr).toFloat()
                            val y = cy + (sin(a) * tr).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    canvas.drawPath(oct, fine)
                }
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    val innerR = if (isPavilion) (if (template.builtInId == "old_european") r * 0.08f else 0f) else tr * 0.92f
                    canvas.drawLine(
                        cx + (cos(a) * innerR).toFloat(),
                        cy + (sin(a) * innerR).toFloat(),
                        cx + (cos(a) * r).toFloat(),
                        cy + (sin(a) * r).toFloat(),
                        fine,
                    )
                }
            }
            "oval", "cabochon" -> {
                val rx = r * 0.74f
                val ry = r * 0.95f
                canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), stroke)
                if (template.builtInId == "oval") {
                    canvas.drawOval(RectF(cx - rx * 0.56f, cy - ry * 0.56f, cx + rx * 0.56f, cy + ry * 0.56f), fine)
                }
            }
            "emerald", "radiant", "asscher" -> {
                val rx = if (template.builtInId == "asscher") r * 0.88f else r * 0.72f
                val ry = r * 0.94f
                val c = rx * 0.24f
                fun octPath(sx: Float, sy: Float, cut: Float) = Path().apply {
                    moveTo(cx - sx + cut, cy - sy)
                    lineTo(cx + sx - cut, cy - sy)
                    lineTo(cx + sx, cy - sy + cut)
                    lineTo(cx + sx, cy + sy - cut)
                    lineTo(cx + sx - cut, cy + sy)
                    lineTo(cx - sx + cut, cy + sy)
                    lineTo(cx - sx, cy + sy - cut)
                    lineTo(cx - sx, cy - sy + cut)
                    close()
                }
                canvas.drawPath(octPath(rx, ry, c), stroke)
                canvas.drawPath(octPath(rx * 0.62f, ry * 0.62f, c * 0.62f), fine)
            }
            "cushion", "old_mine", "princess" -> {
                val rx = r * 0.84f
                val ry = r * 0.88f
                val corner = if (template.builtInId == "princess") 4f else rx * 0.34f
                canvas.drawRoundRect(RectF(cx - rx, cy - ry, cx + rx, cy + ry), corner, corner, stroke)
                canvas.drawRoundRect(
                    RectF(cx - rx * 0.56f, cy - ry * 0.56f, cx + rx * 0.56f, cy + ry * 0.56f),
                    corner * 0.5f,
                    corner * 0.5f,
                    fine,
                )
            }
            "trillion" -> {
                val tri = Path().apply {
                    moveTo(cx, cy - r * 0.92f)
                    lineTo(cx + r * 0.90f, cy + r * 0.72f)
                    lineTo(cx - r * 0.90f, cy + r * 0.72f)
                    close()
                }
                canvas.drawPath(tri, stroke)
            }
            else -> {
                val path = Path().apply {
                    when (template.builtInId) {
                        "marquise" -> {
                            moveTo(cx, cy - r)
                            quadTo(cx + r * 0.8f, cy, cx, cy + r)
                            quadTo(cx - r * 0.8f, cy, cx, cy - r)
                        }
                        "heart" -> {
                            moveTo(cx, cy + r * 0.88f)
                            cubicTo(cx - r * 1.05f, cy + r * 0.25f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.35f)
                            cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.05f, cy + r * 0.25f, cx, cy + r * 0.88f)
                        }
                        else -> {
                            moveTo(cx, cy - r * 0.96f)
                            cubicTo(cx + r * 0.45f, cy - r * 0.25f, cx + r * 0.85f, cy + r * 0.85f, cx, cy + r * 0.92f)
                            cubicTo(cx - r * 0.85f, cy + r * 0.85f, cx - r * 0.45f, cy - r * 0.25f, cx, cy - r * 0.96f)
                        }
                    }
                    close()
                }
                canvas.drawPath(path, stroke)
            }
        }
    }

    private fun drawPlotMarks(
        canvas: Canvas,
        rect: RectF,
        plot: UnifiedInclusionPlot,
        side: PlotViewSide,
    ) {
        fun roleColor(role: PlotSymbolColorRole): Int = PlotInk.fromColorRole(role).argb

        // Strokes & Manual Drawing Objects (with rotation, scaling, dashed, shapes, text)
        plot.strokes.filter { it.view == side }.forEach { st ->
            val pts = st.transformedPoints()
            if (pts.isEmpty()) return@forEach
            val swPx = (st.strokeWidthNorm * rect.width()).coerceIn(2f, 18f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = roleColor(st.colorRole)
                style = Paint.Style.STROKE
                strokeWidth = swPx
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                if (st.dashed || st.kind == PlotStrokeKind.DashedLine) {
                    pathEffect = DashPathEffect(floatArrayOf(swPx * 3.2f, swPx * 2.2f), 0f)
                }
            }
            when (st.kind) {
                PlotStrokeKind.Dot -> {
                    val p = pts.first()
                    val fillP = Paint(paint).apply { style = Paint.Style.FILL; pathEffect = null }
                    canvas.drawCircle(rect.left + p.x * rect.width(), rect.top + p.y * rect.height(), (swPx * 1.15f).coerceAtLeast(3.5f), fillP)
                }
                PlotStrokeKind.TextNote -> {
                    val p = pts.first()
                    val txt = st.label.ifBlank { st.note }.ifBlank { "Note" }
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = roleColor(st.colorRole)
                        textSize = (20f * ((st.scaleX + st.scaleY) / 2f)).coerceIn(13f, 44f)
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val cx = rect.left + p.x * rect.width()
                    val cy = rect.top + p.y * rect.height()
                    canvas.save()
                    canvas.rotate(st.rotationDeg, cx, cy)
                    canvas.drawText(txt, cx, cy, tp)
                    canvas.restore()
                }
                PlotStrokeKind.Line, PlotStrokeKind.DashedLine -> {
                    if (pts.size < 2) return@forEach
                    val a = pts.first()
                    val b = pts.last()
                    canvas.drawLine(
                        rect.left + a.x * rect.width(),
                        rect.top + a.y * rect.height(),
                        rect.left + b.x * rect.width(),
                        rect.top + b.y * rect.height(),
                        paint,
                    )
                }
                PlotStrokeKind.Curve -> {
                    if (pts.size < 2) return@forEach
                    val a = pts.first()
                    val b = pts.last()
                    val mid = pts[pts.size / 2]
                    val path = Path().apply {
                        moveTo(rect.left + a.x * rect.width(), rect.top + a.y * rect.height())
                        quadTo(
                            rect.left + mid.x * rect.width(),
                            rect.top + mid.y * rect.height(),
                            rect.left + b.x * rect.width(),
                            rect.top + b.y * rect.height(),
                        )
                    }
                    canvas.drawPath(path, paint)
                }
                PlotStrokeKind.Circle -> {
                    if (st.points.size < 2) return@forEach
                    val a = st.points.first()
                    val b = st.points.last()
                    val cx = rect.left + ((a.x + b.x) / 2f) * rect.width()
                    val cy = rect.top + ((a.y + b.y) / 2f) * rect.height()
                    val rx = (kotlin.math.abs(b.x - a.x) / 2f * st.scaleX * rect.width()).coerceAtLeast(5f)
                    val ry = (kotlin.math.abs(b.y - a.y) / 2f * st.scaleY * rect.height()).coerceAtLeast(5f)
                    canvas.save()
                    canvas.rotate(st.rotationDeg, cx, cy)
                    canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
                    canvas.restore()
                }
                PlotStrokeKind.Polygon -> {
                    if (pts.size < 2) return@forEach
                    val path = Path().apply {
                        pts.forEachIndexed { idx, pt ->
                            val px = rect.left + pt.x * rect.width()
                            val py = rect.top + pt.y * rect.height()
                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
                PlotStrokeKind.ParallelLines -> {
                    if (pts.size < 2) return@forEach
                    val a = pts.first()
                    val b = pts.last()
                    val ax = rect.left + a.x * rect.width()
                    val ay = rect.top + a.y * rect.height()
                    val bx = rect.left + b.x * rect.width()
                    val by = rect.top + b.y * rect.height()
                    val len = kotlin.math.hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -(by - ay) / len
                    val ny = (bx - ax) / len
                    val gap = (swPx * 2.6f).coerceIn(6f, 18f)
                    for (k in -1..1) {
                        val off = k * gap
                        canvas.drawLine(ax + nx * off, ay + ny * off, bx + nx * off, by + ny * off, paint)
                    }
                }
                PlotStrokeKind.HatchedArea -> {
                    if (st.points.size < 2) return@forEach
                    val a = st.points.first()
                    val b = st.points.last()
                    val cx = rect.left + ((a.x + b.x) / 2f) * rect.width()
                    val cy = rect.top + ((a.y + b.y) / 2f) * rect.height()
                    val rx = (kotlin.math.abs(b.x - a.x) / 2f * st.scaleX * rect.width()).coerceAtLeast(8f)
                    val ry = (kotlin.math.abs(b.y - a.y) / 2f * st.scaleY * rect.height()).coerceAtLeast(8f)
                    canvas.save()
                    canvas.translate(cx, cy)
                    canvas.rotate(st.rotationDeg)
                    canvas.drawOval(RectF(-rx, -ry, rx, ry), paint)
                    val hatchP = Paint(paint).apply { strokeWidth = swPx * 0.8f; pathEffect = null }
                    for (k in -2..2) {
                        val yOff = (k / 3.0f) * ry * 0.85f
                        val halfW = rx * kotlin.math.sqrt((1f - (yOff / ry) * (yOff / ry)).coerceAtLeast(0f)) * 0.9f
                        canvas.drawLine(-halfW, yOff + ry * 0.18f, halfW, yOff - ry * 0.18f, hatchP)
                    }
                    canvas.restore()
                }
                PlotStrokeKind.Freehand -> {
                    if (pts.size < 2) return@forEach
                    val path = Path().apply {
                        pts.forEachIndexed { idx, pt ->
                            val px = rect.left + pt.x * rect.width()
                            val py = rect.top + pt.y * rect.height()
                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        // Standard & Original Symbols rendered directly from centralized InclusionPlotSymbolLibrary
        plot.symbols.filter { it.view == side }.forEach { sym ->
            val cx = rect.left + sym.normX * rect.width()
            val cy = rect.top + sym.normY * rect.height()
            val r = 18.5f * sym.scale
            val baseSw = (2.6f * sym.scale.coerceIn(0.75f, 1.5f))

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(sym.rotationDeg)
            drawSymbolOpsAndroidCanvas(canvas, sym.symbolId, r, baseSw)
            canvas.restore()
        }
    }

    internal fun drawSymbolOpsAndroidCanvas(
        canvas: Canvas,
        symbolId: String,
        r: Float,
        baseStrokeWidth: Float,
    ) {
        InclusionPlotSymbolLibrary.opsFor(symbolId).forEach { op ->
            when (op) {
                is SymbolVectorOp.Dot -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.ink.argb
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(op.cx * r, op.cy * r, (op.radius * r).coerceAtLeast(1.2f), p)
                }
                is SymbolVectorOp.Line -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.ink.argb
                        style = Paint.Style.STROKE
                        strokeWidth = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.4f)
                        strokeCap = Paint.Cap.ROUND
                        op.dashNorm?.let { d ->
                            pathEffect = DashPathEffect(d.map { (it * r).coerceAtLeast(1.5f) }.toFloatArray(), 0f)
                        }
                    }
                    canvas.drawLine(op.x1 * r, op.y1 * r, op.x2 * r, op.y2 * r, p)
                }
                is SymbolVectorOp.Polyline -> {
                    if (op.points.size < 2) return@forEach
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.ink.argb
                        style = Paint.Style.STROKE
                        strokeWidth = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.4f)
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        op.dashNorm?.let { d ->
                            pathEffect = DashPathEffect(d.map { (it * r).coerceAtLeast(1.5f) }.toFloatArray(), 0f)
                        }
                    }
                    val path = Path().apply {
                        op.points.forEachIndexed { i, pt ->
                            if (i == 0) moveTo(pt.x * r, pt.y * r) else lineTo(pt.x * r, pt.y * r)
                        }
                        if (op.closed) close()
                    }
                    canvas.drawPath(path, p)
                }
                is SymbolVectorOp.CubicPath -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.ink.argb
                        style = Paint.Style.STROKE
                        strokeWidth = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.4f)
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        op.dashNorm?.let { d ->
                            pathEffect = DashPathEffect(d.map { (it * r).coerceAtLeast(1.5f) }.toFloatArray(), 0f)
                        }
                    }
                    val path = Path().apply {
                        moveTo(op.startX * r, op.startY * r)
                        op.segments.forEach { seg ->
                            cubicTo(seg.c1x * r, seg.c1y * r, seg.c2x * r, seg.c2y * r, seg.x * r, seg.y * r)
                        }
                        if (op.closed) close()
                    }
                    canvas.drawPath(path, p)
                }
                is SymbolVectorOp.Ellipse -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.ink.argb
                        style = if (op.fill) Paint.Style.FILL else Paint.Style.STROKE
                        strokeWidth = (baseStrokeWidth * op.strokeFactor).coerceAtLeast(1.4f)
                        strokeCap = Paint.Cap.ROUND
                        op.dashNorm?.let { d ->
                            pathEffect = DashPathEffect(d.map { (it * r).coerceAtLeast(1.5f) }.toFloatArray(), 0f)
                        }
                    }
                    canvas.drawOval(
                        RectF((op.cx - op.rx) * r, (op.cy - op.ry) * r, (op.cx + op.rx) * r, (op.cy + op.ry) * r),
                        p,
                    )
                }
            }
        }
    }
}
