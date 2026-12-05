# Dictionary keyword verification

Build 14 runs query verification against the real offline DictionaryStore. The debug instrumentation reads query batches from the application sandbox, calls the same Kotlin page operation as the dictionary UI and returns the ordered result IDs. The host reads a snapshot of the corresponding app database for definitions, provenance and relationships. Instrumentation is available in debug builds.

## Standard and private runs

Run from the repository root with a dedicated Android emulator and an APK signed for that emulator's existing installation. The audit disables the emulator's network and leaves it disabled.

```powershell
python tools/science/verify_dictionary_coverage.py --adb <adb-path> --serial emulator-5580 --apk <standard-apk> --output .local/coverage-standard --baseline tools/science/dictionary_standard_baseline.json --require-pass
python tools/science/verify_dictionary_coverage.py --adb <adb-path> --serial emulator-5580 --apk <private-apk> --output .local/coverage-private --private-root .local --baseline tools/science/dictionary_standard_baseline.json --require-pass
```

The private run uses the previous local-facts checkpoint, private mineral SQLite database and supplied scientific package SQLite database. Generate the checkpoint from the original staging package with `tools/science/build_dictionary_local_facts.py`. Original dictionary metadata is retained at the edition, record and PDF page levels. Laboratory, chart, treatment, cutting, Gemmo and appraisal material or term fields come from their structured extractions. Text blocks, numerical measurements, jurisdiction size codes and other fields that do not identify dictionary concepts are excluded from the keyword denominator. A source candidate with a matching spelling remains open until its scientific sense and reuse eligibility are reconciled.

Search requests are deduplicated and committed to the local checkpoint in batches keyed by APK SHA-256 and query options. A rerun resumes from completed batches. The line-level audit reports, per-source coverage and summary stay local for private runs. GitHub Actions runs the standard catalog independently and fails on a mandatory probe or a protected entry, alias, definition or declared relationship regression. The Python report tests verify candidate normalization and distinguish exact homonyms from incidental text hits.

## Search and scientific scope

The summary measures scientifically accepted, attributable keywords as a share of accepted keywords. The raw research candidate rows, unresolved senses, duplicates and invalid extractions are tracked separately. A match in an unrelated description cannot satisfy a keyword. For an exact homonym, distinct scientific records can occupy contiguous exact positions. The variants report uses the first 20 results for prefix, fragment, spelling and definition probes. Generated plural and typo probes are diagnostic. A generated string can coincide with a different real name or have no legitimate plural.

The correction pass adds local references to established optics and mineralogy terms, provides authored definitions for missing foundational queries, and corrects Android spelling fallback for stable numeric-profile entries. Scientific questions, unverified source wording, broader aliases and redistribution restrictions remain individually logged for review.

## Android interface

After the production audit, open Gemology, then Gem & Mineral Dictionary on the offline emulator. Run the existing UI suite and the supplemental terminology checks:

```powershell
python tools/science/android_dictionary_acceptance.py --adb <adb-path> --serial emulator-5580 --report .local/dictionary-core-ui.json
python tools/science/android_dictionary_acceptance.py --adb <adb-path> --serial emulator-5580 --report .local/dictionary-supplemental-ui.json --supplemental
```

On a physical device, install over the prior private build and confirm bookmark and profile navigation. Search Diamond, Ballas, HPHT, Flux growth and Oriental emerald. Compare an exact name with related terminology, open a local citation and confirm it works in airplane mode.
