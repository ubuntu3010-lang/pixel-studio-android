"""Fail closed if demo inputs or APK contents differ from the reviewed public build."""
import hashlib
from pathlib import Path
import re
import sys
import zipfile

root = Path(__file__).resolve().parents[1]
src = root / "src/fr/pixelstudio/community"
apk = Path(sys.argv[1]) if len(sys.argv) > 1 else root / "build/PixelStudio.apk"
# Update these only after reviewing changes to the sample data.
reviewed = {
    root / "assets/planning.js": "bf2d04fceedc691173d521d2ae35b1d710834bd13901bbedd9c65282b3f637f1",
    root / "assets/lessons.json": "0a3d409bb361a72d42008cda7ef0b27d6bd000d97d380858cbbb5bf739b9162c",
    root / "assets/transitions.json": "12fb8b02f48b05f4f332bf2421a4b338bce59b84fdb4459940813090e02116c8",
    src / "SchoolWeek.java": "3ca676d37852646da110c634f6ec49dadfee1df7b00e9868d8c3897ae6411acc",
    src / "Weather.java": "aca38b23bcc2222a059b024a03cff33f92b99ec03bb6bd679e9ee553b4876368",
}
for path, digest in reviewed.items():
    if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
        sys.exit("Review demo input before distribution: " + path.name)

assets = {"assets/" + s for s in """
Lato-Bold.ttf Lato-Regular.ttf Lato-LICENSE.txt backup.js bluetooth.js categories.js
direct.js display.js drawing.js filters.js i18n.js index.html languages.txt lessons.json
navigation.js planning.js priorities.js settings.js studio.css studio.js transitions.json
""".split()}
expected = assets | {"classes.dex", "resources.arsc", "AndroidManifest.xml",
                     "res/drawable/pixel.xml", "res/raw/isrg_x1.pem", "res/xml/network_security.xml"}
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
    if b"ProfilesProbe;" in dex or b"fr/pixelstudio/community/Main;" not in dex:
        sys.exit("Unexpected test or non-community bytecode")
    if (root / "build/dex/classes.dex").read_bytes() != dex:
        sys.exit("Bytecode differs from local build")
print("OK: public package, reviewed defaults, exact resources and compiled application")
