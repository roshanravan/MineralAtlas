package com.roshanravan.mineralatlas

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

internal enum class AtlasTheme(val label: String) {
    System("System"), Light("Light"), Dark("Dark"), Amoled("AMOLED")
}

internal enum class BrowseLayout(val label: String) {
    List("List"), Grid("Grid")
}

internal enum class HomePinnedLayoutMode(val label: String) {
    Automatic("Automatic"), Grid("Grid"), List("List")
}

internal enum class UserRole(val key: String, val label: String, val description: String) {
    ALL_TOOLS("all_tools", "All Tools", "Neutral search ranking across every workspace"),
    GEMOLOGIST_LAB("gemologist_lab", "Gemologist / Lab", "Prioritizes identification, optics, spectroscopy, colorimetry & plotting"),
    WHOLESALER_DEALER("wholesaler_dealer", "Wholesaler / Dealer", "Prioritizes pricing, recut yield, dealer ledger, credit, brokerage & AML/KYC"),
    APPRAISER("appraiser", "Appraiser", "Prioritizes examination workbench, appraisal, history, period ID & multi-lab reports"),
    COLLECTOR_STUDENT("collector_student", "Collector / Student", "Prioritizes encyclopedias, dictionary, birthstones, knowledge maps & guides");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ALL_TOOLS
    }
}

internal fun resolveInitialHomePins(
    hasStoredKey: Boolean,
    storedIds: List<String>,
): List<String> = if (!hasStoredKey) DEFAULT_HOME_PIN_IDS else normalizeFeatureIds(storedIds)

internal data class AtlasPreferences(
    val theme: AtlasTheme = AtlasTheme.System,
    val dynamicColors: Boolean = false,
    val layout: BrowseLayout = BrowseLayout.List,
    val favorites: List<Long> = emptyList(),
    val recent: List<Long> = emptyList(),
    val searches: List<String> = emptyList(),
    val dictionaryBookmarks: Set<String> = emptySet(),
    val identifyMode: IdentifyMode = IdentifyMode.Quick,
    val gemologyPins: List<Toolkit> = PinSurface.Gemology.defaults,
    val jewelryPins: List<Toolkit> = PinSurface.Jewelry.defaults,
    val toolPins: List<Toolkit> = PinSurface.Tools.defaults,
    val homePinnedFeatureIds: List<String> = DEFAULT_HOME_PIN_IDS,
    val showHomePinnedTools: Boolean = true,
    val homePinnedCollapsed: Boolean = false,
    val homePinnedLayoutMode: HomePinnedLayoutMode = HomePinnedLayoutMode.Automatic,
    val welcomeCompleted: Boolean = true,
    val guidedAssistanceEnabled: Boolean = true,
    val contextualTipsEnabled: Boolean = true,
    val practicalExamplesEnabled: Boolean = true,
    val whatsNewEnabled: Boolean = true,
    val seenFeatureHints: Set<String> = emptySet(),
    val lastWhatsNewVersionCode: Int = 0,
    val typographyConfig: AccessibilityTypographyConfig = AccessibilityTypographyConfig.DEFAULT,
    val activeRole: UserRole = UserRole.ALL_TOOLS,
) {
    fun withDictionaryBookmark(id: String) = copy(dictionaryBookmarks =
        if (id in dictionaryBookmarks) dictionaryBookmarks - id else dictionaryBookmarks + id)
    fun withFavorite(id: Long) = copy(favorites = if (id in favorites) favorites - id else listOf(id) + favorites)
    fun withViewed(id: Long) = copy(recent = (listOf(id) + (recent - id)).take(20))
    fun withSearch(query: String): AtlasPreferences {
        val value = query.trim().take(160)
        if (value.isEmpty()) return this
        return copy(searches = (listOf(value) + searches.filterNot { it.equals(value, ignoreCase = true) }).take(12))
    }
    fun withHomePinToggled(featureId: String): AtlasPreferences =
        copy(homePinnedFeatureIds = toggleFeaturePin(homePinnedFeatureIds, featureId))
    fun withHomePinMoved(featureId: String, delta: Int): AtlasPreferences =
        copy(homePinnedFeatureIds = moveFeaturePin(homePinnedFeatureIds, featureId, delta))
    fun withResetHomePinsToDefault(): AtlasPreferences =
        copy(homePinnedFeatureIds = DEFAULT_HOME_PIN_IDS)
}

