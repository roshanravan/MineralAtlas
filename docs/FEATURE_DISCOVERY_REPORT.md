# MineralAtlas Scientific Feature Discovery Report

**Prepared:** 2026-12-07  
**Basis:** Direct content analysis of `520` unique scientific publications across `D:\BACKUP\E-Books\Gemology` & `D:\BACKUP\E-Books\GIA` (see [SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md](SCIENTIFIC_LIBRARY_COVERAGE_REPORT.md)).  
**Governance:** Strictly zero fabricated sources, zero generic filler, and zero reintroduction of rejected features (no hallmark image libraries / photographic maker's-mark recognition).

---

## Classification Summary

| Classification Tier | Discovered Features | Action Taken |
| --- | --- | --- |
| **1. High-Value Professional Tools** | 4 features | 2 natural extensions implemented autonomously in `v0.9.0`; 2 integrated into `v0.9.0` Workbench |
| **2. Scientific Reference Enhancements** | 2 features | Implemented autonomously in `v0.9.0` / existing references |
| **3. Improvements to Existing Tools** | 3 features | Implemented autonomously in `v0.9.0` (Optics, Critical Angle, SG & Weight) |
| **4. Specialized Advanced Tools** | 2 features | Recommended for owner review (`v1.1+`) |
| **5. Experimental Concepts Requiring Research** | 1 feature | Recommended for future research (`v1.2+`) |
| **6. Redundant or Unsuitable Features** | 2 evaluated & rejected | Documented as excluded (never implemented) |

---

## Tier 1 — High-Value Professional Tools

### 1.1 Spectroscopy Unit & Raman Shift Converter (`nm` ↔ `cm⁻¹` ↔ `eV` ↔ `THz` + Raman Shift)
- **Description:** Converts optical/spectroscopic peak positions between wavelength (`nm`), wavenumber (`cm⁻¹`), photon energy (`eV`), and frequency (`THz`), and computes Raman shift (`Δν` in `cm⁻¹`) from excitation laser wavelength (`514.5 nm`, `532 nm`, `785 nm`, `830 nm`) and scattered peak wavelength (or inverse scattered `nm` from target `Δν`, e.g., diamond `1332 cm⁻¹` or ruby Cr³⁺ photoluminescence doublet `692.9 / 694.3 nm`).
- **Professional Purpose:** Gemologists cross-referencing published FTIR, Raman, UV-Vis, and Photoluminescence papers (which switch constantly between `nm`, `eV`, and `cm⁻¹`) need instant exact conversion without manual error.
- **Intended Users:** Gemologists, lab technicians, researchers, advanced students.
- **Scientific Basis:** Exact CODATA 2018/2022 physical constants (`h`, `c`, `e`):
  - `ν̃ (cm⁻¹) = 10⁷ / λ (nm)`
  - `E (eV) = 1239.841984 / λ (nm) = ν̃ (cm⁻¹) / 8065.543937`
  - `f (THz) = 299792.458 / λ (nm)`
  - `Δν_Raman (cm⁻¹) = 10⁷ · (1 / λ_laser − 1 / λ_scattered)`
- **Source Publications (Verified in Library):**
  - `[Gemology] From Other websites\cigem.ca\GL Gem Spectrometer System\Spekwin32_Manual_grey_3_0c.pdf` (23 pp; explicit conversion constant `eV = 8065.5 cm⁻¹`).
  - `[Gemology] Modern Luminescence Spectroscopy of Minerals and Materials, Gaft et al 2005.pdf` (368 pp; laser excitations `266 nm`, `532 nm` and Cr³⁺/RE³⁺ luminescence lines).
  - `[Gemology] SSEF Swiss Gemmological Institute\Library Archive\2001_Kiefert_Raman_spectroscopic_applications_to_gemmology.pdf` (20 pp) & `2000_Kiefert_Identification_of_gemstone_treatments_with_Raman_spectroscopy.pdf` (11 pp).
  - `[Gemology] From Other websites\Optical Properties of Diamond A.Zaitsev.pdf` (518 pp; `eV` ↔ `nm` optical centers: GR1 `741 nm / 1.673 eV`, N3 `415 nm / 2.985 eV`, NV⁰ `575 nm`, NV⁻ `637 nm`, SiV⁻ `737 nm`).
- **Required Datasets:** Curated diagnostic optical-center quick presets (Diamond `1332 cm⁻¹`, GR1, N3, NV⁰, NV⁻, SiV⁻, Ruby R1/R2, Corundum `418 cm⁻¹`, Emerald `684/1069 cm⁻¹`, Quartz `464 cm⁻¹`).
- **Inputs / Outputs:** Wavelength / Wavenumber / eV / Laser `nm` → exact multi-unit readout + matching diagnostic optical centers.
- **Scientific Limitations:** Pure unit conversion & Raman shift kinematics; does not replace physical Raman/FTIR/PL instrumentation or peak-fitting deconvolution.
- **Feasibility / Complexity:** Very high / Low (pure exact closed-form physics, KMP-ready).
- **Relationship / Duplication:** Natural extension to `OpticsLab` & `Units` — zero duplication with existing tools.
- **Priority / Milestone:** **High — Implemented autonomously in `v0.9.0`** as a dedicated panel inside `OpticsLab` & searchable via Universal Tool Finder!

### 1.2 Optical Reflectance (Fresnel), Brewster's Angle & Lapidary Critical-Angle Cutting Guide
- **Description:** Computes exact Fresnel normal-incidence surface reflectance (`R = ((n − 1)/(n + 1))²` explaining adamantine vs. vitreous luster), Brewster's polarizing angle (`θ_B = arctan(n)`), Critical Angle in air (`θ_c = arcsin(1/n)`), and theoretical minimum pavilion cutting angle (`θ_pav ≥ θ_c` to prevent face-up windowing!) plus practical lapidary crown/pavilion guideline comparison for any refractive index `n`.
- **Professional Purpose:** Bridges optical gemology, refractometry, reflectivity-meter principles, and colored-stone cutting quality / lapidary windowing diagnosis.
- **Intended Users:** Gemologists, lapidaries, gem buyers evaluating native vs. precision cuts.
- **Scientific Basis:** Snell's Law, Fresnel normal-incidence reflectance equation, Brewster's Law.
- **Source Publications (Verified in Library):**
  - `[Gemology] Gills\Jewelry_Gem_Cutting_And_Metalcraft_William_T_Baxter_&_Henry_C_Dake_1942.pdf` (Revised Ed., 307 pp; faceting angles & critical-angle optical return).
  - `[Gemology] From Other websites\gemguide.com\GemGuide News Archive\2017GG-SeptOctLapidary.pdf` (7 pp; practical lapidary windowing vs. pavilion angle).
  - `[GIA] G&G\Issues after 1981+\1987 Issues\Fall\02 - An Update on Color in Gems. Part 1.pdf` (14 pp) & `[Gemology] Accredited Gemologists\OpticalAbsorptionand.pdf` (57 pp).
- **Required Datasets:** Benchmark RI & luster standards (Opal `1.45`, Quartz `1.544`, Beryl `1.577`, Topaz `1.619`, Corundum `1.766`, Zircon `1.95`, Diamond `2.417`, Moissanite `2.65`).
- **Inputs / Outputs:** Refractive Index `n` (and optional host medium `n₂`, e.g., air `1.000`, water `1.333`, methylene iodide `1.74`) → Critical Angle `θ_c`, Brewster Angle `θ_B`, Normal Fresnel Reflectance `R%`, Luster Class, and Minimum Window-Free Pavilion Angle guidance.
- **Scientific Limitations:** Normal-incidence Fresnel assumes isotropic unpolarized reflection; anisotropic gems have directional reflectance between `n_o` and `n_e`.
- **Feasibility / Complexity:** Very high / Low (natural direct enhancement to `CriticalAngleTool`!).
- **Relationship / Duplication:** Directly enriches existing `CriticalAngleTool` without creating a redundant tool.
- **Priority / Milestone:** **High — Implemented autonomously in `v0.9.0`** inside `CriticalAngleTool`!

### 1.3 USPAP/ASA-Aligned Structured Examination, Condition & Provenance Dossier
- **Description:** Multi-gemstone, multi-metal-component offline examination workspace separating Observed, Measured, Estimated, Reported, and Verified facts with structured component-level condition grading, damage/repair logs, user-supplied provenance, local media attachments, cost/value worksheet rollup, and printable PDF/JSON export.
- **Professional Purpose:** Eliminates scattered bench notes by unifying MineralAtlas laboratories into a single repeatable professional examination dossier.
- **Intended Users:** Gemologists, bench jewelers, estate/antique buyers, appraisal preparers.
- **Scientific Basis:** Structured gemological examination and appraisal documentation methodology.
- **Source Publications (Verified in Library):**
  - `[Gemology] From Other websites\appraisers.org\American Society of Appraisers JEWELRY APPRAISAL HANDBOOK.pdf` (8th Ed., 51 pp).
  - `[Gemology] Approach to Appraising Gems and Jewelry\LaShawn_Bauer_Appraisal_Guide.pdf` (1st Ed., 318 pp).
  - `[Gemology] From Other websites\Professional Appraisal Practice (USPAP) 2010-11.pdf` (424 pp).
  - `[Gemology] From Other websites\appraisers.org\sharpening_your_appraisal_tools.pdf` (3rd Ed., 7 pp).
- **Inputs / Outputs:** Multi-component stone/metal observations, linked inclusion plots, condition/damage/repair logs, provenance notes, photos → structured Trade Description, Examination Dossier, Cost Worksheet, Printable PDF & Offline JSON Backup.
- **Scientific Limitations:** Offline examination & preparation record only; NOT a USPAP-signed legal appraisal or official laboratory certificate.
- **Feasibility / Complexity:** High / High (core `v0.9.0` milestone).
- **Priority / Milestone:** **Critical — Core deliverable of `v0.9.0` (Build 40)**!

### 1.4 Hydrostatic Specific Gravity Water-Temperature & Heavy-Liquid Correction
- **Description:** Extends `GravityTool` with distilled-water density correction across ambient laboratory temperatures (`15 °C–30 °C`, Kell/Tanaka precision density table, `0.99910–0.99565 g/cm³`) and standard reference heavy-liquid density presets (Bromoform `2.89`, Methylene Iodide `3.32`, Clerici/Polytungstate non-toxic `2.85–3.10`, Salt Water `1.08` for amber/copal/plastic float-sink screening).
- **Professional Purpose:** Eliminates systematic hydrostatic SG bias on warm benchtops and clarifies safe heavy-liquid density benchmarks (with explicit toxicity warnings for bromoform/MI/Clerici).
- **Intended Users:** Gemologists, mineralogists, laboratory students.
- **Scientific Basis:** Archimedes buoyancy law with Kell (1975) water density curve `ρ_w(T)`.
- **Source Publications (Verified in Library):**
  - `[GIA] G&G\Issues after 1981+\1986 Issues\Fall\05 - Contributions to A History of Gemology - Specific Gravity - Origins and Development of the Hydrostatic Method.pdf` (10 pp).
  - `[Gemology] ISG\ISG Color Gem ID Lesson 15 - Specific Gravity.pdf` (4 pp).
  - `[Gemology] From Other websites\thegreatall.com\Specific Gravity Weight Metal Factors.pdf` (1 pp).
- **Inputs / Outputs:** Air weight, immersed weight, water temperature (`°C`) or custom liquid SG → temperature-corrected SG + verified mineral lookup.
- **Scientific Limitations:** Surface tension on wire baskets, trapped micro-bubbles, and porous stones (opal, turquoise, amber) still affect measured SG.
- **Feasibility / Complexity:** Very high / Low.
- **Relationship / Duplication:** Direct enhancement to existing `GravityTool` (zero duplication).
- **Priority / Milestone:** **High — Implemented autonomously in `v0.9.0`** inside `GravityTool`!

---

## Tier 2 — Scientific Reference Enhancements

### 2.1 Absolute Indentation Hardness (Knoop & Vickers) vs. Mohs Non-Linear Scale Reference
- **Description:** Enriches `MohsTool` with verified absolute Knoop (`kg/mm²`) / Rosiwal comparative hardness values showing why Mohs is strictly ordinal (e.g., Diamond ~`7,000–8,000` Knoop vs. Corundum ~`1,800–2,000` vs. Topaz ~`1,340` vs. Quartz ~`820`), explaining real-world abrasion durability and polishing resistance.
- **Source Publications (Verified in Library):** `[Gemology] From Other websites\gemguide.com\GemGuide News Archive\2019GG-JulyAugHardness10BR.pdf` (2 pp); Mineral Data Publishing sheets.
- **Scientific Limitations:** Indentation hardness varies with crystallographic direction (notably Kyanite `4.5–5` parallel vs. `6.5–7` perpendicular, and Diamond `(111)` vs. `(100)` faces).
- **Priority / Milestone:** **High — Implemented autonomously in `v0.9.0`** inside `MohsTool`!

### 2.2 Precious Metal Melting Points & Annealing Temperature Quick Reference
- **Description:** Cross-references exact pure-metal melting points (`Au 1064.18 °C`, `Ag 961.78 °C`, `Pt 1768.3 °C`, `Pd 1554.9 °C`, `Rh 1964 °C`, `Cu 1084.62 °C`, `Zn 419.53 °C`, `Ni 1455 °C`) alongside alloy liquidus/solidus ranges already in `precious_metals_lab.json`.
- **Source Publications (Verified in Library):** `[Gemology] From Other websites\thegreatall.com\Metal Melting Points.pdf` (1 pp); `[Gemology] Gills\The_Goldsmiths_Handbook_George_Edward_Gee_1881.pdf` (342 pp).
- **Priority / Milestone:** **Medium — Already supported in `PreciousMetalsLab` alloy cards; cross-linked in `v0.9.0` Workbench**.

---

## Tier 3 — Improvements to Existing Tools

### 3.1 Melee Diamond Sieve-Size (`#000`–`#24`) ↔ Millimeter ↔ Carat Reference inside `ParcelTool`
- **Description:** Adds standard international round-brilliant melee sieve-plate reference (`#000` = `0.70–0.80 mm` through `#24` = `4.10 mm`) directly inside `ParcelTool`, letting jewelers convert sieve number ↔ diameter (`mm`) ↔ estimated carat per stone ↔ total parcel carat weight seamlessly.
- **Source Publications (Verified in Library):** Carmona *Complete Guide to Estimating* (indexed in library), GIA Melee & Diamond Essentials, calibrated melee reference tables.
- **Scientific Limitations:** Sieve screening depends on exact plate hole standard (Indian vs. Belgian/Antwerp sieve tolerances ±`0.05 mm`) and cut depth.
- **Priority / Milestone:** **High — Implemented autonomously in `v0.9.0`** inside `ParcelTool`!

### 3.2 Direct Deep-Linking Across Workbench ↔ Identify, Plotter, Weight, Precious Metals & Design Atlas
- **Description:** Enables one-tap launches from any `v0.9.0` Examination Workbench dossier straight into `InclusionPlotter`, `Identify`, `Carats`, `PreciousMetalsLab`, `JewelryDesignAtlas`, and `PeriodAssistant`, returning/attaching saved inclusion plots directly to gemstone components!
- **Priority / Milestone:** **High — Implemented in `v0.9.0`**.

### 3.3 Offline JSON Backup & Restore for Workbench Dossiers & Saved Inclusion Plots
- **Description:** Safe local offline JSON export & import (via Android `CreateDocument` / `OpenDocument` — zero cloud, zero network permissions) so professional examination records and inclusion plots survive device migration.
- **Priority / Milestone:** **High — Implemented in `v0.9.5` Public Release Preparation**.

---

## Tier 4 — Specialized Advanced Tools (Recommended for Future Owner Review · `v1.1+`)

### 4.1 Optical Mineralogy Interference-Figure & Conoscopic Reference Atlas
- **Description:** Interactive reference explaining uniaxial vs. biaxial interference figures (optic axis, flash figure, isogyre curvature, `2V` angle estimation, gypsum/mica compensator sign determination).
- **Source Publications:** `[Gemology] Accredited Gemologists\OpticalAbsorptionand.pdf`; GIA/SSEF optical gemology manuals.
- **Complexity / Milestone:** Medium–High · Recommended for `v1.1+` (awaits owner approval).

### 4.2 Advanced Instrumental Spectroscopy Reference (Raman / FTIR / PL Peak Lookup)
- **Description:** Searchable peak table (`cm⁻¹` and `nm`) for common gemological Raman/FTIR/PL diagnostic features (e.g., diamond Type IaA/IaB/IIa/IIb IR bands `1282`/`1175`/`1344`/`2800 cm⁻¹`, emerald filler IR bands `2900–3080 cm⁻¹`, corundum `3309 cm⁻¹` OH series).
- **Source Publications:** Kiefert 2000/2001 SSEF Raman papers, Zaitsev 518 pp, Gaft et al. 2005 368 pp, *Modern Raman Spectroscopy* 225 pp.
- **Complexity / Milestone:** High · Recommended for `v1.1+` (awaits owner approval).

---

## Tier 5 — Experimental Concepts Requiring Additional Research (`v1.2+`)

### 5.1 Batch OCR Pipeline for the `60+` Scanned Image-Only Historical PDFs
- **Description:** Local offline Python OCR workflow (`tesseract` / layout-preserving PDF text-layer extraction) targeting the `60` detected image-only scanned PDFs (e.g., 19th-century goldsmithing/lapidary books and legacy G&G scans) with confidence auditing before scientific extraction.
- **Complexity / Milestone:** Medium (tooling-side research) · Recommended after `v1.0.0`.

---

## Tier 6 — Redundant or Unsuitable Features (Evaluated & Excluded)

1. **Automated Photographic Hallmark / Maker's-Mark Recognition & Comprehensive Hallmark Image Database:** Permanently excluded per owner Master Plan (high legal/false-attribution risk and out of scope; retained only as textual observed signature & purity-stamp recording in `v0.8.3` & `v0.9.0`).
2. **Crystal Healing / Metaphysical Guides:** Discovered in backup archive (`THE HEALING CRYSTAL FIRST AID MANUAL.pdf`, 326 pp) — explicitly classified as non-scientific and **excluded** from MineralAtlas scientific databases.
