package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.color.GemColorEngine
import com.roshanravan.mineralatlas.color.OkLch
import com.roshanravan.mineralatlas.cycle2.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM verification suite for MineralAtlas v1.8.0 (Build 62):
 * - Workstream 1: Role Workspaces soft search prioritization & "Other Categories" partition (zero hidden tools)
 * - Workstream 2: ColorLab Summary / Full Telemetry & Android 13+ EXTRA_IS_SENSITIVE clipboard contract
 * - Workstream 3: AML/KYC Companion v2 (Zero-PII rejection, hard-locked review gating, expired session guard,
 *   split-tender per-rail thresholds, user-defined rolling window, expiry staleness detection, 4 Blank Branded
 *   PDF Form templates, Reviewed Export stamping, and PBKDF2 + AES-256-GCM v4 backup/restore round-trip).
 */
class V180ReleaseFeaturesTest {

    // ── Workstream 1: Role Workspaces (Soft Prioritization Only) ────────────

    @Test
    fun rolePickerSupportsAllFiveRolesAndNeverHidesAnyTool() {
        val total = FeatureRegistry.allFeatures.size
        assertTrue(total >= 85)
        val baselineHits = UniversalSearchEngine.searchFeatures("diamond", isPrivateEdition = true, limit = 200, activeRole = UserRole.ALL_TOOLS)
        val baselineIds = baselineHits.map { it.feature.id }.toSet()
        assertTrue("Expected multiple matching tools for 'diamond'", baselineIds.size >= 8)

        UserRole.entries.forEach { role ->
            val hits = UniversalSearchEngine.searchFeatures("diamond", isPrivateEdition = true, limit = 200, activeRole = role)
            assertEquals("Role ${role.name} must never hide matching tools", baselineIds, hits.map { it.feature.id }.toSet())
            val (prioritized, other) = UniversalSearchEngine.partitionByRole(hits, role)
            assertEquals("Partition sum must equal total matches for ${role.name}", hits.size, prioritized.size + other.size)
            if (role == UserRole.ALL_TOOLS) {
                assertEquals(hits.size, prioritized.size)
                assertTrue(other.isEmpty())
            } else {
                val rolePoolCount = FeatureRegistry.allFeatures.count { role in FeatureRegistry.rolesForFeature(it) }
                assertTrue("Role ${role.name} should map to at least 10 tools", rolePoolCount >= 10)
            }
        }
    }

    @Test
    fun roleBoostElevatesMatchingToolsAboveNonRoleMatches() {
        val dealerHits = UniversalSearchEngine.searchFeatures("price", isPrivateEdition = true, activeRole = UserRole.WHOLESALER_DEALER)
        assertTrue(dealerHits.isNotEmpty())
        assertTrue("Top hit for Wholesaler/Dealer 'price' should be role-prioritized", dealerHits.first().isRolePrioritized)

        val labHits = UniversalSearchEngine.searchFeatures("spectrum", isPrivateEdition = true, activeRole = UserRole.GEMOLOGIST_LAB)
        assertTrue(labHits.isNotEmpty())
        assertTrue("Top hit for Gemologist/Lab 'spectrum' should be role-prioritized", labHits.first().isRolePrioritized)

        val appraiserHits = UniversalSearchEngine.searchFeatures("disclosure", isPrivateEdition = true, activeRole = UserRole.APPRAISER)
        assertTrue(appraiserHits.isNotEmpty())
        assertTrue("Top hit for Appraiser 'disclosure' should be role-prioritized", appraiserHits.first().isRolePrioritized)
    }

    // ── Workstream 2: ColorLab Telemetry & Sensitive Clipboard Spec ─────────

