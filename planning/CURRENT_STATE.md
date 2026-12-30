# Current state · 2026-12-31

## 01G.2 · Shared Now Playing controls and queue entry

- The first increment uses the existing Resonance slider and skip buttons in the shared transport. Line, segments and needle map to Classic, Segmented and Precision. Scrubbing previews locally, commits on release and checks the live URI, queue index and duration before seeking. Buffering offers Pause, and Next follows the same controller availability as the dock.
- The Queue shortcut exposes current position and total tracks to accessibility services. The empty state offers Open queue. Both use the existing navigation route. The selected skin still controls shortcut placement, primary button styling, control shape and text.
- Focused Gradle checks with JDK 17 passed 21 tests across PlayerInteractionsTest, PlayerPaletteTest, ResonanceSliderTest and ResonanceIconButtonTest. Debug and instrumentation APK assembly succeeded in the same 2m 37s run.
- Full offline `:app:testDebugUnitTest :app:lintDebug` completed in 3m 21s. All 271 tests in 44 suites passed with no skips. Lint reported zero errors and 16 existing warnings. Debug APK `app/build/outputs/apk/debug/app-debug.apk` is 19,680,470 bytes, SHA-256 `eaa052c290e1a3db438ccbf03da1f83c7fe3eeb200ea3e046a9e2ca47bbfe213`.
- The first device run checked Compose before the activity resumed. ProductionResonanceTest now waits for the activity to stop and resume around the Home round trip. The test APK rebuilt in 26s.
- A host restart interrupted verification. A second run stopped during NavigationTest when the emulator rendering thread crashed. After switching to ANGLE and restoring the four generated MediaStore fixtures and APKs, ProductionResonanceTest passed in 16.831s on disposable Android 14 emulator G2Small. It exercised seeking, disabled Next at queue end, queue position and navigation, and playback across background and resume.
- All 12 instrumentation tests passed in 58.161s with `adb -s emulator-5584 shell am instrument -w -e g1Fixture 1 com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner`. Total 283 passing tests. The Obsidian skin showed all transport controls and shortcuts during playback at 720 × 1560, 300 dpi. The fixture had no cover art. See `app/build/reports/resonance/now-playing-01g2.png`.
- Next for 01G.2, check compact widths and enlarged text across the remaining player layouts, including shortcut overflow and seek accessibility. Physical TalkBack verification remains open.

**01G.1 production integration is complete.** Goal 00 verified the baseline. Branch `main` tracks `origin/main` at `6e1f94a6fab8abcf5b1ecf803d424d4885b645fa`. Preserve existing edits. Check `git status -sbuall` on resume.

## First functional Resonance build · 01G.1

- Home uses the real library, active track, album groups, smart collections and playlists. Existing track menus, Home ordering and visibility, permission and folder paths remain available.
- The main Scaffold measures the Unified Dock and applies system insets once. Destination state and navigation callbacks remain in the existing NavHost. The dock reads one Media3 session through the playback repository. Next visibility and buffering come from that controller. Progress reads stay local to the rail.
- A runtime paper or violet default follows the system for unconfigured users. Saved skins and activation rules remain authoritative. Home reuses cached artwork profiles, invalidates by revision, and samples off the main thread. Solid, fixed, locked and true-black backgrounds retain a uniform field. The existing render decision governs Battery Saver and opaque fallback.
- Sources live under `app/src/main/kotlin/com/moosich/player/` in `app/AppNavHost.kt`, `app/ProductionDock.kt`, `feature/library/HomeContent.kt` and `core/theme/ResonanceEnvironment.kt`. Production coverage is in `ProductionResonanceTest.kt` and `ResonanceEnvironmentTest.kt`. The device test requires the opt-in disposable MediaStore fixture.
- The first device runs exposed a list reset during Scaffold measurement, inconsistent item counts during Library updates and outdated playback and skin test assumptions. Browse now reads one snapshot per composition, keeps the tools row keyed and defers necessary scroll resets. AppViewModel shares one active skin selection. Tests select the mini-player by its Open player action. The opt-in production test clears its temporary queue on completion.
- Built with JDK 17 and the Gradle wrapper. `:app:assembleDebug :app:assembleDebugAndroidTest` succeeded in 1m 18s. Debug APK `app/build/outputs/apk/debug/app-debug.apk` is 19,680,470 bytes (18.77 MiB). SHA-256 `831ca4c5b53ae2b446f34fe01637290f74257e2df6cbe7e76359de13a072dffd`.
- `:app:testDebugUnitTest :app:lintDebug` succeeded in 3m 5s. XML reports show 271 JVM and Robolectric tests in 44 suites, all passed with zero skips. Lint reported zero errors and the 16 baseline warnings. Both focused Android tests passed in 38.688s. Initial full runs passed 11 of 12. After actual playback, Media3 prepared the paused StudioPreviewTest queue and reported source errors on its placeholder URIs. Resetting the queue index did not resolve this. The fixture-enabled preview test now uses three readable MediaStore tracks. The original three placeholder rows are retained for isolated, unseeded runs.
- Earlier interrupted Gradle commands exited 143. Offline lint initially lacked tool jars. The wrapper restored the pinned artifacts, then completed offline verification. Emulator graphics crashes required restarting the disposable AVD with ANGLE and Vulkan disabled.
- Final instrumentation passed all 12 tests in 84.491s with `adb -s emulator-5580 shell am instrument -w -e g1Fixture 1 com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner`. Total across JVM and Android was 283 passing tests.

