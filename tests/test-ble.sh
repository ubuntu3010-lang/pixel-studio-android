#!/bin/bash
set -eu
cd "$(dirname "$0")"
cd ..
src=src/fr/pixelstudio/community
mkdir -p build/ble-tests
# Run the same state machine against the virtual radio and its deterministic clock.
sed '/^import android\./d;s/return Calendar.getInstance(TimeZone.getDefault());/Calendar t=Calendar.getInstance(); t.setTimeInMillis(Handler.now); return t;/' "$src/PanelLink.java" > build/ble-tests/PanelLink.java
sed '/^import android\./d' "$src/PanelHealth.java" > build/ble-tests/PanelHealth.java
javac --release 8 -d build/ble-tests build/ble-tests/PanelLink.java build/ble-tests/PanelHealth.java "$src"/{DisplayWindow,LinkPolicy,PanelProfile,PanelWire,PixelFrame,NightLight}.java tests/ble/{Radio,Reconnect,SavedStartup,NightTransfer,LostConnection,HealthTest,OutageTest,PeripheralReturnTest,DisplayRecoveryTest}.java
java -ea -cp build/ble-tests fr.pixelstudio.community.Reconnect
java -ea -cp build/ble-tests fr.pixelstudio.community.SavedStartup
java -ea -cp build/ble-tests fr.pixelstudio.community.LostConnection

java -ea -cp build/ble-tests fr.pixelstudio.community.NightTransfer
java -ea -cp build/ble-tests fr.pixelstudio.community.NightTransfer timeout
java -ea -cp build/ble-tests fr.pixelstudio.community.NightTransfer direct
java -ea -cp build/ble-tests fr.pixelstudio.community.NightTransfer timer
java -ea -cp build/ble-tests fr.pixelstudio.community.HealthTest
java -ea -cp build/ble-tests fr.pixelstudio.community.OutageTest
java -ea -cp build/ble-tests fr.pixelstudio.community.PeripheralReturnTest
java -ea -cp build/ble-tests fr.pixelstudio.community.DisplayRecoveryTest
