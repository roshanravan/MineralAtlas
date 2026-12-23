# Changelog

## v1.8.2 Play Store Readiness (R8 + Flavors + Signed AAB), FileProvider Fix & Role Polish (Official Full Edition) · Build 64

- **Google Play Store Readiness (`app/build.gradle.kts`, `app/proguard-rules.pro`, `AppUpdateChecker.kt`, `MainActivity.kt`, `AboutHubScreens.kt`, `tools/release/build-production-release.ps1`):**
  - Enabled R8 bytecode shrinking and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) with a minimal `app/proguard-rules.pro` and local `mapping.txt` retention — reducing DEX bytecode by **79.9% raw** (`3` DEX `32.74 MiB` → `1` DEX `6.58 MiB`) and cutting Full Edition APK size by **`8.47 MiB`** (`178.89 MiB` → `170.43 MiB`).
  - Added identical-identity `distribution` product flavors (`github` and `play`, same `applicationId` and permanent RSA-4096 keystore) gating `BuildConfig.ENABLE_GITHUB_UPDATER` and `BuildConfig.ENABLE_KOFI_LINK` in `play` builds for Google Play compliance while preserving GitHub Releases & Obtainium workflows unchanged.
  - Added signed Play App Bundle (`.aab`, `jarsigner -verify` verified) output alongside the GitHub Full Edition APK in `build-production-release.ps1` and updated GitHub Actions CI (`.github/workflows/android.yml`) to build, test, lint, and verify both flavors.
- **`FileProvider` Export Path Fix (`app/src/main/res/xml/file_paths.xml`):**
  - Added `aml_kyc_exports/` and `recut_exports/` cache paths so AML/KYC PDF/JSON exports and Diamond Recut reports share cleanly via `FileProvider.getUriForFile()`.
- **Role Picker Polish (`UniversalSearchEngine.kt`, `RolePickerSearchRegressionTest.kt`):**
  - Mapped `calc.formula` (*Molar Mass Calculator*) to `Gemologist / Lab` and `Collector / Student`; excluded `lab.plating_surface` (*Plating & Surface Treatment Calculators*) from `Gemologist / Lab` and mapped it to `Wholesaler / Dealer`.
- **Privacy Policy Page (`docs/illustrated/website/privacy.html`, `build.py`, `index.html`):**
  - Added and linked a dedicated offline-first Privacy Policy page at `https://roshanravan.omg.lol/MineralAtlas/privacy.html`. Zero new Android permissions, zero runtime dependencies, and zero SQLite schema changes.

## v1.8.1 Role Picker Mapping Fixes & Search Ranking Guardrails (Official Full Edition) · Build 63

- **Role Picker Mapping Fixes (`UniversalSearchEngine.kt`):**
  - Corrected mismatched feature IDs in `FeatureRegistry.rolesForFeature()` for `Wholesaler / Dealer` and `Appraiser`: `calc.parcel` (*Melee and Parcel Calculator*), `lab.opal_lab` (*Opal Laboratory*), `lab.precious_metals` (*Precious Metals & Alloy Calculators*), `atlas.*` (*Jewelry Design, Settings, Finishes, Chains & Anatomy Atlases*), and actual bench/fabrication IDs (`lab.rings_settings`, `lab.necklaces_chains`, `lab.bracelets_bangles`, `lab.earrings`, `lab.manufacturing_bench`).
  - Expanded `lab.pearl` and `lab.fancy_diamond` to include `lab.pearl.*` and `lab.fancy_diamond.*` sub-tools for `Wholesaler / Dealer` and `Appraiser`.
  - Tightened `Gemologist / Lab` (`65 → 56` mapped tools) by excluding 9 commercial trade and fabrication bench tools (`lab.dealer_workbench`, `lab.trade_credit`, `lab.brokerage_contract`, `lab.aml_kyc_companion`, `lab.earrings`, `lab.necklaces_chains`, `lab.bracelets_bangles`, `lab.rings_settings`, `lab.manufacturing_bench`).
- **Search Relevance Floor & Balanced `"Other Categories"` Slicing (`UniversalSearchEngine.kt`):**
  - Enforced a minimum base relevance floor (`ROLE_PROMOTION_MIN_BASE_SCORE = 48`) so weak description-only hits (`baseScore < 48`) are never role-promoted above strong exact/title matches from other categories.
  - Added balanced slicing when both prioritized and non-role matches exceed the UI window (`limit = 16`), reserving at least `max(4, limit / 3)` slots for top-scoring `"Other Categories"` tools so high-value non-role tools remain visible.
- **Regression Tests & Zero Side Effects (`RolePickerSearchRegressionTest.kt`):**
  - Added automated 100% explicit ID-integrity testing across `FeatureRegistry.allRoleReferencedExplicitIds` and 5-role search benchmarks (`"color"`, `"diamond"`, `"weight"`, `"appraisal"`, `"valuation"`). Zero new Android permissions, zero runtime dependencies, and zero SQLite schema changes.

## v1.8.0 Role Workspaces, Copy-to-Clipboard & AML/KYC Companion v2 (Official Full Edition) · Build 62

- **Role Workspaces & Soft Search Prioritization (`AtlasPreferences.kt`, `UniversalSearchEngine.kt`, `HelpAndGuidanceScreens.kt`, `EncyclopediaScreens.kt`, `UniversalSearchScreen.kt`, `MainActivity.kt`):**
  - Added 5 persisted workspace roles (`All Tools` default, `Gemologist / Lab`, `Wholesaler / Dealer`, `Appraiser`, `Collector / Student`) selectable in First-Launch Onboarding, App Settings, Discover header chip, and Universal Search.
  - Added soft search ranking boost (`+45`) with a subtle `"Other Categories"` divider beneath role-prioritized tools while never hiding or locking out any tool and preserving Recent & Pinned intact.
- **App-Wide Copy-to-Clipboard Rollout (`ToolkitScreens.kt`, `SpectrumAndColorLabs.kt`, `AmlKycCompanionScreen.kt`, and 11 qualifying screens):**
  - Upgraded `copyTextToClipboard` / `CopyValue` with consistent confirmation toasts and Android 13+ (API 33+) `ClipDescription.EXTRA_IS_SENSITIVE = true` support for sensitive exports.
  - Added **Copy Summary** and **Copy Full Telemetry** (`CIE L*a*b* D65`, `OKLCH`, `Display P3`, `sRGB hex`, gamut status, optics) to **ColorLab** and sensitive **Copy Audit Snippet** to **AML/KYC Companion**, plus consistent Copy buttons across Trade Credit, Brokerage & Trade Contract, Multi-Lab Report Comparator, Trade Disclosure, Opal Lab, Diamond Grading, Colored Stone Clarity, Colored Stone Valuation, Optics Lab, Trade Color Terms, and Calibrated Size & Weight.
- **AML / KYC Companion v2 — Offline Dealer Compliance Workbench (`cycle2/AmlKycCompanionEngine.kt`, `AmlKycPdfGenerator.kt`, `AmlKycCompanionScreen.kt`, `schema_v4_upgrade.sql`, `ProfessionalRecordStore.kt`, `Cycle2SqliteStore.kt`, `ReviewedExportEngine.kt`):**
  - **Dealer Profile & Blank Branded PDF Form Generator:** Persists ONLY the dealer's own business identity (`dealer_profile`) and generates 4 offline Android `PdfDocument` templates (*B2B Trading Partner Verification*, *Enhanced KYC / UBO & PEP*, *Retail Cash & Estate Intake*, *Annual Risk Assessment & Audit*) with completely blank buyer fill lines (zero buyer PII).
  - **Scenario-Driven Dynamic Checklists & Hard-Lock Gating:** Added `B2B_DOMESTIC`, `B2B_INTERNATIONAL`, `RETAIL_DOMESTIC`, and `RETAIL_INTERNATIONAL` profiles, `MISSING`/`ATTACHED`/`WAIVED` states, strict Zero-PII input rejection (blocking raw names, SSNs, emails, passport numbers), hard-lock blocking `markScenarioDossierReviewed` on any missing or expired required item, and active `AuthenticatedSession` scope enforcement.
  - **Split-Tender Multi-Rail & User-Defined Rolling Window:** Added per-rail optional user-defined thresholds, overall optional user threshold, and optional user-defined `N`-day rolling cumulative window (`aml_rolling_window_config`, zero hardcoded statutory thresholds).
  - **Additive SQLite Schema `v3 → v4` & Encrypted Backup v4:** Added `schema_v4_upgrade.sql` (`51 → 54` tables, `75 → 78` triggers, 2 indexes) with append-only immutable `aml_compliance_snapshot` triggers (`v4_aml_snap_no_update`, `v4_aml_snap_no_delete`, `v4_aml_snap_reviewed_guard`), live `DOCUMENT_EXPIRED_REVIEW_REQUIRED` staleness alerts, Reviewed PDF/JSON exports stamped `"Internal Workflow Record — Not a Statutory Filing"`, and full PBKDF2 + AES-256-GCM backup/restore round-trip support.

## v1.7.2 Classic Diamond Illustrations & Refinements (Official Full Edition) · Build 61

- **Original Classic Pinkish Diamond Illustrations Restored (`tools/science/extract_classic_eps_illustrations.py`, `.local/private-v02/cuts/`):**
  - Recovered all **50 individual classic pinkish diamond illustrations** from the original Plate I (*Diamond shapes collection - part 1*, 25 shapes) and Plate II (*Diamond shapes collection - part 2*, 25 shapes) EPS vector masters at 450 DPI (`720×720` px WebP + `240×240` px thumbnails), preserving original colors, facet shading, linework, crown, pavilion, and side-profile views — never presenting composite plates as single shapes.
  - Extracted **49 clean isolated Crown/Girdle/Pavilion side-profile views** (`640×440` px WebP + `240×240` px thumbnails; every shape except `Sphere`) via white-gap segmentation with zero crown bleed and zero clipping.
  - Preserved all **2,297 existing WMF-derived technical line drawings** untouched in the unified `manifest.json` (`schema = 2`, **`2,347` total verified entries**: `50` Classic + `2,297` Technical).
- **Diamond Shapes & Cuts Default Collection, Filtering & Sorting (`CutLibrary.kt`):**
  - Set **`Classic Illustrations` (`50`)** as the **default** collection alongside **`Technical Line Drawings` (`2,297`)** and **`All Illustrations` (`2,347`)**.
  - Added full view filtering (`Crown`, `Pavilion`, `Side profile`, `Crown & Pavilion`), shape-family filtering, cutting-style filtering, Antique & Historic, Favorites, and full sorting (`Source plate order`, `Name A–Z`, `Name Z–A`, `Shape family`, `Cutting style`, `Table % ↑/↓`).
  - Added **Complete Multi-View ↔ Side-Profile View** switcher inside the pinch-to-zoom `CutDetailDialog`, displaying exact original names, source plates, cutting styles, and descriptions, with normalized search aliases and direct handoff to Inclusion Plotter (`Use as Plotting Template` and `Plot Side-Profile View Only`).
- **Unified Inclusion Plotter Classic & Side-Profile Templates (`InclusionPlotterEngine.kt`, `PlotterTemplatePicker.kt`, `InclusionPlotterScreen.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`):**
  - Added `PlotTemplateSource.CutLibraryClassic` with **`Classic Illustrations` (`50`)** and **`Classic Side-Profiles` (`49`)** filter tabs in the Template Picker, full-screen Complete ↔ Side-Profile preview toggle, and one-tap canvas view switching while keeping all **`2,270`** preserved WMF technical templates, **`446`** verified pairs, factory defaults, saved plots, and backups 100% backward-compatible.
  - Updated PNG, printable PDF, and SVG exporters to render classic pinkish multi-view and side-profile templates cleanly with all 26 GIA DDG-11 plotting symbols and 10 vector drawing tools.
- **Shared Cross-Tool Classic Visual References (`CutLibrary.kt`, `DiamondRecutScreen.kt`, `DiamondGradingScreen.kt`, `ColoredStoneClarityScreen.kt`, `DictionaryScreen.kt`):**
  - Added zero-duplication collapsible `ClassicDiamondReferenceCard` (explicitly labeled as visual orientation reference only — not a dimensional calculation or grading model) to **Diamond Recut & Yield Planner**, **Diamond Proportions & Cut Geometry**, **Colored Stone Cutting Quality Evaluator** (dynamically synced to selected cut shape), and **Gemological Glossary** (`findClassicCutForGlossaryTerm`).
- **About & Dynamic Version History Correction (`AboutHubScreens.kt`, `HelpRegistry.kt`, `UniversalSearchEngine.kt`):**
  - Fixed the outdated About Version History subtitle (`"Verified milestones from v0.1.0 to v1.1.0"`) dynamically using `BuildConfig.VERSION_NAME` / `buildInfo.versionName`, brought the full documented milestone timeline current from `v0.1.0` through `v1.7.2 (Build 61)` (including internal baseline `v1.3.0 Build 56`), refreshed outdated `OpenSource` and `PrivacyOffline` subtitles, and updated `ScientificDatabaseInfo` with live Classic + Side-Profile + Technical cut counts.

## v1.7.1 Responsive UI & Compatibility Update (Official Full Edition) · Build 60

- **Fancy Color Diamond Laboratory Responsive Fix (`FancyDiamondLabScreen.kt`):**
  - Replaced the unweighted `Row(Arrangement.SpaceBetween)` header pairing `"GIA 27-Hue Circle & Special Categories"` with `"Illustrative only"` with measurement-driven `AdaptiveHeaderActionRow` + `NoWrapLabel`, eliminating vertical character-by-character disclaimer wrapping observed on physical portrait phones (including OnePlus 8T) and elevated accessibility font scales.
  - Upgraded the Description & Shorthand Interpreter header (`Modifier.weight(1f)`), switched its `NomenclatureSystem` chips from a plain `Row` to `ResponsiveChipFlow`, and upgraded G&G study breakdown rows to `AdaptiveLabelValueRow`.
- **Shared Measurement-Driven Responsive Primitive (`ResponsiveLayout.kt`):**
  - Added `AdaptiveLabelValueRow` with pure-Kotlin deterministic decision helper `shouldUseInlineLabelValue()` (measuring label and value widths via Compose `TextMeasurer` against live container width and effective font scale) and added optional `color` support to `NoWrapLabel`.
