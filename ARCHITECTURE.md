# MoosicH — Architecture

> This document is the finalized technical architecture for Version 1.  
> Source of truth: `PROJECT_SPEC.md`. If this document conflicts with the spec, the spec wins and this document must be updated.  
> Integrator must approve any structural change to this document.

---

## 1. Stack summary

| Concern | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3, customized through `MoosicHTheme` |
| Architecture pattern | MVVM + Repository |
| Playback | AndroidX Media3 ExoPlayer |
| Background playback | Media3 `MediaSessionService` |
| Local database | Room |
| Preferences | DataStore (Preferences) |
| Audio discovery | MediaStore + Storage Access Framework (SAF) |
| Build | Gradle Kotlin DSL, version catalog at `gradle/libs.versions.toml` |
| DI | Manual app-level wiring. No DI framework in V1. |
| Min SDK | 23 (Android 6.0) |
| Application ID | `com.moosich.player` |

---

## 2. Layer overview

```
┌──────────────────────────────────────────────────────────────┐
│                        Presentation                          │
│  Compose screens + reusable components + ViewModels          │
│  ViewModels expose StateFlow<UiState> and accept actions      │
│  UI layer reads repositories only through domain contracts   │
└───────────────────────────┬──────────────────────────────────┘
                            │  domain contracts only
┌───────────────────────────▼──────────────────────────────────┐
│                          Domain                              │
│  Plain Kotlin models  ·  Repository interfaces               │
│  Optional use cases for non-trivial business rules           │
│  No Android framework types in pure models                   │
└──────────┬────────────────────────────────────┬──────────────┘
           │  implements                        │  implements
┌──────────▼──────────────┐      ┌──────────────▼─────────────┐
│          Data           │      │          Playback           │
│  MediaStore, SAF, Room  │      │  Media3 ExoPlayer           │
│  DataStore, mappers     │      │  MediaSessionService        │
│  Repository impls       │      │  Audio effects, queue       │
└─────────────────────────┘      └────────────────────────────┘
```

**Dependency direction (strict):**  
`feature → core + domain → data / playback`

No layer may import upward. Features may not import other features' internals.

---

## 3. Package structure

```
app/src/main/java/com/moosich/player/
│
├── MoosicHApplication.kt                  ← integrator-owned
├── MainActivity.kt                        ← integrator-owned
│
├── app/
│   ├── AppNavHost.kt                      ← integrator-owned
│   ├── AppDestination.kt                  ← integrator-owned
│   └── AppViewModel.kt
│
├── core/
│   ├── common/
│   │   └── util/                          ← shared utilities (no Android types)
│   ├── designsystem/
│   │   ├── theme/
│   │   │   └── MoosicHTheme.kt            ← integrator-owned; single theme entry point
│   │   ├── color/
│   │   │   └── MoosicHColors.kt
│   │   ├── typography/
│   │   │   └── MoosicHTypography.kt
│   │   ├── shape/
│   │   │   └── MoosicHShapes.kt
│   │   └── component/                     ← shared Compose components (MiniPlayer, TrackRow, etc.)
│   └── testing/                           ← shared test helpers and fakes
│
├── domain/
│   ├── model/
│   │   ├── Track.kt                       ← integrator-owned; shared across all features
│   │   ├── SkinConfig.kt                  ← integrator-owned; shared skin model
│   │   ├── PlaybackState.kt
│   │   ├── Queue.kt
│   │   ├── Playlist.kt
│   │   └── SleepTimer.kt
│   ├── repository/
│   │   ├── LibraryRepository.kt           ← integrator-owned contract
│   │   ├── PlaybackRepository.kt          ← integrator-owned contract
│   │   ├── PlaylistRepository.kt          ← integrator-owned contract
│   │   └── SkinRepository.kt             ← integrator-owned contract
│   └── usecase/                           ← optional; add only when logic is non-trivial
│
├── data/
│   ├── local/
│   │   ├── database/
│   │   │   ├── MoosicHDatabase.kt         ← integrator-owned
│   │   │   ├── dao/
│   │   │   │   ├── PlaylistDao.kt
│   │   │   │   ├── FavoriteDao.kt
│   │   │   │   ├── PlayHistoryDao.kt
│   │   │   │   └── CustomSkinDao.kt
│   │   │   └── entity/
│   │   │       ├── PlaylistEntity.kt
│   │   │       ├── PlaylistTrackCrossRef.kt
│   │   │       ├── FavoriteEntity.kt
│   │   │       ├── PlayHistoryEntity.kt
│   │   │       ├── CustomSkinEntity.kt
│   │   │       └── MusicFolderEntity.kt
│   │   ├── datastore/
│   │   │   └── AppPreferencesDataStore.kt
│   │   └── media/
│   │       ├── MediaStoreSource.kt
│   │       └── SafFolderSource.kt
│   ├── mapper/
│   │   ├── TrackMapper.kt
│   │   ├── PlaylistMapper.kt
│   │   └── SkinMapper.kt
│   └── repository/
│       ├── LibraryRepositoryImpl.kt
│       ├── PlaylistRepositoryImpl.kt
│       └── SkinRepositoryImpl.kt
│
├── playback/
│   ├── service/
│   │   └── MoosicHPlaybackService.kt
│   ├── controller/
│   │   └── PlaybackController.kt          ← integrator-owned contract; impl lives here too
│   ├── queue/
│   │   └── QueueManager.kt
│   └── audio/
│       ├── EqualizerController.kt
│       └── VisualizerController.kt
│
└── feature/
    ├── home/
    │   ├── HomeScreen.kt
    │   └── HomeViewModel.kt
    ├── library/
    │   ├── LibraryScreen.kt
    │   ├── LibraryViewModel.kt
    │   ├── albums/
    │   └── artists/
    ├── search/
    │   ├── SearchScreen.kt
    │   └── SearchViewModel.kt
    ├── player/
    │   ├── PlayerScreen.kt
    │   └── PlayerViewModel.kt
    ├── playlists/
    │   ├── PlaylistsScreen.kt
    │   └── PlaylistsViewModel.kt
    ├── skins/
    │   ├── SkinsScreen.kt
    │   ├── SkinsViewModel.kt
    │   └── editor/
    │       ├── SkinEditorScreen.kt
    │       └── SkinEditorViewModel.kt
    ├── lyrics/
    │   ├── LyricsScreen.kt
    │   ├── LyricsViewModel.kt
    │   └── parser/
    │       └── LrcParser.kt
    ├── visualizer/
    │   ├── VisualizerScreen.kt
    │   └── VisualizerViewModel.kt
    ├── equalizer/
    │   ├── EqualizerScreen.kt
    │   └── EqualizerViewModel.kt
    └── settings/
        ├── SettingsScreen.kt
        └── SettingsViewModel.kt
```

