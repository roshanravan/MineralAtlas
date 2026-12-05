package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileNotFoundException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin

internal fun criticalAngle(incident: Double, transmitted: Double): Double? =
    if (incident in 1.0..5.0 && transmitted in 1.0..<incident) asin(transmitted / incident) * 180.0 / PI else null

internal fun reverseDepth(cut: EstimatorCut, length: Double, width: Double, sg: Double, carats: Double,
    correction: Double = 0.0): Double? {
    if (!positive(carats) || cut.method.correctionRange == null) return null
    val unit = estimateWeight(cut, WeightSpec(length, width, 1.0, sg, correction)) as? WeightResult.Valid ?: return null
    val depth = carats / unit.estimate.carats
    return depth.takeIf { estimateWeight(cut, WeightSpec(length, width, it, sg, correction)) is WeightResult.Valid }
}

internal data class ParcelLine(val count: Int, val carats: Double)
internal fun parcelWeight(lines: List<ParcelLine>): Double? =
    if (lines.isEmpty() || lines.any { it.count !in 1..1_000_000 || !positive(it.carats) }) null
    else lines.sumOf { it.count * it.carats }.takeIf(::positive)

internal data class RingRow(val diameter: Double, val circumference: Double, val codes: List<String>, val sourceRow: Int)
internal data class CalibratedWeight(val table: String, val material: String, val shape: String, val length: Double,
    val width: Double, val carats: Double, val printedPage: String, val pdfPage: String)
private data class ProfessionalData(val rings: List<RingRow>, val calibrated: List<CalibratedWeight>)

@Composable
private fun rememberProfessionalData(): ProfessionalData? {
    val context = LocalContext.current
    val data by produceState<ProfessionalData?>(null, context) {
        value = withContext(Dispatchers.IO) {
            try {
                val root = context.assets.open("professional_laboratory.json").bufferedReader().use { JSONObject(it.readText()) }
                fun <T> JSONArray.rows(transform: (JSONArray) -> T) = List(length()) { transform(getJSONArray(it)) }
                ProfessionalData(root.getJSONArray("rings").rows { row ->
                    RingRow(row.getDouble(0), row.getDouble(1), (2..5).map(row::getString), row.getInt(6))
                }, root.getJSONArray("calibrated").rows { row ->
                    CalibratedWeight(row.getString(0), row.getString(1), row.getString(2), row.getDouble(3),
                        row.getDouble(4), row.getDouble(5), row.getString(6), row.getString(7))
                })
            } catch (_: FileNotFoundException) { null }
        }
    }
    return data
}

