package com.roshanravan.mineralatlas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.*
import com.roshanravan.mineralatlas.visualizer.ColorVisualizerEngine
import com.roshanravan.mineralatlas.visualizer.CutShapePreset
import com.roshanravan.mineralatlas.visualizer.MunsellSurroundOption
import com.roshanravan.mineralatlas.visualizer.ProceduralGemFacetCanvas
import java.time.Instant

/**
 * Production020 Professional Workstation Panel integrated inside Examination Workbench:
 * - Lossless SQLite migration status & missing-media audit
 * - Persisted Cross-Tool Calculation History (C03)
 * - Professional Appraisal Companion (Track D: assignment, scope, market evidence, human-entered valuation, explicit standards gate)
 * - AndroidKeyStore AES-256-GCM Encrypted Internal Vault Note
 * - Live Trade Disclosure Check (C08)
 * - Profile-Based Reviewed Export & Passphrase-Encrypted Backup (C04/C06)
 */
@Composable
internal fun ExaminationProWorkstationPanel(
    dossier: ExaminationDossier,
    allDossiers: List<ExaminationDossier>,
) {
    val context = LocalContext.current
    var refreshKey by remember(dossier.id) { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val migration = remember(refreshKey) { ProfessionalRecordStore.getMigrationStatus(context) }
    val calcEvents = remember(dossier.id, refreshKey) { ProfessionalRecordStore.listCalculationEvents(context, dossier.id) }
    val opalRecs = remember(dossier.id, refreshKey) { ProfessionalRecordStore.listOpalAssessments(context, dossier.id) }
    val specRecs = remember(dossier.id, refreshKey) { ProfessionalRecordStore.listSpectrumRecords(context, dossier.id) }
    val assignments = remember(refreshKey) { ProfessionalRecordStore.listAppraisalAssignments(context) }
    val valuations = remember(dossier.id, refreshKey) { ProfessionalRecordStore.listValuationsForItem(context, dossier.id) }
    val colorAssessments = remember(dossier.id, refreshKey) {
        runCatching { GemColorSqliteStore.listColorAssessments(context, dossier.id) }.getOrDefault(emptyList())
    }
    val disclosureResult = remember(dossier) { TradeDisclosureEngine.evaluateDossier(dossier) }

    // Structured Color & Cut-Optics Sheet (WP-05, schema v3)
    var showColorSheet by rememberSaveable(dossier.id) { mutableStateOf(false) }
    var cgHueId by rememberSaveable(dossier.id) { mutableIntStateOf(15) }
    var cgTone by rememberSaveable(dossier.id) { mutableIntStateOf(5) }
    var cgSat by rememberSaveable(dossier.id) { mutableIntStateOf(5) }
    var cgIlluminant by rememberSaveable(dossier.id) { mutableStateOf("D65") }
    var cgBasis by rememberSaveable(dossier.id) { mutableStateOf("observed") }
    var cgTier by rememberSaveable(dossier.id) { mutableStateOf("visual_controlled") }
    var cgDistribution by rememberSaveable(dossier.id) { mutableStateOf("even") }
    var cgPleochroism by rememberSaveable(dossier.id) { mutableStateOf("none") }
    var cgColorChange by rememberSaveable(dossier.id) { mutableStateOf("none") }
    var cgWindowPct by rememberSaveable(dossier.id) { mutableIntStateOf(0) }
    var cgExtinctionPct by rememberSaveable(dossier.id) { mutableIntStateOf(15) }

    // Appraisal Companion fields (Track D — strictly human-entered value opinion!)
    var appClient by rememberSaveable(dossier.id) { mutableStateOf(dossier.clientOrLotRef) }
    var appPurpose by rememberSaveable(dossier.id) { mutableStateOf("Insurance Replacement Documentation") }
    var appIntendedUsers by rememberSaveable(dossier.id) { mutableStateOf("Client Only") }
    var appScope by rememberSaveable(dossier.id) { mutableStateOf("Physical bench examination without unmounting; limitations noted.") }
    var appValueDef by rememberSaveable(dossier.id) { mutableStateOf("Retail Replacement Value (User-Defined)") }
    var appEffDate by rememberSaveable(dossier.id) { mutableStateOf(Instant.now().toString().take(10)) }
    var appLimitations by rememberSaveable(dossier.id) { mutableStateOf("Mounted gemstone weights are formula estimates; no destructive testing.") }
    var appUserValueMajor by rememberSaveable(dossier.id) { mutableStateOf("") }
    var appCurrency by rememberSaveable(dossier.id) { mutableStateOf(dossier.worksheet.currencyCode.ifBlank { "USD" }) }
    var appMethodNote by rememberSaveable(dossier.id) { mutableStateOf("") }
    var compSource by rememberSaveable(dossier.id) { mutableStateOf("Auction Result") }
    var compDesc by rememberSaveable(dossier.id) { mutableStateOf("") }
    var compAmountMajor by rememberSaveable(dossier.id) { mutableStateOf("") }

    // Encrypted Vault note
    var vaultNote by remember(dossier.id) {
        mutableStateOf(
            runCatching { ProfessionalRecordStore.getEncryptedNote(context, "dossier", dossier.id, "confidential_note") }
                .getOrNull().orEmpty(),
        )
    }

    // Reviewed Export (C04/C06)
    var exportProfile by rememberSaveable { mutableStateOf(ProfessionalValidation.ExportProfile.ClientExamination) }
    var reviewedObsText by rememberSaveable(dossier.id) { mutableStateOf("") }
    var reviewedCondText by rememberSaveable(dossier.id) { mutableStateOf("") }
    var reviewedDisclText by rememberSaveable(dossier.id) { mutableStateOf("") }
    var backupPassphrase by remember { mutableStateOf("") }

    val reviewedMap = buildMap<ProfessionalValidation.ExportField, String> {
        if (reviewedObsText.isNotBlank()) put(ProfessionalValidation.ExportField.OBSERVATIONS, reviewedObsText)
        if (reviewedCondText.isNotBlank()) put(ProfessionalValidation.ExportField.CONDITION, reviewedCondText)
        if (reviewedDisclText.isNotBlank()) put(ProfessionalValidation.ExportField.DISCLOSURES, reviewedDisclText)
    }
    val latestColorSummary = remember(colorAssessments) {
        val latest = colorAssessments.firstOrNull() ?: return@remember "" to ""
        val prim = latest.observations.firstOrNull { it.role == "primary_faceup" }
        val hLabel = if (prim?.hueSector31 != null && prim.toneLevel != null && prim.saturationLevel != null) {
            runCatching {
                GemNomenclatureValidator.formatColoredStoneNotation(prim.hueSector31, prim.toneLevel, prim.saturationLevel)
            }.getOrDefault(prim.hueLabel ?: "Structured Color")
        } else prim?.hueLabel ?: latest.materialMode
        val optics = listOfNotNull(
            latest.lightReturnPct?.let { "Return ~$it%" },
            latest.windowingPct?.let { "Window $it%" },
            latest.extinctionPct?.let { "Extinction $it%" },
        ).joinToString(" / ")
        val summary = buildString {
            append("$hLabel · Illuminant: ${latest.viewingIlluminant} (${latest.surroundMunsell})")
            if (optics.isNotBlank()) append(" · $optics")
        }
        val basis = "${latest.basis} / ${latest.confidenceTier} (${latest.measurementMethod})"
        summary to basis
    }
    val previewExport = remember(dossier, exportProfile, reviewedMap, assignments, valuations, disclosureResult, latestColorSummary) {
        ReviewedExportEngine.buildExport(
            dossier = dossier,
            selection = ReviewedExportSelection(profile = exportProfile, reviewedFreeText = reviewedMap),
            assignment = assignments.firstOrNull(),
            valuation = valuations.firstOrNull(),
            disclosureFindingsSummary = disclosureResult.findings.joinToString("\n") { "[${it.ruleId}] ${it.message}" },
            structuredColorSummary = latestColorSummary.first,
            structuredColorBasis = latestColorSummary.second,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Database & Migration Status
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Shared Jewelry Record Store (${migration.activeStore})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Records: ${migration.migratedRecordCount} · Verified legacy batches: ${migration.legacyBatchesImported} · Missing media files: ${migration.missingAttachmentFiles.size}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (migration.missingAttachmentFiles.isNotEmpty()) {
                    Text(
                        "Missing attachments reported: ${migration.missingAttachmentFiles.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        feedback?.let { msg ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // 2. Live Disclosure Check (C08)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Live Trade Disclosure Review (${disclosureResult.findings.size} advisory note(s))",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (disclosureResult.hasBlockingConflict) MaterialTheme.colorScheme.error else LocalContentColor.current,
                )
                if (disclosureResult.findings.isEmpty()) {
                    Text("No FTC 16 CFR Part 23 contradictions detected on this record.", style = MaterialTheme.typography.bodySmall)
                } else {
                    disclosureResult.findings.forEach { f ->
                        Text("• [${f.ruleId} §${f.section}] ${f.message}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // 3. Cross-Tool Calculation History (C03), Linked Opal & Spectra
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Linked Lab & Calculation History (Append-Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Calculations: ${calcEvents.size} · Opal Assessments: ${opalRecs.size} · Attached Spectra: ${specRecs.size}",
                    style = MaterialTheme.typography.bodySmall,
                )
                calcEvents.take(8).forEach { ev ->
                    Text("• [${ev.tool} / ${ev.basis}] ${ev.resultJson} (${ev.units}) · ${ev.createdAt.take(16)}", style = MaterialTheme.typography.bodySmall)
                }
                opalRecs.take(4).forEach { op ->
                    Text("• [Opal] ${op.structure} / ${op.commercialDesc} · Tone ${op.bodyTone} · Hydrophane: ${op.hydrophane}", style = MaterialTheme.typography.bodySmall)
                }
                specRecs.take(4).forEach { sp ->
                    Text("• [Spectrum] ${sp.modality.uppercase()} (${sp.origin}, ${sp.pointCount} pts) · ${sp.sourceLabel}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 4. Professional Appraisal Companion (Track D — Human-Entered Value Only!)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Professional Appraisal Companion (Documentation Aid)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "GATED NOTICE: Current USPAP, ASA, NAJA, and IVS standards texts are not bundled or verified. MineralAtlas does NOT certify appraisal compliance and NEVER auto-generates appraisal opinions — all value conclusions must be independently researched and entered by a qualified human appraiser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedTextField(appClient, { appClient = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Client Name / Reference") })
                OutlinedTextField(appPurpose, { appPurpose = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Assignment Purpose") })
                OutlinedTextField(appIntendedUsers, { appIntendedUsers = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Intended Users") })
                OutlinedTextField(appScope, { appScope = it }, Modifier.fillMaxWidth(), label = { Text("Scope of Work") })
                OutlinedTextField(appValueDef, { appValueDef = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Value Definition (User-Specified)") })
                OutlinedTextField(appEffDate, { appEffDate = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Effective Date (YYYY-MM-DD)") })
                OutlinedTextField(appLimitations, { appLimitations = it }, Modifier.fillMaxWidth(), label = { Text("Limiting Conditions & Assumptions") })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(appUserValueMajor, { appUserValueMajor = it }, Modifier.weight(1f), singleLine = true, label = { Text("Human-Entered Value ($appCurrency)") })
                    OutlinedTextField(appCurrency, { appCurrency = it.uppercase().take(3) }, Modifier.width(92.dp), singleLine = true, label = { Text("Curr") })
                }
                OutlinedTextField(appMethodNote, { appMethodNote = it }, Modifier.fillMaxWidth(), label = { Text("Valuation Approach & Rationale") })
                Text("Add Market Comparable Evidence (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(compSource, { compSource = it }, Modifier.weight(1f), singleLine = true, label = { Text("Source (Auction/Dealer)") })
                    OutlinedTextField(compAmountMajor, { compAmountMajor = it }, Modifier.weight(1f), singleLine = true, label = { Text("Comp Price ($appCurrency)") })
                }
                OutlinedTextField(compDesc, { compDesc = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Comparable Description & Adjustments") })
                Button(
                    onClick = {
                        feedback = runCatching {
                            val now = Instant.now().toString()
                            val assignId = "asgn_${System.currentTimeMillis()}"
                            ProfessionalRecordStore.saveAppraisalAssignment(
                                context,
                                AppraisalAssignmentRecord(
                                    id = assignId,
                                    clientId = null,
                                    clientName = appClient,
                                    purpose = appPurpose,
                                    intendedUsers = appIntendedUsers,
                                    scopeOfWork = appScope,
                                    valueDefinition = appValueDef,
                                    examinationDate = dossier.examinationDate,
                                    effectiveDate = appEffDate.ifBlank { now.take(10) },
                                    limitingConditions = appLimitations,
                                    createdAt = now,
                                ),
                            )
                            val valId = "val_${System.currentTimeMillis()}"
                            val minor = DealerLedger.parseMajorToMinor(appUserValueMajor)
                            ProfessionalRecordStore.saveAppraisalValuation(
                                context,
                                AppraisalValuationRecord(
                                    id = valId,
                                    assignmentId = assignId,
                                    itemId = dossier.id,
                                    amountMinor = minor,
                                    currency = appCurrency.ifBlank { "USD" },
                                    methodNote = appMethodNote,
                                    enteredBy = dossier.examinerName.ifBlank { "user" },
                                    snapshotJson = LegacyMigrationPlanner.serializeDossier(dossier),
                                    createdAt = now,
                                ),
                            )
                            if (compDesc.isNotBlank()) {
                                ProfessionalRecordStore.saveMarketEvidence(
                                    context,
                                    MarketEvidenceRecord(
                                        id = "mkt_${System.currentTimeMillis()}",
                                        valuationId = valId,
                                        sourceType = compSource,
                                        description = compDesc,
                                        saleDate = appEffDate,
                                        amountMinor = DealerLedger.parseMajorToMinor(compAmountMajor),
                                        currency = appCurrency.ifBlank { "USD" },
                                        adjustments = "",
                                    ),
                                )
                            }
                            refreshKey++
                            "Saved appraisal documentation snapshot (${minor?.let { DealerLedger.formatMinor(it, appCurrency) } ?: "no value entered"})."
                        }.getOrElse { "Appraisal save failed: ${it.message}" }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel("Save Appraisal Snapshot") }
                if (valuations.isNotEmpty()) {
                    Text("Saved Valuation Snapshots (${valuations.size}):", style = MaterialTheme.typography.labelMedium)
                    valuations.take(4).forEach { v ->
                        Text(
                            "• ${v.amountMinor?.let { DealerLedger.formatMinor(it, v.currency) } ?: "No value"} · Entered by: ${v.enteredBy} · ${v.createdAt.take(16)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        // 4b. Structured Color & Cut-Optics Grading Sheet (WP-05, SQLite schema v3)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdaptiveHeaderActionRow(
                    title = "Structured Color & Cut-Optics Sheet (v3)",
                    titleStyle = MaterialTheme.typography.titleSmall,
                    titleFontWeight = FontWeight.Bold,
                ) {
                    TextButton(onClick = { showColorSheet = !showColorSheet }) {
                        NoWrapLabel(if (showColorSheet) "Collapse" else "Record / Edit (${colorAssessments.size})")
                    }
                }
                Text(
                    "Persists standardized 31-hue / Tone 0–10 / Saturation 1–6 coordinates, viewing illuminant, pleochroism, color change, and visual cut-optics estimates alongside free-text colorNote (USER_OBSERVATION — not a laboratory certificate).",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (colorAssessments.isNotEmpty()) {
                    Text("Saved Color Assessments (${colorAssessments.size}):", style = MaterialTheme.typography.labelMedium)
                    colorAssessments.take(3).forEach { ca ->
                        val p = ca.observations.firstOrNull { it.role == "primary_faceup" }
                        Text(
                            "• ${p?.hueLabel ?: ca.materialMode} · ${ca.viewingIlluminant} (${ca.surroundMunsell}) · Return ${ca.lightReturnPct ?: 0}% / Win ${ca.windowingPct ?: 0}% / Ext ${ca.extinctionPct ?: 0}% [${ca.basis}/${ca.confidenceTier}]",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (showColorSheet) {
                    val cgLch = remember(cgHueId, cgTone, cgSat) { ColorVisualizerEngine.educationalHtsToOkLch(cgHueId, cgTone, cgSat) }
                    val cgXyz = remember(cgLch) { GemColorEngine.okLchToXyzD65(cgLch) }
                    val cgLab = remember(cgXyz) { GemColorEngine.xyzToLab(cgXyz) }
                    val cgRgb = remember(cgXyz) { GemColorEngine.xyzD65ToDisplayRgb(cgXyz) }
                    val cgRender = remember(cgLch, cgWindowPct, cgExtinctionPct) {
                        ColorVisualizerEngine.renderFacetCut(cgLch, CutShapePreset.OVAL, 1.77, cgWindowPct, cgExtinctionPct)
                    }
                    ProceduralGemFacetCanvas(
                        renderResult = cgRender,
                        description = "Structured grading sheet perceptual color preview on Munsell N6",
                        surround = MunsellSurroundOption.MUNSELL_N6,
                        modifier = Modifier.fillMaxWidth().height(124.dp),
                    )
                    ToolChoice(
                        label = "31-Hue Sector",
                        options = GemNomenclatureValidator.COLORED_STONE_HUES_31.map { it.id },
                        selected = cgHueId,
                        display = { id ->
                            val h = GemNomenclatureValidator.COLORED_STONE_HUES_31.first { it.id == id }
                            "${h.abbr} — ${h.name}"
                        },
                        change = { cgHueId = it },
                    )
                    ResponsiveChipFlow {
                        ToolChoice("Tone (0–10)", (0..10).toList(), cgTone, { "$it · ${GemNomenclatureValidator.TONE_LABELS[it]}" }) { cgTone = it }
                        ToolChoice("Saturation (1–6)", (1..6).toList(), cgSat, { "$it" }) { cgSat = it }
                        ToolChoice("Illuminant", listOf("D65", "D55", "C", "A", "LED_UNKNOWN", "MIXED", "UNKNOWN"), cgIlluminant, { it }) { cgIlluminant = it }
                    }
                    ResponsiveChipFlow {
                        ToolChoice("Basis", listOf("observed", "measured", "estimated", "reported", "opinion", "unknown"), cgBasis, { it }) { cgBasis = it }
                        ToolChoice("Confidence Tier", listOf("visual_controlled", "visual_casual", "tier_a_spectroscopic", "tier_b_calibrated", "tier_c_experimental"), cgTier, { it }) { cgTier = it }
                        ToolChoice("Distribution", listOf("even", "moderately_even", "uneven", "zoned", "parti_colored", "unknown"), cgDistribution, { it }) { cgDistribution = it }
                        ToolChoice("Pleochroism", listOf("none", "dichroic", "trichroic", "unknown"), cgPleochroism, { it }) { cgPleochroism = it }
                        ToolChoice("Color Change", listOf("none", "weak_shift", "moderate", "strong", "dramatic", "unknown"), cgColorChange, { it }) { cgColorChange = it }
                    }
                    Text("Visual Cut Optics: Return ~${(100 - cgWindowPct - cgExtinctionPct).coerceIn(0, 100)}% · Window $cgWindowPct% · Extinction $cgExtinctionPct%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cgWindowPct.toFloat(),
                        onValueChange = { next ->
                            cgWindowPct = next.toInt().coerceIn(0, 80)
                            if (cgWindowPct + cgExtinctionPct > 100) cgExtinctionPct = (100 - cgWindowPct).coerceIn(0, 80)
                        },
                        valueRange = 0f..80f,
                    )
                    Slider(
                        value = cgExtinctionPct.toFloat(),
                        onValueChange = { next ->
                            cgExtinctionPct = next.toInt().coerceIn(0, 80)
                            if (cgWindowPct + cgExtinctionPct > 100) cgWindowPct = (100 - cgExtinctionPct).coerceIn(0, 80)
                        },
                        valueRange = 0f..80f,
                    )
                    Button(
                        onClick = {
                            feedback = runCatching {
                                val now = Instant.now().toString()
                                val aid = "cga_${System.currentTimeMillis()}"
                                val notation = GemNomenclatureValidator.formatColoredStoneNotation(cgHueId, cgTone, cgSat)
                                val retPct = (100 - cgWindowPct - cgExtinctionPct).coerceIn(0, 100)
                                GemColorSqliteStore.saveColorAssessment(
                                    context,
                                    PersistedColorGradingAssessment(
                                        id = aid,
                                        itemId = dossier.id,
                                        componentId = dossier.gemstones.firstOrNull()?.id,
                                        materialMode = "colored_stone",
                                        basis = cgBasis,
                                        confidenceTier = cgTier,
                                        measurementMethod = "visual_graded",
                                        viewingIlluminant = cgIlluminant,
                                        surroundMunsell = "N6",
                                        colorDistribution = cgDistribution,
                                        pleochroismType = cgPleochroism,
                                        colorChangeStrength = cgColorChange,
                                        lightReturnPct = retPct,
                                        windowingPct = cgWindowPct,
                                        extinctionPct = cgExtinctionPct,
                                        cutOpticsBasis = "visual_estimate",
                                        createdAt = now,
                                        updatedAt = now,
                                        observations = listOf(
                                            PersistedColorObservation(
                                                id = "cgo_${System.currentTimeMillis()}",
                                                assessmentId = aid,
                                                role = "primary_faceup",
                                                illuminantCode = if (cgIlluminant in setOf("D65", "D55", "C", "A")) cgIlluminant else "UNKNOWN",
                                                hueSector31 = cgHueId,
                                                hueLabel = notation,
                                                toneLevel = cgTone,
                                                saturationLevel = cgSat,
                                                cieLabL = cgLab.l,
                                                cieLabA = cgLab.a,
                                                cieLabB = cgLab.b,
                                                okLchL = cgLch.l,
                                                okLchC = cgLch.c,
                                                okLchH = cgLch.hDeg,
                                                srgbHexMapped = cgRgb.toHex(),
                                                isInSrgbGamut = cgRgb.isInSrgbGamut,
                                            ),
                                        ),
                                    ),
                                )
                                refreshKey++
                                showColorSheet = false
                                "Saved structured color grading ($notation) to SQLite v3."
                            }.getOrElse { "Color grading save failed: ${it.message}" }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Save Structured Color Assessment") }
                }
            }
        }

        // 5. Confidential Encrypted Vault Note (AndroidKeyStore AES-256-GCM)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Confidential Vault Note (AndroidKeyStore AES-256-GCM)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Encrypted at rest using hardware-backed AndroidKeyStore and NEVER included in Client, Trade, or Appraisal exports.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(vaultNote, { vaultNote = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text("Private Internal Note (Encrypted at Rest)") })
                Button(
                    onClick = {
                        feedback = runCatching {
                            ProfessionalRecordStore.putEncryptedNote(context, "dossier", dossier.id, "confidential_note", vaultNote)
                            "Encrypted note stored safely in AndroidKeyStore vault."
                        }.getOrElse { "Encryption unavailable: ${it.message}" }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel("Encrypt & Save Vault Note") }
            }
        }

        // 6. Reviewed Export & Passphrase-Protected Full Backup (C04/C06)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reviewed Export Policy & Redaction Preview (C04 / C06)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                ToolChoice(
                    label = "Export Profile",
                    options = ProfessionalValidation.ExportProfile.entries,
                    selected = exportProfile,
                    display = { it.label },
                ) { exportProfile = it }
                Text(exportProfile.description, style = MaterialTheme.typography.bodySmall)
                Text("Redacted automatically: ${previewExport.redactedCategories.joinToString("; ").ifBlank { "None" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                Text("Explicitly Reviewed Free-Text (Default Empty — Nothing Auto-Included):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(reviewedObsText, { reviewedObsText = it }, Modifier.fillMaxWidth(), label = { Text("Reviewed Observations to Include (Optional)") })
                OutlinedTextField(reviewedCondText, { reviewedCondText = it }, Modifier.fillMaxWidth(), label = { Text("Reviewed Condition Summary (Optional)") })
                OutlinedTextField(reviewedDisclText, { reviewedDisclText = it }, Modifier.fillMaxWidth(), label = { Text("Reviewed Disclosure Statement (Optional)") })
                ResponsiveActionRow {
                    Button(
                        onClick = {
                            val file = ExaminationWorkbenchExporter.exportReviewedPdf(context, dossier, previewExport)
                            ExaminationWorkbenchExporter.shareFile(context, file, "application/pdf", "${exportProfile.label} — ${dossier.itemTitle}")
                            feedback = "Exported reviewed PDF (${file.name})."
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Reviewed PDF") }
                    OutlinedButton(
                        onClick = {
                            val file = ExaminationWorkbenchExporter.exportReviewedText(context, dossier, previewExport)
                            ExaminationWorkbenchExporter.shareFile(context, file, "text/plain", "${exportProfile.label} — ${dossier.itemTitle}")
                            feedback = "Exported reviewed TXT (${file.name})."
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Reviewed TXT") }
                    OutlinedButton(
                        onClick = {
                            val file = ExaminationWorkbenchExporter.exportReviewedJson(context, dossier, previewExport)
                            ExaminationWorkbenchExporter.shareFile(context, file, "application/json", "${exportProfile.label} — ${dossier.itemTitle}")
                            feedback = "Exported reviewed JSON (${file.name})."
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Reviewed JSON") }
                }

                HorizontalDivider()
                Text("Passphrase-Protected Full Backup (AES-256-GCM)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = backupPassphrase,
                    onValueChange = { backupPassphrase = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Backup Passphrase (min 8 characters)") },
                )
                val restoreEncryptedLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        feedback = runCatching {
                            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                                ?: error("Unable to read selected backup file")
                            val (restored, v3Json, v4Json) = ReviewedExportEngine.decryptProtectedBackupAll(raw, backupPassphrase.toCharArray())
                            restored.forEach { ProfessionalRecordStore.saveDossier(context, it) }
                            val v3Count = v3Json?.let { GemColorSqliteStore.restoreV3BackupSnapshotJson(context, it) } ?: 0
                            val v4Count = v4Json?.let { Cycle2SqliteStore.restoreV4BackupSnapshotJson(context, it) } ?: 0
                            backupPassphrase = ""
                            refreshKey++
                            "Restored ${restored.size} dossier(s)" +
                                (if (v3Count > 0) ", $v3Count v3 color/valuation record(s)" else "") +
                                (if (v4Count > 0) ", and $v4Count v4 AML/dealer record(s)" else "") +
                                " from AES-256-GCM encrypted backup."
                        }.getOrElse { "Encrypted restore failed (verify passphrase & file): ${it.message}" }
                    }
                }
                ResponsiveActionRow {
                    OutlinedButton(
                        onClick = {
                            feedback = runCatching {
                                val file = ExaminationWorkbenchExporter.exportProtectedEncryptedBackup(context, allDossiers, backupPassphrase.toCharArray())
                                ExaminationWorkbenchExporter.shareFile(context, file, "application/json", "MineralAtlas Protected Full Backup")
                                backupPassphrase = ""
                                "Exported AES-256-GCM encrypted backup (${allDossiers.size} record(s))."
                            }.getOrElse { "Encrypted backup failed: ${it.message}" }
                        },
                        enabled = backupPassphrase.length >= 8,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Export Encrypted Full Backup") }
                    OutlinedButton(
                        onClick = { restoreEncryptedLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) },
                        enabled = backupPassphrase.length >= 8,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Restore Encrypted Backup") }
                }
            }
        }
    }
}
