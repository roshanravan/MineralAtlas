# MineralAtlas

**Mineralogy · Gemology · Science**

*Bridging gemological science, professional experience and technological innovation.*

MineralAtlas is an independent, 100% offline-first scientific reference and professional workstation for Android (API 26+). Founded and created by **Farshid Roshanravan** (*Gemologist · Appraiser · Author · Independent Developer* — Owner of Rayan Gems Inc., New York, USA — *"Jewelry by Profession, Geek by Passion."*), MineralAtlas is the modern evolution of **Pocket Minerals** (*Established 2009 · Reimagined 2026*).

- **Current Milestone:** `v1.0.0` (Build 47) — Physical Acceptance Corrections & Final Release Preparation: Application-Wide Responsive UI Overhaul (`85%–150%` font scales), Opt-In Live Diamond Price Provider Connectivity & Compact Dealer Layout, Inclusion Plotter Diamond-First Default & Compact Header, and Production Signing Procedure
- **Offline-First Privacy Guarantee:** 100% offline scientific core with zero telemetry, zero ads, zero paywalls, and zero cloud lock-in. Optional HTTPS-only networking (`INTERNET` / `ACCESS_NETWORK_STATE`, `usesCleartextTraffic="false"`) is strictly scoped to user-initiated/opt-in Update Checks (OFF by default) and optional authorized Diamond Pricing.
- **Official Community (Telegram):** [Join MineralAtlas Community](https://roshanravan.url.lol/mineralatlas)
- **Creator & Publications:** [github.com/roshanravan](https://github.com/roshanravan) · `roshanravan@gmail.com`
- **Optional Voluntary Support:** MineralAtlas is completely free and developed independently. If you find it useful, you may optionally [Buy Me a Coffee on Ko-fi](https://ko-fi.com/roshanravan) (strictly voluntary; unlocks zero exclusive features).

## Six Purpose-Built Workspaces

1. **Discover** — Universal Tool Finder (natural-language intent, typo tolerance, `"How do I ...?"` help search), Collection/Favorites, recently viewed minerals, and curated highlights.
2. **Explore** — Offline Mineral Encyclopedia with crystallographic, chemical, and property filtering plus Molar Mass, Mohs/Knoop, Periodic Table, and Crystal Systems.
3. **Identify** — Quick, Gemology, and Mineralogy diagnostic identification engine with Strict/Flexible matching and cross-tool RI/SG handoffs.
4. **Gemology** — Fancy Color Diamond Lab (27-hue wheel), Diamond D–Z/Clarity/Proportions/LGD Screening, **Professional Diamond Price Calculator** (exact BigDecimal bidirectional solver, 19 shapes, Price Matrix, Memory & SAF CSV import), Pearl Lab (7 Value Factors, 19-hue wheel, weight & strands), Optics/Spectra/UV/Refractometer/Raman Lab, 91-Gemstone Encyclopedia & 4-stone Comparison, Treatments/Synthetics, Origins/Phenomena, Trade Color Terminology, Colored Stone Clarity, Unified Inclusion Plotter (verified Round Brilliant None-Culet & Cushion Brilliant defaults, dual side-by-side Crown+Pavilion canvas, 446 pairs, PNG/SVG/PDF), and Gem & Mineral Dictionary.
5. **Jewelry** — Dedicated 6-category workspace uniting Precious Metals & Metallurgy (31 alloys), 60 validated Jeweler's Calculators with Kitco external market price references & shared USD/ozt conversion bar, Jewelry Design/Settings/Finishes/Chains/Clasps/Enameling/Anatomy Atlas (208 profiles + 10 zoomable diagrams + *Periods of Vintage & Estate Jewelry*), Jewelry History (42 global/Western eras, 14 houses), **Birthstones, Anniversaries & Gemstone Traditions** (modern/traditional/regional birthstones, 31 wedding anniversaries, zodiac/seasonal/Navaratna/weekday traditions, folklore & interactive Gift Finders), Period Identification Assistant, 12 overhauled Interactive Knowledge Maps (748 nodes), and Unified Professional Examination Workbench (multi-stone/metal dossiers, condition, provenance, cost worksheet & PDF/JSON export).
6. **Tools** — Complete grouped catalog of all 40 calculators, laboratories, references, the 22-category Offline Help Center (`18` verified Practical Examples), and the 14-category In-App Testing Assistant (`120` structured cases).

## Key Documentation

- [Release Notes v1.0.0 (Build 47)](docs/RELEASE_1.0.0.md) · [Production Release Procedure](docs/PRODUCTION_RELEASE_PROCEDURE.md) · [Release Notes v1.0.0-rc4 (Build 45)](docs/RELEASE_1.0.0_RC4.md) · [English-Only Audit Report](docs/ENGLISH_STANDARDIZATION_AUDIT_REPORT.md) · [Release Readiness Report](docs/RELEASE_READINESS_REPORT.md)
- [MineralAtlas User Guide](docs/MINERALATLAS_USER_GUIDE.md) · [Help System Architecture](docs/HELP_SYSTEM_ARCHITECTURE.md) · [Help Coverage Report](docs/HELP_COVERAGE_REPORT.md)
- [Jewelry Workspace Architecture](docs/JEWELRY_WORKSPACE_ARCHITECTURE.md) · [Professional Workbench Architecture](docs/PROFESSIONAL_WORKBENCH_ARCHITECTURE.md)
- [Physical-Device Testing Guide](docs/PHYSICAL_DEVICE_TESTING_GUIDE.md) · [Master Testing Checklist (120 Cases)](docs/MASTER_TESTING_CHECKLIST.md) · [Feature Test Coverage Report](docs/FEATURE_TEST_COVERAGE_REPORT.md)
- [Consolidated Feature Inventory](docs/CONSOLIDATED_FEATURE_INVENTORY.md) · [Scientific Validation Report](docs/SCIENTIFIC_VALIDATION_REPORT.md) · [Scientific Extraction Status](docs/SCIENTIFIC_EXTRACTION_STATUS.md)
- [Community Outreach & Distribution Notes](docs/COMMUNITY_OUTREACH.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md)
- [Roadmap](ROADMAP.md) · [Gemology Roadmap](docs/GEMOLOGY_ROADMAP.md) · [Status](STATUS.md) · [Changelog](CHANGELOG.md) · [Privacy](PRIVACY.md) · [License](LICENSE)

## Build and Automated Verification

Use JDK 17, Android SDK Platform 36, Build Tools 35.0.0, Python 3.13, and the Gradle wrapper:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon --max-workers=2
python -m unittest discover -s tools/science -v
```

### Three-Edition APK Build Discipline

1. **Standard Edition (public/asset-free):** `.\gradlew.bat :app:clean :app:assembleDebug`
2. **Community Beta Edition (redistribution-cleared, zero private assets):** `.\gradlew.bat :app:clean :app:assembleDebug -PeditionChannel=community-beta`
3. **Private Scientific Edition (owner local only, never redistributed):** `.\gradlew.bat :app:clean :app:assembleDebug -PprivateAssets=.local/private-v02`

Always keep private scientific archives strictly under `.local/` (gitignored) and never commit or redistribute private assets.
