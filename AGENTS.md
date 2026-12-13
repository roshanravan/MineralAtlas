# MineralAtlas development

Implement the current milestone in ROADMAP.md and record verified results in STATUS.md.

## Official Project Identity & Branding Standard

- **Application name:** `MineralAtlas`
- **Official subtitle:** `Mineralogy · Gemology · Science`
- **Founder & Creator:** `Farshid Roshanravan` (`Owner of Rayan Gems Inc.`, `New York, USA`)
- **Project history:** `Originally Pocket Minerals — Established 2009 · Reimagined 2026`
- **Tagline:** `Bridging gemological science, professional experience and technological innovation.`
- **Identity:** Independent scientific software, offline-first architecture, and future open-source distribution (Apache 2.0 software license).
- Preserve the existing application ID (`com.roshanravan.mineralatlas`) and approved MineralAtlas crystal-cluster logo.
- Confirmed creator contact email (`ProjectContactConfig.confirmedEmail`): `roshanravan@gmail.com`; Official Telegram Community: `https://roshanravan.url.lol/mineralatlas`; GitHub Profile: `https://github.com/roshanravan` (private MineralAtlas repo hidden while `isRepositoryPublic = false`); Voluntary Creator Support: `https://ko-fi.com/roshanravan` (strictly optional, zero pop-ups/paywalls). Never publish unverified credentials or fabricated publications/URLs. Preserve the existing About Hub and Branded Startup splash screen.
- Keep creator photography properly framed and EXIF-stripped in `app/src/main/assets/creator/` (original preserved locally in `.local/creator-assets/`). Never display the creator photograph on regular app launches.

## Governance, Milestones & Closed Beta Policy

Use the incremental schedule in [ROADMAP.md](ROADMAP.md). Treat PR #9 at commit `2cff43b` as the Gemology Foundation preview. Continue through internal verification for each complete milestone candidate. Creator acceptance of the v0.5.0 candidate gates later release work. Use the approved core and deferred scope in [the Gemology roadmap](docs/GEMOLOGY_ROADMAP.md). Keep unapproved experimental routes out of production navigation. The v0.5.0 acceptance gate centers on the searchable, private GIA Charts A and B Gem Property Atlas. Merges and public releases require explicit creator approval.

Keep the GitHub repository private. Work on develop, preserve Git history and use a pull request for review. Inspect staged paths before committing. Keep all legacy inputs, derived scientific data, photographs, local configuration and credentials out of Git. Preserve original files and work with read-only inputs. Use synthetic fixtures in tests and CI. Use a dedicated signing key if release signing is authorized.

When a prerequisite pull request is still under review, stack the follow-up branch on its verified head. Preserve its history and review state until a merge is explicitly approved.

Keep the application offline-first and separate reference data from future user data. Preserve raw values and provenance, validate relationships, and flag ambiguous scientific values. MineralAtlas primarily utilizes data mining, scientific factual extraction, independently authored summaries, normalized datasets, mathematical formulas, and original technical illustrations: do not introduce a standalone licensing audit milestone or delay scientific development for a blanket review of data-mined factual records. Continue scientific resource acquisition, extraction, normalization, and integration while maintaining source attribution, normal-workflow separation of restricted original materials from redistributable assets, and appropriate checks for directly reproduced third-party illustrations, copyrighted passages, and proprietary datasets. Run tests, lint and debug builds where available and document their actual outcomes.

## Closed Beta Testing & Distribution Policy

