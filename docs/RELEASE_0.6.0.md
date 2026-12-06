# MineralAtlas v0.6.0 · Professional Gemology Core (Build 19)

Build 19 (`versionCode = 19`, `versionName = "0.6.0"`) is the final comprehensive v0.6.0 acceptance candidate incorporating all original 16-section requirements plus all supplementary owner requirements on stacked branch `ag/professional-core-v060` (descended from verified Build 16 commit `2ad117b`). Prior Build 17 and Build 18 APKs remain preserved untouched under `.local/artifacts/`. Merges, public release, and post-v0.6.0 deferred milestones remain gated on explicit owner approval.

## Summary of Build 19 Supplementary Owner Refinements (cumulative with Builds 17–18)

### 1. Conservative Diamond Table-Percentage Metadata
- Geometrically audited numeric filenames across all 2,439 archive records directly against WMF vector coordinates (`0.0%` error) and implemented strict whitelisted extraction in `tools/science/build_cut_artwork.py` (`table-percent-audit.csv`).
- Conservatively annotated **810** `Crown` and `Combined` (`Crn-Pav`) drawings across **12 verified series**: `Marquise Brilliant` (`221`), `Oval Brilliant` (`126`), `Round Brilliant` (`98`), `Princess (Square)` (`64`), `Princess (Rectangular)` (`64`), `Emerald` (`57`), `Leo Round` (`42`), `129-Facet Round` (`38`), `Transitional Round` (`30`), `Lovemark Round` (`28`), `Old European` (`22`), and `Pear Brilliant` (`20`).
- Explicitly excluded all unrelated numerical identifiers (US patent IDs `USD*`, catalog sequences `Cut12..134`, `Cush50..99`, `Oval77..99`, `Pear90..99`, `Round66..99`, `SqBrill01..99`, `RectBrill65..99`, `Tri50..99`, `Step1..99`, `Bead1..2`, `Hrt*`, `Modsq*`, `Modrect*`) and all `Pavilion` / `Unknown` views, leaving uncertain values unspecified.
- Added table-percentage display (`Oval Brilliant — Crown View · Table 67%`), filtering (`Has table %`, `< 55%`, `55–62%`, `63–70%`, `> 70%`), sorting (`Name`, `Table % ↑`, `Table % ↓`), search (`"Oval 67%"`, `"table 67"`), related-series variation chips, and **side-by-side table-% comparison** inside `CutLibrary`.

### 2. Common & Advanced Diamond Shapes + EPS Individual Shape Extraction
- Inspected all four EPS files: `DiamondSketchShapes.eps` (Part 1) and `DiamondSketchShapes2.eps` (Part 2) render at 300 DPI (`2366 × 2482`) on exact 5×5 grids of **50 individual 4-view shape cards** (shaded face-up + crown + side profile + pavilion), while `DiamondSetI.eps` & `DiamondSetII.eps` are 4×3 dark-plate composites covering 24 of those same shapes.
- Extracted all **50** individual high-resolution transparent lossless RGBA shape cells from `DiamondSketchShapes` Parts 1 & 2 without altering facet geometry (`eps_common_<slug>.webp` + thumbnails), preserving all 4 original full EPS sheets and all 2,301 archive IDs in one shared `manifest.json` (`2,351` total entries).
- Reorganized `CutLibrary` into two primary browsing modes:
  - **Common Shapes** (default): prioritizes `20` primary common diamond shapes (`Classic Round`, `Oval`, `Princess`, `Emerald`, `Asscher`, `Cushion (Old Mine)`, `Pear (Tear)`, `Marquise`, `Heart`, `Radiant`, `Trilliant`, `Trillion`, `Baguette`, `Tapered Baguette`, `Square Step`, `Triangle`, `Octagon`, `Hexagon`, `Single Cut`, `Swiss Cut`) plus toggle for `All classic & specialty (50)`, each with one-tap navigation to matching technical WMF variations.
  - **Advanced Archive**: full `2,301` WMF+EPS collection across `26` primary-shape-first groups, cutting styles, views, favorites, and table-% variations.

