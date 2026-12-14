package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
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
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Offline printable PDF & plain-text report exporter for Diamond Recut & Yield Planner.
 * Includes original measurements, selected scenario, target proportions, idealized 2D meridional
 * geometry diagram, dual weight & yield estimates, commercial threshold analysis, financial
 * analysis, qualitative examination observations, scientific limitations, and references.
 */
internal object DiamondRecutExporter {
    private const val SUBDIR = "recut_exports"

    fun formatTextReport(
        stoneLabel: String,
        mode: RecutInputMode,
        geom: RecutGeometryAnalysis,
        scenario: RecutScenarioEvaluation,
        threshold: RecutThresholdAnalysis?,
        financial: RecutFinancialResult?,
        observations: List<RecutExamObservation>,
        notes: String,
    ): String = buildString {
        appendLine("MineralAtlas — Diamond Recut & Yield Planner Report (Round Brilliant)")
        appendLine("Specimen: ${stoneLabel.ifBlank { "Untitled Round Diamond" }} · Mode: ${mode.label}")
        if (geom.valid && geom.dAvgMm != null) {
            appendLine(
                String.format(
                    Locale.US,
                    "Measured Geometry [CALCULATED]: Avg D = %.2f mm · OOR = %.2f%% · Depth = %.2f%% · GIA Ratio = %.2f",
                    geom.dAvgMm, geom.outOfRoundPct ?: 0.0, geom.measuredDepthPct ?: 0.0, geom.giaWeightRatio ?: 0.0,
                )
            )
        }
        appendLine("Selected Scenario: ${scenario.displayName} [${scenario.classification.label}]")
        if (scenario.classification == RecutResultClass.MODELED_ESTIMATE) {
            val sp = scenario.targetSpec
            if (sp != null) {
                appendLine(
                    String.format(
                        Locale.US,
                        "Target Proportions: Table %.1f%% · Crown %.1f° · Pavilion %.1f° · Girdle %.1f%% · Culet %.1f%%",
                        sp.tablePct, sp.crownAngleDeg, sp.pavilionAngleDeg, sp.girdlePct, sp.culetPct,
                    )
                )
            }
            appendLine(
                String.format(
                    Locale.US,
                    "Modeled Yield: Max D = %.2f mm · Depth = %.2f mm · Calibrated Wt = %.3f ct (%.1f%%) · Density-Based 57-Facet Wt = %.3f ct · Loss = %.3f ct",
                    scenario.maxModeledDiameterMm ?: 0.0,
                    scenario.modeledFinishedDepthMm ?: 0.0,
                    scenario.calibratedModeledWeightCt ?: 0.0,
                    scenario.retentionPct ?: 0.0,
                    scenario.rawDensityBasedWeightCt ?: 0.0,
                    scenario.estimatedMaterialLossCt ?: 0.0,
                )
            )
            scenario.sensitivityRange?.let { sr ->
                appendLine(
                    String.format(
                        Locale.US,
                        "%s: %.3f – %.3f ct (D: %.2f – %.2f mm)",
                        sr.label, sr.lowWeightCt, sr.highWeightCt, sr.lowDiameterMm, sr.highDiameterMm,
                    )
                )
            }
        } else {
            appendLine("Reason: ${scenario.reasonIfCannotDetermine.orEmpty()}")
        }
        threshold?.let {
            appendLine("Commercial Weight Threshold (${String.format(Locale.US, "%.2f", it.thresholdCt)} ct): ${it.summary}")
        }
        if (financial != null && financial.classification == RecutResultClass.CALCULATED) {
            appendLine(
                "Financial Analysis [${financial.pricingSourceNote}]: Orig = $${financial.originalMarketValueUsd} · " +
                    "Finished = $${financial.expectedFinishedMarketValueUsd} · Expenses = $${financial.totalExpensesUsd} · " +
                    "Net Market Improvement = $${financial.netMarketImprovementUsd} · Break-Even $/ct = $${financial.breakEvenFinishedPricePerCtUsd} · " +
                    "Break-Even Wt = ${financial.breakEvenFinishedWeightCt} ct"
            )
            financial.tradingProfitVsAcquisitionUsd?.let { appendLine("Trading Profit vs Acquisition Cost: $$it") }
        }
        if (observations.isNotEmpty()) {
            appendLine("Qualitative Examination Observations (Non-Numerical): ${observations.joinToString("; ") { it.label }}")
        }
        if (notes.isNotBlank()) appendLine("Notes: $notes")
        appendLine("Limitations: ${RecutEngineConstants.EMPIRICAL_LIMITATION_NOTICE}")
        appendLine(RecutEngineConstants.MODEL_NOT_3D_SCAN_NOTICE)
        appendLine("References: GIA Diamonds & Diamond Grading (DDG-17); Moses et al. (2004) G&G; Carmona (1998) G&G; MineralAtlas 57-facet solid-geometry audit.")
    }.trim()

