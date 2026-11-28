# Frequently Asked Questions (FAQ)

### Does NEXUS Studio require an internet connection?
No. `AndroidManifest.xml` does not declare `android.permission.INTERNET`. Every feature—including documents, spreadsheets, PDF merge/split, image filters, audio/video editing, and the optional local analyzer—runs 100% on-device.

### Why does Audio support only MP3 and WAV?
By design, the Audio workspace focuses exclusively on `MP3` and `WAV` for reliable local playback, waveform rendering, WAV recording, trimming, and merging without codec bloat.

### Which video formats are supported?
The Video workspace focuses on five primary formats: `MP4`, `MKV`, `MOV`, `MPEG`, and `WEBM`.

### Can I run NEXUS Studio on Windows?
NEXUS Studio is a native Android application (`.apk`), so Windows does not execute `.apk` binaries natively. You can run the prebuilt `release/NEXUS-Studio-v1.0.0.apk` inside an Android emulator or subsystem on Windows (such as BlueStacks or LDPlayer)—the responsive wide-screen sidebar adapts automatically.

### How do I switch between Cream & Brown and Dark Espresso themes?
Tap the moon/sun icon in the top bar or sidebar header, or open **Settings → Theme & Interface**.
