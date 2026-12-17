# MoosicH — Task List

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
- Create all domain model files listed in ARCHITECTURE.md §4.
- Create all repository interface files listed in ARCHITECTURE.md §4.4.
- Create `PlaybackController` interface (ARCHITECTURE.md §4.5).
- Create `AppDestination` entries for all five bottom-nav routes and the additional routes in ARCHITECTURE.md §5.
- Create `MoosicHTheme.kt` stub (empty Material 3 theme, no skin logic yet).
- Compile-verify all contracts: `./gradlew :app:compileDebugKotlin`.

**Owned files:**
```
app/src/main/java/com/moosich/player/domain/model/Track.kt
app/src/main/java/com/moosich/player/domain/model/SkinConfig.kt
app/src/main/java/com/moosich/player/domain/model/PlaybackState.kt
app/src/main/java/com/moosich/player/domain/model/Queue.kt
app/src/main/java/com/moosich/player/domain/model/Playlist.kt
app/src/main/java/com/moosich/player/domain/model/SleepTimer.kt
app/src/main/java/com/moosich/player/domain/repository/LibraryRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaybackRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaylistRepository.kt
app/src/main/java/com/moosich/player/domain/repository/SkinRepository.kt
app/src/main/java/com/moosich/player/playback/controller/PlaybackController.kt
app/src/main/java/com/moosich/player/core/designsystem/theme/MoosicHTheme.kt
app/src/main/java/com/moosich/player/app/AppDestination.kt
app/src/main/java/com/moosich/player/app/AppNavHost.kt
```

**Acceptance criteria:**
- All model and interface files compile without errors.
- No implementation code present — interfaces only.
- All five bottom-nav destinations and the additional routes are declared in `AppDestination`.
- `MoosicHTheme` wraps `MaterialTheme` and app displays with a default Material 3 theme.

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
- Use only required columns: ID, URI, title, artist, album, duration, date added, album ID, album art URI.
- Run query on an IO dispatcher; never on main thread.
- Handle: permission not granted, permission permanently denied, no results, query failure.
- Return `List<Track>` mapped through `TrackMapper`.
- Write unit tests for `TrackMapper` using fake cursor data.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/media/MediaStoreSource.kt
app/src/main/java/com/moosich/player/data/mapper/TrackMapper.kt
app/src/test/java/com/moosich/player/data/mapper/TrackMapperTest.kt
```

**Acceptance criteria:**
- Returns mapped `Track` list on a device/emulator with audio files.
- Returns an appropriate error/empty result when permission is denied.
- `TrackMapper` unit tests pass for valid row, missing optional fields and null values.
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
- Create exactly one `ExoPlayer` instance inside the service.
- Implement `PlaybackController` interface backed by a `MediaController` / session connection.
- Expose `StateFlow<PlaybackState>` from the controller.
- Implement: play, pause, resume, seek, next, previous, shuffle, repeat modes.
- Implement queue operations: add, remove, reorder.
- Handle audio focus (request and abandon).
- Handle becoming-noisy (headphone disconnect).
- Handle deleted/unavailable media URIs without crashing playback.
- Release all resources on service destroy.
- Declare required foreground service and media service manifest entries — but do not edit `AndroidManifest.xml` directly. Write the required entries as a comment block in a `MANIFEST_ADDITIONS.md` file for the integrator to apply.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/service/MoosicHPlaybackService.kt
app/src/main/java/com/moosich/player/playback/controller/PlaybackControllerImpl.kt
app/src/main/java/com/moosich/player/playback/queue/QueueManager.kt
app/src/main/java/com/moosich/player/data/repository/PlaybackRepositoryImpl.kt
MANIFEST_ADDITIONS.md
```

**Acceptance criteria:**
- Audio plays, pauses and seeks correctly.
- Playback continues with the screen locked and app backgrounded.
- Notification and lock-screen controls appear and function.
- `PlaybackState` reflects actual player state.
- Audio focus interruption (phone call) pauses playback and resumes after.
- Headphone disconnect pauses playback.
- No second ExoPlayer instance is created anywhere.
- All resources released cleanly on service stop.

---

### MH-006 — Library repository

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | A |
| Depends on | MH-003, MH-004 |

