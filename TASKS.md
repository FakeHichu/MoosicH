# MoosicH — Task List

> **Android 0.2.0** · Integration and release QA (MH-019 and MH-030) are in review. See [verification results](VERIFICATION.md) for implemented features, device coverage and outstanding checks. The original work breakdown below retains its planning statuses. [D-025](DECISIONS.md#d-025--android-completion-mission) records changes to storage, UI and playback integration.

> Owner legend: **INT** = Integrator · **A** = Agent A (Library data) · **B** = Agent B (Playback engine) · **C** = Agent C (Skin Studio) · **D** = Agent D (Library UI) · **E** = Agent E (Player UI) · **F** = Agent F (Lyrics & visualizer)
>
> Status values: `BACKLOG` · `READY` · `IN_PROGRESS` · `REVIEW` · `BLOCKED` · `DONE`
>
> **Rule:** No parallel agent may begin until all tasks it depends on are `DONE`. Do not start Stage 2 tasks until MH-002 is `DONE`.

---

## Stage 0 — Project skeleton (sequential · INT)

### MH-001 — Android project skeleton and clean build

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | — |

**Scope:**
- Create Android Studio project with Gradle Kotlin DSL.
- Configure root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`.
- Create `gradle/libs.versions.toml` with version catalog entries for: Kotlin, AGP, Compose BOM, Material 3, Media3, Room, DataStore, Kotlin serialization, JUnit, AndroidX Test.
- Set application ID `com.moosich.player`, min SDK 23, target SDK (current stable).
- Add minimal `AndroidManifest.xml` with launcher activity.
- Add `MainActivity.kt` with an empty `setContent {}`.
- Add `MoosicHApplication.kt`.
- Add `AppDestination.kt` and `AppNavHost.kt` stubs (compile-only, no routes yet).
- Prove clean build: `./gradlew assembleDebug`.

**Owned files:**
```
settings.gradle.kts
build.gradle.kts
gradle/libs.versions.toml
gradle.properties
app/build.gradle.kts
app/src/main/AndroidManifest.xml
app/src/main/java/com/moosich/player/MoosicHApplication.kt
app/src/main/java/com/moosich/player/MainActivity.kt
app/src/main/java/com/moosich/player/app/AppNavHost.kt
app/src/main/java/com/moosich/player/app/AppDestination.kt
README.md
```

**Acceptance criteria:**
- `./gradlew assembleDebug` exits 0 with no errors.
- App installs and launches on an emulator or device.
- No feature code present.

---

## Stage 1 — Shared contracts (sequential · INT)

### MH-002 — Domain models and repository interfaces

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-001 |

**Scope:**
- Create all domain model files listed in ARCHITECTURE.md §4, including updated `Track` (with `genre`, `albumArtist`, `composer`, `year`, `trackNumber`, `discNumber`), `PlaybackState` (with `audioSessionId`, `playbackSpeed`, `smartShuffleEnabled`, `stopAfterCurrent`, `currentQueueIndex`), `EqProfile`, `BandGain`, `PlayerColors`.
- Create all repository interface files listed in ARCHITECTURE.md §4.4, including updated `LibraryRepository` (genre, exclusion, rating), updated `PlaybackRepository` (speed, smart shuffle, stop-after-current, queue persistence), updated `PlaylistRepository` (smart playlists, M3U, save-queue), and new `EqRepository`.
- Create `PlaybackController` interface (ARCHITECTURE.md §4.5), including `audioSessionId`, `setPlaybackSpeed`, `setSmartShuffleEnabled`, `setStopAfterCurrent`.
- Create `LocalPlayerColors.kt` with `PlayerColors` data class and `LocalPlayerColors` composition local.
- Create `AppDestination` entries for all five bottom-nav routes and the additional routes in ARCHITECTURE.md §5, including the new `library/genres/{genreName}` route.
- Create `MoosicHTheme.kt` stub (empty Material 3 theme, no skin logic yet).
- Create `PreferenceKeys` object with all keys listed in ARCHITECTURE.md §18.
- Compile-verify all contracts: `./gradlew :app:compileDebugKotlin`.

**Owned files:**
```
app/src/main/java/com/moosich/player/domain/model/Track.kt
app/src/main/java/com/moosich/player/domain/model/SkinConfig.kt
app/src/main/java/com/moosich/player/domain/model/PlaybackState.kt
app/src/main/java/com/moosich/player/domain/model/Queue.kt
app/src/main/java/com/moosich/player/domain/model/Playlist.kt
app/src/main/java/com/moosich/player/domain/model/SleepTimer.kt
app/src/main/java/com/moosich/player/domain/model/EqProfile.kt
app/src/main/java/com/moosich/player/domain/model/PlayerColors.kt
app/src/main/java/com/moosich/player/domain/repository/LibraryRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaybackRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaylistRepository.kt
app/src/main/java/com/moosich/player/domain/repository/SkinRepository.kt
app/src/main/java/com/moosich/player/domain/repository/EqRepository.kt
app/src/main/java/com/moosich/player/playback/controller/PlaybackController.kt
app/src/main/java/com/moosich/player/core/designsystem/theme/MoosicHTheme.kt
app/src/main/java/com/moosich/player/core/designsystem/theme/LocalPlayerColors.kt
app/src/main/java/com/moosich/player/app/AppDestination.kt
app/src/main/java/com/moosich/player/app/AppNavHost.kt
```

**Acceptance criteria:**
- All model and interface files compile without errors.
- No implementation code present — interfaces only.
- `Track` includes all new metadata fields; all are nullable.
- `PlaybackState` includes `audioSessionId`, `playbackSpeed`, `smartShuffleEnabled`, `stopAfterCurrent`.
- `PlaybackController` interface includes `setPlaybackSpeed`, `setSmartShuffleEnabled`, `setStopAfterCurrent`.
- All five bottom-nav destinations, the genre route and other additional routes are declared in `AppDestination`.
- `MoosicHTheme` wraps `MaterialTheme` and app displays with a default Material 3 theme.
- `PreferenceKeys` object compiles with all keys from ARCHITECTURE.md §18.

---

## Stage 2 — Parallel feature implementation

> All Stage 2 tasks depend on MH-002. Begin only after MH-002 is `DONE` and committed.

---

### MH-003 — MediaStore scanner

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | A |
| Depends on | MH-002 |

**Scope:**
- Implement `MediaStoreSource`: query `MediaStore.Audio.Media` using the correct permission for the running Android version.
- Query columns: ID, URI, title, artist, album artist, album, genre (API 30+ directly; pre-API 30 via `MediaStore.Audio.Genres`), composer, year, track number, disc number, duration, date added, album ID, album art URI.
- Run query on an IO dispatcher; never on main thread.
- Handle: permission not granted, permission permanently denied, no results, query failure.
- Return `List<Track>` mapped through `TrackMapper`.
- Apply folder exclusion: before returning, filter out tracks whose URI path starts with any path in the `ExcludedFolderDao` list.
- Register a `ContentObserver` on `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI` and emit a debounced (500 ms) re-scan signal when changes are detected. The observer must be unregistered when the source is no longer used.
- On first successful scan, check if any tracks originate from known system paths (`Notifications/`, `Ringtones/`, `Alarms/`, `WhatsApp/`). If so, include a `suggestedExclusions: List<String>` in the scan result for the UI to offer as exclusion suggestions.
- Write unit tests for `TrackMapper` using fake cursor data, covering all new fields.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/media/MediaStoreSource.kt
app/src/main/java/com/moosich/player/data/mapper/TrackMapper.kt
app/src/test/java/com/moosich/player/data/mapper/TrackMapperTest.kt
```

**Acceptance criteria:**
- Returns mapped `Track` list on a device/emulator with audio files.
- `genre`, `year`, `trackNumber` are populated when available in tags.
- Returns an appropriate error/empty result when permission is denied.
- `TrackMapper` unit tests pass for valid row, missing optional fields, null values and all new fields.
- Content observer fires a debounced re-scan when a file is added to the device.
- Tracks in excluded folders do not appear in the result list.
- No main-thread I/O.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.mapper.TrackMapperTest"
```

---

### MH-004 — SAF folder source

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | A |
| Depends on | MH-002 |

**Scope:**
- Implement `SafFolderSource`: accept a tree URI, scan `DocumentFile` tree for supported audio MIME types.
- Persist folder URI to `MusicFolderEntity` through the DAO (read the DAO; do not create the database — that is integrator-owned).
- Handle revoked permissions gracefully (catch `SecurityException`, report failure, do not crash).
- Handle folder with no supported audio files.
- Run scanning off the main thread.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/media/SafFolderSource.kt
app/src/main/java/com/moosich/player/data/local/database/entity/MusicFolderEntity.kt
app/src/main/java/com/moosich/player/data/local/database/dao/MusicFolderDao.kt
```

**Acceptance criteria:**
- Scanning a folder URI returns audio `Track` items.
- A revoked URI logs the failure and returns an empty list without crashing.
- Entity and DAO compile against the existing `MoosicHDatabase` schema (integrator wires the DAO).

---

### MH-005 — Playback service and controller

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-002 |

**Scope:**
- Implement `MoosicHPlaybackService` extending `MediaSessionService`.
- Create exactly one `ExoPlayer` instance inside the service. Build it with a custom `DefaultRenderersFactory` that inserts `ReplayGainProcessor` into the audio processor chain before EQ effects.
- Implement `PlaybackController` interface backed by a `MediaController` / session connection.
- Expose `StateFlow<PlaybackState>` from the controller, including `audioSessionId`.
- Implement queue using `setMediaItems()` with the full list — never sequential per-track `prepare()`. This is what enables gapless playback.
- Implement: play, pause, resume, seek, next, previous, shuffle, smart shuffle, repeat modes.
- Implement `setPlaybackSpeed(speed: Float)` via `ExoPlayer.setPlaybackParameters(PlaybackParameters(speed, 1.0f))`.
- Implement `setStopAfterCurrent(stop: Boolean)`: when true, the service adds a one-shot `Player.Listener` that calls `pause()` when the current media item transition fires.
- Implement queue operations: add, remove, reorder (all via `setMediaItems()` rebuild with current position retained).
- Implement `SmartShuffleManager` as an in-memory session-only shuffle bias.
- Implement `ReplayGainProcessor`: reads per-track replay gain from `MediaMetadataRetriever` or embedded tag parsing; applies dB-to-linear gain factor to PCM samples. Mode (TRACK / ALBUM / DISABLED) read from `AppPreferencesDataStore`.
- Implement persistent queue state: on `onMediaItemTransition`, `onPlaybackStateChanged` and queue-modification events, write to DataStore (debounced 1 s). On `onCreate`, attempt to restore from DataStore before creating `MediaSession`.
- Handle audio focus (request and abandon).
- Handle becoming-noisy (headphone disconnect).
- Handle deleted/unavailable media URIs without crashing playback.
- Release all resources on service destroy.
- Expose `audioSessionId` changes via `ExoPlayer.AudioSessionIdListener`; update `PlaybackState.audioSessionId` on change.
- Declare required foreground service and media service manifest entries — but do not edit `AndroidManifest.xml` directly. Write the required entries as a comment block in a `MANIFEST_ADDITIONS.md` file for the integrator to apply.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/service/MoosicHPlaybackService.kt
app/src/main/java/com/moosich/player/playback/controller/PlaybackControllerImpl.kt
app/src/main/java/com/moosich/player/playback/queue/QueueManager.kt
app/src/main/java/com/moosich/player/playback/audio/ReplayGainProcessor.kt
app/src/main/java/com/moosich/player/playback/audio/SmartShuffleManager.kt
app/src/main/java/com/moosich/player/data/repository/PlaybackRepositoryImpl.kt
app/src/test/java/com/moosich/player/playback/audio/ReplayGainProcessorTest.kt
app/src/test/java/com/moosich/player/playback/audio/SmartShuffleManagerTest.kt
MANIFEST_ADDITIONS.md
```

**Acceptance criteria:**
- Audio plays, pauses and seeks correctly.
- Gapless: two consecutive tracks transition without silence gap (verified manually with a live album).
- Playback speed 1.5× applied correctly with no pitch change.
- ReplayGain: track with `REPLAYGAIN_TRACK_GAIN = -6 dB` plays at noticeably lower volume than without gain.
- Stop-after-current stops at end of current track without stopping mid-track.
- Queue state restored after service process kill and relaunch.
- Playback continues with the screen locked and app backgrounded.
- Notification and lock-screen controls appear and function.
- `PlaybackState.audioSessionId` is non-zero when playing.
- Audio focus interruption (phone call) pauses playback and resumes after.
- Headphone disconnect pauses playback.
- No second ExoPlayer instance is created anywhere.
- All resources released cleanly on service stop.
- `ReplayGainProcessor` unit tests pass for 0 dB, +3 dB, -6 dB gain and absent tag.
- `SmartShuffleManager` unit tests pass: deprioritizes recent tracks, resets on queue change.

**Test commands:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.audio.ReplayGainProcessorTest"
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.audio.SmartShuffleManagerTest"
```

---

### MH-006 — Library repository

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | A |
| Depends on | MH-003, MH-004 |

**Scope:**
- Implement `LibraryRepositoryImpl` satisfying the full `LibraryRepository` interface.
- Compose `MediaStoreSource` and `SafFolderSource` into a single observable track list.
- Implement `observeAlbums()`, `observeArtists()` and `observeGenres()` by grouping tracks.
- Implement `search(query)`: title, artist, album and genre match, case-insensitive.
- Implement `scan()` to trigger a fresh MediaStore query.
- Implement folder add/remove delegating to `SafFolderSource` / DAO.
- Implement `observeExcludedFolders()`, `addExcludedFolder()` and `removeExcludedFolder()` via `ExcludedFolderDao`.
- Implement `observeRating()` and `setRating()` via `TrackRatingDao`.
- Write unit tests for search, sort and genre-grouping logic using fake track lists.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/repository/LibraryRepositoryImpl.kt
app/src/test/java/com/moosich/player/data/repository/LibraryRepositoryImplTest.kt
```

**Acceptance criteria:**
- `observeTracks()` emits combined MediaStore + SAF tracks, with excluded folders filtered out.
- `search("query")` returns correct filtered list; empty query returns all tracks.
- `observeGenres()` groups tracks by genre; tracks with null genre appear in an "Unknown" group.
- `observeAlbums()` groups correctly with no duplicates.
- Rating set via `setRating()` is returned by `observeRating()` on the same URI.
- Repository unit tests pass for search, sort (all keys including genre), exclusion filter and empty-library cases.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.repository.LibraryRepositoryImplTest"
```

---

### MH-007 — Room database: playlists, favorites, history, skins

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-002 |

**Scope:**
- Define all Room entities listed in ARCHITECTURE.md §9: `PlaylistEntity`, `PlaylistTrackCrossRef` (using `track_uri`), `FavoriteEntity` (using `track_uri`), `PlayHistoryEntity` (both `track_id` and `track_uri`), `CustomSkinEntity`, `MusicFolderEntity`, `EqProfileEntity`, `TrackRatingEntity`, `ExcludedFolderEntity`.
- Implement all DAOs: `PlaylistDao`, `FavoriteDao`, `PlayHistoryDao`, `CustomSkinDao`, `EqProfileDao`, `TrackRatingDao`, `ExcludedFolderDao`, `MusicFolderDao`.
- Implement `MoosicHDatabase` with schema version 1 and an empty migration strategy comment.
- Implement `PlaylistRepositoryImpl` satisfying the full `PlaylistRepository` interface, including smart auto-playlists queries and M3U import/export stub (M3U parsing logic lives in MH-022; this task wires it in).
- Implement `SkinRepositoryImpl` satisfying `SkinRepository` including built-in presets.
- Implement `EqRepositoryImpl` satisfying `EqRepository` including built-in profiles (Flat, Rock, Pop, Classical, Jazz, Bass Boost, Vocal Clarity).
- Implement `AppPreferencesDataStore` with all keys from `PreferenceKeys` (ARCHITECTURE.md §18).
- Write instrumentation tests for each DAO covering insert, query, update and delete.
- Write unit tests for `EqProfileMapper` round-trip (bands JSON) and `SkinMapper` round-trip.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/database/MoosicHDatabase.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlaylistEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlaylistTrackCrossRef.kt
app/src/main/java/com/moosich/player/data/local/database/entity/FavoriteEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlayHistoryEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/CustomSkinEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/MusicFolderEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/EqProfileEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/TrackRatingEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/ExcludedFolderEntity.kt
app/src/main/java/com/moosich/player/data/local/database/dao/PlaylistDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/FavoriteDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/PlayHistoryDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/CustomSkinDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/EqProfileDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/TrackRatingDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/ExcludedFolderDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/MusicFolderDao.kt
app/src/main/java/com/moosich/player/data/local/datastore/AppPreferencesDataStore.kt
app/src/main/java/com/moosich/player/data/mapper/PlaylistMapper.kt
app/src/main/java/com/moosich/player/data/mapper/SkinMapper.kt
app/src/main/java/com/moosich/player/data/mapper/EqProfileMapper.kt
app/src/main/java/com/moosich/player/data/repository/PlaylistRepositoryImpl.kt
app/src/main/java/com/moosich/player/data/repository/SkinRepositoryImpl.kt
app/src/main/java/com/moosich/player/data/repository/EqRepositoryImpl.kt
app/src/androidTest/java/com/moosich/player/data/local/database/PlaylistDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/FavoriteDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/CustomSkinDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/EqProfileDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/TrackRatingDaoTest.kt
app/src/test/java/com/moosich/player/data/mapper/SkinMapperTest.kt
app/src/test/java/com/moosich/player/data/mapper/EqProfileMapperTest.kt
```

**Acceptance criteria:**
- All DAOs pass instrumentation insert/query/update/delete tests.
- `PlaylistRepositoryImpl` preserves track order using `track_uri` as the durable reference.
- Smart auto-playlist queries (`observeMostPlayed`, `observeRecentlyPlayed`, `observeRecentlyAdded`, `observeTopRated`) return correctly sorted, non-empty results when history/rating data exists.
- `SkinRepositoryImpl` returns six built-in presets and persists/restores custom skins.
- `EqRepositoryImpl` returns seven built-in profiles; user profiles save and load correctly.
- Skin round-trip test passes.
- EQ profile round-trip test passes (bands JSON → `EqProfile` → bands JSON equals original).
- Active skin ID and active EQ profile ID persist across DataStore read/write.
- All `PreferenceKeys` read and write correctly.

**Test commands:**
```
./gradlew :app:connectedDebugAndroidTest --tests "com.moosich.player.data.local.database.*"
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.mapper.SkinMapperTest"
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.mapper.EqProfileMapperTest"
```

---

### MH-008 — Navigation host and app shell

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-001, MH-002 |

**Scope:**
- Implement `AppNavHost` with all declared routes from `AppDestination`.
- Wire bottom navigation using `MoosicHBottomBar`.
- Add `MoosicHScaffold` wrapping content with the bottom bar and `MiniPlayer` slot.
- `MiniPlayer` renders only when `PlaybackState.currentTrack != null`; tapping navigates to `player`.
- Each screen composable is a stub `Box` with a `Text` label — real screens are wired in MH-009 through MH-013.
- Verify correct back-stack behavior (back from a bottom-nav destination goes to Home, not system back crashes).
- Verify MiniPlayer appears and disappears correctly in Compose UI tests.

**Owned files:**
```
app/src/main/java/com/moosich/player/app/AppNavHost.kt
app/src/main/java/com/moosich/player/app/AppDestination.kt
app/src/main/java/com/moosich/player/app/AppViewModel.kt
app/src/main/java/com/moosich/player/core/designsystem/component/MoosicHScaffold.kt
app/src/main/java/com/moosich/player/core/designsystem/component/MoosicHBottomBar.kt
app/src/main/java/com/moosich/player/core/designsystem/component/MiniPlayer.kt
app/src/androidTest/java/com/moosich/player/app/NavigationTest.kt
```

**Acceptance criteria:**
- App launches showing Home stub.
- Tapping each bottom-nav item navigates to the correct destination without crashing.
- Back-stack behavior is correct.
- `MiniPlayer` is hidden when no track is playing; visible when `PlaybackState.currentTrack != null`.
- Navigation test passes.

---

### MH-009 — Home, library and search screens

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | D |
| Depends on | MH-006, MH-008 |

**Scope:**
- Implement `HomeScreen` and `HomeViewModel`: recently played, recently added, favorites, current track. Sections are configurable via a `HomeSectionConfig` read from DataStore (which sections are visible and their order). Default shows all sections.
- Implement `LibraryScreen` and `LibraryViewModel`: all songs, albums, artists, genres, folders tabs.
- Implement `GenreDetailScreen` and backing ViewModel: list of tracks in a genre.
- Implement `SearchScreen` and `SearchViewModel`: real-time search with debounce (300 ms), searches title, artist, album, genre.
- Handle states: loading, permission required, permission permanently denied, empty library, error.
- Sort controls: title, artist, album, date added, duration, genre.
- When first scan detects system-folder tracks (`suggestedExclusions`), show a one-time dismissible banner in `HomeScreen` or `LibraryScreen` offering to exclude them.
- All content from repository; no hardcoded tracks.
- Artwork loaded asynchronously with placeholder.
- Touch targets ≥ 48dp; respect font scaling.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/home/HomeScreen.kt
app/src/main/java/com/moosich/player/feature/home/HomeViewModel.kt
app/src/main/java/com/moosich/player/feature/library/LibraryScreen.kt
app/src/main/java/com/moosich/player/feature/library/LibraryViewModel.kt
app/src/main/java/com/moosich/player/feature/library/albums/AlbumDetailScreen.kt
app/src/main/java/com/moosich/player/feature/library/artists/ArtistDetailScreen.kt
app/src/main/java/com/moosich/player/feature/library/genres/GenreDetailScreen.kt
app/src/main/java/com/moosich/player/feature/search/SearchScreen.kt
app/src/main/java/com/moosich/player/feature/search/SearchViewModel.kt
app/src/main/java/com/moosich/player/core/designsystem/component/TrackRow.kt
app/src/main/java/com/moosich/player/core/designsystem/component/AlbumArtwork.kt
app/src/main/java/com/moosich/player/core/designsystem/component/EmptyState.kt
app/src/main/java/com/moosich/player/core/designsystem/component/PermissionState.kt
app/src/main/java/com/moosich/player/core/designsystem/component/LoadingState.kt
```

**Acceptance criteria:**
- Library displays real tracks from `LibraryRepository`.
- Genre tab shows genres; tapping a genre shows its tracks.
- Sorting changes the displayed order; genre sort works.
- Search filters tracks within 300 ms of last keystroke; genre field included in search.
- Empty library shows `EmptyState` component.
- Permission-denied shows `PermissionState` component with rationale.
- System-folder suggestion banner appears when `suggestedExclusions` is non-empty; dismissing it persists the dismissal.
- No hardcoded track data anywhere.
- No colors hardcoded in feature files; all from `MaterialTheme`.

---

### MH-010 — Now Playing and mini-player UI

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | E |
| Depends on | MH-005, MH-008 |

**Scope:**
- Implement `PlayerScreen` and `PlayerViewModel`.
- Controls: play/pause, seek, previous, next, shuffle toggle (with smart shuffle indicator), repeat mode cycle, playback speed selector, stop-after-current toggle.
- Show: album artwork, track title, artist, album, position/duration, track rating (star tap to rate 1–5).
- Position updates at a sensible rate (≤ 500 ms interval).
- Queue view: list of queued tracks; tap to skip to that track; support remove from queue; save-queue-as-playlist button.
- Implement dynamic album art colors: on track change, run `Palette` extraction on IO dispatcher; wrap result in `PlayerColors`; provide via `CompositionLocalProvider(LocalPlayerColors provides playerColors)`. Fall back to global skin accent if extraction fails.
- Implement two layout modes (Standard and Immersive) switchable from a layout toggle on the Now Playing screen. Active layout persisted to DataStore via `PlayerViewModel`.
- Implement `MiniPlayer` component (registered in MH-008; full implementation here). MiniPlayer shows artwork, title, play/pause and skip-next. No ExoPlayer import in any feature file.
- All state from `PlaybackRepository.observePlaybackState()`; never from ExoPlayer directly.
- Rating actions call `LibraryRepository.setRating()`.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/player/PlayerScreen.kt
app/src/main/java/com/moosich/player/feature/player/PlayerViewModel.kt
app/src/main/java/com/moosich/player/core/designsystem/component/MiniPlayer.kt
app/src/main/java/com/moosich/player/core/designsystem/component/PlaybackButton.kt
```

**Acceptance criteria:**
- Play/pause button reflects actual playback state.
- Seek bar updates in real time and seeking changes playback position.
- Shuffle and repeat buttons cycle correctly.
- Speed selector changes playback speed (verify with 1.5×).
- Stop-after-current toggle shows active state; playback stops at end of track when set.
- Track rating stars save and reload on next track open.
- Queue shows current tracks; remove works; save-as-playlist prompts for name and creates playlist.
- Dynamic colors: album art with a dominant warm color produces a warm tint on the seek bar.
- Both Standard and Immersive layouts render correctly; layout preference persists.
- MiniPlayer reflects current track title and play/pause state.
- No ExoPlayer import in any feature file.
- Dynamic colors do not affect any screen other than `PlayerScreen`.

---

### MH-011 — Playlists and favorites UI

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | D |
| Depends on | MH-007, MH-008 |

**Scope:**
- Implement `PlaylistsScreen` and `PlaylistsViewModel`: list of smart collections (Most Played, Recently Played, Recently Added, Top Rated) followed by user playlists and favorites entry.
- Smart collections are visually distinct (non-editable) from user playlists.
- Implement `PlaylistDetailScreen`: track list in order; reorder (drag); remove track; play.
- Create playlist: dialog with name input.
- Rename and delete playlist: contextual actions (only user playlists; smart collections cannot be edited).
- Favorites: separate view backed by `PlaylistRepository.observeFavorites()`.
- Handle deleted tracks: show placeholder, do not crash.
- Save-queue-as-playlist is handled in MH-010 (player screen); `PlaylistRepository.saveQueueAsPlaylist()` must be callable from MH-010 without crossing feature boundaries — it uses the domain contract, not feature-internal code.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/playlists/PlaylistsScreen.kt
app/src/main/java/com/moosich/player/feature/playlists/PlaylistsViewModel.kt
app/src/main/java/com/moosich/player/feature/playlists/PlaylistDetailScreen.kt
```

**Acceptance criteria:**
- Smart collections appear at the top of the Playlists screen and are non-editable.
- Most Played, Recently Played, Recently Added and Top Rated populate when history/rating data exists.
- Create, rename and delete user playlist work and persist across app restart.
- Track order persists; drag reorder updates position in Room.
- Favorites add/remove work and persist.
- A playlist referencing a deleted track shows a placeholder row, not a crash.

---

### MH-012 — Theme engine and built-in skin presets

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | C |
| Depends on | MH-002, MH-008 |

**Scope:**
- Complete `MoosicHTheme.kt`: map active `SkinConfig` color fields to `ColorScheme`.
- Verify `MoosicHColors.kt`, `MoosicHTypography.kt`, `MoosicHShapes.kt` are consistent with Material 3.
- Implement the six built-in presets in `SkinRepositoryImpl.getBuiltInPresets()`.
- Default active skin: AMOLED (pure black + white).
- Implement `SkinsScreen` and `SkinsViewModel`: display preset grid; tap to apply.
- All screens must visually update when the active skin changes without restart.
- Write a Compose UI test: select Ocean preset, verify accent color applied.

**Owned files:**
```
app/src/main/java/com/moosich/player/core/designsystem/theme/MoosicHTheme.kt
app/src/main/java/com/moosich/player/core/designsystem/color/MoosicHColors.kt
app/src/main/java/com/moosich/player/core/designsystem/typography/MoosicHTypography.kt
app/src/main/java/com/moosich/player/core/designsystem/shape/MoosicHShapes.kt
app/src/main/java/com/moosich/player/feature/skins/SkinsScreen.kt
app/src/main/java/com/moosich/player/feature/skins/SkinsViewModel.kt
app/src/androidTest/java/com/moosich/player/feature/skins/SkinsScreenTest.kt
```

**Acceptance criteria:**
- App launches with AMOLED default (pure black background, white text).
- Selecting each preset visually changes the theme across all visible screens.
- Active skin ID is persisted in DataStore and restored after app restart.
- No feature screen has a hardcoded color value.
- Skin selection UI test passes.

---

### MH-013 — Custom skin editor

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | C |
| Depends on | MH-012, MH-007 |

**Scope:**
- Implement `SkinEditorScreen` and `SkinEditorViewModel`.
- Allow editing: background color, surface color, accent color, primary/secondary text colors, corner radius, artwork shape, visualizer style.
- Color picker must produce a valid `Long` ARGB value.
- Save creates or updates a `CustomSkinEntity` via `SkinRepository.saveCustomSkin()`.
- Support duplicate from a preset or existing custom skin.
- Support delete custom skin (built-in presets cannot be deleted).
- Support reset to built-in preset defaults.
- Write unit tests for `SkinMapper` round-trip and default-value fallback.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/skins/editor/SkinEditorScreen.kt
app/src/main/java/com/moosich/player/feature/skins/editor/SkinEditorViewModel.kt
app/src/test/java/com/moosich/player/data/mapper/SkinMapperTest.kt
```

**Acceptance criteria:**
- Custom skin saved and visible in `SkinsScreen` after save.
- Custom skin persists across app restart.
- Mapper round-trip test passes (serialize → deserialize equals original).
- Default value test passes (missing JSON field yields correct default, not crash).
- Cannot delete a built-in preset.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.mapper.SkinMapperTest"
```

---

### MH-014 — Lyrics: LRC parser and display

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | F |
| Depends on | MH-002, MH-005 |

**Scope:**
- Implement `LrcParser`: pure Kotlin, no Android dependencies.
  - Input: raw string content.
  - Output: `LrcDocument(lines: List<LrcLine>)` where `LrcLine(timestampMs: Long?, text: String)`.
  - Parse `[mm:ss.xx]` and `[mm:ss.xxx]` timestamp formats.
  - Lines without timestamps are treated as plain text.
  - Malformed lines are skipped without throwing.
  - Empty input returns an empty document.
- Implement `LyricsViewModel`: observe current track position and lyrics.
- Implement `LyricsScreen`: synchronized scrolling highlight for `.lrc`; plain display for unsynced.
- Resolve lyrics in this priority order: embedded (platform API) → user `.lrc` file at same path/name → no lyrics.
- Handle missing/malformed LRC without breaking playback.
- Write comprehensive unit tests for `LrcParser`.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/lyrics/LyricsScreen.kt
app/src/main/java/com/moosich/player/feature/lyrics/LyricsViewModel.kt
app/src/main/java/com/moosich/player/feature/lyrics/parser/LrcParser.kt
app/src/test/java/com/moosich/player/feature/lyrics/parser/LrcParserTest.kt
```

**Acceptance criteria:**
- Parser correctly produces timestamps for valid `.lrc` input.
- Parser returns plain lines (no timestamps) for a plain-text file.
- Parser returns empty document for empty input.
- Malformed lines are silently skipped; parsing continues.
- Current lyric line is highlighted at correct playback position.
- No crash when no lyrics are available.
- All parser unit tests pass.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.feature.lyrics.parser.LrcParserTest"
```

---

### MH-015 — Audio visualizer

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | F |
| Depends on | MH-005 |

**Scope:**
- Implement `VisualizerController` in `playback/audio/`: attach Android `Visualizer` to the active ExoPlayer audio session ID.
- Expose a `StateFlow` of either `VisualizerData` or `VisualizerUnavailable`.
- Release `Visualizer` when session changes or feature is not active.
- Implement `VisualizerScreen` and `VisualizerViewModel`.
- Render at least one visualization style (bar or waveform) using the available API data.
- Do NOT use microphone input.
- Provide a static animated fallback when `Visualizer` is unavailable.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/audio/VisualizerController.kt
app/src/main/java/com/moosich/player/feature/visualizer/VisualizerScreen.kt
app/src/main/java/com/moosich/player/feature/visualizer/VisualizerViewModel.kt
```

**Acceptance criteria:**
- Visualizer renders when audio is playing on a supported device/emulator.
- Fallback renders on a device or emulator where `Visualizer` is unavailable.
- `Visualizer` is released when playback stops or session changes.
- No microphone permission is requested.

---

### MH-016 — Equalizer, bass boost, virtualizer and EQ profiles

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005, MH-007 |

**Scope:**
- Implement `EqualizerController` in `playback/audio/`: attach Android `Equalizer`, `BassBoost` and `Virtualizer` to the active audio session.
- All three effects share the audio session ID; create, enable and release them together.
- Detect availability for each effect independently; a device may support EQ but not BassBoost.
- Expose a single `AudioEffectsState` (ARCHITECTURE.md §13) covering all three effects.
- Handle audio session changes (`audioSessionId` change in `PlaybackState`): release all effects and re-attach to the new session ID.
- Implement `EqRepositoryImpl` (MH-007 creates the DAOs; this task wires the controller to profiles).
- Load active EQ profile from `EqRepository` on startup and apply band gains to the hardware `Equalizer`.
- When the user changes band gains, update the active profile in Room via `EqRepository.saveProfile()`.
- Implement `EqualizerScreen` and `EqualizerViewModel`.
- Display EQ band sliders with correct frequency labels; display bass boost and virtualizer strength sliders.
- Display unavailability with an explanation per effect when not supported.
- Profile picker: select from built-in and user profiles; save new profile from current state.
- Write unit tests for band gain mapping (millibels → slider value → millibels round-trip).

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/audio/EqualizerController.kt
app/src/main/java/com/moosich/player/feature/equalizer/EqualizerScreen.kt
app/src/main/java/com/moosich/player/feature/equalizer/EqualizerViewModel.kt
app/src/test/java/com/moosich/player/playback/audio/EqualizerControllerTest.kt
```

**Acceptance criteria:**
- On a supported device, band count and frequency ranges come from the hardware effect, not hardcoded.
- Adjusting a band slider changes playback EQ within the session.
- Bass boost and virtualizer sliders are visible and functional where supported.
- On an unsupported device/emulator, each unavailable effect shows a clear message, not a crash.
- Effect is released and re-attached correctly when audio session changes.
- Selecting a profile applies its band gains immediately.
- Saving a profile persists and reloads correctly.
- Band gain mapping round-trip unit tests pass.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.audio.EqualizerControllerTest"
```

---

### MH-017 — Sleep timer

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Scope:**
- Implement sleep timer inside the playback layer (not a UI coroutine).
- User selects a duration (5, 10, 15, 30, 45, 60 min, or custom); last-used duration is persisted in DataStore.
- If fade-out is enabled (DataStore preference), ramp ExoPlayer volume from 1.0f to 0.0f linearly over the final 30 seconds before expiry, then stop. Volume is restored to 1.0f if the timer is cancelled.
- Expose remaining time and fade-out state as `StateFlow<SleepTimerState>` from `PlaybackController`.
- Allow cancel at any time.
- Timer and fade-out survive screen navigation and UI lifecycle.
- Do not persist timer state across process death.
- Write unit tests for start, cancel, expiry and fade-out volume ramp logic using a fake clock and fake volume controller.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/controller/SleepTimerController.kt
app/src/test/java/com/moosich/player/playback/controller/SleepTimerControllerTest.kt
```

**Acceptance criteria:**
- Setting a 1-minute timer and waiting stops playback at expiry.
- With fade-out enabled, volume decreases noticeably in the final 30 seconds.
- Cancel before expiry stops the countdown; volume is restored to 1.0f; playback continues.
- Remaining time updates at a sensible rate in the UI.
- Last-used duration is recalled on next timer open.
- Unit tests cover: timer starts, fires at correct time, can be cancelled, fade-out ramp correct at t-30s and t-0s.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.controller.SleepTimerControllerTest"
```

---

### MH-018 — Settings screen

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | D |
| Depends on | MH-008 |

**Scope:**
- Implement `SettingsScreen` and `SettingsViewModel`.
- Items per PROJECT_SPEC.md §5.12:
  - Library rescan (triggers `LibraryRepository.scan()`).
  - Selected SAF folders management (add/remove).
  - Excluded folders management (add/remove; confirms before removing an exclusion).
  - Theme management entry (navigates to SkinsScreen).
  - Playback behavior: gapless toggle, ReplayGain mode selector, playback speed default, end-of-queue behavior, smart shuffle toggle.
  - Lyrics display options.
  - Sleep timer defaults (last-used duration, fade-out toggle).
  - Backup and restore entry (navigates to backup/restore UI — implemented in MH-029).
  - App version and about info.
- No unimplemented settings rows, no network settings, no account settings.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/settings/SettingsScreen.kt
app/src/main/java/com/moosich/player/feature/settings/SettingsViewModel.kt
```

**Acceptance criteria:**
- Rescan triggers a fresh library scan.
- Added SAF folders appear in the list; removing them revokes the scan source.
- Excluded folders appear in the list; adding and removing exclusions updates `LibraryRepository`.
- Gapless, ReplayGain mode and other playback settings persist to DataStore and take effect immediately.
- Backup/restore entry navigates correctly (once MH-029 is wired).
- App version string shown correctly.
- No unimplemented settings rows or fake toggles.

---

## Stage 3 — Integration (sequential · INT)

### MH-019 — Full integration, stabilization and release QA

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-003 through MH-018 |

**Scope:**
Merge workstreams one at a time in this order:
1. Library data (MH-003, MH-004, MH-006)
2. Playback engine (MH-005)
3. Room database (MH-007)
4. App shell (MH-008)
5. Library UI (MH-009)
6. Player UI (MH-010)
7. Playlists UI (MH-011)
8. Theme engine (MH-012, MH-013)
9. Lyrics (MH-014)
10. Visualizer (MH-015)
11. Equalizer / bass boost / virtualizer (MH-016)
12. Sleep timer (MH-017)
13. Settings (MH-018)
14. M3U import/export (MH-022)
15. Full-screen lyrics (MH-023)
16. EQ profiles UI (already in MH-016)
17. Widget (MH-025)
18. Backup/restore (MH-029)
19. Final QA pass (MH-030)

After each merge: compile, run relevant tests, resolve mismatches, commit a known-good point.

Final QA against the Version 1 Definition of Done checklist in `PROJECT_SPEC.md` §10.

**Acceptance criteria:**
All items in `PROJECT_SPEC.md` §10 Definition of Done are checked off and verified on a physical or emulated device.

---

## Stage 2 continued — New parallel tasks

> All tasks below depend on MH-002 and require MH-005 or MH-007 as noted. Begin only after their dependencies are `DONE`.

---

### MH-020 — Play history recording and smart auto-playlists

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005, MH-007 |

**Scope:**
- In `MoosicHPlaybackService`, listen for `Player.Listener.onMediaItemTransition` with reason `MEDIA_ITEM_TRANSITION_REASON_AUTO` or `MEDIA_ITEM_TRANSITION_REASON_SEEK` (when seek goes past 80% of track duration). On such events, record a `PlayHistoryEntity(trackId, trackUri, playedAt)` to Room via the data layer. Do not record skips that happen within the first 5 seconds.
- Record is written off the main thread via a coroutine in the service scope.
- Smart auto-playlist queries are implemented in `PlaylistRepositoryImpl` (MH-007 creates the DAOs and repo; this task ensures the history is actually being written and the queries return live data).
- Write unit tests for the play-event filtering logic (5-second threshold, 80% threshold) using a fake player state.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/service/PlayHistoryRecorder.kt
app/src/test/java/com/moosich/player/playback/service/PlayHistoryRecorderTest.kt
```

**Acceptance criteria:**
- Playing a track past 80% of its duration inserts a `PlayHistoryEntity` row.
- Skipping in the first 5 seconds does not insert a row.
- `observeMostPlayed()` returns tracks ordered by play count after several listens.
- `observeRecentlyPlayed()` reflects the last 50 distinct plays.
- Unit tests for filtering logic pass.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.service.PlayHistoryRecorderTest"
```

---

### MH-021 — Track ratings

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | E |
| Depends on | MH-007, MH-010 |

**Scope:**
- Rating UI is part of MH-010 (`PlayerScreen`). This task covers the domain plumbing that is not already in MH-007.
- Ensure `LibraryRepository.setRating()` and `observeRating()` are correctly wired through to `TrackRatingDao`.
- Add a star-rating row or icon row to `TrackRow` (optional secondary display — only if design is confirmed; do not add if it clutters the row; leave as a future enhancement if uncertain).
- Write unit tests for `setRating` out-of-range clamping (rating < 0 → 0; rating > 5 → 5).

**Owned files:**
```
app/src/test/java/com/moosich/player/data/repository/LibraryRatingTest.kt
```

**Note:** `setRating` and `observeRating` are defined in `LibraryRepository` (integrator-owned) and implemented in `LibraryRepositoryImpl` (Agent A — MH-006). This task writes the test only. If a wiring gap is found, report to integrator; do not modify `LibraryRepositoryImpl` directly.

**Acceptance criteria:**
- Rating set in `PlayerScreen` is returned by `observeRating()` on the same URI.
- Out-of-range ratings are clamped before writing.
- Rating persists across app restart.
- Unit tests pass.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.repository.LibraryRatingTest"
```

---

### MH-022 — M3U import and export

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | A |
| Depends on | MH-004, MH-007 |

**Scope:**
- Implement `M3uParser` in `data/local/media/`: pure Kotlin, no Android dependencies.
  - Input: raw string content of an `.m3u` or `.m3u8` file.
  - Output: `M3uDocument(entries: List<M3uEntry>)` where `M3uEntry(displayName: String?, path: String)`.
  - Parse `#EXTINF:<duration>,<title>` lines to extract display name.
  - Lines starting with `#` (other than `#EXTINF`) are ignored.
  - Empty lines are ignored.
  - Malformed `#EXTINF` lines are skipped without throwing; the following path line is still parsed.
- Implement M3U export in `PlaylistRepositoryImpl`: write `#EXTM3U` header, then per track `#EXTINF:<durationSeconds>,<title>` followed by the content URI string. Use SAF write stream from the provided `Uri`.
- Implement M3U import in `PlaylistRepositoryImpl`: parse the file, match paths to known library tracks by filename comparison (case-insensitive last path segment). Create a new playlist with matched tracks; skip unmatched entries; return a `Result` containing the new `Playlist` and a list of skipped paths.
- Write comprehensive unit tests for `M3uParser`.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/media/M3uParser.kt
app/src/test/java/com/moosich/player/data/local/media/M3uParserTest.kt
```

**Acceptance criteria:**
- Parser extracts track paths and display names from a valid `.m3u8` file.
- Parser skips malformed `#EXTINF` without crashing; path line is still included.
- Empty file returns empty document.
- Export creates a file readable by another music player (manual test: Musicolet opens the exported file).
- Import with one unmatched track: playlist created with matched tracks; skipped path reported.
- All parser unit tests pass.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.local.media.M3uParserTest"
```

---

### MH-023 — Full-screen lyrics view

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | F |
| Depends on | MH-014 |

**Scope:**
- Add a full-screen lyrics mode to `LyricsScreen`.
- Full-screen mode is triggered by a button on the `LyricsScreen` or a gesture (swipe up from Now Playing).
- In full-screen mode: lyrics fill the display; album art is hidden; system bars are hidden (edge-to-edge); a tap or back gesture exits.
- Synchronized scrolling and line highlighting continue to work in full-screen mode.
- Full-screen state does not survive screen rotation unless the user explicitly re-enters it (acceptable UX trade-off; document this explicitly as a known limitation).
- No new navigation route is required; full-screen is a display mode toggle within `LyricsScreen`.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/lyrics/LyricsScreen.kt
```

**Acceptance criteria:**
- Full-screen mode hides system bars and artwork.
- Synchronized highlighting continues in full-screen mode.
- Tap or back exits full-screen mode and restores the normal view.
- No crash on rotation.

---

### MH-024 — Lyrics: full-screen and plain-display improvements

> **Note:** This task is merged into MH-023. If MH-023 scope covers all items, mark MH-024 as DONE without separate work.

| Field | Value |
|---|---|
| Status | `DONE` (merged into MH-023) |
| Owner | F |
| Depends on | MH-023 |

---

### MH-025 — Home screen playback widget

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | E |
| Depends on | MH-005, MH-010 |

**Scope:**
- Implement `PlaybackWidget` using Jetpack Glance (`androidx.glance:glance-appwidget`).
- Requires integrator to add `glance-appwidget` to version catalog before this task begins. Report this dependency requirement immediately.
- Compact 4×1 widget: album artwork thumbnail, track title (truncated), artist, play/pause button, skip-next button.
- Widget observes playback state via `MediaController` connected to `MoosicHPlaybackService` using `SessionToken`. The connection is established on each update cycle and released immediately after.
- Widget state updated on `MediaSession` state broadcasts: register a `BroadcastReceiver` listening to `ACTION_PLAY_STATE_CHANGED` from the media session.
- Play/pause and skip actions send commands via `PendingIntent` to the media session. Use `MediaSession.Token` from the notification extras.
- Tapping artwork or title opens `MainActivity` with an intent extra pointing to the Now Playing screen.
- Empty state (no track playing): show app icon and "Nothing playing" text.
- Requires new manifest entries (service receiver declaration): write to `MANIFEST_ADDITIONS.md` for integrator.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/widget/PlaybackWidget.kt
MANIFEST_ADDITIONS.md  (append; do not overwrite)
```

**Acceptance criteria:**
- Widget appears in the system widget picker.
- Playing a track updates the widget title and artwork within 2 seconds.
- Play/pause button toggles playback state from the widget.
- Skip-next button advances to the next track.
- Widget shows empty state when nothing is playing.
- Tapping the widget opens the app to Now Playing.
- No ExoPlayer import in widget code.

---

### MH-026 — Persistent queue state (verification task)

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Note:** Persistent queue state is implemented as part of MH-005. This task covers writing an isolated unit test for the queue state serialization/deserialization logic only.

**Scope:**
- Write unit tests for queue state persistence: serialize a known `QueueState(trackUris, index, positionMs, shuffleEnabled, repeatMode)` to DataStore format and deserialize it back; verify equality.
- Write a test for the restoration guard: if `track_uri` in the saved state is not found in the current library, the track is skipped cleanly.

**Owned files:**
```
app/src/test/java/com/moosich/player/playback/controller/QueueStatePersistenceTest.kt
```

**Acceptance criteria:**
- Serialization round-trip test passes.
- Missing URI skip test passes without throwing.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.controller.QueueStatePersistenceTest"
```

---

### MH-027 — Smart shuffle (verification task)

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Note:** `SmartShuffleManager` is implemented as part of MH-005. This task only produces the test file if it was not already written there.

If MH-005 already includes `SmartShuffleManagerTest.kt` with adequate coverage, mark this task DONE without additional work.

**Owned files:**
```
app/src/test/java/com/moosich/player/playback/audio/SmartShuffleManagerTest.kt
```

**Acceptance criteria:**
- Tests cover: recent track is deprioritized, non-recent track is selected, set resets on queue change, set size stays within limit.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.audio.SmartShuffleManagerTest"
```

---

### MH-028 — ReplayGain tag parser (verification task)

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Note:** `ReplayGainProcessor` is implemented as part of MH-005. This task only produces the test file if not already written there.

If MH-005 already includes `ReplayGainProcessorTest.kt` with adequate coverage, mark this task DONE without additional work.

**Owned files:**
```
app/src/test/java/com/moosich/player/playback/audio/ReplayGainProcessorTest.kt
```

**Acceptance criteria:**
- Tests cover: 0 dB gain (no change), +3 dB gain (amplitude increase), -6 dB gain (amplitude decrease), absent tag (no scaling), malformed tag (no scaling, no crash).

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.playback.audio.ReplayGainProcessorTest"
```

---

### MH-029 — Backup and restore

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-007, MH-013 |

**Scope:**
- Implement `BackupManager` in `data/backup/` per ARCHITECTURE.md §17.
- Implement backup serialization models in `BackupModels.kt` using Kotlin Serialization.
- Backup: write each section to JSON; zip all files; write zip to SAF destination URI.
- Restore: read zip from SAF source URI; validate manifest; restore each section independently; report failures per section.
- Additive restore: merge playlists by name+createdAt uniqueness; merge ratings by URI; merge history (append without de-duplication beyond last-1000 trim).
- Replace-all restore: clear `PlaylistDao`, `FavoriteDao`, `TrackRatingDao`, `CustomSkinDao`, `PlayHistoryDao` before writing.
- Implement `BackupScreen` and `BackupViewModel` accessible from Settings.
- Write unit tests for `BackupManager` serialization round-trip for each section.
- Write a unit test for schema version gate: a backup with `schemaVersion > MAX_SUPPORTED_VERSION` aborts with an error.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/backup/BackupManager.kt
app/src/main/java/com/moosich/player/data/backup/BackupModels.kt
app/src/main/java/com/moosich/player/feature/settings/BackupScreen.kt
app/src/main/java/com/moosich/player/feature/settings/BackupViewModel.kt
app/src/test/java/com/moosich/player/data/backup/BackupManagerTest.kt
```

**Acceptance criteria:**
- Backup file created at SAF destination; zip contains all expected sections.
- Each JSON section is independently parseable.
- Additive restore preserves existing playlists not in the backup.
- Replace-all restore clears and replaces data.
- Schema version gate test passes.
- Round-trip test for each section passes (write → read → equals original).
- Backup section parse failure skips that section and reports it; other sections still restored.

**Test command:**
```
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.backup.BackupManagerTest"
```

---

## Stage 3 — Integration (sequential · INT)

### MH-030 — Full integration, stabilization and release QA

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | INT |
| Depends on | MH-003 through MH-029 |

**Scope:**
Merge workstreams one at a time in this order:
1. Library data (MH-003, MH-004, MH-006)
2. Playback engine (MH-005)
3. Room database (MH-007)
4. App shell (MH-008)
5. Library UI (MH-009)
6. Player UI + ratings (MH-010, MH-021)
7. Playlists UI (MH-011)
8. Theme engine (MH-012, MH-013)
9. Lyrics (MH-014), full-screen lyrics (MH-023)
10. Visualizer (MH-015)
11. Equalizer / effects (MH-016)
12. Sleep timer (MH-017)
13. Settings (MH-018)
14. M3U import/export (MH-022)
15. Play history (MH-020)
16. Queue persistence verification (MH-026)
17. Widget (MH-025)
18. Backup/restore (MH-029)
19. Verification tasks (MH-027, MH-028 — ensure tests pass in merged codebase)
20. Final QA pass against full Definition of Done

After each merge: compile, run relevant tests, resolve mismatches, commit a known-good point.

**Acceptance criteria:**
All items in `PROJECT_SPEC.md` §10 Definition of Done are checked off and verified on a physical or emulated device.

---

## Dependency graph summary

```
MH-001
  └─ MH-002
       ├─ MH-003 ──────────────────┐
       ├─ MH-004 ──────────────────┤
       │    └─ MH-022 ─────────────┤
       ├─ MH-005 ──────────────────┤
       │    ├─ MH-015              │
       │    ├─ MH-016 ─────────────┤
       │    ├─ MH-017              │
       │    ├─ MH-020              │
       │    ├─ MH-026              │
       │    ├─ MH-027              │
       │    └─ MH-028              │
       ├─ MH-007 ──────────────────┤
       │    ├─ MH-020              │
       │    ├─ MH-021              │
       │    └─ MH-029              │
       ├─ MH-008 ──────────────────┤
       │                           │
       ├─ MH-003+MH-004 → MH-006 ──┤
       │       └─ MH-006+MH-008 → MH-009
       │       └─ MH-007+MH-008 → MH-011
       ├─ MH-005+MH-008 → MH-010 ──┤
       │       └─ MH-010 → MH-025  │
       │       └─ MH-010+MH-021    │
       ├─ MH-002+MH-005 → MH-014 ──┤
       │       └─ MH-014 → MH-023  │
       ├─ MH-002+MH-008 → MH-012   │
       │       └─ MH-012+MH-007 → MH-013
       └─ MH-008 → MH-018 ─────────┘
                                   │
              All above → MH-030 ──┘
```
