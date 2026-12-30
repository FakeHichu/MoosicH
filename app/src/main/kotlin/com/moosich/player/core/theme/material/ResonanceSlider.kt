package com.moosich.player.core.theme.material

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import com.moosich.player.core.Dimensions
import kotlin.math.abs

/**
 * The caller owns the value. Pointer changes preview from tap or horizontal drag.
 * Successful release commits once. A cancelled drag calls [onValueChangeCancelled].
 */
@Composable
internal fun ResonanceSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChangeCancelled: (() -> Unit)? = null,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    style: SliderStyle = SliderStyle.CAPSULE,
    appearance: ControlStyle = ControlStyle(),
    valueDescription: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val range = remember(valueRange.start, valueRange.endInclusive, steps) { SliderRange(valueRange, steps) }
    val displayed = range.display(value)
    val position = rememberUpdatedState(range.fraction(displayed).toFloat())
    val current = rememberUpdatedState(displayed)
    val change = rememberUpdatedState(onValueChange)
    val finish = rememberUpdatedState(onValueChangeFinished)
    val cancel = rememberUpdatedState(onValueChangeCancelled)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focused = interactionSource.collectIsFocusedAsState()
    val dragging = remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val colors = remember(appearance, scheme, enabled) { appearance.sliderColors(scheme, enabled) }

    fun adjustTo(next: Float): Boolean {
        if (next == current.value || dragging.value) return false
        change.value(next)
        finish.value?.invoke()
        return true
    }

    val pointer = if (!enabled) Modifier else Modifier.pointerInput(range, rtl) {
        val inset = SliderInset.toPx()
        try {
            awaitEachGesture {
                val down = awaitFirstDown()
                val rail = SliderRail(size.width.toFloat(), inset)
                var previous: Float? = null
                fun preview(x: Float) {
                    val next = range.valueAt(rail.fraction(x, rtl))
                    if (next != (previous ?: current.value)) {
                        previous = next
                        change.value(next)
                    }
                }
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val point = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (point.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                        if (!point.pressed) {
                            if (dragging.value || (point.position.x in 0f..size.width.toFloat() &&
                                    point.position.y in 0f..size.height.toFloat())) {
                                preview(point.position.x)
                                point.consume()
                                dragging.value = false
                                finish.value?.invoke()
                            }
                            break
                        }
                        if (!dragging.value) {
                            val delta = point.position - down.position
                            val slop = viewConfiguration.touchSlop
                            if (abs(delta.y) > slop && abs(delta.y) >= abs(delta.x)) break
                            if (abs(delta.x) <= slop) {
                                val final = awaitPointerEvent(PointerEventPass.Final)
                                if (final.changes.any { it.id == down.id && it.isConsumed }) break
                                continue
                            }
                            dragging.value = true
                        }
                        point.consume()
                        preview(point.position.x)
                    }
                } finally {
                    if (dragging.value) {
                        dragging.value = false
                        cancel.value?.invoke()
                    }
                }
            }
        } finally {
            // Pointer input can be restarted when enabled, direction or range changes.
            dragging.value = false
        }
    }

    Box(modifier.fillMaxWidth().sizeIn(minWidth = Dimensions.target, minHeight = Dimensions.target)
        .semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(displayed, range.range, steps)
            if (valueDescription != null) stateDescription = valueDescription
            if (enabled) setProgress { candidate ->
                candidate.isFinite() && adjustTo(range.display(candidate))
            } else disabled()
        }
        .onKeyEvent { event ->
            if (!enabled) return@onKeyEvent false
            val keyValue = current.value
            val forward = if (rtl) -1 else 1
            val next = when (event.key) {
                Key.DirectionRight -> range.move(keyValue, forward, false)
                Key.DirectionLeft -> range.move(keyValue, -forward, false)
                Key.DirectionUp -> range.move(keyValue, 1, false)
                Key.DirectionDown -> range.move(keyValue, -1, false)
                Key.PageUp -> range.move(keyValue, 1, true)
                Key.PageDown -> range.move(keyValue, -1, true)
                Key.MoveHome -> range.range.start
                Key.MoveEnd -> range.range.endInclusive
                else -> return@onKeyEvent false
            }
            if (event.type == KeyEventType.KeyUp) adjustTo(next)
            true
        }
        .focusable(enabled, interactionSource)
        .then(pointer)
        .sliderTrack(style, colors, steps, rtl, position, dragging, focused))
}
