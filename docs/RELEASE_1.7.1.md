# MineralAtlas v1.7.1 (Build 60 — Full Edition) Release Notes
## Responsive UI & Compatibility Update

**Target Edition:** Unified Official **Full Edition** (`com.roshanravan.mineralatlas`, `versionName = "1.7.1"`, `versionCode = 60`)  
**Release Status:** **Official Stable Production Release**  
**Upgrade Path:** Lossless in-place upgrade from `v1.7.0` (Build 59), `v1.5.0` (Build 57), internal Build 56, and `v1.2.1` (Build 55) using the identical permanent RSA-4096 production signing certificate. No uninstall or data reset required; all SQLite v3 dossiers, vaults, preferences, plots, saved calculations, and Cycle II records are preserved untouched.

---

## What's Fixed & Improved

### 1. Fancy Color Diamond Laboratory — Physical-Device Fix (`FancyDiamondLabScreen.kt`)
- **Fixed vertical disclaimer wrapping:** Replaced the unweighted `Row(Arrangement.SpaceBetween)` pairing `"GIA 27-Hue Circle & Special Categories"` with `"Illustrative only"` with measurement-driven `AdaptiveHeaderActionRow` + `NoWrapLabel`, eliminating vertical character-by-character text wrapping observed on portrait phones (including OnePlus 8T) and elevated accessibility font scales.
- **Interpreter & G&G Study Responsiveness:** Added `Modifier.weight(1f)` to the `"Description & Shorthand Interpreter"` heading beside its contextual reference icon, switched its `NomenclatureSystem` chips to `ResponsiveChipFlow`, and upgraded G&G study breakdown rows to `AdaptiveLabelValueRow`.

### 2. New Measurement-Driven Responsive Primitive (`ResponsiveLayout.kt`)
- Introduced **`AdaptiveLabelValueRow`** backed by Compose `TextMeasurer` and deterministic pure-Kotlin planner **`shouldUseInlineLabelValue()`**, automatically rendering labels beside single-line `NoWrapLabel` values when container width and effective font scale permit, and stacking cleanly on narrow phones (`320–411 dp`) or `1.3×–1.5×` accessibility font scales.
- Extended **`NoWrapLabel`** with optional explicit `color` support for muted disclaimers and metric highlights.

### 3. Application-Wide Responsive UI Audit & Fixes (10 Screens, 20+ Confirmed Instances)
- **`OpticsLabScreen.kt`:** Upgraded `"Side-by-Side Spectroscope View"` + scale `FilterChip` and `"Eyepiece Scale (Contact Liquid Limit 1.81)"` + polarizer `FilterChip` headers to `AdaptiveHeaderActionRow`.
- **`PearlLabScreen.kt`:** Added `Modifier.weight(1f)` to `"Professional Description Builder"`, `"Pearl Weight Estimator"`, and `"Professional Strand Calculator"` headers; switched `PearlDescriptionStyle` and Forward/Reverse weight chips to `ResponsiveChipFlow`; upgraded Pearl study breakdown rows to `AdaptiveLabelValueRow`.
- **`ExaminationWorkbenchProPanels.kt`:** Upgraded `"Structured Color & Cut-Optics Sheet (v3)"` + `"Record / Edit"` button header to `AdaptiveHeaderActionRow`.
- **`color/ColoredStoneValuationPanel.kt`:** Upgraded `"User-Defined Adjustment Rules"` + `"Add Rule"` button header to `AdaptiveHeaderActionRow`.
- **`PreciousMetalPriceRef.kt`:** Upgraded `"Market Reference (Manual Entry · Not a Live Quote)"` + `"Local override"` header to `AdaptiveHeaderActionRow`.
- **`BirthstonesTraditionsScreen.kt`:** Upgraded gemstone Mohs/durability rows to `AdaptiveLabelValueRow`, Gift Finder recommendation headers to `AdaptiveHeaderActionRow`, and symbolism card titles to `Modifier.weight(1f)`.
- **`DiamondPriceWorkbenchComponents.kt`:** Upgraded all 7 Benchmark $/ct, Benchmark Total, Discount/Premium, Adjusted $/ct, Adjusted Total, Gross Profit, and Net Profit (with expenses) rows to `AdaptiveLabelValueRow`.
- **`TestingAssistantScreen.kt` & `AboutHubScreens.kt`:** Upgraded test-case header/status rows and identification catalog property-count rows to `AdaptiveLabelValueRow`.

