# Development status

## v1.0.0-rc2 Master Enhancement Release Candidate (Build 43)

Build 43 (`versionCode = 43`, `versionName = "1.0.0-rc2"`, status: **Master Enhancement Release Candidate**) is delivered on stacked branch `ag/master-enhancement-v100-rc2` (descended from verified `v1.0.0` RC Build 42 `b6f655d`, implementing the consolidated Master Enhancement Directive while preserving Builds 17–42 untouched; stopped cleanly awaiting explicit owner authorization before any PR merges or external publication).

- **Dedicated Jewelry Workspace & 6-Workspace Adaptive Navigation (`JewelryWorkspaceScreen.kt`, `PinnedTools.kt`, `AtlasPreferences.kt`, `MainActivity.kt`, `ScienceIcons.kt`):**
  - Expanded primary navigation to 6 workspaces (`Discover`, `Explore`, `Identify`, `Gemology`, `Jewelry`, `Tools`) with compact single-line portrait `NavigationBar` and responsive landscape/tablet `NavigationRail` (`screenWidthDp >= 600`), 6 structured Jewelry categories sharing canonical engines/databases with zero duplication, independent `PinSurface.Jewelry` pinning, and bespoke `ScienceGlyph.Ring`.
- **100% Tool-Specific Offline Help System & Guided Experience (`HelpRegistry.kt`, `HelpAndGuidanceScreens.kt`, `UniversalSearchScreen.kt`):**
  - `94` tailored offline help entries covering **`83 / 83` (100%)** of registered features across all `22` Help Center categories + `15` independently verified Practical Examples (`[DEMO EXAMPLE]` copy/launch safety), persistent toolbar `?` non-destructive overlay, 5-step upgrade-safe First-Launch Onboarding, upgrade-only What's New, natural-language `"How do I ...?"` search integrated directly into `Universal Tool Finder`, and non-destructive `Reset Hints` preserving all user data.
- **Official Links, Community & Voluntary Creator Support (`CreatorPortfolio.kt`, `AboutHubScreens.kt`, `BetaFeedbackScreen.kt`, `.github/FUNDING.yml`, `README.md`, `docs/COMMUNITY_OUTREACH.md`):**
  - Wired single-source-of-truth official links (`https://roshanravan.url.lol/mineralatlas`, `https://github.com/roshanravan`, `roshanravan@gmail.com`, `https://ko-fi.com/roshanravan`, private MineralAtlas repo hidden while `isRepositoryPublic = false`), reorganized `AboutHub` into 6 clean sections with tasteful voluntary Buy Me a Coffee support (zero pop-ups/ads/paywalls), and recorded Barbra Voltaire / GemologyOnline outreach governance notes.
- **In-App Testing Assistant & Comprehensive Testing Infrastructure (`TestingRegistry.kt`, `TestingAssistantStore.kt`, `TestingAssistantExporter.kt`, `TestingAssistantScreen.kt`, `file_paths.xml`):**
  - `107` structured manual test cases across all `14` testing categories with direct `"Open Tool"` launch, build-aware regression re-testing flags, local screenshot attachments, explicit opt-in device-info consent, strict isolation from private dossiers/plots, and offline **TXT, CSV, JSON, and multi-page PDF** export via `FileProvider`.
- **Scientific Library Continuity (Batch 3):** Analyzed `+260` additional read-only records (`664` full-content analyzed, `2,602` content-accessible, `2,554` relevant extracted, `2,037` validated/integrated across `29,704` unique indexed items; `docs/SCIENTIFIC_EXTRACTION_STATUS.md`).
- **Documentation & Machine-Readable Coverage Inventories:** Added `docs/JEWELRY_WORKSPACE_ARCHITECTURE.md`, `docs/HELP_SYSTEM_ARCHITECTURE.md`, `docs/HELP_COVERAGE_REPORT.md`, `docs/help_coverage_inventory.json`, `docs/MINERALATLAS_USER_GUIDE.md`, `docs/PHYSICAL_DEVICE_TESTING_GUIDE.md`, `docs/MASTER_TESTING_CHECKLIST.md`, `docs/FEATURE_TEST_COVERAGE_REPORT.md`, `docs/testing_coverage_inventory.json`, `docs/COMMUNITY_OUTREACH.md`, `docs/CONSOLIDATED_FEATURE_INVENTORY.md`, `docs/PROFESSIONAL_WORKBENCH_ARCHITECTURE.md`, `docs/SCIENTIFIC_VALIDATION_REPORT.md`, `docs/RELEASE_READINESS_REPORT.md`, and `docs/RELEASE_1.0.0_RC2.md`.
- **Verification:** `63` Python + `143` JVM (**206 / 206** passed), `:app:lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 186,823,863 B`, `Standard = 15,639,805 B`, `Community Beta = 15,639,805 B`), local release package `.local/releases/v1.0.0-rc2-build43/`. [v1.0.0-rc2 Release notes](docs/RELEASE_1.0.0_RC2.md)

## v1.0.0 Stable Release Candidate (Build 42)

Build 42 (`versionCode = 42`, `versionName = "1.0.0"`, status: **Stable Release Candidate**) is delivered on stacked branch `ag/stable-rc-v100` (descended from verified v0.9.5 Build 41 `0b2a323`, completing the authorized continuous sequence `v0.9.0` → `v0.9.5` → `v1.0.0` RC while preserving Builds 17–41 untouched; stopped cleanly awaiting explicit owner authorization before any PR merges or external publication).

- **Complete Android-First Release Candidate:** Integrates all `35` MineralAtlas tools & laboratories (`81` Universal Tool Finder destinations), `11` verified public scientific JSON datasets, `14` Private Scientific SQLite databases, `2,297` vector diamond cut drawings (`2,270` plotting-compatible / `392` verified C+P pairs), `60` validated Jeweler's Lab calculators, `208` Design & Manufacturing profiles, `12` overhauled Visual Graph Knowledge Maps (`748` nodes), Unified Gemstone & Diamond Inclusion Plotter, Unified Professional Examination Workbench, library-discovered physics enhancements, and Settings Offline Backup & Restore.
- **Verification:** `62` Python + `136` JVM (**198 / 198** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 186,430,603 B`, `Standard = 15,246,549 B`, `Community Beta = 15,246,549 B`), local release package `.local/releases/v1.0.0-rc-build42/`. [v1.0.0 RC Release notes](docs/RELEASE_1.0.0_RC.md)

## v0.9.5 Public Release Preparation (Build 41)

Build 41 (`versionCode = 41`, `versionName = "0.9.5"`, status: **Public Release Preparation**) is delivered on stacked branch `ag/public-release-prep-v095` (descended from verified v0.9.0 Build 40 `27c19d9`, preserving Builds 17–40 untouched).

- **Public Dataset Verification, Routing Integrity & Offline Portability (`test_public_release_readiness.py`, `PublicReleaseReadinessTest.kt`, `MainActivity.kt`, `InclusionPlotterStore.kt`):**
  - Verified all `11` public scientific JSON assets + `portfolio.json`, zero private/EPS asset leaks, offline manifest guarantees, and complete `FeatureRegistry` ↔ `Toolkit` ↔ `ScienceGlyph` integrity (caught & repaired 2 dangling `relatedFeatureIds` in `UniversalSearchEngine.kt`). Added **Offline Backup & Data Portability** in **Settings** for local JSON backup/restore of Examination Workbench Dossiers and Saved Inclusion Plots.
- **Verification:** `62` Python + `136` JVM (**198 / 198** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 186,430,607 B`, `Standard = 15,246,549 B`, `Community Beta = 15,246,549 B`), local release package `.local/releases/v0.9.5-build41/`. [v0.9.5 Release notes](docs/RELEASE_0.9.5.md)

## v0.9.0 Unified Professional Examination, Description, Condition & Provenance Workbench (Closed & Community Beta)

