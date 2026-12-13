# Offline mineral identification

Quick Identification offers color, Mohs hardness, luster, transparency, streak and crystal classification. Advanced adds cleavage quality, tenacity, habit, refractive index, birefringence, optical character and optic sign. All criteria are optional. Switching modes keeps entered values and keeps advanced criteria active until cleared. Use existing observations or measurements and avoid damage from scratch or streak tests.

## Ranking and interpretation

A measured point and a measured interval carry different information. A point supports a record when its uncertainty window intersects any recorded interval, including either endpoint. An observed interval fully contained in one reference interval is a match. An observed interval that intersects a reference only in part or only after expanding by tolerance is partial. Comparisons use a small floating-point allowance of 10⁻⁹. A blank maximum forms a point. Default tolerances are 0.25 Mohs, 0.005 RI and 0.001 birefringence. Enter zero for an exact comparison. The historical RIa, RIb and RIc slots are compared separately. Their optical directions are unassigned, and gaps between the slots are preserved.

Categorical matches require all selected terms for full support or at least one for partial support. Disjoint verified values count as conflicts. Missing, unusable, or out-of-scope reference data gives zero evidence. Supplemental sample ranges can support compatibility within their measured bounds. Outside those bounds the result is unavailable.

Diagnostic weights live in the `Diagnostic` definitions. RI and birefringence have weight 6. Hardness, crystal classification and optical character have 4. Optic sign has 3. Luster, transparency, streak, cleavage quality, tenacity and habit have 2. Color has 1. Full matches contribute their weight and partial matches half, relative to the sum of weights of all selected properties. Comparable coverage is the sum of available weights divided by that same selected weight. The app displays comparable counts. The score ranks evidence and has no statistical interpretation.

| Classification | Rule, evaluated in order |
| --- | --- |
| Incompatible | A verified conflict and no supporting properties. Excluded in both modes. |
| Mixed evidence | At least one verified conflict and at least one supporting property. Excluded in Strict. |
| Insufficient evidence | No support, one supporting property out of three or more, or weighted support below 30%. |
| Strong agreement | At least three comparable properties and two full matches, with at least 80% coverage and 80% weighted support. |
| Good agreement | At least two comparable properties, at least two-thirds coverage and at least 60% weighted support. |
| Partial agreement | Remaining candidates with support and no conflict. |

The supported list precedes the low-evidence group. The latter includes insufficient cases and mixed cases with fewer than two supporting properties or a non-positive net score. Within each group, results sort by agreement tier, then net score (full support minus full conflict weight), fewer conflicts, more comparable properties, more full matches, normalized name and record ID. The group control gives access to every eligible result. Suggested checks compare the leading supported candidates. Unused nondestructive observations with disjoint reference values take priority, starting with RI, birefringence, optical character and optic sign. A numerical recommendation requires separation even after expanding both ranges by their default measurement tolerance.

## Private catalog coverage

The v0.3.1 release uses the existing dataset revision 1. Identification builds an in-memory view of 4,141 eligible catalog records from 4,144 named records. Explicit group records and recognized aggregate names are screened out for identification; the encyclopedia retains them. The absence of full modern taxonomy metadata means eligibility does not certify species status. The Identify screen reports coverage for the installed catalog.

| Property | Usable records | Legacy field and normalization |
| --- | ---: | --- |
| Color | 1,578 | Color; recognized colors, simple modifiers and lists |
| Mohs hardness | 3,423 | HardnessMin/Max; paired ordered endpoints in 1–10 |
| Luster | 3,913 | Luster resolves to the luster reference table; recognized labels only |
| Transparency | 2,378 | Opacity; simple transparent, translucent and opaque values or combinations |
| Streak | 2,718 | Streak; same controlled color vocabulary |
| Crystal classification | 12 | Individually verified overlay; unresolved historical labels remain visible in profiles |
| Birefringence | 2 | Measured supplemental samples with limited scope |
| Cleavage quality | 1,342 | Cleavage; simple plane and recognized quality only |
| Tenacity | 462 | Tenacity; recognized terms only |
| Crystal habit | 216 | Habit; recognized simple descriptions only |
| Refractive index | 3,122 | RIa/b/c; valid complete slot ranges compared independently |
| Optical character | 3,243 | OpticalType; isotropic, uniaxial and biaxial |
| Optic sign | 2,617 | Sign; explicit plus or minus on a uniaxial or biaxial record |

