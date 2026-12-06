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

internal enum class WeightMode(val label: String) {
    Forward("Weight from dimensions"), Reverse("Dimensions from weight"), Calibrated("Calibrated size lookup")
}

@Composable
internal fun WeightWorkflow(repository: ScienceRepository, open: (Long) -> Unit, initial: WeightMode,
    cabochonOnly: Boolean, onCutReference: (EstimatorCut) -> Unit) {
    var mode by rememberSaveable(initial) { mutableStateOf(initial) }
    val header: @Composable ColumnScope.() -> Unit = {
        ToolChoice("Weight workflow", WeightMode.entries, mode, { it.label }) { mode = it }
        Text(when (mode) {
            WeightMode.Forward -> "Forward mode · estimate carat weight from measured dimensions and SG."
            WeightMode.Reverse -> "Reverse mode · estimate overall dimensions (L×W×D) or a missing axis from target carat weight."
            WeightMode.Calibrated -> "Calibrated reference · browse published size-to-weight appraisal tables."
        }, style = MaterialTheme.typography.bodySmall)
    }
    when (mode) {
        WeightMode.Forward -> ProfessionalWeightTool(repository, open, cabochonOnly, onCutReference, header)
        WeightMode.Reverse -> ReverseWeightTool(repository, open, cabochonOnly, header)
        WeightMode.Calibrated -> CalibratedWeightTool(header)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReverseWeightTool(
    repository: ScienceRepository,
    open: (Long) -> Unit,
    initialCabochonOnly: Boolean,
    header: @Composable ColumnScope.() -> Unit
) {
    var cabochonOnly by rememberSaveable(initialCabochonOnly) { mutableStateOf(initialCabochonOnly) }
    var requestedCut by rememberSaveable(initialCabochonOnly) {
        mutableStateOf(if (initialCabochonOnly) EstimatorCut.OvalCab else EstimatorCut.Oval)
    }
    var materialName by rememberSaveable { mutableStateOf("") }
    var customMaterial by rememberSaveable { mutableStateOf("") }
    var materialQuery by rememberSaveable { mutableStateOf("") }
    var pinnedComparisons by rememberSaveable { mutableStateOf(listOf<String>()) }
    val context = LocalContext.current
    val baseMaterials = remember(context) { context.resources.openRawResource(R.raw.estimator_gems_v1)
        .bufferedReader().use { readEstimatorGems(it.lineSequence()) } }
    val materials by produceState(baseMaterials, repository, baseMaterials) {
        value = withContext(Dispatchers.IO) { enrichEstimatorGemsFromAtlas(baseMaterials, repository.gemPropertyAtlas) }
    }
    val material = materials.firstOrNull { it.name == materialName }
    val diamond = material?.species.equals("Diamond", ignoreCase = true)
    val cut = when {
        diamond && requestedCut == EstimatorCut.Round -> EstimatorCut.DiamondRound
        diamond -> EstimatorCut.DiamondOval
        else -> requestedCut
    }
    val defaults = remember(cut) { defaultReverseProportions(cut) }
    var length by rememberSaveable { mutableStateOf("") }
    var width by rememberSaveable { mutableStateOf("") }
    var gravity by rememberSaveable { mutableStateOf("") }
    var sgEdited by rememberSaveable { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf("1.00") }
    var correction by rememberSaveable { mutableStateOf("0") }
    val storage = remember(context) { LocalWeightHistory(context) }
    var savedNotice by remember { mutableStateOf(false) }
    var unknown by rememberSaveable(cut.name) { mutableStateOf(WeightUnknown.Overall) }
    var totalDepth by rememberSaveable { mutableStateOf("") }
    var ratio by rememberSaveable(cut.name) { mutableStateOf(decimal(defaults.ratio, 2)) }
    var depthPercent by rememberSaveable(cut.name) { mutableStateOf(decimal(defaults.depthPercent, 1)) }
    val overall = unknown == WeightUnknown.Overall
    val l = parseWeightNumber(length)
    val w = if (cut.diameterBased) l else parseWeightNumber(width)
    val d = parseWeightNumber(totalDepth)
    val sg = if (diamond) 1.0 else parseWeightNumber(gravity)
    val ct = parseWeightNumber(target)
    val adjust = if (cut.method.correctionRange == null) 0.0 else parseWeightNumber(correction)
    val ratioVal = if (cut.diameterBased) 1.0 else parseWeightNumber(ratio)
    val depthPctVal = if (cut.method == WeightMethod.Sphere) 100.0 else parseWeightNumber(depthPercent)

    val result: ReverseWeightResult? = when {
        ct == null -> if (target.isNotBlank()) ReverseWeightResult.Invalid("Enter a positive target carat weight.") else null
        sg == null -> if (!diamond && gravity.isNotBlank()) ReverseWeightResult.Invalid("Enter a valid specific gravity.") else null
        adjust == null -> ReverseWeightResult.Invalid("Enter a valid numeric profile adjustment (%).")
        overall && !cut.diameterBased && ratioVal == null ->
            ReverseWeightResult.Invalid("Enter a length-to-width ratio of at least 1.0.")
        overall && cut.method != WeightMethod.Sphere && depthPctVal == null ->
            ReverseWeightResult.Invalid("Enter a positive depth percentage.")
        !overall && unknown != WeightUnknown.Length && l == null -> null
        !overall && !cut.diameterBased && unknown != WeightUnknown.Width && w == null -> null
        !overall && unknown != WeightUnknown.Depth && d == null -> null
        else -> solveWeightDimensionsDetailed(
            cut = cut,
            unknown = unknown,
            target = ct,
            known = WeightSpec(l ?: Double.NaN, w ?: Double.NaN, d ?: Double.NaN, sg, adjust),
            ratio = ratioVal ?: 1.0,
            depthFraction = (depthPctVal ?: 100.0) / 100.0
        )
    }
    val valid = result as? ReverseWeightResult.Valid

    fun switchUnknown(next: WeightUnknown) {
        if (next != WeightUnknown.Overall && valid != null) {
            if (length.isBlank() || unknown == WeightUnknown.Overall) length = decimal(valid.spec.length, 2)
            if (!cut.diameterBased && (width.isBlank() || unknown == WeightUnknown.Overall)) width = decimal(valid.spec.width, 2)
            if (totalDepth.isBlank() || unknown == WeightUnknown.Overall) totalDepth = decimal(valid.spec.depth, 2)
        }
        unknown = next
        savedNotice = false
    }

    fun resetProportions() {
        ratio = decimal(defaults.ratio, 2)
        depthPercent = decimal(defaults.depthPercent, 1)
        correction = "0"
        savedNotice = false
    }

    val activeDiagramField = when (unknown) {
        WeightUnknown.Length -> WeightField.Length
        WeightUnknown.Width -> WeightField.Width
        WeightUnknown.Depth -> WeightField.Depth
        WeightUnknown.Overall -> null
    }

    ToolPage {
        header()
        OutlinedTextField(materialQuery, { materialQuery = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Search gemstones, species or aliases") })
        val matchingMaterials = remember(materials, materialQuery) {
            val q = materialQuery.trim()
            materials.filter { it.matches(q) }.let { if (q.isEmpty()) it.take(30) else it.take(50) }.map { it.name }
        }
        val materialNames = (listOf("") + listOfNotNull(material?.name) + matchingMaterials).distinct()
        ToolChoice("Gemstone", materialNames, materialName, { it.ifBlank { "Custom / Manual SG" } }) { name ->
            materialName = name
            sgEdited = false
            savedNotice = false
            val picked = materials.firstOrNull { it.name == name }
            gravity = picked?.sg?.let { decimal((it.low + it.high) / 2) }.orEmpty()
            if (picked?.species.equals("Diamond", ignoreCase = true) &&
                requestedCut !in setOf(EstimatorCut.Round, EstimatorCut.Oval)) {
                requestedCut = EstimatorCut.Oval
            }
        }
        if (materialName.isBlank()) {
            OutlinedTextField(customMaterial, { customMaterial = it; savedNotice = false },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Custom material name (optional)") })
        }
        material?.let { picked ->
            val rep = picked.sg?.let { decimal((it.low + it.high) / 2) }
            Text(picked.source?.let {
                "Documented SG range: ${picked.sg?.display()} · Representative value: $rep (${formatCleanSourceLabel(it.title)})"
            } ?: "Verified SG unavailable for ${picked.name}. Enter a measured SG.",
                style = MaterialTheme.typography.bodySmall)
        }
        if (initialCabochonOnly) {
            FilterChip(cabochonOnly, {
                cabochonOnly = !cabochonOnly
                if (cabochonOnly && requestedCut.style != CutStyle.Cabochon) requestedCut = EstimatorCut.OvalCab
            }, { Text(if (cabochonOnly) "Cabochon cuts only" else "All calculable shapes") })
        }
        val permittedCuts = when {
            diamond && !cabochonOnly -> listOf(EstimatorCut.Round, EstimatorCut.Oval)
            cabochonOnly -> EstimatorCut.entries.filter {
                it.style == CutStyle.Cabochon && it.method != WeightMethod.Unverified
            }
            else -> EstimatorCut.entries.filter {
                it.method !in setOf(WeightMethod.Unverified, WeightMethod.AppraisalDiamond)
            }
        }
        if (requestedCut !in permittedCuts && permittedCuts.isNotEmpty()) {
            requestedCut = permittedCuts.first()
        }
        ToolChoice("Shape and cutting style", permittedCuts, requestedCut, {
            when {
                diamond && it == EstimatorCut.Round -> EstimatorCut.DiamondRound.label
                diamond -> EstimatorCut.DiamondOval.label
                else -> it.label
            }
        }) { pickedCut ->
            requestedCut = pickedCut
            val nextCut = when {
                diamond && pickedCut == EstimatorCut.Round -> EstimatorCut.DiamondRound
                diamond -> EstimatorCut.DiamondOval
                else -> pickedCut
            }
            val nextDefaults = defaultReverseProportions(nextCut)
            ratio = decimal(nextDefaults.ratio, 2)
            depthPercent = decimal(nextDefaults.depthPercent, 1)
            if (nextCut.method == WeightMethod.Sphere) unknown = WeightUnknown.Overall
            else if (nextCut.diameterBased && unknown == WeightUnknown.Width) unknown = WeightUnknown.Overall
            savedNotice = false
        }
        Text(cut.method.label, style = MaterialTheme.typography.labelLarge)
        if (cut.faceted) CutReferenceLink(cut.name)
        WeightProfileDiagram(cut, emptyMap(), activeDiagramField)

        LabField("Target carat weight (ct)", target) { target = it; savedNotice = false }
        if (diamond) {
            Text("The GIA diamond appraisal coefficient already incorporates diamond specific gravity (no duplicate SG multiplication).",
                style = MaterialTheme.typography.bodySmall)
        } else {
            LabField(if (sgEdited) "Specific gravity (edited)" else "Specific gravity", gravity) {
                gravity = it
                sgEdited = true
                savedNotice = false
            }
        }

        val unknowns = when {
            cut.method == WeightMethod.Sphere -> listOf(WeightUnknown.Overall)
            cut.diameterBased -> listOf(WeightUnknown.Overall, WeightUnknown.Depth, WeightUnknown.Length)
            else -> WeightUnknown.entries
        }
        Text("Target & dimension locks", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            unknowns.forEach { modeOption ->
                val label = when {
                    modeOption == WeightUnknown.Overall -> "Lock weight · estimate L×W×D"
                    cut.diameterBased && modeOption == WeightUnknown.Length -> "Lock depth · solve diameter"
                    cut.diameterBased && modeOption == WeightUnknown.Depth -> "Lock diameter · solve depth"
                    modeOption == WeightUnknown.Length -> "Lock W & D · solve length"
                    modeOption == WeightUnknown.Width -> "Lock L & D · solve width"
                    else -> "Lock L & W · solve depth"
                }
                FilterChip(unknown == modeOption, { switchUnknown(modeOption) }, { Text(label) })
            }
        }

        if (overall) {
            Text("Target weight locked · adjusting proportions updates estimated overall dimensions.",
                style = MaterialTheme.typography.bodySmall)
            if (!cut.diameterBased) {
                LabField("Length-to-width ratio (≥ 1.0)", ratio) { ratio = it; savedNotice = false }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val next = ((parseWeightNumber(ratio) ?: defaults.ratio) - 0.05).coerceAtLeast(1.0)
                        ratio = decimal(next, 2); savedNotice = false
                    }) { Text("Ratio −0.05") }
                    TextButton(onClick = {
                        val next = ((parseWeightNumber(ratio) ?: defaults.ratio) + 0.05).coerceAtMost(5.0)
                        ratio = decimal(next, 2); savedNotice = false
                    }) { Text("Ratio +0.05") }
                }
            }
            if (cut.method != WeightMethod.Sphere) {
                LabField(
                    if (cut.diameterBased) "Depth percentage (% of diameter)" else "Depth percentage (% of width)",
                    depthPercent
                ) { depthPercent = it; savedNotice = false }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val next = ((parseWeightNumber(depthPercent) ?: defaults.depthPercent) - 2.0).coerceAtLeast(10.0)
                        depthPercent = decimal(next, 1); savedNotice = false
                    }) { Text("Depth −2%") }
                    TextButton(onClick = {
                        val next = ((parseWeightNumber(depthPercent) ?: defaults.depthPercent) + 2.0).coerceAtMost(150.0)
                        depthPercent = decimal(next, 1); savedNotice = false
                    }) { Text("Depth +2%") }
                }
            }
            TextButton(onClick = ::resetProportions) { Text("Reset proportions") }
        } else {
            if (unknown != WeightUnknown.Length) {
                LabField(if (cut.diameterBased) "Locked diameter (mm)" else "Locked length (mm)", length) {
                    length = it; savedNotice = false
                }
            }
            if (!cut.diameterBased && unknown != WeightUnknown.Width) {
                LabField("Locked width (mm)", width) { width = it; savedNotice = false }
            }
            if (unknown != WeightUnknown.Depth) {
                LabField("Locked total depth (mm)", totalDepth) { totalDepth = it; savedNotice = false }
            }
        }

        cut.method.correctionRange?.let { range ->
            LabField("Profile correction (${range.start.toInt()}% to +${range.endInclusive.toInt()}%)", correction) {
                correction = it; savedNotice = false
            }
            if (range.start < 0.0) {
                TextButton(onClick = {
                    val raw = correction.trim()
                    correction = if (raw.startsWith("-")) raw.removePrefix("-")
                        else "-${raw.removePrefix("+").ifBlank { "0" }}"
                    savedNotice = false
                }) { Text("Change correction sign") }
            }
        }

        val refDetails = buildList {
            weightMethodSources[cut.method]?.toReferenceDetail()?.let(::add)
            material?.source?.toReferenceDetail()?.let(::add)
        }
        SourceReferencesSection(refDetails)

        when (result) {
            is ReverseWeightResult.Valid -> {
                val solved = result.spec
                val summaryLine = when {
                    unknown == WeightUnknown.Depth -> "Estimated total depth · ${decimal(solved.depth, 2)} mm"
                    unknown == WeightUnknown.Length && cut.diameterBased -> "Estimated diameter · ${decimal(solved.length, 2)} mm"
                    unknown == WeightUnknown.Length -> "Estimated length · ${decimal(solved.length, 2)} mm"
                    unknown == WeightUnknown.Width -> "Estimated width · ${decimal(solved.width, 2)} mm"
                    cut.method == WeightMethod.Sphere -> "Estimated diameter · ${decimal(solved.length, 2)} mm"
                    cut.diameterBased -> "Estimated dimensions · ${decimal(solved.length, 2)} mm dia × ${decimal(solved.depth, 2)} mm depth"
                    else -> "Estimated dimensions · ${decimal(solved.length, 2)} × ${decimal(solved.width, 2)} × ${decimal(solved.depth, 2)} mm"
                }
                SelectionContainerText(summaryLine)
                Text(
                    buildString {
                        append("Proportions · L:W ${decimal(result.ratio, 2)} · Depth ${decimal(result.depthPercent, 1)}%")
                        append(" · Forward check ${decimal(result.verifiedCarats, 3)} ct (${decimal(result.verifiedCarats * 0.2, 3)} g)")
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyValue(summaryLine)
                    TextButton(enabled = pinnedComparisons.size < 4, onClick = {
                        val label = materialName.ifBlank { customMaterial.trim().ifBlank { "Manual SG $gravity" } }
                        val dims = if (cut.diameterBased) "${decimal(solved.length, 2)} mm dia × ${decimal(solved.depth, 2)} mm"
                            else "${decimal(solved.length, 2)} × ${decimal(solved.width, 2)} × ${decimal(solved.depth, 2)} mm"
                        val entry = "$label · ${cut.label} · ${decimal(ct!!, 2)} ct → $dims"
                        if (entry !in pinnedComparisons) pinnedComparisons = pinnedComparisons + entry
                    }) { Text("Pin to compare") }
                    TextButton(enabled = !savedNotice, onClick = {
                        val time = System.currentTimeMillis()
                        val displayMaterial = materialName.ifBlank { customMaterial.trim() }
                        val notes = buildString {
                            append("Reverse estimate")
                            if (materialName.isBlank() && customMaterial.isNotBlank()) append(" · ${customMaterial.trim()}")
                            append(" · L:W ${decimal(result.ratio, 2)}, depth ${decimal(result.depthPercent, 1)}%")
                        }
                        val fields = mapOf(
                            WeightField.Cut to cut.name,
                            WeightField.Gem to materialName,
                            WeightField.SgOverride to (sgEdited || materialName.isBlank()).toString(),
                            WeightField.Length to java.math.BigDecimal.valueOf(solved.length).toPlainString(),
                            WeightField.Width to java.math.BigDecimal.valueOf(solved.width).toPlainString(),
                            WeightField.Depth to java.math.BigDecimal.valueOf(solved.depth).toPlainString(),
                            WeightField.Sg to (if (diamond) "3.52" else gravity),
                            WeightField.Advanced to "true",
                            WeightField.Correction to solved.correction.toString(),
                            WeightField.Notes to if (displayMaterial.isNotBlank() && materialName.isNotBlank()) "$notes · $displayMaterial" else notes
                        )
                        storage.write(listOf(SavedWeight(time, time, fields, ct!!)) + storage.read())
                        savedNotice = true
                    }) { Text(if (savedNotice) "Saved to weight history" else "Save to weight history") }
                }
            }
            is ReverseWeightResult.Invalid -> Text(result.reason, color = MaterialTheme.colorScheme.error)
            null -> Text("Enter target weight, specific gravity and required dimensions to estimate.",
                style = MaterialTheme.typography.bodySmall)
        }

        if (pinnedComparisons.isNotEmpty()) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Material dimension comparison", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { pinnedComparisons = emptyList() }) { Text("Clear") }
                    }
                    pinnedComparisons.forEach { row ->
                        Text("• $row", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text("Estimated dimensions are model-based approximations from assumed proportions, specific gravity and formula coefficients—not exact physical measurements.",
            style = MaterialTheme.typography.bodySmall)
        DictionaryLink("Carat")
        DictionaryLink("Specific gravity")
        if (cut.style == CutStyle.Cabochon) DictionaryLink("Cabochon")
        val referenceSg = if (diamond) material?.sg?.let { (it.low + it.high) / 2 } ?: 3.52 else sg
        if (diamond) MineralReferenceLink(repository, "Diamond", open)
        else if (referenceSg != null) gravityMatches(referenceSg, .05).take(2).forEach { MineralReferenceLink(repository, it.mineral, open) }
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
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${row.diameter} mm inside diameter · ${row.circumference} mm circumference")
                    row.codes.forEachIndexed { i, code -> Text("${labels[i]} · ${code.ifBlank { "No value supplied" }}") }
                    Text("International Ring Size Reference Chart", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val ringRefs = buildList {
            if (matching.isNotEmpty()) {
                matching.forEach { row ->
                    add(SourceReferenceDetail(
                        title = "International Ring Size Reference Chart",
                        pageOrChart = "Chart entry ${row.sourceRow}",
                        applicabilityNotes = "Inside diameter ${row.diameter} mm · circumference ${row.circumference} mm",
                    ))
                }
            } else if (data != null) {
                add(SourceReferenceDetail(
                    title = "International Ring Size Reference Chart",
                    applicabilityNotes = "43 international ring-size reference rows; regional fit varies by maker and band width.",
                ))
            }
        }
        SourceReferencesSection(ringRefs)
        Text("Physical measurements return the nearest chart row. Regional labels and fit can vary by maker and band width.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibratedWeightTool(header: @Composable ColumnScope.() -> Unit) {
    val data = rememberProfessionalData()
    var query by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable(query) { mutableIntStateOf(0) }
    val rows = remember(data, query) {
        data?.calibrated.orEmpty().filter { row ->
            query.trim().split(Regex("\\s+")).all { "${row.material} ${row.table} ${row.shape} ${row.length} ${row.width}".contains(it,true) }
        }
    }
    ToolPage {
        header()
        OutlinedTextField(query, { query = it }, label = { Text("Find material, outline or size") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Text("Reported appraisal references · values apply to the stated table conditions.")
        if (data == null) Text("The supplied appraisal tables are available in the private build.")
        else {
            Text("${rows.size} reference rows")
            val shapes = remember(rows) { rows.map { it.shape }.distinct().take(3) }
            if (shapes.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    shapes.forEach { shape ->
                        val nice = shape.replaceFirstChar { it.uppercase() }
                        CutReferenceLink(shape, label = "$nice drawings")
                    }
                }
            }
        }
        rows.drop(page * 20).take(20).forEach { row ->
            Column {
                Text("${row.material} · ${row.shape}", style = MaterialTheme.typography.titleSmall)
                Text("${row.length} × ${row.width} mm · ${row.carats} ct")
                Text("${row.table} · Gems & Jewelry Appraising (1988), p. ${row.printedPage}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(top = 4.dp))
            }
        }
        Row {
            TextButton(enabled = page > 0, onClick = { page-- }) { Text("Previous") }
            TextButton(enabled = (page + 1) * 20 < rows.size, onClick = { page++ }) { Text("Next") }
        }
        if (data != null) {
            SourceReferencesSection(listOf(
                SourceReferenceDetail(
                    title = "Gems & Jewelry Appraising",
                    authorOrInstitution = "Anna M. Miller",
                    year = "1988",
                    pageOrChart = "Calibrated size-to-weight tables",
                    applicabilityNotes = "Values apply to the stated table conditions. The caliber-cut heart table assumes 60% depth and no bulge.",
                )
            ))
        }
        Text("Estimates are source-specific. Physical weighing is preferred when possible.", style = MaterialTheme.typography.bodySmall)
    }
}
