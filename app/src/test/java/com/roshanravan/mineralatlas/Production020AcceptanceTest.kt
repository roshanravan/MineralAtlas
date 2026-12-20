package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Native JVM JUnit acceptance test suite closing ALL Production020 & QA017C release gates:
 * - Production019D lossless migration contract (strict JSON, unknown fields, 150+ records, media audit)
 * - Production019E ProfessionalValidation (all 15 cases + extended adapters)
 * - Production019F DealerLedger (all 8 cases + exact minor-unit settlement & rounding)
 * - QA017C gates: C03, C04, C06, C08, C10, C11, C12
 * - AES-256-GCM confidential vault & PBKDF2 protected backup round-trip & tamper detection
 * - Track A (Opal Lab), Track B (Advanced Spectroscopy), Track C (Trade Disclosure),
 *   Track G (Clean-room taxonomy), HelpCoverageAuditor & UniversalSearch integration.
 *
 * Uses strictly fictitious test records only.
 */
class Production020AcceptanceTest {

    // -------------------------------------------------------------------------
    // Production019E (15 cases) + C03, C04, C06, C08, C10, C11, C12
    // -------------------------------------------------------------------------
    @Test
    fun qa017c_C11_modalitySpecificSpectralAxesAndLocalParser() {
        // Production019E assertions
        assertFalse(ProfessionalValidation.spectralPoint(ProfessionalValidation.Axis.WAVELENGTH_NM, -1.0, 2.0))
        assertTrue(ProfessionalValidation.spectralPoint(ProfessionalValidation.Axis.RAMAN_SHIFT_CM, -1.0, 2.0))
        assertFalse(ProfessionalValidation.spectralPoint(ProfessionalValidation.Axis.RAMAN_SHIFT_CM, 1.0, Double.NaN))
        assertFalse(ProfessionalValidation.spectralPoint(ProfessionalValidation.Axis.TWO_THETA_DEG, 185.0, 10.0))
        assertTrue(ProfessionalValidation.spectralPoint(ProfessionalValidation.Axis.TWO_THETA_DEG, 43.9, 100.0))

        // Local parser accepts anti-Stokes Raman shifts, rejects negative wavelength, finds local maxima
        val ramanParsed = AdvancedSpectroscopyEngine.parseLocalSpectrum(
            AdvancedSpectroscopyEngine.syntheticDemoData(SpectroscopyModality.RAMAN),
            SpectroscopyModality.RAMAN,
        )
        assertTrue(ramanParsed.points.any { it.x < 0.0 })
        assertEquals(0, ramanParsed.rejectedLineCount)
        assertTrue(ramanParsed.localMaxima.any { it.x == 1332.0 })

        val badUv = AdvancedSpectroscopyEngine.parseLocalSpectrum("-250, 0.5\n500, 0.8\nNaN, 0.2", SpectroscopyModality.UV_VIS_NIR)
        assertEquals(1, badUv.points.size)
        assertEquals(2, badUv.rejectedLineCount)

        // Compressed JCAMP-DX explicitly rejected with clear reason
        val jcamp = AdvancedSpectroscopyEngine.parseLocalSpectrum("##JCAMP-DX=5.0\n##DATA TABLE=(X++(Y..Y)) SQZ", SpectroscopyModality.FTIR)
        assertTrue(jcamp.points.isEmpty())
        assertTrue(jcamp.rejectionReasons.first().contains("Compressed JCAMP-DX"))
    }

