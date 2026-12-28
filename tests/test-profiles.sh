#!/usr/bin/env bash
# Run after build.sh. This test has no Bluetooth or network permission.
set -eu
cd "$(dirname "$0")/.."
serial=${1:?Pass the serial of an Android 7 test phone}
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
bt=$sdk/build-tools/35.0.0
jar=$sdk/platforms/android-35/android.jar
dir=build/probe
mkdir -p $dir/classes $dir/dex
cat > $dir/AndroidManifest.xml <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="fr.pixelstudio.profilestest" android:versionCode="1">
 <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="28"/>
 <application android:label="Pixel Studio Profiles Test" android:allowBackup="false">
 <receiver android:name="fr.pixelstudio.community.Routine" android:exported="false"/>
 <receiver android:name="fr.pixelstudio.community.ProfilesProbe" android:exported="true"/>
 </application>
</manifest>
XML
javac --release 8 -cp build/classes:$jar -d $dir/classes tests/ProfilesProbe.java
$bt/d8 --min-api 24 --lib "$jar" --output $dir/dex $dir/classes/fr/pixelstudio/community/*.class build/dex/classes.dex
$bt/aapt package -f -M $dir/AndroidManifest.xml -I "$jar" -A assets -F $dir/raw.apk
(cd $dir/dex && zip -q ../raw.apk classes.dex)
$bt/zipalign -f 4 $dir/raw.apk $dir/aligned.apk
$bt/apksigner sign --ks build/preview.jks --ks-pass pass:android --out $dir/test.apk $dir/aligned.apk
$bt/aapt dump permissions $dir/test.apk

device(){ adb -s "$serial" "$@"; }
package=fr.pixelstudio.profilestest
receiver="$package/fr.pixelstudio.community.ProfilesProbe"
if device shell pm path "$package" | grep -q '^package:'; then
    echo "Another test installation exists. Leaving it unchanged."
    exit 1
fi
device install "$dir/test.apk" | grep -q 'Success'
trap 'device uninstall "$package"' EXIT
start=$(device shell am broadcast --include-stopped-packages -n "$receiver")
echo "$start"
grep -q 'PASS modes' <<< "$start"
sleep 6
result=$(device shell am broadcast -n "$receiver" --ez verify true)
echo "$result"
grep -q 'PASS timer' <<< "$result"
