# LANE 0.2.0 verification
**Release gate: pending Android runtime.** No physical devices have been tested. Browser screenshots show the actual production web UI against synthetic local files, not a real user's storage.

| Check | Evidence / result |
|---|---|
| Design prototype | Playwright Chromium: desktop history, device switching, tree, search & grid; phone 360px, tablet 800px, Deck-sized 1280px layouts. |
| Protocol and storage | JVM: PIN, Host/Origin, scope, path escape, protected folders, authentication, logout, read-only, exact byte ranges, full download. |
| File opening logic | JVM: MIME, bounded range cache, 64-bit offset, malformed ranges, read-only semantics. Actual Android handler/URI permission still requires runtime verification. |
| State & API | JVM: navigation branch semantics, same-peer restore, peer/session isolation, global filtering, sorting, folder-only listing, invalid and duplicate queries. |
| Actual web UI | Chromium: login, real filesystem-backed data, back/forward/up/refresh, tree, breadcrumb, pagination (215 files), filter across pages, grid, byte-for-byte download; compact drawer. |
| Update policy | JVM: exact asset name and public repo URL, version comparison, HTTPS host allowlist, digest shape. APK build checks signing certificate; an actual installed-app upgrade and in-app installation still need runtime verification. |
| Android runtime | AOSP Android 16/API 36 emulator started under software CPU emulation (hardware acceleration unavailable). The first installation was rejected: `device is still booting`. No native UI or physical-device claims until these gates pass. |
| Remaining target matrix | Fold5, Tab S8 Ultra, Windows 11 and SteamOS hardware, Wi-Fi/hotspot discovery and real media-app playback; not tested. |

## Reproduce

```sh
./test.sh
CHROMIUM_PATH=/path/to/chromium python tests/prototype_browser.py
CHROMIUM_PATH=/path/to/chromium python tests/browser_login.py build/test
CHROMIUM_PATH=/path/to/chromium python tests/browser_explorer.py
./build.sh
```

The browser scripts require Python Playwright and local Chromium. The Android build uses JDK 21, official platform 36, build-tools 35.0.0, and an existing signing key when upgrading.
