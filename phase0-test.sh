#!/bin/bash
# Hermes Remote - Phase 0 Verification Tests
# Run this on Nothing Phone (3a) with OnePlus Watch paired
# Requires: adb access, Bluetooth enabled, OnePlus Watch paired

set -e

echo "=========================================="
echo "Hermes Remote - Phase 0 Verification"
echo "=========================================="
echo ""

# Colors
RED='[0;31m'
GREEN='[0;32m'
YELLOW='[1;33m'
NC='[0m' # No Color

# Counters
PASS=0
FAIL=0
SKIP=0

# Helper functions
pass() {
    echo -e "${GREEN}[PASS]${NC} $1"
    ((PASS++))
}

fail() {
    echo -e "${RED}[FAIL]${NC} $1"
    ((FAIL++))
}

skip() {
    echo -e "${YELLOW}[SKIP]${NC} $1"
    ((SKIP++))
}

section() {
    echo ""
    echo "=========================================="
    echo "$1"
    echo "=========================================="
    echo ""
}

# Test 0A: Hardware Detection
section "0A. Hardware Detection"

echo "Checking device..."
MODEL=$(adb shell getprop ro.product.model 2>/dev/null)
SDK=$(adb shell getprop ro.build.version.sdk 2>/dev/null)
if [ "$MODEL" = "A059" ] && [ "$SDK" = "37" ]; then
    pass "Nothing Phone (3a) detected (Android 17)"
else
    fail "Unexpected device: $MODEL (SDK $SDK)"
fi

echo "Checking Bluetooth..."
BT_STATE=$(adb shell dumpsys bluetooth_manager | grep "^  state:" | head -1 | cut -d: -f2 | tr -d ' ')
if [ "$BT_STATE" = "ON" ]; then
    pass "Bluetooth is ON"
else
    fail "Bluetooth is OFF"
fi

echo "Checking OnePlus Watch..."
WATCH=$(adb shell dumpsys bluetooth_manager | grep "OnePlus Watch" | head -1)
if [ -n "$WATCH" ]; then
    pass "OnePlus Watch is paired"
else
    fail "OnePlus Watch not found"
fi

echo "Checking Bluetooth earbuds..."
JBL=$(adb shell dumpsys bluetooth_manager | grep "JBL" | head -1)
if [ -n "$JBL" ]; then
    pass "JBL earbuds available"
else
    fail "No JBL earbuds found"
fi

# Test 0B: Hermes App
section "0B. Hermes Mobile App"

echo "Checking Hermes app installation..."
HERMES_PKG=$(adb shell pm list packages | grep hermes | head -1)
if [ -n "$HERMES_PKG" ]; then
    pass "Hermes app is installed ($HERMES_PKG)"
else
    fail "Hermes app not installed"
fi

echo "Checking deep link schemes..."
SCHEMES=$(adb shell dumpsys package ai.nousresearch.hermes.mobile 2>/dev/null | grep "Scheme:" | wc -l)
if [ "$SCHEMES" -ge 2 ]; then
    pass "Deep link schemes available ($SCHEMES found)"
else
    fail "Deep link schemes not found"
fi

echo "Testing hermes:// deep link..."
adb shell am start -W -a android.intent.action.VIEW -d "hermes://connections/done" >/dev/null 2>&1
RESULT=$?
if [ $RESULT -eq 0 ]; then
    pass "hermes:// deep link works"
else
    fail "hermes:// deep link failed (exit code: $RESULT)"
fi

# Test 0C: Media Session
section "0C. Media Session"

echo "Checking active media sessions..."
SESSIONS=$(adb shell dumpsys media_session | grep "sessions:" | head -1)
if [ -n "$SESSIONS" ]; then
    pass "Media session service running"
else
    fail "Media session service not running"
fi

echo "Checking global priority session..."
PRIORITY=$(adb shell dumpsys media_session | grep "Global priority session" | head -1)
if [ -n "$PRIORITY" ]; then
    pass "Global priority session exists"
    echo "  $PRIORITY"
else
    fail "No global priority session"
fi

# Test 0D: Audio System
section "0D. Audio System"

echo "Checking audio service..."
AUDIO=$(adb shell dumpsys audio | head -1)
if [ -n "$AUDIO" ]; then
    pass "Audio service running"
