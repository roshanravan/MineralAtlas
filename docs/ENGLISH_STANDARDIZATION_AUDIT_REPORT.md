# MineralAtlas — Application-Wide English-Only Content & Interface Standardization Report

**Release:** `v1.0.0-rc3` (Build 44) · **Date:** 2026-12-07 · **Branch:** `ag/english-standardization-v100-rc3`

## 1. Scope of Application-Wide Audit

Every user-facing Kotlin UI file (`app/src/main/java/com/roshanravan/mineralatlas/*.kt`), Android resource file, public scientific JSON asset (`app/src/main/assets/knowledge/*.json` & `creator/portfolio.json`), dataset builder (`tools/science/build_jewelry_design_atlas_dataset.py`), Help Registry, Onboarding, Practical Examples, Testing Assistant, Examination Workbench, and Universal Tool Finder search index was audited across all 14 areas:

1. Mineralogy (`Explore`, `Molar Mass`, `Mohs/Knoop`, `Periodic Table`, `Crystal Systems`)
2. Gemology (`Gemstone Encyclopedia`, `Diamond Labs`, `Pearl Lab`, `Optics Lab`, `Treatments`, `Origins`, `Trade Color Terms`, `Inclusion Plotter`)
3. Jewelry (`Jewelry Workspace`, `Precious Metals Lab`, `Jewelry Design Atlas`, `Jewelry History`, `Period Assistant`)
4. Tools (`Weight`, `Cabochon`, `Reverse`, `Calibrated`, `Parcel`, `SG`, `Birefringence`, `Critical Angle`, `Ring Size`, `Units`)
5. Identification (`Quick`, `Gemology`, `Mineralogy`)
6. Interactive Knowledge Maps (`12` maps, `748` nodes)
7. Scientific Dictionaries (`Gem & Mineral Dictionary`, `Optical Properties`)
8. Educational Presentations (`Periods of Vintage & Estate Jewelry`)
9. Contextual Help & 22-Category Help Center (`HelpRegistry`, `HelpAndGuidanceScreens`)
10. Onboarding (`FirstLaunchOnboardingScreen`)
11. Practical Examples (`15` verified examples)
12. In-App Testing Assistant (`TestingRegistry`, `TestingAssistantScreen`, `TestingAssistantExporter`)
13. Professional Examination Workbench (`ExaminationWorkbench*`)
14. Universal Tool Finder Search Results (`UniversalSearchEngine`, `UniversalSearchScreen`)

## 2. Findings & Exact Remediations

### A. Non-English Content & Language Controls Removed / Translated
| Location | Finding Before Build 44 | Action Taken in Build 44 |
|---|---|---|
| `JewelryDesignAtlasScreen.kt` | Exposed `"English Deck"` and `"Persian / فارسی"` `FilterChip` language selectors; tab named `"Vintage Deck (2011)"`; cards labeled `"Slide 1"`, `"Slide 2"`, etc. | Removed both language selector chips completely. Renamed user-facing section to **`Periods of Vintage & Estate Jewelry`** (tab label `Vintage & Estate`). Replaced generic `Slide N` headings with descriptive historical section headings and date ranges while preserving search and direct `History Atlas` cross-links. |
| `jewelry_design_atlas.json` & `build_jewelry_design_atlas_dataset.py` & Private `jewelry_design_atlas.sqlite` | Contained `833` Persian/Arabic script tokens (`persianParagraphs` across 25 slides, plus Persian text leaked inside `englishParagraphs` on Slides 1–2 and 14 single-word photo-caption slides). | Faithfully translated ALL Persian educational content (including Slides 1–2 overview, star sapphire/aesthetic notes, chasing/enameling Art Nouveau notes, Edwardian symmetry, Art Deco diamond usage, and Retro jewelry notes) into accurate scholarly English. Consolidated into **10 cohesive native English sections** with descriptive headings, preserving **Farshid Roshanravan** authorship and **2011-03-06** creation date. Original source files remain untouched outside app assets. |
| `JewelryDesignAtlasEngine.kt` & `JewelryDesignAtlasStore.kt` | Stored `persianParagraphs` field and displayed bilingual EN/FA metadata. | Refactored `NativePresentationSlide` to carry `heading`, `dateRange`, `historyPeriodTarget`, and English `paragraphs` (keeping architecture cleanly extensible for future authorized i18n without exposing extra languages now). |
| `GemologyScreens.kt`, `JewelryWorkspaceScreen.kt`, `ToolkitScreens.kt`, `UniversalSearchEngine.kt`, `HelpRegistry.kt`, `TestingRegistry.kt` | Referenced `"2011 Vintage Deck"` / `"Bilingual EN/FA"`. | Standardized every label, subtitle, search keyword, help guide, and test case to **`Periods of Vintage & Estate Jewelry`** (English-only). |
| `jewelry_history.json` | Contains `3` authentic historical hallmark script notations (`۷۵۰` Persian gold fineness stamp, `足金` Chinese Chuk Kam pure gold stamp, `ФАБЕРЖЕ` Russian Cyrillic Fabergé house mark) inside English historical text. | **Intentionally preserved** per directive (*"Preserve original scientific names, internationally recognized terminology, proper names and historical terms where appropriate"*). Zero unintended non-English prose exists in any other public JSON dataset. |

