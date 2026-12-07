# MineralAtlas — Feature Test Coverage Report

**Version:** `v1.0.0-rc2` (Build 43) · **Machine-Readable Inventory:** `docs/testing_coverage_inventory.json`

## 1. Coverage Metrics

- **Total Structured Manual Test Cases (`TestingRegistry`):** `107`
- **Testing Categories Covered:** `14 / 14` (100%)
- **Priority Breakdown:** `P0 Critical = 55` · `P1 High = 43` · `P2 Standard = 9`
- **New or Modified in Build 43 (`v1.0.0-rc2`):** `28` cases
- **Distinct Feature/Workspace IDs Directly Exercised:** `70`

## 2. Category Breakdown

| Code | Category | Total Cases | P0 | P1 | P2 |
|---|---|---:|---:|---:|---:|
| `INST` | 1. Install, Startup, Onboarding & What's New | 8 | 7 | 1 | 0 |
| `NAV` | 2. 6 Workspaces, Search & Help System | 8 | 6 | 2 | 0 |
| `MIN` | 3. Mineral Encyclopedia, Profiles & Formula | 7 | 2 | 4 | 1 |
| `GEM` | 4. Gemstone Encyclopedia, Trade Terms & Origins | 7 | 4 | 2 | 1 |
| `ID` | 5. Identification Engine (Quick/Gem/Mineral) | 7 | 2 | 4 | 1 |
| `OPT` | 6. Optical Labs (Refractometer, Spectra, UV, Raman) | 7 | 3 | 3 | 1 |
| `WGT` | 7. Weight, Cabochon, Reverse, Calibrated & Parcel | 7 | 2 | 5 | 0 |
| `DIA` | 8. Diamond D–Z, Clarity, Proportions, LGD & FCD | 8 | 5 | 2 | 1 |
| `PRL` | 9. Pearl Lab (7VF, Color, Weight & Strands) | 7 | 3 | 3 | 1 |
| `PLT` | 10. Unified Inclusion Plotter & Exports | 8 | 5 | 2 | 1 |
| `MTL` | 11. Jewelry Workspace & 60 Jeweler's Calculators | 8 | 5 | 3 | 0 |
| `DES` | 12. Design, Settings, Anatomy, History & Maps | 8 | 2 | 5 | 1 |
| `WBK` | 13. Professional Examination Workbench | 7 | 3 | 3 | 1 |
| `UX` | 14. Backup, Privacy, Links, Themes & Accessibility | 10 | 6 | 4 | 0 |

## 3. Verification Layer Honesty Matrix

| Verification Layer | Scope | Current Status |
|---|---|---|
| **Python Automated Pipeline & Integrity Suite** | Public datasets, manifest offline checks, `.github/FUNDING.yml`, JSON coverage inventories | Verified locally & in GitHub Actions CI |
| **Android JVM Unit Test Suite (`:app:testDebugUnitTest`)** | Engines, formulas, 100% Help coverage, 105-case TestingRegistry, privacy exporters, routing | Verified locally & in GitHub Actions CI |
| **Android Lint (`:app:lintDebug`)** | Static analysis, accessibility, resource & manifest checks | Verified locally (0 errors) |
| **Cloud KVM Emulator UI Smoke Test (`dictionary-search`)** | Fresh-install Skip → 6-tab NavigationBar → Gemology → Dictionary search & tap | Verified in GitHub Actions API 35 emulator |
| **Physical Android Device Acceptance Testing** | Real touch ergonomics, pinch-zoom, PDF/PNG/SVG external viewers, Airplane Mode, 3 editions | **Pending owner & beta tester execution via In-App Testing Assistant** |
