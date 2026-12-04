package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class Lab(val title: String) {
    Diamond("Diamond proportions"), ColorLab("Colored gemstone observation"),
    Spectrum("Spectroscopy simulator"), Inclusions("Inclusion plotting"), Treatment("Treatments and disclosure")
}

@Composable
internal fun GemologyHome(openLab: (Lab) -> Unit, openTool: (Toolkit) -> Unit, openSearch: () -> Unit,
    identify: () -> Unit, minerals: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gemology workspace", style = MaterialTheme.typography.headlineSmall)
                    CutDrawing(EstimatorCut.Round, Modifier.fillMaxWidth().height(100.dp))
                    Button(onClick = openSearch, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Search, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Search the atlas")
                    }
                    FilledTonalButton(onClick = identify, modifier = Modifier.fillMaxWidth()) { Text("Identify a gem") }
                    OutlinedButton(onClick = minerals, modifier = Modifier.fillMaxWidth()) { Text("Mineral profiles") }
                }
            }
        }
        item { Text("Laboratory", style = MaterialTheme.typography.titleLarge) }
        items(Lab.entries) { lab ->
            OutlinedCard(onClick = { openLab(lab) }, modifier = Modifier.fillMaxWidth()) {
                ListItem(headlineContent = { Text(lab.title) }, leadingContent = {
                    Icon(Icons.Filled.Build, null, tint = MaterialTheme.colorScheme.primary)
                })
            }
        }
        item { Text("References and calculators", style = MaterialTheme.typography.titleLarge) }
        items(listOf(
            "Visual mineral comparison" to Toolkit.Compare,
            "Optical properties, instruments and fluorescence" to Toolkit.Optics,
            "Crystallography" to Toolkit.Crystals,
            "Cut illustrations and weight estimates" to Toolkit.Carats,
            "Specific gravity" to Toolkit.Gravity,
            "RI and optical property search" to Toolkit.Index,
            "Bench unit converter" to Toolkit.Units
        )) { (label, tool) ->
            OutlinedCard(onClick = { openTool(tool) }, modifier = Modifier.fillMaxWidth()) {
                ListItem(headlineContent = { Text(label) }, leadingContent = {
                    Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.primary)
                })
            }
        }
    }
}

@Composable
private fun LabControl(label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    suffix: String, change: (Float) -> Unit) {
    Text("$label · ${decimal(value.toDouble(), 1)}$suffix", style = MaterialTheme.typography.labelLarge)
    Slider(value = value, onValueChange = change, valueRange = range,
        modifier = Modifier.semantics { contentDescription = label })
}

@Composable
internal fun DiamondLab() = ToolPage {
    var table by rememberSaveable { mutableFloatStateOf(57f) }
    var crown by rememberSaveable { mutableFloatStateOf(34.5f) }
    var pavilion by rememberSaveable { mutableFloatStateOf(40.8f) }
    var girdle by rememberSaveable { mutableFloatStateOf(3f) }
    var baseline by rememberSaveable { mutableStateOf(floatArrayOf()) }
    val current = BrilliantGeometry(table, crown, pavilion, girdle)
    val comparison = baseline.takeIf { it.size == 4 }?.let { BrilliantGeometry(it[0], it[1], it[2], it[3]) }
    val ink = MaterialTheme.colorScheme.primary
    val ghost = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics {
        contentDescription = "Round brilliant cross section. Calculated depth ${decimal(current.totalDepth, 1)} percent."
    }) {
        fun profile(g: BrilliantGeometry) = Path().apply {
            val unit = minOf(size.width * .86f, size.height / 1.05f)
            val x = size.width / 2
            val y = size.height * .35f
            val c = (g.crownHeight / 100 * unit).toFloat()
            val p = (g.pavilionDepth / 100 * unit).toFloat()
            val t = g.table / 200 * unit
            val r = unit / 2
            val depth = g.girdle / 100 * unit
            moveTo(x - t, y - c); lineTo(x + t, y - c); lineTo(x + r, y)
            lineTo(x + r, y + depth); lineTo(x, y + depth + p)
            lineTo(x - r, y + depth); lineTo(x - r, y); close()
        }
        comparison?.let { drawPath(profile(it), ghost, style = Stroke(2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))) }
        val path = profile(current)
        drawPath(path, ink.copy(alpha = .16f))
        drawPath(path, ink, style = Stroke(2.dp.toPx()))
    }
    SelectionContainerText("Calculated depth · ${decimal(current.totalDepth, 1)}%")
    Text("Crown ${decimal(current.crownHeight, 1)}% · Pavilion ${decimal(current.pavilionDepth, 1)}%")
    comparison?.let {
        val delta = current.totalDepth - it.totalDepth
        Text("Dashed reference · ${decimal(it.totalDepth, 1)}% depth")
        Text("Depth difference · ${if (delta > 0) "+" else ""}${decimal(delta, 1)} percentage points")
        TextButton(onClick = { baseline = floatArrayOf() }) { Text("Clear comparison") }
    }
    TextButton(onClick = { baseline = floatArrayOf(table, crown, pavilion, girdle) }) { Text("Pin profile for comparison") }
    LabControl("Table", table, 48f..72f, "%") { table = it }
    LabControl("Crown angle", crown, 22f..42f, "°") { crown = it }
    LabControl("Pavilion angle", pavilion, 35f..45f, "°") { pavilion = it }
    LabControl("Girdle", girdle, 0f..8f, "%") { girdle = it }
    Text("Educational geometry for a symmetric section with a pointed culet. This tool does not estimate a GIA cut grade.")
}

