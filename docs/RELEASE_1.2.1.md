# MineralAtlas v1.2.1 (Build 55) — Mineralogy Navigation, Responsive Layout Fix, Bidirectional Gemstone–Mineral Links & Dynamic Featured Specimens

**Release Date:** December 2026  
**Version:** `v1.2.1` (`versionCode = 55`)  
**Edition:** **MineralAtlas Full Edition** *(Single Official Public Edition)*  
**Package ID:** `com.roshanravan.mineralatlas`  
**Minimum Android:** Android 8.0 (API 26) · Target SDK 36  
**APK Asset:** `MineralAtlas-v1.2.1-full.apk` (`183,418,379` bytes / `174.92 MiB`)  
**APK SHA-256:** `2aa5adc28ba04f43e7152c6134cd64cb00b07cc7778907c654cc4ee2745324d2`  
**Signing Certificate SHA-256:**  
`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

---

## Highlights

### 1. Root-Cause Responsive Layout Fix (`AdaptiveHeaderActionRow` & Mineralogy)
- Resolved the Explore/Mineralogy responsive layout defect where result counts (`"9 results"`, `"4,144 results"`) wrapped character-by-character and overlapped the `List` / `Grid` controls with excess vertical whitespace.
- Fixed the underlying Jetpack Compose width constraint (`LocalInsideInlineHeaderAction` + `TextMeasurer` width verification + testable `shouldUseInlineHeaderAction(...)`) across all `36` header-action call sites so titles and action chips stay cleanly inline on wide displays and stack naturally on narrow phones, split layouts, and elevated accessibility font scales (`85%–150%` + Android system scaling).

### 2. Mineralogy Navigation & Streamlined 5-Tab Bottom Bar
- Renamed user-facing **Explore** to **Mineralogy** (*Mineral Encyclopedia*) across screen titles, global search, settings (`Mineralogy layout`), Help Center, Onboarding, What's New, and Testing Assistant.
- Streamlined primary bottom navigation and landscape/tablet `NavigationRail` to **5 evenly distributed workspaces**: **Discover**, **Identify**, **Gemology**, **Jewelry**, and **Tools**.
- Made **Mineralogy** (`ref.mineralogy`) accessible and pinnable from **Discover**, **Unified Global Search**, **Gemology**, **related Gemstone Profiles**, and **Favorites / Collection** while keeping your four approved default homepage Pinned Tools unchanged.

### 3. Scientifically Verified Bidirectional Gemstone ↔ Mineral Relationships
- Audited all **91** Gemstone Profiles against all **4,144** Mineral Encyclopedia records in `science.sqlite` with **100% exact canonical species matching (`72 / 72` verified, `0` missing/ambiguous)**:
  - **`81` mapped gemstone profiles** classified accurately across `MineralSpecies`, `GemstoneVariety`, `Mineraloid` (*Opal*), `SolidSolutionSeries` (*Tourmaline*, *Garnet*, *Nephrite*, *Peridot*, *Moonstone*, *Sunstone*, *Apatite*, *Scapolite*, *Axinite*, *Serpentine*), and `MineralAggregate` (*Lapis Lazuli*, *Gem Silica*, *Aventurine Quartz*).
  - **`10` organic, natural-glass, and synthetic profiles** (*Amber*, *Coral*, *Pearl*, *Whitby Jet*, *Ammolite*, *Moldavite*, *Obsidian*, *Synthetic Moissanite*, *Cubic Zirconia*, *Synthetic Emerald*) intentionally kept without forced mineral links.
- Added non-redundant Gemstone Profile subtitles (eliminating `"Corundum (Corundum)"`), direct **`[View Mineral Profile: <Mineral>]`** buttons (plus secondary series/aggregate chips), and **Related Gemstone Profiles** cards on Mineral Profiles.

### 4. Unified Global Search Enhancements
- Verified complete offline indexing across all `4,144` minerals, `949` alternate names/varieties, chemical formulas, `91` Gemstone Profiles, `4,410` Gem & Mineral Dictionary entries, and `90` registered features.
- Added dedicated **Gemstone Profiles** and **Mineralogy** filter tabs and bidirectional cross-discovery (searching `Ruby` surfaces `Corundum`; searching `Corundum` surfaces `Ruby` and `Sapphire`) while ranking direct name matches above secondary classification matches.

### 5. Discover Page — Dynamic Featured Specimens & Removal of Mineral of the Day
- Removed the static **Mineral of the Day** card and redundant daily selection logic from Discover to reclaim screen space without removing any underlying mineral records or photographs.
- Upgraded **Featured Specimens** to select `4` unique random minerals on every fresh cold launch across the entire eligible catalog (**`1,633` verified-photo minerals** with locally bundled readable `.webp`/`.jpg` specimen photographs — strictly excluding missing images, broken references, and placeholders).
- Added a persistent offline rolling history (`16` IDs) minimizing repetition across consecutive cold launches while keeping the active session's selection completely stable across tab switches, Discover revisits, and orientation changes.

---

## Verification Summary
- **Python Scientific Test Suite:** `70 / 70` passing.
- **Kotlin / JVM Unit Tests:** `192 / 192` passing across `42` test suites (including `MineralogyAndRelationshipsTest`, `ResponsiveAndHomePinsTest`, `HelpAndTestingRegistryTest`, `DiamondRecutEngineTest`, `InclusionPlotterEngineTest`, `V100ReleaseFeaturesTest`, `Build47AcceptanceTest`, `PublicReleaseReadinessTest`).
- **Total Automated Tests:** **262 / 262 passed**, **0 Android Lint errors**, **0 Kotlin compiler warnings**.
- **Database Integrity:** `4,144` minerals, `949` alternate names, `3,370` localities, `1,642` photo records (`1,633` verified readable bundled specimen photos), and `91` gemstone profiles — zero records deleted or mutated.
- **Production APK Verification:** Verified via `apksigner --verbose --print-certs` (permanent RSA-4096 fingerprint match), `aapt dump badging/permissions/xmltree` (`com.roshanravan.mineralatlas`, `versionCode=55`, `versionName=1.2.1`, `usesCleartextTraffic=false`, zero unexpected permissions), ZIP integrity (`testzip`), `7,899` bundled Full Edition offline assets, and post-publication public GitHub download SHA-256 + certificate + update-checker verification.

---

## Full Edition Single-Release Policy & Upgrade Path
- MineralAtlas publishes **only the Full Edition** (`MineralAtlas-v1.2.1-full.apk`, `com.roshanravan.mineralatlas`) signed with the permanent RSA-4096 production key.
- **In-Place Upgrade:** Install `MineralAtlas-v1.2.1-full.apk` directly over `v1.0.0`, `v1.0.1`, `v1.1.0`, or `v1.2.0`; all local preferences, price lists, credentials, Memory entries, favorites, pins, dossiers, and saved inclusion plots are preserved automatically.
- **Obtainium Filter Regex:** `MineralAtlas-.*-full\.apk$`
