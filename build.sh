#!/bin/sh
set -e
cd "$(dirname "$0")"
# SDK and KS can be set from outside (GitHub Actions does).
SDK=${SDK:-$HOME/Android/Sdk}
BT=$SDK/build-tools/36.1.0
JAR=$SDK/platforms/android-36/android.jar
# A key set from outside must exist: creating a new one would make it impossible to update the installed app.
[ -z "$KS" ] || [ -s "$KS" ] || { echo "Signing key not found: $KS" >&2; exit 1; }
KS=${KS:-$HOME/.android/debug.keystore}
rm -rf out && mkdir -p out/gen out/classes "$HOME/.android"
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Debug
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -o out/base.apk -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 33 --target-sdk-version 36 --java out/gen out/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -Xlint:-options -encoding utf-8 -classpath "$JAR" -d out/classes $(find src out/gen -name '*.java')
$BT/d8 --min-api 33 --lib "$JAR" --output out $(find out/classes -name '*.class')
(cd out && zip -q base.apk classes.dex)
$BT/zipalign -f 4 out/base.apk out/aligned.apk
$BT/apksigner sign --ks "$KS" --ks-pass pass:android --out out/leggimessaggi.apk out/aligned.apk
