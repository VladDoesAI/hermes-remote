# Hermes Remote — COMPATIBILITY.md

## Hardware Inspection Results

### ✅ Target Hardware Detected

| Item | Value | Notes |
|------|-------|-------|
| **Phone Model** | Nothing Phone (3a) | Product: AsteroidsEEA, Model: A059 |
| **Android Version** | 17 (SDK 37) | Android 17 (latest) |
| **Manufacturer** | Nothing | Confirmed target hardware |
| **Bluetooth** | ON | Multiple bonded devices |
| **ADB Access** | ✅ Connected | Full debugging available |

### Bluetooth Devices (Bonded)

| Address | Name | Type | Profile | Status |
|---------|------|------|---------|--------|
| XX:XX:XX:XX:B3:F8 | JBL TUNE110BT | BR/EDR | Headset | Available |
| XX:XX:XX:XX:A2:B1 | O2 pods+ | BR/EDR | Headset | Available |
| XX:XX:XX:XX:06:95 | JBL JR POP | BR/EDR | Headset | Available |
| **XX:XX:XX:XX:13:F0** | **OnePlus Watch 13F0** | **DUAL** | **BR/EDR + LE** | **✅ Paired** |
| XX:XX:XX:XX:E3:AF | JBL Clip 4 | BR/EDR | Headset | Available |
| XX:XX:XX:XX:89:38 | JBL WAVE BUDS | BR/EDR | Headset | Available |
| XX:XX:XX:XX:90:53 | JBL LIVE PRO 2 TWS-LE | LE | Headset | Available |

**Critical Finding**: OnePlus Watch is paired and visible as `XX:XX:XX:XX:13:F0` with DUAL mode (BR/EDR + LE).

### Hermes Mobile App

| Property | Value | Notes |
|----------|-------|-------|
| **Package** | ai.nousresearch.hermes.mobile | Official Hermes mobile app |
| **Version** | Latest (from package dump) | Not specified in output |
| **Deep Link Schemes** | ✅ **hermes:** | Scheme detected |
| **Deep Link Schemes** | ✅ **hermesagent:** | Scheme detected |
| **Main Activity** | .LauncherOriginal | LAUNCHER intent filter |
| **Assist Action** | ✅ Supported | android.intent.action.ASSIST |

**Deep Link Details:**
```
Scheme: "hermes"
  Authority: "connections"
  Path: /done
  Action: android.intent.action.VIEW
  Categories: DEFAULT, BROWSABLE
  Target: ai.nousresearch.hermes.mobile/.MainActivity

Scheme: "hermesagent:"
  Action: android.intent.action.VIEW
  Categories: DEFAULT, BROWSABLE
  Target: ai.nousresearch.hermes.mobile/.MainActivity
```

**Status**: ✅ Deep linking IS supported via `hermes://` and `hermesagent://` schemes.

### Media Session Status

**Active Sessions:**
- Spotify (active, PAUSED state)
- BluetoothMediaBrowserService (inactive, ERROR state - "Bluetooth audio disconnected")
- com.nothing.hearthstone (active, NONE state)
- com.suno.android (active, NONE state)
- Google Cast (inactive)

**Global Priority Session**: com.android.server.telecom/HeadsetMediaButton/1
- Owner: System (UID 1000)
- Package: com.android.server.telecom
- Usage: USAGE_VOICE_COMMUNICATION
- Active: false

**Media Key Handling**:
- Last MediaButtonReceiver: YouTube
- Media button session: null (no active media session claiming buttons)
- Bluetooth module registered as OnMediaKeyEventSessionChangedListener

### Audio System Status

**Current Audio Routing:**
- All streams currently routed to **speaker(2)**
- No Bluetooth audio devices currently connected
- Device IDs available: earpiece(1), speaker(2)

**Note**: Bluetooth devices appear in bonded list but may not be actively connected for audio.

## Phase 0 Test Results

### 0A. Watch Trigger - TARGET HARDWARE AVAILABLE ✅

**Status**: ⚠️ **READY FOR TESTING**

**Hardware Confirmed:**
- ✅ Nothing Phone (3a) - Android 17 (SDK 37)
- ✅ OnePlus Watch 13F0 - Paired, DUAL mode (BR/EDR + LE)
- ✅ Multiple Bluetooth earbuds available

**Test Required:**
```bash
# 1. Verify watch media controls work with phone
# Open Spotify or YouTube Music, play media
# Press watch controls (play/pause/next/previous)
# Expected: Media app responds

# 2. Test with screen locked
# Lock phone, press watch controls
# Expected: Media app responds (may require unlock for some apps)

# 3. Check if MediaSession callbacks reach foreground apps
# Install Hermes Remote test APK
# Start MediaSession in app
# Press watch controls
# Check logcat: adb logcat | grep -i "media\|session\|key"
```

**Android 17 Considerations:**
- Android 17 (SDK 37) has stricter background restrictions
- Foreground service required for RECORD_AUDIO
- Media button receivers may need FOREGROUND_SERVICE_MICROPHONE permission
- Watch may send media keys as Bluetooth HID events

### 0B. Microphone - TARGET HARDWARE AVAILABLE ✅

**Status**: ⚠️ **READY FOR TESTING**

**Available Earbuds:**
- JBL TUNE110BT (BR/EDR)
- O2 pods+ (BR/EDR)
- JBL JR POP (BR/EDR)
- JBL WAVE BUDS (BR/EDR)
- JBL LIVE PRO 2 TWS-LE (LE)

