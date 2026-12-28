package com.moosich.player.core

import androidx.compose.foundation.Canvas
import com.moosich.player.core.theme.LocalSkin
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.moosich.player.model.VisualizerStyle
import com.moosich.player.repository.PlaybackRepository
import kotlin.math.*

@Composable
fun Spectrum(player: PlaybackRepository, modifier: Modifier, style: VisualizerStyle) {
    if (style == VisualizerStyle.NONE) return
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, player) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            player.setAnalyzing(true)
            try { kotlinx.coroutines.awaitCancellation() } finally { player.setAnalyzing(false) }
        }
    }
    val wave = style == VisualizerStyle.WAVE
    val levels by key(wave) {
        (if (wave) player.waveform else player.spectrum).collectAsStateWithLifecycle()
    }
    val state by player.state.collectAsStateWithLifecycle()
    var fallback by remember(state.currentQueueIndex, state.isPlaying, levels.isEmpty()) { mutableStateOf(false) }
    LaunchedEffect(state.currentQueueIndex, state.isPlaying, levels.isEmpty()) {
        if (state.isPlaying && levels.isEmpty()) {
            kotlinx.coroutines.delay(1600)
            fallback = true
        }
    }
    val skin = LocalSkin.current
    val density = skin.density.coerceIn(8, 24)
    val gain = skin.sensitivity.coerceIn(25, 200) / 100f
    val thickness = skin.stroke.coerceIn(50, 200) / 100f
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val path = remember { Path() }
    val gradient = remember(accent, secondary) { Brush.horizontalGradient(listOf(accent, secondary)) }
    Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        if (state.isPlaying && levels.isEmpty() && fallback) {
            val motion = LocalSkin.current.motion
            val phase = if (motion) rememberInfiniteTransition(label = "Ambient").animateFloat(
                0f, (2 * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "Orbit"
            ) else remember { mutableFloatStateOf(0f) }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().weight(1f)) {
                    repeat(3) { n ->
                        val angle = phase.value + n * (2 * PI.toFloat() / 3)
                        val offset = Offset(cos(angle), sin(angle)) * (size.minDimension * .11f)
                        drawCircle(lerp(accent, secondary, n / 2f), size.minDimension * .33f, center + offset,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(Dimensions.fine.toPx() * thickness))
                    }
                }
                Text("Decorative • Audio analysis unavailable", style = MaterialTheme.typography.labelMedium)
            }
        } else if (!state.isPlaying || levels.isEmpty()) {
            Text(if (state.isPlaying) "Waiting for audio" else "Playback paused", style = MaterialTheme.typography.labelMedium)
        } else Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (wave) "Audio waveform" else "Audio spectrum" }) {
            val data = levels
            if (data.isEmpty()) return@Canvas
            val count = if (wave) max(1, data.size * density / 24) else min(data.size, density)
            val stride = size.width / count
            if (wave) path.reset()
            repeat(count) { i ->
                val fraction = i.toFloat() / max(1, count - 1)
                val sample = if (wave) data[(fraction * data.lastIndex).roundToInt()] else {
                    var peak = 0f
                    for (bin in i * data.size / count until (i + 1) * data.size / count) {
                        peak = max(peak, data[bin])
                    }
                    peak
                }
                val value = if (sample.isFinite()) sample * gain else 0f
                val color = if (wave) accent else lerp(accent, secondary, fraction)
                val amplitude = value.coerceIn(0f, 1f)
                val x = (i + .5f) * stride
                when (style) {
                    VisualizerStyle.CIRCLE -> {
                        val angle = i.toFloat() / count * 2 * PI.toFloat()
                        val unit = Offset(sin(angle), -cos(angle)) * size.minDimension
                        drawLine(color, center + unit * .23f, center + unit * (.24f + amplitude * .24f),
                            size.minDimension / count * thickness, StrokeCap.Round)
                    }
                    VisualizerStyle.WAVE -> {
                        val y = center.y * (1 - value.coerceIn(-1f, 1f) * .9f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    else -> drawLine(color, Offset(x, size.height), Offset(x, size.height * (.98f - amplitude * .96f)), stride * .68f * thickness)
                }
            }
            if (style == VisualizerStyle.WAVE) drawPath(path, gradient, style = androidx.compose.ui.graphics.drawscope.Stroke(Dimensions.fine.toPx() * thickness))
        }
    }
}
