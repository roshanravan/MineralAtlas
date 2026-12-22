package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundOption
import com.roshanravan.mineralatlas.visualizer.munsellNeutralComposeColor
import java.time.Instant
import java.util.Locale

/**
 * Interactive Opal Classification, Play-of-Color, Hydrophane & Stability Laboratory (Track A).
 * Clean-room original schematic diagrams, C12 pattern guard, N1–N9 neutral tone guide,
 * hydrophane safety protocol, and Shared Jewelry Record persistence.
 */
@Composable
internal fun OpalLabScreen(
    onOpenTool: (Toolkit, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    var structure by rememberSaveable { mutableStateOf("Unknown") }
    var construction by rememberSaveable { mutableStateOf("Solid") }
    var commercialDesc by rememberSaveable { mutableStateOf("Undetermined") }
    var bodyTone by rememberSaveable { mutableStateOf("Unknown") }
    var playOfColor by rememberSaveable { mutableStateOf("Present") }
    var transparency by rememberSaveable { mutableStateOf("Translucent") }
    var pocPattern by rememberSaveable { mutableStateOf("Unknown") }
    var matrixPattern by rememberSaveable { mutableStateOf("") }
    var brightnessScale by rememberSaveable { mutableStateOf("1–5 increasing") }
    var brightnessValue by rememberSaveable { mutableStateOf("") }
    var hydrophane by rememberSaveable { mutableStateOf("Unknown") }
    var treatment by rememberSaveable { mutableStateOf("Unknown") }
    var synthesis by rememberSaveable { mutableStateOf("Unknown") }
    var stability by rememberSaveable { mutableStateOf("Not examined") }
    var weightMethod by rememberSaveable { mutableStateOf("Unknown") }
    var evidenceNotes by rememberSaveable { mutableStateOf("") }

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }

    val obs = OpalObservationInput(
        structure = structure,
        construction = construction,
        commercialDesc = commercialDesc,
        bodyTone = bodyTone,
        playOfColor = playOfColor,
        transparency = transparency,
        pocPattern = pocPattern,
        matrixPattern = matrixPattern,
        brightnessScale = brightnessScale,
        brightnessValue = brightnessValue,
        hydrophane = hydrophane,
        treatment = treatment,
        synthesis = synthesis,
        stability = stability,
        weightMethod = weightMethod,
        evidenceNotes = evidenceNotes,
    )
    val eval = remember(obs) { OpalLabEngine.evaluate(obs) }

    ToolPage {
        Text("Opal Laboratory", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Dual-layer scientific & commercial observation recorder, N1–N9 neutral tone guide, hydrophane safety, assembled opal diagrams & C12 consistency guard.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ResponsiveChipFlow {
            listOf("Assessment", "Body Tone & Diagrams", "Conflicts & Sources").forEachIndexed { i, title ->
                FilterChip(selected = tab == i, onClick = { tab = i }, label = { NoWrapLabel(title) })
            }
        }

        when (tab) {
            0 -> {
                // Hydrophane Safety Banner (CONF-OP-005)
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Safety & Scope Notice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Observation vocabulary only — NOT automated phone grading or definitive geographic origin. Avoid routine water immersion on suspected hydrophane or assembled opals.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                // Dual-layer classification selectors
                Text("1. Scientific Structure vs. Commercial Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ResponsiveChipFlow {
                    ToolChoice("Structure", OpalLabEngine.STRUCTURES, structure, { it }) { structure = it }
                    ToolChoice("Construction", OpalLabEngine.CONSTRUCTIONS, construction, { it }) { construction = it }
                    ToolChoice("Commercial", OpalLabEngine.COMMERCIAL_DESCRIPTIONS, commercialDesc, { it }) { commercialDesc = it }
                    ToolChoice("Transparency", OpalLabEngine.TRANSPARENCIES, transparency, { it }) { transparency = it }
                }

                Text("2. Body Tone (N1–N9) & Brightness Scale", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ResponsiveChipFlow {
                    ToolChoice("Body Tone", OpalLabEngine.BODY_TONES, bodyTone, { it }) { bodyTone = it }
                    ToolChoice("Brightness Scale", OpalLabEngine.BRIGHTNESS_SCALES, brightnessScale, { it }) { brightnessScale = it }
                    ToolChoice("Brightness Value", OpalLabEngine.BRIGHTNESS_VALUES, brightnessValue, { it.ifBlank { "None" } }) { brightnessValue = it }
                }

                Text("3. Play-of-Color vs. Matrix/Body Pattern (C12 Guard)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ResponsiveChipFlow {
                    ToolChoice("Play-of-Color", OpalLabEngine.PLAY_OF_COLOR, playOfColor, { it }) { playOfColor = it }
                    ToolChoice("Play-of-Color Pattern", OpalLabEngine.POC_PATTERNS, pocPattern, { it }) { pocPattern = it }
                    ToolChoice("Matrix/Body Pattern", OpalLabEngine.MATRIX_PATTERNS, matrixPattern, { it.ifBlank { "None" } }) { matrixPattern = it }
                }

                Text("4. Hydrophane, Treatment, Synthesis & Stability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ResponsiveChipFlow {
                    ToolChoice("Hydrophane", OpalLabEngine.HYDROPHANE_STATES, hydrophane, { it }) { hydrophane = it }
                    ToolChoice("Treatment", OpalLabEngine.TREATMENT_STATES, treatment, { it }) { treatment = it }
                    ToolChoice("Synthesis", OpalLabEngine.SYNTHESIS_STATES, synthesis, { it }) { synthesis = it }
                    ToolChoice("Stability", OpalLabEngine.STABILITY_STATES, stability, { it }) { stability = it }
                    ToolChoice("Weight Method", OpalLabEngine.WEIGHT_METHODS, weightMethod, { it }) { weightMethod = it }
                }

                OutlinedTextField(
                    value = evidenceNotes,
                    onValueChange = { evidenceNotes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Observed Evidence & Limitations (Microscopy / RI / UV)") },
                    minLines = 2,
                )

                // Evaluation Output Card
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (eval.isValid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (eval.isValid) "Observation Consistent" else "Validation Conflict Detected",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        eval.blockingErrors.forEach { err ->
                            Text("• BLOCKING: $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Text(eval.structuredSummary, style = MaterialTheme.typography.bodySmall)
                        if (eval.scientificWarnings.isNotEmpty()) {
                            Text("Scientific Guardrails:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            eval.scientificWarnings.forEach { w -> Text("• $w", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (eval.disclosureFlags.isNotEmpty()) {
                            Text("Advisory Disclosure Flags:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            eval.disclosureFlags.forEach { d -> Text("• $d", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (eval.careGuidance.isNotEmpty()) {
                            Text("Care & Handling:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            eval.careGuidance.forEach { c -> Text("• $c", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }

                val opalCopySummary = buildString {
                    appendLine("Opal Laboratory Assessment")
                    appendLine(eval.structuredSummary)
                    if (eval.scientificWarnings.isNotEmpty()) {
                        appendLine("Scientific Guardrails: ${eval.scientificWarnings.joinToString("; ")}")
                    }
                    if (eval.disclosureFlags.isNotEmpty()) {
                        appendLine("Disclosure Flags: ${eval.disclosureFlags.joinToString("; ")}")
                    }
                    if (eval.careGuidance.isNotEmpty()) {
                        appendLine("Care: ${eval.careGuidance.joinToString("; ")}")
                    }
                }.trim()
                ResponsiveActionRow {
                    Button(
                        onClick = { showSaveDialog = true },
                        enabled = eval.isValid,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Save to Shared Record") }
                    CopyValue(opalCopySummary, "Copy Opal Summary")
                    OutlinedButton(
                        onClick = { onOpenTool(Toolkit.Cabochon, "Opal") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Cabochon Weight") }
                    OutlinedButton(
                        onClick = { onOpenTool(Toolkit.TreatmentsSynthetics, "Opal") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Treatments & Disclosure") }
                    OutlinedButton(
                        onClick = { onOpenTool(Toolkit.OriginsPhenomena, "Play-of-color") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Phenomena") }
                }

                saveFeedback?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            1 -> {
                Text("N1–N9 Neutral Body Tone Visual Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Illustrative uncalibrated display approximation only (N1–N4 Dark/Black, N5–N6 Semi-Black/Dark, N7–N9 Light/White). Tap a chip to select.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(munsellNeutralComposeColor(6.0), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "ASTM D1535-08 Perceptual Neutral Grayscale (N1–N9) on Munsell N6 Viewing Mat",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF141414),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("N1", "N2", "N3", "N4", "N5", "N6", "N7", "N8", "N9").forEach { tone ->
                                val bg = Color(OpalLabEngine.neutralToneHex(tone))
                                val fg = if (tone in listOf("N1", "N2", "N3", "N4")) Color.White else Color.Black
                                val selected = bodyTone == tone
                                val lumY = OpalLabEngine.neutralToneLuminanceY(tone)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .background(bg, RoundedCornerShape(6.dp))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.DarkGray, RoundedCornerShape(6.dp))
                                        .clickable { bodyTone = tone },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(tone, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        if (lumY != null) {
                                            Text(
                                                "${String.format(Locale.US, "%.0f", lumY * 100)}%",
                                                color = fg.copy(alpha = 0.85f),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Original Clean-Room Schematic Constructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Side-profile schematics distinguishing solid opal, natural boulder host-rock, doublet, and triplet assemblies (check the girdle edge under 10x loupe!).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OpalConstructionSchematicCard("Solid Opal", "Continuous opal material from dome to base; natural uneven color boundary if potch-backed.", OpalDiagramKind.SOLID)
                OpalConstructionSchematicCard("Boulder Opal (Natural Host Rock)", "Natural thin precious opal vein formed directly on ironstone host rock; irregular natural interface.", OpalDiagramKind.BOULDER)
                OpalConstructionSchematicCard("Opal Doublet (Composite — Disclose)", "Flat cemented slice of precious opal bonded with black adhesive onto dark backing (ironstone, potch, or glass).", OpalDiagramKind.DOUBLET)
                OpalConstructionSchematicCard("Opal Triplet (Composite — Disclose)", "Clear domed quartz/glass cap + thin flat opal slice + dark backing. Dome shows glassy reflection & flat opal seam.", OpalDiagramKind.TRIPLET)
            }

            else -> {
                Text("Preserved Scientific & Nomenclature Conflicts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OpalLabEngine.SCIENTIFIC_CONFLICTS.forEach { conf ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${conf.id} · ${conf.topic}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(conf.guardRule, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("Bibliographic Sources & Licensing Transparency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OpalLabEngine.BIBLIOGRAPHIC_SOURCES.forEach { src ->
                    Text("• $src", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showSaveDialog) {
        val dossiers = remember { ProfessionalRecordStore.loadAllDossiers(context) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Attach Opal Assessment to Shared Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dossiers.isEmpty()) {
                        Text("No Shared Records exist yet. Tap 'Create & Save' to create one automatically.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        dossiers.take(10).forEach { d ->
                            OutlinedCard(
                                onClick = {
                                    saveFeedback = runCatching {
                                        ProfessionalRecordStore.saveOpalAssessment(
                                            context,
                                            PersistedOpalAssessment(
                                                id = "opal_${System.currentTimeMillis()}",
                                                itemId = d.id,
                                                componentId = d.gemstones.firstOrNull()?.id,
                                                structure = structure,
                                                construction = construction,
                                                commercialDesc = commercialDesc,
                                                bodyTone = bodyTone,
                                                playOfColor = playOfColor,
                                                transparency = transparency,
                                                pocPattern = pocPattern.takeIf { it != "Unknown" },
                                                matrixPattern = matrixPattern.takeIf { it.isNotBlank() },
                                                brightnessScale = brightnessScale,
                                                brightnessValue = brightnessValue.takeIf { it.isNotBlank() },
                                                hydrophane = hydrophane,
                                                treatment = treatment,
                                                synthesis = synthesis,
                                                stability = stability,
                                                weightMethod = weightMethod,
                                                evidenceNotes = evidenceNotes,
                                                createdAt = Instant.now().toString(),
                                            ),
                                        )
                                        "Saved Opal assessment to '${d.itemTitle.ifBlank { d.id }}'."
                                    }.getOrElse { "Save failed: ${it.message}" }
                                    showSaveDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListItem(headlineContent = { Text(d.itemTitle.ifBlank { d.id }) }, supportingContent = { Text(d.objectCategory) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (dossiers.isEmpty()) {
                    TextButton(onClick = {
                        val quick = ExaminationDossier(
                            id = "exam_${System.currentTimeMillis()}",
                            itemTitle = "Opal Record ($commercialDesc)",
                            objectCategory = "Loose Gemstone",
                        )
                        ProfessionalRecordStore.saveDossier(context, quick)
                        saveFeedback = runCatching {
                            ProfessionalRecordStore.saveOpalAssessment(
                                context,
                                PersistedOpalAssessment(
                                    id = "opal_${System.currentTimeMillis()}",
                                    itemId = quick.id,
                                    componentId = null,
                                    structure = structure,
                                    construction = construction,
                                    commercialDesc = commercialDesc,
                                    bodyTone = bodyTone,
                                    playOfColor = playOfColor,
                                    transparency = transparency,
                                    pocPattern = pocPattern.takeIf { it != "Unknown" },
                                    matrixPattern = matrixPattern.takeIf { it.isNotBlank() },
                                    brightnessScale = brightnessScale,
                                    brightnessValue = brightnessValue.takeIf { it.isNotBlank() },
                                    hydrophane = hydrophane,
                                    treatment = treatment,
                                    synthesis = synthesis,
                                    stability = stability,
                                    weightMethod = weightMethod,
                                    evidenceNotes = evidenceNotes,
                                    createdAt = Instant.now().toString(),
                                ),
                            )
                            "Created Shared Record and saved Opal assessment."
                        }.getOrElse { "Save failed: ${it.message}" }
                        showSaveDialog = false
                    }) { NoWrapLabel("Create & Save") }
                }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { NoWrapLabel("Close") } },
        )
    }
}

private enum class OpalDiagramKind { SOLID, BOULDER, DOUBLET, TRIPLET }

@Composable
private fun OpalConstructionSchematicCard(title: String, caption: String, kind: OpalDiagramKind) {
    val outline = MaterialTheme.colorScheme.outline
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                val w = size.width
                val h = size.height
                val left = w * 0.14f
                val right = w * 0.86f
                val baseY = h * 0.84f
                val midY = h * 0.56f
                val topY = h * 0.12f
                val opalBrush = Brush.horizontalGradient(
                    listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF34D399)),
                )
                when (kind) {
                    OpalDiagramKind.SOLID -> {
                        val dome = Path().apply {
                            moveTo(left, baseY)
                            quadraticTo(w * 0.5f, topY - h * 0.12f, right, baseY)
                            close()
                        }
                        drawPath(dome, brush = opalBrush)
                        drawPath(dome, color = outline, style = Stroke(width = 2.5f))
                    }
                    OpalDiagramKind.BOULDER -> {
                        drawRoundRect(
                            color = Color(0xFF6B4423),
                            topLeft = Offset(left, midY),
                            size = Size(right - left, baseY - midY),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        val vein = Path().apply {
                            moveTo(left, midY)
                            quadraticTo(w * 0.5f, topY, right, midY)
                            quadraticTo(w * 0.65f, midY + 9f, w * 0.42f, midY - 4f)
                            quadraticTo(w * 0.25f, midY + 6f, left, midY)
                            close()
                        }
                        drawPath(vein, brush = opalBrush)
                        drawPath(vein, color = outline, style = Stroke(width = 2f))
                    }
                    OpalDiagramKind.DOUBLET -> {
                        drawRect(color = Color(0xFF27272A), topLeft = Offset(left, midY + 4f), size = Size(right - left, baseY - midY - 4f))
                        drawLine(Color.Black, Offset(left, midY + 3f), Offset(right, midY + 3f), strokeWidth = 4f)
                        val dome = Path().apply {
                            moveTo(left, midY)
                            quadraticTo(w * 0.5f, topY, right, midY)
                            close()
                        }
                        drawPath(dome, brush = opalBrush)
                        drawPath(dome, color = outline, style = Stroke(width = 2f))
                    }
                    OpalDiagramKind.TRIPLET -> {
                        drawRect(color = Color(0xFF27272A), topLeft = Offset(left, midY + 10f), size = Size(right - left, baseY - midY - 10f))
                        drawRect(brush = opalBrush, topLeft = Offset(left, midY), size = Size(right - left, 10f))
                        val cap = Path().apply {
                            moveTo(left, midY)
                            quadraticTo(w * 0.5f, topY - h * 0.08f, right, midY)
                            close()
                        }
                        drawPath(cap, color = Color(0x66CBD5E1))
                        drawPath(cap, color = outline, style = Stroke(width = 2.5f))
                    }
                }
            }
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
