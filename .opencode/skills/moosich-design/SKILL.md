name: moosich-design
description: >
  MoosicH premium music player design engineering skill.
  Establishes consistent design philosophy, visual direction, and native Jetpack Compose
  component architecture for the MoosicH Android application.
  Translates premium music-player design principles into native Compose implementations.

version: 1.0.0
metadata:
  opencode/author: "MoosicH Architecture"
  opencode/project: "MoosicH"
  license: "MIT"

---
# MoosicH Design Engineering Skill

## Design Philosophy

MoosicH should feel like a premium music product combining:
- **AMOLED luxury** - Deep blacks, high-contrast UI for OLED displays
- **Apple Music-inspired artwork presentation** - Large, high-fidelity album art as the visual centerpiece
- **Nothing-inspired minimalist details** - Clean lines, absence of unnecessary chrome, thoughtful whitespace
- **Audiophile-grade playback functionality** - Functional, precise controls that respect the listening experience

## Visual Hierarchy

1. **Album artwork** - Primary visual element, oversized, high-resolution
2. **Track information** - Title, artist, album - secondary but legible
3. **Playback controls** - Tertiary, intuitive, always accessible
4. **Navigation** - Persistent but unobtrusive
5. **Status bars** - Minimal, non-intrusive

## Typography

- **Primary font:** System typeface (Roboto on Android, matching platform conventions)
- **Headlines:** Large, weight 500, tracking tight
- **Body:** Default system size, weight 400
- **Captions:** Small, weight 400, muted
- **Numbers:** Tabular numerals, monospace for metadata
- **Hierarchy:** Size and color weight, not font weight variations

## Color System

### Neutral Ramp (Light)
- Surface: #FFFFFF
- Surface variant: #F5F5F5
- On Surface: #212121
- On Surface variant: #777777
- Primary: #1976D2 (Material Blue)
- Primary container: #E3F2FD
- On Primary Container: #1976D2

### Neutral Ramp (Dark)
- Surface: #121212
- Surface variant: #1E1E1E
- On Surface: #E0E0E0
- On Surface variant: #777777
- Primary: #BB86FC (Material Purple Accent)
- Primary container: #263238
- On Primary Container: #BB86FC

### Accent Color (Nothing-inspired)
- Secondary accent: #FFFFFF (pure white accent dot/stripe)
- Used sparingly for interactive highlights

### Album Artwork Treatment
- Saturated colors preserved from source
- Grayscale fallback when metadata unavailable
- Corner radius matches player controls (12dp)

## Spacing System

### 8dp Base Grid
- Page edges: 24dp or 32dp
- Component padding: 16dp or 20dp
- Card elevation shadows: 4dp/8dp/12dp
- Navigation row height: 56dp
- Button minimum height: 48dp
- Timeline track height: 2dp
- Timeline thumb diameter: 24dp

### Album Artwork Spacing
- Artwork padding: 24dp (light), 20dp (dark)
- Mini-player artwork: 48dp × 48dp
- Track list divider: 1dp, color: neutral 10% opacity

## Component Architecture

### Core Composables (in `core/designsystem/component/`)

1. **TrackRow** - Single track in list selection
   - Left: Album artwork (square, constrained)
   - Middle: Track title, artist name
   - Right: Duration
   - Interaction: onSelect, onLongPress

2. **MiniPlayer** - Collapsed playback at bottom
   - Collapsible/expandable
   - Current track artwork (circular clip)
   - Play/pause button
   - Track title
   - Expand button

3. **PlaybackControls** - Full playback bar
   - Previous track
   - Play/pause
   - Next track
   - Seek bar (optional)
   - Repeat/shuffle toggles

4. **NowPlayingHeader** - Top app bar state
   - Collapsed/expanded state
   - Album artwork
   - Track info
   - Drag handle

5. **QueueItem** - Queue list entry
   - Artwork, title, remove button
   - Hover/focus states

6. **BottomSheetPlayback** - Bottom sheet with full playback
   - Expandable mini-player
   - Full queue view
   - Progress timeline

### Navigation

- **Bottom navigation** - 5 destinations minimum
  - Home (playback)
  - Library
  - Search
  - Radio/Stations
  - Profile

- **Host navigation** - Activity-level up affordance
- **Modal bottom sheets** - For playback, queue, settings

## Album Artwork Presentation

- **Full screen**: Aspect ratio preserved, cropped to square, blurred background
- **Now playing**: Aspect ratio 1:1, corner radius 12dp, subtle shadow
- **Mini player**: Circular clip, 48dp diameter, no shadow
- **List row**: Square thumbnails, 56dp × 56dp, grid layout
- **Loading state**: Placeholder with initials icon, skeleton animation
- **Error state**: Default gray placeholder, retry action

## Playback Controls

### Standard Controls
- **Previous**: Icon button, labeled "Previous", contentDescription
- **Play/Pause**: Toggle button, state-aware
- **Next**: Icon button, labeled "Next", contentDescription
- **Seek bar**: Horizontal, progress thumb, drag to seek
- **Repeat**: Toggle button, modes: Off → One → All
- **Shuffle**: Toggle button, on/off state

### Control Constraints
- Minimum touch target: 48dp × 48dp
- Focus navigation: Logical tab order, D-pad compatible
- Accessibility: contentDescription on all interactive elements
- Reduced motion: Instant state changes, no auto-animation

## Mini-Player Design

### Collapsed State
- Bottom app bar position
- Album artwork: circular clip, fills width constraint
- Play/pause: central button
- Track title: single line, ellipsized
- Expandchevron: icon button, expands to full screen

### Expanded State
- Full height available
- Artwork: left side, 1:1 aspect ratio, 200dp minimum
- Track info: title, artist, progress timeline
- Controls: seek, previous, play/pause, next
- Progress timeline: seek bar with current position

