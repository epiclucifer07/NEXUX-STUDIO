# Troubleshooting

## Build & Setup Issues

### `debug.keystore` missing during local CLI builds
Restore the included debug keystore before running Gradle:
```bash
base64 -d debug.keystore.base64 > debug.keystore
```

### Gradle / Robolectric fails in an offline container
Robolectric downloads SDK JARs on first run. To run pure JVM unit tests completely offline:
```bash
gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.RepositoryAndThemeModelsTest"
```

## Runtime & File Format Issues

### Audio file doesn't appear in Audio Editor tools
The Audio workspace intentionally supports **MP3** and **WAV** only (`FormatRegistry.AUDIO_FORMATS`). Other formats (`FLAC`, `OGG`, `AAC`, `M4A`) are excluded to keep audio editing lightweight and clutter-free.

### Video trim/conversion reports an unsupported codec
Android's hardware `MediaMuxer` requires tracks compatible with the target container (e.g., H.264/AAC for `MP4`, VP8/VP9/Opus for `WEBM`). If a source file uses an incompatible track codec, NEXUS Studio displays an explanatory codec message instead of producing a corrupt file.

### Microphone recording fails
Ensure the `RECORD_AUDIO` runtime permission is granted when prompted inside the **Audio** workspace.
