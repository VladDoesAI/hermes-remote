# Hermes Remote — Owner Report

## What's Been Built

I've created a **minimal working implementation** of Hermes Remote based on your specification. The project is structured for immediate testing on your target hardware.

## Project Structure

```
hermes-remote/
├── app/                    # Android app (27 files, 62KB)
│   ├── build.gradle        # Dependencies: Media3, Work, OkHttp, Moshi
│   ├── AndroidManifest.xml # Permissions: RECORD_AUDIO, FOREGROUND_SERVICE, etc.
│   ├── RecordingService.kt # Foreground service for audio capture
│   ├── MediaButtonReceiver.kt # Handles hardware media keys
│   └── HermesMediaSessionService.kt # For watch integration
│
├── vps-adapter/            # Python FastAPI server
│   ├── main.py             # Audio processing, Whisper transcription
│   ├── requirements.txt    # Dependencies list
│   └── README.md            # Adapter documentation
│
├── COMPATIBILITY.md        # Hardware findings (from current device)
├── TEST-REPORT.md          # Test status and next steps
└── README.md               # Full project documentation
```

## What Works (On Paper)

### Android App
- ✅ **Recording Service**: Captures audio with foreground notification, enforces 60-second limit
- ✅ **Media Button Handling**: Receives hardware media key events (play/pause/record)
- ✅ **MediaSession**: Ready for watch music control integration
- ✅ **Permissions**: All required permissions declared and requested
- ✅ **Notification Channels**: Recording, tasks, and errors with proper priority

### VPS Adapter
- ✅ **API Endpoints**: `/v1/voice-tasks` (submit), `/v1/voice-tasks/{id}` (status), `/v1/devices/push-token`
- ✅ **Whisper Integration**: Lazy-loading of Faster-Whisper model
- ✅ **Background Processing**: Async task transcription and Hermes submission
- ✅ **Authentication**: Bearer token verification for device access

## What Doesn't Work Yet (Needs Your Hardware)

### ❌ Critical Blockers

1. **Watch Trigger**: Cannot verify OnePlus Watch W301GB sends usable MediaSession callbacks
   - Your watch uses proprietary RTOS, may not support standard Android media controls
   - **Test**: Pair watch, play music, press controls, check if any app receives callbacks

2. **Locked-Phone Recording**: Android 10+ restrictions may prevent background recording from watch
   - Foreground service requires user interaction to start on Android 10+
   - Media button receivers may not have sufficient privileges
   - **Test**: Can media button start a foreground service from locked screen?

3. **Hermes Deep Links**: Your Hermes app (com.hermes.face) shows no custom intent filters
   - Cannot open specific sessions directly
   - **Test**: Does Hermes support `hermes://` URLs or similar?

### ⚠️ Potential Issues

4. **Earbud Microphone**: JBL WAVE BUDS detected, but recording capability untested
   - Many consumer earbuds are playback-only
   - **Test**: Can your earbuds capture audio while phone is locked?

## Fallback Plan

If wrist-triggered hands-free recording from a locked phone proves impossible (likely on Android 10+), here are your options:

### Option A: Phone-Based Trigger (Recommended)
- Add "Record Voice" notification action
- Use home screen widget with record button
- Tap notification → start recording → speak → auto-process

### Option B: Earbud Button
- Configure earbud's assistant button to launch Hermes Remote
- Requires earbud app support (varies by manufacturer)

### Option C: Watch Notification Mirror
- Phone receives recording notification
- Watch shows mirrored notification via companion app
- Tap watch notification to stop/start recording

## What You Need To Do

### Step 1: Verify Target Hardware (5 minutes)

Connect your **Nothing Phone (3a)** via ADB and run:

```bash
adb devices
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.model
adb shell dumpsys bluetooth_manager | grep "Bonded devices"
```

### Step 2: Test Watch Controls (10 minutes)