### Production verification

- Used serial-specific ADB commands on the disposable MoosicH01G1 AVD, Android 14 API 34. MediaStore indexed six generated, non-musical noise fixtures with original artwork, English, Tamil and mixed-language metadata. One fixture has neither artist nor artwork.
- Manual checks covered audio permission, the empty Home path, library search for Soft Meridian, playback, dock pause and resume, Next, navigation, background and reopen. MediaSession reported playing across the background transition and advanced the active index on Next. The Home row menu added Apricot Signal to Favourites and created a one-song QARecords playlist. Opening its Home row showed the matching track. The last Edit Home control cleared the paused dock.
- Inspected standard and compact widths, a landscape viewport, a mirrored Arabic locale, light and dark defaults, explicit Obsidian and 1.4× text. Large type uses two navigation rows. The short landscape viewport requires scrolling through the hero. Six full-resolution emulator captures are packaged under `app/build/reports/resonance/moosich-01g1-production.zip`.
- The first playing capture exposed a misleading Resume action. The hero now displays Now playing during playback and buffering, and Resume when paused. Manual playback and the updated label were verified on the running app.
- Physical-device performance, TalkBack traversal and vendor audio outputs remain unverified. The landscape viewport check covered layout and scrolling.

## Material checkpoint

- 01A–01D live under `core/theme/material/` relative to the Kotlin root below. New `MaterialVariant.kt` defines six sets of validated Frost defaults. `FrostResolver.kt` now shares one compositing and contrast path between direct Frost calls and `MaterialVariant.resolve(scheme, decision, backing, ambient)`. See [material values](DESIGN_SYSTEM.md) and [decisions](DECISIONS.md).
- The unchanged RenderEnvironment.decide policy requires opacity for unknown/unreliable backing, explicit requests and Battery Saver. Keep the actual backing separate from the ambient tint. Fallback retains intrinsic pigment except on a true-black theme. Both text roles target ≥4.5:1 on the predicted interior.
- `Frost.kt` adds an optional second rim color to ResolvedFrost. `ResonanceSurface.kt` draws one clipped fill, propagates primaryText and accepts optional static Prism edge colors. Matte skips the rim. Callers own insets and secondaryText. No app screen, playback, persistence or dependency changes.
- Test fixtures live in `app/src/test/kotlin/com/moosich/player/core/theme/material/`. Added `MaterialVariantTest.kt` and `MaterialGallery.kt`, extended `ResonanceSurfaceTest.kt`. Run its renderMaterialGalleries and renderFrostGallery methods through Android Studio with Gradle JDK 17. Add `--rerun-tasks` to the focused command if images are missing despite cached tasks.
- Inspected all eight 840 × 1920 native Robolectric PNGs under `app/build/reports/resonance/` — `materials.png`, `materials-dark.png`, `materials-light.png`, `materials-oled.png`, `materials-reliability.png`, `materials-components.png`, `frost-opacity.png`, `frost.png`. A one-time review archive `moosich-01d-galleries.zip` sits alongside them. Copy generated outputs before cleaning.

## Chromatic Resonance · palette foundation

- `core/ArtworkCache.kt` exposes opt-in worker-thread analysis per Cover and bitmap generation. `core/ArtworkColorProfile.kt` uses at most 4,096 deterministic, alpha-weighted samples and 512 bins. The existing loader, LRU identity and legacy player accent stay intact.
- `core/theme/ChromaticPalette.kt` resolves base, two ambient colors, optional material tint and accent candidate from the current skin and a lazy profile. Use the original scheme and separate backing reliability when passing the tint to MaterialVariant.resolve. No production screen subscriptions, renderer or persistence changes. See [design and limitations](DESIGN_SYSTEM.md) and [decisions](DECISIONS.md).
- Native Robolectric gallery inspected at `app/build/reports/resonance/chromatic-palettes.png` (1680 × 1856). Run `ResonanceSurfaceTest.renderChromaticPalettes` to regenerate. Eight synthetic covers show separate complementary candidates, softened neon and neutral grayscale. Frost retains Aurora's blue surface bias. All eight prior PNGs retained their hashes.

## Artwork cache reliability · 01E.2

- Previously the LRU stored successes and misses by media URI, artwork URI and size. A rescan never notified it. Bitmap generation only changed on mutation. Two decode permits limited concurrency but a late decode could still insert after eviction.
- LibraryRepositoryImpl keeps only the latest visible scan's revision map under the scan mutex. MediaStoreSource reads optional DATE_MODIFIED and API 30+ GENERATION_MODIFIED in its existing query. SafFolderSource retains the provider timestamp in milliseconds for comparison. Both include artwork URI. No change to Track, library persistence or playback snapshots.
- Startup, resume, permission, folder and debounced MediaStore scans compare additions, changes and removals. Each affected media URI evicts all decoded sizes and their profiles. Explicit artwork URI invalidation also targets shared art. **Refresh library** forces all entries to expire, including those without revision hints. Reloads are demand-driven. No provider queries during composition.
- A cache key still distinguishes media, art and size because thumbnails and embedded fallback depend on the track. A 240px preview remains provisional for larger requests. Decoding runs on IO outside the cache monitor with two permits. A per-key mutex serializes identical misses. Invalidation detaches old requests before a replacement can enter. Cache insertion checks identity and cancellation. Active views retain bitmap ownership without recycling.
- Compose observes a weakly registered watch per consumer. Changing source, revision or size replaces the state producer. Recheck revision before publishing image and legacy tint. Missing art clears tint. The widget uses its existing collectLatest and checks cancellation, refreshing on its next render. No new playback listener. Future asynchronous profile consumers must check revision again after analysis.
- Missing, revoked and temporary failures return an empty cover. A new request or refresh retries without polling. Automatic detection depends on a scan and visible revision changes. Equal or absent timestamps, vendor fallback projections, external album art changes and provider-side thumbnail caching can hide changes. Manual refresh bypasses MoosicH's cache only. No real-provider timing measurements.

