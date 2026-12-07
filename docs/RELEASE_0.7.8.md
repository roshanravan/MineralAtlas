# MineralAtlas v0.7.8 — Gemstone Origins & Optical Phenomena (Build 33)

- **Version:** `0.7.8` (`versionCode = 33`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (`v0.7.0`–`v0.7.7` checkpoints preserved untouched)
- **Branch:** `ag/origins-phenomena-v078` (stacked on verified `v0.7.7` Build 32 head `7afe799` on `ag/treatments-synthetics-v077`, Draft PRs #21–#31 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.8 Build 33

### 1.1 Gemstone Origins & Optical Phenomena (`OriginsPhenomenaEngine.kt`, `OriginsPhenomenaStore.kt`, `OriginsPhenomenaScreen.kt`, `build_origins_phenomena_dataset.py`)
- **Dataset (`app/src/main/assets/knowledge/origins_phenomena.json` [`46,193 B`] + Private `.local/private-v02/laboratories/origins_phenomena.sqlite` [`155,648 B`, FTS4]):**
  - **36 Classic & Modern Gemstone Deposits:** Mogok, Mong Hsu, Montepuez, Chanthaburi/Pailin, Winza, Luc Yen, Kashmir (Paddar), Sri Lanka (Ratnapura), Madagascar (Ilakaka/Didy/Bemainty), Montana (Yogo/Rock Creek), Australia (Anakie), Colombia (Muzo/Chivor/Coscuez), Zambia (Kafubu), Brazil (Bahia/Itabira, Paraíba, Hematita, Ouro Preto), Afghanistan (Panjshir, Badakhshan), Ethiopia (Shakiso, Welo), Zimbabwe (Sandawana), Mozambique (Mavuco), Nigeria (Oyo), Tanzania (Mahenge, Merelani), Tajikistan (Kuhi-i-Lal), Kenya (Tsavo), Russia (Ural Mountains), Namibia (Kunene), Australia (Lightning Ridge, Argyle), Myanmar (Hpakan), Iran (Nishapur), California (San Benito), and India (historic Golconda) — with geology, inclusions, trace chemistry, UV/optical behavior, and explicit origin-limitation guardrails.
  - **4 Curated Deposit Comparison Presets** (*Mogok vs. Mozambique vs. Thai Ruby*, *Kashmir vs. Sri Lanka vs. Madagascar vs. Montana Sapphire*, *Colombia vs. Zambia vs. Panjshir vs. Ethiopia Emerald*, *Brazil vs. Mozambique vs. Nigeria Paraíba*).
  - **14 Documented Optical Phenomena with Live Compose `Canvas` Physics Diagrams:** Asterism, Chatoyancy, Color Change, Play-of-Color, Adularescence, Labradorescence, Aventurescence, Iridescence & Pearl Orient, Dispersion (Fire), Pleochroism, Tenebrescence, Fluorescence & Phosphorescence, Schiller, and Silk / Milk-and-Honey Scattering.
  - **8-Step Interactive Provenance & Paperwork Audit Checklist** (grounded in Farshid Roshanravan's *Power of Provenance*) with copyable audit summaries and direct mind-map link.
- **Universal Tool Finder Integration:** Registered `ref.origins_atlas` and `ref.optical_phenomena` (`47` total registered features).

---

## 2. Build 33 Verification & Release Package (`.local/releases/v0.7.8-build33/`)

- **Automated Tests:** **`48 / 48` Python tests** (`45` `tools/science` + `3` `tools/release`) + **`103 / 103` Android JVM tests** = **`151 / 151` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 33 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.8-build33-origins-phenomena-private-debug.apk` | `184,799,082` | `5cf0803bbc531cf41ece780ff62c7eb423c358ef1f17a149c61672c29a1073c1` | `7,885` (`7,875` private + `10` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.8-build33-origins-phenomena-debug.apk` | `13,854,137` | `337795a6acebe07db7b2c68ece4e1b441062a1982e29d7d0dec70a3dc30243f7` | `10` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.8-build33-community-beta-debug.apk` | `13,854,137` | `5d945187f0cddde8a0ed807b421f59d1a83d1422714cf93996e4c90cad2ecf23` | `10` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |
