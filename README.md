# AISpace - Local File Encryption Tool

A secure Android application for encrypting and decrypting files locally on your device. All operations are performed offline with no network permissions required.

## Features

- **File Encryption**: Encrypt files with password protection using AES encryption
- **File Decryption**: Decrypt previously encrypted files with the correct password
- **File Browser**: Built-in file explorer to browse and select files for encryption/decryption
- **Offline Mode**: Pure offline operation - no network permissions, no data leaks
- **Material Design 3**: Modern UI with dark theme and gold accents

## Technical Specifications

| Item | Details |
|------|---------|
| **Package** | com.github.darrenhost.filelock |
| **Min SDK** | Android 8.0 (API 26) |
| **Target SDK** | Android 14 (API 34) |
| **Encryption** | AES-256 |
| **Mode** | Pure offline, no network permissions |

## Build

```bash
./gradlew assembleRelease
```

APK output: `app/build/outputs/apk/release/AISpace-v2.8.1.apk`

## License

MIT License