else
    fail "Audio service not running"
fi

echo "Checking audio routing..."
ROUTING=$(adb shell dumpsys audio | grep "Devices:" | head -5)
if [ -n "$ROUTING" ]; then
    pass "Audio routing configured"
    echo "  Current routing:"
    echo "$ROUTING" | sed 's/^/    /'
else
    fail "Audio routing not found"
fi

# Test 1: Watch Media Control (Manual)
section "Test 1: Watch Media Control (MANUAL)"
echo "Please perform the following:"
echo "  1. Open Spotify or YouTube Music on phone"
echo "  2. Play a song"
echo "  3. Press play/pause on OnePlus Watch"
echo "  4. Note if the media app responds"
echo ""
echo -n "Did the media app respond? (y/n/s for skip): "
read answer
case $answer in
    y|Y) pass "Watch media controls work" ;;
    n|N) fail "Watch media controls don't work" ;;
    *) skip "Watch media control test skipped" ;;
esac

echo -n "Did controls work with screen LOCKED? (y/n/s): "
read answer
case $answer in
    y|Y) pass "Watch controls work with locked screen" ;;
    n|N) fail "Watch controls don't work with locked screen" ;;
    *) skip "Locked screen test skipped" ;;
esac

# Test 2: MediaSession Callback (Requires APK)
section "Test 2: MediaSession Callback (REQUIRES APK)"
echo "This test requires the Hermes Remote APK to be installed."
echo ""
echo -n "Is Hermes Remote APK installed? (y/n): "
read answer
if [ "$answer" != "y" ] && [ "$answer" != "Y" ]; then
    skip "Hermes Remote APK not installed - cannot test MediaSession callbacks"
else
    echo "Starting logcat for MediaSession events..."
    echo "Press watch controls and check for callbacks."
    echo "Press Ctrl+C to stop monitoring."
    echo ""
    adb logcat -c
    adb logcat | grep -i "media\|session\|key\|button" &
    LOGCAT_PID=$!
    echo "Monitoring... (press Enter to continue)"
    read dummy
    kill $LOGCAT_PID 2>/dev/null
    echo -n "Did you see MediaSession callbacks from watch? (y/n/s): "
    read answer
    case $answer in
        y|Y) pass "MediaSession callbacks received from watch" ;;
        n|N) fail "No MediaSession callbacks from watch" ;;
        *) skip "MediaSession callback test skipped" ;;
    esac
fi

# Test 3: Bluetooth Microphone (Manual)
section "Test 3: Bluetooth Microphone (MANUAL)"
echo "Please perform the following:"
echo "  1. Connect JBL TUNE110BT or similar earbuds"
echo "  2. Open voice recorder app"
echo "  3. Start recording"
echo "  4. Speak into earbuds"
echo ""
echo -n "Was audio captured from earbuds? (y/n/s): "
read answer
case $answer in
    y|Y) pass "Bluetooth microphone recording works" ;;
    n|N) fail "Bluetooth microphone recording failed" ;;
    *) skip "Bluetooth microphone test skipped" ;;
esac

# Test 4: Locked-Phone Recording (Manual)
section "Test 4: Locked-Phone Recording (MANUAL)"
echo "Please perform the following:"
echo "  1. Connect earbuds"
echo "  2. Lock phone"
echo "  3. Start recording from watch or app"
echo "  4. Speak into earbuds"
echo ""
echo -n "Was audio captured from locked phone? (y/n/s): "
read answer
case $answer in
    y|Y) pass "Locked-phone recording works" ;;
    n|N) fail "Locked-phone recording failed" ;;
    *) skip "Locked-phone recording test skipped" ;;
esac

# Summary
section "SUMMARY"
echo "Tests Passed: $PASS"
echo "Tests Failed: $FAIL"
echo "Tests Skipped: $SKIP"
echo ""

if [ $FAIL -eq 0 ]; then
    echo -e "${GREEN}All tests passed! Ready for implementation.${NC}"
    exit 0
elif [ $PASS -ge 3 ]; then
    echo -e "${YELLOW}Most tests passed. Review failures for workarounds.${NC}"
    exit 1
else
    echo -e "${RED}Too many failures. Investigate hardware compatibility.${NC}"
    exit 2
fi
