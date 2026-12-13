# Dictionary SQLite and research continuation

The application stores the distributable dictionary in its own SQLite reference file. The first dictionary access transactionally seeds reviewed definitions and 118 entries generated from the app's existing public element facts. These entries are independently worded and cite IUPAC. The prior 92 canonical terms and their meanings, links and bookmarks retain their identifiers. The production catalog contains 210 terms and 212 meanings. Gemology and Tools share the same store.

FTS4 indexes headwords, aliases, related terms and definitions. SQL ranks canonical and alias matches, applies category, status, initial and bookmark filters, and returns at most 60 summaries to the dictionary screen. Entry details are fetched individually. The versioned reference database can be rebuilt independently of personal preferences. Typo fallback is bounded and covers one edit after the first two characters.

## Resume the private pipeline

Use the local third-edition PDF, v0.3 staging SQLite and legacy mineral catalog. Install PyPDF2 in the processing environment if absent. Outputs belong under the ignored .local directory.

```powershell
python tools/science/process_dictionary_research.py $pdf $stagingDb $legacyDb .local/dictionary-recovery-v2.sqlite .local/artifacts/dictionary-processing-report.json
```

Each page batch commits extracted boundaries and a checkpoint together. Restarting the command skips completed pages. The checkpoint is tied to all three input hashes and the layout algorithm version. A second extraction pass inspects typed PDF positions and split bold semicolons. It compares same-page occurrences against staging, preserving repeated senses and preserving restricted extracted text exclusively in the checkpoint. The structural decisions, source pages, duplicate-text flags, and tentative mineral, synonym, abbreviation and cross-reference edges are queryable locally. Lexical matches do not become production identity links. The available Shipley extractions are compared from staging. Re-extraction of the Shipley PDFs and manual resolution of uncertain source text remain separate tasks.

Production eligibility requires independently verified scientific facts and redistribution clearance. Private source compilations, continuation text, unresolved names and heuristics remain outside the APKs. The periodic-table expansion follows existing distributable reference data. Source PDF matches neither establish exhaustive recovery nor grant rights to release the dictionaries wholesale.

## Scale verification

`tools/science/build_dictionary_scale_fixture.py` builds a separate synthetic database from a verified SQLite template. The fixture is used only on a local emulator and must never be packaged. The local measurements record Android process PSS, cold app starts and indexed SQLite query timings separately. The private acceptance APK and roadmap remain gated by creator approval.
