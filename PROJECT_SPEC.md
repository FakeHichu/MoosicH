# MoosicH — Product & Engineering Specification

**Document type:** Product requirements + technical architecture + implementation plan  
**Product:** MoosicH  
**Platform:** Android  
**Release target:** Version 1.0 (local-first music player)  
**Status:** Planning baseline — implementation has not started  
**Primary tools:** Kiro AI and OpenCode  
**Language:** Kotlin  
**UI:** Jetpack Compose + Material 3

---

## 1. Product vision

MoosicH is a native Android music player focused on reliable local music playback and deep visual customization.

The first release must deliver a polished, dependable offline music experience. The architecture must leave clear extension points for online music discovery and authorized downloads in a later release, without implementing online functionality in Version 1.

### Product principles

1. **Playback reliability first.** Audio must continue when the UI is backgrounded or the screen is locked.
2. **Local-first.** Users can use the core app without an internet connection.
3. **Customization without fragility.** Themes and skins must be data-driven, validated and independent of individual screens.
4. **Small, understandable modules.** Features should have clear ownership and interfaces.
5. **Accessible and responsive UI.** Support system font scaling, sensible touch targets, contrast and different screen sizes.
6. **No speculative features.** Do not add dependencies or abstractions without a Version 1 requirement.

### Product tagline

**Your music. Your style. Your experience.**

---

## 2. Version 1 scope

### Included

- Automatic discovery of supported local audio through Android MediaStore.
- Manual folder selection through Android Storage Access Framework (SAF).
- Automatic incremental library updates via MediaStore content observer.
- Folder exclusion list to hide system sound folders from the library.
- Song library with search and sorting.
- Album, artist and genre browsing.
- Album artwork and audio metadata display where available.
- Playback: play, pause, seek, previous, next.
- Gapless playback.
- Playback speed control (0.25×–2× with pitch correction).
- ReplayGain support: read track and album gain tags and apply as a pre-EQ gain stage.
- Fade-out at sleep-timer expiry and configurable end-of-queue behavior.
- Stop-after-current-track action.
- Queue management.
- Persistent queue and playback state restoration after process death.
- Shuffle and repeat modes.
- Smart shuffle: deprioritize recently played tracks within a session.
- Background playback through Media3 and a media session service.
- System notification and lock-screen playback controls.
- Home screen and persistent mini-player.
- Home screen playback widget (compact 4×1).
- Playlists and favorites.
- Smart auto-playlists: Most Played, Recently Played, Recently Added.
- M3U/M3U8 playlist import and export.
- Save current queue as a named playlist.
- Track ratings (1–5 stars) stored locally.
- Listening history collection for future statistics display.
- Dark AMOLED default theme.
- Built-in skin presets.
- Custom theme editing: colors and selected visual properties.
- Persist active theme and user-created themes.
- Dynamic album artwork color theming on the Now Playing screen.
- Multiple Now Playing screen layout options.
- Embedded lyrics display when available.
- External synchronized `.lrc` lyrics support.
- Full-screen lyrics view.
- Basic audio visualizer using supported Android APIs.
- Equalizer using Android audio effects where supported by the device.
- Equalizer profiles: save and load named EQ configurations.
- Bass boost using Android audio effects where supported.
- Virtualizer (stereo widening) using Android audio effects where supported.
- Sleep timer with optional fade-out.
- Backup and restore: playlists, favorites, ratings, custom skins and listening history.
- Settings and permission/error states.

### Explicitly out of scope for Version 1

- Online music search/catalog discovery.
- Online streaming.
- Downloading music from third-party services.
- Cloud sync or user accounts.
- Social features or community skin marketplace.
- Lyrics scraping from unauthorized sources.
- DRM circumvention.
- Uploading or copying users' music to a server.
- Complex DSP or promises of identical equalizer support on every device.
- Wear OS, Android Auto and casting unless separately scoped.
- ID3 / Vorbis tag editing.
- Multiple independent queues.
- Automatic per-output-device EQ profile switching.
- True overlapping crossfade (dual audio streams).
- CUE sheet support.
- Hi-Res or USB DAC specialized output paths.
- Online album art downloading.
- Lyric timing editor.
- Import/export shareable skin packages.

### Future extension points (not implementation tasks now)

- Search legal/authorized music catalogs.
- Stream or download audio only where the provider explicitly permits it.
- Import/export shareable skin packages.
- Additional audio providers.
- Android Auto and external device integrations.
- Listening statistics display screen (data collection is V1; display screen is post-V1 optional).
- Multiple independent named queues.
- Automatic per-output-device EQ profile switching.
- In-app ID3 / metadata tag editor.
- Lyric timing editor.
- True overlapping crossfade.
- CUE sheet support.

Do not build empty screens or fake controls for future features. Keep future capabilities out of Version 1 navigation until they are real.

---

## 3. Target platform and baseline

| Item | Decision |
|---|---|
| Application name | MoosicH |
| Application ID / namespace | `com.moosich.player` |
| Platform | Android |
| Minimum SDK | 23 (Android 6.0) |
| Target SDK | Set to the current stable Play target required at release; use the project's configured SDK during development |
| Language | Kotlin |
| UI toolkit | Jetpack Compose |
| Design system | Material 3, customized for MoosicH |
| Architecture | MVVM + Repository, feature-oriented packages |
| Playback | AndroidX Media3 ExoPlayer |
| Background playback | Media3 `MediaSessionService` |
| Local database | Room |
| Preferences | DataStore |
| Audio discovery | MediaStore + SAF |
| Build | Gradle Kotlin DSL |
| Tests | JUnit, AndroidX test, Compose UI tests as appropriate |

