# Gem Property Atlas data integration

The corrected v0.5.0 candidate uses the privately supplied 1992 GIA Gem Property Charts A and B. The original two-page PDF SHA-256 matched the source inventory in MineralAtlas Scientific Resources v0.1.0. The chart staging CSV and SQLite table agree on the 127 row keys and extracted columns once empty strings and SQL NULL are treated as equivalent.

## Import and coverage

| Measure | Count |
| --- | ---: |
| Chart A entries | 64 |
| Chart B entries | 63 |
| Excluded material rows | 0 |
| Existing profile links | 84 |
| Nominal RI ranges or points | 121 |
| Specific gravity ranges or points | 123 |
| Birefringence ranges or points | 79 |
| Mohs hardness ranges or points | 126 |
| Color categories | 126 |
| Transparency categories | 125 |
| Optical character | 126 |
| Optic sign | 68 |
| Crystal system | 115 |

The original page layout was rendered and inspected. Numerical values were reviewed in their original columns and transcribed into a private import manifest. This corrected examples involving displaced digits, comma-decimal OCR, fractions, and asymmetric deviations. The importer stores intervals with numeric endpoints, retains deviation notation, and keeps comparisons inclusive. Material categories, natural minerals, synthetic growth methods, composites and manufactured materials retain separate chart identities. Color filters index visual chart marks across the printed swatch columns. The automated swatch interpretation does not encode relative commonness or modifying colors and remains subject to visual review.

Unique exact mineral names anchor profile links. Existing mineral aliases extend name search without changing either source identity. Material types with no exact species match remain independent entries. Comparing linked chart records to the legacy numerical spans found 73 overlapping and 10 disjoint RI entries, and 81 overlapping and two disjoint hardness entries. The two datasets retain their individual scope. SG was kept separate from legacy density. Identification transfer prefills accepted chart RI, birefringence or hardness as a user-reviewable criterion in the existing engine. It does not update the identification catalog or submit automatically.

## Exclusions and unresolved fields

All source rows appear in the Atlas. Unresolved fields remain outside numeric filters. These include separate RI spot readings and discrete pairs, three unresolved specific-gravity intervals and unreviewed RI variation cells. The local audit JSON identifies each affected row and reason, and lists exact-link failures and disjoint numerical spans. Blank source cells, the assembled-stone category, and absent optic sign on singly refractive materials remain blank where appropriate. Optical and transparency terms retain the chart's scope. Long-form chart commentary, detailed pleochroism, spectra, fluorescence and fracture descriptions await separate review. The source PDF and illustrations are never embedded.

## Rebuild and distribution

Use the reviewed local manifest with `python tools/science/build_private_atlas.py STAGING REVIEW LEGACY OUTPUT REPORT`. The importer verifies staging and review inventories, numeric bounds, unique chart identities and exact profile links. The generated asset is `gem_property_atlas.json` in the existing local private assets directory. The reviewed manifest and detailed audit remain local with the private resource package. The standard build has no chart asset. Its existing public Foundation catalog and stable tools continue to work offline. CI explicitly checks that the standard APK excludes the private chart projection, legacy SQLite and photographs.

No migration is required. The app reads the versioned chart asset without modifying the legacy SQLite file or personal stores. See [the release notes](RELEASE_0.5.0.md) for physical-device acceptance.
