# MineralAtlas — Help System Coverage Report

**Version:** `v1.0.0` (Build 46) · **Machine-Readable Inventory:** `docs/help_coverage_inventory.json`

## 1. Executive Coverage Summary

- **Registered Application Features (`FeatureRegistry`):** `88`
- **Features with Bespoke Non-Generic Help Entries (`HelpRegistry`):** `88 / 88` (**100.0%**)
- **Missing Feature IDs:** `0`
- **Total Offline Help Entries (Features + 6 Workspaces + 5 Guides):** `99`
- **Help Center Categories Populated:** `22 / 22`
- **Independently Verified Practical Examples:** `18`

## 2. 22 Help Center Categories

| # | Category | Entries | Summary |
|---:|---|---:|---|
| 1 | **Getting Started** | 2 | Offline-first overview, onboarding & core concepts |
| 2 | **Navigation & Workspaces** | 3 | 6 workspaces, pinning, search & landscape support |
| 3 | **Mineral Encyclopedia** | 7 | Browse, search, compare & study mineral profiles |
| 4 | **Gemstone Encyclopedia** | 7 | 91 gemstones, look-alike separation & bench care |
| 5 | **Identification Engine** | 4 | Quick, Gemology & Mineralogy diagnostic matching |
| 6 | **Optical Tools (RI, DR, Critical Angle, Spectra, UV)** | 10 | Refractometer, spectra, UV & Raman conversions |
| 7 | **Weight & Calibrated Calculators** | 6 | Forward, reverse, cabochon, calibrated & parcel math |
| 8 | **Diamond & Fancy Colored Diamond Laboratories** | 11 | D–Z, FL–I3, proportions, LGD screening & 27-hue FCD |
| 9 | **Pearl Laboratory** | 7 | GIA 7 Value Factors, 19-hue wheel, weight & strands |
| 10 | **Unified Inclusion Plotter** | 1 | Diamond, Colored Stone & Custom Crown/Pavilion plots |
| 11 | **Jewelry Workspace** | 2 | Dedicated jewelry hub for metals, design & history |
| 12 | **Precious Metals & Jeweler's Calculators** | 6 | 60 validated alloy, ring, chain, casting & plating tools |
| 13 | **Jewelry Design, Styles, Settings & Anatomy** | 7 | 208 illustrated profiles, 10 anatomy diagrams & builder |
| 14 | **Manufacturing, Finishes & Surface Treatments** | 5 | Finishes, coatings, Faraday plating & casting |
| 15 | **Jewelry History & Period Identification** | 8 | 42 global/Western eras, houses, cut evolution & dating |
| 16 | **Interactive Knowledge Maps** | 3 | 12 zoomable mind maps & timelines (748 nodes) |
| 17 | **Trade Color Terminology** | 2 | 16 trade terms, lab criteria, origin limits & ethics |
| 18 | **Treatments & Synthetic Identification** | 2 | AGTA/CIBJO codes, emerald fillers & separation |
| 19 | **Professional Examination Workbench** | 1 | Multi-stone dossiers, condition, provenance & PDF/JSON |
| 20 | **Exports, Sharing & Offline Backup** | 1 | PNG/SVG/PDF/JSON exports & zero-cloud restore |
| 21 | **Settings, Themes & Customization** | 1 | Dark/AMOLED themes, pins, guidance & reset controls |
| 22 | **Troubleshooting & FAQ** | 3 | Common bench questions, limitations & community links |

## 3. Independently Verified Practical Examples (18 Domains)

