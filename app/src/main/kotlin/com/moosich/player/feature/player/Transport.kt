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
import com.moosich.player.core.theme.material.*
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
    action: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    IconButton(onClick = action, modifier = Modifier.size(target)) {
        Icon(icon, description, Modifier.size(margin), tint = if (active) c.tertiary else c.onSurface)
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
    val skipSize = if (skin.largeControls) IconButtonSize.LARGE else IconButtonSize.REGULAR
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
                ResonanceIconButton(Icons.Rounded.SkipPrevious, "Previous", player::skipToPrevious,
                    size = skipSize, shape = skin.controlShape)
                PlayButton(player, state.isPlaying || state.buffering)
                ResonanceIconButton(Icons.Rounded.SkipNext, "Next", player::skipToNext,
                    size = skipSize, enabled = state.hasNext, shape = skin.controlShape)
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
    val style = when (LocalSkin.current.progress) {
        ProgressStyle.LINE -> SliderStyle.CLASSIC
        ProgressStyle.SEGMENTS -> SliderStyle.SEGMENTED
        ProgressStyle.NEEDLE -> SliderStyle.PRECISION
    }
    val length = state.durationMs.coerceAtLeast(0L)
    val uri = state.currentTrack?.mediaUri
    val index = state.currentQueueIndex
    key(uri, index) {
        var scrub by remember { mutableStateOf<Float?>(null) }
        val fraction = scrub ?: if (length == 0L) 0f else (state.positionMs.toFloat() / length).coerceIn(0f, 1f)
        val position = scrub?.let { (it.toDouble() * length).toLong() } ?: state.positionMs
        ResonanceSlider(
            value = fraction,
            onValueChange = { scrub = it },
            onValueChangeFinished = {
                val live = player.state.value
                val preview = scrub
                scrub = null
                if (preview != null && live.currentTrack?.mediaUri == uri &&
                    live.currentQueueIndex == index && live.durationMs > 0L) {
                    player.seekTo((preview.toDouble() * live.durationMs).toLong())
                }
            },
            onValueChangeCancelled = { scrub = null },
            enabled = length > 0L && uri != null,
            style = style,
            valueDescription = if (length > 0L) "${clock(position)} of ${clock(length)}" else "Duration unknown",
            modifier = Modifier.semantics { contentDescription = "Seek" }
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.SpaceBetween) {
            val font = skinFont(LocalSkin.current.timeType)
            Text(clock(position), fontFamily = font, color = c.tertiary)
            Text(if (length > 0) "−${clock(length - position)}" else "–:––", fontFamily = font, color = c.onSurfaceVariant)
        }
    }
}
