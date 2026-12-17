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
│   │   │   ├── MoosicHTheme.kt            ← integrator-owned; single theme entry point
│   │   │   └── LocalPlayerColors.kt       ← CompositionLocal for per-screen dynamic colors
│   │   ├── color/
│   │   │   └── MoosicHColors.kt
│   │   ├── typography/
│   │   │   └── MoosicHTypography.kt
│   │   ├── shape/
│   │   │   └── MoosicHShapes.kt
│   │   └── component/                     ← shared Compose components
│   └── testing/                           ← shared test helpers and fakes
│
├── domain/
│   ├── model/
│   │   ├── Track.kt                       ← integrator-owned; shared across all features
│   │   ├── SkinConfig.kt                  ← integrator-owned; shared skin model
│   │   ├── PlaybackState.kt
│   │   ├── Queue.kt
│   │   ├── Playlist.kt
│   │   ├── SleepTimer.kt
│   │   ├── EqProfile.kt                   ← new: named EQ profile model
│   │   └── PlayerColors.kt               ← new: dynamic album art color data class
│   ├── repository/
│   │   ├── LibraryRepository.kt           ← integrator-owned contract
│   │   ├── PlaybackRepository.kt          ← integrator-owned contract
│   │   ├── PlaylistRepository.kt          ← integrator-owned contract
│   │   ├── SkinRepository.kt             ← integrator-owned contract
│   │   └── EqRepository.kt               ← integrator-owned contract (new)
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
│   │   │   │   ├── CustomSkinDao.kt
│   │   │   │   ├── EqProfileDao.kt        ← new
│   │   │   │   ├── TrackRatingDao.kt      ← new
│   │   │   │   └── ExcludedFolderDao.kt   ← new
│   │   │   └── entity/
│   │   │       ├── PlaylistEntity.kt
│   │   │       ├── PlaylistTrackCrossRef.kt
│   │   │       ├── FavoriteEntity.kt
│   │   │       ├── PlayHistoryEntity.kt
│   │   │       ├── CustomSkinEntity.kt
│   │   │       ├── MusicFolderEntity.kt
│   │   │       ├── EqProfileEntity.kt     ← new
│   │   │       ├── TrackRatingEntity.kt   ← new
│   │   │       └── ExcludedFolderEntity.kt ← new
│   │   ├── datastore/
│   │   │   └── AppPreferencesDataStore.kt
│   │   └── media/
│   │       ├── MediaStoreSource.kt
│   │       └── SafFolderSource.kt
│   ├── mapper/
│   │   ├── TrackMapper.kt
│   │   ├── PlaylistMapper.kt
│   │   ├── SkinMapper.kt
│   │   └── EqProfileMapper.kt             ← new
│   ├── backup/
│   │   ├── BackupManager.kt               ← new: zip creation and extraction
│   │   └── BackupModels.kt                ← new: serializable backup section models
│   └── repository/
│       ├── LibraryRepositoryImpl.kt
│       ├── PlaylistRepositoryImpl.kt
│       ├── SkinRepositoryImpl.kt
│       └── EqRepositoryImpl.kt            ← new
│
├── playback/
│   ├── service/
│   │   └── MoosicHPlaybackService.kt
│   ├── controller/
│   │   ├── PlaybackController.kt          ← integrator-owned contract; impl lives here too
│   │   └── SleepTimerController.kt
│   ├── queue/
│   │   └── QueueManager.kt
│   └── audio/
│       ├── EqualizerController.kt         ← owns Equalizer + BassBoost + Virtualizer
│       ├── VisualizerController.kt
│       ├── ReplayGainProcessor.kt         ← new: AudioProcessor for gain adjustment
│       └── SmartShuffleManager.kt         ← new: session-scoped shuffle deprioritization
│
└── feature/
    ├── home/
    │   ├── HomeScreen.kt
    │   └── HomeViewModel.kt
    ├── library/
    │   ├── LibraryScreen.kt
    │   ├── LibraryViewModel.kt
    │   ├── albums/
    │   ├── artists/
    │   └── genres/                        ← new
    ├── search/
    │   ├── SearchScreen.kt
    │   └── SearchViewModel.kt
    ├── player/
    │   ├── PlayerScreen.kt
    │   └── PlayerViewModel.kt
    ├── playlists/
    │   ├── PlaylistsScreen.kt
    │   ├── PlaylistsViewModel.kt
    │   └── PlaylistDetailScreen.kt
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
    ├── widget/
    │   └── PlaybackWidget.kt              ← new: Glance widget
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
    val albumArtist: String?,
    val album: String?,
    val genre: String?,
    val composer: String?,
    val year: Int?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val durationMs: Long,
    val dateAddedSeconds: Long?,
    val albumId: Long?,
    val artworkUri: Uri?
)
```

`Uri` is kept here because `Track` is unavoidably tied to Android content URIs for playback. All new fields (`albumArtist`, `genre`, `composer`, `year`, `trackNumber`, `discNumber`) are nullable; a null value means the tag is absent or unreadable from MediaStore. These fields are read at scan time and are not persisted in Room.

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
    val smartShuffleEnabled: Boolean,
    val repeatMode: RepeatMode,
    val queue: List<Track>,
    val currentQueueIndex: Int,
    val playbackSpeed: Float,         // default 1.0f
    val stopAfterCurrent: Boolean,    // stop at end of current track
    val audioSessionId: Int           // for EQ/visualizer attachment
)

enum class RepeatMode { OFF, ONE, ALL }
```