Create packages only when their implementation begins. The list above is the target structure, not a mandate to create empty directories.

---

## 4. Shared domain contracts

These interfaces and models are defined once and owned by the integrator. All agents read them; no agent modifies them without explicit assignment.

### 4.1 `Track` model

```kotlin
// domain/model/Track.kt
data class Track(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val dateAddedSeconds: Long?,
    val albumId: Long?,
    val artworkUri: Uri?
)
```

`Uri` is kept here because `Track` is unavoidably tied to Android content URIs for playback. Pure value objects that do not need URIs should not carry `Context` or other Android types.

### 4.2 `SkinConfig` model

```kotlin
// domain/model/SkinConfig.kt
data class SkinConfig(
    val id: String,
    val name: String,
    val backgroundColor: Long,
    val surfaceColor: Long,
    val accentColor: Long,
    val primaryTextColor: Long,
    val secondaryTextColor: Long,
    val cornerRadiusDp: Float,
    val artworkShape: ArtworkShape,
    val visualizerStyle: VisualizerStyle,
    val isBuiltIn: Boolean = false
)

enum class ArtworkShape { SQUARE, ROUNDED, CIRCLE }
enum class VisualizerStyle { BAR, WAVE, CIRCLE, NONE }
```

### 4.3 `PlaybackState` model

```kotlin
// domain/model/PlaybackState.kt
data class PlaybackState(
    val currentTrack: Track?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: RepeatMode,
    val queue: List<Track>
)

enum class RepeatMode { OFF, ONE, ALL }
```

### 4.4 Repository interfaces