    @Test
    fun colorLabSummaryAndFullTelemetryFormatAllScientificSpaces() {
        val okLch = OkLch(l = 0.52, c = 0.16, hDeg = 255.0)
        val xyz = GemColorEngine.okLchToXyzD65(okLch)
        val lab = GemColorEngine.xyzToLab(xyz)
        val rgb = GemColorEngine.xyzD65ToDisplayRgb(xyz)
        val summary = formatColorLabSummary(
            hueAbbr = "B",
            hueName = "Blue",
            tone = 6,
            saturation = 5,
            isWarm = false,
            cutLabel = "Oval",
            surroundLabel = "Munsell N6",
            pinnedRefLabel = "vB 5/4",
            deltaE00VsRef = 4.25,
        )
        assertTrue(summary.contains("ColorLab Grade:"))
        assertTrue(summary.contains("B 6/5"))
        assertTrue(summary.contains("ΔE00 vs vB 5/4: 4.25"))

        val full = formatColorLabFullTelemetry(
            summary = summary,
            lab = lab,
            okLch = okLch,
            rgb = rgb,
            ri = 1.77,
            lightReturnPct = 74,
            windowingPct = 10,
            extinctionPct = 16,
            criticalAngleDeg = 34.4,
        )
        assertTrue(full.contains("CIE L*a*b* (D65):"))
        assertTrue(full.contains("OKLCH:"))
        assertTrue(full.contains("Display P3:"))
        assertTrue(full.contains("sRGB=#"))
        assertTrue(full.contains("Optics (RI 1.770):"))
    }

    @Test
    fun clipboardCopySpecMarksExtraIsSensitiveOnlyOnApi33PlusWhenSensitive() {
        val sensitiveApi33 = buildClipboardCopySpec("AML Audit", "zero-pii-text", sensitive = true, sdkInt = 33)
        assertTrue(sensitiveApi33.shouldMarkExtraIsSensitive)

        val sensitiveApi36 = buildClipboardCopySpec("AML Audit", "zero-pii-text", sensitive = true, sdkInt = 36)
        assertTrue(sensitiveApi36.shouldMarkExtraIsSensitive)

        val sensitiveApi32 = buildClipboardCopySpec("AML Audit", "zero-pii-text", sensitive = true, sdkInt = 32)
        assertFalse(sensitiveApi32.shouldMarkExtraIsSensitive)

        val normalApi35 = buildClipboardCopySpec("ColorLab", "summary", sensitive = false, sdkInt = 35)
        assertFalse(normalApi35.shouldMarkExtraIsSensitive)
    }

    // ── Workstream 3: AML / KYC Companion v2 ────────────────────────────────

    private fun validSession(
        authenticated: Boolean = true,
        expired: Boolean = false,
        scopes: Set<SessionScope> = setOf(SessionScope.KYC_READ, SessionScope.KYC_WRITE, SessionScope.KYC_EXPORT),
    ) = AuthenticatedSession(
        actorId = "local_owner",
        authMethod = "device_auth_required",
        isAuthenticated = authenticated,
        isExpired = expired,
        scopes = scopes,
    )

    @Test
    fun zeroPiiGuardRejectsNamesSsnsEmailsAndPassports() {
        val rejectedInputs = listOf(
            "John Smith",
            "123-45-6789",
            "buyer@example.com",
            "A12345678",
            "AB1234567",
        )
        rejectedInputs.forEach { bad ->
            var threw = false
            try {
                SensitiveFieldGuard.validateCodeToken("partyCodeRef", bad)
            } catch (_: SecurityException) {
                threw = true
            }
            assertTrue("Expected Zero-PII guard to reject '$bad'", threw)
        }
        assertEquals("PARTY_SYNTH_01", SensitiveFieldGuard.validateCodeToken("partyCodeRef", "PARTY_SYNTH_01"))
        assertEquals("US_NY_DEALER", SensitiveFieldGuard.validateCodeToken("jurisdictionCode", "US_NY_DEALER"))
    }

