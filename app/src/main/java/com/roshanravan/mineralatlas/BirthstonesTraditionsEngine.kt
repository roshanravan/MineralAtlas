package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (KMP-ready, zero Android dependencies) engine for
 * MineralAtlas Birthstones, Anniversaries & Gemstone Traditions (v1.0.0-rc4 Build 45).
 *
 * Strictly separates modern jewelry trade conventions (JA, AGTA, GIA, NAJ, JJA)
 * from historical, regional, zodiac, planetary, seasonal, day-of-week, and
 * cultural/folklore references. Never presents folklore, symbolism, or astrology
 * as scientifically established physical or medical properties.
 */

internal data class TraditionSourceRef(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val category: String,
)

internal data class BirthstoneGemRef(
    val name: String,
    val gemEncyclopediaId: String,
    val mineralQuery: String,
    val mohs: String,
    val durability: String,
    val color: String,
)

internal data class MonthBirthstoneEntry(
    val monthNumber: Int,
    val month: String,
    val season: String,
    val colorTheme: String,
    val hexAccent: String,
    val modern: List<BirthstoneGemRef>,
    val traditional: List<String>,
    val historicalNotes: String,
    val regionalVariations: Map<String, String>,
    val symbolism: String,
    val careGuidance: String,
    val zodiacOverlap: List<String>,
) {
    val favoriteKey: String get() = "month:$monthNumber"
}

internal data class WeddingAnniversaryEntry(
    val year: Int,
    val label: String,
    val gemstone: String,
    val gemEncyclopediaId: String,
    val preciousMetal: String,
    val metalCalcQuery: String,
    val traditionalGift: String,
    val modernGift: String,
    val colorTheme: String,
    val notes: String,
) {
    val favoriteKey: String get() = "anniv:$year"
}

internal data class ZodiacGemEntry(
    val sign: String,
    val dates: String,
    val element: String,
    val traditionalGems: List<String>,
    val modernGems: List<String>,
    val primaryGemId: String,
    val historicalNote: String,
) {
    val favoriteKey: String get() = "zodiac:${sign.lowercase()}"
}

internal data class SeasonalGemEntry(
    val season: String,
    val months: String,
    val traditionalGems: List<String>,
    val primaryGemId: String,
    val historicalSummary: String,
) {
    val favoriteKey: String get() = "season:${season.lowercase()}"
}

internal data class PlanetaryTraditionEntry(
    val body: String,
    val tradition: String,
    val gemstone: String,
    val gemEncyclopediaId: String,
    val historicalContext: String,
) {
    val favoriteKey: String get() = "planet:${body.substringBefore(' ').lowercase()}"
}

internal data class DayOfWeekGemEntry(
    val day: String,
    val planetaryRoot: String,
    val gemstones: List<String>,
    val primaryGemId: String,
    val historicalNote: String,
) {
    val favoriteKey: String get() = "day:${day.lowercase()}"
}

internal data class HistoricalSymbolismEntry(
    val id: String,
    val gemstone: String,
    val gemEncyclopediaId: String,
    val etymology: String,
    val historicalThemes: String,
    val culturalOrigins: String,
    val scientificDistinction: String,
) {
    val favoriteKey: String get() = "sym:$id"
}

internal data class CulturalTraditionEntry(
    val id: String,
    val title: String,
    val regionPeriod: String,
    val summary: String,
    val linkedGems: List<String>,
) {
    val favoriteKey: String get() = "trad:$id"
}

internal data class GiftOccasionEntry(
    val id: String,
    val occasion: String,
    val summary: String,
    val recommendedGems: List<String>,
    val recommendedMetals: List<String>,
    val suggestedStyles: List<String>,
)

internal data class BirthstonesTraditionsDataset(
    val schema: String,
    val disclaimer: String,
    val sources: List<TraditionSourceRef>,
    val monthBirthstones: List<MonthBirthstoneEntry>,
    val weddingAnniversaries: List<WeddingAnniversaryEntry>,
    val zodiacGems: List<ZodiacGemEntry>,
    val seasonalGems: List<SeasonalGemEntry>,
    val planetaryTraditions: List<PlanetaryTraditionEntry>,
    val daysOfWeek: List<DayOfWeekGemEntry>,
    val historicalSymbolism: List<HistoricalSymbolismEntry>,
    val culturalTraditions: List<CulturalTraditionEntry>,
    val giftOccasions: List<GiftOccasionEntry>,
) {
    val totalRecords: Int
        get() = monthBirthstones.size +
            weddingAnniversaries.size +
            zodiacGems.size +
            seasonalGems.size +
            planetaryTraditions.size +
            daysOfWeek.size +
            historicalSymbolism.size +
            culturalTraditions.size +
            giftOccasions.size
}