**Scope:**
- Implement `LibraryRepositoryImpl` satisfying `LibraryRepository`.
- Compose `MediaStoreSource` and `SafFolderSource` into a single observable track list.
- Implement `observeAlbums()` and `observeArtists()` by grouping tracks.
- Implement `search(query)`: title, artist and album match, case-insensitive, debounced upstream if appropriate.
- Implement `scan()` to trigger a fresh MediaStore query.
- Implement folder add/remove delegating to `SafFolderSource` / DAO.
- Write unit tests for search and sort logic using fake track lists.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/repository/LibraryRepositoryImpl.kt
app/src/test/java/com/moosich/player/data/repository/LibraryRepositoryImplTest.kt
```

**Acceptance criteria:**
- `observeTracks()` emits combined MediaStore + SAF tracks.
- `search("query")` returns correct filtered list; empty query returns all tracks.
- `observeAlbums()` groups correctly with no duplicate album entries for different tracks.
- Repository unit tests pass for search, sort (by title, artist, album, date added, duration) and empty-library case.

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
- Define all Room entities listed in ARCHITECTURE.md §9.
- Implement all DAOs: `PlaylistDao`, `FavoriteDao`, `PlayHistoryDao`, `CustomSkinDao`.
- Implement `MoosicHDatabase` with schema version 1 and an empty migration strategy comment.
- Implement `PlaylistRepositoryImpl` satisfying `PlaylistRepository`.
- Implement `SkinRepositoryImpl` satisfying `SkinRepository` including built-in presets.
- Implement `AppPreferencesDataStore` for DataStore-backed preferences (active skin ID, folder list).
- Write instrumentation tests for each DAO covering insert, query, update and delete.

**Owned files:**
```
app/src/main/java/com/moosich/player/data/local/database/MoosicHDatabase.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlaylistEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlaylistTrackCrossRef.kt
app/src/main/java/com/moosich/player/data/local/database/entity/FavoriteEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/PlayHistoryEntity.kt
app/src/main/java/com/moosich/player/data/local/database/entity/CustomSkinEntity.kt
app/src/main/java/com/moosich/player/data/local/database/dao/PlaylistDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/FavoriteDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/PlayHistoryDao.kt
app/src/main/java/com/moosich/player/data/local/database/dao/CustomSkinDao.kt
app/src/main/java/com/moosich/player/data/local/datastore/AppPreferencesDataStore.kt
app/src/main/java/com/moosich/player/data/mapper/PlaylistMapper.kt
app/src/main/java/com/moosich/player/data/mapper/SkinMapper.kt
app/src/main/java/com/moosich/player/data/repository/PlaylistRepositoryImpl.kt
app/src/main/java/com/moosich/player/data/repository/SkinRepositoryImpl.kt
app/src/androidTest/java/com/moosich/player/data/local/database/PlaylistDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/FavoriteDaoTest.kt
app/src/androidTest/java/com/moosich/player/data/local/database/CustomSkinDaoTest.kt
```

**Acceptance criteria:**
- All DAOs pass instrumentation insert/query/update/delete tests.
- `PlaylistRepositoryImpl` preserves track order and handles duplicate-add correctly.
- `SkinRepositoryImpl` returns six built-in presets and persists/restores custom skins.
- Skin round-trip test: serialize `SkinConfig` → store → load → deserialize equals original.
- Active skin ID persists across DataStore read/write.

**Test command:**
```
./gradlew :app:connectedDebugAndroidTest --tests "com.moosich.player.data.local.database.*"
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
- Implement `HomeScreen` and `HomeViewModel`: recently played, recently added, favorites, current track.
- Implement `LibraryScreen` and `LibraryViewModel`: all songs, albums, artists, folders tabs.
- Implement `SearchScreen` and `SearchViewModel`: real-time search with debounce (300 ms).
- Handle states: loading, permission required, permission permanently denied, empty library, error.
- Sort controls: title, artist, album, date added, duration.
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
- Sorting changes the displayed order.
- Search filters tracks within 300 ms of last keystroke.
- Empty library shows `EmptyState` component.
- Permission-denied shows `PermissionState` component with rationale.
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
- Controls: play/pause, seek, previous, next, shuffle toggle, repeat mode cycle.
- Show: album artwork, track title, artist, position/duration.
- Position updates at a sensible rate (≤ 500 ms interval).
- Queue view: list of queued tracks; tap to skip to that track; support remove from queue.
- Implement `MiniPlayer` component (registered in MH-008; full implementation here).
- All state from `PlaybackRepository.observePlaybackState()`; never from ExoPlayer directly.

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
- Queue shows current tracks; remove works.
- MiniPlayer reflects current track title and play/pause state.
- No ExoPlayer import in any feature file.

