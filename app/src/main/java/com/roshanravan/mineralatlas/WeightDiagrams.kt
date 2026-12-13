package com.roshanravan.mineralatlas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val girdleOptions = listOf("Unknown", "Extremely Thin", "Very Thin", "Thin", "Medium",
    "Slightly Thick", "Thick", "Very Thick", "Extremely Thick")
internal val bulgeOptions = listOf("Unknown", "None", "Marginal", "Slight", "Noticeable", "Obvious", "Extreme")
internal val crownOptions = listOf("Unknown", "Shallow", "Normal", "High")
internal val culetOptions = listOf("Unknown", "Pointed", "Small", "Broad")
internal val domeOptions = listOf("Unknown", "Low", "Medium", "High")
internal val baseOptions = listOf("Unknown", "Flat", "Convex")

private fun outlinePoints(outline: Outline): List<Offset> {
    fun closed(vararg xy: Float) = xy.toList().chunked(2).map { Offset(it[0], it[1]) }
    return when (outline) {
        Outline.Rectangle -> closed(.14f,.26f,.86f,.26f,.86f,.74f,.14f,.74f)
        Outline.Square -> closed(.21f,.21f,.79f,.21f,.79f,.79f,.21f,.79f)
        Outline.Octagon -> closed(.27f,.23f,.73f,.23f,.86f,.36f,.86f,.64f,.73f,.77f,.27f,.77f,.14f,.64f,.14f,.36f)
        Outline.Hexagon -> closed(.27f,.20f,.73f,.20f,.88f,.50f,.73f,.80f,.27f,.80f,.12f,.50f)
        Outline.Triangle -> closed(.5f,.12f,.87f,.72f,.72f,.82f,.28f,.82f,.13f,.72f)
        Outline.Pear -> closed(.50f,.10f,.63f,.28f,.76f,.50f,.80f,.63f,.74f,.78f,.62f,.87f,.38f,.87f,.26f,.78f,.20f,.63f,.24f,.50f,.37f,.28f)
        Outline.Marquise -> closed(.10f,.50f,.25f,.33f,.39f,.25f,.61f,.25f,.75f,.33f,.90f,.50f,.75f,.67f,.61f,.75f,.39f,.75f,.25f,.67f)
        Outline.Heart -> closed(.50f,.33f,.39f,.20f,.23f,.19f,.12f,.32f,.14f,.49f,.24f,.65f,.50f,.87f,.76f,.65f,.86f,.49f,.88f,.32f,.77f,.19f,.61f,.20f)
        Outline.Cushion -> closed(.22f,.20f,.78f,.20f,.86f,.28f,.86f,.72f,.78f,.80f,.22f,.80f,.14f,.72f,.14f,.28f)
        Outline.Kite -> closed(.50f,.10f,.80f,.36f,.50f,.89f,.20f,.36f)
        Outline.Shield -> closed(.20f,.22f,.80f,.22f,.85f,.48f,.70f,.70f,.50f,.86f,.30f,.70f,.15f,.48f)
        Outline.Custom -> closed(.27f,.24f,.72f,.18f,.87f,.48f,.73f,.77f,.42f,.83f,.17f,.60f)
        else -> (0 until 24).map { index ->
            val angle = index * PI / 12
            Offset(.5f + (.36 * cos(angle)).toFloat(), .5f + ((if (outline == Outline.Round) .36 else .25) * sin(angle)).toFloat())
        }
    }
}

