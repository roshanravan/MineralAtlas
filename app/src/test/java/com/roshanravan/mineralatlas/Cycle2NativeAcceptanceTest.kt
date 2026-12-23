package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.cycle2.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Native JUnit 4 Acceptance & Adversarial Regression Suite for Cycle II (Tracks 8-11)
 * integrated into the isolated MineralAtlas v1.5.0 (Build 57) Android candidate.
 *
 * Covers:
 * - Gaps 1-6 final hardening assertions across all 4 engines & transactional repositories
 * - Feature gate enforcement (all unaccepted regulatory/scientific rule flags disabled)
 * - UniversalSearchEngine, FeatureRegistry, HelpRegistry, and Toolkit wiring parity
 */
class Cycle2NativeAcceptanceTest {

    private val kycFullSession = AuthenticatedSession(
        "owner_01",
        "biometric_local",
        true,
        false,
        setOf(SessionScope.KYC_READ, SessionScope.KYC_WRITE, SessionScope.KYC_EXPORT),
    )
    private val creditOnlySession = AuthenticatedSession(
        "clerk_02",
        "pin_local",
        true,
        false,
        setOf(SessionScope.CREDIT_READ, SessionScope.CREDIT_WRITE),
    )
    private val invalidSession = AuthenticatedSession("anon", "none", false)
    private val expiredSession = AuthenticatedSession(
        "owner_01",
        "biometric_local",
        true,
        true,
        setOf(SessionScope.KYC_READ, SessionScope.KYC_WRITE),
    )

    @Test
    fun featureGateConfigKeepsUnacceptedScientificAndRegulatoryRulesDisabled() {
        assertFalse(Cycle2FeatureGateConfig.UNVERIFIED_STATUTORY_THRESHOLDS_ENABLED)
        assertFalse(Cycle2FeatureGateConfig.AUTOMATED_COMPLIANCE_DECISIONS_ENABLED)
        assertFalse(Cycle2FeatureGateConfig.FIXED_SCIENTIFIC_LAB_TOLERANCES_ENABLED)
        assertTrue(Cycle2FeatureGateConfig.SYNTHETIC_CANDIDATE_MODE)
    }

