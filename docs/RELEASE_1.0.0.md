# MineralAtlas `v1.0.0` (Build 48) — Official Stable Release

**MineralAtlas v1.0.0** (`versionName = "1.0.0"`, `versionCode = 48`) is the first official stable, permanently production-signed Android release of MineralAtlas — an independent, free, open-source, offline-first scientific workstation for **Mineralogy, Gemology, and Professional Jewelry**.

Founded and created by **Farshid Roshanravan** (*Gemologist · Appraiser · Author · Independent Developer — Owner of Rayan Gems Inc., New York, USA — "Jewelry by Profession, Geek by Passion."*). Originally **Pocket Minerals** (*Established 2009 · Reimagined 2026*).

---

## Highlights of `v1.0.0`

1. **Six Dedicated Offline Workspaces:**
   - **Discover** — Universal Tool Finder (`88` registered features, natural-language `"How do I...?"` help search), Favorites, Pinned Tools, and Recently Viewed.
   - **Explore** — Mineral Encyclopedia, Molar Mass, Mohs/Knoop Hardness, Periodic Table, and Crystal Systems.
   - **Identify** — Quick, Gemology, and Mineralogy diagnostic identification with Strict/Flexible evidence matching and RI/SG handoffs.
   - **Gemology** — Fancy Color Diamond Lab (27-hue wheel), Diamond D–Z/Clarity/Proportions/LGD Screening, **Professional Diamond Price Calculator**, Pearl Lab (7 Value Factors, 19-hue wheel, weight & strands), Optics/Spectra/UV/Refractometer/Raman Lab, 91-Gemstone Encyclopedia & 4-stone Comparison, Treatments/Synthetics, Origins/Phenomena, Trade Color Terminology, Colored Stone Clarity, **Unified Gemstone & Diamond Inclusion Plotter**, and Gem & Mineral Dictionary.
   - **Jewelry** — Precious Metals & Metallurgy (31 alloys), **60 validated Jeweler's Calculators** with Kitco external market references & shared USD/ozt conversion bar, Jewelry Design/Settings/Finishes/Chains/Clasps/Enameling/Anatomy Atlas (208 profiles + 10 zoomable diagrams + *Periods of Vintage & Estate Jewelry*), Jewelry History (42 eras, 14 houses), **Birthstones, Anniversaries & Gemstone Traditions**, Period Identification Assistant, 12 Interactive Knowledge Maps (748 nodes), and **Unified Professional Examination Workbench** (multi-stone/metal dossiers, condition, provenance, cost worksheet & PDF/JSON export).
   - **Tools** — Complete grouped catalog, 22-category Offline Help Center (`99` entries, `18` verified Practical Examples), and 14-category In-App Testing Assistant (`120` structured cases).
2. **Professional Diamond Price Calculator (MA-008):**
   - Exact `BigDecimal` (`DECIMAL128`) bidirectional Discount %, Net $/ct, and Net Total solver across 19 unified shapes, compact adaptive Color (`D–Z`) & Clarity (`FL–I3`) grids, Price Matrix (Full USD / Hundreds), `M+/MR/MC` Memory, and dealer copy formats.
   - Streamlined 4-mode provider setup: **1. Login to Rapaport (Default)** (opt-in subscriber username & password Round & Pear CSV downloads with Android Keystore AES-256-GCM encryption, sanitized connection diagnostics, and `100×` unit anomaly protection), **2. Manual Pricing** (100% offline & free), **3. CSV Import** (Android Storage Access Framework), and **4. Demo Pricing** (strictly fictional synthetic data).
   - Zero proprietary Rapaport pricing data or subscriber credentials are bundled in any APK or repository.
3. **Unified Gemstone & Diamond Inclusion Plotter (MA-001):**
   - Opens directly in **Diamond** mode (`Round Brilliant — Table 57% · Culet: None (Pointed)` · Crown & Pavilion side by side; never Large Culet), switches cleanly to **Cushion Brilliant** side by side in Colored Gemstone mode, preserves annotations on switch, supports `14` public built-in templates (and verified archive pairs in Private Scientific Edition), custom local diagram import, and offline PNG/SVG/PDF export.
4. **Application-Wide Responsive Layouts & Accessibility (MA-004):**
   - Dedicated **Settings → Font Customization & Accessibility** (`85%–150%` font scale with `2.0×` combined cap, 4 font families, 3 weights, 3 spacings, High Contrast AAA `≥ 7:1`, Live Scientific Preview, Light/Dark/AMOLED themes) paired with adaptive responsive layouts (`ResponsiveLayout.kt`) eliminating vertical button-label wrapping across all 6 workspaces.
5. **Precious Metal Market References (MA-002) & Optional Update Checker (MA-003):**
   - One-tap Kitco external browser references (`Au`, `Ag`, `Pt`, `Pd`) with explicit Paste/Copy and shared USD/ozt storage across all 6 metal price calculators (zero scraping).
   - Manual and opt-in **Settings → Application Updates** checking official GitHub Releases metadata (Automatic checks **OFF by default**, zero silent installs, strict private-asset exclusion).

---

