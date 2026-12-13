# MineralAtlas v0.5.0 corrected release candidate

The corrected Gemology Foundation keeps version name 0.5.0 and advances Android version code to 10. It replaces the rejected prototype-focused candidate with the owner-approved scope. Application ID and signing configuration are unchanged.

## Completed scope

- Dedicated Gemology tab among Discover, Explore, Identify, Gemology and Tools. Discover retains the Collection shortcut.
- The private Gem Property Atlas contains all 127 chart materials. Search by material, mineral name, variety or alias. Switch among Chart A, Chart B and the combined results.
- Expandable material cards and a sortable scientific table with configurable columns. Use inclusive numeric range filters for RI, SG, birefringence and Mohs hardness, and combine them with color, transparency, optical character, optic sign and crystal system.
- GIA chart and row attribution, exact existing profile links, and transfer of supported criteria to the existing identification screen.
- Existing stable tools and records remain available. Deferred and permanently removed prototype routes are absent from production navigation. Later approved core functions will appear when their milestones complete.

## Scientific scope and distribution

The private build contains the GIA projection, legacy SQLite and existing photographs. The standard build includes the reviewed Foundation resources while the restricted Atlas data remain private. This release records the reported chart scope alongside existing scientific data and preserves user stores. See the [source integration report](GEM_PROPERTY_ATLAS.md) and [approved roadmap](GEMOLOGY_ROADMAP.md).

## Physical-device acceptance

1. Install the signed private version code 10 APK over the previous v0.5.0 candidate. Verify favorites, themes, recent profiles, collections, weight estimates and identification history.
2. Enable airplane mode. Open Gemology and check 127 combined materials, 64 on Chart A and 63 on Chart B. Search for Sphene and open Titanite. Verify Chart B row attribution and the existing mineral profile link.
3. Switch to table mode and toggle a column. Sort by RI in both directions. Open the same row from a scientific table and a card.
4. Apply RI 1.75–1.78, Mohs hardness at least 9, and negative optic sign together. Verify the corundum entries and clear the filters. Repeat with SG, birefringence and categorical filters.
5. Open natural Corundum and transfer RI to Identify. Verify the submitted ranges can be reviewed and edited before searching. Check that synthetic corundum remains independently labeled.
6. Verify portrait and landscape layouts, Light, Dark, AMOLED and dynamic colors. Open Collection from Discover and try the stable estimator and glossary.
7. Confirm the standard APK does not display private chart records.

The corrected release remains pending creator acceptance. Earlier PRs remain independent review checkpoints.

## Dictionary acceptance addition

The next full candidate integrates the Gem & Mineral Dictionary through the existing glossary route. See the [staging audit, scientific limitations and acceptance checks](DICTIONARY_INTEGRATION.md).

The [v0.3 dictionary audit and acceptance checks](DICTIONARY_V03.md) extend the dictionary integration for the next full candidate.
