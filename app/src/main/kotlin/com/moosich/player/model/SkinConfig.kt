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
    val localFont: String? = null
)

enum class ArtworkShape { SQUARE, ROUNDED, CIRCLE }
enum class VisualizerStyle { BAR, WAVE, CIRCLE, NONE }
enum class PlayerLayout { COMPACT, IMMERSIVE, SPECTRUM, HARDWARE, MINIMAL, ASYMMETRIC }
enum class SkinType { SANS, MONO, SERIF, CONDENSED }
enum class ButtonStyle { ROUND, KEY, OUTLINE }
enum class ProgressStyle { LINE, SEGMENTS, NEEDLE }
