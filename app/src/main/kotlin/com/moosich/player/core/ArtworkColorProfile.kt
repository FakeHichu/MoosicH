package com.moosich.player.core

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs

/** Theme-independent opaque sRGB candidates. Brightness is mean relative luminance. */
@Immutable
internal data class ArtworkColorProfile(
    val dominant: Color,
    val secondary: Color?,
    val accent: Color,
    val brightness: Float,
    val chroma: Float
) {
    val monochrome: Boolean get() = chroma < .045f
}

private const val MAX_SIDE = 64
private const val BINS = 512 // three high bits per sRGB channel
private const val MIN_COVERAGE = .01f
private const val MIN_SUPPORT = .04f
private const val MIN_DISTANCE = .15f

internal val Color.chroma: Float get() = maxOf(red, green, blue) - minOf(red, green, blue)

/**
 * Read straight ARGB at cell centers on an aspect-preserving grid. The outer
 * band has quarter weight to limit the influence of frames. No resized bitmap.
 */
internal fun analyzeArtwork(width: Int, height: Int, pixel: (Int, Int) -> Int): ArtworkColorProfile? {
    if (width <= 0 || height <= 0) return null
    val longest = maxOf(width, height, MAX_SIDE)
    fun cells(size: Int) = maxOf(1, ((size.toLong() * MAX_SIDE + longest / 2) / longest).toInt())
    fun center(i: Int, size: Int, count: Int) = ((2 * i + 1) * size.toLong() / (2 * count)).toInt()
    val columns = cells(width)
    val rows = cells(height)
    val weights = IntArray(BINS)
    val reds = IntArray(BINS)
    val greens = IntArray(BINS)
    val blues = IntArray(BINS)
    var total = 0
    var possible = 0
    for (y in 0 until rows) {
        val sy = center(y, height, rows)
        for (x in 0 until columns) {
            val argb = pixel(center(x, width, columns), sy)
            val border = minOf(x, columns - 1 - x) < columns / 16 || minOf(y, rows - 1 - y) < rows / 16
            val area = if (border) 1 else 4
            possible += area * 255
            val weight = (argb ushr 24) * area
            if (weight == 0) continue
            val r = (argb ushr 16) and 255
            val g = (argb ushr 8) and 255
            val b = argb and 255
            val bin = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
            weights[bin] += weight
            reds[bin] += r * weight
            greens[bin] += g * weight
            blues[bin] += b * weight
            total += weight
        }
    }
    if (total < possible * MIN_COVERAGE) return null

    // Ascending bin order breaks ties independently of pixel traversal order.
    fun color(i: Int): Color {
        val w = weights[i]
        fun channel(sum: Int) = (sum + w / 2) / w
        return Color(channel(reds[i]), channel(greens[i]), channel(blues[i]))
    }
    val dominant = color(weights.indices.maxBy { weights[it] })
    var secondary: Color? = null
    var accent = dominant
    var secondaryScore = 0f
    var accentScore = 0f
    var brightness = 0f
    var chroma = 0f
    for (i in weights.indices) {
        if (weights[i] == 0) continue
        val fraction = weights[i].toFloat() / total
        val candidate = color(i)
        val luminance = candidate.luminance()
        brightness += fraction * luminance
        chroma += fraction * candidate.chroma
        if (fraction < MIN_SUPPORT) continue
        val distance = maxOf(abs(candidate.red - dominant.red), abs(candidate.green - dominant.green),
            abs(candidate.blue - dominant.blue))
        val distinct = fraction * distance
        if (distance >= MIN_DISTANCE && distinct > secondaryScore) {
            secondary = candidate
            secondaryScore = distinct
        }
        // Prefer supported chromatic midtones over isolated highlights.
        val emphasis = candidate.chroma * (.5f + fraction) * (1f - abs(luminance - .5f))
        if (emphasis > accentScore) {
            accent = candidate
            accentScore = emphasis
        }
    }
    return ArtworkColorProfile(dominant, secondary, accent, brightness.coerceIn(0f, 1f), chroma.coerceIn(0f, 1f))
}
