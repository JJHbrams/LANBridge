#!/usr/bin/env bash
# Build disposable, same-signer instrumentation and reader APKs for an emulator.
# First build the app itself with a disposable local keystore. Never use a release key here.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${LANBRIDGE_KEYSTORE:?disposable test keystore required}"
: "${LANBRIDGE_KEY_PASSWORD_FILE:?local test keystore password file required}"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-36/android.jar"
if [ -d toolchain/android-36 ] && [ -d toolchain/android-15 ]; then
 BT=toolchain/android-15
 PLATFORM=toolchain/android-36/android.jar
fi
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
[ -d build/classes ] || { echo "Build the test app first"; exit 1; }
build_one() {
 local name="$1" manifest="$2"; shift 2
 local dir="$PWD/build/android-runtime/$name"
 rm -rf "$dir"; mkdir -p "$dir/classes" "$dir/dex"
 "$BT/aapt2" link -I "$PLATFORM" --manifest "$manifest" -o "$dir/base.apk"
 "$JAVA" -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$PLATFORM:$PWD/build/classes" -d "$dir/classes" "$@"
 "$BT/d8" --min-api 30 --lib "$PLATFORM" --classpath "$PWD/build/classes" --output "$dir/dex" $(find "$dir/classes" -name '*.class')
 cp "$dir/base.apk" "$dir/unsigned.apk"
 (cd "$dir/dex" && zip -q -0 "$dir/unsigned.apk" classes.dex)
 "$BT/zipalign" -f 4 "$dir/unsigned.apk" "$dir/aligned.apk"
 "$BT/apksigner" sign --ks "$LANBRIDGE_KEYSTORE" --ks-pass "file:$LANBRIDGE_KEY_PASSWORD_FILE" --ks-key-alias "${LANBRIDGE_KEY_ALIAS:-lanbridge}" --out "$dir/$name.apk" "$dir/aligned.apk"
 "$BT/apksigner" verify "$dir/$name.apk"
 printf 'Built %s\n' "$dir/$name.apk"
}
build_one reader tests/android-viewer/AndroidManifest.xml tests/android-viewer/Reader.java
build_one instrument tests/android-runtime/AndroidManifest.xml tests/android-runtime/{RuntimeCheck,ShareCheck,NavigationCheck,ResizeCheck,ThumbnailCheck,PreviewUiCheck}.java
