# MineralAtlas v0.7.1 — Pearl Laboratory (Closed Beta · Build 26)

- **Version:** `0.7.1` (`versionCode = 26`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed Beta — ready for owner physical-device acceptance alongside v0.7.0 Build 25 (preserved untouched as recoverable checkpoint)
- **Branch:** `ag/pearl-lab-v071` (stacked on verified v0.7.0 Build 25 head `8596693` on `ag/fancy-diamond-lab-v070`, leaving Builds 17–25 APKs and Draft PRs #21–#24 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (100% continuous with Builds 1–25 for in-place upgrade)

---

## 1. Key Deliverables in v0.7.1 Build 26

### 1.1 Pearl Laboratory (`PearlEngine.kt`, `PearlStore.kt`, `PearlLabScreen.kt`)
Built with a **KMP-ready pure Kotlin domain engine** (`PearlEngine.kt`, zero Android imports) decoupled from the Android SQLite/SharedPreferences adapter (`PearlStore.kt`) and interactive 5-tab Material 3 Compose workspace (`PearlLabScreen.kt`), wired into **Gemology**, **Tools**, Pinned Tools, **Gem & Mineral Dictionary**, and global **Atlas Search**:

1. **Pearl Examination & Seven Value Factors (`Examine & Build` tab):**
   - Full examination workflow for **Individual**, **Pair**, **Parcel**, and **Strand** formats across all **7 GIA Pearl Value Factors** (`Size`, `Shape`, `Color`, `Luster`, `Surface`, `Nacre Quality`, `Matching`).
   - Preserves **Classic 2011 Nacre Quality** (`Acceptable`, `Nucleus Visible`, `Chalky Appearance`, `Peeling / Cracked`) alongside the **GIA Summer 2025 5-Tier Nacre Classification** (`Excellent`, `Very Good`, `Good`, `Fair`, `Poor` — visual nacre continuity/"movement") with explicit provenance.
   - Explicit `"Unknown"`, `"Not examined"`, and `"Not applicable"` states across criteria, plus offline **Save**, **Edit**, **Copy**, and **Delete** persistence (`SharedPreferences`: `mineralatlas_pearl_lab`).
   - **Pearl Description Builder:** Generates structured **Inventory**, **Examination**, and **Appraisal** descriptions with strict scientific guardrails — never automatically asserting `Natural` origin or `Untreated` status unless explicitly marked as laboratory-verified by the user.
2. **Pearl Color Laboratory & Shapes/Measurements (`Color & Shapes` tab):**
   - Tappable **19-hue GIA Pearl Color Wheel** (`10` Warm + `9` Cool hues) plus **3 Neutrals** (`White`, `Gray`, `Black`) and **3 Near-Neutrals** (`Silver`, `Cream`, `Brown`), with an interactive layered **Bodycolor / Overtone / Orient** illustrative pearl orb preview (explicitly labeled illustrative only — never for screen-based grading).
   - **Pearl Shapes & Measurements:** All **7 official GIA shapes** (`Round`, `Near-Round`, `Oval`, `Button`, `Drop`, `Semi-Baroque`, `Baroque`) plus **6 documented modifiers/forms** (`Circled`, `Keshi`, `Coin`, `Blister`, `Mabe`, `Stick / Biwa`) rendered with interactive Compose `Canvas` measurement diagrams and CIBJO perpendicular-axis rules.
3. **Pearl Weight Estimator & Professional Strand Calculator (`Weight & Strand` tab):**
   - **Pearl Weight Estimator:** Shape-specific geometric models (spherical, oblate/prolate ellipsoid, button, drop, baroque ranges), adjustable SG presets by mollusk type (`Akoya`, `South Sea`, `Tahitian`, `Freshwater`, `Conch/Melo`), exact CIBJO unit conversions (`g`, `ct`, `pearl grains`, `momme`, `kan`; `1 momme = 3.75 g = 18.75 ct = 75 grains`; `1 kan = 1,000 momme = 3.75 kg`; `1 pearl grain = 0.25 ct = 0.05 g`), **forward & reverse** solvers, **individual & parcel** modes, and explicit **Estimated vs. Measured** labels.
   - **Professional Strand Calculator:** Supports **Uniform** and **Graduated** strands, all **3 forward/reverse solve modes** (length → pearl count, count → strand length, length + count → average diameter), knot spacing, clasp length allowance, multi-strand (`1–5` strands with drape step), metric/imperial units, total estimated strand weight, CIBJO Clause 4.1.6 rounding-down notice, and an interactive graphical Compose `Canvas` necklace strand preview.
4. **Pearl Quality Comparison (`Compare` tab):**
   - Side-by-side comparison of two pearls or saved examination records across all **7 GIA Value Factors** independently — strictly **zero invented composite numerical quality score**.
5. **Pearl Encyclopedia, Species & Identification (`Encyclopedia & ID` tab):**
   - Searchable database of **15 mollusk species & pearl types** (`Akoya`, `South Sea`, `Tahitian`, `Chinese Freshwater`, `Biwa`, `Sea of Cortez`, `Mabe`, `Natural Gulf/Basra`, `Abalone`, `Conch`, `Melo`, `Pipi [P. maculata]`, `Quahog [Mercenaria mercenaria]`, `Pen Shell [Pinna/Atrina]`, `Giant Clam [Tridacna]`) with CIBJO **Special Care `(SC)`** alerts for Abalone and Conch.
   - **Pearl Identification & Treatments:** Non-destructive separation of natural, beaded cultured, and non-beaded cultured pearls; X-radiography, micro-CT, and **SSEF Simultaneous X-Ray Phase-Contrast & Darkfield Imaging** (*Krzemnicki et al., G&G 2017*); bleaching, maeshori, dyeing/silver nitrate, gamma irradiation, coating/waxing, imitations, and CIBJO 2020/2021 disclosure limitations.
   - **Dictionary-Integrated Terminology & Reference Charts:** `14` pearl terminology entries linking directly into the **Gem & Mineral Dictionary**, plus published strand/mass standard tables and unobtrusive contextual `ⓘ` provenance dialogs.

### 1.2 Enriched Scientific Databases (Private Scientific Edition Only)
Both laboratory databases are built deterministically by `tools/science/build_laboratories_db.py` (verified by `test_laboratories_db.py`) and packaged exclusively inside Private Build 26 (`assets/laboratories/`):

| Database | File Size | Key Verified Contents |
| --- | ---: | --- |
| `assets/laboratories/diamonds.sqlite` | `331,776 B` | `12` sources (2006–2025 *G&G* monographs), `27` GIA hues + `5` specials, `9` grades, `5` Gemewizard notations, `13` causes of color, `6` diamond types, `7` screening guides, `10` terminology entries, `6` studies (`74` series rows), `22` notable diamonds, `112` FTS4 references |
| `assets/laboratories/pearls.sqlite` (schema v3) | `294,912 B` | `7` sources (*GIA Pearls 2011*, *GIA Manual 2000*, *CIBJO 2020/2021*, *GIA 2021*, *GIA Summer 2025 5-Tier Nacre*, *SSEF 2017 X-ray*), `25` pearl hues (`19` hues + `3` neutrals + `3` near-neutrals), `34` value factors, `15` mollusk species, `13` shapes/modifiers, `9` overtones, `9` treatment/X-ray/disclosure records, `8` strand/mass standards, `14` terminology entries, `2` studies (`10` series), `127` FTS4 references |

Standard Edition Build 26 contains **zero** private SQLite assets and uses independently authored public cores (`FancyDiamondEngine.buildPublicCoreDataset()` and `PearlEngine.buildPublicCoreDataset()`).

### 1.3 Preserved Functionality & Identity
- Preserves **Fancy Color Diamond Laboratory** (v0.7.0), **Calibrated Size & Weight**, **Diamond Shapes & Cuts** (`2,297` individual vector drawings, `0` composite EPS sheets), **Identification**, **Gem Property Atlas**, **Dictionary**, **Branded Startup** splash screen, legacy **About Hub** (`15` sections), and owner-confirmed contact email `roshanravan@gmail.com`.

---

## 2. Build 26 Verification & Binary Audit

- **Python pipeline tests (`tools/science`):** **`37 / 37` passed** (SQLite integrity, foreign-key validation, `diamonds.sqlite` + schema-v3 `pearls.sqlite` completeness, permanent scientific library index, calibrated catalog, cut artwork).
- **Android JVM unit tests (`testDebugUnitTest`):** **`85 / 85` passed** (`0` failures, `0` errors; includes `PearlEngineTest` `5 / 5`, `FancyDiamondEngineTest`, `CreatorPortfolioTest`, `CalibratedCatalogTest`, `CutLibraryTest`, `ProfessionalLaboratoryTest`).
- **Combined Automated Suite:** **`122 / 122` passed**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.
- **Local Emulator & Screenshot Limitation (Transparent Reporting):** Local Windows host WHPX access remains denied (`E_ACCESSDENIED`, `hr=80070005`), and no USB Android device was attached during build verification (`adb devices` empty); therefore local emulator screenshots were not captured. Cloud Linux KVM emulator verification runs via GitHub Actions `dictionary-search` CI, and comprehensive physical-device acceptance of both laboratories (Builds 25 & 26) rests with the project owner.

| Build 26 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Private Assets | Network Permissions |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.1-build26-pearl-lab-private-debug.apk` | `183,638,006` | `fad6241e409cde203647e3a86bbf0241af09fe06a41cf3862e34280db98d74b5` | `7,873` (`diamonds.sqlite = 331,776 B`, `pearls.sqlite = 294,912 B`, `science.sqlite = 13,664,256 B`, `eps = 0`) | `0` |
| `mineralatlas-0.7.1-build26-pearl-lab-debug.apk` | `13,018,252` | `a2343da79c1d1e12b1b473ede582bc86e98528ab7545f415d320f14caf18589e` | `0` (`4` public assets only, byte-identical to `app-debug.apk`) | `0` |

---

## 3. Physical-Device Acceptance Checklist (Build 26)

1. **In-Place Upgrade Continuity:** Install Build 26 over Build 25 (`versionCode 25 → 26`, same signing certificate `2e2dc04c...2a5ed0c`); confirm zero forced onboarding and full preservation of Fancy Diamond notebook/favorites, cut preferences, weight history, identification sessions, pins, and theme.
2. **Navigation & Global Search:** Verify **Pearl Laboratory** opens from **Gemology**, **Tools**, Pinned Tools, and global **Atlas Search** (`"Akoya"`, `"Tahitian"`, `"Conch"`, `"Momme"`, `"Orient"`, `"Keshi"`, `"Nacre"`).
3. **Examine & Build Tab:** Create Individual and Strand examinations using `"Unknown"` / `"Not examined"` / `"Not applicable"` and both Classic 2011 and Summer 2025 5-Tier Nacre scales; test **Inventory / Examination / Appraisal** outputs (confirm no automatic `Natural` or `Untreated` claim); save, edit, relaunch app, and verify offline persistence.
4. **Color & Shapes Tab:** Tap around the 19-hue wheel + 3 Neutrals + 3 Near-Neutrals, adjust Bodycolor/Overtone/Orient on the illustrative orb, and inspect all 7 GIA shapes + 6 modifiers (`Circled`, `Keshi`, `Coin`, `Blister`, `Mabe`, `Stick / Biwa`) and their Canvas measurement diagrams.
5. **Weight & Strand Tab:** Verify shape-specific weight estimation (`g`, `ct`, `grains`, `momme`, `kan`), reverse diameter solving, parcel mode, and Uniform/Graduated Strand Calculator (all 3 solve modes, knots, clasp length, multi-strand 1–5, metric/imperial, and graphical Canvas preview).
6. **Compare Tab:** Compare two specimens across all 7 GIA Value Factors side by side and verify no invented numeric composite score appears.
7. **Encyclopedia & ID Tab:** Browse all 15 mollusk species (verify CIBJO `(SC)` warnings on Abalone & Conch), review X-radiography / micro-CT / SSEF phase-contrast & darkfield / treatments / imitations, tap Dictionary links on terminology entries, and inspect contextual `ⓘ` provenance dialogs.
8. **Regression Check:** Re-verify **Fancy Color Diamond Laboratory**, **Calibrated Size & Weight**, **Diamond Shapes & Cuts**, **Identification**, **About MineralAtlas** (`0.7.1`, `Build 26`, `roshanravan@gmail.com`), Light/Dark/AMOLED themes, and Airplane Mode.
