package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * MA-003 — Manual and Optional Automatic Application Update Checker.
 *
 * Uses official GitHub Releases metadata (`https://api.github.com/repos/roshanravan/MineralAtlas/releases`)
 * with bounded 8s timeouts, deduplicated checks, zero automatic checks by default (Off),
 * zero silent installations, strict edition & signing compatibility checks, and zero private
 * asset exposure. Offline failures never block app startup.
 */

internal enum class UpdateCheckFrequency(
    val key: String,
    val label: String,
    val intervalMs: Long,
) {
    Off("off", "Off (Manual Only)", 0L),
    EveryLaunch("every_launch", "Every Launch", 15L * 60L * 1000L), // 15-min dedup window
    Daily("daily", "Daily", 24L * 3600L * 1000L),
    Weekly("weekly", "Weekly (Suggested)", 7L * 24L * 3600L * 1000L),
    Monthly("monthly", "Monthly", 30L * 24L * 3600L * 1000L);

    companion object {
        fun fromKey(raw: String?): UpdateCheckFrequency =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Off
    }
}

internal data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val prerelease: String = "",
) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        // Stable release (empty prerelease) > any prerelease of same numeric version
        if (prerelease.isEmpty() && other.prerelease.isEmpty()) return 0
        if (prerelease.isEmpty()) return 1
        if (other.prerelease.isEmpty()) return -1
        return comparePrerelease(prerelease, other.prerelease)
    }

    companion object {
        fun parse(raw: String?): SemanticVersion? {
            val clean = raw?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
            val m = Regex("""^(\d+)\.(\d+)\.(\d+)(?:-([A-Za-z0-9.\-]+))?$""").find(clean) ?: return null
            return SemanticVersion(
                major = m.groupValues[1].toIntOrNull() ?: return null,
                minor = m.groupValues[2].toIntOrNull() ?: return null,
                patch = m.groupValues[3].toIntOrNull() ?: return null,
                prerelease = m.groupValues[4],
            )
        }

        private fun comparePrerelease(a: String, b: String): Int {
            val aParts = a.lowercase(Locale.US).split('.', '-')
            val bParts = b.lowercase(Locale.US).split('.', '-')
            for (i in 0 until maxOf(aParts.size, bParts.size)) {
                val ap = aParts.getOrNull(i) ?: return -1
                val bp = bParts.getOrNull(i) ?: return 1
                val an = Regex("""\d+""").find(ap)?.value?.toIntOrNull()
                val bn = Regex("""\d+""").find(bp)?.value?.toIntOrNull()
                val aPrefix = ap.takeWhile { !it.isDigit() }
                val bPrefix = bp.takeWhile { !it.isDigit() }
                if (aPrefix == bPrefix && an != null && bn != null && an != bn) {
                    return an.compareTo(bn)
                }
                val cmp = ap.compareTo(bp)
                if (cmp != 0) return cmp
            }
            return 0
        }
    }
}

internal data class ReleaseAssetCandidate(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val updatedAt: String,
)

internal data class GitHubReleaseRecord(
    val tagName: String,
    val name: String,
    val htmlUrl: String,
    val body: String,
    val isPrerelease: Boolean,
    val isDraft: Boolean,
    val publishedAt: String,
    val assets: List<ReleaseAssetCandidate>,
)

internal enum class UpdateAvailabilityStatus(val label: String) {
    NotChecked("Not Checked Yet"),
    UpToDate("Up to Date"),
    UpdateAvailable("Update Available"),
    PrivateManualNotice("Edition Asset Pending"),
    NoPublicReleases("No Public Releases Yet"),
    OfflineOrUnavailable("Offline / Check Unavailable"),
}

internal data class AppUpdateEvaluation(
    val status: UpdateAvailabilityStatus,
    val installedVersion: String,
    val installedBuildCode: Int,
    val availableVersion: String? = null,
    val isPrerelease: Boolean = false,
    val releaseNotes: String = "",
    val releasePageUrl: String? = null,
    val compatibleAsset: ReleaseAssetCandidate? = null,
    val publishedAt: String = "",
    val expectedSha256: String? = null,
    val signingCompatibilityNote: String = "",
    val checkedAtUtc: String = "",
    val errorDetail: String? = null,
)

internal object AppUpdateEngine {
    const val RELEASES_API_URL = "https://api.github.com/repos/roshanravan/MineralAtlas/releases?per_page=10"
    const val RELEASES_WEB_URL = "https://github.com/roshanravan/MineralAtlas/releases"