---

### MH-011 — Playlists and favorites UI

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | D |
| Depends on | MH-007, MH-008 |

**Scope:**
- Implement `PlaylistsScreen` and `PlaylistsViewModel`: list of playlists + favorites entry.
- Implement `PlaylistDetailScreen`: track list in order; reorder (drag); remove track; play.
- Create playlist: dialog with name input.
- Rename and delete playlist: contextual actions.
- Favorites: separate view backed by `PlaylistRepository.observeFavorites()`.
- Handle deleted tracks (track in playlist references a no-longer-scanned ID): show placeholder, do not crash.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/playlists/PlaylistsScreen.kt
app/src/main/java/com/moosich/player/feature/playlists/PlaylistsViewModel.kt
app/src/main/java/com/moosich/player/feature/playlists/PlaylistDetailScreen.kt
```

**Acceptance criteria:**
- Create, rename and delete playlist work and persist across app restart.
- Track order persists.
- Reorder (drag) updates position in Room.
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

### MH-016 — Equalizer

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Scope:**
- Implement `EqualizerController` in `playback/audio/`: attach Android `Equalizer` effect to the active audio session.
- Detect available bands, frequency ranges and whether the effect is supported at all.
- Expose `EqualizerState`: band count, frequencies, current gains, available presets, `isSupported: Boolean`.
- Implement `EqualizerScreen` and `EqualizerViewModel`.
- Display band sliders with correct frequency labels.
- Display unavailability with an explanation when the effect is not supported.
- Handle audio session changes (release and re-attach).

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/audio/EqualizerController.kt
app/src/main/java/com/moosich/player/feature/equalizer/EqualizerScreen.kt
app/src/main/java/com/moosich/player/feature/equalizer/EqualizerViewModel.kt
```

**Acceptance criteria:**
- On a supported device, band count and frequency ranges are read from the hardware effect, not hardcoded.
- Adjusting a band slider changes playback EQ within the session.
- On an unsupported device/emulator, the screen shows a clear unavailability message, not a crash.
- Effect is released correctly when audio session changes.

---

### MH-017 — Sleep timer

| Field | Value |
|---|---|
| Status | `BACKLOG` |
| Owner | B |
| Depends on | MH-005 |

**Scope:**
- Implement sleep timer inside the playback layer (not a UI coroutine).
- User selects a duration; playback stops at expiry.
- Expose remaining time as a `StateFlow<SleepTimerState>` from `PlaybackController`.
- Allow cancel at any time.
- Timer survives screen navigation and UI lifecycle.
- Do not persist timer state across process death unless explicitly designed.
- Write unit tests for start, cancel and expiry logic using a fake clock.

**Owned files:**
```
app/src/main/java/com/moosich/player/playback/controller/SleepTimerController.kt
app/src/test/java/com/moosich/player/playback/controller/SleepTimerControllerTest.kt
```

**Acceptance criteria:**
- Setting a 1-minute timer and waiting stops playback at expiry.
- Cancel before expiry stops the countdown and playback continues.
- Remaining time updates at a sensible rate in the UI.
- Unit tests cover: timer starts, fires at correct time, can be cancelled, fires callback.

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
- Items: library rescan, selected folders management (add/remove), theme management entry (navigates to SkinsScreen), lyrics display options, sleep timer access, app version and about info.
- Trigger `LibraryRepository.scan()` from rescan.
- Display current selected folders; allow removal.
- No new features, no network settings, no account settings.

**Owned files:**
```
app/src/main/java/com/moosich/player/feature/settings/SettingsScreen.kt
app/src/main/java/com/moosich/player/feature/settings/SettingsViewModel.kt
```

**Acceptance criteria:**
- Rescan triggers a fresh library scan.
- Added SAF folders appear in the list; removing them revokes the scan source.
- Sleep timer entry opens the timer controls.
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
11. Equalizer (MH-016)
12. Sleep timer (MH-017)
13. Settings (MH-018)

After each merge: compile, run relevant tests, resolve mismatches, commit a known-good point.

Final QA against the Version 1 Definition of Done checklist in `PROJECT_SPEC.md` §10.

**Acceptance criteria:**
All items in `PROJECT_SPEC.md` §10 Definition of Done are checked off and verified on a physical or emulated device.
