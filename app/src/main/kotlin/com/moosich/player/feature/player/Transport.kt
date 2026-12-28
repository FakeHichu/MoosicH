package com.moosich.player.feature.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import com.moosich.player.core.Dimensions.small
import com.moosich.player.core.Dimensions.fine
import com.moosich.player.core.Dimensions.target
import com.moosich.player.core.Dimensions.margin
import com.moosich.player.core.Dimensions.gap
import com.moosich.player.core.Dimensions.inset
import com.moosich.player.core.theme.*
import com.moosich.player.model.*
import com.moosich.player.repository.PlaybackRepository
import java.util.Locale

internal fun clock(ms: Long): String {
    val seconds = ms.coerceAtLeast(0L) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}

@Composable
internal fun Key(
    description: String,
    icon: ImageVector,
    active: Boolean = false,
    large: Boolean = false,
    action: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    IconButton(onClick = action, modifier = Modifier.size(if (large) target + inset else target)) {
        Icon(icon, description, Modifier.size(if (large) margin + gap else margin), tint = if (active) c.tertiary else c.onSurface)
    }
}

@Composable
internal fun PlayButton(player: PlaybackRepository, playing: Boolean, mini: Boolean = false) {
    val skin = LocalSkin.current
    val c = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val outline = skin.buttons == ButtonStyle.OUTLINE
    val label = if (playing) "Pause" else "Play"
    Box(
        Modifier.size(if (mini) target else if (skin.largeControls) target + margin + inset else target + margin)
            .shadow(if (skin.shadow) small else small * 0, skin.controlShape)
            .clip(skin.controlShape)
            .background(if (outline) c.surface else c.tertiary)
            .then(if (outline) Modifier.border(fine, c.tertiary, skin.controlShape) else Modifier)
            .clickable(role = Role.Button) {
                if (skin.layout == PlayerLayout.HARDWARE) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (playing) player.pause() else player.resume()
            }.semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Crossfade(playing, animationSpec = tween(if (skin.motion) 140 else 0), label = "Play or pause") {
            val icon = if (skin.buttons == ButtonStyle.KEY) {
                if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
            } else {
                if (it) Icons.Rounded.PauseCircleOutline else Icons.Rounded.PlayCircleOutline
            }
            Icon(icon, null, Modifier.size(if (mini) margin + small else if (skin.largeControls) target + gap else target),
                tint = if (outline) c.tertiary else c.onTertiary)
        }
    }
}

@Composable
internal fun Transport(player: PlaybackRepository, state: PlaybackState) {
    val c = MaterialTheme.colorScheme
    val skin = LocalSkin.current
    val keys = skin.buttons == ButtonStyle.KEY
    val shuffle: @Composable () -> Unit = {
        Key(if (state.shuffleEnabled) "Disable shuffle" else "Enable shuffle",
            Icons.Rounded.Shuffle, state.shuffleEnabled) { player.setShuffleEnabled(!state.shuffleEnabled) }
    }
    val repeatMode: @Composable () -> Unit = {
        Key("Repeat ${state.repeatMode.name.lowercase()}. Change repeat mode",
            if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            state.repeatMode != RepeatMode.OFF) {
            player.setRepeatMode(when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.OFF
            })
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().then(if (keys) Modifier.clip(skin.controlShape)
        .background(c.surface).padding(vertical = gap) else Modifier)) {
        val minimumWidth = target * 5 + margin + if (skin.largeControls) inset * 3 else inset * 0
        val narrow = maxWidth < minimumWidth
        Column {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).widthIn(min = this@BoxWithConstraints.maxWidth),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                if (!narrow) shuffle()
                Key("Previous", Icons.Rounded.SkipPrevious, large = skin.largeControls, action = player::skipToPrevious)
                PlayButton(player, state.isPlaying)
                Key("Next", Icons.Rounded.SkipNext, large = skin.largeControls, action = player::skipToNext)
                if (!narrow) repeatMode()
            }
            if (narrow) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                shuffle()
                repeatMode()
            }
        }
    }
}

@Composable
internal fun Timeline(player: PlaybackRepository, state: PlaybackState) {
    val c = MaterialTheme.colorScheme
    val style = LocalSkin.current.progress
    val length = state.durationMs.coerceAtLeast(0L)
    var scrub by remember(state.currentTrack?.mediaUri, state.currentQueueIndex) { mutableStateOf<Float?>(null) }
    val fraction = scrub ?: if (length == 0L) 0f else (state.positionMs.toFloat() / length).coerceIn(0f, 1f)
    val position = scrub?.let { (it * length).toLong() } ?: state.positionMs
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(inset).padding(horizontal = inset)) {
            val y = center.y
            val track = c.onSurface.copy(alpha = .22f)
            when (style) {
                ProgressStyle.LINE -> {
                    drawLine(track, Offset(0f, y), Offset(size.width, y), fine.toPx())
                    drawLine(c.tertiary, Offset(0f, y), Offset(size.width * fraction, y), small.toPx())
                    drawCircle(c.tertiary, y, Offset(size.width * fraction, y))
                }
                ProgressStyle.SEGMENTS -> {
                    val step = size.width / 48
                    repeat(48) { i ->
                        drawRect(if (i < fraction * 48) c.tertiary else track,
                            Offset(i * step, 0f), Size(step * .64f, size.height))
                    }
                }
                ProgressStyle.NEEDLE -> {
                    repeat(61) { i ->
                        val x = size.width * i / 60
                        drawLine(c.onSurfaceVariant, Offset(x, size.height), Offset(x, if (i % 5 == 0) 0f else y))
                    }
                    val x = size.width * fraction
                    drawLine(c.tertiary, Offset(x, 0f), Offset(x, size.height), small.toPx())
                }
            }
        }
        Slider(
            value = fraction,
            onValueChange = { scrub = it },
            onValueChangeFinished = {
                scrub?.let { player.seekTo((it * length).toLong()) }
                scrub = null
            },
            enabled = length > 0,
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent, activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Seek"
                stateDescription = "${clock(position)} of ${clock(length)}"
            }
        )
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(clock(position), fontFamily = skinFont(LocalSkin.current.timeType), color = c.tertiary)
        Text(if (length > 0) "−${clock(length - position)}" else "–:––", fontFamily = skinFont(LocalSkin.current.timeType), color = c.onSurfaceVariant)
    }
}
