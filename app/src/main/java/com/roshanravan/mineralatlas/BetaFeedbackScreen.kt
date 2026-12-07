package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Pure Kotlin (KMP-ready) structured beta feedback categories, triage metadata,
 * and offline report formatter distinguishing technical bugs, scientific inaccuracies,
 * usability issues, and feature requests.
 */
internal enum class BetaIssueCategory(val label: String, val tag: String) {
    TechnicalBug("Technical Bug", "BUG"),
    ScientificInaccuracy("Scientific Inaccuracy", "SCIENCE"),
    UsabilityIssue("Usability Issue", "UX"),
    FeatureSuggestion("Feature Suggestion", "FEATURE"),
}

internal enum class BetaIssueSeverity(val label: String) {
    Low("Low"),
    Medium("Medium"),
    High("High"),
    Crash("Crash / Blocker"),
}

internal val BETA_TESTER_ROLES = listOf(
    "Gemologist",
    "Jeweler / Bench",
    "Mineralogist",
    "Appraiser",
    "Dealer / Trade",
    "Collector / Student",
    "Other",
)

internal val BETA_AFFECTED_MODULES = listOf(
    "Universal Tool Finder",
    "Fancy Color Diamond Laboratory",
    "Pearl Laboratory",
    "Calibrated Size & Weight",
    "Diamond Shapes & Cuts",
    "Identification Engine",
    "Gem Property Atlas",
    "Weight / Reverse / Parcel Calculators",
    "SG / Birefringence / Critical Angle",
    "Ring Size / Unit / Formula Tools",
    "Gem & Mineral Dictionary",
    "Mineral Encyclopedia & Profiles",
    "About / Themes / Navigation",
)

internal fun formatStructuredBetaReport(
    buildInfo: InstalledBuildInfo,
    category: BetaIssueCategory,
    severity: BetaIssueSeverity,
    testerRole: String,
    moduleName: String,
    summary: String,
    details: String,
    scientificReference: String,
    manufacturer: String,
    model: String,
    androidRelease: String,
    sdkInt: Int,
): String = buildString {
    appendLine("=== MineralAtlas Beta Feedback [${category.tag}] ===")
    appendLine("Category: ${category.label}")
    if (category != BetaIssueCategory.FeatureSuggestion) {
        appendLine("Severity: ${severity.label}")
    }
    appendLine("Tester Profile: $testerRole")
    appendLine("Version: ${buildInfo.versionName} (Build ${buildInfo.versionCode}) · ${buildInfo.status}")
    appendLine("Edition: ${buildInfo.edition}")
    buildInfo.datasetRevision?.let { appendLine("Dataset Revision: $it") }
    appendLine("Device: $manufacturer $model · Android $androidRelease (API $sdkInt)")
    appendLine("Module: $moduleName")
    appendLine("Summary: ${summary.trim().ifEmpty { "(enter concise title)" }}")
    appendLine("Details / Steps:")
    appendLine(details.trim().ifEmpty { "(describe observation, steps to reproduce, or suggestion)" })
    if (category == BetaIssueCategory.ScientificInaccuracy || scientificReference.isNotBlank()) {
        appendLine("Scientific Reference / Source: ${scientificReference.trim().ifEmpty { "(cite GIA / CIBJO / IMA / peer-reviewed publication if applicable)" }}")
    }
    append("Redistribution & Privacy: Generated 100% offline; zero automatic telemetry.")
}