internal fun defaultWelcomeCompleted(
    hasStoredFlag: Boolean,
    storedFlag: Boolean,
    hasPriorPreferences: Boolean,
    upgradedInstall: Boolean,
): Boolean = if (hasStoredFlag) storedFlag else (hasPriorPreferences || upgradedInstall)

internal class PreferencesRepository(context: Context) {
    private val storage = context.getSharedPreferences("atlas_personal", Context.MODE_PRIVATE)
    private val initialWelcomeCompleted = run {
        val hasFlag = storage.contains("welcome_completed")
        val stored = storage.getBoolean("welcome_completed", true)
        val hasPriorPrefs = storage.all.isNotEmpty() ||
            context.getSharedPreferences("identification_history", Context.MODE_PRIVATE).all.isNotEmpty() ||
            context.getSharedPreferences("weight_estimator", Context.MODE_PRIVATE).all.isNotEmpty()
        val upgraded = try {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            (info.lastUpdateTime - info.firstInstallTime) > 10_000L
        } catch (_: Exception) {
            false
        }
        val completed = defaultWelcomeCompleted(hasFlag, stored, hasPriorPrefs, upgraded)
        if (!hasFlag && completed) {
            storage.edit { putBoolean("welcome_completed", true) }
        }
        completed
    }
    private val mutable = MutableStateFlow(AtlasPreferences(
        theme = AtlasTheme.entries.firstOrNull { it.name == storage.getString("theme", null) } ?: AtlasTheme.System,
        dynamicColors = storage.getBoolean("dynamic", false),
        layout = BrowseLayout.entries.firstOrNull { it.name == storage.getString("layout", null) } ?: BrowseLayout.List,
        favorites = readArray("favorites") { array, i -> array.optLong(i, -1).takeIf { it >= 0 } },
        recent = readArray("recent") { array, i -> array.optLong(i, -1).takeIf { it >= 0 } },
        searches = readArray("searches") { array, i -> array.optString(i).takeIf(String::isNotBlank) },
        dictionaryBookmarks = readArray("dictionary_bookmarks") { a, i -> a.optString(i).takeIf(String::isNotBlank) }.toSet(),
        identifyMode = IdentifyMode.entries.firstOrNull { it.name == storage.getString("identify_mode", null) } ?: IdentifyMode.Quick,
        gemologyPins = readPins("pinned_gemology", PinSurface.Gemology),
        jewelryPins = readPins("pinned_jewelry", PinSurface.Jewelry),
        toolPins = readPins("pinned_tools", PinSurface.Tools),
        homePinnedFeatureIds = readInitialHomePins(),
        showHomePinnedTools = storage.getBoolean("show_home_pinned_tools", true),
        homePinnedCollapsed = storage.getBoolean("home_pinned_collapsed", false),
        homePinnedLayoutMode = HomePinnedLayoutMode.entries.firstOrNull {
            it.name == storage.getString("home_pinned_layout_mode", null)
        } ?: HomePinnedLayoutMode.Automatic,
        welcomeCompleted = initialWelcomeCompleted,
        guidedAssistanceEnabled = storage.getBoolean("guided_assistance", true),
        contextualTipsEnabled = storage.getBoolean("contextual_tips", true),
        practicalExamplesEnabled = storage.getBoolean("practical_examples", true),
        whatsNewEnabled = storage.getBoolean("whats_new_enabled", true),
        seenFeatureHints = readArray("seen_feature_hints") { a, i -> a.optString(i).takeIf(String::isNotBlank) }.toSet(),
        lastWhatsNewVersionCode = storage.getInt("last_whats_new_version_code", 0),
        typographyConfig = AccessibilityTypographyConfig(
            fontScale = storage.getFloat("a11y_font_scale", 1.0f),
            fontFamily = AtlasFontFamily.entries.firstOrNull { it.name == storage.getString("a11y_font_family", null) } ?: AtlasFontFamily.Default,
            fontWeight = AtlasFontWeightPref.entries.firstOrNull { it.name == storage.getString("a11y_font_weight", null) } ?: AtlasFontWeightPref.Regular,
            spacing = AtlasTextSpacing.entries.firstOrNull { it.name == storage.getString("a11y_text_spacing", null) } ?: AtlasTextSpacing.Standard,
            contrast = AtlasTextContrastPref.entries.firstOrNull { it.name == storage.getString("a11y_text_contrast", null) } ?: AtlasTextContrastPref.Standard,
        ).clamped(),
        activeRole = UserRole.fromKey(storage.getString("active_role", null)),
    ))
    val state = mutable.asStateFlow()

