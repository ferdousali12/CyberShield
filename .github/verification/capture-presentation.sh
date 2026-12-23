#!/usr/bin/env bash
set -euo pipefail
adb install app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell wm size 720x1440
adb shell wm density 360
adb shell pm set-permission-flags com.example.cybershield android.permission.CAMERA user-set user-fixed || true
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb shell rm -f /sdcard/Download/cybershield-record-ready /sdcard/Download/cybershield-walkthrough.mp4
mkdir -p /tmp/cyber-demo
npx --yes firebase-tools@15 emulators:exec --config .github/verification/firebase.json --project demo-cybershield --only auth,firestore 'adb shell am instrument -w -e class com.example.cybershield.PresentationCaptureTest -e presentationCapture true com.example.cybershield.test/androidx.test.runner.AndroidJUnitRunner' &
test_pid=$!
for i in $(seq 1 100); do
  if adb shell test -f /sdcard/Download/cybershield-record-ready; then
    adb shell screenrecord --time-limit 170 /sdcard/Download/cybershield-walkthrough.mp4 &
    recorder=$!
    break
  fi
  kill -0 "$test_pid" 2>/dev/null || break
  sleep 1
done
wait "$test_pid" || true
if [[ -n "${recorder:-}" ]]; then
  adb shell pkill -INT screenrecord || true
  wait "$recorder" || true
fi
adb pull /sdcard/Android/data/com.example.cybershield/files/demo-captures/. /tmp/cyber-demo/ || true
adb pull /sdcard/Download/cybershield-walkthrough.mp4 /tmp/cyber-demo/CyberShield-1.0.6-Walkthrough.mp4 || true
adb logcat -d -s CyberShieldCapture:W
if [[ -s /tmp/cyber-demo/CyberShield-1.0.6-Walkthrough.mp4 ]]; then
  wc -c /tmp/cyber-demo/CyberShield-1.0.6-Walkthrough.mp4
fi
