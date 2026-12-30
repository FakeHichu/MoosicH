package com.moosich.player.core.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.moosich.player.core.theme.material.BackgroundReliability

/**
 * Static artwork illumination. The long-axis fade joins adjacent solid base regions.
 * Reserve the whole field for decoration or use opaque surfaces above it.
 */
internal fun Modifier.resonanceBackground(field: Atmosphere): Modifier {
    if (field.reliability == BackgroundReliability.KNOWN_UNIFORM) return background(field.base)
    return drawWithCache {
        val wide = size.width > size.height
        val length = size.maxDimension
        val breadth = size.minDimension
        fun light(color: Color, across: Float, along: Float, spread: Float): Brush {
            val center = if (wide) Offset(along * length, across * breadth)
                else Offset(across * breadth, along * length)
            return Brush.radialGradient(
                0f to color,
                .44f to color.copy(alpha = color.alpha * .68f),
                .80f to color.copy(alpha = color.alpha * .12f),
                1f to color.copy(alpha = 0f),
                center = center, radius = ((breadth + length) * spread).coerceAtLeast(1f)
            )
        }
        val primary = field.primary?.let { light(it, .17f, .27f, .39f) }
        val secondary = field.secondary?.let { light(it, .91f, .55f, .32f) }
        val base = field.base
        val clear = base.copy(alpha = 0f)
        val fade = Brush.linearGradient(
            .01f to base, .055f to base.copy(alpha = .90f), .125f to base.copy(alpha = .50f),
            .195f to base.copy(alpha = .10f), .24f to clear, .51f to clear,
            .63f to base.copy(alpha = .13f), .84f to base.copy(alpha = .87f), .99f to base,
            end = if (wide) Offset(length, 0f) else Offset(0f, length)
        )
        onDrawBehind {
            drawRect(base)
            if (primary != null) drawRect(primary)
            if (secondary != null) drawRect(secondary)
            drawRect(fade)
        }
    }
}
