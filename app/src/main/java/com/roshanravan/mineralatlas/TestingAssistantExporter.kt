package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Pure formatters (KMP/JVM-testable) & Android FileProvider offline exporter
 * supporting Plain Text (.txt), CSV (.csv), JSON (.json), and multi-page PDF (.pdf).
 *
 * Privacy Guardrail: NEVER reads or exports Examination Workbench dossiers, Inclusion Plots,
 * or private user notes. Device/build diagnostics are included ONLY when includeDeviceMetadata == true.
 */
internal object TestingAssistantExporter {

    internal data class ExportMetadata(
        val appVersionName: String,
        val appBuildCode: Int,
        val editionLabel: String,
        val exportedAtUtc: String,
        val includeDeviceMetadata: Boolean,
        val deviceManufacturer: String = "",
        val deviceModel: String = "",
        val androidRelease: String = "",
        val sdkInt: Int = 0,
    )

    fun formatSingleBugReport(
        testCase: ManualTestCase,
        record: TestExecutionRecord?,
        meta: ExportMetadata,
    ): String = buildString {
        appendLine("=== MineralAtlas Testing Assistant — Single Test Issue Report ===")
        appendLine("Test Case: ${testCase.id} — ${testCase.title}")
        appendLine("Category: ${testCase.category.label}")
        appendLine("Workspace / Feature: ${testCase.workspace} (${testCase.featureId})")
        appendLine("Navigation Path: ${testCase.navigationPath}")
        appendLine("Priority: ${testCase.priority.label}")
        appendLine("Status: ${record?.status?.label ?: TestStatus.NotTested.label}")
        if (meta.includeDeviceMetadata) {
            appendLine("Build: v${meta.appVersionName} (Build ${meta.appBuildCode}) · ${meta.editionLabel}")
            appendLine("Device: ${meta.deviceManufacturer} ${meta.deviceModel} · Android ${meta.androidRelease} (API ${meta.sdkInt})")
        } else {
            appendLine("Build & Device Info: Omitted per tester privacy preference")
        }
        appendLine("Sample Inputs: ${testCase.sampleValues}")
        appendLine("Expected Result: ${testCase.expectedResult}")
        appendLine("Actual Result: ${record?.actualResult?.ifBlank { "(not entered)" } ?: "(not entered)"}")
        appendLine("Tester Notes: ${record?.notes?.ifBlank { "(none)" } ?: "(none)"}")
        if (!record?.screenshotPath.isNullOrBlank()) {
            appendLine("Local Screenshot Attached: Yes (${File(record!!.screenshotPath!!).name})")
        }
        append("Exported offline at ${meta.exportedAtUtc} · Zero private dossiers/client records included.")
    }

    fun formatPlainTextReport(
        cases: List<ManualTestCase>,
        records: Map<String, TestExecutionRecord>,
        meta: ExportMetadata,
    ): String = buildString {
        val counts = summarize(cases, records)
        appendLine("================================================================")
        appendLine("MINERALATLAS — PHYSICAL-DEVICE TESTING REPORT")
        appendLine("================================================================")
        appendLine("Exported (UTC): ${meta.exportedAtUtc}")
        if (meta.includeDeviceMetadata) {
            appendLine("Application: MineralAtlas v${meta.appVersionName} (Build ${meta.appBuildCode}) · ${meta.editionLabel}")
            appendLine("Device: ${meta.deviceManufacturer} ${meta.deviceModel} · Android ${meta.androidRelease} (API ${meta.sdkInt})")
        } else {
            appendLine("Device Metadata: Omitted (tester consent disabled)")
        }
        appendLine("Summary: Total=${cases.size} | Pass=${counts.pass} | Fail=${counts.fail} | Partial=${counts.partial} | N/A=${counts.na} | Untested=${counts.untested} | Retest=${counts.retest}")
        appendLine("Privacy: Generated 100% offline; excludes private dossiers, plots & unrelated user data.")
        appendLine()

        val failedOrPartial = cases.filter { records[it.id]?.status in setOf(TestStatus.Fail, TestStatus.PartiallyWorking) }
        if (failedOrPartial.isNotEmpty()) {
            appendLine("--- FAILED & PARTIALLY WORKING SUMMARY (${failedOrPartial.size}) ---")
            failedOrPartial.forEach { c ->
                val r = records[c.id]
                appendLine("* [${r?.status?.label}] ${c.id} (${c.priority.label}): ${c.title}")
                if (!r?.actualResult.isNullOrBlank()) appendLine("  Actual: ${r?.actualResult}")
                if (!r?.notes.isNullOrBlank()) appendLine("  Notes: ${r?.notes}")
            }
            appendLine()
        }

        TestCategory.entries.forEach { cat ->
            val catCases = cases.filter { it.category == cat }
            if (catCases.isEmpty()) return@forEach
            appendLine("--- ${cat.label} (${catCases.size}) ---")
            catCases.forEach { c ->
                val r = records[c.id]
                val status = r?.status ?: TestStatus.NotTested
                val retestTag = if (TestingRegistry.needsRegressionRetest(c, r)) " [RETEST RECOMMENDED]" else ""
                appendLine("[${status.label}]$retestTag ${c.id} (${c.priority.label}) — ${c.title}")
                appendLine("  Expected: ${c.expectedResult}")
                if (!r?.actualResult.isNullOrBlank()) appendLine("  Actual: ${r?.actualResult}")
                if (!r?.notes.isNullOrBlank()) appendLine("  Notes: ${r?.notes}")
                if (r != null && r.testedBuildCode > 0) appendLine("  Tested Build: ${r.testedBuildCode} @ ${r.testedAtUtc}")
            }
            appendLine()
        }
    }

