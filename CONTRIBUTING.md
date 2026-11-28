# Contributing to NEXUS Studio

Thank you for considering contributing to **NEXUS Studio**! Every contribution—from bug reports and docs improvements to new offline tools—helps make the app better for everyone.

## Core Principles

1. **100% Offline-First:** Never add `INTERNET` permissions, telemetry, analytics SDKs, or cloud-only dependencies.
2. **Privacy & Security:** All file processing stays on-device via Android Storage Access Framework (`OpenDocument` / `CreateDocument`) and Photo Picker (`PickVisualMedia`). Never request broad external storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`).
3. **Streamlined Media Scope:** Keep the **Audio** workspace focused on `MP3` and `WAV`, and **Video** focused on `MP4`, `MKV`, `MOV`, `MPEG`, and `WEBM`.
4. **Adaptive & Accessible UI:** Support phones, foldables, and tablets cleanly using Material Design 3, Cream & Brown + Dark Espresso theme tokens, and minimum `48.dp` touch targets.

## Local Development Setup

1. Fork this repository and clone your fork:
   ```bash
   git clone https://github.com/<your-username>/nexus-studio.git
   cd nexus-studio
   ```
2. Ensure **JDK 17** and **Android SDK API 36** are installed (`ANDROID_HOME` configured).
3. Restore the local debug keystore if building via CLI:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
4. Verify tests and APK build:
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.RepositoryAndThemeModelsTest"
   gradle assembleDebug
   ```

## Branch & Commit Conventions

- Create topic branches from `main` (e.g. `feat/pdf-bookmarks`, `fix/audio-trim-bounds`, `docs/update-faq`).
- Use clear [Conventional Commits](https://www.conventionalcommits.org/):
  - `feat:` new feature or workspace capability
  - `fix:` bug fix
  - `docs:` documentation updates
  - `refactor:` code structure improvements without behavior change
  - `test:` unit or Robolectric tests
  - `chore:` CI, Gradle, or repository maintenance

## Pull Request Checklist

- All existing and new unit tests pass.
- `gradle assembleDebug` completes with zero errors.
- No secrets, `.env` files, or private keystores are included.
- UI strings live in `app/src/main/res/values/strings.xml` or structured state/models, and theme colors come from `MaterialTheme.colorScheme` / `Theme.kt`.
