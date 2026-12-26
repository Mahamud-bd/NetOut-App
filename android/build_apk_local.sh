#!/usr/bin/env bash
set -euo pipefail

# Offline APK build script using standard Android SDK build-tools (aapt2, javac, d8, zipalign, apksigner).
# Produces android/app/build/outputs/apk/debug/app-debug.apk without needing Maven downloads.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK_ROOT="${ANDROID_HOME:-/opt/android-sdk}"
PLATFORM_JAR="${SDK_ROOT}/platforms/android-34/android.jar"
if [ -d "${SDK_ROOT}/build-tools/35.0.0" ]; then
  BUILD_TOOLS="${SDK_ROOT}/build-tools/35.0.0"
else
  BUILD_TOOLS="${SDK_ROOT}/build-tools/34.0.0"
fi

OUT_DIR="${SCRIPT_DIR}/app/build/outputs/apk/debug"
WORK_DIR="${SCRIPT_DIR}/.manual-build"
rm -rf "${WORK_DIR}"
mkdir -p "${WORK_DIR}/gen" "${WORK_DIR}/obj" "${WORK_DIR}/res_compiled" "${WORK_DIR}/dex" "${OUT_DIR}"

echo "[1/6] Compiling resources with aapt2..."
"${BUILD_TOOLS}/aapt2" compile \
  --dir "${SCRIPT_DIR}/app/src/main/res" \
  -o "${WORK_DIR}/res_compiled/res.zip"

echo "[2/6] Linking resources and generating R.java..."
sed 's/<manifest /<manifest package="com.netout.wrapper" /' \
  "${SCRIPT_DIR}/app/src/main/AndroidManifest.xml" > "${WORK_DIR}/AndroidManifest.xml"
"${BUILD_TOOLS}/aapt2" link \
  -I "${PLATFORM_JAR}" \
  --manifest "${WORK_DIR}/AndroidManifest.xml" \
  --min-sdk-version 24 \
  --target-sdk-version 34 \
  --version-code 3 \
  --version-name "1.1.0" \
  --java "${WORK_DIR}/gen" \
  -o "${WORK_DIR}/unaligned.apk" \
  "${WORK_DIR}/res_compiled/res.zip"

echo "[3/6] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "${SCRIPT_DIR}/app/src/main/java" "${WORK_DIR}/gen" -name "*.java" | sort)
javac \
  --release 11 \
  -cp "${PLATFORM_JAR}" \
  -d "${WORK_DIR}/obj" \
  "${JAVA_FILES[@]}"

echo "[4/6] Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "${WORK_DIR}/obj" -name "*.class" | sort)
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 24 \
  --output "${WORK_DIR}/dex" \
  "${CLASS_FILES[@]}"

echo "[5/6] Packaging and aligning APK..."
cp "${WORK_DIR}/unaligned.apk" "${WORK_DIR}/packaged.apk"
(cd "${WORK_DIR}/dex" && zip -qj "${WORK_DIR}/packaged.apk" classes.dex)
"${BUILD_TOOLS}/zipalign" -f -p 4 "${WORK_DIR}/packaged.apk" "${WORK_DIR}/aligned.apk"

echo "[6/6] Signing debug APK..."
KEYSTORE="${WORK_DIR}/debug.keystore"
keytool -genkeypair -v \
  -keystore "${KEYSTORE}" \
  -storepass android \
  -keypass android \
  -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=NetOut Debug,O=Local,C=BD" >/dev/null 2>&1

"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE}" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "${OUT_DIR}/app-debug.apk" \
  "${WORK_DIR}/aligned.apk"

"${BUILD_TOOLS}/apksigner" verify --verbose "${OUT_DIR}/app-debug.apk" | head -n 5
ls -lh "${OUT_DIR}/app-debug.apk"
rm -rf "${WORK_DIR}"
