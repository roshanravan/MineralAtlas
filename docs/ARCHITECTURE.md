# Scientific database and Android architecture

The Python pipeline opens the legacy SQLite file in immutable read-only mode, inventories JPEGs using SHA-256 and strict decoding, checks keys and relationships, then writes the normalized database atomically. It emits a private JSON report with the source schema, observed storage types, missing values, duplicate keys and payloads, reconciliation findings and photo exceptions.

| Tables | Responsibility |
| --- | --- |
| `metadata`, `raw_record` | Independent dataset revision, source checksum, original table names, row IDs and complete original payloads |
| `mineral`, `mineral_group`, `alternate_name` | Identity, raw and display formulas, grouping and legacy variety names |
| `classification`, `crystal_class`, `element`, `luster` | Source reference tables with original identifiers |
| `physical`, `optical`, `crystallography` | Measured ranges and property descriptions |
| `locality`, `occurrence`, `mineral_association` | Legacy locality text and extension points for reviewed occurrences and associations |
| `mineral_element`, `scientific_reference`, `mineral_reference` | Reviewed chemistry and citations |
| `photo`, `mineral_photo` | Photo identifiers, checksums, dimensions, decodability and mineral links |
| `gemological_property`, `gem_relationship`, `treatment`, `spectrum`, `spectrum_point`, `glossary` | Extension points for verified gemological and educational data |
| `mineral_search` | FTS4 with Unicode tokenization and explicit mineral IDs |

The [schema](../tools/science/schema.sql) sets SQLite `user_version` 1 and indexes hardness, density and the first refractive index range. Application version 0.1.0 and dataset revision 1 evolve independently. Null represents missing or unverified normalized values. Zero placeholders and reversed ranges remain in raw records and are reported. A one-sided range remains one-sided. Source density retains its historical label pending verification of units and method. The importer leaves material kinds, formal synonyms and element links unassigned where the source does not explicitly establish them.

Android uses a single Kotlin module, Compose Material 3, Navigation Compose and a read-only SQLite repository. The repository opens the packaged database from app cache and uses bound FTS parameters. Browse displays up to 100 results and supports starting a search without internet access. Future personal records will use a separate database with independent migrations. Room and DataStore are deferred until persistent personal records and preferences have storage requirements.
