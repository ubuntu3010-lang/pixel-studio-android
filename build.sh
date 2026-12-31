#!/bin/bash
set -eu
cd "$(dirname "$0")"
node schedule-build.js
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p build/classes build/dex
# Never include obsolete bytecode from a previous build.
find build/classes build/dex -type f \( -name "*.class" -o -name "*.dex" \) -delete
mkdir -p build/generated
"$bt/aapt" package -f -M AndroidManifest.xml -I "$jar" -S res -m -J build/generated
javac --release 8 -cp "$jar" -d build/classes src/fr/pixelstudio/community/*.java build/generated/fr/pixelstudio/community/R.java
"$bt/d8" --min-api 24 --lib "$jar" --output build/dex build/classes/fr/pixelstudio/community/*.class
"$bt/aapt" package -f -M AndroidManifest.xml -I "$jar" -S res -A assets -F build/raw.apk
(cd build/dex && zip -q ../raw.apk classes.dex)
"$bt/zipalign" -f 4 build/raw.apk build/aligned.apk
if [ ! -f build/preview.jks ]; then
 keytool -genkeypair -keystore build/preview.jks -storepass android -keypass android -alias preview -keyalg RSA -validity 3650 -dname CN=PixelStudioPreview
fi
"$bt/apksigner" sign --ks build/preview.jks --ks-pass pass:android --out build/PixelStudio.apk build/aligned.apk
"$bt/apksigner" verify build/PixelStudio.apk
