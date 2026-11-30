# Hermes Remote

Hands-free voice interface for Hermes agent system.

## Quick Start

### Build APK

#### Option 1: Local Build (requires Java 17+)
```bash
cd app
./gradlew assembleDebug
```
APK will be at: `app/build/outputs/apk/debug/app-debug.apk`

#### Option 2: GitHub Actions (no local Java needed)
1. Push this repo to GitHub
2. Go to Actions tab
3. Run the "Build Android APK" workflow
4. Download the APK artifact

### Install APK
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Phase 0 Test Results
- ✅ Nothing Phone (3a) - Android 17
- ✅ OnePlus Watch 13F0 - Paired
- ✅ Watch media controls work
- ✅ Media key events detected (KEYCODE_MEDIA_PLAY)
- ✅ Bluetooth microphone works
- ✅ Hermes deep links work

## License
Personal use only.
