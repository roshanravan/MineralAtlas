# MineralAtlas — Closed Beta Testing Guide

**Mineralogy · Gemology · Science**
**Founded & Created by Farshid Roshanravan · Owner of Rayan Gems Inc. · New York, USA**
**Originally Pocket Minerals · Established 2009 · Reimagined 2026**

---

## 1. Closed Beta Purpose & Confidentiality

Thank you for participating in the **MineralAtlas v1.0.0-rc2 (Build 43) Closed & Community Beta**. This release integrates all 6 primary workspaces (including the dedicated **Jewelry Workspace**), 100% tool-specific offline contextual help (`?`) & 22-category **Help Center**, **Official Telegram Community** (`https://roshanravan.url.lol/mineralatlas`), and the built-in **14-Category In-App Testing Assistant (107 structured cases)** with offline **TXT / CSV / JSON / PDF** export. See also [Physical-Device Testing Guide](PHYSICAL_DEVICE_TESTING_GUIDE.md) and [Master Testing Checklist](MASTER_TESTING_CHECKLIST.md).

### Edition Distinction & Strict Redistribution Policy

MineralAtlas is built in two distinct editions during development and Closed Beta. **Do not assume private scientific resources may be redistributed simply because testing is closed or noncommercial:**

| Edition | External Beta Suitability | Contents | Redistribution Rule |
| --- | --- | --- | --- |
| **Community Beta Edition** (`*-community-beta-debug.apk`) & **Standard Edition** (`*-debug.apk`) | **Suitable for authorized external Closed & Community Beta testers** | Full MineralAtlas software, **Universal Tool Finder**, offline calculators, redesigned 3-mode **Calibrated Size & Weight** (independently compiled factual catalog across 38 gemstones), Fancy Color Diamond & Pearl Laboratory public cores, independently authored dictionary fundamentals, offline **Beta Testing & Feedback**, outline measurement schematics, and creator portfolio — **zero restricted third-party private assets** | Distribute only to invited Beta testers authorized by the project owner (e.g., private Telegram Beta channel); do not upload to public app stores or public repositories. |
| **Private Scientific Edition** (`*-private-debug.apk`) | **NOT suitable for external redistribution** (Project Owner internal review only) | Full MineralAtlas software plus restricted locally staged scientific projections (`science.sqlite`, `laboratories/diamonds.sqlite`, `laboratories/pearls.sqlite`, museum specimen photographs/thumbnails, Gem Property Atlas, laboratory diagnostic evidence, historical Anna M. Miller 1988 appraisal tables, and the 2,297-drawing Diamond Shapes & Cuts archive) | **DO NOT redistribute externally, upload, mirror, share, or extract embedded datasets/artwork.** Restricted third-party references and museum assets are pending licensing review. |

---

## 2. Privacy & Offline Operation

- **100% Offline-First:** MineralAtlas does **not** declare Android `INTERNET` or `ACCESS_NETWORK_STATE` permissions. Every database, identification engine, calculator, cut archive, dictionary, and creator portfolio record works completely offline (including in Airplane Mode).
- **Zero Telemetry:** There are no analytics, trackers, crash-reporting SDKs, advertisements, or user accounts.
- **External Links Only on Explicit Tap:** Links inside *About → Research & Publications*, *Educational Mind Maps*, or *Software & Technology Projects* open your device's external web browser only when you tap them.
- **Voluntary Diagnostics:** To help reproduce an issue, use **Settings → About MineralAtlas → Copy version & device info** or **Contact & Support → Copy bug report template**. Only non-sensitive app build and device model/Android OS metadata is copied to your clipboard.

---

## 3. Installation & In-Place Upgrade Instructions

- **Minimum requirement:** Android 8.0 (API 26) or newer.
- **Fresh installation:**
  1. Transfer the authorized APK directly from the project owner to your Android device.
  2. Open the APK file and allow installation from your chosen file manager/source if prompted by Android.
  3. Launch **MineralAtlas**. You should see the brief branded startup screen followed by a one-time, skippable **Welcome to MineralAtlas** card.
- **Upgrading from an earlier Build (Builds 1–20 → Build 21+):**
  1. Install the new APK **in-place** without uninstalling the previous build (signing certificate continuity is preserved).
  2. Confirm that **you are NOT forced through first-launch onboarding** on upgrade.
  3. Confirm that your existing favorites, search history, dictionary bookmarks, weight calculation history, cut favorites, artwork presentation preferences, theme, and pinned tools remain intact.

---

## 4. Comprehensive Closed & Community Beta Testing Checklist (21 Areas)

Please test the areas relevant to your workflow in **Light**, **Dark**, and **AMOLED** themes (and with Airplane Mode enabled):

1. **Branded Startup & First-Launch Welcome**
   - Confirm the Android launcher icon, branded startup screen (`MineralAtlas`, `MINERALOGY · GEMOLOGY · SCIENCE`, `Farshid Roshanravan`, `Owner of Rayan Gems Inc. · New York, USA`, `Originally Pocket Minerals / Established 2009 · Reimagined 2026`) renders cleanly without overlapping text, auto-fades quickly, and skips immediately on tap.
   - Confirm no creator photograph appears on regular app launches.
   - On a fresh install, verify the one-time Welcome card and its **Skip** / **Explore MineralAtlas** actions; on an upgrade, verify it does not appear automatically (and remains replayable via **About → Welcome card**).
2. **Mineral Encyclopedia, Search & Profiles**
   - Test alphabetical browsing, List vs. Grid layouts, prefix/name/variety/formula/contextual searches (`Corundum`, `Beryl`, `Diamond`, `Al2O3`).
   - Open mineral profiles and linked varieties; confirm clear hierarchy and clean typography.
3. **Mineral Photographs & Full-Screen Viewer**
   - Open specimen photographs (private edition), test pinch-to-zoom and panning, and verify missing photos cleanly display the MineralAtlas crystal-cluster emblem.
4. **Offline Scientific Identification Engine**
   - Confirm `Catalog coverage` does **not** appear in **Quick**, **Gemology**, or **Mineralogy** modes.
   - Test **Gemology** mode: verify **Visual observations** appears 1st (expanded by default on fresh installs), followed by **Optical properties** (2nd), **Physical properties** (3rd), **Spectroscopic properties** (4th), **Fluorescence** (5th), **Microscopic observations** (6th), and **Crystallographic properties** (7th), with **Find Matching Gemstones** at the bottom.
   - Verify **Quick** mode prioritizes **Common observations**, **Mineralogy** mode preserves **Physical and crystallographic properties** first, collapsible section states persist across restart, color/streak swatches and Strict/Flexible toggles work, and saved sessions remain compatible.
   - Try controlled cases (e.g., Ruby: Red, RI 1.762–1.770, Uniaxial Negative, SG 4.00, Mohs 9; Emerald; Quartz; Diamond) and confirm Corundum/Ruby, Beryl/Emerald, Quartz, and Diamond rank sensibly.
5. **Gem Property Atlas (Private Edition)**
   - Search and filter by RI, SG, Hardness, Optical Character, and Color; switch between card and pinned-column table views; verify handoffs to Mineral Profile, Identify, and SG Calculator.
6. **Gemstone Weight Estimator & Calibrated Size & Weight (Redesigned in v0.6.1)**
   - Test **Calibrated Size & Weight** across all three modes:
     - **Common Sizes:** test natural-language queries (`sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`), gemstone/shape/cutting-type/size-class filters, custom matching tolerances (`±0.1 mm` / `±0.2 mm`), conflict flags (`8×6` Oval Ruby/Sapphire `1.55–1.65 ct`, `8×6` Oval Emerald `1.00–1.26 ct`), detail dialog with adjustable depth %, and direct transfers into **Weight Estimator**, **Reverse Weight**, **Melee & Parcel**, and **Compare Gems**.
     - **Published Tables:** verify clear separation of Historical Appraisal vs. Contemporary Commercial tables and Faceted vs. Cabochon cuts, clean singular/plural counts (`1 reference result` / `N reference results`), hidden `Previous`/`Next` when unnecessary, and zero irrelevant drawing links.
     - **Compare Gems:** test `8×6 mm` Oval Faceted across multiple gemstones in both **Published Commercial** and **Scientific Calculated** modes.
   - Test **Forward**, **Reverse**, and **Cabochon** weight estimators, outline measurement schematics, and copied summary formatting.
