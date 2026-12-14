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
    val optics = if (higher != null && lower != null) ScientificEnhancementsEngine.analyzeOpticalSurface(higher, lower) else null
    LabField("Incident medium RI", incident) { incident = it }
    LabField("Transmitted medium RI", transmitted) { transmitted = it }
    Text("θc = arcsin(n₂ / n₁) · measured from the normal", style = MaterialTheme.typography.titleSmall)
    if (result != null) {
        Text("Critical Angle: ${decimal(result)}°", style = MaterialTheme.typography.headlineSmall)
        if (optics != null) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Optical Surface & Lapidary Cutting Guide", style = MaterialTheme.typography.titleSmall)
                    Text("Brewster Polarizing Angle (θB): ${decimal(optics.brewsterAngleDeg, 2)}°", style = MaterialTheme.typography.bodySmall)
                    Text("Fresnel Normal Reflectance (R): ${decimal(optics.fresnelReflectancePct, 2)}%", style = MaterialTheme.typography.bodySmall)
                    Text("Luster Band: ${optics.lusterClass}", style = MaterialTheme.typography.bodySmall)
                    Text(optics.lapidaryGuidance, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        CopyValue("${decimal(result)}°")
        TextButton(onClick = { transfer(higher!!) }) { Text("Send incident RI to Identify") }
        TextButton(onClick = { atlas(higher!!) }) { Text("Filter Atlas by incident RI") }
    } else if (incident.isNotBlank()) Text("Enter a higher incident index and a lower transmitted index between 1 and 5.")
    DictionaryLink("Critical angle")
    DictionaryLink("Total internal reflection")
}

internal enum class WeightMode(val label: String) {
    Forward("Weight from dimensions"), Reverse("Dimensions from weight"), Calibrated("Calibrated Size & Weight")
}

