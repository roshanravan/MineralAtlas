# Track 7 Tutorial: Jewelry Design Taxonomy & Existing Tool Enhancements

- **Feature IDs:** `atlas.jewelry_styles`, `tool.jewelry_description_builder`, `lab.examination_workbench`, `lab.precious_metals`, `ref.mineralogy`
- **Access Paths:** **Jewelry → Jewelry Design, Settings & Anatomy** (208 illustrated profiles, 10 zoomable anatomy diagrams, **Periods of Vintage & Estate Jewelry**, and **Professional Jewelry Description Builder**).
- **Scope:** Track 7 enriches existing MineralAtlas tools with **30 structured factual jewelry taxonomy supplements** and **conditional attribute field sets** (distinguishing ring, necklace, bracelet, earring, brooch, and pendant descriptive requirements), unified cross-module search, and non-destructive upgrade compatibility across all 100 registered features.

---

## 1. What Track 7 Enhances Across Existing Tools

1. **Structured Jewelry Taxonomy & Conditional Field Sets (`TrackGEnhancements.kt`):**
   - Adds 30 normalized jewelry construction, clasp, chain, gallery, setting, hallmarking-context, and surface-finish descriptors to **Jewelry Design Atlas** and **Professional Jewelry Description Builder**.
   - **Conditional Attributes by Jewelry Category:** Selecting *Ring* surfaces finger size, shank profile, gallery height, and cathedral/split-shank attributes; selecting *Necklace/Chain* surfaces link style, length (`in`/`cm`), clasp type, and safety catch; selecting *Earring* surfaces backing mechanism (post/friction, screw-back, leverback, omega clip) and pair-matching tolerance.
2. **Unified 5-Tab Workspace & Pinned Tool Preservation:**
   - Preserves the streamlined 5-tab navigation (**Discover**, **Identify**, **Gemology**, **Jewelry**, **Tools**) and preserves all user-customized Discover homepage **Pinned Tools** across upgrades (while keeping the 4 defaults for fresh installs: *Gemstone Weight Estimator*, *Diamond Price Calculator*, *Precious Metal Purity & Melt Value*, and *Gem & Mineral Dictionary*).
3. **100% Help Coverage & English-Only Standardization:**
   - Every registered feature across all 11 tracks (`100` total in `v1.5.0`) has a dedicated, tool-specific offline `FeatureHelpEntry` verified automatically by `HelpCoverageAuditor`.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Jewelry Design, Settings & Anatomy Atlas (208 profiles, 10 interactive diagrams, Track 7 conditional taxonomy) on Android API 36 (Build 57)](../illustrated/screenshots/v150-07-design-taxonomy.webp)

*Jewelry Design, Settings & Anatomy Atlas (208 profiles, 10 interactive diagrams, Track 7 conditional taxonomy) on Android API 36 (Build 57)*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A bench jeweler documents a vintage articulated Art Deco platinum-and-diamond line bracelet for a client's insurance dossier using **Jewelry Design Atlas**, **Description Builder**, and **Trade Disclosure Checker**.

### Walkthrough in MineralAtlas
1. Open **Jewelry → Jewelry Design, Settings & Anatomy → Interactive Anatomy** to verify structural terminology: *Box Clasp with Figure-8 Safety Catch*, *Box-Link Articulation*, *Milgrain Bezel / Bead-Set Square Plates*, and *Open Azured Gallery*.
2. Switch to **Description Builder** (`tool.jewelry_description_builder`):
   - Select **Item Category:** `Bracelet (Line / Tennis)`.
   - Conditional bracelet attributes automatically appear: *Length (`7.0 in / 17.8 cm`)*, *Width (`4.2 mm`)*, *Clasp Type (`Concealed Box Clasp + Dual Figure-8 Safeties`)*, *Link Articulation (`Hinged Box Links`)*.
   - Tag each field explicitly with its **Fact Basis** (`Measured` for `7.0 in` and `22.4 g`, `Observed` for `milgrain box links`, `Estimated` for `44 Old European Cut diamonds ≈ 6.60 ctw`).
3. Tap **Copy to Examination Workbench** → The structured description populates the Shared Jewelry Record and can immediately be audited with **Track 1 (Trade Disclosure Checker)** and **Track 2 (Appraisal Companion)**.

---

## 3. Limitations

- Controlled taxonomy lists standardize technical jewelry vocabulary for clarity and consistency; they do not enforce any proprietary retail marketplace feed schema.