    /**
     * Pure Kotlin evaluation of GitHub Releases metadata against the installed build,
     * edition channel (`standard`, `full` / legacy `private`, `community-beta`), and
     * prerelease preference.
     *
     * Guardrails:
     * - Never offers drafts or downgrades.
     * - Standard Edition matches ONLY `*-standard.apk` (never `*-full.apk`).
     * - Full Edition (`full` / legacy `private`) matches ONLY `*-full.apk` (never `*-standard.apk`).
     * - If a release lacks a matching APK for the installed edition, never cross-installs another edition.
     */
    fun isFullEditionChannel(editionChannel: String): Boolean =
        editionChannel.equals("full", ignoreCase = true) ||
            editionChannel.equals("private", ignoreCase = true)

    fun displayEditionLabel(editionChannel: String): String = when {
        isFullEditionChannel(editionChannel) -> "Full Edition"
        editionChannel.equals("community-beta", ignoreCase = true) -> "Community Beta"
        else -> "Standard Edition"
    }

    fun evaluateReleases(
        releases: List<GitHubReleaseRecord>,
        installedVersionName: String,
        installedBuildCode: Int,
        editionChannel: String,
        includePrereleases: Boolean,
        checkedAtUtc: String,
    ): AppUpdateEvaluation {
        val installedSemVer = SemanticVersion.parse(installedVersionName)
            ?: SemanticVersion(1, 0, 0)
        val eligible = releases
            .filter { !it.isDraft }
            .filter { includePrereleases || !it.isPrerelease }
            .mapNotNull { rel ->
                val ver = SemanticVersion.parse(rel.tagName) ?: return@mapNotNull null
                rel to ver
            }
            .sortedByDescending { it.second }

        if (eligible.isEmpty()) {
            return AppUpdateEvaluation(
                status = UpdateAvailabilityStatus.NoPublicReleases,
                installedVersion = installedVersionName,
                installedBuildCode = installedBuildCode,
                checkedAtUtc = checkedAtUtc,
                signingCompatibilityNote = "No public GitHub releases matching your channel are published yet.",
            )
        }

        val (latestRel, latestVer) = eligible.first()
        val isNewer = latestVer > installedSemVer
        val compatibleAsset = selectCompatiblePublicAsset(latestRel.assets, editionChannel)
        val sha256 = extractSha256ForAsset(latestRel.body, compatibleAsset?.name)

        if (!isNewer) {
            return AppUpdateEvaluation(
                status = UpdateAvailabilityStatus.UpToDate,
                installedVersion = installedVersionName,
                installedBuildCode = installedBuildCode,
                availableVersion = latestRel.tagName,
                isPrerelease = latestRel.isPrerelease,
                publishedAt = latestRel.publishedAt,
                releasePageUrl = latestRel.htmlUrl,
                checkedAtUtc = checkedAtUtc,
                signingCompatibilityNote = "Installed ${displayEditionLabel(editionChannel)} is current (no downgrade offered).",
            )
        }

        val isFull = isFullEditionChannel(editionChannel)
        val missingCompatible = compatibleAsset == null
        val signingNote = when {
            missingCompatible && isFull ->
                "A newer release (${latestRel.tagName}) is published, but no Full Edition APK (*-full.apk) is attached yet. Standard Edition APKs are never offered to replace a Full Edition installation."
            missingCompatible ->
                "A newer release (${latestRel.tagName}) is published, but no matching ${displayEditionLabel(editionChannel)} APK was found."
            latestRel.body.contains("new release signing key", ignoreCase = true) ||
                latestRel.body.contains("fresh install", ignoreCase = true) ->
                "Signing notice: This release uses a dedicated production signing key—export your local backup before upgrading."
            else ->
                "Matched ${displayEditionLabel(editionChannel)} asset (${compatibleAsset?.name}). Verify SHA-256 and package ID (com.roshanravan.mineralatlas) before installing."
        }

        return AppUpdateEvaluation(
            status = if (missingCompatible) UpdateAvailabilityStatus.PrivateManualNotice else UpdateAvailabilityStatus.UpdateAvailable,
            installedVersion = installedVersionName,
            installedBuildCode = installedBuildCode,
            availableVersion = latestRel.tagName,
            isPrerelease = latestRel.isPrerelease,
            releaseNotes = latestRel.body.trim().take(1200),
            releasePageUrl = latestRel.htmlUrl,
            compatibleAsset = compatibleAsset,
            publishedAt = latestRel.publishedAt,
            expectedSha256 = sha256,
            signingCompatibilityNote = signingNote,
            checkedAtUtc = checkedAtUtc,
        )
    }

