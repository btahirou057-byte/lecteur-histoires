#!/bin/bash
# Lancé par GitHub Actions : essaie le montage et l'application sur un téléphone virtuel.
P=com.tahiroubarry.histoiresvideo
(cd android && ./gradlew :app:installDebug :app:installDebugAndroidTest) || exit 1
mkdir -p essai
adb shell am instrument -w $P.test/androidx.test.runner.AndroidJUnitRunner | tee essai/resultat.txt
adb pull /sdcard/Android/data/$P/files essai/
echo "::notice title=tests::$(tr -d '\r' < essai/resultat.txt | tr '\n' ' ' | cut -c1-900)"
grep -q "^OK (" essai/resultat.txt || exit 1

which ffmpeg >/dev/null || (sudo apt-get update -qq && sudo apt-get install -y -qq ffmpeg) >/dev/null 2>&1
cd essai/files || exit 1
for f in court long parle appli; do
  [ -f $f.mp4 ] || { echo "::warning title=$f::pas de fichier"; continue; }
  erreurs=$(ffmpeg -v error -i $f.mp4 -f null - 2>&1 | head -3 | tr '\n' ' ')
  infos=$(ffprobe -v error -show_entries stream=codec_name,duration,nb_frames -of csv=p=0 $f.mp4 | tr '\n' ' ')
  silences=$(ffmpeg -hide_banner -i $f.mp4 -af silencedetect=n=-40dB:d=0.2 -f null - 2>&1 | grep -oE 'silence_(start|end): [0-9.]+' | tr '\n' ' ')
  image=$(ffmpeg -hide_banner -i $f.mp4 -i essai.mp4 -lavfi psnr=shortest=1 -f null - 2>&1 | grep -oE 'average:[^ ]+')
  echo "::notice title=$f::$infos | $silences | $image | erreurs: $erreurs"
done
