package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test suite for MineralAtlas v1.8.1 (Build 63):
 * - 100% Feature ID integrity for all explicit IDs referenced by FeatureRegistry.rolesForFeature()
 * - Corrected Wholesaler / Dealer, Appraiser, and tightened Gemologist / Lab role mappings
 * - Sub-tool prefix inclusion (lab.pearl.*, lab.fancy_diamond.*, atlas.*)
 * - Minimum relevance floor (baseScore >= 48) preventing weak description matches from outranking strong hits
 * - Balanced "Other Categories" slicing preventing prioritized hits from cutting off strong non-role matches
 */
class RolePickerSearchRegressionTest {

    @Test
    fun allExplicitFeatureIdsInRolesForFeatureExistInRegistry() {
        val registeredIds = FeatureRegistry.allFeatures.map { it.id }.toSet()
        val missing = FeatureRegistry.allRoleReferencedExplicitIds.filterNot { it in registeredIds }
        assertEquals(
            "Every explicit feature ID referenced in FeatureRegistry.rolesForFeature() must exist in FeatureRegistry.allFeatures. Missing: $missing",
            emptyList<String>(),
            missing,
        )
        assertTrue(FeatureRegistry.allRoleReferencedExplicitIds.size >= 45)

        // Ensure every prefix rule matches at least one live registered feature
        listOf("lab.pearl.", "lab.fancy_diamond.", "atlas.", "lab.", "identify.").forEach { prefix ->
            assertTrue(
                "Expected at least one registered feature starting with '$prefix'",
                FeatureRegistry.allFeatures.any { it.id.startsWith(prefix) },
            )
        }
    }

    @Test
    fun wholesalerDealerAndAppraiserPrioritizeCorrectedIdsAndSubTools() {
        val sharedExpected = listOf(
            "calc.parcel",
            "lab.opal_lab",
            "lab.precious_metals",
            "lab.pearl.weight",
            "lab.pearl.color_shapes",
            "lab.fancy_diamond.builder",
            "lab.fancy_diamond.compare",
        )
        sharedExpected.forEach { fid ->
            val feat = FeatureRegistry.byId.getValue(fid)
            val roles = FeatureRegistry.rolesForFeature(feat)
            assertTrue("$fid must map to WHOLESALER_DEALER", UserRole.WHOLESALER_DEALER in roles)
            assertTrue("$fid must map to APPRAISER", UserRole.APPRAISER in roles)
        }

        // Fabrication / bench tools mapped to Wholesaler / Dealer
        listOf(
            "lab.rings_settings",
            "lab.necklaces_chains",
            "lab.bracelets_bangles",
            "lab.earrings",
            "lab.manufacturing_bench",
            "lab.plating_surface",
        ).forEach { fid ->
            val roles = FeatureRegistry.rolesForFeature(FeatureRegistry.byId.getValue(fid))
            assertTrue("$fid must map to WHOLESALER_DEALER", UserRole.WHOLESALER_DEALER in roles)
        }

        // Molar Mass Calculator mapped to Gemologist / Lab and Collector / Student (not All Tools-only)
        val formulaRoles = FeatureRegistry.rolesForFeature(FeatureRegistry.byId.getValue("calc.formula"))
        assertTrue("calc.formula must map to GEMOLOGIST_LAB", UserRole.GEMOLOGIST_LAB in formulaRoles)
        assertTrue("calc.formula must map to COLLECTOR_STUDENT", UserRole.COLLECTOR_STUDENT in formulaRoles)
        assertFalse("calc.formula must not fall back to ALL_TOOLS-only", UserRole.ALL_TOOLS in formulaRoles)

        // All atlas.* jewelry design atlases mapped to Appraiser
        val atlasFeatures = FeatureRegistry.allFeatures.filter { it.id.startsWith("atlas.") }
        assertTrue("Expected at least 5 atlas.* features", atlasFeatures.size >= 5)
        atlasFeatures.forEach { feat ->
            assertTrue(
                "${feat.id} must map to APPRAISER",
                UserRole.APPRAISER in FeatureRegistry.rolesForFeature(feat),
            )
        }
    }

