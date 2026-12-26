#!/usr/bin/env bash
# Verify APK integrity AND continuity with the published distribution certificate.
set -euo pipefail
[ "$#" -eq 2 ] || { echo "Usage: $0 APK APKSIGNER" >&2; exit 2; }
PIN=$(cat "$(dirname "$0")/release-cert.sha256")
[[ "$PIN" =~ ^[0-9a-f]{64}$ ]] || { echo "Invalid release certificate pin" >&2; exit 1; }
REPORT=$(LC_ALL=C "$2" verify --verbose --print-certs "$1")
printf '%s\n' "$REPORT"
SIGNERS=$(printf '%s\n' "$REPORT" | sed -n 's/^Number of signers: //p')
CERT=$(printf '%s\n' "$REPORT" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
if [ "$SIGNERS" != 1 ] || [ "$CERT" != "$PIN" ]; then
  echo "Release signer does not match the distributed certificate; refusing release." >&2
  exit 1
fi
