# MineralAtlas `v1.0.0-rc2` (Build 43) — Release Notes

**Release Date:** 2026-12-07 · **Package:** `com.roshanravan.mineralatlas` · **Min Android:** API 26 (Android 8.0+) · **Target SDK:** 36

## Highlights

### 1. Dedicated Jewelry Workspace & 6-Workspace Adaptive Navigation
- Added **Jewelry** as the 6th top-level workspace (`Discover`, `Explore`, `Identify`, `Gemology`, `Jewelry`, `Tools`) with a bespoke geometric ring glyph (`ScienceGlyph.Ring`).
- Responsive layout automatically renders a compact single-line 6-tab `NavigationBar` in portrait and transitions to a left-hand `NavigationRail` on landscape/tablet screens (`screenWidthDp >= 600`).
- Organized `JewelryWorkspaceHome` into 6 professional categories (*Precious Metals & Metallurgy*, *Professional Jeweler's Calculators*, *Jewelry Design & Construction*, *Manufacturing & Surface Treatments*, *Jewelry History & Education*, *Professional Jewelry Examination*) with independent `PinSurface.Jewelry` pinning and **zero duplicated engines or databases**.

### 2. 100% Tool-Specific Offline Help System & Guided Experience
- **Centralized KMP-ready `HelpRegistry.kt`:** 94 tailored offline help guides covering **100% (`83 / 83`)** of `FeatureRegistry` IDs, all 6 workspaces, all **22 Help Center categories**, and **15 independently verified Practical Examples** (with safe `[DEMO EXAMPLE]` copy/launch confirmations).
- **Consistent Toolbar `?` Contextual Help:** Available on every workspace and tool screen—even when Guided Assistance is off—opening as a non-destructive overlay dialog without losing active tool inputs.
- **5-Step First-Launch Onboarding:** Interactive, upgrade-safe walkthrough with immediate `Skip` on Slide 1, `Back`/`Next`/`Get Started`, progress bar, 2009 Pocket Minerals heritage, creator portrait, 6 workspaces, and Telegram community link.
- **Unified Search Integration:** Natural-language `"How do I ...?"` help search integrated directly inside `Universal Tool Finder` (not a competing search box).
- **Help & Guidance Settings:** Default-ON toggles (`Guided Assistance`, `Contextual Tips`, `Practical Examples`, `What's New`), `Replay Intro`, `What's New`, `Help Center & Guide`, and non-destructive `Reset Hints` (zero user data touched).

### 3. Official Links, Community & Tasteful Voluntary Creator Support
- Centralized in `ProjectContactConfig`: Official Telegram Community (`https://roshanravan.url.lol/mineralatlas`), GitHub profile (`https://github.com/roshanravan`), direct email (`roshanravan@gmail.com`), private repository visibility guardrail (`isRepositoryPublic = false`), and optional voluntary **Buy Me a Coffee** (`https://ko-fi.com/roshanravan` + `.github/FUNDING.yml`).
- Reorganized `AboutHub` into 6 clear sections preserving creator portrait, bio, affiliations, splash, and zero ads/pop-ups/paywalls.

### 4. Comprehensive Testing Infrastructure & In-App Testing Assistant
- **Centralized KMP-ready `TestingRegistry.kt`:** **105 structured manual test cases** across **14 testing categories** with verified expected results, scientific basis, pass criteria, priority (`P0`/`P1`/`P2`), and automatic build-aware regression re-testing flags.
- **`TestingAssistantScreen.kt`, `TestingAssistantStore.kt` & `TestingAssistantExporter.kt`:** Direct `"Open Tool"` launch, local Pass/Fail/Partial/N/A persistence, optional local screenshot attachments, explicit opt-in device-info consent, single-issue copy, and offline **TXT, CSV, JSON, and multi-page PDF** export via `FileProvider` (strictly isolated from private dossiers/plots).

### 5. Scientific Library Continuity (Batch 3)
- Executed incremental read-only Batch 3 (`+260` documents analyzed → `664` full-content analyzed, `2,602` content-accessible, `2,554` relevant extracted, `2,037` validated/integrated across `29,704` unique indexed items).

## Audited APK Artifacts (`.local/releases/v1.0.0-rc2-build43/`)
- `MineralAtlas-v1.0.0-rc2-build43-standard.apk` — `15,639,805 B` (`14.92 MB`) · SHA-256 `0f87d4806dfcd5a5c668360242d6a1d6b1575d82c978097fb3728c7c83039cca` · `NetPerm=0` · `EPS=0` · `Priv=False`
- `MineralAtlas-v1.0.0-rc2-build43-community-beta.apk` — `15,639,805 B` (`14.92 MB`) · SHA-256 `2d6c94053ac6b25eeb6bf3dbd80eaa8b73f4198b9dba3d39314741e5b151be20` · `NetPerm=0` · `EPS=0` · `Priv=False`
- `MineralAtlas-v1.0.0-rc2-build43-private-scientific.apk` — `186,823,863 B` (`178.17 MB`) · SHA-256 `f51d8deb28c2dde71ad9a98dfdf18807f154e2fd97116df53fa03ec70f1040bc` · `NetPerm=0` · `EPS=0` · `Priv=True` *(Owner local only — never redistribute)*
- **Continuous Signing Certificate SHA-256:** `2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c` (`apksigner verify` PASS)
- **Automated Verification:** `63 / 63` Python + `143 / 143` JVM (**206 / 206** passed), `:app:lintDebug` (`0` errors).