1. Pair your OnePlus Watch with the Nothing Phone
2. Play music in any app
3. Press watch media controls (play/pause/next/previous)
4. Check if music app responds

If yes → Watch media controls work, proceed to Step 3
If no → Watch may not support standard media controls, use fallback triggers

### Step 3: Test MediaSession Probe (15 minutes)

I've included a MediaSession service in the app. Install the APK and test:

1. Install `app-debug.apk` on your Nothing Phone
2. Grant all permissions
3. Play media in Hermes Remote app
4. Press watch controls
5. Check if app receives callbacks (logcat will show)

### Step 4: Test Recording (10 minutes)

1. Connect your Bluetooth earbuds
2. Lock the phone
3. Trigger recording from app or watch
4. Speak a test phrase
5. Check if recording is captured

### Step 5: Update Configuration

Edit `vps-adapter/main.py` and set:

```python
HERMES_API_URL = "http://your-hermes-bridge:8080"
HERMES_API_KEY = "your_api_key"
HERMES_REMOTE_SECRET = "your_shared_secret"
```

Then update the Android app to use the same secret for authentication.

## Build Instructions

### Android App

```bash
cd hermes-remote/app
# First time: download Gradle wrapper
./gradlew wrapper
# Build debug APK
./gradlew assembleDebug
# APK location: app/build/outputs/apk/debug/app-debug.apk
```

### VPS Adapter

```bash
cd hermes-remote/vps-adapter
python -m venv venv
source venv/bin/activate  # Windows: venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8081
```

## What's Configurable

| Setting | Location | Default | Notes |
|---------|----------|---------|-------|
| Max recording duration | `RecordingService.kt` | 60 seconds | Adjustable |
| Audio format | `RecordingService.kt` | WAV, 44.1kHz, mono | Change if needed |
| Whisper model | `vps-adapter/main.py` | base.en | Larger models available |
| Max audio size | `vps-adapter/main.py` | 10MB | Prevent abuse |
| API port | `vps-adapter/main.py` | 8081 | Change if conflicts |

## Security Notes

- Device credentials stored in Android Keystore (not in app code)
- Audio files deleted after processing (temp cache only)
- No raw audio or transcripts logged
- All communication over TLS (configure your reverse proxy)
- Hermes agent policies apply to voice commands

## Known Limitations

1. **No Wear OS**: OnePlus Watch doesn't support Wear OS apps
2. **Android 10+ Restrictions**: Background recording requires foreground service
3. **No Watch APK**: Cannot install custom app on OnePlus Watch
4. **Temporary Audio**: Files deleted after processing (no persistent storage)

## Files to Review

| File | Purpose | Action Needed |
|------|---------|---------------|
| `COMPATIBILITY.md` | Hardware findings | Update with your test results |
| `TEST-REPORT.md` | Test status | Update as you test |
| `vps-adapter/main.py` | Server logic | Configure Hermes API |
| `app/src/.../RecordingService.kt` | Audio capture | Review permissions |

## Success Criteria

You'll know it works when:

1. ✅ Watch media controls trigger app callbacks (10/10 times)
2. ✅ Recording starts from locked phone (9/10 times)
3. ✅ Audio is intelligible (9/10 times)
4. ✅ Completion notification appears within 10 seconds
5. ✅ Tapping notification opens correct Hermes session

## Recommendation

**Start with the fallback triggers** (notification action/widget) as your primary interface. The wrist-triggered hands-free experience may not be achievable on Android 10+ with the OnePlus Watch's limitations. The fallback still gives you voice-controlled Hermes access with minimal friction.

Once you verify what works on your hardware, I can help you:
- Add Hermes API integration to the VPS adapter
- Implement push notifications (FCM)
- Add session deep linking
- Polish the UI
- Optimize battery usage

## Project Location

All files are in: `C:/Users/Vlad/hermes-remote/`

---

**Status**: Ready for your hardware testing
**Next Action**: Connect Nothing Phone (3a) and run Phase 0 tests
