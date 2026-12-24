# MineralAtlas — Comprehensive Offline User Guide

**Version:** `v1.8.2` (Build 64 — Official Unified Full Edition) · **Platform:** Android 8.0+ (API 26+) · **Offline-First**

[Illustrated guide](illustrated/README.md) · [All feature IDs](illustrated/REGISTERED_FEATURE_INDEX.md) · [Workspace Roles & Clipboard](tutorials/12_workspace_roles_and_clipboard.md) · [Jewelry calculator manual](illustrated/JEWELRY_CALCULATORS.md) · [v1.8.2 Release Notes](RELEASE_1.8.2.md) · [Screenshot gallery](illustrated/screenshots/README.md)

MineralAtlas distributes as one unified **Full Edition** (R8-optimized `MineralAtlas-v1.8.2-full.apk` on GitHub Releases and Google Play Closed Testing `.aab`, identical package identity and permanent RSA-4096 signing) bundling the complete mineralogical, gemological, photography, cut artwork (`50` restored Classic Pinkish Diamond Illustrations with `49` side-profile views + `2,297` technical WMF line drawings = `2,347` total entries), GIA Gem Property Atlas, SQLite v4 Shared Jewelry Record (`54` tables, `78` triggers), AML/KYC Dealer Compliance Workbench v2, Workspace Role Picker, app-wide Copy-to-Clipboard, and GemColor scientific engines offline.

## 1. Welcome & Core Principles

MineralAtlas is an independent scientific workstation for gemologists, jewelers, mineralogists, appraisers, dealers, collectors, researchers, and students. Originally created in 2009 as **Pocket Minerals** and reimagined in 2026 by **Farshid Roshanravan** (*Gemologist · Appraiser · Author · Independent Developer*), it follows four strict principles:

1. **Offline-First Reliability:** Every scientific database, calculation engine, procedural facet visualizer, examination store, and trade ledger runs 100% offline. Optional networking (`INTERNET`, `ACCESS_NETWORK_STATE`) is strictly scoped to user-initiated GitHub release update checks (OFF by default) and authorized subscriber Diamond Price List downloads.
2. **Scientific Integrity:** Every calculation clearly distinguishes **Exact Mathematical Identities**, **Empirical Estimates**, and **Theoretical Physical Models**. Missing data is never fabricated.
3. **Observed vs. Verified Discipline:** In dossiers and descriptions, stamped purity marks, visual observations, measured constants, estimated mounted weights, and user-supplied provenance are kept strictly separate.
4. **Complete Privacy & Free Access:** Zero ads, zero telemetry, zero accounts, and zero paywalls.

## 2. Five Primary Workspaces

- **Discover:** **Workspace Role Picker** quick-switch chip (`All Tools`, `Gemologist / Lab`, `Wholesaler / Dealer`, `Appraiser`, `Collector / Student` — soft search prioritization with a `>= 48` relevance floor and balanced `"Other Categories"` slicing), Universal Tool Finder (supports natural-language tasks, typos, and `"How do I ...?"` help queries), customizable Homepage Pinned Tools, Quick Navigation (Examination Workbench, Jewelry Identification, Recently Used), Dynamic Featured Specimens, and direct Mineralogy access.
- **Identify:** Quick, Gemology, and Mineralogy diagnostic engines with Strict/Flexible range matching and instant measurement handoffs from Specific Gravity, Birefringence, Critical Angle, and Refractometer.
- **Gemology:** Dedicated gemology hub housing the 4,144-species Mineralogy Encyclopedia, 91-Gemstone Encyclopedia (bidirectionally linked), Gem Property Atlas, Dictionary, **Perceptual ColorLab (`WP-01`/`WP-02`/`WP-04`: 31 hues, Tone 0–10, Sat 1–6, CIEDE2000 ΔE00, Cut-Optics Simulator & Munsell N6)**, **Fancy Color Diamond Lab (with D65 CIELAB/OKLCH & Compare ΔE00)**, Diamond D–Z/Clarity/Proportions/LGD Screening, Diamond Recut & Yield Planner, **Opal Laboratory (ASTM D1535 N1–N9 on N6 mat)**, **Pearl Lab (with N6 viewing surround)**, **Optics/Advanced 7-Modality Spectroscopy (with 8-rule UV-Vis-NIR pre-flight & embedded Color-Change/Pleochroism simulators)**, Treatments/Synthetics, Trade Disclosure Checker, Origins/Phenomena, Trade Color Terminology, Colored Stone Clarity (upgraded 7-cut Cutting Quality Evaluator), Multi-Lab Report Comparator, and Unified Inclusion Plotter (26 GIA DDG-11 symbols).
- **Jewelry:** Dedicated jewelry hub uniting Precious Metals & Metallurgy (31 alloys), 60 Jeweler's Calculators, Jewelry Design/Settings/Anatomy Atlas (208 profiles + 10 zoomable diagrams + Periods of Vintage & Estate Jewelry), Jewelry History (42 eras, 14 houses), Period Identification Assistant, 12 Interactive Knowledge Maps (748 nodes), **Examination Workbench (SQLite v3 Structured Color Grading Sheet, Appraisal Companion, C04/C06 reviewed exports & AES-256-GCM encrypted backup)**, **Dealer Workbench (Inventory/Memo/Consignment + private Colored-Stone Valuation Ledger)**, Trade Credit, Brokerage & Trade Contract, and AML/KYC Companion.
- **Tools:** Full grouped directory of calculators, laboratories, references, the Offline Help Center, and the In-App Testing Assistant.

