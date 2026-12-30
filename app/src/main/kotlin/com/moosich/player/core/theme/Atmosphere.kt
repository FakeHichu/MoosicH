package com.moosich.player.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.moosich.player.core.theme.material.*

/**
 * Paint [uniform] in a separate layout region spanning the entire content footprint.
 * The illuminated field itself is never evidence of a uniform backing, even near a fade.
 */
@Immutable
internal data class Atmosphere(
    val base: Color,
    val primary: Color?,
    val secondary: Color?,
    val materialTint: Color?
) {
    val uniform get() = copy(primary = null, secondary = null)
    val reliability get() = if (primary == null && secondary == null) BackgroundReliability.KNOWN_UNIFORM
        else BackgroundReliability.UNRELIABLE

    /** Only for a surface directly on this painted field, with no intervening content. */
    fun material(variant: MaterialVariant, scheme: ColorScheme, decision: RenderDecision): ResolvedFrost {
        val backing = if (reliability == BackgroundReliability.KNOWN_UNIFORM) base else Color.Unspecified
        return variant.resolve(scheme, decision, backing, materialTint)
    }
}

// Provisional peak opacities. Bright pigments need less energy on dark canvases.
internal fun ChromaticPalette.atmosphere(tier: RenderTier): Atmosphere {
    val base = backgroundBase.copy(alpha = 1f)
    val solid = Atmosphere(base, null, null, materialTint)
    if (tier == RenderTier.BATTERY_SAVER) return solid
    val oled = base == Color.Black
    val light = base.luminance() > .4f
    fun illumination(color: Color, weight: Float): Color? {
        if (color.alpha == 0f || color.copy(alpha = 1f) == base) return null
        val strength = when {
            oled -> .24f
            light -> .29f
            else -> .66f - .32f * color.luminance()
        }
        return color.copy(alpha = color.alpha * strength * weight)
    }
    return solid.copy(
        primary = illumination(ambientPrimary, 1f),
        secondary = if (tier == RenderTier.LITE || oled || ambientSecondary == ambientPrimary) null
            else illumination(ambientSecondary, .68f)
    )
}
