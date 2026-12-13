# Data provenance and distribution

The local GIA property-chart transcriptions and generated private projection remain outside Git. See [the Atlas integration report](GEM_PROPERTY_ATLAS.md) for chart coordinates, source verification and uncertainty policy.


Every scientific feature should let the reader find the evidence behind an observation, formula, range or image. Scientific verification and permission to distribute are independent.

## Record and review contract

| Field group | Required evidence |
| --- | --- |
| Identity | Stable source work and edition IDs, title, author/issuer, date or edition, original URL or bibliographic identity, hash where practical, and exact page/table/figure or sheet/row locator. |
| Derivation | Input reference, extract/mapping revision, original field and unit where permitted, transformation, conversion convention, and responsible reviewer. Evidence may support or conflict with a claim. |
| Observation | Specimen or population, property, value and units, method and conditions, scope and qualifiers, reported variation, and reported uncertainty. Preserve nominal references, sample intervals, isolated observations and absence as distinct cases. |
| Verification | Draft, extracted, reviewed, verified, disputed, rejected or superseded, with reviewer, date and rationale. Shipping a value to a display, a calculator or an identification filter requires separately checked eligibility. |
| Rights | Copyright or license holder where known, terms/version, permission evidence, expiry or geographic/recipient bounds where applicable, attribution, and allowed distribution surfaces for each artifact. Preserve attribution in export and in-app details where permitted. |

Unclear rights default to review required. Draft and unverified values stay in private staging. Conflicting verified records retain distinct sources and contexts. Show disagreements with evidence and scope. Scientific reviewers can supersede an assertion by creating a new dated decision with a backlink. Audit presentation precedence separately from scientific credibility.

## Source-specific handling

- **Pocket Minerals** · Preserve the immutable original and raw field meanings. Record original row IDs and extract hashes. Keep historical names and unresolved RI slot directions legible. Treat legacy density and reported SG as different quantities. Keep private photos, originals and restricted derived data local.
- **GIA** · Register the two local chart files as candidate copies of one edition since their extracted text matches. Preserve distinct file hashes and verify visual/edition equivalence before deduplicating media. Index local page and example locators. Keep similar-case comparisons, geometric measurements and official reported grades distinct. Model or bundle a grade lookup only after its source, scope, permissions and validation are reviewed. Create original diagrams and separate factual measurements from protected wording, pictures and chart design.
- **AGTA** · Key treatment codes and usage notes to edition. Retain the 12th and 15th edition evidence and the separate code sheet with edition scope. Record conflicts and supersession explicitly. User reports distinguish observed, reported and unknown treatments. A disclosure lookup provides context for an entered code.
- **Spreadsheets and publications** · Record workbook layout and mapping decisions, original units, formula or cached reading, source method, and study scope. Inspect the legacy Gemmo workbook and verify rights before accepting derived records. Cross-check the grouped regional ring-size columns prospectively. Treat historical prices and size-to-weight examples as dated reference material. Use measured specimen records for claims at their documented scope.
- **Independent research and app-authored material** · Store the exact references, original measurement conditions, reviewer decisions, and publication status. Keep app-authored explanatory diagrams and source text attribution separately. Seed test suites with invented fixtures clearly labeled as synthetic.

## Distribution boundaries

| Surface | Admission |
| --- | --- |
| Source repository and CI | App code, schema, test fixtures, documentation, and expressly approved standalone resources. Repository privacy alone does not establish rights to redistribute. |
| Standard APK and automated artifacts | Only explicitly cleared scientific data and art as authorized. Audit the packaged contents against a positive list. |
| Private APK, approved Resource Packs | Restricted to explicitly approved recipients, entitlements, and media scopes. Keep the manifest with citations and rights. Audit output before delivery. |
| User-imported library | Originals stay in app-private local storage, with bookmarks and private locators. No default outbound sharing or network access. |
| User exports | User-authored measurements and notes plus permitted references. Check every embedded item for export eligibility. Preserve citations and identify observation source clearly. |

Source-code license, dataset and image rights, pack signing and Android signing each have their own review record. Maintain the existing application ID and signer. Pack trust anchors and signing credentials live outside private source material and build outputs. Keep private document names, hashes or paths that would disclose restricted holdings out of shared metadata unless explicitly approved. [Pack admission rules](RESOURCE_PACK_SPECIFICATION.md) · [Architecture](SCIENTIFIC_ARCHITECTURE.md)
