# MineralAtlas v0.7.6 — Comprehensive Gemstone Encyclopedia & Comparison (Build 31)

- **Version:** `0.7.6` (`versionCode = 31`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (`v0.7.0`–`v0.7.5` checkpoints preserved untouched)
- **Branch:** `ag/gemstone-encyclopedia-v076` (stacked on verified `v0.7.5` Build 30 head `85f99b6` on `ag/trade-color-terms-v075`, Draft PRs #21–#29 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.6 Build 31

### 1.1 Comprehensive Gemstone Encyclopedia & Comparison (`GemstoneEncyclopediaEngine.kt`, `GemstoneEncyclopediaStore.kt`, `GemstoneEncyclopediaScreen.kt`, `build_gemstone_encyclopedia_dataset.py`)
- **91 Verified Gemstone Species, Varieties & Diagnostic Benchmarks (`app/src/main/assets/knowledge/gemstone_encyclopedia.json` [`208,966 B`] + Private `.local/private-v02/laboratories/gemstone_encyclopedia.sqlite` [`413,696 B`, FTS4]):**
  - Covers Corundum (Ruby, Blue/Padparadscha/Fancy Sapphire), Beryl (Emerald, Aquamarine, Morganite, Heliodor, Red Beryl, Goshenite), Diamond, Chrysoberyl (Alexandrite, Cat's Eye, Yellow-Green), Spinel (Red/Jedi/Cobalt), Tourmaline (Paraíba, Rubellite, Indicolite/Chrome), Garnets (Tsavorite, Demantoid, Mandarin Spessartine, Rhodolite/Pyrope/Almandine, Hessonite, Color-Change, Malaya), Topaz (Imperial, Blue), Quartz (Amethyst, Citrine/Ametrine, Chalcedony/Chrysoprase, Gem Silica, Bloodstone, Aventurine, Tiger's Eye, Rose/Smoky), Precious Opal, Jadeite & Nephrite, Tanzanite, Peridot, High & Low Zircon, Feldspars (Moonstone, Labradorite, Sunstone, Amazonite), Turquoise, Lapis Lazuli, Malachite, Organic Gems (Amber, Coral, Whitby Jet, Ammolite, Pearl cross-link), Rare Collector Gems (Benitoite, Taaffeite, Grandidierite, Pezzottaite, Euclase, Danburite, Sphene, Sphalerite, Haüyne, Sinhalite, Scapolite, Kornerupine, Axinite, Zultanite/Diaspore, Kunzite, Hiddenite, Andalusite, Iolite, Apatite, Fluorite, Chrome Diopside, Kyanite, Rhodochrosite, Rhodonite, Charoite, Sugilite, Prehnite, Larimar, Chrysocolla, Hematite, Moldavite, Obsidian, Serpentine), and key synthetic diagnostic benchmarks (Synthetic Moissanite, Cubic Zirconia, Synthetic Emerald).
  - Incorporates Farshid Roshanravan's owner-authorized field evaluation checklists for **Ruby** (*Fiery Heart*), **Sapphire** (*Sapphire Connoisseur's Field Guide*), and **Emerald** (*Emerald Enigma*).
- **3-Tab Interactive Material 3 Workspace:**
  1. **Encyclopedia:** Multi-facet offline search (diacritic-folded `Paraíba → paraiba`), numeric **RI (±0.025)** and **SG (±0.12)** filter inputs, Group / Color / Optic Character (`SR` / `DR` / `AGG`) chips, offline Favorites, and rich Monograph Detail dialog with contextual `ⓘ` provenance and direct cross-links (`Identify`, `Weight Estimator`, `Calibrated Sizes`, `Trade Color Terms`, `Knowledge Maps`, `Pearl Lab`, `Fancy Diamond Lab`, `Dictionary`).
  2. **Compare (up to 4 Gemstones):** `7` curated look-alike separation presets (*Ruby vs. Spinel vs. Rubellite*, *Emerald vs. Tsavorite vs. Chrome Tourmaline vs. Peridot*, *Blue Sapphire vs. Tanzanite vs. Benitoite vs. Iolite*, *Jadeite vs. Nephrite vs. Chrysoprase vs. Serpentine*, *Diamond vs. Moissanite vs. CZ vs. Zircon*, *Alexandrite vs. Color-Change Garnet vs. Diaspore*, *Padparadscha vs. Mandarin vs. Imperial Topaz vs. Morganite*) + custom picker + automated **Diagnostic Separation Analysis** (RI overlap/OTL detection, SG separation, SR vs. DR vs. AGG optics, durability/ultrasonic alerts).
  3. **Care & Durability Advisor:** Interactive safety matrix filtering by `Daily Rings`, `Ultrasonic Forbidden`, `Cleavage Risk`, `Chemical / Acid Sensitive`, and `Light / Heat Sensitive`.
- **Universal Tool Finder Integration:** Registered `ref.gemstone_encyclopedia` and `ref.gemstone_comparison` (`43` total registered features) with natural-language intent routing (`"compare ruby and spinel"`, `"ultrasonic safe gemstones"`) and live encyclopedia monograph hits in Universal Search.

---

## 2. Build 31 Verification & Release Package (`.local/releases/v0.7.6-build31/`)

- **Automated Tests:** **`44 / 44` Python tests** (`41` `tools/science` incl. `test_gemstone_encyclopedia.py` + `3` `tools/release`) + **`98 / 98` Android JVM tests** (`GemstoneEncyclopediaEngineTest` + all prior suites) = **`142 / 142` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 31 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.6-build31-gemstone-encyclopedia-private-debug.apk` | `184,567,408` | `ef12e89c5fc9c2a41f7e0526fdfe54a8804c1c82a6ac807410331232b6736f97` | `7,881` (`7,873` private + `8` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.6-build31-gemstone-encyclopedia-debug.apk` | `13,693,911` | `b61c945799bed04fd7246bcf11c8aa002e2cdf777da63ac15596425dc88263df` | `8` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.6-build31-community-beta-debug.apk` | `16,229,840` | `e0ec1a338af7b2941f5c77ce9736bb1d788d39d53b7db002af0aaa3d7a6435ea` | `8` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |

- **Known Limitations:** Local Windows host WHPX remains blocked (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI; Telegram invite URL remains pending owner confirmation.
