# Permanent quality gates

Apply relevant checks after each increment. Before closing a goal, record the build, test counts, lint changes, device/API, evidence and unverified items against the [baseline](TEST_BASELINE.md). Explain failures and skipped checks. Do not claim untested behavior passed.

| Area | Required evidence |
|---|---|
| Playback | During appearance, preview and layout changes verify one Media3 session, no audible interruption, consistent position and correct mini-player, queue and full-player state. Exercise seek, repeat, shuffle and reorder. Confirm the live timeline remains authoritative. |
| UI | Check readable text, accessible labels, focus order and [contrast and target sizes](DESIGN_SYSTEM.md). Exercise large fonts, narrow and wide layouts, rotation, reduced motion, empty library/search, missing artwork and missing lyrics. Ensure essential actions remain reachable. |
| Customization | Verify isolated drafts, cancel, undo/redo, slider grouping, resets and persistence after reopening. Test legacy fixtures, import/export round trips, rejected malformed input and backup restore using disposable data. Confirm rejected input leaves saved skins intact. Test recovery and separate Save/Apply when introduced. |
| Performance | Check for repeated bitmap decoding and unnecessary recomposition on progress ticks. Verify invisible animations suspend and rendering adapts safely. For affected flows record actual frame timing, memory and device conditions where measurable. Mark missing measurements explicitly. |
| Privacy | Exercise offline operation. Check manifest and new dependencies for internet access, analytics or remote services. Inspect exports and logs for private paths or grants. Preserve personal files and data. Never use destructive restore on personal data. |

Run focused JVM tests first, then relevant build, regression, lint and safe device checks. Treat new failures, data loss, privacy violations or playback interruption as blockers. Keep outstanding risks visible in [current state](CURRENT_STATE.md).
