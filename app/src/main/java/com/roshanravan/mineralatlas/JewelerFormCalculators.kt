package com.roshanravan.mineralatlas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Interactive parameter forms & quick-preset pickers for all 60 Professional Jeweler's Laboratory calculators (v0.8.3).
 * Modularized into 7 category-scoped composables so JVM bytecode stays compact and fast.
 */

internal class JewelerFormState(
    val p1: MutableState<String>,
    val p2: MutableState<String>,
    val p3: MutableState<String>,
    val p4: MutableState<String>,
    val p5: MutableState<String>,
    val p6: MutableState<String>,
    val p7: MutableState<String>,
    val p8: MutableState<String>,
    val optA: MutableState<String>,
    val flagA: MutableState<Boolean>,
) {
    fun d(s: String): Double = s.trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN
    fun dOr(s: String, fallback: Double): Double = s.trim().replace(',', '.').toDoubleOrNull() ?: fallback
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JewelerCalculatorWorkspace(
    calcId: String,
    dataset: PreciousMetalsDataset,
    onSaveResult: (JewelerCalcResult) -> Unit,
    onOpenRingSize: () -> Unit,
    onOpenWeightEstimator: () -> Unit,
    onOpenCalibrated: () -> Unit,
    onOpenParcel: () -> Unit,
    onOpenPearlLab: () -> Unit,
    onOpenUnits: () -> Unit,
) {
    val state = JewelerFormState(
        p1 = rememberSaveable(calcId) { mutableStateOf(defaultP1(calcId)) },
        p2 = rememberSaveable(calcId) { mutableStateOf(defaultP2(calcId)) },
        p3 = rememberSaveable(calcId) { mutableStateOf(defaultP3(calcId)) },
        p4 = rememberSaveable(calcId) { mutableStateOf(defaultP4(calcId)) },
        p5 = rememberSaveable(calcId) { mutableStateOf(defaultP5(calcId)) },
        p6 = rememberSaveable(calcId) { mutableStateOf(defaultP6(calcId)) },
        p7 = rememberSaveable(calcId) { mutableStateOf(defaultP7(calcId)) },
        p8 = rememberSaveable(calcId) { mutableStateOf(defaultP8(calcId)) },
        optA = rememberSaveable(calcId) { mutableStateOf(defaultOptA(calcId)) },
        flagA = rememberSaveable(calcId) { mutableStateOf(defaultFlagA(calcId)) },
    )

    fun resetInputs() {
        state.p1.value = defaultP1(calcId); state.p2.value = defaultP2(calcId)
        state.p3.value = defaultP3(calcId); state.p4.value = defaultP4(calcId)
        state.p5.value = defaultP5(calcId); state.p6.value = defaultP6(calcId)
        state.p7.value = defaultP7(calcId); state.p8.value = defaultP8(calcId)
        state.optA.value = defaultOptA(calcId); state.flagA.value = defaultFlagA(calcId)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        JewelerQuickPresetBars(calcId, dataset, state)

        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    calcId.startsWith("pm_") -> PreciousMetalInputs(calcId, state)
                    calcId.startsWith("br_") -> BraceletInputs(calcId, state)
                    calcId.startsWith("nk_") -> NecklaceInputs(calcId, state)
                    calcId.startsWith("er_") -> EarringInputs(calcId, state)
                    calcId.startsWith("rg_") -> RingInputs(calcId, state)
                    calcId.startsWith("mf_") -> ManufacturingInputs(calcId, state)
                    calcId.startsWith("pl_") -> PlatingInputs(calcId, state)
                }

                ResponsiveActionRow {
                    OutlinedButton(onClick = ::resetInputs, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Reset Defaults") }
                    if (calcId.startsWith("rg_")) TextButton(onClick = onOpenRingSize, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Ring Size Table") }
                    if (calcId in setOf("br_tennis", "nk_diamond_riviere", "rg_eternity", "rg_halo", "rg_pave")) TextButton(onClick = onOpenParcel, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Melee & Parcel") }
                    if (calcId in setOf("br_beaded", "nk_bead_strand", "nk_multi_strand")) TextButton(onClick = onOpenPearlLab, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Pearl Lab") }
                    if (calcId in setOf("pm_net_weight", "er_diamond_stud")) TextButton(onClick = onOpenWeightEstimator, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Gem Weight") }
                    if (calcId == "pm_weight_conv") TextButton(onClick = onOpenUnits, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Unit Converter") }
                    if (calcId in setOf("rg_channel", "rg_bezel")) TextButton(onClick = onOpenCalibrated, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Calibrated Sizes") }
                }
            }
        }

        val result = evaluateCalculator(calcId, dataset, state)
        JewelerResultPanel(result = result, onSave = onSaveResult)
    }
}

@Composable
private fun JewelerQuickPresetBars(calcId: String, dataset: PreciousMetalsDataset, st: JewelerFormState) {
    if (calcId in setOf("pm_value", "pm_pure_content", "pm_refining_return", "pm_purchase_offer", "br_bangle_weight", "er_hoop_weight", "rg_band_weight", "rg_resize", "rg_bezel", "mf_wire_weight", "mf_sheet_weight", "mf_tube_weight", "mf_wax_to_metal", "mf_metal_volume", "mf_jump_ring")) {
        val presets = listOf(
            "24K" to Pair("999", "19.32"),
            "22K" to Pair("916.7", "17.75"),
            "18K Y" to Pair("750", "15.58"),
            "18K W-Pd" to Pair("750", "16.00"),
            "14K Y" to Pair("585", "13.07"),
            "925 Ag" to Pair("925", "10.36"),
            "Pt950 Ru" to Pair("950", "20.70"),
            "Pd950" to Pair("950", "12.00"),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { (lbl, pair) ->
                AssistChip(
                    onClick = {
                        when (calcId) {
                            "pm_value", "pm_pure_content", "pm_refining_return", "pm_purchase_offer" -> st.p2.value = pair.first
                            "br_bangle_weight" -> st.p6.value = pair.second
                            "er_hoop_weight", "rg_band_weight", "rg_resize" -> st.p5.value = pair.second
                            "rg_bezel", "mf_wire_weight", "mf_sheet_weight", "mf_tube_weight", "mf_jump_ring" -> st.p4.value = pair.second
                            "mf_wax_to_metal" -> st.p3.value = pair.second
                            "mf_metal_volume" -> st.p2.value = pair.second
                        }
                    },
                    label = { Text(lbl) },
                )
            }
        }
    }
    if (calcId in setOf("rg_band_weight", "rg_resize", "rg_eternity", "rg_half_eternity")) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dataset.ringSizes.filter { it.us in setOf("5", "6", "7", "8", "9", "10", "11") }.forEach { rs ->
                AssistChip(
                    onClick = { st.p1.value = PreciousMetalsEngine.fmt(rs.diameterMm, 2) },
                    label = { Text("US ${rs.us} / EU ${rs.eu} (${rs.diameterMm}mm)") },
                )
            }
        }
    }
    if (calcId in setOf("pl_metal_qty", "pl_material_cost", "pl_deposition_time")) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dataset.platingElements.forEach { el ->
                AssistChip(
                    onClick = {
                        st.p2.value = PreciousMetalsEngine.fmt(el.defaultThicknessUm, 2)
                        st.p3.value = PreciousMetalsEngine.fmt(el.density, 2)
                        if (calcId == "pl_deposition_time") {
                            st.p4.value = PreciousMetalsEngine.fmt(el.molarMass, 3)
                            st.p5.value = el.valence.toString()
                            st.p7.value = PreciousMetalsEngine.fmt(el.defaultEffPct, 0)
                        }
                    },
                    label = { Text("${el.symbol} ${el.name}") },
                )
            }
        }
    }
}

@Composable
private fun PreciousMetalInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "pm_value" -> {
            NumInput("Gross Metal Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Fineness (‰, e.g. 750 for 18K, 925 for Sterling)", st.p2.value, { st.p2.value = it })
            NumInput("Manual Reference Price per Troy Ounce", st.p3.value, { st.p3.value = it })
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p3.value,
                fieldIsPerGram = false,
                currency = st.optA.value,
                onApplyValue = { st.p3.value = it },
            )
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "pm_karat_fineness" -> {
            OptionChips(listOf("Karat", "Millesimal", "Percent", "Zolotnik", "Loth"), st.optA.value) { st.optA.value = it }
            NumInput("Enter ${st.optA.value} value", st.p1.value, { st.p1.value = it })
        }
        "pm_pure_content" -> {
            NumInput("Gross Alloy Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Fineness (‰, 0.1–1000)", st.p2.value, { st.p2.value = it })
        }
        "pm_alloy_prep" -> {
            NumInput("Target Total Alloy Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Target Fineness (‰, e.g. 750)", st.p2.value, { st.p2.value = it })
            NumInput("Silver Share of Master Alloy (%)", st.p3.value, { st.p3.value = it })
        }
        "pm_alloy_dilution" -> {
            NumInput("Current Metal Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Current Fineness (‰, e.g. 750 for 18K)", st.p2.value, { st.p2.value = it })
            NumInput("Lower Target Fineness (‰, e.g. 585 for 14K)", st.p3.value, { st.p3.value = it })
        }
        "pm_alloy_enrichment" -> {
            NumInput("Current Metal Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Current Fineness (‰, e.g. 585)", st.p2.value, { st.p2.value = it })
            NumInput("Higher Target Fineness (‰, e.g. 750)", st.p3.value, { st.p3.value = it })
            NumInput("Added Fine Metal Purity (‰, default 999.9)", st.p4.value, { st.p4.value = it })
        }
        "pm_mixed_karat" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Lot 1 (g)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Fineness 1 (‰)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Lot 2 (g)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Fineness 2 (‰)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Lot 3 (g, opt)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Fineness 3 (‰)", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
        }
        "pm_weight_conv" -> {
            OptionChips(listOf("g", "ozt", "dwt", "gr", "kg", "ct"), st.optA.value) { st.optA.value = it }
            NumInput("Weight (${st.optA.value})", st.p1.value, { st.p1.value = it })
        }
        "pm_density_est" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Au % (ρ 19.32)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Ag % (ρ 10.49)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Cu % (ρ 8.96)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Other %", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("4th Element Density (g/cm³, Pd 12.02, Pt 21.45, Ni 8.91)", st.p5.value, { st.p5.value = it })
        }
        "pm_replacement" -> {
            NumInput("Original Piece Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Original Alloy Density (g/cm³)", st.p2.value, { st.p2.value = it })
            NumInput("Target Alloy Density (g/cm³)", st.p3.value, { st.p3.value = it })
        }
        "pm_scrap_parcel" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Lot 1 (g)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Fineness 1 (‰)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Lot 2 (g)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Fineness 2 (‰)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Manual Reference Price per Troy Ounce", st.p5.value, { st.p5.value = it })
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p5.value,
                fieldIsPerGram = false,
                currency = st.optA.value,
                onApplyValue = { st.p5.value = it },
            )
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "pm_refining_return" -> {
            NumInput("Gross Scrap Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Expected Fineness (‰)", st.p2.value, { st.p2.value = it })
            NumInput("Manual Reference Price per Troy Ounce", st.p3.value, { st.p3.value = it })
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p3.value,
                fieldIsPerGram = false,
                currency = st.optA.value,
                onApplyValue = { st.p3.value = it },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Recovery (%)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
                NumInput("Assay Fee", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "pm_net_weight" -> {
            NumInput("Gross Mounted Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Total Gemstone Weight (ct)", st.p2.value, { st.p2.value = it })
            NumInput("Other Non-Metal Weight (g)", st.p3.value, { st.p3.value = it })
        }
        "pm_purchase_offer" -> {
            NumInput("Net Metal Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Fineness (‰)", st.p2.value, { st.p2.value = it })
            NumInput("Manual Reference Price per Troy Ounce", st.p3.value, { st.p3.value = it })
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p3.value,
                fieldIsPerGram = false,
                currency = st.optA.value,
                onApplyValue = { st.p3.value = it },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Buying Margin (%)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
                NumInput("Fixed Fee", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "pm_solder_comp" -> {
            OptionChips(listOf("Hard", "Medium", "Easy", "Extra-Easy"), st.optA.value) { st.optA.value = it }
            NumInput("Target Gold Karat (8–22)", st.p1.value, { st.p1.value = it })
            NumInput("Solder Batch Weight (g)", st.p2.value, { st.p2.value = it })
        }
    }
}

@Composable
private fun BraceletInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "br_size_conv" -> {
            OptionChips(listOf("Snug", "Comfort", "Loose"), st.optA.value) { st.optA.value = it }
            NumInput("Tight Wrist Circumference (mm)", st.p1.value, { st.p1.value = it })
        }
        "br_bangle_size" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Oval Bangle" else "Circular Bangle") })
            NumInput(if (st.flagA.value) "Inner Major Axis (mm)" else "Inner Diameter (mm)", st.p1.value, { st.p1.value = it })
            if (st.flagA.value) NumInput("Inner Minor Axis (mm)", st.p2.value, { st.p2.value = it })
        }
        "br_bangle_weight" -> {
            OptionChips(listOf("D-Shape / Half-Round", "Flat", "Round Tube/Wire", "Comfort-Fit"), st.optA.value) { st.optA.value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Inner Major Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Inner Minor Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Width (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Thickness (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Hollow Wall (0=Solid)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
        }
        "br_tennis" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Clasp (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Link Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Carat per Stone (ct)", st.p5.value, { st.p5.value = it })
        }
        "br_link" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Clasp (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Link Pitch (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Weight/Link (g)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Clasp Weight (g)", st.p5.value, { st.p5.value = it })
        }
        "br_resize" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Current Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Target Length (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Link Pitch (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Weight/Link (g)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "br_beaded" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Bead Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Knot/Spacer (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Clasp (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Bead Material SG", st.p5.value, { st.p5.value = it })
        }
    }
}

@Composable
private fun NecklaceInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "nk_length_ref" -> {
            OptionChips(listOf("in", "cm", "mm"), st.optA.value) { st.optA.value = it }
            NumInput("Necklace Length (${st.optA.value})", st.p1.value, { st.p1.value = it })
        }
        "nk_chain_weight" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (cm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Ref. g/cm", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Ref. Alloy ρ", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Target Alloy ρ", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Solid/Hollow Ratio (1.0=Solid, 0.45=Hollow)", st.p5.value, { st.p5.value = it })
        }
        "nk_chain_len_wt" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Forward: Length → Weight" else "Reverse: Weight → Length") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Known Length (cm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Known Weight (g)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            NumInput(if (st.flagA.value) "Target Length (cm)" else "Target Weight (g)", st.p3.value, { st.p3.value = it })
        }
        "nk_diamond_riviere" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Graduated Rivière" else "Uniform Line") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Clasp (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Center Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("End Ø (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Link Gap per Stone (mm)", st.p5.value, { st.p5.value = it })
        }
        "nk_graduated_layout" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone Count", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Center Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("End Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Gemstone SG", st.p5.value, { st.p5.value = it })
        }
        "nk_bead_strand" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Graduated Strand" else "Uniform Strand") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Center Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("End Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Knot (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Clasp (mm)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Material SG", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
        }
        "nk_multi_strand" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Inner Strand (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Strands (2–6)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Outer Step (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Bead Ø (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Knot (mm)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Clasp (mm)", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
            NumInput("Material SG", st.p7.value, { st.p7.value = it })
        }
        "nk_resize" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Current Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Target Length (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Current Weight (g)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Unit Pitch (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EarringInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "er_diamond_stud" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Input = Pair TCW" else "Input = Single Stud Carat") })
            NumInput(if (st.flagA.value) "Pair Total Carat Weight (ct)" else "Single Stud Weight (ct)", st.p1.value, { st.p1.value = it })
        }
        "er_hoop_weight" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Outer Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Tube Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Wall (0=Solid)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Arc (°)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Alloy Density (g/cm³)", st.p5.value, { st.p5.value = it })
        }
        "er_inside_out_hoop" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Outer Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Hoop Depth (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Carat per Stone (ct)", st.p5.value, { st.p5.value = it })
        }
        "er_pair_calc" -> {
            NumInput("Single Earring Metal Weight (g)", st.p1.value, { st.p1.value = it })
            NumInput("Single Earring Gem Weight (ct)", st.p2.value, { st.p2.value = it })
        }
        "er_matching_assist" -> {
            Text("Stone 1 (L × W × D mm, Carat)", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumInput("L1", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("W1", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
                NumInput("D1", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("ct1", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Text("Stone 2 (L × W × D mm, Carat)", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumInput("L2", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("W2", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
                NumInput("D2", st.p7.value, { st.p7.value = it }, Modifier.weight(1f))
                NumInput("ct2", st.p8.value, { st.p8.value = it }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RingInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "rg_band_weight" -> {
            OptionChips(listOf("Comfort-Fit / Court", "Half-Round / D-Shape", "Flat", "Knife-Edge"), st.optA.value) { st.optA.value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Inner Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Width (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Thickness (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
        }
        "rg_resize" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Old Inner Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("New Inner Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Width (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Thickness (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Alloy Density (g/cm³)", st.p5.value, { st.p5.value = it })
        }
        "rg_eternity" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Ring Inner Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Setting Height (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Carat per Stone (ct)", st.p5.value, { st.p5.value = it })
        }
        "rg_half_eternity" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Ring Inner Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Coverage (°)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Height (mm)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Carat/Stone (ct)", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
        }
        "rg_halo" -> {
            OptionChips(listOf("Round", "Oval", "Emerald / Cushion", "Princess"), st.optA.value) { st.optA.value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Center L (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Center W (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Airline (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Melee Ø (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Melee Gap (mm)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
                NumInput("Melee ct", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
            }
        }
        "rg_pave" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Zone L (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Zone W (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Melee Ø (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Bead Gap (mm)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            NumInput("Melee Carat (ct)", st.p5.value, { st.p5.value = it })
        }
        "rg_channel" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Channel L (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Stone L (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Clearance (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Carat/Stone (ct)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "rg_bezel" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Oval / Fancy" else "Round Stone") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Stone L/Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                if (st.flagA.value) NumInput("Stone W (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Bezel Height (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Strip Thick (mm)", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
            NumInput("Alloy Density (g/cm³)", st.p4.value, { st.p4.value = it })
        }
    }
}

@Composable
private fun ManufacturingInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "mf_wire_weight" -> {
            OptionChips(listOf("Round", "Square", "Rectangular", "Half-Round", "Oval"), st.optA.value) { st.optA.value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Dim A / Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                if (st.optA.value !in setOf("Round", "Square")) NumInput("Dim B (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "mf_wire_gauge" -> {
            OptionChips(listOf("AWG", "SWG", "mm", "in"), st.optA.value) { st.optA.value = it }
            NumInput("Wire Dimension (${st.optA.value})", st.p1.value, { st.p1.value = it })
        }
        "mf_sheet_weight" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Width (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Thick (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "mf_tube_weight" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Outer Ø (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Wall (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Length (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "mf_wax_to_metal" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Wax/Resin (g)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Wax ρ", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Metal ρ", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Button (g)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "mf_casting_shrink" -> {
            NumInput("Target Finished Dimension (mm)", st.p1.value, { st.p1.value = it })
            NumInput("Shop Measured Linear Shrinkage (%)", st.p2.value, { st.p2.value = it })
        }
        "mf_casting_yield" -> {
            NumInput("Total Crucible Metal Charge (g)", st.p1.value, { st.p1.value = it })
            NumInput("Finished Castings Weight (g)", st.p2.value, { st.p2.value = it })
            NumInput("Recoverable Sprue + Button (g)", st.p3.value, { st.p3.value = it })
        }
        "mf_metal_volume" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Mass (g) → Volume (cm³)" else "Volume (cm³) → Mass (g)") })
            NumInput(if (st.flagA.value) "Metal Mass (g)" else "Metal Volume (cm³)", st.p1.value, { st.p1.value = it })
            NumInput("Alloy Density (g/cm³)", st.p2.value, { st.p2.value = it })
        }
        "mf_jump_ring" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Mandrel ID (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Wire Ø (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Ring Count", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Density (g/cm³)", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "mf_material_cost" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Metal (g)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Price/g", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
                NumInput("Loss %", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
            }
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p2.value,
                fieldIsPerGram = true,
                currency = st.optA.value,
                onApplyValue = { st.p2.value = it },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Gems Cost", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
                NumInput("Findings", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Labor hrs", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
                NumInput("Rate/hr", st.p7.value, { st.p7.value = it }, Modifier.weight(1f))
                NumInput("Overhead", st.p8.value, { st.p8.value = it }, Modifier.weight(1f))
            }
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "mf_jewelry_pricing" -> {
            NumInput("Total Unit Landed Cost", st.p1.value, { st.p1.value = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Wholesale Mult.", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
                NumInput("Retail Mult.", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
            }
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
    }
}

@Composable
private fun PlatingInputs(calcId: String, st: JewelerFormState) {
    when (calcId) {
        "pl_thickness_conv" -> {
            OptionChips(listOf("µm", "nm", "mm", "µin"), st.optA.value) { st.optA.value = it }
            NumInput("Coating Thickness (${st.optA.value})", st.p1.value, { st.p1.value = it })
        }
        "pl_metal_qty" -> {
            NumInput("Surface Area (cm²)", st.p1.value, { st.p1.value = it })
            NumInput("Target Coating Thickness (µm)", st.p2.value, { st.p2.value = it })
            NumInput("Plating Metal Density (g/cm³)", st.p3.value, { st.p3.value = it })
        }
        "pl_surface_area" -> {
            OptionChips(listOf("Ring Band (ID, W, T)", "Flat Sheet (L, W, T)", "Wire / Chain (Ø, Length)", "Sphere / Bead (Ø)"), st.optA.value) { st.optA.value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Dim 1 (mm)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Dim 2 (mm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Dim 3 (mm)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Complexity ×", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
        }
        "pl_material_cost" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Area (cm²)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Thickness (µm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Metal ρ", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
                NumInput("Metal Cost / g", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
            }
            PreciousMetalPriceReferenceBar(
                currentFieldValue = st.p4.value,
                fieldIsPerGram = true,
                currency = st.optA.value,
                onApplyValue = { st.p4.value = it },
            )
            NumInput("Drag-Out / Rack Allowance (%)", st.p5.value, { st.p5.value = it })
            CurrencyChips(st.optA.value) { st.optA.value = it }
        }
        "pl_current_density" -> {
            FilterChip(selected = st.flagA.value, onClick = { st.flagA.value = !st.flagA.value }, label = { Text(if (st.flagA.value) "Current (A) → Density (A/dm²)" else "Target Density (A/dm²) → Amps") })
            NumInput("Immersed Surface Area (cm²)", st.p1.value, { st.p1.value = it })
            NumInput(if (st.flagA.value) "DC Current (Amps)" else "Target Current Density (A/dm²)", st.p2.value, { st.p2.value = it })
        }
        "pl_deposition_time" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Area (cm²)", st.p1.value, { st.p1.value = it }, Modifier.weight(1f))
                NumInput("Thick (µm)", st.p2.value, { st.p2.value = it }, Modifier.weight(1f))
                NumInput("ρ (g/cm³)", st.p3.value, { st.p3.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("Molar Mass", st.p4.value, { st.p4.value = it }, Modifier.weight(1f))
                NumInput("Valence n", st.p5.value, { st.p5.value = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumInput("DC Current (A)", st.p6.value, { st.p6.value = it }, Modifier.weight(1f))
                NumInput("Efficiency η (%)", st.p7.value, { st.p7.value = it }, Modifier.weight(1f))
            }
        }
    }
}

private fun evaluateCalculator(calcId: String, dataset: PreciousMetalsDataset, st: JewelerFormState): JewelerCalcResult? {
    val p1 = st.p1.value; val p2 = st.p2.value; val p3 = st.p3.value; val p4 = st.p4.value
    val p5 = st.p5.value; val p6 = st.p6.value; val p7 = st.p7.value; val p8 = st.p8.value
    val optA = st.optA.value; val flagA = st.flagA.value
    fun d(s: String) = st.d(s)
    fun dOr(s: String, fb: Double) = st.dOr(s, fb)
    return when (calcId) {
        "pm_value" -> PreciousMetalsEngine.calcMetalValue(d(p1), d(p2), d(p3), optA)
        "pm_karat_fineness" -> PreciousMetalsEngine.calcKaratFineness(d(p1), optA)
        "pm_pure_content" -> PreciousMetalsEngine.calcPureContent(d(p1), d(p2))
        "pm_alloy_prep" -> PreciousMetalsEngine.calcAlloyPreparation(d(p1), d(p2), dOr(p3, 50.0))
        "pm_alloy_dilution" -> PreciousMetalsEngine.calcAlloyDilution(d(p1), d(p2), d(p3))
        "pm_alloy_enrichment" -> PreciousMetalsEngine.calcAlloyEnrichment(d(p1), d(p2), d(p3), dOr(p4, 999.9))
        "pm_mixed_karat" -> PreciousMetalsEngine.calcMixedKarat(listOf(dOr(p1, 0.0) to dOr(p2, 0.0), dOr(p3, 0.0) to dOr(p4, 0.0), dOr(p5, 0.0) to dOr(p6, 0.0)))
        "pm_weight_conv" -> PreciousMetalsEngine.calcMetalWeightConvert(d(p1), optA)
        "pm_density_est" -> PreciousMetalsEngine.calcMetalDensity(listOf(Triple("Au", dOr(p1, 0.0), 19.32), Triple("Ag", dOr(p2, 0.0), 10.49), Triple("Cu", dOr(p3, 0.0), 8.96), Triple("Other", dOr(p4, 0.0), dOr(p5, 12.02))))
        "pm_replacement" -> PreciousMetalsEngine.calcMetalReplacement(d(p1), d(p2), d(p3))
        "pm_scrap_parcel" -> PreciousMetalsEngine.calcScrapParcel(listOf(dOr(p1, 0.0) to dOr(p2, 0.0), dOr(p3, 0.0) to dOr(p4, 0.0)), d(p5), optA)
        "pm_refining_return" -> PreciousMetalsEngine.calcRefiningReturn(d(p1), d(p2), d(p3), d(p4), dOr(p5, 0.0), optA)
        "pm_net_weight" -> PreciousMetalsEngine.calcNetMetalWeight(d(p1), dOr(p2, 0.0), dOr(p3, 0.0))
        "pm_purchase_offer" -> PreciousMetalsEngine.calcPurchaseOffer(d(p1), d(p2), d(p3), dOr(p4, 20.0), dOr(p5, 0.0), optA)
        "pm_solder_comp" -> PreciousMetalsEngine.calcSolderComposition(d(p1), optA, d(p2))
        "br_size_conv" -> PreciousMetalsEngine.calcBraceletSize(d(p1), optA)
        "br_bangle_size" -> PreciousMetalsEngine.calcBangleSize(d(p1), dOr(p2, d(p1)), flagA)
        "br_bangle_weight" -> PreciousMetalsEngine.calcBangleWeight(d(p1), d(p2), d(p3), d(p4), dOr(p5, 0.0), optA, d(p6))
        "br_tennis" -> PreciousMetalsEngine.calcTennisBracelet(d(p1), dOr(p2, 10.0), d(p3), dOr(p4, 0.8), d(p5))
        "br_link" -> PreciousMetalsEngine.calcLinkBracelet(d(p1), dOr(p2, 12.0), d(p3), d(p4), dOr(p5, 1.2))
        "br_resize" -> PreciousMetalsEngine.calcBraceletResize(d(p1), d(p2), d(p3), dOr(p4, 0.5))
        "br_beaded" -> PreciousMetalsEngine.calcBeadedBracelet(d(p1), d(p2), dOr(p3, 0.3), dOr(p4, 10.0), dOr(p5, 2.65))
        "nk_length_ref" -> PreciousMetalsEngine.calcNecklaceLength(d(p1), optA)
        "nk_chain_weight" -> PreciousMetalsEngine.calcChainWeight(d(p1), d(p2), d(p3), d(p4), dOr(p5, 1.0))
        "nk_chain_len_wt" -> PreciousMetalsEngine.calcChainLengthWeight(d(p1), d(p2), d(p3), flagA)
        "nk_diamond_riviere" -> PreciousMetalsEngine.calcDiamondRiviere(d(p1), dOr(p2, 12.0), d(p3), dOr(p4, d(p3)), dOr(p5, 0.8), flagA)
        "nk_graduated_layout" -> PreciousMetalsEngine.calcGraduatedLayout(dOr(p1, 0.0).toInt(), d(p2), d(p3), dOr(p4, 0.6), dOr(p5, 3.52))
        "nk_bead_strand" -> PreciousMetalsEngine.calcBeadStrand(d(p1), d(p2), dOr(p3, d(p2)), flagA, dOr(p4, 0.4), dOr(p5, 12.0), dOr(p6, 2.72))
        "nk_multi_strand" -> PreciousMetalsEngine.calcMultiStrand(d(p1), dOr(p2, 2.0).toInt(), dOr(p3, 25.4), d(p4), dOr(p5, 0.4), dOr(p6, 14.0), dOr(p7, 2.72))
        "nk_resize" -> PreciousMetalsEngine.calcNecklaceResize(d(p1), d(p2), dOr(p3, 0.0), d(p4))
        "er_diamond_stud" -> PreciousMetalsEngine.calcDiamondStud(d(p1), flagA)
        "er_hoop_weight" -> PreciousMetalsEngine.calcHoopWeight(d(p1), d(p2), dOr(p3, 0.0), dOr(p4, 330.0), d(p5))
        "er_inside_out_hoop" -> PreciousMetalsEngine.calcInsideOutHoop(d(p1), d(p2), d(p3), dOr(p4, 0.5), d(p5))
        "er_pair_calc" -> PreciousMetalsEngine.calcEarringPair(dOr(p1, 0.0), dOr(p2, 0.0))
        "er_matching_assist" -> PreciousMetalsEngine.calcEarringMatching(d(p1), d(p2), d(p3), d(p4), d(p5), d(p6), d(p7), d(p8))
        "rg_band_weight" -> PreciousMetalsEngine.calcRingBandWeight(d(p1), d(p2), d(p3), optA, d(p5))
        "rg_resize" -> PreciousMetalsEngine.calcRingResize(d(p1), d(p2), d(p3), d(p4), d(p5))
        "rg_eternity" -> PreciousMetalsEngine.calcEternityBand(d(p1), dOr(p2, 1.8), d(p3), dOr(p4, 0.35), d(p5))
        "rg_half_eternity" -> PreciousMetalsEngine.calcHalfEternity(d(p1), dOr(p5, 1.8), d(p2), d(p3), dOr(p4, 0.35), d(p6))
        "rg_halo" -> PreciousMetalsEngine.calcHaloStones(optA, d(p1), d(p2), dOr(p3, 0.3), d(p4), dOr(p5, 0.25), d(p6))
        "rg_pave" -> PreciousMetalsEngine.calcPaveStones(d(p1), d(p2), d(p3), dOr(p4, 0.25), d(p5))
        "rg_channel" -> PreciousMetalsEngine.calcChannelSetting(d(p1), d(p2), dOr(p3, 0.1), d(p4))
        "rg_bezel" -> PreciousMetalsEngine.calcBezelMetal(d(p1), if (flagA) d(p2) else d(p1), flagA, d(p3), d(p5), d(p4))
        "mf_wire_weight" -> PreciousMetalsEngine.calcWireWeight(optA, d(p1), dOr(p2, d(p1)), d(p3), d(p4))
        "mf_wire_gauge" -> PreciousMetalsEngine.calcWireGauge(dataset, d(p1), optA)
        "mf_sheet_weight" -> PreciousMetalsEngine.calcSheetWeight(d(p1), d(p2), d(p3), d(p4))
        "mf_tube_weight" -> PreciousMetalsEngine.calcTubeWeight(d(p1), d(p2), d(p3), d(p4))
        "mf_wax_to_metal" -> PreciousMetalsEngine.calcWaxToMetal(d(p1), d(p2), d(p3), dOr(p4, 8.0))
        "mf_casting_shrink" -> PreciousMetalsEngine.calcCastingShrinkage(d(p1), d(p2))
        "mf_casting_yield" -> PreciousMetalsEngine.calcCastingYield(d(p1), d(p2), d(p3))
        "mf_metal_volume" -> PreciousMetalsEngine.calcMetalVolume(d(p1), d(p2), flagA)
        "mf_jump_ring" -> PreciousMetalsEngine.calcJumpRing(d(p1), d(p2), dOr(p3, 1.0).toInt(), d(p4))
        "mf_material_cost" -> PreciousMetalsEngine.calcMaterialCost(dOr(p1, 0.0), dOr(p2, 0.0), dOr(p3, 0.0), dOr(p4, 0.0), dOr(p5, 0.0), dOr(p6, 0.0), dOr(p7, 0.0), dOr(p8, 0.0), optA)
        "mf_jewelry_pricing" -> PreciousMetalsEngine.calcJewelryPricing(d(p1), d(p2), d(p3), optA)
        "pl_thickness_conv" -> PreciousMetalsEngine.calcCoatingThickness(d(p1), optA)
        "pl_metal_qty" -> PreciousMetalsEngine.calcPlatingQuantity(d(p1), d(p2), d(p3))
        "pl_surface_area" -> PreciousMetalsEngine.calcSurfaceArea(optA, d(p1), dOr(p2, 0.0), dOr(p3, 0.0), dOr(p4, 1.0))
        "pl_material_cost" -> PreciousMetalsEngine.calcPlatingMaterialCost(d(p1), d(p2), d(p3), d(p4), dOr(p5, 15.0), optA)
        "pl_current_density" -> PreciousMetalsEngine.calcCurrentDensity(d(p1), d(p2), flagA)
        "pl_deposition_time" -> PreciousMetalsEngine.calcDepositionTime(d(p1), d(p2), d(p3), d(p4), dOr(p5, 1.0).toInt(), d(p6), d(p7))
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { opt ->
            FilterChip(selected = selected == opt, onClick = { onSelect(opt) }, label = { Text(opt) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencyChips(selected: String, onSelect: (String) -> Unit) {
    OptionChips(listOf("USD", "EUR", "GBP", "CAD", "AUD", "CHF", "AED"), selected, onSelect)
}

private fun defaultP1(id: String) = when (id) {
    "pm_value", "pm_pure_content", "pm_alloy_dilution", "pm_alloy_enrichment", "pm_mixed_karat", "pm_scrap_parcel", "pm_refining_return", "pm_net_weight", "pm_purchase_offer" -> "10.0"
    "pm_karat_fineness" -> "18"
    "pm_alloy_prep" -> "20.0"
    "pm_weight_conv" -> "1.0"
    "pm_density_est" -> "75"
    "pm_replacement" -> "5.0"
    "pm_solder_comp" -> "18"
    "br_size_conv" -> "165"
    "br_bangle_size", "br_bangle_weight" -> "62"
    "br_tennis", "br_link", "br_beaded", "br_resize" -> "177.8"
    "nk_length_ref" -> "18"
    "nk_chain_weight", "nk_chain_len_wt" -> "45"
    "nk_diamond_riviere" -> "406.4"
    "nk_graduated_layout" -> "35"
    "nk_bead_strand", "nk_multi_strand", "nk_resize" -> "457.2"
    "er_diamond_stud" -> "1.0"
    "er_hoop_weight", "er_inside_out_hoop" -> "25"
    "er_pair_calc" -> "2.4"
    "er_matching_assist" -> "6.50"
    "rg_band_weight", "rg_resize", "rg_eternity", "rg_half_eternity" -> "17.35"
    "rg_halo", "rg_bezel" -> "8.0"
    "rg_pave" -> "18.0"
    "rg_channel" -> "22.0"
    "mf_wire_weight" -> "1.5"
    "mf_wire_gauge" -> "18"
    "mf_sheet_weight" -> "50"
    "mf_tube_weight" -> "4.0"
    "mf_wax_to_metal" -> "1.2"
    "mf_casting_shrink" -> "17.35"
    "mf_casting_yield" -> "35.0"
    "mf_metal_volume" -> "8.0"
    "mf_jump_ring" -> "5.0"
    "mf_material_cost" -> "6.5"
    "mf_jewelry_pricing" -> "450"
    "pl_thickness_conv" -> "2.5"
    "pl_metal_qty", "pl_material_cost", "pl_current_density", "pl_deposition_time" -> "10.0"
    "pl_surface_area" -> "17.35"
    else -> "10.0"
}

private fun defaultP2(id: String) = when (id) {
    "pm_value", "pm_pure_content", "pm_alloy_prep", "pm_alloy_dilution", "pm_mixed_karat", "pm_scrap_parcel", "pm_refining_return", "pm_purchase_offer" -> "750"
    "pm_alloy_enrichment" -> "585"
    "pm_density_est" -> "12.5"
    "pm_replacement" -> "15.58"
    "pm_net_weight" -> "1.50"
    "pm_solder_comp" -> "5.0"
    "br_bangle_size", "br_bangle_weight" -> "52"
    "br_tennis", "br_link", "br_beaded" -> "10"
    "br_resize" -> "190.5"
    "nk_chain_weight" -> "0.35"
    "nk_chain_len_wt" -> "14.5"
    "nk_diamond_riviere" -> "12"
    "nk_graduated_layout" -> "5.0"
    "nk_bead_strand" -> "8.0"
    "nk_multi_strand" -> "2"
    "nk_resize" -> "508.0"
    "er_hoop_weight" -> "2.5"
    "er_inside_out_hoop" -> "2.8"
    "er_pair_calc" -> "0.50"
    "er_matching_assist" -> "6.48"
    "rg_band_weight" -> "4.0"
    "rg_resize" -> "18.19"
    "rg_eternity" -> "1.8"
    "rg_half_eternity" -> "180"
    "rg_halo", "rg_bezel" -> "6.0"
    "rg_pave" -> "4.0"
    "rg_channel" -> "2.5"
    "mf_wire_weight" -> "1.0"
    "mf_sheet_weight" -> "20"
    "mf_tube_weight" -> "0.5"
    "mf_wax_to_metal" -> "0.98"
    "mf_casting_shrink" -> "2.5"
    "mf_casting_yield" -> "18.5"
    "mf_metal_volume" -> "15.58"
    "mf_jump_ring" -> "1.2"
    "mf_material_cost" -> "68"
    "mf_jewelry_pricing" -> "1.5"
    "pl_metal_qty", "pl_material_cost", "pl_deposition_time" -> "0.5"
    "pl_surface_area" -> "4.0"
    "pl_current_density" -> "0.5"
    else -> "10.0"
}

private fun defaultP3(id: String) = when (id) {
    "pm_value", "pm_refining_return", "pm_purchase_offer" -> "2650"
    "pm_alloy_prep" -> "50"
    "pm_alloy_dilution" -> "585"
    "pm_alloy_enrichment" -> "750"
    "pm_mixed_karat", "pm_scrap_parcel" -> "5.0"
    "pm_density_est" -> "12.5"
    "pm_replacement" -> "20.70"
    "pm_net_weight" -> "0.15"
    "br_bangle_weight" -> "5.0"
    "br_tennis" -> "3.0"
    "br_link" -> "8.0"
    "br_resize" -> "6.5"
    "br_beaded" -> "0.3"
    "nk_chain_weight" -> "13.07"
    "nk_chain_len_wt" -> "50"
    "nk_diamond_riviere" -> "4.0"
    "nk_graduated_layout" -> "2.5"
    "nk_bead_strand" -> "6.0"
    "nk_multi_strand" -> "25.4"
    "nk_resize" -> "18.0"
    "er_hoop_weight" -> "0.4"
    "er_inside_out_hoop" -> "2.0"
    "er_matching_assist" -> "3.98"
    "rg_band_weight" -> "1.8"
    "rg_resize" -> "3.0"
    "rg_eternity", "rg_half_eternity" -> "2.5"
    "rg_halo" -> "0.3"
    "rg_pave" -> "1.3"
    "rg_channel" -> "0.1"
    "rg_bezel" -> "2.5"
    "mf_wire_weight", "mf_tube_weight" -> "100"
    "mf_sheet_weight" -> "1.0"
    "mf_wax_to_metal" -> "15.58"
    "mf_casting_yield" -> "15.8"
    "mf_jump_ring" -> "50"
    "mf_material_cost" -> "8"
    "mf_jewelry_pricing" -> "2.2"
    "pl_metal_qty", "pl_material_cost", "pl_deposition_time" -> "12.41"
    "pl_surface_area" -> "1.8"
    else -> "1.0"
}

private fun defaultP4(id: String) = when (id) {
    "pm_alloy_enrichment" -> "999.9"
    "pm_mixed_karat", "pm_scrap_parcel" -> "585"
    "pm_density_est" -> "0"
    "pm_refining_return" -> "98"
    "pm_purchase_offer" -> "20"
    "br_bangle_weight" -> "3.0"
    "br_tennis" -> "0.8"
    "br_link" -> "0.65"
    "br_resize" -> "0.55"
    "br_beaded" -> "10"
    "nk_chain_weight" -> "15.58"
    "nk_diamond_riviere" -> "2.5"
    "nk_graduated_layout" -> "0.6"
    "nk_bead_strand" -> "0.4"
    "nk_multi_strand" -> "7.5"
    "nk_resize" -> "6.0"
    "er_hoop_weight" -> "330"
    "er_inside_out_hoop" -> "0.5"
    "er_matching_assist" -> "1.01"
    "rg_resize" -> "1.8"
    "rg_eternity", "rg_half_eternity" -> "0.35"
    "rg_halo" -> "1.3"
    "rg_pave" -> "0.25"
    "rg_channel" -> "0.10"
    "rg_bezel", "mf_wire_weight", "mf_sheet_weight", "mf_tube_weight", "mf_jump_ring" -> "15.58"
    "mf_wax_to_metal" -> "8.0"
    "mf_material_cost" -> "320"
    "pl_surface_area" -> "1.2"
    "pl_material_cost" -> "210"
    "pl_deposition_time" -> "102.9055"
    else -> "0"
}

private fun defaultP5(id: String) = when (id) {
    "pm_density_est" -> "12.02"
    "pm_scrap_parcel" -> "2650"
    "pm_refining_return" -> "35"
    "pm_purchase_offer" -> "0"
    "br_bangle_weight" -> "0.6"
    "br_tennis" -> "0.10"
    "br_link" -> "1.4"
    "br_beaded" -> "2.65"
    "nk_chain_weight" -> "1.0"
    "nk_diamond_riviere" -> "0.8"
    "nk_graduated_layout" -> "3.52"
    "nk_bead_strand" -> "12"
    "nk_multi_strand" -> "0.4"
    "er_hoop_weight", "rg_band_weight", "rg_resize" -> "15.58"
    "er_inside_out_hoop" -> "0.03"
    "er_matching_assist" -> "6.54"
    "rg_eternity" -> "0.06"
    "rg_half_eternity" -> "1.8"
    "rg_halo" -> "0.25"
    "rg_pave" -> "0.01"
    "rg_bezel" -> "0.6"
    "mf_material_cost" -> "25"
    "pl_material_cost" -> "15"
    "pl_deposition_time" -> "3"
    else -> "0"
}

private fun defaultP6(id: String) = when (id) {
    "br_bangle_weight" -> "15.58"
    "nk_bead_strand" -> "2.72"
    "nk_multi_strand" -> "14"
    "er_matching_assist" -> "6.50"
    "rg_half_eternity" -> "0.06"
    "rg_halo" -> "0.01"
    "mf_material_cost" -> "3.5"
    "pl_deposition_time" -> "0.5"
    else -> "0"
}

private fun defaultP7(id: String) = when (id) {
    "nk_multi_strand" -> "2.72"
    "er_matching_assist" -> "4.02"
    "mf_material_cost" -> "65"
    "pl_deposition_time" -> "80"
    else -> "0"
}

private fun defaultP8(id: String) = when (id) {
    "er_matching_assist" -> "1.03"
    "mf_material_cost" -> "40"
    else -> "0"
}

private fun defaultOptA(id: String) = when (id) {
    "pm_value", "pm_scrap_parcel", "pm_refining_return", "pm_purchase_offer", "mf_material_cost", "mf_jewelry_pricing", "pl_material_cost" -> "USD"
    "pm_karat_fineness" -> "Karat"
    "pm_weight_conv" -> "ozt"
    "pm_solder_comp" -> "Medium"
    "br_size_conv" -> "Comfort"
    "br_bangle_weight" -> "D-Shape / Half-Round"
    "nk_length_ref" -> "in"
    "rg_band_weight" -> "Comfort-Fit / Court"
    "rg_halo" -> "Oval"
    "mf_wire_weight" -> "Round"
    "mf_wire_gauge" -> "AWG"
    "pl_thickness_conv" -> "µm"
    "pl_surface_area" -> "Ring Band (ID, W, T)"
    else -> ""
}

private fun defaultFlagA(id: String) = when (id) {
    "br_bangle_size", "nk_chain_len_wt", "nk_diamond_riviere", "er_diamond_stud", "rg_bezel", "mf_metal_volume", "pl_current_density" -> true
    else -> false
}
