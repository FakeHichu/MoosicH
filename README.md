# MoosicH

**Android** · Local music, custom skins and synchronized lyrics

An offline Android music player with 15 built-in skins across nine customizable player layouts. The first launch offers Android audio access or a folder picker. The library comes from the device. No account or network connection is needed for playback.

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
| Spindle | Rotating record with a draggable rim and standard seek bar |
| Verse | Synchronized lines, tap-to-seek and a shortcut to attach lyrics |
| Setlist | Upcoming tracks and queue reordering within the player |

Volume 01 adds **Velvet Hour**, **Blueprint**, **Pistachio**, **AM Gold**, **Ultraviolet** and **Porcelain** to the original six designs.

Pick **Edit** to preview changes to the layout, palette, typography, controls, motion, spacing and artwork. Editing a built-in creates a separate skin. Use the options menu to duplicate, export or delete a custom skin. Changing its name in the editor renames it. Import opens a preview with a fresh identifier.

Queue a song to see it in **Preview & compare**. Switch between the player, mini-player and queue. Use **Mix from…** to borrow one section from a saved or built-in skin. Lock individual colours before mixing. Undo, redo and section resets work on your draft.

Use Home to rearrange or hide sections. Albums, artists, genres and folders remember their own grid or list choice. **Settings → Automatic skins** can switch at 07:00 and 19:00 local time. Connected headphones take priority and some Bluetooth speakers also count. Applying a skin manually pauses these rules until you enable them again.

The app reads both package versions and exports v2 by default. **Export v1 copy** maps Spindle to Hardware, Verse to Immersive and Setlist to Compact. Older players use the classic controls and typography. A `.mooskin` is a ZIP containing only `manifest.json` and `skin.json`. The archive is limited to 64 KiB and each expanded file to 8 KiB. Local TTF and OTF font grants stay on the device. Export uses the chosen system font fallback. Packages with arbitrary assets or scripts are rejected.

## Local storage

Settings can save a metadata ZIP including playlists, favourites, ratings, the last 1,000 plays, portable custom skins, active skin and sort preferences. Merge keeps existing entries. Replace is destructive and requires explicit selection. Keep the original backup until the result has been checked. Audio, attached lyrics, font files, EQ settings and folder permissions are outside the backup. Content URIs can change after moving files or changing devices.
