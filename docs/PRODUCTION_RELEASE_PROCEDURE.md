# MineralAtlas `v1.0.0` — Final Production Release Procedure (Prepared — Not Executed)

> **Governance Gate:** This document prepares the complete, repeatable procedure for launching the first official public **MineralAtlas `v1.0.0`** release. **None of the irreversible production steps below have been executed.** Do not generate a replacement signing key, merge stacked PRs, publish GitHub Releases, or distribute APKs without explicit owner execution/approval.

---

## 1. Permanent Owner-Controlled Production Signing Keystore Procedure

Builds 17–47 intentionally share the continuous acceptance certificate (`SHA-256: 2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`, `.local/android-user/debug.keystore`) so physical acceptance upgrades work seamlessly over Build 46. **Before public distribution**, create a permanent owner-controlled production release keystore outside the Git repository:

```powershell
# Run strictly on the owner's trusted local machine OUTSIDE D:\Development\MineralAtlas (NEVER commit to Git!)
$keystoreDir = "C:\Users\rosha\SecureKeys\MineralAtlas"
New-Item -ItemType Directory -Force -Path $keystoreDir | Out-Null

keytool -genkeypair -v `
  -keystore "$keystoreDir\mineralatlas-release.jks" `
  -storetype PKCS12 `
  -alias mineralatlas_release `
  -keyalg RSA -keysize 4096 `
  -sigalg SHA256withRSA `
  -validity 10000 `
  -dname "CN=Farshid Roshanravan, OU=MineralAtlas, O=Rayan Gems Inc., L=New York, ST=NY, C=US"

# Record the public SHA-256 certificate fingerprint (safe to publish for APK verification!)
keytool -list -v -keystore "$keystoreDir\mineralatlas-release.jks" -alias mineralatlas_release
```

### Secure Signing-Key Backup Procedure
1. Store the keystore file (`mineralatlas-release.jks`) and its strong passphrase **separately** in at least two offline encrypted backups (e.g., encrypted hardware USB + password manager vault).
2. Store the keystore password and key password ONLY via local environment variables (`MINERALATLAS_KEYSTORE_PATH`, `MINERALATLAS_STORE_PASS`, `MINERALATLAS_KEY_ALIAS`, `MINERALATLAS_KEY_PASS`) or an untracked `.local/signing.properties` file (never tracked in Git, never echoed in CI logs).
3. Record the **public SHA-256 certificate fingerprint** in GitHub Release notes so users can independently verify downloaded APKs with `apksigner verify --print-certs`.

---

## 2. Beta-to-Production Migration Implications & Scoped Backup Limitations

- **Why a clean install is required once:** Android strictly rejects installing an APK signed with a new production certificate over an existing debug-signed Build 17–47 install (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
- **Pre-migration user steps (for existing Closed/Community Beta testers):**
  1. Open **Settings → Offline Backup & Data Portability** in Build 46/47.
  2. Export **Backup Dossiers** (JSON) and **Backup Plots** (JSON) to device storage / Downloads.
  3. Uninstall the debug-signed beta build.
  4. Install the production-signed `MineralAtlas-v1.0.0-standard.apk`.
  5. Open **Settings → Offline Backup & Data Portability** and restore both JSON files.
- **Honest Scoped Backup Coverage Limitations (Communicate Clearly to Beta Testers):**
  - Exported JSON covers **Examination Workbench Dossiers** and **Saved Inclusion Plots**.
  - **Not included in JSON backup:** Favorites, Pinned Tools, Search History, Dictionary Bookmarks, Saved Weight/Jeweler Calculation Histories, Identification Sessions, Diamond Price Calculator Cache/Memory, Stored Keystore Credentials, Font/Theme Preferences, and External Photo Attachment Bytes (linked external photo URIs may need manual re-attachment after reinstall).

---

## 3. Safe Stacked PR Consolidation Plan (Preserving Codex's `main` Presentation Layer)

Current repository topology:
- **`origin/main` (`7c8f46b`)**: Contains Codex's newer public GitHub README redesign, interactive GitHub Pages website (`docs/index.html`), 224 screenshots, 94 tutorial documentation files, and YouTube publishing infrastructure.
- **Stacked Android Development Chain (`PR #21` → ... → `PR #44` → `PR #47` → `PR #49` Build 47)**: Contains the complete, verified `v1.0.0` Android application, JVM/Python test suites, and scientific JSON datasets.
- **Surgical MA-007 Public-Docs PR (`PR #48`, `ag/ma007-public-docs-cleanup` off `main`)**: Removes 98 optional bibliographic `Reference titles` blocks from `docs/illustrated/OPERATING_INSTRUCTIONS.md`.