    @Test
    fun cycle2ToolsAreRegisteredSearchableAndHaveCompleteHelpCoverage() {
        val ids = listOf(
            "lab.trade_credit",
            "lab.brokerage_contract",
            "lab.aml_kyc_companion",
            "lab.multi_lab_comparator",
        )
        ids.forEach { fid ->
            assertNotNull("Missing FeatureRegistry entry for $fid", FeatureRegistry.byId[fid])
            assertNotNull("Missing HelpRegistry entry for $fid", HelpRegistry.forFeatureId(fid))
        }
        assertTrue(HelpCoverageAuditor.audit().isComplete)
        assertEquals(64, HelpRegistry.latestWhatsNew.versionCode)
        assertEquals("1.8.2", HelpRegistry.latestWhatsNew.versionName)
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 63 && it.versionName == "1.8.1" })
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 62 && it.versionName == "1.8.0" })
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 61 && it.versionName == "1.7.2" })
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 60 && it.versionName == "1.7.1" })
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 59 && it.versionName == "1.7.0" })
        assertTrue(HelpRegistry.whatsNewReleases.any { it.versionCode == 57 && it.versionName == "1.5.0" })
        assertEquals(100, FeatureRegistry.allFeatures.size)

        // Verify UniversalSearchEngine finds each Cycle II tool offline
        assertEquals("lab.trade_credit", UniversalSearchEngine.searchFeatures("trade credit counterparty exposure", true).first().feature.id)
        assertEquals("lab.brokerage_contract", UniversalSearchEngine.searchFeatures("brokerage commission split", true).first().feature.id)
        assertEquals("lab.aml_kyc_companion", UniversalSearchEngine.searchFeatures("aml kyc checklist", true).first().feature.id)
        assertEquals("lab.multi_lab_comparator", UniversalSearchEngine.searchFeatures("compare two lab reports", true).first().feature.id)
    }

    @Test
    fun checkedArithmeticAndSeparateCurrencyTotals() {
        assertThrows(ArithmeticException::class.java) { CheckedMoneyMath.addExact(Long.MAX_VALUE, 1L) }
        assertThrows(ArithmeticException::class.java) { CheckedMoneyMath.subtractExact(Long.MIN_VALUE, 1L) }
        assertThrows(ArithmeticException::class.java) { CheckedMoneyMath.multiplyExact(Long.MAX_VALUE, 2L) }

        assertEquals("USD 12.34", CurrencySpec.USD.formatMinor(1234L))
        assertEquals("JPY 5000", CurrencySpec.JPY.formatMinor(5000L))
        assertEquals("BHD 1.250", CurrencySpec.BHD.formatMinor(1250L))
        assertEquals("-USD 25.00", CurrencySpec.USD.formatMinor(-2500L))

        val eUsd = CreditExposureRecord("mc_u", "p_mc", null, ExposureKind.INVOICE, null, 100_00L, CurrencySpec.USD, "2026-12-01", "2026-12-31")
        val eJpy = CreditExposureRecord("mc_j", "p_mc", null, ExposureKind.INVOICE, null, 50_000L, CurrencySpec.JPY, "2026-12-01", "2026-12-31")
        val totals = TradeCreditEngine.evaluateSeparateCurrencyTotals(listOf(eUsd, eJpy), "2026-12-20")
        assertEquals(100_00L, totals.totalFor(CurrencySpec.USD))
        assertEquals(50_000L, totals.totalFor(CurrencySpec.JPY))
    }

    @Test
    fun gap3AndGap6TradeCreditHistoricalAsOfPartialConversionAndPaidGuard() {
        val repo = TransactionalInMemoryCycle2Repositories()

        // Historical as-of excludes future invoices & future payments
        val profHist = CreditProfile("p_hist", "Synthetic Party", 5_000_00L, CurrencySpec.USD, 30)
        val e1 = CreditExposureRecord(
            "eh1", "p_hist", principalMinor = 2_000_00L, currency = CurrencySpec.USD,
            issuedDateIso = "2026-10-01", dueDateIso = "2026-10-31",
            payments = listOf(CreditPaymentRecord("ph1", "eh1", 500_00L, CurrencySpec.USD, "2026-11-15")),
        )
        val e2 = CreditExposureRecord(
            "eh2", "p_hist", principalMinor = 1_500_00L, currency = CurrencySpec.USD,
            issuedDateIso = "2026-12-01", dueDateIso = "2026-12-31",
        )
        assertEquals(2_000_00L, TradeCreditEngine.evaluatePartyExposure(profHist, listOf(e1, e2), "2026-11-05").totalKnownOutstandingMinor)
        val dec20 = TradeCreditEngine.evaluatePartyExposure(profHist, listOf(e1, e2), "2026-12-20")
        assertEquals(3_000_00L, dec20.totalKnownOutstandingMinor)
        assertEquals(50L, dec20.maxDaysPastDue)

        // Unknown values stay unknown (never coerced to zero)
        val pUnk = CreditProfile("p_unk", "Unknowns", null, CurrencySpec.USD, null)
        val eu = CreditExposureRecord("eu1", "p_unk", principalMinor = null, currency = CurrencySpec.USD, issuedDateIso = "2026-12-01", dueDateIso = null)
        val evalUnk = TradeCreditEngine.evaluatePartyExposure(pUnk, listOf(eu), "2026-12-20")
        assertNull(evalUnk.creditLimitMinor)
        assertEquals(1, evalUnk.unknownPrincipalCount)
        assertEquals(OperationalRiskBand.INCOMPLETE_DATA, evalUnk.riskBand)

        // GAP 3: Cannot construct PAID with unpaid balance, cannot mark PAID prematurely, cannot delete with payments
        assertThrows(IllegalArgumentException::class.java) {
            CreditExposureRecord(
                "e_bad", "p_fl", principalMinor = 1_000_00L, currency = CurrencySpec.USD,
                issuedDateIso = "2026-12-01", dueDateIso = "2026-12-31", status = ExposureStatus.PAID,
            )
        }
        val exp = CreditExposureRecord("e_fl", "p_fl", principalMinor = 1_000_00L, currency = CurrencySpec.USD, issuedDateIso = "2026-12-01", dueDateIso = "2026-12-31")
        repo.recordExposure(exp)
        val p1 = repo.recordPayment(CreditPaymentRecord("pf1", "e_fl", 600_00L, CurrencySpec.USD, "2026-12-10"), expectedVersion = 1L, operationId = "op_pf1")
        assertThrows(IllegalArgumentException::class.java) {
            TradeCreditEngine.transitionStatus(p1, ExposureStatus.PAID, expectedVersion = 2L)
        }
        assertThrows(IllegalArgumentException::class.java) { repo.deleteExposure("e_fl") }
        assertThrows(IllegalArgumentException::class.java) { repo.updateExposurePrincipal("e_fl", 599_99L, expectedVersion = 2L) }
        val p2 = repo.recordPayment(CreditPaymentRecord("pf2", "e_fl", 400_00L, CurrencySpec.USD, "2026-12-12"), expectedVersion = 2L, operationId = "op_pf2")
        assertEquals(ExposureStatus.PAID, p2.status)

        // GAP 6: Partial & full memo-to-invoice conversions reconstruct exact historical exposure without double-counting
        val profPart = CreditProfile("p_part", "Partial Memo Party", 5_000_00L, CurrencySpec.USD, 30)
        val memo = CreditExposureRecord("m_part", "p_part", "tr_p", ExposureKind.MEMO, null, 2_000_00L, CurrencySpec.USD, "2026-12-01", null)
        repo.recordExposure(memo)

        assertThrows(InterruptedTransactionException::class.java) {
            repo.convertMemoToInvoiceAtomic(
                "m_part", "inv_p1", "2026-12-05", "2027-01-04", "op_mp1",
                expectedMemoVersion = 1L, convertPrincipalMinor = 600_00L, injectInterruptionAfterMemoUpdate = true,
            )
        }
        assertEquals(ExposureStatus.MEMO_OPEN, repo.getExposure("m_part")?.status)

        val c1 = repo.convertMemoToInvoiceAtomic("m_part", "inv_p1", "2026-12-05", "2027-01-04", "op_mp1", expectedMemoVersion = 1L, convertPrincipalMinor = 600_00L)
        assertEquals(ExposureStatus.MEMO_PARTIALLY_CONVERTED, c1.updatedMemo.status)
        assertEquals(600_00L, c1.createdInvoice.principalMinor)

        assertThrows(IllegalArgumentException::class.java) {
            repo.convertMemoToInvoiceAtomic("m_part", "inv_over", "2026-12-10", "2027-01-09", "op_over", expectedMemoVersion = 2L, convertPrincipalMinor = 1_400_01L)
        }
        val c2 = repo.convertMemoToInvoiceAtomic("m_part", "inv_p2", "2026-12-10", "2027-01-09", "op_mp2", expectedMemoVersion = 2L, convertPrincipalMinor = 1_400_00L)
        assertEquals(ExposureStatus.CONVERTED_TO_INVOICE, c2.updatedMemo.status)

        val list = repo.listExposures("p_part")
        assertEquals(2_000_00L, TradeCreditEngine.evaluatePartyExposure(profPart, list, "2026-12-03").totalKnownOutstandingMinor)
        assertEquals(2_000_00L, TradeCreditEngine.evaluatePartyExposure(profPart, list, "2026-12-07").totalKnownOutstandingMinor)
        assertEquals(2_000_00L, TradeCreditEngine.evaluatePartyExposure(profPart, list, "2026-12-15").totalKnownOutstandingMinor)
        assertThrows(IllegalArgumentException::class.java) { repo.deleteExposure("m_part") }
    }

    @Test
    fun gap1AndGap5BrokerageTwoCentSplitTiersAndSettlementGuards() {
        val twoCentSplits = listOf(
            BrokerSplitShare("b1", "B1", 3000),
            BrokerSplitShare("b2", "B2", 3000),
            BrokerSplitShare("b3", "B3", 3000),
            BrokerSplitShare("b4", "B4", 1000),
        )
        val payouts = BrokerageContractEngine.allocateCommissionLargestRemainder(2L, twoCentSplits)
        assertEquals(listOf(1L, 1L, 0L, 0L), payouts.map { it.amountMinor })
        assertEquals(2L, CheckedMoneyMath.sumExact(payouts.map { it.amountMinor }))

        val brackets = listOf(CommissionTierBracket(10_000_00L, 1000), CommissionTierBracket(null, 500))
        assertEquals(1_500_00L, BrokerageContractEngine.computeCommissionMinor(20_000_00L, CommissionSchedule.Progressive(brackets)))
        assertEquals(1_000_00L, BrokerageContractEngine.computeCommissionMinor(20_000_00L, CommissionSchedule.WholeAmount(brackets)))

        val repo = TransactionalInMemoryCycle2Repositories()
        val validSplits = listOf(BrokerSplitShare("bk1", "Lead", 6000), BrokerSplitShare("bk2", "Co-Broker Secret", 4000))
        val evFull = SettlementEvidenceRecord("ev_f", "wire", "W-1", 1_000L, CurrencySpec.USD, "2026-12-20")
        val evHalf = SettlementEvidenceRecord("ev_h", "wire", "W-H", 500L, CurrencySpec.USD, "2026-12-20")

        // GAP 1: Direct INSERT into SETTLED strictly blocked
        assertThrows(IllegalArgumentException::class.java) {
            repo.saveDeal(
                BrokerageDealInput(
                    dealId = "d_ins_set", itemTitle = "Item", dealType = DealType.BROKERAGE_MANDATE,
                    sellerPartyId = "s1", sellerLabel = "S1", buyerPartyId = "b1", buyerLabel = "B1",
                    grossMinor = 10_000L, currency = CurrencySpec.USD, schedule = CommissionSchedule.Flat(1000),
                    commissionPayer = CommissionPayer.SELLER, splits = validSplits,
                    status = DealStatus.SETTLED, settlementEvidence = listOf(evFull),
                ),
            )
        }

        val deal = BrokerageDealInput(
            dealId = "d_rec", itemTitle = "Deficit Deal", dealType = DealType.BROKERAGE_MANDATE,
            sellerPartyId = "s1", sellerLabel = "S1", buyerPartyId = "b1", buyerLabel = "B1",
            grossMinor = 10_000L, currency = CurrencySpec.USD, schedule = CommissionSchedule.Flat(1000),
            commissionPayer = CommissionPayer.SELLER, sellerExpensesMinor = 12_000L, splits = validSplits,
        )
        repo.saveDeal(deal)
        assertThrows(IllegalArgumentException::class.java) {
            repo.settleDealAtomic("d_rec", listOf(evHalf), expectedVersion = 1L, operationId = "op_set_bad")
        }
        val (settled, calc) = repo.settleDealAtomic(
            "d_rec",
            listOf(evHalf, evHalf.copy(id = "ev_h2")),
            expectedVersion = 1L,
            operationId = "op_set_ok",
        )
        assertEquals(DealStatus.SETTLED, settled.status)
        assertEquals(-3_000L, calc.sellerNetProceedsMinor)
        assertTrue(calc.sellerHasDeficitBalance)
        assertThrows(IllegalArgumentException::class.java) { repo.saveDeal(settled.copy(grossMinor = 999L), expectedVersion = 2L) }
        assertThrows(IllegalArgumentException::class.java) { repo.deleteDeal("d_rec") }
    }

    @Test
    fun gap2Gap4AndGap6AmlKycZeroFreeTextScopedAuthAndConservativeReview() {
        val repo = TransactionalInMemoryCycle2Repositories()
        repo.registerEncryptedVaultKey("vault:kyc_party_001")
        repo.registerEncryptedVaultKey("vault:ev_id_doc_001")
        val verifiedItem = KycChecklistEntry(
            KycItemCode.ID_VERIFY, setOf(EntityKind.BUSINESS),
            ChecklistItemState.DOCUMENTED, EvidenceVerificationState.VERIFIED_BY_USER,
            evidenceVaultRef = "vault:ev_id_doc_001", evidenceExpiresOnIso = "2027-12-01",
        )

        // GAP 4: Arbitrary free text rejected in unprotected code tokens
        assertThrows(SecurityException::class.java) {
            KycDossierModel("k_ft", "p_k", "PARTY_001", "John Doe passport 998877", EntityKind.BUSINESS, KycDossierStatus.INCOMPLETE, "vault:kyc_party_001", "2027-06-01", listOf(verifiedItem))
        }
        // GAP 2: Direct INSERT into USER_REVIEWED strictly blocked
        assertThrows(IllegalArgumentException::class.java) {
            repo.saveDossier(
                kycFullSession,
                KycDossierModel("k_rev", "p_k1", "PARTY_001", "GENERIC_INTL", EntityKind.BUSINESS, KycDossierStatus.USER_REVIEWED, "vault:kyc_party_001", "2027-06-01", listOf(verifiedItem)),
            )
        }
        // Empty checklist cannot transition to USER_REVIEWED
        val emptyD = KycDossierModel("k_emp", "p_k1", "PARTY_001", "GENERIC_INTL", EntityKind.BUSINESS, KycDossierStatus.INCOMPLETE, "vault:kyc_party_001", "2027-06-01", emptyList())
        repo.saveDossier(kycFullSession, emptyD)
        assertThrows(IllegalArgumentException::class.java) {
            repo.markDossierReviewed(kycFullSession, "p_k1", "2026-12-20", expectedVersion = 1L)
        }
        // Add verified vault-backed item -> markDossierReviewed succeeds
        repo.saveDossier(kycFullSession, emptyD.copy(checklist = listOf(verifiedItem)), expectedVersion = 1L)
        val reviewed = repo.markDossierReviewed(kycFullSession, "p_k1", "2026-12-20", expectedVersion = 2L)
        assertEquals(KycDossierStatus.USER_REVIEWED, reviewed.status)

        // GAP 6: Session scope enforcement
        assertThrows(SecurityException::class.java) { repo.getDossier(invalidSession, "p_k1") }
        assertThrows(SecurityException::class.java) { repo.getDossier(expiredSession, "p_k1") }
        assertThrows(SecurityException::class.java) { repo.getDossier(creditOnlySession, "p_k1") }

        val d = repo.getDossier(kycFullSession, "p_k1")!!
        val eval = AmlKycCompanionEngine.evaluateTransactionReview(
            AmlAdvisoryCheckInput(kycFullSession, d, 1_500_00L, CurrencySpec.USD, 1_000_00L, PaymentRail.CASH_OR_EQUIVALENT, true, "2026-12-20"),
            repo,
        )
        assertThrows(SecurityException::class.java) {
            AmlKycCompanionEngine.renderRedactedAuditSummary(creditOnlySession, d.id, eval)
        }
        val summary = AmlKycCompanionEngine.renderRedactedAuditSummary(kycFullSession, d.id, eval)
        assertTrue(summary.contains("USER_THRESHOLD_MET") && !summary.contains("vault:kyc_party_001"))
    }

    @Test
    fun gap5MultiLabComparatorVerbatimStatesUserParametersAndDeleteGuard() {
        val repo = TransactionalInMemoryCycle2Repositories()
        val r1 = StructuredLabReportInput(
            "rep_1", "item_A", "comp_1", ReportCompositeIdentity("Synthetic Lab Alpha", "1001", 1, ReportKind.ORIGINAL),
            "2026-09-01", ReportMaterialClass.COLORED_STONE, 2.500, listOf(8.10, 6.90, 4.70),
            speciesVariety = LabObservation("Natural Ruby", ObservationState.OBSERVED),
            colorCall = LabObservation("Vivid Red", ObservationState.OPINION),
            treatmentCall = LabObservation("No indications of heating", ObservationState.NEGATIVE_FINDING),
            originOpinion = LabObservation("Region X", ObservationState.OPINION),
        )
        val r2 = StructuredLabReportInput(
            "rep_2", "item_A", "comp_1", ReportCompositeIdentity("Synthetic Lab Beta", "2002", 1, ReportKind.SUPPLEMENT, "rep_1"),
            "2026-11-15", ReportMaterialClass.COLORED_STONE, 2.540, listOf(8.12, 6.91, 4.75),
            speciesVariety = LabObservation("Natural Ruby", ObservationState.OBSERVED),
            colorCall = LabObservation("Pigeon's Blood Red", ObservationState.OPINION),
            treatmentCall = LabObservation("Heated (minor residues)", ObservationState.OBSERVED),
            originOpinion = LabObservation("Region Y", ObservationState.OPINION),
            clarityCall = LabObservation("", ObservationState.NOT_EXAMINED),
        )
        repo.saveStructuredReport(r1)
        repo.saveStructuredReport(r2)
        val cmp = MultiLabComparatorEngine.compareFromRepository(
            repo, "item_A", "comp_1", listOf("rep_1", "rep_2"),
            ComparisonParameters(0.02, 0.10, "User bench tolerance"),
        )
        repo.appendComparisonSession("sess_1", cmp)
        assertEquals(ComparisonFindingStatus.EXCEEDS_USER_PARAMETER, cmp.fieldComparisons.first { it.fieldName == "Carat Weight" }.status)
        assertEquals(ComparisonFindingStatus.CONFLICT_REVIEW_REQUIRED, cmp.fieldComparisons.first { it.fieldName == "Treatment / Enhancement" }.status)
        assertEquals(ComparisonFindingStatus.INCOMPLETE_OR_NON_COMPARABLE, cmp.fieldComparisons.first { it.fieldName == "Clarity Call" }.status)
        assertThrows(IllegalArgumentException::class.java) { repo.deleteStructuredReport("rep_1") }
    }

    @Test
    fun encryptedBackupExportRejectsWrongPassphraseAndRecoversExactDossierRecord() {
        val original = ExaminationDossier(
            id = "exam_backup_rec_01",
            inventoryRef = "SKU-RECOVERY-99",
            itemTitle = "Platinum 2.45 ct Unheated Sapphire Solitaire",
            objectCategory = "Ring",
            examinerName = "F. Roshanravan",
            clientOrLotRef = "LOT-SYNTH-42",
            identificationSummary = "Natural unheated blue sapphire; Pt950 mounting",
            generalNotes = "Verified round-trip recovery payload",
        )
        val passphrase = "MineralAtlas2026!Secure".toCharArray()
        val encryptedJson = ReviewedExportEngine.createProtectedEncryptedBackupJson(listOf(original), passphrase)

        // Ciphertext envelope must NOT expose plaintext title, SKU, or notes
        assertTrue(encryptedJson.contains("mineralatlas_protected_backup_v1"))
        assertTrue(encryptedJson.contains("AES-256-GCM"))
        assertFalse(encryptedJson.contains("Platinum 2.45 ct Unheated Sapphire Solitaire"))
        assertFalse(encryptedJson.contains("SKU-RECOVERY-99"))
        assertFalse(encryptedJson.contains("Verified round-trip recovery payload"))

        // Wrong passphrase MUST fail authenticated GCM decryption
        assertThrows(Exception::class.java) {
            ReviewedExportEngine.decryptProtectedBackupJson(encryptedJson, "WrongPassphrase999".toCharArray())
        }

        // Correct passphrase recovers the exact dossier record intact
        val recovered = ReviewedExportEngine.decryptProtectedBackupJson(encryptedJson, passphrase)
        assertEquals(1, recovered.size)
        val rec = recovered.first()
        assertEquals(original.id, rec.id)
        assertEquals(original.inventoryRef, rec.inventoryRef)
        assertEquals(original.itemTitle, rec.itemTitle)
        assertEquals(original.examinerName, rec.examinerName)
        assertEquals(original.identificationSummary, rec.identificationSummary)
        assertEquals(original.generalNotes, rec.generalNotes)
    }
}
