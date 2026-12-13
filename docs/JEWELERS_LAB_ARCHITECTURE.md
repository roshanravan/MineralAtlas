# MineralAtlas — Professional Jeweler's Laboratory Architecture (`v0.8.3`)

## 1. Architectural Overview & KMP Readiness

The **Precious Metals & Professional Jeweler's Laboratory** (`v0.8.3`, Build 37) follows MineralAtlas's strict separation between pure Kotlin domain science and Android presentation/persistence:

- **Pure Kotlin Domain Engine (`PreciousMetalsEngine.kt`):** Zero Android imports (`android.*` absent). Implements all **60** scientifically validated calculators across 7 categories, input validation, exact vs. geometric-estimate classification, formula transparency, assumptions, known limitations, and live diagram parameter descriptors.
- **Shared Cross-Module Integration (Zero Duplication):**
  - **Pearl Laboratory Reuse:** `#22` Beaded Bracelet, `#27` Graduated Gemstone Layout, `#28` Bead Strand, and `#29` Multi-Strand Necklace delegate directly to `PearlEngine.calculateStrand(...)` and `PearlEngine.buildGraduatedDiameterSeries(...)` instead of duplicating strand math.
  - **Core MineralAtlas Tool Links:** Deep-links seamlessly to International Ring Size Converter (`RingSize`), Gemstone Weight Estimator (`Carats`), Calibrated Size & Weight (`Calibrated`), Melee & Parcel Calculator (`Parcel`), Pearl Laboratory (`PearlLab`), and Unit Converter (`Units`).
- **Offline Data Adapter (`PreciousMetalsStore.kt`):** Loads redistribution-cleared `app/src/main/assets/knowledge/precious_metals_lab.json` (`55,329 B`) and persists up to `40` local calculation records in `SharedPreferences` (`mineralatlas_precious_metals_history`) with zero network permissions.
- **Modular Compose UI (`PreciousMetalsLabScreen.kt` + `JewelerFormCalculators.kt`):** Organized into **8** tabs (`Precious Metals`, `Bracelets & Bangles`, `Necklaces & Chains`, `Earrings`, `Rings & Settings`, `Manufacturing`, `Plating & Surface`, and `Scientific Reference & History`), with 7 category-scoped composable form modules and a live `Canvas` vector diagram renderer (`AlloyBar`, `RingProfile`, `StoneCircle`, `BangleProfile`, `ChainLayout`, `WireCrossSection`, `PlatingFilm`).

---

## 2. Scientific Integrity Guardrails

1. **Exact vs. Estimate Separation:** Every result explicitly tags whether it is an *Exact Mathematical / Physical Conversion*, *Geometric Volume/Packing Estimate*, *Commercial Formula*, or *Theoretical Faraday's Law Calculation*.
2. **No Fabricated Universal Coefficients:**
   - **Casting Shrinkage (`#49`):** Requires the user's measured shop linear shrinkage percentage; never hardcodes a single universal shrinkage rate.
   - **Chain Weight (`#24`):** Scales from a measured/known sample g/cm and density ratio rather than inventing unverified universal weave tables.
   - **Earring Matching (`#35`):** Compares dimensions and carat weights strictly against user-defined tolerances; never invents an unsupported universal numeric matching score.
3. **Safety & Regulatory Boundaries:**
   - **Electroplating (`#55–#60`):** Uses CODATA `F = 96,485.33212 C/mol` and IUPAC atomic weights for theoretical Faraday calculations; explicitly distinguishes theoretical deposition from industrial bath performance and **never** includes hazardous chemical bath recipes.
   - **Purity Stamps & Scope:** Retains a compact textual reference of 16 common purity stamps and 4 fineness systems (`Karat`, `Millesimal`, `Russian Zolotnik`, `German Loth`) with explicit warnings that stamps never prove composition without XRF or fire assay. Comprehensive hallmark and maker's-mark image recognition databases are intentionally out of scope.
4. **Markup vs. Gross Margin (`#54`):** Explicitly calculates and displays both `Markup% = (Price − Cost) / Cost × 100` and `GrossMargin% = (Price − Cost) / Price × 100` side by side (`100%` markup = `50%` gross margin).

---

## 3. Complete 60-Calculator Inventory

| Category | Count | Calculators |
| --- | ---: | --- |
| **1. Precious Metals** | `15` | `#1` Value · `#2` Karat & Fineness (`K/‰/%/Zolotnik/Loth`) · `#3` Pure Content · `#4` Alloy Prep · `#5` Alloy Dilution · `#6` Alloy Enrichment · `#7` Mixed Karat · `#8` Metal Weight Converter · `#9` Metal Density Estimator · `#10` Metal Replacement Weight · `#11` Scrap & Parcel · `#12` Refining Return · `#13` Net Metal Weight · `#14` Purchase Offer · `#15` Solder Composition |
| **2. Bracelets & Bangles** | `7` | `#16` Bracelet Size · `#17` Bangle Size (Round/Oval) · `#18` Bangle Metal Weight (Solid/Hollow) · `#19` Tennis Bracelet · `#20` Link Bracelet · `#21` Bracelet Resizing · `#22` Beaded Bracelet (`PearlEngine`) |
| **3. Necklaces & Chains** | `8` | `#23` Necklace Length Ref & Converter · `#24` Chain Weight · `#25` Chain Length & Weight (Fwd/Rev) · `#26` Diamond Rivière · `#27` Graduated Layout (`PearlEngine`) · `#28` Bead Strand (`PearlEngine`) · `#29` Multi-Strand (`PearlEngine`) · `#30` Necklace Resizing |
| **4. Earrings** | `5` | `#31` Diamond Stud (Fwd/Rev) · `#32` Hoop Earring Weight (Solid/Hollow) · `#33` Inside-Out Hoop · `#34` Earring Pair · `#35` Earring Matching Assistant (User-Tolerance) |
| **5. Rings & Settings** | `8` | `#36` Ring Band Weight (4 profiles) · `#37` Ring Resizing · `#38` Eternity Band · `#39` Half-Eternity · `#40` Halo Stone · `#41` Pavé Stone · `#42` Channel Setting · `#43` Bezel Metal (Neutral-Axis Strip) |
| **6. Manufacturing & Bench** | `11` | `#44` Wire Weight · `#45` Wire Gauge (ASTM B258 AWG / BSI SWG) · `#46` Sheet Metal Weight · `#47` Metal Tube Weight · `#48` Wax-to-Metal · `#49` Casting Shrinkage · `#50` Casting Yield · `#51` Metal Volume · `#52` Jump Ring (AR) · `#53` Material Cost · `#54` Jewelry Pricing (Markup vs. Gross Margin) |
| **7. Plating & Surface** | `6` | `#55` Coating Thickness (`µm/nm/mm/µin`) · `#56` Plating Metal Quantity · `#57` Surface Area · `#58` Theoretical Plating Material Cost · `#59` Electroplating Current Density (`A/dm²`) · `#60` Theoretical Electroplating Deposition Time (Faraday's Law) |

---

## 4. Scientific Resource Staging (`v0.1.0`)

`tools/science/build_jewelry_scientific_resources.py` stages the private versioned scientific archive at `.local/scientific-resources/MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip` (`15` entries, `20` verified canonical library sources with SHA-256 hashes, `14` scientific validation test cases, SQLite schemas, licensing manifest, missing-resources and conflict reports, and Farshid Roshanravan's 2011 bilingual `Periods of vintage and estate Jewelry.pptx` text extraction).
