# MineralAtlas v0.7.5 — Gemstone Trade Color Terminology Atlas (Build 30)

- **Version:** `0.7.5` (`versionCode = 30`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (v0.7.0–v0.7.4 checkpoints preserved untouched)
- **Branch:** `ag/trade-color-terms-v075` (stacked on verified v0.7.4 Build 29 head `1c48f9c` on `ag/period-id-and-maps-v074`, Draft PRs #21–#28 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.5 Build 30

### 1.1 Gemstone Trade Color Terminology Atlas (`TradeColorEngine.kt`, `TradeColorStore.kt`, `TradeColorScreen.kt`, `build_trade_color_dataset.py`)
Grounded in Farshid Roshanravan's original publication *Distinguishing the Extraordinary: Trade Color Terms in Gemstones — Origins, Laboratory Criteria, and Ethical Debates* (`Gemstone-Color-Terms`) supplemented by verified laboratory standards (**SSEF 2017**, **SSEF & Gübelin 2015**, **GRS 2015**, **GIA**, **AGL**, **LMHC 2004–2025**, **CIBJO**):
- **16 Documented Trade Color Terms (`app/src/main/assets/knowledge/trade_color_terms.json` + Private `trade_color_terms.sqlite`):**
  - **Pigeon's Blood** (Ruby), **Royal Blue** (Sapphire), **Cornflower Blue** (Sapphire), **Kashmir Blue** (Origin-only vs. trade misuse), **Padparadscha** (LMHC IS #4), **Paraíba** (LMHC IS #6), **Mandarin** (Spessartine), **Santa Maria** (Aquamarine), **Jedi** (Spinel), **Tsavorite** (CIBJO Grossular Garnet), **Imperial Jade** (Type A Jadeite), **Imperial Topaz**, **Neon / Electric**, **Peacock** (Tahitian Pearl), **Muzo Green** (Emerald), and **Canary / Argyle Champagne & Cognac** (Fancy Colored Diamond).
- **All 8 Required Analytical Dimensions Per Term:**
  1. Commercial usage
  2. Scientific description (chromophores, optical/fluorescence behavior)
  3. Historical usage
  4. Laboratory-specific criteria matrix (**SSEF & Gübelin**, **GIA**, **GRS**, **AGL**, **LMHC & CIBJO**)
  5. Geographic associations
  6. Origin implications & limitations (**explicit guardrail:** color appearance NEVER proves geographic origin)
  7. Treatment considerations (heating, Be-diffusion, polymer/filling, dyeing, irradiation)
  8. Laboratory vs. trade convention differences
- **Strict Non-Negotiable Scientific Guardrails:**
  - **ZERO** RGB, HSV, or HSL auto-assignment of trade color terms.
  - **ZERO** geographic origin inference from a color description alone.
- **3-Tab Interactive Workspace & Cross-Lab Integration:** **Trade Terms** (search with diacritic folding `Paraíba → paraiba`, species chips, Favorites, Detail Dialog with contextual `ⓘ` provenance), **Lab Criteria** (5-institution policy matrix), and **Ethics & Rules**, directly integrated with **Universal Tool Finder** (`"Pigeon blood"` → Pigeon's Blood), **Hue, Tone & Saturation**, **Fancy Color Diamond Lab**, **Pearl Lab**, **Interactive Knowledge Maps**, and **Dictionary** (5 bottom navigation tabs preserved).

---

## 2. Build 30 Verification & Release Package (`.local/releases/v0.7.5-build30/`)

- **Automated Tests:** **`42 / 42` Python tests** + **`94 / 94` Android JVM tests** (`TradeColorEngineTest` + updated `UniversalSearchEngineTest` + all prior suites) = **`136 / 136` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 30 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.5-build30-trade-colors-private-debug.apk` | `184,287,229` | `fc631003ff8cf4d2779a56a2195d9c6044e7267036b506400ba6ecb6b24bed9c` | `7,879` (`7,872` private + `7` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.5-build30-trade-colors-debug.apk` | `13,524,262` | `51110d70a6340b24c6cfa81fb801378a711766189c9c50a0418a32d553a97b9c` | `7` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.5-build30-community-beta-debug.apk` | `13,524,262` | `e950292dc322c398a0c8624d2c278ba73030a3ef54a2ee892349979e57e40528` | `7` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |

- **Known Limitations:** Local Windows host WHPX remains blocked (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI; Telegram community invitation link remains pending owner input (`ProjectContactConfig.telegramChannelUrl = null`).
