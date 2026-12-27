# MoosicH

**Android 0.2.0** · [Verification and device coverage](VERIFICATION.md)

An offline Android music player with six customizable player layouts. The first launch offers Android audio access or a folder picker. The library comes from the device. No account or network connection is needed for playback.

## Listening

- Browse songs, albums, artists, genres and folders. Search locally, sort in either direction, hide folders or add a Storage Access Framework source.
- Select a track to play the current selection. The song menu offers favourites, play next, add to queue and add to playlist. The mini-player reopens Now Playing.
- Now Playing includes seeking, shuffle, repeat, speed, stop after track, ratings, a queue editor, lyrics, audio controls and a visualizer. Queue order is the Media3 timeline order. Shuffle changes traversal.
- Create and reorder playlists, import M3U files, export M3U8 files or save the queue. Playlist membership uses unique content URIs. Recently played and most played count listens after at least five seconds and 80% progress.
- Attach a local LRC or text file in Lyrics. Basic ID3v2.3/2.4 USLT frames are also supported. A chosen text file is copied to private app storage. Choose **Use embedded** to clear that copy.
- Audio includes a sleep timer with optional fade, ReplayGain where tags are available, EQ presets, custom curves and device-dependent effects. The visualizer uses decoded PCM during playback. It requires no microphone permission.

## Skin Studio

| Skin | Player design |
| --- | --- |
| Obsidian | Black canvas, spacious cover and restrained controls |
| Neon Wave | Compact display, digital clock, segmented seek bar and upcoming tracks |
| Aurora | Wide artwork, atmospheric backdrop and overlaid track text |
| Retro Deck | Round artwork, speed dial, frequency meters and needle display |
| Paper | Warm, asymmetric layout with serif type and a queue counter |
| Cyber | Circular spectrum, neon accents and a compact artwork strip |

Pick **Edit** to preview changes to the layout, palette, typography, controls, motion, spacing and artwork. Editing a built-in creates a separate skin. Use the options menu to duplicate, export or delete a custom skin. Changing its name in the editor renames it. Import opens a preview with a fresh identifier.

A version 1 `.mooskin` is a ZIP containing only `manifest.json` and `skin.json`. The archive is limited to 64 KiB and each expanded file to 8 KiB. Local TTF and OTF font grants stay on the device. Export uses the chosen system font fallback. Packages with arbitrary assets or scripts are rejected.

## Local storage

Settings can save a metadata ZIP including playlists, favourites, ratings, the last 1,000 plays, portable custom skins, active skin and sort preferences. Merge keeps existing entries. Replace is destructive and requires explicit selection. Keep the original backup until the result has been checked. Audio, attached lyrics, font files, EQ settings and folder permissions are outside the backup. Content URIs can change after moving files or changing devices.

## Build and test

Use JDK 17, Android SDK 34 and the included Gradle wrapper. Set `ANDROID_HOME` or configure `sdk.dir` in an untracked `local.properties`. The first build downloads dependencies and Robolectric's Android runtime.

```sh
./gradlew clean
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --rerun-tasks
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
./gradlew :app:assembleRelease
adb devices -l
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

Replace `SERIAL` with the device identifier from ADB. The debug APK supports in-place updates when the installed build uses the same signing key.

Run the Android tests on an isolated emulator with a clean install. The session test changes the playback queue. Gradle's connected test task can uninstall the app after testing, so disconnect personal devices first.

```sh
./gradlew :app:connectedDebugAndroidTest
```

The package is `com.moosich.player`, with min SDK 23 and compile/target SDK 34. The release build is unsigned. No signing key is included. See [verification](VERIFICATION.md) for the tested scope and device limitations.

## Architecture

The single `:app` module uses Kotlin, Compose Material 3, ViewModels, Flow and manual dependency wiring. Sources live under `app/src/main/kotlin/com/moosich/player`. `MoosicHApplication` provides shared repositories and caches. `AppNavHost` coordinates the five tabs, player and secondary destinations. `AudioService` owns the only ExoPlayer and publishes a Media3 1.2.1 MediaSession. UI and widget commands travel through a MediaController. A bounded bitmap cache handles local covers.

MediaStore and user-selected document trees supply tracks. SQLite schema 1 stores ordered playlists, favourites and listening history. Preferences DataStore stores settings, ratings, queue checkpoints and skins. Upgrades to the collection schema require an explicit migration.

The original planning documents describe possible implementations. [Decision D-025](DECISIONS.md#d-025--android-completion-mission) records integration choices for this checkout.
