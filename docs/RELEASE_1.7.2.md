# MineralAtlas v1.7.2 — Classic Diamond Illustrations & Refinements

**Release Type:** Official Unified Single-Edition Full Release (`com.roshanravan.mineralatlas`)
**Version / Build:** `v1.7.2` (`versionCode = 61`)
**Platform:** Android 8.0+ (API 26+) · Offline-First · Permanent RSA-4096 Production Signing

---

## Download & Integrity Verification

| Artifact | Value |
| :--- | :--- |
| **APK Filename** | [`MineralAtlas-v1.7.2-full.apk`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.7.2/MineralAtlas-v1.7.2-full.apk) |
| **Checksum File** | [`MineralAtlas-v1.7.2-full.apk.sha256`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.7.2/MineralAtlas-v1.7.2-full.apk.sha256) |
| **Sanitized Release Manifest** | [`MineralAtlas-v1.7.2-release-manifest.json`](https://github.com/roshanravan/MineralAtlas/releases/download/v1.7.2/MineralAtlas-v1.7.2-release-manifest.json) |
| **APK File Size** | `187,468,107` bytes (`178.78 MiB`) |
| **APK SHA-256** | `6f93cecfe6fcc9c6e0f3b4764a6cbeab134804dd53c7d276e8b12d4db60b9b0a` |
| **Signing Certificate SHA-256** | `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` |
| **Bundled Assets** | `8,100` total (`4,794` cut artwork files · `1,633` specimen photos · `1,633` thumbnails) |
| **Obtainium APK Filter** | `MineralAtlas-.*-full\.apk$` |

Lossless in-place upgrade from `v1.7.1` (Build 60), `v1.7.0` (Build 59), `v1.5.0` (Build 57), and earlier Full Edition releases using the same permanent production signing certificate with zero changes to SQLite v3 schemas or Android permissions.

---

## What's New in v1.7.2 (Build 61)

### 1. Original Classic Pinkish Diamond Illustrations Restored (50 Individual Shapes · 49 Side-Profile Views)

Recovered all **50 individual classic pinkish diamond illustrations** from the original vector EPS plates (`Plate I — Diamond shapes collection - part 1` and `Plate II — Diamond shapes collection - part 2`, 25 shapes each) rendered at 450 DPI into crisp WebP assets (`720×720` px full multi-view + `240×240` px thumbnails) alongside **49 clean isolated Crown/Girdle/Pavilion side-profile views** (`640×440` px WebP + thumbnails; every shape except `Sphere`), while preserving all **2,297 existing WMF-derived technical line drawings** untouched (`2,347` total verified cut entries in `manifest.json` schema `2`).

- **Zero composite sheets displayed as shapes:** Every plate grid cell is individually extracted and cataloged with its exact original printed name, source plate, outline family, cutting style, view coverage, and normalized search aliases.
- **Complete 50-shape catalog:**
  - **Plate I (1–25):** Classic round, Royal, Trilliant, Pear (Tear), Half dutch rose, Asscher, Princess, Heart, Octagon, Holland rose / double rose, Trillion, Emerald, Radiant, Marquise, Cross rose, Oval, Double, Split-brilliant, Cushion (old mine), English round cut, Pentagon, Tapered baguette, Square, Baguette, Hexagon.
  - **Plate II (26–50):** Single, Swiss, Briolette, Drop, Scissor, Portuguese rose, Trap, Bead, Sphere *(no separate pavilion side profile)*, Zircon, Marigold, Sunflower, Fire rose, Zinnia, Dahlia, Point, French, Table, Lozenge, Trapeze, Long octagon, Shield, Keystone, Bevel, Triangle.

### 2. Diamond Shapes & Cuts — Default Classic Collection, Filtering & Sorting (`CutLibrary.kt`)

- **`Classic Illustrations (50)` is now the default collection**, paired with **`Technical Line Drawings (2,297)`** and **`All Illustrations (2,347)`**.
- **Complete filtering:** Search across all `2,347` cuts (preserving original spelling plus normalized aliases such as `OMC`, `Asscher`/`Square Emerald`, `Trilliant`/`Trillion`, `Pear (Tear)`), View (`Crown`, `Pavilion`, `Side profile`, `Crown & Pavilion`), Shape family, Cutting style, Antique & Historic, Favorites, and verified Table %.
- **Complete sorting:** `Source plate order` (default for Classic), `Name A–Z`, `Name Z–A`, `Shape family`, `Cutting style`, `Table % ↑`, and `Table % ↓`.
- **Zoomable Complete Multi-View ↔ Side-Profile View Switcher:** Open any Classic illustration to pinch-zoom/pan, toggle seamlessly between the full multi-view plate and the isolated side-profile view, inspect source plate & cutting-style metadata, or launch directly into the Inclusion Plotter (`Use as Plotting Template` or `Plot Side-Profile View Only`).

### 3. Unified Inclusion Plotter — Classic Multi-View & Side-Profile Templates

- Restores all **50 Classic Illustrations** and **49 Classic Side-Profile views** as optional plotting templates (`PlotTemplateSource.CutLibraryClassic`) alongside all **`2,270` preserved WMF vector templates**, **`446` verified Crown+Pavilion pairs**, **`14` Built-In public templates**, and **Custom Diagram Import**.
- Adds **`Classic Illustrations (50)`** and **`Classic Side-Profiles (49)`** tabs in `PlotterTemplatePickerDialog` with full-screen Complete ↔ Side-Profile preview switching and a quick on-canvas Complete ↔ Side-Profile toggle.
- Supports all 26 GIA DDG-11 symbols, 10 vector drawing tools, Undo/Redo, grouping, saved-plot backward compatibility, and clean **PNG, SVG (with embedded template image), and printable PDF** export.

### 4. Shared Zero-Duplication Visual References Across Diamond & Glossary Tools

Reusable collapsible `ClassicDiamondReferenceCard` (explicitly labeled as a **visual orientation reference only — not a dimensional calculation or grading model**) integrated without duplicating assets into:

- **Diamond Recut & Yield Planner (`DiamondRecutScreen.kt`)** — Classic Round side-profile & multi-view visual reference alongside the analytical 2D meridional geometry.
- **Diamond Proportions & Cut Geometry (`DiamondGradingScreen.kt`)** — Classic Round side-profile reference beside the live trigonometric cross-section.
- **Colored Stone Cutting Quality Evaluator (`ColoredStoneClarityScreen.kt`)** — Dynamic classic profile reference synced to the selected cut preset (`Oval`, `Round Brilliant`, `Cushion`, `Emerald Step`, `Pear`).
- **Gemological Glossary (`DictionaryScreen.kt`)** — Automatic classic diamond illustration card on matching `Cutting` glossary definitions via `findClassicCutForGlossaryTerm()`.

### 5. About & Dynamic Version History Correction (`AboutHubScreens.kt`)

- Replaced the outdated static subtitle (`"Verified milestones from v0.1.0 to v1.1.0"`) with a dynamic reference (`"Verified milestones from v0.1.0 to v${BuildConfig.VERSION_NAME}"` / `buildInfo.versionName`) so future releases remain current automatically.
- Updated `Version History` to cover every documented milestone from `v0.1.0` through `v1.7.2 (Build 61)` (including internal baseline `v1.3.0 Build 56`).
- Refreshed outdated `Open-Source Project`, `Privacy & Offline Architecture`, `Contact & Support`, and `Scientific Database Information` descriptions with live Classic + Side-Profile + Technical cut counts.

---

## Automated Verification Summary

- **Python Scientific Test Suite (`tools/science`):** `81 / 81` tests passed (including live verification of all `2,347` manifest entries, `50` classic WebP pairs, `49` side-profile WebP pairs, and `2,297` preserved WMF records).
- **Kotlin / JVM Unit Tests (`testDebugUnitTest`):** `232 / 232` tests passed (including schema v1/v2 validation, glossary cut mapping, plate-order sorting, unified search ranking across classic + technical cuts, classic/side-profile Inclusion Plotter compatibility & SVG export, and dynamic About Version History checks).
- **Android Lint (`lintDebug`):** Passed with zero errors.
- **Production APK Verification:** `apksigner` RSA-4096 signature verified, `aapt` package/version/permissions/`usesCleartextTraffic=false` verified, ZIP integrity verified, zero Rapaport CSVs bundled.
- **Scope & Governance Preserved:** `WP-08` Photographic Color Analyzer remains `RESEARCH ONLY` (`DEC-06`); `VAL-01` (RIT Munsell) & `VAL-02` (CIE `CC BY-SA 4.0`) remain unbundled; Cycle II statutory/regulatory gates remain disabled; unfinished research tracks remain strictly excluded.