    /**
     * Strict edition-aware APK matcher compatible with GitHub Releases and Obtainium filename patterns:
     * - Full Edition (`full` / legacy `private`): matches ONLY `*-full.apk` (never `*-standard.apk` or `*-community-beta.apk`).
     * - Standard Edition (`standard`): matches ONLY `*-standard.apk` (never `*-full.apk`, `*-private*`, or `*-community-beta.apk`).
     * - Community Beta (`community-beta`): matches `*-community-beta.apk` or `*-standard.apk` (never `*-full.apk` or `*-private*`).
     */
    fun selectCompatiblePublicAsset(
        assets: List<ReleaseAssetCandidate>,
        editionChannel: String,
    ): ReleaseAssetCandidate? {
        val apkAssets = assets.filter { it.name.lowercase(Locale.US).endsWith(".apk") }
        if (apkAssets.isEmpty()) return null
        return when {
            isFullEditionChannel(editionChannel) -> apkAssets.firstOrNull { a ->
                val n = a.name.lowercase(Locale.US)
                n.contains("-full.apk") && !n.contains("standard") && !n.contains("community-beta")
            }
            editionChannel.equals("community-beta", ignoreCase = true) -> {
                val betaSafe = apkAssets.filter { a ->
                    val n = a.name.lowercase(Locale.US)
                    !n.contains("-full.apk") && !n.contains("private") && !n.contains("scientific")
                }
                betaSafe.firstOrNull { it.name.contains("community-beta", ignoreCase = true) }
                    ?: betaSafe.firstOrNull { it.name.contains("standard", ignoreCase = true) }
            }
            else -> apkAssets.firstOrNull { a ->
                val n = a.name.lowercase(Locale.US)
                n.contains("-standard.apk") && !n.contains("-full") && !n.contains("private") && !n.contains("scientific") && !n.contains("community-beta")
            }
        }
    }

    fun extractSha256ForAsset(releaseBody: String, assetName: String?): String? {
        if (releaseBody.isBlank()) return null
        val hexRegex = Regex("""\b[0-9a-fA-F]{64}\b""")
        if (!assetName.isNullOrBlank()) {
            releaseBody.lines().firstOrNull { it.contains(assetName, ignoreCase = true) }?.let { line ->
                hexRegex.find(line)?.value?.lowercase(Locale.US)?.let { return it }
            }
        }
        return hexRegex.find(releaseBody)?.value?.lowercase(Locale.US)
    }

    fun shouldRunAutomaticCheck(
        frequency: UpdateCheckFrequency,
        lastCheckEpochMs: Long,
        nowEpochMs: Long,
    ): Boolean {
        if (frequency == UpdateCheckFrequency.Off) return false
        if (lastCheckEpochMs <= 0L) return true
        return (nowEpochMs - lastCheckEpochMs) >= frequency.intervalMs
    }
}

internal object AppUpdateCheckerStore {
    private const val PREFS = "mineralatlas_update_checker"
    private const val KEY_FREQ = "auto_check_frequency"
    private const val KEY_PRERELEASE = "include_prereleases"
    private const val KEY_LAST_CHECK_MS = "last_check_epoch_ms"
    private const val KEY_LAST_CHECK_UTC = "last_check_utc"
    private const val KEY_LAST_STATUS = "last_status"
    private const val KEY_LAST_AVAIL = "last_avail_version"
    private const val KEY_LAST_NOTES = "last_notes"
    private const val KEY_LAST_URL = "last_url"