- **Application-Wide Responsive Layout Audit & Fixes (10 Audited Screens, 20+ Confirmed Instances):**
  - **`OpticsLabScreen.kt`:** Upgraded `"Side-by-Side Spectroscope View"` + scale `FilterChip` and `"Eyepiece Scale (Contact Liquid Limit 1.81)"` + polarizer `FilterChip` headers to `AdaptiveHeaderActionRow`.
  - **`PearlLabScreen.kt`:** Added `Modifier.weight(1f)` to Description Builder, Weight Estimator, and Strand Calculator headers; switched `PearlDescriptionStyle` and Forward/Reverse weight chips to `ResponsiveChipFlow`; upgraded Pearl study breakdown rows to `AdaptiveLabelValueRow`.
  - **`ExaminationWorkbenchProPanels.kt` & `color/ColoredStoneValuationPanel.kt`:** Upgraded `"Structured Color & Cut-Optics Sheet (v3)"` + `Record / Edit` and `"User-Defined Adjustment Rules"` + `Add Rule` headers to `AdaptiveHeaderActionRow`.
  - **`PreciousMetalPriceRef.kt`:** Upgraded `"Market Reference (Manual Entry · Not a Live Quote)"` + `"Local override"` header to `AdaptiveHeaderActionRow`.
  - **`BirthstonesTraditionsScreen.kt`:** Upgraded gemstone durability rows to `AdaptiveLabelValueRow`, Gift Finder recommendation headers to `AdaptiveHeaderActionRow`, and symbolism card titles to `Modifier.weight(1f)`.
  - **`DiamondPriceWorkbenchComponents.kt`:** Upgraded all 7 Benchmark, Discount/Premium, Adjusted $/ct, Adjusted Total, Gross Profit, and Net Profit (with expenses) rows to `AdaptiveLabelValueRow`.
  - **`TestingAssistantScreen.kt` & `AboutHubScreens.kt`:** Upgraded test-case header/status rows and identification catalog property-count rows to `AdaptiveLabelValueRow`.
- **Version Synchronization & Compatibility (`HelpRegistry.kt`, `AboutHubScreens.kt`, `app/build.gradle.kts`):**
  - Synchronized `v1.7.1 (Build 60)` across in-app What's New, About Version History, documentation, release metadata, and official website while preserving all `v1.7.0` GemColor engines, SQLite v3 schemas, user data, permissions, and permanent RSA-4096 signing continuity.
  - Added Linux KVM Android emulator BEFORE (`v1.7.0`) vs. AFTER (`v1.7.1`) responsive layout verification (`tools/science/verify_v171_responsive_ui.py`) covering OnePlus 8T geometry (`1080×2400 @ 420 dpi`), Light/Dark theme, `1.0×`/`1.3×` font scale, and Portrait/Landscape orientation.

## v1.7.0 Consolidated GemColor Science, Procedural Facet Optics & Private Valuation Release (Official Full Edition) · Build 59

- **Shared Gemological Colorimetry Engine (`WP-01` — `color/GemColorEngine.kt`, `color/GemNomenclatureValidator.kt`, `color/MunsellRenotationEngine.kt`, `SourceAttribution.kt`):**
  - Pure-Kotlin, zero-dependency scientific colorimetry engine implementing CIE 15:2018 XYZ/xyY/CIELAB/CIELCh, Sharma et al. (2005) CIEDE2000 (verified across 34/34 reference pairs, max error `4.95e-5`, ~322 ns/op; strictly split into same-illuminant `deltaE2000()`, explicit `deltaE2000WithBradfordCat()`, and observer-adapted `deltaE2000ColorChangeAppearance()`), W3C CSS Color 4 OKLab/OKLCH (`< 1e-14` white residual), IEC 61966-2-1 sRGB & API 26+ Display P3 gamut mapping with `gamutDeltaE00`, ASTM D1535-08 neutral Munsell gray scale (`N1–N9`), analytical Planckian Illuminant A (`T = 2855.54 K`), 8-rule `validateSpectrumInput()`, and polar-cylindrical + cubic Lagrange Munsell renotation engine (table bundling cleanly gated behind `VAL-01`).
  - Added 31 GIA-aligned colored-stone hues, Tone `0–10`, Saturation `1–6` (warm `Brownish` vs. cool `Grayish`), 157 official ISO 4217 active circulating currencies (`B12`), and deterministic Android API 26–compatible Gregorian leap-year ISO date validation (`B13`).
- **Watertight 7-Cut Procedural Gemstone Visualizer (`WP-04` — `visualizer/ColorVisualizerEngine.kt`, `visualizer/ProceduralGemFacetCanvas.kt`):**
  - Audited and fixed the inner-crown tessellation gap (`(star[i], star[j], table[j])`) across Round Brilliant, Oval, Cushion, and Pear cuts, yielding **303 closed facets across 7 analytical cuts** (`Round Brilliant`, `Oval`, `Cushion`, `Emerald Step`, `Pear`, `Princess`, `Oval Cabochon`) with **0 KB raster assets** and automated zero-interior-bleed coverage verification across every cut.
  - Integrated hardware-accelerated `ProceduralGemFacetCanvas` (cached `Path` pools, Display P3 wide-gamut rendering, ASTM D1535 Munsell `N6`/`N5`/`N7` neutral viewing surrounds) into **`ColorLab`**, **`CutLibrary`** (optional Perceptual Color & Optics Preview), and **`ColoredStoneClarityScreen`** (upgraded Cutting Quality Evaluator).
  - Regenerated gap-free neutral Munsell-N6 demonstration sheets under `docs/illustrated/gemcolor/`.
- **Perceptual `ColorLab`, `FancyDiamondLab`, `OpalLab` & `PearlLab` Enhancements (`WP-02`, `WP-03` + Optional Visual Enhancements):**
  - **`ColorLab` (`SpectrumAndColorLabs.kt`):** Replaced `Color.hsl` and 8-sided octagon with 31-hue / Tone `0–10` / Saturation `1–6` OKLCH/Display P3 rendering, live pairwise CIEDE2000 ($\Delta E_{00}$) across pinned swatches, expandable Cut-Optics Simulator (windowing/extinction/RI $\theta_c$), neutral Munsell `N6` surround toggle, and out-of-sRGB gamut badge.
  - **`FancyDiamondLab` (`FancyDiamondEngine.kt`, `FancyDiamondLabScreen.kt`):** Added D65 CIELAB/OKLCH perceptual coordinates, quantitative `CompareTab` $\Delta E_{00}$ / $\Delta L^*$ / $\Delta C^*$ / $\Delta h^\circ$ telemetry, and Munsell `N6` surround while keeping `FancyDiamondEngine.kt` (`27+5` hues, strict `Fancy Red`/`White`/`Black`) authoritative.
  - **`OpalLab` & `PearlLab` (`OpalLabEngine.kt`, `OpalLabScreen.kt`, `PearlLabScreen.kt`):** Upgraded Opal `N1–N9` neutral grayscale to exact ASTM D1535-08 luminance values on a Munsell `N6` mat and added Munsell `N6` neutral surround selection to Pearl Color previews while preserving all `CONF-OP-001..005`, `C12`, and non-calibration guardrails.
- **Additive SQLite Schema `v2 → v3`, Structured Color Grading & Reviewed Exports (`WP-05` — `schema_v3_upgrade.sql`, `ProfessionalRecordStore.kt`, `color/ColorGradingStore.kt`, `ExaminationWorkbenchProPanels.kt`, `ReviewedExportEngine.kt`, `ExaminationWorkbenchExporter.kt`):**
  - Reconciled GemColor's additive SQLite migration on top of Cycle II's `schema_v2_upgrade.sql` as **`schema_v3_upgrade.sql` (`DB_VERSION = 3`, `meta.schema_version = '3'`)**: `47 → 51` DDL tables, `71 → 75` triggers, `4` indexes, zero alterations to any v1/v2 table or trigger, adding `currency_minor_digits` (matching Cycle II) and optional `lab_report_id` cross-link with Track 11.
  - Added collapsible **Structured Color & Cut-Optics Sheet (v3)** inside `ExaminationWorkbenchProPanels.kt` persisting 31-hue/tone/sat, viewing illuminant, surround, distribution, pleochroism, color change, visual cut optics (`<= 100%`), `basis`, and `confidence_tier`, with C04/C06 scalar export integration and AES-256-GCM encrypted backup/restore support for v3 records (strictly excluding `confidential_vault`).
- **Color Change, Pleochroism & Spectroscopy Enhancements (`WP-06` — `visualizer/GemColorOpticsPanels.kt`, `OriginsPhenomenaScreen.kt`, `AdvancedSpectroscopyPanel.kt`):**
  - Embedded interactive **Dual-Illuminant Color-Change Simulator (`D65`/`D55 → CIE A`)** and **Polarized Pleochroism Dial (Malus $\cos^2\theta / \sin^2\theta$)** inside `OriginsPhenomena` & `OpticsLab` / `AdvancedSpectroscopy` (respecting `docs/GEMOLOGY_ROADMAP.md` — no standalone Virtual Dichroscope screen).
  - Added 8-rule `validateSpectrumInput()` pre-flight diagnostics for `uvvisnir` traces while keeping bundled CIE 1931 2° `CC BY-SA 4.0` CSV integration explicitly gated (`CIE_CC_BY_SA_DATASET_CLEARED = false`) pending `VAL-02`.
- **Private Colored-Stone Valuation Ledger (`WP-07` — `color/ColoredStoneValuationEngine.kt`, `color/ColoredStoneValuationPanel.kt`, `DealerWorkbenchScreen.kt`):**
  - Added user-private & auction-comparable colored-stone valuation brackets (`carat_range` & `calibrated_mm`), user-defined adjustment rules (`[500..50,000] bp`), overflow-checked exact integer minor-unit arithmetic (`CheckedMoneyMath` + `CurrencySpec` + `BigDecimal`), staleness detection, and immutable `calculation_event` audit snapshots. Ships **zero** commercial prices or fabricated multipliers (`DEC-08` / `VAL-08`).
- **In-App Discovery, What's New & Version History (`HelpRegistry.kt`, `AboutHubScreens.kt`, `UniversalSearchEngine.kt`):**
  - Added the `v1.7.0 (Build 59)` offline What's New entry with quick-launch shortcuts (`ColorLab`, `Fancy Diamond Lab`, `Examination Workbench`, `Dealer Workbench`), brought About Version History current through `v1.5.0 (Build 57)` and `v1.7.0 (Build 59)`, and expanded Universal Tool Finder keywords (`CIEDE2000`, `OKLCH`, `Display P3`, `Munsell N6`, `31 hues`, `cut optics`, `structured color grading`, `colored stone valuation`, `ASTM D1535`).
- **Research-Only & Licensing Governance Preserved:**
  - `WP-08` (`PhotoColorAnalyzerEngine`) remains strictly **`RESEARCH ONLY` (disabled in production)** per `DEC-06`, `VAL-04`, and `VAL-07`. Unresolved external gates (`VAL-01`–`VAL-08`) and Cycle II gates remain transparently enforced.

## v1.5.0 Unified Professional Gemology & Jewelry Trade Suite (Official Full Edition) · Build 57

- **Cycle II Hardened Trade & Lab Suite (`cycle2/`, `Cycle2SqliteStore.kt`, `schema_v2_upgrade.sql`, `TradeCreditScreen.kt`, `BrokerageContractScreen.kt`, `AmlKycCompanionScreen.kt`, `MultiLabComparatorScreen.kt`):**
  - **Additive SQLite Schema v1 → v2 (`ProfessionalRecordStore.kt` `DB_VERSION = 2`, `assets/professional/schema_v2_upgrade.sql`):** Adds 15 additive tables and full `INSERT`/`UPDATE`/`DELETE` SQLite enforcement triggers (API 26 safe without `json_valid()`) while preserving all `v1.3.0` Shared Jewelry Record tables untouched.
  - **Track 8 — Trade Credit & Counterparty Risk (`lab.trade_credit`):** Checked 64-bit integer arithmetic (`CheckedMoneyMath`), explicit ISO-4217 currency precision with separate currency totals, unknown credit limits/principals/due dates preserved as `null`, historically accurate `asOf` exposure reconstruction, atomic partial & full memo-to-invoice conversions via `memo_conversion_link` (zero double-counting), and `INSERT`/`UPDATE`/`DELETE` balance guards blocking premature `PAID` status or principal reductions below recorded payments/conversions.
  - **Track 9 — Brokerage & Trade Contract (`lab.brokerage_contract`):** Flat, Progressive, and Whole-Amount commission schedules, deterministic Largest-Remainder (Hamilton) multi-broker splits reconciling every minor unit (`2¢` split `30/30/30/10` → `[1¢, 1¢, 0¢, 0¢]`), explicit deficit-balance preservation, external split hiding by default, direct-`INSERT`-settled block, multi-tranche evidence-reconciled settlement, and post-settlement immutability/delete locks.
  - **Track 10 — AML / KYC Organizational Companion (`lab.aml_kyc_companion`):** Strict zero-free-text unprotected schema (`[A-Z0-9_-]{2,24}` code tokens + closed `KycItemCode`/`AmlAdvisoryCode` enums + validated `vault:*` encrypted vault references), authenticated `SessionScope` enforcement (`KYC_READ`/`KYC_WRITE`/`KYC_EXPORT`), direct-`INSERT`-reviewed block, conservative empty/expired checklist gating, and blank-by-default user-defined review thresholds (all unapproved statutory rules and automated compliance verdicts disabled in `Cycle2FeatureGateConfig`).
  - **Track 11 — Multi-Lab Report Comparator (`lab.multi_lab_comparator`):** Side-by-side structured gemological report comparison with composite identity (`lab`, `reportNumber`, `revisionNo`, `reportKind`), verbatim `ObservationState` separation (`OBSERVED`, `MEASURED`, `OPINION`, `NEGATIVE_FINDING`, `NOT_REPORTED`, `NOT_EXAMINED`), zero keyword equivalence inference, optional user-defined tolerance parameters with stated basis, and referenced-report delete protection.