7. **Laboratory & Practical Calculators**
   - Verify **Specific Gravity**, **Birefringence**, **Critical Angle**, **Melee & Parcel** (single stone, matched pair `× 2`, multi-group parcel total, and approximate stone count from parcel weight), and **Ring Size Converter**.
8. **General Reference Tools**
   - Test **Unit Converter**, **Chemical Formula Analyzer**, **Mohs Hardness Scale**, **Periodic Table**, **Crystal Systems**, and **Mineral Comparison** (up to 4 minerals).
9. **Hue, Tone & Saturation (ColorLab) & Optical Spectrum**
   - Test the general Hue/Tone/Saturation selector and the optional local gemstone color library (`Common gemstones` filter vs. `All`).
   - Verify **Optical Spectrum** absorption/transmission display and wavelength entry.
10. **Diamond Shapes & Cuts**
    - Confirm all five browsing categories work cleanly: **All Cuts** (`2,297`), **Common Cuts** (`27` curated individual vector drawings including Old Mine Cut, Old European Cut, Transitional Cut, Antique Cushion, Rose Cut, Double Rose Cut, Single Cut, Swiss Cut, Table Cut, Square Emerald / Asscher-Style, Briolette), **Antique & Historic** (`164` drawings across `20` verified historical cutting styles), **Specialty Cuts** (`754`), and **Favorites** — with **zero** composite EPS sheets (Plate I/II, Technical Chart 1/2) anywhere in browsing, search, counts, or favorites.
    - Test global search from **any** tab (including Common Cuts): search `"old"`, `"Old Mine"`, `"OMC"`, `"Old European"`, `"OEC"`, `"Transitional"`, `"Rose Cut"`, `"Double Rose"`, `"Single Cut"`, `"Swiss Cut"`, `"Table Cut"`, `"Antique Cushion"`, `"Mazarin"`, `"Peruzzi"`, `"Oval 67%"`. Verify search spans all `2,297` drawings, `"old"` returns Old Mine Cut alongside Old European, Transitional, Rose, and other historical cuts, and distinct historical styles do not conflate.
    - Verify accurate style-specific variation counts (`Old Mine Cut variations (9)`, `Old European Cut variations (26)`, `Transitional Cut variations (23)`, `Round Brilliant variations (103)`, `Oval Brilliant variations (132)`, `Princess Cut (Square) variations (73)`, `Emerald Cut variations (62)`) are clearly distinguished from broader outline links (`Explore related round cuts (585)`, `Explore related cushion cuts (79)`).
    - Verify clean labels (zero `WMF`, `EPS`, `lossless vector rendering`, `Other cuts`, or raw archive filenames in normal UI), Crown/Pavilion/Combined/Outline/Style/Table-% filters, side-by-side comparison, cyan/blue/monochrome line styles & thickness presets, and contextual `ⓘ` provenance dialogs.
11. **Gem & Mineral Dictionary**
    - Search fundamental terms (`Diamond`, `Ruby`, `Emerald`, `Refractive index`, `Birefringence`, `Specific gravity`, `HPHT`, `CVD`, `Flux growth`, `Ballas`, `Oriental emerald`, `type locality`), spelling variants (`RI`, `lustre`, `aquamarne`), bookmarks, and mineral profile links.
