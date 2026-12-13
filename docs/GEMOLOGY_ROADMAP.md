# Gemology development roadmap

[Active release schedule](../ROADMAP.md) · [Foundation atlas audit](GEM_PROPERTY_ATLAS.md)

## Approved core selections

1. Gem Property Atlas based on GIA Charts A and B
2. Advanced gemstone identification
3. Hue, Tone and Saturation Reference
4. Gemstone Weight Estimator
5. Cabochon Weight Estimator
6. Calibrated Size & Weight (Common Calibrated Sizes, Published Weight References & Compare Gemstones)
7. Reverse Weight Calculator
8. Specific Gravity Calculator
9. Birefringence
10. Critical Angle
11. Melee and Parcel Calculator
12. International Ring Size Converter
13. Gemological Glossary
14. Fancy Color Diamond Laboratory *(v0.7.0 — Build 25 checkpoint preserved)*
15. Pearl Laboratory *(v0.7.1 — active authorized milestone, Build 26)*

Gemology presents the Atlas first, followed by Identification, Dictionary, laboratories, and completed scientific resources. Jewelry houses the dedicated 6-category professional jewelry suite sharing one canonical set of engines and saved records. Discover retains Collection. The six primary destinations are Discover, Explore, Identify, Gemology, Jewelry and Tools (adaptive portrait NavigationBar + landscape/tablet NavigationRail).

## Reconciled milestone schedule (all previously approved commitments preserved — zero dropped scope)

| Version | Scope |
| --- | --- |
| 0.6.1 | Professional Calibrated Gemstone Reference & Interface Refinement *(preserved recoverable checkpoint — Build 24)* |
| 0.7.0 | **Fancy Color Diamond Laboratory** *(preserved recoverable checkpoint — Closed Beta, Build 25)* |
| 0.7.1 | **Pearl Laboratory** *(delivered & CI-verified Closed Beta — Build 26)* |
| 0.7.2 | **Laboratory Integration, Corrections, Scientific Refinement, Universal Tool Finder & Community Beta Infrastructure** *(delivered & verified — Closed & Community Beta, Build 27)* |
| 0.7.3 | **Jewelry History Atlas & Historical Diamond Cut Evolution** *(delivered & verified — Closed & Community Beta, Build 28)* |
| 0.7.4 | **Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer** *(delivered & verified — Closed & Community Beta, Build 29)* |
| 0.7.5 | **Gemstone Trade Color Terminology Atlas** *(delivered & verified — Closed & Community Beta, Build 30)* |
| 0.7.6 | **Comprehensive Gemstone Encyclopedia and Comparison** *(delivered & verified — Closed & Community Beta, Build 31; 91 gemstone profiles, 4-stone separation compare, Care Advisor & owner Ruby/Sapphire/Emerald checklists)* |
| 0.7.7 | **Treatments, Enhancement Codes, Natural, Synthetic and Simulants** *(delivered & verified — Closed & Community Beta, Build 32; 18 AGTA/CIBJO codes, Emerald Filler triage, 14 synthetic/simulant profiles & Separation Assistant)* |
| 0.7.8 | **Gemstone Origins and Optical Phenomena** *(delivered & verified — Closed & Community Beta, Build 33; 36 world deposits, 4 deposit comparisons, 14 optical phenomena diagrams & Power of Provenance checklist)* |
| 0.8.0 | **Absorption Spectrum Atlas, UV Fluorescence Atlas and Refractometer** *(delivered & verified — Closed & Community Beta, Build 34; 30 visible spectra w/ Prism/Diffraction Canvas, 32 LWUV/SWUV profiles & interactive 1.30–1.81 Refractometer)* |
| 0.8.1 | **Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types and Screening Expansion** *(delivered & verified — Closed & Community Beta, Build 35; D–Z scale, FL–I3 clarity, live trigonometric proportions cross-section, Types IaA–IIb & LGD screening workflow)* |
| 0.8.2 | **Colored Gemstone Clarity, Cutting Quality and Inclusion Plotting** *(delivered & verified — Closed & Community Beta, Build 36; GIA Type I/II/III clarity across 63 gemstones, face-up windowing/extinction/bulge cut evaluator & 100% clean-room Crown/Pavilion interactive inclusion plotter)* |
| 0.8.3 | **Precious Metals & Professional Jeweler's Laboratory** *(delivered & verified — Closed & Community Beta, Build 37; 60 validated calculators across 7 categories, 31-alloy metallurgy reference, 4 fineness systems & compact textual purity stamps; comprehensive hallmark image DBs intentionally excluded per owner Master Plan)* |
| 0.8.4 | **Jewelry Design, Styles, Settings & Manufacturing Atlas** *(delivered & verified — Closed & Community Beta, Build 38; 208 profiles across styles/settings/finishes/plating/chains/clasps/techniques/enameling, 10 zoomable anatomy diagrams, native bilingual 2011 owner PPTX deck & Professional Jewelry Description Builder foundation for v0.9.0)* |
| 0.8.5 | **Interactive Knowledge Maps Visual Graph Overhaul & Unified Gemstone & Diamond Inclusion Plotter** *(delivered & verified — Closed & Community Beta, Build 39; density-independent Radial & Tree Visual Graph + unified Diamond/Colored Stone/Custom inclusion plotter reusing 2,270 validated CutLibrary vectors / 392 verified C+P pairs, move/resize/rotate, freehand/line/curve, Undo/Redo, plot compare & offline PNG/SVG/PDF export)* |
| 0.9.0 | **Unified Professional Examination, Description, Condition & Provenance Workbench** *(delivered & verified — Closed & Community Beta, Build 40; multi-stone/multi-metal dossiers, condition/damage/repairs, provenance, attachments, cost worksheet, PDF/JSON export + library-discovered Optics/SG/Mohs/Sieve enhancements)* |
| 0.9.5 | **Public Release Preparation** *(delivered & verified — Build 41; automated Standard/Public dataset & routing integrity verification, Settings offline JSON backup/restore, zero-error lint audit; standalone licensing audit removed per owner Roadmap Correction)* |
| 1.0.0 | **Stable Release Candidate** *(delivered & verified — Build 42; Android-first baseline complete)* |
| 1.0.0-rc2 | **Master Enhancement Release Candidate** *(delivered & verified — Build 43; 6-Workspace Jewelry Architecture + Landscape Rail, 100% Tool-Specific Offline Help & 15 Verified Practical Examples, 5-Step Onboarding, Official Telegram & Voluntary Ko-fi Support, 14-Category / 107-Case In-App Testing Assistant)* |
| 1.0.0-rc3 | **English-Only Content & Interface Standardization** *(delivered & verified — Build 44; English-only UI & datasets, native `Periods of Vintage & Estate Jewelry` 10-section reference, removal of internal dev notices from user-facing screens & automated regression guardrails)* |
| 1.0.0-rc4 | **Birthstones, Anniversaries & Gemstone Traditions** *(delivered & verified — Build 45; 12 modern/traditional/regional birthstones, 31 wedding anniversaries w/ precious metals, 12 zodiac, 4 seasonal, 9 planetary/Navaratna, 7 days-of-week, 16 historical symbolism, 12 cultural traditions, interactive Birthstone/Anniversary/Gift Finders & full cross-linking; awaiting owner final acceptance before PR merges & external publication)* |

