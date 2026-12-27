# LANE 0.2.0 verification

**Release gate: API 36 emulator functional checks passed; the one-time distribution-key migration and real-device validation are tracked separately.** No physical Galaxy Fold, Galaxy Tab, Windows or SteamOS device was tested. See GitHub Releases for publication status.

## Results (2026-12-27)

| Check | Evidence / result |
|---|---|
| Product design | 12 acceptance criteria; interactive synthetic-data prototype verified in Chromium: desktop navigation/history, device switching, tree/search/grid; 360px phone, 800px tablet, 1280px Deck-sized layouts. |
| JVM regression | **85 assertions passed** on a restored clean source checkout and again after the final Android changes: storage scope, authentication, Host/Origin, exact range/download, navigation history, workspace isolation, global filtering and sorting, MIME and update policy. |
| Actual production web | Real Chromium: PIN login (unauthenticated 403 then authenticated 200), nested folders, back/forward/up/refresh, tree, breadcrumb, 215-file pagination, search across pages/grid, exact download; compact mobile drawer. Not mock screenshots. |
| Android installation | AOSP Android 16/API 36 emulator booted using software CPU emulation. Installed 0.1.4 then 0.2.0 with the **same disposable test signer**; APK upgrade succeeded, package `io.lanbridge`, versionCode 6, versionName 0.2.0. This does **not** establish upgrade compatibility with an earlier publicly distributed signer. |
| Native Android client | Actual app instrumentation using synthetic fixture transport: login, folder enumeration, HEAD length, exact HTTP Range, Android StorageManager proxy file descriptor seek, write refusal, separate saved peer session/disconnect. |
| External file opening | Separate installed test reader received a read-only content URI grant, sought to a nonzero offset, read the expected bytes and refused write access. Actual Android framework test, not JVM simulation. Unsupported codecs and real installed players remain untested. |
| Native Android explorer | Actual View click handlers on narrow and expanded Android surfaces: restore authenticated root, folder navigation, back/forward/up, collapsible lazy-loaded tree and tree navigation, list/grid toggle, current-folder search, close/reopen restores folder. Expanded-width side tree verified. UI captures below use actual production app views with synthetic data, not a mock. |
| Android sharing host | Actual foreground ShareService and granted all-files access on disposable emulator, local interface URL/PIN, unauthenticated access denied, PIN authentication, list/access synthetic shared file and exact byte content, sharing stopped. |
| Update policy | Anonymous public GitHub releases GET succeeded and published assets had digest metadata. JVM verifies exact URL and asset name, semver ordering, HTTPS host restrictions and digest shape. In-app Android install dialog and the distribution-signing continuity remain pending. |

## Distribution signer gate (additional check)

The actual public 0.1.3 APK and privately supplied 0.1.4 APK were both re-verified with Android Build Tools 35.0.0. They have the same single certificate fingerprint. The release-only gate now rejects missing or mismatching keys and only exposes a release artifact after verification. See [release signing and verification](release-signing.md). This was the historical pre-migration check. The original private key was not recovered; the owner approved a one-time migration to a new pinned signer. See [current release signing](release-signing.md). Earlier distributed APKs cannot be upgraded in place to the new signer.

## Android 17 / API 37 compatibility attempt

Official Samsung reference firmware for the [Korean Galaxy Z Fold5](https://doc.samsungmobile.com/SM-F946N/027119230818/kor.html) is Android 17; [Galaxy Tab S8 Ultra](https://doc.samsungmobile.com/SM-X906N/021904220311/kor.html) reference firmware is Android 16. Actual owner-device versions are unverified. An AOSP Android 17/API 37 emulator booted and installed the unchanged target-SDK-36 app and instrumentation. An authenticated live resize and host-sharing regression was attempted, but the virtual Wi-Fi did not acquire an IPv4 address, and production local-network validation refused the fixture. The new resize regression compiles; the transition and sharing remain **unverified on API 37**. See [attempt results](android17-runtime-results.txt) and the [test instructions](../tests/android-runtime/README.md).

The app retains target SDK 36. [Android local network permission documentation](https://developer.android.com/privacy-and-security/local-network-permission) distinguishes OS version from target SDK: Android 17 enforcement of the new permission applies to apps targeting 37+, not target-36 apps with INTERNET. This does not establish physical network or player compatibility.

## Runtime defect found and fixed

The initial Android instrumented URI-open test reproduced `FileNotFoundException: Not a whole file`: the provider returned an AssetFileDescriptor with a bounded declared length, causing ContentResolver.openFileDescriptor to reject it. The fix represents the entire proxy descriptor with `UNKNOWN_LENGTH`, while preserving actual file size through the proxy and metadata. The fixed app was installed again and passed both native seek and a separate installed reader's read-only URI test. Narrow and expanded Android View navigation plus Android host sharing were rerun after the final toolbar layout refinements.

## Evidence and limitations

[Recorded Android regression output](android-runtime-results.txt).

- Android client instrumentation used a **test-only transport** for the sandboxed emulator's unreachable host TCP alias (ADB reverse plus a destination-specific guest test route, reverted afterwards; loopback fixture Host/Origin translated). Production app authentication, local-address checks and file-range implementation were not relaxed. This proves Android client/descriptor integration; it does not certify two physical devices on Wi-Fi or hotspot.
- Android launcher/System UI ANRs during CPU-only emulation disrupted ordinary UI automation. The Android navigation regression therefore exercised actual production View handlers in the running app and captured its actual decor view. These are not simulated physical touch gestures or app-store/device compatibility guarantees.
- Android host-service validation did use the production server bound to the emulator's actual local interface, with a temporary synthetic file; no real user's files were read.
- Remaining: real Fold5/Tab S8 Ultra, Windows 11 and SteamOS use, multicast discovery and hotspot interoperability, actual media-player compatibility, physical input/rotation and in-app updater installation dialog.
- The earlier pre-icon compiled **unsigned** aligned candidate (not installable) has SHA-256 `988fff9954b432102c79a0d23d152c1e08af4d0a1274645af9d60ce265cdf961`. Its ZIP entries are byte-identical to the emulator-test-signed build. This records the earlier candidate only. The final release is built from the current source and verified against the new distribution certificate. No test signing key is distributed.

## Actual Android views

| Narrow explorer | Narrow folder tree |
|---|---|
| <img width="275" src="screenshots/android-phone.png" alt="Actual native explorer, synthetic files"> | <img width="275" src="screenshots/android-tree.png" alt="Actual native tree, synthetic files"> |

![Expanded native explorer](screenshots/android-tablet.png)

## Reproduce

```sh
./test.sh
CHROMIUM_PATH=/path/to/chromium python tests/prototype_browser.py
CHROMIUM_PATH=/path/to/chromium python tests/browser_login.py build/test
CHROMIUM_PATH=/path/to/chromium python tests/browser_explorer.py
./build.sh --dev
./tests/build_android_runtime.sh
```

Browser tests require Python Playwright and local Chromium. Android build requires JDK 21, official platform 36 and Build Tools 35.0.0. See [Android runtime regression instructions](../tests/android-runtime/README.md) for disposable-emulator-only test setup.
