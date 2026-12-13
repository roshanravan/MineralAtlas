# Pocket Minerals legacy audit

The audit used the original SQLite file and extracted JPEGs in the local workspace. The original inputs were opened read-only. The files were present as loose extracts at the project root and in `MINdata/`. The expected `MINdata.zip` and `txt.zip` archives were absent. The local Access MDB was inventoried. An Access extraction driver was unavailable, so no Access-to-SQLite comparison was performed.

| SQLite table | Rows | Candidate key | Duplicate payloads excluding key |
| --- | ---: | --- | ---: |
| dbo_Minerals | 4,144 | MineralID | 0 |
| dbo_Varieties | 949 | VarietyID | 4 |
| dbo_CrystalClasses | 632 | CrystalClassID | 6 |
| dbo_Strunz | 387 | StrunzID | 0 |
| dbo_Elements | 69 | ElementID | 0 |
| dbo_Lusters | 29 | Lusterid | 0 |

SQLite returned `ok` on the source integrity check. The tables have no declared primary or foreign key constraints. Candidate keys had no nulls or duplicates. All populated variety-to-mineral and mineral-to-crystal keys resolved. Two mineral classification links were unresolved and were preserved in the raw payloads. The complete column inventory, types, missing-value counts, duplicate details and unresolved identifiers are in the private JSON report.

The observed raw Mohs endpoints extend from 0 to 10. The audit flagged 1,427 zero hardness endpoints, 10 zero density endpoints and five reversed density ranges. The raw density upper endpoint reaches 3,928 and requires review of scale or transcription. The importer reports density endpoints above 30 for review and preserves their values. One first-axis and one second-axis refractive-index range were reversed. The migration preserves raw values and excludes unusable endpoints or reversed pairs from the normalized ranges. A companion reference uses legacy terminology that needs scientific review before modernizing labels.

## Photographs

| Check | Result |
| --- | ---: |
| JPEG files | 1,642 |
| Mineral photo references | 1,676 |
| Distinct references | 1,676 |
| Matched references | 1,642 |
| Missing references | 34 |
| Orphaned JPEGs | 0 |
| Exact duplicate groups by SHA-256 | 0 |
| Strict JPEG decode failures | 9 |
| Private WebP thumbnails | 1,633 |

Eight files were unrecognized by Pillow and one additional JPEG was truncated during full decode. File presence and decode validity were evaluated separately. The private report records individual IDs and checksums. Thumbnail generation verified file checksums against the audit before converting them.

The local follow-up linked all 34 missing IDs to the corresponding mineral names. Eight damaged files had no recognizable JPEG start marker or matching prefix in another source photograph. The truncated image yielded a visually reviewed partial crop, kept as a separate PNG outside the asset folders. The source database and all source JPEGs matched their original audit checksums.

The historical Margarite result for a `corun` query came from the locality field. The source links no Corundum name or variety to Margarite. v0.2.0 ranks the Corundum name match first and labels the Margarite locality match.

## Supporting references

- `CC.txt` has 632 entries. All IDs agree with SQLite and one normalized system/class label differs.
- `Elements.txt` contains 69 symbols. The database repeats one symbol with conflicting labels and omits one symbol present in the text file.
- `Luster.txt` contains 30 classifications. It includes one ID absent from SQLite. The other 29 labels agree after whitespace normalization.
- The archived user manual describes the historical browsing, identification and GPS workflows. `PREFS.txt` and `GPSLOG.TXT` were inventoried and excluded from import. These files are local legacy settings and logs.

## Reproduction

Run the import in [README.md](../README.md). The generated report and database remain under the ignored `.local/` directory. The migrated database passed SQLite integrity and foreign-key validation, with 4,144 indexed mineral rows. Use `python tools/science/validate.py .local/private/science.sqlite` to recheck it independently.
