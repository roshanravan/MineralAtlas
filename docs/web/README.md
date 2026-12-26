# MineralAtlas Web (Standalone Offline PWA)

Completely isolated, zero-build, 100% client-side Web/PWA companion to **MineralAtlas Android (`v1.8.2` Build 64)**, served at:

`https://roshanravan.omg.lol/MineralAtlas/web/`

## Architecture

- **Zero backend, zero build tools, zero npm dependencies:** Pure semantic HTML5, CSS custom properties (4-mode WearCast theme system: `System`, `Light`, `Dark`, `AMOLED`), and native ES Modules (`<script type="module">`).
- **Strictly isolated from Android:** Lives entirely under `docs/web/`. Does not touch `app/` or Gradle build files.
- **Zero partial stubs:** All **99** MineralAtlas tools (excluding Diamond Price Calculator, which is intentionally omitted on Web) are registered in `docs/web/js/tools-registry.js`:
  - **42 Complete Full-Parity Web Tools (`androidOnly: false`):** Advanced Spectroscopy Companion (7 modalities, Gate C11), Treatments & Enhancement Codes (18 codes + Disclosure Builder + Emerald Filler Triage), Natural vs. Synthetic & Simulant Separation (14 processes), Gemstone Origins & Provenance Atlas (36 deposits + Provenance Audit), Optical Phenomena Atlas (14 diagrams), Gemstone Trade Color Terminology Atlas (16 terms), Birthstones, Anniversaries & Gemstone Traditions Hub, Interactive Birthstone Finder, Interactive Wedding Anniversary Finder, Interactive Jewelry Gift Finder, Absorption Spectrum Atlas (30 spectra), UV Fluorescence Atlas (32 profiles), Interactive Gemological Refractometer (91 gems), Diamond Color (D–Z) & Clarity Reference, Diamond Proportions & Cut Geometry Analyzer, Diamond Types & LGD Screening Workflow, Opal Laboratory (ASTM D1535 N1–N9), Trade Disclosure & Misnomer Checker (FTC 16 CFR Part 23), Colored Stone Clarity Types (Type I/II/III, 63 gems), Colored Stone Cutting Quality Evaluator, Precious Metals & Alloy Calculators (15 modes), Bracelet & Bangle Calculators (7 modes), Necklace & Chain Calculators (8 modes), Earring Calculators & Matching Assistant (5 modes), Ring & Setting Calculators (8 modes), Manufacturing & Bench Jeweler Calculators (11 modes), Plating & Surface Treatment Calculators (6 modes), Precious Metals Metallurgy & Purity Reference (31 alloys), Gemstone Weight Estimator, Cabochon Weight Estimator, Reverse Weight Calculator, Perceptual ColorLab, Melee & Parcel Calculator, Specific Gravity Calculator (Hydrostatic), Birefringence Calculator, Critical Angle Calculator, Scientific Unit Converter, Spectroscopy Unit & Raman Shift Converter, Molar Mass Calculator, Pearl Weight Estimator, Pearl Strand Calculator, and Mohs & Knoop Hardness Reference.
  - **57 Android-Only Gated Tools (`androidOnly: true`):** Render a dedicated "Only available in Android version" card explaining the exact offline-archive, encrypted-SQLite/AndroidKeyStore, or native engine dependency with direct links to the Android release.
- **Exact scientific parity:** Formulas, constants, diagrams, catalogs, and validation rules are ported read-only from `AdvancedSpectroscopyEngine.kt`, `TreatmentsSyntheticsEngine.kt`, `OriginsPhenomenaEngine.kt`, `TradeColorEngine.kt`, `BirthstonesTraditionsEngine.kt`, `OpticsLabEngine.kt`, `DiamondGradingEngine.kt`, `OpalLabEngine.kt`, `TradeDisclosureEngine.kt`, `ColoredStoneClarityEngine.kt`, `ProfessionalValidation.kt`, `PreciousMetalsEngine.kt`, `JewelerFormCalculators.kt`, `WeightEstimator.kt`, `WeightDiagrams.kt`, `GemCalculations.kt`, `ProfessionalWeightScreen.kt`, `ProfessionalScientificTools.kt`, `ScientificEnhancementsEngine.kt`, `GemColorEngine.kt`, `GemNomenclatureValidator.kt`, `ColorVisualizerEngine.kt`, `FormulaChemistry.kt`, `PearlEngine.kt`, and `ToolkitReferences.kt`.
- **Offline-first PWA:** `manifest.webmanifest` + `sw.js` (`mineralatlas-web-v1.8.2-p9`) precaching every shell, engine, and tool asset, with top-bar **Universal Search** (`/` or `Ctrl+K` / `Cmd+K` across all 99 tools) and a `localStorage`-persisted 6-role **Workbench Selector** (`Jewelry Dealer` default).

## How to Port an Android-Only Tool to Web

1. Create a pure-JS calculation engine in `docs/web/js/engines/<tool>-engine.js` (zero DOM calls).
2. Create a complete UI module in `docs/web/js/tools/<tool>.js` exporting `mount(container, ctx)`.
3. In `docs/web/js/tools-registry.js`, update that tool's entry: set `androidOnly: false`, remove `androidReason`, and add `load: () => import('./tools/<tool>.js')`.
4. Add the new file paths to `PRECACHE_URLS` in `docs/web/sw.js` and bump `CACHE_NAME`.

## Publishing to `https://roshanravan.omg.lol/MineralAtlas/web/`

`docs/illustrated/website/build.py` copies `docs/web/` into `site-output/web/`, and `.github/workflows/docs-website.yml` deploys automatically whenever `docs/web/**` is pushed to `main`.
