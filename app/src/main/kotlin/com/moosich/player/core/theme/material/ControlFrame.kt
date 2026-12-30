package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

/** The content determines the size. Edges and interaction feedback never remeasure the label. */
@Composable
internal fun ControlFrame(
    modifier: Modifier, style: ControlStyle, enabled: Boolean, shape: Shape,
    source: InteractionSource, content: @Composable BoxScope.(IconFace) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val face = remember(style, scheme, enabled) { style.resolve(scheme, enabled) }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val primary = style.emphasis == IconEmphasis.PRIMARY
    val fill = face.fill
    val subtle = style.backing.isSpecified && style.backing.alpha == 1f &&
        contrast(face.interior, style.backing) < 1.3f
    Box(modifier, contentAlignment = Alignment.Center) {
        val frame = Modifier.matchParentSize()
        val feedback: @Composable () -> Unit = {
            if (enabled && (pressed || focused)) {
                val ring = if (pressed) {
                    Modifier.padding(2.dp).border(3.dp, face.icon.copy(alpha = .44f), shape)
                } else Modifier.padding(3.dp).border(2.dp, face.icon, shape)
                Spacer(Modifier.fillMaxSize().then(ring))
            }
        }
        if (face.glass != null) {
            val edge = if (subtle && style.variant != MaterialVariant.MATTE) {
                frame.border(1.dp, face.icon.copy(alpha = .19f), shape)
            } else frame
            ResonanceSurface(face.glass, edge, shape, feedback)
        } else {
            val edge = when {
                primary && enabled -> {
                    // A narrow bevel leaves the content on the resolved solid color.
                    val brush = remember(fill) {
                        val light = MaterialVariant.FROST.edgeStart
                        Brush.verticalGradient(listOf(light.copy(alpha = .50f),
                            fill.copy(alpha = 0f), light.ink().copy(alpha = .30f)))
                    }
                    frame.border(2.dp, brush, shape)
                }
                style.emphasis == IconEmphasis.TONAL && subtle ->
                    frame.border(1.dp, face.icon.copy(alpha = .18f), shape)
                else -> frame
            }
            Box(edge.clip(shape).background(fill)) { feedback() }
        }
        content(face)
    }
}
