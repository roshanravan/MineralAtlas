package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class Toolkit(val label: String, val description: String) {
    Gravity("Specific Gravity Calculator", "Calculate hydrostatic specific gravity"),
    Birefringence("Birefringence Calculator", "Compare paired refractive-index readings"),
    Carats("Gemstone Weight Estimator", "Estimate carats from dimensions and specific gravity"),
    Formula("Molar Mass Calculator", "Calculate the composition and mass of a formula"),
    Units("Unit Converter", "Convert mass, length, density and temperature"),
    Index("Refractive Index Lookup", "Find candidates using optical measurements"),
    Compare("Mineral Comparison", "Compare up to four mineral profiles"),
    Mohs("Mohs Hardness Scale", "Explore the ten hardness standards"),
    Elements("Periodic Table", "Browse all 118 elements and find minerals by composition"),
    Crystals("Crystal Systems", "Compare unit cells and symmetry"),
    Optics("Optical Properties", "Review optical properties and terminology"),
    Glossary("Gem & Mineral Dictionary", "Look up mineralogical and gemological terms"),
    Cabochon("Cabochon Weight Estimator", "Estimate supported round and oval domes"),
    Calibrated("Calibrated Size & Weight", "Commercial calibrated sizes, published tables and gemstone comparisons"),
    ReverseWeight("Reverse Weight Calculator", "Estimate overall or missing dimensions from target carat weight"),
    Parcel("Melee and Parcel Calculator", "Total weight by stone count and group"),
    CriticalAngle("Critical Angle Calculator", "Calculate the angle for a boundary between two media"),
    RingSize("Ring Size Converter", "Look up regional sizes and inside dimensions"),
    ColorReference("Hue, Tone and Saturation", "Compare illustrative color progressions"),
    CutLibrary("Diamond Shapes & Cuts", "50 Classic pinkish illustrations (49 side profiles) + 2,297 technical drawings, styles & table %"),
    FancyDiamondLab("Fancy Color Diamond Lab", "GIA 27-hue explorer, description builder, types, screening & G&G studies"),
    PearlLab("Pearl Laboratory", "GIA 7 Value Factors, 19-hue color lab, shapes, weight & strand calculators, species & ID"),
    JewelryHistory("Jewelry History Atlas", "42 Western & global periods, timeline, comparison, historical diamond cut evolution & houses"),
    PeriodAssistant("Period Identification Assistant", "Evidence-based historical jewelry period, revival & composite examination assistant"),
    KnowledgeMaps("Interactive Knowledge Maps", "12 structured interactive mind maps & timelines (748 searchable nodes) with canonical tool links"),
    TradeColorTerms("Gemstone Trade Color Terminology", "16 documented trade color terms (Pigeon's Blood, Royal Blue, Padparadscha, Paraíba), lab criteria & ethics"),
    GemstoneEncyclopedia("Gemstone Encyclopedia & Comparison", "91 verified gemstone species & varieties with RI/SG/DR filtering, side-by-side separation & care advisor"),
    TreatmentsSynthetics("Treatments, Synthetics & Simulants", "AGTA/CIBJO enhancement code decoder, Emerald filler triage & Natural vs. Synthetic/Simulant separation"),
    OriginsPhenomena("Gemstone Origins & Optical Phenomena", "36 world deposits, geological comparison, Power of Provenance audit & 14 optical phenomena with diagrams"),
    OpticsLab("Spectroscopy, UV & Refractometer Lab", "30 visible spectra (400–700 nm), 32 LWUV/SWUV profiles & interactive 1.30–1.81 gemological refractometer"),
    DiamondGrading("Diamond Grading & Screening Lab", "D–Z color, FL–I3 clarity, live trigonometric cut proportions cross-section, Types IaA–IIb & LGD screening"),
    DiamondPriceCalculator("Diamond Price Calculator", "Exact-decimal bidirectional pricing, quick presets, authorized CSV import, price matrix & memory"),
    DiamondRecutPlanner("Diamond Recut & Yield Planner", "Round Brilliant geometry, idealized 2D/3D containment, modeled yield range, commercial thresholds & financial recut analysis"),
    ColoredStoneClarity("Colored Stone Clarity & Cut Quality", "Type I/II/III clarity lookup (63 gems), cutting quality evaluator (windowing/extinction/bulge) & shared inclusion plotter"),
    InclusionPlotter("Gemstone & Diamond Inclusion Plotter", "Unified Diamond, Colored Stone & Custom dual Crown/Pavilion plotter with 446 verified pairs, culet/table filters, personal defaults, freehand & PNG/SVG/PDF export"),
    ExaminationWorkbench("Professional Examination Workbench", "Unified offline multi-stone & multi-metal dossier, condition/damage/repairs log, provenance, attachments, cost worksheet & PDF/JSON export"),
    PreciousMetalsLab("Precious Metals & Jeweler's Lab", "60 validated calculators (precious metals, bracelets, necklaces, earrings, rings, casting, Faraday plating) & metallurgy reference"),
    JewelryDesignAtlas("Jewelry Design, Settings & Anatomy", "208 illustrated profiles (styles, settings, finishes, plating, chains, clasps, techniques & enameling), 10 interactive anatomy diagrams, Periods of Vintage & Estate Jewelry & Description Builder"),
    BirthstonesTraditions("Birthstones, Anniversaries & Traditions", "Modern, traditional & regional birthstones, 31 wedding anniversaries, zodiac/planetary/day lore & interactive gift finders"),
    OpalLab("Opal Laboratory", "Opal-A/CT/C vs. commercial classification, N1–N9 tone, play-of-color vs. matrix patterns, hydrophane safety & assembled schematics"),
    TradeDisclosure("Trade Disclosure & Misnomer Checker", "U.S. FTC 16 CFR Part 23 advisory rules, treatment contradiction checks & misnomer cautions"),
    DealerWorkbench("Dealer Inventory, Memo & Consignment", "Shared-record inventory, incoming/outgoing memo & consignment ledger, parcel reconciliation, ownership vs. custody & settlements"),
    TradeCredit("Trade Credit & Counterparty Risk", "Checked integer exposure ledger, historical as-of aging, partial memo-to-invoice conversion & multi-currency totals"),
    BrokerageContract("Brokerage & Trade Contract", "Flat, progressive & whole-amount commission schedules, largest-remainder multi-broker splits & evidence-reconciled settlement"),
    AmlKycCompanion("AML / KYC Companion", "Structured zero-free-text organizational KYC checklists, scoped encrypted vault references & user-defined threshold flags"),
    MultiLabComparator("Multi-Lab Report Comparator", "Side-by-side structured gemological report comparison with verbatim observation states & user-defined tolerance parameters"),
    HelpCenter("Offline Help Center & User Guide", "22-category searchable offline help, formulas, limitations & 18 verified practical examples"),
    TestingAssistant("In-App Testing Assistant", "14-category structured physical-device checklist (120 cases) with status tracking & TXT/CSV/JSON/PDF export")
}

