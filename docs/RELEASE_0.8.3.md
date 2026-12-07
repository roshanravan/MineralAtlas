# MineralAtlas v0.8.3 — Precious Metals & Professional Jeweler's Laboratory (Build 37)

- **Version:** `0.8.3` (`versionCode = 37`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — Part I of the Professional Jewelry Expansion Master Plan (`v0.7.0`–`v0.8.2` checkpoints preserved untouched)
- **Branch:** `ag/precious-metals-jewelers-lab-v083` (stacked on verified `v0.8.2` Build 36 head `c01cf14`, Draft PRs #21–#35 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.8.3 Build 37

### 1.1 Precious Metals & Professional Jeweler's Laboratory (`PreciousMetalsEngine.kt`, `PreciousMetalsStore.kt`, `PreciousMetalsLabScreen.kt`, `JewelerFormCalculators.kt`)
- **All 60 Scientifically Validated Calculators** across 7 interactive categories with live Compose `Canvas` technical diagrams, formula/assumptions/limitations cards, exact vs. estimate badges, Reset, Copy, and local offline calculation history (up to `40` saved entries):
  1. **Precious Metals (`15`):** Value, Karat & Fineness (`K`/`‰`/`%`/`Zolotnik`/`Loth`), Pure Content, Alloy Prep, Alloy Dilution, Alloy Enrichment, Mixed Karat, Metal Weight Converter, Metal Density Estimator (harmonic rule), Metal Replacement Weight, Scrap & Parcel, Refining Return, Net Metal Weight, Purchase Offer, Solder Composition.
  2. **Bracelets & Bangles (`7`):** Bracelet Size, Bangle Size (Circular & Ramanujan Oval), Bangle Metal Weight (Solid/Hollow), Tennis Bracelet, Link Bracelet, Bracelet Resizing, Beaded Bracelet *(reuses `PearlEngine.calculateStrand`)*.
  3. **Necklaces & Chains (`8`):** Necklace Length Ref & Converter, Chain Weight Estimator, Chain Length & Weight (Fwd/Rev), Diamond Rivière, Graduated Layout *(reuses `PearlEngine.buildGraduatedDiameterSeries`)*, Bead Strand *(reuses `PearlEngine`)*, Multi-Strand *(reuses `PearlEngine`)*, Necklace Resizing.
  4. **Earrings (`5`):** Diamond Stud (Fwd/Rev), Hoop Earring Weight (Solid/Hollow Torus), Inside-Out Hoop, Earring Pair, Earring Matching Assistant *(user-defined tolerances — strictly zero unsupported universal matching scores)*.
  5. **Rings & Settings (`8`):** Ring Band Weight (`4` cross-section profiles linked to ISO/US/UK/EU/JP sizes), Ring Resizing, Eternity Band, Half-Eternity, Halo Stone, Pavé Stone (honeycomb packing), Channel Setting, Bezel Metal *(exact neutral-axis bending allowance `L = P + π·T`)*.
  6. **Manufacturing & Bench (`11`):** Wire Weight (`5` profiles), Wire Gauge Converter (exact ASTM B258 AWG / BSI SWG `0–36`), Sheet Metal Weight, Metal Tube Weight, Wax-to-Metal, Casting Shrinkage *(user-defined only — zero hardcoded universal %)*, Casting Yield, Metal Volume (Fwd/Rev), Jump Ring (AR), Material Cost, Jewelry Pricing *(Markup % vs. Gross Margin % explicitly separated)*.
  7. **Plating & Surface Treatments (`6`):** Coating Thickness (`µm`/`nm`/`mm`/`µin`), Plating Metal Quantity, Surface Area, Theoretical Plating Material Cost, Electroplating Current Density (`A/dm²` & `ASF`), Theoretical Electroplating Deposition Time *(Faraday's Law with CODATA `F = 96,485.33212 C/mol`; zero hazardous bath recipes)*.
- **Precious Metals Scientific Reference (`app/src/main/assets/knowledge/precious_metals_lab.json` [`55,329 B`] + Private `.local/private-v02/laboratories/precious_metals_lab.sqlite` [`143,360 B`, FTS4]):**
  - `31` verified gold, silver, platinum, palladium, historical (*Electrum*, *Pinchbeck*), and bimetallic (*Silver-Topped Gold*, *Platinum-Topped Gold*) alloys with densities, melting ranges, hardness, tarnish & testing notes; `4` fineness systems; compact textual reference of `16` numerical purity stamps (explicitly warning that stamps never prove composition); XRF/touchstone/fire-assay testing limits. Comprehensive hallmark/maker's-mark image databases are intentionally out of scope per owner Master Plan.
- **Versioned Scientific Resource Staging (`MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip`):** Staged locally under `.local/scientific-resources/` (`69,337 B`, `15` entries, `20` canonical library sources mined from `D:\BACKUP\E-Books\Gemology` & `GIA`, `14` validation cases, licensing manifest, `SHA256SUMS.txt`, and native EN/FA text extraction of Farshid Roshanravan's 2011 `Periods of vintage and estate Jewelry.pptx`).
- **Universal Tool Finder Integration:** Expanded to **`64`** implemented features & subtools with direct deep-links for natural-language jeweler queries. See [JEWELERS_LAB_ARCHITECTURE.md](JEWELERS_LAB_ARCHITECTURE.md).

---

## 2. Build 37 Verification & Release Package (`.local/releases/v0.8.3-build37/`)

- **Automated Tests:** **`56 / 56` Python tests** (`53` `tools/science` + `3` `tools/release`) + **`117 / 117` Android JVM tests** = **`173 / 173` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 37 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.8.3-build37-precious-metals-lab-private-debug.apk` | `185,567,430` | `df50f2e563dad2b505ea65cfb9d6b0c7e163859d7669fa04c555bee99e2359b6` | `7,893` (`7,879` private + `14` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.8.3-build37-precious-metals-lab-debug.apk` | `14,530,133` | `9ba29d62f6032de53410cd3e14d5f896e4225bfce5d7fc865e4e0f76bcb585f6` | `14` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.8.3-build37-community-beta-debug.apk` | `14,530,133` | `d0518ef2195c0a2eb9d6d412d50608786143efd9795a8882af10f2919d8253db` | `14` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
