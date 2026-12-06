# MineralAtlas v0.6.0 · Professional Gemology Core (Build 18)

Build 18 (`versionCode = 18`, `versionName = "0.6.0"`) completes the final comprehensive 16-section acceptance audit and refinement of the approved Professional Gemology Core milestone on stacked branch `ag/professional-core-v060` (descended from verified Build 16 commit `2ad117b`). Prior Build 17 APKs remain preserved untouched under `.local/artifacts/`. Merges, public release, and post-v0.6.0 deferred milestones remain gated on explicit owner approval.

## Summary of Build 18 acceptance refinements (cumulative with Build 17)

### 1. Diamond Shapes & Cutting Styles (`CutLibrary` & `build_cut_artwork.py`)
- Preserved all **2,301** validated unique source drawings (from `2,439` archive records: `2,435` WMF + `4` EPS; `138` byte-identical duplicates collapsed by SHA-256; `0` render failures) and all **4,602** WebP full/thumbnail assets in `.local/private-v02/cuts/` without re-converting existing renders (`--manifest-only` manifest rebuild).
- Resolved all evidence-backed archive anomalies:
  - `4` EPS files visually inspected and classified as `group = "Reference sheets (EPS)"`, `view = "Combined"`, `variant = "Multi-cut reference sheet"` (`Unclassified EPS`: `4 → 0`).
  - `3` `Bead/Both/` files (`Bead2`, `Rondell`, `Stepbd2`) classified as `Combined` views.
  - `34` multi-source duplicate assets resolved to their verified shape families (`25` `Round` [`Round · Old Cuts` / `Round brilliant`], `6` `Cushion` [`Old Cuts · Cushion`, `Historic`], `3` `Shield` [`Shield · Step`, `Step`]; `Multiple source groups`: `34 → 0`) while preserving every original archive path.
  - Retained genuine ambiguity transparently without inventing views: `24` `Unknown` views (`15` byte-identical view-conflict duplicates across Crown/Pavilion or Crn-Pav/Crown folders + `9` single-view `Bead/Single` drawings).
- Improved usability for browsing 2,301 drawings:
  - Default **Grouped** browsing mode across **26** source groups ordered with primary shapes first (`Round brilliant`, `Round`, `Oval brilliant`, `Oval`, `Cushion`, `Emerald`, `Princess/Square`, `Pear`, `Marquise`, `Heart`, `Triangle`, `Step cuts`, `Old Cuts`, etc.) with one-tap drill-down into drawings.
  - Sibling-view navigation inside the detail dialog (`cutStemKey`, `relatedCutViews`) linking paired Crown/Pavilion/Combined drawings while preserving stable `asset_<sha256>` identifiers.
  - High-contrast white rounded image framing (`Surface` + border) for crisp black-and-white facet-line legibility across AMOLED, Dark, and Light themes.
  - Clean UTF-8 middots (`·`), cutting-style/shape/available-view/favorites filters, zoom, and relevance-gated `CutReferenceLink` buttons across Forward Weight, Reverse Weight, Calibrated Size (`FlowRow` shape-labeled buttons), and Dictionary entries.
- Updated [docs/CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md) to reflect schema 1 and final Build 18 counts.

### 2. Consolidated Weight & Dimensions + Reverse Calculator (`WeightWorkflow`)
- Unified Forward (`Gemstone Weight Estimator` / `Cabochon Weight Estimator`), Reverse (`Dimensions from weight`), and `Calibrated size lookup` under one `WeightWorkflow` switcher with explicit mode explanations while preserving independent shortcuts, pinned tools, and shared `LocalWeightHistory`.
- Shared private-build SG enrichment (`enrichEstimatorGemsFromAtlas`) enriches `74` previously SG-missing entries in `estimator_gems_v1.txt` from local `gem_property_atlas.json`, raising sourced SG coverage from **43 → 117 of 138** materials in private builds while keeping standard builds asset-free (`43` public SG entries) and displaying both **Documented SG range** and **Representative calculation value**.
- Diamond selection constrains to GIA appraisal diamond models (`DiamondRound` / `DiamondOval`) and never applies duplicate SG multiplication. Unverified cuts are explicitly labeled `"Reference only · no calculation formula"`.
- Propagated `cabochonOnly` filter into `ReverseWeightTool` with `"Cabochon cuts only"` / `"All calculable shapes"` toggle.
- Target-weight lock (`L × W × D` from editable L:W ratio & depth % with cut defaults, step controls, and `Reset proportions`), individual dimension locks (solve missing Length/Diameter, Width, or Total Depth), profile correction bounds (`-25% to +40%`, `0% to +6%`, `0% to +10%`), **"Pin to compare"** (up to 4 material comparisons at equal carat weight), forward-consistency verification (`< 1e-9` relative tolerance), explicit approximation disclaimers, and independently created outline measurement schematics (`WeightProfileDiagram`).

