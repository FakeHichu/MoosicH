# MoosicH engineering rules

## Start here

1. Read [current state](planning/CURRENT_STATE.md) before work. Check Git status and preserve existing edits.
2. Locate the requested increment in the [roadmap](planning/MASTER_ROADMAP.md). Read only relevant specifications and [quality gates](planning/ACCEPTANCE_CRITERIA.md).
3. Inspect the actual source and tests for the affected behavior. Treat proposals as future direction. Resolve discrepancies against the checkout and record any correction.

## Protect the product

- Keep the native Kotlin and Jetpack Compose app offline-first. No internet permissions, analytics, accounts, remote services, executable skin scripts or external rendering engines.
- Maintain a single Media3 playback session. Route controls through the existing playback repository. Preserve libraries, playlists, queues, preferences and skins, including legacy data.
- Never erase personal app data. Use a disposable emulator or explicitly authorized test device. Verify the target before installing. Avoid connected tasks that could reach another device.
- Obtain explicit approval before commits, pushes, signing or publishing.

## Work in small increments

- Implement one bounded, reversible change at a time. Reuse existing components and repositories. Preserve backward compatibility. Avoid unrelated refactoring and unnecessary dependency changes.
- Run targeted tests after meaningful changes and appropriate regression checks before closing a goal. See the [test baseline](planning/TEST_BASELINE.md). Report skipped checks and reasons. Diagnose failures before retrying. Do not repeat unchanged failing commands.
- Avoid broad rescans, repeated analysis and full source dumps. Keep summaries concise. Do not implement future goals prematurely.
- Stop at stable checkpoints. Update [current state](planning/CURRENT_STATE.md) at each checkpoint with verified results, outstanding work and the next bounded task. Update roadmap status and the decision log when applicable.
