# Android instrumentation regression

This test runs real Android framework calls in a **disposable** AOSP emulator or a dedicated test device. Do not run it against personal storage or a production installation.

1. Build the app and test APKs using the same disposable test certificate (not a production signing key). Install the app and `io.lanbridge.runtimecheck`.
2. Start the synthetic `ExplorerFixture` from the JVM tests. The native test expects a reachable fixture at the emulator host alias `10.0.2.2:8765`, using the displayed fixture PIN. The test-only relay in the UI smoke harness translates Host/Origin to the fixture's loopback port, since production host validation remains unchanged.
3. Run `adb shell am instrument -w -e pin <synthetic-fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.RuntimeCheck`. Optional `-e external 1` launches the separately installed test reader with a read-only content URI grant. Check its log tag `LANE_TEST_READER` for the exact read/seek result.
4. Test-only ADB reverse/virtual transport routing may be necessary for sandboxed emulators that cannot reach the host service directly. Such a result verifies the Android client/descriptor integration, not physical Wi-Fi or hotspot connectivity. Revert any temporary test transport after use.

The regression verifies the API calls, including `ContentResolver.openFileDescriptor(uri, "r")`, nonzero file offset seek and byte equality, and rejects a writable descriptor. The returned AssetFileDescriptor must describe a whole file (unknown *declared asset length*); the proxy descriptor and OpenableColumns still expose its real size. A bounded AssetFileDescriptor previously raised `Not a whole file` in Android.

Build the instrumentation and reader using the SDK's aapt2, Java compiler, d8, zipalign and apksigner, with the app's compiled classes on the instrumentation compilation classpath. Use a disposable keystore local to your test machine; never commit it or its password.

### Reproduce all runtime checks

Use the same disposable key for both app versions (if testing an upgrade), the instrumentation APK, and the reader. From the repository:

```sh
./test.sh
./build.sh --dev
./tests/build_android_runtime.sh
adb install -r dist/dev/LANBridge-0.2.1.apk
adb install -r build/android-runtime/instrument/instrument.apk
adb install -r build/android-runtime/reader/reader.apk
python -u tests/android-runtime/fixture_relay.py
```

In a second terminal, run the following only in a disposable AOSP **userdebug emulator**. Connect it to its virtual AndroidWifi if needed. The fixture's test code is shown in the relay terminal. If the emulator's virtual NAT cannot reach the host service, use this port-specific test transport; it does not change production app code or relax production authentication.

```sh
adb reverse tcp:8765 tcp:8765
adb shell su 0 iptables -t nat -A OUTPUT -d 10.0.2.2/32 -p tcp --dport 8765 -j DNAT --to-destination 127.0.0.1:8765
adb shell am instrument -w -e pin <fixture-pin> -e external 1 io.lanbridge.runtimecheck/io.lanbridge.RuntimeCheck
adb logcat -d -s LANE_TEST_READER
adb shell appops set io.lanbridge MANAGE_EXTERNAL_STORAGE allow
adb shell pm grant io.lanbridge android.permission.POST_NOTIFICATIONS
adb shell am instrument -w -e pin <fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.NavigationCheck
# Optional expanded-width test:
adb shell wm size 1440x900
adb shell wm density 160
adb shell am instrument -w -e pin <fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.NavigationCheck
adb shell wm size reset
adb shell wm density reset
# Revert synthetic transport prior to host-service test:
adb shell su 0 iptables -t nat -D OUTPUT -d 10.0.2.2/32 -p tcp --dport 8765 -j DNAT --to-destination 127.0.0.1:8765
adb reverse --remove tcp:8765
adb shell am instrument -w io.lanbridge.runtimecheck/io.lanbridge.ShareCheck
```

NavigationCheck drives production View click listeners and saves actual app-view captures of synthetic files to the disposable emulator Download folder. ShareCheck starts the production foreground service, authenticates over HTTP against its own local interface, checks the exact content of a temporary synthetic file and stops the service. Reader success is reported by its log tag; an instrumentation activity launch alone is not evidence of a successful read. Physical Wi-Fi discovery/hotspot, external physical devices, real codec apps, and touch/rotation interactions are separate checks.

### Live resize regression (Android 17 / API 37, target SDK 36)

The dedicated instrumentation class `ResizeCheck` exercises a real Android window-manager display size change in one live authenticated workspace, including activity recreation if Android performs it. It runs only on an explicitly marked **disposable** ranchu/goldfish emulator. It does not emulate a physical Fold5 hinge or certify Samsung firmware.

Before running, connect the emulator to its synthetic AndroidWifi network, verify that it has a usable IPv4 address on the subnet of the synthetic host, and start the fixture described above. Association alone is not sufficient: verify `adb shell ip -4 addr show wlan0` and a reachable fixture. ADB reverse alone cannot satisfy production local-subnet validation. If required, apply and later revert the fixture-only route in the previous section, without changing the production app.

```sh
adb shell am instrument -w -e disposable 1 -e pin <fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.ResizeCheck
```

The test navigates Fixture → Movies → Travel → Back, then changes the actual display from narrow to expanded and back, checking the current folder, enabled Forward action, side tree/drawer mode and unchanged session cookie before traversing Forward. It resets display overrides at exit. Do not run on a personal phone, tablet or a non-disposable emulator.

The API 37 run so far verified installation but could not start the authenticated navigation sequence because the virtual Wi-Fi lacked a usable IPv4 address. The updated test now reports this prerequisite explicitly, and compiles with the official SDK. See [Android 17 attempt results](../../docs/android17-runtime-results.txt).

### 0.2.1 native thumbnails

Run `adb shell am instrument -w io.lanbridge.runtimecheck/io.lanbridge.ThumbnailCheck` on a disposable emulator. It creates a local colored PNG and tiny synthetic blue H.264 test video, generates real Android scaled JPEG previews, checks pixels and host authentication, and verifies a flat Button has no default elevation. No personal files or network fixture required.

With an authenticated synthetic LAN fixture and virtual IPv4 interface, run `adb shell am instrument -w -e pin <fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.PreviewUiCheck` for actual client list/grid preview loading. The browser fixture supplies synthetic JPEGs on the preview endpoint to exercise transport and UI; the host decoder test separately covers actual media extraction.
