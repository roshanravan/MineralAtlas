# MineralAtlas Laboratories Architecture (v0.7.0 – v0.7.2)

This document defines the portable database schema, source attribution, scientific guardrails, and Kotlin Multiplatform (KMP)-ready architecture for the **MineralAtlas Specialized Laboratories**:

1. **Fancy Color Diamond Laboratory** (`v0.7.0`, Build 25 — preserved checkpoint, active in Build 26)
2. **Pearl Laboratory** (`v0.7.1`, Build 26 — active authorized milestone)
3. **Laboratory Integration & Scientific Refinement** (`v0.7.2` — pending owner acceptance of Builds 25–26)

---

## 1. Scientific Guardrails & Non-Negotiable Principles

1. **No invented scientific values:** Every hue name, grade rule, defect center, spectroscopic peak, study sample total, historic diamond weight/grade, mollusk taxonomy entry, specific gravity range, and strand standard is verified directly against primary reference texts in `.local/scientific-resources/` and authorized READ-ONLY library backups (`D:\BACKUP\E-Books\GIA`, `D:\BACKUP\E-Books\Gemology`).
2. **No automatic RGB/HSV/HSL color grading:** Visual screen swatches and pearl orbs are explicitly labeled as illustrative hue/overtone aids only. Official colored diamond and pearl grading require standardized daylight viewing environments and physical comparison standards.
3. **No automatic origin or treatment determination:** MineralAtlas provides structured microscopic, X-radiography, micro-CT, SSEF phase-contrast/darkfield, and spectroscopic screening references for educational and examination support only. The Pearl Description Builder never automatically asserts `Natural` origin or `Untreated` status unless explicitly marked as laboratory-verified by the user.
4. **No composite numerical pearl quality score:** Pearl quality comparison displays all **GIA Seven Pearl Value Factors** independently side by side without inventing arbitrary numerical weights or composite quality scores.
5. **Strict system separation & historical continuity:** Official **GIA Colored Diamond Nomenclature** is kept strictly distinct from **Gemewizard Diamond Mode Shorthand**. In Pearl Laboratory, both the **Classic 2011 Nacre Quality** terms (`Acceptable`, `Nucleus Visible`, `Chalky Appearance`, `Peeling / Cracked`) and the **GIA Summer 2025 5-Tier Nacre Classification** (`Excellent`, `Very Good`, `Good`, `Fair`, `Poor`) are preserved side by side with explicit provenance.
6. **Explicit uncertainty & Estimated vs. Measured distinction:** `"Unknown"`, `"Not examined"`, and `"Not applicable"` are supported across examination criteria, and weight/strand estimators explicitly distinguish **Estimated** geometry-based results from **Measured** laboratory values.
7. **Unobtrusive contextual provenance:** Normal UI displays only MineralAtlas's contextual `ⓘ` info icon (`ContextualSourceInfoIcon`) opening a compact offline **Reference Information** dialog with clean publication titles and page/table locators — zero raw filenames, extensions, or verbose inline citations.
8. **Strict Private vs. Standard Edition isolation:** Enriched private SQLite databases (`diamonds.sqlite`, `pearls.sqlite`) remain strictly under `.local/` (gitignored) and are NEVER committed to Git or bundled into Standard Edition APKs. Standard Edition uses independently authored public cores (`FancyDiamondEngine.buildPublicCoreDataset()`, `PearlEngine.buildPublicCoreDataset()`).

---

## 2. Primary Scientific Sources Indexed

