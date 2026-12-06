# MineralAtlas v0.6.1 · Professional Calibrated Gemstone Reference & Interface Refinement (Closed Beta · Build 24)

Build 24 (`versionCode = 24`, `versionName = "0.6.1"`, status: **Closed Beta**) is the final acceptance candidate for **MineralAtlas v0.6.1** on stacked branch `ag/calibrated-reference-v061` (descended from verified v0.6.0 Build 21 commit `89ca3d5` on `ag/professional-core-v060`). Prior verified v0.6.0 Builds 17–21 and v0.6.1 Builds 22–23 APKs remain preserved untouched under `.local/artifacts/`. Merges, public release, and post-v0.6.1 milestones remain gated on explicit project owner approval.

---

## Summary of v0.6.1 Changes

### 1. Redesigned **Calibrated Size & Weight** (`CalibratedCatalog.kt`, `CalibratedSizeScreen.kt`)
- Renamed from *Calibrated Size and Weight Reference* to **Calibrated Size & Weight** with three primary professional modes for wholesalers, dealers, manufacturers, bench jewelers, and appraisers:
  - **Common Sizes:** Browseable without typing via searchable **Gemstone** selector (`38` gemstones across `23` species, natural & synthetic clearly distinguished), vector **Shape** outline selector (`10` shapes), **Cutting Type** selector (`Faceted`, `Cabochon`, `Double cabochon`, `Rose cut` strictly separated), **Commercial Size Class** filter (`Micro-melee`, `Melee`, `Small accent`, `Standard calibrated`, `Larger calibrated`, `Matched pairs`, `Specialty`), custom **Match tolerance** (`Exact`, `±0.1 mm`, `±0.2 mm`, `±0.3 mm`), and natural-language search (`sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`).
  - **Published Tables:** Preserves all **553** verified historical Anna M. Miller (1988) appraisal rows (Private Scientific Edition) alongside **638** contemporary commercial weight records, clearly separating **Historical Appraisal** vs. **Contemporary Commercial** and **Faceted** vs. **Cabochon**, with clean singular/plural counts (`1 reference result` / `N reference results`), conditional pagination (hidden when unnecessary), zero irrelevant drawing links, and contextual `ⓘ` provenance dialogs.
  - **Compare Gems:** Side-by-side multi-gemstone comparison at identical nominal dimensions & cutting geometry with two strictly separated modes: **Published Commercial** vs. **Scientific Calculated** (delegating to the shared `WeightEstimator.kt` engine with adjustable depth % and visual comparison bars).
- **Direct Tool Integrations:** Selected calibrated sizes transfer gemstone, dimensions, shape, cutting type, and weight directly into **Weight Estimator** (Forward / Cabochon), **Reverse Weight**, **Melee & Parcel** (supporting single stone, matched pair `× 2`, multi-group parcel total, and approximate stone count from parcel weight), and **Compare Gems**.
- **Scientific & Commercial Research Audit:** Full source verification, syndication audit (flagging GemSelect & Fire Mountain Gems shared columns so they are never double-counted as independent confirmations), `87` documented weight conflicts (including `8×6` Oval Ruby/Sapphire `1.55` vs `1.65 ct`, `8×6` Oval Emerald `1.00 / 1.13 / 1.26 ct`, `7×5` Emerald-Cut Emerald `0.87` vs `0.90 ct`, `2.5 mm` Round Ruby `0.08` vs `0.09 ct`, `1.5 mm` Round Sapphire `0.02` vs `0.03 ct`), unedited source typo flag (`Zircon 10×8 octagon = "450"`), and licensing boundaries are documented in [CALIBRATED_GEMSTONE_RESEARCH.md](CALIBRATED_GEMSTONE_RESEARCH.md).

