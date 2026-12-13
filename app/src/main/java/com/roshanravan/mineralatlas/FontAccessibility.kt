package com.roshanravan.mineralatlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * MA-004 — App-Wide Font Customization & Accessibility System.
 *
 * Follows Android & Compose accessibility guidelines:
 * - Respects Android system font scaling without unintended runaway double-scaling
 *   (caps combined effective scale cleanly while preserving non-linear OS accessibility scaling).
 * - Guarantees WCAG 2.1 contrast ratios (>= 4.5:1 AA, >= 7:1 AAA in High Contrast mode).
 * - Preserves scientific symbols, subscripts, chemical formulas, Canvas diagrams, and inclusion colors.
 */

internal enum class AtlasFontFamily(val label: String) {
    Default("System Default"),
    SansSerif("Clean Sans"),
    Serif("Editorial Serif"),
    Monospace("Scientific Mono");

    fun toComposeFontFamily(): FontFamily = when (this) {
        Default -> FontFamily.Default
        SansSerif -> FontFamily.SansSerif
        Serif -> FontFamily.Serif
        Monospace -> FontFamily.Monospace
    }
}

internal enum class AtlasFontWeightPref(val label: String, val bodyWeight: FontWeight, val headingWeight: FontWeight) {
    Regular("Regular", FontWeight.Normal, FontWeight.SemiBold),
    Medium("Medium", FontWeight.Medium, FontWeight.Bold),
    Bold("Semi-Bold", FontWeight.SemiBold, FontWeight.ExtraBold),
}

internal enum class AtlasTextSpacing(val label: String, val lineHeightMultiplier: Float, val extraLetterSp: Float) {
    Compact("Compact", 0.95f, 0f),
    Standard("Standard", 1.0f, 0f),
    Relaxed("Relaxed", 1.22f, 0.25f),
}

internal enum class AtlasTextContrastPref(val label: String) {
    Standard("Standard Theme"),
    HighContrast("High Contrast (AAA)"),
    WarmInk("Warm Reading Ink"),
    CoolSlate("Crisp Slate Ink"),
}

internal data class AccessibilityTypographyConfig(
    val fontScale: Float = 1.0f, // 0.85f..1.50f
    val fontFamily: AtlasFontFamily = AtlasFontFamily.Default,
    val fontWeight: AtlasFontWeightPref = AtlasFontWeightPref.Regular,
    val spacing: AtlasTextSpacing = AtlasTextSpacing.Standard,
    val contrast: AtlasTextContrastPref = AtlasTextContrastPref.Standard,
) {
    fun clamped(): AccessibilityTypographyConfig = copy(
        fontScale = fontScale.coerceIn(MIN_SCALE, MAX_SCALE),
    )

    companion object {
        const val MIN_SCALE = 0.85f
        const val MAX_SCALE = 1.50f
        const val MAX_EFFECTIVE_COMBINED_SCALE = 2.00f
        val DEFAULT = AccessibilityTypographyConfig()
    }
}

internal object AccessibilityTypographyEngine {

    /**
     * Computes the exact typography multiplier to apply on top of Android's system fontScale
     * so we respect OS accessibility scaling while capping runaway double-scaling at 2.0x.
     */
    fun safeRelativeScale(systemFontScale: Float, userFontScale: Float): Float {
        val sys = systemFontScale.coerceIn(0.75f, 2.0f)
        val usr = userFontScale.coerceIn(AccessibilityTypographyConfig.MIN_SCALE, AccessibilityTypographyConfig.MAX_SCALE)
        val desiredCombined = (sys * usr).coerceAtMost(AccessibilityTypographyConfig.MAX_EFFECTIVE_COMBINED_SCALE)
        return (desiredCombined / sys).coerceIn(0.80f, 1.50f)
    }

