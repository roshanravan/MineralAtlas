# MineralAtlas v1.8.2 — Play Store Readiness (R8 + Flavors + AAB), FileProvider Fix & Role Polish

**Release Type:** Official Unified Single-Edition Full Release (`com.roshanravan.mineralatlas`)
**Version / Build:** `v1.8.2` (`versionCode = 64`)
**Platform:** Android 8.0+ (API 26+) · Offline-First · Permanent RSA-4096 Production Signing · R8 Shrunk & Optimized

---

## Download & Integrity Verification

| Artifact | Value |
| :--- | :--- |
| **APK Filename** | [`MineralAtlas-v1.8.2-full.apk`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.2/MineralAtlas-v1.8.2-full.apk) |
| **Checksum File** | [`MineralAtlas-v1.8.2-full.apk.sha256`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.2/MineralAtlas-v1.8.2-full.apk.sha256) |
| **Sanitized Release Manifest** | [`MineralAtlas-v1.8.2-release-manifest.json`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.2/MineralAtlas-v1.8.2-release-manifest.json) |
| **APK File Size** | `178,704,999` bytes (`170.43 MiB` — **`8.47 MiB` smaller** than `v1.8.1` via R8 optimization) |
| **APK SHA-256** | `fe2f33c0c35dfc97bcc2538a1f96180c71719f3a0ea854c1e096bf9ac9c1f958` |
| **R8 Bytecode Size** | `1` DEX file · `6.58 MiB` raw / `3.06 MiB` compressed *(down from `3` DEX / `32.74 MiB` raw / `11.13 MiB` compressed — **79.9% raw DEX reduction**)* |
| **Signing Certificate SHA-256** | `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` |
| **Bundled Assets** | `8,101` total (`4,794` cut artwork files · `1,633` specimen photos · `1,633` thumbnails) |
| **Android Permissions** | **Zero new permissions** (`INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only) |
| **SQLite Schema** | Unchanged (`v4` — `54` tables, `78` triggers; zero migrations required) |
| **Privacy Policy** | https://roshanravan.omg.lol/MineralAtlas/privacy.html |
| **Obtainium APK Filter** | `MineralAtlas-.*-full\.apk$` |

Lossless in-place upgrade from `v1.8.1` (Build 63), `v1.8.0` (Build 62), and all earlier Full Edition releases using the same permanent RSA-4096 signing certificate with zero database schema changes and zero new permissions.

---

## What's New in v1.8.2 (Build 64)

### 1. Google Play Store Readiness — R8 Shrinking, Distribution Flavors & Signed `.aab`
- **R8 Shrinking & Resource Optimization (`app/build.gradle.kts`, `app/proguard-rules.pro`):**
  - Enabled `isMinifyEnabled = true` and `isShrinkResources = true` on release builds with a minimal, deterministic `app/proguard-rules.pro` (preserving Kotlin enum serialization, `BuildConfig`, `FileProvider`, and `SourceFile`/`LineNumberTable` for Play Console deobfuscation via `mapping.txt`).
  - Reduced bytecode from `3` unshrunk DEX files (`32.74 MiB` raw / `11.13 MiB` compressed) down to **`1` DEX file (`6.58 MiB` raw / `3.06 MiB` compressed)**, cutting total Full Edition APK size from `178.89 MiB` to **`170.43 MiB`**.
- **Identical-Identity `distribution` Product Flavors (`github` vs. `play`):**
  - Both flavors share the exact same `applicationId` (`com.roshanravan.mineralatlas`) and permanent RSA-4096 production signing key for seamless cross-updates.
  - `github` flavor keeps `BuildConfig.ENABLE_GITHUB_UPDATER = true` and `BuildConfig.ENABLE_KOFI_LINK = true` (preserving GitHub Releases & Obtainium workflows unchanged).
  - `play` flavor sets `BuildConfig.ENABLE_GITHUB_UPDATER = false` and `BuildConfig.ENABLE_KOFI_LINK = false`, gating the external GitHub APK updater (`AppUpdateChecker.kt`, `MainActivity.kt`) and external Ko-fi support button (`AboutHubScreens.kt`) for Google Play policy compliance.
- **Signed Play App Bundle (`.aab`):** `tools/release/build-production-release.ps1` now builds, RSA-4096 signs, and `jarsigner -verify`-validates `MineralAtlas-v1.8.2-play.aab` (`175.61 MiB`) alongside `mapping.txt` in local release staging while publishing only the Full Edition APK on GitHub Releases.

### 2. `FileProvider` Export Path Fix (`app/src/main/res/xml/file_paths.xml`)
- Added `<cache-path name="aml_kyc_exports" path="aml_kyc_exports/" />` and `<cache-path name="recut_exports" path="recut_exports/" />` so sharing AML/KYC Blank Branded PDFs, Reviewed Compliance Dossier PDF/JSON exports, and Diamond Recut reports via Android `FileProvider` succeeds cleanly without `IllegalArgumentException`.

### 3. Role Picker Polish (`UniversalSearchEngine.kt`)
- **Molar Mass Calculator (`calc.formula`):** Moved out of the `All Tools`-only fallback and assigned to **`Gemologist / Lab`** and **`Collector / Student`**.
- **Plating & Surface Treatment Calculators (`lab.plating_surface`):** Added to `GEMOLOGIST_LAB_EXCLUDED_IDS` and assigned to **`Wholesaler / Dealer`** alongside the other bench/fabrication calculators.
- Updated mapped tool counts (of 100): `Gemologist / Lab`: `56` · `Wholesaler / Dealer`: `37` · `Appraiser`: `48` · `Collector / Student`: `44` · `All Tools`-only: `3` (`beta.feedback`, `tool.testing_assistant`, `help.center`).

### 4. Dedicated Offline-First Privacy Policy Page
- Published `https://roshanravan.omg.lol/MineralAtlas/privacy.html` (linked from the website header and footer) documenting MineralAtlas's zero-analytics, zero-ads, offline-first architecture, local on-device SQLite/encrypted backup storage, AML/KYC Zero-PII guardrails, and optional user-initiated HTTPS Rapaport subscriber login with Android Keystore encryption.

---

## Automated Verification Summary

- **Python Scientific & Schema Tests (`tools/science`):** `82 / 82` passed.
- **Kotlin / JVM Unit Tests (`testGithubDebugUnitTest` & `testPlayDebugUnitTest`):** `249 / 249` passed on **both** `github` and `play` flavors (including `RolePickerSearchRegressionTest` verifying 100% ID integrity, flavor `BuildConfig` flags, and all 5 `FileProvider` export paths).
- **Android Lint (`lintGithubDebug` & `lintPlayDebug`):** Passed with `0` errors.
- **Artifact & Signature Verification:** `apksigner verify` passed on `MineralAtlas-v1.8.2-full.apk`, `jarsigner -verify` passed on `MineralAtlas-v1.8.2-play.aab`, `aapt` verified `versionCode=64` / `versionName=1.8.2` / zero new permissions / `usesCleartextTraffic=false`.