> **Resource Acquisition & Content Policy:** MineralAtlas primarily uses data mining, scientific factual extraction, independently authored summaries, normalized datasets, mathematical formulas, and original technical illustrations. Do not gate or delay scientific milestones behind a standalone licensing audit of factual records. Maintain source attribution, normal-workflow separation of restricted original materials from redistributable assets, and appropriate checks for directly reproduced third-party illustrations, copyrighted passages, and proprietary datasets.

Each deferred milestone requires explicit future owner approval. The six primary workspaces (**Discover**, **Explore**, **Identify**, **Gemology**, **Jewelry**, **Tools**) render via compact portrait `NavigationBar` and adaptive landscape `NavigationRail` (`screenWidthDp >= 600`). See [JEWELRY_WORKSPACE_ARCHITECTURE.md](JEWELRY_WORKSPACE_ARCHITECTURE.md), [HELP_SYSTEM_ARCHITECTURE.md](HELP_SYSTEM_ARCHITECTURE.md), [JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md](JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md), [UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md](UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md), and [JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md](JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md).

## Removed from product scope

Standalone Pleochroism Atlas, Virtual Polariscope, Virtual Dichroscope, Standalone Inclusion Reference Atlas, Generic Interactive HSL Color Picker, Gemological Instrument Guide and Educational Quizzes. *(Note: the earlier exclusion of a separate Diamond Inclusion Plotter was explicitly superseded by the owner's Physical Device Feedback & Corrective Enhancement addendum, delivering one unified **Gemstone & Diamond Inclusion Plotter** in `v0.8.5` Build 39.)* Scientific observations such as pleochroism and inclusions remain valid reference and identification evidence.
