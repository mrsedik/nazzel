#!/usr/bin/env bash
set -euo pipefail

APK=$(ls apk/*.apk | head -1)
echo "APK=$APK"
ls -lh "$APK"

adb wait-for-device
adb install -r "$APK"
adb shell pm list packages | grep nazzel
adb shell pm grant com.mrsedik.nazzel android.permission.WRITE_EXTERNAL_STORAGE 2>/dev/null || true

echo "--- settings screen"
adb shell am start -n com.mrsedik.nazzel/.MainActivity --es autotest_screen settings || true
sleep 8
adb shell screencap -p /sdcard/settings.png || true
adb pull /sdcard/settings.png "settings-${API_LEVEL}.png" || true
adb shell am force-stop com.mrsedik.nazzel || true
sleep 2

adb logcat -c || true
adb shell am start -n com.mrsedik.nazzel/.MainActivity --es autotest_url "https://download.samplelib.com/mp4/sample-5s.mp4"

PUBLIC=0
PRIVATE=0
for i in $(seq 1 40); do
  sleep 5
  PUBLIC=$(adb shell ls /sdcard/Movies/Hammel/ 2>/dev/null | wc -l || true)
  PRIVATE=$(adb shell ls /sdcard/Android/data/com.mrsedik.nazzel/files/Hammel/ 2>/dev/null | wc -l || true)
  echo "check $i: public=$PUBLIC private=$PRIVATE"
  if [ "$PUBLIC" -ge 1 ]; then break; fi
done

echo "--- youtube check"
adb shell am force-stop com.mrsedik.nazzel || true
sleep 2
adb shell am start -n com.mrsedik.nazzel/.MainActivity --es autotest_url "https://www.youtube.com/watch?v=aqz-KE-bpKQ"
YT=0
for i in $(seq 1 30); do
  sleep 5
  YT=$(adb shell ls /sdcard/Movies/Hammel/ 2>/dev/null | wc -l || true)
  echo "yt check $i: files=$YT"
  if [ "$YT" -ge 2 ]; then break; fi
done
adb logcat -d | grep -iE "AUTOTEST_ERROR|DOWNLOAD_FAILED|ENGINE_VERSION|ERROR:" | tail -12 || true

adb shell screencap -p /sdcard/home.png || true
adb pull /sdcard/home.png "home-${API_LEVEL}.png" || true
echo "--- public folder"
adb shell ls -l /sdcard/Movies/Hammel/ || echo NO_PUBLIC_DIR
echo "--- mediastore"
adb shell content query --uri content://media/external/video/media --projection _display_name:relative_path 2>/dev/null | tail -5 || true
adb logcat -d | grep -iE "Hammel|nazzel|youtubedl|Exception|Fatal" | tail -60 || true

echo "public files: $PUBLIC (private: $PRIVATE)"
[ "$PUBLIC" -ge 1 ]
