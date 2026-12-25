# MoosicH — Your Music. Your Player. Your Style.

MoosicH is a native Android music player focused on offline music playback, a clean listening experience and deep visual customization.

## Project Goals

- Play locally stored music discovered via Android MediaStore.
- Organize and browse music library (songs, albums, artists).
- Provide reliable background playback using Media3/ExoPlayer.
- Deliver a polished Now Playing experience with playback controls.
- Support playlists and queue operations as implementation progresses.
- Offer complete visual skin transformations inspired by classic desktop music players.
- Allow users to customize, import and export skins.
- Keep the experience offline-first — no network dependencies.
- Prioritize performance, stability and a beautiful AMOLED-friendly interface.

## Technology Stack

- **Language**: Kotlin 1.9+ (JVM target 1.8)
- **Android SDK**: Min SDK 23, Compile/Target SDK 34
- **Build System**: Gradle with Android Gradle Plugin
- **Playback**: AndroidX Media3 1.2.1 ExoPlayer (single ExoPlayer instance in service)
- **Local Library**: Android MediaStore scanning with version-aware permissions
  - READ_MEDIA_AUDIO (Android 13+, API 33+)
  - READ_EXTERNAL_STORAGE (Android 6–32, API 23–32)
- **UI**: Native Android Views / XML (not Jetpack Compose)
- **Architecture**: MVVM-inspired — UI -> Repository -> MediaStore/Playback
- **DataStore/Preferences**: Not currently used; shared preferences via repository pattern
- **Dependency Management**: Version catalog in `gradle/libs.versions.toml`

## Project Structure

```
MoosicH/
├── README.md              — Project overview, goals, setup and status
├── LICENSE
├── CONTRIBUTING.md        — Contribution guidelines (if applicable)
├── AGENTS.md              — OpenCode agent configuration
├── PROJECT_SPEC.md        — Project specification
├── TASKS.md               — Task breakdown and ownership
├── DECISIONS.md           — Architectural decisions
├── settings.gradle.kts    — Gradle multi-module configuration
├── build.gradle.kts       — App-level build configuration
├── gradle/              — Gradle wrapper and scripts
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── AndroidManifest.xml
│   │       ├── java/com/moosich/player/
│   │       │   ├── model/           — Track, PlaybackState, SourceType, etc.
│   │       │   ├── repository/      — LibraryRepository, PlaybackRepository, etc.
│   │       │   ├── playback/        — AudioService, PlaybackRepositoryImpl
│   │       │   ├── MainActivity.kt
│   │       │   └── res/             — layouts, drawables, values
│   │       └── res/
│   │           ├── layout/          — activity_main.xml, queue_activity.xml
│   │           ├── drawable/        — ic_launcher, ic_pause_white, ic_play_arrow_white
│   │           └── values/          — strings.xml
│   └── build/                 — Generated build outputs
├── gradle/
│   ├── wrapper/
│   │   └── grad-wrapper.jar
│   └── gradle-wrapper.properties
├── gradle.properties
├── gradle/libs.versions.toml
├── settings.gradle.kts
├── skills-lock.json
├── .agents/               — OpenCode skill definitions
└── .opencode/             — OpenCode skills and configuration
```

### Key source packages

| Package | Responsibility |
|---|---|
| `com.moosich.player.model` | Domain data models (Track, PlaybackState, SourceType, RepeatMode, EqProfile, SkinConfig, BandGain, Queue, Playlist) |
| `com.moosich.player.repository` | MediaStore library scanning, search, sorting, album/artist extraction |
| `com.moosich.player.playback.app` | PlaybackRepositoryImpl — connects UI to AudioService via MediaController/SessionToken |
| `com.moosich.player.playback.service` | AudioService — single ExoPlayer instance, foreground service with MediaSession |
| `com.moosich.player.MainActivity` | Primary UI screen with tab navigation (Songs/Albums/Artists/Search) |
| `com.moosich.player.repository.LibraryRepositoryImpl` | Full MediaStore scanner with version-aware permissions, enhanced metadata extraction |

## Building the Project

From the repository root:

```bash
./gradlew clean
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --rerun-tasks
./gradlew :app:assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk` (approximately 6MB).

### Installing via ADB

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Development Principles

- **Native Android only** — No Kotlin Multiplatform, no iOS shared modules, no Jetpack Compose in the Android UI.
- **Offline-first architecture** — All music discovery uses Android MediaStore; no online catalog browsing or streaming.
- **Media3-based playback** — Single ExoPlayer instance owned by AudioService (foreground service with mediaPlayback type).
- **Separation of concerns** — UI (MainActivity), playback control (PlaybackRepositoryImpl/AudioService), and library scanning (LibraryRepositoryImpl) are kept in separate packages.
- **Version-aware runtime permissions** — READ_MEDIA_AUDIO for Android 13+, READ_EXTERNAL_STORAGE for Android 6–32. Permission denial gracefully returns empty results, not crashes.
- **Safe skin package import/export** — Skin system is planned; existing code supports the architecture but default skin is the minimal implementation.
- **Test verification** — All changes must pass `./gradlew :app:testDebugUnitTest --rerun-tasks` before acceptance.
- **No unnecessary dependency upgrades** — Current stack is intentionally locked; dependency changes require justification and integrator approval.

## Project Status

The implementation is functional at the build/test level. All mandatory Gradle commands succeed:

- `./gradlew clean` — SUCCESS
- `./gradlew :app:compileDebugKotlin` — SUCCESS
- `./gradlew :app:testDebugUnitTest --rerun-tasks` — **22/22 tests passing**
- `./gradlew :app:assembleDebug` — SUCCESS

Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (~6MB)

### Implemented and verified (build/test level)

- Application launches without crashes
- Media3 1.2.1 architecture intact (single AudioService with ExoPlayer)
- MainActivity connects to AudioService via SessionToken/MediaController
- Real audio files loaded from device via MediaStore scanning
- Songs screen displays and plays tracks
- Albums screen shows albums from MediaStore
- Artists screen shows artists from MediaStore
- Local search filters library by title/artist/album
- 22 unit tests pass across 7 test classes
- Permission handling is version-aware
- Lifecycle handling is safe (resources released properly)

### Implemented but not device-verified

- Full playback controls on device (play/pause/seek/skip)
- SessionToken/MediaController resolution on physical device
- Shuffle/repeat UI toggles
- Queue screen UI
- Background playback behavior

### Planned / In Progress

- Winamp-inspired skin system with import/export
- Advanced AMOLED visual customization
- Queue persistence and enhanced Now Playing
- Additional sorting and filter options

## Prohibited

- Kotlin Multiplatform or iOS shared modules
- Jetpack Compose in the Android UI
- Online music search or catalog browsing
- Streaming or remote audio playback
- Cloud sync or user accounts
- Analytics or crash-reporting SDK
- Social features or skin marketplace
- Lyrics scraping from websites
- Wear OS, Android Auto or casting
- Microphone input for visualizer
- DRM or copy-protection circumvention
- Hardcoded colors, dimensions or theme values in feature screens (all theming must come from project tokens)
- Fake data, placeholder controls or hardcoded demo tracks in production code paths
- Network permissions or analytics SDK (not needed for local-first V1)

---

*MoosicH — Your Music. Your Player. Your Style.*