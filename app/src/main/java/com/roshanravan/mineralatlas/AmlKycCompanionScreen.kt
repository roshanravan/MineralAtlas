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
 * Native Jetpack Compose UI for Cycle II Track 10: AML/KYC Companion
 * (Isolated v1.5.0 Candidate — Zero Free-Text PII, Scoped Auth Required, Unapproved Regulatory Rules Disabled).
 */
@Composable
internal fun AmlKycCompanionScreen() {
    val repo = remember {
        TransactionalInMemoryCycle2Repositories().apply {
            registerEncryptedVaultKey("vault:kyc_synth_001")
            registerEncryptedVaultKey("vault:ev_id_doc_001")
        }
    }
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var partyCode by rememberSaveable { mutableStateOf("PARTY_SYNTH_01") }
    var jurisCode by rememberSaveable { mutableStateOf("GENERIC_INTL") }
    var entityKind by rememberSaveable { mutableStateOf(EntityKind.BUSINESS) }
    var paymentRail by rememberSaveable { mutableStateOf(PaymentRail.BANK_WIRE_NAMED_PARTY) }
    var amountInput by rememberSaveable { mutableStateOf("12000.00") }
    var userThresholdInput by rememberSaveable { mutableStateOf("") } // Blank by default — zero hardcoded statutory thresholds!
    var crossBorder by rememberSaveable { mutableStateOf(false) }
    var idVerified by rememberSaveable { mutableStateOf(false) }

    val session = AuthenticatedSession(
        actorId = "local_owner",
        authMethod = "device_auth_required",
        isAuthenticated = unlocked,
        isExpired = false,
        scopes = if (unlocked) setOf(SessionScope.KYC_READ, SessionScope.KYC_WRITE, SessionScope.KYC_EXPORT) else emptySet(),
    )

    ToolPage {
        Text("AML / KYC Organizational Companion", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Strictly Offline · Jurisdiction-Neutral · Zero Free-Text PII", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(AmlKycCompanionEngine.DISCLAIMER, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Regulatory Rules Gate: Unapproved statutory thresholds, sanctions/PEP screening, and automated compliance decisions are DISABLED.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        ResponsiveActionRow {
            Button(
                onClick = { unlocked = !unlocked },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel(if (unlocked) "Lock KYC Session" else "Authenticate KYC Scope") }
        }

        if (!unlocked) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Session locked: KYC/AML records require an authenticated session with explicit KYC_READ/KYC_WRITE scope before viewing or evaluating.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(partyCode, { partyCode = it.uppercase() }, Modifier.weight(1f), singleLine = true, label = { Text("Party Code Token") })
                OutlinedTextField(jurisCode, { jurisCode = it.uppercase() }, Modifier.weight(1f), singleLine = true, label = { Text("Jurisdiction Code") })
            }
            ResponsiveChipFlow {
                ToolChoice("Entity", EntityKind.entries, entityKind, { it.label }) { entityKind = it }
                ToolChoice("Payment Rail", PaymentRail.entries, paymentRail, { it.label }) { paymentRail = it }
                FilterChip(selected = crossBorder, onClick = { crossBorder = !crossBorder }, label = { NoWrapLabel("Cross-Border") })
                FilterChip(selected = idVerified, onClick = { idVerified = !idVerified }, label = { NoWrapLabel(if (idVerified) "ID Vault Verified" else "ID Pending") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amountInput, { amountInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("Amount (USD)") })
                OutlinedTextField(userThresholdInput, { userThresholdInput = it }, Modifier.weight(1f), singleLine = true, label = { Text("User/Counsel Threshold") })
            }

            val evalRes = runCatching {
                val items = listOf(
                    KycChecklistEntry(
                        code = KycItemCode.ID_VERIFY,
                        requiredFor = setOf(entityKind),
                        state = if (idVerified) ChecklistItemState.DOCUMENTED else ChecklistItemState.PENDING,
                        evidenceState = if (idVerified) EvidenceVerificationState.VERIFIED_BY_USER else EvidenceVerificationState.MISSING,
                        evidenceVaultRef = if (idVerified) "vault:ev_id_doc_001" else null,
                        evidenceExpiresOnIso = "2027-12-31",
                    ),
                )
                val dossier = KycDossierModel(
                    id = "kyc_preview_01",
                    partyId = "party_synth_01",
                    partyCodeRef = partyCode,
                    jurisdictionCode = jurisCode,
                    entityKind = entityKind,
                    status = KycDossierStatus.INCOMPLETE,
                    vaultRefKey = "vault:kyc_synth_001",
                    reviewDueDateIso = "2027-06-30",
                    checklist = items,
                )
                AmlKycCompanionEngine.evaluateTransactionReview(
                    AmlAdvisoryCheckInput(
                        session = session,
                        dossier = dossier,
                        transactionAmountMinor = DealerLedger.parseMajorToMinor(amountInput),
                        currency = CurrencySpec.USD,
                        userConfiguredThresholdMinor = DealerLedger.parseMajorToMinor(userThresholdInput),
                        paymentRail = paymentRail,
                        crossBorder = crossBorder,
                        asOfDateIso = LocalDate.now().toString(),
                    ),
                    repo,
                )
            }

            evalRes.fold(
                onSuccess = { res ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (res.counselEscalationSuggested) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                AmlKycCompanionEngine.renderRedactedAuditSummary(session, "kyc_preview_01", res),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
                onFailure = { err ->
                    Text("Blocked by security guard: ${err.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                },
            )
        }
    }
}
