# Android instrumentation regression

This test runs real Android framework calls in a **disposable** AOSP emulator or a dedicated test device. Do not run it against personal storage or a production installation.

1. Build the app and test APKs using the same disposable test certificate (not a production signing key). Install the app and `io.lanbridge.runtimecheck`.
2. Start the synthetic `ExplorerFixture` from the JVM tests. The native test expects a reachable fixture at the emulator host alias `10.0.2.2:8765`, using the displayed fixture PIN. The test-only relay in the UI smoke harness translates Host/Origin to the fixture's loopback port, since production host validation remains unchanged.
3. Run `adb shell am instrument -w -e pin <synthetic-fixture-pin> io.lanbridge.runtimecheck/io.lanbridge.RuntimeCheck`. Optional `-e external 1` launches the separately installed test reader with a read-only content URI grant. Check its log tag `LANE_TEST_READER` for the exact read/seek result.
4. Test-only ADB reverse/virtual transport routing may be necessary for sandboxed emulators that cannot reach the host service directly. Such a result verifies the Android client/descriptor integration, not physical Wi-Fi or hotspot connectivity. Revert any temporary test transport after use.

The regression verifies the API calls, including `ContentResolver.openFileDescriptor(uri, "r")`, nonzero file offset seek and byte equality, and rejects a writable descriptor. The returned AssetFileDescriptor must describe a whole file (unknown *declared asset length*); the proxy descriptor and OpenableColumns still expose its real size. A bounded AssetFileDescriptor previously raised `Not a whole file` in Android.

Build the instrumentation and reader using the SDK's aapt2, Java compiler, d8, zipalign and apksigner, with the app's compiled classes on the instrumentation compilation classpath. Use a disposable keystore local to your test machine; never commit it or its password.
