package com.roshanravan.mineralatlas.cycle2

import kotlin.math.abs

/**
 * ISOLATED CYCLE II HARDENED ENGINE — Track 11: Multi-Lab Report Comparator.
 *
 * Audit corrections implemented:
 * - Enforces verified report-to-item and report-to-component relationships (rejects cross-item/component mismatches).
 * - Rejects nonexistent report references and duplicate report IDs or duplicate composite identities.
 * - Supports composite report identity `(laboratory, reportNumber, revisionNo, reportKind)` + revisions & supplements.
 * - Preserves original verbatim report terminology AND explicit `ObservationState` distinguishing:
 *   OBSERVED, MEASURED, OPINION, NEGATIVE_FINDING, NOT_EXAMINED, NOT_REPORTED, INCONCLUSIVE, UNKNOWN.
 * - ZERO keyword-based scientific equivalence inference!
 * - Replaces unverified fixed tolerances with explicit `ComparisonParameters` (user-defined / reviewed, or null -> raw delta only).
 * - Preserves conflicting opinions transparently without deciding which laboratory is correct.
 */

enum class ReportMaterialClass { DIAMOND, COLORED_STONE, PEARL, OPAL, OTHER }

enum class ReportKind { ORIGINAL, REVISION, SUPPLEMENT }

enum class ObservationState {
    OBSERVED,
    MEASURED,
    OPINION,
    NEGATIVE_FINDING,
    NOT_EXAMINED,
    NOT_REPORTED,
    INCONCLUSIVE,
    UNKNOWN,
}

enum class ComparisonFindingStatus(val label: String) {
    EXACT_TEXT_AND_STATE_MATCH("Exact Verbatim Text & State Match"),
    WITHIN_USER_PARAMETER("Within User-Reviewed Comparison Parameter"),
    EXCEEDS_USER_PARAMETER("Exceeds User-Reviewed Parameter — Review Required"),
    DELTA_REPORTED_NO_TOLERANCE("Numeric Delta Reported (No Tolerance Parameter Set)"),
    DIFFERING_TERMINOLOGY_REVIEW("Differing Terminology / Opinions — No Automatic Equivalence"),
    INCOMPLETE_OR_NON_COMPARABLE("Not Examined / Not Reported / Inconclusive / Unknown"),
    CONFLICT_REVIEW_REQUIRED("Direct Conflict (Positive vs. Negative Finding or Revision Mismatch)"),
}

data class ReportCompositeIdentity(
    val laboratoryName: String,
    val reportNumber: String,
    val revisionNo: Int = 1,
    val reportKind: ReportKind = ReportKind.ORIGINAL,
    val parentReportId: String? = null,
) {
    init {
        require(laboratoryName.isNotBlank() && reportNumber.isNotBlank()) { "laboratoryName and reportNumber required" }
        require(revisionNo >= 1) { "revisionNo must be >= 1" }
    }

    fun canonicalKey(): String =
        "${laboratoryName.trim().lowercase()}#${reportNumber.trim().lowercase()}#rev$revisionNo"

    fun displayLabel(): String =
        "$laboratoryName #$reportNumber (rev $revisionNo · ${reportKind.name})"
}

data class LabObservation(
    val originalText: String,
    val state: ObservationState,
) {
    init {
        if (state in setOf(ObservationState.OBSERVED, ObservationState.MEASURED, ObservationState.OPINION, ObservationState.NEGATIVE_FINDING)) {
            require(originalText.isNotBlank()) { "Verbatim originalText required for state $state" }
        }
    }

    fun display(): String =
        if (originalText.isBlank()) "[${state.name}]" else "\"$originalText\" [${state.name}]"
}

data class StructuredLabReportInput(
    val reportId: String,
    val itemId: String,
    val componentId: String?,
    val identity: ReportCompositeIdentity,
    val reportDateIso: String,
    val materialClass: ReportMaterialClass,
    val weightCt: Double?,
    val dimensionsMm: List<Double> = emptyList(), // e.g., [L, W, D] if reported
    val speciesVariety: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val colorCall: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val clarityCall: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val cutGrade: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val fluorescence: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val treatmentCall: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val originOpinion: LabObservation = LabObservation("", ObservationState.NOT_REPORTED),
    val gradingSystemNote: String = "",
) {
    init {
        require(reportId.isNotBlank() && itemId.isNotBlank())
        require(identity.parentReportId == null || identity.parentReportId != reportId) { "Self-parent report prohibited" }
        if (weightCt != null) require(weightCt.isFinite() && weightCt >= 0.0) { "weightCt must be finite and >= 0" }
        dimensionsMm.forEach { d -> require(d.isFinite() && d > 0.0) { "Dimension must be finite and > 0" } }
    }
}

