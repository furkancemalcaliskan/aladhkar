#!/usr/bin/env bash
set -euo pipefail

: "${ALADHKAR_KEYSTORE_BASE64:?Missing Android keystore}"
: "${ALADHKAR_KEYSTORE_PASSWORD:?Missing Android keystore password}"
: "${ALADHKAR_KEY_ALIAS:?Missing Android signing alias}"
: "${ALADHKAR_KEY_PASSWORD:?Missing Android signing key password}"
umask 077
ALADHKAR_KEYSTORE_FILE=$(mktemp "$RUNNER_TEMP/aladhkar-keystore.XXXXXXXX")
export ALADHKAR_KEYSTORE_FILE
trap 'rm -f -- "$ALADHKAR_KEYSTORE_FILE"' EXIT
printf '%s' "$ALADHKAR_KEYSTORE_BASE64" | base64 --decode > "$ALADHKAR_KEYSTORE_FILE"
unset ALADHKAR_KEYSTORE_BASE64
bash ./gradlew --no-daemon --stacktrace -PaladhkarPlatform=android :androidApp:assembleRelease
unset ALADHKAR_KEYSTORE_PASSWORD ALADHKAR_KEY_PASSWORD

output=androidApp/build/outputs/apk/release
apk_name=$(jq -er --arg version "$RELEASE_VERSION" --argjson build "$RELEASE_BUILD" '
    select(.applicationId == "com.aladhkar.android")
    | .elements
    | select(length == 1 and .[0].versionName == $version and .[0].versionCode == $build)
    | .[0].outputFile
' "$output/output-metadata.json")
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs "$output/$apk_name"

assets=build/release-assets
mkdir -p "$assets"
cp "$output/$apk_name" "$assets/Al-Adhkar-v$RELEASE_VERSION.apk"
gzip -n -9 -c androidApp/build/outputs/mapping/release/mapping.txt > "$assets/mapping.txt.gz"
