# Hermes Remote — TEST-REPORT.md

## Test Report

**Status**: ⚠️ **NO TARGET HARDWARE AVAILABLE**

This report documents the current state of verification. No tests have been run on the target hardware (Nothing Phone 3a + OnePlus Watch W301GB) because the currently connected device is a Huawei P20.

## Environment

| Item | Detected | Target | Status |
|------|----------|--------|--------|
| Phone Model | Huawei EML-L29 (P20) | Nothing Phone (3a) | ❌ Mismatch |
| Android Version | 10 (SDK 29) | TBD | ⚠️ Unknown |
| Watch | None detected | OnePlus Watch W301GB | ❌ Missing |
| Bluetooth Earbuds | JBL WAVE BUDS | Any with mic | ⚠️ Unverified |
| Hermes App | com.hermes.face v1.1 | Same | ✅ Installed |

## Phase 0 Test Results

### 0A. Watch Trigger

**Status**: ❌ **BLOCKED - Target hardware not available**

Cannot test without OnePlus Watch W301GB connected to target phone.

**Owner-Assisted Test Required:**
```bash
# On Nothing Phone (3a) with OnePlus Watch paired:

# 1. Verify watch shows music controls
adb shell dumpsys media_session

# 2. Create test MediaSession and verify callbacks
# (Requires test APK installation)

# 3. Test with screen on/off/locked
# Record whether callbacks arrive in each state
```

**Expected**: Watch media controls trigger MediaSession callbacks that can be intercepted by Hermes Remote app.

**Risk**: OnePlus Watch uses proprietary RTOS and may not send standard Android media key events.

### 0B. Microphone and Background Restrictions

**Status**: ⚠️ **PARTIAL - Verified on wrong hardware**

**Findings on Huawei P20 (Android 10):**

- ✅ RECORD_AUDIO permission granted to Hermes app
- ✅ Bluetooth SCO headset device available (device 20: bt_sco_hs)
- ✅ Bluetooth A2DP device available (device 80: bt_a2dp)
- ⚠️ JBL WAVE BUDS detected but recording capability untested

**Critical Android 10+ Restrictions:**

1. **Foreground Service Required**: Recording from background requires `foregroundServiceType="microphone"` and visible notification
2. **No Background Launch**: Cannot start recording from background without user interaction on Android 10+
3. **Watch Trigger Limitation**: If watch sends media key events, they may not be sufficient to launch a foreground service from background

**Test Required on Target Hardware:**
```bash
# Test if foreground service can be started from media button
adb shell am startservice \
  -n com.hermes.remote/.audio.RecordingService \
  --action com.hermes.remote.ACTION_START
```

**Expected**: Service starts with notification visible, recording begins.

**Risk**: Android 10+ may block foreground service start from media button receiver without special permissions.

### 0C. Hermes Backend and Mobile App

**Status**: ⚠️ **PARTIAL - App inspection incomplete**

**Findings:**
- ✅ Hermes app installed (com.hermes.face, v1.1-corrected-validation)
- ✅ App has RECORD_AUDIO, INTERNET, POST_NOTIFICATIONS permissions
- ❌ No custom intent filters detected for deep linking
- ❌ Hermes API endpoints not verified

**Required Verification:**
```bash
# Check for deep link intent filters
adb shell pm dump com.hermes.face | grep -i "intent\|filter"

# Check app manifest for custom schemes
adb shell dumpsys package com.hermes.face | grep -A5 "intent-filter"
```

**Expected**: Intent filters for `hermes://` scheme or similar deep linking.

**Fallback**: If no deep links, use authenticated web URLs or open app home with session ID.

## Proposed Test Plan for Target Hardware

### Test 1: Watch Media Control Detection
1. Pair OnePlus Watch with Nothing Phone (3a)
2. Install test APK with MediaSession that logs all callbacks
3. Play music in test app
4. Press watch media controls (play/pause/next/previous)
5. Record: Do callbacks arrive? Screen on/off/locked?

**Pass Criteria**: 10/10 callbacks received in all screen states

### Test 2: Background Recording
1. Install Hermes Remote APK
2. Grant all permissions
3. Connect Bluetooth earbuds with microphone
4. Lock phone
5. Trigger recording from watch
6. Speak test phrase
7. Verify recording is captured

**Pass Criteria**: Intelligible recording captured in 9/10 attempts

### Test 3: Hermes Integration
1. Submit test audio to VPS adapter
2. Verify transcription
3. Verify task submission to Hermes
4. Verify result retrieval

**Pass Criteria**: End-to-end flow completes successfully 9/10 times

## Known Limitations

### Android 10+ Background Restrictions
- Cannot start foreground service from background without user interaction
- Media button receivers may not have sufficient privileges
- Workaround: Use notification action or widget as fallback trigger

### OnePlus Watch RTOS
- Proprietary operating system
- No third-party app support
- Media controls may be limited to system apps
- Workaround: Use phone-based trigger or earbud button

### Bluetooth Audio Routing
- Consumer earbuds often lack microphone support
- SCO vs A2DP profile differences
- Workaround: Test with multiple earbud models

## Recommendations

### Immediate Actions
1. **Obtain target hardware** (Nothing Phone 3a + OnePlus Watch W301GB)
2. **Run Phase 0 tests** as documented above
3. **Verify Hermes app deep linking** capabilities

### If Watch Trigger Fails
Implement fallback trigger methods:
- Notification action: "Record Voice Command"
- Home screen widget with record button
- Earbud assistant button configuration

### If Background Recording Fails
Implement alternative architecture:
- Keep foreground service running with persistent notification
- Use notification action to start/stop recording
- Accept that true hands-free from locked phone may not be possible

## Acceptance Criteria Status

| Criterion | Status | Notes |
|-----------|--------|-------|
| 10/10 watch trigger tests | ❌ Not tested | Hardware unavailable |
| Recording acknowledgement within 2s | ❌ Not tested | Hardware unavailable |
| 9/10 commands transcribed correctly | ❌ Not tested | Hardware unavailable |
| Notification within 10s of completion | ⚠️ Partial | App logic implemented, not tested |
| 10/10 notification taps open result | ❌ Not tested | Deep linking unverified |
| No silent failures | ⚠️ Partial | Error handling implemented, not tested |
| Battery impact measured | ❌ Not tested | Requires extended testing |

## Next Steps

1. **Owner to provide target hardware** or confirm current device is acceptable
2. **Run Phase 0 verification tests** on target hardware
3. **Update COMPATIBILITY.md** with actual findings
4. **Decide go/no-go** for full implementation based on Phase 0 results
5. **Implement fallback triggers** if wrist-only hands-free proves impossible

## Files Created

- `COMPATIBILITY.md` - Hardware compatibility findings
- `app/` - Android application source
- `vps-adapter/` - VPS adapter source
- `README.md` - Project documentation
- `TEST-REPORT.md` - This file

---

**Report Generated**: 2026-11-29
**Tester**: Hermes Agent (automated)
**Hardware**: Huawei P20 (EML-L29), Android 10
**Status**: Awaiting target hardware for verification