- **Navigation, Search, Help & Documentation (`ToolkitScreens.kt`, `UniversalSearchEngine.kt`, `HelpRegistry.kt`, `docs/tutorials/`, `docs/RELEASE_1.5.0.md`):**
  - Expanded `FeatureRegistry` to **`100` registered features** with **`100%` `HelpCoverageAuditor` coverage** across all 22 Help categories while preserving the 5-tab navigation bar and 4 default Discover Pinned Tools.
  - Added complete 11-track professional tutorial library (`docs/tutorials/01_*.md` through `11_*.md`), [Cross-Tool Workflows](docs/CROSS_TOOL_WORKFLOWS.md), [Backup, Migration, Privacy & Security Architecture](docs/BACKUP_MIGRATION_PRIVACY_SECURITY.md), honest [v1.5.0 Screenshot Capture Plan](docs/SCREENSHOT_CAPTURE_PLAN_v1.5.0.md), and [v1.5.0 Release Notes](docs/RELEASE_1.5.0.md).

## v1.3.0 Professional Workstation Update (Official Full Edition) · Build 56

- **Shared Jewelry Record SQLite Store & Lossless Legacy Migration (`schema_v1.sql`, `ProfessionalRecordStore.kt`, `LegacyMigrationPlanner.kt`, `StrictJson.kt`, `ProfessionalCrypto.kt`):**
  - Added dedicated offline transactional SQLite professional database (`mineralatlas_professional.db`, `PRAGMA foreign_keys = ON`, API 26 compatible without `json_valid()`), atomic SHA-256-verified lossless migration from legacy `dossiers_v1_json` (removing `100`/`120` caps, preserving unknown fields & attachments, reporting missing media, keeping original preferences untouched), hardware-backed AndroidKeyStore AES-256-GCM confidential vault, and explicit platform cloud-backup/device-transfer exclusions.
  - Fixed unknown `ExamFactBasis` fallback so unknown values map to `NotExamined` instead of silently becoming `Observed`.
- **Opal Laboratory (`OpalLabEngine.kt`, `OpalLabScreen.kt` — `C12`):**
  - Dual-layer `Opal-A/CT/C` vs. commercial classification, uncalibrated `N1–N9` neutral tone guide, explicit brightness polarity, play-of-color vs. matrix pattern contradiction guard (`C12`), hydrophane non-immersion safety protocol (`CONF-OP-005`), original schematic construction diagrams (`Solid`, `Boulder`, `Doublet`, `Triplet`), and Shared Record persistence.
- **Advanced 7-Modality Spectroscopy Companion (`AdvancedSpectroscopyEngine.kt`, `AdvancedSpectroscopyPanel.kt`, `OpticsLabScreen.kt` — `C11`):**
  - Extended existing `OpticsLab` with Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF, and XRD reference bands, COD unit-cell metadata, Instrument Selection Advisor, local XY file importer with modality-specific axis validation (`C11`, allowing anti-Stokes negative Raman shifts), unfiltered local maxima detection, and Shared Record attachment (zero bundled RRUFF experimental curves).
- **Trade Disclosure & Misnomer Checker (`TradeDisclosureEngine.kt`, `TradeDisclosureScreen.kt` — `C08`):**
  - U.S. FTC 16 CFR Part 23 advisory rules (`T1–T4`, `G1–G4`, `P1–P2`, `M1–M3`, `R1–R2`), treatment-vs-description contradiction detection (`C08`), 13 misnomer cautions, and live Examination Workbench checks.
- **Appraisal Companion, Reviewed Redacted Exports & Cross-Tool Calculation Transfers (`ExaminationWorkbenchProPanels.kt`, `ReviewedExportEngine.kt`, `ExaminationWorkbenchExporter.kt`, `CalculationTransferAdapter.kt` — `C03`, `C04`, `C06`):**
  - Added append-only idempotent calculation transfers (`C03`) from Weight Estimator, Diamond Price Calculator, Precious Metals Lab (60 calculators), and Diamond Recut Planner.
  - Added 7 profile-scoped reviewed exports enforcing scalar-only allowlists (`C04`) and explicit user-reviewed free-text (`C06`), PBKDF2 + AES-256-GCM passphrase-encrypted full backups, and structured Appraisal Assignments/Valuations/Market Comparables (strictly human-entered values, explicit USPAP/ASA/NAJA/IVS gate).
- **Dealer Inventory, Memo & Consignment Workbench (`DealerWorkbenchScreen.kt`, `DealerLedger.kt` — `C10`):**
  - Exact integer minor currency units and milli-carats, atomic `C10` stock allocation with unknown-weight gating, incoming/outgoing memos & consignments, partial parcel sale/return reconciliation, settlement ledger with explicit rounding, and separate ownership vs. append-only physical custody trails.
- **Track G Clean-Room Taxonomy & Full App Wiring (`TrackGEnhancements.kt`, `UniversalSearchEngine.kt`, `HelpRegistry.kt`):**
  - Added 30 clean-room factual jewelry terminology supplements & conditional field sets; expanded FeatureRegistry to `95` features with `100%` `HelpCoverageAuditor` coverage while preserving the 5-tab navigation bar and 4 default homepage Pinned Tools.
- **Verification & Single-Edition Full Release (`Production020AcceptanceTest.kt`, `tools/science/test_professional_schema.py`):**
  - Verified `201/201` Kotlin/JVM JUnit tests + `76/76` Python science/schema tests + `7/7` `019D` migration tests = **284 / 284** passing, `0` Android Lint errors; bumped to `v1.3.0` (`versionCode = 56`) and published exclusively as production-signed `MineralAtlas-v1.3.0-full.apk`. [v1.3.0 Release Notes](docs/RELEASE_1.3.0.md)

## v1.2.1 Mineralogy Navigation, Responsive Layout Fix, Bidirectional Links & Dynamic Featured Specimens (Official Full Edition) · Build 55

- **Root-Cause Responsive Layout Fix (`ResponsiveLayout.kt`, `EncyclopediaScreens.kt`):**
  - Fixed the Mineralogy (formerly Explore) result-count vertical character wrapping (`"9 results"`, `"4,144 results"`) and `List` / `Grid` chip overlap caused by unweighted `.fillMaxWidth()` children inside `AdaptiveHeaderActionRow`.
  - Added `LocalInsideInlineHeaderAction`, `TextMeasurer`-based width checks, and testable `shouldUseInlineHeaderAction(...)` across all `36` header-action call sites so controls stay inline when space permits and stack cleanly across `320–840+ dp` widths, portrait/landscape orientations, and elevated accessibility font scales.
- **Mineralogy Navigation & 5-Tab Bottom Bar (`MainActivity.kt`, `GemologyScreens.kt`, `PinnedTools.kt`, `HelpRegistry.kt`, `AboutHubScreens.kt`, `TestingRegistry.kt`):**
  - Renamed user-facing **Explore** to **Mineralogy** (*Mineral Encyclopedia*) across titles, search, settings (`Mineralogy layout`), Help Center, Onboarding, What's New, and QA Testing Assistant.
  - Simplified primary bottom navigation / NavigationRail to **5 evenly distributed workspaces**: **Discover**, **Identify**, **Gemology**, **Jewelry**, and **Tools**.
  - Added pinnable Mineralogy access (`ref.mineralogy`) from **Discover**, **Unified Global Search**, **Gemology**, **related Gemstone Profiles**, and **Favorites / Collection** while preserving all 4 approved default homepage Pinned Tools unchanged.
- **Scientifically Verified Bidirectional Gemstone ↔ Mineral Relationships (`GemMineralRelationships.kt`, `GemstoneEncyclopediaScreen.kt`, `ProfileScreens.kt`):**
  - Audited all **91** Gemstone Profiles against all **4,144** Mineral Encyclopedia records in `science.sqlite`: established **81** scientifically verified bidirectional mappings across **72** exact canonical mineral species (`MineralSpecies`, `GemstoneVariety`, `Mineraloid`, `SolidSolutionSeries`, `MineralAggregate`) while keeping **10** organic, natural-glass, and synthetic profiles (`Amber`, `Coral`, `Pearl`, `Whitby Jet`, `Ammolite`, `Moldavite`, `Obsidian`, `Synthetic Moissanite`, `Cubic Zirconia`, `Synthetic Emerald`) cleanly unmapped with zero forced links.
  - Added non-redundant Gemstone Profile subtitles (eliminating `"Corundum (Corundum)"`), `[View Mineral Profile: <Mineral>]` actions (plus series/aggregate chips), and **Related Gemstone Profiles** cards on Mineral Profiles.
- **Unified Global Search Upgrade (`UniversalSearchEngine.kt`, `UniversalSearchScreen.kt`):**
  - Verified full offline indexing across all `4,144` minerals, `949` alternate names/varieties, chemical formulas, `91` Gemstone Profiles, `4,410` dictionary terms, and `90` registered features.
  - Added dedicated **Gemstone Profiles** and **Mineralogy** filter tabs and bidirectional cross-discovery (`Ruby` → surfaces `Corundum`; `Corundum` → surfaces `Ruby` & `Sapphire`) while ranking direct name matches above secondary classification matches.
- **Discover Page — Dynamic Featured Specimens & Removal of Mineral of the Day (`FeaturedSpecimens.kt`, `ScienceRepository.kt`, `EncyclopediaScreens.kt`):**
  - Removed the static **Mineral of the Day** section and redundant daily selection logic from Discover without deleting any underlying mineral records or photographs.
  - Upgraded **Featured Specimens** to randomly select `4` unique minerals on every fresh cold launch from the entire eligible pool (`1,633` minerals with verified, locally bundled readable specimen photographs — strictly excluding missing images, broken references, and placeholders), minimizing consecutive-launch repetition via a persistent offline rolling history (`16` IDs) while keeping the selection consistent throughout the active session across tab switches, Discover revisits, and orientation changes.
- **Verification & Single-Edition Full Release (`app/build.gradle.kts`, `MineralogyAndRelationshipsTest.kt`, `ResponsiveAndHomePinsTest.kt`, `HelpAndTestingRegistryTest.kt`):**
  - Verified `70/70` Python scientific tests + `192/192` Kotlin/JVM unit tests = **262 / 262** passing, `0` Android Lint errors, `0` Kotlin warnings; bumped to `v1.2.1` (`versionCode = 55`) and published exclusively as production-signed `MineralAtlas-v1.2.1-full.apk`. [v1.2.1 Release Notes](docs/RELEASE_1.2.1.md)

## v1.2.0 Diamond Recut & Yield Planner + Inclusion Plotter Scientific Upgrade (Official Full Edition) · Build 54

- **Diamond Recut & Yield Planner (`DiamondRecutEngine.kt`, `DiamondRecutStore.kt`, `DiamondRecutExporter.kt`, `DiamondRecutScreen.kt`):**
  - Integrated the scientifically qualified **Round Brilliant Diamond Recut & Yield Planner** across Gemology, Tools, Universal Search (`lab.diamond_recut_planner`), Help Center, and Home Pinning with all six qualified modules: (1) Geometry & Model-Consistency Check with explicitly labeled software scope thresholds (`15%` OOR, `4.5/2.0 pts` depth, `±12%` weight check), (2) Idealized 2D Meridional Containment & 57-Facet 3D Polyhedral Verification (`k_57 = 0.99806`), (3) Modeled Weight/Yield with separate density & calibrated estimates, zero silent clamping, and independent `(D_min, D_max, CA, PA, Weight)` Modeled Measurement Sensitivity Range, (4) Interactive 2D Overlay with solver-synchronized `Preview at Full D_min`, (5) Commercial Weight Threshold Preservation (`0.30–10.00 ct` + custom with impossible-threshold detection), and (6) Synchronized Exact `BigDecimal` Financial Recut Analysis integrated with Diamond Price Calculator (local Rapaport / CSV / Manual + List 5 / List 10), Non-Numerical Qualitative Examination Checklist, Inclusion Plot linking, and printable US-Letter PDF/text export.
  - Enforced strict scientific transparency: every output tagged `CALCULATED`, `MODELED ESTIMATE`, or `CANNOT DETERMINE`; blank initial fields with 4 optional demonstrations inside `Help & Examples`; explicit disclosure that real-world manufacturing accuracy has not been empirically established; and exclusion of fancy/antique recuts, grade guarantees, chip/inclusion yield predictions, and breakage probabilities.
- **Inclusion Plotter Scientific Correction & Professional Editing Upgrade (`InclusionPlotSymbolLibrary.kt`, `InclusionPlotterVectorCompose.kt`, `InclusionPlotterEngine.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`, `InclusionPlotterScreen.kt`):**
  - Rebuilt all **26 GIA DDG-11 p. 20 standard plotting representations** (`15` Internal, `11` External) in one centralized vector library driving Canvas, searchable vector-preview Symbol Picker, Reference Legend, saved plots, and SVG/PNG/PDF exports identically.
  - Standardized exact GIA scientific colors (`Red #CD0D40`, `Green #00A786`, `Black #1A1A1A`, custom `Blue #1565C0`), discrete dot/dash Cloud/Graining/Metalwork geometry, multicolored Cavity/Indented Natural/Knot/Laser Drill-hole, Red-only Chip, Black Extra Facet, and 5 GIA Non-Plotted Characteristics comments.
  - Added 10 editable vector drawing tools (Freehand, Line, Dashed Line, Curve, Circle, Polygon, Parallel Lines, Hatched Area, Dot, Text), uniform + collapsible independent X/Y scaling, rotation, recoloring, duplication, Z-order, multi-select multicolored Grouping/Ungrouping, and backward-compatible schema v3 persistence.
- **Verification & Single-Edition Full Release (`app/build.gradle.kts`, `tools/science/test_diamond_recut_engine.py`, `DiamondRecutEngineTest.kt`, `InclusionPlotterEngineTest.kt`):**
  - Verified `70/70` Python scientific tests + `185/185` Kotlin/JVM unit tests = **255 / 255** passing, `0` Android Lint errors, `0` Kotlin warnings; bumped to `v1.2.0` (`versionCode = 54`) and published exclusively as production-signed `MineralAtlas-v1.2.0-full.apk`. [v1.2.0 Release Notes](docs/RELEASE_1.2.0.md)

## v1.1.0 Professional Diamond Pricing Workbench (Official Full Edition) · Build 53

- **Traditional List 5 & Optional List 10 Pricing Resolver (`DiamondPriceCalculatorEngine.kt`):**
  - Corrected large-diamond benchmark resolution so all diamonds `>= 6.00 ct` default to the `5.00–5.99 ct` reference price/ct table (**Traditional List 5**) while always calculating totals with actual diamond weight (no artificial upper weight cap).
  - Added persistent **Enable 10-Carat Price List** toggle (OFF by default) using the available 10-carat reference table for `>= 10.00 ct` stones (without assuming upper bracket bounds) with transparent fallback to List 5 when unavailable.
