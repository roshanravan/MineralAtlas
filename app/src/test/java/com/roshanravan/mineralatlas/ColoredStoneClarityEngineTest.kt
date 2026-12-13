package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColoredStoneClarityEngineTest {

    private val sampleDataset = ColoredStoneClarityDataset(
        schema = "mineralatlas-colored-stone-clarity-v1",
        generatedUtc = "2026-12-06T00:00:00Z",
        sources = listOf(ClaritySourceRef("gia-cs", "Colored Stones Essentials", "GIA", "2020", "standard_reference")),
        clarityTypes = listOf(
            ClarityTypeProfile("Type I", "Usually Eye-Clean", "Normally free of visible inclusions", "Loupe clean", "Minute", "Minor", "Noticeable", listOf("Aquamarine", "Topaz", "Morganite")),
            ClarityTypeProfile("Type II", "Normally Included", "Typically grows with some inclusions", "Minute", "Minor", "Noticeable", "Prominent", listOf("Ruby", "Sapphire", "Spinel", "Garnet")),
            ClarityTypeProfile("Type III", "Almost Always Included", "Inclusions expected even in top quality", "Minor", "Noticeable", "Obvious", "Severe", listOf("Emerald", "Red Beryl", "Rubellite Tourmaline")),
        ),
        plottingSymbols = listOf(
            PlottingSymbolDef("feather", "Feather", "red", "Internal", "Internal break"),
            PlottingSymbolDef("cavity", "Cavity", "red_green", "Surface-Reaching", "Open surface depression"),
            PlottingSymbolDef("blemish", "Blemish / Polish Line", "green", "External", "Surface polishing mark"),
        ),
        outlineTemplates = listOf(OutlineTemplateDef("oval", "Oval"), OutlineTemplateDef("emerald_cut", "Emerald Cut")),
    )

    @Test
    fun clarityTypeLookupResolvesTypeI_II_III() {
        val emerald = ColoredStoneClarityEngine.findClarityTypeForGem(sampleDataset, "Emerald")
        assertEquals(1, emerald.size)
        assertEquals("Type III", emerald.first().second.type)

        val aqua = ColoredStoneClarityEngine.findClarityTypeForGem(sampleDataset, "aquamarine")
        assertEquals(1, aqua.size)
        assertEquals("Type I", aqua.first().second.type)

        val ruby = ColoredStoneClarityEngine.findClarityTypeForGem(sampleDataset, "ruby")
        assertEquals("Type II", ruby.first().second.type)
    }

    @Test
    fun cuttingQualityEvaluatesWindowingExtinctionAndBulge() {
        val fine = ColoredStoneClarityEngine.evaluateCuttingQuality(
            CuttingQualityInput(5, 10, "None", "Excellent", "Excellent", "Precision / Custom")
        )
        assertEquals(85, fine.brillianceEstimatePct)
        assertTrue(fine.qualitativeSummary.contains("Fine / Precision"))

        val nativeWindowed = ColoredStoneClarityEngine.evaluateCuttingQuality(
            CuttingQualityInput(40, 20, "Heavy", "Fair", "Good", "Native / Weight-Retention")
        )
        assertEquals(40, nativeWindowed.brillianceEstimatePct)
        assertTrue(nativeWindowed.findings.any { it.contains("Pronounced windowing") })
        assertTrue(nativeWindowed.findings.any { it.contains("Heavy pavilion bulge") })
    }

    @Test
    fun plotSummaryFormatsCrownAndPavilionMarks() {
        val plot = SavedInclusionPlot(
            id = "p1",
            stoneTitle = "Muzo Lot 12",
            species = "Emerald",
            weightCt = "2.15",
            clarityType = "Type III",
            clarityGrade = "SI",
            outlineId = "emerald_cut",
            marks = listOf(
                PlottedMark("m1", "feather", "Crown", 0.4f, 0.5f, 1.0f, "Table edge"),
                PlottedMark("m2", "cavity", "Pavilion", 0.6f, 0.6f, 1.0f, "Near girdle"),
            ),
            notes = "Minor cedarwood oil suspected",
        )
        val text = ColoredStoneClarityEngine.formatPlotSummary(sampleDataset, plot)
        assertTrue(text.contains("Muzo Lot 12"))
        assertTrue(text.contains("2 total — 1 Crown, 1 Pavilion"))
        assertTrue(text.contains("Crown · Feather"))
        assertTrue(text.contains("Pavilion · Cavity"))
        assertTrue(text.contains("not an official laboratory certificate"))
    }

    @Test
    fun universalToolFinderResolvesClarityCutAndPlotterIntents() {
        assertTrue("Expected at least 56 registered features", FeatureRegistry.allFeatures.size >= 56)

        val clarityHits = UniversalSearchEngine.searchFeatures("type iii clarity", isPrivateEdition = false)
        assertEquals("lab.colored_stone_clarity", clarityHits.first().feature.id)

        val cutHits = UniversalSearchEngine.searchFeatures("windowing extinction", isPrivateEdition = false)
        assertEquals("lab.cutting_quality", cutHits.first().feature.id)

        val plotHits = UniversalSearchEngine.searchFeatures("plot emerald inclusions", isPrivateEdition = false)
        assertEquals("lab.inclusion_plotter", plotHits.first().feature.id)
    }
}
