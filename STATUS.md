# Development status

Current milestone and app version are v0.1.0. The scientific schema and dataset revision are 1.

## Implemented

- Read-only audit of six legacy SQLite tables, reference text reconciliation and strict JPEG verification.
- Versioned scientific database, FTS4 search, indexed numeric ranges, raw record retention and private thumbnail generation.
- Android Kotlin and Material 3 foundation with system dark and light themes, five destinations and an About screen.
- Optional offline search and thumbnails in a private local build.
- CI workflow for synthetic migration tests, Android unit tests, lint and an asset-free APK.

## Verification

- Four Python migration tests passed. They cover reproducibility, duplicate keys, formula formatting, raw values, invalid ranges, broken foreign keys, search and photo reconciliation.
- The private migration passed SQLite integrity and foreign-key checks. The database and FTS index each contain 4,144 mineral rows. The photo audit found 34 missing links and nine decode failures. It produced 1,633 private WebP thumbnails.
- Both debug APK variants compiled using JDK 17, Gradle 8.13 and API 36 with a minimum SDK of 26. Archive inspection confirmed that the private variant contains the validated database and 1,633 thumbnails, and the standard variant has no scientific database or thumbnails. Both APKs are saved locally under `.local/artifacts/`.
- One JVM unit test passed. Android debug lint reported zero errors and eight warnings. No Android device or emulator was attached for startup and navigation verification.
- The Access cross-check is pending a suitable extractor. The unresolved source values and photograph failures are recorded in the audit. Profiles, identification, professional gemology, tools and personal records are tracked in the roadmap.
- Device startup, navigation and offline rendering remain unverified because no Android device or emulator was attached.

## Open work

Resolve the scientific exceptions in the private report and verify museum photograph rights before distributing content. Compare the Access MDB if an extraction driver becomes available. Build mineral profiles and galleries, add dataset content version display, and validate the app on an API 26 device and a current Android device. Later milestones in [ROADMAP.md](ROADMAP.md) cover identification, professional gemology, tools and personal data.