/**
 * Explicitly user-defined or independently reviewed comparison parameters.
 * When null, raw numerical deltas are shown without asserting pass/fail thresholds.
 */
data class ComparisonParameters(
    val weightDeltaThresholdCt: Double? = null,
    val dimensionDeltaThresholdMm: Double? = null,
    val parameterBasisLabel: String = "No tolerance threshold configured — raw deltas only",
) {
    init {
        if (weightDeltaThresholdCt != null) {
            require(weightDeltaThresholdCt.isFinite() && weightDeltaThresholdCt >= 0.0) { "Invalid weightDeltaThresholdCt" }
            require(parameterBasisLabel.isNotBlank()) { "Explicit parameterBasisLabel required when setting tolerance" }
        }
        if (dimensionDeltaThresholdMm != null) {
            require(dimensionDeltaThresholdMm.isFinite() && dimensionDeltaThresholdMm >= 0.0) { "Invalid dimensionDeltaThresholdMm" }
            require(parameterBasisLabel.isNotBlank()) { "Explicit parameterBasisLabel required when setting tolerance" }
        }
    }
}

data class LabFieldComparison(
    val fieldName: String,
    val verbatimByReport: Map<String, String>,
    val status: ComparisonFindingStatus,
    val note: String,
)

data class MultiLabComparisonResult(
    val itemId: String,
    val componentId: String?,
    val reportIds: List<String>,
    val revisionLinksDetected: List<String>,
    val crossLaboratoryWarning: String?,
    val weightSpreadCt: Double?,
    val maxDimensionSpreadMm: Double?,
    val parametersUsed: ComparisonParameters,
    val fieldComparisons: List<LabFieldComparison>,
    val hasConflictOrParameterExceedance: Boolean,
    val disclosureReviewFlagged: Boolean,
    val disclaimer: String = MultiLabComparatorEngine.DISCLAIMER,
)

object MultiLabComparatorEngine {

    const val DISCLAIMER =
        "Side-by-side verbatim comparison only — NOT a laboratory verification, NOT cross-lab grade equivalence, " +
            "and NEVER determines which laboratory opinion is correct. Original wording and observation states are preserved."

    private val NON_COMPARABLE_STATES = setOf(
        ObservationState.NOT_EXAMINED,
        ObservationState.NOT_REPORTED,
        ObservationState.INCONCLUSIVE,
        ObservationState.UNKNOWN,
    )

    private val POSITIVE_ASSERTION_STATES = setOf(
        ObservationState.OBSERVED,
        ObservationState.MEASURED,
        ObservationState.OPINION,
    )

    /**
     * Resolves reportIds strictly through `repository`, enforcing:
     * 1. At least 2 distinct reportIds (no duplicates, no nonexistent IDs).
     * 2. Every report belongs to exact target `(targetItemId, targetComponentId)`.
     * 3. Distinct composite report identities `(lab, reportNo, revisionNo)`.
     */
    fun compareFromRepository(
        repository: MultiLabRepository,
        targetItemId: String,
        targetComponentId: String?,
        requestedReportIds: List<String>,
        parameters: ComparisonParameters = ComparisonParameters(),
    ): MultiLabComparisonResult {
        require(targetItemId.isNotBlank()) { "targetItemId required" }
        require(requestedReportIds.size >= 2) { "At least two report IDs required for comparison" }
        require(requestedReportIds.distinct().size == requestedReportIds.size) {
            "Duplicate report IDs in comparison request: $requestedReportIds"
        }
        val resolved = repository.listReportsForIds(requestedReportIds)
        val foundIds = resolved.map { it.reportId }.toSet()
        val missing = requestedReportIds.filterNot { it in foundIds }
        require(missing.isEmpty()) { "Nonexistent report ID(s) rejected: $missing" }

        return compareValidatedReports(
            targetItemId = targetItemId,
            targetComponentId = targetComponentId,
            reports = resolved,
            parameters = parameters,
        )
    }

