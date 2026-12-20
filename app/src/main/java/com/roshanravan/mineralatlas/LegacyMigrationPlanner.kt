package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (zero Android dependencies) lossless legacy migration planner & strict codec
 * implementing the Production019D contract.
 *
 * Guarantees:
 * - Strict RFC-8259 JSON parsing (rejects NaN, Infinity, non-array root, malformed syntax).
 * - Rejects missing, blank, or duplicate dossier IDs within a batch.
 * - Computes exact SHA-256 of raw legacy bytes for idempotent batch staging.
 * - Preserves every raw dossier JSON object byte-faithfully (including unknown future fields,
 *   linkedPlotId, attachments, and arbitrary legacy properties) with zero 100/120 truncation.
 * - Never coerces unknown fact basis to Observed (maps unknown -> NotExamined).
 * - Audits attachment files and reports missing local media filenames explicitly.
 */
internal data class StagedLegacyRecord(
    val id: String,
    val ordinal: Int,
    val rawJson: String,
    val dossier: ExaminationDossier,
    val unknownFields: Map<String, JValue>,
)

internal data class MigrationAttachmentAudit(
    val presentFiles: List<String>,
    val missingFiles: List<String>,
)

internal data class LegacyMigrationPlan(
    val batchId: String,
    val sourceSha256: String,
    val rawSourceJson: String,
    val records: List<StagedLegacyRecord>,
    val attachmentAudit: MigrationAttachmentAudit,
)

internal object LegacyMigrationPlanner {

    private val KNOWN_DOSSIER_KEYS = setOf(
        "id", "inventoryRef", "itemTitle", "objectCategory", "examinationPurpose",
        "examinationDate", "examinerName", "clientOrLotRef", "identificationSummary",
        "gemstones", "metals", "construction", "condition", "provenance",
        "attachments", "worksheet", "generalNotes", "createdEpochMs", "updatedEpochMs",
        "schemaVersion",
    )

    fun planFromRawJson(
        rawJson: String,
        attachmentExists: (String) -> Boolean = { true },
    ): LegacyMigrationPlan {
        val root = StrictJson.parse(rawJson)
        val arr = root as? JValue.JArray
            ?: throw IllegalArgumentException("Legacy dossiers payload must be a JSON array")

        val seenIds = HashSet<String>(arr.items.size)
        val staged = ArrayList<StagedLegacyRecord>(arr.items.size)
        val presentMedia = LinkedHashSet<String>()
        val missingMedia = LinkedHashSet<String>()

        arr.items.forEachIndexed { ordinal, element ->
            val obj = element as? JValue.JObject
                ?: throw IllegalArgumentException("Legacy dossier at index $ordinal must be a JSON object")
            val rawId = obj.fields["id"]?.asString()?.trim().orEmpty()
            if (rawId.isEmpty()) {
                throw IllegalArgumentException("Legacy dossier at index $ordinal is missing a non-blank string id")
            }
            if (!seenIds.add(rawId)) {
                throw IllegalArgumentException("Duplicate legacy dossier id: $rawId")
            }
            val dossier = parseDossierObject(obj, rawId)
            val unknown = obj.fields.filterKeys { it !in KNOWN_DOSSIER_KEYS }
            dossier.attachments.forEach { att ->
                val clean = att.filename.trim()
                if (clean.isNotEmpty()) {
                    if (attachmentExists(clean)) presentMedia += clean else missingMedia += clean
                }
            }
            staged += StagedLegacyRecord(
                id = rawId,
                ordinal = ordinal,
                rawJson = StrictJson.stringify(obj),
                dossier = dossier,
                unknownFields = unknown,
            )
        }

        val sha = ProfessionalCrypto.sha256Hex(rawJson)
        return LegacyMigrationPlan(
            batchId = sha,
            sourceSha256 = sha,
            rawSourceJson = rawJson,
            records = staged,
            attachmentAudit = MigrationAttachmentAudit(
                presentFiles = presentMedia.toList(),
                missingFiles = missingMedia.toList(),
            ),
        )
    }

