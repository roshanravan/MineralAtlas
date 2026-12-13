# MineralAtlas v0.8.5 Release Notes — Build 39

**Release Title:** Interactive Knowledge Maps Visual Graph Overhaul & Unified Gemstone & Diamond Inclusion Plotter  
**Version:** `0.8.5` (`versionCode = 39`, `versionName = "0.8.5"`)  
**Status:** Closed & Community Beta (Physical Device Feedback & Corrective Enhancement Addendum)  
**Branch:** `ag/graph-and-unified-plotter-v085` (stacked on verified `v0.8.4` Build 38 `5697eea`, Draft PR #37)  
**Previous Checkpoints Preserved:** Builds 17–38 untouched

---

## 1. Interactive Knowledge Maps — Visual Graph Overhaul (Root-Cause Fix)

### Root Cause Diagnosed on Physical Android Devices
1. **No text labels rendered:** The prior Canvas drew only unlabeled circles (`8f–15f` px), making nodes microscopic `2.5–5 dp` dots on `3×–4×` high-DPI phones.
2. **Upper-left clipping & unused canvas:** World coordinates were hardcoded in raw pixels with a fixed `pan = (24f, 24f)` offset and no bounding-box auto-fit or `density` conversion.
3. **Non-centroid zoom & node truncation:** Pinch zoom did not anchor to the gesture centroid, and a `.take(90)` cutoff clipped larger maps.

### What Was Rebuilt (`KnowledgeMapLayoutEngine.kt`, `KnowledgeMapScreen.kt`)
- **Density-independent `dp` world layout engine (KMP-ready, zero Android imports):** Computes non-overlapping rounded pill widths/heights in logical `dp`, centering the root node cleanly.
- **Two layout modes:** **Radial Mind Map** (centered root radiating across distinct color-coded branch sectors) and **Hierarchical Tree** (balanced horizontal tree with subtree leaf-weight spacing).
- **Automatic viewport centering & fit:** `computeFitTransform` automatically fits and centers the visible graph into both portrait and landscape viewports with legible scale clamping (`0.32×–1.35×` initial fit; `0.28×–3.2×` interactive zoom).
- **Readable rounded node pills:** Rendered with Compose `TextMeasurer` + `drawText` (`TextOverflow.Ellipsis`), distinct visual hierarchy for Root / Primary Branch / Leaf nodes, high-contrast light & dark branch palettes (8 color families), and smooth cubic Bézier curves.
- **Progressive branch collapse & controls:** Maps `> 18` nodes open with Root + Level-1 branches visible and `(+N)` hidden-descendant badges; individual branch tap-to-expand/collapse, **Expand All / Collapse All**, **Zoom − / +**, **Fit**, **Reset**, **Full-Screen** toggle, **Search & Jump to Node** (auto-expands ancestors and centers camera), preserved selected node across layouts, and full preservation of **Tree & Outline** mode and canonical MineralAtlas links.

---

## 2. Unified Gemstone & Diamond Inclusion Plotter

Supersedes the earlier exclusion of diamond inclusion plotting by delivering **one single shared plotting engine and saved-plot collection** (`InclusionPlotterEngine.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`, `PlotterTemplatePicker.kt`, `InclusionPlotterScreen.kt`) supporting:
- **Modes:** **Diamond**, **Colored Gemstone**, and **Custom** — zero duplicated plotter code (Tab 3 of *Colored Stone Clarity* embeds the same unified plotter).
- **Shared Cut Library Reuse (Zero Artwork Duplication):** Reuses the existing `2,297` lossless vector illustrations in `assets/cuts/vectors.bin` + `manifest.json` (`CutVectorStore`).
  - **Total illustrations audited:** `2,297`
  - **Validated plotting-compatible templates (Private Edition):** **`2,270`** (`630` Crown + `512` Pavilion + `1,128` Combined Crown & Pavilion)
  - **Verified strict 1-to-1 Crown + Pavilion pairs:** **`392`** (`0` ambiguous or invented pairs)
  - **Excluded from plotting templates:** **`27`** (`3` side-profile diagrams `Rbprofile.wmf`/`Rbprofile1.wmf`/`Rbprofile2.wmf` + `24` unclassified `Unknown` bead/multi-view diagrams)
  - **Built-in public templates (ALL Editions):** **`14`** clean-room outlines (`Round Brilliant`, `Oval Brilliant`, `Emerald / Octagon Step`, `Cushion`, `Pear Brilliant`, `Marquise Brilliant`, `Princess / Square Modified`, `Radiant Cut`, `Square Emerald (Asscher-Style)`, `Heart Brilliant`, `Trillion / Triangular`, `Cabochon`, `Old European Cut`, `Old Mine Cut`) + **User-Imported Custom Local Diagrams** via Android Document Picker (`OpenDocument`, stored offline in `filesDir/custom_plot_templates/`).
- **Template Picker & Direct Cut Library Handoff:** Searchable template picker with vector thumbnails, Shape/View/Paired/Historic/Favorites/Recent filters, plus a **`"Use as Plotting Template"`** button directly inside `CutLibrary.kt` cut details (automatically loading verified Crown+Pavilion pairs and clearly noting exclusions on the 27 side/unknown diagrams).
- **Full Interactive Plotting Tools:**
  - `28` plotting symbols explicitly tagging **`22` Standardized GIA-aligned** (`[Std]`: Red internal, Red+Green surface-reaching, Green external blemishes) vs. **`6` Colored-Stone / MineralAtlas Original** (`[Orig]`: Silk, Fingerprint/Veil, 2-/3-Phase, Color Zoning, Filled Fissure `(F)`, Custom Observation Marker).
  - Tap-to-place, **Select / Drag-to-Move**, **Resize (`50%–240%`)**, **Rotate (`-180°..+180°`)**, per-symbol **Notes**, and **Delete**.
  - **Freehand**, **Straight Line**, and **Curved** annotations (Red / Green / Blue ink + adjustable width).
  - **Undo & Redo** history stack, **Clear View**, **New Blank Plot**, **Zoom & Pan**, **Fit to Screen**, and optional **Orientation Grid & Crosshairs**.
- **Save, Migration, Comparison & Offline Export:**
  - Automatic zero-loss migration of existing `v0.8.2` saved plots (`mineralatlas_inclusion_plots` → `mineralatlas_unified_plots`).
  - Save, Reopen/Edit, Duplicate, Delete, and **Compare Two Saved Plots** side-by-side (Crown/Pavilion counts, shared/exclusive symbol diff, metadata differences).
  - **Export PNG**, **Export SVG**, **Export printable PDF**, Copy Text Summary, and **Share via Android Share Sheet** (`androidx.core.content.FileProvider`, **zero `INTERNET` permission**).
- **Professional Examination Metadata (`v0.9.0` Workbench Ready):** Ref/inventory #, title, species/variety, Natural/Synthetic/Simulant/Composite/Undetermined/Not-Examined status, shape/cut, measurements, weight, clarity type, manual clarity note, magnification, crown/pavilion/inclusion/treatment observations, date, examiner notes, custom reference, and explicit non-certificate disclaimer (never auto-infers clarity grade, origin, or treatment).
- **App-Wide Access:** Accessible from **Gemology**, **Tools**, **Colored Stone Clarity** (Tab 3), **Diamond Grading & Screening Lab** (*Diamond Plotter* button), **Diamond Shapes & Cuts** (*Use as Plotting Template* button), and **Universal Tool Finder**.

---

## 3. Verification, Test Results & Signed Build 39 APKs

- **Python Scientific & Manifest Audit:** `57 / 57` tests PASSED (`tools/science/test_cut_plotting_templates.py` verified all `12` maps / `748` nodes and exact `2,270` compatible / `392` paired / `27` excluded cut counts).
- **Android JVM Unit Tests:** `128 / 128` tests PASSED (`KnowledgeMapLayoutEngineTest`, `InclusionPlotterEngineTest`, plus full regression suite).
- **Android Lint (`lintDebug`):** `0` errors.
- **Emulator Visual Note:** Local Windows WHPX returns `E_ACCESSDENIED` (`hr=80070005`) with no local AVD present; GitHub Actions `dictionary-search` runs on a real cloud KVM Android API 35 emulator. Real-device UI visual inspection awaits physical Android device testing.
- **Continuous Signing Certificate SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`
- **Security & Isolation Audit:** `0` network permissions (`INTERNET` / `ACCESS_NETWORK_STATE`), `0` EPS files, `FileProvider` scoped strictly to `cacheDir/plot_exports/`, strict Private vs. Standard/Community Beta isolation.

| Edition | APK Path | Size | SHA-256 |
| --- | --- | --- | --- |
| **Standard (Public-Safe)** | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-standard.apk` | `15,000,745 B` (`14.31 MB`) | `485145190af7f4360d0ce25f599105bcb23dbfa3116638470d3b4ccd9315198d` |
| **Community Beta** | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-community-beta.apk` | `15,000,745 B` (`14.31 MB`) | `bcf1eef3347a60f73b76de38fabfb93af828710e86aa16cedde06977c50fe27a` |
| **Private Scientific** | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-private-scientific.apk` | `186,184,803 B` (`177.56 MB`) | `a5cae73606a27e4dd2ac57736ab2dd714326afc0ab27da82b5d8c0e576102adf` |