| Source ID | Publication | Scope |
| --- | --- | --- |
| `gg` | *Gems & Gemology in Review: Colored Diamonds* (Ed. John M. King, GIA, 2006) | GIA 27-hue circle & 9 Fancy grades (King 1994), Blue (`n=462`, King 1998), Pink (`n=1,490`/`972`, King 2002), Yellow (`n=24,668`/`17,152`/`10,399`, King 2005), Chameleon (`n=39`, Hainschwang 2005), historic diamonds, defect centers, diamond types, treatments |
| `gg_2009–2025` (8 monographs) | *Gems & Gemology* 2009–2025 peer-reviewed diamond monographs (Breeding & Shigley 2009, van der Bogert 2009, Gaillou 2010, Breeding 2018 Green, Eaton-Magaña 2018 Blue/Gray/Violet & Pink/Purple/Red/Brown, 2019 Fancy White/Black, Spring 2025 Winston Red) | Decade grading statistics (`n=90,000+` pink/red/brown, `n=15,000+` blue/gray/violet), modern defect-center TEM/spectroscopy updates, and 22 notable diamonds |
| `gw` | *Gemewizard Fancy Diamond Color Description System* (2010) | GemePro Diamond Mode viewing environment, 6 fancy grades, shorthand rules (`slpP`, `stpR`, `GY/YG`) — strictly separated from GIA |
| `scale` / `cdgs` | *Colored Diamond Grading Scales* (GIA/LMHC) & *Definitions/Tables* (1997) | D–Z scale, face-up color grading, clarity definitions, fluorescence & chameleon report phrasing |
| `gia11` | *GIA Pearls* (GIA, 2011) | 7 Value Factors, 19 Pearl Hues + 3 Neutrals + 3 Near-Neutrals, 7 official shapes + modifiers, mollusk taxonomy, treatments/imitations/X-ray testing, strand lengths, momme/grain units |
| `gia00` | *GIA Pearl Grading: Pearl Description System Manual* (GIA, 2000) | Standardized grading environment, color grids, independent value factor examination criteria |
| `cibjo20` / `cibjo21` | *CIBJO Pearl Blue Book* (2020) & *Pearl Classification Guide* (2021) | International pearl nomenclature, `momme` (`3.75 g` / `18.75 ct` / `75 grains`), `kan` (`3.75 kg`), `methgal` (`4.5 g`), Clause 4.1.6 perpendicular uniform diameter rounding-down rule, Special Care `(SC)` for Abalone & Conch, treatment disclosure |
| `gia21_7vf` / `gia25_nacre` | *GIA 7 Pearl Value Factors* (2021) & *GIA Summer 2025 5-Tier Nacre Update* (*G&G* 2025, pp. 210–211) | Modernized 5-tier Nacre Classification (`Excellent`–`Poor`, visual nacre continuity/"movement") preserved alongside Classic 2011 terms |
| `ssef17_xray` | Krzemnicki et al., *SSEF Simultaneous X-Ray Phase-Contrast & Darkfield Imaging* (*G&G* 2017) | Non-destructive separation of natural, beaded cultured, and non-beaded cultured pearls; X-radiography, micro-CT, and phase-contrast/darkfield capabilities and limitations |

---

## 3. Portable SQLite Schemas (`tools/science/build_laboratories_db.py`)

Both databases preserve 100% backward compatibility with the staging tables (`source`, `reference`, `study_grade`, `search` FTS4) while adding normalized domain tables and FTS4 full-text search across every term.

### 3.1 `diamonds.sqlite` (Packaged in Private Builds 25 & 26 → `.local/private-v02/laboratories/diamonds.sqlite`, `331,776 B`)

| Table | Rows | Contents |
| --- | ---: | --- |
| `source` | 12 | Full bibliographic metadata (`id`, `title`, `author`, `publisher`, `year`, `notes`) covering 2006 core + 2009–2025 *G&G* monographs |
| `hues` | 32 | Exact **27 clockwise GIA hues** (`Red` → `Purplish Red`) + **5 special appearance categories** (`Pink`, `Brown`, `Gray`, `White`, `Black`), hue-specific valid grade arrays, D–Z boundary & low-saturation consolidation rules |
| `grade_terms` | 9 | All **9 GIA Fancy-grade terms** (`Faint` through `Fancy Dark`) with tone/saturation profiles and hue applicability flags |
| `gemewizard_notations` | 5 | Strictly separated Gemewizard shorthand specifications (`slpP`, `stpR`, `GY/YG`, 6 grades, viewing protocol) |
| `color_causes` | 13 | Verified lattice defects & inclusion causes (`N3/Cape`, `C-center Type Ib`, `H3/H4`, `GR1`, `550 nm Pink`, `Brown deformation`, `Boron IIb`, `Hydrogen`, `480 nm Chameleon`, `Amber center`, `Nickel`, `Black inclusions`, `White clouds`) |
| `diamond_types` | 6 | Full diagnostic matrix (`IaA`, `IaB`, `IaAB`, `Ib`, `IIa`, `IIb`) |
| `treatments_screening` | 7 | Irradiation, Irradiation+Annealing, HPHT, Multi-step, Surface Coatings, HPHT/CVD Synthetics, and Natural Cues |
| `terminology` | 10 | Commercial & historical terminology (`Argyle C1–C7 Champagne/Cognac`, `Argyle Pink 1P–9P`, `Canary`, `Cape`, `Chameleon`, `Golconda`, `Olive`, `Fancy White/Black`, `Additional Color`, `Mounted Range`) |
| `studies` & `study_series` | 6 / 74 | Exact verified published distributions: Blue 1998 (`n=462`), Pink 2002 (`n=1,490` / `972`), Yellow 2005 (`n=24,668` / `17,152` / `10,399`), Chameleon 2005 (`n=39`), Pink/Purple/Red/Brown Decade 2018 (`n=90,000+`), Blue/Gray/Violet Decade 2018 (`n=15,000+`) |
| `study_grade` | 8 | Backward-compatible Pink 2002 Table 2 projection (`SUM = 1,490`) |
| `notable_diamonds` | 22 | Hope, Blue Heart, Heart of Eternity, Dresden Green, Star of the South, Allnatt, Steinmetz Pink, Pumpkin, Ocean Dream, Moussaieff Red, Hancock Red, Tiffany Yellow, Agra, Darya-i-Nur, Hortensia, Begum Blue, Idol's Eye, Wittelsbach-Graff, Winston Red (2025), Blue Moon of Josephine, Winston Pink Legacy, Black Orlov |
| `reference` & `search` (FTS4) | 112 | Unified searchable reference and FTS4 full-text index |

