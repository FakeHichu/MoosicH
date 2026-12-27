package com.moosich.player.model

/**
 * Dynamic player colors extracted from album artwork.
 *
 * Color values are stored as ARGB Long values, consistent with SkinConfig.
 * Scoped exclusively to PlayerScreen via CompositionLocal.
 * When no artwork is available or palette extraction fails, the global skin
 * accent color is used as fallback.
 *
 * @param accent Accent color for UI elements (seek bar, buttons, etc.)
 * @param onAccent Contrast color for text/overlays on the accent
 * @param background Background color for the player screen
 */
data class PlayerColors(
    val accent: Long,
    val onAccent: Long,
    val background: Long
)
