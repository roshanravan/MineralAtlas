# MineralAtlas Scientific Assistant (MineralAtlas Web Concierge)

A context-aware, offline-capable scientific AI assistant built exclusively for **MineralAtlas Web** (`https://roshanravan.omg.lol/MineralAtlas/web/`).

> **Scope Boundary:** Lives strictly inside `docs/web/concierge/` (plus two script/stylesheet tags in `docs/web/index.html` and shell-only precache entries in `docs/web/sw.js`). Does **not** alter any MineralAtlas Web scientific engine, calculator, dataset, or business logic, and touches **zero** Android application files.

---

## Capabilities

- **Live Read-Only Workstation Context:** Detects the active MineralAtlas Web tool route (`#weight-estimator`, `#colorlab`, `#precious-metals`, `#lab-optics`, `#identify-gemology`, `#ref-mineralogy`, etc.) via `window.location.hash` to answer *"How do I use this calculator?"* and *"Explain this formula"* with context-tailored guidance.
- **Deep Scientific Knowledge Index (`511` entries + `99` tools + `91` gemstone profiles):**
  - Curated scientific & workstation FAQs (optical/physical diagnostics, birefringence, SG, RI, crystal systems, Mohs/Knoop, pleochroism, UV fluorescence, dispersion, inclusions, natural vs. synthetic separations, diamond vs. moissanite, trade tools).
  - All 99 cataloged workstation tools (92 active Web tools + 7 Android-only gated tools with clickable `#route` navigation).
  - All 60 verified scientific calculation modes & formulas.
  - 318 curated optics, gemology, mineralogy, crystallography, chemistry & treatment glossary entries.
  - 91 verified gemstone profiles supporting instant side-by-side comparison and numeric RI / SG / Mohs lookups.
- **PWA-Friendly Lazy Loading:** `knowledge-index.json` (`~380 KB`) stays **outside** `PRECACHE_URLS` in `docs/web/sw.js` and is fetched on demand only when the user opens the assistant.
- **Cloudflare Worker Hybrid Adapter (`projectId: "mineralatlas-web"`):** Disabled by default (`window.MINERALATLAS_WEB_CONCIERGE_CONFIG`). Includes client-side sliding-window `RateLimiter` (`12/min`), optional Turnstile token hook, timeout abort, HTTP `429` handling, HTML-stripping response sanitization, and automatic offline fallback. See [CLOUDFLARE_WORKER_PROPOSAL.md](../../illustrated/website/concierge/CLOUDFLARE_WORKER_PROPOSAL.md) for the multi-project Worker setup.

---

## Maintenance & Verification

1. **Regenerate the scientific knowledge index:**
   ```powershell
   python docs/web/concierge/build_knowledge_index.py
   ```
2. **Run the full end-to-end verification suite (60 scientific Q&A cases + desktop/tablet/mobile 4-theme Chrome checks):**
   ```powershell
   python docs/web/concierge/test_concierge.py
   ```