| # | Example ID | Domain | Linked Feature | Title |
|---:|---|---|---|---|
| 1 | `ex.weight_oval_sapphire` | Gemstone Weight Estimation | `calc.weight_estimator` | Oval Sapphire Weight Estimation (8.0 × 6.0 × 3.8 mm) |
| 2 | `ex.cabochon_round_quartz` | Cabochon Weight Estimation | `calc.cabochon` | Round Quartz Cabochon Weight (10.0 × 10.0 × 5.0 mm) |
| 3 | `ex.hydrostatic_sg_corundum` | Specific Gravity Calculation | `calc.specific_gravity` | Hydrostatic Specific Gravity of Corundum |
| 4 | `ex.birefringence_corundum` | Birefringence & Refractometer Reading | `calc.birefringence` | Corundum Refractometer & Birefringence Reading |
| 5 | `ex.critical_angle_diamond` | Critical Angle Calculation | `calc.critical_angle` | Critical Angle of Diamond & Corundum in Air |
| 6 | `ex.pearl_strand_princess` | Pearl Strand Count & Weight | `lab.pearl.strand` | 18-Inch Knotted Princess Akoya Pearl Strand |
| 7 | `ex.gold_18k_melt_value` | Precious Metal Karat & Melt Value | `lab.precious_metals` | 18K (750) Gold Fine Content & Melt Value |
| 8 | `ex.alloy_dilution_18k_to_14k` | Alloy Dilution / Enrichment | `lab.precious_metals` | Diluting 18K Gold Down to 14K Plumb Alloy |
| 9 | `ex.ring_band_weight_pt950` | Ring Band Weight Calculation | `lab.rings_settings` | Platinum 950 Wedding Band Weight (US Size 7) |
| 10 | `ex.wax_to_gold_casting` | Wax-to-Metal Casting Weight | `lab.manufacturing_bench` | Lost-Wax to 18K Yellow Gold Casting Weight |
| 11 | `ex.faraday_rhodium_plating` | Electroplating / Faraday Thickness | `lab.plating_surface` | Faraday Rhodium Plating Deposition Time (0.5 µm) |
| 12 | `ex.inclusion_plot_diamond` | Inclusion Plotting Workflow | `lab.inclusion_plotter` | Diamond Round Brilliant Crown & Pavilion Plot [DEMO] |
| 13 | `ex.period_id_edwardian` | Jewelry Period Identification | `history.period_assistant` | Edwardian / Belle Époque Platinum-Topped Ring Assessment |
| 14 | `ex.knowledge_map_art_deco` | Knowledge Map Navigation | `maps.explorer` | Navigating the Jewelry History Knowledge Map to Art Deco |
| 15 | `ex.workbench_demo_dossier` | Examination Workbench Dossier Creation | `lab.examination_workbench` | Multi-Stone Sapphire & Diamond Ring Dossier [DEMO] |
| 16 | `ex.birthstone_october_compare` | Birthstone & Gift Guidance | `tool.birthstone_finder` | October Birthstone Comparison: Opal vs. Tourmaline Everyday Wear |
| 17 | `ex.anniversary_20th_emerald_platinum` | Wedding Anniversary & Precious Metals | `tool.anniversary_finder` | 20th Wedding Anniversary: Emerald & Platinum Specification |
| 18 | `ex.diamond_price_150_f_vs1` | Diamond Pricing & Commercial Math | `calc.diamond_price_calculator` | Bidirectional Diamond Price Calculation [FICTIONAL DEMO] |

## 4. Complete Feature-to-Help Mapping

