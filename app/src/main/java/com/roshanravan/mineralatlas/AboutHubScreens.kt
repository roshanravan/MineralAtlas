package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class AboutSection(val title: String, val subtitle: String) {
    AboutMineralAtlas("About MineralAtlas", "Scientific purpose & offline-first architecture"),
    AboutCreator("About the Creator", "Farshid Roshanravan · Biography, expertise & affiliations"),
    ResearchPublications("Research & Publications", "Verified open-access articles, guides & industry studies"),
    EducationalMindMaps("Educational Mind Maps", "Visual knowledge maps & timelines"),
    SoftwareProjects("Software & Technology Projects", "MineralAtlas, Pocket Minerals & public repositories"),
    ProjectHistory("Project History", "2009 Pocket Minerals · 2026 MineralAtlas · Future"),
    MissionPhilosophy("Mission & Philosophy", "Independent scientific rigor & practical accessibility"),
    ContactSupport("Contact & Support", "Feedback, bug report template, Telegram & developer inquiries"),
    BetaFeedback("Beta Testing & Feedback", "Structured bug, scientific accuracy, UX & feature reports"),
    ScientificCorrections("Scientific Corrections & Contributions", "How to report data or scientific refinements"),
    OpenSource("Open-Source Project", "Apache 2.0 public release, source code & attribution"),
    ScientificAcknowledgments("Scientific Acknowledgments", "Distinction of software, publications & references"),
    ScientificDatabaseInfo("Scientific Database Information", "Offline catalog coverage, diagnostic datasets & edition summary"),
    LicensesCopyright("Licenses & Copyright", "Software copyright, third-party notices & licenses"),
    PrivacyOffline("Privacy & Offline Architecture", "Offline-first core, opt-in network features & zero telemetry"),
    VersionHistory("Version History", "Verified milestones from v0.1.0 to v${BuildConfig.VERSION_NAME}"),
}

@Composable
private fun rememberCreatorAssetBitmap(assetPath: String): Bitmap? {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(null, context, assetPath) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
        }
    }
    return bmp
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Link", url))
        Toast.makeText(context, "No browser available — link copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}

private fun openEmailClient(context: Context, email: String, subject: String = "MineralAtlas Inquiry") {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:$email?subject=${android.net.Uri.encode(subject)}".toUri()
    }
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("MineralAtlas Email", email))
        Toast.makeText(context, "No email app available — $email copied", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun CoffeeCupGlyph(modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        // Cup body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.34f),
            size = Size(w * 0.54f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke),
        )
        // Handle
        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.42f),
            size = Size(w * 0.24f, h * 0.26f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Saucer line
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.86f),
            end = Offset(w * 0.78f, h * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        // Gentle steam wisps
        drawLine(tint.copy(alpha = 0.75f), Offset(w * 0.32f, h * 0.24f), Offset(w * 0.35f, h * 0.12f), stroke * 0.85f, StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.75f), Offset(w * 0.50f, h * 0.24f), Offset(w * 0.53f, h * 0.12f), stroke * 0.85f, StrokeCap.Round)
    }
}

/**
 * Brief, non-blocking branded startup overlay shown smoothly after the native Android splash screen.
 * Automatically fades out without requiring user dismissal; tapping anywhere skips immediately.
 * Never shows the creator's photograph on regular launches.
 */