internal val laboratoryGroups = listOf(
    "Specialized laboratories" to listOf(Toolkit.ExaminationWorkbench, Toolkit.DealerWorkbench, Toolkit.TradeCredit, Toolkit.BrokerageContract, Toolkit.AmlKycCompanion, Toolkit.MultiLabComparator, Toolkit.OpalLab, Toolkit.TradeDisclosure, Toolkit.PreciousMetalsLab, Toolkit.JewelryDesignAtlas, Toolkit.InclusionPlotter, Toolkit.FancyDiamondLab, Toolkit.DiamondGrading, Toolkit.DiamondPriceCalculator, Toolkit.DiamondRecutPlanner, Toolkit.ColoredStoneClarity, Toolkit.PearlLab, Toolkit.OpticsLab, Toolkit.GemstoneEncyclopedia, Toolkit.TreatmentsSynthetics, Toolkit.OriginsPhenomena, Toolkit.TradeColorTerms, Toolkit.JewelryHistory, Toolkit.BirthstonesTraditions, Toolkit.PeriodAssistant, Toolkit.KnowledgeMaps),
    "Weight and dimensions" to listOf(Toolkit.Carats, Toolkit.Cabochon, Toolkit.Calibrated, Toolkit.ReverseWeight, Toolkit.Parcel),
    "Scientific calculators" to listOf(Toolkit.Gravity, Toolkit.Birefringence, Toolkit.CriticalAngle,
        Toolkit.RingSize, Toolkit.Formula, Toolkit.Units),
    "Identification and analysis" to listOf(Toolkit.Index, Toolkit.Compare),
    "Scientific references" to listOf(Toolkit.ColorReference, Toolkit.CutLibrary, Toolkit.Glossary,
        Toolkit.Mohs, Toolkit.Elements, Toolkit.Crystals, Toolkit.Optics)
)

