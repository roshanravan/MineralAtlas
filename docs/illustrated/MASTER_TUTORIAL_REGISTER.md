# Master Tutorial Register

The [machine-readable register](MASTER_TUTORIAL_REGISTER.json) tracks current v1.7.0 Build 59 registered destinations, all 60 calculator modes, historical tutorial and screenshot identities, compatibility, cross-links and pending work. The source baseline is the verified official release and main at `01ef99ef33fb621c98e1a0ac026701c81387f545`. Original recordings retain their Build 45 provenance.

## Maintenance workflow

1. Identify the official release tag, build number and commit. Review the release notes, registry, navigation, Help, and changed calculation modules.
2. Run `python -B docs/illustrated/check_tutorial_register.py` from the repository root. Record newly registered, removed or changed destinations and missing evidence identifiers. The check is read-only. Source parsing detects registry text drift; it does not validate scientific behavior.
3. Reconcile only changed records in the [feature catalog](feature-coverage.json) and register. Preserve existing recording and screenshot IDs and their original build, URLs and evidence. Assign explicit compatibility and production actions. The 60 calculator modes are a separate inventory.
4. Independently verify scientific results, review public-safe demo data and capture actual released application workflows. Store private research, full recordings and unpublished production files locally. Update the screenshot manifest only after public-safety and visual review.
5. Build and test the website bundle locally. Compare counts and verify documentation anchors, links, poster assets and responsive behavior. Publish documentation with approval through the existing Pages workflow.
6. Obtain owner approval for new video publication. Record actual YouTube IDs and publication status only after verified successful processing. Preserve previous video links and publication history.

## Stage 2 checkpoint

The catalog synchronizes 100 registered features. Historical coverage includes 94 public videos and 246 gallery screenshots. The 13 additions and three modified descriptions are reflected in the register. Current-device validation is pending. Replacement videos 23, 26, 40 and 42 are approved for local production, without upload approval. Video 17 has scientifically correct directional captions; the current calculator UI's grouping requires clarification, documented in the formula reference. No new replacement has been published.
