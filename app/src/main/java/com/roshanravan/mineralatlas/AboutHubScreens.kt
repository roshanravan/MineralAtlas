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
    ContactSupport("Contact & Support", "Closed Beta feedback, bug report template & inquiries"),
    BetaFeedback("Beta Testing & Feedback", "Structured bug, scientific accuracy, UX & feature reports"),
    ScientificCorrections("Scientific Corrections & Contributions", "How to report data or scientific refinements"),
    OpenSource("Open-Source Project", "Apache 2.0 software & future public release plan"),
    ScientificAcknowledgments("Scientific Acknowledgments", "Distinction of software, publications & references"),
    ScientificDatabaseInfo("Scientific Database Information", "Offline catalog coverage, diagnostic datasets & edition summary"),
    LicensesCopyright("Licenses & Copyright", "Software copyright, third-party notices & licenses"),
    PrivacyOffline("Privacy & Offline Architecture", "Zero network permission, local-only data & no telemetry"),
    VersionHistory("Version History", "Verified milestones from v0.1.0 to v1.0.0-rc2"),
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(ProjectIdentity.CREATOR_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${ProjectIdentity.AFFILIATION} · ${ProjectIdentity.LOCATION}",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFB5C7D8))
                    }
                    TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFF47D7F3)) }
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSection(AboutSection.BetaFeedback) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Report a Bug / Suggest") }
                        OutlinedButton(
                            onClick = onOpenTestingAssistant,
                            modifier = Modifier.weight(1f),
                        ) { Text("Testing Assistant") }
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onSection(AboutSection.ResearchPublications) }, modifier = Modifier.weight(1f)) {
                            Text("Research & Articles")
                        }
                        TextButton(onClick = { onSection(AboutSection.EducationalMindMaps) }, modifier = Modifier.weight(1f)) {
                            Text("Mind Maps")
                        }
                    }
                }
            }
        }

        // 5. Support Independent Development (Tasteful Voluntary Ko-fi Support)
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
            OutlinedCard(onClick = { onSection(section) }, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(section.title, style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text(section.subtitle, style = MaterialTheme.typography.bodySmall) },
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
                "6 integrated workspaces (Discover, Explore, Identify, Gemology, Jewelry, Tools), 37 tools & laboratories, 83 registered Universal Tool Finder destinations, offline mineral & 91-gemstone encyclopedias, Quick/Gemology/Mineralogy Identification, Diamond/Fancy Diamond/Pearl/Optics/Spectroscopy/UV/Refractometer/Treatments/Origins/Trade Color Labs, 60 Precious Metals & Jeweler's Calculators, 208 Jewelry Design/Settings/Anatomy profiles, 42 Jewelry History eras & Period Assistant, 12 overhauled Interactive Knowledge Maps, Unified Inclusion Plotter (PNG/SVG/PDF), Unified Examination Workbench (PDF/JSON backup), 22-category Offline Help Center & 14-category In-App Testing Assistant.",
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
                    Text("Reimagined as a modern Android-first scientific reference and professional gemological toolkit (currently v0.6.1 Closed Beta).",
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
                "MineralAtlas software is licensed under the Apache License 2.0 and is being built for future open-source distribution following private development and Closed Beta stabilization.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Current status: Private development · Closed Beta (${buildInfo.versionName}, Build ${buildInfo.versionCode}). Public open-source release remains gated on explicit owner approval and data-licensing clearance.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Restricted third-party scientific datasets, private specimen photographs, and private graphical archives are strictly separated from the open-source codebase and Standard Edition.",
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
                "Third-Party Scientific References" to "Published references cited via compact Source (i) dialogs (including GIA Gem Property Charts A & B, GIA Gem Identification Lab Manual, Carmona 1998, Miller 1988, Manutchehr-Danai 2009, Shipley, IMA CNMNC, and IUPAC).",
                "Museum Photographs & Graphical Resources" to "Historical Pocket Minerals catalog documentation identifies specimen photographs from the Natural History Museum of Los Angeles County where credited; diamond cut technical drawings are retained strictly in local private builds.",
                "Restricted Private Scientific Datasets" to "Local private projections (science.sqlite, Gem Property Atlas, laboratory evidence, and diamond cut archive) remain excluded from public source control and the Standard Edition pending licensing review.",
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
                            val historicCount = cuts.count { it.isHistoricCategory }
                            val tableCount = cuts.count { it.tablePercent != null }
                            Text(
                                "Diamond Shapes & Cuts: ${cuts.size} verified individual drawings · $historicCount Antique & Historic · $tableCount with verified table %",
                                style = MaterialTheme.typography.bodySmall,
                            )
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
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(prop.label, style = MaterialTheme.typography.bodySmall)
                                    Text("$count records", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                } else {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Identification Catalog", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Full private mineral and gemstone identification datasets are packaged only in the Private Scientific Edition.",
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
            Text("• Zero Network Dependency: MineralAtlas does not declare Android INTERNET or ACCESS_NETWORK_STATE permissions. All databases, identification logic, calculators, dictionaries, artwork, and creator portfolio records operate completely offline.", style = MaterialTheme.typography.bodyMedium)
            Text("• Local-Only User Data: Favorites, recently viewed items, search history, dictionary bookmarks, weight history, identification sessions, pinned tools, and artwork display preferences remain strictly on your device and are excluded from automatic cloud backup.", style = MaterialTheme.typography.bodyMedium)
            Text("• Zero Telemetry or Tracking: No analytics, advertising SDKs, account sign-in, or automatic crash reporting exist anywhere in MineralAtlas.", style = MaterialTheme.typography.bodyMedium)
            Text("• Explicit External Links: Links to verified public GitHub publications open your device’s external browser only when you explicitly tap them.", style = MaterialTheme.typography.bodyMedium)
        }

        AboutSection.VersionHistory -> ToolPage {
            Text("Version History", style = MaterialTheme.typography.headlineSmall)
            Text("Installed: ${buildInfo.versionName} (Build ${buildInfo.versionCode}) · ${buildInfo.status}",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val history = listOf(
                "v1.0.0-rc2 (Master Enhancement Release Candidate — Build 43)" to "Dedicated Jewelry Workspace & 6-Workspace Adaptive Navigation (portrait NavigationBar + landscape NavigationRail), 100% tool-specific Offline Help System (HelpRegistry, toolbar '?' Contextual Help, 22-category Help Center integrated into Universal Tool Finder, 15 independently verified Practical Examples, 5-step First-Launch Onboarding, What's New & non-destructive Reset First-Use Guidance), Official Telegram Community (roshanravan.url.lol/mineralatlas) & tasteful voluntary Buy Me a Coffee support (ko-fi.com/roshanravan), and 14-category In-App Testing Assistant (100+ test cases with regression build tracking & TXT/CSV/JSON/PDF export).",
                "v1.0.0 (Stable Release Candidate)" to "Android-First Stable Release Candidate (Build 42): full milestone integration from v0.1.0 Mineralogy Foundation through v0.9.5 Public Release Preparation — 35 integrated tools & laboratories, 81 registered Universal Tool Finder destinations, 11 verified public scientific JSON datasets, 14 Private Scientific SQLite databases, 2,297 lossless vector diamond cut drawings (2,270 plotting-compatible / 392 verified C+P pairs), 60 validated Jeweler's Lab calculators, 208 Jewelry Design & Manufacturing profiles, 10 interactive Anatomy diagrams, 12 overhauled Visual Graph Knowledge Maps (748 nodes), Unified Gemstone & Diamond Inclusion Plotter (PNG/SVG/PDF export), and Unified Professional Examination Workbench with offline JSON backup/restore.",
                "v0.9.5 (Public Release Preparation)" to "Standard/Public Dataset Verification, Accessibility & Offline Portability Audit: automated Public Release Readiness verification suite validating all 11 public scientific JSON datasets, zero NaN/corrupt values, zero private/EPS asset leaks, manifest offline guarantees & FeatureRegistry/Toolkit routing integrity; unified Offline Backup & Restore for Examination Workbench Dossiers and Saved Inclusion Plots directly in Settings (local JSON via FileProvider/OpenDocument, zero cloud/network).",
                "v0.9.0 (Closed & Community Beta)" to "Unified Professional Examination, Description, Condition & Provenance Workbench + Library-Discovered Scientific Enhancements: offline multi-gemstone & multi-metal dossier environment integrating Trade Description Builder, linked Unified Inclusion Plots, observed purity stamps & signatures (text only), construction/period assessment, component-level Condition, Damage & Repairs logs, user-supplied Provenance & local attachments, Cost & Value Calculation Worksheet (Markup vs. Gross Margin), printable multi-page PDF / Text / offline JSON Backup & Restore; plus library-validated Spectroscopy Unit & Raman Shift Converter (nm/cm⁻¹/eV/THz), Fresnel Reflectance/Brewster Angle/Lapidary Minimum Pavilion Angle guide, Hydrostatic SG Water-Temperature (15–30 °C) & Heavy-Liquid presets, Knoop Absolute Hardness in Mohs Scale, and Melee Diamond Sieve-Size quick reference in Parcel Calculator.",
                "v0.8.5 (Closed & Community Beta)" to "Physical-Device Usability Overhaul & Unified Gemstone & Diamond Inclusion Plotter: complete root-cause rewrite of Interactive Knowledge Maps Visual Graph (density-independent dp layout, Radial Mind Map & Hierarchical Tree layouts, auto-fit centering, crisp rounded labeled pills via TextMeasurer, branch color coding, centroid pinch-to-zoom, search/jump, full-screen mode & progressive branch expand/collapse); plus Unified Gemstone & Diamond Inclusion Plotter supporting Diamond, Colored Gemstone & Custom modes in one shared engine, reusing 2,270 validated vector diagrams (392 verified Crown+Pavilion pairs; 27 side/unclassified excluded) from Diamond Shapes & Cuts alongside 14 built-in public templates & local diagram import, move/resize/rotate/delete symbols, freehand/line/curve annotations, Undo/Redo, plot comparison, v0.8.2 zero-loss migration, v0.9.0-ready examination metadata & offline PNG/SVG/PDF export + Android Share.",
                "v0.8.4 (Closed & Community Beta)" to "Jewelry Design, Styles, Settings & Manufacturing Atlas: 208 illustrated searchable profiles (68 Jewelry Styles, 25 Gemstone Settings with side-by-side comparison, 22 Metal Surface Finishes, 18 Plating/Coatings cross-linked to v0.8.3 calculators, 21 Chain Constructions, 24 Clasps & Findings, 22 Decorative/Manufacturing Techniques + 8 dedicated Enameling profiles), 10 interactive pinch-to-zoom Jewelry Anatomy diagrams (50 clickable Dictionary-linked hotspots), native bilingual EN/FA conversion of Farshid Roshanravan's 2011 Vintage & Estate Jewelry presentation (25 slides), and offline Professional Jewelry Description Builder foundation for v0.9.0.",
                "v0.8.3 (Closed & Community Beta)" to "Precious Metals & Professional Jeweler's Laboratory: 60 scientifically validated calculators across 7 categories (15 Precious Metals & Alloys, 7 Bracelets & Bangles, 8 Necklaces & Chains reusing PearlEngine strand math, 5 Earrings incl. user-tolerance matching, 8 Rings & Settings, 11 Manufacturing & Bench incl. AWG/SWG, wax-to-metal & markup vs. gross margin, and 6 Plating & Faraday Electrochemistry calculators), live technical Canvas diagrams, offline calculation history, and 31-alloy Precious Metals Scientific Reference with compact purity-stamp guide.",
                "v0.8.2 (Closed & Community Beta)" to "Colored Gemstone Clarity, Cutting Quality & Clean-Room Interactive Inclusion Plotting: GIA Type I/II/III clarity classification across 63 mapped gemstones, face-up optical Cutting Quality Evaluator (windowing, extinction, pavilion bulge, symmetry, polish) with live Canvas return preview, and 100% clean-room Crown/Pavilion Interactive Inclusion Plotter (8 stone outlines, 14 red/green standard symbols, offline save/load & examination summary copy).",
                "v0.8.1 (Closed & Community Beta)" to "Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types & Screening Expansion: 23-grade GIA D–Z color scale, 11 clarity grades (FL–I3), 5 clarity factors, 14 clarity characteristics, live trigonometric Round Brilliant cross-section profile analyzer (6 presets incl. Tolkowsky & historic OEC/OMC), 6 Diamond Types (IaA–IIb), and Natural vs. HPHT/CVD Screening Workflow grounded in Farshid Roshanravan's LGD publications.",
                "v0.8.0 (Closed & Community Beta)" to "Absorption Spectrum Atlas, UV Fluorescence Atlas & Interactive Refractometer: 30 verified 400–700 nm visible spectra with Prism vs. Diffraction Canvas spectroscope, wavelength finder & side-by-side comparison; 32 LWUV/SWUV & phosphorescence diagnostic profiles; and interactive 1.30–1.81 Refractometer eyepiece scale with polarizer, optic-sign solver & live gemstone matching.",
                "v0.7.8 (Closed & Community Beta)" to "Gemstone Origins & Optical Phenomena: 36 classic & modern deposits (Mogok, Kashmir, Muzo, Montepuez, Kafubu, Merelani, Nishapur, Argyle, Golconda) with geological/inclusion/chemistry comparison, Power of Provenance 8-step paperwork audit, and 14 documented optical phenomena with Compose Canvas physics diagrams.",
                "v0.7.7 (Closed & Community Beta)" to "Treatments, Enhancement Codes, Natural, Synthetic & Simulants: 18 AGTA/CIBJO/LMHC enhancement codes with interactive disclosure builder, 6-tier Emerald Clarity-Filler Triage (2025 Dealer Guide), 14 synthetic growth & simulant diagnostics, and clue-based Natural vs. Synthetic/Simulant Separation Assistant (zero invented percentages; mandatory advanced-lab referral flags).",
                "v0.7.6 (Closed & Community Beta)" to "Comprehensive Gemstone Encyclopedia & Comparison: 91 verified gemstone species, varieties & diagnostic benchmarks with RI/SG/DR/color/durability filtering, owner Ruby/Sapphire/Emerald field-manual checklists, automated 4-stone diagnostic separation comparison (7 curated look-alike presets), and Bench & Retail Care Advisor.",
                "v0.7.5 (Closed & Community Beta)" to "Gemstone Trade Color Terminology Atlas: 16 documented trade color terms (Pigeon's Blood, Royal Blue, Cornflower Blue, Kashmir Blue, Padparadscha, Paraíba, Mandarin, Santa Maria, Jedi, Tsavorite, Imperial Jade/Topaz, Neon, Peacock, Muzo Green, Canary/Champagne) distinguishing commercial usage, scientific description, historical usage, laboratory criteria (SSEF/Gübelin/GIA/GRS/AGL/LMHC/CIBJO), origin limitations, and treatments — strictly zero RGB-to-trade-term assignment.",
                "v0.7.4 (Closed & Community Beta)" to "Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer: component-level antique/vintage period evaluation with anachronism, revival & composite-assembly alerts (zero invented percentages) + interactive zoomable Graph & collapsible Tree explorer for all 12 original Mermaid mind maps & timelines (748 searchable nodes) linked to MineralAtlas tools.",
                "v0.7.3 (Closed & Community Beta)" to "Jewelry History Atlas & Historical Diamond Cut Evolution: 42 Western eras, artistic movements, revival styles & 11 parallel global traditions (Persia/Iran, South Asia/Mughal, Ottoman, China, Japan, Korea, Americas, Africa, Russian Imperial), interactive overlap timeline, side-by-side comparison, Mourning & Sentimental track, 10-stage Historical Diamond Cut Evolution linked to Diamond Shapes & Cuts & 14 Important Jewelry Houses.",
                "v0.7.2 (Closed & Community Beta)" to "Universal Tool Finder & Centralized Feature Registry across Discover, Gemology & Tools with offline natural-language intent matching, typo tolerance, subtool deep-linking, recent/frequent tools, cross-laboratory refinements, structured Beta Testing & Feedback interface, and Community Beta Edition readiness.",
                "v0.7.1 (Closed Beta)" to "Pearl Laboratory: GIA 7 Value Factors examiner (Classic 2011 + GIA Summer 2025 5-Tier Nacre), 19-hue color wheel & orb, 13 pearl shapes/diagrams, shape-specific Weight Estimator (g/ct/grains/momme/kan), Uniform & Graduated Strand Calculator with graphical preview, side-by-side comparison (zero composite score), 15 mollusk species, X-radiography/micro-CT/SSEF imaging & CIBJO disclosure.",
                "v0.7.0 (Closed Beta)" to "Fancy Color Diamond Laboratory: interactive 27-hue GIA wheel + 5 special categories, hue-specific grade rules, GIA Description Builder & strictly separated Gemewizard Shorthand Interpreter, side-by-side comparison, 13 causes of color, 6 diamond types (IaA–IIb), screening references, published G&G research statistics & 22 historic colored diamond profiles.",
                "v0.6.1 (Closed Beta)" to "Professional Calibrated Gemstone Reference & Interface Refinement: 3-mode Calibrated Size & Weight across 38 gemstones with natural-language search, tolerances, conflict flags & tool integrations; preserved 2,297-drawing diamond cut archive with restored Old Mine & historical cuts, 5 browsing categories, global search & style-specific variation counts; visual-first Gemology identification workflow & streamlined interface; unobtrusive contextual reference info icons.",
                "v0.6.0 (Closed Beta)" to "Professional Gemology Core: Reverse Weight & Dimensions, Atlas SG enrichment (117/138), Diamond Shapes & Cutting Styles with verified table-% metadata & side-by-side comparison, branded startup, creator profile & research portfolio.",
                "v0.5.4" to "Professional Gemology Laboratory: Quick/Gemology/Mineralogy modes, independent pinned tools, cabochon/calibrated/reverse/parcel/critical-angle/ring-size workflows, color reference & cut manifest.",
                "v0.5.1" to "Advanced Gemstone Identification: Scoped GIA Lab Manual, GIA Charts & Gemmo.eu diagnostic evidence.",
                "v0.5.0" to "Gemology Foundation & Offline Dictionary: Searchable GIA Charts A & B Gem Property Atlas and SQLite FTS Gem & Mineral Dictionary.",
                "v0.4.0 – v0.4.1" to "Scientific Toolkit & Professional Gemstone Weight Estimator.",
                "v0.3.0 – v0.3.1" to "Offline Scientific Identification Engine with weighted explainable evidence.",
                "v0.2.0 – v0.2.1" to "Offline Mineral Encyclopedia, gallery viewer, themes, favorites & MineralAtlas branding.",
                "v0.1.0" to "Legacy database audit, versioned SQLite migration & Android Material 3 foundation.",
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
