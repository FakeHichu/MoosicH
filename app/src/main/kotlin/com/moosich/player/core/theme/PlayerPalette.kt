package com.moosich.player.core.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import com.moosich.player.model.*

internal data class PlayerColors(val scheme: ColorScheme, val top: Color)

internal fun contrast(a: Color, b: Color): Float {
    val x = a.luminance() + .05f
    val y = b.luminance() + .05f
    return maxOf(x, y) / minOf(x, y)
}

// Keep the closest usable shade along the line to a known readable endpoint.
internal inline fun adjust(color: Color, endpoint: Color, usable: (Color) -> Boolean): Color {
    if (usable(color)) return color
    var low = 0f
    var high = 1f
    var best = endpoint
    repeat(10) {
        val mid = (low + high) / 2
        val candidate = lerp(color, endpoint, mid)
        if (usable(candidate)) {
            high = mid
            best = candidate
        } else low = mid
    }
    return best
}

internal fun playerColors(skin: SkinConfig, artwork: Color?): PlayerColors {
    val c = scheme(skin)
    val cover = artwork?.takeIf { it.isSpecified && it.alpha > 0f }?.compositeOver(c.background)
    val amount = when (skin.colorMode) {
        ColorMode.AUTO, ColorMode.FIXED -> 0f
        ColorMode.ARTWORK -> 1f
        ColorMode.BLEND -> skin.blendPercent.coerceIn(0, 100) / 100f
    }
    fun blend(role: PaletteRole, base: Color, strength: Float): Color =
        if (cover == null || amount == 0f || role in skin.lockedColors) base
        else lerp(base, cover, strength * amount)

    val auto = skin.colorMode == ColorMode.AUTO && cover != null
    val tint = when {
        auto -> requireNotNull(cover)
        else -> blend(PaletteRole.ACCENT, c.tertiary, 1f)
    }
    val legacyAccent = auto && skin.layout in listOf(PlayerLayout.IMMERSIVE, PlayerLayout.MINIMAL)
    val accent = when {
        PaletteRole.ACCENT in skin.lockedColors -> c.tertiary
        legacyAccent -> lerp(tint, c.onBackground, .35f)
        else -> blend(PaletteRole.ACCENT, c.tertiary, 1f)
    }
    val bg = when (skin.backdrop) {
        Backdrop.BLACK -> Color.Black
        Backdrop.TINTED -> if (PaletteRole.BACKGROUND in skin.lockedColors) c.background
            else lerp(c.background, tint, .22f)
        else -> blend(PaletteRole.BACKGROUND, c.background, .12f)
    }
    val ink = bg.ink()
    fun backing(color: Color) = adjust(color, bg) { contrast(it, ink) >= 4.5f }
    val opacity = when {
        PaletteRole.BACKGROUND in skin.lockedColors -> 0f
        skin.backdrop == Backdrop.SOFT -> .45f
        skin.backdrop != Backdrop.DEFAULT -> 0f
        skin.gradient -> .32f
        auto -> .1f
        else -> 0f
    }
    // A channel-wise lower bound also protects the middle of light gradients.
    fun darkest(top: Color) = Color(minOf(bg.red, top.red), minOf(bg.green, top.green), minOf(bg.blue, top.blue))
    val top = adjust(lerp(bg, tint, opacity), bg) {
        contrast(if (ink == Color.Black) darkest(it) else it, ink) >= 4.5f
    }
    val surface = backing(blend(PaletteRole.SURFACE, c.surface, .18f))
    val primaryContainer = backing(c.primaryContainer)
    val secondaryContainer = backing(c.secondaryContainer)
    val backgrounds = listOf(bg, top, darkest(top), surface, primaryContainer, secondaryContainer)
    fun readable(color: Color) = adjust(color, ink) { candidate ->
        backgrounds.all { contrast(candidate, it) >= 4.5f }
    }
    val fg = readable(blend(PaletteRole.TEXT, c.onBackground, .08f))
    val muted = readable(blend(PaletteRole.MUTED, c.onSurfaceVariant, .15f))
    val primary = readable(blend(PaletteRole.PRIMARY, c.primary, .8f))
    val secondary = readable(blend(PaletteRole.SECONDARY, c.secondary, .5f))
    val tertiary = readable(accent)
    return PlayerColors(c.copy(
        background = bg, surface = surface, onBackground = fg, onSurface = fg, onSurfaceVariant = muted,
        primary = primary, onPrimary = primary.ink(), secondary = secondary, onSecondary = secondary.ink(),
        tertiary = tertiary, onTertiary = tertiary.ink(), primaryContainer = primaryContainer,
        secondaryContainer = secondaryContainer, onPrimaryContainer = fg, onSecondaryContainer = fg,
        outline = muted
    ), top)
}

@Composable
fun PlayerPalette(skin: SkinConfig, artworkTint: Color?, content: @Composable () -> Unit) {
    val (colors, top) = remember(skin, artworkTint) { playerColors(skin, artworkTint) }
    val background = remember(top, colors.background) {
        Brush.verticalGradient(listOf(top, colors.background))
    }
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
            Box(Modifier.background(background)) { content() }
        }
    }
}
