# MineralAtlas v0.8.2 — Colored Gemstone Clarity, Cutting Quality & Clean-Room Inclusion Plotting (Build 36)

- **Version:** `0.8.2` (`versionCode = 36`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — final milestone in authorized sequence `v0.7.6` → `v0.8.2` (`v0.7.0`–`v0.8.1` checkpoints preserved untouched)
- **Branch:** `ag/colored-stone-clarity-plotting-v082` (stacked on verified `v0.8.1` Build 35 head `35cd48f` on `ag/diamond-grading-screening-v081`, Draft PRs #21–#34 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.8.2 Build 36

### 1.1 Colored Stone Clarity, Cutting Quality & Clean-Room Inclusion Plotter (`ColoredStoneClarityEngine.kt`, `ColoredStoneClarityStore.kt`, `ColoredStoneClarityScreen.kt`, `build_colored_stone_clarity_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/colored_stone_clarity_plotting.json` [`8,854 B`] + Private `.local/private-v02/laboratories/colored_stone_clarity_plotting.sqlite` [`61,440 B`, FTS4]):**
  - **GIA Colored Gemstone Clarity Types (`Type I`, `Type II`, `Type III`):** Searchable classification across **`63`** mapped gemstones (`19` Type I, `36` Type II, `8` Type III) with `VVS`, `VS`, `SI`, and `I` trade/eye-distance expectations and direct links into **Gemstone Encyclopedia**.
  - **Interactive Colored Stone Cutting Quality Evaluator:** Live face-up optical Compose `Canvas` preview simulating active brilliance return, central see-through windowing (`0–80%`), and dark extinction (`0–80%`), combined with Pavilion Bulge (`None`/`Slight`/`Moderate`/`Heavy`), Symmetry, Polish, and Cut Style (*Precision / Custom*, *Fine Commercial*, *Native / Weight-Retention*). Produces transparent qualitative assessments (zero arbitrary numeric cut scores) linked directly to **Critical Angle Calculator** and **Gemstone Weight Estimator**.
  - **100% Clean-Room Interactive Crown & Pavilion Inclusion Plotter:** Built entirely from scratch in Kotlin/Jetpack Compose with **zero GPL-2.0 code derived from `diamond-plotting-software`**. Features dual `Crown` / `Pavilion` interactive `Canvas` diagrams across **`8`** stone outlines (*Round*, *Oval*, *Emerald / Octagon*, *Cushion*, *Pear*, *Marquise*, *Trillion*, *Cabochon*), **`14`** standard color-coded plotting symbols (`Red` internal, `Green` external/surface, `Red+Green` surface-reaching), 3 scale presets, optional per-mark notes, Undo/Clear, offline local save/load/delete (up to 30 named examination plots in `SharedPreferences`), and one-tap **Copy Plot Summary** (explicitly marked as a personal offline examination record, not an official lab certificate).
- **Universal Tool Finder Integration:** Registered `lab.colored_stone_clarity`, `lab.cutting_quality`, and `lab.inclusion_plotter` (**`56`** total implemented tools & subtools) with natural-language intent routing (`"type iii clarity"`, `"windowing extinction"`, `"plot emerald inclusions"`).

---

## 2. Build 36 Verification & Release Package (`.local/releases/v0.8.2-build36/`)

- **Automated Tests:** **`54 / 54` Python tests** (`51` `tools/science` + `3` `tools/release`) + **`113 / 113` Android JVM tests** across `28` suites = **`167 / 167` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 36 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.8.2-build36-colored-stone-clarity-private-debug.apk` | `185,184,227` | `745180512ca71f9cd2a1cd218b6238a398b296daff7cb93643d133be6f01f7aa` | `7,891` (`7,878` private + `13` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.8.2-build36-colored-stone-clarity-debug.apk` | `14,185,970` | `ad34829ad2bc789d3cae2ba6a03d7e4841bdbe79b604fba0c51ed56356f2e2b6` | `13` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.8.2-build36-community-beta-debug.apk` | `17,161,474` | `0c09c2d0fc649841336cb2699bddb96dbd0cef99f0f094c373b247c4b03e0613` | `13` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