### 2. Diamond Artwork Preservation, Composite EPS Removal & Verified Historical Classifications (Build 23)
- Excluded **only** the four composite EPS reference sheets (*Diamond Shapes Collection — Plate I*, *Plate II*, *Technical Chart 1*, *Technical Chart 2*) and derived EPS cells from application packaging (`108` EPS output files purged from `.local/private-v02/cuts/`; all four original `.eps` files preserved untouched in `.local/cut-artwork-v060/originals/`).
- Verified `100%` individual asset identity parity for all **2,297** original WMF drawings (`2,301 − 4 = 2,297`, `100%` vector in `vectors.bin`, `810` verified table-% entries, preserved original stable `asset_<sha256>` IDs, original facet geometry, and existing favorites/prefs).
- **Restored Old Mine Cut & Verified Historical Cuts:** Audited the original WMF archive and restored **Old Mine Cut** (`Old Cuts/Mine/`: `Mine1`, `Mine2`, `Brazil` — `9` verified drawings) plus **19** additional verified historical cutting styles (**164** drawings total in **Antique & Historic**): Old European Cut (`26`), Transitional Cut (`23` exclusive + `22` shared Round/Transitional Crown templates), Antique Cushion (`6`), Rose Cut (`39`), Double Rose Cut (`1` exclusive + shared crown/pavilion), Single Cut (`6`), Swiss Cut (`3`), Table Cut (`6`), Mazarin Cut (`3`), Peruzzi Cut (`3`), Lisbon Cut (`3`), Pendeloque (`3`), Antique Marquise (`3`), Early Brilliant (`9`), 20th-Century Cut (`3`), English Round (`9`), Half Brilliant (`2`), French Cut (`3`), and Carré Cut (`3`). Reported **Point Cut** transparently as absent from the individual WMF archive without fabrication.
- **Separated Cutting Styles, Outlines & Unresolved Catalog Items:** Assigned `cuttingStyle` strictly from archive evidence (`1,414` verified, `25` shared-geometry templates, `858` generic catalog/patent drawings retained internally as `unresolved` without guessing).
- **Corrected Variation Counts & Outline-Family Labels:** Style-specific variation links now count strictly verified drawings of that cutting style (`Old Mine Cut variations (9)`, `Old European Cut variations (26)`, `Transitional Cut variations (23)`, `Round Brilliant variations (103)`, `Oval Brilliant variations (132)`, `Princess Cut (Square) variations (73)`, `Emerald Cut variations (62)`), while broader outline links are explicitly labeled (`Explore related round cuts (585)`, `Explore related cushion cuts (79)`, `Explore related oval cuts (212)`, `Explore related square cuts (257)`, `Explore related octagon cuts (84)`).
- **5 Browsing Categories & Unrestricted Global Search:** Replaced the 2-tier Common/Advanced restriction with **All Cuts**, **Common Cuts** (`27` verified individual drawings), **Antique & Historic**, **Specialty Cuts**, and **Favorites**, backed by **global search across all 2,297 drawings from any tab** and non-conflating historical search aliases (`Old Mine` / `OMC`, `Old European` / `OEC`, `Transitional`, `Antique Cushion`, `Rose Cut`, `Double Rose Cut`, `Single Cut`, `Swiss Cut`, `Table Cut`, `Mazarin`, `Peruzzi`, `Lisbon`, `Pendeloque`; partial search `"old"` returns all supported historical styles). See full before-and-after inventory in [CUT_GRAPHICS_MANIFEST.md](CUT_GRAPHICS_MANIFEST.md).
- Preserved all approved visual improvements: Cyan / Blue / Monochrome line styles, Fine / Standard / Bold thickness presets, theme-aware backgrounds, pinch-to-zoom & pan, compact thumbnails, clean labels (zero `WMF`/`EPS`/`lossless vector rendering`/`Other cuts`/raw filenames), and contextual `ⓘ` provenance dialogs.

### 3. Global Unobtrusive Contextual Provenance Standard (`SourceAttribution.kt`)
- Removed all visible `"Source: <title>"` and `"Sources (N)"` lines and dedicated `"Sources & References"` sections across normal application interfaces.
- Replaced them globally with a small, unobtrusive contextual `ⓘ` information icon (`ContextualSourceInfoIcon`) that opens a compact offline **Reference Information** dialog preserving all 12 internal provenance fields (title, author/institution, publisher, edition, year, page/chart, source ID, applicability, limitations, URL, licensing, and internal archive record).
- Preserved dedicated **Scientific Acknowledgments** and **Licenses & Copyright** sections inside **About MineralAtlas** and retained the approved MineralAtlas splash screen, branding, creator biography, photograph, and verified public research portfolio intact.

