#!/usr/bin/env bash
# Construit G-Lift.apk sans Gradle (identifiant fr.gab.glift ; jusqu'à la 1.4 c'était fr.gab.carnet, signé avec une clé perdue).
# Prérequis : Java 17+, et dans SDK_DIR :
#   - build-tools 34 (aapt2, zipalign, apksigner), ex. SDK_DIR/build-tools
#   - android.jar de la plateforme 34, ex. SDK_DIR/android-34/android.jar
#   - r8.jar (D8 récent, depuis maven.google.com com.android.tools:r8)
# Clé de signature : KEYSTORE (créée au premier lancement si absente).
set -euo pipefail
cd "$(dirname "$0")"
SDK_DIR=${SDK_DIR:-../sdk}
BT=${BT:-$SDK_DIR/build-tools}
AJ=${AJ:-$SDK_DIR/android-34/android.jar}
R8=${R8:-$SDK_DIR/r8.jar}
KEYSTORE=${KEYSTORE:-../glift-release.jks}
KS_PASS=${KS_PASS:?Définis KS_PASS (mot de passe de la clé)}

rm -rf build && mkdir -p build/res build/gen build/cls build/dex
"$BT/aapt2" compile --dir res -o build/res/
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml --java build/gen build/res/*.flat --rename-manifest-package fr.gab.glift --min-sdk-version 24 --target-sdk-version 34
javac --release 8 -classpath "$AJ" -d build/cls $(find src build/gen -name '*.java')
java -cp "$R8" com.android.tools.r8.D8 --min-api 24 --lib "$AJ" --output build/dex $(find build/cls -name '*.class')
cp build/base.apk build/unsigned.apk && (cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
[ -f "$KEYSTORE" ] || keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KS_PASS" -alias glift -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=G-Lift"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out ../G-Lift.apk build/aligned.apk
echo "OK : ../G-Lift.apk"
