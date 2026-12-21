# Testing

Run the rule tests and Android lint with:

```sh
./gradlew testDebugUnitTest lintDebug
```

The unit suite covers die range, entry, legal and illegal movement, captures, safe cells, exact finish, win detection, extra turns, the three-sixes rule, state recovery, and deterministic AI choice. The workflow runs these checks and builds a debug APK.

The current workspace did not include a JDK or Android SDK when this project was created, so local test/lint/build results are not yet verified. There are no automated online synchronization tests because no backend is configured.
