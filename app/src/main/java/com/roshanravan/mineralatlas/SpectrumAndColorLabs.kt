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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.*
import com.roshanravan.mineralatlas.visualizer.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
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
            Text("${name(row.entity)} · ${row.value} nm", style = MaterialTheme.typography.titleSmall)
            Text(row.context, style = MaterialTheme.typography.bodySmall)
            SourceAttributionLine(listOf(
                SourceReferenceDetail(
                    title = formatCleanSourceLabel(source.edition),
                    authorOrInstitution = source.issuer,
                    pageOrChart = source.locator.takeIf(String::isNotBlank),
                )
            ))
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

internal data class GemColorContext(
    val id: String,
    val name: String,
    val subtitle: String,
    val aliases: List<String>,
    val hues: List<String>,
    val coloringAgents: List<String>,
    val absorption: List<String>,
    val phenomenaAndOptics: List<String>,
    val notes: List<String>,
    val sources: List<String>,
    val atlasId: String? = null,
    val foundationId: String? = null,
    val profileId: Long? = null
) {
    private val searchable = dictionaryKey(
        (listOf(name, subtitle) + aliases + hues + coloringAgents + absorption + phenomenaAndOptics).joinToString(" ")
    )

    fun matches(query: String): Boolean {
        val tokens = dictionaryKey(query).split(' ').filter(String::isNotBlank)
        return tokens.isEmpty() || tokens.all(searchable::contains)
    }
}

internal val commonGemstoneColorKeys = setOf(
    "diamond", "ruby", "sapphire", "corundum", "emerald", "aquamarine", "beryl",
    "spinel", "garnet", "almandine garnet", "pyrope", "spessartite", "demantoid",
    "tourmaline", "quartz", "amethyst", "citrine", "tanzanite", "zoisite",
    "alexandrite", "chrysoberyl", "opal", "topaz", "zircon", "peridot",
    "jadeite", "nephrite", "kunzite", "spodumene", "morganite", "turquoise", "pearl", "iolite"
)

internal fun isCommonGemstoneContext(name: String): Boolean =
    dictionaryKey(name) in commonGemstoneColorKeys

