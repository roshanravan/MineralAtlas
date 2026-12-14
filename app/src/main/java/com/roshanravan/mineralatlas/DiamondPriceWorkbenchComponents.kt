package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Accessible semantic colors for Diamond Adjustment % (Red = Discount, Green = Premium, Neutral = RAP/0%).
 * Dynamically adapts to the active Material 3 surface luminance (Light, Dark, AMOLED, High Contrast).
 */
@Composable
internal fun rememberDiamondAdjColor(adj: BigDecimal?): Color {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme()
    return when {
        adj == null || adj.compareTo(BigDecimal.ZERO) == 0 -> MaterialTheme.colorScheme.onSurface
        adj < BigDecimal.ZERO -> if (isDarkSurface) Color(0xFFFF8A80) else Color(0xFFC62828)
        else -> if (isDarkSurface) Color(0xFF69F0AE) else Color(0xFF1B5E20)
    }
}

@Composable
internal fun rememberDiamondAdjContainerColor(adj: BigDecimal?): Color {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme()
    return when {
        adj == null || adj.compareTo(BigDecimal.ZERO) == 0 -> MaterialTheme.colorScheme.surfaceVariant
        adj < BigDecimal.ZERO -> if (isDarkSurface) Color(0xFF4A1818) else Color(0xFFFFEBEE)
        else -> if (isDarkSurface) Color(0xFF133A22) else Color(0xFFE8F5E9)
    }
}

/**
 * Interactive Discount / Premium Selector supporting:
 * 1. Horizontally scrollable snapping Carousel Picker (Default)
 * 2. Optional Horizontal Slider
 * 3. Manual Numeric Entry Only (compact badge + fine +/- buttons)
 * Plus persistent precision (1% / 0.5%), optional haptic feedback, and scrollable Quick Presets.
 */
