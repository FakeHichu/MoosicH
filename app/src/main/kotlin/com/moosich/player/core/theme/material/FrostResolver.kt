package com.moosich.player.core.theme.material

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

private const val TEXT_CONTRAST = 4.5f
private const val PREFERRED_PRIMARY_CONTRAST = 7f

/** All tiers use native drawing. The policy controls whether the backing is usable. */
internal fun MaterialVariant.resolve(
    scheme: ColorScheme,
    decision: RenderDecision,
    backing: Color = Color.Unspecified,
    ambient: Color? = null
): ResolvedFrost = defaults.resolveMaterial(
    this, scheme, backing, ambient, forceOpaque = !decision.canUse(RenderFeature.TRANSLUCENCY)
)

/**
 * Resolve against MoosicH's opaque sRGB theme. [ambient] is an optional tint, never
 * evidence of the actual color behind text. Supply [backing] only for a known uniform
 * opaque background. For images, gradients or uncertain rendering use [forceOpaque]
 * or omit the backing. Opaque mode drops atmospheric tint and preserves OLED black
 * when the theme background is black.
 *
 * Both text colors meet 4.5:1 on the predicted interior. A renderer must keep edge
 * lighting outside text and re-evaluate contrast if it changes the compositing.
 */
internal fun Frost.resolve(
    scheme: ColorScheme,
    backing: Color = Color.Unspecified,
    ambient: Color? = null,
    forceOpaque: Boolean = false
): ResolvedFrost = resolveMaterial(MaterialVariant.FROST, scheme, backing, ambient, forceOpaque)

private fun Frost.resolveMaterial(
    variant: MaterialVariant,
    scheme: ColorScheme,
    backing: Color,
    ambient: Color?,
    forceOpaque: Boolean
): ResolvedFrost {
    val opaque = forceOpaque || !backing.isSpecified || backing.alpha != 1f
    val base = scheme.surface.copy(alpha = 1f)
    val surface = if (variant.tint.alpha == 0f) base else variant.tint.compositeOver(base)
    val fill = if (opaque) {
        if (scheme.background == Color.Black) Color.Black else surface
    } else {
        val tint = if (ambient != null && ambient.isSpecified && ambient.alpha > 0f) {
            ambient.copy(alpha = ambient.alpha * ambientInfluence).compositeOver(surface)
        } else surface
        tint.copy(alpha = opacity)
    }
    val predicted = if (opaque) fill else fill.compositeOver(backing)
    val ink = predicted.ink()
    fun readable(text: Color) = adjust(text.compositeOver(predicted), ink) {
        contrast(it, predicted) >= TEXT_CONTRAST
    }
    // A light material on a dark theme (or vice versa) can push both roles to
    // the same contrast threshold. Give the primary role the stronger endpoint.
    val primary = if (variant != MaterialVariant.FROST && contrast(scheme.onSurface, predicted) < PREFERRED_PRIMARY_CONTRAST) {
        ink
    } else readable(scheme.onSurface)
    return ResolvedFrost(
        fill, predicted, primary, readable(scheme.onSurfaceVariant),
        variant.edgeStart.copy(alpha = edgeIntensity),
        variant.edgeEnd?.copy(alpha = edgeIntensity)
    )
}