    fun loadFrequency(context: Context): UpdateCheckFrequency =
        UpdateCheckFrequency.fromKey(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FREQ, UpdateCheckFrequency.Off.key),
        )

    fun saveFrequency(context: Context, freq: UpdateCheckFrequency) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_FREQ, freq.key).apply()
    }

    fun loadIncludePrereleases(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PRERELEASE, false)

    fun saveIncludePrereleases(context: Context, include: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PRERELEASE, include).apply()
    }

    fun loadLastCheckEpochMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_CHECK_MS, 0L)

    fun loadCachedEvaluation(context: Context): AppUpdateEvaluation {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val statusName = sp.getString(KEY_LAST_STATUS, UpdateAvailabilityStatus.NotChecked.name)
        val status = UpdateAvailabilityStatus.entries.firstOrNull { it.name == statusName }
            ?: UpdateAvailabilityStatus.NotChecked
        return AppUpdateEvaluation(
            status = status,
            installedVersion = BuildConfig.VERSION_NAME,
            installedBuildCode = BuildConfig.VERSION_CODE,
            availableVersion = sp.getString(KEY_LAST_AVAIL, null),
            releaseNotes = sp.getString(KEY_LAST_NOTES, "").orEmpty(),
            releasePageUrl = sp.getString(KEY_LAST_URL, null),
            checkedAtUtc = sp.getString(KEY_LAST_CHECK_UTC, "").orEmpty(),
        )
    }

    fun installedSigningCertSha256Prefix(context: Context): String = runCatching {
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val bytes = sigs?.firstOrNull()?.toByteArray() ?: return "Unknown"
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        "${digest.take(12)}…${digest.takeLast(8)}"
    }.getOrDefault("Unavailable")

    fun hasNetworkConnection(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    /**
     * Performs a bounded, optional HTTPS check against official GitHub Releases metadata.
     * Never throws; offline or HTTP 404 (private repository) degrades cleanly without affecting app operation.
     */
    suspend fun checkNow(context: Context): AppUpdateEvaluation = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC)
            .format(Instant.ofEpochMilli(nowMs))
        val includePre = loadIncludePrereleases(context)

        if (!hasNetworkConnection(context)) {
            val offline = AppUpdateEvaluation(
                status = UpdateAvailabilityStatus.OfflineOrUnavailable,
                installedVersion = BuildConfig.VERSION_NAME,
                installedBuildCode = BuildConfig.VERSION_CODE,
                checkedAtUtc = stamp,
                errorDetail = "Device is offline. Core scientific tools operate 100% offline.",
            )
            persistEval(context, nowMs, offline)
            return@withContext offline
        }

        val result = runCatching {
            val conn = (URL(AppUpdateEngine.RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MineralAtlas/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code == 404) {
                    return@runCatching AppUpdateEvaluation(
                        status = UpdateAvailabilityStatus.NoPublicReleases,
                        installedVersion = BuildConfig.VERSION_NAME,
                        installedBuildCode = BuildConfig.VERSION_CODE,
                        checkedAtUtc = stamp,
                        signingCompatibilityNote = "Official public GitHub Releases are not yet published.",
                    )
                }
                if (code != 200) {
                    return@runCatching AppUpdateEvaluation(
                        status = UpdateAvailabilityStatus.OfflineOrUnavailable,
                        installedVersion = BuildConfig.VERSION_NAME,
                        installedBuildCode = BuildConfig.VERSION_CODE,
                        checkedAtUtc = stamp,
                        errorDetail = "GitHub Releases returned HTTP $code.",
                    )
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val arr = JSONArray(raw)
                val parsed = List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    val assetsArr = o.optJSONArray("assets") ?: JSONArray()
                    val assets = List(assetsArr.length()) { j ->
                        val a = assetsArr.getJSONObject(j)
                        ReleaseAssetCandidate(
                            name = a.optString("name"),
                            downloadUrl = a.optString("browser_download_url"),
                            sizeBytes = a.optLong("size", 0L),
                            updatedAt = a.optString("updated_at"),
                        )
                    }
                    GitHubReleaseRecord(
                        tagName = o.optString("tag_name"),
                        name = o.optString("name"),
                        htmlUrl = o.optString("html_url"),
                        body = o.optString("body"),
                        isPrerelease = o.optBoolean("prerelease", false),
                        isDraft = o.optBoolean("draft", false),
                        publishedAt = o.optString("published_at"),
                        assets = assets,
                    )
                }
                AppUpdateEngine.evaluateReleases(
                    releases = parsed,
                    installedVersionName = BuildConfig.VERSION_NAME,
                    installedBuildCode = BuildConfig.VERSION_CODE,
                    editionChannel = BuildConfig.EDITION_CHANNEL,
                    includePrereleases = includePre,
                    checkedAtUtc = stamp,
                )
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            AppUpdateEvaluation(
                status = UpdateAvailabilityStatus.OfflineOrUnavailable,
                installedVersion = BuildConfig.VERSION_NAME,
                installedBuildCode = BuildConfig.VERSION_CODE,
                checkedAtUtc = stamp,
                errorDetail = "Could not reach GitHub Releases (${err.javaClass.simpleName}).",
            )
        }

        persistEval(context, nowMs, result)
        result
    }

    private fun persistEval(context: Context, nowMs: Long, eval: AppUpdateEvaluation) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_CHECK_MS, nowMs)
            .putString(KEY_LAST_CHECK_UTC, eval.checkedAtUtc)
            .putString(KEY_LAST_STATUS, eval.status.name)
            .putString(KEY_LAST_AVAIL, eval.availableVersion)
            .putString(KEY_LAST_NOTES, eval.releaseNotes)
            .putString(KEY_LAST_URL, eval.releasePageUrl)
            .apply()
    }
}

