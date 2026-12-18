# MoosicH - Android Music Player

MoosicH is an Android-native music player application built with Kotlin.

## Package
`com.moosich.player`

## Architecture
- **Min SDK**: 23
- **Compile SDK**: 34
- **Target SDK**: 34
- **AGP**: 8.2.0
- **Kotlin**: 1.9.23
- **Media3**: 1.2.1
- **UI**: Native Android Views/XML (not Compose)

## Build Commands
From the repository root:

```bash
./gradlew clean
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --rerun-tasks
./gradlew :app:assembleDebug
```

## Project Status
- **MH-003**: MediaSessionService MediaController integration ✅
- **MH-004**: Local music library with MediaStore scanning ✅
- **MH-005**: Now Playing interface (base Activity) ✅

## Current Features
- PlaybackService with MediaSession and ExoPlayer
- MediaController connection from MainActivity
- MediaStore audio library scanning
- Permission handling (Android 6 through Android 14+)
- 34 unit tests passing

## Prohibited
- Kotlin Multiplatform, iOS, shared modules
- Jetpack Compose
- Unnecessary dependency upgrades