# Distribution signing

## Current gate

Release continuity is pinned to the **public certificate** in [scripts/release-cert.sha256](../scripts/release-cert.sha256). The actual public v0.1.3 APK and v0.1.4 APK previously supplied separately were independently verified by the official Android Build Tools 35.0.0 tool `apksigner verify --verbose --print-certs`. Each verifies with APK Signature Scheme v3 and exactly one signer; both report the same certificate SHA-256 digest:

```text
63dd846ead66b26e74342ba125e207df9be125be435137bd7ac0850737cf2504
```

Public v0.1.3 GitHub asset file SHA-256 (different from the certificate fingerprint): `4b583f5fd2f17e594a9e7171d2410300043248b0db3c2587e7da9f04cd994e4a`.

A certificate and an APK do not contain the private signing key. The original private key is not currently available; **distribution remains blocked**. The repository pin must not be replaced merely to make a build pass. A deliberate signing-identity migration would require owner approval, a durable protected key and a migration plan; uninstalling can delete saved peers and settings. The package name remains `io.lanbridge`.

## Build modes

```sh
./build.sh --dev
# Default behavior is also --dev. Output: dist/dev/LANBridge-<version>.apk.
# Development-only: auto-create a default local disposable key.
# If an explicit keystore path is missing, both modes fail.

# Run only with the recovered, existing distribution key and its password file.
LANBRIDGE_KEYSTORE=/secure/persistent/distribution.p12 \
LANBRIDGE_KEY_PASSWORD_FILE=/secure/persistent/password.txt \
./build.sh --release
# Output (only on successful certificate and APK verification):
# dist/release/LANBridge-0.2.0.apk
```

The release checks an existing keystore's certificate before compiling, verifies the APK signature and exact signer after signing into a temporary directory, and only then moves the verified APK to the release path. Release builds never generate a key or fall back to a developer key. If an output for the same version already exists, archive it deliberately before rebuilding. Keystore and password file must be protected and durably backed up outside the public source tree.

## Regression and publication checklist

```sh
./tests/release_signing.sh /path/to/public-0.1.3.apk /path/to/delivered-0.1.4.apk
```

The regression actually builds an isolated dev APK and tests missing-key/password rejection, unrelated-key rejection, signed-but-unrelated APK rejection, unsigned rejection, and a positive control with a disposable signer **in a temporary copy only**. It never alters the repository pin or uses a production key. See [recorded gate results](release-signing-results.txt).

Before publishing with the real recovered signing key:

1. Verify the release APK signature and signer again using `scripts/verify-release-signer.sh APK APKSIGNER`.
2. Test the actual earlier distributed APK → candidate on a disposable emulator, including saved peer/folder state. Same-disposable-key upgrades do not qualify.
3. Preserve the updater's exact tag `v0.2.0` and asset filename `LANBridge-0.2.0.apk` even though the display name is LANE.
4. Check anonymous release discovery, digest, download and in-app system installation from the **earlier** APK.
5. Keep physical-device and network/codec claims separate from emulator tests.

No release, signing-identity change, or actual distributed-APK upgrade has been completed.
