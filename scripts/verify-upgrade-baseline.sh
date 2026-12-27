#!/usr/bin/env bash
# Verify actual highest published version before any new release is published.
set -euo pipefail
cd "$(dirname "$0")/.."
[ "$#" -eq 3 ] || { echo "Usage: $0 APK VERSION BUILD_TOOLS" >&2; exit 2; }
candidate=$1; version=$2; bt=$3
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
curl -fsSL --proto '=https' --proto-redir '=https' --max-time 60 'https://api.github.com/repos/JJHbrams/LANBridge/releases?per_page=30' -o "$work/releases.json"
read -r baseline digest url < <(python3 scripts/check-upgrade.py asset "$work/releases.json") || { echo "Cannot verify published predecessor" >&2; exit 1; }
curl -fsSL --proto '=https' --proto-redir '=https' --max-time 120 "$url" -o "$work/baseline.apk"
printf '%s  %s\n' "$digest" "$work/baseline.apk" | sha256sum -c
scripts/verify-release-signer.sh "$work/baseline.apk" "$bt/apksigner"
scripts/verify-release-signer.sh "$candidate" "$bt/apksigner"
actual=$("$bt/aapt" dump badging "$work/baseline.apk" | sed -n "s/^package:.*versionName='\([^']*\)'.*/\1/p")
[ "$actual" = "$baseline" ] || { echo "Published tag and APK version do not match" >&2; exit 1; }
python3 scripts/check-upgrade.py compare "$bt/aapt" "$work/baseline.apk" "$candidate" "$version"