    @Test
    fun qa017c_C12_opalPlayOfColorVsMatrixPatternAndConflicts() {
        assertTrue(ProfessionalValidation.opalConflict(true, "Harlequin"))
        assertFalse(ProfessionalValidation.opalConflict(true, null))
        assertFalse(ProfessionalValidation.opalConflict(true, "Unknown"))

        // Play-of-color Absent + Harlequin -> blocking error
        val bad = OpalLabEngine.evaluate(OpalObservationInput(playOfColor = "Absent", pocPattern = "Harlequin"))
        assertFalse(bad.isValid)
        assertTrue(bad.blockingErrors.any { it.contains("C12") })

        // Play-of-color Absent + Matrix/Body pattern ONLY -> valid!
        val matrixOk = OpalLabEngine.evaluate(
            OpalObservationInput(
                structure = "Opal-CT",
                construction = "Matrix",
                playOfColor = "Absent",
                pocPattern = "Unknown",
                matrixPattern = "Dendritic inclusions",
                hydrophane = "Suspected",
            ),
        )
        assertTrue(matrixOk.isValid)
        assertTrue(matrixOk.scientificWarnings.any { it.contains("CONF-OP-005") })

        // Brightness value without scale -> blocking error (CONF-OP-001)
        val missingScale = OpalLabEngine.evaluate(OpalObservationInput(brightnessScale = "Unknown", brightnessValue = "4"))
        assertFalse(missingScale.isValid)
    }

    @Test
    fun qa017c_C08_tradeDisclosureContradictionsAndFtcRules() {
        assertTrue(ProfessionalValidation.treatmentConflict("Natural untreated ruby 2.10 ct", true))
        assertFalse(ProfessionalValidation.treatmentConflict("Heat-treated ruby 2.10 ct", true))

        val res = TradeDisclosureEngine.evaluate(
            DisclosureCheckInput(
                description = "Untreated solid 18K gold ring with faux emerald, smoky topaz, and Majorca cultured pearl",
                treated = true,
                treatmentPermanent = false,
                specialCareRequired = true,
                imitationPearl = true,
                hollowPreciousMetal = true,
                rhodiumPlated = true,
                vermeilClaim = true,
            ),
        )
        assertTrue(res.hasBlockingConflict)
        val ruleIds = res.findings.map { it.ruleId }.toSet()
        assertTrue("C08" in ruleIds)
        assertTrue("T1" in ruleIds)
        assertTrue("T2" in ruleIds)
        assertTrue("G2" in ruleIds) // faux alone
        assertTrue("P1" in ruleIds) // imitation pearl called cultured
        assertTrue("M1" in ruleIds) // hollow gold called solid
        assertTrue("M2" in ruleIds) // rhodium layer
        assertTrue("M3" in ruleIds) // vermeil verification
        assertTrue(res.misnomerHits.any { it.first == "smoky topaz" })
    }

