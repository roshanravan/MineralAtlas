# MineralAtlas Laboratories Architecture (v0.7.0 – v0.7.2)

This document defines the portable database schema, source attribution, scientific guardrails, and Kotlin Multiplatform (KMP)-ready architecture for the **MineralAtlas Specialized Laboratories**:

1. **Fancy Color Diamond Laboratory** (`v0.7.0`, Build 25 — active authorized milestone)
2. **Pearl Laboratory** (`v0.7.1` — database enriched and verified concurrently during `v0.7.0` extraction; UI implementation scheduled for `v0.7.1`)
3. **Laboratory Integration & Scientific Refinement** (`v0.7.2`)

---

## 1. Scientific Guardrails & Non-Negotiable Principles

1. **No invented scientific values:** Every hue name, grade rule, defect center, spectroscopic peak, study sample total, historic diamond weight/grade, mollusk taxonomy entry, and strand length is verified directly against primary reference texts in `.local/scientific-resources/`.
2. **No automatic RGB/HSV/HSL color grading:** Visual screen swatches are explicitly labeled as illustrative hue aids only. As documented in King et al. (*Gems & Gemology*, 1994, pp. 147–148), official fancy colored diamond grading requires face-up visual comparison by a trained grader against physical masterstones and Munsell comparators in a standardized daylight viewing box.
3. **No automatic origin or treatment determination:** MineralAtlas provides structured microscopic and spectroscopic screening references for educational and examination support only. Definitive natural vs. treated or laboratory-grown determinations require FTIR, cryogenic UV-Vis, photoluminescence (PL), and fluorescence imaging (or X-radiography for pearls).
4. **Strict system separation:** Official **GIA Colored Diamond Nomenclature** (27 hues, 9 Fancy-grade terms, final hue always dominant, no `"slightly"`/`"strongly"` words) is kept strictly distinct from **Gemewizard Diamond Mode Shorthand** (`slpP`, `stpR`, `GY/YG`, 6 documented fancy grades) and colored-gemstone terminology.
5. **Explicit uncertainty:** `"Unknown / Not examined"` is supported across grade, modifier, color distribution, and diamond type fields.
6. **Unobtrusive contextual provenance:** Normal UI displays only MineralAtlas's contextual `ⓘ` info icon (`ContextualSourceInfoIcon`) opening a compact offline **Reference Information** dialog with clean publication titles and page/table locators — zero raw filenames, extensions, or verbose inline citations.
7. **Strict Private vs. Standard Edition isolation:** Enriched private SQLite databases (`diamonds.sqlite`, `pearls.sqlite`) remain strictly under `.local/` (gitignored) and are NEVER committed to Git or bundled into Standard Edition APKs. Standard Edition uses an independently authored public core (`FancyDiamondEngine.buildPublicCoreDataset()`).

---

## 2. Primary Scientific Sources Indexed

| Source ID | Publication | Scope |
| --- | --- | --- |
| `gg` | *Gems & Gemology in Review: Colored Diamonds* (Ed. John M. King, GIA, 2006) | GIA 27-hue circle & 9 Fancy grades (King 1994), Blue (`n=462`, King 1998), Pink (`n=1,490`/`972`, King 2002), Yellow (`n=24,668`/`17,152`/`10,399`, King 2005), Chameleon (`n=39`, Hainschwang 2005), 18 historic/notable diamonds, defect centers, diamond types, treatments |
| `gw` | *Gemewizard Fancy Diamond Color Description System* (2010) | GemePro Diamond Mode viewing environment, 6 fancy grades, shorthand rules (`slpP`, `stpR`, `GY/YG`) — strictly separated from GIA |
| `scale` | *Colored Diamond Grading Scales & Report Glossary* (GIA / LMHC) | D–Z scale, fancy color overview, fluorescence statistics, chameleon report phrasing |
| `cdgs` | *Colored Diamond Definitions and Reference Tables* (GIA / Atlas-Tenhagen 1997) | Face-up color grading, clarity definitions, proportion reference tables |
| `gia11` | *GIA Pearls* (GIA, 2011) | 7 Value Factors, 19 Pearl Hues + 3 Neutrals + 3 Near-Neutrals, mollusk species taxonomy, treatments/imitations/X-ray testing, strand lengths, momme/grain weight units |
| `gia00` | *GIA Pearl Grading: Pearl Description System Manual* (GIA, 2000) | Standardized grading environment, color grids, independent value factor examination criteria |

---

## 3. Portable SQLite Schemas (`tools/science/build_laboratories_db.py`)

Both databases preserve 100% backward compatibility with the staging tables (`source`, `reference`, `study_grade`, `search` FTS4) while adding normalized domain tables and FTS4 full-text search across every term.

### 3.1 `diamonds.sqlite` (Active in v0.7.0 Private Build 25 → `.local/private-v02/laboratories/diamonds.sqlite`)