Use compatible stable dependency versions. Centralize versions in the Gradle version catalog (`gradle/libs.versions.toml`) where practical. Do not let individual feature branches independently upgrade shared dependency versions.

---

## 4. Architecture

Use a pragmatic, feature-oriented MVVM architecture. Avoid unnecessary Clean Architecture ceremony, generic frameworks, service locators, or excessive interfaces.

### High-level layers

1. **Presentation**
   - Compose screens and reusable UI components.
   - ViewModels expose immutable `StateFlow` UI state.
   - UI sends user actions to ViewModels.
   - UI does not query MediaStore, Room or ExoPlayer directly.

2. **Domain**
   - Small domain models and use cases where they simplify business rules.
   - Repository contracts for library, playlists, preferences and playback state.
   - Keep Android framework types out of pure domain models where feasible.

3. **Data / platform**
   - MediaStore and SAF data sources.
   - Room entities, DAOs and database.
   - DataStore preferences.
   - Media3 playback implementation and Android audio effects.
   - Repository implementations and mapping.

### Proposed package structure

```text
app/src/main/java/com/moosich/player/
├── MoosicHApplication.kt
├── MainActivity.kt
├── app/
│   ├── MoosicHApp.kt
│   ├── AppViewModel.kt
│   └── navigation/
│       ├── AppDestination.kt
│       └── AppNavHost.kt
├── core/
│   ├── common/
│   ├── designsystem/
│   │   ├── color/
│   │   ├── typography/
│   │   ├── shape/
│   │   ├── component/
│   │   └── theme/
│   ├── model/
│   └── testing/
├── data/
│   ├── local/
│   │   ├── database/
│   │   ├── datastore/
│   │   └── media/
│   ├── mapper/
│   └── repository/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── playback/
│   ├── service/
│   ├── controller/
│   ├── queue/
│   └── audio/
└── feature/
    ├── home/
    ├── library/
    ├── search/
    ├── player/
    ├── playlists/
    ├── skins/
    ├── lyrics/
    ├── visualizer/
    ├── equalizer/
    └── settings/
```

This is a proposed logical structure, not a requirement to create every package immediately. Create packages when their implementation begins.

### Dependency direction

- `feature/*` may depend on `core/*` and domain contracts.
- `domain/*` must not depend on Compose, Activity, Media3, Room or feature packages.
- `data/*` implements domain repository contracts.
- `playback/*` owns Media3 and audio-session implementation details.
- `app/*` composes the application and navigation.
- Avoid circular dependencies.
- A feature must not reach into another feature's private implementation. Share stable models or UI components through `core` or domain contracts.

### State and threading

- ViewModels expose `StateFlow<UiState>` and accept explicit actions.
- Use coroutines and structured concurrency.
- Run I/O and database work off the main thread.
- Use immutable UI state.
- Do not expose mutable collections to UI.
- Do not use global mutable singletons for application state.
- Use dependency injection only if the project explicitly chooses and configures it. Do not independently introduce a DI framework in a feature branch. A small manual app-level dependency graph is acceptable for the first release.

---

## 5. Feature requirements

### 5.1 Application shell and navigation

Bottom navigation destinations:

1. Home
2. Library
3. Playlists
4. Themes
5. Settings

A persistent mini-player appears above bottom navigation when a current track exists. Tapping it opens Now Playing.

Requirements:
- Single activity.
- Compose navigation.
- Correct back-stack behavior.
- Preserve current playback when changing destinations.
- Display permission/loading/empty/error states.
- Do not create navigation destinations for unimplemented online features.

### 5.2 Home

Show:
- Recently played tracks.
- Recently added tracks.
- Favorites or quick access.
- Continue listening / current track.
- Clear empty state when no music is found.

Home content must come from repositories, not hardcoded sample songs in production.

### 5.3 Local library and discovery

Automatic discovery:
- Query MediaStore for audio media.
- Respect Android runtime permission requirements by OS version.
- Handle permission denied, permanently denied and no-results states.
- Query only required columns.
- Use stable media IDs and content URIs.
- Do not copy source audio files.
- Refresh safely and avoid blocking the UI.
- Filter non-music audio only if a reliable and user-configurable rule is provided; do not silently hide valid files.

Manual folder selection:
- Use `ACTION_OPEN_DOCUMENT_TREE` / `OpenDocumentTree` contract.
- Persist URI permission when supported.
- Store selected folder URI and scan supported audio documents within the selected tree.
- Handle revoked permissions and unavailable folders gracefully.
- Avoid claiming SAF folder access is identical to unrestricted filesystem access.

Library views:
- All songs.
- Albums.
- Artists.
- Genres.
- Folders / selected sources.
- Search.
- Sort by title, artist, album, date added, duration and genre where data exists.

Search should be local and responsive. Debounce text input where useful.

Folder exclusion:
- Allow users to mark specific folders as excluded from the library scan.
- Store exclusions in Room (`ExcludedFolderEntity`).
- Apply exclusions in `LibraryRepositoryImpl` before the track list is emitted.
- When a scan finds audio in known system folders (`Notifications/`, `Ringtones/`, `Alarms/`, `WhatsApp/`), suggest excluding them on first scan. The user must confirm.
- Do not silently exclude any folder without user action.

### 5.4 Playback

Use Media3 ExoPlayer behind a playback controller/repository boundary.