    @Test
    fun qa017c_C10_and_production019F_dealerLedgerAndSettlements() {
        // Production019E C10 stock checks
        val stock = ProfessionalValidation.Stock(15, 18400, true)
        val committed = ProfessionalValidation.Allocation(6, 7250)
        assertFalse(ProfessionalValidation.canAllocate(stock, committed, ProfessionalValidation.Allocation(9, 11151)))
        assertTrue(ProfessionalValidation.canAllocate(stock, committed, ProfessionalValidation.Allocation(9, 11150)))
        assertFalse(ProfessionalValidation.canAllocate(stock, committed, ProfessionalValidation.Allocation(10, 11150)))
        assertFalse(ProfessionalValidation.canAllocate(stock.copy(weightMilliCt = null), committed, ProfessionalValidation.Allocation(9, 11150)))

        // Production019F all 8 DealerLedger tests
        val initial = DealerLedger.Line(DealerLedger.Parcel(15, 18400), true)
        val sale = DealerLedger.Disposition("S", DealerLedger.Kind.SALE, DealerLedger.Parcel(6, 7250), salePriceMinor = 500_000L)
        val sold = DealerLedger.apply(initial, sale)
        assertEquals(DealerLedger.Parcel(9, 11150), DealerLedger.remaining(sold))
        assertEquals(sold, DealerLedger.apply(sold, sale)) // idempotence
        val closed = DealerLedger.apply(sold, DealerLedger.Disposition("R", DealerLedger.Kind.RETURN, DealerLedger.Parcel(9, 11150)))
        assertEquals(DealerLedger.Parcel(0, 0), DealerLedger.remaining(closed))
        assertTrue(DealerLedger.isFullyReconciled(closed))

        assertTrue(runCatching { DealerLedger.apply(initial.copy(saleAuthorized = false), sale) }.isFailure)
        assertTrue(runCatching { DealerLedger.apply(initial, DealerLedger.Disposition("X", DealerLedger.Kind.RETURN, DealerLedger.Parcel(2, 19000))) }.isFailure)
        assertTrue(runCatching { DealerLedger.apply(initial, DealerLedger.Disposition("X", DealerLedger.Kind.RETURN, DealerLedger.Parcel(2, 18400))) }.isFailure)
        assertTrue(runCatching { DealerLedger.apply(initial, DealerLedger.Disposition("X", DealerLedger.Kind.RETURN, DealerLedger.Parcel(15, 18000))) }.isFailure)
        assertTrue(runCatching { DealerLedger.apply(sold, sale.copy(parcel = DealerLedger.Parcel(1, 1000))) }.isFailure)

        // Exact integer minor-unit commission & settlement rounding
        assertEquals(75_000L, DealerLedger.computeCommissionMinor(500_000L, 1500))
        val sum = DealerLedger.summarizeSettlement(
            grossSalesMinor = 500_000L,
            commissionBp = 1500,
            entries = listOf(
                DealerLedger.SettlementEntry("e1", "t1", DealerLedger.SettlementKind.EXPENSE, 5_000L, "USD", "2026-12-20"),
                DealerLedger.SettlementEntry("e2", "t1", DealerLedger.SettlementKind.PAYMENT, 200_000L, "USD", "2026-12-20"),
            ),
            currency = "USD",
        )
        assertEquals(420_000L, sum.netProceedsDueMinor)
        assertEquals(220_000L, sum.balanceRemainingMinor)
    }

    @Test
    fun qa017c_C04_and_C06_reviewedExportsPreventNestedAndConfidentialLeakage() {
        assertTrue(ProfessionalValidation.reviewedExport(emptyMap()).isEmpty())
        assertEquals(
            mapOf("material" to "ruby"),
            ProfessionalValidation.reviewedExport(mapOf(ProfessionalValidation.ExportField.MATERIAL to "ruby")),
        )

        val confidentialDossier = ExaminationDossier(
            id = "exam_priv_1",
            inventoryRef = "SECRET-SKU-999",
            itemTitle = "Fictitious Cushion Sapphire Ring",
            clientOrLotRef = "CONFIDENTIAL-CLIENT-XYZ",
            gemstones = listOf(
                ExamGemstoneComponent(
                    id = "g1",
                    speciesVariety = "Blue Sapphire",
                    weightPerStoneCt = 2.5,
                    unitCostPerCt = 9999.0,
                    notes = "SECRET_STONE_NOTE_DO_NOT_LEAK",
                ),
            ),
            provenance = ExamProvenanceRecord(
                acquisitionSource = "SECRET_SUPPLIER_ABC",
                provenanceNotes = "SECRET_PROVENANCE_NOTE",
            ),
            worksheet = ExamWorksheetInputs(
                currencyCode = "USD",
                laborBenchCost = 1234.0,
                markupPercent = 45.0,
                worksheetNotes = "SECRET_MARGIN_NOTE",
            ),
            generalNotes = "SECRET_GENERAL_NOTE",
        )

        // Inject nested map attempting C04 bypass into extraRawFields
        val nestedAttack = mapOf<String, Any?>(
            "item_title" to mapOf("nested" to "LEAKED_NESTED_OBJECT"),
            "secret_nested" to listOf("LEAK"),
        )
        val clientOut = ReviewedExportEngine.buildExport(
            dossier = confidentialDossier,
            selection = ReviewedExportSelection(profile = ProfessionalValidation.ExportProfile.ClientExamination),
            extraRawFields = nestedAttack,
        )
        // Verify ZERO confidentiality leakage in both text and JSON
        listOf(
            "SECRET-SKU-999",
            "CONFIDENTIAL-CLIENT-XYZ",
            "9999",
            "SECRET_STONE_NOTE_DO_NOT_LEAK",
            "SECRET_SUPPLIER_ABC",
            "SECRET_PROVENANCE_NOTE",
            "1234",
            "SECRET_MARGIN_NOTE",
            "SECRET_GENERAL_NOTE",
            "LEAKED_NESTED_OBJECT",
        ).forEach { secret ->
            assertFalse("Client text leaked: $secret", clientOut.renderedText.contains(secret))
            assertFalse("Client JSON leaked: $secret", clientOut.renderedJson.contains(secret))
        }

        // Explicit user-reviewed free text IS emitted when provided
        val reviewedOut = ReviewedExportEngine.buildExport(
            dossier = confidentialDossier,
            selection = ReviewedExportSelection(
                profile = ProfessionalValidation.ExportProfile.ClientExamination,
                reviewedFreeText = mapOf(ProfessionalValidation.ExportField.OBSERVATIONS to "Approved client observation."),
            ),
        )
        assertTrue(reviewedOut.renderedText.contains("Approved client observation."))
        assertFalse(reviewedOut.renderedText.contains("SECRET_GENERAL_NOTE"))
    }

