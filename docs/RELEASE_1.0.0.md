# MineralAtlas v1.0.0 (Build 47) — Official Release Candidate Notes

- **Version:** `1.0.0` (`versionCode = 47`)
- **Branch:** `ag/v100-build47-acceptance-fixes` (stacked on `ag/v100-final-release-build46` `bf97464`)
- **Minimum Android:** Android 8.0 Oreo (API 26+) · Target SDK 36
- **Recommended Storage:** ~60 MB (Standard / Community Beta) · ~350 MB (Private Scientific Edition)

## Build 47 Physical Acceptance Corrections

- **Application-Wide Responsive UI (`ResponsiveLayout.kt`):** Fixed horizontal button compression and character-by-character wrapping at `85%–150%` font scales across Diamond Price Calculator (`Disconnect` / `Remove Saved Credentials` below status), Application Update Checker, Font Customization (`Reset to Default`), Inclusion Plotter (`Custom` mode chip), Settings, Help, and all 6 workspaces.
- **Diamond Price Calculator (MA-008):** Enabled explicit opt-in live subscriber connectivity (Modern API Client ID/Secret & Legacy CSV Username/Password), Test Connection, independent Round & Pear list downloads, runtime-verified Keystore hardware-backing label, optional Automatic Sync (`Off` default), Modern API factory default (no auto-send), unified 19-shape selector, and compact adaptive Color (`D–Z`) & Clarity (`FL–I3`) grids.
- **Inclusion Plotter (MA-001):** Opens directly in **Diamond** mode (`Round Brilliant — Table 57% · Culet: None (Pointed)` · Crown & Pavilion side by side), switches cleanly to **Cushion Brilliant** side by side in Colored Gemstone mode, and uses a compact collapsible header so the plotting canvas gets primary screen space.

## Highlights

1. **Inclusion Plotter Overhaul (MA-001):**
   - Verified factory defaults: Diamond mode opens on paired Crown + Pavilion **Round Brilliant — Table 57% · Culet: None (Pointed)** (never Large Culet); Colored Gemstone mode opens on paired **Cushion Brilliant** (Standard Edition cleanly uses authorized Built-In vectors).
   - **Dual Side-by-Side (`Both | Crown | Pavilion`)** plotting canvas with strictly isolated normalized `(0..1)` coordinates for Crown and Pavilion.
   - Multi-path archive pairing expanded from `392` to **`446`** verified strict 1-to-1 Crown+Pavilion pairs cleanly separated from single-artwork Combined cuts.
   - Overhauled Template Browser with exact 10-category order (`All Archive Cuts`, `Favorites`, `Combined`, `Crown`, `Pavilion`, `Historic`, `Recent`, `Paired Crown & Pavilion`, `Built-In`, `Custom`), Shape/Culet/Table filters, Detailed/Compact/Grid views, Full-Screen Preview Dialog, annotation-preserving mode/template confirmation, and persistent Personal Defaults per mode.
2. **Professional Diamond Price Calculator (MA-008):**
   - Exact `BigDecimal` (`DECIMAL128`) bidirectional solver across **Discount/Premium %**, **Net $/ct**, and **Net Total** with lock modes (`Lock %`, `Lock $/ct`, `Lock Total`) and quick presets (`-5%` to `-50%` and `-5/-1/+1/+5`).
   - 19 shapes separating actual stone shape from Round/Pear trade benchmark tables, D–Z color, FL–I3 clarity (with explicit optional `FL → IF` mapping and `SI3` commercial designation notice), and exact carat bracket lookup (never rounding `0.99` up to `1.00`).
   - 4 tabs: **Calculator**, **Price Matrix** (Full USD / Hundreds display toggle, tap-to-populate, zero bulk export), **Memory** (`M+` / `MR` / `MC`), and **Setup & Settings** (Android SAF CSV import with validation preview & explicit 100× unit confirmation, hardware-backed `AndroidKeyStore` AES-256-GCM credential store, strictly fictional synthetic demo fixtures, and required Rapaport attribution notice). Zero proprietary Rapaport data is bundled; live API sync remains disabled pending live authorized subscriber verification.
3. **Precious Metal Market Price References (MA-002):**
   - One-tap external browser links to Kitco public metal pages (`Au`, `Ag`, `Pt`, `Pd`) + optional validated custom HTTPS reference URL, explicit Paste/Copy, shared per-metal USD/troy oz storage with UTC timestamps & quote tags, automatic `/g`, `/dwt`, `/gr`, `/kg` conversions, and calculation-local overrides across all 6 metal price calculators (zero scraping or market APIs).
