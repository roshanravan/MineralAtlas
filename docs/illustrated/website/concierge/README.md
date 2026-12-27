# MineralAtlas Website AI Concierge

A lightweight, floating **Website AI Concierge** (`MineralAtlas AI`) built exclusively for the public-facing MineralAtlas website (`https://roshanravan.omg.lol/MineralAtlas/`).

> **Scope Boundary:** This module lives exclusively inside `docs/illustrated/website/concierge/`. It does not modify or depend on the Android application (`app/`), Gradle configuration, native releases, or the standalone MineralAtlas Web workstation (`docs/web/`).

---

## Architecture

| File | Role | Deployed to GitHub Pages? |
|---|---|---|
| `concierge-widget.css` | Floating button & expandable panel styling; inherits `site.css` tokens across `System`, `Light`, `Dark`, and `AMOLED` themes | Yes |
| `concierge-widget.js` | Discreet bottom-right launcher (`#ma-concierge-toggle`), expandable dialog (`#ma-concierge-panel`), focus trap, `Escape` dismissal, Copy/Clear/Minimize controls | Yes |
| `concierge-rag.js` | Pure ES module (zero DOM) offline deterministic retrieval engine: prompt-injection guard, domain refusal rules, gemstone comparison, numeric RI/SG lookup, weighted synonym/typo search, link sanitizer | Yes |
| `concierge-adapter.js` | Provider abstraction with `LocalWebsiteConciergeProvider` (default offline mode) and `CloudflareWorkerConciergeAdapter` (disabled by default) | Yes |
| `assistant-config.json` | Assistant identity, persona, starter prompts, refusal rules, and Cloudflare contract metadata | Yes |
| `knowledge-index.json` | Compiled public-only website knowledge bundle (318 entries + 91 compact gemstone profiles; lazy-loaded only when the visitor opens the chat) | Yes |
| `knowledge-manifest.json` | Reproducible SHA-256 checksum and source count manifest for `knowledge-index.json` | Yes |
| `curated-faq.json` | Curated visitor & gemology FAQ entries (source for `build_knowledge_index.py`) | Build-time only |
| `build_knowledge_index.py` | Deterministic generator that compiles public website metadata & verified reference datasets into `knowledge-index.json` | Build-time only |
| `test_concierge.py` | End-to-end verification suite (reproducibility, secret/leak audit, 55 Q&A cases, headless Chrome desktop/mobile/theme/accessibility checks) | Build-time only |

---

## Updating Knowledge or Persona

1. **Edit persona, greetings, refusal rules, or starter prompts:**
   Modify `docs/illustrated/website/concierge/assistant-config.json`.
2. **Add or refine visitor FAQs:**
   Modify `docs/illustrated/website/concierge/curated-faq.json`.
3. **Regenerate the compiled knowledge index:**
   ```powershell
   python docs/illustrated/website/concierge/build_knowledge_index.py
   ```
   This updates `knowledge-index.json` and `knowledge-manifest.json` deterministically using only public-safe inputs.
4. **Verify everything locally:**
   ```powershell
   python docs/illustrated/website/concierge/test_concierge.py
   ```

---

## Optional Cloudflare Worker Integration (Disabled by Default)

By default, MineralAtlas AI runs **100% locally in the visitor's browser** with zero API keys, zero network requests on page load, and full offline functionality.

A clean, shared-Worker-ready adapter (`CloudflareWorkerConciergeAdapter`) is already implemented in `concierge-adapter.js` and **remains disabled by default** until the site owner verifies and configures a backend endpoint.

### Request Contract

- `apiSchemaVersion`: `"2.0"`
- `projectId`: `"mineralatlas"` (isolated from other sites sharing the same Cloudflare Worker, such as Jewelry or OCCULTA1337)
- `question`: visitor text (trimmed, max 500 chars)
- `language`: `"en"`
- `publicContext`: `{ "sectionId": "<visible-section-id>" }`
- `turnstileToken`: optional Cloudflare Turnstile verification token (if `turnstileTokenProvider` is configured)

### Enabling Later (No Secrets in Client Code)

Set a public configuration object before `concierge-widget.js` executes (never place provider API keys in browser code — keep secrets solely in Cloudflare Worker environment bindings):

```html
<script>
window.MINERALATLAS_CONCIERGE_CONFIG = {
  enabled: true,
  workerEndpoint: 'https://your-worker.example.workers.dev/concierge',
  turnstileTokenProvider: async () => window.turnstile?.getResponse?.() || null,
};
</script>
```

If the Worker is unreachable, times out (`12s`), returns HTTP `429` (rate-limited), or the browser is offline, the adapter automatically falls back to `LocalWebsiteConciergeProvider` and strips any HTML from hosted responses while validating links against the strict URL allowlist.
