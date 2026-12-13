package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM unit tests for MineralAtlas v1.0.0-rc4 (Build 45)
 * Birthstones, Anniversaries & Gemstone Traditions Engine + Universal Search integration.
 */
class BirthstonesTraditionsEngineTest {

    private fun sampleDataset(): BirthstonesTraditionsDataset = BirthstonesTraditionsDataset(
        schema = "mineralatlas.birthstones_traditions.v1",
        disclaimer = "Modern birthstone and anniversary tables reflect jewelry trade conventions (JA, AGTA, GIA, NAJ, JJA). Historical, regional, zodiac, planetary, seasonal, day-of-week, and folklore traditions are documented strictly as cultural and historical references—never as scientifically established mineralogical, physical, or medical properties.",
        sources = listOf(
            TraditionSourceRef("gia_birthstones", "GIA Birthstone Guide", "GIA", "2018–2024", "Industry Convention"),
            TraditionSourceRef("manutchehr_danai_2009", "Dictionary of Gems and Gemology (3rd Ed.)", "Mohsen Manutchehr-Danai", "2009", "Gemological Reference"),
        ),
        monthBirthstones = listOf(
            MonthBirthstoneEntry(
                monthNumber = 4,
                month = "April",
                season = "Spring",
                colorTheme = "Brilliant Colorless & Fancy Hues",
                hexAccent = "#7FA6C4",
                modern = listOf(
                    BirthstoneGemRef("Diamond", "gem_diamond", "Diamond", "10.0", "Very High", "Colorless & Fancy"),
                ),
                traditional = listOf("Diamond", "Sapphire (Medieval)"),
                historicalNotes = "Formalized as April's modern US birthstone in 1912.",
                regionalVariations = mapOf(
                    "US (JA / AGTA / GIA)" to "Diamond",
                    "Japan (JJA 2021)" to "Diamond, Morganite",
                ),
                symbolism = "Strength and commitment.",
                careGuidance = "Mohs 10; protect sharp corners from cleavage impact.",
                zodiacOverlap = listOf("Aries", "Taurus"),
            ),
            MonthBirthstoneEntry(
                monthNumber = 8,
                month = "August",
                season = "Summer",
                colorTheme = "Olive Green & Vivid Red-Pink",
                hexAccent = "#6E9A31",
                modern = listOf(
                    BirthstoneGemRef("Peridot", "gem_peridot", "Olivine", "6.5–7.0", "Moderate", "Olive Green"),
                    BirthstoneGemRef("Spinel", "gem_spinel", "Spinel", "8.0", "High", "Red, Pink, Cobalt Blue"),
                ),
                traditional = listOf("Sardonyx", "Carnelian", "Peridot"),
                historicalNotes = "Spinel was officially added by JA/AGTA in August 2016.",
                regionalVariations = mapOf("US (JA / AGTA / GIA)" to "Peridot, Spinel (added 2016), Sardonyx"),
                symbolism = "Solar radiance and eloquence.",
                careGuidance = "Spinel excels in daily rings; keep Peridot out of ultrasonic/acids.",
                zodiacOverlap = listOf("Leo", "Virgo"),
            ),
            MonthBirthstoneEntry(
                monthNumber = 10,
                month = "October",
                season = "Autumn",
                colorTheme = "Play-of-Color & Rainbow",
                hexAccent = "#C96A4B",
                modern = listOf(
                    BirthstoneGemRef("Opal", "gem_opal", "Opal", "5.5–6.5", "Delicate / Special Care", "Play-of-Color"),
                    BirthstoneGemRef("Tourmaline", "gem_rubellite", "Tourmaline", "7.0–7.5", "Good", "Pink, Rubellite, Blue, Green"),
                ),
                traditional = listOf("Opal", "Beryl", "Tourmaline"),
                historicalNotes = "Tourmaline paired with Opal in 1952.",
                regionalVariations = mapOf(
                    "US (JA / AGTA / GIA)" to "Opal, Tourmaline",
                    "UK (NAJ)" to "Opal, Tourmaline",
                ),
                symbolism = "Hope and creativity.",
                careGuidance = "NEVER put opal in ultrasonic or steam.",
                zodiacOverlap = listOf("Libra", "Scorpio"),
            ),
        ),
        weddingAnniversaries = listOf(
            WeddingAnniversaryEntry(10, "10th Anniversary", "Diamond", "gem_diamond", "Platinum or White Gold", "calc:rg_eternity", "Tin / Aluminum", "Diamond Jewelry", "Brilliant White", "Classic diamond eternity milestone."),
            WeddingAnniversaryEntry(20, "20th Anniversary", "Emerald", "gem_emerald", "Platinum", "calc:rg_band_weight", "China", "Platinum", "Emerald Green & Platinum", "Bezel/halo protects emerald edges."),
            WeddingAnniversaryEntry(25, "25th Anniversary (Silver Jubilee)", "Silver Jubilee / Tsavorite", "gem_tsavorite", "Sterling Silver (925) / Platinum", "calc:pm_value", "Silver", "Silver", "Luminous Silver", "Universal Silver Anniversary."),
            WeddingAnniversaryEntry(50, "50th Anniversary (Golden Jubilee)", "Imperial Topaz / Fancy Yellow Diamond", "gem_imperial_topaz", "Gold (18K / 22K / 24K)", "calc:pm_value", "Gold", "Gold", "Rich Gold", "Universal Golden Anniversary."),
        ),
        zodiacGems = listOf(
            ZodiacGemEntry("Capricorn", "December 22 – January 19", "Earth", listOf("Ruby", "Garnet"), listOf("Garnet", "Tanzanite"), "gem_rhodolite_pyrope_almandine", "Cultural tradition only."),
            ZodiacGemEntry("Aquarius", "January 20 – February 18", "Air", listOf("Garnet", "Amethyst"), listOf("Amethyst", "Garnet"), "gem_amethyst", "Cultural tradition only."),
            ZodiacGemEntry("Libra", "September 23 – October 22", "Air", listOf("Peridot", "Opal"), listOf("Opal", "Tourmaline"), "gem_opal", "Cultural tradition only."),
            ZodiacGemEntry("Scorpio", "October 23 – November 21", "Water", listOf("Beryl", "Topaz"), listOf("Topaz", "Citrine"), "gem_imperial_topaz", "Cultural tradition only."),
        ),
        seasonalGems = listOf(
            SeasonalGemEntry("Spring", "March – May", listOf("Emerald", "Aquamarine", "Diamond"), "gem_emerald", "Cultural tradition only."),
            SeasonalGemEntry("Summer", "June – August", listOf("Ruby", "Peridot", "Spinel"), "gem_ruby", "Cultural tradition only."),
            SeasonalGemEntry("Autumn", "September – November", listOf("Sapphire", "Opal", "Tourmaline"), "gem_imperial_topaz", "Cultural tradition only."),
            SeasonalGemEntry("Winter", "December – February", listOf("Garnet", "Amethyst", "Tanzanite"), "gem_tanzanite", "Cultural tradition only."),
        ),
        planetaryTraditions = listOf(
            PlanetaryTraditionEntry("Sun (Surya)", "Navaratna (Vedic) & Classical Western", "Ruby", "gem_ruby", "Central stone of the nine-stone Indian Navaratna. Cultural tradition only."),
            PlanetaryTraditionEntry("Rahu (Ascending Lunar Node)", "Navaratna (Vedic)", "Hessonite Garnet (Gomed)", "gem_hessonite", "Represents Rahu in Navaratna jewelry. Cultural tradition only."),
        ),
        daysOfWeek = listOf(
            DayOfWeekGemEntry("Sunday", "Sun", listOf("Ruby", "Topaz", "Sunstone"), "gem_ruby", "Cultural folklore only."),
            DayOfWeekGemEntry("Monday", "Moon", listOf("Pearl", "Moonstone"), "gem_pearl_ref", "Cultural folklore only."),
        ),
        historicalSymbolism = listOf(
            HistoricalSymbolismEntry("sym_opal", "Opal", "gem_opal", "Sanskrit 'upala'", "Hope and imagination", "Rome, Hungary, Australia", "Play-of-color is Bragg diffraction through silica spheres—not magic."),
        ),
        culturalTraditions = listOf(
            CulturalTraditionEntry("trad_navaratna", "Vedic Navaratna ('Nine Gems') Tradition", "South & Southeast Asia", "Nine specific gems mounted around a central ruby.", listOf("gem_ruby", "gem_pearl_ref")),
        ),
        giftOccasions = listOf(
            GiftOccasionEntry("occ_engagement", "Engagement / Proposal", "Prioritize daily durability.", listOf("Diamond", "Sapphire", "Ruby", "Spinel"), listOf("Platinum (Pt950)", "18K Gold"), listOf("Solitaire Ring", "Three-Stone Trilogy")),
            GiftOccasionEntry("occ_birthday", "Birthday", "Personalize by birth month.", listOf("Diamond", "Spinel", "Opal", "Tourmaline"), listOf("14K Gold", "18K Gold", "Sterling Silver"), listOf("Solitaire Pendant", "Stackable Ring")),
        ),
    )

