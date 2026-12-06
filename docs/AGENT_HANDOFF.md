# Cooperative Agent Handoff

Authoritative governance lives in [AGENTS.md](../AGENTS.md), [ROADMAP.md](../ROADMAP.md), and [STATUS.md](../STATUS.md). This file tracks live multi-agent continuity between **OpenAI Codex** and **Google Antigravity** under project owner **Farshid Roshanravan** (with ChatGPT coordinating scientific specifications and acceptance review).

## Current state

- **Current milestone:** `v0.7.2` Universal Tool Finder, Laboratory Integration & Community Beta Infrastructure — **Closed & Community Beta (Build 27**, `versionCode = 27`, `versionName = "0.7.2"`)
- **Active development agent:** Google Antigravity (ready for concurrent physical-device testing by the owner and invited professional beta testers, or handback to Codex)
- **Current branch:** `ag/universal-finder-v072` (stacked on preserved v0.7.1 Build 26 checkpoint `ce48aa2` on `ag/pearl-lab-v071`, Draft PRs #21–#25 untouched)
- **Previous stacked bases:** `ag/pearl-lab-v071` (`ce48aa2`, Draft PR #25 — untouched), `ag/fancy-diamond-lab-v070` (`8596693`, Draft PR #24 — untouched), `ag/calibrated-reference-v061` (`f901ba4`, Draft PR #23 — untouched), `ag/professional-core-v060` (`89ca3d5`, Draft PR #22 — untouched), `codex/professional-laboratory-v054` (`2ad117b`, PR #21 — untouched)
- **Pre-handoff checkpoint (local only, ignored):** `.local/checkpoints/codex-v060-pre-handoff/`

## Completed tasks (v0.7.2 — Build 27 Universal Tool Finder, Laboratory Integration & Community Beta Infrastructure)

- **Universal Tool Finder & Centralized Feature Registry (`UniversalSearchEngine.kt`, `UniversalSearchStore.kt`, `UniversalSearchScreen.kt`, `UniversalSearchEngineTest.kt`):**
  - Implemented KMP-ready pure Kotlin `FeatureRegistry` (`34` implemented features/subtools with `isImplemented` and `EditionAvailability` guardrails) and offline `UniversalSearchEngine` (natural-language intent matching, diacritic folding, synonyms, abbreviations, professional terms, Damerau-Levenshtein typo tolerance, and local launch-frequency tie-breaks).
  - Replaced ad-hoc `FoundationSearch` with unified `UniversalSearchScreen` and consistent search bars across **Discover**, **Gemology**, and **Tools**, with Recent Searches, Frequently Used Tools, Pinned Tools, Quick Intent Suggestions, 7 Category Filters, Result-Type Badges, direct subtool deep-linking, and Related Tools chips.
- **Laboratory Integration, Beta Feedback UI & Community Beta Release Tools (`BetaFeedbackScreen.kt`, `tools/release/`):**
  - Wired direct `subtool:*` & prefill deep-links into `FancyDiamondLabScreen`, `PearlLabScreen`, `WeightWorkflow`/`CalibratedSizeAndWeightScreen`/`ProfessionalWeightTool`, and `IdentificationScreen`; fixed `CreatorPortfolio.kt` dynamic edition/version reporting via `BuildConfig.EDITION_CHANNEL` with hard Gradle private-asset blocker for Community Beta Edition.
  - Added offline `BetaFeedbackScreen.kt` (Technical Bug / Scientific Inaccuracy / Usability Issue / Feature Suggestion), `tools/release/prepare_release_package.py`, `telegram_publish.py` (env-var credentials only, dry-run default, hard private-asset blocker), `test_release_tools.py`, `docs/TELEGRAM_BETA_DISTRIBUTION.md`, `docs/BETA_FEEDBACK_TRIAGE.md`, and `docs/RELEASE_0.7.2.md`.
- **Concurrent Preparatory Expansion Databases (`tools/science/build_expansion_databases.py`, `test_expansion_databases.py`):**
  - Built and verified `.local/expansion-staging-v073/{knowledge_maps,jewelry_history,trade_color_terms}.sqlite` (`12` maps / `748` nodes; `39` Western & global periods / `107` traits / `8` houses; `13` trade color terms) ready for `v0.7.3`–`v0.7.5`.

## Prior completed tasks (v0.7.1 — Build 26 Pearl Laboratory)

- **Enriched `pearls.sqlite` (Schema v3, `tools/science/build_laboratories_db.py`, `test_laboratories_db.py`):**
  - Expanded `pearls.sqlite` (`294,912` bytes, packaged to `.local/private-v02/laboratories/pearls.sqlite` alongside `diamonds.sqlite` `331,776` bytes for Private Build 26): `7` sources (GIA Pearls 2011, GIA Manual 2000, CIBJO 2020/2021, GIA 2021, GIA Summer 2025 5-Tier Nacre Update, SSEF 2017 Phase-Contrast/Darkfield X-Ray), `25` pearl hues (`19` hues + `3` neutrals + `3` near-neutrals), `34` value factors (Classic 2011 + Summer 2025 5-Tier Nacre side by side), `15` mollusk species (adding Pipi, Quahog, Pen Shell, Giant Clam), `13` pearl shapes/modifiers (`7` official GIA shapes + `6` documented modifiers/forms), `9` overtones, `9` treatments/X-ray/CIBJO records, `8` strand/mass standards, `14` terminology entries, `2` studies / `10` series, and `127` FTS4 references.
- **KMP-Ready Pearl Laboratory (`PearlEngine.kt`, `PearlStore.kt`, `PearlLabScreen.kt`, `PearlEngineTest.kt`):**
  - Implemented zero-Android-import pure Kotlin engine (`PearlEngine.kt`), SQLite/SharedPreferences adapter (`PearlStore.kt`) with clean Standard Edition public core fallback, and interactive 5-tab Compose workspace (**Examine & Build**, **Color & Shapes**, **Weight & Strand**, **Compare**, **Encyclopedia & ID**) wired into **Gemology**, **Tools**, Pinned Tools, **Gem & Mineral Dictionary**, and global **Atlas Search** (`ScienceGlyph.Pearl`).
  - Verified weight estimation (`g`/`ct`/`grains`/`momme`/`kan`, forward/reverse, individual/parcel), uniform & graduated strand calculator (3 solve modes, knots, clasp, multi-strand 1–5, graphical Canvas preview), 19-hue wheel + layered orb, 7+6 shape Canvas diagrams, Description Builder (never auto-claiming unverified Natural/Untreated status), and side-by-side 7-factor comparison (strictly zero invented numeric composite score).
- **Documentation & Governance:** Created `docs/RELEASE_0.7.1.md` and updated `STATUS.md`, `CHANGELOG.md`, `ROADMAP.md`, `docs/GEMOLOGY_ROADMAP.md`, `docs/LABORATORIES_ARCHITECTURE.md`, `docs/CLOSED_BETA_TESTING_GUIDE.md`, `AGENTS.md`, and this handoff while keeping Builds 17–25 untouched.
- **Concurrent Discovery & Architectural Planning for `v0.7.2–v0.9.0` (Zero Code Impact on Build 26):**
  - Completed read-only discovery across all `23` repositories on `https://github.com/roshanravan` (`15` relevant original publications + `1` archival GPL-2.0 software repo, `12` verified Mermaid diagrams [`11` `mindmap` + `1` `gantt`, `749` nodes up to 5 levels, EOF-closed CommonMark fences]) and queried `.local/scientific-resources/scientific_library_index.sqlite` (local private inventory saved to `.local/scientific-resources/jewelry_expansion_local_inventory.json`).
  - Authored [JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md](JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md), [UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md](UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md), and [JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md](JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md) and reconciled [ROADMAP.md](../ROADMAP.md) & [GEMOLOGY_ROADMAP.md](GEMOLOGY_ROADMAP.md) preserving every previously approved commitment through `v1.0.0`. No post-`v0.7.1` implementation started.

## Prior completed tasks (v0.7.0 — Build 25 Fancy Color Diamond Laboratory & Permanent Scientific Index)

- **Permanent Scientific Resource Library Index (`tools/science/index_scientific_library.py`, `test_scientific_library_index.py`, `docs/SCIENTIFIC_RESOURCE_INDEX.md`):**
  - Recursively inventoried authorized READ-ONLY backup roots (`D:\BACKUP\E-Books\GIA` & `D:\BACKUP\E-Books\Gemology`) plus `.local/scientific-resources/` into `.local/scientific-resources/scientific_library_index.sqlite` (`32,307` files / `57.20 GB`, `29,704` canonical unique files [`18,128` docs + `11,576` images], `2,603` exact SHA-256 duplicates [`3.53 GB`], `24` multi-label scientific categories, FTS4 search, persistent resumable checkpoints, `0` errors).
  - Verified all **6 / 6** immediate priority core sources AND incrementally extracted **13 landmark 2009–2025 peer-reviewed sources** (Breeding & Shigley 2009, van der Bogert et al. 2009, Gaillou et al. 2010, Breeding et al. 2018 Green, Eaton-Magaña et al. 2018 Blue/Gray/Violet, 2018 Pink/Purple/Red/Brown, 2019 Fancy White/Black, Spring 2025 Winston Red, CIBJO Pearl Blue Book 2020, CIBJO Pearl Classification Guide 2021, GIA 7 Pearl Value Factors 2021, GIA Summer 2025 5-Tier Nacre Update, and SSEF Krzemnicki et al. 2017 Phase-Contrast/Darkfield X-Ray).
- **Comprehensive Scientific Extraction & Portable Database Pipeline (`tools/science/build_laboratories_db.py`, `test_laboratories_db.py`, `docs/LABORATORIES_ARCHITECTURE.md`):**
  - Built enriched **`diamonds.sqlite`** (`331,776` bytes, `.local/private-v02/laboratories/diamonds.sqlite`): `12` sources, `27` exact clockwise GIA hues + `5` special categories, `9` GIA fancy grades, `5` Gemewizard shorthand notations (strictly separated), `13` causes of color (including 2018/2019 TEM & GR1 >600°C updates), `6` diamond types (`IaA–IIb`), `7` treatment/screening guides, `10` commercial/historical terminology guides, **`6`** verified G&G studies (`74` series rows: Blue `n=462`, Pink `n=1,490`/`972`, Yellow `n=24,668`/`17,152`/`10,399`, Chameleon `n=39`, Pink/Purple/Red/Brown Decade 2018 `n=90,000+`, Blue/Gray/Violet Decade 2018 `n=15,000+`), **`22`** notable historic colored diamonds (adding Winston Red 2025, Blue Moon of Josephine, Winston Pink Legacy, Black Orlov & Gaillou 2010 Wittelsbach-Graff data), and `112` FTS4 references.
  - Concurrently built and verified **`pearls.sqlite`** (`208,896` bytes, staged at `.local/laboratories-staging-v01/built/pearls.sqlite` ready for `v0.7.1`): `7` sources (GIA Pearls 2011, GIA Manual 2000, CIBJO 2020/2021, GIA 2021/2025 Nacre Update, SSEF 2017 X-ray), `19` exact GIA pearl hues + `3` neutrals + `3` near-neutrals, all `7` GIA Value Factors (`34` rows preserving both classic 2011 and Summer 2025 5-tier Nacre scales), `11` mollusk species, `9` treatment/imitation/X-ray/CIBJO records, `8` strand/momme/grain standards, and `96` FTS4 references.
- **KMP-Ready Fancy Color Diamond Laboratory (`FancyDiamondEngine.kt`, `FancyDiamondStore.kt`, `FancyDiamondLabScreen.kt`):**
  - Implemented zero-Android-import pure Kotlin domain engine (`FancyDiamondEngine.kt`), SQLite/SharedPreferences adapter (`FancyDiamondStore.kt`) with clean Standard Edition public core fallback, and interactive 4-tab Compose UI (**Hue & Builder**, **Compare**, **Science & Types**, **Studies & Icons**) wired into **Gemology**, **Tools**, Pinned Tools, **Diamond Shapes & Cuts**, and global **Atlas Search**.
- **Confirmed Creator Contact Email & Roadmap Revision:**
  - Enabled `ProjectContactConfig.confirmedEmail = "roshanravan@gmail.com"` in `CreatorPortfolio.kt` while preserving the existing About Hub and Branded Startup splash screen unchanged.
  - Revised `ROADMAP.md` and `docs/GEMOLOGY_ROADMAP.md` for `v0.7.0–0.7.2` preserving every previously approved deferred commitment (`v0.7.3–v1.0.0`).

## Prior completed tasks (v0.6.1 — Build 24 Calibrated Reference, Diamond Artwork Preservation & Identification Refinement)

- **Identification Interface Refinement (`IdentifyMode.kt`, `IdentificationScreen.kt`, `AboutHubScreens.kt`):**
  - Removed `Catalog coverage` from all three Identification modes (**Quick**, **Gemology**, **Mineralogy**) and relocated offline dataset coverage summaries to **About MineralAtlas → Scientific Database Information**.
  - Reorganized **Gemology** mode into the 7-section Visual-first sequence (**Visual observations** [expanded by default for new users], **Optical properties**, **Physical properties**, **Spectroscopic properties**, **Fluorescence**, **Microscopic observations**, **Crystallographic properties**) preserving all `21` properties without duplication and keeping **Quick** and **Mineralogy** mode-specific.
- **Diamond Artwork Preservation & Classification Correction (`build_cut_artwork.py`, `CutLibrary.kt`, `CUT_GRAPHICS_MANIFEST.md`):**
  - Preserved `100%` of all `2,297` individual WMF drawings (`2,301 − 4` excluded composite EPS reference sheets) with unchanged original facet geometry and stable asset IDs.
  - Restored **Old Mine Cut** (`9` verified drawings in `Old Cuts/Mine/`) and `19` additional verified historical cutting styles (`164` drawings in **Antique & Historic**; Point Cut transparently documented as absent from individual WMF archive).
  - Separated `cuttingStyle` (`1,414` verified), `shared_geometry` (`25`), and `unresolved` (`858`), corrected style-specific variation counts vs. explicit outline-family links (`Explore related round cuts (585)`), added **5** browsing categories (**All Cuts**, **Common Cuts** [`27`], **Antique & Historic**, **Specialty Cuts**, **Favorites**), unrestricted global search across all `2,297` drawings, and non-conflating historical search aliases (`OMC`, `OEC`, `Transitional`, `Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, partial `"old"`).
- **Calibrated Size & Weight Redesign (`CalibratedCatalog.kt`, `CalibratedSizeScreen.kt`, `build_calibrated_catalog.py`):**
  - Researched and audited all 7 commercial/trade sources plus Anna M. Miller (1988) and GIA/Carmona (1998) ([CALIBRATED_GEMSTONE_RESEARCH.md](CALIBRATED_GEMSTONE_RESEARCH.md)), built deterministic factual catalog (`38` gemstones, `23` species, `1,301` gemstone-specific records, `87` flagged conflicts, `1,059` calculated configs via shared `WeightEstimator.kt`, `1,301` tolerance records), implemented 3 modes (**Common Sizes**, **Published Tables**, **Compare Gems**), and wired direct transfers into Forward/Cabochon Weight, Reverse Weight, and enhanced **Melee & Parcel**.
- **Global Unobtrusive Contextual Provenance & UI Polish (`SourceAttribution.kt`, `ToolkitScreens.kt`, `ProfessionalScientificTools.kt`):**
  - Replaced visible `"Source: ..."` lines globally with unobtrusive contextual `ⓘ` info icons opening a compact offline **Reference Information** dialog preserving all 12 internal provenance fields; shortened screen titles, fixed singular/plural counts, and hid unnecessary pagination controls.

## Prior completed tasks (v0.6.0 — Builds 17–21)

- Preserved Codex's uncommitted v0.6.0 work onto stacked branch `ag/professional-core-v060` without modifying `codex/professional-laboratory-v054` or PR #21.
- **Official Identity, Branded Startup, First-Launch Welcome, About Hub & Closed Beta Readiness (Build 21):**
  - Added `CreatorPortfolio.kt`, `AboutHubScreens.kt`, EXIF-stripped creator photos (`app/src/main/assets/creator/creator_portrait.webp`, `creator_full.webp`; original untouched in `.local/creator-assets/`), and verified public GitHub portfolio (`app/src/main/assets/creator/portfolio.json`: `15` publications, `11` Mermaid mind maps, `4` software projects).
  - Wired theme-aware non-blocking `BrandedStartupOverlay`, upgrade-safe fresh-install `FirstLaunchWelcomeScreen` (`defaultWelcomeCompleted`), 14-section `AboutHub` / `AboutDetailScreen`, dynamic `PackageManager` version/build/Closed Beta/edition display, `ProjectContactConfig.confirmedEmail = null`, and voluntary non-sensitive diagnostic/bug-template copy buttons.
  - Created [docs/CLOSED_BETA_TESTING_GUIDE.md](CLOSED_BETA_TESTING_GUIDE.md) and updated `AGENTS.md`, `ROADMAP.md` (with post-`v1.0.0` KMP/CMP cross-platform roadmap), `README.md`, `STATUS.md`, `CHANGELOG.md`, and `docs/RELEASE_0.6.0.md`.
  - Updated `tools/science/android_dictionary_acceptance.py` to cleanly skip the one-time first-launch welcome on fresh CI emulator installs.
- **Diamond Shapes & Cutting Styles (`CutLibrary.kt` + `build_cut_artwork.py`):**
  - Compiled 100% lossless vector polylines and pen styles for all `2,297` WMF drawings into `assets/cuts/vectors.bin` (`MAV1`, `2.88 MB`) and rendered both thumbnails and pinch-to-zoom/pan (`1x–6x`) views natively on Compose `Canvas` with **Monochrome**, **Professional blue**, and **Bright cyan** styles, **Fine / Standard / Bold** presets, theme-appropriate defaults, **Original** restore toggle, and persisted `cut_artwork_prefs`.
  - Extracted `50` individual 300-DPI transparent lossless multi-view shape cells from `DiamondSketchShapes` Parts 1 & 2 (`20` primary common + `30` classic/specialty) into **Common Shapes** alongside **Advanced Archive** (`2,301` archive drawings across `26` groups), preserving all 4 original EPS sheets and all existing IDs/favorites.
  - Conservatively extracted geometrically verified `tablePercent` metadata for `810` Crown/Combined drawings across 12 verified series (`table-percent-audit.csv`), adding table-% display, range filtering, sorting, search, and side-by-side table-% variation comparison while rejecting non-table numeric IDs and Pavilion/Unknown views. Updated [CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md).
- **Application-Wide Compact Source Attribution (`SourceAttribution.kt`):**
  - Replaced all dedicated expandable `"Sources & References"` sections across Mineral Profiles, Gem Property Atlas, Advanced Identification, Dictionary, Hue/Tone/Saturation, Optical Spectrum, Diamond Shapes & Cutting Styles, Forward/Reverse/Cabochon/Calibrated Weight, Ring Size, Foundation References, SG, and Optical references with a single compact line (`Source: <Clean Title> ⓘ` or `Sources (N) ⓘ`) opening a compact offline **Source Information** dialog with full bibliographic details (title, author/institution, publisher, edition, year, page/chart, applicability notes, and internal provenance). Also replaced raw non-table-% WMF technical filenames in `CutLibrary` headers with clean shape/subgroup/view/variation labels while preserving original filenames in search and inside the `ⓘ` dialog.
- **Core Gemology Modules (Builds 17–18, preserved & re-verified):**
  - Shared private-build Atlas SG enrichment (`43 → 117 / 138` materials), diamond-safe coefficients, Reverse Weight target/dimension locks + 4 pinned comparisons, `243` clean ColorLab contexts (`31` common gemstones), `Identify` color/streak swatches & active lab diagnostic criteria scoring, and `100.0%` verified dictionary coverage (`0` incomplete definitions, `DictionaryStore` v9).

## Outstanding tasks

- Concurrent physical-device & professional beta testing of **v0.7.2 Build 27** (`mineralatlas-0.7.2-build27-universal-finder-private-debug.apk` for owner internal testing; `mineralatlas-0.7.2-build27-community-beta-debug.apk` redistribution-cleared for invited professional beta testers) per [RELEASE_0.7.2.md](RELEASE_0.7.2.md) and [CLOSED_BETA_TESTING_GUIDE.md](CLOSED_BETA_TESTING_GUIDE.md).
- Owner confirmation of Telegram Beta channel URL (`ProjectContactConfig.telegramChannelUrl`) and live publish authorization when ready to distribute via `tools/release/telegram_publish.py`.
- Implement **v0.7.3 Jewelry History Atlas & Historical Diamond Cut Evolution** on top of the prepared `.local/expansion-staging-v073/jewelry_history.sqlite` once authorized by the owner.
- Re-run local API 36 emulator screenshots once Windows host WHPX access (`hr=80070005`) is restored.
- Explicit owner approval before merging stacked PRs (#1 through Draft PR #25 & v0.7.2 Draft PR), publishing externally, or starting `v0.7.3`.

## Verified test results (`ag/universal-finder-v072`, Build 27)

- **Python unit tests (`tools/science` + `tools/release`):** `42 / 42` passed (`39` science incl. `test_expansion_databases.py` + `3` release).
- **Android JVM tests (`gradlew testDebugUnitTest`):** `89 / 89` passed (`UniversalSearchEngineTest` `4 / 4` + updated `CreatorPortfolioTest` + all existing suites; **131 / 131** combined automated tests passed).
- **Android Lint (`gradlew lintDebug`):** Passed (`0` errors).
- **Signing certificate continuity (`apksigner verify --print-certs`):** SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–26 across all 3 Build 27 APKs.
- **Asset Isolation & Local Release Package (`.local/releases/v0.7.2-build27/`):**
  - Private Scientific Edition: `183,785,466 B` (`SHA-256 fe01595b87f61d30c42b29a8dd89cdd59155fab0b6fb470ecb2b72110ed6aea4`, `7,873` assets, `diamonds.sqlite = 331,776 B`, `pearls.sqlite = 294,912 B`, `science.sqlite = 13,664,256 B`, `eps = 0`, `net = 0`).
  - Standard Edition (byte-identical to `app-debug.apk`): `13,165,708 B` (`SHA-256 70825633a731124a7dff8acdbcf0a2f857a0255ac431ea5bc1cfab55c90870c0`, `4` public assets, `0` private, `0` eps, `0` net).
  - Community Beta Edition (redistribution-cleared): `13,165,708 B` (`SHA-256 6e01f0ff4ede8dd302f4382ab8004e326d5f583962ead59d52c1950071731131`, `4` public assets, `0` private, `0` eps, `0` net, Telegram dry-run passed).
- **Preserved Checkpoints:** Builds 17–26 APKs untouched in `.local/artifacts/`.
- **Preparatory Expansion DBs (`.local/expansion-staging-v073/`):** `knowledge_maps.sqlite` (`237,568 B`), `jewelry_history.sqlite` (`118,784 B`), `trade_color_terms.sqlite` (`86,016 B`).

## Scientific resource dependencies and local environment

All restricted inputs, generated private bundles, SDKs, and APKs reside locally under `.local/` (gitignored):

- **Private asset bundle:** `.local/private-v02/` (`science.sqlite`, `gem_property_atlas.json`, `dictionary_local_facts.jsonl`, `identification_evidence.jsonl`, `professional_laboratory.json`, `cuts/` with 4,704 files including `vectors.bin` and 50 extracted EPS cells/thumbs, `photos/` 1,633, `thumbnails/` 1,633).
- **Cut artwork staging & audits:** `.local/cut-artwork-v060/` (`originals/`, `renders/`, `eps-hires/`, `source-index.sqlite`, `asset-validation.csv`, `table-percent-audit.csv`, `artwork-summary.json`).
- **Build & signing environment (CRITICAL for certificate continuity):**
  - `ANDROID_HOME=D:\Development\MineralAtlas\.local\android-sdk`
  - `ANDROID_USER_HOME=D:\Development\MineralAtlas\.local\android-user` *(holds the debug keystore matching Builds 1–19 SHA-256 `2e2dc04c...2a5ed0c`)*
  - `ANDROID_AVD_HOME=D:\Development\MineralAtlas\.local\avd`
  - `GRADLE_USER_HOME=D:\Development\MineralAtlas\.local\gradle`
- **Built v0.6.0 APKs & verification artifacts:**
  - Build 21: `.local/artifacts/mineralatlas-0.6.0-build21-professional-core-{debug,private-debug}.apk` & `.local/artifacts/v060-build21-verification/`.
  - Builds 17, 18, 19 & 20 (preserved untouched): `.local/artifacts/mineralatlas-0.6.0-{,build18-,build19-,build20-}professional-core-{debug,private-debug}.apk`.
  - Original creator photograph (preserved untouched): `.local/creator-assets/farshid_roshanravan_original.jpg`.

## Private asset handling rules

1. Never commit `.local/`, legacy root files (`minerals.sqlite`, `MINdata/`, `*.mdb`), generated SQLite/JSON/JSONL projections, cut WebPs/vectors/WMFs/EPSs, APKs, keystores, credentials, or signing keys.
2. Always inspect `git status` and `git diff --cached --name-only` before committing.
3. **CRITICAL Gradle incremental-assets rule:** After every private APK build (`-PprivateAssets=.local/private-v02`), always run `.\gradlew.bat --no-daemon clean assembleDebug` (including `clean`) so AGP's `mergeDebugAssets` does not retain cached private files in `app/build/outputs/apk/debug/app-debug.apk` or the standard APK, and audit the resulting ZIP for `0` private assets.

## Cooperative rules for the next development agent

1. **Read before acting:** Review `AGENTS.md`, `STATUS.md`, `ROADMAP.md`, and this `docs/AGENT_HANDOFF.md` before making changes.
2. **Single-writer rule:** Only **one** agent may modify a working directory or branch at a time. Never overwrite, reset, stash, or discard another agent's uncommitted changes.
3. **Parallel development requires separate Git worktrees and branches:** Use dedicated sibling worktrees sharing `.local/` inputs read-only and writing agent-specific logs/artifacts to separate `.local/<agent>-<milestone>/` folders.
4. **Stacking & merge discipline:** Stack new branches on the latest verified head without modifying existing PR branches. Never merge PRs, publish releases, or advance beyond the approved milestone without explicit owner approval.
5. **Update this handoff:** Before handing off or pausing work, update the branch, base commit, completed/outstanding items, and verified test outcomes in this file.