### Transitions
- Collapse/expand: 200ms, ease-out
- Artwork morph: maintain aspect ratio, animate size change
- Content: fade/in slide from collapsed position

## Queue UI

### Queue List
- Draggable reorder handles (left side)
- Swipe-to-remove (right side)
- Compact track info: title + artist + duration
- Add from search: FAB or floating button

### Queue Empty State
- Illustration: minimal audio waveform or note icon
- CTA: "Add songs" or "Browse library"
- Subtle secondary text: "Drag tracks here to add"

### Queue Controls
- "Clear queue" action
- "Play next" vs "Play last" semantics
- Smart shuffle integration

## Bottom Sheets

### Sheet Surface
- Background: rgba(0,0,0,0.3) backdrop blur
- Drag handle: pill, 36dp × 8dp, centered top
- Max height: 70% of screen, min: 320dp
- Animation: 300ms, cubic-bezier(0.4, 0, 0.2, 1)

### Sheet Variants
- **Mini player sheet**: Artwork + controls + track info
- **Full queue sheet**: Scrollable list + mini player at bottom
- **Settings sheet**: Form fields, toggles, actions

## Animations

### Playback Animations
- **Seek bar**: Progress fill animation, thumb movement
- **Progress display**: Current position tween
- **Track transition**: Fade between tracks, optional crossfade

### State Animations
- **Button toggle**: Scale 1.0 → 0.95 → 1.0 on press (40ms)
- **FAB entrance**: 200ms fade slide up
- **Bottom sheet**: 300ms slide up from keyboard height
- **List entry**: Staggered 50ms delay from top

### Reduced Motion
- Skip all non-essential animations
- Progress updates: instant position, no smooth transition
- Button presses: instant state change
- Transitions: disable motion reduction pref

## Accessibility

### Required Features
- **contentDescription** on all ImageView/Canvas elements
- **talkBackDescriptions** on interactive Compose elements
- **TalkBack focus**: logical traversal order
- **Content scaling**: works with font size scaling up to 200%
- **Contrast**: AA for normal text, AAA for large text
- **Touch target**: minimum 48dp × 48dp

### Color Contrast
- Text on surface: minimum 4.5:1 contrast (AA)
- Large text: 3:1 contrast (AA)
- UI elements: 3:1 contrast minimum
- Accent on neutral: 3:1 minimum, 4.5:1 preferred

### Semantic Tagging
- `play` → play action
- `pause` → pause action
- `skip-next` → next track action
- `skip-previous` → previous track action
- `seek` → seek to position action

## Responsive Android Layouts

### Tablet (width > 600dp)
- Two-column track list
- Wider mini-player
- Sidebar in library screen
- Expanded album artwork

### Wear OS (optional, not V1)
- Glance: current track, playback controls
- Small scale: use wearable-compatible dimensions

### Foldable
- Seamless continuity across fold
- Artwork adapts to both halves
- Controls always accessible

## Loading and Empty States

### Loading States
- **Skeleton pattern**: Gray gradient rectangles matching component hierarchy
- **Progress indicator**: Determinate or indeterminate based on operation
- **Artwork placeholder**: Initials in circle, color from album palette
- **Duration**: "0:00" placeholder

### Empty States
- **No tracks**: "No tracks added" with CTA
- **Search no results**: "Nothing found" with search refinement
- **Queue empty**: "Queue is empty" with add action
- **Artwork missing**: Default silhouette, retry

### Skeleton Anatomy
- Single line: width 100%, height 12dp
- Text line: width 70%, height 16dp
- Image: square, height 48dp, gradient overlay
- List item: height 72dp, full width

## Design Tokens (Android Resources)

### colors.xml
```xml
<color name="surface">...</color>
<color name="on_surface">...</color>
<color name="primary">...</color>
<color name="primary_container">...</color>
<color name="secondary_accent">...</color>
```

### dimens.xml
```xml
<dimen name="app_horizontal_padding">24dp</dimen>
<dimen name="card_padding">16dp</dimen>
<dimen="timeline_track_height">2dp</dimen>
<dimen name="timeline_thumb_diameter">24dp</dimen>
<dimen name="fab_size">56dp</dimen>
```

### strings.xml (snake_case)
```xml
<string name="play">Play</string>
<string name="pause">Pause</string>
<string name="next">Next</string>
<string name="previous">Previous</string>
<string name="repeat">Repeat</string>
<string name="shuffle">Shuffle</string>
```

## Integration with Existing Architecture

- All theming must come from `MoosicHTheme` (integrator-owned)
- Repository pattern separates business logic from UI
- ViewModels expose `StateFlow<UiState>` 
- Composable functions in `core/designsystem/component/`
- No KMP, iOS, or shared modules
- Preserve all 34 existing unit tests

## Usage

```kotlin
// Example: Using the design tokens in a composable
@Composable
fun TrackRow(track: Track, onSelect: () -> Unit) {
    MaterialTheme {
        Text(
            text = track.title,
            typography = MaterialTheme.typography.h6,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
```

## Review Process

When modifying UI, the MoosicH design skill will:

1. Inspect existing implementation
2. Understand screen purpose
3. Establish visual direction per MoosicH philosophy
4. Plan component hierarchy
5. Implement native Compose components
6. Review typography and spacing against tokens
7. Review colors against MoosicHTheme
8. Check album artwork treatment
9. Verify animations and interactions
10. Test different screen sizes
11. Run Android build verification
12. Fix visual and functional defects

Use Unslop-inspired critique to identify generic or unfinished UI.
Use Hallmark-inspired visual direction to maintain distinctive design.
