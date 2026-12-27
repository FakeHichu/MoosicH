# MoosicH 0.2.0 verification

27 December 2026 · Android · `com.moosich.player` · version code 2

The debug build is installed on the connected A001 running Android 16 (API 36). Its MediaSession resumed a local track, advanced from 2,889 to 4,533 ms, then paused. The queue stayed at 17 items and Android reported a transport notification. No test files were copied to the phone. No user data was cleared there.

The broader functional checks used a disposable Android 14 emulator (API 34), three locally generated nonmusical test signals with metadata and cover images, and a timestamped test text file. The emulator had no audible output. PASS below describes the exercise in that row. PARTIAL identifies remaining coverage.

## Builds

| Result | Command | Evidence |
| --- | --- | --- |
| PASS | `./gradlew clean` | Clean task completed |
| PASS | `./gradlew :app:compileDebugKotlin` | Kotlin compilation completed |
| PASS | `./gradlew :app:testDebugUnitTest --rerun-tasks` | 98 passed across 17 suites, 0 failed, 0 skipped |
| PASS | `./gradlew :app:assembleDebug` | [Debug APK](app/build/outputs/apk/debug/app-debug.apk), 19,146,306 bytes |
| PASS | `./gradlew :app:assembleDebugAndroidTest` | Test APK generated |
| PASS | `adb -s emulator-5574 shell am instrument -w com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner` | 2 passed, 0 failed in 13.9 seconds |
| PASS | `./gradlew :app:assembleRelease :app:lintDebug` | [Unsigned release APK](app/build/outputs/apk/release/app-release-unsigned.apk), 13,638,180 bytes. Lint found 0 errors and 16 warnings |
| PASS | `"$ANDROID_HOME/build-tools/34.0.0/apksigner" verify --verbose app/build/outputs/apk/debug/app-debug.apk` | Debug signature verified with v1 and v2 |

A second build from a fresh export of the staged Android and Gradle files passed the four required commands. The locally built debug APK, fresh export build and installed A001 base APK all had the same SHA-256 digest, `79e1286eefc754b3952ebb1b57fc0586f07ab035b77c50a5ca72c9e5d88febf6`.

APK links point to local build outputs. The repository excludes generated binaries. The release APK requires a release signature before installation or distribution. No release key, AAB or public upload was created. Release minification is off.

For the phone update, `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk` succeeded. `adb -s SERIAL shell am start -W -n com.moosich.player/.MainActivity` reported a cold launch in 1,364 ms. This is one observation. The device serial is omitted. The instrumentation suite ran only on the emulator, using a fresh app state.

## Acceptance checks

