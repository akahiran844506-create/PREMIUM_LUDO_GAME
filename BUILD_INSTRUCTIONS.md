# Build instructions

## Android Studio

1. Install Android Studio and its JDK 17 runtime.
2. Install Android SDK Platform 35 and Build Tools from SDK Manager.
3. Open this `PREMIUM_LUDO_GAME` directory as a Gradle project and allow Gradle sync.
4. Run the `app` configuration on an Android phone or emulator (min SDK 24; portrait layout).

## Command line

With JDK 17 and Android SDK 35 available, set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) and run:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Copy it to an Android phone and open it to install. The phone may ask to allow installs from that file app. Debug APKs are for testing and are not signed with a Play Store release key.

## GitHub Actions APK

Open the [PREMIUM LUDO GAME Actions page](https://github.com/akahiran844506-create/PREMIUM_LUDO_GAME/actions), choose the `feature/premium-ludo-android` run, and open **Artifacts** at the bottom of the successful run. Download `premium-ludo-debug-apk`; it contains the APK plus Gradle reports. Install the APK on an Android phone as above. On a failed run, the workflow still uploads available reports and test logs.

## Signed release

Create a private Android upload keystore and store it outside the repository. Configure repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. The workflow decodes the keystore into a temporary runner path and builds a signed release APK only when all values are present. Never commit the keystore or passwords. Back up the keystore securely; losing it can prevent updates to an app already distributed under that key.

For local signing, export `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`, then run `./gradlew assembleRelease`. Keep the keystore and shell history private.
