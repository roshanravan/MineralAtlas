# Feature operating instructions

> MineralAtlas v1.0.0-rc4 (Build 45) is a Release Candidate. Features and calculations may change before official release.

These workflows are drawn from the checked-in offline Help registry. Where a screen was captured, the feature manifest identifies the observed page and result. Check edition-specific access in the [registered feature index](REGISTERED_FEATURE_INDEX.md).

## Chapters

- [Getting Started](#getting-started)
- [Navigation Workspaces](#navigation-workspaces)
- [Mineral Encyclopedia](#mineral-encyclopedia)
- [Identification Engine](#identification-engine)
- [Gemstone Encyclopedia](#gemstone-encyclopedia)
- [Jewelry Workspace](#jewelry-workspace)
- [Exports Backup](#exports-backup)
- [Settings Customization](#settings-customization)
- [Troubleshooting Faq](#troubleshooting-faq)
- [Diamond Labs](#diamond-labs)
- [Pearl Laboratory](#pearl-laboratory)
- [Weight Calibrated](#weight-calibrated)
- [Optical Tools](#optical-tools)
- [Treatments Synthetics](#treatments-synthetics)
- [Trade Color Terms](#trade-color-terms)
- [Jewelry History](#jewelry-history)
- [Knowledge Maps](#knowledge-maps)
- [Inclusion Plotter](#inclusion-plotter)
- [Examination Workbench](#examination-workbench)
- [Precious Metals](#precious-metals)
- [Manufacturing Plating](#manufacturing-plating)
- [Jewelry Design](#jewelry-design)

## Getting Started

<a id="guide-getting-started"></a>
### Getting Started with MineralAtlas

**Feature ID:** guide.getting_started

**Purpose and output:** Introduces the offline-first architecture, 6 workspaces, Universal Tool Finder, contextual help, and strict separation of observed, measured, and estimated scientific data.

**When to use:** When opening MineralAtlas for the first time or onboarding colleagues and beta testers.

**Units:** N/A

**Interpretation:** Every calculation labels whether it is an exact mathematical identity, empirical approximation, or theoretical physical model so you can document findings responsibly.

**Required inputs**

- None — browse freely offline

**Procedure**

1. Use the 6 primary workspaces (Discover, Explore, Identify, Gemology, Jewelry, Tools) to jump directly to your discipline.
2. Tap the Universal Tool Finder search bar to type natural-language queries like '8x6 oval sapphire', 'convert 18k to 14k', or 'How do I calculate specific gravity?'.
3. Tap the '?' Help icon in any toolbar to view tool-specific formulas, assumptions, limitations, and verified practical examples without losing your entered inputs.

**Assumptions**

- All databases and engines run locally with zero internet access or cloud accounts.

**Scientific limits**

- MineralAtlas is a scientific reference and practitioner workstation, not an automated laboratory certification system.

**Reference titles**

- MineralAtlas Scientific Architecture & Attribution Guide

**Related tools:** [help.center](REGISTERED_FEATURE_INDEX.md#help-center) · [tool.testing_assistant](REGISTERED_FEATURE_INDEX.md#tool-testing-assistant)

<a id="help-center"></a>
### MineralAtlas Offline Help Center & User Guide

**Feature ID:** help.center

**Purpose and output:** Centralizes every tool guide, scientific formula, practical example, assumption, limitation, and 'How do I ...?' walkthrough offline.

**When to use:** Whenever you want to learn a workflow, review formulas, or load a verified practical example.

**Units:** Free-text

**Interpretation:** Every entry maps directly to an implemented MineralAtlas feature.

**Required inputs**

- Optional natural-language search query or category selection

**Procedure**

1. Type a question (e.g., 'How do I calculate specific gravity?') or pick any of the 22 categories.
2. Tap any guide to inspect steps, formulas, limitations, and verified examples.
3. Tap 'Open Tool' inside a guide to launch the tool directly.

**Assumptions**

- 100% offline — zero web views or network calls.

**Scientific limits**

- Help content is educational and procedural; always consult primary peer-reviewed literature for formal laboratory disputes.

**Reference titles**

- MineralAtlas User Guide & Scientific Validation Report

**Related tools:** [tool.testing_assistant](REGISTERED_FEATURE_INDEX.md#tool-testing-assistant) · [beta.feedback](REGISTERED_FEATURE_INDEX.md#beta-feedback)

## Navigation Workspaces

<a id="guide-navigation"></a>
### 6-Workspace Navigation, Pinning & Landscape Rail

**Feature ID:** guide.navigation

**Purpose and output:** Explains the 6 primary workspaces, per-workspace pinned tool bars, landscape NavigationRail adaptation, and shared canonical tool architecture.

**When to use:** When customizing pinned tools or switching between gemological and bench-jewelry workflows.

**Units:** N/A

**Interpretation:** Changes saved in one workspace (e.g., an Examination Dossier or Saved Plot) appear immediately everywhere else.

**Required inputs**

- Optional pin selections per workspace

**Procedure**

1. Portrait phones show a compact 6-tab bottom NavigationBar; tablets and landscape phones automatically switch to a left-hand NavigationRail.
2. Pin your most-used tools separately in Gemology, Jewelry, and Tools using the Customize Pins control.
3. Tools accessible from both Gemology and Jewelry (such as Examination Workbench or Ring Size) share the exact same underlying engine and saved records.

**Assumptions**

- Single source of truth per feature prevents duplicate databases or inconsistent formulas.

**Scientific limits**

- Navigation state resets cleanly when backing out of sub-screens.

**Reference titles**

- MineralAtlas Jewelry Workspace Architecture

<a id="workspace-discover"></a>
### Discover Workspace

**Feature ID:** workspace.discover

**Purpose and output:** Surfaces Universal Tool Finder, your saved Collection/Favorites, recently viewed minerals, Jewelry History, Knowledge Maps, and quick workspace jumps.

**When to use:** At the start of a session to search across all tools, minerals, gemstones, dictionary entries, and help guides.

**Units:** Free-text or natural language

**Interpretation:** Quick cards launch directly into canonical MineralAtlas laboratories and references.

**Required inputs**

- Optional search query

**Procedure**

1. Tap the Universal Tool Finder bar at the top to search tools, minerals, gemstones, trade terms, or 'How do I ...?' help guides.
2. Open Collection to review your favorited minerals and comparisons.

**Assumptions**

- Recent and favorite lists stay strictly local on your device.

**Scientific limits**

- Some extended reference catalogs depend on the installed edition.

**Reference titles**

- MineralAtlas Offline Architecture

**Related tools:** [help.center](REGISTERED_FEATURE_INDEX.md#help-center)

<a id="workspace-tools"></a>
### Tools Workspace

**Feature ID:** workspace.tools

**Purpose and output:** Lists every MineralAtlas tool grouped into Specialized Laboratories, Weight & Dimensions, Scientific Calculators, Identification & Analysis, and Scientific References.

**When to use:** When you want a full alphabetical/grouped catalog of every calculator and reference utility.

**Units:** Varies by tool

**Interpretation:** Every entry launches the canonical tool screen with toolbar contextual help ('?').

**Required inputs**

- Select any tool or search with Universal Tool Finder

**Procedure**

1. Use the top search bar or scroll grouped categories.
2. Customize your Tools pinned shortcuts independently from Gemology and Jewelry pins.

**Assumptions**

- All calculators work offline with deterministic local precision.

**Scientific limits**

- Check each calculator's '?' help sheet for exact formula assumptions.

**Reference titles**

- MineralAtlas Feature Registry

**Related tools:** [help.center](REGISTERED_FEATURE_INDEX.md#help-center)

## Mineral Encyclopedia

<a id="workspace-explore"></a>
### Explore Workspace (Mineral Encyclopedia)

**Feature ID:** workspace.explore

**Purpose and output:** Provides alphabetical, crystallographic, chemical, and property-filtered exploration of mineral species and varieties with detailed scientific profiles.

**When to use:** When looking up a mineral's formula, crystal system, cleavage, Mohs hardness, density, optical data, or varieties.

**Units:** Mohs 1–10, g/cm³, crystal systems

**Interpretation:** Sourced fields display attribution chips where available; unverified values are never fabricated.

**Required inputs**

- Optional mineral name or property filter

**Procedure**

1. Search by mineral name or filter by crystal system, luster, or hardness.
2. Tap any mineral to open its full scientific profile, varieties, chemical formula link, and comparison action.
3. Switch between List and Grid layouts in Settings → Explore layout.

**Assumptions**

- All mineral profiles operate completely offline using locally indexed catalogs.

**Scientific limits**

- Natural mineral properties span ranges due to solid-solution substitution and trace impurities.

**Reference titles**

- IMA CNMNC
- Pocket Minerals Legacy Catalog (2009–2026)

**Related tools:** [calc.compare_minerals](REGISTERED_FEATURE_INDEX.md#calc-compare-minerals) · [calc.formula](REGISTERED_FEATURE_INDEX.md#calc-formula) · [ref.crystals](REGISTERED_FEATURE_INDEX.md#ref-crystals)

<a id="calc-formula"></a>
### Molar Mass Calculator

**Feature ID:** calc.formula

**Purpose and output:** Parses standard chemical formulas (including nested parentheses and hydrates like Be3Al2Si6O18 or CuAl6(PO4)4(OH)8·4H2O) to compute g/mol and weight % by element.

**When to use:** When studying mineral stoichiometry, end-member compositions, or verifying chemistry from a mineral profile.

**Units:** IUPAC atomic weights → g/mol & wt%

**Interpretation:** Stoichiometric end-member calculations do not account for unmodeled trace chromophores (e.g., 0.5% Cr in ruby) unless explicitly written.

**Formula:** M = Σ (n_i × A_r,i); wt%_i = (n_i × A_r,i / M) × 100%

**Precision:** Standard IUPAC atomic weight precision.

**Required inputs**

- Chemical formula string (e.g., Al2O3, Be3Al2Si6O18)

**Procedure**

1. Type a chemical formula or launch directly from any Mineral Profile.
2. Inspect total molar mass and per-element weight percentage breakdown.

**Variables**

- n_i = stoichiometric count of element i
- A_r,i = standard atomic weight (g/mol)

**Assumptions**

- Uses standard IUPAC atomic weights for all 118 elements.

**Scientific limits**

- Variable solid-solution notation like (Mg,Fe)2SiO4 must be entered with explicit ratios (e.g., Mg1.8Fe0.2SiO4) for exact mass.

**Reference titles**

- IUPAC Commission on Isotopic Abundances and Atomic Weights

**Related tools:** [ref.periodic_table](REGISTERED_FEATURE_INDEX.md#ref-periodic-table)

<a id="calc-compare-minerals"></a>
### Mineral Comparison

**Feature ID:** calc.compare_minerals

**Purpose and output:** Builds a side-by-side matrix of up to 4 selected mineral profiles for rapid property contrast.

**When to use:** When contrasting look-alike minerals or polymorphs (e.g., Calcite vs. Aragonite, Kyanite vs. Sillimanite).

**Units:** Formula, Mohs, SG, RI, crystal system

**Interpretation:** Empty cells mean data is unreported in the local record—not zero.

**Required inputs**

- 2 to 4 mineral profiles

**Procedure**

1. Add minerals from Explore, Mineral Profiles, or inside this tool.
2. Scan aligned rows to spot separating properties.

**Assumptions**

- Uses verified local mineral catalog records.

**Scientific limits**

- For gemstone-specific separation with look-alike presets, also see Side-by-Side Gemstone Comparison.

**Reference titles**

- MineralAtlas Mineral Catalog

**Related tools:** [ref.gemstone_comparison](REGISTERED_FEATURE_INDEX.md#ref-gemstone-comparison)

<a id="ref-dictionary"></a>
### Gem & Mineral Dictionary

**Feature ID:** ref.dictionary

**Purpose and output:** Searches curated scientific definitions, misnomer warnings (e.g., 'Herkimer diamond', 'Brazilian emerald'), jewelry anatomy terms, and linked mineral entries offline.

**When to use:** Whenever you encounter an unfamiliar gemological, crystallographic, or jewelry construction term.

**Units:** Offline full-text search

**Interpretation:** Misnomer entries clearly flag non-compliant trade names discouraged by CIBJO and FTC guidelines.

**Required inputs**

- Term or keyword search

**Procedure**

1. Enter a term or browse by category/bookmark.
2. Tap linked mineral or tool references inside any entry.

**Assumptions**

- 100% offline indexed dictionary.

**Scientific limits**

- Dictionary coverage varies with installed reference catalogs.

**Reference titles**

- Manutchehr-Danai (2009)
- Shipley
- CIBJO Terminology
- MineralAtlas Originals

**Related tools:** [ref.optics](REGISTERED_FEATURE_INDEX.md#ref-optics) · [atlas.jewelry_anatomy](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-anatomy)

<a id="ref-mohs"></a>
### Mohs & Knoop Hardness Scale

**Feature ID:** ref.mohs

**Purpose and output:** Links the 10 Mohs standards (Talc 1 to Diamond 10) with Knoop absolute hardness (kg/mm²) demonstrating the nonlinear jump between Corundum (9) and Diamond (10).

**When to use:** When explaining durability and why Mohs 10 is vastly harder than Mohs 9 in absolute indentation resistance.

**Units:** Mohs 1–10 · Knoop HK (kg/mm²)

**Interpretation:** Mohs is an ordinal scratch scale, NOT linear: Corundum (9) is ~1800–2000 HK while Diamond (10) is ~7000–8000 HK.

**Required inputs**

- Tap any Mohs step (1–10)

**Procedure**

1. Tap any standard mineral row (1–10) to inspect its Knoop hardness and linked mineral profile.

**Assumptions**

- Scratch hardness varies by crystallographic direction (e.g., Kyanite 4.5–5 parallel to length, 6.5–7 across).

**Scientific limits**

- Hardness (scratch resistance) does not equal toughness (fracture/cleavage resistance).

**Reference titles**

- Mohs (1812)
- Knoop Micro-Indentation Standards

**Related tools:** [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia) · [identify.mineralogy](REGISTERED_FEATURE_INDEX.md#identify-mineralogy)

<a id="ref-periodic-table"></a>
### Periodic Table of Elements

**Feature ID:** ref.periodic_table

**Purpose and output:** Displays the full 118-element periodic table and lists local minerals containing any selected element.

**When to use:** When checking transition-metal chromophores (Cr, Fe, Cu, V, Mn, Ti) or precious-metal atomic data (Au, Ag, Pt, Pd, Rh).

**Units:** Atomic number Z, atomic weight (g/mol)

**Interpretation:** Essential elements define the mineral species; trace chromophores (e.g., Cr³⁺ in emerald/ruby) create color without changing the base formula.

**Required inputs**

- Tap any element symbol

**Procedure**

1. Browse or search elements by symbol or name.
2. Tap an element to view atomic data and minerals containing it.

**Assumptions**

- Uses IUPAC standard atomic weights.

**Scientific limits**

- Trace-element color effects depend on valence state and crystal-field coordination.

**Reference titles**

- IUPAC Periodic Table of Elements

**Related tools:** [calc.formula](REGISTERED_FEATURE_INDEX.md#calc-formula) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals)

<a id="ref-crystals"></a>
### Crystal Systems

**Feature ID:** ref.crystals

**Purpose and output:** Summarizes Isometric/Cubic, Tetragonal, Hexagonal, Trigonal, Orthorhombic, Monoclinic, and Triclinic symmetry and links optical isotropy/anisotropy.

**When to use:** When connecting crystal symmetry to optical character (Isometric = isotropic; Hexagonal/Trigonal/Tetragonal = uniaxial; Orthorhombic/Monoclinic/Triclinic = biaxial).

**Units:** Axes (a, b, c) & interaxial angles (α, β, γ)

**Interpretation:** Crystal symmetry directly predicts optical character on a polariscope and refractometer.

**Required inputs**

- Select any of the 7 crystal systems

**Procedure**

1. Tap a crystal system to compare axial rules, optical behavior, and mineral specimens.

**Assumptions**

- Follows standard 7-system crystallographic convention separating Trigonal and Hexagonal.

**Scientific limits**

- Anomalous double refraction (strain) can appear in isometric stones like diamond or garnet.

**Reference titles**

- Klein & Dutrow — Manual of Mineral Science

**Related tools:** [identify.mineralogy](REGISTERED_FEATURE_INDEX.md#identify-mineralogy) · [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer)

## Identification Engine

<a id="workspace-identify"></a>
### Identify Workspace (Diagnostic Identification Engine)

**Feature ID:** workspace.identify

**Purpose and output:** Runs Quick, Gemology, and Mineralogy diagnostic modes matching color, RI, birefringence, optic character, SG, Mohs hardness, luster, fluorescence, and pleochroism.

**When to use:** When identifying an unknown loose or mounted stone from bench instrument readings.

**Units:** RI (1.30–2.70), DR, SG (g/cm³), Mohs (1–10)

**Interpretation:** Higher-ranked matches satisfy more entered criteria within instrument tolerance. Never treat a visual-only match as conclusive without optical/physical verification.

**Required inputs**

- At least one observed or measured property (e.g., Color, RI, or SG)

**Optional inputs**

- Birefringence, Optic Character, Pleochroism, UV Fluorescence, Cleavage, Streak, Hardness

**Procedure**

1. Select Quick, Gemology, or Mineralogy mode at the top.
2. Enter your highest-confidence instrument measurements first (RI and SG narrow candidates fastest).
3. Toggle Strict vs. Flexible matching if a reading sits near a range boundary.
4. Tap any candidate to inspect its profile or compare side by side.

**Assumptions**

- Entered RI and SG readings assume properly calibrated instruments and clean stones.

**Scientific limits**

- Synthetics, treated stones, and simulants often share RI/SG with natural counterparts and require microscopy or advanced spectroscopy.

**Reference titles**

- GIA Gem Identification Lab Manual
- GIA Gem Property Charts A & B

**Related tools:** [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology) · [calc.specific_gravity](REGISTERED_FEATURE_INDEX.md#calc-specific-gravity) · [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer)

<a id="identify-gemology"></a>
### Gemstone Identification (Gemology Mode)

**Feature ID:** identify.gemology

**Purpose and output:** Filters candidate gemstones using Color, Transparency, Luster, RI, DR, Optic Character, Pleochroism, SG, Hardness, UV Fluorescence, and Inclusions.

**When to use:** When identifying a faceted or cabochon gemstone at the bench.

**Units:** RI, DR, SG, Mohs, visual descriptors

**Interpretation:** Matches show exactly which entered criteria align and which fall outside reported ranges.

**Required inputs**

- One or more diagnostic observations

**Procedure**

1. Enter measured RI and/or SG first.
2. Refine with optic character, pleochroism, and UV reaction.
3. Compare top candidates side by side.

**Assumptions**

- Gemstone database ranges cover typical natural specimens.

**Scientific limits**

- Always confirm suspected synthetics or treated stones via microscopy/spectroscopy.

**Reference titles**

- GIA Gem Identification Lab Manual

**Related tools:** [identify.quick](REGISTERED_FEATURE_INDEX.md#identify-quick) · [identify.mineralogy](REGISTERED_FEATURE_INDEX.md#identify-mineralogy) · [calc.ri_lookup](REGISTERED_FEATURE_INDEX.md#calc-ri-lookup)

<a id="identify-quick"></a>
### Quick Identification

**Feature ID:** identify.quick

**Purpose and output:** Reduces input fields to rapid high-signal properties for quick triage.

**When to use:** For fast initial screening before switching to full Gemology or Mineralogy mode.

**Units:** Color, luster, Mohs, RI/SG

**Interpretation:** Triage shortlist only—never conclusive by color alone.

**Required inputs**

- Core visual/physical clues

**Procedure**

1. Enter 2–3 quick clues.
2. Switch to Gemology or Mineralogy mode if many candidates remain.

**Assumptions**

- Prioritizes common gem and mineral species.

**Scientific limits**

- Color alone matches dozens of unrelated species.

**Reference titles**

- MineralAtlas Diagnostic Engine

**Related tools:** [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology) · [identify.mineralogy](REGISTERED_FEATURE_INDEX.md#identify-mineralogy)

<a id="identify-mineralogy"></a>
### Mineral Identification (Mineralogy Mode)

**Feature ID:** identify.mineralogy

**Purpose and output:** Tailors diagnostic inputs for rough mineral specimens rather than fashioned gemstones.

**When to use:** When examining rough crystals, matrix specimens, or ore minerals.

**Units:** Mohs, g/cm³, crystallographic habit

**Interpretation:** Never perform destructive scratch or streak tests on cut gemstones or fine display crystals.

**Required inputs**

- Physical specimen traits (streak, cleavage, habit, hardness, luster, SG)

**Procedure**

1. Record luster, streak, cleavage/fracture, and Mohs hardness.
2. Review matching mineral profiles and crystallographic data.

**Assumptions**

- Assumes fresh unweathered crystal surfaces.

**Scientific limits**

- Massive, altered, or microcrystalline aggregates may require XRD or Raman confirmation.

**Reference titles**

- Dana's Manual of Mineralogy
- IMA CNMNC

**Related tools:** [ref.mohs](REGISTERED_FEATURE_INDEX.md#ref-mohs) · [ref.crystals](REGISTERED_FEATURE_INDEX.md#ref-crystals)

## Gemstone Encyclopedia

<a id="workspace-gemology"></a>
### Gemology Workspace

**Feature ID:** workspace.gemology

**Purpose and output:** Brings together Gem Property Atlas, Gemstone Identification, Dictionary, Diamond & Fancy Diamond Labs, Pearl Lab, Optics/Spectra/UV/Refractometer Lab, Gemstone Encyclopedia, Treatments/Synthetics, Origins/Phenomena, Trade Color Terms, Colored Stone Clarity, Inclusion Plotter, and Examination Workbench.

**When to use:** For gemological examination, grading reference, optical testing, and stone identification workflows.

**Units:** Varies by laboratory

**Interpretation:** All tools linked from Gemology and Jewelry share one canonical implementation and one set of saved local records.

**Required inputs**

- Select any laboratory or customize pinned tools

**Procedure**

1. Pin your top gemology labs at the top of the screen.
2. Open Gem & Mineral Dictionary or Gemstone Identification near the top for instant lookups.
3. Switch to the Jewelry tab for precious metals, 60 jeweler's calculators, settings, chains, clasps, and history.

**Assumptions**

- The 91-gemstone Encyclopedia is available in all editions; extended property tables appear where installed.

**Scientific limits**

- Reference laboratories complement—and never replace—physical gemological instrumentation.

**Reference titles**

- GIA
- CIBJO
- LMHC
- SSEF

**Related tools:** [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia) · [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter)

<a id="ref-gem-atlas"></a>
### Gem Property Atlas (GIA Charts A & B)

**Feature ID:** ref.gem_atlas

**Purpose and output:** Displays sortable, filterable optical and physical constants from GIA Charts A & B with one-tap transfer to Identification.

**When to use:** When consulting classic GIA Chart A/B constants alongside bench measurements.

**Units:** RI, DR, SG, Mohs

**Interpretation:** Where extended charts are not installed, use the 91-gemstone Encyclopedia for complete offline optical and physical constants.

**Required inputs**

- Search query or numeric RI/SG/DR filter

**Procedure**

1. Filter by name or numeric property range.
2. Tap any row to transfer measurements directly to Identification.

**Assumptions**

- Offline reference table stored locally on device.

**Scientific limits**

- Chart constants represent reference ranges, not absolute bounds for unusual chemistries.

**Reference titles**

- GIA Gem Property Charts A & B

**Related tools:** [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia) · [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology)

<a id="ref-origins-atlas"></a>
### Gemstone Origins & Provenance Atlas

**Feature ID:** ref.origins_atlas

**Purpose and output:** Contrasts major classic and modern deposits (Mogok, Kashmir, Muzo, Montepuez, Kafubu, Merelani, Nishapur, Golconda) by host geology, trace chemistry, inclusions, and origin-determination limits.

**When to use:** When comparing locality features (e.g., Mogok vs. Mozambique ruby, Colombian vs. Zambian emerald) or auditing provenance documentation.

**Units:** Geological & trace-element descriptors

**Interpretation:** Geographic origin is an expert laboratory opinion based on overlapping geological populations—never absolute proof without mine-to-market chain of custody.

**Required inputs**

- Search/filter by deposit, gemstone, or compare two localities

**Procedure**

1. Browse or search 36 deposits.
2. Use Origin Comparison to contrast two localities side by side.
3. Open Provenance Audit to check supporting documentation integrity.

**Assumptions**

- Host geology (marble vs. basalt vs. schist) drives inclusion and trace-element trends.

**Scientific limits**

- Gondwana-belt deposits (Madagascar, Sri Lanka, East Africa) frequently overlap analytically.

**Reference titles**

- Farshid Roshanravan — Power of Provenance
- GIA & SSEF Origin Studies

**Related tools:** [ref.optical_phenomena](REGISTERED_FEATURE_INDEX.md#ref-optical-phenomena) · [ref.trade_color_terms](REGISTERED_FEATURE_INDEX.md#ref-trade-color-terms) · [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench)

<a id="ref-gemstone-encyclopedia"></a>
### Gemstone Encyclopedia & Care Advisor

**Feature ID:** ref.gemstone_encyclopedia

**Purpose and output:** Provides comprehensive gemological profiles (RI, DR, SG, Mohs, toughness, cleavage, treatments, look-alikes, ultrasonic/steam/heat safety) completely offline in all editions.

**When to use:** For fast daily gemological reference, bench cleaning safety checks, and look-alike screening.

**Units:** RI, DR, SG, Mohs

**Interpretation:** Toughness and cleavage matter as much as Mohs hardness—topaz (Mohs 8) has perfect basal cleavage and fractures easily on impact.

**Required inputs**

- Search query or RI/SG/color/durability filter

**Procedure**

1. Search by gemstone or filter by RI, SG, color, or care safety.
2. Tap Care Advisor to check ultrasonic, steam, and torch-heat safety before bench work.

**Assumptions**

- Bench care rules assume potentially treated stones unless proven untreated.

**Scientific limits**

- Always inspect stones under magnification for fractures before any cleaning or setting work.

**Reference titles**

- GIA Gem Encyclopedia
- Farshid Roshanravan Ruby/Sapphire/Emerald Field Guides

**Related tools:** [ref.gemstone_comparison](REGISTERED_FEATURE_INDEX.md#ref-gemstone-comparison) · [lab.treatments_synthetics](REGISTERED_FEATURE_INDEX.md#lab-treatments-synthetics) · [ref.trade_color_terms](REGISTERED_FEATURE_INDEX.md#ref-trade-color-terms)

<a id="ref-gemstone-comparison"></a>
### Side-by-Side Gemstone Comparison

**Feature ID:** ref.gemstone_comparison

**Purpose and output:** Highlights the fastest non-destructive separating tests between look-alike species (e.g., Ruby vs. Red Spinel, Emerald vs. Tsavorite, Jadeite vs. Nephrite, Diamond vs. Moissanite).

**When to use:** When planning the fastest bench test sequence to separate look-alikes.

**Units:** RI, DR, SG, Optic Character, Mohs

**Interpretation:** Separators highlight non-overlapping RI, SG, or SR/DR differences first.

**Required inputs**

- 2 to 4 gemstones or a curated look-alike preset

**Procedure**

1. Pick a look-alike preset or choose up to 4 gemstones.
2. Read the automated Diagnostic Separators callout at the top.

**Assumptions**

- Compares standard species reference ranges.

**Scientific limits**

- Overlapping ranges require inclusions, spectra, or advanced lab testing.

**Reference titles**

- GIA Look-Alike Separation Protocols

**Related tools:** [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia) · [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology)

<a id="lab-colored-stone-clarity"></a>
### Colored Stone Clarity Types (Type I / II / III)

**Feature ID:** lab.colored_stone_clarity

**Purpose and output:** Shows expected inclusion visibility (VVS, VS, SI, I) relative to each gem species' natural geological clarity type.

**When to use:** When grading colored stone clarity so you evaluate an emerald (Type III) fairly compared with an aquamarine (Type I).

**Units:** GIA Colored Stone Clarity Types I, II, III

**Interpretation:** A Type III emerald with minor eye-visible jardin can still hold a higher clarity grade than a Type I topaz with identical inclusions.

**Required inputs**

- Search gemstone name or filter by Type I / II / III

**Procedure**

1. Search a gemstone (e.g., Emerald, Ruby, Aquamarine).
2. Review its Clarity Type and eye-clean expectations at VVS through I.

**Assumptions**

- Colored stone clarity is evaluated face-up with the unaided eye at ~10 inches before 10× confirmation, unlike diamond 10× clarity grading.

**Scientific limits**

- Eye-clean expectations vary with stone size and color saturation.

**Reference titles**

- GIA Colored Stone Grading System

**Related tools:** [lab.cutting_quality](REGISTERED_FEATURE_INDEX.md#lab-cutting-quality) · [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia)

<a id="lab-cutting-quality"></a>
### Colored Stone Cutting Quality Evaluator

**Feature ID:** lab.cutting_quality

**Purpose and output:** Simulates face-up light return, windowing, extinction, and native-cut weight retention trade-offs visually.

**When to use:** When assessing colored stone cut quality or explaining why native-cut sapphires retain weight at the expense of optical brilliance.

**Units:** % face-up area, descriptive quality tiers

**Interpretation:** Windowing leaks background color straight through the stone; extinction creates dark dead zones; balanced brilliance maximizes vivid color return.

**Required inputs**

- Estimated windowing %, extinction %, pavilion bulge, symmetry & polish observations

**Procedure**

1. Adjust windowing, extinction, and bulge controls to match your visual assessment.
2. Review the simulated face-up light return and cut-style summary.

**Assumptions**

- Evaluated face-up at normal viewing tilt (~15°–30°).

**Scientific limits**

- Visual educational model—not a photometric optical scan.

**Reference titles**

- GIA Colored Stone Cut Evaluation
- Wise — Secrets of the Gem Trade

**Related tools:** [lab.colored_stone_clarity](REGISTERED_FEATURE_INDEX.md#lab-colored-stone-clarity) · [calc.critical_angle](REGISTERED_FEATURE_INDEX.md#calc-critical-angle) · [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator)

## Jewelry Workspace

<a id="workspace-jewelry"></a>
### Jewelry Workspace

**Feature ID:** workspace.jewelry

**Purpose and output:** Organizes MineralAtlas's professional jewelry suite into 6 clear categories: Precious Metals & Metallurgy, Professional Jeweler's Calculators, Jewelry Design & Construction, Manufacturing & Surface Treatments, Jewelry History & Education, and Professional Jewelry Examination.

**When to use:** For bench-jeweler calculations, alloy/karat conversions, setting/chain/clasp/anatomy lookup, antique period assessment, and multi-component jewelry examination dossiers.

**Units:** g, ozt, dwt, mm, µm, A/dm², US/UK/EU/JP sizes

**Interpretation:** Zero duplicated engines: every Jewelry Workspace card opens the exact same canonical tool and saved records used elsewhere in MineralAtlas.

**Required inputs**

- Select any category card or pinned jewelry tool

**Procedure**

1. Use the pinned bar at the top to keep your daily bench calculators one tap away.
2. Browse the 6 structured jewelry categories to jump straight to the exact calculator or atlas section.
3. Open Professional Examination Workbench to combine metal, stone, setting, condition, and provenance observations into one dossier.

**Assumptions**

- Hallmark image databases and automated maker's-mark photo recognition are intentionally excluded for scientific integrity.

**Scientific limits**

- Purity stamps are nominal indicators only; always verify fineness via XRF, touchstone, or fire assay when valuation requires certainty.

**Reference titles**

- World Gold Council
- ASTM B258
- Faraday Electrochemistry
- US FTC Jewelry Guides

**Related tools:** [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [atlas.jewelry_styles](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-styles) · [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench)

<a id="calc-ring-size"></a>
### Ring Size Converter

**Feature ID:** calc.ring_size

**Purpose and output:** Maps standard international ring sizing scales seamlessly with exact millimeter inside diameter and circumference.

**When to use:** At the counter or bench when sizing rings for international clients or translating mandrel readings.

**Units:** US, UK, EU/ISO (mm circumference), JP/CN, mm diameter

**Interpretation:** Wide bands (> 5 mm) and comfort-fit interiors feel tighter or looser than narrow sizing gauges—verify with matching-width sizers.

**Formula:** Circumference (mm) = π × Inside Diameter (mm)

**Precision:** Millimeter diameter to 0.01 mm; international half/quarter size alignment.

**Required inputs**

- Any regional size or inside diameter/circumference in mm

**Procedure**

1. Select your input system and size.
2. Read equivalent international sizes and inside mm dimensions immediately.

**Variables**

- ID = inside diameter (mm)
- C = inside circumference (mm) ≈ EU/ISO size

**Assumptions**

- Uses ISO 8653 circumference standard (EU/ISO size = inside circumference in mm).

**Scientific limits**

- Commercial mandrel tolerances vary slightly by manufacturer; measure finished ring inside diameter with digital calipers when precision matters.

**Reference titles**

- ISO 8653 Jewellery Ring-Sizes Standard

**Related tools:** [lab.rings_settings](REGISTERED_FEATURE_INDEX.md#lab-rings-settings) · [calc.units](REGISTERED_FEATURE_INDEX.md#calc-units)

## Exports Backup

<a id="guide-exports-backup"></a>
### Exports, Sharing & Offline JSON Backup / Restore

**Feature ID:** guide.exports_backup

**Purpose and output:** Explains how MineralAtlas exports Examination Workbench dossiers, Saved Inclusion Plots, and Testing Assistant reports using Android FileProvider and native Share/OpenDocument.

**When to use:** When backing up local dossiers/plots before changing devices, printing a PDF report, or sharing a bug report.

**Units:** PNG, SVG, PDF, TXT, CSV, JSON

**Interpretation:** MineralAtlas never uploads files automatically. Exported files remain under your direct control.

**Required inputs**

- Saved dossiers, saved plots, or testing session results

**Procedure**

1. Open Settings → Offline Backup & Data Portability to export Dossiers or Inclusion Plots as local JSON files.
2. Use Restore Dossiers or Restore Plots to merge a previously saved JSON backup without deleting existing records.
3. Inside Inclusion Plotter, Examination Workbench, or Testing Assistant, use the Export/Share buttons to generate PDF, PNG, SVG, CSV, or TXT files via Android Share.

**Assumptions**

- Android FileProvider grants temporary read-only URI permission only to the receiving app you choose.

**Scientific limits**

- Uninstalling the app removes local internal storage; export JSON backups regularly if you store important working dossiers.

**Reference titles**

- MineralAtlas Privacy & Offline Architecture

**Related tools:** [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench) · [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter) · [tool.testing_assistant](REGISTERED_FEATURE_INDEX.md#tool-testing-assistant)

## Settings Customization

<a id="guide-settings-themes"></a>
### Settings, Themes, Help Toggles & Non-Destructive Reset

**Feature ID:** guide.settings_themes

**Purpose and output:** Controls visual theme, Material You dynamic colors (Android 12+), Explore list/grid layout, Guided Assistance, Contextual Tips, Practical Examples, What's New, Replay Introduction, and Reset First-Use Guidance.

**When to use:** When tailoring screen contrast for darkfield microscopy (AMOLED Dark) or adjusting inline tips.

**Units:** Boolean toggles & theme selection

**Interpretation:** Even if Guided Assistance is turned off, the toolbar '?' Contextual Help button remains available on every screen.

**Required inputs**

- User preference toggles

**Procedure**

1. Open the gear icon in the top bar of any workspace to open Settings.
2. Choose Light, Dark, AMOLED Black, or System theme.
3. Under Help & Guidance, toggle Guided Assistance, Contextual Tips, Practical Examples, or What's New anytime.
4. Tap 'Reset First-Use Guidance' to re-show first-use hints — this NEVER deletes favorites, pins, dossiers, plots, or testing records.

**Assumptions**

- Preferences are stored strictly locally in SharedPreferences.

**Scientific limits**

- AMOLED Dark mode reduces glare near microscopes and grading lamps, though mobile screens are never calibrated color-grading masters.

**Reference titles**

- MineralAtlas UX & Accessibility Specification

**Related tools:** [help.center](REGISTERED_FEATURE_INDEX.md#help-center)

## Troubleshooting Faq

<a id="guide-troubleshooting"></a>
### Troubleshooting, FAQ & Community Support

**Feature ID:** guide.troubleshooting

**Purpose and output:** Explains MineralAtlas's 100% offline architecture, why no internet permission exists, how to report scientific corrections, and how to use the In-App Testing Assistant.

**When to use:** When something behaves unexpectedly, an edition-gated dataset is absent, or you want to report a bug or scientific suggestion.

**Units:** N/A

**Interpretation:** Zero telemetry means MineralAtlas never knows when you encounter an issue unless you explicitly share a report.

**Required inputs**

- Optional bug/testing notes

**Procedure**

1. Check About → Scientific Database Information to verify your installed Edition and Build number.
2. Use Settings → Testing Assistant to log structured physical-device test cases and export TXT/CSV/JSON/PDF reports.
3. Join the official MineralAtlas Telegram Community (roshanravan.url.lol/mineralatlas) or email roshanravan@gmail.com to share feedback.

**Assumptions**

- External links open your device browser or email app only when you explicitly tap them.

**Scientific limits**

- Some extended archival datasets are available only in full scientific builds.

**Reference titles**

- MineralAtlas Closed Beta & Community Testing Guide

**Related tools:** [beta.feedback](REGISTERED_FEATURE_INDEX.md#beta-feedback) · [tool.testing_assistant](REGISTERED_FEATURE_INDEX.md#tool-testing-assistant) · [help.center](REGISTERED_FEATURE_INDEX.md#help-center)

<a id="tool-testing-assistant"></a>
### In-App Testing Assistant

**Feature ID:** tool.testing_assistant

**Purpose and output:** Provides 100+ structured physical-device test cases mapped to real MineralAtlas features, lets you launch tools directly, record Pass/Fail/Partially Working/N/A with notes and optional local screenshots, flags modified features for regression re-testing, and exports reports offline.

**When to use:** During physical-device acceptance testing, beta testing, or regression verification after installing a new build.

**Units:** Pass / Fail / Partially Working / Not Applicable / Not Tested

**Interpretation:** Cases flagged 'Retest Recommended' belong to features modified in a newer build than the build you previously tested.

**Required inputs**

- Tester status selection & optional observations/actual results

**Optional inputs**

- Optional local screenshot attachment & explicit opt-in device/build metadata

**Procedure**

1. Filter test cases by Category, Priority (P0/P1/P2), Status, New/Modified in current build, or Untested Remaining.
2. Tap 'Open Tool' on any test case to jump directly to the live screen and verify expected results.
3. Record Pass/Fail/Partially Working, enter actual results or notes, and optionally attach a local screenshot.
4. Export the complete report as Plain Text, CSV, JSON, or PDF—or copy a single failed-test bug report.

**Assumptions**

- All testing statuses, notes, and screenshots remain strictly local unless you explicitly tap Export/Share.

**Scientific limits**

- Testing exports NEVER include private Examination Workbench dossiers, client data, or unrelated local records.

**Reference titles**

- MineralAtlas Physical-Device Testing Guide & Master Checklist

**Related tools:** [beta.feedback](REGISTERED_FEATURE_INDEX.md#beta-feedback) · [help.center](REGISTERED_FEATURE_INDEX.md#help-center)

<a id="beta-feedback"></a>
### Beta Testing, Community & Feedback

**Feature ID:** beta.feedback

**Purpose and output:** Builds clean offline bug/scientific reports with non-sensitive build/device details, launches the In-App Testing Assistant, and provides one-tap links to the official Telegram Community and creator email.

**When to use:** When reporting a bug, proposing a scientific correction, or joining the MineralAtlas Telegram Community.

**Units:** Offline text report + copy / email / Telegram

**Interpretation:** Nothing is ever transmitted automatically; you review every character before sharing.

**Required inputs**

- Feedback category, affected module, summary & details

**Optional inputs**

- Authoritative scientific citation (GIA, CIBJO, IMA, peer-reviewed paper)

**Procedure**

1. Choose Bug, Scientific Inaccuracy, Usability, or Feature Suggestion.
2. Fill in exact inputs and expected vs. actual output.
3. Copy the report, compose an email to roshanravan@gmail.com, or join the Telegram Community.

**Assumptions**

- Zero analytics, telemetry, or background crash uploaders exist in MineralAtlas.

**Scientific limits**

- Include exact numeric inputs and edition/build info for fastest verification.

**Reference titles**

- MineralAtlas Closed Beta & Community Guidelines

**Related tools:** [tool.testing_assistant](REGISTERED_FEATURE_INDEX.md#tool-testing-assistant)

## Diamond Labs

<a id="lab-fancy-diamond"></a>
### Fancy Color Diamond Laboratory

**Feature ID:** lab.fancy_diamond

**Purpose and output:** Explores the GIA 27-hue colored diamond nomenclature space, valid intensity grades per hue, strict separation from Gemewizard shorthand, 13 defect-center causes of color, 6 diamond types (IaA–IIb), and 22 historic colored diamonds.

**When to use:** When analyzing fancy colored diamond nomenclature, understanding hue-grade boundaries (e.g., Fancy Vivid vs. Fancy Deep), or reviewing defect physics.

**Units:** GIA Fancy Grades (Faint to Fancy Vivid / Deep / Dark)

**Interpretation:** Screen swatches are illustrative educational cues only—never grade a real diamond by matching against a smartphone display.

**Required inputs**

- Dominant hue, optional modifying hue(s), and tone/saturation grade

**Procedure**

1. Select a hue on the 27-hue wheel or choose a special category (Brown, Gray, Black, White, Chameleon).
2. Build a valid GIA description or switch to Interpreter to parse Gemewizard shorthand separately.
3. Inspect Causes of Color, Diamond Types (IaA–IIb), and published GIA G&G studies.

**Assumptions**

- Hue-specific grade availability follows published GIA colored diamond grading system rules (King et al., G&G 1994–2008).

**Scientific limits**

- Natural vs. treated/synthetic origin of fancy color requires advanced spectroscopy (FTIR, UV-Vis-NIR, PL, DiamondView).

**Reference titles**

- King et al. (GIA G&G 1994, 1998, 2002, 2005, 2008)
- Breeding & Shigley (G&G 2009)

**Related tools:** [lab.fancy_diamond.builder](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-builder) · [lab.fancy_diamond.interpreter](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-interpreter) · [lab.diamond_grading](REGISTERED_FEATURE_INDEX.md#lab-diamond-grading)

<a id="lab-fancy-diamond-builder"></a>
### Fancy Diamond Description Builder

**Feature ID:** lab.fancy_diamond.builder

**Purpose and output:** Assembles grammatically valid GIA fancy color descriptions respecting hue-specific saturation consolidations and modifying-color rules.

**When to use:** When composing standardized colored diamond descriptions for study or examination notes.

**Units:** GIA Nomenclature

**Interpretation:** Confirms terminology syntax; actual grade assignment requires loose grading under standardized lighting against GIA masterstones.

**Required inputs**

- Primary hue & intensity grade

**Optional inputs**

- Modifying hue(s), distribution note, mounted range

**Procedure**

1. Choose the primary hue and allowed intensity grade.
2. Add optional modifying hues and review any low-saturation consolidation notes.
3. Copy or save the resulting description.

**Assumptions**

- Follows GIA colored diamond nomenclature grammar.

**Scientific limits**

- Mounted stones can only be given approximate color ranges, never official loose grades.

**Reference titles**

- GIA Colored Diamond Grading System (King et al., G&G 1994)

**Related tools:** [lab.fancy_diamond](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond) · [lab.fancy_diamond.interpreter](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-interpreter)

<a id="lab-fancy-diamond-interpreter"></a>
### GIA & Gemewizard Shorthand Interpreter

**Feature ID:** lab.fancy_diamond.interpreter

**Purpose and output:** Parses Gemewizard diamond shorthand codes and contrasts them against GIA terminology with explicit cross-system warnings.

**When to use:** When reading dealer lists or Gemewizard codes alongside GIA laboratory reports.

**Units:** Nomenclature strings (e.g., slpP, stpR, Fancy Intense Pink)

**Interpretation:** Gemewizard codes are commercial color-communication tools and are NOT interchangeable equivalents to GIA laboratory grades.

**Required inputs**

- Gemewizard shorthand code or GIA fancy color phrase

**Procedure**

1. Enter a shorthand code (e.g., slpP) or GIA description.
2. Review the parsed dominant hue, modifiers, and cross-system distinction warning.

**Assumptions**

- Strict separation between GIA and Gemewizard systems prevents commercial misrepresentation.

**Scientific limits**

- Commercial shorthand systems vary by vendor calibration and viewing geometry.

**Reference titles**

- GIA G&G Nomenclature Papers
- Gemewizard Public Shorthand Documentation

**Related tools:** [lab.fancy_diamond](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond) · [lab.fancy_diamond.builder](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-builder)

<a id="lab-fancy-diamond-compare"></a>
### Fancy Diamond Color Comparison

**Feature ID:** lab.fancy_diamond.compare

**Purpose and output:** Contrasts hue separation, modifier shifts, and grade-space differences between any two colored diamonds or historic presets (e.g., Hope vs. Blue Heart).

**When to use:** When studying why different hues occupy asymmetric tone/saturation volumes in GIA color space.

**Units:** Hue wheel degrees & GIA grade tiers

**Interpretation:** Illustrates conceptual hue/grade relationships rather than calibrated spectral colorimetry.

**Required inputs**

- Two fancy diamond profiles or presets

**Procedure**

1. Pick a published preset or customize Diamond A and Diamond B.
2. Compare hue angular separation and valid grade ceilings.

**Assumptions**

- Angular positions follow the conceptual 27-hue GIA circle.

**Scientific limits**

- Visual value and rarity do not scale linearly with hue angle.

**Reference titles**

- King et al. (GIA G&G 1994–2008)

**Related tools:** [lab.fancy_diamond](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond) · [lab.fancy_diamond.studies](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-studies)

<a id="lab-fancy-diamond-science"></a>
### Diamond Causes of Color, Types & Screening

**Feature ID:** lab.fancy_diamond.science

**Purpose and output:** Summarizes lattice defects (N3, C-center, boron, GR1, H3, 550 nm pink lamellae, 480 nm chameleon), FTIR/UV transparency of Types IaA–IIb, and treatment screening clues.

**When to use:** When reviewing why a diamond exhibits a given color and which screening referrals are required.

**Units:** nm, cm⁻¹, FTIR / PL defect notation

**Interpretation:** Type IIa or Type IIb status indicates low/absent nitrogen and mandates advanced laboratory testing to rule out HPHT treatment or lab-grown origin.

**Required inputs**

- Browse by defect center, color family, or diamond type

**Procedure**

1. Select a color cause or diamond type (IaA, IaB, IaAB, Ib, IIa, IIb).
2. Review spectral signatures and mandatory lab-referral triggers.

**Assumptions**

- Defect assignments follow peer-reviewed diamond physics literature.

**Scientific limits**

- Defect confirmation requires FTIR, PL, or UV-Vis-NIR spectroscopy, not visual inspection alone.

**Reference titles**

- Breeding & Shigley (G&G 2009)
- Shigley & Breeding (G&G 2013)

**Related tools:** [lab.lgd_screening](REGISTERED_FEATURE_INDEX.md#lab-lgd-screening) · [lab.spectroscopy_units](REGISTERED_FEATURE_INDEX.md#lab-spectroscopy-units)

<a id="lab-fancy-diamond-studies"></a>
### Historic Colored Diamonds & G&G Studies

**Feature ID:** lab.fancy_diamond.studies

**Purpose and output:** Presents documented GIA G&G statistical distributions (Blue, Pink, Yellow, Chameleon) and factual profiles of 22 landmark colored diamonds.

**When to use:** For educational benchmarking and historical context in appraisals or research.

**Units:** ct, GIA grade, publication year

**Interpretation:** Published G&G distributions reflect GIA-submitted populations from the cited periods, not total global production.

**Required inputs**

- Search or browse study/diamond cards

**Procedure**

1. Switch between G&G Study Statistics and Historic Diamonds.
2. Inspect carat weight, GIA grade, diamond type, and published notes.

**Assumptions**

- All statistics cite original G&G authors and years.

**Scientific limits**

- Historical weights and grades reflect published laboratory or archival records at the time cited.

**Reference titles**

- King et al. (G&G 1998, 2002, 2005)
- Hainschwang et al. (G&G 2005)

**Related tools:** [lab.fancy_diamond](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond) · [lab.fancy_diamond.compare](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-compare)

<a id="ref-cut-library"></a>
### Diamond Shapes & Cuts Archive

**Feature ID:** ref.cut_library

**Purpose and output:** Browses diamond cut styles, Crown/Pavilion vector diagrams (2,297 lossless diagrams in Private Edition), and lets you send any compatible cut straight into the Inclusion Plotter.

**When to use:** When identifying historic diamond cuts, checking table percentage visuals, or selecting a facet template for plotting.

**Units:** Table %, Crown/Pavilion views

**Interpretation:** 2,270 vector cuts (392 verified Crown+Pavilion pairs) are validated for plotting; 27 side/unclassified views are automatically excluded from plotting templates.

**Required inputs**

- Search by cut name (e.g., Old Mine, Asscher, Rose) or category

**Procedure**

1. Browse Common, Antique & Historic, or Specialty Cuts.
2. Open any cut drawing and tap 'Use as Plotting Template' to launch the Inclusion Plotter directly.

**Assumptions**

- Facet proportions in reference drawings represent canonical examples of each cutting style.

**Scientific limits**

- Antique hand-cut stones vary widely in facet symmetry and culet size.

**Reference titles**

- Historical Diamond Cutting Literature
- MineralAtlas Cut Manifest

**Related tools:** [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter) · [history.cut_evolution](REGISTERED_FEATURE_INDEX.md#history-cut-evolution) · [lab.diamond_proportions](REGISTERED_FEATURE_INDEX.md#lab-diamond-proportions)

<a id="lab-diamond-grading"></a>
### Diamond Color (D–Z) & Clarity Reference

**Feature ID:** lab.diamond_grading

**Purpose and output:** Provides offline reference for colorless-to-light-yellow diamond grading, fluorescence interactions, clarity setting factors (Size, Number, Position, Nature, Relief), and characteristic definitions.

**When to use:** When studying or reviewing GIA D–Z color groups and FL–I3 clarity criteria.

**Units:** D–Z grades, FL–I3 clarity grades

**Interpretation:** Color grading requires loose examination table-down against certified masterstones in a D65 viewing box.

**Required inputs**

- Select Color (D–Z), Clarity (FL–I3), Proportions, or Screening tab

**Procedure**

1. Browse the 5 D–Z color groups and 11 clarity grades.
2. Tap any clarity characteristic to inspect whether it is internal (red) or external (green).

**Assumptions**

- Follows published GIA 4Cs definitions.

**Scientific limits**

- Reference guide only—does not grade diamonds from camera images.

**Reference titles**

- GIA Diamond Grading Reference

**Related tools:** [lab.diamond_proportions](REGISTERED_FEATURE_INDEX.md#lab-diamond-proportions) · [lab.lgd_screening](REGISTERED_FEATURE_INDEX.md#lab-lgd-screening) · [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter)

<a id="lab-diamond-proportions"></a>
### Diamond Proportions & Cut Geometry Analyzer

**Feature ID:** lab.diamond_proportions

**Purpose and output:** Models round brilliant profile geometry from Table %, Crown Angle, Pavilion Angle, Girdle %, and Culet %, flagging steep/deep, fisheye leakage, and nailhead extinction zones.

**When to use:** When evaluating modern or historic round brilliant proportion profiles (Tolkowsky, GIA Excellent, OEC, OMC).

**Units:** % of average diameter, degrees (°)

**Interpretation:** Geometric profile analysis illustrates optical tendencies; official cut grades also evaluate polish, symmetry, star/lower-half lengths, and weight ratio.

**Formula:** Crown% = ((100 − T%) / 2) × tan(CA); Pavilion% = ((100 − C%) / 2) × tan(PA); Total Depth% = Crown% + Girdle% + Pavilion%

**Precision:** Exact plane trigonometry to 0.1%.

**Required inputs**

- Table %, Crown Angle (°), Pavilion Angle (°), Girdle %, Culet %

**Procedure**

1. Pick a preset (Tolkowsky 1919, Ideal, Shallow/Fisheye, Deep/Nailhead, OEC) or adjust sliders.
2. Read computed Crown Height %, Pavilion Depth %, Total Depth %, and optical balance notes.

**Variables**

- T% = table %
- CA = crown angle (°)
- PA = pavilion angle (°)
- C% = culet %

**Assumptions**

- Assumes circular symmetric round brilliant cross-section.

**Scientific limits**

- Does not perform 3D ray-tracing for fancy shapes or asymmetric cuts.

**Reference titles**

- Tolkowsky (1919)
- GIA Cut Grading Research (Moses et al., G&G 2004)

**Related tools:** [lab.diamond_grading](REGISTERED_FEATURE_INDEX.md#lab-diamond-grading) · [history.cut_evolution](REGISTERED_FEATURE_INDEX.md#history-cut-evolution) · [ref.cut_library](REGISTERED_FEATURE_INDEX.md#ref-cut-library)

<a id="lab-lgd-screening"></a>
### Diamond Types & LGD Screening Workflow

**Feature ID:** lab.lgd_screening

**Purpose and output:** Guides bench screening triage from UV transparency and fluorescence/phosphorescence clues to laboratory referral dispositions.

**When to use:** When screening loose diamonds or melee parcels for potential HPHT/CVD lab-grown origin or HPHT color treatment.

**Units:** Screening pass / refer dispositions

**Interpretation:** Screening devices separate Pass (Natural Type Ia) from Refer—a 'Refer' result includes natural Type IIa diamonds and NEVER proves synthetic origin by itself.

**Required inputs**

- Observed screening test responses (UV transparency, LW/SW fluorescence, phosphorescence, inclusions, strain)

**Procedure**

1. Record observations from your screening instruments.
2. Review the disposition (Pass as Natural Type Ia vs. Refer to Advanced Lab) and underlying defect physics.

**Assumptions**

- Follows ASSURE / GIA / CIBJO diamond screening terminology.

**Scientific limits**

- Conclusive CVD/HPHT identification requires laboratory spectroscopy (PL, FTIR, DiamondView).

**Reference titles**

- Farshid Roshanravan — Lab-Grown Diamond & Screening Publications
- Natural Diamond Council ASSURE Program

**Related tools:** [lab.diamond_grading](REGISTERED_FEATURE_INDEX.md#lab-diamond-grading) · [lab.fancy_diamond.science](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-science) · [lab.spectroscopy_units](REGISTERED_FEATURE_INDEX.md#lab-spectroscopy-units)

## Pearl Laboratory

<a id="lab-pearl"></a>
### Pearl Laboratory

**Feature ID:** lab.pearl

**Purpose and output:** Complete offline pearl grading, measurement, mass/strand calculation, taxonomy, and X-ray/micro-CT identification suite.

**When to use:** When examining loose pearls, pairs, parcels, or strands, calculating strand counts/weights, or reviewing CIBJO/GIA pearl nomenclature.

**Units:** mm, in, cm, g, ct, pearl grains, momme, kan

**Interpretation:** Pearl Value Factors are evaluated independently; MineralAtlas intentionally never invents a single composite numeric pearl score.

**Required inputs**

- Select subtool: Examine, Color & Shapes, Weight, Strand, Compare, or Species/ID

**Procedure**

1. Use Examine to evaluate all 7 GIA Value Factors (including Classic 2011 and GIA Summer 2025 5-Tier Nacre).
2. Use Weight Estimator or Strand Calculator for exact geometric mass and knotted-necklace layout planning.
3. Check Species & X-Ray ID for mollusk taxonomy, natural vs. cultured radiography clues, and CIBJO treatments.

**Assumptions**

- Standard 1 momme = 3.75 g, 1 pearl grain = 0.25 ct = 0.05 g, 1 kan = 1000 momme.

**Scientific limits**

- Distinguishing natural from beadless/non-beaded cultured pearls requires X-radiography or X-ray micro-CT.

**Reference titles**

- GIA 7 Pearl Value Factors (2011 & Summer 2025 Nacre)
- CIBJO Pearl Blue Book

**Related tools:** [lab.pearl.strand](REGISTERED_FEATURE_INDEX.md#lab-pearl-strand) · [lab.pearl.weight](REGISTERED_FEATURE_INDEX.md#lab-pearl-weight) · [lab.pearl.examine](REGISTERED_FEATURE_INDEX.md#lab-pearl-examine)

<a id="lab-pearl-examine"></a>
### Pearl Examination & Description Builder

**Feature ID:** lab.pearl.examine

**Purpose and output:** Records Size, Shape, Color (Bodycolor/Overtone/Orient), Luster, Surface, Nacre Quality (Classic 2011 or GIA 2025 5-tier), and Matching to generate clean inventory or appraisal descriptions.

**When to use:** During bench examination of individual pearls, matched pairs, or complete necklaces.

**Units:** mm range, GIA descriptive tiers

**Interpretation:** Outputs structured trade text aligned with CIBJO disclosure expectations.

**Required inputs**

- Item type (Single/Pair/Parcel/Strand) and Value Factor observations

**Procedure**

1. Choose Single, Pair, Parcel, or Strand and select Classic 2011 or GIA 2025 Nacre scale.
2. Record each of the 7 Value Factors independently.
3. Copy the formatted Inventory or Appraisal description.

**Assumptions**

- Requires physical viewing under diffused daylight-equivalent lighting on a neutral mat.

**Scientific limits**

- Visual nacre continuity cannot replace X-ray measurement of bead-nucleated nacre thickness.

**Reference titles**

- GIA Pearl Description System
- GIA Summer 2025 Nacre Update

**Related tools:** [lab.pearl](REGISTERED_FEATURE_INDEX.md#lab-pearl) · [lab.pearl.compare](REGISTERED_FEATURE_INDEX.md#lab-pearl-compare) · [lab.pearl.color_shapes](REGISTERED_FEATURE_INDEX.md#lab-pearl-color-shapes)

<a id="lab-pearl-color-shapes"></a>
### Pearl Color Lab & Shapes Diagrams

**Feature ID:** lab.pearl.color_shapes

**Purpose and output:** Visualizes bodycolor, overtone, and orient layering separately alongside 13 standard GIA/CIBJO pearl shape categories.

**When to use:** When classifying baroque, semi-baroque, button, drop, circled, keshi, or mabe pearls and describing overtones.

**Units:** GIA 19-hue & shape categories

**Interpretation:** Bodycolor is the dominant overall color; overtone is a translucent secondary sheen; orient is surface iridescence.

**Required inputs**

- Select bodycolor hue, optional overtone, and shape

**Procedure**

1. Pick a bodycolor and optional overtone/orient on the color lab.
2. Browse the 13 shape cards to verify axis-ratio criteria.

**Assumptions**

- Visual orbs are educational diagrams, not color-calibrated physical masters.

**Scientific limits**

- Lighting angle and background strongly alter perceived overtone and orient.

**Reference titles**

- GIA Pearl Color Reference
- CIBJO Pearl Book

**Related tools:** [lab.pearl.examine](REGISTERED_FEATURE_INDEX.md#lab-pearl-examine) · [ref.color_lab](REGISTERED_FEATURE_INDEX.md#ref-color-lab)

<a id="lab-pearl-weight"></a>
### Pearl Weight Estimator

**Feature ID:** lab.pearl.weight

**Purpose and output:** Computes forward weight or reverse diameter for spherical, near-round, oval, button, and drop pearls with adjustable SG presets by mollusk type.

**When to use:** When estimating weight of mounted pearls or converting traditional pearl trade mass units.

**Units:** mm → g, ct, pearl grains (0.25 ct), momme (3.75 g), kan

**Interpretation:** Exact volume applies to ideal spheres/ellipsoids; drilled holes, organic nuclei, or baroque cavities slightly lower actual weight.

**Formula:** Mass (g) = V(mm³) × SG / 1000; 1 ct = 0.20 g; 1 pearl grain = 0.05 g; 1 momme = 3.75 g

**Precision:** Displayed to 2–3 decimals; mounting/drill-hole variance typically ±3–8%.

**Required inputs**

- Pearl diameter/dimensions (mm) & SG preset (e.g., 2.65–2.76)

**Procedure**

1. Select pearl shape and mollusk SG preset (Akoya, South Sea, Tahitian, Freshwater, Conch).
2. Enter diameter (or length × width) to calculate mass across all 5 trade units simultaneously.

**Variables**

- V = geometric volume (mm³)
- SG = pearl specific gravity (g/cm³)

**Assumptions**

- Sphere volume V = (π/6)·d³; ellipsoid V = (π/6)·L·W².

**Scientific limits**

- Hollow/blister pearls and heavy bead nuclei alter bulk specific gravity.

**Reference titles**

- CIBJO Pearl Blue Book
- GIA Pearl Identification Reference

**Related tools:** [lab.pearl.strand](REGISTERED_FEATURE_INDEX.md#lab-pearl-strand) · [calc.units](REGISTERED_FEATURE_INDEX.md#calc-units)

<a id="lab-pearl-strand"></a>
### Pearl Strand Calculator

**Feature ID:** lab.pearl.strand

**Purpose and output:** Solves pearl count, finished length, or mean diameter accounting for knot spacing, clasp length, graduation profile, and multi-strand drape step.

**When to use:** When stringing, restringing, quoting, or verifying pearl necklaces (Collar, Choker, Princess, Matinee, Opera, Rope).

**Units:** in, cm, mm, g, ct, momme

**Interpretation:** Usable length equals total length minus clasp; knot thickness accumulates across every pearl and materially affects long opera/rope strands.

**Formula:** Count = floor((L_total − L_clasp) / (d_avg + k_knot))

**Precision:** Exact integer pearl count for uniform/symmetric graduated series.

**Required inputs**

- Target length (in or cm), pearl diameter (mm), knot allowance (mm), clasp length (mm)

**Optional inputs**

- Graduated min/max diameters, multi-strand count (1–5) & drape step

**Procedure**

1. Choose Uniform or Graduated mode and select what to solve (Count, Length, or Diameter).
2. Enter necklace length, pearl size, knot spacing (default 0.4 mm), and clasp length.
3. Review the live visual strand layout, exact count, and estimated total pearl weight.

**Variables**

- L_total = finished length (mm)
- L_clasp = clasp length (mm)
- d_avg = pearl diameter (mm)
- k_knot = knot allowance (mm)

**Assumptions**

- Assumes consistent drill-axis diameters and uniform silk knot thickness.

**Scientific limits**

- Baroque or oval pearls pack differently than spherical pearls; allow 1–2 spare pearls when ordering.

**Reference titles**

- CIBJO Clause 4.1.6
- Jewelry Bench Stringing Practice

**Related tools:** [lab.pearl.weight](REGISTERED_FEATURE_INDEX.md#lab-pearl-weight) · [lab.necklaces_chains](REGISTERED_FEATURE_INDEX.md#lab-necklaces-chains)

<a id="lab-pearl-compare"></a>
### Pearl Quality Comparison

**Feature ID:** lab.pearl.compare

**Purpose and output:** Contrasts Size, Shape, Color, Luster, Surface, Nacre, and Matching between two specimens without fabricating a weighted total score.

**When to use:** When selecting matching pearls or explaining quality differences to clients and students.

**Units:** GIA descriptive grades

**Interpretation:** No single numeric total exists in GIA pearl grading because market preference weights size, luster, and color differently by pearl type.

**Required inputs**

- Value Factor selections for Pearl A and Pearl B

**Procedure**

1. Enter observations for Pearl A and Pearl B.
2. Inspect the side-by-side factor differences.

**Assumptions**

- Both pearls should be viewed side by side under identical diffused light.

**Scientific limits**

- Does not assign monetary prices.

**Reference titles**

- GIA 7 Pearl Value Factors

**Related tools:** [lab.pearl.examine](REGISTERED_FEATURE_INDEX.md#lab-pearl-examine) · [lab.pearl](REGISTERED_FEATURE_INDEX.md#lab-pearl)

<a id="lab-pearl-encyclopedia"></a>
### Pearl Species, X-Ray ID & Treatments

**Feature ID:** lab.pearl.encyclopedia

**Purpose and output:** Catalogs saltwater and freshwater pearl-producing mollusks (Pinctada, Hyriopsis, Strombus/Aliger, Melo, Haliotis, Mercenaria), X-ray growth structures, and treatments (maeshori, bleaching, dyeing, irradiation).

**When to use:** When identifying mollusk origin clues, interpreting laboratory X-ray reports, or disclosing pearl treatments.

**Units:** mm, SG, fluorescence & radiography terms

**Interpretation:** Distinguishes nacreous vs. non-nacreous calcareous concretions (flame structure in Conch and Melo).

**Required inputs**

- Search or filter by mollusk species, test method, or treatment

**Procedure**

1. Browse Species, X-Ray/ID Methods, or Treatments.
2. Review diagnostic features and CIBJO Special Care (SC) notes.

**Assumptions**

- Taxonomy reflects accepted malacological nomenclature.

**Scientific limits**

- Species DNA or advanced trace-element LA-ICP-MS is required for conclusive provenance in contested cases.

**Reference titles**

- CIBJO Pearl Blue Book
- SSEF Pearl Testing Publications
- GIA G&G Pearl Studies

**Related tools:** [lab.pearl](REGISTERED_FEATURE_INDEX.md#lab-pearl) · [lab.treatments_synthetics](REGISTERED_FEATURE_INDEX.md#lab-treatments-synthetics)

## Weight Calibrated

<a id="calc-weight-estimator"></a>
### Gemstone Weight Estimator

**Feature ID:** calc.weight_estimator

**Purpose and output:** Applies published Carmona (GIA G&G 1998) and GIA appraisal shape coefficients with optional bulge/girdle corrections and sourced gemstone SG ranges.

**When to use:** When estimating the carat weight of a mounted gemstone that cannot be unmounted for weighing.

**Units:** mm, SG (g/cm³) → ct & g

**Interpretation:** Always report mounted results as 'estimated carat weight'—standard empirical accuracy is typically ±5–10% for well-cut stones and wider for native-cut pavilions.

**Formula:** Weight (ct) = L × W × D × SG × k × (1 + correction / 100)

**Precision:** Outputs carats (0.01 ct) and grams (0.001 g) plus low–high range when an SG interval is selected.

**Required inputs**

- Cut/outline shape, Length (mm), Width (mm), Depth (mm), Specific Gravity

**Optional inputs**

- Pavilion bulge/girdle correction (%), SG range interval

**Procedure**

1. Select the closest faceted or cabochon cut shape.
2. Pick a gemstone SG preset or enter a measured SG value.
3. Enter Length, Width, and Depth in millimeters (measured with a Leveridge or millimeter gauge).
4. Apply a visual bulge/girdle percentage correction only if the stone deviates from standard proportions.

**Variables**

- L, W, D = length, width, depth (mm)
- SG = specific gravity
- k = Carmona/GIA empirical shape factor (e.g., 0.00200 round, 0.00210 oval, 0.00270 emerald)

**Assumptions**

- Assumes symmetric proportions matching the selected empirical shape coefficient.

**Scientific limits**

- Mounted stones with hidden pavilions or irregular native cuts can deviate by 15% or more; unmounting and weighing on a calibrated carat scale is the only exact method.

**Reference titles**

- Carmona (GIA Gems & Gemology, Fall 1998)
- GIA Colored Stone & Diamond Appraisal Formulas

**Related tools:** [calc.reverse_weight](REGISTERED_FEATURE_INDEX.md#calc-reverse-weight) · [calc.cabochon](REGISTERED_FEATURE_INDEX.md#calc-cabochon) · [calc.calibrated](REGISTERED_FEATURE_INDEX.md#calc-calibrated) · [calc.parcel](REGISTERED_FEATURE_INDEX.md#calc-parcel)

<a id="calc-cabochon"></a>
### Cabochon Weight Estimator

**Feature ID:** calc.cabochon

**Purpose and output:** Specialized cabochon weight estimation supporting standard, shallow, and appraisal round/oval dome coefficients.

**When to use:** When estimating mounted star sapphires, opals, jadeite, turquoise, moonstone, or quartz cabochons.

**Units:** mm, SG → ct & g

**Interpretation:** Closed-back bezel cabochons have unmeasurable depth; clearly label any assumed depth as an estimate.

**Formula:** Weight (ct) = L × W × D × SG × k_cab (0.0026–0.0029)

**Precision:** Empirical estimate (±10% typical for open-back domes).

**Required inputs**

- Cabochon shape, Length/Diameter (mm), Width (mm), Depth (mm), SG

**Optional inputs**

- Dome fullness correction (%)

**Procedure**

1. Select Round or Oval cabochon (standard or shallow dome).
2. Enter measured dimensions in mm and select the gemstone's SG.
3. Adjust correction if the base is hollow, convex (double cabochon), or hidden in a closed bezel.

**Variables**

- L, W, D = dimensions in mm
- SG = specific gravity
- k_cab = GIA/Carmona cabochon coefficient

**Assumptions**

- Flat base and smooth elliptical dome profile unless double-cabochon noted.

**Scientific limits**

- Hollowed-out backs (common in dark garnets or certain opals) dramatically lower true weight.

**Reference titles**

- Carmona (GIA G&G 1998)
- GIA Appraisal Cabochon Formula

**Related tools:** [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator) · [calc.calibrated](REGISTERED_FEATURE_INDEX.md#calc-calibrated)

<a id="calc-calibrated"></a>
### Calibrated Size & Weight

**Feature ID:** calc.calibrated

**Purpose and output:** Matches standard calibrated sizes (e.g., 8×6 oval, 6×4 emerald cut, 2.5 mm round) against published commercial weight charts and compares different gemstones at identical millimeter dimensions.

**When to use:** When ordering calibrated replacement stones, checking standard mounting seat sizes, or comparing how much heavier a sapphire is than an emerald of the same 8×6 mm size.

**Units:** mm ↔ ct

**Interpretation:** Commercial calibrated tables reflect typical trade cutting depths; actual stone weights vary with pavilion bulge and girdle thickness.

**Required inputs**

- Millimeter size or shape query (e.g., '8x6 oval') and gemstone

**Procedure**

1. Search a size like '8x6 oval' or browse Common Sizes.
2. Switch to Compare Gems to see how SG shifts carat weight for identical millimeter footprints.
3. Check supplier tolerance and published-table source notes.

**Assumptions**

- Standard supplier millimeter tolerance is typically ±0.10 to ±0.25 mm depending on size.

**Scientific limits**

- Not a substitute for measuring and weighing individual fine colored stones.

**Reference titles**

- Anna Miller (1988)
- Published Trade Calibrated Size Charts

**Related tools:** [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator) · [calc.reverse_weight](REGISTERED_FEATURE_INDEX.md#calc-reverse-weight) · [calc.parcel](REGISTERED_FEATURE_INDEX.md#calc-parcel)

<a id="calc-reverse-weight"></a>
### Reverse Weight Calculator

**Feature ID:** calc.reverse_weight

**Purpose and output:** Inverts the Carmona/GIA weight equation to estimate overall L × W × D dimensions (using locked proportions) or solve a single unknown dimension (such as hidden depth in a closed mounting).

**When to use:** When you know a stone's carat weight and face-up L × W and need to estimate its hidden depth, or when sizing a mounting for a target carat weight.

**Units:** ct, SG → mm

**Interpretation:** Unusually high solved depth % warns of a deep/bulged pavilion or misidentified SG.

**Formula:** D = Weight / (L × W × SG × k)

**Precision:** Solved to 0.01 mm for mathematical consistency.

**Required inputs**

- Target weight (ct), cut shape, SG, and known proportions or two axes

**Procedure**

1. Select Overall Dimensions or a specific missing axis (Depth, Length, or Width).
2. Enter target carat weight, shape, SG, and known millimeter axes.
3. Review the solved millimeter dimension and proportion check.

**Variables**

- Weight = carats
- L, W = known axes (mm)
- SG = specific gravity
- k = shape coefficient

**Assumptions**

- Uses the inverse of the exact empirical coefficient selected.

**Scientific limits**

- Cannot detect internal cavities or asymmetric cutting.

**Reference titles**

- Carmona (GIA G&G 1998)

**Related tools:** [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator) · [calc.calibrated](REGISTERED_FEATURE_INDEX.md#calc-calibrated)

<a id="calc-parcel"></a>
### Melee and Parcel Calculator

**Feature ID:** calc.parcel

**Purpose and output:** Calculates total carat weight (TCW) across multiple melee groups, checks matched pairs, estimates count from parcel mass, and includes a quick Melee Diamond Sieve-Size reference (000 to +11).

**When to use:** When inventorying pavé/halo melee totals, checking matched earring pairs, or translating millimeter melee sizes to sieve numbers.

**Units:** count, ct, mm, sieve #

**Interpretation:** Sieve diamond point averages assume standard modern round brilliant melee proportions.

**Formula:** TCW = Σ (count_i × avgCarats_i)

**Precision:** Exact arithmetic summation to 0.001 ct.

**Required inputs**

- Stone count and average carat weight per stone (or total parcel weight)

**Procedure**

1. Add one or more stone groups (quantity × average weight).
2. Check the combined TCW and average weight.
3. Open the Melee Sieve Reference section to cross-check mm diameter against sieve size and approximate diamond points.

**Variables**

- count_i = stones in group i
- avgCarats_i = mean carat weight per stone

**Assumptions**

- Parcel count estimates assume reasonably uniform stone sizes within each group.

**Scientific limits**

- Single-cut or thick-girdle antique melee deviates from modern sieve carat tables.

**Reference titles**

- International Diamond Sieve Standards

**Related tools:** [calc.calibrated](REGISTERED_FEATURE_INDEX.md#calc-calibrated) · [lab.rings_settings](REGISTERED_FEATURE_INDEX.md#lab-rings-settings) · [lab.earrings](REGISTERED_FEATURE_INDEX.md#lab-earrings)

<a id="calc-units"></a>
### Unit Converter

**Feature ID:** calc.units

**Purpose and output:** Converts exact decimal mass factors (BigDecimal precision for ct, g, mg, troy oz, pennyweight, grains, points) plus length, density, and temperature.

**When to use:** For exact bench conversions between carats, grams, pennyweights (dwt), troy ounces (ozt), millimeters, and inches.

**Units:** Mass (ct, g, ozt, dwt, gr, pt), Length (mm, in, µm, nm, Å), Density, Temperature (°C, °F, K)

**Interpretation:** Note the distinction between Troy Ounce (31.1034768 g, used for precious metals) and Avoirdupois Ounce (28.349523125 g).

**Formula:** 1 ct = 0.2 g; 1 ozt = 31.1034768 g = 20 dwt; 1 in = 25.4 mm

**Precision:** Uses BigDecimal exact factors for mass conversions.

**Required inputs**

- Numeric value, unit family, source unit, and target unit

**Procedure**

1. Pick Mass, Length, Density, or Temperature.
2. Enter a value and choose From and To units.

**Variables**

- ozt = troy ounce
- dwt = pennyweight
- ct = metric carat

**Assumptions**

- 1 metric carat = exactly 0.200 g; 1 troy oz = exactly 20 dwt = 31.1034768 g.

**Scientific limits**

- Standard mass grains (0.06479891 g) differ from pearl grains (0.25 ct = 0.05 g, available in Pearl Lab Weight Estimator).

**Reference titles**

- NIST SP 811
- ISO Metric Carat Definition

**Related tools:** [lab.pearl.weight](REGISTERED_FEATURE_INDEX.md#lab-pearl-weight) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals)

## Optical Tools

<a id="calc-specific-gravity"></a>
### Specific Gravity Calculator

**Feature ID:** calc.specific_gravity

**Purpose and output:** Computes hydrostatic SG from the air and immersed readings. The form opens with liquid SG 1.000. It offers four water temperature presets (18, 20, 22 and 25 °C) and common reference liquids.

**When to use:** When testing loose unmounted gemstones or mineral specimens on a hydrostatic balance.

**Units:** g or ct (consistent units for both readings) → dimensionless SG

**Interpretation:** Both readings must use the same mass unit (both grams or both carats). Even tiny trapped air bubbles lower apparent SG significantly.

**Formula:** SG = ρ_liquid × W_air / (W_air − W_water)

**Precision:** Exact Archimedes formula; practical bench accuracy ±0.02–0.05 depending on stone mass and balance resolution.

**Required inputs**

- Weight in Air (> 0) and Weight Immersed in Liquid (< Weight in Air)

**Optional inputs**

- Liquid SG or the displayed water-temperature presets
- Lookup tolerance

**Procedure**

1. Zero the scale with the dry immersion basket, weigh the loose stone in air, and enter Weight in Air.
2. Submerge the basket cleanly (dislodging all air bubbles), zero the immersed basket, weigh the stone underwater, and enter Weight in Water.
3. Keep liquid SG at 1.000 for the uncorrected ratio, or choose the preset appropriate to measured water temperature. Review the result and tolerance.

**Variables**

- W_air = dry mass
- W_water = apparent immersed mass
- ρ_liquid = immersion liquid density (0.9982 g/cm³ at 20 °C)

**Assumptions**

- Stone must be completely loose (unmounted), clean, non-porous, and free of clinging air bubbles.

**Scientific limits**

- Unsuitable for porous stones (turquoise, hydrophane opal, dyed porous materials) or stones smaller than ~0.50 ct where surface tension creates large relative error.

**Reference titles**

- Archimedes Hydrostatic Principle
- Kell (1975) Water Density Table
- GIA Gem ID Lab Manual

**Related tools:** [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology) · [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia)

<a id="calc-birefringence"></a>
### Birefringence Calculator

**Feature ID:** calc.birefringence

**Purpose and output:** Subtracts minimum and maximum refractive index readings (DR = |n_high − n_low|) and links straight to Optical Lookup, Gem Property Atlas, and Identification.

**When to use:** After recording shadow-edge extremes across a full 180° rotation on a gemological refractometer.

**Units:** Refractive Index (dimensionless) → DR

**Interpretation:** Treat a zero difference as unresolved birefringence for the measured orientation and instrument resolution. A zero result alone does not establish an isotropic material.

**Formula:** DR = |n_high − n_low|

**Precision:** Exact difference; standard refractometer precision is typically ±0.002.

**Required inputs**

- Low RI reading (1.000–5.000) and High RI reading (≥ Low RI)

**Procedure**

1. Enter the lowest and highest shadow-edge readings observed across rotation.
2. Read the computed birefringence (DR) and tap Transfer to Identify or RI Lookup.

**Variables**

- n_low = minimum refractive index
- n_high = maximum refractive index

**Assumptions**

- Readings must be taken through a polarizer rotated through 0°–180° on a flat polished facet.

**Scientific limits**

- Testing on an optic-axis facet can yield a false low or zero apparent DR; test a second facet orientation when unsure.

**Reference titles**

- GIA Gem Identification Lab Manual
- Read — Gemmology

**Related tools:** [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer) · [calc.ri_lookup](REGISTERED_FEATURE_INDEX.md#calc-ri-lookup) · [calc.critical_angle](REGISTERED_FEATURE_INDEX.md#calc-critical-angle)

<a id="calc-critical-angle"></a>
### Critical Angle, Fresnel Reflectance & Brewster Angle Calculator

**Feature ID:** calc.critical_angle

**Purpose and output:** Computes Snell's Law critical angle θc, normal-incidence Fresnel surface reflectance R₀ (luster quantifier), Brewster polarizing angle θB, and lapidary minimum pavilion angle guidance.

**When to use:** When evaluating windowing risk in colored stones, teaching optical luster differences (quartz vs. corundum vs. diamond), or checking immersion behavior.

**Units:** RI → degrees (°) & reflectance (%)

**Interpretation:** Lower critical angle allows shallower pavilions without windowing; higher R₀ produces brighter adamantine/subadamantine luster.

**Formula:** θc = arcsin(n₂ / n₁); R₀ = ((n₁ − n₂)/(n₁ + n₂))²; θB = arctan(n₁ / n₂)

**Precision:** Exact Snell and Fresnel dielectric equations to 0.01° / 0.01%.

**Required inputs**

- Gemstone Refractive Index (n₁) and surrounding medium RI (n₂, default air = 1.000)

**Procedure**

1. Enter gemstone RI (n₁) and boundary medium RI (n₂ = 1.000 for air, or immersion liquid RI).
2. Read the critical angle θc, Fresnel reflectance R₀ (%), Brewster angle θB, and minimum lapidary pavilion angle note.

**Variables**

- n₁ = gemstone RI
- n₂ = surrounding medium RI
- θc = critical angle
- R₀ = normal reflectance
- θB = Brewster angle

**Assumptions**

- Requires n₁ > n₂ for total internal reflection to occur.

**Scientific limits**

- Fresnel normal reflectance assumes clean, flat, ideally polished dielectric surfaces without coatings or dispersion.

**Reference titles**

- Hecht — Optics
- Vargas — Faceting for Amateurs
- GIA Optics Reference

**Related tools:** [lab.cutting_quality](REGISTERED_FEATURE_INDEX.md#lab-cutting-quality) · [calc.birefringence](REGISTERED_FEATURE_INDEX.md#calc-birefringence) · [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer)

<a id="calc-ri-lookup"></a>
### Refractive Index Lookup

**Feature ID:** calc.ri_lookup

**Purpose and output:** Queries the offline optical database for every species whose RI range intersects your reading ± tolerance.

**When to use:** Right after reading a single shadow edge or spot RI on your refractometer.

**Units:** Refractive Index (dimensionless)

**Interpretation:** Readings above 1.81 are Over-The-Limit (OTL) on standard refractometers and require Brewster/reflectivity or alternate tests.

**Required inputs**

- Measured RI (e.g., 1.762) and tolerance (default ±0.01)

**Procedure**

1. Enter your measured RI reading.
2. Widen tolerance (±0.02) for cabochon spot readings; tighten (±0.005) for flat-facet sodium readings.

**Assumptions**

- Assumes calibrated refractometer using standard 1.81 contact liquid.

**Scientific limits**

- Spot readings on curved cabochons carry ~±0.02 uncertainty.

**Reference titles**

- GIA Gem Property Charts A & B

**Related tools:** [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer) · [calc.birefringence](REGISTERED_FEATURE_INDEX.md#calc-birefringence) · [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology)

<a id="lab-absorption-spectra"></a>
### Absorption Spectrum Atlas (400–700 nm)

**Feature ID:** lab.absorption_spectra

**Purpose and output:** Displays characteristic absorption lines and bands from 400–700 nm in both non-linear Prism and linear Diffraction scales, with reverse wavelength lookup.

**When to use:** When interpreting hand-held prism or diffraction-grating spectroscope observations.

**Units:** Wavelength in nanometers (400–700 nm)

**Interpretation:** Prism spectroscopes compress red wavelengths and stretch blue/violet; diffraction gratings space wavelengths linearly.

**Required inputs**

- Gemstone name or observed absorption wavelength (nm)

**Procedure**

1. Toggle Prism vs. Diffraction view to match your physical spectroscope.
2. Enter an observed wavelength (e.g., 653.5 nm zircon or 450 nm iron sapphire) to filter matching spectra.
3. Compare two spectra side by side.

**Assumptions**

- Visible-range spectra assume strong cool white light (halogen/incandescent or broad-spectrum LED without missing bands).

**Scientific limits**

- Many narrow-band white LEDs lack deep red or violet emission and hide diagnostic lines like the 694 nm ruby doublet or 437 nm jadeite line.

**Reference titles**

- GIA Gem Identification Lab Manual
- Liddicoat — Handbook of Gem Identification

**Related tools:** [lab.uv_fluorescence](REGISTERED_FEATURE_INDEX.md#lab-uv-fluorescence) · [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer) · [lab.spectroscopy_units](REGISTERED_FEATURE_INDEX.md#lab-spectroscopy-units)

<a id="lab-uv-fluorescence"></a>
### UV Fluorescence Atlas (LWUV 365 / SWUV 254)

**Feature ID:** lab.uv_fluorescence

**Purpose and output:** Contrasts natural vs. synthetic and treated luminescence responses across major gem species.

**When to use:** When interpreting LWUV and SWUV lamp observations in a dark viewing cabinet.

**Units:** 365 nm (LWUV), 254 nm (SWUV), phosphorescence duration

**Interpretation:** Iron quenches fluorescence (e.g., Thai basaltic ruby vs. low-iron Burmese marble ruby); chalky SWUV > LWUV can flag synthetic sapphire, heated sapphire, or benitoite.

**Required inputs**

- Gemstone name or observed UV color/reaction

**Procedure**

1. Filter by species or observed fluorescence color (e.g., chalky blue SWUV).
2. Compare natural vs. synthetic/treated diagnostic distinctions.

**Assumptions**

- Requires eye protection and a dark cabinet with filtered 365 nm / 254 nm lamps.

**Scientific limits**

- UV fluorescence is a supportive indicator—rarely conclusive on its own.

**Reference titles**

- GIA Gem Identification Lab Manual
- G&G Luminescence Studies

**Related tools:** [lab.absorption_spectra](REGISTERED_FEATURE_INDEX.md#lab-absorption-spectra) · [lab.treatments_synthetics](REGISTERED_FEATURE_INDEX.md#lab-treatments-synthetics)

<a id="lab-refractometer"></a>
### Interactive Gemological Refractometer

**Feature ID:** lab.refractometer

**Purpose and output:** Simulates refractometer shadow edges, solves SR / Uniaxial (+) / Uniaxial (−) / Biaxial optic sign from rotated readings, and matches candidate gemstones.

**When to use:** When interpreting tricky shadow-edge movement during 360° stone rotation or training students on optic sign.

**Units:** Refractive Index (1.300–1.810)

**Interpretation:** One stationary + one moving edge = Uniaxial (stationary high = Uniaxial −; stationary low = Uniaxial +); both edges moving = Biaxial.

**Required inputs**

- Observed shadow-edge positions across rotation (n₁, n₂) and polarizer angle

**Procedure**

1. Set your observed low and high shadow edges on the 1.30–1.81 scale.
2. Toggle Polarizer 0°/90° and record which edge remains stationary vs. moves to determine optic sign.
3. Tap Send to Identify to filter candidates.

**Assumptions**

- Standard RI contact liquid caps scale at ~1.81 (diiodomethane + sulfur).

**Scientific limits**

- Verify contact liquid safety (toxic/corrosive) and never leave liquid on carbonate or porous stones.

**Reference titles**

- GIA Gem Identification Lab Manual
- Hanneman — Practical Gemmology

**Related tools:** [calc.birefringence](REGISTERED_FEATURE_INDEX.md#calc-birefringence) · [calc.ri_lookup](REGISTERED_FEATURE_INDEX.md#calc-ri-lookup) · [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology)

<a id="lab-spectroscopy-units"></a>
### Spectroscopy Unit & Raman Shift Converter

**Feature ID:** lab.spectroscopy_units

**Purpose and output:** Converts spectroscopy units accurately and calculates Stokes Raman emission wavelength for standard 488, 514.5, 532, 633, and 785 nm lasers with 10 gemological defect presets (Diamond 1332 cm⁻¹, GR1 741 nm, SiV⁻ 737 nm, NV⁰/NV⁻).

**When to use:** When reading research papers, Raman/PL laboratory spectra, or converting cm⁻¹ shifts to nm.

**Units:** nm, cm⁻¹, eV, THz

**Interpretation:** Raman shift (cm⁻¹) is independent of laser wavelength, whereas the observed scattered wavelength (nm) shifts with the laser used.

**Formula:** ν̃(cm⁻¹) = 10⁷ / λ(nm); E(eV) = 1239.841984 / λ(nm); λ_Raman = 10⁷ / (10⁷/λ_laser − Δν̃)

**Precision:** Exact CODATA constants to 4+ significant figures.

**Required inputs**

- Input value + unit (nm, cm⁻¹, eV, THz) or Laser nm + Raman shift (cm⁻¹)

**Procedure**

1. Select a gemological optical-center preset or enter your own value.
2. Switch laser excitation wavelength (e.g., 532 nm or 785 nm) to inspect Stokes Raman emission wavelength.

**Variables**

- λ = wavelength (nm)
- ν̃ = wavenumber (cm⁻¹)
- E = photon energy (eV)
- Δν̃ = Raman shift (cm⁻¹)

**Assumptions**

- Uses exact CODATA 2018/2022 physical constants (hc = 1239.841984 eV·nm).

**Scientific limits**

- Vacuum vs. air refractive index correction (~0.027%) is negligible for handheld gemology but noted for precision PL calibration.

**Reference titles**

- CODATA Fundamental Physical Constants
- GIA Spectroscopy Literature

**Related tools:** [lab.absorption_spectra](REGISTERED_FEATURE_INDEX.md#lab-absorption-spectra) · [lab.lgd_screening](REGISTERED_FEATURE_INDEX.md#lab-lgd-screening) · [lab.fancy_diamond.science](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond-science)

<a id="ref-optical-phenomena"></a>
### Optical Phenomena Atlas

**Feature ID:** ref.optical_phenomena

**Purpose and output:** Explains Asterism, Chatoyancy, Color Change, Play-of-Color, Adularescence, Labradorescence, Aventurescence, Orient, Dispersion, Pleochroism, Tenebrescence, and more.

**When to use:** When studying or explaining physical light-matter causes behind phenomenal gemstones.

**Units:** Optical mechanism & structural scale (nm–µm)

**Interpretation:** Distinguishes structural interference/diffraction (opal, labradorite) from oriented needle scattering (star corundum, cat's-eye chrysoberyl).

**Required inputs**

- Select any of the 14 phenomena

**Procedure**

1. Tap a phenomenon to view its Compose Canvas physics diagram, host species, and viewing tips.

**Assumptions**

- Optimal observation requires point-source lighting for asterism/chatoyancy and dual daylight/incandescent sources for color change.

**Scientific limits**

- Diffusion-induced surface stars and synthetic star corundum require microscopic inspection of silk distribution.

**Reference titles**

- Nassau — Physics and Chemistry of Color
- GIA Gemology Reference

**Related tools:** [ref.origins_atlas](REGISTERED_FEATURE_INDEX.md#ref-origins-atlas) · [ref.optics](REGISTERED_FEATURE_INDEX.md#ref-optics) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia)

<a id="ref-optics"></a>
### Optical Properties Reference

**Feature ID:** ref.optics

**Purpose and output:** Surfaces optical terminology (isotropic, anisotropic, uniaxial, biaxial, dispersion, pleochroism, interference) directly from the offline dictionary.

**When to use:** When reviewing optical definitions during refractometer, polariscope, or dichroscope work.

**Units:** Offline glossary

**Interpretation:** Complements the interactive Refractometer and Optical Phenomena Atlas.

**Required inputs**

- Optional optical term query

**Procedure**

1. Search or browse optical property entries.
2. Tap linked minerals to view real examples.

**Assumptions**

- Filtered subset of the canonical offline dictionary.

**Scientific limits**

- Textual definitions—pair with Refractometer or Phenomena Atlas for visual diagrams.

**Reference titles**

- GIA Optics Reference
- MineralAtlas Dictionary

**Related tools:** [lab.refractometer](REGISTERED_FEATURE_INDEX.md#lab-refractometer) · [ref.optical_phenomena](REGISTERED_FEATURE_INDEX.md#ref-optical-phenomena) · [ref.dictionary](REGISTERED_FEATURE_INDEX.md#ref-dictionary)

## Treatments Synthetics

<a id="lab-treatments-synthetics"></a>
### Treatments & Enhancement Codes

**Feature ID:** lab.treatments_synthetics

**Purpose and output:** Decodes standard enhancement letters (N, E, H, C, D, F, HPHT, R, O, U, etc.), builds trade disclosures, and guides emerald cedarwood-oil vs. Opticon/ExCel resin triage.

**When to use:** When decoding invoice/report treatment codes, checking ultrasonic/heat bench safety, or assessing emerald clarity enhancement.

**Units:** AGTA / CIBJO / LMHC codes (F1/F2/F3, Minor/Moderate/Significant)

**Interpretation:** Treatments such as fracture filling, dyeing, and glass-filled ruby carry Special Care (SC) warnings and must never enter ultrasonic or steam cleaners.

**Required inputs**

- Select enhancement code, emerald filler clue, or disclosure builder inputs

**Procedure**

1. Search or tap any enhancement code to view permanence, bench care warnings, and disclosure wording.
2. Open the Emerald Fillers tab to compare traditional oil vs. polymer resin flash effects and care rules.

**Assumptions**

- Aligns with AGTA Gemstone Enhancement Manual, CIBJO Blue Books, and LMHC harmonization sheets.

**Scientific limits**

- Conclusive filler identification (oil vs. resin) requires FTIR or Raman spectroscopy.

**Reference titles**

- AGTA Enhancement Manual
- CIBJO Blue Books
- Farshid Roshanravan — Dealer's Guide to Emerald Fillers (2025)

**Related tools:** [lab.separation_assistant](REGISTERED_FEATURE_INDEX.md#lab-separation-assistant) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia)

<a id="lab-separation-assistant"></a>
### Natural vs. Synthetic & Simulant Separation

**Feature ID:** lab.separation_assistant

**Purpose and output:** Matches observed internal features (curved striae, gas bubbles, flux veils, chevron zoning, doubling, assembled cement planes) against Flame Fusion, Flux, Hydrothermal, Czochralski, CVD, HPHT, and doublets/triplets.

**When to use:** At the microscope when checking whether a stone exhibits natural, synthetic, or assembled indicators.

**Units:** Diagnostic clue checklist

**Interpretation:** Never invents fake '90% natural' probabilities; absence of synthetic clues does not prove natural origin when high-end hydrothermal/flux growth overlaps natural inclusions.

**Required inputs**

- Observed microscopic/optical clues

**Procedure**

1. Check every observed microscopic clue.
2. Review matching growth mechanisms and mandatory advanced-lab referral warnings.

**Assumptions**

- Requires 10× loupe or binocular gemological microscope with darkfield/diffused illumination.

**Scientific limits**

- Clean stones without diagnostic inclusions require trace-element chemistry or spectroscopy.

**Reference titles**

- Gübelin & Koivula — Photoatlas of Inclusions in Gemstones
- GIA Synthetic Identification

**Related tools:** [lab.treatments_synthetics](REGISTERED_FEATURE_INDEX.md#lab-treatments-synthetics) · [lab.lgd_screening](REGISTERED_FEATURE_INDEX.md#lab-lgd-screening) · [identify.gemology](REGISTERED_FEATURE_INDEX.md#identify-gemology)

## Trade Color Terms

<a id="ref-trade-color-terms"></a>
### Gemstone Trade Color Terminology Atlas

**Feature ID:** ref.trade_color_terms

**Purpose and output:** Documents commercial usage, scientific hue/tone/saturation boundaries, laboratory criteria (SSEF, Gübelin, GIA, GRS, AGL, LMHC, CIBJO), origin limitations, and treatment restrictions.

**When to use:** Before using prestigious trade color callouts in descriptions, appraisals, or client education.

**Units:** Lab harmonization criteria (LMHC / CIBJO / SSEF / GIA)

**Interpretation:** MineralAtlas strictly NEVER assigns trade color terms from phone camera RGB values—only qualified gemologists and laboratories viewing loose stones under controlled light may evaluate them.

**Required inputs**

- Search or browse the 16 documented trade terms

**Procedure**

1. Select any trade term (e.g., Pigeon's Blood or Padparadscha).
2. Compare lab criteria, treatment exclusions (e.g., beryllium diffusion), and ethical disclosure notes.

**Assumptions**

- Reflects current LMHC/CIBJO harmonization documents and published lab criteria.

**Scientific limits**

- Individual laboratories maintain proprietary masterstone thresholds that can differ slightly.

**Reference titles**

- LMHC Information Sheets
- CIBJO Colored Stone Blue Book
- Farshid Roshanravan — Trade Color Terms

**Related tools:** [ref.color_lab](REGISTERED_FEATURE_INDEX.md#ref-color-lab) · [ref.origins_atlas](REGISTERED_FEATURE_INDEX.md#ref-origins-atlas) · [maps.explorer](REGISTERED_FEATURE_INDEX.md#maps-explorer)

<a id="ref-color-lab"></a>
### Hue, Tone and Saturation (ColorLab)

**Feature ID:** ref.color_lab

**Purpose and output:** Illustrates how Hue (spectral family), Tone (lightness–darkness 2–8), and Saturation (vividness 1–6) combine in colored gemstone evaluation.

**When to use:** When training your eye on hue/tone/saturation vocabulary or reviewing gemstone pleochroism contexts.

**Units:** Conceptual HTS scale

**Interpretation:** Digital screens vary widely in gamut and white point—use ColorLab for conceptual vocabulary, never as a physical masterstone.

**Required inputs**

- Hue, tone, saturation sliders or gemstone search

**Procedure**

1. Adjust Hue, Tone, and Saturation progressions.
2. Search local gemstone color & pleochroism profiles below.

**Assumptions**

- Illustrative sRGB educational visualization.

**Scientific limits**

- Uncontrolled display brightness/color profiles cannot replicate physical D65 grading sets.

**Reference titles**

- GIA Colored Stone Grading System

**Related tools:** [ref.trade_color_terms](REGISTERED_FEATURE_INDEX.md#ref-trade-color-terms) · [lab.fancy_diamond](REGISTERED_FEATURE_INDEX.md#lab-fancy-diamond) · [lab.pearl.color_shapes](REGISTERED_FEATURE_INDEX.md#lab-pearl-color-shapes)

## Jewelry History

<a id="history-jewelry-atlas"></a>
### Jewelry History Atlas

**Feature ID:** history.jewelry_atlas

**Purpose and output:** Explores jewelry history across ancient, medieval, Georgian, Victorian, Art Nouveau, Edwardian, Art Deco, Retro, Mid-Century, and 11 parallel global traditions (Persia, India/Mughal, Ottoman, China, Japan, Korea, Americas, Africa, Russian Imperial).

**When to use:** When researching antique/estate jewelry periods, comparing overlapping eras, or studying regional techniques.

**Units:** Chronological dates (BCE / CE)

**Interpretation:** Style eras overlap geographically and chronologically—revivals deliberately imitate earlier periods.

**Required inputs**

- Search by era, decade, motif, or tradition

**Procedure**

1. Explore the Timeline, Era Cards, Side-by-Side Comparison, Cut Evolution, Mourning track, or Historic Houses.
2. Jump to Period Assistant when examining a physical piece.

**Assumptions**

- Includes both Western chronological periods and parallel non-Western traditions.

**Scientific limits**

- Historical dates are broad stylistic brackets, not hard manufacturing cutoffs.

**Reference titles**

- Farshid Roshanravan — Jewelry History Timeline
- Standard Antique Jewelry Scholarship

**Related tools:** [history.period_assistant](REGISTERED_FEATURE_INDEX.md#history-period-assistant) · [history.cut_evolution](REGISTERED_FEATURE_INDEX.md#history-cut-evolution) · [history.houses](REGISTERED_FEATURE_INDEX.md#history-houses)

<a id="history-cut-evolution"></a>
### Historical Diamond Cut Evolution

**Feature ID:** history.cut_evolution

**Purpose and output:** Traces how lapidary technology evolved from medieval Point cuts to Rose, Mazarin, Peruzzi, Old Mine, Old European, Transitional, and Modern Round Brilliants.

**When to use:** When dating diamond cuts in antique jewelry or teaching cut-proportion history.

**Units:** Historical era, crown height, table %, culet size

**Interpretation:** Antique stones are frequently reset into later mountings, and modern stones can replace lost antique originals—always evaluate stone cut separately from mounting construction.

**Required inputs**

- Browse the 10 chronological stages

**Procedure**

1. Inspect each chronological stage.
2. Tap 'View in Cut Library' to compare lossless facet drawings.

**Assumptions**

- Chronological transitions overlapped by decades across European cutting centers.

**Scientific limits**

- Modern 'antique-style' new cuts deliberately mimic OEC/OMC proportions.

**Reference titles**

- Tillander — Diamond Cuts in Historic Jewellery
- GIA Cut History

**Related tools:** [ref.cut_library](REGISTERED_FEATURE_INDEX.md#ref-cut-library) · [history.period_assistant](REGISTERED_FEATURE_INDEX.md#history-period-assistant) · [lab.diamond_proportions](REGISTERED_FEATURE_INDEX.md#lab-diamond-proportions)

<a id="history-mourning"></a>
### Mourning & Sentimental Jewelry

**Feature ID:** history.mourning

**Purpose and output:** Filters the Jewelry History Atlas to memorial, sentimental, hairwork, enamel-color coding, and mourning materials.

**When to use:** When examining memorial inscriptions, sepia miniatures, woven hair compartments, or black jet/vulcanite/French jet pieces.

**Units:** Historical era & material cues

**Interpretation:** White enamel often denoted unmarried/young memorials; black enamel was standard; hairwork compartments are moisture-sensitive and must NEVER be immersed or ultrasonically cleaned.

**Required inputs**

- Browse mourning/sentimental profiles

**Procedure**

1. Review Georgian vs. Victorian mourning motifs and materials (Whitby jet vs. vulcanite vs. French jet glass).

**Assumptions**

- Cultural mourning practices varied regionally across Britain, Europe, and North America.

**Scientific limits**

- Verify genuine Whitby jet vs. glass/vulcanite using thermal/RI/visual inspection without destructive hot-pin tests.

**Reference titles**

- Antique Mourning Jewelry Historical Literature

**Related tools:** [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas) · [history.period_assistant](REGISTERED_FEATURE_INDEX.md#history-period-assistant)

<a id="history-houses"></a>
### Important Jewelry Houses & Designers

**Feature ID:** history.houses

**Purpose and output:** Summarizes founding dates, signature techniques (Mystery Set, Tutti Frutti, Etruscan granulation, plique-à-jour), and historical periods of 14 landmark houses.

**When to use:** For historical context when studying signed estate jewelry.

**Units:** Historical dates & signature techniques

**Interpretation:** MineralAtlas does NOT authenticate signatures or maker's marks—forged signatures are widespread and require expert physical/archival authentication.

**Required inputs**

- Search or browse the 14 houses

**Procedure**

1. Open any maison profile to review active eras, hallmark/signature notes, and iconic motifs.

**Assumptions**

- Contains factual historical summaries only; excludes proprietary hallmark photo libraries.

**Scientific limits**

- Only the maison's own archive or qualified estate authentication experts can confirm signed attribution.

**Reference titles**

- Published Maison Histories & Museum Catalogs

**Related tools:** [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas) · [history.period_assistant](REGISTERED_FEATURE_INDEX.md#history-period-assistant)

<a id="history-period-assistant"></a>
### Jewelry Period Identification Assistant

**Feature ID:** history.period_assistant

**Purpose and output:** Evaluates metal, construction, gem cut, setting, enamel, motif, clasp, and repair observations to list consistent historical periods while flagging anachronisms and revivals without invented percentages.

**When to use:** When systematically examining an antique, estate, or revival piece to test whether all components align chronologically.

**Units:** Structured component checklist

**Interpretation:** A single modern clasp on a Georgian brooch usually indicates a later replacement rather than a modern fake—component-level analysis prevents false dating.

**Required inputs**

- Observed component traits (metal, gem cut, setting, clasp, motif, construction)

**Procedure**

1. Select only traits you have genuinely observed (leave uncertain items unselected).
2. Review candidate periods, matching evidence, and any anachronism/revival/married-piece alerts.
3. Tap any candidate period to cross-check full details in Jewelry History Atlas.

**Assumptions**

- Zero fabricated probability percentages; transparent clue-by-clue reasoning.

**Scientific limits**

- Cannot replace physical microscopic inspection of tool marks, solder joints, and patina.

**Reference titles**

- Estate Jewelry Examination Methodology
- Jewelry History Atlas

**Related tools:** [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas) · [atlas.clasps_findings](REGISTERED_FEATURE_INDEX.md#atlas-clasps-findings) · [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench)

<a id="ref-birthstones-traditions"></a>
### Birthstones, Anniversaries & Gemstone Traditions

**Feature ID:** ref.birthstones_traditions

**Purpose and output:** Unifies 12 calendar birthstone profiles (JA/AGTA/GIA, UK NAJ, Japan JJA 2021, and historical lists), 31 wedding anniversary milestones (Years 1–75), 12 zodiac signs, 4 seasons, 9 planetary/Vedic Navaratna traditions, 7 days of the week, 16 historical symbolism profiles, 12 cultural traditions, and 7 gift occasions with local Favorites and direct cross-links.

**When to use:** When advising jewelry clients on birthstones, wedding anniversary milestones, gift durability, regional birthstone conventions, or historical/cultural gemstone lore.

**Units:** Offline structured cultural & trade reference

**Interpretation:** Modern birthstone and anniversary tables reflect jewelry trade conventions (JA, AGTA, GIA, NAJ, JJA). Zodiac, seasonal, planetary, Navaratna, day-of-week, and symbolism entries are documented strictly as cultural and historical traditions—never as scientifically established mineralogical or medical properties.

**Required inputs**

- Search query, month, anniversary year, or tab selection

**Optional inputs**

- Birth day (1–31), weekday, durability preference, color, metal, or Favorites filter

**Procedure**

1. Use the top search bar to query any month, anniversary year, gemstone, zodiac sign, precious metal, or occasion.
2. Switch across the 5 tabs: Birthstone Finder, Anniversary Finder, Gift Finder, Zodiac/Planetary/Days, and Symbolism & Folklore.
3. Tap the heart icon on any entry to save local offline favorites.
4. Tap Gemstone Encyclopedia, Pearl Lab, Fancy Diamond Lab, or Precious Metals Lab chips to jump directly to technical gemological data.

**Assumptions**

- Trade conventions vary by country and historical era (e.g., US JA/AGTA vs. UK NAJ vs. Japan's 29-gem 2021 list).
- Physical durability and cleaning alerts reflect verified gemological Mohs hardness, cleavage, and treatment sensitivity.

**Scientific limits**

- Astrological associations, planetary correspondences, and folklore have no basis in physical mineralogy or medicine and are presented purely for cultural/historical literacy.

**Reference titles**

- GIA Birthstone Guide & Reference (2018–2024)
- Jewelers of America (JA) & AGTA Official Birthstone & Anniversary Lists
- Manutchehr-Danai, Dictionary of Gems and Gemology (3rd Ed., 2009, p. 89)
- National Association of Jewellers (UK) & Japan National Jewelers Association (2021)
- George F. Kunz (1913, 1915); W. & K. Pavitt (1922); W. Jones (1877)

**Related tools:** [tool.birthstone_finder](REGISTERED_FEATURE_INDEX.md#tool-birthstone-finder) · [tool.anniversary_finder](REGISTERED_FEATURE_INDEX.md#tool-anniversary-finder) · [tool.jewelry_gift_finder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-gift-finder) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia) · [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas)

<a id="tool-birthstone-finder"></a>
### Interactive Birthstone Finder

**Feature ID:** tool.birthstone_finder

**Purpose and output:** Resolves a selected calendar month (and optional birth day 1–31 or weekday) into official modern birthstones, historical lists, 4 regional variations (US, UK, Japan 2021, Ayurvedic/Tibetan), cultural zodiac/season context, and bench-safe cleaning guidance.

**When to use:** When verifying modern multi-stone months (such as June Pearl/Alexandrite/Moonstone, August Peridot/Spinel/Sardonyx, or December Tanzanite/Turquoise/Zircon) or checking everyday wear suitability.

**Units:** Calendar date → trade & cultural tables

**Interpretation:** Modern birthstones reflect active retail conventions; softer stones (Pearl, Opal, Turquoise) require protective settings and gentle hand cleaning rather than ultrasonic or steam.

**Required inputs**

- Birth Month (January–December)

**Optional inputs**

- Birth Day (1–31) for Western zodiac resolution
- Day of Week

**Procedure**

1. Tap any month chip (Jan–Dec).
2. Optionally enter the day of the month (1–31) and weekday.
3. Compare Modern Official, Traditional, and Regional lists and review the Care & Bench Guidance box.
4. Tap Encyclopedia, Pearl Lab, Fancy Diamond Lab, or Glossary to inspect gemological properties.

**Assumptions**

- Western tropical zodiac dates are used for the optional cultural date profile.

**Scientific limits**

- Birthstone assignments are cultural and commercial conventions rather than physical mineral properties.

**Reference titles**

- GIA Birthstone Guide (2018–2024)
- JA / AGTA Lists
- Manutchehr-Danai (2009, p. 89)
- NAJ UK & JJA Japan (2021)

**Related tools:** [ref.birthstones_traditions](REGISTERED_FEATURE_INDEX.md#ref-birthstones-traditions) · [tool.jewelry_gift_finder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-gift-finder) · [ref.gemstone_encyclopedia](REGISTERED_FEATURE_INDEX.md#ref-gemstone-encyclopedia)

<a id="tool-anniversary-finder"></a>
### Interactive Wedding Anniversary Finder

**Feature ID:** tool.anniversary_finder

**Purpose and output:** Matches any anniversary year (1–75+) to the official JA/AGTA milestone table (annual Years 1–20 plus 5-year jubilees through 75th) and provides nearest-milestone guidance for intermediate years like 22nd or 33rd.

**When to use:** When selecting milestone anniversary gemstones and matching precious metals (e.g., 10th Diamond, 20th Emerald & Platinum, 25th Silver, 30th Pearl, 40th Ruby, 50th Gold).

**Units:** Anniversary year integer

**Interpretation:** Milestone lists reflect Jewelers of America / AGTA conventions; intermediate years above 20 display both the preceding and upcoming major jubilees.

**Required inputs**

- Anniversary Year (1–75+) or Quick Milestone chip

**Procedure**

1. Type an anniversary year or tap a quick milestone chip (1, 5, 10, 15, 20, 25, 30, 40, 50, 60, 70, 75).
2. Review the milestone gemstone, precious metal, traditional gift, modern gift, and bench tip.
3. Tap 'Gemstone Guide' or 'Precious Metals Lab' for technical stone data or alloy weight/value math.

**Assumptions**

- Modern trade replaces historical non-sustainable materials such as 14th-year ivory with Gold Jewelry and Opal.

**Scientific limits**

- Anniversary lists are cultural/trade conventions; regional etiquette books occasionally vary.

**Reference titles**

- Jewelers of America (JA) & AGTA Wedding Anniversary List
- GIA Anniversary Gemstone Guide

**Related tools:** [ref.birthstones_traditions](REGISTERED_FEATURE_INDEX.md#ref-birthstones-traditions) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [tool.jewelry_gift_finder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-gift-finder)

## Knowledge Maps

<a id="maps-explorer"></a>
### Interactive Knowledge Map Explorer

**Feature ID:** maps.explorer

**Purpose and output:** Renders all 12 of Farshid Roshanravan's gemology and jewelry knowledge maps with auto-fit centering, crisp pill labels, centroid pinch-to-zoom, branch expand/collapse, full-screen mode, search/jump, and direct canonical tool links.

**When to use:** For visual learning, structured review of complex topics (Emerald Fillers, Provenance, Jewelry History, Diamond Dilemma), or jumping to linked tools.

**Units:** 12 maps · 748 nodes

**Interpretation:** Tap 'Reset View' anytime to recenter and auto-fit the map cleanly to your screen.

**Required inputs**

- Select a map, toggle Visual Graph / Tree, pinch/pan or search nodes

**Procedure**

1. Pick one of the 12 knowledge maps.
2. Pinch to zoom, drag to pan, tap branch nodes to expand/collapse, or switch between Radial Mind Map, Hierarchical Tree, and Collapsible Outline.
3. Tap any node's details to follow its canonical link straight to the relevant MineralAtlas tool.

**Assumptions**

- All 12 Mermaid-authored maps are pre-compiled offline into structured local JSON.

**Scientific limits**

- Maps summarize broad concepts; open linked MineralAtlas calculators/atlases for exact numerical constants.

**Reference titles**

- Farshid Roshanravan — Open-Access Visual Knowledge Maps (GitHub)

**Related tools:** [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas) · [pub.mind_maps](REGISTERED_FEATURE_INDEX.md#pub-mind-maps) · [ref.trade_color_terms](REGISTERED_FEATURE_INDEX.md#ref-trade-color-terms)

<a id="pub-research"></a>
### Creator Research & Publications

**Feature ID:** pub.research

**Purpose and output:** Provides offline abstracts, dates, and categories for all 15 open-access publications with explicit external GitHub links.

**When to use:** When reading the original research articles behind MineralAtlas's trade color, provenance, emerald filler, and LGD frameworks.

**Units:** Offline bibliography + explicit browser launch

**Interpretation:** All publication metadata is stored offline; opening the external URL requires your own browser.

**Required inputs**

- Search or filter by category

**Procedure**

1. Filter publications by topic.
2. Tap a GitHub link only when you want to open the full open-access article in your device browser.

**Assumptions**

- Only verified public open-access publications are listed.

**Scientific limits**

- External links require an active internet connection in your device's browser.

**Reference titles**

- github.com/roshanravan

**Related tools:** [pub.mind_maps](REGISTERED_FEATURE_INDEX.md#pub-mind-maps) · [maps.explorer](REGISTERED_FEATURE_INDEX.md#maps-explorer)

<a id="pub-mind-maps"></a>
### Educational Mind Maps Catalog

**Feature ID:** pub.mind_maps

**Purpose and output:** Lists all published visual knowledge maps with external GitHub links alongside MineralAtlas's native offline Interactive Knowledge Map Explorer.

**When to use:** When referencing original public GitHub mind map sources or sharing links with students.

**Units:** Offline catalog + GitHub links

**Interpretation:** Interactive offline exploration is built into Knowledge Map Explorer.

**Required inputs**

- Search or filter by subject

**Procedure**

1. Browse map summaries here, or open Interactive Knowledge Maps to zoom and search all 748 nodes completely offline.

**Assumptions**

- Zero network permissions inside MineralAtlas.

**Scientific limits**

- External GitHub links open in your browser.

**Reference titles**

- github.com/roshanravan

**Related tools:** [maps.explorer](REGISTERED_FEATURE_INDEX.md#maps-explorer) · [pub.research](REGISTERED_FEATURE_INDEX.md#pub-research)

## Inclusion Plotter

<a id="lab-inclusion-plotter"></a>
### Unified Gemstone & Diamond Inclusion Plotter

**Feature ID:** lab.inclusion_plotter

**Purpose and output:** Maps red internal inclusions, green external blemishes, and red/green surface-reaching features onto 2,270 validated CutLibrary vector templates (392 verified C+P pairs), 14 built-in public templates, or imported custom diagrams, with move/resize/rotate, freehand/line/curve, Undo/Redo, plot compare, and PNG/SVG/PDF export.

**When to use:** During diamond or colored gemstone examination to create accurate working clarity plots and link them to Examination Workbench dossiers.

**Units:** Standard GIA-style red/green plotting symbols · PNG / SVG / PDF export

**Interpretation:** All exported plots clearly carry a practitioner working-diagram disclaimer—never represent a working plot as an official laboratory certificate.

**Required inputs**

- Stone mode (Diamond/Colored/Custom), cut template, and placed inclusion/blemish symbols

**Optional inputs**

- Stone metadata (species, weight, dimensions, notes) and custom diagram import

**Procedure**

1. Choose Diamond, Colored Gemstone, or Custom mode and select a Crown+Pavilion template.
2. Select a standard symbol (red = internal, green = external, red/green = surface-reaching) or Freehand/Line/Curve tool and tap/draw directly on Crown or Pavilion.
3. Select any placed marker to move, resize, rotate, or delete; use Undo/Redo freely.
4. Save offline, compare two plots side by side, or export PNG, SVG, or printable PDF via Share.

**Assumptions**

- Follows standard red/green/red-green gemological plotting color conventions.

**Scientific limits**

- 27 side/unclassified CutLibrary silhouettes are excluded automatically to guarantee clean Crown/Pavilion plotting geometry.

**Reference titles**

- GIA Diamond & Colored Stone Plotting Conventions

**Related tools:** [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench) · [ref.cut_library](REGISTERED_FEATURE_INDEX.md#ref-cut-library) · [lab.diamond_grading](REGISTERED_FEATURE_INDEX.md#lab-diamond-grading)

## Examination Workbench

<a id="lab-examination-workbench"></a>
### Unified Professional Examination Workbench

**Feature ID:** lab.examination_workbench

**Purpose and output:** Unifies item identification, multi-metal records (with observed stamps text-only), multi-gemstone entries, linked Inclusion Plots, period/construction assessment, component-level Condition/Damage/Repairs logs, user-supplied Provenance & local photos, Cost/Value Worksheet (Markup vs. Gross Margin), Trade Description Builder, and multi-page PDF / TXT / JSON export.

**When to use:** When conducting a complete, structured offline examination of a ring, necklace, brooch, watch-case jewel, or estate piece.

**Units:** g, ct, mm, user currency · PDF / TXT / JSON

**Interpretation:** Every field distinguishes Observed, Measured, Estimated, and User-Supplied Provenance so working examination records stay transparent and defensible.

**Required inputs**

- Item title and observed component entries

**Optional inputs**

- Linked inclusion plots, local photos, condition/repair notes, user-supplied provenance, cost figures

**Procedure**

1. Create a new Dossier (or open a saved one) and enter item overview and observed metal stamps/signatures.
2. Add each gemstone (with measured/estimated weights and optional linked Inclusion Plot) and metal component.
3. Log component-level Condition, Damage, or Prior Repairs and any user-supplied Provenance.
4. Generate the structured Trade Description, review the Cost Worksheet, and export as PDF, TXT, or JSON Backup.

**Assumptions**

- 100% local device storage; zero cloud syncing or client-data transmission.

**Scientific limits**

- Workbench dossiers are practitioner examination worksheets—NOT official gemological laboratory certificates or formal USPAP-compliant legal appraisals.

**Reference titles**

- Professional Gemological Examination & Appraisal Preparation Standards

**Related tools:** [lab.inclusion_plotter](REGISTERED_FEATURE_INDEX.md#lab-inclusion-plotter) · [tool.jewelry_description_builder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-description-builder)

## Precious Metals

<a id="lab-precious-metals"></a>
### Precious Metals & Alloy Calculators (15 Tools)

**Feature ID:** lab.precious_metals

**Purpose and output:** Performs exact metallurgical mass, fineness, dilution/enrichment, rule-of-mixtures alloy density, metal replacement (equal volume), refining recovery, net metal weight, and solder composition math.

**When to use:** At the bench, trade counter, or buying desk for gold, silver, platinum, and palladium calculations.

**Units:** g, ozt, dwt, K (0–24), ‰ (0–1000), Zolotnik (0–96), Loth (0–16)

**Interpretation:** Melt values reflect pure metal content at your entered spot price before refining charges, assay deductions, or labor.

**Formula:** Fine Mass = Gross × (Fineness / 1000); Melt Value = (Fine Mass / 31.1034768) × Spot_ozt; Dilution Add = m × (P₁ / P₂ − 1)

**Precision:** Exact stoichiometry to 0.001 g and $0.01.

**Required inputs**

- Weight, karat/fineness, and optional user-entered spot price or target karat

**Procedure**

1. Pick one of the 15 Precious Metals & Alloy calculators.
2. Enter measured mass and fineness (or alloy preset); enter current spot price manually offline for melt calculations.
3. Inspect the formula, classification badge (Exact Mathematical vs. Geometric Estimate), and assumptions.

**Variables**

- m = starting alloy mass (g)
- P₁, P₂ = starting and target fineness
- Spot_ozt = user spot price per troy oz

**Assumptions**

- 1 troy oz = 31.1034768 g; 24K = 1000‰; 18K = 750‰; 14K = 583.33‰ (plumb) / 585‰ (European hallmark).

**Scientific limits**

- Never relies on live web spot feeds; rule-of-mixtures density assumes ideal non-porous solid alloys.

**Reference titles**

- World Gold Council
- ASTM Precious Metal Fineness Standards
- ISO 9202

**Related tools:** [ref.precious_metals](REGISTERED_FEATURE_INDEX.md#ref-precious-metals) · [lab.rings_settings](REGISTERED_FEATURE_INDEX.md#lab-rings-settings) · [lab.manufacturing_bench](REGISTERED_FEATURE_INDEX.md#lab-manufacturing-bench)

<a id="lab-bracelets-bangles"></a>
### Bracelet & Bangle Calculators (7 Tools)

**Feature ID:** lab.bracelets_bangles

**Purpose and output:** Computes exact Ramanujan ellipse perimeters, hollow tube cross-sections, tennis bracelet stone counts/TCW, link totals, and resizing deltas.

**When to use:** When quoting hollow vs. solid gold bangles, planning tennis bracelets, or sizing hinged oval bangles.

**Units:** mm, in, g, ct, g/cm³

**Interpretation:** Hollow bangle weights are highly sensitive to wall thickness (±0.1 mm changes weight substantially).

**Formula:** Hollow Volume ≈ Perimeter × π × (a·b − (a−t)·(b−t)); Mass = V × ρ

**Precision:** Geometric estimate; verify hinge/clasp weight separately.

**Required inputs**

- Inside diameter/axes (mm), width, thickness/wall thickness, alloy density, or stone diameter

**Procedure**

1. Select the specific bracelet/bangle calculator.
2. Enter geometry and alloy density (or stone size for tennis bracelets).
3. Review the live cross-section diagram and mass/TCW result.

**Variables**

- a, b = outer semi-axes
- t = wall thickness
- ρ = alloy density (g/cm³)

**Assumptions**

- Oval perimeter uses Ramanujan's high-accuracy ellipse approximation (< 0.001% error).

**Scientific limits**

- Hinges, box clasps, and internal safety tongues add extra weight beyond the uniform tube body.

**Reference titles**

- Ramanujan Ellipse Approximation
- Bench Jewelry Fabrication Math

**Related tools:** [lab.necklaces_chains](REGISTERED_FEATURE_INDEX.md#lab-necklaces-chains) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [calc.parcel](REGISTERED_FEATURE_INDEX.md#calc-parcel)

<a id="lab-necklaces-chains"></a>
### Necklace & Chain Calculators (8 Tools)

**Feature ID:** lab.necklaces_chains

**Purpose and output:** Reuses MineralAtlas's canonical PearlEngine strand math to solve bead/diamond rivière layouts, chain gram-per-cm scaling, and nested multi-strand drops.

**When to use:** When designing rivière necklaces, estimating chain weights for custom lengths, or stringing bead strands.

**Units:** in, cm, mm, g, ct

**Interpretation:** Chain weight scales linearly with length for identical gauge and weave; multi-strand necklaces require progressive drape steps (typically 1.5–2.5 cm per row) to lie flat.

**Formula:** Chain Mass = Reference Mass × (Target Length / Reference Length)

**Precision:** Exact linear scaling for uniform chains; geometric estimate for graduated rivières.

**Required inputs**

- Target length (in/cm), bead/stone diameter or g/cm chain rate, clasp length

**Procedure**

1. Select the necklace/chain calculator.
2. Enter finished length, stone/bead diameter or reference chain weight, and clasp allowance.

**Variables**

- Target Length, Reference Length = matching length units (in or cm)

**Assumptions**

- Assumes uniform link gauge along the chain.

**Scientific limits**

- Heavy decorative clasps or center drops should be weighed separately.

**Reference titles**

- Standard Necklace Length Trade Conventions
- MineralAtlas PearlEngine

**Related tools:** [lab.pearl.strand](REGISTERED_FEATURE_INDEX.md#lab-pearl-strand) · [atlas.chain_constructions](REGISTERED_FEATURE_INDEX.md#atlas-chain-constructions)

<a id="lab-earrings"></a>
### Earring Calculators & Matching Assistant (5 Tools)

**Feature ID:** lab.earrings

**Purpose and output:** Computes stud TCW, torus-volume hoop weight, inside-out stone counts, pair mass, and objective user-tolerance pair matching.

**When to use:** When matching loose stones for earrings or estimating hoop/stud weight and melee requirements.

**Units:** mm, ct, g, % tolerance

**Interpretation:** Earring matching checks your exact trade tolerance thresholds across diameter, depth, and carat weight.

**Formula:** Torus Volume V = 2π² · R · r² (solid); Inside-out count ≈ (Arc_outer + Arc_inner) / pitch

**Precision:** Geometric estimate for hoops; exact tolerance checks for pair matching.

**Required inputs**

- Stone diameter/ct or hoop OD/tube gauge & user matching tolerances

**Procedure**

1. Choose Stud, Hoop, Inside-Out Hoop, Pair Weight, or Matching Assistant.
2. Set your own diameter/weight/depth tolerances for matching—zero invented universal scores.

**Variables**

- R = major hoop radius
- r = tube cross-section radius

**Assumptions**

- Hoop weight models circular or elliptical torus volume.

**Scientific limits**

- Posts, friction backs, and leverback hinges add minor fixed metal weight.

**Reference titles**

- Jewelry Bench Manufacturing Math

**Related tools:** [calc.parcel](REGISTERED_FEATURE_INDEX.md#calc-parcel) · [calc.weight_estimator](REGISTERED_FEATURE_INDEX.md#calc-weight-estimator)

<a id="lab-rings-settings"></a>
### Ring & Setting Calculators (8 Tools)

**Feature ID:** lab.rings_settings

**Purpose and output:** Calculates Pappus revolution band weights across flat/court/half-round/knife-edge profiles, resizing metal delta, eternity/halo/pavé/channel stone counts, and neutral-axis bezel strip length.

**When to use:** When quoting custom rings, cutting bezel wire to length, or estimating melee needed for eternity, halo, or pavé designs.

**Units:** mm, US/UK/EU size, g, ct

**Interpretation:** Bezel strip length uses the neutral bending axis π·(D_stone + t_wall) so the soldered seam fits snugly without stretching.

**Formula:** Band Volume = π·(ID + t)·w·t·k_profile; Bezel Strip = π·(D + t_wall)

**Precision:** Geometric estimate (±5% on plain bands).

**Required inputs**

- Ring size/ID (mm), band width/thickness, alloy density, or stone diameter & spacing

**Procedure**

1. Pick Ring Band Weight, Resizing, Eternity, Halo, Pavé, Channel, or Bezel Strip.
2. Enter dimensions and metal density.
3. Review the live cross-section or stone-circle Canvas diagram.

**Variables**

- ID = inside diameter (mm)
- w = width (mm)
- t = thickness (mm)
- k_profile = cross-section fill factor

**Assumptions**

- Honeycomb pavé assumes hexagonal close packing with user bead clearance.

**Scientific limits**

- Heavy under-galleries, cathedral shoulders, and pierced filigree require CAD volume or wax weighing for exact casting charge.

**Reference titles**

- Pappus's Centroid Theorem
- Bench Bezel Bending Neutral-Axis Formula

**Related tools:** [calc.ring_size](REGISTERED_FEATURE_INDEX.md#calc-ring-size) · [atlas.gemstone_settings](REGISTERED_FEATURE_INDEX.md#atlas-gemstone-settings) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals)

<a id="ref-precious-metals"></a>
### Precious Metals Metallurgy & Purity Reference

**Feature ID:** ref.precious_metals

**Purpose and output:** Catalogs densities, melting ranges, Vickers hardness, compositions, tarnish behavior, nominal purity stamps (text reference only), and XRF/acid/fire-assay testing limitations.

**When to use:** When checking alloy density/melting point before torch work or reviewing what XRF can and cannot detect on plated/bimetallic pieces.

**Units:** g/cm³, °C, HV, ‰

**Interpretation:** XRF penetrates only a few tens of microns—heavy gold-filled or plated layers can fool surface XRF unless verified deeply.

**Required inputs**

- Search or filter by alloy family, stamp, or testing method

**Procedure**

1. Browse Alloys, Fineness Systems, Purity Stamps, or Assay/Testing Methods.

**Assumptions**

- Contains text-based nominal purity stamp tables only; no hallmark photograph databases.

**Scientific limits**

- Purity stamps are claims, never proof of assay; fire assay (cupellation) remains the definitive gold assay standard.

**Reference titles**

- World Gold Council
- ISO 9202
- Precious Metals Metallurgy Handbooks

**Related tools:** [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [atlas.plating_coatings](REGISTERED_FEATURE_INDEX.md#atlas-plating-coatings)

## Manufacturing Plating

<a id="lab-manufacturing-bench"></a>
### Manufacturing & Bench Jeweler Calculators (11 Tools)

**Feature ID:** lab.manufacturing_bench

**Purpose and output:** Covers everyday bench fabrication (wire, sheet, tube, AWG/SWG ASTM B258, jump ring aspect ratio), lost-wax casting (wax-to-metal density ratio, linear vs. volumetric shrinkage, yield), and pricing (Markup vs. Gross Margin).

**When to use:** Before casting flasks, ordering wire/sheet stock, making chainmaille jump rings, or pricing manufactured pieces accurately.

**Units:** mm, AWG/SWG, g, g/cm³, %

**Interpretation:** A 100% markup (2× keystone) equals a 50% gross margin—never confuse markup on cost with margin on retail price.

**Formula:** Cast Metal (g) = W_wax × (ρ_metal / ρ_wax); Gross Margin% = (Price − Cost)/Price × 100; Markup% = (Price − Cost)/Cost × 100

**Precision:** Exact ASTM B258 gauge math and exact financial margin/markup equations.

**Required inputs**

- Wax weight, wire/sheet dimensions, gauge #, or cost/target margin %

**Procedure**

1. Select any of the 11 manufacturing calculators.
2. Enter bench measurements and alloy density.
3. In Jewelry Pricing, compare Markup % vs. Gross Margin % side by side to avoid costly pricing confusion.

**Variables**

- W_wax = wax weight (g)
- ρ_metal, ρ_wax = densities (g/cm³)

**Assumptions**

- Wax-to-metal calculates net piece weight; always add your foundry's sprue and button reserve.

**Scientific limits**

- Casting shrinkage varies by alloy, investment, flask temperature, and rubber/3D-resin mold; user enters shop-verified shrinkage %.

**Reference titles**

- ASTM B258 Wire Gauge Standard
- Lost-Wax Jewelry Casting Reference

**Related tools:** [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [lab.plating_surface](REGISTERED_FEATURE_INDEX.md#lab-plating-surface) · [atlas.decorative_enameling](REGISTERED_FEATURE_INDEX.md#atlas-decorative-enameling)

<a id="lab-plating-surface"></a>
### Plating & Surface Treatment Calculators (6 Tools)

**Feature ID:** lab.plating_surface

**Purpose and output:** Applies Faraday's Laws of Electrolysis for Rhodium, Gold, Silver, Platinum, Palladium, Nickel, and Copper coatings alongside thickness unit conversions (US FTC 2.5 µm Vermeil benchmark).

**When to use:** When checking theoretical plating deposit mass, coating thickness standards, current density (A/dm² ↔ ASF), or deposition time.

**Units:** µm, nm, µin, dm², A/dm², ASF, g, seconds/minutes

**Interpretation:** Vermeil (US FTC) requires at least 2.5 µm of ≥10K gold over sterling silver; rhodium flash on white gold is typically 0.05–0.5 µm.

**Formula:** m = ρ·A·d; t(s) = (m · z · F) / (M · I · η)

**Precision:** Exact theoretical Faraday's Law calculation.

**Required inputs**

- Coating metal, surface area (dm² or cm²), target thickness (µm), current density & cathode efficiency %

**Procedure**

1. Pick a plating calculator and choose the deposited metal (e.g., Rhodium or 24K Gold).
2. Enter piece surface area, target thickness, current density, and bath cathode efficiency %.

**Variables**

- ρ = metal density
- A = area
- d = thickness
- z = valence
- F = 96485.33 C/mol
- M = molar mass
- I = current (A)
- η = cathode efficiency

**Assumptions**

- Faraday constant F = 96,485.33212 C/mol; uniform current distribution assumed.

**Scientific limits**

- Theoretical electrochemistry ONLY—MineralAtlas strictly excludes hazardous chemical bath recipes. High-current edges plate thicker than recessed galleries.

**Reference titles**

- Faraday's Laws of Electrolysis
- US FTC Jewelry Guides (16 CFR Part 23)

**Related tools:** [atlas.plating_coatings](REGISTERED_FEATURE_INDEX.md#atlas-plating-coatings) · [lab.manufacturing_bench](REGISTERED_FEATURE_INDEX.md#lab-manufacturing-bench)

<a id="atlas-surface-finishes"></a>
### Metal Surface Finishes Reference (22 Finishes)

**Feature ID:** atlas.surface_finishes

**Purpose and output:** Distinguishes mechanical abrasives, engraving/hammer textures, and oxidized patinas with wear progression and refinishing notes.

**When to use:** When identifying surface textures on estate or designer pieces or advising clients on matte/satin finish maintenance.

**Units:** Texture & maintenance classification

**Interpretation:** Fine satin and sandblasted finishes burnish glossy over wear, whereas high polish develops micro-scratches toward satin.

**Required inputs**

- Search or browse 22 surface finishes

**Procedure**

1. Select a finish (e.g., Florentine or Reticulated) to inspect how it is created and how it wears.

**Assumptions**

- Mechanical finishes alter surface topography without changing bulk alloy purity.

**Scientific limits**

- Avoid aggressive buffing on antique patinas, guilloché, or chased surfaces where sharp edges define value.

**Reference titles**

- Goldsmithing & Metal Surface Finishing Manuals

**Related tools:** [atlas.plating_coatings](REGISTERED_FEATURE_INDEX.md#atlas-plating-coatings) · [atlas.decorative_enameling](REGISTERED_FEATURE_INDEX.md#atlas-decorative-enameling)

<a id="atlas-plating-coatings"></a>
### Plating, Coatings & Surface Treatments (18 Profiles)

**Feature ID:** atlas.plating_coatings

**Purpose and output:** Clarifies metallurgical bonding mechanisms, regulatory thickness thresholds, wear limits, and direct links to the Faraday Plating Calculators.

**When to use:** When distinguishing gold-filled from electroplated or vermeil, or advising on black rhodium / PVD wear.

**Units:** Microns (µm), bonding class, FTC/CIBJO terminology

**Interpretation:** Gold-filled is mechanically pressure-bonded (typically 1/20 by weight), vastly thicker than flash electroplating; PVD/DLC coatings are vapor-deposited and cannot be spot-repaired easily.

**Required inputs**

- Browse or search 18 coating profiles

**Procedure**

1. Inspect any coating profile to verify thickness rules and repair/polishing caveats.
2. Tap the linked Plating Calculator for quantitative thickness/time math.

**Assumptions**

- Reflects US FTC Jewelry Guides and European hallmarking distinctions.

**Scientific limits**

- Historical mercury fire-gilding (ormolu) requires preservation awareness and must never be torch-heated.

**Reference titles**

- US FTC Jewelry Guides
- CIBJO Precious Metals Blue Book

**Related tools:** [lab.plating_surface](REGISTERED_FEATURE_INDEX.md#lab-plating-surface) · [ref.precious_metals](REGISTERED_FEATURE_INDEX.md#ref-precious-metals)

<a id="atlas-decorative-enameling"></a>
### Decorative, Manufacturing & Enameling Techniques (30 Profiles)

**Feature ID:** atlas.decorative_enameling

**Purpose and output:** Explains traditional and modern fabrication methods alongside all 8 classical enamel techniques (Plique-à-jour, Cloisonné, Champlevé, Basse-taille, Guilloché, Grisaille, Painted, En Ronde Bosse).

**When to use:** When identifying enamel techniques, distinguishing hand-fabricated/die-struck work from lost-wax casting, or checking heat/cleaning safety.

**Units:** Craftsmanship & bench-care profiles

**Interpretation:** Vitreous enamel is fused glass—never put enameled jewelry in ultrasonic cleaners, harsh acids, or uncontrolled torch heat.

**Required inputs**

- Browse Manufacturing/Decorative or Enameling profiles

**Procedure**

1. Inspect visual diagnostic clues (e.g., window-like backless translucent plique-à-jour vs. recessed champlevé) and cleaning warnings.

**Assumptions**

- Distinguishes true kiln-fired vitreous glass enamel from modern cold resin/epoxy coatings.

**Scientific limits**

- Cold-enamel resin repairs on antique vitreous enamel require careful 10×/UV inspection.

**Reference titles**

- Untracht — Jewelry Concepts and Technology
- Enameling Scholarship

**Related tools:** [atlas.surface_finishes](REGISTERED_FEATURE_INDEX.md#atlas-surface-finishes) · [lab.manufacturing_bench](REGISTERED_FEATURE_INDEX.md#lab-manufacturing-bench) · [history.jewelry_atlas](REGISTERED_FEATURE_INDEX.md#history-jewelry-atlas)

## Jewelry Design

<a id="atlas-jewelry-styles"></a>
### Jewelry Styles & Models Atlas (68 Forms)

**Feature ID:** atlas.jewelry_styles

**Purpose and output:** Illustrates and defines 68 jewelry silhouettes (Solitaire, Toi et Moi, Rivière, Lavalier, Sautoir, Festoon, Girandole, Dormeuse, Parure, Jabot, En Tremblant) plus Farshid Roshanravan's 2011 'Periods of Vintage & Estate Jewelry' educational reference.

**When to use:** When naming a jewelry silhouette accurately in an appraisal, catalog, or client consultation.

**Units:** Illustrated stylistic terminology

**Interpretation:** Precise form vocabulary (e.g., Lavalier vs. Négligé vs. Festoon) elevates appraisal and inventory clarity.

**Required inputs**

- Search or filter by jewelry category

**Procedure**

1. Filter by Rings, Earrings, Necklaces, Bracelets, Brooches, or open the Vintage & Estate tab for 'Periods of Vintage & Estate Jewelry'.
2. Tap any form for structural cues and historical links.

**Assumptions**

- All 68 profiles include crisp offline vector illustrations.

**Scientific limits**

- Regional trade names sometimes overlap (e.g., French vs. American usage).

**Reference titles**

- Farshid Roshanravan — Periods of Vintage & Estate Jewelry (2011)
- Standard Jewelry Nomenclature

**Related tools:** [atlas.gemstone_settings](REGISTERED_FEATURE_INDEX.md#atlas-gemstone-settings) · [atlas.jewelry_anatomy](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-anatomy) · [tool.jewelry_description_builder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-description-builder)

<a id="atlas-gemstone-settings"></a>
### Gemstone Setting Atlas & Comparison (25 Settings)

**Feature ID:** atlas.gemstone_settings

**Purpose and output:** Separates retention mechanism (Prong, Bezel, Pavé, Channel, Bar, Flush, Invisible, Tension, Closed-Back Foil) and compares any two settings side by side.

**When to use:** When inspecting setting wear, advising clients on stone protection (e.g., emerald in bezel vs. prong), or documenting mounting architecture.

**Units:** Structural & bench durability profiles

**Interpretation:** Tension and Invisible settings carry high risk during resizing—always review repair warnings before accepting bench jobs.

**Required inputs**

- Browse 25 settings or select Setting A vs. Setting B

**Procedure**

1. Open any setting profile to inspect stone retention, failure risks, and ultrasonic/repair notes.
2. Use Compare Settings to contrast e.g. Bezel vs. Shared Prong.

**Assumptions**

- Focuses on structural gem-retention mechanics rather than decorative marketing names.

**Scientific limits**

- Real-world durability depends heavily on alloy hardness, seat cutting, and wearer habits.

**Reference titles**

- Revere — Professional Goldsmithing
- GIA Bench & Mounting Reference

**Related tools:** [atlas.jewelry_anatomy](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-anatomy) · [lab.rings_settings](REGISTERED_FEATURE_INDEX.md#lab-rings-settings) · [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench)

<a id="atlas-chain-constructions"></a>
### Chain Styles & Link Construction Atlas (21 Chains)

**Feature ID:** atlas.chain_constructions

**Purpose and output:** Details link geometry, solid vs. hollow durability, kink susceptibility, and bench repair limitations linked to Chain Weight calculators.

**When to use:** When identifying chain weaves for descriptions or advising clients on durability and repairability.

**Units:** Weave structure & repairability tiers

**Interpretation:** Herringbone, Omega, and Snake chains kink permanently if folded; Box, Franco, and solid Curb/Cable chains offer superior everyday durability.

**Required inputs**

- Search or browse 21 chain weaves

**Procedure**

1. Select a chain style to inspect its weave structure, wear points, and repair cautions.

**Assumptions**

- Solid links always outlast hollow electroformed/tubular equivalents of the same visual width.

**Scientific limits**

- Verify hollow vs. solid status by comparing measured gram weight against expected solid chain weight.

**Reference titles**

- Jewelry Chain Manufacturing & Repair Reference

**Related tools:** [lab.necklaces_chains](REGISTERED_FEATURE_INDEX.md#lab-necklaces-chains) · [atlas.clasps_findings](REGISTERED_FEATURE_INDEX.md#atlas-clasps-findings)

<a id="atlas-clasps-findings"></a>
### Clasps, Findings & Mechanisms Atlas (24 Mechanisms)

**Feature ID:** atlas.clasps_findings

**Purpose and output:** Profiles mechanical locks, spring failure points, safety catches, and historical usage ranges without over-dating pieces solely from a clasp.

**When to use:** During security checks of estate pieces, brooch examinations, or repair intake.

**Units:** Mechanical structure & historical context

**Interpretation:** Clasps and pin stems are among the most frequently replaced components on antique jewelry—never date an entire piece from a clasp alone.

**Required inputs**

- Search or browse 24 clasp/finding profiles

**Procedure**

1. Inspect clasp locking mechanics, wear checkpoints (spring tension, tongue wear, figure-8 safety), and historical notes.

**Assumptions**

- Focuses on mechanical integrity and period context.

**Scientific limits**

- Steel internal springs inside lobster/spring-ring clasps can corrode in chemicals or trigger magnets even on solid gold pieces.

**Reference titles**

- Antique Jewelry Findings & Bench Repair Reference

**Related tools:** [history.period_assistant](REGISTERED_FEATURE_INDEX.md#history-period-assistant) · [atlas.jewelry_anatomy](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-anatomy)

<a id="atlas-jewelry-anatomy"></a>
### Interactive Jewelry Anatomy (10 Zoomable Diagrams)

**Feature ID:** atlas.jewelry_anatomy

**Purpose and output:** Labels every structural component of rings, prongs, bezels, galleries, bangles, chains, earrings, brooches, and clasps interactively.

**When to use:** When verifying exact anatomical terminology (cathedral arch, under-gallery bridge, bearing seat, azured open back, bail) for repairs or appraisals.

**Units:** Interactive pinch-to-zoom technical vectors

**Interpretation:** Shared precise anatomy language prevents bench-repair misunderstandings between sales staff, appraisers, and goldsmiths.

**Required inputs**

- Select any of the 10 diagrams and tap numbered hotspots

**Procedure**

1. Pick an anatomy diagram (e.g., Ring Anatomy or Bezel Cross-Section).
2. Pinch to zoom and tap any hotspot to inspect its definition and open the Dictionary entry.

**Assumptions**

- Diagrams illustrate canonical jewelry structural geometry.

**Scientific limits**

- Custom haute joaillerie designs may combine multiple structural forms.

**Reference titles**

- MineralAtlas Technical Anatomy Drawings & Dictionary

**Related tools:** [ref.dictionary](REGISTERED_FEATURE_INDEX.md#ref-dictionary) · [atlas.gemstone_settings](REGISTERED_FEATURE_INDEX.md#atlas-gemstone-settings) · [tool.jewelry_description_builder](REGISTERED_FEATURE_INDEX.md#tool-jewelry-description-builder)

<a id="tool-jewelry-description-builder"></a>
### Professional Jewelry Description Builder

**Feature ID:** tool.jewelry_description_builder

**Purpose and output:** Assembles clean professional inventory or appraisal-prep descriptions from structured metal, style, setting, finish, gemstone, and condition inputs.

**When to use:** For fast single-piece trade descriptions—or step up to Examination Workbench for full multi-stone dossiers with linked plots and PDF export.

**Units:** Structured trade nomenclature

**Interpretation:** Maintains disciplined separation between stamped/observed claims and independently tested measurements.

**Required inputs**

- Jewelry category, metal/stamp, style/setting, and stone summary

**Procedure**

1. Fill observed, measured, and estimated fields cleanly.
2. Copy the generated trade description or continue in Examination Workbench.

**Assumptions**

- Offline local composition with zero cloud transmission.

**Scientific limits**

- Prepares structured examination wording; formal appraisals remain the responsibility of a credentialed appraiser.

**Reference titles**

- Jewelry Appraisal & Trade Description Best Practices

**Related tools:** [lab.examination_workbench](REGISTERED_FEATURE_INDEX.md#lab-examination-workbench) · [atlas.jewelry_styles](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-styles) · [lab.pearl.examine](REGISTERED_FEATURE_INDEX.md#lab-pearl-examine)

<a id="tool-jewelry-gift-finder"></a>
### Interactive Jewelry Gift Finder

**Feature ID:** tool.jewelry_gift_finder

**Purpose and output:** Ranks offline gemstone gift recommendations across 7 occasions (Birthday, Wedding Anniversary, Engagement, New Baby/Push Present, Graduation, Everyday Wear, Collector/Statement) while surfacing real Mohs hardness and care warnings.

**When to use:** When recommending gemstones that balance sentimental meaning (birth month/anniversary) with realistic everyday wearability and bench care.

**Units:** Multi-criteria offline recommendation filter

**Interpretation:** For daily-wear engagement or anniversary rings, select 'High Everyday (Mohs 7.5–10)'; reserve delicate or cleavage-prone stones (Opal, Pearl, Turquoise, Topaz, Emerald) for pendants, earrings, or protective bezel settings.

**Required inputs**

- Occasion selection

**Optional inputs**

- Birth Month
- Anniversary Year
- Durability Filter
- Color keyword
- Metal keyword

**Procedure**

1. Select the gifting Occasion (e.g., Engagement, Birthday, Everyday Wear).
2. Optionally add a Birth Month, Anniversary Year, Durability tier, Color, or Metal filter.
3. Review ranked recommendations, Mohs/durability alerts, and suggested jewelry styles.
4. Jump directly to Encyclopedia, Design & Settings, Metals Lab, or Calibrated Size Guide.

**Assumptions**

- Recommendations prioritize verified gemological durability alongside traditional/modern occasion lists.

**Scientific limits**

- Pricing, local availability, and individual stone clarity/treatment quality must always be verified in person.

**Reference titles**

- GIA Gemstone Care & Durability Guidelines
- JA / AGTA Birthstone & Anniversary Tables

**Related tools:** [ref.birthstones_traditions](REGISTERED_FEATURE_INDEX.md#ref-birthstones-traditions) · [atlas.jewelry_styles](REGISTERED_FEATURE_INDEX.md#atlas-jewelry-styles) · [lab.precious_metals](REGISTERED_FEATURE_INDEX.md#lab-precious-metals) · [calc.calibrated](REGISTERED_FEATURE_INDEX.md#calc-calibrated)
