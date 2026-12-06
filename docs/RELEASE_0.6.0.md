# MineralAtlas v0.6.0 · Professional Gemology Core (Closed Beta · Build 21)

Build 21 (`versionCode = 21`, `versionName = "0.6.0"`, status: **Closed Beta**) is the final comprehensive v0.6.0 acceptance candidate on stacked branch `ag/professional-core-v060` (descended from verified Build 16 commit `2ad117b`). It incorporates all original 16-section requirements, supplementary owner requirements, the compact `Source (i)` attribution standard, official creator identity & branding, verified public research portfolio, long-term KMP/CMP cross-platform strategy, and Closed Beta testing readiness. Prior Builds 17, 18, 19, and 20 APKs remain preserved untouched under `.local/artifacts/`. Merges, public release, and post-v0.6.0 milestones remain gated on explicit owner approval.

## Summary of Build 21 Additions (Cumulative with Verified Builds 17–20)

### 1. Official Creator Identity, Branded Startup & First-Launch Welcome (`CreatorPortfolio.kt`, `AboutHubScreens.kt`)
- **Official Identity:** `MineralAtlas` · `Mineralogy · Gemology · Science` · Founded & Created by **Farshid Roshanravan** (Owner of Rayan Gems Inc., New York, USA) · `Originally Pocket Minerals — Established 2009 · Reimagined 2026` · *Bridging gemological science, professional experience and technological innovation.* · Independent Scientific Software. Preserves `com.roshanravan.mineralatlas` and the approved crystal-cluster emblem (`R.drawable.mineralatlas_crystal`).
- **Branded Startup Screen (`BrandedStartupOverlay`):** Non-blocking theme-aware overlay following Android's native splash (deep navy Dark, pure black AMOLED, crisp Light), displaying prominent logo and creator attribution, auto-fading after `1.35s` with immediate tap-to-skip, and never showing the creator photograph on regular launches.
- **Upgrade-Safe First-Launch Welcome (`FirstLaunchWelcomeScreen`):** Concise one-time skippable welcome card (`Skip` / `Explore MineralAtlas`) shown **only** on fresh installations. Users upgrading in-place from Builds 1–20 automatically skip onboarding (`defaultWelcomeCompleted` checks persisted preferences across `atlas_personal`, `identification_history`, `weight_estimator`, and package install/update timestamps) and can optionally replay it from **About → Welcome card**.

### 2. Structured 14-Section About Hub, Creator Portrait & Verified Public Research Portfolio
- **Creator Photograph Processing:** Original owner-supplied photograph preserved untouched locally at `.local/creator-assets/farshid_roshanravan_original.jpg` (gitignored). Bundled two EXIF/GPS-stripped WebPs in `app/src/main/assets/creator/`: a clean waist-up portrait (`creator_portrait.webp`, `480 × 586`, `56.6 KB`) and full composition (`creator_full.webp`, `666 × 666`, `102.5 KB`, opened on tap with pinch-to-zoom/pan).
- **Structured About Hub (`AboutHub` + `AboutDetailScreen`):** Clean identity/Closed Beta card + creator profile card + compact navigation rows into all 14 dedicated screens:
  1. **About MineralAtlas** (purpose, offline-first architecture, current v0.6.0 Closed Beta scope)
  2. **About the Creator** (waist-up portrait + tappable full-screen viewer, approved biography, 9 professional expertise areas, personal DDC & WFDB memberships with clear non-endorsement notice, zero unverified credentials)
  3. **Research & Publications** (`15` strictly public GitHub repositories verified from `https://github.com/roshanravan`, offline metadata search & category filtering, explicit external-browser tap)
  4. **Educational Mind Maps** (`11` verified interactive Mermaid mind maps/timelines published on GitHub, offline search & category filters, ready for optional local image assets when supplied later)
  5. **Software & Technology Projects** (`MineralAtlas`, `Pocket Minerals`, `WearCast`, and archival `diamond-plotting-software`, excluding all private repositories)
  6. **Project History** (`2009 — Pocket Minerals`, `2026 — MineralAtlas`, `Future — Cross-platform MineralAtlas (Planned — Not currently available)`)
  7. **Mission & Philosophy**
  8. **Contact & Support** & 9. **Scientific Corrections & Contributions** (centralized `ProjectContactConfig.confirmedEmail = null` — hides unconfirmed email, lists 6 planned contact categories, provides Closed Beta diagnostic & bug-template copy actions)
  10. **Open-Source Project** (Apache 2.0 software license, private Closed Beta status, strict private-data separation)
  11. **Scientific Acknowledgments** (explicit separation between software, original project resources, creator-authored publications, third-party scientific literature, museum photographs/graphical archives, restricted private projections, and open-source dependencies)
  12. **Licenses & Copyright** (`Copyright © 2026 Farshid Roshanravan`, Apache 2.0 software scope without claiming ownership of third-party datasets)
  13. **Privacy & Offline Architecture** (zero `INTERNET` / `ACCESS_NETWORK_STATE`, local-only data, zero telemetry/analytics/crash SDKs)
  14. **Version History** (`v0.1.0` through `v0.6.0 Closed Beta`, dynamic version/build from `PackageManager`)