### Zero-Loss Consolidation Sequence (Owner Executed)
1. **First**, review and merge **`PR #48`** into `main` (zero conflicts; preserves all Codex website/README/video files).
2. **Second**, create a single clean integration branch `release/v1.0.0-merge` off updated `main`, merge the final approved Build 47 branch (`ag/v100-build47-acceptance-fixes`) using careful conflict resolution:
   - **Keep from Build 47 (`ag/v100-build47-acceptance-fixes`):** `app/`, `tools/`, `.github/workflows/android.yml`, `PRIVACY.md`, `STATUS.md`, `CHANGELOG.md`, `docs/RELEASE_1.0.0.md`, `docs/PRODUCTION_RELEASE_PROCEDURE.md`, `docs/help_coverage_inventory.json`, `docs/testing_coverage_inventory.json`, `docs/RELEASE_READINESS_REPORT.md`, `docs/CONSOLIDATED_FEATURE_INVENTORY.md`.
   - **Preserve from `main` (Codex Presentation Layer):** `README.md` (with minimal targeted version/offline-networking line sync only), `docs/index.html`, `docs/illustrated/`, `docs/screenshots/`, and all YouTube/video automation scripts & inventories.
3. **Third**, run the full verification suite (`66` Python + `162` JVM + `:app:lintDebug` + GitHub Actions CI `debug` & `dictionary-search`) on the consolidated PR before merging to `main`.
4. **Fourth**, close superseded intermediate stacked Draft PRs cleanly once the consolidated `v1.0.0` PR merges into `main`.

---

## 4. Final Production APK Build & Verification Checklist

1. Build **Release** (`assembleRelease` signed with `mineralatlas-release.jks`) for:
   - **Public Standard Edition (`MineralAtlas-v1.0.0-standard.apk`)** — ZERO private assets!
   - **Owner-Only Private Scientific Edition (`MineralAtlas-v1.0.0-private-scientific.apk`)** — strictly local, **NEVER uploaded to GitHub Releases or shared publicly**!
2. Run mandatory verification on every production APK:
   - `apksigner verify --print-certs` → confirm permanent production SHA-256 fingerprint (NOT debug keystore!).
   - `aapt dump badging` → confirm `package: name='com.roshanravan.mineralatlas'`, `versionName='1.0.0'`, `versionCode >= 47`.
   - `aapt dump permissions` → confirm ONLY `INTERNET`, `ACCESS_NETWORK_STATE`, and AndroidX internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`usesCleartextTraffic=false`, `allowBackup=false`, ZERO dangerous permissions).
   - ZIP integrity & edition isolation → confirm `0` `.eps`, `0` private SQLite/cut archives in Standard APK, `0` bundled Rapaport price lists.
   - Generate `SHA256SUMS.txt` for public GitHub Release upload.
3. Perform clean-install smoke test on a physical Android phone in Airplane Mode + opt-in live update/diamond checks.

---

## 5. GitHub Release `v1.0.0` & Telegram Announcement Preparation

- **Git Tag:** `v1.0.0` on consolidated `main` commit (annotated tag).
- **Public GitHub Release Assets ONLY:**
  - `MineralAtlas-v1.0.0-standard.apk`
  - `SHA256SUMS.txt` (including APK SHA-256 + production signing certificate SHA-256 fingerprint)
  - *(NEVER upload `private-scientific.apk` to GitHub Releases!)*
- **Release Notes Source:** [docs/RELEASE_1.0.0.md](RELEASE_1.0.0.md) (updated with final production signing fingerprint & beta migration notice).
- **Telegram Releases Topic Announcement (Manual Owner Upload):** Ready-to-post draft included inside [docs/RELEASE_1.0.0.md](RELEASE_1.0.0.md) with official community link `https://roshanravan.url.lol/mineralatlas` and optional Ko-fi link `https://ko-fi.com/roshanravan`.
