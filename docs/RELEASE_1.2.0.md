# MineralAtlas v1.2.0 (Build 54) — Diamond Recut & Yield Planner & Inclusion Plotter Scientific Upgrade

**Release Date:** December 2026  
**Version:** `v1.2.0` (`versionCode = 54`)  
**Edition:** **MineralAtlas Full Edition** *(Single Official Public Edition)*  
**Package ID:** `com.roshanravan.mineralatlas`  
**Minimum Android:** Android 8.0 (API 26) · Target SDK 36  
**APK Asset:** `MineralAtlas-v1.2.0-full.apk` (`183,385,613` bytes / `174.89 MiB`)  
**APK SHA-256:** `b5f32024fcd5f74058e84c61b81d16972a0d97bbacad47524f8c22e50c5c8409`  
**Signing Certificate SHA-256:**  
`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

---

## Highlights

### 1. Diamond Recut & Yield Planner (Scientifically Qualified — Round Brilliant Only)
Introduces a dedicated offline Round Brilliant diamond recutting decision workbench built on six scientifically qualified analytical modules (`Gemology → Diamond Recut & Yield Planner`, `Tools → Specialized laboratories`, and Universal Search):

1. **Diamond Geometry Calculator & Model-Consistency Check:** Exact forward/reverse crown/pavilion trigonometry, out-of-roundness (`OOR%`), calculated vs. measured total depth diagnostics, and explicitly labeled **Software Scope / Model-Consistency Thresholds** (`15%` OOR, `4.5 pts / 2.0 pts` depth discrepancy, `±12%` weight ratio check — explicitly identified as software modeling boundaries rather than laboratory grading rules).
2. **Round Brilliant Recut Planner (2D Meridional Containment & 57-Facet 3D Polyhedral Verification):** Supports **User-Defined Target**, **Balanced Proportions** (descriptive geometric configuration — never a cut grade guarantee), and **Maximum Modeled Retention Within Selected Proportions** with disclosed search intervals. Uses exact convex meridional linear programming verified against a closed 112-triangle 57-facet Round Brilliant 3D polyhedron (`k_57 = 0.99806`).
3. **Modeled Weight & Yield Estimation (Zero Silent Clamping):** Reports separate density-based and original-weight-calibrated finished weight estimates, preserves un-clamped density outputs with explicit warnings when density exceeds measured weight, rejects geometrically impossible `volumeRatio > 1.0` states as `CANNOT DETERMINE`, and propagates independent `(D_min, D_max, CA, PA, Weight)` uncertainty respecting `D_min <= D_max` as a **Modeled Measurement Sensitivity Range** disclosing included and excluded error sources.
4. **Interactive 2D Meridional Geometry Overlay:** Zoomable cross-section comparing original vs. target Round Brilliant profiles with `Preview at Full D_min` synchronized directly to the containment solver's exact vertical offset.
5. **Commercial Weight Threshold Preservation:** Evaluates standard commercial thresholds (`0.30`, `0.50`, `0.70`, `0.90`, `1.00`, `1.50`, `2.00`, `3.00`, `4.00`, `5.00`, `10.00 ct`) plus custom thresholds, flagging thresholds above original weight as impossible and distinguishing clear preservation, sensitivity-range border risk, and threshold loss.
6. **Synchronized Exact `BigDecimal` Financial Recut Analysis & Qualitative Examination Checklist:** Integrates with the user's local **Diamond Price Calculator** pricing sources (locally cached authorized Rapaport lists, imported custom CSVs, or Manual Pricing, honoring Traditional List 5 and optional List 10; zero bundled proprietary pricing data). Calculates exact Net Market Value Change, Net Financial Gain/Loss after recut expenses, ROI, and Break-Even Required After Price/Weight, supports optional manual finished-weight override (e.g., from a cutter's 3D optical scan), links saved Inclusion Plots, provides a non-numerical Qualitative Examination Checklist, and exports printable US-Letter PDF and text summaries.

#### Scientific Scope & Explicit Limitations
- Every output is explicitly classified as **`CALCULATED`** (exact algebraic/financial identity), **`MODELED ESTIMATE`** (idealized axisymmetric/57-facet geometric estimate), or **`CANNOT DETERMINE`** (missing, invalid, non-finite, negative, or out-of-scope input — never silently substituted with defaults).
- **All numeric measurement fields open blank on launch**; 4 worked reference demonstrations are available strictly on demand inside the **Help & Examples** dialog.
- **Empirical Accuracy Notice:** Real-world diamond manufacturing yield accuracy has **not** been empirically established against paired before-and-after recutting datasets. This tool does **not** replace Sarine, Helium, or OGI optical 3D scanning or physical examination by a qualified diamond cutter.
- **Explicitly Excluded:** Fancy-shape and antique-cut recutting, guaranteed laboratory cut/color/clarity grade predictions, quantitative chip-removal yield, 2D-to-3D inclusion-removal yield, and numerical breakage probabilities.

---

### 2. Inclusion Plotter Scientific Correction & Professional Editing Upgrade
Comprehensive scientific and vector-editing overhaul of MineralAtlas's Unified Gemstone & Diamond Inclusion Plotter based directly on **GIA Diamonds and Diamond Grading, Assignment 11, Grading Clarity, page 20 (Plotting Symbols and Abbreviations)**:

- **Centralized `InclusionPlotSymbolLibrary` (Single Source of Truth):** Drives Android Compose Canvas, searchable vector-preview Symbol Picker, Reference Legend dialog, saved plots, and **SVG, PNG, and PDF exports** from one exact vector geometry library.
- **All 26 GIA DDG-11 p. 20 Standard Plotting Representations (`15` Internal + `11` External):**
  - Exact GIA scientific vector colors: **Red** `#CD0D40`, **Green** `#00A786`, **Black** `#1A1A1A`, and **Blue** `#1565C0` (custom observations only), preserved on a neutral light-paper scientific plotting canvas in both Light and Dark themes.
  - Discrete dot/dash vector geometry preventing small-scale ink merging on **Cloud** (22 dots), **Internal Graining** (6 dashes), **Surface Graining** (6 dashes), and **Metalwork** (5 dashes).
  - Exact multicolored red-and-green symbols for **Cavity**, **Indented Natural**, **Knot**, and **Laser Drill-hole**; Red-only **Chip**; Black **Extra Facet**; plus 6 Colored-Stone / Original bench symbols and **5 GIA Non-Plotted Characteristics** report comments (*Internal Laser Drilling*, *Bearded Girdle*, *Lizard Skin*, *Etch Channels*, *Natural Radiation Stains*).
