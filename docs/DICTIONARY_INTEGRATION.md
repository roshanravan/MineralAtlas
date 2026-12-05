# Gem & Mineral Dictionary integration

The existing Glossary route now opens the Gem & Mineral Dictionary, and Optical Properties opens a filtered view of the same catalog. Global Atlas Search surfaces dictionary results. Contextual links originate from mineral profiles, identification, the Gem Property Atlas, calculators and scientific references. The dictionary is part of the full milestone candidate and has no separate release.

## Staging and scientific review

The complete seven-member archive was inspected locally. The staging SQLite integrity check passed. The CSV and SQLite candidate inventories and metadata matched. The source text contains 216 consecutive PDF pages. The parser uses heuristic line breaks, quotes and text references. These are review signals rather than certified definitions, identity links or current usage. Candidate IDs and PDF page numbers in the local audit refer to the supplied extraction.

| Measure | Count |
| --- | ---: |
| Candidates structurally processed | 3,982 |
| Main and addendum candidates | 3,937 and 45 |
| Distinct normalized headwords | 3,937 |
| Candidate rows used as reviewed attribution | 32 |
| Staging candidates awaiting editorial review | 3,950 |
| Unique app entries | 80 |
| Existing entries retained and integrated | 42 |
| Newly authored entries | 38 |
| Supplementary entries merged into canonical definitions | 1 |
| Published historical entries | 4 |
| Published misleading-name entries | 3 |
| Curated entry-to-entry links | 51 |
| Dictionary-to-profile relationships | 24 across 11 verified existing profile names |

Historical and misleading terms are marked independently of the category. The Doublet entry combines general coverage with the historical addendum context and points to both source pages. Birefringence preserves the modern measurement meaning and now cites the historical source separately. Modern definitions and variety identities use established gemological references where possible. Profile links are curated by material meaning. The 111 staged literal name matches were excluded as automatic joins.

## Outstanding review

The records awaiting editorial review need independent wording, source-specific sense separation, scientific context and a decision on whether to publish. These include 82 candidates flagged for possible merged headword and definition text. Among 1,323 extracted reference candidates, 898 have a staging target, including eight self-links, and 425 lack a target. The 51 curated dictionary links are independently authored and validated against canonical entries. Of 105 staging misnomer candidates, three reviewed misleading terms are in this build. The source also offers 268 pronunciation candidates, which have not been adopted wholesale.

The private staging package and historical definition text stay outside Git and both APK variants. Page numbers are one-based PDF locations. The source extraction and authorship do not establish a redistribution license for Shipley's text, editorial material or illustrations. The app ships independently written definitions, citations and reviewed metadata. The row-by-row audit remains under the workspace's ignored local artifacts directory.

## Acceptance checks for the full milestone

1. Open the dictionary from both Gemology and Tools with airplane mode enabled. Search `RI`, `mother-of-pearl`, `aquamarine` and `chromium`. Verify exact terms and aliases appear ahead of definition matches.
2. Clear the query, select an initial and category, then check counts, expanded definitions and source page labels. Verify Balas ruby and Quartz topaz show misleading-name status.
3. Follow Aquamarine to Beryl, return to the definition, open the existing Beryl profile and use its Dictionary entries section to return.
4. Check contextual definition links in Identify, the private chart Atlas and the existing calculators. Verify legacy preferences, history, signing compatibility and private chart separation.
5. Check the dictionary in Light, Dark, AMOLED and dynamic colors, with large text and in landscape. The result list and alphabet should remain scrollable.

## Internal verification

41 JVM tests, 11 Python tests, Android lint and both signed debug builds passed. The existing private SQLite, original photography and chart resource were preserved. Both APKs omit all dictionary staging members. Installation on the offline API 36 emulator preserved the populated personal, identification and weight-estimate stores byte for byte. The emulator verified Aquamarine attribution, bidirectional Beryl links, related-term back navigation, a misleading term from global search and RI abbreviation lookup in the standard build. No dictionary-only APK was released.
