package com.roshanravan.mineralatlas

import android.content.Context
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Local-only offline persistence for the In-App Testing Assistant.
 * Uses pure-Kotlin JSON serialization (zero org.json Android stub dependency -> 100% JVM/KMP testable).
 * Strictly isolated from Examination Workbench dossiers, Inclusion Plots, and personal user records.
 */
internal object TestingAssistantStore {
    private const val PREFS_NAME = "mineral_atlas_testing_assistant"
    private const val KEY_RECORDS_JSON = "execution_records_v1"
    private const val KEY_CONSENT_DEVICE_INFO = "consent_device_info_v1"

    fun utcNowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun loadRecords(context: Context): Map<String, TestExecutionRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS_JSON, null) ?: return emptyMap()
        return parseRecordsJson(raw)
    }

    fun saveRecord(context: Context, record: TestExecutionRecord): Map<String, TestExecutionRecord> {
        val current = loadRecords(context).toMutableMap()
        current[record.caseId] = record
        persistAll(context, current)
        return current
    }

    fun clearAllRecords(context: Context): Map<String, TestExecutionRecord> {
        persistAll(context, emptyMap())
        return emptyMap()
    }

    fun loadDeviceConsent(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONSENT_DEVICE_INFO, false)

    fun saveDeviceConsent(context: Context, granted: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_CONSENT_DEVICE_INFO, granted).apply()
    }

    fun copyLocalScreenshot(context: Context, caseId: String, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "testing_screenshots").apply { mkdirs() }
            val safeId = caseId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val dest = File(dir, "${safeId}_${System.currentTimeMillis()}.img")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            dest.absolutePath
        }.getOrNull()
    }

    private fun persistAll(context: Context, map: Map<String, TestExecutionRecord>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECORDS_JSON, serializeRecordsJson(map.values.toList())).apply()
    }

    internal fun jsonEscape(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append(String.format(Locale.US, "\\u%04x", ch.code)) else append(ch)
            }
        }
        append('"')
    }

    private fun jsonUnescape(raw: String): String = buildString(raw.length) {
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val nxt = raw[i + 1]) {
                    '\\' -> { append('\\'); i += 2 }
                    '"' -> { append('"'); i += 2 }
                    'n' -> { append('\n'); i += 2 }
                    'r' -> { append('\r'); i += 2 }
                    't' -> { append('\t'); i += 2 }
                    'u' -> if (i + 5 < raw.length) {
                        val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) { append(code.toChar()); i += 6 } else { append(nxt); i += 2 }
                    } else { append(nxt); i += 2 }
                    else -> { append(nxt); i += 2 }
                }
            } else {
                append(ch)
                i++
            }
        }
    }

    internal fun serializeRecordsJson(records: List<TestExecutionRecord>): String = buildString {
        append("{\"schema\":1,\"records\":[")
        records.sortedBy { it.caseId }.forEachIndexed { idx, r ->
            if (idx > 0) append(',')
            append('{')
            append("\"caseId\":").append(jsonEscape(r.caseId)).append(',')
            append("\"status\":").append(jsonEscape(r.status.name)).append(',')
            append("\"actualResult\":").append(jsonEscape(r.actualResult)).append(',')
            append("\"notes\":").append(jsonEscape(r.notes)).append(',')
            append("\"screenshotPath\":").append(r.screenshotPath?.let(::jsonEscape) ?: "null").append(',')
            append("\"testedBuildCode\":").append(r.testedBuildCode).append(',')
            append("\"testedAtUtc\":").append(jsonEscape(r.testedAtUtc))
            append('}')
        }
        append("]}")
    }

    private val OBJ_REGEX = Regex("""\{[^{}]*\}""")
    private fun extractString(obj: String, key: String): String? {
        val m = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(obj) ?: return null
        return jsonUnescape(m.groupValues[1])
    }

    private fun extractInt(obj: String, key: String): Int {
        val m = Regex(""""$key"\s*:\s*(-?\d+)""").find(obj) ?: return 0
        return m.groupValues[1].toIntOrNull() ?: 0
    }

    internal fun parseRecordsJson(raw: String): Map<String, TestExecutionRecord> {
        val arrStart = raw.indexOf("\"records\"")
        if (arrStart < 0) return emptyMap()
        val body = raw.substring(arrStart)
        return buildMap {
            OBJ_REGEX.findAll(body).forEach { match ->
                val obj = match.value
                val id = extractString(obj, "caseId")?.takeIf(String::isNotBlank) ?: return@forEach
                val stName = extractString(obj, "status")
                val st = TestStatus.entries.firstOrNull { it.name == stName } ?: TestStatus.NotTested
                val shot = extractString(obj, "screenshotPath")?.takeIf(String::isNotBlank)
                put(
                    id,
                    TestExecutionRecord(
                        caseId = id,
                        status = st,
                        actualResult = extractString(obj, "actualResult").orEmpty(),
                        notes = extractString(obj, "notes").orEmpty(),
                        screenshotPath = shot,
                        testedBuildCode = extractInt(obj, "testedBuildCode"),
                        testedAtUtc = extractString(obj, "testedAtUtc").orEmpty(),
                    ),
                )
            }
        }
    }
}
