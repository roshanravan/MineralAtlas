# MineralAtlas v0.7.4 — Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer (Build 29)

- **Version:** `0.7.4` (`versionCode = 29`, `applicationId = com.roshanravan.mineralatlas`)
- **Status:** Closed & Community Beta — delivered autonomously (v0.7.0–v0.7.3 checkpoints preserved untouched)
- **Branch:** `ag/period-id-and-maps-v074` (stacked on verified v0.7.3 Build 28 head `11b1e5f` on `ag/jewelry-history-v073`, Draft PRs #21–#27 untouched)
- **Signing Certificate Continuity:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`

---

## 1. Key Deliverables in v0.7.4 Build 29

### 1.1 Jewelry Period Identification Assistant (`JewelryPeriodIdEngine.kt`, `JewelryPeriodIdScreen.kt`)
- **Pure Kotlin KMP-Ready Evidence Engine (`JewelryPeriodIdEngine.kt`):**
  - Supports multi-component examination (`Overall Piece`, `Mounting / Chassis`, `Gemstones & Cuts`, `Clasps & Findings`, `Repairs / Alterations`) across `9` observation categories (`Metal`, `Diamond Cut`, `Gemstone`, `Setting`, `Manufacturing`, `Enameling`, `Motif`, `Findings`, `Alterations`) plus Hallmarks, Maker's Mark & Provenance notes.
  - Evaluates against all `42` periods in the Jewelry History Atlas using transparent, non-probabilistic evidence tiers (**zero invented probability percentages**): `Strong historical alignment`, `Consistent / partial alignment`, `Possible revival or composite assembly`, `Conflicting chronological indicators`, and `Insufficient observations`.
  - Explains **Supporting Observations**, **Conflicting / Anachronism Alerts** (e.g., Platinum pre-1890s, Modern Round Brilliant pre-1930s, 15K gold post-1932, Verneuil synthetics pre-1902, modern roll-over safety catch on Georgian/Victorian pieces, laser welds), **Missing Evidence**, **Historical Overlaps**, **Possible Revivals**, **Potential Later Alterations / Composite Assemblies**, and **Recommended Bench Checks**.
  - Never claims definitive authentication, maker attribution, or provenance; integrates directly with **Jewelry History Atlas**, **Diamond Shapes & Cuts**, and **Dictionary**, with one-tap **Copy summary**.

### 1.2 Interactive Knowledge Map Explorer (`KnowledgeMapEngine.kt`, `KnowledgeMapStore.kt`, `KnowledgeMapScreen.kt`)
- Converts ALL **12** verified original Mermaid diagrams (`11` `mindmap` trees + `1` `gantt` timeline, **`748`** hierarchical nodes, **`61`** canonical MineralAtlas tool links) authored by **Farshid Roshanravan** into `app/src/main/assets/knowledge/knowledge_maps.json` (`274,143 B`) + Private `knowledge_maps.sqlite` (`237,568 B`).
- Dual interactive views:
  1. **Interactive Visual Graph (`Canvas`):** Pinch-to-zoom (`0.45×–2.8×`), 2D pan, tap-to-select & branch expand/collapse.
  2. **Tree & Outline View:** Collapsible hierarchy, Expand All / Collapse Deep, in-map search preserving ancestor chains, offline Node Bookmarks (`SharedPreferences`), lineage breadcrumbs, related topics, contextual `ⓘ` authorship/repository/license attribution, and direct **"Open in MineralAtlas"** canonical deep links (`CutLibrary`, `JewelryHistory`, `FancyDiamondLab`, `PearlLab`, `Dictionary`).
- **Universal Tool Finder & Navigation:** Both tools wired into **Discover**, **Gemology**, **Tools**, and **Universal Tool Finder** (indexing all `748` mind map nodes!) while preserving all 5 bottom navigation tabs.

---

## 2. Build 29 Verification & Release Package (`.local/releases/v0.7.4-build29/`)

- **Automated Tests:** **`42 / 42` Python tests** + **`93 / 93` Android JVM tests** (`PeriodAndKnowledgeMapTest` + all prior suites) = **`135 / 135` PASSED**.
- **Android Lint (`lintDebug`):** **Passed (`0` errors)**.

| Build 29 Artifact (`.local/artifacts/`) | Size (Bytes) | SHA-256 | Assets | Cleared for Releases Topic |
| --- | ---: | --- | --- | --- |
| `mineralatlas-0.7.4-build29-period-id-maps-private-debug.apk` | `184,187,930` | `47761aed6f62113790d121be2bf36ab0cbac7f352a88bb892827518d0698f193` | `7,877` (`7,871` private + `6` public, `eps = 0`, `net = 0`) | **NO (Owner Internal Only)** |
| `mineralatlas-0.7.4-build29-period-id-maps-debug.apk` | `13,447,289` | `fa9321a2bda8ffeb10b13a643076d49eac77a50f0fe57e58be6830161b2158e4` | `6` approved public assets (`0` private, `0` eps, `0` net) | **YES** |
| `mineralatlas-0.7.4-build29-community-beta-debug.apk` | `13,447,289` | `ffd336678132cfaa29829c6334ef891ea81a98b23c125e24289f723b5a1fae66` | `6` approved public assets (`0` private, `0` eps, `0` net) | **YES (Manual Upload Ready)** |

- **Known Limitations:** Visual Graph caps simultaneous canvas nodes at `90` visible nodes for fluid pan/zoom on large 374-node maps (full 374 nodes accessible via branch collapse/expand or Tree & Outline mode); local Windows WHPX remains blocked (`hr=80070005`); cloud KVM emulator verification runs via GitHub Actions `dictionary-search` CI.
