# Gemology roadmap

This proposal adds a dedicated Gemology workspace reached from Tools and Discover. Keep the five existing top-level destinations and existing back-stack behavior. Gemology is a workspace with its own home, search and saved inspection flow. Use the existing Material 3 controls, emerald/teal accents, and System, Light, Dark, AMOLED and dynamic color themes. Each section exposes offline availability and a source/revision link where relevant.

## Navigation and reuse

| Section | First usable workflow and reuse |
| --- | --- |
| Gem identification | Start with measured observations, reuse Identify state and evidence views, then open profiles or compare candidates. Preserve existing sessions. |
| Diamond laboratory | Enter standard round brilliant proportions, inspect a native diagram, compare authorized published examples, and record a separately obtained report grade. Stage automated grade estimation behind reviewed scope, rights and validation. |
| Colored gemstone laboratory | Record dimensions, color observations, optical tests, and reported treatments with source and uncertainty. Deep-link to comparison and weight estimator using explicit shared inputs. |
| Scientific property search | Search verified properties and intervals, units and context. Show historical or unavailable data alongside clearly scoped reference evidence where appropriate. |
| Spectroscopy | Browse verified sample spectra and compare units, technique and modality. Provide original plots and enable overlays for compatible axes. Preserve original series and cite any processing. |
| Treatments and disclosure | Search by issuer, edition, code and treatment. Save a selected disclosure with the observation’s reported or observed status and its reference. |
| Gemological instruments | Offline instrument cards, measurement constraints and links from each observation. Surface caution and destructive-test status from reviewed reference entries. |
| Professional calculators | Open existing SG, RI/Birefringence, unit, formula and gemstone weight tools. Pass validated arguments and preserve the resulting model and source revision. |
| Visual reference atlas | Reuse the estimator’s cut diagrams, crystal system schematics and mineral profile routes. Add original illustrations and local page bookmarks when available. |
| Learning center | Short reference cases, side-by-side observations and practice exercises with evidence explanations. Store progress separately in the user layer if later approved. |

A saved inspection links observations and outputs through explicit IDs. It records whether each result was measured, entered manually or calculated and includes the snapshot and model used. An inspection can reopen with its historical data even if the current reference pack changes. Keep screens in module-local navigation until cross-screen contracts are stable.

## Recommended implementation sequence

| Step | Deliverable | Review gate |
| --- | --- | --- |
| 1. Architecture review | Accept or revise these contracts. Inventory sources using references and rights decisions rather than importing production values. | Creator approves identities, source scope, target pilot and data distribution boundaries. |
| 2. Synthetic pack proof | App-owned schema, deterministic builder, validation and immutable snapshot installer. Expose one synthetic property through the read adapter. | Reproducible clean build, malformed archive rejection, offline import, upgrade/rollback and private artifact isolation. |
| 3. Legacy bridge | Resolve existing IDs; expose provenance and one read-only property search through the adapter. Prepare the Gemology landing page in parallel with synthetic data. | Compare current v0.4.1 behavior and user stores byte-for-byte where expected. Review data eligibility differences before enabling them. |
| 4. Approved pilot | Choose a small, expressly authorized dataset. Start with original diamond measurement graphics and source navigation or a rights-cleared treatment-code lookup. Reuse the current estimator and Identify. | Verify values against source locators, test scoped results and all themes, and confirm the precise distribution audience. |
| 5. Expand by domain | Add spectroscopy, colored gem lab, instruments and learning cases as sources are reviewed. Migrate remaining calculations through compatibility adapters. | Domain expert approves each evidence projection and release regression. |

## Blockers and risks

- **Rights and source scope** · GIA, AGTA, third-party workbooks, and Pocket Minerals may each have different permissions for extraction, derived tables, illustrations and packaging. Obtain explicit clearance for each intended surface. Until then use private locators, original diagrams and synthetic fixtures for review.
- **Identity and interpretation** · Old integer IDs, trade names, formulas, legacy RI directions and unverified density can collide or imply false precision. Require crosswalk decisions and restrict matching to eligible method/context pairs. Reuse the baseline scorer without changing its semantics.
- **Independent release cycles** · Snapshot dependency or trust failures can block navigation if the APK assumes every catalog is installed. Provide an offline no-pack state, a retained known-good revision and source-unavailable history entries.
- **Capacity and security** · Spectra, illustrations and archives can exhaust disk and memory. Prototype budgets for low-end Android and test cancellation, corrupted artifacts and untrusted SVG/SQLite handling before expanding.
- **Acceptance and regressions** · v0.4.1 has local and hosted verification. Creator physical acceptance remains pending in project status. Future releases must repeat the pinned Ruby and Emerald cases, estimator fixtures, history retention, offline workflows and physical UI checks.

[Scientific architecture](SCIENTIFIC_ARCHITECTURE.md) · [Pack specification](RESOURCE_PACK_SPECIFICATION.md) · [Data provenance](DATA_PROVENANCE.md)
