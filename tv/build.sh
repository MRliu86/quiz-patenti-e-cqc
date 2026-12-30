#!/bin/bash
# Quiz Patenti e CQC TV/Fire TV v0.1 — build APK firmato.
# Richiede: JDK, Android SDK (build-tools 34, platform android-34),
# keystore di firma (non incluso nel repo) e password in RELEASE_KS_PASS.
set -e
APP="$(cd "$(dirname "$0")" && pwd)"
BT="${ANDROID_HOME:?Imposta ANDROID_HOME}/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
KS="${KEYSTORE:?Imposta KEYSTORE con il percorso del keystore di firma}"
OUT="$APP/Quiz-Patenti-e-CQC-TV-v0.1.apk"
if [ -z "$RELEASE_KS_PASS" ]; then echo "RELEASE_KS_PASS mancante" >&2; exit 1; fi
rm -rf "$APP/build"; mkdir -p "$APP/build/classes"
javac -encoding UTF-8 -source 8 -target 8 -cp "$AJ" -d "$APP/build/classes" "$APP/src/it/leonardagoro/quizpatentiecqc/tv/MainActivity.java"
"$BT/d8" --lib "$AJ" --output "$APP/build" $(find "$APP/build/classes" -name '*.class')
"$BT/aapt2" compile --dir "$APP/res" -o "$APP/build/res.zip"
"$BT/aapt2" link -o "$APP/build/unsigned.apk" -I "$AJ" --manifest "$APP/AndroidManifest.xml" -A "$APP/assets" "$APP/build/res.zip" --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 0.1
cd "$APP/build" && zip -q unsigned.apk classes.dex
"$BT/zipalign" -f 4 "$APP/build/unsigned.apk" "$APP/build/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass env:RELEASE_KS_PASS --key-pass env:RELEASE_KS_PASS --out "$OUT" "$APP/build/aligned.apk"
"$BT/apksigner" verify "$OUT" && echo "APK_OK $OUT"
