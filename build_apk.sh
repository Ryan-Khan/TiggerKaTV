#!/usr/bin/env bash
set -euo pipefail
BASE="/home/tiggerthetiger/.gemini/antigravity/scratch/firestick-mantis/android-build"
PROJ="/home/tiggerthetiger/.gemini/antigravity/scratch/firestick-mantis/TiggerKaTV"
OUT="$PROJ/build"
export JAVA_HOME="$BASE/jdk"
export PATH="$JAVA_HOME/bin:$PATH"

BT="$BASE/sdk/build-tools/30.0.3"
AJAR="$BASE/sdk/platforms/android-25/android.jar"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes"

echo "1) Generating R.java with aapt..."
"$BT/aapt" package -f -m \
  -J "$OUT/gen" \
  -M "$PROJ/AndroidManifest.xml" \
  -S "$PROJ/res" \
  -I "$AJAR"

echo "2) Compiling Java sources (target 1.8 for Android 7.1.2)..."
javac -source 1.8 -target 1.8 -bootclasspath "$AJAR" \
  -classpath "$AJAR" \
  -d "$OUT/classes" \
  "$OUT/gen/com/ryan/tiggerkatv/R.java" \
  "$PROJ/src/com/ryan/tiggerkatv/MainActivity.java" \
  "$PROJ/src/com/ryan/tiggerkatv/SettingsActivity.java" \
  "$PROJ/src/com/ryan/tiggerkatv/BootReceiver.java"

echo "3) Converting bytecode to DEX..."
"$BT/dx" --dex --output="$OUT/classes.dex" "$OUT/classes"

echo "4) Packaging unsigned APK with assets..."
"$BT/aapt" package -f \
  -M "$PROJ/AndroidManifest.xml" \
  -S "$PROJ/res" \
  -A "$PROJ/assets" \
  -I "$AJAR" \
  -F "$OUT/unsigned.apk"

(cd "$OUT" && "$BT/aapt" add unsigned.apk classes.dex)

echo "5) Zipaligning..."
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "6) Signing APK..."
KS="$BASE/tiggerkatv.keystore"
if [[ ! -f "$KS" ]]; then
  keytool -genkeypair -v -keystore "$KS" -storepass tigger123 -keypass tigger123 \
    -alias tigger -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Ryan,OU=TiggerKaTV,O=Ryan,C=IN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:tigger123 --key-pass pass:tigger123 \
  --out "$PROJ/TiggerKaTV.apk" "$OUT/aligned.apk"

ls -lh "$PROJ/TiggerKaTV.apk"
echo "BUILD COMPLETE: $PROJ/TiggerKaTV.apk"
