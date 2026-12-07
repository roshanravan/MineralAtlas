package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class PeriodAndKnowledgeMapTest {

    private fun sampleHistory(): JewelryHistoryDataset = JewelryHistoryDataset(
        author = "Farshid Roshanravan",
        sources = listOf(HistorySourceRef("roshanravan_jht", "Master Timeline", "Farshid Roshanravan", "2025", "owner_original", "Owner")),
        periods = listOf(
            JewelryPeriod(
                id = "georgian", name = "Georgian", sectionGroup = "Baroque to Georgian",
                taxonomyType = "political_era", regionGroup = "Europe",
                dateDisplay = "1714 – 1837", startYear = 1714, endYear = 1837,
                summary = "Hand-forged closed-back silver-topped gold, Old Mine and Rose cuts.",
                highlights = emptyList(),
                metalsAndAlloys = listOf("18K Yellow gold", "Silver-topped gold"),
                gemstones = listOf("Diamond"),
                diamondCuts = listOf("Old Mine Cut", "Rose Cut"),
                settings = listOf("Closed-back foiled settings"),
                manufacturingTechniques = listOf("100% hand-forged"),
                enamelingTechniques = listOf("Black mourning enamel"),
                motifs = listOf("Mourning urn"),
                jewelryForms = listOf("Mourning ring"),
                hallmarkingNotes = "UK largely exempt until 1854",
                authenticationConsiderations = "Check handmade C-clasp & closed back",
                reproductionsAndAlterations = "Watch for cast copies",
                overlappingPeriods = listOf("Rococo", "Neoclassical"),
                revivalStyles = emptyList(),
                isMourningRelevant = true,
                sourceIds = listOf("roshanravan_jht"),
            ),
            JewelryPeriod(
                id = "art_deco", name = "Art Deco", sectionGroup = "Modern Eras",
                taxonomyType = "artistic_movement", regionGroup = "Europe & North America",
                dateDisplay = "1920 – 1939", startYear = 1920, endYear = 1939,
                summary = "Geometric platinum, calibré channel setting, baguette and step-cut diamonds.",
                highlights = emptyList(),
                metalsAndAlloys = listOf("Platinum", "18K White gold"),
                gemstones = listOf("Diamond", "Onyx"),
                diamondCuts = listOf("Emerald Cut", "Baguette", "Transitional Cut"),
                settings = listOf("Calibré channel setting", "Mystery Set"),
                manufacturingTechniques = listOf("Precision platinum fabrication"),
                enamelingTechniques = listOf("Black lacquer"),
                motifs = listOf("Geometric symmetry", "Chevron"),
                jewelryForms = listOf("Sautoir"),
                hallmarkingNotes = "French dog's head (platinum)",
                authenticationConsiderations = "Check calibré curvature",
                reproductionsAndAlterations = "Widely reproduced",
                overlappingPeriods = listOf("Egyptian Revival"),
                revivalStyles = listOf("Egyptian Revival"),
                isMourningRelevant = false,
                sourceIds = listOf("roshanravan_jht"),
            ),
        ),
        cutEvolution = emptyList(),
        houses = emptyList(),
    )

    @Test
    fun periodAssistantIdentifiesStrongAlignmentAndFlagsAnachronismsWithoutPercentages() {
        val ds = sampleHistory()
        val artDecoInput = PeriodExaminationInput(
            observations = listOf(
                ComponentObservation(JewelryComponentTag.Mounting, "Metal", "Platinum"),
                ComponentObservation(JewelryComponentTag.Stones, "Diamond Cut", "Emerald / Asscher / Baguette Step Cut"),
                ComponentObservation(JewelryComponentTag.Mounting, "Setting", "Calibré channel setting"),
                ComponentObservation(JewelryComponentTag.Overall, "Motif", "Geometric / Chevron / Skyscraper"),
            ),
        )
        val res = JewelryPeriodIdEngine.evaluate(ds, artDecoInput)
        assertTrue(res.isNotEmpty())
        assertEquals("art_deco", res.first().period.id)
        assertEquals(PeriodAlignmentTier.Strong, res.first().alignmentTier)
        assertTrue(res.first().conflicting.isEmpty())

        // Composite / anachronistic piece: Georgian closed-back silver-topped gold + Modern roll-over safety catch
        val compositeInput = PeriodExaminationInput(
            observations = listOf(
                ComponentObservation(JewelryComponentTag.Mounting, "Metal", "Silver-topped gold"),
                ComponentObservation(JewelryComponentTag.Mounting, "Setting", "Closed-back foiled bezel"),
                ComponentObservation(JewelryComponentTag.Stones, "Diamond Cut", "Old Mine Cut"),
                ComponentObservation(JewelryComponentTag.Findings, "Findings", "Modern roll-over safety catch"),
            ),
        )
        val compRes = JewelryPeriodIdEngine.evaluate(ds, compositeInput)
        val georgian = compRes.first { it.period.id == "georgian" }
        assertEquals(PeriodAlignmentTier.RevivalOrComposite, georgian.alignmentTier)
        assertTrue("Must flag modern safety catch anachronism", georgian.conflicting.isNotEmpty())
        assertTrue("Must warn about composite / later alteration", georgian.potentialAlterations.isNotEmpty())

        // Formatted summary must never contain invented probability percentage claims
        val summary = JewelryPeriodIdEngine.formatExaminationSummary(artDecoInput, res)
        assertFalse(summary.contains("%"))
        assertTrue(summary.contains("not definitive authentication"))
    }

    @Test
    fun knowledgeMapEngineHandlesExpandCollapseSearchAndBreadcrumb() {
        val nodes = listOf(
            KnowledgeNode("n1", null, 0, 0, "Root", "root_circle", null, null, null),
            KnowledgeNode("n2", "n1", 1, 0, "Victorian", "default", null, "JewelryPeriod", "Victorian"),
            KnowledgeNode("n3", "n2", 2, 0, "Old Mine Cut", "default", null, "CutLibrary", "Old Mine Cut"),
            KnowledgeNode("n4", "n1", 1, 1, "Art Deco", "default", null, "JewelryPeriod", "Art Deco"),
        )
        val map = KnowledgeMap("m1", "test", "Test Map", "Farshid Roshanravan", "repo", "url", "mindmap", "History", "Sum", "Lic", 4, 3, nodes)
        val ds = KnowledgeMapDataset("Farshid Roshanravan", listOf(map))

        // Collapsing n2 hides n3
        val collapsed = KnowledgeMapEngine.visibleOutlineNodes(map, setOf("n2"))
        assertEquals(listOf("n1", "n2", "n4"), collapsed.map(KnowledgeNode::id))

        // Searching "Old Mine" preserves ancestor chain n1 -> n2 -> n3
        val searched = KnowledgeMapEngine.visibleOutlineNodes(map, setOf("n2"), "Old Mine")
        assertEquals(listOf("n1", "n2", "n3"), searched.map(KnowledgeNode::id))

        // Breadcrumb for n3 is Root -> Victorian -> Old Mine Cut
        assertEquals(listOf("Root", "Victorian", "Old Mine Cut"), KnowledgeMapEngine.breadcrumbPath(map, "n3").map(KnowledgeNode::label))

        // Cross-map search finds Old Mine Cut
        assertEquals(1, KnowledgeMapEngine.searchAcrossMaps(ds, "Old Mine").size)
    }
}
