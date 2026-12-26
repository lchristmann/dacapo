# Development <!-- omit in toc -->

- [Setup](#setup)
- [Everyday commands](#everyday-commands)
- [Conventions](#conventions)
- [Releasing](#releasing)

## Setup

JDK 21 and the Android SDK, both included in Android Studio. Without Android Studio, tell Gradle where they are:

```shell
export JAVA_HOME=/path/to/jdk-21
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
```

Missing SDK platforms are downloaded by the build once the SDK licences are accepted.

## Everyday commands

```shell
./gradlew installDebug             # build and install; lives next to the release as com.lchristmann.dacapo.debug
./gradlew testDebugUnitTest        # all tests
./gradlew spotlessApply            # format
./gradlew spotlessCheck detekt lintDebug koverVerifyDebug   # what CI checks
./gradlew koverHtmlReportDebug     # coverage in app/build/reports/kover
./gradlew testDebugUnitTest --tests '*AppJourneyTest'       # one class
```

Do not put `lintDebug` and `assembleRelease` into one invocation: Lint also reads the code generated for the release variant and
fails if it is being rewritten at that moment. CI has separate jobs for them.

## Conventions

- Formatting is ktlint's business, so there is nothing to discuss. detekt deviations are explained in
  [detekt.yml](../config/detekt/detekt.yml).
- Texts live in `values/strings.xml` and `values-de/strings.xml`; Lint fails when a translation is missing.
- Versions live in [libs.versions.toml](../gradle/libs.versions.toml); Dependabot proposes updates weekly.
- Commit messages are short and typed: `feat: add setlists`, `fix: ...`, `docs: ...`.
- Personal data never enters the repository: `*.dacapo.json` is ignored, except for the demo file.

## Releasing

Android only installs an update that is signed with the same key as the installed app. **Lose the key and every installation
has to be removed and set up again**, so keep a copy of it in a safe place.

1. Raise `versionCode` and `versionName` in [app/build.gradle.kts](../app/build.gradle.kts).
2. Provide `keystore.properties` in the project root (ignored by Git):

   ```properties
   storeFile=/absolute/path/to/dacapo-release.jks
   storePassword=...
   keyAlias=dacapo
   keyPassword=...
   ```

3. `./gradlew assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`. Without the file the APK is unsigned.
4. Go through the [checks by hand](testing.md#by-hand) with that APK.
