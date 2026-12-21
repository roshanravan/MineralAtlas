package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.ColoredStoneValuationLedgerPanel
import java.time.Instant

/**
 * Unified Inventory, Memo, Consignment, Ownership & Custody Workbench (Production020 Track F).
 *
 * Built directly on top of the Shared Jewelry Record (`ProfessionalRecordStore`) and
 * `DealerLedger` (exact integer minor currency units + milli-carats, atomic C10 allocation,
 * unknown-weight gating, ownership != custody separation, and reconciled settlement closure).
 */
@Composable
internal fun DealerWorkbenchScreen() {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0=Inventory, 1=Memo/Consign, 2=Ownership/Custody, 3=Audit
    var refreshKey by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val dossiers = remember(refreshKey) { ProfessionalRecordStore.loadAllDossiers(context) }
    val inventory = remember(refreshKey) { ProfessionalRecordStore.listInventory(context) }
    val parties = remember(refreshKey) { ProfessionalRecordStore.listParties(context) }
    val trades = remember(refreshKey) { ProfessionalRecordStore.listTrades(context) }
    val ownerships = remember(refreshKey) { ProfessionalRecordStore.listOwnership(context) }
    val custodies = remember(refreshKey) { ProfessionalRecordStore.listCustody(context) }
    val history = remember(refreshKey) { ProfessionalRecordStore.listHistoryEvents(context, limit = 40) }

    // Inventory form state
    var invItemIdx by rememberSaveable { mutableIntStateOf(0) }
    var invSku by rememberSaveable { mutableStateOf("") }
    var invQty by rememberSaveable { mutableStateOf("1") }
    var invWeightCt by rememberSaveable { mutableStateOf("") }

    // Trade creation state
    var tradeKind by rememberSaveable { mutableStateOf("memo") }
    var tradeDir by rememberSaveable { mutableStateOf("outgoing") }
    var partyNameInput by rememberSaveable { mutableStateOf("") }
    var tradeDueDate by rememberSaveable { mutableStateOf("") }
    var tradeCommissionPct by rememberSaveable { mutableStateOf("15") }
    var tradeCurrency by rememberSaveable { mutableStateOf("USD") }
    var tradeQty by rememberSaveable { mutableStateOf("1") }
    var tradeWeightCt by rememberSaveable { mutableStateOf("") }
    var tradeAgreedMajor by rememberSaveable { mutableStateOf("") }
    var tradeSaleAuthorized by rememberSaveable { mutableStateOf(false) }

    // Ownership/Custody state
    var ownPartyName by rememberSaveable { mutableStateOf("") }
    var ownSharePct by rememberSaveable { mutableStateOf("100") }
    var ownFrom by rememberSaveable { mutableStateOf(Instant.now().toString().take(10)) }
    var custLocation by rememberSaveable { mutableStateOf("Main Safe") }
    var custState by rememberSaveable { mutableStateOf("in_house") }

    // Disposition dialog state
    var activeLineForDisp by remember { mutableStateOf<TradeLineRecord?>(null) }
    var dispKind by remember { mutableStateOf(DealerLedger.Kind.RETURN) }
    var dispQty by remember { mutableStateOf("1") }
    var dispWeightCt by remember { mutableStateOf("") }
    var dispPriceMajor by remember { mutableStateOf("") }

    // Settlement dialog state
    var activeTradeForSettle by remember { mutableStateOf<TradeRecord?>(null) }
    var settleKind by remember { mutableStateOf(DealerLedger.SettlementKind.PAYMENT) }
    var settleAmountMajor by remember { mutableStateOf("") }
    var settleNote by remember { mutableStateOf("") }

    ToolPage {
        Text("Dealer Inventory, Memo & Consignment Workbench", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Operational Ledger — Not a Legal Agreement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Uses exact integer minor currency units and milli-carats with atomic stock allocation (C10). Unknown-weight parcels require manual weight entry before outgoing allocation. Consult legal counsel for binding memo/consignment contracts.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        statusBanner?.let { msg ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        ResponsiveChipFlow {
            listOf(
                "Inventory (${inventory.size})",
                "Memos & Consign (${trades.size})",
                "Ownership & Custody",
                "Audit (${history.size})",
                "Colored Stone Ledger",
            ).forEachIndexed { i, title ->
                FilterChip(selected = tab == i, onClick = { tab = i }, label = { NoWrapLabel(title) })
            }
        }

        if (tab == 4) {
            ColoredStoneValuationLedgerPanel(
                selectedDossier = dossiers.getOrNull(invItemIdx.coerceIn(0, (dossiers.size - 1).coerceAtLeast(0))),
                onStatusMessage = { msg ->
                    statusBanner = msg
                    refreshKey++
                },
            )
        } else if (dossiers.isEmpty()) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No Shared Jewelry Records Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Inventory, memo, consignment, ownership, and custody all link to Shared Jewelry Records. Create a record in Examination Workbench or create a sample stock item below.", style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            val quick = ExaminationDossier(
                                id = "item_${System.currentTimeMillis()}",
                                inventoryRef = "SKU-${(1000..9999).random()}",
                                itemTitle = "Sample Jewelry / Parcel Item",
                                objectCategory = "Loose Gemstone",
                            )
                            ProfessionalRecordStore.saveDossier(context, quick)
                            refreshKey++
                            statusBanner = "Created Shared Record '${quick.itemTitle}'."
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Create Shared Item Record") }
                }
            }
        } else {
            val safeIdx = invItemIdx.coerceIn(0, dossiers.lastIndex)
            val selectedDossier = dossiers[safeIdx]

            if (tab != 3) {
                ToolChoice(
                    label = "Shared Item",
                    options = dossiers.indices.toList(),
                    selected = safeIdx,
                    display = { i -> dossiers[i].itemTitle.ifBlank { dossiers[i].inventoryRef.ifBlank { dossiers[i].id } } },
                ) { invItemIdx = it }
            }

            when (tab) {
                0 -> {
                    Text("Register / Update Inventory Stock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(invSku, { invSku = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("SKU / Stock Code (optional, unique)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(invQty, { invQty = it }, Modifier.weight(1f), singleLine = true, label = { Text("Quantity (integer)") })
                        OutlinedTextField(invWeightCt, { invWeightCt = it }, Modifier.weight(1f), singleLine = true, label = { Text("Total Weight (ct, optional)") })
                    }
                    Button(
                        onClick = {
                            val q = invQty.trim().toLongOrNull()
                            val mct = DealerLedger.parseCaratsToMilliCt(invWeightCt)
                            if (q == null || q < 0) {
                                statusBanner = "Quantity must be a non-negative integer."
                            } else {
                                statusBanner = runCatching {
                                    ProfessionalRecordStore.upsertInventory(context, selectedDossier.id, invSku.takeIf { it.isNotBlank() }, q, mct)
                                    refreshKey++
                                    "Updated inventory for '${selectedDossier.itemTitle.ifBlank { selectedDossier.id }}' (qty=$q, weight=${mct?.let { "${it / 1000.0} ct" } ?: "unknown — manual gate"})."
                                }.getOrElse { "Inventory error: ${it.message}" }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Save Inventory Stock") }

                    Text("Tracked Inventory (${inventory.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    inventory.forEach { inv ->
                        val remQty = (inv.quantity ?: 0L) - inv.committedQty
                        val remMct = inv.weightMilliCt?.let { it - inv.committedMilliCt }
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${inv.itemTitle} ${inv.sku?.let { "· SKU $it" } ?: ""}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Total: ${inv.quantity ?: "?"} pcs (${inv.weightMilliCt?.let { DealerLedger.Parcel(inv.quantity ?: 1, it).formattedCarats() } ?: "Weight Unknown — Manual Gate"})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    "Committed Out: ${inv.committedQty} pcs | Remaining Available: $remQty pcs" +
                                        (remMct?.let { " (${String.format("%.3f", it / 1000.0)} ct)" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                1 -> {
                    Text("Create Memo or Consignment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    ResponsiveChipFlow {
                        ToolChoice("Type", listOf("memo", "consignment"), tradeKind, { it.replaceFirstChar { c -> c.uppercase() } }) { tradeKind = it }
                        ToolChoice("Direction", listOf("outgoing", "incoming"), tradeDir, { it.replaceFirstChar { c -> c.uppercase() } }) { tradeDir = it }
                        FilterChip(
                            selected = tradeSaleAuthorized,
                            onClick = { tradeSaleAuthorized = !tradeSaleAuthorized },
                            label = { NoWrapLabel(if (tradeSaleAuthorized) "Sale Authorized" else "Exam Only (No Sale)") },
                        )
                    }
                    OutlinedTextField(partyNameInput, { partyNameInput = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Counterparty Name (e.g., Fictitious Dealer)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tradeQty, { tradeQty = it }, Modifier.weight(1f), singleLine = true, label = { Text("Qty (pcs)") })
                        OutlinedTextField(tradeWeightCt, { tradeWeightCt = it }, Modifier.weight(1f), singleLine = true, label = { Text("Weight (ct)") })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tradeAgreedMajor, { tradeAgreedMajor = it }, Modifier.weight(1f), singleLine = true, label = { Text("Agreed Amount ($tradeCurrency)") })
                        OutlinedTextField(tradeCommissionPct, { tradeCommissionPct = it }, Modifier.weight(1f), singleLine = true, label = { Text("Commission %") })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tradeCurrency, { tradeCurrency = it.uppercase().take(3) }, Modifier.weight(1f), singleLine = true, label = { Text("Currency (ISO)") })
                        OutlinedTextField(tradeDueDate, { tradeDueDate = it }, Modifier.weight(1f), singleLine = true, label = { Text("Due Date (YYYY-MM-DD)") })
                    }
                    Button(
                        onClick = {
                            val qty = tradeQty.trim().toLongOrNull() ?: 0L
                            val mct = DealerLedger.parseCaratsToMilliCt(tradeWeightCt)
                            val agreedMinor = DealerLedger.parseMajorToMinor(tradeAgreedMajor)
                            val commBp = ((tradeCommissionPct.trim().toDoubleOrNull() ?: 0.0) * 100.0).toInt().coerceIn(0, 10_000)
                            val partyName = partyNameInput.trim()
                            if (partyName.isEmpty() || qty <= 0) {
                                statusBanner = "Enter a counterparty name and positive integer quantity."
                            } else {
                                statusBanner = runCatching {
                                    val pid = "party_${partyName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                    ProfessionalRecordStore.upsertParty(context, pid, partyName)
                                    val tid = "tr_${System.currentTimeMillis()}"
                                    ProfessionalRecordStore.createTradeWithLine(
                                        context = context,
                                        tradeId = tid,
                                        kind = tradeKind,
                                        direction = tradeDir,
                                        partyId = pid,
                                        dueDate = tradeDueDate.takeIf { it.isNotBlank() },
                                        commissionBp = commBp,
                                        currency = tradeCurrency.ifBlank { "USD" },
                                        lineId = "ln_${System.currentTimeMillis()}",
                                        itemId = selectedDossier.id,
                                        qty = qty,
                                        weightMilliCt = mct,
                                        saleAuthorized = tradeSaleAuthorized,
                                        agreedMinor = agreedMinor,
                                    )
                                    refreshKey++
                                    "Created $tradeDir $tradeKind $tid with $partyName."
                                }.getOrElse { "Blocked: ${it.message}" }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Create Trade") }

                    Text("Active & Historical Trades (${trades.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    trades.forEach { t ->
                        val grossSales = t.lines.flatMap { it.dispositions }.filter { it.kind == DealerLedger.Kind.SALE }.sumOf { it.salePriceMinor ?: 0L }
                        val summary = DealerLedger.summarizeSettlement(grossSales, t.commissionBp, t.settlements, t.currency)
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${t.direction.uppercase()} ${t.kind.uppercase()} · ${t.partyName} [${t.status.uppercase()}]", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Commission: ${t.commissionBp / 100.0}% | Gross Sales: ${DealerLedger.formatMinor(summary.grossSalesMinor, t.currency)} | Net Due: ${DealerLedger.formatMinor(summary.netProceedsDueMinor, t.currency)} | Balance: ${DealerLedger.formatMinor(summary.balanceRemainingMinor, t.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                t.lines.forEach { l ->
                                    val usedQty = l.dispositions.sumOf { it.parcel.quantity }
                                    val usedMct = l.dispositions.sumOf { it.parcel.milliCt }
                                    val remQty = l.qty - usedQty
                                    val remMct = l.weightMilliCt?.let { it - usedMct }
                                    Text(
                                        "• ${l.itemTitle}: ${l.qty} pcs (${l.weightMilliCt?.let { "${it / 1000.0} ct" } ?: "?"}) | Rem: $remQty pcs${remMct?.let { " / ${it / 1000.0} ct" } ?: ""} | Sale: ${if (l.saleAuthorized) "Authorized" else "Not Authorized"}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    if (t.status == "open" && remQty > 0) {
                                        ResponsiveActionRow {
                                            OutlinedButton(onClick = {
                                                activeLineForDisp = l
                                                dispKind = DealerLedger.Kind.RETURN
                                                dispQty = remQty.toString()
                                                dispWeightCt = remMct?.let { String.format("%.3f", it / 1000.0) } ?: ""
                                                dispPriceMajor = ""
                                            }) { NoWrapLabel("Partial Return") }
                                            OutlinedButton(onClick = {
                                                activeLineForDisp = l
                                                dispKind = DealerLedger.Kind.SALE
                                                dispQty = "1"
                                                dispWeightCt = remMct?.let { String.format("%.3f", it / 1000.0) } ?: ""
                                                dispPriceMajor = ""
                                            }) { NoWrapLabel("Record Sale") }
                                        }
                                    }
                                }
                                if (t.status == "open") {
                                    ResponsiveActionRow {
                                        OutlinedButton(onClick = { activeTradeForSettle = t; settleAmountMajor = ""; settleNote = "" }) {
                                            NoWrapLabel("Add Settlement")
                                        }
                                        Button(onClick = {
                                            statusBanner = runCatching {
                                                ProfessionalRecordStore.settleTrade(context, t.id)
                                                refreshKey++
                                                "Trade ${t.id} reconciled & settled."
                                            }.getOrElse { "Cannot settle trade yet: ${it.message}" }
                                        }) { NoWrapLabel("Close / Settle Trade") }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text("Ownership (Separate from Physical Custody)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(ownPartyName, { ownPartyName = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Owner / Party Name") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ownSharePct, { ownSharePct = it }, Modifier.weight(1f), singleLine = true, label = { Text("Share % (0.01–100)") })
                        OutlinedTextField(ownFrom, { ownFrom = it }, Modifier.weight(1f), singleLine = true, label = { Text("Effective From") })
                    }
                    Button(
                        onClick = {
                            val name = ownPartyName.trim()
                            val bp = ((ownSharePct.trim().toDoubleOrNull() ?: 0.0) * 100.0).toInt()
                            if (name.isEmpty() || bp !in 1..10_000) {
                                statusBanner = "Enter party name and valid share (0.01%–100%)."
                            } else {
                                statusBanner = runCatching {
                                    val pid = "party_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                    ProfessionalRecordStore.upsertParty(context, pid, name)
                                    ProfessionalRecordStore.recordOwnership(context, "own_${System.currentTimeMillis()}", selectedDossier.id, pid, bp, ownFrom.ifBlank { Instant.now().toString().take(10) })
                                    refreshKey++
                                    "Recorded ${bp / 100.0}% ownership share for $name."
                                }.getOrElse { "Ownership conflict rejected: ${it.message}" }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Record Ownership Share") }

                    Text("Append Physical Custody Event", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    ResponsiveChipFlow {
                        ToolChoice("Custody State", listOf("in_house", "memo_in", "memo_out", "consign_in", "consign_out", "exam", "lab", "repair", "exhibition"), custState, { it }) { custState = it }
                    }
                    OutlinedTextField(custLocation, { custLocation = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Location / Vault / Lab") })
                    Button(
                        onClick = {
                            val holder = ownPartyName.trim().ifBlank { parties.firstOrNull()?.name ?: "House Vault" }
                            statusBanner = runCatching {
                                val pid = "party_${holder.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                ProfessionalRecordStore.upsertParty(context, pid, holder)
                                ProfessionalRecordStore.recordCustody(context, "cust_${System.currentTimeMillis()}", selectedDossier.id, pid, custLocation, custState)
                                refreshKey++
                                "Appended immutable custody event ($custState at $custLocation)."
                            }.getOrElse { "Custody error: ${it.message}" }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Append Custody Event") }

                    Text("Ownership Ledger (${ownerships.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ownerships.take(15).forEach { o ->
                        Text("• ${o.partyName}: ${o.shareBp / 100.0}% of ${o.itemId} (${o.effectiveFrom}..${o.effectiveTo ?: "open"})", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Custody Trail (${custodies.size}, Append-Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    custodies.take(15).forEach { c ->
                        Text("• [${c.state}] ${c.partyName} @ ${c.location} (${c.eventAt.take(16)})", style = MaterialTheme.typography.bodySmall)
                    }
                }

                else -> {
                    Text("Append-Only Professional Audit Trail (${history.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    history.forEach { ev ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text("[${ev.domain}] ${ev.action} · ${ev.at.take(19)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(ev.summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    activeLineForDisp?.let { line ->
        AlertDialog(
            onDismissRequest = { activeLineForDisp = null },
            title = { Text("Record ${dispKind.name} Disposition") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Item: ${line.itemTitle} (Sale authorized: ${line.saleAuthorized})", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(dispQty, { dispQty = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Quantity (pcs)") })
                    OutlinedTextField(dispWeightCt, { dispWeightCt = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Weight (ct)") })
                    if (dispKind == DealerLedger.Kind.SALE) {
                        OutlinedTextField(dispPriceMajor, { dispPriceMajor = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Realized Sale Price (major units)") })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val q = dispQty.trim().toLongOrNull() ?: 0L
                    val mct = DealerLedger.parseCaratsToMilliCt(dispWeightCt)
                    val saleMinor = if (dispKind == DealerLedger.Kind.SALE) DealerLedger.parseMajorToMinor(dispPriceMajor) else null
                    statusBanner = runCatching {
                        ProfessionalRecordStore.recordDisposition(context, "disp_${System.currentTimeMillis()}", line.id, dispKind, q, mct, saleMinor)
                        refreshKey++
                        "Recorded ${dispKind.name} of $q pcs."
                    }.getOrElse { "Disposition rejected by ledger invariant: ${it.message}" }
                    activeLineForDisp = null
                }) { NoWrapLabel("Confirm") }
            },
            dismissButton = { TextButton(onClick = { activeLineForDisp = null }) { NoWrapLabel("Cancel") } },
        )
    }

    activeTradeForSettle?.let { trade ->
        AlertDialog(
            onDismissRequest = { activeTradeForSettle = null },
            title = { Text("Record Settlement Entry (${trade.currency})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolChoice("Kind", DealerLedger.SettlementKind.entries, settleKind, { it.label }) { settleKind = it }
                    OutlinedTextField(settleAmountMajor, { settleAmountMajor = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Amount (${trade.currency})") })
                    OutlinedTextField(settleNote, { settleNote = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Reference / Note") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val minor = DealerLedger.parseMajorToMinor(settleAmountMajor)
                    if (minor == null) {
                        statusBanner = "Enter a valid non-negative monetary amount."
                    } else {
                        statusBanner = runCatching {
                            ProfessionalRecordStore.recordSettlement(
                                context,
                                DealerLedger.SettlementEntry(
                                    id = "set_${System.currentTimeMillis()}",
                                    tradeId = trade.id,
                                    kind = settleKind,
                                    amountMinor = minor,
                                    currency = trade.currency,
                                    occurredAt = Instant.now().toString(),
                                    note = settleNote,
                                ),
                            )
                            refreshKey++
                            "Recorded ${settleKind.label}: ${DealerLedger.formatMinor(minor, trade.currency)}."
                        }.getOrElse { "Settlement error: ${it.message}" }
                    }
                    activeTradeForSettle = null
                }) { NoWrapLabel("Save") }
            },
            dismissButton = { TextButton(onClick = { activeTradeForSettle = null }) { NoWrapLabel("Cancel") } },
        )
    }
}