    fun compareValidatedReports(
        targetItemId: String,
        targetComponentId: String?,
        reports: List<StructuredLabReportInput>,
        parameters: ComparisonParameters = ComparisonParameters(),
    ): MultiLabComparisonResult {
        require(reports.size >= 2) { "At least two reports required" }
        require(reports.map { it.reportId }.distinct().size == reports.size) { "Duplicate reportId rejected" }
        require(reports.map { it.identity.canonicalKey() }.distinct().size == reports.size) {
            "Duplicate composite report identity (lab + reportNumber + revisionNo) rejected"
        }
        reports.forEach { r ->
            require(r.itemId == targetItemId) {
                "Report ${r.reportId} belongs to item '${r.itemId}', not target item '$targetItemId'"
            }
            if (targetComponentId != null) {
                require(r.componentId == targetComponentId) {
                    "Report ${r.reportId} belongs to component '${r.componentId}', not target component '$targetComponentId'"
                }
            }
        }

        val byId = reports.associateBy { it.reportId }
        val revisionLinks = reports.mapNotNull { r ->
            r.identity.parentReportId?.let { pid ->
                val parent = byId[pid]
                if (parent != null) "${r.identity.displayLabel()} -> ${r.identity.reportKind.name} of ${parent.identity.displayLabel()}"
                else "${r.identity.displayLabel()} -> references external parent $pid"
            }
        }

        val distinctLabs = reports.map { it.identity.laboratoryName.trim().lowercase() }.toSet()
        val crossLabWarn = if (distinctLabs.size > 1) {
            "Cross-laboratory comparison (${reports.map { it.identity.laboratoryName }.distinct().joinToString(" vs. ")}): " +
                "nomenclature, grading scales, and origin opinions are NOT officially equivalent across laboratories."
        } else null

        val comparisons = mutableListOf<LabFieldComparison>()

        // 1. Carat weight comparison (strictly uses user-reviewed parameter or reports raw delta only!)
        val weights = reports.mapNotNull { it.weightCt }
        val weightSpread = if (weights.size >= 2) abs(weights.max() - weights.min()) else null
        if (weights.isNotEmpty()) {
            val wtMap = reports.associate {
                it.identity.displayLabel() to (it.weightCt?.let { w -> "%.4f ct".format(w) } ?: "[NOT_REPORTED]")
            }
            val (status, note) = when {
                weights.size < reports.size -> ComparisonFindingStatus.INCOMPLETE_OR_NON_COMPARABLE to
                    "Weight not reported on all compared documents."
                weightSpread == null -> ComparisonFindingStatus.INCOMPLETE_OR_NON_COMPARABLE to "Insufficient weights."
                parameters.weightDeltaThresholdCt == null -> ComparisonFindingStatus.DELTA_REPORTED_NO_TOLERANCE to
                    "Weight spread Δ = %.4f ct (%s).".format(weightSpread, parameters.parameterBasisLabel)
                weightSpread <= parameters.weightDeltaThresholdCt -> ComparisonFindingStatus.WITHIN_USER_PARAMETER to
                    "Weight spread Δ = %.4f ct <= user parameter %.4f ct (%s).".format(weightSpread, parameters.weightDeltaThresholdCt, parameters.parameterBasisLabel)
                else -> ComparisonFindingStatus.EXCEEDS_USER_PARAMETER to
                    "Weight spread Δ = %.4f ct exceeds user parameter %.4f ct (%s) — verify stone identity or recut.".format(weightSpread, parameters.weightDeltaThresholdCt, parameters.parameterBasisLabel)
            }
            comparisons += LabFieldComparison("Carat Weight", wtMap, status, note)
        }

        // 2. Dimensions comparison (when all compared reports provide matching dimension count)
        val dimLists = reports.map { it.dimensionsMm }.filter { it.isNotEmpty() }
        val maxDimSpread = if (dimLists.size == reports.size && dimLists.map { it.size }.distinct().size == 1) {
            val dims = dimLists.first().size
            (0 until dims).maxOf { axis ->
                val vals = dimLists.map { it[axis] }
                abs(vals.max() - vals.min())
            }
        } else null
        if (maxDimSpread != null) {
            val dimMap = reports.associate { it.identity.displayLabel() to it.dimensionsMm.joinToString(" × ") { d -> "%.2f".format(d) } + " mm" }
            val (status, note) = when {
                parameters.dimensionDeltaThresholdMm == null -> ComparisonFindingStatus.DELTA_REPORTED_NO_TOLERANCE to
                    "Max axis spread Δ = %.2f mm (%s).".format(maxDimSpread, parameters.parameterBasisLabel)
                maxDimSpread <= parameters.dimensionDeltaThresholdMm -> ComparisonFindingStatus.WITHIN_USER_PARAMETER to
                    "Max axis spread Δ = %.2f mm <= user parameter %.2f mm.".format(maxDimSpread, parameters.dimensionDeltaThresholdMm)
                else -> ComparisonFindingStatus.EXCEEDS_USER_PARAMETER to
                    "Max axis spread Δ = %.2f mm exceeds user parameter %.2f mm — verify stone identity.".format(maxDimSpread, parameters.dimensionDeltaThresholdMm)
            }
            comparisons += LabFieldComparison("Measurements (mm)", dimMap, status, note)
        }

        // 3. Structured observation fields (ZERO keyword-based equivalence inference!)
        comparisons += compareObservationField("Species / Variety", reports) { it.speciesVariety }
        val treatCmp = compareObservationField("Treatment / Enhancement", reports) { it.treatmentCall }
        comparisons += treatCmp
        comparisons += compareObservationField("Geographic Origin Opinion", reports) { it.originOpinion }
        comparisons += compareObservationField("Color Call", reports) { it.colorCall }
        comparisons += compareObservationField("Clarity Call", reports) { it.clarityCall }
        comparisons += compareObservationField("Cut Grade", reports) { it.cutGrade }
        comparisons += compareObservationField("Fluorescence", reports) { it.fluorescence }

        val hasConflict = comparisons.any {
            it.status == ComparisonFindingStatus.CONFLICT_REVIEW_REQUIRED ||
                it.status == ComparisonFindingStatus.EXCEEDS_USER_PARAMETER
        }
        val disclosureFlag = treatCmp.status == ComparisonFindingStatus.CONFLICT_REVIEW_REQUIRED ||
            treatCmp.status == ComparisonFindingStatus.DIFFERING_TERMINOLOGY_REVIEW

        return MultiLabComparisonResult(
            itemId = targetItemId,
            componentId = targetComponentId,
            reportIds = reports.map { it.reportId },
            revisionLinksDetected = revisionLinks,
            crossLaboratoryWarning = crossLabWarn,
            weightSpreadCt = weightSpread,
            maxDimensionSpreadMm = maxDimSpread,
            parametersUsed = parameters,
            fieldComparisons = comparisons,
            hasConflictOrParameterExceedance = hasConflict,
            disclosureReviewFlagged = disclosureFlag,
        )
    }