Required:
- Play/pause.
- Seek.
- Previous/next.
- Queue and queue reordering/removal.
- Shuffle.
- Smart shuffle: in shuffle mode, deprioritize tracks played in the last 30 minutes within the current session. This is a local in-memory weight; no ML or server required.
- Repeat off / one / all.
- Gapless playback: queue tracks as a `MediaItem` list in a single `setMediaItems()` call so ExoPlayer pre-buffers the next item. Never call `prepare()` on individual tracks mid-queue.
- Playback speed: expose `setPlaybackSpeed(speed: Float)` on `PlaybackController`. Speed range 0.25–2.0 in 0.25 steps. Pitch correction is applied by default via ExoPlayer's `PlaybackParameters(speed, pitch = 1.0f)`.
- ReplayGain: read `REPLAYGAIN_TRACK_GAIN` and optionally `REPLAYGAIN_ALBUM_GAIN` tags from audio metadata and apply a pre-gain adjustment via a custom `AudioProcessor` in the ExoPlayer render chain. The gain stage must be inserted before EQ effects. Supported tag containers: ID3v2 (MP3), Vorbis comments (FLAC/OGG), MP4 user data (M4A). If tags are absent, apply 0 dB gain (no change). If tags are malformed, log and skip silently.
- ReplayGain mode setting: Track gain (default), Album gain, Disabled. Persist in DataStore.
- Current track and playback state.
- Position/duration updates at a sensible UI update rate.
- Audio focus handling.
- Becoming-noisy handling (e.g. unplugged headphones).
- Notification controls.
- Lock-screen media controls.
- Background playback.
- End-of-queue behavior: Stop (default), Repeat All (alias of repeat mode), or no-op when repeat mode handles it. Configurable in settings.
- Stop after current track: a one-tap action on Now Playing that stops playback when the current track ends, without affecting the queue. Distinct from the sleep timer.
- Persistent queue and playback state: on each queue/position change, persist current track URI, queue track URI list, position, shuffle state and repeat mode to DataStore. Restore on service startup before the user interacts.
- Recover gracefully from deleted/unavailable media URIs.
- Release player resources correctly.

Playback service:
- Use Media3 `MediaSessionService` (or the current recommended Media3 service API).
- Declare required foreground service permissions and service type for the selected target SDK.
- Keep service lifecycle and notification responsibilities out of Compose screens.
- UI communicates through a controller/session connection, not by creating its own ExoPlayer.

Do not instantiate multiple competing ExoPlayer instances.

### 5.5 Playlists, favorites and smart collections

- Create, rename and delete playlists.
- Add/remove tracks.
- Preserve playlist order.
- Add/remove favorites.
- Persist through Room.
- Handle deleted tracks without crashing.
- Avoid duplicate entries unless product behavior explicitly allows them.

Smart auto-playlists (read-only, derived from play history and library data):
- **Most Played**: top 50 tracks by play count, all time.
- **Recently Played**: last 50 distinct tracks played, ordered by most recent.
- **Recently Added**: tracks whose `dateAddedSeconds` falls within the last 30 days, up to 100 tracks.
- These are virtual playlists — not stored in `playlist` table; generated by repository query.
- Display them in the Playlists screen above user playlists with a distinct visual indicator.

M3U import and export:
- Import `.m3u` and `.m3u8` files via SAF file picker.
- Parse `#EXTINF` lines for display name; match paths to known tracks by filename.
- Tracks not found in the library are skipped; a warning is shown listing skipped entries.
- Export any user playlist to an `.m3u8` file via SAF file save picker. Write absolute content URI paths.
- Do not parse or write extended M3U attributes beyond `#EXTINF`. Keep the parser simple and correct.

Save queue as playlist:
- A single action on the Now Playing screen / queue view saves the current queue as a new named playlist.
- Prompt the user for a name before saving.

Track ratings:
- Users may rate tracks 1–5 stars from the Now Playing screen or track context menu.
- Ratings are stored in Room (`TrackRatingEntity(trackUri, rating, updatedAt)`).
- Ratings are exposed through `LibraryRepository.observeRating(uri)` and `setRating(uri, rating)`.
- A "Top Rated" smart collection (tracks rated 4+) is shown in the smart collections section.
- Ratings are included in backup/restore.

### 5.6 Album artwork and metadata

- Prefer artwork/metadata available through MediaStore and embedded media metadata surfaced by platform APIs.
- Use content URIs or artwork references where possible.
- Provide placeholder artwork.
- Load artwork asynchronously and cache only where justified.
- Avoid decoding full-resolution artwork on the main thread.
- Do not bundle copyrighted sample album art as product assets.

### 5.7 Skin Studio / theme engine

The theme system is data-driven and centralized.

Built-in presets:
- Midnight: black + violet.
- AMOLED: pure black + white.
- Ocean: navy + cyan.
- Sunset: dark brown + orange.
- Forest: dark green + lime.
- Minimal: monochrome.

Default: **Dark AMOLED**.

Customizable Version 1 properties:
- Background color.
- Surface color.
- Primary/accent color.
- Primary and secondary text colors.
- Optional wallpaper/background image only if implementation can support it without destabilizing layout.
- Corner radius preset.
- Artwork shape preset.
- Visualizer style preset.
- Light/dark base mode if supported cleanly.

Requirements:
- A single `MoosicHTheme` / design token source drives all screens.
- Screens must not hardcode theme colors.
- Persist active skin and user-created skin definitions.
- Validate imported or stored values and provide defaults for missing/invalid fields.
- Support reset to a built-in preset.
- Support duplicate/edit/delete custom skins.
- Do not build a marketplace or remote skin download in Version 1.

Example conceptual skin model:

```kotlin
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
    val visualizerStyle: VisualizerStyle
)
```

Use a robust serialization approach selected by the project (e.g. Kotlin serialization or a small explicit converter). Keep UI-only types out of persisted models. Add schema/version handling if skin format is likely to evolve.

### 5.8 Lyrics

Version 1 support:
- Embedded lyrics when accessible from metadata/platform APIs.
- User-provided `.lrc` files.
- Parse timestamps and lyric lines.
- Display plain lyrics if synchronized timestamps are absent.
- Highlight current line for synchronized lyrics.
- Handle malformed or missing lyrics without breaking playback.

