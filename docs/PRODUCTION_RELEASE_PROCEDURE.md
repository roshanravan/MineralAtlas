# MineralAtlas — Permanent Production Release & Signing Procedure

> **Policy Effective `v1.0.1` Onward:** MineralAtlas publishes **ONE** official public Android distribution: **MineralAtlas Full Edition** (`MineralAtlas-v{version}-full.apk`), signed with the permanent owner-controlled RSA-4096 production certificate. Separate public Standard Edition and Community Beta APK distributions are permanently discontinued (historical `v1.0.0` release assets remain preserved on GitHub Releases).

---

## 1. Permanent Production Signing Identity

- **Package / Application ID:** `com.roshanravan.mineralatlas`
- **Keystore Path (strictly outside Git):** `C:\Users\rosha\MineralAtlas-Signing\MineralAtlas-release.jks`
- **Public Certificate:** `C:\Users\rosha\MineralAtlas-Signing\MineralAtlas-release-certificate.pem`
- **Key Alias:** `mineralatlas`
- **Key Algorithm / Validity:** RSA 4096-bit · `SHA256withRSA` · 36,500 days
- **Permanent Certificate SHA-256 Fingerprint:**
  `81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

**Strict Signing Rules:**
- Never regenerate, replace, convert, or modify the permanent production keystore.
- Never commit keystores, passwords, DPAPI blobs, or signing secrets to Git or GitHub.
- Never echo passwords in command-line arguments, logs, reports, or terminal history.

---

## 2. One-Time Windows DPAPI Credential Enrollment (Owner Machine)

To enable **fully unattended** future production builds across restarts and reboots without writing any plaintext passwords to disk:

```powershell
Set-Location "D:\Development\MineralAtlas"
powershell -ExecutionPolicy Bypass -File "D:\Development\MineralAtlas\tools\release\init-production-signing.ps1"
```

What `init-production-signing.ps1` does:
1. Prompts interactively (`Read-Host -AsSecureString`) for the keystore password and `mineralatlas` private key password.
2. Runs `tools\release\VerifyJksKey.java` via process-scoped environment variables to verify both keystore opening, private key recovery, and exact SHA-256 certificate fingerprint match.
3. Encrypts both passwords using Windows **DPAPI (`ProtectedData.Protect`, `CurrentUser` scope)** with application-specific entropy and writes the encrypted JSON store strictly outside Git at `C:\Users\rosha\MineralAtlas-Signing\signing-credentials.dpapi.json`.
4. Locks NTFS permissions on the DPAPI file strictly to the current Windows user (`icacls /inheritance:r /grant:r "$env:USERNAME:(F)"`).
5. Zeroes unmanaged BSTR buffers and plaintext byte arrays in a `finally` block.

---

## 3. Unattended Production Build & Verification Pipeline

Once DPAPI enrollment is complete, every future official release is built, signed, and cryptographically verified with a single unattended command:

```powershell
Set-Location "D:\Development\MineralAtlas"
powershell -ExecutionPolicy Bypass -File "D:\Development\MineralAtlas\tools\release\build-production-release.ps1"
```

Pipeline stages (100% automated, zero plaintext files created on disk):
1. Decrypts credentials in-memory via Windows DPAPI (`CurrentUser` scope).
2. Verifies permanent keystore, private key recovery, and expected SHA-256 certificate fingerprint.
3. Runs the full Python scientific test suite (`tools/science`), Kotlin/JVM unit tests (`:app:testDebugUnitTest`), and Android Lint (`:app:lintDebug`).
4. Runs `gradlew.bat --no-daemon assembleRelease "-PprivateAssets=.local/private-v02" "-PeditionChannel=full"` injecting signing secrets exclusively through child-process environment variables (`MINERALATLAS_RELEASE_KEYSTORE`, `MINERALATLAS_RELEASE_STORE_PASS`, `MINERALATLAS_RELEASE_KEY_ALIAS`, `MINERALATLAS_RELEASE_KEY_PASS`).
5. Verifies the generated `MineralAtlas-v{version}-full.apk` with:
   - `apksigner verify --verbose --print-certs` (exact permanent SHA-256 fingerprint match)
   - `aapt dump badging` (`com.roshanravan.mineralatlas`, exact `versionCode` & `versionName`)
   - `aapt dump permissions` (only `INTERNET`, `ACCESS_NETWORK_STATE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`)
   - `usesCleartextTraffic=false` manifest check
   - Full ZIP integrity check, Full Edition asset inventory (`> 7,000` assets), and zero bundled Rapaport CSV check
6. Writes `.local\releases\v{version}-build{code}-production\MineralAtlas-v{version}-full.apk`, `MineralAtlas-v{version}-full.apk.sha256`, and `release-manifest.json`, then zeroes all in-memory credential buffers.

---

## 4. Official GitHub Release & Website Publication

Every official stable release publishes **strictly two release assets**:
1. `MineralAtlas-v{version}-full.apk`
2. `MineralAtlas-v{version}-full.apk.sha256`

Checklist:
1. Merge the verified release PR into `main` (confirming GitHub Actions CI `debug` and KVM `dictionary-search` pass cleanly).
2. Create and push the annotated Git tag `v{version}` on `main`.
3. Create the official GitHub Release (`draft=false`, `prerelease=false`) attaching only `MineralAtlas-v{version}-full.apk` and `MineralAtlas-v{version}-full.apk.sha256`.
4. Trigger `.github/workflows/docs-website.yml` (`workflow_dispatch` on `main`) so GitHub Pages (`https://roshanravan.github.io/MineralAtlas/`) publishes the updated release links while preserving all illustrated galleries, videos, and YouTube catalog integrations.
5. Re-download the published APK directly from GitHub Releases and verify its SHA-256 checksum, `apksigner` certificate fingerprint, and `AppUpdateEngine` GitHub API match.

---

## 5. Upgrade & Migration Compatibility Matrix

| Installed Version | Application ID | Signing Key | Upgrade Path to `v1.0.1` Full Edition |
| --- | --- | --- | --- |
| `v1.0.0` Full Edition (Build 48/49) | `com.roshanravan.mineralatlas` | Production (`81:57:30:C6:...:8E:71:CE`) | **Direct in-place upgrade** (all user data, favorites, pins, dossiers & plots preserved) |
| `v1.0.0` Standard Edition (Build 48/49) | `com.roshanravan.mineralatlas` | Production (`81:57:30:C6:...:8E:71:CE`) | **Direct in-place upgrade** to Full Edition (same package ID & permanent signing key; unlocks all Full Edition offline assets while preserving existing data) |
| Earlier Debug / Beta Builds (Builds 17–47) | `com.roshanravan.mineralatlas` | Debug / Acceptance key (`2e2dc04c...`) | **Clean install required once:** export Dossiers & Plots JSON via **Settings → Offline Backup**, uninstall beta build, install `MineralAtlas-v1.0.1-full.apk`, then restore JSON backups. *(Preferences, favorites, pins, and calculation histories are not included in JSON dossier/plot backups.)* |

---

## 6. Obtainium Tracking

Users tracking official MineralAtlas releases via Obtainium should configure:
- **Repository URL:** `https://github.com/roshanravan/MineralAtlas`
- **APK Filter Regex:** `MineralAtlas-.*-full\.apk$`
