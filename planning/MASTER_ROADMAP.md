# Experience 2.0 roadmap

Dependencies are proposed prerequisites. Existing 0.2.0 functionality is the baseline. Stretch work is optional. Require the applicable [quality gates](ACCEPTANCE_CRITERIA.md) alongside each goal's exit checks.

| Goal and objective | Depends on | Mandatory scope | Optional stretch | Acceptance criteria | Status |
|---|---|---|---|---|---|
| 00 · Project preparation — establish a reliable starting point | None | 00A repository map, 00B baseline, 00C persistent guidance, 00D foundation review | Automate baseline reporting | Build, tests, limitations and next task recorded | Complete |
| 01 · Resonance Glass — establish an original material language | 00 | Frost tokens, capability selection, reusable surface and opaque fallback | Shader-based highlights | Demonstrate readable light, dark and OLED surfaces and safe unsupported-API behavior | In progress (through 01F.6) |
| 02 · Resonance Motion — coordinate transitions | 01 | Motion tokens, cancellable transitions, gestures and reduced motion | Prism Sweep | Reverse a transition mid-gesture, disable motion and verify playback continuity | Not started |
| 03 · Application UI/UX redesign — simplify daily browsing | 01, 02 | Shell, navigation, Home, library, playlists, search, settings and mini-player | Adaptive wide-screen navigation | Browse, search, play and return with selection and scroll position retained | Not started |
| 04 · Premium listening experience — unify player surfaces | 03 | Now Playing, transport, seeking, queue, lyrics, artwork palette transitions and mini-player expansion | Living Artwork | Verify synchronized controls, queue order, missing media fallbacks and uninterrupted transitions | Not started |
| 05 · Skin Studio 2.0 — edit visually and safely | 04 | Direct selection, contextual previews, comparison, history, resets, recovery and separate Save and Apply | Side-by-side preview | Recover a draft, undo one slider drag, save without applying and discard without live changes | Not started |
| 06 · Advanced customization — expose reusable style controls | 05 | Material, Motion and Color Labs, typography, artwork, timeline, controls, visualizer and presets | Preset collections | Validate settings, round-trip supported values and read legacy packages | Not started |
| 07 · Modular layout engine and Skin DNA — compose independent sections | 04, 06 | Bounded regions, required controls, responsive fallback and resolved-value mixing | Arrangement suggestions | Removing the source preserves a mix. Invalid arrangements recover to usable controls | Not started |
| 08 · New player layouts — extend listening choices | 07 | Add distinct layouts using shared components and session state | Additional compact variants | Switch layouts during playback, retain seeking and queue, verify large text | Not started |
| 09 · Personal music ecosystem — personalize locally | 03, 04, 07 | Smart collections, appearance profiles, local listening insights and widget compatibility | Ambient, Mixtape Studio and notes | Verify offline operation, empty history behavior and consistent widget commands | Not started |
| 10 · Optimization and release readiness — verify the integrated experience | 00–09 | Regression, migration, accessibility, privacy, device profiling and release checklist | Wider device matrix | Record measurements, resolve blockers, explain outstanding risks and obtain release review | Not started |

Release readiness grants no permission to sign or publish. Resume from [current state](CURRENT_STATE.md).

## Production-first priorities

1. Integrate the completed Resonance components into the running app.
2. Complete browsing and daily listening flows.
3. Refine the default appearance.
4. Smooth essential interactions.
5. Verify playback reliability.
6. Measure performance and verify accessibility on production screens.
7. Resume advanced customization when listening is dependable.

The standalone selection expansion is deferred. Add only selection components required by production integration. Fold the gallery, accessibility and regression checks from 01F.8 into each production checkpoint. Existing customization features remain available.

## Goal 01 sequence

Each increment builds on the preceding checkpoint. See the [design system](DESIGN_SYSTEM.md) for the quality policy and material direction.

| Increment | Scope | Status |
|---|---|---|
| 01A | Material foundation | Complete |
| 01B | Surface renderer | Complete |
| 01C | Adaptive rendering foundation | Complete |
| 01D | Six material variants | Complete |
| 01E | Chromatic Resonance | Complete |
| 01E.1 | Artwork intelligence and palette foundation | Complete |
| 01E.2 | Artwork cache reliability | Complete |
| 01E.3 | Environmental atmosphere rendering | Complete |
| 01F | Reusable glass components | In progress |
| 01F.1 | ResonanceIconButton | Complete |
| 01F.2 | ResonanceButton | Complete |
| 01F.3 | ResonanceSlider | Complete |
| 01F.4 | ResonanceCard | Complete |
| 01F.5 | ResonanceDock | Complete |
| 01F.6 | ResonanceSheet | Complete |
| 01F.7 | Standalone selection expansion | Deferred |
| 01F.8 | Component gallery and verification | Merged into production checkpoints |
| 01G | Production Resonance integration | In progress |
| 01G.1 | Home, Unified Dock, mini-player and environment on real state | Complete |
| 01G.2 | Apply production findings to Now Playing and adjacent listening flows | In progress · shared transport and queue entry |
| 01H | Advanced optical effects | Not started |
| 01I | Performance and visual verification | Not started |
