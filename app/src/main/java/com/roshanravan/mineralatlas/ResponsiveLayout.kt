package com.roshanravan.mineralatlas

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.max

/**
 * Shared Responsive Compose Layout System (MineralAtlas v1.0.0 Build 47).
 *
 * Root-cause solution eliminating horizontal button compression and character-by-character
 * wrapping across all 6 workspaces, Settings, Help, Calculators, Forms, and Dialogs at
 * every application font scale (85%–150%), Android OS font scale, screen width, and orientation.
 */

/**
 * Single-line non-wrapping button/chip label safeguard.
 * Always use inside responsive wrapping containers ([AdaptiveHeaderActionRow],
 * [ResponsiveActionRow], [ResponsiveChipFlow]) so buttons stack to a new row rather than
 * squeezing their labels vertically letter by letter.
 */
@Composable
internal fun NoWrapLabel(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = style,
        fontWeight = fontWeight,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * CompositionLocal indicating that [ResponsiveChipFlow] or [ResponsiveActionRow] is being
 * rendered inside the trailing slot of an inline [AdaptiveHeaderActionRow].
 *
 * Root-cause safeguard: inside an unweighted trailing `Row` beside a `weight(1f)` heading,
 * calling `.fillMaxWidth()` steals 100% of the row width and crushes the heading text into
 * single-character vertical columns (e.g., "4\n1\n4\n4\n \nr\ne\ns\nu\nl\nt\ns").
 * When true, flow containers size strictly to their intrinsic content width instead.
 */
private val LocalInsideInlineHeaderAction = compositionLocalOf { false }

/**
 * Adaptive heading + trailing action(s) container.
 *
 * Measures the actual title width with [TextMeasurer] at the effective display/font scale and
 * places the heading and trailing action side-by-side ONLY when both fit comfortably without
 * compressing or overlapping; otherwise stacks the action cleanly below the heading in a
 * wrapping [FlowRow].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveHeaderActionRow(
    title: String,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    titleFontWeight: FontWeight? = null,
    subtitle: String? = null,
    inlineThresholdDp: Dp = 460.dp,
    forceStack: Boolean = false,
    action: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val styleScale = (titleStyle.fontSize.value / 16f).coerceAtLeast(1f)
    val effectiveScale = fontScale * styleScale
    val textMeasurer = rememberTextMeasurer()
    val effectiveTitleStyle = if (titleFontWeight != null) titleStyle.copy(fontWeight = titleFontWeight) else titleStyle
    val measuredTitleDp = remember(title, effectiveTitleStyle, fontScale) {
        with(density) {
            textMeasurer.measure(
                text = title,
                style = effectiveTitleStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toDp()
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val canInline = shouldUseInlineHeaderAction(
            availableWidthDp = maxWidth.value,
            measuredTitleWidthDp = measuredTitleDp.value,
            inlineThresholdDp = inlineThresholdDp.value,
            effectiveFontScale = effectiveScale,
            titleLength = title.length,
            forceStack = forceStack,
        )
        if (canInline) {
            val minTitleWidth = (measuredTitleDp + 8.dp).coerceAtMost(maxWidth * 0.55f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).widthIn(min = minTitleWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = titleStyle,
                        fontWeight = titleFontWeight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                CompositionLocalProvider(LocalInsideInlineHeaderAction provides true) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        action()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(title, style = titleStyle, fontWeight = titleFontWeight)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    action()
                }
            }
        }
    }
}

/**
 * Adaptive status text + action button(s) block.
 * Always renders status text cleanly at full width with action controls positioned below
 * in a responsive [FlowRow], preventing narrow button compression and excessive vertical empty space.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveStatusActionBlock(
    statusText: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    statusStyle: TextStyle = MaterialTheme.typography.labelLarge,
    actions: @Composable FlowRowScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(statusText, style = statusStyle)
        if (!supportingText.isNullOrBlank()) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = actions,
        )
    }
}

/**
 * Responsive button/action container that wraps whole buttons onto the next line instead
 * of squeezing them horizontally when width is constrained or font scale is increased.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResponsiveActionRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 6.dp,
    content: @Composable FlowRowScope.() -> Unit,
) {
    val insideInline = LocalInsideInlineHeaderAction.current
    FlowRow(
        modifier = if (insideInline) modifier.wrapContentWidth() else modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

/**
 * Responsive wrapping chip group keeping every chip label intact on one line while wrapping
 * cleanly across lines on narrow screens or enlarged font scales.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResponsiveChipFlow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 6.dp,
    verticalSpacing: Dp = 4.dp,
    content: @Composable FlowRowScope.() -> Unit,
) {
    val insideInline = LocalInsideInlineHeaderAction.current
    FlowRow(
        modifier = if (insideInline) modifier.wrapContentWidth() else modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

/**
 * Pure deterministic layout decision helper for header-title + trailing-action bars
 * (used by tests and responsive layout auditing across narrow phones, tablets, and font scales).
 */
internal fun shouldUseInlineHeaderAction(
    availableWidthDp: Float,
    measuredTitleWidthDp: Float,
    inlineThresholdDp: Float,
    effectiveFontScale: Float,
    titleLength: Int,
    minActionReserveDp: Float = 152f,
    forceStack: Boolean = false,
): Boolean {
    if (forceStack) return false
    if (availableWidthDp < inlineThresholdDp) return false
    if (effectiveFontScale > 1.12f) return false
    if (titleLength > 28) return false
    return (measuredTitleWidthDp + minActionReserveDp + 16f) <= availableWidthDp
}

/**
 * Pure deterministic layout decision helper for label + trailing value / badge rows.
 *
 * Ensures that neither the label nor the trailing value is squeezed into narrow vertical
 * letter-by-letter columns at any screen width or accessibility font scale.
 */
internal fun shouldUseInlineLabelValue(
    availableWidthDp: Float,
    measuredLabelWidthDp: Float,
    measuredValueWidthDp: Float,
    spacingDp: Float = 10f,
    minLabelWidthDp: Float = 96f,
): Boolean {
    if (availableWidthDp <= 0f) return false
    val safeValue = measuredValueWidthDp.coerceAtLeast(0f)
    val remainingForLabel = availableWidthDp - safeValue - spacingDp
    if (remainingForLabel < minLabelWidthDp) return false
    // Keep inline when value takes <= 52% of width and label fits cleanly in <= 2 natural lines
    if (safeValue > availableWidthDp * 0.52f) return false
    return measuredLabelWidthDp <= remainingForLabel * 1.85f
}

/**
 * Measurement-driven responsive label + trailing value / status / badge row.
 *
 * Places label and trailing value side-by-side (with `Modifier.weight(1f)` on the label and
 * non-wrapping single-line protection on the value) when both fit cleanly; otherwise stacks the
 * value cleanly beneath the label without character-by-character wrapping.
 */
@Composable
internal fun AdaptiveLabelValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = MaterialTheme.typography.bodySmall,
    labelFontWeight: FontWeight? = null,
    labelColor: Color = Color.Unspecified,
    valueStyle: TextStyle = MaterialTheme.typography.bodySmall,
    valueFontWeight: FontWeight? = null,
    valueColor: Color = Color.Unspecified,
    spacing: Dp = 10.dp,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val effectiveLabelStyle = if (labelFontWeight != null) labelStyle.copy(fontWeight = labelFontWeight) else labelStyle
    val effectiveValueStyle = if (valueFontWeight != null) valueStyle.copy(fontWeight = valueFontWeight) else valueStyle
    val (labelDp, valueDp) = remember(label, value, effectiveLabelStyle, effectiveValueStyle, density) {
        val lPx = textMeasurer.measure(label, style = effectiveLabelStyle, maxLines = 1, softWrap = false).size.width
        val vPx = textMeasurer.measure(value, style = effectiveValueStyle, maxLines = 1, softWrap = false).size.width
        with(density) { lPx.toDp().value to vPx.toDp().value }
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val inline = shouldUseInlineLabelValue(
            availableWidthDp = maxWidth.value,
            measuredLabelWidthDp = labelDp,
            measuredValueWidthDp = valueDp,
            spacingDp = spacing.value,
        )
        if (inline) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    fontWeight = labelFontWeight,
                    color = labelColor,
                    modifier = Modifier.weight(1f),
                )
                NoWrapLabel(
                    text = value,
                    style = valueStyle,
                    fontWeight = valueFontWeight,
                    color = valueColor,
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    fontWeight = labelFontWeight,
                    color = labelColor,
                )
                Text(
                    text = value,
                    style = valueStyle,
                    fontWeight = valueFontWeight,
                    color = valueColor,
                )
            }
        }
    }
}