@Composable
internal fun WeightWorkflow(
    repository: ScienceRepository,
    open: (Long) -> Unit,
    initial: WeightMode,
    cabochonOnly: Boolean,
    onCutReference: (EstimatorCut) -> Unit,
    onOpenParcel: (Double) -> Unit = {},
    initialQuery: String = "",
) {
    var mode by rememberSaveable(initial) { mutableStateOf(initial) }
    var pendingTransfer by remember { mutableStateOf<CalibratedTransfer?>(null) }
    val profData = rememberProfessionalData()
    val header: @Composable ColumnScope.() -> Unit = {
        ToolChoice("Mode", WeightMode.entries, mode, { it.label }) { mode = it }
    }
    when (mode) {
        WeightMode.Forward -> ProfessionalWeightTool(
            repository = repository,
            onOpen = open,
            cabochonOnly = cabochonOnly,
            onCutReference = onCutReference,
            header = header,
            incomingTransfer = pendingTransfer,
            onTransferHandled = { pendingTransfer = null },
            initialGemQuery = initialQuery,
        )
        WeightMode.Reverse -> ReverseWeightTool(
            repository = repository,
            open = open,
            initialCabochonOnly = cabochonOnly,
            header = header,
            incomingTransfer = pendingTransfer,
            onTransferHandled = { pendingTransfer = null },
        )
        WeightMode.Calibrated -> CalibratedSizeAndWeightScreen(
            historicalRows = profData?.calibrated.orEmpty(),
            header = header,
            initialQuery = initialQuery,
            onSendToForwardWeight = { transfer ->
                pendingTransfer = transfer
                mode = WeightMode.Forward
            },
            onSendToReverseWeight = { transfer ->
                pendingTransfer = transfer
                mode = WeightMode.Reverse
            },
            onSendToParcel = onOpenParcel,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReverseWeightTool(
    repository: ScienceRepository,
    open: (Long) -> Unit,
    initialCabochonOnly: Boolean,
    header: @Composable ColumnScope.() -> Unit,
    incomingTransfer: CalibratedTransfer? = null,
    onTransferHandled: () -> Unit = {},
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

    LaunchedEffect(incomingTransfer, materials) {
        val tr = incomingTransfer ?: return@LaunchedEffect
        val matched = materials.firstOrNull { it.name.equals(tr.gemstoneName, true) }
            ?: materials.firstOrNull { tr.gemstoneName.contains(it.name, true) }
        if (matched != null) {
            materialName = matched.name
            gravity = matched.sg?.let { decimal((it.low + it.high) / 2) }.orEmpty()
            sgEdited = false
        }
        tr.estimatorCut?.let { c ->
            requestedCut = when (c) {
                EstimatorCut.DiamondRound -> EstimatorCut.Round
                EstimatorCut.DiamondOval -> EstimatorCut.Oval
                else -> c
            }
            cabochonOnly = tr.cabochon
        }
        tr.carats?.let { target = formatCarats(it) }
        length = formatMm(tr.lengthMm)
        width = formatMm(tr.widthMm)
        tr.depthMm?.let { totalDepth = formatMm(it) }
        unknown = WeightUnknown.Overall
        savedNotice = false
        onTransferHandled()
    }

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
                "Documented SG: ${picked.sg?.display()} · Representative: $rep"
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
                ResponsiveActionRow {
                    TextButton(
                        onClick = {
                            val next = ((parseWeightNumber(ratio) ?: defaults.ratio) - 0.05).coerceAtLeast(1.0)
                            ratio = decimal(next, 2); savedNotice = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Ratio −0.05") }
                    TextButton(
                        onClick = {
                            val next = ((parseWeightNumber(ratio) ?: defaults.ratio) + 0.05).coerceAtMost(5.0)
                            ratio = decimal(next, 2); savedNotice = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Ratio +0.05") }
                }
            }
            if (cut.method != WeightMethod.Sphere) {
                LabField(
                    if (cut.diameterBased) "Depth percentage (% of diameter)" else "Depth percentage (% of width)",
                    depthPercent
                ) { depthPercent = it; savedNotice = false }
                ResponsiveActionRow {
                    TextButton(
                        onClick = {
                            val next = ((parseWeightNumber(depthPercent) ?: defaults.depthPercent) - 2.0).coerceAtLeast(10.0)
                            depthPercent = decimal(next, 1); savedNotice = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Depth −2%") }
                    TextButton(
                        onClick = {
                            val next = ((parseWeightNumber(depthPercent) ?: defaults.depthPercent) + 2.0).coerceAtMost(150.0)
                            depthPercent = decimal(next, 1); savedNotice = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Depth +2%") }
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
        SourceAttributionLine(refDetails)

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
                ResponsiveActionRow {
                    CopyValue(summaryLine)
                    TextButton(
                        enabled = pinnedComparisons.size < 4,
                        onClick = {
                            val label = materialName.ifBlank { customMaterial.trim().ifBlank { "Manual SG $gravity" } }
                            val dims = if (cut.diameterBased) "${decimal(solved.length, 2)} mm dia × ${decimal(solved.depth, 2)} mm"
                                else "${decimal(solved.length, 2)} × ${decimal(solved.width, 2)} × ${decimal(solved.depth, 2)} mm"
                            val entry = "$label · ${cut.label} · ${decimal(ct!!, 2)} ct → $dims"
                            if (entry !in pinnedComparisons) pinnedComparisons = pinnedComparisons + entry
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Pin to compare") }
                    TextButton(
                        enabled = !savedNotice,
                        onClick = {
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
                    AdaptiveHeaderActionRow(
                        title = "Material dimension comparison",
                        titleStyle = MaterialTheme.typography.titleSmall,
                    ) {
                        TextButton(onClick = { pinnedComparisons = emptyList() }) { NoWrapLabel("Clear") }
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
internal fun ParcelTool(initialPerStone: String = "") {
    val context = LocalContext.current
    val storage = remember(context) { LocalWeightHistory(context) }
    var groups by rememberSaveable(initialPerStone) {
        mutableStateOf(listOf(if (initialPerStone.isNotBlank()) "1" else "", initialPerStone))
    }
    var reverseParcelTotal by rememberSaveable { mutableStateOf("") }
    var reversePerStone by rememberSaveable(initialPerStone) { mutableStateOf(initialPerStone) }
    var saved by remember { mutableStateOf(false) }
    val rows = groups.chunked(2).map { (count, mass) ->
        count.trim().toIntOrNull()?.let { total -> parseWeightNumber(mass)?.let { ParcelLine(total, it) } }
    }
    val total = if (rows.all { it != null }) parcelWeight(rows.filterNotNull()) else null
    val totalStones = rows.filterNotNull().sumOf { it.count }
    val estCountFromParcel = run {
        val pTot = parseWeightNumber(reverseParcelTotal)
        val perS = parseWeightNumber(reversePerStone)
        if (pTot != null && perS != null && pTot > 0 && perS > 0) pTot / perS else null
    }
    ToolPage {
        Text("Enter stone count and measured or estimated per-stone weight for each group.", style = MaterialTheme.typography.bodySmall)
        Text("Quick Melee Sieve Reference (tap to fill per-stone carat):", style = MaterialTheme.typography.labelMedium)
        ResponsiveChipFlow(modifier = Modifier.padding(bottom = 2.dp)) {
            listOf("#0", "#4", "#7", "#10", "#14", "#18").forEach { code ->
                val entry = ScientificEnhancementsEngine.MELEE_SIEVE_TABLE.firstOrNull { it.sieve == code }
                if (entry != null) {
                    AssistChip(
                        onClick = {
                            val ctStr = formatCarats(entry.approxCt)
                            groups = listOf(groups.firstOrNull().orEmpty().ifBlank { "10" }, ctStr) + groups.drop(2)
                            reversePerStone = ctStr
                            saved = false
                        },
                        label = { NoWrapLabel("${entry.sieve} (${decimal(entry.midMm, 2)} mm)") },
                    )
                }
            }
        }
        if (initialPerStone.isNotBlank()) {
            ResponsiveChipFlow(horizontalSpacing = 8.dp) {
                AssistChip(onClick = { groups = listOf("1", initialPerStone); saved = false }, label = { NoWrapLabel("Single (1)") })
                AssistChip(onClick = { groups = listOf("2", initialPerStone); saved = false }, label = { NoWrapLabel("Matched pair (2)") })
                AssistChip(onClick = { groups = listOf("10", initialPerStone); saved = false }, label = { NoWrapLabel("10 stones") })
                AssistChip(onClick = { groups = listOf("50", initialPerStone); saved = false }, label = { NoWrapLabel("50 melee") })
            }
        }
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
        ResponsiveActionRow {
            TextButton(onClick = { groups = groups + listOf("", ""); saved = false }, enabled = groups.size < 40, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Add group") }
            if (groups.size > 2) {
                TextButton(onClick = { groups = groups.dropLast(2); saved = false }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Remove last group") }
            }
        }
        if (total != null) {
            Text("${decimal(total)} ct · ${decimal(total * .2)} g", style = MaterialTheme.typography.headlineSmall)
            Text(if (totalStones == 1) "1 stone" else "$totalStones stones")
            CopyValue("${decimal(total)} ct")
            TextButton(enabled = !saved, onClick = {
                val time = System.currentTimeMillis()
                val notes = rows.filterNotNull().joinToString(" · ") { "${it.count} × ${it.carats} ct" }
                storage.write(listOf(SavedWeight(time, time, mapOf(WeightField.Notes to "Parcel · $notes",
                    WeightField.CalculationKind to "parcel"), total)) + storage.read())
                saved = true
            }) { Text(if (saved) "Parcel saved" else "Save to weight history") }
        } else if (groups.any(String::isNotBlank)) Text("Enter a positive whole count and positive carats for every group.")

        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        Text("Approximate stone count from parcel weight", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = reverseParcelTotal,
                onValueChange = { reverseParcelTotal = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Total parcel (ct)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            OutlinedTextField(
                value = reversePerStone,
                onValueChange = { reversePerStone = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Per stone (ct)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        estCountFromParcel?.let { approx ->
            val rounded = kotlin.math.round(approx).toInt()
            Text(
                "Approximately ${if (rounded == 1) "1 stone" else "$rounded stones"} (${decimal(approx, 1)} exact ratio)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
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
        SourceAttributionLine(ringRefs)
        Text("Physical measurements return the nearest chart row. Regional labels and fit can vary by maker and band width.")
    }
}
