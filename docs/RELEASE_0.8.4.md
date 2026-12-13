# MineralAtlas v0.8.4 — Jewelry Design, Styles, Settings & Manufacturing Atlas (Build 38)

- **Version:** `0.8.4` (`versionCode = 38`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — Part II of the Professional Jewelry Expansion Master Plan (`v0.7.0`–`v0.8.3` checkpoints preserved untouched; stopped cleanly before `v0.9.0`)
- **Branch:** `ag/jewelry-design-settings-atlas-v084` (stacked on verified `v0.8.3` Build 37 head `e513231`, Draft PRs #21–#36 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.8.4 Build 38

### 1.1 Jewelry Design, Styles, Settings & Manufacturing Atlas (`JewelryDesignAtlasEngine.kt`, `JewelryDesignAtlasStore.kt`, `JewelryDesignAtlasScreen.kt`, `build_jewelry_design_atlas_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/jewelry_design_atlas.json` [`204,603 B`] + Private `.local/private-v02/laboratories/jewelry_design_atlas.sqlite` [`499,712 B`, FTS4]):**
  - **`208` Illustrated Searchable Profiles** across 8 sections:
    - **Jewelry Styles & Models (`68`):** Rings (`18`), Earrings (`12`), Necklaces (`12`), Bracelets (`9`), Brooches (`7`), Pendants & Regalia (`10`).
    - **Gemstone Setting Atlas (`25` + Side-by-Side Comparison):** Prong, Shared Prong, Double Claw, V-Prong, Basket, Full/Semi-Bezel, Collet, Channel, Bar, Classic/Micro/French/Scalloped Pavé, Bead & Grain, Bright Cut, Flush/Gypsy, Invisible, Tension, Illusion, Fishtail, Buttercup, Belcher, Closed-Back & Foil-Backed.
    - **Metal Surface Finishes (`22`):** Explicitly separating Mechanical (`8`), Decorative (`11`), and Chemical (`3`) finishes (High Polish, Satin, Brushed, Florentine, Hammered, Diamond-Cut, Reticulated, Guilloché, Oxidized, Patinated, etc.).
    - **Plating, Coatings & Surface Treatments (`18`):** Distinguishing Solid Alloys, Mechanically Bonded (Gold-Filled, RGP, Sheffield Plate), Electroplated (Rhodium, Gold, Silver, Pd, Pt, Ru, Vermeil), Vapor-Deposited (PVD, DLC), Protective (E-Coating), Chemical Conversion (Anodizing), and Historical Surface Enrichment (Depletion & Fire Gilding), cross-linked to all 6 `v0.8.3` Plating Calculators.
    - **Chain Styles & Link Constructions (`21`):** Cable, Anchor/Mariner, Curb, Cuban, Figaro, Rope, French Rope, Byzantine, Wheat/Spiga, Foxtail, Snake, Box/Venetian, Herringbone, Belcher/Rolo, Singapore, Popcorn, Omega, Mesh, Ball, Paperclip & Franco, cross-linked to `v0.8.3` Chain Calculators.
    - **Clasps, Findings & Mechanisms (`24`):** Lobster, Spring Ring, Box, Tongue & Groove, Toggle, Barrel, Bayonet, Fishhook, Magnetic, Fold-Over, Safety Chain, Earring Posts/Backs/Omega/French Clip/Leverback, Antique C-Clasp, Trombone, Rollover Safety, Bails, Jump Rings, End Caps & Convertible Hinges (explicitly warning never to date pieces solely by clasp).
    - **Decorative & Manufacturing Techniques (`22`) + Dedicated Enameling Subsection (`8`):** Filigree, Granulation, Milgrain, Repoussé & Chasing, Mokume-Gane, Niello, Pietra Dura, Intaglio & Cameo, Openwork, Lost-Wax Casting, Die Striking, Forging, Electroforming, Hollow Construction, Soldering, Laser Welding, CAD/CAM & SLM, Kundan, Cannetille, Piqué, Marcasite + **Cloisonné, Champlevé, Plique-à-Jour, Basse-Taille, Guilloché Enamel, Grisaille, Painted Enamel & En Ronde Bosse**.
  - **Interactive Jewelry Anatomy (`10` Pinch-to-Zoom Technical Diagrams · `50` Clickable Hotspots):** Front/Side Ring, Prong vs. Bezel Cross-Section, Hinged Oval Bangle, Chain Link, Necklace & Bail, Earring, Antique Brooch Reverse, Box & Lobster Clasp Cutaway, and Core Findings — linked directly to **Gem & Mineral Dictionary**.
  - **Native Bilingual Conversion of Farshid Roshanravan's 2011 PowerPoint Presentation:** Preserves exact title (*Periods of Vintage and Estate Jewelry*), authorship (`Farshid Roshanravan`, `2011-03-06`), and all `25` English & Persian slides natively searchable offline and cross-linked to **Jewelry History Atlas** (`26` embedded photographs excluded from redistributable editions pending third-party image rights clearance).
  - **Offline Professional Jewelry Description Builder (`v0.9.0` Foundation):** Supports all 28 structured examination fields, `Unknown / Not examined` states, Inventory / Appraisal Preparation / Bench Examination Notes output strictly separating Observed, Measured, Estimated, Reported & Verified facts, with offline Save / Edit / Load / Delete / Copy.
- **Universal Tool Finder Integration:** Expanded to **`73`** implemented features & subtools routing all Master Plan natural-language queries directly to the matching tool or atlas section. See [JEWELRY_DESIGN_ATLAS_ARCHITECTURE.md](JEWELRY_DESIGN_ATLAS_ARCHITECTURE.md).

---

## 2. Build 38 Verification & Release Package (`.local/releases/v0.8.4-build38/`)

- **Automated Tests:** **`58 / 58` Python tests** (`55` `tools/science` + `3` `tools/release`) + **`120 / 120` Android JVM tests** across `30` suites = **`178 / 178` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 38 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.8.4-build38-jewelry-design-atlas-private-debug.apk` | `185,938,595` | `d364010091967ce9a1e39503db2afb4d164a322b11b592701fb0cf7aea162fc0` | `7,895` (`7,880` private + `15` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.8.4-build38-jewelry-design-atlas-debug.apk` | `14,754,509` | `bde964db2862b789a8396dbc75d8db5a20d66f27cb079c6c2bd68438a39236b5` | `15` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.8.4-build38-community-beta-debug.apk` | `14,754,509` | `413cf30e589655e35609f871a38af3790fbaefa7b96ad9245434a02d17fae449` | `15` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