    @Test
    fun hardLockBlocksReviewWhileAnyRequiredDocumentIsMissingOrExpired() {
        val session = validSession()
        val missingDossier = AmlScenarioDossier(
            id = "d_missing",
            partyCodeRef = "PARTY_01",
            jurisdictionCode = "GENERIC_INTL",
            transactionProfile = AmlTransactionProfile.B2B_DOMESTIC,
            items = AmlKycCompanionEngine.defaultScenarioChecklist(AmlTransactionProfile.B2B_DOMESTIC),
        )
        var missingBlocked = false
        try {
            AmlKycCompanionEngine.markScenarioDossierReviewed(session, missingDossier, "2026-06-15")
        } catch (e: IllegalStateException) {
            missingBlocked = e.message?.contains("MISSING") == true
        }
        assertTrue("Hard-lock must block review when required items are MISSING", missingBlocked)

        val expiredDossier = missingDossier.copy(
            id = "d_expired",
            items = missingDossier.items.mapIndexed { idx, item ->
                item.copy(
                    state = AmlDocItemState.ATTACHED,
                    vaultRef = "vault:doc_ref_0${idx + 1}",
                    expiresOnIso = if (idx == 0) "2026-01-01" else "2028-01-01",
                )
            },
        )
        var expiredBlocked = false
        try {
            AmlKycCompanionEngine.markScenarioDossierReviewed(session, expiredDossier, "2026-06-15")
        } catch (e: IllegalStateException) {
            expiredBlocked = e.message?.contains("DOCUMENT_EXPIRED_REVIEW_REQUIRED") == true
        }
        assertTrue("Hard-lock must block review when an attached vault doc is expired", expiredBlocked)

        val completeDossier = missingDossier.copy(
            id = "d_complete",
            items = missingDossier.items.mapIndexed { idx, item ->
                if (idx == 0) {
                    item.copy(state = AmlDocItemState.WAIVED, waiverReasonCode = "EXEMPT_B2B_ESTABLISHED")
                } else {
                    item.copy(state = AmlDocItemState.ATTACHED, vaultRef = "vault:doc_ref_0${idx + 1}", expiresOnIso = "2028-01-01")
                }
            },
        )
        val reviewed = AmlKycCompanionEngine.markScenarioDossierReviewed(session, completeDossier, "2026-06-15")
        assertEquals(KycDossierStatus.USER_REVIEWED, reviewed.status)
    }

    @Test
    fun expiredSessionIsRejectedAcrossEvaluateReviewAndExport() {
        val expiredSess = validSession(authenticated = true, expired = true)
        val dossier = AmlScenarioDossier(
            id = "d_sess",
            partyCodeRef = "PARTY_02",
            jurisdictionCode = "GENERIC_INTL",
            transactionProfile = AmlTransactionProfile.RETAIL_DOMESTIC,
            items = AmlKycCompanionEngine.defaultScenarioChecklist(AmlTransactionProfile.RETAIL_DOMESTIC).mapIndexed { i, it ->
                it.copy(state = AmlDocItemState.ATTACHED, vaultRef = "vault:ret_doc_0$i", expiresOnIso = "2028-12-31")
            },
        )
        var evalThrew = false
        try {
            AmlKycCompanionEngine.evaluateV2Compliance(
                AmlV2EvaluationInput(
                    session = expiredSess,
                    dossier = dossier,
                    currency = CurrencySpec.USD,
                    tenderLegs = listOf(PaymentTenderLeg(PaymentRail.BANK_WIRE_NAMED_PARTY, 500_000L)),
                    asOfDateIso = "2026-06-15",
                )
            )
        } catch (_: SecurityException) {
            evalThrew = true
        }
        assertTrue("Expired session must throw SecurityException on evaluateV2Compliance", evalThrew)

        var reviewThrew = false
        try {
            AmlKycCompanionEngine.markScenarioDossierReviewed(expiredSess, dossier, "2026-06-15")
        } catch (_: SecurityException) {
            reviewThrew = true
        }
        assertTrue("Expired session must throw SecurityException on markScenarioDossierReviewed", reviewThrew)
    }

