#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
UPSTREAM_DIR="$ROOT_DIR/upstream/VSCodroid"
APP_DIR="$UPSTREAM_DIR/android/app"

if [ ! -f "$APP_DIR/build.gradle.kts" ]; then
    echo "VSCodroid submodule is missing. Clone Thetext3 with: git clone --recurse-submodules ..." >&2
    exit 1
fi

python3 - "$APP_DIR" "$UPSTREAM_DIR/branding/product.json" <<'PY'
import json
import sys
from pathlib import Path

app = Path(sys.argv[1])
product_path = Path(sys.argv[2])

def replace_once_or_already(path: Path, old: str, new: str) -> None:
    text = path.read_text(encoding="utf-8")
    if old in text:
        text = text.replace(old, new)
        path.write_text(text, encoding="utf-8")
    elif new not in text:
        raise SystemExit(f"Expected branding marker not found in {path}: {old}")

gradle = app / "build.gradle.kts"
replace_once_or_already(gradle, 'applicationId = "com.vscodroid"', 'applicationId = "com.tahoe.thetext3"')
replace_once_or_already(gradle, 'versionCode = 28', 'versionCode = 1')
replace_once_or_already(gradle, 'versionName = "1.14.2"', 'versionName = "0.1.0"')

gradle_text = gradle.read_text(encoding="utf-8")
gradle_text = gradle_text.replace('            applicationIdSuffix = ".debug"\n', '')
gradle_text = gradle_text.replace('            versionNameSuffix = "-debug"\n', '')
gradle.write_text(gradle_text, encoding="utf-8")

strings = list((app / "src/main/res").glob("values*/strings.xml"))
for path in strings:
    text = path.read_text(encoding="utf-8")
    updated = text.replace("VSCodroid", "Thetext3")
    if updated != text:
        path.write_text(updated, encoding="utf-8")

product = json.loads(product_path.read_text(encoding="utf-8"))
settings = product.setdefault("set", {})
settings["nameShort"] = "Thetext3"
settings["nameLong"] = "Thetext3"
settings["applicationName"] = "thetext3"
settings["reportIssueUrl"] = "https://github.com/TahoeBoelatte/Thetext3/issues/new"
settings["licenseUrl"] = "https://github.com/TahoeBoelatte/Thetext3/blob/main/LICENSE-VSCODROID"
settings["serverLicenseUrl"] = "https://github.com/TahoeBoelatte/Thetext3/blob/main/LICENSE-VSCODROID"
product_path.write_text(json.dumps(product, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
PY

ICON_SRC="$ROOT_DIR/app/src/main/res/drawable/thetext3_launcher.xml"
ICON_DIR="$APP_DIR/src/main/res/drawable"
mkdir -p "$ICON_DIR"
cp "$ICON_SRC" "$ICON_DIR/thetext3_launcher.xml"

for launcher in "$APP_DIR/src/main/res/mipmap-anydpi/ic_launcher.xml" "$APP_DIR/src/main/res/mipmap-anydpi/ic_launcher_round.xml"; do
    if [ -f "$launcher" ]; then
        sed -i 's#@mipmap/ic_launcher_foreground#@drawable/thetext3_launcher#g' "$launcher"
    fi
done

echo "Thetext3 branding applied to the VSCodroid source tree."
