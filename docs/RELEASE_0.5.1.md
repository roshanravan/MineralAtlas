# MineralAtlas v0.5.1 · Advanced Gemstone Identification

Build 15 extends the existing Identify screen, matcher, history and comparison tools. Numeric readings retain adjustable tolerances. Source rows can support or disagree with the same observation, and each row remains visible in the comparison. The agreement labels summarize evidence and do not estimate identification probabilities.

## Scientific integration

The owner-only pipeline reads the existing local scientific resource package and canonical mineral database. It records every GIA profile and field decision and preserves distinct sources and locations. The application reads the existing atlas chart records directly. It never rewrites the canonical mineral catalog or uses its density fields as specific gravity.

```powershell
python tools/science/build_identification_evidence.py .local/research-integration-v010/gemology.sqlite .local/private-v02/science.sqlite .local/private-v02/identification_evidence.jsonl .local/identification-v051-checkpoint.sqlite .local/artifacts/identification-v051-integration.json
```

The v0.5.1 projection includes 436 of 458 GIA manual candidates and 473 Gemmo.eu rows. The pipeline assessed 5,724 extracted manual field rows and retains the unresolved decisions locally. Fifty-one compound or conditional variety labels remain under species-level, support-only evidence with a qualification. The projection includes independently normalized intervals and controlled qualitative tokens. Free-form source prose and uncertain laboratory conditions remain in the local source material. A match to a sample-dependent reading cannot establish origin, growth method or treatment.

The app evaluates 4,463 private candidates. Three group records remain available in the mineral catalog and retain their existing exclusion from specimen identification. The GIA manual contributes 2,113 normalized evidence items and the Gemmo.eu projection contributes 2,831. Manual observations retain the page and relevant sample section when available. An unknown or out-of-range instrument notation remains unresolved.

All 127 chart rows are available in the same Atlas screen and as evidence. The material column remains fixed while scrolling the measurement columns. Filter chips show and remove active filters. Atlas, Identify and the specific gravity calculator can transfer measurements through the existing navigation.

## Physical-device checklist

1. Install the signed private APK over Build 14. Confirm the previous collections, settings, saved identification sessions, bookmarks and calculator history still open.
2. Enable airplane mode. Open Gemology and confirm that Atlas lists all 127 materials across both charts. Try the two chart filters, both display modes, horizontal table scroll and removable filter chips.
3. Send an SG reading from Atlas and the SG calculator into Identify. Run a search with SG, refractive index and refraction behavior. Return measured ranges to Atlas.
4. Enter overlapping values, contradictory values and incomplete input. Compare Flexible and Strict results. Open Match explanation, Sources & References and Recommended examinations.
5. Verify the mineral profile, dictionary and exact Atlas record links. Check Diamond, Ruby, Emerald and Hydrothermal synthesis in the offline dictionary.
