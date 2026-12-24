# Master Tutorial Register

The [machine-readable register](MASTER_TUTORIAL_REGISTER.json) tracks current **v1.8.2 (Build 64)** registered destinations, all 60 calculator modes, historical and current tutorial and screenshot identities, compatibility, cross-links, and pending work. Original tutorial recordings retain their Build 45 provenance, while the official 48-second v1.8.2 App Preview (`qoy-iZByBxg`) and incremental Build 64 captures are verified against the current release.

## Maintenance workflow

1. Identify the official release tag, build number and commit. Review the release notes, registry, navigation, Help, and changed calculation modules.
2. Run `python -B docs/illustrated/check_tutorial_register.py` from the repository root. Record newly registered, removed or changed destinations and missing evidence identifiers. The check is read-only. Source parsing detects registry text drift; it does not validate scientific behavior.
3. Reconcile only changed records in the [feature catalog](feature-coverage.json) and register. Preserve existing recording and screenshot IDs and their original build, URLs and evidence. Assign explicit compatibility and production actions. The 60 calculator modes are a separate inventory.
4. Independently verify scientific results, review public-safe demo data and capture actual released application workflows. Store private research, full recordings and unpublished production files locally. Update the screenshot manifest only after public-safety and visual review.
5. Build and test the website bundle locally. Compare counts and verify documentation anchors, links, poster assets and responsive behavior. Publish documentation with approval through the existing Pages workflow.
6. Obtain owner approval for new video publication. Record actual YouTube IDs and publication status only after verified successful processing. Preserve previous video links and publication history.

## v1.8.2 (Build 64) checkpoint

The catalog synchronizes all **100 registered features**, **60 jewelry calculation modes**, **95 public YouTube videos** (including the official 48-second v1.8.2 App Preview `qoy-iZByBxg`), and **251 gallery screenshots** (224 Build 45 + 22 Build 57 + 5 incremental Build 64 captures). All four features updated since Build 59 (`lab.aml_kyc_companion`, `lab.inclusion_plotter`, `ref.color_lab`, `ref.cut_library`) are reconciled with `UniversalSearchEngine.kt` (`check_tutorial_register.py` passing with zero drift).
