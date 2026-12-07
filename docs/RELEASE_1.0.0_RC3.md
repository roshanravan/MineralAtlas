# MineralAtlas `v1.0.0-rc3` (Build 44) — Release Notes

**Release Date:** 2026-12-07 · **Package:** `com.roshanravan.mineralatlas` · **Min Android:** API 26 (Android 8.0+) · **Target SDK:** 36

## Highlights

### 1. English-Only Content & Interface Standardization
- Standardized **English** as MineralAtlas's sole supported application language across all 6 workspaces, 38 tools/laboratories, 11 public scientific datasets, Help Center, Onboarding, Practical Examples, Testing Assistant, Examination Workbench, and Universal Tool Finder.
- Removed non-English language tabs and bilingual navigation controls while preserving authentic international scientific terms, proper names, and historical hallmark notations (`۷۵۰`, `足金`, `ФАБЕРЖЕ`) in their proper English scholarly context.
- Architecture remains cleanly modular and ready for future authorized multilingual support without introducing additional languages now.

### 2. Native "Periods of Vintage & Estate Jewelry" Reference
- Refactored Farshid Roshanravan's original 2011 educational guide from a raw bilingual slide deck into a clean native English reference titled **`Periods of Vintage & Estate Jewelry`** (`Jewelry Design Atlas → Vintage & Estate` tab).
- Translated all Persian educational details faithfully into scholarly English (zero lost educational facts), replaced generic `Slide 1`–`Slide 25` labels with **10 descriptive historical sections** (*Overview*, *Georgian*, *Early Victorian — Romantic*, *Mid-Victorian — Grand*, *Late Victorian — Aesthetic*, *Arts and Crafts*, *Art Nouveau*, *Edwardian*, *Art Deco*, *Retro*), preserved authorship (`Farshid Roshanravan`) and creation date (`2011-03-06`), and retained offline search plus direct **History Atlas** cross-links.

### 3. Removal of Internal Development Notices from User-Facing UI
- Scrubbed internal development, redistribution-clearance, excluded-photograph, `"Clean-Room"`, `.sqlite` filename, and internal milestone/staging labels (`v0.6.1`, `v0.8.2`, `v0.9.0 Ready`) from normal user-facing screens while preserving all legitimate scientific limitations, accuracy warnings, and source attributions.
- Added automated Python & JVM regression guardrails (`test_english_only_standardization_and_zero_internal_dev_notices`, `englishOnlyStandardizationAndCleanUserFacingGuidance`) plus manual physical-device test case `TC-UX-11` (`108` total cases).
- Full audit documented in [ENGLISH_STANDARDIZATION_AUDIT_REPORT.md](ENGLISH_STANDARDIZATION_AUDIT_REPORT.md).

## Audited APK Artifacts (`.local/releases/v1.0.0-rc3-build44/`)
- `MineralAtlas-v1.0.0-rc3-build44-standard.apk` — `15,620,669 B` (`14.90 MB`) · SHA-256 `1fa4bb176c6b075365c70017bded1e9a83a7a946875bfe2089da1abd8afbac4e` · `NetPerm=0` · `EPS=0` · `Priv=False`
- `MineralAtlas-v1.0.0-rc3-build44-community-beta.apk` — `15,620,669 B` (`14.90 MB`) · SHA-256 `b24ff6d87ff164a05615948f5a0871fc7282c30a7760bebfd4f31ce7d0fe3125` · `NetPerm=0` · `EPS=0` · `Priv=False`
- `MineralAtlas-v1.0.0-rc3-build44-private-scientific.apk` — `186,798,467 B` (`178.14 MB`) · SHA-256 `78ee7bb3f55baddae99fa8560a1ce0fdc3c75c895a6fda11ba8602fd09b7efa3` · `NetPerm=0` · `EPS=0` · `Priv=True` *(Owner local only — never redistribute)*
- **Continuous Signing Certificate SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`apksigner verify` PASS)
- **Automated Verification:** `64 / 64` Python + `144 / 144` JVM (**208 / 208** passed), `:app:lintDebug` (`0` errors).
