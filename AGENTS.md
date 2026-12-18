# MoosicH — Agent Rules

> Source of truth: `PROJECT_SPEC.md`. Read it before making any changes.
> These rules apply to every Kiro and OpenCode agent working on this project.

---

## 1. Before you write any code

1. Read `PROJECT_SPEC.md` in full.
2. Read `ARCHITECTURE.md` for the dependency map, package layout and shared interfaces.
3. Read `TASKS.md` and confirm your task ID, ownership list and acceptance criteria.
4. Read `DECISIONS.md` and check whether a decision already covers what you are about to do.
5. Inspect the existing files you will touch and report what you find before changing anything.

If any contract, interface or model you need is missing or ambiguous, **stop and report** to the integrator. Do not invent a competing contract to unblock yourself.

---

## 2. What you must not do

| Prohibited action | Why |
|---|---|
| Edit a file outside your ownership list | Causes merge conflicts and breaks other workstreams |
| Edit Gradle files, `AndroidManifest.xml`, the navigation host or the app composition root unless explicitly assigned | These are integrator-owned; independent changes break the build |
| Introduce a new dependency without integrator approval | Breaks version catalog discipline and the build |
| Duplicate a shared model, repository interface or theme token | Creates two sources of truth and silent divergence |
| Access MediaStore, Room or ExoPlayer directly from a Compose screen or ViewModel | Violates the MVVM/repository boundary |
| Create multiple ExoPlayer instances | Breaks audio session and playback reliability |
| Hardcode colors, dimensions or theme values in feature screens | All theming must come from `MoosicHTheme` |
| Add fake data, placeholder controls or hardcoded demo tracks to production code paths | Hidden demo paths break real behavior and mislead QA |
| Silently change a public contract, model or interface | Report the proposed change; the integrator must approve it |
| Block the main thread with I/O, database work or media scanning | Causes ANRs and ruins reliability |
| Leave a TODO for required behavior | Required behavior must be implemented; file an issue or report it instead |
| Suppress a compiler warning without a written explanation | Warnings often reveal real bugs |
| Claim tests passed without running them | Fabricated test results invalidate reviews |
| Build empty screens or fake controls for out-of-scope features | Version 1 scope only |
| Add network permission or analytics SDK | Not needed for local-first V1; requires separate approval |

---

## 3. Architecture rules

- Stack: **Kotlin + Jetpack Compose + Material 3 + MVVM + Repository**.
- ViewModels expose `StateFlow<UiState>` and accept user actions.
- UI state must be **immutable**. Do not expose mutable collections to the UI.
- Run all I/O, database and media work off the main thread using coroutines.
- Use structured concurrency. No fire-and-forget coroutines that escape the ViewModel or repository scope.
- Dependency direction is strictly `feature → core/domain → data/playback`. Never reverse it.
- A feature must not import another feature's internal implementation. Share through `core` or domain contracts only.
- Keep Android framework types (`Context`, `Uri`, `Cursor`) out of pure domain models.
- Dependency injection: manual app-level wiring is the approved approach for V1. Do not add Hilt, Koin or any other DI framework without integrator approval.

---

## 4. Naming conventions

### Kotlin

| Construct | Convention | Example |
|---|---|---|
| Package | `lowercase.nodots` | `com.moosich.player.feature.library` |
| Class / interface | `PascalCase` | `LibraryRepository`, `TrackRow` |
| Object / companion | `PascalCase` | `SkinDefaults` |
| Function | `camelCase` | `loadTracks()` |
| Property / variable | `camelCase` | `currentTrack` |
| Constant (`const val`) | `UPPER_SNAKE_CASE` | `MAX_SEEK_RETRIES` |
| Composable function | `PascalCase` with no return value | `TrackRow(...)` |
| ViewModel state class | `<Feature>UiState` | `LibraryUiState` |
| ViewModel action sealed class | `<Feature>Action` or `<Feature>Event` | `PlayerAction` |
| Repository interface | `<Domain>Repository` | `PlaylistRepository` |
| Repository implementation | `<Domain>RepositoryImpl` | `PlaylistRepositoryImpl` |
| Room entity | `<Name>Entity` | `PlaylistEntity` |
| Room DAO | `<Name>Dao` | `PlaylistDao` |
| DataStore preferences key | `camelCase` in a `PreferenceKeys` object | `PreferenceKeys.activeSkinId` |

### Files

- One top-level class or composable per file, named identically to the class.
- Screen files live in `feature/<name>/` and are named `<Name>Screen.kt`.
- ViewModel files are named `<Name>ViewModel.kt` in the same feature package.
- Shared UI components live in `core/designsystem/component/`.

