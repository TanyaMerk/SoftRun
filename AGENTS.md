# Repository Guidelines

## Project Structure & Module Organization

Soft_Run is a single-module Android application built with Kotlin, Jetpack Compose, and Material 3.

- `app/src/main/java/com/example/soft_run/`: application code; `MainActivity.kt` is the entry point, and `ui/theme/` contains Compose colors, typography, and themes.
- `app/src/main/res/`: strings, XML configuration, drawables, and launcher icons; `app/src/main/AndroidManifest.xml` declares Android components.
- `app/src/test/`: local JVM tests.
- `app/src/androidTest/`: tests that run on an Android device or emulator.
- `app/build.gradle.kts`: app configuration; `gradle/libs.versions.toml`: dependency and plugin versions.

## Build, Test, and Development Commands

Run commands from the repository root using the Gradle wrapper. PowerShell examples:

- `.\gradlew.bat :app:assembleDebug`: build the debug APK in `app/build/outputs/apk/debug/`.
- `.\gradlew.bat :app:testDebugUnitTest`: run local unit tests.
- `.\gradlew.bat :app:connectedDebugAndroidTest`: run instrumented tests on a connected device or emulator.
- `.\gradlew.bat :app:lintDebug`: run Android Lint.
- `.\gradlew.bat :app:installDebug`: install the debug app; launch it from the device or Android Studio.

On macOS/Linux, use `./gradlew`. Install Android SDK 37; devices must support API 28 or later. Gradle daemon configuration requests JDK 25, while app Java compatibility targets Java 11.

## Coding Style & Naming Conventions

Use four-space indentation and Android Studio's Kotlin formatter. Use PascalCase for classes and composable functions, camelCase for ordinary functions and properties, and lowercase underscore-separated Android resource names. Keep packages under `com.example.soft_run`. Reuse `ui/theme/` definitions and place user-facing strings in `res/values/strings.xml`. No dedicated ktlint or Detekt configuration is present.

## Testing Guidelines

Use JUnit 4 for JVM tests and AndroidJUnit4, Espresso, or Compose UI testing for instrumented tests. Name test classes `*Test` and methods descriptively, such as `greeting_displaysName`. Add regression tests for changed behavior. No coverage threshold is configured; existing tests are starter examples.

## Commit & Pull Request Guidelines

Git history is unavailable in this checkout. Use concise imperative commit subjects, such as `Add run summary screen`. Pull requests should describe behavior changes, link relevant issues, list validation commands and results, and include screenshots for UI changes.

## Configuration Hygiene

Keep SDK paths in ignored `local.properties`. Do not commit credentials, signing keys, or generated build outputs. Update dependency versions through the version catalog.

## Project Analysis & Requirements

Store project analysis and requirements in [docs/REQUIREMENTS.MD](docs/REQUIREMENTS.MD). When the user says «Давай поработаем с требованиями» or otherwise requests requirements work, edit that file; do not implement application code unless the user explicitly requests implementation. Keep its ten numbered sections. Collect questions requiring clarification in section 10, «Неразрешенные вопросы». Record confirmed answers in the relevant sections and distinguish agreed requirements from proposals.