4. **Font Customization & Accessibility (MA-004):**
   - Dedicated **Settings → Font & Accessibility** card with Font Scale (`85%–150%`, combined `2.0×` double-scaling cap), 4 Font Families (`System Default`, `Clean Sans`, `Editorial Serif`, `Scientific Mono`), 3 Weights, 3 Line Spacings, WCAG 2.1 AAA High Contrast (`≥ 7:1`) & Warm/Slate ink presets, Live Scientific Preview, and Reset.
5. **Manual & Opt-In Application Update Checker (MA-003):**
   - Dedicated **Settings → Application Updates** card checking official GitHub Releases metadata via bounded HTTPS requests (Automatic checks **OFF by default**, optional `Every Launch` / `Daily` / `Weekly` / `Monthly`), SemVer comparison blocking downgrades, strict exclusion of Private/Scientific APK assets publicly, SHA-256 display, and graceful offline handling.
6. **Clean Ordinary UI (MA-007) & Release Stabilization (MA-006):**
   - Removed visible `(i)` bibliographic popups, `Chart/Row` tags, inline `Source:` labels, Help `References:`, and mineral profile bibliography clutter from ordinary screens while preserving internal provenance metadata and legally required copyright, Apache 2.0, NHMLA specimen credit, Kitco, and Rapaport notices.
   - Added impossible-date validation in Birthstone Finder (`April 31` & `Feb 30` rejected; `Feb 29` valid as leap-year birthday), permanently resolved the CI `dictionary-search` `HPHT` IME Back flake, and updated privacy/backup disclosures honestly.

## Verified Build 47 Signed APKs (Local Staging Only — Not Published)

| Edition | Path | Size | SHA-256 |
|---|---|---|---|
| **Standard Edition** | `.local/releases/v1.0.0-build47/MineralAtlas-v1.0.0-build47-standard.apk` | `16,264,451 B` (`15.51 MB`) | `2ddfeb0c956d845f5e2dc4e3a880763098307b4331a915c20cfe2abc93bb6d72` |
| **Community Beta Edition** | `.local/releases/v1.0.0-build47/MineralAtlas-v1.0.0-build47-community-beta.apk` | `16,264,451 B` (`15.51 MB`) | `661c42062b78210867caaad95fb446e667e130dc14996020ecbdd950f5d31eb6` |
| **Private Scientific Edition** | `.local/releases/v1.0.0-build47/MineralAtlas-v1.0.0-build47-private-scientific.apk` | `187,481,496 B` (`178.80 MB`) | `a7fc2073f3ba25fd115a0bfc9ea2339fb3700ab5e64a20713c2434b343670268` |

- **Signing Identity:** Continuous Build 17–47 acceptance certificate `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`com.roshanravan.mineralatlas`) — upgrades seamlessly over Build 46 without uninstalling or losing user data. **Owner Decision Required:** See [PRODUCTION_RELEASE_PROCEDURE.md](PRODUCTION_RELEASE_PROCEDURE.md) for permanent owner-controlled production release keystore creation before public distribution.
- **Automated Verification:** `66 / 66` Python + `162 / 162` JVM (**228 / 228** passed), `:app:lintDebug` `0` errors, `0` EPS, strict edition isolation, strictly scoped optional networking permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `usesCleartextTraffic="false"`).

## Draft Telegram Release Announcement (Community Beta — Ready for Owner Review)

> **MineralAtlas v1.0.0 (Build 47) — Official Release Candidate**
>
> MineralAtlas v1.0.0 (Build 47) is ready for testing across all 6 offline workspaces (**Discover · Explore · Identify · Gemology · Jewelry · Tools**):
>
> • **Application-Wide Responsive UI:** Clean adaptive button & header layouts across 85%–150% font scales, portrait & landscape, and all themes
> • **Inclusion Plotter Overhaul:** Opens in Diamond mode (Round Brilliant 57% · Pointed/None Culet) with side-by-side Crown + Pavilion canvas, compact header, Cushion Brilliant colored-stone default, culet/table filters & Full-Screen Preview
> • **Professional Diamond Price Calculator:** Exact-decimal bidirectional Discount / Net $/ct / Net Total math, unified 19-shape selector, compact Color & Clarity grids, Price Matrix, Memory, local SAF CSV import & opt-in subscriber API connectivity
> • **Precious Metal Market Price References:** One-tap Kitco external browser links, Paste/Copy & shared USD/ozt storage with automatic `/g`, `/dwt`, `/gr`, `/kg` conversions across all 6 metal price calculators
> • **Font Customization & Accessibility:** Font Scale (85%–150%), 4 font families, High Contrast (AAA) & Live Scientific Preview in Settings
> • **Optional Update Checker:** Manual & opt-in GitHub Releases check in Settings (Automatic checks OFF by default; core science remains 100% offline)
>
> Community & feedback: https://roshanravan.url.lol/mineralatlas
> Voluntary creator support (optional — all features remain 100% free): https://ko-fi.com/roshanravan
