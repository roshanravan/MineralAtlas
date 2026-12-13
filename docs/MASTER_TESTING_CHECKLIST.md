# MineralAtlas — Master Physical-Device Testing Checklist (120 Cases)

**Version:** `v1.0.0` (Build 47) · **Mirrors:** `TestingRegistry.kt` (In-App Testing Assistant)

> Tip: You can execute every single case below directly inside the app via **Settings → In-App Testing Assistant**, tap **Open Tool**, record Pass/Fail/Notes/Screenshots, and export TXT, CSV, JSON, or PDF offline.

## 1. Install, Startup, Onboarding & What's New (8 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-INST-01` | P0 | Discover | Clean APK install & continuous signing upgrade | Standard / Community Beta / Private APK | Installs with zero signature conflict and preserves saved dossiers, plots, favorites, and pins. |
| `TC-INST-02` | P0 | Discover | Branded splash & startup overlay timing | System / Dark / AMOLED | Shows MineralAtlas logo, 2009–2026 tagline, creator credits without creator photo on regular runs, fades smoothly. |
| `TC-INST-03` | P0 | Discover | First-launch 5-step onboarding navigation | Steps 1 → 5 → Back → Get Started | All 5 slides render cleanly with progress bar, 2009 Pocket Minerals heritage, 6 workspaces, Telegram button, and exit to Discover. |
| `TC-INST-04` | P0 | Discover | First-launch immediate Skip button & zero forced What's New | Tap 'Skip' on Step 1 | Navigates directly to Discover with all 6 workspace tabs visible; What's New dialog does NOT interrupt fresh install. |
| `TC-INST-05` | P1 | Settings | What's New dialog manual launch & version highlights | v1.0.0-rc2 highlights | Displays v1.0.0-rc2 Build 43 changes cleanly and navigates to Help Center on tap. |
| `TC-INST-06` | P0 | Discover | Airplane-mode 100% offline launch verification | Browse workspaces, tools, help & maps | 100% functional offline with zero spinners, error banners, or network prompts. |
| `TC-INST-07` | P0 | About | Edition channel badge accuracy (Standard / Community Beta / Private) | Check About header card | Displays 'Version 1.0.0-rc2 (Build 43)' and exact installed edition string. |
| `TC-INST-08` | P0 | Settings | First-use contextual hint banner dismissal & non-destructive Reset | Dismiss hint on Weight Estimator → Reset Hints | Banner hides after dismissal, reappears after Reset Hints, and ZERO user data is affected. |

## 2. 6 Workspaces, Search & Help System (8 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-NAV-01` | P0 | Discover | 6-workspace portrait NavigationBar readability (zero truncation) | Tap each of the 6 tabs | All 6 labels including 'Gemology' and 'Jewelry' remain readable on 1 line with active highlight. |
| `TC-NAV-02` | P1 | Discover | Landscape / tablet adaptive NavigationRail transition | Switch between Gemology, Jewelry & Tools | NavigationRail renders cleanly with icons & labels; content pane uses full height without bottom-bar crowding. |
| `TC-NAV-03` | P0 | Jewelry | Dedicated Jewelry Workspace 6-category structure & canonical sharing | Open Precious Metals Lab, Design Atlas, History, Workbench | Zero duplicate engines or split data stores; Jewelry pins persist independently. |
| `TC-NAV-04` | P0 | Discover | Universal Tool Finder natural-language intent queries | '8x6 oval sapphire', 'How many pearls in a necklace', 'convert 18k to 14k', 'sapphire wieght' | Routes accurately to Calibrated Sizes, Pearl Strand Calculator, Alloy Dilution, and Weight Estimator even with typo 'wieght'. |
| `TC-NAV-05` | P0 | Discover | Universal Tool Finder integrated Help Guide search ('How do I ...?') | 'How do I calculate specific gravity?' and 'How do I export a PDF?' | Surfaces matching Help Guide right inside Universal Tool Finder and opens Help Center directly. |
| `TC-NAV-06` | P0 | Tools | Toolbar Contextual Help ('?') preserves active tool inputs | L=8.0, W=6.0, D=3.8 → tap '?' → Close | Dialog shows Weight Estimator formula, assumptions, limitations & 8×6×3.8 oval sapphire example; all entered inputs remain intact on close. |
| `TC-NAV-07` | P0 | Tools | 22-Category Offline Help Center & 15 Practical Examples tab | Search 'Faraday', switch to Examples tab, tap Copy Inputs | All 22 categories and 15 demo examples load offline; Copy Inputs copies clearly labeled [DEMO EXAMPLE] text. |
| `TC-NAV-08` | P1 | Jewelry | Per-workspace pinned tools customization & persistence | Pin Ring Size in Jewelry; kill & relaunch app | Each workspace remembers its own pins reliably across restarts. |

