#!/bin/bash
# Build a signed Xposed module APK without Gradle (javac + d8 + aapt2 + apksigner).
set -euo pipefail
cd "$(dirname "$0")"
SDK=$HOME/Android/Sdk; BT=$SDK/build-tools/36.0.0; AJ=$SDK/platforms/android-36/android.jar
rm -rf out && mkdir -p out/classes out/dex
javac -source 8 -target 8 -Xlint:-options -cp "$AJ" -d out/classes $(find stubs src -name '*.java') 2>&1 | grep -v warning || true
# package only our own classes, not the API stubs
(cd out/classes && rm -rf de) 
$BT/d8 --min-api 26 --lib "$AJ" --output out/dex $(find out/classes -name '*.class')
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -I "$AJ" --manifest AndroidManifest.xml -A assets --min-sdk-version 26 --target-sdk-version 34 -o out/base.apk out/res.zip
(cd out/dex && zip -q ../base.apk classes.dex)
$BT/zipalign -f 4 out/base.apk out/aligned.apk
[ -f debug.jks ] || keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=a11yfix" >/dev/null 2>&1
$BT/apksigner sign --ks debug.jks --ks-pass pass:android --out a11yfix.apk out/aligned.apk
echo built a11yfix.apk