### 3. Hue, Tone and Saturation (`ColorLab`)
- General Hue, Tone, and Saturation controls, faceted swatches, up to 3 pinned comparison swatches, and Hue/Tone/Saturation dictionary links operate independently (`None (general color reference)` default) and are visually separated from the optional gemstone context section.
- Filtered out `9` low-value evidence-only rows whose sole property was `Pleochroism = none` with no color, absorption, or fluorescence data, yielding **243** clean locally sourced gemstone contexts in private builds (`4` Foundation studies in standard builds).
- Added **`All (243)` / `Common gemstones (31)`** filter chips and prioritized common gemstone ordering without fabricating missing scientific data or claiming calibrated screen grading.

### 4. Identification, Dictionary, Atlas & App Hygiene
- Removed the permanent top `Refractive index` dictionary link on `Identify` (retaining contextual `(i)` property info dialogs with normalized dictionary links), added circular color/streak swatches in `Identify` chips, and verified active scoring for laboratory criteria (`Absorption`, `Fluorescence`, `Pleochroism`, `Dispersion`, `Magnification`, `Doubling`).
- Added an IMA CNMNC local bibliographic citation for `type locality` (`DictionaryStore` v8 → v9), resolving the sole remaining incomplete-definition finding and bringing verified dictionary coverage to **100.0%** (`0` incomplete definitions).
- Preserved all 127 Gem Property Atlas rows, 43 international ring-size rows, 553 calibrated weight rows, independent Gemology & Tools pins, `android:allowBackup="false"`, and `About` version `0.6.0`.

## Build 18 Verification Summary

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests | **25 / 25 passed** | Includes 5 cut-artwork pipeline tests (`test_cut_artwork.py`) covering anomaly classification & `--manifest-only` |
| Android JVM tests | **59 / 59 passed** | Includes independent worked-example calculator tests (SG, Birefringence, Critical Angle, Parcel, Ring), active lab-criteria scoring, SG enrichment, cut grouping/sibling views, reverse-weight consistency, and ColorLab noise filtering |
| Android `lintDebug` | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Build 1–17 across standard Build 18, private Build 18, and default `app-debug.apk` |
| Asset isolation & offline check | **Verified** | Zero `INTERNET` / `ACCESS_NETWORK_STATE` permissions; `0` private assets in standard Build 18 (`11,923,234` bytes) and default `app-debug.apk`; `7,874` private assets (`4,603` under `assets/cuts/`, `1,633` thumbnails, `1,633` photos, 5 DB/JSON/JSONL projections) in private Build 18 (`181,045,471` bytes) |
| Upgrade & persistence (API 36 emulator, airplane mode) | **Verified** | Build 17 → Build 18 in-place install preserved `atlas_personal` (AMOLED, Grid, favorites, bookmarks including `type locality`, independent Gemology & Tools pins), `weight_estimator`, and `cut_artwork_favorites` across process restart + clean `DictionaryStore` v8 → v9 migration |
| On-device `IdentificationVerification` | **Passed** | `127` Atlas rows, `4,422` candidates (`4,141` legacy), Corundum #1 / Ruby #2 / Quartz #3, `2,301` cut entries (`26` groups, `24` `Unknown` views, `Round` 507, `Emerald` 72), `117` enriched estimator SGs, `243` clean color contexts, active lab diagnostic criteria verified, reverse Diamond 1.00 ct round-trip (`6.489 mm`), `SharedPreferences` & pin persistence |
| Dictionary regression (Private) | **100.0% verified · 47 / 47 mandatory** | `5,445 / 5,445` valid keywords searchable & verified, **0** incomplete definitions, `0` missing valid keywords, `0` incorrect results, `0` baseline losses |
| Dictionary regression (Standard + UI smoke) | **100.0% verified · 47 / 47 mandatory + 6 / 6 UI smoke** | `318 / 318` independently authored entries, **0** incomplete definitions, `0` private profiles, `0` baseline losses |

## Build 18 APK Checksums (Local under `.local/artifacts/`)

- **Private Build 18 APK:** `.local/artifacts/mineralatlas-0.6.0-build18-professional-core-private-debug.apk` (`181,045,471` bytes, SHA-256 `d6bac2feb770ef699c1960bf0568d73d0a2c8e7e2b9da0c3f856dd4a2ca98c4d`)
- **Standard Build 18 APK:** `.local/artifacts/mineralatlas-0.6.0-build18-professional-core-debug.apk` (`11,923,234` bytes, SHA-256 `9ba591e8d31bafc8f80d87d05b7e945c0fea468e4b3431804912598720d0150e`)
- **Default Gradle Output APK:** `app/build/outputs/apk/debug/app-debug.apk` (clean standard match: `11,923,234` bytes, SHA-256 `9ba591e8d31bafc8f80d87d05b7e945c0fea468e4b3431804912598720d0150e`)
- **Preserved Build 17 APKs:** `.local/artifacts/mineralatlas-0.6.0-professional-core-debug.apk` and `.local/artifacts/mineralatlas-0.6.0-professional-core-private-debug.apk` remain untouched.