Build 40 (`versionCode = 40`, `versionName = "0.9.0"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/examination-workbench-v090` (descended from verified v0.8.5 Build 39 `d409e4d`, preserving Builds 17–39 untouched).

- **Unified Professional Examination Workbench (`ExaminationWorkbenchEngine.kt`, `ExaminationWorkbenchStore.kt`, `ExaminationWorkbenchExporter.kt`, `ExaminationWorkbenchScreen.kt`, `ExaminationWorkbenchPanels.kt`):**
  - Built 6-tab offline multi-gemstone & multi-metal examination environment (**Overview**, **Gemstones**, **Metals & Build**, **Condition**, **Provenance**, **Worksheet & Report**) integrating Trade Description Builder, linked Unified Inclusion Plots, textual observed purity stamps & signatures, construction/period assessment, component condition/damage/repairs logs, user-supplied provenance, local offline photo/doc attachments, Cost & Value Worksheet (explicit Markup vs. Gross Margin), printable multi-page PDF / Text / offline JSON Backup & Restore, and Android Share via `FileProvider`.
- **Library-Discovered Autonomous Scientific Improvements (`ScientificEnhancementsEngine.kt`, `analyze_scientific_library.py`):**
  - Added Spectroscopy Unit & Raman Shift Converter (`OpticsLabScreen.kt` **Units & Raman** tab), Fresnel Reflectance/Brewster Angle/Lapidary Minimum Pavilion Angle Guide (`CriticalAngleTool`), Hydrostatic SG Water-Temperature (`15–30 °C`) & Heavy-Liquid Presets (`GravityTool`), Absolute Knoop Indentation Hardness (`MohsTool`), and Melee Diamond Sieve-Size reference (`ParcelTool`). Authored [CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md](docs/CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md), [SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md](docs/SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md), and [FEATURE_DISCOVERY_REPORT.md](docs/FEATURE_DISCOVERY_REPORT.md) with persistent 12-state lifecycle tracking in `scientific_library_index.sqlite`.
- **Verification:** `58` Python + `133` JVM (**191 / 191** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 186,430,607 B`, `Standard = 15,246,549 B`, `Community Beta = 15,246,549 B`), local release package `.local/releases/v0.9.0-build40/`. [v0.9.0 Release notes](docs/RELEASE_0.9.0.md)

## v0.8.5 Interactive Knowledge Maps Visual Graph Overhaul & Unified Gemstone & Diamond Inclusion Plotter (Closed & Community Beta)

Build 39 (`versionCode = 39`, `versionName = "0.8.5"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/graph-and-unified-plotter-v085` (descended from verified v0.8.4 Build 38 `5697eea`, addressing the Physical Device Feedback & Corrective Enhancement addendum while preserving Builds 17–38 untouched; stopped cleanly awaiting owner approval before `v0.9.0`).

- **Interactive Knowledge Maps Visual Graph Overhaul (`KnowledgeMapLayoutEngine.kt`, `KnowledgeMapScreen.kt`):**
  - Replaced raw pixel dot layout with KMP-ready density-independent `dp` world layouts (**Radial Mind Map** & **Hierarchical Tree**), automatic portrait/landscape viewport centering & fit, crisp `TextMeasurer` rounded labeled node pills, 8 light/dark branch color families, smooth cubic Bézier edges, progressive initial collapse on maps `> 18` nodes with `(+N)` hidden descendant badges, centroid-anchored pinch-to-zoom, Zoom `−`/`+`, Fit, Reset, Full-Screen mode, and Search & Jump to Node while preserving Tree & Outline mode and canonical links.
- **Unified Gemstone & Diamond Inclusion Plotter (`InclusionPlotterEngine.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`, `PlotterTemplatePicker.kt`, `InclusionPlotterScreen.kt`):**
  - Unified **Diamond**, **Colored Gemstone**, and **Custom** plotting in ONE shared engine and saved-plot collection (superseding prior diamond-plotter exclusion; embedding seamlessly in Colored Stone Clarity Tab 3; zero duplicated plotters). Reuses the existing `2,297` lossless vector diagrams in `assets/cuts/vectors.bin` (`2,270` validated plotting-compatible templates: `630` Crown, `512` Pavilion, `1,128` Combined; `392` verified strict 1-to-1 Crown+Pavilion pairs; `27` excluded: `3` side profiles + `24` unclassified views) alongside `14` built-in public templates & local Android Document Picker custom diagram import. Adds `"Use as Plotting Template"` directly inside `CutLibrary.kt`, `28` verified symbols (`22` standardized GIA-aligned + `6` colored-stone/original), move/resize/rotate/delete, freehand/line/curve annotations, Undo/Redo, orientation grid, zero-loss `v0.8.2` plot migration, side-by-side saved plot comparison, `v0.9.0`-ready examination metadata, and offline **PNG / SVG / printable PDF export + Android Share** (`FileProvider`, zero network permissions).
- **Verification:** `57` Python + `128` JVM (**185 / 185** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 186,184,803 B`, `Standard = 15,000,745 B`, `Community Beta = 15,000,745 B`), local release package `.local/releases/v0.8.5-build39/`. [v0.8.5 Release notes](docs/RELEASE_0.8.5.md)

## v0.8.4 Jewelry Design, Styles, Settings & Manufacturing Atlas (Closed & Community Beta)

Build 38 (`versionCode = 38`, `versionName = "0.8.4"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/jewelry-design-settings-atlas-v084` (descended from verified v0.8.3 Build 37 `e513231`, completing Part II of the Professional Jewelry Expansion Master Plan while preserving Builds 17–37 untouched; stopped cleanly awaiting owner approval before `v0.9.0`).

- **Jewelry Design, Styles, Settings & Manufacturing Atlas (`JewelryDesignAtlasEngine.kt`, `JewelryDesignAtlasStore.kt`, `JewelryDesignAtlasScreen.kt`, `build_jewelry_design_atlas_dataset.py`):**
  - Built KMP-ready atlas, setting-comparison & reusable `JewelryDescriptionRecord` engine (`v0.9.0` foundation) and 5-tab Compose workspace (**Atlas [208]**, **Compare Settings**, **Interactive Anatomy**, **Vintage Deck [2011]**, **Description Builder**) powered by `assets/knowledge/jewelry_design_atlas.json` (`204,603 B`) + Private `jewelry_design_atlas.sqlite` (`499,712 B`, FTS4): `68` styles, `25` settings, `22` finishes, `18` plating/coatings, `21` chains, `24` clasps/findings, `22` manufacturing/decorative techniques, `8` dedicated enameling profiles, `10` pinch-to-zoom anatomy diagrams (`50` Dictionary-linked hotspots), bilingual EN/FA native conversion of Farshid Roshanravan's 2011 *Periods of Vintage and Estate Jewelry* (`25` slides; unverified third-party media excluded from redistributable editions), and offline Professional Jewelry Description Builder. Universal Tool Finder expanded to **`73`** features.
- **Verification:** `58` Python + `120` JVM (**178 / 178** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 185,938,595 B`, `Standard = 14,754,509 B`, `Community Beta = 14,754,509 B`), local release package `.local/releases/v0.8.4-build38/`, updated local resource archive `.local/scientific-resources/MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip` (`246,732 B`). [v0.8.4 Release notes](docs/RELEASE_0.8.4.md) · [Design Atlas Architecture](docs/JEWELRY_DESIGN_ATLAS_ARCHITECTURE.md)

## v0.8.3 Precious Metals & Professional Jeweler's Laboratory (Closed & Community Beta)

Build 37 (`versionCode = 37`, `versionName = "0.8.3"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/precious-metals-jewelers-lab-v083` (descended from verified v0.8.2 Build 36 `c01cf14`, preserving Builds 17–36 untouched).

- **Precious Metals & Professional Jeweler's Laboratory (`PreciousMetalsEngine.kt`, `PreciousMetalsStore.kt`, `PreciousMetalsLabScreen.kt`, `JewelerFormCalculators.kt`, `build_jewelry_scientific_resources.py`):**
  - Implemented all **60** scientifically validated calculators across 7 categories (`15` Precious Metals & Alloys, `7` Bracelets & Bangles, `8` Necklaces & Chains reusing `PearlEngine`, `5` Earrings with user-tolerance matching, `8` Rings & Settings, `11` Manufacturing & Bench incl. ASTM B258 AWG/SWG, wax-to-metal & markup vs. gross margin, and `6` Plating & Faraday Electrochemistry calculators) with live Compose `Canvas` diagrams, offline calculation history, and `31`-alloy Metallurgy & Compact Purity Stamp Reference (`assets/knowledge/precious_metals_lab.json` `55,329 B` + Private `precious_metals_lab.sqlite` `143,360 B`, FTS4). Staged `.local/scientific-resources/MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip` (`69,337 B`) and expanded Universal Tool Finder to **`64`** features.
- **Verification:** `56` Python + `117` JVM (**173 / 173** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 185,567,430 B`, `Standard = 14,530,133 B`, `Community Beta = 14,530,133 B`), local release package `.local/releases/v0.8.3-build37/`. [v0.8.3 Release notes](docs/RELEASE_0.8.3.md) · [Jeweler's Lab Architecture](docs/JEWELERS_LAB_ARCHITECTURE.md)

## v0.8.2 Colored Gemstone Clarity, Cutting Quality & Clean-Room Inclusion Plotting (Closed & Community Beta)

Build 36 (`versionCode = 36`, `versionName = "0.8.2"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/colored-stone-clarity-plotting-v082` (descended from verified v0.8.1 Build 35 `35cd48f`, completing the authorized `v0.7.6` → `v0.8.2` sequence while preserving Builds 17–35 untouched).

- **Colored Stone Clarity, Cutting Quality & Clean-Room Inclusion Plotter (`ColoredStoneClarityEngine.kt`, `ColoredStoneClarityStore.kt`, `ColoredStoneClarityScreen.kt`, `build_colored_stone_clarity_dataset.py`):**
  - Built KMP-ready clarity/cutting/plotting engine and 3-tab Compose workspace (**Clarity Types**, **Cutting Quality**, **Inclusion Plotter**) powered by `assets/knowledge/colored_stone_clarity_plotting.json` (`8,854 B`) + Private `colored_stone_clarity_plotting.sqlite` (`61,440 B`, FTS4): GIA Type I/II/III clarity across `63` mapped gemstones, interactive face-up optical return simulator (windowing, extinction, pavilion bulge, symmetry, polish), 100% clean-room Crown/Pavilion interactive Canvas inclusion plotter (`8` outlines, `14` red/green standard symbols, offline save/load up to `30` plots, formatted copyable summary — zero GPL-2.0 code derived), and Universal Tool Finder integration (`56` implemented features).
- **Verification:** `54` Python + `113` JVM (**167 / 167** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 185,184,227 B`, `Standard = 14,185,970 B`, `Community Beta = 17,161,474 B`), local release package `.local/releases/v0.8.2-build36/`. [v0.8.2 Release notes](docs/RELEASE_0.8.2.md)

## v0.8.1 Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types & Screening Expansion (Closed & Community Beta)

Build 35 (`versionCode = 35`, `versionName = "0.8.1"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/diamond-grading-screening-v081` (descended from verified v0.8.0 Build 34 `f550f3d`, preserving Builds 17–34 untouched).

- **Diamond Grading & Screening Lab (`DiamondGradingEngine.kt`, `DiamondGradingStore.kt`, `DiamondGradingScreen.kt`, `build_diamond_grading_dataset.py`):**
  - Built KMP-ready trigonometric proportions & Natural/HPHT/CVD screening engine and 3-tab Compose workspace (**D–Z & Clarity**, **Cut & Proportions**, **Types & LGD Screening**) powered by `assets/knowledge/diamond_grading_screening.json` (`18,073 B`) + Private `diamond_grading_screening.sqlite` (`94,208 B`): `23`-grade D–Z scale, `11` clarity grades (`FL–I3`), `5` clarity factors, `14` clarity characteristics, live Compose `Canvas` diamond cross-section (`6` presets incl. Tolkowsky 1919 & historic OEC/OMC), `6` Diamond Types (`IaA–IIb`), `6` screening instrument classes, interactive screening disposition workflow, and Universal Tool Finder integration (`53` features).
- **Verification:** `52` Python + `109` JVM (**161 / 161** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 185,026,274 B`, `Standard = 14,035,432 B`, `Community Beta = 16,868,255 B`), local release package `.local/releases/v0.8.1-build35/`. [v0.8.1 Release notes](docs/RELEASE_0.8.1.md)

## v0.8.0 Absorption Spectrum Atlas, UV Fluorescence Atlas & Interactive Refractometer (Closed & Community Beta)

Build 34 (`versionCode = 34`, `versionName = "0.8.0"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/spectroscopy-uv-refractometer-v080` (descended from verified v0.7.8 Build 33 `9120163`, preserving Builds 17–33 untouched).

- **Spectroscopy, UV & Refractometer Lab (`OpticsLabEngine.kt`, `OpticsLabStore.kt`, `OpticsLabScreen.kt`, `build_optics_lab_dataset.py`):**
  - Built KMP-ready optical physics engine and 3-tab Compose workspace (**Absorption Spectra**, **UV Fluorescence**, **Refractometer**) powered by `assets/knowledge/optics_lab.json` (`48,013 B`) + Private `optics_lab.sqlite` (`139,264 B`): `30` verified `400–700 nm` spectra with Prism vs. Diffraction Canvas spectroscope & wavelength search, `32` LWUV/SWUV & phosphorescence diagnostic profiles, interactive `1.30–1.81` Refractometer eyepiece with polarizer & optic-sign solver + live gemstone matcher, and Universal Tool Finder integration (`50` features).
- **Verification:** `50` Python + `106` JVM (**156 / 156** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,939,915 B`, `Standard = 13,963,351 B`, `Community Beta = 16,724,105 B`), local release package `.local/releases/v0.8.0-build34/`. [v0.8.0 Release notes](docs/RELEASE_0.8.0.md)

## v0.7.8 Gemstone Origins & Optical Phenomena (Closed & Community Beta)

Build 33 (`versionCode = 33`, `versionName = "0.7.8"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/origins-phenomena-v078` (descended from verified v0.7.7 Build 32 `7afe799`, preserving Builds 17–32 untouched).

- **Gemstone Origins & Optical Phenomena (`OriginsPhenomenaEngine.kt`, `OriginsPhenomenaStore.kt`, `OriginsPhenomenaScreen.kt`, `build_origins_phenomena_dataset.py`):**
  - Built KMP-ready origins, provenance & optical phenomena engine and 4-tab Compose workspace (**Gemstone Origins**, **Compare Deposits**, **Optical Phenomena**, **Provenance Audit**) powered by `assets/knowledge/origins_phenomena.json` (`46,193 B`) + Private `origins_phenomena.sqlite` (`155,648 B`): `36` deposits, `4` curated comparison presets, `14` optical phenomena with Compose `Canvas` physics diagrams, `8`-step *Power of Provenance* audit checklist, explicit no-origin-from-color guardrails, and Universal Tool Finder integration (`47` features).
- **Verification:** `48` Python + `103` JVM (**151 / 151** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,799,082 B`, `Standard = 13,854,137 B`, `Community Beta = 13,854,137 B`), local release package `.local/releases/v0.7.8-build33/`. [v0.7.8 Release notes](docs/RELEASE_0.7.8.md)

## v0.7.7 Treatments, Enhancement Codes, Natural, Synthetic & Simulants (Closed & Community Beta)

Build 32 (`versionCode = 32`, `versionName = "0.7.7"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/treatments-synthetics-v077` (descended from verified v0.7.6 Build 31 `555db9f`, preserving Builds 17–31 untouched).

- **Treatments, Enhancement Codes & Separation Assistant (`TreatmentsSyntheticsEngine.kt`, `TreatmentsSyntheticsStore.kt`, `TreatmentsSyntheticsScreen.kt`, `build_treatments_synthetics_dataset.py`):**
  - Built KMP-ready enhancement disclosure & synthetic/simulant separation engine and 4-tab Compose workspace (**Code Decoder**, **Emerald Fillers**, **Separation ID**, **Synthetics & Simulants**) powered by `assets/knowledge/treatments_synthetics.json` (`35,114 B`) + Private `treatments_synthetics.sqlite` (`147,456 B`): `18` AGTA/CIBJO/LMHC codes, `6` Emerald clarity-filler triage profiles (*Emerald Fillers Dealer Guide 2025*), `14` synthetic/simulant diagnostic profiles, `24` clues, zero invented percentages, mandatory advanced-lab referral flags, and Universal Tool Finder integration (`45` features).
- **Verification:** `46` Python + `101` JVM (**147 / 147** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,678,887 B`, `Standard = 13,771,676 B`, `Community Beta = 16,374,200 B`), local release package `.local/releases/v0.7.7-build32/`. [v0.7.7 Release notes](docs/RELEASE_0.7.7.md)

## v0.7.6 Comprehensive Gemstone Encyclopedia & Comparison (Closed & Community Beta)

Build 31 (`versionCode = 31`, `versionName = "0.7.6"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/gemstone-encyclopedia-v076` (descended from verified v0.7.5 Build 30 `85f99b6`, preserving Builds 17–30 untouched).

- **Comprehensive Gemstone Encyclopedia & Comparison (`GemstoneEncyclopediaEngine.kt`, `GemstoneEncyclopediaStore.kt`, `GemstoneEncyclopediaScreen.kt`, `build_gemstone_encyclopedia_dataset.py`):**
  - Built KMP-ready pure Kotlin encyclopedia & separation-analysis engine and 3-tab Compose workspace (**Encyclopedia**, **Compare (up to 4)**, **Care & Durability**) powered by redistribution-cleared `assets/knowledge/gemstone_encyclopedia.json` (`208,966 B`) + Private `gemstone_encyclopedia.sqlite` (`413,696 B`, FTS4): `91` verified gemstone species, varieties & diagnostic benchmarks, RI/SG/DR/color/durability filtering, owner Ruby/Sapphire/Emerald field evaluation checklists, automated 4-stone separation analysis (`7` curated look-alike presets), Bench & Retail Care Advisor, and full Universal Tool Finder integration (`43` registered features).
- **Verification:** `44` Python + `98` JVM (**142 / 142** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,567,408 B`, `Standard = 13,693,911 B`, `Community Beta = 16,229,840 B`), local release package `.local/releases/v0.7.6-build31/`. [v0.7.6 Release notes](docs/RELEASE_0.7.6.md)

## v0.7.5 Gemstone Trade Color Terminology Atlas (Closed & Community Beta)

Build 30 (`versionCode = 30`, `versionName = "0.7.5"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/trade-color-terms-v075` (descended from verified v0.7.4 Build 29 `1c48f9c`, preserving Builds 17–29 untouched).

- **Gemstone Trade Color Terminology Atlas (`TradeColorEngine.kt`, `TradeColorStore.kt`, `TradeColorScreen.kt`, `build_trade_color_dataset.py`):**
  - Built KMP-ready pure Kotlin engine and 3-tab Compose workspace (**Trade Terms**, **Lab Criteria**, **Ethics & Rules**) powered by redistribution-cleared `assets/knowledge/trade_color_terms.json` (`32,451 B`) + Private `trade_color_terms.sqlite` (`94,208 B`): `16` documented trade color terms across all 8 required dimensions, `5`-institution laboratory criteria matrix (SSEF/Gübelin, GIA, GRS, AGL, LMHC/CIBJO), strict zero-RGB & zero-origin-from-color guardrails, and direct integration with Universal Tool Finder (`"Pigeon blood"`), ColorLab, Fancy Diamond Lab, Pearl Lab, Knowledge Maps & Dictionary.
- **Verification:** `42` Python + `94` JVM (**136 / 136** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,287,229 B`, `Standard = 13,524,262 B`, `Community Beta = 13,524,262 B`), local release package `.local/releases/v0.7.5-build30/`. [v0.7.5 Release notes](docs/RELEASE_0.7.5.md)

## v0.7.4 Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer (Closed & Community Beta)

Build 29 (`versionCode = 29`, `versionName = "0.7.4"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/period-id-and-maps-v074` (descended from verified v0.7.3 Build 28 `11b1e5f`, preserving Builds 17–28 untouched).

- **Jewelry Period Identification Assistant (`JewelryPeriodIdEngine.kt`, `JewelryPeriodIdScreen.kt`):**
  - Component-level historical examination (`Overall`, `Mounting`, `Stones & Cuts`, `Clasps & Findings`, `Repairs/Alterations`) with transparent Supporting, Conflicting/Anachronism, Missing Evidence, Overlaps, Revival & Composite Assembly explanations (**zero invented probability percentages**).
- **Interactive Knowledge Map Explorer (`KnowledgeMapEngine.kt`, `KnowledgeMapStore.kt`, `KnowledgeMapScreen.kt`, `build_knowledge_maps_dataset.py`):**
  - Converts all **12** original Mermaid mind maps & timelines (`748` hierarchical nodes, `61` canonical MineralAtlas links) authored by Farshid Roshanravan into `assets/knowledge/knowledge_maps.json` (`274,143 B`) + Private `knowledge_maps.sqlite` (`237,568 B`), rendered with dual zoomable/pannable **Visual Graph** and collapsible **Tree & Outline** modes, offline bookmarks, and live Universal Tool Finder node search.
- **Verification:** `42` Python + `93` JVM (**135 / 135** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 184,187,930 B`, `Standard = 13,447,289 B`, `Community Beta = 13,447,289 B`), local release package `.local/releases/v0.7.4-build29/`. [v0.7.4 Release notes](docs/RELEASE_0.7.4.md)

## v0.7.3 Jewelry History Atlas & Historical Diamond Cut Evolution (Closed & Community Beta)

Build 28 (`versionCode = 28`, `versionName = "0.7.3"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/jewelry-history-v073` (descended from verified v0.7.2 Build 27 `31d7540`, preserving Builds 17–27 untouched).

- **Jewelry History Atlas & Historical Diamond Cut Evolution (`JewelryHistoryEngine.kt`, `JewelryHistoryStore.kt`, `JewelryHistoryScreen.kt`, `build_jewelry_history_dataset.py`):**
  - Built KMP-ready pure Kotlin history engine and 4-tab Compose workspace (**Timeline**, **Browse & Filter**, **Compare**, **Cuts & Houses**) powered by redistribution-cleared `assets/knowledge/jewelry_history.json` (`114,360 B`) + Private `jewelry_history.sqlite` (`274,432 B`): `42` periods (`31` Western eras/movements/revivals + `11` parallel global traditions), Mourning & Sentimental track, `10`-stage Historical Diamond Cut Evolution linked to `CutLibrary`, and `14` Important Jewelry Houses.
  - Integrated into **Discover**, **Gemology**, **Tools**, and **Universal Tool Finder** (`"Jewelry from the 1920s"` → `Art Deco`) while preserving all 5 bottom navigation tabs; updated Telegram docs/UI for the owner's single community Releases topic manual-upload workflow.
- **Verification:** `42` Python + `91` JVM (**133 / 133** passed), `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), `0` network permissions, `0` EPS, strict asset isolation (`Private = 183,988,897 B`, `Standard = 13,308,891 B`, `Community Beta = 13,308,891 B`), local release package `.local/releases/v0.7.3-build28/`. [v0.7.3 Release notes](docs/RELEASE_0.7.3.md)

## v0.7.2 Universal Tool Finder, Laboratory Integration & Community Beta Infrastructure (Closed & Community Beta)

Build 27 (`versionCode = 27`, `versionName = "0.7.2"`, status: **Closed & Community Beta**) is delivered on stacked branch `ag/universal-finder-v072` (descended from preserved v0.7.1 Build 26 checkpoint `ce48aa2` on `ag/pearl-lab-v071`, leaving Builds 17–26 APKs and Draft PRs #21–#25 untouched).

- **Universal Tool Finder & Centralized Feature Registry (`UniversalSearchEngine.kt`, `UniversalSearchStore.kt`, `UniversalSearchScreen.kt`):**
  - Built KMP-ready pure Kotlin `FeatureRegistry` (`34` implemented tools, labs, laboratory subtools, identification modes, references, publications & Beta Feedback — strictly gating unimplemented/edition-restricted tools) and offline intent/synonym/abbreviation/Damerau-Levenshtein typo-tolerant `UniversalSearchEngine`.
  - Replaced ad-hoc `FoundationSearch` with one unified `UniversalSearchScreen` accessible consistently across **Discover**, **Gemology**, and **Tools** (5 bottom navigation tabs preserved), featuring Recent Searches (clearable), Frequently Used Tools, Pinned Tools, Quick Intent Suggestions, 7 Category Filters, Result-Type Badges, direct subtool deep-linking (`FancyDiamondLab`, `PearlLab`, `Calibrated`, `WeightEstimator`, `Identify`, `CutLibrary`), and Related Tools chips.
- **Laboratory Integration, Beta Testing UI & Telegram Community Beta Infrastructure (`BetaFeedbackScreen.kt`, `tools/release/`):**
  - Added offline **Beta Testing & Feedback** interface distinguishing Technical Bug (`[BUG]`), Scientific Inaccuracy (`[SCIENCE]`), Usability Issue (`[UX]`), and Feature Suggestion (`[FEATURE]`) with edition notices, copy/email (`roshanravan@gmail.com`), and optional external Telegram channel link (zero `INTERNET` permission).
  - Added `BuildConfig.EDITION_CHANNEL` with hard Gradle guard blocking private assets in Community Beta Edition, plus `tools/release/prepare_release_package.py`, `telegram_publish.py` (env-var credentials only, dry-run default, hard private-asset blocker), `docs/TELEGRAM_BETA_DISTRIBUTION.md`, and `docs/BETA_FEEDBACK_TRIAGE.md`.
- **Concurrent Preparatory Expansion Databases (`tools/science/build_expansion_databases.py`, staged locally in `.local/expansion-staging-v073/`):**
  - Built and integrity-verified `knowledge_maps.sqlite` (`12` owner Mermaid maps/timelines, `748` nodes, `61` canonical links), `jewelry_history.sqlite` (`39` Western & global periods/traditions, `107` traits, `8` houses), and `trade_color_terms.sqlite` (`13` documented trade color terms across all 8 dimensions) ready for `v0.7.3`–`v0.7.5` without bloating Build 27 APKs.
- **Verification:** **42** Python tests (`39` `tools/science` + `3` `tools/release`), **89** Android JVM tests (`UniversalSearchEngineTest` + updated `CreatorPortfolioTest` = **131 / 131** passed), Android `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), zero network permissions, zero-EPS (`0` leaks), strict asset isolation across all 3 Build 27 APKs (`Private = 183,785,466 B`, `Standard = 13,165,708 B` byte-identical to `app-debug.apk`, `Community Beta = 13,165,708 B` redistribution-cleared), audited local release package `.local/releases/v0.7.2-build27/`, and safe Telegram dry-run passed. Local Windows WHPX remains blocked (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI. [v0.7.2 Release notes](docs/RELEASE_0.7.2.md) · [Telegram Beta Distribution](docs/TELEGRAM_BETA_DISTRIBUTION.md) · [Beta Feedback Triage](docs/BETA_FEEDBACK_TRIAGE.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.7.1 Pearl Laboratory (Closed Beta)

Build 26 (`versionCode = 26`, `versionName = "0.7.1"`, status: **Closed Beta**) is the acceptance candidate on stacked branch `ag/pearl-lab-v071` (descended from preserved v0.7.0 Build 25 checkpoint `8596693` on `ag/fancy-diamond-lab-v070`, leaving Builds 17–25 APKs and Draft PRs #21–#24 untouched).

- **Pearl Laboratory (`PearlEngine.kt`, `PearlStore.kt`, `PearlLabScreen.kt`, `build_laboratories_db.py`):**
  - Built KMP-ready pure Kotlin domain engine (`PearlEngine.kt`, zero Android imports) decoupled from the Android SQLite/SharedPreferences adapter (`PearlStore.kt`) and interactive 5-tab Compose workspace (**Examine & Build**, **Color & Shapes**, **Weight & Strand**, **Compare**, **Encyclopedia & ID**) integrated into **Gemology**, **Tools**, Pinned Tools, **Gem & Mineral Dictionary**, and global **Atlas Search**.
  - Implemented **Pearl Examination & Seven Value Factors** (Individual/Pair/Parcel/Strand, `"Unknown"`/`"Not examined"`/`"Not applicable"`, Classic 2011 + GIA Summer 2025 5-Tier Nacre scales preserved side by side, Inventory/Examination/Appraisal Description Builder never auto-claiming unverified Natural/Untreated status, offline Save/Edit/Copy/Delete), **Pearl Color Laboratory** (19-hue GIA pearl wheel + 3 Neutrals + 3 Near-Neutrals + layered Bodycolor/Overtone/Orient illustrative orb), **Pearl Shapes & Measurements** (7 GIA shapes + 6 modifiers/forms + Canvas diagrams), **Pearl Weight Estimator** (shape-specific geometry, adjustable SG presets, `g`/`ct`/`grains`/`momme`/`kan`, forward & reverse, individual & parcel, Estimated vs. Measured distinction), **Professional Strand Calculator** (uniform & graduated, 3 solve modes, knots, clasp, multi-strand 1–5, metric/imperial, graphical Canvas preview), **Side-by-Side Comparison** (all 7 Value Factors independently — zero composite numeric quality score), and **Pearl Encyclopedia & Identification** (`15` mollusk species, X-radiography, micro-CT, SSEF phase-contrast/darkfield imaging, treatments/imitations, CIBJO 2020/2021 Special Care `(SC)` disclosure, Dictionary-linked terminology, research charts).
  - Enriched `pearls.sqlite` (schema v3, `294,912` bytes: `7` sources, `25` pearl hues, `34` value factors, `15` mollusk species, `13` pearl shapes, `9` overtones, `9` treatment/X-ray records, `8` strand/mass standards, `14` terminology entries, `2` studies / `10` series, `127` FTS4 references) packaged alongside `diamonds.sqlite` (`331,776` bytes) exclusively inside Private Build 26 (`assets/laboratories/`); Standard Build 26 uses clean public cores with zero private extracts.
- **Verification:** **37** Python tests (`tools/science`), **85** Android JVM tests (`PearlEngineTest` `5 / 5` + all existing suites = **122 / 122** passed), Android `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), zero network permissions, zero-EPS (`0` leaks), and strict asset isolation (`0` private assets in Standard Build 26 [`13,018,252` bytes] and byte-identical `app-debug.apk`; `7,873` in Private Build 26 [`183,638,006` bytes] with `diamonds.sqlite = 331,776 B`, `pearls.sqlite = 294,912 B`, `science.sqlite = 13,664,256 B`) passed. Local Windows emulator launch remains blocked by host WHPX `E_ACCESSDENIED` (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI, and physical-device acceptance of Builds 25 & 26 remains open. [v0.7.1 Release notes](docs/RELEASE_0.7.1.md) · [Laboratories Architecture](docs/LABORATORIES_ARCHITECTURE.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.7.0 Fancy Color Diamond Laboratory (Closed Beta)

Build 25 (`versionCode = 25`, `versionName = "0.7.0"`, status: **Closed Beta**) is the acceptance candidate on stacked branch `ag/fancy-diamond-lab-v070` (descended from preserved v0.6.1 Build 24 checkpoint `f901ba4` on `ag/calibrated-reference-v061`, leaving Builds 17–24 APKs and Draft PRs #21–#23 untouched).

- **Fancy Color Diamond Laboratory (`FancyDiamondEngine.kt`, `FancyDiamondStore.kt`, `FancyDiamondLabScreen.kt`, `build_laboratories_db.py`):**
  - Built KMP-ready pure Kotlin domain engine (`FancyDiamondEngine.kt`, zero Android imports) decoupled from the Android SQLite/SharedPreferences adapter (`FancyDiamondStore.kt`) and interactive 4-tab Compose workspace (**Hue & Builder**, **Compare**, **Science & Types**, **Studies & Icons**) integrated into **Gemology**, **Tools**, Pinned Tools, **Diamond Shapes & Cuts**, and global **Atlas Search**.
  - Implemented interactive 27-hue GIA clockwise color wheel + 5 special non-hue categories (`Pink`, `Brown`, `Gray`, `White`, `Black`), hue-specific applicable GIA Fancy-grade rules (`Red/White/Black` Fancy-only, `Yellow/Brown` above D–Z starting at `Fancy Light`, `Blue/Pink/Green/etc.` all 9 grades), low-saturation consolidation guidance, GIA Description Builder (with `"Unknown / Not examined"`, mounted range toggle, and offline saved notebook), strictly separated GIA vs. Gemewizard Shorthand Interpreter (`slpP`, `stpR`, `GY/YG`), interactive Side-by-Side Color Comparison with 5 published presets, **13** causes of color, **6** diamond types (`IaA–IIb`), **7** origin/treatment screening references (educational only — zero automated RGB grading or origin inference), **10** commercial/historical terminology guides (`Argyle C1–C7`, `Canary`, `Cape`, `Chameleon`, etc.), interactive published G&G research statistics (**Blue 1998 `n=462`**, **Pink 2002 `n=1,490` / `972`**, **Yellow 2005 `n=24,668` / `17,152` / `10,399`**, **Chameleon 2005 `n=39`**), and **18** notable historic colored diamond profiles with favorites and compare/cut cross-links.
  - Enriched `diamonds.sqlite` (`331,776` bytes, `12` sources including 2009–2025 *Gems & Gemology* monographs, `6` verified GIA studies / `74` series rows, `22` notable colored diamonds including Winston Red 2025 & Gaillou 2010 Wittelsbach-Graff, `112` FTS4 references) packaged exclusively inside Private Scientific Edition (`assets/laboratories/diamonds.sqlite`); Standard Edition cleanly uses the independently authored public core with zero private extracts.
- **Permanent Scientific Resource Library Index (`tools/science/index_scientific_library.py`, `test_scientific_library_index.py`, [SCIENTIFIC_RESOURCE_INDEX.md](docs/SCIENTIFIC_RESOURCE_INDEX.md)):**
  - Established reusable, read-only SQLite library index at `.local/scientific-resources/scientific_library_index.sqlite` across `D:\BACKUP\E-Books\GIA` & `D:\BACKUP\E-Books\Gemology` (`32,307` files / `57.20 GB`, `29,704` canonical unique files, `2,603` exact SHA-256 duplicates, `24` multi-label scientific categories, FTS4 search, persistent checkpoints, `0` errors) shared by Codex and Antigravity.
- **Concurrent Pearl Laboratory Database Preparation (`v0.7.1`):**
  - Extracted *GIA Pearls* (2011), *GIA Pearl Grading Manual* (2000), *CIBJO Pearl Blue Book* (2020), *CIBJO Classification Guide* (2021), *GIA 7 Pearl Value Factors* (2021), **GIA Summer 2025 5-Tier Nacre Update** (preserved alongside 2011 classic terms), and *SSEF Krzemnicki et al.* (2017) Phase-Contrast/Darkfield X-ray imaging into verified `pearls.sqlite` (`208,896` bytes, `96` FTS4 refs) staged locally at `.local/laboratories-staging-v01/built/pearls.sqlite` ready for `v0.7.1`. See [LABORATORIES_ARCHITECTURE.md](docs/LABORATORIES_ARCHITECTURE.md).
- **Confirmed Contact Email, Roadmap & Preservation:**
  - Enabled owner-confirmed contact email `roshanravan@gmail.com` (`ProjectContactConfig.confirmedEmail`) while preserving the legacy About Hub and Branded Startup splash unchanged.
  - Revised [ROADMAP.md](ROADMAP.md) and [GEMOLOGY_ROADMAP.md](docs/GEMOLOGY_ROADMAP.md) for `v0.7.0–0.7.2` while preserving all previously approved deferred commitments (`v0.7.3–v1.0.0`).
- **Verification:** **37** Python tests (`test_scientific_library_index.py` + `test_laboratories_db.py` + existing suites), **80** Android JVM tests (`FancyDiamondEngineTest` + updated `CreatorPortfolioTest`, **117 / 117** passed), Android `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), zero network permissions, zero-EPS (`0` leaks), and strict asset isolation (`0` private assets in Standard Build 25 [`12,756,108` bytes] and byte-identical `app-debug.apk`; `7,872` in Private Build 25 [`183,306,147` bytes] with `diamonds.sqlite = 331,776 B`, `pearls.sqlite = False`) passed. Local Windows emulator launch remains blocked by host WHPX `E_ACCESSDENIED` (`hr=80070005`); cloud KVM emulator verification passed via GitHub Actions `dictionary-search` CI, and physical-device acceptance remains open. [v0.7.0 Release notes](docs/RELEASE_0.7.0.md) · [Scientific Resource Index](docs/SCIENTIFIC_RESOURCE_INDEX.md) · [Laboratories Architecture](docs/LABORATORIES_ARCHITECTURE.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.6.1 Professional Calibrated Gemstone Reference & Interface Refinement (Closed Beta)

Build 24 (`versionCode = 24`, `versionName = "0.6.1"`, status: **Closed Beta**) is the final acceptance candidate on stacked branch `ag/calibrated-reference-v061` (based on verified v0.6.0 Build 21 commit `89ca3d5` on `ag/professional-core-v060`, preserving Builds 17–23 APKs untouched).

- **Redesigned Calibrated Size & Weight (`CalibratedCatalog.kt`, `CalibratedSizeScreen.kt`, `build_calibrated_catalog.py`):**
  - Expanded into a 3-mode professional reference (**Common Sizes**, **Published Tables**, **Compare Gems**) backed by an independently compiled factual catalog (`app/src/main/assets/calibrated/calibrated_catalog.json`: **38** gemstones across **23** species, **10** outline shapes, **18** cutting styles, **4** strictly separated cutting types [`Faceted`, `Cabochon`, `Double cabochon`, `Rose cut`], **133** unique commercial sizes, **1,301** gemstone-specific records, **638** commercial weight records [`767` observations], **87** flagged conflicts preserved without silent averaging, **1,059** calculated estimate configurations via shared `WeightEstimator.kt`, **1,301** documented tolerance records, plus **553** historical Anna M. Miller 1988 appraisal rows preserved in Private Scientific Edition).
  - Supports browsing without typing, natural-language queries (`sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`), custom matching tolerances, direct transfers into **Weight Estimator**, **Reverse Weight**, **Melee & Parcel** (including matched-pair & parcel-weight-to-count estimation), and **Compare Gems** (Published Commercial vs. Scientific Calculated). See [CALIBRATED_GEMSTONE_RESEARCH.md](docs/CALIBRATED_GEMSTONE_RESEARCH.md).
- **Diamond Artwork Preservation, Composite EPS Removal & Verified Historical Classifications (`build_cut_artwork.py`, `CutLibrary.kt`):**
  - Excluded **only** the four composite EPS reference sheets (*Plate I*, *Plate II*, *Technical Chart 1*, *Technical Chart 2*) while preserving `100%` of all **2,297** individual WMF drawings (`2,301 − 4 = 2,297`, `100%` vector, `810` verified table-% entries, preserved original `asset_<sha256>` IDs and facet geometry).
  - Restored **Old Mine Cut** (`9` verified drawings in `Old Cuts/Mine/`) and **19** additional verified historical cutting styles (**164** drawings in **Antique & Historic**; Point Cut transparently reported absent from individual WMF archive without fabrication), separated verified `cuttingStyle` (`1,414`) from `shared_geometry` (`25`) and `unresolved` catalog items (`858`), corrected style-specific variation counts vs. explicit outline-family links (`Explore related round cuts (585)`), added **5** browsing categories (**All Cuts**, **Common Cuts** [`27`], **Antique & Historic** [`164`], **Specialty Cuts** [`754`], **Favorites**), unrestricted global search across all `2,297` drawings, and non-conflating historical aliases (`OMC`, `OEC`, `Transitional`, `Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, etc.). See [CUT_GRAPHICS_MANIFEST.md](docs/CUT_GRAPHICS_MANIFEST.md).
- **Global Unobtrusive Contextual Provenance (`SourceAttribution.kt`):**
  - Replaced all visible `"Source: <title>"` / `"Sources (N)"` lines and `"Sources & References"` sections globally with a small unobtrusive contextual `ⓘ` info icon opening a compact offline **Reference Information** dialog preserving all 12 internal provenance fields while retaining **Scientific Acknowledgments** and **Licenses & Copyright** in **About MineralAtlas**.
- **Identification Interface Refinement (`IdentifyMode.kt`, `IdentificationScreen.kt`, `AboutHubScreens.kt`):**
  - Removed the `Catalog coverage` expandable section across all three Identification modes (**Quick**, **Gemology**, **Mineralogy**) and relocated offline dataset coverage summaries to **About MineralAtlas → Scientific Database Information** (`15` About Hub sections).
  - Reorganized **Gemology** mode into the 7-section visual-first examination sequence (**1. Visual observations** [expanded by default for new users], **2. Optical properties**, **3. Physical properties**, **4. Spectroscopic properties**, **5. Fluorescence**, **6. Microscopic observations**, **7. Crystallographic properties**) preserving all `21` diagnostic properties without duplication while keeping **Quick** and **Mineralogy** distinct and mode-specific.
- **Interface Refinements & Verification:** Shortened top-bar titles (`Calibrated Size & Weight`, `Ring Size Converter`, `Diamond Shapes & Cuts`), fixed singular/plural result counts, hid unnecessary `Previous`/`Next` pagination. **31** Python tests, **75** Android JVM tests (**106 / 106** passed, including live validation of the 2,297-entry cut manifest and Gemology 7-section order), Android `lintDebug` (`0` errors), signing continuity (`2e2dc04c...2a5ed0c`), zero-EPS (`0` leaks), and strict asset isolation (`0` private assets in Standard Build 24 [`12,543,116` bytes] and `app-debug.apk`; `7,867` in Private Build 24 [`183,007,126` bytes]) passed. Local Windows emulator launch remains blocked by host WHPX `E_ACCESSDENIED` (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI, and physical-device acceptance remains open. [v0.6.1 Release notes](docs/RELEASE_0.6.1.md) · [Calibrated research audit](docs/CALIBRATED_GEMSTONE_RESEARCH.md) · [Cut manifest audit](docs/CUT_GRAPHICS_MANIFEST.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.6.0 Professional Gemology Core (Closed Beta)

Build 21 (`versionCode = 21`, `versionName = "0.6.0"`, status: **Closed Beta**) is the final comprehensive v0.6.0 acceptance candidate incorporating all original requirements, supplementary owner requirements, compact source-attribution clarification, official creator identity & branding, verified public research portfolio, long-term cross-platform strategy, and Closed Beta testing readiness on stacked branch `ag/professional-core-v060` (based on Build 16 commit `2ad117b`, preserving Builds 17–20 APKs untouched).

- **Official Creator Identity, Branded Startup, First-Launch Welcome & 14-Section About Hub (`CreatorPortfolio.kt`, `AboutHubScreens.kt`):**
  - Established official identity (`MineralAtlas`, `Mineralogy · Gemology · Science`, Founder & Creator `Farshid Roshanravan`, `Owner of Rayan Gems Inc.`, `New York, USA`, `Originally Pocket Minerals — Established 2009 · Reimagined 2026`, tagline `Bridging gemological science, professional experience and technological innovation.`, `Independent Scientific Software`) while preserving `com.roshanravan.mineralatlas` and the approved crystal-cluster logo.
  - Added non-blocking theme-aware **Branded Startup** screen (deep navy Dark / true black AMOLED / crisp Light, auto-fades cleanly in `1.35s`, tap to skip, zero creator photo on regular launches) and one-time skippable **First-Launch Welcome** screen shown ONLY on fresh installs (upgrading users from Builds 1–20 automatically skip forced onboarding via preference + install-timestamp detection).
  - Replaced the flat About screen with a structured **About Hub** and 14 dedicated sub-screens (`About MineralAtlas`, `About the Creator` with EXIF-stripped waist-up portrait + tappable pinch-to-zoom full showroom photo + approved biography/expertise/DDC+WFDB personal memberships without unverified credentials or institutional endorsement, `Research & Publications` [`15` strictly public GitHub publications with offline search/category filters], `Educational Mind Maps` [`11` verified interactive Mermaid maps/timelines on GitHub], `Software & Technology Projects` [`4` projects], `Project History` [2009 / 2026 / Future Planned], `Mission & Philosophy`, `Contact & Support` + `Scientific Corrections & Contributions` with centralized `ProjectContactConfig.confirmedEmail = null` hiding unconfirmed email, `Open-Source Project`, `Scientific Acknowledgments`, `Licenses & Copyright`, `Privacy & Offline Architecture`, and `Version History`).
- **Closed Beta Testing & Governance Readiness:**
  - Dynamic version/build (`0.6.0`, Build `21`), `Closed Beta` status, edition label (`Private Scientific Edition` vs `Standard Edition`), and voluntary non-sensitive `"Copy version & device info"` + `"Copy bug report template"` actions inside About (zero analytics, telemetry, or `INTERNET` permission).
  - Added [docs/CLOSED_BETA_TESTING_GUIDE.md](docs/CLOSED_BETA_TESTING_GUIDE.md) (17-area testing checklist, strict Private vs Standard redistribution rules, install/upgrade guide, bug template) and documented long-term KMP/CMP cross-platform roadmap (post-`v1.0.0`, Android-first, not currently available) in [AGENTS.md](AGENTS.md) and [ROADMAP.md](ROADMAP.md).
- **Compact Application-Wide Source Attribution (`SourceAttribution.kt`):** Single unobtrusive attribution line (`Source: <Clean Title> ⓘ` / `Sources (N) ⓘ`) opening a compact offline **Source Information** dialog globally across MineralAtlas; zero expandable `"Sources & References"` sections or raw archive filenames in normal UI.
- **Diamond Shapes & Cutting Styles + Consolidated Core Gemology (Builds 17–20, Re-Verified in Build 21):**
  - Two-tier browsing (**Common Shapes** `20` primary / `50` classic EPS cells + **Advanced Archive** `2,301` drawings across `26` groups), lossless native Compose `Canvas` vector rendering (`vectors.bin`, `2,297` WMF drawings, 3 styles, 3 line presets, theme defaults, Original toggle, persisted `cut_artwork_prefs`), conservatively verified `810` table-% drawings across 12 series with side-by-side comparison, Atlas SG enrichment (`117 / 138`), Reverse Weight locks + 4 comparisons, `243` clean ColorLab contexts (`31` common gemstones), and `100.0%` verified dictionary coverage.
- **Verification:** **27** Python tests, **68** Android JVM tests (**95 / 95** passed), and Android `lintDebug` (0 errors) passed. Both Build 21 APKs match Builds 1–20's debug signing certificate (`2e2dc04c...2a5ed0c`), carry zero `INTERNET` / `ACCESS_NETWORK_STATE` permissions, and pass strict asset isolation (`0` private assets in Standard Build 21 [`12,267,261` bytes] and `app-debug.apk`; `7,975` private assets in Private Build 21 [`185,407,279` bytes]; `3` public creator assets in both). Offline API 36 emulator checks verified fresh-install Branded Startup + one-time Welcome, Build 20 → Build 21 in-place upgrade skipping forced onboarding while preserving all preferences, `IdentificationVerification` (`15` publications, `11` mind maps, `4` software projects, decoded creator photos, `versionCode = 21`, `2,351` cuts, `810` table-%, `2,297` vectors, `117` SGs, `243` color contexts), 15 visually inspected Light/Dark/AMOLED screenshots, private dictionary coverage (**100.0%**, `5,445/5,445`, `0` incomplete, `47/47` mandatory), and standard dictionary coverage + fresh-install UI smoke (**100.0%**, `487/487` valid / `318/318` entries, `47/47` mandatory, `6/6` smoke, `0` baseline losses). Physical-device acceptance is open. [Release notes and physical-device checklist](docs/RELEASE_0.6.0.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.5.4 Professional Gemology Laboratory

The creator verified the Build 15 Corundum replay and authorized the combined Build 16 candidate. The approved laboratory modules share the existing offline engine, estimator and navigation. The offline replay ranked Corundum first, Ruby second with its species link, and Quartz third in the focused gemstone scope after same-name reconciliation. Pin migration and an emulator process restart preserved the ordered layouts. Fifty JVM tests, 20 Python tests and Android lint passed. The scientific audit retains unresolved GIA and dictionary candidates, and the cut artwork manifest is ready for a validated graphics package. [Release notes and physical-device checklist](docs/RELEASE_0.5.4.md)

## v0.5.1 Advanced Gemstone Identification

The creator reported 28 passing, zero failed and five untested Build 14 checks and authorized advanced identification. Build 15 uses 436 GIA manual profiles, 473 Gemmo.eu rows and all 127 private chart records as scoped evidence without replacing the existing mineral catalog. Offline candidate replays covered Diamond, Corundum, Quartz, inconsistent measurements and incomplete evidence. The emulator verified the Atlas, Identify and SG calculator handoffs. Private data and the unresolved source audit remain local. Physical-device acceptance is open. [Release notes and physical-device checklist](docs/RELEASE_0.5.1.md)

## Dictionary keyword verification

Build 14 ran 56,251 distinct private searches against the actual offline Android dictionary. All 5,445 accepted keywords were searchable and 5,444 had local attribution. All 47 mandatory search probes, 33 Android UI probes and 473 protected baseline pairs passed. All 4,401 previous dictionary IDs and three populated preference stores survived the upgrade. The audit still lists 73,391 unresolved source rows for scientific and redistribution review. Physical-device acceptance remains open. [Verification procedure and limits](docs/DICTIONARY_KEYWORD_VERIFICATION.md)

## Supplemental dictionary acceptance

Build 13 adds offline references, structured scientific properties and explicit search match labels. The signed private emulator upgrade preserved populated preferences and all 4,397 existing dictionary IDs. Offline checks passed for Diamond properties and citations, Bort and Carbonado, mineral profile navigation and standard-build asset isolation. The offline Android definition suite passed all 49 probes. Both variants built, 44 JVM tests and 15 Python tests passed, and lint reported no issues. Physical-device acceptance remains open. [Scientific presentation and acceptance checklist](docs/DICTIONARY_SCIENTIFIC_PRESENTATION.md)

## Authorized local mineral dictionary

Build 12 indexes all local private mineral profiles and legacy names. The new research checkpoint separates scientific eligibility from source expression. [Integration and scope](docs/DICTIONARY_LOCAL_FACTS.md)


## Dictionary acceptance correction

The creator rejected build 10 after Diamond returned zero entries. The term was missing from the shipped dictionary. Build 11 adds the fundamentals batch, replaces the old reference index and adds the real-world Android acceptance suite. Physical-device acceptance remains open. [Acceptance correction](docs/DICTIONARY_ACCEPTANCE_BUILD11.md)


## Dictionary SQLite and recovery

The application uses disk-backed SQLite FTS and bounded pages. The catalog now contains 210 distributable terms. The three-source extraction and research decisions remain separate. [Pipeline and verification](docs/DICTIONARY_PIPELINE.md)


## Dictionary v0.3

The three-source staging inventory was structurally checked. The shared production dictionary now has 92 primary terms and 94 meanings. Local validation passed 44 JVM tests, 11 Python tests, Android lint and both internal builds. Comprehensive editorial validation remains open. [Audit and acceptance](docs/DICTIONARY_V03.md)


## Dictionary integration in progress

The existing glossary route now uses the shared dictionary catalog. The local staging audit covers all 3,982 candidates. The current implementation ships 80 reviewed entries across existing content and new authoring. The remaining 3,950 staging candidates await editorial review. [Integration and acceptance report](docs/DICTIONARY_INTEGRATION.md)


Internal checks passed 41 JVM tests, 11 Python tests and Android lint. Both signed debug variants passed asset isolation. The offline emulator verified the install over the prior candidate, the Aquamarine citation and profile round trip, the misnomer from global search and RI abbreviation lookup in the standard build.

## v0.5.0 Gemology Foundation

The creator rejected the previous v0.5.0 implementation on physical-device review. The corrected candidate is version code 10 and implements the approved scope revision. The next milestone awaits creator acceptance.

- Gemology opens the offline private Gem Property Atlas. All 127 GIA chart material rows are represented and 84 resolve to unique existing profiles.
- The five primary navigation destinations and the Discover Collection shortcut are preserved. Experimental laboratory routes are removed from production navigation.
- The Atlas uses a separate source-scoped projection. Mineral identities, legacy assets, and personal data stay in their existing stores.
- [Active roadmap](ROADMAP.md) · [Release notes](docs/RELEASE_0.5.0.md) · [Integration report](docs/GEM_PROPERTY_ATLAS.md)

## Gemology Foundation preview

- Baseline is [PR #9](https://github.com/roshanravan/MineralAtlas/pull/9) at commit `2cff43b`. The creator authorized completion of the milestone without a separate preview acceptance gate.

- Adds interactive educational lab tools and a workspace linking existing scientific tools. Adds four exact mass units to the existing converter.
- Local preview verification passed 32 Android JVM tests, four Python migration tests and Android lint. Both signed APKs passed asset checks.
- The supplied research archive remains local. No private staging data or database migration is included. [Integration audit and roadmap](docs/GEMOLOGY_INTEGRATION.md)

## v0.4.1 gemstone weight estimation

- Adds a searchable registry of 138 gemstone and material entries, including 43 sourced SG entries. Provides 17 calculable options across published empirical, spherical and ellipsoidal methods.
- Adds original top and side schematics, editable calculation history and source-aware copying and sharing.
- The local build passed 29 Android JVM tests, four migration tests and Android lint. Both APKs assembled and the private APK installed over v0.4.0 on an offline API 36 emulator with populated preference and identification-history files preserved.
- The unchanged private-catalog replay returned 36 Ruby Strict candidates, including two supported and 34 low-evidence candidates. Corundum placed first with Strong agreement. Beryl placed first in Emerald Strict. Physical-device acceptance is pending. [Methodology and acceptance](docs/WEIGHT_ESTIMATOR.md)

## v0.4.0 scientific toolkit

- Adds 12 offline tools and references, version code 6, and a direct comparison workflow from profiles, favorites and identification results.
- Reuses the accepted v0.3.1 scorer and database schema. [Toolkit methods, data attribution and acceptance checklist](docs/TOOLKIT.md)
- Four Python migration tests and 23 Android JVM tests passed. Android lint reported no issues. Both APKs assembled, verified with the v0.3.1 signing certificate, and retained the app ID. The private catalog and original photographs passed the byte-for-byte package audit.
- A read-only full-catalog replay kept Corundum first for ruby in Flexible (2,941 eligible) and Strict (36), and Beryl first for emerald in Flexible (2,949) and Strict (37). Both leading results achieved Strong agreement.
- Physical-device acceptance of v0.4.0 is pending.

## v0.3.1 identification refinement

- Adds weighted evidence classifications, a separate low-evidence view, an improved criteria editor and compact grid results.
- Adds a verified crystal-system overlay and sampled birefringence with provenance. Historical fields remain intact. [Scientific review](docs/SCIENTIFIC_REVIEW.md)
- Four Python migration tests and 16 Android JVM tests passed. Android lint reported no issues. Both debug APKs compile and share the v0.3.0 private APK's package ID and signing certificate.
- The API 36 emulator verified the offline private upgrade, preservation of populated preferences and saved sessions, the ruby replay, the compact grid and its detail dialog, and the standard build's missing-catalog state. The full-catalog replay used the packaged Kotlin matcher and the read-only database.
- Corundum ranked first in both modes with seven matches, no partial matches, no conflicts, no unavailable properties, and Strong agreement. Flexible retained 2,941 candidates (2,746 low-evidence) and Strict retained 36 (34 low-evidence).
- The creator reported that v0.3.1 passed all requested physical-device checks, including ruby and emerald, optical matching, compatibility modes, offline operation, session persistence and crystal-system normalization. [Methodology and acceptance checklist](docs/IDENTIFICATION.md)

## v0.3.0 scientific identification

- The creator confirmed the private app ran on a physical Android device. The controlled ruby case entered red, Mohs 9 ±0.1, vitreous, transparent, RI 1.765 ±0.005, uniaxial and negative. Corundum ranked first in Flexible (2,941 candidates) and Strict (36 candidates) with six matches, one partial RI match and no conflicts or unavailable properties. The result showed Partial agreement. The historical slots RIa 1.760 and RIb 1.768 are both within the reported uncertainty window.

- Adds offline Quick and Advanced identification with optional criteria, explainable weighted matching, local sessions and links to profiles and favorites.
- Uses read-only normalized property data without changing scientific records. [Matching methodology, property coverage and acceptance checklist](docs/IDENTIFICATION.md)
- The branch is stacked on the creator-approved v0.2.1 head. Previous reviews remain open in their established order.
- Standard and private debug builds, four Python migration tests, fourteen Android JVM tests and Android lint passed locally.

## v0.2.1 refinement

- The creator reported **30/30 physical Android acceptance checks passed**, with no reported issues, and approved v0.2.1. [v0.2.1 review](https://github.com/roshanravan/MineralAtlas/pull/3)

- Divides search results into name and variety matches and contextual matches, with shared explanations in both layouts.
- Uses the brand crystal for missing photographs, fits the original aspect ratio in the full-screen viewer, and keeps zoom and panning available.
- Refines non-dynamic emerald and teal colors, AMOLED surfaces, grid spacing, and profile and variety navigation.
- Shows refractive indices by source field pending verification of their optical meaning. [Scientific presentation review](docs/SCIENTIFIC_REVIEW.md)
- The refinement branch descends from the creator-tested v0.2.0 head. The existing pull requests remain in their original review order.
- Both debug variants compile. Four Python migration tests and eight Android JVM tests passed, and local Android lint reported no issues. The private APK uses the same scientific dataset revision as v0.2.0.

## v0.2.0 offline encyclopedia

- Added full alphabetical browsing, ranked searches, profile navigation, expandable scientific fields and links between minerals and their documented varieties. Private builds use all 4,144 named mineral records and 949 linked varieties.
- Added original-resolution private photos, a full-screen zoomable viewer, and consistent missing-image handling. The legacy dataset has at most one photograph link per mineral, so swipe between multiple photographs requires a multi-photo fixture.
- Added persistent favorites, recently viewed minerals, search history, system/light/dark/AMOLED themes, optional dynamic colors and list/grid layout. These preferences are stored separately from the scientific database.
- Added adaptive, round, density-specific legacy and monochrome launcher artwork, a branded splash, a recent-apps task icon and a notification silhouette.
- Search preserves the Margarite locality result for `corun` and ranks the Corundum name match first. Elements match by symbol in formulas that can be tokenized reliably.
- API 36 offline smoke testing exercised the in-place update, alphabetical browsing, profile properties, the linked variety screen, search restoration, full-screen photo rendering, double-tap zoom, panning and persistence of favorites, history, grid layout and AMOLED mode.
- Four Python migration tests and six Android JVM tests covered migration, ranking, formula normalization, property ranges and personal preferences. The creator reported all 24 v0.2.0 physical Android checks passed on 2026-12-04. [v0.2.0 review](https://github.com/roshanravan/MineralAtlas/pull/2)

## v0.1.0 foundation and verification

### Implemented

- Read-only audit of six legacy SQLite tables, reference text reconciliation and strict JPEG verification.
- Versioned scientific database, FTS4 search, indexed numeric ranges, raw record retention and private thumbnail generation.
- Android Kotlin and Material 3 foundation with system dark and light themes, five destinations and an About screen.
- Optional offline search and thumbnails in a private local build.
- CI workflow for synthetic migration tests, Android unit tests, lint and an asset-free APK.

### Verification

- Four Python migration tests passed. They cover reproducibility, duplicate keys, formula formatting, raw values, invalid ranges, broken foreign keys, search and photo reconciliation.
- The private migration passed SQLite integrity and foreign-key checks. The database and FTS index each contain 4,144 mineral rows. The photo audit found 34 missing links and nine decode failures. It produced 1,633 private WebP thumbnails.
- Both debug APK variants compiled using JDK 17, Gradle 8.13 and API 36 with a minimum SDK of 26. Archive inspection confirmed that the private variant contains the validated database and 1,633 thumbnails, and the standard variant has no scientific database or thumbnails. Both APKs are saved locally under `.local/artifacts/`.
- On an API 36 Pixel 6 emulator, both APKs launched and passed smoke tests for Discover, Explore, Identify, Tools and Collection, and for light and dark themes. Airplane mode was enabled and there was no active default network. The standard build displayed its database-unavailable state. The private build loaded its database, returned a prefix-search result and rendered its thumbnail. Local evidence is in `.local/runtime-smoke/`.
- One JVM unit test passed. Android debug lint reported zero errors and seven warnings after explicit backup exclusions were added for API 26–30. The remaining warnings report newer Gradle, Android Gradle Plugin, Kotlin, Compose BOM, Activity and Navigation versions. The tested dependency versions remain pinned for this milestone.
- The local photo review matched all 34 missing references to mineral IDs and names in `.local/photo-review/missing-photographs.csv`. One truncated JPEG yielded a usable partial crop. Eight JPEGs could not be recovered from the available files. All 1,642 source JPEG hashes and the source database hash matched the original audit. The review derivative stays outside the APKs.
- The local Git object audit found no private datasets, original photographs, private APKs or credential patterns. The repository remains private.
- The GitHub Actions workflow builds the standard APK with synthetic migration tests. See [PR #1 checks](https://github.com/roshanravan/MineralAtlas/pull/1/checks) for the latest result.

## Open work

Resolve the scientific exceptions in the private report and verify museum photograph rights before distributing content. Compare the Access MDB if an extraction driver becomes available. Build mineral profiles and galleries, add dataset content version display, and validate the app on an API 26 device and on physical hardware. Later milestones in [ROADMAP.md](ROADMAP.md) cover identification, professional gemology, tools and personal data.
