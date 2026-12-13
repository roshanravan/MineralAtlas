# MineralAtlas — Offline Guided Experience & Contextual Help Architecture

**Version:** `v1.0.0-rc2` (Build 43) · **Status:** Implemented & Verified (100% Feature Coverage)

## 1. Design Philosophy

MineralAtlas serves both seasoned gemologists/bench jewelers and students. Its help architecture delivers **concise everyday usability up front** while keeping **exact formulas, assumptions, scientific limitations, and references** one tap away—100% offline, with zero web views, zero pop-up spam, and zero risk of overwriting user data.

## 2. Core Components

| Component | Source File | KMP-Ready? | Responsibility |
|---|---|---|---|
| **Central Help Registry** | `HelpRegistry.kt` | Yes (0 Android imports) | 22 `HelpCategory` groups, 1-to-1 `FeatureHelpEntry` records for all 83 `FeatureRegistry` IDs + 6 workspaces + 5 general guides (94 total entries), 15 independently verified `PracticalExample` records, offline `WhatsNewRelease` history, `HelpSearchEngine`, and `HelpCoverageAuditor`. |
| **Help & Onboarding UI** | `HelpAndGuidanceScreens.kt` | Android Compose | `FirstLaunchOnboardingScreen` (5 steps), `ContextualHelpDialog`, `FirstUseHintBanner`, `WhatsNewDialog`, `HelpCenterScreen`, `HelpAndGuidanceSettingsSection`. |
| **Unified Search Integration** | `UniversalSearchScreen.kt` | Android Compose | Embeds `HelpSearchEngine` directly into `Universal Tool Finder` (including `"Help & Guides"` filter chip and natural-language `"How do I ...?"` matching) — **not** a competing search engine. |
| **Toolbar Help Wiring** | `MainActivity.kt` | Android Compose | Persistent `?` Contextual Help button in `TopAppBar` across every workspace and tool screen (always available even when Guided Assistance is off). |

## 3. Non-Destructive Safety Guarantees

1. **Zero Input Loss:** Tapping `?` in any toolbar opens `ContextualHelpDialog` as an overlay dialog directly above the current tool without navigating away or clearing active text fields/sliders.
2. **Safe Practical Examples:** All 15 verified Practical Examples are clearly flagged `[DEMO EXAMPLE]` (`isDemoRecord = true`). Loading an example displays an explicit confirmation dialog, copies sample inputs to the clipboard, and navigates to the tool without auto-saving or overwriting any live dossiers, plots, or saved history.
3. **Non-Destructive Reset:** `Settings → Help & Guidance → Reset Hints` clears **only** `AtlasPreferences.seenFeatureHints`. Favorites, pins, search history, Examination Workbench dossiers, Saved Inclusion Plots, and Testing Assistant records are never touched.
4. **Upgrade-Safe Onboarding & What's New:** Fresh installs show the 5-step onboarding (with an immediately accessible `Skip` button on Slide 1) and record `lastWhatsNewVersionCode = BuildConfig.VERSION_CODE` upon completion so `What's New` does **not** interrupt fresh installs immediately after onboarding. Genuine upgrades (`lastWhatsNewVersionCode > 0 && lastWhatsNewVersionCode < VERSION_CODE`) display `WhatsNewDialog` once and allow manual replay anytime.

## 4. Automated Verification

`HelpAndTestingRegistryTest.kt` runs on every build and CI run to enforce:
- `HelpCoverageAuditor.audit().missingFeatureIds == emptyList()` (100% coverage of `FeatureRegistry.allFeatures`).
- All 22 `HelpCategory` buckets populated and all 38 `Toolkit` enum destinations mapped to non-generic entries.
- Independent numeric recalculation of core Practical Examples against live scientific formulas (`EstimatorCut`, `hydrostaticGravity`, `birefringence`, `asin`, pearl strand math, precious metal melt/dilution/wax-to-metal math).
- Natural-language `"How do I ...?"` query accuracy in `HelpSearchEngine`.
