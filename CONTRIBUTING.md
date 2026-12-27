# Contributing to Al-Adhkar

## Develop and review

1. Find or open a scoped issue and fill its milestone and Project fields. Use `Backlog`, `Ready`, `In Progress`, `In Review`, `Blocked`, and `Done` as work progresses.
2. Create a topic branch from `develop`. Follow the naming, commit, and PR conventions in [AGENTS.md](AGENTS.md).
3. Run the relevant checks, record maintainer acceptance when applicable, and resolve review conversations. Squash-merge into `develop`.
4. Follow the [release guide](docs/releases.md) for milestone closure, promotion, tagging, and publication.

## Build locally

Use JDK 25 and Android SDK Platform 36. Place the public `aladhkar-content` and `alhikma` checkouts beside this repository. They supply the Arabic package, inventory, and fonts. The [build inputs action](.github/actions/build-inputs/action.yml) pins the revisions used by CI.

```sh
./gradlew :app:assembleDebug :shared:testAndroidHostTest
```

Use `gradlew.bat` on Windows. Set `aladhkarContentDir` and `aladhkarReferenceFontsDir` for nonstandard paths.

For iOS, install Xcode and XcodeGen on macOS and run the following from the repository root.

```sh
cd iosApp
xcodegen generate
xcodebuild -project AlAdhkar.xcodeproj -scheme AlAdhkar -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build
```

The unsigned build checks integration of the shared Kotlin framework. See the [release guide](docs/releases.md) for signed exports.