internal data class AnniversaryLookupResult(
    val requestedYear: Int,
    val exact: WeddingAnniversaryEntry?,
    val nearestPrevious: WeddingAnniversaryEntry?,
    val nearestNext: WeddingAnniversaryEntry?,
    val summaryNote: String,
)

internal enum class GiftDurabilityFilter(val label: String) {
    Any("Any Durability"),
    HighEveryday("High Everyday (Mohs 7.5–10)"),
    ProtectiveOccasional("Protective / Occasional"),
}

internal data class GiftRecommendation(
    val gemstoneName: String,
    val gemEncyclopediaId: String,
    val mohs: String,
    val durability: String,
    val color: String,
    val matchReason: String,
    val recommendedMetals: List<String>,
    val suggestedStyles: List<String>,
    val careAlert: String,
    val score: Int,
)

internal enum class TraditionSearchCategory(val label: String) {
    Birthstone("Birthstone"),
    Anniversary("Anniversary"),
    Zodiac("Zodiac"),
    Season("Season"),
    Planetary("Planetary / Navaratna"),
    DayOfWeek("Day of Week"),
    Symbolism("Historical Symbolism"),
    Culture("Cultural Tradition"),
    GiftOccasion("Gift Occasion"),
}

internal data class TraditionSearchHit(
    val category: TraditionSearchCategory,
    val title: String,
    val subtitle: String,
    val favoriteKey: String?,
    val primaryGemId: String?,
    val monthNumber: Int? = null,
    val anniversaryYear: Int? = null,
    val occasionId: String? = null,
)

internal object BirthstonesTraditionsEngine {

    fun findBirthstoneByMonth(
        dataset: BirthstonesTraditionsDataset,
        monthNumber: Int,
    ): MonthBirthstoneEntry? = dataset.monthBirthstones.firstOrNull { it.monthNumber == monthNumber }

