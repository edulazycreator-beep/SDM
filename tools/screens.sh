#!/usr/bin/env bash
# Runs ScreenshotTest at several screen sizes on a running emulator and collects the PNGs in screens/.
# Needs: app/build/outputs/apk/github/debug/app-github-debug.apk and the androidTest APK.
set -u
PKG=com.sdm.downloadmanager
APK=app/build/outputs/apk/github/debug/app-github-debug.apk
TEST_APK=$(ls app/build/outputs/apk/androidTest/github/debug/*.apk | head -1)
mkdir -p screens
adb install -r -g "$APK" && adb install -r -g "$TEST_APK" || exit 1
# name  size(px)  density
for cfg in "phone-small 720x1280 320" "phone 1080x2400 420" "phone-landscape 2400x1080 420" "tablet 1600x2560 320" "tablet-landscape 2560x1600 320"; do
  set -- $cfg
  echo "== $1 ($2 @ $3 dpi)"
  adb shell wm size "$2"; adb shell wm density "$3"
  adb shell pm clear $PKG >/dev/null
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
  sleep 3
  adb shell am instrument -w -e size "$1" -e class $PKG.ScreenshotTest $PKG.test/androidx.test.runner.AndroidJUnitRunner | tail -5
  adb pull /sdcard/Android/data/$PKG/files/screens/. screens/ >/dev/null 2>&1 || echo "no screens for $1"
done
adb shell wm size reset; adb shell wm density reset
ls screens | wc -l
