# MineralAtlas

**Mineralogy · Gemology · Science**

*Bridging gemological science, professional experience and technological innovation.*

MineralAtlas is an independent, offline-first scientific reference and professional gemological toolkit for Android (API 26+). Founded and created by **Farshid Roshanravan** (Owner of Rayan Gems Inc., New York, USA), MineralAtlas is the modern evolution of **Pocket Minerals** (*Established 2009 · Reimagined 2026*).

- **Current Status:** `v0.6.1` Professional Calibrated Gemstone Reference & Interface Refinement (**Closed Beta** — private development)
- **Key Documentation:** [v0.6.1 Release Notes](docs/RELEASE_0.6.1.md) · [Calibrated Research Report](docs/CALIBRATED_GEMSTONE_RESEARCH.md) · [Closed Beta Testing Guide](docs/CLOSED_BETA_TESTING_GUIDE.md) · [Scientific Toolkit](docs/TOOLKIT.md) · [Weight Estimator & Sources](docs/WEIGHT_ESTIMATOR.md) · [Diamond Cut Graphics](docs/CUT_GRAPHICS_MANIFEST.md)

## Build and test

Use JDK 17, Android SDK Platform 36, Build Tools 35.0.0 and the Gradle wrapper. Set `ANDROID_HOME` to your SDK directory or use Android Studio's local SDK configuration.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
python -m pip install -r tools/science/requirements.txt
python -m unittest discover -s tools/science -v
python tools/science/build_foundation.py
```

On Linux and macOS use `./gradlew`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. CI follows this asset-free build path and exercises the pipeline against synthetic records and images.

## Private local build

Use Python 3.13 and the pinned Pillow dependency. The audited workspace has the legacy input files at the project root and JPEGs under `MINdata/`. Adjust the input paths if your copies are under `legacy/`. Use a fresh ignored directory below `.local/` for each import. Keep the report outside the asset directory.

```powershell
New-Item -ItemType Directory -Force .local/artifacts
.\gradlew.bat assembleDebug
Copy-Item app/build/outputs/apk/debug/app-debug.apk .local/artifacts/mineralatlas-0.5.0-debug.apk
python tools/science/pipeline.py minerals.sqlite --photos MINdata --text . --output .local/private-v02/science.sqlite --report .local/audit-v02.json
python tools/science/private_photos.py .local/private-v02 MINdata --include-originals
.\gradlew.bat '-PprivateAssets=.local/private-v02' assembleDebug
Copy-Item app/build/outputs/apk/debug/app-debug.apk .local/artifacts/mineralatlas-0.5.0-private-debug.apk
.\gradlew.bat assembleDebug
```

The private APK embeds the migrated database, thumbnails and readable original-resolution photographs. Keep that APK local. The optional Gradle property includes the data in the debug variant only.

- [Database architecture](docs/ARCHITECTURE.md)
- [Legacy data audit](docs/DATABASE_AUDIT.md)
- [Scientific presentation review](docs/SCIENTIFIC_REVIEW.md)
- [Identification methodology and acceptance checklist](docs/IDENTIFICATION.md)
- [Closed Beta testing guide](docs/CLOSED_BETA_TESTING_GUIDE.md)
- [Cooperative agent handoff](docs/AGENT_HANDOFF.md)
- [Development status](STATUS.md)
- [Roadmap](ROADMAP.md)
- [Contributing](CONTRIBUTING.md)
- [Privacy](PRIVACY.md)
- [Software license](LICENSE), [data licensing](DATA_LICENSE.md) and [attributions](ATTRIBUTIONS.md)