## Environmental atmosphere · 01E.3

- `core/theme/Atmosphere.kt` resolves the existing palette and effective tier. `ResonanceBackground.kt` paints the solid base or cached radial lights with a directional fade. See [design and protection rules](DESIGN_SYSTEM.md) and [decisions](DECISIONS.md). No production caller, animation, new dependency or permission. Existing cache, palette, material defaults and playback remain unchanged.
- Test sources under `core/theme/` include AtmosphereTest and, in `material/`, AtmosphereGallery, SpecimenArtwork, AtmospherePlayer and extensions to ResonanceSurfaceTest. The player illustrations use fictional metadata and synthetic sleeves, without actions or playback. Verse supplies dark and amber, Paper supplies light, Obsidian supplies OLED. Balanced capabilities are injected for native visual comparison.
- Generated and inspected eight native PNGs in `app/build/reports/resonance/`. They are `atmospheres.png`, `atmosphere-materials.png` and `atmosphere-player-{dark,light,oled,amber,landscape,large-type}.png`. Verified `moosich-01e3-galleries.zip` in that directory contains only these eight. Build outputs are temporary.
- Softened an abrupt upper fade. Broadened the synthetic skies so the two sleeves produce distinct amber and violet fields. Added a subtle test-only outline when the Frost controls nearly merge with their backing. No clipping observed in the landscape or 340 dp narrow specimen at 140% type. OLED retains true black away from artwork. Later external review praised artwork, environmental coherence and responsiveness, and requested stronger controls and light-mode separation. Physical display evaluation remains open.

## Icon controls · 01F.1

- `core/theme/material/ResonanceIconButton.kt` implements separate action and toggle APIs. `IconButtonStyle.kt` owns four emphases, four size tokens and actual interior contrast. Read the [size table and usage contract](DESIGN_SYSTEM.md) and [decisions](DECISIONS.md). No production control replacement, persistence, playback, artwork math, material default, dependency or permission changes.
- In the corresponding JVM test directory, added IconButtonStyleTest, ResonanceIconButtonTest, IconButtonGalleryTest, IconButtonGallery and IconButtonPlayer. Shared the native host in ResonanceSurfaceTest and exposed the two existing test-only artwork and timeline functions in AtmospherePlayer. Added IconButtonDeviceTest to androidTest.
- Generated and inspected six native PNGs in `app/build/reports/resonance/` — `icon-button-styles.png`, `icon-button-materials.png`, `icon-button-states.png`, `icon-button-transport.png`, `player-controls-v1.png` and `player-controls-v1-light.png`. Verified `moosich-01f1-galleries.zip` contains just these files. Copy before cleaning.
- Play now leads the transport hierarchy with a 72 dp beveled face in the player studies. Refined the triangle offset, accent separation, low-contrast Glass boundaries and inset focus treatment after review. Crystal and Frost remain visually close on Paper. The states gallery injects real press and focus interactions into the production sources for simultaneous comparison. Actual touch cancellation and keyboard focus have separate tests. The fictional player and three transport arrangements remain test-only. External visual approval is pending.

## Labeled controls · 01F.2

- `core/theme/material/ResonanceButton.kt` adds a caller-controlled action with optional decorative vectors, busy state, logical placement and three minimum heights. `ControlFrame.kt`, `IconButtonStyle.kt` and `ResonanceIconButton.kt` share frame drawing, emphasis and material resolution. See the [API and layout contract](DESIGN_SYSTEM.md) and [decisions D23–D24](DECISIONS.md). Existing production screens, playback, skins, artwork analysis, material defaults, permissions and dependencies are unchanged.
- Added ResonanceButtonTest, ButtonGalleryTest, ButtonGallery and AlbumActions in the material JVM test directory. IconButtonGallery now accepts a sample for its material grid. Added ButtonDeviceTest in androidTest. Album artwork, titles, track list and callbacks are test-only. The gallery uses real Compose presses and focus interactions, a fixed test clock for progress and native Robolectric drawing.
- Review files in `app/build/reports/resonance/` are `button-family.png`, `button-states.png`, `button-materials.png`, `button-typography.png`, `album-actions-v1.png` and `album-actions-v1-light.png`. Regenerate with ButtonGalleryTest. Copy before cleaning the build directory.
- Checked typography at 100%, 140% and 200% in 260 dp columns. Native Paint reported no missing Tamil base letters for the fixtures. No visible missing glyph boxes, clipping, ellipses or icon overlap in Tamil, English or mixed text. The directional arrow mirrored in RTL. Separate tests cover 226 dp multiline controls with two icons and the 320 dp album at 200% with both actions stacked and scrollable.
- Play leads Shuffle in both album appearances. The same inset rings distinguish press and focus. Loading retains the label and disabled controls use muted ink. Crystal and Frost remain close on Paper. External aesthetic approval, TalkBack listening and physical display evaluation remain open. Constraining a parent below the target or text requirements can still hide content.

