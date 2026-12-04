# Offline scientific and gemological toolkit

The v0.4.1 estimator supersedes the v0.4.0 estimator described here. [Current estimator methods and checks](WEIGHT_ESTIMATOR.md)

The Tools tab contains five calculators, two analysis tools and five scientific references. The toolkit uses the same private offline catalog and v0.3.1 matching rules. The Android app ID, debug signer, preferences format, database schema and dataset revision are unchanged.

## Calculations and provenance

| Tool | Method and scope |
| --- | --- |
| Specific gravity | SG = liquid SG × air weight / (air weight − immersed apparent weight). Use the same weight unit for both readings. The default liquid SG is 1.000. The calculator requires a positive immersed weight below the air weight and validates finite inputs. Mountings, bubbles, porosity, vessel contact and liquid temperature can bias the measurement. |
| SG lookup | Inclusive overlap between the chosen tolerance window and the individually sourced SG entries. Diamond uses the nominal GIA laboratory reference 3.52. Corundum uses the measured Winza sample range 4.00–4.03. These are compatibility checks with a small reference set. Legacy density endpoints remain separate and unverified. |
| Refractive index lookup | Calls the v0.3.1 identification matcher with the selected RI point or interval, tolerance, optical character, sign and optional birefringence. Recorded RI slots keep their historical names. |
| Birefringence | Upper RI minus lower RI, displayed to four places. Both measurements must come from the same specimen under comparable conditions. An observed difference can be smaller than maximum birefringence. Lookup uses the measured sample references and can transfer an observed value to Identify. |
| Gemstone weight | Estimated ct = length × width × depth (all mm) × SG × outline coefficient × (1 + correction/100). The correction is a user-supplied judgment of departures in profile, limited to −25% through +40% in this tool. A selected SG range fills its midpoint. Manual SG is supported. |
| Unit conversion | Convert through kg, m, kg/m³ or K using scale and, for temperature, offset. The metric carat is 0.2 g, the grain is 64.79891 mg, the troy ounce is 480 grains, the pennyweight is 24 grains, the inch is 25.4 mm and the ångström is 0.1 nm. Temperature rejects values below absolute zero. SG is dimensionless. |
| Molar mass | Sum each atomic count multiplied by the element's conventional standard atomic weight. Element mass percent divides each contribution by the total. The tokenizer recognizes element symbols, nested () and [], Unicode subscripts, decimals and explicit middle-dot hydrates. It rejects variable occupancy, substitutions, REE placeholders, ambiguous hydration, and unsupported charge syntax. |
| Element-to-mineral lookup | Parse the original formulas with the same tokenizer and compare exact element symbols. Results exclude ambiguous or invalid formulas and do not rewrite the original record. |

