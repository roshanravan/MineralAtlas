package com.roshanravan.mineralatlas.cycle2

/**
 * ISOLATED CYCLE II FINAL HARDENED REPOSITORY INTERFACES & TRANSACTIONAL IMPLEMENTATION.
 * Enforces INSERT, UPDATE, DELETE, scoped authentication, partial memo conversion,
 * evidence-reconciled settlement, and atomic rollback recovery.
 */

interface OperationReceiptStore {
    fun getReceipt(operationId: String): OperationReceipt?
    fun recordOrVerifyReceipt(receipt: OperationReceipt): Boolean
}

interface TradeCreditRepository {
    fun upsertProfile(profile: CreditProfile, expectedVersion: Long? = null)
    fun getProfile(partyId: String): CreditProfile?
    fun recordExposure(exposure: CreditExposureRecord)
    fun deleteExposure(exposureId: String)
    fun getExposure(exposureId: String): CreditExposureRecord?
    fun updateExposurePrincipal(exposureId: String, newPrincipalMinor: Long, expectedVersion: Long): CreditExposureRecord
    fun recordPayment(payment: CreditPaymentRecord, expectedVersion: Long, operationId: String): CreditExposureRecord
    fun convertMemoToInvoiceAtomic(
        memoId: String,
        invoiceId: String,
        invoiceIssuedDateIso: String,
        invoiceDueDateIso: String?,
        operationId: String,
        expectedMemoVersion: Long,
        convertPrincipalMinor: Long? = null,
        injectInterruptionAfterMemoUpdate: Boolean = false,
    ): MemoToInvoiceConversion
    fun listExposures(partyId: String): List<CreditExposureRecord>
}

interface BrokerageRepository {
    fun saveDeal(deal: BrokerageDealInput, expectedVersion: Long? = null)
    fun deleteDeal(dealId: String)
    fun getDeal(dealId: String): BrokerageDealInput?
    fun appendRevision(dealId: String, summaryText: String, reviewedBy: String, reviewedAtIso: String, expectedVersion: Long): BrokerageDealInput
    fun settleDealAtomic(
        dealId: String,
        evidenceList: List<SettlementEvidenceRecord>,
        expectedVersion: Long,
        operationId: String,
    ): Pair<BrokerageDealInput, BrokerageCalculationResult>
    fun listDeals(): List<BrokerageDealInput>
}

interface AmlKycRepository : VaultRefValidator {
    fun registerEncryptedVaultKey(vaultRefKey: String)
    fun saveDossier(session: AuthenticatedSession, dossier: KycDossierModel, expectedVersion: Long? = null)
    fun markDossierReviewed(session: AuthenticatedSession, partyId: String, asOfDateIso: String, expectedVersion: Long): KycDossierModel
    fun getDossier(session: AuthenticatedSession, partyId: String): KycDossierModel?
    fun appendAdvisoryLog(session: AuthenticatedSession, partyId: String, result: AmlAdvisoryResult)
    fun listAdvisoryLogs(session: AuthenticatedSession, partyId: String): List<AmlAdvisoryResult>
}

interface MultiLabRepository {
    fun saveStructuredReport(report: StructuredLabReportInput)
    fun deleteStructuredReport(reportId: String)
    fun listReportsForIds(reportIds: List<String>): List<StructuredLabReportInput>
    fun appendComparisonSession(sessionId: String, result: MultiLabComparisonResult)
    fun listComparisonSessions(itemId: String): List<Pair<String, MultiLabComparisonResult>>
}

