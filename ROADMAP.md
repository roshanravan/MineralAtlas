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
| 0.6.0 | Professional Gemology Core (Closed Beta baseline). Consolidated weight/reverse estimator, Atlas SG enrichment, Diamond Shapes & Cutting Styles with verified table-%, branded startup, creator profile, verified public research portfolio, and Closed Beta readiness. |
| 0.6.1 | Professional Calibrated Gemstone Reference & Interface Refinement (Closed Beta). Comprehensive 3-mode Calibrated Size & Weight (Common Calibrated Sizes, Published Weight References, Compare Gemstones across 38 gemstones / 1,301 records), preserved 2,297 individual diamond drawings with restored Old Mine Cut & 20 historical cutting styles, unobtrusive contextual reference `ⓘ` icons globally, and Identification interface refinement. |
| 0.7.0 | Fancy Color Diamond Laboratory (Closed Beta — preserved recoverable checkpoint, Build 25). Interactive verified 27-hue GIA nomenclature explorer, dominant/modifying color relationships, hue-specific grade boundaries, professional description builder & interpreter (GIA strictly separated from Gemewizard shorthand), side-by-side comparison, causes of color, diamond types (IaA–IIb), origin/treatment screening reference, commercial terminology, interactive published G&G research statistics (Blue n=462, Pink n=1,490/972, Yellow n=24,668/17,152/10,399, Chameleon n=39, Decade Blue/Pink), and 22 historic/notable colored diamond profiles. |
| 0.7.1 | Pearl Laboratory (Closed Beta — active authorized milestone, Build 26). Interactive GIA 7 Value Factors examiner (Individual/Pair/Parcel/Strand, Classic 2011 + GIA Summer 2025 5-Tier Nacre preserved side by side, `Unknown`/`Not examined`/`Not applicable`, offline saved records), Pearl Color Laboratory (19-hue wheel + 3 Neutrals + 3 Near-Neutrals + layered Bodycolor/Overtone/Orient orb), Pearl Shapes & Measurements (7 GIA shapes + 6 documented modifiers/forms + diagrams), 15 searchable mollusk species, Pearl Identification & Treatments (X-radiography, micro-CT, SSEF phase-contrast/darkfield, CIBJO 2020/2021 disclosure), side-by-side Pearl Quality Comparison (zero composite numeric score), shape-specific Pearl Weight Estimator (g/ct/grains/momme/kan, forward & reverse), uniform & graduated Professional Strand Calculator with graphical preview, structured Description Builder, and Dictionary-integrated Pearl Encyclopedia. |
| 0.7.2 | Laboratory Integration and Scientific Refinement. Cross-laboratory search, saved examination notebooks, dictionary/profile cross-links, and physical-device feedback refinements across Fancy Color Diamond & Pearl Laboratories. |

The creator reported 28 passing Build 14 checks, zero failures and five untested checks. The creator authorized v0.5.1 Advanced Identification while the remaining dictionary coverage review stays open. The creator verified the Build 15 Corundum result and authorized delivery of the combined v0.5.2–v0.5.4 milestone as v0.5.4 Build 16. Development of v0.6.0 completed on `ag/professional-core-v060` (Draft PR #22), v0.6.1 Build 24 is preserved as a recoverable checkpoint on `ag/calibrated-reference-v061` (Draft PR #23), v0.7.0 Build 25 is preserved as a recoverable checkpoint on `ag/fancy-diamond-lab-v070` (Draft PR #24), and v0.7.1 Build 26 continues on stacked branch `ag/pearl-lab-v071` (Closed Beta). Merges, public release, and post-v0.7.1 milestones require explicit owner approval.

See the [approved core and rescheduled deferred schedule](docs/GEMOLOGY_ROADMAP.md), [Laboratories Architecture](docs/LABORATORIES_ARCHITECTURE.md), [calibrated gemstone research report](docs/CALIBRATED_GEMSTONE_RESEARCH.md), [source integration report](docs/GEM_PROPERTY_ATLAS.md), [v0.7.1 release notes](docs/RELEASE_0.7.1.md), [v0.7.0 release notes](docs/RELEASE_0.7.0.md), and [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md).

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