@Composable
private fun LabField(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Composable
internal fun CriticalAngleTool(transfer: (Double) -> Unit, atlas: (Double) -> Unit) = ToolPage {
    var incident by rememberSaveable { mutableStateOf("") }
    var transmitted by rememberSaveable { mutableStateOf("1.000") }
    val higher = scientificNumber(incident)
    val lower = scientificNumber(transmitted)
    val result = if (higher != null && lower != null) criticalAngle(higher, lower) else null
    LabField("Incident medium RI", incident) { incident = it }
    LabField("Transmitted medium RI", transmitted) { transmitted = it }
    Text("θc = arcsin(n₂ / n₁) · measured from the normal", style = MaterialTheme.typography.titleSmall)
    if (result != null) {
        Text("${decimal(result)}°", style = MaterialTheme.typography.headlineSmall)
        CopyValue("${decimal(result)}°")
        TextButton(onClick = { transfer(higher!!) }) { Text("Send incident RI to Identify") }
        TextButton(onClick = { atlas(higher!!) }) { Text("Filter Atlas by incident RI") }
    } else if (incident.isNotBlank()) Text("Enter a higher incident index and a lower transmitted index between 1 and 5.")
    DictionaryLink("Critical angle")
    DictionaryLink("Total internal reflection")
}

@Composable
internal fun ReverseWeightTool(repository: ScienceRepository, open: (Long) -> Unit) {
    var cut by rememberSaveable { mutableStateOf(EstimatorCut.Oval) }
    var length by rememberSaveable { mutableStateOf("") }
    var width by rememberSaveable { mutableStateOf("") }
    var gravity by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    var correction by rememberSaveable { mutableStateOf("0") }
    val context = LocalContext.current
    val storage = remember(context) { LocalWeightHistory(context) }
    val l = parseWeightNumber(length)
    val w = if (cut.diameterBased) l else parseWeightNumber(width)
    val sg = parseWeightNumber(gravity)
    val ct = parseWeightNumber(target)
    val adjust = parseWeightNumber(correction)
    val known = l != null && w != null && sg != null && ct != null && adjust != null
    val depth = if (known) reverseDepth(cut, l!!, w!!, sg!!, ct!!, adjust!!) else null
    ToolPage {
        ToolChoice("Outline and method", EstimatorCut.entries.filter { it.method.correctionRange != null && it.method != WeightMethod.AppraisalDiamond }, cut, { it.label }) { cut = it }
        CutDrawing(cut, Modifier.fillMaxWidth().height(130.dp))
        LabField(if (cut.diameterBased) "Diameter (mm)" else "Length (mm)", length) { length = it }
        if (!cut.diameterBased) LabField("Width (mm)", width) { width = it }
        LabField("Specific gravity", gravity) { gravity = it }
        LabField("Target weight (ct)", target) { target = it }
        LabField("Profile adjustment (%)", correction) { correction = it }
        Text("Depth = carats ÷ (length × width × SG × coefficient × adjustment factor)")
        weightMethodSources[cut.method]?.let { source -> Text("${source.title} · ${source.date}. ${source.limitations}") }
        if (depth != null) {
            Text("${decimal(depth)} mm total depth", style = MaterialTheme.typography.headlineSmall)
            CopyValue("${decimal(depth)} mm")
            TextButton(onClick = {
                val time = System.currentTimeMillis()
                val fields = mapOf(WeightField.Cut to cut.name, WeightField.Length to length,
                    WeightField.Width to w.toString(), WeightField.Depth to depth.toString(), WeightField.Sg to gravity,
                    WeightField.Advanced to "true", WeightField.Correction to correction, WeightField.Notes to "Reverse weight calculation")
                storage.write(listOf(SavedWeight(time, time, fields, ct!!)) + storage.read())
            }) { Text("Save to weight history") }
        } else if (known) Text("The target or dimensions are outside this model’s supported range.")
        DictionaryLink("Specific gravity")
        if (cut.style == CutStyle.Cabochon) DictionaryLink("Cabochon")
        if (sg != null) gravityMatches(sg, .05).take(2).forEach { MineralReferenceLink(repository, it.mineral, open) }
    }
}

@Composable
internal fun ParcelTool() {
    val context = LocalContext.current
    val storage = remember(context) { LocalWeightHistory(context) }
    var groups by rememberSaveable { mutableStateOf(listOf("", "")) }
    var saved by remember { mutableStateOf(false) }
    val rows = groups.chunked(2).map { (count, mass) ->
        count.trim().toIntOrNull()?.let { total -> parseWeightNumber(mass)?.let { ParcelLine(total, it) } }
    }
    val total = if (rows.all { it != null }) parcelWeight(rows.filterNotNull()) else null
    ToolPage {
        Text("Enter the count and measured or estimated per-stone weight for each group.")
        groups.chunked(2).forEachIndexed { index, values ->
            Text("Group ${index + 1}", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                values.forEachIndexed { column, value ->
                    OutlinedTextField(value, { entry ->
                        groups = groups.toMutableList().apply { set(index * 2 + column, entry) }; saved = false
                    }, modifier = Modifier.weight(1f), singleLine = true,
                        label = { Text(if (column == 0) "Stone count" else "Per stone (ct)") },
                        keyboardOptions = KeyboardOptions(keyboardType = if (column == 0) KeyboardType.Number else KeyboardType.Decimal))
                }
            }
        }
        Row {
            TextButton(onClick = { groups = groups + listOf("", ""); saved = false }, enabled = groups.size < 40) { Text("Add group") }
            TextButton(onClick = { groups = groups.dropLast(2); saved = false }, enabled = groups.size > 2) { Text("Remove last group") }
        }
        if (total != null) {
            Text("${decimal(total)} ct · ${decimal(total * .2)} g", style = MaterialTheme.typography.headlineSmall)
            Text("${rows.filterNotNull().sumOf { it.count }} stones")
            CopyValue("${decimal(total)} ct")
            TextButton(enabled = !saved, onClick = {
                val time = System.currentTimeMillis()
                val notes = rows.filterNotNull().joinToString(" · ") { "${it.count} × ${it.carats} ct" }
                storage.write(listOf(SavedWeight(time, time, mapOf(WeightField.Notes to "Parcel · $notes",
                    WeightField.CalculationKind to "parcel"), total)) + storage.read())
                saved = true
            }) { Text(if (saved) "Parcel saved" else "Save to weight history") }
        } else if (groups.any(String::isNotBlank)) Text("Enter a positive whole count and positive carats for every group.")
        DictionaryLink("Carat")
    }
}

@Composable
internal fun RingSizeTool() {
    val data = rememberProfessionalData()
    var system by rememberSaveable { mutableIntStateOf(0) }
    var value by rememberSaveable { mutableStateOf("") }
    val labels = listOf("US / Canada", "UK / Australia", "Switzerland", "Asia (source column)", "Diameter (mm)", "Circumference (mm)")
    val rows = data?.rings.orEmpty()
    val matching = if (system < 4) {
        rows.filter { it.codes[system].isNotBlank() && it.codes[system].equals(value.trim(), true) }
    } else {
        val measurement = parseWeightNumber(value)
        if (measurement == null || rows.isEmpty()) emptyList()
        else {
            fun size(row: RingRow) = if (system == 4) row.diameter else row.circumference
            if (measurement !in rows.minOf(::size)..rows.maxOf(::size)) emptyList()
            else {
                val best = rows.minOf { abs(size(it)-measurement) }
                rows.filter { abs(abs(size(it)-measurement) - best) < 1e-7 }
            }
        }
    }
    ToolPage {
        ToolChoice("Input scale", labels.indices.toList(), system, { labels[it] }) { system = it; value = "" }
        OutlinedTextField(value, { value = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text(labels[system]) }, keyboardOptions = KeyboardOptions(keyboardType = if (system == 1) KeyboardType.Text else KeyboardType.Decimal))
        if (data == null) {
            Text("The supplied regional correspondence chart is available in the private build.")
            parseWeightNumber(value)?.takeIf { it in 1.0..100.0 }?.let { measurement ->
                if (system == 4) Text("${decimal(measurement * PI, 2)} mm inside circumference")
                if (system == 5) Text("${decimal(measurement / PI, 2)} mm inside diameter")
            }
        }
        else if (matching.isEmpty() && value.isNotBlank()) Text("No size in the supplied chart matches the entry.")
        matching.forEach { row ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("${row.diameter} mm inside diameter · ${row.circumference} mm circumference")
                    row.codes.forEachIndexed { i, code -> Text("${labels[i]} · ${code.ifBlank { "No value supplied" }}") }
                    Text("International Ring Size Chart · worksheet row ${row.sourceRow}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text("Physical measurements return the nearest chart row. Regional labels and fit can vary by maker and band width.")
    }
}

@Composable
internal fun CalibratedWeightTool() {
    val data = rememberProfessionalData()
    var query by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable(query) { mutableIntStateOf(0) }
    val rows = remember(data, query) {
        data?.calibrated.orEmpty().filter { row ->
            query.trim().split(Regex("\\s+")).all { "${row.material} ${row.table} ${row.shape} ${row.length} ${row.width}".contains(it,true) }
        }
    }
    ToolPage {
        OutlinedTextField(query, { query = it }, label = { Text("Find material, outline or size") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Text("Reported appraisal references · values apply to the stated table conditions.")
        if (data == null) Text("The supplied appraisal tables are available in the private build.")
        else Text("${rows.size} reference rows")
        rows.drop(page * 20).take(20).forEach { row ->
            Column {
                Text("${row.material} · ${row.shape}", style = MaterialTheme.typography.titleSmall)
                Text("${row.length} × ${row.width} mm · ${row.carats} ct")
                Text("${row.table} · Gems & Jewelry Appraising (1988), p. ${row.printedPage} · PDF p. ${row.pdfPage}",
                    style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(Modifier.padding(top = 4.dp))
            }
        }
        Row {
            TextButton(enabled = page > 0, onClick = { page-- }) { Text("Previous") }
            TextButton(enabled = (page + 1) * 20 < rows.size, onClick = { page++ }) { Text("Next") }
        }
        Text("Estimates are source-specific. The caliber-cut heart table assumes 60% depth and no bulge. Physical weighing is preferred when possible.")
    }
}