- **Blank Initial Carat Weight & Pinned New Calculation Button (`DiamondPriceCalculatorScreen.kt`):**
  - Removed hardcoded `1.50 ct` initial value; new calculator sessions open with a blank Carat Weight field (`Enter Carat Weight`) and zero misleading sample totals.
  - Added a pinned **New Calculation** button with reset icon in the fixed calculator header (accessible without scrolling, instant single-tap reset without confirmation dialog) clearing transaction inputs and markup/profit results while preserving preferences, List 5/List 10 selection, downloaded lists, credentials, and Memory records.
- **Interactive Adjustment Carousel, Slider, Markup & Profit Workbench (`DiamondPriceWorkbenchComponents.kt`):**
  - Added horizontally scrollable snapping Carousel Picker (default, `−99%` to `+100%`, `1%` / `0.5%` precision, red/green/RAP color coding, optional haptic feedback, customizable Quick Presets) plus optional Horizontal Slider and direct Manual numeric entry.
  - Added two customizable Quick Markup buttons (Benchmark, Adjusted Purchase $/ct, or Purchase Total basis cleanly distinguishing Markup % from Margin %) and a collapsible Purchase Cost / Selling Price / Expenses / Gross & Net Profit calculator.
- **Historical Price Lists, Price List Management, Matrix, Memory & Currency (`DiamondPriceStore.kt`, `DiamondPriceProviderClient.kt`):**
  - Added non-destructive SQLite schema v1 → v2 migration retaining local historical price lists for date-to-date benchmark comparisons, dedicated Price List Management (List 5/List 10 availability, SAF export for user-owned custom CSVs, historical list deletion), enhanced Price Matrix (Benchmark/Adjusted × $/ct/Total + highlighted cell + historical snapshots), enhanced Memory (**Restore Original** vs. **Recalculate Latest**, notes, duplicate, search), and optional secondary currency conversion (USD primary, manual rate + optional free ECB Frankfurter refresh with staleness detection).
- **Single-Edition Full Release (`app/build.gradle.kts`, `HelpRegistry.kt`, `AboutHubScreens.kt`, `README.md`, website):**
  - Bumped to `v1.1.0` (`versionCode = 53`), published exclusively as production-signed `MineralAtlas-v1.1.0-full.apk`. [v1.1.0 Release Notes](docs/RELEASE_1.1.0.md)

## v1.0.1 Official Full Edition Release — Discover Redesign & Pinned Tools · Build 52

- **Permanent Single Official Edition (`AppUpdateChecker.kt`, `app/build.gradle.kts`, `tools/release/`):**
  - Unified public distribution into one official **MineralAtlas Full Edition** APK (`MineralAtlas-v1.0.1-full.apk`) containing all offline scientific databases, mineral photographs, dictionaries, GIA Charts A & B, 2,297 cut illustrations, 12 interactive Knowledge Maps, and 60 Jeweler's Lab calculators. Discontinued separate public Standard Edition and Community Beta APK releases (preserving historical `v1.0.0` release assets).
  - Updated `AppUpdateEngine` to track `*-full.apk` exclusively (Obtainium regex `MineralAtlas-.*-full\.apk$`) with clear migration guidance for legacy Standard and Beta installations.
  - Added permanent unattended local DPAPI production signing & release pipeline (`tools/release/init-production-signing.ps1`, `tools/release/build-production-release.ps1`, `tools/release/VerifyJksKey.java`) using the permanent RSA-4096 certificate (`81:57:30:C6:...:8E:71:CE`) with zero plaintext credential files on disk.
- **Discover Homepage Redesign & Responsive Quick Navigation (`MainActivity.kt`, `ResponsiveLayout.kt`, `PinnedTools.kt`, `res/drawable/ic_quick_*.xml`):**
  - Replaced legacy homepage shortcuts with **Examination Workbench**, **Jewelry Identification** (Antique & Estate Period Assistant), and **Recently Used** (persistent, deduplicated, most-recent-first tool history with inline Pin and Clear History confirmation dialog) using dedicated Material icons and live `TextMeasurer`-driven `AdaptiveNavigationTileGroup`.
  - Preserved Collection (`discover.collection` + `"Open Collection"` shortcut), Jewelry History, and Knowledge Maps across their workspaces and Universal Tool Finder.
- **Customizable Homepage Pinned Tools (`PinnedTools.kt`, `AtlasPreferences.kt`, `UniversalSearchScreen.kt`):**
  - Added customizable direct-launch Pinned Tools initialized with four defaults (**Gemstone Weight Estimator**, **Diamond Price Calculator**, **Precious Metal Purity & Melt Value**, **Gem & Mineral Dictionary**), 2-col phone / 4-col tablet adaptive grid, Automatic/Grid/List modes, Collapse/Expand, searchable Add Tools across all 6 workspaces and 60 Jeweler's Lab calculators, Manage Pins reordering & Reset to Default Pins, Settings controls, and upgrade-safe persistence.
- **Application-Wide Responsive Layout Audit & Verification:**
  - Upgraded constrained horizontal button/chip rows across 25+ screens, added `ResponsiveAndHomePinsTest.kt` (`174` JVM + `66` Python = **240 / 240** tests passing, `0` Lint errors, `0` Kotlin warnings), and verified across `320–840 dp` / `100%–130%` font scale / Dark / Landscape on KVM Android 35 emulator (`51 / 51` checks passing). [v1.0.1 Release Notes](docs/RELEASE_1.0.1.md)

## v1.0.0 Official Dual-Edition Release (Standard & Full) · Build 49

- **Edition-Aware Update Checker & Obtainium Support (`AppUpdateChecker.kt`, `app/build.gradle.kts`, `CreatorPortfolio.kt`):**
  - Updated `AppUpdateEngine` so Standard Edition (`standard`) matches strictly `*-standard.apk` and Full Edition (`full` / legacy `private`) matches strictly `*-full.apk`, with zero cross-edition fallback and per-asset SHA-256 matching.
  - Published both production-signed `MineralAtlas-v1.0.0-standard.apk` (`11.09 MiB`) and complete `MineralAtlas-v1.0.0-full.apk` (`174.48 MiB` / `183.0 MB`, preserving all `7,897` assets / `6,244` extended scientific archive resources) with SHA-256 checksums on the official GitHub Release `v1.0.0` page (keeping Community Beta local only).
  - Updated `ProjectIdentity.DEVELOPMENT_STATUS` to `"Official Release"`, bumped `versionCode = 49` (`versionName = "1.0.0"`), verified `228/228` automated tests (`0` Lint errors, `0` warnings) and Build 48 → Build 49 production in-place upgrade.

## v1.0.0 Official Stable Release · Build 48

- **Diamond Price Calculator — Login to Rapaport (`DiamondPriceCalculatorEngine/ProviderClient/Store/Screen.kt`):**
  - Renamed Legacy CSV Endpoint to **Login to Rapaport** and made it the #1 default provider (`1. Login to Rapaport`, `2. Manual Pricing`, `3. CSV Import`, `4. Demo Pricing`).
  - Removed Modern API from the UI, settings, authentication workflow, networking client, and help documentation after physical-device testing confirmed regular Rapaport subscriber username/password CSV login works cleanly.
  - Added sanitized connection diagnostics (endpoint host/path, HTTP status, error kind — never exposing secrets or pricing data), distinct credential/entitlement/network/HTML/`100×` error messages, and clean `Login / Test Connection`, `Download / Update Price Lists`, `Disconnect`, and `Remove Saved Credentials` controls backed by Android Keystore AES-256-GCM.
- **Production Release Signing & GitHub Consolidation (`app/build.gradle.kts`, `main`):**
  - Added opt-in environment-backed `release` signing config (`MINERALATLAS_RELEASE_*` / `.local/release-signing.properties`) keeping secrets strictly outside Git while preserving the separate debug/acceptance keystore.
  - Consolidated the Android `v1.0.0` codebase cleanly into `main` while preserving Codex's README presentation, GitHub Pages website, 224 screenshots, 94 videos, YouTube publisher workflows, and MA-007 cleaned operating instructions.
- **Verification:** `66` Python + `162` JVM (**228 / 228** passed), `:app:lintDebug` `0` errors, `0` Kotlin compiler warnings, `88 / 88` Help coverage, `120` manual test cases.

## v1.0.0 Physical Acceptance Corrections & Final Release Prep · Build 47

- **Application-Wide Responsive Layout System (`ResponsiveLayout.kt` + 15 audited UI screens):**
  - Added reusable `AdaptiveHeaderActionRow`, `AdaptiveStatusActionBlock`, `ResponsiveActionRow`, `ResponsiveChipFlow`, `AdaptiveCompactTileGrid`, and `NoWrapLabel` eliminating horizontal button compression and character-by-character wrapping at `85%–150%` font scales across Diamond Price Calculator (`Disconnect` / `Remove Saved Credentials` below status), Application Update Checker, Font Customization (`Reset to Default`), Inclusion Plotter (`Diamond` / `Colored Gemstone` / `Custom`), Settings Backup, Help, Search, and all 6 workspaces.
- **MA-008 — Diamond Price Calculator Live Opt-In Connectivity & Everyday Dealer UI (`DiamondPriceProviderClient.kt`, `DiamondPriceStore.kt`, `DiamondPriceCalculatorScreen.kt`):**
  - Reordered providers with **Modern API** as factory default (zero auto-send; Manual Pricing stays immediately usable offline), followed by **Legacy CSV Endpoint**, **Manual Pricing**, **Authorized CSV Import**, and **Fictional Demo Pricing**.
  - Implemented opt-in live Modern API (Client ID/Secret Bearer token) and Legacy CSV (Username/Password HTTPS POST) authentication, Test Connection, Connect, independent Round & Pear downloads, strict HTTPS redirect rejection, runtime-verified Android Keystore hardware-backing status, optional Automatic Sync (`Off` default), unified 19-shape selector, and compact adaptive Color (`D–Z`) & Clarity (`FL–I3`) grids.
- **MA-001 — Inclusion Plotter Default Mode & Compact Header (`InclusionPlotterScreen.kt`):**
  - Changed general Inclusion Plotter factory default mode to **Diamond** (`Round Brilliant — Table 57% · Culet: None (Pointed)` · Crown & Pavilion side by side), preserved Colored Gemstone **Cushion Brilliant** side-by-side switching and annotation-safe confirmations, and made the upper configuration bar compact/collapsible so the plotting canvas gets viewport priority.
- **Verification & Release Prep:** Added `Build47AcceptanceTest.kt` (`228/228` tests passing, `0` Lint errors), verified Build 46 → Build 47 upgrade + rendered before/after screenshots on Android 36 emulator (`85%–150%` scales, Portrait/Landscape, Light/Dark), updated `TestingRegistry` (`120` cases), and authored `docs/PRODUCTION_RELEASE_PROCEDURE.md`.

## v1.0.0 Official Release Candidate · Build 46

- **MA-001 — Inclusion Plotter Overhaul (`InclusionPlotterEngine/Store/Screen.kt`, `PlotterTemplatePicker.kt`):**
  - Verified factory defaults: Diamond opens with paired Crown + Pavilion `Round Brilliant — Table 57% · Culet: None (Pointed)` (**never Large Culet**); Colored Gemstone opens with paired `Cushion Brilliant` (Standard Edition falls back to authorized Built-In vectors).
  - Fixed multi-path pairing (`446` verified strict 1-to-1 Crown+Pavilion pairs cleanly separated from Combined cuts), added Dual Side-by-Side (`Both | Crown | Pavilion`) canvas with independent normalized coordinates, 10-category browser order, Shape/Culet/Table filters, Detailed/Compact/Grid layouts, Full-Screen Preview, annotation-preserving mode/template confirmation, and persistent Personal Defaults per mode.
- **MA-002 — Precious Metal Market Price References (`PreciousMetalPriceRef.kt`, `JewelerFormCalculators.kt`):**
  - Added Kitco external browser links (`Au`, `Ag`, `Pt`, `Pd`), optional validated HTTPS custom URL, explicit Paste/Copy, shared USD/troy oz storage with timestamps/tags, exact `/g`, `/dwt`, `/gr`, `/kg` conversions, and calculation-local overrides across all 6 metal price calculators (zero scraping).
- **MA-003 — Manual & Opt-In Application Update Checker (`AppUpdateChecker.kt`, `AndroidManifest.xml`, `MainActivity.kt`):**
  - Added Settings **Application Updates** querying official GitHub Releases metadata only on manual tap or opt-in schedule (Automatic check **OFF by default**), with SemVer anti-downgrade, strict exclusion of Private/Scientific assets publicly, SHA-256 display, and offline resilience.
- **MA-004 — Font Customization & Accessibility (`FontAccessibility.kt`, `AtlasPreferences.kt`, `MainActivity.kt`):**
  - Added Settings **Font & Accessibility** with 85%–150% font scale (2.0× combined safety cap), 4 font families, 3 weights, 3 spacings, WCAG 2.1 AAA High Contrast & ink presets, Live Scientific Preview, and Reset.
- **MA-008 — Professional Diamond Price Calculator (`DiamondPriceCalculatorEngine.kt`, `DiamondPriceStore.kt`, `DiamondPriceCalculatorScreen.kt`):**
  - Added exact `BigDecimal` (`DECIMAL128`) bidirectional Discount/Net/Total calculator, 19 shapes, D–Z colors, FL–I3 clarities (`FL→IF` optional toggle, `SI3` commercial note), exact carat bracket lookup, Price Matrix (Full USD / Hundreds), `M+/MR/MC` Memory, SAF CSV + Modern JSON validation with 100× protection, hardware-backed `AndroidKeyStore` AES-256-GCM credential store, fictional synthetic demo fixtures, and required Rapaport disclosure (zero real Rapaport data bundled; live API sync disabled pending subscriber verification).
- **MA-007 — UI Source-Citation Cleanup:** Removed optional visible `(i)` bibliographic popups, `Chart/Row` tags, inline `Source:` lines, Help `References:`, and mineral bibliography clutter from ordinary UI while preserving internal metadata and legally required copyright, Apache 2.0, NHMLA, Kitco, and Rapaport notices.
- **MA-006 — Stabilization & Verification:** Fixed impossible calendar dates in Birthstone Finder (`April 31`, `Feb 30` rejected; `Feb 29` valid), stabilized `android_dictionary_acceptance.py` against IME Back pops on `HPHT`, added `V100ReleaseFeaturesTest.kt` (`223/223` automated tests passing, `0` Lint errors), updated registries (`88` features, `99` help entries, `18` verified Practical Examples, `117` manual test cases), and authored `docs/RELEASE_1.0.0.md`.

