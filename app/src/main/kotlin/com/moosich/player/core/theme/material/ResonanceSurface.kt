package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import com.moosich.player.core.Dimensions

/**
 * Draws the resolved fill once over the caller's backing. predictedSurface already
 * includes that backing and is only a contrast prediction. Resolve opaque for images.
 *
 * Content inherits primaryText. Use material.secondaryText for supporting labels.
 * Callers own custom color contrast and content insets for the rim and curved corners.
 */
@Composable
internal fun ResonanceSurface(
    material: ResolvedFrost,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable () -> Unit
) {
    val edge = material.edgeHighlight
    val end = material.edgeEnd
    val frame = if (edge.alpha == 0f) modifier else {
        val rim = remember(edge, end) {
            if (end == null) Brush.verticalGradient(listOf(edge, edge.copy(alpha = 0f)))
            else Brush.horizontalGradient(listOf(edge, end))
        }
        modifier.border(Dimensions.fine / 2, rim, shape)
    }
    CompositionLocalProvider(LocalContentColor provides material.primaryText) {
        Box(frame.clip(shape).background(material.fill)) {
            content()
        }
    }
}
