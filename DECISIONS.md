# MoosicH — Decision Log

> This file records important technical decisions and their rationale.  
> When a decision changes, add a new entry referencing the superseded one. Do not delete old entries.  
> Integrator must approve new entries that affect shared architecture, contracts or build configuration.

---

## D-001 — Single-module app structure for Version 1

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Use a single Gradle app module with feature-oriented packages rather than multiple Gradle modules.

**Rationale:**  
Multi-module Gradle setups reduce build times at scale but add significant setup complexity and require careful API boundary management from day one. For a first version built by a small team with AI agents, the overhead of managing inter-module dependency graphs and API surface files outweighs the benefit. Package-level boundaries enforced by AGENTS.md provide the same conceptual isolation without the tooling cost. The package structure mirrors what a future multi-module migration would look like, so the transition is straightforward when build times become a real problem.

**Trade-offs accepted:**  
- Longer incremental builds as the codebase grows.  
- No compile-time enforcement of cross-package imports (enforced by review and agent rules instead).

---

## D-002 — Manual dependency injection instead of Hilt or Koin

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Wire dependencies manually in `MoosicHApplication` through a small `AppGraph` object. No DI framework in V1.

**Rationale:**  
Hilt adds meaningful build-time annotation processing cost and requires Gradle plugin setup that integrator-owns. Koin adds a runtime service locator that obscures dependency relationships. For a focused V1 with a known, bounded set of dependencies, a small handwritten graph is more transparent, faster to set up and easier to understand. If the dependency graph becomes unmanageable, migrating to Hilt is well-understood and the existing repository/ViewModel constructor patterns are already Hilt-compatible.

**Trade-offs accepted:**  
- Manual wiring of ViewModelFactory for each feature.  
- No scoped injection — all dependencies are effectively application-scoped unless manually scoped.

---

## D-003 — Media3 MediaSessionService for background playback

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Use `MediaSessionService` from AndroidX Media3 as the playback service. UI connects through a `MediaController` session connection.

**Rationale:**  
Media3 is the current recommended replacement for the deprecated `MediaBrowserServiceCompat`. It handles media session, notification, lock-screen controls and foreground service management in a cohesive API. Using `MediaController` for UI-to-service communication enforces the architectural boundary: the UI cannot accidentally hold a direct ExoPlayer reference, and playback state flows through a single observable channel.

**Trade-offs accepted:**  
- `MediaController` connection is asynchronous; the UI must handle the brief state before connection is ready.  
- Media3 version must be pinned in the version catalog; independent upgrades by feature agents are prohibited.

---

## D-004 — Exactly one ExoPlayer instance

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** One `ExoPlayer` instance is created and owned by `MoosicHPlaybackService`. It is released in `onDestroy`. No other component creates an ExoPlayer.

**Rationale:**  
Multiple ExoPlayer instances competing for the audio session cause audio focus conflicts, duplicate notifications and unpredictable equalizer/visualizer attachment. The `EqualizerController` and `VisualizerController` attach to the audio session ID exposed by this single instance. The `MediaController` / session API provides a clean way for UI to control playback without holding the player directly.

---

## D-005 — Room for user data; MediaStore as source of truth for tracks

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Room stores only user-generated data: playlists, favorites, play history, custom skins, and SAF folder URIs. Track metadata is not cached in Room; MediaStore is queried at scan time and results are held in memory or exposed through flows.

**Rationale:**  
Duplicating every MediaStore row in Room creates a sync problem: Room's copy becomes stale when files are added, deleted or moved, and resolving that reliably requires version tracking and conflict resolution. For V1 with local-only music, the platform index (MediaStore) is the authoritative source. The only persistent user data is what users create (playlists, favorites) or configure (skins, folder grants). Play history is stored in Room because MediaStore does not expose it.

**Trade-offs accepted:**  
- No offline track metadata access if MediaStore scan has not been run (acceptable for V1).  
- Very large libraries may cause flow emissions of large lists; this is a performance concern to revisit if needed.

**Open question:** Whether `PlayHistoryEntity` stores the MediaStore track ID, the content URI, or both. Using the content URI as the durable key is safer (MediaStore IDs can change after a rescan on some devices), but comparing URIs requires string equality. Decision: store both; use URI as the durable identity; use ID as a cache key only.

---

## D-006 — Kotlin Serialization for skin persistence

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Use Kotlin Serialization (kotlinx.serialization) to serialize `SkinConfig` to/from JSON for storage in `custom_skin.config_json`.