| Table | Rows | Contents |
| --- | ---: | --- |
| `source` | 4 | Full bibliographic metadata (`id`, `title`, `author`, `publisher`, `year`, `notes`) |
| `hues` | 32 | Exact **27 clockwise GIA hues** (`Red` → `Purplish Red`) + **5 special appearance categories** (`Pink`, `Brown`, `Gray`, `White`, `Black`), hue-specific valid grade arrays, D–Z boundary & low-saturation consolidation rules |
| `grade_terms` | 9 | All **9 GIA Fancy-grade terms** (`Faint` through `Fancy Dark`) with tone/saturation profiles and hue applicability flags |
| `gemewizard_notations` | 5 | Strictly separated Gemewizard shorthand specifications (`slpP`, `stpR`, `GY/YG`, 6 grades, viewing protocol) |
| `color_causes` | 13 | Verified lattice defects & inclusion causes (`N3/Cape`, `C-center Type Ib`, `H3/H4`, `GR1`, `550 nm Pink`, `Brown deformation`, `Boron IIb`, `Hydrogen`, `480 nm Chameleon`, `Amber center`, `Nickel`, `Black inclusions`, `White clouds`) |
| `diamond_types` | 6 | Full diagnostic matrix (`IaA`, `IaB`, `IaAB`, `Ib`, `IIa`, `IIb`) |
| `treatments_screening` | 7 | Irradiation, Irradiation+Annealing, HPHT, Multi-step, Surface Coatings, HPHT/CVD Synthetics, and Natural Cues |
| `terminology` | 10 | Commercial & historical terminology (`Argyle C1–C7 Champagne/Cognac`, `Argyle Pink 1P–9P`, `Canary`, `Cape`, `Chameleon`, `Golconda`, `Olive`, `Fancy White/Black`, `Additional Color`, `Mounted Range`) |
| `studies` & `study_series` | 4 / 62 | Exact verified published distributions: Blue 1998 (`n=462`, clarity `n=294`), Pink 2002 (`n=1,490` Type I `1,166` / Type II `324`, modifiers `n=972`), Yellow 2005 (`n=24,668`, clarity `n=17,152`, spectroscopic Type I groups `n=10,399`), Chameleon 2005 (`n=39`: `31` Classic + `8` Reverse) |
| `study_grade` | 8 | Backward-compatible Pink 2002 Table 2 projection (`SUM = 1,490`) |
| `notable_diamonds` | 18 | Hope, Blue Heart, Heart of Eternity, Dresden Green, Star of the South, Allnatt, Steinmetz Pink, Pumpkin, Ocean Dream, Moussaieff Red, Hancock Red, Tiffany Yellow, Agra, Darya-i-Nur, Hortensia, Begum Blue, Idol's Eye, Wittelsbach |
| `reference` & `search` (FTS4) | 108 | Unified searchable reference and FTS4 full-text index |

### 3.2 `pearls.sqlite` (Prepared Concurrently for v0.7.1 → `.local/laboratories-staging-v01/built/pearls.sqlite`)

| Table | Rows | Contents |
| --- | ---: | --- |
| `source` | 2 | *GIA Pearls* (2011) & *GIA Pearl Description System Manual* (2000) |
| `pearl_hues` | 25 | Exact **19 GIA Pearl Hues** (10 Warm + 9 Cool) + **3 Neutrals** (`White`, `Gray`, `Black`) + **3 Near-Neutrals** (`Silver`, `Cream`, `Brown`) |
| `value_factors` | 29 | All **7 GIA Value Factors** (`Size`, `Shape` [7], `Color` [Bodycolor/Overtone/Orient], `Luster` [5], `Surface` [4], `Nacre Quality` [4], `Matching` [5]) |
| `mollusk_species` | 11 | Akoya (`Pinctada fucata`), South Sea (`P. maxima`), Tahitian (`P. margaritifera`), Chinese Freshwater (`Hyriopsis cumingii`), Biwa (`H. schlegelii`), Sea of Cortez (`Pteria sterna`), Mabe (`P. penguin`), Natural Gulf (`P. radiata`), Abalone (`Haliotis`), Conch (`Strombus gigas`), Melo (`Melo melo`) |
| `treatments_testing` | 7 | Bleaching, Maeshori, Dyeing/Silver Nitrate, Gamma Irradiation, Coating/Waxing, Imitations, and X-Radiography testing |
| `strand_standards` | 8 | Collar (`12–13 in`), Choker (`14–16 in`), Princess (`17–19 in`), Matinee (`20–24 in`), Opera (`30–36 in`), Rope (`>36 in`), plus `1 momme = 3.75 g = 18.75 ct` and `1 pearl grain = 0.25 ct` |
| `reference` & `search` (FTS4) | 89 | Unified searchable reference and FTS4 full-text index |

---

## 4. KMP / Future Cross-Platform Modular Boundary

- **Pure Kotlin Core (`FancyDiamondEngine.kt`):** Zero `android.*` or `androidx.*` imports. Holds all domain data classes, GIA 27-hue validation rules, description builder, dual-system GIA/Gemewizard interpreter, side-by-side comparison engine, and Standard Edition public core — ready to move verbatim into a future KMP `commonMain` module.
- **Platform Adapter (`FancyDiamondStore.kt`):** Encapsulates Android `SQLiteDatabase` asset opening and `SharedPreferences` local notebook/favorites persistence; swappable with SQLDelight/iOS `UserDefaults` in a future cross-platform phase (post-`v1.0.0`, subject to owner approval).
- **UI Layer (`FancyDiamondLabScreen.kt`):** Pure Material 3 Jetpack Compose UI consuming `DiamondLabDataset` and `FancyDiamondEngine`.
