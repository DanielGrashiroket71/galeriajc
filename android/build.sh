#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK no configurado}}"
TOOLS="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
test -f "$PLATFORM"
test -x "$TOOLS/aapt2"
WORK="$PWD/android-build"
mkdir -p "$WORK/assets/icons" "$WORK/res/drawable-nodpi" "$WORK/classes" "$WORK/dex" dist
cp icons/*.png "$WORK/assets/icons/"
cp icons/icon-192.png "$WORK/res/drawable-nodpi/prisma.png"
cp manifest.json "$WORK/assets/"
python3 - "$WORK/assets/index.html" <<'PY'
from pathlib import Path
import sys
html=Path('index.html').read_text()
html=html.replace("if ('serviceWorker' in navigator) {","if (!window.PrismaAndroid && 'serviceWorker' in navigator) {")
html=html.replace('</body>',Path('android/native-bridge.html').read_text()+'\n</body>')
Path(sys.argv[1]).write_text(html)
PY
"$TOOLS/aapt2" compile --dir "$WORK/res" -o "$WORK/resources.zip"
"$TOOLS/aapt2" link -I "$PLATFORM" --manifest android/AndroidManifest.xml -A "$WORK/assets" -o "$WORK/unsigned.apk" "$WORK/resources.zip"
javac -source 8 -target 8 -classpath "$PLATFORM" -d "$WORK/classes" android/MainActivity.java
mapfile -t CLASSES < <(find "$WORK/classes" -name '*.class')
"$TOOLS/d8" --lib "$PLATFORM" --min-api 26 --output "$WORK/dex" "${CLASSES[@]}"
(cd "$WORK/dex" && zip -q "$WORK/unsigned.apk" classes*.dex)
"$TOOLS/zipalign" -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"
KEY="${PRISMA_KEYSTORE:-$WORK/debug.jks}"
if [[ ! -f "$KEY" ]]; then
  keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -dname "CN=PRISMA Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 10000
fi
"$TOOLS/apksigner" sign --ks "$KEY" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out dist/PRISMA-Gallery-v2.1.apk "$WORK/aligned.apk"
"$TOOLS/apksigner" verify --verbose --print-certs dist/PRISMA-Gallery-v2.1.apk
"$TOOLS/aapt2" dump badging dist/PRISMA-Gallery-v2.1.apk
(cd dist && sha256sum PRISMA-Gallery-v2.1.apk > SHA256SUMS.txt)
