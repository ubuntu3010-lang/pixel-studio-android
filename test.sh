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