internal fun buildGemColorContexts(
    foundation: FoundationCatalog,
    atlas: AtlasData,
    identification: List<IdentificationRecord>
): List<GemColorContext> {
    val byName = identification.groupBy { dictionaryKey(it.mineral.name) }
    val byProfile = identification.filter { it.profileId != null }.groupBy { it.profileId!! }
    val byAtlas = identification.flatMap { rec -> rec.atlasIds.map { it to rec } }.groupBy({ it.first }, { it.second })

    fun foundationAgentSummary(entityId: String): List<String> {
        val obs = foundation.forEntity(entityId)
        val agents = mutableListOf<String>()
        if (obs.any { it.context.contains("chromium", ignoreCase = true) }) {
            agents += "Chromium (Cr) — cited in specimen UV–Vis absorption study"
        }
        if (obs.any { it.context.contains("iron", ignoreCase = true) }) {
            agents += "Iron (Fe) — cited in specimen UV–Vis absorption study"
        }
        return agents
    }

    fun foundationAbsorption(entityId: String): List<String> =
        foundation.forEntity(entityId).filter { it.wavelength != null }.map { row ->
            val src = foundation.sources[row.source]
            "${row.value} nm (${row.context}${src?.let { " · ${it.issuer} ${it.edition}" }.orEmpty()})"
        }

    fun foundationStudyNote(entityId: String): List<String> = when (entityId) {
        "gem.ruby" -> listOf("Ruby is red corundum. Specimen-dependent chromium absorption bands are documented in the linked GIA study.")
        "gem.tanzanite" -> listOf("The linked GIA study documents a surface-coated tanzanite set; optical observations apply to those studied specimens.")
        "gem.aquamarine" -> listOf("The linked GIA study relates iron-related absorption bands to the blue appearance of the studied Mexican beryl.")
        "mineral.spinel" -> listOf("The linked GIA Lab Note documents a dark pink-purple spinel specimen containing a spinel inclusion.")
        else -> emptyList()
    }

    fun opticalFromRecords(records: List<IdentificationRecord>): Triple<List<String>, List<String>, List<String>> {
        val absorption = mutableSetOf<String>()
        val optics = mutableSetOf<String>()
        val sources = mutableSetOf<String>()
        records.forEach { rec ->
            rec.references(Diagnostic.Absorption).forEach { prop ->
                absorption += prop.display
                sources += prop.source
            }
            rec.references(Diagnostic.Pleochroism).forEach { prop ->
                optics += "Pleochroism: ${prop.display}"
                sources += prop.source
            }
            rec.references(Diagnostic.Fluorescence).forEach { prop ->
                optics += "UV fluorescence: ${prop.display}"
                sources += prop.source
            }
            rec.references(Diagnostic.Dispersion).forEach { prop ->
                optics += "Dispersion: ${prop.display}"
                sources += prop.source
            }
        }
        return Triple(absorption.toList(), optics.toList(), sources.toList())
    }

    val contexts = mutableListOf<GemColorContext>()
    val coveredKeys = mutableSetOf<String>()

    val readyAtlas = atlas as? AtlasData.Ready
    val foundationByName = foundation.entities.values.associateBy { dictionaryKey(it.name) }

    if (readyAtlas != null) {
        readyAtlas.materials.filter { it.terms[AtlasTerm.Color].orEmpty().isNotEmpty() }.forEach { material ->
            val key = dictionaryKey(material.name)
            coveredKeys += key
            val linkedRecords = (byAtlas[material.id].orEmpty() + byName[key].orEmpty()).distinctBy { it.mineral.id }
            val (recAbs, recOptics, recSources) = opticalFromRecords(linkedRecords)
            val foundationEntity = foundationByName[key]
            val fId = foundationEntity?.id
            val fAgents = fId?.let(::foundationAgentSummary).orEmpty()
            val fAbs = fId?.let(::foundationAbsorption).orEmpty()
            val fNotes = fId?.let(::foundationStudyNote).orEmpty()
            val fSources = fId?.let { id ->
                foundation.forEntity(id).mapNotNull { foundation.sources[it.source]?.let { s -> "${s.issuer} · ${s.edition}" } }.distinct()
            }.orEmpty()
            val profileId = linkedRecords.mapNotNull { it.profileId }.firstOrNull()
            val phenom = buildList {
                if (material.name.contains("color-change", ignoreCase = true) ||
                    material.aliases.any { it.contains("alexandrite", ignoreCase = true) || it.contains("color-change", ignoreCase = true) }) {
                    add("Color-change behavior referenced in source material name/aliases")
                }
                addAll(recOptics)
            }.distinct()
            contexts += GemColorContext(
                id = "atlas:${material.id}",
                name = material.name,
                subtitle = "Chart ${material.chart}, row ${material.row}",
                aliases = material.aliases + listOfNotNull(material.profileName),
                hues = material.terms[AtlasTerm.Color].orEmpty().sorted(),
                coloringAgents = fAgents,
                absorption = (fAbs + recAbs).distinct(),
                phenomenaAndOptics = phenom,
                notes = (fNotes + material.notes).distinct(),
                sources = (listOf("${readyAtlas.source} · Chart ${material.chart}, row ${material.row}") + fSources + recSources).distinct(),
                atlasId = material.id,
                foundationId = fId,
                profileId = profileId
            )
        }
    }

    // Add distinct identification-evidence varieties/species that carry meaningful color/spectral/optical data
    // (exclude records whose only optical field is Pleochroism=none with no color, absorption, or fluorescence)
    identification.filter { it.gemReference || it.additional.isNotEmpty() }.forEach { rec ->
        val key = dictionaryKey(rec.mineral.name)
        if (key in coveredKeys) return@forEach
        val colors = rec.references(Diagnostic.Color).flatMap { it.terms }.distinct().sorted()
        val (recAbs, recOptics, recSources) = opticalFromRecords(listOf(rec))
        val meaningfulOptics = recOptics.filterNot { it.equals("Pleochroism: none", ignoreCase = true) }
        val isColorChange = rec.mineral.name.contains("color-change", ignoreCase = true) ||
            rec.mineral.name.equals("Alexandrite", ignoreCase = true)
        if (colors.isEmpty() && recAbs.isEmpty() && meaningfulOptics.isEmpty() && !isColorChange) return@forEach
        val foundationEntity = foundationByName[key]
        val fId = foundationEntity?.id
        val fAgents = fId?.let(::foundationAgentSummary).orEmpty()
        val fAbs = fId?.let(::foundationAbsorption).orEmpty()
        val fNotes = fId?.let(::foundationStudyNote).orEmpty()
        val phenom = buildList {
            if (isColorChange) {
                add("Color-change variety documented in local laboratory reference")
            }
            addAll(meaningfulOptics)
        }.distinct()
        coveredKeys += key
        contexts += GemColorContext(
            id = "evidence:$key",
            name = rec.mineral.name,
            subtitle = rec.species?.let { "Variety of $it" } ?: "Laboratory reference",
            aliases = listOfNotNull(rec.species),
            hues = colors.map { it.replaceFirstChar(Char::uppercase) },
            coloringAgents = fAgents,
            absorption = (fAbs + recAbs).distinct(),
            phenomenaAndOptics = phenom,
            notes = fNotes,
            sources = (recSources + rec.references(Diagnostic.Color).map { it.source }).distinct(),
            atlasId = rec.atlasIds.firstOrNull(),
            foundationId = fId,
            profileId = rec.profileId ?: byProfile.keys.firstOrNull { it == rec.mineral.id }
        )
    }

    // Ensure all Foundation color/spectral entities are always present (especially in standard builds)
    listOf("gem.ruby", "gem.aquamarine", "gem.tanzanite", "mineral.spinel").forEach { entityId ->
        val entity = foundation.entities[entityId] ?: return@forEach
        val key = dictionaryKey(entity.name)
        if (key in coveredKeys) return@forEach
        val fSources = foundation.forEntity(entityId)
            .mapNotNull { foundation.sources[it.source]?.let { s -> "${s.issuer} · ${s.edition} (${s.locator})" } }
            .distinct()
        val documentedHues = when (entityId) {
            "gem.ruby" -> listOf("Red")
            "gem.aquamarine" -> listOf("Blue")
            "mineral.spinel" -> listOf("Dark pink-purple (studied specimen)")
            else -> emptyList()
        }
        val optics = if (entityId == "gem.tanzanite") {
            listOf("Surface-coated specimen study; see disclosure notes")
        } else emptyList()
        coveredKeys += key
        contexts += GemColorContext(
            id = "foundation:$entityId",
            name = entity.name,
            subtitle = "Foundation reference study",
            aliases = entity.aliases,
            hues = documentedHues,
            coloringAgents = foundationAgentSummary(entityId),
            absorption = foundationAbsorption(entityId),
            phenomenaAndOptics = optics,
            notes = foundationStudyNote(entityId),
            sources = fSources,
            foundationId = entityId
        )
    }

    return contexts.sortedWith(
        compareBy<GemColorContext> { !isCommonGemstoneContext(it.name) }
            .thenBy { dictionaryKey(it.name) }
    )
}