    @Synchronized
    fun update(change: (AtlasPreferences) -> AtlasPreferences) {
        val updated = change(mutable.value)
        if (updated == mutable.value) return
        storage.edit {
            if (updated.identifyMode != mutable.value.identifyMode) putString("identify_mode", updated.identifyMode.name)
            if (updated.gemologyPins != mutable.value.gemologyPins) putString("pinned_gemology", JSONArray(updated.gemologyPins.map { it.name }).toString())
            if (updated.jewelryPins != mutable.value.jewelryPins) putString("pinned_jewelry", JSONArray(updated.jewelryPins.map { it.name }).toString())
            if (updated.toolPins != mutable.value.toolPins) putString("pinned_tools", JSONArray(updated.toolPins.map { it.name }).toString())
            if (updated.homePinnedFeatureIds != mutable.value.homePinnedFeatureIds) {
                putString("pinned_home_features", JSONArray(normalizeFeatureIds(updated.homePinnedFeatureIds)).toString())
            }
            if (updated.showHomePinnedTools != mutable.value.showHomePinnedTools) {
                putBoolean("show_home_pinned_tools", updated.showHomePinnedTools)
            }
            if (updated.homePinnedCollapsed != mutable.value.homePinnedCollapsed) {
                putBoolean("home_pinned_collapsed", updated.homePinnedCollapsed)
            }
            if (updated.homePinnedLayoutMode != mutable.value.homePinnedLayoutMode) {
                putString("home_pinned_layout_mode", updated.homePinnedLayoutMode.name)
            }
            putBoolean("guided_assistance", updated.guidedAssistanceEnabled)
            putBoolean("contextual_tips", updated.contextualTipsEnabled)
            putBoolean("practical_examples", updated.practicalExamplesEnabled)
            putBoolean("whats_new_enabled", updated.whatsNewEnabled)
            if (updated.seenFeatureHints != mutable.value.seenFeatureHints) {
                putString("seen_feature_hints", JSONArray(updated.seenFeatureHints.toList().sorted()).toString())
            }
            if (updated.lastWhatsNewVersionCode != mutable.value.lastWhatsNewVersionCode) {
                putInt("last_whats_new_version_code", updated.lastWhatsNewVersionCode)
            }
            putString("theme", updated.theme.name)
            putBoolean("dynamic", updated.dynamicColors)
            putString("layout", updated.layout.name)
            putString("favorites", JSONArray(updated.favorites).toString())
            putString("recent", JSONArray(updated.recent).toString())
            putString("searches", JSONArray(updated.searches).toString())
            if (updated.dictionaryBookmarks != mutable.value.dictionaryBookmarks) {
                putString("dictionary_bookmarks", JSONArray(updated.dictionaryBookmarks.toList().sorted()).toString())
            }
            if (updated.welcomeCompleted != mutable.value.welcomeCompleted) {
                putBoolean("welcome_completed", updated.welcomeCompleted)
            }
            if (updated.typographyConfig != mutable.value.typographyConfig) {
                val tc = updated.typographyConfig.clamped()
                putFloat("a11y_font_scale", tc.fontScale)
                putString("a11y_font_family", tc.fontFamily.name)
                putString("a11y_font_weight", tc.fontWeight.name)
                putString("a11y_text_spacing", tc.spacing.name)
                putString("a11y_text_contrast", tc.contrast.name)
            }
            if (updated.activeRole != mutable.value.activeRole) {
                putString("active_role", updated.activeRole.key)
            }
        }
        mutable.value = updated
    }

    private fun readInitialHomePins(): List<String> {
        val hasKey = storage.contains("pinned_home_features")
        val stored = readArray("pinned_home_features") { a, i -> a.optString(i).takeIf(String::isNotBlank) }
        val resolved = resolveInitialHomePins(hasStoredKey = hasKey, storedIds = stored)
        if (!hasKey) {
            storage.edit { putString("pinned_home_features", JSONArray(resolved).toString()) }
        }
        return resolved
    }

    private fun readPins(key: String, surface: PinSurface): List<Toolkit> =
        if (!storage.contains(key)) surface.defaults else normalizePins(readArray(key) { a, i -> a.optString(i) })

    private fun <T : Any> readArray(key: String, parse: (JSONArray, Int) -> T?): List<T> {
        val value = storage.getString(key, null) ?: return emptyList()
        val array = try {
            JSONArray(value)
        } catch (_: org.json.JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { parse(array, it) }
    }
}
