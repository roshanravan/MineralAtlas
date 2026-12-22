# Track 10 Tutorial: AML / KYC Dealer Compliance Workbench (v2 — v1.8.0)

- **Feature ID:** `lab.aml_kyc_companion`
- **Access Paths:** **Jewelry → Professional Jewelry Examination → AML / KYC Dealer Compliance Workbench**, **Tools → Specialized laboratories → AML / KYC Companion**, **Settings → Dealer Profile & AML Blank PDF Forms**, or Universal Search (`"aml"`, `"kyc"`, `"blank pdf forms"`, `"split tender"`, `"rolling threshold"`).
- **Status in v1.8.0 (Build 62):** Full **AML / KYC Companion v2** offline dealer compliance workbench on additive **SQLite v4** (`dealer_profile`, immutable append-only `aml_compliance_snapshot`, `aml_rolling_window_config` — `54` total tables, `78` triggers) with PBKDF2 + AES-256-GCM encrypted backup/restore. **All unapproved statutory/regulatory thresholds and automated compliance decisions remain DISABLED.**

> **Critical Legal & Compliance Disclaimer:** This tool is an **offline organizational checklist aid only**. It is **NOT** legal advice, **NOT** an AML compliance program, **NOT** a regulatory filing system (SAR/CTR/Form 8300), and **does NOT perform sanctions, PEP, or watchlist screening**. Always consult a qualified compliance officer or attorney for statutory requirements in your jurisdiction.

---

## 1. Privacy, Security & Anti-Leakage Architecture (Gaps 2, 4, 5, 6)

Because KYC/AML records can involve highly sensitive personal identifiers (passports, SSNs, beneficial owner names, bank accounts), Track 10 enforces **structural zero-free-text isolation** — going far beyond fragile regex PII filters:

1. **Zero Unprotected Free-Text Columns (Gap 4):**
   - Unprotected SQLite tables (`kyc_dossier`, `kyc_checklist_item`, `aml_transaction_review`) contain **NO free-text notes, label, or prose columns whatsoever**.
   - Identifiers (`party_code`, `jurisdiction_code`) are strictly restricted by both Kotlin validation and SQLite `CHECK` constraints (`NOT GLOB '*[^A-Z0-9_-]*' AND length(...) BETWEEN 2 AND 24`) to uppercase code tokens (e.g., `PARTY_SYNTH_01`, `GENERIC_INTL`).
   - Checklist items and advisory flags use closed enumerations (`KycItemCode`, `AmlAdvisoryCode`) only.
   - Any underlying personal document or identity record lives exclusively behind a validated **`vault:*` encrypted vault reference** (`vault_ref_key`, `evidence_vault_ref` backed by hardware-keyed `AndroidKeyStore` AES-256-GCM encryption).
2. **Authenticated Session Scope Enforcement (Gap 6):**
   - Reading, writing, or exporting KYC dossiers requires an active, non-expired `AuthenticatedSession` carrying explicit scopes (`SessionScope.KYC_READ`, `SessionScope.KYC_WRITE`, `SessionScope.KYC_EXPORT`). Unauthenticated or expired sessions immediately throw `SecurityException`.
3. **Conservative Completeness & Expiration Guards (Gap 2 & Gap 5):**
   - Empty or incomplete checklists are **never** classified as complete.
   - Direct `INSERT` of a dossier into `user_reviewed` status is **blocked** (`c2_kyc_insert_reviewed_guard`).
   - Updating a dossier to `user_reviewed` is **blocked** unless every required checklist item is `verified`, backed by a registered encrypted `vault:*` reference, and **not expired** as of the review date (`c2_kyc_complete_guard`).
   - Deleting or un-verifying a checklist item on an already-reviewed dossier is **blocked** (`c2_kyc_item_update_guard`, `c2_kyc_item_delete_guard`).
4. **Zero Hardcoded Statutory Thresholds:**
   - The review threshold input starts **intentionally blank**. MineralAtlas never guesses `$10,000` cash, `€10,000` EU, or other statutory thresholds; only a threshold explicitly entered by the user (based on their own compliance program) is evaluated.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![AML / KYC Organizational Companion on Android API 36 (Build 57) showing disabled regulatory rules gate, authenticated KYC session scope, zero-free-text tokens, and blank counsel threshold](../illustrated/screenshots/v150-10-aml-kyc.webp)

*AML / KYC Organizational Companion on Android API 36 (Build 57) showing disabled regulatory rules gate, authenticated KYC session scope, zero-free-text tokens, and blank counsel threshold*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A dealer conducts an offline due-diligence checklist review for a new wholesale business counterparty (`PARTY_SYNTH_01`, Entity Kind: `BUSINESS`, Jurisdiction Code: `GENERIC_INTL`) proposing a cross-border bank wire transaction of `USD 12,000.00`. The company's compliance officer has set an internal organizational review threshold of `USD 10,000.00`.

