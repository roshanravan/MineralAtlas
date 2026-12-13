package com.roshanravan.mineralatlas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android asset loader and local offline SharedPreferences Favorites adapter for
 * MineralAtlas Birthstones, Anniversaries & Gemstone Traditions (v1.0.0-rc4 Build 45).
 */
internal object BirthstonesTraditionsStore {
    private const val ASSET_PATH = "knowledge/birthstones_traditions.json"
    private const val PREFS_NAME = "mineralatlas_birthstones_traditions"
    private const val KEY_FAVORITES = "favorite_tradition_keys"

    @Volatile
    private var cached: Pair<String, BirthstonesTraditionsDataset>? = null

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val v = optString(i).trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    }

    fun loadDataset(context: Context): BirthstonesTraditionsDataset {
        val key = context.packageCodePath
        cached?.takeIf { it.first == key }?.let { return it.second }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrElse {
            BirthstonesTraditionsDataset(
                schema = "mineralatlas.birthstones_traditions.v1",
                disclaimer = "Modern birthstone and anniversary tables reflect jewelry trade conventions; historical, zodiac, planetary, and folklore traditions are cultural references only.",
                sources = emptyList(),
                monthBirthstones = emptyList(),
                weddingAnniversaries = emptyList(),
                zodiacGems = emptyList(),
                seasonalGems = emptyList(),
                planetaryTraditions = emptyList(),
                daysOfWeek = emptyList(),
                historicalSymbolism = emptyList(),
                culturalTraditions = emptyList(),
                giftOccasions = emptyList(),
            )
        }
        cached = key to loaded
        return loaded
    }

    internal fun parseJson(raw: String): BirthstonesTraditionsDataset {
        val root = JSONObject(raw)

        val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
        val sources = (0 until sourcesArr.length()).map { i ->
            val o = sourcesArr.getJSONObject(i)
            TraditionSourceRef(
                id = o.optString("id"),
                title = o.optString("title"),
                author = o.optString("author"),
                year = o.optString("year"),
                category = o.optString("category"),
            )
        }

        val monthsArr = root.optJSONArray("monthBirthstones") ?: JSONArray()
        val months = (0 until monthsArr.length()).map { i ->
            val o = monthsArr.getJSONObject(i)
            val modArr = o.optJSONArray("modern") ?: JSONArray()
            val modern = (0 until modArr.length()).map { j ->
                val g = modArr.getJSONObject(j)
                BirthstoneGemRef(
                    name = g.optString("name"),
                    gemEncyclopediaId = g.optString("gemEncyclopediaId"),
                    mineralQuery = g.optString("mineralQuery"),
                    mohs = g.optString("mohs"),
                    durability = g.optString("durability"),
                    color = g.optString("color"),
                )
            }
            val regObj = o.optJSONObject("regionalVariations") ?: JSONObject()
            val regional = linkedMapOf<String, String>()
            val keys = regObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                regional[k] = regObj.optString(k)
            }
            MonthBirthstoneEntry(
                monthNumber = o.optInt("monthNumber"),
                month = o.optString("month"),
                season = o.optString("season"),
                colorTheme = o.optString("colorTheme"),
                hexAccent = o.optString("hexAccent", "#3B6FA8"),
                modern = modern,
                traditional = o.optJSONArray("traditional").toStringList(),
                historicalNotes = o.optString("historicalNotes"),
                regionalVariations = regional,
                symbolism = o.optString("symbolism"),
                careGuidance = o.optString("careGuidance"),
                zodiacOverlap = o.optJSONArray("zodiacOverlap").toStringList(),
            )
        }

        val annivArr = root.optJSONArray("weddingAnniversaries") ?: JSONArray()
        val anniversaries = (0 until annivArr.length()).map { i ->
            val o = annivArr.getJSONObject(i)
            WeddingAnniversaryEntry(
                year = o.optInt("year"),
                label = o.optString("label"),
                gemstone = o.optString("gemstone"),
                gemEncyclopediaId = o.optString("gemEncyclopediaId"),
                preciousMetal = o.optString("preciousMetal"),
                metalCalcQuery = o.optString("metalCalcQuery", "calc:pm_value"),
                traditionalGift = o.optString("traditionalGift"),
                modernGift = o.optString("modernGift"),
                colorTheme = o.optString("colorTheme"),
                notes = o.optString("notes"),
            )
        }

        val zodiacArr = root.optJSONArray("zodiacGems") ?: JSONArray()
        val zodiacs = (0 until zodiacArr.length()).map { i ->
            val o = zodiacArr.getJSONObject(i)
            ZodiacGemEntry(
                sign = o.optString("sign"),
                dates = o.optString("dates"),
                element = o.optString("element"),
                traditionalGems = o.optJSONArray("traditionalGems").toStringList(),
                modernGems = o.optJSONArray("modernGems").toStringList(),
                primaryGemId = o.optString("primaryGemId"),
                historicalNote = o.optString("historicalNote"),
            )
        }

        val seasonArr = root.optJSONArray("seasonalGems") ?: JSONArray()
        val seasons = (0 until seasonArr.length()).map { i ->
            val o = seasonArr.getJSONObject(i)
            SeasonalGemEntry(
                season = o.optString("season"),
                months = o.optString("months"),
                traditionalGems = o.optJSONArray("traditionalGems").toStringList(),
                primaryGemId = o.optString("primaryGemId"),
                historicalSummary = o.optString("historicalSummary"),
            )
        }

        val planetArr = root.optJSONArray("planetaryTraditions") ?: JSONArray()
        val planets = (0 until planetArr.length()).map { i ->
            val o = planetArr.getJSONObject(i)
            PlanetaryTraditionEntry(
                body = o.optString("body"),
                tradition = o.optString("tradition"),
                gemstone = o.optString("gemstone"),
                gemEncyclopediaId = o.optString("gemEncyclopediaId"),
                historicalContext = o.optString("historicalContext"),
            )
        }

        val dayArr = root.optJSONArray("daysOfWeek") ?: JSONArray()
        val days = (0 until dayArr.length()).map { i ->
            val o = dayArr.getJSONObject(i)
            DayOfWeekGemEntry(
                day = o.optString("day"),
                planetaryRoot = o.optString("planetaryRoot"),
                gemstones = o.optJSONArray("gemstones").toStringList(),
                primaryGemId = o.optString("primaryGemId"),
                historicalNote = o.optString("historicalNote"),
            )
        }

        val symArr = root.optJSONArray("historicalSymbolism") ?: JSONArray()
        val symbolism = (0 until symArr.length()).map { i ->
            val o = symArr.getJSONObject(i)
            HistoricalSymbolismEntry(
                id = o.optString("id"),
                gemstone = o.optString("gemstone"),
                gemEncyclopediaId = o.optString("gemEncyclopediaId"),
                etymology = o.optString("etymology"),
                historicalThemes = o.optString("historicalThemes"),
                culturalOrigins = o.optString("culturalOrigins"),
                scientificDistinction = o.optString("scientificDistinction"),
            )
        }

        val cultArr = root.optJSONArray("culturalTraditions") ?: JSONArray()
        val cultures = (0 until cultArr.length()).map { i ->
            val o = cultArr.getJSONObject(i)
            CulturalTraditionEntry(
                id = o.optString("id"),
                title = o.optString("title"),
                regionPeriod = o.optString("regionPeriod"),
                summary = o.optString("summary"),
                linkedGems = o.optJSONArray("linkedGems").toStringList(),
            )
        }

        val occArr = root.optJSONArray("giftOccasions") ?: JSONArray()
        val occasions = (0 until occArr.length()).map { i ->
            val o = occArr.getJSONObject(i)
            GiftOccasionEntry(
                id = o.optString("id"),
                occasion = o.optString("occasion"),
                summary = o.optString("summary"),
                recommendedGems = o.optJSONArray("recommendedGems").toStringList(),
                recommendedMetals = o.optJSONArray("recommendedMetals").toStringList(),
                suggestedStyles = o.optJSONArray("suggestedStyles").toStringList(),
            )
        }

        return BirthstonesTraditionsDataset(
            schema = root.optString("schema", "mineralatlas.birthstones_traditions.v1"),
            disclaimer = root.optString("disclaimer"),
            sources = sources,
            monthBirthstones = months,
            weddingAnniversaries = anniversaries,
            zodiacGems = zodiacs,
            seasonalGems = seasons,
            planetaryTraditions = planets,
            daysOfWeek = days,
            historicalSymbolism = symbolism,
            culturalTraditions = cultures,
            giftOccasions = occasions,
        )
    }

    fun loadFavorites(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavorite(context: Context, key: String): Set<String> {
        val current = loadFavorites(context).toMutableSet()
        if (!current.add(key)) current.remove(key)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        return current
    }
}
