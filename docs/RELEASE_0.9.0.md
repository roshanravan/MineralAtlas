# MineralAtlas v0.9.0 Release Notes — Build 40

**Release Title:** Unified Professional Examination, Description, Condition & Provenance Workbench + Library-Discovered Scientific Enhancements  
**Version:** `0.9.0` (`versionCode = 40`, `versionName = "0.9.0"`)  
**Status:** Closed & Community Beta (Autonomously Authorized Continuous Development Sequence `v0.9.0` → `v0.9.5` → `v1.0.0`)  
**Branch:** `ag/examination-workbench-v090` (stacked on verified `v0.8.5` Build 39 `d409e4d`, Draft PR #38)  
**Previous Checkpoints Preserved:** Builds 17–39 untouched

---

## 1. Unified Professional Examination Workbench
- **Pure KMP-Ready Engine ([ExaminationWorkbenchEngine.kt](ExaminationWorkbenchEngine.kt)) & Offline Store/Exporter ([ExaminationWorkbenchStore.kt](ExaminationWorkbenchStore.kt), [ExaminationWorkbenchExporter.kt](ExaminationWorkbenchExporter.kt)):**
  - Supports **multiple gemstones** (`ExamGemstoneComponent`: role, qty, species/variety, Natural/Synthetic/Simulant/Undetermined status, shape/cut, measurements, weight & Observed/Measured/Estimated/Reported/Verified basis, RI/DR/SG/UV/spectrum notes, treatment observations, linked saved `UnifiedInclusionPlot`, unit cost/ct) AND **multiple precious-metal / structural components** (`ExamMetalComponent`: role, alloy, fineness ‰, gross & auto-computed fine metal grams, textual observed purity stamp & maker signature [zero hallmark image database], verification method, surface finish, plating observation, spot price/g) in one unified dossier.
  - **Construction, Style & Period Assessment:** Style category, setting style, manufacturing method, chain/clasp mechanism, candidate period + basis, revival/composite alert, linked directly to **Jewelry Design & Settings Atlas** and **Period ID Assistant**.
  - **Condition, Damage, Repairs & Alterations:** 6-area component condition matrix (`Excellent` through `Poor` / `Not Examined`), structured Damage Log (`12` categories + severity/location), and Repairs & Alterations Log (`10` types + evidence notes).
  - **User-Supplied Provenance & Local Attachments:** Acquisition source/date, prior owner/estate, lab report numbers, box/papers/invoices (explicitly tagged *User-Supplied / Unverified*), plus local offline Photo & PDF/Doc attachment copies (`OpenDocument` → `filesDir/workbench_media/`).
  - **Cost & Value Calculation Worksheet & Reports:** Computes exact gemstone count, `TCW`, total & per-alloy fine metal grams, itemized gemstone/metal/labor/overhead subtotals, total cost basis, explicit Markup `%` vs. implied Gross Margin `%`, generated Trade Description & Full Examination Dossier, multi-page printable **PDF** export, **Text** export, offline **JSON Backup & Restore**, and Android Share via `FileProvider` (`0` network permissions).
- **6-Tab Compose Workspace (`ExaminationWorkbenchScreen.kt`, `ExaminationWorkbenchPanels.kt`):** **Overview**, **Gemstones**, **Metals & Build**, **Condition**, **Provenance**, **Worksheet & Report** with direct launches into Identify, Inclusion Plotter, Weight Estimator, Precious Metals Lab, Design Atlas, and Period Assistant.

## 2. Library-Discovered Autonomous Scientific Improvements (`ScientificEnhancementsEngine.kt`)
Grounded directly in [SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md](SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md) and [FEATURE_DISCOVERY_REPORT.md](FEATURE_DISCOVERY_REPORT.md):
1. **Spectroscopy Unit & Raman Shift Converter** (4th tab **Units & Raman** in `OpticsLabScreen.kt`): exact CODATA `nm` ↔ `cm⁻¹` ↔ `eV` ↔ `THz` + Stokes Raman shift kinematics (`514.5`/`532`/`785`/`830 nm` lasers) + `10` gemological optical-center presets (`1332 cm⁻¹`, N3, NV⁰, NV⁻, SiV⁻, GR1, Cr³⁺ R1/R2, Corundum, Emerald, Quartz).
2. **Fresnel Reflectance (`R%`), Brewster Angle (`θ_B`) & Lapidary Minimum Pavilion Angle Guide** inside `CriticalAngleTool`.
3. **Hydrostatic Specific Gravity Water-Temperature (`15–30 °C` Kell/Tanaka) & Heavy-Liquid Density Presets** (with toxicity warnings) inside `GravityTool`.
4. **Absolute Knoop Indentation Hardness (`kg/mm²`)** added across all 10 standards in `MohsTool`.
5. **Melee Diamond Sieve-Size (`#000`–`#20`) ↔ `mm` ↔ Carat Reference** quick-fill chips inside `ParcelTool`.

## 3. Consolidated Reports & Persistent 12-State Library Analysis
- Added [CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md](CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md), [SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md](SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md), [FEATURE_DISCOVERY_REPORT.md](FEATURE_DISCOVERY_REPORT.md), and `tools/science/analyze_scientific_library.py` (with `test_scientific_library_analysis.py` verifying persistent 12-state lifecycle tracking across all `29,704` indexed unique resources and `43,923` live files on disk).

## 4. Verification & Signed Build 40 APKs
- **Tests:** `58 / 58` Python + `133 / 133` JVM (**191 / 191** PASSED); `lintDebug`: `0` errors.
- **Signing Cert SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`0` network permissions, `0` EPS, strict Private vs. Standard/Community Beta isolation).

| Edition | Signed Build 40 APK Path | Size | SHA-256 |
| --- | --- | --- | --- |
| **Standard** | `.local/releases/v0.9.0-build40/MineralAtlas-v0.9.0-build40-standard.apk` | `15,246,549 B` (`14.54 MB`) | `b1a73ea4b73325817c34e83d99521f015eaaa804e88ad9c88979b8ee571c52ef` |
| **Community Beta** | `.local/releases/v0.9.0-build40/MineralAtlas-v0.9.0-build40-community-beta.apk` | `15,246,549 B` (`14.54 MB`) | `f4ae51921691f75bf55f9e60bdc958adba6059f432bf7b0171afc9f55c06a738` |
| **Private Scientific** | `.local/releases/v0.9.0-build40/MineralAtlas-v0.9.0-build40-private-scientific.apk` | `186,430,607 B` (`177.79 MB`) | `0f8fc6a7d32f405e0d6f11bf968de1018b9dbc8a6a57a79283cded1b1c79372f` |