Do not scrape lyrics from websites or implement online lyrics search in Version 1.

### 5.9 Audio visualizer

- Use Android's supported visualization APIs attached to the active playback audio session where available.
- Respect API/device limitations.
- Release visualizer resources when playback/session changes or feature is not active.
- Provide a static or animated fallback when visualization is unavailable.
- Do not read or record microphone input.
- Do not claim exact audio waveform data if the chosen API only provides frequency bands/capture samples.

### 5.10 Equalizer, bass boost and virtualizer

All three use Android audio effects attached to the active ExoPlayer audio session.

Equalizer:
- Use Android `Equalizer` audio effect where supported.
- Detect available bands, frequency ranges and whether the effect is supported.
- Provide presets only when supported values can be mapped correctly to the hardware effect.
- Do not assume all devices expose the same number of bands or frequency ranges.
- Handle effect creation/release and audio-session changes.
- Explain unavailable effects in UI rather than crashing.
- Avoid claiming a global system equalizer if the implementation is scoped to this app's audio session.

EQ profiles:
- A named EQ profile stores band gains as a list of `BandGain(bandIndex, gainMillibels)`.
- Profile model: `EqProfile(id: String, name: String, bands: List<BandGain>, isBuiltIn: Boolean)`.
- Built-in profiles (Flat, Rock, Pop, Classical, Jazz, Bass Boost, Vocal Clarity) are immutable constants defined in code, not stored in Room.
- User-created profiles are stored in Room (`EqProfileEntity`) and can be renamed or deleted.
- Active profile ID is persisted in DataStore as `PreferenceKeys.activeEqProfileId`.
- The data model includes a `deviceBinding: String?` field (default null) for future per-device binding. V1 does not implement automatic switching; it stores the field for forward compatibility.
- Write unit tests for EQ profile serialization and band gain mapping.

Bass boost:
- Use Android `BassBoost` audio effect where supported.
- Expose a strength value (0–1000) through `EqualizerController`.
- Detect availability; show unavailable state in UI.

Virtualizer:
- Use Android `Virtualizer` audio effect where supported.
- Expose a strength value (0–1000) through `EqualizerController`.
- Detect availability; show unavailable state in UI.

All three effects share the `EqualizerController` and must be released and re-attached together on audio session changes. The session ID comes from `PlaybackController.audioSessionId`.

### 5.11 Sleep timer

- User selects a duration (5 min, 10 min, 15 min, 30 min, 45 min, 60 min, custom).
- Show remaining time.
- Allow cancel.
- Optional fade-out: if enabled, reduce playback volume linearly to zero over the last 30 seconds before expiry, then stop. Volume is restored to 100% if the timer is cancelled before it fires.
- Stop playback at expiry and release/retain resources according to playback service lifecycle.
- Use lifecycle-safe scheduling; do not rely on a UI coroutine that dies when the screen closes.
- Persist timer state only if restart behavior is explicitly designed and tested.

### 5.12 Settings

Include:
- Library rescan.
- Selected folder management (add/remove SAF folders).
- Excluded folder management (add/remove excluded paths).
- Theme reset / theme management entry.
- Playback behavior:
  - Gapless playback toggle (default on).
  - ReplayGain mode (Track gain / Album gain / Disabled).
  - Playback speed (default 1.0×).
  - End-of-queue behavior (Stop / no-op).
  - Smart shuffle toggle.
- Lyrics display options.
- Sleep timer defaults (last-used duration, fade-out toggle).
- Backup and restore.
- Sleep timer access.
- App version and basic about information.

### 5.13 Now Playing screen: layouts and dynamic colors

The Now Playing screen supports two selectable layout modes, stored in DataStore:

- **Standard layout**: album artwork takes roughly one third of the screen height; controls and metadata below.
- **Immersive layout**: album artwork fills the full screen width; controls overlay at the bottom with a translucent gradient.

Dynamic album art colors:
- When a track starts playing, extract a dominant palette swatch from the album artwork bitmap using the AndroidX `Palette` API.
- Apply the dominant color as a local accent tint for the Now Playing screen only: seek bar color, play/pause button tint, background gradient.
- Use `CompositionLocalProvider` with a `LocalPlayerColors` composition local to scope these colors to `PlayerScreen` without affecting the global skin.
- If palette extraction fails or returns no swatch, fall back to the global skin's accent color without error.
- `Palette` extraction must run on a background thread (IO dispatcher). Never call it on the main thread.
- Do not apply dynamic colors to any screen other than `PlayerScreen`.

### 5.14 Home screen widget

Provide one home screen widget using Jetpack Glance:

- **Compact 4×1 widget**: artwork thumbnail, track title, artist, play/pause button, skip-next button.
- Widget state reflects the active playback session via `MediaController`.
- Tapping the artwork or title opens the app to the Now Playing screen.
- Widget displays an empty state when nothing is playing.
- Widget does not store sensitive file paths in `RemoteViews` extras.
- Add `Glance` to the version catalog as an integrator-approved dependency before widget implementation begins.

### 5.15 Smart shuffle

When shuffle is enabled, smart shuffle deprioritizes recently played tracks:
- Maintain an in-memory set of recently shuffled track IDs within the current service session.
- When selecting the next track, avoid picking from the recently-played set if alternatives exist.
- The recently-played set resets when the user explicitly changes the queue or toggles shuffle off.
- Do not persist this state across process death; it is a session-only quality-of-life feature.
- If smart shuffle is disabled in settings, use standard random shuffle.

### 5.16 Track ratings

