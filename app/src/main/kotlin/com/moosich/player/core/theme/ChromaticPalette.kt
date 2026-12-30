package com.moosich.player.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.moosich.player.core.ArtworkColorProfile
import com.moosich.player.core.chroma
import com.moosich.player.model.*

/** Environmental candidates only. Text and control contrast remain the renderer's responsibility. */
@Immutable
internal data class ChromaticPalette(
    val backgroundBase: Color,
    val ambientPrimary: Color,
    val ambientSecondary: Color,
    val accentCandidate: Color,
    val materialTint: Color?
)

// Provisional sRGB midrange and channel-span limits. Preserve hue within the available gamut.
private const val MIN_TONE = .22f
private const val MAX_TONE = .78f
private const val PRIMARY_SPAN = .54f
private const val SECONDARY_SPAN = .38f
private const val ACCENT_SPAN = .62f
private const val TONE_STEP = .16f

private val Color.midpoint get() = (maxOf(red, green, blue) + minOf(red, green, blue)) / 2

private fun Color.tone(target: Float, span: Float, neutral: Boolean): Color {
    val mid = target.coerceIn(MIN_TONE, MAX_TONE)
    if (neutral || chroma == 0f) return Color(mid, mid, mid)
    val scale = minOf(1f, span / chroma, 2 * minOf(mid, 1 - mid) / chroma)
    fun channel(value: Float) = (mid + (value - midpoint) * scale).coerceIn(0f, 1f)
    return Color(channel(red), channel(green), channel(blue))
}

private fun blend(from: Color, to: Color, fraction: Float) = when (fraction) {
    0f -> from
    1f -> to
    else -> lerp(from, to, fraction)
}

/**
 * Supply an already computed profile or a lazy cache lookup on a worker thread.
 * Fixed, zero-blend and fully locked environments never invoke the supplier.
 * Use the original skin scheme with materialTint as the single ambient input.
 */
internal fun chromaticPalette(skin: SkinConfig, profile: () -> ArtworkColorProfile?): ChromaticPalette {
    val background = if (skin.backdrop == Backdrop.BLACK) Color.Black else Color(skin.backgroundColor)
    val primary = Color(skin.primaryColor)
    val secondary = Color(skin.secondaryColor)
    val accent = Color(skin.accentColor)
    fun fallback() = ChromaticPalette(background, primary, secondary, accent, null)

    val auto = skin.colorMode == ColorMode.AUTO
    val amount = when (skin.colorMode) {
        ColorMode.FIXED -> 0f
        ColorMode.BLEND -> skin.blendPercent.coerceIn(0, 100) / 100f
        ColorMode.AUTO, ColorMode.ARTWORK -> 1f
    }
    if (amount == 0f) return fallback()
    val locks = skin.lockedColors
    val adaptBase = background != Color.Black && PaletteRole.BACKGROUND !in locks &&
        (!auto || skin.backdrop == Backdrop.TINTED)
    val adaptPrimary = !auto && PaletteRole.PRIMARY !in locks
    val adaptSecondary = !auto && PaletteRole.SECONDARY !in locks
    val adaptAccent = PaletteRole.ACCENT !in locks &&
        (!auto || skin.layout == PlayerLayout.MINIMAL || skin.layout == PlayerLayout.IMMERSIVE)
    val adaptSurface = PaletteRole.SURFACE !in locks
    if (!adaptBase && !adaptPrimary && !adaptSecondary && !adaptAccent && !adaptSurface) return fallback()
    val art = profile() ?: return fallback()

    val first = art.dominant.tone(art.dominant.midpoint, PRIMARY_SPAN, art.monochrome)
    val other = art.secondary ?: art.dominant
    val nextTone = if (art.secondary == null) {
        first.midpoint + if (art.brightness < .5f) TONE_STEP else -TONE_STEP
    } else other.midpoint.coerceIn(first.midpoint - TONE_STEP, first.midpoint + TONE_STEP)
    val second = other.tone(nextTone, SECONDARY_SPAN, art.monochrome)
    val emphasis = art.accent.tone(art.accent.midpoint, ACCENT_SPAN, art.monochrome)
    val baseWeight = if (skin.backdrop == Backdrop.TINTED) .22f else .12f
    val base = blend(background, first, baseWeight)
    val adaptedBase = if (art.monochrome) Color(base.midpoint, base.midpoint, base.midpoint) else base
    return ChromaticPalette(
        backgroundBase = if (adaptBase) blend(background, adaptedBase, amount) else background,
        ambientPrimary = if (adaptPrimary) blend(primary, first, amount) else primary,
        ambientSecondary = if (adaptSecondary) blend(secondary, second, amount) else secondary,
        accentCandidate = if (adaptAccent) blend(accent, emphasis, amount) else accent,
        // Frost applies the variant strength once, multiplied by this blend weight.
        materialTint = if (adaptSurface) first.copy(alpha = amount) else null
    )
}