    @Test
    fun gemologistLabExcludesCommercialTradeAndFabricationTools() {
        val excluded = listOf(
            "lab.dealer_workbench",
            "lab.trade_credit",
            "lab.brokerage_contract",
            "lab.aml_kyc_companion",
            "lab.earrings",
            "lab.necklaces_chains",
            "lab.bracelets_bangles",
            "lab.rings_settings",
            "lab.manufacturing_bench",
            "lab.plating_surface",
        )
        excluded.forEach { fid ->
            val feat = FeatureRegistry.byId.getValue(fid)
            assertFalse(
                "$fid must NOT be mapped to GEMOLOGIST_LAB",
                UserRole.GEMOLOGIST_LAB in FeatureRegistry.rolesForFeature(feat),
            )
        }

        // Core gemology & lab tools remain mapped to Gemologist / Lab
        listOf(
            "lab.opal_lab",
            "lab.advanced_spectroscopy",
            "lab.fancy_diamond",
            "lab.diamond_grading",
            "ref.color_lab",
            "calc.specific_gravity",
            "identify.gemology",
        ).forEach { fid ->
            val feat = FeatureRegistry.byId.getValue(fid)
            assertTrue(
                "$fid must remain mapped to GEMOLOGIST_LAB",
                UserRole.GEMOLOGIST_LAB in FeatureRegistry.rolesForFeature(feat),
            )
        }
    }

    @Test
    fun minimumRelevanceFloorBlocksWeakDescriptionHitsFromOutrankingStrongMatches() {
        // Query: "valuation" under Collector / Student
        // Educational Mind Maps has baseScore = 10 (< 48) and must NOT be promoted over Professional Appraisal Companion (205)
        val valHits = UniversalSearchEngine.searchFeatures(
            rawQuery = "valuation",
            isPrivateEdition = true,
            limit = 16,
            activeRole = UserRole.COLLECTOR_STUDENT,
        )
        assertTrue(valHits.isNotEmpty())
        assertEquals("lab.appraisal_companion", valHits.first().feature.id)
        val mindMapHit = valHits.first { it.feature.id == "pub.mind_maps" }
        assertFalse("Weak description hit (baseScore < 48) must NOT be role-prioritized", mindMapHit.isRolePrioritized)

        // Query: "color" under Collector / Student — weak +10 matches must NOT be role-prioritized
        val colorHits = UniversalSearchEngine.searchFeatures(
            rawQuery = "color",
            isPrivateEdition = true,
            limit = 16,
            activeRole = UserRole.COLLECTOR_STUDENT,
        )
        val (colorPrio, _) = UniversalSearchEngine.partitionByRole(colorHits, UserRole.COLLECTOR_STUDENT)
        colorPrio.forEach { hit ->
            // Every promoted hit must have score >= 48 (floor) + 45 (roleBoost) = 93
            assertTrue(
                "Promoted hit ${hit.feature.id} has score ${hit.score} < 93 (violates baseScore >= 48 floor)",
                hit.score >= FeatureRegistry.ROLE_PROMOTION_MIN_BASE_SCORE + 45,
            )
        }
    }

    @Test
    fun balancedSlicingPreservesOtherCategoriesWhenPrioritizedHitsFillWindow() {
        // 1. "diamond" under Gemologist / Lab (limit = 16) must preserve Diamond Price Calculator in Other Categories
        val diaHits = UniversalSearchEngine.searchFeatures(
            rawQuery = "diamond",
            isPrivateEdition = true,
            limit = 16,
            activeRole = UserRole.GEMOLOGIST_LAB,
        )
        val (diaPrio, diaOther) = UniversalSearchEngine.partitionByRole(diaHits, UserRole.GEMOLOGIST_LAB)
        assertTrue("Expected prioritized diamond tools for Gemologist / Lab", diaPrio.size >= 8)
        assertTrue("Expected balanced Other Categories slice on 'diamond'", diaOther.size >= 4)
        assertTrue(
            "Diamond Price Calculator must remain visible in Other Categories for Gemologist / Lab",
            diaOther.any { it.feature.id == "calc.diamond_price_calculator" },
        )

        // 2. "weight" under Gemologist / Lab (limit = 16) must preserve Melee & Parcel and Unit Converter in Other Categories
        val wtHits = UniversalSearchEngine.searchFeatures(
            rawQuery = "weight",
            isPrivateEdition = true,
            limit = 16,
            activeRole = UserRole.GEMOLOGIST_LAB,
        )
        val (wtPrio, wtOther) = UniversalSearchEngine.partitionByRole(wtHits, UserRole.GEMOLOGIST_LAB)
        assertTrue("Expected prioritized weight tools for Gemologist / Lab", wtPrio.size >= 6)
        assertTrue("Expected balanced Other Categories slice on 'weight'", wtOther.size >= 4)
        assertTrue(
            "Melee and Parcel Calculator must remain visible in Other Categories for Gemologist / Lab",
            wtOther.any { it.feature.id == "calc.parcel" },
        )
        assertTrue(
            "Unit Converter must remain visible in Other Categories for Gemologist / Lab",
            wtOther.any { it.feature.id == "calc.units" },
        )
    }

