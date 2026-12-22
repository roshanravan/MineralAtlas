package com.roshanravan.mineralatlas

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.roshanravan.mineralatlas.cycle2.AmlBlankFormTemplate
import com.roshanravan.mineralatlas.cycle2.AmlKycCompanionEngine
import com.roshanravan.mineralatlas.cycle2.AmlReviewedExportBundle
import com.roshanravan.mineralatlas.cycle2.DealerProfileModel
import java.io.File
import java.io.FileOutputStream

/**
 * Offline Android PdfDocument generator for MineralAtlas v1.8.0 AML/KYC Companion v2:
 * 1. Blank Branded PDF Form Generator (4 templates): pre-filled ONLY with the dealer's own
 *    business header/terms — ALL buyer/counterparty fields remain completely blank for offline
 *    pen signature or external eSign so zero buyer PII enters MineralAtlas.
 * 2. Reviewed Non-PII Compliance Dossier PDF & JSON export stamped with session ID, UTC
 *    timestamp, and mandatory footer: "Internal Workflow Record — Not a Statutory Filing".
 *
 * Zero new permissions; shares via existing FileProvider authority.
 */
internal object AmlKycPdfGenerator {
    private const val EXPORT_SUBDIR = "aml_kyc_exports"

    private fun exportDir(context: Context): File =
        File(context.cacheDir, EXPORT_SUBDIR).apply { mkdirs() }

