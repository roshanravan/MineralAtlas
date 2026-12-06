package com.roshanravan.mineralatlas

import android.app.Activity
import android.app.Instrumentation
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.core.content.edit
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** Checks reference and matcher behavior through the installed private APK. */
class IdentificationVerification : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val output = Bundle()
        try {
            val repository = ScienceRepository(targetContext)
            val result = runBlocking {
                val records = requireNotNull(repository.identificationCatalog())
                val atlas = repository.gemPropertyAtlas as AtlasData.Ready
                check(atlas.materials.size == 127)
                check(records.flatMap { it.atlasIds }.toSet() == atlas.materials.map { it.id }.toSet())
                check(records.filter { it.mineral.id > 0 }.map { it.mineral.id }.distinct().size > 4000)
                check(records.map { it.mineral.id }.distinct().size == records.size)
                val observations = JSONObject()
                fun reading(low: Double, high: Double = low, tolerance: Double = 0.0) =
                    Observation.Reading(Interval(low, high), tolerance)
                fun terms(vararg values: String) = Observation.Terms(values.toSet())
                fun verify(label: String, target: String, observed: Map<Diagnostic, Observation>): IdentificationResult {
                    val rank = identify(records, observed, false)
                    val match = requireNotNull(rank.firstOrNull { it.record.mineral.name.equals(target, true) }) { label }
                    check(match.matches + match.partial >= 2) { "$label: ${match.quality}" }
                    observations.put(label, JSONObject().put("target", match.record.mineral.name)
                        .put("rank", rank.indexOf(match) + 1).put("agreement", match.quality)
                        .put("support", match.matches + match.partial).put("conflicts", match.conflicts))
                    return match
                }
                val diamond = verify("Diamond reference", "Diamond", mapOf(
                    Diagnostic.SpecificGravity to reading(3.52, tolerance = 0.03),
                    Diagnostic.Hardness to reading(10.0),
                    Diagnostic.Refraction to terms("single refraction")
                ))
                check(diamond.record.references(Diagnostic.Refraction).any { it.source.contains("Lab Manual") })
                check(diamond.record.references(Diagnostic.SpecificGravity).any { it.source.contains("Gemmo.eu") })
                verify("Corundum reading range", "Corundum", mapOf(
                    Diagnostic.RefractiveIndex to reading(1.762, 1.770, 0.004),
                    Diagnostic.SpecificGravity to reading(4.0, tolerance = 0.05),
                    Diagnostic.Hardness to reading(9.0)
                ))
                verify("Quartz", "Quartz", mapOf(
                    Diagnostic.RefractiveIndex to reading(1.544, 1.553, 0.003),
                    Diagnostic.SpecificGravity to reading(2.65, tolerance = 0.03),
                    Diagnostic.Hardness to reading(7.0)
                ))
                val conflict = mapOf(Diagnostic.Hardness to reading(3.0), Diagnostic.SpecificGravity to reading(3.52))
                check(identify(records, conflict, false).any { it.record.mineral.id == diamond.record.mineral.id && it.conflicts > 0 })
                check(identify(records, conflict, true).none { it.record.mineral.id == diamond.record.mineral.id })
                check(identify(records, mapOf(Diagnostic.SpecificGravity to reading(3.52, tolerance = 0.20)), false)
                    .count { !it.lowEvidence } > 1)
                check(identify(records, emptyMap(), false).isEmpty())
                val rubyObservations = mapOf(
                    Diagnostic.Color to terms("red"),
                    Diagnostic.RefractiveIndex to reading(1.762, 1.770, .004),
                    Diagnostic.Birefringence to reading(.008, .010, .001),
                    Diagnostic.OpticalCharacter to terms("uniaxial"),
                    Diagnostic.OpticSign to terms("negative")
                )
                val gemology = identify(records, rubyObservations, false, IdentifyMode.Gemology)
                val ruby = gemology.firstOrNull { it.record.mineral.name == "Ruby" }
                check(ruby != null && ruby.record.species == "Corundum" && ruby.conflicts == 0)
                check(gemology.any { it.record.mineral.name == "Corundum" && it.conflicts == 0 })
                check(identify(records, mapOf(Diagnostic.Color to terms("red")), false, IdentifyMode.Gemology)
                    .none { it.record.mineral.name == "Ruby" && it.record.species == "Corundum" })
                val quartz = identify(records, mapOf(Diagnostic.RefractiveIndex to reading(1.544, 1.553, .003),
                    Diagnostic.SpecificGravity to reading(2.65, tolerance = .03), Diagnostic.Hardness to reading(7.0)),
                    false, IdentifyMode.Gemology)
                val quartzScope = quartz.filter { it.record.gemReference }
                check(quartzScope.any { it.record.mineral.name == "Quartz" })
                val preferencesContext = object : ContextWrapper(targetContext) {
                    override fun getSharedPreferences(name: String, mode: Int) =
                        super.getSharedPreferences("v054_instrumentation_$name", mode)
                }
                val prefs = preferencesContext.getSharedPreferences("atlas_personal", 0)
                prefs.edit { clear(); putString("dictionary_bookmarks", "[\"diamond\"]"); putString("layout", "Grid") }
                val profile = PreferencesRepository(preferencesContext)
                check(profile.state.value.welcomeCompleted) { "Existing user preferences must skip forced first-launch welcome" }
                check(profile.state.value.identifyMode == IdentifyMode.Quick)
                check(profile.state.value.gemologyPins == PinSurface.Gemology.defaults)
                check(profile.state.value.toolPins == PinSurface.Tools.defaults)
                profile.update { it.copy(gemologyPins = listOf(Toolkit.RingSize, Toolkit.Gravity),
                    toolPins = listOf(Toolkit.Calibrated), identifyMode = IdentifyMode.Mineralogy) }
                val persisted = PreferencesRepository(preferencesContext).state.value
                check(persisted.gemologyPins == listOf(Toolkit.RingSize, Toolkit.Gravity))
                check(persisted.toolPins == listOf(Toolkit.Calibrated) && persisted.identifyMode == IdentifyMode.Mineralogy)
                check(persisted.dictionaryBookmarks == setOf("diamond") && persisted.layout == BrowseLayout.Grid)
                val cutPrefs = preferencesContext.getSharedPreferences("cut_artwork_favorites", 0)
                cutPrefs.edit { clear(); putStringSet("ids", setOf("asset_test_1")) }
                check(preferencesContext.getSharedPreferences("cut_artwork_favorites", 0).getStringSet("ids", emptySet()) == setOf("asset_test_1"))
                cutPrefs.edit { clear() }
                val sectionPrefs = preferencesContext.getSharedPreferences("identify_sections", 0)
                sectionPrefs.edit { clear(); putBoolean("Gemology.Optical", false) }
                check(!preferencesContext.getSharedPreferences("identify_sections", 0).getBoolean("Gemology.Optical", true))
                sectionPrefs.edit { clear() }
                val cuts = loadCutManifest(targetContext)
                val commonCuts = cuts.filter { it.isCommonTier }
                check(cuts.size == 2297) { "Expected 2297 individual diamond drawings (zero composite EPS sheets), got ${cuts.size}" }
                check(commonCuts.size == 27) { "Expected 27 curated common diamond cuts, got ${commonCuts.size}" }
                check(cuts.count { it.browseCategory == "historic" } == 164)
                check(verifiedStyleVariations(cuts, "Old Mine Cut").size == 9)
                check(verifiedStyleVariations(cuts, "Old European Cut").size == 26)
                check(verifiedStyleVariations(cuts, "Transitional Cut").size == 23)
                check(verifiedStyleVariations(cuts, "Rose Cut").size == 39)
                check(verifiedStyleVariations(cuts, "Single Cut").size == 6)
                check(verifiedStyleVariations(cuts, "Swiss Cut").size == 3)
                check(verifiedStyleVariations(cuts, "Table Cut").size == 6)
                check(matchingCutReferences(cuts, "Old Mine").size == 9)
                check(matchingCutReferences(cuts, "OMC").size == 9)
                check(matchingCutReferences(cuts, "old").any { it.cuttingStyle == "Old Mine Cut" })
                check(cuts.none { it.id.startsWith("eps_common_") || it.group.contains("EPS", true) || it.displayName.contains("Plate I", true) || it.displayName.contains("Technical Chart", true) })
                check(cuts.none { it.group == "Unclassified EPS" || it.group == "Multiple source groups" || it.group == "Other cuts" })
                check(cuts.count { it.illustrations.first().view == CutView.Unknown } == 24)
                val tableAnnotated = cuts.count { it.tablePercent != null }
                check(tableAnnotated == 810) { "Expected 810 table-% entries, got $tableAnnotated" }
                val oval67 = requireNotNull(cuts.firstOrNull { it.name.equals("Oval67Crn", true) })
                check(oval67.tablePercent == 67 && oval67.hasVector)
                check(CutVectorStore.load(targetContext, oval67.id)?.polylines?.isNotEmpty() == true)
                check(cuts.firstOrNull { it.name.equals("SqBrill64Crn", true) }?.tablePercent == null)
                check(cuts.firstOrNull { it.name.equals("Cut107Crn", true) }?.tablePercent == null)
                // Verify artwork presentation prefs persistence
                CutPresentationPrefs.write(preferencesContext, CutPresentationState(CutRenderStyle.ProfessionalBlue, CutStrokePreset.Bold, false))
                val savedPres = CutPresentationPrefs.read(preferencesContext)
                check(savedPres.style == CutRenderStyle.ProfessionalBlue && savedPres.stroke == CutStrokePreset.Bold && !savedPres.restoreOriginal)
                check(matchingCutReferences(cuts, "Round").isNotEmpty())
                check(matchingCutReferences(cuts, "Emerald").isNotEmpty())
                check(matchingCutReferences(cuts, "OldEuropean").isNotEmpty())
                check(matchingCutReferences(cuts, "rectangular").isNotEmpty())
                check(matchingCutReferences(cuts, "Oval 67%").any { it.name.equals("Oval67Crn", true) })
                check(matchingCutReferences(cuts, "nonexistent_cut_term_xyz").isEmpty())
                val rawGems = targetContext.resources.openRawResource(R.raw.estimator_gems_v1)
                    .bufferedReader().use { readEstimatorGems(it.lineSequence()) }
                val enrichedGems = enrichEstimatorGemsFromAtlas(rawGems, atlas)
                val sourcedSgCount = enrichedGems.count { it.sg != null }
                check(sourcedSgCount >= 110) { "Expected >= 110 enriched SG materials, got $sourcedSgCount" }
                val colorContexts = buildGemColorContexts(repository.foundation, atlas, records)
                check(colorContexts.size >= 126) { "Expected >= 126 color contexts, got ${colorContexts.size}" }
                val rubyColor = requireNotNull(colorContexts.firstOrNull { it.name.equals("Ruby", true) })
                check(rubyColor.coloringAgents.isNotEmpty() && rubyColor.absorption.isNotEmpty())
                // Verify laboratory diagnostic criteria actively score real private records
                val labAbs = identify(records, mapOf(
                    Diagnostic.Absorption to terms("653.5 nm"),
                    Diagnostic.Pleochroism to terms("moderate")
                ), false, IdentifyMode.Gemology)
                check(labAbs.any { it.record.mineral.name.equals("Zircon", true) && it.matches >= 1 })
                val labDisp = identify(records, mapOf(
                    Diagnostic.Dispersion to reading(0.044, tolerance = 0.002),
                    Diagnostic.Refraction to terms("single refraction")
                ), false, IdentifyMode.Gemology)
                check(labDisp.any { it.record.mineral.name.equals("Diamond", true) && it.matches >= 2 })
                val reverseDiamond = solveWeightDimensionsDetailed(
                    EstimatorCut.DiamondRound, WeightUnknown.Overall, 1.0,
                    WeightSpec(Double.NaN, Double.NaN, Double.NaN, 1.0, 0.0), 1.0, 0.60
                ) as ReverseWeightResult.Valid
                check(kotlin.math.abs(reverseDiamond.verifiedCarats - 1.0) < 1e-9)
                val portfolio = requireNotNull(loadCreatorPortfolio(targetContext)) { "portfolio.json missing or unreadable" }
                check(portfolio.publications.size == 15) { "Expected 15 verified publications, got ${portfolio.publications.size}" }
                check(portfolio.mindMaps.size == 11) { "Expected 11 verified mind maps, got ${portfolio.mindMaps.size}" }
                check(portfolio.softwareProjects.size == 4) { "Expected 4 software projects, got ${portfolio.softwareProjects.size}" }
                check(portfolio.publications.all { it.url.startsWith("https://github.com/roshanravan/") })
                check(portfolio.mindMaps.all { it.url.startsWith("https://github.com/roshanravan/") })
                val portraitBmp = targetContext.assets.open("creator/creator_portrait.webp").use { BitmapFactory.decodeStream(it) }
                val fullBmp = targetContext.assets.open("creator/creator_full.webp").use { BitmapFactory.decodeStream(it) }
                check(portraitBmp != null && portraitBmp.width == 480 && portraitBmp.height == 586)
                check(fullBmp != null && fullBmp.width == 666 && fullBmp.height == 666)
                val buildInfo = readInstalledBuildInfo(targetContext, true, repository.datasetVersion())
                check(buildInfo.versionName == "0.6.1" && buildInfo.versionCode == 24L && buildInfo.status == "Closed Beta")
                val gemSections = identifySections(IdentifyMode.Gemology)
                check(gemSections.first().first == "Visual observations" && gemSections[1].first == "Optical properties")
                check(gemSections.flatMap { it.second }.toSet() == Diagnostic.entries.toSet())
                val calCatalog = requireNotNull(loadCalibratedCatalog(targetContext)) { "calibrated_catalog.json missing" }
                check(calCatalog.gemstones.size == 38) { "Expected 38 calibrated gemstones, got ${calCatalog.gemstones.size}" }
                check(calCatalog.records.size == 1301) { "Expected 1301 calibrated records, got ${calCatalog.records.size}" }
                val calById = calCatalog.records.associateBy { it.id }
                val calSaph8x6 = requireNotNull(calById["blue_sapphire__oval__oval_faceted__faceted__8x6"])
                val calRuby8x6 = requireNotNull(calById["ruby__oval__oval_faceted__faceted__8x6"])
                val calEm8x6 = requireNotNull(calById["emerald__oval__oval_faceted__faceted__8x6"])
                val calEm7x5 = requireNotNull(calById["emerald__octagon__emerald_cut__faceted__7x5"])
                val calRuby25 = requireNotNull(calById["ruby__round__round_brilliant__faceted__2.5x2.5"])
                val calSaph15 = requireNotNull(calById["blue_sapphire__round__round_brilliant__faceted__1.5x1.5"])
                val calSaphCab8x6 = requireNotNull(calById["blue_sapphire__oval__oval_cabochon__cabochon__8x6"])
                check(calSaph8x6.conflictFlag && calRuby8x6.conflictFlag && calEm8x6.conflictFlag)
                check(calEm8x6.publishedObservations.map { it.carats }.sorted() == listOf(1.0, 1.13, 1.26))
                check(calEm7x5.toleranceMm != null && calRuby25.commercialCategory == CommercialSizeCategory.Melee)
                check(calSaph15.commercialCategory == CommercialSizeCategory.Melee && calSaphCab8x6.cuttingType == CuttingType.Cabochon)
                check(computeCalibratedEstimate(calSaph8x6) != null && computeCalibratedEstimate(calSaphCab8x6) != null)
                check(computeCalibratedEstimate(requireNotNull(calById["emerald__marquise__marquise_faceted__faceted__8x4"])) == null)
                prefs.edit { clear() }
                JSONObject().put("rubyRank", gemology.indexOf(ruby) + 1).put("rubySpecies", ruby.record.species)
                    .put("corundumRank", gemology.indexOfFirst { it.record.mineral.name == "Corundum" } + 1)
                    .put("quartzGemologyRank", quartzScope.indexOfFirst { it.record.mineral.name == "Quartz" } + 1)
                    .put("quartzAlternatives", org.json.JSONArray(quartzScope.take(10).map { it.record.mineral.name }))
                    .put("pinPreferenceMigrationAndPersistence", true)
                    .put("newSharedPreferencesPersistence", true)
                    .put("cutManifestEntries", cuts.size)
                    .put("cutCommonEntries", commonCuts.size)
                    .put("cutTablePercentEntries", tableAnnotated)
                    .put("cutVectorEntries", cuts.count { it.hasVector })
                    .put("cutUnknownViewCount", cuts.count { it.illustrations.first().view == CutView.Unknown })
                    .put("cutGroupCount", cuts.map { it.group }.distinct().size)
                    .put("calibratedGemstonesCount", calCatalog.gemstones.size)
                    .put("calibratedRecordsCount", calCatalog.records.size)
                    .put("calibratedConflictsCount", calCatalog.records.count { it.conflictFlag })
                    .put("cutPresentationPrefsVerified", true)
                    .put("cutRoundMatches", matchingCutReferences(cuts, "Round").size)
                    .put("cutEmeraldMatches", matchingCutReferences(cuts, "Emerald").size)
                    .put("enrichedEstimatorSgCount", sourcedSgCount)
                    .put("colorContextCount", colorContexts.size)
                    .put("labDiagnosticCriteriaVerified", true)
                    .put("creatorPublicationsCount", portfolio.publications.size)
                    .put("creatorMindMapsCount", portfolio.mindMaps.size)
                    .put("creatorSoftwareProjectsCount", portfolio.softwareProjects.size)
                    .put("creatorPhotosVerified", true)
                    .put("installedVersionCode", buildInfo.versionCode)
                    .put("reverseDiamondDiameterMm", reverseDiamond.spec.length)
                    .put("atlasRecords", atlas.materials.size).put("candidateRecords", records.size)
                    .put("legacyCandidates", records.count { it.mineral.id > 0 })
                    .put("representativeCases", observations).put("conflictAndStrictPass", true)
                    .put("ambiguousAndEmptyPass", true)
                    .put("diagnosticCoverage", JSONObject(Diagnostic.entries.associate { property ->
                        property.name to records.count { it.references(property).isNotEmpty() }
                    }))
            }
            output.putString("stream", result.toString(2))
            finish(Activity.RESULT_OK, output)
        } catch (error: Exception) {
            output.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, output)
        }
    }
}
