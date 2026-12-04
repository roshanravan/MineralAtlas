# Development status

Current development milestone and app version are v0.3.0. The scientific schema and dataset revision are 1.

## v0.3.0 scientific identification

- Adds offline Quick and Advanced identification with optional criteria, explainable weighted matching, local sessions and links to profiles and favorites.
- Uses read-only normalized property data without changing scientific records. [Matching methodology, property coverage and acceptance checklist](docs/IDENTIFICATION.md)
- The branch is stacked on the creator-approved v0.2.1 head. Previous reviews remain open in their established order.
- Standard and private debug builds, four Python migration tests, fourteen Android JVM tests and Android lint passed locally.

## v0.2.1 refinement

- The creator reported **30/30 physical Android acceptance checks passed**, with no reported issues, and approved v0.2.1. [v0.2.1 review](https://github.com/roshanravan/MineralAtlas/pull/3)

- Divides search results into name and variety matches and contextual matches, with shared explanations in both layouts.
- Uses the brand crystal for missing photographs, fits the original aspect ratio in the full-screen viewer, and keeps zoom and panning available.
- Refines non-dynamic emerald and teal colors, AMOLED surfaces, grid spacing, and profile and variety navigation.
- Shows refractive indices by source field pending verification of their optical meaning. [Scientific presentation review](docs/SCIENTIFIC_REVIEW.md)
- The refinement branch descends from the creator-tested v0.2.0 head. The existing pull requests remain in their original review order.
- Both debug variants compile. Four Python migration tests and eight Android JVM tests passed, and local Android lint reported no issues. The private APK uses the same scientific dataset revision as v0.2.0.

## v0.2.0 offline encyclopedia

- Added full alphabetical browsing, ranked searches, profile navigation, expandable scientific fields and links between minerals and their documented varieties. Private builds use all 4,144 named mineral records and 949 linked varieties.
- Added original-resolution private photos, a full-screen zoomable viewer, and consistent missing-image handling. The legacy dataset has at most one photograph link per mineral, so swipe between multiple photographs requires a multi-photo fixture.
- Added persistent favorites, recently viewed minerals, search history, system/light/dark/AMOLED themes, optional dynamic colors and list/grid layout. These preferences are stored separately from the scientific database.
- Added adaptive, round, density-specific legacy and monochrome launcher artwork, a branded splash, a recent-apps task icon and a notification silhouette.
- Search preserves the Margarite locality result for `corun` and ranks the Corundum name match first. Elements match by symbol in formulas that can be tokenized reliably.
- API 36 offline smoke testing exercised the in-place update, alphabetical browsing, profile properties, the linked variety screen, search restoration, full-screen photo rendering, double-tap zoom, panning and persistence of favorites, history, grid layout and AMOLED mode.
- Four Python migration tests and six Android JVM tests covered migration, ranking, formula normalization, property ranges and personal preferences. The creator reported all 24 v0.2.0 physical Android checks passed on 2026-12-04. [v0.2.0 review](https://github.com/roshanravan/MineralAtlas/pull/2)

## v0.1.0 foundation and verification

### Implemented

- Read-only audit of six legacy SQLite tables, reference text reconciliation and strict JPEG verification.
- Versioned scientific database, FTS4 search, indexed numeric ranges, raw record retention and private thumbnail generation.
- Android Kotlin and Material 3 foundation with system dark and light themes, five destinations and an About screen.
- Optional offline search and thumbnails in a private local build.
- CI workflow for synthetic migration tests, Android unit tests, lint and an asset-free APK.

### Verification

- Four Python migration tests passed. They cover reproducibility, duplicate keys, formula formatting, raw values, invalid ranges, broken foreign keys, search and photo reconciliation.
- The private migration passed SQLite integrity and foreign-key checks. The database and FTS index each contain 4,144 mineral rows. The photo audit found 34 missing links and nine decode failures. It produced 1,633 private WebP thumbnails.
- Both debug APK variants compiled using JDK 17, Gradle 8.13 and API 36 with a minimum SDK of 26. Archive inspection confirmed that the private variant contains the validated database and 1,633 thumbnails, and the standard variant has no scientific database or thumbnails. Both APKs are saved locally under `.local/artifacts/`.
- On an API 36 Pixel 6 emulator, both APKs launched and passed smoke tests for Discover, Explore, Identify, Tools and Collection, and for light and dark themes. Airplane mode was enabled and there was no active default network. The standard build displayed its database-unavailable state. The private build loaded its database, returned a prefix-search result and rendered its thumbnail. Local evidence is in `.local/runtime-smoke/`.
- One JVM unit test passed. Android debug lint reported zero errors and seven warnings after explicit backup exclusions were added for API 26–30. The remaining warnings report newer Gradle, Android Gradle Plugin, Kotlin, Compose BOM, Activity and Navigation versions. The tested dependency versions remain pinned for this milestone.
- The local photo review matched all 34 missing references to mineral IDs and names in `.local/photo-review/missing-photographs.csv`. One truncated JPEG yielded a usable partial crop. Eight JPEGs could not be recovered from the available files. All 1,642 source JPEG hashes and the source database hash matched the original audit. The review derivative stays outside the APKs.
- The local Git object audit found no private datasets, original photographs, private APKs or credential patterns. The repository remains private.
- The GitHub Actions workflow builds the standard APK with synthetic migration tests. See [PR #1 checks](https://github.com/roshanravan/MineralAtlas/pull/1/checks) for the latest result.

## Open work

Resolve the scientific exceptions in the private report and verify museum photograph rights before distributing content. Compare the Access MDB if an extraction driver becomes available. Build mineral profiles and galleries, add dataset content version display, and validate the app on an API 26 device and on physical hardware. Later milestones in [ROADMAP.md](ROADMAP.md) cover identification, professional gemology, tools and personal data.
