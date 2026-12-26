# MineralAtlas Web (Standalone Phase 1 PWA)

Completely isolated, zero-build, 100% client-side Web/PWA companion to **MineralAtlas Android (`v1.8.2` Build 64)**, designed to be served at:

`https://roshanravan.omg.lol/MineralAtlas/web/`

## Architecture

- **Zero backend, zero build tools, zero npm dependencies:** Pure semantic HTML5, CSS custom properties (4-mode WearCast theme system: `System`, `Light`, `Dark`, `AMOLED`), and native ES Modules (`<script type="module">`).
- **Strictly isolated from Android:** Lives entirely under `docs/web/`. Does not touch `app/` or Gradle build files.
- **Exact scientific parity:** Formulas, constants, matrices, and validation rules are ported read-only from `WeightEstimator.kt`, `DiamondPriceCalculatorEngine.kt`, `GemColorEngine.kt`, `GemNomenclatureValidator.kt`, and `ColorVisualizerEngine.kt`.
- **Offline-first PWA:** Includes `manifest.webmanifest`, `sw.js` (precaches all shell, engine, and tool files), and native SVG/PNG icons.

## How to Add a New Tool

1. Create a pure-JS calculation engine in `docs/web/js/engines/<tool>-engine.js` (zero DOM calls).
2. Create a UI module in `docs/web/js/tools/<tool>.js` exporting `mount(container, ctx)` (where `ctx` provides `showToast` and `copyText`, and `mount` optionally returns a cleanup function).
3. Register one descriptor object in `docs/web/js/tools-registry.js` (`id`, `name`, `shortName`, `category`, `icon`, `badge`, `summary`, `load`).
4. Add the new file paths to `PRECACHE_URLS` in `docs/web/sw.js` and bump `CACHE_NAME`.

The Tool Hub dashboard, desktop sidebar, top bar navigation, mobile drawer, and hash router (`#<id>`) wire up automatically.

## Publishing to `https://roshanravan.omg.lol/MineralAtlas/web/`

`docs/illustrated/website/build.py` copies `docs/web/` into `site-output/web/`, and `.github/workflows/docs-website.yml` deploys `site-output/` automatically whenever `docs/web/**` is pushed to `main`.