### B. Internal Development Notices Removed from User-Facing Screens
| File | Removed Internal Dev / Packaging Notice | Replacement |
|---|---|---|
| `build_jewelry_design_atlas_dataset.py` / `jewelry_design_atlas.json` | `"26 original embedded photographs are excluded from redistributable editions pending third-party image rights clearance..."` | `"Original educational reference authored by Farshid Roshanravan (2011), standardized in English with direct links to the Jewelry History Atlas."` |
| `ColoredStoneClarityScreen.kt` | `"Scientific Sources & Clean-Room Notice"` | `"Scientific Sources & Methodology"` |
| `InclusionPlotterScreen.kt` | `"any v0.8.2 plots are migrated automatically"` & `"Professional Examination Metadata (v0.9.0 Ready)"` | Clean user-facing saved-plots message & `"Professional Examination Metadata"` |
| `JewelryDesignAtlasScreen.kt` | `"Professional Jewelry Description Builder (v0.9.0 Foundation)"` & `"upcoming v0.9.0 Examination Workbench"` | `"Professional Jewelry Description Builder"` & direct reference to Examination Workbench |
| `ExaminationWorkbenchExporter.kt` | `"MineralAtlas v0.9.0 Offline Examination Workbench"` PDF footer | `"MineralAtlas Offline Examination Workbench"` |
| `BetaFeedbackScreen.kt` | `"Owner internal scientific build — contains restricted reference databases... Do NOT redistribute externally"` & `"Redistribution-cleared offline build..."` | Concise offline privacy summary (internal distribution policy retained in documentation) |
| `AboutHubScreens.kt` | Stale `"v0.6.1 Closed Beta"`, internal filename `science.sqlite`, `"Local private projections... pending licensing review"`, `"Clean-Room"`, `"v0.8.2 zero-loss migration"`, `"27 side/unclassified excluded"`, `"bilingual EN/FA"`, `"Private Scientific SQLite databases"` | Clean, user-facing English release history, attribution, and scientific boundaries |
| `CalibratedSizeScreen.kt`, `CutLibrary.kt`, `FancyDiamondEngine.kt`, `FancyDiamondLabScreen.kt`, `PearlEngine.kt`, `HelpRegistry.kt` | `"Install Private Scientific Edition for..."` / `"omitted from Standard Edition builds to respect source licensing"` | Neutral capability notices preserving all legitimate scientific limitations and laboratory disclaimers |

## 3. Permanent Automated Regression Guardrails

Added automated tests in both Python (`tools/science/test_public_release_readiness.py` → `test_english_only_standardization_and_zero_internal_dev_notices` + `test_jewelry_design_atlas.py`) and Android JVM (`HelpAndTestingRegistryTest.kt` → `englishOnlyStandardizationAndCleanUserFacingGuidance`) that fail CI immediately if:
- Any non-Latin script character appears in Kotlin sources or unintended public JSON fields.
- Any legacy bilingual control or banned internal development notice (`"Persian /"`, `"English Deck"`, `"Vintage Deck"`, `"Bilingual EN/FA"`, `"Clean-Room Notice"`, `"v0.9.0 Ready"`, `"v0.9.0 Foundation"`, `"pending licensing review"`, etc.) re-enters user-facing code.
- Any section of *Periods of Vintage & Estate Jewelry* lacks a descriptive heading or English content.