@Composable
internal fun BetaFeedbackScreen(
    buildInfo: InstalledBuildInfo,
    onOpenTestingAssistant: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var category by rememberSaveable { mutableStateOf(BetaIssueCategory.TechnicalBug) }
    var severity by rememberSaveable { mutableStateOf(BetaIssueSeverity.Medium) }
    var testerRole by rememberSaveable { mutableStateOf(BETA_TESTER_ROLES.first()) }
    var moduleName by rememberSaveable { mutableStateOf(BETA_AFFECTED_MODULES.first()) }
    var summary by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var scientificRef by rememberSaveable { mutableStateOf("") }

    val reportText = remember(buildInfo, category, severity, testerRole, moduleName, summary, details, scientificRef) {
        formatStructuredBetaReport(
            buildInfo = buildInfo,
            category = category,
            severity = severity,
            testerRole = testerRole,
            moduleName = moduleName,
            summary = summary,
            details = details,
            scientificReference = scientificRef,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
        )
    }

    val isPrivate = buildInfo.edition.contains("Private", ignoreCase = true)

    ToolPage {
        Text("Beta Testing & Feedback", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Help verify scientific accuracy, calculations, terminology, and usability across devices. All reports are composed offline and shared only when you explicitly copy or send them.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Edition & Redistribution Guardrail Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = if (isPrivate) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${buildInfo.edition} · v${buildInfo.versionName} (Build ${buildInfo.versionCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (isPrivate) {
                        "Owner internal scientific build — contains restricted reference databases and archive artwork. Do NOT redistribute externally."
                    } else {
                        "Redistribution-cleared offline build containing zero restricted third-party scientific archives, zero network permissions, and zero telemetry."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        // Category Selection
        Text("Feedback category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BetaIssueCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label) },
                )
            }
        }

        if (category != BetaIssueCategory.FeatureSuggestion) {
            Text("Severity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BetaIssueSeverity.entries.forEach { sev ->
                    FilterChip(
                        selected = severity == sev,
                        onClick = { severity = sev },
                        label = { Text(sev.label) },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolChoice("Role", BETA_TESTER_ROLES, testerRole, { it }) { testerRole = it }
            ToolChoice("Module", BETA_AFFECTED_MODULES, moduleName, { it }) { moduleName = it }
        }

        OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Short title / summary") },
            placeholder = { Text("e.g., Pearl strand count off by 1 when knot = 0.5 mm") },
        )

        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Observation, steps to reproduce, or suggestion") },
            placeholder = { Text("Include exact measurements, query entered, expected vs actual result...") },
        )

        if (category == BetaIssueCategory.ScientificInaccuracy) {
            OutlinedTextField(
                value = scientificRef,
                onValueChange = { scientificRef = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Authoritative source / reference (optional)") },
                placeholder = { Text("e.g., GIA G&G, CIBJO Pearl Blue Book, IMA CNMNC...") },
            )
        }

        // Action Row (Copy / Email / Telegram)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Beta Report", reportText))
                    Toast.makeText(context, "Structured report copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Copy report") }

            val email = ProjectContactConfig.confirmedEmail
            if (email != null) {
                OutlinedButton(
                    onClick = {
                        val subject = "[MineralAtlas ${buildInfo.versionName} B${buildInfo.versionCode}][${category.tag}] ${summary.trim().ifEmpty { moduleName }}"
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}&body=${Uri.encode(reportText)}")
                        }
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "No email app available — report copied instead", Toast.LENGTH_SHORT).show()
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Beta Report", reportText))
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Email creator") }
            }
        }

        // Structured In-App Testing Assistant Shortcut
        if (onOpenTestingAssistant != null) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Structured Physical-Device Testing Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Run through 100+ organized test cases across all 14 testing categories, track Pass/Fail status, attach local screenshot notes, and export TXT, CSV, JSON, or PDF reports offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onOpenTestingAssistant, modifier = Modifier.fillMaxWidth()) {
                        Text("Open In-App Testing Assistant")
                    }
                }
            }
        }

        // Telegram Community Beta Card (Explicit User Tap Only — Zero Network Permission)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Telegram Community Beta (Releases & Feedback)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val tgUrl = ProjectContactConfig.telegramChannelUrl
                if (tgUrl != null) {
                    Text(
                        "Join the MineralAtlas Telegram community (with dedicated Releases topic) for approved Community Beta APKs and scientific discussion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tgUrl))) }
                            .onFailure { Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show() }
                    }) { Text("Open Telegram Community") }
                } else {
                    Text(
                        "Invitation link for the MineralAtlas Telegram community (Releases topic) will be enabled once provided by the project owner. Use \"Copy report\" above to share feedback via email (${ProjectContactConfig.confirmedEmail ?: "direct message"}) or the beta community.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Live Structured Preview
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Structured report preview", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                SelectionContainerText(reportText)
            }
        }
    }
}
