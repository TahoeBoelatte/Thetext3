#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
UPSTREAM_DIR="$ROOT_DIR/upstream/VSCodroid"
APP_DIR="$UPSTREAM_DIR/android/app"

if [ ! -f "$APP_DIR/build.gradle.kts" ]; then
    echo "VSCodroid submodule is missing. Clone Thetext3 with: git clone --recurse-submodules ..." >&2
    exit 1
fi

python3 - "$APP_DIR" "$UPSTREAM_DIR/branding/product.json" "$UPSTREAM_DIR/scripts/fetch-vscode-oss.sh" <<'PY'
import json
import sys
from pathlib import Path

app = Path(sys.argv[1])
product_path = Path(sys.argv[2])
fetch_script = Path(sys.argv[3])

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

for path in (app / "src/main/res").glob("values*/strings.xml"):
    text = path.read_text(encoding="utf-8")
    updated = text.replace("VSCodroid", "Thetext3")
    if updated != text:
        path.write_text(updated, encoding="utf-8")

product = json.loads(product_path.read_text(encoding="utf-8"))
settings = product.setdefault("set", {})
settings.update({
    "nameShort": "Thetext3",
    "nameLong": "Thetext3",
    "applicationName": "thetext3",
    "reportIssueUrl": "https://github.com/TahoeBoelatte/Thetext3/issues/new",
    "licenseUrl": "https://github.com/TahoeBoelatte/Thetext3/blob/main/LICENSE-VSCODROID",
    "serverLicenseUrl": "https://github.com/TahoeBoelatte/Thetext3/blob/main/LICENSE-VSCODROID"
})
product_path.write_text(json.dumps(product, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

# Apply the same product.json overlay to the verified server tree after download.
# The upstream tarball digest and source/patch checks still run before this local branding step.
fetch_text = fetch_script.read_text(encoding="utf-8")
marker = 'echo\necho "=== Branding ==="\n'
branding = '''echo
echo "=== Branding ==="
python3 - "$ROOT_DIR/branding/product.json" "$STAGE/product.json" <<'THEtext3_BRANDING'
import json
import sys
from pathlib import Path
overlay_path, product_path = map(Path, sys.argv[1:3])
overlay = json.loads(overlay_path.read_text(encoding="utf-8"))
product = json.loads(product_path.read_text(encoding="utf-8"))
for key in overlay.get("remove", []):
    product.pop(key, None)
product.update(overlay.get("set", {}))
product_path.write_text(json.dumps(product, indent=2, ensure_ascii=False) + "\\n", encoding="utf-8")
print("  ok      Thetext3 product branding applied to downloaded Code - OSS server")
THEtext3_BRANDING
'''
if marker in fetch_text:
    fetch_text = fetch_text.replace(marker, branding, 1)
elif 'Thetext3 product branding applied to downloaded Code - OSS server' not in fetch_text:
    raise SystemExit("Could not locate upstream server branding verification hook")
fetch_script.write_text(fetch_text, encoding="utf-8")

# Give the real Code - OSS workbench a violet accent while retaining its native theme picker.
welcome = app / "src/main/assets/extensions/vscodroid.vscodroid-welcome-1.10.0/package.json"
data = json.loads(welcome.read_text(encoding="utf-8"))
defaults = data["contributes"]["configurationDefaults"]
defaults["workbench.colorCustomizations"] = {
    "[Default Dark Modern]": {
        "focusBorder": "#C34DFF",
        "textLink.foreground": "#D477FF",
        "button.background": "#8A2BE2",
        "button.hoverBackground": "#A64DFF",
        "activityBarBadge.background": "#B44CFF",
        "activityBarBadge.foreground": "#FFFFFF",
        "statusBar.background": "#542078",
        "statusBarItem.remoteBackground": "#8A2BE2",
        "tab.activeBorderTop": "#D65CFF",
        "progressBar.background": "#D65CFF",
        "editorOverviewRuler.border": "#8A2BE2"
    },
    "[Default Light Modern]": {
        "focusBorder": "#8A2BE2",
        "textLink.foreground": "#7020B8",
        "button.background": "#8A2BE2",
        "button.hoverBackground": "#7020B8",
        "activityBarBadge.background": "#8A2BE2",
        "activityBarBadge.foreground": "#FFFFFF",
        "statusBar.background": "#6E2A9C",
        "statusBar.foreground": "#FFFFFF",
        "tab.activeBorderTop": "#9B30FF",
        "progressBar.background": "#9B30FF",
        "editorOverviewRuler.border": "#8A2BE2"
    }
}
welcome.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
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

echo "Thetext3 branding, violet workbench accents and launcher icon applied."
