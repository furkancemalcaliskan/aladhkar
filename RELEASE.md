# Releases

## Promote and tag

1. Complete the milestone's pre-release checks and configure production signing. Leave items that depend on the signed release artifacts open until those artifacts are verified. Confirm `versionName` and `versionCode` in [the Android build](androidApp/build.gradle.kts) and matching iOS values in [the XcodeGen spec](iosApp/project.yml).
2. Open a release PR from `develop` to `main`. Record passing CI and the maintainer's device acceptance result or waiver. Resolve review discussions and use a merge commit.
3. After the maintainer authorizes publication, create a signed annotated `vMAJOR.MINOR.PATCH` tag on the promoted `main` commit. Verify GitHub recognizes the signing key. Push the tag.
4. Review the draft produced by [the release workflow](.github/workflows/release.yml). Verify the signed Android APK and iOS IPA, their SHA-256 checksums, and the Android R8 mapping. [Compare the Android APK](CONTRIBUTING.md#reproduce-the-android-release-apk) with a clean unsigned rebuild, install-test the APK, and verify the IPA in App Store Connect before publishing the draft.

The workflow checks the tag signature, main ancestry, and both version numbers. It creates or refreshes one GitHub draft per tag after both signed packages and the R8 mapping are ready. The maintainer publishes the reviewed release.

## Android signing

| GitHub Actions secret | Value |
| --- | --- |
| `ALADHKAR_KEYSTORE_BASE64` | Base64 of the production Android keystore |
| `ALADHKAR_KEYSTORE_PASSWORD` | Keystore password |
| `ALADHKAR_KEY_ALIAS` | Production signing alias |
| `ALADHKAR_KEY_PASSWORD` | Signing key password |

Keep the production keystore outside the repository. Without credentials, `./gradlew :androidApp:assembleRelease` builds an unsigned preflight APK.

## Google Play preflight

From the repository root, use Ruby 3.3 and the Bundler version in `Gemfile.lock`.

```sh
bundle install
bundle exec fastlane android build_release_bundle
```

The bundle is written to `androidApp/build/outputs/bundle/release/androidApp-release.aab`. To validate a signed bundle with Google Play, configure the Android signing variables above and point `GOOGLE_APPLICATION_CREDENTIALS` to the service-account JSON. Run `bundle exec fastlane android validate_play_internal`. Play listing text and images live in [Fastlane metadata](fastlane/metadata/android).

## iOS export

The iOS CI job uploads `Al-Adhkar-unsigned.ipa` as the `unsigned-ipa` artifact. It contains the generic iOS device build and requires compatible signing and provisioning before it can run on a physical device.

Configure these required repository Actions secrets for the signed release.

| GitHub Actions secret | Value |
| --- | --- |
| `ALADHKAR_IOS_CERTIFICATE_BASE64` | Base64 of an Apple Distribution `.p12` |
| `ALADHKAR_IOS_CERTIFICATE_PASSWORD` | Password for the `.p12` |
| `ALADHKAR_IOS_PROFILE_BASE64` | Base64 of an App Store provisioning profile for `com.aladhkar.ios` |
| `ALADHKAR_IOS_TEAM_ID` | Apple Developer Team ID |

The workflow archives the app and exports an App Store Connect `.ipa`. It checks the bundle ID, version, build number, and signature before attaching it to the GitHub draft. The maintainer uploads the export to App Store Connect for TestFlight or App Store distribution. A Release Testing export uses a different profile and is limited to registered devices. [Apple distribution guide](https://developer.apple.com/documentation/xcode/distributing-your-app-for-beta-testing-and-releases/)

## Repository protections

Verify the [develop](.github/rulesets/develop.json), [main](.github/rulesets/main.json), and [tag](.github/rulesets/tags.json) rulesets before promoting a release.