@Composable
internal fun BrandedStartupOverlay(
    visible: Boolean,
    isDark: Boolean,
    isAmoled: Boolean,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(1350L)
            onDismiss()
        }
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        val bgBrush = when {
            isAmoled -> Brush.verticalGradient(listOf(Color.Black, Color(0xFF040A12), Color.Black))
            isDark -> Brush.verticalGradient(listOf(Color(0xFF07111F), Color(0xFF0C1A2E), Color(0xFF07111F)))
            else -> Brush.verticalGradient(listOf(Color(0xFFF3F7FB), Color(0xFFE7F0F7), Color(0xFFF3F7FB)))
        }
        val titleColor = if (isDark || isAmoled) Color(0xFFF1F6FB) else Color(0xFF0D2137)
        val accentColor = if (isDark || isAmoled) Color(0xFF47D7F3) else Color(0xFF0E6075)
        val mutedColor = if (isDark || isAmoled) Color(0xFF9FB4C7) else Color(0xFF435B71)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .clickable(onClickLabel = "Continue to MineralAtlas") { onDismiss() }
                .padding(horizontal = 28.dp, vertical = 36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.mineralatlas_crystal),
                    contentDescription = "MineralAtlas logo",
                    modifier = Modifier.size(92.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    ProjectIdentity.APP_NAME,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                )
                Text(
                    ProjectIdentity.SUBTITLE_UPPER,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider(
                    modifier = Modifier.width(64.dp).padding(vertical = 10.dp),
                    color = accentColor.copy(alpha = 0.45f),
                )
                Text("Founded & Created by", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                Text(
                    ProjectIdentity.CREATOR_NAME,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    ProjectIdentity.CREATOR_STARTUP_ROLES,
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "${ProjectIdentity.ORIGIN_LINE}\n${ProjectIdentity.TIMELINE_LINE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    ProjectIdentity.IDENTITY_NOTE,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Optional, concise, skippable first-launch welcome experience shown once on fresh installs.
 * Upgrading users from previous builds skip this automatically.
 */
@Composable
internal fun FirstLaunchWelcomeScreen(onContinue: () -> Unit) {
    val portrait = rememberCreatorAssetBitmap("creator/creator_portrait.webp")
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onContinue) { Text("Skip") }
            }
            Image(
                painter = painterResource(R.drawable.mineralatlas_crystal),
                contentDescription = "MineralAtlas logo",
                modifier = Modifier.size(64.dp),
            )
            Text(
                "Welcome to ${ProjectIdentity.APP_NAME}",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                ProjectIdentity.SUBTITLE,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                "An independent, offline-first scientific reference and professional gemological toolkit combining mineral encyclopedias, diagnostic identification, weight and optical calculators, diamond cut geometry, and curated terminology.",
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
                            modifier = Modifier.size(72.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.titleSmall)
                        Text(ProjectIdentity.CREATOR_ROLE, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                        Text("${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ProjectIdentity.TIMELINE_LINE, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(
                ProjectIdentity.TAGLINE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text("Explore MineralAtlas")
            }
        }
    }
}

@Composable
private fun CreatorFullPhotoDialog(onDismiss: () -> Unit) {
    val fullBmp = rememberCreatorAssetBitmap("creator/creator_full.webp")
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.94f)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFB5C7D8))
                    }
                    TextButton(onClick = onDismiss) { NoWrapLabel("Close", style = LocalTextStyle.current.copy(color = Color(0xFF47D7F3))) }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
                                zoom = nextZoom
                                pan = if (nextZoom <= 1.01f) Offset.Zero else pan + panChange
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (fullBmp != null) {
                        Image(
                            bitmap = fullBmp.asImageBitmap(),
                            contentDescription = "Full photograph of ${ProjectIdentity.CREATOR_NAME}",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(scaleX = zoom, scaleY = zoom, translationX = pan.x, translationY = pan.y),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text("Photograph unavailable", color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutHub(
    repository: ScienceRepository,
    onSection: (AboutSection) -> Unit,
    onReplayWelcome: () -> Unit,
    onOpenTestingAssistant: () -> Unit = {},
) {
    val context = LocalContext.current
    val datasetRevision by produceState<String?>(null, repository) {
        value = try { repository.datasetVersion() } catch (_: Exception) { null }
    }
    val isPrivate = datasetRevision != null || repository.gemPropertyAtlas is AtlasData.Ready
    val buildInfo = remember(context, isPrivate, datasetRevision) {
        readInstalledBuildInfo(context, isPrivate, datasetRevision)
    }
    val portrait = rememberCreatorAssetBitmap("creator/creator_portrait.webp")
    var showFullPhoto by rememberSaveable { mutableStateOf(false) }

    if (showFullPhoto) CreatorFullPhotoDialog { showFullPhoto = false }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. About MineralAtlas
        item {
            Text("About MineralAtlas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.mineralatlas_crystal),
                            contentDescription = "MineralAtlas logo",
                            modifier = Modifier.size(56.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ProjectIdentity.APP_NAME, style = MaterialTheme.typography.headlineSmall)
                            Text(ProjectIdentity.SUBTITLE, style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary)
                            Text(ProjectIdentity.TIMELINE_LINE, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                    Text(
                        "Version ${buildInfo.versionName} (Build ${buildInfo.versionCode}) · ${buildInfo.status}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        buildInfo.edition + (buildInfo.datasetRevision?.let { " · Catalog rev. $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val deviceInfoText = remember(buildInfo) {
                        formatDiagnosticDeviceInfo(buildInfo, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CopyValue(deviceInfoText, "Copy version & device info")
                        TextButton(onClick = onReplayWelcome) { Text("Replay Welcome Intro") }
                    }
                }
            }
        }

        // 2. About the Creator
        item {
            Text("About the Creator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedCard(onClick = { onSection(AboutSection.AboutCreator) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (portrait != null) {
                        Image(
                            bitmap = portrait.asImageBitmap(),
                            contentDescription = "Portrait of ${ProjectIdentity.CREATOR_NAME} (tap to view full photo)",
                            modifier = Modifier
                                .size(78.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { showFullPhoto = true },
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.titleMedium)
                        Text(ProjectIdentity.CREATOR_IDENTITY_LINE, style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text("${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ProjectIdentity.CREATOR_PERSONAL_TAGLINE, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 3. Community & Feedback
        item {
            Text("Community & Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Connect with fellow gemologists, jewelers, mineralogists, and beta testers for releases, scientific discussions, and feedback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProjectContactConfig.telegramChannelUrl?.let { tgUrl ->
                        Button(
                            onClick = { openExternalUrl(context, tgUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Join the MineralAtlas Community (Telegram)") }
                    }
                    ResponsiveActionRow {
                        OutlinedButton(
                            onClick = { onSection(AboutSection.BetaFeedback) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Report a Bug / Suggest") }
                        OutlinedButton(
                            onClick = onOpenTestingAssistant,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Testing Assistant") }
                    }
                }
            }
        }

        // 4. Developer & Open-Source Projects
        item {
            Text("Developer & Open-Source Projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Explore verified open-access gemological articles, visual mind maps, and public software projects by ${ProjectIdentity.CREATOR_NAME}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { openExternalUrl(context, ProjectContactConfig.githubProfileUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Explore My GitHub Projects (github.com/roshanravan)") }
                    if (ProjectContactConfig.isRepositoryPublic) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, ProjectContactConfig.mineralAtlasRepoUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("View MineralAtlas Source Repository") }
                    }
                    ResponsiveActionRow {
                        TextButton(onClick = { onSection(AboutSection.ResearchPublications) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("Research & Articles")
                        }
                        TextButton(onClick = { onSection(AboutSection.EducationalMindMaps) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            NoWrapLabel("Mind Maps")
                        }
                    }
                }
            }
        }

        // 5. Support Independent Development (Tasteful Voluntary Ko-fi Support; omitted in Play flavor)
        if (BuildConfig.ENABLE_KOFI_LINK) {
            item {
                Text("Support Independent Development", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            CoffeeCupGlyph(Modifier.size(28.dp))
                            Text("Optional Creator Support", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            ProjectIdentity.SUPPORT_DESCRIPTION,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { openExternalUrl(context, ProjectContactConfig.koFiUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Buy Me a Coffee (ko-fi.com/${ProjectContactConfig.koFiUsername})") }
                    }
                }
            }
        }

        // 6. Contact Information
        item {
            Text("Contact Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val email = ProjectContactConfig.confirmedEmail.orEmpty()
                    Text("Direct Developer Email: $email", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "For scientific corrections, technical support, research inquiries, or creator correspondence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { if (email.isNotBlank()) openEmailClient(context, email) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Contact the Developer") }
                }
            }
        }

        // Detailed Reference & Governance Sections
        item {
            Text("Documentation, Databases & Legal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        items(AboutSection.entries, key = { it.name }) { section ->
            val dynamicSubtitle = if (section == AboutSection.VersionHistory) {
                "Verified milestones from v0.1.0 to v${buildInfo.versionName}"
            } else {
                section.subtitle
            }
            OutlinedCard(onClick = { onSection(section) }, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(section.title, style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text(dynamicSubtitle, style = MaterialTheme.typography.bodySmall) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutDetailScreen(
    section: AboutSection,
    repository: ScienceRepository,
    onOpenTestingAssistant: () -> Unit = {},
) {
    val context = LocalContext.current
    val portfolio by produceState<CreatorPortfolio?>(null, context) {
        value = withContext(Dispatchers.IO) { loadCreatorPortfolio(context) }
    }
    val datasetRevision by produceState<String?>(null, repository) {
        value = try { repository.datasetVersion() } catch (_: Exception) { null }
    }
    val isPrivate = datasetRevision != null || repository.gemPropertyAtlas is AtlasData.Ready
    val buildInfo = remember(context, isPrivate, datasetRevision) {
        readInstalledBuildInfo(context, isPrivate, datasetRevision)
    }

    when (section) {
        AboutSection.AboutMineralAtlas -> ToolPage {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.mineralatlas_crystal), "MineralAtlas logo", Modifier.size(52.dp))
                Column {
                    Text(ProjectIdentity.APP_NAME, style = MaterialTheme.typography.headlineSmall)
                    Text(ProjectIdentity.SUBTITLE, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            ProjectIdentity.aboutMineralAtlasParagraphs.forEach { para ->
                Text(para, style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
            Text("Current implemented scope (v${buildInfo.versionName} · Build ${buildInfo.versionCode})", style = MaterialTheme.typography.titleSmall)
            Text(
                "5 streamlined primary workspaces (Discover, Identify, Gemology, Jewelry, Tools) plus the full Mineralogy Encyclopedia (4,144 minerals with bidirectional gemstone links), 90 registered Universal Tool Finder destinations, 91-gemstone encyclopedia, Quick/Gemology/Mineralogy Identification, Diamond/Fancy Diamond/Recut/Pricing/Pearl/Optics/Spectroscopy/UV/Refractometer/Treatments/Origins/Trade Color Labs, 60 Precious Metals & Jeweler's Calculators, 208 Jewelry Design/Settings/Anatomy profiles, 42 Jewelry History eras & Period Assistant, 12 overhauled Interactive Knowledge Maps, GIA DDG-11 Inclusion Plotter (PNG/SVG/PDF), Unified Examination Workbench (PDF/JSON backup), 22-category Offline Help Center & 14-category In-App Testing Assistant.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Version ${buildInfo.versionName} (Build ${buildInfo.versionCode}) · ${buildInfo.status} · ${buildInfo.edition}",
                style = MaterialTheme.typography.labelMedium,
            )
        }

        AboutSection.AboutCreator -> {
            val portrait = rememberCreatorAssetBitmap("creator/creator_portrait.webp")
            var showFull by rememberSaveable { mutableStateOf(false) }
            if (showFull) CreatorFullPhotoDialog { showFull = false }
            ToolPage {
                if (portrait != null) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .aspectRatio(0.82f)
                                .clickable(onClickLabel = "View full creator photograph") { showFull = true },
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Image(
                                bitmap = portrait.asImageBitmap(),
                                contentDescription = "Portrait of ${ProjectIdentity.CREATOR_NAME}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    Text(
                        "Tap photograph to view full size",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.headlineSmall)
                Text(ProjectIdentity.CREATOR_ROLE, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(ProjectIdentity.AFFILIATION, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(ProjectIdentity.CREATOR_FULL_ROLES, style = MaterialTheme.typography.bodySmall)
                Text(ProjectIdentity.LOCATION, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                Text("Biography", style = MaterialTheme.typography.titleMedium)
                ProjectIdentity.creatorBiographyParagraphs.forEach { para ->
                    Text(para, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(
                        ProjectIdentity.TAGLINE,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                HorizontalDivider()
                Text("Professional Expertise", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProjectIdentity.professionalExpertise.forEach { item ->
                        AssistChip(onClick = {}, label = { Text(item) })
                    }
                }
                HorizontalDivider()
                Text("Professional Affiliations", style = MaterialTheme.typography.titleMedium)
                ProjectIdentity.professionalAffiliations.forEach { org ->
                    Text("• $org", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Listed strictly as personal professional memberships of Farshid Roshanravan. Neither the DDC nor the WFDB sponsors, endorses, or certifies MineralAtlas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AboutSection.ResearchPublications -> {
            var query by rememberSaveable { mutableStateOf("") }
            var selectedCategory by rememberSaveable { mutableStateOf("All") }
            val pubs = portfolio?.publications.orEmpty()
            val categories = remember(pubs) { listOf("All") + pubs.map { it.category }.distinct().sorted() }
            val filtered = remember(pubs, query, selectedCategory) {
                pubs.filter { (selectedCategory == "All" || it.category == selectedCategory) && it.matches(query) }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text("Independent open-access research, guides, and industry analyses authored by ${ProjectIdentity.CREATOR_NAME}. Metadata is stored locally offline; links open your external browser on tap.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search publications, topics or categories") })
                }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { cat ->
                            FilterChip(selectedCategory == cat, { selectedCategory = cat }, label = { Text(cat) })
                        }
                    }
                }
                item {
                    Text("${filtered.size} verified public publications", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(filtered, key = CreatorPublication::id) { pub ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(pub.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${pub.category} · ${pub.type} · ${pub.date}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(pub.abstract, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Author: ${pub.author} · ${pub.platform}" + if (pub.hasMindMap) " · Includes visual mind map" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { openExternalUrl(context, pub.url) },
                                contentPadding = PaddingValues(0.dp),
                            ) { Text("Open verified publication on GitHub") }
                        }
                    }
                }
            }
        }

        AboutSection.EducationalMindMaps -> {
            var query by rememberSaveable { mutableStateOf("") }
            var selectedCat by rememberSaveable { mutableStateOf("All") }
            val maps = portfolio?.mindMaps.orEmpty()
            val categories = remember(maps) { listOf("All") + maps.map { it.category }.distinct().sorted() }
            val filtered = remember(maps, query, selectedCat) {
                maps.filter { (selectedCat == "All" || it.category == selectedCat) && it.matches(query) }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        "Verified visual knowledge maps and timelines published by ${ProjectIdentity.CREATOR_NAME}. These maps are currently published as interactive Mermaid diagrams in public GitHub repositories; exported local image assets will display with offline zoom and pan as supplied.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search mind maps or subjects") })
                }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { cat ->
                            FilterChip(selectedCat == cat, { selectedCat = cat }, label = { Text(cat) })
                        }
                    }
                }
                item {
                    Text("${filtered.size} verified visual knowledge maps", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(filtered, key = CreatorMindMap::id) { map ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(map.title, style = MaterialTheme.typography.titleSmall)
                            Text("${map.category} · ${map.format}", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                            Text(map.description, style = MaterialTheme.typography.bodySmall)
                            TextButton(
                                onClick = { openExternalUrl(context, map.url) },
                                contentPadding = PaddingValues(0.dp),
                            ) { Text("Open interactive mind map on GitHub") }
                        }
                    }
                }
            }
        }

        AboutSection.SoftwareProjects -> ToolPage {
            Text("Software & Technology Projects", style = MaterialTheme.typography.headlineSmall)
            Text("Verified software projects developed by ${ProjectIdentity.CREATOR_NAME}. Private repositories and internal branches are excluded.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            portfolio?.softwareProjects.orEmpty().forEach { proj ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(proj.name, style = MaterialTheme.typography.titleMedium)
                        Text("${proj.period} · ${proj.platform}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text(proj.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(proj.description, style = MaterialTheme.typography.bodySmall)
                        proj.url?.let { link ->
                            TextButton(onClick = { openExternalUrl(context, link) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Open public repository on GitHub")
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { openExternalUrl(context, ProjectIdentity.GITHUB_PROFILE_URL) }) {
                Text("Visit public GitHub profile (github.com/roshanravan)")
            }
        }

        AboutSection.ProjectHistory -> ToolPage {
            Text("Project History", style = MaterialTheme.typography.headlineSmall)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("2009 — Pocket Minerals", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Original scientific mineral reference application developed for Windows and Windows Mobile by Farshid Roshanravan.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("2026 — MineralAtlas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Reimagined as a modern Android-first scientific reference and professional gemological workstation.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Future — Cross-platform MineralAtlas (Planned)", style = MaterialTheme.typography.titleMedium)
                    Text("Potential future expansion to iOS, iPadOS and desktop platforms via Kotlin Multiplatform and Compose Multiplatform following stable Android releases and explicit project owner approval. Not currently available.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        AboutSection.MissionPhilosophy -> ToolPage {
            Text("Mission & Philosophy", style = MaterialTheme.typography.headlineSmall)
            Text(ProjectIdentity.TAGLINE, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text("MineralAtlas is guided by four core principles:", style = MaterialTheme.typography.bodyMedium)
            Text("• Scientific Integrity: Distinguish sourced measurements, empirical approximations, and historical trade terms without fabricating missing data.", style = MaterialTheme.typography.bodyMedium)
            Text("• Offline-First Reliability: Keep databases, identification engines, calculators, cut geometry, and dictionaries fully usable at the bench, at trade shows, or in the field without network access.", style = MaterialTheme.typography.bodyMedium)
            Text("• Practical Accessibility: Present complex mineralogical and gemological knowledge clearly for gemologists, appraisers, dealers, collectors, researchers, and students.", style = MaterialTheme.typography.bodyMedium)
            Text("• Transparent Provenance: Preserve internal scientific citations and source traceability while keeping the mobile interface clean and uncluttered.", style = MaterialTheme.typography.bodyMedium)
        }

        AboutSection.ContactSupport, AboutSection.ScientificCorrections -> ToolPage {
            Text(section.title, style = MaterialTheme.typography.headlineSmall)
            val confirmed = ProjectContactConfig.confirmedEmail
            if (confirmed != null) {
                Text("Official project contact: $confirmed", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { openExternalUrl(context, "mailto:$confirmed") }) { Text("Compose email") }
            } else {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dedicated project email pending confirmation", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "A dedicated MineralAtlas contact address will be activated once confirmed by the project owner. During Closed Beta, please share feedback and scientific corrections directly with the project owner using the copied report template below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text("Planned contact categories", style = MaterialTheme.typography.titleSmall)
            ProjectContactConfig.contactCategories.forEach { cat ->
                Text("• $cat", style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
            Text("Closed Beta Feedback & Bug Reporting", style = MaterialTheme.typography.titleSmall)
            Text(
                "MineralAtlas contains zero analytics, telemetry, or automatic crash reporting. Testers voluntarily share feedback using the non-sensitive diagnostic summary or bug report template below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val deviceInfo = remember(buildInfo) {
                formatDiagnosticDeviceInfo(buildInfo, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT)
            }
            val bugTemplate = remember(buildInfo) {
                formatBugReportTemplate(buildInfo, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CopyValue(deviceInfo, "Copy version & device info")
                CopyValue(bugTemplate, "Copy bug report template")
            }
        }

        AboutSection.BetaFeedback -> BetaFeedbackScreen(
            buildInfo = buildInfo,
            onOpenTestingAssistant = onOpenTestingAssistant,
        )

        AboutSection.OpenSource -> ToolPage {
            Text("Open-Source Project", style = MaterialTheme.typography.headlineSmall)
            Text(
                "MineralAtlas software is licensed under the Apache License 2.0 and built with an offline-first scientific architecture.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Current release: v${buildInfo.versionName} (Build ${buildInfo.versionCode}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Software source code, original creator educational resources, and third-party scientific references are maintained with clear attribution boundaries.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        AboutSection.ScientificAcknowledgments -> ToolPage {
            Text("Scientific Acknowledgments", style = MaterialTheme.typography.headlineSmall)
            Text(
                "MineralAtlas maintains clear boundaries between software, creator-authored works, and third-party scientific resources. MineralAtlas does not claim ownership of third-party scientific content and does not imply endorsement by any referenced institution.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val blocks = listOf(
                "MineralAtlas Software" to "Independent Android software written in Kotlin and Jetpack Compose by Farshid Roshanravan.",
                "Original Project Resources" to "Independently authored dictionary fundamentals, outline measurement schematics, branding artwork, and calculator implementations.",
                "Creator-Authored Publications" to "Open-access gemological guides, market analyses, and knowledge maps published by Farshid Roshanravan on GitHub.",
                "Museum Photographs & Graphical Resources" to "Historical Pocket Minerals catalog documentation identifies specimen photographs from the Natural History Museum of Los Angeles County where credited.",
                "Optional Market & Pricing Providers" to "Precious metal reference links open Kitco externally in your browser. Diamond Price Calculator supports user-supplied or authorized subscription price lists (Rapaport Price List is proprietary to the Rapaport Group; MineralAtlas is independent and not affiliated with or endorsed by Rapaport).",
                "Third-Party Software Dependencies" to "AndroidX, Jetpack Compose, Material 3, Navigation Compose, and Kotlin standard libraries under their respective open-source licenses.",
            )
            blocks.forEach { (heading, body) ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        AboutSection.ScientificDatabaseInfo -> {
            val idCatalog by produceState<List<IdentificationRecord>?>(null, repository) {
                value = try { withContext(Dispatchers.IO) { repository.identificationCatalog() } } catch (_: Exception) { null }
            }
            val calCatalog by produceState<CalibratedCatalogData?>(null, context) {
                value = withContext(Dispatchers.IO) { loadCalibratedCatalog(context) }
            }
            val cuts by produceState<List<CutReference>>(emptyList(), context) {
                value = withContext(Dispatchers.IO) { loadCutManifest(context) }
            }
            ToolPage {
                Text("Scientific Database Information", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Internal offline dataset summaries for ${buildInfo.edition}. All databases and references run locally with zero network access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Installed Edition & Revisions", style = MaterialTheme.typography.titleSmall)
                        Text("Edition: ${buildInfo.edition}", style = MaterialTheme.typography.bodySmall)
                        buildInfo.datasetRevision?.let {
                            Text("Mineral catalog revision: $it", style = MaterialTheme.typography.bodySmall)
                        }
                        calCatalog?.let { cal ->
                            Text(
                                "Calibrated gemstone catalog: ${cal.gemstones.size} gemstones · ${cal.records.size} calibrated records · ${cal.sources.size} reference sources",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        val atlasData = repository.gemPropertyAtlas
                        if (atlasData is AtlasData.Ready) {
                            Text("Gem Property Atlas: ${atlasData.materials.size} material rows", style = MaterialTheme.typography.bodySmall)
                        }
                        if (cuts.isNotEmpty()) {
                            val classicCount = cuts.count { it.isClassicIllustration }
                            val sideProfileCount = cuts.count { it.isClassicIllustration && it.hasSideProfile }
                            val technicalCount = cuts.size - classicCount
                            val historicCount = cuts.count { it.isHistoricCategory }
                            val tableCount = cuts.count { it.tablePercent != null }
                            val summary = if (classicCount > 0) {
                                "Diamond Shapes & Cuts: ${cuts.size} verified drawings ($classicCount Classic Illustrations · $sideProfileCount Side Profiles · $technicalCount Technical Line Drawings · $historicCount Antique & Historic · $tableCount with verified table %)"
                            } else {
                                "Diamond Shapes & Cuts: ${cuts.size} verified individual drawings · $historicCount Antique & Historic · $tableCount with verified table %"
                            }
                            Text(summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                val records = idCatalog
                if (records != null) {
                    val propertyCounts = remember(records) {
                        Diagnostic.entries.map { prop ->
                            prop to records.sumOf { it.references(prop).size }
                        }.filter { it.second > 0 }
                    }
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Identification Catalog Coverage", style = MaterialTheme.typography.titleSmall)
                            Text("${records.size} eligible identification catalog records", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Specific gravity uses its own source readings. Legacy density is not used as specific gravity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            propertyCounts.forEach { (prop, count) ->
                                AdaptiveLabelValueRow(
                                    label = prop.label,
                                    value = "$count records",
                                    labelStyle = MaterialTheme.typography.bodySmall,
                                    valueStyle = MaterialTheme.typography.labelSmall,
                                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Identification Catalog", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Extended mineral and gemstone identification catalogs are not included in this build; all core calculators, encyclopedias, and laboratories remain fully offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        AboutSection.LicensesCopyright -> ToolPage {
            Text("Licenses & Copyright", style = MaterialTheme.typography.headlineSmall)
            Text("MineralAtlas Software Copyright © 2026 Farshid Roshanravan. Licensed under the Apache License, Version 2.0.",
                style = MaterialTheme.typography.bodyMedium)
            Text(
                "This copyright notice applies solely to the MineralAtlas software and original project resources authored by Farshid Roshanravan. It does not claim ownership over third-party scientific data, published literature, museum photographs, graphical archives, or open-source software dependencies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            Text("Third-Party Open-Source Software", style = MaterialTheme.typography.titleSmall)
            Text("• Kotlin & Kotlin Coroutines — Apache License 2.0\n• AndroidX Core, Activity, Navigation & Jetpack Compose / Material 3 — Apache License 2.0\n• JUnit 4 (test suite) — Eclipse Public License 1.0",
                style = MaterialTheme.typography.bodySmall)
        }

        AboutSection.PrivacyOffline -> ToolPage {
            Text("Privacy & Offline Architecture", style = MaterialTheme.typography.headlineSmall)
            Text("• Offline-First Scientific Core: All mineral & gemstone databases, identification engines, calculators, dictionaries, artwork, inclusion plotting, knowledge maps, and examination records operate 100% offline with zero network dependency.", style = MaterialTheme.typography.bodyMedium)
            Text("• Strictly Scoped Optional Networking: Android INTERNET and ACCESS_NETWORK_STATE permissions are declared exclusively for two optional user-controlled features — (1) Manual or opt-in Automatic Update Checks against official GitHub Releases metadata (OFF by default) and (2) optional authorized Diamond Price List retrieval when configured by a licensed subscriber. No background network traffic occurs while disabled.", style = MaterialTheme.typography.bodyMedium)
            Text("• Local-Only User Data: Favorites, recently viewed items, search history, dictionary bookmarks, weight history, identification sessions, saved plots, examination dossiers, and preferences remain strictly on your device and are excluded from automatic cloud backup.", style = MaterialTheme.typography.bodyMedium)
            Text("• Zero Telemetry or Tracking: No analytics, advertising SDKs, account sign-in, or automatic crash reporting exist anywhere in MineralAtlas.", style = MaterialTheme.typography.bodyMedium)
            Text("• Explicit External Links: Links to official GitHub releases, Kitco precious metal reference pages, Telegram community, and voluntary creator support open your device’s external browser only when you explicitly tap them.", style = MaterialTheme.typography.bodyMedium)
        }

        AboutSection.VersionHistory -> ToolPage {
            Text("Version History", style = MaterialTheme.typography.headlineSmall)
            Text("Installed: ${buildInfo.versionName} (Build ${buildInfo.versionCode}) · ${buildInfo.status}",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val history = listOf(
                "v1.8.2 (Build 64)" to "Play Store Readiness (R8 + Flavors + Signed AAB), FileProvider Fix & Role Picker Polish (Official Single-Edition Full Release): enables R8 bytecode shrinking and resource shrinking (app/proguard-rules.pro) on release builds; introduces identical-identity github and play distribution flavors signed with the same permanent RSA-4096 production keystore (gating GitHub Releases APK updater and external Ko-fi support button via BuildConfig in play builds for Google Play policy compliance); adds signed Play App Bundle (.aab) + mapping.txt output alongside the GitHub Full Edition APK; fixes FileProvider cache paths in file_paths.xml (aml_kyc_exports/ and recut_exports/) for seamless AML/KYC and Diamond Recut PDF/JSON sharing; polishes Role Picker assignments (calc.formula mapped to Gemologist / Lab + Collector / Student; lab.plating_surface moved from Gemologist / Lab to Wholesaler / Dealer); and publishes a dedicated Privacy Policy page at roshanravan.omg.lol/MineralAtlas/privacy.html. Zero new Android permissions, zero runtime dependencies, and zero SQLite schema changes.",
                "v1.8.1 (Build 63)" to "Role Picker Mapping Fixes & Search Ranking Guardrails (Official Single-Edition Full Patch Release): fixes mismatched feature IDs in FeatureRegistry.rolesForFeature() so Wholesaler / Dealer and Appraiser properly prioritize Melee & Parcel Calculator (calc.parcel), Opal Laboratory (lab.opal_lab), Precious Metals & Alloy Calculators (lab.precious_metals), bench/fabrication calculators, Jewelry Design Atlases (atlas.*), and all Pearl & Fancy Diamond sub-tools (lab.pearl.*, lab.fancy_diamond.*); tightens Gemologist / Lab scope by excluding 9 commercial trade and bench/fabrication tools; adds a minimum relevance floor (baseScore >= 48) preventing weak description-only matches from outranking strong title/intent matches from other roles; introduces balanced \"Other Categories\" result slicing so high-relevance non-role tools remain visible when prioritized hits fill the window; and adds automated Role Picker ID-integrity and 5-role search regression tests. Zero new Android permissions, zero runtime dependencies, and zero SQLite schema changes (preserves SQLite v4 and all v1.8.0 features intact).",
                "v1.8.0 (Build 62)" to "Role Workspaces, App-Wide Copy-to-Clipboard & AML/KYC Companion v2 (Official Single-Edition Full Release): introduces soft Role Workspaces (Gemologist / Lab, Wholesaler / Dealer, Appraiser, Collector / Student, All Tools default) across First-Launch Onboarding, Discover, Universal Search (with \"Other Categories\" divider and zero hidden tools), and App Settings while preserving Recent & Pinned; rolls out consistent confirmation-toast Copy-to-Clipboard across ColorLab (Copy Summary & Copy Full Telemetry with CIELAB, OKLCH, Display P3, sRGB hex, and optics), AML/KYC (sensitive non-PII Copy Audit Snippet with Android 13+ EXTRA_IS_SENSITIVE = true), and all remaining qualifying calculators, labs, and trade tools; and upgrades AML / KYC Companion to v2 on a strictly additive SQLite v4 schema (54 tables, 78 triggers; full PBKDF2 + AES-256-GCM encrypted backup/restore) featuring Dealer Profile & 4 offline Blank Branded PDF Form Templates (zero buyer PII), scenario-driven checklists with hard-locked review gating, split-tender per-rail & optional user-defined rolling-window threshold evaluation (zero hardcoded statutory thresholds), immutable append-only compliance snapshots with automatic DOCUMENT_EXPIRED_REVIEW_REQUIRED staleness alerts, and Reviewed Compliance Dossier PDF/JSON exports stamped \"Internal Workflow Record — Not a Statutory Filing\".",
                "v1.7.2 (Build 61)" to "Classic Diamond Illustrations & Refinements (Official Single-Edition Full Release): restores all 50 individual classic pinkish diamond illustrations from original Plate I & Plate II EPS vector masters (with 49 clean isolated Crown/Girdle/Pavilion side-profile views, zero composite sheets) while preserving all 2,297 WMF-derived technical line drawings (2,347 total entries); sets Classic Illustrations as the default collection in Diamond Shapes & Cuts alongside Technical Line Drawings and All Illustrations with full view/shape/style filtering, plate-order and alphabetical/family/style sorting, and zoomable Complete Multi-View ↔ Side-Profile switching; integrates classic multi-view and side-profile templates directly into the Unified Inclusion Plotter (preserving all 2,270 technical templates, 446 verified pairs, and saved-plot compatibility with PNG/SVG/PDF export); embeds shared zero-duplication classic profile references across Diamond Recut & Yield Planner, Diamond Proportions, Colored Stone Cutting Quality Evaluator, and the Gemological Glossary; and updates the About Version History dynamically to cover v0.1.0 through v1.7.2.",
                "v1.7.1 (Build 60)" to "Responsive UI & Compatibility Update (Official Single-Edition Full Release): fixes the physical-device horizontal compression defect in Fancy Color Diamond Laboratory where 'Illustrative only' wrapped vertically beside 'GIA 27-Hue Circle & Special Categories', introduces the measurement-driven AdaptiveLabelValueRow primitive in ResponsiveLayout.kt, and resolves 20+ confirmed unweighted header, chip, and label/value wrapping hazards across FancyDiamondLab, OpticsLab, PearlLab, ExaminationWorkbench, ColoredStoneValuationPanel, PreciousMetalPriceRef, BirthstonesTraditions, DiamondPriceCalculator, TestingAssistant, and AboutHubScreens across 320–840+ dp widths, portrait/landscape, light/dark themes, and 85%–150% accessibility font scales. Preserves all v1.7.0 GemColor engines, SQLite v3 databases, user data, permissions, and permanent RSA-4096 signing compatibility.",
                "v1.7.0 (Build 59)" to "Consolidated GemColor Science, Watertight 7-Cut Procedural Facet Optics & Private Colored-Stone Valuation (Official Single-Edition Full Release): introduces the zero-dependency pure-Kotlin GemColorEngine (CIE 15:2018 XYZ/CIELAB/CIEDE2000, Bradford CAT, W3C OKLab/OKLCH, Display P3 gamut mapping, ASTM D1535-08 N1–N9 neutral grays, Planckian Illuminant A, 8-rule UV-Vis-NIR spectral validation, 157 ISO 4217 currencies, deterministic Gregorian leap-year validation); watertight 7-cut 303-facet ProceduralGemFacetCanvas integrated across ColorLab (31 GIA-aligned hues, Tone 0–10, Saturation 1–6 warm/cool, pairwise ΔE00 pinned swatches, expandable Cut-Optics Simulator), CutLibrary, ColoredStoneClarityScreen, ExaminationWorkbench, OriginsPhenomena, and AdvancedSpectroscopy; FancyDiamondLab D65 CIELAB/OKLCH & Compare ΔE00/ΔL*/ΔC*/Δh° telemetry; ASTM D1535 N1–N9 OpalLab neutral scale & Munsell N6 surrounds across ColorLab, FancyDiamondLab, OpalLab, and PearlLab; strictly additive SQLite schema_v3_upgrade.sql (47 -> 51 tables, 71 -> 75 triggers, optional Track 11 lab_report_id link, C04/C06 scalar export allowlist & AES-256-GCM v3 encrypted backup/restore); embedded Dual-Illuminant Color-Change (D65/D55 -> A) and Polarized Malus Pleochroism simulators; and Dealer Workbench user-private Colored-Stone Valuation Ledger (zero commercial prices bundled; WP-08 PhotoColorAnalyzer, VAL-01 RIT Munsell, and VAL-02 CIE CC BY-SA 4.0 remain disabled pending clearance).",
                "v1.5.0 (Build 57)" to "Unified Professional Gemology & Jewelry Trade Suite (Official Single-Edition Full Release): combines all 7 Production020 tracks (Shared Jewelry Record transactional SQLite store, Opal Laboratory, Advanced 7-Modality Spectroscopy, FTC 16 CFR Part 23 Trade Disclosure Checker, Professional Appraisal Companion, Dealer Inventory/Memo/Consignment Workbench, and Jewelry Taxonomy) with all 4 hardened Cycle II trade & lab companions (Trade Credit & Counterparty Risk, Brokerage & Trade Contract, AML/KYC Organizational Companion, and Multi-Lab Report Comparator) on an additive SQLite v2 schema (47 tables, 71 triggers).",
                "v1.3.0 (Build 56 — Internal Baseline)" to "Production020 Engineering Baseline (unpublished internal milestone folded into v1.5.0): implemented the 7 Production020 professional tracks (Shared Jewelry Record SQLite foundation, Opal Laboratory, Advanced Spectroscopy, Trade Disclosure Checker, Professional Appraisal Companion, Dealer Inventory/Memo/Consignment Workbench, and Jewelry Taxonomy) and verified all QA017C acceptance gates before unifying with Cycle II in v1.5.0.",
                "v1.2.1 (Build 55)" to "Mineralogy Navigation, Responsive Layout Correction, Dynamic Featured Specimens & Bidirectional Gemstone–Mineral Integration: fixed AdaptiveHeaderActionRow + ResponsiveChipFlow root-cause width starvation eliminating vertical character wrapping and List/Grid overlap in Mineralogy; renamed Explore to Mineralogy (Mineral Encyclopedia); reorganized bottom navigation to 5 evenly distributed workspaces (Discover, Identify, Gemology, Jewelry, Tools) with pinnable Mineralogy access from Discover, Global Search, Gemology, and related Gemstone Profiles; removed Mineral of the Day and upgraded Discover Featured Specimens to randomly select verified-photo minerals from the entire database per cold launch (minimizing consecutive-launch repeats while remaining stable throughout each session); added scientifically verified bidirectional linking across all 91 Gemstone Profiles and 4,144 Mineral Encyclopedia records (81 verified mineral/variety/mineraloid/series/aggregate links + 10 organic/natural-glass/synthetic profiles kept link-free); and upgraded Unified Global Search with Gemstone Profiles, Mineralogy, Dictionary, and Tools & References categories.",
                "v1.2.0 (Build 54)" to "Diamond Recut & Yield Planner + Inclusion Plotter Scientific Correction & Professional Editing Upgrade (Official Single-Edition Full Release): introduces the scientifically qualified Round Brilliant Diamond Recut & Yield Planner (6 modules: Geometry & Model-Consistency Check, Idealized 2D Meridional Containment & 57-Facet 3D Polyhedral Verification, Modeled Weight/Yield with independent Measurement Sensitivity Range and zero silent clamping, Commercial Weight Threshold Preservation, Synchronized Exact BigDecimal Financial Recut Analysis integrated with Diamond Price Calculator, and Non-Numerical Qualitative Examination Checklist with printable PDF/text export and explicit empirical-limitation disclosures); and overhauls the Unified Inclusion Plotter with all 26 GIA DDG-11 p. 20 standard plotting representations from the centralized InclusionPlotSymbolLibrary (exact Red #CD0D40, Green #00A786, Black #1A1A1A, and custom Blue #1565C0), 5 GIA Non-Plotted Characteristics comments, 10 editable vector drawing tools (Freehand, Line, Dashed Line, Curve, Circle, Polygon, Parallel Lines, Hatched Area, Dot, Text), uniform + optional independent X/Y resizing, rotation, duplication, Z-order, multi-select multicolored Grouping/Ungrouping, searchable vector-preview Symbol Picker, Reference Legend, and unified SVG/PNG/PDF export.",
                "v1.1.0 (Build 53)" to "Professional Diamond Pricing Workbench (Official Single-Edition Full Release): Traditional List 5 default pricing for all diamonds >= 6.00 ct (with actual weight total valuation and no artificial upper weight cap), optional 'Enable 10-Carat Price List' toggle (OFF by default, automatic fallback to List 5 when unavailable), blank initial carat weight on new sessions, horizontally scrollable snapping Discount/Premium Carousel Picker (1% & 0.5% precision, red/green/RAP color coding, optional haptic feedback, customizable Quick Presets, plus optional Horizontal Slider), customizable Quick Markup controls distinguishing Markup % from Margin %, collapsible Purchase Cost / Selling Price / Expenses / Gross & Net Profit calculator, SQLite v2 historical price list retention & date-to-date benchmark comparisons, Price List Management (List 5/List 10 inspection & user-owned SAF CSV export), enhanced Price Matrix & Memory (Restore Original vs. Recalculate Latest + notes/duplicate), and optional secondary currency conversion (USD always primary).",
                "v1.0.1 (Build 52)" to "Official Single-Edition Full Release & Post-Release UI Improvements: unified public distribution into one complete MineralAtlas Full Edition APK (MineralAtlas-v1.0.1-full.apk) with streamlined GitHub Releases & Obtainium update tracking; redesigned Discover homepage with measurement-driven Material-icon Quick Navigation tiles (Examination Workbench, Jewelry Identification, Recently Used persistent history with Clear History confirmation); customizable direct-launch Homepage Pinned Tools initialized with four defaults (Gemstone Weight Estimator, Diamond Price Calculator, Precious Metal Purity & Melt Value, Gem & Mineral Dictionary), Automatic/Grid/List modes, Collapse/Expand, searchable Add Tools across all 6 workspaces and 60 Jeweler's Lab calculators, Manage Pins reordering & Reset to Default Pins; and application-wide responsive layout audit across constrained horizontal action/chip rows.",
                "v1.0.0 (Build 49)" to "Official v1.0.0 Dual-Edition Release (Standard & Full): edition-aware GitHub Releases & Obtainium update checker routing Standard Edition strictly to *-standard.apk and Full Edition strictly to *-full.apk without cross-edition replacement.",
                "v1.0.0 (Build 48)" to "Official v1.0.0 Stable Release: streamlined Diamond Price Calculator with Login to Rapaport (default) using verified Rapaport subscriber username & password authentication, Round & Pear CSV downloads, sanitized connection diagnostics, Android Keystore encryption, and 4-mode provider selection (Login to Rapaport, Manual Pricing, CSV Import, Demo Pricing), plus production release signing support.",
                "v1.0.0 (Build 47)" to "Physical Acceptance Corrections: application-wide responsive layout system (eliminating character-by-character button wrapping at 85%–150% font scales across Settings, Font Customization, Update Checker, Diamond Price Calculator, Inclusion Plotter & all 6 workspaces); MA-008 unified 19-shape selector & compact Color/Clarity grids; MA-001 Diamond-first opening default (Round Brilliant 57% None-Culet side-by-side) & compact canvas-first header.",
                "v1.0.0 (Build 46)" to "Official v1.0.0 Release Candidate: Inclusion Plotter overhaul (verified Round Brilliant 57% None-Culet & Cushion Brilliant defaults, dual side-by-side Crown+Pavilion plotting, 446 verified pairs, culet/table filters, full-screen preview & personal defaults); Professional Diamond Price Calculator (exact BigDecimal bidirectional Discount/Net/Total solver, 19 shapes, Price Matrix, M+/MR/MC Memory, SAF CSV import with 100× protection & Keystore credential store); Precious Metal Market Price References (Kitco external links, Paste/Copy, shared USD/ozt storage across all 6 calculators); Font Customization & Accessibility (font scale, family, high contrast, ink presets & live scientific preview); Manual & Opt-In Application Update Checker (GitHub Releases metadata, OFF by default); UI scientific-citation decluttering; and release stabilization.",
                "v1.0.0-rc4 (Build 45)" to "Birthstones, Anniversaries & Gemstone Traditions: comprehensive 100% offline module featuring 12 modern/traditional/international birthstones (JA/AGTA/GIA, UK NAJ, Japan JJA 2021, Ayurvedic/Tibetan), 31 wedding anniversary milestones (Years 1–75) with precious metals, 12 zodiac signs, 4 seasons, 9 planetary/Vedic Navaratna traditions, 7 days-of-week associations, 16 historical symbolism profiles, 12 cultural traditions, and interactive Birthstone, Anniversary & Jewelry Gift Finders with local Favorites and direct cross-links.",
                "v1.0.0-rc3 (Build 44)" to "English-Only Content & Interface Standardization: standardized all application screens, references, help guides, and datasets in professional English; refactored Farshid Roshanravan's 2011 educational guide into the native 'Periods of Vintage & Estate Jewelry' reference with 10 descriptive historical sections and History Atlas cross-links; removed internal development notices from user-facing screens while preserving scientific limitations and source attribution.",
                "v1.0.0-rc2 (Build 43)" to "Dedicated Jewelry Workspace & 6-Workspace Adaptive Navigation (portrait NavigationBar + landscape NavigationRail), 100% tool-specific Offline Help System (22-category Help Center integrated into Universal Tool Finder, 15 verified Practical Examples, toolbar '?' Contextual Help, 5-step First-Launch Guide, What's New & non-destructive Reset Hints), Official Telegram Community (roshanravan.url.lol/mineralatlas) & optional voluntary Buy Me a Coffee support (ko-fi.com/roshanravan), and 14-category In-App Testing Assistant with TXT/CSV/JSON/PDF export.",
                "v1.0.0 (Build 42)" to "Stable Release Candidate: full milestone integration across 38 tools & laboratories, 60 validated Jeweler's Lab calculators, 208 Jewelry Design & Manufacturing profiles, 10 interactive Anatomy diagrams, 12 overhauled Visual Graph Knowledge Maps (748 nodes), Unified Gemstone & Diamond Inclusion Plotter (PNG/SVG/PDF export), and Unified Professional Examination Workbench with offline JSON backup/restore.",
                "v0.9.5 (Build 41)" to "Release Readiness & Offline Portability: dataset verification, accessibility polish, and unified Offline Backup & Restore for Examination Workbench Dossiers and Saved Inclusion Plots directly in Settings (local JSON via FileProvider/OpenDocument, zero cloud).",
                "v0.9.0 (Build 40)" to "Unified Professional Examination, Description, Condition & Provenance Workbench + Scientific Physics Enhancements: offline multi-gemstone & multi-metal dossiers, linked Inclusion Plots, observed purity stamps & signatures (text only), condition/damage/repairs logs, user-supplied provenance & local attachments, Cost & Value Worksheet (Markup vs. Gross Margin), printable multi-page PDF / Text / JSON Backup; plus Spectroscopy Unit & Raman Shift Converter, Fresnel/Brewster/Lapidary pavilion guide, Water-Temperature SG presets (15–30 °C), Knoop Hardness, and Melee Diamond Sieve-Size reference.",
                "v0.8.5 (Build 39)" to "Interactive Knowledge Maps Visual Graph Overhaul & Unified Gemstone & Diamond Inclusion Plotter: Radial Mind Map & Hierarchical Tree layouts with auto-fit centering, crisp labeled pills, centroid pinch-to-zoom, search/jump & full-screen mode; plus Unified Inclusion Plotter (Diamond, Colored Stone & Custom) with vector cut templates, custom diagram import, move/resize/rotate, freehand/line/curve, Undo/Redo, plot comparison & offline PNG/SVG/PDF export.",
                "v0.8.4 (Build 38)" to "Jewelry Design, Styles, Settings & Manufacturing Atlas: 208 illustrated searchable profiles (Styles, Settings with side-by-side comparison, Metal Surface Finishes, Plating/Coatings, Chains, Clasps & Findings, Decorative/Manufacturing Techniques & Enameling), 10 interactive pinch-to-zoom Jewelry Anatomy diagrams (50 Dictionary-linked hotspots), Periods of Vintage & Estate Jewelry (2011), and Professional Jewelry Description Builder.",
                "v0.8.3 (Build 37)" to "Precious Metals & Professional Jeweler's Laboratory: 60 validated calculators across 7 categories (Precious Metals & Alloys, Bracelets & Bangles, Necklaces & Chains, Earrings, Rings & Settings, Manufacturing & Bench, and Plating & Faraday Electrochemistry), live technical Canvas diagrams, offline calculation history, and 31-alloy Metallurgy Reference.",
                "v0.8.2 (Build 36)" to "Colored Gemstone Clarity, Cutting Quality & Interactive Inclusion Plotting: GIA Type I/II/III clarity across 63 mapped gemstones, face-up optical Cutting Quality Evaluator (windowing, extinction, pavilion bulge, symmetry, polish), and Crown/Pavilion Interactive Inclusion Plotter.",
                "v0.8.1 (Build 35)" to "Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types & Screening Expansion: 23-grade GIA D–Z scale, 11 clarity grades (FL–I3), 5 clarity factors, 14 clarity characteristics, live trigonometric Round Brilliant cross-section profile analyzer, 6 Diamond Types (IaA–IIb), and Natural vs. HPHT/CVD Screening Workflow.",
                "v0.8.0 (Build 34)" to "Absorption Spectrum Atlas, UV Fluorescence Atlas & Interactive Refractometer: 30 visible spectra (400–700 nm) with Prism vs. Diffraction spectroscope bar, 32 LWUV/SWUV profiles, and interactive 1.30–1.81 Refractometer eyepiece scale with polarizer & optic-sign solver.",
                "v0.7.8 (Build 33)" to "Gemstone Origins & Optical Phenomena: 36 world deposits with geological/inclusion/chemistry comparison, Power of Provenance 8-step paperwork audit, and 14 documented optical phenomena with physics diagrams.",
                "v0.7.7 (Build 32)" to "Treatments, Enhancement Codes, Natural, Synthetic & Simulants: 18 AGTA/CIBJO/LMHC enhancement codes, disclosure builder, Emerald clarity-filler triage, 14 synthetic/simulant diagnostics, and clue-based Separation Assistant.",
                "v0.7.6 (Build 31)" to "Comprehensive Gemstone Encyclopedia & Comparison: 91 verified gemstone species & varieties with RI/SG/DR filtering, 4-stone diagnostic separation comparison, and Bench & Retail Care Advisor.",
                "v0.7.5 (Build 30)" to "Gemstone Trade Color Terminology Atlas: 16 documented trade color terms (Pigeon's Blood, Royal Blue, Cornflower Blue, Kashmir Blue, Padparadscha, Paraíba, Mandarin, Santa Maria, Jedi, Tsavorite, Imperial Jade/Topaz, Neon, Peacock, Muzo Green, Canary/Champagne) with laboratory criteria, origin limitations, and treatments.",
                "v0.7.4 (Build 29)" to "Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer: component-level antique/vintage period evaluation with anachronism, revival & composite alerts + interactive visual mind maps & timelines (748 searchable nodes).",
                "v0.7.3 (Build 28)" to "Jewelry History Atlas & Historical Diamond Cut Evolution: 42 Western & global periods, interactive overlap timeline, comparison, Mourning & Sentimental track, 10-stage Historical Diamond Cut Evolution & 14 Important Jewelry Houses.",
                "v0.7.2 (Build 27)" to "Universal Tool Finder & Centralized Feature Registry with offline natural-language intent matching, typo tolerance, subtool deep-linking, recent/frequent tools, and structured offline Feedback.",
                "v0.7.1 (Build 26)" to "Pearl Laboratory: GIA 7 Value Factors examiner (Classic 2011 + GIA Summer 2025 5-Tier Nacre), 19-hue color wheel & orb, 13 pearl shapes, shape-specific Weight Estimator (g/ct/grains/momme/kan), Uniform & Graduated Strand Calculator, comparison, 15 mollusk species & X-ray ID.",
                "v0.7.0 (Build 25)" to "Fancy Color Diamond Laboratory: interactive 27-hue GIA wheel + 5 special categories, hue-specific grade rules, GIA Description Builder, Gemewizard Shorthand Interpreter, comparison, 13 causes of color, 6 diamond types & historic colored diamond profiles.",
                "v0.6.1 (Build 24)" to "Calibrated Gemstone Reference & Interface Refinement: 3-mode Calibrated Size & Weight across 38 gemstones, Diamond Shapes & Cuts archive with Old Mine & historical cuts, and streamlined visual-first Gemology identification.",
                "v0.6.0" to "Professional Gemology Core: Reverse Weight & Dimensions, Diamond Shapes & Cutting Styles, branded startup, creator profile & research portfolio.",
                "v0.5.0 – v0.5.4" to "Gemology Foundation, Offline Dictionary, Advanced Identification, Weight & Optical Calculators, and Color Reference.",
                "v0.1.0 – v0.4.1" to "Offline Mineral Encyclopedia, Identification Engine, Scientific Calculators & Material 3 Android Foundation.",
            )
            history.forEach { (ver, desc) ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ver, style = MaterialTheme.typography.titleSmall)
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
