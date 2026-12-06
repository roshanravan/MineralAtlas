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

Gemology presents the Atlas first, followed by Identification, Fancy Color Diamond Laboratory, Pearl Laboratory, and completed resources under Color Reference, Weight and Dimensions, Optical Calculations, Professional Tools, and Gemological Glossary. A category appears when a usable feature is available. Discover retains Collection. The five primary destinations are Discover, Explore, Identify, Gemology and Tools.

## Reconciled milestone schedule (all previously approved commitments preserved — zero dropped scope)

| Version | Scope |
| --- | --- |
| 0.6.1 | Professional Calibrated Gemstone Reference & Interface Refinement *(preserved recoverable checkpoint — Build 24)* |
| 0.7.0 | **Fancy Color Diamond Laboratory** *(preserved recoverable checkpoint — Closed Beta, Build 25)* |
| 0.7.1 | **Pearl Laboratory** *(delivered & CI-verified Closed Beta — Build 26)* |
| 0.7.2 | **Laboratory Integration, Corrections, Scientific Refinement & Universal Tool Finder** *(centralized extensible `FeatureRegistry`, offline intent/synonym/typo-tolerant universal search across Discover/Gemology/Tools, cross-lab notebooks & Build 25–26 feedback polish)* |
| 0.7.3 | **Jewelry History Atlas & Historical Diamond Cut Evolution** *(Western periods/movements + 11 parallel global traditions from `jewelry-history-timeline` & verified sources, Mourning & Sentimental track, Important Houses foundation, integrated with `CutLibrary`)* |
| 0.7.4 | **Jewelry Period Identification Assistant & Interactive Knowledge Map Explorer** *(multi-period/composite evidence-based examination assistant with zero invented probability percentages + interactive Canvas graph & Tree/Outline explorer for owner's 12 Mermaid maps/timelines)* |
| 0.7.5 | **Gemstone Trade Color Terminology Atlas** *(Pigeon's Blood, Royal Blue, Cornflower Blue, Kashmir Blue, Paraíba, Mandarin, Padparadscha, Santa Maria, Jedi, Neon, Peacock; commercial vs. scientific vs. historical vs. lab criteria; strictly zero RGB assignment or origin inference)* |
| 0.7.6 | **Comprehensive Gemstone Encyclopedia and Comparison** *(preserved from prior `0.7.3`; incorporates owner's Ruby, Sapphire & Emerald field manuals)* |
| 0.7.7 | **Treatments, Enhancement Codes, Natural, Synthetic and Simulants** *(preserved from prior `0.7.4`; incorporates owner's Emerald Fillers & LGD screening guides)* |
| 0.7.8 | **Gemstone Origins and Optical Phenomena** *(preserved from prior `0.7.5`; incorporates owner's `Power-of-Provenance` framework)* |
| 0.8.0 | **Absorption Spectrum Atlas, UV Fluorescence Atlas and Refractometer** *(preserved intact)* |
| 0.8.1 | **Diamond Color (D–Z), Clarity, Proportions, Cut Reference, Types and Screening Expansion** *(preserved intact; integrates owner's LGD Screening & Grading Shift guides)* |
| 0.8.2 | **Colored Gemstone Clarity, Cutting Quality and Inclusion Plotting** *(preserved intact)* |
| 0.8.3 | **Precious Metal Laboratory, Hallmark & Maker's Mark Atlas and Scientific Unit Converter** *(consolidates prior `0.8.3` Precious Metal Calculator + Hallmark/Maker's Mark Atlas + Precious Metal Laboratory without duplication)* |
| 0.8.4 | **Jewelry Settings, Construction & Manufacturing Atlas & Expanded Important Jewelry Houses** *(consolidates Settings Atlas + Construction/Manufacturing Atlas + expanded maker/house directory)* |
| 0.9.0 | **Unified Professional Gemological & Jewelry Examination Workbench** *(consolidates prior `0.9.0` Examination Workbench + Jewelry Description Builder + Jewelry Condition Assessment + Jewelry Provenance Research)* |
| 0.9.5 | **Public Release Preparation** *(licensing clearance, Standard/Public dataset verification, accessibility & performance audit)* |
| 1.0.0 | **Stable Public Release** *(Android-first baseline; post-`v1.0.0` KMP/CMP cross-platform phases unchanged)* |

Each deferred milestone requires explicit future owner approval. The five bottom navigation tabs (**Discover**, **Explore**, **Identify**, **Gemology**, **Tools**) are preserved without adding a sixth tab; Jewelry History and Knowledge Maps will enter via **Discover**, **Gemology**, and **Universal Tool Finder**. See [JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md](JEWELRY_KNOWLEDGE_EXPANSION_PLAN.md), [UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md](UNIVERSAL_TOOL_FINDER_ARCHITECTURE.md), and [JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md](JEWELRY_HISTORY_AND_KNOWLEDGE_MAPS_ARCHITECTURE.md).

## Removed from product scope

Standalone Pleochroism Atlas, Virtual Polariscope, Virtual Dichroscope, Standalone Inclusion Reference Atlas, Diamond Inclusion Plotter, Generic Interactive HSL Color Picker, Gemological Instrument Guide and Educational Quizzes. Scientific observations such as pleochroism and inclusions remain valid reference and identification evidence.
