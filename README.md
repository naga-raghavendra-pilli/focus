# Focus

An Android app that keeps distracting apps closed. Works on Android 10 and newer, with any app you choose.

No account, ads or analytics. The app has no internet permission, so nothing leaves the phone. To know when to cover an app, it asks Android which app is in front. It never reads screen content, and forgets the name of any app that is not on your block list straight away.

**Status:** step 3 of 4. It covers the apps on your block list, and has a study timer and timed passes with a daily limit. The full design comes next.

## Install

1. On your phone, open **Releases** in this repository and download `Focus.apk` from the newest one.
2. Open the file. Allow your browser to install apps if Android asks.
3. Open Focus and turn on the four permissions.
4. Choose the apps to block, then tap **Start blocking**.

If a permission switch is greyed out, open **App info** for Focus, tap the three dots, then **Allow restricted settings**.

Updates install over the old version and keep your settings.

## Build

GitHub builds, tests and signs the APK on every push to `main`. The app is in `app/`; the blocking logic, with no Android code, is in `core/`. Run the tests with `./gradlew :core:test :app:testDebugUnitTest`.