## v1.0.0-rc4 Birthstones, Anniversaries & Gemstone Traditions · Build 45

- **Birthstones, Anniversaries & Gemstone Traditions (`BirthstonesTraditionsEngine/Store/Screen.kt`, `build_birthstones_traditions_dataset.py`):**
  - Introduce a comprehensive 100% offline, 100% English module covering **12 calendar months** (Modern JA/AGTA/GIA incl. 2002 Tanzanite & 2016 Spinel, Traditional/Historical lists, and 4 International/Regional conventions: US, UK NAJ, Japan JJA 2021 29-gem list, Ayurvedic/Tibetan historical), **31 wedding anniversary milestones** (Years 1–75) with precious metals and traditional vs. modern gifts, **12 zodiac signs**, **4 seasons**, **9 planetary & Vedic Navaratna traditions**, **7 days-of-the-week gemstone associations**, **16 historical symbolism profiles** (contrasting etymology/lore vs. mineralogical science), **12 cultural & folklore traditions**, and **7 gift occasions** (`110` structured records + `8` verified sources).
  - Add **Interactive Birthstone Finder** (month, exact birthday → zodiac/season, and weekday), **Interactive Wedding Anniversary Finder** (Years 1–75 + nearest-milestone guidance for intermediate years), **Interactive Jewelry Gift Finder** (occasion, birth month, anniversary year, everyday durability filter, color & metal with honest Mohs/care alerts), global offline search, and local persistent **Favorites**.
  - Maintain strict scientific integrity distinguishing modern jewelry trade conventions from cultural/historical/astrological traditions—never presenting folklore or astrology as scientifically established physical or medical properties.
  - Wire a single canonical `Toolkit.BirthstonesTraditions` implementation across **Jewelry Workspace**, **Gemology Workspace**, **Tools Workspace**, **Universal Tool Finder** (`87` features + natural-language intents), **HelpRegistry** (`98` entries, `100%` feature coverage, `17` verified Practical Examples), and **In-App Testing Assistant** (`111` structured test cases across `14` categories) with direct cross-links to `GemstoneEncyclopedia`, `PearlLab`, `FancyDiamondLab`, `PreciousMetalsLab`, `JewelryDesignAtlas`, `JewelryHistory`, `Dictionary`, and `Calibrated Size & Weight`.
  - Bundle `assets/knowledge/birthstones_traditions.json` (`71,887 B`, 12th public dataset) + Private FTS4 `birthstones_traditions.sqlite` (`159,744 B`), add `BirthstonesTraditionsEngineTest.kt` + `test_birthstones_traditions.py`, and author `docs/RELEASE_1.0.0_RC4.md`.

## v1.0.0-rc3 English-Only Content & Interface Standardization · Build 44

- **English-Only Application Standardization:** Standardized all screens, datasets, Help Center guides, Onboarding, Practical Examples, Testing Assistant, Examination Workbench, and Universal Tool Finder in English (retaining 3 authentic historical hallmark notations `۷۵۰`, `足金`, `ФАБЕРЖЕ` inside English historical text).
- **Periods of Vintage & Estate Jewelry (`JewelryDesignAtlas*`, `build_jewelry_design_atlas_dataset.py`):** Removed Persian/English deck language selectors, translated all Persian educational details into accurate professional English, replaced generic `Slide N` headings with 10 descriptive historical sections preserving Farshid Roshanravan's authorship (`2011-03-06`), search, and History Atlas links, and regenerated both `jewelry_design_atlas.json` and Private `jewelry_design_atlas.sqlite`.
- **Clean User-Facing Interfaces:** Removed internal development, redistribution-clearance, excluded-photo, clean-room, internal `.sqlite` filename, and milestone-staging notices from normal UI screens while keeping scientific limitations and source attribution intact. Added automated English-only & clean-UI regression tests (`test_public_release_readiness.py`, `HelpAndTestingRegistryTest.kt`), `TC-UX-11` (`108` cases), `docs/ENGLISH_STANDARDIZATION_AUDIT_REPORT.md`, and `docs/RELEASE_1.0.0_RC3.md`.

## v1.0.0-rc2 Master Enhancement Release Candidate · Build 43

- **Dedicated Jewelry Workspace & 6-Workspace Adaptive Navigation (`JewelryWorkspaceScreen.kt`, `PinnedTools.kt`, `AtlasPreferences.kt`, `MainActivity.kt`, `ScienceIcons.kt`):**
  - Introduce **Jewelry** as the 6th primary workspace (`Discover`, `Explore`, `Identify`, `Gemology`, `Jewelry`, `Tools`) with compact portrait `NavigationBar` + adaptive landscape/tablet `NavigationRail` (`screenWidthDp >= 600`), 6 structured categories sharing canonical engines/saved state, independent `PinSurface.Jewelry` pins, and `ScienceGlyph.Ring`.
- **100% Tool-Specific Offline Help System & Guided Experience (`HelpRegistry.kt`, `HelpAndGuidanceScreens.kt`, `UniversalSearchScreen.kt`):**
  - Add KMP-ready `HelpRegistry` (`94` bespoke entries covering `83 / 83` registered features across `22` Help Center categories + `15` independently verified Practical Examples), non-destructive toolbar `?` Contextual Help overlay, 5-step First-Launch Onboarding, upgrade-only What's New, natural-language `"How do I ...?"` search integrated directly into `Universal Tool Finder`, and Settings **Help & Guidance** with non-destructive `Reset Hints`.
- **Official Links, Community & Voluntary Creator Support (`CreatorPortfolio.kt`, `AboutHubScreens.kt`, `BetaFeedbackScreen.kt`, `.github/FUNDING.yml`, `README.md`):**
  - Centralize official Telegram (`https://roshanravan.url.lol/mineralatlas`), GitHub (`https://github.com/roshanravan`), email (`roshanravan@gmail.com`), private repo visibility guardrail (`isRepositoryPublic = false`), and tasteful voluntary **Buy Me a Coffee** support (`https://ko-fi.com/roshanravan`) inside a reorganized 6-section About Hub (zero ads, pop-ups, payment SDKs, or supporter-only features).
- **In-App Testing Assistant & Testing Infrastructure (`TestingRegistry.kt`, `TestingAssistantStore.kt`, `TestingAssistantExporter.kt`, `TestingAssistantScreen.kt`):**
  - Add `107` structured manual test cases across `14` testing categories with direct tool launch, Pass/Fail/Partial/N/A persistence, regression re-testing flags, local screenshot notes, explicit device-info consent, privacy isolation, and offline **TXT / CSV / JSON / multi-page PDF** export via `FileProvider`.
- **Scientific Continuity, Documentation & Verification:** Run read-only Batch 3 library analysis (`+260` analyzed), generate machine-readable `help_coverage_inventory.json` & `testing_coverage_inventory.json`, author complete User Guide, Testing Guide, Master Checklist, Community Outreach & Release docs, and add `HelpAndTestingRegistryTest.kt`.

## v1.0.0 Stable Release Candidate · Build 42

- **Stable Release Candidate Packaging (`versionCode = 42`, `versionName = "1.0.0"`):**
  - Complete Android-first scientific platform integrating all `35` tools & laboratories (`81` registered Universal Tool Finder destinations), `62 / 62` Python verification tests, `136 / 136` JVM unit tests (**198 / 198** passed), `0`-error Android Lint, continuous signing certificate, and audited Standard / Community Beta / Private Scientific RC APKs in `.local/releases/v1.0.0-rc-build42/`. Added `docs/RELEASE_1.0.0_RC.md`.

## v0.9.5 Public Release Preparation · Build 41

- **Public Dataset, Routing & Offline Portability Audit (`test_public_release_readiness.py`, `PublicReleaseReadinessTest.kt`, `MainActivity.kt`, `InclusionPlotterStore.kt`):**
  - Add automated Public Release Readiness verification suite auditing all `11` public scientific JSON datasets, `creator/portfolio.json`, offline manifest rules, private-asset isolation, and `FeatureRegistry`/`Toolkit`/`ScienceGlyph` integrity (fixing 2 dangling `relatedFeatureIds`).
  - Add **Offline Backup & Data Portability** card in **Settings** supporting local JSON backup and restore of Examination Workbench Dossiers and Saved Inclusion Plots (`FileProvider`/`OpenDocument`, zero cloud/network), and add `docs/RELEASE_0.9.5.md`.

## v0.9.0 Unified Professional Examination Workbench & Library-Discovered Scientific Enhancements · Build 40

- **Unified Professional Examination Workbench (`ExaminationWorkbenchEngine/Store/Exporter/Screen/Panels.kt`):**
  - Add 6-tab offline multi-gemstone & multi-metal dossier environment supporting Trade Description Builder, linked Unified Inclusion Plots, textual observed purity stamps & signatures, construction/period assessment, component-level Condition/Damage/Repairs logs, user-supplied Provenance, local attachments, Cost & Value Worksheet (Markup vs. Gross Margin), printable multi-page PDF / Text / JSON Backup & Restore, and Universal Tool Finder integration (`81` registered features).
- **Library-Discovered Scientific Improvements (`ScientificEnhancementsEngine.kt`, `analyze_scientific_library.py`):**
  - Add Spectroscopy Unit & Raman Shift Converter (`nm`/`cm⁻¹`/`eV`/`THz` + 10 optical centers in `OpticsLab`), Fresnel Reflectance/Brewster Angle/Lapidary Minimum Pavilion Guide (`CriticalAngleTool`), Hydrostatic Water-Temperature (`15–30 °C`) & Heavy-Liquid Presets (`GravityTool`), Knoop Indentation Hardness (`MohsTool`), and Melee Diamond Sieve-Size quick reference (`ParcelTool`).
  - Deliver persistent 12-state scientific library coverage analyzer (`43,923` live files verified vs. `32,307` indexed / `29,704` unique), [CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md](docs/CONSOLIDATED_REPORT_v0.8.2_to_v0.8.5.md), [SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md](docs/SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md), [FEATURE_DISCOVERY_REPORT.md](docs/FEATURE_DISCOVERY_REPORT.md), and `docs/RELEASE_0.9.0.md`.

## v0.8.5 Visual Graph Overhaul & Unified Gemstone & Diamond Inclusion Plotter · Build 39

- **Interactive Knowledge Maps — Visual Graph Overhaul (`KnowledgeMapLayoutEngine.kt`, `KnowledgeMapScreen.kt`):**
  - Root-cause overhaul replacing tiny unlabeled pixel dots and upper-left clipping with density-independent `dp` **Radial Mind Map** & **Hierarchical Tree** layouts, automatic portrait/landscape centering & fit, crisp rounded labeled pills via `TextMeasurer`, 8 branch color families, smooth cubic Bézier edges, progressive collapse (`> 18` nodes) with `(+N)` descendant count badges, centroid pinch-to-zoom, Zoom `−`/`+`, Fit, Reset, Full-Screen mode, and Search & Jump to Node.
- **Unified Gemstone & Diamond Inclusion Plotter (`InclusionPlotterEngine.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`, `PlotterTemplatePicker.kt`, `InclusionPlotterScreen.kt`):**
  - Single shared plotting engine supporting **Diamond**, **Colored Gemstone**, and **Custom** modes, reusing `2,270` validated plotting-compatible vector diagrams (`392` strict 1-to-1 verified Crown+Pavilion pairs; `27` side-profile/unclassified views excluded) from `CutLibrary` (`assets/cuts/vectors.bin`) with zero artwork duplication, plus `14` built-in public outlines and local custom diagram import.
  - Added `"Use as Plotting Template"` button in `CutLibrary.kt`, *Diamond Plotter* launch in `DiamondGradingScreen.kt`, shared Tab 3 embedding in `ColoredStoneClarityScreen.kt`, move/resize/rotate/delete symbols, freehand/line/curve drawing, Undo/Redo, plot comparison, automatic zero-loss `v0.8.2` migration, `v0.9.0`-ready examination metadata, offline **PNG / SVG / printable PDF export + Android Share** (`FileProvider`, zero network permissions), and `docs/RELEASE_0.8.5.md`.

## v0.8.4 Jewelry Design, Styles, Settings & Manufacturing Atlas · Build 38

- **Jewelry Design, Styles, Settings & Manufacturing Atlas (`JewelryDesignAtlasEngine.kt`, `JewelryDesignAtlasStore.kt`, `JewelryDesignAtlasScreen.kt`, `build_jewelry_design_atlas_dataset.py`):**
  - Add `208` searchable illustrated profiles across Styles (`68`), Settings (`25` + side-by-side comparison), Metal Surface Finishes (`22`), Plating/Coatings (`18`), Chains (`21`), Clasps & Findings (`24`), Decorative & Manufacturing Techniques (`22`), and dedicated Enameling (`8`).
  - Add `10` interactive pinch-to-zoom/pan Jewelry Anatomy diagrams (`50` clickable hotspots linked to Gem & Mineral Dictionary), native bilingual EN/FA conversion of Farshid Roshanravan's original 2011 *Periods of Vintage and Estate Jewelry* presentation (`25` slides; unverified third-party photos excluded from redistributable APKs), and offline Professional Jewelry Description Builder (`JewelryDescriptionRecord` foundation for `v0.9.0`).
  - Bundle `assets/knowledge/jewelry_design_atlas.json` (`204,603 B`) + Private `jewelry_design_atlas.sqlite` (`499,712 B`), refresh `MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip` (`246,732 B`), expand Universal Tool Finder to **`73`** features, and add `docs/JEWELRY_DESIGN_ATLAS_ARCHITECTURE.md` & `docs/RELEASE_0.8.4.md`.

## v0.8.3 Precious Metals & Professional Jeweler's Laboratory · Build 37

