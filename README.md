# NEXUS Studio

**Made by `epiclucifer07`**

NEXUS Studio is a **100% offline** Android creative and productivity suite built with Kotlin and Jetpack Compose. It brings together 16 dedicated workspaces, simultaneous multi-tab file editing, broad local file format compatibility, streamlined media tools, and an optional on-device assistant—with zero internet permission and no cloud dependency.

---

## Direct Android APK Download

[![Download Android APK](https://img.shields.io/badge/Download-Android%20APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/epiclucifer07/<REPO>/releases/latest/download/app-debug.apk)

- **Direct APK Link (GitHub Releases):** [`https://github.com/epiclucifer07/<REPO>/releases/latest/download/app-debug.apk`](https://github.com/epiclucifer07/<REPO>/releases/latest/download/app-debug.apk)
- **Automated CI/CD:** Push a version tag (`git tag v1.0.0 && git push origin v1.0.0`) after exporting this repository to GitHub (`epiclucifer07/<REPO>`) and `.github/workflows/release.yml` will automatically compile and attach `app-debug.apk` to the release.
- *(Replace `<REPO>` with your GitHub repository name, e.g. `nexus-studio`.)*

---

## Project Title & Overview

NEXUS Studio organizes document editing, spreadsheets, presentations, PDF utilities, photo editing, video cutting, MP3/WAV audio editing, code editing, batch conversion, and local project management inside one unified workspace:

- **16 Dedicated Tabs:** `Home`, `Files`, `Documents`, `Sheets`, `Slides`, `PDF`, `Photos`, `Video`, `Audio`, `Code`, `Convert`, `Tools`, `Projects`, `Templates`, `NEXUS AI` (100% offline local engine, toggleable), and `Settings`.
- **Multi-Tab Workspace:** Open multiple files across different formats at the same time, pin/reorder/close tabs, inspect file metadata, and compare side-by-side in Split Screen mode.
- **Broad Local File Support:**
  - **Images:** `JPG`, `JPEG`, `PNG`, `WEBP`, `GIF`, `SVG`, `BMP`, `TIFF`, `ICO`, `HEIC`, `HEIF`
  - **Documents:** `PDF`, `DOCX`, `DOC`, `TXT`, `RTF`, `MD`, `ODT`, `HTML`
  - **Spreadsheets & Presentations:** `XLSX`, `XLS`, `CSV`, `TSV`, `ODS`, `PPTX`, `PPT`, `ODP`
  - **Audio (Streamlined):** `MP3` and `WAV` only (play, waveform preview, record WAV, trim, cut, merge, volume, fade-in/out, export)
  - **Video (5 Primary Formats):** `MP4`, `MKV`, `MOV`, `MPEG`, `WEBM` (playback, timeline trim/remux, aspect crop, export, compatibility diagnostics)
  - **Code & Other:** `KT`, `JAVA`, `PY`, `JS`, `TS`, `HTML`, `CSS`, `JSON`, `XML`, `YAML`, `MD`, `SQL`, `ZIP`, `GLB`, `GLTF`, `OBJ`, `STL`, `EPUB`, `TTF`, `OTF`
- **Adaptive & Customizable UI:**
  - Responsive mobile bottom navigation + dismissible drawer on phones, and collapsible sidebar + split-pane layout on tablets/wide screens.
  - **Simple Mode** (guided, uncluttered controls) and **Pro Mode** (full workspace tools).
  - **Cream & Brown** default light theme and **Dark Espresso & Latte** dark mode with 1-tap switching.

---

## Tech Stack & Framework

| Category | Technology / Library | Version |
| :--- | :--- | :--- |
| **Language** | Kotlin | `2.4.21` |
| **UI Toolkit** | Jetpack Compose + Material Design 3 | Compose BOM `2024.09.00` |
| **Architecture** | MVVM (`ViewModel` + `StateFlow`), Kotlin Coroutines | Lifecycle `2.8.7`, Coroutines `1.10.2` |
| **Local Database** | Room (`room-runtime`, `room-ktx`) via KSP | Room `2.7.0`, KSP `2.3.5` |
| **Preferences** | Jetpack DataStore Preferences | `1.1.7` |
| **Image Loading** | Coil Compose | `2.7.0` |
| **Android Core & Activity** | `androidx.core:core-ktx`, `androidx.activity:activity-compose` | Core `1.18.0`, Activity `1.10.1` |
| **On-Device Media & Docs** | Android `PdfRenderer`, `PdfDocument`, `PrintManager`, `MediaPlayer`, `AudioRecord`, `MediaExtractor`, `MediaMuxer`, `java.util.zip` | Android SDK Built-in |
| **Build System** | Gradle + Android Gradle Plugin (AGP) | Gradle `9.3.1`, AGP `9.1.1` |
| **Testing** | JUnit 4, Kotlinx Coroutines Test, Robolectric | JUnit `4.13.2`, Robolectric `4.16.1` |

> **Offline Architecture:** `AndroidManifest.xml` declares only `android.permission.RECORD_AUDIO` (for in-app WAV voice recording) and zero `INTERNET` or broad storage permissions. Device file access uses Android's Storage Access Framework (`OpenDocument`, `CreateDocument`) and Photo Picker (`PickVisualMedia`).

---

## Prerequisites

Ensure the following tools and SDKs are installed before building locally:

1. **JDK 11+** (JDK 17 or 21 recommended for Android Gradle Plugin `9.1.1`; `compileOptions` targets Java 11 bytecode).
2. **Android SDK** with:
   - **Compile SDK:** API `36` (`release(36) { minorApiLevel = 1 }`)
   - **Target SDK:** API `36`
   - **Minimum SDK:** API `24` (Android 7.0 Nougat)
   - Android SDK Platform-Tools & Build-Tools installed.
3. **Android Studio** (Meerkat / Narwhal or newer supporting AGP `9.1.1`) — optional if building strictly from the command line.
4. **Git** and **Gradle Wrapper** (included in the repository; targets Gradle `9.3.1`).
5. **Target Device:** Physical Android device (API 24+) with USB debugging enabled, or an Android Virtual Device (AVD).

---

## Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone <your-repository-url>
   cd nexus-studio
   ```

2. **Configure Android SDK path:**
   Ensure `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) points to your local Android SDK, or create a `local.properties` file in the project root (ignored by Git):
   ```properties
   sdk.dir=/path/to/your/Android/Sdk
   ```
   *(On Windows, escape backslashes, e.g., `sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk`.)*

3. **Environment variables (optional):**
   The app is 100% offline and requires **no API keys** to run. An `.env.example` file exists for the Secrets Gradle Plugin template; no changes are needed for offline builds.

4. **Verify Gradle & download dependencies:**
   - **macOS / Linux:**
     ```bash
     chmod +x gradlew
     ./gradlew --version
     ./gradlew :app:dependencies
     ```
   - **Windows (PowerShell / CMD):**
     ```bat
     gradlew.bat --version
     gradlew.bat :app:dependencies
     ```

---

## How to Build

### 1. Android Debug `.apk`
Builds a debuggable APK signed with `debug.keystore`:

- **macOS / Linux:**
  ```bash
  ./gradlew assembleDebug
  ```
- **Windows:**
  ```bat
  gradlew.bat assembleDebug
  ```
- **Output path:** `app/build/outputs/apk/debug/app-debug.apk`

To install directly onto a connected Android device or running emulator:
```bash
./gradlew installDebug
```

### 2. Android Release `.apk` and `.aab`
Release builds use the `release` signing config in `app/build.gradle.kts` (`KEYSTORE_PATH` or `my-upload-key.jks`, plus `STORE_PASSWORD` and `KEY_PASSWORD` environment variables):

```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password

# Build Release APK
./gradlew assembleRelease

# Build Play Store App Bundle (.aab)
./gradlew bundleRelease
```
- **Release APK output:** `app/build/outputs/apk/release/`
- **Release AAB output:** `app/build/outputs/bundle/release/`

### 3. Run Tests
```bash
./gradlew :app:testDebugUnitTest
```

### 4. Windows `.exe` / Desktop Builds
> **Not Supported Directly by This Framework:** This project is built as a native **Android (`com.android.application`)** codebase using Android-only platform APIs (`android.graphics.pdf.PdfRenderer`, `android.media.MediaMuxer`, `android.media.AudioRecord`, `androidx.room`, and Android Storage Access Framework). Therefore, **native Windows `.exe` or `.msi` desktop binaries cannot be compiled directly from this repository.**
>
> - **Running on Windows today:** Install `app/build/outputs/apk/debug/app-debug.apk` inside an Android environment on Windows (such as BlueStacks, LDPlayer, or Windows Subsystem for Android). The wide-screen sidebar and split-pane layout automatically adapt to desktop window sizes.
> - **Building a native `.exe`:** Would require migrating the UI and platform engines to **Kotlin Multiplatform / Compose Multiplatform for Desktop (`jvm` target)** and packaging with `./gradlew packageExe` / `jpackage`.

---

## Project Structure

```text
.
├── .env.example                          # Secrets Gradle Plugin template (unused; app is offline)
├── build.gradle.kts                      # Root Gradle plugin declarations
├── gradle.properties                     # JVM, parallel, configuration-cache & Kotlin settings
├── settings.gradle.kts                   # Repositories and root project name ("NEXUS Studio")
├── gradle/
│   ├── libs.versions.toml                # Centralized dependency & plugin Version Catalog
│   └── wrapper/                          # Gradle Wrapper properties (Gradle 9.3.1)
└── app/
    ├── build.gradle.kts                  # App module config (applicationId, SDK 24..36, deps)
    ├── proguard-rules.pro                # R8 / ProGuard rules
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml       # App entry & RECORD_AUDIO permission (no INTERNET)
        │   ├── java/com/example/
        │   │   ├── MainActivity.kt       # Edge-to-edge host, SAF/PhotoPicker launchers & layout
        │   │   ├── data/
        │   │   │   ├── LocalWorkspaceRepository.kt  # File I/O, SAF import/export & starter kit
        │   │   │   ├── SettingsStore.kt             # DataStore preferences & JSON backup
        │   │   │   └── StudioDatabase.kt            # Room entities & DAOs
        │   │   ├── engine/
        │   │   │   ├── AudioEngine.kt               # MP3/WAV playback, WAV recorder & PCM edits
        │   │   │   ├── MediaImageEngine.kt          # Bitmap resize, crop, filters & conversions
        │   │   │   ├── OfflineAiEngine.kt           # 100% local text/code/sheet analyzer
        │   │   │   ├── PdfAndArchiveEngine.kt       # PdfRenderer, merge, split, compress, ZIP
        │   │   │   ├── SpreadsheetEngine.kt         # CSV/TSV parser & formula evaluator
        │   │   │   ├── ToolsEngine.kt               # Hashing, QR generation, text & batch tools
        │   │   │   └── VideoEngine.kt               # MP4/MKV/MOV/MPEG/WEBM inspection & trim
        │   │   ├── model/
        │   │   │   ├── StudioCatalog.kt             # Built-in templates & 16 utility tools
        │   │   │   └── StudioModels.kt              # 16 tabs, format registry & UI models
        │   │   ├── ui/
        │   │   │   ├── components/
        │   │   │   │   ├── StudioChrome.kt          # Top bar, sidebar, tab strip, bottom nav
        │   │   │   │   └── StudioDialogs.kt         # Search, Quick Create & Sidebar Customizer
        │   │   │   ├── screens/
        │   │   │   │   ├── AudioAndVideoScreens.kt
        │   │   │   │   ├── CodeConvertToolsScreens.kt
        │   │   │   │   ├── DocumentAndSheetScreens.kt
        │   │   │   │   ├── HomeAndFilesScreens.kt
        │   │   │   │   ├── PhotosWorkspaceScreen.kt
        │   │   │   │   ├── ProjectsTemplatesAiSettingsScreens.kt
        │   │   │   │   └── SlidesAndPdfScreens.kt
        │   │   │   └── theme/
        │   │   │       ├── Color.kt                 # Cream & Brown + Dark Espresso palettes
        │   │   │       ├── Theme.kt                 # Material 3 theme & LocalIsDarkStudioTheme
        │   │   │       └── Type.kt                  # Bundled Space Grotesk, Plus Jakarta & JetBrains Mono
        │   │   └── viewmodel/
        │   │       └── StudioViewModel.kt           # Central workspace state & actions
        │   └── res/                                 # Drawables, bundled fonts, adaptive icons, strings
        ├── test/java/com/example/                   # Local JVM & Robolectric unit tests
        └── androidTest/java/com/example/            # Instrumented test source set
```
