package com.moosich.player.model

/** Opaque sRGB ARGB colors. A local font grant is private to the device and never exported. */
data class SkinConfig(
    val id: String,
    val name: String,
    val backgroundColor: Long,
    val surfaceColor: Long,
    val accentColor: Long,
    val primaryTextColor: Long,
    val secondaryTextColor: Long,
    val cornerRadiusDp: Float,
    val artworkShape: ArtworkShape,
    val visualizerStyle: VisualizerStyle,
    val isBuiltIn: Boolean = false,
    val layout: PlayerLayout = PlayerLayout.MINIMAL,
    val primaryColor: Long = accentColor,
    val secondaryColor: Long = secondaryTextColor,
    val type: SkinType = SkinType.SANS,
    val buttons: ButtonStyle = ButtonStyle.ROUND,
    val progress: ProgressStyle = ProgressStyle.LINE,
    val motion: Boolean = true,
    val gradient: Boolean = false,
    val spacingDp: Int = 16,
    val border: Boolean = false,
    val shadow: Boolean = false,
    val localFont: String? = null,
    val colorMode: ColorMode = ColorMode.AUTO,
    val blendPercent: Int = 50,
    val lockedColors: Set<PaletteRole> = emptySet(),
    val titleType: SkinType? = null,
    val artistType: SkinType? = null,
    val timeType: SkinType? = null,
    val lyricType: SkinType? = null,
    val arrangement: ArrangementStyle = ArrangementStyle.DEFAULT,
    val largeControls: Boolean = false,
    val shortcuts: List<Shortcut> = emptyList(),
    val miniStyle: MiniStyle = MiniStyle.AUTO,
    val density: Int = 24,
    val sensitivity: Int = 100,
    val stroke: Int = 100,
    val artScale: Int = 100,
    val backdrop: Backdrop = Backdrop.DEFAULT
)

enum class ArtworkShape { SQUARE, ROUNDED, CIRCLE }
enum class VisualizerStyle { BAR, WAVE, CIRCLE, NONE }
enum class PlayerLayout { COMPACT, IMMERSIVE, SPECTRUM, HARDWARE, MINIMAL, ASYMMETRIC, SPINDLE, VERSE, SETLIST }
enum class SkinType { SANS, MONO, SERIF, CONDENSED }
enum class ButtonStyle { ROUND, KEY, OUTLINE }
enum class ProgressStyle { LINE, SEGMENTS, NEEDLE }

enum class ColorMode { AUTO, FIXED, ARTWORK, BLEND }
enum class PaletteRole { BACKGROUND, SURFACE, PRIMARY, SECONDARY, ACCENT, TEXT, MUTED }
enum class ArrangementStyle { DEFAULT, TITLE_FIRST, CONTROLS_FIRST, LOW_CONTROLS }
enum class Shortcut { QUEUE, LYRICS, AUDIO, VISUALIZER, STOP_AFTER, SPEED }
enum class MiniStyle { AUTO, COMPACT, EXPANDED, FLOATING }
enum class Backdrop { DEFAULT, BLACK, SOLID, TINTED, SOFT }
