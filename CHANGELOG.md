# Changelog

## 0.1.0

- Established the read-only legacy audit and versioned scientific SQLite migration.
- Added an Android Material 3 shell with five destinations and system theme support.
- Added private offline search and WebP thumbnails.
- Added synthetic migration tests, a search query unit test and a CI workflow for tests, lint and debug artifacts.
- Added accessible thumbnail descriptions and explicit backup exclusions for Android 8–11. Lint reports zero errors and seven dependency update advisories.
- Reconciled all 34 missing photo references with mineral names in a private local report. Recovered a partial review image from one of nine damaged JPEGs and verified the original file hashes.
- Verified offline startup, all five destinations, and light and dark themes on an API 36 emulator for both debug variants. The private variant also passed database loading, prefix search and thumbnail rendering checks.
