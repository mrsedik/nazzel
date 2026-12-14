#!/usr/bin/env bash
set -euo pipefail

APK=$(ls apk/*.apk | head -1)
echo "APK=$APK"
ls -lh "$APK"

adb wait-for-device
adb install -r "$APK"
adb shell pm list packages | grep nazzel

echo "--- network check"
adb shell ping -c 2 8.8.8.8 || true
adb shell ping -c 2 download.samplelib.com || true
adb logcat -c || true
adb shell am start -n com.mrsedik.nazzel/.MainActivity --es autotest_url "https://download.samplelib.com/mp4/sample-5s.mp4"

COUNT=0
for i in $(seq 1 40); do
  sleep 5
  COUNT=$(adb shell ls /sdcard/Android/data/com.mrsedik.nazzel/files/Hammel/ 2>/dev/null | wc -l || true)
  echo "check $i: files=$COUNT"
  if [ "$COUNT" -ge 1 ]; then break; fi
done

adb shell screencap -p /sdcard/home.png || true
adb pull /sdcard/home.png "home-${API_LEVEL}.png" || true
adb shell ls -l /sdcard/Android/data/com.mrsedik.nazzel/files/Hammel/ || echo NO_FILES_DIR
adb logcat -d | grep -iE "Hammel|nazzel|youtubedl|yt-dlp|Exception" | tail -80 || true

echo "downloaded files: $COUNT"
[ "$COUNT" -ge 1 ]
