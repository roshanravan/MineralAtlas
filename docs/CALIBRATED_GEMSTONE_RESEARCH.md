# MineralAtlas v0.6.1 — Calibrated Gemstone Scientific & Commercial Research Report

**Audit Date:** 2026-12-06
**Catalog Schema:** `1` (`app/src/main/assets/calibrated/calibrated_catalog.json`)
**Builder & Tests:** `tools/science/build_calibrated_catalog.py`, `tools/science/test_calibrated_catalog.py`

---

## 1. Sources Investigated, Accepted, Rejected & Syndication Analysis

Every commercial, mounting, appraisal, and gemological source listed for v0.6.1 was directly inspected and audited for independence, factual coverage, tolerances, and licensing boundaries:

| Source | Role / Type | Status | Independence / Syndication | Notes & Limitations |
| --- | --- | --- | --- | --- |
| **Real Gems Inc.** (`realgemsinc.com/pages/calibrated-emeralds`) | Wholesale emerald specialist | **Accepted (factual dimensions & tolerance)** | **Independent** | Documents calibrated emerald size series across Diamond-Cut Rounds (`1.0–6.0 mm`), Rounds (`2.0–6.0 mm`), Squares (`2.0–6.0 mm`), Cushions (`4.0–5.0 mm`), Hearts & Trillions (`3.0–5.0 mm`), Marquise (`4×2–10×5 mm`), Octagon, Oval, and Pear (`4×3–10×8 mm`), matched pairs/layouts, and explicit **`±0.1–0.2 mm`** measurement tolerance. Wholesale login required for live inventory/MSRP (excluded). |
| **NAFCO Gems** (`nafcogems.com/tools/size-chart`) | Wholesale melee & colored stone supplier | **Accepted (factual sizes & melee weights)** | **Independent** | Provides wholesale round melee (`1.0, 1.3, 1.5, 1.7, 2.0, 2.2, 2.5, 2.7, 3.0, 3.2, 3.5, 3.7, 4.0 mm`) for Sapphire, Ruby, Emerald (`1.7–4.0 mm`), Zircon (`1.5–3.0 mm`), Tsavorite (`1.3–3.5 mm`), Diamond; and square/princess (`1.7–4.0 mm`) for Sapphire, Ruby, Diamond. |
| **GGGems** (`gggems.com/size_and_weight.htm`) | Commercial faceted reference | **Accepted (factual size-weight observations)** | **Independent** | Publishes faceted Sapphire, Ruby, and Emerald size-weight tables across Oval (`5×3–12×10 mm`), Round (`2.0–8.0 mm`), Square (`2×2–5×5 mm`), Octagon (`5×3–12×10 mm`), and Marquise (`4×2–12×6 mm`). |
| **GemSelect** (`gemselect.com/calibrated-size/calibrated-size-chart.php`) | Multi-gemstone trade chart | **Accepted with syndication flag & anomaly audit** | **Partially syndicated (`syndicated_trade_chart_a`) with Fire Mountain Gems** | Covers 14 gemstones across Oval, Round, Pear, Octagon/Emerald Cut, and Marquise. Identical Amethyst/Ruby/Sapphire Oval columns match Fire Mountain Gems and are **not** counted as two independent confirmations. Unedited source typo (`Zircon 10×8 octagon = "450"`) is flagged and excluded from numeric reconciliation rather than silently altered. |
| **Fire Mountain Gems** (`firemountaingems.com/.../gemstoneweights-chart.html`) | Jewelry-making trade chart | **Accepted with syndication flag** | **Partially syndicated (`syndicated_trade_chart_a`) with GemSelect** | Shares syndicated baseline rows with GemSelect but preserves genuine divergences (e.g., `8×6 mm` Oval Emerald `1.00 ct` vs GemSelect `1.26 ct` vs GGGems `1.13 ct`; `1.5 mm` Round Ruby `0.03 ct` vs NAFCO `0.02 ct`), all retained transparently. |
| **B.V. Gems** (`bvgems.com/trade/layouts`) | NY Diamond District wholesaler | **Accepted for offering scope only (live tables gated)** | **Independent** | Public storefront confirms commercial shapes, melee, matched pairs, and colorstone layout categories across Ruby, Sapphire, Fancy Sapphire, Emerald, Diamond, Opal, Garnet, and Tourmaline; trade login gates tabular stock/pricing (excluded). |
| **International Gem Society / Stuller / Rio Grande trade mounting standards** (`gemsociety.org`) | Mounting & finding standards | **Accepted (dimensional increments & tolerances)** | **Independent** | Confirms fractional micro-melee/melee mounting increments (`0.8, 0.9, 1.1, 1.2, 1.25, 1.75, 1.8, 2.25, 2.75, 3.25, 3.75 mm`), baguette/cushion/heart/trillion mounting series, cabochon standards, and typical tolerances (`±0.02–0.05 mm` diamond melee, `±0.05–0.1 mm` colored melee, `±0.1–0.2 mm` standard calibrated, bezel vs. prong seating limits). IGS homepage/article provides qualitative mounting guidance rather than tabular carat data. |
| **Anna M. Miller (1988), *Gems & Jewelry Appraising*** | Historical appraisal reference | **Retained in Private Scientific Edition only** | **Independent (Historical)** | Preserves all **553** historical `caliber-cut`, `standard cabochon`, and `opal cabochon` rows strictly inside `.local/private-v02/professional_laboratory.json`, cleanly separated from contemporary commercial wholesale charts and excluded from Standard Edition redistribution. |
| **Charles I. Carmona (Fall 1998) & GIA Gem Encyclopedia** | Scientific calculation & SG methodology | **Integrated via shared `WeightEstimator.kt`** | **Independent (Scientific)** | Powers all live calculated estimates and `Compare Gemstones` calculated comparisons without duplicating formulas or applying diamond SG twice. |

