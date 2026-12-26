#!/usr/bin/env bash
# Build a standalone APK with the official Android SDK and JDK 21. No Gradle or external libraries.
set -euo pipefail
cd "$(dirname "$0")"
MODE="${1:---dev}"
if [ "$#" -gt 1 ] || [[ "$MODE" != --dev && "$MODE" != --release ]]; then
 echo "Usage: $0 [--dev|--release]" >&2; exit 2
fi
KEY="${LANBRIDGE_KEYSTORE:-$PWD/build/lanbridge-dev.p12}"
ALIAS="${LANBRIDGE_KEY_ALIAS:-lanbridge}"
PASSFILE="${LANBRIDGE_KEY_PASSWORD_FILE:-}"
if [ "$MODE" = --release ]; then
 # No key creation, prompt, or fallback for release builds.
 [ -n "${LANBRIDGE_KEYSTORE:-}" ] && [ -f "$KEY" ] && [ -r "$KEY" ] ||
   { echo "Release requires an explicitly supplied, existing keystore." >&2; exit 1; }
 [ -n "$PASSFILE" ] && [ -r "$PASSFILE" ] && [ -s "$PASSFILE" ] ||
   { echo "Release requires a readable nonempty password file." >&2; exit 1; }
elif [ -n "${LANBRIDGE_KEYSTORE:-}" ] && [ ! -f "$KEY" ]; then
 echo "Explicit keystore does not exist; refusing to generate a replacement." >&2; exit 1
fi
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
if [ "$MODE" = --release ]; then
 PIN=$(cat scripts/release-cert.sha256)
 [[ "$PIN" =~ ^[0-9a-f]{64}$ ]] || { echo "Invalid release certificate pin." >&2; exit 1; }
 CERT=$("$KEYTOOL" -exportcert -keystore "$KEY" -alias "$ALIAS" -storepass:file "$PASSFILE" | sha256sum)
 [ "${CERT%% *}" = "$PIN" ] ||
   { echo "Keystore certificate does not match distributed release signer." >&2; exit 1; }
fi
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' src/main/AndroidManifest.xml)
[ -n "$VERSION" ] || { echo "Missing versionName." >&2; exit 1; }
OUT_DIR=dist/dev
if [ "$MODE" = --release ]; then OUT_DIR=dist/release; fi
mkdir -p build/{gen,res,classes,dex} "$OUT_DIR"
OUT="$OUT_DIR/LANBridge-$VERSION.apk"
if [ "$MODE" = --release ] && [ -e "$OUT" ]; then
 echo "Release output already exists; archive it explicitly before rebuilding." >&2; exit 1
fi
rm -rf build/classes build/dex; mkdir -p build/{classes,dex}
"$BT/aapt2" compile --dir src/main/res -o build/res/resources.zip
"$BT/aapt2" link -I "$PLATFORM" --manifest src/main/AndroidManifest.xml -A src/main/assets --java build/gen --min-sdk-version 30 --target-sdk-version 36 -o build/base.apk build/res/resources.zip
"$JAVA" -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$PLATFORM" -d build/classes $(find src/main/java build/gen -name '*.java')
"$BT/d8" --min-api 30 --lib "$PLATFORM" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -0 ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
# Only the default local development build may create a disposable key.
if [ ! -f "$KEY" ]; then
 [ "$MODE" = --dev ] && [ -z "${LANBRIDGE_KEYSTORE:-}" ] || exit 1
 GEN_ARGS=()
 if [ -n "$PASSFILE" ]; then GEN_ARGS=(-storepass:file "$PASSFILE"); fi
 "$KEYTOOL" -genkeypair -keystore "$KEY" -storetype PKCS12 -alias "$ALIAS" -keyalg RSA -keysize 3072 -validity 3650 -dname "CN=LAN Bridge development" "${GEN_ARGS[@]}"
fi
PASS_ARGS=()
if [ -n "$PASSFILE" ]; then PASS_ARGS=(--ks-pass "file:$PASSFILE"); fi
TMP_SIGN=$(mktemp -d "$OUT_DIR/.signing.XXXXXX")
trap 'rm -rf "$TMP_SIGN"' EXIT
"$BT/apksigner" sign --ks "$KEY" "${PASS_ARGS[@]}" --ks-key-alias "$ALIAS" --out "$TMP_SIGN/candidate.apk" build/aligned.apk
if [ "$MODE" = --release ]; then
 bash scripts/verify-release-signer.sh "$TMP_SIGN/candidate.apk" "$BT/apksigner"
else
 "$BT/apksigner" verify --verbose --print-certs "$TMP_SIGN/candidate.apk"
fi
"$BT/aapt" dump badging "$TMP_SIGN/candidate.apk" | sed -n '1,8p'
# Only expose the correctly verified artifact at its final path.
mv "$TMP_SIGN/candidate.apk" "$OUT"
echo "Verified $MODE build: $OUT"
