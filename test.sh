#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/test
java -m jdk.compiler/com.sun.tools.javac.Main -d build/test src/main/java/io/lanbridge/BridgeServer.java tests/BridgeServerTest.java
java -cp build/test io.lanbridge.BridgeServerTest
