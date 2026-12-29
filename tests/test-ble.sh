#!/bin/bash
set -eu
cd "$(dirname "$0")"
cd ..
src=src/fr/pixelstudio/community
mkdir -p build/ble-tests
# Keep the production state machine intact. Resolve Android imports against the virtual radio.
sed '/^import android\./d' "$src/PanelLink.java" > build/ble-tests/PanelLink.java
javac --release 8 -d build/ble-tests build/ble-tests/PanelLink.java "$src"/{DisplayWindow,LinkPolicy,PanelProfile,PanelWire,PixelFrame,NightLight}.java tests/ble/{Radio,Reconnect}.java
java -ea -cp build/ble-tests fr.pixelstudio.community.Reconnect