@Composable
internal fun ToolkitMenu(
    pins: List<Toolkit>,
    onPins: (List<Toolkit>) -> Unit,
    homePinnedIds: Set<String> = emptySet(),
    onToggleHomePin: (String) -> Unit = {},
    onTool: (Toolkit) -> Unit,
    onSearch: () -> Unit = {},
) {
    ToolPage {
        UniversalSearchBarTrigger(
            placeholder = "Find any calculator, lab or reference...",
            onClick = onSearch,
        )
        PinnedTools(PinSurface.Tools, pins, onPins, onTool)
        laboratoryGroups.forEach { (group, tools) ->
            Text(group, style = MaterialTheme.typography.titleLarge)
            tools.forEach { tool ->
                val featureId = remember(tool) { featureIdForToolkit(tool) }
                OutlinedCard(onClick = { onTool(tool) }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(tool.label) },
                        supportingContent = { Text(tool.description) },
                        leadingContent = { ScienceIcon(tool.glyph, Modifier.size(30.dp)) },
                        trailingContent = {
                            PinToggleIconButton(
                                isPinned = featureId in homePinnedIds,
                                label = tool.label,
                                onToggle = { onToggleHomePin(featureId) },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToolPage(content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content) }
    }
}

internal data class ClipboardCopySpec(
    val label: String,
    val text: String,
    val sensitive: Boolean,
    val shouldMarkExtraIsSensitive: Boolean,
)

internal fun buildClipboardCopySpec(
    label: String,
    text: String,
    sensitive: Boolean = false,
    sdkInt: Int = Build.VERSION.SDK_INT,
): ClipboardCopySpec = ClipboardCopySpec(
    label = label,
    text = text,
    sensitive = sensitive,
    shouldMarkExtraIsSensitive = sensitive && sdkInt >= 33,
)

internal fun copyTextToClipboard(
    context: Context,
    label: String,
    value: String,
    sensitive: Boolean = false,
    confirmationMessage: String = "$label copied",
) {
    val clip = ClipData.newPlainText(label, value)
    if (sensitive && Build.VERSION.SDK_INT >= 33) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
    Toast.makeText(context, confirmationMessage, Toast.LENGTH_SHORT).show()
}

@Composable
internal fun CopyValue(
    value: String,
    label: String = "Copy result",
    sensitive: Boolean = false,
) {
    val context = LocalContext.current
    TextButton(
        onClick = { copyTextToClipboard(context, label, value, sensitive = sensitive) },
        modifier = Modifier.heightIn(min = 48.dp),
    ) { NoWrapLabel(label) }
}

@Composable
private fun Numeric(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Composable
internal fun <T> ToolChoice(label: String, options: List<T>, selected: T, display: (T) -> String, change: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text("$label · ${display(selected)}") }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(display(option)) }, onClick = { change(option); expanded = false })
            }
        }
    }
}

