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
adb install -r dist/dev/LANBridge-0.2.0.apk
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
