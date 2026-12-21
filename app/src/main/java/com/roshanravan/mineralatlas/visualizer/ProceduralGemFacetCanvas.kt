package com.roshanravan.mineralatlas.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roshanravan.mineralatlas.color.*
import java.util.Locale
import kotlin.math.min

/**
 * Shared neutral viewing surround presets derived from ASTM D1535-08 Munsell Value luminance
 * (eliminating simultaneous contrast bias during visual color evaluation).
 */
internal enum class MunsellSurroundOption(
    val code: String,
    val label: String,
    val munsellValue: Double?,
) {
    MUNSELL_N6("N6", "Munsell N6 (Neutral)", 6.0),
    MUNSELL_N5("N5", "Munsell N5 (Mid-Dark)", 5.0),
    MUNSELL_N7("N7", "Munsell N7 (Light)", 7.0),
    THEME_SURFACE("THEME", "App Theme", null),
}

/**
 * Converts a [GamutMappedRgb] into an Android Jetpack Compose [Color], preferring wide-gamut
 * Display P3 on API 26+ when the perceptual coordinate exceeds sRGB yet fits inside Display P3.
 */
internal fun GamutMappedRgb.toComposeColor(): Color =
    if (!isInSrgbGamut && isInDisplayP3Gamut) {
        Color(
            red = p3R.toFloat().coerceIn(0f, 1f),
            green = p3G.toFloat().coerceIn(0f, 1f),
            blue = p3B.toFloat().coerceIn(0f, 1f),
            alpha = 1f,
            colorSpace = ColorSpaces.DisplayP3,
        )
    } else {
        Color(
            red = r.toFloat().coerceIn(0f, 1f),
            green = g.toFloat().coerceIn(0f, 1f),
            blue = b.toFloat().coerceIn(0f, 1f),
            alpha = 1f,
            colorSpace = ColorSpaces.Srgb,
        )
    }

/**
 * Returns the exact ASTM D1535-08 neutral gray Compose [Color] for Munsell Value [value] (0..10).
 */
internal fun munsellNeutralComposeColor(value: Double): Color =
    GemColorEngine.munsellNeutralGray(value).toComposeColor()

/**
 * Returns the neutral background [Color] for [surround], falling back to Material theme surface.
 */
@Composable
internal fun resolveSurroundColor(surround: MunsellSurroundOption): Color =
    surround.munsellValue?.let { remember(it) { munsellNeutralComposeColor(it) } }
        ?: MaterialTheme.colorScheme.surfaceVariant

/**
 * Returns a high-contrast foreground text color for a given [surround].
 */
@Composable
internal fun resolveSurroundOnColor(surround: MunsellSurroundOption): Color =
    when (surround) {
        MunsellSurroundOption.MUNSELL_N5 -> Color(0xFFF5F5F5)
        MunsellSurroundOption.MUNSELL_N6 -> Color(0xFF141414)
        MunsellSurroundOption.MUNSELL_N7 -> Color(0xFF141414)
        MunsellSurroundOption.THEME_SURFACE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

/**
 * Hardware-accelerated Jetpack Compose procedural gemstone facet renderer (`WP-04`).
 * Renders all 7 watertight analytical cuts (`303` total closed facets, 0 KB raster BLOBs)
 * with perceptual OKLCH shading, Display P3 wide-gamut rendering, and zero per-frame Path
 * allocations during interactive slider drags.
 */
@Composable
internal fun ProceduralGemFacetCanvas(
    renderResult: FacetRenderResult,
    description: String,
    modifier: Modifier = Modifier,
    surround: MunsellSurroundOption = MunsellSurroundOption.MUNSELL_N6,
    showFacetLines: Boolean = true,
) {
    val bgColor = resolveSurroundColor(surround)
    val facetColors = remember(renderResult) {
        renderResult.facets.map { it.mappedRgb.toComposeColor() }
    }
    // Pre-allocate reusable Path pool sized to the active shape's facet count
    val pathPool = remember(renderResult.shape, renderResult.facets.size) {
        List(renderResult.facets.size) { Path() }
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .semantics { contentDescription = description },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = min(size.width, size.height) * 0.44f
        val seamStrokePx = 0.85.dp.toPx()
        val lineStrokePx = 0.75.dp.toPx()

        renderResult.facets.forEachIndexed { idx, facet ->
            val verts = facet.polygon.vertices
            if (verts.size < 3) return@forEachIndexed
            val path = pathPool[idx]
            path.rewind()
            path.moveTo(cx + verts[0].first.toFloat() * scale, cy + verts[0].second.toFloat() * scale)
            for (k in 1 until verts.size) {
                path.lineTo(cx + verts[k].first.toFloat() * scale, cy + verts[k].second.toFloat() * scale)
            }
            path.close()

            val fill = facetColors[idx]
            drawPath(path = path, color = fill)
            // Subtle same-hue hairline eliminates sub-pixel antialias gaps between adjacent facets
            drawPath(path = path, color = fill, style = Stroke(width = seamStrokePx))
            if (showFacetLines && renderResult.shape != CutShapePreset.CABOCHON) {
                val edgeTint = if (facet.okLch.l > 0.55) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f)
                drawPath(path = path, color = edgeTint, style = Stroke(width = lineStrokePx))
            }
        }
    }
}

/**
 * Compact neutral viewing surround selector row (`N6`, `N5`, `N7`, `Theme`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MunsellSurroundSelector(
    selected: MunsellSurroundOption,
    onSelect: (MunsellSurroundOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MunsellSurroundOption.entries.forEach { opt ->
            FilterChip(
                selected = selected == opt,
                onClick = { onSelect(opt) },
                label = { Text(opt.label, style = MaterialTheme.typography.labelSmall) },
                leadingIcon = opt.munsellValue?.let { v ->
                    {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(munsellNeutralComposeColor(v))
                                .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)),
                        )
                    }
                },
            )
        }
    }
}

/**
 * Epistemic badge & out-of-sRGB-gamut warning strip (`DEC-04`).
 */
@Composable
internal fun GamutAndBasisBadgeRow(
    mappedRgb: GamutMappedRgb,
    basisLabel: String = "Educational Simulation",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = basisLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (!mappedRgb.isInSrgbGamut) {
            val gamutNote = if (mappedRgb.isInDisplayP3Gamut) {
                "Display P3 · Exceeds sRGB (ΔE00 ${String.format(Locale.US, "%.1f", mappedRgb.gamutDeltaE00)})"
            } else {
                "Gamut-mapped (ΔE00 ${String.format(Locale.US, "%.1f", mappedRgb.gamutDeltaE00)})"
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    text = gamutNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * Reusable compact swatch square on a neutral Munsell N6 mat for comparing colors accurately.
 */
@Composable
internal fun NeutralFramedSwatch(
    color: Color,
    surround: MunsellSurroundOption,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(resolveSurroundColor(surround))
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(7.dp))
                .background(color)
                .border(0.75.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(7.dp)),
        )
    }
}
