# Track 5 Tutorial: Shared Jewelry Record & Cross-Tool Calculation Transfers

- **Database Engine:** `mineralatlas_professional.db` (SQLite `DB_VERSION = 2`, `PRAGMA foreign_keys = ON`, additive `schema_v1.sql` + `schema_v2_upgrade.sql`, Android API 26+ safe).
- **Access Paths:** **Examination Workbench**, **Dealer Inventory, Memo & Consignment**, **Opal Laboratory**, **Advanced Spectroscopy**, **Weight Estimator**, **Diamond Price Calculator**, **Precious Metals Lab (60 calculators)**, **Diamond Recut Planner**, and Cycle II tracks (**Trade Credit**, **Brokerage**, **AML/KYC**, **Multi-Lab Comparator**).

---

## 1. Why the Shared Jewelry Record Exists

Prior to `v1.3.0`, Examination Workbench dossiers lived in a single `SharedPreferences` JSON key (`dossiers_v1_json`) with practical size caps (`100` dossiers / `120` entries), and calculator results had to be manually retyped across tools. The **Shared Jewelry Record** solves both problems:

1. **One Canonical Item Record (`jewelry_item` + `stone_component` + `metal_component`):** An examined ring, loose sapphire, or diamond parcel is created once and referenced consistently across Examination Workbench, Appraisal Companion, Opal Lab, Spectroscopy, Dealer Inventory/Memo/Consignment, Trade Credit, Brokerage, and Multi-Lab Report Comparator.
2. **Lossless Atomic Legacy Migration (`LegacyMigrationPlanner.kt`):** On first upgrade from `v1.2.x`, existing legacy dossiers are verified with SHA-256 staging, migrated transactionally into SQLite with zero record truncation, all unknown/custom JSON fields preserved, and missing photo/attachment URIs audited into a clear report — while leaving original `SharedPreferences` untouched as a safety backup.
3. **Append-Only Calculation History (`C03` — `CalculationTransferAdapter.kt`):** Calculations sent from **Gemstone Weight Estimator**, **Diamond Price Calculator**, **Precious Metals Lab**, or **Diamond Recut Planner** are appended immutably with an idempotency key, formula inputs, timestamp, and explicit calculation basis (`CALCULATED` or `MODELED ESTIMATE`) — never silently overwriting earlier bench measurements.
4. **Honest Fact Basis Separation:** Every observation carries an explicit `ExamFactBasis` (`Observed`, `Measured`, `Estimated`, `Reported`, or `NotExamined`). Unknown legacy basis strings fail safely to `NotExamined` rather than silently becoming `Observed`.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Shared Jewelry Record inside Unified Professional Examination Workbench (Android API 36, Build 57 Full Edition, Airplane Mode)](../illustrated/screenshots/v150-05-shared-record.webp)

*Shared Jewelry Record inside Unified Professional Examination Workbench (Android API 36, Build 57 Full Edition, Airplane Mode)*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A jeweler appraises a mounted emerald-and-gold pendant without unmounting the stone, using three calculators and linking every result to one Shared Jewelry Record.

### Walkthrough in MineralAtlas
1. **Create Shared Record:** Open **Examination Workbench** → Tap **New Record** → Title: `"18K Yellow Gold Emerald Pendant (Synth-05)"`.
2. **Transfer Mounted Weight Estimate (`C03`):**
   - Open **Gemstone Weight Estimator** (`Toolkit.Carats`), select `Emerald (SG 2.72)`, `Emerald Cut`, dimensions `8.40 × 6.50 × 4.35 mm`, depth correction `+5%`.
   - Result: `1.64 ct` (`MODELED ESTIMATE — mounted stone`).
   - Tap **Save / Transfer to Shared Record** → Select `"18K Yellow Gold Emerald Pendant (Synth-05)"` → Stored as an append-only calculation event with exact dimensions, SG, formula coefficient, and `Estimated` basis.
3. **Transfer Precious Metal Content (`C03`):**
   - Open **Precious Metals Lab → Precious Metal Purity & Melt Value**, enter gross weight `6.80 g` minus estimated stone mass (`1.64 ct = 0.328 g`) = `6.47 g` of `18K (750)` gold.
   - Fine gold content = `6.47 × 0.750 = 4.8525 g`.
   - Tap **Transfer to Shared Record** → Logged alongside the weight calculation with zero overwrite.
4. **Verify Cross-Module Continuity:**
   - Open **Dealer Workbench** or **Brokerage & Trade Contract** → The same canonical item (`SKU / item_id`) appears with its linked stone weight, alloy purity, and examination dossier ready for memo, consignment, or brokerage workflows.

---

## 3. Data Integrity Rules

- **Foreign Keys Always Enforced:** `PRAGMA foreign_keys = ON` is applied on every SQLite connection open.
- **Additive Schema v1 → v2 Upgrade:** Upgrading from `v1.3.0` (`DB_VERSION = 1`) to `v1.5.0` (`DB_VERSION = 2`) executes `schema_v2_upgrade.sql` additively without dropping or mutating any existing v1 table or row.
- **Strict Backup & Vault Isolation:** See [Backup, Restore, Migration, Privacy & Security Architecture](../BACKUP_MIGRATION_PRIVACY_SECURITY.md) for `AndroidKeyStore` AES-256-GCM encryption and PBKDF2 export details.
