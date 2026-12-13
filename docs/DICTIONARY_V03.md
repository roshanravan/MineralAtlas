# Dictionary v0.3 integration audit

The v0.3 archive supersedes the previously supplied extraction. The earlier production definitions and identifiers remain in use. The archive instructions and extractor are research documentation. The extractor was inspected without running its external input or write paths.

## Research inventory

| Check | Count |
| --- | ---: |
| Consolidated staging keys structurally classified | 24,129 |
| Original Shipley source records | 3,982 |
| Fourth-edition Shipley source records | 5,504 |
| Manutchehr-Danai 2009 source records | 23,772 |
| Distinct 2009 normalized headwords | 21,553 |
| 2009 keys absent from the two Shipley sources | 18,553 |
| 2009 keys shared with the older sources | 3,000 |
| 2009 source-page records | 1,030 |
| Mineral-name match candidates | 536 |
| Appendix caption occurrences | 80 |
| Consolidated keys excluded by obvious artifact rules | 2 |
| Consolidated keys that matched an existing headword structurally | 72 |
| Other keys queued before selected editorial decisions | 24,055 |
| Keys awaiting editorial review after selected decisions | 24,040 |

The SQLite integrity check, CSV parity, three-source inventory and FTS probe passed. The local third-edition original PDF matches the staging SHA-256. The Shipley PDFs are also locally available. The parser splits at bold semicolons and uses column coordinates. Missed headwords and contaminated continuations are possible. Across all sources, structural checks flagged 31 long headword or continuation candidates and two headwords with no searchable characters. Twelve additions correspond to 13 staging keys because two source spellings normalize to the same reviewed term. The review queue does not certify scientific equivalence, synonymy or complete recovery. The original PDFs are available for future page-by-page reconciliation.

The local appendix inventory contains all 80 indexed caption occurrences, PDF pages, possible application areas, and extraction and rights flags. Equivalent-table coverage and distinct table identities require visual verification. Neither caption text nor illustrations are packaged. No deferred modules were activated.

## Production reconciliation

| Measure | Count |
| --- | ---: |
| Existing stable terms preserved | 80 |
| Independently authored new terms | 12 |
| Existing terms enriched with a distinct sense or citations and relationships | 7 |
| Existing primary definitions replaced | 0 |
| New alternative spellings | 2 |
| New abbreviations | 2 |
| New primary terms merged with a historical duplicate | 0 |
| Existing historically labeled entries retained | 4 |
| Existing misleading-name entries retained | 3 |
| New automatic mineral relationships | 0 |
| Production headwords | 92 |
| Production meanings | 94 |
| Validated related-term links | 72 total, 21 added |
| Curated mineral profile links | 24 preserved |

Saturation has separate color and solution-chemistry meanings. Doublet preserves the assembled-gem definition and adds a spectroscopy meaning. The Critical angle entry avoids the illustration-contaminated duplicate. The existing Atlas and profile relationships are untouched. Production 2009 citations identify the author, edition and one-based PDF page. Unreviewed candidate definitions, source text, PDFs, caption files and the staging database remain private.

## App behavior and limits

The shared dictionary now supports multiple categories, terminology-status filtering, one-edit fallback, bookmarks, Copy and Share. Gemology and Tools use the same route and preferences. The 2009 color terms are available in the dictionary while the standalone color reference remains gated by the roadmap.

Search uses a compact in-memory postings index, an exact-name lookup, and a lazy list that exposes up to 60 more rows at a time. Index building and matching for the dictionary screen run off the UI thread. The curated catalog still loads into memory. 25,000 synthetic entries exercise indexing and search semantics. A disk-backed, paged production catalog and device memory testing at full editorial scale remain outstanding. The production terms are compiled into the app, so there is no separate dictionary database file size. A local Java benchmark using 25,000 synthetic entries measured index construction at 1.25 seconds, approximately 21.7 MiB of additional live heap, and warmed exact-alias lookups at 0.032 ms median and 0.157 ms at the 95th percentile. Figures are host measurements and exclude screen rendering.

## Next full milestone acceptance

Open the same dictionary from Gemology and Tools. Search for `gemmology`, `TIR`, `aquamarne` and a definition keyword. Filter misleading terminology, open the two senses of Saturation or Doublet and verify the edition and PDF-page labels. Save an entry, restart the app, open it from Bookmarks, then remove it. Try Copy and Share. Repeat in airplane mode and verify the existing Atlas, Identify, calculator, profile, preferences and history routes. Test larger fonts and the existing appearance modes.

## Automated verification

44 JVM tests and 11 Python tests passed locally. Android lint found no issues. Signed standard and private builds were assembled for internal verification only.
