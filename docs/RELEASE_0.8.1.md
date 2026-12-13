# MineralAtlas v0.8.1 — Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types & Screening Expansion (Build 35)

- **Version:** `0.8.1` (`versionCode = 35`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (`v0.7.0`–`v0.8.0` checkpoints preserved untouched)
- **Branch:** `ag/diamond-grading-screening-v081` (stacked on verified `v0.8.0` Build 34 head `f550f3d` on `ag/spectroscopy-uv-refractometer-v080`, Draft PRs #21–#33 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.8.1 Build 35

### 1.1 Diamond Grading & Screening Lab (`DiamondGradingEngine.kt`, `DiamondGradingStore.kt`, `DiamondGradingScreen.kt`, `build_diamond_grading_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/diamond_grading_screening.json` [`18,073 B`] + Private `.local/private-v02/laboratories/diamond_grading_screening.sqlite` [`94,208 B`, FTS4]):**
  - **23-Grade GIA D–Z Color Scale (`5` Groups):** Colorless (`D–F`), Near-Colorless (`G–J`), Faint (`K–M`), Very Light (`N–R`), and Light (`S–Z`, bridged directly into **Fancy Color Diamond Laboratory**), with mounting and fluorescence interaction notes and explicit non-masterstone educational guardrail.
  - **11-Grade GIA Clarity Scale (`FL`–`I3`), 5 Clarity Setting Factors & 14 Documented Characteristics** (including laser drill holes, fracture filling, and HPHT metallic flux).
  - **Interactive Trigonometric Proportions & Cut Geometry Cross-Section Analyzer:** Live morphing Compose `Canvas` diamond profile computing exact Crown Height %, Pavilion Depth %, Total Depth %, light-return vs. fisheye/nailhead optical feedback, and `6` presets (*Tolkowsky 1919*, *Modern GIA Excellent Target*, *Shallow / Fisheye*, *Steep & Deep / Nailhead*, *Old European Cut*, *Old Mine Cut*), linked directly to **Diamond Shapes & Cuts**.
  - **6 Diamond Types (`IaA`–`IIb`), 6 Screening Instrument Classes & Interactive Natural vs. HPHT/CVD Screening Disposition Engine** grounded in Farshid Roshanravan's *Lab-Grown Diamond Screening*, *2025 Playbook*, *Diamond Dilemma*, and *Diamond Grading Shift* (linked directly to all 3 Diamond Mind Maps).
- **Universal Tool Finder Integration:** Registered `lab.diamond_grading`, `lab.diamond_proportions`, and `lab.lgd_screening` (`53` total features).

---

## 2. Build 35 Verification & Release Package (`.local/releases/v0.8.1-build35/`)

- **Automated Tests:** **`52 / 52` Python tests** (`49` `tools/science` + `3` `tools/release`) + **`109 / 109` Android JVM tests** = **`161 / 161` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 35 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.8.1-build35-diamond-grading-private-debug.apk` | `185,026,274` | `428e0f2657abb6ef2c55437a43efbb384c93f67b2de6d4109970daeeccbaec84` | `7,889` (`7,877` private + `12` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.8.1-build35-diamond-grading-debug.apk` | `14,035,432` | `c268fd9f16335a3d6bafcb63fd3c3259c0317536bf3741d24a524f44d074c693` | `12` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.8.1-build35-community-beta-debug.apk` | `16,868,255` | `5ea60300aa6fc35bcd18dbb58279a33bfb419a8ba0ad8a17f7204cd6e263a011` | `12` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