12. **Contextual Provenance Info Icons (`ⓘ`)**
    - Confirm normal screens contain **no** visible `"Source: ..."` lines, `"Sources & References"` sections, raw filenames, or inline page citations.
    - Tap the small contextual `ⓘ` icon across **Calibrated Size & Weight**, **Dictionary**, **Mineral Profiles**, **Atlas**, **Identify**, **Calculators**, **ColorLab**, and **Diamond Shapes & Cuts** to verify the compact offline **Reference Information** dialog displays complete provenance cleanly.
13. **About Hub, Creator Profile & Research Portfolio**
    - Navigate **Settings → About MineralAtlas**: confirm dynamic version (`0.7.2`), build number (`Build 27`), `Closed Beta`, edition label (`Private Scientific Edition`, `Standard Edition`, or `Community Beta Edition`), confirmed contact email `roshanravan@gmail.com` in **Contact & Support**, and compact navigation rows for all 16 sections (including **Beta Testing & Feedback** and **Scientific Database Information**).
18. **Fancy Color Diamond Laboratory (v0.7.0)**
    - Open **Gemology → Fancy Color Diamond Laboratory**: test tapping the 27-hue GIA color wheel and 5 special categories (`Pink`, `Brown`, `Gray`, `White`, `Black`), hue-specific valid grade chips, **GIA Description Builder** (including `"Unknown / Not examined"`, mounted grade ranges, and offline saved notebook), strictly separated **GIA vs. Gemewizard Shorthand Interpreter** (`slpP`, `stpR`, `GY/YG`), **Side-by-Side Compare** presets (*Hope vs. Blue Heart*, *Yellow vs. Blue Grade Space*), **Science & Types** (`13` causes of color, `IaA–IIb` diamond types, origin/treatment screening, commercial terminology), and (in Private Scientific Edition) **Studies & Icons** (`Blue n=462`, `Pink n=1,490`, `Yellow n=24,668`, `Chameleon n=39` charts + `22` notable colored diamonds).
19. **Pearl Laboratory (New in v0.7.1)**
    - Open **Gemology → Pearl Laboratory** (also verify **Tools → Pearl Laboratory** and global **Atlas Search** for `"Akoya"`, `"Tahitian"`, `"Conch"`, `"Momme"`, `"Orient"`, `"Keshi"`, `"Nacre"`):
      - **Examine & Build:** test Individual / Pair / Parcel / Strand formats, all 7 GIA Value Factors including **Classic 2011** and **GIA Summer 2025 5-Tier Nacre** side by side, `"Unknown"` / `"Not examined"` / `"Not applicable"` states, **Inventory / Examination / Appraisal** description presets (confirm it never auto-claims Natural/Untreated unless explicitly verified), and offline **Save / Edit / Copy / Delete** persistence across restart.
      - **Color & Shapes:** tap around the 19-hue GIA pearl wheel + 3 Neutrals + 3 Near-Neutrals, adjust Bodycolor / Overtone / Orient on the illustrative orb preview, and inspect all **7 official GIA shapes** + **6 documented modifiers/forms** (`Circled`, `Keshi`, `Coin`, `Blister`, `Mabe`, `Stick/Biwa`) with measurement diagrams.
      - **Weight & Strand:** test **Pearl Weight Estimator** across shapes, SG presets (Akoya, South Sea, Tahitian, Freshwater, Conch/Melo), units (`g`, `ct`, `grains`, `momme`, `kan`), forward & reverse solvers, individual vs. parcel, and **Estimated vs. Measured** labels; test **Professional Strand Calculator** for Uniform & Graduated strands, all 3 solve modes, knot spacing, clasp length, multi-strand (1–5), metric/imperial units, total estimated weight, and graphical Canvas necklace preview.
      - **Compare:** compare two pearls side by side across all 7 GIA Value Factors and verify **no composite numeric quality score** is invented.
      - **Encyclopedia & ID:** filter all **15 mollusk species** (including Pipi, Quahog, Pen Shell, Giant Clam, Conch, Abalone with CIBJO `(SC)` care alerts), review X-radiography / micro-CT / SSEF phase-contrast & darkfield / treatments / imitations, tap Dictionary cross-links on terminology terms, and verify contextual `ⓘ` provenance dialogs.
