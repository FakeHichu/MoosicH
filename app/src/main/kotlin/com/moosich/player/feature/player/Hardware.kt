package com.moosich.player.feature.player

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Dimensions as D
import com.moosich.player.repository.PlaybackRepository

@Composable
internal fun SpeedDial(player: PlaybackRepository, speed: Float) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.size(D.target * 2).clip(CircleShape).background(c.surface)
        .border(D.fine, c.outlineVariant, CircleShape)
        .clickable(onClickLabel = "Cycle playback speed") {
            player.setPlaybackSpeed(if (speed >= 2f) .25f else speed + .25f)
        }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(8) {
                rotate(it * 40f - 140f) {
                    drawLine(c.onSurfaceVariant, Offset(center.x, D.small.toPx()), Offset(center.x, D.gap.toPx()), D.fine.toPx())
                }
            }
            rotate((speed * 4f - 1) * 40f - 140f) {
                drawCircle(c.tertiary, D.small.toPx(), Offset(center.x, D.inset.toPx()))
            }
        }
        Text("$speed×")
    }
}

@Composable
internal fun Meters(player: PlaybackRepository) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, player) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            player.setAnalyzing(true)
            try { kotlinx.coroutines.awaitCancellation() } finally { player.setAnalyzing(false) }
        }
    }
    val levels by player.spectrum.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    if (levels.isEmpty()) {
        Text("Waiting for audio", style = MaterialTheme.typography.labelMedium)
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = D.inset), horizontalArrangement = Arrangement.spacedBy(D.gap)) {
        listOf("Low", "High").forEachIndexed { index, name ->
            val midpoint = levels.size / 2
            val peak = (if (index == 0) levels.take(midpoint) else levels.drop(midpoint)).maxOrNull() ?: 0f
            Column(Modifier.weight(1f).background(c.surface).padding(D.gap), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(2f).semantics { contentDescription = "$name frequency level" }) {
                    val pivot = Offset(center.x, size.height)
                    repeat(25) {
                        rotate(it * 4f - 48f, pivot) {
                            drawLine(if (it > 20) c.tertiary else c.onSurfaceVariant, Offset(center.x, 0f),
                                Offset(center.x, size.height * if (it % 4 == 0) .2f else .1f), D.fine.toPx())
                        }
                    }
                    rotate(peak.coerceIn(0f, 1f) * 96f - 48f, pivot) {
                        drawLine(c.tertiary, pivot, Offset(center.x, D.gap.toPx()), D.fine.toPx(), StrokeCap.Round)
                    }
                }
                Text(name, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
