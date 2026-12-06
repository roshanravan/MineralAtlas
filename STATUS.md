# Development status

## v0.6.0 Professional Gemology Core

Build 19 (`versionCode = 19`, `versionName = "0.6.0"`) incorporates all supplementary owner requirements into the final comprehensive acceptance candidate on stacked branch `ag/professional-core-v060` (based on Build 16 commit `2ad117b`, preserving Build 17 and Build 18 APKs untouched).

- **Diamond Shapes & Cutting Styles (Common + Advanced + Native Vector Rendering + Table %):**
  - **Two-tier browsing:** **Common Shapes** (`20` primary common diamond shapes + `30` classic & specialty shapes = **50** high-resolution 300-DPI transparent multi-view cells extracted without geometry alteration from `DiamondSketchShapes` Parts 1 & 2, each linking to matching technical WMF variations) and **Advanced Archive** (**2,301** unique WMF+EPS archive drawings across **26** primary-shape-first source groups, preserving all 4 original EPS reference sheets and all existing favorites/identifiers).
  - **Lossless native vector rendering (`assets/cuts/vectors.bin`, `2.88 MB`):** Extracted 100% lossless vector polylines and solid/dashed pen styles for **all 2,297 unique WMF files** (0 parse errors) rendered natively on Jetpack Compose `Canvas` across both thumbnails and pinch-to-zoom/pan detail views. Supports **Monochrome**, **Professional blue**, and **Bright cyan** styles, **Fine / Standard / Bold** line thickness presets with junction-safe clamping, theme-appropriate defaults (`Professional blue` on soft neutral Light surface; `Bright cyan` on dark neutral Dark/AMOLED surface), **Original** restore-to-monochrome-on-white toggle, and persistent preferences (`cut_artwork_prefs`).
  - **Conservative table-percentage metadata:** Geometrically verified 12 Crown/Crn-Pav series against WMF coordinates (`0.0%` error) to annotate **810** drawings with structured `tablePercent` metadata while explicitly rejecting unrelated numeric catalog/patent/sequential IDs and `Pavilion`/`Unknown` views. Provides table-% display, range filtering (`Has table %`, `< 55%`, `55–62%`, `63–70%`, `> 70%`), sorting (`Name`, `Table % ↑`, `Table % ↓`), search, and **side-by-side table-% variation comparison**. Updated [CUT_GRAPHICS_MANIFEST.md](docs/CUT_GRAPHICS_MANIFEST.md).
- **Application-Wide Source Attribution Standard (`SourceAttribution.kt`):** Clean, human-readable publication titles across all modules (Mineral Profiles, Gem Property Atlas, Advanced Identification, Dictionary, Hue/Tone/Saturation, Diamond Shapes & Cutting Styles, Forward/Reverse/Cabochon/Calibrated Weight, Ring Size, SG, and Optical references), removing raw `.pdf`/`.wmf`/`.eps`/`.sqlite`/`.json`/`.csv`/`.webp` extensions, paths, `PDF p.`, and internal IDs from ordinary UI while preserving complete scientific provenance inside consistent expandable **Sources & References** sections.
- **Consolidated Weight & Dimensions, ColorLab, Identification & Dictionary:** Shared private-build Atlas SG enrichment (`43 → 117 / 138` materials), diamond-safe coefficients, target-weight & dimension locks, up to 4 pinned reverse comparisons, `243` clean ColorLab contexts (`31` common gemstones), `Identify` color/streak swatches & active lab criteria scoring, and `100.0%` verified dictionary coverage (`0` incomplete definitions, `DictionaryStore` v9).
- **Verification:** **27** Python tests, **61** Android JVM tests (**88 / 88** passed), and Android `lintDebug` (0 errors) passed. Both Build 19 APKs match Build 1–18's debug signing certificate (`2e2dc04c...2a5ed0c`), carry zero `INTERNET` permission, and pass strict asset isolation (`0` private assets in standard Build 19 and default `app-debug.apk`; `7,975` in private Build 19 including `vectors.bin` and 50 EPS cells). Offline API 36 emulator checks verified Build 18 → Build 19 in-place upgrade persistence (including `cut_artwork_prefs`), `IdentificationVerification` (`2,351` total cuts, `2,301` advanced, `50` common/classic EPS, `810` table-%, `2,297` vectors, `24` `Unknown` views, `117` enriched SGs, `243` color contexts), AMOLED & Light before/after screenshots, private dictionary coverage (**100.0%**, `5,445/5,445`, `0` incomplete, `47/47` mandatory), and standard dictionary coverage + UI smoke (**100.0%**, `318/318`, `47/47` mandatory, `6/6` smoke). Physical-device acceptance is open. [Release notes and physical-device checklist](docs/RELEASE_0.6.0.md) · [Agent handoff](docs/AGENT_HANDOFF.md)