    fun formatCsvReport(
        cases: List<ManualTestCase>,
        records: Map<String, TestExecutionRecord>,
        meta: ExportMetadata,
    ): String {
        fun esc(s: String): String = "\"" + s.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""
        return buildString {
            appendLine("TestID,Category,Workspace,FeatureID,Priority,Title,Status,RetestRecommended,IntroducedBuild,LastModifiedBuild,TestedBuild,ExpectedResult,ActualResult,Notes,ScreenshotAttached,AppVersion,DeviceInfo")
            val versionCell = if (meta.includeDeviceMetadata) "${meta.appVersionName} (B${meta.appBuildCode}) ${meta.editionLabel}" else "Omitted"
            val deviceCell = if (meta.includeDeviceMetadata) "${meta.deviceManufacturer} ${meta.deviceModel} Android ${meta.androidRelease}" else "Omitted"
            cases.forEach { c ->
                val r = records[c.id]
                val status = r?.status ?: TestStatus.NotTested
                val retest = TestingRegistry.needsRegressionRetest(c, r)
                appendLine(
                    listOf(
                        c.id,
                        c.category.label,
                        c.workspace,
                        c.featureId,
                        c.priority.name,
                        c.title,
                        status.label,
                        if (retest) "Yes" else "No",
                        c.introducedBuild.toString(),
                        c.lastModifiedBuild.toString(),
                        (r?.testedBuildCode ?: 0).toString(),
                        c.expectedResult,
                        r?.actualResult.orEmpty(),
                        r?.notes.orEmpty(),
                        if (!r?.screenshotPath.isNullOrBlank()) "Yes" else "No",
                        versionCell,
                        deviceCell,
                    ).joinToString(",") { esc(it) },
                )
            }
        }
    }

    fun formatJsonReport(
        cases: List<ManualTestCase>,
        records: Map<String, TestExecutionRecord>,
        meta: ExportMetadata,
    ): String {
        val counts = summarize(cases, records)
        fun q(s: String) = TestingAssistantStore.jsonEscape(s)
        return buildString {
            appendLine("{")
            appendLine("  \"schema\": \"mineralatlas-testing-report-v1\",")
            appendLine("  \"exportedAtUtc\": ${q(meta.exportedAtUtc)},")
            appendLine("  \"privacyNote\": ${q("Generated 100% offline; excludes Examination Workbench dossiers, Inclusion Plots, and unrelated personal data.")},")
            appendLine("  \"includeDeviceMetadata\": ${meta.includeDeviceMetadata},")
            if (meta.includeDeviceMetadata) {
                appendLine("  \"environment\": {")
                appendLine("    \"versionName\": ${q(meta.appVersionName)},")
                appendLine("    \"buildCode\": ${meta.appBuildCode},")
                appendLine("    \"edition\": ${q(meta.editionLabel)},")
                appendLine("    \"manufacturer\": ${q(meta.deviceManufacturer)},")
                appendLine("    \"model\": ${q(meta.deviceModel)},")
                appendLine("    \"androidRelease\": ${q(meta.androidRelease)},")
                appendLine("    \"sdkInt\": ${meta.sdkInt}")
                appendLine("  },")
            }
            appendLine("  \"summary\": {")
            appendLine("    \"total\": ${cases.size},")
            appendLine("    \"pass\": ${counts.pass},")
            appendLine("    \"fail\": ${counts.fail},")
            appendLine("    \"partiallyWorking\": ${counts.partial},")
            appendLine("    \"notApplicable\": ${counts.na},")
            appendLine("    \"untested\": ${counts.untested},")
            appendLine("    \"retestRecommended\": ${counts.retest}")
            appendLine("  },")
            appendLine("  \"results\": [")
            cases.forEachIndexed { idx, c ->
                val r = records[c.id]
                val comma = if (idx < cases.lastIndex) "," else ""
                appendLine("    {")
                appendLine("      \"id\": ${q(c.id)},")
                appendLine("      \"title\": ${q(c.title)},")
                appendLine("      \"category\": ${q(c.category.label)},")
                appendLine("      \"workspace\": ${q(c.workspace)},")
                appendLine("      \"featureId\": ${q(c.featureId)},")
                appendLine("      \"priority\": ${q(c.priority.name)},")
                appendLine("      \"introducedBuild\": ${c.introducedBuild},")
                appendLine("      \"lastModifiedBuild\": ${c.lastModifiedBuild},")
                appendLine("      \"status\": ${q((r?.status ?: TestStatus.NotTested).name)},")
                appendLine("      \"retestRecommended\": ${TestingRegistry.needsRegressionRetest(c, r)},")
                appendLine("      \"expectedResult\": ${q(c.expectedResult)},")
                appendLine("      \"actualResult\": ${q(r?.actualResult.orEmpty())},")
                appendLine("      \"notes\": ${q(r?.notes.orEmpty())},")
                appendLine("      \"testedBuildCode\": ${r?.testedBuildCode ?: 0},")
                appendLine("      \"testedAtUtc\": ${q(r?.testedAtUtc.orEmpty())},")
                appendLine("      \"hasScreenshot\": ${!r?.screenshotPath.isNullOrBlank()}")
                appendLine("    }$comma")
            }
            appendLine("  ]")
            append("}")
        }
    }