### 4. Identification Interface Refinement & Mode-Specific Examination Workflows (Build 24)
- **Removed `Catalog coverage` from Identification (`IdentificationScreen.kt`):** Eliminated the expandable `Catalog coverage` section from all three user-facing identification modes (**Quick**, **Gemology**, and **Mineralogy**) without adding any replacement coverage banner, while preserving all underlying scientific datasets and statistics internally.
- **Dedicated `Scientific Database Information` in About Hub (`AboutHubScreens.kt`):** Moved offline dataset summaries and live per-property identification coverage statistics into **About MineralAtlas → Scientific Database Information** (`15` structured About sections total).
- **Reorganized Gemology Examination Sequence (`IdentifyMode.kt`):** Ordered **Gemology** mode into the owner-approved 7-section professional sequence preserving all `21` `Diagnostic` properties with zero removals and zero duplicates:
  1. **Visual observations** (`Color`, `Transparency`, `Pleochroism`, `Luster` — **expanded by default for new users**, respecting previously saved `identify_sections` preferences for existing users)
  2. **Optical properties** (`Refractive index`, `Birefringence`, `Refraction behavior`, `Optical character`, `Optic sign`, `Dispersion`)
  3. **Physical properties** (`Specific gravity`, `Mohs hardness`, `Cleavage quality`, `Tenacity`, `Streak`)
  4. **Spectroscopic properties** (`Absorption spectrum`)
  5. **Fluorescence** (`UV fluorescence`)
  6. **Microscopic observations** (`Magnification`, `Facet doubling`)
  7. **Crystallographic properties** (`Crystal system`, `Crystal habit`)
- **Mode-Specific Distinctions Preserved:** **Quick** mode continues prioritizing common observations; **Mineralogy** mode preserves its physical-and-crystallographic-first workflow (`Physical and crystallographic properties` first). All saved sessions, history, validation, contextual `ⓘ` dialogs, tolerances, ranking logic, and bottom `Find Matching Gemstones` / `Materials` / `Minerals` action buttons remain intact.

### 5. Interface & Polish Refinements
- Shortened long screen titles (`Calibrated Size & Weight`, `Ring Size Converter`, `Diamond Shapes & Cuts`) to prevent truncation on mobile top bars.
- Corrected singular/plural result counts (`1 reference result`, `1 calibrated size`, `1 drawing`, `1 stone`, `1 gemstone selected`) and hid `Previous` / `Next` controls whenever pagination is unnecessary.

---

## Build 24 Verification Summary & Acceptance Matrix

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests (`tools/science`) | **31 / 31 passed** | Includes `test_calibrated_catalog.py` & expanded `test_cut_artwork.py` (4 excluded EPS sheets, 27 common WMF cuts, verified Old Mine / Single / Swiss / Table / Antique Cushion / shared crown / unresolved semantics) |
| Android JVM unit tests (`testDebugUnitTest`) | **75 / 75 passed** | Includes `CalibratedCatalogTest`, `CutLibraryTest` (live 2,297-entry manifest validation), `ProfessionalLaboratoryTest` (7-section Visual-first Gemology order, 21/21 properties preserved, 0 `Catalog coverage`, distinct Quick/Mineralogy modes), & `CreatorPortfolioTest` (`15` About sections including `ScientificDatabaseInfo`) |
| Android Lint (`lintDebug`) | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–23 |
| Zero-EPS & asset isolation audit | **Verified** | Zero `INTERNET` / `ACCESS_NETWORK_STATE`; `0` composite EPS files in both APKs; `0` private assets in Standard Build 24 (`12,543,116` bytes) and `app-debug.apk`; `7,867` private assets (`4,596` cut files = `2,297 × 2 + manifest.json + vectors.bin`) in Private Build 24 (`183,007,126` bytes); `4` public assets (`calibrated_catalog.json` + 3 creator assets) in both |
| GitHub Actions CI (`debug` & `dictionary-search`) | **Verified after push** | Cloud Linux KVM emulator verifies Standard APK dictionary coverage & fresh-install UI smoke |
| Local Windows emulator run (Build 24) | **Blocked by host WHPX `hr=80070005`** | Local Windows Hypervisor Platform returns `E_ACCESSDENIED` (`hr=80070005`) and Android Emulator 37.4.2.0 software TCG exits `0xC0000005`, with no physical USB device attached via `adb`. Local emulator screenshots and Build 21–23 → Build 24 on-device upgrade replay remain pending host WHPX recovery or physical-device execution. |