- Users may assign a star rating (1–5) to any track from the Now Playing screen or the track context menu.
- Ratings are stored in `TrackRatingEntity(trackUri: String, rating: Int, updatedAt: Long)`.
- Rating of 0 means unrated; unrated is the default.
- `LibraryRepository` exposes `suspend fun setRating(uri: Uri, rating: Int)` and `fun observeRating(uri: Uri): Flow<Int>`.
- A "Top Rated" smart collection (tracks rated 4 or 5) appears in the Playlists screen alongside other smart collections.
- Ratings must survive app updates and be included in the backup file.

### 5.17 Backup and restore

Provide a manual backup-and-restore feature accessible from Settings:

**Backup:**
- Write a single `.moosich-backup.zip` file to a user-chosen location via SAF write picker.
- Contents: `playlists.json`, `favorites.json`, `ratings.json`, `custom_skins.json`, `play_history.json`, `settings.json`, `manifest.json` (schema version, app version, timestamp).
- Each JSON file is independently versioned (`"schemaVersion": 1`).
- Serialize using Kotlin Serialization.

**Restore:**
- User selects a `.moosich-backup.zip` file via SAF open picker.
- Validate the manifest schema version before writing any data.
- Restore is additive by default: existing data is merged. Playlists with the same name and creation timestamp are skipped.
- Provide a "Replace all" option that clears existing user data before restoring.
- If any section fails to parse, skip it and report the failure; do not abort the full restore.

**Constraints:**
- No network access. Backup file stays on-device or in user-managed cloud storage (e.g. Google Drive via SAF).
- No audio files are included in the backup. Only user metadata.
- Do not log file contents or personal metadata during backup/restore.

---

## 6. Data model baseline

Use Room for persistent user data. MediaStore remains the source of truth for indexed device media; do not duplicate every MediaStore row in Room unless there is a demonstrated need for caching or user-specific metadata.

### Track domain model

```kotlin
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

Fields added over the original baseline: `albumArtist`, `genre`, `composer`, `year`, `trackNumber`, `discNumber`. These are read from MediaStore columns where available. Null means the tag is absent or unreadable. These fields are not stored in Room; they come from MediaStore at scan time.

### Room tables

| Table | Purpose | Key columns |
|---|---|---|
| `playlist` | User playlists | `id`, `name`, `created_at` |
| `playlist_track_cross_ref` | Tracks in playlists with order | `playlist_id`, `track_uri`, `position` |
| `favorite` | Favorited track URIs | `track_uri`, `added_at` |
| `play_history` | Play events | `track_id` (soft), `track_uri` (durable), `played_at` |
| `track_rating` | Star ratings per track | `track_uri`, `rating`, `updated_at` |
| `custom_skin` | User-created skin JSON | `id`, `name`, `config_json`, `created_at` |
| `eq_profile` | Named EQ profiles | `id`, `name`, `bands_json`, `device_binding` (nullable), `is_built_in` |
| `music_folder` | SAF-granted folder URIs | `uri`, `granted_at` |
| `excluded_folder` | Excluded folder paths | `path`, `excluded_at` |

Important:
- `playlist_track_cross_ref` uses `track_uri` (not `track_id`) as the durable reference. `track_id` from MediaStore can change after a rescan on some devices.
- `play_history` stores both `track_id` (for fast aggregation) and `track_uri` (for durable identity). Use URI as the canonical key.
- Use database migrations when schemas change. No destructive migrations for user playlists, favorites, ratings or skins in production.
- Define indexes: `playlist_id` on `playlist_track_cross_ref`; `played_at` on `play_history`; `track_uri` on `track_rating`.
- Keep database entities separate from UI models.

---

## 7. UI and visual design rules

### Overall look

- Dark AMOLED as the initial theme.
- Near-black app background.
- Violet accent for default identity.
- Clean typography and clear hierarchy.
- Album artwork is visually prominent on Now Playing.
- Subtle motion; avoid excessive animation that drains battery.
- Support edge-to-edge layout and system bars correctly.
- Touch targets should be comfortable (aim for at least 48dp).
- Respect font scaling and accessibility semantics.

### Shared components

Create reusable components only when they are genuinely shared:
- `MoosicHScaffold`
- `MoosicHBottomBar`
- `MiniPlayer`
- `TrackRow`
- `AlbumArtwork`
- `EmptyState`
- `PermissionState`
- `LoadingState`
- `PlaybackButton`
- Theme-aware cards/buttons

Do not build a huge design system before the first screens exist. Add shared components as repeated patterns emerge.

---

## 8. Permissions, privacy and reliability

Only request permissions when needed and explain why.

Likely permissions / platform capabilities:
- `READ_MEDIA_AUDIO` for Android 13+ where required.
- `READ_EXTERNAL_STORAGE` for older Android versions as applicable.
- Foreground service / media playback service declarations required by target SDK and Media3 service setup.
- SAF folder access through user action and persisted URI permissions.

Do not request broad storage access unless a later, justified feature truly requires it.

Privacy:
- Version 1 should not require an account.
- No audio upload.
- No analytics SDK unless separately approved.
- No network permission needed for local-only features unless a concrete dependency requires it. Reassess when online functionality is scoped.
- Do not log private file paths or sensitive metadata unnecessarily.

Reliability:
- Handle permission denial and revoked SAF grants.
- Handle removed SD cards and deleted files.
- Handle Bluetooth/headphone disconnects and audio focus changes.
- Avoid crashes on corrupt metadata or malformed LRC.
- Test process recreation and app restart.
- Never block the main thread with media scans, database work or artwork decoding.

---

## 9. Testing strategy

### Unit tests
- LRC parser (valid, invalid, offset, empty).
- Skin serialization, validation and defaults.
- Playlist ordering and duplicate rules.
- Repository mapping (MediaStore row → `Track`, including new genre/year/trackNumber fields).
- Sleep timer logic (start, cancel, expiry, fade-out volume ramp).
- Search/filter/sort logic (all sort keys including genre).
- ReplayGain tag parser (ID3v2 frame, Vorbis comment, MP4 user data; absent tags; malformed values).
- EQ profile serialization (bands_json round-trip, missing field defaults, invalid gain clamping).
- Smart auto-playlist queries (most played, recently played, recently added, top rated).
- Backup/restore serialization (round-trip for each section; schema version migration; partial parse failure).
- M3U parser (valid file, `#EXTINF` lines, empty file, missing tracks).
- Track rating storage and retrieval.
- Smart shuffle deprioritization logic.