    /**
     * Strictly preserves verbatim wording and ObservationState with ZERO keyword equivalence guessing.
     */
    private fun compareObservationField(
        fieldName: String,
        reports: List<StructuredLabReportInput>,
        selector: (StructuredLabReportInput) -> LabObservation,
    ): LabFieldComparison {
        val obsList = reports.map { selector(it) }
        val verbatim = reports.associate { it.identity.displayLabel() to selector(it).display() }
        val states = obsList.map { it.state }.toSet()

        // Any NOT_EXAMINED / NOT_REPORTED / INCONCLUSIVE / UNKNOWN -> never falsely assert Match or Equivalence!
        if (states.any { it in NON_COMPARABLE_STATES }) {
            return LabFieldComparison(
                fieldName = fieldName,
                verbatimByReport = verbatim,
                status = ComparisonFindingStatus.INCOMPLETE_OR_NON_COMPARABLE,
                note = "One or more reports state ${states.filter { it in NON_COMPARABLE_STATES }.joinToString(", ")} — do not treat absence of testing/reporting as a negative finding or match.",
            )
        }

        // Direct polarity conflict: Positive assertion (OBSERVED/MEASURED/OPINION) vs. NEGATIVE_FINDING
        val hasPositive = states.any { it in POSITIVE_ASSERTION_STATES }
        val hasNegative = ObservationState.NEGATIVE_FINDING in states
        if (hasPositive && hasNegative) {
            return LabFieldComparison(
                fieldName = fieldName,
                verbatimByReport = verbatim,
                status = ComparisonFindingStatus.CONFLICT_REVIEW_REQUIRED,
                note = "Direct conflict between positive finding/opinion and negative finding across reports — preserve both verbatim and review independently; do not choose one automatically.",
            )
        }

        // Exact verbatim text (trimmed only, preserving exact wording) AND exact state
        val exactPairs = obsList.map { it.state to it.originalText.trim() }.toSet()
        return if (exactPairs.size == 1) {
            LabFieldComparison(
                fieldName = fieldName,
                verbatimByReport = verbatim,
                status = ComparisonFindingStatus.EXACT_TEXT_AND_STATE_MATCH,
                note = "Verbatim text and observation state (${obsList.first().state.name}) match identically.",
            )
        } else {
            LabFieldComparison(
                fieldName = fieldName,
                verbatimByReport = verbatim,
                status = ComparisonFindingStatus.DIFFERING_TERMINOLOGY_REVIEW,
                note = "Reports use differing wording or opinion states — preserved verbatim without inferring scientific equivalence or deciding which lab is correct.",
            )
        }
    }
}