### 3.2 `pearls.sqlite` (Active in v0.7.1 Private Build 26 → `.local/private-v02/laboratories/pearls.sqlite`, `294,912 B`, schema v3)

| Table | Rows | Contents |
| --- | ---: | --- |
| `source` | 7 | *GIA Pearls* (2011), *GIA Pearl Grading Manual* (2000), *CIBJO Pearl Blue Book* (2020), *CIBJO Classification Guide* (2021), *GIA 7 Pearl Value Factors* (2021), *GIA Summer 2025 5-Tier Nacre Update* (*G&G* 2025), *SSEF Krzemnicki et al.* (2017) |
| `pearl_hues` | 25 | Exact **19 GIA Pearl Hues** (10 Warm + 9 Cool) + **3 Neutrals** (`White`, `Gray`, `Black`) + **3 Near-Neutrals** (`Silver`, `Cream`, `Brown`) |
| `value_factors` | 34 | All **7 GIA Value Factors** (`Size`, `Shape`, `Color`, `Luster` [5], `Surface` [4], `Nacre Quality` [Classic 2011 + Summer 2025 5-Tier preserved side by side], `Matching` [5]) |
| `mollusk_species` | 15 | Akoya (`Pinctada fucata`), South Sea (`P. maxima`), Tahitian (`P. margaritifera`), Chinese Freshwater (`Hyriopsis cumingii`), Biwa (`H. schlegelii`), Sea of Cortez (`Pteria sterna`), Mabe (`P. penguin`), Natural Gulf/Basra (`P. radiata`), Abalone (`Haliotis`), Conch (`Lobatus/Strombus gigas`), Melo (`Melo melo`), Pipi (`P. maculata`), Quahog (`Mercenaria mercenaria`), Pen Shell (`Pinna/Atrina`), Giant Clam (`Tridacna`) |
| `pearl_shapes` | 13 | All **7 official GIA shapes** (`Round`, `Near-Round`, `Oval`, `Button`, `Drop`, `Semi-Baroque`, `Baroque`) + **6 documented modifiers/forms** (`Circled`, `Keshi`, `Coin`, `Blister`, `Mabe`, `Stick / Biwa`) with axis measurement rules & weight-model mappings |
| `pearl_overtones` | 9 | Documented GIA overtones & optical phenomena (`None`, `Rose`, `Green`, `Blue`, `Violet`, `Silver`, `Gold / Yellow`, `Peacock`, `Orient`) |
| `treatments_testing` | 9 | Bleaching, Maeshori, Dyeing/Silver Nitrate, Gamma Irradiation, Coating/Waxing, Imitations, X-Radiography & Micro-CT, SSEF Phase-Contrast/Darkfield Imaging, and CIBJO Disclosure & Limitations |
| `strand_standards` | 8 | Collar (`12–13 in`), Choker (`14–16 in`), Princess (`17–19 in`), Matinee (`20–24 in`), Opera (`30–36 in`), Rope (`>36 in`), plus exact CIBJO mass conversions (`1 momme = 3.75 g = 18.75 ct = 75 grains`, `1 kan = 3.75 kg`, `1 pearl grain = 0.25 ct = 0.05 g`, `1 methgal = 4.5 g`) |
| `pearl_terminology` | 14 | Searchable glossary terms (`Nacre`, `Overtone`, `Orient`, `Nucleus / Bead`, `Keshi`, `Mabe`, `Baroque`, `Circled`, `Maeshori`, `Conchiolin`, `Calcareous Concretion`, `Flame Structure`, `Momme`, `Special Care (SC)`) integrated with MineralAtlas Dictionary |
| `pearl_studies` & `pearl_study_series` | 2 / 10 | Published GIA / CIBJO pearl reference distributions & structural SG/nacre reference comparisons |
| `reference` & `search` (FTS4) | 127 | Unified searchable reference and FTS4 full-text index |

---

## 4. KMP / Future Cross-Platform Modular Boundary

- **Pure Kotlin Cores (`FancyDiamondEngine.kt`, `PearlEngine.kt`):** Zero `android.*` or `androidx.*` imports. Hold all domain data classes, GIA 27-hue & 19-hue validation rules, description builders, weight/strand geometric engines, comparison engines (zero composite pearl score), and Standard Edition public cores — ready to move verbatim into a future KMP `commonMain` module.
- **Platform Adapters (`FancyDiamondStore.kt`, `PearlStore.kt`):** Encapsulate Android `SQLiteDatabase` asset opening and `SharedPreferences` offline examination/notebook/favorites persistence; swappable with SQLDelight / iOS `UserDefaults` in a future cross-platform phase (post-`v1.0.0`, subject to owner approval).
- **UI Layers (`FancyDiamondLabScreen.kt`, `PearlLabScreen.kt`):** Pure Material 3 Jetpack Compose screens consuming the immutable datasets and engines.