    fun findBirthstoneByName(
        dataset: BirthstonesTraditionsDataset,
        query: String,
    ): MonthBirthstoneEntry? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        return dataset.monthBirthstones.firstOrNull { m ->
            m.month.lowercase() == q ||
                m.month.lowercase().startsWith(q) ||
                m.monthNumber.toString() == q
        }
    }

    /**
     * Maximum valid calendar day for a month without a specific year.
     * February allows 29 so leap-year birthdays (Feb 29) remain valid.
     */
    fun maxDaysInMonth(month: Int): Int = when (month) {
        2 -> 29
        4, 6, 9, 11 -> 30
        in 1..12 -> 31
        else -> 31
    }

    /**
     * Validates an optional user-entered calendar day for [month] (1..12).
     * Returns null when valid (or blank/null), or a human-readable validation error
     * for impossible dates such as April 31, June 31, or February 30.
     */
    fun validateMonthDay(month: Int, day: Int?): String? {
        if (day == null) return null
        val maxDay = maxDaysInMonth(month)
        val monthName = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        ).getOrElse((month - 1).coerceIn(0, 11)) { "This month" }
        return when {
            day < 1 -> "Enter a calendar day starting at 1."
            day > maxDay && month == 2 -> "$monthName has up to 29 days (enter 1–29; Feb 29 is valid for leap-year birthdays)."
            day > maxDay -> "$monthName has $maxDay days (enter 1–$maxDay)."
            else -> null
        }
    }

    /**
     * Resolves Western tropical zodiac sign from calendar (month 1..12, day 1..maxDaysInMonth(month)).
     * Presented strictly as a cultural/historical calendar reference.
     */
    fun resolveZodiacSignName(month: Int, day: Int): String {
        val m = month.coerceIn(1, 12)
        val d = day.coerceIn(1, maxDaysInMonth(m))
        return when (m) {
            1 -> if (d <= 19) "Capricorn" else "Aquarius"
            2 -> if (d <= 18) "Aquarius" else "Pisces"
            3 -> if (d <= 20) "Pisces" else "Aries"
            4 -> if (d <= 19) "Aries" else "Taurus"
            5 -> if (d <= 20) "Taurus" else "Gemini"
            6 -> if (d <= 21) "Gemini" else "Cancer"
            7 -> if (d <= 22) "Cancer" else "Leo"
            8 -> if (d <= 22) "Leo" else "Virgo"
            9 -> if (d <= 22) "Virgo" else "Libra"
            10 -> if (d <= 22) "Libra" else "Scorpio"
            11 -> if (d <= 21) "Scorpio" else "Sagittarius"
            else -> if (d <= 21) "Sagittarius" else "Capricorn"
        }
    }

    fun findZodiacByDate(
        dataset: BirthstonesTraditionsDataset,
        month: Int,
        day: Int,
    ): ZodiacGemEntry? {
        if (validateMonthDay(month, day) != null) return null
        val signName = resolveZodiacSignName(month, day)
        return dataset.zodiacGems.firstOrNull { it.sign.equals(signName, ignoreCase = true) }
    }

    fun findSeasonByMonth(
        dataset: BirthstonesTraditionsDataset,
        month: Int,
    ): SeasonalGemEntry? {
        val seasonName = when (month.coerceIn(1, 12)) {
            3, 4, 5 -> "Spring"
            6, 7, 8 -> "Summer"
            9, 10, 11 -> "Autumn"
            else -> "Winter"
        }
        return dataset.seasonalGems.firstOrNull { it.season.equals(seasonName, ignoreCase = true) }
    }

    fun findDayOfWeek(
        dataset: BirthstonesTraditionsDataset,
        dayName: String,
    ): DayOfWeekGemEntry? =
        dataset.daysOfWeek.firstOrNull { it.day.equals(dayName.trim(), ignoreCase = true) }

    fun findAnniversaryByYear(
        dataset: BirthstonesTraditionsDataset,
        year: Int,
    ): AnniversaryLookupResult {
        val sorted = dataset.weddingAnniversaries.sortedBy { it.year }
        val clamped = year.coerceAtLeast(1)
        val exact = sorted.firstOrNull { it.year == clamped }
        if (exact != null) {
            return AnniversaryLookupResult(
                requestedYear = clamped,
                exact = exact,
                nearestPrevious = exact,
                nearestNext = sorted.firstOrNull { it.year > clamped },
                summaryNote = "Official milestone match: ${exact.label} (${exact.gemstone} · ${exact.preciousMetal}).",
            )
        }
        val prev = sorted.lastOrNull { it.year < clamped }
        val next = sorted.firstOrNull { it.year > clamped }
        val note = buildString {
            append("Year $clamped does not have a separate canonical JA/AGTA milestone entry beyond annual years 1–20 and 5-year jubilees.")
            if (prev != null && next != null) {
                append(" Closest milestones: ${prev.label} (${prev.gemstone}) and upcoming ${next.label} (${next.gemstone}).")
            } else if (prev != null) {
                append(" Highest standard milestone: ${prev.label} (${prev.gemstone}).")
            }
        }
        return AnniversaryLookupResult(
            requestedYear = clamped,
            exact = null,
            nearestPrevious = prev,
            nearestNext = next,
            summaryNote = note,
        )
    }

    fun isHighEverydayDurability(durability: String): Boolean {
        val d = durability.lowercase()
        return d.contains("very high") || d.startsWith("high") || d == "good"
    }

    fun recommendGifts(
        dataset: BirthstonesTraditionsDataset,
        occasionId: String,
        birthMonth: Int? = null,
        anniversaryYear: Int? = null,
        durabilityFilter: GiftDurabilityFilter = GiftDurabilityFilter.Any,
        colorQuery: String = "",
        metalQuery: String = "",
    ): List<GiftRecommendation> {
        val occasion = dataset.giftOccasions.firstOrNull { it.id == occasionId }
            ?: dataset.giftOccasions.firstOrNull()
            ?: return emptyList()

        // Build canonical catalog of birthstone gem refs with care notes
        val gemCatalog = linkedMapOf<String, Pair<BirthstoneGemRef, String>>()
        for (m in dataset.monthBirthstones) {
            for (g in m.modern) {
                gemCatalog.putIfAbsent(g.gemEncyclopediaId, g to m.careGuidance)
            }
        }

        val monthEntry = birthMonth?.let { findBirthstoneByMonth(dataset, it) }
        val annivResult = anniversaryYear?.let { findAnniversaryByYear(dataset, it) }
        val annivEntry = annivResult?.exact ?: annivResult?.nearestNext ?: annivResult?.nearestPrevious

        val colorQ = colorQuery.trim().lowercase()
        val metalQ = metalQuery.trim().lowercase()

        val candidates = mutableListOf<GiftRecommendation>()
        for ((gemId, pair) in gemCatalog) {
            val (gem, care) = pair

            // Filter by durability preference
            val isHigh = isHighEverydayDurability(gem.durability)
            if (durabilityFilter == GiftDurabilityFilter.HighEveryday && !isHigh) continue
            if (durabilityFilter == GiftDurabilityFilter.ProtectiveOccasional && isHigh) continue

            // Filter by color query if supplied
            if (colorQ.isNotEmpty()) {
                val colorHaystack = "${gem.color} ${gem.name}".lowercase()
                if (!colorHaystack.contains(colorQ)) continue
            }

            var score = 0
            val reasons = mutableListOf<String>()

            val matchesOccasion = occasion.recommendedGems.any {
                gem.name.contains(it, ignoreCase = true) || it.contains(gem.name, ignoreCase = true)
            }
            if (matchesOccasion) {
                score += 40
                reasons += "Matches ${occasion.occasion}"
            }

            if (monthEntry != null && monthEntry.modern.any { it.gemEncyclopediaId == gemId }) {
                score += 55
                reasons += "${monthEntry.month} Modern Birthstone"
            }

            if (annivEntry != null &&
                (annivEntry.gemEncyclopediaId == gemId ||
                    annivEntry.gemstone.contains(gem.name, ignoreCase = true))
            ) {
                score += 55
                reasons += "${annivEntry.label} Gemstone"
            }

            if (colorQ.isNotEmpty()) {
                score += 20
                reasons += "Matches color '$colorQuery'"
            }

            val metals = buildList {
                if (annivEntry != null) add(annivEntry.preciousMetal)
                addAll(occasion.recommendedMetals)
            }.distinct()

            val filteredMetals = if (metalQ.isNotEmpty()) {
                val m = metals.filter { it.lowercase().contains(metalQ) }
                if (m.isEmpty()) continue
                score += 15
                reasons += "Pairs with $metalQuery"
                m
            } else {
                metals
            }

            if (score == 0 && birthMonth == null && anniversaryYear == null && colorQ.isEmpty() && metalQ.isEmpty()) {
                continue
            }
            if (score == 0) {
                score = 10
                reasons += "Compatible durability & metal pairing"
            }

            if (occasion.id in setOf("occ_engagement", "occ_everyday") && isHigh) {
                score += 15
            }

            val careAlert = when {
                gem.durability.contains("Delicate", ignoreCase = true) ->
                    "Delicate (Mohs ${gem.mohs}) — best for pendants/earrings; never ultrasonic or steam."
                gem.durability.contains("Occasional", ignoreCase = true) ->
                    "Protective setting advised (Mohs ${gem.mohs}) — bezel/halo shields edges; warm soapy water only."
                gem.durability.contains("Cleavage", ignoreCase = true) ->
                    "Cleavage caution (Mohs ${gem.mohs}) — avoid sharp impacts, ultrasonic, and steam."
                else ->
                    "Durable choice (Mohs ${gem.mohs}). $care"
            }

            candidates += GiftRecommendation(
                gemstoneName = gem.name,
                gemEncyclopediaId = gem.gemEncyclopediaId,
                mohs = gem.mohs,
                durability = gem.durability,
                color = gem.color,
                matchReason = reasons.joinToString(" · "),
                recommendedMetals = filteredMetals.take(3),
                suggestedStyles = occasion.suggestedStyles.take(3),
                careAlert = careAlert,
                score = score,
            )
        }

        return candidates.sortedWith(
            compareByDescending<GiftRecommendation> { it.score }
                .thenBy { it.gemstoneName },
        )
    }

    fun searchAll(
        dataset: BirthstonesTraditionsDataset,
        rawQuery: String,
    ): List<TraditionSearchHit> {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val yearQuery = q.removeSuffix("st").removeSuffix("nd").removeSuffix("rd").removeSuffix("th").toIntOrNull()

        val hits = mutableListOf<TraditionSearchHit>()

        dataset.monthBirthstones.forEach { m ->
            val hay = buildString {
                append(m.month).append(' ')
                append(m.season).append(' ')
                append(m.colorTheme).append(' ')
                m.modern.forEach { append(it.name).append(' ').append(it.color).append(' ') }
                m.traditional.forEach { append(it).append(' ') }
                m.regionalVariations.forEach { (k, v) -> append(k).append(' ').append(v).append(' ') }
                m.zodiacOverlap.forEach { append(it).append(' ') }
                append(m.symbolism).append(' ').append(m.historicalNotes)
            }.lowercase()
            if (hay.contains(q) || yearQuery == m.monthNumber) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Birthstone,
                    title = "${m.month} Birthstones",
                    subtitle = m.modern.joinToString(", ") { it.name } + " · Traditional: " + m.traditional.joinToString(", "),
                    favoriteKey = m.favoriteKey,
                    primaryGemId = m.modern.firstOrNull()?.gemEncyclopediaId,
                    monthNumber = m.monthNumber,
                )
            }
        }

        dataset.weddingAnniversaries.forEach { a ->
            val hay = "${a.year} ${a.label} ${a.gemstone} ${a.preciousMetal} ${a.traditionalGift} ${a.modernGift} ${a.colorTheme} ${a.notes}".lowercase()
            if (hay.contains(q) || (yearQuery != null && a.year == yearQuery)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Anniversary,
                    title = a.label,
                    subtitle = "${a.gemstone} · Metal: ${a.preciousMetal} · Traditional: ${a.traditionalGift}",
                    favoriteKey = a.favoriteKey,
                    primaryGemId = a.gemEncyclopediaId,
                    anniversaryYear = a.year,
                )
            }
        }

        dataset.zodiacGems.forEach { z ->
            val hay = "${z.sign} ${z.dates} ${z.element} ${z.traditionalGems.joinToString(" ")} ${z.modernGems.joinToString(" ")} ${z.historicalNote}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Zodiac,
                    title = "${z.sign} (${z.dates})",
                    subtitle = "Traditional: ${z.traditionalGems.joinToString(", ")} · Modern: ${z.modernGems.joinToString(", ")}",
                    favoriteKey = z.favoriteKey,
                    primaryGemId = z.primaryGemId,
                )
            }
        }

        dataset.seasonalGems.forEach { s ->
            val hay = "${s.season} ${s.months} ${s.traditionalGems.joinToString(" ")} ${s.historicalSummary}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Season,
                    title = "${s.season} (${s.months})",
                    subtitle = s.traditionalGems.joinToString(", "),
                    favoriteKey = s.favoriteKey,
                    primaryGemId = s.primaryGemId,
                )
            }
        }

        dataset.planetaryTraditions.forEach { p ->
            val hay = "${p.body} ${p.tradition} ${p.gemstone} ${p.historicalContext}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Planetary,
                    title = "${p.body} — ${p.gemstone}",
                    subtitle = p.tradition,
                    favoriteKey = p.favoriteKey,
                    primaryGemId = p.gemEncyclopediaId,
                )
            }
        }

        dataset.daysOfWeek.forEach { d ->
            val hay = "${d.day} ${d.planetaryRoot} ${d.gemstones.joinToString(" ")} ${d.historicalNote}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.DayOfWeek,
                    title = "${d.day} (${d.planetaryRoot})",
                    subtitle = d.gemstones.joinToString(", "),
                    favoriteKey = d.favoriteKey,
                    primaryGemId = d.primaryGemId,
                )
            }
        }

        dataset.historicalSymbolism.forEach { s ->
            val hay = "${s.gemstone} ${s.etymology} ${s.historicalThemes} ${s.culturalOrigins} ${s.scientificDistinction}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Symbolism,
                    title = "${s.gemstone} Symbolism",
                    subtitle = s.historicalThemes,
                    favoriteKey = s.favoriteKey,
                    primaryGemId = s.gemEncyclopediaId,
                )
            }
        }

        dataset.culturalTraditions.forEach { c ->
            val hay = "${c.title} ${c.regionPeriod} ${c.summary}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.Culture,
                    title = c.title,
                    subtitle = c.regionPeriod,
                    favoriteKey = c.favoriteKey,
                    primaryGemId = c.linkedGems.firstOrNull(),
                )
            }
        }

        dataset.giftOccasions.forEach { o ->
            val hay = "${o.occasion} ${o.summary} ${o.recommendedGems.joinToString(" ")} ${o.recommendedMetals.joinToString(" ")} ${o.suggestedStyles.joinToString(" ")}".lowercase()
            if (hay.contains(q)) {
                hits += TraditionSearchHit(
                    category = TraditionSearchCategory.GiftOccasion,
                    title = "Gift Guide: ${o.occasion}",
                    subtitle = o.recommendedGems.take(5).joinToString(", "),
                    favoriteKey = null,
                    primaryGemId = null,
                    occasionId = o.id,
                )
            }
        }

        return hits
    }
}
