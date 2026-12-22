package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.cycle2.*

/**
 * Native Jetpack Compose UI for Cycle II Track 9: Brokerage & Trade Contract
 * (Isolated v1.5.0 Integration Candidate — Synthetic Data Only, Non-Legal Operational Draft).
 */
@Composable
internal fun BrokerageContractScreen() {
    var itemTitle by rememberSaveable { mutableStateOf("Synthetic 3.20 ct Cushion Sapphire") }
    var sellerLabel by rememberSaveable { mutableStateOf("Synthetic Seller LLC") }
    var buyerLabel by rememberSaveable { mutableStateOf("Synthetic Buyer Corp") }
    var currencyCode by rememberSaveable { mutableStateOf("USD") }
    var grossInput by rememberSaveable { mutableStateOf("20000.00") }
    var scheduleMode by rememberSaveable { mutableStateOf("Progressive") } // Flat | Progressive | WholeAmount
    var flatRatePct by rememberSaveable { mutableStateOf("5.00") }
    var payer by rememberSaveable { mutableStateOf(CommissionPayer.SELLER) }
    var sellerExpInput by rememberSaveable { mutableStateOf("0.00") }
    var splitsCsv by rememberSaveable { mutableStateOf("30,30,30,10") }
    var includeInternalSplits by rememberSaveable { mutableStateOf(false) }

    val currency = remember(currencyCode) { CurrencySpec.forCode(currencyCode) }
    val computed = remember(itemTitle, sellerLabel, buyerLabel, currency, grossInput, scheduleMode, flatRatePct, payer, sellerExpInput, splitsCsv) {
        runCatching {
            val gross = DealerLedger.parseMajorToMinor(grossInput) ?: 0L
            val sExp = DealerLedger.parseMajorToMinor(sellerExpInput) ?: 0L
            val brackets = listOf(
                CommissionTierBracket(10_000_00L, 1000),
                CommissionTierBracket(null, 500),
            )
            val sched: CommissionSchedule = when (scheduleMode) {
                "Progressive" -> CommissionSchedule.Progressive(brackets)
                "WholeAmount" -> CommissionSchedule.WholeAmount(brackets)
                else -> CommissionSchedule.Flat(((flatRatePct.toDoubleOrNull() ?: 0.0) * 100.0).toInt().coerceIn(0, 10_000))
            }
            val splitShares = splitsCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() }.mapIndexed { idx, pct ->
                BrokerSplitShare("bk_${idx + 1}", "Broker #${idx + 1}", (pct * 100.0).toInt())
            }
            val deal = BrokerageDealInput(
                dealId = "deal_preview_01",
                itemTitle = itemTitle,
                dealType = DealType.BROKERAGE_MANDATE,
                sellerPartyId = "p_seller",
                sellerLabel = sellerLabel,
                buyerPartyId = "p_buyer",
                buyerLabel = buyerLabel,
                grossMinor = gross,
                currency = currency,
                schedule = sched,
                commissionPayer = payer,
                sellerExpensesMinor = sExp,
                splits = splitShares,
            )
            deal to BrokerageContractEngine.computeDeal(deal)
        }
    }

    ToolPage {
        Text("Brokerage & Trade Contract Worksheet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Operational Worksheet Only — NOT a Legal Contract", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(BrokerageContractEngine.NON_LEGAL_DISCLAIMER, style = MaterialTheme.typography.bodySmall)
            }
        }

        OutlinedTextField(itemTitle, { itemTitle = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Item Description (Synthetic)") })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(sellerLabel, { sellerLabel = it }, Modifier.weight(1f), singleLine = true, label = { Text("Seller") })
            OutlinedTextField(buyerLabel, { buyerLabel = it }, Modifier.weight(1f), singleLine = true, label = { Text("Buyer") })
        }
        ResponsiveChipFlow {
            ToolChoice("Schedule", listOf("Flat", "Progressive", "WholeAmount"), scheduleMode, { it }) { scheduleMode = it }
            ToolChoice("Payer", CommissionPayer.entries, payer, { it.label }) { payer = it }
            ToolChoice("Currency", listOf("USD", "EUR", "GBP", "JPY", "BHD"), currencyCode, { it }) { currencyCode = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(grossInput, { grossInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("Gross Price ($currencyCode)") })
            if (scheduleMode == "Flat") {
                OutlinedTextField(flatRatePct, { flatRatePct = it }, Modifier.weight(1f), singleLine = true, label = { Text("Commission %") })
            } else {
                OutlinedTextField(sellerExpInput, { sellerExpInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("Seller Expenses") })
            }
        }
        if (scheduleMode == "Flat") {
            OutlinedTextField(sellerExpInput, { sellerExpInput = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Seller Expenses ($currencyCode)") })
        }
        OutlinedTextField(splitsCsv, { splitsCsv = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Broker Splits % (Largest-Remainder, must sum to 100)") })

        ResponsiveChipFlow {
            FilterChip(
                selected = includeInternalSplits,
                onClick = { includeInternalSplits = !includeInternalSplits },
                label = { NoWrapLabel(if (includeInternalSplits) "Internal View (Shows Splits)" else "Client View (Redacts Splits)") },
            )
            AssistChip(
                onClick = { scheduleMode = "Flat"; grossInput = "0.02"; flatRatePct = "100"; splitsCsv = "30,30,30,10"; includeInternalSplits = true },
                label = { NoWrapLabel("Test 2¢ 30/30/30/10%") },
            )
        }

        computed.fold(
            onSuccess = { (deal, res) ->
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (res.sellerHasDeficitBalance || !res.allocationComplete) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Commission: ${res.currency.formatMinor(res.totalCommissionMinor)} | Allocation Complete: ${res.allocationComplete}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val summaryText = BrokerageContractEngine.renderDealSummary(deal, res, includeInternalBrokerSplits = includeInternalSplits)
                        Text(summaryText, style = MaterialTheme.typography.bodySmall)
                        CopyValue(
                            summaryText,
                            if (includeInternalSplits) "Copy Internal Summary" else "Copy Client Summary",
                        )
                    }
                }
            },
            onFailure = { err ->
                Text("Validation blocked: ${err.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            },
        )
    }
}
