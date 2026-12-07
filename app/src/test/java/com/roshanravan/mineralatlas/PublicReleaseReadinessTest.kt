package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract & regression guardrails for MineralAtlas v0.9.5 Public Release Preparation:
 * guarantees routing consistency, zero dangling FeatureRegistry cross-links, complete Toolkit
 * glyph coverage, and valid symbol/template catalogs across all editions.
 */
class PublicReleaseReadinessTest {

    @Test
    fun allFeatureRegistryDestinationsAndCrossLinksAreValid() {
        val allFeatures = FeatureRegistry.allFeatures
        val allIds = allFeatures.map { it.id }.toSet()
        assertEquals("FeatureRegistry IDs must be unique", allFeatures.size, allIds.size)
        assertTrue("Expected at least 75 registered features", allFeatures.size >= 75)

        val toolkitNames = Toolkit.entries.map { it.name }.toSet()
        allFeatures.forEach { f ->
            assertTrue("Feature ${f.id} missing displayName", f.displayName.isNotBlank())
            assertTrue("Feature ${f.id} missing description", f.description.isNotBlank())
            assertTrue("Feature ${f.id} missing keywords", f.keywords.isNotEmpty())
            val dest = f.destination
            if (dest is UniversalDestination.Tool) {
                assertTrue(
                    "Feature ${f.id} routes to unknown Toolkit '${dest.toolkitName}'",
                    dest.toolkitName in toolkitNames,
                )
            }
            if (f.parentFeatureId != null) {
                assertTrue(
                    "Feature ${f.id} has dangling parentFeatureId '${f.parentFeatureId}'",
                    f.parentFeatureId in allIds,
                )
            }
            f.relatedFeatureIds.forEach { rel ->
                assertTrue(
                    "Feature ${f.id} has dangling relatedFeatureId '$rel'",
                    rel in allIds,
                )
            }
        }
    }

    @Test
    fun allToolkitEntriesHaveValidGlyphsLabelsAndDescriptions() {
        Toolkit.entries.forEach { tool ->
            assertTrue("Toolkit ${tool.name} missing label", tool.label.isNotBlank())
            assertTrue("Toolkit ${tool.name} missing description", tool.description.isNotBlank())
            // Invoking glyph ensures exhaustive mapping without error
            val glyph = tool.glyph
            assertTrue(glyph.name.isNotBlank())
        }
        assertTrue("Expected at least 34 Toolkit destinations", Toolkit.entries.size >= 34)
    }

    @Test
    fun plotterSymbolsTemplatesAndDisclaimersAreUniqueAndComplete() {
        val symIds = InclusionPlotterEngine.ALL_SYMBOLS.map { it.id }.toSet()
        assertEquals(InclusionPlotterEngine.ALL_SYMBOLS.size, symIds.size)
        val tplIds = InclusionPlotterEngine.BUILT_IN_TEMPLATES.map { it.id }.toSet()
        assertEquals(InclusionPlotterEngine.BUILT_IN_TEMPLATES.size, tplIds.size)
        assertTrue(InclusionPlotterEngine.DISCLAIMER_TEXT.contains("NOT an official laboratory certificate"))
        assertTrue(ExaminationWorkbenchEngine.WORKBENCH_DISCLAIMER.contains("NOT an official gemological laboratory certificate"))
    }
}
