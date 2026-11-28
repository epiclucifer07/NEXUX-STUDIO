# Developer Guide

## Tech Stack
- **Language:** Kotlin (`2.4.21`)
- **UI:** Jetpack Compose + Material Design 3 (`Compose BOM 2024.09.00`)
- **Persistence:** Room (`2.7.0` with KSP `2.3.5`) + Jetpack DataStore Preferences (`1.1.7`)
- **Media & Image Loading:** Coil (`2.7.0`) + Android SDK media/PDF APIs (`PdfRenderer`, `PdfDocument`, `MediaPlayer`, `AudioRecord`, `MediaExtractor`, `MediaMuxer`)
- **Build Configuration:** Gradle `9.3.1`, AGP `9.1.1`, Version Catalog (`gradle/libs.versions.toml`)

## Running Verification Locally
```bash
# Run fast JVM unit tests
gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.RepositoryAndThemeModelsTest"

# Compile Kotlin & assemble APK
gradle assembleDebug

# Run Android Lint checks
gradle :app:lintDebug
```

## Adding a New Workspace Tool
1. Register the tool entry inside `StudioCatalog.TOOLS` in `app/src/main/java/com/example/model/StudioCatalog.kt`.
2. Implement pure-Kotlin or Android-SDK processing logic in `app/src/main/java/com/example/engine/ToolsEngine.kt`.
3. Wire the tool action inside `StudioViewModel` and `CodeConvertToolsScreens.kt`.
4. Add unit test coverage in `app/src/test/java/com/example/`.

## Release Tagging
Push a semantic version tag (`v1.0.1`) to trigger `.github/workflows/release.yml`, which builds the APK, computes `SHA256SUMS.txt`, and publishes a GitHub Release automatically.
