# Contributing to eryx-calc

Thank you for helping improve `eryx-calc`!

## Local setup

1. Fork and clone the repository.
2. Open the project in Android Studio (or use the Gradle wrapper directly from the command line).

## Building and testing

Use the included Gradle wrapper:

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew test
```

On Windows PowerShell / Command Prompt, replace `./gradlew` with `.\gradlew.bat`.

## Pull request guidelines

1. Branch from `main` with a descriptive name (e.g. `fix/button-spacing`, `docs/contributing`).
2. Keep pull requests small and focused on one change.
3. Link the related issue in the PR description (`Closes #<number>`).
4. Verify your build and unit tests pass locally before requesting review.