**Rationale:**  
`SkinConfig` is a data class with value types (Long color values, Float, enums). Kotlin Serialization produces concise, readable JSON with no reflection overhead at runtime (code-gen based). It integrates with the existing Kotlin toolchain. GSON was considered but adds a separate dependency and relies on reflection, which can break with R8/ProGuard. Moshi was considered but adds more setup. The JSON column approach means the skin schema can evolve; schema versions should be tracked.

**Decision detail:** Add a `schemaVersion: Int = 1` field to `SkinConfig`. When deserializing, if `schemaVersion` is missing or lower than current, apply migration or use defaults. The `SkinMapper` owns this migration logic.

---

## D-007 — DataStore Preferences for lightweight app settings

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Use DataStore (Preferences DataStore) for: active skin ID, playback behavior toggles, lyrics display options.

**Rationale:**  
SharedPreferences has a synchronous API and known threading issues. DataStore provides a coroutine-based, type-safe API without the schema definition overhead of Proto DataStore. For simple key-value preferences (a skin ID string, a boolean for lyrics display), Preferences DataStore is appropriate. If more complex structured preferences are needed later, Proto DataStore is a straightforward migration.

---

## D-008 — No DRM, no network permission in V1

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** V1 does not declare `INTERNET` permission and does not implement any DRM or licensing flow.

**Rationale:**  
MoosicH V1 is explicitly local-first. Adding network permission to the manifest, even unused, opens a surface for accidental network calls and complicates privacy review. If online features are added in a future version, the integrator adds the permission with a scope-specific review. DRM circumvention is explicitly out of scope per the product spec and poses legal risk.

---

## D-009 — Coil for asynchronous image loading

**Date:** 2026-12-17  
**Status:** Proposed (pending integrator approval before MH-009)  
**Decision:** Use Coil (`io.coil-kt:coil-compose`) for album artwork loading.

**Rationale:**  
Album artwork is loaded from content URIs (`content://media/external/audio/albumart/...`). Loading it on the main thread would cause ANRs and is prohibited by AGENTS.md. Coil integrates with Compose natively (`AsyncImage`), handles caching, and supports content URI loading out of the box. Glide was considered but has less native Compose integration. Picasso is not Compose-native. Manual Bitmap loading adds significant boilerplate for disk caching and lifecycle management.

**Requires:** Integrator approval and version catalog entry before Agent D begins MH-009.

---

## D-010 — LRC parser is a pure Kotlin class with no Android dependencies

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `LrcParser` takes a `String` and returns a `LrcDocument`. It has no Android imports.

**Rationale:**  
Keeping the parser free of Android types makes it fast to unit test without an instrumented test runner. The calling code (`LyricsViewModel`) handles file I/O and passes the string content. This follows the same principle applied to domain models: keep Android framework types at the boundary.

---

## D-011 — Sleep timer lives in the playback layer, not the UI

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Sleep timer is a `SleepTimerController` owned by the playback layer. It runs as a coroutine job in the `MoosicHPlaybackService` scope.

**Rationale:**  
A sleep timer implemented in a UI ViewModel or a Compose LaunchedEffect would stop counting when the screen is dismissed or the process is backgrounded. The timer must survive the UI lifecycle to be reliable. Running it in the service scope ensures it fires even when the app is in the background.

---

## D-012 — Equalizer and visualizer attach to the ExoPlayer audio session, not system-wide

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `EqualizerController` and `VisualizerController` attach to the audio session ID provided by ExoPlayer. They do not attempt to modify or capture other apps' audio sessions.

**Rationale:**  
System-wide audio effects require additional privileges and are not available to normal apps on Android 10+. Scoping to the app's own audio session is the correct and supported approach. The UI must clearly explain this scope limitation (e.g., "EQ applies to MoosicH only"). This avoids misrepresenting the feature as a system equalizer.

---

## D-013 — Navigation host is integrator-owned; feature agents provide composables only

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `AppNavHost.kt` is owned by the integrator. Feature agents write `XyzScreen` composables; the integrator registers routes and wires navigation arguments.

**Rationale:**  
Parallel edits to the navigation host by different agents are the most common source of merge conflicts in Compose navigation. Centralizing route registration in one file and one owner eliminates this conflict class entirely. It is a minor inconvenience for feature agents (they must request route addition) but prevents non-trivial integration issues.

---

## D-014 — Minimum SDK 23 (Android 6.0)

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `minSdk = 23`.