    @Test
    fun fiveKeywordBenchmarksWorkCleanlyAcrossAllFiveRoles() {
        val keywords = listOf("color", "diamond", "weight", "appraisal", "valuation")
        keywords.forEach { q ->
            val allBaseline = UniversalSearchEngine.searchFeatures(q, isPrivateEdition = true, limit = 200, activeRole = UserRole.ALL_TOOLS)
            val allIds = allBaseline.map { it.feature.id }.toSet()
            assertTrue("Expected hits for '$q'", allIds.isNotEmpty())

            UserRole.entries.forEach { role ->
                // Unlimited search never hides any matching tool
                val unlimited = UniversalSearchEngine.searchFeatures(q, isPrivateEdition = true, limit = 200, activeRole = role)
                assertEquals("Role ${role.name} must never hide tools for '$q'", allIds, unlimited.map { it.feature.id }.toSet())

                // UI window (limit = 16) partitions cleanly with promoted hits first
                val uiHits = UniversalSearchEngine.searchFeatures(q, isPrivateEdition = true, limit = 16, activeRole = role)
                assertTrue(uiHits.size <= 16)
                val (prio, other) = UniversalSearchEngine.partitionByRole(uiHits, role)
                assertEquals(uiHits.size, prio.size + other.size)
                if (role == UserRole.ALL_TOOLS) {
                    assertTrue(other.isEmpty())
                } else {
                    prio.forEach { assertTrue(it.isRolePrioritized) }
                    other.forEach { assertFalse(it.isRolePrioritized) }
                }
            }
        }

        // Spot-check key role differentiations at UI limit = 16
        val dealerWeight = UniversalSearchEngine.searchFeatures("weight", isPrivateEdition = true, limit = 16, activeRole = UserRole.WHOLESALER_DEALER)
        val (dwPrio, _) = UniversalSearchEngine.partitionByRole(dealerWeight, UserRole.WHOLESALER_DEALER)
        assertTrue(dwPrio.any { it.feature.id == "calc.parcel" })
        assertTrue(dwPrio.any { it.feature.id == "lab.pearl.weight" })

        val dealerColor = UniversalSearchEngine.searchFeatures("color", isPrivateEdition = true, limit = 16, activeRole = UserRole.WHOLESALER_DEALER)
        val (dcPrio, _) = UniversalSearchEngine.partitionByRole(dealerColor, UserRole.WHOLESALER_DEALER)
        assertTrue(dcPrio.any { it.feature.id == "lab.opal_lab" })
        assertTrue(dcPrio.any { it.feature.id == "lab.pearl.color_shapes" })
        assertTrue(dcPrio.any { it.feature.id == "lab.fancy_diamond.builder" })

        val appraiserColor = UniversalSearchEngine.searchFeatures("color", isPrivateEdition = true, limit = 16, activeRole = UserRole.APPRAISER)
        val (acPrio, _) = UniversalSearchEngine.partitionByRole(appraiserColor, UserRole.APPRAISER)
        assertTrue(acPrio.any { it.feature.id == "lab.opal_lab" })
        assertTrue(acPrio.any { it.feature.id == "lab.pearl.color_shapes" })
        assertTrue(acPrio.any { it.feature.id == "lab.fancy_diamond.builder" })
    }

    @Test
    fun distributionFlavorFlagsAndFileProviderExportPathsAreConsistent() {
        when (BuildConfig.DISTRIBUTION_CHANNEL) {
            "github" -> {
                assertTrue(BuildConfig.ENABLE_GITHUB_UPDATER)
                assertTrue(BuildConfig.ENABLE_KOFI_LINK)
            }
            "play" -> {
                assertFalse(BuildConfig.ENABLE_GITHUB_UPDATER)
                assertFalse(BuildConfig.ENABLE_KOFI_LINK)
            }
            else -> throw AssertionError("Unexpected distribution channel: ${BuildConfig.DISTRIBUTION_CHANNEL}")
        }
        val pathsXml = java.io.File("src/main/res/xml/file_paths.xml").readText()
        listOf("plot_exports/", "workbench_exports/", "testing_exports/", "aml_kyc_exports/", "recut_exports/").forEach { sub ->
            assertTrue("Missing FileProvider cache-path '$sub' in file_paths.xml", pathsXml.contains("path=\"$sub\""))
        }
    }
}
