#!/usr/bin/env bash
# 不走 Gradle 的原生构建：aapt2 -> javac -> d8 -> zipalign -> apksigner
# 用法： ./build.sh
set -euo pipefail

SDK="${SDK:-/home/user/sdk}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="$ROOT/build/out"
RES="$ROOT/app/src/main/res"
SRC="$ROOT/app/src/main/java"
APK_NAME="HyperCeilerProvision-1.4.apk"
VERSION_CODE=5
VERSION_NAME="1.4"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/5] aapt2 compile"
"$BT/aapt2" compile --dir "$RES" -o "$OUT/res.zip"

echo "[2/5] aapt2 link"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$ROOT/app/src/main/AndroidManifest.xml" \
  -R "$OUT/res.zip" \
  --java "$OUT/gen" \
  --min-sdk-version 31 --target-sdk-version 35 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --auto-add-overlay

echo "[3/5] javac"
javac -source 11 -target 11 -encoding UTF-8 -nowarn \
  -classpath "$PLATFORM:/home/user/sdk/libs/annotation-jvm.jar" -d "$OUT/classes" \
  $(find "$OUT/gen" "$SRC" -name '*.java')

echo "[4/5] d8"
"$BT/d8" --lib "$PLATFORM" --min-api 31 --release \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

cp "$OUT/base.apk" "$OUT/unsigned.apk"
( cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex )

echo "[5/5] zipalign + sign"
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

KS="$ROOT/build/preview.keystore"
if [ ! -f "$KS" ]; then
  mkdir -p "$ROOT/build"
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias preview -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=HyperCeiler Provision Preview, O=Preview, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --min-sdk-version 31 --out "$ROOT/$APK_NAME" "$OUT/aligned.apk"

echo "done -> $ROOT/$APK_NAME"
