# PREMIUM LUDO

Native Android Ludo in Kotlin and Jetpack Compose. The current implementation is an offline playable build with local pass-and-play and three computer difficulty settings. The rules engine is plain Kotlin and separate from UI code.

## What's included

- Four-colour board, four tokens per player, home entry on six, safe cells, capture, exact finish, extra turns, three-sixes rule, and win detection.
- Local games for 2–4 players and one human against three AI players.
- Easy seeded-random legal AI, plus medium/hard legal scoring AI.
- Saved settings and resumable current match through Preferences DataStore.
- Dark/light appearance choice, sound tone and vibration controls, English/Hindi language preference controls.
- Unit tests for the core rules and an Android CI workflow.

This repository does **not** yet contain online multiplayer, account auth, Room match history, complete Hindi translations, custom avatars, or a signed release APK. Online UI is intentionally absent until a server-authoritative service is deployed and configured.

## Architecture

`game/LudoEngine.kt` owns legal rolls, moves, captures, turns, and the finish state. `LudoAi` sees only the current state and legal moves. `ui/GameViewModel.kt` coordinates actions and AI coroutines. Compose screens render state and dispatch actions; they do not compute legal moves. `data/SettingsStore.kt` persists settings and the compact current-game snapshot.

## Build and install

See [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md). Android Studio with JDK 17 and Android SDK 35 is required. The GitHub Actions workflow publishes the debug APK as a workflow artifact after successful checks.

The [GitHub Actions page](https://github.com/akahiran844506-create/PREMIUM_LUDO_GAME/actions) shows builds for the feature branch.

## Online service

See [ONLINE_BACKEND_SETUP.md](ONLINE_BACKEND_SETUP.md) for the recommended architecture and exact work still needed. No backend credentials are included.

## Privacy

The app requests no internet permission. Local settings and match state stay on device. See [PRIVACY.md](PRIVACY.md).