---

## 2. Verified Coverage Metrics (`calibrated_catalog.json`, Schema 1)

| Metric | Verified Count |
| --- | --- |
| **Audited reference sources** | **9** (with explicit syndication grouping) |
| **Gemstone materials covered** | **38** (natural & synthetic strictly distinguished) |
| **Distinct mineral species covered** | **23** |
| **Outline shapes supported** | **10** (`Round`, `Oval`, `Octagon`, `Square`, `Rectangle`, `Cushion`, `Pear`, `Marquise`, `Heart`, `Triangle`) |
| **Cutting styles supported** | **18** (`Round Brilliant`, `Diamond-Cut Round`, `Oval Faceted`, `Emerald Cut`, `Princess Cut`, `Square Step`, `Square Cushion`, `Rectangular Cushion`, `Pear Faceted`, `Marquise Faceted`, `Heart Faceted`, `Trillion`, `Straight Baguette`, `Tapered Baguette`, `Oval Cabochon`, `Round Cabochon`, `Double Cabochon`, `Rose Cut`) |
| **Cutting types (strictly separated)** | **4** — Faceted (`1,161`), Cabochon (`122`), Double Cabochon (`6`), Rose Cut (`12`) |
| **Unique verified commercial sizes** | **133** |
| **Gemstone-specific calibrated size records** | **1,301** |
| **Records with published commercial weights** | **638** (`767` total individual source observations) |
| **Scientific calculated estimate configurations** | **1,059** (via shared `WeightEstimator.kt`; `242` unverified cut records cleanly withhold fabricated weight) |
| **Documented tolerance records** | **1,301** (supplier/category-specific, never one universal tolerance) |
| **Flagged reference conflict records** | **87** |
| **Private historical appraisal rows (Miller 1988)** | **553** (Private Scientific Edition only) |

### Evidence Classification Breakdown

| Evidence Classification | Records |
| --- | --- |
| Multiple independent commercial catalogs (`MultiIndependentCatalog`) | **308** |
| Wholesale standard catalog (`WholesaleStandardCatalog`) | **168** |
| Standard jewelry mounting catalog (`MountingCatalog`) | **401** |
| Published weight-reference table only (`PublishedWeightTableOnly`) | **388** |
| Special-order / custom-cut (`SpecialOrderCustom`) | **36** |

