# Cooperative Agent Handoff

Authoritative governance lives in [AGENTS.md](../AGENTS.md), [ROADMAP.md](../ROADMAP.md), and [STATUS.md](../STATUS.md). This file tracks live multi-agent continuity between **OpenAI Codex** and **Google Antigravity** under project owner **Farshid Roshanravan** (with ChatGPT coordinating scientific specifications and acceptance review).

## Current state

- **Current milestone:** `v0.6.0` Professional Gemology Core (Build 17, `versionCode = 17`, `versionName = "0.6.0"`)
- **Active development agent:** Google Antigravity (temporary ownership while OpenAI Codex is unavailable; ready for handback to Codex or continued cooperative work)
- **Current branch:** `ag/professional-core-v060`
- **Verified base commit:** `2ad117bef0b4b5e1d24ed37996c1340b1e64f092` (`codex/professional-laboratory-v054`, PR #21 — untouched)
- **Pre-handoff checkpoint (local only, ignored):** `.local/checkpoints/codex-v060-pre-handoff/`

## Completed tasks (v0.6.0)

- Preserved Codex's uncommitted v0.6.0 work and untracked cut-artwork scripts (`build_cut_artwork.py`, `render_cut_metafiles.ps1`) onto stacked branch `ag/professional-core-v060` without modifying `codex/professional-laboratory-v054`.
- Completed the **Reverse Weight & Dimensions Calculator** (`WeightWorkflow`, searchable gemstone selector, representative/editable/custom SG, diamond-safe coefficients, editable L:W ratio & depth % with cut defaults and `Reset proportions`, target-weight lock vs dimension locks, profile correction bounds, forward-consistency verification, and restored outline measurement schematics).
- Completed **Hue, Tone and Saturation** (`ColorLab`) with independent general color reference (`None` default) and **252** searchable locally sourced gemstone contexts integrating GIA Charts A & B, GIA Lab Manual absorption/pleochroism/fluorescence observations, and Foundation UV–Vis studies without fabricating missing data.
- Completed **Diamond Shapes & Cutting Styles** (`CutLibrary`) integration over all **2,301** validated unique source drawings (from 2,439 archive records): fixed three UTF-8 middot defects (`Â·` → `·`), added cutting-style filter, restricted views to actually present manifest views, gated `CutReferenceLink` on non-empty relevant matches, and updated [CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md).
- Fixed Identification property-info dictionary links (`substringBefore(" (")`), duplicate `Notes:` line in copied weight summaries, and About screen version (`0.6.0`).
- Added synthetic Python tests (`tools/science/test_cut_artwork.py`), Kotlin JVM tests (`CutLibraryTest.kt`, expanded `WeightEstimatorTest.kt`), and on-device `IdentificationVerification` checks for cut manifest, color contexts, reverse-weight consistency, and new `SharedPreferences`.
- Verified Python tests, Kotlin JVM tests, Android lint, signing certificate continuity, asset isolation, offline API 36 emulator upgrade persistence (Build 16 → Build 17), instrumentation, screenshots, and private + standard dictionary regression suites.

## Outstanding tasks

- Owner physical-device acceptance of Build 17 (`mineralatlas-0.6.0-professional-core-private-debug.apk`) per [RELEASE_0.6.0.md](RELEASE_0.6.0.md).
- Explicit owner approval before merging stacked PRs (#1 through the v0.6.0 draft PR) or starting deferred milestone `v0.6.1`.
- Ongoing scientific/editorial review of unresolved dictionary candidates (`73,391` local audit rows), unresolved GIA manual profiles, and unverified source cut names/ambiguous views (`31` `Unknown` views, `34` `Multiple source groups`, `4` `Unclassified EPS`).

## Known defects and explicit limitations

- No blocking functional or CI defects in `v0.6.0`.
- `CutLibrary` intentionally displays archive source labels without invented cutting-style names or unavailable views; standard builds omit private cut drawings and use outline measurement schematics in the weight calculators.
- `app/build/reports/lint-results-debug.html` retains only the pinned-dependency upgrade advisories established in earlier milestones (0 lint errors).

## Verified test results (`ag/professional-core-v060`)

- **Python unit tests (`python -m unittest discover -s tools/science -v`):** `24 / 24` passed.
- **Android JVM tests (`gradlew testDebugUnitTest`):** `57 / 57` passed.
- **Android Lint (`gradlew lintDebug`):** Passed (`0` errors).
- **Signing certificate continuity (`apksigner verify --print-certs`):** SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Build 16 across standard APK, private APK, and default `app/build/outputs/apk/debug/app-debug.apk`.
- **Asset isolation & permissions:** Zero `android.permission.INTERNET` in both variants; `0` private assets in standard and default `app-debug.apk`; `7,874` private assets in private APK.
- **Emulator upgrade & persistence (API 36, airplane mode):** Build 16 → Build 17 in-place upgrade preserved `atlas_personal` (AMOLED, Grid, favorites, bookmarks, independent Gemology & Tools pins) and `weight_estimator` across process restart.
- **On-device `IdentificationVerification`:** Passed (`127` Atlas rows, `4,422` candidates, Corundum #1 / Ruby #2 / Quartz #3, `2,301` cut entries, `252` color contexts, reverse Diamond 1.00 ct round-trip, `cut_artwork_favorites` & `identify_sections` persistence).
- **Dictionary regression:** Private `47 / 47` mandatory probes (`5,445 / 5,445` valid keywords, `0` baseline losses); Standard `47 / 47` mandatory probes + `6 / 6` UI smoke checks (`0` baseline losses).

## Scientific resource dependencies and local environment

All restricted inputs, generated private bundles, SDKs, and APKs reside locally under `.local/` (gitignored):

- **Private asset bundle:** `.local/private-v02/` (`science.sqlite`, `gem_property_atlas.json`, `dictionary_local_facts.jsonl`, `identification_evidence.jsonl`, `professional_laboratory.json`, `cuts/` with 4,603 files, `photos/` with 1,633 files, `thumbnails/` with 1,633 files).
- **Cut artwork staging & validation:** `.local/cut-artwork-v060/` (`2,301` originals, `2,301` PNG renders, `source-index.sqlite`, `asset-validation.csv`, `artwork-summary.json`).
- **Build & signing environment (CRITICAL for certificate continuity):**
  - `ANDROID_HOME=D:\Development\MineralAtlas\.local\android-sdk`
  - `ANDROID_USER_HOME=D:\Development\MineralAtlas\.local\android-user` *(holds the debug keystore matching Build 1–17 SHA-256 `2e2dc04c...2a5ed0c`; omitting this signs with the wrong user keystore and breaks in-place upgrades)*
  - `ANDROID_AVD_HOME=D:\Development\MineralAtlas\.local\avd`
  - `GRADLE_USER_HOME=D:\Development\MineralAtlas\.local\gradle`
- **Built v0.6.0 APKs & verification artifacts:** `.local/artifacts/mineralatlas-0.6.0-professional-core-debug.apk`, `.local/artifacts/mineralatlas-0.6.0-professional-core-private-debug.apk`, and `.local/artifacts/v060-verification/`.

## Private asset handling rules

1. Never commit `.local/`, legacy root files (`minerals.sqlite`, `MINdata/`, `*.mdb`), generated SQLite/JSON/JSONL projections, cut WebPs/WMFs/EPSs, APKs, keystores, credentials, or signing keys.
2. Always inspect `git status` and `git diff --cached --name-only` before committing.
3. After every private APK build (`-PprivateAssets=.local/private-v02`), always run a clean standard `assembleDebug` pass so `app/build/outputs/apk/debug/app-debug.apk` contains zero private assets.

## Cooperative rules for the next development agent

1. **Read before acting:** Review `AGENTS.md`, `STATUS.md`, `ROADMAP.md`, and this `docs/AGENT_HANDOFF.md` before making changes.
2. **Single-writer rule:** Only **one** agent may modify a working directory or branch at a time. Never overwrite, reset, stash, or discard another agent's uncommitted changes.
3. **Parallel development requires separate Git worktrees and branches:** Use dedicated sibling worktrees (e.g., `D:\Development\MineralAtlas-codex` on `codex/<topic>` and `D:\Development\MineralAtlas-ag` on `ag/<topic>`), sharing `.local/` inputs read-only and writing agent-specific logs/artifacts to separate `.local/<agent>-<milestone>/` folders.
4. **Stacking & merge discipline:** While prerequisite PRs remain under review, stack new branches on the latest verified head without modifying existing PR branches. Never merge PRs, publish releases, or advance beyond the approved milestone without explicit owner approval.
5. **Update this handoff:** Before handing off or pausing work, update the branch, base commit, completed/outstanding items, and verified test outcomes in this file.
