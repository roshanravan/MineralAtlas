package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.DictionaryCategory.*

private const val GIA = "https://www.gia.edu/gem-encyclopedia"

private fun variety(title: String, definition: String, profile: String, page: Int? = null,
    related: String = profile, pronunciation: String? = null) = DictionaryEntry(title, definition, Variety,
    related = listOf(related), profiles = listOf(profile), source = GIA, pages = listOfNotNull(page),
    pronunciation = pronunciation)

private val additions = listOf(
    variety("Ruby", "Red gem corundum. Chromium contributes to its color.", "Corundum", 166),
    variety("Sapphire", "The gem name for corundum outside the red range called ruby. Blue is one of several sapphire colors.", "Corundum", 169),
    variety("Emerald", "Green gem beryl whose color is associated with chromium, vanadium, or both.", "Beryl", 65),
    variety("Aquamarine", "Blue to greenish-blue gem beryl.", "Beryl", 17, pronunciation = "ak-wuh-muh-REEN"),
    variety("Morganite", "Pink to orangy-pink gem beryl.", "Beryl", 123),
    variety("Amethyst", "Purple quartz used as a gemstone.", "Quartz", 14),
    variety("Citrine", "Yellow to orange or brownish-orange gem quartz. Heating can produce this color in some quartz.", "Quartz", 46),
    variety("Tanzanite", "The blue to violet gem variety of zoisite.", "Zoisite"),
    variety("Iolite", "Gem cordierite, typically showing violet or blue in some directions and other colors along different directions.", "Cordierite", 97),
    variety("Alexandrite", "Chrysoberyl that changes apparent color under different illumination.", "Chrysoberyl", 11),
    variety("Demantoid", "Green gem andradite, a member of the garnet group.", "Andradite", 57),
    DictionaryEntry("Quartz", "Crystalline silicon dioxide. Amethyst and citrine are color varieties.", Mineralogy,
        related = listOf("Amethyst", "Citrine"), profiles = listOf("Quartz"), source = GIA),
    DictionaryEntry("Zoisite", "A calcium aluminium silicate mineral. Tanzanite is its blue to violet gem variety.", Mineralogy,
        related = listOf("Tanzanite"), profiles = listOf("Zoisite"), source = GIA),
    DictionaryEntry("Cordierite", "A magnesium aluminium silicate mineral. Its gem variety is called iolite.", Mineralogy,
        related = listOf("Iolite"), profiles = listOf("Cordierite"), source = GIA),
    DictionaryEntry("Chrysoberyl", "A beryllium aluminium oxide mineral. Alexandrite is its color-change variety.", Mineralogy,
        related = listOf("Alexandrite"), profiles = listOf("Chrysoberyl"), source = GIA),
    DictionaryEntry("Andradite", "A calcium iron garnet species. Demantoid is a green gem variety.", Mineralogy,
        related = listOf("Demantoid"), profiles = listOf("Andradite"), source = GIA),
    DictionaryEntry("Pearl", "A gem material produced within a mollusk. Pearls may form naturally or as a result of human intervention.", Organic,
        related = listOf("Cultured pearl", "Nacre"), source = GIA, pages = listOf(142)),
    DictionaryEntry("Cultured pearl", "A pearl formed by a living mollusk after a deliberate human intervention initiates growth.", Organic,
        related = listOf("Pearl"), source = "https://www.gia.edu/pearl-description", pages = listOf(54)),
    DictionaryEntry("Nacre", "A layered shell material that also forms the outer surface of many pearls.", Organic,
        aliases = listOf("Mother of pearl", "Mother-of-pearl"), related = listOf("Pearl"),
        source = "https://www.gia.edu/pearl-description", pages = listOf(127)),
    DictionaryEntry("Amber", "Fossil plant resin used as an organic gem material.", Organic,
        source = "https://www.gia.edu/amber", pages = listOf(13)),
    DictionaryEntry("Carat", "A unit of gemstone mass equal to 0.200 grams.", Jewelry,
        source = "https://www.gia.edu/gia-about/4cs-carat", pages = listOf(39), abbreviations = listOf("ct")),
    DictionaryEntry("Cabochon", "A gem shaped with a smoothly curved face and without facets on that face.", Cutting,
        related = listOf("Chatoyancy", "Asterism"), pages = listOf(36)),
    DictionaryEntry("Crown", "The portion of a faceted stone above its girdle.", Cutting, related = listOf("Girdle", "Table"), pages = listOf(52)),
    DictionaryEntry("Girdle", "The boundary around a fashioned gemstone separating the crown from the pavilion.", Cutting,
        related = listOf("Crown", "Pavilion"), pages = listOf(81)),
    DictionaryEntry("Pavilion", "The portion of a faceted stone below its girdle.", Cutting, related = listOf("Girdle"), pages = listOf(141)),
    DictionaryEntry("Table", "The large, flat facet at the top of many faceted gemstones.", Cutting, related = listOf("Crown"), pages = listOf(189)),
    DictionaryEntry("Doublet", "A composite gem made by joining two pieces. The components can be the same or different materials.", Synthetic,
        aliases = listOf("Assembled doublet"), related = listOf("Triplet", "Simulant"), pages = listOf(61, 213),
        note = "The historical addendum discusses a construction example. The term covers other two-part constructions as well."),
    DictionaryEntry("Triplet", "A composite gem made by joining three pieces.", Synthetic,
        related = listOf("Doublet"), pages = listOf(196)),
    DictionaryEntry("Chatoyancy", "A narrow band of reflected light produced by parallel internal features. A suitably oriented cabochon can show a moving eye-like band.", Optics,
        aliases = listOf("Cat’s-eye effect", "Cat's eye effect"), related = listOf("Cabochon", "Asterism"), pages = listOf(42)),
    DictionaryEntry("Asterism", "A star-shaped pattern of reflected light produced by sets of oriented internal features.", Optics,
        aliases = listOf("Star effect"), related = listOf("Cabochon", "Chatoyancy"), pages = listOf(18)),
    DictionaryEntry("Sphene", "A historical name used for the mineral titanite, including its gem material.", Historical,
        profiles = listOf("Titanite"), status = DictionaryStatus.Historical, pages = listOf(182)),
    DictionaryEntry("Almandite", "An older name used for almandine garnet.", Historical,
        profiles = listOf("Almandine"), status = DictionaryStatus.Historical, pages = listOf(12)),
    DictionaryEntry("Spessartite", "An older name used for spessartine garnet.", Historical,
        profiles = listOf("Spessartine"), status = DictionaryStatus.Historical, pages = listOf(181)),
    DictionaryEntry("Balas ruby", "A historical label for red or pink spinel. The word ruby in this name does not identify corundum.", Misnomer,
        aliases = listOf("Balias ruby"), related = listOf("Ruby"), profiles = listOf("Spinel"),
        status = DictionaryStatus.Misleading, pages = listOf(22)),
    DictionaryEntry("Quartz topaz", "A misleading trade name historically applied to citrine, a variety of quartz.", Misnomer,
        related = listOf("Citrine"), profiles = listOf("Quartz"), status = DictionaryStatus.Misleading, pages = listOf(158)),
    DictionaryEntry("Spanish topaz", "A historical trade name applied to some orange or reddish citrine.", Misnomer,
        related = listOf("Citrine"), profiles = listOf("Quartz"), status = DictionaryStatus.Misleading, pages = listOf(180)),
    DictionaryEntry("Robert M. Shipley", "Gemological educator and author associated with the Dictionary of Gems and Gemology used as a historical reference here.", Authorities,
        aliases = listOf("Shipley"), status = DictionaryStatus.Historical),
    DictionaryEntry("SG", "Abbreviation for specific gravity, a dimensionless density ratio.", Abbreviation,
        related = listOf("Specific gravity"))
)

