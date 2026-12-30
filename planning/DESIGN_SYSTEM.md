# Resonance Glass · proposed design system

## Default identity

**Frost Resonance Glass** combines restrained translucency, artwork-adaptive atmospheric colors, subtle edge highlights, sculpted controls and original typographic hierarchy. Use glass where layering communicates depth or interaction. Keep content-heavy areas quiet and offer solid surfaces throughout. Develop original component shapes and layouts without copying Apple Music or iOS screens.

## 01D · provisional material identities

Defined in `core/theme/material/MaterialVariant.kt`, independent of skin IDs. All use the existing validated Frost fractions, shared resolver and ResonanceSurface. The app has no production screen integration yet.

| Variant | Fill opacity | Ambient | Rim alpha | Treatment |
|---|---:|---:|---:|---|
| Crystal | 42% | 14% | 24% | Cool clear tint with a fine bright edge |
| Frost | 84% | 8% | 16% | Unchanged theme surface and balanced directional rim |
| Obsidian | 92% | 5% | 12% | Smoked neutral, near black even on light themes |
| Pearl | 78% | 10% | 18% | Warm ivory with adaptive foregrounds |
| Prism | 62% | 18% | 22% | Violet bias, static cyan-to-rose perimeter |
| Matte | 100% | 3% | 0% | Low-glare neutral pigment, no border or brush |

Composite the intrinsic pigment over the theme surface first, then mix the optional ambient color. Draw the resulting fill exactly once over the known uniform backing. Contrast is calculated on that predicted interior. New variants prefer the stronger black or white endpoint when primary contrast would fall below 7:1. Both text roles require ≥4.5:1. Frost retains its original correction. The renderer remembers the 1 dp border brush, fading vertically except for Prism's horizontal color shift. No blur, animation or refraction.

On opaque fallback, drop ambient mixing and retain intrinsic pigment and rim where possible. True-black theme backgrounds override fallback pigment with black. Differences between variants then narrow by design. Matte is opaque even outside fallback. Advanced treatments such as diffusion, lighting, shadow and grain remain future work.

Review images live under `app/build/reports/resonance/`. The comparisons led to a cooler Crystal tint and a neutral Matte pigment for separation on light and dark surfaces. Check subtle edge visibility on physical screens before finalizing these values.

### 01D visual review

Frost stays at 84%. The 72% sample remains experimental. Review light-mode surface separation on real displays. Prism's restrained chromatic rim is a promising signature detail. Strict OLED fallback may intentionally reduce material differences. Safe translucency over non-uniform backgrounds needs dedicated future design.

## 01E.1 · Chromatic Resonance palette foundation

### Local artwork profile

`core/ArtworkColorProfile.kt` reads straight ARGB at deterministic cell centers. Fit the source within 64 × 64 without upscaling (at most 4,096 samples). Weight by alpha and give the outer sixteenth of each dimension quarter weight. Below 1% weighted coverage, use the active skin fallback. These thresholds are provisional.

Quantize three bits per channel into 512 bins, keeping weighted channel sums. The heaviest bin supplies the dominant color. Secondary candidates need at least 4% weight and a maximum channel difference of at least 0.15 from dominant. Rank them by share times distance. Accent scoring rewards supported chromatic midtones. Ascending RGB bin order breaks ties. The profile also records mean bin luminance and mean channel span. Span below 0.045 is treated as monochrome. Quantization can split gradients, alias fine patterns or suppress a small intentional accent. No mood or genre inference.

### Environmental roles

`core/theme/ChromaticPalette.kt` returns a background base, primary and secondary ambient colors, an accent candidate and optional material tint. These are environmental inputs. The existing player and material resolvers still own foreground correction. Accent candidates have no text or icon contrast guarantee.

