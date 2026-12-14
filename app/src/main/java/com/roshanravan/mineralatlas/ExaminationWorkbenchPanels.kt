package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkbenchGemstonesTab(
    gemstones: List<ExamGemstoneComponent>,
    savedPlots: List<UnifiedInclusionPlot>,
    onChange: (List<ExamGemstoneComponent>) -> Unit,
    onOpenPlotter: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenIdentify: () -> Unit,
) {
    var role by remember { mutableStateOf("Center Stone") }
    var quantity by remember { mutableStateOf("1") }
    var species by remember { mutableStateOf("") }
    var originStatus by remember { mutableStateOf(NaturalSyntheticStatus.NotExamined) }
    var shapeCut by remember { mutableStateOf("") }
    var measurements by remember { mutableStateOf("") }
    var weightPerStone by remember { mutableStateOf("") }
    var weightBasis by remember { mutableStateOf(ExamFactBasis.Estimated) }
    var colorNote by remember { mutableStateOf("") }
    var clarityNote by remember { mutableStateOf("") }
    var opticalTests by remember { mutableStateOf("") }
    var treatmentObs by remember { mutableStateOf("Not Examined") }
    var unitCostPerCt by remember { mutableStateOf("") }
    var selectedPlotId by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Gemstone Component (Multi-Stone Support)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Center Stone", "Side Stone", "Halo / Melee", "Accent", "Pearl", "Loose Stone").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = species,
                            onValueChange = { species = it },
                            label = { Text("Species / Variety") },
                            singleLine = true,
                            modifier = Modifier.weight(2f),
                        )
                        OutlinedTextField(
                            value = quantity,
                            onValueChange = { quantity = it },
                            label = { Text("Qty") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = shapeCut,
                            onValueChange = { shapeCut = it },
                            label = { Text("Shape / Cut") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = measurements,
                            onValueChange = { measurements = it },
                            label = { Text("Measurements (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightPerStone,
                            onValueChange = { weightPerStone = it },
                            label = { Text("Wt / Stone (ct)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = unitCostPerCt,
                            onValueChange = { unitCostPerCt = it },
                            label = { Text("Worksheet $/ct") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("Weight Basis", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ExamFactBasis.Measured, ExamFactBasis.Estimated, ExamFactBasis.Reported, ExamFactBasis.NotExamined).forEach { b ->
                            FilterChip(selected = weightBasis == b, onClick = { weightBasis = b }, label = { Text(b.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Natural / Synthetic Status", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NaturalSyntheticStatus.entries.forEach { st ->
                            FilterChip(selected = originStatus == st, onClick = { originStatus = st }, label = { Text(st.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = colorNote,
                            onValueChange = { colorNote = it },
                            label = { Text("Color Observation") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = clarityNote,
                            onValueChange = { clarityNote = it },
                            label = { Text("Clarity Observation") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = opticalTests,
                        onValueChange = { opticalTests = it },
                        label = { Text("Gemological Tests (RI, DR, SG, UV, Spectrum)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = treatmentObs,
                        onValueChange = { treatmentObs = it },
                        label = { Text("Treatment Observations") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (savedPlots.isNotEmpty()) {
                        Text("Attach Saved Inclusion Plot", style = MaterialTheme.typography.labelSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedPlotId == null,
                                onClick = { selectedPlotId = null },
                                label = { Text("None", style = MaterialTheme.typography.labelSmall) },
                            )
                            savedPlots.take(6).forEach { plt ->
                                FilterChip(
                                    selected = selectedPlotId == plt.id,
                                    onClick = { selectedPlotId = plt.id },
                                    label = { Text(plt.metadata.stoneTitle.ifBlank { plt.id }.take(24), style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Stone Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val plot = savedPlots.firstOrNull { it.id == selectedPlotId }
                            val comp = ExamGemstoneComponent(
                                id = "gem_${System.currentTimeMillis()}_${gemstones.size}",
                                role = role,
                                quantity = (quantity.trim().toIntOrNull() ?: 1).coerceAtLeast(1),
                                speciesVariety = species.trim().ifBlank { "Unspecified Gemstone" },
                                originStatus = originStatus,
                                shapeCut = shapeCut.trim(),
                                measurementsMm = measurements.trim(),
                                weightPerStoneCt = weightPerStone.trim().toDoubleOrNull() ?: 0.0,
                                weightBasis = weightBasis,
                                colorNote = colorNote.trim(),
                                clarityNote = clarityNote.trim(),
                                opticalTestNotes = opticalTests.trim(),
                                treatmentObservation = treatmentObs.trim().ifBlank { "Not Examined" },
                                linkedPlotId = plot?.id,
                                linkedPlotTitle = plot?.metadata?.stoneTitle,
                                unitCostPerCt = unitCostPerCt.trim().toDoubleOrNull() ?: 0.0,
                                notes = notes.trim(),
                            )
                            onChange(gemstones + comp)
                            species = ""; shapeCut = ""; measurements = ""; weightPerStone = ""; colorNote = ""; clarityNote = ""; opticalTests = ""; unitCostPerCt = ""; notes = ""; selectedPlotId = null
                        }) { Text("Add Gemstone") }
                        OutlinedButton(onClick = onOpenPlotter) { Text("Inclusion Plotter") }
                        OutlinedButton(onClick = onOpenWeight) { Text("Weight Calc") }
                        OutlinedButton(onClick = onOpenIdentify) { Text("Identify") }
                    }
                }
            }
        }

        item {
            Text(
                "Recorded Gemstones (${gemstones.size} groups · ${String.format(Locale.US, "%.3f", gemstones.sumOf { it.totalWeightCt })} ct total)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        items(gemstones, key = { it.id }) { g ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "[${g.role}] ${g.quantity}× ${g.speciesVariety}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onChange(gemstones.filterNot { it.id == g.id }) }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text(
                        "${g.originStatus.label} · ${g.shapeCut.ifBlank { "Shape —" }} · ${g.measurementsMm.ifBlank { "Meas —" }} · ${String.format(Locale.US, "%.3f", g.totalWeightCt)} ct (${g.weightBasis.label})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (!g.linkedPlotTitle.isNullOrBlank()) {
                        Text("Linked Plot: ${g.linkedPlotTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (g.opticalTestNotes.isNotBlank()) {
                        Text("Tests: ${g.opticalTestNotes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkbenchMetalsAndBuildTab(
    metals: List<ExamMetalComponent>,
    construction: ExamConstructionProfile,
    onMetalsChange: (List<ExamMetalComponent>) -> Unit,
    onConstructionChange: (ExamConstructionProfile) -> Unit,
    onOpenMetalsLab: () -> Unit,
    onOpenDesignAtlas: () -> Unit,
    onOpenPeriodAssistant: () -> Unit,
) {
    var compRole by remember { mutableStateOf("Primary Mounting") }
    var alloy by remember { mutableStateOf("18K Yellow Gold") }
    var fineness by remember { mutableStateOf("750") }
    var weightG by remember { mutableStateOf("") }
    var stamp by remember { mutableStateOf("") }
    var signature by remember { mutableStateOf("") }
    var verifyMethod by remember { mutableStateOf("Observed Stamp Only (Unverified)") }
    var finish by remember { mutableStateOf("High Polish") }
    var plating by remember { mutableStateOf("None Observed") }
    var spotPrice by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Precious Metal Component & Observed Marks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Record observed purity stamps & maker signatures as factual text only (stamps never guarantee alloy composition without assay/XRF).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(compRole, { compRole = it }, label = { Text("Component Role") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(alloy, { alloy = it }, label = { Text("Alloy / Karat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(fineness, { fineness = it }, label = { Text("Fineness (‰)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(weightG, { weightG = it }, label = { Text("Weight (g)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(spotPrice, { spotPrice = it }, label = { Text("Fine $/g") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(stamp, { stamp = it }, label = { Text("Observed Purity Stamp") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(signature, { signature = it }, label = { Text("Observed Signature Text") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(finish, { finish = it }, label = { Text("Surface Finish") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(plating, { plating = it }, label = { Text("Plating / Coating") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Observed Stamp Only (Unverified)", "Touchstone Acid Test", "XRF Surface Verified", "Fire Assay Verified", "Not Tested").forEach { vm ->
                            FilterChip(selected = verifyMethod == vm, onClick = { verifyMethod = vm }, label = { Text(vm, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val item = ExamMetalComponent(
                                id = "met_${System.currentTimeMillis()}_${metals.size}",
                                componentRole = compRole.trim().ifBlank { "Mounting" },
                                alloyLabel = alloy.trim().ifBlank { "Unspecified Metal" },
                                finenessThousandths = fineness.trim().toDoubleOrNull() ?: 0.0,
                                weightGrams = weightG.trim().toDoubleOrNull() ?: 0.0,
                                observedPurityStamp = stamp.trim(),
                                observedSignatureText = signature.trim(),
                                verificationMethod = verifyMethod,
                                surfaceFinish = finish.trim(),
                                platingObservation = plating.trim(),
                                spotPricePerGramFine = spotPrice.trim().toDoubleOrNull() ?: 0.0,
                            )
                            onMetalsChange(metals + item)
                            weightG = ""; stamp = ""; signature = ""; spotPrice = ""
                        }) { Text("Add Metal Component") }
                        OutlinedButton(onClick = onOpenMetalsLab) { Text("Precious Metals Lab") }
                    }
                }
            }
        }

        items(metals, key = { it.id }) { m ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "[${m.componentRole}] ${m.alloyLabel} · ${String.format(Locale.US, "%.2f", m.weightGrams)} g (Fine: ${String.format(Locale.US, "%.2f", m.pureFineMetalGrams)} g)",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onMetalsChange(metals.filterNot { it.id == m.id }) }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text("Verification: ${m.verificationMethod} · Finish: ${m.surfaceFinish} · Plating: ${m.platingObservation}", style = MaterialTheme.typography.bodySmall)
                    if (m.observedPurityStamp.isNotBlank() || m.observedSignatureText.isNotBlank()) {
                        Text("Stamp: '${m.observedPurityStamp}' · Signature: '${m.observedSignatureText}'", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Construction, Style & Period Assessment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(construction.styleCategory, { onConstructionChange(construction.copy(styleCategory = it)) }, label = { Text("Jewelry Style") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(construction.settingStyle, { onConstructionChange(construction.copy(settingStyle = it)) }, label = { Text("Setting Style") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(construction.manufacturingMethod, { onConstructionChange(construction.copy(manufacturingMethod = it)) }, label = { Text("Manufacturing Method") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(construction.chainOrClaspMechanism, { onConstructionChange(construction.copy(chainOrClaspMechanism = it)) }, label = { Text("Chain / Clasp / Finding") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(construction.candidatePeriod, { onConstructionChange(construction.copy(candidatePeriod = it)) }, label = { Text("Candidate Historical Period") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(construction.revivalOrCompositeAlert, { onConstructionChange(construction.copy(revivalOrCompositeAlert = it)) }, label = { Text("Revival / Composite / Alteration Alert") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(construction.constructionNotes, { onConstructionChange(construction.copy(constructionNotes = it)) }, label = { Text("Construction Observations") }, modifier = Modifier.fillMaxWidth())
                    ResponsiveActionRow {
                        OutlinedButton(onClick = onOpenDesignAtlas, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Design & Settings Atlas") }
                        OutlinedButton(onClick = onOpenPeriodAssistant, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Period ID Assistant") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkbenchConditionTab(
    condition: ExamConditionReport,
    onChange: (ExamConditionReport) -> Unit,
) {
    var dmgCat by remember { mutableStateOf(ExaminationWorkbenchEngine.DAMAGE_CATEGORIES.first()) }
    var dmgSev by remember { mutableStateOf("Minor") }
    var dmgLoc by remember { mutableStateOf("") }
    var dmgDesc by remember { mutableStateOf("") }

    var repType by remember { mutableStateOf(ExaminationWorkbenchEngine.REPAIR_TYPES.first()) }
    var repNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Component Condition Ratings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ConditionTierPicker("Overall Condition", condition.overallCondition) { onChange(condition.copy(overallCondition = it)) }
                    ConditionTierPicker("Mounting & Shank", condition.mountingCondition) { onChange(condition.copy(mountingCondition = it)) }
                    ConditionTierPicker("Prongs / Bezels / Seats", condition.prongsBezelsCondition) { onChange(condition.copy(prongsBezelsCondition = it)) }
                    ConditionTierPicker("Gemstones / Pearls", condition.gemstonesCondition) { onChange(condition.copy(gemstonesCondition = it)) }
                    ConditionTierPicker("Surface Finish & Plating", condition.finishPlatingCondition) { onChange(condition.copy(finishPlatingCondition = it)) }
                    ConditionTierPicker("Clasp / Hinge / Findings", condition.claspHingeCondition) { onChange(condition.copy(claspHingeCondition = it)) }
                    OutlinedTextField(
                        value = condition.serviceRecommendations,
                        onValueChange = { onChange(condition.copy(serviceRecommendations = it)) },
                        label = { Text("Bench Service / Conservation Recommendations") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Document Observed Damage (${condition.damages.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExaminationWorkbenchEngine.DAMAGE_CATEGORIES.take(8).forEach { cat ->
                            FilterChip(selected = dmgCat == cat, onClick = { dmgCat = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Minor", "Moderate", "Severe").forEach { s ->
                            FilterChip(selected = dmgSev == s, onClick = { dmgSev = s }, label = { Text(s) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(dmgLoc, { dmgLoc = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(dmgDesc, { dmgDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    }
                    Button(onClick = {
                        val entry = ExamDamageEntry("dmg_${System.currentTimeMillis()}", dmgCat, dmgSev, dmgLoc.trim(), dmgDesc.trim())
                        onChange(condition.copy(damages = condition.damages + entry))
                        dmgLoc = ""; dmgDesc = ""
                    }) { Text("Log Damage") }

                    condition.damages.forEach { d ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("• [${d.severity}] ${d.category} ${if (d.location.isNotBlank()) "@ ${d.location}" else ""}: ${d.description}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onChange(condition.copy(damages = condition.damages.filterNot { it.id == d.id })) }) { Text("×") }
                        }
                    }
                }
            }
        }

        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repairs & Alterations (${condition.repairsAndAlterations.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExaminationWorkbenchEngine.REPAIR_TYPES.take(8).forEach { rt ->
                            FilterChip(selected = repType == rt, onClick = { repType = rt }, label = { Text(rt, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(repNotes, { repNotes = it }, label = { Text("Evidence & Bench Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val r = ExamRepairEntry("rep_${System.currentTimeMillis()}", repType, repNotes.trim())
                        onChange(condition.copy(repairsAndAlterations = condition.repairsAndAlterations + r))
                        repNotes = ""
                    }) { Text("Log Repair / Alteration") }

                    condition.repairsAndAlterations.forEach { r ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("• ${r.repairType}: ${r.evidenceNotes}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onChange(condition.copy(repairsAndAlterations = condition.repairsAndAlterations.filterNot { it.id == r.id })) }) { Text("×") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionTierPicker(
    label: String,
    selected: ExamConditionTier,
    onSelect: (ExamConditionTier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ExamConditionTier.entries.forEach { tier ->
                FilterChip(
                    selected = selected == tier,
                    onClick = { onSelect(tier) },
                    label = { Text(tier.name.replace(Regex("([A-Z])"), " $1").trim(), style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
    }
}