/**
 * Upgraded Perceptual Gemstone Color Lab (`WP-02` + `WP-04`):
 * - 31 GIA-aligned colored-stone hues (`GemNomenclatureValidator.COLORED_STONE_HUES_31`)
 * - Tone 0–10 (`Colorless` to `Black`) & Saturation 1–6 (warm `Brownish` vs cool `Grayish`)
 * - Perceptual OKLCH / CIELAB / Display P3 rendering via `GemColorEngine` (zero `Color.hsl`)
 * - Gap-free procedural 7-cut `ProceduralGemFacetCanvas` + expandable Cut-Optics simulator
 * - Munsell N6 neutral viewing surround toggle + live pairwise CIEDE2000 (ΔE00) across pinned swatches
 */
internal fun formatColorLabSummary(
    hueAbbr: String,
    hueName: String,
    tone: Int,
    saturation: Int,
    isWarm: Boolean,
    cutLabel: String,
    surroundLabel: String,
    pinnedRefLabel: String? = null,
    deltaE00VsRef: Double? = null,
): String {
    val toneDesc = GemNomenclatureValidator.TONE_LABELS[tone] ?: "Tone $tone"
    val satDesc = GemNomenclatureValidator.saturationDescriptor(saturation, isWarm)
    val family = if (isWarm) "Warm" else "Cool"
    val deltaPart = if (pinnedRefLabel != null && deltaE00VsRef != null) {
        " · ΔE00 vs $pinnedRefLabel: ${String.format(Locale.US, "%.2f", deltaE00VsRef)}"
    } else ""
    return "ColorLab Grade: $hueAbbr $tone/$saturation ($hueName) · $toneDesc · $satDesc ($family) · Cut: $cutLabel · Surround: $surroundLabel$deltaPart"
}

