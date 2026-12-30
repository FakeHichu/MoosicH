package com.moosich.player.core.theme.material

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink
import kotlin.math.ceil
import kotlin.math.min

internal enum class SliderStyle(val thickness: Int, val thumb: Int) {
    CLASSIC(4, 14), CAPSULE(12, 8), SEGMENTED(8, 0), PRECISION(4, 14), MINIMAL(2, 8)
}

internal val SliderInset = 12.dp

internal class SliderRail(width: Float, inset: Float) {
    val start = min(inset, width / 3)
    val end = width - start
    fun x(fraction: Float) = start + (end - start) * fraction
    fun fraction(x: Float, rtl: Boolean): Double {
        val linear = if (end > start) ((x - start) / (end - start)).coerceIn(0f, 1f) else 0f
        return if (rtl) 1.0 - linear else linear.toDouble()
    }
}

internal data class SliderColors(
    val active: Color, val inactive: Color, val thumb: Color, val edge: Color, val focus: Color
)

internal fun ControlStyle.sliderColors(scheme: ColorScheme, enabled: Boolean): SliderColors {
    val material = variant.resolve(scheme, decision, backing, ambient)
    val known = backing.isSpecified && backing.alpha == 1f
    val base = if (known) backing else material.predictedSurface
    // Work on an opaque rail derived from the actual material interior.
    val rail = material.primaryText.copy(alpha = .18f).compositeOver(material.predictedSurface)
    fun readable(color: Color, adjacent: Color) = contrast(color, adjacent) >= 3f && contrast(color, base) >= 3f
    val railInk = listOf(rail.ink(), base.ink()).firstOrNull { readable(it, rail) }
    val inactive = if (railInk == null) base else rail
    val pigment = if (enabled && accent.isSpecified) accent.compositeOver(inactive)
        else if (enabled) scheme.tertiary else scheme.onSurfaceVariant.copy(alpha = .46f).compositeOver(inactive)
    val active = adjust(pigment, railInk ?: base.ink()) { readable(it, inactive) }
    val focus = adjust(material.primaryText, base.ink()) { contrast(it, base) >= 3f }
    return SliderColors(active, inactive, active.ink(), material.edgeHighlight, focus)
}

internal fun Modifier.sliderTrack(
    style: SliderStyle, colors: SliderColors, steps: Int, rtl: Boolean,
    position: State<Float>, dragging: State<Boolean>, focused: State<Boolean>
): Modifier = drawWithCache {
    val rail = SliderRail(size.width, SliderInset.toPx())
    val length = rail.end - rail.start
    val center = size.height / 2
    val thickness = min(size.height, style.thickness.dp.toPx())
    val top = center - thickness / 2
    val rounding = CornerRadius(thickness / 2)
    val outline = Path().apply { addRoundRect(RoundRect(Rect(rail.start, top, rail.end, top + thickness), rounding)) }
    val segmentCount = (length / 8.dp.toPx()).toInt().coerceIn(1, 36)
    val gap = min(3.dp.toPx(), length / segmentCount / 3)
    val segmentWidth = (length - gap * (segmentCount - 1)) / segmentCount
    val divisions = if (steps == 0) 20L else steps.toLong() + 1
    val stride = ceil(divisions / 24.0).toLong()
    val ticks = if (style == SliderStyle.PRECISION) (0L until divisions step stride).map {
        rail.x((it.toDouble() / divisions).toFloat()) to (it % (stride * 5) == 0L)
    } + (rail.end to true) else emptyList()

    onDrawBehind {
        if (length <= 0 || thickness <= 0) return@onDrawBehind
        scale(if (rtl) -1f else 1f, 1f, pivot = this.center) {
            val x = rail.x(position.value)
            val endpoint = Offset(x, center)
            if (style == SliderStyle.SEGMENTED) {
                for (index in 0 until segmentCount) {
                    val start = rail.start + index * (segmentWidth + gap)
                    val corner = CornerRadius(min(segmentWidth / 2, 2.dp.toPx()))
                    val cell = Size(segmentWidth, thickness)
                    drawRoundRect(colors.inactive, Offset(start, top), cell, corner)
                    if (x > start) clipRect(right = x) {
                        drawRoundRect(colors.active, Offset(start, top), cell, corner)
                    }
                }
            } else {
                clipPath(outline) {
                    drawRect(colors.inactive, Offset(rail.start, top), Size(length, thickness))
                    if (x > rail.start) {
                        drawRect(colors.active, Offset(rail.start, top), Size(x - rail.start, thickness))
                        if (style == SliderStyle.CAPSULE) {
                            drawLine(colors.edge, Offset(rail.start, top + 1.dp.toPx()),
                                Offset(x, top + 1.dp.toPx()), 1.dp.toPx())
                        }
                    }
                }
            }
            for ((tick, major) in ticks) {
                val mark = (if (major) 6 else 3).dp.toPx()
                drawLine(colors.focus, Offset(tick, top + thickness + 3.dp.toPx()),
                    Offset(tick, top + thickness + 3.dp.toPx() + mark), 1.dp.toPx())
            }
            val radius = min(min(rail.start, center), style.thumb.dp.toPx() / 2)
            if (radius > 0) {
                val capsule = style == SliderStyle.CAPSULE
                if (capsule) {
                    if (x - rail.start >= radius * 2 + 2.dp.toPx()) {
                        drawCircle(colors.thumb, radius * .62f, Offset(x - radius - 1.dp.toPx(), center))
                    }
                } else {
                    drawCircle(colors.active, radius, endpoint)
                    if (style != SliderStyle.MINIMAL) drawCircle(colors.thumb, radius * .43f, endpoint)
                }
            }
            if (dragging.value || focused.value) {
                val ring = min(min(rail.start, center), maxOf(radius + 3.dp.toPx(), 8.dp.toPx()))
                if (ring > 1.dp.toPx()) drawCircle(colors.focus, ring - 1.dp.toPx(), endpoint,
                    style = Stroke((if (focused.value) 2 else 1).dp.toPx()))
            }
        }
    }
}
