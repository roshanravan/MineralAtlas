package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class JewelryHistoryEngineTest {

    private fun sampleDataset(): JewelryHistoryDataset {
        val periods = listOf(
            JewelryPeriod(
                id = "georgian", name = "Georgian", sectionGroup = "Baroque to Georgian",
                taxonomyType = "political_era", regionGroup = "Europe & North America",
                dateDisplay = "1714 – 1837", startYear = 1714, endYear = 1837,
                summary = "Hand-forged closed-back silver-topped gold, Old Mine and Rose cuts, mourning hairwork.",
                highlights = listOf("Closed-back foiled settings"),
                metalsAndAlloys = listOf("18K Yellow gold", "Silver-topped gold"),
                gemstones = listOf("Diamond", "Garnet"),
                diamondCuts = listOf("Old Mine Cut", "Rose Cut"),
                settings = listOf("Closed-back collets"),
                manufacturingTechniques = listOf("Hand-forged"),
                enamelingTechniques = listOf("Black & white mourning enamel"),
                motifs = listOf("Lover's eye", "Acrostic"),
                jewelryForms = listOf("Rivière necklace", "Mourning ring"),
                hallmarkingNotes = "Largely exempt in UK until 1854.",
                authenticationConsiderations = "Handmade irregularity and open culets.",
                reproductionsAndAlterations = "Watch for modern cast copies.",
                overlappingPeriods = listOf("Rococo", "Neoclassical"),
                revivalStyles = emptyList(),
                isMourningRelevant = true,
                sourceIds = listOf("roshanravan_jht"),
            ),
            JewelryPeriod(
                id = "art_deco", name = "Art Deco", sectionGroup = "Modern Eras",
                taxonomyType = "artistic_movement", regionGroup = "Europe & North America",
                dateDisplay = "1920 – 1939", startYear = 1920, endYear = 1939,
                summary = "Geometric platinum, step-cut diamonds, onyx, and calibré colored gems.",
                highlights = listOf("Geometric symmetry"),
                metalsAndAlloys = listOf("Platinum", "18K White gold"),
                gemstones = listOf("Diamond", "Onyx", "Emerald"),
                diamondCuts = listOf("Transitional Cut", "Emerald Cut", "Baguette"),
                settings = listOf("Calibré channel", "Mystery Set"),
                manufacturingTechniques = listOf("Precision platinum fabrication"),
                enamelingTechniques = listOf("Black lacquer"),
                motifs = listOf("Stepped skyscrapers", "Chevrons"),
                jewelryForms = listOf("Sautoir", "Double dress clip"),
                hallmarkingNotes = "French dog's head (platinum).",
                authenticationConsiderations = "Verify calibré curvature.",
                reproductionsAndAlterations = "Widely reproduced in cast white gold.",
                overlappingPeriods = listOf("Egyptian Revival"),
                revivalStyles = listOf("Egyptian Revival"),
                isMourningRelevant = false,
                sourceIds = listOf("roshanravan_jht"),
            ),
            JewelryPeriod(
                id = "persia_iran", name = "Persia / Iran", sectionGroup = "Parallel Global Traditions",
                taxonomyType = "global_tradition", regionGroup = "Persia / Iran",
                dateDisplay = "Achaemenid – Qajar", startYear = -550, endYear = 1925,
                summary = "Polychrome inlay, Nishapur turquoise, Persian Gulf pearls and Qajar enamel.",
                highlights = listOf("Qajar painted enamel"),
                metalsAndAlloys = listOf("High-karat gold"),
                gemstones = listOf("Nishapur turquoise", "Basra pearl"),
                diamondCuts = listOf("Table Cut", "Rose Cut"),
                settings = listOf("Cloisonné inlay"),
                manufacturingTechniques = listOf("Qajar painted enamel"),
                enamelingTechniques = listOf("Mina painted enamel"),
                motifs = listOf("Boteh / paisley", "Sun & lion"),
                jewelryForms = listOf("Jiqeh", "Bazuband"),
                hallmarkingNotes = "Historic royal workshops rarely hallmarked.",
                authenticationConsiderations = "Check Nishapur matrix & Qajar enamel.",
                reproductionsAndAlterations = "Modern tourist enamel.",
                overlappingPeriods = listOf("South Asia", "Ottoman Empire"),
                revivalStyles = emptyList(),
                isMourningRelevant = false,
                sourceIds = listOf("roshanravan_jht"),
            ),
        )
        return JewelryHistoryDataset(
            author = "Farshid Roshanravan",
            sources = listOf(HistorySourceRef("roshanravan_jht", "Master Timeline", "Farshid Roshanravan", "2025", "owner_original", "Owner")),
            periods = periods,
            cutEvolution = listOf(
                DiamondCutEvolutionStage("c1", 1, "Old Mine Cut", "1720–1890", listOf("Georgian"), "High crown, open culet", "38–52%", "Large", "Frosted", "Old Mine", "9 drawings", listOf("roshanravan_jht")),
            ),
            houses = listOf(
                JewelryHouseProfile("h1", "Castellani", "Italy", "1814–1930", listOf("Archaeological Revival"), "Granulation", "CC", "roshanravan_jht"),
            ),
        )
    }

    @Test
    fun filtersByDecadeTaxonomyMourningAndGlobalTraditions() {
        val ds = sampleDataset()

        // Decade filter "1920s" matches Art Deco & overlapping Persia/Iran (endYear=1925)
        val deco = JewelryHistoryEngine.filterPeriods(ds, HistoryFilterState(query = "1920s"))
        assertTrue(deco.any { it.id == "art_deco" })

        // Global Traditions filter isolates non-Western traditions
        val global = JewelryHistoryEngine.filterPeriods(ds, HistoryFilterState(taxonomy = HistoryTaxonomy.GlobalTradition))
        assertEquals(listOf("persia_iran"), global.map(JewelryPeriod::id))

        // Mourning & Sentimental track isolates Georgian
        val mourning = JewelryHistoryEngine.filterPeriods(ds, HistoryFilterState(mourningOnly = true))
        assertEquals(listOf("georgian"), mourning.map(JewelryPeriod::id))

        // Material chip "Platinum" isolates Art Deco
        val plat = JewelryHistoryEngine.filterPeriods(ds, HistoryFilterState(materialOrCutChip = "Platinum"))
        assertEquals(listOf("art_deco"), plat.map(JewelryPeriod::id))
    }

    @Test
    fun sideBySideComparisonReturnsAllStructuredDimensions() {
        val ds = sampleDataset()
        val rows = JewelryHistoryEngine.comparePeriods(ds.periods[0], ds.periods[1])
        assertTrue(rows.size >= 10)
        assertTrue(rows.any { it.dimension == "Diamond Cuts" && it.leftValue.contains("Old Mine") && it.rightValue.contains("Baguette") })
    }
}
