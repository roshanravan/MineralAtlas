# MineralAtlas v0.6.0 · Professional Gemology Core (Build 17)

Build 17 (`versionCode = 17`, `versionName = "0.6.0"`) completes the approved Professional Gemology Core milestone on stacked branch `ag/professional-core-v060` (descended from verified Build 16 commit `2ad117b`). Merges, public release, and post-v0.6.0 deferred milestones remain gated on explicit owner approval.

## Summary of completed v0.6.0 work

### 1. Reverse Weight & Dimensions Calculator (`WeightWorkflow`)
- Unified Forward (`Gemstone Weight Estimator` / `Cabochon Weight Estimator`), Reverse (`Dimensions from weight`), and `Calibrated size lookup` under one `WeightWorkflow` switcher while preserving independent shortcuts, pinned tools, and shared `LocalWeightHistory`.
- Searchable gemstone selector across all 138 catalog entries with automatic representative SG midpoint, editable SG, and custom/manual material support.
- Diamond selection automatically constrains to GIA appraisal diamond models (`DiamondRound` / `DiamondOval`) and never applies duplicate SG multiplication (verified analytically and by unit test).
- **Target-weight lock & dimension locks:**
  - Locking target weight estimates `L × W × D` from editable length-to-width ratio and depth percentage (pre-populated with cut-appropriate defaults, step adjustment controls, and a `Reset proportions` action).
  - Switching to lock individual axes pre-fills locked dimensions from the last valid estimate and solves for missing Length/Diameter, Width, or Total Depth.
- Displays supported profile correction bounds (`-25% to +40%`, `0% to +6%`, or `0% to +10%`), forward-consistency carat verification (`< 1e-9` relative tolerance), local formula citations, and explicit non-exact approximation wording.
- Restored scientifically accurate outline measurement schematics (`WeightProfileDiagram`) showing Length/Diameter, Width, and Total Depth axes without invented facet geometry; removed a duplicate `Notes:` line from copied weight summaries.

### 2. Hue, Tone and Saturation (`ColorLab`)
- General Hue, Tone, and Saturation controls, faceted swatches, up to three pinned comparison swatches, and Hue/Tone/Saturation dictionary links operate independently of gemstone selection (`None (general color reference)` default).
- Expanded searchable gemstone contexts from 3 entries to **252 local scientific contexts** in private builds (combining GIA Charts A & B characteristic hues, GIA Lab Manual absorption spectra, pleochroism, UV fluorescence, dispersion, and Foundation UV–Vis studies with coloring-agent citations where explicitly supported). Standard builds provide 4 Foundation studies with an explicit private-build note.
- No missing scientific data is fabricated, and an explicit non-calibration disclaimer states that screen colors do not provide calibrated gemstone grading.

### 3. Diamond Shapes & Cutting Styles (`CutLibrary`)
- Preserved all **2,301** validated unique source drawings (from 2,439 archive records; 138 duplicates collapsed by SHA-256; 0 render failures) and all **4,602** WebP full/thumbnail assets in `.local/private-v02/cuts/`.
- Corrected three UTF-8 middot (`Â·` → `·`) defects in the detail dialog.
- Added cutting-style (`CutStyle`) filtering alongside Favorites, Shape Family, and strictly available views (only views present in `manifest.json` appear—no invented views).
- Gated `CutReferenceLink` across the Weight Estimator, Reverse Weight Calculator, and Dictionary so links only appear when relevant matching drawings exist in the installed manifest, displaying exact match counts.
- Updated [docs/CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md) to reflect schema 1 (`group`, `thumbnail`, `Combined`/`Unknown` views, private isolation, and standard-build outline measurement schematics).

### 4. Identification, Atlas, Dictionary & App Hygiene
- Added mode-specific headings and CTA labels (`IdentifyMode`), persisted collapsible section states (`identify_sections`), selected-criteria counts, and normalized dictionary links (`substringBefore(" (")`) inside property info dialogs.
- Updated About screen version to `0.6.0`.
- Verified `android:allowBackup="false"` and root/device_root/external exclusions in `backup_rules.xml` and `backup_legacy.xml` cover both existing stores and the new `cut_artwork_favorites` and `identify_sections` `SharedPreferences`.

