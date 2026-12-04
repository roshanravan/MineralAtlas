# MineralAtlas v0.5.0 — Gemology Foundation release candidate

The Foundation release candidate builds on the original [PR #9 preview](https://github.com/roshanravan/MineralAtlas/pull/9). It uses version code 8 and the existing Android app ID and signing configuration. Candidate APKs are local. Creator acceptance precedes later releases and public distribution.

## Capabilities

- The Gemology dashboard groups interactive labs, references and calculators and provides an entry to Atlas search. Discover also links directly to Atlas search.
- Atlas search combines existing mineral results, scoped scientific references, and relevant lab and tool routes. It indexes variety aliases, parent species, property titles and reference context. Existing Explore and Identify retain their established behavior.
- Mineral profiles cross-link to distinct reference records with attribution. The reference viewer shows published values, specimen scope, source issuer and edition, a precise source locator and a copyable URL. Related cases and species links work offline.
- The five preview laboratories remain available. Diamond proportions show a pinned comparison and a signed total-depth difference. Existing comparison, gemstone weight, RI, SG, periodic table, formula, unit, crystal and optics workflows remain accessible.
- Layouts use existing Material colors and accessible controls. The lab simulations are educational and separate from actual observations or grades.

## Data and provenance

| Dataset | Candidate statistics |
| --- | --- |
| Private legacy catalog | 4,144 named mineral records, 949 alternate names and 1,633 supported original photographs and thumbnails. Existing IDs and schema revision 1 remain intact. |
| Foundation reference revision `foundation-1` | 6 stable entities, 3 typed relationships, 9 scoped observations and 4 source records. Bundled in both variants. |
| Private archive intake | 69 members reviewed, 34 research tables with 12,483 staging rows. The 36 unresolved property conflicts remain on hold. |

The initial reference records include separately scoped ordinary and extraordinary RI, birefringence and SG on aquamarine studied from Mexico, RI and SG for an included spinel specimen, and RI and SG for titanium-coated tanzanite specimens. The coating topic uses original wording informed by the AGTA 16th edition. These references were checked against the institutional publications. They do not displace legacy measurements, assign grades, or add exclusions to the scorer. Species and varieties retain distinct stable keys. A scoped case link does not assert treatment throughout the variety. The legacy bridge resolves only a unique, exact existing species identity and leaves stored integer IDs in place.

[Mexican aquamarine study](https://www.gia.edu/gems-gemology/fall-2016-gemnews-aquamarine-new-primary-deposit-mexico) · [Spinel laboratory note](https://www.gia.edu/gems-gemology/winter-2014-labnotes-spinel-inclusion-in-spinel) · [Coated tanzanite laboratory note](https://www.gia.edu/gems-gemology/spring-2014-labnotes-titanium-coated-tanzanite) · [AGTA 16th edition](https://agta.org/wp-content/uploads/2024/04/16thEditionGemstoneInformationManual.pdf#page=7)

## Rebuild and migration

`python tools/science/build_foundation.py` validates the reviewed authoring records and checks the generated Android JSON projection for drift. Use `--write-android` after an approved data change. Use `--sqlite .local/foundation.sqlite` with a fresh output path to produce a normalized SQLite snapshot and validate database integrity and foreign keys. Add `--legacy .local/private-v02/science.sqlite` to verify the exact bridge anchors read-only. The Python suite checks canonical projection, reproducible SQLite bytes in the same environment and rejection of restricted, malformed and unresolved input.

The app reads the small generated JSON projection offline. Foundation data have a version independent of legacy SQLite and personal preferences. This candidate uses build-time reference distribution. User-installed external packs, their authentication, activation and rollback follow the [Resource Pack design](RESOURCE_PACK_SPECIFICATION.md). There is no user data migration or rewrite of the legacy scientific SQLite database in this release. Private research SQLite, source documents, worksheets and staged rows remain local. See the [resource audit](GEMOLOGY_INTEGRATION.md).

## Verification

Local validation passed 34 Android JVM tests, eight Python tests and Android lint. The private catalog bridge verified all three species anchors against the existing SQLite file in read-only mode. The prior identification fixtures and estimator tests remain in the suite. The [candidate review](https://github.com/roshanravan/MineralAtlas/pulls) records emulator, signing and hosted check results.

## Known limitations

The initial library is deliberately small. Restricted GIA and AGTA charts, privately mined Gemmo.eu observations and appraisal data were not bundled. Official grading, measured spectroscopy, broad treatment/inclusion lookups and appraisal workflows follow their scheduled releases. Search crawls the installed reference and mineral indexes, not private source documents. The standard build includes the reviewed Foundation snapshot and tools, while legacy mineral profiles and photographs require the private build.

## Acceptance checklist

1. Install the signed private v0.5.0 APK over the current private build. Verify favorites, settings, recent minerals, identification sessions and weight-estimate history.
2. In airplane mode, open Atlas search from Discover and Gemology. Search Aquamarine, Beryl, a property and a tool. Open the scientific record, inspect the citation, follow its parent to the existing mineral profile, then follow the sourced-evidence link back.
3. Open the tanzanite case and coating topic. Confirm the material and disclosure scope. Verify both APKs show the bundled references without network access.
4. Test all five lab entry points, pin and clear a diamond comparison, move the spectrum marker, and confirm simulations remain marked educational. Check calculator results and identification list/grid explanations.
5. Repeat the pinned Ruby Strict and Emerald Strict cases. Check on-device typography, keyboard, touch targets, portrait and landscape, System, Light, Dark, AMOLED and dynamic colors.
