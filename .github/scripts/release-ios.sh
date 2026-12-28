#!/usr/bin/env bash
set -euo pipefail

: "${ALADHKAR_IOS_CERTIFICATE_BASE64:?Missing Apple Distribution certificate}"
: "${ALADHKAR_IOS_CERTIFICATE_PASSWORD:?Missing certificate password}"
: "${ALADHKAR_IOS_PROFILE_BASE64:?Missing App Store profile}"
: "${ALADHKAR_IOS_TEAM_ID:?Missing Apple Developer team ID}"
umask 077
work=$(mktemp -d "$RUNNER_TEMP/aladhkar-ios.XXXXXXXX")
keychain="$work/signing.keychain-db"
profile_path=
legacy_profile_path=
cleanup() {
    security delete-keychain "$keychain" >/dev/null 2>&1 || true
    if [[ -n "$profile_path" ]]; then rm -f -- "$profile_path" "$legacy_profile_path"; fi
    rm -rf -- "$work"
}
trap cleanup EXIT

export ALADHKAR_IOS_WORK="$work"
python3 - <<'PY'
import base64
import os
from pathlib import Path

work = Path(os.environ["ALADHKAR_IOS_WORK"])
for key, filename in (
    ("ALADHKAR_IOS_CERTIFICATE_BASE64", "certificate.p12"),
    ("ALADHKAR_IOS_PROFILE_BASE64", "profile.mobileprovision"),
):
    encoded = "".join(os.environ[key].split())
    (work / filename).write_bytes(base64.b64decode(encoded, validate=True))
PY
unset ALADHKAR_IOS_CERTIFICATE_BASE64 ALADHKAR_IOS_PROFILE_BASE64

keychain_password=$(openssl rand -hex 32)
security create-keychain -p "$keychain_password" "$keychain"
security set-keychain-settings -lut 21600 "$keychain"
security unlock-keychain -p "$keychain_password" "$keychain"
security import "$work/certificate.p12" -P "$ALADHKAR_IOS_CERTIFICATE_PASSWORD" -t cert -f pkcs12 -k "$keychain" -T /usr/bin/codesign
security set-key-partition-list -S apple-tool:,apple: -k "$keychain_password" "$keychain" >/dev/null
security list-keychains -d user -s "$keychain"
unset ALADHKAR_IOS_CERTIFICATE_PASSWORD
rm "$work/certificate.p12"

security cms -D -i "$work/profile.mobileprovision" > "$work/profile.plist"
profile_id=$(/usr/libexec/PlistBuddy -c 'Print UUID' "$work/profile.plist")
profile_name=$(/usr/libexec/PlistBuddy -c 'Print Name' "$work/profile.plist")
profile_path="$HOME/Library/Developer/Xcode/UserData/Provisioning Profiles/$profile_id.mobileprovision"
legacy_profile_path="$HOME/Library/MobileDevice/Provisioning Profiles/$profile_id.mobileprovision"
mkdir -p "$(dirname "$profile_path")" "$(dirname "$legacy_profile_path")"
cp "$work/profile.mobileprovision" "$profile_path"
cp "$work/profile.mobileprovision" "$legacy_profile_path"

export ALADHKAR_IOS_PROFILE_NAME="$profile_name"
python3 - <<'PY'
import os
from pathlib import Path
import plistlib

work = Path(os.environ["ALADHKAR_IOS_WORK"])
team = os.environ["ALADHKAR_IOS_TEAM_ID"]
bundle_id = "com.aladhkar.ios"
profile = plistlib.loads((work / "profile.plist").read_bytes())
assert team in profile["TeamIdentifier"], "Provisioning profile team mismatch"
entitlements = profile["Entitlements"]
assert entitlements["application-identifier"] == f"{team}.{bundle_id}", "Provisioning profile bundle ID mismatch"
assert not profile.get("ProvisionedDevices") and not profile.get("ProvisionsAllDevices"), "Use an App Store profile"
assert not entitlements.get("get-task-allow"), "Use a distribution profile"
options = {
    "destination": "export",
    "method": "app-store-connect",
    "teamID": team,
    "manageAppVersionAndBuildNumber": False,
    "signingStyle": "manual",
    "signingCertificate": "Apple Distribution",
    "provisioningProfiles": {bundle_id: os.environ["ALADHKAR_IOS_PROFILE_NAME"]},
}
(work / "export.plist").write_bytes(plistlib.dumps(options))
PY

(cd iosApp && xcodegen generate)
xcodebuild -project iosApp/AlAdhkar.xcodeproj -scheme AlAdhkar -configuration Release \
    -destination 'generic/platform=iOS' -archivePath "$work/AlAdhkar.xcarchive" \
    CODE_SIGN_STYLE=Manual DEVELOPMENT_TEAM="$ALADHKAR_IOS_TEAM_ID" \
    CODE_SIGN_IDENTITY="Apple Distribution" PROVISIONING_PROFILE_SPECIFIER="$profile_name" archive
xcodebuild -exportArchive -archivePath "$work/AlAdhkar.xcarchive" \
    -exportOptionsPlist "$work/export.plist" -exportPath "$work/export"

shopt -s nullglob
exports=("$work/export/"*.ipa)
test "${#exports[@]}" -eq 1
unzip -q "${exports[0]}" -d "$work/verify"
apps=("$work/verify/Payload/"*.app)
test "${#apps[@]}" -eq 1
app="${apps[0]}"
codesign --verify --deep --strict "$app"
test "$(/usr/libexec/PlistBuddy -c 'Print CFBundleIdentifier' "$app/Info.plist")" = com.aladhkar.ios
test "$(/usr/libexec/PlistBuddy -c 'Print CFBundleShortVersionString' "$app/Info.plist")" = "$RELEASE_VERSION"
test "$(/usr/libexec/PlistBuddy -c 'Print CFBundleVersion' "$app/Info.plist")" = "$RELEASE_BUILD"
mkdir -p build/release-assets
cp "${exports[0]}" "build/release-assets/Al-Adhkar-v$RELEASE_VERSION.ipa"
