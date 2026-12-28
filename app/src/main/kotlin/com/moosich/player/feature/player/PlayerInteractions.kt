package com.moosich.player.feature.player

import com.moosich.player.model.Shortcut
import kotlin.math.PI

// Measure relative movement on the rim so crossing 12 o'clock can't jump from end to start.
internal fun rimProgress(progress: Float, fromRadians: Float, toRadians: Float): Float {
    val turns = (toRadians - fromRadians) / (2 * PI)
    val delta = when {
        turns > .5 -> turns - 1
        turns < -.5 -> turns + 1
        else -> turns
    }
    return (progress + delta.toFloat()).coerceIn(0f, 1f)
}

internal val defaultTools = listOf(
    Shortcut.LYRICS, Shortcut.AUDIO, Shortcut.VISUALIZER, Shortcut.QUEUE, Shortcut.STOP_AFTER, Shortcut.SPEED
)

internal fun pinnedTools(selection: List<Shortcut>): List<Shortcut> =
    selection.distinct().take(3).ifEmpty { defaultTools }