**Rationale:**  
Per the project specification. This covers the large majority of active Android devices. API 23 is also the first version that introduced runtime permissions, which the library scanner must handle. The team must test on at least one API 23–28 device or emulator as the runtime permission and storage access behavior differs across this range.

**Impact:** `READ_MEDIA_AUDIO` (API 33+) and `READ_EXTERNAL_STORAGE` (pre-API 33) must both be declared and requested appropriately.

---

## Unresolved decisions

| ID | Question | Blocking task | Resolution |
|---|---|---|---|
| U-001 | Confirm Coil version and add to version catalog before MH-009 starts | MH-009 | **Resolved — see D-009 (updated).** Use `io.coil-kt:coil-compose:2.x` (latest stable 2.x at project creation). Integrator adds to version catalog in MH-001. |
| U-002 | Decide whether `PlayHistoryEntity` stores track URI, track ID, or both | MH-007 | **Resolved — see D-005 (updated).** Store both. `track_uri` is the durable canonical key. `track_id` is a soft reference for fast aggregation. Smart-playlist queries group by URI; ID is used as a cache hint only. |
| U-003 | Confirm whether `MediaController` connection management lives in `AppViewModel` or a dedicated `PlaybackConnectionManager` | MH-010 | **Resolved — see D-015.** Connection is managed in `AppViewModel`. It is established once at app startup and held for the app lifecycle. ViewModels that need playback state collect from `PlaybackRepository`, which is backed by this single connection. |
| U-004 | Decide whether `MiniPlayer` state comes from `AppViewModel` or is injected per-screen | MH-008 | **Resolved — see D-015.** `MiniPlayer` reads `PlaybackState` from `AppViewModel.playbackState: StateFlow<PlaybackState>`, which `AppViewModel` obtains from `PlaybackRepository`. Feature ViewModels do not duplicate this state. |
| U-005 | Confirm target SDK value and foreground service type declaration required for Media3 | MH-001, MH-005 | **Resolved — see D-016.** Target SDK is set to the current stable Play-required target at the time of release (integrator confirms during MH-001). For target SDK 34+, the manifest must declare `android:foregroundServiceType="mediaPlayback"` on the `MoosicHPlaybackService` declaration. Agent B writes this to `MANIFEST_ADDITIONS.md`; integrator applies it. |

---

## D-015 — MediaController connection owned by AppViewModel; MiniPlayer state from AppViewModel

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `AppViewModel` creates the `MediaController` via `MediaController.Builder(context, sessionToken).buildAsync()` and holds it for the application lifetime. It wraps the controller in `PlaybackRepositoryImpl` and exposes `playbackState: StateFlow<PlaybackState>`. `MiniPlayer` and all playback-related feature ViewModels collect from `PlaybackRepository` through their own constructors — they do not hold `MediaController` directly.

**Rationale:**  
Resolves U-003 and U-004. Centralizing the connection in `AppViewModel` avoids multiple connection attempts, ensures the connection is ready before any screen renders, and gives `MiniPlayer` access to live state without requiring each screen to establish its own controller connection. `AppViewModel` is scoped to the activity and survives configuration changes, making it the correct owner.

**Trade-offs accepted:**  
- `AppViewModel` has a cross-cutting concern (playback connection + skin state). It is the composition root ViewModel, so this is acceptable.  
- If the connection drops (service dies and restarts), `AppViewModel` must handle reconnection. The service lifecycle and `MediaController.Listener.onDisconnected()` must be monitored and reconnection attempted.

---

## D-016 — Target SDK and foreground service type for Media3

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Target SDK is set to the current stable Google Play requirement at build time (integrator confirms in MH-001). The `MoosicHPlaybackService` manifest declaration must include `android:foregroundServiceType="mediaPlayback"` for target SDK ≥ 34, as required by Android 14+. Agent B documents this in `MANIFEST_ADDITIONS.md`; integrator applies it.

**Rationale:**  
Android 14 (API 34) requires apps targeting SDK 34 or higher to specify `foregroundServiceType` in the manifest for foreground services. Missing this declaration causes a `SecurityException` at runtime. Media3's `MediaSessionService` requires `mediaPlayback` as the type. Resolves U-005.

---

## D-017 — Queue implemented as MediaItem list; gapless is a consequence of architecture

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `QueueManager` always passes the full track list to ExoPlayer via `setMediaItems(items, startIndex, startPositionMs)`. It never calls `prepare()` or `setMediaItem()` (singular) on individual tracks mid-queue. When the queue is modified (add, remove, reorder), `QueueManager` rebuilds the `MediaItem` list and calls `setMediaItems()` with the current window index and position preserved.

