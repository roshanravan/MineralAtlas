# Scientific architecture proposal

The v0.5.0 Gem Property Atlas uses a separate private projection keyed to chart rows and read-only mineral identity links. Its row provenance and missing-value rules are documented in [the Atlas integration report](GEM_PROPERTY_ATLAS.md).


Creator and scientific direction — Farshid Roshanravan

This is the review design for an offline reference layer. The baseline is v0.4.1, version code 7, private build, commit `a1290b8`. Local inspection confirmed the repository is private, the matching APK is available locally, and the GitHub Actions run passed at that commit. Existing records document 29 Android JVM tests, four Python migration tests, clean lint and an offline in-place upgrade. Physical-device acceptance for v0.4.1 remains pending in [STATUS](../STATUS.md). [Baseline PR](https://github.com/roshanravan/MineralAtlas/pull/7) · [Baseline checks](https://github.com/roshanravan/MineralAtlas/actions/runs/47403786265)

## Current branch and application audit

| Branch | Head | Review |
| --- | --- | --- |
| `main` | `44d5240` | Initial default-branch history |
| `develop` | `8e1125d` | Foundation, PR #1 |
| `feature/offline-encyclopedia` | `22a9b5a` | PR #2 |
| `feature/ui-refinement` | `53288c4` | PR #3 |
| `feature/scientific-identification` | `138a74e` | PR #4 |
| `feature/identification-refinement` | `803cbaa` | PR #5 |
| `feature/scientific-tools` | `4ee857a` | PR #6 |
| `feature/professional-weight-estimator` | `a1290b8` | PR #7 |

These are the remote heads observed during review. PRs #1–7 were open. The architecture review stacks on #7 so it can refer to the complete audited application.

| Existing component | Reuse and conflict |
| --- | --- |
| `ScienceRepository`, `AtlasSearch`, existing profiles | Keep the existing repository-facing API. Today one packaged SQLite file is copied to an APK-keyed cache and opened read-only. Downloaded or imported packs need durable storage, snapshot-keyed indexes and activation independent of the APK. The current runtime search builds an in-memory index even though the legacy schema also has FTS4. |
| `tools/science/pipeline.py`, `schema.sql`, `validate.py`, `private_photos.py` | Reuse the read-only import, staging, relationship checks and synthetic fixtures. The legacy schema uses `user_version=1`, integer IDs and raw JSON records. Its generic gemology, treatment, spectrum and glossary tables provide useful migration anchors. They lack the typed evidence, rights and uncertainty required for new packs. |
| `IdentificationCatalog`, `IdentificationEngine`, `ScientificReferences` | Keep v0.4.1 observation and scoring semantics as the compatibility baseline. Existing normalized crystal and birefringence references live in Kotlin. The matcher expects a prepared evidence record. An adapter must apply context and verification rules before presenting pack assertions to that engine. |
| `WeightEstimator`, `GemCalculations`, `estimator_gems_v1.txt`, `element_reference.tsv` | Keep the tested formula engines, 43 sourced estimator SG entries, cut-model scope and exact element lookup. Hydrostatic lookup and comparison have a separate small SG list. Route all SG consumers through purpose-aware projections when they migrate. A nominal or study-scoped SG for mass estimation may have insufficient scope for identification exclusion. |
| Personal preferences, identification sessions and weight history | Android stores these in separate local preference files. Favorites and recent profiles use existing mineral IDs. Saved criteria and calculations depend on existing representations. Introduce stable crosswalks before remapping any references. |
| Navigation, themes and packaging | Compose Material 3 and Navigation Compose already host Tools, Identify and profile routes. Standard builds omit the private catalog assets. Private debug packaging reads an explicit directory under `.local`. Preserve the package ID, debug signer and established private workflow. Android package signing and resource-pack authenticity are separate controls. |

## Proposed logical schema

The following tables describe contracts for an implementation PR. Internal surrogate keys are allowed for joins. Authoring and cross-pack references use stable, namespaced IDs. Revisions keep immutable assertion and artifact IDs so saved work can cite the source it used.

| Table family | Minimum schema and purpose |
| --- | --- |
| `entity`, `entity_name`, `entity_relationship`, `legacy_crosswalk` | `entity(id, kind, canonical_name, state)`. Names carry language, alias type and citation. Relationships link species, varieties, synthetics, simulants, mixtures and trade labels with typed roles. Mapping rows carry legacy dataset ID, legacy row ID, new entity ID, decision and citation. Unresolved associations stay explicit. |
| `composition`, `composition_term` | Entity, source formula, parsed representation, interpretation status, citation. Terms support stoichiometry, occupancy ranges and site labels. The exact formula parser consumes only unambiguous interpretations. |
| `property_definition`, `assertion`, `assertion_value`, `measurement_context` | Controlled property key and value type. Assertion links subject, source, verification and applicability. Typed values contain categorical value, point, interval or bounded value with unit, endpoint semantics, dimension and uncertainty structure. Context holds sample/variety, method, temperature, wavelength, orientation, treatment and locality as relevant. Separate asserted ranges from precision and uncertainty. |
| `spectrum`, `spectrum_point` | Source-linked specimen or population, technique, axes and units, sampling and instrument metadata. Ordered points keyed by series and index. Covers absorption, fluorescence and phosphorescence. Distinguish raw and processed series. |
| `diagnostic_feature`, `separation_test`, `separation_outcome` | Inclusion or diagnostic observation with modality and context. Separation tests record instrument, conditions, hazards or destructiveness, related entities and diagnostic scope. Outcomes support qualified observations and limitations. Pleochroism can use directional or polarization-specific assertions. |
| `treatment`, `disclosure_code`, `grading_reference`, `grading_case` | Treatment identity and relationships carry independent evidence. Disclosure codes are keyed by issuing body and edition. Grading cases retain shape, scope, parameters, observed grade label and citations. Diamond and colored stone references use separate schemes. A reference case can support comparison without authorizing an automated grade. |
| `scientific_model`, `model_parameter`, `illustration` | Versioned model ID, engine adapter, dimension and input domains, output quantity, coefficients, validation limits and citation. Model data are declarative. Illustration records include content hash, semantic target, alternative text and rights. |
| `source_work`, `source_edition`, `source_locator`, `evidence_link`, `review_decision`, `rights_decision` | Edition-aware source and pinpoint citation, extraction lineage, review decision, and allowed distribution surfaces. Several evidence links can support or disagree with one assertion. Rights apply to individual text, facts, datasets and media independently. See [Data provenance](DATA_PROVENANCE.md). |

Use explicit value-type and unit constraints. For RI record the instrument, wavelength and named direction when known. Legacy RI slots retain their uninterpreted direction. Specific gravity is dimensionless. Density has units and remains a separate property. A reported limit remains a one-sided bound. Measurement uncertainty can include a stated interval, uncertainty type, confidence or coverage factor only where available. Alternative or disputed assertions remain queryable. Missing evidence stays unavailable in Strict matching.

## Read path and migration strategy

1. Keep the v1 legacy asset read-only and retain its original identifiers. Start with a synthetic pack and an adapter that exposes the current repository contracts. Treat SQLite schema revision, immutable data revision, pack format, and APK version as independent fields.
2. Create a crosswalk before enabling pack-backed navigation. Keep unresolved IDs and saved observations readable. Retain the original calculation model revision, inputs and result within future saved entries. Existing favorites and sessions resolve against the legacy adapter during transition.
3. Install packs as immutable application-private snapshots. Build a resolved index over approved snapshots and bind each query or ongoing session to one revision. For a changed snapshot, invalidate browse and spectrum caches explicitly. Swap the active index after validation with the previous compatible snapshot available for rollback.
4. Move one consumer at a time. Start with provenance display and read-only property search, then SG lookup and comparison. Change identification data eligibility only after approved, measured differences are reviewed. Baseline Ruby Strict remains 36 total, two supported and 34 low-evidence with Corundum first. Emerald Strict remains Beryl first. New, intentionally reviewed catalogs may change counts and require a new pinned baseline.
5. Apply reference schema migrations on a staged copy using app-owned migrations. A failed validation, unsupported schema or downgrade keeps the last known-good snapshot available. User-store migration, if ever required, ships separately with its own compatibility and rollback tests.

## Review gates

Approve identity and crosswalk policy before schema work. Agree on SG/RI eligibility and source-specific rights before authoring a pilot dataset. Compare legacy and adapter output for identical profiles, searches, favorites, identification sessions and weight estimates. Exercise upgrade, rollback, pack removal, interrupted installs, dataset revision changes during queries, performance on low-memory Android, and operation without network access. [Pack specification](RESOURCE_PACK_SPECIFICATION.md) · [Implementation roadmap](GEMOLOGY_ROADMAP.md)