```kotlin
// domain/repository/LibraryRepository.kt
interface LibraryRepository {
    fun observeTracks(): Flow<List<Track>>
    suspend fun scan(): Result<Unit>
    fun observeAlbums(): Flow<List<Album>>
    fun observeArtists(): Flow<List<Artist>>
    suspend fun search(query: String): List<Track>
    fun observeFolders(): Flow<List<MusicFolder>>
    suspend fun addFolder(uri: Uri): Result<Unit>
    suspend fun removeFolder(uri: Uri)
}

// domain/repository/PlaybackRepository.kt
interface PlaybackRepository {
    fun observePlaybackState(): Flow<PlaybackState>
    suspend fun play(track: Track)
    suspend fun playQueue(tracks: List<Track>, startIndex: Int)
    suspend fun pause()
    suspend fun resume()
    suspend fun seekTo(positionMs: Long)
    suspend fun skipToNext()
    suspend fun skipToPrevious()
    suspend fun setShuffleEnabled(enabled: Boolean)
    suspend fun setRepeatMode(mode: RepeatMode)
    suspend fun addToQueue(track: Track)
    suspend fun removeFromQueue(index: Int)
    suspend fun moveQueueItem(from: Int, to: Int)
}

// domain/repository/PlaylistRepository.kt
interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    suspend fun createPlaylist(name: String): Playlist
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    suspend fun addTrackToPlaylist(playlistId: Long, track: Track)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
    suspend fun reorderTrack(playlistId: Long, from: Int, to: Int)
    fun observeFavorites(): Flow<List<Track>>
    suspend fun addFavorite(track: Track)
    suspend fun removeFavorite(trackId: Long)
    suspend fun isFavorite(trackId: Long): Boolean
}

// domain/repository/SkinRepository.kt
interface SkinRepository {
    fun observeActiveSkin(): Flow<SkinConfig>
    suspend fun setActiveSkin(skinId: String)
    fun observeCustomSkins(): Flow<List<SkinConfig>>
    suspend fun saveCustomSkin(skin: SkinConfig)
    suspend fun deleteCustomSkin(skinId: String)
    fun getBuiltInPresets(): List<SkinConfig>
}
```

### 4.5 `PlaybackController` (playback layer contract)

```kotlin
// playback/controller/PlaybackController.kt
interface PlaybackController {
    val state: StateFlow<PlaybackState>
    fun play(track: Track)
    fun playQueue(tracks: List<Track>, startIndex: Int)
    fun pause()
    fun resume()
    fun seekTo(positionMs: Long)
    fun skipToNext()
    fun skipToPrevious()
    fun setShuffleEnabled(enabled: Boolean)
    fun setRepeatMode(mode: RepeatMode)
    fun addToQueue(track: Track)
    fun removeFromQueue(index: Int)
    fun moveQueueItem(from: Int, to: Int)
    fun release()
}
```

The `data/repository/PlaybackRepositoryImpl` wraps this controller and adapts it to the domain interface. The controller itself is backed by Media3's `MediaController` / `MediaBrowser` connection to `MoosicHPlaybackService`.

---

## 5. Navigation

Bottom navigation destinations (enum `AppDestination`):

| Destination | Route constant | Screen |
|---|---|---|
| Home | `home` | `HomeScreen` |
| Library | `library` | `LibraryScreen` |
| Playlists | `playlists` | `PlaylistsScreen` |
| Themes | `themes` | `SkinsScreen` |
| Settings | `settings` | `SettingsScreen` |

Additional routes (not in bottom nav):

| Route | Screen | Opens from |
|---|---|---|
| `player` | `PlayerScreen` | Tapping `MiniPlayer` |
| `skin_editor/{skinId}` | `SkinEditorScreen` | `SkinsScreen` |
| `library/albums/{albumId}` | `AlbumDetailScreen` | `LibraryScreen` |
| `library/artists/{artistId}` | `ArtistDetailScreen` | `LibraryScreen` |
| `playlists/{playlistId}` | `PlaylistDetailScreen` | `PlaylistsScreen` |

Rules:
- `AppNavHost.kt` is integrator-owned. Feature agents provide composable screen functions; integrator registers the routes.
- `MiniPlayer` persists above the bottom navigation bar whenever a current track exists. It is a component in `core/designsystem/component/`.
- No navigation destinations are created for unimplemented V1 features or future online functionality.

---

## 6. ViewModel pattern

Every feature screen has exactly one ViewModel. The ViewModel:

1. Exposes a single `StateFlow<XyzUiState>` (data class, immutable).
2. Accepts user actions through a `fun onAction(action: XyzAction)` function (or equivalents), where `XyzAction` is a sealed class.
3. Collects from repositories using `viewModelScope`.
4. Never directly touches MediaStore, Room, ExoPlayer or `Context`.

Example skeleton:

```kotlin
data class LibraryUiState(
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val permissionRequired: Boolean = false
)

sealed interface LibraryAction {
    data class Search(val query: String) : LibraryAction
    data class Sort(val key: SortKey) : LibraryAction
    object RequestScan : LibraryAction
    object RetryPermission : LibraryAction
}
```

---

## 7. Data flow: music playback

```
User taps Play
      │
      ▼
PlayerViewModel.onAction(PlayerAction.Play(track))
      │
      ▼
PlaybackRepository.play(track)         ← domain contract
      │
      ▼
PlaybackRepositoryImpl                  ← data layer
      │
      ▼
PlaybackController.play(track)         ← playback layer contract
      │
      ▼
MoosicHPlaybackService (Media3)        ← ExoPlayer instance lives here
      │
      ▼  StateFlow<PlaybackState> propagates back up
      │
PlayerViewModel.uiState updated
      │
      ▼
PlayerScreen recomposed
```