    @Test
    fun qa017c_C03_calculationTransfersIdempotentAndStrict() {
        val calc = ProfessionalValidation.Calculation("E", "I", "C", "weight-v1", 2.5)
        val appended = ProfessionalValidation.appendEstimate(emptyList(), calc, "I", setOf("C"))
        assertEquals(listOf(calc), appended)
        assertEquals(appended, ProfessionalValidation.appendEstimate(appended, calc, "I", setOf("C")))
        assertTrue(runCatching { ProfessionalValidation.appendEstimate(appended, calc.copy(valueCt = 3.0), "I", setOf("C")) }.isFailure)

        val ev = CalculationTransferAdapter.weightEstimateEvent(
            itemId = "item_1",
            componentId = "comp_1",
            shapeName = "Oval",
            lengthMm = 8.0,
            widthMm = 6.0,
            depthMm = 4.2,
            sg = 4.0,
            estimatedCt = 1.62,
        )
        val list1 = ProfessionalValidation.appendTransferEvent(emptyList(), ev, "item_1", setOf("comp_1"))
        val list2 = ProfessionalValidation.appendTransferEvent(list1, ev, "item_1", setOf("comp_1"))
        assertEquals(1, list2.size)
        assertTrue(runCatching { ProfessionalValidation.appendTransferEvent(list1, ev, "item_1", setOf("other_comp")) }.isFailure)
    }

    @Test
    fun legacyMigrationPlannerPreservesUnknownFieldsHandles150RecordsAndRejectsCorruptInput() {
        val raw = """[{"id":"a","gemstones":[{"id":"g1","linkedPlotId":"p1","weightPerStoneCt":2.4,"weightBasis":"unknown_future_basis"}],"attachments":[{"id":"att1","filename":"missing_photo.jpg","label":"Front"}],"unknownFutureField":42}]"""
        val plan = LegacyMigrationPlanner.planFromRawJson(raw) { fname -> fname != "missing_photo.jpg" }
        assertEquals(1, plan.records.size)
        assertEquals(listOf("missing_photo.jpg"), plan.attachmentAudit.missingFiles)
        assertEquals("p1", plan.records.first().dossier.gemstones.first().linkedPlotId)
        // Unknown fact basis must NEVER silently become Observed!
        assertEquals(ExamFactBasis.NotExamined, plan.records.first().dossier.gemstones.first().weightBasis)
        assertTrue("unknownFutureField" in plan.records.first().unknownFields)

        // 150 records (no 100/120 truncation)
        val largeJson = "[" + (1..150).joinToString(",") { """{"id":"rec_$it","itemTitle":"Item $it"}""" } + "]"
        val largePlan = LegacyMigrationPlanner.planFromRawJson(largeJson)
        assertEquals(150, largePlan.records.size)

        // Corrupt/duplicate inputs strictly rejected
        listOf("{}", "[{}]", """[{"id":" "}]""", """[{"id":"a","x":NaN}]""", "[", """[{"id":"a"},{"id":"a"}]""").forEach { bad ->
            assertTrue("Expected failure for: $bad", runCatching { LegacyMigrationPlanner.planFromRawJson(bad) }.isFailure)
        }
    }