- Preserve hue while bounding the sRGB channel midpoint to 0.22–0.78 and channel spans to 0.54 primary, 0.38 secondary and 0.62 accent. Limit secondary midpoint changes to 0.16 and derive a tonal sibling for a missing candidate. Fully adaptive monochrome roles stay neutral. Existing skin colors still contribute to blended or locked roles.
- Fixed, zero blend, no eligible roles and unusable artwork return the skin colors and no material tint. Fixed and fully locked inputs skip the profile lookup. Artwork mode uses full adaptation for unlocked roles. Blend clamps the existing percent to 0–100 and uses Compose interpolation. Background influence is 12% (22% for Tinted) before the mode blend. Preserve true-black bases and explicit black backdrops.
- Auto keeps the skin's primary and secondary roles, allows ambient surface tint, limits base adaptation to Tinted and accent adaptation to Minimal and Immersive. This new environmental contract does not replace the existing player palette. Locks map to BACKGROUND, PRIMARY, SECONDARY, ACCENT and SURFACE respectively. TEXT and MUTED remain outside this contract.
- Supply the original skin scheme and materialTint to `MaterialVariant.resolve`. Tint alpha carries the mode weight. The existing resolver applies each variant's ambient strength once. A generated base is reliable only if actually painted as a uniform backing. Images, gradients and changing or unknown backgrounds retain opaque policy even if their colors are known.

### Cache and ownership

The existing loader uses local thumbnails, artwork streams or embedded images on Dispatchers.IO. Its bounded LRU keys by media URI, artwork URI and size. The legacy 12 × 12 accent can stretch or upscale artwork, discards alpha ≤128 and retains only one quantized winner. It remains in place for compatibility. The opt-in worker call `ArtworkCache.Cover.colorProfile()` instead reads the existing bitmap without resizing, re-decoding or recycling it. Synchronized access reuses compact analysis per cover and bitmap generation across skin changes. Recycled, hardware-only, alpha-only and absent bitmaps yield no profile.

As of 01E.2, library scans invalidate affected media across sizes. Refresh library forces a full reload on demand when provider metadata cannot distinguish revisions. Misses are retryable. See [cache boundaries](CURRENT_STATE.md). Different tracks and sizes can hold separate covers of shared art. Future palette consumers must respect cancellation, reset to the current skin on missing artwork and recheck source, watch revision and size after analysis. Resolve with the latest skin.

## 01E.3 · Static environmental atmosphere

1. Resolve the skin and profile once with `chromaticPalette`. Pass the effective `RenderDecision.tier` to `ChromaticPalette.atmosphere` in `core/theme/Atmosphere.kt`. The result carries the opaque base, optional primary and secondary light colors and separate material tint. Color modes, fallback and locks stay upstream.
2. Apply `Modifier.resonanceBackground` from `ResonanceBackground.kt`. Compose caches radial and linear brushes in the draw cache. The artwork field places the primary at 17% across and 27% along the long axis, and the secondary at 91% across and 55% along. Wider bounds turn the composition toward the left for side-by-side artwork and controls. A multi-stop base wash returns the ends to the actual base. Resizing requires no bitmap access.
3. Use Balanced and Ultra for the same two-light composition. The secondary weight is 68% of its own peak. Identical colors need one light. Lite drops the second light. Battery Saver paints only the base and requires opaque materials. Dark peaks decrease with pigment luminance. Light bases limit peak opacity to 29%. True black uses one 24% peak with solid black content areas. Values remain provisional.
4. Treat the entire illuminated field as unreliable. `Atmosphere.material` supplies no backing for gradients even when given an overly permissive decision. Use the actual area's reliability when calling `RenderEnvironment.decide`. Preserve unknown or unreliable status for intervening images or other content. Keep accessibility and power-saving overrides. Only the existing material resolver applies ambient tint.
5. For protected content, paint `field.uniform` across the full layout area and confine lighting to a separate artwork child. This sibling layout has no dependence on sampled pixels, glass shape, font metrics or fixed screen cutoffs. Foregrounds outside surfaces use ink or adjusted text against the actual solid base. Material text uses the resolver's 4.5:1 minimum on its predicted interior, inset from edges. Never assume direct text over gradients is safe.

The test-only specimens inject a Balanced capability snapshot to exercise both lights in native Robolectric. This is a static visual comparison, with no hardware performance inference. Future transitions can update resolved colors independently of artwork decoding. Re-evaluate readability throughout transitions and retain opaque treatment over changing fields. Motion and screen adoption remain separate goals.

## Rendering policy