    fun serializeDossier(dossier: ExaminationDossier, extraUnknownFields: Map<String, JValue> = emptyMap()): String {
        val map = LinkedHashMap<String, JValue>()
        extraUnknownFields.forEach { (k, v) -> if (k !in KNOWN_DOSSIER_KEYS) map[k] = v }

        val gemsArr = StrictJson.arr(dossier.gemstones.map { g ->
            StrictJson.obj(
                "id" to StrictJson.str(g.id),
                "role" to StrictJson.str(g.role),
                "quantity" to StrictJson.num(g.quantity),
                "speciesVariety" to StrictJson.str(g.speciesVariety),
                "originStatus" to StrictJson.str(g.originStatus.key),
                "shapeCut" to StrictJson.str(g.shapeCut),
                "measurementsMm" to StrictJson.str(g.measurementsMm),
                "weightPerStoneCt" to StrictJson.num(safeFinite(g.weightPerStoneCt)),
                "weightBasis" to StrictJson.str(g.weightBasis.key),
                "colorNote" to StrictJson.str(g.colorNote),
                "clarityNote" to StrictJson.str(g.clarityNote),
                "opticalTestNotes" to StrictJson.str(g.opticalTestNotes),
                "treatmentObservation" to StrictJson.str(g.treatmentObservation),
                "linkedPlotId" to (g.linkedPlotId?.let { StrictJson.str(it) } ?: JValue.JNull),
                "linkedPlotTitle" to (g.linkedPlotTitle?.let { StrictJson.str(it) } ?: JValue.JNull),
                "unitCostPerCt" to StrictJson.num(safeFinite(g.unitCostPerCt)),
                "notes" to StrictJson.str(g.notes),
            )
        })

        val metalsArr = StrictJson.arr(dossier.metals.map { m ->
            StrictJson.obj(
                "id" to StrictJson.str(m.id),
                "componentRole" to StrictJson.str(m.componentRole),
                "alloyLabel" to StrictJson.str(m.alloyLabel),
                "finenessThousandths" to StrictJson.num(safeFinite(m.finenessThousandths)),
                "weightGrams" to StrictJson.num(safeFinite(m.weightGrams)),
                "weightBasis" to StrictJson.str(m.weightBasis.key),
                "observedPurityStamp" to StrictJson.str(m.observedPurityStamp),
                "observedSignatureText" to StrictJson.str(m.observedSignatureText),
                "verificationMethod" to StrictJson.str(m.verificationMethod),
                "surfaceFinish" to StrictJson.str(m.surfaceFinish),
                "platingObservation" to StrictJson.str(m.platingObservation),
                "spotPricePerGramFine" to StrictJson.num(safeFinite(m.spotPricePerGramFine)),
                "notes" to StrictJson.str(m.notes),
            )
        })

        val damagesArr = StrictJson.arr(dossier.condition.damages.map { dm ->
            StrictJson.obj(
                "id" to StrictJson.str(dm.id),
                "category" to StrictJson.str(dm.category),
                "severity" to StrictJson.str(dm.severity),
                "location" to StrictJson.str(dm.location),
                "description" to StrictJson.str(dm.description),
            )
        })

        val repairsArr = StrictJson.arr(dossier.condition.repairsAndAlterations.map { r ->
            StrictJson.obj(
                "id" to StrictJson.str(r.id),
                "repairType" to StrictJson.str(r.repairType),
                "evidenceNotes" to StrictJson.str(r.evidenceNotes),
            )
        })

        val attArr = StrictJson.arr(dossier.attachments.map { a ->
            StrictJson.obj(
                "id" to StrictJson.str(a.id),
                "filename" to StrictJson.str(a.filename),
                "label" to StrictJson.str(a.label),
                "kind" to StrictJson.str(a.kind),
            )
        })

        map["id"] = StrictJson.str(dossier.id)
        map["inventoryRef"] = StrictJson.str(dossier.inventoryRef)
        map["itemTitle"] = StrictJson.str(dossier.itemTitle)
        map["objectCategory"] = StrictJson.str(dossier.objectCategory)
        map["examinationPurpose"] = StrictJson.str(dossier.examinationPurpose)
        map["examinationDate"] = StrictJson.str(dossier.examinationDate)
        map["examinerName"] = StrictJson.str(dossier.examinerName)
        map["clientOrLotRef"] = StrictJson.str(dossier.clientOrLotRef)
        map["identificationSummary"] = StrictJson.str(dossier.identificationSummary)
        map["gemstones"] = gemsArr
        map["metals"] = metalsArr
        map["construction"] = StrictJson.obj(
            "styleCategory" to StrictJson.str(dossier.construction.styleCategory),
            "candidatePeriod" to StrictJson.str(dossier.construction.candidatePeriod),
            "periodBasis" to StrictJson.str(dossier.construction.periodBasis.key),
            "settingStyle" to StrictJson.str(dossier.construction.settingStyle),
            "manufacturingMethod" to StrictJson.str(dossier.construction.manufacturingMethod),
            "chainOrClaspMechanism" to StrictJson.str(dossier.construction.chainOrClaspMechanism),
            "revivalOrCompositeAlert" to StrictJson.str(dossier.construction.revivalOrCompositeAlert),
            "constructionNotes" to StrictJson.str(dossier.construction.constructionNotes),
        )
        map["condition"] = StrictJson.obj(
            "overallCondition" to StrictJson.str(dossier.condition.overallCondition.key),
            "mountingCondition" to StrictJson.str(dossier.condition.mountingCondition.key),
            "prongsBezelsCondition" to StrictJson.str(dossier.condition.prongsBezelsCondition.key),
            "gemstonesCondition" to StrictJson.str(dossier.condition.gemstonesCondition.key),
            "finishPlatingCondition" to StrictJson.str(dossier.condition.finishPlatingCondition.key),
            "claspHingeCondition" to StrictJson.str(dossier.condition.claspHingeCondition.key),
            "damages" to damagesArr,
            "repairsAndAlterations" to repairsArr,
            "serviceRecommendations" to StrictJson.str(dossier.condition.serviceRecommendations),
        )
        map["provenance"] = StrictJson.obj(
            "acquisitionSource" to StrictJson.str(dossier.provenance.acquisitionSource),
            "acquisitionDate" to StrictJson.str(dossier.provenance.acquisitionDate),
            "priorOwnerOrEstate" to StrictJson.str(dossier.provenance.priorOwnerOrEstate),
            "accompanyingLabReports" to StrictJson.str(dossier.provenance.accompanyingLabReports),
            "boxPapersInvoices" to StrictJson.str(dossier.provenance.boxPapersInvoices),
            "provenanceNotes" to StrictJson.str(dossier.provenance.provenanceNotes),
        )
        map["attachments"] = attArr
        map["worksheet"] = StrictJson.obj(
            "currencyCode" to StrictJson.str(dossier.worksheet.currencyCode),
            "laborBenchCost" to StrictJson.num(safeFinite(dossier.worksheet.laborBenchCost)),
            "settingOverheadCost" to StrictJson.num(safeFinite(dossier.worksheet.settingOverheadCost)),
            "markupPercent" to StrictJson.num(safeFinite(dossier.worksheet.markupPercent)),
            "worksheetNotes" to StrictJson.str(dossier.worksheet.worksheetNotes),
        )
        map["generalNotes"] = StrictJson.str(dossier.generalNotes)
        map["createdEpochMs"] = StrictJson.num(dossier.createdEpochMs)
        map["updatedEpochMs"] = StrictJson.num(dossier.updatedEpochMs)
        map["schemaVersion"] = StrictJson.num(dossier.schemaVersion)
        return StrictJson.stringify(JValue.JObject(map))
    }