### Instrumentation / integration tests
- MediaStore permission states.
- Room DAOs and migrations (all tables, including `eq_profile`, `excluded_folder`, `track_rating`).
- SAF persisted permission behavior.
- Playback controller/service integration.
- Audio session/effect availability where testable.
- Persistent queue state: write state, kill service, restart, verify restoration.
- Backup/restore: write backup file, restore, verify Room state matches.

### Compose UI tests
- Navigation.
- Empty library state.
- Permission rationale/state.
- Track list interaction.
- Player controls.
- Theme selection and persistence.
- Playlist creation flow.
- Dynamic player color theming (verify PlayerScreen uses palette color when artwork has a dominant swatch).
- Widget renders correct playback state.

### Manual device tests
- At least one Android 6–12 device/emulator where practical.
- Android 13+ permission flow.
- Current Android release.
- Physical device with headphones/Bluetooth.
- Background playback and notification.
- Screen lock.
- Audio focus interruption.
- Device with no equalizer/visualizer support.
- Large library and missing/corrupt files.
- Gapless transition between two tracks (live album with no silence between tracks).
- ReplayGain: track with known gain tag; verify volume change is audible and correct direction.
- Backup file created; app uninstalled; reinstalled; backup restored; playlists present.

---

## 10. Definition of Done — Version 1

Version 1 is not complete until all applicable checks pass:

- [ ] App builds from a clean checkout.
- [ ] App installs and launches on supported Android versions.
- [ ] Permission flows work and denial does not crash.
- [ ] MediaStore scan discovers local audio.
- [ ] Genre browsing works and displays correctly grouped tracks.
- [ ] Folder exclusion hides excluded audio from library.
- [ ] Automatic library update fires when files change without manual rescan.
- [ ] SAF folder selection persists and can be revoked safely.
- [ ] Song list, search and sorting work (all sort keys including genre).
- [ ] MP3 playback, seek, next and previous work.
- [ ] Gapless playback: two consecutive tracks with no silence transition without audible gap.
- [ ] Playback speed change applies correctly with pitch correction.
- [ ] ReplayGain gain is applied for a track with a known gain tag.
- [ ] Queue, shuffle and repeat work.
- [ ] Smart shuffle deprioritizes recently played tracks.
- [ ] Queue and position restored after force-stop and relaunch.
- [ ] Stop-after-current-track stops at end of track without affecting queue.
- [ ] Background playback continues with screen locked.
- [ ] Notification and lock-screen controls work.
- [ ] Audio focus and headphone disconnect are handled.
- [ ] Artwork and metadata show when available.
- [ ] Dynamic player colors change with album artwork.
- [ ] Both Now Playing layouts selectable and functional.
- [ ] Home screen widget shows current track and responds to play/pause.
- [ ] Playlists and favorites persist.
- [ ] Smart auto-playlists (Most Played, Recently Played, Recently Added, Top Rated) populate correctly.
- [ ] M3U export creates a readable file; M3U import recreates the playlist.
- [ ] Save-queue-as-playlist works.
- [ ] Track ratings save and are reflected in Top Rated collection.
- [ ] Backup file created successfully via SAF.
- [ ] Backup restored successfully: playlists, favorites and ratings are present after restore.
- [ ] Default AMOLED theme works.
- [ ] Presets and custom skins persist across restart.
- [ ] Lyrics/LRC parsing and display work.
- [ ] Full-screen lyrics view works.
- [ ] Visualizer works or gracefully falls back.
- [ ] Equalizer, bass boost and virtualizer work where supported or explain unavailability.
- [ ] EQ profile saves and loads correctly.
- [ ] Sleep timer stops playback correctly; fade-out reduces volume before stopping.
- [ ] No known critical crashes or data-loss issues.
- [ ] README contains setup, build and test instructions.

---

# 11. Implementation plan for Kiro AI + OpenCode

## Critical collaboration rule

**Do not ask multiple agents to edit the same files or the same shared architecture at the same time.**

Use one owner for integration. Delegate bounded tasks with explicit file ownership. Parallelize only after shared contracts and skeleton files are committed.

Recommended workflow:
- One primary integrator (you, using Kiro or OpenCode).
- Feature agents can implement isolated modules.
- The integrator owns Gradle, manifest, navigation integration, dependency wiring and final merges.
- Each agent must report changed files, decisions, tests and unresolved issues.
- Review and run tests after each merge.

## 12. Work breakdown and dependency order

### Stage 0 — Repository and architecture baseline (sequential; integrator)

Tasks:
1. Create Android Studio project and Git repository.
2. Configure Gradle wrapper, root plugins, version catalog and app module.
3. Set namespace/application ID.
4. Add minimal manifest and launcher activity.
5. Add Compose Material 3 and establish the app theme entry point.
6. Add package skeleton only where needed.
7. Add README with build commands.
8. Verify clean build and launch.

**Files owned by integrator:**
- `settings.gradle.kts`
- root `build.gradle.kts`
- `gradle/libs.versions.toml`
- `gradle.properties`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `MainActivity.kt`
- application composition root
- navigation integration

Do not delegate these files to parallel agents.