### Implemented in 01C · pure selection only

On min SDK 23, compile SDK 34 and Compose UI 1.6.8, pass an explicit snapshot to `RenderEnvironment.decide(requested)` when inputs change. The caller retains the requested quality. Effective tiers exclude Auto. Inputs below assume acceleration for the actual drawing environment, with power saving off.

| Request | API 23–30 | API 31–32 | API 33+ |
|---|---|---|---|
| Auto | Lite | Balanced | Balanced |
| Ultra | Lite | Balanced | Ultra |
| Balanced | Lite | Balanced | Balanced |
| Lite | Lite | Lite | Lite |
| Battery Saver | Battery Saver | Battery Saver | Battery Saver |

System power saving or an explicit Battery Saver request wins first. Otherwise software rendering caps quality at Lite. Auto stays conservative even on future SDKs. These limits express product policy only. Validate canvas acceleration and measured headroom before implementing or selecting expensive paths.

`isEligible` permits future RenderEffect techniques at Balanced and Ultra (API 31+) and RuntimeShader/AGSL only at Ultra (API 33+). `canUse` also requires an implementation. Neither effect is implemented. Every tier supports native fills and optional static rims. No tier establishes GPU speed, backdrop access or refraction. Ordinary layer blur cannot refract content behind it.

Pass the decision to `MaterialVariant.resolve` or use `decision.forceOpaque` with direct `Frost.resolve` calls. Battery Saver, explicit opacity, unknown backing (default) or unreliable imagery each require solid fill. Opacity requests and background safety leave the tier unchanged. Only supply a known uniform backing for predicted compositing. The resolver still checks the actual color and protects both text roles. An average artwork color is insufficient. Reduced motion is separate.

### Future rendering treatments

| Proposed tier | Rendering and fallback |
|---|---|
| Ultra | Consider localized shader highlights on API 33+ with hardware support and measured headroom. Fall back to Balanced. |
| Balanced | Use bounded layer effects on capable API 31+ devices. Substitute a tinted gradient if the source or effect is unavailable. |
| Lite | Use inexpensive Canvas fills, static edges and cached artwork colors across API 23+. |
| Battery Saver | Prefer opaque fills, stable lighting and no continuous decorative work on any API. |

Keep the solid fallback readable even without artwork. Runtime integration, monitoring and device profiling are outside 01C.

## 01F.1 · Resonance icon controls

The external 01E.3 review favored the artwork, environmental coherence, wide layout and type scaling. It called for stronger playback hierarchy, optical depth, related secondary actions and light-mode separation. The new studies retain the same artwork, timeline and environmental math.

`core/theme/material/ResonanceIconButton.kt` accepts an ImageVector, localized nonblank description and onClick. Optional inputs are modifier, style, size, enabled, shape and MutableInteractionSource. `ResonanceIconToggleButton` takes unchecked and checked vectors, description, checked and onCheckedChange. Use distinct glyphs so selection is visible without color. The caller owns state. The component never contacts playback or storage.

| IconButtonSize | Face | Glyph | Measured target |
|---|---:|---:|---:|
| Compact | 36 dp | 18 dp | 48 dp |
| Regular | 44 dp | 22 dp | 48 dp |
| Large | 56 dp | 26 dp | 56 dp |
| Hero | 72 dp | 32 dp | 72 dp |

The outer square owns one clickable button or toggleable checkbox and the only accessible label. A centered, clipped child draws the face. The icon has no separate announcement. Callers must reserve the target dimensions in both axes. Smaller hard constraints or sizing modifiers can shrink the control. Avoid nested actions. Circle is the default. The same shape guides clipping, edging, press and focus. Only the rounded play glyph gets a small rightward optical correction.

`IconButtonStyle.kt` groups emphasis, render decision, actual backing, accent, material variant and optional ambient tint. The default is opaque Frost. Pass the actual policy for each location. A parent's predicted interior is useful only where that material has actually been painted and the whole target clears the edges.

