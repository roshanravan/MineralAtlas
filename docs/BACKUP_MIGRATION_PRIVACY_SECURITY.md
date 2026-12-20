# MineralAtlas v1.5.0 — Backup, Restore, Migration, Privacy & Security Architecture

MineralAtlas is designed from the ground up as an **offline-first, zero-telemetry professional workstation**. No accounts, cloud sync servers, analytics SDKs, or background crash uploaders exist anywhere in the application.

---

## 1. Local Storage Architecture & Lossless Upgrade Path

### A. Legacy `v1.2.x` → `v1.3.0` (`schema_v1.sql`) Lossless Atomic Migration
Users upgrading from `v1.2.1` (Build 55) or earlier have their Examination Workbench dossiers stored in `SharedPreferences` (`dossiers_v1_json`). On first launch of `v1.3.0+`, `LegacyMigrationPlanner` performs a non-destructive, atomic migration into `mineralatlas_professional.db` (`PRAGMA foreign_keys = ON`):
1. Computes a **SHA-256 staging digest** of the legacy JSON payload.
2. Parses all dossiers without legacy `100`-dossier / `120`-entry caps, preserving unknown custom JSON fields in lossless extension columns.
3. Maps unknown legacy `ExamFactBasis` strings safely to `NotExamined` (never silently upgrading unknown data to `Observed`).
4. Audits all attached photo/document URIs and generates an explicit **Missing Media Report** if a user previously moved or deleted an external image file.
5. Commits inside a single SQLite transaction (`beginTransaction()` / `setTransactionSuccessful()`). Original `SharedPreferences` data is **never deleted** during migration so rollback remains safe.

### B. `v1.3.0` (`DB_VERSION = 1`) → `v1.5.0` (`DB_VERSION = 2`) Additive SQLite Upgrade
Upgrading to `v1.5.0` runs `assets/professional/schema_v2_upgrade.sql` additively inside `ProfessionalRecordStore.onUpgrade(db, 1, 2)`:
- **Zero destructive migrations:** No v1 table (`jewelry_item`, `stone_component`, `metal_component`, `examination_event`, `calculation_history`, `appraisal_assignment`, `dealer_inventory`, `memo_consignment`, `confidential_vault`, etc.) is dropped, renamed, or altered.
- **Additive v2 Tables (Cycle II Tracks 8–11):** Adds `operation_receipt`, `counterparty_credit_profile`, `credit_exposure`, `credit_payment`, `memo_conversion_link`, `brokerage_deal`, `brokerage_split`, `brokerage_agreement_version`, `brokerage_settlement_evidence`, `kyc_dossier`, `kyc_checklist_item`, `aml_transaction_review`, `lab_report_structured`, `lab_comparison_session`, and `lab_comparison_member`.
- **Android API 26+ Compatibility:** Avoids SQLite JSON1 extensions (`json_valid()`) that are unavailable on Android 8.0–9.0 system SQLite builds.
- **Database Integrity Triggers (`INSERT`, `UPDATE`, `DELETE`):** Enforces all 6 Cycle II hardening invariants directly inside SQLite triggers as well as Kotlin repositories (blocking direct `INSERT` into `settled`/`user_reviewed`/`paid`, blocking premature `paid` transitions, blocking tampering/deletion of settled deals, paid exposures, reviewed KYC checklists, and referenced lab reports).

---

## 2. Confidentiality, Encryption & Cloud-Backup Isolation

### A. Hardware-Backed Local Confidential Vault (`AndroidKeyStore` AES-256-GCM)
- Sensitive confidential payloads (internal cost bases, confidential counterparty details, KYC identity evidence references, and optional Rapaport subscriber credentials in Diamond Price Calculator) are encrypted locally using **AES-256-GCM** with hardware-backed keys managed by **`AndroidKeyStore`**.
- **Zero-Free-Text AML/KYC Isolation (`Gap 4`):** Unprotected Cycle II AML/KYC tables contain **zero free-text columns**. Party and jurisdiction fields enforce strict uppercase code tokens (`[A-Z0-9_-]{2,24}` via `NOT GLOB '*[^A-Z0-9_-]*'`), checklist/advisory fields accept closed enums only, and all sensitive records live exclusively behind validated `vault:*` encrypted references.
- **Authenticated Session Scope (`Gap 6`):** Reading, writing, or exporting KYC dossiers requires an active, non-expired local `AuthenticatedSession` carrying explicit scopes (`KYC_READ`, `KYC_WRITE`, `KYC_EXPORT`).

### B. Android Backup & Device Transfer Exclusions
- `AndroidManifest.xml` sets **`android:allowBackup="false"`** alongside explicit `fullBackupContent` and `dataExtractionRules` exclusions so Android Auto Backup and cloud device transfers **never** silently upload `mineralatlas_professional.db`, encrypted vault tables, or saved subscriber credentials to third-party cloud servers.

---

## 3. Reviewed Redacted Exports & Encrypted Full Backups

### A. Profile-Based Reviewed Exports (`C04` / `C06`)
When exporting a dossier or appraisal summary from **Examination Workbench** (7 export profiles):
- **`C04` Scalar-Only Allowlist:** Client-facing and insurance-facing profiles strip internal acquisition cost, dealer margin, confidential vault keys, and private memo/credit terms by strict structural allowlist (never blacklist).
- **`C06` Explicit Free-Text Review Gate:** User-authored remarks are presented for explicit review confirmation before generating external PDF or JSON files.
- **Brokerage Split Confidentiality:** External **Brokerage & Trade Contract** summaries hide internal co-broker percentage splits by default.

### B. Passphrase-Encrypted Offline Full Backups & Restore
To move your complete professional workstation data safely to a new Android device:
1. Open **Examination Workbench → Backup & Restore → Create Encrypted Backup**.
2. Enter a strong user passphrase (minimum recommended length ≥ 14 characters).
3. MineralAtlas derives a 256-bit key via **PBKDF2-HMAC-SHA256** with a fresh random salt and encrypts the full database export + manifest checksum using **AES-256-GCM**.
4. Save the `.mabackup` file via Android's Storage Access Framework (SAF) to your own encrypted drive or local storage.
5. **Restore:** On the target device, select **Restore Encrypted Backup**, choose the `.mabackup` file, enter the passphrase, inspect the pre-restore integrity & record-count preview, and confirm atomic restore.

> **Key Recovery Warning:** Because MineralAtlas has zero servers or escrow keys, **a forgotten backup passphrase cannot be recovered**. Store your backup passphrase in a trusted offline password manager.