## Explicit Remaining Limitations

- **Cut artwork taxonomy:** Source drawing names (`2,301` assets from `2,439` records) retain original archive labels and are not individually verified cutting-style names; `24` `Unknown` views (`15` byte-identical view-conflict duplicates + `9` single-view `Bead/Single` drawings) remain transparently labeled without inventing views.
- **Unresolved dictionary audit rows (`73,391` rows / `24,467` distinct normalized keys):** Retained locally in `master_keyword_inventory.csv` pending scientific and redistribution review (`48,363` terminology/sense review, `16,008` source candidates, `6,841` scientific evidence review, `1,432` authorized profile facts available, `728` local mineral search, `13` duplicate wording, `3` ambiguous profile candidates, `3` multiple local profile matches, plus `4` invalid extraction artifacts).
- **Unresolved GIA identification rows (`4` missing/ambiguous profiles + `51` compound/conditional variety labels):** Retained locally in `.local/artifacts/laboratory-v054-scientific-decisions.csv` pending manual reconciliation.
- **Physical-device acceptance:** Emulator verification passed in airplane mode across AMOLED and Light themes; physical Android hardware acceptance remains open for the owner.
- **Deferred milestones:** v0.6.1–v1.0.0 remain deferred and out of production navigation pending owner approval.

## Physical-Device Acceptance Checklist

1. Install signed private Build 18 APK (`mineralatlas-0.6.0-build18-professional-core-private-debug.apk`) in-place over Build 16 or Build 17 with airplane mode enabled; verify existing favorites, collections, dictionary bookmarks, weight history, cut favorites, identification sessions, theme/AMOLED, and independent Gemology & Tools pinned layouts survive app restart.
2. Open **Gemology → Diamond Shapes & Cutting Styles**:
   - Confirm default **Grouped** view shows `26` primary-shape-first groups (`Round brilliant`, `Round`, `Oval brilliant`, `Oval`, `Cushion`, etc.) with crisp white frames in both AMOLED and Light themes.
   - Drill into `Round brilliant`, open a drawing (e.g., `RB53S`), verify clean middots (`·`), zoom in/out, test favorite persistence, and open a paired Crown/Pavilion drawing (e.g., `SqBrill64`) to verify sibling-view switching.
   - Verify `Calibrated Size and Weight Reference` displays shape-labeled drawing links (`Oval drawings (212)`, `Round drawings (507)`, `Pear drawings (117)`) cleanly above the 553 calibrated rows.
3. Open **Gemology → Reverse Weight Calculator**:
   - Search and select **Diamond** (`Round` and `Oval`), enter `1.00 ct`, verify ~`6.49 mm` diameter at 60% depth, and confirm no duplicate SG multiplication.
   - Select an Atlas-enriched gemstone (e.g., **Tanzanite**, **Alexandrite**, or **Spinel**) and confirm both documented SG range and representative SG auto-populate (`117/138` enriched in private builds).
   - Adjust L:W ratio, depth %, profile correction (`-25% to +40%`), test `Reset proportions`, switch dimension locks, test **Pin to compare** across two gemstones at equal carat weight, verify forward consistency, and save to weight history.
4. Open **Gemology → Hue, Tone and Saturation**:
   - Verify general Hue/Tone/Saturation swatches and pins work independently with `None (general color reference)`.
   - Toggle `Common gemstones (31)` vs `All (243)`, inspect **Ruby**, **Aquamarine**, **Alexandrite**, and **Opal**, and confirm non-calibration disclaimer and sourced-only optical/spectral details.
5. Open **Identify** (Quick / Gemology / Mineralogy): verify clean top layout (no unrelated top link), circular color/streak swatches in chips, collapsible section persistence, `(i)` property info dictionary links, active scoring for laboratory criteria (`Absorption`, `Fluorescence`, `Pleochroism`, `Dispersion`, `Magnification`, `Doubling`), and offline Corundum/Ruby replay.
6. Open **Gem & Mineral Dictionary** (`type locality`, `Diamond`, `Emerald`, `Bort`), **Gem Property Atlas**, **Tools** (SG, Birefringence, Critical Angle, Parcel, Ring Size), and **Settings → About** (`0.6.0`), and verify launcher/splash/recent-apps branding on hardware.
