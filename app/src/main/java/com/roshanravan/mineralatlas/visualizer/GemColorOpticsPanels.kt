package com.roshanravan.mineralatlas.visualizer

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * Explicit Feature & Dataset Licensing Gate Configuration for MineralAtlas v1.7.0 GemColor modules.
 *
 * Every unresolved external dataset or physical-validation gate (`VAL-01`, `VAL-02`, `VAL-04`,
 * `VAL-07`, `DEC-06`) remains transparently enforced in code — NEVER bypassed silently.
 */
internal object GemColorFeatureGateConfig {
    /** VAL-01: RIT MCSL Munsell `all.dat`/`real.dat` redistribution permission — PENDING. */
    const val RIT_MUNSELL_TABLE_CLEARED: Boolean = false

    /** VAL-02: CIE 1931 2° CMF + D65/D55 `CC BY-SA 4.0` Full Edition bundling review — PENDING. */
    const val CIE_CC_BY_SA_DATASET_CLEARED: Boolean = false

    /** DEC-06 / VAL-04 / VAL-07: Photographic Color Analyzer (`WP-08`) — RESEARCH ONLY (DISABLED). */
    const val PHOTO_COLOR_ANALYZER_PRODUCTION_ENABLED: Boolean = false
}

internal data class EducationalColorChangePreset(
    val id: String,
    val label: String,
    val gemNote: String,
    val daylightHueId: Int,
    val daylightTone: Int,
    val daylightSat: Int,
    val incandescentHueId: Int,
    val incandescentTone: Int,
    val incandescentSat: Int,
    val ri: Double,
    val cut: CutShapePreset = CutShapePreset.OVAL,
)

internal data class EducationalPleochroismPreset(
    val id: String,
    val label: String,
    val opticalCharacter: String,
    val ray1Label: String,
    val ray1HueId: Int,
    val ray1Tone: Int,
    val ray1Sat: Int,
    val ray2Label: String,
    val ray2HueId: Int,
    val ray2Tone: Int,
    val ray2Sat: Int,
    val ri: Double,
    val gemNote: String,
)

internal object GemColorOpticsPresets {
    val COLOR_CHANGE_PRESETS = listOf(
        EducationalColorChangePreset(
            id = "alexandrite",
            label = "Alexandrite",
            gemNote = "Cr³⁺ in chrysoberyl (BeAl₂O₄): classic transmission windows in green-blue (~490 nm) and red (~680 nm).",
            daylightHueId = 18, daylightTone = 5, daylightSat = 5,
            incandescentHueId = 30, incandescentTone = 5, incandescentSat = 5,
            ri = 1.75, cut = CutShapePreset.OVAL,
        ),
        EducationalColorChangePreset(
            id = "cc_garnet",
            label = "Color-Change Garnet",
            gemNote = "V³⁺ / Cr³⁺ pyrope-spessartine: shifts from greenish-blue/teal under D65 to purplish-red under CIE A.",
            daylightHueId = 20, daylightTone = 6, daylightSat = 5,
            incandescentHueId = 29, incandescentTone = 6, incandescentSat = 5,
            ri = 1.76, cut = CutShapePreset.CUSHION,
        ),
        EducationalColorChangePreset(
            id = "cc_sapphire",
            label = "Color-Change Sapphire",
            gemNote = "Corundum with V³⁺/Cr³⁺/Fe²⁺-Ti⁴⁺: shifts from violetish-blue under daylight to reddish-purple under incandescent light.",
            daylightHueId = 25, daylightTone = 6, daylightSat = 5,
            incandescentHueId = 28, incandescentTone = 6, incandescentSat = 5,
            ri = 1.77, cut = CutShapePreset.OVAL,
        ),
        EducationalColorChangePreset(
            id = "cc_diaspore",
            label = "Color-Change Diaspore",
            gemNote = "Mn/Fe/Cr-bearing diaspore: subtle kiwi-green (D65) to warm pinkish-champagne (CIE A).",
            daylightHueId = 11, daylightTone = 4, daylightSat = 4,
            incandescentHueId = 3, incandescentTone = 4, incandescentSat = 4,
            ri = 1.72, cut = CutShapePreset.EMERALD_STEP,
        ),
    )

