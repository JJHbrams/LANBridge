#!/usr/bin/env bash
# Build a standalone APK with the official Android SDK and JDK 21. No Gradle or external libraries.
set -euo pipefail
cd "$(dirname "$0")"
if [ -d toolchain/android-36 ] && [ -d toolchain/android-15 ]; then
 PLATFORM=toolchain/android-36/android.jar
 BT=toolchain/android-15
else
 SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
 PLATFORM="$SDK/platforms/android-36/android.jar"
 BT="$SDK/build-tools/35.0.0"
fi
[ -f "$PLATFORM" ] && [ -x "$BT/aapt2" ] || { echo "Install platforms;android-36 and build-tools;35.0.0"; exit 1; }
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' src/main/AndroidManifest.xml)
mkdir -p build/{gen,res,classes,dex} dist
rm -rf build/classes build/dex; mkdir -p build/{classes,dex}
"$BT/aapt2" compile --dir src/main/res -o build/res/resources.zip
"$BT/aapt2" link -I "$PLATFORM" --manifest src/main/AndroidManifest.xml -A src/main/assets --java build/gen --min-sdk-version 30 --target-sdk-version 36 -o build/base.apk build/res/resources.zip
"$JAVA" -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$PLATFORM" -d build/classes $(find src/main/java build/gen -name '*.java')
"$BT/d8" --min-api 30 --lib "$PLATFORM" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -0 ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
# The first run creates a local development signing key; keep it to sign upgrades.
KEY="${LANBRIDGE_KEYSTORE:-$PWD/build/lanbridge-dev.p12}"
ALIAS="${LANBRIDGE_KEY_ALIAS:-lanbridge}"
if [ ! -f "$KEY" ]; then
 "$KEYTOOL" -genkeypair -keystore "$KEY" -storetype PKCS12 -alias "$ALIAS" -keyalg RSA -keysize 3072 -validity 3650 -dname "CN=LAN Bridge development"
fi
PASS_ARGS=()
if [ -n "${LANBRIDGE_KEY_PASSWORD_FILE:-}" ]; then PASS_ARGS=(--ks-pass "file:$LANBRIDGE_KEY_PASSWORD_FILE"); fi
"$BT/apksigner" sign --ks "$KEY" "${PASS_ARGS[@]}" --ks-key-alias "$ALIAS" --out "dist/LANBridge-$VERSION.apk" build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs "dist/LANBridge-$VERSION.apk"
"$BT/aapt" dump badging "dist/LANBridge-$VERSION.apk" | head -8
