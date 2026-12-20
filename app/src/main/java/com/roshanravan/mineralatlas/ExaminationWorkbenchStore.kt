package com.roshanravan.mineralatlas

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Offline persistence, local media attachment manager, and JSON backup/restore serializer
 * for MineralAtlas v0.9.0 Unified Professional Examination Workbench.
 */
internal object ExaminationWorkbenchStore {
    private const val PREFS = "mineralatlas_exam_workbench"
    private const val KEY_DOSSIERS = "dossiers_v1_json"
    private const val MEDIA_DIR = "workbench_media"

    fun loadDossiers(context: Context): List<ExaminationDossier> {
        if (ProfessionalRecordStore.isSqliteActive(context)) {
            return ProfessionalRecordStore.loadAllDossiers(context)
        }
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DOSSIERS, null) ?: return emptyList()
        return parseDossiersJson(raw)
    }

    fun saveDossier(context: Context, dossier: ExaminationDossier): List<ExaminationDossier> {
        if (ProfessionalRecordStore.isSqliteActive(context)) {
            return ProfessionalRecordStore.saveDossier(context, dossier)
        }
        val now = System.currentTimeMillis()
        val stamped = dossier.copy(
            createdEpochMs = if (dossier.createdEpochMs == 0L) now else dossier.createdEpochMs,
            updatedEpochMs = now,
        )
        val updated = listOf(stamped) + loadDossiers(context).filterNot { it.id == stamped.id }
        persist(context, updated)
        return updated
    }

    fun duplicateDossier(context: Context, source: ExaminationDossier): Pair<ExaminationDossier, List<ExaminationDossier>> {
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = "exam_${now}_${(100..999).random()}",
            itemTitle = "${source.itemTitle.ifBlank { "Examination Dossier" }} (Copy)",
            createdEpochMs = now,
            updatedEpochMs = now,
        )
        return copy to saveDossier(context, copy)
    }

    fun deleteDossier(context: Context, id: String): List<ExaminationDossier> {
        if (ProfessionalRecordStore.isSqliteActive(context)) {
            return ProfessionalRecordStore.deleteDossier(context, id)
        }
        val updated = loadDossiers(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    fun mergeImportedDossiers(context: Context, rawJson: String): Pair<Int, List<ExaminationDossier>> {
        if (ProfessionalRecordStore.isSqliteActive(context)) {
            return runCatching { ProfessionalRecordStore.mergeImportedDossiers(context, rawJson) }
                .getOrElse { 0 to ProfessionalRecordStore.loadAllDossiers(context) }
        }
        val imported = parseDossiersJson(rawJson)
        if (imported.isEmpty()) return 0 to loadDossiers(context)
        val existing = loadDossiers(context)
        val byId = existing.associateBy { it.id }.toMutableMap()
        var addedOrUpdated = 0
        imported.forEach { d ->
            byId[d.id] = d
            addedOrUpdated++
        }
        val merged = byId.values.sortedByDescending { it.updatedEpochMs }
        persist(context, merged)
        return addedOrUpdated to merged
    }

    fun importLocalAttachment(context: Context, uri: Uri, label: String, kind: String): ExamAttachmentRef? {
        return runCatching {
            val dir = File(context.filesDir, MEDIA_DIR).apply { mkdirs() }
            val ext = if (kind == "Photo") "jpg" else "bin"
            val fname = "att_${System.currentTimeMillis()}_${(100..999).random()}.$ext"
            val outFile = File(dir, fname)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 16384)
                }
            } ?: return null
            ExamAttachmentRef(
                id = "a_${System.currentTimeMillis()}",
                filename = fname,
                label = label.ifBlank { fname },
                kind = kind,
            )
        }.getOrNull()
    }

    fun resolveAttachmentFile(context: Context, filename: String): File =
        File(File(context.filesDir, MEDIA_DIR), File(filename).name)

    internal fun serializeDossiersJson(dossiers: List<ExaminationDossier>): String {
        val arr = JSONArray()
        dossiers.forEach { d ->
            val gemsArr = JSONArray()
            d.gemstones.forEach { g ->
                gemsArr.put(JSONObject().apply {
                    put("id", g.id)
                    put("role", g.role)
                    put("quantity", g.quantity)
                    put("speciesVariety", g.speciesVariety)
                    put("originStatus", g.originStatus.key)
                    put("shapeCut", g.shapeCut)
                    put("measurementsMm", g.measurementsMm)
                    put("weightPerStoneCt", g.weightPerStoneCt)
                    put("weightBasis", g.weightBasis.key)
                    put("colorNote", g.colorNote)
                    put("clarityNote", g.clarityNote)
                    put("opticalTestNotes", g.opticalTestNotes)
                    put("treatmentObservation", g.treatmentObservation)
                    put("linkedPlotId", g.linkedPlotId ?: JSONObject.NULL)
                    put("linkedPlotTitle", g.linkedPlotTitle ?: JSONObject.NULL)
                    put("unitCostPerCt", g.unitCostPerCt)
                    put("notes", g.notes)
                })
            }
            val metalsArr = JSONArray()
            d.metals.forEach { m ->
                metalsArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("componentRole", m.componentRole)
                    put("alloyLabel", m.alloyLabel)
                    put("finenessThousandths", m.finenessThousandths)
                    put("weightGrams", m.weightGrams)
                    put("weightBasis", m.weightBasis.key)
                    put("observedPurityStamp", m.observedPurityStamp)
                    put("observedSignatureText", m.observedSignatureText)
                    put("verificationMethod", m.verificationMethod)
                    put("surfaceFinish", m.surfaceFinish)
                    put("platingObservation", m.platingObservation)
                    put("spotPricePerGramFine", m.spotPricePerGramFine)
                    put("notes", m.notes)
                })
            }
            val dmgArr = JSONArray()
            d.condition.damages.forEach { dm ->
                dmgArr.put(JSONObject().apply {
                    put("id", dm.id)
                    put("category", dm.category)
                    put("severity", dm.severity)
                    put("location", dm.location)
                    put("description", dm.description)
                })
            }
            val repArr = JSONArray()
            d.condition.repairsAndAlterations.forEach { r ->
                repArr.put(JSONObject().apply {
                    put("id", r.id)
                    put("repairType", r.repairType)
                    put("evidenceNotes", r.evidenceNotes)
                })
            }
            val attArr = JSONArray()
            d.attachments.forEach { a ->
                attArr.put(JSONObject().apply {
                    put("id", a.id)
                    put("filename", a.filename)
                    put("label", a.label)
                    put("kind", a.kind)
                })
            }
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("inventoryRef", d.inventoryRef)
                put("itemTitle", d.itemTitle)
                put("objectCategory", d.objectCategory)
                put("examinationPurpose", d.examinationPurpose)
                put("examinationDate", d.examinationDate)
                put("examinerName", d.examinerName)
                put("clientOrLotRef", d.clientOrLotRef)
                put("identificationSummary", d.identificationSummary)
                put("gemstones", gemsArr)
                put("metals", metalsArr)
                put("construction", JSONObject().apply {
                    put("styleCategory", d.construction.styleCategory)
                    put("candidatePeriod", d.construction.candidatePeriod)
                    put("periodBasis", d.construction.periodBasis.key)
                    put("settingStyle", d.construction.settingStyle)
                    put("manufacturingMethod", d.construction.manufacturingMethod)
                    put("chainOrClaspMechanism", d.construction.chainOrClaspMechanism)
                    put("revivalOrCompositeAlert", d.construction.revivalOrCompositeAlert)
                    put("constructionNotes", d.construction.constructionNotes)
                })
                put("condition", JSONObject().apply {
                    put("overallCondition", d.condition.overallCondition.key)
                    put("mountingCondition", d.condition.mountingCondition.key)
                    put("prongsBezelsCondition", d.condition.prongsBezelsCondition.key)
                    put("gemstonesCondition", d.condition.gemstonesCondition.key)
                    put("finishPlatingCondition", d.condition.finishPlatingCondition.key)
                    put("claspHingeCondition", d.condition.claspHingeCondition.key)
                    put("damages", dmgArr)
                    put("repairsAndAlterations", repArr)
                    put("serviceRecommendations", d.condition.serviceRecommendations)
                })
                put("provenance", JSONObject().apply {
                    put("acquisitionSource", d.provenance.acquisitionSource)
                    put("acquisitionDate", d.provenance.acquisitionDate)
                    put("priorOwnerOrEstate", d.provenance.priorOwnerOrEstate)
                    put("accompanyingLabReports", d.provenance.accompanyingLabReports)
                    put("boxPapersInvoices", d.provenance.boxPapersInvoices)
                    put("provenanceNotes", d.provenance.provenanceNotes)
                })
                put("attachments", attArr)
                put("worksheet", JSONObject().apply {
                    put("currencyCode", d.worksheet.currencyCode)
                    put("laborBenchCost", d.worksheet.laborBenchCost)
                    put("settingOverheadCost", d.worksheet.settingOverheadCost)
                    put("markupPercent", d.worksheet.markupPercent)
                    put("worksheetNotes", d.worksheet.worksheetNotes)
                })
                put("generalNotes", d.generalNotes)
                put("createdEpochMs", d.createdEpochMs)
                put("updatedEpochMs", d.updatedEpochMs)
                put("schemaVersion", d.schemaVersion)
            })
        }
        return arr.toString()
    }

    internal fun parseDossiersJson(raw: String): List<ExaminationDossier> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val gArr = o.optJSONArray("gemstones") ?: JSONArray()
            val gems = List(gArr.length()) { j ->
                val g = gArr.getJSONObject(j)
                ExamGemstoneComponent(
                    id = g.optString("id"),
                    role = g.optString("role", "Center Stone"),
                    quantity = g.optInt("quantity", 1),
                    speciesVariety = g.optString("speciesVariety"),
                    originStatus = NaturalSyntheticStatus.fromKey(g.optString("originStatus")),
                    shapeCut = g.optString("shapeCut"),
                    measurementsMm = g.optString("measurementsMm"),
                    weightPerStoneCt = g.optDouble("weightPerStoneCt", 0.0),
                    weightBasis = ExamFactBasis.fromKey(g.optString("weightBasis")),
                    colorNote = g.optString("colorNote"),
                    clarityNote = g.optString("clarityNote"),
                    opticalTestNotes = g.optString("opticalTestNotes"),
                    treatmentObservation = g.optString("treatmentObservation", "Not Examined"),
                    linkedPlotId = g.optString("linkedPlotId").takeIf { it.isNotBlank() && it != "null" },
                    linkedPlotTitle = g.optString("linkedPlotTitle").takeIf { it.isNotBlank() && it != "null" },
                    unitCostPerCt = g.optDouble("unitCostPerCt", 0.0),
                    notes = g.optString("notes"),
                )
            }
            val mArr = o.optJSONArray("metals") ?: JSONArray()
            val metals = List(mArr.length()) { j ->
                val m = mArr.getJSONObject(j)
                ExamMetalComponent(
                    id = m.optString("id"),
                    componentRole = m.optString("componentRole", "Primary Mounting"),
                    alloyLabel = m.optString("alloyLabel"),
                    finenessThousandths = m.optDouble("finenessThousandths", 750.0),
                    weightGrams = m.optDouble("weightGrams", 0.0),
                    weightBasis = ExamFactBasis.fromKey(m.optString("weightBasis")),
                    observedPurityStamp = m.optString("observedPurityStamp"),
                    observedSignatureText = m.optString("observedSignatureText"),
                    verificationMethod = m.optString("verificationMethod", "Observed Stamp Only (Unverified)"),
                    surfaceFinish = m.optString("surfaceFinish", "High Polish"),
                    platingObservation = m.optString("platingObservation", "None Observed"),
                    spotPricePerGramFine = m.optDouble("spotPricePerGramFine", 0.0),
                    notes = m.optString("notes"),
                )
            }
            val cObj = o.optJSONObject("construction")
            val construction = if (cObj != null) {
                ExamConstructionProfile(
                    styleCategory = cObj.optString("styleCategory", "Solitaire Ring"),
                    candidatePeriod = cObj.optString("candidatePeriod", "Contemporary / Undetermined"),
                    periodBasis = ExamFactBasis.fromKey(cObj.optString("periodBasis")),
                    settingStyle = cObj.optString("settingStyle", "Prong Setting"),
                    manufacturingMethod = cObj.optString("manufacturingMethod"),
                    chainOrClaspMechanism = cObj.optString("chainOrClaspMechanism", "Not Applicable"),
                    revivalOrCompositeAlert = cObj.optString("revivalOrCompositeAlert", "None Observed"),
                    constructionNotes = cObj.optString("constructionNotes"),
                )
            } else ExamConstructionProfile()

            val condObj = o.optJSONObject("condition")
            val condition = if (condObj != null) {
                val dArr = condObj.optJSONArray("damages") ?: JSONArray()
                val rArr = condObj.optJSONArray("repairsAndAlterations") ?: JSONArray()
                ExamConditionReport(
                    overallCondition = ExamConditionTier.fromKey(condObj.optString("overallCondition")),
                    mountingCondition = ExamConditionTier.fromKey(condObj.optString("mountingCondition")),
                    prongsBezelsCondition = ExamConditionTier.fromKey(condObj.optString("prongsBezelsCondition")),
                    gemstonesCondition = ExamConditionTier.fromKey(condObj.optString("gemstonesCondition")),
                    finishPlatingCondition = ExamConditionTier.fromKey(condObj.optString("finishPlatingCondition")),
                    claspHingeCondition = ExamConditionTier.fromKey(condObj.optString("claspHingeCondition")),
                    damages = List(dArr.length()) { k ->
                        val dm = dArr.getJSONObject(k)
                        ExamDamageEntry(dm.optString("id"), dm.optString("category"), dm.optString("severity", "Minor"), dm.optString("location"), dm.optString("description"))
                    },
                    repairsAndAlterations = List(rArr.length()) { k ->
                        val r = rArr.getJSONObject(k)
                        ExamRepairEntry(r.optString("id"), r.optString("repairType"), r.optString("evidenceNotes"))
                    },
                    serviceRecommendations = condObj.optString("serviceRecommendations"),
                )
            } else ExamConditionReport()

            val pObj = o.optJSONObject("provenance")
            val provenance = if (pObj != null) {
                ExamProvenanceRecord(
                    acquisitionSource = pObj.optString("acquisitionSource"),
                    acquisitionDate = pObj.optString("acquisitionDate"),
                    priorOwnerOrEstate = pObj.optString("priorOwnerOrEstate"),
                    accompanyingLabReports = pObj.optString("accompanyingLabReports"),
                    boxPapersInvoices = pObj.optString("boxPapersInvoices"),
                    provenanceNotes = pObj.optString("provenanceNotes"),
                )
            } else ExamProvenanceRecord()

            val aArr = o.optJSONArray("attachments") ?: JSONArray()
            val attachments = List(aArr.length()) { k ->
                val a = aArr.getJSONObject(k)
                ExamAttachmentRef(a.optString("id"), a.optString("filename"), a.optString("label"), a.optString("kind", "Photo"))
            }

            val wObj = o.optJSONObject("worksheet")
            val worksheet = if (wObj != null) {
                ExamWorksheetInputs(
                    currencyCode = wObj.optString("currencyCode", "USD"),
                    laborBenchCost = wObj.optDouble("laborBenchCost", 0.0),
                    settingOverheadCost = wObj.optDouble("settingOverheadCost", 0.0),
                    markupPercent = wObj.optDouble("markupPercent", 0.0),
                    worksheetNotes = wObj.optString("worksheetNotes"),
                )
            } else ExamWorksheetInputs()

            ExaminationDossier(
                id = o.optString("id"),
                inventoryRef = o.optString("inventoryRef"),
                itemTitle = o.optString("itemTitle"),
                objectCategory = o.optString("objectCategory", "Ring"),
                examinationPurpose = o.optString("examinationPurpose", "Bench Examination / Inventory"),
                examinationDate = o.optString("examinationDate"),
                examinerName = o.optString("examinerName"),
                clientOrLotRef = o.optString("clientOrLotRef"),
                identificationSummary = o.optString("identificationSummary"),
                gemstones = gems,
                metals = metals,
                construction = construction,
                condition = condition,
                provenance = provenance,
                attachments = attachments,
                worksheet = worksheet,
                generalNotes = o.optString("generalNotes"),
                createdEpochMs = o.optLong("createdEpochMs", 0L),
                updatedEpochMs = o.optLong("updatedEpochMs", 0L),
                schemaVersion = o.optInt("schemaVersion", 1),
            )
        }
    }.getOrDefault(emptyList())

    private fun persist(context: Context, list: List<ExaminationDossier>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DOSSIERS, serializeDossiersJson(list))
            .apply()
    }
}
