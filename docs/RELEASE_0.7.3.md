# MineralAtlas v0.7.3 — Jewelry History Atlas & Historical Diamond Cut Evolution (Build 28)

- **Version:** `0.7.3` (`versionCode = 28`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (v0.7.0–v0.7.2 checkpoints preserved untouched)
- **Branch:** `ag/jewelry-history-v073` (stacked on verified v0.7.2 Build 27 head `31d7540` on `ag/universal-finder-v072`, Draft PRs #21–#26 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.3 Build 28

### 1.1 Jewelry History Atlas (`JewelryHistoryEngine.kt`, `JewelryHistoryStore.kt`, `JewelryHistoryScreen.kt`)
Built from Farshid Roshanravan's original publication *The Enduring Allure: A Master Timeline of Jewelry Through the Ages* supplemented by verified US public-domain pre-1930 historical classics (`H. Clifford Smith 1908`, `Joan Evans 1921`, `F. H. Marshall 1911`, `O. M. Dalton 1912`, `Augusto Castellani 1871`, `Mark Campbell 1867`, `C. J. Jackson 1905`, `H. H. S. Cunynghame 1906`, `Marcel Tolkowsky 1919`):
- **42 Documented Historical Periods & Traditions (`app/src/main/assets/knowledge/jewelry_history.json` + Private `jewelry_history.sqlite`):**
  - **31 Western Chronological Eras, Artistic Movements & Revival Styles:** Prehistoric → Mesopotamia/Levant → Ancient Egypt → Minoan/Mycenaean → Greek → Etruscan → Roman → Byzantine → Early Islamic → Medieval → Renaissance → Baroque → Rococo → Neoclassical → Georgian → Victorian Romantic / Grand / Aesthetic → **Archaeological Revival**, **Gothic Revival**, **Egyptian Revival** → Arts & Crafts → Art Nouveau → Belle Époque / Edwardian → Art Deco → Retro / WWII → Mid-Century Modern → Studio/Modernist → Space-Age/Pop → Postmodern → Contemporary.
  - **11 Parallel Global Traditions:** South Asia (Indian/Mughal *Kundan/Meenakari/Polki*), Persia / Iran (Achaemenid–Qajar), Ottoman Empire, Imperial China (Han–Qing), Japan (Edo–Meiji–Taishō), Korea (Joseon), Pre-Columbian Americas, Africa, Russian Imperial, Iberian & Colonial, Native American Southwest.
- **4-Tab Interactive Workspace:**
  1. **Timeline:** Visual Compose `Canvas` overlap density chart (Western vs. Global tracks) + chronological period cards with bookmarking.
  2. **Browse & Filter:** Search by period, decade (`"1920s"`), metal, gem, cut, or motif; Taxonomy filters (`Political Eras`, `Artistic Movements`, `Revival Styles`, `Global Traditions`), **Mourning & Sentimental** track, Favorites, quick material/cut chips, and full Period Detail modal with hallmarking, authentication cues, reproductions/alterations, contextual `ⓘ` provenance, and direct links to **Diamond Shapes & Cuts** and **Dictionary**.
  3. **Compare:** Side-by-side comparison across 11 structured dimensions with 5 curated presets (*Georgian vs. Victorian Romantic*, *Edwardian vs. Art Deco*, *Archaeological Revival vs. Etruscans*, *Persia vs. South Asia*, *Art Nouveau vs. Arts & Crafts*) plus custom pickers.
  4. **Cuts & Houses:** **10-stage Historical Diamond Cut Evolution** (`Point Cut` → `Table` → `Rose` → `Mazarin` → `Peruzzi` → `Old Mine` → `Old European` → `Transitional` → `Art Deco Step Cuts` → `Modern Brilliant`) linked directly into `CutLibrary`, plus **14 Important Jewelry Houses & Designers** (factual summaries only, zero trademark logos).
- **Navigation & Universal Tool Finder Integration:** Wired into **Discover**, **Gemology**, **Tools**, and **Universal Tool Finder** (`"Jewelry from the 1920s"` → `Art Deco`, `"Mourning jewelry"`, `"Castellani"`, `"Persian jewelry"`, `"Cut evolution"`), preserving all 5 bottom navigation tabs.
- **Telegram Community Workflow Updated:** Updated Beta Feedback UI and `docs/TELEGRAM_BETA_DISTRIBUTION.md` for the owner's single Telegram community with a dedicated **Releases** topic and manual Community Beta APK uploads (no bot required).

---

## 2. Build 28 Verification & Release Package (`.local/releases/v0.7.3-build28/`)

- **Automated Tests:** **`42 / 42` Python tests** + **`91 / 91` Android JVM tests** (`JewelryHistoryEngineTest` + updated `UniversalSearchEngineTest`) = **`133 / 133` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 28 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.3-build28-jewelry-history-private-debug.apk` | `183,988,897` | `5ecaf09304f0014be5819068fcc291b22ea3434731b97a6489ecad8eac30f85c` | `7,875` (`7,870` private + `5` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.3-build28-jewelry-history-debug.apk` | `13,308,891` | `45c7d6dcd90a4d1e0c3cf81a3a7268c8deabb652d3ab186f2a7ff02af5065e78` | `5` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.3-build28-community-beta-debug.apk` | `13,308,891` | `3df5f4e93257822a579f60936d158bed837fe0ceb18913b7cb2df609fd0d4590` | `5` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |

- **Known Limitations:** Local Windows host WHPX remains blocked (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI; non-Western subfields beyond verified owner/public-domain sources remain concisely scoped without fabrication; Telegram community invite link pending owner confirmation.