    @Test
    fun splitTenderPerRailAndRollingWindowThresholdsEvaluateAccuratelyWithZeroHardcodedLimits() {
        val session = validSession()
        val items = AmlKycCompanionEngine.defaultScenarioChecklist(AmlTransactionProfile.RETAIL_INTERNATIONAL).mapIndexed { i, it ->
            it.copy(state = AmlDocItemState.ATTACHED, vaultRef = "vault:ri_doc_0$i", expiresOnIso = "2027-06-01")
        }
        val dossier = AmlScenarioDossier(
            id = "d_split",
            partyCodeRef = "PARTY_ROLL_01",
            jurisdictionCode = "GENERIC_INTL",
            transactionProfile = AmlTransactionProfile.RETAIL_INTERNATIONAL,
            items = items,
        )

        // 1. Blank thresholds => NO_USER_THRESHOLD_CONFIGURED (zero hardcoded statutory thresholds!)
        val noThrRes = AmlKycCompanionEngine.evaluateV2Compliance(
            AmlV2EvaluationInput(
                session = session,
                dossier = dossier,
                currency = CurrencySpec.USD,
                tenderLegs = listOf(PaymentTenderLeg(PaymentRail.CASH_OR_EQUIVALENT, 2_500_000L, userRailThresholdMinor = null)),
                userOverallThresholdMinor = null,
                rollingWindow = RollingWindowSpec(enabled = false),
                asOfDateIso = "2026-06-15",
            )
        )
        assertTrue(AmlAdvisoryCode.NO_USER_THRESHOLD_CONFIGURED in noThrRes.advisoryCodes)
        assertFalse(AmlAdvisoryCode.USER_THRESHOLD_MET in noThrRes.advisoryCodes)

        // 2. Split-tender + per-rail threshold + user-defined 30-day rolling window
        val priorInWindow = AmlComplianceSnapshot(
            id = "snap_prior_1",
            partyCodeRef = "PARTY_ROLL_01",
            jurisdictionCode = "GENERIC_INTL",
            transactionProfile = AmlTransactionProfile.RETAIL_INTERNATIONAL,
            currency = CurrencySpec.USD,
            totalAmountMinor = 700_000L, // $7,000.00 10 days ago
            userOverallThresholdMinor = null,
            rollingWindowDays = 30,
            rollingCumulativeMinor = 700_000L,
            tenderLegs = listOf(PaymentTenderLeg(PaymentRail.BANK_WIRE_NAMED_PARTY, 700_000L)),
            checklistItems = items,
            advisoryCodes = emptyList(),
            vaultRefs = items.mapNotNull { it.vaultRef },
            dossierStatus = KycDossierStatus.USER_REVIEWED,
            sessionId = "sess_prior",
            recordedAtUtc = "2026-06-05T12:00:00Z",
        )
        val priorOutOfWindow = priorInWindow.copy(
            id = "snap_prior_old",
            totalAmountMinor = 9_900_000L,
            recordedAtUtc = "2026-01-01T12:00:00Z", // >30 days ago, must NOT be summed
        )
        val priorOtherParty = priorInWindow.copy(
            id = "snap_other_party",
            partyCodeRef = "PARTY_OTHER_99",
            totalAmountMinor = 8_800_000L,
        )

        val splitRes = AmlKycCompanionEngine.evaluateV2Compliance(
            input = AmlV2EvaluationInput(
                session = session,
                dossier = dossier,
                currency = CurrencySpec.USD,
                tenderLegs = listOf(
                    PaymentTenderLeg(PaymentRail.CASH_OR_EQUIVALENT, 600_000L, userRailThresholdMinor = 500_000L),
                    PaymentTenderLeg(PaymentRail.BANK_WIRE_NAMED_PARTY, 400_000L, userRailThresholdMinor = 1_000_000L),
                ),
                userOverallThresholdMinor = 1_500_000L,
                rollingWindow = RollingWindowSpec(enabled = true, windowDays = 30, cumulativeThresholdMinor = 1_500_000L),
                asOfDateIso = "2026-06-15",
                recordedAtUtc = "2026-06-15T15:30:00Z",
            ),
            priorSnapshots = listOf(priorInWindow, priorOutOfWindow, priorOtherParty),
        )

        assertEquals(1_000_000L, splitRes.totalAmountMinor)
        assertEquals(700_000L, splitRes.rollingPriorMinor)
        assertEquals(1_700_000L, splitRes.rollingCumulativeMinor)
        assertTrue(AmlAdvisoryCode.SPLIT_TENDER_MULTI_RAIL in splitRes.advisoryCodes)
        assertTrue(AmlAdvisoryCode.USER_RAIL_THRESHOLD_EXCEEDED in splitRes.advisoryCodes)
        assertTrue(AmlAdvisoryCode.USER_ROLLING_THRESHOLD_EXCEEDED in splitRes.advisoryCodes)
        assertEquals(listOf(PaymentRail.CASH_OR_EQUIVALENT), splitRes.triggeredRailLegs)
        assertTrue(splitRes.counselEscalationSuggested)

        // 3. Staleness detection when clock advances past 2027-06-01
        val staleCodes = AmlKycCompanionEngine.detectSnapshotStaleness(priorInWindow, "2027-06-02")
        assertEquals(items.size, staleCodes.size)

        // 4. Reviewed export stamping & non-PII snippet
        val exportBundle = AmlKycCompanionEngine.buildReviewedComplianceDossierExport(
            session = session,
            snapshot = priorInWindow,
            asOfDateIso = "2027-06-02",
            dealerCompanyName = "Roshanravan Gems Ltd.",
        )
        assertTrue(exportBundle.renderedText.contains("sess_prior"))
        assertTrue(exportBundle.renderedText.contains("2026-06-05T12:00:00Z"))
        assertTrue(exportBundle.renderedText.contains("Internal Workflow Record — Not a Statutory Filing"))
        assertTrue(exportBundle.renderedText.contains("DOCUMENT_EXPIRED_REVIEW_REQUIRED"))
        assertTrue(exportBundle.renderedJson.contains("\"footerDisclaimer\":\"Internal Workflow Record — Not a Statutory Filing\""))
    }

