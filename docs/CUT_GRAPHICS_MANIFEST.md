# Graphical cut resource manifest

The optional private resource is `assets/cuts/manifest.json`. The renderer accepts schema `1`. The manifest is compiled locally by the owner from a validated graphics archive using `tools/science/build_cut_artwork.py` (with `tools/science/render_cut_metafiles.ps1` for WMF rendering), keeping all working files and generated assets strictly under `.local/`.

## Schema 1 structure (Build 19 extensions)

Top-level JSON object:

- `schema`: integer `1`.
- `cuts`: array of unique cut drawing records (`2,351` total in private builds: `50` individual extracted EPS multi-view shape cells + `2,301` unique WMF/EPS archive records).

Each `cuts` element provides:

- `id`: unique identifier matching `[A-Za-z0-9_-]{1,90}` (`asset_<sha256>` for the `2,301` original archive assets; `eps_common_<slug>` for the `50` individual EPS cells).
- `name`: non-empty source label retained from the archive.
- `displayName`: optional human-readable display label (e.g., `Oval Brilliant — Crown View · Table 67%` or `Classic Round`), stripping raw file extensions.
- `family`: shape family matching MineralAtlas's `Outline` enum (`Round`, `Oval`, `Cushion`, `Rectangle`, `Square`, `Pear`, `Marquise`, `Heart`, `Triangle`, `Octagon`, `Hexagon`, `Kite`, `Shield`, `Custom`).
- `group`: optional source archive family label (defaults to `family` when omitted).
- `style`: cutting style matching `CutStyle` (`Brilliant`, `Step`, `Mixed`, `Historic`, `Cabochon`, `Bead`, `Pearl`, `Other`).
- `tier`: optional browsing tier (`common`, `common_extended`, or `advanced`; defaults to `advanced`).
- `commonRank`: optional integer ordering for `Common Shapes`.
- `tablePercent`: optional verified integer table percentage (extracted conservatively ONLY for 12 geometrically verified Crown/Crn-Pav series; `null`/omitted for all Pavilion, Unknown, catalog, patent, and sequential filenames).
- `series`: optional cut series label used to group related table-percentage variations for comparison.
- `relatedQuery`: optional search query linking Common EPS shapes to matching Advanced WMF variations.
- `hasVector`: optional boolean indicating lossless vector geometry is stored in `assets/cuts/vectors.bin` (`MAV1` binary index covering all `2,297` WMF assets).
- `originalFilename`: optional internal archive source path(s) retained strictly for expandable technical provenance.
- `aliases`: array of search strings (display names, source names, table-% queries, archive paths, family labels, and original illustration IDs).
- `illustrations`: non-empty array of rendered image records.

Each `illustrations` element provides:

- `view`: one of `FaceUp`, `Crown`, `Pavilion`, `Side`, `Combined`, or `Unknown` (`Combined` covers paired crown/pavilion source sheets; `Unknown` marks duplicate assets whose source records span conflicting view folders).
- `variant`: human-readable drawing variant label (for example `Source drawing`).
- `source`: non-empty local source attribution path(s).
- `file`: PNG or WebP basename immediately below `assets/cuts/`, matching `[A-Za-z0-9_-]+\.(png|webp)` with decoded dimensions at most `4096 × 4096` pixels.
- `thumbnail`: optional PNG or WebP thumbnail basename immediately below `assets/cuts/` (defaults to `file` when omitted; generated at 160 px max dimension in the private pipeline).

## Isolation, anomaly accounting, and browsing

- Original WMF/EPS source files, SQLite source indices, and rendered private WebP assets never ship in Git or in the standard APK. CI verifies that `assets/cuts/` is absent from the standard debug APK.
- Private archive totals (`2,439` source records → `2,301` unique byte-addressed assets, `138` duplicate records, `0` render failures) plus `50` individual 300-DPI transparent multi-view cells extracted from `DiamondSketchShapes` Parts 1 & 2 (`20` primary common shapes + `30` classic/specialty shapes) and `assets/cuts/vectors.bin` (`MAV1`, `2.88 MB`, 100% lossless vector polylines for all `2,297` WMF drawings):
  - Table percentage metadata: `810` Crown/Combined drawings conservatively annotated across 12 geometrically verified series (`0.0%` error vs WMF geometry); all non-table numeric IDs and `Pavilion`/`Unknown` views left unannotated (`table-percent-audit.csv`).
  - Views (archive assets): `1,135` `Combined` (including `4` full EPS reference sheets and `3` `Bead/Both` paired drawings), `630` `Crown`, `512` `Pavilion`, and `24` `Unknown` (`15` view-conflict duplicate assets + `9` single-view `Bead/Single` drawings retained without inventing views).
  - Multi-source duplicates (`34` assets): mapped to their agreed shape family (`25` `Round`, `6` `Cushion`, `3` `Shield`) with explicit multi-source group labels and all original source paths preserved.
- In private builds, `CutLibrary` provides two primary modes — **Common Shapes** (default) and **Advanced Archive** (`26` primary-shape-first groups) — displaying clean shape, view, and verified technical metadata names (never raw archive filenames in normal headers), native Compose `Canvas` vector rendering, theme-aware defaults (`Professional blue` on soft Light surface; `Bright cyan` on dark AMOLED/Dark surface), **Monochrome / Professional blue / Bright cyan** styles, **Fine / Standard / Bold** stroke presets, **Original** monochrome-on-white restore, pinch-to-zoom/pan, persisted `cut_artwork_prefs` and `cut_artwork_favorites`, table-% filtering/sorting/side-by-side comparison, compact `Source: Diamond Cut Technical Archive ⓘ` attribution with full offline provenance dialog, and relevance-gated `CutReferenceLink` buttons across weight calculators, calibrated tables, and dictionary entries.
- Standard builds do not display placeholder cutting-style illustrations in `CutLibrary`. Instead, the Weight Estimator and Reverse Weight Calculator provide independently created outline measurement schematics showing Length/Diameter, Width, and Total Depth axes without invented facet geometry.