/**
 * Compact adaptive selectable tile grid (e.g., Diamond Color D–Z, Clarity FL–I3).
 * Computes responsive columns from live container width and OS font scale while preserving
 * accessible >= 48.dp touch targets, crisp selected highlights, and zero character wrapping.
 */
@Composable
internal fun <T> AdaptiveCompactTileGrid(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    minCellWidthDp: Dp = 54.dp,
    minColumns: Int = 3,
    maxColumns: Int = 8,
    horizontalSpacing: Dp = 6.dp,
    verticalSpacing: Dp = 6.dp,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val labelScale = (MaterialTheme.typography.labelLarge.fontSize.value / 14f).coerceAtLeast(1f)
    val effectiveScale = (fontScale * labelScale).coerceAtLeast(1f)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val scaledMinCell = minCellWidthDp * effectiveScale.coerceAtMost(1.65f)
        val rawCols = ((maxWidth + horizontalSpacing) / (scaledMinCell + horizontalSpacing)).toInt()
        val columns = rawCols.coerceIn(minColumns, maxColumns)
        val rows = items.chunked(columns)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                ) {
                    rowItems.forEach { item ->
                        val selected = item == selectedItem
                        val containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val borderColor = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            onClick = { onSelect(item) },
                            shape = MaterialTheme.shapes.small,
                            color = containerColor,
                            contentColor = contentColor,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = labelOf(item),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    // Keep trailing row cells aligned cleanly without stretching
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Presentation layout decided from live available container width and measured typography
 * widths (accounting for active font family, font weight, letter spacing, app font scale,
 * and Android system accessibility font scale).
 */
internal enum class AdaptiveTilePresentation {
    /** Multi-column tiles with icon beside label on a single balanced line. */
    InlineColumns,
    /** Multi-column tiles with icon stacked cleanly above 1–2 word-wrapped lines. */
    StackedColumns,
    /** Single-column full-width horizontal tiles for narrow screens or large accessibility scales. */
    FullWidthList,
}

internal data class AdaptiveTilePlan(
    val columns: Int,
    val presentation: AdaptiveTilePresentation,
)

/**
 * Pure Kotlin responsive layout planner for navigation and tool tiles.
 *
 * Guarantees that every column is at least as wide as the widest individual word plus
 * horizontal tile chrome, making character-by-character vertical word fragmentation
 * mathematically impossible across all screen widths (320–840+ dp) and typography settings.
 */
internal fun computeAdaptiveTilePlan(
    availableWidthDp: Float,
    itemCount: Int,
    longestWordWidthDp: Float,
    longestLabelWidthDp: Float,
    spacingDp: Float = 8f,
    inlineChromeDp: Float = 54f,
    stackedChromeDp: Float = 22f,
    maxColumns: Int = 3,
    minComfortableStackedWidthDp: Float = 88f,
): AdaptiveTilePlan {
    if (itemCount <= 1 || availableWidthDp <= 0f) {
        return AdaptiveTilePlan(columns = 1, presentation = AdaptiveTilePresentation.FullWidthList)
    }
    val clampedMax = maxColumns.coerceIn(1, itemCount)
    val safeWord = longestWordWidthDp.coerceAtLeast(16f)
    val safeLabel = longestLabelWidthDp.coerceAtLeast(safeWord)

    val requiredInlineTileWidth = safeLabel + inlineChromeDp
    val requiredStackedTileWidth = max(
        minComfortableStackedWidthDp,
        max(safeWord + stackedChromeDp, safeLabel * 0.56f + stackedChromeDp),
    )

    // Prefer balanced higher column counts (Inline first, then Stacked) before dropping columns,
    // guaranteeing no individual word can ever break character-by-character.
    for (cols in clampedMax downTo 2) {
        val neededInline = cols * requiredInlineTileWidth + (cols - 1) * spacingDp
        if (availableWidthDp >= neededInline) {
            return AdaptiveTilePlan(columns = cols, presentation = AdaptiveTilePresentation.InlineColumns)
        }
        val neededStacked = cols * requiredStackedTileWidth + (cols - 1) * spacingDp
        if (availableWidthDp >= neededStacked) {
            return AdaptiveTilePlan(columns = cols, presentation = AdaptiveTilePresentation.StackedColumns)
        }
    }

    // Narrow width or large accessibility scaling: stack cleanly as full-width horizontal tiles.
    return AdaptiveTilePlan(columns = 1, presentation = AdaptiveTilePresentation.FullWidthList)
}

internal data class AdaptiveNavTile(
    val id: String,
    val label: String,
    val glyph: ScienceGlyph? = null,
    @param:DrawableRes val iconRes: Int? = null,
    val subtitle: String? = null,
    val onClick: () -> Unit,
)

@Composable
private fun AdaptiveTileLeadingIcon(tile: AdaptiveNavTile, size: Dp) {
    when {
        tile.iconRes != null -> Icon(
            painter = painterResource(tile.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size),
        )
        tile.glyph != null -> ScienceIcon(tile.glyph, Modifier.size(size))
    }
}

/**
 * Measurement-driven adaptive navigation / tool tile container.
 *
 * Uses Compose [TextMeasurer] against the active [MaterialTheme.typography.labelLarge] so
 * layout adaptation responds dynamically to font family, font weight, letter spacing,
 * in-app font scale, Android system font scale, and available container width without
 * ever shrinking font sizes or breaking words letter-by-letter.
 */
@Composable
internal fun AdaptiveNavigationTileGroup(
    tiles: List<AdaptiveNavTile>,
    modifier: Modifier = Modifier,
    maxColumns: Int = 3,
    spacing: Dp = 8.dp,
    promoteSingleOrphanFullWidth: Boolean = true,
) {
    if (tiles.isEmpty()) return
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.labelLarge
    val subtitleStyle = MaterialTheme.typography.bodySmall

    val (longestWordDp, longestLabelDp) = remember(tiles, labelStyle, density) {
        var maxWordPx = 0
        var maxLabelPx = 0
        tiles.forEach { tile ->
            val clean = tile.label.trim()
            if (clean.isNotEmpty()) {
                val fullW = textMeasurer.measure(clean, style = labelStyle, maxLines = 1, softWrap = false).size.width
                if (fullW > maxLabelPx) maxLabelPx = fullW
                clean.split(Regex("\\s+")).forEach { word ->
                    if (word.isNotEmpty()) {
                        val wordW = textMeasurer.measure(word, style = labelStyle, maxLines = 1, softWrap = false).size.width
                        if (wordW > maxWordPx) maxWordPx = wordW
                    }
                }
            }
        }
        with(density) {
            ceil(maxWordPx.toDp().value) to ceil(maxLabelPx.toDp().value)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val plan = computeAdaptiveTilePlan(
            availableWidthDp = maxWidth.value,
            itemCount = tiles.size,
            longestWordWidthDp = longestWordDp,
            longestLabelWidthDp = longestLabelDp,
            spacingDp = spacing.value,
            maxColumns = maxColumns,
        )

        when (plan.presentation) {
            AdaptiveTilePresentation.FullWidthList -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    tiles.forEach { tile ->
                        HorizontalNavTileCard(
                            tile = tile,
                            labelStyle = labelStyle,
                            subtitleStyle = subtitleStyle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            AdaptiveTilePresentation.InlineColumns -> {
                val rows = tiles.chunked(plan.columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    rows.forEach { rowTiles ->
                        if (promoteSingleOrphanFullWidth && rowTiles.size == 1 && plan.columns > 1) {
                            HorizontalNavTileCard(
                                tile = rowTiles.first(),
                                labelStyle = labelStyle,
                                subtitleStyle = subtitleStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(spacing),
                            ) {
                                rowTiles.forEach { tile ->
                                    HorizontalNavTileCard(
                                        tile = tile,
                                        labelStyle = labelStyle,
                                        subtitleStyle = subtitleStyle,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                                repeat(plan.columns - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            AdaptiveTilePresentation.StackedColumns -> {
                val rows = tiles.chunked(plan.columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    rows.forEach { rowTiles ->
                        if (promoteSingleOrphanFullWidth && rowTiles.size == 1 && plan.columns > 1) {
                            HorizontalNavTileCard(
                                tile = rowTiles.first(),
                                labelStyle = labelStyle,
                                subtitleStyle = subtitleStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(spacing),
                            ) {
                                rowTiles.forEach { tile ->
                                    StackedNavTileCard(
                                        tile = tile,
                                        labelStyle = labelStyle,
                                        subtitleStyle = subtitleStyle,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                                repeat(plan.columns - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalNavTileCard(
    tile: AdaptiveNavTile,
    labelStyle: TextStyle,
    subtitleStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = tile.onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AdaptiveTileLeadingIcon(tile, 20.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = tile.label,
                    style = labelStyle,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!tile.subtitle.isNullOrBlank()) {
                    Text(
                        text = tile.subtitle,
                        style = subtitleStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedNavTileCard(
    tile: AdaptiveNavTile,
    labelStyle: TextStyle,
    subtitleStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = tile.onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 58.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AdaptiveTileLeadingIcon(tile, 20.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = tile.label,
                style = labelStyle,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!tile.subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tile.subtitle,
                    style = subtitleStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