    @Test
    fun zodiacDateResolutionCoversYearBoundaryAndExactCusps() {
        assertEquals("Capricorn", BirthstonesTraditionsEngine.resolveZodiacSignName(12, 22))
        assertEquals("Capricorn", BirthstonesTraditionsEngine.resolveZodiacSignName(1, 19))
        assertEquals("Aquarius", BirthstonesTraditionsEngine.resolveZodiacSignName(1, 20))
        assertEquals("Pisces", BirthstonesTraditionsEngine.resolveZodiacSignName(2, 19))
        assertEquals("Aries", BirthstonesTraditionsEngine.resolveZodiacSignName(3, 21))
        assertEquals("Taurus", BirthstonesTraditionsEngine.resolveZodiacSignName(4, 20))
        assertEquals("Gemini", BirthstonesTraditionsEngine.resolveZodiacSignName(5, 21))
        assertEquals("Cancer", BirthstonesTraditionsEngine.resolveZodiacSignName(6, 22))
        assertEquals("Leo", BirthstonesTraditionsEngine.resolveZodiacSignName(7, 23))
        assertEquals("Virgo", BirthstonesTraditionsEngine.resolveZodiacSignName(8, 23))
        assertEquals("Libra", BirthstonesTraditionsEngine.resolveZodiacSignName(10, 15))
        assertEquals("Scorpio", BirthstonesTraditionsEngine.resolveZodiacSignName(10, 23))
        assertEquals("Sagittarius", BirthstonesTraditionsEngine.resolveZodiacSignName(11, 22))

        val ds = sampleDataset()
        assertEquals("Libra", BirthstonesTraditionsEngine.findZodiacByDate(ds, 10, 15)?.sign)
        assertEquals("Autumn", BirthstonesTraditionsEngine.findSeasonByMonth(ds, 10)?.season)
        assertEquals("Winter", BirthstonesTraditionsEngine.findSeasonByMonth(ds, 1)?.season)
    }

