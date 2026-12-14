# MineralAtlas v1.0.1 (Build 52) — Official Release Notes

**Release Date:** December 2026  
**Version:** `v1.0.1` (`versionCode = 52`)  
**Edition:** **MineralAtlas Full Edition** *(Single Official Public Edition)*  
**Package ID:** `com.roshanravan.mineralatlas`  
**Minimum Android:** Android 8.0 (API 26) · Target SDK 36  
**Signing Certificate SHA-256:**  
`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

---

## Highlights

### 1. Permanent Single Official Edition — Full Edition Only
Starting with **v1.0.1**, MineralAtlas ships as **one unified official Full Edition** (`MineralAtlas-v1.0.1-full.apk`). Every user receives the complete offline scientific workstation at zero cost, with no feature tiers, subscriptions, or split editions:
- Full mineral & gemstone encyclopedias with complete offline specimen photographs
- Offline Gemological Dictionary & Glossary
- GIA Gem Property Charts A & B offline reference
- **2,297** Diamond Shapes & Cuts vector illustrations (**446** verified Crown + Pavilion plotting pairs)
- **60** validated Precious Metals & Professional Jeweler's Lab calculators
- **208** Jewelry Design, Settings & Manufacturing profiles + 10 interactive Jewelry Anatomy diagrams
- **12** zoomable Interactive Knowledge Maps (**748** nodes)
- Unified Gemstone & Diamond Inclusion Plotter, Professional Examination Workbench, and Professional Diamond Price Calculator *(subscriber-only Rapaport price lists and credentials are never bundled)*
- Streamlined GitHub Releases & Obtainium update tracking (`MineralAtlas-.*-full\.apk$`)

Separate public Standard Edition and Community Beta APK releases are discontinued from `v1.0.1` onward. Historical `v1.0.0` release assets remain preserved on GitHub Releases.

### 2. Redesigned Responsive Discover Homepage
- Replaced legacy homepage shortcuts with three clean Material-icon Quick Navigation tiles in exact order:
  1. **Examination Workbench** — direct launch into the 6-tab professional examination dossier workspace
  2. **Jewelry Identification** — direct launch into the Antique & Estate Jewelry Period Identification assistant
  3. **Recently Used** — new persistent local history of recently accessed tools, calculators, laboratories, and references (most recent first, deduplicated, direct navigation, inline Pin action, and Clear History with confirmation dialog)
- Collection, Jewelry History, and Knowledge Maps remain fully accessible via their existing workspaces, Discover Favorites (`Open Collection`), and Universal Tool Finder.
- Powered by live `TextMeasurer`-driven adaptive layout planning (`AdaptiveNavigationTileGroup`), eliminating character-by-character vertical word splitting and excessive tile heights across `320–840+ dp` screens, `85%–150%` app font scaling, Android system accessibility scaling, all typefaces/weights, Portrait/Landscape, and Light/Dark/AMOLED/Dynamic themes.

### 3. Customizable Homepage Pinned Tools
- Dedicated **Pinned Tools** section placed directly below Quick Navigation and above Mineral of the Day.
- Initialized for new installs and upgrades with four default direct-launch tools in exact order:
  1. **Gemstone Weight Estimator**
  2. **Diamond Price Calculator**
  3. **Precious Metal Purity & Melt Value**
  4. **Gem & Mineral Dictionary**
- Full customization: compact 2-column phone / 4-column tablet adaptive grid with 1-column fallback, **Automatic / Grid / List** layout modes, **Collapse / Expand**, searchable **Add Tools** across all 6 workspaces and all 60 Jeweler's Lab calculators, **Manage Pins** (Move Up / Move Down / Remove / Reset to Default Pins), inline Pin/Unpin controls across Feature Finder, workspace listings, and toolbars, and optional Settings visibility toggle.
- Upgrade-safe persistence preserves custom pins, order, and intentionally empty configurations across updates without ever restoring removed defaults.

### 4. Application-Wide Responsive Layout Audit
- Upgraded constrained horizontal button and chip rows across 25+ screens (Discover, Explore, Identify, Gemology, Jewelry, Tools, Settings, Help & Guidance, Examination Workbench, Jeweler's Lab, Dictionary, Optics, Calibrated Sizes, and Weight/Parcel calculators) to prevent clipped buttons, vertical letter wrapping, and overlapping controls at elevated font scales.

---

## Upgrade & Migration Instructions

- **From `v1.0.0` Full Edition (Build 48 / 49):** Install `MineralAtlas-v1.0.1-full.apk` directly over your existing installation. All local data, favorites, pins, dossiers, plots, and preferences are preserved.
- **From `v1.0.0` Standard Edition (Build 48 / 49):** Because production-signed `v1.0.0` Standard Edition uses the exact same package ID (`com.roshanravan.mineralatlas`) and permanent production signing key (`81:57:30:C6:...:8E:71:CE`), you can install `MineralAtlas-v1.0.1-full.apk` directly in-place to upgrade to the unified Full Edition while preserving your existing data.
- **From Older Debug / Beta Builds (Builds 17–47):** Earlier beta builds used a development signing key (`2e2dc04c...`). Export your **Examination Dossiers** and **Inclusion Plots** via **Settings → Offline Backup**, uninstall the older beta build, install `MineralAtlas-v1.0.1-full.apk`, and restore your JSON backups.

## Obtainium Configuration

- **Source URL:** `https://github.com/roshanravan/MineralAtlas`
- **APK Filter Regex:** `MineralAtlas-.*-full\.apk$`

## APK Verification

Verify your downloaded APK before installing:
```bash
sha256sum -c MineralAtlas-v1.0.1-full.apk.sha256
apksigner verify --print-certs MineralAtlas-v1.0.1-full.apk
```
Confirm the SHA-256 certificate digest matches:
`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`
