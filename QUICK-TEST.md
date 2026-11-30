# Quick Test Commands for Nothing Phone (3a)

## Phase 0 - Verify Hardware (Run These Now)

### 1. Confirm Device
```bash
adb shell getprop ro.product.model
# Expected: A059 (Nothing Phone 3a)

adb shell getprop ro.build.version.sdk
# Expected: 37 (Android 17)
```

### 2. Confirm OnePlus Watch Paired
```bash
adb shell dumpsys bluetooth_manager | grep "OnePlus Watch"
# Expected: Shows OnePlus Watch 13F0 with [DUAL] mode
```

### 3. Confirm Hermes App with Deep Links
```bash
adb shell dumpsys package ai.nousresearch.hermes.mobile | grep -E "Scheme:|hermes:"
# Expected: Shows hermes:// and hermesagent:// schemes

# Test deep link
adb shell am start -W -a android.intent.action.VIEW -d "hermes://connections/done"
# Expected: Hermes app opens
```

### 4. Check Active Media Sessions
```bash
adb shell dumpsys media_session | grep -E "Global priority|Sessions Stack"
# Expected: Shows active sessions, telecom HeadsetMediaButton is global priority
```

### 5. Check Audio Routing
```bash
adb shell dumpsys audio | grep -E "Devices:|STREAM_MUSIC" | head -10
# Expected: Shows current audio routing
```

## Phase 0 - Manual Tests (Run These)

### Test A: Watch Media Controls
1. Open Spotify/YouTube Music on phone
2. Play a song
3. Press play/pause on OnePlus Watch
4. **Expected**: Music app pauses/resumes
5. Lock phone, repeat
6. **Expected**: Still works (or requires unlock)

**Command to monitor:**
```bash
adb logcat -c && adb logcat | grep -i "media\|session\|key\|button"
```

### Test B: Bluetooth Microphone
1. Connect JBL TUNE110BT (or any JBL earbuds)
2. Open voice recorder app
3. Start recording
4. Speak into earbuds
5. **Expected**: Audio captured, intelligible

**Command to check routing:**
```bash
adb shell dumpsys audio | grep -i "bt_sco\|bt_a2dp\|bluetooth"
```

### Test C: Locked-Phone Recording
1. Connect earbuds
2. Lock phone
3. Try to start recording from watch
4. **Expected**: Recording starts (may require foreground service)

## Phase 0 - Install & Test Hermes Remote APK

### Build APK
```bash
cd hermes-remote/app
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

### Install APK
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Grant Permissions
```bash
# List permissions
adb shell dumpsys package com.hermes.remote | grep "permission"

# Grant if needed (Android 6.0+)
adb shell pm grant com.hermes.remote android.permission.RECORD_AUDIO
adb shell pm grant com.hermes.remote android.permission.POST_NOTIFICATIONS
```

### Test Recording
1. Open Hermes Remote app
2. Tap "Start Recording"
3. Speak into phone microphone
4. Tap "Stop Recording"
5. **Expected**: Recording starts/stops, notification shown

### Test Media Button
```bash
# Simulate media button press
adb shell am startservice -n com.hermes.remote/.media.MediaButtonReceiver \
  -a android.intent.action.MEDIA_BUTTON \
  --ei android.intent.extra.KEY_EVENT 0x80000000 --es android.intent.extra.KEY_EVENT.keyCode 85
```

## Key Findings Summary

| Test | Status | Notes |
|------|--------|-------|
| Target Hardware | ✅ | Nothing Phone 3a + OnePlus Watch |
| Android Version | ✅ | 17 (SDK 37) |
| OnePlus Watch | ✅ | Paired, DUAL mode |
| Bluetooth Earbuds | ✅ | Multiple available |
| Hermes App | ✅ | Installed |
| Deep Links | ✅ | hermes:// and hermesagent:// |
| Media Sessions | ✅ | Service running |

## Next Steps

1. **Run Test A** (Watch Media Controls) - 2 minutes
2. **Run Test B** (Bluetooth Microphone) - 3 minutes  
3. **Build and install APK** - 5 minutes
4. **Test with APK installed** - 5 minutes

**Total**: ~15 minutes to verify Phase 0

## Expected Results

| Result | Meaning | Action |
|--------|---------|--------|
| All pass | Full wrist-trigger possible | Proceed to Phase 1 |
| Watch fails | No wrist-trigger | Use notification/widget fallback |
| Mic fails | No earbud recording | Use phone microphone |
| Locked fails | Android 17 restriction | Use foreground service workaround |
