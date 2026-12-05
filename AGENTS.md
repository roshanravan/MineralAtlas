# MineralAtlas development

Implement the current milestone in ROADMAP.md and record verified results in STATUS.md. MineralAtlas is credited to Farshid Roshanravan, Creator and Scientific Direction (Gemologist).

Use the incremental schedule in [ROADMAP.md](ROADMAP.md). Treat PR #9 at commit `2cff43b` as the Gemology Foundation preview. Continue through internal verification for each complete milestone candidate. Creator acceptance of the v0.5.0 candidate gates later release work. Use the approved core and deferred scope in [the Gemology roadmap](docs/GEMOLOGY_ROADMAP.md). Keep unapproved experimental routes out of production navigation. The v0.5.0 acceptance gate centers on the searchable, private GIA Charts A and B Gem Property Atlas. Merges and public releases require explicit creator approval.

Keep the GitHub repository private. Work on develop, preserve Git history and use a pull request for review. Inspect staged paths before committing. Keep all legacy inputs, derived scientific data, photographs, local configuration and credentials out of Git. Preserve original files and work with read-only inputs. Use synthetic fixtures in tests and CI. Use a dedicated signing key if release signing is authorized.

When a prerequisite pull request is still under review, stack the follow-up branch on its verified head. Preserve its history and review state until a merge is explicitly approved.

Keep the application offline-first and separate reference data from future user data. Preserve raw values and provenance, validate relationships, flag ambiguous scientific values and require licensing review before redistribution. Run tests, lint and debug builds where available and document their actual outcomes.

Maintain the MineralAtlas crystal-cluster identity across standard and private builds. Use the emerald and teal facets on graphite for adaptive, round and legacy launchers, the branded splash and the recent-apps task icon. Retain a monochrome themed launcher layer and a white silhouette notification drawable. Keep editable vectors under `app/src/main/res/drawable/` and regenerate the density-specific launcher PNGs with `tools/brand/render_launcher.py`. Verify manifest declarations, APK resources and launcher, splash and recent-apps appearance on a physical Android device before marking a branding change complete.

Use emerald and teal for selected controls when dynamic colors are off, preserve black AMOLED surfaces, and keep touch targets accessible when adjusting spacing. Use the crystal cluster for missing photographs. Keep name and variety search matches distinct from contextual matches and share explanations across list and grid layouts. Document proposed field and nomenclature corrections with sources in [Scientific presentation review](docs/SCIENTIFIC_REVIEW.md).
