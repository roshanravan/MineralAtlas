package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val visibleWavelengths = 380f..780f
private val spectralColors = listOf(Color(0xFF6341BD), Color(0xFF314CD8), Color(0xFF00A9D8),
    Color(0xFF1FA86A), Color(0xFFE8CE31), Color(0xFFF4842C), Color(0xFFCB2A3D))

internal fun wavelengthInput(value: String): Float? =
    parseWeightNumber(value)?.takeIf { it in 380.0..780.0 }?.toFloat()

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpectrumLab(repository: ScienceRepository, onReference: (String) -> Unit, identify: () -> Unit) = ToolPage {
    val catalog = repository.foundation
    val options = remember(catalog) { catalog.entities.values.filter { entity ->
        catalog.forEntity(entity.id).any { it.wavelength != null }
    }.map { it.id } }
    var primary by rememberSaveable { mutableStateOf(options.firstOrNull().orEmpty()) }
    var overlay by rememberSaveable { mutableStateOf("") }
    var published by rememberSaveable { mutableStateOf(true) }
    var absorption by rememberSaveable { mutableStateOf(false) }
    var marker by rememberSaveable { mutableFloatStateOf(550f) }
    var entry by rememberSaveable { mutableStateOf("550") }
    var bandCenter by rememberSaveable { mutableFloatStateOf(550f) }
    var height by rememberSaveable { mutableFloatStateOf(.65f) }
    var pin by rememberSaveable { mutableStateOf(floatArrayOf()) }
    fun move(value: Float) { marker = value; entry = decimal(value.toDouble(), 1) }
    fun name(id: String) = catalog.entities[id]?.name ?: "None"
    val bands = catalog.forEntity(primary).filter { it.wavelength != null }
    val otherBands = catalog.forEntity(overlay).filter { it.wavelength != null }
    val principal = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val markerColor = MaterialTheme.colorScheme.onSurface
    val grid = MaterialTheme.colorScheme.outlineVariant
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(published, { published = true }, { Text("Published bands") })
        FilterChip(!published, { published = false }, { Text("Simulation") })
    }
    if (published) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolChoice("Gemstone", options, primary, ::name) {
                primary = it
                if (overlay == it) overlay = ""
            }
            ToolChoice("Overlay", listOf("") + options.filterNot { it == primary }, overlay, ::name) { overlay = it }
        }
        Text("Published band positions · intensity unavailable", style = MaterialTheme.typography.labelLarge)
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!absorption, { absorption = false }, { Text("Transmission") })
            FilterChip(absorption, { absorption = true }, { Text("Absorbance") })
        }
        Text(if (absorption) "Simulated absorbance (A)" else "Simulated transmission (%)",
            style = MaterialTheme.typography.labelLarge)
    }
    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row {
                if (!published) Column(Modifier.width(32.dp).height(152.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    for (tick in if (absorption) listOf("2", "1", "0") else listOf("100", "50", "0"))
                        Text(tick, style = MaterialTheme.typography.labelSmall)
                }
                Column(Modifier.weight(1f)) {
                    Canvas(Modifier.fillMaxWidth().height(152.dp).pointerInput(Unit) {
                        detectTapGestures { move((380f + it.x / size.width * 400f).coerceIn(visibleWavelengths)) }
                    }.semantics {
                        contentDescription = "${if (published) "Published wavelength positions" else "Educational curve"}. Marker at ${decimal(marker.toDouble(), 2)} nm."
                    }) {
                        fun x(nm: Float) = (nm - 380f) / 400f * size.width
                        val bottom = size.height - 1.dp.toPx()
                        for (nm in 380..780 step 100)
                            drawLine(grid, Offset(x(nm.toFloat()),0f), Offset(x(nm.toFloat()),bottom))
                        if (published) {
                            fun lane(rows: List<FoundationObservation>, at: Float, color: Color) {
                                drawLine(grid, Offset(0f,at), Offset(size.width,at))
                                for (row in rows) {
                                    val wave = row.wavelength ?: continue
                                    if (wave.high < 380 || wave.low > 780) continue
                                    val low = x(wave.low.toFloat().coerceIn(visibleWavelengths))
                                    val high = x(wave.high.toFloat().coerceIn(visibleWavelengths))
                                    drawRect(color, Offset(low - 1.dp.toPx(),at-13.dp.toPx()),
                                        Size(maxOf(3.dp.toPx(),high-low),26.dp.toPx()))
                                }
                            }
                            lane(bands,bottom*.32f,principal)
                            if (overlay.isNotEmpty()) lane(otherBands,bottom*.72f,secondary)
                        } else {
                            for (step in 0..2) {
                                val y = step / 2f * bottom
                                drawLine(grid,Offset(0f,y),Offset(size.width,y))
                            }
                            fun curve(c: Float, h: Float, ink: Color) {
                                val path = Path()
                                for (nm in 380..780 step 2) {
                                    val y = (1f - spectrumGraphValue(nm.toFloat(), c, h, absorption)) * bottom
                                    if (nm == 380) path.moveTo(x(nm.toFloat()), y) else path.lineTo(x(nm.toFloat()), y)
                                }
                                drawPath(path,ink,style=Stroke(2.dp.toPx()))
                            }
                            if (pin.size == 2) curve(pin[0],pin[1],secondary)
                            curve(bandCenter,height,principal)
                        }
                        drawLine(markerColor, Offset(x(marker),0f), Offset(x(marker),bottom), 1.5.dp.toPx())
                    }
                    Box(Modifier.fillMaxWidth().height(8.dp).background(Brush.horizontalGradient(spectralColors)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (nm in 380..780 step 100) Text(nm.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("Wavelength (nm)", style = MaterialTheme.typography.labelMedium)
        }
    }
    if (published) Text("${name(primary)}${if (overlay.isEmpty()) "" else "  /  ${name(overlay)}"} · top lane first")
    else Text(if (pin.isEmpty()) "Live model" else "Primary · live model   /   Accent · pinned model")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(entry, { raw ->
            entry = raw.take(12)
            wavelengthInput(entry)?.let { marker = it }
        }, label = { Text("Marker (nm)") }, singleLine = true, isError = wavelengthInput(entry) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.width(140.dp))
        if (!published) {
            val y = spectrumGraphValue(marker,bandCenter,height,absorption)
            Text(if (absorption) "${decimal(y * 2.0, 3)} A" else "${decimal(y * 100.0, 1)}% T",
                modifier = Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleMedium)
        }
    }
    if (wavelengthInput(entry) == null) Text("Enter a wavelength from 380 to 780 nm.", color = MaterialTheme.colorScheme.error)
    Slider(marker, ::move, valueRange = visibleWavelengths, modifier = Modifier.semantics {
        contentDescription = "Wavelength marker"
    })
    if (published) {
        Text("These are reported positions and ranges. Full calibrated measured traces are unavailable in this release.")
        var expanded by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide band explanations" else "Explain absorption bands") }
        if (expanded) for (row in bands + otherBands) {
            val source = catalog.sources.getValue(row.source)
            Text("${name(row.entity)} · ${row.value} nm · ${source.edition}", style = MaterialTheme.typography.titleSmall)
            Text(row.context, style = MaterialTheme.typography.bodySmall)
            val midpoint = row.wavelength?.let { ((it.low + it.high) / 2).toFloat() }
            if (midpoint != null && midpoint in visibleWavelengths) {
                TextButton(onClick = { move(midpoint) }) { Text("Move marker to ${row.value} nm") }
            } else Text("Outside the visible plot.", style = MaterialTheme.typography.labelSmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (primary.isNotEmpty()) TextButton(onClick = { onReference(primary) }) { Text("Reference and mineral profile") }
            if (overlay.isNotEmpty()) TextButton(onClick = { onReference(overlay) }) { Text("Overlay reference") }
            TextButton(onClick = identify) { Text("Open Identify") }
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { pin = floatArrayOf(bandCenter,height) }) { Text("Pin simulation") }
            if (pin.isNotEmpty()) TextButton(onClick = { pin = floatArrayOf() }) { Text("Clear overlay") }
        }
        LabControl("Synthetic band center", bandCenter, 400f..750f, " nm") { bandCenter = it }
        LabControl("Synthetic peak absorbance", height, 0f..2f, " A") { height = it }
        Text("Educational Gaussian band. The model uses T = 10⁻ᴬ and contains no measured gemstone data.")
    }
}

@Composable
private fun FacetedColor(hue: Float, saturation: Float, tone: Float, label: String, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier.semantics { contentDescription = label }) {
        val radius = minOf(size.width,size.height)*.45f
        fun points(r: Float, phase: Double) = (0..7).map { i ->
            val theta = (i / 4.0 + phase) * PI
            center + Offset(cos(theta).toFloat()*r, sin(theta).toFloat()*r)
        }
        fun facet(vertex: List<Offset>, delta: Float) {
            val path = Path().apply {
                moveTo(vertex[0].x,vertex[0].y)
                vertex.drop(1).forEach { lineTo(it.x,it.y) }
                close()
            }
            drawPath(path,Color.hsl(hue,saturation,(tone+delta).coerceIn(0f,1f)))
            drawPath(path,outline.copy(alpha=.65f),style=Stroke(1.dp.toPx()))
        }
        val edge = points(radius,.125)
        val table = points(radius*.55f,.125)
        for (i in edge.indices) {
            val j = (i+1)%edge.size
            facet(listOf(edge[i],edge[j],table[j]),delta=if (i%2==0) .14f else -.12f)
            facet(listOf(edge[i],table[j],table[i]),delta=if (i%3==0) -.16f else .08f)
        }
        facet(table,delta=0f)
    }
}

@Composable
private fun GraphicScale(label: String, value: Float, maximum: Float, colors: List<Color>, onMove: (Float)->Unit) {
    Text("$label · ${decimal(value.toDouble(), 2)}", style = MaterialTheme.typography.labelLarge)
    Box(Modifier.fillMaxWidth().height(12.dp).background(Brush.horizontalGradient(colors),MaterialTheme.shapes.small))
    Slider(value,onMove,valueRange=0f..maximum,modifier=Modifier.semantics { contentDescription = label })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorLab(repository: ScienceRepository, onReference: (String) -> Unit) = ToolPage {
    var hue by rememberSaveable { mutableFloatStateOf(145f) }
    var saturation by rememberSaveable { mutableFloatStateOf(.65f) }
    var tone by rememberSaveable { mutableFloatStateOf(.48f) }
    var pins by rememberSaveable { mutableStateOf(floatArrayOf()) }
    var selected by rememberSaveable { mutableStateOf("gem.aquamarine") }
    val catalog = repository.foundation
    val gems = listOf("gem.aquamarine","gem.ruby","gem.tanzanite")

    val modifiers = listOf("Red","Orange","Yellow","Yellowish green","Green","Bluish green",
        "Greenish blue","Blue","Violet","Purplish violet","Purple","Purplish red")
    val description = modifiers[((hue + 15) / 30).toInt()%12]
    Text(description,style=MaterialTheme.typography.titleLarge)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f)) {
            FacetedColor(hue,saturation,tone,"Current color, $description",Modifier.fillMaxWidth().height(96.dp))
            Text("Current",style=MaterialTheme.typography.labelMedium)
        }
        for (i in pins.indices step 3) Column(Modifier.weight(1f)) {
            FacetedColor(pins[i],pins[i+1],pins[i+2],"Pinned color ${i/3+1}",Modifier.fillMaxWidth().height(96.dp))
            Text("Pin ${i/3+1}",style=MaterialTheme.typography.labelMedium)
        }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        TextButton(enabled=pins.size<9,onClick={ pins += floatArrayOf(hue,saturation,tone) }) { Text("Pin color") }
        if (pins.isNotEmpty()) TextButton(onClick={ pins=pins.copyOf(pins.size-3) }) { Text("Remove last pin") }
    }
    ToolChoice("Hue family", modifiers.indices.toList(), ((hue + 15) / 30).toInt() % 12, { modifiers[it] }) { hue = it * 30f }
    val tones = listOf("Very dark" to .18f, "Dark" to .31f, "Medium" to .48f, "Light" to .65f, "Very light" to .81f)
    val strengths = listOf("Grayish" to .13f, "Weak" to .32f, "Moderate" to .49f, "Strong" to .65f, "Vivid" to .87f)
    Text("Tone progression · lightness", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tones.forEach { (label, value) ->
            FilterChip(tone == value, { tone = value }, { Text(label) }, leadingIcon = {
                Box(Modifier.size(18.dp).background(Color.hsl(hue, saturation, value), MaterialTheme.shapes.small))
            })
        }
    }
    Text("Saturation progression · strength of hue", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        strengths.forEach { (label, value) ->
            FilterChip(saturation == value, { saturation = value }, { Text(label) }, leadingIcon = {
                Box(Modifier.size(18.dp).background(Color.hsl(hue, value, tone), MaterialTheme.shapes.small))
            })
        }
    }
    DictionaryLink("Hue")
    DictionaryLink("Tone")
    DictionaryLink("Saturation")
    ToolChoice("Gemstone context",gems,selected,{ catalog.entities.getValue(it).name }) { selected=it }
    val context = when (selected) {
        "gem.ruby" -> "Ruby is red corundum. The reference includes specimen-dependent chromium absorption."
        "gem.tanzanite" -> "The linked study identifies a surface-coated set. Its observations apply to those specimens."
        else -> "The Mexican aquamarine study relates iron absorption to the appearance of the studied blue beryl."
    }
    Text(context,style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={ onReference(selected) }) { Text("Open gemstone reference") }
    Text("Illustrative comparison swatches. Display calibration, illumination and viewing conditions affect appearance. The steps have no calibrated measurement or laboratory grade.")
}