- Primary uses the accent or theme tertiary. Adjust toward the parent's ink to target 4.5:1 against a known solid parent. The icon uses ink against the final opaque fill. Its bevel stays outside the glyph.
- Glass passes the variant and tint once through the shared resolver and draws one ResonanceSurface. A fine separation line helps low-contrast faces, leaving Matte borderless.
- Ghost is transparent only on a supplied opaque backing with policy permission. Unknown, unreliable, power-saving or forced opaque contexts use the safe material fallback.
- Tonal composites 22% pigment onto the parent color for a solid supporting face. Tonal and Ghost foregrounds use the existing contrast correction. Enabled icons target 4.5:1 on the intended interior. No claim is made about the outside edge against arbitrary imagery. Disabled icons use a muted 38% ink mixture.

Press and focus use static inset rings driven by Compose interactions. Disabled controls suppress callbacks, including direct semantics activation. Future motion can observe the interaction source and must preserve cancellation, reduced motion and immediate dispatch. No gesture engine or animation has been added.

## 01F.2 · ResonanceButton

Pass a localized, nonblank `label` and `onClick` to `core/theme/material/ResonanceButton.kt`. Optional parameters are `modifier`, `style`, `size`, `enabled`, `loading`, `leadingIcon`, `trailingIcon` and `interactionSource`. The default is Regular Primary. Use natural width, a bounded width or `Modifier.fillMaxWidth()`. Allow the height to grow. Leave room for insets, any decorative vectors and the widest glyph at the chosen font scale. Stack neighboring actions when needed.

| ButtonSize | Minimum height | Horizontal inset per side | Vector | Gap | Theme role |
|---|---:|---:|---:|---:|---|
| Compact | 48 dp | 16 dp | 18 dp | 8 dp | labelLarge |
| Regular | 52 dp | 20 dp | 20 dp | 8 dp | labelLarge |
| Large | 60 dp | 24 dp | 24 dp | 10 dp | titleMedium |

Minimum width is 48 dp. A centered semibold label wraps in the remaining row space, preserving casing, font scale and skin typography. Vectors follow logical start and end. Callers supply auto-mirrored directional assets where appropriate. Icons have no separate description or action. Use separate controls for independent actions.

`ControlStyle` in `IconButtonStyle.kt` retains the existing `IconEmphasis` choices and `IconButtonStyle` alias. `ControlFrame.kt` shares the bevel, thin separation edge, inset interaction rings and single ResonanceSurface pass. The labeled control corrects muted ink to keep text and vectors at ≥4.5:1 on the resolved interior. Apply the same backing rules as for icon controls. Supply an accurate render decision for Glass and Ghost. For a destructive action use an explicit verb and object, plus a Primary or Tonal style with `accent = MaterialTheme.colorScheme.error`. Color alone is insufficient. The gallery demonstrates presentation only.

The caller owns loading and completion. One native button exposes the original text, disabled state and indeterminate progress during loading. Keep the active treatment and replace the first available decorative icon with a native spinner. Without icons a short linear indicator fits inside the lower inset. The effective `LocalSkin.motion` from AppNavHost accounts for skin, app and system settings. When disabled, a static hourglass or three dots replace motion. The component starts no operation and restores the caller's latest enabled value.

## 01F.3 · ResonanceSlider

`core/theme/material/ResonanceSlider.kt` accepts the caller's `value`, `onValueChange`, optional completion and cancellation callbacks, and an enabled flag. Pass `valueRange`, `steps`, `style`, `appearance`, `modifier`, an optional localized `valueDescription` and a focus interaction source. Supply a localized accessible name via the modifier. Capsule is the default. Allow at least 48 × 48 dp and give the control horizontal room.

| Treatment | Rail | Position cue |
|---|---:|---|
| Classic | 4 dp | 14 dp thumb |
| Capsule | 12 dp | Continuous fill, static edge and inset endpoint on longer fills |
| Segmented | 8 dp | Width-adaptive cells with partial fill |
| Precision | 4 dp | 14 dp thumb and bounded major/minor ticks |
| Minimal | 2 dp | 8 dp endpoint |

Ranges must have finite, strictly increasing Float endpoints. Nonfinite caller values and negative step counts fail immediately. Finite values outside the range clamp for display. Zero steps means continuous. Positive steps count interior stops and snap the display and user adjustments to the nearest stop. Recomposition emits no callbacks. Mapping uses Double arithmetic internally and retains the declared Float API. Very dense stops can exceed Float or pixel resolution. Segmentation is independent of input steps. Precision thins the ruler for large ranges and keeps its displayed ticks on valid stops.

