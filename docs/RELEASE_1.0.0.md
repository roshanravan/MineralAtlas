# MineralAtlas `v1.0.0` (Build 49) — Official Stable Release (Standard & Full Editions)

**MineralAtlas v1.0.0** (`versionName = "1.0.0"`, `versionCode = 49`) is the first official stable, permanently production-signed Android release of MineralAtlas — an independent, free, open-source, offline-first scientific workstation for **Mineralogy, Gemology, and Professional Jewelry**.

Founded and created by **Farshid Roshanravan** (*Gemologist · Appraiser · Author · Independent Developer — Owner of Rayan Gems Inc., New York, USA — "Jewelry by Profession, Geek by Passion."*). Originally **Pocket Minerals** (*Established 2009 · Reimagined 2026*).

---

## Official Public Downloads & Verification (`v1.0.0` Build 49)

Both **Standard Edition** and **Full Edition** are published on the same [official GitHub Release `v1.0.0`](https://github.com/roshanravan/MineralAtlas/releases/tag/v1.0.0), share package ID `com.roshanravan.mineralatlas`, and are signed with the permanent owner-controlled production key (`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`).

| Edition | Public Filename | Size | SHA-256 Checksum | Obtainium APK Filter Regex |
|---|---|---|---|---|
| **Standard Edition** | `MineralAtlas-v1.0.0-standard.apk` | `11.09 MiB` (`11,633,841 B`) | `6acf8bee6f39595bb84b65a8bb4fbeaa7ae7257cb95adaf25a1360e6457debc2` | `MineralAtlas-.*-standard\.apk$` |
| **Full Edition** | `MineralAtlas-v1.0.0-full.apk` | `174.48 MiB` / `183.0 MB` (`182,955,403 B`) | `dca7fd5e3b8fc94401e6e8659f421f76d35a4d155304e2450fa7dbb9c337817a` | `MineralAtlas-.*-full\.apk$` |

- **Requirements:** Android 8.0 Oreo (`minSdk = 26`) or newer · Free storage: ≥ 100 MB (Standard) / ≥ 400 MB (Full)
- **Permissions:** Strictly `INTERNET` & `ACCESS_NETWORK_STATE` (`usesCleartextTraffic="false"`, `allowBackup="false"`), scoped exclusively to optional GitHub Releases Update Checking (OFF by default) and opt-in **Login to Rapaport** subscriber CSV downloads. Zero dangerous permissions, zero telemetry, zero ads.

---

## Standard Edition vs. Full Edition Comparison

| Feature / Resource | Standard Edition (`11.1 MiB`) | Full Edition (`174.5 MiB` / `183 MB`) |
|---|---|---|
| **All 6 Workspaces & 88 Registered Tools** (Discover, Explore, Identify, Gemology, Jewelry, Tools) | Included | Included |
| **60 Jeweler's Calculators, Precious Metals & 31 Alloys** (incl. Kitco external reference links) | Included | Included |
| **Professional Diamond Price Calculator** (`Login to Rapaport` default, Manual Pricing, CSV Import, Demo Pricing, Price Matrix, M+/MR/MC Memory) | Included | Included |
| **Pearl Lab, Optics/Spectra/UV/Raman, 91-Gemstone Encyclopedia, 208 Jewelry Design/Settings/Finishes, 10 Anatomy Diagrams, Jewelry History, Birthstones & Anniversaries, 12 Knowledge Maps (748 nodes), Professional Examination Workbench** | Included | Included |
| **Offline Help Center (`99` entries, `18` Examples) & Testing Assistant (`120` cases)** | Included | Included |
| **Unified Gemstone & Diamond Inclusion Plotter** | `14` Built-In vector templates + custom local diagram import + PNG/SVG/PDF export | Everything in Standard **+** **`2,297` individual diamond/gemstone cut illustrations** (`2,270` plotter-compatible, `446` verified Crown+Pavilion pairs incl. Round Brilliant 57% None-Culet & Cushion Brilliant) |
| **Complete Mineral Encyclopedia (`science.sqlite`)** | Core public mineral catalog | Full **`4,144`-mineral** encyclopedia (`4,144` crystallography/optical/physical records, `3,370` localities, `949` alternate names, `632` crystal classes, `458` groups) |
| **Offline Mineral Specimen Photographs** | — | **`1,633` full-resolution photographs + `1,633` thumbnails** (`140.4 MB`) |
| **GIA Gem Property Charts A & B + Extended Dictionary & ID Evidence** | Core identification & dictionary | **GIA Charts A & B (`127` materials)** + **`4,144` local dictionary fact profiles** + **`929` multi-evidence identification profiles** + `14` offline FTS laboratory SQLite databases |
| **In-App Update Checker & Obtainium Channel** | Tracks **`*-standard.apk`** exclusively (never offers `*-full.apk`) | Tracks **`*-full.apk`** exclusively (never offers `*-standard.apk`) |

*(Community Beta Edition — `MineralAtlas-v1.0.0-community-beta.apk`, `11,633,834 B`, `SHA-256: fe21c50428e621716180993de711f8194353ef22dc34d777c60924f13418527b` — is maintained locally only and not publicly published.)*

---

## Installation, Obtainium & One-Time Beta Migration

### New Users
1. Choose **Standard Edition** (`11.1 MiB`, fast lightweight install) or **Full Edition** (`174.5 MiB`, complete offline photo/cut/database archive) from the [v1.0.0 GitHub Release](https://github.com/roshanravan/MineralAtlas/releases/tag/v1.0.0).
2. *(Recommended)* Verify the downloaded APK's SHA-256 against its matching `.sha256` file.
3. Tap the APK to install via Android's standard package installer.

### Tracking Updates with Obtainium
Add `https://github.com/roshanravan/MineralAtlas` in Obtainium and set **Filter APKs by Regular Expression**:
- **Standard Edition:** `MineralAtlas-.*-standard\.apk$`
- **Full Edition:** `MineralAtlas-.*-full\.apk$`

### One-Time Migration for Existing Beta / Acceptance Testers
Pre-release beta/acceptance builds (`v0.6.x`–`v1.0.0` Builds 17–48 acceptance) used the development/acceptance signing key (`2e2dc04c...62a5ed0c`). Because official `v1.0.0` uses the permanent production signing key (`81:57:30:C6:...:8E:71:CE`), Android requires a **one-time clean reinstall**:
1. **Before uninstalling your beta build:** open **Settings → Offline Backup & Data Portability** → tap **Backup Dossiers** and **Backup Plots** and verify both JSON files are saved locally.
2. **Uninstall** the beta/acceptance build.
3. **Install** `MineralAtlas-v1.0.0-standard.apk` or `MineralAtlas-v1.0.0-full.apk`.
4. Open **Settings → Offline Backup & Data Portability** → restore your Dossiers and Inclusion Plots.
5. Reconfigure local preferences, favorites/pins, and any Rapaport login credentials (excluded from portable JSON backups).
6. **Future Updates:** All future production releases (`v1.0.1+`) use this exact same permanent production signing key and upgrade cleanly in-place without uninstalling.

---

## Disclosures & Known Limitations

- **Rapaport Pricing Disclosure:** Rapaport pricing data is proprietary and requires authorized access. MineralAtlas is an independent application and is not affiliated with or endorsed by Rapaport. Zero proprietary pricing data or subscriber credentials are bundled in either APK.
- **Attributions:** MineralAtlas preserves all required open-source licenses (Apache 2.0), creator credit (Farshid Roshanravan / Rayan Gems Inc.), Pocket Minerals (2009) heritage & NHMLA acknowledgments, Kitco external reference attribution, and Rapaport provider disclosure.
- **Scoped Offline Backup:** Settings JSON backup/restore covers Examination Workbench Dossiers and Saved Inclusion Plots only.