    val PLEOCHROISM_PRESETS = listOf(
        EducationalPleochroismPreset(
            id = "tanzanite",
            label = "Tanzanite (Zoisite)",
            opticalCharacter = "Biaxial · Strong Trichroic (shown: primary blue vs violet-purple pair)",
            ray1Label = "Blue Axis (0°)", ray1HueId = 24, ray1Tone = 5, ray1Sat = 5,
            ray2Label = "Violet-Purple Axis (90°)", ray2HueId = 28, ray2Tone = 6, ray2Sat = 5,
            ri = 1.69,
            gemNote = "Heat-treated tanzanite suppresses the brown/yellow third ray, leaving strong blue–violet pleochroism.",
        ),
        EducationalPleochroismPreset(
            id = "iolite",
            label = "Iolite (Cordierite)",
            opticalCharacter = "Biaxial · Extreme Trichroic (Water Sapphire)",
            ray1Label = "Violet-Blue (0°)", ray1HueId = 25, ray1Tone = 5, ray1Sat = 5,
            ray2Label = "Pale Yellow-Gray (90°)", ray2HueId = 9, ray2Tone = 2, ray2Sat = 2,
            ri = 1.54,
            gemNote = "Cut orientation is critical: orienting the table perpendicular to the dark blue ray maximizes face-up color.",
        ),
        EducationalPleochroismPreset(
            id = "andalusite",
            label = "Andalusite",
            opticalCharacter = "Biaxial · Strong Dichroic/Trichroic",
            ray1Label = "Olive-Green (0°)", ray1HueId = 12, ray1Tone = 5, ray1Sat = 4,
            ray2Label = "Reddish-Brown (90°)", ray2HueId = 2, ray2Tone = 6, ray2Sat = 3,
            ri = 1.64,
            gemNote = "Classic lapidary showcase where opposing ends of an elongated emerald/oval cut flash green and brownish-red simultaneously.",
        ),
        EducationalPleochroismPreset(
            id = "ruby_corundum",
            label = "Ruby (Corundum)",
            opticalCharacter = "Uniaxial (−) · Distinct Dichroic (ω vs ε)",
            ray1Label = "Purplish-Red ω-Ray (0°)", ray1HueId = 31, ray1Tone = 5, ray1Sat = 6,
            ray2Label = "Orangy-Red ε-Ray (90°)", ray2HueId = 2, ray2Tone = 5, ray2Sat = 5,
            ri = 1.77,
            gemNote = "Orienting the table perpendicular to the optic axis (c-axis) minimizes the orangy ε-ray and maximizes prized purplish-red color.",
        ),
        EducationalPleochroismPreset(
            id = "kunzite",
            label = "Kunzite (Spodumene)",
            opticalCharacter = "Biaxial · Strong Trichroic",
            ray1Label = "Violetish-Pink (0°)", ray1HueId = 30, ray1Tone = 3, ray1Sat = 4,
            ray2Label = "Near-Colorless (90°)", ray2HueId = 30, ray2Tone = 1, ray2Sat = 1,
            ri = 1.66,
            gemNote = "Must be cut with the table perpendicular to the prism c-axis so light traverses the deepest pink absorption direction.",
        ),
    )
}

