# Testing

Run the rule tests and Android lint with:

```sh
./gradlew testDebugUnitTest lintDebug
```

The unit suite covers die range, entry, legal and illegal movement, captures, safe cells, exact finish, win detection, extra turns, the three-sixes rule, state recovery, and deterministic AI choice. The workflow runs these checks and builds a debug APK.

The GitHub Actions workflow provisions JDK 17 and Android SDK 35. Successful run [50838922511](https://github.com/akahiran844506-create/PREMIUM_LUDO_GAME/actions/runs/50838922511) completed `testDebugUnitTest` (14 tests, 0 failures), `lintDebug` (0 errors), and `assembleDebug`. The debug APK was uploaded and downloaded for signature verification. There are no automated online synchronization tests because no backend is configured.