internal fun formatColorLabFullTelemetry(
    summary: String,
    lab: com.roshanravan.mineralatlas.color.CieLab,
    okLch: com.roshanravan.mineralatlas.color.OkLch,
    rgb: com.roshanravan.mineralatlas.color.GamutMappedRgb,
    ri: Double,
    lightReturnPct: Int,
    windowingPct: Int,
    extinctionPct: Int,
    criticalAngleDeg: Double,
): String = buildString {
    appendLine(summary)
    appendLine(
        "CIE L*a*b* (D65): L*=${String.format(Locale.US, "%.2f", lab.l)}, a*=${String.format(Locale.US, "%+.2f", lab.a)}, b*=${String.format(Locale.US, "%+.2f", lab.b)}, C*=${String.format(Locale.US, "%.2f", lab.chroma)}, h=${String.format(Locale.US, "%.1f°", lab.hueDeg)}"
    )
    appendLine(
        "OKLCH: L=${String.format(Locale.US, "%.4f", okLch.l)}, C=${String.format(Locale.US, "%.4f", okLch.c)}, h=${String.format(Locale.US, "%.1f°", okLch.hDeg)}"
    )
    appendLine(
        "Display P3: R=${String.format(Locale.US, "%.4f", rgb.p3R)}, G=${String.format(Locale.US, "%.4f", rgb.p3G)}, B=${String.format(Locale.US, "%.4f", rgb.p3B)} · sRGB=${rgb.toHex()} · sRGB gamut=${if (rgb.isInSrgbGamut) "in-gamut" else "wide-gamut mapped"}"
    )
    append(
        "Optics (RI ${String.format(Locale.US, "%.3f", ri)}): Return ~$lightReturnPct%, Window $windowingPct%, Extinction $extinctionPct%, θc ${String.format(Locale.US, "%.1f°", criticalAngleDeg)}"
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorLab(
    repository: ScienceRepository,
    onReference: (String) -> Unit,
    onProfile: (Long) -> Unit,
    onAtlas: (String) -> Unit
) = ToolPage {
    var hueId by rememberSaveable { mutableIntStateOf(15) } // 15 = Green (classic emerald/peridot anchor)
    var tone by rememberSaveable { mutableIntStateOf(5) } // Medium
    var saturation by rememberSaveable { mutableIntStateOf(5) } // Strong
    var cutCode by rememberSaveable { mutableStateOf(CutShapePreset.OVAL.code) }
    var surroundCode by rememberSaveable { mutableStateOf(MunsellSurroundOption.MUNSELL_N6.code) }
    var showOpticsDrawer by rememberSaveable { mutableStateOf(false) }
    var windowingPct by rememberSaveable { mutableIntStateOf(0) }
    var extinctionPct by rememberSaveable { mutableIntStateOf(15) }
    var riPreset by rememberSaveable { mutableDoubleStateOf(1.77) }
    // Each pin stores 3 ints: [hueId, tone, saturation], up to 3 pins (9 ints)
    var pins by rememberSaveable { mutableStateOf(intArrayOf()) }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var commonOnly by rememberSaveable { mutableStateOf(false) }

    val contexts by produceState<List<GemColorContext>?>(null, repository) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            buildGemColorContexts(
                foundation = repository.foundation,
                atlas = repository.gemPropertyAtlas,
                identification = repository.identificationCatalog().orEmpty()
            )
        }
    }
    val allContexts = contexts.orEmpty()
    val matches = remember(allContexts, query, commonOnly) {
        allContexts.filter { (!commonOnly || isCommonGemstoneContext(it.name)) && it.matches(query) }
    }

    val hues31 = GemNomenclatureValidator.COLORED_STONE_HUES_31
    val activeHue = remember(hueId) { hues31.firstOrNull { it.id == hueId } ?: hues31.first() }
    val activeCut = remember(cutCode) { CutShapePreset.entries.firstOrNull { it.code == cutCode } ?: CutShapePreset.OVAL }
    val activeSurround = remember(surroundCode) {
        MunsellSurroundOption.entries.firstOrNull { it.code == surroundCode } ?: MunsellSurroundOption.MUNSELL_N6
    }

    val currentOkLch = remember(hueId, tone, saturation) {
        ColorVisualizerEngine.educationalHtsToOkLch(activeHue.id, tone, saturation)
    }
    val currentXyz = remember(currentOkLch) { GemColorEngine.okLchToXyzD65(currentOkLch) }
    val currentLab = remember(currentXyz) { GemColorEngine.xyzToLab(currentXyz) }
    val currentRgb = remember(currentXyz) { GemColorEngine.xyzD65ToDisplayRgb(currentXyz) }
    val currentRender = remember(currentOkLch, activeCut, riPreset, windowingPct, extinctionPct, activeSurround) {
        ColorVisualizerEngine.renderFacetCut(
            bodyOkLch = currentOkLch,
            shape = activeCut,
            refractiveIndex = riPreset,
            windowingPct = windowingPct,
            extinctionPct = extinctionPct,
            surroundMunsellValue = activeSurround.munsellValue ?: 6.0,
        )
    }
    val notation = remember(activeHue.id, tone, saturation) {
        GemNomenclatureValidator.formatColoredStoneNotation(activeHue.id, tone, saturation)
    }

    Text("${activeHue.abbr} $tone/$saturation · ${activeHue.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text(
        "${GemNomenclatureValidator.TONE_LABELS[tone]} · ${GemNomenclatureValidator.saturationDescriptor(saturation, activeHue.isWarm)} (${if (activeHue.isWarm) "Warm" else "Cool"} family)",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    GamutAndBasisBadgeRow(mappedRgb = currentRgb, basisLabel = "Educational Simulation · Perceptual OKLCH")

    // Main Procedural Facet Preview + Pinned Swatches with live CIEDE2000 (ΔE00)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProceduralGemFacetCanvas(
                renderResult = currentRender,
                description = "Current perceptual gemstone preview: $notation in ${activeCut.label} cut",
                surround = activeSurround,
                modifier = Modifier.fillMaxWidth().height(148.dp),
            )
            Text("Current · ${currentRgb.toHex()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        for (i in pins.indices step 3) {
            val pHueId = pins[i]
            val pTone = pins[i + 1]
            val pSat = pins[i + 2]
            val pHue = hues31.firstOrNull { it.id == pHueId } ?: hues31.first()
            val pLch = remember(pHueId, pTone, pSat) { ColorVisualizerEngine.educationalHtsToOkLch(pHueId, pTone, pSat) }
            val pXyz = remember(pLch) { GemColorEngine.okLchToXyzD65(pLch) }
            val pLab = remember(pXyz) { GemColorEngine.xyzToLab(pXyz) }
            val pRender = remember(pLch, activeCut, riPreset, activeSurround) {
                ColorVisualizerEngine.renderFacetCut(
                    bodyOkLch = pLch,
                    shape = activeCut,
                    refractiveIndex = riPreset,
                    windowingPct = 0,
                    extinctionPct = 15,
                    surroundMunsellValue = activeSurround.munsellValue ?: 6.0,
                )
            }
            val de00 = remember(currentLab, pLab) { GemColorEngine.deltaE2000(currentLab, pLab) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ProceduralGemFacetCanvas(
                    renderResult = pRender,
                    description = "Pinned color ${i / 3 + 1}: ${pHue.abbr} $pTone/$pSat, ΔE00 ${String.format(Locale.US, "%.1f", de00)} from current",
                    surround = activeSurround,
                    modifier = Modifier.fillMaxWidth().height(148.dp),
                )
                Text(
                    "Pin ${i / 3 + 1} · ${pHue.abbr} $pTone/$pSat",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "ΔE00 = ${String.format(Locale.US, "%.2f", de00)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    // Perceptual Colorimetry Telemetry Strip (CIE L*a*b* / OKLCH / Hex)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "CIE L*a*b* (D65): L* ${String.format(Locale.US, "%.1f", currentLab.l)} · a* ${String.format(Locale.US, "%+.1f", currentLab.a)} · b* ${String.format(Locale.US, "%+.1f", currentLab.b)} · C* ${String.format(Locale.US, "%.1f", currentLab.chroma)}",
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                "OKLCH: L ${String.format(Locale.US, "%.3f", currentOkLch.l)} · C ${String.format(Locale.US, "%.3f", currentOkLch.c)} · h ${String.format(Locale.US, "%.1f°", currentOkLch.hDeg)} · sRGB ${currentRgb.toHex()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Optical surface (RI ${String.format(Locale.US, "%.3f", riPreset)}): Light Return ~${currentRender.simulatedLightReturnPct}% · Window ${windowingPct}% · Extinction ${extinctionPct}% · θc ${String.format(Locale.US, "%.1f°", currentRender.opticalPhysics.criticalAngleDeg)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val firstPinSummary = remember(pins, currentLab, hues31) {
        if (pins.size < 3) null else {
            val pHue = hues31.firstOrNull { it.id == pins[0] } ?: hues31.first()
            val pLch = ColorVisualizerEngine.educationalHtsToOkLch(pins[0], pins[1], pins[2])
            val pLab = GemColorEngine.xyzToLab(GemColorEngine.okLchToXyzD65(pLch))
            "${pHue.abbr} ${pins[1]}/${pins[2]}" to GemColorEngine.deltaE2000(currentLab, pLab)
        }
    }
    val copySummaryText = remember(activeHue, tone, saturation, activeCut, activeSurround, firstPinSummary) {
        formatColorLabSummary(
            hueAbbr = activeHue.abbr,
            hueName = activeHue.name,
            tone = tone,
            saturation = saturation,
            isWarm = activeHue.isWarm,
            cutLabel = activeCut.label,
            surroundLabel = activeSurround.label,
            pinnedRefLabel = firstPinSummary?.first,
            deltaE00VsRef = firstPinSummary?.second,
        )
    }
    val copyFullTelemetryText = remember(copySummaryText, currentLab, currentOkLch, currentRgb, riPreset, currentRender, windowingPct, extinctionPct) {
        formatColorLabFullTelemetry(
            summary = copySummaryText,
            lab = currentLab,
            okLch = currentOkLch,
            rgb = currentRgb,
            ri = riPreset,
            lightReturnPct = currentRender.simulatedLightReturnPct,
            windowingPct = windowingPct,
            extinctionPct = extinctionPct,
            criticalAngleDeg = currentRender.opticalPhysics.criticalAngleDeg,
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilledTonalButton(
            enabled = pins.size < 9,
            onClick = { pins = pins + intArrayOf(activeHue.id, tone, saturation) },
        ) { Text("Pin color (${pins.size / 3}/3)") }
        if (pins.isNotEmpty()) {
            OutlinedButton(onClick = { pins = pins.copyOf(pins.size - 3) }) { Text("Remove last pin") }
        }
        OutlinedButton(onClick = { showOpticsDrawer = !showOpticsDrawer }) {
            Text(if (showOpticsDrawer) "Hide Cut Optics" else "Cut Optics Simulator")
        }
        CopyValue(copySummaryText, "Copy Summary")
        CopyValue(copyFullTelemetryText, "Copy Full Telemetry")
    }

    // Neutral Viewing Surround Selector (Munsell N6 default)
    Text("Neutral viewing surround (ASTM D1535)", style = MaterialTheme.typography.titleSmall)
    MunsellSurroundSelector(selected = activeSurround, onSelect = { surroundCode = it.code })

    // Cut Shape Preset Selector (7 watertight cuts)
    Text("Procedural cut shape (7 cuts · 0 KB raster)", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CutShapePreset.entries.forEach { preset ->
            FilterChip(
                selected = activeCut == preset,
                onClick = { cutCode = preset.code },
                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
            )
        }
    }

    // Expandable Cut Optics Simulator (Windowing / Extinction / RI)
    if (showOpticsDrawer) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cut Optics Simulator (Educational 2.5D Model)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Windowing: $windowingPct% (washes table chroma toward neutral background)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = windowingPct.toFloat(),
                    onValueChange = { next ->
                        windowingPct = next.toInt().coerceIn(0, 80)
                        if (windowingPct + extinctionPct > 100) extinctionPct = (100 - windowingPct).coerceIn(0, 80)
                    },
                    valueRange = 0f..80f,
                )
                Text("Extinction: $extinctionPct% (darkens deep pavilion facets)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = extinctionPct.toFloat(),
                    onValueChange = { next ->
                        extinctionPct = next.toInt().coerceIn(0, 80)
                        if (windowingPct + extinctionPct > 100) windowingPct = (100 - extinctionPct).coerceIn(0, 80)
                    },
                    valueRange = 0f..80f,
                )
                Text("Refractive index preset (Fresnel sheen & critical angle θc)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Quartz 1.544" to 1.544, "Beryl 1.58" to 1.58, "Tourmaline 1.63" to 1.63, "Corundum 1.77" to 1.77, "Diamond 2.417" to 2.417).forEach { (lbl, ri) ->
                        FilterChip(
                            selected = abs(riPreset - ri) < 0.002,
                            onClick = { riPreset = ri },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        }
    }

    // 31-Hue Selector
    ToolChoice(
        label = "Hue sector (31 GIA-aligned hues)",
        options = hues31.map { it.id },
        selected = activeHue.id,
        display = { id ->
            val h = hues31.first { it.id == id }
            "${h.id}. ${h.abbr} — ${h.name}"
        },
        change = { hueId = it },
    )

    // Tone 0–10 Progression
    Text("Tone progression (0 Colorless → 10 Black) · Currently: $tone (${GemNomenclatureValidator.TONE_LABELS[tone]})", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (0..10).forEach { t ->
            val swColor = remember(activeHue.id, t, saturation) {
                GemColorEngine.xyzD65ToDisplayRgb(
                    GemColorEngine.okLchToXyzD65(ColorVisualizerEngine.educationalHtsToOkLch(activeHue.id, t, saturation))
                ).toComposeColor()
            }
            FilterChip(
                selected = tone == t,
                onClick = { tone = t },
                label = { Text("$t", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Box(Modifier.size(16.dp).background(swColor, MaterialTheme.shapes.small))
                },
            )
        }
    }

    // Saturation 1–6 Progression (Dynamic Warm/Cool descriptors)
    Text(
        "Saturation progression (1–6 · ${if (activeHue.isWarm) "Warm: Brownish → Vivid" else "Cool: Grayish → Vivid"})",
        style = MaterialTheme.typography.titleSmall,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..6).forEach { s ->
            val swColor = remember(activeHue.id, tone, s) {
                GemColorEngine.xyzD65ToDisplayRgb(
                    GemColorEngine.okLchToXyzD65(ColorVisualizerEngine.educationalHtsToOkLch(activeHue.id, tone, s))
                ).toComposeColor()
            }
            FilterChip(
                selected = saturation == s,
                onClick = { saturation = s },
                label = { Text("$s · ${GemNomenclatureValidator.saturationDescriptor(s, activeHue.isWarm)}", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Box(Modifier.size(16.dp).background(swColor, MaterialTheme.shapes.small))
                },
            )
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DictionaryLink("Hue")
        DictionaryLink("Tone")
        DictionaryLink("Saturation")
    }
    HorizontalDivider()
    Text("Gemstone scientific color context (optional)", style = MaterialTheme.typography.titleMedium)
    Text("General 31-Hue, Tone and Saturation controls above operate independently. Select a gemstone below to inspect sourced hues, absorption, fluorescence and pleochroism.",
        style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("Search gemstone contexts, hues, or optical features") })
    ResponsiveChipFlow(horizontalSpacing = 8.dp) {
        FilterChip(!commonOnly, { commonOnly = false }, { NoWrapLabel("All (${allContexts.size})") })
        FilterChip(commonOnly, { commonOnly = true },
            { NoWrapLabel("Common gemstones (${allContexts.count { isCommonGemstoneContext(it.name) }})") })
    }
    Text(when {
        contexts == null -> "Loading local gemstone color contexts…"
        else -> "${matches.size} of ${allContexts.size} local gemstone contexts"
    }, style = MaterialTheme.typography.bodySmall)
    val active = allContexts.firstOrNull { it.id == selectedId }
    val visibleOptions = (listOf("") + listOfNotNull(active?.id) + matches.take(40).map { it.id }).distinct()
    ToolChoice("Gemstone context", visibleOptions, selectedId.takeIf { it in visibleOptions }.orEmpty(), { id ->
        if (id.isEmpty()) "None (general color reference)"
        else allContexts.firstOrNull { it.id == id }?.let { "${it.name} · ${it.subtitle}" } ?: id
    }) { selectedId = it }
    if (query.isNotBlank() && matches.isEmpty()) Text("No matching local gemstone color reference.")
    if (active != null) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(active.name, style = MaterialTheme.typography.titleMedium)
                Text(active.subtitle, style = MaterialTheme.typography.labelMedium)
                if (active.hues.isNotEmpty()) {
                    Text("Characteristic hues · ${active.hues.joinToString(", ")}")
                }
                if (active.coloringAgents.isNotEmpty()) {
                    Text("Coloring agent · ${active.coloringAgents.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                }
                if (active.absorption.isNotEmpty()) {
                    Text("Absorption observations", style = MaterialTheme.typography.labelLarge)
                    active.absorption.take(4).forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (active.phenomenaAndOptics.isNotEmpty()) {
                    Text("Optical & fluorescence observations", style = MaterialTheme.typography.labelLarge)
                    active.phenomenaAndOptics.take(6).forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
                active.notes.forEach { note ->
                    Text(note, style = MaterialTheme.typography.bodySmall)
                }
                if (active.sources.isNotEmpty()) {
                    SourceAttributionLine(active.sources.map(::parseSourceReference))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    active.atlasId?.let { id ->
                        TextButton(onClick = { onAtlas(id) }) { Text("Open Gem Property Atlas") }
                    }
                    active.foundationId?.let { id ->
                        TextButton(onClick = { onReference(id) }) { Text("Open scientific reference") }
                    }
                    active.profileId?.let { id ->
                        TextButton(onClick = { onProfile(id) }) { Text("Open mineral profile") }
                    }
                }
            }
        }
    }
    Text(
        "Educational perceptual simulation only (CIE 15:2018 / W3C OKLab / ASTM D1535 N6 surround). Disable Night Light / Eye Comfort Shield for visual review. Screen colors are NOT official GIA master stones and do not provide calibrated laboratory grading.",
        style = MaterialTheme.typography.bodySmall,
    )
}