### 3. Lossless Native Vector Rendering & Mobile Visibility
- Verified that **100.0% of all 2,297 unique WMF files** consist purely of `MOVETO`, `LINETO`, `POLYLINE`, and `CREATEPENINDIRECT` records (`0` parse errors) and compiled them into a single lossless binary vector bundle `assets/cuts/vectors.bin` (`MAV1`, `2.88 MB`).
- Rendered both thumbnails and full-size pinch-to-zoom/pan (`1x–6x`) views natively on Jetpack Compose `Canvas` (`CutVectorStore` + `CutArtworkView`) with:
  - **3 Presentation Styles:** `Monochrome`, `Professional blue`, `Bright cyan` (theme-appropriate defaults: `Professional blue` on soft neutral `#F3F6FA` in Light mode; `Bright cyan` `#22E6FF` on dark neutral `#12161E` in Dark/AMOLED mode).
  - **3 Line Thickness Presets:** `Fine`, `Standard` (default), `Bold` with intelligent canvas-relative clamping so thumbnails are crisp and small facet junctions never blur or merge.
  - **Original** toggle to restore classic monochrome-on-white Fine presentation.
  - Full persistence across restarts & upgrades in `cut_artwork_prefs` `SharedPreferences`.

### 4. Application-Wide Source Attribution Standard (`SourceAttribution.kt`)
- Implemented shared formatting (`formatCleanSourceLabel`, `parseSourceReference`) and consistent expandable UI (`SourceReferencesSection`, `SourceInfoButton`) across all modules: Mineral Profiles, Gem Property Atlas, Advanced Identification, Gem & Mineral Dictionary, Hue/Tone/Saturation, Diamond Shapes & Cutting Styles, Forward/Reverse/Cabochon/Calibrated Weight, International Ring Size, Specific Gravity, and Optical Reference.
- Removed raw filenames, file extensions (`.pdf`, `.wmf`, `.eps`, `.sqlite`, `.json`, `.csv`, `.webp`), directory paths, `PDF p.`, `worksheet row`, and internal IDs from ordinary UI labels while preserving full internal scientific provenance (title, author/institution, year, page/chart, applicability notes, archive record/ID) inside expandable **Sources & References** sections.

### 5. Prior Verified v0.6.0 Core (Builds 17–18, Preserved & Re-Verified)
- Shared private-build Atlas SG enrichment (`43 → 117 / 138` materials), diamond-safe coefficients, Reverse Weight dimension/target locks + 4 pinned comparisons, `243` clean ColorLab contexts (`31` common gemstones), `Identify` color/streak swatches & active lab diagnostic criteria scoring, and `100.0%` verified dictionary coverage (`0` incomplete definitions, `DictionaryStore` v9).

## Build 19 Verification Summary

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests | **27 / 27 passed** | Includes conservative table-% extraction & `MAV1` WMF vector bundle tests (`test_cut_artwork.py`) |
| Android JVM tests | **61 / 61 passed** | Includes table-% variations, `MAV1` vector decoding, theme-aware defaults, clean `SourceAttribution`, worked-example calculators, active lab scoring, SG enrichment & ColorLab noise filtering |
| Android `lintDebug` | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–18 |
| Asset isolation & offline check | **Verified** | Zero `INTERNET` / `ACCESS_NETWORK_STATE`; `0` private assets in Standard Build 19 (`12,005,154` bytes) and `app-debug.apk`; `7,975` private assets (`4,704` under `assets/cuts/` including `vectors.bin` and 50 EPS cells/thumbs) in Private Build 19 (`185,131,832` bytes) |
| Upgrade & persistence (API 36 emulator, airplane mode) | **Verified** | Build 18 → Build 19 in-place install preserved `atlas_personal`, `weight_estimator`, `cut_artwork_favorites`, and `cut_artwork_prefs` across process restart |
| On-device `IdentificationVerification` | **Passed** | `2,351` total cuts (`2,301` archive + `50` EPS common/classic, `20` primary common), `810` table-% entries, `2,297` vector entries (`Oval67Crn` verified), `24` `Unknown` views, `26` groups, `cutPresentationPrefsVerified`, `117` enriched SGs, `243` color contexts, `127` Atlas rows, `4,422` candidates |
| Dictionary regression (Private & Standard) | **100.0% verified · 47 / 47 mandatory + 6 / 6 UI smoke** | Private `5,445 / 5,445` (`0` incomplete), Standard `318 / 318` (`0` incomplete, `0` private profiles), `0` baseline losses |

## Build 19 APK Checksums (Local under `.local/artifacts/`)

