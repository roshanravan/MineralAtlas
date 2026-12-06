# Graphical cut resource manifest

The optional private resource is `assets/cuts/manifest.json`. The renderer accepts schema `1`. The manifest is compiled locally by the owner from a validated graphics archive using `tools/science/build_cut_artwork.py` (with `tools/science/render_cut_metafiles.ps1` for rendering), keeping all working files and generated assets strictly under `.local/`.

## Schema 1 structure (v0.6.1 Build 23 — Preserved Individual Collection & Verified Classifications)

Top-level JSON object:

- `schema`: integer `1`.
- `cuts`: array of **2,297** verified individual diamond drawing records (`0` composite EPS reference sheets).
  - **Excluded (4 composite sheets ONLY):** *Diamond Shapes Collection — Plate I*, *Diamond Shapes Collection — Plate II*, *Diamond Shapes Collection — Technical Chart 1*, and *Diamond Shapes Collection — Technical Chart 2* are excluded from all packaged application assets, search, favorites, categories, and counts while preserved untouched in `.local/cut-artwork-v060/originals/`.
  - **Preserved (2,297 individual drawings — 100% identity parity):** Every single one of the `2,297` individual WMF drawings from the `2,301`-asset archive (`2,301 − 4 = 2,297`) is preserved with original stable `asset_<sha256>` identifiers, original facet geometry, Crown / Pavilion / Combined views, verified table percentages (`810`), and `100%` lossless vector geometry in `assets/cuts/vectors.bin`.

Each `cuts` element provides:

- `id`: stable byte-addressed identifier matching `[A-Za-z0-9_-]{1,90}` (`asset_<sha256>`), preserving existing user favorites and preferences across upgrades.
- `name`: original archive stem retained internally.
- `displayName`: clean human-readable display label using verified cutting style / shape, view, and table percentage where supported (e.g., `Old Mine Cut — Crown & Pavilion · Variation 1`, `Brazilian Old Mine Cut — Crown & Pavilion`, `Old European Cut — Crown & Pavilion · Table 54%`, `Oval Brilliant — Crown View · Table 67%`), with no raw filenames or file extensions in normal UI.
- `family`: verified geometric outline matching MineralAtlas's `Outline` enum (`Round`, `Oval`, `Cushion`, `Rectangle`, `Square`, `Pear`, `Marquise`, `Heart`, `Triangle`, `Octagon`, `Hexagon`, `Kite`, `Shield`, `Custom`).
- `group`: clean shape/style group label (`25` groups; `Other cuts` renamed to `Specialty cuts`; `Reference sheets (EPS)` removed).
- `style`: broad cut style matching `CutStyle` (`Brilliant`, `Step`, `Mixed`, `Historic`, `Cabochon`, `Bead`, `Pearl`, `Other`).
- `cuttingStyle`: optional verified cutting-style name assigned **only** when supported by original archive folder and filename evidence (`1,414` verified drawings). Generic numbered catalog/patent drawings (`858`) and multi-folder shared-geometry templates (`25`) leave `cuttingStyle` omitted (`null`) rather than inferring a cutting style solely from outline shape or table percentage.
- `classificationStatus`: internal traceability flag — `"verified"` (`1,414`), `"shared_geometry"` (`25`), or `"unresolved"` (`858`), exported in `.local/cut-artwork-v060/classification-audit.csv`.
- `browseCategory`: primary category grouping — `"historic"` (`164` verified Antique & Historic drawings), `"specialty"` (`754` Specialty Cuts), or `"standard"` (`1,379` modern cuts).
- `tier`: `"common"` for the **27** curated individual drawings in **Common Cuts** (including `Old Mine Cut`, `Old European Cut`, `Transitional Cut`, `Antique Cushion`, `Rose Cut`, `Double Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, `Square Emerald (Asscher-Style)`, `Briolette`, and all classic modern cuts), or `"advanced"` for all remaining individual drawings.
- `commonRank` & `commonLabel`: ordering and clean title for the 27 curated Common Cuts.
- `tablePercent` & `series`: optional verified integer table percentage (`810` Crown / Combined drawings across 12 geometrically verified series; omitted for all Pavilion, Unknown, catalog, patent, and sequential filenames).
- `hasVector`: boolean indicating vector geometry is stored in `assets/cuts/vectors.bin` (`MAV1` binary index covering all `2,297` individual drawings).
- `originalFilename`: internal archive source path(s) retained strictly inside contextual `ⓘ` provenance dialogs.
- `aliases`: non-conflating verified terminology & search aliases (`Old Mine`, `Old Mine Cut`, `OMC`, `Old European`, `Old European Cut`, `OEC`, `Transitional`, `Antique Cushion`, `Rose Cut`, `Double Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, `Mazarin`, `Peruzzi`, `Lisbon`, `Pendeloque`, etc.).
- `illustrations`: non-empty array of rendered image records (`file`, `thumbnail`, `view`, `variant`, `source`).

## Before-and-After Inventory & Verified Historical Classification Audit (Build 22 → Build 23)

| Metric | Build 21 (with EPS) | Build 22 | Build 23 (Corrected) |
| --- | --- | --- | --- |
| Original archive distinct assets | `2,301` (`2,297` WMF + `4` EPS) | `2,301` | `2,301` |
| Excluded composite EPS sheets | `0` | `4` (Plate I, Plate II, Tech Chart 1, Tech Chart 2) | `4` (preserved in `.local/.../originals/`) |
| Packaged individual drawings | `2,297` (+ `4` EPS + `50` EPS crops) | `2,297` (`0` EPS) | **`2,297`** (`0` EPS; `100%` WMF ID parity) |
| Curated Common Cuts entries | `50` EPS-cropped cells | `18` (omitted Old Mine, Rose, Single, Swiss, Table) | **`27`** verified individual WMF drawings |
| Global search scope | Restricted when on Common tab | Restricted to 18 Common entries when on Common tab | **Global across all 2,297 drawings from every tab** |
| Browsing categories | 2 tiers | 2 tiers | **5 categories:** All Cuts · Common Cuts · Antique & Historic · Specialty Cuts · Favorites |

