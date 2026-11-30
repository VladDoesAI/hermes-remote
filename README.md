# Hermes Remote — README

## Overview

Hermes Remote is a hands-free voice interface to the Hermes agent system. It allows you to initiate voice commands from your wrist (via watch controls), speak through connected earbuds, and receive visual results on your phone.

## Current Status

**⚠️ IN DEVELOPMENT - Hardware verification required**

This implementation is based on the specification in `hermes-remote-handoff.md`. The current connected device (Huawei P20, Android 10) does NOT match the target hardware (Nothing Phone 3a + OnePlus Watch).

## Project Structure

```
hermes-remote/
├── app/                    # Android application
│   ├── src/main/java/     # Kotlin source code
│   ├── src/main/res/      # Resources (layouts, strings, drawables)
│   └── build.gradle        # Gradle build configuration
│
├── vps-adapter/            # VPS adapter for audio processing
│   ├── main.py            # FastAPI server
│   ├── requirements.txt   # Python dependencies
│   └── README.md           # Adapter documentation
│
├── COMPATIBILITY.md        # Hardware compatibility findings
└── README.md               # This file
```

## Setup

### Prerequisites

- Android Studio (for app development)
- Python 3.9+ (for VPS adapter)
- ADB access to target phone
- Paired Bluetooth earbuds with microphone support
- OnePlus Watch W301GB (for full wrist-trigger experience)

### Android App

1. Open `hermes-remote/app` in Android Studio
2. Sync Gradle dependencies
3. Configure signing for debug builds
4. Run on target device

**Required Permissions:**
- RECORD_AUDIO
- POST_NOTIFICATIONS (Android 13+)
- FOREGROUND_SERVICE
- BLUETOOTH permissions

### VPS Adapter

1. Create virtual environment:
   ```bash
   python -m venv venv
   source venv/bin/activate  # On Windows: venv\Scripts\activate
   ```

2. Install dependencies:
   ```bash
   pip install -r vps-adapter/requirements.txt
   ```

3. Configure environment variables:
   ```bash
   export HERMES_REMOTE_SECRET=your_shared_secret
   export HERMES_API_URL=http://your-hermes-bridge:8080
   export HERMES_API_KEY=your_api_key
   ```

4. Start the server:
   ```bash
   uvicorn vps-adapter.main:app --host 0.0.0.0 --port 8081
   ```

## Usage

### Starting a Recording

1. **Watch Trigger** (if supported): Press media control button on OnePlus Watch
2. **Phone Trigger** (fallback): Open app and tap "Start Recording"
3. Phone shows recording notification with Stop/Cancel actions
4. Speak your command (max 60 seconds)
5. Recording auto-stops after silence or timeout

### Viewing Results

- Completion notification appears when processing finishes
- Tap notification to open Hermes session (if deep linking configured)
- Result summary shown in notification text

## Hardware Compatibility

See `COMPATIBILITY.md` for detailed findings from the current environment.

### Target Hardware
- **Phone**: Nothing Phone (3a), Android (version TBD)
- **Watch**: OnePlus Watch W301GB (proprietary RTOS)
- **Earbuds**: Any Bluetooth earbuds with microphone support

### Current Test Environment
- **Phone**: Huawei P20 (EML-L29), Android 10 (SDK 29)
- **Status**: ⚠️ Hardware mismatch - cannot verify target behavior

## Phase 0 Verification Required

Before proceeding with full implementation, the following must be verified on **target hardware**:

### 0A. Watch Trigger
- [ ] OnePlus Watch W301GB can trigger MediaSession callbacks
- [ ] Media controls work when phone screen is locked
- [ ] Callbacks arrive consistently (test 10+ times)

### 0B. Microphone
- [ ] Bluetooth earbuds microphone can be used for recording
- [ ] Recording works with phone locked
- [ ] Audio routing works correctly with competing media sessions

### 0C. Hermes Backend
- [ ] Hermes app supports task submission via API
- [ ] Session deep links are available or can be added
- [ ] Authentication flow works for mobile clients

## Fallback Mode

If wrist-triggered recording from a locked phone proves impossible on target hardware, the app supports:

1. **Notification Action**: Add "Record Voice" action to Hermes Remote notification
2. **Home Screen Widget**: Quick-launch recording from home screen
3. **Earbud Button**: Use earbud's assistant button (if configurable)

## Security Considerations

- Device uses per-device revocable credentials stored in Android Keystore
- Audio files are temporary and deleted after processing
- No raw audio or transcripts are logged
- All communication is over TLS
- Hermes agent policies apply to voice commands

## Building

### Android App
```bash
cd hermes-remote/app
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

### VPS Adapter
```bash
cd hermes-remote/vps-adapter
pip install -r requirements.txt
# Run with: uvicorn main:app --host 0.0.0.0 --port 8081
```

## Testing

Run Phase 0 tests as documented in `COMPATIBILITY.md` and update findings.

## License

This project is for personal use and is not licensed for redistribution.

## Contributing

This is a personal project. Contributions are not accepted.