---

## Build 24 APK Checksums & External Closed Beta Suitability

| Edition | External Closed Beta Suitability | Local Path | Size (bytes) | SHA-256 |
| --- | --- | --- | --- | --- |
| **Standard Edition** | **SUITABLE for authorized external Closed Beta testers** (`0` restricted private assets; independently compiled factual calibrated catalog + open dictionary fundamentals + creator portfolio) | `.local/artifacts/mineralatlas-0.6.1-build24-calibrated-reference-debug.apk` | `12,543,116` | `416fba1f090e7284c9f5a12f67824a82685e5c31a8db1b55964b9d8ae6568086` |
| **Private Scientific Edition** | **NOT suitable for external redistribution** (Project Owner internal testing only — embeds restricted scientific DBs, museum photos, Miller 1988 tables, and cut archive) | `.local/artifacts/mineralatlas-0.6.1-build24-calibrated-reference-private-debug.apk` | `183,007,126` | `9496dfda0d1a834e6b589a78c27cf09d2b1cb620379c5dc58ac497038f4bb9ad` |
| **Default Gradle Output** | Clean Standard Edition (byte-identical to Standard Build 24) | `app/build/outputs/apk/debug/app-debug.apk` | `12,543,116` | `416fba1f090e7284c9f5a12f67824a82685e5c31a8db1b55964b9d8ae6568086` |

---

## Physical-Device Acceptance Checklist (v0.6.1 Build 24)

1. Install Private Build 24 in-place over Build 21, 22, or 23 (offline / Airplane Mode): verify existing favorites, bookmarks, theme, pinned tools, weight history, cut favorites, identification sessions/section prefs, and artwork presentation prefs persist and first-launch welcome is NOT forced.
2. Open **Identify**:
   - Confirm `Catalog coverage` does **not** appear in **Quick**, **Gemology**, or **Mineralogy** modes.
   - Switch to **Gemology** mode: verify section order is **1. Visual observations** (expanded by default on fresh install), **2. Optical properties**, **3. Physical properties**, **4. Spectroscopic properties**, **5. Fluorescence**, **6. Microscopic observations**, **7. Crystallographic properties**, with **Find Matching Gemstones** pinned cleanly at the bottom, selected-property counts accurate, section expand/collapse states remembered across restart, and saved sessions compatible.
   - Verify **Quick** mode starts with **Common observations** and **Mineralogy** mode preserves **Physical and crystallographic properties** first.
3. Open **Tools → Calibrated Size & Weight**:
   - Verify **Common Sizes** works without typing (Gemstone, vector Shape icons, Cutting Type, Size Class, Reset) and via natural-language queries: `sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`.
   - Open `8×6 mm` Oval Emerald: verify conflict values (`1.00 · 1.13 · 1.26 ct`), `±0.15 mm` tolerance & mounting caution, adjustable depth % estimate, unobtrusive `ⓘ` Reference Information dialog, and transfers to **Weight Estimator**, **Reverse Weight**, **Melee & Parcel**, and **Compare Gems**.
   - Test **Published Tables** and **Compare Gems** across both modes.
4. Open **Gemology → Diamond Shapes & Cuts**:
   - Confirm all 5 categories (**All Cuts** `2,297`, **Common Cuts** `27`, **Antique & Historic** `164`, **Specialty Cuts** `754`, **Favorites**) and `0` composite EPS sheets.
   - Test global search from Common Cuts: `"old"`, `"Old Mine"` / `"OMC"` (`9`), `"Old European"` / `"OEC"` (`26`), `"Transitional"` (`23`), `"Rose Cut"` (`40`), `"Single Cut"` (`6`), `"Swiss Cut"` (`3`), `"Table Cut"` (`6`), `"Oval 67%"`.
   - Verify exact style-specific variation links vs. explicit outline-family links (`Explore related round cuts (585)`).
5. Open **Settings → About MineralAtlas**: verify `Version 0.6.1 (Build 24) · Closed Beta`, confirm **Scientific Database Information** displays offline catalog coverage cleanly, and spot-check unobtrusive `ⓘ` dialogs across Light, Dark, and AMOLED themes.