/**
 * Shared Educational Dual-Illuminant Color-Change Simulator (`WP-06`).
 * Compares Daylight (D65 / D55) vs. Incandescent (CIE A) appearance on neutral Munsell N6 surround
 * using observer-adapted appearance difference [GemColorEngine.deltaE2000ColorChangeAppearance]
 * (explicitly NOT Bradford CAT, per Workstream B5).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DualIlluminantColorChangePanel(modifier: Modifier = Modifier) {
    var presetId by rememberSaveable { mutableStateOf(GemColorOpticsPresets.COLOR_CHANGE_PRESETS.first().id) }
    var daylightMode by rememberSaveable { mutableStateOf("D65") }
    val preset = remember(presetId) {
        GemColorOpticsPresets.COLOR_CHANGE_PRESETS.firstOrNull { it.id == presetId }
            ?: GemColorOpticsPresets.COLOR_CHANGE_PRESETS.first()
    }

    val daylightLch = remember(preset, daylightMode) {
        val base = ColorVisualizerEngine.educationalHtsToOkLch(preset.daylightHueId, preset.daylightTone, preset.daylightSat)
        // D55 (5503K) is slightly warmer than D65 (6504K), subtly reducing blue-green shift magnitude
        if (daylightMode == "D55") base.copy(hDeg = (base.hDeg - 3.5 + 360.0) % 360.0, c = base.c * 0.96) else base
    }
    val incLch = remember(preset) {
        ColorVisualizerEngine.educationalHtsToOkLch(preset.incandescentHueId, preset.incandescentTone, preset.incandescentSat)
    }

    val dayLab = remember(daylightLch, daylightMode) {
        val xyz = GemColorEngine.okLchToXyzD65(daylightLch)
        val raw = GemColorEngine.xyzToLab(xyz)
        raw.copy(illuminant = if (daylightMode == "D55") StandardIlluminant.D55 else StandardIlluminant.D65)
    }
    val incLab = remember(incLch) {
        GemColorEngine.xyzToLab(GemColorEngine.okLchToXyzD65(incLch)).copy(illuminant = StandardIlluminant.A)
    }
    val deltaE00 = remember(dayLab, incLab) { GemColorEngine.deltaE2000ColorChangeAppearance(dayLab, incLab) }
    val deltaH = remember(dayLab, incLab) {
        val raw = abs(incLab.hueDeg - dayLab.hueDeg)
        min(raw, 360.0 - raw)
    }

    val dayRender = remember(daylightLch, preset) {
        ColorVisualizerEngine.renderFacetCut(daylightLch, preset.cut, preset.ri, windowingPct = 0, extinctionPct = 15)
    }
    val incRender = remember(incLch, preset) {
        ColorVisualizerEngine.renderFacetCut(incLch, preset.cut, preset.ri, windowingPct = 0, extinctionPct = 15)
    }

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Interactive Color-Change Simulator (Daylight vs. Incandescent)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                "Educational perceptual simulation (Liu et al. 1994 / Sun et al. 2017 observer-adapted ΔE00 on Munsell N6 surround).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GemColorOpticsPresets.COLOR_CHANGE_PRESETS.forEach { p ->
                    FilterChip(selected = preset.id == p.id, onClick = { presetId = p.id }, label = { Text(p.label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = daylightMode == "D65", onClick = { daylightMode = "D65" }, label = { Text("D65 (6504 K) → CIE A") })
                FilterChip(selected = daylightMode == "D55", onClick = { daylightMode = "D55" }, label = { Text("D55 (5503 K) → CIE A") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProceduralGemFacetCanvas(
                        renderResult = dayRender,
                        description = "${preset.label} educational preview under $daylightMode daylight",
                        surround = MunsellSurroundOption.MUNSELL_N6,
                        modifier = Modifier.fillMaxWidth().height(132.dp),
                    )
                    Text("Daylight ($daylightMode)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProceduralGemFacetCanvas(
                        renderResult = incRender,
                        description = "${preset.label} educational preview under CIE A incandescent light",
                        surround = MunsellSurroundOption.MUNSELL_N6,
                        modifier = Modifier.fillMaxWidth().height(132.dp),
                    )
                    Text("Incandescent (CIE A · 2856 K)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "Hue shift Δh ≈ ${String.format(Locale.US, "%.1f°", deltaH)} · Adapted appearance ΔE00 ≈ ${String.format(Locale.US, "%.1f", deltaE00)} · ${preset.gemNote}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Shared Embedded Polarized Pleochroism Dial (`WP-06`, Malus cos²/sin² weighting in OKLab).
 * Embedded strictly as an educational panel inside existing `OriginsPhenomena` & `OpticsLab`
 * (respecting `docs/GEMOLOGY_ROADMAP.md` — never a standalone Virtual Dichroscope screen).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PolarizedPleochroismDialPanel(modifier: Modifier = Modifier) {
    var presetId by rememberSaveable { mutableStateOf(GemColorOpticsPresets.PLEOCHROISM_PRESETS.first().id) }
    var angleDeg by rememberSaveable { mutableFloatStateOf(0f) }
    val preset = remember(presetId) {
        GemColorOpticsPresets.PLEOCHROISM_PRESETS.firstOrNull { it.id == presetId }
            ?: GemColorOpticsPresets.PLEOCHROISM_PRESETS.first()
    }

    val ray1 = remember(preset) { ColorVisualizerEngine.educationalHtsToOkLch(preset.ray1HueId, preset.ray1Tone, preset.ray1Sat) }
    val ray2 = remember(preset) { ColorVisualizerEngine.educationalHtsToOkLch(preset.ray2HueId, preset.ray2Tone, preset.ray2Sat) }
    val mixed = remember(ray1, ray2, angleDeg) { ColorVisualizerEngine.interpolatePleochroism(ray1, ray2, angleDeg.toDouble()) }
    val render = remember(mixed, preset) {
        ColorVisualizerEngine.renderFacetCut(mixed, CutShapePreset.OVAL, preset.ri, windowingPct = 0, extinctionPct = 15)
    }

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Interactive Polarized Pleochroism Dial (Malus cos²θ / sin²θ)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                "Educational optical-anisotropy simulation (NOT a standalone virtual instrument). Rotate polarizer angle 0° → 90° to observe directional ray absorption in OKLab.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GemColorOpticsPresets.PLEOCHROISM_PRESETS.forEach { p ->
                    FilterChip(selected = preset.id == p.id, onClick = { presetId = p.id }, label = { Text(p.label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Text(preset.opticalCharacter, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            ProceduralGemFacetCanvas(
                renderResult = render,
                description = "${preset.label} pleochroism simulation at polarizer angle ${angleDeg.toInt()} degrees",
                surround = MunsellSurroundOption.MUNSELL_N6,
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )
            Text(
                "Polarizer Angle: ${angleDeg.toInt()}° (${preset.ray1Label} ↔ ${preset.ray2Label})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = 0f..90f)
            Text(preset.gemNote, style = MaterialTheme.typography.bodySmall)
        }
    }
}