    internal data class SummaryCounts(
        val pass: Int,
        val fail: Int,
        val partial: Int,
        val na: Int,
        val untested: Int,
        val retest: Int,
    )

    internal fun summarize(cases: List<ManualTestCase>, records: Map<String, TestExecutionRecord>): SummaryCounts {
        var pass = 0
        var fail = 0
        var partial = 0
        var na = 0
        var untested = 0
        var retest = 0
        cases.forEach { c ->
            val r = records[c.id]
            when (r?.status ?: TestStatus.NotTested) {
                TestStatus.Pass -> pass++
                TestStatus.Fail -> fail++
                TestStatus.PartiallyWorking -> partial++
                TestStatus.NotApplicable -> na++
                TestStatus.NotTested -> untested++
            }
            if (TestingRegistry.needsRegressionRetest(c, r)) retest++
        }
        return SummaryCounts(pass, fail, partial, na, untested, retest)
    }

    fun currentMetadata(context: Context, isPrivateEdition: Boolean, includeDeviceConsent: Boolean): ExportMetadata {
        val build = readInstalledBuildInfo(context, isPrivateEdition, null)
        return ExportMetadata(
            appVersionName = build.versionName,
            appBuildCode = build.versionCode.toInt(),
            editionLabel = build.edition,
            exportedAtUtc = TestingAssistantStore.utcNowIso(),
            includeDeviceMetadata = includeDeviceConsent,
            deviceManufacturer = Build.MANUFACTURER.orEmpty(),
            deviceModel = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
        )
    }

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "testing_exports").apply { mkdirs() }

    fun exportTextFile(context: Context, cases: List<ManualTestCase>, records: Map<String, TestExecutionRecord>, meta: ExportMetadata): File {
        val file = File(exportDir(context), "mineralatlas_testing_report_${System.currentTimeMillis()}.txt")
        file.writeText(formatPlainTextReport(cases, records, meta), Charsets.UTF_8)
        return file
    }

    fun exportCsvFile(context: Context, cases: List<ManualTestCase>, records: Map<String, TestExecutionRecord>, meta: ExportMetadata): File {
        val file = File(exportDir(context), "mineralatlas_testing_report_${System.currentTimeMillis()}.csv")
        file.writeText(formatCsvReport(cases, records, meta), Charsets.UTF_8)
        return file
    }

    fun exportJsonFile(context: Context, cases: List<ManualTestCase>, records: Map<String, TestExecutionRecord>, meta: ExportMetadata): File {
        val file = File(exportDir(context), "mineralatlas_testing_report_${System.currentTimeMillis()}.json")
        file.writeText(formatJsonReport(cases, records, meta), Charsets.UTF_8)
        return file
    }

    fun exportPdfFile(context: Context, cases: List<ManualTestCase>, records: Map<String, TestExecutionRecord>, meta: ExportMetadata): File {
        val file = File(exportDir(context), "mineralatlas_testing_report_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val maxCharsPerLine = 84

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(19, 107, 86)
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        val lines = formatPlainTextReport(cases, records, meta).lines().flatMap { raw ->
            if (raw.length <= maxCharsPerLine) listOf(raw)
            else raw.chunked(maxCharsPerLine)
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin + 12f
        canvas.drawText("MineralAtlas Physical-Device Testing Report", margin, y, titlePaint)
        y += 20f

        for (line in lines) {
            if (y > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin + 10f
            }
            canvas.drawText(line, margin, y, bodyPaint)
            y += 12.5f
        }
        doc.finishPage(page)

        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }.onFailure {
            Toast.makeText(context, "Saved offline to ${file.name}", Toast.LENGTH_LONG).show()
        }
    }
}