@Composable
private fun Result(value: String?, invalid: Boolean, message: String) {
    if (invalid) Text(message, color = MaterialTheme.colorScheme.error)
    if (value != null) {
        SelectionContainerText(value)
        CopyValue(value)
    }
}

@Composable
internal fun SelectionContainerText(value: String) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun GravityTool(repository: ScienceRepository, onOpen: (Long) -> Unit,
    onIdentify: (Double, Double) -> Unit, onAtlas: (Double, Double) -> Unit) = ToolPage {
    DictionaryLink("Specific gravity")
    var air by rememberSaveable { mutableStateOf("") }
    var wet by rememberSaveable { mutableStateOf("") }
    var liquid by rememberSaveable { mutableStateOf("1.000") }
    var tolerance by rememberSaveable { mutableStateOf("0.05") }
    var unit by rememberSaveable { mutableStateOf("g") }
    val a = scientificNumber(air)
    val w = scientificNumber(wet)
    val l = scientificNumber(liquid)
    val t = scientificNumber(tolerance)?.takeIf { it >= 0 }
    val gravity = if (a != null && w != null && l != null) hydrostaticGravity(a, w, l) else null
    var lookup by rememberSaveable { mutableStateOf(false) }
    ToolChoice("Common unit", listOf("g", "ct", "mg", "oz t"), unit, { it }) { unit = it }
    Numeric("Weight in air ($unit)", air) { air = it }
    Numeric("Apparent weight in liquid ($unit)", wet) { wet = it }
    Numeric("Liquid specific gravity", liquid) { liquid = it }
    Text("Water Temperature Correction & Reference Liquids:", style = MaterialTheme.typography.labelMedium)
    ResponsiveChipFlow {
        listOf(18.0, 20.0, 22.0, 25.0).forEach { tc ->
            val rho = ScientificEnhancementsEngine.waterDensityAtCelsius(tc)
            AssistChip(
                onClick = { liquid = String.format(Locale.US, "%.4f", rho) },
                label = { NoWrapLabel("${tc.toInt()}°C (${String.format(Locale.US, "%.4f", rho)})") },
            )
        }
    }
    ResponsiveChipFlow {
        listOf("Salt 1.08" to "1.0800", "SPT 2.89" to "2.8900", "MI 3.32*" to "3.3200").forEach { (lbl, sgVal) ->
            AssistChip(onClick = { liquid = sgVal }, label = { NoWrapLabel(lbl) })
        }
    }
    Text("*Heavy liquids such as bromoform & methylene iodide are toxic — use fume hood/PPE; sodium polytungstate (SPT) is a non-toxic alternative.", style = MaterialTheme.typography.bodySmall)
    Numeric("Lookup tolerance (± SG)", tolerance) { tolerance = it }
    Result(gravity?.let { "${decimal(it)} SG" }, air.isNotBlank() && wet.isNotBlank() && gravity == null,
        "Enter positive weights with the immersed weight below the air weight and a positive liquid SG.")
    if (t == null) Text("Enter a nonnegative lookup tolerance.", color = MaterialTheme.colorScheme.error)
    Button(onClick = { lookup = true }, enabled = gravity != null && t != null) { Text("Find verified SG references") }
    if (gravity != null && t != null && gravity in AtlasNumber.SG.limits && t <= 29.9) {
        OutlinedButton(onClick = { onIdentify(gravity, t) }) { Text("Send SG to Identify") }
        OutlinedButton(onClick = { onAtlas(gravity, t) }) { Text("Filter Gem Property Atlas by SG") }
    }
    if (lookup && gravity != null && t != null) {
        val matches = gravityMatches(gravity, t)
        if (matches.isEmpty()) Text("No compatible values in the verified SG references.")
        for (ref in matches) {
            Text("${ref.mineral} · ${ref.range.display()} SG")
            MineralReferenceLink(repository, ref.mineral, onOpen)
        }
        if (matches.isNotEmpty()) {
            SourceAttributionLine(matches.map { parseSourceReference(it.source) })
        }
    }
    Text("SG is dimensionless. Density uses mass per volume. Mountings contribute their own weight and buoyancy. " +
        "Trapped air, porosity, contact with the vessel, inconsistent liquid temperature and balance error can bias results.")
}

