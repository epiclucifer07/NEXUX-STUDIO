# Security Policy

## Privacy & Offline Architecture

**NEXUS Studio** is engineered as a **100% offline** Android application:
- `AndroidManifest.xml` declares **no `INTERNET` permission** and performs zero outbound network requests.
- Local files, recordings, edits, and project metadata remain stored inside the device's app-private sandbox (`nexus_workspace`), Room SQLite database, and Jetpack DataStore.
- External device files are accessed exclusively through Android's zero-broad-permission **Storage Access Framework (SAF)** and **Photo Picker**.

## Supported Versions

| Version | Supported |
| :--- | :---: |
| `1.0.x` | Yes |
| `< 1.0.0` | No |

## Reporting a Vulnerability

If you discover a security or privacy vulnerability (such as unsafe file path traversal during ZIP extraction, intent/URI handling flaws, or unintended permission exposure):

1. **Do NOT open a public GitHub issue** with exploit details.
2. Email **epic.lucifer07@gmail.com** with the subject `[SECURITY] NEXUS Studio: <brief description>`, or use GitHub's private **Security Advisories** feature if enabled on the repository.
3. Include steps to reproduce, affected Android version, and suggested mitigation if known.

You can expect an acknowledgment within **72 hours** and coordinated disclosure once a fix is released.