- Current milestone status is **Release Candidate — Birthstones, Anniversaries & Gemstone Traditions** (`v1.0.0-rc4` — Build 45; `v1.0.0-rc3` Build 44, `v1.0.0-rc2` Build 43, `v1.0.0` RC Build 42, `v0.9.5` Build 41, `v0.9.0` Build 40, `v0.8.5` Build 39, `v0.8.4` Build 38, `v0.8.3` Build 37, and Builds 24–36 preserved as recoverable checkpoints). MineralAtlas uses English as its sole supported application language for the current release (keep architecture i18n-extensible; never add languages without explicit owner authorization; never expose internal dev/packaging notices on user-facing screens). Public release, Play Store submission, PR merges, external/Telegram/GemologyOnline posting, and post-`v1.0.0` milestones require explicit owner approval. Comprehensive hallmark/maker's-mark image databases and signature recognition are permanently out of scope (retain compact textual purity-stamp & fineness reference only).
- Maintain strict separation between the **Private Scientific Edition** (trusted owner/internal builds only; contains restricted third-party scientific databases, museum photographs, historical appraisal tables, and the diamond cut archive — **never** redistribute externally even for closed or noncommercial testing) and the **Standard Edition** (clean, asset-free baseline with independently compiled factual calibrated catalog and zero restricted private assets — the only edition suitable for external Closed Beta distribution).
- Keep zero `INTERNET` / `ACCESS_NETWORK_STATE` permissions, zero analytics, zero telemetry, and zero automatic crash reporting. Provide only voluntary, non-sensitive diagnostic copy actions (`Copy version & device info`, `Copy bug report template`).
- **Application-wide Source Attribution Standard:** Do not show dedicated `"Sources & References"` sections or visible `"Source: <title>"` lines, publication titles, raw filenames, or page numbers in ordinary UI. Use an unobtrusive contextual `ⓘ` info icon (`ContextualSourceInfoIcon`) opening a compact offline Reference Information dialog preserving all internal provenance metadata, while maintaining dedicated **Scientific Acknowledgments** and **Licenses & Copyright** sections in **About MineralAtlas**.
- **Diamond Cut Artwork Presentation:** Exclude the four composite EPS reference sheets from all packaged app assets, search, counts, and UI while preserving original EPS files in `.local/cut-artwork-v060/originals/`. Display only meaningful professional cut metadata (shape, cutting style, Crown/Pavilion/Combined view, verified table %).
- Maintain [docs/CLOSED_BETA_TESTING_GUIDE.md](docs/CLOSED_BETA_TESTING_GUIDE.md) whenever testable scope changes.

## Long-Term Cross-Platform Architecture Principles

- **Android-first through `v1.0.0`:** Prioritize Android stability, scientific rigor, offline reliability, and clean architecture before initiating any cross-platform migration. Do not create iOS/Xcode projects or migration branches until explicitly authorized by the project owner.
- **Future cross-platform direction:** Kotlin Multiplatform (KMP) and Compose Multiplatform (CMP) for future iOS/iPadOS (and optional desktop) expansion after stable Android milestones.
- **Forward-compatible modular boundaries:** Keep pure domain logic, scientific calculators, identification algorithms, data models, formatting utilities, and source-attribution models cleanly decoupled from Android-specific APIs (`Context`, `SharedPreferences`, `BitmapFactory`, Android SQLite helpers) wherever practical so future KMP shared-core extraction remains low-friction.

## Visual & Scientific Presentation Standards

Maintain the MineralAtlas crystal-cluster identity across standard and private builds. Use the emerald and teal facets on graphite for adaptive, round and legacy launchers, the branded splash and the recent-apps task icon. Retain a monochrome themed launcher layer and a white silhouette notification drawable. Keep editable vectors under `app/src/main/res/drawable/` and regenerate the density-specific launcher PNGs with `tools/brand/render_launcher.py`. Verify manifest declarations, APK resources and launcher, splash and recent-apps appearance on a physical Android device before marking a branding change complete.

Use emerald and teal for selected controls when dynamic colors are off, preserve black AMOLED surfaces, and keep touch targets accessible when adjusting spacing. Use the crystal cluster for missing photographs. Keep name and variety search matches distinct from contextual matches and share explanations across list and grid layouts. Document proposed field and nomenclature corrections with sources in [Scientific presentation review](docs/SCIENTIFIC_REVIEW.md).