The ExoPlayer instance lives only inside `MoosicHPlaybackService`. UI connects through a `MediaController` session connection; it never creates its own ExoPlayer.

---

## 8. Data flow: library scan

```
LibraryViewModel.onAction(RequestScan)
      │
      ▼
LibraryRepository.scan()
      │
      ├── MediaStoreSource.queryAudio()     ← uses ContentResolver + coroutine dispatcher
      └── SafFolderSource.scanFolder(uri)   ← uses DocumentFile tree
      │
      ▼
TrackMapper.map(cursor row) → Track
      │
      ▼
LibraryRepository.observeTracks() emits updated list
      │
      ▼
LibraryViewModel.uiState updated
      │
      ▼
LibraryScreen recomposed
```

---

## 9. Database schema (Room)

Owned exclusively by the integrator. No agent may add or alter entities without an approved schema change.

| Table | Purpose | Key columns |
|---|---|---|
| `playlist` | User playlists | `id`, `name`, `created_at` |
| `playlist_track_cross_ref` | Tracks in playlists with order | `playlist_id`, `track_id`, `position` |
| `favorite` | Favorited track IDs | `track_id`, `added_at` |
| `play_history` | Recently played | `track_id`, `played_at` |
| `custom_skin` | User-created skin JSON | `id`, `name`, `config_json`, `created_at` |
| `music_folder` | SAF-granted folder URIs | `uri`, `granted_at` |

Rules:
- `track_id` stores the MediaStore ID, treated as a soft reference. The content URI is the durable identity.
- Use database migrations for all schema changes. No destructive migrations in production.
- Define indexes on `playlist_id` in `playlist_track_cross_ref` and on `played_at` in `play_history`.

---

## 10. Theme system

A single `MoosicHTheme` composable wraps the entire app. It reads the active `SkinConfig` from `SkinRepository` (via `AppViewModel` or a top-level theme ViewModel) and maps the config's color longs to `MaterialTheme` color scheme values.

Rules:
- `MoosicHTheme.kt` is integrator-owned.
- No feature screen accesses raw color values directly. Use `MaterialTheme.colorScheme.*` or custom design tokens exposed by the theme.
- Six built-in presets are provided by `SkinRepository.getBuiltInPresets()`. They are immutable constants in the data layer, not stored in the database.
- Custom skins are stored in the `custom_skin` table, serialized as JSON using Kotlin serialization.
- Active skin ID is persisted in DataStore as `PreferenceKeys.activeSkinId`.

---

## 11. Playback service and audio session

- `MoosicHPlaybackService` extends `MediaSessionService`.
- One `ExoPlayer` instance lives inside the service. The service creates it on `onCreate` and releases it on `onDestroy`.
- `EqualizerController` and `VisualizerController` attach to the ExoPlayer audio session ID.
- UI binds to the service through a `MediaController` via `SessionToken`. This connection is managed in one place (the app-level composition root or `AppViewModel`), not in individual feature ViewModels.
- Sleep timer is implemented as a coroutine job inside the playback layer, not in a UI ViewModel. It survives screen navigation.

---

## 12. Lyrics

- `LrcParser` is a pure Kotlin class with no Android dependencies.
- Input: raw string content of an `.lrc` file.
- Output: `LrcDocument` containing a list of `LrcLine(timestampMs: Long?, text: String)`.
- If no timestamps are found, all lines are plain; display scrolls manually or remains static.
- `LyricsViewModel` observes current track, resolves embedded lyrics via platform API and falls back to a `.lrc` file at a discoverable path.
- `LyricsScreen` highlights the current line by comparing `positionMs` against line timestamps.

---

## 13. Visualizer and equalizer

- Both are attached to the ExoPlayer audio session ID.
- `VisualizerController` and `EqualizerController` live in `playback/audio/`.
- The session ID is exposed from `PlaybackController` or `PlaybackState`.
- Both components detect hardware/API unavailability and report it through their own state flows.
- Feature ViewModels (`VisualizerViewModel`, `EqualizerViewModel`) collect that state and display appropriate unavailable messages — no silent failures.

---

## 14. Dependency wiring (manual)

All dependency construction happens in `MoosicHApplication` or a small top-level `AppGraph` object. The pattern is:

```
MoosicHApplication
  └── creates: MoosicHDatabase, DataStore, MediaStoreSource, SafFolderSource
        └── creates: LibraryRepositoryImpl, PlaylistRepositoryImpl, SkinRepositoryImpl
              └── creates: PlaybackController (connected to service)
                    └── exposed to: ViewModels via constructor injection
```

Feature ViewModels receive their repository dependencies through a simple `ViewModelProvider.Factory`. No DI framework is introduced in V1.