## v0.5.4 Professional Gemology Laboratory

The creator verified the Build 15 Corundum replay and authorized the combined Build 16 candidate. The approved laboratory modules share the existing offline engine, estimator and navigation. The offline replay ranked Corundum first, Ruby second with its species link, and Quartz third in the focused gemstone scope after same-name reconciliation. Pin migration and an emulator process restart preserved the ordered layouts. Fifty JVM tests, 20 Python tests and Android lint passed. The scientific audit retains unresolved GIA and dictionary candidates, and the cut artwork manifest is ready for a validated graphics package. [Release notes and physical-device checklist](docs/RELEASE_0.5.4.md)

## v0.5.1 Advanced Gemstone Identification

The creator reported 28 passing, zero failed and five untested Build 14 checks and authorized advanced identification. Build 15 uses 436 GIA manual profiles, 473 Gemmo.eu rows and all 127 private chart records as scoped evidence without replacing the existing mineral catalog. Offline candidate replays covered Diamond, Corundum, Quartz, inconsistent measurements and incomplete evidence. The emulator verified the Atlas, Identify and SG calculator handoffs. Private data and the unresolved source audit remain local. Physical-device acceptance is open. [Release notes and physical-device checklist](docs/RELEASE_0.5.1.md)

## Dictionary keyword verification

Build 14 ran 56,251 distinct private searches against the actual offline Android dictionary. All 5,445 accepted keywords were searchable and 5,444 had local attribution. All 47 mandatory search probes, 33 Android UI probes and 473 protected baseline pairs passed. All 4,401 previous dictionary IDs and three populated preference stores survived the upgrade. The audit still lists 73,391 unresolved source rows for scientific and redistribution review. Physical-device acceptance remains open. [Verification procedure and limits](docs/DICTIONARY_KEYWORD_VERIFICATION.md)

## Supplemental dictionary acceptance

Build 13 adds offline references, structured scientific properties and explicit search match labels. The signed private emulator upgrade preserved populated preferences and all 4,397 existing dictionary IDs. Offline checks passed for Diamond properties and citations, Bort and Carbonado, mineral profile navigation and standard-build asset isolation. The offline Android definition suite passed all 49 probes. Both variants built, 44 JVM tests and 15 Python tests passed, and lint reported no issues. Physical-device acceptance remains open. [Scientific presentation and acceptance checklist](docs/DICTIONARY_SCIENTIFIC_PRESENTATION.md)

## Authorized local mineral dictionary

Build 12 indexes all local private mineral profiles and legacy names. The new research checkpoint separates scientific eligibility from source expression. [Integration and scope](docs/DICTIONARY_LOCAL_FACTS.md)


## Dictionary acceptance correction

The creator rejected build 10 after Diamond returned zero entries. The term was missing from the shipped dictionary. Build 11 adds the fundamentals batch, replaces the old reference index and adds the real-world Android acceptance suite. Physical-device acceptance remains open. [Acceptance correction](docs/DICTIONARY_ACCEPTANCE_BUILD11.md)


## Dictionary SQLite and recovery

The application uses disk-backed SQLite FTS and bounded pages. The catalog now contains 210 distributable terms. The three-source extraction and research decisions remain separate. [Pipeline and verification](docs/DICTIONARY_PIPELINE.md)


## Dictionary v0.3

The three-source staging inventory was structurally checked. The shared production dictionary now has 92 primary terms and 94 meanings. Local validation passed 44 JVM tests, 11 Python tests, Android lint and both internal builds. Comprehensive editorial validation remains open. [Audit and acceptance](docs/DICTIONARY_V03.md)


## Dictionary integration in progress

The existing glossary route now uses the shared dictionary catalog. The local staging audit covers all 3,982 candidates. The current implementation ships 80 reviewed entries across existing content and new authoring. The remaining 3,950 staging candidates await editorial review. [Integration and acceptance report](docs/DICTIONARY_INTEGRATION.md)


Internal checks passed 41 JVM tests, 11 Python tests and Android lint. Both signed debug variants passed asset isolation. The offline emulator verified the install over the prior candidate, the Aquamarine citation and profile round trip, the misnomer from global search and RI abbreviation lookup in the standard build.

## v0.5.0 Gemology Foundation