@Composable
internal fun BirefringenceTool(onTransfer: (Double) -> Unit, onLookup: (Double) -> Unit, onAtlas: (Double) -> Unit) = ToolPage {
    DictionaryLink("Birefringence")
    var low by rememberSaveable { mutableStateOf("") }
    var high by rememberSaveable { mutableStateOf("") }
    Numeric("Lowest measured RI", low) { low = it }
    Numeric("Highest measured RI", high) { high = it }
    val a = scientificNumber(low)
    val b = scientificNumber(high)
    val result = if (a == null || b == null) null else birefringence(a, b)
    Result(result?.let { String.format(Locale.ROOT, "%.4f", it) },
        low.isNotBlank() && high.isNotBlank() && result == null, "Enter ordered readings between 1 and 5.")
    if (result != null) {
        Button(onClick = { onLookup(result) }) { Text("Find compatible minerals") }
        OutlinedButton(onClick = { onTransfer(result) }) { Text("Send to Identify") }
        TextButton(onClick = { onAtlas(result) }) { Text("Filter Atlas by birefringence") }
    }
    Text("Use paired measurements from the same specimen. Orientation can reduce the observed difference below the maximum birefringence.")
}

@Composable
internal fun ConverterTool() = ToolPage {
    var family by rememberSaveable { mutableStateOf(UnitFamily.Mass) }
    var from by rememberSaveable { mutableIntStateOf(0) }
    var to by rememberSaveable { mutableIntStateOf(1) }
    var input by rememberSaveable { mutableStateOf("") }
    ToolChoice("Quantity", UnitFamily.entries, family, { it.label }) { family = it; from = 0; to = 1 }
    val indices = family.units.indices.toList()
    ToolChoice("From", indices, from, { family.units[it].label }) { from = it }
    ToolChoice("To", indices, to, { family.units[it].label }) { to = it }
    TextButton(onClick = { val previous = from; from = to; to = previous }) { Text("Swap units") }
    Numeric("Value", input) { input = it }
    val unit = family.units[to]
    val value = scientificNumber(input)?.let { convertUnit(it, family.units[from], unit, family) }
    Result(value?.let { "${decimal(it, 9)} ${unit.label}" }, input.isNotBlank() && value == null,
        "Enter a finite value in range. Temperatures must be at or above absolute zero.")
}

@Composable
internal fun rememberElements(): List<ElementReference> {
    val resources = LocalResources.current
    return remember(resources) { resources.openRawResource(R.raw.element_reference).bufferedReader()
        .use { readElements(it.lineSequence()) } }
}

