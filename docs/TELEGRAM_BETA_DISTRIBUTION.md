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

## 2. One-Time Owner Setup (When Ready to Activate Live Telegram Distribution)

1. Create a private Telegram channel or invite-only group (e.g., **MineralAtlas Professional Beta**).
2. Create a dedicated release bot via `@BotFather` (`/newbot`) and add it as an administrator with permission to post messages and documents in the Beta channel.
3. **Never commit credentials or paste tokens into repository files or app code.** Store them only as local session environment variables:
   ```powershell
   $env:MINERALATLAS_TELEGRAM_BOT_TOKEN = "<bot-token>"
   $env:MINERALATLAS_TELEGRAM_CHAT_ID = "<channel-id-or-@channel>"
   ```
4. *(Optional)* When ready to show a one-tap join button inside **Settings → Beta Testing & Feedback**, set `ProjectContactConfig.telegramChannelUrl` in `CreatorPortfolio.kt` to your public/invite channel URL (this opens an external Android `ACTION_VIEW` intent only on explicit tap — zero `INTERNET` permission required).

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
