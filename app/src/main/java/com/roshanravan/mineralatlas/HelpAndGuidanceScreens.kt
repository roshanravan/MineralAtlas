package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun rememberOnboardingPortrait(): Bitmap? {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("creator/creator_portrait.webp").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    return bmp
}

private fun openUrlGracefully(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "No browser available — link copied to clipboard", Toast.LENGTH_SHORT).show()
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Link", url))
    }
}

/**
 * Interactive 5-step First-Launch Onboarding screen preserving official MineralAtlas
 * branding, creator portrait, and 2009 Pocket Minerals heritage.
 *
 * Always renders an immediately visible "Skip" button on Slide 1 and every subsequent
 * slide so users (and automated UI smoke tests) can exit immediately without friction.
 */
@Composable
internal fun FirstLaunchOnboardingScreen(
    selectedRole: UserRole = UserRole.ALL_TOOLS,
    onSelectRole: (UserRole) -> Unit = {},
    onComplete: () -> Unit,
    onOpenHelpCenter: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val portrait = rememberOnboardingPortrait()
    var step by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 5

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top progress & immediate Skip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onComplete) { NoWrapLabel("Skip") }
                }
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (step) {
                    0 -> {
                        Image(
                            painter = painterResource(R.drawable.mineralatlas_crystal),
                            contentDescription = "MineralAtlas logo",
                            modifier = Modifier.size(68.dp),
                        )
                        Text(
                            "Welcome to ${ProjectIdentity.APP_NAME}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            ProjectIdentity.SUBTITLE,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Originally created in 2009 as Pocket Minerals and reimagined in 2026 as MineralAtlas — an independent, offline-first scientific workstation for mineralogy, gemology, and professional jewelry.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (portrait != null) {
                                    Image(
                                        bitmap = portrait.asImageBitmap(),
                                        contentDescription = "Portrait of ${ProjectIdentity.CREATOR_NAME}",
                                        modifier = Modifier.size(68.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.titleSmall)
                                    Text(ProjectIdentity.CREATOR_IDENTITY_LINE, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ProjectIdentity.CREATOR_PERSONAL_TAGLINE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Choose your workspace role (optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Soft-prioritizes matching tools to the top of search results. Every tool stays unlocked and accessible anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = selectedRole == role,
                                            onClick = { onSelectRole(role) },
                                            label = { NoWrapLabel(role.label) },
                                        )
                                    }
                                }
                                Text(
                                    selectedRole.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    1 -> {
                        Text("Five Streamlined Workspaces + Mineralogy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Text(
                            "Every discipline has its own home while sharing one canonical set of engines, databases, and saved records.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val workspaces = listOf(
                            "Discover" to "Universal Tool Finder, Pinned Tools, Mineralogy shortcut, Collection & highlights.",
                            "Identify" to "Quick, Gemology & Mineralogy diagnostic identification engine.",
                            "Gemology" to "Diamonds, Pearls, Optics/Spectra/UV, Gemstone Encyclopedia, Mineralogy & Plotter.",
                            "Jewelry" to "Precious Metals, 60 Jeweler's Calculators, Design/Anatomy, History & Workbench.",
                            "Tools" to "Complete catalog of calculators, unit converters, Mohs, Elements & References.",
                        )
                        workspaces.forEach { (name, desc) ->
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(desc, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    2 -> {
                        Text("Universal Tool Finder & Pro Labs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Text(
                            "Type plain questions or measurements into Universal Tool Finder—no memorizing menu paths.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Try Natural-Language Queries", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("• \"8x6 oval sapphire\" → Calibrated Size & Weight", style = MaterialTheme.typography.bodySmall)
                                Text("• \"How many pearls in a necklace\" → Pearl Strand Calculator", style = MaterialTheme.typography.bodySmall)
                                Text("• \"Convert 18k gold to 14k\" → Alloy Dilution Calculator", style = MaterialTheme.typography.bodySmall)
                                Text("• \"How do I calculate specific gravity?\" → Offline Help Guide", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Professional Bench & Examination Suite", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("• Unified Diamond & Colored Stone Inclusion Plotter (PNG/SVG/PDF)", style = MaterialTheme.typography.bodySmall)
                                Text("• Interactive Knowledge Maps (12 visual mind maps, 748 nodes)", style = MaterialTheme.typography.bodySmall)
                                Text("• Unified Professional Examination Workbench (dossiers, provenance & PDF/JSON)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    3 -> {
                        Text("100% Offline, Private & Transparent", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("• Zero Network Permissions: Works reliably in vaults, mines, trade shows, and classrooms without internet.", style = MaterialTheme.typography.bodySmall)
                                Text("• Zero Telemetry or Ads: No accounts, no tracking, no analytics, and no pop-ups.", style = MaterialTheme.typography.bodySmall)
                                Text("• Local Data Portability: Back up Examination Dossiers and Saved Inclusion Plots anytime as offline JSON files under Settings.", style = MaterialTheme.typography.bodySmall)
                                Text("• Scientific Honesty: Exact equations, empirical estimates, and observed vs. verified evidence are always clearly labeled.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    else -> {
                        Text("Contextual Help, Settings & Community", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Built-In Guidance Anytime", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("• Tap the '?' Help icon in any toolbar for tool-specific instructions, formulas, limitations, and verified Practical Examples without losing your inputs.", style = MaterialTheme.typography.bodySmall)
                                Text("• Customize themes (including AMOLED Dark), pinned tools, and Guided Assistance toggles in Settings.", style = MaterialTheme.typography.bodySmall)
                                Text("• Replay this guide anytime from Settings → Help & Guidance.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Official MineralAtlas Community", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Join gemologists, jewelers, mineralogists, and beta testers on our official Telegram community for releases, updates, and scientific discussion.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                OutlinedButton(
                                    onClick = { ProjectContactConfig.telegramChannelUrl?.let { openUrlGracefully(context, it) } },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Join MineralAtlas Telegram Community") }
                                if (onOpenHelpCenter != null) {
                                    TextButton(
                                        onClick = { onComplete(); onOpenHelpCenter() },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("Explore Offline Help Center") }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Back / Next / Get Started controls
            ResponsiveActionRow(horizontalSpacing = 10.dp) {
                if (step > 0) {
                    OutlinedButton(onClick = { step-- }, modifier = Modifier.heightIn(min = 48.dp)) {
                        NoWrapLabel("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) step++ else onComplete()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    NoWrapLabel(if (step < totalSteps - 1) "Next" else "Get Started")
                }
            }
        }
    }
}

/**
 * Dismissible first-use contextual guidance banner keyed by stable featureId.
 * Respects guidedAssistanceEnabled && contextualTipsEnabled; never reappears once dismissed
 * unless the user explicitly taps "Reset First-Use Guidance" in Settings.
 */
@Composable
internal fun FirstUseHintBanner(
    featureId: String,
    preferences: AtlasPreferences,
    onDismiss: (String) -> Unit,
    onOpenHelp: () -> Unit,
) {
    if (!preferences.guidedAssistanceEnabled || !preferences.contextualTipsEnabled) return
    if (featureId in preferences.seenFeatureHints) return
    val entry = remember(featureId) { HelpRegistry.forFeatureId(featureId) } ?: return

    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Text("Quick Guide · ${entry.title}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Text(entry.firstUseHint, style = MaterialTheme.typography.bodySmall)
            ResponsiveActionRow {
                TextButton(onClick = { onDismiss(featureId) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("Got it")
                }
                TextButton(onClick = onOpenHelp, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("Full Help & Examples")
                }
            }
        }
    }
}

/**
 * Reusable Contextual Help Dialog opened from the toolbar '?' icon without leaving
 * the current screen or losing user inputs. Always available even when Guided Assistance is off.
 */
@Composable
internal fun ContextualHelpDialog(
    entry: FeatureHelpEntry,
    showPracticalExamples: Boolean,
    onDismiss: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenRelatedFeature: (String) -> Unit,
    onLaunchExample: (Toolkit, String) -> Unit,
) {
    val context = LocalContext.current
    val examples = remember(entry) { HelpRegistry.examplesFor(entry) }
    var showScientificDetails by rememberSaveable(entry.featureId) { mutableStateOf(false) }
    var pendingExampleConfirm by remember { mutableStateOf<PracticalExample?>(null) }

    pendingExampleConfirm?.let { ex ->
        AlertDialog(
            onDismissRequest = { pendingExampleConfirm = null },
            title = { Text("Load Demonstration Example?") },
            text = {
                Text(
                    "\"${ex.title}\" is an independently verified demonstration example.\n\n" +
                        "Opening it will copy its verified sample inputs to your clipboard and navigate to the tool with the example preset without deleting or auto-saving over any existing saved records.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(ex.title, ex.copyableInputSummary()))
                    Toast.makeText(context, "Demo inputs copied — opening tool", Toast.LENGTH_SHORT).show()
                    val tk = ex.launchToolkit?.let { name -> Toolkit.entries.firstOrNull { it.name == name } }
                    pendingExampleConfirm = null
                    onDismiss()
                    if (tk != null) onLaunchExample(tk, ex.launchQuery.orEmpty())
                }) { Text("Open Example") }
            },
            dismissButton = {
                TextButton(onClick = { pendingExampleConfirm = null }) { Text("Cancel") }
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 4.dp,
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.category.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                HorizontalDivider()

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Concise Overview
                    Text(entry.briefSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(entry.whatItDoes, style = MaterialTheme.typography.bodySmall)

                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("When to Use", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(entry.whenToUse, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Text("Inputs & Units (${entry.inputUnits})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            entry.requiredInputs.forEach { Text("• Required: $it", style = MaterialTheme.typography.bodySmall) }
                            entry.optionalInputs.forEach { Text("• Optional: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }

                    // Step-by-step instructions
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("How to Use", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        entry.howToUseSteps.forEachIndexed { idx, stepText ->
                            Text("${idx + 1}. $stepText", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Interpretation
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("How to Interpret Results", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(entry.howToInterpret, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Expandable Scientific Details, Formulas, Assumptions & Limitations
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdaptiveHeaderActionRow(
                                title = "Scientific Basis, Formulas & Limitations",
                                titleStyle = MaterialTheme.typography.titleSmall,
                            ) {
                                TextButton(
                                    onClick = { showScientificDetails = !showScientificDetails },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    NoWrapLabel(if (showScientificDetails) "Hide" else "Expand")
                                }
                            }
                            if (showScientificDetails) {
                                entry.formulaSummary?.let { formula ->
                                    Text("Formula: $formula", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                }
                                if (entry.variableDefinitions.isNotEmpty()) {
                                    entry.variableDefinitions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                entry.precisionNote?.let {
                                    Text("Precision: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("Assumptions:", style = MaterialTheme.typography.labelMedium)
                                entry.assumptions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                Text("Scientific Limitations:", style = MaterialTheme.typography.labelMedium)
                                entry.scientificLimitations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }

                    // Verified Practical Examples
                    if (showPracticalExamples && examples.isNotEmpty()) {
                        Text("Verified Practical Examples (Demo)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        examples.forEach { ex ->
                            PracticalExampleCard(
                                example = ex,
                                onCopy = {
                                    context.getSystemService(ClipboardManager::class.java)
                                        ?.setPrimaryClip(ClipData.newPlainText(ex.title, ex.copyableInputSummary()))
                                    Toast.makeText(context, "Verified demo inputs copied", Toast.LENGTH_SHORT).show()
                                },
                                onLoadExample = { pendingExampleConfirm = ex },
                            )
                        }
                    }

                    // Related tools
                    val related = remember(entry) {
                        entry.relatedFeatureIds.mapNotNull { HelpRegistry.forFeatureId(it) }.take(4)
                    }
                    if (related.isNotEmpty()) {
                        Text("Related Guides & Tools", style = MaterialTheme.typography.titleSmall)
                        related.forEach { rel ->
                            OutlinedCard(onClick = { onOpenRelatedFeature(rel.featureId) }, modifier = Modifier.fillMaxWidth()) {
                                ListItem(
                                    headlineContent = { Text(rel.title, style = MaterialTheme.typography.bodyMedium) },
                                    supportingContent = { Text(rel.briefSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2) },
                                    trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp)) },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                ResponsiveActionRow(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    TextButton(
                        onClick = { onDismiss(); onOpenHelpCenter() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Open Help Center") }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Back to Tool") }
                }
            }
        }
    }
}

@Composable
internal fun PracticalExampleCard(
    example: PracticalExample,
    onCopy: () -> Unit,
    onLoadExample: (() -> Unit)? = null,
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            AdaptiveHeaderActionRow(
                title = example.domain,
                titleStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary),
            ) {
                SuggestionChip(onClick = {}, label = { NoWrapLabel("Demo Example") })
            }
            Text(example.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(example.scenario, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            example.inputs.forEach { (k, v) ->
                Text("• $k: $v", style = MaterialTheme.typography.bodySmall)
            }
            Text("Verified Output: ${example.expectedOutput}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Text(example.interpretation, style = MaterialTheme.typography.bodySmall)
            ResponsiveActionRow {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel("Copy Inputs") }
                if (onLoadExample != null && example.launchToolkit != null) {
                    Button(
                        onClick = onLoadExample,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Load Example") }
                }
            }
        }
    }
}

/**
 * Version-aware offline What's New dialog. Shown once on genuine version upgrades
 * (never immediately after fresh-install onboarding Skip) and reopenable manually.
 */
@Composable
internal fun WhatsNewDialog(
    release: WhatsNewRelease,
    onDismiss: () -> Unit,
    onOpenTool: (Toolkit) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("What's New in v${release.versionName}", style = MaterialTheme.typography.titleLarge)
                Text(release.headline, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(release.summary, style = MaterialTheme.typography.bodySmall)
                release.highlights.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                }
                if (release.quickLaunchTools.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("Jump Directly To", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    release.quickLaunchTools.forEach { (label, tool) ->
                        OutlinedButton(
                            onClick = { onDismiss(); onOpenTool(tool) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label) }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Continue") }
        },
    )
}

/**
 * Centralized Offline Help Center organized across all 22 HelpCategory groups,
 * with natural-language "How do I ...?" search, Practical Examples tab, and direct tool launch.
 */
@Composable
internal fun HelpCenterScreen(
    initialQuery: String = "",
    showPracticalExamples: Boolean = true,
    onOpenTool: (Toolkit, String) -> Unit,
    onOpenTestingAssistant: () -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var selectedCategory by rememberSaveable { mutableStateOf<HelpCategory?>(null) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Guides, 1 = Practical Examples (15), 2 = Release Highlights
    var inspectedEntry by remember { mutableStateOf<FeatureHelpEntry?>(null) }

    inspectedEntry?.let { entry ->
        ContextualHelpDialog(
            entry = entry,
            showPracticalExamples = showPracticalExamples,
            onDismiss = { inspectedEntry = null },
            onOpenHelpCenter = { inspectedEntry = null },
            onOpenRelatedFeature = { fid -> inspectedEntry = HelpRegistry.forFeatureId(fid) },
            onLaunchExample = { tk, q -> inspectedEntry = null; onOpenTool(tk, q) },
        )
    }

    val searchHits = remember(query, selectedCategory) {
        if (query.isBlank()) emptyList()
        else HelpSearchEngine.search(query, categoryFilter = selectedCategory, limit = 25)
    }
    val browseEntries = remember(selectedCategory) {
        if (selectedCategory == null) HelpRegistry.allEntries else HelpRegistry.entriesByCategory(selectedCategory!!)
    }
    val filteredExamples = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) HelpRegistry.practicalExamples
        else HelpRegistry.practicalExamples.filter {
            it.title.lowercase().contains(q) || it.domain.lowercase().contains(q) || it.scenario.lowercase().contains(q)
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Tab switcher
        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Guides (22)") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Examples (${HelpRegistry.practicalExamples.size})") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("What's New") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeTab == 0 || activeTab == 1) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ask \"How do I ...?\" or search any tool") },
                        placeholder = { Text("e.g., How do I calculate specific gravity?") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear") }
                            }
                        },
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All 22 Categories") })
                            HelpCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat.label) },
                                )
                            }
                        }
                    }

                    if (query.isNotBlank()) {
                        item {
                            Text("${searchHits.size} offline help match(es)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        items(searchHits, key = { it.entry.featureId }) { hit ->
                            HelpEntrySummaryCard(
                                entry = hit.entry,
                                matchedQuestion = hit.matchedQuestion,
                                onInspect = { inspectedEntry = hit.entry },
                                onOpenTool = { tk -> onOpenTool(tk, "") },
                            )
                        }
                    } else {
                        item {
                            Text(
                                "${browseEntries.size} detailed offline guides · 100% tool coverage across all workspaces",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(browseEntries, key = { it.featureId }) { entry ->
                            HelpEntrySummaryCard(
                                entry = entry,
                                matchedQuestion = null,
                                onInspect = { inspectedEntry = entry },
                                onOpenTool = { tk -> onOpenTool(tk, "") },
                            )
                        }
                    }

                    // Community & Testing Assistant footer card
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Community, Testing & Support", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Need help from fellow gemologists and jewelers, or want to run the structured device checklist?",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                ResponsiveActionRow {
                                    OutlinedButton(
                                        onClick = { ProjectContactConfig.telegramChannelUrl?.let { openUrlGracefully(context, it) } },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel("Telegram Community") }
                                    Button(
                                        onClick = onOpenTestingAssistant,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel("Testing Assistant") }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            "15 independently verified offline demonstration examples. Tap Copy Inputs or Load Example without overwriting saved records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(filteredExamples, key = { it.id }) { ex ->
                        PracticalExampleCard(
                            example = ex,
                            onCopy = {
                                context.getSystemService(ClipboardManager::class.java)
                                    ?.setPrimaryClip(ClipData.newPlainText(ex.title, ex.copyableInputSummary()))
                                Toast.makeText(context, "Demo inputs copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            onLoadExample = {
                                val tk = ex.launchToolkit?.let { name -> Toolkit.entries.firstOrNull { it.name == name } }
                                if (tk != null) onOpenTool(tk, ex.launchQuery.orEmpty())
                            },
                        )
                    }
                }

                else -> {
                    items(HelpRegistry.whatsNewReleases, key = { it.versionCode }) { rel ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("v${rel.versionName} (Build ${rel.versionCode}) — ${rel.headline}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(rel.summary, style = MaterialTheme.typography.bodySmall)
                                rel.highlights.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpEntrySummaryCard(
    entry: FeatureHelpEntry,
    matchedQuestion: String?,
    onInspect: () -> Unit,
    onOpenTool: (Toolkit) -> Unit,
) {
    val targetToolkit = remember(entry.featureId) {
        val reg = FeatureRegistry.byId[entry.featureId]
        val dest = reg?.destination
        if (dest is UniversalDestination.Tool) Toolkit.entries.firstOrNull { it.name == dest.toolkitName } else null
    }
    OutlinedCard(onClick = onInspect, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(entry.category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (matchedQuestion != null) {
                Text("Answers: \"$matchedQuestion\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }
            Text(entry.briefSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ResponsiveActionRow {
                TextButton(onClick = onInspect, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("Read Guide")
                }
                if (targetToolkit != null) {
                    TextButton(onClick = { onOpenTool(targetToolkit) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        NoWrapLabel("Open Tool")
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Help & Guidance section inside Settings.
 * All 4 toggles default to enabled; Reset First-Use Guidance clears ONLY seenFeatureHints
 * and NEVER deletes user data, favorites, pins, dossiers, inclusion plots, or testing records.
 */
@Composable
internal fun HelpAndGuidanceSettingsSection(
    preferences: AtlasPreferences,
    personal: PreferencesRepository,
    onReplayIntro: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenWhatsNew: () -> Unit,
) {
    val context = LocalContext.current
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Help & Guidance", style = MaterialTheme.typography.titleMedium)
            Text(
                "Customize inline hints and examples. The toolbar '?' Help icon always remains available on every screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GuidanceSwitchRow(
                title = "Guided Assistance",
                subtitle = "Master switch for inline first-use guidance hints",
                checked = preferences.guidedAssistanceEnabled,
                onCheckedChange = { v -> personal.update { it.copy(guidedAssistanceEnabled = v) } },
            )
            GuidanceSwitchRow(
                title = "Contextual Tips",
                subtitle = "Show dismissible first-use tips when opening a tool for the first time",
                checked = preferences.contextualTipsEnabled,
                onCheckedChange = { v -> personal.update { it.copy(contextualTipsEnabled = v) } },
            )
            GuidanceSwitchRow(
                title = "Practical Examples",
                subtitle = "Show verified demo calculation & workflow examples in Help",
                checked = preferences.practicalExamplesEnabled,
                onCheckedChange = { v -> personal.update { it.copy(practicalExamplesEnabled = v) } },
            )
            GuidanceSwitchRow(
                title = "What's New",
                subtitle = "Show release highlights once after updating to a new version",
                checked = preferences.whatsNewEnabled,
                onCheckedChange = { v -> personal.update { it.copy(whatsNewEnabled = v) } },
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ResponsiveActionRow {
                OutlinedButton(onClick = onOpenHelpCenter, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("Help Center & Guide")
                }
                OutlinedButton(onClick = onOpenWhatsNew, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("What's New")
                }
                OutlinedButton(onClick = onReplayIntro, modifier = Modifier.heightIn(min = 48.dp)) {
                    NoWrapLabel("Replay Intro")
                }
                OutlinedButton(
                    onClick = {
                        personal.update { it.copy(seenFeatureHints = emptySet()) }
                        Toast.makeText(
                            context,
                            "First-use guidance hints reset (no user data, pins, dossiers, or plots affected)",
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    NoWrapLabel("Reset Hints")
                }
            }
        }
    }
}

@Composable
private fun GuidanceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