Unparsed descriptions, reversed or incomplete endpoints, luster codes without a lookup, and qualified optical signs remain unavailable for identification. Density and specific gravity need an unambiguous measurement and source units. The optical directions of the RI slots are unverified. Birefringence is taken from published measurements. The unassigned historical slots supply no birefringence values. Fracture, magnetism, pleochroism, dispersion, fluorescence, and other gemological observations lack sufficiently structured and verified coverage for these filters. Source records and the migration schema are unchanged.

## Reference fixtures

Automated tests use small reference examples separate from the legacy database and synthetic examples for contradictory or missing evidence. Mohs examples for Diamond, Corundum, Beryl, Quartz, Topaz, Fluorite and Calcite use the [USGS gemstone reference](https://pubs.usgs.gov/gip/gemstones/mineral.html). Spinel, Zircon and Chrysoberyl draw from the [GIA Spinel guide](https://www.gia.edu/spinel-care-cleaning), [GIA Zircon reference](https://www.gia.edu/zircon) and [GIA Alexandrite guide](https://www.gia.edu/alexandrite-care-cleaning). Representative group members use independently cataloged [Schorl](https://www.handbookofmineralogy.org/pdfs/schorl.pdf), [Almandine](https://handbookofmineralogy.org/pdfs/almandine.pdf), [Forsterite](https://www.handbookofmineralogy.org/pdfs/forsterite.pdf), [Fluorapatite](https://handbookofmineralogy.org/pdfs/fluorapatite.pdf) and [Orthoclase](https://www.handbookofmineralogy.org/pdfs/orthoclase.pdf). These fixtures test matching behavior at known values and do not modify any production record.

## Controlled ruby regression

Both runs used red, Mohs 9 ±0.1, vitreous, transparent, RI 1.765 ±0.005, uniaxial and negative. The RI window 1.760–1.770 includes both recorded slots, RIa 1.760 and RIb 1.768.

| Version and verification | Flexible | Strict | Corundum evidence |
| --- | ---: | ---: | --- |
| v0.3.0, creator physical-device report | 2,941 | 36 | First in both. Six matches, one partial, zero conflicts, zero unavailable. Partial agreement. |
| v0.3.1, full-catalog Kotlin replay plus offline API 36 emulator | 2,941 | 36 | First in both. Seven matches, zero partial, zero conflicts, zero unavailable. Strong agreement. |

The JVM suite checks inclusive boundaries, point and interval semantics, floating-point tolerance, invalid and empty criteria, missing and conflicting data, stable rankings, agreement tiers, sample-scoped birefringence and crystal provenance. The offline emulator exercised a private in-place upgrade with populated preferences and saved sessions, the controlled ruby criteria and grid/list evidence access. Python migration tests check relationship integrity, raw preservation and reproducibility. Classification on these cases measures behavior under the current data and rules. Physical acceptance and broader laboratory validation remain pending.

## Physical-device acceptance checklist

1. Update over the existing v0.3.0 private APK and verify existing favorites, search history, recent minerals, saved identification sessions, layout and appearance.
2. In airplane mode, open Identify, enter multiple colors and a Mohs reading or interval, and confirm that switching Quick and Advanced preserves the input.
3. Enter a refractive index and a tolerance. Check that an invalid or reversed range displays an error and a blank field stays optional.
4. Repeat the controlled ruby case in Strict and Flexible. Reveal low-evidence candidates and verify the sticky Find button above the keyboard and navigation controls. Check explanations for recorded values, tolerances, conflicts and unavailable properties.
5. Save, reopen, edit and repeat a session. Restart the app, then delete one session and clear the history with confirmation.
6. Check the responsive candidate grid and its Match details dialog. In the list, favorite a result and open its profile. Verify Corundum shows Trigonal plus its historical entry, and try single/range birefringence.
7. Revisit name, variety, classification and locality searches, and test the gallery fit, pinch, double-tap and pan. Check launcher branding and all appearance modes.
8. Install the standard variant and verify the private-database notice and local history access.
