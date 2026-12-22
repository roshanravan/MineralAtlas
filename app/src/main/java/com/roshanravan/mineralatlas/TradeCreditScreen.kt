package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.cycle2.*
import java.time.LocalDate

/**
 * Native Jetpack Compose UI for Cycle II Track 8: Trade Credit & Counterparty Risk
 * (Isolated v1.5.0 Integration Candidate — Synthetic Data Only).
 */
@Composable
internal fun TradeCreditScreen() {
    val repo = remember { TransactionalInMemoryCycle2Repositories() }
    var refreshKey by remember { mutableIntStateOf(0) }
    var partyId by rememberSaveable { mutableStateOf("party_synth_01") }
    var partyLabel by rememberSaveable { mutableStateOf("Synthetic Dealer Alpha") }
    var currencyCode by rememberSaveable { mutableStateOf("USD") }
    var limitInput by rememberSaveable { mutableStateOf("50000.00") }
    var holdStatus by rememberSaveable { mutableStateOf(CreditHoldStatus.ACTIVE) }
    var asOfDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var proposedAddInput by rememberSaveable { mutableStateOf("") }

    var newKind by rememberSaveable { mutableStateOf(ExposureKind.INVOICE) }
    var newPrincipalInput by rememberSaveable { mutableStateOf("") }
    var newIssuedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var newDueDate by rememberSaveable { mutableStateOf("") }
    var partialConvertInput by rememberSaveable { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val currency = remember(currencyCode) { CurrencySpec.forCode(currencyCode) }
    val limitMinor = remember(limitInput) { if (limitInput.isBlank()) null else DealerLedger.parseMajorToMinor(limitInput) }
    val profile = CreditProfile(partyId, partyLabel, limitMinor, currency, paymentTermsDays = null, holdStatus = holdStatus)
    val exposures = remember(refreshKey, partyId) { repo.listExposures(partyId) }
    val sameCurrExposures = exposures.filter { it.currency == currency }
    val assessment = remember(profile, sameCurrExposures, asOfDate, proposedAddInput) {
        val add = DealerLedger.parseMajorToMinor(proposedAddInput) ?: 0L
        runCatching { TradeCreditEngine.evaluatePartyExposure(profile, sameCurrExposures, asOfDate, add) }.getOrNull()
    }
    val separateTotals = remember(exposures, asOfDate) {
        runCatching { TradeCreditEngine.evaluateSeparateCurrencyTotals(exposures, asOfDate) }.getOrNull()
    }

    ToolPage {
        Text("Trade Credit & Counterparty Exposure", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Operational Exposure Tracker (Candidate Preview · Synthetic Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(TradeCreditEngine.DISCLAIMER, style = MaterialTheme.typography.bodySmall)
            }
        }

        statusMsg?.let { msg ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        ResponsiveChipFlow {
            ToolChoice("Currency", listOf("USD", "EUR", "GBP", "JPY", "BHD"), currencyCode, { it }) { currencyCode = it }
            ToolChoice("Hold Status", CreditHoldStatus.entries, holdStatus, { it.name }) { holdStatus = it }
        }
        OutlinedTextField(partyLabel, { partyLabel = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Counterparty (Synthetic)") })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(limitInput, { limitInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("Credit Limit (blank = UNKNOWN)") })
            OutlinedTextField(asOfDate, { asOfDate = it }, Modifier.weight(1f), singleLine = true, label = { Text("Historical As-Of Date") })
        }
        OutlinedTextField(proposedAddInput, { proposedAddInput = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Proposed Additional Exposure (optional)") })

        assessment?.let { a ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (a.riskBand == OperationalRiskBand.HOLD_RECOMMENDED) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(a.riskBand.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Known Outstanding (${a.currency.code}): ${a.currency.formatMinor(a.totalKnownOutstandingMinor)} | Limit: ${a.creditLimitMinor?.let { a.currency.formatMinor(it) } ?: "UNKNOWN"} | Available: ${a.availableCreditMinor?.let { a.currency.formatMinor(it) } ?: "UNKNOWN"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("Max Days Past Due: ${a.maxDaysPastDue} | Unknown Principals: ${a.unknownPrincipalCount} | Unknown Due Dates: ${a.unknownDueDateCount}", style = MaterialTheme.typography.bodySmall)
                    a.advisoryReasons.forEach { r -> Text("• $r", style = MaterialTheme.typography.bodySmall) }
                    val creditSummary = buildString {
                        appendLine("Trade Credit Exposure Summary ($partyId · as of $asOfDate)")
                        appendLine("Risk Band: ${a.riskBand.label} · Currency: ${a.currency.code}")
                        appendLine("Known Outstanding: ${a.currency.formatMinor(a.totalKnownOutstandingMinor)} · Limit: ${a.creditLimitMinor?.let { a.currency.formatMinor(it) } ?: "UNKNOWN"} · Available: ${a.availableCreditMinor?.let { a.currency.formatMinor(it) } ?: "UNKNOWN"}")
                        appendLine("Max Days Past Due: ${a.maxDaysPastDue} · Unknown Principals: ${a.unknownPrincipalCount} · Unknown Due Dates: ${a.unknownDueDateCount}")
                        a.advisoryReasons.forEach { r -> appendLine("- $r") }
                    }.trim()
                    CopyValue(creditSummary, "Copy Credit Summary")
                }
            }
        }

        separateTotals?.takeIf { it.byCurrency.size > 1 }?.let { mt ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("Multi-Currency Separate Totals (Never Combined):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    mt.byCurrency.forEach { (c, amt) -> Text("• ${c.formatMinor(amt)}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        Text("Add Synthetic Memo / Invoice Exposure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        ResponsiveChipFlow {
            ToolChoice("Kind", ExposureKind.entries, newKind, { it.name }) { newKind = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(newPrincipalInput, { newPrincipalInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("Principal (blank = UNKNOWN)") })
            OutlinedTextField(newIssuedDate, { newIssuedDate = it }, Modifier.weight(1f), singleLine = true, label = { Text("Issued YYYY-MM-DD") })
        }
        OutlinedTextField(newDueDate, { newDueDate = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Due Date YYYY-MM-DD (blank = UNKNOWN)") })
        ResponsiveActionRow {
            Button(
                onClick = {
                    val prin = if (newPrincipalInput.isBlank()) null else DealerLedger.parseMajorToMinor(newPrincipalInput)
                    statusMsg = runCatching {
                        val id = "exp_${System.currentTimeMillis()}"
                        repo.recordExposure(
                            CreditExposureRecord(
                                id = id, partyId = partyId, kind = newKind, principalMinor = prin,
                                currency = currency, issuedDateIso = newIssuedDate.trim(),
                                dueDateIso = newDueDate.trim().takeIf { it.isNotBlank() },
                            ),
                        )
                        refreshKey++
                        "Recorded $newKind $id."
                    }.getOrElse { "Rejected: ${it.message}" }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel("Record Exposure") }
            OutlinedButton(
                onClick = {
                    runCatching {
                        val mid = "memo_demo_${System.currentTimeMillis()}"
                        repo.recordExposure(CreditExposureRecord(mid, partyId, kind = ExposureKind.MEMO, principalMinor = 200_000L, currency = CurrencySpec.USD, issuedDateIso = "2026-12-01", dueDateIso = null))
                        refreshKey++
                        statusMsg = "Loaded synthetic $2,000.00 open memo ($mid) for partial conversion demo."
                    }.onFailure { statusMsg = it.message }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel("Load Synthetic Memo") }
        }

        exposures.forEach { e ->
            val rem = e.outstandingAsOf(asOfDate)
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${e.kind.name} ${e.id} [${e.status.name}] · v${e.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Principal: ${e.principalMinor?.let { e.currency.formatMinor(it) } ?: "UNKNOWN"} | As-Of Balance: ${rem?.let { e.currency.formatMinor(it) } ?: "UNKNOWN"} | Due: ${e.dueDateIso ?: "UNKNOWN"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (e.kind == ExposureKind.MEMO && (e.status == ExposureStatus.MEMO_OPEN || e.status == ExposureStatus.MEMO_PARTIALLY_CONVERTED)) {
                        OutlinedTextField(partialConvertInput, { partialConvertInput = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Partial Convert Amount (blank = full remaining)") })
                        OutlinedButton(onClick = {
                            val amt = if (partialConvertInput.isBlank()) null else DealerLedger.parseMajorToMinor(partialConvertInput)
                            statusMsg = runCatching {
                                val invId = "inv_${System.currentTimeMillis()}"
                                repo.convertMemoToInvoiceAtomic(e.id, invId, asOfDate, null, "op_$invId", e.version, amt)
                                refreshKey++
                                "Atomically converted memo ${e.id} -> invoice $invId (zero double-counting)."
                            }.getOrElse { "Conversion blocked: ${it.message}" }
                        }) { NoWrapLabel("Convert Memo -> Invoice") }
                    }
                }
            }
        }
    }
}
