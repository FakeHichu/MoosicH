package com.moosich.player.core.theme.material

import kotlin.math.roundToLong

/** The two endpoints are always selectable. Steps count the interior stops. */
internal class SliderRange(val range: ClosedFloatingPointRange<Float>, val steps: Int) {
    private val start = range.start.toDouble()
    private val end = range.endInclusive.toDouble()
    private val span = end - start
    private val intervals = steps.toLong() + 1

    init {
        require(start.isFinite() && end.isFinite() && start < end) { "Slider range must be finite and increasing" }
        require(steps >= 0) { "Slider steps must be nonnegative" }
    }

    fun fraction(value: Float): Double {
        require(value.isFinite()) { "Slider value must be finite" }
        return ((value.toDouble() - start) / span).coerceIn(0.0, 1.0)
    }

    fun valueAt(fraction: Double): Float {
        val clamped = fraction.coerceIn(0.0, 1.0)
        val position = if (steps == 0) clamped else (clamped * intervals).roundToLong().toDouble() / intervals
        return if (position <= .5) (start + position * span).toFloat()
        else (end - (1 - position) * span).toFloat()
    }

    fun display(value: Float): Float {
        require(value.isFinite()) { "Slider value must be finite" }
        val clamped = value.coerceIn(range.start, range.endInclusive)
        return if (steps == 0) clamped else valueAt(fraction(clamped))
    }

    fun move(value: Float, direction: Int, page: Boolean): Float {
        val fraction = fraction(value)
        if (steps == 0) return valueAt(fraction + direction * if (page) .10 else .01)
        val current = (fraction * intervals).roundToLong()
        val amount = if (page) maxOf(1, intervals / 10) else 1
        return valueAt((current + direction * amount).toDouble() / intervals)
    }
}
