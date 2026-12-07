# MineralAtlas v0.7.7 — Treatments, Enhancement Codes, Natural, Synthetic & Simulants (Build 32)

- **Version:** `0.7.7` (`versionCode = 32`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (`v0.7.0`–`v0.7.6` checkpoints preserved untouched)
- **Branch:** `ag/treatments-synthetics-v077` (stacked on verified `v0.7.6` Build 31 head `555db9f` on `ag/gemstone-encyclopedia-v076`, Draft PRs #21–#30 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.7 Build 32

### 1.1 Treatments, Enhancement Codes & Separation Assistant (`TreatmentsSyntheticsEngine.kt`, `TreatmentsSyntheticsStore.kt`, `TreatmentsSyntheticsScreen.kt`, `build_treatments_synthetics_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/treatments_synthetics.json` [`35,114 B`] + Private `.local/private-v02/laboratories/treatments_synthetics.sqlite` [`147,456 B`, FTS4]):**
  - **18 Standardized AGTA / CIBJO / LMHC Enhancement Codes:** `N`, `E`, `H`, `H(a)/H(b)`, `H(c)/H(d)`, `F`, `F1/F2/F3 (Minor/Moderate/Significant)`, `CE (Composite)`, `U` (Lattice Diffusion), `HPHT`, `R`, `B`, `D`, `I`, `C`, `L`, `O`, `W` — with stability, care alerts, and compliant disclosure phrasing.
  - **6 Emerald Clarity-Filler Triage Profiles** (incorporating Farshid Roshanravan's *Emerald Fillers Dealer Guide 2025*): Untreated/None, Traditional Cedarwood Oil, Mineral/Baby Oil, Opticon (Unpolymerized Resin), Hardened Epoxy Polymers (ExCel/Permasafe/Palma), and Dyed Oil/Resin.
  - **14 Synthetic Growth Processes & Simulant / Assembled Diagnostics:** Flame-Fusion Verneuil Corundum & Spinel, Flux-Grown Corundum/Emerald/Alexandrite, Hydrothermal Emerald/Quartz, Czochralski Pulled, HPHT & CVD Lab-Grown Diamonds, Synthetic Moissanite, Cubic Zirconia, Lead-Glass Composite Ruby, Garnet-Topped Doublet (GTD), Opal Doublet/Triplet, Glass/Paste, and Synthetic Opal — paired with `24` structured microscopic, optical, UV & physical diagnostic clues.
- **4-Tab Interactive Workspace:** **Code Decoder & Disclosure Builder** (copyable CIBJO/AGTA drafts with Special Care alerts), **Emerald Fillers Triage** (linked to *Emerald Fillers Mind Map*), **Separation ID Assistant** (clue-based non-probabilistic evidence alignment, zero invented percentages, explicit mandatory advanced-lab referral flags), and **Synthetics & Simulants Library**.
- **Universal Tool Finder Integration:** Registered `lab.treatments_synthetics` and `lab.separation_assistant` (`45` total features) with intent routing (`"emerald oil vs opticon"`, `"curved striae synthetic ruby"`).

---

## 2. Build 32 Verification & Release Package (`.local/releases/v0.7.7-build32/`)

- **Automated Tests:** **`46 / 46` Python tests** (`43` `tools/science` + `3` `tools/release`) + **`101 / 101` Android JVM tests** = **`147 / 147` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 32 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.7-build32-treatments-synthetics-private-debug.apk` | `184,678,887` | `673755a12390fc1b09e3cc0d836aaa30fd28f750a388f7875b7c5eeda2cbb06a` | `7,883` (`7,874` private + `9` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.7-build32-treatments-synthetics-debug.apk` | `13,771,676` | `d994d14eeff009e5955a2941bb62c12c94442c1f93193052987fb73fa5f708c4` | `9` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.7-build32-community-beta-debug.apk` | `16,374,200` | `6ac03a6bd9617feb01e18a615e8491e9b23e2b3edc8f433bcd30bfc0822012a5` | `9` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
