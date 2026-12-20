package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.Instant

/**
 * Typed, immutable, idempotent Cross-Tool Calculation Transfer Adapters (C03).
 *
 * Bridges WeightEstimator, Cabochon/Reverse/Parcel calculators, DiamondPriceCalculatorEngine,
 * PreciousMetalsEngine, DiamondRecutEngine, and InclusionPlotterEngine into the Shared Jewelry
 * Record's append-only `calculation_event` table.
 *
 * Guarantees:
 * - Never overwrites measured item/component values.
 * - Deterministic event IDs prevent duplicate insertion on repeated taps while rejecting
 *   conflicting payloads for the same ID.
 * - All inputs and results are validated as strict JSON (no NaN/Infinity).
 */
internal object CalculationTransferAdapter {

    fun weightEstimateEvent(
        itemId: String,
        componentId: String?,
        shapeName: String,
        lengthMm: Double,
        widthMm: Double,
        depthMm: Double,
        sg: Double,
        estimatedCt: Double,
        methodVersion: String = "weight_estimator_v1",
        eventId: String? = null,
    ): ProfessionalValidation.CalculationTransferEvent {
        require(estimatedCt.isFinite() && estimatedCt > 0.0) { "Estimated carats must be finite and positive" }
        val inputs = StrictJson.stringify(
            StrictJson.obj(
                "shape" to StrictJson.str(shapeName),
                "lengthMm" to StrictJson.num(lengthMm),
                "widthMm" to StrictJson.num(widthMm),
                "depthMm" to StrictJson.num(depthMm),
                "sg" to StrictJson.num(sg),
            )
        )
        val result = StrictJson.stringify(
            StrictJson.obj("estimatedCarats" to StrictJson.num(estimatedCt))
        )
        return buildEvent(itemId, componentId, "WeightEstimator", methodVersion, "estimated", inputs, "ct", result, eventId)
    }

    fun diamondPriceEvent(
        itemId: String,
        componentId: String?,
        shape: String,
        carat: Double,
        color: String,
        clarity: String,
        pricePerCt: Double,
        totalPrice: Double,
        currency: String = "USD",
        pricingBasis: String = "estimated",
        eventId: String? = null,
    ): ProfessionalValidation.CalculationTransferEvent {
        val inputs = StrictJson.stringify(
            StrictJson.obj(
                "shape" to StrictJson.str(shape),
                "carat" to StrictJson.num(carat),
                "color" to StrictJson.str(color),
                "clarity" to StrictJson.str(clarity),
                "currency" to StrictJson.str(currency),
            )
        )
        val result = StrictJson.stringify(
            StrictJson.obj(
                "pricePerCt" to StrictJson.num(pricePerCt),
                "totalPrice" to StrictJson.num(totalPrice),
            )
        )
        return buildEvent(itemId, componentId, "DiamondPriceCalculator", "diamond_price_v1", pricingBasis, inputs, currency, result, eventId)
    }

    fun preciousMetalsEvent(
        itemId: String,
        componentId: String?,
        calculatorId: String,
        calculatorTitle: String,
        inputsSummary: Map<String, String>,
        primaryOutput: String,
        units: String,
        eventId: String? = null,
    ): ProfessionalValidation.CalculationTransferEvent {
        val inFields = LinkedHashMap<String, JValue>()
        inputsSummary.forEach { (k, v) -> inFields[k] = StrictJson.str(v) }
        val inputs = StrictJson.stringify(JValue.JObject(inFields))
        val result = StrictJson.stringify(
            StrictJson.obj(
                "calculator" to StrictJson.str(calculatorTitle),
                "output" to StrictJson.str(primaryOutput),
            )
        )
        return buildEvent(itemId, componentId, "PreciousMetalsLab", calculatorId, "estimated", inputs, units.ifBlank { "units" }, result, eventId)
    }

    fun diamondRecutEvent(
        itemId: String,
        componentId: String?,
        originalCt: Double,
        minCt: Double,
        likelyCt: Double,
        maxCt: Double,
        retentionPct: Double,
        eventId: String? = null,
    ): ProfessionalValidation.CalculationTransferEvent {
        val inputs = StrictJson.stringify(StrictJson.obj("originalCt" to StrictJson.num(originalCt)))
        val result = StrictJson.stringify(
            StrictJson.obj(
                "minYieldCt" to StrictJson.num(minCt),
                "likelyYieldCt" to StrictJson.num(likelyCt),
                "maxYieldCt" to StrictJson.num(maxCt),
                "retentionPct" to StrictJson.num(retentionPct),
            )
        )
        return buildEvent(itemId, componentId, "DiamondRecutPlanner", "recut_phase3_v1", "estimated", inputs, "ct", result, eventId)
    }