@Composable
internal fun AppUpdateCheckerSettingsCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var frequency by remember { mutableStateOf(AppUpdateCheckerStore.loadFrequency(context)) }
    var includePre by remember { mutableStateOf(AppUpdateCheckerStore.loadIncludePrereleases(context)) }
    var eval by remember { mutableStateOf(AppUpdateCheckerStore.loadCachedEvaluation(context)) }
    var checking by remember { mutableStateOf(false) }
    val certPrefix = remember(context) { AppUpdateCheckerStore.installedSigningCertSha256Prefix(context) }

    fun openExternal(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "No browser installed to open $url", Toast.LENGTH_SHORT).show()
        }
    }

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdaptiveHeaderActionRow(
                title = "Application Updates (GitHub Releases)",
                titleStyle = MaterialTheme.typography.titleMedium,
            ) {
                AssistChip(
                    onClick = {},
                    label = { NoWrapLabel(eval.status.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
            Text(
                "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · ${AppUpdateEngine.displayEditionLabel(BuildConfig.EDITION_CHANNEL)} · Cert: $certPrefix",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
            )
            if (eval.checkedAtUtc.isNotBlank()) {
                Text("Last checked: ${eval.checkedAtUtc}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "Optional networking: Automatic update checks are OFF by default. MineralAtlas never installs updates silently, never collects telemetry, and never blocks offline use.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ResponsiveActionRow {
                Button(
                    enabled = !checking,
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        checking = true
                        scope.launch {
                            eval = AppUpdateCheckerStore.checkNow(context)
                            checking = false
                        }
                    },
                ) {
                    NoWrapLabel(if (checking) "Checking..." else "Check for Updates")
                }
                if (eval.status == UpdateAvailabilityStatus.UpdateAvailable) {
                    val targetUrl = eval.compatibleAsset?.downloadUrl ?: eval.releasePageUrl ?: AppUpdateEngine.RELEASES_WEB_URL
                    FilledTonalButton(
                        onClick = { openExternal(targetUrl) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        NoWrapLabel("Download via Browser")
                    }
                }
            }

            eval.availableVersion?.let { avail ->
                Text(
                    "Latest Release: $avail${if (eval.isPrerelease) " (Prerelease)" else " (Stable)"}" +
                        if (eval.publishedAt.isNotBlank()) " · ${eval.publishedAt.take(10)}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            eval.compatibleAsset?.let { asset ->
                val mb = String.format(Locale.US, "%.2f MB", asset.sizeBytes / (1024.0 * 1024.0))
                Text("Compatible Asset: ${asset.name} ($mb)", style = MaterialTheme.typography.bodySmall)
            }
            eval.expectedSha256?.let { sha ->
                Text("Published SHA-256: ${sha.take(24)}…", style = MaterialTheme.typography.labelSmall)
            }
            if (eval.signingCompatibilityNote.isNotBlank()) {
                Text(eval.signingCompatibilityNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (eval.releaseNotes.isNotBlank()) {
                Text(eval.releaseNotes.take(400), style = MaterialTheme.typography.bodySmall)
            }
            eval.errorDetail?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }

            HorizontalDivider()
            Text("Automatic Check Schedule (Optional)", style = MaterialTheme.typography.labelLarge)
            ResponsiveChipFlow {
                UpdateCheckFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = {
                            frequency = freq
                            AppUpdateCheckerStore.saveFrequency(context, freq)
                        },
                        label = { NoWrapLabel(freq.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Include prerelease builds (RC / Beta)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(
                    checked = includePre,
                    onCheckedChange = {
                        includePre = it
                        AppUpdateCheckerStore.saveIncludePrereleases(context, it)
                    },
                )
            }
        }
    }
}