private fun polygon(points: List<Offset>) = Path().apply {
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

@Composable
internal fun CutDrawing(cut: EstimatorCut, modifier: Modifier = Modifier, highlight: WeightField? = null) {
    val edge = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val guide = MaterialTheme.colorScheme.outline
    Canvas(modifier.semantics { contentDescription = "Top outline measurement schematic of ${cut.label}" }) {
        val unit = minOf(size.width, size.height)
        val shift = Offset((size.width - unit) / 2, (size.height - unit) / 2)
        fun scale(p: Offset) = shift + p * unit
        val outer = outlinePoints(cut.outline).map(::scale)
        val shell = polygon(outer)
        drawPath(shell, accent.copy(alpha = .08f))
        drawPath(shell, edge, style = Stroke(1.5.dp.toPx()))
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        val lengthHighlighted = highlight == WeightField.Length
        val widthHighlighted = highlight == WeightField.Width && !cut.diameterBased
        // Length (or diameter) measurement axis
        drawLine(
            color = if (lengthHighlighted) accent else guide.copy(alpha = .6f),
            start = scale(Offset(.08f, .5f)),
            end = scale(Offset(.92f, .5f)),
            strokeWidth = if (lengthHighlighted) 2.5.dp.toPx() else 1.dp.toPx(),
            pathEffect = if (lengthHighlighted) null else dash
        )
        // Width measurement axis for non-round outlines
        if (!cut.diameterBased) {
            drawLine(
                color = if (widthHighlighted) accent else guide.copy(alpha = .6f),
                start = scale(Offset(.5f, .08f)),
                end = scale(Offset(.5f, .92f)),
                strokeWidth = if (widthHighlighted) 2.5.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (widthHighlighted) null else dash
            )
        }
    }
}

@Composable
internal fun WeightProfileDiagram(cut: EstimatorCut, values: Map<WeightField, String>, active: WeightField?) {
    val color = MaterialTheme.colorScheme.onSurface
    val highlight = MaterialTheme.colorScheme.primary
    fun step(field: WeightField, options: List<String>, fallback: Int) =
        options.indexOf(values[field]).takeIf { it > 0 } ?: fallback
    val girdle by animateFloatAsState((step(WeightField.Girdle, girdleOptions, 4) - 4) * .012f, label = "Girdle")
    val bulge by animateFloatAsState((step(WeightField.Bulge, bulgeOptions, 1) - 1) * .043f, label = "Pavilion")
    val crown by animateFloatAsState((step(WeightField.Crown, crownOptions, 2) - 2) * .055f, label = "Crown")
    val culet by animateFloatAsState((step(WeightField.Culet, culetOptions, 1) - 1) * .065f, label = "Culet")
    val dome by animateFloatAsState((step(WeightField.Dome, domeOptions, 2) - 2) * .09f, label = "Dome")
    val curvedBase = cut == EstimatorCut.DoubleCab || values[WeightField.Base] == "Convex"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text("Top view", style = MaterialTheme.typography.labelLarge)
            CutDrawing(cut, Modifier.fillMaxWidth().height(112.dp), active)
        }
        Column(Modifier.weight(1f)) {
            Text("Side view", style = MaterialTheme.typography.labelLarge)
            Canvas(Modifier.fillMaxWidth().height(112.dp).semantics {
                contentDescription = "Side schematic. " + values.filterKeys { it in listOf(WeightField.Girdle, WeightField.Bulge,
                    WeightField.Crown, WeightField.Culet, WeightField.Dome, WeightField.Base) }.values.joinToString(", ")
            }) {
                fun pt(x: Float, y: Float) = Offset(x * size.width, y * size.height)
                val stroke = 1.6.dp.toPx()
                when {
                    cut.faceted -> {
                        val rim = .49f + crown
                        val bottom = rim + maxOf(.008f, .035f + girdle)
                        fun side(r: Float, b: Float, d: Float, tip: Float) = Path().apply {
                            moveTo(pt(.31f,.18f).x,pt(.31f,.18f).y)
                            lineTo(pt(.69f,.18f).x,pt(.69f,.18f).y)
                            lineTo(pt(.88f,r).x,pt(.88f,r).y)
                            lineTo(pt(.88f,b).x,pt(.88f,b).y)
                            quadraticTo(pt(.68f+d,.68f).x,pt(.68f+d,.68f).y,pt(.5f+tip,.87f).x,pt(.5f+tip,.87f).y)
                            lineTo(pt(.5f-tip,.87f).x,pt(.5f-tip,.87f).y)
                            quadraticTo(pt(.32f-d,.68f).x,pt(.32f-d,.68f).y,pt(.12f,b).x,pt(.12f,b).y)
                            lineTo(pt(.12f,r).x,pt(.12f,r).y)
                            close()
                        }
                        drawPath(side(.49f,.525f,0f,0f), color.copy(alpha = .55f),
                            style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f,6f))))
                        drawPath(side(rim,bottom,bulge,culet), highlight, style = Stroke(stroke))
                        drawLine(highlight,pt(.12f,rim),pt(.88f,rim),stroke)
                        drawLine(highlight,pt(.12f,bottom),pt(.88f,bottom),stroke)
                    }
                    cut.style == CutStyle.Cabochon -> {
                        val path = Path().apply {
                            moveTo(pt(.11f,.70f).x,pt(.11f,.70f).y)
                            cubicTo(pt(.14f,.11f-dome).x,pt(.14f,.11f-dome).y,
                                pt(.86f,.11f-dome).x,pt(.86f,.11f-dome).y, pt(.89f,.70f).x,pt(.89f,.70f).y)
                            quadraticTo(pt(.50f,if (curvedBase) 1f else .70f).x,pt(.50f,if (curvedBase) 1f else .70f).y,
                                pt(.11f,.70f).x,pt(.11f,.70f).y)
                        }
                        drawPath(path,highlight,style = Stroke(stroke))
                    }
                    else -> {
                        val diameter = minOf(size.width, size.height) * .68f
                        val horizontal = if (cut.method == WeightMethod.Ellipsoid) .80f * size.width else diameter
                        val vertical = if (cut.method == WeightMethod.Ellipsoid) diameter * .74f else diameter
                        drawOval(highlight, Offset((size.width-horizontal)/2,(size.height-vertical)/2),
                            androidx.compose.ui.geometry.Size(horizontal,vertical), style = Stroke(stroke))
                    }
                }
                if (active == WeightField.Depth) drawLine(highlight,pt(.95f,.17f),pt(.95f,.87f),2.5.dp.toPx())
            }
        }
    }
    Text(if (cut.faceted) "Measurement axes: Length/Diameter, Width, and Total Depth (table to culet). Dashed line shows reference profile."
        else if (cut.style == CutStyle.Cabochon) "Measurement axes: Length/Diameter, Width, and Total Depth (dome apex to base)."
        else "Measurement axes: full diameter or ellipsoid axes.",
        style = MaterialTheme.typography.bodySmall)
    Text("Measurement schematic only · outline axes are illustrative, not facet geometry.", style = MaterialTheme.typography.bodySmall)
}