### Walkthrough in MineralAtlas
1. Open **AML / KYC Organizational Companion**.
2. Notice the dossier pane is **Locked** until you tap **Unlock Authenticated Local Session** (granting `KYC_READ`, `KYC_WRITE`, `KYC_EXPORT` session scopes).
3. Enter strictly structured codes:
   - `Party Code`: `PARTY_SYNTH_01` (attempting to type `"John Doe 123-45-6789"` is immediately rejected!)
   - `Jurisdiction Code`: `GENERIC_INTL` · `Entity Kind`: `BUSINESS`
4. Inspect Required Checklist Status before verification:
   - Items (`ENTITY_FORMATION_DOC`, `UBO_DECLARATION`, `AUTHORIZED_SIGNATORY_ID`, `SANCTIONS_EXTERNAL_SCREENING_LOG`) are `MISSING` → Dossier status = **`INCOMPLETE`** (`markDossierReviewed` is blocked).
5. Attach registered encrypted vault references (`vault:ev_id_doc_001`, etc.) with future expiration dates (`2028-12-31`) and verify each item → Status becomes eligible for user review.
6. Enter the **User-Defined Review Threshold (`10000.00`)**, `Transaction Amount = 12000.00`, `Cross-Border = True`, `Payment Rail = BANK_WIRE_NAMED_PARTY`:
   - Structured advisory codes surfaced: `USER_THRESHOLD_EXCEEDED`, `CROSS_BORDER_REVIEW_REQUIRED`, `EXTERNAL_SANCTIONS_SCREENING_REQUIRED` (strictly structured enum codes — zero free-text PII!).

---

## 3. What's New in AML / KYC v2 (`v1.8.0` Build 62)

1. **Dealer Profile & Blank Branded PDF Form Generator (Tab 3 / Settings):**
   - Stores ONLY your own business details (`company_name`, `business_address`, `phone_email`, `trade_membership`, `compliance_officer_name`, `arbitration_clause`) in SQLite v4 `dealer_profile`.
   - Generates 4 offline Android `PdfDocument` forms with **every buyer/counterparty field left completely blank** so zero buyer PII ever enters MineralAtlas:
     - *B2B Trading Partner Verification Form*
     - *Enhanced KYC / UBO & PEP Questionnaire*
     - *Retail Cash & Estate Purchase Intake Sheet*
     - *Annual Risk Assessment & Program Audit Checklist*
2. **Scenario-Driven Dynamic Checklists & Hard-Lock Review Gating (Tab 1):**
   - Choose `B2B_DOMESTIC`, `B2B_INTERNATIONAL`, `RETAIL_DOMESTIC`, or `RETAIL_INTERNATIONAL`.
   - Mark each required item `ATTACHED` (validated `vault:` reference + optional ISO expiry date) or `WAIVED` (short non-PII reason code). Hard-lock blocks `Mark Dossier Reviewed` while any required item is `MISSING` or expired.
3. **Split-Tender Multi-Rail & Optional User-Defined Rolling Window:**
   - Add multiple payment rails with independent optional user-defined per-rail thresholds (`USER_RAIL_THRESHOLD_EXCEEDED`), optional overall threshold, and optional `N`-day rolling window summing saved snapshots for the same `Party Code` + currency (`USER_ROLLING_THRESHOLD_EXCEEDED`).
4. **Immutable Append-Only Snapshots, Expiry Staleness Alerts, Sensitive Copy & Reviewed Export (Tab 1 & Tab 2):**
   - Persists immutable snapshots (`v4_aml_snap_no_update`, `v4_aml_snap_no_delete`, `v4_aml_snap_reviewed_guard`) included in PBKDF2 + AES-256-GCM encrypted backups.
   - Live staleness detection flags `DOCUMENT_EXPIRED_REVIEW_REQUIRED` automatically when any linked `vault:` document passes its expiry date.
   - **Copy Audit Snippet** copies strictly non-PII text marked with `ClipDescription.EXTRA_IS_SENSITIVE = true` on Android 13+ (API 33+).
   - **Export Dossier PDF / JSON** stamps every reviewed export with `sessionId`, UTC timestamp, and mandatory footer: `"Internal Workflow Record — Not a Statutory Filing"`.

---

## 4. Limitations

- Does not determine whether a transaction requires a FinCEN Form 8300, SAR, CTR, goAML, or local FIU report.
- Always perform sanctions/PEP screening using an authorized external screening service and log only the non-PII completion status and encrypted vault receipt inside MineralAtlas.