## 3. Mineral Encyclopedia, Profiles & Formula (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-MIN-01` | P0 | Explore | Explore mineral catalog search & crystal-system filter | 'Corundum', 'Beryl', 'Quartz' | Displays Corundum chemical formula Al2O3, trigonal system, Mohs 9, varieties, and actions. |
| `TC-MIN-02` | P1 | Explore | Mineral profile varieties & photo viewer navigation | Beryl (Emerald, Aquamarine) or Corundum | Variety properties render cleanly; Back returns to parent mineral without crash. |
| `TC-MIN-03` | P1 | Tools | Mineral Comparison side-by-side matrix (up to 4 species) | Corundum vs. Spinel vs. Almandine | Matrix updates immediately with accurate aligned properties. |
| `TC-MIN-04` | P1 | Tools | Molar Mass Calculator stoichiometry (Al2O3 & Be3Al2Si6O18) | Al2O3 and Be3Al2Si6O18 | Exact IUPAC molar masses and wt% summing to 100.00%. |
| `TC-MIN-05` | P1 | Tools | Mohs Hardness Scale & Knoop absolute hardness values | Corundum (9) vs. Diamond (10) | Shows nonlinear Knoop contrast clearly and links to mineral profiles. |
| `TC-MIN-06` | P2 | Tools | Periodic Table 118 elements & mineral discovery | Cr (24), Au (79), Pt (78) | Exact IUPAC atomic numbers/weights (Au 196.97, Pt 195.08, Cr 52.00) and mineral matches. |
| `TC-MIN-07` | P0 | Tools | Crystal Systems 7-system reference & Gem/Mineral Dictionary search | 'Pigeon's Blood', 'Herkimer', 'Pleochroism' | Returns accurate definitions and trade-misnomer warnings offline. |

## 4. Gemstone Encyclopedia, Trade Terms & Origins (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-GEM-01` | P0 | Gemology | Gemstone Encyclopedia 91 species & RI/SG/Mohs filtering | Query 'Tsavorite', 'Tanzanite', 'Benitoite' | Accurate constants (Tsavorite RI ~1.740 SR, SG ~3.61; Benitoite RI 1.757–1.804 DR, SWUV blue). |
| `TC-GEM-02` | P0 | Gemology | Side-by-Side Gemstone Comparison & look-alike presets | Ruby vs. Spinel; Emerald vs. Tsavorite; Jadeite vs. Nephrite | Highlights non-overlapping RI, Optic Character (DR vs. SR), and SG separators automatically. |
| `TC-GEM-03` | P0 | Gemology | Bench & Retail Gemstone Care Advisor (ultrasonic/steam warnings) | Emerald, Tanzanite, Opal, Pearl | Displays prominent AVOID ultrasonic/steam warnings for heat/cleavage/filler-sensitive stones. |
| `TC-GEM-04` | P1 | Gemology | Gemstone Trade Color Terminology Atlas (16 terms & zero RGB grading) | Pigeon's Blood, Royal Blue, Padparadscha, Paraíba, Muzo Green | Clearly contrasts commercial vs. scientific criteria and states phone displays cannot assign trade color callouts. |
| `TC-GEM-05` | P1 | Gemology | Gemstone Origins Atlas (36 deposits) & side-by-side comparison | Mogok vs. Montepuez Ruby; Muzo vs. Kafubu Emerald | Accurate geological, inclusion, and trace-element comparison with honest origin-determination limitations. |
| `TC-GEM-06` | P2 | Gemology | Power of Provenance 8-step paperwork audit checklist | Toggle auction/receipt/lab-report checks | Tracks documentation strength cleanly without fabricating valuation premiums. |
| `TC-GEM-07` | P0 | Gemology | Treatments & Enhancement Codes (18 AGTA codes + Emerald Fillers + Synthetic Separation) | Code 'F' / 'CE', Emerald Opticon flash, Curved Striae + Gas Bubbles | Flags Flame Fusion (Verneuil) synthetic clues with zero fabricated probability % and mandatory lab-referral notices. |

