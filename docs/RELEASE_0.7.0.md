# MineralAtlas v0.7.0 — Fancy Color Diamond Laboratory (Closed Beta · Build 25)

- **Version:** `0.7.0` (`versionCode = 25`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed Beta — ready for owner physical-device acceptance (v0.6.1 Build 24 preserved untouched as recoverable checkpoint)
- **Branch:** `ag/fancy-diamond-lab-v070` (stacked on verified v0.6.1 Build 24 head `f901ba4` on `ag/calibrated-reference-v061`)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (100% continuous with Builds 1–24 for in-place upgrade)

---

## 1. Key Deliverables in v0.7.0 Build 25

### 1.1 Fancy Color Diamond Laboratory (`FancyDiamondEngine.kt`, `FancyDiamondStore.kt`, `FancyDiamondLabScreen.kt`)
Built with a **KMP-ready pure Kotlin core** (`FancyDiamondEngine.kt`, zero Android imports) decoupled from the Android SQLite/SharedPreferences adapter (`FancyDiamondStore.kt`) and Material 3 Compose workspace (`FancyDiamondLabScreen.kt`), accessible from **Gemology**, **Tools**, and global **Atlas Search**:

1. **Interactive 27-Hue GIA Nomenclature Explorer & Wheel:**
   - Tappable circular 27-hue GIA wheel in exact clockwise order (`Red` → `Purplish Red`, King et al., 1994 Fig. 19) plus all **5 special non-hue appearance categories** (`Pink`, `Brown`, `Gray`, `White`, `Black`).
   - Clearly labeled illustrative swatches (never for screen-based grading), dominant-vs-modifying relationship rules (`final hue = dominant`), hue-specific applicable GIA Fancy-grade chips (`Yellow`/`Brown` starting at `Fancy Light` above D–Z; `Red`/`White`/`Black` taking `Fancy` only; `Blue`/`Pink`/`Green`/`Purple`/`Violet`/`Orange` spanning all 9 grades `Faint` → `Fancy Dark`), and low-saturation consolidation guidance (`Purplish Red` → `Purplish Pink` → `Brownish Pink` → `Brown-Pink`).
2. **Professional Color Description Builder & Dual-System Interpreter:**
   - **GIA Description Builder:** Composes verified GIA colored diamond descriptions with hue-specific validation, optional low-saturation/secondary modifiers, color distribution (`Even`/`Uneven`/`Unknown / Not examined`), diamond type (`IaA–IIb`/`Unknown / Not examined`), mounted diamond grade ranges (`Fancy Light to Fancy yellow`), offline **Save to Notebook**, **Copy**, and **Send to Compare**.
   - **Description & Shorthand Interpreter:** Strictly separates **GIA Colored Diamond Nomenclature** from **Gemewizard Diamond Mode Shorthand** (`slpP`, `stpR`, `GY/YG`), flagging cross-system mistakes and commercial trade terms (`canary`, `champagne`, `olive`) while explaining GIA equivalents.
3. **Side-by-Side Color Comparison:**
   - Interactive dual-specimen comparison with **5 curated gemological presets** (*Hope vs. Blue Heart [G&G 2003]*, *Blue Heart vs. Heart of Eternity*, *Yellow vs. Blue Grade Space*, *Argyle Type Ia vs. Golconda Type IIa Pink*, *Classic vs. Reverse Chameleon*), hue-wheel angular separation, asymmetrical grade-space contrast (`Blue <1/3 saturation width of Yellow`), and custom specimen editing/swapping.
4. **Scientific Causes of Color, Diamond Types, Screening & Terminology:**
   - **13 verified causes of color** (`N3/Cape 415 nm`, `C-center Type Ib`, `H3/H4 503.2 nm`, `GR1 741.2 nm`, `550 nm Pink Lamellae`, `Brown deformation clusters`, `Boron IIb`, `Hydrogen 3107 cm⁻¹`, `480 nm Chameleon`, `Amber center`, `Nickel centers`, `Black mineral/graphite inclusions`, `White submicroscopic clouds`).
   - **6 Diamond Type subdivisions** (`IaA`, `IaB`, `IaAB`, `Ib`, `IIa`, `IIb`) with FTIR peaks, SWUV transparency, conductivity, and rarity.
   - **7 Origin & Treatment Screening references** (Irradiation, Irradiation + Annealing, HPHT, Multi-step, Surface Coatings, HPHT/CVD Synthetics, and Natural Cues — explicitly educational only; zero automated origin inference).
   - **10 Commercial & Historical Terminology guides** (Argyle `C1–C7` Champagne/Cognac, Argyle Pink `1P–9P`, Canary, Cape, Chameleon Classic vs. Reverse, Golconda, Olive, Fancy White/Black, Additional Color, Mounted Range).
5. **Interactive Published G&G Research Statistics & 18 Notable Colored Diamonds (Private Scientific Edition):**
   - Visual horizontal & stacked bar charts for **4 verified G&G monographs**:
     - **Blue (King et al., 1998, `n = 462`):** Grade distribution (`462`), Clarity (`n = 294`).
     - **Pink (King et al., 2002, `n = 1,490`):** Grade × Type I (`1,166`) vs. Type II (`324`) Table 2; Modifiers in 4 stronger grades Table 3 (`n = 972`).
     - **Yellow (King et al., 2005, `n = 24,668`):** Weight, Cutting Shape (`94%` fancy shapes), 1998 vs. 2003 Fancy Grade %, Clarity (`n = 17,152`), Spectroscopic Type I Groups 1–5 (`n = 10,399`, summing to `100.0%`).
     - **Chameleon (Hainschwang et al., 2005, `n = 39`):** Classic (`31`, `79.5%`) vs. Reverse (`8`, `20.5%`).
   - **18 verified historic & notable colored diamond profiles** (Hope, Blue Heart, Heart of Eternity, Dresden Green, Star of the South, Allnatt, Steinmetz Pink, Pumpkin, Ocean Dream, Moussaieff Red, Hancock Red, Tiffany Yellow, Agra, Darya-i-Nur, Hortensia, Begum Blue, Idol's Eye, Wittelsbach) with offline favorites, **Load in Compare**, and **View cut style** links into **Diamond Shapes & Cuts**.

### 1.2 Concurrent Pearl Laboratory Database Preparation (for v0.7.1)
- Completed full source extraction from *GIA Pearls* (2011) and *GIA Pearl Grading: Pearl Description System Manual* (2000) and built & verified `pearls.sqlite` (`188,416` bytes, `19` GIA Pearl Hues + `3` Neutrals + `3` Near-Neutrals, all `7` Value Factors / `29` grades, `11` mollusk species, `7` treatment/imitation/X-ray testing records, `8` strand lengths & momme/grain standards, `89` FTS4 indexed references) locally at `.local/laboratories-staging-v01/built/pearls.sqlite` ready for `v0.7.1` without bloating the `v0.7.0` APK. See [LABORATORIES_ARCHITECTURE.md](LABORATORIES_ARCHITECTURE.md).

### 1.3 Confirmed Creator Contact Email & Legacy About/Splash Preservation
- Enabled owner-confirmed creator contact email `ProjectContactConfig.confirmedEmail = "roshanravan@gmail.com"` in `CreatorPortfolio.kt`.
- Preserved the existing About Hub and Branded Startup splash screen unchanged (no expanded academic biography or credential sections introduced).

### 1.4 Revised Roadmap (Zero Dropped Commitments)
- Updated [ROADMAP.md](../ROADMAP.md) and [GEMOLOGY_ROADMAP.md](GEMOLOGY_ROADMAP.md) with `v0.7.0` (Fancy Color Diamond Laboratory), `v0.7.1` (Pearl Laboratory), and `v0.7.2` (Laboratory Integration & Scientific Refinement), cleanly rescheduling all previously approved deferred commitments (`v0.7.3–v1.0.0`).

---

## 2. Build 25 Verification & Binary Audit

- **Python pipeline tests (`tools/science`):** `37 / 37` passed (including `test_scientific_library_index.py` & `test_laboratories_db.py` validating SQLite integrity, foreign keys, 27 GIA diamond hues + 5 specials, 19 GIA pearl hues + 6 neutral/near-neutral, `6` GIA studies, `22` notable diamonds, and exact study sums `1,490`, `462`, `972`, `100.0%`, `39`).
- **Android JVM unit tests (`testDebugUnitTest`):** `80 / 80` passed (including `FancyDiamondEngineTest` & updated `CreatorPortfolioTest`).
- **Android Lint (`lintDebug`):** Passed (`0` errors).
- **Permanent Scientific Library Index:** `32,307` files (`57.20 GB`, `29,704` canonical, `2,603` exact SHA-256 duplicates, `0` errors) indexed strictly read-only across `D:\BACKUP\E-Books\GIA` & `D:\BACKUP\E-Books\Gemology` into `.local/scientific-resources/scientific_library_index.sqlite`. See [SCIENTIFIC_RESOURCE_INDEX.md](SCIENTIFIC_RESOURCE_INDEX.md).
- **Local Emulator Status:** Local Windows emulator launch remains blocked by host WHPX `E_ACCESSDENIED` (`hr=80070005`); cloud Linux KVM emulator verification runs via GitHub Actions `dictionary-search` CI, and physical-device acceptance by the project owner remains open.

| Build 25 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Private Assets | Network Permissions |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.0-build25-fancy-diamond-lab-private-debug.apk` | `183,306,147` | `4013a86057a52df7083daa5daea552bd60b00c6314a56b2cebc570958178dbb1` | `7,872` (`diamonds.sqlite = 331,776 B`, `pearls.sqlite = False`, `eps = 0`) | `0` |
| `mineralatlas-0.7.0-build25-fancy-diamond-lab-debug.apk` | `12,756,108` | `eaee847220b317ec756475863e3c9fe5e15cfbfb2bfc2e929ec8d2083f13b254` | `0` (`4` public assets only, byte-identical to `app-debug.apk`) | `0` |

---

## 3. Physical-Device Acceptance Checklist (Build 25)

1. Install Build 25 in-place over Build 24 (`versionCode 24 → 25`, same signing certificate) and confirm existing favorites, pins, identification sessions, cut preferences, and weight histories remain intact without forced onboarding.
2. Open **Gemology → Fancy Color Diamond Laboratory**:
   - Tap multiple segments around the 27-hue circle and the 5 special categories (`Pink`, `Brown`, `Gray`, `White`, `Black`); verify hue-specific grade chips (`Yellow` starts at `Fancy Light`; `Red/White/Black` allow `Fancy` only; `Blue/Pink` span all 9).
   - Build a description with `"Unknown / Not examined"`, test **Mounted diamond grade range**, save to offline notebook, relaunch app, and verify persistence.
   - Switch to **Description Interpreter**: test `"Fancy Deep grayish blue"` in GIA mode, enter `"Fancy slpP"` in GIA mode (confirm cross-system warning), then switch to **Gemewizard Shorthand** mode and verify `"Fancy slpP"`, `"Fancy deep stpR"`, and `"Fancy light GY/YG"`.
3. Test **Compare** tab: load all 5 presets (*Hope vs. Blue Heart*, *Yellow vs. Blue Grade Space*, etc.), swap specimens, and customize Left/Right hues and modifiers.
4. Test **Science & Types** tab: filter across **Causes of Color (13)**, **Diamond Types (`IaA–IIb`)**, **Origin & Treatments**, and **Terminology** (`Argyle C1–C7`, `Canary`, `Chameleon`).
5. Test **Studies & Icons** tab (Private Scientific Edition): inspect all 4 interactive study bar charts (`Blue n=462`, `Pink n=1,490 / 972`, `Yellow n=24,668 / 17,152 / 10,399`, `Chameleon n=39`), favorite a notable diamond (e.g., Hope or Dresden Green), tap **Load in Compare**, and tap **View cut style**.
6. Test global **Atlas Search** for `"Hope"`, `"Type IIb"`, `"Chameleon"`, `"GR1"` and confirm direct deep-links into Fancy Color Diamond Lab.
7. Open **Settings → About MineralAtlas → Contact & Support** and verify `roshanravan@gmail.com` displays cleanly with the **Compose email** action while the legacy About Hub and Branded Startup splash remain preserved.
