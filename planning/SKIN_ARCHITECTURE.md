# Skin architecture

## Verified in 0.2.0

Paths are relative to the [Kotlin root](../app/src/main/kotlin/com/moosich/player/).

- `model/SkinConfig.kt` defines visual values and enum-based layouts. `repository/SkinPresets.kt` supplies 15 presets across nine layouts. `core/theme/MoosicHTheme.kt` provides LocalSkin, colors, typography and shapes. `core/theme/PlayerPalette.kt` handles artwork blending, locks and contrast.
- `repository/SkinRepositoryImpl.kt` stores custom configurations, manual active ID, separate local font grants, reduced motion and switching rules in skin_studio_v1 DataStore. Automatic selection can override manual choice. Obsidian is the fallback.
- `feature/skins/SkinsUiState.kt` uses immutable copies and 32-entry history with gesture grouping. `SkinsViewModel.kt` manages drafts, duplication, import and export. Save currently persists then attempts activation. `StudioPreview.kt` and `app/AppNavHost.kt` support player, mini-player and queue previews. Comparison, resets and section mixing exist. Process-death draft recovery is unverified.
- `repository/SkinPackage.kt` encodes persisted custom skins and portable data. The repository validates by decoding before saving. `data/backup/BackupManager.kt` also depends on this codec. A model field alone does not establish persistence.
- A .mooskin ZIP contains only manifest.json and skin.json. Input is bounded at 64 KiB and each expanded entry at 8 KiB. Flat JSON fields are allowlisted by version. Validation covers names, IDs, colors, legibility, enums and numeric ranges. Import preview assigns a fresh UUID.
- Readers support v1 and v2. Default export writes v2. Legacy export maps Spindle to Hardware, Verse to Immersive and Setlist to Compact. `repository/SkinFont.kt` checks local TTF/OTF files up to 4 MiB. Font grants remain on the device.

## Contracts for future work

1. Preserve v1 skins, v1/v2 packages, stored configurations and backups. Use immutable built-ins and edit copies. Keep portable models versioned, declarative and validated on import and export. Reject executable contents. Never include local permissions or private paths.
2. Separate portable styles, device preferences and live session state. Assign fresh local IDs on package import. Keep backup identity and merge handling distinct.
3. Keep drafts immutable, recoverable and isolated from the active skin. Bound undo and redo. Coalesce each continuous slider gesture into one undo step. Preview real player components without mutating playback. Separate Save from Apply.
4. Skin DNA copies resolved layout, palette, typography, materials, artwork, controls and motion independently. Source edits or deletion must not change a saved mix.
5. Bound layout regions. Always retain accessible transport and seeking. Validate reading order, touch targets and overlap. Reflow or use a safe layout when space or font scale makes a configuration unusable.

## Open migration decisions

- Which additions can remain derived and which require a new version? Decide whether a v3 codec is necessary before changing the strict field allowlist.
- How should legacy exports approximate new materials and layouts? Define losses, defaults, size bounds and backup compatibility tests before writing new data.
- Where should recovery drafts live, when should they expire and how should stale drafts be reconciled with saved edits?

No schema migration is authorized by this document.
