# MineralAtlas v0.9.5 Release Notes — Build 41

**Release Title:** Public Release Preparation (Dataset Verification, Routing Integrity, Accessibility & Offline Portability Audit)  
**Version:** `0.9.5` (`versionCode = 41`, `versionName = "0.9.5"`)  
**Status:** Public Release Preparation Candidate  
**Branch:** `ag/public-release-prep-v095` (stacked on verified `v0.9.0` Build 40 `27c19d9`, Draft PR #39)  
**Previous Checkpoints Preserved:** Builds 17–40 untouched

---

## 1. Key Deliverables in v0.9.5 Build 41
- **Automated Public Release Readiness & Dataset Integrity Suite (`tools/science/test_public_release_readiness.py` + `PublicReleaseReadinessTest.kt`):**
  - Verifies all `11` public scientific JSON datasets (`colored_stone_clarity_plotting.json`, `diamond_grading_screening.json`, `gemstone_encyclopedia.json`, `jewelry_design_atlas.json`, `jewelry_history.json`, `knowledge_maps.json`, `optics_lab.json`, `origins_phenomena.json`, `precious_metals_lab.json`, `trade_color_terms.json`, `treatments_synthetics.json`) plus `creator/portfolio.json` for valid UTF-8 JSON, zero non-finite numeric constants (`NaN`/`Infinity`), and zero private-asset or EPS leaks inside tracked `app/src/main/assets/`.
  - Verifies `AndroidManifest.xml` offline guarantees (`0` `INTERNET`/`ACCESS_NETWORK_STATE`, `allowBackup="false"`, `FileProvider` properly scoped).
  - Verifies every `FeatureRegistry` destination maps to an implemented `Toolkit` enum, every `Toolkit` entry maps to a `ScienceGlyph`, and every `parentFeatureId` / `relatedFeatureId` resolves with zero dangling links (caught & fixed two real dangling `relatedFeatureIds` in `UniversalSearchEngine.kt`!).
- **Unified Offline Backup & Data Portability in Settings (`MainActivity.kt`, `InclusionPlotterStore.kt`):**
  - Added **Offline Backup & Data Portability** card directly inside **Settings** supporting one-tap local JSON backup and restore of both **Examination Workbench Dossiers** and **Saved Inclusion Plots** via `FileProvider` / `OpenDocument` (zero cloud, zero network permissions).
- **Per Owner Roadmap Correction:** Standalone blanket licensing audit of factual data-mined records was intentionally excluded while maintaining source attribution and strict Private vs. Standard/Community Beta separation.

## 2. Verification & Signed Build 41 APKs
- **Tests:** `62 / 62` Python + `136 / 136` JVM (**198 / 198** PASSED); `lintDebug`: `0` errors.
- **Signing Cert SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`0` network permissions, `0` EPS, strict Private vs. Standard/Community Beta isolation).

| Edition | Signed Build 41 APK Path | Size | SHA-256 |
| --- | --- | --- | --- |
| **Standard** | `.local/releases/v0.9.5-build41/MineralAtlas-v0.9.5-build41-standard.apk` | `15,246,549 B` (`14.54 MB`) | `a4a7bf2b92c90874bac1b910b6735ed0d2313cc9140fa8b6288b5ee6e3a3ccd2` |
| **Community Beta** | `.local/releases/v0.9.5-build41/MineralAtlas-v0.9.5-build41-community-beta.apk` | `15,246,549 B` (`14.54 MB`) | `47fd3efc25001fd8bb6f0e46b883dbd8ae523b6d3934e4aa821d362ae0c2e13d` |
| **Private Scientific** | `.local/releases/v0.9.5-build41/MineralAtlas-v0.9.5-build41-private-scientific.apk` | `186,430,607 B` (`177.79 MB`) | `a63e5d1175ed66164a488282d8789152c68e745d7f292946ccec83727a1b6617` |