## 5. Identification Engine (Quick/Gem/Mineral) (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-ID-01` | P0 | Identify | Gemology mode identification of Ruby / Sapphire (RI + SG + Color) | Red, RI 1.762–1.770, SG 4.00 | Corundum ranks top with matching criteria indicators; Red Spinel excluded on SG/RI/DR. |
| `TC-ID-02` | P1 | Identify | Gemology mode Strict vs. Flexible boundary tolerance | RI=1.759, SG=3.97 | Strict enforces exact database bounds; Flexible surfaces near-boundary candidates with tolerance feedback. |
| `TC-ID-03` | P1 | Identify | Quick Identification streamlined mode | Green, Transparent, Mohs 7.5–8 | Surfaces Emerald/Beryl, Tourmaline, Garnet/Tsavorite cleanly without UI clutter. |
| `TC-ID-04` | P1 | Identify | Mineralogy mode specimen identification (streak, cleavage, habit) | Metallic, Mohs 6–6.5 or Cubic | Returns expected metallic ore minerals (e.g., Pyrite, Galena, Hematite). |
| `TC-ID-05` | P0 | Identify | Cross-tool handoff from Specific Gravity / Refractometer into Identify | Tap 'Identify' button in SG Calculator | Opens Identify tab with SG=4.00 pre-filled and immediately evaluated. |
| `TC-ID-06` | P2 | Identify | Identification History local persistence & reload | Run ID query → reopen History | Restores entered diagnostic readings cleanly. |
| `TC-ID-07` | P1 | Gemology | Private Edition Gem Property Atlas (GIA Charts A & B) transfer | Quartz row → Send to Identify | Loads full Chart A/B rows with crisp pinned first column and transfers range to Identify. |

## 6. Optical Labs (Refractometer, Spectra, UV, Raman) (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-OPT-01` | P0 | Gemology | Interactive Refractometer 1.30–1.81 & Uniaxial Negative solver | DR = 0.008 · Uniaxial (−) | Reports DR = 0.008, Uniaxial Negative, and matches Corundum. |
| `TC-OPT-02` | P1 | Tools | Birefringence Calculator & RI Lookup handoff | DR = 0.009 | Outputs 0.009 cleanly and gracefully flags inverted/out-of-range inputs. |
| `TC-OPT-03` | P0 | Tools | Critical Angle, Fresnel Reflectance & Brewster Angle (Diamond & Corundum) | Diamond θc=24.44°, R0=17.19%, θB=67.52° | All three optical quantities match exact Snell/Fresnel/Brewster equations within ±0.02. |
| `TC-OPT-04` | P1 | Gemology | Absorption Spectrum Atlas (30 spectra) Prism vs. Diffraction & 653.5 nm finder | 653.5 nm and 450 nm | Prism stretches blue / compresses red; 653.5 nm surfaces Zircon; 450 nm surfaces Iron-bearing Sapphire. |
| `TC-OPT-05` | P1 | Gemology | UV Fluorescence Atlas (32 LWUV/SWUV profiles) | Benitoite, Ruby, Type B Jadeite | Clear LWUV (365 nm) vs. SWUV (254 nm) contrast and phosphorescence notes. |
| `TC-OPT-06` | P0 | Gemology | Spectroscopy Unit & Raman Shift Converter (CODATA & 532 nm Diamond) | 532 nm → 572.58 nm; 741 nm → 1.673 eV | Stokes emission = 572.58 nm (532 nm laser) and GR1 = 1.673 eV matching CODATA constants. |
| `TC-OPT-07` | P2 | Gemology | Optical Phenomena Atlas (14 phenomena with Compose Canvas diagrams) | Asterism, Chatoyancy, Play-of-Color, Color Change | Diagrams render smoothly in Light and Dark/AMOLED themes with physical cause & species lists. |