### 3. Closed Beta Testing Readiness & Long-Term Cross-Platform Strategy
- Added dynamic `PackageManager` version (`0.6.0`), build (`21`), `Closed Beta` status, edition label (`Private Scientific Edition` vs `Standard Edition`), and voluntary non-sensitive `"Copy version & device info"` and `"Copy bug report template"` tools inside About.
- Created comprehensive [docs/CLOSED_BETA_TESTING_GUIDE.md](CLOSED_BETA_TESTING_GUIDE.md) covering all 17 test areas, strict Private vs Standard redistribution protection, installation/upgrade instructions, and standardized bug report template.
- Updated [AGENTS.md](../AGENTS.md), [ROADMAP.md](../ROADMAP.md), and [README.md](../README.md) with official project identity, Closed Beta governance, and the planned post-`v1.0.0` Kotlin Multiplatform (KMP) / Compose Multiplatform (CMP) cross-platform expansion roadmap (Android-first through `v1.0.0`; no iOS/Xcode targets or migration branches created now).

### 4. Prior Verified v0.6.0 Core (Builds 17–20, Preserved & Re-Verified in Build 21)
- **Compact Source Attribution (`SourceAttribution.kt`):** Global `Source: <Clean Title> ⓘ` / `Sources (N) ⓘ` line opening an offline **Source Information** dialog across all modules; zero expandable `"Sources & References"` sections or raw archive filenames in ordinary UI.
- **Diamond Shapes & Cutting Styles (`CutLibrary.kt` + `build_cut_artwork.py`):** **Common Shapes** (`20` primary + `30` classic = `50` 300-DPI transparent EPS multi-view cells) + **Advanced Archive** (`2,301` archive drawings across `26` groups), lossless native Compose `Canvas` vector rendering (`vectors.bin`, `2,297` WMF files, 3 styles, 3 thickness presets, theme defaults, Original toggle, persisted `cut_artwork_prefs`), and conservatively verified `810` table-% drawings across 12 series with filtering, sorting, search, and side-by-side comparison.
- **Consolidated Core Gemology:** Atlas SG enrichment (`43 → 117 / 138`), diamond-safe coefficients, Reverse Weight target/dimension locks + 4 comparisons, `243` clean ColorLab contexts (`31` common gemstones), `Identify` color/streak swatches & active lab criteria scoring, and `100.0%` verified dictionary coverage (`DictionaryStore` v9).

