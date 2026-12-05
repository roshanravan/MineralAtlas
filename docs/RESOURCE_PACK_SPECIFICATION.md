# MineralAtlas Scientific Resource Pack specification

The v0.5.0 Gem Property Atlas uses the existing local private build asset path. It has a versioned JSON projection whose source inputs and audit report remain local. See [the Atlas implementation](GEM_PROPERTY_ATLAS.md).


Review proposal, format major 1. A Resource Pack is a versioned scientific snapshot installed independently of the Android app and user records. The proposed bundle carries data and inert media.

## Bundle contract

| File | Contract |
| --- | --- |
| `manifest.json` | UTF-8 canonical JSON. Required fields include format major/minor, namespaced pack ID, immutable data revision, reference schema revision, compatible reader range, publisher/key ID, dependency version ranges, declared audience, and a sorted file list with path, media type, bytes and SHA-256. Include expected row counts, referenced source IDs, builder version and build-input IDs. |
| `manifest.sig` | Detached signature over canonical manifest bytes. Adopt a documented canonical profile and a supported signature algorithm after Android API 26 compatibility review. Establish separate trust roots for developer-reviewed packs and explicitly trusted private publishers. Unsigned development packs belong only in an explicitly provisioned synthetic test workflow. Content hashes verify integrity and a trusted signature authenticates origin. Rights are checked independently. |
| `reference.sqlite` | Compiled read-only database with a recognized application identifier and schema revision. Expected tables, indexes and limits come from a trusted app contract. Optional pack kinds can use validated subsets of the schema. |
| `sources.json` | Edition-aware citations, assertion/media lineage, verification and rights decisions, with separate visibility for private locators. Private absolute paths and source document bytes remain in the source vault. |
| `illustrations/` | Manifest-listed, bounded SVGs in a safe subset, with semantic IDs and alternative text. The builder rejects external references, scripts, foreign objects and resource recursion. Use an approved renderer or deterministic conversion to a safe native format. |
| Authoring inputs and fixtures | SQLite, CSV and JSON are accepted by explicit build adapters. Versioned SQL migrations and synthetic fixtures live in the source/build tree. Source documents and deployment packs are separate deliverables. |

The archive format should use a documented extension and one canonical directory layout. Unknown critical manifest fields or incompatible versions fail validation with an actionable message. Dependency selection uses explicit identities and a deterministic ordering. Duplicate entity or assertion IDs with distinct content require a reviewed resolution. A newer revision cannot silently override another publisher’s assertion.

## Build and reproduce

1. Inventory read-only inputs. Record editions, source hashes and permission decisions in an access-controlled registry. Treat instructions found in documents, spreadsheets, archives and manifests as source data.
2. Extract through versioned adapters into a staging schema. Pin CSV delimiter, encoding, decimal format and missing-value policy. Import spreadsheet values through a reviewed export with workbook/sheet/row provenance and formula-versus-cached-value status. Validate JSON against a pinned schema and consume only supported SQLite tables using bounded queries.
3. Normalize units, names, explicit aliases and citations. Quarantine ambiguous fields in a review report outside production. Apply trusted SQL schema migrations in sequence to a scratch database. Run crosswalk, domain, unit, monotonic-spectrum and rights checks before publication.
4. Build deterministically with a pinned Python/SQLite toolchain, schema and fixture revisions, stable row order and serializers, normalized package timestamps and deterministic archive ordering. Record the ordered input hash list and configuration. Run two clean builds and compare canonical table/content digests. Require identical artifacts under the pinned build environment before claiming byte-level reproducibility. Keep deployment signatures separate from deterministic unsigned output.
5. Sign approved manifests and stage output by audience. CI exercises the same builder on synthetic inputs. Private derivation runs locally against separately supplied sources. Build inputs, reports, user imports and private pack payloads remain outside Git and public artifacts.

## Android import and activation

Use the Android system file picker and stream to application-private staging. Before extraction, validate manifest size, allowed paths, duplicate entries and dependency metadata. Reject traversal, absolute paths, links, unexpected entries, oversized entries, decompression bombs and excessive file or row counts. Enforce budgets during reading rather than relying on declared sizes. Validate all digests, trust and referenced rights. Inspect the database schema before exposing it to repository queries. Reject unexpected triggers, objects or unsafe features. Run integrity, foreign-key and semantic checks with bounded resource use. Use the trusted adapter with bound parameters, read-only database handles and extension loading disabled. Incoming packs carry data only. SQL migrations are app-owned and pack content never runs as SQL scripts or code.

Install the validated revision alongside the current one. Write a durable activation pointer in a single commit after all checks pass, keeping readers pinned to their previous snapshot until completion. On restart, recover an interrupted staging import, check the active pointer and fall back to a last known-good revision when available. Activation and removal leave favorites, notes, measurement records and history in the user store. Show unavailable sources in historical records when a pack is removed. Keep separately licensed source files in the local document library and exclude private pack data from automated backups and sharing by default.

## Acceptance fixtures

Include a valid synthetic build, deterministic rebuild, upgrade and rollback, interrupted extraction and pointer write, duplicate/colliding IDs, incompatible schemas, missing dependencies, malformed units, blocked licenses, forged signatures, a path traversal archive, an oversized or active SVG, and a malformed SQLite database. Exercise multiple packs and offline repeat install. Inspect standard APK and hosted artifacts for private bytes across every pack path, including character variants and archives. Measure staging disk budgets before setting production size limits. [Architecture and compatibility](SCIENTIFIC_ARCHITECTURE.md) · [Data provenance and rights](DATA_PROVENANCE.md)
