# MineralAtlas `v1.0.0-rc4` (Build 45) — Birthstones, Anniversaries & Gemstone Traditions

**Release Date:** 2026-12-07 · **Version:** `1.0.0-rc4` (`versionCode = 45`) · **Branch:** `ag/birthstones-anniversaries-v100-rc4` (stacked on `ag/english-standardization-v100-rc3` `6c7f848`)

## 1. Pre-Implementation Audit & Scope Summary

A full repository audit prior to implementation confirmed that MineralAtlas had **zero** dedicated birthstone, wedding anniversary, zodiac, seasonal, planetary, day-of-week, or jewelry gift-finder functionality (only one passing textual mention of *Navaratna*). Build 45 delivers a complete, **100% offline, 100% English** **Birthstones, Anniversaries & Gemstone Traditions** module sharing a single canonical implementation (`Toolkit.BirthstonesTraditions`) across all workspaces.

## 2. Implemented Features & Interactive Tools

1. **Modern Birthstones (`12` Calendar Months):** Jewelers of America (JA), AGTA, and GIA official modern birthstones including 2002 Tanzanite (December) and 2016 Spinel (August), paired with Mohs hardness, wear durability, color ranges, and bench-safe cleaning guidance.
2. **Traditional & Historical Birthstones:** 15th-century Polish monthly rotation lists, Tiffany & Co. 1870 verses, and classical Josephus / St. Jerome *Hoshen* references.
3. **International & Regional Birthstone Variations (`4` Regional Systems per Month):** Side-by-side US (`JA / AGTA / GIA`), UK (`NAJ`), Japan (`JJA 2021` 29-gemstone expanded list including Morganite, Kunzite, Sphene, Iolite, Coral, Jadeite, and Cat's-Eye Chrysoberyl), and Ayurvedic / Tibetan historical lists.
4. **Wedding Anniversary Gemstones & Precious Metals (`31` Milestones — Years `1–75`):** Annual milestones (`1–20`) plus 5-year jubilees (`25` Silver, `30` Pearl, `35` Coral/Emerald, `40` Ruby, `45` Sapphire, `50` Golden, `55` Alexandrite/Emerald, `60` Diamond, `65` Blue Sapphire, `70` Platinum, `75` Diamond & Gold) with Traditional vs. Modern gifts and direct `PreciousMetalsLab` calculator deep-links.
5. **Zodiac Gemstones (`12` Signs):** Western tropical date ranges, elements, traditional vs. modern trade overlaps, and explicit cultural-tradition labeling.
6. **Seasonal Gemstones (`4` Seasons):** Spring, Summer, Autumn, and Winter palettes with historical context.
7. **Planetary & Vedic *Navaratna* Traditions (`9` Celestial Bodies):** Classical 7-planet Western correspondences alongside all 9 stones of the South/Southeast Asian *Navaratna* tradition (including *Rahu* Hessonite Garnet and *Ketu* Cat's-Eye Chrysoberyl).
8. **Days-of-the-Week Gemstone Associations (`7` Days):** Sunday through Saturday classical folklore roots and traditional gemstones.
9. **Historical Gemstone Symbolism (`16` Landmark Gemstones):** Etymology, historical themes, and cultural origins paired side-by-side with an explicit **Mineralogical & Physical Science** box contrasting physical cause of color/hardness/diffraction against historical lore.
10. **Cultural Traditions & Gemstone Folklore (`12` Documented Traditions):** Breastplate of Aaron (*Hoshen*), Polish Monthly Rotation, Tiffany 1870 Verses, 1912–2016 JA Standardization, Vedic *Navaratna*, Georgian/Victorian Acrostic (`REGARD` / `DEAREST`), Persian Turquoise (*Firoozeh*), Chinese Imperial Jade (*Yu*), Ancient Egyptian Inlays, Medieval Lapidaries (Marbode of Rennes), UK/Japan Regional Harmonization, and Wedding Jubilee Evolution.
11. **Interactive Birthstone Finder:** Select any month, optional exact birthday (`1–31`, auto-resolving Western tropical Zodiac sign & Season), and optional Day of Week.
12. **Interactive Wedding Anniversary Finder:** Enter any year (`1–75+`) or tap quick jubilee chips; intermediate years above 20 gracefully display both preceding and upcoming official milestones.
13. **Interactive Jewelry Gift Finder (`7` Occasions):** Filter by Occasion, Birth Month, Anniversary Year, Wear Durability (`Any`, `High Everyday Mohs 7.5–10`, `Protective / Occasional`), Color, and Preferred Metal with honest Mohs/cleavage care warnings.
14. **Global Offline Search, Local Favorites & Cross-Linking:** Search across month, anniversary year, gemstone, zodiac sign, precious metal, day of week, season, symbolism, folklore, and occasion; save local offline Favorites (`SharedPreferences`); jump straight to `GemstoneEncyclopedia` (100% verified `gem_*` IDs), `PearlLab`, `FancyDiamondLab`, `PreciousMetalsLab`, `JewelryDesignAtlas`, `JewelryHistory`, `Dictionary`, and `Calibrated Size & Weight`.
15. **Unified App-Wide Integration:** Wired into **Jewelry Workspace**, **Gemology Workspace**, **Tools Workspace**, **Universal Tool Finder** (`87` registered features + natural-language intents), **HelpRegistry** (`98` entries, `100%` feature coverage, `17` verified Practical Examples, `v1.0.0-rc4` What's New), and **In-App Testing Assistant** (`111` structured manual test cases across `14` categories, adding `TC-DES-09`, `TC-DES-10`, `TC-DES-11`).

## 3. Scientific Integrity & Source Coverage

Read-only consultation of owner scientific libraries (`D:\BACKUP\E-Books\Gemology` and `D:\BACKUP\E-Books\GIA`) plus authoritative trade/historical references grounded the dataset without modifying any source document:

- **GIA Birthstone Guide & Reference** (`D:\BACKUP\E-Books\GIA\Birthstones.pdf`, `GIA-Birthstones-Poster_2018.pdf`, 2018–2024)
- **Mohsen Manutchehr-Danai**, *Dictionary of Gems and Gemology* (3rd Ed., Springer, 2009, p. 89 Birthstone Tables & Origin notes — `D:\BACKUP\E-Books\Gemology\Dictionary of Gems and Gemology, 3rd Edition 2009.pdf`)
- **Jewelers of America (JA) & AGTA** Official Modern Birthstone & Wedding Anniversary Lists (1912–2024)
- **National Association of Jewellers (UK)** Traditional & Modern Birthstone Guide (2020)
- **Japan National Jewelers Association (JJA)** Revised 29-Gemstone Official Birthstone List (2021)
- **George Frederick Kunz**, *The Curious Lore of Precious Stones* (1913) & *The Magic of Jewels and Charms* (1915)
- **William Thomas & Kate Pavitt**, *The Book of Talismans, Amulets and Zodiacal Gems* (1922)
- **William Jones**, *Finger-Ring Lore: Historical, Legendary, Anecdotal* (1877)

**Scientific Boundary Policy:** Modern birthstone and anniversary lists are explicitly labeled as jewelry trade conventions; zodiac, seasonal, planetary/*Navaratna*, weekday, symbolism, and folklore entries are explicitly presented as cultural and historical references—never as scientifically established physical, mineralogical, or medical properties.

## 4. Database & Asset Counts

| Artifact | Path | Size | Contents |
|---|---|---:|---|
| Public Offline JSON (12th public dataset) | `app/src/main/assets/knowledge/birthstones_traditions.json` | `71,887 B` | `12` months, `31` anniversaries, `12` zodiac signs, `4` seasons, `9` planetary/Navaratna, `7` days of week, `16` historical symbolism profiles, `12` cultural traditions, `7` gift occasions (`110` records), `8` sources |
| Private Scientific SQLite FTS4 (local only) | `.local/private-v02/laboratories/birthstones_traditions.sqlite` | `159,744 B` | Normalized tables (`birthstones`, `anniversaries`, `traditions`, `sources`, `meta`) + `birthstones_fts` full-text index |

## 5. Automated Verification & Audited Build 45 APKs

- **Python Pipeline & Integrity Suite (`tools/science`):** `66 / 66` passed (including `test_birthstones_traditions.py` cross-link verification against all `91` `gemstone_encyclopedia.json` IDs and `test_public_release_readiness.py` English-only & zero-internal-notice guardrails).
- **Android JVM Unit Test Suite (`:app:testDebugUnitTest`):** `149 / 149` passed across `37` suites (including `BirthstonesTraditionsEngineTest.kt` and updated `HelpAndTestingRegistryTest.kt`). **Total: `215 / 215` tests passed.**
- **Android Lint (`:app:lintDebug`):** `0` errors.
- **Signing Certificate Continuity:** `SHA-256 = 2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`CONTINUOUS` across Builds 17–45).

| Edition | APK File (`.local/releases/v1.0.0-rc4-build45/`) | Size | SHA-256 | Permissions / EPS / Private |
|---|---|---:|---|---|
| **Standard Edition** | `MineralAtlas-v1.0.0-rc4-standard.apk` | `15,854,755 B` (`15.12 MB`) | `e264b81c8ef20d84832c414cfc21cbbc69e04fd0c1cac85244f314d2cd241ffd` | `0` Net · `0` EPS · `Priv=False` |
| **Community Beta Edition** | `MineralAtlas-v1.0.0-rc4-community-beta.apk` | `15,854,755 B` (`15.12 MB`) | `ce5a4a54621ed2391d122eee460bed3be9e31343d0318b4b4a33090012ae41be` | `0` Net · `0` EPS · `Priv=False` |
| **Private Scientific Edition** | `MineralAtlas-v1.0.0-rc4-private-scientific.apk` | `187,071,796 B` (`178.41 MB`) | `17bd71b464a5e3e247d4e54651cab28ecb97b709652a0cbc11e26cb4ea12c0c1` | `0` Net · `0` EPS · `Priv=True` |