    fun inclusionPlotLinkEvent(
        itemId: String,
        componentId: String?,
        plotId: String,
        plotTitle: String,
        symbolCount: Int,
        eventId: String? = null,
    ): ProfessionalValidation.CalculationTransferEvent {
        val inputs = StrictJson.stringify(
            StrictJson.obj(
                "plotId" to StrictJson.str(plotId),
                "plotTitle" to StrictJson.str(plotTitle),
            )
        )
        val result = StrictJson.stringify(StrictJson.obj("symbolCount" to StrictJson.num(symbolCount)))
        return buildEvent(itemId, componentId, "InclusionPlotter", "ddg11_plotter_v1", "observed", inputs, "symbols", result, eventId)
    }

    private fun buildEvent(
        itemId: String,
        componentId: String?,
        tool: String,
        method: String,
        basis: String,
        inputsJson: String,
        units: String,
        resultJson: String,
        explicitId: String?,
    ): ProfessionalValidation.CalculationTransferEvent {
        val deterministicId = explicitId?.takeIf { it.isNotBlank() } ?: run {
            val hash = ProfessionalCrypto.sha256Hex("$itemId|${componentId.orEmpty()}|$tool|$method|$basis|$inputsJson|$units|$resultJson").take(20)
            "calc_${tool.lowercase()}_$hash"
        }
        return ProfessionalValidation.CalculationTransferEvent(
            id = deterministicId,
            itemId = itemId,
            componentId = componentId,
            tool = tool,
            method = method,
            basis = basis,
            inputsJson = inputsJson,
            units = units,
            resultJson = resultJson,
            createdAt = Instant.now().toString(),
        )
    }
}

/**
 * Reusable Compose button & dialog allowing any calculator/lab to persist an immutable
 * calculation transfer event into a selected Shared Jewelry Record (never overwriting measured fields).
 */
@Composable
internal fun TransferToSharedRecordButton(
    buttonLabel: String = "Save to Shared Record",
    buildEvent: (itemId: String, componentId: String?) -> ProfessionalValidation.CalculationTransferEvent,
) {
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var dossiers by remember { mutableStateOf<List<ExaminationDossier>>(emptyList()) }

    OutlinedButton(
        onClick = {
            dossiers = ProfessionalRecordStore.loadAllDossiers(context)
            showPicker = true
        },
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        NoWrapLabel(buttonLabel)
    }

    statusMessage?.let { msg ->
        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Transfer to Shared Jewelry Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Appends an immutable calculation record (inputs, method, units, basis, result). Existing measured values are NEVER overwritten.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (dossiers.isEmpty()) {
                        Text(
                            "No Shared Jewelry Records found yet. Create a dossier in Examination Workbench first, or tap 'Create Quick Record' below.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        dossiers.take(12).forEach { d ->
                            OutlinedCard(
                                onClick = {
                                    val compId = d.gemstones.firstOrNull()?.id ?: d.metals.firstOrNull()?.id
                                    val res = runCatching {
                                        val ev = buildEvent(d.id, compId)
                                        val inserted = ProfessionalRecordStore.recordCalculationEvent(context, ev)
                                        if (inserted) "Saved to '${d.itemTitle.ifBlank { d.id }}'" else "Already recorded on '${d.itemTitle.ifBlank { d.id }}' (idempotent)"
                                    }.getOrElse { "Transfer failed: ${it.message}" }
                                    statusMessage = res
                                    showPicker = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListItem(
                                    headlineContent = { Text(d.itemTitle.ifBlank { d.inventoryRef.ifBlank { d.id } }) },
                                    supportingContent = { Text("${d.objectCategory} · ${d.gemstones.size} gem(s), ${d.metals.size} metal(s)") },
                                )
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
                            itemTitle = "Quick Shared Record",
                            objectCategory = "Loose Gemstone",
                        )
                        ProfessionalRecordStore.saveDossier(context, quick)
                        val res = runCatching {
                            val ev = buildEvent(quick.id, null)
                            ProfessionalRecordStore.recordCalculationEvent(context, ev)
                            "Created 'Quick Shared Record' and saved calculation."
                        }.getOrElse { "Transfer failed: ${it.message}" }
                        statusMessage = res
                        showPicker = false
                    }) { NoWrapLabel("Create Quick Record") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { NoWrapLabel("Close") }
            },
        )
    }
}