## Sliders · 01F.3

- `core/theme/material/ResonanceSlider.kt` provides Classic, Capsule, Segmented, Precision and Minimal styles. `SliderRange.kt` maps finite values and discrete stops. `SliderTrack.kt` uses shared geometry for pointer mapping and Canvas drawing, plus existing material and contrast resolution. Draw resources stay cached across value updates. Existing production sliders and playback continue through their original call sites.
- One adjustable semantics node carries range, steps, the disabled state and the caller's localized descriptions. Touch, keyboard, accessibility and RTL share the same mapping. Horizontal movement claims a drag after slop. Successful release finishes once, and cancellation after a drag starts lets the caller discard its preview.
- The test-only DemoScrub keeps Long timestamps for both incoming positions and the active preview. The temporary value shields the display from external updates until release or cancellation. Cancel reveals the latest incoming position, and release commits the preview once. The timeline derives both elapsed and remaining times from the displayed position.
- Run SliderGalleryTest to regenerate seven PNGs under `app/build/reports/resonance/` — `slider-family.png`, `slider-environments.png`, `slider-states.png`, `player-slider-comparison.png`, `player-slider-v1.png`, `player-slider-v1-light.png` and `slider-settings.png`. The gallery ZIP contains those seven PNGs. Copy the build artifacts before cleaning.
- Inspected zero and full endpoints, partial segmented fill, light and dark contrast, the captured drag and keyboard rings, and track placement in both player appearances. Capsule is the provisional player choice because its broad fill stays legible while the artwork leads. The monochrome scene keeps a cool inactive rail from its underlying material. Physical TalkBack, hardware GPU timing and contrast against arbitrary imagery remain unverified.

## Cards · 01F.4

- `core/theme/material/ResonanceCard.kt` adds Glass, Tonal, Opaque and Uncontained treatments. It resolves the visible backing and foregrounds through the existing material and color helpers, and draws through ResonanceSurface. `ResonanceMusicCards.kt` adds album, track and hero layouts. The [design contract](DESIGN_SYSTEM.md) covers geometry, opaque fallback and sizing. Main actions use native click and focus behavior. Favorite, More and Resume are independent controls. A passive hero progress display has no adjustable action.
- Artwork is injected and measured by the caller's slot. The layout handles crop, rounding, and a deterministic Album placeholder. Existing Artwork can supply decoded covers and retain cache ownership and invalidation. The cards themselves decode nothing and subscribe to no repository.
- Added CardGallery, CardGalleryTest, CardSpecimens, BrowsingArtwork and ResonanceCardTest in the material JVM tests, plus CardDeviceTest in androidTest. Playlist, artist, shortcut, Home and Library are fixtures. Higher-resolution interpretations of the existing ocean, botanical and amber covers are confined to those fixtures. Home has initial and scrolled views in both appearances, and an editorial variant. Library demonstrates six covers, independent actions and a static playing cue.
- Review `app/build/reports/resonance/` for `card-family.png`, `card-environments.png`, `card-accessibility.png`, `home-v1-dark.png`, `home-v1-light.png`, `home-v1-dark-scrolled.png`, `home-v1-light-scrolled.png`, `home-v1-editorial.png` and `library-v1.png`. CardGalleryTest regenerates these outputs. Copy the ZIP before cleaning.
- Inspected Tamil and mixed text at 140% and 200% including RTL and missing artwork. Very long metadata ellipsizes visually. Tests preserve its full semantic text. Hardware TalkBack announcements and large-library profiling remain open.

## Dock · 01F.5

- `core/theme/material/ResonanceDock.kt` provides a passive material slot, measured bottom layout and native selectable navigation. `ResonanceMiniPlayer.kt` provides playback presentation, independent expansion and playback actions, artwork injection and read-only progress from caller-supplied Long timestamps. The [design contract](DESIGN_SYSTEM.md) explains loading, wrapping, semantics, and window inset ownership. The live app continues through its existing AppNavHost and MiniPlayer.
- Added DockSpecimens, DockGalleryTest and ResonanceDockTest in the material JVM tests and DockDeviceTest in androidTest. The CardSpecimens fixtures now accept configurable bottom padding. The current artwork-slot renderer is reused. There are no new playback listeners, artwork requests, or navigation state owners.
- Unified Dock is the provisional choice. One surface keeps the transport and navigation in a clear hierarchy while preserving Next. Twin Float gives the two functions independent shape and spacing at a greater footprint. Compact Island uses less width and removes the optional Next shortcut from the study.
- Gallery files in `app/build/reports/resonance/` are `dock-comparison.png`, `home-unified-dock.png`, `home-twin-dock.png`, `home-island-dock.png`, `dock-home-light.png`, `dock-home-oled.png`, `dock-playback-states.png`, `dock-accessibility.png` and `library-dock-v1.png`. DockGalleryTest regenerates them. Copy the ZIP before cleaning.
- Inspected light Pearl separation, black preservation in OLED Obsidian, track visibility, and selection in all three studies. Very long captions ellipsize at large type and retain their full semantic text. Native glyph checks covered the Tamil fixture. Actual TalkBack announcements, hardware GPU costs, IME behavior and physical one-handed use remain open.

