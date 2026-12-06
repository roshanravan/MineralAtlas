# Graphical cut resource manifest

The optional private resource is `assets/cuts/manifest.json`. The renderer accepts schema `1`. The manifest is compiled locally by the owner from a validated graphics archive using `tools/science/build_cut_artwork.py` (with `tools/science/render_cut_metafiles.ps1` for WMF rendering), keeping all working files and generated assets strictly under `.local/`.

## Schema 1 structure

Top-level JSON object:

- `schema`: integer `1`.
- `cuts`: array of unique cut drawing records.

Each `cuts` element provides:

- `id`: unique identifier matching `[A-Za-z0-9_-]{1,90}` (content-addressed `asset_<sha256>` in the private archive build).
- `name`: non-empty display label retained from the source archive (source names are not individually verified cutting-style classifications).
- `family`: shape family matching MineralAtlas's `Outline` enum (`Round`, `Oval`, `Cushion`, `Rectangle`, `Square`, `Pear`, `Marquise`, `Heart`, `Triangle`, `Octagon`, `Hexagon`, `Kite`, `Shield`, `Custom`).
- `group`: optional source archive family label (defaults to `family` when omitted), such as `Round brilliant`, `Old Cuts`, `Step cuts`, or `Multiple source groups`.
- `style`: cutting style matching `CutStyle` (`Brilliant`, `Step`, `Mixed`, `Historic`, `Cabochon`, `Bead`, `Pearl`, `Other`).
- `aliases`: array of search strings (source names, archive paths, family labels, and original illustration IDs).
- `illustrations`: non-empty array of rendered image records.

Each `illustrations` element provides:

- `view`: one of `FaceUp`, `Crown`, `Pavilion`, `Side`, `Combined`, or `Unknown` (`Combined` covers paired crown/pavilion source sheets; `Unknown` marks duplicate assets whose source records span conflicting view folders).
- `variant`: human-readable drawing variant label (for example `Source drawing`).
- `source`: non-empty local source attribution path(s).
- `file`: PNG or WebP basename immediately below `assets/cuts/`, matching `[A-Za-z0-9_-]+\.(png|webp)` with decoded dimensions at most `4096 × 4096` pixels.
- `thumbnail`: optional PNG or WebP thumbnail basename immediately below `assets/cuts/` (defaults to `file` when omitted; generated at 160 px max dimension in the private pipeline).

## Isolation and standard-build behavior

- Original WMF/EPS source files, SQLite source indices, and rendered private WebP assets never ship in Git or in the standard APK. CI verifies that `assets/cuts/` is absent from the standard debug APK.
- In private builds, `CutLibrary` displays only the views, shape families, and cutting styles actually present in `manifest.json`, supports favorites (`cut_artwork_favorites`) and zoom, and hides cross-screen `CutReferenceLink` buttons unless at least one matching drawing exists.
- Standard builds do not display placeholder cutting-style illustrations in `CutLibrary`. Instead, the Weight Estimator and Reverse Weight Calculator provide independently created outline measurement schematics showing Length/Diameter, Width, and Total Depth axes without invented facet geometry.