    @Test
    fun anniversaryLookupHandlesExactAndIntermediateYearsCleanly() {
        val ds = sampleDataset()

        val exact20 = BirthstonesTraditionsEngine.findAnniversaryByYear(ds, 20)
        assertNotNull(exact20.exact)
        assertEquals("Emerald", exact20.exact?.gemstone)
        assertEquals("Platinum", exact20.exact?.preciousMetal)
        assertEquals(25, exact20.nearestNext?.year)

        val intermediate22 = BirthstonesTraditionsEngine.findAnniversaryByYear(ds, 22)
        assertNull(intermediate22.exact)
        assertEquals(20, intermediate22.nearestPrevious?.year)
        assertEquals(25, intermediate22.nearestNext?.year)
        assertTrue(intermediate22.summaryNote.contains("20th"))
        assertTrue(intermediate22.summaryNote.contains("25th"))
    }

    @Test
    fun giftFinderRespectsDurabilityBirthMonthAndColorFilters() {
        val ds = sampleDataset()

        // High everyday durability for October birthday must keep Tourmaline (Good) and exclude Opal (Delicate)
        val octEveryday = BirthstonesTraditionsEngine.recommendGifts(
            dataset = ds,
            occasionId = "occ_birthday",
            birthMonth = 10,
            durabilityFilter = GiftDurabilityFilter.HighEveryday,
        )
        assertTrue(octEveryday.any { it.gemEncyclopediaId == "gem_rubellite" })
        assertFalse("Delicate Opal must be excluded under High Everyday durability", octEveryday.any { it.gemEncyclopediaId == "gem_opal" })

        // Protective/Occasional filter returns delicate/moderate stones like Opal
        val protective = BirthstonesTraditionsEngine.recommendGifts(
            dataset = ds,
            occasionId = "occ_birthday",
            birthMonth = 10,
            durabilityFilter = GiftDurabilityFilter.ProtectiveOccasional,
        )
        assertEquals("gem_opal", protective.first().gemEncyclopediaId)
        assertTrue(protective.first().careAlert.contains("never ultrasonic", ignoreCase = true))

        // Engagement + blue/cobalt color ranks Spinel cleanly
        val blueEngagement = BirthstonesTraditionsEngine.recommendGifts(
            dataset = ds,
            occasionId = "occ_engagement",
            durabilityFilter = GiftDurabilityFilter.HighEveryday,
            colorQuery = "Blue",
            metalQuery = "Platinum",
        )
        assertEquals("gem_spinel", blueEngagement.first().gemEncyclopediaId)
    }

