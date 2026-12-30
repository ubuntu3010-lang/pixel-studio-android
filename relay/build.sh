#!/usr/bin/env bash
# Run after the main preview build. No panel profiles, planning or network access.
set -eu
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
bt="$sdk/build-tools/35.0.0"
jar=$sdk/platforms/android-35/android.jar
[ -f build/preview.jks ] || bash build.sh
dir=$(mktemp -d build/relay.XXXXXX)
mkdir -p "$dir"/{classes,assets,res/drawable,dex}
cp assets/languages.txt "$dir/assets"
cp res/drawable/pixel.xml "$dir/res/drawable"
javac --release 8 -cp "$jar" -d "$dir/classes" relay/*.java src/fr/pixelstudio/community/{AndroidAlert,Ancs,RelayEvent,Strings}.java
"$bt/d8" --min-api 24 --lib "$jar" --output "$dir/dex" "$dir"/classes/fr/pixelstudio/community/*.class
"$bt/aapt" package -f -M relay/AndroidManifest.xml -I "$jar" -S "$dir/res" -A "$dir/assets" -F "$dir/raw.apk"
(cd "$dir/dex" && zip -q ../raw.apk classes.dex)
"$bt/zipalign" -f 4 "$dir/raw.apk" "$dir/aligned.apk"
"$bt/apksigner" sign --ks build/preview.jks --ks-pass pass:android --out build/PixelRelay.apk "$dir/aligned.apk"
"$bt/apksigner" verify build/PixelRelay.apk
"$bt/aapt" dump permissions build/PixelRelay.apk