The weight estimator offers round brilliant 0.00200, oval brilliant 0.00210, cushion brilliant 0.00235, rectangular emerald 0.00270, rectangular radiant 0.00260, rectangular princess with keel 0.00290, pear 0.00200, medium-cleft heart 0.00195 and round/oval cabochon 0.00270. Asscher, marquise, trillion and baguette remain disabled pending verified coefficients for the precise shapes offered. Measurements, proportions and the quality of any profile correction limit the estimate. [Carmona, Gems & Gemology, 1998](https://www.gia.edu/gems-gemology/fall-1998-estimating-weights-mounted-stones-carmona)

SG references come from GIA laboratory reporting. Differences in mineral composition and specimen conditions can produce other valid measurements. [GIA laboratory methods](https://www.gia.edu/gems-gemology/winter-2024-gemstone-analysis), [Winza specimens, Table 3](https://www.gia.edu/doc/Winter-2008-Gems-Gemology-Rubies-Sapphire-Winza-Tanzania.pdf)

Unit conventions follow NIST tables. [NIST general tables](https://nvlpubs.nist.gov/nistpubs/Legacy/hb/nisthandbook44-1995.pdf), [NIST temperature factors](https://nvlpubs.nist.gov/nistpubs/Legacy/hb/nisthandbook130-2000.pdf)

## Reference data, attribution and boundaries

- The bundled 118-row elemental reference is a locally extracted selection of factual tabular fields from the NCBI PubChem Periodic Table CSV. It includes identity, atomic-weight values, group-block category, configuration and oxidation states. It omits copyrighted or third-party descriptions, images and trade content. PubChem/NLM attribution and NCBI's data reuse policy apply. The app distinguishes standard atomic weights from radioisotope masses using the CIAAW coverage, and labels unavailable weights rather than assuming an isotope. Category and electron configuration for very heavy elements may be predicted, as marked by the reference. The separate f-block avoids implying a single conventional group placement for all f-block entries. [PubChem Periodic Table](https://pubchem.ncbi.nlm.nih.gov/periodic-table/), [NCBI data policy](https://www.ncbi.nlm.nih.gov/home/about/policies/), [CIAAW standard weights](https://ciaaw.org/abridged-atomic-weights.htm)
- The illustrated unit cells and explanatory text are original. The schematics convey axes and symmetry, with angles and equalities supplied separately. Trigonal and hexagonal drawings use the hexagonal setting. [IUCr International Tables introduction, Table 1](https://journals.iucr.org/j/issues/2010/05/02/kk5061/kk5061.pdf)
- Mohs shows all ten standards. Apatite links to Fluorapatite, a representative species. Private thumbnails are reused only from the already installed private asset pack. No new photographs are redistributed. Approximate object hardness varies. [USGS hardness reference](https://pubs.usgs.gov/of/1991/0568/report.pdf)
- The optics reference and glossary are original summaries. Origin, treatment and locality assessments can require additional laboratory evidence. [GIA optical reference](https://www.gia.edu/gia-news-research-some-factors-that-interact-to-affect-value), [GIA instruments](https://www.gia.edu/research-instruments)
- Comparison preserves the value and scope of sourced entries and flags missing, historical, unverified and conflicting values. It highlights differences without converting unknown density to SG or assigning optical directions to legacy slots.

## Regression and physical acceptance

The creator accepted v0.3.1 on a physical Android device, including ruby and emerald identification, both compatibility modes, ranking, optics, low-evidence grouping, layout, explanations, offline use, sessions and crystal normalization. v0.4.0 uses the accepted identification engine unchanged.

1. Update the private APK in place over v0.3.1. Verify favorites, history, saved identification sessions, layout and appearance.
2. In airplane mode, open all twelve tools. Test numeric keyboard behavior, invalid inputs, rotation, copying, and dark, Light, System, AMOLED and dynamic themes.
3. Enter 8 g in air and 6 g immersed in water. Verify SG 4 and check whether the verified comparison returns Corundum. Try a zero denominator and a non-water liquid correction.
4. Enter 1.760 and 1.769. Check 0.0090, compatible candidates, and transfer to Identify. Replay the accepted ruby and emerald tests in Strict and Flexible.
5. Compare 2, then 4, minerals from Tools, a profile, favorites and identification. Check horizontal scrolling, provenance, differing values and missing values.
6. Estimate a round and a cabochon weight from known dimensions. Compare with a measured weight. Try a disabled shape and manual and sourced specific gravity.
7. Convert 1 ct to 200 mg, −40 °C to −40 °F and 1 Å to 0.1 nm. Swap directions and copy results.
8. Calculate CuSO₄·5H₂O and Ca₅(PO₄)₃F. Verify an alternative-occupancy formula reports ambiguity. Open a mineral formula in the calculator.
9. Search elements by atomic number, symbol and name. Check that carbon lookup excludes formulas which only contain Ca, Cl or Cu. Open a returned profile.
10. Browse Mohs, crystal systems, optics and glossary. Verify sample links, private thumbnails, disclosures and notes about testing limits.