`audioSessionId` is exposed here so `EqualizerController` and `VisualizerController` can re-attach when the session changes without coupling directly to the service.

### 4.4 Repository interfaces

```kotlin
// domain/repository/LibraryRepository.kt
interface LibraryRepository {
    fun observeTracks(): Flow<List<Track>>
    suspend fun scan(): Result<Unit>
    fun observeAlbums(): Flow<List<Album>>
    fun observeArtists(): Flow<List<Artist>>
    fun observeGenres(): Flow<List<Genre>>
    suspend fun search(query: String): List<Track>
    fun observeFolders(): Flow<List<MusicFolder>>
    suspend fun addFolder(uri: Uri): Result<Unit>
    suspend fun removeFolder(uri: Uri)
    fun observeExcludedFolders(): Flow<List<String>>
    suspend fun addExcludedFolder(path: String)
    suspend fun removeExcludedFolder(path: String)
    fun observeRating(uri: Uri): Flow<Int>
    suspend fun setRating(uri: Uri, rating: Int)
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
    suspend fun setSmartShuffleEnabled(enabled: Boolean)
    suspend fun setRepeatMode(mode: RepeatMode)
    suspend fun setPlaybackSpeed(speed: Float)
    suspend fun setStopAfterCurrent(stop: Boolean)
    suspend fun addToQueue(track: Track)
    suspend fun removeFromQueue(index: Int)
    suspend fun moveQueueItem(from: Int, to: Int)
    suspend fun saveCurrentQueueState()
    suspend fun restoreQueueState(): Boolean   // returns true if state was available
}

// domain/repository/PlaylistRepository.kt
interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    suspend fun createPlaylist(name: String): Playlist
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    suspend fun addTrackToPlaylist(playlistId: Long, track: Track)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String)
    suspend fun reorderTrack(playlistId: Long, from: Int, to: Int)
    suspend fun saveQueueAsPlaylist(name: String, tracks: List<Track>): Playlist
    fun observeFavorites(): Flow<List<Track>>
    suspend fun addFavorite(track: Track)
    suspend fun removeFavorite(trackUri: String)
    suspend fun isFavorite(trackUri: String): Boolean
    // Smart auto-playlists — read-only, generated by query
    fun observeMostPlayed(limit: Int = 50): Flow<List<Track>>
    fun observeRecentlyPlayed(limit: Int = 50): Flow<List<Track>>
    fun observeRecentlyAdded(withinDays: Int = 30, limit: Int = 100): Flow<List<Track>>
    fun observeTopRated(minRating: Int = 4, limit: Int = 100): Flow<List<Track>>
    // M3U
    suspend fun importM3u(uri: Uri): Result<Playlist>
    suspend fun exportPlaylist(playlistId: Long, destinationUri: Uri): Result<Unit>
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
    val audioSessionId: Int              // current ExoPlayer audio session ID
    fun play(track: Track)
    fun playQueue(tracks: List<Track>, startIndex: Int)
    fun pause()
    fun resume()
    fun seekTo(positionMs: Long)
    fun skipToNext()
    fun skipToPrevious()
    fun setShuffleEnabled(enabled: Boolean)
    fun setSmartShuffleEnabled(enabled: Boolean)
    fun setRepeatMode(mode: RepeatMode)
    fun setPlaybackSpeed(speed: Float)   // 0.25f–2.0f; pitch = 1.0f always
    fun setStopAfterCurrent(stop: Boolean)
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
| `library/genres/{genreName}` | `GenreDetailScreen` | `LibraryScreen` |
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
| `playlist_track_cross_ref` | Tracks in playlists with order | `playlist_id`, `track_uri`, `position` |
| `favorite` | Favorited tracks | `track_uri`, `added_at` |
| `play_history` | Play events | `track_id` (soft), `track_uri` (durable), `played_at` |
| `track_rating` | Star ratings per track | `track_uri`, `rating` (0–5), `updated_at` |
| `custom_skin` | User-created skin JSON | `id`, `name`, `config_json`, `created_at` |
| `eq_profile` | Named EQ configurations | `id`, `name`, `bands_json`, `device_binding` (nullable), `is_built_in` |
| `music_folder` | SAF-granted folder URIs | `uri`, `granted_at` |
| `excluded_folder` | Excluded folder paths | `path`, `excluded_at` |

Rules:
- `playlist_track_cross_ref` uses `track_uri` (not `track_id`) as the durable reference. MediaStore IDs can change after a rescan on some devices. The old `track_id` column is retained as a soft reference for display purposes only.
- `play_history` stores both `track_id` (soft, for fast aggregation) and `track_uri` (durable canonical key). Query smart playlists by URI; use ID as a cache hint only.
- `track_rating` rating of 0 means unrated.
- `eq_profile` `bands_json` stores a JSON array of `{bandIndex, gainMillibels}` objects. `is_built_in` profiles are not stored in Room (they are constants in `EqRepositoryImpl`); if `is_built_in = true` somehow appears in the table it is ignored on read.
- Use database migrations for all schema changes. No destructive migrations in production.
- Define indexes: `playlist_id` on `playlist_track_cross_ref`; `played_at` on `play_history`; `track_uri` on `track_rating`.
- Schema version starts at 1.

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

**Gapless playback:** The queue is passed to ExoPlayer as a complete `MediaItem` list via `setMediaItems()`. ExoPlayer pre-buffers the next item automatically. `QueueManager` never calls `prepare()` or `setMediaSource()` on individual tracks mid-queue; it always rebuilds the item list and calls `setMediaItems()` with the current position retained.

**ReplayGain:** A `ReplayGainProcessor` (implements `AudioProcessor`) is registered in the `DefaultRenderersFactory` audio processor chain before EQ effects. It reads a `replayGainDb: Float` value provided per-track by the playback layer, and scales the PCM sample amplitude accordingly. If the value is 0.0f, no scaling is applied. The processor chain order is: source → `ReplayGainProcessor` → standard EQ effects → output.

**Persistent queue state:** On every meaningful change (track change, queue modification, seek position change ≥ 5 s), write to DataStore: current track URI, queue as ordered list of track URIs, current queue index, position, shuffle flags, repeat mode. On service `onCreate`, before creating the `MediaSession`, check DataStore for a saved state and restore if present. Restoration is best-effort: tracks whose URIs are no longer accessible are silently skipped.

**Smart shuffle:** `SmartShuffleManager` maintains an in-memory `LinkedHashSet<String>` of recently played track URIs in the current service session (maximum 100 entries; oldest removed first). When ExoPlayer's `ShuffleOrder` is queried for the next index, `SmartShuffleManager` biases selection away from entries in the set when alternatives exist. This is entirely in-memory; it does not survive process death.

**Audio session ID exposure:** `PlaybackState.audioSessionId` is updated whenever ExoPlayer's `AudioSessionIdListener` fires. `EqualizerController` and `VisualizerController` observe this value and re-attach when it changes.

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
- The session ID is exposed from `PlaybackState.audioSessionId`.
- Both components observe `audioSessionId` from `PlaybackController.state` and re-attach when the value changes.
- Both components detect hardware/API unavailability and report it through their own state flows.
- Feature ViewModels (`VisualizerViewModel`, `EqualizerViewModel`) collect that state and display appropriate unavailable messages — no silent failures.
- **Visualizer sampling rate:** Cap `Visualizer` callback processing at 60 Hz via a `conflate()` on the state flow. Do not post full-rate sample arrays to the Compose rendering thread.

`EqualizerController` manages three distinct Android audio effects:
- `android.media.audiofx.Equalizer` — per-band gain.
- `android.media.audiofx.BassBoost` — low-frequency enhancement.
- `android.media.audiofx.Virtualizer` — stereo widening.

All three share the same audio session ID, are created and released together, and report availability through a single `AudioEffectsState`:

```kotlin
data class AudioEffectsState(
    val equalizerSupported: Boolean,
    val bassBoostSupported: Boolean,
    val virtualizerSupported: Boolean,
    val bandCount: Int,
    val bandFrequencies: List<Int>,        // center frequencies in mHz
    val bandGains: List<Int>,              // current gains in millibels
    val bassBoostStrength: Int,            // 0–1000
    val virtualizerStrength: Int,          // 0–1000
    val activeProfileId: String?
)
```

---

## 14. EQ profiles

```kotlin
// domain/model/EqProfile.kt
data class EqProfile(
    val id: String,
    val name: String,
    val bands: List<BandGain>,
    val isBuiltIn: Boolean = false,
    val deviceBinding: String? = null      // reserved for future per-device switching; null in V1
)