**Rationale:**  
ExoPlayer achieves gapless playback by pre-buffering the next `MediaItem` in the playlist. This only works when items are queued as a list; sequential per-track `prepare()` calls clear the buffer and insert silence. Making gapless a consequence of the queue architecture (rather than a separate feature) means it cannot accidentally be broken by queue-management code.

**Constraint:** This approach means every queue modification triggers a `setMediaItems()` call. For large queues (1000+ tracks), this may have a small performance cost as ExoPlayer rebuilds its internal playlist. This is acceptable for V1; optimize later if profiling reveals a problem.

---

## D-018 — ReplayGain via custom AudioProcessor in the ExoPlayer render chain

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `ReplayGainProcessor` implements `AudioProcessor` and is registered in the `DefaultRenderersFactory` audio processor chain before the standard EQ effects. The signal chain order is: source → `ReplayGainProcessor` → standard platform EQ effects → output. The processor receives a per-track gain value (float, in dB) which is set by the playback service when a new `MediaItem` begins.

**Rationale:**  
ExoPlayer provides no built-in ReplayGain support. A custom `AudioProcessor` is the correct extension point; it is explicitly designed for per-sample amplitude transformations. The processor is stateless except for the current gain value, so it is safe to update between tracks. The gain must be applied before EQ to match the standard signal chain convention (normalize, then equalize).

**Implementation notes:**  
- Tag reading: use `MediaMetadataRetriever` for ID3v2 (`REPLAYGAIN_TRACK_GAIN` frame in MP3), Vorbis comments (FLAC/OGG), and MP4 user data. If tags are absent or malformed, apply 0 dB (no change).
- Mode (TRACK / ALBUM / DISABLED) is read from DataStore; default is TRACK.
- The processor applies: `sample * 10^(gainDb / 20)` per sample.
- Maximum gain is clamped at +12 dB to prevent clipping.

---

## D-019 — Dynamic player colors scoped to PlayerScreen via CompositionLocal

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `LocalPlayerColors` is a `CompositionLocal<PlayerColors?>` (nullable; null means use global skin). `PlayerScreen` extracts a palette from the current track's artwork on a background coroutine and provides the result via `CompositionLocalProvider`. No other screen reads `LocalPlayerColors`. Global screens continue to read `MaterialTheme.colorScheme.*` exclusively.

**Rationale:**  
The global `MoosicHTheme` applies the active skin everywhere. Dynamic colors must not affect navigation bar colors, bottom bar or other screens — they are specific to the Now Playing experience. `CompositionLocal` is the correct Compose mechanism for per-subtree overrides without prop-drilling. Using nullable `PlayerColors?` means a null check at the call site is explicit, preventing accidental propagation to callers that did not opt in.

**Dependency added:** `androidx.palette:palette-ktx` must be added to the version catalog by the integrator before MH-010 begins.

---

## D-020 — EQ profile data model includes deviceBinding for future compatibility

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `EqProfile` includes `deviceBinding: String? = null`. V1 ignores this field entirely — there is no automatic profile switching. The field is serialized to `eq_profile.device_binding` in Room. When a future task implements per-device switching, it queries `EqProfileDao` by `deviceBinding = currentOutputDeviceId` without requiring a schema migration.