@Composable
internal fun DiamondAdjustmentInteractiveControl(
    currentAdj: BigDecimal?,
    enabled: Boolean,
    controlType: DiamondAdjustmentControlType,
    precision: DiamondAdjustmentPrecision,
    hapticsEnabled: Boolean,
    showQuickPresets: Boolean,
    presets: List<Int>,
    onSelectAdjustment: (BigDecimal) -> Unit,
    onChangeControlType: (DiamondAdjustmentControlType) -> Unit,
    onChangePrecision: (DiamondAdjustmentPrecision) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val adjColor = rememberDiamondAdjColor(currentAdj)
    val adjBg = rememberDiamondAdjContainerColor(currentAdj)
    val effectiveAdj = currentAdj ?: BigDecimal.ZERO

    fun emitWithHaptics(next: BigDecimal) {
        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
        onSelectAdjustment(next)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Header badge + fine -step / +step + inline control/precision toggles
        AdaptiveHeaderActionRow(
            title = if (effectiveAdj.compareTo(BigDecimal.ZERO) == 0) {
                "RAP (0%)"
            } else if (effectiveAdj < BigDecimal.ZERO) {
                "Discount: ${DiamondPriceEngine.formatPercent(effectiveAdj, 2)}"
            } else {
                "Premium: ${DiamondPriceEngine.formatPercent(effectiveAdj, 2)}"
            },
            titleStyle = MaterialTheme.typography.titleSmall,
            titleFontWeight = FontWeight.Bold,
        ) {
            ResponsiveActionRow(horizontalSpacing = 4.dp, verticalSpacing = 4.dp) {
                val step = precision.step
                val stepLabel = step.stripTrailingZeros().toPlainString()
                OutlinedButton(
                    enabled = enabled,
                    onClick = {
                        val next = effectiveAdj.subtract(step).max(BigDecimal("-100"))
                        emitWithHaptics(next)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) { NoWrapLabel("−$stepLabel%", style = MaterialTheme.typography.labelMedium) }

                OutlinedButton(
                    enabled = enabled,
                    onClick = {
                        val next = effectiveAdj.add(step)
                        emitWithHaptics(next)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) { NoWrapLabel("+$stepLabel%", style = MaterialTheme.typography.labelMedium) }
            }
        }

        // Interactive Selector Body
        when (controlType) {
            DiamondAdjustmentControlType.Carousel -> {
                DiamondAdjustmentCarousel(
                    currentAdj = effectiveAdj,
                    enabled = enabled,
                    precision = precision,
                    adjColor = adjColor,
                    adjBg = adjBg,
                    hapticsEnabled = hapticsEnabled,
                    onSnapSelected = onSelectAdjustment,
                )
            }
            DiamondAdjustmentControlType.Slider -> {
                val sliderVal = effectiveAdj.toFloat().coerceIn(-99f, 100f)
                val stepF = precision.step.toFloat()
                Surface(
                    color = adjBg.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, adjColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("−99%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("RAP (0%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Text("+100%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Slider(
                            value = sliderVal,
                            enabled = enabled,
                            valueRange = -99f..100f,
                            onValueChange = { raw ->
                                val quantized = (raw / stepF).roundToInt() * stepF
                                val bd = BigDecimal.valueOf(quantized.toDouble())
                                    .setScale(if (precision == DiamondAdjustmentPrecision.HalfPercent) 1 else 0, RoundingMode.HALF_UP)
                                    .stripTrailingZeros()
                                    .let { if (it.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else it }
                                if (bd.compareTo(effectiveAdj) != 0) {
                                    emitWithHaptics(bd)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = adjColor,
                                activeTrackColor = adjColor,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            DiamondAdjustmentControlType.ManualOnly -> {
                Surface(
                    color = adjBg.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, adjColor.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Manual entry active — edit Adj % directly below or use −/+ fine step buttons.",
                        style = MaterialTheme.typography.labelSmall,
                        color = adjColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Compact Control Mode + Precision Selector Row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiamondAdjustmentControlType.entries.forEach { mode ->
                FilterChip(
                    selected = controlType == mode,
                    onClick = { onChangeControlType(mode) },
                    label = { NoWrapLabel(mode.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
            VerticalDivider(modifier = Modifier.height(22.dp))
            DiamondAdjustmentPrecision.entries.forEach { prec ->
                FilterChip(
                    selected = precision == prec,
                    onClick = { onChangePrecision(prec) },
                    label = { NoWrapLabel("Step ${prec.label}", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        // Optional Scrollable Quick Presets (-50%, ..., RAP, ..., +100%)
        if (showQuickPresets && presets.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                presets.forEach { pct ->
                    val bd = BigDecimal(pct)
                    val isSelected = currentAdj != null && currentAdj.compareTo(bd) == 0
                    val label = when {
                        pct == 0 -> "RAP"
                        pct > 0 -> "+$pct%"
                        else -> "$pct%"
                    }
                    FilterChip(
                        selected = isSelected,
                        enabled = enabled,
                        onClick = { emitWithHaptics(bd) },
                        label = { NoWrapLabel(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiamondAdjustmentCarousel(
    currentAdj: BigDecimal,
    enabled: Boolean,
    precision: DiamondAdjustmentPrecision,
    adjColor: Color,
    adjBg: Color,
    hapticsEnabled: Boolean,
    onSnapSelected: (BigDecimal) -> Unit,
) {
    val steps = remember(precision) { DiamondPriceEngine.buildCarouselSteps(precision, -99, 100) }
    val itemWidth = 68.dp
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    fun closestIndexFor(target: BigDecimal): Int {
        val clamped = target.max(BigDecimal("-99")).min(BigDecimal("100"))
        var bestIdx = 0
        var bestDiff = BigDecimal("9999")
        steps.forEachIndexed { idx, v ->
            val d = v.subtract(clamped).abs()
            if (d < bestDiff) {
                bestDiff = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    val initialIdx = remember(precision) { closestIndexFor(currentAdj) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Guard against recursive scroll <-> text updates
    var lastEmittedValue by remember(precision) { mutableStateOf(steps[initialIdx]) }

    // Programmatically center carousel whenever external text / preset / +/- changes
    LaunchedEffect(currentAdj, precision) {
        val targetIdx = closestIndexFor(currentAdj)
        val snappedVal = steps[targetIdx]
        if (snappedVal.compareTo(lastEmittedValue) != 0 && !listState.isScrollInProgress) {
            lastEmittedValue = snappedVal
            listState.scrollToItem(targetIdx)
        }
    }

    // Track centered item during user drag & snap
    val centeredIndex by remember(listState, steps) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo
            if (visible.isEmpty()) return@derivedStateOf listState.firstVisibleItemIndex.coerceIn(0, steps.lastIndex)
            val centerPx = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            visible.minByOrNull { abs((it.offset + it.size / 2) - centerPx) }?.index?.coerceIn(0, steps.lastIndex)
                ?: listState.firstVisibleItemIndex.coerceIn(0, steps.lastIndex)
        }
    }

    LaunchedEffect(centeredIndex, listState.isScrollInProgress) {
        if (!enabled) return@LaunchedEffect
        val candidate = steps[centeredIndex]
        if (listState.isScrollInProgress && candidate.compareTo(lastEmittedValue) != 0) {
            lastEmittedValue = candidate
            if (hapticsEnabled) {
                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            }
            onSnapSelected(candidate)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        val sidePadding = ((maxWidth - itemWidth) / 2).coerceAtLeast(0.dp)

        // Highlighted center frame
        Surface(
            color = adjBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, adjColor),
            modifier = Modifier.width(itemWidth + 4.dp).height(50.dp),
        ) {}

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            userScrollEnabled = enabled,
            contentPadding = PaddingValues(horizontal = sidePadding),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(steps, key = { _, v -> v.toPlainString() }) { idx, value ->
                val isCenter = idx == centeredIndex
                val tickColor = rememberDiamondAdjColor(value)
                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .height(54.dp)
                        .clickable(enabled = enabled) {
                            lastEmittedValue = value
                            if (hapticsEnabled) {
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            }
                            onSnapSelected(value)
                            scope.launch { listState.animateScrollToItem(idx) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = DiamondPriceEngine.formatCarouselTick(value),
                            style = if (isCenter) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCenter) tickColor else tickColor.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        if (isCenter) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .width(18.dp)
                                    .height(2.5.dp)
                                    .background(adjColor, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
    if (currentAdj > BigDecimal("100")) {
        Text(
            "Manual premium (${DiamondPriceEngine.formatPercent(currentAdj, 2)}) exceeds carousel +100% range — exact manual value preserved.",
            style = MaterialTheme.typography.labelSmall,
            color = adjColor,
        )
    }
}

/**
 * Compact Pricing Transparency & Historical Comparison Card (Sections 7, 10, 15).
 */
@Composable
internal fun DiamondPricingTransparencyCard(
    shape: DiamondCalcShape,
    benchmarkShape: DiamondBenchmarkShape,
    weightBd: BigDecimal?,
    colorGrade: String,
    clarityGrade: String,
    lookup: DiamondBracketLookupResult,
    result: DiamondPriceCalculationResult,
    sourceLabel: String,
    publicationDate: String,
    currencyDecimals: Int,
    adjustmentDecimals: Int,
    historicalComparison: DiamondHistoricalComparison?,
    settings: DiamondCalculatorSettings,
) {
    val adjColor = rememberDiamondAdjColor(result.adjustmentPct)
    val convRate = if (settings.currencyEnabled) DiamondPriceEngine.parseDecimal(settings.currencyRateToUsd) else null
    val convSym = DiamondPriceEngine.currencySymbolFor(settings.currencyCode)
    val isStaleRate = settings.currencyEnabled && DiamondPriceStore.isCurrencyRateStale(settings.currencyRateUpdatedUtc)

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val weightLabel = weightBd?.toPlainString()?.let { "$it ct" } ?: "— ct"
            Text(
                "${shape.label} · $weightLabel · $colorGrade · $clarityGrade",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            // Reference Table, Pricing Convention & Actual Weight transparency
            if (lookup.matchedEntry != null) {
                Surface(
                    color = if (lookup.isList10Fallback) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Reference Table: ${lookup.bracketLabel} (${benchmarkShape.key})" +
                                if (lookup.usedFlToIfMapping) " · FL→IF" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Pricing Convention: ${lookup.convention.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lookup.isList10Fallback) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            "Actual Calculation Weight: $weightLabel · Source: $sourceLabel ($publicationDate)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Benchmark & Net Valuation Summary
            if (result.valid) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp))
                if (result.hasReferenceBenchmark && result.benchmarkPerCt != null && result.benchmarkTotal != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Benchmark $/ct", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$${DiamondPriceEngine.formatGroupedCurrency(result.benchmarkPerCt, currencyDecimals)}/ct", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Benchmark Total ($weightLabel)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$${DiamondPriceEngine.formatGroupedCurrency(result.benchmarkTotal, currencyDecimals)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                    result.adjustmentPct?.let { adj ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Discount / Premium", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (adj.compareTo(BigDecimal.ZERO) == 0) "RAP (0%)" else DiamondPriceEngine.formatPercent(adj, adjustmentDecimals),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = adjColor,
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Adjusted $/ct (USD)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "$${DiamondPriceEngine.formatGroupedCurrency(result.netPerCt, currencyDecimals)}/ct",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Adjusted Total (USD)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "$${DiamondPriceEngine.formatGroupedCurrency(result.netTotal, currencyDecimals)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Optional Secondary Currency Conversion (USD remains primary!)
                if (settings.currencyEnabled && !settings.currencyCode.equals("USD", ignoreCase = true) && convRate != null) {
                    val convPerCt = DiamondPriceEngine.convertFromUsd(result.netPerCt, convRate)
                    val convTotal = DiamondPriceEngine.convertFromUsd(result.netTotal, convRate)
                    if (convPerCt != null && convTotal != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${settings.currencyCode}: $convSym${DiamondPriceEngine.formatGroupedCurrency(convPerCt, currencyDecimals)}/ct  ·  Total $convSym${DiamondPriceEngine.formatGroupedCurrency(convTotal, currencyDecimals)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Rate: 1 USD = ${convRate.stripTrailingZeros().toPlainString()} ${settings.currencyCode} · ${settings.currencyRateSource}" +
                                        (if (settings.currencyRateUpdatedUtc.isNotBlank()) " · ${settings.currencyRateUpdatedUtc}" else "") +
                                        (if (isStaleRate) " · STALE RATE" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isStaleRate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Historical Price List Comparison (when a prior retained local list exists!)
            if (historicalComparison != null) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp))
                val deltaColor = rememberDiamondAdjColor(historicalComparison.deltaPerCt)
                val pctStr = historicalComparison.deltaPct?.let { " (${DiamondPriceEngine.formatPercent(it, 2)})" }.orEmpty()
                Text(
                    "Historical List Change (${historicalComparison.previousDate} → ${historicalComparison.currentDate}):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Prev $${DiamondPriceEngine.formatGroupedCurrency(historicalComparison.previousPerCt, 0)}/ct → Curr $${DiamondPriceEngine.formatGroupedCurrency(historicalComparison.currentPerCt, 0)}/ct · ${DiamondPriceEngine.formatSignedMoney(historicalComparison.deltaPerCt, 0)}$pctStr",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = deltaColor,
                )
            }
        }
    }
}

/**
 * Compact Optional Professional Quick Markup Controls (Section 8).
 * Clearly separates Markup % from Margin % and shows the exact calculation basis.
 */
@Composable
internal fun DiamondQuickMarkupCard(
    weightBd: BigDecimal?,
    benchmarkPerCt: BigDecimal?,
    adjustedPurchasePerCt: BigDecimal?,
    settings: DiamondCalculatorSettings,
    resetTrigger: Int = 0,
    onApplySellingToTrading: (BigDecimal, BigDecimal) -> Unit,
    onChangeBasis: (DiamondMarkupBasis) -> Unit,
) {
    var selectedSlot by remember(resetTrigger) { mutableIntStateOf(0) } // 0 = none, 1 = markup1, 2 = markup2
    val m1 = DiamondPriceEngine.parseDecimal(settings.customMarkup1Pct) ?: BigDecimal("15")
    val m2 = DiamondPriceEngine.parseDecimal(settings.customMarkup2Pct) ?: BigDecimal("30")
    val activeMarkup = when (selectedSlot) {
        1 -> m1
        2 -> m2
        else -> null
    }
    val markupRes = remember(weightBd, activeMarkup, settings.markupBasis, benchmarkPerCt, adjustedPurchasePerCt) {
        if (activeMarkup == null) null
        else DiamondPriceEngine.calculateMarkup(
            weightCt = weightBd,
            markupPct = activeMarkup,
            basis = settings.markupBasis,
            benchmarkPerCt = benchmarkPerCt,
            adjustedPurchasePerCt = adjustedPurchasePerCt,
        )
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdaptiveHeaderActionRow(
                title = "Quick Markup (${settings.markupBasis.shortLabel})",
                titleStyle = MaterialTheme.typography.titleSmall,
                titleFontWeight = FontWeight.Bold,
            ) {
                ResponsiveActionRow(horizontalSpacing = 6.dp) {
                    FilterChip(
                        selected = selectedSlot == 1,
                        enabled = weightBd != null && weightBd > BigDecimal.ZERO,
                        onClick = { selectedSlot = if (selectedSlot == 1) 0 else 1 },
                        label = { NoWrapLabel("+${m1.stripTrailingZeros().toPlainString()}% Markup", style = MaterialTheme.typography.labelSmall) },
                    )
                    FilterChip(
                        selected = selectedSlot == 2,
                        enabled = weightBd != null && weightBd > BigDecimal.ZERO,
                        onClick = { selectedSlot = if (selectedSlot == 2) 0 else 2 },
                        label = { NoWrapLabel("+${m2.stripTrailingZeros().toPlainString()}% Markup", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DiamondMarkupBasis.entries.forEach { basis ->
                    FilterChip(
                        selected = settings.markupBasis == basis,
                        onClick = { onChangeBasis(basis) },
                        label = { NoWrapLabel(basis.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            markupRes?.let { res ->
                if (!res.valid) {
                    Text(res.errorMessage ?: "Enter valid inputs for markup.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Sell $${DiamondPriceEngine.formatGroupedCurrency(res.sellingPerCt, settings.currencyDecimals)}/ct  ·  Total $${DiamondPriceEngine.formatGroupedCurrency(res.sellingTotal, settings.currencyDecimals)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Basis: ${res.basis.label} ($${DiamondPriceEngine.formatGroupedCurrency(res.costBasisTotal, settings.currencyDecimals)}) · Profit: +$${DiamondPriceEngine.formatGroupedCurrency(res.profitAmount, settings.currencyDecimals)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            val benchText = res.sellingAdjVsBenchmarkPct?.let { " · Sell vs List: ${DiamondPriceEngine.formatPercent(it, 2)}" }.orEmpty()
                            Text(
                                "Markup: ${DiamondPriceEngine.formatPercent(res.markupPct, 2)}  |  True Margin: ${DiamondPriceEngine.formatPercent(res.impliedMarginPct, 2)}$benchText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            OutlinedButton(
                                onClick = { onApplySellingToTrading(res.sellingPerCt, res.sellingTotal) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { NoWrapLabel("Send to Purchase / Profit Calculator") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expandable Purchase Cost, Selling Price, Additional Expenses & Profit/Margin Calculator (Section 9).
 * Collapsed by default so the main pricing desk stays fast and uncluttered.
 */
@Composable
internal fun DiamondTradingProfitCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    weightBd: BigDecimal?,
    benchmarkPerCt: BigDecimal?,
    netPerCt: BigDecimal?,
    netTotal: BigDecimal?,
    purchasePerCtText: String,
    purchaseTotalText: String,
    sellingPerCtText: String,
    sellingTotalText: String,
    expensesText: String,
    currencyDecimals: Int,
    onPurchasePerCtChange: (String) -> Unit,
    onPurchaseTotalChange: (String) -> Unit,
    onSellingPerCtChange: (String) -> Unit,
    onSellingTotalChange: (String) -> Unit,
    onExpensesChange: (String) -> Unit,
    onFillPurchaseFromNet: () -> Unit,
    onFillSellingFromNet: () -> Unit,
    onClearTrading: () -> Unit,
) {
    val purchaseTotalBd = DiamondPriceEngine.parseDecimal(purchaseTotalText)
        ?: DiamondPriceEngine.parseDecimal(purchasePerCtText)?.let { p -> weightBd?.multiply(p, DiamondPriceEngine.MC) }
    val sellingTotalBd = DiamondPriceEngine.parseDecimal(sellingTotalText)
        ?: DiamondPriceEngine.parseDecimal(sellingPerCtText)?.let { s -> weightBd?.multiply(s, DiamondPriceEngine.MC) }
    val expensesBd = DiamondPriceEngine.parseDecimal(expensesText) ?: BigDecimal.ZERO

    val profitRes = remember(weightBd, benchmarkPerCt, purchaseTotalBd, sellingTotalBd, expensesBd) {
        if (purchaseTotalBd == null || sellingTotalBd == null) null
        else DiamondPriceEngine.calculateTradeProfit(
            weightCt = weightBd,
            benchmarkPerCt = benchmarkPerCt,
            purchaseTotal = purchaseTotalBd,
            sellingTotal = sellingTotalBd,
            additionalExpenses = expensesBd,
        )
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdaptiveHeaderActionRow(
                title = "Purchase, Selling & Profit Calculator",
                titleStyle = MaterialTheme.typography.titleSmall,
                titleFontWeight = FontWeight.Bold,
                subtitle = if (!expanded) "Collapsed — tap to calculate Gross/Net Profit, Markup % & Margin %" else null,
            ) {
                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { NoWrapLabel(if (expanded) "Collapse" else "Expand") }
            }

            if (expanded) {
                ResponsiveActionRow(horizontalSpacing = 6.dp) {
                    FilledTonalButton(
                        enabled = netPerCt != null && netTotal != null && weightBd != null && weightBd > BigDecimal.ZERO,
                        onClick = onFillPurchaseFromNet,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Use Net as Purchase") }
                    OutlinedButton(
                        enabled = netPerCt != null && netTotal != null && weightBd != null && weightBd > BigDecimal.ZERO,
                        onClick = onFillSellingFromNet,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Use Net as Selling") }
                    TextButton(
                        onClick = onClearTrading,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { NoWrapLabel("Clear") }
                }

                // Bidirectional Purchase fields
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePerCtText,
                        onValueChange = onPurchasePerCtChange,
                        label = { NoWrapLabel("Buy $/ct") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = purchaseTotalText,
                        onValueChange = onPurchaseTotalChange,
                        label = { NoWrapLabel("Buy Total $") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Bidirectional Selling fields
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellingPerCtText,
                        onValueChange = onSellingPerCtChange,
                        label = { NoWrapLabel("Sell $/ct") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sellingTotalText,
                        onValueChange = onSellingTotalChange,
                        label = { NoWrapLabel("Sell Total $") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = expensesText,
                    onValueChange = onExpensesChange,
                    label = { Text("Additional Expenses $ (Cert, Shipping, Setting, Insurance)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (profitRes != null && profitRes.valid) {
                    val grossColor = rememberDiamondAdjColor(profitRes.grossProfit)
                    val netColor = rememberDiamondAdjColor(profitRes.netProfit)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Gross Profit (excl. expenses)", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    DiamondPriceEngine.formatSignedMoney(profitRes.grossProfit, currencyDecimals),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = grossColor,
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Net Profit (after $${DiamondPriceEngine.formatGroupedCurrency(profitRes.additionalExpenses, currencyDecimals)} expenses)", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    DiamondPriceEngine.formatSignedMoney(profitRes.netProfit, currencyDecimals),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = netColor,
                                )
                            }
                            HorizontalDivider(Modifier.padding(vertical = 2.dp))
                            Text(
                                "Markup % (Gross / Buy): ${profitRes.grossMarkupPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "N/A"}  ·  " +
                                    "Net Markup % (Buy + Exp): ${profitRes.netMarkupPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "N/A"}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Text(
                                "Gross Margin % (of Sell): ${profitRes.grossMarginPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "N/A"}  ·  " +
                                    "Net Margin % (of Sell): ${profitRes.netMarginPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "N/A"}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            if (profitRes.purchaseAdjVsBenchmarkPct != null || profitRes.sellingAdjVsBenchmarkPct != null) {
                                Text(
                                    "Vs Benchmark — Buy: ${profitRes.purchaseAdjVsBenchmarkPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "—"}  ·  " +
                                        "Sell: ${profitRes.sellingAdjVsBenchmarkPct?.let { DiamondPriceEngine.formatPercent(it, 2) } ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Enter carat weight, purchase price, and selling price to view Gross/Net Profit, Markup %, and Profit Margin %.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