data class BandGain(val bandIndex: Int, val gainMillibels: Int)
```

```kotlin
// domain/repository/EqRepository.kt
interface EqRepository {
    fun observeProfiles(): Flow<List<EqProfile>>
    fun observeActiveProfile(): Flow<EqProfile?>
    suspend fun setActiveProfile(profileId: String)
    suspend fun saveProfile(profile: EqProfile)
    suspend fun deleteProfile(profileId: String)   // built-in profiles cannot be deleted
    fun getBuiltInProfiles(): List<EqProfile>
}
```

Built-in profiles (immutable constants in `EqRepositoryImpl`): Flat, Rock, Pop, Classical, Jazz, Bass Boost, Vocal Clarity. Active profile ID is persisted in DataStore as `PreferenceKeys.activeEqProfileId`.

---

## 15. Dynamic album art colors

Dynamic colors are scoped exclusively to `PlayerScreen`. The mechanism:

1. `PlayerViewModel` observes `currentTrack.artworkUri`.
2. When the URI changes, it launches a coroutine on the IO dispatcher that loads the bitmap (via Coil's `ImageLoader.execute()`) and runs `Palette.from(bitmap).generate()`.
3. The extracted dominant swatch (or vibrant swatch as fallback) is wrapped in `PlayerColors(accent: Color, onAccent: Color, background: Color)` and emitted to `PlayerUiState`.
4. `PlayerScreen` wraps its content in `CompositionLocalProvider(LocalPlayerColors provides playerColors)`.
5. Only composables inside `PlayerScreen` read `LocalPlayerColors.current`. Global screens read `MaterialTheme.colorScheme` as before.
6. If palette extraction returns no usable swatch (e.g., blank artwork, extraction exception), `PlayerColors` defaults to the global skin's accent and surface values — no visible error.
7. The `Palette` API is part of `androidx.palette:palette-ktx`, which must be added to the version catalog by the integrator before MH-010.

```kotlin
// core/designsystem/theme/LocalPlayerColors.kt
data class PlayerColors(
    val accent: Color,
    val onAccent: Color,
    val background: Color
)