## 7. Weight, Cabochon, Reverse, Calibrated & Parcel (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-WGT-01` | P0 | Tools | Oval Sapphire Weight Estimator (8.0 × 6.0 × 3.8 mm, SG 4.00 → 1.53 ct) | Expected: 1.53 ct (0.306 g) | Displays 1.53 ct (0.306 g) cleanly; applying +10% bulge updates proportionally to 1.69 ct. |
| `TC-WGT-02` | P1 | Tools | Round Quartz Cabochon Weight Estimator (10×10×5 mm, SG 2.65 → 3.58 ct) | Expected: 3.58 ct (0.716 g) | Displays 3.58 ct (0.716 g). |
| `TC-WGT-03` | P1 | Tools | Reverse Weight Calculator (solve missing depth from carat weight) | Expected Depth: 3.80 mm | Recovers Depth = 3.80 mm cleanly. |
| `TC-WGT-04` | P1 | Tools | Calibrated Size & Weight ('8x6 oval' + Compare 38 Gemstones) | Corundum vs. Emerald at 8×6 mm | Shows calibrated commercial weight range and clearly demonstrates higher weight of Sapphire (SG 4.00) vs. Emerald (SG 2.72). |
| `TC-WGT-05` | P1 | Tools | Melee & Parcel Calculator + Diamond Sieve-Size Reference | Total = 0.86 ct; Sieve +2 ≈ 1.25–1.30 mm | Total = 0.860 ct; Sieve reference displays mm diameter and approximate points accurately. |
| `TC-WGT-06` | P0 | Tools | Specific Gravity Calculator water-temperature presets (15–30 °C) & heavy liquids | SG = 3.993 (20 °C) / 4.000 (nominal) | Exact temperature-corrected SG and clear validation guard when immersed ≥ dry mass. |
| `TC-WGT-07` | P1 | Tools | Unit Converter BigDecimal precision (ct, g, ozt, dwt, mm, in, °C/°F) | 31.103477 g, 20 dwt, 1 g, 1 in | Exact conversions with zero floating-point drift. |

## 8. Diamond D–Z, Clarity, Proportions, LGD & FCD (10 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-DIA-01` | P0 | Gemology | Fancy Color Diamond 27-Hue Wheel & Description Builder | Fancy Vivid Pink vs. Fancy Deep Blue | Hue-specific valid intensity grades update dynamically; swatches carry illustrative disclaimer. |
| `TC-DIA-02` | P1 | Gemology | Gemewizard Shorthand Interpreter strictly separated from GIA | 'slpP', 'stpR', 'GY/YG' | Decodes 'slightly purplish Pink' / 'strongly purplish Red' with explicit GIA vs. Gemewizard non-equivalence notice. |
| `TC-DIA-03` | P2 | Gemology | Fancy Diamond Side-by-Side Comparison & Historic Presets | Hope vs. Blue Heart | Displays hue angular separation and grade-space asymmetry cleanly. |
| `TC-DIA-04` | P1 | Gemology | Diamond Causes of Color (13 defects), Types (IaA–IIb) & G&G Studies | Type IIb (Boron), GR1, Dresden Green | Accurate atomic defect explanations and cited GIA G&G statistics. |
| `TC-DIA-05` | P0 | Gemology | Diamond D–Z Color (23 grades) & Clarity (FL–I3 + 14 characteristics) | Colorless D–F, VVS1–I3, Feather, Twinning Wisp | Complete offline GIA 4Cs reference with clear internal vs. external distinction. |
| `TC-DIA-06` | P0 | Gemology | Diamond Proportions Trigonometric Cross-Section (Tolkowsky, Fisheye, Nailhead) | Expected Crown ~16.2%, Pavilion ~43.1% | Live diagram updates smoothly; trigonometric depth matches exact tan() formula; leakage/extinction alerts trigger properly. |
| `TC-DIA-07` | P0 | Gemology | Natural vs. HPHT/CVD LGD Screening Disposition Workflow | Disposition = Refer (Natural IIa / HPHT / CVD) | Correctly outputs Refer disposition noting natural Type IIa diamonds also test UV-transparent. |
| `TC-DIA-08` | P0 | Gemology | Diamond Shapes & Cuts Library & 'Use as Plotting Template' handoff | Tap 'Use as Plotting Template' | Launches Unified Inclusion Plotter pre-loaded with that exact cut template (2,270 compatible cuts in Private Edition). |
| `TC-DIA-12` | P0 | Gemology | Professional Diamond Price Calculator exact BigDecimal math, Matrix & CSV import (MA-008) | Benchmark $15,000 · Net $7,500/ct · Net Total $11,250 | Exact BigDecimal math with zero rounding drift; exact bracket boundaries without 0.99→1.00 rounding; clear fictional demo badge and Rapaport attribution. |
| `TC-DIA-13` | P0 | Gemology | Diamond Price Calculator Login to Rapaport & Dealer Grid UI (MA-008) | Login / Test Connection + Download / Update Price Lists (Round & Pear) | Zero automatic requests before explicit opt-in; valid Round & Pear CSV lists commit independently with dates & freshness and work offline; prior valid list preserved if update fails. |