### Commercial Size Classification Breakdown

| Commercial Size Class | Records |
| --- | --- |
| Micro-melee | **28** |
| Melee | **164** |
| Small accent | **243** |
| Standard calibrated | **681** |
| Larger calibrated | **157** |
| Matched pairs | **10** |
| Specialty (Double Cabochon / Rose Cut) | **18** |

---

## 3. Documented Reference Conflicts & Flagged Source Anomalies

Conflicting values are preserved transparently without silent averaging or editing:

- **8×6 mm Oval Faceted Ruby:** `1.55 ct` (GemSelect / Fire Mountain Gems) vs `1.65 ct` (GGGems) — *flagged conflict* (historical Miller 1988 `caliber-cut` Corundum: `1.83 ct`, kept separate).
- **8×6 mm Oval Faceted Blue Sapphire:** `1.55 ct` (GemSelect / Fire Mountain Gems) vs `1.65 ct` (GGGems) — *flagged conflict* (distinct from `8×6 mm` Oval Cabochon Sapphire: Miller 1988 `1.90 ct`).
- **8×6 mm Oval Faceted Emerald:** `1.00 ct` (Fire Mountain Gems) vs `1.13 ct` (GGGems) vs `1.26 ct` (GemSelect) — *flagged 3-way conflict*.
- **7×5 mm Emerald-Cut / Octagon Emerald:** `0.87 ct` (GGGems) vs `0.90 ct` (GemSelect / Fire Mountain Gems); Real Gems Inc. documents `7×5 mm` calibrated emerald availability with `±0.1–0.2 mm` tolerance.
- **2.5 mm Round Faceted Ruby / Sapphire Melee:** `0.08 ct` (GGGems) vs `0.09 ct` (NAFCO Gems / Fire Mountain Gems) — *flagged conflict*.
- **1.5 mm Round Faceted Ruby / Sapphire Melee:** `0.02 ct` (NAFCO Gems) vs `0.03 ct` (Fire Mountain Gems) — *flagged conflict*.
- **Flagged Source Typo (Not Silently Corrected):** GemSelect's Octagon/Emerald Cut chart lists `Zircon` at `10×8 mm` as `"450"` (likely missing decimal point for `4.50 ct`). Excluded from numeric reconciliation and explicitly flagged in the audit trail.

---

## 4. Missing Commercial Coverage, Unverified Cuts & Licensing Boundaries

- **Unverified Calculation Coefficients (Withheld Rather Than Fabricated):** `Marquise`, `Trillion`, `Straight Baguette`, `Tapered Baguette`, `Double Cabochon`, and `Rose Cut` do not carry validated Carmona/GIA empirical coefficients in `WeightEstimator.kt`; therefore calculated weight is withheld (showing dimensions and any published commercial weights only).
- **Rare & Cabochon-Dominant Gemstones:** Large calibrated faceted sizes are intentionally omitted for rare stones (`Demantoid Garnet` capped at small rounds/ovals; `Alexandrite` large sizes marked `SpecialOrderCustom` or omitted; `Turquoise`, `Jadeite`, `Nephrite`, `Moonstone`, `Labradorite`, `Chalcedony`, `Black Onyx` strictly cabochon/specialty without fabricated faceted melee).
- **Licensing & External Beta Redistribution:**
  - `app/src/main/assets/calibrated/calibrated_catalog.json` contains **independently compiled factual commercial dimensions, tolerances, evidence tags, and reconciled numeric observations** with zero copied website text, HTML, images, or copyrighted tables verbatim — making the **Standard Edition APK** clean and suitable for external Closed Beta distribution.
  - Historical Anna M. Miller (1988) tables (`professional_laboratory.json`), specimen photographs, `science.sqlite`, `gem_property_atlas.json`, laboratory evidence, and the `2,297`-record diamond cut archive remain strictly inside the **Private Scientific Edition APK** (owner / explicitly authorized internal review only — **NOT** for external redistribution).