## Verification summary

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests | **24 / 24 passed** | Includes 4 new synthetic cut-artwork pipeline tests (`test_cut_artwork.py`) |
| Android JVM tests | **57 / 57 passed** | Includes `CutLibraryTest` (manifest validation, relevance, color contexts) & independent reverse-weight consistency tests |
| Android `lintDebug` | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Build 16 across standard, private, and default Gradle APKs |
| Asset isolation & offline check | **Verified** | Zero `INTERNET` permission in both APKs; `0` private assets in standard & default `app-debug.apk`; `7,874` private assets (`4,602` cut WebPs, `1,633` thumbnails, `1,633` photos, 5 DB/JSON/JSONL projections + `cuts/manifest.json`) in private APK |
| Upgrade & persistence (API 36 emulator, airplane mode) | **Verified** | Build 16 → Build 17 in-place install preserved AMOLED theme, Grid layout, favorites, dictionary bookmarks, independent Gemology & Tools pins, and weight favorites/recents across process restart |
| On-device `IdentificationVerification` | **Passed** | 127 Atlas rows, 4,422 candidates, Corundum #1 / Ruby #2 / Quartz #3, 2,301 cut entries (`Round` 507, `Emerald` 72), 252 color contexts, reverse Diamond 1.00 ct round-trip (`6.489 mm`), new `SharedPreferences` persistence |
| Dictionary regression (Private) | **47 / 47 mandatory passed** | 5,445 / 5,445 valid keywords searchable (`99.982%` verified), 0 baseline losses, 0 missing valid keywords, 0 incorrect results |
| Dictionary regression (Standard + UI smoke) | **47 / 47 mandatory + 6 / 6 UI smoke passed** | 318 independently authored entries, 0 private profiles, 0 baseline losses |

## Outstanding limitations

- **Cut artwork taxonomy:** Source drawing names (`2,301` assets from `2,439` records) retain original archive labels and are not individually verified cutting-style classifications; `31` duplicate assets span conflicting view folders (`Unknown` view), `34` span `Multiple source groups`, and `4` are `Unclassified EPS`.
- **Unresolved dictionary & GIA audit rows:** `73,391` staging/source dictionary candidates and previously documented GIA manual unresolved profiles remain local pending scientific and redistribution review.
- **Physical-device acceptance:** Emulator verification passed in airplane mode; physical Android hardware acceptance remains open for the owner.
- **Deferred milestones:** v0.6.1–v1.0.0 remain deferred and out of production navigation pending owner approval.

## Physical-device acceptance checklist

1. Install the signed private Build 17 APK (`mineralatlas-0.6.0-professional-core-private-debug.apk`) in-place over Build 16 with airplane mode enabled; confirm existing favorites, collections, dictionary bookmarks, weight history, identification sessions, theme/AMOLED, and independent Gemology & Tools pinned layouts survive app restart.
2. Open **Gemology → Reverse Weight Calculator**:
   - Search and select **Diamond** (`Round` and `Oval`), enter `1.00 ct`, verify ~`6.49 mm` diameter at 60% depth, and confirm no SG field/duplication occurs.
   - Select **Corundum / Ruby** (`Oval`), verify automatic SG (`4.0`), adjust L:W ratio and depth % while target weight stays locked, test **Reset proportions**, switch locks to solve missing **Depth**, **Length**, and **Width**, verify forward check matches target weight, and save to weight history.
   - Switch to **Custom / Manual SG**, enter a custom material name and SG, and verify estimation and outline measurement schematics.
3. Open **Gemology → Hue, Tone and Saturation**:
   - Confirm general Hue/Tone/Saturation swatches and pins work with `None (general color reference)`.
   - Search **Ruby**, **Aquamarine**, **Alexandrite**, **Opal**, and **Sapphire**; verify characteristic hues, documented coloring agents (only where cited), absorption lines, pleochroism/fluorescence observations, and Atlas/Reference/Profile links.
4. Open **Gemology → Diamond Shapes & Cutting Styles**:
   - Verify `2,301` drawings load with thumbnails, filter by View (`Combined`, `Crown`, `Pavilion`, `Unclassified view`), Shape Family, Cutting Style, and Favorites, open a drawing (e.g., `CeylonCrn`), verify clean middots (`·`), zoom in/out, and favorite persistence after restart.
   - Verify `Browse related source drawings (N)` appears in Weight Estimator/Dictionary only when matching drawings exist.
5. Open **Identify** (Quick / Gemology / Mineralogy): verify mode headings/CTAs, collapsible section persistence after restart, active criteria counts, property info dialog dictionary links (including RI, SG, Birefringence), and offline Corundum/Ruby replay.
6. Open **Gem Property Atlas**, **Gem & Mineral Dictionary**, **Settings → About** (`Application version 0.6.0`), and verify launcher/splash/recent-apps branding on hardware.