## Sheets · 01F.6

- `core/theme/material/ResonanceSheet.kt` provides Compact, Expandable and Expanded modal presentations through the pinned Material 3 sheet. The shared content supplies one ResonanceSurface, a pane title, close control, optional header, bounded body and footer. Callers own visibility and draft state. The [design contract](DESIGN_SYSTEM.md) describes dismissal, the native partial anchor, opaque fallback and inset ownership.
- Added SheetSpecimens, SheetGalleryTest and ResonanceSheetTest in the material JVM tests and SheetDeviceTest in androidTest. IconButtonPlayer accepts an artwork slot for the test-owned Studio draft. The fixtures use local music data, a filterable fictional playlist list, and artwork size and corner radius controls. The production activity, existing dialogs and playback use their original paths.
- `app/build/reports/resonance/` contains `sheet-track-actions.png`, `sheet-playlist.png`, `sheet-studio.png`, `sheet-environments.png` and `sheet-accessibility.png`. These are native stills of the same production content in an in-process gallery host. SheetDeviceTest exercises the actual native window. Copy the ZIP before cleaning.
- Inspected the contextual artwork, light and OLED treatments and the footer at 140% and 200% in Tamil/mixed RTL. Long actions wrap. The static Studio image shows a modal editing specimen. Direct interaction with a background preview requires a future non-modal host.
- Runtime verification covers API 34 Back, scrim, drag, nested scrolling, IME and independent controls. The pinned Back handler may begin native movement during a veto before the sheet re-anchors. Physical TalkBack, additional navigation modes and API levels, narrow landscape with IME, and app-specific reduced-motion override remain unverified. Native motion follows the system animator scale.


## Verified stack

Single `:app` module, version 0.2.0 (2). SDK min/target/compile 23/34/34. Gradle 8.2, AGP 8.2.0, JDK 17 for Gradle, JVM target 1.8. Kotlin and serialization plugin 1.9.23, JSON 1.6.3. Compose compiler 1.5.13, BOM 2024.06.00 (UI, runtime and animation 1.6.8, Material 3 1.2.1). Media3 1.2.1, Lifecycle 2.7.0, Activity Compose 1.8.2, Core KTX 1.13.0, DataStore 1.1.1. Check `build.gradle.kts`, `app/build.gradle.kts` and `gradle/libs.versions.toml` for changes.

## Code map

Paths below start at [app/src/main/kotlin/com/moosich/player/](../app/src/main/kotlin/com/moosich/player/).

| Area | Ownership and existing behavior |
|---|---|
| Shell | `MoosicHApplication.kt` wires lazy dependencies. `MainActivity.kt` owns `app/AppViewModel.kt`. `app/AppNavHost.kt` manages a saveable destination stack, lifecycle-aware flows, theme and reduced motion. |
| Playback | `playback/service/AudioService.kt` owns ExoPlayer, MediaSession and live timeline. `playback/app/PlaybackRepositoryImpl.kt` exposes controller snapshots via `repository/PlaybackRepository.kt`. `playback/audio/AudioRuntime.kt` uses audio_v1 and queue_v1 for preferences and restoration. |
| Browsing | `repository/LibraryRepositoryImpl.kt` scans MediaStore and SAF into memory, persists options and ratings in library_v1. `feature/library/LibraryViewModel.kt` derives search and collections. Home sections, sorting and grids already exist. |
| Collections | `repository/PlaylistRepositoryImpl.kt` and `data/library/CollectionDatabase.kt` use SQLite collections.db for playlists, favorites and history. M3U import and M3U8 export exist. `data/backup/BackupManager.kt` merges or replaces metadata. |
| Listening | `feature/player/PlayerScreen.kt`, `MiniPlayer.kt` and `Transport.kt` share playback. Queue editing, EQ, ReplayGain, sleep timer, PCM visualization, widget and local/embedded lyrics exist. See `core/Spectrum.kt` and `repository/LyricsRepository.kt`. |
| Appearance | `core/ArtworkCache.kt` samples covers and accents with a heap-bounded LRU. `core/CoverTransition.kt` animates artwork. See [skin architecture](SKIN_ARCHITECTURE.md) for 15 presets, nine layouts, editor and automation. |

## Previous verification · 01E.1

From the repository root with `export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64` and JDK 17:

```bash
./gradlew :app:testDebugUnitTest --tests '*ArtworkColorProfileTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*ArtworkColorProfileTest' --tests '*ArtworkCoverTest' --tests '*ChromaticPaletteTest' --tests '*PlayerPaletteTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*ResonanceSurfaceTest' --tests '*MaterialVariantTest' --tests '*FrostTest' --tests '*RenderingPolicyTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest :app:assembleDebug --max-workers=2 --console=plain
```

- Initial analysis tests passed (6). Final focused runs passed 19 analysis, cache and palette tests (87 s) and 33 material, policy and gallery tests (12 s). The preset matrix exercises all six materials across 15 skins.
- Full debug build and unit suite succeeded in 32 s. XML confirmed 165 tests in 27 suites, up 18 from 147, zero errors, failures or skips. Focused counts overlap the full run. APK 19,599,807 bytes (18.69 MiB), new profile and palette classes confirmed in DEX.
- No instrumentation or lint rerun for this isolated foundation. Device performance, real cover diversity and source invalidation beyond an existing bitmap generation remain unverified. No new async owner.