- **Professional Vector Editing Suite:**
  - **10 Editable Vector Drawing Tools:** Freehand, Line, Dashed Line, Curve, Circle/Ellipse, Polygon, Parallel Lines, Hatched Area, Dot, and Text Note.
  - Full object selection, smooth drag-to-move (single Undo step per drag), uniform resize + collapsible **Advanced Independent X / Y Scale**, rotation (`−15° / +15°` + continuous slider), stroke thickness, custom annotation recoloring, duplication, Z-order (`Front / Back`), and **multi-select multicolored Grouping & Ungrouping**.
  - Full backward compatibility with saved v0.8.2 and v2 inclusion plots (schema v3), preserving legacy retired symbol labels safely.

---

## Verification Summary
- **Python Scientific Test Suite:** `70 / 70` passing (including independent self-contained 112-triangle 57-facet 3D polyhedron, closed-form LP, and exact `Decimal` financial verification in `tools/science/test_diamond_recut_engine.py`).
- **Kotlin / JVM Unit Tests:** `185 / 185` passing across `41` test suites (`DiamondRecutEngineTest`, `InclusionPlotterEngineTest`, `V100ReleaseFeaturesTest`, `Build47AcceptanceTest`, `HelpAndTestingRegistryTest`, `PublicReleaseReadinessTest`, `ResponsiveAndHomePinsTest`, etc.).
- **Total Automated Tests:** **255 / 255 passed**, **0 Android Lint errors**, **0 Kotlin compiler warnings**.
- **Production APK Verification:** Verified via `apksigner --verbose --print-certs` (exact permanent RSA-4096 certificate fingerprint match), `aapt dump badging/permissions/xmltree` (`com.roshanravan.mineralatlas`, `versionCode=54`, `versionName=1.2.0`, `usesCleartextTraffic=false`, zero unexpected permissions), ZIP integrity (`testzip`), `7,899` bundled Full Edition offline assets (`4,596` cut drawings, `1,633` mineral photos, `1,633` thumbnails), zero bundled Rapaport CSVs, and post-publication public GitHub download SHA-256 + certificate re-verification.

---

## Full Edition Single-Release Policy & Upgrade Path
- MineralAtlas publishes **only the Full Edition** (`MineralAtlas-v1.2.0-full.apk`, `com.roshanravan.mineralatlas`) signed with the permanent RSA-4096 production key.
- **In-Place Upgrade:** Install `MineralAtlas-v1.2.0-full.apk` directly over `v1.0.0`, `v1.0.1`, or `v1.1.0`; all local preferences, price lists, credentials, Memory entries, favorites, pins, dossiers, and saved inclusion plots are preserved automatically.
- **Obtainium Filter Regex:** `MineralAtlas-.*-full\.apk$`
