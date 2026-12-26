# LANE 0.2.0 verification
**Release gate: Android runtime and distribution signing continuity pending.** No physical devices have been tested. Browser screenshots show the actual production web UI against synthetic local files, not a real user's storage.

| Check | Evidence / result |
|---|---|
| Design prototype | Playwright Chromium: desktop history, device switching, tree, search & grid; phone 360px, tablet 800px, Deck-sized 1280px layouts. |
| Protocol and storage | JVM: PIN, Host/Origin, scope, path escape, protected folders, authentication, logout, read-only, exact byte ranges, full download. |
| File opening logic | JVM: MIME, bounded range cache, 64-bit offset, malformed ranges, read-only semantics. Actual Android handler/URI permission still requires runtime verification. |
| State & API | JVM: navigation branch semantics, same-peer restore, peer/session isolation, global filtering, sorting, folder-only listing, invalid and duplicate queries. |
| Actual web UI | Chromium: login, real filesystem-backed data, back/forward/up/refresh, tree, breadcrumb, pagination (215 files), filter across pages, grid, byte-for-byte download; compact drawer. |
| Update policy | JVM: exact asset name and public repo URL, version comparison, HTTPS host allowlist, digest shape. APK build checks signing certificate; a disposable same-signer emulator upgrade passed; distribution signer continuity and the in-app installer flow remain unverified. |
| Android runtime | AOSP Android 16/API 36 booted under software emulation. A disposable same-signer 0.1.4 → 0.2.0 in-place installation succeeded and the app rendered its Files screen. System UI and launcher ANRs interrupted interactive UI automation. Android instrumentation reached native login, folder enumeration, HEAD and exact HTTP byte-range reads through a test-only fixture transport. The first content-URI attempt reproduced `FileNotFoundException: Not a whole file`; provider changed to whole-file descriptor semantics (unknown declared asset length, known proxy size). Fixed Android runtime regression is pending. No physical-device claims. |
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