class TransactionalInMemoryCycle2Repositories :
    OperationReceiptStore,
    TradeCreditRepository,
    BrokerageRepository,
    AmlKycRepository,
    MultiLabRepository {

    private var receipts = LinkedHashMap<String, OperationReceipt>()
    private var profiles = LinkedHashMap<String, CreditProfile>()
    private var exposures = LinkedHashMap<String, CreditExposureRecord>()
    private var deals = LinkedHashMap<String, BrokerageDealInput>()
    private var vaultKeys = LinkedHashSet<String>()
    private var kycByParty = LinkedHashMap<String, KycDossierModel>()
    private var amlLogs = LinkedHashMap<String, MutableList<AmlAdvisoryResult>>()
    private var reports = LinkedHashMap<String, StructuredLabReportInput>()
    private var sessions = LinkedHashMap<String, MutableList<Pair<String, MultiLabComparisonResult>>>()

    private fun <T> inTransaction(block: () -> T): T {
        val snapReceipts = LinkedHashMap(receipts)
        val snapProfiles = LinkedHashMap(profiles)
        val snapExposures = LinkedHashMap(exposures)
        val snapDeals = LinkedHashMap(deals)
        val snapVault = LinkedHashSet(vaultKeys)
        val snapKyc = LinkedHashMap(kycByParty)
        val snapAml = LinkedHashMap<String, MutableList<AmlAdvisoryResult>>().apply {
            amlLogs.forEach { (k, v) -> put(k, ArrayList(v)) }
        }
        val snapReports = LinkedHashMap(reports)
        val snapSessions = LinkedHashMap<String, MutableList<Pair<String, MultiLabComparisonResult>>>().apply {
            sessions.forEach { (k, v) -> put(k, ArrayList(v)) }
        }
        return try {
            block()
        } catch (t: Throwable) {
            receipts = snapReceipts
            profiles = snapProfiles
            exposures = snapExposures
            deals = snapDeals
            vaultKeys = snapVault
            kycByParty = snapKyc
            amlLogs = snapAml
            reports = snapReports
            sessions = snapSessions
            throw t
        }
    }

    override fun getReceipt(operationId: String): OperationReceipt? = receipts[operationId]

    override fun recordOrVerifyReceipt(receipt: OperationReceipt): Boolean {
        val prior = receipts[receipt.operationId]
        if (prior != null) {
            if (prior.domain != receipt.domain || prior.payloadSha256 != receipt.payloadSha256) {
                throw ConflictingOperationReplayException("Operation '${receipt.operationId}' already committed with different payload hash")
            }
            return false
        }
        receipts[receipt.operationId] = receipt
        return true
    }

    override fun upsertProfile(profile: CreditProfile, expectedVersion: Long?) = inTransaction {
        val prior = profiles[profile.partyId]
        if (prior != null) {
            val exp = expectedVersion ?: throw OptimisticConcurrencyException("expectedVersion required")
            if (prior.version != exp) throw OptimisticConcurrencyException("Expected version $exp, actual ${prior.version}")
            profiles[profile.partyId] = profile.copy(version = CheckedMoneyMath.addExact(prior.version, 1L))
        } else {
            profiles[profile.partyId] = profile
        }
    }

    override fun getProfile(partyId: String): CreditProfile? = profiles[partyId]

    override fun recordExposure(exposure: CreditExposureRecord) = inTransaction {
        require(exposure.id !in exposures) { "Duplicate exposure ID ${exposure.id}" }
        // GAP 3: Cannot insert directly into PAID or CONVERTED_TO_INVOICE
        require(exposure.status != ExposureStatus.PAID && exposure.status != ExposureStatus.CONVERTED_TO_INVOICE && exposure.status != ExposureStatus.MEMO_PARTIALLY_CONVERTED) {
            "Cannot insert exposure directly into status ${exposure.status}"
        }
        exposures[exposure.id] = exposure
    }

    override fun deleteExposure(exposureId: String) = inTransaction {
        val cur = exposures[exposureId] ?: return@inTransaction
        require(cur.payments.isEmpty() && cur.conversions.isEmpty()) {
            "Cannot delete exposure $exposureId with recorded payments or conversions"
        }
        require(exposures.values.none { it.sourceMemoId == exposureId }) {
            "Cannot delete memo $exposureId referenced by linked invoice(s)"
        }
        exposures.remove(exposureId)
        Unit
    }

    override fun getExposure(exposureId: String): CreditExposureRecord? = exposures[exposureId]

    override fun updateExposurePrincipal(exposureId: String, newPrincipalMinor: Long, expectedVersion: Long): CreditExposureRecord =
        inTransaction {
            val current = exposures[exposureId] ?: throw NoSuchElementException("Unknown exposure $exposureId")
            val updated = TradeCreditEngine.updatePrincipal(current, newPrincipalMinor, expectedVersion)
            exposures[exposureId] = updated
            updated
        }

    override fun recordPayment(payment: CreditPaymentRecord, expectedVersion: Long, operationId: String): CreditExposureRecord =
        inTransaction {
            val hash = CheckedMoneyMath.sha256Hex("pay|${payment.id}|${payment.exposureId}|${payment.amountMinor}|${payment.currency.code}|${payment.paidDateIso}")
            val isNew = recordOrVerifyReceipt(OperationReceipt(operationId, "credit_payment", hash))
            val current = exposures[payment.exposureId] ?: throw NoSuchElementException("Unknown exposure ${payment.exposureId}")
            if (!isNew) return@inTransaction current
            val updated = TradeCreditEngine.applyPayment(current, payment, expectedVersion)
            exposures[updated.id] = updated
            updated
        }

    override fun convertMemoToInvoiceAtomic(
        memoId: String,
        invoiceId: String,
        invoiceIssuedDateIso: String,
        invoiceDueDateIso: String?,
        operationId: String,
        expectedMemoVersion: Long,
        convertPrincipalMinor: Long?,
        injectInterruptionAfterMemoUpdate: Boolean,
    ): MemoToInvoiceConversion = inTransaction {
        val memo = exposures[memoId] ?: throw NoSuchElementException("Unknown memo $memoId")
        val existingReceipt = getReceipt(operationId)
        val effectiveAmt = convertPrincipalMinor ?: run {
            val p = memo.principalMinor ?: 0L
            val priorConv = memo.conversions.find { it.invoiceId == invoiceId }?.convertedMinor
            priorConv ?: CheckedMoneyMath.subtractExact(p, memo.convertedMinorTotal)
        }
        val expectedHash = CheckedMoneyMath.sha256Hex("convert|$memoId|$invoiceId|$invoiceIssuedDateIso|${invoiceDueDateIso.orEmpty()}|$effectiveAmt")
        if (existingReceipt != null) {
            if (existingReceipt.domain != "credit_memo_convert" || existingReceipt.payloadSha256 != expectedHash) {
                throw ConflictingOperationReplayException("Conflicting replay on operationId=$operationId")
            }
            val inv = exposures[invoiceId] ?: throw IllegalStateException("Missing invoice $invoiceId for receipt $operationId")
            return@inTransaction MemoToInvoiceConversion(memo, inv, existingReceipt)
        }
        require(invoiceId !in exposures) { "Invoice ID $invoiceId already exists" }
        val plan = TradeCreditEngine.planMemoToInvoiceConversion(
            memo = memo,
            invoiceId = invoiceId,
            invoiceIssuedDateIso = invoiceIssuedDateIso,
            invoiceDueDateIso = invoiceDueDateIso,
            operationId = operationId,
            expectedMemoVersion = expectedMemoVersion,
            convertPrincipalMinor = convertPrincipalMinor,
        )
        exposures[memoId] = plan.updatedMemo
        if (injectInterruptionAfterMemoUpdate) {
            throw InterruptedTransactionException("Simulated crash between memo update and invoice insert")
        }
        exposures[invoiceId] = plan.createdInvoice
        recordOrVerifyReceipt(plan.receipt)
        plan
    }

    override fun listExposures(partyId: String): List<CreditExposureRecord> =
        exposures.values.filter { it.partyId == partyId }

    override fun saveDeal(deal: BrokerageDealInput, expectedVersion: Long?) = inTransaction {
        val prior = deals[deal.dealId]
        if (prior == null) {
            // GAP 1: Direct INSERT into SETTLED strictly prohibited!
            require(deal.status != DealStatus.SETTLED) {
                "Cannot insert brokerage deal directly into SETTLED status; use settleDealAtomic after complete allocation & evidence"
            }
            deals[deal.dealId] = deal
        } else {
            val exp = expectedVersion ?: throw OptimisticConcurrencyException("expectedVersion required for deal update")
            if (prior.version != exp) throw OptimisticConcurrencyException("Expected deal version $exp, actual ${prior.version}")
            require(prior.status != DealStatus.SETTLED) { "Settled brokerage deal ${deal.dealId} is immutable" }
            require(deal.status != DealStatus.SETTLED) { "Use settleDealAtomic to transition deal to SETTLED" }
            deals[deal.dealId] = deal.copy(version = CheckedMoneyMath.addExact(prior.version, 1L))
        }
    }

    override fun deleteDeal(dealId: String) = inTransaction {
        val cur = deals[dealId] ?: return@inTransaction
        require(cur.status != DealStatus.SETTLED && cur.settlementEvidence.isEmpty()) {
            "Cannot delete settled brokerage deal or deal with settlement evidence"
        }
        deals.remove(dealId)
        Unit
    }

    override fun getDeal(dealId: String): BrokerageDealInput? = deals[dealId]

    override fun appendRevision(
        dealId: String,
        summaryText: String,
        reviewedBy: String,
        reviewedAtIso: String,
        expectedVersion: Long,
    ): BrokerageDealInput = inTransaction {
        val current = deals[dealId] ?: throw NoSuchElementException("Unknown deal $dealId")
        val updated = BrokerageContractEngine.appendAgreementRevision(current, summaryText, reviewedBy, reviewedAtIso, expectedVersion)
        deals[dealId] = updated
        updated
    }

    override fun settleDealAtomic(
        dealId: String,
        evidenceList: List<SettlementEvidenceRecord>,
        expectedVersion: Long,
        operationId: String,
    ): Pair<BrokerageDealInput, BrokerageCalculationResult> = inTransaction {
        val evKey = evidenceList.joinToString(",") { "${it.id}:${it.amountMinor}:${it.currency.code}" }
        val hash = CheckedMoneyMath.sha256Hex("settle|$dealId|$evKey")
        val isNew = recordOrVerifyReceipt(OperationReceipt(operationId, "brokerage_settle", hash))
        val current = deals[dealId] ?: throw NoSuchElementException("Unknown deal $dealId")
        if (!isNew) return@inTransaction current to BrokerageContractEngine.computeDeal(current)
        val (updated, calc) = BrokerageContractEngine.settleDeal(current, evidenceList, expectedVersion)
        deals[dealId] = updated
        updated to calc
    }

    override fun listDeals(): List<BrokerageDealInput> = deals.values.toList()

    override fun registerEncryptedVaultKey(vaultRefKey: String) {
        vaultKeys += SensitiveFieldGuard.validateVaultRefFormat(vaultRefKey)
    }

    override fun existsInEncryptedVault(vaultRefKey: String): Boolean = vaultRefKey in vaultKeys

    override fun saveDossier(session: AuthenticatedSession, dossier: KycDossierModel, expectedVersion: Long?) = inTransaction {
        session.requireValid(SessionScope.KYC_WRITE)
        if (!existsInEncryptedVault(dossier.vaultRefKey)) {
            throw SecurityException("Vault key '${dossier.vaultRefKey}' must exist in encrypted vault before saving KYC dossier")
        }
        val prior = kycByParty[dossier.partyId]
        if (prior == null) {
            // GAP 2: Direct INSERT into USER_REVIEWED strictly prohibited!
            require(dossier.status != KycDossierStatus.USER_REVIEWED) {
                "Cannot insert KYC dossier directly into USER_REVIEWED status; use markDossierReviewed after verifying checklist items"
            }
            kycByParty[dossier.partyId] = dossier
        } else {
            val exp = expectedVersion ?: throw OptimisticConcurrencyException("expectedVersion required for KYC update")
            if (prior.version != exp) throw OptimisticConcurrencyException("Expected KYC version $exp, actual ${prior.version}")
            require(dossier.status != KycDossierStatus.USER_REVIEWED) {
                "Use markDossierReviewed to validate and transition KYC dossier to USER_REVIEWED"
            }
            kycByParty[dossier.partyId] = dossier.copy(version = CheckedMoneyMath.addExact(prior.version, 1L))
        }
    }

    override fun markDossierReviewed(
        session: AuthenticatedSession,
        partyId: String,
        asOfDateIso: String,
        expectedVersion: Long,
    ): KycDossierModel = inTransaction {
        session.requireValid(SessionScope.KYC_WRITE)
        val current = kycByParty[partyId] ?: throw NoSuchElementException("Unknown KYC dossier for $partyId")
        if (current.version != expectedVersion) throw OptimisticConcurrencyException("Expected version $expectedVersion, actual ${current.version}")
        val check = AmlKycCompanionEngine.evaluateTransactionReview(
            AmlAdvisoryCheckInput(session, current, null, CurrencySpec.USD, null, PaymentRail.BANK_WIRE_NAMED_PARTY, false, asOfDateIso),
            this,
        )
        require(check.checklistComplete) {
            "Cannot mark KYC dossier USER_REVIEWED while deficiencies exist: ${check.advisoryCodes}"
        }
        val updated = current.copy(status = KycDossierStatus.USER_REVIEWED, version = CheckedMoneyMath.addExact(current.version, 1L))
        kycByParty[partyId] = updated
        updated
    }

    override fun getDossier(session: AuthenticatedSession, partyId: String): KycDossierModel? {
        session.requireValid(SessionScope.KYC_READ)
        return kycByParty[partyId]
    }

    override fun appendAdvisoryLog(session: AuthenticatedSession, partyId: String, result: AmlAdvisoryResult): Unit = inTransaction {
        session.requireValid(SessionScope.KYC_WRITE)
        amlLogs.getOrPut(partyId) { mutableListOf() }.add(result)
        Unit
    }

    override fun listAdvisoryLogs(session: AuthenticatedSession, partyId: String): List<AmlAdvisoryResult> {
        session.requireValid(SessionScope.KYC_READ)
        return amlLogs[partyId].orEmpty()
    }

    override fun saveStructuredReport(report: StructuredLabReportInput) = inTransaction {
        require(report.reportId !in reports) { "Duplicate reportId ${report.reportId}" }
        val key = report.identity.canonicalKey()
        require(reports.values.none { it.identity.canonicalKey() == key }) { "Duplicate composite report identity: $key" }
        reports[report.reportId] = report
    }

    override fun deleteStructuredReport(reportId: String) = inTransaction {
        val referenced = sessions.values.flatten().any { (_, cmp) -> reportId in cmp.reportIds }
        require(!referenced) { "Cannot delete structured lab report $reportId referenced by a comparison session" }
        reports.remove(reportId)
        Unit
    }

    override fun listReportsForIds(reportIds: List<String>): List<StructuredLabReportInput> =
        reportIds.mapNotNull { reports[it] }

    override fun appendComparisonSession(sessionId: String, result: MultiLabComparisonResult): Unit = inTransaction {
        require(sessionId.isNotBlank())
        sessions.getOrPut(result.itemId) { mutableListOf() }.add(sessionId to result)
        Unit
    }

    override fun listComparisonSessions(itemId: String): List<Pair<String, MultiLabComparisonResult>> =
        sessions[itemId].orEmpty()
}
