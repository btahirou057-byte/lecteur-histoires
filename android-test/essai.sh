#!/bin/bash
# Lancé par GitHub Actions : essaie le montage, puis ouvre l'application.
P=com.tahiroubarry.histoiresvideo
(cd android && ./gradlew :app:installDebug :app:installDebugAndroidTest) || exit 1
mkdir -p essai
adb shell am instrument -w $P.test/androidx.test.runner.AndroidJUnitRunner | tee essai/resultat.txt
adb pull /sdcard/Android/data/$P/files essai/ || true
adb logcat -c
adb shell am start -W -n $P/.MainActivity
sleep 12
adb exec-out screencap -p > essai/ecran.png
adb logcat -d | grep -iE "capacitor|AndroidRuntime" | tail -60 > essai/journal.txt
grep -q "^OK (" essai/resultat.txt