- **Precious Metals & Professional Jeweler's Laboratory (`PreciousMetalsEngine.kt`, `PreciousMetalsStore.kt`, `PreciousMetalsLabScreen.kt`, `JewelerFormCalculators.kt`):**
  - Implement all **60** scientifically validated calculators across 7 categories (`15` Precious Metals, `7` Bracelets & Bangles, `8` Necklaces & Chains reusing `PearlEngine`, `5` Earrings, `8` Rings & Settings, `11` Manufacturing & Bench, `6` Plating & Faraday Electrochemistry) with live vector `Canvas` diagrams, Reset, Copy, and local offline calculation history.
  - Add searchable `31`-alloy Precious Metals Scientific Reference, `4` fineness systems (`Karat`, `Millesimal`, `Zolotnik`, `Loth`), compact `16`-entry numerical purity stamp guide (hallmark image databases intentionally out of scope per owner Master Plan), and XRF/acid/fire-assay testing limits.
  - Bundle `assets/knowledge/precious_metals_lab.json` (`55,329 B`) + Private `precious_metals_lab.sqlite` (`143,360 B`), stage `MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip`, expand Universal Tool Finder to **`64`** features, and add `docs/JEWELERS_LAB_ARCHITECTURE.md` & `docs/RELEASE_0.8.3.md`.

## v0.8.2 Colored Gemstone Clarity, Cutting Quality & Clean-Room Inclusion Plotting · Build 36

- **Colored Stone Clarity, Cutting Quality & Inclusion Plotter (`ColoredStoneClarityEngine.kt`, `ColoredStoneClarityStore.kt`, `ColoredStoneClarityScreen.kt`, `build_colored_stone_clarity_dataset.py`):**
  - Add KMP-ready GIA Type I/II/III colored gemstone clarity classification across `63` mapped gemstones (`VVS`/`VS`/`SI`/`I` expectations), interactive Colored Stone Cutting Quality Evaluator with live Compose `Canvas` face-up brilliance/windowing/extinction preview, and 100% clean-room Crown & Pavilion Interactive Inclusion Plotter (`8` stone outlines, `14` standard red/green plotting symbols, offline save/load/delete & copyable summary; zero GPL-2.0 code).
  - Bundle `app/src/main/assets/knowledge/colored_stone_clarity_plotting.json` (`8,854 B`) + Private `colored_stone_clarity_plotting.sqlite` (`61,440 B`, FTS4), wire into **Gemology**, **Tools**, and **Universal Tool Finder** (`56` features), and add `docs/RELEASE_0.8.2.md`.

## v0.8.1 Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types & Screening Expansion · Build 35

- **Diamond Grading & Screening Lab (`DiamondGradingEngine.kt`, `DiamondGradingStore.kt`, `DiamondGradingScreen.kt`, `build_diamond_grading_dataset.py`):**
  - Add KMP-ready GIA D–Z color (`23` grades / `5` groups), Clarity (`11` grades `FL–I3`, `5` factors, `14` characteristics), live trigonometric Round Brilliant cross-section proportions analyzer (`6` presets incl. Tolkowsky 1919 & historic OEC/OMC), `6` Diamond Types (`IaA–IIb`), `6` screening instrument classes, and interactive Natural vs. HPHT/CVD screening workflow.
  - Bundle `app/src/main/assets/knowledge/diamond_grading_screening.json` (`18,073 B`) + Private `diamond_grading_screening.sqlite` (`94,208 B`, FTS4), wire into **Gemology**, **Tools**, and **Universal Tool Finder** (`53` features), and add `docs/RELEASE_0.8.1.md`.

## v0.8.0 Absorption Spectrum Atlas, UV Fluorescence Atlas & Interactive Refractometer · Build 34

- **Spectroscopy, UV & Refractometer Lab (`OpticsLabEngine.kt`, `OpticsLabStore.kt`, `OpticsLabScreen.kt`, `build_optics_lab_dataset.py`):**
  - Add KMP-ready `400–700 nm` Absorption Spectrum Atlas (`30` verified spectra with Prism vs. Diffraction Compose `Canvas` spectroscope, wavelength search & side-by-side comparison), LWUV/SWUV Fluorescence Atlas (`32` diagnostic profiles with chalky/phosphorescence filters), and Interactive `1.30–1.81` Gemological Refractometer with polarizer, rotation optic-sign solver, birefringence calculation & live candidate matcher.
  - Bundle `app/src/main/assets/knowledge/optics_lab.json` (`48,013 B`) + Private `optics_lab.sqlite` (`139,264 B`, FTS4), wire into **Gemology**, **Tools**, and **Universal Tool Finder** (`50` features), and add `docs/RELEASE_0.8.0.md`.

## v0.7.8 Gemstone Origins & Optical Phenomena · Build 33

- **Gemstone Origins & Optical Phenomena (`OriginsPhenomenaEngine.kt`, `OriginsPhenomenaStore.kt`, `OriginsPhenomenaScreen.kt`, `build_origins_phenomena_dataset.py`):**
  - Add KMP-ready origins, provenance & optical phenomena workspace covering `36` classic & modern deposits, `4` curated geological/inclusion comparison presets, `14` optical phenomena with Compose `Canvas` physics diagrams, and an `8`-step *Power of Provenance* paperwork audit checklist.
  - Bundle `app/src/main/assets/knowledge/origins_phenomena.json` (`46,193 B`) + Private `origins_phenomena.sqlite` (`155,648 B`, FTS4), wire into **Gemology**, **Tools**, and **Universal Tool Finder** (`47` features), and add `docs/RELEASE_0.7.8.md`.

## v0.7.7 Treatments, Enhancement Codes, Natural, Synthetic & Simulants · Build 32

- **Treatments, Enhancement Codes & Separation Assistant (`TreatmentsSyntheticsEngine.kt`, `TreatmentsSyntheticsStore.kt`, `TreatmentsSyntheticsScreen.kt`, `build_treatments_synthetics_dataset.py`):**
  - Add KMP-ready AGTA/CIBJO/LMHC enhancement code decoder & disclosure builder (`18` codes), `6`-tier Emerald Clarity-Filler Triage (*2025 Dealer Guide*), and clue-based Natural vs. Synthetic/Simulant Separation Assistant (`14` growth/simulant profiles, `24` clues, zero invented percentages, mandatory advanced-lab referral triggers).
  - Bundle `app/src/main/assets/knowledge/treatments_synthetics.json` (`35,114 B`) + Private `treatments_synthetics.sqlite` (`147,456 B`, FTS4), wire into **Gemology**, **Tools**, and **Universal Tool Finder** (`45` features), and add `docs/RELEASE_0.7.7.md`.

## v0.7.6 Comprehensive Gemstone Encyclopedia & Comparison · Build 31

- **Comprehensive Gemstone Encyclopedia & Comparison (`GemstoneEncyclopediaEngine.kt`, `GemstoneEncyclopediaStore.kt`, `GemstoneEncyclopediaScreen.kt`, `build_gemstone_encyclopedia_dataset.py`):**
  - Add KMP-ready encyclopedia & diagnostic comparison engine covering `91` verified gemstone species, varieties & diagnostic benchmarks (`assets/knowledge/gemstone_encyclopedia.json` `208,966 B` + Private `gemstone_encyclopedia.sqlite` `413,696 B`, FTS4), incorporating Farshid Roshanravan's Ruby, Sapphire & Emerald field evaluation checklists.
  - Provide 3-tab Compose UI (**Encyclopedia** with RI/SG/DR/color/group filters, **Compare** up to 4 gems with automated RI/SG/optic/durability separation diagnostics & `7` look-alike presets, and **Care & Durability Advisor**).
  - Register `ref.gemstone_encyclopedia` & `ref.gemstone_comparison` in `FeatureRegistry` (`43` total features) with live monograph search and intent routing (`"compare ruby and spinel"`, `"ultrasonic safe gemstones"`), and add `docs/RELEASE_0.7.6.md`.

## v0.7.5 Gemstone Trade Color Terminology Atlas · Build 30

- **Gemstone Trade Color Terminology Atlas (`TradeColorEngine.kt`, `TradeColorStore.kt`, `TradeColorScreen.kt`, `build_trade_color_dataset.py`):**
  - Add KMP-ready pure Kotlin engine and 3-tab Compose workspace (**Trade Terms**, **Lab Criteria**, **Ethics & Rules**) covering `16` documented trade color terms (`Pigeon's Blood`, `Royal Blue`, `Cornflower Blue`, `Kashmir Blue`, `Padparadscha`, `Paraíba`, `Mandarin`, `Santa Maria`, `Jedi`, `Tsavorite`, `Imperial Jade`, `Imperial Topaz`, `Neon / Electric`, `Peacock`, `Muzo Green`, `Canary / Argyle Champagne & Cognac`) across all 8 required dimensions with strict no-RGB and no-origin-from-color guardrails.
  - Build redistribution-cleared `app/src/main/assets/knowledge/trade_color_terms.json` (`32,451 B`) and Private `trade_color_terms.sqlite` (`94,208 B`).
  - Wire directly into **Gemology**, **Tools**, **Universal Tool Finder** (`"Pigeon blood"` → direct term deep-link), **Knowledge Maps**, **ColorLab**, **Fancy Color Diamond Lab**, **Pearl Lab**, and **Dictionary**, and add `docs/RELEASE_0.7.5.md`.

## v0.7.4 Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer · Build 29

- **Jewelry Period Identification Assistant (`JewelryPeriodIdEngine.kt`, `JewelryPeriodIdScreen.kt`):**
  - Add KMP-ready evidence-based historical jewelry examination assistant supporting multi-component / composite assembly observations (`Overall`, `Mounting`, `Stones & Cuts`, `Findings`, `Repairs`), chronological anachronism detection, revival alerts, missing-evidence reporting, and copyable summaries (**zero invented probability percentages**).
- **Interactive Knowledge Map Explorer (`KnowledgeMapEngine.kt`, `KnowledgeMapStore.kt`, `KnowledgeMapScreen.kt`, `build_knowledge_maps_dataset.py`):**
  - Convert all **12** verified original Mermaid mind maps & timelines (`748` nodes, `61` canonical links) authored by Farshid Roshanravan into redistribution-cleared `app/src/main/assets/knowledge/knowledge_maps.json` (`274,143 B`) and Private `knowledge_maps.sqlite` (`237,568 B`).
  - Provide zoomable/pannable **Visual Graph** (`Canvas`) + collapsible **Tree & Outline** views, in-map search, offline bookmarks, lineage breadcrumbs, and direct canonical links into MineralAtlas tools.
  - Wire both tools and all `748` knowledge map nodes into **Discover**, **Gemology**, **Tools**, and **Universal Tool Finder** (preserving 5 bottom navigation tabs) and add `docs/RELEASE_0.7.4.md`.

## v0.7.3 Jewelry History Atlas & Historical Diamond Cut Evolution · Build 28

- **Jewelry History Atlas (`JewelryHistoryEngine.kt`, `JewelryHistoryStore.kt`, `JewelryHistoryScreen.kt`):**
  - Add KMP-ready history engine and 4-tab Compose workspace (**Timeline**, **Browse & Filter**, **Compare**, **Cuts & Houses**) covering `42` documented historical periods (`31` Western eras, artistic movements & revival styles + `11` parallel global traditions: Persia/Iran, South Asia/Mughal, Ottoman, Imperial China, Japan, Korea, Pre-Columbian Americas, Africa, Russian Imperial, Iberian & Colonial, Native American Southwest), Mourning & Sentimental track, `10`-stage Historical Diamond Cut Evolution linked to `CutLibrary`, and `14` Important Jewelry Houses.
  - Wire into **Discover**, **Gemology**, **Tools**, and **Universal Tool Finder** (`FeatureRegistry` + `"Jewelry from the 1920s"` direct Art Deco intent routing) while preserving all 5 bottom navigation tabs.
  - Build redistribution-cleared `app/src/main/assets/knowledge/jewelry_history.json` (`114,360 B`) and Private `.local/private-v02/laboratories/jewelry_history.sqlite` (`274,432 B`) via `tools/science/build_jewelry_history_dataset.py`.
  - Update Telegram Beta wording for single community Releases topic manual upload workflow and add `docs/RELEASE_0.7.3.md`.

## v0.7.2 Universal Tool Finder, Laboratory Integration & Community Beta Infrastructure · Build 27

- **Universal Tool Finder & Centralized Feature Registry (`UniversalSearchEngine.kt`, `UniversalSearchStore.kt`, `UniversalSearchScreen.kt`):**
  - Add KMP-ready pure Kotlin `FeatureRegistry` (`34` implemented tools, labs, subtools, references, publications & Beta Feedback with strict `isImplemented` and edition-availability gating) and offline `UniversalSearchEngine` supporting natural-language intent detection (`"8x6 oval sapphire"`, `"How many pearls in a necklace"`, `"Calculate sapphire weight"`, `"Identify a blue stone"`, `"Fancy Vivid Pink"`, `"Old Mine"`, `"Calculate density"`, `"Convert ring size"`), diacritic folding, abbreviations, professional terminology, and bounded Damerau-Levenshtein typo tolerance.
  - Upgrade global Atlas Search into one unified `UniversalSearchScreen` with consistent access bars across **Discover**, **Gemology**, and **Tools** (5 bottom tabs preserved), adding Recent Searches (clearable), Frequently Used Tools, Pinned Tools, Quick Intent Suggestions, 7 Category Filter Chips, Result-Type Badges, direct subtool deep-linking, and Related Tools chips.
- **Fancy Color Diamond & Pearl Laboratory Integration & Bug Fixes:**
  - Wire direct `subtool:*` and prefilled query deep-linking into `FancyDiamondLabScreen`, `PearlLabScreen`, `WeightWorkflow` (`CalibratedSizeAndWeightScreen`, `ProfessionalWeightTool`), and `IdentificationScreen`, plus cross-lab links to ColorLab, CutLibrary, and Unit Converter.
  - Enable `BuildConfig.EDITION_CHANNEL` (`private` / `standard` / `community-beta` with hard Gradle guard forbidding `privateAssets` in Community Beta), fix stale fallback version string in `CreatorPortfolio.kt`, and update About Hub `VersionHistory` through `v0.7.2`.
- **Beta Testing & Feedback UI + Telegram Community Beta Distribution Infrastructure:**
  - Add offline `BetaFeedbackScreen.kt` (Settings, About Hub & Universal Tool Finder) distinguishing Technical Bug (`[BUG]`), Scientific Inaccuracy (`[SCIENCE]`), Usability Issue (`[UX]`), and Feature Suggestion (`[FEATURE]`), with Edition/Redistribution notice, copy/email (`roshanravan@gmail.com`), and optional external Telegram link (zero `INTERNET` permission).
  - Add `tools/release/prepare_release_package.py`, `telegram_publish.py` (env-var credentials only, safe dry-run default, hard private/EPS/network-permission blocker), `test_release_tools.py`, `docs/TELEGRAM_BETA_DISTRIBUTION.md`, `docs/BETA_FEEDBACK_TRIAGE.md`, and `docs/RELEASE_0.7.2.md`.