val LocalPlayerColors = compositionLocalOf<PlayerColors?> { null }
```

---

## 16. Home screen widget

The widget is implemented using **Jetpack Glance** (`androidx.glance:glance-appwidget`), which must be added to the version catalog by the integrator before MH-025.

Architecture:
- `PlaybackWidget` extends `GlanceAppWidget`.
- Widget state is sourced from `MediaController` connected to `MoosicHPlaybackService` via `SessionToken`.
- State updates are pushed to the widget via `GlanceAppWidgetManager.updateAll()` called from a `BroadcastReceiver` that listens to `MediaSession` playback state broadcasts.
- Widget actions (play/pause, skip) send `PendingIntent` commands to `MoosicHPlaybackService` via the standard Media3 session command mechanism.
- Widget does not hold a persistent `MediaController` connection; it fetches state on update and releases immediately.

Glance constraints to respect:
- Only Glance composables (`Row`, `Column`, `Text`, `Image`, `Button`) — no arbitrary Compose layout.
- No complex animations.
- Maximum two widget sizes: 4×1 compact and 4×2 expanded (optional).

---

## 17. Backup and restore

`BackupManager` lives in `data/backup/` and is owned by the integrator.

```kotlin
class BackupManager(
    private val db: MoosicHDatabase,
    private val dataStore: AppPreferencesDataStore,
    private val context: Context
) {
    suspend fun createBackup(destinationUri: Uri): Result<Unit>
    suspend fun restoreBackup(sourceUri: Uri, replaceAll: Boolean): RestoreResult
}