20. **Universal Tool Finder (New in v0.7.2)**
    - Open from **Discover**, **Gemology**, or **Tools**: verify zero-query state (**Quick Intent Suggestions**, **Recent Searches** + Clear History, **Frequently Used Tools**, **Pinned Tools**).
    - Test natural-language intent & typo queries: `"8x6 oval sapphire"` (Calibrated Size & Weight prefilled), `"How many pearls in a necklace"` (Pearl Strand Calculator), `"Calculate sapphire weight"` (Weight Estimator prefilled Sapphire), `"Identify a blue stone"` (Gemology Identify prefilled Blue), `"Fancy Vivid Pink"` (Fancy Diamond Lab), `"Fancy slpP"` (Gemewizard Interpreter), `"Old Mine"` (Diamond Shapes & Cuts), `"Calculate density"` (SG Calculator), `"Convert ring size"`, `"birefringance"` (typo-tolerant match), and verify category filters + Related Tools chips.
21. **Beta Testing & Feedback Interface (New in v0.7.2)**
    - Open **Settings → Beta Testing & Feedback**: verify Edition & Redistribution notice, test switching between **Technical Bug**, **Scientific Inaccuracy** (confirm optional literature reference field appears), **Usability Issue**, and **Feature Suggestion**, and test **Copy report** + **Email creator**.
    - Open **About the Creator**: confirm waist-up portrait framing, tap to open full-screen pinch-to-zoom photograph, and review biography, expertise, and DDC/WFDB personal membership note.
    - Open **Research & Publications** and **Educational Mind Maps**: test offline search and category filtering, then verify external GitHub links open cleanly when online.
    - Review **Software & Technology Projects**, **Project History**, **Mission & Philosophy**, **Contact & Support**, **Open-Source Project**, **Scientific Acknowledgments**, **Licenses & Copyright**, **Privacy & Offline Architecture**, and **Version History**.
14. **Themes, Dynamic Colors & Visual Accessibility**
    - Verify **Light**, **Dark**, **AMOLED** (true black backgrounds), and **Dynamic colors** (Android 12+) for contrast, touch targets, and zero clipped text on all screens, including font-scale adjustments.
15. **Persistence & Upgrade Stability**
    - Force-close and relaunch MineralAtlas (and test installing an update in-place): verify favorites, recent minerals, search history, dictionary bookmarks, weight history, cut favorites, `cut_artwork_prefs`, identification history/sections, theme, layout, and Gemology/Tools pins all persist.
16. **Complete Offline / Airplane-Mode Reliability**
    - Enable Airplane Mode and confirm every in-app feature runs smoothly with zero crashes, network prompts, or spinners.
17. **Diagnostics & Bug Reporting**
    - Test **Copy version & device info** and **Copy bug report template** inside **About** and paste into a note/message to verify clean non-sensitive formatting.

---

## 5. Standardized Bug Report Template

You can copy this pre-filled template directly inside **Settings → About MineralAtlas → Contact & Support → Copy bug report template**, or fill it out manually and share it directly with the project owner:

```text
=== MineralAtlas Closed Beta Bug Report ===
Application version: 0.7.2 (Build 27)
Application edition: <Private Scientific Edition / Standard Edition>
Device: <Manufacturer Model>
Android version: <Version> (API <SDK>)
Affected module: 
Severity (Low / Medium / High / Crash): 
Problem description: 
Steps to reproduce: 
Expected behavior: 
Actual behavior: 
Screenshots attached (Yes/No): 
Additional observations: 
```

---

## 6. Feedback & Scientific Corrections

Please send bug reports, UI observations, and scientific/bibliographic suggestions directly to **Farshid Roshanravan** (`roshanravan@gmail.com`) using the copied template above. Please include the exact screen name, query or measurement entered, and theme used.
