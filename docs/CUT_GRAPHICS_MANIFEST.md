# Graphical cut resource manifest

The optional private resource is `assets/cuts/manifest.json`. The renderer accepts schema 1. The manifest is compiled by the owner from a validated graphics package with publication status, deduplication and attribution reviewed before packaging.

Each `cuts` element provides a stable `id`, display `name`, `family` matching the existing outline vocabulary, `style` matching the existing cut vocabulary, and `aliases`. IDs must be unique and must leave the existing estimator schematic IDs intact. The renderer searches all these name fields.

Each cut carries one or more `illustrations` with a `view` of FaceUp, Crown, Pavilion or Side, a human-readable `variant`, a local `source` attribution and a `file` basename. A single manifest entry may represent multiple drawings of the same cut. Record only the views and variant relationships verified by the owner. Files belong immediately below `assets/cuts/` as appropriately licensed PNG or WebP, with a maximum decoded dimension of 4096 pixels. Original WMF and EPS source files do not ship.

The standard build uses MineralAtlas's source-controlled estimator schematics. They describe an outline and a generic styling cue. Source-specific facet geometry, optional views and historical variants will come from the validated drawings.
