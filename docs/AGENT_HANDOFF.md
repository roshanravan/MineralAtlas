# Cooperative Agent Handoff

Authoritative governance lives in [AGENTS.md](../AGENTS.md), [ROADMAP.md](../ROADMAP.md), and [STATUS.md](../STATUS.md). This file tracks live multi-agent continuity between **OpenAI Codex** and **Google Antigravity** under project owner **Farshid Roshanravan** (with ChatGPT coordinating scientific specifications and acceptance review).

## Current state

- **Current milestone:** `v0.6.0` Professional Gemology Core (**Build 18**, `versionCode = 18`, `versionName = "0.6.0"`)
- **Active development agent:** Google Antigravity (temporary ownership while OpenAI Codex is unavailable; ready for owner review and handback to Codex or continued cooperative work)
- **Current branch:** `ag/professional-core-v060` (Draft PR #22: `https://github.com/roshanravan/MineralAtlas/pull/22`)
- **Verified base commit:** `2ad117bef0b4b5e1d24ed37996c1340b1e64f092` (`codex/professional-laboratory-v054`, PR #21 — untouched)
- **Pre-handoff checkpoint (local only, ignored):** `.local/checkpoints/codex-v060-pre-handoff/`

## Completed tasks (v0.6.0 — Build 17 + Build 18 Final Audit)

- Preserved Codex's uncommitted v0.6.0 work and untracked cut-artwork scripts (`build_cut_artwork.py`, `render_cut_metafiles.ps1`) onto stacked branch `ag/professional-core-v060` without modifying `codex/professional-laboratory-v054` or PR #21.
- **Diamond Shapes & Cutting Styles (`CutLibrary` + `build_cut_artwork.py`):**
  - Preserved all `2,301` validated unique drawings (`2,439` source records; `0` render failures; `4,602` WebP assets) without re-converting existing renders (`--manifest-only`).
  - Resolved evidence-backed archive anomalies: `4` EPS files → `Reference sheets (EPS)` / `Combined` (`Unclassified EPS`: `4 → 0`), `3` `Bead/Both` → `Combined`, `34` multi-source duplicates → verified shape families (`25 Round`, `6 Cushion`, `3 Shield`; `Multiple source groups`: `34 → 0`), retaining `24` genuinely ambiguous `Unknown` views transparently.
  - Added default primary-shape-first **Grouped** browsing (`26` source groups), sibling-view navigation inside the detail dialog, high-contrast white image frames for AMOLED/Dark/Light themes, clean UTF-8 middots, and `FlowRow` shape-labeled `CutReferenceLink` buttons across weight calculators, calibrated tables, and dictionary entries. Updated [CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md).
- **Consolidated Weight & Dimensions + Reverse Calculator (`WeightWorkflow`):**
  - Added shared private-build Atlas SG enrichment (`enrichEstimatorGemsFromAtlas`: **43 → 117 of 138** materials with sourced SG in private builds; asset-free `43` in standard builds), explicit Forward/Reverse/Calibrated mode explanations, cabochon-only toggle propagation, unverified-cut labeling, diamond-safe coefficients, editable L:W ratio & depth % with cut defaults and `Reset proportions`, target-weight & dimension locks, profile correction bounds (`-25% to +40%`, `0% to +6%`, `0% to +10%`), up to 4 pinned reverse material comparisons, forward-consistency verification, and independently created outline measurement schematics.
- **Hue, Tone and Saturation (`ColorLab`):**
  - Kept general Hue/Tone/Saturation swatches and pins independent (`None` default) with clear section separation, filtered low-value `Pleochroism = none`-only rows (**243** clean local contexts in private builds, `4` Foundation studies in standard builds), and added `All (243)` / `Common gemstones (31)` filter chips without fabricating missing scientific data or claiming screen calibration.
- **Identification, Dictionary & Tests:**
  - Removed permanent top unrelated link on `Identify`, added circular color/streak swatches in `Identify` chips, verified active laboratory diagnostic criteria scoring (`Absorption`, `Fluorescence`, `Pleochroism`, `Dispersion`, `Magnification`, `Doubling`), and added IMA CNMNC local bibliographic citation for `type locality` (`DictionaryStore` v8 → v9 → **100.0%** verified coverage, **0** incomplete definitions).
  - Expanded test coverage to **59** Android JVM tests and **25** Python tests (`84` total) plus expanded on-device `IdentificationVerification`.

## Outstanding tasks

- Owner physical-device acceptance of Build 18 (`mineralatlas-0.6.0-build18-professional-core-private-debug.apk`) per [RELEASE_0.6.0.md](RELEASE_0.6.0.md).
- Explicit owner approval before merging stacked PRs (#1 through Draft PR #22) or starting deferred milestone `v0.6.1`.
- Ongoing scientific/editorial review of unresolved local audit rows: `73,391` dictionary rows (`24,467` distinct normalized keys), `4` missing/ambiguous GIA profiles + `51` compound/conditional GIA variety labels, and `24` genuinely ambiguous `Unknown` cut views + unverified archive cut names.

## Known defects and explicit limitations

- No blocking functional, visual, or CI defects in `v0.6.0` Build 18.
- `CutLibrary` intentionally retains archive source labels without inventing cutting-style names or unavailable views; standard builds omit private cut drawings and use outline measurement schematics in the weight calculators.
- `app/build/reports/lint-results-debug.html` retains only the pinned-dependency upgrade advisories established in earlier milestones (`0` lint errors).

## Verified test results (`ag/professional-core-v060`, Build 18)

- **Python unit tests (`python -m unittest discover -s tools/science -v`):** `25 / 25` passed.
- **Android JVM tests (`gradlew testDebugUnitTest`):** `59 / 59` passed.
- **Android Lint (`gradlew lintDebug`):** Passed (`0` errors).
- **Signing certificate continuity (`apksigner verify --print-certs`):** SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Build 1–17 across standard Build 18 (`11,923,234` bytes), private Build 18 (`181,045,471` bytes), and default `app/build/outputs/apk/debug/app-debug.apk`.
- **Asset isolation & permissions:** Zero `INTERNET` / `ACCESS_NETWORK_STATE` permissions in both variants; `0` private assets in standard Build 18 and default `app-debug.apk`; `7,874` private assets in private Build 18.
- **Emulator upgrade & persistence (API 36, airplane mode):** Build 17 → Build 18 in-place upgrade preserved `atlas_personal` (AMOLED, Grid, favorites, bookmarks including `type locality`, independent Gemology & Tools pins), `weight_estimator`, and `cut_artwork_favorites` across process restart + clean `DictionaryStore` v8 → v9 upgrade.
- **On-device `IdentificationVerification`:** Passed (`127` Atlas rows, `4,422` candidates, Corundum #1 / Ruby #2 / Quartz #3, `2,301` cut entries, `26` groups, `24` `Unknown` views, `117` enriched estimator SGs, `243` clean color contexts, active lab diagnostic scoring, reverse Diamond 1.00 ct round-trip, `SharedPreferences` & pin persistence).
- **Dictionary regression:** Private **100.0%** verified (`47 / 47` mandatory, `5,445 / 5,445` valid keywords, **0** incomplete definitions, `0` baseline losses); Standard **100.0%** verified (`47 / 47` mandatory, `318 / 318` entries, **0** incomplete definitions, `6 / 6` UI smoke checks, `0` baseline losses).

## Scientific resource dependencies and local environment

All restricted inputs, generated private bundles, SDKs, and APKs reside locally under `.local/` (gitignored):

- **Private asset bundle:** `.local/private-v02/` (`science.sqlite`, `gem_property_atlas.json`, `dictionary_local_facts.jsonl`, `identification_evidence.jsonl`, `professional_laboratory.json`, `cuts/` with 4,603 files, `photos/` with 1,633 files, `thumbnails/` with 1,633 files).
- **Cut artwork staging & validation:** `.local/cut-artwork-v060/` (`2,301` originals, `2,301` PNG renders, `source-index.sqlite`, `asset-validation.csv`, `artwork-summary.json`).
- **Build & signing environment (CRITICAL for certificate continuity):**
  - `ANDROID_HOME=D:\Development\MineralAtlas\.local\android-sdk`
  - `ANDROID_USER_HOME=D:\Development\MineralAtlas\.local\android-user` *(holds the debug keystore matching Build 1–18 SHA-256 `2e2dc04c...2a5ed0c`; omitting this signs with the wrong user keystore and breaks in-place upgrades)*
  - `ANDROID_AVD_HOME=D:\Development\MineralAtlas\.local\avd`
  - `GRADLE_USER_HOME=D:\Development\MineralAtlas\.local\gradle`
- **Built v0.6.0 APKs & verification artifacts:**
  - Build 18: `.local/artifacts/mineralatlas-0.6.0-build18-professional-core-debug.apk`, `.local/artifacts/mineralatlas-0.6.0-build18-professional-core-private-debug.apk`, `.local/artifacts/v060-build18-verification/`.
  - Build 17 (preserved untouched): `.local/artifacts/mineralatlas-0.6.0-professional-core-debug.apk`, `.local/artifacts/mineralatlas-0.6.0-professional-core-private-debug.apk`, `.local/artifacts/v060-verification/`.

## Private asset handling rules

1. Never commit `.local/`, legacy root files (`minerals.sqlite`, `MINdata/`, `*.mdb`), generated SQLite/JSON/JSONL projections, cut WebPs/WMFs/EPSs, APKs, keystores, credentials, or signing keys.
2. Always inspect `git status` and `git diff --cached --name-only` before committing.
3. **CRITICAL Gradle incremental-assets rule:** After every private APK build (`-PprivateAssets=.local/private-v02`), always run `.\gradlew.bat --no-daemon clean assembleDebug` (including `clean`, not incremental `assembleDebug`) so AGP's `mergeDebugAssets` does not retain cached private files in `app/build/outputs/apk/debug/app-debug.apk` or the standard APK! Always audit the resulting APK ZIP for `0` private assets.

## Cooperative rules for the next development agent

1. **Read before acting:** Review `AGENTS.md`, `STATUS.md`, `ROADMAP.md`, and this `docs/AGENT_HANDOFF.md` before making changes.
2. **Single-writer rule:** Only **one** agent may modify a working directory or branch at a time. Never overwrite, reset, stash, or discard another agent's uncommitted changes.
3. **Parallel development requires separate Git worktrees and branches:** Use dedicated sibling worktrees (e.g., `D:\Development\MineralAtlas-codex` on `codex/<topic>` and `D:\Development\MineralAtlas-ag` on `ag/<topic>`), sharing `.local/` inputs read-only and writing agent-specific logs/artifacts to separate `.local/<agent>-<milestone>/` folders.
4. **Stacking & merge discipline:** While prerequisite PRs remain under review, stack new branches on the latest verified head without modifying existing PR branches. Never merge PRs, publish releases, or advance beyond the approved milestone without explicit owner approval.
5. **Update this handoff:** Before handing off or pausing work, update the branch, base commit, completed/outstanding items, and verified test outcomes in this file.
