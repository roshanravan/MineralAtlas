# MineralAtlas

**Mineralogy & Gemology Reference**

Discover. Identify. Understand.

MineralAtlas is the offline-first successor to Pocket Minerals, originally developed around 2009. Farshid Roshanravan, Gemologist, is the creator and leads scientific direction.

v0.5.0 adds the Gemology Foundation workspace, offline cross-search, scoped reference evidence and provenance. [Release candidate notes](docs/RELEASE_0.5.0.md) [Scientific toolkit](docs/TOOLKIT.md) · [Weight estimator and sources](docs/WEIGHT_ESTIMATOR.md) Android 8.0 (API 26) or later is supported by the build configuration.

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
- [Development status](STATUS.md)
- [Roadmap](ROADMAP.md)
- [Contributing](CONTRIBUTING.md)
- [Privacy](PRIVACY.md)
- [Software license](LICENSE), [data licensing](DATA_LICENSE.md) and [attributions](ATTRIBUTIONS.md)
