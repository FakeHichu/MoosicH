package com.moosich.player.core.theme.material

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

internal enum class IconButtonSize(val face: Dp, val icon: Dp) {
    COMPACT(36.dp, 18.dp), REGULAR(44.dp, 22.dp), LARGE(56.dp, 26.dp), HERO(72.dp, 32.dp);

    val target = maxOf(face, Dimensions.target)
}

internal enum class IconEmphasis { PRIMARY, GLASS, GHOST, TONAL }

internal typealias IconButtonStyle = ControlStyle

/**
 * Supply the policy for the actual parent. Only pass backing for a known opaque
 * field or the predicted interior of a material that is actually painted.
 */
@Immutable
internal data class ControlStyle(
    val emphasis: IconEmphasis = IconEmphasis.GLASS,
    val decision: RenderDecision = RenderDecision(RenderTier.LITE, forceOpaque = true),
    val backing: Color = Color.Unspecified,
    val accent: Color = Color.Unspecified,
    val variant: MaterialVariant = MaterialVariant.FROST,
    val ambient: Color? = null
) {
    fun resolve(scheme: ColorScheme, enabled: Boolean = true): IconFace {
        val known = backing.isSpecified && backing.alpha == 1f
        val parent = if (known) backing else scheme.background
        val pigment = if (accent.isSpecified) accent.compositeOver(parent) else scheme.tertiary
        val ghost = emphasis == IconEmphasis.GHOST && known && !decision.forceOpaque
        if (emphasis == IconEmphasis.GLASS || (emphasis == IconEmphasis.GHOST && !ghost)) {
            val material = variant.resolve(scheme, decision, backing, ambient)
            return IconFace(material.fill, material.predictedSurface, material.primaryText, material).forState(enabled)
        }
        val fill = when (emphasis) {
            IconEmphasis.PRIMARY -> if (enabled) {
                adjust(pigment, parent.ink()) { contrast(it, parent) >= 4.5f }
            } else scheme.surfaceVariant.copy(alpha = 1f)
            IconEmphasis.TONAL -> pigment.copy(alpha = .22f).compositeOver(parent)
            else -> Color.Transparent
        }
        val interior = if (ghost) parent else fill
        val icon = when (emphasis) {
            IconEmphasis.PRIMARY -> interior.ink()
            IconEmphasis.TONAL -> readable(pigment, interior)
            else -> readable(scheme.onSurface, interior)
        }
        return IconFace(fill, interior, icon).forState(enabled)
    }

    private fun IconFace.forState(enabled: Boolean) = if (enabled) this else
        copy(icon = interior.ink().copy(alpha = .38f).compositeOver(interior))

    private fun readable(color: Color, background: Color) =
        adjust(color, background.ink()) { contrast(it, background) >= 4.5f }
}

@Immutable
internal data class IconFace(
    val fill: Color,
    val interior: Color,
    val icon: Color,
    val glass: ResolvedFrost? = null
)
