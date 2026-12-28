# Contributing to Al-Adhkar

## Develop and review

1. Find or open a scoped issue and fill its milestone and Project fields. Use `Backlog`, `Ready`, `In Progress`, `In Review`, `Blocked`, and `Done` as work progresses.
2. Create a topic branch from `develop`. Follow the naming, commit, and PR conventions in [AGENTS.md](AGENTS.md).
3. Run the relevant checks, record maintainer acceptance when applicable, and resolve review conversations. Squash-merge into `develop`.
4. Follow the [release guide](RELEASE.md) for milestone closure, promotion, tagging, and publication.

## Build locally

Use JDK 25 and Android SDK Platform 36. Clone Al-Adhkar to build the app. Both apps package the [offline Arabic catalog](shared/catalog) and [fonts](assets/font). The app fetches available translations from aladhkar-content at runtime.

```sh
./gradlew :androidApp:assembleDebug :shared:jvmTest
```

Use `gradlew.bat` on Windows.

For iOS, install JDK 25, Xcode 26 and XcodeGen on macOS. Run the following from the repository root. The Xcode build configures the Kotlin iOS framework independently of the Android SDK.

```sh
cd iosApp
xcodegen generate
xcodebuild -project AlAdhkar.xcodeproj -scheme AlAdhkar -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build
```

The unsigned build checks integration of the shared Kotlin framework. See the [release guide](RELEASE.md) for signed exports.

## Reproduce the Android release APK

Use two clean Linux checkouts at the same release commit, the same JDK 25 build, Android SDK Platform 36 and Build Tools 36.0.0. Use the Gradle wrapper from the checkout. Record the JDK build and SDK revisions with the comparison. Use the default content URL and keep the four `ALADHKAR_*` Android signing variables unset.

Run in each checkout.

```sh
sdkmanager "platforms;android-36" "build-tools;36.0.0"
git rev-parse HEAD
java -version
bash ./gradlew --no-daemon --no-build-cache -PaladhkarPlatform=android :androidApp:assembleRelease
sha256sum androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk
```

Compare the two unsigned APKs with `cmp`. Once the release draft exists, download its APK and compare it with the unsigned rebuild from the exact tag. Keep the downloaded APK and signing credentials outside the rebuild checkout.

```sh
apksigcopier compare --unsigned Al-Adhkar-v1.0.0.apk /path/to/androidApp-release-unsigned.apk
```

Record the commit, APK SHA-256 and comparison result before publishing. See the [F-Droid reproducible builds guide](https://f-droid.org/en/docs/Reproducible_Builds/).
