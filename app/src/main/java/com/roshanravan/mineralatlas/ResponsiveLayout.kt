package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = style,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Adaptive heading + trailing action(s) container.
 *
 * Places the heading (weighted `1f`) and action side-by-side ONLY when there is comfortable
 * horizontal width (`maxWidth >= inlineThresholdDp`) AND font scaling is modest; otherwise
 * stacks the action cleanly below the heading in a wrapping [FlowRow] so neither the title
 * nor the button label ever wraps character-by-character or inflates card height.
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
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val canInline = !forceStack && maxWidth >= inlineThresholdDp && fontScale <= 1.05f && title.length <= 26
        if (canInline) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = titleStyle, fontWeight = titleFontWeight)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box(modifier = Modifier.wrapContentWidth(Alignment.End)) {
                    action()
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
    FlowRow(
        modifier = modifier.fillMaxWidth(),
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
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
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
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val scaledMinCell = minCellWidthDp * fontScale.coerceAtMost(1.45f)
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