**Test Required:**
```bash
# 1. Test earbud microphone recording
adb shell am start -n com.hermes.remote/.MainActivity
# Grant permissions, start recording
# Speak into earbuds
# Expected: Audio captured, intelligible

# 2. Test with phone locked
# Lock phone, trigger recording from app
# Speak into earbuds
# Expected: Audio captured (requires foreground service)

# 3. Test Bluetooth audio routing
adb shell dumpsys audio | grep -i "bt_sco\|bt_a2dp\|bluetooth"
```

**Android 17 Restrictions:**
- RECORD_AUDIO permission required
- FOREGROUND_SERVICE permission with type="microphone" required
- Cannot start recording from background without user interaction
- Media button may not be sufficient to start foreground service

### 0C. Hermes Backend - VERIFIED ✅

**Status**: ✅ **DEEP LINKING SUPPORTED**

**Findings:**
- ✅ Hermes mobile app installed (ai.nousresearch.hermes.mobile)
- ✅ Deep link schemes: `hermes://` and `hermesagent://`
- ✅ MainActivity handles VIEW intents for both schemes
- ✅ BROWSABLE category allows web links to open app

**Deep Link Usage:**
```kotlin
// To open Hermes app to a specific session:
val intent = Intent(Intent.ACTION_VIEW, Uri.parse("hermes://connections/done"))
startActivity(intent)

// Or for hermesagent scheme:
val intent = Intent(Intent.ACTION_VIEW, Uri.parse("hermesagent://..."))
startActivity(intent)
```

**Note**: The exact path structure for sessions is unknown. The detected filter shows:
- Scheme: `hermes`
- Authority: `connections`
- Path: `/done`

This may be for a specific feature (connections). Additional intent filters may exist for sessions.

**Action Required:**
- Test if `hermes://` URLs open the app
- Determine session deep link format
- Verify if session IDs can be passed via deep link

## Go/No-Go Decision

**Status**: ⚠️ **READY FOR PHASE 0 TESTING ON TARGET HARDWARE**

All target hardware is connected and accessible:
- ✅ Nothing Phone (3a) - Android 17
- ✅ OnePlus Watch 13F0 - Paired
- ✅ Multiple Bluetooth earbuds
- ✅ Hermes mobile app with deep linking

**Critical Tests to Run:**

### Test 1: Watch Media Control Detection (5 min)
1. Play media in Spotify/YouTube Music
2. Press OnePlus Watch controls
3. Verify media app responds
4. **Pass**: Controls work with screen on and off

### Test 2: MediaSession Callback Reception (10 min)
1. Install Hermes Remote APK
2. Start app, create MediaSession
3. Press watch controls
4. Check logcat for callbacks
5. **Pass**: App receives media key events

### Test 3: Bluetooth Microphone Recording (10 min)
1. Connect JBL TUNE110BT or similar
2. Start recording in Hermes Remote
3. Speak into earbuds
4. Verify audio captured
5. **Pass**: Intelligible recording

### Test 4: Locked-Phone Recording (10 min)
1. Lock phone
2. Trigger recording from watch
3. Speak into earbuds
4. Verify audio captured
5. **Pass**: Recording works from locked state

### Test 5: Hermes Deep Link (5 min)
1. Open browser on phone
2. Navigate to: `hermes://connections/done`
3. Verify Hermes app opens
4. **Pass**: Deep link works

## Owner-Assisted Test Commands

### For Watch Trigger Testing:
```bash
# Monitor media key events
adb logcat | grep -i "media\|session\|key\|button"

# Check active media sessions
adb shell dumpsys media_session

# Check Bluetooth connection state
adb shell dumpsys bluetooth_manager | grep -E "13:F0|Watch"
```

### For Audio Testing:
```bash
# Check audio routing
adb shell dumpsys audio | grep -E "Devices:|STREAM_|bt_"

# Check connected audio devices
adb shell dumpsys audio | grep -A5 "Connected devices"
```

### For Hermes Deep Link Testing:
```bash
# Test deep link
adb shell am start -W -a android.intent.action.VIEW -d "hermes://connections/done"

# Check if app opened
adb shell dumpsys activity | grep -i hermes
```

## Expected Outcomes

### Best Case (All Tests Pass)
- ✅ Watch controls trigger MediaSession callbacks
- ✅ Recording works from locked phone
- ✅ Audio captured from Bluetooth earbuds
- ✅ Deep links open Hermes app
- **Result**: Full wrist-triggered hands-free experience achievable

### Likely Case (Partial Pass)
- ✅ Watch controls work but may not trigger custom MediaSession
- ⚠️ Recording from locked phone requires foreground service already running
- ✅ Audio captured from earbuds
- ✅ Deep links work
- **Result**: Use notification action or widget as fallback trigger

### Worst Case (Minimal Pass)
- ❌ Watch controls don't trigger custom MediaSession
- ❌ Cannot start recording from locked phone
- ✅ Audio captured when app is open
- ✅ Deep links work
- **Result**: Phone-based trigger only (no wrist-triggered hands-free)

## Recommendations

1. **Test immediately** - All hardware is connected and accessible
2. **Start with Test 1** (Watch Media Control Detection) - Quickest to verify
3. **Use JBL TUNE110BT** for audio tests - BR/EDR, likely has microphone
4. **Check Android 17 documentation** for any new background restrictions
5. **Prepare fallback** - Notification action/widget for phone-based triggering

## Files Updated

- `COMPATIBILITY.md` - This file with target hardware findings
- All other files remain unchanged from initial build

---

**Last Updated**: 2026-11-30
**Hardware**: Nothing Phone (3a), Android 17, OnePlus Watch 13F0
**Status**: Ready for Phase 0 testing
