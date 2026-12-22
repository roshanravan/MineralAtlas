package com.roshanravan.mineralatlas

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.cycle2.*
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

private data class EditableTenderLeg(
    val id: String,
    val rail: PaymentRail,
    val amountInput: String,
    val railThresholdInput: String,
)

private data class EditableChecklistRow(
    val code: KycItemCode,
    val required: Boolean,
    val state: AmlDocItemState,
    val vaultRef: String,
    val expiresOnIso: String,
    val waiverReasonCode: String,
)

/**
 * Native Jetpack Compose UI for MineralAtlas v1.8.0 AML / KYC Companion v2
 * (Offline Dealer Compliance Workbench — Strict Zero-PII, Zero Hardcoded Statutory Thresholds,
 * Scenario Checklist Hard-Lock, Split-Tender + User-Defined Rolling Window, Immutable SQLite v4
 * Snapshots with Expiry Staleness Alerts, Sensitive Clipboard Audit Snippet, Reviewed PDF/JSON
 * Export, and Dealer-Branded Blank PDF Form Generator).
 */
@Composable
internal fun AmlKycCompanionScreen(initialQuery: String = "") {
    val context = LocalContext.current
    val initialTab = remember(initialQuery) {
        when {
            initialQuery.contains("forms", ignoreCase = true) ||
                initialQuery.contains("dealer", ignoreCase = true) -> 2
            initialQuery.contains("snapshot", ignoreCase = true) ||
                initialQuery.contains("history", ignoreCase = true) -> 1
            else -> 0
        }
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }

    // Authenticated session scope state
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var sessionId by rememberSaveable { mutableStateOf("sess_${UUID.randomUUID().toString().take(8)}") }

    // Core non-PII transaction state
    var profile by rememberSaveable { mutableStateOf(AmlTransactionProfile.B2B_DOMESTIC) }
    var partyCode by rememberSaveable { mutableStateOf("PARTY_SYNTH_01") }
    var jurisCode by rememberSaveable { mutableStateOf("GENERIC_INTL") }
    var currencyCode by rememberSaveable { mutableStateOf("USD") }
    var overallThresholdInput by rememberSaveable { mutableStateOf("") } // Blank by default — zero hardcoded statutory thresholds!
    var dossierStatus by rememberSaveable { mutableStateOf(KycDossierStatus.INCOMPLETE) }
    var statusNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var statusError by rememberSaveable { mutableStateOf<String?>(null) }

    // Dynamic scenario checklist rows
    var checklistRows by remember {
        mutableStateOf(
            AmlKycCompanionEngine.defaultScenarioChecklist(AmlTransactionProfile.B2B_DOMESTIC).map { item ->
                EditableChecklistRow(
                    code = item.code,
                    required = item.required,
                    state = item.state,
                    vaultRef = "",
                    expiresOnIso = "",
                    waiverReasonCode = "",
                )
            }
        )
    }

    // Split-tender / multi-rail rows
    var tenderLegs by remember {
        mutableStateOf(
            listOf(
                EditableTenderLeg(
                    id = "leg_1",
                    rail = PaymentRail.BANK_WIRE_NAMED_PARTY,
                    amountInput = "12000.00",
                    railThresholdInput = "",
                )
            )
        )
    }

    // User-defined rolling window configuration (persisted in SQLite v4 aml_rolling_window_config)
    var rollingEnabled by rememberSaveable { mutableStateOf(false) }
    var rollingDaysInput by rememberSaveable { mutableStateOf("30") }
    var rollingThresholdInput by rememberSaveable { mutableStateOf("") }

    // Dealer profile (dealer's own business info ONLY — zero buyer PII)
    var dealerCompany by rememberSaveable { mutableStateOf("") }
    var dealerAddress by rememberSaveable { mutableStateOf("") }
    var dealerContact by rememberSaveable { mutableStateOf("") }
    var dealerMembership by rememberSaveable { mutableStateOf("") }
    var dealerOfficer by rememberSaveable { mutableStateOf("") }
    var dealerArbitration by rememberSaveable { mutableStateOf("") }

    // Persisted immutable snapshots from SQLite v4
    var savedSnapshots by remember { mutableStateOf<List<AmlComplianceSnapshot>>(emptyList()) }
    var snapshotPartyFilter by rememberSaveable { mutableStateOf("") }

    fun reloadFromSqlite() {
        runCatching {
            savedSnapshots = Cycle2SqliteStore.listComplianceSnapshots(context)
            val dp = Cycle2SqliteStore.loadDealerProfile(context)
            if (dealerCompany.isBlank() && dp.companyName.isNotBlank()) dealerCompany = dp.companyName
            if (dealerAddress.isBlank() && dp.businessAddress.isNotBlank()) dealerAddress = dp.businessAddress
            if (dealerContact.isBlank() && dp.phoneEmail.isNotBlank()) dealerContact = dp.phoneEmail
            if (dealerMembership.isBlank() && dp.tradeMembership.isNotBlank()) dealerMembership = dp.tradeMembership
            if (dealerOfficer.isBlank() && dp.complianceOfficerName.isNotBlank()) dealerOfficer = dp.complianceOfficerName
            if (dealerArbitration.isBlank() && dp.arbitrationClause.isNotBlank()) dealerArbitration = dp.arbitrationClause
            val rw = Cycle2SqliteStore.loadRollingWindowConfig(context, currencyCode)
            rollingEnabled = rw.enabled
            rw.windowDays?.let { rollingDaysInput = it.toString() }
            rw.cumulativeThresholdMinor?.let {
                val c = currencySpecFor(currencyCode)
                rollingThresholdInput = formatMinorDecimal(it, c.minorDigits)
            }
        }
    }

    LaunchedEffect(Unit) { reloadFromSqlite() }

    val activeSession = AuthenticatedSession(
        actorId = "local_owner",
        authMethod = "device_auth_required",
        isAuthenticated = unlocked,
        isExpired = false,
        scopes = if (unlocked) setOf(SessionScope.KYC_READ, SessionScope.KYC_WRITE, SessionScope.KYC_EXPORT) else emptySet(),
    )

    val todayIso = remember { LocalDate.now().toString() }
    val currencySpec = remember(currencyCode) { currencySpecFor(currencyCode) }

    ToolPage {
        Text(
            "AML / KYC Dealer Compliance Workbench",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Strictly Offline · Zero-PII Architecture · User-Defined Thresholds Only",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(AmlKycCompanionEngine.DISCLAIMER, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Raw client PII (names, SSNs, emails, passport numbers) is rejected at input. Use non-PII Party Codes and external vault: references only.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        // Top mode selector
        ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { NoWrapLabel("Evaluate & Checklist") },
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                    runCatching { savedSnapshots = Cycle2SqliteStore.listComplianceSnapshots(context) }
                },
                label = { NoWrapLabel("Snapshots (${savedSnapshots.size})") },
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                label = { NoWrapLabel("Blank PDF Forms & Dealer") },
            )
        }

        if (selectedTab == 2) {
            // TAB 2: Dealer Profile & Blank Branded PDF Form Generator (Accessible without buyer PII / KYC session)
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Dealer Profile (Your Business Info Only)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Pre-fills ONLY your own company header and terms onto blank PDF forms. All buyer/counterparty fields stay blank for external signature so zero buyer PII ever enters MineralAtlas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = dealerCompany,
                        onValueChange = { dealerCompany = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Dealer Company Name") },
                    )
                    OutlinedTextField(
                        value = dealerAddress,
                        onValueChange = { dealerAddress = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Business Address") },
                    )
                    OutlinedTextField(
                        value = dealerContact,
                        onValueChange = { dealerContact = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Phone / Email") },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dealerMembership,
                            onValueChange = { dealerMembership = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Bourse / Trade Assoc.") },
                        )
                        OutlinedTextField(
                            value = dealerOfficer,
                            onValueChange = { dealerOfficer = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Compliance Officer") },
                        )
                    }
                    OutlinedTextField(
                        value = dealerArbitration,
                        onValueChange = { dealerArbitration = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        label = { Text("Optional Arbitration / Dispute Clause") },
                    )
                    ResponsiveActionRow {
                        Button(
                            onClick = {
                                val model = DealerProfileModel(
                                    companyName = dealerCompany,
                                    businessAddress = dealerAddress,
                                    phoneEmail = dealerContact,
                                    tradeMembership = dealerMembership,
                                    complianceOfficerName = dealerOfficer,
                                    arbitrationClause = dealerArbitration,
                                )
                                runCatching {
                                    Cycle2SqliteStore.saveDealerProfile(context, model)
                                }.onSuccess {
                                    Toast.makeText(context, "Dealer profile saved offline", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Save failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Save Dealer Profile") }
                    }
                }
            }

            Text(
                "Blank Branded PDF Form Generator (4 Offline Templates)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            val currentDealer = DealerProfileModel(
                companyName = dealerCompany,
                businessAddress = dealerAddress,
                phoneEmail = dealerContact,
                tradeMembership = dealerMembership,
                complianceOfficerName = dealerOfficer,
                arbitrationClause = dealerArbitration,
            )
            AmlBlankFormTemplate.entries.forEach { tmpl ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tmpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            tmpl.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ResponsiveActionRow {
                            Button(
                                onClick = {
                                    runCatching {
                                        val file = AmlKycPdfGenerator.generateBlankBrandedFormPdf(context, tmpl, currentDealer)
                                        AmlKycPdfGenerator.shareFile(context, file, "application/pdf", tmpl.title)
                                    }.onFailure { err ->
                                        Toast.makeText(context, "PDF export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Generate & Share Blank PDF") }
                        }
                    }
                }
            }
            return@ToolPage
        }

        // Session gate for Tab 0 and Tab 1
        ResponsiveActionRow {
            Button(
                onClick = {
                    unlocked = !unlocked
                    if (unlocked) {
                        sessionId = "sess_${UUID.randomUUID().toString().take(8)}"
                        statusNotice = null
                        statusError = null
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel(if (unlocked) "Lock KYC Session ($sessionId)" else "Authenticate KYC Scope") }
        }

        if (!unlocked) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Session locked: KYC/AML evaluation, immutable snapshots, and reviewed exports require an active authenticated session with explicit KYC_READ / KYC_WRITE / KYC_EXPORT scope.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            return@ToolPage
        }

        if (selectedTab == 1) {
            // TAB 1: Immutable Saved Snapshots & Expiry Staleness Alerts
            OutlinedTextField(
                value = snapshotPartyFilter,
                onValueChange = { snapshotPartyFilter = it.uppercase() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Filter by Party Code (e.g. PARTY_SYNTH_01)") },
            )
            val filtered = remember(savedSnapshots, snapshotPartyFilter) {
                val q = snapshotPartyFilter.trim()
                if (q.isBlank()) savedSnapshots
                else savedSnapshots.filter { it.partyCodeRef.contains(q, ignoreCase = true) }
            }
            val staleTotal = remember(filtered, todayIso) {
                filtered.count { AmlKycCompanionEngine.detectSnapshotStaleness(it, todayIso).isNotEmpty() }
            }
            if (staleTotal > 0) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Text(
                        "${AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED.name}: $staleTotal saved snapshot(s) have expired vault documents as of $todayIso and require re-review.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            if (filtered.isEmpty()) {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No immutable AML snapshots saved yet. Complete an evaluation in Tab 1 and tap \"Save Immutable Snapshot\".",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                filtered.forEach { snap ->
                    val expiredCodes = AmlKycCompanionEngine.detectSnapshotStaleness(snap, todayIso)
                    val isStale = expiredCodes.isNotEmpty()
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isStale) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${snap.partyCodeRef} · ${snap.transactionProfile.label} · ${snap.currency.formatMinor(snap.totalAmountMinor)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Status: ${if (isStale) "EXPIRED_REVIEW_REQUIRED" else snap.dossierStatus.name} | Juris: ${snap.jurisdictionCode} | UTC: ${snap.recordedAtUtc}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (isStale) {
                                Text(
                                    "${AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED.name}: Expired item(s): ${expiredCodes.joinToString(", ") { it.name }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                "Flags: ${snap.advisoryCodes.joinToString(", ").ifBlank { "NONE" }}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Text(
                                "Session: ${snap.sessionId} | Vault Refs: ${snap.vaultRefs.joinToString(", ").ifBlank { "NONE" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ResponsiveActionRow {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val bundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
                                                session = activeSession,
                                                snapshot = snap,
                                                asOfDateIso = todayIso,
                                                dealerCompanyName = dealerCompany,
                                            )
                                            copyTextToClipboard(
                                                context = context,
                                                label = "AML Audit Snippet (${snap.partyCodeRef})",
                                                value = bundle.renderedText,
                                                sensitive = true,
                                                confirmationMessage = "Sensitive AML audit snippet copied",
                                            )
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Copy blocked: ${err.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Copy Audit Snippet") }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val bundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
                                                session = activeSession,
                                                snapshot = snap,
                                                asOfDateIso = todayIso,
                                                dealerCompanyName = dealerCompany,
                                            )
                                            val file = AmlKycPdfGenerator.exportReviewedDossierPdf(context, snap.partyCodeRef, bundle)
                                            AmlKycPdfGenerator.shareFile(context, file, "application/pdf", "AML Dossier ${snap.partyCodeRef}")
                                        }.onFailure { err ->
                                            Toast.makeText(context, "PDF export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Export PDF") }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val bundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
                                                session = activeSession,
                                                snapshot = snap,
                                                asOfDateIso = todayIso,
                                                dealerCompanyName = dealerCompany,
                                            )
                                            val file = AmlKycPdfGenerator.exportReviewedDossierJson(context, snap.partyCodeRef, bundle)
                                            AmlKycPdfGenerator.shareFile(context, file, "application/json", "AML Dossier JSON ${snap.partyCodeRef}")
                                        }.onFailure { err ->
                                            Toast.makeText(context, "JSON export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { NoWrapLabel("Export JSON") }
                            }
                        }
                    }
                }
            }
            return@ToolPage
        }

        // TAB 0: Scenario-Driven Checklist + Split-Tender + User-Defined Rolling Window + Snapshot + Audit Copy
        Text("1. Transaction Profile & Non-PII Codes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
            AmlTransactionProfile.entries.forEach { p ->
                FilterChip(
                    selected = profile == p,
                    onClick = {
                        if (profile != p) {
                            profile = p
                            dossierStatus = KycDossierStatus.INCOMPLETE
                            val existingByCode = checklistRows.associateBy { it.code }
                            checklistRows = AmlKycCompanionEngine.defaultScenarioChecklist(p).map { item ->
                                existingByCode[item.code] ?: EditableChecklistRow(
                                    code = item.code,
                                    required = item.required,
                                    state = AmlDocItemState.MISSING,
                                    vaultRef = "",
                                    expiresOnIso = "",
                                    waiverReasonCode = "",
                                )
                            }
                        }
                    },
                    label = { NoWrapLabel(p.label) },
                )
            }
        }

        val partyGuardError = remember(partyCode) {
            runCatching { SensitiveFieldGuard.validateCodeToken("Party Code", partyCode) }.exceptionOrNull()?.message
        }
        val jurisGuardError = remember(jurisCode) {
            runCatching { SensitiveFieldGuard.validateCodeToken("Jurisdiction Code", jurisCode) }.exceptionOrNull()?.message
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = partyCode,
                onValueChange = { partyCode = it.uppercase(); dossierStatus = KycDossierStatus.INCOMPLETE },
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = partyGuardError != null,
                label = { Text("Party Code Token") },
                supportingText = partyGuardError?.let { { Text(it) } },
            )
            OutlinedTextField(
                value = jurisCode,
                onValueChange = { jurisCode = it.uppercase() },
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = jurisGuardError != null,
                label = { Text("Jurisdiction Code") },
                supportingText = jurisGuardError?.let { { Text(it) } },
            )
        }

        // 2. Scenario-Driven Dynamic Checklist
        Text("2. Scenario Document Checklist (${profile.label})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        checklistRows.forEachIndexed { idx, row ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${row.code.name} — ${row.code.defaultPrompt}${if (row.required) " (Required)" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                        AmlDocItemState.entries.forEach { st ->
                            FilterChip(
                                selected = row.state == st,
                                onClick = {
                                    dossierStatus = KycDossierStatus.INCOMPLETE
                                    checklistRows = checklistRows.toMutableList().also { list ->
                                        list[idx] = row.copy(
                                            state = st,
                                            vaultRef = if (st == AmlDocItemState.ATTACHED && row.vaultRef.isBlank()) "vault:${row.code.name.lowercase()}_01" else row.vaultRef,
                                            waiverReasonCode = if (st == AmlDocItemState.WAIVED && row.waiverReasonCode.isBlank()) "EXEMPT_B2B_ESTABLISHED" else row.waiverReasonCode,
                                        )
                                    }
                                },
                                label = { NoWrapLabel(st.label) },
                            )
                        }
                    }
                    when (row.state) {
                        AmlDocItemState.ATTACHED -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.vaultRef,
                                    onValueChange = { v ->
                                        dossierStatus = KycDossierStatus.INCOMPLETE
                                        checklistRows = checklistRows.toMutableList().also { it[idx] = row.copy(vaultRef = v) }
                                    },
                                    modifier = Modifier.weight(1.2f),
                                    singleLine = true,
                                    label = { Text("External vault: Ref") },
                                )
                                OutlinedTextField(
                                    value = row.expiresOnIso,
                                    onValueChange = { v ->
                                        dossierStatus = KycDossierStatus.INCOMPLETE
                                        checklistRows = checklistRows.toMutableList().also { it[idx] = row.copy(expiresOnIso = v) }
                                    },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text("Expiry (YYYY-MM-DD)") },
                                )
                            }
                        }
                        AmlDocItemState.WAIVED -> {
                            OutlinedTextField(
                                value = row.waiverReasonCode,
                                onValueChange = { v ->
                                    dossierStatus = KycDossierStatus.INCOMPLETE
                                    checklistRows = checklistRows.toMutableList().also { it[idx] = row.copy(waiverReasonCode = v.uppercase()) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Non-PII Waiver Reason Code (e.g. EXEMPT_B2B_ESTABLISHED)") },
                            )
                        }
                        AmlDocItemState.MISSING -> {
                            Text(
                                "Hard-lock active while required item is MISSING.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        // 3. Split-Tender / Multi-Rail Payment & User-Defined Thresholds
        Text("3. Split-Tender Payment Rails & User Thresholds", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
            listOf("USD", "EUR", "GBP", "CHF", "AED", "JPY").forEach { cur ->
                FilterChip(
                    selected = currencyCode == cur,
                    onClick = {
                        currencyCode = cur
                        runCatching {
                            val rw = Cycle2SqliteStore.loadRollingWindowConfig(context, cur)
                            rollingEnabled = rw.enabled
                            rw.windowDays?.let { rollingDaysInput = it.toString() }
                            rollingThresholdInput = rw.cumulativeThresholdMinor?.let {
                                formatMinorDecimal(it, currencySpecFor(cur).minorDigits)
                            } ?: ""
                        }
                    },
                    label = { NoWrapLabel(cur) },
                )
            }
        }

        tenderLegs.forEachIndexed { idx, leg ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Payment Leg #${idx + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (tenderLegs.size > 1) {
                            TextButton(onClick = {
                                tenderLegs = tenderLegs.filterIndexed { i, _ -> i != idx }
                            }) { NoWrapLabel("Remove") }
                        }
                    }
                    ToolChoice("Rail", PaymentRail.entries, leg.rail, { it.label }) { newRail ->
                        tenderLegs = tenderLegs.toMutableList().also { it[idx] = leg.copy(rail = newRail) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = leg.amountInput,
                            onValueChange = { v -> tenderLegs = tenderLegs.toMutableList().also { it[idx] = leg.copy(amountInput = v) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Amount ($currencyCode)") },
                        )
                        OutlinedTextField(
                            value = leg.railThresholdInput,
                            onValueChange = { v -> tenderLegs = tenderLegs.toMutableList().also { it[idx] = leg.copy(railThresholdInput = v) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("User Rail Threshold") },
                        )
                    }
                }
            }
        }

        ResponsiveActionRow {
            OutlinedButton(
                onClick = {
                    tenderLegs = tenderLegs + EditableTenderLeg(
                        id = "leg_${System.currentTimeMillis()}",
                        rail = PaymentRail.CASH_OR_EQUIVALENT,
                        amountInput = "0.00",
                        railThresholdInput = "",
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { NoWrapLabel("+ Add Split-Tender Rail") }
        }

        OutlinedTextField(
            value = overallThresholdInput,
            onValueChange = { overallThresholdInput = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Optional User Overall Transaction Threshold ($currencyCode) — blank by default") },
        )

        // 4. Optional User-Defined Rolling Window
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("User-Defined Rolling Window", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Sums saved snapshots for this Party Code & currency over your chosen N days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = rollingEnabled, onCheckedChange = { rollingEnabled = it })
                }
                if (rollingEnabled) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rollingDaysInput,
                            onValueChange = { rollingDaysInput = it },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true,
                            label = { Text("Window Days (N)") },
                        )
                        OutlinedTextField(
                            value = rollingThresholdInput,
                            onValueChange = { rollingThresholdInput = it },
                            modifier = Modifier.weight(1.2f),
                            singleLine = true,
                            label = { Text("Cumulative Threshold ($currencyCode)") },
                        )
                    }
                    ResponsiveActionRow {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val days = rollingDaysInput.trim().toIntOrNull()
                                    val thr = parseMajorToMinorWithDigits(rollingThresholdInput, currencySpec.minorDigits)
                                    val spec = RollingWindowSpec(enabled = true, windowDays = days, cumulativeThresholdMinor = thr)
                                    Cycle2SqliteStore.saveRollingWindowConfig(context, currencyCode, spec)
                                }.onSuccess {
                                    Toast.makeText(context, "Rolling window saved for $currencyCode", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Invalid rolling config: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Save Rolling Window Config") }
                    }
                }
            }
        }

        // 5. Live Evaluation + Hard-Lock Review + Immutable Snapshot + Sensitive Clipboard Copy + Export
        val evaluationBundle = remember(
            partyCode, jurisCode, profile, dossierStatus, checklistRows, tenderLegs,
            currencySpec, overallThresholdInput, rollingEnabled, rollingDaysInput,
            rollingThresholdInput, savedSnapshots, todayIso, unlocked,
        ) {
            runCatching {
                val items = checklistRows.map { r ->
                    AmlScenarioChecklistItem(
                        code = r.code,
                        required = r.required,
                        state = r.state,
                        vaultRef = if (r.state == AmlDocItemState.ATTACHED) r.vaultRef.trim().ifBlank { null } else null,
                        expiresOnIso = if (r.state == AmlDocItemState.ATTACHED) r.expiresOnIso.trim().ifBlank { null } else null,
                        waiverReasonCode = if (r.state == AmlDocItemState.WAIVED) r.waiverReasonCode.trim().ifBlank { null } else null,
                    )
                }
                val dossier = AmlScenarioDossier(
                    id = "aml_dossier_${partyCode.trim().uppercase()}",
                    partyCodeRef = partyCode.trim().uppercase(),
                    jurisdictionCode = jurisCode.trim().uppercase(),
                    transactionProfile = profile,
                    status = dossierStatus,
                    items = items,
                )
                val legs = tenderLegs.map { l ->
                    val amt = parseMajorToMinorWithDigits(l.amountInput, currencySpec.minorDigits)
                        ?: throw IllegalArgumentException("Enter valid numeric amount for ${l.rail.label}")
                    val thr = if (l.railThresholdInput.isBlank()) null else {
                        parseMajorToMinorWithDigits(l.railThresholdInput, currencySpec.minorDigits)
                            ?: throw IllegalArgumentException("Enter valid threshold for ${l.rail.label}")
                    }
                    PaymentTenderLeg(rail = l.rail, amountMinor = amt, userRailThresholdMinor = thr)
                }
                val overallThr = if (overallThresholdInput.isBlank()) null else {
                    parseMajorToMinorWithDigits(overallThresholdInput, currencySpec.minorDigits)
                        ?: throw IllegalArgumentException("Invalid overall threshold")
                }
                val rollingSpec = if (rollingEnabled) {
                    val days = rollingDaysInput.trim().toIntOrNull()
                        ?: throw IllegalArgumentException("Enter integer Rolling Window Days")
                    val thr = parseMajorToMinorWithDigits(rollingThresholdInput, currencySpec.minorDigits)
                        ?: throw IllegalArgumentException("Enter positive Rolling Window Cumulative Threshold")
                    RollingWindowSpec(enabled = true, windowDays = days, cumulativeThresholdMinor = thr)
                } else {
                    RollingWindowSpec(enabled = false)
                }
                val res = AmlKycCompanionEngine.evaluateV2Compliance(
                    input = AmlV2EvaluationInput(
                        session = activeSession,
                        dossier = dossier,
                        currency = currencySpec,
                        tenderLegs = legs,
                        userOverallThresholdMinor = overallThr,
                        rollingWindow = rollingSpec,
                        asOfDateIso = todayIso,
                        recordedAtUtc = Instant.now().toString(),
                    ),
                    priorSnapshots = savedSnapshots,
                )
                Triple(dossier, Triple(legs, overallThr, rollingSpec), res)
            }
        }

        evaluationBundle.fold(
            onSuccess = { (dossier, params, res) ->
                val (legs, overallThr, rollingSpec) = params
                val snippet = remember(dossier, legs, overallThr, rollingSpec, res) {
                    AmlKycCompanionEngine.formatNonPiiAuditSnippet(
                        session = activeSession,
                        dossier = dossier,
                        currency = currencySpec,
                        tenderLegs = legs,
                        userOverallThresholdMinor = overallThr,
                        rollingWindow = rollingSpec,
                        result = res,
                    )
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (res.counselEscalationSuggested || !res.checklistComplete) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Evaluation Summary · Dossier Status: ${dossier.status.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(snippet, style = MaterialTheme.typography.bodySmall)
                        if (res.missingRequiredCodes.isNotEmpty()) {
                            Text(
                                "Missing required items (Hard-Lock): ${res.missingRequiredCodes.joinToString(", ") { it.name }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (res.expiredItemCodes.isNotEmpty()) {
                            Text(
                                "${AmlAdvisoryCode.DOCUMENT_EXPIRED_REVIEW_REQUIRED.name}: ${res.expiredItemCodes.joinToString(", ") { it.name }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                statusNotice?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                statusError?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }

                ResponsiveActionRow {
                    Button(
                        onClick = {
                            runCatching {
                                val reviewed = AmlKycCompanionEngine.markScenarioDossierReviewed(activeSession, dossier, todayIso)
                                dossierStatus = reviewed.status
                                statusError = null
                                statusNotice = "Dossier marked USER_REVIEWED under session $sessionId."
                            }.onFailure { err ->
                                statusNotice = null
                                statusError = err.message ?: "Hard-lock blocked review"
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Mark Dossier Reviewed") }

                    Button(
                        onClick = {
                            val snap = AmlComplianceSnapshot(
                                id = "snap_${UUID.randomUUID().toString().take(12)}",
                                partyCodeRef = dossier.partyCodeRef,
                                jurisdictionCode = dossier.jurisdictionCode,
                                transactionProfile = dossier.transactionProfile,
                                currency = currencySpec,
                                totalAmountMinor = res.totalAmountMinor,
                                userOverallThresholdMinor = overallThr,
                                rollingWindowDays = if (rollingSpec.enabled) rollingSpec.windowDays else null,
                                rollingCumulativeMinor = if (rollingSpec.enabled) res.rollingCumulativeMinor else null,
                                tenderLegs = legs,
                                checklistItems = dossier.items,
                                advisoryCodes = res.advisoryCodes,
                                vaultRefs = res.vaultRefs,
                                dossierStatus = dossier.status,
                                sessionId = sessionId,
                                recordedAtUtc = Instant.now().toString(),
                            )
                            runCatching {
                                Cycle2SqliteStore.saveImmutableComplianceSnapshot(context, activeSession, snap)
                                savedSnapshots = Cycle2SqliteStore.listComplianceSnapshots(context)
                                statusError = null
                                statusNotice = "Immutable snapshot ${snap.id} persisted to SQLite v4."
                                Toast.makeText(context, "Immutable AML snapshot saved", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                statusNotice = null
                                statusError = "Save blocked: ${err.message}"
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Save Immutable Snapshot") }
                }

                ResponsiveActionRow {
                    OutlinedButton(
                        onClick = {
                            copyTextToClipboard(
                                context = context,
                                label = "AML/KYC Audit Snippet",
                                value = snippet,
                                sensitive = true,
                                confirmationMessage = "Sensitive AML audit snippet copied",
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Copy Audit Snippet") }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val previewSnap = AmlComplianceSnapshot(
                                    id = "export_${UUID.randomUUID().toString().take(8)}",
                                    partyCodeRef = dossier.partyCodeRef,
                                    jurisdictionCode = dossier.jurisdictionCode,
                                    transactionProfile = dossier.transactionProfile,
                                    currency = currencySpec,
                                    totalAmountMinor = res.totalAmountMinor,
                                    userOverallThresholdMinor = overallThr,
                                    rollingWindowDays = if (rollingSpec.enabled) rollingSpec.windowDays else null,
                                    rollingCumulativeMinor = if (rollingSpec.enabled) res.rollingCumulativeMinor else null,
                                    tenderLegs = legs,
                                    checklistItems = dossier.items,
                                    advisoryCodes = res.advisoryCodes,
                                    vaultRefs = res.vaultRefs,
                                    dossierStatus = dossier.status,
                                    sessionId = sessionId,
                                    recordedAtUtc = res.recordedAtUtc,
                                )
                                val bundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
                                    session = activeSession,
                                    snapshot = previewSnap,
                                    asOfDateIso = todayIso,
                                    dealerCompanyName = dealerCompany,
                                )
                                val file = AmlKycPdfGenerator.exportReviewedDossierPdf(context, dossier.partyCodeRef, bundle)
                                AmlKycPdfGenerator.shareFile(context, file, "application/pdf", "AML Dossier ${dossier.partyCodeRef}")
                            }.onFailure { err ->
                                Toast.makeText(context, "PDF export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Dossier PDF") }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val previewSnap = AmlComplianceSnapshot(
                                    id = "export_${UUID.randomUUID().toString().take(8)}",
                                    partyCodeRef = dossier.partyCodeRef,
                                    jurisdictionCode = dossier.jurisdictionCode,
                                    transactionProfile = dossier.transactionProfile,
                                    currency = currencySpec,
                                    totalAmountMinor = res.totalAmountMinor,
                                    userOverallThresholdMinor = overallThr,
                                    rollingWindowDays = if (rollingSpec.enabled) rollingSpec.windowDays else null,
                                    rollingCumulativeMinor = if (rollingSpec.enabled) res.rollingCumulativeMinor else null,
                                    tenderLegs = legs,
                                    checklistItems = dossier.items,
                                    advisoryCodes = res.advisoryCodes,
                                    vaultRefs = res.vaultRefs,
                                    dossierStatus = dossier.status,
                                    sessionId = sessionId,
                                    recordedAtUtc = res.recordedAtUtc,
                                )
                                val bundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
                                    session = activeSession,
                                    snapshot = previewSnap,
                                    asOfDateIso = todayIso,
                                    dealerCompanyName = dealerCompany,
                                )
                                val file = AmlKycPdfGenerator.exportReviewedDossierJson(context, dossier.partyCodeRef, bundle)
                                AmlKycPdfGenerator.shareFile(context, file, "application/json", "AML Dossier JSON ${dossier.partyCodeRef}")
                            }.onFailure { err ->
                                Toast.makeText(context, "JSON export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Dossier JSON") }
                }
            },
            onFailure = { err ->
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Text(
                        "Blocked by Zero-PII / validation guard: ${err.message}",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
        )
    }
}

private fun currencySpecFor(code: String): CurrencySpec = when (code.uppercase()) {
    "JPY" -> CurrencySpec("JPY", 0)
    else -> CurrencySpec(code.uppercase(), 2)
}

private fun parseMajorToMinorWithDigits(raw: String, minorDigits: Int): Long? {
    val clean = raw.trim().replace(",", "")
    if (clean.isEmpty()) return null
    val bd = clean.toBigDecimalOrNull() ?: return null
    if (bd.signum() < 0) return null
    return bd.movePointRight(minorDigits).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
}

private fun formatMinorDecimal(minor: Long, minorDigits: Int): String =
    java.math.BigDecimal.valueOf(minor).movePointLeft(minorDigits).toPlainString()
