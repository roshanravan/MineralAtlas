# MineralAtlas v0.5.0 — Gemology Foundation release candidate

The Foundation release candidate builds on the original [PR #9 preview](https://github.com/roshanravan/MineralAtlas/pull/9). It uses version code 9 and the existing Android app ID and signing configuration. The creator rejected the first candidate on physical-device review. This revised candidate retains the same milestone and advances the Android version code for an in-place upgrade. Candidate APKs are local. Creator acceptance precedes later releases and public distribution.

## Acceptance revision

- Gemology now has its own bottom tab. Discover opens Atlas search and Collection directly. Other top-level screens share the same Atlas search action. Explore and Identify retain their specialized workflows.
- An adaptive dashboard groups compact illustrated lab cards and existing calculators. Laboratory and calculator symbols are original vector-style Canvas graphics.
- Spectroscopy plots published marker positions on a violet-to-red wavelength axis with numeric ticks. Compare two gemstone band sets, enter a precise wavelength, or select a marker. Expand band explanations and follow the reference to the corresponding legacy profile. Synthetic transmission and absorbance plots support an independent pinned overlay, with separate labels and units.
- Colored gemstones uses original faceted color illustrations, graphical hue, tone and saturation controls, up to three visible pinned colors, descriptive hue modifiers and cited material context. It is a screen-color model.
- Diamond Proportions preserves its overlay and adds a precise input mode. Inclusion Plotting retains coordinate controls and reports the feature count. Treatments links its search to the cited coating reference.
- Existing identification, comparison, gemstone weight, periodic table, unit conversion, optics, crystallography and other tools remain accessible.

## Data and provenance

| Dataset | Candidate statistics |
| --- | --- |
| Private legacy catalog | 4,144 named mineral records, 949 alternate names and 1,633 supported original photographs and thumbnails. Existing IDs and schema revision 1 remain intact. |
| Foundation reference revision `foundation-2` | 8 stable entities, 4 typed relationships, 17 scoped observations and 5 source records. Bundled in both variants. |
| Private archive intake | 69 members reviewed, 34 research tables with 12,483 staging rows. The 36 unresolved property conflicts remain on hold. |

The initial reference records include separately scoped ordinary and extraordinary RI, birefringence and SG on aquamarine studied from Mexico, RI and SG for an included spinel specimen, and RI and SG for titanium-coated tanzanite specimens. The added GIA observations include five reported absorption-band entries for Mexican aquamarine and three for ruby. The near-infrared entry remains in reference detail outside the visible plot. Marker heights represent display lanes rather than intensity. The coating topic uses original wording informed by the AGTA 16th edition. These references were checked against the institutional publications. They do not displace legacy measurements, assign grades, or add exclusions to the scorer. Species and varieties retain distinct stable keys. A scoped case link does not assert treatment throughout the variety. The legacy bridge resolves only a unique, exact existing species identity and leaves stored integer IDs in place.

[Mexican aquamarine study](https://www.gia.edu/gems-gemology/fall-2016-gemnews-aquamarine-new-primary-deposit-mexico) · [Spinel laboratory note](https://www.gia.edu/gems-gemology/winter-2014-labnotes-spinel-inclusion-in-spinel) · [Coated tanzanite laboratory note](https://www.gia.edu/gems-gemology/spring-2014-labnotes-titanium-coated-tanzanite) · [GIA ruby absorption, Figure 4](https://www.gia.edu/gems-gemology/winter-2019-analytical-methods-geographic-origin-determination-gemstones) · [GIA color terminology](https://www.gia.edu/gia-news-research/value-factors-design-cut-quality-colored-gemstone-value-factors) · [AGTA 16th edition](https://agta.org/wp-content/uploads/2024/04/16thEditionGemstoneInformationManual.pdf#page=7)

## Rebuild and migration

`python tools/science/build_foundation.py` validates the reviewed authoring records and checks the generated Android JSON projection for drift. Use `--write-android` after an approved data change. Use `--sqlite .local/foundation.sqlite` with a fresh output path to produce a normalized SQLite snapshot and validate database integrity and foreign keys. Add `--legacy .local/private-v02/science.sqlite` to verify the exact bridge anchors read-only. The Python suite checks canonical projection, reproducible SQLite bytes in the same environment and rejection of restricted, malformed and unresolved input.

The app reads the small generated JSON projection offline. Foundation data have a version independent of legacy SQLite and personal preferences. This candidate uses build-time reference distribution. User-installed external packs, their authentication, activation and rollback follow the [Resource Pack design](RESOURCE_PACK_SPECIFICATION.md). There is no user data migration or rewrite of the legacy scientific SQLite database in this release. Private research SQLite, source documents, worksheets and staged rows remain local. See the [resource audit](GEMOLOGY_INTEGRATION.md).

## Verification

Local validation passed 36 Android JVM tests, nine Python tests and Android lint. The private catalog bridge verified all four species anchors against the existing SQLite file in read-only mode. The prior identification fixtures and estimator tests remain in the suite. The [candidate review](https://github.com/roshanravan/MineralAtlas/pulls) records emulator, signing and hosted check results.

## Known limitations

The initial library is deliberately small. Restricted GIA and AGTA charts, privately mined Gemmo.eu observations and appraisal data were not bundled. No full calibrated specimen traces are bundled. Published markers describe wavelength positions or intervals only. Official grading, measured trace overlays, broad treatment/inclusion lookups and appraisal workflows follow their scheduled releases. Search crawls the installed reference and mineral indexes, not private source documents. The standard build includes the reviewed Foundation snapshot and tools, while legacy mineral profiles and photographs require the private build.

## Acceptance checklist

1. Install the signed private v0.5.0 APK over the current private build. Verify favorites, settings, recent minerals, identification sessions and weight-estimate history.
2. In airplane mode, open Collection from Discover and use the Gemology bottom tab. Open Atlas search from Discover and the toolbar. Search Aquamarine, Beryl, a property and a tool. Open the scientific record, inspect the citation, follow its parent to the existing mineral profile, then follow the sourced-evidence link back.
3. Open the tanzanite case and coating topic. Confirm the material and disclosure scope. Verify both APKs show the bundled references without network access.
4. Test all five lab entry points. Enter a precise diamond proportion and compare it. Overlay Aquamarine and Ruby spectral markers, enter 575.25 nm, inspect the 805–815 nm entry outside the plot, and switch the simulation between Transmission and Absorbance. Compare pinned faceted color observations. Confirm simulations remain marked educational. Check calculator results and identification list/grid explanations.
5. Repeat the pinned Ruby Strict and Emerald Strict cases. Check on-device typography, keyboard, touch targets, portrait and landscape, System, Light, Dark, AMOLED and dynamic colors.
