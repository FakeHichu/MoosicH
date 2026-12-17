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

| ID | Question | Blocking task |
|---|---|---|
| U-001 | Confirm Coil version and add to version catalog before MH-009 starts | MH-009 |
| U-002 | Decide whether `PlayHistoryEntity` stores track URI, track ID, or both (see D-005) | MH-007 |
| U-003 | Confirm whether `MediaController` connection management lives in `AppViewModel` or a dedicated `PlaybackConnectionManager`; either choice must be documented before MH-010 | MH-010 |
| U-004 | Decide whether `MiniPlayer` state comes from `AppViewModel` (which observes `PlaybackRepository`) or is injected per-screen; needed before MH-008 | MH-008 |
| U-005 | Confirm target SDK value and foreground service type declaration required for Media3 on that target SDK | MH-001, MH-005 |