## Official Public Download & Verification (Standard Edition)

| Field | Value |
|---|---|
| **Public Artifact** | `MineralAtlas-v1.0.0-standard.apk` |
| **Version** | `v1.0.0` (`versionCode = 48`) |
| **Application ID** | `com.roshanravan.mineralatlas` |
| **Minimum Android** | Android 8.0 Oreo (API 26) or newer |
| **Recommended Free Storage** | ≥ 100 MB free (APK size: `11.09 MB` / `11,633,836 B`) |
| **SHA-256 Checksum** | `99c2f5f7201f1eb77b52cac580f6d756a00de91cc27696c57a10ecc42c842cf7` |
| **Production Signing Certificate (SHA-256)** | `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE` |
| **Permissions** | `INTERNET` & `ACCESS_NETWORK_STATE` (HTTPS-only, `usesCleartextTraffic="false"`, strictly scoped to opt-in Update Checker & opt-in Login to Rapaport); zero dangerous permissions, zero telemetry, zero ads |

### How to Install (New Users)

1. Download `MineralAtlas-v1.0.0-standard.apk` (and optionally `MineralAtlas-v1.0.0-standard.apk.sha256`) from the [official GitHub Release](https://github.com/roshanravan/MineralAtlas/releases/tag/v1.0.0).
2. *(Recommended)* Verify the SHA-256 checksum matches `99c2f5f7201f1eb77b52cac580f6d756a00de91cc27696c57a10ecc42c842cf7`.
3. Open the downloaded `.apk` file on your Android device (allow *Install unknown apps* for your browser or file manager if prompted).

### One-Time Migration Instructions for Existing Beta / Acceptance Testers

Existing beta and acceptance builds (`v0.6.x`–`v1.0.0` Builds 17–48 acceptance) were signed with the development/acceptance signing key (`2e2dc04c...62a5ed0c`). Starting with official **MineralAtlas v1.0.0**, all official releases use the permanent owner-controlled production signing key (`81:57:30:C6:...:8E:71:CE`). Because Android enforces strict certificate matching, an in-place upgrade from a beta build to production `v1.0.0` is blocked by the OS and requires a **one-time clean reinstall**:

1. **Back up supported data BEFORE uninstalling:** Open your existing beta app → **Settings → Offline Backup & Data Portability** → tap **Backup Dossiers** and **Backup Plots**, saving both JSON backups to a local folder (e.g., `Downloads`).
2. **Verify your backup files exist** and are non-empty in your device's file manager.
3. **Uninstall** the existing beta/acceptance MineralAtlas app.
4. **Install** the production-signed `MineralAtlas-v1.0.0-standard.apk`.
5. **Restore supported data:** Open **Settings → Offline Backup & Data Portability** → tap **Restore Dossiers** and **Restore Plots** to re-import your saved JSON files.
6. **Reconfigure excluded local items:** Note that JSON backups cover Examination Dossiers and Saved Inclusion Plots only. App preferences (theme, font settings, pinned tools, favorites), Diamond Calculator memory, locally cached price lists, and Android Keystore-encrypted Rapaport credentials are intentionally excluded from portable JSON backups and should be reconfigured after installing `v1.0.0`.
7. **Future updates:** All future official production releases (`v1.0.1`, `v1.1.0`, etc.) will use this exact same production key and will upgrade cleanly in-place without uninstalling.

---

## Edition Comparison & Redistribution Rights

MineralAtlas is built in three editions from the exact same `v1.0.0` (Build 48) Android application source code, all sharing package ID `com.roshanravan.mineralatlas` and signed with the permanent production key (`81:57:30:C6:...:8E:71:CE`):

| Edition | Size | Publicly Published? | Included Resources | Update Checker Behavior |
|---|---|---|---|---|
| **Standard Edition** (`standard`) | `11.09 MiB` (`11,633,836 B`) | **Yes — Official Public GitHub Release** | Complete open-source application: all 6 workspaces, 88 registered tools, 60 Jeweler's Calculators, Diamond Price Calculator (`Login to Rapaport`, Manual, CSV Import, Demo), Pearl Lab, Optics/Spectra/UV/Raman, 91-Gemstone Encyclopedia, 208 Jewelry Design/Setting/Finish profiles, 10 Anatomy diagrams, Jewelry History, Birthstones & Anniversaries, 12 Knowledge Maps (748 nodes), 14 built-in Inclusion Plotter templates, Professional Examination Workbench, Offline Help Center, and Testing Assistant — `100%` redistribution-cleared | Checks GitHub Releases (when manually tapped or opted in) and offers **only** public Standard Edition APKs |
| **Community Beta Edition** (`community-beta`) | `11.09 MiB` (`11,633,840 B`) | **Local Beta Channel Only** (not published publicly without separate authorization) | Identical redistribution-cleared open-source asset set as Standard Edition (`0` private databases, `0` private photos/cuts, `0` `.eps`) | Matches `community-beta` or falls back to `standard`; excludes private assets |
| **Full / Private Scientific Edition** (`private`) | `174.48 MiB` / `183.0 MB` (`182,955,398 B`) | **No — Owner Local Only (Restricted Resources)** | Everything in Standard Edition **plus** `7,897` total offline assets including: `4,144`-mineral `science.sqlite` encyclopedia, `1,633` full-resolution mineral photographs + `1,633` thumbnails (`140.4 MB`), `2,297` individual diamond/gemstone cut illustrations (`28.0 MB`, `446` verified Crown+Pavilion plotting pairs), GIA Gem Property Charts A & B (`127` materials), `4,144` local dictionary fact records, `929` multi-evidence identification profiles, and `14` offline laboratory FTS SQLite databases | **Protected:** `AppUpdateEngine.selectCompatiblePublicAsset` always returns `null` for `private` builds and displays *Private Edition (Owner Update)* — **never** offers or replaces a Full/Private installation with the Standard Edition APK |

> **Why the ~183 MB Full / Private Scientific Edition is NOT attached to the public GitHub Release:** Per `DATA_LICENSE.md` and `ATTRIBUTIONS.md`, the Full / Private Scientific Edition bundles third-party / legacy archive resources whose public redistribution rights are not cleared (including `1,633` historical mineral specimen photographs with pending item-level NHMLA/third-party photo clearance, `2,297` archive cut drawings, and structured GIA / legacy reference extracts). To strictly respect copyright and licensing boundaries, only the 100% redistribution-cleared **Standard Edition** is published on GitHub Releases, while the complete production-signed **Full / Private Scientific Edition** is preserved locally for owner use.

### Local Non-Public Production Editions (Maintained Locally — Not Publicly Distributed)

- **Community Beta Edition (local only):** `.local/releases/v1.0.0-production/MineralAtlas-v1.0.0-community-beta.apk` (`11,633,840 B` · `SHA-256: 2a60b15012be7c745bde540d44f0b2f54c6700ffb470a7f40df9ab3fc65b53ab`)
- **Full / Private Scientific Edition (owner local only — never redistributed):** `.local/releases/v1.0.0-production/MineralAtlas-v1.0.0-private-scientific.apk` (`182,955,398 B` · `SHA-256: 64dc2233b04d72549d6988db18e03943a070c2e87abd4f162cf0e15b96d8d89e` · checksum file: `.local/releases/v1.0.0-production/MineralAtlas-v1.0.0-private-scientific.apk.sha256`)

---

## Known Limitations

- **Authorized Rapaport Pricing:** Requires an active eligible Rapaport subscriber account; MineralAtlas does not sell subscriptions or bundle proprietary price lists. Rapaport pricing data is proprietary and requires authorized access. MineralAtlas is an independent application and is not affiliated with or endorsed by Rapaport.
- **Android Keystore Hardware Backing:** Hardware-backed TEE/StrongBox vs. software-backed Keystore encryption depends on individual device hardware and is honestly displayed at runtime in Diamond Price Calculator → Setup & Settings.
- **Scoped Offline Backup:** Settings Backup/Restore exports Examination Workbench Dossiers and Saved Inclusion Plots only; app preferences, Keystore credentials, and cached price lists are excluded.
- **No Cloud Sync / No Web or iOS Version:** `v1.0.0` is an offline-first Android application (API 26+).

---

## Draft Telegram Community Announcement (For Owner Review — Not Automatically Sent)

> **MineralAtlas v1.0.0 — Official Stable Release is Live!**
>
> After months of scientific validation and community testing, the first official stable release of **MineralAtlas v1.0.0** (Android 8.0+) is now publicly available on GitHub Releases!
>
> **What's inside (100% free, open-source & offline-first):**
> - **6 Workspaces:** Discover · Explore · Identify · Gemology · Jewelry · Tools (`88` registered tools & references)
> - **Gemology Labs:** Diamond D–Z/Clarity/Proportions/LGD Screening, Fancy Color Diamond Lab, Professional Diamond Price Calculator (with opt-in Login to Rapaport, Manual Pricing & CSV Import), Pearl Lab, Optics/Spectra/UV/Refractometer/Raman Lab, 91-Gemstone Encyclopedia, and Unified Gemstone & Diamond Inclusion Plotter
> - **Jewelry & Bench Lab:** 60 validated Jeweler's Calculators, Precious Metals & 31 Alloys, 208 Jewelry Design/Settings/Finishes/Anatomy Profiles, Jewelry History, Birthstones & Anniversaries, 12 Knowledge Maps, and Professional Examination Workbench
> - **Accessibility & Polish:** App-wide responsive layouts (`85%–150%` font scale, Light/Dark/AMOLED/High-Contrast themes) and optional GitHub Releases Update Checker (OFF by default)
>
> **Download Standard Edition APK + SHA-256:**
> https://github.com/roshanravan/MineralAtlas/releases/tag/v1.0.0
>
> **Project Website & Tutorials:**
> https://roshanravan.github.io/MineralAtlas/
>
> **Note for existing beta testers:** Official `v1.0.0` switches to our permanent production signing key. Please back up your Examination Dossiers and Inclusion Plots in *Settings → Offline Backup*, uninstall the beta build once, install `v1.0.0`, and restore your backups. All future official updates will install smoothly in-place!
