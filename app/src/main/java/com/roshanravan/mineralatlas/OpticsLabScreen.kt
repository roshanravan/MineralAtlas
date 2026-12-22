package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

private enum class OpticsLabTab(val label: String) {
    Spectra("Absorption Spectra"),
    Uv("UV Fluorescence"),
    Refractometer("Refractometer"),
    UnitsRaman("Units & Raman"),
    AdvancedSpec("Advanced Spectroscopy"),
}

private fun opticsRefs(dataset: OpticsLabDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            applicabilityNotes = "Verified gemological optical physics & bench instrumentation reference",
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OpticsLabScreen(
    initialQuery: String = "",
    onOpenEncyclopedia: (String) -> Unit = {},
    onOpenTreatments: (String) -> Unit = {},
    onOpenIdentifyWithRi: (Double, Double) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val dataset = remember(context) { OpticsLabStore.loadDataset(context) }
    val encyclopedia = remember(context) { GemstoneEncyclopediaStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(OpticsLabTab.Spectra) }

    // Spectra state
    var specQuery by rememberSaveable { mutableStateOf("") }
    var wlQueryText by rememberSaveable { mutableStateOf("") }
    var prismScale by rememberSaveable { mutableStateOf(false) }
    var compareSpecAId by rememberSaveable { mutableStateOf("spec_ruby") }
    var compareSpecBId by rememberSaveable { mutableStateOf("spec_red_spinel") }

    // UV state
    var uvQuery by rememberSaveable { mutableStateOf("") }
    var uvColor by rememberSaveable { mutableStateOf("All") }
    var uvCategory by rememberSaveable { mutableStateOf("All") }
    var chalkyOnly by rememberSaveable { mutableStateOf(false) }
    var phosphoOnly by rememberSaveable { mutableStateOf(false) }

    // Refractometer state
    var nLow by rememberSaveable { mutableStateOf(1.762) }
    var nHigh by rememberSaveable { mutableStateOf(1.770) }
    var motion by rememberSaveable { mutableStateOf("one_const_one_moves_high") }
    var spotMode by rememberSaveable { mutableStateOf(false) }
    var polarizer90 by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialQuery) {
        val q = initialQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        when {
            q.startsWith("subtool:advanced", ignoreCase = true) ||
                listOf("ftir", "libs", "edxrf", "xrd", "photoluminescence", "import spectrum", "siv", "3309").any { q.contains(it, true) } -> {
                activeTab = OpticsLabTab.AdvancedSpec
            }
            q.startsWith("subtool:raman", ignoreCase = true) ||
                listOf("raman", "wavenumber", "cm-1", "cm⁻¹", "photon energy", "ev", "terahertz", "thz").any { q.contains(it, true) } -> {
                activeTab = OpticsLabTab.UnitsRaman
            }
            q.startsWith("subtool:uv", ignoreCase = true) ||
                listOf("uv", "lwuv", "swuv", "fluorescen", "phosphorescen", "chalky").any { q.contains(it, true) } -> {
                activeTab = OpticsLabTab.Uv
                if (!q.startsWith("subtool:", true)) uvQuery = q
            }
            q.startsWith("subtool:refractometer", ignoreCase = true) ||
                listOf("refractometer", "shadow edge", "spot reading", "uniaxial", "biaxial", "otl").any { q.contains(it, true) } -> {
                activeTab = OpticsLabTab.Refractometer
                val nums = Regex("""1\.\d{2,3}""").findAll(q).mapNotNull { it.value.toDoubleOrNull() }.toList()
                if (nums.size >= 2) {
                    nLow = minOf(nums[0], nums[1]).coerceIn(1.30, 1.81)
                    nHigh = maxOf(nums[0], nums[1]).coerceIn(1.30, 1.81)
                } else if (nums.size == 1) {
                    nLow = nums[0].coerceIn(1.30, 1.81)
                    nHigh = nLow
                }
            }
            else -> {
                activeTab = OpticsLabTab.Spectra
                val nm = Regex("""\b([4-6]\d{2}(?:\.\d)?|700)\b""").find(q)?.value
                if (nm != null) {
                    wlQueryText = nm
                } else if (!q.startsWith("subtool:", true)) {
                    specQuery = q
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            OpticsLabTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            OpticsLabTab.Spectra -> {
                val targetWl = wlQueryText.trim().toDoubleOrNull()
                val filtered = remember(dataset, specQuery, targetWl) {
                    OpticsLabEngine.filterSpectra(dataset, specQuery, targetWl, toleranceNm = 8.0)
                }
                val specA = dataset.spectra.firstOrNull { it.id == compareSpecAId } ?: dataset.spectra.firstOrNull()
                val specB = dataset.spectra.firstOrNull { it.id == compareSpecBId } ?: dataset.spectra.getOrNull(1)

                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Absorption Spectrum Atlas (400–700 nm)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${dataset.spectra.size} verified visible-light spectra with Prism vs. Diffraction scale toggle, wavelength finder & side-by-side comparison.", style = MaterialTheme.typography.bodySmall)
                                }
                                ContextualSourceInfoIcon(opticsRefs(dataset))
                            }
                        }
                    }
                    if (specA != null && specB != null) {
                        item {
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AdaptiveHeaderActionRow(
                                        title = "Side-by-Side Spectroscope View",
                                        titleStyle = MaterialTheme.typography.titleSmall,
                                        titleFontWeight = FontWeight.Bold,
                                    ) {
                                        FilterChip(
                                            selected = prismScale,
                                            onClick = { prismScale = !prismScale },
                                            label = { NoWrapLabel(if (prismScale) "Prism Scale" else "Diffraction Scale") },
                                        )
                                    }
                                    Text("A: ${specA.gemName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    SpectrumCanvasBar(specA.features, prismScale, targetWl, Modifier.fillMaxWidth().height(34.dp))
                                    Text("B: ${specB.gemName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                    SpectrumCanvasBar(specB.features, prismScale, targetWl, Modifier.fillMaxWidth().height(34.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("400 nm (Violet)", style = MaterialTheme.typography.labelSmall)
                                        Text("550 nm (Green)", style = MaterialTheme.typography.labelSmall)
                                        Text("700 nm (Red)", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(onClick = { compareSpecAId = "spec_ruby"; compareSpecBId = "spec_red_spinel" }, label = { Text("Ruby vs. Spinel") })
                                        AssistChip(onClick = { compareSpecAId = "spec_peridot"; compareSpecBId = "spec_sinhalite" }, label = { Text("Peridot vs. Sinhalite") })
                                        AssistChip(onClick = { compareSpecAId = "spec_jadeite_natural"; compareSpecBId = "spec_jadeite_dyed" }, label = { Text("Natural vs. Dyed Jadeite") })
                                        AssistChip(onClick = { compareSpecAId = "spec_diamond_cape"; compareSpecBId = "spec_diamond_irradiated" }, label = { Text("Cape vs. 594 nm Diamond") })
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = specQuery,
                                onValueChange = { specQuery = it },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f),
                                label = { Text("Search gem / element") },
                            )
                            OutlinedTextField(
                                value = wlQueryText,
                                onValueChange = { wlQueryText = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                label = { Text("Line (nm ±8)") },
                                placeholder = { Text("e.g. 653.5") },
                            )
                        }
                    }
                    item {
                        Text("${filtered.size} matching spectra", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    items(filtered, key = { it.id }) { sp ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = sp.gemName,
                                    titleStyle = MaterialTheme.typography.titleSmall,
                                    titleFontWeight = FontWeight.Bold,
                                    subtitle = sp.chromophore,
                                ) {
                                    ResponsiveActionRow(horizontalSpacing = 4.dp) {
                                        TextButton(onClick = { compareSpecAId = sp.id }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Set A") }
                                        TextButton(onClick = { compareSpecBId = sp.id }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Set B") }
                                    }
                                }
                                SpectrumCanvasBar(sp.features, prismScale, targetWl, Modifier.fillMaxWidth().height(30.dp))
                                Text(sp.diagnosticSummary, style = MaterialTheme.typography.bodySmall)
                                Text("Bench Note: ${sp.keyBenchNote}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            OpticsLabTab.Uv -> {
                val colors = listOf("All", "Red", "Blue", "Orange", "Yellow", "Green", "White", "Inert")
                val categories = listOf("All", "Natural", "Synthetic", "Treated", "Simulant")
                val filtered = remember(dataset, uvQuery, uvColor, uvCategory, chalkyOnly, phosphoOnly) {
                    OpticsLabEngine.filterUvProfiles(dataset, uvQuery, uvColor, uvCategory, chalkyOnly, phosphoOnly)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("UV Fluorescence Atlas — LWUV (365 nm) & SWUV (254 nm)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Filter ${dataset.uvProfiles.size} diagnostic luminescence profiles by observed UV color, Natural vs. Synthetic/Treated origin, chalkiness, and phosphorescence. Always wear UV-protective eyewear with SWUV lamps.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = uvQuery,
                            onValueChange = { uvQuery = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search Benitoite, HPHT, CVD, Ruby, Type B Jade, Amber...") },
                        )
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = chalkyOnly, onClick = { chalkyOnly = !chalkyOnly }, label = { Text("Chalky") })
                            FilterChip(selected = phosphoOnly, onClick = { phosphoOnly = !phosphoOnly }, label = { Text("Phosphorescent") })
                            categories.forEach { cat ->
                                FilterChip(selected = uvCategory == cat, onClick = { uvCategory = cat }, label = { Text(cat) })
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            colors.forEach { col ->
                                FilterChip(selected = uvColor == col, onClick = { uvColor = col }, label = { Text(col) })
                            }
                        }
                    }
                    item {
                        Text("${filtered.size} UV profiles", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    items(filtered, key = { it.id }) { uv ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(uv.gem, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(uv.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("LWUV (365 nm): ${uv.lwuv}", style = MaterialTheme.typography.bodySmall)
                                Text("SWUV (254 nm): ${uv.swuv}", style = MaterialTheme.typography.bodySmall)
                                if (!uv.phosphorescence.equals("None", true)) {
                                    Text("Phosphorescence: ${uv.phosphorescence}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Text("Diagnostic Note: ${uv.diagnosticNote}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            OpticsLabTab.Refractometer -> {
                val analysis = remember(nLow, nHigh, motion, spotMode, encyclopedia) {
                    OpticsLabEngine.analyzeRefractometer(nLow, nHigh, motion, spotMode, encyclopedia)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Interactive Gemological Refractometer (1.30–1.81)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Adjust shadow edges and rotation behavior to compute optic character, optic sign, birefringence (DR), and matching gemstone candidates.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dataset.refractometerPresets.forEach { preset ->
                                AssistChip(
                                    onClick = {
                                        nLow = preset.nLow
                                        nHigh = preset.nHigh
                                        motion = preset.motion
                                        spotMode = preset.spotMode
                                    },
                                    label = { Text(preset.label) },
                                )
                            }
                        }
                    }
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdaptiveHeaderActionRow(
                                    title = "Eyepiece Scale (Contact Liquid Limit 1.81)",
                                    titleStyle = MaterialTheme.typography.labelLarge,
                                    titleFontWeight = FontWeight.SemiBold,
                                ) {
                                    FilterChip(
                                        selected = polarizer90,
                                        onClick = { polarizer90 = !polarizer90 },
                                        label = { NoWrapLabel(if (polarizer90) "Polarizer 90°" else "Polarizer 0°") },
                                    )
                                }
                                RefractometerScaleCanvas(
                                    nLow = analysis.nLow,
                                    nHigh = analysis.nHigh,
                                    isOtl = analysis.isOtl,
                                    spotMode = spotMode || motion == "spot",
                                    polarizer90 = polarizer90,
                                    modifier = Modifier.fillMaxWidth().height(90.dp),
                                )
                                Text("Shadow Edge 1 (Low): ${String.format(Locale.US, "%.3f", nLow)}", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = nLow.toFloat(),
                                    onValueChange = { v ->
                                        nLow = (Math.round(v * 1000.0) / 1000.0).coerceIn(1.30, 1.81)
                                        if (motion == "single_constant" || spotMode) nHigh = nLow
                                    },
                                    valueRange = 1.30f..1.81f,
                                )
                                if (motion != "single_constant" && !spotMode && motion != "otl") {
                                    Text("Shadow Edge 2 (High): ${String.format(Locale.US, "%.3f", nHigh)}", style = MaterialTheme.typography.labelMedium)
                                    Slider(
                                        value = nHigh.toFloat(),
                                        onValueChange = { v -> nHigh = (Math.round(v * 1000.0) / 1000.0).coerceIn(1.30, 1.81) },
                                        valueRange = 1.30f..1.81f,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text("Rotation Behavior (360° Stone Rotation)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val motions = listOf(
                            "single_constant" to "Single Constant (SR)",
                            "one_const_one_moves_high" to "High Const / Low Moves (U−)",
                            "one_const_one_moves_low" to "Low Const / High Moves (U+)",
                            "both_move" to "Both Edges Move (Biaxial)",
                            "spot" to "Spot Reading (Cabochon)",
                            "otl" to "OTL (≥1.81)",
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            motions.forEach { (key, label) ->
                                FilterChip(
                                    selected = motion == key,
                                    onClick = {
                                        motion = key
                                        spotMode = (key == "spot")
                                        if (key == "single_constant" || key == "spot") nHigh = nLow
                                        if (key == "otl") { nLow = 1.810; nHigh = 1.810 }
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(analysis.opticDetermination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Reading: ${String.format(Locale.US, "%.3f", analysis.nLow)} – ${String.format(Locale.US, "%.3f", analysis.nHigh)} · DR = ${String.format(Locale.US, "%.3f", analysis.birefringence)}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text(analysis.opticSignExplanation, style = MaterialTheme.typography.bodySmall)
                                val refSummary = buildString {
                                    appendLine("Refractometer Analysis: ${analysis.opticDetermination}")
                                    appendLine("Reading: ${String.format(Locale.US, "%.3f", analysis.nLow)} – ${String.format(Locale.US, "%.3f", analysis.nHigh)} · DR = ${String.format(Locale.US, "%.3f", analysis.birefringence)}")
                                    appendLine(analysis.opticSignExplanation)
                                    val topGems = analysis.matchingGems.take(5).joinToString(", ") { it.name }
                                    if (topGems.isNotBlank()) append("Top Candidates: $topGems")
                                }.trim()
                                ResponsiveActionRow {
                                    CopyValue(refSummary, "Copy RI Summary")
                                    if (!analysis.isOtl) {
                                        TextButton(onClick = { onOpenIdentifyWithRi(analysis.nLow, analysis.nHigh) }) {
                                            Text("Send RI Reading to Identification Engine")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Matching Gemstones (${analysis.matchingGems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(analysis.matchingGems.take(20), key = { "refm_${it.id}" }) { g ->
                        OutlinedCard(onClick = { onOpenEncyclopedia(g.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("RI ${g.riDisplay} · DR ${g.dr} · ${g.opticCharacter} · SG ${g.sgDisplay}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            OpticsLabTab.UnitsRaman -> SpectroscopyUnitsRamanTab()
            OpticsLabTab.AdvancedSpec -> AdvancedSpectroscopyPanel()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpectroscopyUnitsRamanTab() {
    var wavelengthInput by rememberSaveable { mutableStateOf("532.0") }
    var laserNm by rememberSaveable { mutableStateOf("532.0") }
    var ramanShiftInput by rememberSaveable { mutableStateOf("1332.0") }

    val units = remember(wavelengthInput) {
        wavelengthInput.trim().toDoubleOrNull()?.let { ScientificEnhancementsEngine.fromWavelengthNm(it) }
    }
    val scatteredNm = remember(laserNm, ramanShiftInput) {
        val l = laserNm.trim().toDoubleOrNull()
        val s = ramanShiftInput.trim().toDoubleOrNull()
        if (l != null && s != null) ScientificEnhancementsEngine.scatteredWavelengthNm(l, s) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Spectroscopy Unit & Raman Shift Converter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Exact CODATA 2018/2022 constants (E = 1239.842 / λ nm · 1 eV = 8065.544 cm⁻¹) for UV-Vis, FTIR, Raman & Photoluminescence cross-referencing.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optical Peak Conversion (nm → cm⁻¹, eV, THz)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = wavelengthInput,
                        onValueChange = { wavelengthInput = it },
                        label = { Text("Wavelength λ (nm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (units != null) {
                        Text(String.format(Locale.US, "Wavenumber: %.2f cm⁻¹", units.wavenumberCm1), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(String.format(Locale.US, "Photon Energy: %.4f eV", units.energyEv), style = MaterialTheme.typography.bodyMedium)
                        Text(String.format(Locale.US, "Frequency: %.3f THz", units.frequencyThz), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Raman Shift Kinematics (Δν = 10⁷ · [1/λ₀ − 1/λ])", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("514.5", "532.0", "785.0", "830.0").forEach { l ->
                            FilterChip(selected = laserNm == l, onClick = { laserNm = l }, label = { Text("$l nm laser") })
                        }
                    }
                    OutlinedTextField(
                        value = ramanShiftInput,
                        onValueChange = { ramanShiftInput = it },
                        label = { Text("Target Raman Shift Δν (cm⁻¹)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (scatteredNm != null) {
                        Text(
                            String.format(Locale.US, "Scattered Stokes Peak: %.2f nm (with %s nm excitation)", scatteredNm, laserNm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        item {
            Text("Diagnostic Gemological Optical Centers (${ScientificEnhancementsEngine.OPTICAL_CENTER_PRESETS.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(ScientificEnhancementsEngine.OPTICAL_CENTER_PRESETS, key = { it.id }) { p ->
            OutlinedCard(
                onClick = {
                    if (p.wavelengthNm != null) wavelengthInput = p.wavelengthNm.toString()
                    if (p.ramanShiftCm1 != null) ramanShiftInput = p.ramanShiftCm1.toString()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${p.name} · ${p.gemstone}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(p.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SpectrumCanvasBar(
    features: List<SpectralFeature>,
    prismScale: Boolean,
    cursorNm: Double?,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val spectrumColors = listOf(
            Color(0xFF3A0066), // 400 nm violet
            Color(0xFF1565C0), // 450 nm blue
            Color(0xFF00BCD4), // 490 nm cyan
            Color(0xFF2E7D32), // 530 nm green
            Color(0xFFFDD835), // 580 nm yellow
            Color(0xFFFB8C00), // 610 nm orange
            Color(0xFFD32F2F), // 650 nm red
            Color(0xFF6A0000), // 700 nm deep red
        )
        drawRect(brush = Brush.horizontalGradient(spectrumColors), size = Size(w, h))

        features.forEach { f ->
            val leftPos = OpticsLabEngine.wavelengthToPosition(f.wavelengthNm - f.widthNm / 2.0, prismScale)
            val rightPos = OpticsLabEngine.wavelengthToPosition(f.wavelengthNm + f.widthNm / 2.0, prismScale)
            val x0 = leftPos * w
            val barW = ((rightPos - leftPos) * w).coerceAtLeast(2.2.dp.toPx())
            val alpha = when (f.strength) {
                "strong" -> 0.92f
                "moderate" -> 0.68f
                else -> 0.42f
            }
            val color = if (f.kind == "emission") Color(0xFFFF5252) else Color.Black.copy(alpha = alpha)
            drawRect(color = color, topLeft = Offset(x0, 0f), size = Size(barW, h))
        }

        // Tick marks every 50 nm (450, 500, 550, 600, 650)
        for (nm in listOf(450.0, 500.0, 550.0, 600.0, 650.0)) {
            val x = OpticsLabEngine.wavelengthToPosition(nm, prismScale) * w
            drawLine(Color.White.copy(alpha = 0.45f), Offset(x, h * 0.72f), Offset(x, h), strokeWidth = 1.dp.toPx())
        }

        if (cursorNm != null && cursorNm in 400.0..700.0) {
            val cx = OpticsLabEngine.wavelengthToPosition(cursorNm, prismScale) * w
            drawLine(Color.White, Offset(cx, 0f), Offset(cx, h), strokeWidth = 2.dp.toPx())
        }
    }
}

@Composable
private fun RefractometerScaleCanvas(
    nLow: Double,
    nHigh: Double,
    isOtl: Boolean,
    spotMode: Boolean,
    polarizer90: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun riToX(ri: Double): Float = (((ri - 1.30) / (1.81 - 1.30)).coerceIn(0.0, 1.0) * w).toFloat()

        // Bright illuminated side (left of shadow edge) vs. dark total-internal-reflection side (right)
        val activeEdge = if (polarizer90) nHigh else nLow
        val edgeX = riToX(activeEdge)

        // Bright sodium-light yellow-amber field
        drawRect(color = Color(0xFFFFE082), topLeft = Offset.Zero, size = Size(w, h))
        // Shaded dark field above shadow edge (or full bright if OTL)
        if (!isOtl) {
            drawRect(color = Color(0xFF263238).copy(alpha = 0.82f), topLeft = Offset(edgeX, 0f), size = Size(w - edgeX, h))
        }
        // Graduated scale ticks (1.30 to 1.80)
        var ri = 1.30
        while (ri <= 1.811) {
            val x = riToX(ri)
            val isMajor = (Math.round(ri * 100) % 10L == 0L)
            drawLine(
                color = Color.White.copy(alpha = if (isMajor) 0.85f else 0.35f),
                start = Offset(x, if (isMajor) h * 0.55f else h * 0.75f),
                end = Offset(x, h),
                strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
            )
            ri += 0.02
        }
        // Draw low & high shadow-edge markers
        val lowX = riToX(nLow)
        val highX = riToX(nHigh)
        if (spotMode) {
            drawCircle(Color(0xFF00E5FF).copy(alpha = 0.65f), radius = 12.dp.toPx(), center = Offset(lowX, h * 0.45f))
        } else {
            drawLine(Color(0xFF00E5FF), Offset(lowX, 0f), Offset(lowX, h), strokeWidth = 2.6.dp.toPx())
            if (highX > lowX + 2f) {
                drawLine(Color(0xFFFF5252), Offset(highX, 0f), Offset(highX, h), strokeWidth = 2.6.dp.toPx())
            }
        }
        // Contact liquid 1.81 OTL line
        val otlX = riToX(1.81)
        drawLine(Color(0xFFFF1744), Offset(otlX - 2f, 0f), Offset(otlX - 2f, h), strokeWidth = 2.dp.toPx())
    }
}