### 4. Version Synchronization & Preserved Capabilities
- Synchronized `v1.7.1 (Build 60)` across Android build config, in-app What's New (`HelpRegistry.kt`), About Version History (`AboutHubScreens.kt`), README, Feature Catalog, User Guide, Changelog, Roadmap, and the official website.
- Preserves all `v1.7.0` GemColor scientific engines (`WP-01`–`WP-07`), watertight 7-cut `303`-facet visualizer, SQLite v3 (`51` tables, `75` triggers), encrypted backup/restore, and all 11 existing professional tracks.

---

## Installation & Upgrade Instructions

1. Download **`MineralAtlas-v1.7.1-full.apk`** and optionally verify its SHA-256 against **`MineralAtlas-v1.7.1-full.apk.sha256`**.
2. Open the APK on Android 8.0+ (API 26+) to install directly over any prior permanently signed MineralAtlas Full Edition release (`v1.0.0`–`v1.7.0`) without uninstalling or losing user data.
3. Obtainium users tracking `https://github.com/roshanravan/MineralAtlas` with filter `MineralAtlas-.*-full\.apk$` and in-app Update Checker users (`Settings → App Updates`) receive `v1.7.1` automatically.

---

## Build, Signing & Verification Receipts (Build 60)

| Check | Result |
|---|---|
| **APK Filename** | `MineralAtlas-v1.7.1-full.apk` (Unified Official Full Edition) |
| **Package / Version** | `com.roshanravan.mineralatlas` · `versionName = "1.7.1"` · `versionCode = 60` (`minSdk 26`, `targetSdk 36`, `compileSdk 36`) |
| **APK Size** | `184,036,985` bytes (`175.51 MiB`) |
| **APK SHA-256** | `43558ac07c0f8a2475304d87775950fc673aacd79387d8fdbb77a6b0c205e441` |
| **Permanent Production Signing** | `apksigner verify` PASS (APK Signature Scheme v2 + v3; RSA-4096 cert SHA-256 `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` — byte-for-byte identical to `v1.7.0` Build 59 & prior Full releases) |
| **Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (zero new permissions; zero `CAMERA`) |
| **Bundled Assets** | `7,902` assets (`4,596` cuts, `1,633` photos, `1,633` thumbnails; `0` uncleared dataset leaks; `0` `WP-08` DEX classes) |
| **Kotlin/JVM JUnit Suite** | `231 / 231` tests across `47` suites PASSED (`0` failures, `0` errors) |
| **Python Scientific & SQLite v3 Suites** | `81 / 81` tests PASSED (`tools/science/test_*.py`) |
| **Android Lint (`:app:lintDebug`)** | `BUILD SUCCESSFUL` (`0` errors) |
| **Android Emulator Runtime Verification** | GitHub Actions Linux KVM Android API 35 (`android.yml`: `debug`, `dictionary-search`, `verify_v101_ui.py`, and `verify_v171_responsive_ui.py` BEFORE `v1.7.0` vs. AFTER `v1.7.1` across Light/Dark, `1.0×`/`1.3×`, Portrait/Landscape) |

---

## Preserved Governance, Licensing & Non-Blocking Scientific Limitations

- **`WP-08` (`PhotoColorAnalyzerEngine`):** Strictly `RESEARCH ONLY` (disabled/excluded from production per `DEC-06`, `VAL-04`, `VAL-07`, `AUTH-PHOTO`).
- **`VAL-01` (RIT MCSL Munsell tables) & `VAL-02` (CIE 1931 2° `CC BY-SA 4.0` CSVs):** Not bundled in APK and not committed to Git.
- **`VAL-03` (External `GG`/`FGA`/`DGA` Visual Review), `VAL-05` (Physical Android API 26 / SQLite 3.19 runtime check), `VAL-06` (Measured UV-Vis-NIR gemstone CSVs), `VAL-08` (Commercial colored-stone pricing feeds — permanently deferred), & Cycle II / Production020 Gates:** Preserved honestly disclosed and disabled where applicable.
- **Unfinished R&D Scope Excluded:** No unfinished features from Project A (Professional Gemology & International Trade), Project B (Horology & Watch Intelligence), or Project C (Numismatics & Bullion Intelligence) are included.