## Build 21 Verification Summary

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests | **27 / 27 passed** | Full migration, Atlas, dictionary, identification, and diamond artwork/vector suites |
| Android JVM tests | **68 / 68 passed** | Adds `CreatorPortfolioTest` (official identity, zero unverified credentials, hidden unconfirmed email, diagnostic/bug templates, search matching, upgrade-safe `defaultWelcomeCompleted`, all 14 About sections) |
| Android `lintDebug` | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–20 |
| Asset isolation & offline check | **Verified** | Zero `INTERNET` / `ACCESS_NETWORK_STATE`; `0` private assets in Standard Build 21 (`12,267,261` bytes) and `app-debug.apk`; `7,975` private assets in Private Build 21 (`185,407,279` bytes); `3` creator assets (`creator_portrait.webp`, `creator_full.webp`, `portfolio.json`) in both |
| Fresh-install & upgrade tests (API 36 emulator, airplane mode) | **Verified** | Fresh install showed Branded Startup + one-time Welcome (`Explore MineralAtlas` / `Skip`); Build 20 → Build 21 in-place upgrade skipped forced onboarding and preserved `atlas_personal`, `cut_artwork_favorites`, and `cut_artwork_prefs` across process restart |
| On-device `IdentificationVerification` | **Passed** | `creatorPublicationsCount = 15`, `creatorMindMapsCount = 11`, `creatorSoftwareProjectsCount = 4`, `creatorPhotosVerified = true`, `installedVersionCode = 21`, `2,351` cuts, `810` table-%, `2,297` vectors, `117` enriched SGs, `243` color contexts, `127` Atlas rows, `4,422` candidates |
| Multi-theme visual inspection | **15 / 15 screenshots verified** | Branded Startup (Light / Dark / AMOLED), First-Launch Welcome (Light), About Hub (Light / Dark / AMOLED), About Creator (Light / AMOLED), Full-Screen Creator Photo, Research & Publications, Educational Mind Maps, Project History, Scientific Acknowledgments, Contact & Closed Beta Bug Template |
| Dictionary regression (Private & Standard) | **100.0% verified · 47 / 47 mandatory + 6 / 6 fresh-install UI smoke** | Private `5,445 / 5,445` (`0` incomplete), Standard `487 / 487` valid / `318 / 318` entries (`0` incomplete, `0` private profiles, `0` baseline losses), fresh-install `android_dictionary_acceptance.py --open --smoke` `6 / 6` passed |

## Build 21 APK Checksums (Local under `.local/artifacts/`)

- **Private Build 21 APK:** `.local/artifacts/mineralatlas-0.6.0-build21-professional-core-private-debug.apk` (`185,407,279` bytes, SHA-256 `ed53e08d8cd14cd56dd6842c91bc01adbe92a770c5e8e42cdcc9000a5e1f05eb`)
- **Standard Build 21 APK:** `.local/artifacts/mineralatlas-0.6.0-build21-professional-core-debug.apk` (`12,267,261` bytes, SHA-256 `49a07184c12bcfdc0ec77d5a566def83d3d4378379f887c2c995d9b040d36c5a`)
- **Default Gradle Output APK:** `app/build/outputs/apk/debug/app-debug.apk` (byte-identical clean Standard Build 21: `12,267,261` bytes, SHA-256 `49a07184c12bcfdc0ec77d5a566def83d3d4378379f887c2c995d9b040d36c5a`)
- **Preserved Builds 17, 18, 19 & 20 APKs:** Untouched under `.local/artifacts/`.

## Honest Missing / Unverified Items & Explicit Remaining Limitations

1. **Unverified publication title:** `"Why LGDs Should Not Be Called a Luxury Item"` was not found as a standalone public repository under `https://github.com/roshanravan` during the strictly public audit; per zero-fabrication policy it was **not** added or fabricated and can be added to `app/src/main/assets/creator/portfolio.json` once a verified public URL is provided.
2. **Educational mind-map image exports:** All 11 verified visual knowledge maps are published on GitHub as interactive Mermaid diagrams with zero standalone raster `.png`/`.webp` image files in those public repos; `CreatorMindMap` supports `localThumbnailAsset` / `localImageAsset` for offline pinch-to-zoom viewing once local exports are supplied.
3. **Unconfirmed dedicated project email:** `ProjectContactConfig.confirmedEmail` remains `null` (hidden) until the project owner confirms an official MineralAtlas email address; no personal, Rayan Gems, or unconfirmed email address is published.
4. **Prior technical boundaries (unchanged):** 50 EPS Common/Classic cells are 300-DPI lossless transparent RGBA rasters (WMF vector styles apply to all `2,297` WMF vectors); `1,491` WMF drawings outside the 12 verified series remain unannotated for table-%; `24` `Unknown` cut views and unresolved dictionary/GIA audit queues (`73,391` dictionary rows, `4` GIA profiles + `51` compound variety labels) remain local pending editorial/licensing review.
5. **Physical-device acceptance:** Offline API 36 emulator verification passed across Light, Dark, and AMOLED themes; physical Android hardware acceptance remains open for the project owner and invited Closed Beta testers. See [CLOSED_BETA_TESTING_GUIDE.md](CLOSED_BETA_TESTING_GUIDE.md).