### Stage 1 — Define contracts (sequential; integrator)

Before parallel work, create and commit:
- Shared `Track` model.
- Playback state and controller API.
- Repository interfaces.
- Skin configuration model.
- Navigation destination names.
- Theme entry point.
- Database ownership decision.
- Package/file ownership map.

Keep contracts small. Prefer compiling interfaces and model files over long prose assumptions.

### Stage 2 — Parallel feature implementation

Only begin after Stage 1 contracts are committed. Use separate Git branches/worktrees where possible.

| Workstream | Owner | Main deliverables | Must not edit |
|---|---|---|---|
| A. Library data | Agent A | MediaStore scanner, SAF source, mapping, library repository tests | Gradle, manifest, navigation, playback |
| B. Playback engine | Agent B | Media3 service, controller implementation, queue and playback tests | UI navigation, library scanner, Gradle |
| C. Skin Studio | Agent C | Skin presets, persistence adapter if assigned, theme editor UI | Global theme entry point, navigation, Gradle |
| D. Library UI | Agent D | Home/library/search screens using agreed repository contracts | Data source implementation, navigation host |
| E. Player UI | Agent E | Mini-player and Now Playing UI using playback contract | Media3 service, navigation host |
| F. Lyrics & visualizer | Agent F | LRC parser and isolated UI/components | Playback service and shared models unless approved |

Important adjustment:
- Do not assign Room schema/database ownership to multiple agents.
- The integrator should own the Room database and migrations, or assign one dedicated data owner.
- Do not parallelize equalizer integration until playback audio-session API is stable.
- Do not parallelize navigation host changes. Feature agents provide screen composables; integrator wires routes.

### Stage 3 — Integration (sequential; integrator)

Merge one workstream at a time:
1. Library data.
2. Playback engine.
3. Library UI.
4. Player UI.
5. Skin Studio.
6. Lyrics.
7. Visualizer.
8. Equalizer and sleep timer.
9. Playlists/settings.

After each merge:
- Compile.
- Run relevant unit tests.
- Inspect changed files.
- Resolve API mismatches before the next merge.
- Commit a known-good integration point.

### Stage 4 — Stabilization and release

- Permission matrix testing.
- Playback lifecycle testing.
- Device/API compatibility testing.
- Accessibility and UI polish.
- Performance testing with a large library.
- APK/AAB build and signing setup.
- Release notes and README.

---

## 13. Agent task prompt template

Use this template for every Kiro/OpenCode delegated task. Replace bracketed values.

```text
You are implementing one bounded workstream in the MoosicH Android project.

Read first:
1. PROJECT_SPEC.md
2. README.md
3. The shared contract files listed below.
4. Existing code in the files you will touch.

Task:
[ONE clearly bounded task]

Owned files:
- [exact path]
- [exact path]

You may read other files, but do not modify files outside your ownership list.
If a change outside that list is essential, stop and report the proposed change instead of editing it.

Architecture rules:
- Kotlin + Jetpack Compose + Material 3.
- Follow the existing MVVM and repository conventions.
- Keep UI separate from data/platform implementation.
- Use immutable UI state and StateFlow for ViewModel state.
- Use coroutines and avoid main-thread I/O.
- Do not introduce a new dependency without approval.
- Do not change Gradle files, manifest, navigation host, shared models or public contracts unless explicitly assigned.
- Do not create duplicate models or parallel abstractions.
- Do not add fake/demo behavior to production code.
- Handle loading, empty, error and permission states where relevant.
- Add focused tests for business logic.

Compatibility:
- Preserve existing public APIs.
- Use the exact shared models and interfaces.
- If a required contract is missing or ambiguous, stop and ask/report; do not invent a competing contract.

Quality:
- Keep functions and classes focused.
- Prefer clear names over comments that restate code.
- Add comments only for non-obvious decisions.
- Avoid giant files, god classes, magic values and unnecessary abstractions.
- Do not suppress compiler warnings without explanation.
- Do not leave TODOs for required behavior.
- Do not claim tests passed unless you ran them.

Before finishing:
1. Run the narrowest relevant tests.
2. Run compilation if available.
3. List every changed file.
4. Summarize implementation decisions.
5. Report test commands and actual results.
6. List unresolved issues and any requested integration changes.
7. Do not commit or modify files outside your ownership unless instructed.
```

---

## 14. Token-efficient workflow

### Keep one source of truth

- Keep this document as `PROJECT_SPEC.md` in the repository.
- Add a short `AGENTS.md` with universal coding rules and ownership boundaries.
- Keep `ARCHITECTURE.md` focused on actual interfaces and dependency direction.
- Keep `DECISIONS.md` as a concise decision log.
- Keep `TASKS.md` with task IDs, owner, status and dependencies.
- Do not paste this entire specification into every prompt if the agent can read the files. Point it to the spec and only include the task-specific context.

### Use small tasks

Prefer tasks that can be completed and reviewed in one focused session. Example:
- Good: "Implement LRC timestamp parser and unit tests."
- Too broad: "Build the entire lyrics system."

### Ask agents to inspect before coding

Require each agent to report:
- Existing relevant files.
- Existing interfaces it will use.
- Exact files it intends to change.
- Any ambiguity or conflict.

Approve the plan before implementation for high-risk work.

### Limit context

For each task, provide:
1. The task.
2. The relevant spec section.
3. The exact shared contracts.
4. The allowed file list.
5. Acceptance criteria.
6. Test command.

Avoid repeatedly sending unrelated feature history.

### Avoid merge conflicts

- Use separate Git branches or worktrees.
- Never let two agents edit the same file concurrently.
- Keep `AndroidManifest.xml`, Gradle files, navigation host and application composition root integrator-owned.
- Have feature agents expose composables/APIs; integrator wires them.
- Merge small changes frequently.
- Do not merge several unreviewed agent branches together.