One adjustable semantics node exposes the actual range, value and steps. RTL mirrors the visual rail, taps and horizontal arrow direction. Up and down adjust the logical value. Home and End select the endpoints. Arrows move by one step or 1% of the continuous range. Page keys move about 10%. Keyboard changes finish on key release. A changed accessibility adjustment completes immediately. A pointer release completes once, including an unchanged tap. A drag begins only after horizontal slop, and cancellation after that point calls the cancellation hook so a caller can discard its preview. Vertical movement can pass to a parent scroll before the slider claims the drag. The default slider follows locale direction. A future chronological media timeline needs an explicit direction choice.

The Canvas uses the shared material resolver and contrast helpers. The rail is opaque and uses the predicted material interior, respecting forced opacity and omitting ambient translucency on unknown backings. Enabled active color targets 3:1 against the rail and known backing. Marker ink targets 3:1 against active color. Consumers should paint a known solid area when they need guaranteed exterior contrast near complex imagery. Cached geometry stays independent of frequent value changes. Focus and drag cues are static.

## 01F.4 · ResonanceCard

`core/theme/material/ResonanceCard.kt` provides a content slot, shape, optional main click, enabled flag and optional interaction source. Its content receives resolved foreground roles and the actual predicted interior. A passive card creates no click semantics. Interactive cards use Compose click and focus behavior, with a 48 dp minimum in both axes and static outlined feedback. A nested button or toggle owns its click target and enabled state. Keep child actions distinct from the parent action. For contextual functions, a visible More button also supports touch, keyboard and accessibility activation.

| Treatment | Behavior |
|---|---|
| Glass | One ResonanceSurface pass resolves the selected variant and backing through existing policy |
| Tonal | Solid theme-derived color shift with corrected foregrounds |
| Opaque | Same variant resolution with forced opacity and without ambient tint |
| Uncontained | Transparent on a known uniform backing when allowed by policy, with opaque fallback elsewhere |

Reserve a known backing for layout regions that actually paint it. Keep text outside imagery and use the resolved interior for controls painted over card material. Text roles target 4.5:1. Unknown artwork or gradients keep opaque fallback. Browsing rows and albums default to a borderless Matte fallback until a caller supplies a reliable backing.

`ResonanceMusicCards.kt` supplies album, track and hero layouts. Album art stays square. Track rows reserve space for actions and display an optional localized playing label and static glyph. The hero displays a wide crop on phones and a square beside metadata on wider layouts. The progress bar is determinate and read-only. Metadata uses growing line heights and at most two visible lines per supporting field. Hero titles allow three lines. Ellipsized text retains full Compose semantics. Optional children have separate layout space, with a stacked action below metadata when appropriate.

Pass an optional artwork slot backed by the existing Artwork composable or caller-owned image. The slot measures and clips the content. Without content it shows an Album glyph on a theme surface. The layouts own no artwork requests, playback listeners, recommendations, or persistence.

## 01F.5 · ResonanceDock

`core/theme/material/ResonanceDock.kt` contains the passive material slot, measured bottom layout and selectable navigation component. The caller provides destination identity, localized label, icon, enabled state and selected ID. Native tab semantics and keyboard focus follow list order and layout direction. A tonal icon capsule and heavier label identify selection without relying on hue. Rows wrap under narrow constraints or large text. Allow at least 48 dp per target and sufficient vertical room for the wrapped rows.

`ResonanceMiniPlayer.kt` accepts small caller-owned track metadata, independent expansion, play/pause and optional next actions, localized labels, and an artwork slot. The existing playback model supplies the playing flag. A caller with a buffering signal can separately set loading, which shows a static hourglass and suspends activation. Leave the slot empty for an Album fallback and omit the playback content when no track exists. Text may ellipsize visually and retains full Compose semantics. The optional progress provider runs in the progress child. It reads the caller's Long timestamps, clamps at the duration and hides unknown or invalid data. The determinate rail has no adjustable action or polling.

