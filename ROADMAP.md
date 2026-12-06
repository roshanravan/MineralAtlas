# Roadmap

| Version | Milestone |
| --- | --- |
| 0.1.0 | Legacy audit, validated migration, Android foundation and debug builds. Verified in CI, emulator and creator physical-device tests. |
| 0.2.0 | Offline encyclopedia, searchable profiles, galleries, favorites, themes and permanent Android branding. Creator reported 24 passing physical-device tests. |
| 0.2.1 | UI refinement and scientific presentation. Creator approved after 30 passing physical-device checks. |
| 0.3.0 | Advanced filters and explainable property-based identification |
| 0.3.1 | Refined evidence ranking, scientific provenance and identification UI. Creator physical-device acceptance passed. |
| 0.4.0 | Offline gemological calculators, mineral comparison, and interactive scientific references |
| 0.4.1 | Professional gemstone weight estimation, sourced SG registry, original diagrams and local history |
| 0.5.0 | Gemology Foundation. Searchable GIA Charts A and B, numerical and categorical filters, attribution, identification handoff and production scope cleanup. |
| 0.5.1 | Advanced Identification. Data enrichment, diagnostic matching, tolerances and evidence explanations. |
| 0.5.2 | Professional Weight Laboratory. Gemstone and cabochon estimation, calibrated tables, reverse weight and melee calculation. |
| 0.5.3 | Professional Scientific Tools. Specific gravity, birefringence, critical angle, parcel and international ring size. |
| 0.5.4 | Color and Terminology. Hue, tone and saturation references, original scales and searchable glossary. |
| 0.6.0 | Professional Gemology Core (Closed Beta). Consolidated weight/reverse estimator, Atlas SG enrichment, native-vector Common & Advanced diamond cut library with table-%, compact `Source (i)` attribution, branded startup, creator profile, verified research portfolio, and Closed Beta testing readiness. |

The creator reported 28 passing Build 14 checks, zero failures and five untested checks. The creator authorized v0.5.1 Advanced Identification while the remaining dictionary coverage review stays open. The creator verified the Build 15 Corundum result and authorized delivery of the combined v0.5.2–v0.5.4 milestone as v0.5.4 Build 16. Development of v0.6.0 continues on stacked branch `ag/professional-core-v060` (Closed Beta). Merges, public release, and post-v0.6.0 milestones require explicit owner approval.

See the [approved core and provisional schedule](docs/GEMOLOGY_ROADMAP.md), [source integration report](docs/GEM_PROPERTY_ATLAS.md), [v0.6.0 release notes](docs/RELEASE_0.6.0.md), and [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md).

## Future Cross-Platform Expansion Strategy (Post-v1.0.0 · Planned, Not Currently Available)

MineralAtlas follows an **Android-first** strategy through `v1.0.0` so scientific data models, identification engines, calculators, cut geometry, and offline workflows mature on one platform first. Following stable Android release(s) and explicit project owner approval, long-term cross-platform expansion targets **Kotlin Multiplatform (KMP)** and **Compose Multiplatform (CMP)** to bring MineralAtlas to **iOS / iPadOS** (and optionally **macOS / Windows / Linux** desktop):

| Future Phase | Scope (Planned — Requires Owner Authorization) |
| --- | --- |
| **Phase 1 — Android Stabilization (`v0.6.0` → `v1.0.0`)** | Complete Closed Beta testing, scientific refinement, deferred core/advanced modules, data-licensing clearance, and stable Android `v1.0.0`. |
| **Phase 2 — Core Architecture Modularization** | Separate pure Kotlin scientific logic (`core-science`: calculators, identification scoring, normalization, source attribution, vector geometry, models) from Android platform adapters (`platform-android`). |
| **Phase 3 — Kotlin Multiplatform Shared Core** | Migrate pure domain logic, database schemas, and JSON/SQLite repository abstractions into KMP `commonMain` with cross-platform unit test suites. |
| **Phase 4 — Compose Multiplatform UI Evaluation** | Evaluate sharing Material 3 Compose screens across Android and Apple platforms while preserving native ergonomics, touch/gesture feel, and platform navigation norms. |
| **Phase 5 — Apple Platforms (`iOS` & `iPadOS`)** | Build native Xcode/Swift host shell integrating the KMP shared core, offline SQLite/vector assets, iPad multi-pane layouts, and App Store compliance. |
| **Phase 6 — Optional Desktop (`macOS` / `Windows` / `Linux`)** | Optionally deliver a laboratory/benchtop desktop edition reusing the KMP/CMP codebase for larger monitors and multi-panel comparison workflows. |

*Note: No iOS, Xcode, or desktop targets exist today; no migration branch will be opened until explicitly approved by the project owner.*