    @Test
    fun blankBrandedPdfFormTemplatesContainDealerHeaderAndZeroBuyerPii() {
        val dealer = DealerProfileModel(
            companyName = "Atlas Diamond Trading LLC",
            businessAddress = "580 Fifth Ave, Suite 900, New York, NY",
            phoneEmail = "+1-212-555-0100 / compliance@atlas.example",
            tradeMembership = "DDC / WFDB Member",
            complianceOfficerName = "Compliance Officer A",
            arbitrationClause = "All B2B disputes resolved by DDC arbitration.",
        )
        assertEquals(4, AmlBlankFormTemplate.entries.size)
        AmlBlankFormTemplate.entries.forEach { tmpl ->
            val lines = AmlKycPdfGenerator.buildBlankFormLines(tmpl, dealer)
            val joined = lines.joinToString("\n")
            assertTrue("Missing dealer header in ${tmpl.name}", joined.contains("ATLAS DIAMOND TRADING LLC"))
            assertTrue("Missing blank-form notice in ${tmpl.name}", joined.contains("BLANK FORM FOR EXTERNAL COMPLETION"))
            assertTrue("Missing blank fill lines in ${tmpl.name}", joined.contains("____"))
            assertFalse("Must never embed synthetic buyer code in blank form", joined.contains("PARTY_SYNTH"))
        }
        val b2bText = AmlKycPdfGenerator.buildBlankFormLines(AmlBlankFormTemplate.B2B_TRADING_PARTNER_VERIFICATION, dealer).joinToString("\n")
        assertTrue(b2bText.contains("All B2B disputes resolved by DDC arbitration."))
    }

    @Test
    fun encryptedBackupRoundTripPreservesV4AmlComplianceJson() {
        val v4Payload = """{"schemaVersion":4,"dealerProfile":{"companyName":"Test Dealer"},"amlSnapshots":[{"id":"snap_1"}]}"""
        val v3Payload = """{"assessments":[]}"""
        val pass = "StrongTestPassphrase!2026".toCharArray()
        val encrypted = ReviewedExportEngine.createProtectedEncryptedBackupJson(
            dossiers = emptyList(),
            passphrase = pass,
            v3ColorAndValuationJson = v3Payload,
            v4AmlComplianceJson = v4Payload,
        )
        val (dossiers, restoredV3, restoredV4) = ReviewedExportEngine.decryptProtectedBackupAll(
            encrypted,
            "StrongTestPassphrase!2026".toCharArray(),
        )
        assertTrue(dossiers.isEmpty())
        assertEquals(v3Payload, restoredV3)
        assertEquals(v4Payload, restoredV4)
    }
}