    fun exportPdf(
        context: Context,
        stoneLabel: String,
        mode: RecutInputMode,
        geom: RecutGeometryAnalysis,
        scenario: RecutScenarioEvaluation,
        threshold: RecutThresholdAnalysis?,
        financial: RecutFinancialResult?,
        observations: List<RecutExamObservation>,
        notes: String,
    ): File {
        val doc = PdfDocument()
        // US Letter Portrait 612 x 792 pt
        val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        renderPdfPage(c, stoneLabel, mode, geom, scenario, threshold, financial, observations, notes)
        doc.finishPage(page)

        val dir = File(context.cacheDir, SUBDIR).apply { mkdirs() }
        val safe = stoneLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "recut_plan" }
        val file = File(dir, "MineralAtlas_${safe}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Diamond Recut Plan").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderPdfPage(
        c: Canvas,
        stoneLabel: String,
        mode: RecutInputMode,
        geom: RecutGeometryAnalysis,
        scenario: RecutScenarioEvaluation,
        threshold: RecutThresholdAnalysis?,
        financial: RecutFinancialResult?,
        observations: List<RecutExamObservation>,
        notes: String,
    ) {
        c.drawColor(Color.WHITE)
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2544")
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val hdrP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5C57")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.2f
        }
        val mutedP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 7.8f
        }

        var y = 38f
        c.drawText("MineralAtlas — Diamond Recut & Yield Planner Report", 36f, y, titleP)
        y += 16f
        c.drawText("Specimen: ${stoneLabel.ifBlank { "Untitled Round Brilliant" }} · Mode: ${mode.label} · Scope: Round Brilliant Analytical Model", 36f, y, mutedP)
        y += 18f

        // Section 1: Geometry
        c.drawText("1. Original Diamond Geometry [${geom.classification.label}]", 36f, y, hdrP)
        y += 14f
        if (geom.valid && geom.dAvgMm != null) {
            c.drawText(
                String.format(
                    Locale.US,
                    "Avg Diameter: %.2f mm · Out-of-Round: %.2f%% · Measured Depth: %.2f%% · GIA Empirical Est: %.2f ct (Ratio %.2f)",
                    geom.dAvgMm, geom.outOfRoundPct ?: 0.0, geom.measuredDepthPct ?: 0.0, geom.giaEmpiricalWeightCt ?: 0.0, geom.giaWeightRatio ?: 0.0,
                ),
                36f, y, bodyP,
            )
            y += 13f
            geom.originalProfile?.let { p ->
                c.drawText(
                    String.format(
                        Locale.US,
                        "Reported Proportions: Table %.1f%% · Crown %.1f° (CH %.2f%%) · Pavilion %.1f° (PD %.2f%%) · Girdle %.1f%% · Culet %.1f%%",
                        p.tablePct, p.crownAngleDeg, p.crownHeightPct, p.pavilionAngleDeg, p.pavilionDepthPct, p.girdlePct, p.culetPct,
                    ),
                    36f, y, bodyP,
                )
                y += 13f
            }
        } else {
            c.drawText("Validation: ${geom.errors.joinToString("; ").take(105)}", 36f, y, bodyP)
            y += 13f
        }

        // Section 2: 2D Idealized Meridional Diagram
        y += 6f
        c.drawText("2. Idealized 2D Meridional Profile Overlay (NOT a Physical 3D Scan)", 36f, y, hdrP)
        y += 8f
        val diagRect = RectF(36f, y, 576f, y + 175f)
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
        val boxBd = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f }
        c.drawRoundRect(diagRect, 8f, 8f, boxBg)
        c.drawRoundRect(diagRect, 8f, 8f, boxBd)
        drawMeridionalOverlayPdf(c, diagRect, scenario)
        y = diagRect.bottom + 18f

        // Section 3: Selected Scenario & Weight/Yield
        c.drawText("3. Selected Scenario & Weight/Yield Analysis [${scenario.classification.label}]", 36f, y, hdrP)
        y += 14f
        c.drawText("Scenario: ${scenario.displayName.take(96)}", 36f, y, bodyP)
        y += 13f
        if (scenario.classification == RecutResultClass.MODELED_ESTIMATE) {
            c.drawText(
                String.format(
                    Locale.US,
                    "Max Modeled D: %.2f mm · Modeled Depth: %.2f mm · Shift Δz*: %+.2f mm · Calibrated Wt: %.3f ct (%.1f%%) · Loss: %.3f ct",
                    scenario.maxModeledDiameterMm ?: 0.0,
                    scenario.modeledFinishedDepthMm ?: 0.0,
                    scenario.optimalDeltaZMm ?: 0.0,
                    scenario.calibratedModeledWeightCt ?: 0.0,
                    scenario.retentionPct ?: 0.0,
                    scenario.estimatedMaterialLossCt ?: 0.0,
                ),
                36f, y, bodyP,
            )
            y += 13f
            c.drawText(
                String.format(
                    Locale.US,
                    "Raw Density-Based 57-Facet Wt: %.3f ct · Sensitivity Range: %.3f – %.3f ct (%d valid variations)",
                    scenario.rawDensityBasedWeightCt ?: 0.0,
                    scenario.sensitivityRange?.lowWeightCt ?: 0.0,
                    scenario.sensitivityRange?.highWeightCt ?: 0.0,
                    scenario.sensitivityRange?.evaluatedValidPerturbations ?: 0,
                ),
                36f, y, bodyP,
            )
            y += 13f
        } else {
            c.drawText("Status: ${scenario.reasonIfCannotDetermine.orEmpty().take(105)}", 36f, y, bodyP)
            y += 13f
        }

        // Section 4: Commercial Threshold
        y += 6f
        c.drawText("4. Commercial Weight Threshold Analysis", 36f, y, hdrP)
        y += 14f
        c.drawText((threshold?.summary ?: "No threshold evaluated.").take(110), 36f, y, bodyP)
        y += 16f

        // Section 5: Financial Analysis
        c.drawText("5. Financial Recut Analysis [${financial?.classification?.label ?: "NOT EVALUATED"}]", 36f, y, hdrP)
        y += 14f
        if (financial != null && financial.classification == RecutResultClass.CALCULATED) {
            c.drawText(
                "Orig Market Value: $${financial.originalMarketValueUsd} · Expected Finished Value: $${financial.expectedFinishedMarketValueUsd} · Expenses: $${financial.totalExpensesUsd}",
                36f, y, bodyP,
            )
            y += 13f
            c.drawText(
                "Net Market Improvement: $${financial.netMarketImprovementUsd} · Break-Even $/ct: $${financial.breakEvenFinishedPricePerCtUsd} · Break-Even Wt: ${financial.breakEvenFinishedWeightCt} ct · ROI: ${financial.roiVsOriginalMarketPct ?: "—"}%",
                36f, y, bodyP,
            )
            y += 13f
            financial.tradingProfitVsAcquisitionUsd?.let {
                c.drawText("Trading Profit vs Acquisition Cost: $$it (ROI: ${financial.roiVsAcquisitionPct ?: "—"}%)", 36f, y, bodyP)
                y += 13f
            }
        } else {
            c.drawText((financial?.errors?.firstOrNull() ?: "Enter pricing to calculate financials.").take(110), 36f, y, bodyP)
            y += 13f
        }

        // Section 6: Qualitative Observations & Notes
        y += 6f
        c.drawText("6. Qualitative Examination Observations (Non-Numerical)", 36f, y, hdrP)
        y += 14f
        val obsText = if (observations.isEmpty()) "None recorded." else observations.joinToString(" · ") { it.label }
        c.drawText(obsText.take(112), 36f, y, bodyP)
        y += 13f
        if (notes.isNotBlank()) {
            c.drawText("Notes: ${notes.take(105)}", 36f, y, bodyP)
            y += 13f
        }

        // Scientific Limitations & Sources Footer
        val footY = 716f
        c.drawLine(36f, footY - 8f, 576f, footY - 8f, boxBd)
        c.drawText("Scientific Limitations & References:", 36f, footY + 4f, hdrP)
        c.drawText(RecutEngineConstants.EMPIRICAL_LIMITATION_NOTICE.take(120), 36f, footY + 18f, mutedP)
        c.drawText(RecutEngineConstants.MODEL_NOT_3D_SCAN_NOTICE.take(120), 36f, footY + 30f, mutedP)
        c.drawText(RecutEngineConstants.NO_GRADE_GUARANTEE_NOTICE.take(120), 36f, footY + 42f, mutedP)
        c.drawText("Sources: GIA Diamonds & Diamond Grading (DDG-17); Moses et al. (2004) G&G; Carmona (1998) G&G; MineralAtlas 57-Facet Mesh Audit.", 36f, footY + 54f, mutedP)
    }

    private fun drawMeridionalOverlayPdf(c: Canvas, rect: RectF, scenario: RecutScenarioEvaluation) {
        val orig = scenario.originalProfile
        val tgt = scenario.inscribedTargetProfile
        if (orig == null || tgt == null) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 10f; textAlign = Paint.Align.CENTER }
            c.drawText("CANNOT DETERMINE — Enter Advanced Mode proportions to render 2D meridional geometry.", rect.centerX(), rect.centerY(), tp)
            return
        }
        val maxR = max(orig.rGirdle, tgt.rGirdle) * 1.18
        val maxZ = max(orig.zTable, tgt.zTable) + 0.45
        val minZ = min(orig.zCulet, tgt.zCulet) - 0.45
        val sc = min((rect.width() - 60f) / (2.0 * maxR), (rect.height() - 34f) / (maxZ - minZ)).toFloat()
        val cx = rect.centerX()
        val cy = rect.top + 18f + (maxZ * sc).toFloat()
        fun sx(r: Double) = cx + (r * sc).toFloat()
        fun sy(z: Double) = cy - (z * sc).toFloat()
        fun buildPath(p: RecutGeometryProfile) = Path().apply {
            moveTo(sx(-p.rTable), sy(p.zTable))
            lineTo(sx(p.rTable), sy(p.zTable))
            lineTo(sx(p.rGirdle), sy(p.zGirdleTop))
            lineTo(sx(p.rGirdle), sy(p.zGirdleBot))
            lineTo(sx(p.rCulet), sy(p.zCulet))
            lineTo(sx(-p.rCulet), sy(p.zCulet))
            lineTo(sx(-p.rGirdle), sy(p.zGirdleBot))
            lineTo(sx(-p.rGirdle), sy(p.zGirdleTop))
            close()
        }
        val origPath = buildPath(orig)
        val tgtPath = buildPath(tgt)
        c.drawPath(origPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 185, 28, 28); style = Paint.Style.FILL })
        c.drawPath(tgtPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(50, 15, 118, 110); style = Paint.Style.FILL })
        c.drawPath(origPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309"); style = Paint.Style.STROKE; strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(5f, 3f), 0f)
        })
        c.drawPath(tgtPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F766E"); style = Paint.Style.STROKE; strokeWidth = 1.9f })
        val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); textSize = 8f }
        c.drawText("Dashed Amber: Original (D_min=${String.format(Locale.US, "%.2f", orig.diameterMinorMm)}mm) · Solid Teal: Inscribed Target (D=${String.format(Locale.US, "%.2f", tgt.diameterMinorMm)}mm)", rect.left + 10f, rect.bottom - 7f, lblP)
    }
}
