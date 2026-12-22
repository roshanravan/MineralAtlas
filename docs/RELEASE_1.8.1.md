# MineralAtlas v1.8.1 — Role Picker Mapping Fixes & Search Ranking Guardrails

**Release Type:** Official Unified Single-Edition Full Patch Release (`com.roshanravan.mineralatlas`)
**Version / Build:** `v1.8.1` (`versionCode = 63`)
**Platform:** Android 8.0+ (API 26+) · Offline-First · Permanent RSA-4096 Production Signing

---

## Download & Integrity Verification

| Artifact | Value |
| :--- | :--- |
| **APK Filename** | [`MineralAtlas-v1.8.1-full.apk`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.1/MineralAtlas-v1.8.1-full.apk) |
| **Checksum File** | [`MineralAtlas-v1.8.1-full.apk.sha256`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.1/MineralAtlas-v1.8.1-full.apk.sha256) |
| **Sanitized Release Manifest** | [`MineralAtlas-v1.8.1-release-manifest.json`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.8.1/MineralAtlas-v1.8.1-release-manifest.json) |
| **APK File Size** | `187,584,532` bytes (`178.89 MiB`) |
| **APK SHA-256** | `518a011f14228472754ce7a1400d65ada4e3b940b17426fb20064b5939c16a24` |
| **Signing Certificate SHA-256** | `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` |
| **Bundled Assets** | `8,101` total (`4,794` cut artwork files · `1,633` specimen photos · `1,633` thumbnails) |
| **Android Permissions** | **Zero new permissions** (`INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only) |
| **SQLite Schema** | Unchanged (`v4` — `54` tables, `78` triggers; zero migrations required) |
| **Obtainium APK Filter** | `MineralAtlas-.*-full\.apk$` |

Lossless in-place patch upgrade from `v1.8.0` (Build 62) and all earlier Full Edition releases using the same permanent RSA-4096 signing certificate with zero database schema changes, zero new runtime dependencies, and zero changes to AML/KYC v2, Copy-to-Clipboard, or Recent & Pinned.

---

## What's Fixed in v1.8.1 (Build 63)

### 1. Role-to-Tool Mapping Corrections (`UniversalSearchEngine.kt`)
- **Fixed Mismatched Feature IDs for `Wholesaler / Dealer` & `Appraiser`:**
  - `calc.melee_parcel` → `calc.parcel` (*Melee and Parcel Calculator*)
  - `lab.opal` → `lab.opal_lab` (*Opal Laboratory*)
  - `lab.precious_metals_lab` → `lab.precious_metals` (*Precious Metals & Alloy Calculators*)
  - `ref.jewelry_design_atlas` → `atlas.*` prefix (*all 8 Jewelry Design, Settings, Finishes, Chains, Clasps & Anatomy Atlases*)
  - Dead prefixes (`calc.metal_*`, `calc.ring_*`, `calc.chain_*`, `calc.bracelet_*`) → actual registered IDs (`lab.precious_metals`, `lab.rings_settings`, `lab.necklaces_chains`, `lab.bracelets_bangles`, `lab.earrings`, `lab.manufacturing_bench`).
- **Sub-Tool Prefix Expansion:** Expanded `lab.pearl` and `lab.fancy_diamond` to include `lab.pearl.*` and `lab.fancy_diamond.*` for both `Wholesaler / Dealer` and `Appraiser` so sub-tools like *Pearl Weight Estimator*, *Pearl Color Lab*, and *Fancy Diamond Description Builder* prioritize above the divider.
- **Tightened `Gemologist / Lab` Scope:** Explicitly excluded 9 commercial trade and fabrication bench tools (`lab.dealer_workbench`, `lab.trade_credit`, `lab.brokerage_contract`, `lab.aml_kyc_companion`, `lab.earrings`, `lab.necklaces_chains`, `lab.bracelets_bangles`, `lab.rings_settings`, `lab.manufacturing_bench`) so `Gemologist / Lab` stays focused on gemology, mineralogy, identification, and laboratory science.
- **Updated Mapped Tool Counts (out of 100 registered features):** `Gemologist / Lab`: `65 → 56` · `Wholesaler / Dealer`: `17 → 36` · `Appraiser`: `26 → 48` · `Collector / Student`: `43` · `All Tools`: neutral (`100`).

### 2. Search Ranking Relevance Floor & Balanced `"Other Categories"` Slicing
- **Minimum Relevance Floor (`baseScore >= 48`):** Role promotion (`isRolePrioritized = true` + `+45` boost) now applies only to features meeting at least a keyword, synonym, terminology, title, or intent match (`baseScore >= 48`). Weak description-only hits (`baseScore < 48`, such as `+10` *"Relevant tool"*) remain below `"Other Categories"` and never outrank exact/title matches from other roles (e.g., *Educational Mind Maps* no longer outranks *Professional Appraisal Companion* on `"valuation"` under `Collector / Student`).
- **Balanced `"Other Categories"` Slicing:** When both role-prioritized and non-role results exist and exceed the UI window (`limit = 16`), `searchFeatures()` now reserves at least `max(4, limit / 3)` (`5` slots at `limit = 16`) for top-scoring `"Other Categories"` matches so high-relevance tools like *Diamond Price Calculator* (on `"diamond"`) and *Melee and Parcel Calculator* / *Unit Converter* (on `"weight"`) stay visible for `Gemologist / Lab`.

### 3. Automated Regression Verification (`RolePickerSearchRegressionTest.kt`)
- **ID Integrity Guardrail:** Asserts **100%** of explicit feature IDs referenced in `FeatureRegistry.rolesForFeature()` exist in `FeatureRegistry.allFeatures`, preventing silent ID typos in future releases.
- **5-Role Keyword Benchmarks:** Verifies `"color"`, `"diamond"`, `"weight"`, `"appraisal"`, and `"valuation"` across all 5 roles for sub-tool prioritization, `Gemologist / Lab` exclusions, minimum relevance floor, and balanced `"Other Categories"` visibility.
- **Full Suite:** `82 / 82` Python tests, `248 / 248` Kotlin JVM unit tests, Android Lint (`0` errors), and `apksigner` / `aapt` manifest verification passed.
