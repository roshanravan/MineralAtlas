# MineralAtlas — Physical-Device Testing Guide

**Version:** `v1.0.0-rc2` (Build 43) · **Audience:** Project Owner, Gemologists, Jewelers, Mineralogists, Appraisers & Beta Testers

## 1. Honest Verification Boundary

MineralAtlas executes four automated verification layers before packaging APKs (Python dataset/integrity tests, Android JVM unit tests, Android Lint, and GitHub Actions Cloud KVM API 35 emulator UI smoke tests). **However, real physical Android devices remain essential** to validate:
- Real touch ergonomics, pinch-to-zoom smoothness (Knowledge Maps, Inclusion Plotter, Jewelry Anatomy), and one-handed reachability.
- Portrait 6-tab `NavigationBar` legibility across real phone screen densities (`360–430 dp`) and OS font scaling (`130%–150%`), plus landscape/tablet `NavigationRail` (`≥ 600 dp`).
- External Android Share sheets and native viewers for exported **PNG, SVG, PDF, CSV, TXT, and JSON** files.
- Complete **Airplane Mode** bench reliability and AMOLED Dark legibility near microscopes.

## 2. Three APK Editions & Distribution Guardrails

| Edition | APK File (`.local/releases/v1.0.0-rc2-build43/`) | External Sharing Allowed? | Notes |
|---|---|---|---|
| **Standard Edition** | `MineralAtlas-v1.0.0-rc2-build43-standard.apk` | Yes (Public baseline) | 100% public verified datasets, zero private archives |
| **Community Beta Edition** | `MineralAtlas-v1.0.0-rc2-build43-community-beta.apk` | **Yes (Beta Testers & Telegram Releases)** | Redistribution-cleared; prominent Beta Feedback & Testing Assistant |
| **Private Scientific Edition** | `MineralAtlas-v1.0.0-rc2-build43-private-scientific.apk` | **NEVER (Owner Local Device Only)** | Adds GIA Charts A & B, 14 SQLite DBs & 2,297 vector diamond cut drawings |

All three APKs share package `com.roshanravan.mineralatlas` and continuous signing certificate `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` for in-place upgrade over Build 42 without losing saved local dossiers or plots.

## 3. Using the Built-In Testing Assistant

1. Open **Settings → In-App Testing Assistant** (or **About → Community & Feedback → Testing Assistant**).
2. Start with the **P0 Critical** filter or **New/Mod B43** filter to focus on highest-impact paths first.
3. Expand any test case to read its Objective, Sample Values, Steps, Expected Result, Scientific Basis, and Pass Criteria.
4. Tap **Open Tool** to jump straight to the live screen, perform the check, return with Back, and record **Pass**, **Fail**, **Partially Working**, or **Not Applicable** with optional observed notes and a local screenshot attachment.
5. **Regression Retesting:** When a future build modifies a feature after you tested it on an earlier build, the Testing Assistant automatically flags **Retest Needed** so you know exactly which cases to re-verify.
6. **Exporting Results Offline:**
   - Optionally check **Include build & device model** (explicit opt-in consent).
   - Tap **Export TXT**, **Export CSV**, **Export JSON**, or **Export PDF** to share cleanly via Android Share.
   - Or tap **Copy Issue Report** on any single failed test to paste straight into email (`roshanravan@gmail.com`) or the Telegram community ([https://roshanravan.url.lol/mineralatlas](https://roshanravan.url.lol/mineralatlas)).
   - **Privacy Guarantee:** Testing exports NEVER include Examination Workbench dossiers, client notes, or Saved Inclusion Plots.

## 4. Recommended 15-Minute Smoke Pass Before Full 105-Case Sign-Off

1. **Airplane Mode Check (`TC-INST-06`):** Enable Airplane Mode; verify workspaces, calculators, Knowledge Maps, and Help Center work with zero errors.
2. **6-Tab Portrait & Landscape Check (`TC-NAV-01`, `TC-NAV-02`):** Verify all 6 tab labels are readable in portrait and switch to `NavigationRail` in landscape.
3. **Toolbar `?` Non-Destructive Check (`TC-NAV-06`):** Enter `8.0 × 6.0 × 3.8` in Weight Estimator, tap `?`, inspect formulas & example, close, and confirm typed inputs remain intact.
4. **Knowledge Maps Visual Graph (`TC-DES-07`):** Open *Jewelry History Timeline* and verify centered auto-fit, crisp pills, pinch-zoom, and Reset View.
5. **Plotter & Workbench PDF/JSON Round-Trip (`TC-PLT-07`, `TC-WBK-06`, `TC-UX-01`):** Export a Plot PDF, a Workbench PDF, and perform a JSON Backup → Restore cycle in Settings.
6. **Official Links & Ko-fi Check (`TC-UX-03`, `TC-UX-04`, `TC-UX-05`):** Verify Telegram (`roshanravan.url.lol/mineralatlas`), Ko-fi (`ko-fi.com/roshanravan`), GitHub (`github.com/roshanravan`), email (`roshanravan@gmail.com`), and that the private MineralAtlas repo link stays hidden.
