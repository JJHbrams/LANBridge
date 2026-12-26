#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/test
java -m jdk.compiler/com.sun.tools.javac.Main -d build/test src/main/java/io/lanbridge/BridgeServer.java src/main/java/io/lanbridge/FileStore.java tests/BridgeServerTest.java src/main/java/io/lanbridge/UpdatePolicy.java tests/FileStoreTest.java tests/UpdatePolicyTest.java tests/NativeHttpFlowTest.java
java -cp build/test io.lanbridge.BridgeServerTest
java -cp build/test io.lanbridge.FileStoreTest
java -cp build/test io.lanbridge.UpdatePolicyTest
java -cp build/test io.lanbridge.NativeHttpFlowTest
