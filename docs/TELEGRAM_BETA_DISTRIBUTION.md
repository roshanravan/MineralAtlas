# MineralAtlas — Telegram Community Beta Distribution Guide

This guide documents the secure, offline-first Community Beta distribution workflow for MineralAtlas using **Telegram** (`tools/release/prepare_release_package.py` & `tools/release/telegram_publish.py`).

---

## 1. Strict Edition & Redistribution Policy

| Edition | Eligible for Telegram Community Beta? | Contents |
| --- | --- | --- |
| **Community Beta Edition** (`*-community-beta-debug.apk`) | **YES** *(redistribution-cleared for invited professional testers)* | Full MineralAtlas software, Universal Tool Finder, Fancy Color Diamond Lab (public core), Pearl Lab (public core), 38-gem Calibrated Size & Weight factual catalog, independently authored dictionary fundamentals, Beta Feedback UI — **`0` restricted private assets, `0` network permissions, `0` telemetry**. |
| **Standard Edition** (`*-debug.apk`) | **YES** *(same clean asset profile as Community Beta)* | Identical redistribution-cleared asset footprint (`4` public assets only). |
| **Private Scientific Edition** (`*-private-debug.apk`) | **NEVER** *(HARD-BLOCKED by Gradle & release scripts)* | Contains restricted local scientific databases (`science.sqlite`, `diamonds.sqlite`, `pearls.sqlite`), museum specimen photos, and 2,297-drawing cut archive. Must remain strictly internal to the project owner. |

---

## 2. Manual Telegram Community Distribution Workflow (Single Community + Releases Topic)

The project owner maintains a **single MineralAtlas Telegram community with a dedicated Releases topic** and uploads approved Community Beta APKs manually (no Telegram bot, bot token, or automated publisher is required).

1. Run `tools/release/prepare_release_package.py` to generate `.local/releases/v<ver>-build<code>/` with strict redistribution-clearance verification (`0` private assets, `0` EPS files, `0` network permissions).
2. Manually upload ONLY the audited APK from `.local/releases/v<ver>-build<code>/community-beta-cleared/` alongside the pre-formatted text in `telegram_announcement.md` into the **Releases** topic.
3. Once the owner provides the community invitation link, set `ProjectContactConfig.telegramChannelUrl` in `CreatorPortfolio.kt` so testers can tap to join from **Settings → Beta Testing & Feedback** (external Android intent on explicit tap only — zero `INTERNET` permission).

*(Optional legacy CLI `tools/release/telegram_publish.py` remains available in dry-run safe mode if automated uploads are ever requested in the future, but is not required.)*

---

## 3. Preparing & Publishing a Release Package

### Step 1 — Assemble & Audit Local Release Package (Safe, Offline)
```powershell
python tools\release\prepare_release_package.py `
  --out-dir .local\releases\v0.7.2-build27 `
  --version-name 0.7.2 `
  --version-code 27 `
  --private-apk .local\artifacts\mineralatlas-0.7.2-build27-universal-finder-private-debug.apk `
  --standard-apk .local\artifacts\mineralatlas-0.7.2-build27-universal-finder-debug.apk `
  --community-apk .local\artifacts\mineralatlas-0.7.2-build27-community-beta-debug.apk `
  --android-home .local\android-sdk
```
Produces:
- `.local/releases/v0.7.2-build27/internal-owner-only/` (Private APK — never uploaded)
- `.local/releases/v0.7.2-build27/community-beta-cleared/` (Redistribution-cleared APKs)
- `SHA256SUMS.txt`, `RELEASE_MANIFEST.json`, `asset_isolation_report.json`, and `telegram_announcement.md`

### Step 2 — Dry-Run Verification (Default Safe Mode)
```powershell
python tools\release\telegram_publish.py `
  --apk .local\releases\v0.7.2-build27\community-beta-cleared\mineralatlas-0.7.2-build27-community-beta-debug.apk `
  --announcement .local\releases\v0.7.2-build27\telegram_announcement.md `
  --android-home .local\android-sdk
```

### Step 3 — Owner-Authorized Live Upload (Only After Explicit Owner Approval)
Add `--confirm-publish` with `MINERALATLAS_TELEGRAM_BOT_TOKEN` and `MINERALATLAS_TELEGRAM_CHAT_ID` set. The publisher automatically re-runs the full ZIP/asset/permission audit before sending and **hard-aborts** if any private file, unknown asset, `.eps`, or network permission is detected.
