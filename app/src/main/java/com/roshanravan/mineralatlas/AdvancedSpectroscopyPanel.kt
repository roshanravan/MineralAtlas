package com.roshanravan.mineralatlas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.GemColorEngine
import com.roshanravan.mineralatlas.color.SpectralSample
import com.roshanravan.mineralatlas.visualizer.DualIlluminantColorChangePanel
import com.roshanravan.mineralatlas.visualizer.GemColorFeatureGateConfig
import com.roshanravan.mineralatlas.visualizer.PolarizedPleochroismDialPanel
import java.time.Instant
import java.util.Locale

/**
 * Advanced Spectroscopy Companion panel integrated directly inside Optics Lab (Track B).
 * Supports Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF, XRD reference bands, COD unit-cell refs,
 * instrument selection advisor, local user spectrum import with C11 axis validation,
 * unfiltered local maxima inspection, and Shared Jewelry Record attachment.
 */
@Composable
internal fun AdvancedSpectroscopyPanel() {
    val context = LocalContext.current
    var subMode by rememberSaveable { mutableIntStateOf(0) } // 0=Import & Plot, 1=Reference Atlas, 2=Instrument Advisor
    var selectedModality by rememberSaveable { mutableStateOf(SpectroscopyModality.RAMAN) }
    var selectedAxis by rememberSaveable { mutableStateOf(SpectroscopyModality.RAMAN.defaultAxis) }
    var rawText by rememberSaveable { mutableStateOf("") }
    var sourceLabel by rememberSaveable { mutableStateOf("") }
    var originKind by rememberSaveable { mutableStateOf("measured") } // measured | simulated
    var bandQuery by rememberSaveable { mutableStateOf("") }
    var showAttachDialog by remember { mutableStateOf(false) }
    var attachFeedback by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.let { text ->
                rawText = text
                sourceLabel = uri.lastPathSegment ?: "Local Spectrum File"
                originKind = "measured"
            }
        }
    }

    val parsed = remember(rawText, selectedModality, selectedAxis) {
        if (rawText.isBlank()) null else AdvancedSpectroscopyEngine.parseLocalSpectrum(rawText, selectedModality, selectedAxis)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Advanced Spectroscopy Companion (7 Modalities)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(AdvancedSpectroscopyEngine.SCIENTIFIC_LIMITATION_NOTICE, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            ResponsiveChipFlow {
                listOf("Local Importer & Plotter", "Band & COD Reference", "Instrument Advisor").forEachIndexed { idx, label ->
                    FilterChip(selected = subMode == idx, onClick = { subMode = idx }, label = { NoWrapLabel(label) })
                }
            }
        }

        when (subMode) {
            0 -> {
                item {
                    ResponsiveChipFlow {
                        ToolChoice("Modality", SpectroscopyModality.entries, selectedModality, { it.label }) { mod ->
                            selectedModality = mod
                            selectedAxis = mod.defaultAxis
                        }
                        ToolChoice("Axis (C11)", ProfessionalValidation.Axis.entries, selectedAxis, { "${it.label} (${it.unit})" }) {
                            selectedAxis = it
                        }
                    }
                    Text(selectedModality.dataClassNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                item {
                    ResponsiveActionRow {
                        Button(
                            onClick = { filePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Import Local File") }
                        OutlinedButton(
                            onClick = {
                                rawText = AdvancedSpectroscopyEngine.syntheticDemoData(selectedModality)
                                sourceLabel = "SYNTHETIC DEMO (${selectedModality.label})"
                                originKind = "simulated"
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Load Synthetic Demo") }
                        OutlinedButton(
                            onClick = { rawText = ""; sourceLabel = ""; attachFeedback = null },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Clear") }
                    }
                }

                item {
                    OutlinedTextField(
                        value = sourceLabel,
                        onValueChange = { sourceLabel = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Provenance / Instrument Label (e.g., 532 nm Raman, Lab Bench)") },
                    )
                }

                item {
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = {
                            rawText = it
                            if (originKind != "simulated") originKind = "measured"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        label = { Text("Two-Column XY Data (CSV/TSV/Commented RRUFF Text)") },
                    )
                }

                if (parsed != null) {
                    item {
                        val lineColor = MaterialTheme.colorScheme.primary
                        val peakColor = MaterialTheme.colorScheme.error
                        val gridColor = MaterialTheme.colorScheme.outlineVariant
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "${selectedModality.label} · ${parsed.points.size} valid points · Origin: ${originKind.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (parsed.rejectedLineCount > 0 || parsed.rejectionReasons.isNotEmpty()) {
                                    Text(
                                        "Rejected lines: ${parsed.rejectedLineCount} — ${parsed.rejectionReasons.joinToString(" ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                if (parsed.points.size >= 2) {
                                    Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                                        val minX = parsed.points.first().x
                                        val maxX = parsed.points.last().x.let { if (it == minX) minX + 1.0 else it }
                                        val minY = parsed.points.minOf { it.y }
                                        val maxY = parsed.points.maxOf { it.y }.let { if (it == minY) minY + 1.0 else it }
                                        val pad = 12f
                                        val plotW = (size.width - pad * 2).coerceAtLeast(1f)
                                        val plotH = (size.height - pad * 2).coerceAtLeast(1f)
                                        drawLine(gridColor, Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), 1.5f)
                                        drawLine(gridColor, Offset(pad, pad), Offset(pad, size.height - pad), 1.5f)

                                        val path = Path()
                                        parsed.points.forEachIndexed { i, pt ->
                                            val px = pad + ((pt.x - minX) / (maxX - minX)).toFloat() * plotW
                                            val py = (size.height - pad) - ((pt.y - minY) / (maxY - minY)).toFloat() * plotH
                                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                        }
                                        drawPath(path, color = lineColor, style = Stroke(width = 2.5f))

                                        parsed.localMaxima.forEach { pk ->
                                            val px = pad + ((pk.x - minX) / (maxX - minX)).toFloat() * plotW
                                            val py = (size.height - pad) - ((pk.y - minY) / (maxY - minY)).toFloat() * plotH
                                            drawCircle(peakColor, radius = 4.5f, center = Offset(px, py))
                                        }
                                    }
                                    Text(
                                        "Axis: ${selectedAxis.label} (${String.format(Locale.US, "%.1f", parsed.points.first().x)} to ${String.format(Locale.US, "%.1f", parsed.points.last().x)} ${selectedAxis.unit})",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                if (parsed.localMaxima.isNotEmpty()) {
                                    Text(
                                        "Unfiltered Local Maxima (no smoothing/baseline fit): " +
                                            parsed.localMaxima.joinToString(", ") {
                                                "${String.format(Locale.US, "%.1f", it.x)} ${selectedAxis.unit}"
                                            },
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (selectedModality == SpectroscopyModality.UV_VIS_NIR && parsed.points.isNotEmpty()) {
                                    val specSamples = remember(parsed.points) {
                                        parsed.points.map { SpectralSample(it.x, it.y) }
                                    }
                                    val valError = remember(specSamples) {
                                        runCatching { GemColorEngine.validateSpectrumInput(specSamples) }.exceptionOrNull()?.message
                                    }
                                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("CIE 1931 2° Spectral Color-Change Pre-Flight (WP-06)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            if (valError == null) {
                                                Text(
                                                    "Transmittance input passed all 8 CIE spectral validation rules (400–700 nm, T ∈ [0,1], gap ≤ 20 nm).",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            } else {
                                                Text(
                                                    "Spectral transmittance pre-flight note: $valError",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                            if (!GemColorFeatureGateConfig.CIE_CC_BY_SA_DATASET_CLEARED) {
                                                Text(
                                                    "Dataset Gate VAL-02 Active: Bundled CIE 1931 2° CMF & D65/D55 CSV integration is intentionally disabled pending CC BY-SA 4.0 redistribution clearance. Analytical Planckian Illuminant A physics and educational optical simulators remain available below.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (parsed.points.isNotEmpty()) {
                                    Button(
                                        onClick = { showAttachDialog = true },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { NoWrapLabel("Attach to Shared Record") }
                                }
                                attachFeedback?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                }
                item { DualIlluminantColorChangePanel() }
                item { PolarizedPleochroismDialPanel() }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = bandQuery,
                        onValueChange = { bandQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Filter bands (e.g., 1332, SiV, 3309, Raman, FTIR, LIBS)") },
                    )
                }
                val filtered = AdvancedSpectroscopyEngine.REFERENCE_BANDS.filter { b ->
                    val q = bandQuery.trim()
                    q.isEmpty() || b.material.contains(q, true) || b.featureLabel.contains(q, true) ||
                        b.position.contains(q, true) || b.modality.label.contains(q, true) ||
                        b.significance.contains(q, true)
                }
                items(filtered, key = { it.id }) { band ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${band.modality.label} · ${band.material} — ${band.featureLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Reference Position: ${band.position}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(band.significance, style = MaterialTheme.typography.bodySmall)
                            Text("Caution: ${band.ambiguityWarning}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                item {
                    Text("COD Crystallographic Structure Metadata (Unit-Cell Models — NOT Measured Spectra)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(AdvancedSpectroscopyEngine.COD_STRUCTURE_REFERENCES, key = { it.codId }) { cod ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text("${cod.mineral} (${cod.formula}) · ${cod.codId}") },
                            supportingContent = { Text(cod.cellSummary) },
                        )
                    }
                }
            }

            else -> {
                items(AdvancedSpectroscopyEngine.INSTRUMENT_ADVISOR) { adv ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(adv.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Primary Modalities: ${adv.primaryModalities.joinToString(", ")}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(adv.rationale, style = MaterialTheme.typography.bodySmall)
                            Text("Limitations: ${adv.limitations}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAttachDialog && parsed != null) {
        val dossiers = remember { ProfessionalRecordStore.loadAllDossiers(context) }
        AlertDialog(
            onDismissRequest = { showAttachDialog = false },
            title = { Text("Attach Spectrum to Shared Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dossiers.isEmpty()) {
                        Text("Create a Shared Record in Examination Workbench first, or tap Create Quick Record.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        dossiers.take(10).forEach { d ->
                            OutlinedCard(
                                onClick = {
                                    val dataJson = StrictJson.stringify(
                                        StrictJson.obj(
                                            "points" to StrictJson.arr(
                                                parsed.points.take(250).map { p ->
                                                    StrictJson.arr(listOf(StrictJson.num(p.x), StrictJson.num(p.y)))
                                                },
                                            ),
                                            "peaks" to StrictJson.arr(
                                                parsed.localMaxima.map { p -> StrictJson.num(p.x) },
                                            ),
                                        ),
                                    )
                                    attachFeedback = runCatching {
                                        ProfessionalRecordStore.saveSpectrumRecord(
                                            context,
                                            PersistedSpectrumRecord(
                                                id = "spec_${System.currentTimeMillis()}",
                                                itemId = d.id,
                                                componentId = d.gemstones.firstOrNull()?.id,
                                                modality = selectedModality.dbKey,
                                                axis = selectedAxis.name,
                                                origin = originKind,
                                                pointCount = parsed.points.size,
                                                dataJson = dataJson,
                                                sourceLabel = sourceLabel.ifBlank { "${selectedModality.label} Import" },
                                                createdAt = Instant.now().toString(),
                                            ),
                                        )
                                        "Attached ${selectedModality.label} spectrum (${parsed.points.size} pts) to '${d.itemTitle.ifBlank { d.id }}'."
                                    }.getOrElse { "Attach failed: ${it.message}" }
                                    showAttachDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListItem(headlineContent = { Text(d.itemTitle.ifBlank { d.id }) }, supportingContent = { Text(d.objectCategory) })
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAttachDialog = false }) { NoWrapLabel("Close") } },
        )
    }
}