## Previous verification · 01E.2

JDK 17, same JAVA_HOME as above. From repository root:

```bash
./gradlew :app:compileDebugKotlin --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*ArtworkCacheTest' --tests '*ArtworkCoverTest' --tests '*ArtworkColorProfileTest' --tests '*ChromaticPaletteTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest --max-workers=2 --console=plain
```

- Compile succeeded in 64 s. Focused suite passed 25 tests in 44 s and again in 98 s after tightening the final revision check and test timeout assertion.
- Full JVM and Robolectric suite plus both debug APKs succeeded in 28 s. XML totals were 173 passes in 28 suites, up 8 from 165. Zero skipped, failed or errored. Focused results overlap. APK 19,599,807 bytes (18.69 MiB). DEX contains ArtworkRevision and the cache watch and flight classes. Chromatic palette gallery SHA-256 unchanged.
- ArtworkCacheTest uses native synthetic bitmaps and gated decoders. Verified blue-to-amber replacement, fixed and locked roles, explicit refresh, removal, failed access and recovery, concurrent reuse, eviction, unrelated late completion, rapid invalidation and cancellation. These tests simulate provider changes.
- Fresh temporary Pixel 5 AVD MoosicH01E2, Android 14 API 34. avdmanager reported missing devices.xml but created a bootable profile. Verified AVD name, SDK, boot completion and empty package list before both installs. NavigationTest, PlaybackSessionTest and StudioPreviewTest all passed in 33.074 s. Shut down the disposable emulator. No physical device used. Lint was outside this check.

```bash
adb -s emulator-5580 emu avd name
adb -s emulator-5580 shell getprop ro.build.version.sdk
adb -s emulator-5580 shell getprop sys.boot_completed
adb -s emulator-5580 shell pm list packages com.moosich.player
adb -s emulator-5580 install -t app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5580 install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5580 shell am instrument -w com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5580 emu kill
```

## Previous verification · 01E.3

JDK 17.0.21.1 from the repository root with JAVA_HOME as above.

```bash
./gradlew :app:testDebugUnitTest --tests '*AtmosphereTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*ResonanceSurfaceTest.*tmosphere*' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*AtmosphereTest' --tests '*ChromaticPaletteTest' --tests '*MaterialVariantTest' --tests '*FrostTest' --tests '*RenderingPolicyTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest :app:assembleDebug --max-workers=2 --console=plain
```

- Pure atmosphere tests passed (6, 85 s). Native tests passed first with three checks in 31 s, then six in 86 s with the player specimens and six in 43 s after visual refinements. Verified representative light pixels after resizing and orientation changes, every pixel of the test backing region, translucent compositing, Battery Saver fill and OLED black.
- Combined policy, palette, atmosphere and material tests passed (39, 3 s). The complete JVM and Robolectric run plus debug assembly succeeded in 37 s. XML confirmed 185 passing tests in 29 suites, up 12 from 173, zero skipped, failed or errored. Counts overlap. Debug APK 19,599,807 bytes (18.69 MiB). Full-suite output matched the eight inspected PNGs and all nine previous gallery hashes.
- No instrumentation rerun because no production screen calls this renderer. Lint was outside the requested regression run. Physical GPU cost, display banding and behavior with real cover collections remain unmeasured. Automated acceptance does not grant visual approval.

## Previous verification · 01F.1

JDK 17.0.21.1, repository root with JAVA_HOME as above.

```bash
./gradlew :app:compileDebugKotlin --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*IconButtonStyleTest' --tests '*ResonanceIconButtonTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*IconButtonStyleTest' --tests '*ResonanceIconButtonTest' --tests '*IconButtonGalleryTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*IconButtonGalleryTest' :app:assembleDebugAndroidTest --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*IconButtonStyleTest' --tests '*ResonanceIconButtonTest' --tests '*IconButtonGalleryTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest --tests '*ResonanceSurfaceTest' --tests '*MaterialVariantTest' --tests '*FrostTest' --tests '*RenderingPolicyTest' --tests '*AtmosphereTest' --max-workers=2 --console=plain
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest --max-workers=2 --console=plain
```

- Compile passed in 56 s. The first focused run had eight passes and one focus assertion failure in touch mode. Switching the test host to keyboard mode initially required adding the Compose experimental API opt-in. The corrected tests with the first three galleries passed (12 in 44 s). Five gallery tests and instrumentation APK assembly then passed in 49 s.
- Final component run passed 15 tests in 88 s including five gallery tests. Renderer, material, atmosphere and policy checks passed 45 in 15 s. Full unit and Robolectric suite plus both APK tasks passed in 36 s. XML confirmed 200 passes in 32 suites, up 15 from 185, zero skipped, failures or errors. Focused counts overlap the full suite. Debug APK 19,609,402 bytes (18.70 MiB). All 17 previous PNG hashes stayed unchanged and all six new files matched the inspected versions.
- Lint was outside this verification run. No physical-device GPU profiling, TalkBack listening test or animation assessment. Hard constraints below the target size remain a caller limitation.
- Created fresh temporary Pixel 5 profile MoosicH01F1 using Android 14 API 34. Confirmed the AVD name, SDK, boot completion and empty package list before installing only to this emulator. Both installs succeeded. AndroidJUnitRunner passed IconButtonDeviceTest, NavigationTest, PlaybackSessionTest and StudioPreviewTest in 33.504 s. The disposable emulator was shut down. No physical device used.