data class RestoreResult(
    val success: Boolean,
    val sectionsRestored: List<String>,
    val sectionsFailed: List<String>,
    val schemaVersion: Int
)
```

Backup file format: a `.zip` written to the SAF `destinationUri`. Contents:
```
manifest.json          { "schemaVersion": 1, "appVersion": "...", "createdAt": "..." }
playlists.json         [ { "name": ..., "createdAt": ..., "tracks": [ { "uri": ..., "position": ... } ] } ]
favorites.json         [ { "uri": ..., "addedAt": ... } ]
ratings.json           [ { "uri": ..., "rating": ... } ]
custom_skins.json      [ { ... SkinConfig JSON ... } ]
play_history.json      [ { "uri": ..., "playedAt": ... } ] (last 1000 entries)
settings.json          { "activeSkinId": ..., "replayGainMode": ..., ... }
```

Each section is independently versioned. `BackupManager` reads `manifest.json` first; if `schemaVersion > MAX_SUPPORTED_VERSION`, abort with an error. Unknown JSON fields in any section are ignored (lenient deserialization).

---

## 18. DataStore preference keys (complete list)

All DataStore keys live in `PreferenceKeys` object inside `AppPreferencesDataStore`:

```kotlin
object PreferenceKeys {
    val activeSkinId = stringPreferencesKey("active_skin_id")
    val activeEqProfileId = stringPreferencesKey("active_eq_profile_id")
    val replayGainMode = stringPreferencesKey("replay_gain_mode")     // TRACK / ALBUM / DISABLED
    val playbackSpeed = floatPreferencesKey("playback_speed")
    val gaplessEnabled = booleanPreferencesKey("gapless_enabled")
    val smartShuffleEnabled = booleanPreferencesKey("smart_shuffle_enabled")
    val endOfQueueBehavior = stringPreferencesKey("end_of_queue_behavior")  // STOP / CONTINUE
    val sleepTimerFadeOut = booleanPreferencesKey("sleep_timer_fade_out")
    val nowPlayingLayout = stringPreferencesKey("now_playing_layout")  // STANDARD / IMMERSIVE
    val lyricsDisplayEnabled = booleanPreferencesKey("lyrics_display_enabled")
    // Persistent queue state (write on each change; read on service start)
    val savedQueueTrackUris = stringPreferencesKey("saved_queue_uris")    // JSON array
    val savedQueueIndex = intPreferencesKey("saved_queue_index")
    val savedQueuePositionMs = longPreferencesKey("saved_queue_position_ms")
    val savedShuffleEnabled = booleanPreferencesKey("saved_shuffle_enabled")
    val savedRepeatMode = stringPreferencesKey("saved_repeat_mode")
}
```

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