@Composable
internal fun SpectrumLab() = ToolPage {
    var marker by rememberSaveable { mutableFloatStateOf(550f) }
    var center by rememberSaveable { mutableFloatStateOf(550f) }
    var strength by rememberSaveable { mutableFloatStateOf(.65f) }
    val curve = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val markerColor = MaterialTheme.colorScheme.tertiary
    val transmission = teachingTransmission(marker, center, strength)
    Text("Simulated transmission", style = MaterialTheme.typography.titleLarge)
    Text("100% transmission", style = MaterialTheme.typography.labelSmall)
    Canvas(Modifier.fillMaxWidth().height(158.dp).pointerInput(Unit) {
        detectTapGestures { marker = (380 + it.x / size.width * 400).coerceIn(380f, 780f) }
    }.semantics {
        contentDescription = "Synthetic spectrum from 380 to 780 nanometers. Marker at ${marker.toInt()} nanometers."
    }) {
        val bottom = size.height * .9f
        val path = Path()
        for (nm in 380..780 step 2) {
            val x = (nm - 380) / 400f * size.width
            val y = bottom * (1 - teachingTransmission(nm.toFloat(), center, strength))
            if (nm == 380) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val x = (marker - 380) / 400 * size.width
        drawLine(axis, Offset(0f, bottom), Offset(size.width, bottom), 1.dp.toPx())
        drawPath(path, curve, style = Stroke(2.dp.toPx()))
        drawLine(markerColor, Offset(x, 0f), Offset(x, bottom), 1.dp.toPx())
        drawCircle(markerColor, 4.dp.toPx(), Offset(x, bottom * (1 - transmission)))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("380 nm"); Text("0% transmission"); Text("780 nm")
    }
    Text("Marker transmission · ${decimal(transmission * 100.0, 1)}%")
    LabControl("Wavelength marker", marker, 380f..780f, " nm") { marker = it }
    LabControl("Simulated band center", center, 400f..750f, " nm") { center = it }
    LabControl("Simulated peak absorbance", strength, 0f..2f, "") { strength = it }
    Text("Educational instrument simulation using a synthetic absorption band. No specimen was measured.")
}

@Composable
internal fun InclusionLab() = ToolPage {
    var x by rememberSaveable { mutableFloatStateOf(50f) }
    var y by rememberSaveable { mutableFloatStateOf(50f) }
    var points by rememberSaveable { mutableStateOf(floatArrayOf()) }
    val ink = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)) {
        Canvas(Modifier.fillMaxWidth().height(180.dp).pointerInput(Unit) {
            detectTapGestures {
                val diameter = minOf(size.width, size.height) * .84f
                x = ((it.x - (size.width - diameter) / 2) / diameter * 100).coerceIn(0f, 100f)
                y = ((it.y - (size.height - diameter) / 2) / diameter * 100).coerceIn(0f, 100f)
            }
        }.semantics {
            contentDescription = "Inclusion plot. ${points.size / 2} markers. Cursor at ${x.toInt()}, ${y.toInt()}."
        }) {
            val diameter = minOf(size.width, size.height) * .84f
            val origin = center - Offset(diameter / 2, diameter / 2)
            fun pos(x: Float, y: Float) = origin + Offset(x / 100 * diameter, y / 100 * diameter)
            drawCircle(axis, diameter / 2, style = Stroke(1.dp.toPx()))
            for (index in points.indices step 2) drawCircle(ink, 4.dp.toPx(), pos(points[index], points[index + 1]))
            drawCircle(ink, 7.dp.toPx(), pos(x,y), style = Stroke(1.dp.toPx()))
        }
    }
    LabControl("Horizontal position", x, 0f..100f, "%") { x = it }
    LabControl("Vertical position", y, 0f..100f, "%") { y = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = points.size < 80 && (x - 50)*(x - 50) + (y - 50)*(y - 50) <= 2500,
            onClick = { points += floatArrayOf(x,y) }) { Text("Add marker") }
        OutlinedButton(enabled = points.isNotEmpty(), onClick = { points = points.copyOf(points.size - 2) }) { Text("Undo") }
    }
    Text("Face-up sketch for recording observed locations. Marker position alone cannot establish origin or treatment.")
}

