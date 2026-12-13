package com.roshanravan.mineralatlas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * MA-002 — Precious Metal Market Price References (Pure Kotlin Engine + Offline Store + Compose UI).
 *
 * Strictly uses external browser intents (Kitco public charts or user-validated custom HTTPS URL)
 * plus explicit Paste/Copy and local manual price persistence. Zero scraping, zero market APIs,
 * and zero network permission dependency for this feature.
 */

internal enum class PreciousMetalKind(
    val symbol: String,
    val label: String,
    val kitcoUrl: String,
    val defaultFineness: String,
) {
    Gold("Au", "Gold", "https://www.kitco.com/charts/gold", "750"),
    Silver("Ag", "Silver", "https://www.kitco.com/charts/silver", "925"),
    Platinum("Pt", "Platinum", "https://www.kitco.com/charts/platinum", "950"),
    Palladium("Pd", "Palladium", "https://www.kitco.com/charts/palladium", "950");

    companion object {
        fun fromSymbol(raw: String?): PreciousMetalKind =
            entries.firstOrNull { it.symbol.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: Gold
    }
}

internal enum class ManualQuoteTag(val key: String, val label: String) {
    Reference("reference", "Manual Ref"),
    Bid("bid", "Bid"),
    Ask("ask", "Ask"),
    Negotiated("negotiated", "Negotiated");

    companion object {
        fun fromKey(raw: String?): ManualQuoteTag =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Reference
    }
}

internal data class SavedMetalPrice(
    val metal: PreciousMetalKind,
    val pricePerTroyOz: Double,
    val currency: String = "USD",
    val quoteTag: ManualQuoteTag = ManualQuoteTag.Reference,
    val enteredAtUtc: String = "",
)

internal object PreciousMetalPriceEngine {
    const val TROY_OZ_GRAMS = 31.1034768
    const val DWT_PER_TROY_OZ = 20.0
    const val GRAINS_PER_TROY_OZ = 480.0

    fun perGramFromTroyOz(pricePerTroyOz: Double): Double? =
        pricePerTroyOz.takeIf { it.isFinite() && it > 0.0 }?.div(TROY_OZ_GRAMS)

    fun perDwtFromTroyOz(pricePerTroyOz: Double): Double? =
        pricePerTroyOz.takeIf { it.isFinite() && it > 0.0 }?.div(DWT_PER_TROY_OZ)

    fun perGrainFromTroyOz(pricePerTroyOz: Double): Double? =
        pricePerTroyOz.takeIf { it.isFinite() && it > 0.0 }?.div(GRAINS_PER_TROY_OZ)

    fun perKgFromTroyOz(pricePerTroyOz: Double): Double? =
        pricePerTroyOz.takeIf { it.isFinite() && it > 0.0 }?.times(1000.0 / TROY_OZ_GRAMS)

    fun troyOzFromPerGram(pricePerGram: Double): Double? =
        pricePerGram.takeIf { it.isFinite() && it > 0.0 }?.times(TROY_OZ_GRAMS)

    /**
     * Parses a pasted price string such as "$2,645.50", "2645.50 USD/oz", or "31.25"
     * into a validated positive finite Double.
     */
    fun parsePastedPrice(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("""\d[\d,]*(?:\.\d+)?""").find(raw.trim()) ?: return null
        val cleaned = match.value.replace(",", "")
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 && it <= 1_000_000.0 }
    }

    /**
     * Validates an optional user-supplied custom HTTPS market reference URL.
     * Strictly rejects non-HTTPS schemes, whitespace, and malformed hosts.
     */
    fun validateCustomHttpsUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        if (trimmed.any { it.isWhitespace() }) return null
        val afterScheme = trimmed.substring(8)
        val host = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (host.length < 4 || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) return null
        return trimmed
    }

    fun formatCompactConversions(pricePerTroyOz: Double, currency: String = "USD"): String {
        val g = perGramFromTroyOz(pricePerTroyOz) ?: return "Enter a valid positive price"
        val dwt = perDwtFromTroyOz(pricePerTroyOz) ?: return ""
        val kg = perKgFromTroyOz(pricePerTroyOz) ?: return ""
        return String.format(
            Locale.US,
            "%s %.2f/ozt · %.2f/g · %.2f/dwt · %.0f/kg",
            currency, pricePerTroyOz, g, dwt, kg,
        )
    }
}

