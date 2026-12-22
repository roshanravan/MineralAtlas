package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.roshanravan.mineralatlas.color.GemColorSqliteStore
import java.io.File
import java.io.FileOutputStream

/**
 * Offline exporter for MineralAtlas v0.9.0 Examination Workbench dossiers:
 * - Multi-page printable Letter PDF (`android.graphics.pdf.PdfDocument`)
 * - Structured Text & JSON export
 * - Android Share Sheet via `FileProvider` (zero network permissions!)
 */
internal object ExaminationWorkbenchExporter {
    private const val EXPORT_SUBDIR = "workbench_exports"

    private fun exportDir(context: Context): File =
        File(context.cacheDir, EXPORT_SUBDIR).apply { mkdirs() }

    private fun safeBase(dossier: ExaminationDossier): String {
        val raw = dossier.inventoryRef.ifBlank { dossier.itemTitle }.ifBlank { "examination_dossier" }
        return raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(36).ifBlank { "examination_dossier" }
    }

    fun cleanupTemporaryExports(context: Context, maxAgeMs: Long = 24L * 60L * 60L * 1000L): Int {
        val dir = File(context.cacheDir, EXPORT_SUBDIR)
        if (!dir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - maxAgeMs
        var deleted = 0
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff && f.delete()) deleted++
        }
        return deleted
    }

    fun exportReviewedText(context: Context, dossier: ExaminationDossier, output: ReviewedExportOutput): File {
        cleanupTemporaryExports(context)
        val file = File(exportDir(context), "${safeBase(dossier)}_${output.profile.id}_${System.currentTimeMillis()}.txt")
        file.writeText(output.renderedText, Charsets.UTF_8)
        return file
    }

    fun exportReviewedJson(context: Context, dossier: ExaminationDossier, output: ReviewedExportOutput): File {
        cleanupTemporaryExports(context)
        val file = File(exportDir(context), "${safeBase(dossier)}_${output.profile.id}_${System.currentTimeMillis()}.json")
        file.writeText(output.renderedJson, Charsets.UTF_8)
        return file
    }

    fun exportProtectedEncryptedBackup(context: Context, dossiers: List<ExaminationDossier>, passphrase: CharArray): File {
        cleanupTemporaryExports(context)
        val v3Json = runCatching { GemColorSqliteStore.exportV3BackupSnapshotJson(context) }.getOrNull()
        val v4Json = runCatching { Cycle2SqliteStore.exportV4BackupSnapshotJson(context) }.getOrNull()
        val file = File(exportDir(context), "mineralatlas_protected_backup_${System.currentTimeMillis()}.maenc.json")
        file.writeText(ReviewedExportEngine.createProtectedEncryptedBackupJson(dossiers, passphrase, v3Json, v4Json), Charsets.UTF_8)
        return file
    }

    fun exportReviewedPdf(context: Context, dossier: ExaminationDossier, output: ReviewedExportOutput): File {
        cleanupTemporaryExports(context)
        return renderTextToPdf(
            context = context,
            baseName = "${safeBase(dossier)}_${output.profile.id}",
            text = output.renderedText,
            footerPrefix = "MineralAtlas ${output.profile.label}",
        )
    }

    fun exportText(context: Context, dossier: ExaminationDossier): File {
        cleanupTemporaryExports(context)
        val file = File(exportDir(context), "${safeBase(dossier)}_${System.currentTimeMillis()}.txt")
        file.writeText(ExaminationWorkbenchEngine.formatFullExaminationDossier(dossier), Charsets.UTF_8)
        return file
    }

    fun exportJsonBackup(context: Context, dossiers: List<ExaminationDossier>): File {
        cleanupTemporaryExports(context)
        val file = File(exportDir(context), "mineralatlas_workbench_backup_${System.currentTimeMillis()}.json")
        file.writeText(LegacyMigrationPlanner.serializeDossiersList(dossiers), Charsets.UTF_8)
        return file
    }

    fun exportPdf(context: Context, dossier: ExaminationDossier): File {
        cleanupTemporaryExports(context)
        return renderTextToPdf(
            context = context,
            baseName = safeBase(dossier),
            text = ExaminationWorkbenchEngine.formatFullExaminationDossier(dossier),
            footerPrefix = "MineralAtlas Offline Examination Workbench",
        )
    }

    private fun renderTextToPdf(
        context: Context,
        baseName: String,
        text: String,
        footerPrefix: String,
    ): File {
        val rawLines = text.lines()
        val wrapped = mutableListOf<String>()
        rawLines.forEach { line ->
            if (line.length <= 92) {
                wrapped += line
            } else {
                var remaining = line
                while (remaining.length > 92) {
                    val splitAt = remaining.lastIndexOf(' ', 92).takeIf { it > 40 } ?: 92
                    wrapped += remaining.substring(0, splitAt)
                    remaining = "  " + remaining.substring(splitAt).trimStart()
                }
                if (remaining.isNotBlank()) wrapped += remaining
            }
        }

        val doc = PdfDocument()
        val pageWidth = 612
        val pageHeight = 792
        val marginX = 42f
        val lineHeight = 14.5f
        val maxLinesPerPage = 47

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.2f
        }

        val chunks = wrapped.chunked(maxLinesPerPage).ifEmpty { listOf(listOf("Empty Examination Dossier")) }
        chunks.forEachIndexed { pageIndex, pageLines ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            var y = 46f
            pageLines.forEach { line ->
                val isHeading = line.startsWith("MINERALATLAS ") || Regex("""^\d+\.\s+[A-Z]""").containsMatchIn(line)
                canvas.drawText(line, marginX, y, if (isHeading) titlePaint else bodyPaint)
                y += lineHeight
            }
            canvas.drawText(
                "$footerPrefix · Page ${pageIndex + 1} of ${chunks.size}",
                marginX,
                pageHeight - 24f,
                footerPaint,
            )
            doc.finishPage(page)
        }

        val file = File(exportDir(context), "${baseName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share Examination Report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