The creator rejected the previous v0.5.0 implementation on physical-device review. The corrected candidate is version code 10 and implements the approved scope revision. The next milestone awaits creator acceptance.

- Gemology opens the offline private Gem Property Atlas. All 127 GIA chart material rows are represented and 84 resolve to unique existing profiles.
- The five primary navigation destinations and the Discover Collection shortcut are preserved. Experimental laboratory routes are removed from production navigation.
- The Atlas uses a separate source-scoped projection. Mineral identities, legacy assets, and personal data stay in their existing stores.
- [Active roadmap](ROADMAP.md) · [Release notes](docs/RELEASE_0.5.0.md) · [Integration report](docs/GEM_PROPERTY_ATLAS.md)

## Gemology Foundation preview

- Baseline is [PR #9](https://github.com/roshanravan/MineralAtlas/pull/9) at commit `2cff43b`. The creator authorized completion of the milestone without a separate preview acceptance gate.

- Adds interactive educational lab tools and a workspace linking existing scientific tools. Adds four exact mass units to the existing converter.
- Local preview verification passed 32 Android JVM tests, four Python migration tests and Android lint. Both signed APKs passed asset checks.
- The supplied research archive remains local. No private staging data or database migration is included. [Integration audit and roadmap](docs/GEMOLOGY_INTEGRATION.md)

## v0.4.1 gemstone weight estimation

- Adds a searchable registry of 138 gemstone and material entries, including 43 sourced SG entries. Provides 17 calculable options across published empirical, spherical and ellipsoidal methods.
- Adds original top and side schematics, editable calculation history and source-aware copying and sharing.
- The local build passed 29 Android JVM tests, four migration tests and Android lint. Both APKs assembled and the private APK installed over v0.4.0 on an offline API 36 emulator with populated preference and identification-history files preserved.
- The unchanged private-catalog replay returned 36 Ruby Strict candidates, including two supported and 34 low-evidence candidates. Corundum placed first with Strong agreement. Beryl placed first in Emerald Strict. Physical-device acceptance is pending. [Methodology and acceptance](docs/WEIGHT_ESTIMATOR.md)

## v0.4.0 scientific toolkit

- Adds 12 offline tools and references, version code 6, and a direct comparison workflow from profiles, favorites and identification results.
- Reuses the accepted v0.3.1 scorer and database schema. [Toolkit methods, data attribution and acceptance checklist](docs/TOOLKIT.md)
- Four Python migration tests and 23 Android JVM tests passed. Android lint reported no issues. Both APKs assembled, verified with the v0.3.1 signing certificate, and retained the app ID. The private catalog and original photographs passed the byte-for-byte package audit.
- A read-only full-catalog replay kept Corundum first for ruby in Flexible (2,941 eligible) and Strict (36), and Beryl first for emerald in Flexible (2,949) and Strict (37). Both leading results achieved Strong agreement.
- Physical-device acceptance of v0.4.0 is pending.

## v0.3.1 identification refinement

- Adds weighted evidence classifications, a separate low-evidence view, an improved criteria editor and compact grid results.
- Adds a verified crystal-system overlay and sampled birefringence with provenance. Historical fields remain intact. [Scientific review](docs/SCIENTIFIC_REVIEW.md)
- Four Python migration tests and 16 Android JVM tests passed. Android lint reported no issues. Both debug APKs compile and share the v0.3.0 private APK's package ID and signing certificate.
- The API 36 emulator verified the offline private upgrade, preservation of populated preferences and saved sessions, the ruby replay, the compact grid and its detail dialog, and the standard build's missing-catalog state. The full-catalog replay used the packaged Kotlin matcher and the read-only database.
- Corundum ranked first in both modes with seven matches, no partial matches, no conflicts, no unavailable properties, and Strong agreement. Flexible retained 2,941 candidates (2,746 low-evidence) and Strict retained 36 (34 low-evidence).
- The creator reported that v0.3.1 passed all requested physical-device checks, including ruby and emerald, optical matching, compatibility modes, offline operation, session persistence and crystal-system normalization. [Methodology and acceptance checklist](docs/IDENTIFICATION.md)

## v0.3.0 scientific identification

- The creator confirmed the private app ran on a physical Android device. The controlled ruby case entered red, Mohs 9 ±0.1, vitreous, transparent, RI 1.765 ±0.005, uniaxial and negative. Corundum ranked first in Flexible (2,941 candidates) and Strict (36 candidates) with six matches, one partial RI match and no conflicts or unavailable properties. The result showed Partial agreement. The historical slots RIa 1.760 and RIb 1.768 are both within the reported uncertainty window.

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
