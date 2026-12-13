# MineralAtlas Consolidated Development & Verification Report (v0.8.2 – v0.8.5)

**Prepared:** 2026-12-07  
**Coverage:** `v0.8.2` (Build 36) · `v0.8.3` (Build 37) · `v0.8.4` (Build 38) · `v0.8.5` (Build 39)  
**Application ID:** `com.roshanravan.mineralatlas`  
**Continuous Signing Certificate SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`  
**Network Permissions:** `0` (`INTERNET` and `ACCESS_NETWORK_STATE` absent across all editions)  
**PR / Governance Status:** Stacked Draft PRs #35–#38 unmerged; zero external publication; Builds 17–39 preserved intact.

---

## 1. Executive Milestone Summary

| Version | Build | Branch & Draft PR | Key Implemented Capabilities | Local & CI Status |
| --- | :---: | --- | --- | --- |
| **v0.8.2** | **36** | `ag/colored-stone-clarity-plotting-v082` · PR #35 | GIA Type I/II/III Clarity Types (`63` gems), Interactive Colored Stone Cutting Quality Evaluator, initial Clean-Room Inclusion Plotter (`8` outlines, `14` symbols) | `54` Py + `113` JVM (`167/167`), `lintDebug` `0` err, CI **GREEN** (`Run 47744163316`) |
| **v0.8.3** | **37** | `ag/precious-metals-jewelers-lab-v083` · PR #36 | Precious Metals & Professional Jeweler's Laboratory: **60 / 60** validated calculators (7 categories), `31`-alloy metallurgy ref, `4` fineness systems, `16` compact purity stamps, `37` wire gauges, `20` ring sizes, Faraday plating math | `56` Py + `117` JVM (`173/173`), `lintDebug` `0` err, CI **GREEN** (`Run 47749855462`) |
| **v0.8.4** | **38** | `ag/jewelry-design-settings-atlas-v084` · PR #37 | Jewelry Design, Styles, Settings & Manufacturing Atlas: `208` profiles across 8 domains, `10` pinch-to-zoom Anatomy diagrams (`50` hotspots), bilingual EN/FA 2011 owner PPTX (`25` slides), Description Builder (`v0.9.0` foundation) | `58` Py + `120` JVM (`178/178`), `lintDebug` `0` err, CI **GREEN** (`Run 47751706740`) |
| **v0.8.5** | **39** | `ag/graph-and-unified-plotter-v085` · PR #38 | Interactive Knowledge Maps Visual Graph root-cause overhaul (`dp` Radial/Tree, `TextMeasurer` pills, auto-fit, Full-Screen, Search/Jump) + **Unified Gemstone & Diamond Inclusion Plotter** reusing `2,270` `CutLibrary` vectors (`392` verified pairs), move/resize/rotate, freehand/line/curve, Undo/Redo, plot compare, PNG/SVG/PDF export & Android Share | `57` Py + `128` JVM (`185/185`), `lintDebug` `0` err, CI **GREEN** (`Run 47758313746`) |

---

## 2. All 60 Professional Jewelry Calculators — Individual Status (v0.8.3 Build 37)

Every single one of the **60** proposed calculators is **Fully Implemented** in pure KMP-ready Kotlin (`PreciousMetalsEngine.kt`), wired to interactive Compose forms (`PreciousMetalsLabScreen.kt`, `JewelerFormCalculators.kt`), backed by `precious_metals_lab.json` (`55,329 B`) & Private `precious_metals_lab.sqlite` (`143,360 B`), and verified in JVM unit tests (`PreciousMetalsEngineTest.kt`):

| # | Category | Calculator ID | Title | Status |
| ---: | --- | --- | --- | --- |
| 01 | Precious Metals | `pm_value` | Precious Metal Value Calculator | **Fully Implemented** |
| 02 | Precious Metals | `pm_karat_fineness` | Karat & Fineness Converter (K / ‰ / % / Zolotnik / Loth) | **Fully Implemented** |
| 03 | Precious Metals | `pm_pure_content` | Pure Metal Content Calculator | **Fully Implemented** |
| 04 | Precious Metals | `pm_alloy_prep` | Alloy Preparation Calculator | **Fully Implemented** |
| 05 | Precious Metals | `pm_alloy_dilution` | Alloy Dilution Calculator | **Fully Implemented** |
| 06 | Precious Metals | `pm_alloy_enrichment` | Alloy Enrichment Calculator | **Fully Implemented** |
| 07 | Precious Metals | `pm_mixed_karat` | Mixed Karat Calculator | **Fully Implemented** |
| 08 | Precious Metals | `pm_weight_conv` | Metal Weight Converter (g / ozt / dwt / gr / kg / oz) | **Fully Implemented** |
| 09 | Precious Metals | `pm_density_est` | Metal Density Estimator (Harmonic Rule of Mixtures) | **Fully Implemented** |
| 10 | Precious Metals | `pm_replacement` | Metal Replacement Weight Calculator | **Fully Implemented** |
| 11 | Precious Metals | `pm_scrap_parcel` | Scrap & Parcel Calculator | **Fully Implemented** |
| 12 | Precious Metals | `pm_refining_return` | Refining Return Calculator | **Fully Implemented** |
| 13 | Precious Metals | `pm_net_weight` | Net Metal Weight Calculator | **Fully Implemented** |
| 14 | Precious Metals | `pm_purchase_offer` | Purchase Offer Calculator | **Fully Implemented** |
| 15 | Precious Metals | `pm_solder_comp` | Solder Composition Calculator | **Fully Implemented** |
| 16 | Bracelets & Bangles | `br_size_conv` | Bracelet Size Converter | **Fully Implemented** |
| 17 | Bracelets & Bangles | `br_bangle_size` | Bangle Size Calculator (Circular & Ramanujan Oval) | **Fully Implemented** |
| 18 | Bracelets & Bangles | `br_bangle_weight` | Bangle Metal Weight Estimator (Solid/Hollow) | **Fully Implemented** |
| 19 | Bracelets & Bangles | `br_tennis` | Tennis Bracelet Calculator | **Fully Implemented** |
| 20 | Bracelets & Bangles | `br_link` | Link Bracelet Calculator | **Fully Implemented** |
| 21 | Bracelets & Bangles | `br_resize` | Bracelet Resizing Calculator | **Fully Implemented** |
| 22 | Bracelets & Bangles | `br_beaded` | Beaded Bracelet Calculator (reuses `PearlEngine`) | **Fully Implemented** |
| 23 | Necklaces & Chains | `nk_length_ref` | Necklace Length Reference & Converter | **Fully Implemented** |
| 24 | Necklaces & Chains | `nk_chain_weight` | Chain Weight Estimator | **Fully Implemented** |
| 25 | Necklaces & Chains | `nk_chain_len_wt` | Chain Length & Weight Calculator (Forward/Reverse) | **Fully Implemented** |
| 26 | Necklaces & Chains | `nk_diamond_riviere` | Diamond Necklace / Rivière Calculator | **Fully Implemented** |
| 27 | Necklaces & Chains | `nk_graduated_layout` | Graduated Gemstone Layout Calculator (`PearlEngine`) | **Fully Implemented** |
| 28 | Necklaces & Chains | `nk_bead_strand` | Bead Strand Calculator (`PearlEngine`) | **Fully Implemented** |
| 29 | Necklaces & Chains | `nk_multi_strand` | Multi-Strand Necklace Calculator (`PearlEngine`) | **Fully Implemented** |
| 30 | Necklaces & Chains | `nk_resize` | Necklace Resizing Calculator | **Fully Implemented** |
| 31 | Earrings | `er_diamond_stud` | Diamond Stud Calculator (Forward/Reverse) | **Fully Implemented** |
| 32 | Earrings | `er_hoop_weight` | Hoop Earring Weight Calculator (Solid/Hollow Torus) | **Fully Implemented** |
| 33 | Earrings | `er_inside_out_hoop` | Inside-Out Hoop Calculator | **Fully Implemented** |
| 34 | Earrings | `er_pair_calc` | Earring Pair Calculator | **Fully Implemented** |
| 35 | Earrings | `er_matching_assist` | Earring Matching Assistant (User-Defined Tolerances) | **Fully Implemented** |
| 36 | Rings & Settings | `rg_band_weight` | Ring Band Weight Calculator (4 Cross-Sections) | **Fully Implemented** |
| 37 | Rings & Settings | `rg_resize` | Ring Resizing Calculator | **Fully Implemented** |
| 38 | Rings & Settings | `rg_eternity` | Eternity Band Calculator | **Fully Implemented** |
| 39 | Rings & Settings | `rg_half_eternity` | Half-Eternity Calculator | **Fully Implemented** |
| 40 | Rings & Settings | `rg_halo` | Halo Stone Calculator | **Fully Implemented** |
| 41 | Rings & Settings | `rg_pave` | Pavé Stone Calculator (Honeycomb Packing) | **Fully Implemented** |
| 42 | Rings & Settings | `rg_channel` | Channel Setting Calculator | **Fully Implemented** |
| 43 | Rings & Settings | `rg_bezel` | Bezel Metal Calculator (`L = P + π·T` neutral axis) | **Fully Implemented** |
| 44 | Manufacturing | `mf_wire_weight` | Wire Weight Calculator (5 Profiles) | **Fully Implemented** |
| 45 | Manufacturing | `mf_wire_gauge` | Wire Gauge Converter (ASTM B258 AWG / BSI SWG 0–36) | **Fully Implemented** |
| 46 | Manufacturing | `mf_sheet_weight` | Sheet Metal Weight Calculator | **Fully Implemented** |
| 47 | Manufacturing | `mf_tube_weight` | Metal Tube Weight Calculator | **Fully Implemented** |
| 48 | Manufacturing | `mf_wax_to_metal` | Wax-to-Metal Calculator | **Fully Implemented** |
| 49 | Manufacturing | `mf_casting_shrink` | Casting Shrinkage Calculator (User-Defined %) | **Fully Implemented** |
| 50 | Manufacturing | `mf_casting_yield` | Casting Yield Calculator | **Fully Implemented** |
| 51 | Manufacturing | `mf_metal_volume` | Metal Volume Calculator (Forward/Reverse) | **Fully Implemented** |
| 52 | Manufacturing | `mf_jump_ring` | Jump Ring Calculator (Aspect Ratio) | **Fully Implemented** |
| 53 | Manufacturing | `mf_material_cost` | Material Cost Calculator | **Fully Implemented** |
| 54 | Manufacturing | `mf_jewelry_pricing` | Jewelry Pricing Calculator (Markup vs. Gross Margin) | **Fully Implemented** |
| 55 | Plating & Surface | `pl_thickness_conv` | Coating Thickness Converter (µm / nm / mm / µin) | **Fully Implemented** |
| 56 | Plating & Surface | `pl_metal_qty` | Plating Metal Quantity Estimator | **Fully Implemented** |
| 57 | Plating & Surface | `pl_surface_area` | Surface Area Estimator | **Fully Implemented** |
| 58 | Plating & Surface | `pl_material_cost` | Theoretical Plating Material Cost Calculator | **Fully Implemented** |
| 59 | Plating & Surface | `pl_current_density` | Electroplating Current Density Calculator (A/dm² & ASF) | **Fully Implemented** |
| 60 | Plating & Surface | `pl_deposition_time` | Theoretical Deposition Time (Faraday `F = 96,485.33212 C/mol`) | **Fully Implemented** |

---

## 3. Scientific Database Record Counts (v0.8.2 – v0.8.5 Additions & Cumulative)

| Dataset / Module | Public JSON Size | Private SQLite Size | Verified Record Counts |
| --- | ---: | ---: | --- |
| **Colored Stone Clarity (`v0.8.2`)** | `8,854 B` | `61,440 B` | `3` clarity types (`63` mapped gems), `14` legacy symbols (expanded to `28` in `v0.8.5`), `8` legacy outlines (expanded to `14` public + `2,270` archive vectors in `v0.8.5`), `3` sources |
| **Precious Metals & Jeweler's Lab (`v0.8.3`)** | `55,329 B` | `143,360 B` | `60` calculators, `31` alloys, `4` fineness systems, `16` compact purity stamps, `4` testing methods, `8` plating elements, `37` wire gauges, `20` ring sizes, `12` sources |
| **Jewelry Design & Manufacturing Atlas (`v0.8.4`)** | `204,603 B` | `499,712 B` | **`208`** profiles (`68` styles, `25` settings, `22` finishes, `18` plating/coatings, `21` chains, `24` clasps/findings, `22` techniques, `8` enameling), `10` Anatomy diagrams (`50` hotspots), `25` bilingual 2011 PPTX slides, `7` sources |
| **Knowledge Maps (`v0.7.4` / overhauled `v0.8.5`)** | `274,143 B` | `237,568 B` | `12` original mind maps & timelines, `748` searchable nodes, `61` canonical MineralAtlas tool links |
| **Shared Diamond Cut Archive (`v0.6.0–v0.8.5`)** | — *(Private Only)* | `assets/cuts/vectors.bin` (`2.88 MB`) | `2,297` lossless vector illustrations → **`2,270` plotting-compatible** (`630` Crown, `512` Pavilion, `1,128` Combined), **`392` strict 1-to-1 verified Crown+Pavilion pairs**, **`27` excluded** (`3` side profiles + `24` unknown views) |
| **All Cumulative Public JSONs (`11` files)** | `1,045,860 B` | — | `91` encyclopedia gems, `42` jewelry history periods, `16` trade color terms, `36` deposits, `14` phenomena, `30` spectra, `32` UV profiles, `18` AGTA codes, `14` synthetics, `23` D–Z grades, `11` clarity grades, `63` colored clarity gems, `60` jeweler calcs, `208` design profiles, `748` map nodes |
| **All Private SQLite DBs (`14` files)** | — | `16,588,288 B` | `science.sqlite` (`13.66 MB`) + `13` laboratory SQLite databases (`2.92 MB`, FTS4-indexed) |

---

## 4. Jewelry Design & Manufacturing Atlas & 2011 PowerPoint Integration (v0.8.4)

- **Coverage (`208` profiles):** Styles (`68`: 18 rings, 12 earrings, 12 necklaces, 9 bracelets, 7 brooches, 10 pendants/regalia), Gemstone Settings (`25` + side-by-side comparison), Surface Finishes (`22`: 8 mechanical / 11 decorative / 3 chemical), Plating & Coatings (`18`, cross-linked to `v0.8.3` calculators), Chains (`21`), Clasps & Findings (`24`), Decorative & Manufacturing Techniques (`22`), and Dedicated Enameling (`8`).
- **Interactive Anatomy (`10` diagrams · `50` hotspots):** Pinch-to-zoom Compose `Canvas` diagrams across Ring (front/side), Prong vs. Bezel, Bangle, Chain Link, Necklace/Bail, Earring, Brooch Reverse, Clasp Cutaway, and Findings, linking hotspots directly into Gem & Mineral Dictionary.
- **Original 2011 PowerPoint (`Periods of vintage and estate Jewelry.pptx`):** Native offline bilingual **English & Persian (EN/FA)** conversion preserving exact title, author (`Farshid Roshanravan`, `2011-03-06`), all `25` slides, and direct cross-links into Jewelry History Atlas. Its `26` embedded third-party photographs remain excluded from redistributable editions.
- **Description Builder (`v0.8.4`):** 28 structured examination fields separating Observed, Measured, Estimated, Reported & Verified facts (serving as foundation for `v0.9.0` Examination Workbench).

---

## 5. Visual Graph Corrections & Unified Inclusion Plotter (v0.8.5 Build 39)

- **Visual Graph Root-Cause Overhaul:** Replaced tiny raw-pixel dots and upper-left clipping with `KnowledgeMapLayoutEngine.kt` (`dp` world coordinates, Radial Mind Map & Hierarchical Tree layouts, automatic portrait/landscape `computeFitTransform`, `TextMeasurer` rounded labeled pills, 8 light/dark branch color families, smooth cubic Bézier edges, progressive collapse `> 18` nodes with `(+N)` badges, centroid pinch-to-zoom, Full-Screen mode, Search & Jump to Node, and preserved Tree & Outline mode).
- **Unified Gemstone & Diamond Inclusion Plotter:** One shared engine (`InclusionPlotterEngine.kt`, `InclusionPlotterStore.kt`, `InclusionPlotterExporter.kt`, `PlotterTemplatePicker.kt`, `InclusionPlotterScreen.kt`) supporting **Diamond**, **Colored Gemstone**, and **Custom** modes; `28` symbols (`22` standardized GIA-aligned `[Std]` + `6` colored-stone/original `[Orig]`); tap-to-place, move, resize (`50%–240%`), rotate (`-180°..+180°`), delete; freehand/line/curve annotations; Undo/Redo; orientation grid; zero-loss `v0.8.2` migration; side-by-side plot comparison; `"Use as Plotting Template"` button inside `CutLibrary.kt`; `14` public outlines + local image import; offline **PNG / SVG / printable PDF export + Android Share** via `FileProvider`.

---

## 6. Signed APK Locations, Checksums & Verification (v0.8.2 – v0.8.5)

| Version / Build | Edition | Local Path | Size (Bytes) | SHA-256 |
| --- | --- | --- | ---: | --- |
| **v0.8.2 B36** | Private Scientific | `.local/artifacts/mineralatlas-0.8.2-build36-colored-stone-clarity-private-debug.apk` | `185,184,227` | `745180512ca71f9cd2a1cd218b6238a398b296daff7cb93643d133be6f01f7aa` |
| **v0.8.2 B36** | Standard | `.local/artifacts/mineralatlas-0.8.2-build36-colored-stone-clarity-debug.apk` | `14,185,970` | `ad34829ad2bc789d3cae2ba6a03d7e4841bdbe79b604fba0c51ed56356f2e2b6` |
| **v0.8.2 B36** | Community Beta | `.local/artifacts/mineralatlas-0.8.2-build36-community-beta-debug.apk` | `17,161,474` | `0c09c2d0fc649841336cb2699bddb96dbd0cef99f0f094c373b247c4b03e0613` |
| **v0.8.3 B37** | Private Scientific | `.local/artifacts/mineralatlas-0.8.3-build37-precious-metals-lab-private-debug.apk` | `185,567,430` | `df50f2e563dad2b505ea65cfb9d6b0c7e163859d7669fa04c555bee99e2359b6` |
| **v0.8.3 B37** | Standard | `.local/artifacts/mineralatlas-0.8.3-build37-precious-metals-lab-debug.apk` | `14,530,133` | `9ba29d62f6032de53410cd3e14d5f896e4225bfce5d7fc865e4e0f76bcb585f6` |
| **v0.8.3 B37** | Community Beta | `.local/artifacts/mineralatlas-0.8.3-build37-community-beta-debug.apk` | `14,530,133` | `d0518ef2195c0a2eb9d6d412d5f896e4225bfce5d7fc865e4e0f76bcb585f6` |
| **v0.8.4 B38** | Private Scientific | `.local/artifacts/mineralatlas-0.8.4-build38-jewelry-design-atlas-private-debug.apk` | `185,938,595` | `d364010091967ce9a1e39503db2afb4d164a322b11b592701fb0cf7aea162fc0` |
| **v0.8.4 B38** | Standard | `.local/artifacts/mineralatlas-0.8.4-build38-jewelry-design-atlas-debug.apk` | `14,754,509` | `bde964db2862b789a8396dbc75d8db5a20d66f27cb079c6c2bd68438a39236b5` |
| **v0.8.4 B38** | Community Beta | `.local/artifacts/mineralatlas-0.8.4-build38-community-beta-debug.apk` | `14,754,509` | `413cf30e589655e35609f871a38af3790fbaefa7b96ad9245434a02d17fae449` |
| **v0.8.5 B39** | Private Scientific | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-private-scientific.apk` | `186,184,803` | `a5cae73606a27e4dd2ac57736ab2dd714326afc0ab27da82b5d8c0e576102adf` |
| **v0.8.5 B39** | Standard | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-standard.apk` | `15,000,745` | `485145190af7f4360d0ce25f599105bcb23dbfa3116638470d3b4ccd9315198d` |
| **v0.8.5 B39** | Community Beta | `.local/releases/v0.8.5-build39/MineralAtlas-v0.8.5-build39-community-beta.apk` | `15,000,745` | `bcf1eef3347a60f73b76de38fabfb93af828710e86aa16cedde06977c50fe27a` |

---

## 7. Known Limitations, Feature Classification & Cumulative Inventory

### Fully Implemented (`79` Registered Features in `FeatureRegistry`)
All core Mineralogy, Gemology, Weight/Calibrated/Reverse/Parcel, Identification, GIA Charts A & B Atlas (Private), Dictionary, ColorLab, Diamond Shapes & Cuts (`2,297` vectors in Private), Fancy Color Diamond Lab, Pearl Lab, Universal Tool Finder, Jewelry History Atlas (`42` eras), Period ID Assistant, Interactive Knowledge Maps (`12` maps / `748` nodes, overhauled Visual Graph), Trade Color Terms (`16`), Gemstone Encyclopedia (`91`), Treatments/Synthetics (`18` codes / `14` profiles), Origins & Phenomena (`36` deposits / `14` phenomena), Optics Lab (`30` spectra / `32` UV / Interactive Refractometer), Diamond Grading & Screening (`D–Z`, `FL–I3`, Proportions, LGD), Colored Stone Clarity & Cut Quality (`63` gems), **Unified Gemstone & Diamond Inclusion Plotter** (`2,270` archive templates / `392` pairs + `14` public + PNG/SVG/PDF export), **Precious Metals & Jeweler's Lab (`60` calculators)**, and **Jewelry Design & Manufacturing Atlas (`208` profiles + `10` Anatomy diagrams + 2011 PPTX)**.

### Partially Implemented / Edition-Scoped / Known Limitations
- **Physical-Device Visual Confirmation:** Local Windows WHPX emulator fails with `E_ACCESSDENIED` (`hr=80070005`), so UI touch ergonomics for `v0.8.3–v0.8.5` have been verified via JVM/lint/cloud API 35 smoke tests and remain ready for physical-device testing.
- **Telegram Community Invite URL:** `ProjectContactConfig.telegramChannelUrl` remains `null` until supplied by the project owner.
- **2011 PPTX Embedded Photographs (`26`):** Retained only in the owner's local archive and excluded from redistributable APKs pending targeted media separation.
- **Private vs. Standard/Community Beta Boundary:** `science.sqlite` (`13.66 MB`), GIA Charts A & B, `2,297` vector cut drawings, and museum photos remain strictly Private Scientific Edition only.

### Prepared / Next Authorized Milestones
- **`v0.9.0` (In Progress Immediately):** Unified Professional Examination, Description, Condition & Provenance Workbench + validated library-discovered scientific enhancements.
- **`v0.9.5`:** Public Release Preparation (Standard/Public dataset integrity verification, accessibility/UX audit, offline backup/restore).
- **`v1.0.0`:** Stable Release Candidate (final regression, signed RC APKs, stacked Draft PRs awaiting owner merge authorization).
