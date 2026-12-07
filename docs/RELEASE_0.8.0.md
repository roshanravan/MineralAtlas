# MineralAtlas v0.8.0 — Absorption Spectrum Atlas, UV Fluorescence Atlas & Interactive Refractometer (Build 34)

- **Version:** `0.8.0` (`versionCode = 34`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (`v0.7.0`–`v0.7.8` checkpoints preserved untouched)
- **Branch:** `ag/spectroscopy-uv-refractometer-v080` (stacked on verified `v0.7.8` Build 33 head `9120163` on `ag/origins-phenomena-v078`, Draft PRs #21–#32 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.8.0 Build 34

### 1.1 Spectroscopy, UV Fluorescence & Interactive Refractometer (`OpticsLabEngine.kt`, `OpticsLabStore.kt`, `OpticsLabScreen.kt`, `build_optics_lab_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/optics_lab.json` [`48,013 B`] + Private `.local/private-v02/laboratories/optics_lab.sqlite` [`139,264 B`, FTS4]):**
  - **Absorption Spectrum Atlas (`30` Verified `400–700 nm` Visible Spectra):** Ruby (`694/692/476/475/468`), Emerald (`683/680`), Alexandrite (`680/678/585`), Red & Cobalt Spinel, Blue/Yellow/Green Sapphire (`450/460/470`), Almandine/Rhodolite (`505/527/576`), Spessartine (`432/424/412`), Demantoid (`443`), Peridot (`453/473/493`), Sinhalite (`452/463/475/493`), High & Metamict Zircon (`653.5` series), Chrysoberyl (`444`), Aquamarine, Natural Type A Jadeite (`437` + Cr) vs. Dyed Type C Jadeite (`650` dye band), Cape Diamond (`415.5`) vs. Irradiated Diamond (`594`), Tanzanite, Didymium Apatite & Sphene, Rubellite, Indicolite, Chrome Diopside, Turquoise (`432`), Rhodochrosite, Verneuil Cobalt Spinel, and Color-Change Garnet.
  - **Interactive Compose `Canvas` Spectroscope:** True continuous `400–700 nm` gradient with physically positioned absorption lines/bands/cut-offs & red Cr emission lines, **Prism vs. Diffraction** dispersion scale toggle, wavelength search (`nm ± 8`), and side-by-side comparison presets.
  - **UV Fluorescence Atlas (`32` LWUV `365 nm` / SWUV `254 nm` & Phosphorescence Profiles):** Filterable by color, Natural vs. Synthetic/Treated/Simulant category, **Chalky**, and **Phosphorescent** flags.
  - **Interactive Gemological Refractometer (`1.30–1.81`):** Live Compose `Canvas` eyepiece scale with `1.81 OTL` contact-liquid limit, shadow-edge sliders, `9` presets, **Polarizer `0° / 90°`** toggle, 360° rotation optic-sign solver (`Isotropic SR`, `Uniaxial −`, `Uniaxial +`, `Biaxial`, `Spot Reading`, `OTL`), live birefringence (`DR`) calculation, live candidate matching against all `91` encyclopedia gemstones, and one-tap handoff to **Gemstone Identification**.
- **Universal Tool Finder Integration:** Registered `lab.absorption_spectra`, `lab.uv_fluorescence`, and `lab.refractometer` (`50` total features) with direct wavelength & refractometer intent routing.

---

## 2. Build 34 Verification & Release Package (`.local/releases/v0.8.0-build34/`)

- **Automated Tests:** **`50 / 50` Python tests** (`47` `tools/science` + `3` `tools/release`) + **`106 / 106` Android JVM tests** = **`156 / 156` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 34 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.8.0-build34-optics-lab-private-debug.apk` | `184,939,915` | `4df54c077dabaf6d5f9ae2a8fbb2b14dac9eb3fe2c3436fde1dd3dff8594f9bf` | `7,887` (`7,876` private + `11` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.8.0-build34-optics-lab-debug.apk` | `13,963,351` | `f60f79bd925e7989d4f7b74acb3c98d081205b269aae7f112ac519c4ccfc1e71` | `11` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.8.0-build34-community-beta-debug.apk` | `16,724,105` | `9e0a4861b93f0a2b37883543957d0f63b8b634b76239d3087c2b9d58df8c9de0` | `11` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
