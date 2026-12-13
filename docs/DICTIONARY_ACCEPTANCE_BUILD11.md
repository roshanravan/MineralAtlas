# v0.5.0 dictionary acceptance correction

On build 10, a fresh search for Diamond under All categories, All statuses and A–Z returned zero entries. The term was absent from the dictionary seed even though the private mineral catalog contains the Diamond profile. An in-place update also needs a reference database version change so existing phones reseed the index. The app ID, signing configuration and user storage locations are unchanged.

Build 11 replaces the generated dictionary tables while keeping canonical IDs. The independently worded fundamentals batch spans mineral species, varieties, gem materials, treatments, cutting, optics, physical properties and crystallography. It supplies a profile target only when the catalog has a suitable existing identity. Group and aggregate terms such as Garnet, Tourmaline and Nephrite retain their own definitions. The local mineral catalog was used read-only to verify exact target names. Its raw records, private sources and source-page definitions remain outside the distributable dictionary. The full mineral catalog does not become an automatically published compilation.

Sources for cross-checks include [IMA nomenclature](https://cnmnc.units.it/index.php), the [GIA Gem Encyclopedia](https://www.gia.edu/gem-encyclopedia), [GIA jade description](https://www.gia.edu/jade-description) and [GIA treatments](https://www.gia.edu/gem-treatment). The owner-supplied dictionaries remain private research references.

## Android acceptance gate

Install the signed private APK over build 10. Verify preferences, favorites, saved bookmarks, identification sessions and weight history. In airplane mode, open Gemology and the Gem & Mineral Dictionary and confirm the result count with filters clear. Run `tools/science/android_dictionary_acceptance.py` against the open dictionary screen. It requires observable definition text for all 44 requested terms and covers abbreviation, spelling, prefix, typo and synonym probes. Open Diamond, follow the existing profile, then reopen the definition from the profile. Confirm the Diamond terminology and Misleading status filters, and check that the private Gem Property Atlas remains available. Preserve the detailed Android report outside Git.

Dictionary coverage remains curated. The 4,144-row private science catalog and the privately staged dictionary compilations have separate coverage and publication rules. Pending subjects and publication status remain in [the research pipeline report](DICTIONARY_PIPELINE.md).