### Verified Historical & Antique Cutting Styles (`164` drawings in Antique & Historic)

| Historical Cutting Style | Verified Status | Individual WMF Drawings | Original Archive Source |
| --- | --- | --- | --- |
| **Old Mine Cut** | **Verified & Restored** | **9** | `Old Cuts/Mine/` (`Mine1`, `Mine2`, `Brazil` × Crown/Pavilion/Combined) |
| **Old European Cut** | **Verified** | **26** | `Old Cuts/European/` (`Eur48–58`, `Eur48L–58L`, `EurPavL`, `OldEurp`) |
| **Transitional Cut** | **Verified** | **23** exclusive (+ 22 shared Crown templates) | `Old Cuts/Transition/` (`Tran52L–73L`, `TranPavL`; 22 shared crowns flagged `shared_geometry`) |
| **Antique Cushion** | **Verified** | **6** | `Old Cuts/Cushion/` (`Cush91`, `Cush94` × 3 views) |
| **Rose Cut** | **Verified** | **39** | `Old Cuts/Rose/` (Dutch, Half-Dutch, Antwerp, Cross, 3/6/12-Facet, Shield, Modified, Navette, Pear) + `Round/Firerose` |
| **Double Rose Cut** | **Verified** | **1** exclusive (+ shared crown/pavilion) | `Old Cuts/Rose/Crn-Pav/Rosdbl.wmf` |
| **Single Cut** | **Verified** | **6** | `Round/Single*`, `Round/Rdsingl*` (8/8 cut) |
| **Swiss Cut** | **Verified** | **3** | `Round/Swiss*` (16/16 cut) |
| **Table Cut** | **Verified** | **6** | `Step/Table1*` (square), `Step/Table2*` (rectangular) |
| **Mazarin Cut** | **Verified** | **3** | `Old Cuts/Odd/Mazarin*` |
| **Peruzzi Cut** | **Verified** | **3** | `Old Cuts/Odd/Perruzi*` |
| **Lisbon Cut** | **Verified** | **3** | `Old Cuts/Odd/Lisbon*` |
| **Pendeloque Cut** | **Verified** | **3** | `Old Cuts/Pear/Pendlog*` |
| **Antique Marquise** | **Verified** | **3** | `Old Cuts/Marquise/Odmq8*` |
| **Early Brilliant** | **Verified** | **9** | `Old Cuts/Early/` (`Early1/3`, `Early2`, `Early60`) |
| **20th-Century Cut** | **Verified** | **3** | `Old Cuts/Round/Twenty*` |
| **English Round** | **Verified** | **9** | `Round/Engrd*`, `Round/Engrd2*`, `Round/Engstar*` |
| **Half Brilliant** | **Verified** | **2** exclusive (+ shared flat base) | `Round/Halfbrl*` |
| **French Cut** | **Verified** | **3** | `Square/French*` |
| **Carré Cut** | **Verified** | **3** | `Step/Carree*` |
| **Point Cut** | **Absent from individual WMF archive** | **0** | Not present as an individual WMF file (only existed on excluded composite EPS sheet `content.eps`). Not fabricated or substituted. |

### Corrected Variation Counts vs. Broad Outline-Family Links

| Cutting Style | Build 22 Misleading Count | Build 23 Verified Cutting-Style Variations | Explicit Outline-Family Link |
| --- | --- | --- | --- |
| **Old Mine Cut** | *Missing from Common & `"old"` search* | **9** (`Old Mine Cut variations (9)`) | `Explore related cushion cuts (79)` |
| **Old European Cut** | `154` (entire Old Cuts folder) | **26** (`Old European Cut variations (26)`) | `Explore related round cuts (585)` |
| **Transitional Cut** | `154` (entire Old Cuts folder) | **23** (`Transitional Cut variations (23)`) | `Explore related round cuts (585)` |
| **Round Brilliant** | `529` (broad Round match) | **103** (`Round Brilliant variations (103)`) | `Explore related round cuts (585)` |
| **Oval Brilliant** | `212` (entire Oval folder) | **132** (`Oval Brilliant variations (132)`) | `Explore related oval cuts (212)` |
| **Princess Cut (Square)** | `245` (entire Square folder) | **73** (`Princess Cut (Square) variations (73)`) | `Explore related square cuts (257)` |
| **Emerald Cut** | `72` (included Square Emerald / Step83) | **62** (`Emerald Cut variations (62)`) | `Explore related octagon cuts (84)` |

## Isolation, anomaly accounting, and clean UI presentation

- Original source files, SQLite source indices, and rendered private cut assets never ship in Git or in the Standard Edition APK. CI verifies that `assets/cuts/` is absent from the Standard APK, and Build 23 verification confirms `0` composite EPS files exist in either APK.
- Views (`2,297` packaged drawings): `1,131` `Combined`, `630` `Crown`, `512` `Pavilion`, and `24` `Unknown` (retained internally without inventing views and hidden from normal UI filter chips/labels).
- Unresolved generic catalog/patent drawings (`858`, e.g., `Others/Cut*`, `Round66..99`, `Oval77..99`, `Cush50..99`, `SqBrill64..99`, `RectBrill65..99`, `Step1..99`, `USD*`, `Shape1..6`) remain accessible across browsing & search without fabricated cutting-style labels.
- Standard builds provide independently created outline measurement schematics in the Weight Estimators rather than private cutting-style illustrations.
