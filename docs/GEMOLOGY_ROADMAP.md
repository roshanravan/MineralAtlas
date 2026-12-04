# Gemology roadmap

The Gemology Foundation preview already provides a dedicated Gemology workspace reached from Tools and Discover. Keep the five existing top-level destinations and existing back-stack behavior. Gemology is a workspace with its own home, search and saved inspection flow. Use the existing Material 3 controls, emerald/teal accents, and System, Light, Dark, AMOLED and dynamic color themes. Each section exposes offline availability and a source/revision link where relevant.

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

## Incremental implementation

[PR #9](https://github.com/roshanravan/MineralAtlas/pull/9) at `2cff43b` is the accepted definition of the preview scope. Physical-device acceptance of the build is pending. The app implementation resumes after the creator supplies those results.

| Release | Build on the preview and existing tools |
| --- | --- |
| v0.5.0 Gemology Foundation | Complete the workspace and cross-links. Prove a reproducible resource build and validated offline import/rollback with synthetic data. Bridge legacy IDs, establish species and variety relationships, and add searchable source-aware evidence from a small rights-cleared pilot. |
| v0.5.1 Advanced Identification | Extend the existing evidence engine with vetted contextual projections and compare against pinned Ruby and Emerald regressions. |
| v0.5.2 Treatments and Inclusions | Add edition-aware treatment references and deepen the existing searchable notes and inclusion plot. |
| v0.5.3 Optical Laboratory | Extend the spectrum simulator and optics links with vetted measured spectra and clearly labeled instrument exercises. |
| v0.6.0 Diamond Laboratory | Build on the existing diamond proportion visualizer with reviewed cut-case comparisons and validated scope. |
| v0.6.1 Professional Appraisal Tools | Extend the existing converter, weight estimator, and saved calculations with reviewed appraisal workflows. |
| v0.7.0 Colored Gemstone Laboratory | Extend the HSL comparison exercise with reviewed observation and grading references. |
| v0.7.1 Visual Mineralogy | Extend existing crystallography and comparison with original diagrams and rotatable models where practical. |
| v0.8.0 Professional Workbench | Connect measurements, comparisons and calculations in a saved inspection workflow. |
| v0.9.0 MineralAtlas Academy | Turn reviewed cases and existing simulations into exercises with explanations. |
| v0.9.5 Public Release Candidate | Verify distribution rights, accessibility, performance, offline behavior and upgrade compatibility. |
| v1.0.0 Public Release | Publish only with explicit creator approval and the approved distribution and signing plan. |

Review each migration and evidence projection before enabling it. GIA, AGTA and comparable institutional references are authoritative within their published scope. Review exact source locators, extraction and normalization accuracy, material identity and redistribution rights. Keep verified production observations separate from demonstrations and synthetic fixtures.

## Blockers and risks

- **Rights and source scope** · GIA, AGTA, third-party workbooks, and Pocket Minerals may each have different permissions for extraction, derived tables, illustrations and packaging. Obtain explicit clearance for each intended surface. Until then use private locators, original diagrams and synthetic fixtures for review.
- **Identity and interpretation** · Old integer IDs, trade names, formulas, legacy RI directions and unverified density can collide or imply false precision. Require crosswalk decisions and restrict matching to eligible method/context pairs. Reuse the baseline scorer without changing its semantics.
- **Independent release cycles** · Snapshot dependency or trust failures can block navigation if the APK assumes every catalog is installed. Provide an offline no-pack state, a retained known-good revision and source-unavailable history entries.
- **Capacity and security** · Spectra, illustrations and archives can exhaust disk and memory. Prototype budgets for low-end Android and test cancellation, corrupted artifacts and untrusted SVG/SQLite handling before expanding.
- **Acceptance and regressions** · v0.4.1 has local and hosted verification. Creator physical acceptance remains pending in project status. Future releases must repeat the pinned Ruby and Emerald cases, estimator fixtures, history retention, offline workflows and physical UI checks.

[Scientific architecture](SCIENTIFIC_ARCHITECTURE.md) · [Pack specification](RESOURCE_PACK_SPECIFICATION.md) · [Data provenance](DATA_PROVENANCE.md)