| Area | Result | What was checked |
| --- | --- | --- |
| Launch and permission | PASS | Phone update, package version and audio grant. Emulator cold start, permission denial, retry and grant |
| Library | PASS | Three MediaStore tracks, two albums, two artists, genre groups with 2 and 1 items, and a folder with all 3. Checked details, duration, metadata and cover display |
| Search and sorting | PASS | Searching by title, album and artist produced 3, 2 and 1 matches respectively. Automated coverage includes blank and unmatched queries and sort options |
| Additional document folders | PARTIAL | MediaStore folder navigation worked. Long-lived document tree access across storage removal and reinsertion needs hardware testing |
| Home and navigation | PASS | Home, Library, Playlists, Skins and Settings opened. Checked recent additions, continue listening, mini-player, full player, queue and audio settings |
| Now Playing and media controls | PASS | Phone play and pause via Android media commands. Emulator progress, previous, next, seek from 12 to 77 seconds, favourite toggle, artwork tint, elapsed and remaining times |
| Queue and modes | PASS | Queued three tracks, dragged item 3 ahead of item 2, selected a different item, removed an item and cleared the queue. Exercised shuffle, repeat off, one and all. Controller and UI assertions ran against the Android service |
| Playback service and notification | PASS | Playback continued after Home. Android media keys paused and resumed playback. The shade showed metadata and artwork. Its pause control and tap back to the player worked |
| Physical audio routes | PARTIAL | Audio focus, noisy route handling and pause on disconnect are configured. Audible quality, headset removal, Bluetooth transitions, lock-screen controls and phone calls were not verified |
| Playlists | PASS | Saved queue, renamed, rearranged, removed an entry, played on shuffle and deleted the test playlist. Persistence tests also cover duplicate handling, insertion and missing tracks |
| Favourites and listening history | PASS | Favourite, recent and frequent items appeared. After force-stop and launch, the favourite, history, playlist, queue, current item and position were restored |
| Six layouts | PASS | Viewed Obsidian, Neon Wave, Aurora, Retro Deck, Paper and Cyber in Now Playing. Checked differences in typography, artwork, controls, meters and timeline. Layout descriptions are in the [README](README.md#skin-studio) |
| Skin Studio | PASS | Gallery, switching, editing a copy of Retro Deck, live compact preview and save. The custom layout stayed active after restart |
| Skin sharing | PASS | Exported a 570-byte .mooskin through DocumentsUI, checked both ZIP entries, imported through the picker, previewed and applied it. The original and separate import survived restart. Automated tests cover malformed archives, size limits, unsafe paths, invalid values and defaults |
| Skin operations | PARTIAL | Custom fonts, undo, reset, delete and rename need a full device walkthrough |
| Equalizer | PASS | Emulator exposed five bands. Applied the Rock preset and checked that the switch, curve and gains persisted across a force-stop. Effect availability depends on the audio output |
| Lyrics | PASS | Opened the missing-lyrics state, attached a local LRC and observed the current timestamp highlighted. Tests cover parsing, malformed lines and embedded text |
| Visualizer | PASS | Opened waveform, bars and circular spectrum during playback. Analyzer tests cover PCM input. The unavailable-data fallback is labelled decorative. The regression test covers an empty buffer during pipeline drain |
| Settings and secondary tools | PARTIAL | Opened Settings and Audio. Tests cover timer logic, gain handling, queue snapshots, M3U matching and backup validation. Full file round trips for collection backups and M3U, custom EQ profiles, launcher widget interaction and timer expiry on hardware remain unverified |
| Layout and accessibility | PARTIAL | Checked 360 × 760 dp portrait, landscape and simulated tablet layouts. Fixed Paper's system bar contrast, loading state and empty lyrics state. No physical foldable, TalkBack walkthrough, large text sweep or frame pacing measurements |
| Reliability | PARTIAL | One ExoPlayer builder in AudioService. No crash observed during final checks. Fixed a playback error when Media3 drained an empty buffer. No extended battery, memory, overnight playback or very large library testing |

## Decisions and remaining release checks

- [Architecture and dependencies](README.md#architecture) and [D-025](DECISIONS.md#d-025--android-completion-mission) describe the single-module Compose integration, manual wiring, SQLite collections, DataStore settings, Media3 service and PCM visualization. The first database schema has no earlier production schema to migrate.
- The installed app has no internet or microphone permission. Media access uses Android audio permission or user-selected documents. The home-screen widget uses RemoteViews. Skin packages contain presentation data only.
- Lint reported dependency and target SDK notices, newer widget attributes, a backup attribute warning and a Compose runtime lint registry incompatibility. Some Compose rules were skipped. The local [lint report](app/build/reports/lint-results-debug.html) names them. JDK 21 also warns about Java 8 source and target settings. The project retains its existing SDK and Media3 versions.
- No release signing, publication, or third-party code and artwork import was performed. Verify current distribution requirements and dependency notices before publishing.

## Changed files

The previous ignore rules hid application sources. The inventory includes files brought under version control alongside new and revised code.

| Directory | Files |
| --- | --- |
| `app/src/androidTest/kotlin/com/moosich/player` | `NavigationTest.kt`, `PlaybackSessionTest.kt` |
| `app/src/main` | `AndroidManifest.xml` |
| `app/src/main/assets` | `Apache-2.0.txt` |
| `app/src/main/kotlin/com/moosich/player` | `MainActivity.kt`, `MoosicHApplication.kt` |
| `app/src/main/kotlin/com/moosich/player/app` | `AppDestination.kt`, `AppNavHost.kt`, `AppViewModel.kt` |
| `app/src/main/kotlin/com/moosich/player/core` | `Artwork.kt`, `ArtworkCache.kt`, `CoverTransition.kt`, `Dimensions.kt`, `Spectrum.kt` |
| `app/src/main/kotlin/com/moosich/player/core/theme` | `MoosicHTheme.kt` |
| `app/src/main/kotlin/com/moosich/player/data/backup` | `BackupArchive.kt`, `BackupManager.kt` |
| `app/src/main/kotlin/com/moosich/player/data/library` | `CollectionDatabase.kt`, `M3uParser.kt`, `MediaStoreSource.kt`, `PlaylistRules.kt`, `SafFolderSource.kt`, `TrackMapper.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/audio` | `AudioScreen.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/library` | `AddToPlaylistDialog.kt`, `BrowseScreen.kt`, `HomeContent.kt`, `LibraryRows.kt`, `LibraryTools.kt`, `LibraryViewModel.kt`, `SongMenu.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/lyrics` | `LyricsScreen.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/player` | `Hardware.kt`, `MiniPlayer.kt`, `PlayerScreen.kt`, `Transport.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/queue` | `QueueScreen.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/settings` | `BackupControls.kt`, `SettingsScreen.kt` |
| `app/src/main/kotlin/com/moosich/player/feature/skins` | `SkinEditorScreen.kt`, `SkinsScreen.kt`, `SkinsViewModel.kt` |
| `app/src/main/kotlin/com/moosich/player/lyrics` | `EmbeddedLyrics.kt`, `LrcParser.kt` |
| `app/src/main/kotlin/com/moosich/player/model` | `BandGain.kt`, `EqProfile.kt`, `PlaybackState.kt`, `PlayerColors.kt`, `Playlist.kt`, `Queue.kt`, `SkinConfig.kt`, `Track.kt` |
| `app/src/main/kotlin/com/moosich/player/playback/app` | `MediaMapping.kt`, `PlaybackController.kt`, `PlaybackRepositoryImpl.kt` |
| `app/src/main/kotlin/com/moosich/player/playback/audio` | `AudioRuntime.kt`, `EqualizerController.kt`, `ReplayGainProcessor.kt`, `SleepTimer.kt`, `SmartShuffleManager.kt` |
| `app/src/main/kotlin/com/moosich/player/playback/service` | `AudioService.kt`, `PlayHistoryRecorder.kt` |
| `app/src/main/kotlin/com/moosich/player/playback/widget` | `PlaybackWidget.kt` |
| `app/src/main/kotlin/com/moosich/player/repository` | `CollectionSnapshot.kt`, `EqRepository.kt`, `LibraryOptions.kt`, `LibraryRepository.kt`, `LibraryRepositoryImpl.kt`, `LyricsRepository.kt`, `PlaybackRepository.kt`, `PlaylistRepository.kt`, `PlaylistRepositoryImpl.kt`, `SkinFont.kt`, `SkinPackage.kt`, `SkinPresets.kt`, `SkinRepository.kt`, `SkinRepositoryImpl.kt` |
| `app/src/main/res/drawable` | `ic_launcher.xml`, `ic_widget_next.xml`, `ic_widget_pause.xml`, `ic_widget_play.xml`, `ic_widget_surface.xml` |
| `app/src/main/res/layout` | `playback_widget.xml` |
| `app/src/main/res/values` | `strings.xml`, `styles.xml`, `widget_strings.xml` |
| `app/src/main/res/xml` | `playback_widget_info.xml` |
| `app/src/test/kotlin/com/moosich/player` | `EqProfileTest.kt`, `LaunchTest.kt`, `LibraryRepositoryTest.kt`, `QueueTest.kt`, `RepeatTest.kt`, `ShuffleTest.kt`, `SkinTest.kt`, `TrackModelTest.kt` |
| `app/src/test/kotlin/com/moosich/player/data/backup` | `BackupArchiveTest.kt` |
| `app/src/test/kotlin/com/moosich/player/data/library` | `CollectionPersistenceTest.kt`, `LibraryBehaviorTest.kt` |
| `app/src/test/kotlin/com/moosich/player/lyrics` | `LrcParserTest.kt` |
| `app/src/test/kotlin/com/moosich/player/playback` | `AudioDrainTest.kt`, `AudioTest.kt`, `MediaSessionMappingTest.kt` |
| `app/src/test/kotlin/com/moosich/player/repository` | `SkinPackageTest.kt`, `SkinRepositoryTest.kt` |

- `.gitignore` tracks source, settings and the wrapper while excluding builds, local configuration and signing keys.
- `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties` and `app/build.gradle.kts` define the module, toolchain, dependency versions and tests.
- `DECISIONS.md`, `README.md`, `TASKS.md` and `VERIFICATION.md` record integration decisions, usage and test results.
- Removed the unused root `classes.jar` and stopped tracking 709 generated files under `app/build/`. Gradle recreates the outputs locally.