```bash
adb -s emulator-5580 emu avd name
adb -s emulator-5580 shell getprop ro.build.version.sdk
adb -s emulator-5580 shell getprop sys.boot_completed
adb -s emulator-5580 shell pm list packages com.moosich.player
adb -s emulator-5580 install -t app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5580 install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5580 shell am instrument -w com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5580 emu kill
```

## Previous verification · 01F.2

Used the repository wrapper with `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64` (17.0.21.1) and `--max-workers=2 --console=plain`.

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '*ResonanceButtonTest' --tests '*IconButton*Test' --tests '*ResonanceIconButtonTest' --tests '*MaterialVariantTest' --tests '*ResonanceSurfaceTest' --tests '*RenderingPolicyTest' --tests '*FrostTest' --tests '*ButtonGalleryTest' :app:assembleDebugAndroidTest
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
./gradlew :app:lintDebug
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- The first focused run had 61 passes and one progress animation assertion failure. Freeze the test clock before composition starts infinite transitions. After that correction 66 tests including four comparison renders passed. The album test initially lacked the DpRect width extension import. After adding it, 68 focused tests and test APK assembly passed in 52 s.
- Inspection revealed a horizontal seam above the album title. A square artwork region now makes the existing fade vertical. Regenerated and inspected both appearances. All 23 previous gallery PNGs retained their hashes. Verified the six requested PNGs are the only entries in `moosich-01f2-galleries.zip`.
- The full suite and debug APK tasks passed in 59 s. XML confirmed 214 passes in 34 suites, up 14 from 200, with zero failures, errors or skips. Focused results overlap this count. Debug APK 19,619,443 bytes (18.71 MiB).
- Lint first reported 17 warnings including a private Modifier parameter named target in IconControl. Renamed that parameter to modifier. The final combined run passed in 2 min 28 s with the same test counts, APK size and all 29 PNG hashes unchanged. Lint returned to the Goal 00B baseline of 0 errors and 16 warnings (10 GradleDependency, 3 UnusedAttribute, 1 OldTargetApi, 1 DataExtractionRules, 1 ObsoleteLintCustomCheck). The incompatible Compose Runtime registry still skips some checks.
- Created a temporary Pixel 5 AVD MoosicH01F2. The image lacked devices.xml, but the profile was created and booted. Paused emulator work during the final Gradle run. Verified AVD identity, Android 14 API 34, completed boot and no installed MoosicH packages. Used the serial-specific adb commands listed for 01F.1 above on emulator-5580. Both installs succeeded. AndroidJUnitRunner passed ButtonDeviceTest, IconButtonDeviceTest, NavigationTest, PlaybackSessionTest and StudioPreviewTest in 45.298 s. The new test verifies a Tamil action, loading suppression and restoration. Shut down the emulator. No physical device or personal data used.
- 219 tests passed across the final JVM and emulator runs. No release, publishing, physical hardware profiling or production control replacement. Goal 01F.3 remains unstarted.

## Previous verification · 01F.3

Used JDK 17 and the existing Gradle wrapper with `--max-workers=2 --console=plain`.

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '*SliderRangeTest' --tests '*ResonanceSliderTest'
./gradlew :app:testDebugUnitTest --tests '*Slider*Test' --tests '*IconButton*Test' --tests '*ResonanceButtonTest' --tests '*MaterialVariantTest' --tests '*RenderingPolicyTest' --tests '*ResonanceSurfaceTest'
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- The first two focused runs each exposed one segmented drawing failure. On a minimum-only constraint, Spacer measured the drawn content at zero height even though the semantics bounds met the touch target. Box preserves the measured height for the draw modifier. The corrected run passed 71 tests in 2 min 9 s, including both players and all other galleries. Those counts overlap the full suite.
- The combined Gradle run passed in 1 min 56 s. Test XML recorded 232 passes in 37 suites, up from 214, with zero failures, errors or skips. Both debug APKs assembled. The app APK is 19,641,012 bytes (18.73 MiB). Lint analysis ran and reused the unchanged report with 0 errors and 16 warnings, including the existing incompatible Compose Runtime lint registry.
- All 29 prior gallery PNGs retained their hashes. The seven inspected 01F.3 PNGs match the final regenerated outputs and ZIP contents. All artwork and music metadata in those images come from local, fictional fixtures.
- Booted a fresh Pixel 5 AVD named MoosicH01F3 on emulator-5580. Verified Android 14 API 34, boot completion and an empty MoosicH package list. Installed both debug APKs with serial-specific adb and ran AndroidJUnitRunner. All six tests passed in 86.789 s, including SliderDeviceTest for tap, drag cancellation and a stepped accessibility action. Shut down the disposable emulator. No physical device used.
- Final total is 238 passing tests. Goal 01F.4 remains unstarted.

## Previous verification · 01F.4

