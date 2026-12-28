package com.moosich.player.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.model.PlaybackState
import com.moosich.player.repository.PlaybackRepository
import kotlin.math.atan2

@Composable
internal fun Spindle(
    player: PlaybackRepository,
    state: PlaybackState,
    modifier: Modifier,
    art: @Composable (Modifier) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalSkin.current.motion
    val duration = state.durationMs
    val uri = state.currentTrack?.mediaUri
    val index = state.currentQueueIndex
    val progress by rememberUpdatedState(
        if (duration > 0) (state.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    )
    var scrub by remember(uri, index, duration) { mutableStateOf<Float?>(null) }
    var rotation by remember(uri, index) { mutableFloatStateOf(0f) }
    LaunchedEffect(uri, index, motion, state.isPlaying) {
        if (motion && state.isPlaying) {
            var previous = withFrameMillis { it }
            while (true) {
                val now = withFrameMillis { it }
                rotation = (rotation + (now - previous).coerceIn(0L, 64L) * .03f) % 360f
                previous = now
            }
        }
    }

    Box(modifier.pointerInput(uri, index, duration) {
        if (duration <= 0) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown()
            val radius = size.width / 2f
            val center = Offset(radius, radius)
            val initial = down.position - center
            if (initial.getDistance() !in radius * .62f..radius) return@awaitEachGesture
            down.consume()
            var previous = atan2(initial.y, initial.x)
            var fraction = progress
            try {
                val released = drag(down.id) { change ->
                    change.consume()
                    val point = change.position - center
                    val angle = atan2(point.y, point.x)
                    if (point.getDistance() >= radius * .55f) {
                        fraction = rimProgress(fraction, previous, angle)
                        scrub = fraction
                    }
                    previous = angle
                }
                val current = player.state.value
                if (released && current.currentQueueIndex == index && current.currentTrack?.mediaUri == uri) {
                    scrub?.let { player.seekTo((it * duration).toLong().coerceIn(0L, duration)) }
                }
            } finally {
                scrub = null
            }
        }
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (motion) rotation else 0f },
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2
                drawCircle(colors.surface, radius * .95f)
                repeat(18) { groove ->
                    drawCircle(colors.outlineVariant, radius * (.54f + groove * .023f),
                        style = Stroke(D.fine.toPx() / 2))
                }
                drawCircle(colors.tertiary, radius * .52f)
                drawCircle(colors.tertiary, D.small.toPx(), Offset(center.x, radius * .19f))
            }
            art(Modifier.fillMaxSize(.49f).clip(CircleShape))
        }
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2
            val fraction = scrub ?: progress
            val thin = D.fine.toPx()
            val line = D.small.toPx()
            drawCircle(colors.surface, line * 2)
            drawCircle(colors.tertiary, line)
            drawCircle(colors.outlineVariant, radius, style = Stroke(thin))
            drawArc(colors.tertiary, -90f, 360f * fraction, false, style = Stroke(line, cap = StrokeCap.Round))
            val joint = Offset(radius * 1.88f, radius * .19f)
            rotate(fraction * 28f, joint) {
                val tip = joint + Offset(-radius * .1f, radius * .94f)
                drawLine(colors.surface, joint, tip, line * 2, StrokeCap.Round)
                drawLine(colors.onSurface, joint, tip, line, StrokeCap.Round)
                drawLine(colors.tertiary, tip, tip + Offset(-radius * .06f, radius * .08f), line * 3, StrokeCap.Round)
            }
            drawCircle(colors.onSurface, line * 3, joint)
            drawCircle(colors.surface, line * 1.5f, joint)
        }
    }
}