- **Concurrent Preparatory Expansion Databases (`tools/science/build_expansion_databases.py`, `test_expansion_databases.py`):**
  - Build and verify preparatory SQLite databases under `.local/expansion-staging-v073/` (`knowledge_maps.sqlite` `12` maps / `748` nodes, `jewelry_history.sqlite` `39` Western & global periods / `107` traits / `8` houses, `trade_color_terms.sqlite` `13` terms) ready for `v0.7.3`–`v0.7.5` without bloating Build 27 APKs.

## v0.7.1 Pearl Laboratory (Closed Beta) · Build 26

- **Pearl Laboratory (`PearlEngine.kt`, `PearlStore.kt`, `PearlLabScreen.kt`):**
  - Add KMP-ready pure Kotlin Pearl Laboratory engine (`PearlEngine.kt`, zero Android imports), SQLite/SharedPreferences adapter (`PearlStore.kt`) with clean Standard Edition public core fallback, and interactive 5-tab Material 3 Compose workspace (**Examine & Build**, **Color & Shapes**, **Weight & Strand**, **Compare**, **Encyclopedia & ID**) wired into **Gemology**, **Tools**, Pinned Tools, **Gem & Mineral Dictionary**, and global **Atlas Search**.
  - Implement **Pearl Examination & Seven Value Factors** supporting Individual, Pair, Parcel, and Strand formats, `"Unknown"` / `"Not examined"` / `"Not applicable"` states, both **Classic 2011** and **GIA Summer 2025 5-Tier Nacre** classification scales side by side, structured **Inventory / Examination / Appraisal** Description Builder (never automatically claiming Natural origin or Untreated status without explicit laboratory verification), and offline Save/Edit/Copy/Delete persistence.
  - Implement **Pearl Color Laboratory** (tappable 19-hue GIA pearl wheel [10 Warm + 9 Cool] + 3 Neutrals + 3 Near-Neutrals + layered Bodycolor/Overtone/Orient illustrative orb preview) and **Pearl Shapes & Measurements** (all 7 official GIA shapes + 6 documented modifiers/forms [`Circled`, `Keshi`, `Coin`, `Blister`, `Mabe`, `Stick / Biwa`] with interactive Canvas measurement diagrams).
  - Implement **Pearl Weight Estimator** (shape-specific geometry, adjustable SG presets, `g` / `ct` / `pearl grains` / `momme` / `kan`, forward & reverse solvers, individual & parcel, explicit Estimated vs. Measured distinction) and **Professional Strand Calculator** (uniform & graduated strands, 3 forward/reverse solve modes, knot spacing, clasp length, multi-strand 1–5, metric/imperial units, total weight estimate, CIBJO Clause 4.1.6 uniform rounding-down guidance, and interactive graphical Canvas strand preview).
  - Implement **Side-by-Side Pearl Quality Comparison** across all 7 GIA Value Factors (strictly zero invented composite numeric quality score) and **Pearl Encyclopedia & Identification** covering **15** searchable mollusk species (adding Pipi, Quahog, Pen Shell, Giant Clam alongside Akoya, South Sea, Tahitian, Freshwater, Biwa, Sea of Cortez, Mabe, Gulf/Basra, Abalone, Conch, Melo), X-radiography, micro-CT, SSEF phase-contrast/darkfield imaging, treatments, imitations, CIBJO 2020/2021 Special Care `(SC)` disclosure, Dictionary-linked terminology, and research reference tables.
- **Enriched `pearls.sqlite` (Schema v3, Private Scientific Edition only):**
  - Upgrade `tools/science/build_laboratories_db.py` & `test_laboratories_db.py` to build schema-v3 `pearls.sqlite` (`294,912` bytes: `7` sources, `25` pearl hues, `34` value factors, `15` mollusk species, `13` pearl shapes, `9` overtones, `9` treatments/testing records, `8` strand standards, `14` terminology entries, `2` studies / `10` series, `127` FTS4 references) packaged alongside `diamonds.sqlite` (`331,776` bytes) exclusively in Private Build 26 while Standard Build 26 ships cleanly with `0` private assets.
- **Documentation & Governance:**
  - Add `docs/RELEASE_0.7.1.md` and update `ROADMAP.md`, `docs/GEMOLOGY_ROADMAP.md`, `docs/LABORATORIES_ARCHITECTURE.md`, `docs/CLOSED_BETA_TESTING_GUIDE.md`, `STATUS.md`, `AGENTS.md`, and `docs/AGENT_HANDOFF.md` while preserving `v0.7.0` Build 25 and all earlier checkpoints untouched.

## v0.7.0 Fancy Color Diamond Laboratory (Closed Beta) · Build 25

- **Fancy Color Diamond Laboratory (`FancyDiamondEngine.kt`, `FancyDiamondStore.kt`, `FancyDiamondLabScreen.kt`):**
  - Add KMP-ready pure Kotlin Fancy Color Diamond engine (`FancyDiamondEngine.kt`) and interactive 4-tab laboratory workspace (**Hue & Builder**, **Compare**, **Science & Types**, **Studies & Icons**) integrated into **Gemology**, **Tools**, Pinned Tools, **Diamond Shapes & Cuts**, and global **Atlas Search**.
  - Implement interactive 27-hue GIA clockwise color wheel + 5 special non-hue categories (`Pink`, `Brown`, `Gray`, `White`, `Black`), hue-specific GIA Fancy-grade rules, low-saturation consolidation guidance, GIA Description Builder (with `"Unknown / Not examined"`, mounted diamond grade ranges, and offline saved notebook), strictly separated GIA vs. Gemewizard Shorthand Interpreter (`slpP`, `stpR`, `GY/YG`), and Side-by-Side Color Comparison with 5 published presets (*Hope vs. Blue Heart*, *Blue Heart vs. Heart of Eternity*, *Yellow vs. Blue Grade Space*, *Argyle vs. Golconda Pink*, *Classic vs. Reverse Chameleon*).
  - Add searchable laboratory references for **13** causes of color, **6** diamond types (`IaA–IIb`), **7** origin & treatment screening guides (educational only — no automatic RGB grading or origin inference), **10** historical & commercial terminology guides (`Argyle C1–C7` Champagne/Cognac, `Canary`, `Cape`, `Chameleon`, etc.), interactive published G&G study bar charts (**Blue `n=462`**, **Pink `n=1,490`/`972`**, **Yellow `n=24,668`/`17,152`/`10,399`**, **Chameleon `n=39`**), and **18** notable historic colored diamond profiles with favorites and cut/compare links.
- **Permanent Scientific Resource Library Index (`tools/science/index_scientific_library.py`, `test_scientific_library_index.py`, `docs/SCIENTIFIC_RESOURCE_INDEX.md`):**
  - Add reusable read-only library indexer across authorized backup roots (`D:\BACKUP\E-Books\GIA` & `D:\BACKUP\E-Books\Gemology`) building `.local/scientific-resources/scientific_library_index.sqlite` (`32,307` files, `29,704` canonical, `2,603` exact SHA-256 duplicates, `24` multi-label categories, FTS4 search, persistent checkpoints) for shared Codex & Antigravity reuse.
- **Deterministic Laboratory Database Pipeline (`tools/science/build_laboratories_db.py`, `test_laboratories_db.py`):**
  - Build enriched `diamonds.sqlite` (`331,776` bytes, `12` sources including 2009–2025 peer-reviewed *Gems & Gemology* monographs, `6` studies / `74` series rows, `22` notable diamonds including Winston Red 2025 & Gaillou 2010 Wittelsbach-Graff, `112` FTS4 references) strictly inside `.local/private-v02/laboratories/` (Private Scientific Edition only; Standard Edition uses clean public core with zero private extracts) and concurrently prepare verified `pearls.sqlite` (`208,896` bytes, `7` sources including CIBJO 2020/2021, GIA Summer 2025 5-Tier Nacre Update alongside 2011 classic terms, and SSEF 2017 X-ray imaging, `96` FTS4 references) for `v0.7.1`.
- **Confirmed Contact Email & Roadmap Revision:**
  - Enable owner-confirmed creator contact email `roshanravan@gmail.com` (`ProjectContactConfig.confirmedEmail`) while preserving the legacy About Hub and Branded Startup splash screen unchanged.
  - Revise `ROADMAP.md` and `docs/GEMOLOGY_ROADMAP.md` for `v0.7.0`–`v0.7.2` while preserving all previously approved deferred commitments (`v0.7.3`–`v1.0.0`), and add `docs/LABORATORIES_ARCHITECTURE.md` and `docs/RELEASE_0.7.0.md`.

## v0.6.1 Professional Calibrated Gemstone Reference & Interface Refinement (Closed Beta) · Build 24

- **Identification Interface Refinement (Build 24):**
  - Remove `Catalog coverage` from the Identification interface across **Quick**, **Gemology**, and **Mineralogy** modes; relocate offline dataset and diagnostic property coverage summaries to **About MineralAtlas → Scientific Database Information** (`15` About Hub sections).
  - Reorganize **Gemology** mode into the 7-section examination workflow (**Visual observations** first and expanded by default for new users, **Optical properties** second, **Physical properties**, **Spectroscopic properties**, **Fluorescence**, **Microscopic observations**, **Crystallographic properties**) preserving all `21` diagnostic properties, existing saved sessions, remembered section states, and distinct **Quick** and **Mineralogy** mode workflows.
