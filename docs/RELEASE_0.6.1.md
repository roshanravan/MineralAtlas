# MineralAtlas v0.6.1 · Professional Calibrated Gemstone Reference & Interface Refinement (Closed Beta · Build 22)

Build 22 (`versionCode = 22`, `versionName = "0.6.1"`, status: **Closed Beta**) is the complete acceptance candidate for **MineralAtlas v0.6.1** on stacked branch `ag/calibrated-reference-v061` (descended from verified v0.6.0 Build 21 commit `89ca3d5` on `ag/professional-core-v060`). Prior verified v0.6.0 Builds 17–21 APKs remain preserved untouched under `.local/artifacts/`. Merges, public release, and post-v0.6.1 milestones remain gated on explicit project owner approval.

---

## Summary of v0.6.1 Changes

### 1. Redesigned **Calibrated Size & Weight** (`CalibratedCatalog.kt`, `CalibratedSizeScreen.kt`)
- Renamed from *Calibrated Size and Weight Reference* to **Calibrated Size & Weight** with three primary professional modes for wholesalers, dealers, manufacturers, bench jewelers, and appraisers:
  - **Common Sizes:** Browseable without typing via searchable **Gemstone** selector (`38` gemstones across `23` species, natural & synthetic clearly distinguished), vector **Shape** outline selector (`10` shapes), **Cutting Type** selector (`Faceted`, `Cabochon`, `Double cabochon`, `Rose cut` strictly separated), **Commercial Size Class** filter (`Micro-melee`, `Melee`, `Small accent`, `Standard calibrated`, `Larger calibrated`, `Matched pairs`, `Specialty`), custom **Match tolerance** (`Exact`, `±0.1 mm`, `±0.2 mm`, `±0.3 mm`), and natural-language search (`sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`).
  - **Published Tables:** Preserves all **553** verified historical Anna M. Miller (1988) appraisal rows (Private Scientific Edition) alongside **638** contemporary commercial weight records, clearly separating **Historical Appraisal** vs. **Contemporary Commercial** and **Faceted** vs. **Cabochon**, with clean singular/plural counts (`1 reference result` / `N reference results`), conditional pagination (hidden when unnecessary), zero irrelevant drawing links, and contextual `ⓘ` provenance dialogs.
  - **Compare Gems:** Side-by-side multi-gemstone comparison at identical nominal dimensions & cutting geometry with two strictly separated modes: **Published Commercial** vs. **Scientific Calculated** (delegating to the shared `WeightEstimator.kt` engine with adjustable depth % and visual comparison bars).
- **Direct Tool Integrations:** Selected calibrated sizes transfer gemstone, dimensions, shape, cutting type, and weight directly into **Weight Estimator** (Forward / Cabochon), **Reverse Weight**, **Melee & Parcel** (supporting single stone, matched pair `× 2`, multi-group parcel total, and approximate stone count from parcel weight), and **Compare Gems**.
- **Scientific & Commercial Research Audit:** Full source verification, syndication audit (flagging GemSelect & Fire Mountain Gems shared columns so they are never double-counted as independent confirmations), `87` documented weight conflicts (including `8×6` Oval Ruby/Sapphire `1.55` vs `1.65 ct`, `8×6` Oval Emerald `1.00 / 1.13 / 1.26 ct`, `7×5` Emerald-Cut Emerald `0.87` vs `0.90 ct`, `2.5 mm` Round Ruby `0.08` vs `0.09 ct`, `1.5 mm` Round Sapphire `0.02` vs `0.03 ct`), unedited source typo flag (`Zircon 10×8 octagon = "450"`), and licensing boundaries are documented in [CALIBRATED_GEMSTONE_RESEARCH.md](CALIBRATED_GEMSTONE_RESEARCH.md).

### 2. Removal of All Four Composite EPS Reference Sheets & Clean Diamond Artwork Presentation
- Excluded all four composite EPS sheets (*Diamond Shapes Collection — Plate I*, *Plate II*, *Technical Chart 1*, *Technical Chart 2*) and all 50 EPS-cropped cells from application asset packaging (`108` EPS output files purged from `.local/private-v02/cuts/`), search, favorites, categories, and counts while preserving all original `.eps` source files untouched in `.local/cut-artwork-v060/originals/`.
- Curated **18** canonical individual vector-rendered drawings for **Common Shapes** alongside all **2,297** verified individual drawings across **25** shape groups in **All Cutting Styles** (`810` verified table-% entries preserved intact).
- Eliminated unnecessary technical labels (`Reference sheets (EPS)`, `WMF`, `EPS`, `lossless vector rendering`, `Other cuts`, `Unclassified view`, raw filenames, internal IDs) from normal UI while preserving all original metadata inside contextual `ⓘ` dialogs.

### 3. Global Unobtrusive Contextual Provenance Standard (`SourceAttribution.kt`)
- Removed all visible `"Source: <title>"` and `"Sources (N)"` lines and dedicated `"Sources & References"` sections across normal application interfaces.
- Replaced them globally with a small, unobtrusive contextual `ⓘ` information icon (`ContextualSourceInfoIcon`) that opens a compact offline **Reference Information** dialog preserving all 12 internal provenance fields (title, author/institution, publisher, edition, year, page/chart, source ID, applicability, limitations, URL, licensing, and internal archive record).
- Preserved dedicated **Scientific Acknowledgments** and **Licenses & Copyright** sections inside **About MineralAtlas** and retained the approved MineralAtlas splash screen, branding, creator biography, photograph, and verified public research portfolio intact.

### 4. Interface & Polish Refinements
- Shortened long screen titles (`Calibrated Size & Weight`, `Ring Size Converter`, `Diamond Shapes & Cuts`) to prevent truncation on mobile top bars.
- Corrected singular/plural result counts (`1 reference result`, `1 calibrated size`, `1 drawing`, `1 stone`, `1 gemstone selected`) and hid `Previous` / `Next` controls whenever pagination is unnecessary.