@Composable
internal fun ColorLab() = ToolPage {
    var hue by rememberSaveable { mutableFloatStateOf(145f) }
    var saturation by rememberSaveable { mutableFloatStateOf(.65f) }
    var tone by rememberSaveable { mutableFloatStateOf(.48f) }
    var reference by rememberSaveable { mutableStateOf(floatArrayOf()) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).height(120.dp).background(Color.hsl(hue, saturation, tone), MaterialTheme.shapes.large)
            .semantics { contentDescription = "Current simulated color swatch" })
        if (reference.size == 3) Box(Modifier.weight(1f).height(120.dp)
            .background(Color.hsl(reference[0],reference[1],reference[2]), MaterialTheme.shapes.large)
            .semantics { contentDescription = "Pinned simulated color swatch" })
    }
    TextButton(onClick = { reference = floatArrayOf(hue,saturation,tone) }) { Text("Pin comparison swatch") }
    LabControl("Hue", hue, 0f..359f, "°") { hue = it }
    LabControl("Saturation", saturation, 0f..1f, "") { saturation = it }
    LabControl("Lightness", tone, 0f..1f, "") { tone = it }
    Text("Screen-color exercise using HSL. Lighting, display calibration and viewing conditions affect perceived color. No gemstone grade is assigned.")
}

private val treatmentTopics = listOf(
    "Heating" to "Record the reported result, the method and the source. Appearance alone is insufficient to establish heat treatment.",
    "Filling" to "Record the reported filler and location separately, with any observed effects or source qualifications.",
    "Coating" to "Record the reported surface layer and any documented handling advice as separate observations.",
    "Composite" to "Record the components and assembled structure separately from the identity of any individual gemstone.",
    "Disclosure" to "Keep observed features, seller statements and laboratory conclusions separate. Record the issuer and edition when entering a code."
)

@Composable
internal fun TreatmentLab() = ToolPage {
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(query, { query = it }, singleLine = true, label = { Text("Search treatment topics") },
        modifier = Modifier.fillMaxWidth())
    val hits = treatmentTopics.filter { (title, text) ->
        title.contains(query.trim(), true) || text.contains(query.trim(), true)
    }
    if (hits.isEmpty()) Text("No matching topics.")
    hits.forEach { (title, text) ->
        var expanded by remember(title) { mutableStateOf(false) }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp)) {
                TextButton(onClick = { expanded = !expanded }) { Text(title) }
                if (expanded) Text(text, Modifier.padding(8.dp))
            }
        }
    }
    Text("Reference notes. Issuer codes and edition-specific tables require reviewed distribution permission.")
}
