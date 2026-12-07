# MineralAtlas — Scientific & Mathematical Validation Report (`v1.0.0-rc2` Build 43)

## 1. Automated Verification Summary

Every mathematical formula, dataset integrity constraint, optical constant, and metallurgical equation in MineralAtlas is verified automatically on JVM and Python without mocks or fabricated results:

| Domain | Reference Standard / Formula | Automated Verification |
|---|---|---|
| **Mounted Gemstone & Cabochon Weight** | Carmona (GIA G&G 1998): `L × W × D × SG × k` (Oval `0.00210` → `8×6×3.8 mm` Corundum = `1.532 ct`; Round Cab `0.00270` → `10×10×5 mm` Quartz = `3.578 ct`) | `WeightEstimatorTest`, `HelpAndTestingRegistryTest` |
| **Hydrostatic Specific Gravity** | Archimedes + Kell (1975) water density `15–30 °C` (`0.9982 g/cm³` @ `20 °C`) | `ScientificEnhancementsTest`, `HelpAndTestingRegistryTest` |
| **Optics (Birefringence, Critical Angle, Fresnel, Brewster, Raman)** | `DR = |n_h − n_l|`; `θc = arcsin(n₂/n₁)` (Diamond `24.44°`, Corundum `34.49°`); `R₀ = ((n₁−n₂)/(n₁+n₂))²`; CODATA `hc = 1239.841984 eV·nm` (532 nm Diamond `1332 cm⁻¹` → `572.58 nm`) | `OpticsLabTest`, `ScientificEnhancementsTest`, `HelpAndTestingRegistryTest` |
| **Pearl Laboratory** | GIA 7 Value Factors (2011 + 2025 5-Tier Nacre), CIBJO `1 momme = 3.75 g`, `1 pearl grain = 0.25 ct`, `floor((457.2−12.0)/(7.5+0.4)) = 56` pearls | `PearlLabTest`, `HelpAndTestingRegistryTest` |
| **Precious Metals & 60 Jeweler's Calculators** | NIST `1 ozt = 31.1034768 g`, ISO 9202 / Zolotnik (96) / Loth (16), dilution `m(P₁/P₂ − 1)` (`10 g 18K→14K = +2.857 g`), Pappus ring volume, Ramanujan ellipse, ASTM B258 AWG/SWG, Faraday `F = 96485.33212 C/mol`, Markup vs. Gross Margin | `PreciousMetalsLabTest`, `HelpAndTestingRegistryTest` |
| **Stoichiometry & Unit Conversions** | IUPAC atomic weights (`Al2O3`, `Be3Al2Si6O18`), BigDecimal mass unit factors (`1 ct = 0.2 g`, `20 dwt = 1 ozt`) | `FormulaChemistryTest`, `GemCalculationsTest` |
| **Public JSON Datasets (11 files)** | Zero `NaN` / `Infinity` / corrupt records, valid UTF-8, valid schema, zero private/EPS leaks | `tools/science/test_public_release_readiness.py` |
| **Help & Testing Coverage** | `83 / 83` (100%) `FeatureRegistry` IDs mapped in `HelpRegistry` across `22` categories + `15` verified examples; `105` test cases across `14` categories | `HelpAndTestingRegistryTest`, `PublicReleaseReadinessTest` |

## 2. Explicit Scientific Guardrails Enforced

- Zero phone-screen RGB-to-trade-color assignment (`TradeColorEngine`).
- Zero invented composite numeric pearl grades (`PearlEngine`) or synthetic/period probability percentages (`TreatmentsSyntheticsEngine`, `JewelryPeriodIdEngine`).
- Zero hazardous electroplating chemical bath recipes (`PreciousMetalsEngine`).
- Zero photographic hallmark or maker's-mark authentication libraries.
- Mandatory practitioner disclaimers on exported Inclusion Plots and Examination Workbench PDFs.