- **Diamond Artwork Preservation & Classification Correction (Build 23):**
  - Preserve `100%` of all `2,297` individual WMF diamond drawings (`2,301 − 4` excluded composite EPS reference sheets) with unchanged original facet geometry and stable asset IDs, while restoring verified **Old Mine Cut** (`9` drawings in `Old Cuts/Mine/`) and `19` additional verified historical cutting styles (`164` drawings total in **Antique & Historic**, including Old European `26`, Transitional `23`, Antique Cushion `6`, Rose `39`, Double Rose `1`, Single `6`, Swiss `3`, Table `6`, Mazarin `3`, Peruzzi `3`, Lisbon `3`, Pendeloque `3`, Antique Marquise `3`, Early Brilliant `9`, 20th-Century `3`, English Round `9`, Half Brilliant `2`, French `3`, Carré `3`; Point Cut transparently documented as absent from individual WMF archive).
  - Separate verified `cuttingStyle` (`1,414`) from outline shape, shared template geometry (`25`), and unresolved catalog/patent drawings (`858`), replacing misleading outline-family variation totals (`154`, `529`, `212`, `245`, `72`) with exact cutting-style variation counts (`Old Mine Cut variations (9)`, `Old European Cut variations (26)`, `Transitional Cut variations (23)`, `Round Brilliant variations (103)`, `Oval Brilliant variations (132)`, `Princess Cut (Square) variations (73)`, `Emerald Cut variations (62)`) alongside explicit outline-family links (`Explore related round cuts (585)`).
  - Add 5 browsing categories (**All Cuts**, **Common Cuts** [`27` curated individual drawings], **Antique & Historic**, **Specialty Cuts**, **Favorites**), unrestricted **global search across all 2,297 drawings** from any tab, and non-conflating historical search aliases (`OMC`, `OEC`, `Transitional`, `Antique Cushion`, `Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, partial `"old"`).
- Redesign **Calibrated Size & Weight** into a 3-mode professional reference (**Common Sizes**, **Published Tables**, **Compare Gems**) backed by an independently compiled factual catalog (`app/src/main/assets/calibrated/calibrated_catalog.json`: `38` gemstones, `23` species, `10` outline shapes, `18` cutting styles, `4` strictly separated cutting types, `133` commercial sizes, `1,301` gemstone-specific records, `87` transparently flagged reference conflicts, documented supplier tolerances, and `553` preserved historical Miller 1988 appraisal rows in Private Scientific Edition).
- Add natural-language dimension search, custom matching tolerances, vector shape icons, two-mode gemstone comparison (Published Commercial vs. Scientific Calculated via shared `WeightEstimator.kt`), direct transfers into Forward/Cabochon Weight, Reverse Weight, and enhanced **Melee & Parcel** (single, matched pair, multi-group total, and parcel-weight-to-stone-count estimation).
- Exclude all four composite EPS reference sheets (*Plate I*, *Plate II*, *Technical Chart 1*, *Technical Chart 2*) and derived EPS cells from all app assets, search, favorites, categories, and counts while preserving original EPS files in `.local/cut-artwork-v060/originals/`, and remove unnecessary technical UI labels (`WMF`, `EPS`, `lossless vector rendering`, `Other cuts`, raw filenames).
- Replace visible `"Source: <title>"` attribution lines globally with an unobtrusive contextual `ⓘ` information icon opening a compact offline **Reference Information** dialog preserving all 12 internal provenance fields; retain **Scientific Acknowledgments** and **Licenses & Copyright** in About.
- Refine screen titles (`Calibrated Size & Weight`, `Ring Size Converter`, `Diamond Shapes & Cuts`), singular/plural counts, conditional pagination, roadmap (`v0.6.1` recorded, deferred modules shifted to `v0.6.2–v0.6.4`), and documentation (`docs/CALIBRATED_GEMSTONE_RESEARCH.md`, `docs/CUT_GRAPHICS_MANIFEST.md`, `docs/RELEASE_0.6.1.md`, `docs/CLOSED_BETA_TESTING_GUIDE.md`).

## v0.6.0 Professional Gemology Core (Closed Beta) · Build 21

- Establish official MineralAtlas project identity (`Mineralogy · Gemology · Science`), creator attribution (**Farshid Roshanravan**, Owner of Rayan Gems Inc., New York, USA), heritage (`Originally Pocket Minerals — Established 2009 · Reimagined 2026`), and tagline (`Bridging gemological science, professional experience and technological innovation.`) while preserving the approved crystal-cluster emblem and application ID.
- Add theme-aware **Branded Startup** screen (deep navy Dark / pure black AMOLED / Light, non-blocking `1.35s` auto-fade, tap to skip, no creator photo on regular launches) and one-time skippable **First-Launch Welcome** screen shown exclusively on fresh installs (upgrading users from Builds 1–20 automatically skip forced onboarding).
- Replace the flat About page with a structured **About Hub** and 14 dedicated screens (`About MineralAtlas`, `About the Creator` with EXIF-stripped waist-up portrait + tappable full-size pinch-to-zoom photograph + approved biography/expertise/DDC+WFDB memberships, `Research & Publications` with `15` strictly public GitHub publications and offline search/filtering, `Educational Mind Maps` with `11` verified interactive Mermaid maps/timelines, `Software & Technology Projects`, `Project History`, `Mission & Philosophy`, `Contact & Support` + `Scientific Corrections & Contributions` with centralized `ProjectContactConfig.confirmedEmail = null`, `Open-Source Project`, `Scientific Acknowledgments`, `Licenses & Copyright`, `Privacy & Offline Architecture`, and `Version History`).
- Add Closed Beta readiness: dynamic `PackageManager` version/build (`0.6.0`, Build `21`), `Closed Beta` & edition labels, voluntary non-sensitive `"Copy version & device info"` and `"Copy bug report template"` utilities (zero analytics/telemetry/network permission), complete [docs/CLOSED_BETA_TESTING_GUIDE.md](docs/CLOSED_BETA_TESTING_GUIDE.md), and post-`v1.0.0` KMP/CMP cross-platform strategy documentation in [AGENTS.md](AGENTS.md) and [ROADMAP.md](ROADMAP.md).
- Expand verification to `68` Kotlin JVM tests + `27` Python tests (`95` total), updated on-device `IdentificationVerification`, fresh-install & Build 20 → Build 21 upgrade emulator tests, 15 multi-theme screenshots, and updated fresh-install handling in `android_dictionary_acceptance.py`.

## v0.6.0 Professional Gemology Core · Build 20

- Replace all dedicated expandable `"Sources & References"` sections across MineralAtlas with a single compact, unobtrusive source attribution line (`Source: <Clean Title> ⓘ` for a single publication; `Sources (N) ⓘ` for multiple distinct publications) backed by a compact offline **Source Information** bibliographic dialog (author/institution, publisher, edition, year, page/chart references, applicability notes, and internal provenance).
- Remove repeated inline bibliographic citations from Calibrated Size rows, Ring Size cards, Reverse/Forward Weight SG headers, ColorLab absorption bullets, Optical Spectrum rows, SG matches, Identification match explanations, and Foundation reference cards while preserving complete internal provenance and license attributions.
- Replace raw non-table-% WMF technical filenames in `CutLibrary` display headers with clean shape, subgroup, view, and variation labels while keeping all original archive filenames and asset IDs searchable and accessible inside the `ⓘ` Source Information dialog.

## v0.6.0 Professional Gemology Core · Build 19

- Add conservative, geometrically verified diamond table-percentage extraction (`810` Crown/Combined drawings across 12 verified series in `build_cut_artwork.py`), leaving catalog/patent/sequential IDs and `Pavilion`/`Unknown` views unannotated; add table-% display, range filters, sorting, search, and side-by-side table-% variation comparison in `CutLibrary`.
- Reorganize `CutLibrary` into **Common Shapes** (prioritizing `50` individual 300-DPI transparent multi-view cells extracted cleanly from `DiamondSketchShapes` Parts 1 & 2, with `20` primary common shapes linked to matching technical WMF variations) and **Advanced Archive** (`2,301` unique WMF+EPS archive drawings), preserving all existing IDs, favorites, and full EPS sheets in one shared manifest.
- Extract 100% lossless vector polylines and pen styles for all `2,297` WMF files into `assets/cuts/vectors.bin` (`MAV1`, `2.88 MB`) and render both thumbnails and pinch-to-zoom/pan views natively on Compose `Canvas` with **Monochrome**, **Professional blue**, and **Bright cyan** styles, **Fine / Standard / Bold** line thickness presets, theme-appropriate defaults, **Original** restore option, and persisted `cut_artwork_prefs`.
- Implement shared `SourceAttribution.kt` presentation standard across Mineral Profiles, Gem Property Atlas, Advanced Identification, Dictionary, Hue/Tone/Saturation, Diamond Shapes & Cutting Styles, Forward/Reverse/Cabochon/Calibrated Weight, Ring Size, SG, and Optical references—replacing raw filenames, extensions, `PDF p.`, and internal IDs with clean human-readable publication titles and consistent expandable **Sources & References** sections.
- Expand automated verification to `61` Kotlin JVM tests + `27` Python tests (`88` total) and Build 19 emulator instrumentation, upgrade persistence, and before/after visual checks.

## v0.6.0 Professional Gemology Core · Build 18

- Resolve evidence-backed diamond cut artwork anomalies (`build_cut_artwork.py --manifest-only`): classify 4 multi-cut EPS sheets (`Reference sheets (EPS)` / `Combined`), 3 `Bead/Both` paired drawings (`Combined`), and 34 multi-source duplicates into verified shape families (`25 Round`, `6 Cushion`, `3 Shield`), reducing `Unknown` views from 31 → 24, `Multiple source groups` from 34 → 0, and `Unclassified EPS` from 4 → 0 without re-converting any WebP assets.
- Upgrade `CutLibrary` browsing with a default primary-shape-first **Grouped** view (26 source groups), sibling-view navigation inside the detail dialog, white rounded image frames for AMOLED/dark/light legibility, and `FlowRow` shape-labeled `CutReferenceLink` controls in `CalibratedWeightTool`.
- Enrich shared gemstone weight estimator materials from the local private Gem Property Atlas (`enrichEstimatorGemsFromAtlas`), increasing sourced SG coverage from 43 → 117 of 138 entries in private builds while keeping standard builds asset-free; add mode descriptions, cabochon-only toggle propagation, unverified-cut labels, and up to 4 pinned reverse material comparisons.
- Filter low-value `Pleochroism = none`-only noise records from `ColorLab` (243 clean local contexts), add `Common gemstones (31)` quick filter and clear section separation, remove the permanent top link on `Identify`, add color/streak swatches to `Identify` chips, and add an IMA CNMNC local bibliographic citation for `type locality` (`DictionaryStore` v9 → 100.0% verified coverage, 0 incomplete definitions).
- Add worked-example calculator tests, active laboratory diagnostic scoring tests, SG enrichment/cut-grouping/color-filter JVM tests, and anomaly-classification Python tests (59 Kotlin + 25 Python = 84 tests).

## v0.6.0 Professional Gemology Core · Build 17

- Consolidate forward estimation, reverse dimensions, and calibrated lookup under `WeightWorkflow`, expanding Reverse Weight to solve overall dimensions (`L × W × D`) or individual missing axes with target-weight and dimension locks, editable L:W ratio and depth percentage, reset proportions, profile corrections, diamond-safe SG handling, and forward-consistency verification.
- Restore independently created outline measurement schematics (Length/Diameter, Width, and Total Depth axes without invented facet geometry) in the weight calculators and fix a duplicate `Notes:` line in copied weight summaries.
- Expand Hue, Tone and Saturation with an optional searchable library of 252 locally sourced gemstone color contexts (integrating GIA Charts A & B, GIA Lab Manual absorption/pleochroism/fluorescence observations, and Foundation UV–Vis studies) while keeping the general color reference independent.
- Integrate the local diamond cut artwork pipeline (`build_cut_artwork.py`, `render_cut_metafiles.ps1`) and manifest-backed `CutLibrary` with thumbnails, zoom, favorites, shape/style/available-view filters, relevance-gated cross-links, and clean UTF-8 typography; update `docs/CUT_GRAPHICS_MANIFEST.md`.
- Add mode-specific Identification headings/actions, persisted section states (`identify_sections`), per-section criteria counts, normalized property dictionary links, About version `0.6.0`, and cooperative `docs/AGENT_HANDOFF.md`.

## v0.5.4 Professional Gemology Laboratory

- Add Quick, Gemology and Mineralogy modes, compact evidence views, conditional gemstone varieties and independent pinned tools.
- Add shared cabochon, appraisal, reverse weight, parcel, critical angle and ring-size workflows.
- Add an illustrative hue, tone and saturation reference and a reusable cut graphics manifest.

## v0.5.1 Advanced Gemstone Identification

- Use source-scoped observations from the private GIA manual, GIA charts and Gemmo.eu in the existing matcher.
- Show supporting and conflicting readings, local citations, follow-up observations and Atlas links.
- Pin the Atlas material column, add removable filters and share measured ranges with Identify and the SG calculator.

## v0.5.0 dictionary keyword verification · Build 14

- Add an offline Android dictionary verification pipeline and standard-build regression baseline.
- Add missing foundational scientific terminology and reviewed local references.
- Correct similar-spelling search for mineral profiles and aliases with stable IDs.

## v0.5.0 dictionary scientific presentation · Build 13

- Replace the online source action with expandable offline bibliographic references and retain Copy, Share and Bookmark.
- Read structured scientific properties directly from the existing mineral catalog and cite scoped GIA chart values separately.
- Distinguish direct name, related-term and definition matches. Give Bort and Carbonado their own entries and preserve historical search names.

## v0.5.0 private mineral dictionary integration

- Add a private, provenance-labeled search projection covering all 4,144 mineral profiles and 949 legacy names.
- Preserve existing dictionary definitions and links, add interior-fragment fallback and advance Android version code to 12.


## v0.5.0 dictionary acceptance correction

- Bump Android version code to 11 and migrate the dictionary reference index without modifying user stores.
- Add 95 independently worded fundamental terms and a real-world Android dictionary acceptance suite.


## Dictionary production architecture

- Use disk-backed SQLite FTS for paged search results and load details on demand.
- Add 118 independently worded chemical element facts from the existing distributable periodic-table data.
- Checkpoint private PDF extraction, cross-edition staging decisions and tentative relationships. Keep scale fixtures and research sources out of releases.


## Dictionary v0.3 work for the next full candidate

- Add reviewed terms, edition-specific citations, distinct meanings, status filtering and bookmarks. Add spelling tolerance and indexed matching.
- Keep all v0.3 original materials, raw candidate records and appendix captions outside artifacts and Git.


## Dictionary work for the next full candidate

- Replace the glossary presentation with a compact offline dictionary, ranked search, alphabet and category filters, and curated source and profile links.
- Keep the historical staging archive and raw text outside APKs and Git.


## v0.5.0 corrected candidate

- Add the offline private GIA Charts A and B Gem Property Atlas with searchable cards and configurable tables, numerical and categorical filters, source attribution, and links into existing profiles and Identify.
- Keep all 127 chart rows scoped to the private projection. Keep restricted data outside Git and the standard APK.
- Remove experimental Gemology routes from production navigation, preserve stable tools, and adopt the owner-approved scope and schedule.
- Advance Android version code to 10 for in-place installation over the previous candidate.

## 0.5.0 — Gemology Foundation

- Revise the release candidate after physical-device feedback. Add a dedicated Gemology tab, Discover shortcut for Collection, adaptive lab cards and original scientific icons.
- Add scoped published band overlays, precise wavelength entry, separate absorbance and transmission simulations, faceted color comparison and precise diamond controls.

- Complete the Gemology workspace with Atlas search, source-aware evidence and cross-links to existing profiles, laboratory tools and calculators.
- Add the first versioned Foundation reference snapshot and a deterministic SQLite builder with a validated Android projection.
- Add diamond proportion comparison deltas. Preserve legacy IDs, databases, user records and APK signing compatibility.

## 0.4.1

- Expand gemstone weight estimation with a searchable SG registry, visual cut picker, interactive measurement profiles and local calculation history.
- Add sourced SG ranges, round diameter pairs, bead and pearl geometry, formula and source details, and estimate sharing.
- Preserve the v0.4.0 database, identification engine, user data and signing configuration.

## 0.4.0

- Add an offline Tools suite with five calculators, optical lookup, mineral comparison and five scientific reference screens.
- Reuse the accepted identification engine. Add result thumbnails, separate evidence counts, clearer Strict wording and comparison links.
- Add independently sourced specific-gravity and gemstone-cut references and element data with scopes and attribution.
- Preserve the v0.3.1 update path, preferences, sessions, historical values and original catalog revision.

## 0.3.1

- Classify identification by weighted agreement and comparable coverage. Keep low-evidence candidates available in their own results view.
- Match measured points within tolerance against independent RI slots and distinguish partial overlap for observed ranges.
- Add individually sourced crystal-system classifications and measured, sample-scoped birefringence. Preserve historical values and database revision 1.
- Keep Find Matching Minerals visible, support clearing individual criteria, and open scientific explanations from a compact responsive grid.
- Standardize formula presentation across encyclopedia and identification cards.

## 0.3.0

- Add offline Quick and Advanced identification, optional criteria and measurement tolerances, Strict and Flexible matching, and explainable candidate results.
- Add locally saved identification sessions and profile and favorite actions from results.
- Document supported source properties, catalog coverage and known limitations.

## 0.2.1

- Separate name and variety matches from contextual matches and show explanations in list and grid modes.
- Start new searches at the first result and retain the scroll position when returning from a profile.
- Use branded photo placeholders and fit photographs to the viewing area while retaining pinch, double-tap and panning gestures.
- Apply emerald and teal to non-dynamic controls, retain black AMOLED surfaces, and tighten card and profile spacing.
- Keep the mineral name in the profile toolbar, add a scientific Identify icon, and clarify historical variety links.
- Display refractive indices by their source field keys and document unresolved scientific mappings and nomenclature.

## 0.2.0

- The creator reported all 24 manual checks passed on a physical Android device.

- Added offline alphabetical browsing, ranked search, autocomplete, typo tolerance and labels for contextual matches.
- Added expandable mineral profiles, linked legacy varieties and an original-resolution private gallery with zoom and panning.
- Added mineral of the day, featured specimens, favorites, recently viewed records, search history, list and grid layouts, and appearance settings.
- Added MineralAtlas crystal-cluster adaptive, round, legacy and themed assets, a branded splash, a recent-apps icon and a notification silhouette.
- Added signed standard APK and private-asset exclusion checks in CI.

## 0.1.0

- Established the read-only legacy audit and versioned scientific SQLite migration.
- Added an Android Material 3 shell with five destinations and system theme support.
- Added private offline search and WebP thumbnails.
- Added synthetic migration tests, a search query unit test and a CI workflow for tests, lint and debug artifacts.
- Added accessible thumbnail descriptions and explicit backup exclusions for Android 8–11. Lint reports zero errors and seven dependency update advisories.
- Reconciled all 34 missing photo references with mineral names in a private local report. Recovered a partial review image from one of nine damaged JPEGs and verified the original file hashes.
- Verified offline startup, all five destinations, and light and dark themes on an API 36 emulator for both debug variants. The private variant also passed database loading, prefix search and thumbnail rendering checks.