- **Private Build 19 APK:** `.local/artifacts/mineralatlas-0.6.0-build19-professional-core-private-debug.apk` (`185,131,832` bytes, SHA-256 `c0fce5f28474601f458d6749825ef3dabdd0098d9e1bc07f38a9333c618b452a`)
- **Standard Build 19 APK:** `.local/artifacts/mineralatlas-0.6.0-build19-professional-core-debug.apk` (`12,005,154` bytes, SHA-256 `0a66a8a9df1941d7c4ae593bfeee28a77b59732a49eebea5959d02d4f7eba5e8`)
- **Default Gradle Output APK:** `app/build/outputs/apk/debug/app-debug.apk` (byte-identical clean Standard Build 19: `12,005,154` bytes, SHA-256 `0a66a8a9df1941d7c4ae593bfeee28a77b59732a49eebea5959d02d4f7eba5e8`)
- **Preserved Build 17 & Build 18 APKs:** Untouched under `.local/artifacts/`.

## Explicit Remaining Limitations

- **EPS artwork rendering:** The 50 extracted Common/Classic EPS cells are high-resolution 300-DPI lossless transparent RGBA rasters (combining shaded color facet fills with purple wireframes) rather than single-stroke monochrome vectors, so WMF stroke/color presets apply to all `2,297` WMF vector drawings while EPS cards use soft theme-appropriate framing. `DiamondSetI.eps` & `DiamondSetII.eps` remain preserved as full reference plates (`DiamondSketchShapes` Parts 1 & 2 provide higher-resolution 4-view coverage of all 24 shapes plus 26 additional shapes).
- **Cut artwork taxonomy & ambiguous filenames:** `1,491` WMF drawings outside the 12 geometrically verified series do not carry table-% metadata because their numeric components represent catalog/patent/sequential IDs or pavilion/unknown views; `24` `Unknown` views remain transparently labeled without inventing views.
- **Unresolved audit queues:** `73,391` unresolved dictionary rows (`24,467` distinct normalized keys) and `4` missing/ambiguous GIA profiles + `51` compound/conditional GIA variety labels remain local pending scientific/redistribution review.
- **Physical-device acceptance:** Emulator verification passed in airplane mode across AMOLED and Light themes; physical Android hardware acceptance remains open for the owner.
- **Deferred milestones:** v0.6.1–v1.0.0 remain deferred and out of production navigation pending owner approval.

## Physical-Device Acceptance Checklist

1. Install signed Private Build 19 APK (`mineralatlas-0.6.0-build19-professional-core-private-debug.apk`) in-place over Build 16/17/18 in airplane mode; verify favorites, dictionary bookmarks, weight history, cut favorites, `cut_artwork_prefs`, identification sessions, theme, and independent Gemology & Tools pins persist across app restart.
2. Open **Gemology → Diamond Shapes & Cutting Styles**:
   - Confirm **Common Shapes** opens by default with `Primary common (20)` and `All classic & specialty (50)` high-res multi-view EPS shapes and working `Technical variations (N)` links.
   - Switch to **Advanced Archive**: confirm theme-appropriate vector defaults (**Bright cyan** on dark neutral in AMOLED/Dark; **Professional blue** on soft neutral in Light), toggle **Style** (`Monochrome` / `Professional blue` / `Bright cyan`), **Line thickness** (`Fine` / `Standard` / `Bold`), and **Original**, restart the app, and confirm preferences persist.
   - Filter by **Has table %** / range / **Sort: Table % ↑**, search `"Oval 67%"`, open `Oval Brilliant — Crown View · Table 67%`, test pinch-to-zoom & panning, tap **Compare with Table 53%** to inspect side-by-side table-% differences, and verify **Sources & References** hides raw `.wmf` paths until expanded.
3. Verify clean, extension-free source attribution and expandable **Sources & References** across **Calibrated Size and Weight Reference** (no `PDF p.`), **Ring Size Converter** (no `worksheet row`), **Reverse & Forward Weight Calculators**, **Hue, Tone & Saturation**, **Advanced Identification** (no raw Atlas IDs on buttons), **Gem Property Atlas**, **Dictionary** (`type locality`, `Diamond`), **Mineral Profiles**, and **SG / Optical** tools.
4. Confirm offline operation, Reverse Weight (`117/138` enriched SGs, diamond round-trip, comparison pins), ColorLab (`Common gemstones (31)` vs `All (243)`), Identify color swatches & Corundum/Ruby replay, and **Settings → About** (`0.6.0`).
