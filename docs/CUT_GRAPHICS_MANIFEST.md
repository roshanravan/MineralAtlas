# Graphical cut resource manifest

The optional private resource is `assets/cuts/manifest.json`. The renderer accepts schema `1`. The manifest is compiled locally by the owner from a validated graphics archive using `tools/science/build_cut_artwork.py` (with `tools/science/render_cut_metafiles.ps1` for rendering), keeping all working files and generated assets strictly under `.local/`.

## Schema 1 structure (v0.6.1 — Individual Verified Drawings Only)

Top-level JSON object:

- `schema`: integer `1`.
- `cuts`: array of **2,297** verified individual diamond drawing records (`0` composite EPS reference sheets; the four composite sheets *Diamond Shapes Collection — Plate I*, *Plate II*, *Technical Chart 1*, and *Technical Chart 2* are excluded from all packaged application assets, search, favorites, categories, and counts while preserved untouched in `.local/cut-artwork-v060/originals/`).

Each `cuts` element provides:

- `id`: unique identifier matching `[A-Za-z0-9_-]{1,90}` (`asset_<sha256>`).
- `name`: non-empty source label retained internally from the archive.
- `displayName`: clean human-readable display label using verified shape, cutting style, view, and table percentage where supported (e.g., `Oval Brilliant — Crown View · Table 67%`), with no raw filenames or file extensions in normal UI.
- `family`: shape family matching MineralAtlas's `Outline` enum.
- `group`: clean shape/style group label (`25` groups; `Other cuts` renamed to `Specialty cuts`; `Reference sheets (EPS)` removed).
- `style`: cutting style matching `CutStyle` (`Brilliant`, `Step`, `Mixed`, `Historic`, `Cabochon`, `Bead`, `Pearl`, `Other`).
- `tier`: `common` for the **18** curated canonical individual drawings shown in **Common Shapes**, or `advanced` for all remaining individual drawings; **All Cutting Styles** browses all **2,297** drawings.
- `commonRank` & `commonLabel`: ordering and clean title for the 18 curated Common Diamond Shapes (`Round Brilliant`, `Oval Brilliant`, `Princess (Square)`, `Emerald Cut`, `Cushion`, `Pear Brilliant`, `Marquise Brilliant`, `Heart Brilliant`, `Princess (Rectangular)`, `Radiant (Rectangular)`, `Trilliant`, `Triangle`, `Straight Baguette`, `Tapered Baguette`, `French Square`, `Shield`, `Old European`, `Transitional Round`).
- `tablePercent`: optional verified integer table percentage (`810` Crown / Combined drawings across 12 geometrically verified series; `null`/omitted for all Pavilion, Unknown, catalog, patent, and sequential filenames).
- `series`: optional cut series label used to group related table-percentage variations for comparison.
- `relatedQuery`: optional search query linking Common Diamond Shapes to matching cutting-style variations.
- `hasVector`: boolean indicating vector geometry is stored in `assets/cuts/vectors.bin` (`MAV1` binary index covering all `2,297` individual drawings).
- `originalFilename`: internal archive source path(s) retained strictly inside contextual `ⓘ` provenance dialogs (never displayed in ordinary UI).
- `aliases`: array of search strings preserving internal searchability.
- `illustrations`: non-empty array of rendered image records (`file`, `thumbnail`, `view`, `variant`, `source`).

## Isolation, anomaly accounting, and clean UI presentation

- Original source files, SQLite source indices, and rendered private cut assets never ship in Git or in the Standard Edition APK. CI verifies that `assets/cuts/` is absent from the Standard APK, and Build 22 verification confirms `0` composite EPS files exist in either APK.
- Private archive accounting (`2,439` source records → `2,301` unique byte-addressed assets, `138` duplicate records, `4` composite EPS sheets excluded from packaging and preserved in `.local/cut-artwork-v060/originals/`, `2,297` accepted individual drawings with `100%` vector geometry in `assets/cuts/vectors.bin`):
  - Table percentage metadata: `810` Crown/Combined drawings conservatively annotated across 12 geometrically verified series (`table-percent-audit.csv`).
  - Views (`2,297` packaged drawings): `1,131` `Combined`, `630` `Crown`, `512` `Pavilion`, and `24` `Unknown` (retained internally without inventing views and hidden from normal UI filter chips/labels).
- In private builds, **Diamond Shapes & Cuts** (`CutLibrary.kt`) presents clean professional metadata only (shape, cutting style, Crown/Pavilion/Combined view, verified table %) with zero technical labels (`WMF`, `EPS`, `Reference sheets`, `lossless vector rendering`, `Other`, or raw filenames), theme-aware rendering styles, pinch-to-zoom/pan, persisted `cut_artwork_prefs` and `cut_artwork_favorites`, side-by-side table-% comparison, and an unobtrusive contextual `ⓘ` provenance dialog.
- Standard builds provide independently created outline measurement schematics in the Weight Estimators rather than private cutting-style illustrations.
