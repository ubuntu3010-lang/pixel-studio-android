#!/bin/bash
set -eu
cd "$(dirname "$0")"
for file in assets/*.js; do node --check "$file"; done
TZ=Europe/Paris node test-planning.js
mkdir -p build/tests
javac -d build/tests src/fr/pixelstudio/community/Ancs.java tests/AncsTest.java
java -ea -cp build/tests fr.pixelstudio.community.AncsTest
javac -d build/tests src/fr/pixelstudio/community/AlertPriority.java tests/AlertPriorityTest.java
java -ea -cp build/tests fr.pixelstudio.community.AlertPriorityTest
javac -d build/tests src/fr/pixelstudio/community/PanelProfile.java src/fr/pixelstudio/community/PixelFrame.java tests/PixelFrameTest.java
java -ea -cp build/tests fr.pixelstudio.community.PixelFrameTest
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/LedFont.java tests/LedFontTest.java
java -ea -cp build/tests fr.pixelstudio.community.LedFontTest
node tests/locked/test-preview.js
javac -d build/tests src/fr/pixelstudio/community/SchoolWeek.java tests/SchoolWeekTest.java
java -ea -cp build/tests fr.pixelstudio.community.SchoolWeekTest
javac -cp build/tests -d build/tests tests/PanelProfileTest.java
java -ea -cp build/tests fr.pixelstudio.community.PanelProfileTest
node tests/test-notification-fields.js
node tests/test-languages.js
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/PanelArt.java src/fr/pixelstudio/community/DisplayWindow.java src/fr/pixelstudio/community/LiveSession.java tests/LiveSessionTest.java
java -ea -cp build/tests fr.pixelstudio.community.LiveSessionTest
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/AndroidAlert.java tests/AndroidAlertTest.java
java -ea -cp build/tests fr.pixelstudio.community.AndroidAlertTest
javac -d build/tests src/fr/pixelstudio/community/LinkPolicy.java tests/LinkPolicyTest.java
java -ea -cp build/tests fr.pixelstudio.community.LinkPolicyTest
bash tests/test-ble.sh
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/NightLight.java tests/NightLightTest.java
java -ea -cp build/tests fr.pixelstudio.community.NightLightTest
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/RelayEvent.java tests/RelayEventTest.java
java -ea -cp build/tests fr.pixelstudio.community.RelayEventTest
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/PanelWire.java tests/PanelWireTest.java
java -ea -cp build/tests fr.pixelstudio.community.PanelWireTest
javac -cp build/tests -d build/tests src/fr/pixelstudio/community/PanelLayout.java tests/PanelLayoutTest.java
java -ea -cp build/tests fr.pixelstudio.community.PanelLayoutTest
sdkjar="${ANDROID_HOME:-$HOME/Android/Sdk}/platforms/android-35/android.jar"
if [ -f "$sdkjar" ]; then
  javac -cp "build/tests:$sdkjar" -d build/tests src/fr/pixelstudio/community/PanelStore.java tests/PanelStoreTest.java
  java -ea -cp "build/tests:$sdkjar" fr.pixelstudio.community.PanelStoreTest
fi
