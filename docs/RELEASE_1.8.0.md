# MineralAtlas v1.8.0 — Role Workspaces, Copy-to-Clipboard & AML/KYC Companion v2

**Release Type:** Official Unified Single-Edition Full Release (`com.roshanravan.mineralatlas`)
**Version / Build:** `v1.8.0` (`versionCode = 62`)
**Platform:** Android 8.0+ (API 26+) · Offline-First · Permanent RSA-4096 Production Signing

---

## Download & Integrity Verification

| Artifact | Value |
| :--- | :--- |
| **APK Filename** | [`MineralAtlas-v1.8.0-full.apk`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.0/MineralAtlas-v1.8.0-full.apk) |
| **Checksum File** | [`MineralAtlas-v1.8.0-full.apk.sha256`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.0/MineralAtlas-v1.8.0-full.apk.sha256) |
| **Sanitized Release Manifest** | [`MineralAtlas-v1.8.0-release-manifest.json`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.0/MineralAtlas-v1.8.0-release-manifest.json) |
| **APK File Size** | `187,568,125` bytes (`178.88 MiB`) |
| **APK SHA-256** | `a1029174f99c125916590f652322e2fd7a8f81cf148c305c57c9e798ecc2d534` |
| **Signing Certificate SHA-256** | `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` |
| **Bundled Assets** | `8,101` total (`4,794` cut artwork files · `1,633` specimen photos · `1,633` thumbnails · SQLite additive `v1`–`v4` schemas) |
| **Android Permissions** | **Zero new permissions** (`INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only) |
| **Obtainium APK Filter** | `MineralAtlas-.*-full\.apk$` |

Lossless in-place upgrade from `v1.7.2` (Build 61), `v1.7.1` (Build 60), `v1.7.0` (Build 59), `v1.5.0` (Build 57), and earlier Full Edition releases using the same permanent RSA-4096 signing certificate with strictly additive SQLite `v3 → v4` migration (`51 → 54` tables, `75 → 78` triggers) and zero alterations to existing user records.

---

## What's New in v1.8.0 (Build 62)

### 1. Role Workspaces & Soft Search Prioritization
- **5 Workspace Roles:** `All Tools` (default), `Gemologist / Lab`, `Wholesaler / Dealer`, `Appraiser`, and `Collector / Student`.
- **Available Everywhere:** Choose your role during **First-Launch Onboarding**, switch anytime in **App Settings → Workspace Role (Search Prioritization)**, or tap the compact `Role:` quick-switch chip directly in the **Discover** header or **Universal Search**.
- **Soft Prioritization Only (Zero Lockout):** Matching role tools are boosted to the top of Universal Search results above a subtle **"Other Categories"** divider. No tool is ever hidden or locked out, and the existing **Recent & Pinned** strip remains completely intact.

### 2. App-Wide Copy-to-Clipboard Rollout
- **ColorLab (`SpectrumAndColorLabs.kt`):** Adds **`Copy Summary`** (compact GIA-aligned Hue/Tone/Saturation grade + cut/surround/ΔE00) and **`Copy Full Telemetry`** (CIE L*a*b* D65, OKLCH, Display P3, sRGB hex, gamut status, and optical metrics).
- **AML / KYC Companion (`AmlKycCompanionScreen.kt`):** Adds **`Copy Audit Snippet`** (strictly non-PII summary containing only structured codes, rails, amounts vs. user thresholds, advisory flags, vault pointers, and UTC timestamp) flagged with **`ClipDescription.EXTRA_IS_SENSITIVE = true`** on Android 13+ (API 33+) so clipboard previews mask sensitive output.
- **Consistent App-Wide Rollout:** Upgraded shared `CopyValue` / `copyTextToClipboard` helper with confirmation toasts and added consistent Copy actions across Trade Credit, Brokerage & Trade Contract, Multi-Lab Report Comparator, Trade Disclosure Checker, Opal Laboratory, Diamond Grading, Colored Stone Clarity, Colored Stone Valuation, Optics Lab, Trade Color Terms, and Calibrated Size & Weight.

### 3. AML / KYC Companion v2 — Offline Dealer Compliance Workbench
- **Dealer Profile & 4 Blank Branded PDF Form Templates (`AmlKycPdfGenerator.kt`):**
  - Enter your own company header, address, contact, trade/bourse membership, designated Compliance Officer, and optional arbitration clause once (via **Settings → Dealer Profile & AML Blank PDF Forms** or Tab 3 of AML/KYC).
  - Generate and share 4 offline Android `PdfDocument` templates with **all buyer/counterparty fields left completely blank** for offline pen signature or external eSign (zero buyer PII ever touches MineralAtlas):
    1. *B2B Trading Partner Verification Form*
    2. *Enhanced KYC / UBO & PEP Questionnaire*
    3. *Retail Cash & Estate Purchase Intake Sheet*
    4. *Annual Risk Assessment & Program Audit Checklist*
- **Scenario-Driven Dynamic Checklists & Hard-Lock Review Gating (`AmlKycCompanionEngine.kt`):**
  - Four transaction profiles (`B2B_DOMESTIC`, `B2B_INTERNATIONAL`, `RETAIL_DOMESTIC`, `RETAIL_INTERNATIONAL`) with scenario-specific required document codes (`CERT_OF_INCORP`, `RESALE_CERT`, `UBO_DECLARATION`, `AUTHORIZED_SIGNATORY_ID`, `SANCTIONS_EXTERNAL_SCREENING_LOG`, `GOV_ID_VAULT_REF`, `FORM_8300_EXTERNAL_REF`).
  - Three explicit item states: `MISSING`, `ATTACHED` (validated `vault:` pointer + optional ISO expiry date), or `WAIVED` (short non-PII reason code).
  - Hard-lock blocks `markScenarioDossierReviewed` while any required item is `MISSING` or any attached `vault:` document is expired, and enforces a valid non-expired `AuthenticatedSession` (`KYC_READ`/`KYC_WRITE`/`KYC_EXPORT`).
- **Split-Tender Multi-Rail & Optional User-Defined Rolling Window:**
  - Supports multi-leg split-tender transactions with independent optional per-rail user-defined thresholds (`USER_RAIL_THRESHOLD_EXCEEDED`), optional overall user threshold, and an optional user-defined rolling window (`N` days) summing saved snapshots for the same `Party Code` + currency (`USER_ROLLING_THRESHOLD_EXCEEDED`).
  - **Zero hardcoded statutory thresholds** and **zero automated legal compliance verdicts**.
- **Strictly Additive SQLite `v3 → v4` Migration, Immutable Snapshots & Expiry Staleness Alerts:**
  - New `app/src/main/assets/professional/schema_v4_upgrade.sql` adds 3 tables (`dealer_profile`, immutable append-only `aml_compliance_snapshot`, `aml_rolling_window_config`), 3 enforcement triggers (`v4_aml_snap_no_update`, `v4_aml_snap_no_delete`, `v4_aml_snap_reviewed_guard`), and 2 indexes (`54` total tables, `78` triggers).
  - Live staleness detection flags `DOCUMENT_EXPIRED_REVIEW_REQUIRED` automatically whenever the device clock passes any linked `vault:` document expiry date.
  - Full PBKDF2 + AES-256-GCM encrypted backup & restore compatibility (`ReviewedExportEngine` v4 container preserving v1/v3 restores).
- **Reviewed Compliance Dossier Export (PDF & JSON):**
  - Exports strictly non-PII reviewed dossiers stamped with `sessionId`, UTC timestamp, and mandatory footer: **`"Internal Workflow Record — Not a Statutory Filing"`**.

---

## Automated Verification Summary

- **Python Scientific & Schema Test Suite (`tools/science`):** `82 / 82` tests passed (including new `test_schema_v4_aml_v2.py` verifying lossless `v1 → v2 → v3 → v4` upgrade, rollback safety, 54 tables / 78 triggers, and append-only immutability + `USER_REVIEWED` triggers).
- **Kotlin / JVM Unit Tests (`testDebugUnitTest`):** `242 / 242` tests passed (including new `V180ReleaseFeaturesTest.kt` covering all 5 workspace roles, ColorLab summary & full telemetry, Android 13+ `EXTRA_IS_SENSITIVE` clipboard contract, Zero-PII input rejection, hard-lock review gating, expired session rejection, split-tender & rolling window evaluation, expiry staleness detection, all 4 Blank Branded PDF form templates, Reviewed Export stamping, and PBKDF2 + AES-256-GCM v4 backup/restore round-trip).
- **Android Lint (`lintDebug`):** Passed with zero errors.
- **Production APK Verification:** `apksigner` RSA-4096 signature verified, `aapt` package/version (`versionCode=62`, `versionName=1.8.0`) / zero new permissions / `usesCleartextTraffic=false` verified, ZIP integrity verified, zero Rapaport CSVs bundled.
