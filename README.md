<div align="center">

<img src="app/src/main/res/drawable/ic_launcher_nexus.png" alt="NEXUS Studio Logo" width="112" height="112" />

# NEXUS Studio

**100% Offline Creative & Productivity Suite for Android — Made by [`epiclucifer07`](https://github.com/epiclucifer07)**

[![License: MIT](https://img.shields.io/badge/License-MIT-6D4C3D.svg?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](docs/installation.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](app/build.gradle.kts)
[![Offline](https://img.shields.io/badge/Network-100%25%20Offline-8C5A3C?style=for-the-badge)](SECURITY.md)

[![Download APK from Release Folder](https://img.shields.io/badge/Download%20APK-release%2FNEXUS--Studio--v1.0.0.apk-3DDC84?style=for-the-badge&logo=android&logoColor=white)](release/NEXUS-Studio-v1.0.0.apk)
[![Release APK and checksums](https://img.shields.io/badge/Release%20files-APK%20%2B%20SHA--256-2B1D16?style=for-the-badge&logo=android&logoColor=white)](release/README.md)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Direct Downloads](#direct-downloads)
- [Visual Previews](#visual-previews)
- [Main Features & 16 Workspaces](#main-features--16-workspaces)
- [File Format Support](#file-format-support)
- [Supported Operating Systems & Requirements](#supported-operating-systems--requirements)
- [Installation & Quick Start](#installation--quick-start)
- [Architecture & Tech Stack](#architecture--tech-stack)
- [Project Structure](#project-structure)
- [FAQ & Troubleshooting](#faq--troubleshooting)
- [Roadmap](#roadmap)
- [Contributing & Community](#contributing--community)
- [Security & Privacy](#security--privacy)
- [License & Credits](#license--credits)

---

## Overview

**NEXUS Studio** combines document editing, spreadsheets, slide decks, PDF utilities, photo editing, streamlined MP3/WAV audio production, 5-format video trimming, code editing, format conversion, and 16 everyday utilities inside a single **100% offline** Android application.

Built with **Kotlin** and **Jetpack Compose (Material Design 3)**, NEXUS Studio pairs a warm **Cream & Brown** light palette with a **Dark Espresso & Latte** dark mode, adaptive mobile/tablet navigation, and zero network permissions.

### Key Advantages
- **Zero Cloud Lock-In:** `AndroidManifest.xml` declares no `INTERNET` permission—your files never leave your device.
- **Simultaneous Multi-Tab Editing:** Open documents, spreadsheets, PDFs, photos, and code side-by-side with pin, reorder, zoom, and split-screen controls.
- **Beginner-Friendly & Pro-Ready:** Switch anytime between **Simple Mode** (uncluttered everyday controls) and **Pro Mode** (full workspace toolsets).
- **Streamlined Media Focus:** Audio stays cleanly focused on **MP3 & WAV**; video prioritizes **MP4, MKV, MOV, MPEG, and WEBM**.

---

## Direct Downloads

| Artifact | Download Link | Verification |
| :--- | :--- | :--- |
| **Prebuilt Android APK (In Repo)** | [`release/NEXUS-Studio-v1.0.0.apk`](release/NEXUS-Studio-v1.0.0.apk) | [`release/SHA256SUMS.txt`](release/SHA256SUMS.txt) |
| **APK and verification guide** | [Prebuilt APK](release/NEXUS-Studio-v1.0.0.apk) · [SHA-256 checksum](release/SHA256SUMS.txt) | [Release download notes](release/README.md) |

> See [`release/README.md`](release/README.md) for SHA-256 verification and sideloading instructions.

---

## Visual Previews

| Workspace Hero | Studio Poster Asset | Offline Local Engine |
| :---: | :---: | :---: |
| <img src="app/src/main/res/drawable/img_studio_hero.jpg" alt="Studio Hero Banner" width="260" /> | <img src="app/src/main/res/drawable/img_template_poster.jpg" alt="Studio Poster Template" width="260" /> | <img src="app/src/main/res/drawable/img_offline_ai_orb.jpg" alt="Offline Engine Visual" width="260" /> |

---

## Main Features & 16 Workspaces

1. **Home:** Quick Create, Search, Favorites, Recent Files, Quick Access Folders, and Recent Tools.
2. **Files:** Local file explorer with grid/list toggle, folder creation, sorting, Storage Access Framework import, and Android Photo Picker.
3. **Documents:** Word, Markdown, plain text, RTF, ODT, and HTML viewer/editor.
4. **Sheets:** CSV/TSV/XLSX grid editor with live `=SUM()`, `=AVG()`, `=MIN()`, `=MAX()`, `=COUNT()`, and arithmetic formulas.
5. **Slides:** Slide deck editor with full-screen Presenter Mode.
6. **PDF:** Multi-page `PdfRenderer` viewer, signature/ink annotation export, merge, split, compress, and Android `PrintManager` printing.
7. **Photos:** Crop, resize, rotate, color filters, format conversion, and batch compression.
8. **Video:** Playback, timeline trim/remux via `MediaMuxer`, crop presets, and codec compatibility notices.
9. **Audio:** Playback, live waveform visualization, WAV voice recorder, trim, cut, merge, volume, fade-in/out, and MP3/WAV export.
10. **Code:** Syntax-focused editor with bracket checks and instant formatting.
11. **Convert:** Cross-format local conversion queue.
12. **Tools:** 16 built-in utilities (Image/PDF Compressor, PDF Merger/Splitter, ZIP Extractor, QR Generator, Color Picker, SHA-256 Inspector, Duplicate Finder, Word Counter, Text Formatter, File Renamer, Batch Tools).
13. **Projects:** Folder-grouped project workspaces with local activity history.
14. **Templates:** Ready-to-use starters for reports, school assignments, resumes, budgets, decks, posters, and storyboards.
15. **NEXUS AI (Optional):** Deterministic on-device summarizer, formula helper, writing analyzer, and code inspector (toggleable in Settings).
16. **Settings:** Cream & Brown / Dark Espresso / System themes, Simple vs. Pro mode, sidebar tab customization, autosave, performance profile, cache cleanup, and JSON settings backup.

---

## File Format Support

| Category | Supported Formats |
| :--- | :--- |
| **Images** | `JPG`, `JPEG`, `PNG`, `WEBP`, `GIF`, `SVG`, `BMP`, `TIFF`, `ICO`, `HEIC`, `HEIF` |
| **Documents** | `PDF`, `DOCX`, `DOC`, `TXT`, `RTF`, `MD`, `ODT`, `HTML` |
| **Spreadsheets** | `XLSX`, `XLS`, `CSV`, `TSV`, `ODS` |
| **Presentations** | `PPTX`, `PPT`, `ODP` |
| **Audio (Only 2)** | `MP3`, `WAV` |
| **Video (5 Primary)** | `MP4`, `MKV`, `MOV`, `MPEG`, `WEBM` |
| **Code & Archives** | `KT`, `JAVA`, `PY`, `JS`, `TS`, `HTML`, `CSS`, `JSON`, `XML`, `YAML`, `SQL`, `MD`, `ZIP`, `GLB`, `GLTF`, `OBJ`, `STL`, `EPUB`, `TTF`, `OTF` |

---

## Supported Operating Systems & Requirements

| Platform | Support Status | Notes |
| :--- | :--- | :--- |
| **Android 7.0+ (API 24–36)** | Native (`.apk`) | Full hardware/media support across phones, foldables, and tablets |
| **Windows / macOS / Linux** | Via Android Emulator | Run `release/NEXUS-Studio-v1.0.0.apk` inside BlueStacks, LDPlayer, or Android Studio AVD; wide-screen sidebar adapts automatically |

### Build Requirements (Developers)
- **JDK:** 17+ (Java 11 bytecode target)
- **Android SDK:** Compile SDK `36` (`.1`), Target SDK `36`, Min SDK `24`
- **Gradle:** `9.3.1` / **AGP:** `9.1.1`

---

## Installation & Quick Start

### End Users (Install Prebuilt APK)
1. Download [`release/NEXUS-Studio-v1.0.0.apk`](release/NEXUS-Studio-v1.0.0.apk).
2. Open the `.apk` on your Android device and approve installation.
3. Launch **NEXUS Studio**—starter sample files (`Welcome_Guide.md`, `Monthly_Budget.csv`, `Studio_Pitch.pptx`, `Studio_Poster.png`, `NEXUS_QuickStart.pdf`, `Studio_Chime.wav`, `hello_studio.py`) are ready immediately offline.

### Developers (Build from Source)
```bash
git clone https://github.com/epiclucifer07/nexus-studio.git
cd nexus-studio
keytool -genkeypair -v -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

# Run pure JVM unit tests
gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.RepositoryAndThemeModelsTest"

# Build APK (output: app/build/outputs/apk/debug/app-debug.apk)
gradle assembleDebug
```

Detailed steps: [Installation Guide](docs/installation.md) • [User Guide](docs/user-guide.md) • [Developer Guide](docs/developer-guide.md).

---

## Architecture & Tech Stack

- **Architecture:** MVVM (`StudioViewModel` + `StateFlow`) backed by local Room entities, DataStore Preferences, and stateless on-device engines (`AudioEngine`, `VideoEngine`, `MediaImageEngine`, `PdfAndArchiveEngine`, `SpreadsheetEngine`, `ToolsEngine`, `OfflineAiEngine`).
- **UI:** Jetpack Compose + Material Design 3, dynamic Cream & Brown + Dark Espresso theme tokens, edge-to-edge insets, adaptive drawer/bottom-nav/rail layouts.
- **Storage:** Room `2.7.0` (KSP `2.3.5`) + DataStore Preferences `1.1.7` + Storage Access Framework (`OpenDocument`, `CreateDocument`) + Photo Picker (`PickVisualMedia`).

Full architecture diagram & module breakdown: [Architecture Overview](docs/architecture.md).

---

## Project Structure

```text
.
├── .github/
│   ├── ISSUE_TEMPLATE/          # Bug report, feature request & config templates
│   ├── workflows/               # ci.yml (PR tests & APK) & release.yml (tag releases)
│   ├── FUNDING.yml
│   └── PULL_REQUEST_TEMPLATE.md
├── app/
│   ├── build.gradle.kts         # Module config (SDK 24..36, Compose, Room, DataStore, Coil)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── data/        # LocalWorkspaceRepository, SettingsStore, StudioDatabase
│       │   │   ├── engine/      # Audio, Video, Image, PDF/ZIP, Spreadsheet, Tools, Local AI
│       │   │   ├── model/       # 16 tabs, FormatRegistry, StudioCatalog
│       │   │   ├── ui/          # Theme, Chrome, Dialogs, 16 Workspace Screens
│       │   │   └── viewmodel/   # StudioViewModel
│       │   └── res/             # Drawables, bundled OFL fonts, adaptive icons, strings
│       └── test/java/com/example/
├── docs/                        # Installation, User Guide, Dev Guide, Architecture, FAQ, Troubleshooting
├── gradle/                      # Version catalog (libs.versions.toml) & wrapper properties
├── release/                     # Prebuilt NEXUS-Studio-v1.0.0.apk & SHA256SUMS.txt
├── CHANGELOG.md
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
├── LICENSE                      # MIT License
├── README.md
├── ROADMAP.md
├── SECURITY.md
├── SUPPORT.md
└── THIRD_PARTY_NOTICES.md
```

---

## FAQ & Troubleshooting

- **FAQ:** [docs/faq.md](docs/faq.md)
- **Troubleshooting:** [docs/troubleshooting.md](docs/troubleshooting.md)

---

## Roadmap

See [ROADMAP.md](ROADMAP.md) for current release coverage and upcoming v1.1 / v1.2 goals.

---

## Contributing & Community

Contributions are welcome! Please review [CONTRIBUTING.md](CONTRIBUTING.md) and our [Code of Conduct](CODE_OF_CONDUCT.md) before opening a Pull Request, or check [SUPPORT.md](SUPPORT.md) if you need help.

---

## Security & Privacy

NEXUS Studio operates strictly offline with zero telemetry and zero `INTERNET` permission. To report a security issue privately, follow [SECURITY.md](SECURITY.md).

---

## License & Credits

- **License:** Distributed under the [MIT License](LICENSE). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for library and font attributions.
- **Author & Maintainer:** **`epiclucifer07`** (`epic.lucifer07@gmail.com`)