## 9. Pearl Lab (7VF, Color, Weight & Strands) (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-PRL-01` | P0 | Gemology | Pearl Examination Worksheet (Classic 2011 vs. GIA 2025 5-Tier Nacre) | Copy Appraisal description | Generates clean CIBJO-aligned description without any invented composite numeric score. |
| `TC-PRL-02` | P1 | Gemology | Pearl 19-Hue Color Wheel, Bodycolor/Overtone/Orient Orb & 13 Shapes | Visual orb + 13 shapes | Orb renders bodycolor, overtone, and orient cleanly; all 13 shapes display accurate criteria. |
| `TC-PRL-03` | P0 | Gemology | Pearl Weight Estimator (mm → g, ct, pearl grains, momme, kan) | V=523.6 mm³ → 1.414 g = 7.07 ct = 28.27 gr = 0.377 momme | Matches exact sphere volume × SG and trade unit conversions within ±0.01. |
| `TC-PRL-04` | P0 | Gemology | Pearl Strand Calculator — Uniform 18-in Knotted Princess (7.5 mm → 56 pearls) | Expected: 56 pearls | Computes 56 pearls and displays live visual necklace preview. |
| `TC-PRL-05` | P1 | Gemology | Pearl Strand Calculator — Graduated & Multi-Strand (1–5 rows) | Progressive drape step & total weight | Produces symmetric graduated layout and realistic nested lengths. |
| `TC-PRL-06` | P2 | Gemology | Pearl Side-by-Side Quality Comparison (zero composite score) | Akoya vs. Freshwater | Contrasts each Value Factor clearly with zero fabricated numeric score. |
| `TC-PRL-07` | P1 | Gemology | Pearl Species (15 mollusks), X-Ray/Micro-CT ID & CIBJO Treatments | Pinctada maxima, Conch, Melo, X-radiography | All 15 species and radiography/treatment references load accurately. |

## 10. Unified Inclusion Plotter & Exports (10 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-PLT-01` | P0 | Gemology | Unified Plotter Diamond, Colored Stone & Custom mode switching | Round Brilliant Diamond → Emerald Cut Colored → Custom | All 3 modes render sharp outlines with zero crash or stray symbols. |
| `TC-PLT-02` | P0 | Gemology | Template picker (14 built-in public templates + 2,270 CutLibrary vectors in Private) | Select Crown + Pavilion pair | Loads sharp vector facet lines for both Crown and Pavilion with zero side-view artifacts. |
| `TC-PLT-03` | P0 | Gemology | Placing Red (Internal), Green (External) & Red/Green (Surface-Reaching) symbols | Move + Resize + Rotate on canvas | Accurate color-coded symbols transform smoothly with responsive touch hit-testing. |
| `TC-PLT-04` | P1 | Gemology | Freehand, Line & Curve annotations + Undo/Redo stack | Verify stroke persistence & undo | Undo/Redo restores exact stroke and symbol states reliably. |
| `TC-PLT-05` | P2 | Gemology | Custom diagram local image import (OpenDocument, zero network) | Select local outline image from device | Loads local image cleanly as plotting background and keeps symbols aligned. |
| `TC-PLT-06` | P0 | Gemology | Save/Load offline plots & Side-by-Side Plot Comparison | Plot A vs. Plot B | Both plots reload identically with all symbols/strokes intact and compare cleanly. |
| `TC-PLT-07` | P0 | Gemology | Export Inclusion Plot to PNG, SVG & Printable PDF via Share | Export PNG, SVG, and PDF | All 3 formats generate valid readable files showing Crown/Pavilion, symbol legend, metadata, and 'NOT an official laboratory certificate' disclaimer. |
| `TC-PLT-08` | P1 | Gemology | Colored Stone Clarity Types (63 gems) & Cutting Quality Windowing/Extinction | Live Canvas optical return | Accurate GIA Clarity Type classification and responsive face-up light-return preview. |
| `TC-PLT-10` | P0 | Gemology | Inclusion Plotter verified defaults, Dual C+P view & template filters (MA-001) | Diamond: Round Brilliant 57% None Culet; Colored: Cushion Brilliant | Correct verified defaults load automatically; annotations stay strictly isolated between Crown and Pavilion; personal default persists across relaunch. |
| `TC-PLT-11` | P0 | Gemology | Inclusion Plotter Diamond-first opening default & compact canvas layout (MA-001) | Diamond default → Switch Colored Gemstone → Switch back to Diamond | Opens in Diamond mode with verified Round Brilliant None-Culet paired views side by side; Colored Gemstone loads Cushion Brilliant side by side; annotations never silently lost. |

