# MineralAtlas v0.7.2 — Universal Tool Finder, Laboratory Integration & Community Beta Infrastructure (Build 27)

- **Version:** `0.7.2` (`versionCode = 27`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously while preserving v0.7.0 Build 25 and v0.7.1 Build 26 untouched as recoverable checkpoints
- **Branch:** `ag/universal-finder-v072` (stacked on verified v0.7.1 Build 26 head `ce48aa2` on `ag/pearl-lab-v071`, leaving Draft PRs #21–#25 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (100% continuous with Builds 1–26 for in-place upgrade)

---

## 1. Key Deliverables in v0.7.2 Build 27

### 1.1 Universal Tool Finder & Centralized Feature Registry (`UniversalSearchEngine.kt`, `UniversalSearchStore.kt`, `UniversalSearchScreen.kt`)
- **KMP-Ready Pure Kotlin Engine (`UniversalSearchEngine.kt`, zero Android imports):**
  - Centralized declarative **`FeatureRegistry`** registering `34` implemented tools, laboratories, laboratory subtools, identification modes, scientific references, publications, and Beta Feedback — with an explicit `isImplemented == true` and `EditionAvailability` guardrail ensuring unimplemented future tools are **never** surfaced as operational.
  - **Offline Natural-Language Intent Matching:** Resolves practical queries directly to the target tool, subtool tab, and prefilled parameter without internet or cloud AI:
    - `"8x6 oval sapphire"` → **Calibrated Size & Weight** (prefilled query)
    - `"How many pearls in a necklace"` → **Pearl Laboratory → Strand Calculator** (`subtool:strand`)
    - `"Calculate sapphire weight"` → **Gemstone Weight Estimator** (prefilled `Sapphire` & sourced SG)
    - `"Convert ring size"` → **Ring Size Converter**
    - `"Identify a blue stone"` → **Gemstone Identification (Gemology Mode)** (prefilled `Color = Blue`)
    - `"Fancy Vivid Pink"` → **Fancy Color Diamond Laboratory** (selected hue `Pink` & grade `Fancy Vivid`)
    - `"Fancy slpP"` → **GIA & Gemewizard Shorthand Interpreter** (`subtool:interpreter` in Gemewizard mode)
    - `"Old Mine"` / `"OMC"` → **Diamond Shapes & Cuts** (prefilled `"Old Mine"`)
    - `"Calculate density"` / `"SG"` → **Specific Gravity Calculator**
    - Honest implemented fallbacks for upcoming roadmap domains (`"Pigeon blood"`, `"What does 750 mean"`, `"Jewelry from the 1920s"`) routing to implemented publications, dictionary entries, and historical cuts.
  - **Typo Tolerance & Deterministic Multi-Tier Ranking:** Bounded Damerau-Levenshtein edit distance (`≤ 1` for length `4–6`, `≤ 2` for length `≥ 7`), diacritic folding (`Paraíba → paraiba`), synonym/abbreviation/professional-term matching, and capped local launch-frequency tie-breaking.
- **Unified Interface Across Discover, Gemology & Tools (`UniversalSearchScreen.kt`):**
  - Replaces ad-hoc `FoundationSearch` with one shared engine and consistent `UniversalSearchBarTrigger` across **Discover**, **Gemology**, and **Tools** (preserving the 5 bottom navigation tabs).
  - Features **Recent Searches** (with one-tap Clear History), **Frequently Used Tools**, **Pinned Tools**, **Quick Intent Suggestions**, **7 Category Filter Chips**, **Result-Type Badges**, direct subtool navigation, and clickable **Related Tools** chips.

### 1.2 Fancy Color Diamond & Pearl Laboratory Integration, Deep-Linking & Bug Fixes
- Wired direct `subtool:*` deep-links and natural-language prefill into `FancyDiamondLabScreen.kt` (Explorer, Builder, Gemewizard Interpreter, Compare, Science & Types, Studies & Icons), `PearlLabScreen.kt` (Examine, Color & Shapes, Weight Estimator, Strand Calculator, Compare, Species, X-Ray ID & Treatments, Terminology), `WeightWorkflow` / `CalibratedSizeAndWeightScreen` / `ProfessionalWeightTool`, and `IdentificationScreen`.
- Added cross-laboratory navigation links (`onOpenColorLab`, `onOpenUnitConverter`, `onOpenCutLibrary`).
- Fixed stale fallback version string in `CreatorPortfolio.kt` (`BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE` + `BuildConfig.EDITION_CHANNEL` distinguishing Private Scientific, Standard, and Community Beta editions) and updated About Hub `VersionHistory` (`v0.1.0` → `v0.7.2`).

### 1.3 Beta Testing & Feedback UI, Community Beta Edition & Telegram Release Infrastructure
- **In-App Beta Testing & Feedback (`BetaFeedbackScreen.kt`):** Accessible from **Settings → Beta Testing & Feedback**, **About Hub**, and **Universal Tool Finder**. Composes offline structured reports distinguishing **Technical Bug (`[BUG]`)**, **Scientific Inaccuracy (`[SCIENCE]`)**, **Usability Issue (`[UX]`)**, and **Feature Suggestion (`[FEATURE]`)**, displaying an explicit Edition & Redistribution notice, one-tap **Copy Report**, **Email Creator (`roshanravan@gmail.com`)**, and graceful **Telegram Community Beta Channel** integration (`ProjectContactConfig.telegramChannelUrl = null` until confirmed; external tap only; **zero `INTERNET` permission**).
- **Community Beta Edition (`app/build.gradle.kts`):** Hard Gradle configuration guard (`require(editionChannel != "community-beta")` if `privateAssets` is set) guaranteeing Community Beta APKs can never bundle restricted private assets.
- **Secure Release & Telegram Automation (`tools/release/`):** Added `prepare_release_package.py`, `telegram_publish.py` (env-var credentials only, dry-run by default, hard-blocks private/EPS/network APKs), `test_release_tools.py`, [TELEGRAM_BETA_DISTRIBUTION.md](TELEGRAM_BETA_DISTRIBUTION.md), and [BETA_FEEDBACK_TRIAGE.md](BETA_FEEDBACK_TRIAGE.md).

### 1.4 Concurrent Preparatory Scientific & Historical Databases for `v0.7.3`–`v0.7.5`
Built and integrity-verified under `.local/expansion-staging-v073/` via `tools/science/build_expansion_databases.py` (staged locally, NOT bundled in Build 27 APKs):
- **`knowledge_maps.sqlite` (`237,568 B`):** `12` owner Mermaid maps/timelines (`11` `mindmap` + `1` `gantt`), `748` hierarchical nodes, `61` canonical MineralAtlas cross-links, FTS4 indexed.
- **`jewelry_history.sqlite` (`118,784 B`):** `39` chronological Western periods, artistic movements, revival movements & 11 parallel global traditions from `jewelry-history-timeline`, `107` normalized traits, `8` factual historical houses, FTS4 indexed.
- **`trade_color_terms.sqlite` (`86,016 B`):** `13` documented trade color terms across all 8 required dimensions (commercial, scientific, historical, GIA/SSEF/Gübelin/GRS/AGL/LMHC/CIBJO criteria, geographic associations, origin limitations, treatments), FTS4 indexed.

---

## 2. Build 27 Verification, Asset Isolation & Local Release Package

- **Python Unit Tests (`tools/science` + `tools/release`):** **`42 / 42` passed** (`39` science + `3` release).
- **Android JVM Unit Tests (`testDebugUnitTest`):** **`89 / 89` passed** (`0` failures, `0` errors; includes `UniversalSearchEngineTest` `4 / 4` and updated `CreatorPortfolioTest`).
- **Combined Automated Suite:** **`131 / 131` passed**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.
- **Local Release Package:** `.local/releases/v0.7.2-build27/` (`internal-owner-only/`, `community-beta-cleared/`, `SHA256SUMS.txt`, `RELEASE_MANIFEST.json`, `asset_isolation_report.json`, `telegram_announcement.md`) — `telegram_publish.py` dry-run **PASSED** (`redistribution_cleared = true`, `sent = false`).

| Build 27 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets & Isolation | Redistribution Cleared |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.2-build27-universal-finder-private-debug.apk` | `183,785,466` | `fe01595b87f61d30c42b29a8dd89cdd59155fab0b6fb470ecb2b72110ed6aea4` | `7,873` (`diamonds.sqlite = 331,776 B`, `pearls.sqlite = 294,912 B`, `science.sqlite = 13,664,256 B`, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.2-build27-universal-finder-debug.apk` *(byte-identical to `app-debug.apk`)* | `13,165,708` | `70825633a731124a7dff8acdbcf0a2f857a0255ac431ea5bc1cfab55c90870c0` | `4` approved public assets only (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.2-build27-community-beta-debug.apk` | `13,165,708` | `6e01f0ff4ede8dd302f4382ab8004e326d5f583962ead59d52c1950071731131` | `4` approved public assets only (`0` private, `0` eps, `0` net, `EDITION_CHANNEL=community-beta`) | **YES (Telegram Beta Eligible)** |

---

## 3. Known Limitations & Transparent Verification Notes

1. **Local Windows Emulator / Screenshots:** Local host WHPX access remains blocked (`E_ACCESSDENIED`, `hr=80070005`) and no USB Android device was attached (`adb devices` empty); therefore local device/emulator screenshots were not captured. Cloud Linux KVM emulator verification runs via GitHub Actions `dictionary-search` CI, and physical-device visual/acceptance checks will be conducted concurrently by the owner and professional beta testers.
2. **Telegram Live Channel Pending Credentials:** `ProjectContactConfig.telegramChannelUrl` remains `null` and `MINERALATLAS_TELEGRAM_BOT_TOKEN` / `MINERALATLAS_TELEGRAM_CHAT_ID` are intentionally unset until the owner creates the channel/bot and explicitly authorizes external distribution.
3. **Upcoming Milestones Staged Only:** `knowledge_maps.sqlite`, `jewelry_history.sqlite`, and `trade_color_terms.sqlite` are built and validated locally under `.local/expansion-staging-v073/` ready for `v0.7.3`–`v0.7.5`, and are not bundled into Build 27 APKs.
