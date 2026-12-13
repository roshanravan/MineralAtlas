# MineralAtlas — Release Readiness Report (`v1.0.0` Build 46)

## 1. Readiness Gates

| Gate | Requirement | Verification Result |
|---|---|---|
| **Offline Scientific Core & Scoped Optional Networking** | 100% offline scientific core; `INTERNET` & `ACCESS_NETWORK_STATE` strictly scoped to opt-in Update Checker (default OFF) & optional Diamond Pricing; `usesCleartextTraffic="false"`, `allowBackup="false"`, zero dangerous permissions, zero telemetry/ads/payment SDKs | **PASS** (Manifest + `aapt dump permissions` across all 3 APKs) |
| **Edition Isolation** | Standard & Community Beta APKs contain zero `.sqlite` private databases, zero private `cuts/` drawings, zero EPS files | **PASS** (`audit_release_apks.py` across all 3 APKs) |
| **Signing Continuity & Production Keystore Gate** | Build 46 preserves Build 17–45 continuous signing identity (`2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c`) for seamless upgrade testing; **owner-controlled production release keystore required before public distribution** | **PASS (Acceptance) / Owner Decision Required for Public Signing** |
| **MA-001 Inclusion Plotter Overhaul** | Verified Round Brilliant (57% Table, None/Pointed Culet — never Large Culet) & Cushion Brilliant defaults, Dual C+P view, 446 verified pairs, culet/table filters, Full-Screen Preview & Personal Defaults | **PASS** (`V100ReleaseFeaturesTest` + `InclusionPlotterEngineTest`) |
| **MA-002 Precious Metal Market Price References** | Kitco external browser intents, Paste/Copy, shared USD/ozt storage + `/g`, `/dwt`, `/gr`, `/kg` conversions across all 6 price calculators, zero scraping | **PASS** (`V100ReleaseFeaturesTest`) |
| **MA-003 Application Update Checker** | Official GitHub Releases HTTPS check, default Automatic = OFF, SemVer comparison, anti-downgrade, private-asset exclusion, SHA-256 extraction, graceful offline notice | **PASS** (`V100ReleaseFeaturesTest`) |
| **MA-004 Font Customization & Accessibility** | Font scale 85%–150% with 2.0× combined cap, 4 font families, 3 weights, 3 spacings, High Contrast AAA (≥ 7:1) & ink presets, Live Scientific Preview, persisted in Settings | **PASS** (`V100ReleaseFeaturesTest`) |
| **MA-006 Stabilization & CI Reliability** | Birthstone impossible-date validation (rejects Apr 31 / Feb 30, keeps Feb 29 valid), `HPHT` CI dictionary-search IME Back flake fixed, scoped backup wording honest, versionCode 46 / `1.0.0` | **PASS** (`V100ReleaseFeaturesTest` + GitHub Actions CI) |
| **MA-007 UI Source-Citation Decluttering** | Silenced `(i)` bibliographic popups, removed `Chart X · Row Y` / `Source:` / Help `References:` / Mineral profile bibliography clutter from ordinary UI while preserving legal copyright, Apache 2.0, NHMLA specimen credit, Kitco & Rapaport notices | **PASS** (UI audit + code verification) |
| **MA-008 Professional Diamond Price Calculator** | All 8 Appendix A §21 exact `BigDecimal` cases, exact bracket boundaries (0.99 vs 1.00), 19 shapes, Price Matrix (Full/Hundreds), M+/MR/MC Memory, SAF CSV + Modern JSON validation with 100× protection, Android Keystore credential store, zero bundled Rapaport data; live API sync disabled pending live subscriber test | **PASS** (`V100ReleaseFeaturesTest`; live provider verification explicitly deferred to owner subscriber test) |
| **100% Help & Testing Coverage** | `88 / 88` features covered across 22 Help categories (`18` verified Practical Examples); `117` structured manual test cases across 14 categories | **PASS** (`HelpAndTestingRegistryTest` + Python readiness suite) |
| **Static Analysis & Automated Tests** | `66 / 66` Python + `157 / 157` JVM (**223 / 223** passed), `:app:lintDebug` `0` errors | **PASS** |
| **Physical-Device Acceptance Testing** | Real-device sign-off by owner & professional beta testers via In-App Testing Assistant | **Pending Owner / Beta Tester Execution** (honestly reported; never simulated) |

## 2. Governance Hold Points (Enforced)

- Pull Requests remain unmerged Draft PRs awaiting explicit owner review.
- No external release publication (GitHub Releases, Google Play, Telegram auto-post, or public website publish) has occurred.
- Production release keystore has NOT been silently generated; owner decision required before public distribution.
- Private Scientific Edition APK stays strictly local under `.local/releases/v1.0.0-build46/`.