## 11. Jewelry Workspace & 60 Jeweler's Calculators (9 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-MTL-01` | P0 | Jewelry | 18K Gold Fine Content & Melt Value ($2,600/ozt, 10.0 g → $626.94) | Expected: 7.500 g fine Au · $626.94 | Displays 7.500 g fine gold (0.24113 ozt) and $626.94 melt value. |
| `TC-MTL-02` | P1 | Jewelry | Karat / Millesimal / Zolotnik / Loth Fineness Converter | 56 Zolotnik = 14K (583.3‰); 12 Loth = 750‰ | 56/96 = 583.33‰ (14K); 12/16 = 750‰ (18K / 750 silver). |
| `TC-MTL-03` | P0 | Jewelry | Alloy Dilution (10.0 g 18K → 14K = add 2.857 g base alloy) | Add 2.857 g alloy → Total 12.857 g | Calculates 2.857 g master alloy addition and 12.857 g total 14K batch with live AlloyBar diagram. |
| `TC-MTL-04` | P0 | Jewelry | Ring Band Weight (US 7 Pt950, 4×1.8 mm) & Neutral-Axis Bezel Strip | Band ~8.65 g; Bezel = 27.65 mm | Band weight ~8.65 g; Bezel strip = π×8.8 = 27.65 mm with cross-section Canvas diagram. |
| `TC-MTL-05` | P1 | Jewelry | Hollow Oval Bangle Weight & Tennis Bracelet TCW | Realistic hollow mass & ~48–54 stones | Hollow weight drops sharply vs. solid; tennis bracelet computes exact stone count and TCW. |
| `TC-MTL-06` | P0 | Jewelry | Wax-to-Metal Casting (1.20 g wax → 18K YG = 19.48 g) & Markup vs. Margin | Net Cast = 19.48 g; Markup=100%, Margin=50% | Net cast mass = 19.48 g (+ sprue/button note); Pricing shows 100% markup = 50% gross margin clearly. |
| `TC-MTL-07` | P0 | Jewelry | Faraday Electroplating Deposition Time (Rhodium 0.5 µm) & AWG/SWG Gauge | ~0.0093 g Rh · ~1.09 min | Matches exact Faraday's Law (~65 s) with clear theoretical disclaimer. |
| `TC-MTL-08` | P1 | Jewelry | Ring Size Converter (US 7 = UK N½ = EU 54.5 = ID 17.35 mm) & 31-Alloy Reference | ID 17.35 mm / C 54.5 mm; XRF penetration limit | Accurate ISO 8653 ring sizes and 31 documented alloys with text-only purity stamp table. |
| `TC-MTL-14` | P0 | Jewelry | Precious Metal Market Price Reference bar & unit conversions (MA-002) | 1 ozt = 31.1034768 g → $85.20/g | External link opens browser cleanly; shared price persists offline and converts accurately across all 6 calculators without overwriting during local override. |

