# Cooperative Agent Handoff

Authoritative governance lives in [AGENTS.md](../AGENTS.md), [ROADMAP.md](../ROADMAP.md), and [STATUS.md](../STATUS.md). This file tracks live multi-agent continuity between **OpenAI Codex** and **Google Antigravity** under project owner **Farshid Roshanravan** (with ChatGPT coordinating scientific specifications and acceptance review).

## Current state

- **Current milestone:** `v0.6.0` Professional Gemology Core — **Closed Beta (Build 21**, `versionCode = 21`, `versionName = "0.6.0"`)
- **Active development agent:** Google Antigravity (temporary ownership while OpenAI Codex is unavailable; ready for owner physical-device review, Closed Beta distribution, and handback to Codex or continued cooperative work)
- **Current branch:** `ag/professional-core-v060` (Draft PR #22: `https://github.com/roshanravan/MineralAtlas/pull/22`)
- **Verified base commit:** `2ad117bef0b4b5e1d24ed37996c1340b1e64f092` (`codex/professional-laboratory-v054`, PR #21 — untouched)
- **Pre-handoff checkpoint (local only, ignored):** `.local/checkpoints/codex-v060-pre-handoff/`

## Completed tasks (v0.6.0 — Builds 17–21 Complete Core + Identity/Portfolio/Closed Beta)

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

- Owner physical-device acceptance & Closed Beta evaluation of Build 21 (`mineralatlas-0.6.0-build21-professional-core-private-debug.apk`) per [RELEASE_0.6.0.md](RELEASE_0.6.0.md) and [CLOSED_BETA_TESTING_GUIDE.md](CLOSED_BETA_TESTING_GUIDE.md).
- Owner confirmation for: (1) dedicated official MineralAtlas contact email (`ProjectContactConfig.confirmedEmail`), (2) verified public URL for `"Why LGDs Should Not Be Called a Luxury Item"` if published later, and (3) optional local exported mind-map image assets.
- Explicit owner approval before merging stacked PRs (#1 through Draft PR #22), publishing publicly, or starting deferred milestone `v0.6.1`.
- Ongoing scientific/editorial review of unresolved local audit rows: `73,391` dictionary rows (`24,467` distinct normalized keys), `4` missing/ambiguous GIA profiles + `51` compound/conditional GIA variety labels, and `24` genuinely ambiguous `Unknown` cut views + unverified archive cut names.

## Verified test results (`ag/professional-core-v060`, Build 21)

- **Python unit tests (`python -m unittest discover -s tools/science -v`):** `27 / 27` passed.
- **Android JVM tests (`gradlew testDebugUnitTest`):** `68 / 68` passed (including `CreatorPortfolioTest`).
- **Android Lint (`gradlew lintDebug`):** Passed (`0` errors).
- **Signing certificate continuity (`apksigner verify --print-certs`):** SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–20 across Standard Build 21 (`12,267,261` bytes, SHA-256 `49a07184...0d36c5a`), Private Build 21 (`185,407,279` bytes, SHA-256 `ed53e08d...5e1f05eb`), and default `app/build/outputs/apk/debug/app-debug.apk`.
- **Asset isolation & permissions:** Zero `INTERNET` / `ACCESS_NETWORK_STATE`; `0` private assets in Standard Build 21 and `app-debug.apk`; `7,975` private assets in Private Build 21; `3` public creator assets in both.
- **Emulator fresh-install & upgrade persistence (API 36, airplane mode):** Fresh install verified Branded Startup + one-time Welcome; Build 20 → Build 21 in-place upgrade skipped forced onboarding and preserved `atlas_personal`, `cut_artwork_favorites`, and `cut_artwork_prefs` across process restart.
- **On-device `IdentificationVerification`:** Passed (`creatorPublicationsCount = 15`, `creatorMindMapsCount = 11`, `creatorSoftwareProjectsCount = 4`, `creatorPhotosVerified = true`, `installedVersionCode = 21`, `2,351` cuts, `810` table-%, `2,297` vectors, `117` enriched SGs, `243` clean color contexts, `127` Atlas rows, `4,422` candidates).
- **Multi-theme visual inspection:** `15 / 15` screenshots verified across Light, Dark, and AMOLED themes.
- **Dictionary regression:** Private **100.0%** (`47/47` mandatory, `5,445/5,445`, `0` incomplete); Standard **100.0%** (`47/47` mandatory, `487/487` valid / `318/318` entries, `0` incomplete, `6/6` fresh-install UI smoke, `0` baseline losses).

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
