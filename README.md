# Focus

An Android app that keeps distracting apps closed. Works on Android 10 and newer, with any app you choose.

No account, ads or analytics. The app has no internet permission, so nothing leaves the phone. To know when to cover an app, it asks Android which app is in front. It never reads screen content, and forgets the name of any app that is not on your block list straight away.

**Study timer:** every app on your block list stays closed for 5 to 90 minutes. Ending early takes a 60-second wait and a typed sentence.

**Timed pass:** open one app for a set time, within a daily limit and, if you like, only at certain hours.

## Install

1. On your phone, open **Releases** in this repository and download `Focus.apk` from the newest one.
2. Open the file. Allow your browser to install apps if Android asks.
3. Open Focus and turn on the four permissions.
4. Tap **Continue**, then open **Block list** and choose the apps to block.

If a permission switch is greyed out, open **App info** for Focus, tap the three dots, then **Allow restricted settings**.

Updates install over the old version and keep your settings.

Only install Focus from this repository. [SECURITY.md](SECURITY.md) explains how to check a download and report a problem.

## Build

GitHub builds, tests and signs the APK on every push to `main`. The app is in `app/`; the blocking logic, with no Android code, is in `core/`. Run the tests with `./gradlew :core:test :app:testDebugUnitTest`.

## Licence

Focus is under the [MIT licence](LICENSE). The work of others that it includes keeps its own licence:

The Barlow Condensed font uses the SIL Open Font License. The AndroidX and Kotlin libraries use the Apache License 2.0. Both texts are in `app/src/main/assets/` and inside the app.