*Portrait phones display a balanced 5-tab bottom bar; landscape phones and tablets (`≥ 600 dp`) automatically switch to a left-hand `NavigationRail`.*

## 3. Contextual Help (`?`), Onboarding & Practical Examples

- **Toolbar `?` Icon:** Available in the top bar on **every** screen—even if Guided Assistance is turned off. Opens a non-destructive overlay showing plain-language steps, expandable formulas, assumptions, scientific limitations, references, and verified Practical Examples **without clearing your typed inputs**.
- **17 In-App Practical Examples:** Access in contextual help or **Help Center → Examples (17)**. Every demo is labeled `[DEMO EXAMPLE]` and never silently overwrites saved dossiers or plots.
- **Help & Guidance Settings (`Settings → Help & Guidance`):** Toggle `Guided Assistance`, `Contextual Tips`, `Practical Examples`, and `What's New`, replay the 5-step onboarding, or tap **Reset Hints** (which clears ONLY seen first-use banners and NEVER deletes favorites, pins, dossiers, plots, or testing progress).

## 4. Key Professional Workflows

### Mounted Gemstone Weight & Calibration
1. Measure `L × W × D` in millimeters with a Leveridge/mm gauge.
2. Open **Gemstone Weight Estimator** (or **Cabochon Weight Estimator**), pick shape and gemstone SG, and inspect Carmona/GIA empirical output (e.g., `8.0 × 6.0 × 3.8 mm` oval sapphire `SG 4.00` = `1.53 ct`).
3. Use **Reverse Weight Calculator** to solve hidden depth from known carat weight, or **Calibrated Size & Weight** to compare 38 gemstones at identical mm sizes.

### Precious Metals, Casting & Bench Fabrication
- **Melt Value & Dilution:** Enter spot prices manually offline; dilute 18K to 14K with exact base-alloy mass (`10 g 18K → add 2.857 g base = 12.857 g 14K`).
- **Wax-to-Metal & Ring Weight:** Compute exact cast charge (`W_wax × ρ_metal / ρ_wax` + shop sprue/button reserve) and Pappus-centroid ring band weights across flat/court/half-round profiles.
- **Faraday Electroplating:** Theoretical deposition time and thickness conversions (`US FTC 2.5 µm Vermeil` benchmark); strictly zero hazardous chemical bath recipes.

### Unified Inclusion Plotter & Examination Workbench
- Plot internal red inclusions, external green blemishes, and surface-reaching red/green features onto 14 public templates, 2,270 validated CutLibrary vector templates (Private Edition), or custom imported diagrams. Export crisp **PNG, SVG, or printable PDF**.
- Build complete offline **Examination Workbench** dossiers combining multiple metals, multiple stones, linked plots, component-level Condition/Damage/Repairs logs, User-Supplied Provenance, local photos, and Cost/Value worksheets (distinguishing Markup % from Gross Margin %), exporting multi-page **PDF, TXT, or JSON**.

## 5. Offline Backup, Privacy & Community

- **Backup & Restore (`Settings → Offline Backup & Data Portability`):** Export Examination Dossiers and Saved Inclusion Plots to local JSON files and restore/merge them anytime with zero cloud dependency.
- **Official Community & Support:**
  - Telegram Community: [https://roshanravan.url.lol/mineralatlas](https://roshanravan.url.lol/mineralatlas)
  - Direct Email: `roshanravan@gmail.com`
  - Creator Open-Access Publications: [https://github.com/roshanravan](https://github.com/roshanravan)
  - Voluntary Creator Support (Optional, 100% Free App): [https://ko-fi.com/roshanravan](https://ko-fi.com/roshanravan)
