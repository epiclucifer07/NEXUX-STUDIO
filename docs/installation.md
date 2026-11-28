# Installation Guide

**NEXUS Studio** runs on **Android 7.0 (API 24) and higher** with zero internet permission.

## Option 1: Direct APK Download (Recommended for End Users)
1. Download [`release/NEXUS-Studio-v1.0.0.apk`](../release/NEXUS-Studio-v1.0.0.apk) directly from this repository (or from the GitHub Releases page).
2. *(Optional)* Verify integrity against [`release/SHA256SUMS.txt`](../release/SHA256SUMS.txt):
   ```bash
   sha256sum -c release/SHA256SUMS.txt
   ```
3. Transfer or open the `.apk` on your Android phone or tablet and allow **Install unknown apps** when prompted.

## Option 2: Build from Source
1. **Install Prerequisites:**
   - JDK 17 (targets Java 11 bytecode)
   - Android SDK with API 36 (`compileSdk = 36`, `minSdk = 24`)
   - Gradle `9.3.1`
2. **Clone & Setup:**
   ```bash
   git clone https://github.com/epiclucifer07/nexus-studio.git
   cd nexus-studio
   base64 -d debug.keystore.base64 > debug.keystore
   ```
3. **Compile & Install on Connected Device:**
   ```bash
   gradle assembleDebug
   gradle installDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
