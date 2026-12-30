# Resonance Motion · proposal

| Token | Initial duration | Example use |
|---|---:|---|
| Instant | 80 ms | Press acknowledgment |
| Swift | 150 ms | Control state change |
| Fluid | 250 ms | Panel transition |
| Bloom | 400 ms | Player expansion |
| Cinematic | 600 ms | Coordinated scene transition |
| Atmospheric | 900 ms | Ambient palette change |

These are starting points for design, not measured performance requirements. Follow the finger during a drag and settle with spring physics where appropriate. Retarget from current progress and velocity on interruption. Support reversal and cancellation without jumping or restarting playback.

## Signature concepts

- **Glass Bloom** continuously expands and collapses the mini-player while preserving artwork position.
- **Chromatic Drift** transitions between artwork-derived palettes with readable intermediate colors.
- **Acoustic Ripple** briefly confirms intentional actions at the interaction point.
- **Living Artwork** adds optional artwork movement in compatible layouts.
- **Fluid Layers** coordinates sheet and panel transitions with gestures and dismissal.
- **Sonic Resonance** optionally reacts to real playback signals. Settle when signals stop.
- **Prism Sweep** adds a restrained optical highlight during deliberate material transitions.

## Runtime contract

Dispatch essential actions immediately. Animation never owns the playback session or delays commands. Tie work to visibility and lifecycle. Suspend offscreen animations and resume from current state. Respect skin motion, app reduced motion and system animation disablement, including in previews. Provide immediate state changes and static feedback without decorative movement.

Build from `core/CoverTransition.kt`, `app/AppNavHost.kt` and `feature/player/Transport.kt` under the [source root](../app/src/main/kotlin/com/moosich/player/). The pinned Compose Animation 1.6.8 lacks the newer shared-transition API. Preserve the custom overlay until a replacement is verified.