| Feature ID | Help Title | Category |
|---|---|---|
| `guide.getting_started` | Getting Started with MineralAtlas | Getting Started |
| `guide.navigation` | 6-Workspace Navigation, Pinning & Landscape Rail | Navigation & Workspaces |
| `workspace.discover` | Discover Workspace | Navigation & Workspaces |
| `workspace.explore` | Explore Workspace (Mineral Encyclopedia) | Mineral Encyclopedia |
| `workspace.identify` | Identify Workspace (Diagnostic Identification Engine) | Identification Engine |
| `workspace.gemology` | Gemology Workspace | Gemstone Encyclopedia |
| `workspace.jewelry` | Jewelry Workspace | Jewelry Workspace |
| `workspace.tools` | Tools Workspace | Navigation & Workspaces |
| `guide.exports_backup` | Exports, Sharing & Offline JSON Backup / Restore | Exports, Sharing & Offline Backup |
| `guide.settings_themes` | Settings, Themes, Help Toggles & Non-Destructive Reset | Settings, Themes & Customization |
| `guide.troubleshooting` | Troubleshooting, FAQ & Community Support | Troubleshooting & FAQ |
| `help.center` | MineralAtlas Offline Help Center & User Guide | Getting Started |
| `tool.testing_assistant` | In-App Testing Assistant | Troubleshooting & FAQ |
| `lab.fancy_diamond` | Fancy Color Diamond Laboratory | Diamond & Fancy Colored Diamond Laboratories |
| `lab.fancy_diamond.builder` | Fancy Diamond Description Builder | Diamond & Fancy Colored Diamond Laboratories |
| `lab.fancy_diamond.interpreter` | GIA & Gemewizard Shorthand Interpreter | Diamond & Fancy Colored Diamond Laboratories |
| `lab.fancy_diamond.compare` | Fancy Diamond Color Comparison | Diamond & Fancy Colored Diamond Laboratories |
| `lab.fancy_diamond.science` | Diamond Causes of Color, Types & Screening | Diamond & Fancy Colored Diamond Laboratories |
| `lab.fancy_diamond.studies` | Historic Colored Diamonds & G&G Studies | Diamond & Fancy Colored Diamond Laboratories |
| `lab.pearl` | Pearl Laboratory | Pearl Laboratory |
| `lab.pearl.examine` | Pearl Examination & Description Builder | Pearl Laboratory |
| `lab.pearl.color_shapes` | Pearl Color Lab & Shapes Diagrams | Pearl Laboratory |
| `lab.pearl.weight` | Pearl Weight Estimator | Pearl Laboratory |
| `lab.pearl.strand` | Pearl Strand Calculator | Pearl Laboratory |
| `lab.pearl.compare` | Pearl Quality Comparison | Pearl Laboratory |
| `lab.pearl.encyclopedia` | Pearl Species, X-Ray ID & Treatments | Pearl Laboratory |
| `calc.weight_estimator` | Gemstone Weight Estimator | Weight & Calibrated Calculators |
| `calc.cabochon` | Cabochon Weight Estimator | Weight & Calibrated Calculators |
| `calc.calibrated` | Calibrated Size & Weight | Weight & Calibrated Calculators |
| `calc.reverse_weight` | Reverse Weight Calculator | Weight & Calibrated Calculators |
| `calc.parcel` | Melee and Parcel Calculator | Weight & Calibrated Calculators |
| `calc.specific_gravity` | Specific Gravity Calculator | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `calc.birefringence` | Birefringence Calculator | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `calc.critical_angle` | Critical Angle, Fresnel Reflectance & Brewster Angle Calculator | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `calc.ring_size` | Ring Size Converter | Jewelry Workspace |
| `calc.formula` | Molar Mass Calculator | Mineral Encyclopedia |
| `calc.units` | Unit Converter | Weight & Calibrated Calculators |
| `identify.gemology` | Gemstone Identification (Gemology Mode) | Identification Engine |
| `identify.quick` | Quick Identification | Identification Engine |
| `identify.mineralogy` | Mineral Identification (Mineralogy Mode) | Identification Engine |
| `calc.ri_lookup` | Refractive Index Lookup | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `calc.compare_minerals` | Mineral Comparison | Mineral Encyclopedia |
| `ref.gem_atlas` | Gem Property Atlas (GIA Charts A & B) | Gemstone Encyclopedia |
| `ref.cut_library` | Diamond Shapes & Cuts Archive | Diamond & Fancy Colored Diamond Laboratories |
| `lab.diamond_grading` | Diamond Color (D–Z) & Clarity Reference | Diamond & Fancy Colored Diamond Laboratories |
| `lab.diamond_proportions` | Diamond Proportions & Cut Geometry Analyzer | Diamond & Fancy Colored Diamond Laboratories |
| `lab.lgd_screening` | Diamond Types & LGD Screening Workflow | Diamond & Fancy Colored Diamond Laboratories |
| `lab.absorption_spectra` | Absorption Spectrum Atlas (400–700 nm) | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `lab.uv_fluorescence` | UV Fluorescence Atlas (LWUV 365 / SWUV 254) | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `lab.refractometer` | Interactive Gemological Refractometer | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `lab.spectroscopy_units` | Spectroscopy Unit & Raman Shift Converter | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `ref.origins_atlas` | Gemstone Origins & Provenance Atlas | Gemstone Encyclopedia |
| `ref.optical_phenomena` | Optical Phenomena Atlas | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `lab.treatments_synthetics` | Treatments & Enhancement Codes | Treatments & Synthetic Identification |
| `lab.separation_assistant` | Natural vs. Synthetic & Simulant Separation | Treatments & Synthetic Identification |
| `ref.gemstone_encyclopedia` | Gemstone Encyclopedia & Care Advisor | Gemstone Encyclopedia |
| `ref.gemstone_comparison` | Side-by-Side Gemstone Comparison | Gemstone Encyclopedia |
| `ref.trade_color_terms` | Gemstone Trade Color Terminology Atlas | Trade Color Terminology |
| `ref.color_lab` | Hue, Tone and Saturation (ColorLab) | Trade Color Terminology |
| `ref.dictionary` | Gem & Mineral Dictionary | Mineral Encyclopedia |
| `ref.optics` | Optical Properties Reference | Optical Tools (RI, DR, Critical Angle, Spectra, UV) |
| `ref.mohs` | Mohs & Knoop Hardness Scale | Mineral Encyclopedia |
| `ref.periodic_table` | Periodic Table of Elements | Mineral Encyclopedia |
| `ref.crystals` | Crystal Systems | Mineral Encyclopedia |
| `history.jewelry_atlas` | Jewelry History Atlas | Jewelry History & Period Identification |
| `history.cut_evolution` | Historical Diamond Cut Evolution | Jewelry History & Period Identification |
| `history.mourning` | Mourning & Sentimental Jewelry | Jewelry History & Period Identification |
| `history.houses` | Important Jewelry Houses & Designers | Jewelry History & Period Identification |
| `history.period_assistant` | Jewelry Period Identification Assistant | Jewelry History & Period Identification |
| `maps.explorer` | Interactive Knowledge Map Explorer | Interactive Knowledge Maps |
| `lab.colored_stone_clarity` | Colored Stone Clarity Types (Type I / II / III) | Gemstone Encyclopedia |
| `lab.cutting_quality` | Colored Stone Cutting Quality Evaluator | Gemstone Encyclopedia |
| `lab.inclusion_plotter` | Unified Gemstone & Diamond Inclusion Plotter | Unified Inclusion Plotter |
| `lab.examination_workbench` | Unified Professional Examination Workbench | Professional Examination Workbench |
| `lab.precious_metals` | Precious Metals & Alloy Calculators (15 Tools) | Precious Metals & Jeweler's Calculators |
| `lab.bracelets_bangles` | Bracelet & Bangle Calculators (7 Tools) | Precious Metals & Jeweler's Calculators |
| `lab.necklaces_chains` | Necklace & Chain Calculators (8 Tools) | Precious Metals & Jeweler's Calculators |
| `lab.earrings` | Earring Calculators & Matching Assistant (5 Tools) | Precious Metals & Jeweler's Calculators |
| `lab.rings_settings` | Ring & Setting Calculators (8 Tools) | Precious Metals & Jeweler's Calculators |
| `lab.manufacturing_bench` | Manufacturing & Bench Jeweler Calculators (11 Tools) | Manufacturing, Finishes & Surface Treatments |
| `lab.plating_surface` | Plating & Surface Treatment Calculators (6 Tools) | Manufacturing, Finishes & Surface Treatments |
| `ref.precious_metals` | Precious Metals Metallurgy & Purity Reference | Precious Metals & Jeweler's Calculators |
| `atlas.jewelry_styles` | Jewelry Styles & Models Atlas (68 Forms) | Jewelry Design, Styles, Settings & Anatomy |
| `atlas.gemstone_settings` | Gemstone Setting Atlas & Comparison (25 Settings) | Jewelry Design, Styles, Settings & Anatomy |
| `atlas.surface_finishes` | Metal Surface Finishes Reference (22 Finishes) | Manufacturing, Finishes & Surface Treatments |
| `atlas.plating_coatings` | Plating, Coatings & Surface Treatments (18 Profiles) | Manufacturing, Finishes & Surface Treatments |
| `atlas.chain_constructions` | Chain Styles & Link Construction Atlas (21 Chains) | Jewelry Design, Styles, Settings & Anatomy |
| `atlas.clasps_findings` | Clasps, Findings & Mechanisms Atlas (24 Mechanisms) | Jewelry Design, Styles, Settings & Anatomy |
| `atlas.decorative_enameling` | Decorative, Manufacturing & Enameling Techniques (30 Profiles) | Manufacturing, Finishes & Surface Treatments |
| `atlas.jewelry_anatomy` | Interactive Jewelry Anatomy (10 Zoomable Diagrams) | Jewelry Design, Styles, Settings & Anatomy |
| `tool.jewelry_description_builder` | Professional Jewelry Description Builder | Jewelry Design, Styles, Settings & Anatomy |
| `pub.research` | Creator Research & Publications | Interactive Knowledge Maps |
| `pub.mind_maps` | Educational Mind Maps Catalog | Interactive Knowledge Maps |
| `calc.diamond_price_calculator` | Diamond Price Calculator | Diamond & Fancy Colored Diamond Laboratories |
| `ref.birthstones_traditions` | Birthstones, Anniversaries & Gemstone Traditions | Jewelry History & Period Identification |
| `tool.birthstone_finder` | Interactive Birthstone Finder | Jewelry History & Period Identification |
| `tool.anniversary_finder` | Interactive Wedding Anniversary Finder | Jewelry History & Period Identification |
| `tool.jewelry_gift_finder` | Interactive Jewelry Gift Finder | Jewelry Design, Styles, Settings & Anatomy |
| `beta.feedback` | Beta Testing, Community & Feedback | Troubleshooting & FAQ |
