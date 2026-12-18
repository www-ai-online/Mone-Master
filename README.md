# FM Sinhala Keyboard (Android Studio Kotlin Project)

An Android Input Method Editor (IME) and companion utility for typing Sinhala using legacy **FM Abhaya** font encoding directly on Android, with real-time syllable auto-composition.

## Project Structure

- `app/src/main/java/com/example/fmsinhalakeyboard/FmConverter.kt` — Unicode Sinhala to FM ASCII converter with post-processing rules (`applyFmPostRules`).
- `app/src/main/java/com/example/fmsinhalakeyboard/FmKeyboardLayouts.kt` — Shared key definitions for Normal, Shift, Symbols (`?123`), and English QWERTY layouts.
- `app/src/main/java/com/example/fmsinhalakeyboard/FmSinhalaImeService.kt` — Android `InputMethodService` with real-time syllable buffer (`unicodeBuffer`) and backspace un-composition.
- `app/src/main/java/com/example/MainActivity.kt` — Companion app with keyboard activation checklist, live test pad, Unicode-to-FM converter, and interactive key map.
- `app/src/main/res/xml/method.xml` — IME metadata declaration.
- `.github/workflows/android-apk.yml` — GitHub Actions workflow to test and build `app-debug.apk`.

## Local Build Instructions (Android Studio / Gradle)

1. Open this folder in **Android Studio** (JDK 17+ and Android SDK 36 installed).
2. Let Gradle sync automatically, or run from the project root:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
3. Output APK location:
   `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions APK Build

1. Push this project to a GitHub repository (`main` or `master` branch).
2. Open the **Actions** tab in GitHub and select **Build Android APK** (it runs automatically on push or via **Run workflow**).
3. Once finished, download **fm-sinhala-keyboard-debug-apk** from the workflow run **Artifacts** section.

## Enabling the Keyboard on Android

1. Install and open **FM Sinhala**.
2. Tap **Open Settings** under Step 1 and enable **FM Sinhala Keyboard**.
3. Return to the app, tap **Choose Keyboard** under Step 2, and select **FM Sinhala Keyboard**.
