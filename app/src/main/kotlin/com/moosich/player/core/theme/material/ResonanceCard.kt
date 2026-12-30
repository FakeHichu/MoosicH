package com.moosich.player.core.theme.material

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

internal enum class CardTreatment { GLASS, TONAL, OPAQUE, UNCONTAINED }

internal object CardGeometry {
    val hero = RoundedCornerShape(28.dp)
    val utility = RoundedCornerShape(20.dp)
    val albumArt = RoundedCornerShape(18.dp)
    val trackArt = RoundedCornerShape(12.dp)
    val standard = Dimensions.inset
    val compact = 12.dp
    val section = 28.dp
}

@Immutable
internal data class CardStyle(
    val treatment: CardTreatment = CardTreatment.GLASS,
    val variant: MaterialVariant = MaterialVariant.FROST,
    val decision: RenderDecision = RenderDecision(RenderTier.LITE, forceOpaque = true),
    val backing: Color = Color.Unspecified,
    val ambient: Color? = null
) {
    fun resolve(scheme: ColorScheme): ResolvedFrost {
        val known = backing.isSpecified && backing.alpha == 1f
        val canShowBacking = known && decision.canUse(RenderFeature.TRANSLUCENCY)
        if (treatment == CardTreatment.GLASS) return variant.resolve(scheme, decision, backing, ambient)
        if (treatment == CardTreatment.OPAQUE || (treatment == CardTreatment.UNCONTAINED && !canShowBacking)) {
            return variant.resolve(scheme, decision.copy(forceOpaque = true), backing)
        }

        val base = if (known) backing else scheme.surface.copy(alpha = 1f)
        val interior = if (treatment == CardTreatment.TONAL) {
            // A small tonal shift gives the surface a boundary even on Paper and true black.
            scheme.onSurface.copy(alpha = .085f).compositeOver(base)
        } else base
        fun readable(color: Color) = adjust(color.compositeOver(interior), interior.ink()) {
            contrast(it, interior) >= 4.5f
        }
        return ResolvedFrost(
            if (treatment == CardTreatment.TONAL) interior else Color.Transparent,
            interior, readable(scheme.onSurface), readable(scheme.onSurfaceVariant), Color.Transparent
        )
    }
}

/**
 * The main action owns one native clickable. Descendants with their own clickable
 * stay individually discoverable and own their own enabled state.
 */
@Composable
internal fun ResonanceCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle(),
    shape: Shape = CardGeometry.utility,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable (ResolvedFrost) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val surface = remember(style, scheme) { style.resolve(scheme) }
    if (onClick == null) {
        ResonanceSurface(surface, modifier, shape) { content(surface) }
        return
    }

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val action = modifier.sizeIn(minWidth = Dimensions.target, minHeight = Dimensions.target)
        .clickable(source, indication = null, enabled = enabled, role = Role.Button) {
            if (enabled) onClick()
        }
    val feedback = if (enabled && (focused || pressed)) {
        Modifier.border(2.dp, surface.primaryText.copy(alpha = if (focused) 1f else .58f), shape)
    } else Modifier
    ResonanceSurface(surface, action.then(feedback), shape) { content(surface) }
}
