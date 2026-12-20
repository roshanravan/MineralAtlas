# MineralAtlas v1.3.0 (Build 56) — Professional Workstation Update

**Release Type:** Official Stable Public Release (Single Unified **Full Edition** APK)  
**Application ID:** `com.roshanravan.mineralatlas`  
**Version:** `1.3.0` (`versionCode = 56`)  
**Minimum Android:** Android 8.0 (API 26) · Target SDK 36  
**Signing Certificate (Permanent RSA-4096 SHA-256):** `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

---

## What's New in v1.3.0 (Production020 — All 7 Approved Tracks)

### 1. Shared Jewelry Record & Lossless Legacy Migration (`schema_v1.sql`, `ProfessionalRecordStore.kt`, `LegacyMigrationPlanner.kt`)
- Introduced a dedicated offline transactional SQLite professional database (`mineralatlas_professional.db`, `PRAGMA foreign_keys = ON` per connection, zero `json_valid()` calls for API 26 compatibility) completely separate from read-only scientific assets (`ScienceRepository`).
- Implemented atomic, idempotent, SHA-256-verified lossless migration from legacy `mineralatlas_exam_workbench/dossiers_v1_json`: preserves original `SharedPreferences` untouched, removes legacy `100`/`120` truncation caps, preserves unknown fields and linked inclusion plot IDs, audits local `workbench_media` files for missing attachments, and activates SQLite only after verification passes.
- Fixed unknown `ExamFactBasis` coercion so unknown basis values never silently become `Observed` (mapped to `NotExamined`).
- Added hardware/TEE-backed **AndroidKeyStore AES-256-GCM** confidential vault (`confidential_vault`) for sensitive internal notes, plus explicit cloud-backup and device-transfer exclusion (`allowBackup="false"`, `backup_rules.xml`, `backup_legacy.xml`).

### 2. Cross-Tool Calculation Transfers (`CalculationTransferAdapter.kt` — QA017C Gate `C03`)
- Added immutable, append-only, idempotent `calculation_event` persistence linking **Gemstone Weight Estimator**, **Diamond Price Calculator**, **Precious Metals & Jeweler's Lab (60 calculators)**, and **Diamond Recut & Yield Planner** directly to any Shared Jewelry Record without ever overwriting measured values.

### 3. Reviewed Export Profiles & Passphrase-Encrypted Full Backups (`ReviewedExportEngine.kt`, `ExaminationWorkbenchExporter.kt` — QA017C Gates `C04` & `C06`)
- Added 7 purpose-specific export profiles (`ClientExamination`, `TradeDescription`, `MemoDocument`, `ConsignmentDocument`, `InternalCommercialWorksheet`, `AppraisalDocumentation`, `ProtectedFullBackup`) enforcing scalar-only allowlists at the export boundary (`C04`) and explicit user-reviewed free-text only (`C06`, default empty).
- Client and Trade Description exports automatically strip internal costs, margins, counterparties, acquisition sources, and unreviewed notes.
- Added PBKDF2-HMAC-SHA256 + AES-256-GCM passphrase-protected full backup export/restore and automatic cache cleanup of temporary exported files.

### 4. Opal Laboratory (`OpalLabEngine.kt`, `OpalLabScreen.kt` — QA017C Gate `C12`)
- Dedicated offline Opal observation workbench separating scientific silica structure (`Opal-A`, `Opal-CT`, `Opal-C`) from commercial descriptions (`Black`, `Dark`, `Light/white`, `Crystal`, `Fire`, `Boulder`, `Matrix`, `Common`).
- Uncalibrated N1–N9 neutral body tone reference guide with explicit display/origin disclaimers, explicit brightness scale polarity (`1–5` / `1–7` increasing/decreasing), **C12 play-of-color vs. matrix pattern separation**, hydrophane non-immersion safety guardrail (`CONF-OP-005`), original clean-room schematic cross-sections (`Solid`, `Boulder`, `Doublet`, `Triplet`), and Shared Jewelry Record persistence.

### 5. Advanced Spectroscopy Companion (Extended Optics Lab — `AdvancedSpectroscopyEngine.kt`, `AdvancedSpectroscopyPanel.kt` — QA017C Gate `C11`)
- Extended existing **Optics Lab** (`Toolkit.OpticsLab`) with a 5th tab covering 7 analytical modalities: **Raman**, **FTIR**, **PL**, **UV-Vis-NIR**, **LIBS**, **EDXRF**, and **XRD**.
- Added local user XY spectrum file importer (`.txt`/`.csv`/commented `.rruff`) with strict **C11 modality-specific axis validation** (negative anti-Stokes Raman shifts permitted, negative wavelength/wavenumber/energy rejected, XRD `0..180°`, NaN/Infinity rejected, compressed JCAMP-DX clearly rejected).
- Unfiltered local maxima detector, curated reference bands preserving known spectral ambiguities (`3309`/`3543 cm⁻¹` corundum OH; `SiV⁻` `737 nm` diamond), COD unit-cell metadata separated from measured spectra, Instrument Selection Advisor, and zero bundled third-party RRUFF curves.

### 6. Trade Disclosure & Misnomer Checker (`TradeDisclosureEngine.kt`, `TradeDisclosureScreen.kt` — QA017C Gate `C08`)
- Scoped strictly to **U.S. FTC 16 CFR Part 23** advisory principles (15 rules `T1–T4`, `G1–G4`, `P1–P2`, `M1–M3`, `R1–R2`) plus **C08 treatment-vs-description contradiction detection** and 13 common gemstone/pearl/metal misnomer cautions.
- Integrated standalone and inside Examination Workbench (`Appraisal & Export` tab) with explicit non-legal-advice and international-standards-gated disclaimers.

### 7. Professional Appraisal Companion & Dealer Inventory / Memo / Consignment Workbench (`ExaminationWorkbenchProPanels.kt`, `DealerWorkbenchScreen.kt`, `DealerLedger.kt` — QA017C Gate `C10`)
- Extended Examination Workbench with structured Appraisal Assignments, Intended Users, Scope of Work, Effective Dates, Limiting Conditions, Market Comparable Evidence, and strictly **human-entered** valuation snapshots (explicitly gated against USPAP/ASA/NAJA/IVS compliance claims; zero auto-generated appraisal opinions).
- Added **Dealer Workbench** (`Toolkit.DealerWorkbench`) atop the Shared Jewelry Record using exact integer minor currency units (`Long`) and milli-carats (`milliCt`), atomic **C10** stock allocation with unknown-weight manual gating, incoming/outgoing memos and consignments, partial parcel sales/returns, reconciled trade-closure guards, exact settlement/commission math with explicit rounding, and strict separation of legal ownership shares from append-only physical custody trails.

### 8. Existing Tool Enhancements (`TrackGEnhancements.kt`) & Full App Integration
- Added 30 clean-room factual taxonomy supplements (fur clips, tie bars/tacks, hair ornaments, chain styles, earring backs including La Pousette, security clasps, pearl stringing methods, misnomer cautions) and conditional examination field templates.
- Registered all 5 new destinations in **Universal Tool Finder** (`95` total registered features), **Help Center** (`100%` feature coverage verified by `HelpCoverageAuditor`), **Gemology**, **Jewelry**, and **Tools** workspaces while preserving the 5-tab bottom bar and all 4 default homepage Pinned Tools.

---

## Automated Verification Summary

- **Kotlin / JVM Unit Tests (`:app:testDebugUnitTest`):** `201 / 201` passed (`100%`), including all `Production019E` (`15`), `Production019F` (`8`), and `QA017C` (`C03`, `C04`, `C06`, `C08`, `C10`, `C11`, `C12`) native acceptance checks.
- **Python Scientific & SQLite Schema Tests:** `76 / 76` passed (`test_professional_schema.py` + all existing suites) + `7 / 7` `Production019D/test_migration.py` passed (`284 / 284` total automated tests).
- **Android Lint (`:app:lintDebug`):** `0` errors.

---

## Honest Scope Limitations & Cycle II Status

- **Advisory & Documentation Scope Only:** MineralAtlas is not a legal compliance engine, official gemological certificate issuer, USPAP/ASA/NAJA/IVS appraisal certifier, or calibrated laboratory instrument.
- **International Standards Gated:** Full-text AGTA, CIBJO, LMHC, USPAP, ASA, NAJA, and IVS standards are not bundled.
- **Cycle II Tracks (8–11 — Trade Credit, Brokerage/Contract, AML/KYC, Multi-Lab Comparator):** Explicitly deferred from v1.3.0 because authorized `CP137` research/handover materials are not locally present and private checkpoint archives are not imported without separate handover authorization. The `schema_v1.sql` data model (`party`, `trade`, `lab_report`, `item`, `history_event`, `meta`) is cleanly structured for additive v2 migration when Cycle II is authorized and verified.
- **Physical Device Verification:** Automated JVM, Python SQLite, Lint, APK signature, and manifest/asset verification were executed in this environment; interactive physical Android device testing was not performed because no device was attached.
