![LANE — Local network explorer](assets/banner.jpg)

**English** · [한국어](README.ko.md) · [Releases](https://github.com/JJHbrams/LANBridge/releases)

# One file workspace across your devices

LANE (formerly LAN Bridge) shares files from an Android phone or tablet directly over your local network. Browse on another Android device with the native explorer, or open the sharing address in a desktop browser. Originals remain read-only. No relay or cloud storage is required.

> **0.2.1:** flat tabs and folder tree, lazy local image/video thumbnails, and format-specific file icons in native Android and web. See [current verification](docs/0.2.1-verification.md). The same fixed signer as 0.2.0 is used; 0.2.0 can update in place. Legacy 0.1.x requires a one-time reinstall.

### Browser explorer

![Actual 0.2.1 preview grid, synthetic fixtures](docs/screenshots/web-preview-grid.png)

*Production browser UI with synthetic JPEG preview responses and format marks, not personal photos or a design mock.*

![Actual production browser explorer, synthetic test storage](docs/screenshots/web-desktop.png)

*Actual application code served by the local BridgeServer with synthetic test files.*

<details>
<summary>Phone-sized browser layout</summary>

<img src="docs/screenshots/web-mobile.png" width="360" alt="Actual compact production browser explorer">

</details>


### Android native explorer

![Actual 0.2.1 Android native preview grid](docs/screenshots/android-preview-grid.png)

| Phone: file list | Phone: collapsible folder tree |
|---|---|
| <img width="275" src="docs/screenshots/android-phone.png" alt="Actual production Android file list"> | <img width="275" src="docs/screenshots/android-tree.png" alt="Actual production Android folder tree"> |

![Actual native expanded-width explorer](docs/screenshots/android-tablet.png)

*Actual Android API 36 emulator View captures from instrumentation, with synthetic storage. These are not physical-device or template images.*


## What it does

| Feature | Behavior |
|---|---|
| File workspace | Collapsible lazy folder tree, breadcrumb, back/forward, up, home, refresh; list/grid, folder-scoped search and sorting. |
| Media thumbnails | Generated on the sharing Android device as bounded JPEGs, requested lazily for visible media. Unsupported/older-host items retain format icons; no original image/video download for thumbnails. |
| Android connection | Saved, separately managed authenticated connections; reopen a workspace without re-entering its code while the server session remains valid. |
| File open | Android uses compatible installed apps through read-only, seekable content URIs. Browser supports common media previews or download; compatibility depends on browser/installed apps. |
| Sharing | Entire accessible shared storage by default (permission required), or choose a single local folder. System and protected app storage are excluded. |
| Desktop access | Use the sharing address in a browser on Windows or Linux/SteamOS; no desktop installation needed. |
| Updates | Manually check public GitHub releases. No PAT; verify SHA-256, package ID, version and signing certificate before opening system installer. |

## Quick start

1. Install the verified APK from [GitHub Releases](https://github.com/JJHbrams/LANBridge/releases). For 0.1.x users, record needed settings and reinstall once when migrating to 0.2.0.
2. On the sharing Android device, open **Share** (공유), choose the network and share scope, and start sharing. Explicitly grant the Android storage permission if you choose whole shared storage.
3. On another Android device, open **Devices** (기기), discover the server or enter its IPv4 address. Enter the displayed 8-digit connection code. Explore saved sessions in **Files** (파일).
4. On Windows or Linux, open the address displayed by the sharing device in a browser, enter the same code, then explore and download.
5. Stop sharing when finished.

### Security and compatibility

- Share only on a trusted private Wi-Fi/hotspot. Traffic is HTTP, not encrypted. An unlock code is not TLS.
- This is a read-only file browser, **not** SMB/WebDAV, an internet server, filesystem mount, synchronization tool or remote device controller.
- The host scope is restricted to accessible shared storage; Android/data, Android/obb, system files and app-private files are not shared.
- Discovery depends on network multicast and device isolation. If discovery is blocked, use the displayed local IP. Some hotspot/router configurations may prevent direct communication.
- Android APK updates require the same signer and package ID (`io.lanbridge`); the 0.1.x APKs use a different certificate from 0.2.0 and cannot be updated in place. This one-time migration requires reinstalling; saved connections/settings will be removed. 0.2.1 and future releases use the pinned 0.2.0 signer with increasing Android versionCode.
- Android 11+ is the declared minimum SDK; Galaxy Fold5, Tab S8 Ultra, Windows 11, and SteamOS are target devices, not a certified hardware compatibility list.

## Architecture

```mermaid
flowchart LR
    A["Android sharing host"] --> B["Scoped read-only storage"]
    A --> C["Local HTTP server / PIN authentication"]
    C --> D["Native Android explorer"]
    C --> E["Desktop/mobile browser explorer"]
    D --> F["MIME / seekable content URI"]
    E --> G["Browser previews / downloads"]
    D -. manual update .-> H["Public GitHub releases"]
```

The server binds to the selected local interface. Folder and file IDs are opaque, with bounded listing and explicit authorization. Authentication and file navigation state are separate.

## Development

```sh
./test.sh
./build.sh --dev
# With Playwright and Chromium installed:
CHROMIUM_PATH=/path/to/chromium python tests/browser_login.py build/test
CHROMIUM_PATH=/path/to/chromium python tests/browser_explorer.py
CHROMIUM_PATH=/path/to/chromium python tests/browser_previews.py
python3 tests/upgrade_gate.py
```

Build: JDK 21; Android SDK platform 36 and Build Tools 35.0.0. Development builds use `dist/dev/`; only the default development build may create a local test key. Release builds require the existing distribution keystore and verify its pinned certificate before and after signing. See [release signing and verification](docs/release-signing.md). Never commit signing material or authentication tokens.

- [Product design and acceptance criteria](docs/design/0001-unified-explorer.md)
- [Verification evidence and limitations](docs/verification.md)
- [Android runtime regression](tests/android-runtime/README.md)
- [Interactive design prototype](design/prototype/index.html) (synthetic data only; not the shipped product)

The repository retains its original URL and Android package ID to preserve update continuity.
