# Cloudflare Worker Multi-Project AI Concierge Integration Proposal

> **Status:** `READY FOR CONNECTION` (Local deterministic RAG is ACTIVE and offline-capable today; hosted conversational AI via Cloudflare Worker is cleanly wired on the frontend and disabled by default pending owner authorization to extend or deploy a Cloudflare Worker outside this repository.)

---

## 1. Read-Only Audit of Existing Reference Architecture

Inspection of the owner's existing public websites & repositories:

- **`roshanravan/jewelry` (`backend/worker.js`, v2.2):**
  - Endpoints: `GET /api/health`, `POST /api/chat`, `POST /api/ocr-lab`, `POST /api/submit`.
  - Uses Cloudflare Worker encrypted secrets (`GEMINI_API_KEY`, `OPENAI_API_KEY`, `TURNSTILE_SECRET_KEY`) — zero secrets in frontend code.
  - Enforces strict CORS (`ALLOWED_ORIGIN` defaulting to `https://roshanravan.omg.lol` + localhost dev), optional Cloudflare Turnstile verification with graceful fallback, and per-IP sliding-window rate limiting (`30` chat turns / 10 min).
  - **Finding:** `backend/worker.js` currently hardcodes Rayan Gems Inc.'s own `persona_and_rules.md`, `client_guidance.md`, and `gemology_context.json`. It does **not** yet inspect a `projectId` field to isolate separate personas/prompts for `mineralatlas`, `mineralatlas-web`, or `wearcast`.
- **`roshanravan/occulta1337` (`assets/concierge-adapter.mjs`):**
  - Runs local deterministic RAG + refusal guardrails first, enforces a client-side `RateLimiter` (`12/min`), sends grounded context/citations + optional `cf_turnstile_token` to an opt-in HTTPS Worker endpoint, sanitizes responses, and falls back seamlessly to local retrieval on offline/timeout/429.

---

## 2. Proposed Multi-Project Cloudflare Worker Contract

Either extend a shared Cloudflare Worker or deploy a dedicated multi-project AI Concierge Worker (recommended so `roshanravan/jewelry` remains 100% untouched and isolated) exposing `POST /api/chat` and `GET /api/health`:

### Independent Project Identifiers

| `projectId` | Website | Assistant Name | Server-Side Persona Source |
|---|---|---|---|
| `mineralatlas` | `https://roshanravan.omg.lol/MineralAtlas/` | MineralAtlas AI | `docs/illustrated/website/concierge/persona-and-rules.md` |
| `mineralatlas-web` | `https://roshanravan.omg.lol/MineralAtlas/web/` | MineralAtlas Scientific Assistant | `docs/web/concierge/persona-and-rules.md` |
| `wearcast` | `https://roshanravan.omg.lol/WearCast/` | WearCast AI | WearCast `site/concierge/persona-and-rules.md` |

### Request Schema (`POST /api/chat`)

```json
{
  "apiSchemaVersion": "2.0",
  "projectId": "mineralatlas-web",
  "question": "How do I distinguish ruby from red spinel?",
  "query": "How do I distinguish ruby from red spinel?",
  "language": "en",
  "publicContext": {
    "route": "identify-gemology",
    "toolName": "Gemstone Identification"
  },
  "groundedContext": {
    "confidence": "HIGH",
    "sourceLabel": "MineralAtlas Verified Gemstone Comparison",
    "summary": "Ruby (Corundum) is uniaxial negative (DR 0.008–0.010, RI 1.762–1.770, Mohs 9)...",
    "links": [{ "label": "Gemstone Identification", "href": "#identify-gemology" }]
  },
  "cf_turnstile_token": "<optional-turnstile-token>"
}
```

### Response Schema (`200 OK`)

```json
{
  "answer": "Concise, scientifically grounded conversational response...",
  "details": "Optional deeper breakdown (formulas, optical tests, caveats).",
  "confidence": "HIGH",
  "sourceLabel": "MineralAtlas Scientific Assistant (Cloudflare AI)",
  "links": [{ "label": "Optics Lab", "href": "#lab-optics" }],
  "followUps": ["Compare ruby and red garnet", "Explain birefringence"]
}
```

### Worker Security & Isolation Checklist

1. **Reject unknown `projectId` values (`400 Bad Request`)** — allowlist strictly `['mineralatlas', 'mineralatlas-web', 'wearcast']`.
2. **Server-side persona binding only** — load the project's system instructions strictly from Worker-bundled `persona-and-rules.md` keyed by `projectId`; never accept system prompts from the client.
3. **CORS Origin lock** — allow only `https://roshanravan.omg.lol` (plus optional `localhost` during local development).
4. **Secrets strictly in Worker bindings** — `GEMINI_API_KEY` / `OPENAI_API_KEY` / `TURNSTILE_SECRET_KEY` via `wrangler secret put`; zero keys in any repository or browser asset.
5. **Abuse & cost controls** — enforce per-IP sliding-window rate limits (e.g., `25` turns / 10 min, returning HTTP `429`), `600`-char question cap, `1,200`-char `groundedContext` cap, and optional Cloudflare Turnstile verification.
6. **Zero PII persistence** — stateless execution (`Cache-Control: no-store`); never log visitor questions or store them in KV/R2/D1.

---

## 3. Activating on the Frontend (Zero Code Rewrite Needed)

Once the Worker is deployed, enable hosted conversational AI on each site by injecting a small non-secret config snippet before `concierge-widget.js` loads:

**Main Website (`https://roshanravan.omg.lol/MineralAtlas/`):**
```html
<script>
window.MINERALATLAS_CONCIERGE_CONFIG = {
  enabled: true,
  endpoint: 'https://<your-concierge-worker>.workers.dev/api/chat',
  turnstileSiteKey: '<optional-public-turnstile-site-key>',
};
</script>
```

**MineralAtlas Web (`https://roshanravan.omg.lol/MineralAtlas/web/`):**
```html
<script>
window.MINERALATLAS_WEB_CONCIERGE_CONFIG = {
  enabled: true,
  endpoint: 'https://<your-concierge-worker>.workers.dev/api/chat',
  turnstileSiteKey: '<optional-public-turnstile-site-key>',
};
</script>
```