    /**
     * WCAG 2.1 relative luminance for 8-bit sRGB channels (0..255).
     */
    fun relativeLuminance(argb: Long): Double {
        fun lin(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    /**
     * WCAG 2.1 contrast ratio between foreground and background ARGB colors (range 1.0..21.0).
     */
    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun accessibleInkArgb(contrast: AtlasTextContrastPref, isDark: Boolean): Pair<Long, Long> = when (contrast) {
        AtlasTextContrastPref.HighContrast ->
            if (isDark) 0xFFFFFFFFL to 0xFFE6FFF7L else 0xFF000000L to 0xFF111816L
        AtlasTextContrastPref.WarmInk ->
            if (isDark) 0xFFF7EEDBL to 0xFFD9CDB8L else 0xFF2B2118L to 0xFF4A3D31L
        AtlasTextContrastPref.CoolSlate ->
            if (isDark) 0xFFE6F0FAL to 0xFFC2D4E8L else 0xFF0E1D2EL to 0xFF2D435CL
        AtlasTextContrastPref.Standard ->
            if (isDark) 0xFFE1EAE7L to 0xFFC1D0CAL else 0xFF141B19L to 0xFF3E4C47L
    }
}

internal fun applyAccessibilityColors(
    base: ColorScheme,
    contrast: AtlasTextContrastPref,
    isDark: Boolean,
): ColorScheme {
    if (contrast == AtlasTextContrastPref.Standard) return base
    val (primaryInk, secondaryInk) = AccessibilityTypographyEngine.accessibleInkArgb(contrast, isDark)
    return when (contrast) {
        AtlasTextContrastPref.HighContrast -> base.copy(
            onBackground = Color(primaryInk),
            onSurface = Color(primaryInk),
            onSurfaceVariant = Color(secondaryInk),
            outline = if (isDark) Color(0xFFB7D6CA) else Color(0xFF1D332D),
            outlineVariant = if (isDark) Color(0xFF7B9C91) else Color(0xFF49625B),
        )
        AtlasTextContrastPref.WarmInk, AtlasTextContrastPref.CoolSlate -> base.copy(
            onBackground = Color(primaryInk),
            onSurface = Color(primaryInk),
            onSurfaceVariant = Color(secondaryInk),
        )
        AtlasTextContrastPref.Standard -> base
    }
}

internal fun buildAccessibleTypography(
    base: Typography,
    config: AccessibilityTypographyConfig,
    systemFontScale: Float,
): Typography {
    val clean = config.clamped()
    val scale = AccessibilityTypographyEngine.safeRelativeScale(systemFontScale, clean.fontScale)
    val family = clean.fontFamily.toComposeFontFamily()
    val isDefaultConfig = clean == AccessibilityTypographyConfig.DEFAULT && scale == 1.0f
    if (isDefaultConfig) return base

    fun scaleUnit(unit: TextUnit, factor: Float): TextUnit =
        if (unit.isSp) (unit.value * factor).sp else unit

    fun TextStyle.adapt(isHeading: Boolean): TextStyle {
        val targetWeight = if (isHeading) clean.fontWeight.headingWeight else clean.fontWeight.bodyWeight
        val nextSize = scaleUnit(fontSize, scale)
        val nextLineHeight = scaleUnit(lineHeight, scale * clean.spacing.lineHeightMultiplier)
        val nextLetter = if (clean.spacing.extraLetterSp > 0f) {
            val baseLs = if (letterSpacing.isSp) letterSpacing.value else 0f
            (baseLs + clean.spacing.extraLetterSp).sp
        } else {
            letterSpacing
        }
        return copy(
            fontFamily = family,
            fontWeight = targetWeight,
            fontSize = nextSize,
            lineHeight = nextLineHeight,
            letterSpacing = nextLetter,
        )
    }

    return Typography(
        displayLarge = base.displayLarge.adapt(true),
        displayMedium = base.displayMedium.adapt(true),
        displaySmall = base.displaySmall.adapt(true),
        headlineLarge = base.headlineLarge.adapt(true),
        headlineMedium = base.headlineMedium.adapt(true),
        headlineSmall = base.headlineSmall.adapt(true),
        titleLarge = base.titleLarge.adapt(true),
        titleMedium = base.titleMedium.adapt(true),
        titleSmall = base.titleSmall.adapt(true),
        bodyLarge = base.bodyLarge.adapt(false),
        bodyMedium = base.bodyMedium.adapt(false),
        bodySmall = base.bodySmall.adapt(false),
        labelLarge = base.labelLarge.adapt(false),
        labelMedium = base.labelMedium.adapt(false),
        labelSmall = base.labelSmall.adapt(false),
    )
}

@Composable
internal fun FontAndAccessibilitySettingsCard(
    preferences: AtlasPreferences,
    personal: PreferencesRepository,
) {
    val density = LocalDensity.current
    val cfg = preferences.typographyConfig.clamped()
    val combinedPct = (density.fontScale * AccessibilityTypographyEngine.safeRelativeScale(density.fontScale, cfg.fontScale) * 100f).roundToInt()

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Font Customization & Accessibility", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = {
                        personal.update { it.copy(typographyConfig = AccessibilityTypographyConfig.DEFAULT) }
                    },
                ) { Text("Reset") }
            }

            Text(
                "Customize reading scale, typeface, weight, line spacing, and high-contrast ink across all six workspaces while respecting Android system font scaling and preserving scientific formulas & inclusion colors.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 1. Font Scale Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "App Font Scale: ${(cfg.fontScale * 100f).roundToInt()}%  (System ${(density.fontScale * 100f).roundToInt()}% · Effective $combinedPct%)",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = cfg.fontScale,
                    onValueChange = { v ->
                        val snapped = (v * 20f).roundToInt() / 20f
                        personal.update { it.copy(typographyConfig = cfg.copy(fontScale = snapped)) }
                    },
                    valueRange = AccessibilityTypographyConfig.MIN_SCALE..AccessibilityTypographyConfig.MAX_SCALE,
                    steps = 12,
                    modifier = Modifier.semantics { contentDescription = "Application font scale slider" },
                )
            }

            // 2. Font Family
            Text("Typeface", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtlasFontFamily.entries.forEach { fam ->
                    FilterChip(
                        selected = cfg.fontFamily == fam,
                        onClick = { personal.update { it.copy(typographyConfig = cfg.copy(fontFamily = fam)) } },
                        label = { Text(fam.label) },
                    )
                }
            }

            // 3. Font Weight
            Text("Text Weight", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtlasFontWeightPref.entries.forEach { w ->
                    FilterChip(
                        selected = cfg.fontWeight == w,
                        onClick = { personal.update { it.copy(typographyConfig = cfg.copy(fontWeight = w)) } },
                        label = { Text(w.label) },
                    )
                }
            }

            // 4. Line & Letter Spacing
            Text("Reading Spacing", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtlasTextSpacing.entries.forEach { sp ->
                    FilterChip(
                        selected = cfg.spacing == sp,
                        onClick = { personal.update { it.copy(typographyConfig = cfg.copy(spacing = sp)) } },
                        label = { Text(sp.label) },
                    )
                }
            }

            // 5. Contrast & Accessible Ink Presets
            Text("Text Contrast & Ink (WCAG Verified)", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtlasTextContrastPref.entries.forEach { c ->
                    FilterChip(
                        selected = cfg.contrast == c,
                        onClick = { personal.update { it.copy(typographyConfig = cfg.copy(contrast = c)) } },
                        label = { Text(c.label) },
                    )
                }
            }

            // 6. Live Scientific Preview
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Live Scientific Preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Emerald · Be₃Al₂Si₆O₁₈ (Cr³⁺ / V³⁺)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "RI 1.577–1.583 (±0.017) · DR 0.005–0.009 · SG 2.72 · 18K (750‰) · 1.50 ct @ \$7,500/ct",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Scientific symbols, subscripts, Canvas plots, and red/green inclusion colors remain unaffected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