### Resources

- Drawable: `ic_<name>.xml` for icons, `bg_<name>.xml` for backgrounds.
- String keys: `snake_case` in `strings.xml`.

---

## 5. Integrator-owned files — do not edit without assignment

The following files may only be changed by the designated integrator. If your implementation requires a change to one of them, **stop, describe the required change, and wait for approval**.

```
settings.gradle.kts
build.gradle.kts                          (root)
gradle/libs.versions.toml
gradle.properties
app/build.gradle.kts
app/src/main/AndroidManifest.xml
app/src/main/java/com/moosich/player/MoosicHApplication.kt
app/src/main/java/com/moosich/player/MainActivity.kt
app/src/main/java/com/moosich/player/app/AppNavHost.kt
app/src/main/java/com/moosich/player/app/AppDestination.kt
app/src/main/java/com/moosich/player/data/local/database/MoosicHDatabase.kt
```

Additionally, the following shared contract files are **read by all agents but modified only by the integrator** (or the owner explicitly assigned in TASKS.md at the time of contract definition):

```
app/src/main/java/com/moosich/player/domain/model/Track.kt
app/src/main/java/com/moosich/player/domain/model/SkinConfig.kt
app/src/main/java/com/moosich/player/domain/repository/LibraryRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaybackRepository.kt
app/src/main/java/com/moosich/player/domain/repository/PlaylistRepository.kt
app/src/main/java/com/moosich/player/domain/repository/SkinRepository.kt
app/src/main/java/com/moosich/player/playback/controller/PlaybackController.kt
app/src/main/java/com/moosich/player/core/designsystem/theme/MoosicHTheme.kt
```

---

## 6. File ownership model

Each task in `TASKS.md` lists an explicit **Owned files** list. The rule is:

- You may **read** any file.
- You may **write** only files in your ownership list.
- You may **create** new files inside your assigned packages without asking.
- You must **report** every file you created or changed in your completion summary.

If two tasks appear to need the same file, the integrator must resolve ownership before either agent proceeds.

---

## 7. Testing requirements

### Required for every business-logic file

Write focused unit tests that cover the primary happy path and the main error/edge cases. Place tests in the corresponding `test/` directory mirroring the source tree.

### Required test coverage by area

| Area | Minimum required tests |
|---|---|
| LRC parser | Valid file, timestamps, no timestamps, empty file, malformed lines |
| Skin serialization | Serialize/deserialize round-trip, missing field defaults, invalid values |
| Playlist ordering | Insert, reorder, delete; duplicate-entry behavior |
| Repository mappers | MediaStore row → `Track`, entity → domain model |
| Sleep timer logic | Start, cancel, expiry callback |
| Search/sort/filter | Each sort key; empty query; no results |
| Room DAOs | Insert, query, update, delete, migration (instrumentation test) |

### Test reporting rules

- Run the narrowest relevant test suite for your task before reporting done.
- Report the exact command used: e.g. `./gradlew :app:testDebugUnitTest --tests "com.moosich.player.lyrics.LrcParserTest"`.
- Report the actual pass/fail count. Do not write "tests pass" without the output.
- If tests cannot be run in your environment, state that explicitly with the reason.

### No production fake data

Do not add `if (BuildConfig.DEBUG)` demo tracks, in-memory stub repositories or hardcoded song lists to production code paths. Use proper test doubles in test source sets.

---

## 8. Completion checklist

Before marking a task done, verify every item:

- [ ] All required behavior implemented (no TODOs for required items).
- [ ] Loading, empty, error and permission/unavailable states handled.
- [ ] No main-thread I/O.
- [ ] No hardcoded colors or theme values in feature screens.
- [ ] No files modified outside the ownership list.
- [ ] No unapproved new dependencies.
- [ ] Unit tests written and passing (command and output reported).
- [ ] No compiler warnings suppressed without explanation.
- [ ] Public contracts unchanged, or change explicitly reported for integrator review.
- [ ] Changed files listed.
- [ ] Unresolved issues reported.

---

## 9. Reporting format

Every completion report must include these sections:

```
## Changed files
- <path> — <what changed>

## Decisions made
- <decision and brief rationale>

## Tests run
- Command: <exact command>
- Result: <pass count / fail count / output snippet>

## Unresolved issues
- <issue or "none">

## Integration changes requested
- <requested change to integrator-owned files, or "none">
```

---

## 10. Version 1 scope guard

Do not implement, scaffold, or stub any of the following. If a task description seems to require them, stop and ask:

- Online music search or catalog browsing
- Streaming or remote audio playback
- Cloud sync or user accounts
- Analytics or crash-reporting SDK
- Social features or skin marketplace
- Lyrics scraping from websites
- Wear OS, Android Auto or casting
- Microphone input for the visualizer
- DRM or copy-protection circumvention

---

## 🎵 DESIGN DIRECTION

MoosicH should feel like a premium music product.

**Combine:**
- **AMOLED luxury** - Deep blacks, high-contrast UI for OLED displays
- **Apple Music-inspired artwork presentation** - Large, high-fidelity album art as the visual centerpiece
- **Nothing-inspired minimalist details** - Clean lines, absence of unnecessary chrome, thoughtful whitespace
- **Audiophile-grade playback functionality** - Functional, precise controls that respect the listening experience

**Create a distinctive identity rather than copying another application.**

### DESIGN RULES

- ❌ Avoid generic AI-generated interfaces
- ❌ Avoid unnecessary cards and gradients
- ❌ Avoid excessive rounded surfaces
- ✅ Use intentional spacing (8dp base grid)
- ✅ Use polished typography (system typeface, proper hierarchy)
- ✅ Use proper icons (single set, 16/18px, 1.5 stroke)
- ✅ Use subtle animations (purposeful, not decorative)
- ✅ Keep controls intuitive (standard playback controls)
- ✅ Maintain consistent design tokens (MoosicHTheme)
- ✅ Support the existing skin/customization architecture

### ENGINEERING RULES

- ✅ Preserve existing functionality
- ✅ Keep business logic separate from UI
- ✅ Reuse existing components
- ✅ Avoid unnecessary dependencies
- ✅ Avoid unrelated refactoring
- ❌ Never introduce React, Tailwind or web dependencies into Android
- ❌ Do not change Gradle versions or architecture without justification

---

## 📱 ANDROID-SPECIFIC DESIGN COMPATIBILITY

This is extremely important.

All final MoosicH application implementations must use:

- **Kotlin.**
- **Jetpack Compose.**
- **Native Android APIs.**
- **Existing project dependencies.**
- **Existing application architecture.**

Web components from 21st.dev and Astryx must never be copied directly into Android source code.

Use them only for design inspiration unless a compatible native implementation is available.

Hairline should only be used for appropriate optional illustrations.

---

## ⓫ DESIGN REVIEW WORKFLOW

Configure the MoosicH design skill to perform the following process whenever an agent builds or modifies UI:

1. **Inspect** the existing implementation.
2. **Understand** the screen's purpose.
3. **Establish** visual direction per MoosicH design philosophy.
4. **Plan** the component hierarchy.
5. **Implement** native Jetpack Compose components.
6. **Review** typography and spacing against design tokens.
7. **Review** colors and contrast against MoosicHTheme.
8. **Check** album artwork and icon quality.
9. **Check** animations and interactions.
10. **Check** different screen sizes (phone, tablet, foldable).
11. **Run** the appropriate Android build (`./gradlew :app:compileDebugKotlin`).
12. **Fix** visual and functional defects.

**Use Unslop-inspired critique** to identify generic or unfinished UI.

**Use Hallmark-inspired visual direction** to maintain distinctive design.

---

## Skills

- `.opencode/skills/hallmark/` - Design floor and direction skill
- `.opencode/skills/unslop/` - Craft and polish UI skill
- `.opencode/skills/moosich-design/` - **MoosicH-specific design engineering skill** (new)
- `.opencode/skills/21st/` - Component and design-system references (web, inspiration only)
- `.opencode/skills/21st-ai/` - UI drafting and iteration (web, inspiration only)
- `.opencode/skills/hairline/` - Optional illustration references

Skill discovery is project-local under `.agents/`. Ensure no duplicate or conflicting skill definitions exist.

---

## Verification

After setup:

- ✅ Verify every skill directory exists.
- ✅ Verify every SKILL.md is accurate and complete.
- ✅ Verify OpenCode skill discovery (project-local `.agents/skills/`).
- ✅ Verify AGENTS.md is current and consistent.
- ✅ Verify the MoosicH-specific design skill exists and references the project.
- ✅ Check for broken installation artifacts.
- ✅ Check for duplicate instructions.
- ✅ Check that no Android application source files were accidentally changed.
- ✅ Run the appropriate baseline Android build:

```bash
./gradlew clean
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --rerun-tasks
./gradlew :app:assembleDebug
```

All three commands must succeed with the expected results.

---

## Integration changes requested

- Any changes to integrator-owned files listed in section 5 must be approved by the integrator before implementation.
- New skill installations must not conflict with existing skill definitions.
- Design philosophy must align with the premium music product direction established in section ⓫.
