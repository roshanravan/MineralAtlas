# MineralAtlas v1.7.0 (Build 58 — Full Edition) Release Notes

**Target Edition:** Unified Official **Full Edition** (`com.roshanravan.mineralatlas`, `versionName = "1.7.0"`, `versionCode = 58`)  
**Release Status:** **Implementation & Verification Candidate — Pending Final Owner Publication Approval**  
**Upgrade Path:** Lossless in-place upgrade from `v1.2.1` (Build 55), internal Build 56, and `v1.5.0` (Build 57), preserving all existing user dossiers, calculations, vaults, and Cycle II records (`SQLite v1 → v2 → v3` and `v2 → v3`).

---

## Highlights — Consolidated GemColor Science Integration (`WP-01`–`WP-07`)

1. **Shared Pure-Kotlin Colorimetry Engine (`WP-01`):**
   - CIE 15:2018 XYZ / xyY / CIELAB / CIELCh, Sharma et al. (2005) CIEDE2000 (34/34 test pairs verified, max error `4.95e-5`), Bradford CAT, W3C CSS Color 4 OKLab/OKLCH (`< 1e-14` white residual), IEC 61966-2-1 sRGB & API 26+ Display P3 gamut mapping (`gamutDeltaE00`), ASTM D1535-08 neutral Munsell gray (`N1–N9`), analytical Planckian Illuminant A (`T = 2855.54 K`), and strict 8-rule `validateSpectrumInput()`.
   - Zero new Gradle runtime dependencies added (preserves exact 6-dependency lean Android footprint).
2. **Watertight 7-Cut Procedural Gemstone Visualizer (`WP-04`):**
   - Corrected inner-crown tessellation gaps across Round Brilliant, Oval, Cushion, and Pear cuts (**303 closed facets across 7 cuts**, **0 KB raster assets**, verified **0 interior background-bleed holes** across every cut).
   - Shared hardware-accelerated `ProceduralGemFacetCanvas` integrated into **`ColorLab`**, **`CutLibrary`** (optional Perceptual Color & Optics Preview), **`ColoredStoneClarityScreen`** (upgraded Cutting Quality Evaluator), **`ExaminationWorkbench`**, **`OriginsPhenomena`**, and **`AdvancedSpectroscopy`**.
3. **Upgraded `ColorLab`, `FancyDiamondLab`, `OpalLab` & `PearlLab` (`WP-02`, `WP-03` + Optional Visual Enhancements):**
   - **`ColorLab`:** 31 GIA-aligned colored-stone hues, Tone `0–10`, Saturation `1–6` (warm `Brownish` vs. cool `Grayish`), live pairwise CIEDE2000 ($\Delta E_{00}$) across pinned swatches, expandable Cut-Optics Simulator (windowing/extinction/RI $\theta_c$), Munsell `N6` (`N5`/`N7`/Theme) neutral viewing surround, and Display P3 / out-of-sRGB gamut badge.
   - **`FancyDiamondLab`:** Quantitative CIELAB/OKLCH coordinates, `CompareTab` $\Delta E_{00}$ / $\Delta L^*$ / $\Delta C^*$ / $\Delta h^\circ$ telemetry, and Munsell `N6` surround while keeping `FancyDiamondEngine.kt` (`27+5` hues, strict `Fancy Red`/`White`/`Black`) authoritative.
   - **`OpalLab` & `PearlLab`:** ASTM D1535-08 perceptual `N1–N9` neutral grayscale on a Munsell `N6` mat (with relative luminance `%`) and neutral `N6` viewing surround toggle for Pearl Color previews.
4. **Additive SQLite `schema_v3_upgrade.sql` & Structured Examination Color Grading (`WP-05`):**
   - Reconciled cleanly on top of Cycle II's `schema_v2_upgrade.sql`: **`47 → 51` DDL tables**, **`71 → 75` triggers**, **`4` indexes**, `DB_VERSION = 3`, `meta.schema_version = '3'`, 100% API 26 (`SQLite 3.19+`) safe with deterministic Gregorian leap-year calendar & 157 ISO 4217 currency checks plus `currency_minor_digits` parity with Cycle II and optional `lab_report_id` cross-link with Track 11.
   - Collapsible **Structured Color & Cut-Optics Sheet (v3)** inside `ExaminationWorkbenchProPanels.kt`, C04/C06 scalar allowlist integration in `ReviewedExportEngine` (PDF/TXT/JSON), and PBKDF2 + AES-256-GCM encrypted backup/restore support for v3 records (zero `confidential_vault` leakage).
5. **Embedded Color-Change, Pleochroism & Spectral Pre-Flight (`WP-06`):**
   - Interactive **Dual-Illuminant Color-Change Simulator (`D65`/`D55 → CIE A`)** and **Polarized Pleochroism Dial (Malus $\cos^2\theta / \sin^2\theta$)** embedded inside `OriginsPhenomena` and `OpticsLab` / `AdvancedSpectroscopy` (no standalone Virtual Dichroscope screen).
   - 8-rule `validateSpectrumInput()` pre-flight diagnostics for `uvvisnir` uploads.