    @Test
    fun globalSearchCoversMonthsYearsGemsMetalsZodiacAndNavaratna() {
        val ds = sampleDataset()

        val octHits = BirthstonesTraditionsEngine.searchAll(ds, "October")
        assertTrue(octHits.any { it.category == TraditionSearchCategory.Birthstone && it.monthNumber == 10 })

        val yrHits = BirthstonesTraditionsEngine.searchAll(ds, "25th")
        assertTrue(yrHits.any { it.category == TraditionSearchCategory.Anniversary && it.anniversaryYear == 25 })

        val navHits = BirthstonesTraditionsEngine.searchAll(ds, "Navaratna")
        assertTrue(navHits.any { it.category == TraditionSearchCategory.Planetary })
        assertTrue(navHits.any { it.category == TraditionSearchCategory.Culture })

        val platHits = BirthstonesTraditionsEngine.searchAll(ds, "Platinum")
        assertTrue(platHits.any { it.category == TraditionSearchCategory.Anniversary })
    }

    @Test
    fun universalSearchRoutesBirthstoneAnniversaryGiftAndNavaratnaIntents() {
        val bHits = UniversalSearchEngine.searchFeatures("October birthstone", isPrivateEdition = false)
        assertTrue(bHits.isNotEmpty())
        assertEquals("tool.birthstone_finder", bHits.first().feature.id)

        val aHits = UniversalSearchEngine.searchFeatures("25th wedding anniversary", isPrivateEdition = false)
        assertTrue(aHits.isNotEmpty())
        assertEquals("tool.anniversary_finder", aHits.first().feature.id)

        val gHits = UniversalSearchEngine.searchFeatures("jewelry gift finder", isPrivateEdition = false)
        assertTrue(gHits.isNotEmpty())
        assertEquals("tool.jewelry_gift_finder", gHits.first().feature.id)

        val nHits = UniversalSearchEngine.searchFeatures("Navaratna planetary gems", isPrivateEdition = false)
        assertTrue(nHits.isNotEmpty())
        assertEquals("ref.birthstones_traditions", nHits.first().feature.id)
    }
}