### Require evidence

Every task completion report must include:
- Files changed.
- Build/test commands executed.
- Actual pass/fail output summary.
- Known limitations.
- Any API/contract changes requested.

---

## 15. Suggested task IDs and acceptance criteria

| ID | Task | Depends on | Acceptance criteria |
|---|---|---|---|
| MH-001 | Project skeleton and clean build | None | App compiles and launches |
| MH-002 | Shared models and interfaces | MH-001 | Contracts compile and are documented |
| MH-003 | MediaStore scanner | MH-002 | Finds audio and handles permission states |
| MH-004 | SAF folder source | MH-002 | Folder grant persists and revoked grant handled |
| MH-005 | Playback service/controller | MH-002 | One player instance; background playback works |
| MH-006 | Library repository and mapping | MH-003, MH-004 | Library data exposed through repository |
| MH-007 | Room persistence | MH-002 | Playlist/favorite/skin persistence and migration tests |
| MH-008 | Navigation and app shell | MH-001, MH-002 | Five agreed destinations and mini-player slot |
| MH-009 | Home/library/search UI | MH-006, MH-008 | Real library state displayed |
| MH-010 | Now Playing and mini-player UI | MH-005, MH-008 | Controls reflect actual playback state |
| MH-011 | Playlist/favorites UI | MH-007, MH-008 | CRUD and ordering work |
| MH-012 | Theme engine and presets | MH-002, MH-008 | AMOLED default and presets apply consistently |
| MH-013 | Custom skin editor | MH-012, MH-007 | Custom skin saves and restores |
| MH-014 | Lyrics and LRC parser | MH-002, MH-005 | Embedded/plain/timed lyrics supported where available |
| MH-015 | Visualizer | MH-005 | Works where supported; safe fallback |
| MH-016 | Equalizer | MH-005 | Uses active audio session; unavailable state handled |
| MH-017 | Sleep timer | MH-005 | Stops playback at expiry and can be cancelled |
| MH-018 | Integration and release QA | All | Clean build and Definition of Done satisfied |

Dependencies are logical prerequisites; the integrator may adjust ordering based on the actual codebase.

---

## 16. Repository instruction files

### Suggested `AGENTS.md`

Place this at the repository root so Kiro/OpenCode agents can discover shared project rules.

```markdown
# MoosicH Agent Rules

1. Read PROJECT_SPEC.md before making changes.
2. Follow ARCHITECTURE.md and the existing code; do not invent competing patterns.
3. Kotlin, Jetpack Compose, Material 3, MVVM and repository boundaries are the project baseline.
4. Do not edit files outside the task's explicit ownership list.
5. Do not edit Gradle files, AndroidManifest.xml, navigation host or app composition root unless assigned.
6. Do not introduce dependencies without integrator approval.
7. Do not duplicate shared models, repository interfaces or theme tokens.
8. UI must not directly access MediaStore, Room or ExoPlayer.
9. Use immutable StateFlow UI state and lifecycle-aware collection.
10. Handle loading, empty, error, permission and unavailable-device states.
11. Add focused tests for business logic and report commands/results honestly.
12. Keep changes small, readable and reviewable.
13. Do not add fake data or nonfunctional placeholder controls to production paths.
14. Do not silently change public contracts; report proposed changes to the integrator.
15. Before finishing, list changed files, tests run, results and unresolved issues.
```

### Suggested `TASKS.md` status values

Use only:
- `BACKLOG`
- `READY`
- `IN_PROGRESS`
- `REVIEW`
- `BLOCKED`
- `DONE`

Every task should have one owner and one explicit file ownership list.

---

## 17. First execution sequence

Do not start all agents at once. Use this exact sequence:

1. Create the repository and save this file as `PROJECT_SPEC.md`.
2. Ask Kiro or OpenCode to inspect the specification and propose the initial Gradle/project setup. Do not ask it to implement features yet.
3. Have the integrator create the project skeleton and prove a clean build.
4. Commit the skeleton.
5. Define and commit the shared models and interfaces.
6. Add `AGENTS.md`, `ARCHITECTURE.md` and `TASKS.md`.
7. Start only the library and playback workstreams in parallel, each with separate ownership.
8. Integrate and test them before delegating dependent UI.
9. Add skins and remaining Version 1 features in controlled stages.
10. Run the complete Definition of Done checklist before release.

### Initial prompt for Kiro / OpenCode

```text
We are starting the MoosicH Android project.

First read PROJECT_SPEC.md fully. Do not implement feature functionality yet.

Your task is only to:
1. Inspect the current repository.
2. Propose the minimal Android Studio project skeleton.
3. Identify compatible stable versions for Kotlin, Android Gradle Plugin,
   Compose BOM, Media3, Room and DataStore.
4. Propose the Gradle version catalog.
5. Identify any specification conflicts or missing decisions.
6. List the exact files you intend to create or modify.
7. Explain how you will verify a clean build.

Do not generate the full application, do not create fake screens,
do not add unapproved dependencies and do not modify files until
the setup plan is reviewed.
```

---

## 18. Final engineering rules

- Prefer simple, explicit code over clever abstractions.
- One source of truth for playback state.
- One centralized theme system.
- One database owner and controlled migrations.
- One navigation integration owner.
- No duplicate ExoPlayer instances.
- No UI-thread media scanning or file operations.
- No hardcoded colors in feature screens.
- No unapproved dependency changes.
- No parallel edits to shared files.
- No feature is complete without tests and integration.
- A successful local build is required before merging.

**The project plan is the contract. If implementation needs to change it, update the specification or decision log explicitly rather than allowing agents to make silent architectural changes.**