internal object PreciousMetalPriceStore {
    private const val PREFS = "mineralatlas_metal_price_refs"
    private const val KEY_PRICE_PREFIX = "saved_price_"
    private const val KEY_CUSTOM_URL = "custom_https_reference_url"

    fun loadSavedPrice(context: Context, metal: PreciousMetalKind): SavedMetalPrice? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PRICE_PREFIX + metal.symbol, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val price = o.optDouble("pricePerTroyOz", Double.NaN)
            if (!price.isFinite() || price <= 0.0) return null
            SavedMetalPrice(
                metal = metal,
                pricePerTroyOz = price,
                currency = o.optString("currency", "USD").ifBlank { "USD" },
                quoteTag = ManualQuoteTag.fromKey(o.optString("quoteTag")),
                enteredAtUtc = o.optString("enteredAtUtc", ""),
            )
        }.getOrNull()
    }

    fun saveManualPrice(
        context: Context,
        metal: PreciousMetalKind,
        pricePerTroyOz: Double,
        currency: String = "USD",
        quoteTag: ManualQuoteTag = ManualQuoteTag.Reference,
    ): SavedMetalPrice? {
        if (!pricePerTroyOz.isFinite() || pricePerTroyOz <= 0.0) return null
        val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC)
            .format(Instant.now())
        val entry = SavedMetalPrice(
            metal = metal,
            pricePerTroyOz = pricePerTroyOz,
            currency = currency.ifBlank { "USD" },
            quoteTag = quoteTag,
            enteredAtUtc = stamp,
        )
        val obj = JSONObject().apply {
            put("pricePerTroyOz", entry.pricePerTroyOz)
            put("currency", entry.currency)
            put("quoteTag", entry.quoteTag.key)
            put("enteredAtUtc", entry.enteredAtUtc)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRICE_PREFIX + metal.symbol, obj.toString())
            .apply()
        return entry
    }

    fun loadCustomHttpsUrl(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM_URL, "").orEmpty()

    fun saveCustomHttpsUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CUSTOM_URL).apply()
            return true
        }
        val valid = PreciousMetalPriceEngine.validateCustomHttpsUrl(trimmed) ?: return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_URL, valid).apply()
        return true
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreciousMetalPriceReferenceBar(
    currentFieldValue: String,
    fieldIsPerGram: Boolean = false,
    currency: String = "USD",
    onApplyValue: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedMetal by remember { mutableStateOf(PreciousMetalKind.Gold) }
    var quoteTag by remember { mutableStateOf(ManualQuoteTag.Reference) }
    var savedPrice by remember(selectedMetal) { mutableStateOf(PreciousMetalPriceStore.loadSavedPrice(context, selectedMetal)) }
    var customUrl by remember { mutableStateOf(PreciousMetalPriceStore.loadCustomHttpsUrl(context)) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val parsedCurrent = PreciousMetalPriceEngine.parsePastedPrice(currentFieldValue)
    val currentAsOzt = when {
        parsedCurrent == null -> null
        fieldIsPerGram -> PreciousMetalPriceEngine.troyOzFromPerGram(parsedCurrent)
        else -> parsedCurrent
    }
    val isLocalOverride = savedPrice != null && currentAsOzt != null &&
        kotlin.math.abs(currentAsOzt - savedPrice!!.pricePerTroyOz) > 0.05

    fun openExternalRef(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "No browser installed to open $url", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Market Reference (Manual Entry · Not a Live Quote)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (isLocalOverride) {
                    Text(
                        "Local override",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            // Metal selector (Au, Ag, Pt, Pd)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreciousMetalKind.entries.forEach { metal ->
                    FilterChip(
                        selected = selectedMetal == metal,
                        onClick = {
                            selectedMetal = metal
                            savedPrice = PreciousMetalPriceStore.loadSavedPrice(context, metal)
                            quoteTag = savedPrice?.quoteTag ?: ManualQuoteTag.Reference
                            statusNote = null
                        },
                        label = { Text("${metal.symbol} ${metal.label}", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // Quote label selector (Manual Ref / Bid / Ask / Negotiated)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ManualQuoteTag.entries.forEach { tag ->
                    FilterChip(
                        selected = quoteTag == tag,
                        onClick = { quoteTag = tag },
                        label = { Text(tag.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // External Kitco browser button + Paste / Copy / Save Shared / Custom URL
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilledTonalButton(
                    onClick = { openExternalRef(selectedMetal.kitcoUrl) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Kitco ${selectedMetal.symbol} Chart", style = MaterialTheme.typography.labelSmall)
                }
                if (customUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { openExternalRef(customUrl) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("Custom Ref", style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        val parsed = PreciousMetalPriceEngine.parsePastedPrice(clip)
                        if (parsed != null) {
                            onApplyValue(String.format(Locale.US, "%.2f", parsed))
                            statusNote = "Pasted ${String.format(Locale.US, "%.2f", parsed)} (local to this calculation until saved)."
                        } else {
                            statusNote = "Clipboard does not contain a valid positive price."
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Paste", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        val copyStr = if (currentAsOzt != null) {
                            "${selectedMetal.label} (${quoteTag.label}): " +
                                PreciousMetalPriceEngine.formatCompactConversions(currentAsOzt, currency)
                        } else {
                            currentFieldValue
                        }
                        context.getSystemService(ClipboardManager::class.java)
                            ?.setPrimaryClip(ClipData.newPlainText("Precious Metal Price", copyStr))
                        statusNote = "Copied price conversions to clipboard."
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Copy", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        if (currentAsOzt != null) {
                            savedPrice = PreciousMetalPriceStore.saveManualPrice(
                                context, selectedMetal, currentAsOzt, currency, quoteTag,
                            )
                            statusNote = "Saved shared ${selectedMetal.symbol} manual price (${String.format(Locale.US, "%.2f", currentAsOzt)}/ozt)."
                        } else {
                            statusNote = "Enter a positive price before saving."
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Save Shared ${selectedMetal.symbol}", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(
                    onClick = { showCustomUrlDialog = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("Custom URL", style = MaterialTheme.typography.labelSmall)
                }
            }

            // Live unit conversions for entered price
            if (currentAsOzt != null) {
                Text(
                    PreciousMetalPriceEngine.formatCompactConversions(currentAsOzt, currency),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Shared saved price strip with one-tap Load
            savedPrice?.let { sp ->
                val applyVal = if (fieldIsPerGram) {
                    PreciousMetalPriceEngine.perGramFromTroyOz(sp.pricePerTroyOz) ?: sp.pricePerTroyOz
                } else {
                    sp.pricePerTroyOz
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Saved ${sp.metal.symbol} (${sp.quoteTag.label}): ${sp.currency} ${String.format(Locale.US, "%.2f", sp.pricePerTroyOz)}/ozt · ${sp.enteredAtUtc}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            onApplyValue(String.format(Locale.US, "%.2f", applyVal))
                            statusNote = "Loaded shared ${sp.metal.symbol} manual price."
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("Use Saved", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            statusNote?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    if (showCustomUrlDialog) {
        var draftUrl by remember { mutableStateOf(customUrl) }
        var urlError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            title = { Text("Custom HTTPS Market Reference URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optionally configure your preferred public HTTPS market reference page. Opens strictly in your external browser—MineralAtlas never scrapes or fetches market prices automatically.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = {
                            draftUrl = it
                            urlError = null
                        },
                        label = { Text("https://example.com/metals") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    urlError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (PreciousMetalPriceStore.saveCustomHttpsUrl(context, draftUrl)) {
                        customUrl = PreciousMetalPriceStore.loadCustomHttpsUrl(context)
                        showCustomUrlDialog = false
                    } else {
                        urlError = "Enter a valid https:// URL (or leave blank to clear)."
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomUrlDialog = false }) { Text("Cancel") }
            },
        )
    }
}