    @Test
    fun aes256GcmVaultAndProtectedBackupRoundTripAndRejectTampering() {
        val cipher = ProfessionalCrypto.createJvmTestCipher()
        val env = cipher.encrypt("Confidential acquisition cost: USD 14,500")
        assertFalse(env.ciphertextB64.contains("14,500"))
        assertEquals("Confidential acquisition cost: USD 14,500", cipher.decrypt(env))

        val dossiers = listOf(ExaminationDossier(id = "bk_1", itemTitle = "Encrypted Backup Item"))
        val encrypted = ReviewedExportEngine.createProtectedEncryptedBackupJson(dossiers, "StrongPassphrase!2026".toCharArray())
        assertFalse(encrypted.contains("Encrypted Backup Item"))
        val restored = ReviewedExportEngine.decryptProtectedBackupJson(encrypted, "StrongPassphrase!2026".toCharArray())
        assertEquals(1, restored.size)
        assertEquals("Encrypted Backup Item", restored.first().itemTitle)
        assertTrue(runCatching { ReviewedExportEngine.decryptProtectedBackupJson(encrypted, "WrongPassphrase!9999".toCharArray()) }.isFailure)
    }

    @Test
    fun trackGHelpCoverageAndUniversalSearchIntegrationVerified() {
        assertEquals(30, TrackGEnhancements.TAXONOMY_SUPPLEMENTS.size)
        assertTrue(TrackGEnhancements.conditionalFieldsForCategory("Ring").contains("resizability"))
        assertTrue(TrackGEnhancements.conditionalFieldsForCategory("Pearl Strand").contains("stringing_method"))

        // 100% Help coverage across ALL registered features including the 5 new Production020 features!
        val audit = HelpCoverageAuditor.audit()
        assertTrue("Missing help entries: ${audit.missingFeatureIds}", audit.isComplete)
        assertNotNull(HelpRegistry.forFeatureId("lab.opal_lab"))
        assertNotNull(HelpRegistry.forFeatureId("lab.trade_disclosure"))
        assertNotNull(HelpRegistry.forFeatureId("lab.dealer_workbench"))
        assertNotNull(HelpRegistry.forFeatureId("lab.advanced_spectroscopy"))
        assertNotNull(HelpRegistry.forFeatureId("lab.appraisal_companion"))

        assertTrue(UniversalSearchEngine.searchFeatures("hydrophane opal body tone", true).any { it.feature.id == "lab.opal_lab" })
        assertTrue(UniversalSearchEngine.searchFeatures("smoky topaz ftc disclosure", true).any { it.feature.id == "lab.trade_disclosure" })
        assertTrue(UniversalSearchEngine.searchFeatures("memo consignment parcel custody", true).any { it.feature.id == "lab.dealer_workbench" })
        assertTrue(UniversalSearchEngine.searchFeatures("ftir libs edxrf xrd", true).any { it.feature.id == "lab.advanced_spectroscopy" })
        assertNull(ProfessionalValidation.opalAssessmentConflict("Present", "Harlequin", null))
    }
}
