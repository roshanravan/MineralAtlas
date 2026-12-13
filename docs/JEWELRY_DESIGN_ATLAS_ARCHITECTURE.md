# MineralAtlas — Jewelry Design, Styles, Settings & Manufacturing Atlas Architecture (`v0.8.4`)

## 1. Architectural Overview & KMP Readiness

The **Jewelry Design, Styles, Settings & Manufacturing Atlas** (`v0.8.4`, Build 38) delivers Part II of the Professional Jewelry Expansion Master Plan using MineralAtlas's clean offline-first, KMP-ready architecture:

- **Pure Kotlin Domain Engine (`JewelryDesignAtlasEngine.kt`):** Zero Android imports. Implements search & multi-section filtering across `208` structured Atlas entries, side-by-side **Gemstone Setting Comparison**, and the reusable **Professional Jewelry Description Builder** (`JewelryDescriptionRecord`) designed directly as the data foundation for the future `v0.9.0` Unified Professional Examination Workbench.
- **Offline Data Adapter (`JewelryDesignAtlasStore.kt`):** Loads redistribution-cleared `app/src/main/assets/knowledge/jewelry_design_atlas.json` (`204,603 B`) and persists up to `40` saved offline jewelry descriptions in `SharedPreferences` (`mineralatlas_jewelry_descriptions`). Private Scientific Edition additionally carries `.local/private-v02/laboratories/jewelry_design_atlas.sqlite` (`499,712 B`, FTS4).
- **Interactive 5-Tab Compose Workspace (`JewelryDesignAtlasScreen.kt`):**
  1. **Atlas (`208` Profiles):** Searchable & section-filterable across `8` sections (*Styles*, *Settings*, *Finishes*, *Plating & Coatings*, *Chains*, *Clasps & Findings*, *Techniques*, and dedicated *Enameling*) with inline vector `Canvas` technical glyphs and direct cross-links to `v0.8.3` calculators, **Jewelry History Atlas** periods, and **Gem & Mineral Dictionary**.
  2. **Compare Settings:** Side-by-side comparison across all `25` documented gemstone settings (retention mechanism, construction, historical context, durability, failure points, and repair limits).
  3. **Interactive Anatomy (`10` Diagrams · `50` Hotspots):** Pinch-to-zoom (`1×–3.5×`), drag-to-pan, one-tap **Reset View**, and clickable numbered hotspots covering Ring Front, Ring Side/Gallery, Prong vs. Bezel Cross-Section, Hinged Oval Bangle, Chain Link & Articulation, Necklace & Pendant Bail, Stud/Drop/Leverback Earring, Antique Brooch Reverse, Box & Lobster Clasp Cutaway, and Core Findings — every hotspot linked directly to **Gem & Mineral Dictionary**.
  4. **Vintage Deck (`2011`):** Native searchable bilingual (**English / Persian**) offline conversion of Farshid Roshanravan's original 2011 PowerPoint presentation (`Periods of vintage and estate Jewelry.pptx` + `fa Periods of vintage and estate Jewelry.pptx`, `25` slides), preserving exact title, authorship, educational structure, and cross-links to **Jewelry History Atlas**, while excluding the `26` unverified embedded photographs from redistributable editions pending independent media rights clearance.
  5. **Description Builder (`v0.9.0` Foundation):** Editable offline Inventory, Appraisal Preparation, and Bench Examination composer covering all 28 structured fields with explicit separation of **Observed**, **Measured**, **Estimated**, **Reported**, and **Independently Verified** information and automatic caution alerts whenever stamps, signatures, origin, or user-supplied provenance are unverified.

---

## 2. Database Record Counts & Coverage

| Domain | Records | Key Guardrails & Highlights |
| --- | ---: | --- |
| **Jewelry Styles & Models** | `68` | Rings (`18`), Earrings (`12`), Necklaces (`12`), Bracelets (`9`), Brooches (`7`), Pendants & Regalia (`10`) |
| **Gemstone Settings** | `25` | Distinguishes stone retention vs. setting architecture vs. decorative style + side-by-side compare |
| **Metal Surface Finishes** | `22` | Explicitly separates Mechanical (`8`), Decorative (`11`), and Chemical (`3`) finishes |
| **Plating, Coatings & Surface Treatments** | `18` | Separates Solid, Mechanically Bonded, Electroplated, PVD/DLC, Protective, Chemical Conversion & Historical Enrichment; cross-linked to all 6 `v0.8.3` Plating Calculators |
| **Chain Styles & Link Constructions** | `21` | Link geometry, solid/hollow variations, damage/kink & repair limits; cross-linked to `v0.8.3` Chain Calculators |
| **Clasps, Findings & Mechanisms** | `24` | Explicitly guards against inferring definitive object age solely from clasps/findings |
| **Decorative & Manufacturing Techniques** | `22` | Filigree, granulation, milgrain, mokume-gane, niello, lost-wax, die-striking, electroforming, laser welding, CAD/CAM, SLM, kundan |
| **Dedicated Enameling Subsection** | `8` | Cloisonné, Champlevé, Plique-à-Jour, Basse-Taille, Guilloché Enamel, Grisaille, Painted Enamel, En Ronde Bosse |
| **Interactive Jewelry Anatomy** | `10` diagrams (`50` hotspots) | Pinch-zoom, pan, reset, clickable hotspots, Dictionary deep-links |
| **Owner 2011 Vintage Presentation** | `25` slides (EN + FA) | Farshid Roshanravan (`2011-03-06`); unverified third-party photos excluded from redistributable APKs |
| **Total Atlas Profiles** | **`208`** | Plus `10` interactive anatomy diagrams, `25` bilingual presentation slides & offline Description Builder |
