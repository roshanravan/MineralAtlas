# Offline mineral identification

Quick Identification offers color, Mohs hardness, luster, transparency, streak and crystal system when the installed catalog has usable data. Advanced also offers cleavage quality, tenacity, habit, refractive index, optical character and optic sign. All criteria are optional. Switching modes keeps entered values and keeps advanced criteria active until cleared. Use existing observations or measurements and avoid damage from scratch or streak tests.

## Ranking and interpretation

- A point reading inside a recorded numerical interval or an observed interval completely contained in a recorded one is a match. An intersection without containment or a hit only after applying the entered tolerance is partial. Endpoints are inclusive. Blank tolerances default to 0.25 Mohs units and 0.005 for refractive index. A blank maximum uses the minimum as a point reading.
- For categorical observations, all selected terms present is a match. Some present is partial. A disjoint recorded set is a conflict. Unusable or absent source data is unavailable and supplies no evidence in either direction.
- Each match contributes twice its diagnostic weight and a partial match contributes once. A conflict subtracts twice its weight. Refractive index has weight 5. Mohs hardness, crystal system and optical character have 4. Optic sign has 3. Luster, transparency, streak, cleavage quality, tenacity and habit have 2. Color has 1. The score is used internally to rank property agreement.
- Strict mode excludes records with a conflict. Flexible mode keeps mixed evidence when at least one property agrees. Both modes retain records with only unavailable data and rank those below records with supporting evidence. Ties use fewer conflicts, more full matches, alphabetical name and stable record ID, in that order.
- Suggested checks compare the top two records with supporting evidence. A suggestion requires disjoint recorded categories or ranges separated by the default tolerance. It reports actual candidate differences, with the same specimen-care guidance. The algorithm does not produce identification probabilities.

## Private catalog coverage

The v0.3.0 release uses the existing dataset revision 1. Identification builds an in-memory view of 4,141 eligible catalog records from 4,144 named records. Explicit group records and recognized aggregate names are screened out for identification; the encyclopedia retains them. The absence of full modern taxonomy metadata means eligibility does not certify species status. The Identify screen reports coverage for the installed catalog.

| Property | Usable records | Legacy field and normalization |
| --- | ---: | --- |
| Color | 1,578 | Color; recognized colors, simple modifiers and lists |
| Mohs hardness | 3,423 | HardnessMin/Max; paired ordered endpoints in 1–10 |
| Luster | 3,913 | Luster resolves to the luster reference table; recognized labels only |
| Transparency | 2,378 | Opacity; simple transparent, translucent and opaque values or combinations |
| Streak | 2,718 | Streak; same controlled color vocabulary |
| Crystal system | 4,114 | Linked crystal class; explicit system with pseudo qualifiers removed |
| Cleavage quality | 1,342 | Cleavage; simple plane and recognized quality only |
| Tenacity | 462 | Tenacity; recognized terms only |
| Crystal habit | 216 | Habit; recognized simple descriptions only |
| Refractive index | 3,122 | RIa/b/c; valid complete slot ranges compared independently |
| Optical character | 3,243 | OpticalType; isotropic, uniaxial and biaxial |
| Optic sign | 2,617 | Sign; explicit plus or minus on a uniaxial or biaxial record |

Unparsed descriptions, reversed or incomplete endpoints, luster codes without a lookup, and qualified optical signs remain unavailable for identification. Density and specific gravity need an unambiguous measurement and source units. The optical directions of the RI slots are unverified. Birefringence needs paired measurements and is not derived from range endpoints. Fracture, magnetism, pleochroism, dispersion, fluorescence, and other gemological observations lack sufficiently structured and verified coverage for these filters. Source records and the migration schema are unchanged.

## Reference fixtures

Automated tests use small reference examples separate from the legacy database and synthetic examples for contradictory or missing evidence. Mohs examples for Diamond, Corundum, Beryl, Quartz, Topaz, Fluorite and Calcite use the [USGS gemstone reference](https://pubs.usgs.gov/gip/gemstones/mineral.html). Spinel, Zircon and Chrysoberyl draw from the [GIA Spinel guide](https://www.gia.edu/spinel-care-cleaning), [GIA Zircon reference](https://www.gia.edu/zircon) and [GIA Alexandrite guide](https://www.gia.edu/alexandrite-care-cleaning). Representative group members use independently cataloged [Schorl](https://www.handbookofmineralogy.org/pdfs/schorl.pdf), [Almandine](https://handbookofmineralogy.org/pdfs/almandine.pdf), [Forsterite](https://www.handbookofmineralogy.org/pdfs/forsterite.pdf), [Fluorapatite](https://handbookofmineralogy.org/pdfs/fluorapatite.pdf) and [Orthoclase](https://www.handbookofmineralogy.org/pdfs/orthoclase.pdf). These fixtures test matching behavior at known values and do not modify any production record.

## Physical-device acceptance checklist

1. Update over the existing v0.2.1 private APK and verify existing favorites, search history, recent minerals, layout and appearance.
2. In airplane mode, open Identify, enter multiple colors and a Mohs reading or interval, and confirm that switching Quick and Advanced preserves the input.
3. Enter a refractive index and a tolerance. Check that an invalid or reversed range displays an error and a blank field stays optional.
4. Compare Strict and Flexible for the same criteria. Check explanations for recorded values, tolerances, conflicts and unavailable properties.
5. Save, reopen, edit and repeat a session. Restart the app, then delete one session and clear the history with confirmation.
6. Check list and grid candidate views, favorite one result and open its encyclopedia profile.
7. Revisit name, variety, classification and locality searches, and test the gallery fit, pinch, double-tap and pan. Check launcher branding and all appearance modes.
8. Install the standard variant and verify the private-database notice and local history access.