## 12. Design, Settings, Anatomy, History & Maps (11 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-DES-01` | P0 | Jewelry | Jewelry Styles Atlas (68 forms) & Periods of Vintage & Estate Jewelry | Search 'Art Nouveau' and tap History Atlas link | All 68 illustrated profiles and 10 English historical sections render cleanly offline with zero language selectors or internal notices. |
| `TC-DES-02` | P1 | Jewelry | Gemstone Setting Atlas (25 settings) & Bezel vs. Prong Comparison | Inspect retention, durability & resizing warnings | Clearly contrasts stone security, light exposure, wear points, and bench repair hazards. |
| `TC-DES-03` | P1 | Jewelry | Surface Finishes (22), Plating (18), Chains (21), Clasps (24) & Enameling (30) | Tap linked Plating Calculator | All 208 profiles accessible with bench care warnings and working cross-tool links. |
| `TC-DES-04` | P1 | Jewelry | Interactive Jewelry Anatomy (10 zoomable diagrams, 50 Dictionary hotspots) | Pinch zoom + tap hotspot 'Gallery' / 'Bearing Seat' | Smooth pinch-to-zoom and accurate Dictionary handoff for all 50 hotspots. |
| `TC-DES-05` | P1 | Jewelry | Jewelry History Atlas (42 Western & Global Periods, Timeline, Cut Evolution & 14 Houses) | Compare Art Nouveau vs. Edwardian | All 42 eras, 10 cut stages, and 14 factual maison profiles render cleanly with cut-library links. |
| `TC-DES-06` | P0 | Jewelry | Jewelry Period Identification Assistant — Edwardian & Anachronism/Revival alert | Candidate Edwardian + Anachronism/Alteration alert | Identifies Belle Époque/Edwardian consistency while flagging the modern clasp as probable later alteration—zero invented %. |
| `TC-DES-07` | P0 | Jewelry | Interactive Knowledge Maps Visual Graph (density-independent legibility, auto-fit, pinch-zoom) | Pinch-zoom, tap branch collapse, Reset View, Full-Screen | Graph fills canvas cleanly with crisp rounded pills, readable labels, smooth centroid zoom, and working canonical tool links. |
| `TC-DES-08` | P2 | Jewelry | Professional Jewelry Description Builder (Observed vs. Verified separation) | Generate & Copy description | Generates structured wording distinguishing 'stamped/observed' from 'estimated/measured'. |
| `TC-DES-09` | P0 | Jewelry | Birthstone Finder — Modern, Traditional & Regional Variations (US, UK, Japan 2021) | October → Opal + Tourmaline; Japan April → Diamond + Morganite | Accurate modern/traditional/regional breakdown with clear trade-vs-folklore disclaimer and working Encyclopedia/Glossary links. |
| `TC-DES-10` | P0 | Jewelry | Wedding Anniversary Finder (Years 1–75) & Precious Metals Lab Cross-Links | 20th → Emerald / Platinum / China; 22nd → nearest 20th & 25th | All 31 milestones display accurate gemstones, precious metals, traditional vs. modern gifts, and launch linked tools cleanly. |
| `TC-DES-11` | P1 | Jewelry | Jewelry Gift Finder, Zodiac/Navaratna Disclaimers, Search & Local Favorites | Delicate gems (Opal/Pearl) excluded under High Everyday filter; Favorites survive relaunch | Accurate durability filtering, explicit non-scientific distinction on cultural lore, instant global search, and persistent local Favorites. |

## 13. Professional Examination Workbench (7 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-WBK-01` | P0 | Jewelry | Create multi-gemstone & multi-metal Examination Dossier offline | 1 metal + 2 gem entries → Save → Relaunch | Dossier saves and reloads completely offline with every field intact. |
| `TC-WBK-02` | P0 | Jewelry | Link saved Inclusion Plot inside an Examination Dossier | Attach plot ID to dossier stone | Shared canonical plot links seamlessly without duplicating files. |
| `TC-WBK-03` | P1 | Jewelry | Component-level Condition, Damage & Prior Repairs log | Add 2 condition entries | Structured component-level condition & repair history stored accurately. |
| `TC-WBK-04` | P1 | Jewelry | User-Supplied Provenance & local photo attachment (OpenDocument) | Attach photo via OpenDocument | Provenance carries explicit non-authenticated label; local attachment opens offline. |
| `TC-WBK-05` | P1 | Jewelry | Cost & Value Calculation Worksheet (Markup vs. Gross Margin accuracy) | Markup = 100%, Gross Margin = 50% | Exact arithmetic distinguishing Markup on Cost from Margin on Selling Price. |
| `TC-WBK-06` | P0 | Jewelry | Export multi-page Examination Dossier PDF & Plain Text via Share | Export PDF and open in device PDF viewer | Clean readable multi-page PDF including metals, gemstones, condition, provenance, and 'NOT an official gemological laboratory certificate' disclaimer. |
| `TC-WBK-07` | P2 | Jewelry | Workbench cross-tool launches (Identify, Plotter, Metals, Design, Period) | Plotter / Weight / Metals / Period | Each shortcut opens its canonical screen and Back restores the active dossier. |

