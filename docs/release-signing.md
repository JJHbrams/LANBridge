# Distribution signing

## Permanent release identity from 0.2.0

The owner approved a one-time signing-identity migration after the original private key was lost. The app package remains `io.lanbridge`; every future release must match the **public certificate fingerprint** in [scripts/release-cert.sha256](../scripts/release-cert.sha256). The previous 0.1.x certificate cannot sign updates without its private key. Users of 0.1.x must reinstall once; saved connections and settings may be lost. Do not replace the new pin to make a build pass.

## Build and release from any development entry point

Codex, Dot, local CLI, IDE and other development sessions use the same repository and the same central [GitHub Actions workflow](../.github/workflows/android-release.yml). Do not copy the private signing key to each machine.

1. Commit tested code, increase Android versionCode/versionName as needed, and add version-specific release notes under `docs/releases/v<version>.md`.
2. Review/merge to main. Only main can access the restricted `lane-release` GitHub Actions environment, which stores the encrypted signing inputs as secrets.
3. Manually run **LANE Android release** on main with Publish unchecked for a verification build. The job checks the SDK, JVM/upgrade regressions, existing keystore certificate, package/version and signed APK certificate; it downloads and verifies the actual previous public APK and requires both a higher semantic version and Android versionCode. It prints the APK digest but no secret.
4. Run again with Publish selected only when release is authorized. The exact version and tag are derived from the manifest. The verified APK is uploaded as a draft; the uploaded digest is checked before publication. No existing tag or release is overwritten.
5. Check anonymous release discovery, download and APK signer. For later versions test an actual previously distributed APK signed by this pinned identity → candidate, including saved peers and folder state. Physical-device and updater installation behavior require separate verification.

The workflow is manually triggered, not a pull-request or arbitrary branch signing service. The public repository contains only code, the public certificate fingerprint, and documentation. The encrypted PKCS12 backup is in the owner's private cloud storage; its strong password is kept separately in the restricted Actions environment and password-only recovery environment. The latter is not referenced by routine workflows and has a dedicated recovery branch restriction. The backup is not useful without its password; preserve an additional offline password-manager copy if full recovery independent of the GitHub account is required. Do not publish, print or commit private credentials. For an intentional recovery, restore the encrypted backup and password in a protected owner-approved environment, export the public certificate and compare it with the existing pin **before** reconfiguring signing. Never substitute a new key.

## Local builds

```sh
./build.sh --dev
# Default behavior is also --dev. Output: dist/dev/LANBridge-<version>.apk.
# Development-only: auto-create a default local disposable key.
# If an explicit keystore path is missing, both modes fail.

# Authorized recovery/signing environments only:
LANBRIDGE_KEYSTORE=/secure/persistent/distribution.p12 \
LANBRIDGE_KEY_PASSWORD_FILE=/secure/persistent/password.txt \
./build.sh --release
# Output only after certificate verification: dist/release/LANBridge-<version>.apk
```

Release builds never create a key or fall back to a developer key. They check the existing keystore certificate before compiling, then verify APK integrity and signer before exposing a final release artifact. If an output for the same version exists, archive it deliberately before rebuilding.

## Historical baseline and regression

The actual public v0.1.3 and privately delivered v0.1.4 APKs were verified with Android Build Tools 35.0.0: v3, one signer, SHA-256 certificate fingerprint `63dd846ead66b26e74342ba125e207df9be125be435137bd7ac0850737cf2504`. See [historical gate results](release-signing-results.txt). That certificate is no longer the distribution pin. The current regression takes APKs bearing the **new** pinned certificate:

```sh
./tests/release_signing.sh /path/to/current-distribution.apk
```

It performs positive checks and negative missing-key/password, unrelated-key and unsigned-APK checks in a disposable workspace. The synthetic positive control does not use a production key.
