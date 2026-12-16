#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [ ! -f debug.keystore ] && [ -f debug.keystore.base64 ]; then
  echo "Decoding debug.keystore from debug.keystore.base64..."
  base64 -d debug.keystore.base64 > debug.keystore
fi

echo "Building all 4 AnshApps APKs..."
chmod +x ./gradlew
./gradlew buildAnshApps

echo ""
echo "Done! 4 APK files are ready inside anshapps/ and src/:"
ls -lh anshapps/*.apk