private fun existingEntry(term: ReferenceTerm): DictionaryEntry {
    val title = term.title
    val category = when {
        term in opticalTerms -> Optics
        title == "Crystal habit" -> Crystallography
        title == "Treatment" -> Treatment
        title in listOf("Synthetic gem", "Simulant") -> Synthetic
        title in listOf("Density", "Specific gravity") -> Science
        title == "Inclusion" -> Gemology
        else -> Mineralogy
    }
    val related = when (title) {
        "Beryl" -> listOf("Aquamarine", "Emerald", "Morganite")
        "Corundum" -> listOf("Ruby", "Sapphire")
        "Specific gravity" -> listOf("SG", "Density")
        "Synthetic gem" -> listOf("Simulant")
        else -> listOfNotNull(term.related)
    }
    return DictionaryEntry(title, term.definition, category, related = related,
        profiles = listOf(title).filter { it == "Beryl" || it == "Corundum" },
        aliases = when (title) {
            "Hardness" -> listOf("Mohs hardness")
            "Treatment" -> listOf("Enhancement")
            "Synthetic gem" -> listOf("Synthetic gemstone", "Laboratory-grown gem", "Lab-grown gem", "Laboratory-grown gemstone")
            else -> emptyList()
        },
        abbreviations = when (title) {
            "Refractive index" -> listOf("RI")
            "Anomalous double refraction" -> listOf("ADR")
            else -> emptyList()
        }, pages = if (title == "Birefringence") listOf(27) else emptyList())
}

internal fun reviewedDictionaryEntries() = (glossaryTerms.map(::existingEntry) + additions).map(::enrichDictionaryV03) + dictionaryV03Additions
