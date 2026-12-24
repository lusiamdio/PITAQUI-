#!/usr/bin/env bash
set -euo pipefail

# PITAQUI Production Release Signing & Firebase SHA Registration Helper
# Usage:
#   KEYSTORE_PATH=./my-upload-key.jks STORE_PASSWORD=... KEY_PASSWORD=... bash backend/setup_release_signing.sh
# NEVER commit *.jks files or passwords to Git.

KEYSTORE_PATH="${KEYSTORE_PATH:-my-upload-key.jks}"
KEY_ALIAS="${KEY_ALIAS:-upload}"
PACKAGE_NAME="com.aistudio.pitaqui.lndaoq"
FIREBASE_PROJECT_ID="gen-lang-client-0834594564"

if [ ! -f "$KEYSTORE_PATH" ]; then
  echo "Generating new production upload keystore at $KEYSTORE_PATH ..."
  keytool -genkeypair -v \
    -keystore "$KEYSTORE_PATH" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -alias "$KEY_ALIAS"
fi

echo ""
echo "=== Production Release Certificate Fingerprints ==="
keytool -list -v -keystore "$KEYSTORE_PATH" -alias "$KEY_ALIAS" | grep -E "SHA1:|SHA256:|SHA-1:|SHA-256:"

echo ""
echo "=== Next Steps ==="
echo "1. Store KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD in your CI / release build environment (matching app/build.gradle.kts)."
echo "2. Register the SHA-1 and SHA-256 fingerprints above in Firebase Console:"
echo "   Project: $FIREBASE_PROJECT_ID | Package: $PACKAGE_NAME"
echo "   Or via Firebase CLI:"
echo "   firebase apps:android:sha:create <ANDROID_APP_ID> <SHA1_OR_SHA256> --project $FIREBASE_PROJECT_ID"
echo "3. Re-download google-services.json into app/google-services.json after adding the release SHA fingerprints."
echo "4. Build and verify signed release bundle:"
echo "   ./gradlew :app:bundleRelease"
echo "   jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab"