## 14. Backup, Privacy, Links, Themes & Accessibility (15 cases)

| Test ID | Priority | Workspace | Title | Sample Inputs | Expected Verified Result |
|---|---|---|---|---|---|
| `TC-UX-01` | P0 | Settings | Settings Offline JSON Backup & Restore for Dossiers & Inclusion Plots | Backup JSON → Restore JSON | Valid JSON exported and merged cleanly without crashing or duplicating corrupted records. |
| `TC-UX-02` | P0 | About | Zero network permissions & zero telemetry verification | Inspect declared permissions | Zero permissions required; app operates fully offline. |
| `TC-UX-03` | P0 | About | About Hub 6-section layout & Official Telegram Community link | Tap Telegram link & inspect creator bio/photo | All 6 sections present; creator identity reads 'Gemologist · Appraiser · Author · Independent Developer' + 'Jewelry by Profession, Geek by Passion.'; Telegram opens cleanly. |
| `TC-UX-04` | P0 | About | Voluntary Buy Me a Coffee (Ko-fi) tasteful presentation & zero paywalls | Inspect wording & tap button | Tasteful coffee cup icon, exact free-for-everyone message, opens ko-fi.com/roshanravan in external browser; zero pop-ups anywhere in app. |
| `TC-UX-05` | P1 | About | GitHub profile link & Private MineralAtlas repository hidden from general users | Tap GitHub button; check MineralAtlas repo visibility | Opens https://github.com/roshanravan cleanly without exposing a 404 private repo link. |
| `TC-UX-06` | P1 | About | Contact Developer email intent (roshanravan@gmail.com) & clipboard fallback | roshanravan@gmail.com | Opens device email client addressed to roshanravan@gmail.com (or copies address cleanly with Toast if no email client installed). |
| `TC-UX-07` | P1 | Settings | Light, Dark, AMOLED Black & Material You Dynamic Colors theme switching | Switch Light → Dark → AMOLED → System | True #000000 AMOLED background with crisp readable labels and Canvas lines. |
| `TC-UX-08` | P1 | Settings | Large OS font scaling (130%–150%) & accessibility touch targets | Check 6-tab bar, Onboarding, Calculators, Help Dialog | No overlapping buttons or unreachable controls; all pages scroll cleanly. |
| `TC-UX-09` | P0 | Settings | In-App Testing Assistant filtering, direct tool launch & status persistence | Relaunch app and check progress | Statuses, actual results, notes, and tested build code (43) persist cleanly offline. |
| `TC-UX-10` | P0 | Settings | In-App Testing Assistant Export (TXT, CSV, JSON, PDF) & privacy isolation | Inspect TXT, CSV, JSON, and PDF outputs | All 4 formats generate cleanly via FileProvider; explicit consent respected; strict zero leakage of private dossiers. |
| `TC-UX-11` | P0 | Jewelry | English-Only Standardization & Zero Internal Development Notices | Verify zero Persian UI, zero clean-room / excluded-photo / .sqlite UI text | All screens use clean professional English with zero internal development notices while preserving scientific limitations and source attribution. |
| `TC-UX-12` | P1 | Settings | Font Customization, High Contrast & Live Scientific Preview (MA-004) | Inspect preview card, Weight Estimator & Dictionary | Readable typography across light/dark/AMOLED themes without runaway double-scaling or clipped buttons; Reset restores defaults immediately. |
| `TC-UX-13` | P0 | Settings | Manual & Opt-In Application Update Checker & offline safety (MA-003) | Defaults OFF; clean offline notice | Defaults OFF; zero background network requests when disabled; graceful offline handling; manual download opens official GitHub Releases in browser. |
| `TC-UX-14` | P0 | Gemology | Clean Ordinary UI without Source/Citation Clutter & Birthstone Date Validation (MA-006/MA-007) | April 31 → error; Feb 29 → valid Pisces | Ordinary UI stays crisp and uncluttered while legal attributions remain in About; impossible calendar dates show clear validation error while Feb 29 works. |
| `TC-UX-15` | P0 | Settings | Application-wide responsive button & header layout at 85%–150% font scales | Reset button, Update status chip, Disconnect/Remove, Plotter Custom chip | All action buttons stay intact on clean single lines (stacking cleanly below headings when width is tight) with >= 48dp touch targets. |

