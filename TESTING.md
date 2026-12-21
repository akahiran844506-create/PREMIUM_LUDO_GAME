# Testing

Run the rule tests and Android lint with:

```sh
./gradlew testDebugUnitTest lintDebug
```

The unit suite covers die range, entry, legal and illegal movement, captures, safe cells, exact finish, win detection, extra turns, the three-sixes rule, state recovery, and deterministic AI choice. The workflow runs these checks and builds a debug APK.

This ARM64 Termux workspace does not provide the supported Ubuntu Android SDK toolchain, so a local Gradle result is not used as a release check. The GitHub Actions workflow provisions JDK 17 and Android SDK 35 and is the authoritative test/lint/debug-APK check. No successful Actions run is being claimed until the pushed workflow completes. There are no automated online synchronization tests because no backend is configured.