**Rationale:**  
Per-device EQ switching is a highly requested feature (Musicolet's most praised feature). Including the binding field in the schema now costs nothing. Adding it later requires a Room migration and renegotiation of the integrator-owned schema. This is the correct forward-compatibility decision.

**What is explicitly not built in V1:**  
- No `AudioManager` output-device change listener.  
- No automatic profile lookup by device.  
- No UI for binding a profile to a device.

---

## D-021 — Backup format is a versioned zip with independent JSON sections

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** Backup is a `.zip` file containing individually versioned JSON files plus a `manifest.json`. Each section is independently parseable. If one section fails, others are still restored. The zip is written to / read from a user-chosen location via SAF.

**Rationale:**  
A single monolithic JSON file would cause total restore failure if any field is malformed. Independent sections with their own schema versions allow graceful partial restoration and future-proof schema evolution. SAF ensures the app never needs broad storage permission to write the backup.

**Constraint:** Backup does not include audio files. It only preserves user metadata. This must be clearly communicated in the UI ("Your music files are not included. This backup saves playlists, favorites, ratings, skins and settings.").

---

## D-022 — playlist_track_cross_ref uses track_uri as the durable reference

**Date:** 2026-12-17  
**Status:** Accepted (supersedes the note in D-005 regarding U-002)  
**Decision:** The `playlist_track_cross_ref` table uses `track_uri: String` (the content URI string) as the reference column, not `track_id: Long`. The old `track_id` column is retained as a soft reference for display/lookup but is not the join key.

**Rationale:**  
MediaStore track IDs can change on re-index after storage changes (SD card removal, file system operations). The content URI is more stable. Using URI as the reference ensures playlists survive re-scans that reassign IDs. URI comparison is a string comparison, which is slightly slower than integer comparison, but the number of tracks in a playlist is small enough that this is never a bottleneck.

**Impact on MH-007:** `PlaylistTrackCrossRef` entity has a `trackUri: String` primary key (composite with `playlistId`). `PlaylistRepositoryImpl.removeTrackFromPlaylist()` takes `trackUri: String`, not `trackId: Long`.

---

## D-023 — Jetpack Glance for home screen widget; approved dependency

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** The home screen widget is built with `androidx.glance:glance-appwidget`. This is an approved dependency that must be added to `gradle/libs.versions.toml` by the integrator before MH-025 begins.

**Rationale:**  
Glance wraps the `AppWidget` / `RemoteViews` API in a Compose-like DSL, reducing boilerplate significantly. It is the current Android-recommended approach for Compose-based widgets. The alternative (raw `RemoteViews`) is more verbose and inconsistent with the rest of the Compose codebase.

**Glance constraints that agents must respect:**  
- Only Glance composables (`Row`, `Column`, `Text`, `Image`, `Button`, `Box`, `Spacer`) — no arbitrary Jetpack Compose UI.  
- No `remember`, `LaunchedEffect`, `collectAsState` — these are Compose runtime APIs not available in Glance.  
- Widget state must come through `GlanceAppWidgetManager.updateAll()` with an `ActionCallback` or `update()` calls, not direct state flow collection.

---

## D-024 — SmartShuffleManager is in-memory, session-scoped, non-persistent

**Date:** 2026-12-17  
**Status:** Accepted  
**Decision:** `SmartShuffleManager` maintains an in-memory `LinkedHashSet<String>` of recently played track URIs in the current service session. Maximum set size: 100 entries. Oldest entry removed when the limit is reached. The set is cleared when the user replaces the queue, toggles shuffle off, or when the service is destroyed. It is not written to DataStore or Room.

**Rationale:**  
Smart shuffle is a session-quality-of-life feature. Users expect their current listening session to avoid repeats — not to remember across app restarts. Making it persistent would add complexity (the set needs to age out, reconcile with deleted tracks, etc.) that is not proportionate to the benefit. If users want persistent "already heard" tracking, that is a different, more complex feature (scrobbling/history-based shuffle) that is out of scope for V1.

---

## New unresolved decisions

| ID | Question | Blocking task |
|---|---|---|
| U-006 | Confirm `androidx.palette:palette-ktx` version for version catalog; must be added before MH-010 | MH-010 |
| U-007 | Confirm `androidx.glance:glance-appwidget` version for version catalog; must be added before MH-025 | MH-025 |
| U-008 | ReplayGain tag reading: `MediaMetadataRetriever` does not expose ReplayGain tags natively on all Android versions. Confirm whether Agent B should use `MediaMetadataRetriever.extractMetadata(METADATA_KEY_REPLAYGAIN_TRACK_GAIN)` where available, or parse tags manually using a lightweight bundled reader. If manual parsing is required, integrator must approve the dependency or the approach before MH-005 begins. | MH-005 |
| U-009 | M3U export: content URIs (`content://media/external/audio/media/123`) written to M3U files are not portable across devices or after re-index. Decide whether to write the last path segment (filename only), the relative path from MediaStore, or the full content URI. Full content URI is safest for same-device import; relative path is more portable. Must decide before MH-022 begins. | MH-022 |
| U-010 | Backup zip write: Android's `java.util.zip.ZipOutputStream` over a SAF `OutputStream` has a known issue with large files on some API levels (write buffer overflow). Confirm whether this is acceptable for V1 scope (backup files are small — only metadata) or whether a workaround is needed. | MH-029 |

## D-025 — Android completion mission

The attached mission supersedes planning-era scope and package examples. Keep the existing Kotlin tree, model constructors, single app module, min 23, target 34 and Media3 1.2.1. The first build has no production database or persisted playlists to migrate. Use versioned local persistence with atomic writes. Skin sharing is now in scope. The integrator owns Gradle, manifest, MainActivity, app navigation, artwork, lyrics, queue UI, settings, docs and QA. Feature owners have disjoint paths in the same checkout because the original source tree was excluded from Git.

### Shared interfaces for integration (relative to com.moosich.player)

- Playback owns playback/**, model/PlaybackState.kt, repository/PlaybackRepository.kt, repository/EqRepository.kt, feature/audio/** and corresponding tests. Keep playback.service.AudioService and playback.app.PlaybackRepositoryImpl(context: Context), implement PlaybackRepository with existing commands plus connect(), release(), playIndex(index: Int), clearQueue(), enqueue(tracks: List<Track>, next: Boolean), error: StateFlow<String?>, clearError(), spectrum: StateFlow<List<Float>> (empty when unavailable), setAnalyzing(enabled: Boolean). Expose feature.audio.AudioScreen(player: PlaybackRepository) with effects, timer and playback preferences. Record history via (application as MoosicHApplication).collection.recordPlay(track: Track) in a coroutine.
- Library owns repository/Library*, repository/Playlist*, data/library/**, feature/library/** and matching tests. Provide repository.LibraryRepositoryImpl(context: Context), repository.PlaylistRepositoryImpl(context: Context, library: LibraryRepository) with suspend recordPlay(track: Track), addTracks(id: Long, tracks: List<Track>), and existing repository contracts. LibraryRepository exposes loading: StateFlow<Boolean>, error: StateFlow<String?> and changes: Flow<Unit> for re-scan triggers. Provide feature.library.BrowseScreen(section: String, library: LibraryRepository, collection: PlaylistRepository, player: PlaybackRepository, openPlayer: () -> Unit, openLibrary: () -> Unit, requestPermission: () -> Unit, hasPermission: Boolean, addFolder: () -> Unit) for Home, Library, Playlists. Provide AddToPlaylistDialog(tracks: List<Track>, collection: PlaylistRepository, dismiss: () -> Unit). Integrator triggers scan on permission, resume and changes and manages folder settings.
- Skins owns model/SkinConfig.kt, repository/Skin*, feature/skins/**, core/theme/**, feature/player/** and corresponding tests. Expose repository.SkinRepositoryImpl(context: Context), core.theme.MoosicHTheme(skin: SkinConfig, content: @Composable () -> Unit), core.theme.LocalSkin, feature.skins.SkinsScreen(repository: SkinRepository), feature.player.MiniPlayer(player: PlaybackRepository, openPlayer: () -> Unit), feature.player.PlayerScreen(player: PlaybackRepository, favorite: Boolean, toggleFavorite: () -> Unit, open: (String) -> Unit, more: () -> Unit). Routes Queue, Lyrics, Audio, Visualizer, Skins, Back. Integrator provides shared artwork, visualizer, and more actions.
- Integrator provides MoosicHApplication.library and .collection (concrete), .skins, core.Artwork(track: Track?, modifier: Modifier, onColor: ((androidx.compose.ui.graphics.Color) -> Unit)? = null) and core.Spectrum(player: PlaybackRepository, modifier: Modifier, style: VisualizerStyle). Use MaterialTheme tokens, Compose Material3 and Material extended icons. Defaults and system fonts keep themes usable offline.

### Integration details

The installed baseline had a plain Service, an XML demonstration activity and no collection database. The implementation retains the Kotlin source layout, Media3 version and SDK levels, and activates Compose Material 3. The first schema uses SQLiteOpenHelper transactions, with Preferences DataStore for compact settings, queue and skin records. This supersedes D-005's proposed Room tooling. The compact widget uses platform RemoteViews in place of D-023's Glance dependency. The bounded local artwork loader uses Android thumbnails and MediaMetadataRetriever with a sampled color calculation instead of Coil and Palette. No network loader is required. Audio analysis reads decoded PCM in the service. Skin packages contain validated presentation settings only, with separately granted local fonts.

The live playback and effects contract is PlaybackRepository extending EqRepository. PlaybackController specializes it with the session ID. LibraryRepository exposes observable loading, options, ratings and track data. PlaylistRepository supports bulk ordered insertion. SkinRepository adds reduced motion, preview, export and local font grants. Source declarations and tests are authoritative for these contracts.
