#!/bin/bash
set -eu
cd "$(dirname "$0")"
cd ..
src=src/fr/pixelstudio/community
mkdir -p build/ble-tests
# Keep the production state machine intact. Resolve Android imports against the virtual radio.
sed '/^import android\./d;s/android.Manifest.permission.ACCESS_COARSE_LOCATION/"scan"/g;s/android.content.pm.PackageManager.PERMISSION_GRANTED/0/g' "$src/PanelLink.java" > build/ble-tests/PanelLink.java
javac --release 8 -d build/ble-tests build/ble-tests/PanelLink.java "$src"/{LinkPolicy,PanelProfile,PanelWire,PixelFrame,NightLight}.java tests/ble/{Radio,Reconnect}.java
java -ea -cp build/ble-tests fr.pixelstudio.community.Reconnect
