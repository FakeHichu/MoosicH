package com.moosich.player.core.theme.material

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Shared material fractions with the original Frost defaults. Each fraction is in [0, 1], inclusive.
 * [opacity] controls fill coverage, [ambientInfluence] mixes environmental color into
 * the theme surface, and [edgeIntensity] sets the alpha of the perimeter highlight.
 */
@Immutable
internal data class Frost(
    val opacity: Float = .84f,
    val ambientInfluence: Float = .08f,
    val edgeIntensity: Float = .16f
) {
    init {
        require(opacity in 0f..1f) { "Opacity must be in [0, 1]" }
        require(ambientInfluence in 0f..1f) { "Ambient influence must be in [0, 1]" }
        require(edgeIntensity in 0f..1f) { "Edge intensity must be in [0, 1]" }
    }
}

/** Draw [fill] once. [predictedSurface] is the resulting interior, not another layer. */
@Immutable
internal data class ResolvedFrost(
    val fill: Color,
    val predictedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val edgeHighlight: Color,
    val edgeEnd: Color? = null
)
