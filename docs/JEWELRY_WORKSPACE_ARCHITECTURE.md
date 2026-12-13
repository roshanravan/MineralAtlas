# MineralAtlas — Dedicated Jewelry Workspace & 6-Workspace Navigation Architecture

**Version:** `v1.0.0-rc2` (Build 43) · **Status:** Implemented & Verified

## 1. Architectural Motivation

As MineralAtlas expanded across `v0.7.3`–`v0.9.5` with Precious Metals & 60 Jeweler's Calculators (`v0.8.3`), the 208-profile Jewelry Design, Settings, Finishes, Chains, Clasps, Enameling & Anatomy Atlas (`v0.8.4`), Jewelry History & Period Assistant (`v0.7.3`–`v0.7.4`), and the Unified Professional Examination Workbench (`v0.9.0`), housing all jewelry workflows solely inside `Gemology` or `Tools` created unnecessary scrolling and blurred the boundary between **gemological identification** and **bench/estate jewelry practice**.

## 2. Navigation Design Decision (6 Primary Workspaces)

MineralAtlas adopts a **6-workspace adaptive navigation model**:

1. **Discover** — Launchpad, Universal Tool Finder, Collection/Favorites, recent items, and highlights.
2. **Explore** — Mineral Encyclopedia and crystallographic/chemical discovery.
3. **Identify** — Quick, Gemology, and Mineralogy diagnostic identification engine.
4. **Gemology** — Gemological laboratories, optical/spectral tools, Diamond & Pearl labs, Gemstone Encyclopedia, Treatments/Origins/Trade Color Terms, Inclusion Plotter, and Dictionary.
5. **Jewelry** — Dedicated professional jewelry hub (metals, 60 jeweler's calculators, design/settings/anatomy, manufacturing/surface treatments, jewelry history/period ID, and Examination Workbench).
6. **Tools** — Complete grouped catalog of all 38 calculators, laboratories, references, Help Center, and Testing Assistant.

### Responsive Presentation (`MainActivity.kt`)
- **Portrait phones (`screenWidthDp < 600`):** Compact single-line 6-tab Material 3 `NavigationBar` (`fontSize = 10.sp`, `maxLines = 1`, `softWrap = false`, `alwaysShowLabel = true`) with bespoke geometric `ScienceGlyph.Ring` for Jewelry and `ScienceGlyph.Diamond` for Gemology so every label—including `"Gemology"` and `"Jewelry"`—renders legibly on 360–430 dp screens without wrapping or cryptic ellipsis.
- **Landscape phones & tablets (`screenWidthDp >= 600`):** Automatically transitions to a left-hand Material 3 `NavigationRail` wrapping the main `Scaffold`, maximizing vertical viewport height for calculators, diagrams, and examination dossiers.

## 3. Six Structured Categories Inside `JewelryWorkspaceHome`

Implemented in `JewelryWorkspaceScreen.kt`:

1. **Precious Metals & Metallurgy** — Precious Metals & Alloy Calculators (15 tools) + 31-Alloy Metallurgy, Fineness & Assay/XRF Limitations Reference.
2. **Professional Jeweler's Calculators** — Ring & Setting (8), Bracelet & Bangle (7), Necklace & Chain (8), Earring & Matching (5), Ring Size Converter, and Unit Converter.
3. **Jewelry Design & Construction** — Jewelry Styles (68 forms + 2011 Bilingual Deck), Gemstone Settings & Comparison (25), Chain Constructions (21), Clasps & Findings (24), Interactive Jewelry Anatomy (10 zoomable diagrams, 50 Dictionary hotspots).
4. **Manufacturing & Surface Treatments** — Manufacturing & Bench Calculators (11: wax-to-metal, casting shrinkage, AWG/SWG, markup vs. margin), Faraday Plating Calculators (6), Surface Finishes (22), Plating & Coatings (18), Decorative & Enameling Techniques (30).
5. **Jewelry History & Education** — Jewelry History Atlas (42 Western & global eras, 14 houses, cut evolution, mourning), Jewelry Period Identification Assistant, and Interactive Knowledge Maps (12 maps, 748 nodes).
6. **Professional Jewelry Examination** — Unified Professional Examination Workbench, Professional Jewelry Description Builder, Unified Gemstone & Diamond Inclusion Plotter, and Calibrated Size & Weight.

## 4. Single-Source-of-Truth Canonical Sharing & Guardrails

- **Zero Duplication:** Every card in `JewelryWorkspaceHome` launches the exact same canonical `Toolkit` route and subtool deep link used by `Gemology`, `Tools`, and `UniversalSearchScreen`. Saved dossiers, inclusion plots, calculation history, favorites, and dictionary bookmarks are shared instantaneously across workspaces.
- **Independent Pinning:** `PinSurface.Jewelry` (`PinnedTools.kt` + `AtlasPreferences.jewelryPins`) persists a dedicated Jewelry pinned-tool bar independently of `PinSurface.Gemology` and `PinSurface.Tools`.
- **Intentional Scope Guardrails:** Photographic hallmark databases, automated maker's-mark photo recognition, and signature authentication remain **strictly excluded** for scientific and legal integrity. Only text-based nominal purity stamp references and observed text stamp recording in dossiers are supported.
