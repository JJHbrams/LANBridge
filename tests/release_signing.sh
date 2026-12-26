#!/usr/bin/env bash
# Real SDK signing regression in a fresh, disposable build workspace.
# Arguments are known distributed APKs, not keystores or password files.
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT=$PWD
[ "$#" -ge 1 ] || { echo "Usage: $0 PUBLISHED_APK [OTHER_DISTRIBUTED_APK ...]" >&2; exit 2; }
if [ -d toolchain/android-36 ] && [ -d toolchain/android-15 ]; then
  APKSIGNER="$ROOT/toolchain/android-15/apksigner"
else
  SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
  APKSIGNER="$SDK/build-tools/35.0.0/apksigner"
fi
for apk in "$@"; do
  bash scripts/verify-release-signer.sh "$apk" "$APKSIGNER" >/dev/null
  echo "PASS: distributed APK certificate matches pin ($(basename "$apk"))"
done
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
cp -R build.sh scripts src "$TMP/"
if [ -d toolchain ]; then ln -s "$ROOT/toolchain" "$TMP/toolchain"; fi
cd "$TMP"
unset LANBRIDGE_KEYSTORE LANBRIDGE_KEY_ALIAS LANBRIDGE_KEY_PASSWORD_FILE
umask 077
openssl rand -hex 16 > "$TMP/test-password"
expect_fail() {
  local expected=$1
  shift
  if "$@" > "$TMP/rejected.log" 2>&1; then
    echo "FAIL: unexpectedly accepted: $expected" >&2; exit 1
  fi
  grep -qF "$expected" "$TMP/rejected.log" || { cat "$TMP/rejected.log" >&2; exit 1; }
  echo "PASS: $expected"
}
expect_fail "Release requires an explicitly supplied" ./build.sh --release
expect_fail "Release requires an explicitly supplied" env LANBRIDGE_KEYSTORE="$TMP/missing.p12" ./build.sh --release
expect_fail "Explicit keystore does not exist" env LANBRIDGE_KEYSTORE="$TMP/missing.p12" ./build.sh --dev
test ! -e "$TMP/missing.p12"
test ! -e "$TMP/build/lanbridge-dev.p12"
LANBRIDGE_KEY_PASSWORD_FILE="$TMP/test-password" ./build.sh --dev
DEV_APK=$(find dist/dev -maxdepth 1 -name 'LANBridge-*.apk' -type f)
test -n "$DEV_APK"
"$APKSIGNER" verify "$DEV_APK"
echo "PASS: default development build creates valid, separate dev APK"
expect_fail "Release requires a readable" env LANBRIDGE_KEYSTORE="$TMP/build/lanbridge-dev.p12" ./build.sh --release
expect_fail "Keystore certificate does not match" env LANBRIDGE_KEYSTORE="$TMP/build/lanbridge-dev.p12" LANBRIDGE_KEY_PASSWORD_FILE="$TMP/test-password" ./build.sh --release
expect_fail "Release signer does not match" bash scripts/verify-release-signer.sh "$DEV_APK" "$APKSIGNER"
test ! -d dist/release
echo "PASS: no release artifact from failed attempts"
if bash scripts/verify-release-signer.sh build/aligned.apk "$APKSIGNER" > "$TMP/rejected.log" 2>&1; then
  echo "FAIL: accepted unsigned APK" >&2; exit 1
fi
echo "PASS: unsigned APK refused"
# Positive control in this disposable copy only. The repository's real pin
# remains unchanged; this key and output are destroyed on test exit.
"$APKSIGNER" verify --print-certs "$DEV_APK" |
  sed -n 's/^Signer #1 certificate SHA-256 digest: //p' > scripts/release-cert.sha256
LANBRIDGE_KEYSTORE="$TMP/build/lanbridge-dev.p12" LANBRIDGE_KEY_PASSWORD_FILE="$TMP/test-password" ./build.sh --release
RELEASE_APK="dist/release/$(basename "$DEV_APK")"
bash scripts/verify-release-signer.sh "$RELEASE_APK" "$APKSIGNER" >/dev/null
expect_fail "Release output already exists" env LANBRIDGE_KEYSTORE="$TMP/build/lanbridge-dev.p12" LANBRIDGE_KEY_PASSWORD_FILE="$TMP/test-password" ./build.sh --release
echo "PASS: isolated synthetic signer positive control; repository pin unchanged"