6. **Local Private Colored-Stone Valuation Ledger (`WP-07`):**
   - User-private & auction-comparable colored-stone brackets (`carat_range` & `calibrated_mm`), user-defined adjustment rules (`[500..50,000] bp`), overflow-checked exact integer minor-unit arithmetic (`CheckedMoneyMath` + `CurrencySpec`), quote staleness detection, and immutable `calculation_event` audit snapshots inside `DealerWorkbenchScreen`. Ships **zero** commercial prices or fabricated market multipliers (`DEC-08`).

---

## Preserved Governance, Licensing & Unresolved Validation Gates

- **`WP-08` (`PhotoColorAnalyzerEngine`):** Held strictly **`RESEARCH ONLY` (disabled in production; verified `0` production files and absent from compiled APK DEX)** per `DEC-06` pending physical 3-phone + ColorChecker + 10–15 gemstone study (`VAL-04`), formal IP FTO clearance (`VAL-07`), and explicit `AUTH-PHOTO`.
- **`VAL-01` (RIT MCSL Munsell `all.dat`/`real.dat`):** Not bundled (`RIT_MUNSELL_TABLE_CLEARED = false`); core CIE/OKLCH/CIEDE2000/Display P3 engine operates with 0 KB restricted data.
- **`VAL-02` (CIE 1931 2° CMF + D65/D55 `CC BY-SA 4.0` CSVs):** Not bundled (`CIE_CC_BY_SA_DATASET_CLEARED = false`); CIE CSV spectral color-change integration remains visibly gated pending license clearance.
- **`VAL-03` (External `GG`/`FGA`/`DGA` Gemologist Review):** Gap-free neutral Munsell-N6 demonstration sheets regenerated under `docs/illustrated/gemcolor/` (`01_perceptual_31hue_tone_sheet_N6.png`, `02_facet_optics_colorchange_pleochroism_N6.png`, `03_all_7_cuts_watertight_audit_N6.png`) for independent review.
- **`VAL-05` (Android API 26 / SQLite 3.19 Physical/Emulator Check):** Verified statically (`0` non-deterministic `CHECK` functions, pure integer Gregorian leap-year validation) and on desktop SQLite 3.50.4; physical/emulator API 26 runtime check remains open.
- **`VAL-06` (Real Measured UV-Vis-NIR Gemstone CSVs):** Recommended prior to enabling `VAL-02`-gated spectral integration.
- **`VAL-08` (External Commercial Colored-Stone Pricing Feeds):** Permanently **DEFERRED**.
- **Cycle II & Production020 Gates:** All unverified lab tolerances, statutory AML thresholds, automated compliance verdicts, and non-bundled full-text standards (AGTA, CIBJO, LMHC, USPAP, ASA, NAJA, IVS) remain disabled/disclosed.

---

## Build, Signing & Verification Receipts (Build 58)

| Check | Result |
|---|---|
| **APK Filename** | `MineralAtlas-v1.7.0-full.apk` (Unified Official Full Edition) |
| **Package / Version** | `com.roshanravan.mineralatlas` · `versionName = "1.7.0"` · `versionCode = 58` (`minSdk 26`, `targetSdk 36`, `compileSdk 36`) |
| **APK Size** | `184,020,595` bytes (`175.50 MiB`; `+167,971` bytes / `+164.0 KB` vs. `v1.5.0` Build 57 `183,852,624` bytes) |
| **APK SHA-256** | `248f602f5d38e2d824fd830ad93723436d58fefc922a0ea0de999b485e98620d` |
| **Permanent Production Signing** | `apksigner verify` PASS (APK Signature Scheme v2 + v3; RSA-4096 cert SHA-256 `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` — byte-for-byte identical to Build 57) |
| **Permissions (`aapt2 dump badging`)** | `INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (identical to Build 57; zero new permissions, zero `CAMERA`) |
| **Bundled Assets & Hygiene** | `7,902` assets (`+1`: `assets/professional/schema_v3_upgrade.sql`); `0` uncleared dataset leaks; `0` `PhotoColorAnalyzer` classes in APK DEX |
| **Kotlin/JVM JUnit Suite** | `228 / 228` tests across `47` suites PASSED (`0` failures, `0` errors, `0` skipped) |
| **Python Scientific & SQLite v3 Suites** | `81 / 81` tests PASSED (`tools/science/test_*.py`, including `test_schema_v3_gemcolor.py`); `B9` atomic `v2→v3` rollback SHA-256 identical; `17 / 17` negative guards aborted cleanly |
| **Android Lint (`:app:lintDebug`)** | `BUILD SUCCESSFUL` (`0` errors) |
| **Website Build (`docs/illustrated/website/build.py`)** | Verified clean (`87` features, `60` calculation modes, `246` screenshots, `103` video entries) |
| **Local API 36 Emulator Upgrade Test** | Blocked in automated agent shell by Windows host WHPX `E_ACCESSDENIED (hr=80070005)` (not falsely marked passed; ready for owner desktop ADB/emulator or physical-device spot check before publication) |