---

## Build 22 Verification Summary

| Suite | Result | Details |
| --- | --- | --- |
| Python unit tests (`tools/science`) | **30 / 30 passed** | Includes `test_calibrated_catalog.py` (38 gemstones, 1,301 records, conflict preservation, syndication guard, unverified-cut withholding) & `test_cut_artwork.py` (4 excluded EPS sheets, 18 common WMF shapes) |
| Android JVM unit tests (`testDebugUnitTest`) | **73 / 73 passed** | Includes `CalibratedCatalogTest` (natural-language queries, tolerances, faceted vs cabochon separation, Diamond vs colored-stone engine delegation, comparison modes, 12-field provenance) |
| Android Lint (`lintDebug`) | **Passed (0 errors)** | Report at `app/build/reports/lint-results-debug.html` |
| Signing certificate continuity | **Verified** | SHA-256 `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` matches Builds 1–21 |
| Zero-EPS & asset isolation audit | **Verified** | Zero `INTERNET` / `ACCESS_NETWORK_STATE`; `0` composite EPS files in both APKs; `0` private assets in Standard Build 22 (`12,510,348` bytes) and `app-debug.apk`; `7,867` private assets (`4,596` cut files = `2,297 × 2 + manifest.json + vectors.bin`) in Private Build 22 (`182,941,222` bytes); `4` public assets (`calibrated_catalog.json` + 3 creator assets) in both |
| GitHub Actions CI (`debug` & `dictionary-search`) | **Verified after push** | Cloud Linux KVM emulator verifies Standard APK dictionary coverage & fresh-install UI smoke |
| Local Windows emulator run (Build 22) | **Blocked by host WHPX `hr=80070005`** | Local Windows Hypervisor Platform returned `E_ACCESSDENIED` (`hr=80070005`) during Build 22 local emulator launch, and Android Emulator 37.4.2.0 software TCG exited `0xC0000005`. Local emulator UI screenshots and Build 21 → Build 22 on-device upgrade replay remain pending host WHPX recovery or physical-device execution. |

---

## Build 22 APK Checksums & External Closed Beta Suitability

| Edition | External Closed Beta Suitability | Local Path | Size (bytes) | SHA-256 |
| --- | --- | --- | --- | --- |
| **Standard Edition** | **SUITABLE for authorized external Closed Beta testers** (`0` restricted private assets; independently compiled factual calibrated catalog + open dictionary fundamentals + creator portfolio) | `.local/artifacts/mineralatlas-0.6.1-build22-calibrated-reference-debug.apk` | `12,510,348` | `482caa965ccfbc3124154019cea3ef5810708922787fe97ebbb57df6f76eb242` |
| **Private Scientific Edition** | **NOT suitable for external redistribution** (Project Owner internal testing only — embeds restricted scientific DBs, museum photos, Miller 1988 tables, and cut archive) | `.local/artifacts/mineralatlas-0.6.1-build22-calibrated-reference-private-debug.apk` | `182,941,222` | `68f3400ff50d65e6bdc713a5d4a4152a68307072bbce7b46fd1551dfc348838e` |
| **Default Gradle Output** | Clean Standard Edition (byte-identical to Standard Build 22) | `app/build/outputs/apk/debug/app-debug.apk` | `12,510,348` | `482caa965ccfbc3124154019cea3ef5810708922787fe97ebbb57df6f76eb242` |

---

## Physical-Device Acceptance Checklist (v0.6.1 Build 22)

1. Install Private Build 22 in-place over Build 21 (offline / Airplane Mode): verify existing favorites, bookmarks, theme, pinned tools, weight history, cut favorites, and artwork presentation prefs persist and first-launch welcome is NOT forced.
2. Open **Tools → Calibrated Size & Weight**:
   - Verify **Common Sizes** works without typing (Gemstone, vector Shape icons, Cutting Type, Size Class, Reset) and via natural-language queries: `sapphire oval 8x6`, `emerald 7 by 5`, `ruby round 2.5 mm`, `oval sapphire cabochon`, `emerald octagon 8×6`, `diamond melee 1.5 mm`.
   - Open `8×6 mm` Oval Emerald: verify conflict values (`1.00 · 1.13 · 1.26 ct`), `±0.15 mm` tolerance & mounting caution, adjustable depth % estimate, unobtrusive `ⓘ` Reference Information dialog, and transfers to **Weight Estimator**, **Reverse Weight**, **Melee & Parcel**, and **Compare Gems**.
   - Test **Published Tables**: verify Historical vs. Commercial separation, Faceted vs. Cabochon separation, clean `"1 reference result"` / `"N reference results"`, hidden pagination when single page, zero irrelevant drawing links, and contextual `ⓘ` info dialog.
   - Test **Compare Gems** at `8×6 mm` Oval across multiple gemstones in both **Published Commercial** and **Scientific Calculated** modes.
3. Open **Gemology → Diamond Shapes & Cuts**: confirm `18` curated individual Common Shapes and `2,297` drawings across `25` groups in **All Cutting Styles**, with zero composite EPS sheets, zero `WMF`/`EPS`/`lossless vector rendering`/`Other cuts` labels, preserved table-% filters/comparisons, and contextual `ⓘ` info dialog.
4. Spot-check **Dictionary**, **Mineral Profiles**, **Gem Property Atlas**, **Identify**, **Ring Size Converter**, and **ColorLab** across Light, Dark, and AMOLED themes to verify zero visible `"Source: ..."` lines in normal UI, clean contextual `ⓘ` dialogs, and **Settings → About** (`Version 0.6.1 (Build 22) · Closed Beta`).
