package com.roshanravan.mineralatlas.color

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.*
import com.roshanravan.mineralatlas.cycle2.CurrencySpec
import java.time.Instant

/**
 * Local User-Private & Auction-Comparable Colored Gemstone Valuation Ledger UI (`WP-07`).
 *
 * Strictly honors `DEC-08` & `VAL-08`:
 * - Ships ZERO pre-populated commercial market prices and ZERO invented market multipliers.
 * - Uses Cycle II `CheckedMoneyMath` + `CurrencySpec` (`currency_minor_digits`).
 * - Persists brackets & rules to additive SQLite `schema_v3_upgrade.sql` and logs immutable
 *   valuation snapshots to append-only `calculation_event`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColoredStoneValuationLedgerPanel(
    selectedDossier: ExaminationDossier?,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }
    val brackets = remember(refreshKey) { runCatching { GemColorSqliteStore.listValuationBrackets(context) }.getOrDefault(emptyList()) }
    val rules = remember(refreshKey) { runCatching { GemColorSqliteStore.listAdjustmentRules(context) }.getOrDefault(emptyList()) }

    // Bracket entry state
    var sourceName by rememberSaveable { mutableStateOf("") }
    var licenseScope by rememberSaveable { mutableStateOf("user_private") }
    var marketLevel by rememberSaveable { mutableStateOf("wholesale") }
    var species by rememberSaveable { mutableStateOf("") }
    var sizingMode by rememberSaveable { mutableStateOf("carat_range") }
    var caratMin by rememberSaveable { mutableStateOf("1.00") }
    var caratMax by rememberSaveable { mutableStateOf("2.99") }
    var mmSpec by rememberSaveable { mutableStateOf("7x5 mm Oval") }
    var qualityTier by rememberSaveable { mutableStateOf("Fine") }
    var baselineTreatment by rememberSaveable { mutableStateOf("N") }
    var priceUnit by rememberSaveable { mutableStateOf("per_carat") }
    var priceLow by rememberSaveable { mutableStateOf("") }
    var priceMid by rememberSaveable { mutableStateOf("") }
    var priceHigh by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf("USD") }
    var effDate by rememberSaveable { mutableStateOf(Instant.now().toString().take(10)) }
    var expDate by rememberSaveable { mutableStateOf("") }

    // Adjustment rule entry state
    var showRuleForm by rememberSaveable { mutableStateOf(false) }
    var ruleSource by rememberSaveable { mutableStateOf("") }
    var ruleFactorType by rememberSaveable { mutableStateOf("enhancement") }
    var ruleFactorKey by rememberSaveable { mutableStateOf("H (Heated)") }
    var ruleMinBp by rememberSaveable { mutableStateOf("8000") }
    var ruleMaxBp by rememberSaveable { mutableStateOf("9000") }

    // Active calculation state
    var selectedBracketId by rememberSaveable { mutableStateOf("") }
    var activeRuleIds by remember { mutableStateOf(setOf<String>()) }
    var calcWeightCt by rememberSaveable { mutableStateOf("1.50") }
    var calcQty by rememberSaveable { mutableStateOf("1") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Colored Stone Valuation Ledger (Private / Auction Comps)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(ColoredStoneValuationEngine.PRIVATE_LEDGER_DISCLAIMER, style = MaterialTheme.typography.bodySmall)
                Text(
                    "External commercial pricing feeds are deferred (VAL-08). Strictly isolated from Diamond Pricing SQLite.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 1. Add User-Private or Auction-Comparable Valuation Bracket
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add Private / Comparable Price Bracket", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(sourceName, { sourceName = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Source Name (e.g., Internal Wholesale Sheet / Auction Lot)") })
                OutlinedTextField(species, { species = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Species / Variety (e.g., Blue Sapphire, Emerald, Spinel)") })
                ResponsiveChipFlow {
                    ToolChoice("Scope", listOf("user_private", "public_auction_comp"), licenseScope, { it.replace('_', ' ') }) { licenseScope = it }
                    ToolChoice("Market", listOf("wholesale", "retail_replacement", "auction_hammer"), marketLevel, { it.replace('_', ' ') }) { marketLevel = it }
                    ToolChoice("Sizing", listOf("carat_range", "calibrated_mm"), sizingMode, { it.replace('_', ' ') }) { sizingMode = it }
                    ToolChoice("Unit", listOf("per_carat", "per_piece"), priceUnit, { it.replace('_', ' ') }) { priceUnit = it }
                }
                if (sizingMode == "carat_range") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(caratMin, { caratMin = it }, Modifier.weight(1f), singleLine = true, label = { Text("Carat Min") })
                        OutlinedTextField(caratMax, { caratMax = it }, Modifier.weight(1f), singleLine = true, label = { Text("Carat Max") })
                    }
                } else {
                    OutlinedTextField(mmSpec, { mmSpec = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Calibrated mm Spec (e.g., 7x5 mm Oval, 6.5 mm Round)") })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qualityTier, { qualityTier = it }, Modifier.weight(1f), singleLine = true, label = { Text("Quality Tier") })
                    OutlinedTextField(baselineTreatment, { baselineTreatment = it }, Modifier.weight(1f), singleLine = true, label = { Text("Baseline Treatment (AGTA)") })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(priceLow, { priceLow = it }, Modifier.weight(1f), singleLine = true, label = { Text("Low ($currency)") })
                    OutlinedTextField(priceMid, { priceMid = it }, Modifier.weight(1f), singleLine = true, label = { Text("Mid (opt)") })
                    OutlinedTextField(priceHigh, { priceHigh = it }, Modifier.weight(1f), singleLine = true, label = { Text("High ($currency)") })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(currency, { currency = it.uppercase().take(3) }, Modifier.weight(0.7f), singleLine = true, label = { Text("ISO 4217") })
                    OutlinedTextField(effDate, { effDate = it }, Modifier.weight(1f), singleLine = true, label = { Text("Effective (YYYY-MM-DD)") })
                    OutlinedTextField(expDate, { expDate = it }, Modifier.weight(1f), singleLine = true, label = { Text("Expires (opt)") })
                }
                Button(
                    onClick = {
                        val msg = runCatching {
                            val cur = currency.trim().uppercase()
                            val minorDigits = CurrencySpec.forCode(cur).minorDigits
                            val lowM = ColoredStoneValuationEngine.parseMajorToMinorExact(priceLow, minorDigits)
                                ?: error("Enter a valid Low price for $cur ($minorDigits decimal digits).")
                            val highM = ColoredStoneValuationEngine.parseMajorToMinorExact(priceHigh, minorDigits)
                                ?: error("Enter a valid High price for $cur ($minorDigits decimal digits).")
                            val midM = if (priceMid.isBlank()) null else {
                                ColoredStoneValuationEngine.parseMajorToMinorExact(priceMid, minorDigits)
                                    ?: error("Enter a valid Mid price.")
                            }
                            val input = ValuationBracketInput(
                                id = "csb_${System.currentTimeMillis()}",
                                sourceName = sourceName.trim(),
                                licenseScope = licenseScope,
                                marketLevel = marketLevel,
                                speciesVariety = species.trim(),
                                sizingMode = sizingMode,
                                caratMin = if (sizingMode == "carat_range") caratMin.trim().toDoubleOrNull() else null,
                                caratMax = if (sizingMode == "carat_range") caratMax.trim().toDoubleOrNull() else null,
                                calibratedMmSpec = if (sizingMode == "calibrated_mm") mmSpec.trim() else null,
                                qualityTier = qualityTier.trim(),
                                baselineTreatment = baselineTreatment.trim(),
                                priceUnit = priceUnit,
                                priceLowMinor = lowM,
                                priceMidMinor = midM,
                                priceHighMinor = highM,
                                currency = cur,
                                currencyMinorDigits = minorDigits,
                                effectiveDate = effDate.trim(),
                                expiresAt = expDate.trim().takeIf { it.isNotBlank() },
                            )
                            val errs = ColoredStoneValuationEngine.validateBracket(input)
                            require(errs.isEmpty()) { errs.joinToString(" ") }
                            GemColorSqliteStore.saveValuationBracket(
                                context,
                                PersistedColoredStoneValuationBracket(
                                    id = input.id,
                                    sourceName = input.sourceName,
                                    licenseScope = input.licenseScope,
                                    marketLevel = input.marketLevel,
                                    speciesVariety = input.speciesVariety,
                                    sizingMode = input.sizingMode,
                                    caratMin = input.caratMin,
                                    caratMax = input.caratMax,
                                    calibratedMmSpec = input.calibratedMmSpec,
                                    qualityTier = input.qualityTier,
                                    baselineTreatment = input.baselineTreatment,
                                    priceUnit = input.priceUnit,
                                    priceLowMinor = input.priceLowMinor,
                                    priceMidMinor = input.priceMidMinor,
                                    priceHighMinor = input.priceHighMinor,
                                    currency = input.currency,
                                    currencyMinorDigits = input.currencyMinorDigits,
                                    effectiveDate = input.effectiveDate,
                                    expiresAt = input.expiresAt,
                                ),
                            )
                            selectedBracketId = input.id
                            refreshKey++
                            "Saved private valuation bracket '${input.speciesVariety}' (${ColoredStoneValuationEngine.formatMinor(lowM, cur, minorDigits)}–${ColoredStoneValuationEngine.formatMinor(highM, cur, minorDigits)})."
                        }.getOrElse { "Bracket rejected: ${it.message}" }
                        onStatusMessage(msg)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel("Save Private Bracket") }
            }
        }

        // 2. User-Defined Adjustment Rules (500..50000 bp)
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdaptiveHeaderActionRow(
                    title = "User-Defined Adjustment Rules (${rules.size})",
                    titleStyle = MaterialTheme.typography.titleSmall,
                    titleFontWeight = FontWeight.SemiBold,
                ) {
                    TextButton(onClick = { showRuleForm = !showRuleForm }) {
                        NoWrapLabel(if (showRuleForm) "Hide" else "Add Rule")
                    }
                }
                if (showRuleForm) {
                    OutlinedTextField(ruleSource, { ruleSource = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Rule Source (e.g., Dealer Schedule)") })
                    ToolChoice(
                        label = "Factor Type",
                        options = listOf("enhancement", "origin", "cut_windowing", "cut_extinction", "fluorescence", "lab_cert", "retail_markup"),
                        selected = ruleFactorType,
                        display = { it.replace('_', ' ') },
                        change = { ruleFactorType = it },
                    )
                    OutlinedTextField(ruleFactorKey, { ruleFactorKey = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Factor Label (e.g., Windowing > 30%)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ruleMinBp, { ruleMinBp = it }, Modifier.weight(1f), singleLine = true, label = { Text("Min bp (10000 = 1.00x)") })
                        OutlinedTextField(ruleMaxBp, { ruleMaxBp = it }, Modifier.weight(1f), singleLine = true, label = { Text("Max bp (500..50000)") })
                    }
                    Button(
                        onClick = {
                            val msg = runCatching {
                                val minBp = ruleMinBp.trim().toIntOrNull() ?: error("Invalid min bp")
                                val maxBp = ruleMaxBp.trim().toIntOrNull() ?: error("Invalid max bp")
                                val ruleIn = AdjustmentRuleInput(
                                    id = "var_${System.currentTimeMillis()}",
                                    sourceName = ruleSource.trim().ifBlank { "User Rule" },
                                    factorType = ruleFactorType,
                                    factorKey = ruleFactorKey.trim(),
                                    multiplierMinBp = minBp,
                                    multiplierMaxBp = maxBp,
                                    effectiveDate = effDate.trim(),
                                )
                                val errs = ColoredStoneValuationEngine.validateRule(ruleIn)
                                require(errs.isEmpty()) { errs.joinToString(" ") }
                                GemColorSqliteStore.saveAdjustmentRule(
                                    context,
                                    PersistedValuationAdjustmentRule(
                                        id = ruleIn.id,
                                        sourceName = ruleIn.sourceName,
                                        factorType = ruleIn.factorType,
                                        factorKey = ruleIn.factorKey,
                                        multiplierMinBp = ruleIn.multiplierMinBp,
                                        multiplierMaxBp = ruleIn.multiplierMaxBp,
                                        effectiveDate = ruleIn.effectiveDate,
                                    ),
                                )
                                showRuleForm = false
                                refreshKey++
                                "Saved adjustment rule '${ruleIn.factorKey}' (${minBp / 100.0}%–${maxBp / 100.0}%)."
                            }.getOrElse { "Rule rejected: ${it.message}" }
                            onStatusMessage(msg)
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Save Adjustment Rule") }
                }
                if (rules.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rules.forEach { r ->
                            val picked = r.id in activeRuleIds
                            FilterChip(
                                selected = picked,
                                onClick = { activeRuleIds = if (picked) activeRuleIds - r.id else activeRuleIds + r.id },
                                label = { Text("${r.factorKey} (${r.multiplierMinBp / 100}%–${r.multiplierMaxBp / 100}%)", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }

        // 3. Valuation Calculator & Saved Private Brackets
        if (brackets.isEmpty()) {
            Text(
                "No private brackets stored yet. Add your first user-private or auction-comparable price bracket above to run checked minor-unit range calculations.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val activeBracket = brackets.firstOrNull { it.id == selectedBracketId } ?: brackets.first()
            ToolChoice(
                label = "Active Valuation Bracket (${brackets.size})",
                options = brackets.map { it.id },
                selected = activeBracket.id,
                display = { id ->
                    val b = brackets.first { it.id == id }
                    val sz = if (b.sizingMode == "carat_range") "${b.caratMin}–${b.caratMax} ct" else (b.calibratedMmSpec ?: "mm")
                    "${b.speciesVariety} · ${b.qualityTier} · $sz (${b.sourceName})"
                },
                change = { selectedBracketId = it },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeBracket.priceUnit == "per_carat") {
                    OutlinedTextField(calcWeightCt, { calcWeightCt = it }, Modifier.weight(1f), singleLine = true, label = { Text("Stone Weight (ct)") })
                } else {
                    OutlinedTextField(calcQty, { calcQty = it }, Modifier.weight(1f), singleLine = true, label = { Text("Quantity (pcs)") })
                }
            }
            val todayIso = Instant.now().toString().take(10)
            val calcResult = remember(activeBracket, rules, activeRuleIds, calcWeightCt, calcQty) {
                runCatching {
                    val bIn = ValuationBracketInput(
                        id = activeBracket.id,
                        sourceName = activeBracket.sourceName,
                        licenseScope = activeBracket.licenseScope,
                        marketLevel = activeBracket.marketLevel,
                        speciesVariety = activeBracket.speciesVariety,
                        sizingMode = activeBracket.sizingMode,
                        caratMin = activeBracket.caratMin,
                        caratMax = activeBracket.caratMax,
                        calibratedMmSpec = activeBracket.calibratedMmSpec,
                        qualityTier = activeBracket.qualityTier,
                        baselineTreatment = activeBracket.baselineTreatment,
                        priceUnit = activeBracket.priceUnit,
                        priceLowMinor = activeBracket.priceLowMinor,
                        priceMidMinor = activeBracket.priceMidMinor,
                        priceHighMinor = activeBracket.priceHighMinor,
                        currency = activeBracket.currency,
                        currencyMinorDigits = activeBracket.currencyMinorDigits,
                        effectiveDate = activeBracket.effectiveDate,
                        expiresAt = activeBracket.expiresAt,
                    )
                    val pickedRules = rules.filter { it.id in activeRuleIds }.map { r ->
                        AdjustmentRuleInput(r.id, r.sourceName, r.factorType, r.factorKey, r.multiplierMinBp, r.multiplierMaxBp, r.effectiveDate, r.expiresAt)
                    }
                    ColoredStoneValuationEngine.calculateValuation(
                        bracket = bIn,
                        rules = pickedRules,
                        asOfDateIso = todayIso,
                        weightCarats = calcWeightCt.trim().toDoubleOrNull(),
                        quantityPieces = calcQty.trim().toIntOrNull() ?: 1,
                    )
                }.getOrNull()
            }
            if (calcResult != null) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${activeBracket.speciesVariety} · ${activeBracket.licenseScope.replace('_', ' ')} · ${activeBracket.marketLevel.replace('_', ' ')}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val lowStr = ColoredStoneValuationEngine.formatMinor(calcResult.adjustedLowMinor, calcResult.currency, calcResult.currencyMinorDigits)
                        val midStr = calcResult.adjustedMidMinor?.let { ColoredStoneValuationEngine.formatMinor(it, calcResult.currency, calcResult.currencyMinorDigits) }
                        val highStr = ColoredStoneValuationEngine.formatMinor(calcResult.adjustedHighMinor, calcResult.currency, calcResult.currencyMinorDigits)
                        Text(
                            "Adjusted Range: $lowStr" + (midStr?.let { " · Mid $it" }.orEmpty()) + " · High $highStr",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Source: ${activeBracket.sourceName} · Effective ${activeBracket.effectiveDate}", style = MaterialTheme.typography.labelSmall)
                        calcResult.stalenessNote?.let { note ->
                            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        val valCopyText = buildString {
                            appendLine("Private Colored-Stone Valuation (${activeBracket.speciesVariety} · ${activeBracket.qualityTier})")
                            appendLine("Scope: ${activeBracket.licenseScope} · Level: ${activeBracket.marketLevel} · Source: ${activeBracket.sourceName} (${activeBracket.effectiveDate})")
                            appendLine("Adjusted Range: $lowStr" + (midStr?.let { " · Mid $it" }.orEmpty()) + " · High $highStr")
                            calcResult.stalenessNote?.let { appendLine("Note: $it") }
                        }.trim()
                        com.roshanravan.mineralatlas.CopyValue(valCopyText, "Copy Valuation")
                        if (selectedDossier != null) {
                            Button(
                                onClick = {
                                    val msg = runCatching {
                                        ProfessionalRecordStore.recordCalculationEvent(
                                            context,
                                            ProfessionalValidation.CalculationTransferEvent(
                                                id = "ce_csval_${System.currentTimeMillis()}",
                                                itemId = selectedDossier.id,
                                                componentId = selectedDossier.gemstones.firstOrNull()?.id,
                                                tool = "calc.colored_stone_private_valuation",
                                                method = "WP07-CheckedMoneyMath-v1",
                                                basis = "estimated",
                                                inputsJson = "{\"bracket_id\":\"${activeBracket.id}\",\"weight_ct\":\"$calcWeightCt\",\"qty\":\"$calcQty\"}",
                                                units = activeBracket.currency,
                                                resultJson = calcResult.auditSnapshotJson,
                                                createdAt = Instant.now().toString(),
                                            ),
                                        )
                                        "Recorded immutable colored-stone valuation event on '${selectedDossier.itemTitle.ifBlank { selectedDossier.id }}'."
                                    }.getOrElse { "Audit save failed: ${it.message}" }
                                    onStatusMessage(msg)
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Record Immutable Audit Snapshot") }
                        }
                    }
                }
            }
        }
    }
}
