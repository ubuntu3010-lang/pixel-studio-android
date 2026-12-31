"""Fail closed if demo inputs or APK contents differ from the reviewed public build."""
import hashlib
from pathlib import Path
import re
import sys
import zipfile
from xml.etree import ElementTree

root = Path(__file__).resolve().parents[1]
manifest = ElementTree.parse(root / "AndroidManifest.xml")
attr = "{http://schemas.android.com/apk/res/android}"
sdk = manifest.find("uses-sdk")
if sdk.get(attr+"minSdkVersion") != "24" or int(sdk.get(attr+"targetSdkVersion")) < 35:
    sys.exit("Unexpected Android compatibility range")
permissions = {p.get(attr+"name").split(".")[-1]: p for p in manifest.findall("uses-permission")}
for permission in ("BLUETOOTH", "BLUETOOTH_ADMIN", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION"):
    if permissions[permission].get(attr+"maxSdkVersion") != "30":
        sys.exit("Legacy permission must be capped at API 30")
if permissions["BLUETOOTH_SCAN"].get(attr+"usesPermissionFlags") != "neverForLocation":
    sys.exit("Scan permission must not enable location tracking")
required = {"BLUETOOTH_CONNECT", "BLUETOOTH_ADVERTISE", "POST_NOTIFICATIONS",
            "FOREGROUND_SERVICE_CONNECTED_DEVICE", "SCHEDULE_EXACT_ALARM"}
if not required.issubset(permissions) or "ACCESS_BACKGROUND_LOCATION" in permissions:
    sys.exit("Review Android permissions")
services = {s.get(attr+"name"):s for s in manifest.findall("application/service")}
for name in (".LedService", ".Iphone", ".AndroidLink"):
    if services[name].get(attr+"foregroundServiceType") != "connectedDevice" or services[name].get(attr+"exported") != "false":
        sys.exit("Review Bluetooth service "+name)
if services[".AndroidNotifications"].get(attr+"permission") != "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE":
    sys.exit("Missing system restriction on notification listener")
src = root / "src/fr/pixelstudio/community"
apk = Path(sys.argv[1]) if len(sys.argv) > 1 else root / "build/PixelStudio.apk"
# Update these only after reviewing changes to the sample data.
reviewed = {
    root / "assets/planning.js": "1f510a1c0ddf5b8d3ca593234a6b9c5fedef85a75733f1194872317c55e553cd",
    root / "assets/lessons.json": "0a3d409bb361a72d42008cda7ef0b27d6bd000d97d380858cbbb5bf739b9162c",
    root / "assets/transitions.json": "12fb8b02f48b05f4f332bf2421a4b338bce59b84fdb4459940813090e02116c8",
    src / "SchoolWeek.java": "3ca676d37852646da110c634f6ec49dadfee1df7b00e9868d8c3897ae6411acc",
    src / "Weather.java": "f17b5829f96c18daed4be9904300a0991cb2d131a0864374746eaf0f3ca79339",
}
for path, digest in reviewed.items():
    if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
        sys.exit("Review demo input before distribution: " + path.name)

assets = {"assets/" + s for s in """
Lato-Bold.ttf Lato-Regular.ttf Lato-LICENSE.txt backup.js bluetooth.js categories.js diagnostics.js
direct.js display.js drawing.js filters.js i18n.js index.html languages.txt lessons.json
creative.js workspace.js navigation.js planning.js priorities.js settings.js studio.css studio.js transitions.json
""".split()}
expected = assets | {"classes.dex", "resources.arsc", "AndroidManifest.xml",
                     "res/drawable/pixel.xml", "res/layout/studio_widget.xml",
                     "res/drawable/widget_bg.xml", "res/xml/studio_widget.xml", "res/raw/isrg_x1.pem", "res/xml/network_security.xml"}
signature = re.compile(r"META-INF/(?:MANIFEST\.MF|[A-Z0-9_-]+\.(?:SF|RSA|EC|DSA))")
with zipfile.ZipFile(apk) as z:
    names = z.namelist()
    if len(set(names)) != len(names) or z.testzip():
        sys.exit("Duplicate or corrupt entry")
    if {n for n in names if not signature.fullmatch(n)} != expected:
        sys.exit("Unexpected APK contents")
    for name in assets:
        if z.read(name) != (root / name).read_bytes():
            sys.exit("Asset mismatch: " + name)
    manifest = z.read("AndroidManifest.xml")
    if "fr.pixelstudio.community".encode("utf-16le") not in manifest:
        sys.exit("Unexpected Android package")
    dex = z.read("classes.dex")
    if any(x in dex for x in (b"ProfilesProbe;", b"CompatProbe;", b"TEST_DROP_DISCOVERY")) or b"fr/pixelstudio/community/Main;" not in dex:
        sys.exit("Unexpected test or non-community bytecode")
    if (root / "build/dex/classes.dex").read_bytes() != dex:
        sys.exit("Bytecode differs from local build")
print("OK: public package, reviewed defaults, exact resources and compiled application")
