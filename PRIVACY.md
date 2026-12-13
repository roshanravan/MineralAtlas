# Privacy

MineralAtlas is designed with an **offline-first scientific core**. All mineral & gemstone databases, diagnostic identification engines, calculators, dictionaries, artwork, inclusion plotting, knowledge maps, and examination records operate 100% locally on your device without any internet connection, account, advertising, telemetry, or analytics.

## Strictly Scoped Optional Networking

MineralAtlas declares only `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` (with `android:usesCleartextTraffic="false"` enforcing HTTPS-only connections) for two strictly optional, user-controlled features:

1. **Application Update Checker (Settings → Application Updates):** Checks official GitHub Releases metadata only when you manually tap *Check for Updates Now* or explicitly opt into a periodic check schedule (default: **Off**). Never auto-downloads or silently installs APKs, and never exposes private edition assets publicly.
2. **Authorized Diamond Price List Access (Optional):** Supports local offline CSV import via Android Storage Access Framework (SAF) and optional authorized subscriber pricing modes. Manual Pricing and Fictional Demo fixtures operate 100% offline.

When these optional features are not used, MineralAtlas performs zero background network communication.

## Local-Only User Data

- Favorites, recently viewed minerals, search history, dictionary bookmarks, weight history, identification sessions, saved inclusion plots, examination dossiers, calculation histories, manual metal price references, typography preferences, and testing records stay strictly local in private app storage.
- `android:allowBackup="false"` disables automatic cloud backup and device transfer of app data.
- Voluntary local JSON backup/restore in Settings exports only Examination Workbench Dossiers and Saved Inclusion Plots via Android `FileProvider` / `OpenDocument` so you control where files are saved.
- Links to external websites (official GitHub, Telegram community, Kitco precious metal price pages, and voluntary Ko-fi creator support) open your device's external browser only when you explicitly tap them.
