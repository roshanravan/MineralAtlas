# Gemology integration preview

The initial integration below is historical. The approved current Foundation scope and GIA chart projection are documented in [the Atlas integration report](GEM_PROPERTY_ATLAS.md) and [approved roadmap](GEMOLOGY_ROADMAP.md).


[PR #9](https://github.com/roshanravan/MineralAtlas/pull/9) at commit `2cff43b` is the initial Gemology Foundation preview. It adds a Gemology workspace from Discover and Tools. The workspace links to existing Mineral profiles, Identify, comparison, crystallography, optical reference, weight estimation and scientific calculators. The five main destinations, app ID, signer, legacy schema and user stores remain intact. The preview builds retain the v0.4.1 version and use distinct local filenames.

## Private research intake

Inspected all 69 ZIP members using an ignored local extraction. Archive integrity, both SQLite integrity checks, the candidate SHA-256 and allowlist were checked. All 34 declared staging tables matched their CSV counterparts in columns and row values across 12,483 rows. The research Python sources were read as data and parsed without execution. The handoff and validation reports were checked alongside the SQL schema, source inventory, raw extraction candidates, triage and arithmetic fixtures. The archive supplies research leads rather than permission to publish.

| Research family | Comparison and disposition |
| --- | --- |
| GIA diamond charts and grade references | Twenty-five cases and the limiting-parameter material would support a reviewed case comparison. No authorized production grade projection exists. The preview calculates and overlays round-brilliant cross sections independently from entered proportions. It offers neither a published case lookup nor an official grade. |
| GIA colored-stone profiles, RI/chart rows and nomenclature | Compared their fields with existing typed search and legacy evidence. Review the 1,473 proposed property mappings individually. All target IDs exist. There are 937 proposed new properties, 533 comparisons and three missing-property candidates. These counts describe staging, not accepted facts. |
| Source-name crosswalk | There are 312 unique-name and 45 unique-alias candidates plus 372 unmatched rows. Even a unique string match needs material and variety review before attachment to an existing ID. Preserve synthetic and composite identities. |
| Gemmo.eu comparisons and conflict triage | The staging comparison has 1,065 property rows and 36 unresolved conflicts. Preserve all existing bounds and normalized optical data until the scope, units, relationships and rights are verified. No name-only merge or overwrite. |
| AGTA manual editions, code tables and treatment quantification | The archive records 148 same-method matches, eight changed or ambiguous cases, and four older keys without a newer match. A current edition and exact use scope must be established before code disclosure output is enabled. The preview provides app-authored searchable observation notes without importing code tables. |
| Corundum inclusions and localities | Keep reported inclusions and locality associations tied to particular evidence. Preview supports marking observed positions on an original diagram. Positions alone provide no treatment or origin determination. |
| Appraisal and cut nomenclature, size tables, cabochon factors, faceted and correction reviews | Existing empirical weight options use different sources and some differing dimensions or coefficients. The staging appraisal label “same coefficient” does not describe every Android implementation. For example the reviewed round candidate lists 0.0018 with average diameter, while the existing round option uses 0.00200. Preserve current formulas and eligibility. Arithmetic fixtures verify arithmetic under their stated assumptions and do not establish scope or result accuracy. Keep historical prices and unsupported corrections outside the estimator. |
| Mass units and printed conversion tables | Seven existing converter factors match the 11-unit candidate by meaning. Added the four missing units: gemstone point, avoirdupois ounce, avoirdupois pound and troy pound. Retained microgram. Current factors were checked against NIST exact definitions. The candidate's SQLite bytes and source CSV were omitted from both APKs. Printed rounded conversions and disagreements were not adopted. |
| Ring sizes | The existing unit converter handles metric geometry. Region-size mappings need convention and rights review before a ring sizing feature. The combined regional column cannot be assumed to define one standard. |

## Implemented visual tools

- Diamond proportion controls drive an original cross-section, calculated crown height, pavilion depth and total depth, and a pinned reference trace. Geometry assumes a symmetric section and pointed culet. It is independent of official grading.
- The spectroscopy simulator renders a synthetic Gaussian absorbance band as relative transmission. Tap the graph or move an accessible wavelength slider. A second pair of sliders changes the simulated band center and absorbance. The graph contains no sample spectrum, measured wavelength lines or identification inference.
- Colored gemstone observation provides a pin-and-compare HSL exercise. It does not compensate for a screen, illumination or observer.
- Inclusion plotting accepts taps and accessible coordinate controls, with undo and bounded saved UI state.
- Treatment and disclosure topics use original notes that are searchable and expandable. Existing routes host optical observations, crystal diagrams, weight estimation and other professional calculations.

## Next integration gates

The creator approved development through the full v0.5.0 candidate. [Release notes](RELEASE_0.5.0.md) describe the completed integration and acceptance gate. The [release roadmap](../ROADMAP.md) assigns enhancements to incremental milestones. v0.5.0 prioritizes resource integration, database relationships and identity, provenance, navigation, search and a reviewed initial dataset. The educational tools in this preview serve as starting points for their later domain releases.

1. Approve the first private or redistributable dataset and the authorized audience. Resolve differences in editions, sample context and entity identity before entering production values.
2. Implement versioned pack validation with synthetic fixtures and a read-only legacy adapter. Import an approved typed property projection, preserve existing IDs, diff old and new rankings, and prove rollback and user-store preservation. [Pack design](RESOURCE_PACK_SPECIFICATION.md)
3. Add cleared, pinpoint-cited case comparisons and treatment codes. Expand interactive grading guidance with original diagrams and explicit scope. Keep measured and simulated output separate.
4. Add measured absorption, fluorescence and phosphorescence plots with published axes, modalities and provenance, then expand instrument tutorials, inclusion metadata and appraisal models. Validate every new measurement protocol before exposing calculator results. Rotatable crystals and additional instrument simulations remain future modules.

Scientific unit source — [NIST Handbook 44, Appendix C](https://www.nist.gov/system/files/documents/2025/12/30/appc-26-HB44-20251222.pdf). Research inventory, staging databases, original documents, private source locators and extracted data remain local. [Data provenance policy](DATA_PROVENANCE.md)