Used the repository wrapper with JDK 17 and `--max-workers=2 --console=plain`.

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '*ResonanceCardTest'
./gradlew :app:testDebugUnitTest --tests '*Card*Test' --tests '*IconButton*Test' --tests '*ResonanceButtonTest' --tests '*ResonanceSliderTest' --tests '*ResonanceSurfaceTest'
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- The first compile found a missing graphics extension import. With that fixed, all six initial focused card tests passed in 1 min 49 s. The first gallery run had 55 passes and 2 assertion failures. The family fixture exceeded its viewport and the Library assertion matched both an album and a track. Expanded the family and accessibility canvases, scoped the Library check, anchored the Home header during scrolling and refined the gallery artwork.
- The corrected focused run passed 57 tests in 2 min 3 s. Reframed both scrolled Home renders to begin at Recently played and inspected all nine final images. The initial views retain the full hero, recent albums and shortcuts. The light result uses a warm opaque surface behind the hero metadata and a quiet tonal treatment for utility actions. The Library highlights only the playing row.
- The combined Gradle run passed in 1 min 42 s. XML recorded 245 passes in 39 suites, up 13 from 232, with zero failures, errors or skips. Both debug APKs assembled. The app APK is 19,670,179 bytes (18.76 MiB). Lint analysis reused the report with 0 errors and 16 warnings, including the incompatible Compose Runtime lint registry. Verified all 36 previous gallery hashes and the nine-file archive.
- Booted a fresh Pixel 5 AVD named MoosicH01F4 on emulator-5580. Verified Android 14 API 34, completed boot and an empty MoosicH package list before serial-specific installs. Both APKs installed and AndroidJUnitRunner passed all seven tests in 44.949 s. CardDeviceTest verified a child overflow touch and a separate semantic row click. Shut down the disposable emulator. No physical device used.
- Final total is 252 passing tests. Goal 01F.5 remains unstarted.

## Previous verification · 01F.5

Used the repository wrapper with JDK 17 and `--max-workers=2 --console=plain`.

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '*ResonanceDockTest'
./gradlew :app:testDebugUnitTest --tests '*Dock*Test' --tests '*IconButton*Test' --tests '*ResonanceSliderTest' --tests '*ResonanceCardTest' --tests '*ResonanceSurfaceTest'
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- Initial compile passed in 1 min 20 s. The first focused dock run passed eight tests in 1 min 56 s. The first gallery and control run passed 58 tests in 20 s. Inspection showed the accessibility gallery's two larger scales ran out of vertical room even though the initial checks passed. Enlarged the native canvas and verified all twelve tabs are visible across the three scale panels. Added a wide landscape test and clipped the Home content viewport above the measured dock band. Library keeps the scroll-under layout with measured end padding.
- The corrected focused run passed 59 tests in 1 min. It included portrait and 200% landscape bounds, separately owned actions, progress, and measured scrolling clearance. Re-inspected the revised accessibility and Home galleries. The archive contains only the nine new PNGs. All 45 prior gallery hashes match.
- The full Gradle run passed in 1 min 16 s. Test XML reported 260 passes in 41 suites, up 15 from 245, with zero failures, errors or skips. Both debug APKs assembled. The app APK is 19,697,239 bytes (18.78 MiB). Lint analysis reused the report with 0 errors and 16 prior warnings, including the existing incompatible Compose Runtime lint registry.
- Booted a fresh Pixel 5 AVD named MoosicH01F5 at emulator-5580. Verified the name, Android 14 API 34, completed boot and an empty MoosicH package list before both serial-specific installs. AndroidJUnitRunner passed all eight tests in 49.998 s. DockDeviceTest verified independent playback, expansion and tab actions with disabled Next. Shut down the disposable emulator. No physical device used.
- Final total is 268 passing tests. Goal 01F.6 remains unstarted.

## Last verification · 01F.6

Used the repository wrapper with JDK 17 and `--max-workers=2 --console=plain`. Inspecting cached Gradle artifacts confirmed Compose UI 1.6.8 and Material 3 1.2.1.

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '*ResonanceSheetTest'
./gradlew :app:testDebugUnitTest --tests '*Sheet*Test' --tests '*ResonanceSliderTest' --tests '*ResonanceButtonTest' --tests '*ResonanceDockTest' --tests '*ResonanceSurfaceTest' :app:assembleDebug :app:assembleDebugAndroidTest
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- The first compile identified two required constructor arguments for the pinned `ModalBottomSheetProperties`. The initial content run passed three tests and failed the inset test because its fixture aligned at the top. Supplied the pinned arguments and aligned the fixture at the bottom. The focused gallery and component run passed 47 tests in 2 min 4 s and assembled both APKs.
- Initial native inspection confirmed the wrapped typography and prompted a warmer palette-derived Create action and the forced opaque black OLED swatch. Re-generated the five stills with the final fixture values. The previous artwork slot defaults remain intact.
- On a fresh Pixel 5 AVD named MoosicH01F6, verified Android 14 API 34, boot completion and an empty MoosicH package list before serial-specific installs. Enabled the emulator's software keyboard for hardware keyboard profiles. AndroidJUnitRunner passed all three focused tests in 17.148 s and all 11 tests in the full device suite in 63.539 s. The full count includes the focused tests. Closed the disposable emulator after verifying its identity.
- The final combined Gradle run passed in 2 min 12 s. XML recorded 269 passes in 43 suites, up nine from 260, with zero failures, errors or skips. Both debug APKs assembled. App APK size is 19,718,268 bytes (18.80 MiB). Lint reported zero errors and the same 16 warnings, including the incompatible Compose Runtime lint registry. Verified all 54 prior gallery hashes and all five PNGs in the new archive.
- Final total is 280 passing tests across the full JVM and emulator runs. Goal 01F.7 remains unstarted.
