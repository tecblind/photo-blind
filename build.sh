#!/bin/bash
# Build and sign Photoblind. Usage: KS=/path/keystore.jks PWFILE=/path/passfile ./build.sh OUT.apk
# Needs: JDK 17 (javac), Android SDK build-tools 34.0.0 + platform android-34 under $SDK.
set -e
SDK=${SDK:-$HOME/sdk}; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
rm -rf out && mkdir -p out/classes
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 34
javac -encoding UTF-8 --release 8 -cp $AJ -d out/classes src/com/hassan/murshid/MainActivity.java
$BT/d8 --release --min-api 29 --lib $AJ --output out out/classes/com/hassan/murshid/*.class
cp out/base.apk out/app.apk && (cd out && zip -q app.apk classes.dex)
$BT/zipalign -f 4 out/app.apk out/aligned.apk
export PW=$(cat "$PWFILE")
$BT/apksigner sign --ks "$KS" --ks-pass env:PW --key-pass env:PW --out "$1" out/aligned.apk
$BT/apksigner verify --print-certs "$1" | sed -n 2p   # must be 699519887aaa9596e8156ccc3f51e51a4e91a2e787112408c7038c9b27246d0a