    private fun cleanupOldExports(context: Context) {
        val dir = File(context.cacheDir, EXPORT_SUBDIR)
        if (!dir.isDirectory) return
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) f.delete()
        }
    }

    internal fun buildBlankFormLines(
        template: AmlBlankFormTemplate,
        dealer: DealerProfileModel,
    ): List<String> = buildList {
        val co = dealer.companyName.trim().ifBlank { "[DEALER COMPANY NAME — CONFIGURE IN SETTINGS / DEALER PROFILE]" }
        val addr = dealer.businessAddress.trim().ifBlank { "[Dealer Business Address]" }
        val contact = dealer.phoneEmail.trim().ifBlank { "[Dealer Phone / Email]" }
        val member = dealer.tradeMembership.trim()
        val officer = dealer.complianceOfficerName.trim()

        add(co.uppercase())
        add(addr)
        add("Contact: $contact")
        if (member.isNotBlank()) add("Trade Association / Bourse Membership: $member")
        if (officer.isNotBlank()) add("Designated Compliance Officer: $officer")
        add("--------------------------------------------------------------------------------")
        add(template.title.uppercase())
        add("BLANK FORM FOR EXTERNAL COMPLETION / SIGNATURE — DO NOT ENTER BUYER PII INTO MINERALATLAS")
        add("")

        when (template) {
            AmlBlankFormTemplate.B2B_TRADING_PARTNER_VERIFICATION -> {
                add("SECTION 1 — TRADING PARTNER COMPANY DETAILS (COMPLETE OFFLINE)")
                add("Legal Entity Name: ___________________________________________________________")
                add("DBA / Trade Name: ____________________________________________________________")
                add("Registered Business Address: _________________________________________________")
                add("Country / State of Formation: ______________________  Year Formed: ___________")
                add("Resale / Tax Exemption Certificate #: ________________  Jurisdiction: ________")
                add("Primary Business Phone / Email: ______________________________________________")
                add("")
                add("SECTION 2 — BANKING & SETTLEMENT REFERENCES")
                add("Primary Bank Name: ___________________________________________________________")
                add("Bank Branch / City / SWIFT or Routing: _______________________________________")
                add("Named Account Holder (must match contracting entity): ________________________")
                add("")
                add("SECTION 3 — DIRECTORS, OFFICERS & 25%+ BENEFICIAL OWNERS")
                add("1. Name / Title / Ownership %: _______________________________________________")
                add("2. Name / Title / Ownership %: _______________________________________________")
                add("3. Authorized Signatory Name & Title: ________________________________________")
                add("")
                add("SECTION 4 — AML POLICY ATTESTATION & SANCTIONS / THIRD-PARTY / FREIGHT CLAUSE")
                add("[ ] Partner maintains an active AML/CFT compliance program in its jurisdiction.")
                add("[ ] Partner attests that neither the entity nor its beneficial owners appear on")
                add("    applicable sanctions lists (OFAC / UN / EU / UK / local lists).")
                add("[ ] Third-Party Funding Restriction: Payments must originate strictly from the")
                add("    named contracting entity unless pre-approved in writing by Compliance.")
                add("[ ] Freight-Forwarder / Third-Party Delivery Restriction: Shipments to unverified")
                add("    freight forwarders or undisclosed third parties require written pre-clearance.")
                if (dealer.arbitrationClause.isNotBlank()) {
                    add("")
                    add("SECTION 5 — ARBITRATION / DISPUTE RESOLUTION CLAUSE (DEALER-SUPPLIED)")
                    add(dealer.arbitrationClause.trim())
                }
                add("")
                add("SECTION 6 — AUTHORIZED SIGNATURE")
                add("Authorized Signatory Signature: ___________________________  Date: ___________")
                add("Printed Name & Title: ________________________________________________________")
            }

            AmlBlankFormTemplate.ENHANCED_KYC_UBO_PEP -> {
                add("APPLICABILITY: Foreign Buyers · High-Value Retail · Trusts · Offshore Entities")
                add("")
                add("SECTION 1 — SUBJECT / ENTITY IDENTIFICATION (COMPLETE OFFLINE)")
                add("Full Legal Name / Entity / Trust Name: _______________________________________")
                add("Entity Structure: [ ] Individual  [ ] Corp/LLC  [ ] Trust  [ ] Offshore Entity")
                add("Government ID / Passport # (record externally): ______________________________")
                add("Issuing Country: ________________________  Expiry Date: ______________________")
                add("Proof of Domicile / Residential Address Verified: ____________________________")
                add("")
                add("SECTION 2 — BENEFICIAL OWNERSHIP (25%+ EQUITY OR EFFECTIVE CONTROL)")
                add("UBO 1 — Name / Nationality / Ownership % / Role: _____________________________")
                add("UBO 2 — Name / Nationality / Ownership % / Role: _____________________________")
                add("UBO 3 — Name / Nationality / Ownership % / Role: _____________________________")
                add("[ ] Trust / Foundation: Settlor, Trustee, Protector & Beneficiaries attached.")
                add("")
                add("SECTION 3 — POLITICALLY EXPOSED PERSON (PEP) & EXTERNAL SCREENING ATTESTATION")
                add("Is any signatory, UBO, or close associate a PEP?  [ ] No   [ ] Yes (detail below)")
                add("PEP Details (if Yes): ________________________________________________________")
                add("Source of Funds / Source of Wealth Statement: ________________________________")
                add("External Sanctions / PEP Screening Provider & Log Ref #: _____________________")
                add("")
                add("SECTION 4 — CERTIFIED DOCUMENT CHECKLIST (STORE FILES OUTSIDE APP)")
                add("[ ] Certified Government Photo ID / Passport   [ ] Proof of Address (< 90 days)")
                add("[ ] Certificate of Incorporation / Good Standing [ ] Signed UBO Declaration")
                add("[ ] Board Resolution / Power of Attorney       [ ] External Screening Receipt")
                add("")
                add("Subject / Signatory Signature: ____________________________  Date: ___________")
                add("Compliance Officer Review Signature: ______________________  Date: ___________")
            }

            AmlBlankFormTemplate.RETAIL_CASH_ESTATE_INTAKE -> {
                add("SECTION 1 — RETAIL / ESTATE TRANSACTION INTAKE (COMPLETE OFFLINE)")
                add("Transaction Reference / Internal Party Code: _________________________________")
                add("Date: ___________________  Location / Counter: _______________________________")
                add("Transaction Type: [ ] Retail Sale  [ ] Estate Purchase  [ ] Trade-In  [ ] Memo")
                add("")
                add("SECTION 2 — GOVERNMENT ID TYPE VERIFIED (EXTERNAL RECORD)")
                add("[ ] Driver's License  [ ] Passport  [ ] National ID  [ ] Resident Card")
                add("Issuing Authority: _______________________  Expiry Date: _____________________")
                add("External Vault / Paper File Reference Key (vault:...): _______________________")
                add("")
                add("SECTION 3 — SOURCE OF GOODS (ESTATE / TRADE-IN) & PAYMENT RAIL BREAKDOWN")
                add("Customer-Stated Source of Goods / Ownership History: _________________________")
                add("Item Description / Inventory Ref #: __________________________________________")
                add("Payment Rail(s): [ ] Cash/Equiv  [ ] Wire  [ ] Check  [ ] Card  [ ] Split")
                add("Split-Tender Amounts Recorded Externally: ____________________________________")
                add("")
                add("SECTION 4 — FORM 8300 / CASH REPORTING EXTERNAL FILING READINESS")
                add("[ ] Verified whether single or related cash/cash-equivalent payments require")
                add("    external statutory cash reporting (e.g., IRS/FinCEN Form 8300 in the US or")
                add("    equivalent local filing) per Compliance Officer procedures.")
                add("[ ] External Filing Reference # (if applicable): _____________________________")
                add("[ ] Customer Written Notice / Acknowledgment prepared (if applicable).")
                add("")
                add("Customer Signature: _______________________________________  Date: ___________")
                add("Dealer Representative Signature: __________________________  Date: ___________")
            }

            AmlBlankFormTemplate.ANNUAL_RISK_ASSESSMENT_AUDIT -> {
                add("DEALER AML PROGRAM ANNUAL RISK ASSESSMENT & AUDIT CHECKLIST")
                add("Review Year: ____________  Compliance Officer: ${officer.ifBlank { "_______________________" }}")
                add("")
                add("PILLAR 1 — WRITTEN RISK ASSESSMENT")
                add("[ ] Geographic, product (loose diamonds/gems/bullion/estate), customer (B2B vs")
                add("    retail/foreign), and payment-rail risks reviewed and documented annually.")
                add("Notes / External Document Ref: _______________________________________________")
                add("")
                add("PILLAR 2 — DESIGNATED COMPLIANCE OFFICER")
                add("[ ] Qualified AML Compliance Officer designated in writing with authority to")
                add("    enforce policies, review red flags, and escalate to counsel.")
                add("Appointment / Review Date: ___________________________________________________")
                add("")
                add("PILLAR 3 — SENIOR MANAGEMENT APPROVAL")
                add("[ ] Written AML/KYC policy, user-defined internal review thresholds, and annual")
                add("    risk assessment formally approved by Senior Management / Ownership.")
                add("Approval Date & Sign-Off: ____________________________________________________")
                add("")
                add("PILLAR 4 — ONGOING STAFF TRAINING")
                add("[ ] Sales, memo, accounting, and shipping personnel completed annual AML red-flag,")
                add("    split-tender, third-party payment, and record-retention training.")
                add("Training Log Ref & Completion Date: __________________________________________")
                add("")
                add("PILLAR 5 — INDEPENDENT TESTING & AUDIT")
                add("[ ] Independent testing of AML program controls conducted by qualified external")
                add("    reviewer or independent internal personnel not overseeing daily AML execution.")
                add("Audit Report Ref & Remediation Target Date: __________________________________")
                add("")
                add("Compliance Officer Signature: _____________________________  Date: ___________")
                add("Senior Management Approval Signature: _____________________  Date: ___________")
            }
        }
        add("")
        add("DISCLAIMER: Blank organizational form template only — NOT legal advice and NOT a statutory filing.")
    }

    fun generateBlankBrandedFormPdf(
        context: Context,
        template: AmlBlankFormTemplate,
        dealer: DealerProfileModel,
    ): File {
        cleanupOldExports(context)
        val lines = buildBlankFormLines(template, dealer)
        return renderLinesToPdf(
            context = context,
            filename = "mineralatlas_${template.id}_${System.currentTimeMillis()}.pdf",
            lines = lines,
            footer = "MineralAtlas Blank Form Template — External Completion Only (Zero Buyer PII Stored)",
        )
    }

    fun exportReviewedDossierPdf(
        context: Context,
        partyCodeRef: String,
        bundle: AmlReviewedExportBundle,
    ): File {
        cleanupOldExports(context)
        val safeParty = partyCodeRef.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "PARTY" }
        return renderLinesToPdf(
            context = context,
            filename = "aml_dossier_${safeParty}_${System.currentTimeMillis()}.pdf",
            lines = bundle.renderedText.lines(),
            footer = "${bundle.footerDisclaimer} · Session ${bundle.sessionId}",
        )
    }

    fun exportReviewedDossierJson(
        context: Context,
        partyCodeRef: String,
        bundle: AmlReviewedExportBundle,
    ): File {
        cleanupOldExports(context)
        val safeParty = partyCodeRef.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "PARTY" }
        val file = File(exportDir(context), "aml_dossier_${safeParty}_${System.currentTimeMillis()}.json")
        file.writeText(bundle.renderedJson, Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share Compliance Document").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun renderLinesToPdf(
        context: Context,
        filename: String,
        lines: List<String>,
        footer: String,
    ): File {
        val doc = PdfDocument()
        val pageWidth = 612
        val pageHeight = 792
        val margin = 42f
        val maxChars = 84

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }

        val wrapped = mutableListOf<Pair<String, Boolean>>()
        lines.forEachIndexed { idx, raw ->
            val isHeading = idx == 0 || raw.startsWith("SECTION ") || raw.startsWith("PILLAR ") ||
                raw.startsWith("MINERALATLAS") || raw.startsWith("B2B ") || raw.startsWith("ENHANCED ") ||
                raw.startsWith("RETAIL ") || raw.startsWith("ANNUAL ")
            if (raw.isEmpty()) {
                wrapped += "" to false
            } else {
                var rem = raw
                while (rem.length > maxChars) {
                    val splitAt = rem.lastIndexOf(' ', maxChars).takeIf { it > 20 } ?: maxChars
                    wrapped += rem.substring(0, splitAt).trimEnd() to isHeading
                    rem = rem.substring(splitAt).trimStart()
                }
                wrapped += rem to isHeading
            }
        }

        var pageNum = 1
        var cursor = 0
        while (cursor < wrapped.size || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            var y = margin + 12f
            val maxY = pageHeight - 48f
            while (cursor < wrapped.size && y < maxY) {
                val (ln, heading) = wrapped[cursor]
                if (ln.isNotEmpty()) {
                    canvas.drawText(ln, margin, y, if (heading) titlePaint else bodyPaint)
                }
                y += if (heading) 15.5f else 13f
                cursor++
            }
            canvas.drawText("$footer · Page $pageNum", margin, pageHeight - 22f, footerPaint)
            doc.finishPage(page)
            pageNum++
            if (cursor >= wrapped.size) break
        }

        val file = File(exportDir(context), filename)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }
}