    fun serializeDossiersList(dossiers: List<ExaminationDossier>): String =
        "[" + dossiers.joinToString(",") { serializeDossier(it) } + "]"

    fun parseSingleDossier(rawJson: String): ExaminationDossier {
        val obj = StrictJson.parse(rawJson) as? JValue.JObject
            ?: throw IllegalArgumentException("Expected dossier JSON object")
        val id = obj.fields["id"]?.asString()?.trim().orEmpty()
        require(id.isNotEmpty()) { "Dossier JSON missing non-blank id" }
        return parseDossierObject(obj, id)
    }

    private fun parseDossierObject(o: JValue.JObject, id: String): ExaminationDossier {
        val f = o.fields
        val gems = f["gemstones"]?.asArray()?.items.orEmpty().mapIndexedNotNull { idx, elem ->
            val g = elem.asObject() ?: return@mapIndexedNotNull null
            val gf = g.fields
            ExamGemstoneComponent(
                id = gf["id"]?.asString()?.takeIf { it.isNotBlank() } ?: "${id}_g${idx + 1}",
                role = gf["role"]?.asString() ?: "Center Stone",
                quantity = (gf["quantity"]?.asInt() ?: 1).coerceAtLeast(1),
                speciesVariety = gf["speciesVariety"]?.asString().orEmpty(),
                originStatus = NaturalSyntheticStatus.fromKey(gf["originStatus"]?.asString()),
                shapeCut = gf["shapeCut"]?.asString().orEmpty(),
                measurementsMm = gf["measurementsMm"]?.asString().orEmpty(),
                weightPerStoneCt = gf["weightPerStoneCt"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                weightBasis = ExamFactBasis.fromKey(gf["weightBasis"]?.asString()),
                colorNote = gf["colorNote"]?.asString().orEmpty(),
                clarityNote = gf["clarityNote"]?.asString().orEmpty(),
                opticalTestNotes = gf["opticalTestNotes"]?.asString().orEmpty(),
                treatmentObservation = gf["treatmentObservation"]?.asString() ?: "Not Examined",
                linkedPlotId = gf["linkedPlotId"]?.asString()?.takeIf { it.isNotBlank() && it != "null" },
                linkedPlotTitle = gf["linkedPlotTitle"]?.asString()?.takeIf { it.isNotBlank() && it != "null" },
                unitCostPerCt = gf["unitCostPerCt"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                notes = gf["notes"]?.asString().orEmpty(),
            )
        }

        val metals = f["metals"]?.asArray()?.items.orEmpty().mapIndexedNotNull { idx, elem ->
            val m = elem.asObject() ?: return@mapIndexedNotNull null
            val mf = m.fields
            ExamMetalComponent(
                id = mf["id"]?.asString()?.takeIf { it.isNotBlank() } ?: "${id}_m${idx + 1}",
                componentRole = mf["componentRole"]?.asString() ?: "Primary Mounting",
                alloyLabel = mf["alloyLabel"]?.asString().orEmpty(),
                finenessThousandths = mf["finenessThousandths"]?.asDouble()?.takeIf { it.isFinite() } ?: 750.0,
                weightGrams = mf["weightGrams"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                weightBasis = ExamFactBasis.fromKey(mf["weightBasis"]?.asString()),
                observedPurityStamp = mf["observedPurityStamp"]?.asString().orEmpty(),
                observedSignatureText = mf["observedSignatureText"]?.asString().orEmpty(),
                verificationMethod = mf["verificationMethod"]?.asString() ?: "Observed Stamp Only (Unverified)",
                surfaceFinish = mf["surfaceFinish"]?.asString() ?: "High Polish",
                platingObservation = mf["platingObservation"]?.asString() ?: "None Observed",
                spotPricePerGramFine = mf["spotPricePerGramFine"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                notes = mf["notes"]?.asString().orEmpty(),
            )
        }

        val cObj = f["construction"]?.asObject()?.fields
        val construction = if (cObj != null) {
            ExamConstructionProfile(
                styleCategory = cObj["styleCategory"]?.asString() ?: "Solitaire Ring",
                candidatePeriod = cObj["candidatePeriod"]?.asString() ?: "Contemporary / Undetermined",
                periodBasis = ExamFactBasis.fromKey(cObj["periodBasis"]?.asString()),
                settingStyle = cObj["settingStyle"]?.asString() ?: "Prong Setting",
                manufacturingMethod = cObj["manufacturingMethod"]?.asString().orEmpty(),
                chainOrClaspMechanism = cObj["chainOrClaspMechanism"]?.asString() ?: "Not Applicable",
                revivalOrCompositeAlert = cObj["revivalOrCompositeAlert"]?.asString() ?: "None Observed",
                constructionNotes = cObj["constructionNotes"]?.asString().orEmpty(),
            )
        } else ExamConstructionProfile()

        val condObj = f["condition"]?.asObject()?.fields
        val condition = if (condObj != null) {
            val damages = condObj["damages"]?.asArray()?.items.orEmpty().mapIndexedNotNull { idx, elem ->
                val dm = elem.asObject()?.fields ?: return@mapIndexedNotNull null
                ExamDamageEntry(
                    id = dm["id"]?.asString()?.takeIf { it.isNotBlank() } ?: "${id}_d${idx + 1}",
                    category = dm["category"]?.asString().orEmpty(),
                    severity = dm["severity"]?.asString() ?: "Minor",
                    location = dm["location"]?.asString().orEmpty(),
                    description = dm["description"]?.asString().orEmpty(),
                )
            }
            val repairs = condObj["repairsAndAlterations"]?.asArray()?.items.orEmpty().mapIndexedNotNull { idx, elem ->
                val r = elem.asObject()?.fields ?: return@mapIndexedNotNull null
                ExamRepairEntry(
                    id = r["id"]?.asString()?.takeIf { it.isNotBlank() } ?: "${id}_r${idx + 1}",
                    repairType = r["repairType"]?.asString().orEmpty(),
                    evidenceNotes = r["evidenceNotes"]?.asString().orEmpty(),
                )
            }
            ExamConditionReport(
                overallCondition = ExamConditionTier.fromKey(condObj["overallCondition"]?.asString()),
                mountingCondition = ExamConditionTier.fromKey(condObj["mountingCondition"]?.asString()),
                prongsBezelsCondition = ExamConditionTier.fromKey(condObj["prongsBezelsCondition"]?.asString()),
                gemstonesCondition = ExamConditionTier.fromKey(condObj["gemstonesCondition"]?.asString()),
                finishPlatingCondition = ExamConditionTier.fromKey(condObj["finishPlatingCondition"]?.asString()),
                claspHingeCondition = ExamConditionTier.fromKey(condObj["claspHingeCondition"]?.asString()),
                damages = damages,
                repairsAndAlterations = repairs,
                serviceRecommendations = condObj["serviceRecommendations"]?.asString().orEmpty(),
            )
        } else ExamConditionReport()

        val pObj = f["provenance"]?.asObject()?.fields
        val provenance = if (pObj != null) {
            ExamProvenanceRecord(
                acquisitionSource = pObj["acquisitionSource"]?.asString().orEmpty(),
                acquisitionDate = pObj["acquisitionDate"]?.asString().orEmpty(),
                priorOwnerOrEstate = pObj["priorOwnerOrEstate"]?.asString().orEmpty(),
                accompanyingLabReports = pObj["accompanyingLabReports"]?.asString().orEmpty(),
                boxPapersInvoices = pObj["boxPapersInvoices"]?.asString().orEmpty(),
                provenanceNotes = pObj["provenanceNotes"]?.asString().orEmpty(),
            )
        } else ExamProvenanceRecord()

        val attachments = f["attachments"]?.asArray()?.items.orEmpty().mapIndexedNotNull { idx, elem ->
            val a = elem.asObject()?.fields ?: return@mapIndexedNotNull null
            ExamAttachmentRef(
                id = a["id"]?.asString()?.takeIf { it.isNotBlank() } ?: "${id}_a${idx + 1}",
                filename = a["filename"]?.asString().orEmpty(),
                label = a["label"]?.asString().orEmpty(),
                kind = a["kind"]?.asString() ?: "Photo",
            )
        }

        val wObj = f["worksheet"]?.asObject()?.fields
        val worksheet = if (wObj != null) {
            ExamWorksheetInputs(
                currencyCode = wObj["currencyCode"]?.asString() ?: "USD",
                laborBenchCost = wObj["laborBenchCost"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                settingOverheadCost = wObj["settingOverheadCost"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                markupPercent = wObj["markupPercent"]?.asDouble()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                worksheetNotes = wObj["worksheetNotes"]?.asString().orEmpty(),
            )
        } else ExamWorksheetInputs()

        return ExaminationDossier(
            id = id,
            inventoryRef = f["inventoryRef"]?.asString().orEmpty(),
            itemTitle = f["itemTitle"]?.asString().orEmpty(),
            objectCategory = f["objectCategory"]?.asString() ?: "Ring",
            examinationPurpose = f["examinationPurpose"]?.asString() ?: "Bench Examination / Inventory",
            examinationDate = f["examinationDate"]?.asString().orEmpty(),
            examinerName = f["examinerName"]?.asString().orEmpty(),
            clientOrLotRef = f["clientOrLotRef"]?.asString().orEmpty(),
            identificationSummary = f["identificationSummary"]?.asString().orEmpty(),
            gemstones = gems,
            metals = metals,
            construction = construction,
            condition = condition,
            provenance = provenance,
            attachments = attachments,
            worksheet = worksheet,
            generalNotes = f["generalNotes"]?.asString().orEmpty(),
            createdEpochMs = f["createdEpochMs"]?.asLong() ?: 0L,
            updatedEpochMs = f["updatedEpochMs"]?.asLong() ?: 0L,
            schemaVersion = f["schemaVersion"]?.asInt() ?: 1,
        )
    }

    private fun safeFinite(v: Double): Double = if (v.isFinite()) v else 0.0
}