@Composable
internal fun FormulaTool(initial: String) = ToolPage {
    var input by rememberSaveable(initial) { mutableStateOf(initial) }
    val elements = rememberElements()
    OutlinedTextField(input, { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Chemical formula") },
        supportingText = { Text("Example · CuSO₄·5H₂O") })
    val parsed = remember(input) { parseFormula(input) }
    when (parsed) {
        is FormulaResult.Invalid -> if (input.isNotBlank()) Text(parsed.reason, color = MaterialTheme.colorScheme.error)
        is FormulaResult.Parsed -> {
            val result = remember(parsed, elements) { molarMass(parsed, elements) }
            if (result == null) Text("A standard atomic weight is unavailable for at least one element.")
            else {
                Result("${decimal(result.total, 4)} g/mol", false, "")
                for (row in result.composition) Text("${row.symbol} · ${decimal(row.count)} atoms · ${decimal(100 * row.mass / result.total, 3)} mass %")
                CopyValue(input, "Copy formula")
            }
        }
    }
}

@Composable
internal fun OpticalLookup(repository: ScienceRepository, initialBirefringence: String, onOpen: (Long) -> Unit) {
    var low by rememberSaveable { mutableStateOf("") }
    var high by rememberSaveable { mutableStateOf("") }
    var tolerance by rememberSaveable { mutableStateOf("0.005") }
    var biref by rememberSaveable(initialBirefringence) { mutableStateOf(initialBirefringence) }
    var character by rememberSaveable { mutableStateOf("unknown") }
    var sign by rememberSaveable { mutableStateOf("unknown") }
    var strict by rememberSaveable { mutableStateOf(true) }
    val catalog by produceState<List<IdentificationRecord>?>(null, repository) { value = repository.identificationCatalog().orEmpty() }
    val index = parseReading(Diagnostic.RefractiveIndex, low, high, tolerance)
    val birefReading = parseReading(Diagnostic.Birefringence, biref, "", "")
    val input = remember(index, birefReading, character, sign) {
        buildMap {
            index?.let { put(Diagnostic.RefractiveIndex, it) }
            birefReading?.let { put(Diagnostic.Birefringence, it) }
            if (character != "unknown") put(Diagnostic.OpticalCharacter, Observation.Terms(setOf(character)))
            if (sign != "unknown") put(Diagnostic.OpticSign, Observation.Terms(setOf(sign)))
        }
    }
    val invalid = ((low.isNotBlank() || high.isNotBlank()) && index == null) || (biref.isNotBlank() && birefReading == null)
    val results by produceState(emptyList<IdentificationResult>(), input, strict, catalog, invalid) {
        value = if (invalid) emptyList() else withContext(Dispatchers.Default) { identify(catalog.orEmpty(), input, strict) }
    }
    var lowEvidence by rememberSaveable { mutableStateOf(false) }
    val (supported, limited) = remember(results) { results.partition { !it.lowEvidence } }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Numeric("RI reading or minimum", low) { low = it }
            Numeric("RI maximum (optional)", high) { high = it }
            Numeric("RI tolerance (±)", tolerance) { tolerance = it }
            Numeric("Birefringence (optional)", biref) { biref = it }
            ToolChoice("Optical character", listOf("unknown", "isotropic", "uniaxial", "biaxial"), character, { it }) { character = it }
            ToolChoice("Optic sign", listOf("unknown", "positive", "negative"), sign, { it }) { sign = it }
            FilterChip(strict, { strict = !strict }, { Text(if (strict) "Strict compatibility" else "Flexible compatibility") })
            if (invalid) Text("Check the measurement range and tolerance.", color = MaterialTheme.colorScheme.error)
            if (catalog?.isEmpty() == true) Text("The private scientific catalog is required.")
            if (catalog == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("${supported.size} supported candidates · ${limited.size} low evidence")
            if (limited.isNotEmpty()) TextButton(onClick = { lowEvidence = !lowEvidence }) {
                Text(if (lowEvidence) "Show supported candidates" else "Show low-evidence candidates")
            }
        }
        items(if (lowEvidence) limited else supported, key = { it.record.mineral.id }) { result ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            OutlinedCard {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(result.record.mineral.name, style = MaterialTheme.typography.titleMedium)
                    Text("${result.quality} · ${result.comparable}/${result.evidence.size} comparable")
                    TextButton(onClick = { expanded = !expanded }) { Text("Match explanation") }
                    if (expanded) result.evidence.forEach {
                        Text("${it.property.label} · ${it.status.label} · ${it.recorded?.display ?: "Unavailable"}")
                        it.recorded?.source?.let { source ->
                    SourceAttributionLine(listOf(parseSourceReference(source)))
                }
                    }
                    TextButton(onClick = { onOpen(result.record.mineral.id) }) { Text("Open mineral profile") }
                }
            }
        }
    }
}