Use a controlled solid backing for translucency. When a dock floats over scrolling content, request opaque fallback with the existing policy. Children resolve against the actual painted material interior. Frost is the default. All six MaterialVariant values use the same renderer. There is a single outer material in Unified Dock, two in Twin Float, and a narrower shared surface in Compact Island. Island drops the optional Next shortcut while retaining all destination targets.

For edge-to-edge screens, pass unconsumed bottom and horizontal safe-drawing insets to `ResonanceDockLayout`. If a parent has already consumed them, leave the zero default. The host consumes the supplied insets and exposes the complete measured footprint through content padding. Apply that padding once, either to the content viewport or to a scrolling container's content padding. The Home specimen reserves a viewport above the dock. The Library specimen lets items scroll beneath it and reserves space at the end. Account for IME visibility at the caller and supply alternate placement when the remaining height cannot fit the dock. The measured height changes as font scaling, visibility and destination reflow change.

## 01F.6 · ResonanceSheet

`core/theme/material/ResonanceSheet.kt` wraps the pinned Material 3 1.2.1 `ModalBottomSheet`. The caller owns visibility, content, editing state and dismissal eligibility. One native state supplies the anchors, scrim, Back and nested scroll. Explicit Close reports immediately. Native dismissal reports only after the sheet reaches Hidden. The delivered request releases that window instance, and the caller sets visibility false before reopening. For protected drafts, the Hidden transition guard keeps content available. The pinned Back completion callback may run after a veto, so the wrapper re-anchors the protected sheet. Back can collapse an expanded sheet to its partial anchor first.

| Presentation | Native behavior |
|---|---|
| Compact | Content height with one expanded anchor and a bounded body |
| Expandable | Native half-height anchor when available, with an expanded position sized to 79% of available height |
| Expanded | One anchor at up to 94% of available height |

The shared content supplies a pane title, optional heading, close button, decorative handle, bounded body and optional footer. Compose exposes independent actions and native expand or collapse semantics where the partial anchor exists. The body owns at most one vertical scroll container. Use a LazyColumn for long collections. A partial anchor can initially hide lower actions, so keep close in the header and make expansion discoverable. Use a modal sheet when the background is contextual. A future persistent editor that permits interaction with the preview needs a separate presentation decision.

The native host consumes safe-drawing and IME insets in the modal window. Slots apply their ordinary content padding once. Leave app viewport and dock insets with their existing owners. Very short windows may need critical actions inside the scrolling body or a different presentation. The sheet window remains focusable during IME use.

`ResonanceSurface` draws the only material face. The native container is transparent and uses zero tonal elevation. Native sheets select the opaque version of the supplied material because the scrim and backdrop can change while the sheet moves. Controlled, stationary gallery swatches can resolve against their actual post-scrim backing. Foregrounds use existing 4.5:1 correction. No extra optical motion is added. Native transition timing follows Compose and system animation settings.

## 01G.1 · Production Home and Unified Dock

The runtime default uses a violet dark or warm paper light palette following the system. Explicit skin selections and activation rules use their saved colors and layout preferences. The Home hero receives a bounded artwork-derived light field. Its Frost face uses the opaque fallback whenever a reliable uniform backing is unavailable. The dock sits on the shell's painted base and receives that backing explicitly. Fixed palettes, background locks, solid surfaces and true black keep a uniform field.

The main Scaffold measures the complete dock footprint, including the current track row and scaled navigation labels. Its content padding reserves accessible scroll space above the dock. Keep existing destination content, status bars and navigation insets with the shell. A playback progress update belongs to the rail. The active track and available controls come from the existing Media3 controller and drive the mini-player and Home hero.

## Layout and accessibility

- Start at 8 dp spacing, using 4 dp and finer increments for optical alignment. Essential touch targets are at least 48 × 48 dp.
- Maintain 4.5:1 or better contrast for normal text against the composited background. Increase backing opacity when artwork threatens legibility.
- Keep artwork legible and unobscured. Respect font scaling, reflow labels and preserve controls in light, dark and OLED-compatible appearances.
- Keep editor controls in a stable, readable theme independent of the preview.
